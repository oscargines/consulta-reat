#!/usr/bin/env python3
"""Genera app/src/main/assets/zbe.db a partir de los XML ZBE del NAP de la DGT.

El script descarga el indice de ControlledZonePublication, procesa cada XML y
extrae zonas, poligonos, condiciones por distintivo y horarios. No requiere
dependencias externas.
"""

from __future__ import annotations

import json
import re
import sqlite3
import sys
import urllib.parse
import urllib.request
from pathlib import Path
from xml.etree import ElementTree as ET

BASE_URL = "https://nap.dgt.es/datex2/v3/dgt/zbe/ControledZonePublication/"
ROOT = Path(__file__).resolve().parent
CACHE = ROOT / "database" / "zbe_xml"
OUTPUT = ROOT / "app" / "src" / "main" / "assets" / "zbe.db"
USER_AGENT = "ConsultaREAT-zbe-builder/1.0"

PROVINCIAS = {
    "01": "Álava", "02": "Albacete", "03": "Alicante", "04": "Almería",
    "05": "Ávila", "06": "Badajoz", "07": "Illes Balears", "08": "Barcelona",
    "09": "Burgos", "10": "Cáceres", "11": "Cádiz", "12": "Castellón",
    "13": "Ciudad Real", "14": "Córdoba", "15": "A Coruña", "16": "Cuenca",
    "17": "Girona", "18": "Granada", "19": "Guadalajara", "20": "Guipúzcoa",
    "21": "Huelva", "22": "Huesca", "23": "Jaén", "24": "León",
    "25": "Lleida", "26": "La Rioja", "27": "Lugo", "28": "Madrid",
    "29": "Málaga", "30": "Murcia", "31": "Navarra", "32": "Ourense",
    "33": "Asturias", "34": "Palencia", "35": "Las Palmas", "36": "Pontevedra",
    "37": "Salamanca", "38": "Santa Cruz de Tenerife", "39": "Cantabria",
    "40": "Segovia", "41": "Sevilla", "42": "Soria", "43": "Tarragona",
    "44": "Teruel", "45": "Toledo", "46": "Valencia", "47": "Valladolid",
    "48": "Vizcaya", "49": "Zamora", "50": "Zaragoza", "51": "Ceuta",
    "52": "Melilla",
}


def local(tag: str) -> str:
    return tag.rsplit("}", 1)[-1]


def children(node: ET.Element, name: str) -> list[ET.Element]:
    return [child for child in node if local(child.tag) == name]


def descendants(node: ET.Element, name: str) -> list[ET.Element]:
    return [element for element in node.iter() if local(element.tag) == name]


def first_descendant(node: ET.Element, name: str) -> ET.Element | None:
    return next((element for element in node.iter() if local(element.tag) == name), None)


def text_of(node: ET.Element | None) -> str:
    if node is None:
        return ""
    return " ".join("".join(node.itertext()).split())


def value_of(node: ET.Element | None) -> str:
    if node is None:
        return ""
    value = first_descendant(node, "value")
    return text_of(value if value is not None else node)


def download(url: str) -> bytes:
    request = urllib.request.Request(url, headers={"User-Agent": USER_AGENT})
    with urllib.request.urlopen(request, timeout=60) as response:
        return response.read()


def download_index() -> list[str]:
    html = download(BASE_URL).decode("utf-8", errors="replace")
    return sorted(set(re.findall(r'href="([^"]+\.xml)"', html)))


def normalize_time(value: str) -> str | None:
    match = re.search(r"(\d{1,2}):(\d{2})", value or "")
    if not match:
        return None
    return f"{int(match.group(1)):02d}:{match.group(2)}"


def municipality_from(zone_id: str, filename: str) -> str:
    raw = zone_id.split("_", 1)[1] if "_" in zone_id else filename.removesuffix(".xml")
    raw = re.sub(r"\s*[-–]\s*ZBE.*$", "", raw, flags=re.IGNORECASE)
    for prefix in (
        "Ayuntamiento de ", "Ajuntament de ", "Ayuntamiento ", "Ajuntament ",
        "Zona de Bajas Emisiones de ", "Zona de Baixes Emissions de ",
        "ZBE ",
    ):
        if raw.lower().startswith(prefix.lower()):
            raw = raw[len(prefix):]
            break
    raw = re.sub(r"\s+ZBE\s*$", "", raw, flags=re.IGNORECASE)
    raw = re.sub(r"\s+Zona de Bajas Emisiones\s*$", "", raw, flags=re.IGNORECASE)
    raw = re.sub(r"\s+Zona de Baixes Emissions\s*$", "", raw, flags=re.IGNORECASE)
    raw = raw.strip(" -_")
    if not raw:
        raw = re.sub(r"(?<!^)(?=[A-Z])", " ", filename.removesuffix(".xml"))
    return raw


