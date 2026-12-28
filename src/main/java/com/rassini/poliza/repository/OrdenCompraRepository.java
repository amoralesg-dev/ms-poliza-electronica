package com.rassini.poliza.repository;

import com.rassini.poliza.entity.OrdenCompra;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface OrdenCompraRepository extends JpaRepository<OrdenCompra, Long> {

    boolean existsByNoOc(String noOc);

    Optional<OrdenCompra> findByNoOc(String noOc);
}
