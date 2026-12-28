package com.rassini.poliza.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class OrdenCompraResponse {

    private Long id;
    private Long requisicionId;
    private String noOc;
    private String empresa;
    private String proveedor;
    private String cotizacionNo;
    private LocalDate fechaEntrega;
    private String moneda;
    private String autoriza;
    private String realiza;
    private String codigoPgSpgPtda;
    private String unidadPartidas;
    private BigDecimal subtotal;
    private BigDecimal tasaIva;
    private BigDecimal iva;
    private BigDecimal total;
    private String credito;
    private String formaPago;
    private String domicilioFacturacion;
    private String direccionEntrega;
    private String observaciones;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
