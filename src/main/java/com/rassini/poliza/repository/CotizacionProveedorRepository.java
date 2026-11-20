package com.rassini.poliza.repository;

import com.rassini.poliza.entity.CotizacionProveedor;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface CotizacionProveedorRepository extends JpaRepository<CotizacionProveedor, Long> {
    List<CotizacionProveedor> findByRequisicionIdOrderByIdAsc(Long requisicionId);
}
