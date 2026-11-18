package com.oscar.consultareat.data.radiactivos

enum class EstadoTransporteRadiactivo {
    EXCLUIDO,
    EXENTO,
    EXCEPTUADO,
    REGULADO
}

enum class VeredictoTransporte {
    SI,
    CON_CONDICIONES,
    NO
}

enum class SeveridadMensaje {
    INFO,
    AVISO,
    ERROR
}

enum class CategoriaRadiactiva {
    I_BLANCA,
    II_AMARILLA,
    III_AMARILLA
}

enum class EstadoFisicoRadiactivo {
    SOLIDO,
    LIQUIDO,
    GAS
}

enum class FormaRadiactiva {
    ESPECIAL,
    NO_ESPECIAL
}

enum class GrupoOnuRadiactivo {
    EXCEPTUADO,
    INDUSTRIAL,
    TIPO_A,
    TIPO_B_U,
    TIPO_B_M,
    TIPO_C,
    UF6,
    ACUERDO_ESPECIAL
}

enum class TipoBultoRadiactivo {
    EXCEPTUADO,
    IP1,
    IP2,
    IP3,
    TIPO_A,
    TIPO_B_U,
    TIPO_B_M,
    TIPO_C,
    ACUERDO_ESPECIAL
}

enum class TipoLsaSco {
    LSA_I,
    LSA_II,
    LSA_III,
    SCO_I,
    SCO_II,
    SCO_III
}

enum class EmisorContaminacion {
    BETA_GAMMA_ALFA_BAJA_TOXICIDAD,
    OTROS_ALFA
}

enum class UnidadActividad {
    BQ,
    KBQ,
    MBQ,
    GBQ,
    TBQ;

    fun aBq(valor: Double): Double = valor * when (this) {
        BQ -> 1.0
        KBQ -> 1e3
        MBQ -> 1e6
        GBQ -> 1e9
        TBQ -> 1e12
    }
}

enum class UnidadDosis {
    MICRO_SV_H,
    MSV_H;

    fun aMicroSvH(valor: Double): Double = valor * when (this) {
        MICRO_SV_H -> 1.0
        MSV_H -> 1000.0
    }
}

enum class EtiquetaRadiactiva {
    CATEGORIA_I_7A,
    CATEGORIA_II_7B,
    CATEGORIA_III_7C,
    FISIONABLE_7E,
    PLACA_7D,
    CLASE_6_1,
    CLASE_8,
    MARCA_RADIOACTIVE
}

data class Radionucleido(
    val id: Int,
    val numeroAtomico: Int,
    val elemento: String,
    val codigo: String,
    val variante: String,
    val nombreMostrado: String,
    val notas: Set<String>,
    val a1Tbq: Double?,
    val a2Tbq: Double?,
    val a1Ilimitado: Boolean,
    val a2Ilimitado: Boolean,
    val limiteMasicoBqG: Double,
    val limiteEnvioBq: Double
) {
    val a1Bq: Double?
        get() = if (a1Ilimitado) Double.POSITIVE_INFINITY else a1Tbq?.times(1e12)

    val a2Bq: Double?
        get() = if (a2Ilimitado) Double.POSITIVE_INFINITY else a2Tbq?.times(1e12)

    val a1Texto: String
        get() = if (a1Ilimitado) "Ilimitada" else a1Tbq?.let(::formatearTbq) ?: "-"

    val a2Texto: String
        get() = if (a2Ilimitado) "Ilimitada" else a2Tbq?.let(::formatearTbq) ?: "-"

    private fun formatearTbq(valor: Double): String =
        if (valor >= 1e4 || valor < 1e-3) {
            String.format(java.util.Locale.US, "%.1e TBq", valor)
        } else {
            String.format(java.util.Locale.US, "%.3g TBq", valor)
        }
}

data class RadiactivoOnu(
    val codigo: String,
    val designacion: String,
    val grupo: GrupoOnuRadiactivo,
    val fisionable: Boolean,
    val requiereAprobacion: Boolean,
    val tipoBulto: TipoBultoRadiactivo?,
    val etiquetasSecundarias: List<EtiquetaRadiactiva> = emptyList(),
    val esUf6: Boolean = false
) {
    val esExceptuado: Boolean
        get() = grupo == GrupoOnuRadiactivo.EXCEPTUADO
}

data class DatosBultoRadiactivo(
    val codigoOnu: String,
    val radionucleido: Radionucleido?,
    val actividadBq: Double?,
    val masaKg: Double? = null,
    val estadoFisico: EstadoFisicoRadiactivo = EstadoFisicoRadiactivo.SOLIDO,
    val forma: FormaRadiactiva = FormaRadiactiva.NO_ESPECIAL,
    val dosisSuperficieMicroSvH: Double? = null,
    val dosis1mMicroSvH: Double? = null,
    val tiManual: Double? = null,
    val numeroBultos: Int = 1,
    val usoExclusivo: Boolean = false,
    val esFisionable: Boolean = false,
    val masaFisionableG: Double? = null,
    val csi: Double? = null,
    val masaUf6Kg: Double? = null,
    val tipoLsaSco: TipoLsaSco? = null,
    val actividadEspecificaBqG: Double? = null,
    val contaminacionTransitoriaAccesible: Double? = null,
    val contaminacionNoTransitoriaAccesible: Double? = null,
    val contaminacionInaccesible: Double? = null,
    val emisor: EmisorContaminacion = EmisorContaminacion.BETA_GAMMA_ALFA_BAJA_TOXICIDAD,
    val certificadoAprobacion: Boolean = false
) {
    val cantidadBultos: Int
        get() = numeroBultos.coerceAtLeast(1)
}

data class MensajeRadiactivo(
    val texto: String,
    val severidad: SeveridadMensaje,
    val referencia: String? = null
)

data class ResultadoBultoRadiactivo(
    val datos: DatosBultoRadiactivo,
    val onu: RadiactivoOnu?,
    val estado: EstadoTransporteRadiactivo,
    val veredicto: VeredictoTransporte,
    val onuSugerido: String?,
    val designacionSugerida: String?,
    val tipoBulto: TipoBultoRadiactivo?,
    val categoria: CategoriaRadiactiva?,
    val ti: Double?,
    val csi: Double?,
    val etiquetasBulto: List<EtiquetaRadiactiva>,
    val mensajes: List<MensajeRadiactivo>,
    val requiereUsoExclusivo: Boolean,
    val esFisionable: Boolean,
    val resumen: String
)

data class ResultadoRemesaRadiactiva(
    val bultos: List<ResultadoBultoRadiactivo>,
    val veredicto: VeredictoTransporte,
    val sumaTi: Double,
    val sumaCsi: Double,
    val requiereUsoExclusivo: Boolean,
    val placas7D: Boolean,
    val panelesNaranja: Boolean,
    val panelesLaterales: Boolean,
    val etiquetasVehiculo: List<EtiquetaRadiactiva>,
    val numerosOnu: List<String>,
    val mensajes: List<MensajeRadiactivo>
)
