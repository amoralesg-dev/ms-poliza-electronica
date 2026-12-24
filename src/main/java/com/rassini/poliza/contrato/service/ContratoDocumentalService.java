package com.rassini.poliza.contrato.service;

import com.rassini.poliza.contrato.dto.ContratoDocumentalResponseDTO;
import com.rassini.poliza.entity.RequisicionEvaluacion;
import org.springframework.web.multipart.MultipartFile;

public interface ContratoDocumentalService {

    ContratoDocumentalResponseDTO cargarContratoVigente(Long requisicionId, MultipartFile file, String username);

    ContratoDocumentalResponseDTO obtenerContratoVigente(Long requisicionId);

    byte[] descargarContratoVigente(Long requisicionId, Long documentoId);

    void assertContratoValidadoParaContinuar(RequisicionEvaluacion requisicion);
}
