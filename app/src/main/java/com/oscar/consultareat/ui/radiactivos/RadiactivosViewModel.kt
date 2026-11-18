package com.oscar.consultareat.ui.radiactivos

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.oscar.consultareat.data.radiactivos.DatosBultoRadiactivo
import com.oscar.consultareat.data.radiactivos.EmisorContaminacion
import com.oscar.consultareat.data.radiactivos.EstadoFisicoRadiactivo
import com.oscar.consultareat.data.radiactivos.FormaRadiactiva
import com.oscar.consultareat.data.radiactivos.RadiactivoOnu
import com.oscar.consultareat.data.radiactivos.RadiactivoOnuCatalog
import com.oscar.consultareat.data.radiactivos.RadiactivosCalculator
import com.oscar.consultareat.data.radiactivos.Radionucleido
import com.oscar.consultareat.data.radiactivos.RadionucleidosRepository
import com.oscar.consultareat.data.radiactivos.ResultadoBultoRadiactivo
import com.oscar.consultareat.data.radiactivos.ResultadoRemesaRadiactiva
import com.oscar.consultareat.data.radiactivos.TipoLsaSco
import com.oscar.consultareat.data.radiactivos.UnidadActividad
import com.oscar.consultareat.data.radiactivos.UnidadDosis
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.util.Locale

