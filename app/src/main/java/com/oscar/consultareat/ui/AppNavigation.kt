package com.oscar.consultareat.ui

import android.util.Log
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.ListAlt
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.ListAlt
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.tween
import kotlinx.coroutines.delay
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.oscar.consultareat.RgtRepository
import com.oscar.consultareat.data.api.ReatApiClient
import com.oscar.consultareat.data.api.ReatApiConfig
import com.oscar.consultareat.data.cache.HistorialCache
import com.oscar.consultareat.data.client.RgtClient
import com.oscar.consultareat.ui.acercade.AcercaDeScreen
import com.oscar.consultareat.ui.adr.AdrScreen
import com.oscar.consultareat.ui.adr.AdrCalculo1000PuntosScreen
import com.oscar.consultareat.ui.adr.AdrConsultaOnuScreen
import com.oscar.consultareat.ui.baremo.BaremoScreen
import com.oscar.consultareat.ui.baremo.BaremoViewModel
import com.oscar.consultareat.ui.baremo.BaremoViewModelFactory
import com.oscar.consultareat.ui.consulta.ConsultaScreen
import com.oscar.consultareat.ui.excepciones.ExcepcionesScreen
import com.oscar.consultareat.ui.historial.HistorialScreen
import com.oscar.consultareat.ui.inspeccion.InspeccionTransEscolarScreen
import com.oscar.consultareat.ui.inspeccion.InspeccionInternaScreen
import com.oscar.consultareat.LocalNfcReaderController
import com.oscar.consultareat.ui.coeficiente.CoeficienteCaracteristicoScreen
import com.oscar.consultareat.ui.impresora.BluetoothPrinterScreen
import com.oscar.consultareat.ui.inicio.PantallaPrincipal
import com.oscar.consultareat.ui.radiactivos.RadiactivosScreen
import com.oscar.consultareat.ui.restricciones.RestriccionesScreen
import com.oscar.consultareat.ui.resultado.ResultadoScreen
import com.oscar.consultareat.ui.theme.AzulInstitucional
import com.oscar.consultareat.ui.theme.TextoSecundario
import com.oscar.consultareat.ui.viewmodel.ConsultaViewModel
import com.oscar.consultareat.ui.viewmodel.ConsultaViewModelFactory
import com.oscar.consultareat.ui.viewmodel.UiState
import java.io.File
import kotlin.math.cos
import kotlin.math.sin

private const val TAG = "ConsultaREAT.Navigation"

private const val RUTA_INICIO = "inicio"
private const val RUTA_CONSULTAS = "consultas"
private const val RUTA_HISTORIAL = "historial"
private const val RUTA_RESTRICCIONES = "restricciones"
private const val RUTA_EXCEPCIONES = "excepciones"
private const val RUTA_INSPECCION_TRANS_ESCOLAR = "inspeccion-trans-escolar"
private const val RUTA_INSPECCION_INTERNA = "inspeccion-interna"
private const val RUTA_ADR = "adr"
private const val RUTA_ADR_CONSULTA_ONU = "adr-consulta-onu"
private const val RUTA_ADR_CALCULO_1000 = "adr-calculo-1000"
private const val RUTA_RADIOACTIVOS = "radiactivos"
private const val RUTA_BAREMO = "baremo"
private const val RUTA_ACERCADE = "acercade"
private const val RUTA_IMPRESORA_BLUETOOTH = "impresora-bluetooth"
private const val RUTA_COEFICIENTE = "coeficiente-caracteristico"

