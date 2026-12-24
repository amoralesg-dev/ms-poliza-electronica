package com.rassini.poliza.service.impl;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.rassini.poliza.client.OpenAiDocumentExtractionService;
import com.rassini.poliza.client.WorkflowServiceClient;
import com.rassini.poliza.contrato.service.ContratoDocumentalService;
import com.rassini.poliza.dto.*;
import com.rassini.poliza.entity.*;
import com.rassini.poliza.exception.BusinessException;
import com.rassini.poliza.exception.ResourceNotFoundException;
import com.rassini.poliza.repository.*;
import com.rassini.poliza.security.CorrelationIdFilter;
import com.rassini.poliza.service.EvaluacionProveedoresService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.slf4j.MDC;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.*;

@Slf4j
@Service
@RequiredArgsConstructor
public class EvaluacionProveedoresServiceImpl implements EvaluacionProveedoresService {

    private final CentroCostoRepository centroCostoRepository;
    private final EmpresaRepository empresaRepository;
    private final PartidaPresupuestalRepository partidaRepository;
    private final ProveedorPotencialRepository proveedorRepository;
    private final RequisicionEvaluacionRepository requisicionRepository;
    private final CotizacionProveedorRepository cotizacionRepository;
    private final BitacoraAprobacionNegocioRepository bitacoraRepository;
    private final ExpedienteDocumentoRepository expedienteDocumentoRepository;
    private final OutboxEventRepository outboxRepository;
    private final OpenAiDocumentExtractionService openAiService;
    private final WorkflowServiceClient workflowClient;
    private final JustificationPdfGeneratorService pdfGeneratorService;
    private final ContratoDocumentalService contratoDocumentalService;
    private final ObjectMapper objectMapper;

    @Override
    @Transactional(readOnly = true)
    public List<CentroCosto> listarCentrosCosto() {
        List<CentroCosto> activos = centroCostoRepository.findByActivoTrueOrderByClaveAsc();
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (hasGlobalCatalogScope(auth)) {
            return activos;
        }
        if (auth != null && auth.getPrincipal() instanceof Jwt jwt) {
            Set<String> allowedBus = extractAuthorizedBusinessUnits(jwt);
            if (!allowedBus.isEmpty()) {
                return activos.stream()
                        .filter(cc -> cc.getEmpresaClave() != null
                                && allowedBus.contains(cc.getEmpresaClave().trim().toUpperCase(Locale.ROOT)))
                        .toList();
            }
        }
        return activos;
    }

    private boolean hasGlobalCatalogScope(Authentication auth) {
        if (auth == null || !auth.isAuthenticated()) {
            return true;
        }
        if (hasAnyAuthority(auth, "POLIZA_EV_REQUISICION_VER_TODAS", "POLIZA_CATALOGOS_ADMIN", "POLIZA_ADMIN_APP")) {
            return true;
        }
        if (auth.getPrincipal() instanceof Jwt jwt) {
            return Boolean.TRUE.equals(jwt.getClaim("hasAllBusinessUnits"));
        }
        return false;
    }

    private Set<String> extractAuthorizedBusinessUnits(Jwt jwt) {
        Set<String> allowed = new HashSet<>();
        Object buClaim = jwt.getClaim("bu");
        if (buClaim instanceof String s && !s.isBlank()) {
            for (String part : s.split(",")) {
                if (!part.isBlank()) {
                    allowed.add(part.trim().toUpperCase(Locale.ROOT));
                }
            }
        }
        Object buList = jwt.getClaim("businessUnits");
        if (buList instanceof Collection<?> col) {
            for (Object item : col) {
                if (item instanceof Map<?, ?> map && map.get("code") != null) {
                    String code = String.valueOf(map.get("code")).trim();
                    if (!code.isBlank()) {
                        allowed.add(code.toUpperCase(Locale.ROOT));
                    }
                }
            }
        }
        if (allowed.contains("0111")) {
            allowed.add("CORP");
            allowed.add("MANRASSI");
        }
        return allowed;
    }

    private boolean hasGlobalCreationScope(Authentication auth) {
        if (auth == null || !auth.isAuthenticated()) {
            return true;
        }
        if (hasAnyAuthority(auth, "POLIZA_ADMIN_APP")) {
            return true;
        }
        if (auth.getPrincipal() instanceof Jwt jwt) {
            return Boolean.TRUE.equals(jwt.getClaim("hasAllBusinessUnits"));
        }
        return false;
    }

    private void assertCanUseCentroCosto(CentroCosto cc) {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (hasGlobalCreationScope(auth)) {
            return;
        }
        if (auth != null && auth.getPrincipal() instanceof Jwt jwt) {
            Set<String> allowedBus = extractAuthorizedBusinessUnits(jwt);
            if (allowedBus.isEmpty()) {
                throw new AccessDeniedException("El usuario no cuenta con unidades de negocio asignadas para crear requisiciones.");
            }
            String emp = cc.getEmpresaClave() != null ? cc.getEmpresaClave().trim().toUpperCase(Locale.ROOT) : "";
            if (!allowedBus.contains(emp)) {
                throw new AccessDeniedException("No tiene autorización para operar con el centro de costos "
                        + cc.getClave() + " (empresa " + cc.getEmpresaClave() + ").");
            }
        }
    }

    @Override
    @Transactional(readOnly = true)
    public List<PartidaPresupuestal> listarPartidasPresupuestales(String centroCostoClave) {
        if (centroCostoClave != null && !centroCostoClave.isBlank()) {
            return partidaRepository.findByCentroCostoClaveAndActivaTrueOrderByClavePartidaAsc(centroCostoClave.trim());
        }
        return partidaRepository.findByActivaTrueOrderByCentroCostoClaveAscClavePartidaAsc();
    }

    @Override
    @Transactional(readOnly = true)
    public List<ProveedorPotencial> listarProveedoresPotenciales() {
        return proveedorRepository.findByActivoTrueOrderByRazonSocialAsc();
    }

    @Override
    @Transactional
    public ProveedorPotencial registrarProveedorPotencial(CrearProveedorPotencialRequest request) {
        String codigo = request.getCodigoProveedor().trim().toUpperCase(Locale.ROOT);
        if (proveedorRepository.existsByCodigoProveedorIgnoreCase(codigo)) {
            throw new BusinessException("Ya existe un proveedor potencial con el código: " + codigo);
        }
        String supplierRef = request.getSupplierCodeRef() != null && !request.getSupplierCodeRef().isBlank()
                ? request.getSupplierCodeRef().trim() : null;
        ProveedorPotencial nuevo = ProveedorPotencial.builder()
                .codigoProveedor(codigo)
                .razonSocial(request.getRazonSocial().trim())
                .rfc(request.getRfc() != null ? request.getRfc().trim().toUpperCase(Locale.ROOT) : null)
                .contactoNombre(request.getContactoNombre() != null ? request.getContactoNombre().trim() : null)
                .email(request.getEmail() != null ? request.getEmail().trim() : null)
                .telefono(request.getTelefono() != null ? request.getTelefono().trim() : null)
                .categoria(request.getCategoria() != null ? request.getCategoria().trim() : null)
                .existeEnGraphite(request.getExisteEnGraphite() != null ? request.getExisteEnGraphite() : supplierRef != null)
                .supplierCodeRef(supplierRef)
                .erpIdQadRef(request.getErpIdQadRef() != null && !request.getErpIdQadRef().isBlank()
                        ? request.getErpIdQadRef().trim() : null)
                .activo(true)
                .build();
        return proveedorRepository.save(nuevo);
    }

