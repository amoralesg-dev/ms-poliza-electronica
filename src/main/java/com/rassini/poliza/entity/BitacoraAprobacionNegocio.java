package com.rassini.poliza.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Entity
@Table(name = "bitacora_aprobacion_negocio")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class BitacoraAprobacionNegocio {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "requisicion_id", nullable = false)
    private Long requisicionId;

    @Column(name = "nivel_autorizacion", nullable = false, length = 80)
    private String nivelAutorizacion;

    @Column(name = "accion", nullable = false, length = 40)
    private String accion;

    @Column(name = "usuario_username", nullable = false, length = 120)
    private String usuarioUsername;

    @Column(name = "rol_usuario", length = 80)
    private String rolUsuario;

    @Column(name = "comentario", length = 1000)
    private String comentario;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;
}
