package com.oscar.consultareat.data.restricciones.datex

import com.oscar.consultareat.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.util.concurrent.TimeUnit

class DatexClient(
    private val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .callTimeout(90, TimeUnit.SECONDS)
        .build()
) {
    suspend fun descargar(fuente: FuenteDatex): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val request = Request.Builder()
                .url(fuente.url)
                .header("User-Agent", "${BuildConfig.APPLICATION_ID} (ConsultaREAT)")
                .header("Accept", "application/xml,text/xml,*/*")
                .build()
            client.newCall(request).execute().use { respuesta ->
                if (!respuesta.isSuccessful) {
                    error("HTTP ${respuesta.code}")
                }
                respuesta.body?.string()?.takeIf { it.isNotBlank() }
                    ?: error("Respuesta vacía")
            }
        }
    }
}
