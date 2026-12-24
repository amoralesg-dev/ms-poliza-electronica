-- S03-01: Adecuaciones de modelo de datos para Requisicion, Empresa, Referencia Suppliers,
-- Expediente Electronico TR-03 (primera etapa) y Contrato de Justificacion Autorizada para D2.
-- No destructiva y compatible con migraciones V1-V4 (MySQL 8 y H2).

ALTER TABLE requisicion_evaluacion ADD COLUMN empresa_codigo VARCHAR(30) NULL;
ALTER TABLE requisicion_evaluacion ADD COLUMN empresa_nombre VARCHAR(150) NULL;
ALTER TABLE requisicion_evaluacion ADD COLUMN proveedor_seleccionado_code VARCHAR(60) NULL;
ALTER TABLE requisicion_evaluacion ADD COLUMN proveedor_seleccionado_erp_id VARCHAR(60) NULL;
ALTER TABLE requisicion_evaluacion ADD COLUMN condiciones_comerciales VARCHAR(500) NULL;
ALTER TABLE requisicion_evaluacion ADD COLUMN justificacion_estado VARCHAR(30) NULL;
ALTER TABLE requisicion_evaluacion ADD COLUMN justificacion_documento_id BIGINT NULL;
ALTER TABLE requisicion_evaluacion ADD COLUMN workflow_business_key VARCHAR(80) NULL;

CREATE INDEX idx_req_eval_empresa_cc
    ON requisicion_evaluacion (empresa_codigo, centro_costo_clave);

CREATE INDEX idx_req_eval_justificacion_estado
    ON requisicion_evaluacion (justificacion_estado);

ALTER TABLE cat_proveedor_potencial ADD COLUMN supplier_code_ref VARCHAR(60) NULL;
ALTER TABLE cat_proveedor_potencial ADD COLUMN erp_id_qad_ref VARCHAR(60) NULL;

CREATE TABLE expediente_documento (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    requisicion_id BIGINT NOT NULL,
    tipo_documento VARCHAR(50) NOT NULL,
    nombre_archivo VARCHAR(255) NOT NULL,
    ruta_almacenamiento VARCHAR(500) NULL,
    content_type VARCHAR(120) NULL,
    tamano_bytes BIGINT NULL,
    sha256_hash VARCHAR(64) NULL,
    subido_por VARCHAR(120) NOT NULL,
    observaciones VARCHAR(500) NULL,
    activo BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_exp_doc_requisicion FOREIGN KEY (requisicion_id) REFERENCES requisicion_evaluacion(id)
);

CREATE INDEX idx_exp_doc_requisicion_tipo
    ON expediente_documento (requisicion_id, tipo_documento);
