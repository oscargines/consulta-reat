package com.oscar.consultareat.ui.restricciones

import com.oscar.consultareat.data.restricciones.OrigenRestriccion
import com.oscar.consultareat.data.restricciones.TipoRestriccion

enum class IconoMarcador(val archivo: String) {
    LOCATION_ON("location_on_24"),
    PIN_DROP("pin_drop_24"),
    SHIELD_RADAR("shield_radar_24"),
    CAR_CRASH("car_crash_24"),
    CONSTRUCTION("construction_24"),
    SCALE("scale_24"),
    WIDTH_NORMAL("width_normal_24"),
    HEIGHT("height_24"),
    STRAIGHTEN("straighten_24"),
    SPEED("speed_24"),
    BLOCK("block_24"),
    DANGEROUS("dangerous_24"),
    EVENT("event_24"),
    SWAP_HORIZ("swap_horiz_24"),
    WARNING("warning_24"),
    MY_LOCATION("my_location_24")
}

enum class ColorMarcador { AZUL, VERDE, ROJO }

enum class AnclajeMarcador { BASE, CENTRO }

data class EstiloMarcador(
    val icono: IconoMarcador,
    val color: ColorMarcador,
    val anclaje: AnclajeMarcador
)

/**
 * Prioridad: ZBE > accidente/avería > subtipo concreto > tipo concreto > genérico.
 * Los genéricos (ACCESO sin subtipo conocido) usan location_on para puntos y pin_drop para tramos.
 */
fun estiloMarcador(
    tipo: TipoRestriccion,
    origen: OrigenRestriccion,
    subtipo: String?,
    descripcion: String?,
    esTramo: Boolean
): EstiloMarcador {
    if (origen == OrigenRestriccion.ZBE) {
        return EstiloMarcador(IconoMarcador.SHIELD_RADAR, ColorMarcador.VERDE, AnclajeMarcador.CENTRO)
    }

    val texto = listOfNotNull(subtipo, descripcion).joinToString(" ").lowercase()
    if (tipo == TipoRestriccion.ACCIDENTE || tipo == TipoRestriccion.AVERIA ||
        texto.contains("accident") || texto.contains("avería") || texto.contains("averia")
    ) {
        return EstiloMarcador(IconoMarcador.CAR_CRASH, ColorMarcador.ROJO, AnclajeMarcador.CENTRO)
    }

    val subtipoIcono = subtipo?.lowercase()?.let { s ->
        when {
            s.contains("adr") || s.contains("peligros") -> IconoMarcador.DANGEROUS
            s.contains("eventos") -> IconoMarcador.EVENT
            s.contains("reversible") -> IconoMarcador.SWAP_HORIZ
            s.contains("adelantamiento") -> IconoMarcador.BLOCK
            s.contains("7.500") -> IconoMarcador.SCALE
            else -> null
        }
    }
    if (subtipoIcono != null) {
        return EstiloMarcador(subtipoIcono, ColorMarcador.AZUL, AnclajeMarcador.CENTRO)
    }

    val tipoIcono = when (tipo) {
        TipoRestriccion.OBRA -> IconoMarcador.CONSTRUCTION
        TipoRestriccion.PESO -> IconoMarcador.SCALE
        TipoRestriccion.ANCHURA -> IconoMarcador.WIDTH_NORMAL
        TipoRestriccion.ALTURA -> IconoMarcador.HEIGHT
        TipoRestriccion.LONGITUD -> IconoMarcador.STRAIGHTEN
        TipoRestriccion.VELOCIDAD -> IconoMarcador.SPEED
        TipoRestriccion.CORTE -> IconoMarcador.BLOCK
        else -> null
    }
    if (tipoIcono != null) {
        return EstiloMarcador(tipoIcono, ColorMarcador.AZUL, AnclajeMarcador.CENTRO)
    }

    return when (tipo) {
        TipoRestriccion.ACCESO -> if (esTramo) {
            EstiloMarcador(IconoMarcador.PIN_DROP, ColorMarcador.AZUL, AnclajeMarcador.BASE)
        } else {
            EstiloMarcador(IconoMarcador.LOCATION_ON, ColorMarcador.AZUL, AnclajeMarcador.BASE)
        }
        else -> EstiloMarcador(IconoMarcador.WARNING, ColorMarcador.AZUL, AnclajeMarcador.CENTRO)
    }
}
