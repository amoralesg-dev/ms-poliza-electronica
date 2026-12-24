package com.rassini.poliza.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CrearProveedorPotencialRequest {

    @NotBlank(message = "El código de proveedor es obligatorio")
    @Size(max = 40)
    private String codigoProveedor;

    @NotBlank(message = "La razón social es obligatoria")
    @Size(max = 200)
    private String razonSocial;

    @NotBlank(message = "El RFC es obligatorio")
    @Size(max = 20)
    private String rfc;

    @Size(max = 150)
    private String contactoNombre;

    @Size(max = 150)
    private String email;

    @Size(max = 50)
    private String telefono;

    @Size(max = 100)
    private String categoria;

    private Boolean existeEnGraphite;

    /** Referencia opcional al catálogo interno suppliers de graphite-client (sin duplicar maestro) */
    @Size(max = 60)
    private String supplierCodeRef;

    @Size(max = 60)
    private String erpIdQadRef;
}
