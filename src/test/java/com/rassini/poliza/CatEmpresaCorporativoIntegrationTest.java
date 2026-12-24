package com.rassini.poliza;

import com.rassini.poliza.dto.CrearRequisicionRequest;
import com.rassini.poliza.dto.RequisicionDetalleResponse;
import com.rassini.poliza.entity.Empresa;
import com.rassini.poliza.exception.BusinessException;
import com.rassini.poliza.repository.EmpresaRepository;
import com.rassini.poliza.service.EvaluacionProveedoresService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class CatEmpresaCorporativoIntegrationTest {

    @Autowired
    private EmpresaRepository empresaRepository;

    @Autowired
    private EvaluacionProveedoresService evaluacionService;

    @Autowired
    private MockMvc mockMvc;

    @Test
    void migracionV6Importa19EmpresasUnicasConClasificacionesMultiplesYRfcNullableYCompartido() {
        List<Empresa> todas = empresaRepository.findAllByOrderByClaveAsc();
        assertThat(todas).hasSize(19);

        // Dual classifications without duplicating company rows
        for (String dualClave : List.of("BYPASA", "COMPOSITE", "RASSINTE", "SUSPENSION")) {
            Empresa e = empresaRepository.findByClaveIgnoreCase(dualClave).orElseThrow();
            assertThat(e.getClasificaciones()).containsExactlyInAnyOrder("D", "W");
        }

        // Clave with space preserved
        Empresa afila = empresaRepository.findByClaveIgnoreCase("AFILSA C").orElseThrow();
        assertThat(afila.getRazonSocial()).isEqualTo("ADMINISTRACION DE FONDOS ILSA, S.C.");
        assertThat(afila.getRfc()).isEqualTo("AFI810828TG5");

        // Nullable RFC preserved
        Empresa composite = empresaRepository.findByClaveIgnoreCase("COMPOSITE").orElseThrow();
        assertThat(composite.getRfc()).isNull();

        // Shared RFC preserved without unique conflict
        Empresa rassoc = empresaRepository.findByClaveIgnoreCase("RASSOC").orElseThrow();
        Empresa suspension = empresaRepository.findByClaveIgnoreCase("SUSPENSION").orElseThrow();
        assertThat(rassoc.getRfc()).isEqualTo("RAS861211T16");
        assertThat(suspension.getRfc()).isEqualTo("RAS861211T16");
    }

    @Test
    @WithMockUser(username = "s2_solicitante", authorities = {"POLIZA_EV_REQUISICION_CREAR"})
    void endpointCatalogoEmpresasAutorizadoDevuelve19EmpresasActivas() throws Exception {
        mockMvc.perform(get("/api/v1/catalogos/empresas").param("activo", "true"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(19));
    }

    @Test
    @WithMockUser(username = "usuario_sin_permiso", authorities = {"PERMISO_AJENO"})
    void endpointCatalogoEmpresasSinPermisoIamRechaza403() throws Exception {
        mockMvc.perform(get("/api/v1/catalogos/empresas"))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(username = "s2_solicitante", authorities = {"POLIZA_EV_REQUISICION_CREAR"})
    void rechazaEmpresaInexistenteOInactivaYCombinacionNoConfirmada() {
        // 1. Empresa inexistente
        CrearRequisicionRequest reqInexistente = CrearRequisicionRequest.builder()
                .tituloNecesidad("Test empresa inexistente")
                .descripcionNecesidad("Desc")
                .alcanceTecnico("Alcance")
                .empresaClave("NO_EXISTE")
                .centroCostoClave("9079")
                .moneda("MXN")
                .montoEstimado(new BigDecimal("1000.00"))
                .existeContrato(false)
                .build();
        assertThatThrownBy(() -> evaluacionService.crearRequisicionEIniciarFlujo(reqInexistente, "s2_solicitante"))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("no existe o no está activa");

        // 2. Empresa inactiva
        Empresa frenos = empresaRepository.findByClaveIgnoreCase("FRENOS").orElseThrow();
        frenos.setActivo(false);
        empresaRepository.saveAndFlush(frenos);

        CrearRequisicionRequest reqInactiva = CrearRequisicionRequest.builder()
                .tituloNecesidad("Test empresa inactiva")
                .descripcionNecesidad("Desc")
                .alcanceTecnico("Alcance")
                .empresaClave("FRENOS")
                .centroCostoClave("9079")
                .moneda("MXN")
                .montoEstimado(new BigDecimal("1000.00"))
                .existeContrato(false)
                .build();
        assertThatThrownBy(() -> evaluacionService.crearRequisicionEIniciarFlujo(reqInactiva, "s2_solicitante"))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("no existe o no está activa");

        // 3. Combinación empresa-CC sin correspondencia confirmada (RASSOC vs CC 9079 de MANRASSI)
        CrearRequisicionRequest reqMismatch = CrearRequisicionRequest.builder()
                .tituloNecesidad("Test combinacion no confirmada")
                .descripcionNecesidad("Desc")
                .alcanceTecnico("Alcance")
                .empresaClave("RASSOC")
                .centroCostoClave("9079")
                .moneda("MXN")
                .montoEstimado(new BigDecimal("1000.00"))
                .existeContrato(false)
                .build();
        assertThatThrownBy(() -> evaluacionService.crearRequisicionEIniciarFlujo(reqMismatch, "s2_solicitante"))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("correspondencia confirmada");
    }

    @Test
    @WithMockUser(username = "s2_solicitante", authorities = {"POLIZA_EV_REQUISICION_CREAR", "POLIZA_EV_REQUISICION_VER_PROPIAS"})
    void combinacionConfirmadaManrassiConCc9079GuardaClaveYRazonSocial() {
        CrearRequisicionRequest reqOk = CrearRequisicionRequest.builder()
                .tituloNecesidad("Test MANRASSI + 9079")
                .descripcionNecesidad("Desc")
                .alcanceTecnico("Alcance")
                .empresaClave("MANRASSI")
                .centroCostoClave("9079")
                .moneda("MXN")
                .montoEstimado(new BigDecimal("1500.00"))
                .existeContrato(false)
                .build();

        RequisicionDetalleResponse resp = evaluacionService.crearRequisicionEIniciarFlujo(reqOk, "s2_solicitante");
        assertThat(resp.getRequisicion().getEmpresaCodigo()).isEqualTo("MANRASSI");
        assertThat(resp.getRequisicion().getEmpresaNombre()).isEqualTo("MANUFACTURAS RASSINI, S.A. DE C.V.");
        assertThat(Set.copyOf(empresaRepository.findByClaveIgnoreCase("MANRASSI").orElseThrow().getClasificaciones()))
                .containsExactly("W");
    }
}
