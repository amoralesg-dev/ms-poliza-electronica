package com.rassini.poliza.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class RegistrarCotizacionRequest {

    private Long proveedorId;

    @NotBlank(message = "El nombre del proveedor es obligatorio")
    private String proveedorNombre;

    @NotBlank(message = "El RFC del proveedor es obligatorio")
    private String rfc;

    private String archivoNombre;

    private String moneda;

    @NotNull(message = "El precio es obligatorio")
    private BigDecimal precio;

    @NotNull(message = "El monto de IVA es obligatorio")
    private BigDecimal montoIva;

    @NotBlank(message = "El tiempo de entrega es obligatorio")
    private String tiempoEntrega;

    @NotBlank(message = "Las condiciones comerciales son obligatorias")
    private String condicionesComerciales;

    @NotNull(message = "Los días de crédito son obligatorios")
    private Integer diasCredito;

    @NotBlank(message = "El cumplimiento fiscal y legal es obligatorio")
    private String cumplimientoFiscalLegal;

    private String fuenteExtraccion;
}
