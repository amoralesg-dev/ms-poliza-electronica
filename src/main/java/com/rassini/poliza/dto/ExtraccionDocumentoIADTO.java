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
public class ExtraccionDocumentoIADTO {
    private String tipoDocumento; // COTIZACION | CONTRATO
    private String archivoNombre;
    private String proveedorNombre;
    private String rfc;
    private String moneda;
    private BigDecimal precio;
    private BigDecimal montoIva;
    private BigDecimal totalConIva;
    private String tiempoEntrega;
    private String condicionesComerciales;
    private Integer diasCredito;
    private String cumplimientoFiscalLegal;
    private String fuenteExtraccion; // OPENAI_API | LOCAL_PDF_AI_EXTRACTOR
    private String resumenTextoExtraido;
}
