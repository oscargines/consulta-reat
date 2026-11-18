#!/usr/bin/env python3
# -*- coding: utf-8 -*-
"""Extract ADR 2025 table 2.2.7.2.2.1 (radionuclides) into SQLite.

The table is on printed pages 238-247 (PDF pages 240-249).  pdfplumber
returns one table per page; element headers are rows with no values and a
"Elemento (numero)" first cell.
"""
from __future__ import annotations

import re
import sqlite3
import unicodedata
from pathlib import Path

import pdfplumber


ROOT = Path(__file__).parent
PDF_PATH = ROOT / "Assets" / "ADR 2025.pdf"
DB_PATH = ROOT / "app" / "src" / "main" / "assets" / "adr_radionucleidos_2025_v2.db"
FIRST_PDF_PAGE = 240
LAST_PDF_PAGE = 249

HEADER_RE = re.compile(r"^(.+?)\s*\((\d+)\)$")
NUM_RE = re.compile(r"^(\d+)\s*[x×]\s*10\s*([+-]?\d+)$", re.IGNORECASE)
NOTE_RE = re.compile(r"\(([a-g])\)", re.IGNORECASE)
VARIANT_RE = re.compile(r"^([A-Za-z]+)\s*-\s*(\d+[a-z]?)\s*(.*)$")
NATURAL_RE = re.compile(r"^([A-Za-z]+)\s*(\(.*\))$")
TRITIUM_RE = re.compile(r"^T\s*\(\s*H\s*-\s*3\s*\)$", re.IGNORECASE)

# The PDF sometimes loses the minus sign in a superscript exponent.  These
# are the only occurrences in table 2.2.7.2.2.1 and are fixed explicitly.
EXPONENT_FIXES = {
    ("Eu-150", "de período largo"): {0: "7×10-1", 1: "7×10-1"},
    ("N-13", ""): {0: "9×10-1", 1: "6×10-1"},
    ("Np-237", ""): {1: "2×10-3"},
    ("Ta-178", "de período largo"): {1: "8×10-1"},
}


def normalize_spaces(value: str) -> str:
    value = value.replace("\n", " ").replace("\u00ad", "")
    value = value.replace("\u2013", "-").replace("\u2014", "-").replace("\u2212", "-")
    return re.sub(r"\s+", " ", value).strip()


def normalize_search(value: str) -> str:
    value = unicodedata.normalize("NFD", value)
    value = "".join(c for c in value if unicodedata.category(c) != "Mn")
    return re.sub(r"\s+", " ", value.lower()).strip()


def parse_number(raw: str | None) -> tuple[float | None, bool]:
    """Return (value, unlimited).  None + False means unparseable."""
    text = normalize_spaces(raw or "")
    text = NOTE_RE.sub("", text).strip()
    if not text:
        return None, False
    if text.lower().startswith("ilimitada"):
        return None, True
    text = text.replace(" ", "")
    match = NUM_RE.match(text)
    if match:
        return float(match.group(1)) * (10 ** int(match.group(2))), False
    # Some values are plain decimal numbers.
    try:
        return float(text.replace(",", ".")), False
    except ValueError:
        return None, False


def prettify_variant(variant: str) -> str:
    """Repair words that the PDF extraction joins together."""
    text = normalize_spaces(variant).strip("() ").strip()
    replacements = (
        (r"deperíodo", "de período"),
        (r"pulmonar(lenta|rápida|media)", r"pulmonar \1"),
        (r"todoslos", "todos los"),
        (r"lostipos", "los tipos"),
        (r"tiposdeabsorción", "tipos de absorción"),
        (r"absorciónpulmonar", "absorción pulmonar"),
        (r"deabsorción", "de absorción"),
        (r"al(\d)", r"al \1"),
        (r"(\d+%)(como)", r"\1 \2"),
    )
    for pattern, replacement in replacements:
        text = re.sub(pattern, replacement, text, flags=re.IGNORECASE)
    text = re.sub(r"[\s,)]+$", "", text)
    return re.sub(r"\s+", " ", text).strip()


