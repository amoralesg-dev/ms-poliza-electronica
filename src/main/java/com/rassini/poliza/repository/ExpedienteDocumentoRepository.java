package com.rassini.poliza.repository;

import com.rassini.poliza.entity.ExpedienteDocumento;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ExpedienteDocumentoRepository extends JpaRepository<ExpedienteDocumento, Long> {

    List<ExpedienteDocumento> findByRequisicionIdAndActivoTrueOrderByCreatedAtDesc(Long requisicionId);

    List<ExpedienteDocumento> findByRequisicionIdAndTipoDocumentoAndActivoTrue(Long requisicionId, String tipoDocumento);
}
