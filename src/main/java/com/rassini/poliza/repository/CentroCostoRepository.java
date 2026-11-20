package com.rassini.poliza.repository;

import com.rassini.poliza.entity.CentroCosto;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface CentroCostoRepository extends JpaRepository<CentroCosto, Long> {
    List<CentroCosto> findByActivoTrueOrderByClaveAsc();
    Optional<CentroCosto> findByClave(String clave);
}
