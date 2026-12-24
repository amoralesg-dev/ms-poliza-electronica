package com.rassini.poliza.contrato;

import com.rassini.poliza.entity.RequisicionEvaluacion;
import com.rassini.poliza.repository.ExpedienteDocumentoRepository;
import com.rassini.poliza.repository.RequisicionEvaluacionRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@TestPropertySource(properties = "app.storage.documents-path=./target/test-storage/documentos")
@Transactional
class ContratoDocumentalIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private RequisicionEvaluacionRepository requisicionRepository;

    @Autowired
    private ExpedienteDocumentoRepository expedienteDocumentoRepository;

    private RequisicionEvaluacion crearReqConContrato(String folio, String solicitante) {
        LocalDateTime now = LocalDateTime.now();
        return requisicionRepository.save(RequisicionEvaluacion.builder()
                .folio(folio)
                .solicitanteUsername(solicitante)
                .centroCostoClave("CC-3100")
                .empresaCodigo("RAS-PN")
                .empresaNombre("Rassini Piedras Negras")
                .registroCcCreado(false)
                .tituloNecesidad("Servicio con contrato vigente")
                .descripcionNecesidad("Soporte anual")
                .moneda("MXN")
                .montoEstimado(new BigDecimal("50000.00"))
                .existeContrato(true)
                .existenTresCotizaciones(false)
                .excedeONoExistePpto(false)
                .formatoJustificacionGenerado(false)
                .etapaActual("SELECCION_PARTIDA_PPTO")
                .estatusGlobal("EN_PROCESO")
                .workflowSyncStatus("SYNCED")
                .createdAt(now)
                .updatedAt(now)
                .build());
    }

    private byte[] minimalValidPdf() {
        return "%PDF-1.4\n1 0 obj\n<< /Type /Catalog >>\nendobj\n%%EOF\n".getBytes(StandardCharsets.US_ASCII);
    }

    private String sha256(byte[] data) throws Exception {
        MessageDigest md = MessageDigest.getInstance("SHA-256");
        byte[] digest = md.digest(data);
        StringBuilder sb = new StringBuilder();
        for (byte b : digest) sb.append(String.format("%02x", b));
        return sb.toString();
    }

    @Test
    void rechazaContratoFaltanteNoPdfYPdfMalformado() throws Exception {
        RequisicionEvaluacion req = crearReqConContrato("EVAL-CTR-001", "s2_solicitante");

        // 1. Archivo faltante / vacío
        MockMultipartFile empty = new MockMultipartFile("file", "vacio.pdf", "application/pdf", new byte[0]);
        mockMvc.perform(multipart("/api/v1/evaluacion-proveedores/requisiciones/{id}/contrato", req.getId())
                        .file(empty)
                        .with(jwt().jwt(j -> j.subject("s2_solicitante"))
                                .authorities(new SimpleGrantedAuthority("POLIZA_EV_REQUISICION_CREAR"))))
                .andExpect(status().isBadRequest());

        // 2. Archivo no PDF (.docx)
        MockMultipartFile notPdf = new MockMultipartFile("file", "contrato.docx", "application/octet-stream", "hola".getBytes());
        mockMvc.perform(multipart("/api/v1/evaluacion-proveedores/requisiciones/{id}/contrato", req.getId())
                        .file(notPdf)
                        .with(jwt().jwt(j -> j.subject("s2_solicitante"))
                                .authorities(new SimpleGrantedAuthority("POLIZA_EV_REQUISICION_CREAR"))))
                .andExpect(status().isBadRequest());

        // 3. Archivo .pdf malformado (sin firma %PDF-)
        MockMultipartFile badPdf = new MockMultipartFile("file", "falso.pdf", "application/pdf", "NO_ES_PDF".getBytes());
        mockMvc.perform(multipart("/api/v1/evaluacion-proveedores/requisiciones/{id}/contrato", req.getId())
                        .file(badPdf)
                        .with(jwt().jwt(j -> j.subject("s2_solicitante"))
                                .authorities(new SimpleGrantedAuthority("POLIZA_EV_REQUISICION_CREAR"))))
                .andExpect(status().isBadRequest());
    }

    @Test
    void cargaContratoValido_calculaSha256_conservaPdf_restringeAccesoYBloqueaContinuidad() throws Exception {
        RequisicionEvaluacion req = crearReqConContrato("EVAL-CTR-002", "s2_solicitante");
        byte[] pdfBytes = minimalValidPdf();
        String expectedSha = sha256(pdfBytes);

        MockMultipartFile validPdf = new MockMultipartFile("file", "contrato_vigente.pdf", "application/pdf", pdfBytes);

        MvcResult uploadResult = mockMvc.perform(multipart("/api/v1/evaluacion-proveedores/requisiciones/{id}/contrato", req.getId())
                        .file(validPdf)
                        .with(jwt().jwt(j -> j.subject("s2_solicitante"))
                                .authorities(new SimpleGrantedAuthority("POLIZA_EV_REQUISICION_CREAR"))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.tipoDocumento", is("CONTRATO_VIGENTE")))
                .andExpect(jsonPath("$.sha256Hash", is(expectedSha)))
                .andExpect(jsonPath("$.estadoValidacion", is("PENDING_EXTRACTION")))
                .andExpect(jsonPath("$.extraccion.precio.estado", is("NOT_EXTRACTED")))
                .andExpect(jsonPath("$.extraccion.vigenciaFin.estado", is("NOT_EXTRACTED")))
                .andReturn();

        Long docId = expedienteDocumentoRepository
                .findByRequisicionIdAndTipoDocumentoAndActivoTrue(req.getId(), "CONTRATO_VIGENTE")
                .get(0).getId();

        // Conservación y descarga del PDF original por usuario autorizado
        byte[] downloaded = mockMvc.perform(get("/api/v1/evaluacion-proveedores/requisiciones/{id}/contrato/{docId}/descargar",
                        req.getId(), docId)
                        .with(jwt().jwt(j -> j.subject("s2_solicitante"))
                                .authorities(new SimpleGrantedAuthority("POLIZA_EV_REQUISICION_VER_PROPIAS"))))
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.APPLICATION_PDF))
                .andReturn().getResponse().getContentAsByteArray();
        assertThat(downloaded).isEqualTo(pdfBytes);

        // Usuario distinto sin VER_TODAS recibe 403 al intentar descargar
        mockMvc.perform(get("/api/v1/evaluacion-proveedores/requisiciones/{id}/contrato/{docId}/descargar",
                        req.getId(), docId)
                        .with(jwt().jwt(j -> j.subject("otro_usuario"))
                                .authorities(new SimpleGrantedAuthority("POLIZA_EV_REQUISICION_VER_PROPIAS"))))
                .andExpect(status().isForbidden());

        // Bloqueo de continuidad a selección de presupuesto mientras estado sea PENDING_EXTRACTION
        mockMvc.perform(post("/api/v1/evaluacion-proveedores/requisiciones/{id}/presupuesto", req.getId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"partidaPresupuestalId\":1}")
                        .with(jwt().jwt(j -> j.subject("s2_solicitante"))
                                .authorities(
                                        new SimpleGrantedAuthority("POLIZA_EV_PARTIDA_SELECCIONAR"),
                                        new SimpleGrantedAuthority("POLIZA_EV_REQUISICION_VER_PROPIAS"))))
                .andExpect(status().isBadRequest());
    }
}