private val RUTAS_ADR = setOf(
    RUTA_ADR,
    RUTA_ADR_CONSULTA_ONU,
    RUTA_ADR_CALCULO_1000,
    RUTA_RADIOACTIVOS
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppNavigation(
    modifier: Modifier = Modifier,
    onOpenPdf: (File) -> Unit = {},
    onSharePdf: (File) -> Unit = {}
) {
    val navController = rememberNavController()
    val context = LocalContext.current

    val repository = remember {
        val apiConfig = ReatApiConfig.desdeRecursos(context)
        RgtRepository(
            client = RgtClient(apiClient = ReatApiClient(apiConfig)),
            cache = HistorialCache(context)
        )
    }
    val viewModelFactory = remember { ConsultaViewModelFactory(repository) }
    val viewModel: ConsultaViewModel = viewModel(factory = viewModelFactory)
    val baremoViewModelFactory = remember { BaremoViewModelFactory(context.applicationContext) }
    val baremoViewModel: BaremoViewModel = viewModel(factory = baremoViewModelFactory)
    val uiState by viewModel.uiState.collectAsState()
    val baremoState by baremoViewModel.uiState.collectAsState()
    val historial by viewModel.historial.collectAsState(initial = emptyList())
    val avisoDuplicado by viewModel.avisoDuplicado.collectAsState()
    val avisoSinResultados by viewModel.avisoSinResultados.collectAsState()

    val backStackEntry by navController.currentBackStackEntryAsState()
    val pantallaActual = backStackEntry?.destination?.route

    var mostrarComentario by remember { mutableStateOf(false) }
    var textoComentario by remember { mutableStateOf("") }
    var mostrarAvisoImportante by remember { mutableStateOf(false) }

    LaunchedEffect(uiState) {
        Log.d(TAG, "uiState cambiado: ${uiState::class.simpleName}, pantallaActual=$pantallaActual")
        if (uiState is UiState.Success && pantallaActual == RUTA_INICIO) {
            Log.d(TAG, "Navegando a consultas")
            navController.navigate(RUTA_CONSULTAS) { launchSingleTop = true }
        }
    }

    Scaffold(
        bottomBar = {
            if (pantallaActual != RUTA_INICIO) {
                BarraInferior(
                    pantallaActual = pantallaActual,
                    onSelect = { ruta ->
                        if (ruta == RUTA_INICIO) {
                            // Volver a la pantalla raíz debe desapilar la pantalla actual.
                            if (!navController.popBackStack(RUTA_INICIO, inclusive = false)) {
                                navController.navigate(RUTA_INICIO) {
                                    launchSingleTop = true
                                }
                            }
                        } else {
                            navController.navigate(ruta) {
                                popUpTo(navController.graph.startDestinationId) { saveState = true }
                                launchSingleTop = true
                                restoreState = true
                            }
                        }
                    },
                    onNuevaConsulta = {
                        viewModel.nuevaConsulta()
                        navController.navigate(RUTA_CONSULTAS) {
                            popUpTo(navController.graph.startDestinationId) { inclusive = true }
                            launchSingleTop = true
                        }
                    },
                    esPantallaAdr = pantallaActual in RUTAS_ADR,
                    onRadiactivos = {
                        navController.navigate(RUTA_RADIOACTIVOS) {
                            popUpTo(RUTA_ADR)
                            launchSingleTop = true
                        }
                    },
                    onNuevaConsultaOnu = {
                        navController.navigate(RUTA_ADR_CONSULTA_ONU) {
                            popUpTo(RUTA_ADR)
                            launchSingleTop = true
                        }
                    },
                    onNuevoCalculo = {
                        navController.navigate(RUTA_ADR_CALCULO_1000) {
                            popUpTo(RUTA_ADR)
                            launchSingleTop = true
                        }
                    }
                )
            }
        },
        modifier = modifier
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = RUTA_INICIO,
            modifier = Modifier.padding(innerPadding)
        ) {
            composable(RUTA_INICIO) {
                PantallaPrincipal(
                    onConsultas = { navController.navigate(RUTA_CONSULTAS) { launchSingleTop = true } },
                    onHistorial = { navController.navigate(RUTA_HISTORIAL) { launchSingleTop = true } },
                    onRestricciones = { navController.navigate(RUTA_RESTRICCIONES) { launchSingleTop = true } },
                    onExcepciones = { navController.navigate(RUTA_EXCEPCIONES) { launchSingleTop = true } },
                    onInspeccionTransEscolar = {
                        viewModel.nuevaConsulta()
                        navController.navigate(RUTA_INSPECCION_TRANS_ESCOLAR) { launchSingleTop = true }
                    },
                    onAdr = { navController.navigate(RUTA_ADR) { launchSingleTop = true } },
                    onBaremo = { navController.navigate(RUTA_BAREMO) { launchSingleTop = true } },
                    onCoeficiente = { navController.navigate(RUTA_COEFICIENTE) { launchSingleTop = true } },
                    onAcercaDe = { navController.navigate(RUTA_ACERCADE) { launchSingleTop = true } }
                )
            }
            composable(RUTA_CONSULTAS) {
                if (uiState is UiState.Success || uiState is UiState.Error || uiState is UiState.Loading) {
                    ResultadoScreen(
                        uiState = uiState,
                        onBack = {
                            viewModel.volverAlFormulario()
                            navController.navigate(RUTA_INICIO) { launchSingleTop = true }
                        }
                    )
                } else {
                    ConsultaScreen(
                        uiState = uiState,
                        onConsultar = { viewModel.ejecutarConsulta(it) },
                        onResultadoHtmlObtenido = { html, tipo -> viewModel.parsearHtmlResultado(html, tipo) },
                        onVolverFormulario = { viewModel.volverAlFormulario() }
                    )
                }
            }
            composable(RUTA_HISTORIAL) {
                HistorialScreen(
                    historial = historial,
                    onBack = { navController.navigate(RUTA_INICIO) { launchSingleTop = true } },
                    onItemClick = { item ->
                        viewModel.mostrarHistorialItem(item)
                        navController.navigate(RUTA_CONSULTAS) { launchSingleTop = true }
                    },
                    onItemDelete = { viewModel.eliminarHistorial(it) }
                )
            }
            composable(RUTA_RESTRICCIONES) {
                RestriccionesScreen(
                    onBack = { navController.navigate(RUTA_INICIO) { launchSingleTop = true } }
                )
            }
            composable(RUTA_EXCEPCIONES) {
                ExcepcionesScreen(
                    onBack = { navController.navigate(RUTA_INICIO) { launchSingleTop = true } }
                )
            }
            composable(RUTA_INSPECCION_TRANS_ESCOLAR) {
                InspeccionTransEscolarScreen(
                    uiState = uiState,
                    onConsultar = viewModel::ejecutarConsulta,
                    onResultadoHtmlObtenido = { html, tipo -> viewModel.parsearHtmlResultado(html, tipo) },
                    onBack = {
                        viewModel.nuevaConsulta()
                        navController.navigate(RUTA_INICIO) { launchSingleTop = true }
                    },
                    onAbrirConfiguracionImpresora = {
                        navController.navigate(RUTA_IMPRESORA_BLUETOOTH)
                    },
                    onAbrirInspeccionInterna = {
                        navController.navigate(RUTA_INSPECCION_INTERNA)
                    },
                    historial = historial,
                    onImportarHistorial = { item ->
                        viewModel.mostrarHistorialItem(item)
                    },
                    onImprimirActa = { resultado ->
                        // La impresión se maneja en la propia screen donde tenemos acceso al contexto
                    }
                )
            }
            composable(RUTA_INSPECCION_INTERNA) {
                val nfcController = LocalNfcReaderController.current
                InspeccionInternaScreen(
                    resultado = (uiState as? UiState.Success)?.resultado,
                    onBack = { navController.popBackStack() },
                    onLeerConductor = {
                        nfcController.enableNfcReaderModeForDniRead()
                    },
                    onSharePdf = { data ->
                        Log.d(TAG, "Generación PDF interna pendiente de conectar")
                    }
                )
            }
            composable(RUTA_ADR) {
                AdrScreen(
                    onBack = { navController.popBackStack() },
                    onConsultaOnuClick = {
                        navController.navigate(RUTA_ADR_CONSULTA_ONU) { launchSingleTop = true }
                    },
                    onCalculo1000PuntosClick = {
                        navController.navigate(RUTA_ADR_CALCULO_1000) { launchSingleTop = true }
                    },
                    onRadiactivosClick = {
                        navController.navigate(RUTA_RADIOACTIVOS) { launchSingleTop = true }
                    }
                )
            }
            composable(RUTA_RADIOACTIVOS) {
                RadiactivosScreen(
                    onBack = { navController.popBackStack() }
                )
            }
            composable(RUTA_ADR_CONSULTA_ONU) {
                AdrConsultaOnuScreen(
                    onBack = { navController.popBackStack() }
                )
            }
            composable(RUTA_ADR_CALCULO_1000) {
                AdrCalculo1000PuntosScreen(
                    onBack = { navController.popBackStack() }
                )
            }
            composable(RUTA_BAREMO) {
                BaremoScreen(
                    state = baremoState,
                    onBack = { navController.navigate(RUTA_INICIO) { launchSingleTop = true } },
                    onSearchChange = baremoViewModel::actualizarBusqueda,
                    onSeverityChange = baremoViewModel::seleccionarGravedad,
                    onIndexChange = baremoViewModel::seleccionarIndice,
                    onRetry = baremoViewModel::reintentar
                )
            }
            composable(RUTA_ACERCADE) {
                AcercaDeScreen(
                    onBack = { navController.navigate(RUTA_INICIO) { launchSingleTop = true } }
                )
            }
            composable(RUTA_IMPRESORA_BLUETOOTH) {
                BluetoothPrinterScreen(
                    onBackClick = { navController.popBackStack() }
                )
            }
            composable(RUTA_COEFICIENTE) {
                CoeficienteCaracteristicoScreen(
                    onBack = { navController.popBackStack() }
                )
            }
        }
    }

    avisoDuplicado?.let { mensaje ->
        AlertDialog(
            onDismissRequest = { viewModel.avisoDuplicadoConsumido() },
            title = { Text("Aviso") },
            text = { Text(mensaje) },
            confirmButton = {
                TextButton(onClick = { viewModel.avisoDuplicadoConsumido() }) {
                    Text("Aceptar")
                }
            }
        )
    }

var tituloRojo by remember { mutableStateOf(true) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(1500)
            tituloRojo = !tituloRojo
        }
    }
    val colorTitulo: Color = if (tituloRojo) Color.Red else Color.Black

    AnimatedVisibility(visible = mostrarAvisoImportante) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .background(Color.Red.copy(alpha = 0.10f))
                    .clip(RoundedCornerShape(16.dp))
                    .padding(10.dp)
            ) {
                AlertDialog(
                    onDismissRequest = { mostrarAvisoImportante = false },
                    title = {
                        Text(
                            text = "IMPORTANTE",
                            style = MaterialTheme.typography.headlineSmall,
                            color = colorTitulo,
                            fontWeight = FontWeight.Bold
                        )
                    },
                    text = {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = buildAnnotatedString {
                                    withStyle(SpanStyle(fontWeight = FontWeight.Bold)) {
                                        append("TIEMPO: ")
                                    }
                                    append("No pierda tiempo inspeccionando el transporte; a más tiempo, mayor exposición radiactiva.")
                                },
                                style = MaterialTheme.typography.bodyMedium
                            )
                            Text(
                                text = buildAnnotatedString {
                                    withStyle(SpanStyle(fontWeight = FontWeight.Bold)) {
                                        append("DISTANCIA: ")
                                    }
                                    append("Manténgase alejado del material susceptible de emitir radiación; si tiene dudas, haga fotografías y aumente la distancia al objeto.")
                                },
                                style = MaterialTheme.typography.bodyMedium
                            )
                            Text(
                                text = buildAnnotatedString {
                                    withStyle(SpanStyle(fontWeight = FontWeight.Bold)) {
                                        append("BLINDAJE: ")
                                    }
                                    append("Ponga entre usted y el objeto otros elementos que hagan de mampara; protéjase.")
                                },
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }
                    },
                    confirmButton = {
                        TextButton(onClick = { mostrarAvisoImportante = false }) {
                            Text("Aceptar")
                        }
                    }
                )
            }
        }
    }
