package com.rassini.poliza.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class RegistrarExpedienteDocumentoRequest {

    @NotBlank(message = "El tipo de documento es obligatorio")
    @Size(max = 50)
    private String tipoDocumento;

    @NotBlank(message = "El nombre de archivo es obligatorio")
    @Size(max = 255)
    private String nombreArchivo;

    @Size(max = 500)
    private String rutaAlmacenamiento;

    @Size(max = 120)
    private String contentType;

    private Long tamanoBytes;

    @Size(max = 64)
    private String sha256Hash;

    @Size(max = 500)
    private String observaciones;
}
