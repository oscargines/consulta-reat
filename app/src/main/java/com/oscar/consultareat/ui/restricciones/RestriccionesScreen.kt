package com.oscar.consultareat.ui.restricciones

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.BitmapDrawable
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.BackHandler
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.FullscreenExit
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.viewmodel.compose.viewModel
import com.oscar.consultareat.BuildConfig
import com.oscar.consultareat.data.location.UbicacionActual
import com.oscar.consultareat.data.restricciones.GrupoProvincia
import com.oscar.consultareat.data.restricciones.OrigenRestriccion
import com.oscar.consultareat.data.restricciones.RestriccionCirculacion
import com.oscar.consultareat.data.restricciones.RestriccionEvaluator
import com.oscar.consultareat.R
import com.oscar.consultareat.data.geo.GeoUtils
import com.oscar.consultareat.ui.theme.AzulClaro
import com.oscar.consultareat.ui.theme.AzulInstitucional
import com.oscar.consultareat.ui.theme.BordeSuave
import com.oscar.consultareat.ui.theme.FondoGris
import com.oscar.consultareat.ui.theme.RojoEstado
import com.oscar.consultareat.ui.theme.TextoSecundario
import com.oscar.consultareat.ui.theme.VerdeEstado
import org.osmdroid.config.Configuration
import org.osmdroid.tileprovider.tilesource.TileSourceFactory
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.CopyrightOverlay
import org.osmdroid.views.overlay.Marker
import org.osmdroid.views.overlay.Polygon
import org.osmdroid.views.overlay.Polyline
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

