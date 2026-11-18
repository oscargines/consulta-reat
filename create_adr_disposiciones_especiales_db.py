#!/usr/bin/env python3
# -*- coding: utf-8 -*-
"""Extract the ADR 2025 chapter 3.3 special provisions into SQLite.

Source: Assets/disposiciones especiales/disposiciones_espaciales.md (pandoc
markdown export of BOE-A-2024-21947). The markdown needs several repairs:

* pandoc grid tables whose first column holds one digit per physical row
  (provisions 599-632) are flattened into individual provisions;
* content tables (581, 582 and the two tables of provision 674) are replaced
  by curated plain-text tables transcribed from the official PDF;
* formulas exported as inline images (image1..image21.png) are replaced by
  their Unicode text;
* provisions 310, 403, 406 and 408 lost their opening sentence in the
  markdown export and are patched from Assets/ADR 2025.pdf;
* provision 674 letters a./b. (pandoc renumbering) are restored to e)/f).

The result is cross-checked against every special provision code referenced
in the column (6) of Tabla A (adr_2025.db).
"""
import re
import sqlite3
from pathlib import Path

from pypdf import PdfReader

ROOT = Path(__file__).parent
MD_PATH = ROOT / "Assets" / "disposiciones especiales" / "disposiciones_espaciales.md"
PDF_PATH = ROOT / "Assets" / "ADR 2025.pdf"
TABLA_A_DB = ROOT / "app" / "src" / "main" / "assets" / "adr_2025.db"
DB_PATH = ROOT / "app" / "src" / "main" / "assets" / "adr_disposiciones_especiales_2025.db"

# ADR chapter 3.3 occupies PDF pages 303-357 (0-indexed 302-356).
PDF_PAGE_FIRST = 302
PDF_PAGE_LAST = 356
PROVISION_MIN = 16
PROVISION_MAX = 678

# Inline images of the markdown export, replaced by their Unicode text.
IMAGE_MAP = {
    1: "µ",
    2: "εA > 20 % (εA =",
    3: "•",
    4: "•",
    5: "g) Evaluación estadística de los resultados de las pruebas — ",
    6: "Método y requisitos mínimos",
    7: "Ωm ≥ 1 + Ωs × k3(n;p;1−",
    8: "α)",
    9: "Ωm ≥ 1 + Ωs × k3(n;p;1−",
    10: "α)",
    12: "– Abscisas: desviación tipo normalizada a la presión de prueba (Ωs)",
    13: "– Ordenadas: valor medio normalizado a la presión de prueba (Ωm)",
    14: "conjunta (prueba multidireccional) aplicando un nivel de significación de α=0,05 (véase",
    15: "Ωm = 1 + Ωs × k3(n;p;1−",
    16: "α)",
    17: "k3: factor función de n, p y 1−α",
    18: "1−α: nivel de fiabilidad (95%)",
    19: "α)",
    20: "=0,",
    21: "95",
}
IMAGE_BPP = "BPP: (Ωs = s/PH ; Ωm = x/PH)"

# Provisions whose opening sentence is missing in the markdown: patched from
# the official PDF (printed page -> pdf page index = printed + 1).
PDF_PATCH_PAGES = {310: 315, 403: 334, 406: 334, 408: 335}

