package com.oscar.consultareat.data.location

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.location.LocationManager
import android.os.CancellationSignal
import androidx.core.content.ContextCompat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.coroutines.resume

data class UbicacionActual(
    val lat: Double,
    val lon: Double,
    val precisionMetros: Double?,
    val proveedor: String?
)

class LocationProvider(private val context: Context) {

    private val manager: LocationManager?
        get() = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager

    fun tienePermiso(): Boolean {
        val fina = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        val gruesa = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        return fina || gruesa
    }

    fun ubicacionHabilitada(): Boolean {
        val lm = manager ?: return false
        return runCatching {
            lm.isProviderEnabled(LocationManager.GPS_PROVIDER) ||
                lm.isProviderEnabled(LocationManager.NETWORK_PROVIDER)
        }.getOrDefault(false)
    }

    suspend fun obtenerUbicacion(): UbicacionActual? {
        if (!tienePermiso()) return null
        val lm = manager ?: return null
        if (!ubicacionHabilitada()) return ultimaConocida(lm)

        val proveedor = when {
            runCatching { lm.isProviderEnabled(LocationManager.GPS_PROVIDER) }.getOrDefault(false) ->
                LocationManager.GPS_PROVIDER
            runCatching { lm.isProviderEnabled(LocationManager.NETWORK_PROVIDER) }.getOrDefault(false) ->
                LocationManager.NETWORK_PROVIDER
            else -> null
        } ?: return ultimaConocida(lm)

        val actual = withTimeoutOrNull(15_000) {
            withContext(Dispatchers.Main) {
                obtenerActual(lm, proveedor)
            }
        }
        return actual ?: ultimaConocida(lm)
    }

    private suspend fun obtenerActual(
        lm: LocationManager,
        proveedor: String
    ): UbicacionActual? = suspendCancellableCoroutine { continuation ->
        val finalizado = AtomicBoolean(false)
        val signal = CancellationSignal()
        continuation.invokeOnCancellation { signal.cancel() }

        fun entregar(valor: UbicacionActual?) {
            if (finalizado.compareAndSet(false, true)) {
                continuation.resume(valor)
            }
        }

        runCatching {
            lm.getCurrentLocation(
                proveedor,
                signal,
                ContextCompat.getMainExecutor(context)
            ) { location ->
                entregar(
                    location?.let {
                        UbicacionActual(
                            lat = it.latitude,
                            lon = it.longitude,
                            precisionMetros = if (it.hasAccuracy()) it.accuracy.toDouble() else null,
                            proveedor = it.provider
                        )
                    }
                )
            }
        }.onFailure {
            entregar(null)
        }
    }

    private fun ultimaConocida(lm: LocationManager): UbicacionActual? {
        if (!tienePermiso()) return null
        return runCatching {
            val proveedores = listOf(
                LocationManager.GPS_PROVIDER,
                LocationManager.NETWORK_PROVIDER,
                LocationManager.PASSIVE_PROVIDER
            )
            proveedores.mapNotNull { proveedor ->
                runCatching { lm.getLastKnownLocation(proveedor) }.getOrNull()
            }.maxByOrNull { it.time }?.let {
                UbicacionActual(
                    lat = it.latitude,
                    lon = it.longitude,
                    precisionMetros = if (it.hasAccuracy()) it.accuracy.toDouble() else null,
                    proveedor = it.provider
                )
            }
        }.getOrNull()
    }
}
