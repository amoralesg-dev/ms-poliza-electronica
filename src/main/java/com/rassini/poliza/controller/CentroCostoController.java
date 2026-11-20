package com.rassini.poliza.controller;

import com.rassini.poliza.entity.CentroCosto;
import com.rassini.poliza.exception.BusinessException;
import com.rassini.poliza.exception.ResourceNotFoundException;
import com.rassini.poliza.repository.CentroCostoRepository;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.security.oauth2.client.OAuth2AuthorizeRequest;
import org.springframework.security.oauth2.client.OAuth2AuthorizedClient;
import org.springframework.security.oauth2.client.OAuth2AuthorizedClientManager;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.client.RestClient;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@RestController
@RequestMapping("/api/v1/catalogos/centros-costo")
@RequiredArgsConstructor
@Tag(name = "Catálogo de Centros de Costos", description = "Administración de centros de costos 2026 y asignación de responsables PE2026")
public class CentroCostoController {

    private final CentroCostoRepository centroCostoRepository;
    private final JdbcTemplate jdbcTemplate;
    private final Optional<OAuth2AuthorizedClientManager> authorizedClientManager;

    @Value("${app.security.jwt.issuer-uri:http://localhost:8083/employee-portal}")
    private String iamBaseUrl;

    @GetMapping
    @PreAuthorize("hasAnyAuthority('POLIZA_CATALOGO_VER', 'POLIZA_CATALOGOS_ADMIN')")
    @Operation(summary = "Listar centros de costos con filtros opcionales")
    public ResponseEntity<List<CentroCosto>> listarCentrosCosto(
            @RequestParam(required = false) Integer ejercicioFiscal,
            @RequestParam(required = false) Boolean activo,
            @RequestParam(required = false) String search) {
        String q = search != null ? search.trim().toLowerCase() : "";
        List<CentroCosto> list = centroCostoRepository.findAll().stream()
                .filter(c -> ejercicioFiscal == null || ejercicioFiscal.equals(c.getEjercicioFiscal()))
                .filter(c -> activo == null || activo.equals(c.getActivo()))
                .filter(c -> q.isEmpty()
                        || (c.getClave() != null && c.getClave().toLowerCase().contains(q))
                        || (c.getNombre() != null && c.getNombre().toLowerCase().contains(q)))
                .sorted(java.util.Comparator.comparing(CentroCosto::getClave, java.util.Comparator.nullsLast(String::compareTo)))
                .toList();
        return ResponseEntity.ok(list);
    }

