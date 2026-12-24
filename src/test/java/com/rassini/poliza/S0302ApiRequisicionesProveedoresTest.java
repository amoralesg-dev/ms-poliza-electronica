package com.rassini.poliza;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.rassini.poliza.dto.CrearProveedorPotencialRequest;
import com.rassini.poliza.dto.RegistrarExpedienteDocumentoRequest;
import com.rassini.poliza.entity.CotizacionProveedor;
import com.rassini.poliza.entity.ProveedorPotencial;
import com.rassini.poliza.entity.RequisicionEvaluacion;
import com.rassini.poliza.repository.CotizacionProveedorRepository;
import com.rassini.poliza.repository.ProveedorPotencialRepository;
import com.rassini.poliza.repository.RequisicionEvaluacionRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import static org.hamcrest.Matchers.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class S0302ApiRequisicionesProveedoresTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private RequisicionEvaluacionRepository requisicionRepository;

    @Autowired
    private ProveedorPotencialRepository proveedorRepository;

    @Autowired
    private CotizacionProveedorRepository cotizacionRepository;

    private RequisicionEvaluacion buildRequisicion(String folio, String solicitante, String cc, String empresa, String estatus) {
        LocalDateTime now = LocalDateTime.now();
        return RequisicionEvaluacion.builder()
                .folio(folio)
                .solicitanteUsername(solicitante)
                .centroCostoClave(cc)
                .empresaCodigo(empresa)
                .empresaNombre("Empresa " + empresa)
                .registroCcCreado(false)
                .tituloNecesidad("Necesidad " + folio)
                .descripcionNecesidad("Descripción " + folio)
                .moneda("MXN")
                .montoEstimado(new BigDecimal("15000.00"))
                .existeContrato(false)
                .existenTresCotizaciones(false)
                .excedeONoExistePpto(false)
                .formatoJustificacionGenerado(false)
                .etapaActual("IDENTIFICACION_NECESIDAD")
                .estatusGlobal(estatus)
                .workflowSyncStatus("SYNCED")
                .createdAt(now)
                .updatedAt(now)
                .build();
    }

    @Test
    void listarRequisiciones_aplicaFiltrosYAlcanceRbac() throws Exception {
        requisicionRepository.save(buildRequisicion("EVAL-S0302-OWN", "s2_solicitante", "CC-3100", "RAS-PN", "EN_PROCESO"));
        requisicionRepository.save(buildRequisicion("EVAL-S0302-OTHER", "otro_usuario", "CC-4200", "RAS-FR", "AUTORIZADA"));

        mockMvc.perform(get("/api/v1/evaluacion-proveedores/requisiciones")
                        .with(jwt().jwt(j -> j.subject("s2_solicitante"))
                                .authorities(new SimpleGrantedAuthority("POLIZA_EV_REQUISICION_VER_PROPIAS"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].folio", hasItem("EVAL-S0302-OWN")))
                .andExpect(jsonPath("$[*].folio", not(hasItem("EVAL-S0302-OTHER"))));

        mockMvc.perform(get("/api/v1/evaluacion-proveedores/requisiciones")
                        .param("empresaCodigo", "RAS-FR")
                        .param("estatus", "AUTORIZADA")
                        .with(jwt().jwt(j -> j.subject("s2_contraloria"))
                                .authorities(new SimpleGrantedAuthority("POLIZA_EV_REQUISICION_VER_TODAS"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].folio", hasItem("EVAL-S0302-OTHER")))
                .andExpect(jsonPath("$[*].folio", not(hasItem("EVAL-S0302-OWN"))));
    }

    @Test
    void registrarProveedorPotencial_persisteReferenciasGraphiteQadYRechazaDuplicado() throws Exception {
        CrearProveedorPotencialRequest req = CrearProveedorPotencialRequest.builder()
                .codigoProveedor("PROV-S0302-01")
                .razonSocial("Servicios Industriales Norte S.A. de C.V.")
                .rfc("SIN010203ABC")
                .contactoNombre("Juan Pérez")
                .email("ventas@sinorte.mx")
                .categoria("Mantenimiento Industrial")
                .existeEnGraphite(true)
                .supplierCodeRef("GRP-SUP-8899")
                .erpIdQadRef("QAD-VEND-4455")
                .build();

        mockMvc.perform(post("/api/v1/evaluacion-proveedores/catalogos/proveedores-potenciales")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req))
                        .with(jwt().jwt(j -> j.subject("s2_comprador"))
                                .authorities(new SimpleGrantedAuthority("POLIZA_EV_PROVEEDORES_IDENTIFICAR"))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.codigoProveedor", is("PROV-S0302-01")))
                .andExpect(jsonPath("$.supplierCodeRef", is("GRP-SUP-8899")))
                .andExpect(jsonPath("$.erpIdQadRef", is("QAD-VEND-4455")));

        mockMvc.perform(post("/api/v1/evaluacion-proveedores/catalogos/proveedores-potenciales")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req))
                        .with(jwt().jwt(j -> j.subject("s2_comprador"))
                                .authorities(new SimpleGrantedAuthority("POLIZA_EV_PROVEEDORES_IDENTIFICAR"))))
                .andExpect(status().isBadRequest());
    }

    @Test
    void expedienteYJustificacionAutorizada_contratoD1HaciaD2() throws Exception {
        ProveedorPotencial prov = proveedorRepository.save(ProveedorPotencial.builder()
                .codigoProveedor("PROV-S0302-D2")
                .razonSocial("Proveedor Certificado D2 S.A.")
                .rfc("PCD990101XYZ")
                .existeEnGraphite(true)
                .supplierCodeRef("GRP-9001")
                .erpIdQadRef("QAD-9001")
                .activo(true)
                .build());

        RequisicionEvaluacion req = buildRequisicion("EVAL-S0302-JUST", "s2_solicitante", "CC-3100", "RAS-PN", "AUTORIZADA");
        req.setCondicionesComerciales("30 días crédito");
        req.setJustificacionEstado("AUTORIZADA");
        req.setProcessInstanceId("proc-s0302-001");
        req.setWorkflowBusinessKey("EVAL-S0302-JUST");
        req = requisicionRepository.save(req);

        cotizacionRepository.save(CotizacionProveedor.builder()
                .requisicionId(req.getId())
                .proveedorId(prov.getId())
                .proveedorNombre(prov.getRazonSocial())
                .rfc(prov.getRfc())
                .moneda("MXN")
                .precio(new BigDecimal("159482.76"))
                .montoIva(new BigDecimal("25517.24"))
                .totalConIva(new BigDecimal("185000.00"))
                .tiempoEntrega("15 días")
                .condicionesComerciales("30 días crédito")
                .diasCredito(30)
                .cumplimientoFiscalLegal("CUMPLE")
                .fuenteExtraccion("MANUAL")
                .seleccionada(true)
                .createdAt(LocalDateTime.now())
                .build());

        RegistrarExpedienteDocumentoRequest docReq = RegistrarExpedienteDocumentoRequest.builder()
                .tipoDocumento("JUSTIFICACION_PDF")
                .nombreArchivo("justificacion-EVAL-S0302-JUST.pdf")
                .rutaAlmacenamiento("file:///expedientes/EVAL-S0302-JUST.pdf")
                .contentType("application/pdf")
                .tamanoBytes(45120L)
                .sha256Hash("abcdef1234567890")
                .build();

        mockMvc.perform(post("/api/v1/evaluacion-proveedores/requisiciones/{id}/expediente", req.getId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(docReq))
                        .with(jwt().jwt(j -> j.subject("s2_solicitante"))
                                .authorities(
                                        new SimpleGrantedAuthority("POLIZA_EV_REQUISICION_CREAR"),
                                        new SimpleGrantedAuthority("POLIZA_EV_REQUISICION_VER_PROPIAS"))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.tipoDocumento", is("JUSTIFICACION_PDF")));

        mockMvc.perform(get("/api/v1/evaluacion-proveedores/requisiciones/{id}/expediente", req.getId())
                        .with(jwt().jwt(j -> j.subject("s2_solicitante"))
                                .authorities(new SimpleGrantedAuthority("POLIZA_EV_REQUISICION_VER_PROPIAS"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].nombreArchivo", is("justificacion-EVAL-S0302-JUST.pdf")));

        mockMvc.perform(get("/api/v1/evaluacion-proveedores/justificaciones/{id}", req.getId())
                        .with(jwt().jwt(j -> j.subject("s2_comprador"))
                                .authorities(new SimpleGrantedAuthority("POLIZA_OC_RECIBIR_JUSTIFICACION"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.folioRequisicion", is("EVAL-S0302-JUST")))
                .andExpect(jsonPath("$.empresaCodigo", is("RAS-PN")))
                .andExpect(jsonPath("$.proveedor.supplierCodeRef", is("GRP-9001")))
                .andExpect(jsonPath("$.proveedor.erpIdQadRef", is("QAD-9001")))
                .andExpect(jsonPath("$.proveedor.existeEnGraphite", is(true)))
                .andExpect(jsonPath("$.documentoJustificacion.nombreArchivo", is("justificacion-EVAL-S0302-JUST.pdf")))
                .andExpect(jsonPath("$.workflowCorrelacion.evaluacionProcessInstanceId", is("proc-s0302-001")));
    }
}
