package com.oscar.consultareat.data.geo

import com.oscar.consultareat.data.restricciones.Coordenada
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

object GeoUtils {
    private const val RADIO_TIERRA_M = 6_371_000.0

    fun distanciaMetros(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double {
        val dLat = Math.toRadians(lat2 - lat1)
        val dLon = Math.toRadians(lon2 - lon1)
        val a = sin(dLat / 2) * sin(dLat / 2) +
            cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) *
            sin(dLon / 2) * sin(dLon / 2)
        return 2 * RADIO_TIERRA_M * atan2(sqrt(a), sqrt(1 - a))
    }

    fun distanciaPuntoSegmentoMetros(
        lat: Double,
        lon: Double,
        latA: Double,
        lonA: Double,
        latB: Double,
        lonB: Double
    ): Double {
        val radioMedio = Math.toRadians((latA + latB + lat) / 3.0)
        val escalaX = 111_320.0 * cos(radioMedio)
        val escalaY = 110_540.0

        val px = lon * escalaX
        val py = lat * escalaY
        val ax = lonA * escalaX
        val ay = latA * escalaY
        val bx = lonB * escalaX
        val by = latB * escalaY

        val dx = bx - ax
        val dy = by - ay
        val longitudCuadrado = dx * dx + dy * dy
        if (longitudCuadrado <= 0.0) {
            return distanciaMetros(lat, lon, latA, lonA)
        }
        val t = (((px - ax) * dx + (py - ay) * dy) / longitudCuadrado).coerceIn(0.0, 1.0)
        val cercanoX = ax + t * dx
        val cercanoY = ay + t * dy
        val deltaX = px - cercanoX
        val deltaY = py - cercanoY
        return sqrt(deltaX * deltaX + deltaY * deltaY)
    }

    fun puntoEnPoligono(lat: Double, lon: Double, poligono: List<Coordenada>): Boolean {
        if (poligono.size < 3) return false
        var dentro = false
        var j = poligono.lastIndex
        for (i in poligono.indices) {
            val pi = poligono[i]
            val pj = poligono[j]
            if (puntoEnSegmento(lat, lon, pi.lat, pi.lon, pj.lat, pj.lon)) return true
            val intersecta = ((pi.lat > lat) != (pj.lat > lat)) &&
                (lon < (pj.lon - pi.lon) * (lat - pi.lat) / (pj.lat - pi.lat) + pi.lon)
            if (intersecta) dentro = !dentro
            j = i
        }
        return dentro
    }

    fun distanciaAPoligonoMetros(lat: Double, lon: Double, poligono: List<Coordenada>): Double {
        if (poligono.isEmpty()) return Double.MAX_VALUE
        var minimo = Double.MAX_VALUE
        var anterior = poligono.last()
        for (actual in poligono) {
            minimo = minOf(
                minimo,
                distanciaPuntoSegmentoMetros(lat, lon, anterior.lat, anterior.lon, actual.lat, actual.lon)
            )
            anterior = actual
        }
        return minimo
    }

    fun gradosARadianes(grados: Double): Double = grados * PI / 180.0

    /** Centroide ponderado por área; si el área es casi nula, media de vértices. */
    fun centroidePoligono(poligono: List<Coordenada>): Coordenada? {
        if (poligono.isEmpty()) return null
        var area2 = 0.0
        var cx = 0.0
        var cy = 0.0
        var j = poligono.lastIndex
        for (i in poligono.indices) {
            val pi = poligono[i]
            val pj = poligono[j]
            val cruz = pj.lon * pi.lat - pi.lon * pj.lat
            area2 += cruz
            cx += (pj.lon + pi.lon) * cruz
            cy += (pj.lat + pi.lat) * cruz
            j = i
        }
        if (kotlin.math.abs(area2) < 1e-12) {
            return Coordenada(
                lat = poligono.sumOf { it.lat } / poligono.size,
                lon = poligono.sumOf { it.lon } / poligono.size
            )
        }
        return Coordenada(lat = cy / (3 * area2), lon = cx / (3 * area2))
    }

    private fun puntoEnSegmento(
        lat: Double,
        lon: Double,
        latA: Double,
        lonA: Double,
        latB: Double,
        lonB: Double
    ): Boolean {
        val producto = (lon - lonA) * (latB - latA) - (lat - latA) * (lonB - lonA)
        if (kotlin.math.abs(producto) > 1e-9) return false
        val dentroLat = lat >= minOf(latA, latB) - 1e-9 && lat <= maxOf(latA, latB) + 1e-9
        val dentroLon = lon >= minOf(lonA, lonB) - 1e-9 && lon <= maxOf(lonA, lonB) + 1e-9
        return dentroLat && dentroLon
    }
}
