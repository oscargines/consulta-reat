package com.oscar.consultareat.data.radiactivos

import kotlin.math.ceil

object RadiactivosCalculator {

    private const val BQ_POR_TBQ = 1e12
    private const val MICROSV_POR_MSV = 1000.0
    private const val TOLERANCIA = 1e-9

    fun calcular(datos: DatosBultoRadiactivo): ResultadoBultoRadiactivo {
        val onu = RadiactivoOnuCatalog.porCodigo(datos.codigoOnu)
            ?: return resultadoError(
                datos = datos,
                mensaje = "No se ha encontrado el código ONU ${datos.codigoOnu} en el catálogo de la clase 7."
            )

        val exencion = evaluarExencion(datos)
        if (exencion.exento) {
            return resultadoExento(datos, onu, exencion)
        }

        if (onu.esExceptuado) {
            return calcularExceptuado(datos, onu)
        }

        return calcularRegulado(datos, onu)
    }

    private data class EvaluacionExencion(
        val exento: Boolean,
        val condicion: Boolean = false,
        val motivo: String? = null
    )

    private fun evaluarExencion(datos: DatosBultoRadiactivo): EvaluacionExencion {
        val rad = datos.radionucleido ?: return EvaluacionExencion(false)
        val actividad = datos.actividadBq ?: return EvaluacionExencion(false)
        if (actividad > rad.limiteEnvioBq + TOLERANCIA) {
            return EvaluacionExencion(false)
        }
        val masa = datos.masaKg
        if (masa == null || masa <= 0.0) {
            return EvaluacionExencion(
                exento = true,
                condicion = true,
                motivo = "No se ha indicado la masa: confirme que la actividad específica no supera " +
                    "${formatearBqG(rad.limiteMasicoBqG)}."
            )
        }
        val especifica = actividad / (masa * 1000.0)
        if (especifica > rad.limiteMasicoBqG + TOLERANCIA) {
            return EvaluacionExencion(false)
        }
        return EvaluacionExencion(
            exento = true,
            motivo = "Actividad específica ${formatearBqG(especifica)} ≤ " +
                "${formatearBqG(rad.limiteMasicoBqG)}."
        )
    }

    private fun resultadoExento(
        datos: DatosBultoRadiactivo,
        onu: RadiactivoOnu,
        evaluacion: EvaluacionExencion
    ): ResultadoBultoRadiactivo {
        val rad = datos.radionucleido
        val mensajes = mutableListOf<MensajeRadiactivo>()
        mensajes += MensajeRadiactivo(
            "No sujeto al ADR: la actividad total (${formatearActividad(datos.actividadBq ?: 0.0)}) " +
                "no supera el límite por envío exento (${formatearActividad(rad?.limiteEnvioBq ?: 0.0)}).",
            SeveridadMensaje.INFO,
            "ADR 2.2.7.1.1 y tabla 2.2.7.2.2.1"
        )
        evaluacion.motivo?.let {
            mensajes += MensajeRadiactivo(
                it,
                if (evaluacion.condicion) SeveridadMensaje.AVISO else SeveridadMensaje.INFO,
                "ADR 2.2.7.2.2.1"
            )
        }
        return ResultadoBultoRadiactivo(
            datos = datos,
            onu = onu,
            estado = EstadoTransporteRadiactivo.EXENTO,
            veredicto = if (evaluacion.condicion) {
                VeredictoTransporte.CON_CONDICIONES
            } else {
                VeredictoTransporte.SI
            },
            onuSugerido = null,
            designacionSugerida = null,
            tipoBulto = null,
            categoria = null,
            ti = null,
            csi = null,
            etiquetasBulto = emptyList(),
            mensajes = mensajes,
            requiereUsoExclusivo = false,
            esFisionable = datos.esFisionable,
            resumen = "No sujeto al ADR (exento)"
        )
    }

