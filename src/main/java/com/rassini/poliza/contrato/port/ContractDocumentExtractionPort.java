package com.rassini.poliza.contrato.port;

import com.rassini.poliza.contrato.dto.ContratoExtraccionDTO;

/**
 * Puerto interno de extracción documental de contratos (Sprint 3: preparación sin IA real;
 * Sprint 4: integración con Microsoft Copilot Studio).
 */
public interface ContractDocumentExtractionPort {

    ContratoExtraccionDTO prepararExtraccion(Long requisicionId, Long documentoId, String nombreArchivo, byte[] pdfBytes);
}
