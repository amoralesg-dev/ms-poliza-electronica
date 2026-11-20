package com.rassini.poliza.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CompletarDatosTecnicosRequest {

    @NotNull(message = "El ID de cotización es obligatorio")
    private Long cotizacionId;

    @NotNull(message = "La calificación de calidad técnica (1-100) es obligatoria")
    @Min(1)
    @Max(100)
    private Integer calidadTecnica;

    @NotNull(message = "La calificación de capacidad operativa (1-100) es obligatoria")
    @Min(1)
    @Max(100)
    private Integer capacidadOperativa;

    @NotNull(message = "La calificación de experiencia (1-100) es obligatoria")
    @Min(1)
    @Max(100)
    private Integer experiencia;

    @NotBlank(message = "La especificación de garantía es obligatoria")
    private String garantia;

    private String observaciones;
}