    fun calcularRemesa(
        bultos: List<ResultadoBultoRadiactivo>,
        contenedorPequeno: Boolean = false
    ): ResultadoRemesaRadiactiva {
        val mensajes = mutableListOf<MensajeRadiactivo>()
        val regulados = bultos.filter { it.estado == EstadoTransporteRadiactivo.REGULADO }
        val exceptuados = bultos.filter { it.estado == EstadoTransporteRadiactivo.EXCEPTUADO }
        val relevantes = regulados + exceptuados

        if (bultos.isEmpty()) {
            return ResultadoRemesaRadiactiva(
                bultos = emptyList(),
                veredicto = VeredictoTransporte.NO,
                sumaTi = 0.0,
                sumaCsi = 0.0,
                requiereUsoExclusivo = false,
                placas7D = false,
                panelesNaranja = false,
                panelesLaterales = false,
                etiquetasVehiculo = emptyList(),
                numerosOnu = emptyList(),
                mensajes = listOf(
                    MensajeRadiactivo(
                        "Añada al menos un bulto para calcular la remesa.",
                        SeveridadMensaje.ERROR
                    )
                )
            )
        }

        val sumaTi = relevantes.sumOf { (it.ti ?: 0.0) * it.datos.cantidadBultos }
        val sumaCsi = relevantes.sumOf { (it.csi ?: 0.0) * it.datos.cantidadBultos }
        val tiDesconocido = regulados.any { it.ti == null }
        val csiDesconocido = regulados.any { it.esFisionable && it.csi == null }

        if (tiDesconocido) {
            mensajes += MensajeRadiactivo(
                "Algún bulto no tiene dosis a 1 m ni TI: la suma de índices de transporte está incompleta.",
                SeveridadMensaje.AVISO,
                "ADR 5.1.5.3"
            )
        }
        if (csiDesconocido) {
            mensajes += MensajeRadiactivo(
                "Algún bulto fisionable no tiene índice de seguridad respecto a la criticidad (CSI/ISC).",
                SeveridadMensaje.AVISO,
                "ADR 5.1.5.3.3"
            )
        }
        val hayLsaScoConLimite = relevantes.any {
            it.datos.tipoLsaSco in setOf(
                TipoLsaSco.LSA_II,
                TipoLsaSco.LSA_III,
                TipoLsaSco.SCO_I,
                TipoLsaSco.SCO_II,
                TipoLsaSco.SCO_III
            )
        }
        if (hayLsaScoConLimite) {
            mensajes += MensajeRadiactivo(
                "Compruebe el límite de actividad por vehículo de la tabla C de CV33: 100 A2 para LSA-II/III combustibles o líquidos/gases y para SCO/OCS.",
                SeveridadMensaje.AVISO,
                "ADR 7.5.11 CV33 (2)"
            )
        }

        var requiereExclusivo = bultos.any { it.requiereUsoExclusivo }
        var veredicto = if (bultos.any { it.veredicto == VeredictoTransporte.NO }) {
            VeredictoTransporte.NO
        } else if (bultos.any { it.veredicto == VeredictoTransporte.CON_CONDICIONES }) {
            VeredictoTransporte.CON_CONDICIONES
        } else {
            VeredictoTransporte.SI
        }

        if (regulados.isNotEmpty() && !requiereExclusivo && sumaTi > 50.0 + TOLERANCIA) {
            requiereExclusivo = true
            veredicto = VeredictoTransporte.CON_CONDICIONES
            mensajes += MensajeRadiactivo(
                "La suma de índices de transporte supera 50: la remesa debe transportarse en uso exclusivo o dividirse.",
                SeveridadMensaje.AVISO,
                "ADR 7.5.11 CV33 (3.3) tabla D"
            )
        }
        if (regulados.isNotEmpty() && !requiereExclusivo && sumaCsi > 50.0 + TOLERANCIA) {
            requiereExclusivo = true
            veredicto = VeredictoTransporte.CON_CONDICIONES
            mensajes += MensajeRadiactivo(
                "La suma de ISC/CSI supera 50: la remesa debe transportarse en uso exclusivo.",
                SeveridadMensaje.AVISO,
                "ADR 7.5.11 CV33 (3.3) tabla E"
            )
        }
        if (sumaCsi > 100.0 + TOLERANCIA) {
            veredicto = VeredictoTransporte.NO
            mensajes += MensajeRadiactivo(
                "La suma de ISC/CSI supera 100, límite absoluto incluso en uso exclusivo.",
                SeveridadMensaje.ERROR,
                "ADR 7.5.11 CV33 (3.3) tabla E"
            )
        }

        val hayRegulados = regulados.isNotEmpty()
        val placas7D = hayRegulados && !contenedorPequeno
        val panelesNaranja = hayRegulados
        val numerosOnu = relevantes.map { it.datos.codigoOnu }.distinct()
        val panelesLaterales = hayRegulados &&
            requiereExclusivo &&
            numerosOnu.size == 1

        if (contenedorPequeno && hayRegulados) {
            mensajes += MensajeRadiactivo(
                "En contenedores pequeños no es obligatoria la placa-etiqueta 7D, pero sí el panel naranja del vehículo.",
                SeveridadMensaje.INFO,
                "ADR 5.3.1.1.3"
            )
        }
        if (exceptuados.isNotEmpty() && regulados.isEmpty()) {
            mensajes += MensajeRadiactivo(
                "Si el vehículo solo transporta bultos exceptuados, no lleva placas 7D ni paneles naranja. Si además transporta otras mercancías peligrosas, se señalizan esas mercancías.",
                SeveridadMensaje.INFO,
                "ADR 1.7.1.5.1"
            )
        }
        if (relevantes.any { it.datos.codigoOnu == "3507" }) {
            mensajes += MensajeRadiactivo(
                "El UN 3507 se transporta como clase 6.1 con peligro subsidiario de radiactividad y corrosividad. Revise la señalización del vehículo de clase 6.1/8 y los paneles naranja conforme a esas reglas; no lleva placa 7D.",
                SeveridadMensaje.AVISO,
                "ADR 3.3 disposición especial 369"
            )
        }
        if (panelesLaterales) {
            mensajes += MensajeRadiactivo(
                "Uso exclusivo con un solo número ONU: pueden añadirse paneles naranja laterales con el número de peligro y el ONU. Pueden omitirse si los paneles delantero y trasero ya llevan esos números y solo se transporta esa materia.",
                SeveridadMensaje.INFO,
                "ADR 5.3.2.1.4 y 5.3.2.1.6"
            )
        }
        if (requiereExclusivo) {
            mensajes += MensajeRadiactivo(
                "La remesa requiere uso exclusivo: un solo remitente y todas las operaciones de carga, descarga y envío conforme a sus instrucciones.",
                SeveridadMensaje.AVISO,
                "ADR 1.2.1 y 7.5.11 CV33"
            )
        }

        val etiquetasVehiculo = buildList {
            if (placas7D) add(EtiquetaRadiactiva.PLACA_7D)
            if (hayRegulados) {
                relevantes.flatMap { it.onu?.etiquetasSecundarias.orEmpty() }
                    .distinct()
                    .filter { it == EtiquetaRadiactiva.CLASE_6_1 || it == EtiquetaRadiactiva.CLASE_8 }
                    .forEach(::add)
            }
        }

        return ResultadoRemesaRadiactiva(
            bultos = bultos,
            veredicto = veredicto,
            sumaTi = sumaTi,
            sumaCsi = sumaCsi,
            requiereUsoExclusivo = requiereExclusivo,
            placas7D = placas7D,
            panelesNaranja = panelesNaranja,
            panelesLaterales = panelesLaterales,
            etiquetasVehiculo = etiquetasVehiculo,
            numerosOnu = numerosOnu,
            mensajes = mensajes
        )
    }

    fun calcularTi(dosis1mMicroSvH: Double?): Double? {
        if (dosis1mMicroSvH == null || dosis1mMicroSvH < 0.0) return null
        if (dosis1mMicroSvH <= 0.5) return 0.0
        return ceil(dosis1mMicroSvH) / 10.0
    }

    fun calcularCategoria(
        ti: Double?,
        dosisSuperficieMicroSvH: Double?
    ): CategoriaRadiactiva? {
        if (ti == null && dosisSuperficieMicroSvH == null) return null

        val categoriaTi = when {
            ti == null || ti <= 0.05 -> CategoriaRadiactiva.I_BLANCA
            ti <= 1.0 -> CategoriaRadiactiva.II_AMARILLA
            else -> CategoriaRadiactiva.III_AMARILLA
        }
        val categoriaSuperficie = when {
            dosisSuperficieMicroSvH == null || dosisSuperficieMicroSvH <= 5.0 -> CategoriaRadiactiva.I_BLANCA
            dosisSuperficieMicroSvH <= 500.0 -> CategoriaRadiactiva.II_AMARILLA
            else -> CategoriaRadiactiva.III_AMARILLA
        }
        return if (categoriaTi.ordinal >= categoriaSuperficie.ordinal) categoriaTi else categoriaSuperficie
    }