private val COLOR_PROPIA = AzulInstitucional
private val COLOR_ZBE = VerdeEstado
private val COLOR_DGT = Color(0xFFE65100)
private val COLOR_SCT = Color(0xFF2E7D32)
private val COLOR_DT_GV = Color(0xFF1565C0)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RestriccionesScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val viewModel: RestriccionesViewModel = viewModel(
        factory = RestriccionesViewModelFactory(context)
    )
    val state by viewModel.uiState.collectAsState()
    val lifecycleOwner = LocalLifecycleOwner.current
    val evaluator = remember { RestriccionEvaluator() }

    var centrado by remember { mutableStateOf(false) }
    var mapaCompleto by rememberSaveable { mutableStateOf(false) }
    var restriccionSeleccionada by rememberSaveable { mutableStateOf<String?>(null) }
    val listState = rememberLazyListState()
    val onSeleccionarRestriccion = remember {
        { key: String ->
            restriccionSeleccionada = key
            mapaCompleto = false
        }
    }
    val mapView = remember {
        Configuration.getInstance().load(
            context,
            context.getSharedPreferences("osmdroid", Context.MODE_PRIVATE)
        )
        Configuration.getInstance().userAgentValue = BuildConfig.APPLICATION_ID
        MapView(context).apply {
            setTileSource(TileSourceFactory.MAPNIK)
            setMultiTouchControls(true)
            controller.setZoom(6.0)
            controller.setCenter(GeoPoint(40.4168, -3.7038))
        }
    }

    val permisoLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) {
        viewModel.actualizarUbicacion()
    }

    DisposableEffect(lifecycleOwner, mapView) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> {
                    mapView.onResume()
                    viewModel.actualizarUbicacion()
                }
                Lifecycle.Event.ON_PAUSE -> mapView.onPause()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        mapView.onResume()
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            mapView.onPause()
            mapView.onDetach()
        }
    }

    BackHandler(enabled = mapaCompleto) {
        mapaCompleto = false
    }

    LaunchedEffect(state.resultado, state.ubicacion, state.provinciaActual) {
        actualizarMapa(mapView, context, state, evaluator, onSeleccionarRestriccion)
        val ubicacion = state.ubicacion
        if (!centrado && ubicacion != null) {
            mapView.controller.setZoom(13.0)
            mapView.controller.setCenter(GeoPoint(ubicacion.lat, ubicacion.lon))
            centrado = true
        }
        mapView.invalidate()
    }

    LaunchedEffect(restriccionSeleccionada, mapaCompleto, state.resultado) {
        val seleccionada = restriccionSeleccionada ?: return@LaunchedEffect
        if (mapaCompleto) return@LaunchedEffect

        var index = 0
        for (grupo in state.resultado.grupos) {
            index++ // Cabecera de provincia.
            for (restriccion in grupo.restricciones) {
                if ("${grupo.provincia}-${restriccion.id}" == seleccionada) {
                    listState.animateScrollToItem(index)
                    return@LaunchedEffect
                }
                index++
            }
        }
    }

    Scaffold(
        modifier = modifier,
        containerColor = FondoGris,
        topBar = {
            TopAppBar(
                title = { Text("Restricciones de circulación") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Volver")
                    }
                },
                actions = {
                    if (state.actualizandoDatex) {
                        CircularProgressIndicator(
                            modifier = Modifier
                                .padding(end = 16.dp)
                                .size(22.dp),
                            strokeWidth = 2.dp
                        )
                    } else {
                        IconButton(onClick = viewModel::refrescar) {
                            Icon(Icons.Filled.Refresh, contentDescription = "Actualizar")
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color.White,
                    titleContentColor = AzulInstitucional
                )
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            Card(
                shape = RoundedCornerShape(0.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .then(if (mapaCompleto) Modifier.weight(1f) else Modifier)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .then(if (mapaCompleto) Modifier.fillMaxSize() else Modifier.height(290.dp))
                ) {
                    AndroidView(
                        factory = { mapView },
                        modifier = Modifier.fillMaxSize()
                    )
                    IconButton(
                        onClick = { mapaCompleto = !mapaCompleto },
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(12.dp)
                            .size(44.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color.White)
                            .border(1.dp, BordeSuave, RoundedCornerShape(12.dp))
                    ) {
                        Icon(
                            imageVector = if (mapaCompleto) Icons.Filled.FullscreenExit else Icons.Filled.Fullscreen,
                            contentDescription = if (mapaCompleto) "Salir de pantalla completa" else "Ver mapa a pantalla completa",
                            tint = AzulInstitucional
                        )
                    }
                }
            }

            if (!mapaCompleto && !state.permisosConcedidos) {
                AvisoPermiso(
                    gpsActivado = state.gpsActivado,
                    onPedirPermiso = {
                        permisoLauncher.launch(
                            arrayOf(
                                Manifest.permission.ACCESS_FINE_LOCATION,
                                Manifest.permission.ACCESS_COARSE_LOCATION
                            )
                        )
                    },
                    onAbrirAjustes = {
                        context.startActivity(Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS))
                    }
                )
            } else if (!mapaCompleto && !state.gpsActivado) {
                AvisoGps(
                    onAbrirAjustes = {
                        context.startActivity(Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS))
                    }
                )
            }

            if (!mapaCompleto) {
                BarraEstado(state, viewModel::refrescar)
            }

            if (!mapaCompleto && (!state.dbPropiaDisponible || !state.zbeDisponible)) {
                AvisoDatosLocales(
                    dbPropia = state.dbPropiaDisponible,
                    zbe = state.zbeDisponible
                )
            }

            if (mapaCompleto) {
                // El mapa ocupa el espacio disponible; el resto de la pantalla queda oculto.
            } else if (state.cargando) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator()
                }
            } else if (state.resultado.grupos.isEmpty()) {
                SinDatos(state)
            } else {
                LazyColumn(
                    state = listState,
                    modifier = Modifier.weight(1f),
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(
                        start = 14.dp,
                        end = 14.dp,
                        top = 10.dp,
                        bottom = 20.dp
                    ),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    state.resultado.grupos.forEach { grupo ->
                        item(key = "provincia-${grupo.provincia}") {
                            CabeceraProvincia(grupo, state.ubicacion, evaluator)
                        }
                        items(
                            items = grupo.restricciones,
                            key = { "${grupo.provincia}-${it.id}" }
                        ) { restriccion ->
                            TarjetaRestriccion(
                                restriccion = restriccion,
                                ubicacion = state.ubicacion,
                                evaluator = evaluator,
                                seleccionada = "${grupo.provincia}-${restriccion.id}" == restriccionSeleccionada,
                                onAbrirFuente = { url ->
                                    if (url.isNotBlank()) {
                                        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
                                    }
                                }
                            )
                        }
                    }
                }
            }
        }
    }

    if (state.mostrarAlertaAdr) {
        AlertaAdrDialog(
            restricciones = state.resultado.alertaAdr,
            onDismiss = viewModel::descartarAlertaAdr
        )
    } else if (state.mostrarAlerta) {
        AlertaActualDialog(
            restricciones = state.resultado.alertaActual,
            dentroZbe = state.resultado.dentroDeZbe,
            onDismiss = viewModel::descartarAlerta
        )
    }
}

