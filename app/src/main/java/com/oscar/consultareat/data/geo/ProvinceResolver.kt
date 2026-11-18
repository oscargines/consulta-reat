package com.oscar.consultareat.data.geo

import android.content.Context
import android.location.Geocoder
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.text.Normalizer
import java.util.Locale

data class ProvinciaCentroide(
    val nombre: String,
    val lat: Double,
    val lon: Double
)

class ProvinceResolver(private val context: Context) {

    private val provincias: List<ProvinciaCentroide> by lazy { cargarProvincias() }
    private val provinciasNormalizadas: List<Pair<ProvinciaCentroide, String>> by lazy {
        provincias.map { it to normalizar(it.nombre) }
    }

    suspend fun resolver(lat: Double, lon: Double): String? = withContext(Dispatchers.IO) {
        provinciaDesdeGeocoder(lat, lon) ?: provinciaPorCentroide(lat, lon)
    }

    fun provinciaPorCentroide(lat: Double, lon: Double): String? {
        return provincias.minByOrNull { GeoUtils.distanciaMetros(lat, lon, it.lat, it.lon) }?.nombre
    }

    fun normalizar(nombre: String?): String {
        val base = Normalizer.normalize(nombre.orEmpty(), Normalizer.Form.NFD)
            .replace(DIACRITICOS, "")
            .lowercase(Locale.ROOT)
            .trim()
        return when {
            base.contains("valencia") || base.contains("valencia/") -> "valencia"
            base.contains("alicante") || base.contains("alacant") -> "alicante"
            base.contains("castellon") || base.contains("castello") -> "castellon"
            base.contains("alava") || base.contains("araba") -> "alava"
            base.contains("gipuzkoa") || base.contains("guipuzcoa") -> "guipuzcoa"
            base.contains("bizkaia") || base.contains("vizcaya") -> "vizcaya"
            base.contains("illes balears") || base.contains("islas baleares") ||
                base.contains("baleares") -> "illes balears"
            base == "la coruna" || base == "coruna" || base == "a coruna" -> "a coruna"
            base == "ourense" || base == "orense" -> "ourense"
            base.contains("tenerife") -> "santa cruz de tenerife"
            base.contains("las palmas") || base.contains("gran canaria") -> "las palmas"
            base.contains("asturias") -> "asturias"
            base.contains("madrid") -> "madrid"
            base.contains("murcia") -> "murcia"
            base.contains("navarra") -> "navarra"
            base.contains("rioja") -> "la rioja"
            else -> base
        }
    }

    fun provinciaCanonica(nombre: String?): String? {
        val normalizado = normalizar(nombre)
        if (normalizado.isBlank()) return null
        return provinciasNormalizadas.firstOrNull { it.second == normalizado }?.first?.nombre
            ?: provinciasNormalizadas.firstOrNull {
                it.second.contains(normalizado) || normalizado.contains(it.second)
            }?.first?.nombre
    }

    @Suppress("DEPRECATION")
    private fun provinciaDesdeGeocoder(lat: Double, lon: Double): String? {
        if (!Geocoder.isPresent()) return null
        return runCatching {
            val geocoder = Geocoder(context, Locale.forLanguageTag("es-ES"))
            val direcciones = geocoder.getFromLocation(lat, lon, 1).orEmpty()
            val direccion = direcciones.firstOrNull() ?: return null
            val candidatos = listOfNotNull(
                direccion.subAdminArea,
                direccion.adminArea,
                direccion.locality,
                direccion.subLocality
            )
            candidatos.firstNotNullOfOrNull { provinciaCanonica(it) }
        }.getOrNull()
    }

    private companion object {
        val DIACRITICOS = "\\p{Mn}".toRegex()
    }

    private fun cargarProvincias(): List<ProvinciaCentroide> {
        return runCatching {
            val texto = context.assets.open("provincias_centroides.json")
                .bufferedReader(Charsets.UTF_8)
                .use { it.readText() }
            val array = JSONObject(texto).getJSONArray("provincias")
            buildList {
                for (i in 0 until array.length()) {
                    val item = array.getJSONObject(i)
                    add(
                        ProvinciaCentroide(
                            nombre = item.getString("nombre"),
                            lat = item.getDouble("lat"),
                            lon = item.getDouble("lon")
                        )
                    )
                }
            }
        }.getOrElse { emptyList() }
    }
}
