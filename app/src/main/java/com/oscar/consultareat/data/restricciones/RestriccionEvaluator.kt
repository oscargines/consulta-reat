package com.oscar.consultareat.data.restricciones

import com.oscar.consultareat.data.geo.GeoUtils
import java.time.DayOfWeek
import java.time.LocalTime
import java.time.ZonedDateTime

class RestriccionEvaluator(
    private val radioAlertaMetros: Double = 2_000.0,
    private val radioCercaniaMetros: Double = 100_000.0
) {

    fun evaluar(
        restricciones: List<RestriccionCirculacion>,
        lat: Double?,
        lon: Double?,
        provinciaActual: String?,
        ahora: ZonedDateTime = ZonedDateTime.now(),
        festivos: FestivosProvider = FestivosNacionales
    ): ResultadoRestricciones {
        val vigentes = restricciones.filter { estaVigente(it, ahora, festivos) }
        if (lat == null || lon == null) {
            val grupos = agrupar(vigentes, null, null, provinciaActual)
            return ResultadoRestricciones(
                grupos = grupos,
                alertaAdr = alertasAdr(vigentes, provinciaActual, ahora, festivos),
                provinciaActual = provinciaActual,
                total = vigentes.size
            )
        }

        val conDistancia = vigentes.map { it to distanciaA(it, lat, lon) }
        val alerta = conDistancia.filter { (restriccion, distancia) ->
            if (restriccion.origen == OrigenRestriccion.ZBE) {
                restriccion.poligono != null && GeoUtils.puntoEnPoligono(lat, lon, restriccion.poligono)
            } else {
                val umbral = maxOf(radioAlertaMetros, restriccion.radioMetros ?: 0.0)
                distancia != null && distancia <= umbral
            }
        }.sortedWith(
            compareBy<Pair<RestriccionCirculacion, Double?>> { it.first.prioridad }
                .thenBy { it.second ?: Double.MAX_VALUE }
        ).map { it.first }

        val grupos = agrupar(vigentes, lat, lon, provinciaActual)
        return ResultadoRestricciones(
            grupos = grupos,
            alertaActual = alerta,
            alertaAdr = alertasAdr(vigentes, provinciaActual, ahora, festivos),
            dentroDeZbe = alerta.any { it.origen == OrigenRestriccion.ZBE },
            provinciaActual = provinciaActual,
            total = grupos.sumOf { it.restricciones.size }
        )
    }

    fun estaVigente(
        restriccion: RestriccionCirculacion,
        ahora: ZonedDateTime,
        festivos: FestivosProvider = FestivosNacionales
    ): Boolean {
        val instante = ahora.toInstant()
        if (restriccion.fechaInicio != null && instante.isBefore(restriccion.fechaInicio)) return false
        if (restriccion.fechaFin != null && instante.isAfter(restriccion.fechaFin)) return false

        if (restriccion.diasSemana != null &&
            ahora.dayOfWeek !in restriccion.diasSemana
        ) {
            return false
        }

        if (restriccion.horaInicio != null && restriccion.horaFin != null &&
            !enFranja(ahora.toLocalTime(), restriccion.horaInicio, restriccion.horaFin)
        ) {
            return false
        }

        if (!cumpleCalendario(restriccion, ahora, festivos)) return false

        if (restriccion.origen == OrigenRestriccion.ZBE &&
            restriccion.evaluacionAutomatica &&
            restriccion.horarios.isNotEmpty()
        ) {
            val periodo = when (ahora.dayOfWeek) {
                DayOfWeek.MONDAY, DayOfWeek.TUESDAY, DayOfWeek.WEDNESDAY,
                DayOfWeek.THURSDAY, DayOfWeek.FRIDAY -> "L"
                else -> "F"
            }
            val franjas = restriccion.horarios.filter { it.periodo.equals(periodo, true) }
            if (franjas.none { enFranja(ahora.toLocalTime(), it.horaInicio, it.horaFin) }) {
                return false
            }
        }
        return true
    }

    fun distanciaA(restriccion: RestriccionCirculacion, lat: Double, lon: Double): Double? {
        val poligono = restriccion.poligono
        if (poligono != null && poligono.size >= 3) {
            return if (GeoUtils.puntoEnPoligono(lat, lon, poligono)) 0.0
            else GeoUtils.distanciaAPoligonoMetros(lat, lon, poligono)
        }
        return restriccion.distanciaMetros(lat, lon)
    }

    /**
     * Restricciones ADR con alerta activa hoy: calendario, tipo de día y provincia.
     * Sin provincia detectada solo se consideran las de ámbito nacional.
     */
    fun alertasAdr(
        vigentes: List<RestriccionCirculacion>,
        provinciaActual: String?,
        ahora: ZonedDateTime,
        festivos: FestivosProvider = FestivosNacionales
    ): List<RestriccionCirculacion> {
        return vigentes.filter { restriccion ->
            restriccion.alertaAdr &&
                cumpleProvincia(restriccion, provinciaActual) &&
                cumpleCalendario(restriccion, ahora, festivos)
        }
    }

    private fun cumpleProvincia(restriccion: RestriccionCirculacion, provinciaActual: String?): Boolean {
        if (restriccion.provincias.isEmpty()) return true
        if (provinciaActual == null) return false
        return restriccion.provincias.any { it.equals(provinciaActual, ignoreCase = true) }
    }

    private fun cumpleCalendario(
        restriccion: RestriccionCirculacion,
        ahora: ZonedDateTime,
        festivos: FestivosProvider
    ): Boolean {
        val fecha = ahora.toLocalDate()
        if (restriccion.fechas.isNotEmpty() && fecha !in restriccion.fechas) return false
        if (restriccion.meses.isNotEmpty() && fecha.monthValue !in restriccion.meses) return false
        return when (restriccion.tipoDia ?: TipoDiaRestriccion.TODOS) {
            TipoDiaRestriccion.TODOS -> true
            TipoDiaRestriccion.LABORABLE ->
                ahora.dayOfWeek !in setOf(DayOfWeek.SATURDAY, DayOfWeek.SUNDAY) &&
                    !festivos.esFestivo(fecha)
            TipoDiaRestriccion.SABADO -> ahora.dayOfWeek == DayOfWeek.SATURDAY
            TipoDiaRestriccion.DOMINGO_O_FESTIVO ->
                ahora.dayOfWeek == DayOfWeek.SUNDAY || festivos.esFestivo(fecha)
            TipoDiaRestriccion.VISPERA_FESTIVO ->
                ahora.dayOfWeek in setOf(DayOfWeek.WEDNESDAY, DayOfWeek.THURSDAY) &&
                    festivos.esFestivo(fecha.plusDays(1))
        }
    }

    private fun agrupar(
        restricciones: List<RestriccionCirculacion>,
        lat: Double?,
        lon: Double?,
        provinciaActual: String?
    ): List<GrupoProvincia> {
        val conDistancia = restricciones.map { restriccion ->
            val distancia = if (lat != null && lon != null) distanciaA(restriccion, lat, lon) else null
            restriccion to distancia
        }
        val incluidas = conDistancia.filter { (restriccion, distancia) ->
            when {
                provinciaActual == null -> true
                restriccion.provincia.equals(provinciaActual, ignoreCase = true) -> true
                !restriccion.evaluacionAutomatica &&
                    restriccion.poligono == null &&
                    restriccion.coordenadaInicio == null -> true
                distancia == null -> false
                else -> distancia <= radioCercaniaMetros
            }
        }
        return incluidas
            .groupBy { it.first.provincia ?: "Sin provincia" }
            .map { (provincia, lista) ->
                GrupoProvincia(
                    provincia = provincia,
                    restricciones = lista.sortedWith(
                        compareBy<Pair<RestriccionCirculacion, Double?>> { it.first.prioridad }
                            .thenBy { it.second ?: Double.MAX_VALUE }
                            .thenBy { it.first.carretera.orEmpty() }
                    ).map { it.first }
                )
            }
            .sortedWith(
                compareBy<GrupoProvincia> {
                    if (it.provincia.equals(provinciaActual, ignoreCase = true)) 0 else 1
                }.thenBy { it.provincia }
            )
    }

    private fun enFranja(ahora: LocalTime, inicio: LocalTime, fin: LocalTime): Boolean {
        if (inicio == fin) return true
        return if (inicio.isBefore(fin)) {
            !ahora.isBefore(inicio) && !ahora.isAfter(fin)
        } else {
            !ahora.isBefore(inicio) || !ahora.isAfter(fin)
        }
    }
}