@Composable
private fun AlertaAdrDialog(
    restricciones: List<RestriccionCirculacion>,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Restricción ADR activa hoy") },
        text = {
            Column(
                modifier = Modifier
                    .heightIn(max = 420.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    "Restricción para mercancías peligrosas (ADR). Revisa el horario y el ámbito antes de circular.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextoSecundario
                )
                restricciones.forEach { restriccion ->
                    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text(
                            restriccion.carretera ?: restriccion.provincia ?: "Ámbito nacional",
                            fontWeight = FontWeight.SemiBold
                        )
                        restriccion.descripcion?.let {
                            Text(it, style = MaterialTheme.typography.bodySmall)
                        }
                        Text(
                            restriccion.condicionesTexto.orEmpty(),
                            style = MaterialTheme.typography.labelSmall,
                            color = TextoSecundario
                        )
                    }
                    HorizontalDivider(color = BordeSuave)
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Entendido") }
        }
    )
}

@Composable
private fun AvisoPermiso(
    gpsActivado: Boolean,
    onPedirPermiso: () -> Unit,
    onAbrirAjustes: () -> Unit
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = AzulClaro),
        shape = RoundedCornerShape(0.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.MyLocation, contentDescription = null, tint = AzulInstitucional)
                Spacer(Modifier.width(8.dp))
                Text(
                    "Activa la ubicación para ver restricciones cercanas",
                    fontWeight = FontWeight.SemiBold,
                    color = AzulInstitucional
                )
            }
            Text(
                "Sin ubicación se muestran las restricciones agrupadas por provincia, pero no se puede comprobar si afectan a tu vía.",
                style = MaterialTheme.typography.bodySmall,
                color = AzulInstitucional
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = onPedirPermiso) { Text("Conceder permiso") }
                if (!gpsActivado) {
                    OutlinedButton(onClick = onAbrirAjustes) { Text("Activar GPS") }
                }
            }
        }
    }
}

@Composable
private fun AvisoGps(onAbrirAjustes: () -> Unit) {
    Card(
        colors = CardDefaults.cardColors(containerColor = Color(0xFFFFF3E0)),
        shape = RoundedCornerShape(0.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(Icons.Filled.Warning, contentDescription = null, tint = COLOR_DGT)
            Spacer(Modifier.width(8.dp))
            Column(Modifier.weight(1f)) {
                Text("La ubicación del dispositivo está desactivada", fontWeight = FontWeight.SemiBold)
                Text(
                    "Actívala para detectar restricciones en tu vía actual.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextoSecundario
                )
            }
            TextButton(onClick = onAbrirAjustes) { Text("Ajustes") }
        }
    }
}

