package com.rassini.poliza.repository;

import com.rassini.poliza.entity.BitacoraAprobacionNegocio;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface BitacoraAprobacionNegocioRepository extends JpaRepository<BitacoraAprobacionNegocio, Long> {
    List<BitacoraAprobacionNegocio> findByRequisicionIdOrderByCreatedAtAsc(Long requisicionId);
}
