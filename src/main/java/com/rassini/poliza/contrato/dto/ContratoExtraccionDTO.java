package com.rassini.poliza.contrato.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/**
 * Contrato estructurado de extracción documental para contratos vigentes (Flujo 1 - EV-02 / TR-03).
 * Cada campo distingue EXTRACTED, NOT_EXTRACTED y AMBIGUOUS con referencias de páginas de origen.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ContratoExtraccionDTO {

    private Long requisicionId;
    private Long documentoId;
    private String nombreArchivo;
    private EstadoValidacionContrato estadoValidacion;
    private String fuenteExtraccion;

    // Campos mínimos del Master Proveedores
    private CampoExtraidoDTO<BigDecimal> precio;
    private CampoExtraidoDTO<String> condicionesComerciales;
    private CampoExtraidoDTO<Integer> diasCredito;
    private CampoExtraidoDTO<BigDecimal> montoIva;

    // Campos contractuales adicionales
    private CampoExtraidoDTO<String> proveedorNombre;
    private CampoExtraidoDTO<String> rfc;
    private CampoExtraidoDTO<String> numeroContrato;
    private CampoExtraidoDTO<LocalDate> vigenciaInicio;
    private CampoExtraidoDTO<LocalDate> vigenciaFin;
    private CampoExtraidoDTO<String> moneda;
    private CampoExtraidoDTO<String> alcance;
    private CampoExtraidoDTO<List<String>> partidas;
    private CampoExtraidoDTO<List<String>> anexosYProrrogas;
    private CampoExtraidoDTO<String> penalizaciones;
    private CampoExtraidoDTO<String> exclusiones;
}
