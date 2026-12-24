package com.rassini.poliza;

import com.rassini.poliza.entity.RequisicionEvaluacion;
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
import java.util.List;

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
class S03ClosureSecurityAndResilienceTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private RequisicionEvaluacionRepository requisicionRepository;

    private RequisicionEvaluacion saveReq(String folio, String solicitante, String cc, String etapa) {
        LocalDateTime now = LocalDateTime.now();
        return requisicionRepository.save(RequisicionEvaluacion.builder()
                .folio(folio)
                .solicitanteUsername(solicitante)
                .centroCostoClave(cc)
                .empresaCodigo("RAS-PN")
                .empresaNombre("Rassini Piedras Negras")
                .registroCcCreado(false)
                .tituloNecesidad("Req " + folio)
                .descripcionNecesidad("Desc " + folio)
                .moneda("MXN")
                .montoEstimado(new BigDecimal("12000.00"))
                .existeContrato(false)
                .existenTresCotizaciones(false)
                .excedeONoExistePpto(false)
                .formatoJustificacionGenerado(false)
                .etapaActual(etapa)
                .estatusGlobal("EN_PROCESO")
                .workflowSyncStatus("SYNCED")
                .createdAt(now)
                .updatedAt(now)
                .build());
    }

    @Test
    void alcancesVerPropiasVerCcYVerTodas_aislamientoCorrecto() throws Exception {
        RequisicionEvaluacion r1 = saveReq("EVAL-SEC-CC1", "user_a", "CC-3100", "IDENTIFICACION_NECESIDAD");
        RequisicionEvaluacion r2 = saveReq("EVAL-SEC-CC2", "user_b", "CC-4200", "IDENTIFICACION_NECESIDAD");

        // VER_CC con claim costCenters=["CC-3100"] ve r1 pero NO r2
        mockMvc.perform(get("/api/v1/evaluacion-proveedores/requisiciones")
                        .with(jwt().jwt(j -> j.subject("jefe_cc_3100").claim("costCenters", List.of("CC-3100")))
                                .authorities(new SimpleGrantedAuthority("POLIZA_EV_REQUISICION_VER_CC"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].folio", hasItem("EVAL-SEC-CC1")))
                .andExpect(jsonPath("$[*].folio", not(hasItem("EVAL-SEC-CC2"))));

        // Acceso directo a detalle ajeno sin VER_TODAS -> 403
        mockMvc.perform(get("/api/v1/evaluacion-proveedores/requisiciones/{id}", r2.getId())
                        .with(jwt().jwt(j -> j.subject("user_a"))
                                .authorities(new SimpleGrantedAuthority("POLIZA_EV_REQUISICION_VER_PROPIAS"))))
                .andExpect(status().isForbidden());

        // VER_TODAS ve ambas
        mockMvc.perform(get("/api/v1/evaluacion-proveedores/requisiciones")
                        .with(jwt().jwt(j -> j.subject("s2_contraloria"))
                                .authorities(new SimpleGrantedAuthority("POLIZA_EV_REQUISICION_VER_TODAS"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].folio", hasItems("EVAL-SEC-CC1", "EVAL-SEC-CC2")));
    }

    @Test
    void segregacionDeFunciones_solicitanteNoPuedeAutoautorizarse() throws Exception {
        RequisicionEvaluacion req = saveReq("EVAL-SEC-SOD", "s2_solicitante", "CC-3100", "AUTORIZACION_JEFE_CC");

        mockMvc.perform(post("/api/v1/evaluacion-proveedores/requisiciones/{id}/autorizaciones", req.getId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"action\":\"APPROVE\",\"comment\":\"Autoaprobación\"}")
                        .with(jwt().jwt(j -> j.subject("s2_solicitante"))
                                .authorities(
                                        new SimpleGrantedAuthority("POLIZA_EV_AUT_JEFE_CC"),
                                        new SimpleGrantedAuthority("POLIZA_EV_REQUISICION_VER_PROPIAS"))))
                .andExpect(status().isForbidden());
    }

    @Test
    void reconciliacionOutbox_restringidaAAdministradores() throws Exception {
        mockMvc.perform(post("/api/v1/evaluacion-proveedores/outbox/sincronizar")
                        .with(jwt().jwt(j -> j.subject("s2_solicitante"))
                                .authorities(new SimpleGrantedAuthority("POLIZA_ACCESS"))))
                .andExpect(status().isForbidden());

        mockMvc.perform(post("/api/v1/evaluacion-proveedores/outbox/sincronizar")
                        .with(jwt().jwt(j -> j.subject("admin_poliza"))
                                .authorities(new SimpleGrantedAuthority("POLIZA_CONFIG_ADMIN"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.procesadosEnEjecucion", greaterThanOrEqualTo(0)));
    }
}