@Composable
private fun AvisoDatosLocales(dbPropia: Boolean, zbe: Boolean) {
    val mensaje = when {
        !dbPropia && !zbe -> "No hay base propia ni ZBE empaquetada. Se muestran solo datos DATEX."
        !dbPropia -> "Sin base propia revisada; se muestran ZBE y datos DATEX."
        else -> "Base ZBE no disponible. Se muestran la base propia y los datos DATEX."
    }
    Row(
        Modifier
            .fillMaxWidth()
            .background(Color(0xFFFFF8E1))
            .padding(horizontal = 14.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(Icons.Filled.Info, contentDescription = null, tint = COLOR_DGT, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(8.dp))
        Text(mensaje, style = MaterialTheme.typography.bodySmall, color = TextoSecundario)
    }
}

@Composable
private fun BarraEstado(state: RestriccionesUiState, onRefrescar: () -> Unit) {
    Column(
        Modifier
            .fillMaxWidth()
            .background(Color.White)
            .padding(horizontal = 14.dp, vertical = 8.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Filled.Info, contentDescription = null, tint = AzulInstitucional, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text(
                text = state.provinciaActual?.let { "Provincia: $it" } ?: "Provincia no detectada",
                style = MaterialTheme.typography.bodySmall,
                color = TextoSecundario,
                modifier = Modifier.weight(1f)
            )
            Text(
                text = textoActualizacion(state.fechaDatex),
                style = MaterialTheme.typography.labelSmall,
                color = TextoSecundario
            )
            Spacer(Modifier.width(6.dp))
            Text(
                text = "Actualizar",
                style = MaterialTheme.typography.labelMedium,
                color = AzulInstitucional,
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .clickable(onClick = onRefrescar)
                    .padding(horizontal = 6.dp, vertical = 3.dp)
            )
        }
        state.aviso?.let {
            Text(
                text = it,
                style = MaterialTheme.typography.labelSmall,
                color = COLOR_DGT,
                modifier = Modifier.padding(top = 2.dp, start = 26.dp)
            )
        }
        state.error?.let {
            Text(
                text = it,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.error,
                modifier = Modifier.padding(top = 2.dp, start = 26.dp)
            )
        }
    }
    HorizontalDivider(color = BordeSuave)
}

@Composable
private fun ColumnScope.SinDatos(state: RestriccionesUiState) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .weight(1f)
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(
                Icons.Filled.Info,
                contentDescription = null,
                tint = TextoSecundario,
                modifier = Modifier.size(38.dp)
            )
            Spacer(Modifier.height(8.dp))
            Text(
                if (state.actualizandoDatex) "Cargando restricciones…" else "No hay restricciones para mostrar",
                color = TextoSecundario
            )
            if (state.fechaDatex == null) {
                Spacer(Modifier.height(4.dp))
                Text(
                    "Pulsa Actualizar para consultar los datos DATEX.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextoSecundario
                )
            }
        }
    }
}

@Composable
private fun CabeceraProvincia(
    grupo: GrupoProvincia,
    ubicacion: UbicacionActual?,
    evaluator: RestriccionEvaluator
) {
    val distanciaMinima = if (ubicacion == null) null else grupo.restricciones.mapNotNull {
        evaluator.distanciaA(it, ubicacion.lat, ubicacion.lon)
    }.minOrNull()
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = grupo.provincia,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = AzulInstitucional,
            modifier = Modifier.weight(1f)
        )
        Text(
            text = "${grupo.restricciones.size} restricción(es)" +
                (distanciaMinima?.let { " · ${formatearDistancia(it)}" } ?: ""),
            style = MaterialTheme.typography.labelSmall,
            color = TextoSecundario
        )
    }
}

