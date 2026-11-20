-- =====================================================================================
-- V3__cat_centro_costo_oficial_2026.sql
-- Reutiliza cat_centro_costo, conserva columnas del catálogo oficial CC.xlsx,
-- agrega responsable_pe2026_id, asignado_por, fecha_asignacion y tabla de auditoría,
-- y carga los 19 centros de costos oficiales del ejercicio 2026 con responsable_pe2026_id = NULL.
-- =====================================================================================

ALTER TABLE cat_centro_costo ADD COLUMN ejercicio_fiscal INT NOT NULL DEFAULT 2026;
ALTER TABLE cat_centro_costo ADD COLUMN observaciones VARCHAR(255) NULL;
ALTER TABLE cat_centro_costo ADD COLUMN responsable_original VARCHAR(100) NULL;
ALTER TABLE cat_centro_costo ADD COLUMN vs_ppto VARCHAR(10) NULL;
ALTER TABLE cat_centro_costo ADD COLUMN nivel INT NULL;
ALTER TABLE cat_centro_costo ADD COLUMN captura_abierta VARCHAR(10) NULL;
ALTER TABLE cat_centro_costo ADD COLUMN pe2000 VARCHAR(10) NULL;
ALTER TABLE cat_centro_costo ADD COLUMN mod_presupuestal VARCHAR(10) NULL;
ALTER TABLE cat_centro_costo ADD COLUMN ctrl_ppto VARCHAR(10) NULL;
ALTER TABLE cat_centro_costo ADD COLUMN responsable_pe2026_id BIGINT NULL;
ALTER TABLE cat_centro_costo ADD COLUMN asignado_por VARCHAR(100) NULL;
ALTER TABLE cat_centro_costo ADD COLUMN fecha_asignacion TIMESTAMP NULL;

CREATE TABLE IF NOT EXISTS cat_centro_costo_auditoria (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    centro_costo_id BIGINT NOT NULL,
    clave_cc VARCHAR(20) NOT NULL,
    responsable_anterior_id BIGINT NULL,
    responsable_nuevo_id BIGINT NULL,
    asignado_por VARCHAR(100) NOT NULL,
    fecha_asignacion DATETIME NOT NULL,
    CONSTRAINT fk_cc_audit_cc FOREIGN KEY (centro_costo_id) REFERENCES cat_centro_costo(id)
);

INSERT INTO cat_centro_costo (clave, nombre, empresa_clave, responsable_username, activo, ejercicio_fiscal, responsable_original, vs_ppto, nivel, captura_abierta, pe2000, mod_presupuestal, ctrl_ppto, responsable_pe2026_id, asignado_por, fecha_asignacion)
SELECT v.clave, v.nombre, 'CORP', 'SIN_ASIGNAR', 1, 2026, v.responsable_original, 'no', v.nivel, 'no', 'yes', 'yes', 'yes', NULL, NULL, NULL
FROM (
    SELECT '9000' AS clave, 'Presidente Ejecutivo del Consejo de Administración' AS nombre, 'SCISNEROS' AS responsable_original, 1 AS nivel UNION ALL
    SELECT '9001', 'Contraloría Presidencia', 'SCISNEROS', 2 UNION ALL
    SELECT '9004', 'Seguridad', 'SCISNEROS', 2 UNION ALL
    SELECT '9005', 'Holding', 'JMEDINA', 3 UNION ALL
    SELECT '9010', 'Gastos Especiales', 'JMEDINA', 2 UNION ALL
    SELECT '9020', 'Dirección de Recursos Humanos', 'MPEREZ', 3 UNION ALL
    SELECT '9022', 'Direccion de RH', 'EGUILLEN', 2 UNION ALL
    SELECT '9025', 'Administracion de la Oficina', 'MGUTIERREZ', 4 UNION ALL
    SELECT '9052', 'Contraloria General', 'JMEDINA', 4 UNION ALL
    SELECT '9056', 'Gerencia FP & TI', 'LEDIAZ', 4 UNION ALL
    SELECT '9058', 'Gerencia de Tesorería', 'LEDIAZ', 5 UNION ALL
    SELECT '9060', 'Dirección de Finanzas', 'JSANCHEZ', 3 UNION ALL
    SELECT '9062', 'Gerencia de Planeación Financiera', 'CREDONDO', 5 UNION ALL
    SELECT '9063', 'Gerencia Fiscal', 'JMAGALLA', 4 UNION ALL
    SELECT '9070', 'Dirección Jurídica', 'JPROSAS', 3 UNION ALL
    SELECT '9074', 'Gerencia de Auditoria y Proyectos Especiales', 'VMSILVA', 3 UNION ALL
    SELECT '9077', 'Dir. Gral. Rassini Norteamérica', 'SSOSA', 2 UNION ALL
    SELECT '9078', 'Gcia. de Planeación Estr. y Proyectos Especiales', 'MPEREZ', 3 UNION ALL
    SELECT '9079', 'Gcia Corporativa TI', 'JAPEREZ', 3
) v
WHERE NOT EXISTS (SELECT 1 FROM cat_centro_costo c WHERE c.clave = v.clave);