PROVINCIA_POR_ARCHIVO = {
    "ACoruña": "A Coruña", "AlcalaDeHenares": "Madrid", "Alicante": "Alicante",
    "Avila": "Ávila", "Barcelona": "Barcelona", "Benidorm": "Alicante",
    "Bilbao": "Vizcaya", "Cartagena": "Murcia", "Castellon": "Castellón",
    "CerdanyolaDelValles": "Barcelona", "Donostia-SanSebastian": "Guipúzcoa",
    "DosHermanas": "Sevilla", "ElPratDeLlobregat": "Barcelona",
    "Fuenlabrada": "Madrid", "Gava": "Barcelona", "Girona": "Girona",
    "Granada": "Granada", "Granollers": "Barcelona", "LasRozas": "Madrid",
    "Lleida": "Lleida", "Madrid": "Madrid", "Malaga": "Málaga",
    "Manlleu": "Barcelona", "Mataro": "Barcelona", "MolinaDeSegura": "Murcia",
    "Motril": "Granada", "Oviedo": "Asturias", "Palma": "Illes Balears",
    "PamplonaEnsanche": "Navarra", "Pontevedra": "Pontevedra", "Reus": "Tarragona",
    "RondasDeBarcelona": "Barcelona", "Rubi": "Barcelona", "Sabadell": "Barcelona",
    "Salamanca": "Salamanca", "SantBoiDeLlobregat": "Barcelona",
    "SantCugatDelValles": "Barcelona", "SantJoanDespi": "Barcelona",
    "SevillaCartuja": "Sevilla", "Tarragona": "Tarragona", "Terrasa": "Barcelona",
    "Torremolinos": "Málaga", "Valencia": "Valencia", "Valladolid": "Valladolid",
    "Viladecans": "Barcelona", "VitoriaGasteiz": "Álava",
}


def province_from(zone_id: str, filename: str) -> str | None:
    match = re.match(r"(\d{2})\d{3}", zone_id)
    if match:
        return PROVINCIAS.get(match.group(1))
    return PROVINCIA_POR_ARCHIVO.get(filename.removesuffix(".xml"))


def has_negated_ancestor(element: ET.Element, parents: dict[ET.Element, ET.Element]) -> bool:
    current = element
    while current in parents:
        current = parents[current]
        if local(current.tag) in {"condition", "conditions"}:
            negate = first_descendant(current, "negate")
            if text_of(negate).lower() == "true":
                return True
    return False


