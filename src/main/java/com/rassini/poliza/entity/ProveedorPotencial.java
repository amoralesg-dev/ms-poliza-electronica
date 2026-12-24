package com.rassini.poliza.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "cat_proveedor_potencial")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ProveedorPotencial {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "codigo_proveedor", nullable = false, unique = true, length = 40)
    private String codigoProveedor;

    @Column(name = "razon_social", nullable = false, length = 200)
    private String razonSocial;

    @Column(name = "rfc", nullable = false, length = 20)
    private String rfc;

    @Column(name = "contacto_nombre", length = 150)
    private String contactoNombre;

    @Column(name = "email", length = 150)
    private String email;

    @Column(name = "telefono", length = 50)
    private String telefono;

    @Column(name = "categoria", length = 100)
    private String categoria;

    @Column(name = "existe_en_graphite", nullable = false)
    private Boolean existeEnGraphite;

    @Column(name = "supplier_code_ref", length = 60)
    private String supplierCodeRef;

    @Column(name = "erp_id_qad_ref", length = 60)
    private String erpIdQadRef;

    @Column(name = "activo", nullable = false)
    private Boolean activo;
}
