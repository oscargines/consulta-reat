package com.oscar.consultareat.data.restricciones

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class FestivosRepositoryTest {

    @Test
    fun `conserva el año en curso y los dos anteriores`() {
        assertEquals(2024, anioMinimoConservado(2026))
        assertEquals(2025, anioMinimoConservado(2027))
    }

    @Test
    fun `sin años anteriores el límite sigue siendo un número válido`() {
        // Primer año de uso: no hay filas que borrar y no debe lanzar error.
        assertEquals(2024, anioMinimoConservado(2026))
        assertEquals(2023, anioMinimoConservado(2025))
    }

    @Test
    fun `festivos cargados solo contienen las fechas recibidas`() {
        val provider = FestivosCargados(setOf(LocalDate.of(2027, 1, 6)))

        assertTrue(provider.esFestivo(LocalDate.of(2027, 1, 6)))
        assertFalse(provider.esFestivo(LocalDate.of(2027, 1, 7)))
    }

    @Test
    fun `el respaldo incluye reyes de 2026 y 2027`() {
        assertTrue(FestivosNacionales.esFestivo(LocalDate.of(2026, 1, 6)))
        assertTrue(FestivosNacionales.esFestivo(LocalDate.of(2027, 1, 6)))
        assertEquals(false, FestivosNacionales.esFestivo(LocalDate.of(2027, 1, 7)))
    }
}
