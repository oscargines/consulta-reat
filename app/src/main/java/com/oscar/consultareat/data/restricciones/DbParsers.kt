package com.oscar.consultareat.data.restricciones

import android.database.Cursor
import java.time.Instant
import java.time.LocalTime
import java.time.OffsetDateTime

internal fun Cursor.texto(columna: String): String? {
    val indice = getColumnIndex(columna)
    if (indice < 0 || isNull(indice)) return null
    return getString(indice)
}

internal fun Cursor.decimal(columna: String): Double? {
    val indice = getColumnIndex(columna)
    if (indice < 0 || isNull(indice)) return null
    return getDouble(indice)
}

internal fun Cursor.entero(columna: String): Int? {
    val indice = getColumnIndex(columna)
    if (indice < 0 || isNull(indice)) return null
    return getInt(indice)
}

internal fun parseInstantSeguro(texto: String?): Instant? {
    val valor = texto?.trim()?.takeIf { it.isNotEmpty() } ?: return null
    return runCatching { Instant.parse(valor) }
        .recoverCatching { OffsetDateTime.parse(valor).toInstant() }
        .getOrNull()
}

internal fun parseHoraSeguro(texto: String?): LocalTime? {
    val valor = texto?.trim()?.takeIf { it.isNotEmpty() } ?: return null
    val limpio = valor.removeSuffix("Z")
    return runCatching { LocalTime.parse(limpio) }.getOrNull()
}

internal fun parseDiasSemana(texto: String?): Set<java.time.DayOfWeek>? {
    val valor = texto?.trim()?.takeIf { it.isNotEmpty() } ?: return null
    val dias = valor.split(',', ';', ' ', '|')
        .mapNotNull { it.trim().toIntOrNull() }
        .filter { it in 1..7 }
        .map { java.time.DayOfWeek.of(it) }
        .toSet()
    return dias.ifEmpty { null }
}