def extract_zone(zone: ET.Element, filename: str) -> tuple[dict, list[list[tuple[float, float]]]]:
    zone_id = zone.attrib.get("id", "").strip() or filename.removesuffix(".xml")
    nombre = value_of(first_descendant(zone, "name")) or filename.removesuffix(".xml")
    descripcion = value_of(first_descendant(zone, "controlledZoneDescription"))
    url = text_of(first_descendant(zone, "urlForFurtherInformation"))
    status = text_of(first_descendant(zone, "status"))
    version = text_of(first_descendant(zone, "controlledZoneRecordVersionTime"))
    municipio = municipality_from(zone_id, filename)
    provincia = province_from(zone_id, filename)

    parents: dict[ET.Element, ET.Element] = {}
    for parent in zone.iter():
        for child in parent:
            parents[child] = parent

    permitidas: set[str] = set()
    prohibidas: set[str] = set()
    textos: set[str] = set()
    tipos_desconocidos = False

    for condition in descendants(zone, "conditions"):
        tipo = text_of(first_descendant(condition, "type")).lower()
        if tipo and tipo != "stickercondition":
            tipos_desconocidos = True
        if tipo != "stickercondition":
            continue
        valor = value_of(first_descendant(condition, "condition"))
        if not valor:
            continue
        textos.add(valor)
        if has_negated_ancestor(condition, parents):
            permitidas.add(valor)
        else:
            prohibidas.add(valor)

    horarios: list[tuple[str, str, str]] = []
    vistos = set()
    for period in descendants(zone, "validPeriod"):
        periodo = value_of(first_descendant(period, "periodName")).upper()
        if periodo not in {"L", "F"}:
            continue
        recurring = first_descendant(period, "recurringTimePeriodOfDay")
        inicio = normalize_time(text_of(first_descendant(recurring, "startTimeOfPeriod"))) if recurring is not None else None
        fin = normalize_time(text_of(first_descendant(recurring, "endTimeOfPeriod"))) if recurring is not None else None
        clave = (periodo, inicio or "00:00", fin or "23:59")
        if clave not in vistos:
            vistos.add(clave)
            horarios.append(clave)

    polygons: list[list[tuple[float, float]]] = []
    for corners in descendants(zone, "openlrPolygonCorners"):
        points: list[tuple[float, float]] = []
        for coordinates in descendants(corners, "openlrCoordinates"):
            lat = text_of(first_descendant(coordinates, "latitude"))
            lon = text_of(first_descendant(coordinates, "longitude"))
            try:
                latf, lonf = float(lat), float(lon)
            except ValueError:
                continue
            if -90 <= latf <= 90 and -180 <= lonf <= 180:
                points.append((latf, lonf))
        if len(points) >= 3:
            polygons.append(points)

    evaluacion = 0 if tipos_desconocidos else 1
    condiciones = {
        "permitidas": sorted(permitidas),
        "prohibidas": sorted(prohibidas),
        "texto": " · ".join(sorted(textos)),
    }
    record = {
        "id": zone_id,
        "municipio": municipio,
        "provincia": provincia,
        "nombre": nombre,
        "descripcion": descripcion,
        "url": url,
        "estado": status,
        "actualizado_en": version,
        "condiciones_json": json.dumps(condiciones, ensure_ascii=False),
        "evaluacion_automatica": evaluacion,
    }
    return record, polygons


def simplify(points: list[tuple[float, float]], tolerance: float = 0.00008) -> list[tuple[float, float]]:
    """Douglas-Peucker sencillo en grados (~8-10 m)."""
    if len(points) <= 4:
        return points

    def distance(point, start, end):
        x0, y0 = point
        x1, y1 = start
        x2, y2 = end
        dx, dy = x2 - x1, y2 - y1
        if dx == 0 and dy == 0:
            return ((x0 - x1) ** 2 + (y0 - y1) ** 2) ** 0.5
        t = ((x0 - x1) * dx + (y0 - y1) * dy) / (dx * dx + dy * dy)
        t = max(0.0, min(1.0, t))
        px, py = x1 + t * dx, y1 + t * dy
        return ((x0 - px) ** 2 + (y0 - py) ** 2) ** 0.5

    def rdp(pts):
        if len(pts) < 3:
            return pts
        start, end = pts[0], pts[-1]
        index, max_dist = 0, 0.0
        for i in range(1, len(pts) - 1):
            dist = distance(pts[i], start, end)
            if dist > max_dist:
                index, max_dist = i, dist
        if max_dist > tolerance:
            left = rdp(pts[: index + 1])
            right = rdp(pts[index:])
            return left[:-1] + right
        return [start, end]

    resultado = rdp(points)
    if resultado[0] != resultado[-1]:
        resultado.append(resultado[0])
    return resultado if len(resultado) >= 4 else points


