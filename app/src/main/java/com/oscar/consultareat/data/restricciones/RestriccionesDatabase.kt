package com.oscar.consultareat.data.restricciones

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import java.io.File

private const val DATABASE_NAME = "restricciones_circulacion.db"
private const val ASSET_NAME = "restricciones_circulacion.db"

/** Debe coincidir con PRAGMA user_version de create_restricciones_circulacion_db.py. */
private const val VERSION_BASE = 2
private const val PREFS_BASE = "restricciones_db"
private const val KEY_VERSION_BASE = "version_base"

class RestriccionesDatabase(private val context: Context) {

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
                val prefs = context.getSharedPreferences(PREFS_BASE, Context.MODE_PRIVATE)
                val versionInstalada = prefs.getInt(KEY_VERSION_BASE, 0)
                val necesitaCopia = !archivo.exists() ||
                    archivo.length() != tamanoAsset ||
                    versionInstalada != VERSION_BASE
                if (necesitaCopia) {
                    archivo.parentFile?.mkdirs()
                    base?.close()
                    base = null
                    archivo.outputStream().use { salida -> entrada.copyTo(salida) }
                    prefs.edit().putInt(KEY_VERSION_BASE, VERSION_BASE).apply()
                }
            }
            archivo.exists()
        }.getOrDefault(false)
    }
}
