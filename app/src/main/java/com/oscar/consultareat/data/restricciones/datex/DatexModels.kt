package com.oscar.consultareat.data.restricciones.datex

import com.oscar.consultareat.data.restricciones.OrigenRestriccion
import com.oscar.consultareat.data.restricciones.RestriccionCirculacion
import java.time.Instant

enum class FuenteDatex(
    val origen: OrigenRestriccion,
    val etiqueta: String,
    val url: String
) {
    DGT(
        OrigenRestriccion.DGT,
        "DGT",
        "https://nap.dgt.es/datex2/v3/dgt/SituationPublication/datex2_v37.xml"
    ),
    SCT(
        OrigenRestriccion.SCT,
        "SCT Cataluña",
        "https://nap.dgt.es/datex2/sct/SituationPublication/all/content.xml"
    ),
    DT_GV(
        OrigenRestriccion.DT_GV,
        "DT-GV País Vasco",
        "https://nap.dgt.es/datex2/dt-gv/SituationPublication/all/content.xml"
    )
}

data class DatexParseResult(
    val restricciones: List<RestriccionCirculacion>,
    val publicationTime: Instant? = null
)

data class DatexCacheEntry(
    val xml: String,
    val fetchedAt: Long
)

data class DatexFeedResult(
    val fuente: FuenteDatex,
    val restricciones: List<RestriccionCirculacion>,
    val fetchedAt: Long?,
    val desdeCache: Boolean,
    val error: String? = null
)

data class DatexLoadResult(
    val feeds: List<DatexFeedResult>
) {
    val restricciones: List<RestriccionCirculacion>
        get() = feeds.flatMap { it.restricciones }

    val errores: List<String>
        get() = feeds.mapNotNull { feed -> feed.error?.let { "${feed.fuente.etiqueta}: $it" } }

    val actualizadoEn: Long?
        get() = feeds.mapNotNull { it.fetchedAt }.minOrNull()
}