    private fun calcularExceptuado(
        datos: DatosBultoRadiactivo,
        onu: RadiactivoOnu
    ): ResultadoBultoRadiactivo {
        val mensajes = mutableListOf<MensajeRadiactivo>()
        var veredicto = VeredictoTransporte.SI
        val superficie = datos.dosisSuperficieMicroSvH

        if (superficie == null) {
            mensajes += MensajeRadiactivo(
                "Falta la dosis en superficie. Para un bulto exceptuado no puede superar 5 µSv/h.",
                SeveridadMensaje.AVISO,
                "ADR 2.2.7.2.4.1.2"
            )
            veredicto = VeredictoTransporte.CON_CONDICIONES
        } else if (superficie > 5.0 + TOLERANCIA) {
            mensajes += MensajeRadiactivo(
                "La dosis en superficie (${formatearDosis(superficie)}) supera 5 µSv/h: no puede clasificarse como bulto exceptuado.",
                SeveridadMensaje.ERROR,
                "ADR 2.2.7.2.4.1.2"
            )
            veredicto = VeredictoTransporte.NO
        }

        if (onu.codigo == "3507") {
            val masa = datos.masaUf6Kg
            if (masa == null) {
                mensajes += MensajeRadiactivo(
                    "Indique la masa de hexafluoruro de uranio; debe ser inferior a 0,1 kg por bulto.",
                    SeveridadMensaje.AVISO,
                    "ADR 2.2.7.2.4.1.5"
                )
                veredicto = VeredictoTransporte.CON_CONDICIONES
            } else if (masa >= 0.1) {
                mensajes += MensajeRadiactivo(
                    "La masa de UF6 debe ser inferior a 0,1 kg para el UN 3507.",
                    SeveridadMensaje.ERROR,
                    "ADR 2.2.7.2.4.1.5"
                )
                veredicto = VeredictoTransporte.NO
            }
        }

        if (onu.codigo == "2911") {
            mensajes += MensajeRadiactivo(
                "Compruebe también el límite de actividad por artículo de la columna 2 de la tabla 2.2.7.2.4.1.2.",
                SeveridadMensaje.INFO,
                "ADR 2.2.7.2.4.1.3"
            )
        }

        val requiereDatosActividad = onu.codigo == "2910" || onu.codigo == "2911"
        if (requiereDatosActividad) {
            val rad = datos.radionucleido
            val actividad = datos.actividadBq
            if (rad == null || actividad == null) {
                mensajes += MensajeRadiactivo(
                    "Indique el radionúclido y la actividad total para comprobar los límites del bulto exceptuado.",
                    SeveridadMensaje.ERROR,
                    "ADR 2.2.7.2.4.1.2"
                )
                veredicto = VeredictoTransporte.NO
            } else {
                val limite = limiteBultoExceptuado(onu, datos, rad)
                if (limite != null && actividad > limite + TOLERANCIA) {
                    val sugerencia = sugerirOnu(datos, rad, onu)
                    mensajes += MensajeRadiactivo(
                        "La actividad (${formatearActividad(actividad)}) supera el límite de bulto exceptuado (${formatearActividad(limite)}). No puede transportarse con el UN ${onu.codigo}.",
                        SeveridadMensaje.ERROR,
                        "ADR 2.2.7.2.4.1.2 tabla"
                    )
                    return resultadoError(
                        datos = datos,
                        mensaje = mensajes.last().texto,
                        onu = onu,
                        onuSugerido = sugerencia.first,
                        designacionSugerida = sugerencia.second,
                        mensajesAdicionales = mensajes.dropLast(1)
                    )
                }
            }
        }

        if (datos.esFisionable || onu.fisionable) {
            val masa = datos.masaFisionableG
            when {
                masa == null -> {
                    mensajes += MensajeRadiactivo(
                        "No se permite material fisionable en bultos exceptuados salvo las excepciones del ADR 2.2.7.2.3.5 a) a f). Indique la masa de nucleidos fisionables.",
                        SeveridadMensaje.AVISO,
                        "ADR 2.2.7.2.3.5"
                    )
                    veredicto = VeredictoTransporte.CON_CONDICIONES
                }
                masa <= 2.0 + TOLERANCIA -> {
                    mensajes += MensajeRadiactivo(
                        "Fisión exceptuada por masa (≤ 2 g por bulto). El envío no debe superar 15 g de nucleidos fisionables.",
                        SeveridadMensaje.INFO,
                        "ADR 2.2.7.2.3.5 d) y 7.5.11 CV33 (4.3) d)"
                    )
                }
                masa <= 45.0 + TOLERANCIA -> {
                    mensajes += MensajeRadiactivo(
                        "Fisión exceptuada por masa (≤ 45 g), pero exige uso exclusivo y un máximo de 45 g por envío.",
                        SeveridadMensaje.AVISO,
                        "ADR 2.2.7.2.3.5 e) y 7.5.11 CV33 (4.3) e)"
                    )
                    veredicto = VeredictoTransporte.CON_CONDICIONES
                }
                else -> {
                    mensajes += MensajeRadiactivo(
                        "La masa de nucleidos fisionables supera las excepciones: no puede ir en un bulto exceptuado.",
                        SeveridadMensaje.ERROR,
                        "ADR 2.2.7.2.3.5"
                    )
                    veredicto = VeredictoTransporte.NO
                }
            }
        }

        val etiquetas = buildList {
            if (onu.codigo in setOf("2910", "2911", "3507")) {
                add(EtiquetaRadiactiva.MARCA_RADIOACTIVE)
            }
            addAll(onu.etiquetasSecundarias)
        }.distinct()

        val estado = if (veredicto == VeredictoTransporte.NO) {
            EstadoTransporteRadiactivo.REGULADO
        } else {
            EstadoTransporteRadiactivo.EXCEPTUADO
        }

        mensajes += MensajeRadiactivo(
            "Bulto exceptuado: no lleva etiquetas 7A/7B/7C ni placas 7D. Debe llevar la marca RADIOACTIVE cuando proceda y el marcado del UN.",
            SeveridadMensaje.INFO,
            "ADR 1.7.1.5 y 5.1.5.4"
        )
        mensajes += MensajeRadiactivo(
            "Documentación: el número ONU y el nombre y dirección del expedidor y destinatario deben figurar en el documento de transporte. Se aplican las disposiciones reducidas del ADR 1.7.1.5.",
            SeveridadMensaje.INFO,
            "ADR 5.1.5.4.2"
        )
        if (onu.codigo == "3507") {
            mensajes += MensajeRadiactivo(
                "El UN 3507 se clasifica como clase 6.1 con peligros subsidiarios de radiactividad y corrosividad (disposición especial 369). No lleva etiqueta de clase 7; revise las etiquetas 6.1 y 8 y la señalización del vehículo conforme a las reglas de la clase 6.1.",
                SeveridadMensaje.AVISO,
                "ADR 3.3 disposición especial 369"
            )
        }

        return ResultadoBultoRadiactivo(
            datos = datos,
            onu = onu,
            estado = estado,
            veredicto = veredicto,
            onuSugerido = if (veredicto == VeredictoTransporte.NO) {
                sugerirOnu(datos, datos.radionucleido, onu).first
            } else {
                null
            },
            designacionSugerida = if (veredicto == VeredictoTransporte.NO) {
                sugerirOnu(datos, datos.radionucleido, onu).second
            } else {
                null
            },
            tipoBulto = TipoBultoRadiactivo.EXCEPTUADO,
            categoria = null,
            ti = null,
            csi = null,
            etiquetasBulto = etiquetas,
            mensajes = mensajes,
            requiereUsoExclusivo = datos.usoExclusivo,
            esFisionable = datos.esFisionable || onu.fisionable,
            resumen = "Bulto exceptuado UN ${onu.codigo}"
        )
    }

