#!/usr/bin/env python3
"""Genera app/src/main/assets/restricciones_circulacion.db desde los SQL DGT 2026."""

from __future__ import annotations

import json
import sqlite3
import unicodedata
from datetime import datetime, timezone
from pathlib import Path

ROOT = Path(__file__).resolve().parent
SQL_DIR = ROOT / "database" / "restricciones_dgt_2026"
OUTPUT = ROOT / "app" / "src" / "main" / "assets" / "restricciones_circulacion.db"
PROVINCIAS_JSON = ROOT / "app" / "src" / "main" / "assets" / "provincias_centroides.json"

SCRIPTS = [
    "01_esquema_restricciones_dgt_2026.sql",
    "02_tipos_restriccion.sql",
    "03_anexo_i_eventos.sql",
    "04_anexo_ii_mercancias_parte_1.sql",
    "05_anexo_ii_mercancias_parte_2.sql",
    "06_anexo_v_adr_autorizacion_circulacion.sql",
    "07_anexos_vi_vii_viii_obras_siniestralidad_concentracion.sql",
]

EXPECTED_TIPOS = 9
EXPECTED_RESTRICCIONES = 447

TIPO_MAP = {
    "ANEXO_I_EVENTOS": ("OTRO", "Eventos y pruebas deportivas"),
    "ANEXO_II_MERCANCIAS": ("ACCESO", "Vehículos > 7.500 kg"),
    "ANEXO_V_ADR_COMUN": ("ACCESO", "Mercancías peligrosas ADR"),
    "ANEXO_V_AUTORIZACION": ("ACCESO", "Autorización complementaria"),
    "ANEXO_V_ADELANTAMIENTO": ("OTRO", "Prohibición de adelantamiento"),
    "ANEXO_V_CARRIL_CONTRARIO": ("OTRO", "Carril reversible"),
    "ANEXO_VI_OBRAS": ("OBRA", "Suspensión de obras"),
    "ANEXO_VII_SINIESTRALIDAD": ("ACCESO", "Elevada siniestralidad"),
    "ANEXO_VIII_CONCENTRACION": ("ACCESO", "Concentración de vehículos"),
}

VEHICULOS_MAP = {
    "ANEXO_II_MERCANCIAS": [("CAMION", 7500.0, None)],
    "ANEXO_V_ADR_COMUN": [("MERCANCIAS", None, 1)],
    "ANEXO_V_AUTORIZACION": [("CAMION", None, None)],
    "ANEXO_VII_SINIESTRALIDAD": [("CAMION", None, None)],
}

ADR_SUBTIPO = "Mercancías peligrosas ADR"
FIN_DIA = "23:59:59"
CLM_MURCIA = [
    "Albacete",
    "Ciudad Real",
    "Cuenca",
    "Guadalajara",
    "Murcia",
    "Toledo",
]

