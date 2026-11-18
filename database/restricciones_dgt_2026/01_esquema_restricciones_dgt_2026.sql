-- Creación de la Base de Datos SQLite para Restricciones DGT 2026

PRAGMA foreign_keys = ON;

-- Eliminación de tablas previas si existen
DROP TABLE IF EXISTS restricciones;
DROP TABLE IF EXISTS tipos_restriccion;

-- Tabla de Tipos de Restricción
CREATE TABLE tipos_restriccion (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    codigo VARCHAR(50) UNIQUE NOT NULL,
    descripcion TEXT NOT NULL
);

-- Tabla Principal de Restricciones de Circulación
CREATE TABLE restricciones (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    tipo_id INTEGER NOT NULL,
    carretera VARCHAR(20) NOT NULL,
    pk_inicio REAL,
    poblacion_inicio VARCHAR(100),
    pk_final REAL,
    poblacion_final VARCHAR(100),
    duracion VARCHAR(100),
    sentido VARCHAR(100),
    periodo_o_fecha TEXT,
    observaciones TEXT,
    FOREIGN KEY (tipo_id) REFERENCES tipos_restriccion(id)
);