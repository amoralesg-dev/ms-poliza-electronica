package com.rassini.poliza.contrato.service;

import com.rassini.poliza.contrato.dto.ContratoDocumentalResponseDTO;
import com.rassini.poliza.contrato.dto.ContratoExtraccionDTO;
import com.rassini.poliza.contrato.dto.EstadoValidacionContrato;
import com.rassini.poliza.contrato.port.ContractDocumentExtractionPort;
import com.rassini.poliza.contrato.storage.DocumentStoragePort;
import com.rassini.poliza.entity.ExpedienteDocumento;
import com.rassini.poliza.entity.RequisicionEvaluacion;
import com.rassini.poliza.exception.BusinessException;
import com.rassini.poliza.exception.ResourceNotFoundException;
import com.rassini.poliza.repository.ExpedienteDocumentoRepository;
import com.rassini.poliza.repository.RequisicionEvaluacionRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.security.MessageDigest;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class ContratoDocumentalServiceImpl implements ContratoDocumentalService {

    public static final String TIPO_DOC_CONTRATO_VIGENTE = "CONTRATO_VIGENTE";

    private final RequisicionEvaluacionRepository requisicionRepository;
    private final ExpedienteDocumentoRepository expedienteDocumentoRepository;
    private final DocumentStoragePort documentStoragePort;
    private final ContractDocumentExtractionPort extractionPort;

    @Value("${poliza.contrato.max-file-size-bytes:15728640}")
    private long maxFileSizeBytes;

    @Override
    @Transactional
    public ContratoDocumentalResponseDTO cargarContratoVigente(Long requisicionId, MultipartFile file, String username) {
        RequisicionEvaluacion req = getRequisicionOrThrow(requisicionId);
        assertCanAccessRequisicion(req);

        if (!Boolean.TRUE.equals(req.getExisteContrato())) {
            throw new BusinessException("La requisición no declara la existencia de un contrato vigente (existeContrato=false).");
        }
        if (file == null || file.isEmpty()) {
            throw new BusinessException("Debe adjuntar el documento contractual en formato PDF.");
        }
        String originalName = file.getOriginalFilename() != null ? file.getOriginalFilename().trim() : "";
        if (!originalName.toLowerCase(Locale.ROOT).endsWith(".pdf")) {
            throw new BusinessException("Formato no permitido. El contrato vigente debe ser un archivo .pdf.");
        }
        if (file.getSize() > maxFileSizeBytes) {
            throw new BusinessException("El archivo PDF excede el tamaño máximo permitido (" + maxFileSizeBytes + " bytes).");
        }

        byte[] bytes;
        try {
            bytes = file.getBytes();
        } catch (IOException ex) {
            throw new BusinessException("No se pudo leer el archivo PDF adjunto.");
        }

        if (!hasPdfMagicBytes(bytes)) {
            throw new BusinessException("El archivo no corresponde a un PDF válido (firma binaria %PDF- ausente).");
        }

        String sha256 = sha256Hex(bytes);
        String storedPath = documentStoragePort.store("contratos/req-" + requisicionId, originalName, bytes);

        ExpedienteDocumento doc = expedienteDocumentoRepository.save(ExpedienteDocumento.builder()
                .requisicionId(requisicionId)
                .tipoDocumento(TIPO_DOC_CONTRATO_VIGENTE)
                .nombreArchivo(originalName)
                .rutaAlmacenamiento(storedPath)
                .contentType("application/pdf")
                .tamanoBytes((long) bytes.length)
                .sha256Hash(sha256)
                .subidoPor(username != null && !username.isBlank() ? username : "system")
                .observaciones("ESTADO:" + EstadoValidacionContrato.PENDING_EXTRACTION.name())
                .activo(true)
                .createdAt(LocalDateTime.now())
                .build());

        req.setContratoArchivoNombre(originalName);
        req.setContratoFuenteExtraccion(EstadoValidacionContrato.PENDING_EXTRACTION.name());
        req.setUpdatedAt(LocalDateTime.now());
        requisicionRepository.save(req);

        ContratoExtraccionDTO extraccion = extractionPort.prepararExtraccion(requisicionId, doc.getId(), originalName, bytes);
        return toResponse(doc, EstadoValidacionContrato.PENDING_EXTRACTION, extraccion);
    }

    @Override
    @Transactional(readOnly = true)
    public ContratoDocumentalResponseDTO obtenerContratoVigente(Long requisicionId) {
        RequisicionEvaluacion req = getRequisicionOrThrow(requisicionId);
        assertCanAccessRequisicion(req);

        List<ExpedienteDocumento> docs = expedienteDocumentoRepository
                .findByRequisicionIdAndTipoDocumentoAndActivoTrue(requisicionId, TIPO_DOC_CONTRATO_VIGENTE);
        if (docs.isEmpty()) {
            throw new ResourceNotFoundException("No se ha cargado un contrato vigente para la requisición ID: " + requisicionId);
        }
        ExpedienteDocumento doc = docs.get(docs.size() - 1);
        EstadoValidacionContrato estado = parseEstado(req.getContratoFuenteExtraccion());
        ContratoExtraccionDTO extraccion = extractionPort.prepararExtraccion(requisicionId, doc.getId(), doc.getNombreArchivo(), null);
        return toResponse(doc, estado, extraccion);
    }

    @Override
    @Transactional(readOnly = true)
    public byte[] descargarContratoVigente(Long requisicionId, Long documentoId) {
        RequisicionEvaluacion req = getRequisicionOrThrow(requisicionId);
        assertCanAccessRequisicion(req);

        ExpedienteDocumento doc = expedienteDocumentoRepository.findById(documentoId)
                .filter(d -> Boolean.TRUE.equals(d.getActivo()) && requisicionId.equals(d.getRequisicionId()))
                .orElseThrow(() -> new ResourceNotFoundException("Documento contractual no encontrado para esta requisición."));

        return documentStoragePort.load(doc.getRutaAlmacenamiento());
    }

    @Override
    public void assertContratoValidadoParaContinuar(RequisicionEvaluacion req) {
        if (req == null || !Boolean.TRUE.equals(req.getExisteContrato())) {
            return;
        }
        List<ExpedienteDocumento> docs = expedienteDocumentoRepository
                .findByRequisicionIdAndTipoDocumentoAndActivoTrue(req.getId(), TIPO_DOC_CONTRATO_VIGENTE);
        if (docs.isEmpty()) {
            throw new BusinessException("No se puede continuar: la requisición declara contrato vigente pero no tiene PDF cargado en el expediente TR-03.");
        }
        ExpedienteDocumento latest = docs.get(docs.size() - 1);
        if (!documentStoragePort.exists(latest.getRutaAlmacenamiento())) {
            throw new BusinessException("No se puede continuar: el archivo PDF del contrato no existe en el almacenamiento documental.");
        }
        EstadoValidacionContrato estado = parseEstado(req.getContratoFuenteExtraccion());
        if (estado != EstadoValidacionContrato.VALIDATED_BY_REVIEWER) {
            throw new BusinessException("No se puede continuar a selección de presupuesto ni autorización: el contrato vigente aún no ha sido validado (estado actual: " + estado + ").");
        }
    }

    private boolean hasPdfMagicBytes(byte[] bytes) {
        return bytes != null && bytes.length >= 5
                && bytes[0] == 0x25 && bytes[1] == 0x50 && bytes[2] == 0x44 && bytes[3] == 0x46 && bytes[4] == 0x2D;
    }

    private EstadoValidacionContrato parseEstado(String raw) {
        if (raw == null || raw.isBlank()) {
            return EstadoValidacionContrato.PENDING_EXTRACTION;
        }
        try {
            return EstadoValidacionContrato.valueOf(raw.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException ex) {
            return EstadoValidacionContrato.PENDING_EXTRACTION;
        }
    }

    private RequisicionEvaluacion getRequisicionOrThrow(Long id) {
        return requisicionRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Requisición no encontrada con ID: " + id));
    }

    private void assertCanAccessRequisicion(RequisicionEvaluacion req) {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !auth.isAuthenticated()) {
            throw new AccessDeniedException("Usuario no autenticado.");
        }
        Set<String> authorities = auth.getAuthorities().stream()
                .map(GrantedAuthority::getAuthority)
                .collect(Collectors.toSet());
        if (authorities.contains("POLIZA_EV_REQUISICION_VER_TODAS")) {
            return;
        }
        if (req.getSolicitanteUsername() != null && req.getSolicitanteUsername().equalsIgnoreCase(auth.getName())) {
            return;
        }
        throw new AccessDeniedException("No tiene permisos para acceder al contrato de esta requisición.");
    }

    private ContratoDocumentalResponseDTO toResponse(
            ExpedienteDocumento doc, EstadoValidacionContrato estado, ContratoExtraccionDTO extraccion) {
        return ContratoDocumentalResponseDTO.builder()
                .requisicionId(doc.getRequisicionId())
                .documentoId(doc.getId())
                .tipoDocumento(doc.getTipoDocumento())
                .nombreArchivo(doc.getNombreArchivo())
                .contentType(doc.getContentType())
                .tamanoBytes(doc.getTamanoBytes())
                .sha256Hash(doc.getSha256Hash())
                .subidoPor(doc.getSubidoPor())
                .createdAt(doc.getCreatedAt())
                .estadoValidacion(estado)
                .extraccion(extraccion)
                .build();
    }

    private String sha256Hex(byte[] data) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] digest = md.digest(data);
            StringBuilder sb = new StringBuilder(digest.length * 2);
            for (byte b : digest) {
                sb.append(String.format("%02x", b));
            }
            return sb.toString();
        } catch (Exception e) {
            throw new IllegalStateException("Error calculando SHA-256", e);
        }
    }
}
