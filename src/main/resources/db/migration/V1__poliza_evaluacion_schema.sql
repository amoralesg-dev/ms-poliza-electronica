-- =================================================================================
-- V1__poliza_evaluacion_schema.sql
-- Esquema de negocio para Póliza Electrónica (Fase 1: Evaluación de Proveedores)
-- Incluye Catálogos, Requisiciones, Cotizaciones, Contratos, Presupuestos y Transactional Outbox
-- =================================================================================

CREATE TABLE IF NOT EXISTS cat_centro_costo (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    clave VARCHAR(30) NOT NULL UNIQUE,
    nombre VARCHAR(150) NOT NULL,
    empresa_clave VARCHAR(30) NOT NULL,
    responsable_username VARCHAR(120) NOT NULL,
    codigo_qad VARCHAR(50),
    activo BOOLEAN NOT NULL DEFAULT TRUE
);

CREATE TABLE IF NOT EXISTS partida_presupuestal (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    clave_partida VARCHAR(50) NOT NULL UNIQUE,
    nombre_partida VARCHAR(200) NOT NULL,
    centro_costo_clave VARCHAR(30) NOT NULL,
    anio_fiscal INTEGER NOT NULL,
    moneda VARCHAR(10) NOT NULL DEFAULT 'MXN',
    monto_asignado DECIMAL(18,2) NOT NULL,
    monto_comprometido DECIMAL(18,2) NOT NULL DEFAULT 0.00,
    monto_ejercido DECIMAL(18,2) NOT NULL DEFAULT 0.00,
    monto_disponible DECIMAL(18,2) NOT NULL,
    creada_en_evaluacion BOOLEAN NOT NULL DEFAULT FALSE,
    activa BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS cat_proveedor_potencial (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    codigo_proveedor VARCHAR(40) NOT NULL UNIQUE,
    razon_social VARCHAR(200) NOT NULL,
    rfc VARCHAR(20) NOT NULL,
    contacto_nombre VARCHAR(150),
    email VARCHAR(150),
    telefono VARCHAR(50),
    categoria VARCHAR(100),
    existe_en_graphite BOOLEAN NOT NULL DEFAULT TRUE,
    activo BOOLEAN NOT NULL DEFAULT TRUE
);

CREATE TABLE IF NOT EXISTS requisicion_evaluacion (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    folio VARCHAR(40) NOT NULL UNIQUE,
    solicitante_username VARCHAR(120) NOT NULL,
    centro_costo_clave VARCHAR(30) NOT NULL,
    registro_cc_creado BOOLEAN NOT NULL DEFAULT FALSE,
    titulo_necesidad VARCHAR(200) NOT NULL,
    descripcion_necesidad TEXT NOT NULL,
    alcance_tecnico TEXT,
    moneda VARCHAR(10) NOT NULL DEFAULT 'USD',
    monto_estimado DECIMAL(18,2),
    existe_contrato BOOLEAN NOT NULL DEFAULT FALSE,
    -- Campos de Contrato (cuando existe_contrato = TRUE)
    contrato_numero VARCHAR(80),
    contrato_proveedor_nombre VARCHAR(200),
    contrato_rfc VARCHAR(20),
    contrato_archivo_nombre VARCHAR(255),
    contrato_precio DECIMAL(18,2),
    contrato_monto_iva DECIMAL(18,2),
    contrato_dias_credito INTEGER,
    contrato_condiciones_comerciales VARCHAR(500),
    contrato_fuente_extraccion VARCHAR(50),
    -- Campos de Excepción de Cotizaciones (< 3 cotizaciones)
    existen_tres_cotizaciones BOOLEAN NOT NULL DEFAULT FALSE,
    justificacion_excepcion TEXT,
    -- Campos de Selección y Presupuesto
    cotizacion_seleccionada_id BIGINT,
    proveedor_seleccionado_nombre VARCHAR(200),
    monto_evaluado DECIMAL(18,2),
    partida_presupuestal_id BIGINT,
    partida_presupuestal_clave VARCHAR(50),
    excede_o_no_existe_ppto BOOLEAN NOT NULL DEFAULT FALSE,
    justificacion_seleccion TEXT,
    formato_justificacion_generado BOOLEAN NOT NULL DEFAULT FALSE,
    -- Estado del Proceso y Correlación con ms-workflow
    etapa_actual VARCHAR(100) NOT NULL,
    estatus_global VARCHAR(50) NOT NULL,
    process_instance_id VARCHAR(100),
    workflow_sync_status VARCHAR(40) NOT NULL DEFAULT 'PENDING_SYNC',
    version_lock BIGINT NOT NULL DEFAULT 0,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS cotizacion_proveedor (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    requisicion_id BIGINT NOT NULL,
    proveedor_id BIGINT,
    proveedor_nombre VARCHAR(200) NOT NULL,
    rfc VARCHAR(20) NOT NULL,
    archivo_nombre VARCHAR(255),
    moneda VARCHAR(10) NOT NULL DEFAULT 'USD',
    precio DECIMAL(18,2) NOT NULL,
    monto_iva DECIMAL(18,2) NOT NULL,
    total_con_iva DECIMAL(18,2) NOT NULL,
    tiempo_entrega VARCHAR(120) NOT NULL,
    condiciones_comerciales VARCHAR(500) NOT NULL,
    dias_credito INTEGER NOT NULL,
    cumplimiento_fiscal_legal VARCHAR(200) NOT NULL,
    fuente_extraccion VARCHAR(50) NOT NULL DEFAULT 'OPENAI_IA',
    -- Datos de Evaluación Técnica completados por Solicitante
    calidad_tecnica INTEGER,
    capacidad_operativa INTEGER,
    experiencia INTEGER,
    garantia VARCHAR(200),
    puntaje_economico DECIMAL(6,2),
    puntaje_tecnico DECIMAL(6,2),
    puntaje_total DECIMAL(6,2),
    seleccionada BOOLEAN NOT NULL DEFAULT FALSE,
    observaciones VARCHAR(500),
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX idx_cot_req ON cotizacion_proveedor (requisicion_id);

CREATE TABLE IF NOT EXISTS bitacora_aprobacion_negocio (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    requisicion_id BIGINT NOT NULL,
    nivel_autorizacion VARCHAR(80) NOT NULL,
    accion VARCHAR(40) NOT NULL,
    usuario_username VARCHAR(120) NOT NULL,
    rol_usuario VARCHAR(80),
    comentario VARCHAR(1000),
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX idx_bit_req ON bitacora_aprobacion_negocio (requisicion_id);

-- Tabla para patrón Transactional Outbox (consistencia eventual hacia ms-workflow)
CREATE TABLE IF NOT EXISTS outbox_events (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    aggregate_type VARCHAR(60) NOT NULL,
    aggregate_id VARCHAR(60) NOT NULL,
    event_type VARCHAR(80) NOT NULL,
    idempotency_key VARCHAR(150) NOT NULL UNIQUE,
    payload_json TEXT NOT NULL,
    status VARCHAR(30) NOT NULL DEFAULT 'PENDING',
    attempts INTEGER NOT NULL DEFAULT 0,
    max_attempts INTEGER NOT NULL DEFAULT 5,
    next_attempt_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    last_error VARCHAR(1000),
    correlation_id VARCHAR(100),
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    processed_at TIMESTAMP NULL
);

CREATE INDEX idx_outbox_status ON outbox_events (status, next_attempt_at);

-- =================================================================================
-- DATOS SEMILLA REALES DE RASSINI (Centros de Costo, Partidas de PPTO y Proveedores)
-- =================================================================================

INSERT INTO cat_centro_costo (clave, nombre, empresa_clave, responsable_username, codigo_qad, activo) VALUES
    ('9079', 'Gcia TI y Telecom', 'MANRASSI', 'marco.lopez', 'CC-9079', TRUE),
    ('9010', 'Gastos Especiales Corporativo', 'MANRASSI', 'salvador.cisneros', 'CC-9010', TRUE),
    ('8045', 'Recursos Humanos y Talento', 'MANRASSI', 'laura.salinas', 'CC-8045', TRUE),
    ('1000', 'Operaciones Planta Frenos', 'RASSINI_FRENOS', 'carlos.mendez', 'CC-1000', TRUE);

INSERT INTO partida_presupuestal (clave_partida, nombre_partida, centro_costo_clave, anio_fiscal, moneda, monto_asignado, monto_comprometido, monto_ejercido, monto_disponible, creada_en_evaluacion, activa) VALUES
    ('PPTO-9079-2026-01', 'Infraestructura SD-WAN y Ciberseguridad TI', '9079', 2026, 'USD', 600000.00, 50000.00, 100000.00, 450000.00, FALSE, TRUE),
    ('PPTO-9079-2026-02', 'Renovación Switches y Licenciamiento Red', '9079', 2026, 'MXN', 350000.00, 20000.00, 50000.00, 280000.00, FALSE, TRUE),
    ('PPTO-9079-2026-03', 'Servicios Cloud y Consultoría (Saldo Bajo)', '9079', 2026, 'USD', 50000.00, 20000.00, 15000.00, 15000.00, FALSE, TRUE),
    ('PPTO-9010-2026-01', 'Proyectos Estratégicos Corporativos', '9010', 2026, 'USD', 1200000.00, 100000.00, 200000.00, 900000.00, FALSE, TRUE),
    ('PPTO-8045-2026-01', 'Plataforma SAP SuccessFactors y Capacitación', '8045', 2026, 'USD', 150000.00, 10000.00, 10000.00, 130000.00, FALSE, TRUE);

INSERT INTO cat_proveedor_potencial (codigo_proveedor, razon_social, rfc, contacto_nombre, email, telefono, categoria, existe_en_graphite, activo) VALUES
    ('MX-SOLCOMP-01', 'Soluciones Computacionales Inc., S.A. de C.V. (Solcomp)', 'SCI980512AB1', 'Karla María Espinoza López', 'karla.espinoza@solcomp.com.mx', '55-1328-1881', 'TI / Telecomunicaciones SD-WAN', TRUE, TRUE),
    ('MX-ECLIPSE-02', 'Eclipse Telecomunicaciones S.A. de C.V.', 'ETE010315XY9', 'Ramon Villagran', 'ramon.villagran@eclipsemex.mx', '55-3685-2090', 'TI / Redes Cisco', TRUE, TRUE),
    ('MX-PHR-03', 'Grupo PHR Soluciones Tecnológicas S.A. de C.V.', 'GPH100820KL4', 'Miguel Cruz', 'mcruz@performancehr.com', '55-4761-6622', 'Consultoría SAP / Capital Humano', TRUE, TRUE),
    ('MX-FORTIA-04', 'Fortia Technology Solutions S.A. de C.V.', 'FTS140211MN8', 'Dirección Comercial', 'contacto@fortia.com.mx', '55-5000-1234', 'Software Empresarial', TRUE, TRUE),
    ('MX-ROUE-05', 'Roue Consultores Ciberseguridad IT-OT S.A. de C.V.', 'RCC180904PQ2', 'Consultoría IT-OT', 'ventas@roue.mx', '55-8000-9876', 'Ciberseguridad Industrial', FALSE, TRUE);
