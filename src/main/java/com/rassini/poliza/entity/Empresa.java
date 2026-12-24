package com.rassini.poliza.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.LinkedHashSet;
import java.util.Set;

@Entity
@Table(name = "cat_empresa")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Empresa {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "clave", nullable = false, unique = true, length = 30)
    private String clave;

    @Column(name = "razon_social", nullable = false, length = 200)
    private String razonSocial;

    @Column(name = "rfc", length = 20)
    private String rfc;

    @Column(name = "business_unit_code", length = 20)
    private String businessUnitCode;

    @Column(name = "activo", nullable = false)
    private Boolean activo;

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "cat_empresa_clasificacion", joinColumns = @JoinColumn(name = "empresa_id"))
    @Column(name = "clasificacion", length = 1, nullable = false)
    @Builder.Default
    private Set<String> clasificaciones = new LinkedHashSet<>();

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;

    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;
}
