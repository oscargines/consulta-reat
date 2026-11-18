package com.oscar.consultareat.ui.radiactivos

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Error
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import androidx.lifecycle.viewmodel.compose.viewModel
import com.oscar.consultareat.data.radiactivos.CategoriaRadiactiva
import com.oscar.consultareat.data.radiactivos.EmisorContaminacion
import com.oscar.consultareat.data.radiactivos.EstadoFisicoRadiactivo
import com.oscar.consultareat.data.radiactivos.EstadoTransporteRadiactivo
import com.oscar.consultareat.data.radiactivos.EtiquetaRadiactiva
import com.oscar.consultareat.data.radiactivos.FormaRadiactiva
import com.oscar.consultareat.data.radiactivos.GrupoOnuRadiactivo
import com.oscar.consultareat.data.radiactivos.RadiactivoOnu
import com.oscar.consultareat.data.radiactivos.RadiactivoOnuCatalog
import com.oscar.consultareat.data.radiactivos.RadiactivosCalculator
import com.oscar.consultareat.data.radiactivos.Radionucleido
import com.oscar.consultareat.data.radiactivos.RadionucleidosRepository
import com.oscar.consultareat.data.radiactivos.ResultadoBultoRadiactivo
import com.oscar.consultareat.data.radiactivos.ResultadoRemesaRadiactiva
import com.oscar.consultareat.data.radiactivos.SeveridadMensaje
import com.oscar.consultareat.data.radiactivos.TipoLsaSco
import com.oscar.consultareat.data.radiactivos.UnidadActividad
import com.oscar.consultareat.data.radiactivos.UnidadDosis
import com.oscar.consultareat.data.radiactivos.VeredictoTransporte
import com.oscar.consultareat.ui.theme.AmarilloEstado
import com.oscar.consultareat.ui.theme.AmarilloPastel
import com.oscar.consultareat.ui.theme.AzulClaro
import com.oscar.consultareat.ui.theme.AzulInstitucional
import com.oscar.consultareat.ui.theme.FondoGris
import com.oscar.consultareat.ui.theme.RojoEstado
import com.oscar.consultareat.ui.theme.RojoPastel
import com.oscar.consultareat.ui.theme.TextoSecundario
import com.oscar.consultareat.ui.theme.VerdeEstado
import com.oscar.consultareat.ui.theme.VerdePastel

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun RadiactivosScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val repository = remember { RadionucleidosRepository(context) }
    val viewModel: RadiactivosViewModel = viewModel(
        factory = RadiactivosViewModelFactory(repository)
    )
    var mostrarOnuDialog by remember { mutableStateOf(false) }
    var mostrarRecordatorio by remember { mutableStateOf(true) }

    Scaffold(
        modifier = modifier,
        containerColor = FondoGris,
        topBar = {
            TopAppBar(
                title = { Text("Radiactivos - Clase 7") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Volver")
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
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            CabeceraRadiactivos(onRecordatorio = { mostrarRecordatorio = true })

            OnuSelectorCard(
                viewModel = viewModel,
                onAbrirSelector = { mostrarOnuDialog = true }
            )

            viewModel.onuSeleccionado?.let { onu ->
                DatosBultoCard(
                    viewModel = viewModel,
                    onu = onu
                )

                viewModel.resultadoActual?.let { resultado ->
                    ResultadoBultoCard(resultado)
                }
            }

            if (viewModel.bultos.isNotEmpty()) {
                RemesaCard(viewModel)
            }

            Spacer(Modifier.height(20.dp))
        }
    }

    if (mostrarOnuDialog) {
        OnuDialog(
            onDismiss = { mostrarOnuDialog = false },
            onSeleccionar = {
                viewModel.seleccionarOnu(it)
                mostrarOnuDialog = false
            }
        )
    }

    if (mostrarRecordatorio) {
        RecordatorioDialog(onDismiss = { mostrarRecordatorio = false })
    }
}

@Composable
private fun CabeceraRadiactivos(onRecordatorio: () -> Unit) {
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = AzulClaro),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Icon(
                IconoRadiactivo,
                contentDescription = null,
                tint = AzulInstitucional,
                modifier = Modifier.size(38.dp)
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    "Clasificación y señalización",
                    fontWeight = FontWeight.Bold,
                    color = AzulInstitucional
                )
                Text(
                    "Comprueba si el bulto es exento o exceptuado, su categoría, etiquetas y placas del vehículo.",
                    color = AzulInstitucional,
                    style = MaterialTheme.typography.bodySmall
                )
                Text(
                    "Exento no es lo mismo que exceptuado. Quedan fuera del ADR los supuestos excluidos del 1.7.1.4: material integrado en el medio de transporte, uso interno, personas, productos de consumo, minerales naturales hasta 10 veces los límites y objetos con contaminación superficial por debajo de 0,4/0,04 Bq/cm².",
                    color = AzulInstitucional,
                    style = MaterialTheme.typography.labelSmall
                )
            }
            TextButton(onClick = onRecordatorio) {
                Text("Recordatorio")
            }
        }
    }
}

