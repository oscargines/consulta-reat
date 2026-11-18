package com.oscar.consultareat.data.restricciones.datex

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext

class DatexRepository(
    private val client: DatexClient = DatexClient(),
    private val cache: DatexCache,
    private val ttlMs: Long = TTL_MS
) {
    private val v3Parser = DatexV3Parser()

    suspend fun cargarTodas(forzar: Boolean = false): DatexLoadResult = coroutineScope {
        val resultados = FuenteDatex.entries.map { fuente ->
            async(Dispatchers.IO) { cargar(fuente, forzar) }
        }.awaitAll()
        DatexLoadResult(resultados)
    }

    suspend fun cargar(fuente: FuenteDatex, forzar: Boolean = false): DatexFeedResult {
        val cacheEntry = cache.leer(fuente)

        if (cacheEntry != null && !forzar && System.currentTimeMillis() - cacheEntry.fetchedAt < ttlMs) {
            val parseado = parsear(fuente, cacheEntry.xml)
            if (parseado != null) {
                return DatexFeedResult(
                    fuente = fuente,
                    restricciones = parseado.restricciones,
                    fetchedAt = cacheEntry.fetchedAt,
                    desdeCache = true
                )
            }
        }

        val descarga = client.descargar(fuente)
        if (descarga.isSuccess) {
            val xml = descarga.getOrThrow()
            val parseado = parsear(fuente, xml)
            if (parseado != null) {
                val guardado = cache.guardar(fuente, xml)
                return DatexFeedResult(
                    fuente = fuente,
                    restricciones = parseado.restricciones,
                    fetchedAt = guardado?.fetchedAt ?: System.currentTimeMillis(),
                    desdeCache = false
                )
            }
            return DatexFeedResult(
                fuente = fuente,
                restricciones = emptyList(),
                fetchedAt = null,
                desdeCache = false,
                error = "No se pudo interpretar el XML"
            )
        }

        val error = descarga.exceptionOrNull()?.message ?: "Error de red"
        if (cacheEntry != null) {
            val parseado = parsear(fuente, cacheEntry.xml)
            if (parseado != null) {
                return DatexFeedResult(
                    fuente = fuente,
                    restricciones = parseado.restricciones,
                    fetchedAt = cacheEntry.fetchedAt,
                    desdeCache = true,
                    error = "$error; mostrando caché"
                )
            }
        }
        return DatexFeedResult(
            fuente = fuente,
            restricciones = emptyList(),
            fetchedAt = null,
            desdeCache = false,
            error = error
        )
    }

    private suspend fun parsear(fuente: FuenteDatex, xml: String): DatexParseResult? =
        withContext(Dispatchers.IO) {
            runCatching {
                xml.byteInputStream(Charsets.UTF_8).use { entrada ->
                    when (fuente) {
                        FuenteDatex.DGT -> v3Parser.parsear(entrada)
                        FuenteDatex.SCT, FuenteDatex.DT_GV -> DatexV1Parser(fuente).parsear(entrada)
                    }
                }
            }.getOrNull()
        }

    companion object {
        const val TTL_MS: Long = 10 * 60 * 1000L
    }
}