@Composable
private fun TarjetaRestriccion(
    restriccion: RestriccionCirculacion,
    ubicacion: UbicacionActual?,
    evaluator: RestriccionEvaluator,
    seleccionada: Boolean,
    onAbrirFuente: (String) -> Unit
) {
    val distancia = ubicacion?.let { evaluator.distanciaA(restriccion, it.lat, it.lon) }
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (seleccionada) AzulClaro.copy(alpha = 0.45f) else Color.White
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        modifier = Modifier
            .fillMaxWidth()
            .then(
                if (seleccionada) Modifier.border(1.5.dp, AzulInstitucional, RoundedCornerShape(16.dp))
                else Modifier
            )
    ) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                EtiquetaOrigen(restriccion.origen)
                Spacer(Modifier.width(8.dp))
                Text(
                    text = restriccion.accesoCiudad
                        ?: restriccion.carretera
                        ?: restriccion.tipo.etiqueta,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.weight(1f),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                distancia?.let {
                    Text(
                        text = formatearDistancia(it),
                        style = MaterialTheme.typography.labelSmall,
                        color = if (it <= 2000) MaterialTheme.colorScheme.error else TextoSecundario
                    )
                }
            }

            Text(
                text = listOfNotNull(
                    restriccion.tipo.etiqueta,
                    restriccion.subtipo,
                    restriccion.municipio?.takeIf { it != restriccion.accesoCiudad }
                ).distinct().joinToString(" · "),
                style = MaterialTheme.typography.bodySmall,
                color = TextoSecundario
            )

            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                restriccion.sentido?.let { Text("Sentido: $it", style = MaterialTheme.typography.labelSmall, color = TextoSecundario) }
                restriccion.kmInicio?.let {
                    Text(
                        "Km ${formatearNumero(it)}" + (restriccion.kmFin?.let { fin -> "-${formatearNumero(fin)}" } ?: ""),
                        style = MaterialTheme.typography.labelSmall,
                        color = TextoSecundario
                    )
                }
            }

            if (restriccion.descripcion?.isNotBlank() == true) {
                Text(
                    text = restriccion.descripcion,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            Text(
                text = restriccion.textoVehiculos(),
                style = MaterialTheme.typography.labelMedium,
                color = AzulInstitucional
            )

            restriccion.condicionesTexto?.takeIf { it.isNotBlank() }?.let {
                Text(
                    text = "Condiciones: $it",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextoSecundario
                )
            }
            if (restriccion.poligono == null && restriccion.coordenadaInicio == null) {
                Text(
                    text = "Sin geometría; consulta la fuente para conocer la ubicación exacta.",
                    style = MaterialTheme.typography.labelSmall,
                    color = COLOR_DGT
                )
            }
            if (restriccion.horarios.isNotEmpty()) {
                Text(
                    text = restriccion.horarios.joinToString(" · ") {
                        "${it.periodo}: ${it.horaInicio.format(HORA)}-${it.horaFin.format(HORA)}"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = TextoSecundario
                )
            }
            if (!restriccion.evaluacionAutomatica && restriccion.origen == OrigenRestriccion.ZBE) {
                Text(
                    "Condiciones complejas: consulta la fuente municipal.",
                    style = MaterialTheme.typography.labelSmall,
                    color = COLOR_DGT
                )
            }

            restriccion.urlFuente?.takeIf { it.isNotBlank() }?.let { url ->
                Text(
                    text = "Ver fuente",
                    style = MaterialTheme.typography.labelMedium,
                    color = AzulInstitucional,
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .clickable { onAbrirFuente(url) }
                        .padding(vertical = 2.dp)
                )
            }
        }
    }
}

@Composable
private fun EtiquetaOrigen(origen: OrigenRestriccion) {
    val color = colorOrigen(origen)
    Surface(
        color = color.copy(alpha = 0.12f),
        shape = RoundedCornerShape(7.dp)
    ) {
        Text(
            text = origen.etiqueta,
            style = MaterialTheme.typography.labelSmall,
            color = color,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
        )
    }
}

