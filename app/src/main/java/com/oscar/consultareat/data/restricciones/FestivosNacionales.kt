package com.oscar.consultareat.data.restricciones

import java.time.LocalDate

/** Fuente de festivos nacionales para evaluar restricciones por tipo de día. */
fun interface FestivosProvider {
    fun esFestivo(fecha: LocalDate): Boolean
}

/**
 * Respaldo en código de festivos nacionales 2026 y 2027, usado si festivos.db no está disponible.
 * La fuente principal es la tabla `festivo` de festivos.db (create_festivos_db.py).
 */
object FestivosNacionales : FestivosProvider {
    private val fechas: Set<LocalDate> = setOf(
        // 2026
        "2026-01-01", "2026-01-06", "2026-04-03", "2026-05-01", "2026-08-15",
        "2026-10-12", "2026-11-01", "2026-12-06", "2026-12-08", "2026-12-25",
        // 2027
        "2027-01-01", "2027-01-06", "2027-03-26", "2027-05-01", "2027-08-15", "2027-10-12",
        "2027-11-01", "2027-12-06", "2027-12-08", "2027-12-25"
    ).map { LocalDate.parse(it) }.toSet()

    override fun esFestivo(fecha: LocalDate): Boolean = fecha in fechas
}

/** Festivos leídos de festivos.db. */
class FestivosCargados(private val fechas: Set<LocalDate>) : FestivosProvider {
    override fun esFestivo(fecha: LocalDate): Boolean = fecha in fechas
}
