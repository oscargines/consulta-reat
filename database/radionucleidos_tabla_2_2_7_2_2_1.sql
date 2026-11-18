-- Tabla 2.2.7.2.2.1: Valores básicos para radionucleidos individuales
-- (Ac-225 ... Cs-132, según las dos páginas proporcionadas)
--
-- Notas de la tabla:
--   nota_a = 1 -> el radionucleido lleva "(a)" (los valores de A1/A2 incluyen la
--                 contribución de descendientes de periodo corto; ver texto del ADR).
--   nota_b = 1 -> los límites de actividad másica y por envío llevan "(b)"
--                 (radionucleido padre y descendientes en equilibrio secular; ver texto del ADR).
-- Valores en TBq (A1, A2), Bq/g (limite_masico_bq_g) y Bq (limite_envio_bq).
-- "Ilimitada" se guarda como NULL con el flag a1_ilimitado / a2_ilimitado = 1.

PRAGMA foreign_keys = ON;

DROP TABLE IF EXISTS radionucleido;
DROP TABLE IF EXISTS elemento;

CREATE TABLE elemento (
    numero_atomico INTEGER PRIMARY KEY,
    nombre         TEXT NOT NULL
);

CREATE TABLE radionucleido (
    id                  INTEGER PRIMARY KEY AUTOINCREMENT,
    numero_atomico      INTEGER NOT NULL REFERENCES elemento(numero_atomico),
    radionucleido       TEXT NOT NULL UNIQUE,      -- p. ej. 'Ac-225', 'Ag-108m'
    nota_a              INTEGER NOT NULL DEFAULT 0 CHECK (nota_a IN (0,1)),
    nota_b              INTEGER NOT NULL DEFAULT 0 CHECK (nota_b IN (0,1)),
    a1_tbq              REAL,                      -- NULL si es ilimitada
    a2_tbq              REAL,                      -- NULL si es ilimitada
    a1_ilimitado        INTEGER NOT NULL DEFAULT 0 CHECK (a1_ilimitado IN (0,1)),
    a2_ilimitado        INTEGER NOT NULL DEFAULT 0 CHECK (a2_ilimitado IN (0,1)),
    limite_masico_bq_g  REAL NOT NULL,             -- materias exentas
    limite_envio_bq     REAL NOT NULL              -- envío exento
);

CREATE INDEX idx_radionucleido_elemento ON radionucleido(numero_atomico);

BEGIN TRANSACTION;

INSERT INTO elemento (numero_atomico, nombre) VALUES
    (89, 'Actinio'),
    (47, 'Plata'),
    (13, 'Aluminio'),
    (95, 'Americio'),
    (18, 'Argón'),
    (33, 'Arsénico'),
    (85, 'Astato'),
    (79, 'Oro'),
    (56, 'Bario'),
    (4,  'Berilio'),
    (83, 'Bismuto'),
    (97, 'Berkelio'),
    (35, 'Bromo'),
    (6,  'Carbono'),
    (20, 'Calcio'),
    (48, 'Cadmio'),
    (58, 'Cerio'),
    (98, 'Californio'),
    (17, 'Cloro'),
    (96, 'Curio'),
    (27, 'Cobalto'),
    (24, 'Cromo'),
    (55, 'Cesio');

INSERT INTO radionucleido
    (numero_atomico, radionucleido, nota_a, nota_b, a1_tbq, a2_tbq, a1_ilimitado, a2_ilimitado, limite_masico_bq_g, limite_envio_bq)