@Composable
private fun AlertaActualDialog(
    restricciones: List<RestriccionCirculacion>,
    dentroZbe: Boolean,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(if (dentroZbe) "Estás dentro de una ZBE" else "Restricción en tu ubicación")
        },
        text = {
            Column(
                modifier = Modifier
                    .heightIn(max = 420.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                restricciones.forEach { restriccion ->
                    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            EtiquetaOrigen(restriccion.origen)
                            Spacer(Modifier.width(8.dp))
                            Text(
                                restriccion.accesoCiudad ?: restriccion.carretera
                                    ?: restriccion.tipo.etiqueta,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                        Text(
                            listOfNotNull(restriccion.tipo.etiqueta, restriccion.descripcion)
                                .distinct().joinToString(" · "),
                            style = MaterialTheme.typography.bodySmall
                        )
                        Text(
                            restriccion.textoVehiculos(),
                            style = MaterialTheme.typography.labelSmall,
                            color = AzulInstitucional
                        )
                        restriccion.condicionesTexto?.takeIf { it.isNotBlank() }?.let {
                            Text("Condiciones: $it", style = MaterialTheme.typography.labelSmall)
                        }
                        if (restriccion.horarios.isNotEmpty()) {
                            Text(
                                restriccion.horarios.joinToString(" · ") {
                                    "${it.periodo}: ${it.horaInicio.format(HORA)}-${it.horaFin.format(HORA)}"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = TextoSecundario
                            )
                        }
                    }
                    HorizontalDivider(color = BordeSuave)
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Entendido") }
        }
    )
}

private fun actualizarMapa(
    mapView: MapView,
    context: Context,
    state: RestriccionesUiState,
    evaluator: RestriccionEvaluator,
    onSeleccionarRestriccion: (String) -> Unit
) {
    mapView.overlays.clear()
    mapView.overlays.add(CopyrightOverlay(context))

    state.ubicacion?.let { ubicacion ->
        val marcador = Marker(mapView).apply {
            position = GeoPoint(ubicacion.lat, ubicacion.lon)
            setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_CENTER)
            icon = iconoMapa(context, IconoMarcador.MY_LOCATION, ColorMarcador.AZUL)
            title = "Tu ubicación"
            snippet = ubicacion.precisionMetros?.let { "Precisión aproximada: ${it.toInt()} m" }
            infoWindow = RestriccionInfoWindow(
                mapView = mapView,
                titulo = title,
                incidencia = snippet
            )
        }
        mapView.overlays.add(marcador)
    }

    state.resultado.grupos.flatMap { grupo ->
        grupo.restricciones.map { restriccion ->
            "${grupo.provincia}-${restriccion.id}" to restriccion
        }
    }.forEach { (key, restriccion) ->
        val color = colorOrigen(restriccion.origen)

        val poligono = restriccion.poligono
        if (poligono != null && poligono.size >= 3) {
            val overlay = Polygon(mapView).apply {
                points = poligono.map { GeoPoint(it.lat, it.lon) }
                fillColor = color.copy(alpha = 0.20f).toArgb()
                strokeColor = color.copy(alpha = 0.85f).toArgb()
                strokeWidth = 2.5f
                title = restriccion.accesoCiudad ?: restriccion.nombreParaMapa()
                snippet = restriccion.textoVehiculos()
                infoWindow = infoWindowRestriccion(mapView, restriccion, onSeleccionarRestriccion, key)
            }
            mapView.overlays.add(overlay)
            GeoUtils.centroidePoligono(poligono)?.let { centro ->
                val estilo = estiloMarcador(
                    restriccion.tipo, restriccion.origen, restriccion.subtipo, restriccion.descripcion, esTramo = false
                )
                val marcadorArea = Marker(mapView).apply {
                    position = GeoPoint(centro.lat, centro.lon)
                    aplicarEstilo(context, estilo)
                    title = restriccion.accesoCiudad ?: restriccion.nombreParaMapa()
                    snippet = restriccion.textoVehiculos()
                    infoWindow = infoWindowRestriccion(mapView, restriccion, onSeleccionarRestriccion, key)
                }
                mapView.overlays.add(marcadorArea)
            }
            return@forEach
        }

        val inicio = restriccion.coordenadaInicio
        val fin = restriccion.coordenadaFin
        if (inicio != null && fin != null) {
            val linea = Polyline(mapView).apply {
                setPoints(listOf(GeoPoint(inicio.lat, inicio.lon), GeoPoint(fin.lat, fin.lon)))
                this.color = color.toArgb()
                width = 5.0f
                title = restriccion.nombreParaMapa()
                infoWindow = infoWindowRestriccion(mapView, restriccion, onSeleccionarRestriccion, key)
            }
            mapView.overlays.add(linea)
        }
        (inicio ?: fin)?.let { punto ->
            val esTramo = (inicio != null && fin != null) ||
                (restriccion.kmInicio != null && restriccion.kmFin != null)
            val estilo = estiloMarcador(
                restriccion.tipo, restriccion.origen, restriccion.subtipo, restriccion.descripcion, esTramo
            )
            val marcador = Marker(mapView).apply {
                position = GeoPoint(punto.lat, punto.lon)
                aplicarEstilo(context, estilo)
                title = restriccion.nombreParaMapa()
                snippet = listOfNotNull(
                    restriccion.tipo.etiqueta,
                    restriccion.sentido,
                    restriccion.descripcion
                ).joinToString(" · ")
                infoWindow = infoWindowRestriccion(mapView, restriccion, onSeleccionarRestriccion, key)
            }
            mapView.overlays.add(marcador)
        }
    }
}

private fun infoWindowRestriccion(
    mapView: MapView,
    restriccion: RestriccionCirculacion,
    onSeleccionarRestriccion: (String) -> Unit,
    key: String
) = RestriccionInfoWindow(
    mapView = mapView,
    titulo = restriccion.nombreParaMapa(),
    tipo = restriccion.tipo.etiqueta,
    sentido = restriccion.sentido,
    incidencia = restriccion.descripcion,
    onVerEnListado = { onSeleccionarRestriccion(key) }
)

private fun Marker.aplicarEstilo(context: Context, estilo: EstiloMarcador) {
    icon = iconoMapa(context, estilo.icono, estilo.color)
    setAnchor(
        Marker.ANCHOR_CENTER,
        if (estilo.anclaje == AnclajeMarcador.BASE) Marker.ANCHOR_BOTTOM else Marker.ANCHOR_CENTER
    )
}

/** Renderiza el vector a bitmap de 32dp teñido, para que osmdroid lo dibuje con tamaño fijo. */
private fun iconoMapa(context: Context, icono: IconoMarcador, color: ColorMarcador): BitmapDrawable {
    val recurso = when (icono) {
        IconoMarcador.LOCATION_ON -> R.drawable.location_on_24
        IconoMarcador.PIN_DROP -> R.drawable.pin_drop_24
        IconoMarcador.SHIELD_RADAR -> R.drawable.shield_radar_24
        IconoMarcador.CAR_CRASH -> R.drawable.car_crash_24
        IconoMarcador.CONSTRUCTION -> R.drawable.construction_24
        IconoMarcador.SCALE -> R.drawable.scale_24
        IconoMarcador.WIDTH_NORMAL -> R.drawable.width_normal_24
        IconoMarcador.HEIGHT -> R.drawable.height_24
        IconoMarcador.STRAIGHTEN -> R.drawable.straighten_24
        IconoMarcador.SPEED -> R.drawable.speed_24
        IconoMarcador.BLOCK -> R.drawable.block_24
        IconoMarcador.DANGEROUS -> R.drawable.dangerous_24
        IconoMarcador.EVENT -> R.drawable.event_24
        IconoMarcador.SWAP_HORIZ -> R.drawable.swap_horiz_24
        IconoMarcador.WARNING -> R.drawable.warning_24
        IconoMarcador.MY_LOCATION -> R.drawable.my_location_24
    }
    val colorCompose = when (color) {
        ColorMarcador.AZUL -> AzulInstitucional
        ColorMarcador.VERDE -> VerdeEstado
        ColorMarcador.ROJO -> RojoEstado
    }
    val px = (32 * context.resources.displayMetrics.density).toInt()
    val vector = context.getDrawable(recurso)!!.mutate()
    vector.setTint(colorCompose.toArgb())
    val bitmap = Bitmap.createBitmap(px, px, Bitmap.Config.ARGB_8888)
    vector.setBounds(0, 0, px, px)
    vector.draw(Canvas(bitmap))
    return BitmapDrawable(context.resources, bitmap)
}

private fun RestriccionCirculacion.nombreParaMapa(): String =
    accesoCiudad ?: carretera ?: "${tipo.etiqueta} ${municipio.orEmpty()}".trim()

private fun colorOrigen(origen: OrigenRestriccion): Color = when (origen) {
    OrigenRestriccion.PROPIA -> COLOR_PROPIA
    OrigenRestriccion.ZBE -> COLOR_ZBE
    OrigenRestriccion.DGT -> COLOR_DGT
    OrigenRestriccion.SCT -> COLOR_SCT
    OrigenRestriccion.DT_GV -> COLOR_DT_GV
}

private fun formatearDistancia(metros: Double): String =
    if (metros < 1000) "${metros.toInt()} m" else String.format(Locale.US, "%.1f km", metros / 1000.0)

private fun formatearNumero(valor: Double): String =
    if (valor == valor.toLong().toDouble()) valor.toLong().toString()
    else String.format(Locale.US, "%.1f", valor)

private fun textoActualizacion(epochMillis: Long?): String {
    if (epochMillis == null) return "Sin datos DATEX"
    val hora = Instant.ofEpochMilli(epochMillis)
        .atZone(ZoneId.systemDefault())
        .format(DateTimeFormatter.ofPattern("HH:mm"))
    return "Actualizado $hora"
}

private val HORA: DateTimeFormatter = DateTimeFormatter.ofPattern("HH:mm")

private fun Color.toArgb(): Int = android.graphics.Color.argb(
    (alpha * 255).toInt(),
    (red * 255).toInt(),
    (green * 255).toInt(),
    (blue * 255).toInt()
)