def main() -> int:
    CACHE.mkdir(parents=True, exist_ok=True)
    OUTPUT.parent.mkdir(parents=True, exist_ok=True)
    if OUTPUT.exists():
        OUTPUT.unlink()

    try:
        enlaces = download_index()
    except Exception as error:
        print(f"No se pudo leer el indice ZBE: {error}", file=sys.stderr)
        return 1

    db = sqlite3.connect(OUTPUT)
    db.executescript(
        """
        PRAGMA journal_mode = OFF;
        PRAGMA synchronous = OFF;
        CREATE TABLE zbe (
            id TEXT PRIMARY KEY,
            municipio TEXT NOT NULL,
            provincia TEXT,
            nombre TEXT,
            descripcion TEXT,
            url TEXT,
            estado TEXT,
            actualizado_en TEXT,
            condiciones_json TEXT,
            evaluacion_automatica INTEGER DEFAULT 0
        );
        CREATE TABLE zbe_poligono (
            zbe_id TEXT NOT NULL,
            anillo INTEGER NOT NULL,
            orden INTEGER NOT NULL,
            lat REAL NOT NULL,
            lon REAL NOT NULL,
            PRIMARY KEY (zbe_id, anillo, orden)
        );
        CREATE TABLE zbe_horario (
            zbe_id TEXT NOT NULL,
            periodo TEXT NOT NULL,
            hora_inicio TEXT NOT NULL,
            hora_fin TEXT NOT NULL,
            PRIMARY KEY (zbe_id, periodo, hora_inicio)
        );
        CREATE INDEX idx_zbe_municipio ON zbe(municipio);
        CREATE INDEX idx_zbe_provincia ON zbe(provincia);
        CREATE INDEX idx_zbe_poligono_zbe ON zbe_poligono(zbe_id);
        """
    )

    zonas = 0
    poligonos = 0
    for enlace in enlaces:
        nombre_archivo = urllib.parse.unquote(enlace)
        archivo = CACHE / nombre_archivo
        try:
            if not archivo.exists() or archivo.stat().st_size == 0:
                archivo.write_bytes(download(BASE_URL + enlace))
            root = ET.fromstring(archivo.read_bytes())
        except Exception as error:
            print(f"AVISO {nombre_archivo}: {error}", file=sys.stderr)
            continue

        for zone in descendants(root, "controlledZone"):
            try:
                record, polygons = extract_zone(zone, nombre_archivo)
            except Exception as error:
                print(f"AVISO zona en {nombre_archivo}: {error}", file=sys.stderr)
                continue
            if not polygons:
                print(f"AVISO sin poligono: {record['id']}", file=sys.stderr)
                continue
            db.execute(
                """
                INSERT OR REPLACE INTO zbe
                (id, municipio, provincia, nombre, descripcion, url, estado,
                 actualizado_en, condiciones_json, evaluacion_automatica)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
                """,
                (
                    record["id"], record["municipio"], record["provincia"], record["nombre"],
                    record["descripcion"], record["url"], record["estado"],
                    record["actualizado_en"], record["condiciones_json"],
                    record["evaluacion_automatica"],
                ),
            )
            for anillo, puntos in enumerate(polygons):
                for orden, (lat, lon) in enumerate(simplify(puntos)):
                    db.execute(
                        "INSERT OR REPLACE INTO zbe_poligono (zbe_id, anillo, orden, lat, lon) VALUES (?, ?, ?, ?, ?)",
                        (record["id"], anillo, orden, lat, lon),
                    )
                poligonos += 1
            for periodo, inicio, fin in extract_zone_hours(zone):
                db.execute(
                    "INSERT OR REPLACE INTO zbe_horario (zbe_id, periodo, hora_inicio, hora_fin) VALUES (?, ?, ?, ?)",
                    (record["id"], periodo, inicio, fin),
                )
            zonas += 1

    db.commit()
    db.execute("VACUUM")
    db.close()
    print(f"Generado {OUTPUT} con {zonas} zonas y {poligonos} poligonos ({OUTPUT.stat().st_size} bytes)")
    return 0


def extract_zone_hours(zone: ET.Element) -> list[tuple[str, str, str]]:
    horarios: list[tuple[str, str, str]] = []
    vistos = set()
    for period in descendants(zone, "validPeriod"):
        periodo = value_of(first_descendant(period, "periodName")).upper()
        if periodo not in {"L", "F"}:
            continue
        recurring = first_descendant(period, "recurringTimePeriodOfDay")
        inicio = normalize_time(text_of(first_descendant(recurring, "startTimeOfPeriod"))) if recurring is not None else None
        fin = normalize_time(text_of(first_descendant(recurring, "endTimeOfPeriod"))) if recurring is not None else None
        clave = (periodo, inicio or "00:00", fin or "23:59")
        if clave not in vistos:
            vistos.add(clave)
            horarios.append(clave)
    return horarios


if __name__ == "__main__":
    raise SystemExit(main())
