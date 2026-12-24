package com.rassini.poliza.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * Primera etapa del Expediente Electrónico (TR-03): referencias documentales y adjuntos
 * asociados a una requisición de Evaluación de Proveedores.
 */
@Entity
@Table(name = "expediente_documento")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ExpedienteDocumento {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "requisicion_id", nullable = false)
    private Long requisicionId;

    @Column(name = "tipo_documento", nullable = false, length = 50)
    private String tipoDocumento;

    @Column(name = "nombre_archivo", nullable = false, length = 255)
    private String nombreArchivo;

    @Column(name = "ruta_almacenamiento", length = 500)
    private String rutaAlmacenamiento;

    @Column(name = "content_type", length = 120)
    private String contentType;

    @Column(name = "tamano_bytes")
    private Long tamanoBytes;

    @Column(name = "sha256_hash", length = 64)
    private String sha256Hash;

    @Column(name = "subido_por", nullable = false, length = 120)
    private String subidoPor;

    @Column(name = "observaciones", length = 500)
    private String observaciones;

    @Column(name = "activo", nullable = false)
    @Builder.Default
    private Boolean activo = true;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;
}
