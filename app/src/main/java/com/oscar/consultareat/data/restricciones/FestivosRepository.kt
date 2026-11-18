package com.oscar.consultareat.data.restricciones

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.util.Log
import java.time.LocalDate

private const val TAG = "FestivosRepository"
private const val DATABASE_NAME = "festivos.db"
private const val ASSET_NAME = "festivos.db"

/** Debe coincidir con PRAGMA user_version de create_festivos_db.py. */
private const val VERSION_FESTIVOS = 1
private const val PREFS_FESTIVOS = "festivos_db"
private const val KEY_VERSION_FESTIVOS = "version"

/** Años a conservar: el año en curso y los dos anteriores. Los anteriores se borran. */
fun anioMinimoConservado(anioActual: Int): Int = anioActual - 2

/**
 * Base de festivos propia y escribible. La copia del asset solo se repite cuando cambia
 * VERSION_FESTIVOS, así que la purga local persiste entre arranques.
 */
class FestivosRepository(private val context: Context) {

    private val archivo = context.getDatabasePath(DATABASE_NAME)

    /** Purga años antiguos y devuelve los festivos cargados, o el respaldo en código. */
    fun cargar(anioActual: Int = LocalDate.now().year): FestivosProvider {
        return runCatching {
            asegurarCopia()
            SQLiteDatabase.openDatabase(archivo.absolutePath, null, SQLiteDatabase.OPEN_READWRITE).use { db ->
                purgar(db, anioActual)
                val fechas = leerFechas(db)
                if (fechas.isEmpty()) FestivosNacionales else FestivosCargados(fechas)
            }
        }.getOrElse { error ->
            Log.w(TAG, "Usando festivos de respaldo: ${error.message}")
            FestivosNacionales
        }
    }

    private fun purgar(db: SQLiteDatabase, anioActual: Int) {
        // Sin años anteriores no borra nada y no es un error.
        runCatching {
            val borradas = db.delete(
                "festivo",
                "anio < ?",
                arrayOf(anioMinimoConservado(anioActual).toString())
            )
            if (borradas > 0) Log.i(TAG, "Festivos purgados: $borradas")
        }.onFailure { Log.w(TAG, "No se pudo purgar festivos: ${it.message}") }
    }

    private fun leerFechas(db: SQLiteDatabase): Set<LocalDate> {
        return runCatching {
            db.rawQuery("SELECT fecha FROM festivo", null).use { cursor ->
                buildSet {
                    while (cursor.moveToNext()) {
                        runCatching { LocalDate.parse(cursor.getString(0)) }.getOrNull()?.let(::add)
                    }
                }
            }
        }.getOrDefault(emptySet())
    }

    private fun asegurarCopia() {
        val prefs = context.getSharedPreferences(PREFS_FESTIVOS, Context.MODE_PRIVATE)
        val versionInstalada = prefs.getInt(KEY_VERSION_FESTIVOS, 0)
        if (archivo.exists() && versionInstalada == VERSION_FESTIVOS) return
        archivo.parentFile?.mkdirs()
        context.assets.open(ASSET_NAME).use { entrada ->
            archivo.outputStream().use { salida -> entrada.copyTo(salida) }
        }
        prefs.edit().putInt(KEY_VERSION_FESTIVOS, VERSION_FESTIVOS).apply()
    }
}
