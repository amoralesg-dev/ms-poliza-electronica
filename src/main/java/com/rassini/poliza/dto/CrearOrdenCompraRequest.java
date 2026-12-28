package com.rassini.poliza.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDate;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CrearOrdenCompraRequest {

    private Long requisicionId;

    @NotBlank(message = "El número de orden de compra (noOc) es obligatorio")
    @Size(max = 50, message = "El número de orden de compra no puede exceder 50 caracteres")
    private String noOc;

    @NotBlank(message = "La empresa es obligatoria")
    @Size(max = 200, message = "La empresa no puede exceder 200 caracteres")
    private String empresa;

    @NotBlank(message = "El proveedor es obligatorio")
    @Size(max = 200, message = "El proveedor no puede exceder 200 caracteres")
    private String proveedor;

    @Size(max = 80, message = "El número de cotización no puede exceder 80 caracteres")
    private String cotizacionNo;

    @NotNull(message = "La fecha de entrega es obligatoria")
    private LocalDate fechaEntrega;

    @NotBlank(message = "La moneda es obligatoria")
    @Size(max = 10, message = "La moneda no puede exceder 10 caracteres")
    private String moneda;

    @NotBlank(message = "El campo autoriza es obligatorio")
    @Size(max = 150, message = "El campo autoriza no puede exceder 150 caracteres")
    private String autoriza;

    @Size(max = 150, message = "El campo realiza no puede exceder 150 caracteres")
    private String realiza;

    @Size(max = 100, message = "El código PG/SPG/PTDA no puede exceder 100 caracteres")
    private String codigoPgSpgPtda;

    @Size(max = 100, message = "La unidad no puede exceder 100 caracteres")
    private String unidadPartidas;

    @NotNull(message = "El subtotal es obligatorio")
    @DecimalMin(value = "0.00", message = "El subtotal no puede ser negativo")
    private BigDecimal subtotal;

    @DecimalMin(value = "0.0000", message = "La tasa de IVA no puede ser negativa")
    private BigDecimal tasaIva;

    @DecimalMin(value = "0.00", message = "El IVA no puede ser negativo")
    private BigDecimal iva;

    @DecimalMin(value = "0.00", message = "El total no puede ser negativo")
    private BigDecimal total;

    @Size(max = 100, message = "El crédito no puede exceder 100 caracteres")
    private String credito;

    @Size(max = 150, message = "La forma de pago no puede exceder 150 caracteres")
    private String formaPago;

    private String domicilioFacturacion;
    private String direccionEntrega;
    private String observaciones;
}