    private fun calcularRegulado(
        datos: DatosBultoRadiactivo,
        onu: RadiactivoOnu
    ): ResultadoBultoRadiactivo {
        val mensajes = mutableListOf<MensajeRadiactivo>()
        var veredicto = VeredictoTransporte.SI
        var requiereExclusivo = datos.usoExclusivo
        val superficie = datos.dosisSuperficieMicroSvH
        val ti = datos.tiManual?.coerceAtLeast(0.0) ?: calcularTi(datos.dosis1mMicroSvH)
        val esFisionable = datos.esFisionable || onu.fisionable
        val csi = datos.csi

        if (superficie == null) {
            mensajes += MensajeRadiactivo(
                "Falta la dosis en superficie. Es necesaria para determinar la categoría y comprobar los límites.",
                SeveridadMensaje.AVISO,
                "ADR 5.1.5.3.4"
            )
            veredicto = VeredictoTransporte.CON_CONDICIONES
        } else if (superficie > 10_000.0 + TOLERANCIA) {
            mensajes += MensajeRadiactivo(
                "La dosis en superficie supera 10 mSv/h: no está permitido el transporte.",
                SeveridadMensaje.ERROR,
                "ADR 4.1.9.1.12 y 7.5.11 CV33 (3.5)"
            )
            veredicto = VeredictoTransporte.NO
        } else if (superficie > 2_000.0 + TOLERANCIA) {
            if (!datos.usoExclusivo) {
                mensajes += MensajeRadiactivo(
                    "La dosis en superficie supera 2 mSv/h: solo puede transportarse en uso exclusivo.",
                    SeveridadMensaje.AVISO,
                    "ADR 4.1.9.1.11 y 7.5.11 CV33 (3.5)"
                )
                veredicto = VeredictoTransporte.CON_CONDICIONES
            }
            requiereExclusivo = true
        }

        if (ti == null) {
            mensajes += MensajeRadiactivo(
                "No se ha indicado la dosis a 1 m ni un TI: no se puede completar el índice de transporte ni la suma del vehículo.",
                SeveridadMensaje.AVISO,
                "ADR 5.1.5.3.1"
            )
            veredicto = VeredictoTransporte.CON_CONDICIONES
        } else if (ti > 10.0 + TOLERANCIA) {
            if (!datos.usoExclusivo) {
                mensajes += MensajeRadiactivo(
                    "El índice de transporte supera 10: solo puede transportarse en uso exclusivo.",
                    SeveridadMensaje.AVISO,
                    "ADR 4.1.9.1.10 y 7.5.11 CV33 (3.4)"
                )
                veredicto = VeredictoTransporte.CON_CONDICIONES
            }
            requiereExclusivo = true
        }

        if (esFisionable) {
            if (!datos.certificadoAprobacion) {
                mensajes += MensajeRadiactivo(
                    "Si no se aplica una excepción de fisión del ADR 2.2.7.2.3.5, el bulto fisionable requiere aprobación de la autoridad competente.",
                    SeveridadMensaje.AVISO,
                    "ADR 5.1.5.2.1 y 6.4.11"
                )
                veredicto = maxVeredicto(veredicto, VeredictoTransporte.CON_CONDICIONES)
            }
            if (!onu.fisionable) {
                mensajes += MensajeRadiactivo(
                    "El código UN ${onu.codigo} no es el epígrafe FISIONABLE. Si los nucleidos fisionables no están exceptuados, utilice el código FISIONABLE correspondiente.",
                    SeveridadMensaje.AVISO,
                    "ADR 2.2.7.2.3.5 y tabla 2.2.7.2.1.1"
                )
                veredicto = VeredictoTransporte.CON_CONDICIONES
            }
            if (csi == null) {
                mensajes += MensajeRadiactivo(
                    "Material fisionable sin CSI/ISC: indique el índice de seguridad respecto a la criticidad.",
                    SeveridadMensaje.AVISO,
                    "ADR 5.1.5.3.3"
                )
                veredicto = VeredictoTransporte.CON_CONDICIONES
            } else {
                if (csi > 100.0 + TOLERANCIA) {
                    mensajes += MensajeRadiactivo(
                        "El CSI/ISC supera 100: no está permitido.",
                        SeveridadMensaje.ERROR,
                        "ADR 7.5.11 CV33 (3.3) tabla E"
                    )
                    veredicto = VeredictoTransporte.NO
                } else if (csi > 50.0 + TOLERANCIA) {
                    if (!datos.usoExclusivo) {
                        mensajes += MensajeRadiactivo(
                            "El CSI/ISC supera 50: solo puede transportarse en uso exclusivo.",
                            SeveridadMensaje.AVISO,
                            "ADR 4.1.9.1.10 y 7.5.11 CV33 (3.4)"
                        )
                        veredicto = VeredictoTransporte.CON_CONDICIONES
                    }
                    requiereExclusivo = true
                }
            }
        }

        var tipoBulto = onu.tipoBulto
        when (onu.grupo) {
            GrupoOnuRadiactivo.INDUSTRIAL -> {
                val validacion = validarIndustrial(datos, onu, mensajes)
                tipoBulto = validacion.tipoBulto
                if (validacion.error) veredicto = VeredictoTransporte.NO
                if (validacion.condicion) veredicto = maxVeredicto(veredicto, VeredictoTransporte.CON_CONDICIONES)
                if (validacion.requiereExclusivo) requiereExclusivo = true
            }

            GrupoOnuRadiactivo.TIPO_A -> {
                val rad = datos.radionucleido
                val actividad = datos.actividadBq
                val formaEsperada = if (onu.codigo == "3332" || onu.codigo == "3333") {
                    FormaRadiactiva.ESPECIAL
                } else {
                    FormaRadiactiva.NO_ESPECIAL
                }
                if (datos.forma != formaEsperada) {
                    mensajes += MensajeRadiactivo(
                        "El UN ${onu.codigo} corresponde a ${if (formaEsperada == FormaRadiactiva.ESPECIAL) "materia en forma especial" else "materia no especial"}; revise la forma seleccionada.",
                        SeveridadMensaje.ERROR,
                        "ADR 2.2.7.2.4.4"
                    )
                    veredicto = VeredictoTransporte.NO
                }
                if (rad == null || actividad == null) {
                    mensajes += MensajeRadiactivo(
                        "Indique el radionúclido y la actividad para comprobar el límite del bulto Tipo A.",
                        SeveridadMensaje.ERROR,
                        "ADR 2.2.7.2.4.4"
                    )
                    veredicto = VeredictoTransporte.NO
                } else {
                    val limite = if (datos.forma == FormaRadiactiva.ESPECIAL) rad.a1Bq else rad.a2Bq
                    if (limite != null && actividad > limite + TOLERANCIA) {
                        val sugerencia = sugerirOnu(datos, rad, onu)
                        mensajes += MensajeRadiactivo(
                            "La actividad (${formatearActividad(actividad)}) supera ${if (datos.forma == FormaRadiactiva.ESPECIAL) "A1" else "A2"} " +
                                "(${formatearActividad(limite)}): no puede transportarse en un bulto Tipo A. " +
                                "Se requiere un bulto Tipo B o Tipo C aprobado.",
                            SeveridadMensaje.ERROR,
                            "ADR 2.2.7.2.4.4"
                        )
                        veredicto = VeredictoTransporte.NO
                        return resultadoError(
                            datos = datos,
                            mensaje = mensajes.last().texto,
                            onu = onu,
                            onuSugerido = sugerencia.first,
                            designacionSugerida = sugerencia.second,
                            mensajesAdicionales = mensajes.dropLast(1)
                        )
                    }
                }
            }

            GrupoOnuRadiactivo.TIPO_B_U,
            GrupoOnuRadiactivo.TIPO_B_M,
            GrupoOnuRadiactivo.TIPO_C,
            GrupoOnuRadiactivo.UF6 -> {
                if (!datos.certificadoAprobacion) {
                    mensajes += MensajeRadiactivo(
                        "Este tipo de bulto requiere un certificado de aprobación de la autoridad competente. No se ha confirmado el certificado.",
                        SeveridadMensaje.AVISO,
                        if (onu.grupo == GrupoOnuRadiactivo.TIPO_B_M) "ADR 5.1.5.1.2 y 6.4.23" else "ADR 5.1.5.2"
                    )
                    veredicto = VeredictoTransporte.CON_CONDICIONES
                }
                if (onu.grupo == GrupoOnuRadiactivo.UF6 && datos.masaUf6Kg == null) {
                    mensajes += MensajeRadiactivo(
                        "Indique la masa de hexafluoruro de uranio para comprobar el límite de 0,1 kg y las condiciones del bulto.",
                        SeveridadMensaje.AVISO,
                        "ADR 2.2.7.2.4.5"
                    )
                    veredicto = VeredictoTransporte.CON_CONDICIONES
                }
            }

            GrupoOnuRadiactivo.ACUERDO_ESPECIAL -> {
                mensajes += MensajeRadiactivo(
                    "Transporte en virtud de arreglos especiales: requiere autorización de la autoridad competente y categoría III-AMARILLA.",
                    SeveridadMensaje.AVISO,
                    "ADR 1.7.4 y 5.1.5.3.4 d)"
                )
                veredicto = VeredictoTransporte.CON_CONDICIONES
            }

            GrupoOnuRadiactivo.EXCEPTUADO -> Unit
        }

        val categoria = if (onu.grupo == GrupoOnuRadiactivo.ACUERDO_ESPECIAL) {
            CategoriaRadiactiva.III_AMARILLA
        } else {
            calcularCategoria(ti, superficie)
        }
        if (categoria == null) {
            mensajes += MensajeRadiactivo(
                "No se ha podido determinar la categoría del bulto por falta de dosis o TI.",
                SeveridadMensaje.AVISO,
                "ADR 5.1.5.3.4"
            )
            veredicto = VeredictoTransporte.CON_CONDICIONES
        }

        if (requiereExclusivo && !datos.usoExclusivo) {
            veredicto = maxVeredicto(veredicto, VeredictoTransporte.CON_CONDICIONES)
        }

        val etiquetas = buildList {
            when (categoria) {
                CategoriaRadiactiva.I_BLANCA -> add(EtiquetaRadiactiva.CATEGORIA_I_7A)
                CategoriaRadiactiva.II_AMARILLA -> add(EtiquetaRadiactiva.CATEGORIA_II_7B)
                CategoriaRadiactiva.III_AMARILLA -> add(EtiquetaRadiactiva.CATEGORIA_III_7C)
                null -> Unit
            }
            if (esFisionable) add(EtiquetaRadiactiva.FISIONABLE_7E)
            addAll(onu.etiquetasSecundarias)
        }.distinct()

        if (veredicto == VeredictoTransporte.NO) {
            val sugerencia = sugerirOnu(datos, datos.radionucleido, onu)
            return resultadoError(
                datos = datos,
                mensaje = mensajes.firstOrNull { it.severidad == SeveridadMensaje.ERROR }?.texto
                    ?: "El bulto no cumple las condiciones para el transporte.",
                onu = onu,
                onuSugerido = sugerencia.first,
                designacionSugerida = sugerencia.second,
                mensajesAdicionales = mensajes
            )
        }

        mensajes += MensajeRadiactivo(
            "Etiquetas del bulto: ${etiquetasTexto(etiquetas)}. Se colocan en dos lados opuestos (cuatro en contenedores o cisternas).",
            SeveridadMensaje.INFO,
            "ADR 5.2.2.1.11"
        )
        mensajes += MensajeRadiactivo(
            "Documento de transporte: deben constar el UN, la designación oficial, la clase 7, la actividad, la categoría, el TI, el CSI/ISC cuando proceda, el uso exclusivo y la marca del certificado de aprobación.",
            SeveridadMensaje.INFO,
            "ADR 5.4.1.2.5.1"
        )
        if (requiereExclusivo) {
            mensajes += MensajeRadiactivo(
                "La remesa requiere uso exclusivo según los datos del bulto.",
                SeveridadMensaje.AVISO,
                "ADR 7.5.11 CV33"
            )
        }

        val resumen = buildString {
            append("UN ${onu.codigo}")
            tipoBulto?.let { append(" - ${textoTipoBulto(it)}") }
            categoria?.let { append(" - ${textoCategoria(it)}") }
            ti?.let { append(" - TI ${formatearDecimal(it)}") }
        }

        return ResultadoBultoRadiactivo(
            datos = datos,
            onu = onu,
            estado = EstadoTransporteRadiactivo.REGULADO,
            veredicto = veredicto,
            onuSugerido = null,
            designacionSugerida = null,
            tipoBulto = tipoBulto,
            categoria = categoria,
            ti = ti,
            csi = csi,
            etiquetasBulto = etiquetas,
            mensajes = mensajes,
            requiereUsoExclusivo = requiereExclusivo,
            esFisionable = esFisionable,
            resumen = resumen
        )
    }

