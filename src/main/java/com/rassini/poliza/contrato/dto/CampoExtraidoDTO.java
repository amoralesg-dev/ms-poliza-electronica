package com.rassini.poliza.contrato.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.ArrayList;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CampoExtraidoDTO<T> {
    private T valor;
    private EstadoExtraccionCampo estado;

    @Builder.Default
    private List<Integer> paginasOrigen = new ArrayList<>();

    public static <T> CampoExtraidoDTO<T> notExtracted() {
        return CampoExtraidoDTO.<T>builder()
                .valor(null)
                .estado(EstadoExtraccionCampo.NOT_EXTRACTED)
                .paginasOrigen(List.of())
                .build();
    }
}