avisoSinResultados?.let { mensaje ->
        AlertDialog(
            onDismissRequest = { viewModel.avisoSinResultadosConsumido() },
            title = { Text("Sin resultados") },
            text = { Text(mensaje) },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.avisoSinResultadosConsumido()
                    mostrarComentario = true
                }) {
                    Text("Añadir comentario")
                }
            },
            dismissButton = {
                TextButton(onClick = { viewModel.avisoSinResultadosConsumido() }) {
                    Text("Aceptar")
                }
            }
        )
    }

    if (mostrarComentario) {
        AlertDialog(
            onDismissRequest = {
                mostrarComentario = false
                textoComentario = ""
            },
            title = { Text("Comentario de la búsqueda") },
            text = {
                Column {
                    Text(
                        "Añade un comentario sobre esta búsqueda sin resultados (motivo, marca y modelo, empresa, actividad que realiza, etc.)."
                    )
                    Spacer(Modifier.height(12.dp))
                    OutlinedTextField(
                        value = textoComentario,
                        onValueChange = { textoComentario = it },
                        modifier = Modifier.fillMaxWidth(),
                        minLines = 4,
                        maxLines = 8,
                        placeholder = { Text("Escribe aquí tu comentario…") }
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.guardarComentario(textoComentario)
                    mostrarComentario = false
                    textoComentario = ""
                }) {
                    Text("Guardar")
                }
            },
            dismissButton = {
                TextButton(onClick = {
                    mostrarComentario = false
                    textoComentario = ""
                }) {
                    Text("Cancelar")
                }
            }
        )
    }
}

