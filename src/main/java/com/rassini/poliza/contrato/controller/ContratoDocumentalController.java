package com.rassini.poliza.contrato.controller;

import com.rassini.poliza.contrato.dto.ContratoDocumentalResponseDTO;
import com.rassini.poliza.contrato.service.ContratoDocumentalService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/v1/evaluacion-proveedores/requisiciones/{id}/contrato")
@RequiredArgsConstructor
@Tag(name = "Contrato Vigente (EV-02 / TR-03)", description = "Carga, resguardo y consulta documental de contratos PDF en Sprint 3")
public class ContratoDocumentalController {

    private final ContratoDocumentalService contratoDocumentalService;

    @Operation(summary = "Cargar contrato vigente PDF y registrarlo en expediente TR-03 (estado PENDING_EXTRACTION)")
    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE, produces = MediaType.APPLICATION_JSON_VALUE)
    @PreAuthorize("hasAnyAuthority('POLIZA_EV_REQUISICION_CREAR','POLIZA_EV_COTIZACION_CARGAR')")
    public ResponseEntity<ContratoDocumentalResponseDTO> cargarContrato(
            @PathVariable Long id,
            @RequestPart(value = "file", required = false) MultipartFile file,
            Authentication authentication) {
        String user = authentication != null ? authentication.getName() : "system";
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(contratoDocumentalService.cargarContratoVigente(id, file, user));
    }

    @Operation(summary = "Consultar metadatos y estado de validación del contrato vigente cargado")
    @GetMapping(produces = MediaType.APPLICATION_JSON_VALUE)
    @PreAuthorize("hasAnyAuthority('POLIZA_EV_REQUISICION_VER_PROPIAS','POLIZA_EV_REQUISICION_VER_CC','POLIZA_EV_REQUISICION_VER_TODAS')")
    public ResponseEntity<ContratoDocumentalResponseDTO> obtenerContrato(@PathVariable Long id) {
        return ResponseEntity.ok(contratoDocumentalService.obtenerContratoVigente(id));
    }

    @Operation(summary = "Descargar el PDF original del contrato vigente (solo usuarios autorizados)")
    @GetMapping(value = "/{documentoId}/descargar", produces = MediaType.APPLICATION_PDF_VALUE)
    @PreAuthorize("hasAnyAuthority('POLIZA_EV_REQUISICION_VER_PROPIAS','POLIZA_EV_REQUISICION_VER_CC','POLIZA_EV_REQUISICION_VER_TODAS')")
    public ResponseEntity<byte[]> descargarContrato(@PathVariable Long id, @PathVariable Long documentoId) {
        byte[] bytes = contratoDocumentalService.descargarContratoVigente(id, documentoId);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "inline; filename=contrato-" + id + ".pdf")
                .contentType(MediaType.APPLICATION_PDF)
                .body(bytes);
    }
}