CURATED_392_A = """\
Depósitos de GLP
Reglamento N.º 67 ONU (revisión 2) | Disposiciones uniformes relativas a: I. La homologación de: I equipos especiales para la alimentación del motor a gases licuados del petróleo específicos de vehículos de las categorías M y N. II. De vehículos de las categorías M y N provistos de equipos especiales para la alimentación del motor con gases licuados del petróleo, en relación con la instalación de dichos equipos.
Reglamento N.º 115 ONU | Disposiciones uniformes relativas a la homologación de: I. Sistemas especiales de adaptación al GLP (gas licuado del petróleo) destinados a ser instalados en vehículos de motor para la utilización de GLP en su sistema de propulsión. II. Sistemas especiales de adaptación al GNC (gas natural comprimido) destinados a ser instalados en vehículos de motor para la utilización de GNC en su sistema de propulsión.
Depósitos de GNC y GLP
Reglamento N.º 110 ONU | Disposiciones uniformes relativas a la homologación de: I. Componentes especiales para la alimentación del motor que utilizan gas natural comprimido (GNC) y/o gas natural licuado (GNL) en sus sistemas de propulsión. II. Vehículos en relación con la instalación de componentes especiales de un tipo homologado para el uso de gas natural comprimido (GNC) y/o gas natural licuado (GNL) en sus sistemas de propulsión.
Reglamento N.º 115 ONU | Disposiciones uniformes relativas a la homologación de: I. Sistemas especiales de adaptación al GLP (gas licuado del petróleo) destinados a ser instalados en vehículos de motor para la utilización de GLP en su sistema de propulsión. II. Sistemas especiales de adaptación al GNC (gas natural comprimido) destinados a ser instalados en vehículos de motor para la utilización de GNC en su sistema de propulsión.
ISO 11439:2013 | Botellas de gas. Botellas a alta presión para el almacenamiento a bordo de gas natural utilizado como combustible para vehículos automóviles.
Serie de normas ISO 15500 | Vehículos de carretera. Componentes de sistemas de combustible gas natural comprimido (GNC). Varias partes, aplicables.
ANSI NGV 2 | Compressed natural gas vehicle fuel containers (Depósitos de gas natural comprimido en vehículos)
CSA B51 Parte 2:2014 | Código de Calderas, aparatos y tuberías a presión. Parte 2: Requisitos de las botellas de alta presión destinadas al almacenamiento a bordo de combustible para vehículos automóviles
Depósitos a presión de hidrógeno
Reglamento Técnico Mundial N.º 13 (RTM) | Reglamento Técnico Mundial sobre los vehículos de hidrógeno a pilas de combustible (ECE/TRANS/180/Add.13)
ISO/TS 15869:2009 | Hidrógeno gaseoso y mezclas de hidrógeno. Depósitos de combustible para de vehículos terrestres.
Reglamento (CE) N.º 79/2009 | Reglamento (CE) n.º 79/2009 del Parlamento Europeo y del Consejo, de 14 de enero de 2009, relativo a la homologación de los vehículos de motor impulsados por hidrógeno y que modifica la Directiva 2007/46/CE"""

CURATED_392_B = """\
Reglamento (UE) N.º 406/2010 | Reglamento (UE) n.º 406/2010 de la Comisión, de 26 de abril de 2010, por el que se aplica el Reglamento (CE) N.º 79/2009 del Parlamento Europeo y del Consejo, relativo a la homologación de los vehículos de motor impulsados por hidrógeno
Reglamento N.º 134 ONU | Prescripciones uniformes relativas a la homologación de los vehículos automóviles y sus componentes, en lo que concierne a las prescripciones de los vehículos que funcionen con hidrógeno
CSA B51 Parte 2:2014 | Código de Calderas, aparatos y tuberías a presión. Parte 2: Requisitos de las botellas de alta presión destinadas al almacenamiento a bordo de combustible para vehículos automóviles."""

CURATED_MATERIAL = """\
Material | Espesor mínimo de la pared (véase nota a)
Acero inoxidable austenítico | 2,5 mm
Otros aceros | 3 mm
Aleación de aluminio | 4 mm
Aluminio puro del 99,8% | 6 mm"""

CURATED_581 = """\
Mezcla | Contenido, en % volumen | Propano y propileno | Hidrocarburos C4 saturados | Nombres técnicos permitido a los fines del 5.4.1.1
P1 | 63 | 24 | 14 | "Mezcla P1"
P2 | 48 | 50 | 5 | "Mezcla P2\""""

CURATED_582 = """\
Mezcla | Presión de vapor máxima a 70 °C (en Mpa) | Masa volumétrica mínima a 50 °C (en kg/l) | Nombres técnicos permitido a los fines del 5.4.1.1
F1 | 1,3 | 1,30 | "Mezcla F1"
F2 | 1,9 | 1,21 | "Mezcla F2"
F3 | 3,0 | 1,09 | "Mezcla F3\""""