private val IconoRadiactivo: ImageVector by lazy {
    fun punto(radio: Float, anguloGrados: Double): Pair<Float, Float> {
        val rad = Math.toRadians(anguloGrados)
        val x = 12.0 + radio * cos(rad)
        val y = 12.0 + radio * sin(rad)
        return x.toFloat() to y.toFloat()
    }

    ImageVector.Builder(
        name = "Radioactive",
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f
    ).apply {
        path(fill = SolidColor(Color.Black)) {
            listOf(90.0, 210.0, -30.0).forEach { centro ->
                val inicio = punto(10f, centro - 32.5)
                val finExterior = punto(10f, centro + 32.5)
                val inicioInterior = punto(5f, centro - 32.5)
                val finInterior = punto(5f, centro + 32.5)
                moveTo(inicio.first, inicio.second)
                arcTo(10f, 10f, 0f, false, true, finExterior.first, finExterior.second)
                lineTo(finInterior.first, finInterior.second)
                arcTo(5f, 5f, 0f, false, false, inicioInterior.first, inicioInterior.second)
                close()
            }
            val radioPunto = 2.5f
            moveTo(12f - radioPunto, 12f)
            arcTo(radioPunto, radioPunto, 0f, false, true, 12f + radioPunto, 12f)
            arcTo(radioPunto, radioPunto, 0f, false, true, 12f - radioPunto, 12f)
            close()
        }
    }.build()
}

