package com.rassini.poliza.dto;

import com.rassini.poliza.entity.BitacoraAprobacionNegocio;
import com.rassini.poliza.entity.CotizacionProveedor;
import com.rassini.poliza.entity.PartidaPresupuestal;
import com.rassini.poliza.entity.RequisicionEvaluacion;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;
import java.util.Map;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class RequisicionDetalleResponse {
    private RequisicionEvaluacion requisicion;
    private List<CotizacionProveedor> cotizaciones;
    private PartidaPresupuestal partidaPresupuestal;
    private List<BitacoraAprobacionNegocio> bitacoraAprobaciones;
    private Map<String, Object> workflowInstance;
    private int pendingOutboxEvents;
}
