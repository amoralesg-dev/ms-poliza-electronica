-- =====================================================================================
-- V4__reconciliar_centros_costo_2026.sql
-- Desactiva registros de demostración (1000, 8045) sin eliminación física,
-- y reconcilia 9010 y 9079 con los valores oficiales de CC.xlsx (ejercicio 2026).
-- =====================================================================================

UPDATE cat_centro_costo SET activo = 0 WHERE clave IN ('1000', '8045');

UPDATE cat_centro_costo
SET nombre = 'Gastos Especiales',
    responsable_original = 'JMEDINA',
    nivel = 2,
    vs_ppto = 'no',
    captura_abierta = 'no',
    pe2000 = 'yes',
    mod_presupuestal = 'yes',
    ctrl_ppto = 'yes'
WHERE clave = '9010' AND ejercicio_fiscal = 2026;

UPDATE cat_centro_costo
SET nombre = 'Gcia Corporativa TI',
    responsable_original = 'JAPEREZ',
    nivel = 3,
    vs_ppto = 'no',
    captura_abierta = 'no',
    pe2000 = 'yes',
    mod_presupuestal = 'yes',
    ctrl_ppto = 'yes'
WHERE clave = '9079' AND ejercicio_fiscal = 2026;