@Composable
private fun BarraInferior(
    pantallaActual: String?,
    onSelect: (String) -> Unit,
    onNuevaConsulta: () -> Unit,
    esPantallaAdr: Boolean = false,
    onRadiactivos: () -> Unit = {},
    onNuevaConsultaOnu: () -> Unit = {},
    onNuevoCalculo: () -> Unit = {}
) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        shadowElevation = 8.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(64.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            ElementoInferior(
                etiqueta = "Inicio",
                icono = if (pantallaActual == RUTA_INICIO) Icons.Filled.Home else Icons.Outlined.Home,
                seleccionado = pantallaActual == RUTA_INICIO,
                onClick = { onSelect(RUTA_INICIO) },
                modifier = Modifier.weight(1f)
            )
            if (esPantallaAdr) {
                ElementoInferior(
                    etiqueta = "Radiactivos",
                    icono = IconoRadiactivo,
                    seleccionado = pantallaActual == RUTA_RADIOACTIVOS,
                    onClick = onRadiactivos,
                    modifier = Modifier.weight(1f)
                )
                BotonNuevaConsulta(
                    onClick = onNuevaConsultaOnu,
                    contentDescription = "Nueva consulta ONU"
                )
                ElementoInferior(
                    etiqueta = "Calculadora",
                    icono = Icons.Filled.Calculate,
                    seleccionado = pantallaActual == RUTA_ADR_CALCULO_1000,
                    onClick = onNuevoCalculo,
                    modifier = Modifier.weight(1f)
                )
            } else {
                ElementoInferior(
                    etiqueta = "Consultas",
                    icono = if (pantallaActual == RUTA_CONSULTAS) Icons.Filled.ListAlt else Icons.Outlined.ListAlt,
                    seleccionado = pantallaActual == RUTA_CONSULTAS,
                    onClick = { onSelect(RUTA_CONSULTAS) },
                    modifier = Modifier.weight(1f)
                )
                BotonNuevaConsulta(
                    onClick = onNuevaConsulta,
                    contentDescription = "Nueva consulta"
                )
                ElementoInferior(
                    etiqueta = "Historial",
                    icono = if (pantallaActual == RUTA_HISTORIAL) Icons.Filled.History else Icons.Outlined.History,
                    seleccionado = pantallaActual == RUTA_HISTORIAL,
                    onClick = { onSelect(RUTA_HISTORIAL) },
                    modifier = Modifier.weight(1f)
                )
            }
            ElementoInferior(
                etiqueta = "Acerca de",
                icono = if (pantallaActual == RUTA_ACERCADE) Icons.Filled.Info else Icons.Outlined.Info,
                seleccionado = pantallaActual == RUTA_ACERCADE,
                onClick = { onSelect(RUTA_ACERCADE) },
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun RowScope.BotonNuevaConsulta(
    onClick: () -> Unit,
    contentDescription: String
) {
    androidx.compose.material3.IconButton(
        onClick = onClick,
        modifier = Modifier
            .weight(1f)
            .fillMaxHeight()
            .padding(horizontal = 4.dp)
    ) {
        Box(
            modifier = Modifier
                .size(50.dp)
                .clip(CircleShape)
                .background(AzulInstitucional),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Filled.Add,
                contentDescription = contentDescription,
                tint = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier.size(28.dp)
            )
        }
    }
}

@Composable
private fun ElementoInferior(
    etiqueta: String,
    icono: ImageVector,
    seleccionado: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = modifier
            .fillMaxHeight()
            .clickable(onClick = onClick)
    ) {
        Icon(
            imageVector = icono,
            contentDescription = etiqueta,
            tint = if (seleccionado) AzulInstitucional else TextoSecundario
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = etiqueta,
            style = MaterialTheme.typography.labelSmall,
            color = if (seleccionado) AzulInstitucional else TextoSecundario
        )
    }
}
