# Radiactivos - Clase 7

## Objetivo

Este módulo ayuda a clasificar un bulto de materia radiactiva y a determinar la señalización que debe llevar el bulto y el vehículo conforme al ADR 2025. La pantalla está pensada para inspección en carretera: permite introducir los datos observados, calcular la categoría y mostrar las etiquetas y placas de forma visual.

No sustituye al documento de transporte ni a la aprobación de la autoridad competente. Cuando faltan datos, la aplicación muestra etiquetas orientativas con guiones y un aviso para que el inspector pueda revisar la señalización sin bloquear el flujo.

## Ficheros principales

| Elemento | Ruta |
| --- | --- |
| Pantalla | `app/src/main/java/com/oscar/consultareat/ui/radiactivos/RadiactivosScreen.kt` |
| Señalización | `app/src/main/java/com/oscar/consultareat/ui/radiactivos/RadiactivosSignage.kt` |
| ViewModel | `app/src/main/java/com/oscar/consultareat/ui/radiactivos/RadiactivosViewModel.kt` |
| Cálculos | `app/src/main/java/com/oscar/consultareat/data/radiactivos/RadiactivosCalculator.kt` |
| Modelos | `app/src/main/java/com/oscar/consultareat/data/radiactivos/RadiactivosModels.kt` |
| Repositorio de radionúclidos | `app/src/main/java/com/oscar/consultareat/data/radiactivos/RadionucleidoRepository.kt` |
| Repositorio de códigos ONU | `app/src/main/java/com/oscar/consultareat/data/radiactivos/RadiactivoOnuRepository.kt` |
| Base de radionúclidos | `app/src/main/assets/adr_radionucleidos_2025_v2.db` |
| Generador de la base | `create_adr_radionucleidos_db.py` |
| Assets de etiquetas | `app/src/main/assets/PlacasEtiquetas/etiqueta-clase-7-*.png` y `.webp` |
| Tests | `app/src/test/java/com/oscar/consultareat/RadiactivosCalculatorTest.kt` y `RadiactivosEtiquetasTest.kt` |

## Flujo de la pantalla

1. **Código ONU**: búsqueda por número o designación entre los códigos de clase 7.
2. **Datos del bulto**: radionúclido, actividad total, masa, estado físico, forma radiactiva, dosis en superficie, dosis a 1 m, TI manual, número de bultos, uso exclusivo, fisión, CSI/ISC y datos LSA/SCO o UF6 cuando proceda.
3. **Cálculo**: el botón `Calcular` evalúa el bulto y muestra el veredicto, la categoría, el TI, el CSI/ISC y las etiquetas.
4. **Remesa**: el botón `Añadir` incorpora el bulto a la remesa y calcula la señalización del vehículo (placa 7D, paneles naranja y etiquetas secundarias).

### Estados del resultado

- `EXCLUIDO`: fuera del ámbito del ADR (ADR 1.7.1.4).
- `EXENTO`: no sujeto al ADR por actividad total o actividad específica.
- `EXCEPTUADO`: bulto exceptuado (UN 2908, 2909, 2910, 2911 o 3507). Lleva marca `RADIOACTIVE`, pero no etiquetas 7A/7B/7C ni placa 7D.
- `REGULADO`: bulto sujeto al ADR. Se calculan categoría, TI, etiquetas y señalización del vehículo.

## Base de radionúclidos

- SQLite: `adr_radionucleidos_2025_v2.db`.
- Generada con `create_adr_radionucleidos_db.py` a partir de la tabla 2.2.7.2.2.1 del ADR 2025.
- Contiene A1/A2 en TBq, límite másico para materias exentas y límite por envío exento.
- Los valores ilimitados se guardan con los flags `a1_ilimitado` y `a2_ilimitado`.
- Incluye correcciones de extracción documentadas en el script (signos menos, variantes y duplicados).

Para regenerarla:

```bash
pip install pdfplumber
python create_adr_radionucleidos_db.py
```

## Reglas de cálculo

- **Exclusión y exención**: ADR 1.7.1.4 y límites de actividad total y actividad específica.
- **Bultos exceptuados**: UN 2908, 2909, 2910, 2911 y 3507, con dosis en superficie ≤ 5 µSv/h y los límites de la tabla 2.2.7.2.4.1.2.
- **Bultos industriales**: IP-1, IP-2 e IP-3 según LSA/BAE y SCO/OCS y la tabla 4.1.9.2.5.
- **Bultos Tipo A, Tipo B(U), Tipo B(M), Tipo C, UF6 y arreglos especiales**: comprobación de límites y condiciones particulares.
- **TI**: se calcula a partir de la dosis a 1 m, redondeando al primer decimal superior; el TI manual prevalece.
- **Categoría**:
  - I-BLANCA: TI ≤ 0,05 y dosis en superficie ≤ 5 µSv/h.
  - II-AMARILLA: TI ≤ 1,0 y dosis en superficie ≤ 500 µSv/h.
  - III-AMARILLA: TI > 1,0 o dosis en superficie > 500 µSv/h.
