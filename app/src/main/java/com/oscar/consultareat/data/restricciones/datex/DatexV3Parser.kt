package com.oscar.consultareat.data.restricciones.datex

import com.oscar.consultareat.data.restricciones.CondicionVehiculo
import com.oscar.consultareat.data.restricciones.OrigenRestriccion
import com.oscar.consultareat.data.restricciones.RestriccionCirculacion
import com.oscar.consultareat.data.restricciones.parseInstantSeguro
import java.io.InputStream

class DatexV3Parser {

    fun parsear(input: InputStream): DatexParseResult {
        val documento = DatexXml.parsear(input)
        val publicationTime = parseInstantSeguro(documento.publicationTime)
        val restricciones = documento.records.mapIndexedNotNull { index, record ->
            parsearRegistro(record, index)
        }
        return DatexParseResult(restricciones, publicationTime)
    }

    private fun parsearRegistro(record: XmlNode, index: Int): RestriccionCirculacion? {
        val id = record.atributo("id")?.takeIf { it.isNotBlank() } ?: "v3-$index"
        val tipoRegistro = record.tipo().orEmpty()
        val gestion = record.textoHijo("roadOrCarriagewayOrLaneManagementType")
        val causa = record.textoHijo("causeType")
        val mantenimiento = record.textoHijo("roadMaintenanceType")
        val velocidad = record.textoHijo("speedManagementType")
        val detalleAveria = record.descendientes("vehicleBreakdown").isNotEmpty()
        val causaCompleta = listOfNotNull(causa, mantenimiento, "vehicleBreakdown".takeIf { detalleAveria })
            .joinToString(" ")
            .takeIf { it.isNotBlank() }
        val tipo = DatexMapper.tipoV3(tipoRegistro, gestion, causaCompleta)

        val tpeg = record.primerDescendiente("tpegLinearLocation")
        val desde = tpeg?.primerHijo("from")
        val hasta = tpeg?.primerHijo("to")
        val coordenadas = listOfNotNull(desde, hasta)
            .mapNotNull { it.coordenada() }
            .ifEmpty { record.descendientes("pointCoordinates").mapNotNull { it.coordenada() } }

        val inicio = coordenadas.firstOrNull()
        val fin = coordenadas.lastOrNull()?.takeIf { coordenadas.size > 1 }

        val kmDesde = desde?.primerDescendiente("kilometerPoint")?.valorSimple()?.toDoubleOrNull()
        val kmHasta = hasta?.primerDescendiente("kilometerPoint")?.valorSimple()?.toDoubleOrNull()
        val kmTodos = record.descendientes("kilometerPoint").mapNotNull {
            it.valorSimple()?.toDoubleOrNull()
        }

        val provincia = DatexMapper.provincia(
            record.primerDescendiente("province")?.valorSimple()
                ?: record.primerDescendiente("administrativeArea")?.valorSimple()
        )
        val municipio = record.primerDescendiente("municipality")?.valorSimple()
        val carretera = record.primerDescendiente("roadName")?.valorSimple()
            ?: record.primerDescendiente("roadNumber")?.valorSimple()
        val direccion = record.primerDescendiente("tpegDirectionRoad")?.valorSimple()
            ?: record.primerDescendiente("tpegDirection")?.valorSimple()

        val descripcion = DatexMapper.descripcionCausa(gestion)
            ?: DatexMapper.descripcionCausa(causa)
            ?: DatexMapper.descripcionCausa(mantenimiento)
            ?: DatexMapper.descripcionCausa(velocidad)

        return RestriccionCirculacion(
            id = "dgt:$id",
            origenId = id,
            origen = OrigenRestriccion.DGT,
            tipo = tipo,
            subtipo = gestion ?: causa ?: mantenimiento ?: tipoRegistro.ifBlank { null },
            descripcion = descripcion,
            provincia = provincia,
            municipio = municipio,
            carretera = carretera,
            sentido = DatexMapper.sentido(direccion),
            kmInicio = kmDesde ?: kmTodos.firstOrNull(),
            kmFin = kmHasta ?: kmTodos.lastOrNull()?.takeIf { kmTodos.size > 1 },
            latInicio = inicio?.textoHijo("latitude")?.toDoubleOrNull(),
            lonInicio = inicio?.textoHijo("longitude")?.toDoubleOrNull(),
            latFin = fin?.textoHijo("latitude")?.toDoubleOrNull(),
            lonFin = fin?.textoHijo("longitude")?.toDoubleOrNull(),
            fechaInicio = parseInstantSeguro(record.primerDescendiente("overallStartTime")?.valorSimple()),
            fechaFin = parseInstantSeguro(record.primerDescendiente("overallEndTime")?.valorSimple()),
            vehiculos = record.descendientes("forVehiclesWithCharacteristicsOf").mapNotNull {
                it.aCondicionVehiculo()
            },
            estado = record.textoHijo("validityStatus") ?: "Activa",
            urlFuente = FuenteDatex.DGT.url
        )
    }

    private fun XmlNode.coordenada(): XmlNode? {
        val latitud = textoHijo("latitude")?.toDoubleOrNull() ?: return null
        val longitud = textoHijo("longitude")?.toDoubleOrNull() ?: return null
        return if (latitud in -90.0..90.0 && longitud in -180.0..180.0) this else null
    }

    private fun XmlNode.aCondicionVehiculo(): CondicionVehiculo? {
        val tipo = DatexMapper.tipoVehiculo(textoHijo("vehicleType"))
        val peso = primerDescendiente("grossWeightCharacteristic")
            ?.textoHijo("grossVehicleWeight")?.toDoubleOrNull()
        val anchura = primerDescendiente("widthCharacteristic")
            ?.textoHijo("vehicleWidth")?.toDoubleOrNull()
        val longitud = primerDescendiente("lengthCharacteristic")
            ?.textoHijo("vehicleLength")?.toDoubleOrNull()
        val altura = primerDescendiente("heightCharacteristic")
            ?.textoHijo("vehicleHeight")?.toDoubleOrNull()
        val peligrosas = primerDescendiente("dangerousGoods") != null
        if (tipo == com.oscar.consultareat.data.restricciones.TipoVehiculo.TODOS &&
            peso == null && anchura == null && longitud == null && altura == null && !peligrosas
        ) {
            return CondicionVehiculo(tipoVehiculo = tipo)
        }
        return CondicionVehiculo(
            tipoVehiculo = tipo,
            pesoMaxKg = peso?.times(1000.0),
            longitudMaxM = longitud,
            anchuraMaxM = anchura,
            alturaMaxM = altura,
            mercanciasPeligrosas = if (peligrosas) true else null
        )
    }
}