    @Override
    @Transactional(readOnly = true)
    public List<RequisicionEvaluacion> listarRequisiciones() {
        return listarRequisiciones(null, null, null);
    }

    @Override
    @Transactional(readOnly = true)
    public List<RequisicionEvaluacion> listarRequisiciones(String estatus, String centroCostoClave, String empresaCodigo) {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        return requisicionRepository.findAllByOrderByCreatedAtDesc().stream()
                .filter(req -> canAccessRequisicion(req, auth))
                .filter(req -> estatus == null || estatus.isBlank()
                        || (req.getEstatusGlobal() != null && req.getEstatusGlobal().equalsIgnoreCase(estatus.trim())))
                .filter(req -> centroCostoClave == null || centroCostoClave.isBlank()
                        || (req.getCentroCostoClave() != null && req.getCentroCostoClave().equalsIgnoreCase(centroCostoClave.trim())))
                .filter(req -> empresaCodigo == null || empresaCodigo.isBlank()
                        || (req.getEmpresaCodigo() != null && req.getEmpresaCodigo().equalsIgnoreCase(empresaCodigo.trim())))
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<ExpedienteDocumento> listarDocumentosExpediente(Long requisicionId) {
        RequisicionEvaluacion req = getRequisicionOrThrow(requisicionId);
        assertCanAccessRequisicion(req);
        return expedienteDocumentoRepository.findByRequisicionIdAndActivoTrueOrderByCreatedAtDesc(requisicionId);
    }

    @Override
    @Transactional
    public ExpedienteDocumento registrarDocumentoExpediente(Long requisicionId, RegistrarExpedienteDocumentoRequest request, String username) {
        RequisicionEvaluacion req = getRequisicionOrThrow(requisicionId);
        assertCanAccessRequisicion(req);
        ExpedienteDocumento doc = ExpedienteDocumento.builder()
                .requisicionId(req.getId())
                .tipoDocumento(request.getTipoDocumento().trim().toUpperCase(Locale.ROOT))
                .nombreArchivo(request.getNombreArchivo().trim())
                .rutaAlmacenamiento(request.getRutaAlmacenamiento() != null ? request.getRutaAlmacenamiento().trim() : null)
                .contentType(request.getContentType() != null ? request.getContentType().trim() : null)
                .tamanoBytes(request.getTamanoBytes())
                .sha256Hash(request.getSha256Hash() != null ? request.getSha256Hash().trim() : null)
                .subidoPor(username != null && !username.isBlank() ? username : "system")
                .observaciones(request.getObservaciones() != null ? request.getObservaciones().trim() : null)
                .activo(true)
                .createdAt(LocalDateTime.now())
                .build();
        return expedienteDocumentoRepository.save(doc);
    }

    @Override
    @Transactional(readOnly = true)
    public List<JustificacionAutorizadaDTO> listarJustificacionesAutorizadas(String estado) {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        boolean canReadForOc = hasAnyAuthority(auth, "POLIZA_OC_RECIBIR_JUSTIFICACION", "POLIZA_SERVICE_INTERNAL");
        return requisicionRepository.findAllByOrderByCreatedAtDesc().stream()
                .filter(req -> canReadForOc || canAccessRequisicion(req, auth))
                .filter(req -> estado == null || estado.isBlank()
                        || (req.getJustificacionEstado() != null && req.getJustificacionEstado().equalsIgnoreCase(estado.trim()))
                        || (req.getEstatusGlobal() != null && req.getEstatusGlobal().equalsIgnoreCase(estado.trim())))
                .map(this::toJustificacionAutorizadaDto)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public JustificacionAutorizadaDTO obtenerJustificacionAutorizada(Long requisicionId) {
        RequisicionEvaluacion req = getRequisicionOrThrow(requisicionId);
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        boolean canReadForOc = hasAnyAuthority(auth, "POLIZA_OC_RECIBIR_JUSTIFICACION", "POLIZA_SERVICE_INTERNAL");
        if (!canReadForOc && !canAccessRequisicion(req, auth)) {
            throw new AccessDeniedException("No tiene permisos para consultar esta justificación");
        }
        return toJustificacionAutorizadaDto(req);
    }

    private JustificacionAutorizadaDTO toJustificacionAutorizadaDto(RequisicionEvaluacion req) {
        List<CotizacionProveedor> cotizaciones = cotizacionRepository.findByRequisicionIdOrderByIdAsc(req.getId());
        CotizacionProveedor ganadora = cotizaciones.stream()
                .filter(c -> Boolean.TRUE.equals(c.getSeleccionada()))
                .findFirst()
                .orElse(cotizaciones.isEmpty() ? null : cotizaciones.get(0));

        JustificacionAutorizadaDTO.ProveedorSeleccionadoDTO proveedorDto = null;
        if (ganadora != null) {
            ProveedorPotencial prov = ganadora.getProveedorId() != null
                    ? proveedorRepository.findById(ganadora.getProveedorId()).orElse(null)
                    : null;
            String supCode = prov != null && prov.getSupplierCodeRef() != null
                    ? prov.getSupplierCodeRef() : req.getProveedorSeleccionadoCode();
            String erpRef = prov != null && prov.getErpIdQadRef() != null
                    ? prov.getErpIdQadRef() : req.getProveedorSeleccionadoErpId();
            proveedorDto = JustificacionAutorizadaDTO.ProveedorSeleccionadoDTO.builder()
                    .supplierCodeRef(supCode)
                    .erpIdQadRef(erpRef)
                    .rfc(prov != null ? prov.getRfc() : ganadora.getRfc())
                    .razonSocial(prov != null ? prov.getRazonSocial() : ganadora.getProveedorNombre())
                    .existeEnGraphite(prov != null ? Boolean.TRUE.equals(prov.getExisteEnGraphite())
                            : (supCode != null && !supCode.isBlank()))
                    .build();
        }

        PartidaPresupuestal partida = req.getPartidaPresupuestalId() != null
                ? partidaRepository.findById(req.getPartidaPresupuestalId()).orElse(null)
                : null;
        BigDecimal importe = req.getMontoEvaluado() != null ? req.getMontoEvaluado() : req.getMontoEstimado();
        List<JustificacionAutorizadaDTO.PartidaJustificacionDTO> partidas = partida != null
                ? List.of(JustificacionAutorizadaDTO.PartidaJustificacionDTO.builder()
                        .partidaPresupuestalId(partida.getId())
                        .partidaPresupuestalClave(partida.getClavePartida())
                        .descripcion(partida.getNombrePartida())
                        .importe(importe)
                        .build())
                : List.of();

        List<ExpedienteDocumento> docs = expedienteDocumentoRepository
                .findByRequisicionIdAndActivoTrueOrderByCreatedAtDesc(req.getId());
        ExpedienteDocumento docJustificacion = docs.stream()
                .filter(d -> "JUSTIFICACION_PDF".equalsIgnoreCase(d.getTipoDocumento()))
                .findFirst()
                .orElse(docs.isEmpty() ? null : docs.get(0));

        JustificacionAutorizadaDTO.DocumentoJustificacionDTO docDto = docJustificacion != null
                ? JustificacionAutorizadaDTO.DocumentoJustificacionDTO.builder()
                        .documentoId(docJustificacion.getId())
                        .nombreArchivo(docJustificacion.getNombreArchivo())
                        .contentType(docJustificacion.getContentType())
                        .sha256Hash(docJustificacion.getSha256Hash())
                        .build()
                : null;

        return JustificacionAutorizadaDTO.builder()
                .justificacionId(req.getId())
                .folioRequisicion(req.getFolio())
                .estado(req.getJustificacionEstado() != null ? req.getJustificacionEstado() : req.getEstatusGlobal())
                .empresaCodigo(req.getEmpresaCodigo())
                .empresaNombre(req.getEmpresaNombre())
                .centroCostoClave(req.getCentroCostoClave())
                .proveedor(proveedorDto)
                .partidas(partidas)
                .importeTotal(importe)
                .moneda(req.getMoneda())
                .condicionesComerciales(req.getCondicionesComerciales())
                .documentoJustificacion(docDto)
                .workflowCorrelacion(JustificacionAutorizadaDTO.WorkflowCorrelacionDTO.builder()
                        .applicationCode("POLIZA_ELECTRONICA")
                        .evaluacionProcessInstanceId(req.getProcessInstanceId())
                        .evaluacionBusinessKey(req.getWorkflowBusinessKey() != null ? req.getWorkflowBusinessKey() : req.getFolio())
                        .build())
                .build();
    }

    private boolean hasAnyAuthority(Authentication auth, String... expected) {
        if (auth == null || !auth.isAuthenticated() || auth.getAuthorities() == null) {
            return false;
        }
        Set<String> granted = auth.getAuthorities().stream()
                .map(GrantedAuthority::getAuthority)
                .collect(java.util.stream.Collectors.toSet());
        for (String exp : expected) {
            if (granted.contains(exp)) {
                return true;
            }
        }
        return false;
    }

    @Override
    @Transactional(readOnly = true)
    public RequisicionDetalleResponse obtenerDetalleRequisicion(Long requisicionId) {
        RequisicionEvaluacion req = getRequisicionOrThrow(requisicionId);
        assertCanAccessRequisicion(req);
        List<CotizacionProveedor> cotizaciones = cotizacionRepository.findByRequisicionIdOrderByIdAsc(requisicionId);
        PartidaPresupuestal partida = req.getPartidaPresupuestalId() != null
                ? partidaRepository.findById(req.getPartidaPresupuestalId()).orElse(null)
                : null;
        List<BitacoraAprobacionNegocio> bitacora = bitacoraRepository.findByRequisicionIdOrderByCreatedAtAsc(requisicionId);

        Map<String, Object> wfInstance = null;
        if (req.getProcessInstanceId() != null && !req.getProcessInstanceId().isBlank()) {
            try {
                wfInstance = workflowClient.getInstance(req.getProcessInstanceId());
            } catch (Exception e) {
                log.debug("ms-workflow no disponible al consultar detalle de instancia {}: {}", req.getProcessInstanceId(), e.getMessage());
            }
        }

        int pendingOutbox = (int) outboxRepository.findByAggregateIdOrderByCreatedAtAsc(String.valueOf(requisicionId))
                .stream()
                .filter(ev -> !"PROCESSED".equalsIgnoreCase(ev.getStatus()))
                .count();

        return RequisicionDetalleResponse.builder()
                .requisicion(req)
                .cotizaciones(cotizaciones)
                .partidaPresupuestal(partida)
                .bitacoraAprobaciones(bitacora)
                .workflowInstance(wfInstance)
                .pendingOutboxEvents(pendingOutbox)
                .build();
    }

    @Override
    @Transactional
    public RequisicionDetalleResponse crearRequisicionEIniciarFlujo(CrearRequisicionRequest request, String username) {
        String folio = String.format("REQ-2026-%04d", requisicionRepository.count() + 1);
        boolean existeContrato = Boolean.TRUE.equals(request.getExisteContrato());
        String moneda = (request.getMoneda() != null && !request.getMoneda().isBlank()) ? request.getMoneda().trim().toUpperCase() : "MXN";
        String ccClave = request.getCentroCostoClave().trim();

        CentroCosto centroCosto = centroCostoRepository.findByClave(ccClave)
                .filter(cc -> Boolean.TRUE.equals(cc.getActivo()))
                .orElseThrow(() -> new BusinessException("El centro de costos '" + ccClave + "' no existe o no está activo en el catálogo corporativo."));

        assertCanUseCentroCosto(centroCosto);

        String empresaCodigoFinal;
        String empresaNombreFinal;
        if (request.getEmpresaClave() != null && !request.getEmpresaClave().isBlank()) {
            String empClaveReq = request.getEmpresaClave().trim();
            Empresa empresa = empresaRepository.findByClaveIgnoreCase(empClaveReq)
                    .filter(e -> Boolean.TRUE.equals(e.getActivo()))
                    .orElseThrow(() -> new BusinessException(
                            "La empresa '" + empClaveReq + "' no existe o no está activa en el catálogo corporativo."));

            String ccEmp = centroCosto.getEmpresaClave() != null ? centroCosto.getEmpresaClave().trim() : "";
            if (!ccEmp.equalsIgnoreCase(empresa.getClave().trim())) {
                throw new BusinessException(
                        "La combinación empresa '" + empresa.getClave() + "' con el centro de costos '" + ccClave
                                + "' no cuenta con correspondencia confirmada en la matriz corporativa.");
            }
            empresaCodigoFinal = empresa.getClave();
            empresaNombreFinal = empresa.getRazonSocial();
        } else {
            empresaCodigoFinal = centroCosto.getEmpresaClave();
            empresaNombreFinal = empresaRepository.findByClaveIgnoreCase(empresaCodigoFinal)
                    .map(Empresa::getRazonSocial)
                    .orElse(empresaCodigoFinal);
        }

        if (centroCosto.getResponsableUsername() == null
                || centroCosto.getResponsableUsername().isBlank()
                || "SIN_ASIGNAR".equalsIgnoreCase(centroCosto.getResponsableUsername().trim())) {
            throw new BusinessException("El centro de costos '" + ccClave
                    + "' no tiene un responsable de autorización asignado. Solicite su asignación antes de crear la requisición.");
        }

        if (request.getMontoEstimado() == null || request.getMontoEstimado().compareTo(BigDecimal.ZERO) <= 0) {
            throw new BusinessException("El monto estimado debe ser mayor a cero.");
        }
        BigDecimal montoEstimadoNormalizado = request.getMontoEstimado().setScale(2, RoundingMode.HALF_UP);

        BigDecimal montoEvaluado = existeContrato && request.getContratoPrecio() != null
                ? request.getContratoPrecio().setScale(2, RoundingMode.HALF_UP)
                : montoEstimadoNormalizado;

        RequisicionEvaluacion req = RequisicionEvaluacion.builder()
                .folio(folio)
                .solicitanteUsername(username != null && !username.isBlank() ? username : "salvador.cisneros")
                .empresaCodigo(empresaCodigoFinal)
                .empresaNombre(empresaNombreFinal)
                .centroCostoClave(ccClave)
                .registroCcCreado(true)
                .tituloNecesidad(request.getTituloNecesidad().trim())
                .descripcionNecesidad(request.getDescripcionNecesidad().trim())
                .alcanceTecnico(request.getAlcanceTecnico().trim())
                .moneda(moneda)
                .montoEstimado(montoEstimadoNormalizado)
                .existeContrato(existeContrato)
                .contratoNumero(request.getContratoNumero())
                .contratoProveedorNombre(request.getContratoProveedorNombre())
                .contratoRfc(request.getContratoRfc())
                .contratoPrecio(request.getContratoPrecio())
                .contratoMontoIva(request.getContratoMontoIva())
                .contratoDiasCredito(request.getContratoDiasCredito())
                .contratoCondicionesComerciales(request.getContratoCondicionesComerciales())
                .contratoFuenteExtraccion(existeContrato ? "PENDING_EXTRACTION" : null)
                .existenTresCotizaciones(false)
                .proveedorSeleccionadoNombre(existeContrato ? request.getContratoProveedorNombre() : null)
                .montoEvaluado(montoEvaluado)
                .excedeONoExistePpto(false)
                .formatoJustificacionGenerado(false)
                .etapaActual(existeContrato ? "SELECCIONA_PARTIDA_PPTO_CONTRATO" : "CARGA_COTIZACIONES")
                .estatusGlobal("EN_PROCESO")
                .workflowSyncStatus("PENDING_SYNC")
                .versionLock(0L)
                .createdAt(LocalDateTime.now())
                .updatedAt(LocalDateTime.now())
                .build();

        RequisicionEvaluacion saved = requisicionRepository.save(req);

        registrarBitacora(saved.getId(), "INICIO_REQUISICION", "CREATED",
                saved.getSolicitanteUsername(), "ROLE_SOLICITANTE",
                "Identifica Necesidad, Define Alcance, Crea Requisición y Registro en CC " + saved.getCentroCostoClave());

        // Sincronizar con ms-workflow (con respaldo en Transactional Outbox si ms-workflow está fuera de servicio)
        sincronizarInicioConWorkflow(saved);

        return obtenerDetalleRequisicion(saved.getId());
    }

    @Override
    public ExtraccionDocumentoIADTO extraerDatosPdf(byte[] pdfBytes, String fileName, String tipoDocumento) {
        return openAiService.extraerDesdePdf(pdfBytes, fileName, tipoDocumento != null ? tipoDocumento : "COTIZACION");
    }

    @Override
    @Transactional
    public RequisicionDetalleResponse agregarCotizacion(Long requisicionId, RegistrarCotizacionRequest request, String username) {
        RequisicionEvaluacion req = getRequisicionOrThrow(requisicionId);
        assertCanAccessRequisicion(req);
        BigDecimal precio = request.getPrecio().setScale(2, RoundingMode.HALF_UP);
        BigDecimal iva = request.getMontoIva().setScale(2, RoundingMode.HALF_UP);

        CotizacionProveedor cot = CotizacionProveedor.builder()
                .requisicionId(requisicionId)
                .proveedorId(request.getProveedorId())
                .proveedorNombre(request.getProveedorNombre().trim())
                .rfc(request.getRfc().trim().toUpperCase())
                .archivoNombre(request.getArchivoNombre())
                .moneda(request.getMoneda() != null && !request.getMoneda().isBlank() ? request.getMoneda().trim().toUpperCase() : req.getMoneda())
                .precio(precio)
                .montoIva(iva)
                .totalConIva(precio.add(iva))
                .tiempoEntrega(request.getTiempoEntrega().trim())
                .condicionesComerciales(request.getCondicionesComerciales().trim())
                .diasCredito(request.getDiasCredito())
                .cumplimientoFiscalLegal(request.getCumplimientoFiscalLegal().trim())
                .fuenteExtraccion(request.getFuenteExtraccion() != null ? request.getFuenteExtraccion() : "MANUAL")
                .seleccionada(false)
                .createdAt(LocalDateTime.now())
                .build();
        cotizacionRepository.save(cot);

        List<CotizacionProveedor> todas = cotizacionRepository.findByRequisicionIdOrderByIdAsc(requisicionId);
        boolean existenTres = todas.size() >= 3;
        req.setExistenTresCotizaciones(existenTres);
        req.setEtapaActual(existenTres ? "COMPLETA_DATOS_EVALUACION" : "REQUIERE_3_COTIZACIONES_O_EXCEPCION");
        req.setUpdatedAt(LocalDateTime.now());
        requisicionRepository.save(req);

        registrarBitacora(requisicionId, "CARGA_COTIZACION", "UPLOADED", username, "ROLE_SOLICITANTE",
                "Cotización cargada y extraída: " + cot.getProveedorNombre() + " ($" + cot.getPrecio() + " " + cot.getMoneda() + ")");

        if (existenTres) {
            avanzarWorkflowHastaActividad(req, "ut_completa_datos_evaluacion",
                    Map.of("cantidadCotizaciones", todas.size(), "existenTresCotizaciones", true), username, "ROLE_SOLICITANTE");
        }

        return obtenerDetalleRequisicion(requisicionId);
    }

    @Override
    @Transactional
    public RequisicionDetalleResponse registrarJustificacionExcepcion(Long requisicionId, String justificacionExcepcion, String username) {
        if (justificacionExcepcion == null || justificacionExcepcion.isBlank()) {
            throw new BusinessException("La justificación de excepción es obligatoria cuando existen menos de 3 cotizaciones");
        }
        RequisicionEvaluacion req = getRequisicionOrThrow(requisicionId);
        assertCanAccessRequisicion(req);
        List<CotizacionProveedor> todas = cotizacionRepository.findByRequisicionIdOrderByIdAsc(requisicionId);
        if (todas.isEmpty()) {
            throw new BusinessException("Debe cargar al menos 1 cotización antes de registrar la justificación de excepción");
        }

        req.setJustificacionExcepcion(justificacionExcepcion.trim());
        req.setExistenTresCotizaciones(false);
        req.setEtapaActual("COMPLETA_DATOS_EVALUACION");
        req.setUpdatedAt(LocalDateTime.now());
        requisicionRepository.save(req);

        registrarBitacora(requisicionId, "JUSTIFICACION_EXCEPCION", "COMPLETED", username, "ROLE_SOLICITANTE",
                "Excepción (<3 cotizaciones) justificada: " + justificacionExcepcion.trim());

        avanzarWorkflowHastaActividad(req, "ut_completa_datos_evaluacion",
                Map.of(
                        "cantidadCotizaciones", todas.size(),
                        "existenTresCotizaciones", false,
                        "justificacionExcepcion", justificacionExcepcion.trim()
                ),
                username, "ROLE_SOLICITANTE");

        return obtenerDetalleRequisicion(requisicionId);
    }

    @Override
    @Transactional
    public RequisicionDetalleResponse completarDatosTecnicosYGenerarMatriz(
            Long requisicionId,
            List<CompletarDatosTecnicosRequest> evaluaciones,
            String username) {

        RequisicionEvaluacion req = getRequisicionOrThrow(requisicionId);
        assertCanAccessRequisicion(req);
        List<CotizacionProveedor> cotizaciones = cotizacionRepository.findByRequisicionIdOrderByIdAsc(requisicionId);
        if (cotizaciones.isEmpty()) {
            throw new BusinessException("No existen cotizaciones registradas para generar la matriz comparativa");
        }
        if (cotizaciones.size() < 3 && (req.getJustificacionExcepcion() == null || req.getJustificacionExcepcion().isBlank())) {
            throw new BusinessException("Se requieren mínimo 3 cotizaciones o registrar la Justificación de Excepción");
        }

        Map<Long, CompletarDatosTecnicosRequest> evalMap = new HashMap<>();
        if (evaluaciones != null) {
            for (CompletarDatosTecnicosRequest ev : evaluaciones) {
                evalMap.put(ev.getCotizacionId(), ev);
            }
        }

        BigDecimal minPrecio = cotizaciones.stream()
                .map(CotizacionProveedor::getPrecio)
                .min(BigDecimal::compareTo)
                .orElse(BigDecimal.ONE);

        CotizacionProveedor ganadora = null;
        BigDecimal maxPuntaje = BigDecimal.valueOf(-1);

        for (CotizacionProveedor c : cotizaciones) {
            CompletarDatosTecnicosRequest ev = evalMap.get(c.getId());
            int calTec = ev != null && ev.getCalidadTecnica() != null ? ev.getCalidadTecnica() : (c.getCalidadTecnica() != null ? c.getCalidadTecnica() : 85);
            int capOp = ev != null && ev.getCapacidadOperativa() != null ? ev.getCapacidadOperativa() : (c.getCapacidadOperativa() != null ? c.getCapacidadOperativa() : 85);
            int exp = ev != null && ev.getExperiencia() != null ? ev.getExperiencia() : (c.getExperiencia() != null ? c.getExperiencia() : 85);
            String gar = ev != null && ev.getGarantia() != null ? ev.getGarantia() : (c.getGarantia() != null ? c.getGarantia() : "12 meses de garantía en sitio");

            c.setCalidadTecnica(calTec);
            c.setCapacidadOperativa(capOp);
            c.setExperiencia(exp);
            c.setGarantia(gar);
            if (ev != null && ev.getObservaciones() != null) {
                c.setObservaciones(ev.getObservaciones());
            }

            BigDecimal pTecnico = BigDecimal.valueOf(calTec + capOp + exp)
                    .divide(BigDecimal.valueOf(3), 2, RoundingMode.HALF_UP);

            BigDecimal pEconomico = c.getPrecio().compareTo(BigDecimal.ZERO) > 0
                    ? minPrecio.multiply(BigDecimal.valueOf(100)).divide(c.getPrecio(), 2, RoundingMode.HALF_UP)
                    : BigDecimal.valueOf(100);

            // Ponderación corporativa: 50% Económica + 50% Técnica
            BigDecimal pTotal = pEconomico.multiply(new BigDecimal("0.50"))
                    .add(pTecnico.multiply(new BigDecimal("0.50")))
                    .setScale(2, RoundingMode.HALF_UP);

            c.setPuntajeEconomico(pEconomico);
            c.setPuntajeTecnico(pTecnico);
            c.setPuntajeTotal(pTotal);
            c.setSeleccionada(false);

            if (pTotal.compareTo(maxPuntaje) > 0) {
                maxPuntaje = pTotal;
                ganadora = c;
            }
        }

        if (ganadora != null) {
            ganadora.setSeleccionada(true);
            req.setCotizacionSeleccionadaId(ganadora.getId());
            req.setProveedorSeleccionadoNombre(ganadora.getProveedorNombre());
            req.setMontoEvaluado(ganadora.getPrecio());
            req.setMoneda(ganadora.getMoneda());
        }
        cotizacionRepository.saveAll(cotizaciones);

        req.setEtapaActual("SELECCIONA_PARTIDA_PPTO");
        req.setUpdatedAt(LocalDateTime.now());
        requisicionRepository.save(req);

        registrarBitacora(requisicionId, "MATRIZ_COMPARATIVA", "GENERATED", username, "ROLE_SOLICITANTE",
                "Matriz comparativa generada. Proveedor mejor evaluado: "
                        + (ganadora != null ? ganadora.getProveedorNombre() + " (Puntaje: " + ganadora.getPuntajeTotal() + ")" : "N/A"));

        avanzarWorkflowHastaActividad(req, "ut_selecciona_partida_ppto_cotizacion",
                Map.of("matrizGenerada", true), username, "ROLE_SOLICITANTE");

        return obtenerDetalleRequisicion(requisicionId);
    }

    @Override
    @Transactional
    public RequisicionDetalleResponse seleccionarPartidaPresupuestal(
            Long requisicionId,
            SeleccionarPartidaPptoRequest request,
            String username) {

        RequisicionEvaluacion req = getRequisicionOrThrow(requisicionId);
        assertCanAccessRequisicion(req);
        contratoDocumentalService.assertContratoValidadoParaContinuar(req);

        if (request.getCotizacionSeleccionadaId() != null && !Boolean.TRUE.equals(req.getExisteContrato())) {
            List<CotizacionProveedor> cotizaciones = cotizacionRepository.findByRequisicionIdOrderByIdAsc(requisicionId);
            for (CotizacionProveedor c : cotizaciones) {
                boolean isSel = c.getId().equals(request.getCotizacionSeleccionadaId());
                c.setSeleccionada(isSel);
                if (isSel) {
                    req.setCotizacionSeleccionadaId(c.getId());
                    req.setProveedorSeleccionadoNombre(c.getProveedorNombre());
                    req.setMontoEvaluado(c.getPrecio());
                    req.setMoneda(c.getMoneda());
                }
            }
            cotizacionRepository.saveAll(cotizaciones);
        }

        PartidaPresupuestal partida = null;
        boolean creadaNueva = false;

        if (Boolean.TRUE.equals(request.getCrearNuevaPartida())) {
            String claveNueva = (request.getNuevaPartidaClave() != null && !request.getNuevaPartidaClave().isBlank())
                    ? request.getNuevaPartidaClave().trim()
                    : "PPTO-" + req.getCentroCostoClave() + "-2026-N" + (partidaRepository.count() + 1);
            BigDecimal asignado = request.getNuevaPartidaMontoAsignado() != null ? request.getNuevaPartidaMontoAsignado() : BigDecimal.ZERO;

            partida = PartidaPresupuestal.builder()
                    .clavePartida(claveNueva)
                    .nombrePartida(request.getNuevaPartidaNombre() != null ? request.getNuevaPartidaNombre().trim() : "Partida Especial " + req.getFolio())
                    .centroCostoClave(req.getCentroCostoClave())
                    .anioFiscal(2026)
                    .moneda(req.getMoneda())
                    .montoAsignado(asignado)
                    .montoComprometido(BigDecimal.ZERO)
                    .montoEjercido(BigDecimal.ZERO)
                    .montoDisponible(asignado)
                    .creadaEnEvaluacion(true)
                    .activa(true)
                    .createdAt(LocalDateTime.now())
                    .build();
            partida = partidaRepository.save(partida);
            creadaNueva = true;
        } else if (request.getPartidaPresupuestalId() != null) {
            partida = partidaRepository.findById(request.getPartidaPresupuestalId())
                    .orElseThrow(() -> new ResourceNotFoundException("Partida presupuestal no encontrada"));
            String monedaReq = req.getMoneda() != null ? req.getMoneda().trim().toUpperCase(Locale.ROOT) : "";
            String monedaPartida = partida.getMoneda() != null ? partida.getMoneda().trim().toUpperCase(Locale.ROOT) : "";
            if (!monedaReq.isBlank() && !monedaPartida.isBlank() && !monedaReq.equals(monedaPartida)) {
                throw new BusinessException(
                        "La moneda de la partida presupuestal (" + monedaPartida
                                + ") no coincide con la moneda de la requisición (" + monedaReq
                                + "). No se permite comparar importes en monedas distintas sin una regla oficial de conversión.");
            }
        }

        BigDecimal montoRequerido = req.getMontoEvaluado() != null ? req.getMontoEvaluado()
                : (req.getMontoEstimado() != null ? req.getMontoEstimado() : BigDecimal.ZERO);

        boolean excedeONoExiste = (partida == null)
                || creadaNueva
                || partida.getMontoDisponible().compareTo(montoRequerido) < 0;

        req.setPartidaPresupuestalId(partida != null ? partida.getId() : null);
        req.setPartidaPresupuestalClave(partida != null ? partida.getClavePartida() : "SIN_PARTIDA_PPTO");
        req.setExcedeONoExistePpto(excedeONoExiste);
        if (request.getJustificacionSeleccion() != null) {
            req.setJustificacionSeleccion(request.getJustificacionSeleccion().trim());
        }

        if (Boolean.TRUE.equals(req.getExisteContrato())) {
            req.setEtapaActual(excedeONoExiste ? "AUTORIZACION_ESPECIAL_CONTRATO" : "AUTORIZACION_JEFE_CC_CONTRATO");
            avanzarWorkflowHastaActividad(req,
                    excedeONoExiste ? "ut_autorizacion_especial_contrato" : "ut_autorizacion_jefe_cc_contrato",
                    Map.of("excedePpto", excedeONoExiste), username, "ROLE_SOLICITANTE");
        } else {
            req.setEtapaActual(excedeONoExiste ? "AUTORIZACION_ESPECIAL" : "AUTORIZACION_JEFE_CC");
            avanzarWorkflowHastaActividad(req,
                    excedeONoExiste ? "ut_autorizacion_especial_cotizacion" : "ut_autorizacion_jefe_cc_cotizacion",
                    Map.of("excedeONoExistePpto", excedeONoExiste), username, "ROLE_SOLICITANTE");
        }

        req.setUpdatedAt(LocalDateTime.now());
        requisicionRepository.save(req);

        registrarBitacora(requisicionId, "VALIDACION_PRESUPUESTAL", excedeONoExiste ? "EXCEPCION_PPTO" : "OK_PPTO",
                username, "ROLE_SOLICITANTE",
                "Partida: " + req.getPartidaPresupuestalClave()
                        + " | Monto requerido: $" + montoRequerido
                        + (excedeONoExiste ? " (Excede o no existe PPTO -> Requiere Autorización Especial)" : " (Dentro de presupuesto)"));

        return obtenerDetalleRequisicion(requisicionId);
    }

    @Override
    @Transactional
    public RequisicionDetalleResponse ejecutarAutorizacion(
            Long requisicionId,
            EjecutarAutorizacionRequest request,
            String username,
            String roles) {

        RequisicionEvaluacion req = getRequisicionOrThrow(requisicionId);
        assertCanAccessRequisicion(req);
        contratoDocumentalService.assertContratoValidadoParaContinuar(req);
        if (username != null && username.equalsIgnoreCase(req.getSolicitanteUsername())) {
            throw new AccessDeniedException("El solicitante no puede autoaprobar o autorizar su propia requisición");
        }
        if (req.getEtapaActual() == null || !req.getEtapaActual().startsWith("AUTORIZACION_")) {
            throw new BusinessException("La requisición no se encuentra en una etapa de autorización");
        }
        String action = request.getAction().trim().toUpperCase();
        if (("REJECT".equals(action) || "RETURN".equals(action))
                && (request.getComment() == null || request.getComment().isBlank())) {
            throw new BusinessException("El comentario es obligatorio al rechazar o devolver una autorización");
        }

        String etapaAnterior = req.getEtapaActual();
        boolean aprobado = "APPROVE".equals(action);

        // Sincronizar con la tarea activa en ms-workflow
        sincronizarTareaAutorizacionConWorkflow(req, action, request.getComment(), username, roles);

        // Actualizar estado de negocio local en consonancia con el flujo BPMN oficial
        if ("COMPLETED".equalsIgnoreCase(req.getEstatusGlobal())) {
            req.setFormatoJustificacionGenerado(true);
            comprometerPresupuestoSiAplica(req);
        }

        registrarBitacora(requisicionId, etapaAnterior, action, username, roles,
                request.getComment() != null ? request.getComment() : (aprobado ? "Autorizado" : "Rechazado/Devuelto"));

        return obtenerDetalleRequisicion(requisicionId);
    }

    @Override
    @Transactional(readOnly = true)
    public byte[] descargarFormatoJustificacionPdf(Long requisicionId) {
        RequisicionEvaluacion req = getRequisicionOrThrow(requisicionId);
        assertCanAccessRequisicion(req);
        List<CotizacionProveedor> cotizaciones = cotizacionRepository.findByRequisicionIdOrderByIdAsc(requisicionId);
        PartidaPresupuestal partida = req.getPartidaPresupuestalId() != null
                ? partidaRepository.findById(req.getPartidaPresupuestalId()).orElse(null)
                : null;
        List<BitacoraAprobacionNegocio> bitacora = bitacoraRepository.findByRequisicionIdOrderByCreatedAtAsc(requisicionId);
        return pdfGeneratorService.generarFormatoJustificacionPdf(req, cotizaciones, partida, bitacora);
    }

    @Override
    @Transactional
    public int procesarEventosOutboxPendientes() {
        List<OutboxEvent> pending = outboxRepository.findByStatusInAndNextAttemptAtBeforeOrderByCreatedAtAsc(
                List.of("PENDING", "RETRY"), LocalDateTime.now());
        int processedCount = 0;

        for (OutboxEvent ev : pending) {
            try {
                Map<String, Object> payload = objectMapper.readValue(ev.getPayloadJson(), new TypeReference<>() {});
                if ("START_WORKFLOW".equals(ev.getEventType())) {
                    Long reqId = Long.valueOf(ev.getAggregateId());
                    RequisicionEvaluacion req = requisicionRepository.findById(reqId).orElse(null);
                    if (req != null) {
                        Map<String, Object> wfResp = workflowClient.startProcessInstance(
                                req.getFolio(),
                                String.valueOf(req.getId()),
                                req.getCentroCostoClave(),
                                ev.getIdempotencyKey(),
                                req.getSolicitanteUsername(),
                                payload);
                        String pid = String.valueOf(wfResp.get("processInstanceId"));
                        req.setProcessInstanceId(pid);
                        req.setWorkflowSyncStatus("SYNCED");
                        requisicionRepository.save(req);

                        // Avanzar automáticamente las 3 tareas iniciales ya capturadas en el alta de la requisición
                        avanzarPasosInicialesRequisicion(req);
                    }
                }
                ev.setStatus("PROCESSED");
                ev.setProcessedAt(LocalDateTime.now());
                ev.setLastError(null);
                outboxRepository.save(ev);
                processedCount++;
            } catch (Exception e) {
                int attempts = ev.getAttempts() + 1;
                ev.setAttempts(attempts);
                ev.setLastError(e.getMessage() != null && e.getMessage().length() > 900 ? e.getMessage().substring(0, 900) : e.getMessage());
                if (attempts >= ev.getMaxAttempts()) {
                    ev.setStatus("FAILED");
                } else {
                    ev.setStatus("RETRY");
                    ev.setNextAttemptAt(LocalDateTime.now().plusSeconds(15L * attempts));
                }
                outboxRepository.save(ev);
            }
        }
        return processedCount;
    }

    @Override
    @Transactional(readOnly = true)
    public List<OutboxEvent> listarEventosOutbox() {
        return outboxRepository.findAll();
    }

    // =========================================================================
    // MÉTODOS PRIVADOS DE COORDINACIÓN CON MS-WORKFLOW Y OUTBOX
    // =========================================================================

    private void sincronizarInicioConWorkflow(RequisicionEvaluacion req) {
        if (req.getWorkflowIdempotencyKey() == null || req.getWorkflowIdempotencyKey().isBlank()) {
            req.setWorkflowIdempotencyKey("START:POLIZA_ELECTRONICA:REQUISICION:" + req.getId() + ":" + UUID.randomUUID());
            requisicionRepository.save(req);
        }
        String idemKey = req.getWorkflowIdempotencyKey();
        Map<String, Object> vars = Map.of(
                "folio", req.getFolio(),
                "tituloNecesidad", req.getTituloNecesidad(),
                "existeContrato", Boolean.TRUE.equals(req.getExisteContrato()),
                "costCenterCode", req.getCentroCostoClave()
        );

        try {
            Map<String, Object> wfResp = workflowClient.startProcessInstance(
                    req.getFolio(),
                    String.valueOf(req.getId()),
                    req.getCentroCostoClave(),
                    idemKey,
                    req.getSolicitanteUsername(),
                    vars);
            String pid = String.valueOf(wfResp.get("processInstanceId"));
            req.setProcessInstanceId(pid);
            req.setWorkflowSyncStatus("SYNCED");
            requisicionRepository.save(req);

            avanzarPasosInicialesRequisicion(req);
        } catch (Exception e) {
            log.warn("[OUTBOX] ms-workflow no disponible al iniciar requisición {}. Encolando en outbox_events: {}",
                    req.getFolio(), e.getMessage());
            encolarOutbox("REQUISICION", String.valueOf(req.getId()), "START_WORKFLOW", idemKey, vars, e.getMessage());
            req.setWorkflowSyncStatus("PENDING_OUTBOX");
            requisicionRepository.save(req);
        }
    }

    private void avanzarPasosInicialesRequisicion(RequisicionEvaluacion req) {
        if (req.getProcessInstanceId() == null) return;
        if (Boolean.TRUE.equals(req.getExisteContrato())) {
            avanzarWorkflowHastaActividad(req, "ut_selecciona_partida_ppto_contrato",
                    Map.of("existeContrato", true), req.getSolicitanteUsername(), "ROLE_SOLICITANTE");
        } else {
            avanzarWorkflowHastaActividad(req, "ut_carga_cotizaciones",
                    Map.of("existeContrato", false), req.getSolicitanteUsername(), "ROLE_SOLICITANTE");
        }
    }

    @SuppressWarnings("unchecked")
    private void avanzarWorkflowHastaActividad(RequisicionEvaluacion req,
                                               String targetActivityKey,
                                               Map<String, Object> vars,
                                               String user,
                                               String roles) {
        if (req.getProcessInstanceId() == null || req.getProcessInstanceId().isBlank()) {
            return;
        }
        try {
            for (int step = 0; step < 8; step++) {
                Map<String, Object> instance = workflowClient.getInstance(req.getProcessInstanceId());
                String currentAct = (String) instance.get("currentActivityId");
                String status = (String) instance.get("status");
                if ("COMPLETED".equalsIgnoreCase(status) || currentAct == null || currentAct.equals(targetActivityKey)) {
                    break;
                }
                List<Map<String, Object>> activeTasks = (List<Map<String, Object>>) instance.get("activeTasks");
                if (activeTasks == null || activeTasks.isEmpty()) {
                    break;
                }
                String taskId = String.valueOf(activeTasks.get(0).get("taskId"));
                workflowClient.completeTask(
                        taskId,
                        "COMPLETE",
                        "Avance automático de etapa en Póliza Electrónica",
                        UUID.randomUUID().toString(),
                        user,
                        roles,
                        vars);
            }
        } catch (Exception e) {
            log.warn("No se pudo avanzar instancia {} hasta {}: {}", req.getProcessInstanceId(), targetActivityKey, e.getMessage());
        }
    }

    @SuppressWarnings("unchecked")
    private void sincronizarTareaAutorizacionConWorkflow(RequisicionEvaluacion req,
                                                         String action,
                                                         String comment,
                                                         String user,
                                                         String roles) {
        if (req.getProcessInstanceId() == null || req.getProcessInstanceId().isBlank()) {
            throw new BusinessException("La requisición no tiene una instancia de workflow activa; no se permiten transiciones locales.");
        }
        try {
            Map<String, Object> instance = workflowClient.getInstance(req.getProcessInstanceId());
            List<Map<String, Object>> activeTasks = (List<Map<String, Object>>) instance.get("activeTasks");
            if (activeTasks == null || activeTasks.isEmpty()) {
                throw new BusinessException("No existen tareas activas en Flowable para la instancia " + req.getProcessInstanceId());
            }
            String taskId = String.valueOf(activeTasks.get(0).get("taskId"));
            Map<String, Object> updated = workflowClient.completeTask(
                    taskId,
                    action,
                    comment,
                    UUID.randomUUID().toString(),
                    user,
                    roles,
                    Map.of());
            String wfStatus = String.valueOf(updated.get("status"));
            String wfCurrentAct = (String) updated.get("currentActivityId");
            if ("COMPLETED".equalsIgnoreCase(wfStatus)) {
                req.setEstatusGlobal("APROBADA");
                req.setEtapaActual("FORMATO_JUSTIFICACION_GENERADO");
                req.setFormatoJustificacionGenerado(true);
            } else if (wfCurrentAct != null) {
                req.setEtapaActual(mapActivityToEtapaNegocio(wfCurrentAct));
            }
            req.setUpdatedAt(LocalDateTime.now());
            requisicionRepository.save(req);
        } catch (org.springframework.web.client.HttpClientErrorException.Unauthorized |
                 org.springframework.web.client.HttpClientErrorException.Forbidden ex) {
            throw new AccessDeniedException("Autorización rechazada por el motor de workflow: " + ex.getStatusCode(), ex);
        } catch (org.springframework.web.client.HttpClientErrorException ex) {
            throw new BusinessException("Conflicto de negocio en el motor de workflow: " + ex.getResponseBodyAsString());
        } catch (BusinessException | AccessDeniedException ex) {
            throw ex;
        } catch (Exception e) {
            throw new BusinessException("Motor de workflow no disponible; la autorización no fue aplicada y se conserva el estado actual.");
        }
    }

    private String mapActivityToEtapaNegocio(String activityId) {
        return switch (activityId) {
            case "ut_identifica_necesidad" -> "IDENTIFICA_NECESIDAD";
            case "ut_define_alcance" -> "DEFINE_ALCANCE";
            case "ut_crea_requisicion" -> "CREA_REQUISICION";
            case "ut_selecciona_partida_ppto_contrato", "ut_selecciona_crea_partida_ppto" -> "SELECCIONA_PARTIDA_PPTO_CONTRATO";
            case "ut_autorizacion_especial_contrato" -> "AUTORIZACION_ESPECIAL_CONTRATO";
            case "ut_autorizacion_jefe_cc_contrato" -> "AUTORIZACION_JEFE_CC_CONTRATO";
            case "ut_autorizacion_contraloria_contrato" -> "AUTORIZACION_CONTRALORIA_CONTRATO";
            case "ut_identifica_proveedores", "ut_solicita_cotizaciones", "ut_carga_cotizaciones" -> "CARGA_COTIZACIONES";
            case "ut_genera_justificacion_excepcion" -> "JUSTIFICACION_EXCEPCION";
            case "ut_completa_datos_evaluacion" -> "COMPLETA_DATOS_EVALUACION";
            case "ut_selecciona_partida_ppto_cotizacion" -> "SELECCIONA_PARTIDA_PPTO";
            case "ut_autorizacion_especial_cotizacion" -> "AUTORIZACION_ESPECIAL";
            case "ut_autorizacion_jefe_cc_cotizacion" -> "AUTORIZACION_JEFE_CC";
            case "ut_autorizacion_contraloria_cotizacion" -> "AUTORIZACION_CONTRALORIA";
            case "ut_autorizacion_direccion_cotizacion" -> "AUTORIZACION_DIRECCION";
            default -> activityId.toUpperCase();
        };
    }

    private void comprometerPresupuestoSiAplica(RequisicionEvaluacion req) {
        if (req.getPartidaPresupuestalId() != null && req.getMontoEvaluado() != null) {
            partidaRepository.findById(req.getPartidaPresupuestalId()).ifPresent(p -> {
                p.setMontoComprometido(p.getMontoComprometido().add(req.getMontoEvaluado()));
                BigDecimal nuevoDisp = p.getMontoDisponible().subtract(req.getMontoEvaluado());
                p.setMontoDisponible(nuevoDisp.compareTo(BigDecimal.ZERO) > 0 ? nuevoDisp : BigDecimal.ZERO);
                partidaRepository.save(p);
            });
        }
    }

    private void encolarOutbox(String aggType, String aggId, String eventType, String idemKey, Map<String, Object> payload, String err) {
        if (outboxRepository.findByIdempotencyKey(idemKey).isPresent()) {
            return;
        }
        String json = "{}";
        try {
            json = objectMapper.writeValueAsString(payload);
        } catch (Exception ignored) {
        }
        OutboxEvent ev = OutboxEvent.builder()
                .aggregateType(aggType)
                .aggregateId(aggId)
                .eventType(eventType)
                .idempotencyKey(idemKey)
                .payloadJson(json)
                .status("PENDING")
                .attempts(1)
                .maxAttempts(5)
                .nextAttemptAt(LocalDateTime.now().plusSeconds(10))
                .lastError(err)
                .correlationId(MDC.get(CorrelationIdFilter.MDC_KEY))
                .createdAt(LocalDateTime.now())
                .build();
        outboxRepository.save(ev);
    }

    private void registrarBitacora(Long requisicionId, String nivel, String accion, String user, String rol, String comentario) {
        BitacoraAprobacionNegocio bit = BitacoraAprobacionNegocio.builder()
                .requisicionId(requisicionId)
                .nivelAutorizacion(nivel)
                .accion(accion)
                .usuarioUsername(user != null ? user : "solicitante")
                .rolUsuario(rol)
                .comentario(comentario)
                .createdAt(LocalDateTime.now())
                .build();
        bitacoraRepository.save(bit);
    }

    private RequisicionEvaluacion getRequisicionOrThrow(Long id) {
        return requisicionRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Requisición de evaluación no encontrada con ID: " + id));
    }

    private void assertCanAccessRequisicion(RequisicionEvaluacion req) {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (!canAccessRequisicion(req, auth)) {
            throw new AccessDeniedException("No tiene permisos para acceder a esta requisición");
        }
    }

    private boolean canAccessRequisicion(RequisicionEvaluacion req, Authentication auth) {
        if (auth == null || !auth.isAuthenticated()) {
            return false;
        }
        Set<String> authorities = auth.getAuthorities().stream()
                .map(GrantedAuthority::getAuthority)
                .collect(java.util.stream.Collectors.toSet());

        if (authorities.contains("POLIZA_EV_REQUISICION_VER_TODAS")) {
            return true;
        }

        String username = auth.getName();
        boolean isOwner = req.getSolicitanteUsername() != null
                && username != null
                && req.getSolicitanteUsername().equalsIgnoreCase(username);

        if (authorities.contains("POLIZA_EV_REQUISICION_VER_CC")) {
            if (isOwner) {
                return true;
            }
            if (auth.getPrincipal() instanceof Jwt jwt) {
                Set<String> allowedCcs = extractClaimValues(jwt, "costCenters", "cost_centers", "centro_costo");
                if (!allowedCcs.isEmpty() && req.getCentroCostoClave() != null
                        && allowedCcs.contains(req.getCentroCostoClave())) {
                    return true;
                }
            }
            return false;
        }

        return isOwner;
    }

    private Set<String> extractClaimValues(Jwt jwt, String... claimNames) {
        Set<String> values = new java.util.HashSet<>();
        for (String name : claimNames) {
            Object claim = jwt.getClaim(name);
            if (claim instanceof Collection<?> col) {
                for (Object item : col) {
                    if (item != null) {
                        values.add(item.toString());
                    }
                }
            } else if (claim instanceof String str && !str.isBlank()) {
                for (String part : str.split(",")) {
                    if (!part.isBlank()) {
                        values.add(part.trim());
                    }
                }
            }
        }
        return values;
    }
}