@Composable
private fun OnuSelectorCard(
    viewModel: RadiactivosViewModel,
    onAbrirSelector: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(
                "1. Código ONU",
                style = MaterialTheme.typography.titleMedium,
                color = AzulInstitucional,
                fontWeight = FontWeight.Bold
            )
            OutlinedButton(
                onClick = onAbrirSelector,
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Filled.Search, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text(
                    viewModel.onuSeleccionado?.let { "UN ${it.codigo}" }
                        ?: "Seleccionar código ONU de clase 7",
                    modifier = Modifier.weight(1f),
                    textAlign = TextAlign.Start
                )
                Icon(Icons.Filled.KeyboardArrowDown, contentDescription = null)
            }
            viewModel.onuSeleccionado?.let { onu ->
                Text(
                    "UN ${onu.codigo} - ${onu.designacion}",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextoSecundario
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    EtiquetaInfo(textoGrupo(onu.grupo))
                    if (onu.fisionable) EtiquetaInfo("FISIONABLE")
                    if (onu.requiereAprobacion) EtiquetaInfo("Requiere aprobación")
                }
                if (onu.esExceptuado) {
                    Text(
                        "Este código corresponde a un bulto exceptuado: no lleva etiquetas 7A/7B/7C ni placa 7D. Solo lleva la marca RADIOACTIVE y el marcado del UN.",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextoSecundario
                    )
                }
            }
        }
    }
}

