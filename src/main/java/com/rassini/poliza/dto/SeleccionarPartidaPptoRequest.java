package com.rassini.poliza.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SeleccionarPartidaPptoRequest {

    private Long partidaPresupuestalId;

    private Boolean crearNuevaPartida;

    private String nuevaPartidaClave;

    private String nuevaPartidaNombre;

    private BigDecimal nuevaPartidaMontoAsignado;

    private Long cotizacionSeleccionadaId;

    private String justificacionSeleccion;
}