VALUES
    -- Actinio (89)
    (89, 'Ac-225',   1, 0, 8e-1, 6e-3, 0, 0, 1e1,  1e4),
    (89, 'Ac-227',   1, 0, 9e-1, 9e-5, 0, 0, 1e-1, 1e3),
    (89, 'Ac-228',   0, 0, 6e-1, 5e-1, 0, 0, 1e1,  1e6),
    -- Plata (47)
    (47, 'Ag-105',   0, 0, 2e0,  2e0,  0, 0, 1e2,  1e6),
    (47, 'Ag-108m',  1, 1, 7e-1, 7e-1, 0, 0, 1e1,  1e6),
    (47, 'Ag-110m',  1, 0, 4e-1, 4e-1, 0, 0, 1e1,  1e6),
    (47, 'Ag-111',   0, 0, 2e0,  6e-1, 0, 0, 1e3,  1e6),
    -- Aluminio (13)
    (13, 'Al-26',    0, 0, 1e-1, 1e-1, 0, 0, 1e1,  1e5),
    -- Americio (95)
    (95, 'Am-241',   0, 0, 1e1,  1e-3, 0, 0, 1e0,  1e4),
    (95, 'Am-242m',  1, 1, 1e1,  1e-3, 0, 0, 1e0,  1e4),
    (95, 'Am-243',   1, 1, 5e0,  1e-3, 0, 0, 1e0,  1e3),
    -- Argón (18)
    (18, 'Ar-37',    0, 0, 4e1,  4e1,  0, 0, 1e6,  1e8),
    (18, 'Ar-39',    0, 0, 4e1,  2e1,  0, 0, 1e7,  1e4),
    (18, 'Ar-41',    0, 0, 3e-1, 3e-1, 0, 0, 1e2,  1e9),
    -- Arsénico (33)
    (33, 'As-72',    0, 0, 3e-1, 3e-1, 0, 0, 1e1,  1e5),
    (33, 'As-73',    0, 0, 4e1,  4e1,  0, 0, 1e3,  1e7),
    (33, 'As-74',    0, 0, 1e0,  9e-1, 0, 0, 1e1,  1e6),
    (33, 'As-76',    0, 0, 3e-1, 3e-1, 0, 0, 1e2,  1e5),
    (33, 'As-77',    0, 0, 2e1,  7e-1, 0, 0, 1e3,  1e6),
    -- Astato (85)
    (85, 'At-211',   1, 0, 2e1,  5e-1, 0, 0, 1e3,  1e7),
    -- Oro (79)
    (79, 'Au-193',   0, 0, 7e0,  2e0,  0, 0, 1e2,  1e7),
    (79, 'Au-194',   0, 0, 1e0,  1e0,  0, 0, 1e1,  1e6),
    (79, 'Au-195',   0, 0, 1e1,  6e0,  0, 0, 1e2,  1e7),
    (79, 'Au-198',   0, 0, 1e0,  6e-1, 0, 0, 1e2,  1e6),
    (79, 'Au-199',   0, 0, 1e1,  6e-1, 0, 0, 1e2,  1e6),
    -- Bario (56)
    (56, 'Ba-131',   1, 0, 2e0,  2e0,  0, 0, 1e2,  1e6),
    (56, 'Ba-133',   0, 0, 3e0,  3e0,  0, 0, 1e2,  1e6),
    (56, 'Ba-133m',  0, 0, 2e1,  6e-1, 0, 0, 1e2,  1e6),
    (56, 'Ba-135m',  0, 0, 2e1,  6e-1, 0, 0, 1e2,  1e6),
    (56, 'Ba-140',   1, 1, 5e-1, 3e-1, 0, 0, 1e1,  1e5),
    -- Berilio (4)
    (4,  'Be-7',     0, 0, 2e1,  2e1,  0, 0, 1e3,  1e7),
    (4,  'Be-10',    0, 0, 4e1,  6e-1, 0, 0, 1e4,  1e6),
    -- Bismuto (83)
    (83, 'Bi-205',   0, 0, 7e-1, 7e-1, 0, 0, 1e1,  1e6),
    (83, 'Bi-206',   0, 0, 3e-1, 3e-1, 0, 0, 1e1,  1e5),
    (83, 'Bi-207',   0, 0, 7e-1, 7e-1, 0, 0, 1e1,  1e6),
    (83, 'Bi-210',   0, 0, 1e0,  6e-1, 0, 0, 1e3,  1e6),
    (83, 'Bi-210m',  1, 0, 6e-1, 2e-2, 0, 0, 1e1,  1e5),
    (83, 'Bi-212',   1, 1, 7e-1, 6e-1, 0, 0, 1e1,  1e5),
    -- Berkelio (97)
    (97, 'Bk-247',   0, 0, 8e0,  8e-4, 0, 0, 1e0,  1e4),
    (97, 'Bk-249',   1, 0, 4e1,  3e-1, 0, 0, 1e3,  1e6),
    -- Bromo (35)
    (35, 'Br-76',    0, 0, 4e-1, 4e-1, 0, 0, 1e1,  1e5),
    (35, 'Br-77',    0, 0, 3e0,  3e0,  0, 0, 1e2,  1e6),
    (35, 'Br-82',    0, 0, 4e-1, 4e-1, 0, 0, 1e1,  1e6),
    -- Carbono (6)
    (6,  'C-11',     0, 0, 1e0,  6e-1, 0, 0, 1e1,  1e6),
    (6,  'C-14',     0, 0, 4e1,  3e0,  0, 0, 1e4,  1e7),
    -- Calcio (20)
    (20, 'Ca-41',    0, 0, NULL, NULL, 1, 1, 1e5,  1e7),
    (20, 'Ca-45',    0, 0, 4e1,  1e0,  0, 0, 1e4,  1e7),
    (20, 'Ca-47',    1, 0, 3e0,  3e-1, 0, 0, 1e1,  1e6),
    -- Cadmio (48)
    (48, 'Cd-109',   0, 0, 3e1,  2e0,  0, 0, 1e4,  1e6),
    (48, 'Cd-113m',  0, 0, 4e1,  5e-1, 0, 0, 1e3,  1e6),
    (48, 'Cd-115',   1, 0, 3e0,  4e-1, 0, 0, 1e2,  1e6),
    (48, 'Cd-115m',  0, 0, 5e-1, 5e-1, 0, 0, 1e3,  1e6),
    -- Cerio (58)
    (58, 'Ce-139',   0, 0, 7e0,  2e0,  0, 0, 1e2,  1e6),
    (58, 'Ce-141',   0, 0, 2e1,  6e-1, 0, 0, 1e2,  1e7),
    (58, 'Ce-143',   0, 0, 9e-1, 6e-1, 0, 0, 1e2,  1e6),
    (58, 'Ce-144',   1, 1, 2e-1, 2e-1, 0, 0, 1e2,  1e5),
    -- Californio (98)
    (98, 'Cf-248',   0, 0, 4e1,  6e-3, 0, 0, 1e1,  1e4),
    (98, 'Cf-249',   0, 0, 3e0,  8e-4, 0, 0, 1e0,  1e3),
    (98, 'Cf-250',   0, 0, 2e1,  2e-3, 0, 0, 1e1,  1e4),
    (98, 'Cf-251',   0, 0, 7e0,  7e-4, 0, 0, 1e0,  1e3),
    (98, 'Cf-252',   0, 0, 1e-1, 3e-3, 0, 0, 1e1,  1e4),
    (98, 'Cf-253',   1, 0, 4e1,  4e-2, 0, 0, 1e2,  1e5),
    (98, 'Cf-254',   0, 0, 1e-3, 1e-3, 0, 0, 1e0,  1e3),
    -- Cloro (17)
    (17, 'Cl-36',    0, 0, 1e1,  6e-1, 0, 0, 1e4,  1e6),
    (17, 'Cl-38',    0, 0, 2e-1, 2e-1, 0, 0, 1e1,  1e5),
    -- Curio (96)
    (96, 'Cm-240',   0, 0, 4e1,  2e-2, 0, 0, 1e2,  1e5),
    (96, 'Cm-241',   0, 0, 2e0,  1e0,  0, 0, 1e2,  1e6),
    (96, 'Cm-242',   0, 0, 4e1,  1e-2, 0, 0, 1e2,  1e5),
    (96, 'Cm-243',   0, 0, 9e0,  1e-3, 0, 0, 1e0,  1e4),
    (96, 'Cm-244',   0, 0, 2e1,  2e-3, 0, 0, 1e1,  1e4),
    (96, 'Cm-245',   0, 0, 9e0,  9e-4, 0, 0, 1e0,  1e3),
    (96, 'Cm-246',   0, 0, 9e0,  9e-4, 0, 0, 1e0,  1e3),
    (96, 'Cm-247',   1, 0, 3e0,  1e-3, 0, 0, 1e0,  1e4),
    (96, 'Cm-248',   0, 0, 2e-2, 3e-4, 0, 0, 1e0,  1e3),
    -- Cobalto (27)
    (27, 'Co-55',    0, 0, 5e-1, 5e-1, 0, 0, 1e1,  1e6),
    (27, 'Co-56',    0, 0, 3e-1, 3e-1, 0, 0, 1e1,  1e5),
    (27, 'Co-57',    0, 0, 1e1,  1e1,  0, 0, 1e2,  1e6),
    (27, 'Co-58',    0, 0, 1e0,  1e0,  0, 0, 1e1,  1e6),
    (27, 'Co-58m',   0, 0, 4e1,  4e1,  0, 0, 1e4,  1e7),
    (27, 'Co-60',    0, 0, 4e-1, 4e-1, 0, 0, 1e1,  1e5),
    -- Cromo (24)
    (24, 'Cr-51',    0, 0, 3e1,  3e1,  0, 0, 1e3,  1e7),
    -- Cesio (55)
    (55, 'Cs-129',   0, 0, 4e0,  4e0,  0, 0, 1e2,  1e5),
    (55, 'Cs-131',   0, 0, 3e1,  3e1,  0, 0, 1e3,  1e6),
    (55, 'Cs-132',   0, 0, 1e0,  1e0,  0, 0, 1e1,  1e5);

COMMIT;

-- Vista cómoda con el nombre del elemento
DROP VIEW IF EXISTS v_radionucleidos;
CREATE VIEW v_radionucleidos AS
SELECT e.nombre AS elemento,
       e.numero_atomico,
       r.radionucleido,
       r.nota_a,
       r.nota_b,
       CASE WHEN r.a1_ilimitado = 1 THEN 'Ilimitada' ELSE r.a1_tbq END AS a1_tbq,
       CASE WHEN r.a2_ilimitado = 1 THEN 'Ilimitada' ELSE r.a2_tbq END AS a2_tbq,
       r.limite_masico_bq_g,
       r.limite_envio_bq
FROM radionucleido r
JOIN elemento e USING (numero_atomico);

-- Comprobaciones rápidas (deberían dar 23 elementos y 84 radionucleidos)
-- SELECT COUNT(*) FROM elemento;
-- SELECT COUNT(*) FROM radionucleido;
-- SELECT * FROM v_radionucleidos WHERE radionucleido = 'Co-60';