class RadiactivosViewModel(
    private val repository: RadionucleidosRepository
) : ViewModel() {

    var busquedaOnu by mutableStateOf("")
    var onuSeleccionado by mutableStateOf<RadiactivoOnu?>(null)
        private set

    var busquedaRadionucleido by mutableStateOf("")
        private set
    var resultadosRadionucleido by mutableStateOf<List<Radionucleido>>(emptyList())
        private set
    var radionucleidoSeleccionado by mutableStateOf<Radionucleido?>(null)
        private set
    var buscandoRadionucleido by mutableStateOf(false)
        private set

    var actividadTexto by mutableStateOf("")
    var unidadActividad by mutableStateOf(UnidadActividad.MBQ)
    var masaTexto by mutableStateOf("")
    var estadoFisico by mutableStateOf(EstadoFisicoRadiactivo.SOLIDO)
    var forma by mutableStateOf(FormaRadiactiva.NO_ESPECIAL)
    var dosisSuperficieTexto by mutableStateOf("")
    var unidadDosisSuperficie by mutableStateOf(UnidadDosis.MICRO_SV_H)
    var dosis1mTexto by mutableStateOf("")
    var unidadDosis1m by mutableStateOf(UnidadDosis.MICRO_SV_H)
    var tiManualTexto by mutableStateOf("")
    var numeroBultosTexto by mutableStateOf("1")
    var usoExclusivo by mutableStateOf(false)
    var esFisionable by mutableStateOf(false)
    var masaFisionableTexto by mutableStateOf("")
    var csiTexto by mutableStateOf("")
    var masaUf6Texto by mutableStateOf("")
    var certificadoAprobacion by mutableStateOf(false)
    var tipoLsaSco by mutableStateOf<TipoLsaSco?>(null)
    var actividadEspecificaTexto by mutableStateOf("")
    var contaminacionTransitoriaTexto by mutableStateOf("")
    var contaminacionNoTransitoriaTexto by mutableStateOf("")
    var contaminacionInaccesibleTexto by mutableStateOf("")
    var emisor by mutableStateOf(EmisorContaminacion.BETA_GAMMA_ALFA_BAJA_TOXICIDAD)

    var resultadoActual by mutableStateOf<ResultadoBultoRadiactivo?>(null)
        private set
    var bultos by mutableStateOf<List<ResultadoBultoRadiactivo>>(emptyList())
        private set
    var resultadoRemesa by mutableStateOf<ResultadoRemesaRadiactiva?>(null)
        private set
    var contenedorPequeno by mutableStateOf(false)
    var error by mutableStateOf<String?>(null)
        private set

    val gruposOnu = RadiactivoOnuCatalog.grupos()

    fun seleccionarOnu(onu: RadiactivoOnu) {
        onuSeleccionado = onu
        busquedaOnu = "${onu.codigo} - ${onu.designacion}"
        error = null
        resultadoActual = null
        if (onu.grupo == com.oscar.consultareat.data.radiactivos.GrupoOnuRadiactivo.UF6 &&
            masaUf6Texto.isBlank()
        ) {
            masaUf6Texto = "0"
        }
        if (onu.grupo == com.oscar.consultareat.data.radiactivos.GrupoOnuRadiactivo.INDUSTRIAL) {
            tipoLsaSco = when (onu.codigo) {
                "2912" -> TipoLsaSco.LSA_I
                "3321", "3324" -> TipoLsaSco.LSA_II
                "3322", "3325" -> TipoLsaSco.LSA_III
                else -> tipoLsaSco ?: TipoLsaSco.SCO_I
            }
        } else {
            tipoLsaSco = null
        }
        esFisionable = onu.fisionable
    }

    fun limpiarOnu() {
        onuSeleccionado = null
        busquedaOnu = ""
        resultadoActual = null
        error = null
    }

    fun onBusquedaRadionucleidoChange(value: String) {
        busquedaRadionucleido = value
        radionucleidoSeleccionado = null
        if (value.trim().length < 1) {
            resultadosRadionucleido = emptyList()
            return
        }
        buscandoRadionucleido = true
        CoroutineScope(Dispatchers.IO).launch {
            try {
                resultadosRadionucleido = repository.buscar(value, 40)
            } catch (_: Exception) {
                resultadosRadionucleido = emptyList()
            } finally {
                buscandoRadionucleido = false
            }
        }
    }

    fun seleccionarRadionucleido(radionucleido: Radionucleido) {
        radionucleidoSeleccionado = radionucleido
        busquedaRadionucleido = radionucleido.nombreMostrado
        resultadosRadionucleido = emptyList()
    }

    fun limpiarRadionucleido() {
        radionucleidoSeleccionado = null
        busquedaRadionucleido = ""
        resultadosRadionucleido = emptyList()
    }

    fun calcularBulto() {
        val onu = onuSeleccionado
        if (onu == null) {
            error = "Seleccione primero un código ONU."
            return
        }
        val datos = construirDatos(onu)
        if (datos == null) return
        resultadoActual = RadiactivosCalculator.calcular(datos)
        error = null
        actualizarRemesa()
    }

    fun agregarBulto() {
        val onu = onuSeleccionado
        if (onu == null) {
            error = "Seleccione primero un código ONU."
            return
        }
        val datos = construirDatos(onu) ?: return
        val resultado = RadiactivosCalculator.calcular(datos)
        resultadoActual = resultado
        if (resultado.veredicto == com.oscar.consultareat.data.radiactivos.VeredictoTransporte.NO) {
            error = resultado.mensajes.firstOrNull {
                it.severidad == com.oscar.consultareat.data.radiactivos.SeveridadMensaje.ERROR
            }?.texto ?: "El bulto no cumple las condiciones para el transporte."
            actualizarRemesa()
            return
        }
        bultos = bultos + resultado
        error = null
        actualizarRemesa()
    }

    fun eliminarBulto(indice: Int) {
        bultos = bultos.filterIndexed { index, _ -> index != indice }
        actualizarRemesa()
    }

    fun limpiarRemesa() {
        bultos = emptyList()
        resultadoActual = null
        resultadoRemesa = null
        error = null
    }

    fun actualizarRemesa() {
        resultadoRemesa = if (bultos.isEmpty()) null else {
            RadiactivosCalculator.calcularRemesa(bultos, contenedorPequeno)
        }
    }

    private fun construirDatos(onu: RadiactivoOnu): DatosBultoRadiactivo? {
        val numeroBultos = parseEntero(numeroBultosTexto) ?: 1
        val actividad = parseDecimal(actividadTexto)?.let { unidadActividad.aBq(it) }
        val masa = parseDecimal(masaTexto)
        val dosisSuperficie = parseDecimal(dosisSuperficieTexto)
            ?.let { unidadDosisSuperficie.aMicroSvH(it) }
        val dosis1m = parseDecimal(dosis1mTexto)
            ?.let { unidadDosis1m.aMicroSvH(it) }
        val tiManual = parseDecimal(tiManualTexto)
        val masaFisionable = parseDecimal(masaFisionableTexto)
        val csi = parseDecimal(csiTexto)
        val masaUf6 = parseDecimal(masaUf6Texto)
        val especifica = parseDecimal(actividadEspecificaTexto)
        val transitoria = parseDecimal(contaminacionTransitoriaTexto)
        val noTransitoria = parseDecimal(contaminacionNoTransitoriaTexto)
        val inaccesible = parseDecimal(contaminacionInaccesibleTexto)

        when (onu.grupo) {
            com.oscar.consultareat.data.radiactivos.GrupoOnuRadiactivo.EXCEPTUADO -> {
                if (onu.codigo in setOf("2910", "2911") && actividad == null) {
                    error = "Indique la actividad total del bulto."
                    return null
                }
                if (onu.codigo == "3507" && masaUf6 == null) {
                    error = "Indique la masa de hexafluoruro de uranio."
                    return null
                }
            }

            com.oscar.consultareat.data.radiactivos.GrupoOnuRadiactivo.TIPO_A -> {
                if (actividad == null) {
                    error = "Indique la actividad total del bulto."
                    return null
                }
            }

            com.oscar.consultareat.data.radiactivos.GrupoOnuRadiactivo.INDUSTRIAL -> {
                if (tipoLsaSco == null) {
                    error = "Seleccione el grupo LSA/BAE u SCO/OCS."
                    return null
                }
            }

            else -> Unit
        }

        return DatosBultoRadiactivo(
            codigoOnu = onu.codigo,
            radionucleido = radionucleidoSeleccionado,
            actividadBq = actividad,
            masaKg = masa,
            estadoFisico = estadoFisico,
            forma = forma,
            dosisSuperficieMicroSvH = dosisSuperficie,
            dosis1mMicroSvH = dosis1m,
            tiManual = tiManual,
            numeroBultos = numeroBultos,
            usoExclusivo = usoExclusivo,
            esFisionable = esFisionable,
            masaFisionableG = masaFisionable,
            csi = csi,
            masaUf6Kg = masaUf6,
            tipoLsaSco = tipoLsaSco,
            actividadEspecificaBqG = especifica,
            contaminacionTransitoriaAccesible = transitoria,
            contaminacionNoTransitoriaAccesible = noTransitoria,
            contaminacionInaccesible = inaccesible,
            emisor = emisor,
            certificadoAprobacion = certificadoAprobacion
        )
    }

    private fun parseDecimal(texto: String): Double? =
        texto.trim().replace(" ", "").replace(",", ".").toDoubleOrNull()

    private fun parseEntero(texto: String): Int? =
        texto.trim().replace(" ", "").toIntOrNull()

    fun textoActividad(): String = formatearDecimal(parseDecimal(actividadTexto))

    private fun formatearDecimal(valor: Double?): String =
        if (valor == null) "" else {
            if (valor == valor.toLong().toDouble()) valor.toLong().toString()
            else String.format(Locale.US, "%.3f", valor).trimEnd('0').trimEnd('.')
        }
}

class RadiactivosViewModelFactory(
    private val repository: RadionucleidosRepository
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T =
        RadiactivosViewModel(repository) as T
}
