package com.rassini.poliza.scheduler;

import com.rassini.poliza.service.EvaluacionProveedoresService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * Procesador periódico del patrón Transactional Outbox para reintentar automáticamente
 * la sincronización con ms-workflow cuando el motor de workflows estuvo temporalmente fuera de servicio.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class OutboxProcessorScheduler {

    private final EvaluacionProveedoresService evaluacionService;

    @Scheduled(fixedDelayString = "${app.outbox.poll-interval-ms:20000}")
    public void processPendingOutboxEvents() {
        try {
            int count = evaluacionService.procesarEventosOutboxPendientes();
            if (count > 0) {
                log.info("[OUTBOX-SCHEDULER] Procesados exitosamente {} eventos pendientes hacia ms-workflow", count);
            }
        } catch (Exception e) {
            log.debug("[OUTBOX-SCHEDULER] Ciclo de sincronización omitido: {}", e.getMessage());
        }
    }
}
