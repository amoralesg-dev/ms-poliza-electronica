package com.rassini.poliza.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "cat_centro_costo")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CentroCosto {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "clave", nullable = false, unique = true, length = 30)
    private String clave;

    @Column(name = "nombre", nullable = false, length = 150)
    private String nombre;

    @Column(name = "empresa_clave", nullable = false, length = 30)
    private String empresaClave;

    @Column(name = "responsable_username", nullable = false, length = 120)
    private String responsableUsername;

    @Column(name = "codigo_qad", length = 50)
    private String codigoQad;

    @Column(name = "activo", nullable = false)
    private Boolean activo;

    @Column(name = "ejercicio_fiscal")
    private Integer ejercicioFiscal;

    @Column(name = "responsable_original", length = 100)
    private String responsableOriginal;

    @Column(name = "nivel")
    private Integer nivel;

    @Column(name = "responsable_pe2026_id")
    private Long responsablePe2026Id;

    @Column(name = "asignado_por", length = 100)
    private String asignadoPor;

    @Column(name = "fecha_asignacion")
    private java.time.LocalDateTime fechaAsignacion;
}
