package com.rassini.poliza.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "partida_presupuestal")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PartidaPresupuestal {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "clave_partida", nullable = false, unique = true, length = 50)
    private String clavePartida;

    @Column(name = "nombre_partida", nullable = false, length = 200)
    private String nombrePartida;

    @Column(name = "centro_costo_clave", nullable = false, length = 30)
    private String centroCostoClave;

    @Column(name = "anio_fiscal", nullable = false)
    private Integer anioFiscal;

    @Column(name = "moneda", nullable = false, length = 10)
    private String moneda;

    @Column(name = "monto_asignado", nullable = false, precision = 18, scale = 2)
    private BigDecimal montoAsignado;

    @Column(name = "monto_comprometido", nullable = false, precision = 18, scale = 2)
    private BigDecimal montoComprometido;

    @Column(name = "monto_ejercido", nullable = false, precision = 18, scale = 2)
    private BigDecimal montoEjercido;

    @Column(name = "monto_disponible", nullable = false, precision = 18, scale = 2)
    private BigDecimal montoDisponible;

    @Column(name = "creada_en_evaluacion", nullable = false)
    private Boolean creadaEnEvaluacion;

    @Column(name = "activa", nullable = false)
    private Boolean activa;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;
}
