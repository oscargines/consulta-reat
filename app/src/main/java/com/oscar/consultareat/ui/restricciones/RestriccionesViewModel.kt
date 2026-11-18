package com.oscar.consultareat.ui.restricciones

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.oscar.consultareat.data.geo.ProvinceResolver
import com.oscar.consultareat.data.location.LocationProvider
import com.oscar.consultareat.data.location.UbicacionActual
import com.oscar.consultareat.data.restricciones.FestivosProvider
import com.oscar.consultareat.data.restricciones.FestivosNacionales
import com.oscar.consultareat.data.restricciones.FestivosRepository
import com.oscar.consultareat.data.restricciones.RestriccionCirculacion
import com.oscar.consultareat.data.restricciones.RestriccionEvaluator
import com.oscar.consultareat.data.restricciones.RestriccionesDatabase
import com.oscar.consultareat.data.restricciones.RestriccionesLoader
import com.oscar.consultareat.data.restricciones.RestriccionesRepository
import com.oscar.consultareat.data.restricciones.ResultadoRestricciones
import com.oscar.consultareat.data.restricciones.ZbeDatabase
import com.oscar.consultareat.data.restricciones.ZbeRepository
import com.oscar.consultareat.data.restricciones.datex.DatexCache
import com.oscar.consultareat.data.restricciones.datex.DatexRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class RestriccionesUiState(
    val cargando: Boolean = true,
    val actualizandoDatex: Boolean = false,
    val ubicacion: UbicacionActual? = null,
    val provinciaActual: String? = null,
    val restriccionesLocales: List<RestriccionCirculacion> = emptyList(),
    val restriccionesDatex: List<RestriccionCirculacion> = emptyList(),
    val resultado: ResultadoRestricciones = ResultadoRestricciones(),
    val mostrarAlerta: Boolean = false,
    val mostrarAlertaAdr: Boolean = false,
    val permisosConcedidos: Boolean = false,
    val gpsActivado: Boolean = true,
    val dbPropiaDisponible: Boolean = false,
    val zbeDisponible: Boolean = false,
    val fechaDatex: Long? = null,
    val aviso: String? = null,
    val error: String? = null
)

