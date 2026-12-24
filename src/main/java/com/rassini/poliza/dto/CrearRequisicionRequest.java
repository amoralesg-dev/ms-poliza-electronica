package com.rassini.poliza.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CrearRequisicionRequest {

    @NotBlank(message = "El título de la necesidad es obligatorio")
    private String tituloNecesidad;

    @NotBlank(message = "La descripción de la necesidad es obligatoria")
    private String descripcionNecesidad;

    @NotBlank(message = "El alcance técnico o funcional es obligatorio")
    private String alcanceTecnico;

    @NotBlank(message = "El centro de costos es obligatorio")
    private String centroCostoClave;

    private String empresaClave;

    private String moneda;

    private BigDecimal montoEstimado;

    private Boolean existeContrato;

    // Datos opcionales si ya tiene contrato
    private String contratoNumero;
    private String contratoProveedorNombre;
    private String contratoRfc;
    private BigDecimal contratoPrecio;
    private BigDecimal contratoMontoIva;
    private Integer contratoDiasCredito;
    private String contratoCondicionesComerciales;
}
