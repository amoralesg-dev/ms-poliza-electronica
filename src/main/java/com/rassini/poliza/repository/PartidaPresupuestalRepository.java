package com.rassini.poliza.repository;

import com.rassini.poliza.entity.PartidaPresupuestal;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface PartidaPresupuestalRepository extends JpaRepository<PartidaPresupuestal, Long> {
    List<PartidaPresupuestal> findByCentroCostoClaveAndActivaTrueOrderByClavePartidaAsc(String centroCostoClave);
    List<PartidaPresupuestal> findByActivaTrueOrderByCentroCostoClaveAscClavePartidaAsc();
}
