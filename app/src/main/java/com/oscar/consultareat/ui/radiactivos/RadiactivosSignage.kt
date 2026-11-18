package com.oscar.consultareat.ui.radiactivos

import android.graphics.BitmapFactory
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.oscar.consultareat.data.radiactivos.EtiquetaRadiactiva
import com.oscar.consultareat.ui.theme.AzulInstitucional
import com.oscar.consultareat.ui.theme.TextoSecundario
import kotlin.math.cos
import kotlin.math.sin

val IconoRadiactivo: ImageVector by lazy {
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
fun PanelNaranjaRadiactivo(
    numeroPeligro: String? = null,
    numeroOnu: String? = null,
    modifier: Modifier = Modifier
) {
    val naranjaAdr = Color(0xFFFF9800)
    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .aspectRatio(4f / 3f)
            .background(Color.Black)
    ) {
        val marco = maxWidth * 0.0375f
        val alturaDigito = with(LocalDensity.current) { (maxWidth * 0.22f).toSp() }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(marco)
        ) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .background(naranjaAdr),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = numeroPeligro.orEmpty(),
                    fontSize = alturaDigito,
                    fontWeight = FontWeight.Bold,
                    color = Color.Black,
                    maxLines = 1
                )
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(marco)
                    .background(Color.Black)
            )
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .background(naranjaAdr),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = numeroOnu.orEmpty(),
                    fontSize = alturaDigito,
                    fontWeight = FontWeight.Bold,
                    color = Color.Black,
                    maxLines = 1
                )
            }
        }
    }
}

private fun etiquetaFileName(etiqueta: EtiquetaRadiactiva): String? = when (etiqueta) {
    EtiquetaRadiactiva.CATEGORIA_I_7A -> "etiqueta-clase-7-categoria-i.png"
    EtiquetaRadiactiva.CATEGORIA_II_7B -> "etiqueta-clase-7-categoria-ii.png"
    EtiquetaRadiactiva.CATEGORIA_III_7C -> "etiqueta-clase-7-categoria-iii.png"
    EtiquetaRadiactiva.FISIONABLE_7E -> "etiqueta-clase-7-fisionable.png"
    EtiquetaRadiactiva.CLASE_6_1 -> "etiqueta-clase-6.1.png"
    EtiquetaRadiactiva.CLASE_8 -> "etiqueta-clase-8.png"
    EtiquetaRadiactiva.PLACA_7D -> "etiqueta-clase-7-generica.webp"
    EtiquetaRadiactiva.MARCA_RADIOACTIVE -> null
}

private fun loadLabelImage(context: android.content.Context, fileName: String): ImageBitmap? = try {
    context.assets.open("PlacasEtiquetas/$fileName").use { stream ->
        BitmapFactory.decodeStream(stream)?.asImageBitmap()
    }
} catch (_: Exception) {
    null
}

data class DatosEtiquetaRadiactiva(
    val contenido: String? = null,
    val actividad: String? = null,
    val ti: String? = null,
    val csi: String? = null,
    val numeroOnu: String? = null
)

