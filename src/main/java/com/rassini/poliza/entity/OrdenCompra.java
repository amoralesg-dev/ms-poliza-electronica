package com.rassini.poliza.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(name = "orden_compra")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class OrdenCompra {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "requisicion_id")
    private Long requisicionId;

    @Column(name = "no_oc", nullable = false, unique = true, length = 50)
    private String noOc;

    @Column(name = "empresa", nullable = false, length = 200)
    private String empresa;

    @Column(name = "proveedor", nullable = false, length = 200)
    private String proveedor;

    @Column(name = "cotizacion_no", length = 80)
    private String cotizacionNo;

    @Column(name = "fecha_entrega", nullable = false)
    private LocalDate fechaEntrega;

    @Column(name = "moneda", nullable = false, length = 10)
    private String moneda;

    @Column(name = "autoriza", nullable = false, length = 150)
    private String autoriza;

    @Column(name = "realiza", nullable = false, length = 150)
    private String realiza;

    @Column(name = "codigo_pg_spg_ptda", length = 100)
    private String codigoPgSpgPtda;

    @Column(name = "unidad_partidas", length = 100)
    private String unidadPartidas;

    @Column(name = "subtotal", nullable = false, precision = 18, scale = 2)
    private BigDecimal subtotal;

    @Column(name = "tasa_iva", nullable = false, precision = 5, scale = 4)
    private BigDecimal tasaIva;

    @Column(name = "iva", nullable = false, precision = 18, scale = 2)
    private BigDecimal iva;

    @Column(name = "total", nullable = false, precision = 18, scale = 2)
    private BigDecimal total;

    @Column(name = "credito", length = 100)
    private String credito;

    @Column(name = "forma_pago", length = 150)
    private String formaPago;

    @Column(name = "domicilio_facturacion", columnDefinition = "TEXT")
    private String domicilioFacturacion;

    @Column(name = "direccion_entrega", columnDefinition = "TEXT")
    private String direccionEntrega;

    @Column(name = "observaciones", columnDefinition = "TEXT")
    private String observaciones;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;
}
