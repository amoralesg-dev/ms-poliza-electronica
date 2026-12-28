package com.rassini.poliza.controller;

import com.rassini.poliza.dto.CrearOrdenCompraRequest;
import com.rassini.poliza.dto.OrdenCompraResponse;
import com.rassini.poliza.service.OrdenCompraService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/ordenes-compra")
@RequiredArgsConstructor
@Tag(name = "Órdenes de Compra", description = "Operaciones para la generación y persistencia de Órdenes de Compra")
public class OrdenCompraController {

    private final OrdenCompraService ordenCompraService;

    @Operation(summary = "Crear una orden de compra",
               description = "Registra los datos de elaboración de una orden de compra en la tabla orden_compra")
    @PostMapping
    @PreAuthorize("@environment.getProperty('app.security.local-bypass-orden-compra', T(Boolean), false) or hasAnyAuthority('POLIZA_OC_CREAR','POLIZA_CATALOGOS_ADMIN','POLIZA_ACCESS')")
    public ResponseEntity<OrdenCompraResponse> crearOrdenCompra(
            @Valid @RequestBody CrearOrdenCompraRequest request,
            Authentication authentication) {
        String actingUser = authentication != null ? authentication.getName() : null;
        OrdenCompraResponse response = ordenCompraService.crearOrdenCompra(request, actingUser);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }
}