@Composable
fun EtiquetaRadiactivaImagen(
    etiqueta: EtiquetaRadiactiva,
    modifier: Modifier = Modifier,
    datos: DatosEtiquetaRadiactiva? = null
) {
    if (etiqueta == EtiquetaRadiactiva.MARCA_RADIOACTIVE) {
        Row(
            modifier = modifier.padding(vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = IconoRadiactivo,
                contentDescription = null,
                tint = Color.Black,
                modifier = Modifier.size(22.dp)
            )
            Text(
                text = datos?.numeroOnu?.let { "RADIOACTIVE · UN $it" } ?: "RADIOACTIVE",
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = Color.Black
            )
        }
        return
    }

    val context = LocalContext.current
    val fileName = etiquetaFileName(etiqueta)
    val bitmap = remember(fileName) {
        fileName?.let { loadLabelImage(context, it) }
    }

    if (bitmap == null) {
        Box(
            modifier = modifier
                .size(92.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(Color(0xFFECECEC))
                .border(1.dp, Color(0xFF9E9E9E), RoundedCornerShape(8.dp))
                .padding(4.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                nombreEtiqueta(etiqueta),
                style = MaterialTheme.typography.labelSmall,
                color = TextoSecundario,
                textAlign = TextAlign.Center
            )
        }
        return
    }

    when (etiqueta) {
        EtiquetaRadiactiva.CATEGORIA_I_7A,
        EtiquetaRadiactiva.CATEGORIA_II_7B,
        EtiquetaRadiactiva.CATEGORIA_III_7C,
        EtiquetaRadiactiva.FISIONABLE_7E -> {
            if (datos == null) {
                Image(
                    bitmap = bitmap,
                    contentDescription = nombreEtiqueta(etiqueta),
                    modifier = modifier.size(92.dp)
                )
            } else {
                EtiquetaRadiactivaConDatos(etiqueta, bitmap, datos, modifier)
            }
        }

        EtiquetaRadiactiva.PLACA_7D -> {
            BoxWithConstraints(modifier = modifier.size(160.dp)) {
                Image(
                    bitmap = bitmap,
                    contentDescription = nombreEtiqueta(etiqueta),
                    modifier = Modifier.fillMaxSize()
                )
                val ancho = maxWidth
                val alto = maxHeight
                datos?.numeroOnu?.let { numeroOnu ->
                    Box(
                        modifier = Modifier
                            .offset(x = ancho * 0.20f, y = alto * 0.695f)
                            .width(ancho * 0.60f)
                            .height(alto * 0.050f),
                        contentAlignment = Alignment.Center
                    ) {
                        val tamUn = (ancho.value * 0.040f).sp
                        Text(
                            text = "UN $numeroOnu",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = tamUn,
                                lineHeight = tamUn,
                                fontWeight = FontWeight.Bold
                            ),
                            color = Color.Black,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
            }
        }

        else -> {
            Image(
                bitmap = bitmap,
                contentDescription = nombreEtiqueta(etiqueta),
                modifier = modifier.size(92.dp)
            )
        }
    }
}

@Composable
private fun DatoEtiqueta(
    texto: String,
    fontSize: TextUnit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier,
        contentAlignment = Alignment.CenterStart
    ) {
        Text(
            text = texto,
            style = MaterialTheme.typography.labelSmall.copy(
                fontSize = fontSize,
                lineHeight = fontSize,
                fontWeight = FontWeight.SemiBold
            ),
            color = Color.Black,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun EtiquetaRadiactivaConDatos(
    etiqueta: EtiquetaRadiactiva,
    bitmap: ImageBitmap,
    datos: DatosEtiquetaRadiactiva,
    modifier: Modifier = Modifier
) {
    BoxWithConstraints(modifier = modifier.size(200.dp)) {
        Image(
            bitmap = bitmap,
            contentDescription = nombreEtiqueta(etiqueta),
            modifier = Modifier.fillMaxSize()
        )

        val ancho = maxWidth
        val alto = maxHeight
        val tamTexto = (ancho.value * 0.030f).sp

        when (etiqueta) {
            EtiquetaRadiactiva.CATEGORIA_I_7A,
            EtiquetaRadiactiva.CATEGORIA_II_7B,
            EtiquetaRadiactiva.CATEGORIA_III_7C -> {
                DatoEtiqueta(
                    texto = datos.contenido ?: "-",
                    fontSize = tamTexto,
                    modifier = Modifier
                        .offset(x = ancho * 0.40f, y = alto * 0.600f)
                        .width(ancho * 0.45f)
                        .height(alto * 0.035f)
                )
                DatoEtiqueta(
                    texto = datos.actividad ?: "-",
                    fontSize = tamTexto,
                    modifier = Modifier
                        .offset(x = ancho * 0.40f, y = alto * 0.633f)
                        .width(ancho * 0.45f)
                        .height(alto * 0.035f)
                )

                if (etiqueta != EtiquetaRadiactiva.CATEGORIA_I_7A) {
                    Box(
                        modifier = Modifier
                            .offset(x = ancho * 0.39f, y = alto * 0.700f)
                            .width(ancho * 0.22f)
                            .height(alto * 0.040f),
                        contentAlignment = Alignment.Center
                    ) {
                        val tamTi = (ancho.value * 0.038f).sp
                        Text(
                            text = datos.ti ?: "-",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = tamTi,
                                lineHeight = tamTi,
                                fontWeight = FontWeight.Bold
                            ),
                            color = Color.Black,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
            }

            EtiquetaRadiactiva.FISIONABLE_7E -> {
                Box(
                    modifier = Modifier
                        .offset(x = ancho * 0.347f, y = alto * 0.582f)
                        .width(ancho * 0.302f)
                        .height(alto * 0.080f),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        val tamCsiEtiqueta = (ancho.value * 0.020f).sp
                        val tamCsi = (ancho.value * 0.040f).sp
                        Text(
                            text = "CSI/ISC",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = tamCsiEtiqueta,
                                lineHeight = tamCsiEtiqueta,
                                fontWeight = FontWeight.Bold
                            ),
                            color = Color.Black,
                            maxLines = 1,
                            softWrap = false
                        )
                        Text(
                            text = datos.csi ?: "-",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = tamCsi,
                                lineHeight = tamCsi,
                                fontWeight = FontWeight.Bold
                            ),
                            color = Color.Black,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
            }

            else -> Unit
        }
    }
}

fun nombreEtiqueta(etiqueta: EtiquetaRadiactiva): String = when (etiqueta) {
    EtiquetaRadiactiva.CATEGORIA_I_7A -> "Etiqueta 7A - I-BLANCA"
    EtiquetaRadiactiva.CATEGORIA_II_7B -> "Etiqueta 7B - II-AMARILLA"
    EtiquetaRadiactiva.CATEGORIA_III_7C -> "Etiqueta 7C - III-AMARILLA"
    EtiquetaRadiactiva.FISIONABLE_7E -> "Etiqueta 7E - FISIONABLE"
    EtiquetaRadiactiva.PLACA_7D -> "Placa 7D del vehículo"
    EtiquetaRadiactiva.CLASE_6_1 -> "Etiqueta 6.1 - Tóxica"
    EtiquetaRadiactiva.CLASE_8 -> "Etiqueta 8 - Corrosiva"
    EtiquetaRadiactiva.MARCA_RADIOACTIVE -> "Marca RADIOACTIVE"
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun FilaEtiquetas(
    etiquetas: List<EtiquetaRadiactiva>,
    modifier: Modifier = Modifier,
    datos: DatosEtiquetaRadiactiva? = null
) {
    if (etiquetas.isEmpty()) {
        Text(
            "Sin etiquetas de clase 7.",
            style = MaterialTheme.typography.bodySmall,
            color = TextoSecundario,
            modifier = modifier
        )
        return
    }
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            "Etiquetas / placas / marca",
            style = MaterialTheme.typography.labelMedium,
            color = AzulInstitucional,
            fontWeight = FontWeight.Bold
        )
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            etiquetas.forEach { etiqueta ->
                EtiquetaRadiactivaImagen(etiqueta, datos = datos)
            }
        }
        etiquetas.forEach { etiqueta ->
            val detalle = detalleEtiqueta(etiqueta, datos)
            Text(
                listOfNotNull(nombreEtiqueta(etiqueta), detalle).joinToString(" · "),
                style = MaterialTheme.typography.labelSmall,
                color = TextoSecundario
            )
        }
    }
}

private fun detalleEtiqueta(
    etiqueta: EtiquetaRadiactiva,
    datos: DatosEtiquetaRadiactiva?
): String? {
    if (datos == null) return null
    return when (etiqueta) {
        EtiquetaRadiactiva.CATEGORIA_I_7A,
        EtiquetaRadiactiva.CATEGORIA_II_7B,
        EtiquetaRadiactiva.CATEGORIA_III_7C -> listOfNotNull(
            datos.contenido?.let { "Contenido: $it" },
            datos.actividad?.let { "Actividad: $it" },
            if (etiqueta == EtiquetaRadiactiva.CATEGORIA_I_7A) {
                null
            } else {
                datos.ti?.let { "TI: $it" }
            }
        ).joinToString(" · ").ifBlank { null }

        EtiquetaRadiactiva.FISIONABLE_7E ->
            datos.csi?.let { "CSI/ISC: $it" }

        EtiquetaRadiactiva.PLACA_7D ->
            datos.numeroOnu?.let { "UN $it" }

        else -> null
    }
}
