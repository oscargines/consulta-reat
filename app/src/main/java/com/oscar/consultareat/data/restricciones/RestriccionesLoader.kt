package com.oscar.consultareat.data.restricciones

import com.oscar.consultareat.data.restricciones.datex.DatexLoadResult
import com.oscar.consultareat.data.restricciones.datex.DatexRepository

class RestriccionesLoader(
    private val propiasRepository: RestriccionesRepository,
    private val zbeRepository: ZbeRepository,
    private val datexRepository: DatexRepository,
    private val festivosRepository: FestivosRepository
) {
    fun dbPropiaDisponible(): Boolean = propiasRepository.disponible()

    fun cargarFestivos(): FestivosProvider = festivosRepository.cargar()

    fun zbeDisponible(): Boolean = zbeRepository.disponible()

    fun cargarLocales(): List<RestriccionCirculacion> =
        propiasRepository.cargarPropias() + zbeRepository.cargarZbe()

    suspend fun cargarDatex(forzar: Boolean = false): DatexLoadResult =
        datexRepository.cargarTodas(forzar)

    fun close() {
        propiasRepository.close()
        zbeRepository.close()
    }
}