    private data class ValidacionIndustrial(
        val tipoBulto: TipoBultoRadiactivo?,
        val error: Boolean = false,
        val condicion: Boolean = false,
        val requiereExclusivo: Boolean = false
    )

    private fun validarIndustrial(
        datos: DatosBultoRadiactivo,
        onu: RadiactivoOnu,
        mensajes: MutableList<MensajeRadiactivo>
    ): ValidacionIndustrial {
        val tipo = datos.tipoLsaSco
        if (tipo == null) {
            mensajes += MensajeRadiactivo(
                "Seleccione el grupo LSA/BAE u SCO/OCS del contenido.",
                SeveridadMensaje.ERROR,
                "ADR 2.2.7.2.3.1 y 2.2.7.2.3.2"
            )
            return ValidacionIndustrial(null, error = true)
        }

        val esperado = when (onu.codigo) {
            "2912" -> setOf(TipoLsaSco.LSA_I)
            "3321" -> setOf(TipoLsaSco.LSA_II)
            "3322" -> setOf(TipoLsaSco.LSA_III)
            "3324" -> setOf(TipoLsaSco.LSA_II)
            "3325" -> setOf(TipoLsaSco.LSA_III)
            "2913" -> setOf(TipoLsaSco.SCO_I, TipoLsaSco.SCO_II, TipoLsaSco.SCO_III)
            "3326" -> setOf(TipoLsaSco.SCO_I, TipoLsaSco.SCO_II)
            else -> emptySet()
        }
        if (tipo !in esperado) {
            val sugerencia = sugerirOnu(datos, datos.radionucleido, onu)
            mensajes += MensajeRadiactivo(
                "El grupo ${textoLsaSco(tipo)} no corresponde al UN ${onu.codigo}. ${sugerencia.second?.let { "Le corresponde: $it." } ?: ""}".trim(),
                SeveridadMensaje.ERROR,
                "ADR 2.2.7.2.4.2 y 2.2.7.2.4.3"
            )
            return ValidacionIndustrial(null, error = true)
        }

        if (tipo == TipoLsaSco.SCO_III) {
            mensajes += MensajeRadiactivo(
                "SCO-III/OCS-III exige aprobación multilateral, plan de transporte y uso exclusivo.",
                SeveridadMensaje.AVISO,
                "ADR 4.1.9.2.4 e)"
            )
        }

        val tipoBulto = tipoBultoIndustrial(tipo, datos.estadoFisico, datos.usoExclusivo)
        mensajes += MensajeRadiactivo(
            "Para ${textoLsaSco(tipo)} en estado ${textoEstadoFisico(datos.estadoFisico)} y ${if (datos.usoExclusivo) "uso exclusivo" else "uso no exclusivo"}, el bulto industrial mínimo es ${textoTipoBulto(tipoBulto)}.",
            SeveridadMensaje.INFO,
            "ADR 4.1.9.2.5"
        )

        var condicion = tipo == TipoLsaSco.SCO_III
        var requiereExclusivo = tipo == TipoLsaSco.SCO_III
        var actividadExcede = false

        val rad = datos.radionucleido
        if (rad != null) {
            val a2 = rad.a2Bq
            val especifica = datos.actividadEspecificaBqG
            if (especifica != null && a2 != null && a2.isFinite()) {
                val limite = when (tipo) {
                    TipoLsaSco.LSA_I -> rad.limiteMasicoBqG * 30.0
                    TipoLsaSco.LSA_II -> if (datos.estadoFisico == EstadoFisicoRadiactivo.LIQUIDO) {
                        a2 * 1e-5
                    } else {
                        a2 * 1e-4
                    }
                    TipoLsaSco.LSA_III -> a2 * 2e-3
                    else -> null
                }
                if (limite != null && especifica > limite + TOLERANCIA) {
                    mensajes += MensajeRadiactivo(
                        "La actividad específica indicada supera el límite para ${textoLsaSco(tipo)}.",
                        SeveridadMensaje.ERROR,
                        "ADR 2.2.7.2.3.1"
                    )
                    actividadExcede = true
                }
            }

            if (tipo == TipoLsaSco.LSA_II && datos.estadoFisico == EstadoFisicoRadiactivo.LIQUIDO &&
                rad.codigo == "H-3" && datos.actividadBq != null && datos.masaKg != null && datos.masaKg > 0
            ) {
                val tbqPorLitro = datos.actividadBq / BQ_POR_TBQ / datos.masaKg
                if (tbqPorLitro > 0.8 + TOLERANCIA) {
                    mensajes += MensajeRadiactivo(
                        "El agua tritiada supera 0,8 TBq/l y no cumple LSA-II.",
                        SeveridadMensaje.ERROR,
                        "ADR 2.2.7.2.3.1 b) i)"
                    )
                    actividadExcede = true
                }
            }
        }

        if (tipo in setOf(TipoLsaSco.SCO_I, TipoLsaSco.SCO_II)) {
            val validacion = validarContaminacion(datos, tipo, mensajes)
            if (validacion.error) actividadExcede = true
            if (validacion.condicion) condicion = true
        }

        return ValidacionIndustrial(
            tipoBulto = tipoBulto,
            error = actividadExcede,
            condicion = condicion,
            requiereExclusivo = requiereExclusivo
        )
    }