# Reglas explícitas de los 16 registros ADR (subtipo "Mercancías peligrosas ADR").
# provincias None = ámbito nacional. Solo las reglas con "modal" True disparan la alerta.
ADR_REGLAS = {
    "dgt2026:339": {"tipo_dia": "DOMINGO_O_FESTIVO", "hora_inicio": "08:00", "hora_fin": FIN_DIA},
    "dgt2026:340": {"tipo_dia": "VISPERA_FESTIVO", "hora_inicio": "16:00", "hora_fin": FIN_DIA},
    "dgt2026:341": {"tipo_dia": "TODOS", "fechas": ["2026-04-05"], "hora_inicio": "08:00", "hora_fin": FIN_DIA},
    "dgt2026:342": {
        "tipo_dia": "TODOS", "provincias": CLM_MURCIA, "fechas": ["2026-04-06"],
        "hora_inicio": "08:00", "hora_fin": FIN_DIA, "provincia": "Varias provincias",
    },
    "dgt2026:343": {"tipo_dia": "TODOS", "fechas": ["2026-08-01"], "hora_inicio": "08:00", "hora_fin": "15:00"},
    "dgt2026:344": {"tipo_dia": "LABORABLE", "provincias": ["Madrid"], "hora_inicio": "07:00", "hora_fin": "10:00"},
    "dgt2026:345": {"tipo_dia": "LABORABLE", "provincias": ["Madrid"], "hora_inicio": "18:00", "hora_fin": "21:00"},
    "dgt2026:346": {"tipo_dia": "LABORABLE", "provincias": ["Madrid"], "hora_inicio": "07:00", "hora_fin": "10:00"},
    "dgt2026:347": {"tipo_dia": "LABORABLE", "provincias": ["Madrid"], "hora_inicio": "18:00", "hora_fin": "21:00"},
    "dgt2026:348": {"tipo_dia": "LABORABLE", "provincias": ["Madrid"], "hora_inicio": "07:00", "hora_fin": "10:00",
                    "provincia": "Madrid"},
    "dgt2026:349": {"tipo_dia": "LABORABLE", "provincias": ["Madrid"], "hora_inicio": "18:00", "hora_fin": "21:00",
                    "provincia": "Madrid"},
    "dgt2026:350": {"tipo_dia": "TODOS", "provincias": ["Madrid"], "hora_inicio": "06:00", "hora_fin": "23:00"},
    "dgt2026:351": {
        "tipo_dia": "TODOS", "provincias": ["Soria"],
        "fechas": ["2026-05-30", "2026-06-06", "2026-06-25"],
        "hora_inicio": "08:00", "hora_fin": "23:00",
    },
    # Horario según Res. 2/9/2010: no verificable, se muestra en lista pero no dispara modal.
    "dgt2026:352": {"tipo_dia": "TODOS", "provincias": ["Huesca"], "modal": False},
    "dgt2026:353": {
        "tipo_dia": "SABADO", "provincias": ["Sevilla", "Huelva"], "meses": [11, 12],
        "hora_inicio": "11:00", "hora_fin": "22:00", "provincia": "Varias provincias",
    },
    "dgt2026:354": {"tipo_dia": "TODOS", "provincias": ["Cádiz"], "hora_inicio": "00:00", "hora_fin": FIN_DIA,
                    "provincia": "Cádiz"},
}

REGIONES = {
    "andalucia",
    "aragon",
    "asturias",
    "cantabria",
    "castilla-la mancha",
    "castilla la mancha",
    "castilla y leon",
    "cataluna",
    "comunidad valenciana",
    "c. valenciana",
    "extremadura",
    "galicia",
    "illes balears",
    "islas baleares",
    "la rioja",
    "madrid",
    "murcia",
    "navarra",
    "pais vasco",
}

APP_SCHEMA = """
CREATE TABLE restriccion (
    id TEXT PRIMARY KEY,
    tipo TEXT NOT NULL,
    subtipo TEXT,
    descripcion TEXT,
    provincia TEXT,
    municipio TEXT,
    carretera TEXT,
    sentido TEXT,
    km_inicio REAL,
    km_fin REAL,
    lat_inicio REAL,
    lon_inicio REAL,
    lat_fin REAL,
    lon_fin REAL,
    radio_metros REAL,
    poligono TEXT,
    acceso_ciudad TEXT,
    fecha_inicio TEXT,
    fecha_fin TEXT,
    dias_semana TEXT,
    hora_inicio TEXT,
    hora_fin TEXT,
    etiquetas_permitidas TEXT,
    etiquetas_prohibidas TEXT,
    evaluacion_automatica INTEGER NOT NULL DEFAULT 0,
    condiciones_texto TEXT,
    estado TEXT,
    actualizado_en TEXT,
    url_fuente TEXT,
    provincias TEXT,
    fechas TEXT,
    meses TEXT,
    tipo_dia TEXT,
    alerta_adr INTEGER NOT NULL DEFAULT 0
);

CREATE TABLE restriccion_vehiculo (
    restriccion_id TEXT NOT NULL,
    tipo_vehiculo TEXT,
    peso_max_kg REAL,
    longitud_max_m REAL,
    anchura_max_m REAL,
    altura_max_m REAL,
    mercancias_peligrosas INTEGER,
    etiqueta_ambiental TEXT,
    permitido INTEGER NOT NULL DEFAULT 0,
    FOREIGN KEY (restriccion_id) REFERENCES restriccion(id) ON DELETE CASCADE
);

CREATE INDEX idx_restriccion_provincia ON restriccion(provincia);
CREATE INDEX idx_restriccion_tipo ON restriccion(tipo);
CREATE INDEX idx_restriccion_vehiculo_id ON restriccion_vehiculo(restriccion_id);
"""


def normalizar(texto: str | None) -> str:
    base = unicodedata.normalize("NFD", (texto or "").lower())
    return "".join(c for c in base if unicodedata.category(c) != "Mn").strip()