@Composable
private fun EtiquetaInfo(texto: String) {
    Text(
        texto,
        style = MaterialTheme.typography.labelSmall,
        color = AzulInstitucional,
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .background(AzulClaro)
            .padding(horizontal = 8.dp, vertical = 4.dp)
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DatosBultoCard(
    viewModel: RadiactivosViewModel,
    onu: RadiactivoOnu
) {
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(
                "2. Datos del bulto",
                style = MaterialTheme.typography.titleMedium,
                color = AzulInstitucional,
                fontWeight = FontWeight.Bold
            )

            SelectorRadionucleido(viewModel)
            viewModel.radionucleidoSeleccionado?.let { radionucleido ->
                FichaRadionucleido(radionucleido)
            }

            FilaNumeroUnidad(
                etiqueta = "Actividad total",
                valor = viewModel.actividadTexto,
                onValorChange = { viewModel.actividadTexto = it },
                unidad = etiquetaUnidadActividad(viewModel.unidadActividad),
                unidades = UnidadActividad.entries.map(::etiquetaUnidadActividad),
                onUnidadChange = { etiqueta ->
                    viewModel.unidadActividad = UnidadActividad.entries.first {
                        etiquetaUnidadActividad(it) == etiqueta
                    }
                }
            )

            CampoNumero(
                etiqueta = "Masa del contenido (kg, opcional)",
                valor = viewModel.masaTexto,
                onValorChange = { viewModel.masaTexto = it }
            )

            Text(
                "Estado físico",
                style = MaterialTheme.typography.labelMedium,
                color = TextoSecundario
            )
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                EstadoFisicoRadiactivo.entries.forEach { estado ->
                    FilterChip(
                        selected = viewModel.estadoFisico == estado,
                        onClick = { viewModel.estadoFisico = estado },
                        label = { Text(textoEstado(estado)) }
                    )
                }
            }

            Text(
                "Forma radiactiva",
                style = MaterialTheme.typography.labelMedium,
                color = TextoSecundario
            )
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FormaRadiactiva.entries.forEach { forma ->
                    FilterChip(
                        selected = viewModel.forma == forma,
                        onClick = { viewModel.forma = forma },
                        label = { Text(textoForma(forma)) }
                    )
                }
            }

            FilaNumeroUnidad(
                etiqueta = "Dosis en superficie",
                valor = viewModel.dosisSuperficieTexto,
                onValorChange = { viewModel.dosisSuperficieTexto = it },
                unidad = etiquetaUnidadDosis(viewModel.unidadDosisSuperficie),
                unidades = UnidadDosis.entries.map(::etiquetaUnidadDosis),
                onUnidadChange = { etiqueta ->
                    viewModel.unidadDosisSuperficie = UnidadDosis.entries.first {
                        etiquetaUnidadDosis(it) == etiqueta
                    }
                }
            )

            FilaNumeroUnidad(
                etiqueta = "Dosis a 1 m (para calcular TI)",
                valor = viewModel.dosis1mTexto,
                onValorChange = { viewModel.dosis1mTexto = it },
                unidad = etiquetaUnidadDosis(viewModel.unidadDosis1m),
                unidades = UnidadDosis.entries.map(::etiquetaUnidadDosis),
                onUnidadChange = { etiqueta ->
                    viewModel.unidadDosis1m = UnidadDosis.entries.first {
                        etiquetaUnidadDosis(it) == etiqueta
                    }
                }
            )

            CampoNumero(
                etiqueta = "TI manual (opcional, prevalece sobre la dosis a 1 m)",
                valor = viewModel.tiManualTexto,
                onValorChange = { viewModel.tiManualTexto = it }
            )

            CampoNumero(
                etiqueta = "Número de bultos iguales",
                valor = viewModel.numeroBultosTexto,
                onValorChange = { viewModel.numeroBultosTexto = it },
                entero = true
            )

            FilaSwitch(
                titulo = "Uso exclusivo",
                subtitulo = "Un solo remitente y operaciones conforme a sus instrucciones",
                activo = viewModel.usoExclusivo,
                onCambio = { viewModel.usoExclusivo = it }
            )

            if (onu.grupo == GrupoOnuRadiactivo.INDUSTRIAL) {
                LsaScoFields(viewModel)
            }

            if (onu.esUf6) {
                CampoNumero(
                    etiqueta = "Masa de hexafluoruro de uranio (kg)",
                    valor = viewModel.masaUf6Texto,
                    onValorChange = { viewModel.masaUf6Texto = it }
                )
            }

            if (onu.fisionable ||
                onu.grupo == GrupoOnuRadiactivo.TIPO_A ||
                onu.grupo == GrupoOnuRadiactivo.INDUSTRIAL
            ) {
                FilaSwitch(
                    titulo = "Contiene nucleidos fisionables",
                    subtitulo = "Si no aplica una excepción, necesita CSI/ISC y etiqueta 7E",
                    activo = viewModel.esFisionable,
                    onCambio = { viewModel.esFisionable = it }
                )
                if (viewModel.esFisionable) {
                    CampoNumero(
                        etiqueta = "Masa de nucleidos fisionables (g)",
                        valor = viewModel.masaFisionableTexto,
                        onValorChange = { viewModel.masaFisionableTexto = it }
                    )
                    CampoNumero(
                        etiqueta = "CSI / ISC",
                        valor = viewModel.csiTexto,
                        onValorChange = { viewModel.csiTexto = it }
                    )
                }
            }

            if (onu.requiereAprobacion) {
                FilaSwitch(
                    titulo = "Certificado de aprobación confirmado",
                    subtitulo = "Bulto B(U), B(M), C, UF6, fisionable o arreglo especial",
                    activo = viewModel.certificadoAprobacion,
                    onCambio = { viewModel.certificadoAprobacion = it }
                )
            }

            viewModel.error?.let { mensaje ->
                Text(
                    mensaje,
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodySmall
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedButton(
                    onClick = { viewModel.calcularBulto() },
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Calcular")
                }
                Button(
                    onClick = { viewModel.agregarBulto() },
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Filled.Add, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text("Añadir")
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SelectorRadionucleido(viewModel: RadiactivosViewModel) {
    OutlinedTextField(
        value = viewModel.busquedaRadionucleido,
        onValueChange = viewModel::onBusquedaRadionucleidoChange,
        modifier = Modifier.fillMaxWidth(),
        singleLine = true,
        label = { Text("Radionúclido (ej. Co-60, P-32, cobalto)") },
        leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
        trailingIcon = {
            if (viewModel.busquedaRadionucleido.isNotBlank()) {
                IconButton(onClick = viewModel::limpiarRadionucleido) {
                    Icon(Icons.Filled.Clear, contentDescription = "Limpiar")
                }
            }
        },
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Ascii),
        shape = RoundedCornerShape(12.dp)
    )
    if (viewModel.resultadosRadionucleido.isNotEmpty() &&
        viewModel.radionucleidoSeleccionado == null
    ) {
        Card(
            shape = RoundedCornerShape(12.dp),
            colors = CardDefaults.cardColors(containerColor = Color(0xFFF7F9FC)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(Modifier.padding(8.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                viewModel.resultadosRadionucleido.take(8).forEach { radionucleido ->
                    Column(
                        Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { viewModel.seleccionarRadionucleido(radionucleido) }
                            .padding(horizontal = 8.dp, vertical = 7.dp)
                    ) {
                        Text(
                            radionucleido.nombreMostrado,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            "A1 ${radionucleido.a1Texto} · A2 ${radionucleido.a2Texto} · ${radionucleido.elemento}",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextoSecundario
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun FichaRadionucleido(radionucleido: Radionucleido) {
    Card(
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = AzulClaro),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                radionucleido.nombreMostrado,
                fontWeight = FontWeight.Bold,
                color = AzulInstitucional
            )
            Text(
                "A1: ${radionucleido.a1Texto}   A2: ${radionucleido.a2Texto}",
                style = MaterialTheme.typography.bodySmall,
                color = AzulInstitucional
            )
            Text(
                "Límite másico exento: ${formatearCientifico(radionucleido.limiteMasicoBqG)} Bq/g · " +
                    "Límite por envío exento: ${formatearCientifico(radionucleido.limiteEnvioBq)} Bq",
                style = MaterialTheme.typography.labelSmall,
                color = AzulInstitucional
            )
            if (radionucleido.notas.isNotEmpty()) {
                Text(
                    "Notas de la tabla: ${radionucleido.notas.sorted().joinToString(", ") { "($it)" }}",
                    style = MaterialTheme.typography.labelSmall,
                    color = AzulInstitucional
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun LsaScoFields(viewModel: RadiactivosViewModel) {
    Text(
        "Grupo LSA/BAE u SCO/OCS",
        style = MaterialTheme.typography.labelMedium,
        color = TextoSecundario
    )
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        TipoLsaSco.entries.forEach { tipo ->
            FilterChip(
                selected = viewModel.tipoLsaSco == tipo,
                onClick = { viewModel.tipoLsaSco = tipo },
                label = { Text(RadiactivosCalculator.textoLsaSco(tipo)) }
            )
        }
    }

    if (viewModel.tipoLsaSco in listOf(TipoLsaSco.LSA_I, TipoLsaSco.LSA_II, TipoLsaSco.LSA_III)) {
        CampoNumero(
            etiqueta = "Actividad específica (Bq/g, opcional)",
            valor = viewModel.actividadEspecificaTexto,
            onValorChange = { viewModel.actividadEspecificaTexto = it }
        )
    }

    if (viewModel.tipoLsaSco in listOf(TipoLsaSco.SCO_I, TipoLsaSco.SCO_II, TipoLsaSco.SCO_III)) {
        Text(
            "Contaminación superficial (Bq/cm²)",
            style = MaterialTheme.typography.labelMedium,
            color = TextoSecundario
        )
        CampoNumero(
            etiqueta = "Transitoria en superficie accesible",
            valor = viewModel.contaminacionTransitoriaTexto,
            onValorChange = { viewModel.contaminacionTransitoriaTexto = it }
        )
        CampoNumero(
            etiqueta = "No transitoria en superficie accesible",
            valor = viewModel.contaminacionNoTransitoriaTexto,
            onValorChange = { viewModel.contaminacionNoTransitoriaTexto = it }
        )
        CampoNumero(
            etiqueta = "Transitoria + no transitoria en superficie inaccesible",
            valor = viewModel.contaminacionInaccesibleTexto,
            onValorChange = { viewModel.contaminacionInaccesibleTexto = it }
        )
        Text(
            "Tipo de emisor",
            style = MaterialTheme.typography.labelMedium,
            color = TextoSecundario
        )
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            EmisorContaminacion.entries.forEach { emisor ->
                FilterChip(
                    selected = viewModel.emisor == emisor,
                    onClick = { viewModel.emisor = emisor },
                    label = {
                        Text(
                            if (emisor == EmisorContaminacion.OTROS_ALFA) {
                                "Otros emisores alfa"
                            } else {
                                "Beta/gamma o alfa de baja toxicidad"
                            }
                        )
                    }
                )
            }
        }
    }
}

@Composable
private fun ResultadoBultoCard(resultado: ResultadoBultoRadiactivo) {
    val color = colorVeredicto(resultado.veredicto)
    val fondo = fondoVeredicto(resultado.veredicto)
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = fondo),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    iconoVeredicto(resultado.veredicto),
                    contentDescription = null,
                    tint = color,
                    modifier = Modifier.size(28.dp)
                )
                Spacer(Modifier.width(8.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        textoVeredicto(resultado.veredicto),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = color
                    )
                    Text(
                        resultado.resumen,
                        style = MaterialTheme.typography.bodySmall,
                        color = TextoSecundario
                    )
                }
            }

            Text(
                textoEstado(resultado.estado),
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold
            )

            resultado.onu?.let { onu ->
                Text(
                    "UN ${onu.codigo} - ${onu.designacion}",
                    style = MaterialTheme.typography.bodySmall
                )
            }

            resultado.tipoBulto?.let {
                Text(
                    "Bulto: ${RadiactivosCalculator.textoTipoBulto(it)}",
                    style = MaterialTheme.typography.bodySmall
                )
            }

            resultado.categoria?.let {
                Text(
                    RadiactivosCalculator.textoCategoria(it),
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.SemiBold
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                resultado.ti?.let {
                    Text("TI: ${formatearDecimal(it)}", style = MaterialTheme.typography.bodySmall)
                }
                resultado.csi?.let {
                    Text("CSI/ISC: ${formatearDecimal(it)}", style = MaterialTheme.typography.bodySmall)
                }
            }

            resultado.onuSugerido?.let { sugerido ->
                Text(
                    "Le corresponde: UN $sugerido - ${resultado.designacionSugerida.orEmpty()}",
                    style = MaterialTheme.typography.bodySmall,
                    color = AzulInstitucional,
                    fontWeight = FontWeight.SemiBold
                )
            }

            if (resultado.estado == EstadoTransporteRadiactivo.EXCEPTUADO) {
                Card(
                    shape = RoundedCornerShape(10.dp),
                    colors = CardDefaults.cardColors(containerColor = Color(0xFFFFF8E1)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Bulto exceptuado: por ADR no lleva etiquetas 7A/7B/7C ni placa 7D. Solo lleva la marca RADIOACTIVE y el marcado del UN. Las etiquetas con CONTENIDO, ACTIVIDAD, TI o CSI se aplican a bultos regulados (industrial, Tipo A, Tipo B o Tipo C).",
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.padding(10.dp)
                    )
                }
            }

            val faltaCategoria = categoriaPendiente(resultado)
            val etiquetasMostrar = etiquetasBultoParaMostrar(resultado)

            if (faltaCategoria) {
                Card(
                    shape = RoundedCornerShape(10.dp),
                    colors = CardDefaults.cardColors(containerColor = Color(0xFFFFF8E1)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = if (resultado.veredicto == VeredictoTransporte.NO) {
                            "El bulto no es transportable con los datos introducidos. Se muestran las etiquetas 7A, 7B y 7C con guiones como referencia para revisar la señalización."
                        } else {
                            "No se puede determinar la etiqueta 7A, 7B o 7C: faltan la dosis en superficie o el TI. Se muestran las etiquetas con guiones para revisar la señalización."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.padding(10.dp)
                    )
                }
            }

            if (etiquetasMostrar.isNotEmpty()) {
                FilaEtiquetas(
                    etiquetasMostrar,
                    datos = datosEtiqueta(resultado)
                )
            }

            ResultadoMensajes(resultado.mensajes)
        }
    }
}

@Composable
private fun RemesaCard(viewModel: RadiactivosViewModel) {
    val resultado = viewModel.resultadoRemesa
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    "3. Remesa y vehículo",
                    style = MaterialTheme.typography.titleMedium,
                    color = AzulInstitucional,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f)
                )
                TextButton(onClick = viewModel::limpiarRemesa) {
                    Text("Limpiar")
                }
            }

            FilaSwitch(
                titulo = "Contenedor pequeño",
                subtitulo = "No se exige placa 7D, pero sí el panel naranja del vehículo",
                activo = viewModel.contenedorPequeno,
                onCambio = {
                    viewModel.contenedorPequeno = it
                    viewModel.actualizarRemesa()
                }
            )

            viewModel.bultos.forEachIndexed { indice, bulto ->
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(AzulClaro),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            "${indice + 1}",
                            style = MaterialTheme.typography.labelMedium,
                            color = AzulInstitucional,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Spacer(Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            bulto.resumen,
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            "${bulto.datos.cantidadBultos} bulto(s) · ${textoVeredicto(bulto.veredicto)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextoSecundario
                        )
                    }
                    IconButton(onClick = { viewModel.eliminarBulto(indice) }) {
                        Icon(Icons.Filled.Delete, contentDescription = "Eliminar bulto")
                    }
                }
            }

            resultado?.let { remesa ->
                ResultadoRemesaContenido(remesa)
            }
        }
    }
}

@Composable
private fun ResultadoRemesaContenido(remesa: ResultadoRemesaRadiactiva) {
    val color = colorVeredicto(remesa.veredicto)
    val fondo = fondoVeredicto(remesa.veredicto)
    Card(
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = fondo),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    iconoVeredicto(remesa.veredicto),
                    contentDescription = null,
                    tint = color,
                    modifier = Modifier.size(26.dp)
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    textoVeredicto(remesa.veredicto),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = color
                )
            }
            Text(
                "Suma TI: ${formatearDecimal(remesa.sumaTi)} · Suma CSI/ISC: ${formatearDecimal(remesa.sumaCsi)}",
                style = MaterialTheme.typography.bodySmall
            )
            Text(
                if (remesa.requiereUsoExclusivo) "Requiere uso exclusivo" else "Sin uso exclusivo obligatorio",
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                buildString {
                    append("Vehículo: ")
                    append(if (remesa.placas7D) "placas 7D en ambos lados y trasera" else "sin placa 7D")
                    append(" · ")
                    append(if (remesa.panelesNaranja) "paneles naranja delante y detrás" else "sin paneles naranja")
                    if (remesa.panelesLaterales) append(" · paneles laterales con 70/ONU")
                },
                style = MaterialTheme.typography.bodySmall
            )

            if (remesa.placas7D || remesa.panelesNaranja) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (remesa.placas7D) {
                        val numeroOnuPlaca = remesa.numerosOnu.singleOrNull()
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            EtiquetaRadiactivaImagen(
                                EtiquetaRadiactiva.PLACA_7D,
                                datos = DatosEtiquetaRadiactiva(
                                    numeroOnu = numeroOnuPlaca
                                )
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                if (numeroOnuPlaca != null) {
                                    "Placa 7D del vehículo · UN $numeroOnuPlaca"
                                } else {
                                    "Placa 7D del vehículo · RADIOACTIVE"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = TextoSecundario,
                                textAlign = TextAlign.Center
                            )
                            if (numeroOnuPlaca == null && remesa.numerosOnu.isNotEmpty()) {
                                Text(
                                    "Varios ONU: ${remesa.numerosOnu.joinToString(", ") { "UN $it" }}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TextoSecundario,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    }
                    if (remesa.panelesNaranja) {
                        Column(modifier = Modifier.weight(1f)) {
                            PanelNaranjaRadiactivo(
                                numeroPeligro = if (remesa.panelesLaterales) "70" else null,
                                numeroOnu = if (remesa.panelesLaterales) remesa.numerosOnu.firstOrNull() else null
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                if (remesa.panelesLaterales) {
                                    "Panel delantero/trasero y laterales con 70/ONU"
                                } else {
                                    "Paneles naranja delantero y trasero"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = TextoSecundario
                            )
                        }
                    }
                }
            }

            val etiquetasSecundarias = remesa.etiquetasVehiculo.filter {
                it == EtiquetaRadiactiva.CLASE_6_1 || it == EtiquetaRadiactiva.CLASE_8
            }
            if (etiquetasSecundarias.isNotEmpty()) {
                FilaEtiquetas(etiquetasSecundarias)
            }

            ResultadoMensajes(remesa.mensajes)
        }
    }
}

@Composable
private fun ResultadoMensajes(mensajes: List<com.oscar.consultareat.data.radiactivos.MensajeRadiactivo>) {
    if (mensajes.isEmpty()) return
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        mensajes.forEach { mensaje ->
            val color = when (mensaje.severidad) {
                SeveridadMensaje.ERROR -> RojoEstado
                SeveridadMensaje.AVISO -> AmarilloEstado
                SeveridadMensaje.INFO -> TextoSecundario
            }
            Row(verticalAlignment = Alignment.Top) {
                Icon(
                    when (mensaje.severidad) {
                        SeveridadMensaje.ERROR -> Icons.Filled.Error
                        SeveridadMensaje.AVISO -> Icons.Filled.Warning
                        SeveridadMensaje.INFO -> Icons.Filled.Info
                    },
                    contentDescription = null,
                    tint = color,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(Modifier.width(6.dp))
                Column {
                    Text(
                        mensaje.texto,
                        style = MaterialTheme.typography.bodySmall
                    )
                    mensaje.referencia?.let {
                        Text(
                            it,
                            style = MaterialTheme.typography.labelSmall,
                            color = TextoSecundario
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun FilaNumeroUnidad(
    etiqueta: String,
    valor: String,
    onValorChange: (String) -> Unit,
    unidad: String,
    unidades: List<String>,
    onUnidadChange: (String) -> Unit
) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        CampoNumero(
            etiqueta = etiqueta,
            valor = valor,
            onValorChange = onValorChange,
            modifier = Modifier.weight(1f)
        )
        SelectorUnidad(
            unidad = unidad,
            unidades = unidades,
            onUnidadChange = onUnidadChange
        )
    }
}

@Composable
private fun SelectorUnidad(
    unidad: String,
    unidades: List<String>,
    onUnidadChange: (String) -> Unit
) {
    var abierto by remember { mutableStateOf(false) }
    Box {
        OutlinedButton(onClick = { abierto = true }) {
            Text(unidad)
            Icon(Icons.Filled.KeyboardArrowDown, contentDescription = null)
        }
        DropdownMenu(
            expanded = abierto,
            onDismissRequest = { abierto = false }
        ) {
            unidades.forEach { item ->
                DropdownMenuItem(
                    text = { Text(item) },
                    onClick = {
                        onUnidadChange(item)
                        abierto = false
                    }
                )
            }
        }
    }
}

@Composable
private fun CampoNumero(
    etiqueta: String,
    valor: String,
    onValorChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    entero: Boolean = false
) {
    OutlinedTextField(
        value = valor,
        onValueChange = onValorChange,
        modifier = modifier.fillMaxWidth(),
        singleLine = true,
        label = { Text(etiqueta) },
        keyboardOptions = KeyboardOptions(
            keyboardType = if (entero) KeyboardType.Number else KeyboardType.Decimal
        ),
        shape = RoundedCornerShape(12.dp)
    )
}

@Composable
private fun FilaSwitch(
    titulo: String,
    subtitulo: String,
    activo: Boolean,
    onCambio: (Boolean) -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(titulo, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
            Text(
                subtitulo,
                style = MaterialTheme.typography.labelSmall,
                color = TextoSecundario
            )
        }
        Switch(checked = activo, onCheckedChange = onCambio)
    }
}

@Composable
private fun OnuDialog(
    onDismiss: () -> Unit,
    onSeleccionar: (RadiactivoOnu) -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Código ONU de la clase 7") },
        text = {
            Column(
                modifier = Modifier
                    .heightIn(max = 500.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                RadiactivoOnuCatalog.grupos().forEach { (grupo, titulo) ->
                    Text(
                        titulo,
                        style = MaterialTheme.typography.labelLarge,
                        color = AzulInstitucional,
                        fontWeight = FontWeight.Bold
                    )
                    RadiactivoOnuCatalog.porGrupo(grupo)
                        .forEach { onu ->
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable { onSeleccionar(onu) }
                                    .padding(8.dp)
                            ) {
                                Text(
                                    "UN ${onu.codigo}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = AzulInstitucional
                                )
                                Text(
                                    onu.designacion,
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }
                        }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Cerrar") }
        }
    )
}

@Composable
private fun RecordatorioDialog(onDismiss: () -> Unit) {
    var tituloRojo by remember { mutableStateOf(true) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(700)
            tituloRojo = !tituloRojo
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "IMPORTANTE",
                style = MaterialTheme.typography.headlineSmall,
                color = if (tituloRojo) Color.Red else Color.Black,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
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
                Text(
                    text = "Este recordatorio se muestra al entrar en la consulta de radiactivos. Puede volver a abrirlo con el botón «Recordatorio».",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextoSecundario
                )
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Aceptar") }
        }
    )
}

private fun etiquetaUnidadActividad(unidad: UnidadActividad): String = when (unidad) {
    UnidadActividad.BQ -> "Bq"
    UnidadActividad.KBQ -> "kBq"
    UnidadActividad.MBQ -> "MBq"
    UnidadActividad.GBQ -> "GBq"
    UnidadActividad.TBQ -> "TBq"
}

private fun etiquetaUnidadDosis(unidad: UnidadDosis): String = when (unidad) {
    UnidadDosis.MICRO_SV_H -> "µSv/h"
    UnidadDosis.MSV_H -> "mSv/h"
}

private fun textoGrupo(grupo: GrupoOnuRadiactivo): String = when (grupo) {
    GrupoOnuRadiactivo.EXCEPTUADO -> "Bulto exceptuado"
    GrupoOnuRadiactivo.INDUSTRIAL -> "Industrial LSA/SCO"
    GrupoOnuRadiactivo.TIPO_A -> "Tipo A"
    GrupoOnuRadiactivo.TIPO_B_U -> "Tipo B(U)"
    GrupoOnuRadiactivo.TIPO_B_M -> "Tipo B(M)"
    GrupoOnuRadiactivo.TIPO_C -> "Tipo C"
    GrupoOnuRadiactivo.UF6 -> "Hexafluoruro de uranio"
    GrupoOnuRadiactivo.ACUERDO_ESPECIAL -> "Arreglo especial"
}

private fun textoEstado(estado: EstadoFisicoRadiactivo): String = when (estado) {
    EstadoFisicoRadiactivo.SOLIDO -> "Sólido"
    EstadoFisicoRadiactivo.LIQUIDO -> "Líquido"
    EstadoFisicoRadiactivo.GAS -> "Gas"
}

private fun textoForma(forma: FormaRadiactiva): String = when (forma) {
    FormaRadiactiva.ESPECIAL -> "Forma especial"
    FormaRadiactiva.NO_ESPECIAL -> "Otra forma"
}

private fun textoEstado(estado: EstadoTransporteRadiactivo): String = when (estado) {
    EstadoTransporteRadiactivo.EXCLUIDO -> "No sujeto al ADR (excluido)"
    EstadoTransporteRadiactivo.EXENTO -> "No sujeto al ADR (exento)"
    EstadoTransporteRadiactivo.EXCEPTUADO -> "Bulto exceptuado"
    EstadoTransporteRadiactivo.REGULADO -> "Bulto regulado por el ADR"
}

private fun textoVeredicto(veredicto: VeredictoTransporte): String = when (veredicto) {
    VeredictoTransporte.SI -> "Transportable"
    VeredictoTransporte.CON_CONDICIONES -> "Transportable con condiciones"
    VeredictoTransporte.NO -> "No transportable"
}

private fun colorVeredicto(veredicto: VeredictoTransporte): Color = when (veredicto) {
    VeredictoTransporte.SI -> VerdeEstado
    VeredictoTransporte.CON_CONDICIONES -> Color(0xFFB26A00)
    VeredictoTransporte.NO -> RojoEstado
}

private fun fondoVeredicto(veredicto: VeredictoTransporte): Color = when (veredicto) {
    VeredictoTransporte.SI -> VerdePastel
    VeredictoTransporte.CON_CONDICIONES -> AmarilloPastel
    VeredictoTransporte.NO -> RojoPastel
}

private fun iconoVeredicto(veredicto: VeredictoTransporte) = when (veredicto) {
    VeredictoTransporte.SI -> Icons.Filled.CheckCircle
    VeredictoTransporte.CON_CONDICIONES -> Icons.Filled.Warning
    VeredictoTransporte.NO -> Icons.Filled.Error
}

private fun datosEtiqueta(resultado: ResultadoBultoRadiactivo): DatosEtiquetaRadiactiva {
    val contenido = when {
        resultado.datos.tipoLsaSco != null ->
            RadiactivosCalculator.textoLsaSco(resultado.datos.tipoLsaSco!!)

        resultado.datos.radionucleido != null ->
            resultado.datos.radionucleido!!.nombreMostrado

        resultado.onu?.codigo == "2908" ->
            "EMBALAJE VACÍO"

        else ->
            resultado.onu?.codigo?.let { "UN $it" }
    }
    return DatosEtiquetaRadiactiva(
        contenido = contenido,
        actividad = formatearActividadEtiqueta(resultado.datos.actividadBq),
        ti = resultado.ti?.let(::formatearDecimal),
        csi = resultado.csi?.let(::formatearDecimal),
        numeroOnu = resultado.datos.codigoOnu
    )
}

private fun formatearActividadEtiqueta(bq: Double?): String? {
    if (bq == null) return null
    return when {
        bq >= 1e12 -> "${formatearDecimal(bq / 1e12)} TBq"
        bq >= 1e9 -> "${formatearDecimal(bq / 1e9)} GBq"
        bq >= 1e6 -> "${formatearDecimal(bq / 1e6)} MBq"
        bq >= 1e3 -> "${formatearDecimal(bq / 1e3)} kBq"
        else -> "${formatearDecimal(bq)} Bq"
    }
}

private fun formatearDecimal(valor: Double): String =
    if (valor == valor.toLong().toDouble()) {
        valor.toLong().toString()
    } else {
        String.format(java.util.Locale.US, "%.2f", valor).trimEnd('0').trimEnd('.')
    }

private fun formatearCientifico(valor: Double): String =
    String.format(java.util.Locale.US, "%.0e", valor)

internal fun categoriaPendiente(resultado: ResultadoBultoRadiactivo): Boolean =
    resultado.estado == EstadoTransporteRadiactivo.REGULADO &&
        resultado.categoria == null

internal fun etiquetasBultoParaMostrar(resultado: ResultadoBultoRadiactivo): List<EtiquetaRadiactiva> {
    if (!categoriaPendiente(resultado)) return resultado.etiquetasBulto
    return buildList {
        add(EtiquetaRadiactiva.CATEGORIA_I_7A)
        add(EtiquetaRadiactiva.CATEGORIA_II_7B)
        add(EtiquetaRadiactiva.CATEGORIA_III_7C)
        if (resultado.esFisionable) add(EtiquetaRadiactiva.FISIONABLE_7E)
        addAll(resultado.etiquetasBulto)
    }.distinct()
}
