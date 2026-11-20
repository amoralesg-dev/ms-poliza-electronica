package com.rassini.poliza.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "cotizacion_proveedor")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CotizacionProveedor {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "requisicion_id", nullable = false)
    private Long requisicionId;

    @Column(name = "proveedor_id")
    private Long proveedorId;

    @Column(name = "proveedor_nombre", nullable = false, length = 200)
    private String proveedorNombre;

    @Column(name = "rfc", nullable = false, length = 20)
    private String rfc;

    @Column(name = "archivo_nombre", length = 255)
    private String archivoNombre;

    @Column(name = "moneda", nullable = false, length = 10)
    private String moneda;

    @Column(name = "precio", nullable = false, precision = 18, scale = 2)
    private BigDecimal precio;

    @Column(name = "monto_iva", nullable = false, precision = 18, scale = 2)
    private BigDecimal montoIva;

    @Column(name = "total_con_iva", nullable = false, precision = 18, scale = 2)
    private BigDecimal totalConIva;

    @Column(name = "tiempo_entrega", nullable = false, length = 120)
    private String tiempoEntrega;

    @Column(name = "condiciones_comerciales", nullable = false, length = 500)
    private String condicionesComerciales;

    @Column(name = "dias_credito", nullable = false)
    private Integer diasCredito;

    @Column(name = "cumplimiento_fiscal_legal", nullable = false, length = 200)
    private String cumplimientoFiscalLegal;

    @Column(name = "fuente_extraccion", nullable = false, length = 50)
    private String fuenteExtraccion;

    @Column(name = "calidad_tecnica")
    private Integer calidadTecnica;

    @Column(name = "capacidad_operativa")
    private Integer capacidadOperativa;

    @Column(name = "experiencia")
    private Integer experiencia;

    @Column(name = "garantia", length = 200)
    private String garantia;

    @Column(name = "puntaje_economico", precision = 6, scale = 2)
    private BigDecimal puntajeEconomico;

    @Column(name = "puntaje_tecnico", precision = 6, scale = 2)
    private BigDecimal puntajeTecnico;

    @Column(name = "puntaje_total", precision = 6, scale = 2)
    private BigDecimal puntajeTotal;

    @Column(name = "seleccionada", nullable = false)
    private Boolean seleccionada;

    @Column(name = "observaciones", length = 500)
    private String observaciones;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;
}