    @PostMapping
    @PreAuthorize("hasAuthority('POLIZA_CATALOGOS_ADMIN')")
    @Operation(summary = "Crear nuevo centro de costos")
    public ResponseEntity<CentroCosto> crearCentroCosto(@RequestBody CentroCosto req, Authentication auth) {
        if (req.getClave() == null || req.getClave().isBlank() || req.getNombre() == null || req.getNombre().isBlank()) {
            throw new BusinessException("La clave y descripción son obligatorias");
        }
        int ejercicio = req.getEjercicioFiscal() != null ? req.getEjercicioFiscal() : 2026;
        boolean duplicado = centroCostoRepository.findAll().stream()
                .anyMatch(c -> req.getClave().trim().equalsIgnoreCase(c.getClave())
                        && Integer.valueOf(ejercicio).equals(c.getEjercicioFiscal()));
        if (duplicado) {
            throw new BusinessException("Ya existe un centro de costos con clave " + req.getClave() + " en el ejercicio " + ejercicio);
        }
        CentroCosto nuevo = CentroCosto.builder()
                .clave(req.getClave().trim())
                .nombre(req.getNombre().trim())
                .empresaClave(req.getEmpresaClave() != null ? req.getEmpresaClave() : "CORP")
                .responsableUsername("SIN_ASIGNAR")
                .activo(true)
                .ejercicioFiscal(ejercicio)
                .responsableOriginal(req.getResponsableOriginal())
                .nivel(req.getNivel())
                .build();
        CentroCosto saved = centroCostoRepository.save(nuevo);
        registrarAuditoria(saved, null, null, auth);
        return ResponseEntity.status(HttpStatus.CREATED).body(saved);
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAuthority('POLIZA_CATALOGOS_ADMIN')")
    @Operation(summary = "Editar centro de costos existente")
    public ResponseEntity<CentroCosto> editarCentroCosto(@PathVariable Long id, @RequestBody CentroCosto req, Authentication auth) {
        CentroCosto cc = centroCostoRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Centro de costos no encontrado: " + id));
        if (req.getNombre() != null && !req.getNombre().isBlank()) {
            cc.setNombre(req.getNombre().trim());
        }
        cc.setResponsableOriginal(req.getResponsableOriginal());
        CentroCosto saved = centroCostoRepository.save(cc);
        registrarAuditoria(saved, saved.getResponsablePe2026Id(), saved.getResponsablePe2026Id(), auth);
        return ResponseEntity.ok(saved);
    }

    @PatchMapping("/{id}/estado")
    @PreAuthorize("hasAuthority('POLIZA_CATALOGOS_ADMIN')")
    @Operation(summary = "Activar o desactivar centro de costos (sin eliminación física)")
    public ResponseEntity<CentroCosto> cambiarEstado(@PathVariable Long id, @RequestBody Map<String, Boolean> body, Authentication auth) {
        CentroCosto cc = centroCostoRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Centro de costos no encontrado: " + id));
        boolean nuevoEstado = body != null && Boolean.TRUE.equals(body.get("activo"));
        cc.setActivo(nuevoEstado);
        CentroCosto saved = centroCostoRepository.save(cc);
        registrarAuditoria(saved, saved.getResponsablePe2026Id(), saved.getResponsablePe2026Id(), auth);
        return ResponseEntity.ok(saved);
    }

    @SuppressWarnings("unchecked")
    @GetMapping("/usuarios-activos")
    @PreAuthorize("hasAnyAuthority('POLIZA_CATALOGO_VER', 'POLIZA_CATALOGOS_ADMIN')")
    @Operation(summary = "Consultar usuarios activos en IAM")
    public ResponseEntity<List<Map<String, Object>>> listarUsuariosActivos(
            @RequestParam(required = false) String search,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        String token = resolveServiceToken();
        RestClient client = RestClient.builder().baseUrl(iamBaseUrl).build();
        Map<String, Object> resp = client.get()
                .uri(uriBuilder -> uriBuilder.path("/api/v1/users/active")
                        .queryParamIfPresent("search", Optional.ofNullable(search).filter(s -> !s.isBlank()))
                        .queryParam("page", page)
                        .queryParam("size", size)
                        .build())
                .headers(h -> {
                    if (token != null) {
                        h.setBearerAuth(token);
                    }
                })
                .retrieve()
                .body(Map.class);
        List<Map<String, Object>> data = resp != null && resp.get("data") instanceof List<?> list
                ? (List<Map<String, Object>>) list
                : List.of();
        return ResponseEntity.ok(data);
    }

    @PutMapping("/{id}/responsable")
    @PreAuthorize("hasAuthority('POLIZA_CATALOGOS_ADMIN')")
    @Operation(summary = "Asignar, cambiar o retirar responsable PE2026 de un centro de costos")
    public ResponseEntity<CentroCosto> asignarResponsable(
            @PathVariable Long id,
            @RequestBody Map<String, Long> body,
            Authentication auth) {
        Long responsableId = body != null ? body.get("responsablePe2026Id") : null;
        CentroCosto cc = centroCostoRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Centro de costos no encontrado: " + id));

        if (responsableId != null) {
            List<Map<String, Object>> activos = listarUsuariosActivos(null, 0, 100).getBody();
            boolean activoEnIam = activos != null && activos.stream()
                    .anyMatch(u -> String.valueOf(responsableId).equals(String.valueOf(u.get("id"))));
            if (!activoEnIam) {
                throw new BusinessException("El usuario seleccionado no existe o no está activo en IAM");
            }
        }

        Long anteriorId = cc.getResponsablePe2026Id();
        String actor = auth != null ? auth.getName() : "SYSTEM";
        LocalDateTime ahora = LocalDateTime.now();

        cc.setResponsablePe2026Id(responsableId);
        cc.setAsignadoPor(responsableId != null ? actor : null);
        cc.setFechaAsignacion(responsableId != null ? ahora : null);
        CentroCosto saved = centroCostoRepository.save(cc);

        registrarAuditoria(cc, anteriorId, responsableId, auth);
        return ResponseEntity.ok(saved);
    }

    @GetMapping("/{id}/historial")
    @PreAuthorize("hasAnyAuthority('POLIZA_CATALOGO_VER', 'POLIZA_CATALOGOS_ADMIN')")
    @Operation(summary = "Consultar historial de modificaciones de un centro de costos")
    public ResponseEntity<List<Map<String, Object>>> consultarHistorial(@PathVariable Long id) {
        return ResponseEntity.ok(jdbcTemplate.queryForList(
                "SELECT id, centro_costo_id, clave_cc, responsable_anterior_id, responsable_nuevo_id, asignado_por, fecha_asignacion FROM cat_centro_costo_auditoria WHERE centro_costo_id = ? ORDER BY fecha_asignacion DESC",
                id));
    }

    private void registrarAuditoria(CentroCosto cc, Long anteriorId, Long nuevoId, Authentication auth) {
        String actor = auth != null ? auth.getName() : "SYSTEM";
        jdbcTemplate.update(
                "INSERT INTO cat_centro_costo_auditoria (centro_costo_id, clave_cc, responsable_anterior_id, responsable_nuevo_id, asignado_por, fecha_asignacion) VALUES (?, ?, ?, ?, ?, ?)",
                cc.getId(), cc.getClave(), anteriorId, nuevoId, actor, LocalDateTime.now());
    }

    private String resolveServiceToken() {
        if (authorizedClientManager.isEmpty()) {
            return null;
        }
        OAuth2AuthorizeRequest req = OAuth2AuthorizeRequest
                .withClientRegistrationId("iam-users")
                .principal("poliza-electronica-iam")
                .build();
        OAuth2AuthorizedClient client = authorizedClientManager.get().authorize(req);
        return client != null && client.getAccessToken() != null ? client.getAccessToken().getTokenValue() : null;
    }
}