    private data class ValidacionContaminacion(
        val error: Boolean = false,
        val condicion: Boolean = false
    )

    private fun validarContaminacion(
        datos: DatosBultoRadiactivo,
        tipo: TipoLsaSco,
        mensajes: MutableList<MensajeRadiactivo>
    ): ValidacionContaminacion {
        val transitoria = datos.contaminacionTransitoriaAccesible
        val noTransitoria = datos.contaminacionNoTransitoriaAccesible
        val inaccesible = datos.contaminacionInaccesible

        if (transitoria == null && noTransitoria == null && inaccesible == null) {
            mensajes += MensajeRadiactivo(
                "Faltan los valores de contaminación superficial para comprobar ${textoLsaSco(tipo)}.",
                SeveridadMensaje.AVISO,
                "ADR 2.2.7.2.3.2"
            )
            return ValidacionContaminacion(condicion = true)
        }

        val factorAlfa = if (datos.emisor == EmisorContaminacion.OTROS_ALFA) 0.1 else 1.0
        if (tipo == TipoLsaSco.SCO_I) {
            val limiteTransitoria = 4.0 * factorAlfa
            val limiteNoTransitoria = 4e4 * factorAlfa
            val limiteInaccesible = 4e4 * factorAlfa
            if ((transitoria ?: 0.0) > limiteTransitoria + TOLERANCIA ||
                (noTransitoria ?: 0.0) > limiteNoTransitoria + TOLERANCIA ||
                (inaccesible ?: 0.0) > limiteInaccesible + TOLERANCIA
            ) {
                mensajes += MensajeRadiactivo(
                    "Los valores de contaminación superan los límites de SCO-I/OCS-I.",
                    SeveridadMensaje.ERROR,
                    "ADR 2.2.7.2.3.2 a)"
                )
                return ValidacionContaminacion(error = true)
            }
        } else {
            val limiteTransitoria = 400.0 * factorAlfa
            val limiteNoTransitoria = 8e5 * factorAlfa
            val limiteInaccesible = 8e5 * factorAlfa
            if ((transitoria ?: 0.0) > limiteTransitoria + TOLERANCIA ||
                (noTransitoria ?: 0.0) > limiteNoTransitoria + TOLERANCIA ||
                (inaccesible ?: 0.0) > limiteInaccesible + TOLERANCIA
            ) {
                mensajes += MensajeRadiactivo(
                    "Los valores de contaminación superan los límites de SCO-II/OCS-II.",
                    SeveridadMensaje.ERROR,
                    "ADR 2.2.7.2.3.2 b)"
                )
                return ValidacionContaminacion(error = true)
            }
        }
        return ValidacionContaminacion()
    }