def cargar_provincias() -> list[str]:
    datos = json.loads(PROVINCIAS_JSON.read_text(encoding="utf-8"))
    return [item["nombre"] for item in datos["provincias"]]


def inferir_provincia(poblacion_inicio: str | None, poblacion_final: str | None) -> str | None:
    texto = normalizar(" ".join(filter(None, [poblacion_inicio, poblacion_final])))
    if not texto:
        return None
    if "ambito nacional" in texto:
        return "Ámbito nacional"
    if "castilla-la mancha" in texto and "murcia" in texto:
        return "Varias provincias"
    if "castilla la mancha" in texto and "murcia" in texto:
        return "Varias provincias"

    provincias = cargar_provincias()
    encontradas = {
        provincia
        for provincia in provincias
        if normalizar(provincia) in texto
    }
    if len(encontradas) == 1:
        return encontradas.pop()
    if len(encontradas) > 1:
        return "Varias provincias"
    if any(region in texto for region in REGIONES):
        return "Varias provincias"
    return None


def municipio_de(
    poblacion_inicio: str | None,
    poblacion_final: str | None,
    provincia: str | None,
) -> str | None:
    if provincia in {"Ámbito nacional", "Varias provincias"}:
        return None
    for valor in (poblacion_inicio, poblacion_final):
        limpio = (valor or "").strip()
        if not limpio:
            continue
        normalizado = normalizar(limpio)
        if "ambito nacional" in normalizado or normalizado == "todas":
            continue
        return limpio
    return None


def condiciones_de(fila: sqlite3.Row) -> str:
    partes = [
        f"Periodo: {fila['periodo_o_fecha']}",
        f"Duración: {fila['duracion']}",
    ]
    if fila["poblacion_final"]:
        partes.append(f"Fin: {fila['poblacion_final']}")
    if fila["observaciones"]:
        partes.append(f"Observaciones: {fila['observaciones']}")
    return " | ".join(partes)


def crear_tablas_app(con: sqlite3.Connection) -> None:
    con.executescript(
        """
        DROP TABLE IF EXISTS restriccion_vehiculo;
        DROP TABLE IF EXISTS restriccion;
        """
    )
    con.executescript(APP_SCHEMA)


def cargar_restricciones(con: sqlite3.Connection) -> int:
    actualizado = datetime.now(timezone.utc).isoformat(timespec="seconds").replace("+00:00", "Z")
    filas = con.execute(
        """
        SELECT
            r.id,
            r.carretera,
            r.pk_inicio,
            r.pk_final,
            r.poblacion_inicio,
            r.poblacion_final,
            r.duracion,
            r.sentido,
            r.periodo_o_fecha,
            r.observaciones,
            t.codigo,
            t.descripcion AS tipo_descripcion
        FROM restricciones r
        JOIN tipos_restriccion t ON t.id = r.tipo_id
        ORDER BY r.id
        """
    ).fetchall()

    restricciones = []
    vehiculos = []
    for fila in filas:
        codigo = fila["codigo"]
        tipo, subtipo = TIPO_MAP.get(codigo, ("OTRO", codigo))
        restriccion_id = f"dgt2026:{fila['id']}"
        regla = ADR_REGLAS.get(restriccion_id) if subtipo == ADR_SUBTIPO else None
        provincia = inferir_provincia(fila["poblacion_inicio"], fila["poblacion_final"])
        if regla is not None and "provincia" in regla:
            provincia = regla["provincia"]
        municipio = municipio_de(fila["poblacion_inicio"], fila["poblacion_final"], provincia)
        regla = regla or {}
        restricciones.append(
            {
                "id": restriccion_id,
                "tipo": tipo,
                "subtipo": subtipo,
                "descripcion": fila["tipo_descripcion"],
                "provincia": provincia,
                "municipio": municipio,
                "carretera": fila["carretera"],
                "sentido": fila["sentido"],
                "km_inicio": fila["pk_inicio"],
                "km_fin": fila["pk_final"],
                "condiciones_texto": condiciones_de(fila),
                "estado": "DGT 2026",
                "actualizado_en": actualizado,
                "provincias": json.dumps(regla["provincias"], ensure_ascii=False)
                if regla.get("provincias") else None,
                "fechas": ",".join(regla["fechas"]) if regla.get("fechas") else None,
                "meses": ",".join(str(m) for m in regla["meses"]) if regla.get("meses") else None,
                "tipo_dia": regla.get("tipo_dia"),
                "hora_inicio": regla.get("hora_inicio"),
                "hora_fin": regla.get("hora_fin"),
                "alerta_adr": 1 if regla.get("modal", True) and regla else 0,
            }
        )
        for tipo_vehiculo, peso, peligrosas in VEHICULOS_MAP.get(codigo, []):
            vehiculos.append((restriccion_id, tipo_vehiculo, peso, peligrosas))

    columnas = [
        "id", "tipo", "subtipo", "descripcion", "provincia", "municipio", "carretera", "sentido",
        "km_inicio", "km_fin", "condiciones_texto", "estado", "actualizado_en",
        "provincias", "fechas", "meses", "tipo_dia", "hora_inicio", "hora_fin", "alerta_adr",
    ]
    con.executemany(
        f"INSERT INTO restriccion ({', '.join(columnas)}) "
        f"VALUES ({', '.join('?' for _ in columnas)})",
        [tuple(fila[c] for c in columnas) for fila in restricciones],
    )

    con.executemany(
        """
        INSERT INTO restriccion_vehiculo (
            restriccion_id, tipo_vehiculo, peso_max_kg, mercancias_peligrosas, permitido
        ) VALUES (?, ?, ?, ?, 0)
        """,
        vehiculos,
    )
    return len(restricciones)


