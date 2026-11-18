package com.oscar.consultareat.data.restricciones

import android.database.Cursor
import org.json.JSONArray
import java.time.LocalDate

class RestriccionesRepository(
    private val database: RestriccionesDatabase
) {

    fun disponible(): Boolean = database.disponible()

    fun cargarPropias(): List<RestriccionCirculacion> {
        val db = runCatching { database.leer() }.getOrNull() ?: return emptyList()
        return runCatching {
            val vehiculos = cargarVehiculos(db)
            val resultado = mutableListOf<RestriccionCirculacion>()
            db.rawQuery("SELECT * FROM restriccion", null).use { cursor ->
                while (cursor.moveToNext()) {
                    val id = cursor.texto("id") ?: continue
                    resultado += cursor.aRestriccion(id, vehiculos[id].orEmpty())
                }
            }
            resultado
        }.getOrDefault(emptyList())
    }

    fun close() = database.close()

    private fun cargarVehiculos(db: android.database.sqlite.SQLiteDatabase): Map<String, List<CondicionVehiculo>> {
        val mapa = mutableMapOf<String, MutableList<CondicionVehiculo>>()
        runCatching {
            db.rawQuery("SELECT * FROM restriccion_vehiculo", null).use { cursor ->
                while (cursor.moveToNext()) {
                    val restriccionId = cursor.texto("restriccion_id") ?: continue
                    mapa.getOrPut(restriccionId) { mutableListOf() }.add(
                        CondicionVehiculo(
                            tipoVehiculo = tipoVehiculo(cursor.texto("tipo_vehiculo")),
                            pesoMaxKg = cursor.decimal("peso_max_kg"),
                            longitudMaxM = cursor.decimal("longitud_max_m"),
                            anchuraMaxM = cursor.decimal("anchura_max_m"),
                            alturaMaxM = cursor.decimal("altura_max_m"),
                            mercanciasPeligrosas = cursor.entero("mercancias_peligrosas")?.let { it == 1 },
                            etiquetaAmbiental = cursor.texto("etiqueta_ambiental"),
                            permitido = cursor.entero("permitido") == 1
                        )
                    )
                }
            }
        }
        return mapa
    }

    private fun Cursor.aRestriccion(
        id: String,
        vehiculos: List<CondicionVehiculo>
    ): RestriccionCirculacion {
        val tipoTexto = texto("tipo")
        val tipo = TipoRestriccion.entries.firstOrNull {
            it.name.equals(tipoTexto, true) || it.etiqueta.equals(tipoTexto, true)
        } ?: TipoRestriccion.OTRO
        val acceso = texto("acceso_ciudad")
        return RestriccionCirculacion(
            id = "propia:$id",
            origenId = id,
            origen = OrigenRestriccion.PROPIA,
            tipo = tipo,
            subtipo = texto("subtipo"),
            descripcion = texto("descripcion"),
            provincia = texto("provincia"),
            municipio = texto("municipio"),
            carretera = texto("carretera"),
            sentido = texto("sentido"),
            kmInicio = decimal("km_inicio"),
            kmFin = decimal("km_fin"),
            latInicio = decimal("lat_inicio"),
            lonInicio = decimal("lon_inicio"),
            latFin = decimal("lat_fin"),
            lonFin = decimal("lon_fin"),
            radioMetros = decimal("radio_metros"),
            poligono = parsePoligono(texto("poligono") ?: texto("poligono_json")),
            accesoCiudad = acceso,
            fechaInicio = parseInstantSeguro(texto("fecha_inicio")),
            fechaFin = parseInstantSeguro(texto("fecha_fin")),
            diasSemana = parseDiasSemana(texto("dias_semana")),
            horaInicio = parseHoraSeguro(texto("hora_inicio")),
            horaFin = parseHoraSeguro(texto("hora_fin")),
            vehiculos = vehiculos,
            etiquetasPermitidas = parseEtiquetas(texto("etiquetas_permitidas")),
            etiquetasProhibidas = parseEtiquetas(texto("etiquetas_prohibidas")),
            evaluacionAutomatica = entero("evaluacion_automatica") != 0,
            condicionesTexto = texto("condiciones_texto"),
            estado = texto("estado"),
            actualizadoEn = parseInstantSeguro(texto("actualizado_en")),
            urlFuente = texto("url_fuente"),
            provincias = parseProvincias(texto("provincias")),
            fechas = parseFechas(texto("fechas")),
            meses = parseMeses(texto("meses")),
            tipoDia = texto("tipo_dia")?.let { valor ->
                TipoDiaRestriccion.entries.firstOrNull { it.name == valor }
            },
            alertaAdr = entero("alerta_adr") == 1
        )
    }

    private fun parseProvincias(texto: String?): Set<String> {
        if (texto.isNullOrBlank()) return emptySet()
        return runCatching {
            val array = JSONArray(texto)
            (0 until array.length()).map { array.getString(it) }.toSet()
        }.getOrDefault(emptySet())
    }

    private fun parseFechas(texto: String?): Set<LocalDate> {
        if (texto.isNullOrBlank()) return emptySet()
        return texto.split(',')
            .mapNotNull { runCatching { LocalDate.parse(it.trim()) }.getOrNull() }
            .toSet()
    }

    private fun parseMeses(texto: String?): Set<Int> {
        if (texto.isNullOrBlank()) return emptySet()
        return texto.split(',').mapNotNull { it.trim().toIntOrNull() }.filter { it in 1..12 }.toSet()
    }

    private fun tipoVehiculo(valor: String?): TipoVehiculo {
        val texto = valor?.trim()?.lowercase().orEmpty()
        return when {
            texto.startsWith("camion") || texto.contains("truck") || texto.contains("lorry") ->
                TipoVehiculo.CAMION
            texto.contains("bus") || texto.contains("autobus") -> TipoVehiculo.BUS
            texto.contains("turismo") || texto.contains("coche") || texto.contains("car") ->
                TipoVehiculo.TURISMO
            texto.contains("moto") -> TipoVehiculo.MOTO
            texto.contains("mercancia") || texto.contains("goods") -> TipoVehiculo.MERCANCIAS
            texto.isBlank() || texto.contains("todo") || texto.contains("all") -> TipoVehiculo.TODOS
            else -> TipoVehiculo.OTRO
        }
    }

    private fun parseEtiquetas(texto: String?): Set<String> {
        if (texto.isNullOrBlank()) return emptySet()
        return texto.split(',', ';', '|')
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .toSet()
    }

    private fun parsePoligono(texto: String?): List<Coordenada>? {
        if (texto.isNullOrBlank()) return null
        return runCatching {
            val array = JSONArray(texto)
            buildList {
                for (i in 0 until array.length()) {
                    val item = array.optJSONObject(i)
                    if (item != null) {
                        add(Coordenada(item.getDouble("lat"), item.getDouble("lon")))
                    } else {
                        val par = array.getJSONArray(i)
                        add(Coordenada(par.getDouble(0), par.getDouble(1)))
                    }
                }
            }.takeIf { it.size >= 3 }
        }.getOrNull()
    }

}
