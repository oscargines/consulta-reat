package com.oscar.consultareat.data.restricciones

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime

class RestriccionEvaluatorTest {

    private val evaluador = RestriccionEvaluator()
    private val lunes10 = ZonedDateTime.of(2026, 11, 16, 10, 0, 0, 0, ZONA)

    @Test
    fun `zbe dentro del poligono genera alerta y marca dentro de zbe`() {
        val resultado = evaluador.evaluar(
            restricciones = listOf(zbe(horarios = listOf(FranjaHoraria("L", LocalTime.of(7, 0), LocalTime.of(20, 0))))),
            lat = 40.0,
            lon = -3.0,
            provinciaActual = "Madrid",
            ahora = lunes10
        )

        assertTrue(resultado.dentroDeZbe)
        assertEquals(1, resultado.alertaActual.size)
        assertEquals(OrigenRestriccion.ZBE, resultado.alertaActual.single().origen)
        assertEquals("Madrid", resultado.grupos.single().provincia)
    }

    @Test
    fun `zbe fuera de horario no esta vigente`() {
        val restriccion = zbe(
            horarios = listOf(FranjaHoraria("L", LocalTime.of(7, 0), LocalTime.of(20, 0)))
        )

        assertTrue(evaluador.estaVigente(restriccion, lunes10))
        assertFalse(evaluador.estaVigente(restriccion, lunes10.withHour(21)))
        assertFalse(evaluador.estaVigente(restriccion, lunes10.plusDays(5)))
    }

    @Test
    fun `horario nocturno cruza medianoche`() {
        val restriccion = zbe(
            horarios = listOf(FranjaHoraria("L", LocalTime.of(22, 0), LocalTime.of(2, 0)))
        )

        assertTrue(evaluador.estaVigente(restriccion, lunes10.withHour(23)))
        assertTrue(evaluador.estaVigente(restriccion, lunes10.withHour(1)))
        assertFalse(evaluador.estaVigente(restriccion, lunes10.withHour(3)))
    }

    @Test
    fun `dgt a menos de dos kilometros genera alerta`() {
        val dgt = RestriccionCirculacion(
            id = "dgt:1",
            origenId = "1",
            origen = OrigenRestriccion.DGT,
            tipo = TipoRestriccion.CORTE,
            provincia = "Madrid",
            carretera = "M-30",
            latInicio = 40.0,
            lonInicio = -3.0,
            latFin = 40.01,
            lonFin = -3.0
        )

        val resultado = evaluador.evaluar(listOf(dgt), 40.005, -3.0001, "Madrid", lunes10)

        assertEquals(1, resultado.alertaActual.size)
        assertFalse(resultado.dentroDeZbe)
    }

    @Test
    fun `radio propio amplia el umbral de alerta`() {
        val restriccion = dgt("propia:1", "Madrid", 40.03, -3.0).copy(
            origen = OrigenRestriccion.PROPIA,
            radioMetros = 5_000.0
        )

        val resultado = evaluador.evaluar(listOf(restriccion), 40.0, -3.0, "Madrid", lunes10)

        assertEquals(1, resultado.alertaActual.size)
    }

    @Test
    fun `agrupa provincia actual y cercanas y descarta lejanas`() {
        val madrid = dgt("dgt:madrid", "Madrid", 40.0, -3.0)
        val toledo = dgt("dgt:toledo", "Toledo", 39.86, -4.02)
        val barcelona = dgt("dgt:barcelona", "Barcelona", 41.38, 2.17)

        val resultado = evaluador.evaluar(
            listOf(madrid, toledo, barcelona),
            40.0,
            -3.0,
            "Madrid",
            lunes10
        )

        assertEquals(listOf("Madrid", "Toledo"), resultado.grupos.map { it.provincia })
        assertEquals(2, resultado.total)
    }

