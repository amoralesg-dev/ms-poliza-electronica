package com.rassini.poliza;

import com.rassini.poliza.client.WorkflowServiceClient;
import com.rassini.poliza.config.AppPolizaProperties;
import com.rassini.poliza.dto.CrearRequisicionRequest;
import com.rassini.poliza.dto.RequisicionDetalleResponse;
import com.rassini.poliza.entity.CentroCosto;
import com.rassini.poliza.entity.OutboxEvent;
import com.rassini.poliza.repository.CentroCostoRepository;
import com.rassini.poliza.repository.OutboxEventRepository;
import com.rassini.poliza.service.EvaluacionProveedoresService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.client.ResourceAccessException;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
class ObsWf01OutboxAndWorkflowUrlTest {

    @Autowired
    private AppPolizaProperties properties;

    @Autowired
    private EvaluacionProveedoresService service;

    @Autowired
    private CentroCostoRepository centroCostoRepository;

    @Autowired
    private OutboxEventRepository outboxEventRepository;

    @MockBean
    private WorkflowServiceClient workflowServiceClient;

    @BeforeEach
    void setUp() {
        if (centroCostoRepository.findByClave("CC-WF01").isEmpty()) {
            centroCostoRepository.save(CentroCosto.builder()
                    .clave("CC-WF01")
                    .nombre("Centro Costo Test WF01")
                    .empresaClave("CORP")
                    .responsableUsername("s2_autorizador_cc")
                    .activo(true)
                    .ejercicioFiscal(2026)
                    .build());
        }
    }

    @Test
    void urlBaseWorkflowLocalEsCorrectaYSinPuerto18085() {
        String baseUrl = properties.getWorkflow().getBaseUrl();
        assertNotNull(baseUrl);
        assertFalse(baseUrl.contains("18085"), "No debe apuntar al puerto incorrecto 18085");
        assertTrue(baseUrl.endsWith("/ms-workflow"), "Debe incluir el context-path /ms-workflow");
    }

    @Test
    @WithMockUser(username = "s2_solicitante", authorities = {"POLIZA_EV_REQUISICION_CREAR", "POLIZA_EV_REQUISICION_VER_PROPIAS"})
    void siWorkflowEstaCaidoEncolaOutboxYAlRecuperarSincronizaSinDuplicados() {
        when(workflowServiceClient.startProcessInstance(anyString(), anyString(), anyString(), anyString(), anyString(), anyMap()))
                .thenThrow(new ResourceAccessException("Connection refused"));

        CrearRequisicionRequest req = new CrearRequisicionRequest();
        req.setTituloNecesidad("Prueba Outbox OBS-WF-01");
        req.setCentroCostoClave("CC-WF01");
        req.setDescripcionNecesidad("Validación de resiliencia Outbox");
        req.setAlcanceTecnico("Alcance de prueba");
        req.setMoneda("MXN");
        req.setMontoEstimado(new BigDecimal("15000.00"));
        req.setExisteContrato(false);

        RequisicionDetalleResponse created = service.crearRequisicionEIniciarFlujo(req, "s2_solicitante");
        assertNull(created.getRequisicion().getProcessInstanceId());
        assertEquals("PENDING_OUTBOX", created.getRequisicion().getWorkflowSyncStatus());

        List<OutboxEvent> events = outboxEventRepository.findByAggregateIdOrderByCreatedAtAsc(String.valueOf(created.getRequisicion().getId()));
        assertEquals(1, events.size());
        assertEquals("START_WORKFLOW", events.get(0).getEventType());
        assertEquals("PENDING", events.get(0).getStatus());

        // Simular recuperación de ms-workflow y reproceso Outbox
        OutboxEvent ev = events.get(0);
        ev.setNextAttemptAt(LocalDateTime.now().minusSeconds(5));
        outboxEventRepository.save(ev);

        reset(workflowServiceClient);
        when(workflowServiceClient.startProcessInstance(anyString(), anyString(), anyString(), anyString(), anyString(), anyMap()))
                .thenReturn(Map.of("processInstanceId", "wf-inst-001"));

        int processedFirst = service.procesarEventosOutboxPendientes();
        assertEquals(1, processedFirst);

        RequisicionDetalleResponse synced = service.obtenerDetalleRequisicion(created.getRequisicion().getId());
        assertEquals("wf-inst-001", synced.getRequisicion().getProcessInstanceId());
        assertEquals("SYNCED", synced.getRequisicion().getWorkflowSyncStatus());

        // Segunda ejecución no debe duplicar instancias
        int processedSecond = service.procesarEventosOutboxPendientes();
        assertEquals(0, processedSecond);
        verify(workflowServiceClient, times(1))
                .startProcessInstance(anyString(), anyString(), anyString(), anyString(), anyString(), anyMap());
    }
}