CURATED_583 = """\
Mezcla | Presión de vapor máxima a 70 ºC (en Mpa) | Masa volumétrica mínima a 50 ºC (en kg/l) | Nombres técnicos permitido a los fines del 5.4.1.1
A | 1,1 | 0,525 | "Mezcla A" o "Butano"
A01 | 1,6 | 0,516 | "Mezcla A01" o "Butano"
A02 | 1,6 | 0,505 | "Mezcla A02" o "Butano"
A0 | 1,6 | 0,495 | "Mezcla A0" o "Butano"
A1 | 2,1 | 0,485 | "Mezcla A1"
B1 | 2,6 | 0,474 | "Mezcla B1"
B2 | 2,6 | 0,463 | "Mezcla B2"
B | 2,6 | 0,450 | "Mezcla B"
C | 3,1 | 0,440 | "Mezcla C" o "Propano\""""

CURATED_674_INTERVAL = """\
Intervalo entre las pruebas (años) | Tipo de prueba | Norma | Criterios de rechazo | Muestra tomada de un subgrupo
Después de 3 años en servicio (véase f)) | Ensayo de rotura | EN 1442:2017 | La presión de rotura de la muestra representativa debe situarse por encima del límite inferior del intervalo de tolerancia en el gráfico de rendimiento de las muestras. Ωm ≥ 1 + Ωs × k3(n;p;1−α) (véase nota a) Ninguno de los resultados de las pruebas individuales podrá ser inferior a la presión de prueba. | 3³√Q o Q/200, según cuál sea el menor de ambos valores, y con un mínimo de 20 por subgrupo (Q).
Después de 3 años en servicio (véase f)) | Descamación y corrosión | EN ISO 4628-3:2016 | Máximo grado de corrosión: Ri2 | Q/1 000
Después de 3 años en servicio (véase f)) | Adherencia del poliuretano | ISO 2859-1:1999 + A1:2011 / EN 1442:2017 / EN 14140:2014 + AC:2015 | Valor de adherencia > 0,5 N/mm² | Véase ISO 2859-1:1999 + A1:2011 aplicado a Q/1000
Cada 5 años a partir de ese momento (véase f)) | Ensayo de rotura | EN 1442:2017 | La presión de rotura de la muestra representativa debe situarse por encima del límite inferior del intervalo de tolerancia indicado en el gráfico de rendimiento de las muestras. Ωm ≥ 1 + Ωs × k3(n;p;1−α) (véase nota a) Ninguno de los resultados de las pruebas individuales podrá ser inferior a la presión de prueba. | 6³√Q o Q/100, según cuál sea el menor de ambos valores, y con un mínimo de 40 por subgrupo (Q).
Cada 5 años a partir de ese momento (véase f)) | Descamación y corrosión | EN ISO 4628-3:2016 | Máximo grado de corrosión: Ri2 | Q/1 000
Cada 5 años a partir de ese momento (véase f)) | Adherencia del poliuretano | ISO 2859-1:1999 + A1:2011 / EN 1442:2017 / EN 14140:2014 + AC:2015 | Valor de adherencia > 0,5 N/mm² | Véase ISO 2859-1:1999 + A1:2011 aplicado a Q/1000"""

CURATED_674_K3 = """\
Tabla para k3, p = 99,9999 % y (1−α) = 0,95
Tamaño de la muestra n | Distribución normal k3 | Distribución de Weibull k3
20 | 6,901 | 16,021
22 | 6,765 | 15,722
24 | 6,651 | 15,472
26 | 6,553 | 15,258
28 | 6,468 | 15,072
30 | 6,393 | 14,909
35 | 6,241 | 14,578
40 | 6,123 | 14,321
45 | 6,028 | 14,116
50 | 5,949 | 13,947
60 | 5,827 | 13,683
70 | 5,735 | 13,485
80 | 5,662 | 13,329
90 | 5,603 | 13,203
100 | 5,554 | 13,098
150 | 5,393 | 12,754
200 | 5,300 | 12,557
250 | 5,238 | 12,426
300 | 5,193 | 12,330
400 | 5,131 | 12,199
500 | 5,089 | 12,111
1000 | 4,988 | 11,897
∞ | 4,753 | 11,408"""

