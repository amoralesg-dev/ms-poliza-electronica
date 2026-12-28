package com.rassini.poliza.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.rassini.poliza.config.AppPolizaProperties;
import com.rassini.poliza.dto.CrearOrdenCompraRequest;
import com.rassini.poliza.dto.OrdenCompraResponse;
import com.rassini.poliza.exception.BusinessException;
import com.rassini.poliza.exception.GlobalExceptionHandler;
import com.rassini.poliza.service.OrdenCompraService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.time.LocalDate;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(OrdenCompraController.class)
@ActiveProfiles("test")
@Import({GlobalExceptionHandler.class, OrdenCompraControllerTest.MethodSecurityTestConfig.class})
class OrdenCompraControllerTest {

    @EnableMethodSecurity
    @EnableConfigurationProperties(AppPolizaProperties.class)
    static class MethodSecurityTestConfig {
    }

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockBean
    private OrdenCompraService ordenCompraService;

    @MockBean
    private JwtDecoder jwtDecoder;

    private CrearOrdenCompraRequest validRequest() {
        return CrearOrdenCompraRequest.builder()
                .noOc("OC-2026-000142")
                .empresa("Rassini Suspensiones S.A. de C.V.")
                .proveedor("Solcomp Telecomunicaciones S.A. de C.V.")
                .fechaEntrega(LocalDate.of(2027, 1, 15))
                .moneda("MXN")
                .autoriza("Carlos Mendoza")
                .realiza("Roberto Gallardo")
                .subtotal(new BigDecimal("485000.00"))
                .build();
    }

    @Test
    @WithMockUser(username = "roberto.gallardo", authorities = {"POLIZA_OC_CREAR"})
    void crearOrdenCompra_authorizedValidRequestReturns201() throws Exception {
        OrdenCompraResponse response = OrdenCompraResponse.builder()
                .id(1L)
                .noOc("OC-2026-000142")
                .empresa("Rassini Suspensiones S.A. de C.V.")
                .proveedor("Solcomp Telecomunicaciones S.A. de C.V.")
                .moneda("MXN")
                .subtotal(new BigDecimal("485000.00"))
                .tasaIva(new BigDecimal("0.1600"))
                .iva(new BigDecimal("77600.00"))
                .total(new BigDecimal("562600.00"))
                .build();

        when(ordenCompraService.crearOrdenCompra(any(CrearOrdenCompraRequest.class), eq("roberto.gallardo")))
                .thenReturn(response);

        mockMvc.perform(post("/api/v1/ordenes-compra")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(validRequest())))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.noOc").value("OC-2026-000142"))
                .andExpect(jsonPath("$.total").value(562600.00));
    }

    @Test
    @WithMockUser(username = "roberto.gallardo", authorities = {"POLIZA_OC_CREAR"})
    void crearOrdenCompra_invalidRequestReturns400() throws Exception {
        CrearOrdenCompraRequest invalid = new CrearOrdenCompraRequest();

        mockMvc.perform(post("/api/v1/ordenes-compra")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(invalid)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("Validación de datos"));
    }

    @Test
    @WithMockUser(username = "roberto.gallardo", authorities = {"POLIZA_OC_CREAR"})
    void crearOrdenCompra_duplicateNoOcReturns400() throws Exception {
        when(ordenCompraService.crearOrdenCompra(any(CrearOrdenCompraRequest.class), eq("roberto.gallardo")))
                .thenThrow(new BusinessException("Ya existe una orden de compra registrada con el número 'OC-2026-000142'"));

        mockMvc.perform(post("/api/v1/ordenes-compra")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(validRequest())))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("Regla de negocio"));
    }

    @Test
    @WithMockUser(username = "sin.permisos", authorities = {"OTHER_PERM"})
    void crearOrdenCompra_withoutRequiredAuthorityReturns403() throws Exception {
        mockMvc.perform(post("/api/v1/ordenes-compra")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(validRequest())))
                .andExpect(status().isForbidden());
    }

    @Test
    void crearOrdenCompra_unauthenticatedReturns401() throws Exception {
        mockMvc.perform(post("/api/v1/ordenes-compra")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(validRequest())))
                .andExpect(status().isUnauthorized());
    }
}
