package com.rassini.poliza;

import com.rassini.poliza.dto.CrearRequisicionRequest;
import com.rassini.poliza.dto.RequisicionDetalleResponse;
import com.rassini.poliza.dto.SeleccionarPartidaPptoRequest;
import com.rassini.poliza.entity.PartidaPresupuestal;
import com.rassini.poliza.exception.BusinessException;
import com.rassini.poliza.repository.PartidaPresupuestalRepository;
import com.rassini.poliza.service.EvaluacionProveedoresService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
class ObsD1Contrato02BudgetCurrencyTest {

    @Autowired
    private EvaluacionProveedoresService evaluacionService;

    @Autowired
    private PartidaPresupuestalRepository partidaRepository;

    @Test
    @WithMockUser(username = "s2_solicitante", authorities = {"POLIZA_EV_REQUISICION_CREAR", "POLIZA_EV_REQUISICION_VER_PROPIAS", "POLIZA_EV_PARTIDA_SELECCIONAR"})
    void rechazaPartidaUsdParaRequisicionMxnYAceptaPartidaMxnConSuficiencia() {
        // Crear requisición sin contrato en MXN
        CrearRequisicionRequest req = CrearRequisicionRequest.builder()
                .tituloNecesidad("Test moneda presupuesto")
                .descripcionNecesidad("Validación moneda MXN vs USD")
                .alcanceTecnico("Alcance técnico")
                .empresaClave("MANRASSI")
                .centroCostoClave("9079")
                .moneda("MXN")
                .montoEstimado(new BigDecimal("50000.00"))
                .existeContrato(false)
                .build();
        RequisicionDetalleResponse created = evaluacionService.crearRequisicionEIniciarFlujo(req, "s2_solicitante");
        Long reqId = created.getRequisicion().getId();

        // Partida en USD
        PartidaPresupuestal partidaUsd = partidaRepository.save(PartidaPresupuestal.builder()
                .clavePartida("PPTO-TEST-USD-01")
                .nombrePartida("Partida en Dólares")
                .centroCostoClave("9079")
                .anioFiscal(2026)
                .moneda("USD")
                .montoAsignado(new BigDecimal("900000.00"))
                .montoComprometido(BigDecimal.ZERO)
                .montoEjercido(BigDecimal.ZERO)
                .montoDisponible(new BigDecimal("900000.00"))
                .creadaEnEvaluacion(false)
                .activa(true)
                .createdAt(LocalDateTime.now())
                .build());

        SeleccionarPartidaPptoRequest selUsd = new SeleccionarPartidaPptoRequest();
        selUsd.setPartidaPresupuestalId(partidaUsd.getId());
        selUsd.setCrearNuevaPartida(false);
        selUsd.setJustificacionSeleccion("Intento de cruce de moneda");

        assertThatThrownBy(() -> evaluacionService.seleccionarPartidaPresupuestal(reqId, selUsd, "s2_solicitante"))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("no coincide con la moneda de la requisición");

        // Partida en MXN con saldo suficiente
        PartidaPresupuestal partidaMxn = partidaRepository.save(PartidaPresupuestal.builder()
                .clavePartida("PPTO-TEST-MXN-01")
                .nombrePartida("Partida en Pesos")
                .centroCostoClave("9079")
                .anioFiscal(2026)
                .moneda("MXN")
                .montoAsignado(new BigDecimal("100000.00"))
                .montoComprometido(BigDecimal.ZERO)
                .montoEjercido(BigDecimal.ZERO)
                .montoDisponible(new BigDecimal("100000.00"))
                .creadaEnEvaluacion(false)
                .activa(true)
                .createdAt(LocalDateTime.now())
                .build());

        SeleccionarPartidaPptoRequest selMxn = new SeleccionarPartidaPptoRequest();
        selMxn.setPartidaPresupuestalId(partidaMxn.getId());
        selMxn.setCrearNuevaPartida(false);
        selMxn.setJustificacionSeleccion("Partida MXN suficiente");

        RequisicionDetalleResponse updated = evaluacionService.seleccionarPartidaPresupuestal(reqId, selMxn, "s2_solicitante");
        assertThat(updated.getRequisicion().getPartidaPresupuestalClave()).isEqualTo("PPTO-TEST-MXN-01");
        assertThat(updated.getRequisicion().getExcedeONoExistePpto()).isFalse();
    }
}
