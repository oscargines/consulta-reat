package com.oscar.consultareat.data.restricciones.datex

import com.oscar.consultareat.data.restricciones.OrigenRestriccion
import com.oscar.consultareat.data.restricciones.TipoRestriccion
import com.oscar.consultareat.data.restricciones.TipoVehiculo
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayInputStream

class DatexParsersTest {

    @Test
    fun `dgt v3 mapea corte geometria y provincia`() {
        val resultado = DatexV3Parser().parsear(xml(DGT_V3))

        assertEquals(1, resultado.restricciones.size)
        assertNotNull(resultado.publicationTime)
        val restriccion = resultado.restricciones.single()
        assertEquals(OrigenRestriccion.DGT, restriccion.origen)
        assertEquals(TipoRestriccion.CORTE, restriccion.tipo)
        assertEquals("Madrid", restriccion.provincia)
        assertEquals("Madrid", restriccion.municipio)
        assertEquals("M-30", restriccion.carretera)
        assertEquals("Ambos", restriccion.sentido)
        assertEquals(9.8, restriccion.kmInicio!!, 0.001)
        assertEquals(10.2, restriccion.kmFin!!, 0.001)
        assertEquals(40.0, restriccion.latInicio!!, 0.0001)
        assertEquals(-3.2, restriccion.lonInicio!!, 0.0001)
        assertEquals(40.1, restriccion.latFin!!, 0.0001)
        assertEquals(-3.1, restriccion.lonFin!!, 0.0001)
        assertEquals("Corte total", restriccion.descripcion)
        assertEquals(TipoVehiculo.TODOS, restriccion.vehiculos.single().tipoVehiculo)
    }

    @Test
    fun `sct v1 mapea efecto y coordenadas`() {
        val resultado = DatexV1Parser(FuenteDatex.SCT).parsear(xml(SCT_V1))

        assertEquals(1, resultado.restricciones.size)
        val restriccion = resultado.restricciones.single()
        assertEquals(OrigenRestriccion.SCT, restriccion.origen)
        assertEquals(TipoRestriccion.CORTE, restriccion.tipo)
        assertEquals("Barcelona", restriccion.provincia)
        assertEquals("AP-7", restriccion.carretera)
        assertEquals("Creciente", restriccion.sentido)
        assertEquals(5.0, restriccion.kmInicio!!, 0.001)
        assertEquals(7.0, restriccion.kmFin!!, 0.001)
        assertEquals(41.1, restriccion.latInicio!!, 0.0001)
        assertEquals(1.1, restriccion.lonInicio!!, 0.0001)
        assertEquals(41.2, restriccion.latFin!!, 0.0001)
        assertEquals(1.2, restriccion.lonFin!!, 0.0001)
    }

    @Test
    fun `dt-gv v1 usa punto de referencia cuando no hay coordenadas lineales`() {
        val resultado = DatexV1Parser(FuenteDatex.DT_GV).parsear(xml(DT_GV_V1))

        val restriccion = resultado.restricciones.single()
        assertEquals(OrigenRestriccion.DT_GV, restriccion.origen)
        assertEquals(TipoRestriccion.CORTE, restriccion.tipo)
        assertEquals("Vizcaya", restriccion.provincia)
        assertEquals(23.0, restriccion.kmInicio!!, 0.001)
        assertNotNull(restriccion.latInicio)
        assertNotNull(restriccion.lonInicio)
    }

    @Test
    fun `dt-gv v1 sin geometria se conserva para mostrar aviso`() {
        val resultado = DatexV1Parser(FuenteDatex.DT_GV).parsear(xml(DT_GV_SIN_GEOMETRIA))

        assertEquals(1, resultado.restricciones.size)
        val restriccion = resultado.restricciones.single()
        assertEquals(TipoRestriccion.CORTE, restriccion.tipo)
        assertNull(restriccion.latInicio)
        assertNull(restriccion.lonInicio)
        assertTrue(restriccion.coordenadas().isEmpty())
    }

