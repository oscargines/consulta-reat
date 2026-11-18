package com.oscar.consultareat.data.radiactivos

import android.content.Context
import android.database.Cursor
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import java.text.Normalizer
import java.util.Locale

private const val DATABASE_NAME = "adr_radionucleidos_2025_v2.db"
private const val ASSET_NAME = "adr_radionucleidos_2025_v2.db"

private fun radionucleidosDatabaseFile(context: Context): String {
    val file = context.getDatabasePath(DATABASE_NAME)
    if (!file.exists()) {
        file.parentFile?.mkdirs()
        context.assets.open(ASSET_NAME).use { input ->
            file.outputStream().use { output -> input.copyTo(output) }
        }
    }
    return file.absolutePath
}

private class RadionucleidosDatabase(context: Context) : SQLiteOpenHelper(
    context,
    radionucleidosDatabaseFile(context),
    null,
    1
) {
    override fun onCreate(db: SQLiteDatabase) = Unit

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit
}

class RadionucleidosRepository(context: Context) {
    private val database = RadionucleidosDatabase(context)

    fun buscar(consulta: String, limite: Int = 60): List<Radionucleido> {
        val normalizada = normalizar(consulta)
        val compacta = normalizada.replace("-", "").replace(" ", "")
        val like = "%$normalizada%"
        val likeCompacta = "%$compacta%"
        val cursor = database.readableDatabase.rawQuery(
            """
            SELECT r.id, e.numero_atomico, e.nombre, r.radionucleido, r.variante,
                   r.nombre_mostrado, r.nota_a, r.nota_b, r.nota_c, r.nota_d,
                   r.nota_e, r.nota_f, r.nota_g, r.a1_tbq, r.a2_tbq,
                   r.a1_ilimitado, r.a2_ilimitado, r.limite_masico_bq_g,
                   r.limite_envio_bq
            FROM radionucleido r
            JOIN elemento e USING (numero_atomico)
            WHERE ? = ''
               OR r.nombre_normalized LIKE ?
               OR e.nombre_normalized LIKE ?
               OR replace(lower(r.radionucleido), '-', '') LIKE ?
               OR replace(lower(r.nombre_mostrado), '-', '') LIKE ?
            ORDER BY
                CASE WHEN r.nombre_normalized = ? THEN 0 ELSE 1 END,
                e.numero_atomico ASC,
                r.radionucleido ASC,
                r.variante ASC
            LIMIT ?
            """.trimIndent(),
            arrayOf(
                normalizada,
                like,
                like,
                likeCompacta,
                likeCompacta,
                normalizada,
                limite.toString()
            )
        )
        return cursor.use { c ->
            buildList {
                while (c.moveToNext()) {
                    add(c.toRadionucleido())
                }
            }
        }
    }

    fun listar(): List<Radionucleido> = buscar("", 1000)

    fun close() = database.close()

    private fun Cursor.toRadionucleido(): Radionucleido {
        val notas = buildSet {
            if (getInt(6) == 1) add("a")
            if (getInt(7) == 1) add("b")
            if (getInt(8) == 1) add("c")
            if (getInt(9) == 1) add("d")
            if (getInt(10) == 1) add("e")
            if (getInt(11) == 1) add("f")
            if (getInt(12) == 1) add("g")
        }
        return Radionucleido(
            id = getInt(0),
            numeroAtomico = getInt(1),
            elemento = getString(2),
            codigo = getString(3),
            variante = getString(4).orEmpty(),
            nombreMostrado = getString(5),
            notas = notas,
            a1Tbq = getDoubleOrNull(13),
            a2Tbq = getDoubleOrNull(14),
            a1Ilimitado = getInt(15) == 1,
            a2Ilimitado = getInt(16) == 1,
            limiteMasicoBqG = getDouble(17),
            limiteEnvioBq = getDouble(18)
        )
    }

    private fun Cursor.getDoubleOrNull(index: Int): Double? =
        if (isNull(index)) null else getDouble(index)

    private fun normalizar(texto: String?): String =
        Normalizer.normalize(texto.orEmpty(), Normalizer.Form.NFD)
            .replace("\\p{Mn}".toRegex(), "")
            .lowercase(Locale.ROOT)
            .replace(Regex("\\s+"), " ")
            .trim()
}
