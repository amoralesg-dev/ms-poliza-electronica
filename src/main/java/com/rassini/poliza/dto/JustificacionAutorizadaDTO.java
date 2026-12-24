package com.rassini.poliza.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.util.List;

/**
 * Contrato interno preliminar de Justificación Autorizada para coordinación D1 -> D2
 * (insumo de GENERACION_OC sin acceso directo a Graphite ni duplicación de catálogo).
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class JustificacionAutorizadaDTO {

    private Long justificacionId;
    private String folioRequisicion;
    private String estado;
    private String empresaCodigo;
    private String empresaNombre;
    private String centroCostoClave;
    private ProveedorSeleccionadoDTO proveedor;
    private List<PartidaJustificacionDTO> partidas;
    private BigDecimal importeTotal;
    private String moneda;
    private String condicionesComerciales;
    private DocumentoJustificacionDTO documentoJustificacion;
    private WorkflowCorrelacionDTO workflowCorrelacion;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class ProveedorSeleccionadoDTO {
        private String supplierCodeRef;
        private String erpIdQadRef;
        private String rfc;
        private String razonSocial;
        private Boolean existeEnGraphite;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class PartidaJustificacionDTO {
        private Long partidaPresupuestalId;
        private String partidaPresupuestalClave;
        private String descripcion;
        private BigDecimal importe;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class DocumentoJustificacionDTO {
        private Long documentoId;
        private String nombreArchivo;
        private String contentType;
        private String sha256Hash;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class WorkflowCorrelacionDTO {
        private String applicationCode;
        private String evaluacionProcessInstanceId;
        private String evaluacionBusinessKey;
    }
}
