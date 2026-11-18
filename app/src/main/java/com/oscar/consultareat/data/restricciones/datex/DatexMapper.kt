package com.oscar.consultareat.data.restricciones.datex

import com.oscar.consultareat.data.restricciones.TipoRestriccion
import com.oscar.consultareat.data.restricciones.TipoVehiculo
import java.text.Normalizer
import java.util.Locale

object DatexMapper {

    fun tipoV3(tipoRegistro: String?, management: String?, cause: String?): TipoRestriccion {
        val registro = tipoRegistro.orEmpty().lowercase(Locale.ROOT)
        val gestion = management.orEmpty().lowercase(Locale.ROOT)
        val causa = cause.orEmpty().lowercase(Locale.ROOT)
        return when {
            causa.contains("accident") -> TipoRestriccion.ACCIDENTE
            causa.contains("breakdown") || causa.contains("abandonedvehicle") ||
                causa.contains("disabledvehicle") -> TipoRestriccion.AVERIA
            gestion.contains("roadclosed") || gestion.contains("carriagewayclosure") ||
                gestion.contains("laneclosure") -> TipoRestriccion.CORTE
            gestion.contains("weightrestriction") -> TipoRestriccion.PESO
            gestion.contains("widthrestriction") -> TipoRestriccion.ANCHURA
            gestion.contains("heightrestriction") -> TipoRestriccion.ALTURA
            gestion.contains("lengthrestriction") -> TipoRestriccion.LONGITUD
            registro.contains("speedmanagement") -> TipoRestriccion.VELOCIDAD
            causa.contains("roadworks") || causa.contains("roadmaintenance") ||
                registro.contains("maintenance") || registro.contains("construction") ->
                TipoRestriccion.OBRA
            else -> TipoRestriccion.OTRO
        }
    }

    fun tipoV1(effect: String?, maintenance: String?, construction: String?): TipoRestriccion {
        val efecto = effect.orEmpty().lowercase(Locale.ROOT)
        return when {
            efecto.contains("carriagewayclosure") || efecto.contains("laneclosure") ||
                efecto.contains("roadclosed") -> TipoRestriccion.CORTE
            efecto.contains("weightrestriction") -> TipoRestriccion.PESO
            efecto.contains("widthrestriction") -> TipoRestriccion.ANCHURA
            efecto.contains("heightrestriction") -> TipoRestriccion.ALTURA
            efecto.contains("lengthrestriction") -> TipoRestriccion.LONGITUD
            !maintenance.isNullOrBlank() || !construction.isNullOrBlank() -> TipoRestriccion.OBRA
            else -> TipoRestriccion.OTRO
        }
    }

    fun sentido(valor: String?): String? {
        val texto = valor.orEmpty().trim().lowercase(Locale.ROOT)
        return when {
            texto.isBlank() || texto == "unknown" -> null
            texto.contains("both") -> "Ambos"
            texto == "positive" || texto.contains("positive") -> "Creciente"
            texto == "negative" || texto.contains("negative") -> "Decreciente"
            texto.contains("north") -> "Norte"
            texto.contains("south") -> "Sur"
            texto.contains("east") -> "Este"
            texto.contains("west") -> "Oeste"
            else -> valor
        }
    }

    fun tipoVehiculo(valor: String?): TipoVehiculo {
        val texto = valor.orEmpty().lowercase(Locale.ROOT)
        return when {
            texto.contains("lorry") || texto.contains("truck") ||
                texto.contains("heavygoods") || texto.contains("goodsvehicle") ->
                TipoVehiculo.CAMION
            texto.contains("bus") || texto.contains("coach") -> TipoVehiculo.BUS
            texto.contains("car") || texto.contains("passengercar") -> TipoVehiculo.TURISMO
            texto.contains("motorcycle") || texto.contains("moto") -> TipoVehiculo.MOTO
            texto.contains("anyvehicle") || texto.isBlank() -> TipoVehiculo.TODOS
            else -> TipoVehiculo.OTRO
        }
    }

    fun descripcionCausa(valor: String?): String? {
        val texto = valor.orEmpty().trim().lowercase(Locale.ROOT)
        if (texto.isBlank()) return null
        return when {
            texto.contains("roadworks") -> "Obras"
            texto.contains("roadmaintenance") -> "Mantenimiento de la vía"
            texto.contains("accident") -> "Accidente"
            texto.contains("breakdown") -> "Avería"
            texto.contains("obstruction") -> "Obstrucción"
            texto.contains("roadclosed") -> "Corte total"
            texto.contains("carriagewayclosure") -> "Cierre de calzada"
            texto.contains("laneclosure") -> "Cierre de carril"
            texto.contains("narrowlanes") -> "Carriles estrechos"
            texto.contains("weightrestriction") -> "Restricción de peso"
            texto.contains("widthrestriction") -> "Restricción de anchura"
            texto.contains("heightrestriction") -> "Restricción de altura"
            texto.contains("lengthrestriction") -> "Restricción de longitud"
            texto.contains("lanesdeviated") -> "Desvío de carriles"
            texto.contains("contraflow") -> "Circulación en sentido contrario"
            texto.contains("donotuse") -> "Vía no utilizable"
            else -> valor?.trim()
        }
    }

    fun provincia(valor: String?): String? {
        val limpio = valor?.trim()?.takeIf { it.isNotBlank() } ?: return null
        val sinPrefijo = limpio
            .removePrefix("Provincia de ")
            .removePrefix("Província de ")
            .trim()
        val normalizado = Normalizer.normalize(sinPrefijo, Normalizer.Form.NFD)
            .replace("\\p{Mn}".toRegex(), "")
            .lowercase(Locale.ROOT)
        return when {
            normalizado.contains("valencia") -> "Valencia"
            normalizado.contains("alicante") || normalizado.contains("alacant") -> "Alicante"
            normalizado.contains("castellon") || normalizado.contains("castello") -> "Castellón"
            normalizado.contains("alava") || normalizado.contains("araba") -> "Álava"
            normalizado.contains("gipuzkoa") || normalizado.contains("guipuzcoa") -> "Guipúzcoa"
            normalizado.contains("bizkaia") || normalizado.contains("vizcaya") -> "Vizcaya"
            normalizado.contains("baleares") || normalizado.contains("balears") -> "Illes Balears"
            normalizado == "a coruna" || normalizado == "la coruna" || normalizado == "coruna" ->
                "A Coruña"
            normalizado == "ourense" || normalizado == "orense" -> "Ourense"
            normalizado.contains("tenerife") -> "Santa Cruz de Tenerife"
            normalizado.contains("las palmas") || normalizado.contains("gran canaria") -> "Las Palmas"
            normalizado.contains("asturias") -> "Asturias"
            normalizado.contains("madrid") -> "Madrid"
            normalizado.contains("murcia") -> "Murcia"
            normalizado.contains("navarra") -> "Navarra"
            normalizado.contains("rioja") -> "La Rioja"
            else -> sinPrefijo
        }
    }
}
