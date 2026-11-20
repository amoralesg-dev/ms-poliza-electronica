package com.rassini.poliza.repository;

import com.rassini.poliza.entity.RequisicionEvaluacion;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface RequisicionEvaluacionRepository extends JpaRepository<RequisicionEvaluacion, Long> {
    List<RequisicionEvaluacion> findAllByOrderByCreatedAtDesc();
    Optional<RequisicionEvaluacion> findByFolio(String folio);
    Optional<RequisicionEvaluacion> findByProcessInstanceId(String processInstanceId);
}
