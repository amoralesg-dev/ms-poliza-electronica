-- =============================================================================
-- V6__cat_empresa_corporativo.sql
-- Catálogo corporativo de empresas (19 empresas únicas desde Empresas.csv)
-- y sus clasificaciones W/D sin duplicar empresas.
-- =============================================================================

CREATE TABLE cat_empresa (
    id                 BIGINT AUTO_INCREMENT PRIMARY KEY,
    clave              VARCHAR(30)  NOT NULL,
    razon_social       VARCHAR(200) NOT NULL,
    rfc                VARCHAR(20)  NULL,
    business_unit_code VARCHAR(20)  NULL,
    activo             BOOLEAN      NOT NULL DEFAULT TRUE,
    created_at         TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at         TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uk_cat_empresa_clave UNIQUE (clave)
);

CREATE TABLE cat_empresa_clasificacion (
    empresa_id    BIGINT     NOT NULL,
    clasificacion VARCHAR(1) NOT NULL,
    PRIMARY KEY (empresa_id, clasificacion),
    CONSTRAINT fk_cat_emp_clasif_empresa
        FOREIGN KEY (empresa_id) REFERENCES cat_empresa(id)
);

-- 19 empresas corporativas únicas verificadas desde Empresas.csv
INSERT INTO cat_empresa (clave, razon_social, rfc, business_unit_code, activo) VALUES
('0257CPCP',   'ADMINISTRACION DE FONDOS ILSA S.C.',             NULL,            NULL, TRUE),
('ADCONSA',    'ADMINISTRACION Y CONTROL SANLUIS, S.A. DE C.V.', 'ACS841019GJ4',  NULL, TRUE),
('ADMARASA',   'ADMINISTRADORA MARASA S.C.',                     'AMA170106D1A',  NULL, TRUE),
('AFILSA C',   'ADMINISTRACION DE FONDOS ILSA, S.C.',            'AFI810828TG5',  NULL, TRUE),
('BYPASA',     'BYPASA, S.A. DE C.V.',                           'BYP860401HH5',  NULL, TRUE),
('CIARASSINI', 'RASSINI S.A.P.I. DE C.V.',                       'GIS1807252Z2',  NULL, TRUE),
('COMPOSITE',  'RASSINI SUSPENSIONES (COMPUESTOS)',              NULL,            NULL, TRUE),
('FRENOS',     'RASSINI FRENOS, S.A. DE C.V.',                   'RFR941004A37',  NULL, TRUE),
('LOMAS',      'ADMINISTRACION Y CONTROL LOMAS, S.A. DE C.V.',   'ACL101013CE5',  NULL, TRUE),
('MANRASSI',   'MANUFACTURAS RASSINI, S.A. DE C.V.',             'MRA861216N90',  NULL, TRUE),
('NHK',        'RASSINI TORSION BARS, S.A. DE C.V.',             NULL,            NULL, TRUE),
('RASSAUTO',   'RASSINI AUTOMOTRIZ S.A. DE C.V.',                'SRA970701HC0',  NULL, TRUE),
('RASSHOLD',   'RASSINI HOLDING, S.A.P.I.',                      NULL,            NULL, TRUE),
('RASSICS',    'RASSINI CHASSIS SYSTEMS',                        NULL,            NULL, TRUE),
('RASSINTE',   'RASSINI INTERNACIONAL',                          'XEXX010101000', NULL, TRUE),
('RASSOC',     'RASSINI OFICINAS CENTRALES',                     'RAS861211T16',  NULL, TRUE),
('SISA',       'R-CO INTER S.A.',                                'SCO020917R34',  NULL, TRUE),
('SRC',        'SANLUIS RASSINI CORPO, S.A.P.I. DE C.V.',        'SRC091222RC0',  NULL, TRUE),
('SUSPENSION', 'RASSINI SUSPENSIONES S.A. DE C.V.',              'RAS861211T16',  NULL, TRUE);

-- Clasificaciones corporativas W / D (23 registros; 4 empresas con doble clasificación)
INSERT INTO cat_empresa_clasificacion (empresa_id, clasificacion)
SELECT id, 'W' FROM cat_empresa WHERE clave IN (
    '0257CPCP', 'ADCONSA', 'ADMARASA', 'AFILSA C', 'BYPASA', 'CIARASSINI',
    'COMPOSITE', 'FRENOS', 'LOMAS', 'MANRASSI', 'RASSAUTO', 'RASSHOLD',
    'RASSINTE', 'RASSOC', 'SISA', 'SRC', 'SUSPENSION'
);

INSERT INTO cat_empresa_clasificacion (empresa_id, clasificacion)
SELECT id, 'D' FROM cat_empresa WHERE clave IN (
    'BYPASA', 'COMPOSITE', 'NHK', 'RASSICS', 'RASSINTE', 'SUSPENSION'
);