- **Uso exclusivo**: TI > 10, CSI/ISC > 50, dosis en superficie > 2 mSv/h o suma de la remesa > 50.
- **UN 3507**: se muestra con la salvedad de la disposición especial 369 (clase 6.1 con peligros subsidiarios y sin etiqueta de clase 7).

## Etiquetas y placas

### Etiquetas del bulto

| Etiqueta | Cuándo se usa | Datos que se pintan |
| --- | --- | --- |
| 7A (I-BLANCA) | Categoría I | Contenido y actividad |
| 7B (II-AMARILLA) | Categoría II | Contenido, actividad y TI |
| 7C (III-AMARILLA) | Categoría III | Contenido, actividad y TI |
| 7E (FISIONABLE) | Bulto fisionable | CSI/ISC |

Las etiquetas se colocan en dos lados opuestos del bulto; en contenedores o cisternas se colocan cuatro.

### Placa 7D y paneles del vehículo

- La placa 7D se muestra en el resultado de la remesa cuando corresponde.
- Si la remesa tiene un único número ONU, se pinta `UN xxxx` dentro del rombo, en el hueco situado entre `RADIOACTIVE` y el `7`.
- Si hay varios ONU, se mantiene `RADIOACTIVE` y se listan los códigos en el pie de la placa.
- Los paneles naranja se muestran delante y detrás; en uso exclusivo con un solo ONU se añaden paneles laterales con `70/ONU`.

## Pintado de datos sobre las imágenes

Las etiquetas 7A, 7B, 7C y 7E son imágenes PNG/WEBP de 600 × 600 px (la 7E de 447 × 447 px). Los datos se dibujan como capas de texto superpuestas. Las posiciones se expresan como fracciones del ancho y alto de la etiqueta para que se adapten al tamaño en pantalla.

| Etiqueta | Campo | x | y | ancho | alto |
| --- | --- | --- | --- | --- | --- |
| 7A/7B/7C | Contenido | 0,40 | 0,600 | 0,45 | 0,035 |
| 7A/7B/7C | Actividad | 0,40 | 0,633 | 0,45 | 0,035 |
| 7B/7C | TI | 0,39 | 0,700 | 0,22 | 0,040 |
| 7E | CSI/ISC | 0,347 | 0,582 | 0,302 | 0,080 |
| 7D | UN | 0,20 | 0,695 | 0,60 | 0,050 |

Recomendaciones de mantenimiento:

- Mantener `lineHeight = fontSize` y `softWrap = false` en los textos superpuestos. Un `lineHeight` heredado mayor que la caja provoca que el texto se recorte o no se vea.
- No cubrir la palabra `RADIOACTIVE` de la placa 7D con un fondo blanco: el UN se pinta en el hueco inferior.
- Si se cambia una imagen, volver a medir las líneas de puntos y el recuadro del TI/CSI antes de ajustar las fracciones.

## Datos ausentes y resultados no transportables

- Si no se puede determinar la categoría (faltan dosis en superficie o TI), se muestran las etiquetas 7A, 7B y 7C con guiones y un aviso.
- Si el bulto no es transportable, también se muestran las etiquetas 7A, 7B y 7C con guiones como referencia, junto con un aviso específico.
- Si el bulto es fisionable, se añade la etiqueta 7E con `CSI/ISC: -` cuando falte el dato.
- Los bultos exceptuados y los estados excluido/exento no muestran etiquetas 7A/7B/7C.

La lógica de esta decisión está en `categoriaPendiente()` y `etiquetasBultoParaMostrar()` en `RadiactivosScreen.kt`, y está cubierta por `RadiactivosEtiquetasTest.kt`.

## Verificación

Tests unitarios:

```bash
./gradlew :app:testDebugUnitTest
```

Casos recomendados de verificación manual:

1. UN 2915, Co-60, 1000 MBq, dosis en superficie 1000 µSv/h y dosis a 1 m 10 µSv/h: etiqueta 7C con contenido, actividad y TI; placa 7D con UN 2915.
2. Categoría I: etiqueta 7A con contenido y actividad, sin TI.
3. Sin dosis ni TI: aviso y etiquetas 7A/7B/7C con guiones.
4. Resultado no transportable: aviso y etiquetas 7A/7B/7C con guiones.
5. Bulto fisionable: etiqueta 7E con CSI/ISC en el recuadro.

## Referencias

- ADR 2025, capítulos 1.7, 2.2.7, 4.1.9, 5.1.5, 5.2.2, 5.3.2 y 7.5.11.
- Tabla 2.2.7.2.2.1 del ADR 2025 (radionúclidos).
- Manual de inspección de mercancías peligrosas (MMPP).
