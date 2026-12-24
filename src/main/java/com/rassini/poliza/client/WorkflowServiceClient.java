package com.rassini.poliza.client;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.rassini.poliza.config.AppPolizaProperties;
import com.rassini.poliza.security.CorrelationIdFilter;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.slf4j.MDC;
import org.springframework.http.MediaType;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.client.OAuth2AuthorizeRequest;
import org.springframework.security.oauth2.client.OAuth2AuthorizedClient;
import org.springframework.security.oauth2.client.OAuth2AuthorizedClientManager;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/**
 * Cliente REST para la comunicación segura entre ms-poliza-electronica y ms-workflow.
 * Propaga Correlation-ID, identidad del usuario autenticado y llave de servicio S2S.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class WorkflowServiceClient {

    private final RestClient workflowRestClient;
    private final AppPolizaProperties properties;
    private final ObjectMapper objectMapper;
    private final Optional<OAuth2AuthorizedClientManager> authorizedClientManager;

    /**
     * Extrae el token OAuth2 RS256 del usuario humano autenticado en SecurityContextHolder.
     */
    private Optional<String> resolveHumanBearerToken() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth instanceof JwtAuthenticationToken jwtAuth
                && jwtAuth.isAuthenticated()
                && jwtAuth.getToken() != null
                && jwtAuth.getToken().getTokenValue() != null
                && !jwtAuth.getToken().getTokenValue().isBlank()) {
            return Optional.of(jwtAuth.getToken().getTokenValue());
        }
        return Optional.empty();
    }

    /**
     * Operaciones estrictamente humanas (completar tareas, bandeja personal):
     * propaga el JWT OAuth2 RS256 del usuario y NUNCA hace fallback a client_credentials.
     */
    void applyHumanUserAuthHeaders(org.springframework.http.HttpHeaders headers) {
        String userJwt = resolveHumanBearerToken()
                .orElseThrow(() -> new AccessDeniedException(
                        "Se requiere un JWT OAuth2 de usuario humano autenticado para ejecutar esta operación en ms-workflow"));
        headers.setBearerAuth(userJwt);
    }

    /**
     * Operaciones que pueden ejecutarse con usuario humano (propagando su JWT) o en segundo plano técnico
     * (por ejemplo OutboxProcessorScheduler usando client_credentials iam-workflow).
     */
    void applyHumanOrTechnicalAuthHeaders(org.springframework.http.HttpHeaders headers) {
        Optional<String> userJwt = resolveHumanBearerToken();
        if (userJwt.isPresent()) {
            headers.setBearerAuth(userJwt.get());
            return;
        }
        applyTechnicalServiceAuthHeaders(headers);
    }

    /**
     * Operaciones estrictamente técnicas S2S (client_credentials iam-workflow).
     */
    void applyTechnicalServiceAuthHeaders(org.springframework.http.HttpHeaders headers) {
        if (authorizedClientManager.isPresent()) {
            try {
                OAuth2AuthorizeRequest authorizeRequest = OAuth2AuthorizeRequest
                        .withClientRegistrationId("iam-workflow")
                        .principal("poliza-electronica-service")
                        .build();
                OAuth2AuthorizedClient client = authorizedClientManager.get().authorize(authorizeRequest);
                if (client != null && client.getAccessToken() != null) {
                    headers.setBearerAuth(client.getAccessToken().getTokenValue());
                    return;
                }
            } catch (Exception e) {
                log.warn("No se pudo obtener token OAuth2 Client Credentials de IAM: {}", e.getMessage());
            }
        }
        if (properties.getWorkflow().getServiceApiKey() != null && !properties.getWorkflow().getServiceApiKey().isBlank()) {
            headers.set("X-Service-Api-Key", properties.getWorkflow().getServiceApiKey());
        }
    }

    public Map<String, Object> startProcessInstance(String businessKey,
                                                    String businessEntityId,
                                                    String costCenterCode,
                                                    String idempotencyKey,
                                                    String actingUser,
                                                    Map<String, Object> variables) {
        Map<String, Object> payload = new java.util.LinkedHashMap<>();
        payload.put("applicationCode", properties.getWorkflow().getApplicationCode());
        payload.put("processDefinitionKey", properties.getWorkflow().getProcessDefinitionKey());
        payload.put("businessKey", businessKey);
        payload.put("businessEntityType", "REQUISICION");
        payload.put("businessEntityId", businessEntityId);
        payload.put("idempotencyKey", idempotencyKey);
        payload.put("costCenterCode", costCenterCode);
        if (actingUser != null && !actingUser.isBlank()) {
            payload.put("requestedBy", actingUser.trim());
        }
        payload.put("variables", variables != null ? variables : Map.of());

        String resp = workflowRestClient.post()
                .uri("/api/v1/workflows/instances")
                .headers(this::applyHumanOrTechnicalAuthHeaders)
                .header(CorrelationIdFilter.CORRELATION_ID_HEADER, currentCorrelationId())
                .contentType(MediaType.APPLICATION_JSON)
                .body(payload)
                .retrieve()
                .body(String.class);

        return parseMap(resp);
    }

    public Map<String, Object> completeTask(String taskId,
                                            String action,
                                            String comment,
                                            String idempotencyKey,
                                            String actingUser,
                                            String actingRoles,
                                            Map<String, Object> variables) {
        Map<String, Object> payload = Map.of(
                "action", action,
                "comment", comment != null ? comment : "",
                "idempotencyKey", idempotencyKey != null ? idempotencyKey : UUID.randomUUID().toString(),
                "variables", variables != null ? variables : Map.of()
        );

        String resp = workflowRestClient.post()
                .uri("/api/v1/workflows/tasks/{id}/complete", taskId)
                .headers(this::applyHumanUserAuthHeaders)
                .header(CorrelationIdFilter.CORRELATION_ID_HEADER, currentCorrelationId())
                .contentType(MediaType.APPLICATION_JSON)
                .body(payload)
                .retrieve()
                .body(String.class);

        return parseMap(resp);
    }

    public Map<String, Object> getInstance(String processInstanceId) {
        String resp = workflowRestClient.get()
                .uri("/api/v1/workflows/instances/{id}", processInstanceId)
                .headers(this::applyHumanOrTechnicalAuthHeaders)
                .header(CorrelationIdFilter.CORRELATION_ID_HEADER, currentCorrelationId())
                .retrieve()
                .body(String.class);
        return parseMap(resp);
    }

    public List<Map<String, Object>> getInstanceHistory(String processInstanceId) {
        String resp = workflowRestClient.get()
                .uri("/api/v1/workflows/instances/{id}/history", processInstanceId)
                .headers(this::applyHumanOrTechnicalAuthHeaders)
                .header(CorrelationIdFilter.CORRELATION_ID_HEADER, currentCorrelationId())
                .retrieve()
                .body(String.class);
        try {
            return objectMapper.readValue(resp, new TypeReference<>() {});
        } catch (Exception e) {
            return List.of();
        }
    }

    public List<Map<String, Object>> getMyTasks(String username, String rolesHeader, String costCenterCode) {
        String resp = workflowRestClient.get()
                .uri(uriBuilder -> uriBuilder
                        .path("/api/v1/workflows/tasks/my-tasks")
                        .queryParam("applicationCode", properties.getWorkflow().getApplicationCode())
                        .queryParamIfPresent("costCenterCode", java.util.Optional.ofNullable(costCenterCode))
                        .build())
                .headers(this::applyHumanUserAuthHeaders)
                .header(CorrelationIdFilter.CORRELATION_ID_HEADER, currentCorrelationId())
                .retrieve()
                .body(String.class);
        try {
            return objectMapper.readValue(resp, new TypeReference<>() {});
        } catch (Exception e) {
            return List.of();
        }
    }

    public byte[] getInstanceDiagram(String processInstanceId) {
        return workflowRestClient.get()
                .uri("/api/v1/workflows/instances/{id}/diagram", processInstanceId)
                .headers(this::applyHumanOrTechnicalAuthHeaders)
                .header(CorrelationIdFilter.CORRELATION_ID_HEADER, currentCorrelationId())
                .retrieve()
                .body(byte[].class);
    }

    private String currentCorrelationId() {
        String cid = MDC.get(CorrelationIdFilter.MDC_KEY);
        return cid != null ? cid : UUID.randomUUID().toString();
    }

    private Map<String, Object> parseMap(String json) {
        try {
            return objectMapper.readValue(json, new TypeReference<>() {});
        } catch (Exception e) {
            throw new RuntimeException("Error interpretando respuesta de ms-workflow: " + e.getMessage(), e);
        }
    }
}
