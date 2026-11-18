package com.oscar.consultareat.data.radiactivos

object RadiactivoOnuCatalog {

    val todos: List<RadiactivoOnu> = listOf(
        RadiactivoOnu(
            codigo = "2908",
            designacion = "MATERIALES RADIACTIVOS, BULTOS EXCEPTUADOS - EMBALAJES/ENVASES VACÍOS",
            grupo = GrupoOnuRadiactivo.EXCEPTUADO,
            fisionable = false,
            requiereAprobacion = false,
            tipoBulto = TipoBultoRadiactivo.EXCEPTUADO
        ),
        RadiactivoOnu(
            codigo = "2909",
            designacion = "MATERIALES RADIACTIVOS, BULTOS EXCEPTUADOS - ARTÍCULOS MANUFACTURADOS DE URANIO NATURAL o URANIO EMPOBRECIDO o TORIO NATURAL",
            grupo = GrupoOnuRadiactivo.EXCEPTUADO,
            fisionable = false,
            requiereAprobacion = false,
            tipoBulto = TipoBultoRadiactivo.EXCEPTUADO
        ),
        RadiactivoOnu(
            codigo = "2910",
            designacion = "MATERIALES RADIACTIVOS, BULTOS EXCEPTUADOS - CANTIDADES LIMITADAS DE MATERIALES",
            grupo = GrupoOnuRadiactivo.EXCEPTUADO,
            fisionable = false,
            requiereAprobacion = false,
            tipoBulto = TipoBultoRadiactivo.EXCEPTUADO
        ),
        RadiactivoOnu(
            codigo = "2911",
            designacion = "MATERIALES RADIACTIVOS, BULTOS EXCEPTUADOS - INSTRUMENTOS o ARTÍCULOS",
            grupo = GrupoOnuRadiactivo.EXCEPTUADO,
            fisionable = false,
            requiereAprobacion = false,
            tipoBulto = TipoBultoRadiactivo.EXCEPTUADO
        ),
        RadiactivoOnu(
            codigo = "3507",
            designacion = "HEXAFLUORURO DE URANIO, MATERIALES RADIACTIVOS, BULTOS EXCEPTUADOS, menos de 0,1 kg por bulto, no fisionable o fisionable exceptuado",
            grupo = GrupoOnuRadiactivo.EXCEPTUADO,
            fisionable = false,
            requiereAprobacion = false,
            tipoBulto = TipoBultoRadiactivo.EXCEPTUADO,
            etiquetasSecundarias = listOf(EtiquetaRadiactiva.CLASE_6_1, EtiquetaRadiactiva.CLASE_8),
            esUf6 = true
        ),
        RadiactivoOnu(
            codigo = "2912",
            designacion = "MATERIALES RADIACTIVOS, BAJA ACTIVIDAD ESPECÍFICA (LSA-I) (BAE-I), no fisionables o fisionables exceptuados",
            grupo = GrupoOnuRadiactivo.INDUSTRIAL,
            fisionable = false,
            requiereAprobacion = false,
            tipoBulto = null
        ),
        RadiactivoOnu(
            codigo = "3321",
            designacion = "MATERIALES RADIACTIVOS, BAJA ACTIVIDAD ESPECÍFICA (LSA-II) (BAE-II), no fisionables o fisionables exceptuados",
            grupo = GrupoOnuRadiactivo.INDUSTRIAL,
            fisionable = false,
            requiereAprobacion = false,
            tipoBulto = null
        ),
        RadiactivoOnu(
            codigo = "3322",
            designacion = "MATERIALES RADIACTIVOS, BAJA ACTIVIDAD ESPECÍFICA (LSA-III) (BAE-III), no fisionables o fisionables exceptuados",
            grupo = GrupoOnuRadiactivo.INDUSTRIAL,
            fisionable = false,
            requiereAprobacion = false,
            tipoBulto = null
        ),
        RadiactivoOnu(
            codigo = "3324",
            designacion = "MATERIALES RADIACTIVOS, BAJA ACTIVIDAD ESPECÍFICA (LSA-II) (BAE-II), FISIONABLES",
            grupo = GrupoOnuRadiactivo.INDUSTRIAL,
            fisionable = true,
            requiereAprobacion = true,
            tipoBulto = null
        ),
        RadiactivoOnu(
            codigo = "3325",
            designacion = "MATERIALES RADIACTIVOS, BAJA ACTIVIDAD ESPECÍFICA (LSA-III) (BAE-III), FISIONABLES",
            grupo = GrupoOnuRadiactivo.INDUSTRIAL,
            fisionable = true,
            requiereAprobacion = true,
            tipoBulto = null
        ),
        RadiactivoOnu(
            codigo = "2913",
            designacion = "MATERIALES RADIACTIVOS, OBJETOS CONTAMINADOS EN LA SUPERFICIE (SCO-I, SCO-II u SCO-III) (OCS-I, OCS-II u OCS-III), no fisionables o fisionables exceptuados",
            grupo = GrupoOnuRadiactivo.INDUSTRIAL,
            fisionable = false,
            requiereAprobacion = false,
            tipoBulto = null
        ),
        RadiactivoOnu(
            codigo = "3326",
            designacion = "MATERIALES RADIACTIVOS, OBJETOS CONTAMINADOS EN LA SUPERFICIE (SCO-I u SCO-II) (OCS-I u OCS-II), FISIONABLES",
            grupo = GrupoOnuRadiactivo.INDUSTRIAL,
            fisionable = true,
            requiereAprobacion = true,
            tipoBulto = null
        ),
        RadiactivoOnu(
            codigo = "2915",
            designacion = "MATERIALES RADIACTIVOS, BULTOS DEL TIPO A, no en forma especial, no fisionables o fisionables exceptuados",
            grupo = GrupoOnuRadiactivo.TIPO_A,
            fisionable = false,
            requiereAprobacion = false,
            tipoBulto = TipoBultoRadiactivo.TIPO_A
        ),
        RadiactivoOnu(
            codigo = "3327",
            designacion = "MATERIALES RADIACTIVOS, BULTOS DEL TIPO A, FISIONABLES, no en forma especial",
            grupo = GrupoOnuRadiactivo.TIPO_A,
            fisionable = true,
            requiereAprobacion = true,
            tipoBulto = TipoBultoRadiactivo.TIPO_A
        ),
        RadiactivoOnu(
            codigo = "3332",
            designacion = "MATERIALES RADIACTIVOS, BULTOS DEL TIPO A, EN FORMA ESPECIAL, no fisionables o fisionables exceptuados",
            grupo = GrupoOnuRadiactivo.TIPO_A,
            fisionable = false,
            requiereAprobacion = false,
            tipoBulto = TipoBultoRadiactivo.TIPO_A
        ),
        RadiactivoOnu(
            codigo = "3333",
            designacion = "MATERIALES RADIACTIVOS, BULTOS DEL TIPO A, EN FORMA ESPECIAL, FISIONABLES",
            grupo = GrupoOnuRadiactivo.TIPO_A,
            fisionable = true,
            requiereAprobacion = true,
            tipoBulto = TipoBultoRadiactivo.TIPO_A
        ),
        RadiactivoOnu(
            codigo = "2916",
            designacion = "MATERIALES RADIACTIVOS, BULTOS DEL TIPO B(U), no fisionables o fisionables exceptuados",
            grupo = GrupoOnuRadiactivo.TIPO_B_U,
            fisionable = false,
            requiereAprobacion = true,
            tipoBulto = TipoBultoRadiactivo.TIPO_B_U
        ),
        RadiactivoOnu(
            codigo = "3328",
            designacion = "MATERIALES RADIACTIVOS, BULTOS DEL TIPO B(U), FISIONABLES",
            grupo = GrupoOnuRadiactivo.TIPO_B_U,
            fisionable = true,
            requiereAprobacion = true,
            tipoBulto = TipoBultoRadiactivo.TIPO_B_U
        ),
        RadiactivoOnu(
            codigo = "2917",
            designacion = "MATERIALES RADIACTIVOS, BULTOS DEL TIPO B(M), no fisionables o fisionables exceptuados",
            grupo = GrupoOnuRadiactivo.TIPO_B_M,
            fisionable = false,
            requiereAprobacion = true,
            tipoBulto = TipoBultoRadiactivo.TIPO_B_M
        ),
        RadiactivoOnu(
            codigo = "3329",
            designacion = "MATERIALES RADIACTIVOS, BULTOS DEL TIPO B(M), FISIONABLES",
            grupo = GrupoOnuRadiactivo.TIPO_B_M,
            fisionable = true,
            requiereAprobacion = true,
            tipoBulto = TipoBultoRadiactivo.TIPO_B_M
        ),
        RadiactivoOnu(
            codigo = "3323",
            designacion = "MATERIALES RADIACTIVOS, BULTOS DEL TIPO C, no fisionables o fisionables exceptuados",
            grupo = GrupoOnuRadiactivo.TIPO_C,
            fisionable = false,
            requiereAprobacion = true,
            tipoBulto = TipoBultoRadiactivo.TIPO_C
        ),
        RadiactivoOnu(
            codigo = "3330",
            designacion = "MATERIALES RADIACTIVOS, BULTOS DEL TIPO C, FISIONABLES",
            grupo = GrupoOnuRadiactivo.TIPO_C,
            fisionable = true,
            requiereAprobacion = true,
            tipoBulto = TipoBultoRadiactivo.TIPO_C
        ),
        RadiactivoOnu(
            codigo = "2919",
            designacion = "MATERIALES RADIACTIVOS, TRANSPORTADOS EN VIRTUD DE ARREGLOS ESPECIALES, no fisionables o fisionables exceptuados",
            grupo = GrupoOnuRadiactivo.ACUERDO_ESPECIAL,
            fisionable = false,
            requiereAprobacion = true,
            tipoBulto = TipoBultoRadiactivo.ACUERDO_ESPECIAL
        ),
        RadiactivoOnu(
            codigo = "3331",
            designacion = "MATERIALES RADIACTIVOS, TRANSPORTADOS EN VIRTUD DE ARREGLOS ESPECIALES, FISIONABLES",
            grupo = GrupoOnuRadiactivo.ACUERDO_ESPECIAL,
            fisionable = true,
            requiereAprobacion = true,
            tipoBulto = TipoBultoRadiactivo.ACUERDO_ESPECIAL
        ),
        RadiactivoOnu(
            codigo = "2977",
            designacion = "MATERIALES RADIACTIVOS, HEXAFLUORURO DE URANIO, FISIONABLE",
            grupo = GrupoOnuRadiactivo.UF6,
            fisionable = true,
            requiereAprobacion = true,
            tipoBulto = TipoBultoRadiactivo.TIPO_B_U,
            etiquetasSecundarias = listOf(EtiquetaRadiactiva.CLASE_6_1, EtiquetaRadiactiva.CLASE_8),
            esUf6 = true
        ),
        RadiactivoOnu(
            codigo = "2978",
            designacion = "MATERIALES RADIACTIVOS, HEXAFLUORURO DE URANIO, no fisionable o fisionable exceptuado",
            grupo = GrupoOnuRadiactivo.UF6,
            fisionable = false,
            requiereAprobacion = true,
            tipoBulto = TipoBultoRadiactivo.TIPO_B_U,
            etiquetasSecundarias = listOf(EtiquetaRadiactiva.CLASE_6_1, EtiquetaRadiactiva.CLASE_8),
            esUf6 = true
        )
    )

    fun porCodigo(codigo: String): RadiactivoOnu? =
        todos.firstOrNull { it.codigo == codigo.trim() }

    fun porGrupo(grupo: GrupoOnuRadiactivo): List<RadiactivoOnu> =
        todos.filter { it.grupo == grupo }

    fun grupos(): List<Pair<GrupoOnuRadiactivo, String>> = listOf(
        GrupoOnuRadiactivo.EXCEPTUADO to "Bultos exceptuados",
        GrupoOnuRadiactivo.INDUSTRIAL to "Bultos industriales (LSA/BAE y SCO/OCS)",
        GrupoOnuRadiactivo.TIPO_A to "Bultos Tipo A",
        GrupoOnuRadiactivo.TIPO_B_U to "Bultos Tipo B(U)",
        GrupoOnuRadiactivo.TIPO_B_M to "Bultos Tipo B(M)",
        GrupoOnuRadiactivo.TIPO_C to "Bultos Tipo C",
        GrupoOnuRadiactivo.UF6 to "Hexafluoruro de uranio",
        GrupoOnuRadiactivo.ACUERDO_ESPECIAL to "Arreglos especiales"
    )
}
