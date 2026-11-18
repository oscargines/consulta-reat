# Restricciones de circulación

Pantalla de apoyo al transportista que reúne cortes, obras, límites de dimensiones o peso, restricciones de acceso y Zonas de Bajas Emisiones (ZBE).

## Fuentes y prioridad

| Prioridad | Origen | Formato | Uso |
| --- | --- | --- | --- |
| 1 | Base propia DGT 2026 | SQLite `restricciones_circulacion.db` | 447 restricciones de los anexos DGT 2026 |
| 2 | ZBE | SQLite `zbe.db` incluida en assets | Polígonos, horarios y etiquetas ambientales |
| 3 | DGT | DATEX II v3.7 | Situaciones activas en carreteras del Estado |
| 4 | SCT Cataluña | DATEX II v1.0 | Situaciones activas en Cataluña |
| 5 | DT-GV País Vasco | DATEX II v1.0 | Situaciones activas en el País Vasco |

La app no mezcla registros equivalentes de varias fuentes: si una restricción está en la base propia, se mantiene esa versión. Las fuentes externas se consultan en paralelo y un fallo en una de ellas no bloquea las demás.

### Endpoints DATEX

- DGT: `https://nap.dgt.es/datex2/v3/dgt/SituationPublication/datex2_v37.xml`
- SCT: `https://nap.dgt.es/datex2/sct/SituationPublication/all/content.xml`
- DT-GV: `https://nap.dgt.es/datex2/dt-gv/SituationPublication/all/content.xml`

Los XML se guardan en caché privada durante **10 minutos**. El botón de refresco fuerza una descarga. Si la descarga falla y existe caché, se muestra la caché con un aviso.

## Comportamiento de la pantalla

1. Solicita ubicación y permiso de localización en tiempo de ejecución. Si se deniega, la pantalla sigue funcionando sin posición.
2. Resuelve la provincia con `Geocoder` y, si falla, con el centroide de provincia más cercano (`provincias_centroides.json`).
3. Muestra una alerta si la posición está dentro de una ZBE o a menos de **2 km** de una restricción lineal/puntual.
4. Agrupa el resto por provincia: primero la provincia actual y después las provincias cuyos registros estén a menos de **100 km**.
5. Los registros sin geometría (por ejemplo, algunos `alertCLinear` de DT-GV) se muestran en la lista como “sin geometría”, pero no se dibujan en el mapa.
6. El mapa usa osmdroid/OpenStreetMap y no requiere clave ni Google Play Services.

## Base de datos propia

Asset: `app/src/main/assets/restricciones_circulacion.db`.

La base se genera a partir de los scripts SQL de `database/restricciones_dgt_2026/` con `create_restricciones_circulacion_db.py`. Incluye **447 restricciones** de los anexos DGT 2026 y las tablas que consume la app (`restriccion` y `restriccion_vehiculo`). También conserva las tablas originales `tipos_restriccion` y `restricciones` para trazabilidad.

Si el asset no existe, la app funciona en **modo degradado** con ZBE y DATEX. El archivo se copia a la base de datos privada cuando cambia de tamaño.

Las 447 filas son informativas: no tienen geometría ni evaluación automática, por lo que se muestran en la lista pero no generan alertas. La provincia se deduce solo cuando el texto de origen la menciona; el resto se agrupa como `Sin provincia`.

### Tabla `restriccion`

| Columna | Tipo | Descripción |
| --- | --- | --- |
| `id` | TEXT PK | Identificador estable |
| `tipo` | TEXT | `CORTE`, `OBRA`, `PESO`, `ANCHURA`, `ALTURA`, `LONGITUD`, `ACCESO`, `VELOCIDAD`, `OTRO` |
| `subtipo` | TEXT | Texto libre |
| `descripcion` | TEXT | Descripción mostrada |
| `provincia` | TEXT | Provincia canónica |
| `municipio` | TEXT | Municipio |
| `carretera` | TEXT | Denominación de la vía |
| `sentido` | TEXT | Sentido de circulación |
| `km_inicio`, `km_fin` | REAL | Kilómetros |
| `lat_inicio`, `lon_inicio` | REAL | Coordenadas del inicio |
| `lat_fin`, `lon_fin` | REAL | Coordenadas del fin |
| `radio_metros` | REAL | Radio para restricciones puntuales |
| `poligono` / `poligono_json` | TEXT | JSON `[[lat,lon], ...]` para zonas (se admite cualquiera de los dos nombres) |
| `acceso_ciudad` | TEXT | Ciudad afectada por una restricción de acceso |
| `fecha_inicio`, `fecha_fin` | TEXT | ISO-8601 UTC |
| `dias_semana` | TEXT | Días ISO separados por comas (`1` = lunes) |
| `hora_inicio`, `hora_fin` | TEXT | `HH:mm` |
| `etiquetas_permitidas`, `etiquetas_prohibidas` | TEXT | Etiquetas ambientales separadas por comas |
| `evaluacion_automatica` | INTEGER | `1` si la app puede evaluar horarios/condiciones |
| `condiciones_texto` | TEXT | Condiciones que solo puede interpretar el usuario |
| `estado` | TEXT | Estado mostrado |
| `actualizado_en` | TEXT | ISO-8601 UTC |
| `url_fuente` | TEXT | Enlace a la fuente |