class RestriccionesViewModel(
    private val loader: RestriccionesLoader,
    private val locationProvider: LocationProvider,
    private val provinceResolver: ProvinceResolver,
    private val evaluator: RestriccionEvaluator = RestriccionEvaluator()
) : ViewModel() {

    private val _uiState = MutableStateFlow(RestriccionesUiState())
    val uiState: StateFlow<RestriccionesUiState> = _uiState.asStateFlow()

    private var alertaDescartada = false
    private var alertaAdrDescartada = false
    private var festivos: FestivosProvider = FestivosNacionales

    init {
        cargar()
    }

    fun cargar() {
        viewModelScope.launch {
            val permisos = locationProvider.tienePermiso()
            val gps = locationProvider.ubicacionHabilitada()
            _uiState.update {
                it.copy(cargando = true, permisosConcedidos = permisos, gpsActivado = gps)
            }

            val locales = withContext(Dispatchers.IO) { loader.cargarLocales() }
            festivos = withContext(Dispatchers.IO) { loader.cargarFestivos() }
            val dbPropia = withContext(Dispatchers.IO) { loader.dbPropiaDisponible() }
            val zbe = withContext(Dispatchers.IO) { loader.zbeDisponible() }
            val localesCanonicas = withContext(Dispatchers.IO) { locales.map(::canonicalizar) }

            val ubicacion = if (permisos && gps) locationProvider.obtenerUbicacion() else null
            val provincia = ubicacion?.let { provinceResolver.resolver(it.lat, it.lon) }

            _uiState.update {
                it.copy(
                    cargando = false,
                    restriccionesLocales = localesCanonicas,
                    ubicacion = ubicacion,
                    provinciaActual = provincia,
                    dbPropiaDisponible = dbPropia,
                    zbeDisponible = zbe,
                    permisosConcedidos = permisos,
                    gpsActivado = gps
                )
            }
            recalcular()
            cargarDatexAhora(false)
        }
    }

    fun actualizarUbicacion() {
        viewModelScope.launch { actualizarUbicacionAhora() }
    }

    fun refrescar() {
        viewModelScope.launch {
            actualizarUbicacionAhora()
            cargarDatexAhora(true)
        }
    }

    private suspend fun actualizarUbicacionAhora() {
        val permisos = locationProvider.tienePermiso()
        val gps = locationProvider.ubicacionHabilitada()
        val ubicacion = if (permisos && gps) locationProvider.obtenerUbicacion() else null
        val provincia = ubicacion?.let { provinceResolver.resolver(it.lat, it.lon) }
        alertaDescartada = false
        _uiState.update {
            it.copy(
                permisosConcedidos = permisos,
                gpsActivado = gps,
                ubicacion = ubicacion,
                provinciaActual = provincia
            )
        }
        recalcular()
    }

    fun descartarAlerta() {
        alertaDescartada = true
        _uiState.update { it.copy(mostrarAlerta = false) }
    }

    /** La alerta ADR se muestra una vez por entrada en pantalla. */
    fun descartarAlertaAdr() {
        alertaAdrDescartada = true
        _uiState.update { it.copy(mostrarAlertaAdr = false) }
    }

    private suspend fun cargarDatexAhora(forzar: Boolean) {
        _uiState.update { it.copy(actualizandoDatex = true, aviso = null) }
        val resultado = withContext(Dispatchers.IO) { loader.cargarDatex(forzar) }
        val datexCanonicas = withContext(Dispatchers.IO) { resultado.restricciones.map(::canonicalizar) }
        val aviso = resultado.errores.takeIf { it.isNotEmpty() }?.joinToString("\n")
        val sinDatos = _uiState.value.restriccionesLocales.isEmpty() && datexCanonicas.isEmpty()
        _uiState.update {
            it.copy(
                actualizandoDatex = false,
                restriccionesDatex = datexCanonicas,
                fechaDatex = resultado.actualizadoEn ?: it.fechaDatex,
                aviso = aviso,
                error = if (sinDatos && aviso != null) {
                    "No se han podido cargar restricciones. Comprueba la conexión."
                } else {
                    null
                }
            )
        }
        recalcular()
    }

    private fun recalcular() {
        val estado = _uiState.value
        val todas = estado.restriccionesLocales + estado.restriccionesDatex
        val resultado = evaluator.evaluar(
            restricciones = todas,
            lat = estado.ubicacion?.lat,
            lon = estado.ubicacion?.lon,
            provinciaActual = estado.provinciaActual,
            festivos = festivos
        )
        val mostrar = resultado.alertaActual.isNotEmpty() && !alertaDescartada
        val mostrarAdr = resultado.alertaAdr.isNotEmpty() && !alertaAdrDescartada
        _uiState.update {
            it.copy(resultado = resultado, mostrarAlerta = mostrar, mostrarAlertaAdr = mostrarAdr)
        }
    }

    private fun canonicalizar(restriccion: RestriccionCirculacion): RestriccionCirculacion {
        val provincia = provinceResolver.provinciaCanonica(restriccion.provincia)
            ?: restriccion.provincia
        return restriccion.copy(provincia = provincia)
    }

    override fun onCleared() {
        loader.close()
        super.onCleared()
    }
}

class RestriccionesViewModelFactory(private val context: Context) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        val appContext = context.applicationContext
        val propiasRepository = RestriccionesRepository(RestriccionesDatabase(appContext))
        val zbeRepository = ZbeRepository(ZbeDatabase(appContext))
        val datexRepository = DatexRepository(cache = DatexCache(appContext))
        val festivosRepository = FestivosRepository(appContext)
        val loader = RestriccionesLoader(propiasRepository, zbeRepository, datexRepository, festivosRepository)
        return RestriccionesViewModel(
            loader = loader,
            locationProvider = LocationProvider(appContext),
            provinceResolver = ProvinceResolver(appContext)
        ) as T
    }
}
