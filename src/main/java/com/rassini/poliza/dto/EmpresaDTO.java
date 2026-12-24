package com.rassini.poliza.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class EmpresaDTO {
    private Long id;
    private String clave;
    private String razonSocial;
    private String rfc;
    private String businessUnitCode;
    private Boolean activo;
    private List<String> clasificaciones;
}