def split_identity(first_cell: str) -> tuple[str, str, set[str]]:
    """Return (base_code, variant, notes)."""
    raw = normalize_spaces(first_cell)
    notes = {m.group(1).lower() for m in NOTE_RE.finditer(raw)}

    if TRITIUM_RE.match(raw):
        return "H-3", "T", notes

    # Remove footnote markers before inspecting the name.
    clean = NOTE_RE.sub("", raw)
    clean = normalize_spaces(clean)

    # U 230 / N 13: a space can replace the hyphen in the PDF.
    clean = re.sub(r"^([A-Z][a-z]?)\s+(\d+[a-z]?)\b", r"\1-\2", clean)
    # U(enriquecido...) -> U (enriquecido...)
    clean = re.sub(r"^([A-Z][a-z]?)\(", r"\1 (", clean)

    natural = NATURAL_RE.match(clean)
    if natural:
        return natural.group(1), prettify_variant(natural.group(2).strip("()")), notes

    match = VARIANT_RE.match(clean)
    if match:
        base = f"{match.group(1)}-{match.group(2)}"
        variant = prettify_variant(match.group(3))
        return base, variant, notes

    return clean, "", notes


def display_name(base: str, variant: str) -> str:
    if not variant:
        return base
    if variant == "T":
        return f"{base} (T)"
    return f"{base} ({variant})"


def extract_rows() -> list[dict[str, object]]:
    records: list[dict[str, object]] = []
    seen: set[tuple[str, str]] = set()
    element_name = ""
    element_number = 0
    warnings: list[str] = []

    with pdfplumber.open(PDF_PATH) as pdf:
        for page_number in range(FIRST_PDF_PAGE, LAST_PDF_PAGE + 1):
            page = pdf.pages[page_number - 1]
            for table in page.extract_tables():
                for row in table:
                    if not row or not row[0]:
                        continue
                    first = normalize_spaces(row[0])
                    if first.startswith("Radionucleido") or first == "(TBq)" or first.startswith("Límite"):
                        continue

                    values = row[1:5]
                    if not any(v and normalize_spaces(v) for v in values):
                        header = HEADER_RE.match(first)
                        if header:
                            element_name = normalize_spaces(header.group(1))
                            element_number = int(header.group(2))
                        continue

                    base, variant, notes = split_identity(first)
                    if not element_name:
                        warnings.append(f"Row without element header: {first}")
                        continue

                    key = (base, variant)
                    if key in seen:
                        continue
                    seen.add(key)

                    for value in values[:4]:
                        notes |= {
                            match.group(1).lower()
                            for match in NOTE_RE.finditer(normalize_spaces(value or ""))
                        }

                    fixed = EXPONENT_FIXES.get(key, {})
                    parsed: list[float | None] = []
                    unlimited: list[bool] = []
                    for index, value in enumerate(values[:4]):
                        parsed_value, is_unlimited = parse_number(fixed.get(index, value))
                        parsed.append(parsed_value)
                        unlimited.append(is_unlimited)

                    a1, a2, massic, shipment = parsed
                    if (a1 is None and not unlimited[0]) or (a2 is None and not unlimited[1]) \
                            or massic is None or shipment is None:
                        warnings.append(
                            f"Could not parse values for {display_name(base, variant)}: {values}"
                        )
                        continue

                    shown = display_name(base, variant)
                    records.append({
                        "elemento": element_name,
                        "numero_atomico": element_number,
                        "radionucleido": base,
                        "variante": variant,
                        "nombre_mostrado": shown,
                        "nombre_normalized": normalize_search(shown),
                        "nota_a": int("a" in notes),
                        "nota_b": int("b" in notes),
                        "nota_c": int("c" in notes),
                        "nota_d": int("d" in notes),
                        "nota_e": int("e" in notes),
                        "nota_f": int("f" in notes),
                        "nota_g": int("g" in notes),
                        "a1_tbq": a1,
                        "a2_tbq": a2,
                        "a1_ilimitado": int(unlimited[0]),
                        "a2_ilimitado": int(unlimited[1]),
                        "limite_masico_bq_g": massic,
                        "limite_envio_bq": shipment,
                    })

    if warnings:
        for warning in warnings:
            print("WARNING:", warning)
    return records