    @Test
    fun `restriccion informativa sin geometria se muestra pero no alerta`() {
        val informativa = RestriccionCirculacion(
            id = "dgt2026:1",
            origenId = "1",
            origen = OrigenRestriccion.PROPIA,
            tipo = TipoRestriccion.ACCESO,
            carretera = "TODAS",
            evaluacionAutomatica = false,
            condicionesTexto = "Periodo: calendario DGT 2026"
        )

        val resultado = evaluador.evaluar(listOf(informativa), 40.0, -3.0, "Madrid", lunes10)

        assertEquals(1, resultado.grupos.size)
        assertEquals("Sin provincia", resultado.grupos.single().provincia)
        assertEquals(1, resultado.total)
        assertTrue(resultado.alertaActual.isEmpty())
    }

    @Test
    fun `restriccion caducada no se incluye`() {
        val caducada = dgt("dgt:caducada", "Madrid", 40.0, -3.0).copy(
            fechaInicio = lunes10.minusDays(2).toInstant(),
            fechaFin = lunes10.minusDays(1).toInstant()
        )

        val resultado = evaluador.evaluar(listOf(caducada), 40.0, -3.0, "Madrid", lunes10)

        assertTrue(resultado.grupos.isEmpty())
        assertEquals(0, resultado.total)
    }

    @Test
    fun `adr de domingo o festivo solo alerta en esos dias`() {
        val domingoOFestivo = adr(tipoDia = TipoDiaRestriccion.DOMINGO_O_FESTIVO)
        val domingo = ZonedDateTime.of(2026, 11, 22, 10, 0, 0, 0, ZONA)
        val festivo = ZonedDateTime.of(2026, 12, 25, 10, 0, 0, 0, ZONA)

        assertTrue(evaluador.alertasAdr(listOf(domingoOFestivo), null, domingo).isNotEmpty())
        assertTrue(evaluador.alertasAdr(listOf(domingoOFestivo), null, festivo).isNotEmpty())
        assertTrue(evaluador.alertasAdr(listOf(domingoOFestivo), null, lunes10).isEmpty())
    }

    @Test
    fun `adr laborable excluye festivos nacionales`() {
        val laborable = adr(tipoDia = TipoDiaRestriccion.LABORABLE, provincias = setOf("Madrid"))
        val martesFestivo = ZonedDateTime.of(2026, 12, 8, 8, 0, 0, 0, ZONA)
        val lunesNormal = ZonedDateTime.of(2026, 11, 16, 8, 0, 0, 0, ZONA)

        assertTrue(evaluador.alertasAdr(listOf(laborable), "Madrid", lunesNormal).isNotEmpty())
        assertTrue(evaluador.alertasAdr(listOf(laborable), "Madrid", martesFestivo).isEmpty())
    }

    @Test
    fun `festivos nacionales de 2027 cuentan como festivo`() {
        val laborable = adr(tipoDia = TipoDiaRestriccion.LABORABLE, provincias = setOf("Madrid"))
        val lunes1Nov2027 = ZonedDateTime.of(2027, 11, 1, 8, 0, 0, 0, ZONA)
        val lunes8Nov2027 = ZonedDateTime.of(2027, 11, 8, 8, 0, 0, 0, ZONA)

        assertTrue(evaluador.alertasAdr(listOf(laborable), "Madrid", lunes8Nov2027).isNotEmpty())
        assertTrue(evaluador.alertasAdr(listOf(laborable), "Madrid", lunes1Nov2027).isEmpty())
    }

    @Test
    fun `festivos inyectados desde la base sustituyen al respaldo`() {
        val laborable = adr(tipoDia = TipoDiaRestriccion.LABORABLE)
        val martesMarcadoComoFestivo = FestivosProvider { it == LocalDate.of(2026, 11, 17) }

        assertTrue(evaluador.alertasAdr(listOf(laborable), null, lunes10.plusDays(1)).isNotEmpty())
        assertTrue(
            evaluador.alertasAdr(listOf(laborable), null, lunes10.plusDays(1), martesMarcadoComoFestivo).isEmpty()
        )
    }

