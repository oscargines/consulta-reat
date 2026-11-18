package com.oscar.consultareat.data.restricciones

import android.database.Cursor
import org.json.JSONObject

class ZbeRepository(
    private val database: ZbeDatabase
) {

    fun disponible(): Boolean = database.disponible()

    fun cargarZbe(): List<RestriccionCirculacion> {
        val db = runCatching { database.leer() }.getOrNull() ?: return emptyList()
        return runCatching {
            val poligonos = cargarPoligonos(db)
            val horarios = cargarHorarios(db)
            val resultado = mutableListOf<RestriccionCirculacion>()
            db.rawQuery("SELECT * FROM zbe", null).use { cursor ->
                while (cursor.moveToNext()) {
                    val id = cursor.texto("id") ?: continue
                    resultado += cursor.aRestriccion(
                        id = id,
                        poligono = poligonos[id].orEmpty(),
                        horarios = horarios[id].orEmpty()
                    )
                }
            }
            resultado
        }.getOrDefault(emptyList())
    }

    fun close() = database.close()

    private fun cargarPoligonos(db: android.database.sqlite.SQLiteDatabase): Map<String, List<Coordenada>> {
        val mapa = mutableMapOf<String, MutableList<Coordenada>>()
        runCatching {
            db.rawQuery(
                "SELECT zbe_id, lat, lon FROM zbe_poligono ORDER BY zbe_id, anillo, orden",
                null
            ).use { cursor ->
                while (cursor.moveToNext()) {
                    val id = cursor.texto("zbe_id") ?: continue
                    val lat = cursor.decimal("lat") ?: continue
                    val lon = cursor.decimal("lon") ?: continue
                    mapa.getOrPut(id) { mutableListOf() }.add(Coordenada(lat, lon))
                }
            }
        }
        return mapa
    }

    private fun cargarHorarios(db: android.database.sqlite.SQLiteDatabase): Map<String, List<FranjaHoraria>> {
        val mapa = mutableMapOf<String, MutableList<FranjaHoraria>>()
        runCatching {
            db.rawQuery(
                "SELECT zbe_id, periodo, hora_inicio, hora_fin FROM zbe_horario ORDER BY zbe_id, periodo",
                null
            ).use { cursor ->
                while (cursor.moveToNext()) {
                    val id = cursor.texto("zbe_id") ?: continue
                    val inicio = parseHoraSeguro(cursor.texto("hora_inicio")) ?: continue
                    val fin = parseHoraSeguro(cursor.texto("hora_fin")) ?: continue
                    mapa.getOrPut(id) { mutableListOf() }.add(
                        FranjaHoraria(
                            periodo = cursor.texto("periodo").orEmpty(),
                            horaInicio = inicio,
                            horaFin = fin
                        )
                    )
                }
            }
        }
        return mapa
    }

    private fun Cursor.aRestriccion(
        id: String,
        poligono: List<Coordenada>,
        horarios: List<FranjaHoraria>
    ): RestriccionCirculacion {
        val condiciones = parseCondiciones(texto("condiciones_json"))
        return RestriccionCirculacion(
            id = "zbe:$id",
            origenId = id,
            origen = OrigenRestriccion.ZBE,
            tipo = TipoRestriccion.ACCESO,
            subtipo = "Zona de Bajas Emisiones",
            descripcion = texto("descripcion"),
            provincia = texto("provincia"),
            municipio = texto("municipio"),
            accesoCiudad = texto("nombre"),
            poligono = poligono.takeIf { it.size >= 3 },
            etiquetasPermitidas = condiciones.permitidas,
            etiquetasProhibidas = condiciones.prohibidas,
            horarios = horarios,
            evaluacionAutomatica = entero("evaluacion_automatica") != 0,
            condicionesTexto = condiciones.texto,
            estado = texto("estado"),
            actualizadoEn = parseInstantSeguro(texto("actualizado_en")),
            urlFuente = texto("url")
        )
    }

    private fun parseCondiciones(texto: String?): CondicionesZbe {
        if (texto.isNullOrBlank()) return CondicionesZbe()
        return runCatching {
            val json = JSONObject(texto)
            CondicionesZbe(
                permitidas = json.optJSONArray("permitidas").toStringSet(),
                prohibidas = json.optJSONArray("prohibidas").toStringSet(),
                texto = json.optString("texto").takeIf { it.isNotBlank() }
            )
        }.getOrDefault(CondicionesZbe())
    }

    private fun org.json.JSONArray?.toStringSet(): Set<String> {
        if (this == null) return emptySet()
        return buildSet {
            for (i in 0 until length()) {
                optString(i).takeIf { it.isNotBlank() }?.let { add(it) }
            }
        }
    }

    private data class CondicionesZbe(
        val permitidas: Set<String> = emptySet(),
        val prohibidas: Set<String> = emptySet(),
        val texto: String? = null
    )
}