    private fun tipoBultoIndustrial(
        tipo: TipoLsaSco,
        estado: EstadoFisicoRadiactivo,
        usoExclusivo: Boolean
    ): TipoBultoRadiactivo = when (tipo) {
        TipoLsaSco.LSA_I -> if (estado == EstadoFisicoRadiactivo.LIQUIDO && !usoExclusivo) {
            TipoBultoRadiactivo.IP2
        } else {
            TipoBultoRadiactivo.IP1
        }
        TipoLsaSco.LSA_II -> if (estado == EstadoFisicoRadiactivo.SOLIDO || usoExclusivo) {
            TipoBultoRadiactivo.IP2
        } else {
            TipoBultoRadiactivo.IP3
        }
        TipoLsaSco.LSA_III -> if (usoExclusivo) TipoBultoRadiactivo.IP2 else TipoBultoRadiactivo.IP3
        TipoLsaSco.SCO_I -> TipoBultoRadiactivo.IP1
        TipoLsaSco.SCO_II -> TipoBultoRadiactivo.IP2
        TipoLsaSco.SCO_III -> TipoBultoRadiactivo.IP2
    }

    private fun limiteBultoExceptuado(
        onu: RadiactivoOnu,
        datos: DatosBultoRadiactivo,
        rad: Radionucleido
    ): Double? {
        val a1 = rad.a1Bq
        val a2 = rad.a2Bq
        return when (onu.codigo) {
            "2910" -> when (datos.estadoFisico) {
                EstadoFisicoRadiactivo.SOLIDO -> if (datos.forma == FormaRadiactiva.ESPECIAL) {
                    a1?.times(1e-3)
                } else {
                    a2?.times(1e-3)
                }
                EstadoFisicoRadiactivo.LIQUIDO -> a2?.times(1e-4)
                EstadoFisicoRadiactivo.GAS -> when {
                    rad.codigo == "H-3" -> a2?.times(2e-2)
                    datos.forma == FormaRadiactiva.ESPECIAL -> a1?.times(1e-3)
                    else -> a2?.times(1e-3)
                }
            }
            "2911" -> when (datos.estadoFisico) {
                EstadoFisicoRadiactivo.SOLIDO -> if (datos.forma == FormaRadiactiva.ESPECIAL) a1 else a2
                EstadoFisicoRadiactivo.LIQUIDO -> a2?.times(1e-1)
                EstadoFisicoRadiactivo.GAS -> when {
                    rad.codigo == "H-3" -> a2?.times(2e-1)
                    datos.forma == FormaRadiactiva.ESPECIAL -> a1?.times(1e-2)
                    else -> a2?.times(1e-2)
                }
            }
            else -> null
        }
    }

    private fun sugerirOnu(
        datos: DatosBultoRadiactivo,
        rad: Radionucleido?,
        onuActual: RadiactivoOnu?
    ): Pair<String?, String?> {
        if (datos.tipoLsaSco != null) {
            val codigo = when (datos.tipoLsaSco) {
                TipoLsaSco.LSA_I -> "2912"
                TipoLsaSco.LSA_II -> if (datos.esFisionable) "3324" else "3321"
                TipoLsaSco.LSA_III -> if (datos.esFisionable) "3325" else "3322"
                TipoLsaSco.SCO_I, TipoLsaSco.SCO_II ->
                    if (datos.esFisionable) "3326" else "2913"
                TipoLsaSco.SCO_III -> "2913"
            }
            return codigo to RadiactivoOnuCatalog.porCodigo(codigo)?.designacion
        }

        if (onuActual?.esUf6 == true || datos.masaUf6Kg != null) {
            val codigo = if (datos.esFisionable) "2977" else "2978"
            return codigo to RadiactivoOnuCatalog.porCodigo(codigo)?.designacion
        }

        if (rad != null && datos.actividadBq != null) {
            val limite = if (datos.forma == FormaRadiactiva.ESPECIAL) rad.a1Bq else rad.a2Bq
            val dentroTipoA = limite == null || datos.actividadBq <= limite + TOLERANCIA
            val codigo = when {
                dentroTipoA && datos.forma == FormaRadiactiva.ESPECIAL && datos.esFisionable -> "3333"
                dentroTipoA && datos.forma == FormaRadiactiva.ESPECIAL -> "3332"
                dentroTipoA && datos.esFisionable -> "3327"
                dentroTipoA -> "2915"
                datos.esFisionable -> "3328"
                else -> "2916"
            }
            return codigo to RadiactivoOnuCatalog.porCodigo(codigo)?.designacion
        }
        return null to null
    }