HEADING_RE = re.compile(r"^(\d{1,3})\.?\s+(.*)$")
NUMBER_ALONE_RE = re.compile(r"^(\d{1,3})$")
QUOTE_PREFIX_RE = re.compile(r"^(?:>\s*)+")
IMAGE_TAG_RE = re.compile(
    r"!\[\]\(\s*\./\s*image(\d+)\.png\s*\)(?:\s*\{[^}]*\})*", re.DOTALL
)
IMAGE_BPP_RE = re.compile(
    r"!\[\]\(\s*\./\s*image11\.png\s*\)(?:\s*\{[^}]*\})*\s*\*BPP\*\s*\)", re.DOTALL
)


def is_plausible_heading(number: int, text: str | None, last_number: int) -> bool:
    if not (PROVISION_MIN <= number <= PROVISION_MAX and number > last_number):
        return False
    if text is None:
        return True
    if not text:
        return False
    if text[0].isupper() or text[0] in '¡"“((*':
        return True
    if re.match(r"^\d+\\?\)", text):
        return True
    return bool(re.match(r"^[a-z](?:\\)?\)", text))


def parse_markdown() -> dict[int, list[str]]:
    lines = MD_PATH.read_text(encoding="utf-8").splitlines()
    provisions: dict[int, list[str]] = {}
    current: int | None = None
    last_number = PROVISION_MIN - 1
    in_fence = False
    index = 0
    while index < len(lines):
        line = lines[index]
        if line.startswith("```"):
            in_fence = not in_fence
            index += 1
            continue
        if in_fence:
            index += 1
            continue

        if line.startswith(("+", "|")):
            start = index
            while index < len(lines) and lines[index].startswith(("+", "|")):
                index += 1
            last = handle_table(lines[start:index], provisions)
            if last is not None:
                current = last
            continue

        stripped = QUOTE_PREFIX_RE.sub("", line).strip()
        match = NUMBER_ALONE_RE.match(stripped)
        if match and is_plausible_heading(int(match.group(1)), None, last_number):
            current = int(match.group(1))
            provisions[current] = []
            last_number = current
            index += 1
            continue

        match = HEADING_RE.match(stripped)
        if match and is_plausible_heading(int(match.group(1)), match.group(2), last_number):
            current = int(match.group(1))
            provisions[current] = [match.group(2)]
            last_number = current
            index += 1
            continue

        if current is not None:
            provisions[current].append(line)
        index += 1
    return provisions


def logical_table_rows(block: list[str]) -> list[list[str]]:
    rows: list[list[str]] = []
    physical: list[str] = []
    for line in block:
        if line.startswith("+"):
            if physical:
                rows.append(physical)
                physical = []
        else:
            physical.append(line)
    if physical:
        rows.append(physical)
    return rows


def first_cell(physical_line: str) -> str:
    parts = physical_line.split("|")
    return parts[1].strip() if len(parts) > 2 else ""


def flatten_row_text(physical: list[str]) -> str:
    fragments: list[str] = []
    for line in physical:
        parts = line.split("|")
        for cell in parts[2:-1]:
            cell = re.sub(r"^(?:>\s*)+", "", cell.strip())
            if cell:
                fragments.append(cell)
    return " ".join(fragments).strip()