    @Test
    fun `reyes de 2027 es festivo nacional en el respaldo`() {
        val laborable = adr(tipoDia = TipoDiaRestriccion.LABORABLE)
        val miercoles6Ene2027 = ZonedDateTime.of(2027, 1, 6, 8, 0, 0, 0, ZONA)

        assertTrue(evaluador.alertasAdr(listOf(laborable), null, miercoles6Ene2027).isEmpty())
    }

    @Test
    fun `adr por provincia sin provincia detectada solo afecta a ambito nacional`() {
        val madrid = adr(tipoDia = TipoDiaRestriccion.TODOS, provincias = setOf("Madrid"))
        val nacional = adr(tipoDia = TipoDiaRestriccion.TODOS)

        assertTrue(evaluador.alertasAdr(listOf(madrid), null, lunes10).isEmpty())
        assertEquals(listOf(nacional), evaluador.alertasAdr(listOf(nacional), null, lunes10))
        assertTrue(evaluador.alertasAdr(listOf(madrid), "Barcelona", lunes10).isEmpty())
        assertEquals(1, evaluador.alertasAdr(listOf(madrid), "Madrid", lunes10).size)
    }

    @Test
    fun `adr con alerta desactivada no dispara modal`() {
        val sinModal = adr(tipoDia = TipoDiaRestriccion.TODOS).copy(alertaAdr = false)

        assertTrue(evaluador.alertasAdr(listOf(sinModal), null, lunes10).isEmpty())
    }

    @Test
    fun `adr por meses solo aplica en los meses indicados`() {
        val sabadosNovDic = adr(tipoDia = TipoDiaRestriccion.SABADO).copy(meses = setOf(11, 12))
        val sabadoNovIn = ZonedDateTime.of(2026, 11, 21, 10, 0, 0, 0, ZONA)
        val sabadoJulio = ZonedDateTime.of(2026, 7, 4, 10, 0, 0, 0, ZONA)

        assertTrue(evaluador.alertasAdr(listOf(sabadosNovDic), null, sabadoNovIn).isNotEmpty())
        assertTrue(evaluador.alertasAdr(listOf(sabadosNovDic), null, sabadoJulio).isEmpty())
    }

    private fun adr(
        tipoDia: TipoDiaRestriccion,
        provincias: Set<String> = emptySet()
    ) = RestriccionCirculacion(
        id = "propia:adr",
        origenId = "adr",
        origen = OrigenRestriccion.PROPIA,
        tipo = TipoRestriccion.ACCESO,
        subtipo = "Mercancías peligrosas ADR",
        provincias = provincias,
        tipoDia = tipoDia,
        alertaAdr = true
    )

    private fun zbe(horarios: List<FranjaHoraria>) = RestriccionCirculacion(
        id = "zbe:1",
        origenId = "1",
        origen = OrigenRestriccion.ZBE,
        tipo = TipoRestriccion.ACCESO,
        provincia = "Madrid",
        municipio = "Madrid",
        poligono = listOf(
            Coordenada(39.99, -3.01),
            Coordenada(39.99, -2.99),
            Coordenada(40.01, -2.99),
            Coordenada(40.01, -3.01)
        ),
        diasSemana = setOf(DayOfWeek.MONDAY, DayOfWeek.TUESDAY, DayOfWeek.WEDNESDAY, DayOfWeek.THURSDAY, DayOfWeek.FRIDAY),
        etiquetasPermitidas = setOf("B", "C", "ECO", "0"),
        horarios = horarios
    )

    private fun dgt(id: String, provincia: String, lat: Double, lon: Double) = RestriccionCirculacion(
        id = id,
        origenId = id.substringAfter(':'),
        origen = OrigenRestriccion.DGT,
        tipo = TipoRestriccion.OBRA,
        provincia = provincia,
        latInicio = lat,
        lonInicio = lon
    )

    private companion object {
        val ZONA: ZoneId = ZoneId.of("Europe/Madrid")
    }
}