### Tabla `restriccion_vehiculo`

| Columna | Tipo | Descripción |
| --- | --- | --- |
| `restriccion_id` | TEXT FK | Referencia a `restriccion.id` |
| `tipo_vehiculo` | TEXT | `TODOS`, `CAMION`, `BUS`, `TURISMO`, `MOTO`, `MERCANCIAS`, `OTRO` |
| `peso_max_kg` | REAL | Umbral de peso |
| `longitud_max_m` | REAL | Umbral de longitud |
| `anchura_max_m` | REAL | Umbral de anchura |
| `altura_max_m` | REAL | Umbral de altura |
| `mercancias_peligrosas` | INTEGER | `1` si afecta a mercancías peligrosas |
| `etiqueta_ambiental` | TEXT | Etiqueta ambiental |
| `permitido` | INTEGER | `1` si el vehículo está permitido |

## Generación de `restricciones_circulacion.db`

El generador ejecuta en orden los scripts `01_...` a `07_...`, valida 9 tipos y 447 restricciones, crea las tablas app-native y termina con `ANALYZE` y `VACUUM`.

```bash
python create_restricciones_circulacion_db.py
```

Los scripts SQL se conservan en `database/restricciones_dgt_2026/` y no se empaquetan en el APK.

## Generación de `zbe.db`

El script `create_zbe_db.py` descarga los XML de ZBE del NAP, extrae los polígonos OpenLR, los simplifica con Douglas-Peucker y genera `app/src/main/assets/zbe.db`.

```bash
python create_zbe_db.py
```

Versión incluida actualmente:

- 58 zonas
- 157 polígonos
- 96 franjas horarias
- 0 zonas sin provincia

Esquema:

- `zbe`: datos generales, provincia, municipio, etiquetas y condiciones.
- `zbe_poligono`: anillos del polígono con orden.
- `zbe_horario`: periodos `L` (lunes-viernes) y `F` (sábado-domingo).

Los festivos no se evalúan automáticamente: se muestran en las condiciones para que el usuario los compruebe.

### Festivos nacionales (`festivos.db`)

- Generador: `create_festivos_db.py`. Genera `app/src/main/assets/festivos.db` con la tabla `festivo(fecha PRIMARY KEY, anio, nombre, ambito)`.
- Contenido: festivos nacionales 2024 a 2027. Fechas fijas más Viernes Santo calculado desde la Pascua. No incluye festivos autonómicos ni locales.
- La app copia el asset a la base de la aplicación solo cuando cambia `VERSION_FESTIVOS` (`FestivosRepository.kt`). Así la purga local persiste.
- Retención: en cada carga se borran las filas con `anio < año_actual - 2`. Se conserva el año en curso y los dos anteriores. Si no hay años anteriores, no se borra nada y no es un error.
- Si la base no se puede abrir o está vacía, se usa el respaldo `FestivosNacionales` (2026 y 2027).
- `RestriccionEvaluator` recibe un `FestivosProvider`, así que los tests pueden inyectar festivos propios.

## Evaluación

`RestriccionEvaluator` aplica este orden:

1. Vigencia por fecha de inicio y fin.
2. Días de la semana.
3. Franja horaria general.
4. Para ZBE con evaluación automática: franjas `L`/`F`.
5. Distancia o punto en polígono. Para restricciones puntuales se usa un radio de alerta de 2 km, ampliable con `radio_metros` si es mayor.

Las restricciones con `evaluacion_automatica = 0` se muestran siempre como informativas y no generan una falsa alerta automática.

## Limitaciones

- Los datos DATEX son informativos y pueden no reflejar el estado instantáneo de la vía.
- Algunos registros no incluyen coordenadas; no se puede calcular su distancia.
- La detección de provincia depende de `Geocoder` o del centroide, no del límite administrativo exacto.
- La app no conoce la etiqueta ambiental real del vehículo consultado: muestra las etiquetas permitidas/prohibidas para que el usuario las interprete.
- La base DGT 2026 no incluye coordenadas ni provincias completas: se muestra en la lista y no se dibuja en el mapa.
- Las 447 restricciones estáticas no se evalúan automáticamente por fecha; el periodo y la duración se muestran como texto informativo.

## Pruebas

```bash
./gradlew :app:testDebugUnitTest --tests "com.oscar.consultareat.data.restricciones.*"
./gradlew :app:testDebugUnitTest --tests "com.oscar.consultareat.data.geo.*"
```

Cubren parsers DATEX v3/v1, geometría, horarios, agrupación por provincia y alertas de proximidad.

## Atribuciones

- DGT / NAP: datos abiertos de tráfico y carreteras.
- Generalitat de Catalunya (SCT) y Gobierno Vasco (DT-GV): publicaciones DATEX a través del NAP.
- OpenStreetMap: datos del mapa, © colaboradores de OpenStreetMap.
- osmdroid: librería de mapas.
