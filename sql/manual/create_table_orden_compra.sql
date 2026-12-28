-- =================================================================================
-- Script manual: Creación de tabla orden_compra
-- Base de datos: rassini_poliza_db
-- Propósito: Persistir los datos de Step 3 ("Elaboración de Orden de Compra")
--            del flujo "Generación de Orden de Compra".
-- Nota: Ubicado fuera de src/main/resources/db/migration para ejecución manual
--       sin interferir con las migraciones Flyway (V1-V4 / V5 de D1).
-- =================================================================================

USE rassini_poliza_db;

CREATE TABLE IF NOT EXISTS orden_compra (
    id BIGINT NOT NULL AUTO_INCREMENT,
    -- Relación opcional con la requisición evaluada (V1: requisicion_evaluacion)
    requisicion_id BIGINT NULL,
    -- Sección: Encabezado
    no_oc VARCHAR(50) NOT NULL,
    empresa VARCHAR(200) NOT NULL,
    proveedor VARCHAR(200) NOT NULL,
    cotizacion_no VARCHAR(80) NULL,
    fecha_entrega DATE NOT NULL,
    moneda VARCHAR(10) NOT NULL DEFAULT 'MXN',
    autoriza VARCHAR(150) NOT NULL,
    realiza VARCHAR(150) NOT NULL,
    -- Sección: Partidas de la Orden (campos de cabecera y totales)
    codigo_pg_spg_ptda VARCHAR(100) NULL,
    unidad_partidas VARCHAR(100) NULL,
    subtotal DECIMAL(18,2) NOT NULL DEFAULT 0.00,
    tasa_iva DECIMAL(5,4) NOT NULL DEFAULT 0.1600,
    iva DECIMAL(18,2) NOT NULL DEFAULT 0.00,
    total DECIMAL(18,2) NOT NULL DEFAULT 0.00,
    -- Sección: Facturación, Entrega y Condiciones
    credito VARCHAR(100) NULL,
    forma_pago VARCHAR(150) NULL,
    domicilio_facturacion TEXT NULL,
    direccion_entrega TEXT NULL,
    observaciones TEXT NULL,
    -- Auditoría (convención Rassini)
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    UNIQUE KEY uk_orden_compra_no_oc (no_oc),
    KEY idx_orden_compra_requisicion (requisicion_id),
    KEY idx_orden_compra_proveedor (proveedor),
    KEY idx_orden_compra_fecha_entrega (fecha_entrega),
    CONSTRAINT fk_orden_compra_requisicion
        FOREIGN KEY (requisicion_id) REFERENCES requisicion_evaluacion (id)
) ENGINE=InnoDB
  DEFAULT CHARSET=utf8mb4
  COLLATE=utf8mb4_unicode_ci
  COMMENT='Órdenes de compra generadas en el flujo Generación de Orden de Compra';
