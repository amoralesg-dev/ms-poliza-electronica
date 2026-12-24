package com.rassini.poliza.client;

import com.rassini.poliza.exception.BusinessException;
import com.rassini.poliza.security.CorrelationIdFilter;
import lombok.extern.slf4j.Slf4j;
import org.slf4j.MDC;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpStatusCode;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.util.UriComponentsBuilder;

import java.util.Map;

/**
 * Cliente REST S2S para consultar el catálogo maestro de proveedores (tabla suppliers)
 * expuesto por graphite_client_ms en modo solo lectura.
 * No utiliza datos ficticios de respaldo cuando graphite_client_ms no está disponible.
 */
@Slf4j
@Component
public class GraphiteSuppliersClient {

    private final RestClient restClient;
    private final String baseUrl;
    private final String apiKey;

    public GraphiteSuppliersClient(
            @Value("${app.graphite.base-url:http://localhost:8081/graphite-client}") String baseUrl,
            @Value("${app.graphite.api-key:}") String apiKey) {
        this.baseUrl = baseUrl != null ? baseUrl.replaceAll("/+$", "") : "http://localhost:8081/graphite-client";
        this.apiKey = apiKey != null ? apiKey : "";
        this.restClient = RestClient.builder().build();
    }

    public Map<String, Object> searchSuppliers(String q, String businessUnitCode, int page, int size) {
        UriComponentsBuilder uri = UriComponentsBuilder.fromHttpUrl(baseUrl + "/api/v1/suppliers")
                .queryParam("page", Math.max(page, 0))
                .queryParam("size", Math.min(Math.max(size, 1), 100));
        if (q != null && !q.isBlank()) {
            uri.queryParam("q", q.trim());
        }
        if (businessUnitCode != null && !businessUnitCode.isBlank()) {
            uri.queryParam("businessUnitCode", businessUnitCode.trim());
        }

        String correlationId = MDC.get(CorrelationIdFilter.MDC_KEY);
        try {
            return restClient.get()
                    .uri(uri.build().toUri())
                    .header("X-Service-Api-Key", apiKey)
                    .header("X-Correlation-Id", correlationId != null ? correlationId : "")
                    .retrieve()
                    .onStatus(HttpStatusCode::isError, (req, res) -> {
                        throw new BusinessException("Error al consultar el catálogo maestro de proveedores (HTTP "
                                + res.getStatusCode().value() + ").");
                    })
                    .body(new ParameterizedTypeReference<>() {});
        } catch (BusinessException ex) {
            throw ex;
        } catch (Exception ex) {
            log.warn("[GRAPHITE-CLIENT] Indisponibilidad al consultar {}: {}", baseUrl, ex.getMessage());
            throw new BusinessException("El catálogo maestro de proveedores (graphite-client) no está disponible en este momento.");
        }
    }

    public Map<String, Object> getSupplierById(Long id) {
        String correlationId = MDC.get(CorrelationIdFilter.MDC_KEY);
        try {
            return restClient.get()
                    .uri(baseUrl + "/api/v1/suppliers/{id}", id)
                    .header("X-Service-Api-Key", apiKey)
                    .header("X-Correlation-Id", correlationId != null ? correlationId : "")
                    .retrieve()
                    .onStatus(HttpStatusCode::isError, (req, res) -> {
                        throw new BusinessException("No se encontró el proveedor en el catálogo maestro (HTTP "
                                + res.getStatusCode().value() + ").");
                    })
                    .body(new ParameterizedTypeReference<>() {});
        } catch (BusinessException ex) {
            throw ex;
        } catch (Exception ex) {
            log.warn("[GRAPHITE-CLIENT] Indisponibilidad al consultar proveedor {}: {}", id, ex.getMessage());
            throw new BusinessException("El catálogo maestro de proveedores (graphite-client) no está disponible en este momento.");
        }
    }
}
