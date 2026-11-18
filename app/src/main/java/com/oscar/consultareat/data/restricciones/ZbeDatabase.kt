package com.oscar.consultareat.data.restricciones

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import java.io.File

private const val DATABASE_NAME = "zbe.db"
private const val ASSET_NAME = "zbe.db"

class ZbeDatabase(private val context: Context) {

    private val archivo: File = context.getDatabasePath(DATABASE_NAME)
    private var base: SQLiteDatabase? = null

    fun disponible(): Boolean = asegurarCopia()

    fun leer(): SQLiteDatabase? {
        if (!asegurarCopia()) return null
        return base ?: SQLiteDatabase.openDatabase(
            archivo.absolutePath,
            null,
            SQLiteDatabase.OPEN_READONLY
        ).also { base = it }
    }

    fun close() {
        base?.close()
        base = null
    }

    private fun asegurarCopia(): Boolean {
        return runCatching {
            val asset = context.assets.open(ASSET_NAME)
            asset.use { entrada ->
                val tamanoAsset = entrada.available().toLong()
                val necesitaCopia = !archivo.exists() || archivo.length() != tamanoAsset
                if (necesitaCopia) {
                    archivo.parentFile?.mkdirs()
                    archivo.outputStream().use { salida -> entrada.copyTo(salida) }
                }
            }
            archivo.exists()
        }.getOrDefault(false)
    }
}
