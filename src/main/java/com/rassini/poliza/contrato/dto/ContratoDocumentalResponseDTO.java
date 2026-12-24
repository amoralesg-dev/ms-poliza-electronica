package com.rassini.poliza.contrato.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ContratoDocumentalResponseDTO {
    private Long requisicionId;
    private Long documentoId;
    private String tipoDocumento;
    private String nombreArchivo;
    private String contentType;
    private Long tamanoBytes;
    private String sha256Hash;
    private String subidoPor;
    private LocalDateTime createdAt;
    private EstadoValidacionContrato estadoValidacion;
    private ContratoExtraccionDTO extraccion;
}