def validar(con: sqlite3.Connection, total_app: int) -> None:
    comprobaciones = {
        "tipos_restriccion": con.execute("SELECT COUNT(*) FROM tipos_restriccion").fetchone()[0],
        "restricciones": con.execute("SELECT COUNT(*) FROM restricciones").fetchone()[0],
        "restriccion_app": total_app,
        "vehiculos_app": con.execute("SELECT COUNT(*) FROM restriccion_vehiculo").fetchone()[0],
        "evaluacion_automatica": con.execute(
            "SELECT COUNT(*) FROM restriccion WHERE evaluacion_automatica != 0"
        ).fetchone()[0],
    }
    if comprobaciones["tipos_restriccion"] != EXPECTED_TIPOS:
        raise SystemExit(f"Tipos inesperados: {comprobaciones['tipos_restriccion']}")
    if comprobaciones["restricciones"] != EXPECTED_RESTRICCIONES:
        raise SystemExit(f"Restricciones inesperadas: {comprobaciones['restricciones']}")
    if comprobaciones["restriccion_app"] != EXPECTED_RESTRICCIONES:
        raise SystemExit(f"Filas app inesperadas: {comprobaciones['restriccion_app']}")
    if comprobaciones["evaluacion_automatica"] != 0:
        raise SystemExit("Hay restricciones con evaluación automática activa")
    adr_total = con.execute(
        "SELECT COUNT(*) FROM restriccion WHERE subtipo = ?", (ADR_SUBTIPO,)
    ).fetchone()[0]
    adr_sin_regla = con.execute(
        "SELECT COUNT(*) FROM restriccion WHERE subtipo = ? AND tipo_dia IS NULL", (ADR_SUBTIPO,)
    ).fetchone()[0]
    if adr_total != len(ADR_REGLAS) or adr_sin_regla:
        raise SystemExit(f"Reglas ADR incompletas: {adr_total} registros, {adr_sin_regla} sin regla")
    if con.execute("PRAGMA foreign_key_check").fetchall():
        raise SystemExit("Errores de claves foráneas")
    print("Validación:", comprobaciones)


def main() -> None:
    OUTPUT.parent.mkdir(parents=True, exist_ok=True)
    if OUTPUT.exists():
        OUTPUT.unlink()

    con = sqlite3.connect(OUTPUT)
    con.row_factory = sqlite3.Row
    con.execute("PRAGMA foreign_keys = ON")
    for nombre in SCRIPTS:
        archivo = SQL_DIR / nombre
        if not archivo.exists():
            raise SystemExit(f"Falta el script {archivo}")
        con.executescript(archivo.read_text(encoding="utf-8-sig"))

    crear_tablas_app(con)
    total_app = cargar_restricciones(con)
    con.execute("PRAGMA user_version = 2")
    con.commit()
    validar(con, total_app)
    con.execute("ANALYZE")
    con.execute("VACUUM")
    con.close()
    print(f"Generado {OUTPUT}")


if __name__ == "__main__":
    main()
