package com.oscar.consultareat.data.restricciones

import com.oscar.consultareat.data.geo.GeoUtils
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime

enum class OrigenRestriccion(val etiqueta: String, val prioridad: Int) {
    PROPIA("Base propia", 0),
    ZBE("ZBE", 1),
    DGT("DGT", 2),
    SCT("SCT", 3),
    DT_GV("DT-GV", 4)
}

enum class TipoRestriccion(val etiqueta: String) {
    CORTE("Corte"),
    OBRA("Obra"),
    PESO("Restricción de peso"),
    ANCHURA("Restricción de anchura"),
    ALTURA("Restricción de altura"),
    LONGITUD("Restricción de longitud"),
    ACCESO("Acceso restringido"),
    VELOCIDAD("Limitación de velocidad"),
    ACCIDENTE("Accidente"),
    AVERIA("Avería"),
    OTRO("Otra restricción")
}

enum class TipoVehiculo(val etiqueta: String) {
    TODOS("Todos"),
    CAMION("Camiones"),
    BUS("Autobuses"),
    TURISMO("Turismos"),
    MOTO("Motocicletas"),
    MERCANCIAS("Mercancías"),
    OTRO("Otros")
}

data class Coordenada(
    val lat: Double,
    val lon: Double
)

data class FranjaHoraria(
    val periodo: String,
    val horaInicio: LocalTime,
    val horaFin: LocalTime
)

data class CondicionVehiculo(
    val tipoVehiculo: TipoVehiculo = TipoVehiculo.TODOS,
    val pesoMaxKg: Double? = null,
    val longitudMaxM: Double? = null,
    val anchuraMaxM: Double? = null,
    val alturaMaxM: Double? = null,
    val mercanciasPeligrosas: Boolean? = null,
    val etiquetaAmbiental: String? = null,
    val permitido: Boolean = false
) {
    fun etiqueta(): String {
        val partes = buildList {
            add(tipoVehiculo.etiqueta)
            pesoMaxKg?.let { add("> ${formatear(it / 1000.0)} t") }
            longitudMaxM?.let { add("longitud > ${formatear(it)} m") }
            anchuraMaxM?.let { add("anchura > ${formatear(it)} m") }
            alturaMaxM?.let { add("altura > ${formatear(it)} m") }
            if (mercanciasPeligrosas == true) add("mercancías peligrosas")
            etiquetaAmbiental?.let { add("etiqueta $it") }
        }
        return partes.joinToString(" · ")
    }

    private fun formatear(valor: Double): String =
        if (valor == valor.toLong().toDouble()) valor.toLong().toString()
        else String.format(java.util.Locale.US, "%.2f", valor).trimEnd('0').trimEnd('.')
}

data class RestriccionCirculacion(
    val id: String,
    val origenId: String,
    val origen: OrigenRestriccion,
    val tipo: TipoRestriccion,
    val subtipo: String? = null,
    val descripcion: String? = null,
    val provincia: String? = null,
    val municipio: String? = null,
    val carretera: String? = null,
    val sentido: String? = null,
    val kmInicio: Double? = null,
    val kmFin: Double? = null,
    val latInicio: Double? = null,
    val lonInicio: Double? = null,
    val latFin: Double? = null,
    val lonFin: Double? = null,
    val radioMetros: Double? = null,
    val poligono: List<Coordenada>? = null,
    val accesoCiudad: String? = null,
    val fechaInicio: Instant? = null,
    val fechaFin: Instant? = null,
    val diasSemana: Set<DayOfWeek>? = null,
    val horaInicio: LocalTime? = null,
    val horaFin: LocalTime? = null,
    val vehiculos: List<CondicionVehiculo> = emptyList(),
    val etiquetasPermitidas: Set<String> = emptySet(),
    val etiquetasProhibidas: Set<String> = emptySet(),
    val horarios: List<FranjaHoraria> = emptyList(),
    val evaluacionAutomatica: Boolean = true,
    val condicionesTexto: String? = null,
    val estado: String? = null,
    val actualizadoEn: Instant? = null,
    val urlFuente: String? = null,
    val provincias: Set<String> = emptySet(),
    val fechas: Set<LocalDate> = emptySet(),
    val meses: Set<Int> = emptySet(),
    val tipoDia: TipoDiaRestriccion? = null,
    val alertaAdr: Boolean = false
) {
    val prioridad: Int
        get() = origen.prioridad

    val coordenadaInicio: Coordenada?
        get() = if (latInicio != null && lonInicio != null) Coordenada(latInicio, lonInicio) else null

    val coordenadaFin: Coordenada?
        get() = if (latFin != null && lonFin != null) Coordenada(latFin, lonFin) else null

    fun coordenadas(): List<Coordenada> = listOfNotNull(coordenadaInicio, coordenadaFin)

    fun distanciaMetros(lat: Double, lon: Double): Double? {
        if (poligono != null && poligono.size >= 3) {
            return if (GeoUtils.puntoEnPoligono(lat, lon, poligono)) 0.0 else null
        }
        val inicio = coordenadaInicio ?: return null
        val fin = coordenadaFin
        return if (fin == null) {
            GeoUtils.distanciaMetros(lat, lon, inicio.lat, inicio.lon)
        } else {
            GeoUtils.distanciaPuntoSegmentoMetros(lat, lon, inicio.lat, inicio.lon, fin.lat, fin.lon)
        }
    }

    fun textoVehiculos(): String {
        if (poligono != null) {
            val etiquetas = buildList {
                if (etiquetasPermitidas.isNotEmpty()) add("Permitidas: ${etiquetasPermitidas.joinToString(", ")}")
                if (etiquetasProhibidas.isNotEmpty()) add("Prohibidas: ${etiquetasProhibidas.joinToString(", ")}")
            }
            if (etiquetas.isNotEmpty()) return etiquetas.joinToString(" · ")
        }
        if (vehiculos.isEmpty()) return "Todos los vehículos"
        return vehiculos.joinToString(" · ") { it.etiqueta() }
    }
}

data class GrupoProvincia(
    val provincia: String,
    val restricciones: List<RestriccionCirculacion>
)

enum class TipoDiaRestriccion {
    TODOS,
    LABORABLE,
    SABADO,
    DOMINGO_O_FESTIVO,
    VISPERA_FESTIVO
}

data class ResultadoRestricciones(
    val grupos: List<GrupoProvincia> = emptyList(),
    val alertaActual: List<RestriccionCirculacion> = emptyList(),
    val alertaAdr: List<RestriccionCirculacion> = emptyList(),
    val dentroDeZbe: Boolean = false,
    val provinciaActual: String? = null,
    val total: Int = 0
)
