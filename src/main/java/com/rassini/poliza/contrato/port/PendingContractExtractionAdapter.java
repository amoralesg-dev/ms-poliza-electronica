package com.rassini.poliza.contrato.port;

import com.rassini.poliza.contrato.dto.CampoExtraidoDTO;
import com.rassini.poliza.contrato.dto.ContratoExtraccionDTO;
import com.rassini.poliza.contrato.dto.EstadoValidacionContrato;
import org.springframework.stereotype.Component;

/**
 * Implementación Sprint 3: NO ejecuta IA real, NO inventa datos y JAMÁS marca un contrato como validado.
 * Todos los campos se devuelven en estado NOT_EXTRACTED y el contrato queda en PENDING_EXTRACTION.
 */
@Component
public class PendingContractExtractionAdapter implements ContractDocumentExtractionPort {

    @Override
    public ContratoExtraccionDTO prepararExtraccion(Long requisicionId, Long documentoId, String nombreArchivo, byte[] pdfBytes) {
        return ContratoExtraccionDTO.builder()
                .requisicionId(requisicionId)
                .documentoId(documentoId)
                .nombreArchivo(nombreArchivo)
                .estadoValidacion(EstadoValidacionContrato.PENDING_EXTRACTION)
                .fuenteExtraccion("PENDING_COPILOT_STUDIO_S4")
                .precio(CampoExtraidoDTO.notExtracted())
                .condicionesComerciales(CampoExtraidoDTO.notExtracted())
                .diasCredito(CampoExtraidoDTO.notExtracted())
                .montoIva(CampoExtraidoDTO.notExtracted())
                .proveedorNombre(CampoExtraidoDTO.notExtracted())
                .rfc(CampoExtraidoDTO.notExtracted())
                .numeroContrato(CampoExtraidoDTO.notExtracted())
                .vigenciaInicio(CampoExtraidoDTO.notExtracted())
                .vigenciaFin(CampoExtraidoDTO.notExtracted())
                .moneda(CampoExtraidoDTO.notExtracted())
                .alcance(CampoExtraidoDTO.notExtracted())
                .partidas(CampoExtraidoDTO.notExtracted())
                .anexosYProrrogas(CampoExtraidoDTO.notExtracted())
                .penalizaciones(CampoExtraidoDTO.notExtracted())
                .exclusiones(CampoExtraidoDTO.notExtracted())
                .build();
    }
}
