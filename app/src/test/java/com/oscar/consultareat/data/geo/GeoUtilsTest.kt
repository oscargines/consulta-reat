package com.oscar.consultareat.data.geo

import com.oscar.consultareat.data.restricciones.Coordenada
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class GeoUtilsTest {

    @Test
    fun `distancia entre dos grados de latitud`() {
        val distancia = GeoUtils.distanciaMetros(40.0, -3.0, 41.0, -3.0)

        assertTrue(distancia in 110_000.0..112_000.0)
    }

    @Test
    fun `punto dentro y fuera de poligono`() {
        val poligono = listOf(
            Coordenada(40.0, -3.0),
            Coordenada(40.0, -2.9),
            Coordenada(40.1, -2.9),
            Coordenada(40.1, -3.0)
        )

        assertTrue(GeoUtils.puntoEnPoligono(40.05, -2.95, poligono))
        assertFalse(GeoUtils.puntoEnPoligono(40.2, -2.95, poligono))
    }

    @Test
    fun `distancia a segmento usa proyeccion y extremos`() {
        val sobreSegmento = GeoUtils.distanciaPuntoSegmentoMetros(
            40.005, -3.0,
            40.0, -3.0,
            40.01, -3.0
        )
        val fueraDelSegmento = GeoUtils.distanciaPuntoSegmentoMetros(
            40.02, -3.0,
            40.0, -3.0,
            40.01, -3.0
        )

        assertTrue(sobreSegmento < 1.0)
        assertTrue(fueraDelSegmento > 1_000.0)
    }

    @Test
    fun `distancia a poligono mide el borde`() {
        val poligono = listOf(
            Coordenada(40.0, -3.0),
            Coordenada(40.0, -2.9),
            Coordenada(40.1, -2.9),
            Coordenada(40.1, -3.0)
        )

        assertTrue(GeoUtils.distanciaAPoligonoMetros(40.05, -2.95, poligono) > 0.0)
        assertTrue(GeoUtils.distanciaAPoligonoMetros(40.2, -2.95, poligono) > 10_000.0)
    }

    @Test
    fun `centroide de cuadrado es su centro`() {
        val cuadrado = listOf(
            Coordenada(40.0, -3.0),
            Coordenada(40.0, -2.0),
            Coordenada(41.0, -2.0),
            Coordenada(41.0, -3.0)
        )

        val centro = GeoUtils.centroidePoligono(cuadrado)!!

        assertEquals(40.5, centro.lat, 1e-9)
        assertEquals(-2.5, centro.lon, 1e-9)
    }

    @Test
    fun `centroide de lista vacia es nulo`() {
        assertNull(GeoUtils.centroidePoligono(emptyList()))
    }
}