    private fun resultadoError(
        datos: DatosBultoRadiactivo,
        mensaje: String,
        onu: RadiactivoOnu? = RadiactivoOnuCatalog.porCodigo(datos.codigoOnu),
        onuSugerido: String? = null,
        designacionSugerida: String? = null,
        mensajesAdicionales: List<MensajeRadiactivo> = emptyList()
    ): ResultadoBultoRadiactivo = ResultadoBultoRadiactivo(
        datos = datos,
        onu = onu,
        estado = EstadoTransporteRadiactivo.REGULADO,
        veredicto = VeredictoTransporte.NO,
        onuSugerido = onuSugerido,
        designacionSugerida = designacionSugerida,
        tipoBulto = onu?.tipoBulto,
        categoria = null,
        ti = datos.tiManual ?: calcularTi(datos.dosis1mMicroSvH),
        csi = datos.csi,
        etiquetasBulto = emptyList(),
        mensajes = mensajesAdicionales + MensajeRadiactivo(mensaje, SeveridadMensaje.ERROR),
        requiereUsoExclusivo = datos.usoExclusivo,
        esFisionable = datos.esFisionable || onu?.fisionable == true,
        resumen = "No transportable"
    )

    private fun maxVeredicto(
        a: VeredictoTransporte,
        b: VeredictoTransporte
    ): VeredictoTransporte = if (a.ordinal >= b.ordinal) a else b

    private fun formatearBqG(valor: Double): String = "${formatearDecimal(valor)} Bq/g"

    private fun formatearActividad(bq: Double): String = when {
        !bq.isFinite() -> "Ilimitada"
        bq >= 1e12 -> "${formatearDecimal(bq / 1e12)} TBq"
        bq >= 1e9 -> "${formatearDecimal(bq / 1e9)} GBq"
        bq >= 1e6 -> "${formatearDecimal(bq / 1e6)} MBq"
        bq >= 1e3 -> "${formatearDecimal(bq / 1e3)} kBq"
        else -> "${formatearDecimal(bq)} Bq"
    }

    private fun formatearDosis(microSvH: Double): String = when {
        microSvH >= 1000.0 -> "${formatearDecimal(microSvH / 1000.0)} mSv/h"
        else -> "${formatearDecimal(microSvH)} µSv/h"
    }

    private fun formatearDecimal(valor: Double): String =
        if (valor == valor.toLong().toDouble()) {
            valor.toLong().toString()
        } else {
            String.format(java.util.Locale.US, "%.1f", valor)
        }

    fun textoCategoria(categoria: CategoriaRadiactiva): String = when (categoria) {
        CategoriaRadiactiva.I_BLANCA -> "Categoría I-BLANCA"
        CategoriaRadiactiva.II_AMARILLA -> "Categoría II-AMARILLA"
        CategoriaRadiactiva.III_AMARILLA -> "Categoría III-AMARILLA"
    }

    fun textoTipoBulto(tipo: TipoBultoRadiactivo): String = when (tipo) {
        TipoBultoRadiactivo.EXCEPTUADO -> "Bulto exceptuado"
        TipoBultoRadiactivo.IP1 -> "Bulto industrial IP-1"
        TipoBultoRadiactivo.IP2 -> "Bulto industrial IP-2"
        TipoBultoRadiactivo.IP3 -> "Bulto industrial IP-3"
        TipoBultoRadiactivo.TIPO_A -> "Bulto Tipo A"
        TipoBultoRadiactivo.TIPO_B_U -> "Bulto Tipo B(U)"
        TipoBultoRadiactivo.TIPO_B_M -> "Bulto Tipo B(M)"
        TipoBultoRadiactivo.TIPO_C -> "Bulto Tipo C"
        TipoBultoRadiactivo.ACUERDO_ESPECIAL -> "Arreglo especial"
    }

    fun etiquetasTexto(etiquetas: List<EtiquetaRadiactiva>): String =
        etiquetas.joinToString(", ") { etiqueta ->
            when (etiqueta) {
                EtiquetaRadiactiva.CATEGORIA_I_7A -> "7A (I-BLANCA)"
                EtiquetaRadiactiva.CATEGORIA_II_7B -> "7B (II-AMARILLA)"
                EtiquetaRadiactiva.CATEGORIA_III_7C -> "7C (III-AMARILLA)"
                EtiquetaRadiactiva.FISIONABLE_7E -> "7E (FISIONABLE)"
                EtiquetaRadiactiva.PLACA_7D -> "Placa 7D"
                EtiquetaRadiactiva.CLASE_6_1 -> "6.1"
                EtiquetaRadiactiva.CLASE_8 -> "8"
                EtiquetaRadiactiva.MARCA_RADIOACTIVE -> "Marca RADIOACTIVE"
            }
        }.ifBlank { "ninguna" }

    fun textoLsaSco(tipo: TipoLsaSco): String = when (tipo) {
        TipoLsaSco.LSA_I -> "LSA-I (BAE-I)"
        TipoLsaSco.LSA_II -> "LSA-II (BAE-II)"
        TipoLsaSco.LSA_III -> "LSA-III (BAE-III)"
        TipoLsaSco.SCO_I -> "SCO-I (OCS-I)"
        TipoLsaSco.SCO_II -> "SCO-II (OCS-II)"
        TipoLsaSco.SCO_III -> "SCO-III (OCS-III)"
    }

    fun textoEstadoFisico(estado: EstadoFisicoRadiactivo): String = when (estado) {
        EstadoFisicoRadiactivo.SOLIDO -> "sólido"
        EstadoFisicoRadiactivo.LIQUIDO -> "líquido"
        EstadoFisicoRadiactivo.GAS -> "gas"
    }
}
