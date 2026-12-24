package com.rassini.poliza.repository;

import com.rassini.poliza.entity.ProveedorPotencial;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface ProveedorPotencialRepository extends JpaRepository<ProveedorPotencial, Long> {
    List<ProveedorPotencial> findByActivoTrueOrderByRazonSocialAsc();

    boolean existsByCodigoProveedorIgnoreCase(String codigoProveedor);

    Optional<ProveedorPotencial> findByCodigoProveedorIgnoreCase(String codigoProveedor);
}