def handle_table(block: list[str], provisions: dict[int, list[str]]) -> int | None:
    rows = logical_table_rows(block)
    joined = " ".join(" ".join(row) for row in rows)
    curated = None
    if "Mezcla P1" in joined:
        curated = CURATED_581
    elif "Mezcla F1" in joined:
        curated = CURATED_582
    elif "0,525" in joined:
        curated = CURATED_583
    elif "epósitos de GLP" in joined or "epósitos" in joined and "67" in joined:
        curated = CURATED_392_A
    elif "406/2010" in joined:
        curated = CURATED_392_B
    elif "Espesor" in joined and "pared" in joined:
        curated = CURATED_MATERIAL
    elif "Criterios de" in joined and "rechazo" in joined:
        curated = CURATED_674_INTERVAL
    elif "age19" in joined:
        curated = CURATED_674_K3

    if curated is not None:
        if not provisions:
            raise ValueError("Curated table found before any provision heading")
        last = max(provisions)
        provisions[last].extend(curated.splitlines())
        return last

    is_number_table = all(
        re.fullmatch(r"[\d\s]*", " ".join(first_cell(line) for line in row).strip())
        for row in rows
    )
    if not is_number_table:
        raise ValueError(f"Uncurated content table in markdown:\n{chr(10).join(block[:6])}")

    current: int | None = None
    for row in rows:
        digits = re.sub(r"\s+", "", " ".join(first_cell(line) for line in row))
        text = flatten_row_text(row)
        if digits:
            current = int(digits)
            provisions[current] = [text] if text else []
        elif current is not None and text:
            provisions[current].append(text)
    return current


def expand_range_provisions(provisions: dict[int, list[str]]) -> None:
    for number in sorted(provisions):
        content = clean_text("\n".join(provisions[number]))
        match = re.match(r"^a (\d{1,3})\s*\(?\s*(Reservad|Suprimi)", content)
        if not match:
            continue
        label = "(Reservado)" if match.group(2).startswith("Reservad") else "(Suprimido)"
        for extra in range(number + 1, int(match.group(1)) + 1):
            if extra not in provisions:
                provisions[extra] = [label]


def clean_text(text: str) -> str:
    text = IMAGE_BPP_RE.sub(IMAGE_BPP, text)
    text = IMAGE_TAG_RE.sub(lambda m: IMAGE_MAP.get(int(m.group(1)), ""), text)
    text = text.replace("[+]{.underline}", "+").replace("{.underline}", "")
    text = text.replace('\\"', '"').replace("\\>", ">").replace("\\-", "-")
    text = text.replace("\\+", "+").replace("\\(", "(").replace("\\)", ")")
    text = re.sub(r"\^([0-9a-z])\^", r"\1", text)
    text = re.sub(r"\^\\\*\^", "", text)
    text = text.replace("*", "")
    text = re.sub(r"(NOTA:)(?=\S)", r"\1 ", text)
    lines = []
    for line in text.splitlines():
        line = line.strip()
        line = re.sub(r"^(?:>\s*)+", "", line)
        line = re.sub(r"[ \t]+", " ", line).strip()
        lines.append(line)
    text = "\n".join(lines)
    text = re.sub(r"\n{3,}", "\n\n", text)
    return text.strip()


def patch_from_pdf(provisions: dict[int, list[str]], reader: PdfReader) -> None:
    for number, page_index in sorted(PDF_PATCH_PAGES.items()):
        lines = (reader.pages[page_index].extract_text() or "").splitlines()
        captured: list[str] = []
        capturing = False
        for line in lines:
            match = re.match(rf"^{number}\s+(.*)$", line)
            if match and not capturing:
                capturing = True
                captured.append(match.group(1))
                continue
            if capturing:
                if re.match(r"^\d{1,3}(?:\.\s|\s+[A-ZÁÉÍÓÚÜÑ¡\"“(*])", line):
                    break
                captured.append(line)
        if not captured:
            raise ValueError(f"Provision {number} not found on PDF page {page_index}")
        provisions[number] = captured


def fix_provision_674(provisions: dict[int, list[str]]) -> None:
    content = clean_text("\n".join(provisions[674]))
    content = re.sub(r"(?m)^a\. Muestreo", "e) Muestreo", content)
    content = re.sub(r"(?m)^b\. Procedimientos", "f) Procedimientos", content)
    provisions[674] = content.splitlines()


