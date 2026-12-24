package com.rassini.poliza;

import com.rassini.poliza.dto.JustificacionAutorizadaDTO;
import com.rassini.poliza.entity.ExpedienteDocumento;
import com.rassini.poliza.entity.ProveedorPotencial;
import com.rassini.poliza.entity.RequisicionEvaluacion;
import com.rassini.poliza.repository.ExpedienteDocumentoRepository;
import com.rassini.poliza.repository.ProveedorPotencialRepository;
import com.rassini.poliza.repository.RequisicionEvaluacionRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.test.context.ActiveProfiles;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class S0301DataModelIntegrationTest {

    @Autowired private RequisicionEvaluacionRepository requisicionRepository;
    @Autowired private ProveedorPotencialRepository proveedorRepository;
    @Autowired private ExpedienteDocumentoRepository expedienteRepository;

    @Test
    void migracionV5_persisteEmpresaReferenciasSuppliersExpedienteYContratoD2() {
        LocalDateTime now = LocalDateTime.now();

        ProveedorPotencial prov = proveedorRepository.save(ProveedorPotencial.builder()
                .codigoProveedor("PROV-S0301-TEST")
                .razonSocial("ATEB SERVICIOS SA DE CV")
                .rfc("ASE990101ABC")
                .existeEnGraphite(true)
                .supplierCodeRef("MX196486")
                .erpIdQadRef("60000123")
                .activo(true)
                .build());
        assertEquals("MX196486", prov.getSupplierCodeRef());
        assertEquals("60000123", prov.getErpIdQadRef());

        RequisicionEvaluacion req = requisicionRepository.save(RequisicionEvaluacion.builder()
                .folio("REQ-S0301-2026-001")
                .solicitanteUsername("s2_solicitante")
                .centroCostoClave("9079")
                .empresaCodigo("EAMARASA")
                .empresaNombre("Manufacturas Rassini")
                .registroCcCreado(true)
                .tituloNecesidad("Consultoría COFIDI 3")
                .descripcionNecesidad("Soporte fiscal CFDI 4.0")
                .moneda("MXN")
                .montoEstimado(new BigDecimal("6960.00"))
                .existeContrato(false)
                .existenTresCotizaciones(true)
                .proveedorSeleccionadoNombre("ATEB SERVICIOS SA DE CV")
                .proveedorSeleccionadoCode("MX196486")
                .proveedorSeleccionadoErpId("60000123")
                .condicionesComerciales("30 días crédito")
                .justificacionEstado("AUTORIZADA")
                .workflowBusinessKey("REQ-S0301-2026-001")
                .excedeONoExistePpto(false)
                .formatoJustificacionGenerado(true)
                .etapaActual("JUSTIFICACION_AUTORIZADA")
                .estatusGlobal("AUTORIZADA")
                .workflowSyncStatus("SYNCED")
                .createdAt(now)
                .updatedAt(now)
                .build());

        ExpedienteDocumento doc = expedienteRepository.save(ExpedienteDocumento.builder()
                .requisicionId(req.getId())
                .tipoDocumento("JUSTIFICACION_PDF")
                .nombreArchivo("justificacion_REQ-S0301-2026-001.pdf")
                .rutaAlmacenamiento("/expedientes/2026/REQ-S0301-2026-001/justificacion.pdf")
                .contentType("application/pdf")
                .tamanoBytes(24512L)
                .subidoPor("s2_solicitante")
                .activo(true)
                .createdAt(now)
                .build());

        List<ExpedienteDocumento> docs = expedienteRepository.findByRequisicionIdAndActivoTrueOrderByCreatedAtDesc(req.getId());
        assertEquals(1, docs.size());
        assertEquals("JUSTIFICACION_PDF", docs.get(0).getTipoDocumento());

        // Integridad referencial: FK impide insertar documento con requisicion_id inexistente
        assertThrows(DataIntegrityViolationException.class, () ->
                expedienteRepository.saveAndFlush(ExpedienteDocumento.builder()
                        .requisicionId(999999L)
                        .tipoDocumento("COTIZACION")
                        .nombreArchivo("huerfano.pdf")
                        .subidoPor("s2_solicitante")
                        .activo(true)
                        .createdAt(now)
                        .build()));

        // Contrato DTO preliminar para D2
        JustificacionAutorizadaDTO dto = JustificacionAutorizadaDTO.builder()
                .justificacionId(req.getId())
                .folioRequisicion(req.getFolio())
                .estado(req.getJustificacionEstado())
                .empresaCodigo(req.getEmpresaCodigo())
                .empresaNombre(req.getEmpresaNombre())
                .centroCostoClave(req.getCentroCostoClave())
                .importeTotal(req.getMontoEstimado())
                .moneda(req.getMoneda())
                .condicionesComerciales(req.getCondicionesComerciales())
                .documentoJustificacion(JustificacionAutorizadaDTO.DocumentoJustificacionDTO.builder()
                        .documentoId(doc.getId())
                        .nombreArchivo(doc.getNombreArchivo())
                        .contentType(doc.getContentType())
                        .build())
                .build();
        assertEquals("EAMARASA", dto.getEmpresaCodigo());
        assertEquals("AUTORIZADA", dto.getEstado());
    }
}