def create_database(records: list[dict[str, object]]) -> None:
    DB_PATH.parent.mkdir(parents=True, exist_ok=True)
    if DB_PATH.exists():
        DB_PATH.unlink()

    with sqlite3.connect(DB_PATH) as connection:
        connection.executescript("""
            PRAGMA foreign_keys = ON;
            CREATE TABLE elemento (
                numero_atomico INTEGER PRIMARY KEY,
                nombre TEXT NOT NULL,
                nombre_normalized TEXT NOT NULL
            );
            CREATE TABLE radionucleido (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                numero_atomico INTEGER NOT NULL REFERENCES elemento(numero_atomico),
                radionucleido TEXT NOT NULL,
                variante TEXT NOT NULL DEFAULT '',
                nombre_mostrado TEXT NOT NULL,
                nombre_normalized TEXT NOT NULL,
                nota_a INTEGER NOT NULL DEFAULT 0 CHECK (nota_a IN (0,1)),
                nota_b INTEGER NOT NULL DEFAULT 0 CHECK (nota_b IN (0,1)),
                nota_c INTEGER NOT NULL DEFAULT 0 CHECK (nota_c IN (0,1)),
                nota_d INTEGER NOT NULL DEFAULT 0 CHECK (nota_d IN (0,1)),
                nota_e INTEGER NOT NULL DEFAULT 0 CHECK (nota_e IN (0,1)),
                nota_f INTEGER NOT NULL DEFAULT 0 CHECK (nota_f IN (0,1)),
                nota_g INTEGER NOT NULL DEFAULT 0 CHECK (nota_g IN (0,1)),
                a1_tbq REAL,
                a2_tbq REAL,
                a1_ilimitado INTEGER NOT NULL DEFAULT 0 CHECK (a1_ilimitado IN (0,1)),
                a2_ilimitado INTEGER NOT NULL DEFAULT 0 CHECK (a2_ilimitado IN (0,1)),
                limite_masico_bq_g REAL NOT NULL,
                limite_envio_bq REAL NOT NULL,
                UNIQUE (radionucleido, variante)
            );
            CREATE INDEX idx_radionucleido_elemento ON radionucleido(numero_atomico);
            CREATE INDEX idx_radionucleido_nombre ON radionucleido(nombre_normalized);
        """)

        elements: dict[int, str] = {}
        for record in records:
            elements.setdefault(int(record["numero_atomico"]), str(record["elemento"]))
        connection.executemany(
            "INSERT INTO elemento (numero_atomico, nombre, nombre_normalized) VALUES (?, ?, ?)",
            [
                (number, name, normalize_search(name))
                for number, name in sorted(elements.items())
            ],
        )
        connection.executemany("""
            INSERT INTO radionucleido (
                numero_atomico, radionucleido, variante, nombre_mostrado,
                nombre_normalized, nota_a, nota_b, nota_c, nota_d, nota_e,
                nota_f, nota_g, a1_tbq, a2_tbq, a1_ilimitado, a2_ilimitado,
                limite_masico_bq_g, limite_envio_bq
            ) VALUES (
                :numero_atomico, :radionucleido, :variante, :nombre_mostrado,
                :nombre_normalized, :nota_a, :nota_b, :nota_c, :nota_d, :nota_e,
                :nota_f, :nota_g, :a1_tbq, :a2_tbq, :a1_ilimitado, :a2_ilimitado,
                :limite_masico_bq_g, :limite_envio_bq
            )
        """, records)
        connection.commit()


def main() -> None:
    records = extract_rows()
    if not records:
        raise SystemExit("No radionuclide rows found in ADR 2025")
    create_database(records)
    print(f"Created {DB_PATH} with {len(records)} radionuclide rows.")


if __name__ == "__main__":
    main()
