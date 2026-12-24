package com.rassini.poliza;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.rassini.poliza.entity.CentroCosto;
import com.rassini.poliza.repository.CentroCostoRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;

import static org.hamcrest.Matchers.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class ObsScopeAndResponsableIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private CentroCostoRepository centroCostoRepository;

    @Autowired
    private ObjectMapper objectMapper;

    @BeforeEach
    void setUpCentrosCosto() {
        if (centroCostoRepository.findByClave("CC-CORP-T1").isEmpty()) {
            centroCostoRepository.save(CentroCosto.builder()
                    .clave("CC-CORP-T1")
                    .nombre("Centro Costo Corporativo Test")
                    .empresaClave("CORP")
                    .responsableUsername("s2_autorizador_cc")
                    .activo(true)
                    .ejercicioFiscal(2026)
                    .build());
        }
        if (centroCostoRepository.findByClave("CC-PN-T2").isEmpty()) {
            centroCostoRepository.save(CentroCosto.builder()
                    .clave("CC-PN-T2")
                    .nombre("Centro Costo Piedras Negras Test")
                    .empresaClave("PN")
                    .responsableUsername("s2_autorizador_cc")
                    .activo(true)
                    .ejercicioFiscal(2026)
                    .build());
        }
        if (centroCostoRepository.findByClave("CC-SIN-RESP").isEmpty()) {
            centroCostoRepository.save(CentroCosto.builder()
                    .clave("CC-SIN-RESP")
                    .nombre("Centro Costo Sin Responsable")
                    .empresaClave("CORP")
                    .responsableUsername("SIN_ASIGNAR")
                    .activo(true)
                    .ejercicioFiscal(2026)
                    .build());
        }
    }

    @Test
    void catalogoYCreacionRestringidosPorBusinessUnitDelTokenIam() throws Exception {
        var corpUserJwt = jwt()
                .jwt(j -> j.subject("s2_solicitante")
                        .claim("hasAllBusinessUnits", false)
                        .claim("bu", "CORP")
                        .claim("businessUnits", List.of(Map.of("id", 1, "code", "CORP", "name", "Corporativo"))))
                .authorities(
                        new SimpleGrantedAuthority("POLIZA_ACCESS"),
                        new SimpleGrantedAuthority("POLIZA_EV_REQUISICION_CREAR"),
                        new SimpleGrantedAuthority("POLIZA_EV_REQUISICION_VER_PROPIAS"));

        // 1. Consulta de catálogo solo devuelve CCs de CORP, excluyendo PN
        mockMvc.perform(get("/api/v1/evaluacion-proveedores/catalogos/centros-costo").with(corpUserJwt))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[?(@.clave=='CC-CORP-T1')]").isNotEmpty())
                .andExpect(jsonPath("$[?(@.clave=='CC-PN-T2')]").isEmpty());

        // 2. Creación en CC autorizado (CORP) funciona y deriva empresaCodigo=CORP
        String payloadValido = objectMapper.writeValueAsString(Map.of(
                "tituloNecesidad", "Servicio de calibración",
                "centroCostoClave", "CC-CORP-T1",
                "descripcionNecesidad", "Calibración anual de equipos",
                "alcanceTecnico", "Incluye certificado trazable",
                "moneda", "MXN",
                "montoEstimado", 12500.50,
                "existeContrato", false
        ));
        mockMvc.perform(post("/api/v1/evaluacion-proveedores/requisiciones")
                        .with(corpUserJwt)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payloadValido))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.requisicion.empresaCodigo").value("CORP"))
                .andExpect(jsonPath("$.requisicion.centroCostoClave").value("CC-CORP-T1"));

        // 3. Petición HTTP manipulada con CC fuera de alcance (PN) es rechazada con 403
        String payloadManipulado = objectMapper.writeValueAsString(Map.of(
                "tituloNecesidad", "Intento fuera de alcance",
                "centroCostoClave", "CC-PN-T2",
                "descripcionNecesidad", "Intento de cruzar BU",
                "alcanceTecnico", "N/A",
                "moneda", "MXN",
                "montoEstimado", 5000.00,
                "existeContrato", false
        ));
        mockMvc.perform(post("/api/v1/evaluacion-proveedores/requisiciones")
                        .with(corpUserJwt)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payloadManipulado))
                .andExpect(status().isForbidden());
    }

    @Test
    void rechazaCreacionDeRequisicionParaCentroCostoSinResponsable() throws Exception {
        var corpUserJwt = jwt()
                .jwt(j -> j.subject("s2_solicitante")
                        .claim("hasAllBusinessUnits", true)
                        .claim("bu", "CORP"))
                .authorities(
                        new SimpleGrantedAuthority("POLIZA_ACCESS"),
                        new SimpleGrantedAuthority("POLIZA_EV_REQUISICION_CREAR"),
                        new SimpleGrantedAuthority("POLIZA_EV_REQUISICION_VER_PROPIAS"));

        String payloadSinResponsable = objectMapper.writeValueAsString(Map.of(
                "tituloNecesidad", "Solicitud con CC sin responsable",
                "centroCostoClave", "CC-SIN-RESP",
                "descripcionNecesidad", "Debe ser rechazada para evitar tareas huérfanas",
                "alcanceTecnico", "N/A",
                "moneda", "MXN",
                "montoEstimado", 8500.00,
                "existeContrato", false
        ));

        mockMvc.perform(post("/api/v1/evaluacion-proveedores/requisiciones")
                        .with(corpUserJwt)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payloadSinResponsable))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message", containsString("responsable de autorización")));
    }
}
