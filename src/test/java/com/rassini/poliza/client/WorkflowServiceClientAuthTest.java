package com.rassini.poliza.client;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.rassini.poliza.config.AppPolizaProperties;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.client.OAuth2AuthorizeRequest;
import org.springframework.security.oauth2.client.OAuth2AuthorizedClient;
import org.springframework.security.oauth2.client.OAuth2AuthorizedClientManager;
import org.springframework.security.oauth2.core.OAuth2AccessToken;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.web.client.RestClient;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class WorkflowServiceClientAuthTest {

    @AfterEach
    void clearSecurityContext() {
        SecurityContextHolder.clearContext();
    }

    private WorkflowServiceClient buildClient(OAuth2AuthorizedClientManager manager) {
        AppPolizaProperties props = new AppPolizaProperties();
        return new WorkflowServiceClient(mock(RestClient.class), props, new ObjectMapper(), Optional.ofNullable(manager));
    }

    private JwtAuthenticationToken humanJwtAuth(String tokenValue, String subject) {
        Jwt jwt = Jwt.withTokenValue(tokenValue)
                .header("alg", "RS256")
                .subject(subject)
                .issuedAt(Instant.now())
                .expiresAt(Instant.now().plusSeconds(3600))
                .build();
        return new JwtAuthenticationToken(jwt, List.of());
    }

    @Test
    void operacionHumana_conJwtUsuario_propagaBearerHumano_yNoInvocaClientCredentials() {
        OAuth2AuthorizedClientManager manager = mock(OAuth2AuthorizedClientManager.class);
        WorkflowServiceClient client = buildClient(manager);
        SecurityContextHolder.getContext().setAuthentication(humanJwtAuth("human-rs256-token", "s2_solicitante"));

        HttpHeaders headers = new HttpHeaders();
        client.applyHumanUserAuthHeaders(headers);

        assertEquals("Bearer human-rs256-token", headers.getFirst(HttpHeaders.AUTHORIZATION));
        verifyNoInteractions(manager);
    }

    @Test
    void operacionHumana_sinJwtUsuario_lanzaAccessDenied_yNuncaHaceFallbackAClientCredentials() {
        OAuth2AuthorizedClientManager manager = mock(OAuth2AuthorizedClientManager.class);
        WorkflowServiceClient client = buildClient(manager);
        SecurityContextHolder.clearContext();

        HttpHeaders headers = new HttpHeaders();
        assertThrows(AccessDeniedException.class, () -> client.applyHumanUserAuthHeaders(headers));
        assertNull(headers.getFirst(HttpHeaders.AUTHORIZATION));
        verifyNoInteractions(manager);
    }

    @Test
    void operacionHibrida_conJwtHumano_propagaJwtHumano_ySinJwtUsaClientCredentials() {
        OAuth2AuthorizedClientManager manager = mock(OAuth2AuthorizedClientManager.class);
        OAuth2AuthorizedClient authorizedClient = mock(OAuth2AuthorizedClient.class);
        OAuth2AccessToken s2sToken = new OAuth2AccessToken(
                OAuth2AccessToken.TokenType.BEARER,
                "s2s-tech-token",
                Instant.now(),
                Instant.now().plusSeconds(900));
        when(authorizedClient.getAccessToken()).thenReturn(s2sToken);
        when(manager.authorize(any(OAuth2AuthorizeRequest.class))).thenReturn(authorizedClient);

        WorkflowServiceClient client = buildClient(manager);

        // 1. Con usuario humano autenticado -> propaga JWT humano
        SecurityContextHolder.getContext().setAuthentication(humanJwtAuth("human-rs256-token", "s2_solicitante"));
        HttpHeaders humanHeaders = new HttpHeaders();
        client.applyHumanOrTechnicalAuthHeaders(humanHeaders);
        assertEquals("Bearer human-rs256-token", humanHeaders.getFirst(HttpHeaders.AUTHORIZATION));
        verifyNoInteractions(manager);

        // 2. En segundo plano tecnico (Outbox, sin sesion humana) -> usa client_credentials iam-workflow
        SecurityContextHolder.clearContext();
        HttpHeaders techHeaders = new HttpHeaders();
        client.applyHumanOrTechnicalAuthHeaders(techHeaders);
        assertEquals("Bearer s2s-tech-token", techHeaders.getFirst(HttpHeaders.AUTHORIZATION));
        verify(manager, times(1)).authorize(any(OAuth2AuthorizeRequest.class));
    }
}