def pdf_page_map(reader: PdfReader) -> dict[int, int]:
    page_of: dict[int, int] = {}
    last_number = PROVISION_MIN - 1
    for page_index in range(PDF_PAGE_FIRST, PDF_PAGE_LAST + 1):
        lines = (reader.pages[page_index].extract_text() or "").splitlines()
        printed_page = page_index - 1
        if lines and re.fullmatch(r"\s*\d{3,4}\s*", lines[-1]):
            printed_page = int(lines[-1].strip())
        for line in lines:
            match = re.match(r"^(\d{1,3})(?:\.|\s)\s*([A-ZÁÉÍÓÚÜÑ¡\"“(*])", line)
            if not match:
                continue
            number = int(match.group(1))
            if PROVISION_MIN <= number <= PROVISION_MAX and number > last_number:
                page_of.setdefault(number, printed_page)
                last_number = number
    return page_of


def resolve_page(number: int, page_of: dict[int, int]) -> int:
    if number in page_of:
        return page_of[number]
    previous = [p for n, p in page_of.items() if n < number]
    if previous:
        return max(previous)
    following = [p for n, p in page_of.items() if n > number]
    if following:
        return min(following)
    raise ValueError(f"No PDF page found near provision {number}")


def needed_codes_from_tabla_a() -> set[int]:
    with sqlite3.connect(TABLA_A_DB) as connection:
        rows = connection.execute(
            "SELECT disposiciones_especiales FROM adr_tabla_a "
            "WHERE TRIM(COALESCE(disposiciones_especiales, '')) <> ''"
        ).fetchall()
    needed: set[int] = set()
    for (cell,) in rows:
        for token in cell.split():
            if re.fullmatch(r"\d+\.0", token):
                token = token[:-2]
            if re.fullmatch(r"\d+", token):
                needed.add(int(token))
            elif re.fullmatch(r"640[A-Z]", token):
                needed.add(640)
    return needed


def create_database(records: list[dict[str, object]]) -> None:
    DB_PATH.parent.mkdir(parents=True, exist_ok=True)
    if DB_PATH.exists():
        DB_PATH.unlink()
    with sqlite3.connect(DB_PATH) as connection:
        connection.execute("""
            CREATE TABLE adr_disposiciones_especiales (
                codigo TEXT PRIMARY KEY COLLATE NOCASE,
                contenido TEXT NOT NULL,
                seccion_adr TEXT NOT NULL,
                pagina_inicio INTEGER NOT NULL,
                pagina_fin INTEGER NOT NULL
            )
        """)
        connection.executemany("""
            INSERT INTO adr_disposiciones_especiales (
                codigo, contenido, seccion_adr, pagina_inicio, pagina_fin
            ) VALUES (
                :code, :content, :section, :page_start, :page_end
            )
        """, records)
        connection.commit()


def main() -> None:
    provisions = parse_markdown()
    expand_range_provisions(provisions)

    reader = PdfReader(PDF_PATH)
    patch_from_pdf(provisions, reader)
    fix_provision_674(provisions)

    for number in sorted(provisions):
        if number in PDF_PATCH_PAGES:
            provisions[number] = clean_text("\n".join(provisions[number]))
        else:
            provisions[number] = clean_text("\n".join(provisions[number]))
        if not provisions[number]:
            raise ValueError(f"Provision {number} has empty content")

    page_of = pdf_page_map(reader)
    records = []
    for number in sorted(provisions):
        page = resolve_page(number, page_of)
        records.append(
            {
                "code": str(number),
                "content": provisions[number],
                "section": "3.3",
                "page_start": page,
                "page_end": page,
            }
        )

    needed = needed_codes_from_tabla_a()
    missing = sorted(needed - set(provisions))
    if missing:
        raise ValueError(
            f"{len(missing)} codes referenced in Tabla A are missing: {missing}"
        )

    create_database(records)
    print(f"Created {DB_PATH} with {len(records)} provisions.")
    print(f"Tabla A codes covered: {len(needed)}/{len(needed)}")
    print("Sample pages:", {n: page_of.get(n) for n in (16, 310, 408, 581, 674, 678)})


if __name__ == "__main__":
    main()
