package com.rassini.poliza.controller;

import com.rassini.poliza.dto.EmpresaDTO;
import com.rassini.poliza.service.EmpresaService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/catalogos/empresas")
@RequiredArgsConstructor
@Tag(name = "Catálogo de Empresas", description = "Catálogo corporativo de empresas Rassini")
public class EmpresaController {

    private final EmpresaService empresaService;

    @GetMapping
    @PreAuthorize("hasAnyAuthority('POLIZA_CATALOGO_VER', 'POLIZA_CATALOGOS_ADMIN', 'POLIZA_EV_REQUISICION_CREAR', 'POLIZA_EV_REQUISICION_VER_PROPIAS')")
    @Operation(summary = "Listar empresas corporativas con filtros opcionales")
    public ResponseEntity<List<EmpresaDTO>> listarEmpresas(
            @RequestParam(required = false) Boolean activo,
            @RequestParam(required = false) String search) {
        return ResponseEntity.ok(empresaService.listarEmpresas(activo, search));
    }
}
