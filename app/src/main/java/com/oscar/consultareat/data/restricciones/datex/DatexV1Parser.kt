package com.oscar.consultareat.data.restricciones.datex

import com.oscar.consultareat.data.restricciones.CondicionVehiculo
import com.oscar.consultareat.data.restricciones.RestriccionCirculacion
import com.oscar.consultareat.data.restricciones.parseInstantSeguro
import java.io.InputStream

class DatexV1Parser(private val fuente: FuenteDatex) {

    fun parsear(input: InputStream): DatexParseResult {
        val documento = DatexXml.parsear(input)
        val publicationTime = parseInstantSeguro(documento.publicationTime)
        val restricciones = documento.records.mapIndexedNotNull { index, record ->
            parsearRegistro(record, index)
        }
        return DatexParseResult(restricciones, publicationTime)
    }

    private fun parsearRegistro(record: XmlNode, index: Int): RestriccionCirculacion? {
        val id = record.atributo("id")?.takeIf { it.isNotBlank() }
            ?: "v1-${fuente.name.lowercase()}-$index"
        val tipoRegistro = record.tipo().orEmpty()
        val efecto = record.textoHijo("effectOnRoadLayout")
            ?: record.textoHijo("roadOrCarriagewayOrLaneManagementType")
        val mantenimiento = record.textoHijo("roadMaintenanceType")
        val construccion = record.textoHijo("constructionWorkType")
        val tipo = DatexMapper.tipoV1(efecto, mantenimiento, construccion)

        val localizacion = record.primerDescendiente("tpeglinearLocation")
            ?: record.primerDescendiente("referencePointLinear")
            ?: record.primerDescendiente("alertCLinear")

        val desde = localizacion?.primerHijo("from")
        val hasta = localizacion?.primerHijo("to")
        val coordenadas = listOfNotNull(desde, hasta)
            .mapNotNull { it.coordenada() }
            .ifEmpty {
                localizacion?.descendientes("pointCoordinates").orEmpty().mapNotNull { it.coordenada() }
            }
            .ifEmpty { record.descendientes("pointCoordinates").mapNotNull { it.coordenada() } }

        val inicio = coordenadas.firstOrNull()
        val fin = coordenadas.lastOrNull()?.takeIf { coordenadas.size > 1 }

        val kmDesde = desde?.primerDescendiente("kilometerPoint")?.valorSimple()?.toDoubleOrNull()
        val kmHasta = hasta?.primerDescendiente("kilometerPoint")?.valorSimple()?.toDoubleOrNull()
        val referenciaMetros = localizacion?.primerDescendiente("referencePointDistance")
            ?.valorSimple()?.toDoubleOrNull()
        val kmReferencia = referenciaMetros?.div(1000.0)
        val kmTodos = record.descendientes("kilometerPoint").mapNotNull {
            it.valorSimple()?.toDoubleOrNull()
        }

        val provincia = DatexMapper.provincia(
            record.primerDescendiente("administrativeArea")?.valorSimple()
                ?: record.primerDescendiente("province")?.valorSimple()
        )
        val municipio = record.primerDescendiente("municipality")?.valorSimple()
        val carretera = record.primerDescendiente("roadName")?.valorSimple()
            ?: localizacion?.primerDescendiente("roadNumber")?.valorSimple()
            ?: record.primerDescendiente("roadNumber")?.valorSimple()
        val direccion = localizacion?.primerDescendiente("tpegDirection")?.valorSimple()
            ?: localizacion?.primerDescendiente("directionRelative")?.valorSimple()
            ?: record.primerDescendiente("tpegDirection")?.valorSimple()
            ?: record.primerDescendiente("directionRelative")?.valorSimple()

        val descripcion = DatexMapper.descripcionCausa(efecto)
            ?: DatexMapper.descripcionCausa(mantenimiento)
            ?: DatexMapper.descripcionCausa(construccion)

        return RestriccionCirculacion(
            id = "${fuente.name.lowercase()}:$id",
            origenId = id,
            origen = fuente.origen,
            tipo = tipo,
            subtipo = efecto ?: mantenimiento ?: construccion ?: tipoRegistro.ifBlank { null },
            descripcion = descripcion,
            provincia = provincia,
            municipio = municipio,
            carretera = carretera,
            sentido = DatexMapper.sentido(direccion),
            kmInicio = kmDesde ?: kmReferencia ?: kmTodos.firstOrNull(),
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
            urlFuente = fuente.url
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
