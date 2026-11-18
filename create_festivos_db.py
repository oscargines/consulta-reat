#!/usr/bin/env python3
"""Genera app/src/main/assets/festivos.db con los festivos nacionales de España.

Festivos nacionales = fechas fijas + Viernes Santo (calculado desde la Pascua).
No incluye festivos autonómicos ni locales.
"""

from __future__ import annotations

import sqlite3
from datetime import date, timedelta
from pathlib import Path

ROOT = Path(__file__).resolve().parent
OUTPUT = ROOT / "app" / "src" / "main" / "assets" / "festivos.db"

ANIOS = range(2024, 2028)
VERSION = 1

FIJOS = [
    (1, 1, "Año Nuevo"),
    (1, 6, "Epifanía del Señor"),
    (5, 1, "Fiesta del Trabajo"),
    (8, 15, "Asunción de la Virgen"),
    (10, 12, "Fiesta Nacional de España"),
    (11, 1, "Todos los Santos"),
    (12, 6, "Día de la Constitución"),
    (12, 8, "Inmaculada Concepción"),
    (12, 25, "Navidad"),
]

SCHEMA = """
CREATE TABLE festivo (
    fecha TEXT PRIMARY KEY,
    anio INTEGER NOT NULL,
    nombre TEXT NOT NULL,
    ambito TEXT NOT NULL DEFAULT 'nacional'
);
CREATE INDEX idx_festivo_anio ON festivo(anio);
"""


def pascua(anio: int) -> date:
    """Domingo de Pascua (algoritmo de Meeus/Jones/Butcher, calendario gregoriano)."""
    a = anio % 19
    b, c = divmod(anio, 100)
    d, e = divmod(b, 4)
    f = (b + 8) // 25
    g = (b - f + 1) // 3
    h = (19 * a + b - d - g + 15) % 30
    i, k = divmod(c, 4)
    l = (32 + 2 * e + 2 * i - h - k) % 7
    m = (a + 11 * h + 22 * l) // 451
    mes = (h + l - 7 * m + 114) // 31
    dia = ((h + l - 7 * m + 114) % 31) + 1
    return date(anio, mes, dia)


def festivos_de(anio: int) -> list[tuple[str, int, str]]:
    filas = [(date(anio, mes, dia).isoformat(), anio, nombre) for mes, dia, nombre in FIJOS]
    viernes_santo = pascua(anio) - timedelta(days=2)
    filas.append((viernes_santo.isoformat(), anio, "Viernes Santo"))
    return sorted(filas)


def main() -> None:
    OUTPUT.parent.mkdir(parents=True, exist_ok=True)
    if OUTPUT.exists():
        OUTPUT.unlink()

    con = sqlite3.connect(OUTPUT)
    con.executescript(SCHEMA)
    for anio in ANIOS:
        con.executemany(
            "INSERT INTO festivo (fecha, anio, nombre, ambito) VALUES (?, ?, ?, 'nacional')",
            festivos_de(anio),
        )
    con.execute(f"PRAGMA user_version = {VERSION}")
    con.commit()

    # Validación: 10 festivos por año y las fechas de referencia conocidas.
    for anio in ANIOS:
        total = con.execute("SELECT COUNT(*) FROM festivo WHERE anio = ?", (anio,)).fetchone()[0]
        if total != len(FIJOS) + 1:
            raise SystemExit(f"Festivos inesperados en {anio}: {total}")
    for fecha in ("2026-04-03", "2027-03-26", "2027-01-06"):
        if con.execute("SELECT 1 FROM festivo WHERE fecha = ?", (fecha,)).fetchone() is None:
            raise SystemExit(f"Falta el festivo {fecha}")

    con.execute("VACUUM")
    con.close()
    print(f"Generado {OUTPUT}")


if __name__ == "__main__":
    main()