    @Test
    fun `tipoV3 distingue accidente y averia`() {
        assertEquals(TipoRestriccion.ACCIDENTE, DatexMapper.tipoV3("", "", "accident"))
        assertEquals(TipoRestriccion.AVERIA, DatexMapper.tipoV3("", "", "vehicleBreakdown"))
        assertEquals(TipoRestriccion.OTRO, DatexMapper.tipoV3("", "", "trafficCongestion"))
    }

    @Test
    fun `sentido usa creciente y decreciente`() {
        assertEquals("Creciente", DatexMapper.sentido("positive"))
        assertEquals("Decreciente", DatexMapper.sentido("negative"))
    }

    private fun xml(contenido: String) = ByteArrayInputStream(contenido.toByteArray(Charsets.UTF_8))

    private companion object {
        val DGT_V3 = """
            <?xml version="1.0" encoding="UTF-8"?>
            <d2LogicalModel xmlns="http://datex2.eu/schema/3/d2Payload"
                xmlns:sit="http://datex2.eu/schema/3/situation"
                xmlns:loc="http://datex2.eu/schema/3/locationReferencing"
                xmlns:com="http://datex2.eu/schema/3/common"
                xmlns:lse="http://datex2.eu/schema/3/locationReferencing"
                xmlns:xsi="http://www.w3.org/2001/XMLSchema-instance">
              <payloadPublication>
                <publicationTime>2026-11-15T10:00:00Z</publicationTime>
                <situation id="S1">
                  <situationRecord id="R1" xsi:type="sit:RoadOrCarriagewayOrLaneManagement">
                    <validity>
                      <validityTimeSpecification>
                        <overallStartTime>2026-11-15T09:00:00Z</overallStartTime>
                      </validityTimeSpecification>
                    </validity>
                    <cause>
                      <causeType>roadMaintenance</causeType>
                      <detailedCauseType>
                        <roadMaintenanceType>roadworks</roadMaintenanceType>
                      </detailedCauseType>
                    </cause>
                    <locationReference xsi:type="loc:SingleRoadLinearLocation">
                      <tpegLinearLocation>
                        <tpegDirection>both</tpegDirection>
                        <from>
                          <pointCoordinates>
                            <latitude>40.0</latitude>
                            <longitude>-3.2</longitude>
                          </pointCoordinates>
                          <kilometerPoint>9.8</kilometerPoint>
                          <municipality>Madrid</municipality>
                          <province>Madrid</province>
                        </from>
                        <to>
                          <pointCoordinates>
                            <latitude>40.1</latitude>
                            <longitude>-3.1</longitude>
                          </pointCoordinates>
                          <kilometerPoint>10.2</kilometerPoint>
                        </to>
                        <roadName>M-30</roadName>
                      </tpegLinearLocation>
                    </locationReference>
                    <forVehiclesWithCharacteristicsOf>
                      <vehicleType>anyVehicle</vehicleType>
                    </forVehiclesWithCharacteristicsOf>
                    <roadOrCarriagewayOrLaneManagementType>roadClosed</roadOrCarriagewayOrLaneManagementType>
                  </situationRecord>
                </situation>
              </payloadPublication>
            </d2LogicalModel>
        """.trimIndent()

        val SCT_V1 = """
            <?xml version="1.0" encoding="UTF-8"?>
            <d2LogicalModel xmlns="http://datex2.eu/schema/1_0/1_0"
                xmlns:xsi="http://www.w3.org/2001/XMLSchema-instance">
              <payloadPublication>
                <publicationTime>2026-11-15T10:00:00Z</publicationTime>
                <situation id="S2">
                  <situationRecord id="R2" xsi:type="_0:MaintenanceWorks">
                    <validity>
                      <validityTimeSpecification>
                        <overallStartTime>2026-11-15T09:00:00Z</overallStartTime>
                      </validityTimeSpecification>
                    </validity>
                    <groupOfLocations>
                      <tpeglinearLocation>
                        <tpegDirection>positive</tpegDirection>
                        <from>
                          <pointCoordinates>
                            <latitude>41.1</latitude>
                            <longitude>1.1</longitude>
                          </pointCoordinates>
                          <kilometerPoint>5.0</kilometerPoint>
                        </from>
                        <to>
                          <pointCoordinates>
                            <latitude>41.2</latitude>
                            <longitude>1.2</longitude>
                          </pointCoordinates>
                          <kilometerPoint>7.0</kilometerPoint>
                        </to>
                        <roadName>AP-7</roadName>
                      </tpeglinearLocation>
                    </groupOfLocations>
                    <effectOnRoadLayout>laneClosures</effectOnRoadLayout>
                    <roadMaintenanceType>roadworks</roadMaintenanceType>
                    <administrativeArea>Barcelona</administrativeArea>
                  </situationRecord>
                </situation>
              </payloadPublication>
            </d2LogicalModel>
        """.trimIndent()

        val DT_GV_V1 = """
            <?xml version="1.0" encoding="UTF-8"?>
            <d2LogicalModel xmlns="http://datex2.eu/schema/1_0/1_0"
                xmlns:xsi="http://www.w3.org/2001/XMLSchema-instance">
              <payloadPublication>
                <publicationTime>2026-11-15T10:00:00Z</publicationTime>
                <situation id="S3">
                  <situationRecord id="R3" xsi:type="_0:RoadOrCarriagewayOrLaneManagement">
                    <validity>
                      <validityTimeSpecification>
                        <overallStartTime>2026-11-15T09:00:00Z</overallStartTime>
                      </validityTimeSpecification>
                    </validity>
                    <groupOfLocations>
                      <referencePointLinear>
                        <referencePointPrimaryLocation>
                          <referencePoint>
                            <pointCoordinates>
                              <latitude>43.2</latitude>
                              <longitude>-2.9</longitude>
                            </pointCoordinates>
                          </referencePoint>
                        </referencePointPrimaryLocation>
                        <referencePointDistance>23000</referencePointDistance>
                      </referencePointLinear>
                    </groupOfLocations>
                    <roadOrCarriagewayOrLaneManagementType>roadClosed</roadOrCarriagewayOrLaneManagementType>
                    <administrativeArea>Bizkaia</administrativeArea>
                  </situationRecord>
                </situation>
              </payloadPublication>
            </d2LogicalModel>
        """.trimIndent()

        val DT_GV_SIN_GEOMETRIA = """
            <?xml version="1.0" encoding="UTF-8"?>
            <d2LogicalModel xmlns="http://datex2.eu/schema/1_0/1_0"
                xmlns:xsi="http://www.w3.org/2001/XMLSchema-instance">
              <payloadPublication>
                <publicationTime>2026-11-15T10:00:00Z</publicationTime>
                <situation id="S4">
                  <situationRecord id="R4" xsi:type="_0:RoadOrCarriagewayOrLaneManagement">
                    <groupOfLocations>
                      <alertCLinear xsi:type="_0:AlertCLinearByCode">
                        <alertCLocationCountryCode>E</alertCLocationCountryCode>
                        <alertCLocationTableNumber>17</alertCLocationTableNumber>
                        <alertCLocationTableVersion>1</alertCLocationTableVersion>
                        <alertCLocation>
                          <specificLocation>12345</specificLocation>
                        </alertCLocation>
                      </alertCLinear>
                    </groupOfLocations>
                    <roadOrCarriagewayOrLaneManagementType>roadClosed</roadOrCarriagewayOrLaneManagementType>
                  </situationRecord>
                </situation>
              </payloadPublication>
            </d2LogicalModel>
        """.trimIndent()
    }
}
