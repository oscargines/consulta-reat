package com.oscar.consultareat.data.restricciones.datex

import android.content.Context
import java.io.File

class DatexCache(context: Context) {

    private val directorio = File(context.filesDir, "datex").apply { mkdirs() }

    fun leer(fuente: FuenteDatex): DatexCacheEntry? {
        val archivo = archivo(fuente)
        if (!archivo.exists() || archivo.length() == 0L) return null
        return runCatching {
            DatexCacheEntry(
                xml = archivo.readText(Charsets.UTF_8),
                fetchedAt = archivo.lastModified()
            )
        }.getOrNull()
    }

    fun guardar(fuente: FuenteDatex, xml: String): DatexCacheEntry? {
        val archivo = archivo(fuente)
        return runCatching {
            archivo.writeText(xml, Charsets.UTF_8)
            DatexCacheEntry(xml, archivo.lastModified())
        }.getOrNull()
    }

    private fun archivo(fuente: FuenteDatex): File =
        File(directorio, "${fuente.name.lowercase()}.xml")
}
