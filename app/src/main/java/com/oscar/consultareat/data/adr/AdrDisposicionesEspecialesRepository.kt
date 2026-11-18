package com.oscar.consultareat.data.adr

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper

data class AdrDisposicionEspecial(
    val codigo: String,
    val contenido: String,
    val paginaInicio: Int,
    val paginaFin: Int
)

// Normaliza los códigos de la columna (6) de la Tabla A del BOE (ADR 2025):
// «617.0» es una errata de formato y equivale a «617»; las letras de los
// códigos-cisterna («640C», «640D»…) remiten a la disposición especial 640,
// que define el código 640X a partir de la letra indicada en la Tabla A.
fun normalizarCodigoDisposicionEspecial(codigo: String): String? {
    val limpio = codigo.trim().uppercase()
    val sinDecimal = if (limpio.matches(Regex("""\d+\.0"""))) limpio.dropLast(2) else limpio
    if (sinDecimal.matches(Regex("""640[A-Z]"""))) return "640"
    return sinDecimal.takeIf { it.matches(Regex("""\d{1,3}""")) }
}

data class CodigoDisposicionEspecial(
    val original: String,
    val normalizado: String
)

private val REGEX_DISPOSICION_ESPECIAL = Regex("""\b\d{1,3}(?:\.\d+)?[A-Z]?\b""")

fun extraerCodigosDisposicionesEspeciales(valor: String): List<CodigoDisposicionEspecial> =
    REGEX_DISPOSICION_ESPECIAL.findAll(valor)
        .map { it.value.uppercase() }
        .distinct()
        .mapNotNull { original ->
            normalizarCodigoDisposicionEspecial(original)?.let { CodigoDisposicionEspecial(original, it) }
        }
        .toList()

private const val DATABASE_NAME = "adr_disposiciones_especiales_2025.db"
private const val ASSET_NAME = "adr_disposiciones_especiales_2025.db"

private fun disposicionesEspecialesDatabaseFile(context: Context): String {
    val file = context.getDatabasePath(DATABASE_NAME)
    if (!file.exists()) {
        file.parentFile?.mkdirs()
        context.assets.open(ASSET_NAME).use { input ->
            file.outputStream().use { output -> input.copyTo(output) }
        }
    }
    return file.absolutePath
}

private class AdrDisposicionesEspecialesDatabase(context: Context) : SQLiteOpenHelper(
    context,
    disposicionesEspecialesDatabaseFile(context),
    null,
    1
) {
    override fun onCreate(db: SQLiteDatabase) = Unit

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit
}

class AdrDisposicionesEspecialesRepository(context: Context) {
    private val database = AdrDisposicionesEspecialesDatabase(context)

    fun buscar(codigo: String): AdrDisposicionEspecial? {
        val normalizedCode = normalizarCodigoDisposicionEspecial(codigo) ?: return null
        val cursor = database.readableDatabase.query(
            "adr_disposiciones_especiales",
            arrayOf("codigo", "contenido", "pagina_inicio", "pagina_fin"),
            "codigo = ?",
            arrayOf(normalizedCode),
            null,
            null,
            null
        )
        return cursor.use {
            if (!it.moveToFirst()) return@use null
            AdrDisposicionEspecial(
                codigo = it.getString(0),
                contenido = it.getString(1),
                paginaInicio = it.getInt(2),
                paginaFin = it.getInt(3)
            )
        }
    }
}
