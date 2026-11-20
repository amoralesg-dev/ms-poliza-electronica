package com.rassini.poliza.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class EjecutarAutorizacionRequest {

    @NotBlank(message = "La acción (APPROVE, REJECT, RETURN) es obligatoria")
    private String action;

    private String comment;

    private String taskId;
}
