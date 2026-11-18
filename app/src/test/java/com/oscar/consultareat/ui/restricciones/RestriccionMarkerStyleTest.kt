package com.oscar.consultareat.ui.restricciones

import com.oscar.consultareat.data.restricciones.OrigenRestriccion
import com.oscar.consultareat.data.restricciones.TipoRestriccion
import org.junit.Assert.assertEquals
import org.junit.Test

class RestriccionMarkerStyleTest {

    @Test
    fun `zbe usa escudo verde centrado`() {
        val estilo = estiloMarcador(TipoRestriccion.ACCESO, OrigenRestriccion.ZBE, null, null, false)
        assertEquals(EstiloMarcador(IconoMarcador.SHIELD_RADAR, ColorMarcador.VERDE, AnclajeMarcador.CENTRO), estilo)
    }

    @Test
    fun `accidente y averia usan car_crash rojo`() {
        val accidente = estiloMarcador(TipoRestriccion.ACCIDENTE, OrigenRestriccion.DGT, null, null, false)
        val averia = estiloMarcador(TipoRestriccion.AVERIA, OrigenRestriccion.DGT, null, null, false)
        assertEquals(IconoMarcador.CAR_CRASH, accidente.icono)
        assertEquals(ColorMarcador.ROJO, accidente.color)
        assertEquals(IconoMarcador.CAR_CRASH, averia.icono)
    }

    @Test
    fun `acceso generico punto usa location_on y tramo pin_drop`() {
        val punto = estiloMarcador(TipoRestriccion.ACCESO, OrigenRestriccion.DGT, "Autorización complementaria", null, false)
        val tramo = estiloMarcador(TipoRestriccion.ACCESO, OrigenRestriccion.DGT, "Autorización complementaria", null, true)
        assertEquals(IconoMarcador.LOCATION_ON, punto.icono)
        assertEquals(AnclajeMarcador.BASE, punto.anclaje)
        assertEquals(IconoMarcador.PIN_DROP, tramo.icono)
    }

    @Test
    fun `subtipos ADR eventos y reversible tienen icono propio`() {
        assertEquals(IconoMarcador.DANGEROUS,
            estiloMarcador(TipoRestriccion.ACCESO, OrigenRestriccion.DGT, "Mercancías peligrosas ADR", null, false).icono)
        assertEquals(IconoMarcador.EVENT,
            estiloMarcador(TipoRestriccion.OTRO, OrigenRestriccion.DGT, "Eventos y pruebas deportivas", null, false).icono)
        assertEquals(IconoMarcador.SWAP_HORIZ,
            estiloMarcador(TipoRestriccion.OTRO, OrigenRestriccion.DGT, "Carril reversible", null, false).icono)
    }

    @Test
    fun `vehiculos mayores de 7500 kg usan bascula`() {
        val estilo = estiloMarcador(TipoRestriccion.ACCESO, OrigenRestriccion.DGT, "Vehículos > 7.500 kg", null, false)
        assertEquals(IconoMarcador.SCALE, estilo.icono)
    }

    @Test
    fun `tipos concretos usan su icono sin importar la geometria`() {
        assertEquals(IconoMarcador.CONSTRUCTION,
            estiloMarcador(TipoRestriccion.OBRA, OrigenRestriccion.DGT, null, null, false).icono)
        assertEquals(IconoMarcador.HEIGHT,
            estiloMarcador(TipoRestriccion.ALTURA, OrigenRestriccion.DGT, null, null, true).icono)
        assertEquals(IconoMarcador.BLOCK,
            estiloMarcador(TipoRestriccion.CORTE, OrigenRestriccion.DGT, null, null, false).icono)
    }

    @Test
    fun `otro generico usa warning`() {
        val estilo = estiloMarcador(TipoRestriccion.OTRO, OrigenRestriccion.DGT, null, null, false)
        assertEquals(IconoMarcador.WARNING, estilo.icono)
    }
}
