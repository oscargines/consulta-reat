package com.oscar.consultareat

import com.oscar.consultareat.data.radiactivos.CategoriaRadiactiva
import com.oscar.consultareat.data.radiactivos.DatosBultoRadiactivo
import com.oscar.consultareat.data.radiactivos.EstadoFisicoRadiactivo
import com.oscar.consultareat.data.radiactivos.EstadoTransporteRadiactivo
import com.oscar.consultareat.data.radiactivos.EtiquetaRadiactiva
import com.oscar.consultareat.data.radiactivos.FormaRadiactiva
import com.oscar.consultareat.data.radiactivos.RadiactivosCalculator
import com.oscar.consultareat.data.radiactivos.Radionucleido
import com.oscar.consultareat.data.radiactivos.ResultadoBultoRadiactivo
import com.oscar.consultareat.data.radiactivos.TipoBultoRadiactivo
import com.oscar.consultareat.data.radiactivos.TipoLsaSco
import com.oscar.consultareat.data.radiactivos.VeredictoTransporte
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class RadiactivosCalculatorTest {

    private fun radionucleido(
        codigo: String,
        a1: Double = 1.0,
        a2: Double = 1.0,
        masico: Double = 1.0,
        envio: Double = 1e6,
        a1Ilimitado: Boolean = false,
        a2Ilimitado: Boolean = false
    ) = Radionucleido(
        id = 1,
        numeroAtomico = 27,
        elemento = "Elemento",
        codigo = codigo,
        variante = "",
        nombreMostrado = codigo,
        notas = emptySet(),
        a1Tbq = a1,
        a2Tbq = a2,
        a1Ilimitado = a1Ilimitado,
        a2Ilimitado = a2Ilimitado,
        limiteMasicoBqG = masico,
        limiteEnvioBq = envio
    )

    @Test
    fun `ejemplo P-32 se clasifica como exceptuado UN 2910`() {
        val p32 = radionucleido("P-32", a1 = 0.5, a2 = 0.5, masico = 1000.0, envio = 1e5)
        val resultado = RadiactivosCalculator.calcular(
            DatosBultoRadiactivo(
                codigoOnu = "2910",
                radionucleido = p32,
                actividadBq = 18.5e6,
                estadoFisico = EstadoFisicoRadiactivo.LIQUIDO,
                forma = FormaRadiactiva.NO_ESPECIAL,
                dosisSuperficieMicroSvH = 4.0
            )
        )

        assertEquals(EstadoTransporteRadiactivo.EXCEPTUADO, resultado.estado)
        assertEquals(VeredictoTransporte.SI, resultado.veredicto)
        assertTrue(resultado.etiquetasBulto.contains(EtiquetaRadiactiva.MARCA_RADIOACTIVE))
        assertFalse(resultado.etiquetasBulto.any {
            it == EtiquetaRadiactiva.CATEGORIA_I_7A ||
                it == EtiquetaRadiactiva.CATEGORIA_II_7B ||
                it == EtiquetaRadiactiva.CATEGORIA_III_7C
        })
    }

    @Test
    fun `ejemplo SCO-II se clasifica como industrial IP-2 y etiqueta 7C`() {
        val co60 = radionucleido("Co-60", a1 = 0.4, a2 = 0.4, masico = 10.0, envio = 1e5)
        val resultado = RadiactivosCalculator.calcular(
            DatosBultoRadiactivo(
                codigoOnu = "2913",
                radionucleido = co60,
                actividadBq = 73e6,
                estadoFisico = EstadoFisicoRadiactivo.SOLIDO,
                forma = FormaRadiactiva.NO_ESPECIAL,
                dosisSuperficieMicroSvH = 500.0,
                dosis1mMicroSvH = 30.0,
                tipoLsaSco = TipoLsaSco.SCO_II,
                contaminacionTransitoriaAccesible = 20.0,
                contaminacionNoTransitoriaAccesible = 1e3,
                contaminacionInaccesible = 1e3
            )
        )

        assertEquals(EstadoTransporteRadiactivo.REGULADO, resultado.estado)
        assertEquals(VeredictoTransporte.SI, resultado.veredicto)
        assertEquals(CategoriaRadiactiva.III_AMARILLA, resultado.categoria)
        assertEquals(TipoBultoRadiactivo.IP2, resultado.tipoBulto)
        assertEquals(3.0, resultado.ti!!, 0.0001)
        assertTrue(resultado.etiquetasBulto.contains(EtiquetaRadiactiva.CATEGORIA_III_7C))

        val remesa = RadiactivosCalculator.calcularRemesa(listOf(resultado))
        assertTrue(remesa.placas7D)
        assertTrue(remesa.panelesNaranja)
        assertFalse(remesa.panelesLaterales)
        assertEquals(3.0, remesa.sumaTi, 0.0001)
        assertTrue(remesa.etiquetasVehiculo.contains(EtiquetaRadiactiva.PLACA_7D))
    }

    @Test
    fun `ejemplo Mo-99 liquido se clasifica como Tipo A`() {
        val mo99 = radionucleido("Mo-99", a1 = 1.0, a2 = 0.6, masico = 100.0, envio = 1e6)
        val resultado = RadiactivosCalculator.calcular(
            DatosBultoRadiactivo(
                codigoOnu = "2915",
                radionucleido = mo99,
                actividadBq = 90e9,
                estadoFisico = EstadoFisicoRadiactivo.LIQUIDO,
                forma = FormaRadiactiva.NO_ESPECIAL,
                dosisSuperficieMicroSvH = 1000.0
            )
        )

        assertEquals(EstadoTransporteRadiactivo.REGULADO, resultado.estado)
        assertEquals(TipoBultoRadiactivo.TIPO_A, resultado.tipoBulto)
        assertEquals(CategoriaRadiactiva.III_AMARILLA, resultado.categoria)
        assertTrue(resultado.etiquetasBulto.contains(EtiquetaRadiactiva.CATEGORIA_III_7C))
        assertEquals(VeredictoTransporte.CON_CONDICIONES, resultado.veredicto)
    }

    @Test
    fun `ejemplo Co-60 en forma especial se clasifica como Tipo B(U)`() {
        val co60 = radionucleido("Co-60", a1 = 0.4, a2 = 0.4, masico = 10.0, envio = 1e5)
        val resultado = RadiactivosCalculator.calcular(
            DatosBultoRadiactivo(
                codigoOnu = "2916",
                radionucleido = co60,
                actividadBq = 7.4e12,
                estadoFisico = EstadoFisicoRadiactivo.SOLIDO,
                forma = FormaRadiactiva.ESPECIAL,
                dosisSuperficieMicroSvH = 150.0,
                dosis1mMicroSvH = 12.0,
                certificadoAprobacion = true
            )
        )

        assertEquals(EstadoTransporteRadiactivo.REGULADO, resultado.estado)
        assertEquals(TipoBultoRadiactivo.TIPO_B_U, resultado.tipoBulto)
        assertEquals(CategoriaRadiactiva.III_AMARILLA, resultado.categoria)
        assertEquals(VeredictoTransporte.SI, resultado.veredicto)
        assertEquals(1.2, resultado.ti!!, 0.0001)
    }

    @Test
    fun `actividad por debajo de los limites de exencion no esta sujeta al ADR`() {
        val p32 = radionucleido("P-32", a1 = 0.5, a2 = 0.5, masico = 1000.0, envio = 1e5)
        val resultado = RadiactivosCalculator.calcular(
            DatosBultoRadiactivo(
                codigoOnu = "2915",
                radionucleido = p32,
                actividadBq = 1e4,
                masaKg = 100.0,
                estadoFisico = EstadoFisicoRadiactivo.LIQUIDO,
                forma = FormaRadiactiva.NO_ESPECIAL,
                dosisSuperficieMicroSvH = 1.0
            )
        )

        assertEquals(EstadoTransporteRadiactivo.EXENTO, resultado.estado)
        assertEquals(VeredictoTransporte.SI, resultado.veredicto)
        assertTrue(resultado.etiquetasBulto.isEmpty())
        assertNull(resultado.categoria)
    }

    @Test
    fun `calculo de TI y categorias en los limites`() {
        assertEquals(0.0, RadiactivosCalculator.calcularTi(0.5)!!, 0.0001)
        assertEquals(0.1, RadiactivosCalculator.calcularTi(0.6)!!, 0.0001)
        assertEquals(1.2, RadiactivosCalculator.calcularTi(12.0)!!, 0.0001)
        assertEquals(1.3, RadiactivosCalculator.calcularTi(12.3)!!, 0.0001)

        assertEquals(
            CategoriaRadiactiva.I_BLANCA,
            RadiactivosCalculator.calcularCategoria(0.05, 5.0)
        )
        assertEquals(
            CategoriaRadiactiva.II_AMARILLA,
            RadiactivosCalculator.calcularCategoria(0.06, 5.0)
        )
        assertEquals(
            CategoriaRadiactiva.II_AMARILLA,
            RadiactivosCalculator.calcularCategoria(1.0, 500.0)
        )
        assertEquals(
            CategoriaRadiactiva.III_AMARILLA,
            RadiactivosCalculator.calcularCategoria(1.1, 500.0)
        )
        assertEquals(
            CategoriaRadiactiva.III_AMARILLA,
            RadiactivosCalculator.calcularCategoria(null, 500.1)
        )
    }

    @Test
    fun `bulto exceptuado con dosis superior a 5 microSv por hora no es valido`() {
        val p32 = radionucleido("P-32", a1 = 0.5, a2 = 0.5, masico = 1000.0, envio = 1e5)
        val resultado = RadiactivosCalculator.calcular(
            DatosBultoRadiactivo(
                codigoOnu = "2910",
                radionucleido = p32,
                actividadBq = 1e6,
                estadoFisico = EstadoFisicoRadiactivo.LIQUIDO,
                forma = FormaRadiactiva.NO_ESPECIAL,
                dosisSuperficieMicroSvH = 6.0
            )
        )

        assertEquals(VeredictoTransporte.NO, resultado.veredicto)
    }

    @Test
    fun `bulto exceptuado que supera actividad sugiere Tipo A`() {
        val p32 = radionucleido("P-32", a1 = 0.5, a2 = 0.5, masico = 1000.0, envio = 1e5)
        val resultado = RadiactivosCalculator.calcular(
            DatosBultoRadiactivo(
                codigoOnu = "2910",
                radionucleido = p32,
                actividadBq = 1e8,
                estadoFisico = EstadoFisicoRadiactivo.LIQUIDO,
                forma = FormaRadiactiva.NO_ESPECIAL,
                dosisSuperficieMicroSvH = 4.0
            )
        )

        assertEquals(VeredictoTransporte.NO, resultado.veredicto)
        assertEquals("2915", resultado.onuSugerido)
    }

    @Test
    fun `tabla de bultos industriales elige IP-2 o IP-3`() {
        val co60 = radionucleido("Co-60", a1 = 0.4, a2 = 0.4, masico = 10.0, envio = 1e5)
        val lsaI = RadiactivosCalculator.calcular(
            DatosBultoRadiactivo(
                codigoOnu = "2912",
                radionucleido = co60,
                actividadBq = 1e8,
                estadoFisico = EstadoFisicoRadiactivo.LIQUIDO,
                dosisSuperficieMicroSvH = 10.0,
                tipoLsaSco = TipoLsaSco.LSA_I
            )
        )
        assertEquals(TipoBultoRadiactivo.IP2, lsaI.tipoBulto)

        val lsaII = RadiactivosCalculator.calcular(
            DatosBultoRadiactivo(
                codigoOnu = "3321",
                radionucleido = co60,
                actividadBq = 1e8,
                estadoFisico = EstadoFisicoRadiactivo.LIQUIDO,
                dosisSuperficieMicroSvH = 10.0,
                tipoLsaSco = TipoLsaSco.LSA_II
            )
        )
        assertEquals(TipoBultoRadiactivo.IP3, lsaII.tipoBulto)
    }

    @Test
    fun `bulto exceptuado de instrumentos o articulos UN 2911`() {
        val c14 = radionucleido("C-14", a1 = 40.0, a2 = 3.0, masico = 1e4, envio = 1e5)
        val resultado = RadiactivosCalculator.calcular(
            DatosBultoRadiactivo(
                codigoOnu = "2911",
                radionucleido = c14,
                actividadBq = 1e6,
                estadoFisico = EstadoFisicoRadiactivo.SOLIDO,
                forma = FormaRadiactiva.NO_ESPECIAL,
                dosisSuperficieMicroSvH = 4.0
            )
        )

        assertEquals(EstadoTransporteRadiactivo.EXCEPTUADO, resultado.estado)
        assertEquals(VeredictoTransporte.SI, resultado.veredicto)
        assertTrue(resultado.etiquetasBulto.contains(EtiquetaRadiactiva.MARCA_RADIOACTIVE))
    }

    @Test
    fun `UF6 por debajo de 0,1 kg se clasifica como UN 3507 exceptuado`() {
        val u = radionucleido("U-235", a1Ilimitado = true, a2Ilimitado = true)
        val resultado = RadiactivosCalculator.calcular(
            DatosBultoRadiactivo(
                codigoOnu = "3507",
                radionucleido = u,
                actividadBq = null,
                masaUf6Kg = 0.05,
                dosisSuperficieMicroSvH = 4.0
            )
        )

        assertEquals(EstadoTransporteRadiactivo.EXCEPTUADO, resultado.estado)
        assertEquals(VeredictoTransporte.SI, resultado.veredicto)
    }

    @Test
    fun `bulto fisionable lleva etiqueta 7E`() {
        val co60 = radionucleido("Co-60", a1 = 0.4, a2 = 0.4, masico = 10.0, envio = 1e5)
        val resultado = RadiactivosCalculator.calcular(
            DatosBultoRadiactivo(
                codigoOnu = "3328",
                radionucleido = co60,
                actividadBq = 1e12,
                estadoFisico = EstadoFisicoRadiactivo.SOLIDO,
                forma = FormaRadiactiva.ESPECIAL,
                dosisSuperficieMicroSvH = 10.0,
                dosis1mMicroSvH = 12.0,
                esFisionable = true,
                csi = 10.0,
                certificadoAprobacion = true
            )
        )

        assertEquals(EstadoTransporteRadiactivo.REGULADO, resultado.estado)
        assertTrue(resultado.etiquetasBulto.contains(EtiquetaRadiactiva.FISIONABLE_7E))
        assertTrue(resultado.etiquetasBulto.contains(EtiquetaRadiactiva.CATEGORIA_III_7C))
    }

    @Test
    fun `Tipo A que supera A2 sugiere Tipo B`() {
        val co60 = radionucleido("Co-60", a1 = 0.4, a2 = 0.4, masico = 10.0, envio = 1e5)
        val resultado = RadiactivosCalculator.calcular(
            DatosBultoRadiactivo(
                codigoOnu = "2915",
                radionucleido = co60,
                actividadBq = 1e12,
                estadoFisico = EstadoFisicoRadiactivo.SOLIDO,
                forma = FormaRadiactiva.NO_ESPECIAL,
                dosisSuperficieMicroSvH = 100.0
            )
        )

        assertEquals(VeredictoTransporte.NO, resultado.veredicto)
        assertEquals("2916", resultado.onuSugerido)
    }

    @Test
    fun `remesa con CSI mayor de 100 no es transportable`() {
        val bulto = resultadoBase(ti = 1.0, csi = 120.0, fisionable = true)
        val remesa = RadiactivosCalculator.calcularRemesa(listOf(bulto))

        assertEquals(VeredictoTransporte.NO, remesa.veredicto)
    }

    @Test
    fun `contenedor pequeno no exige placa 7D pero si panel naranja`() {
        val bulto = resultadoBase(ti = 1.0, csi = null)
        val remesa = RadiactivosCalculator.calcularRemesa(
            listOf(bulto),
            contenedorPequeno = true
        )

        assertFalse(remesa.placas7D)
        assertTrue(remesa.panelesNaranja)
    }

    @Test
    fun `remesa con suma de TI mayor de 50 exige uso exclusivo`() {
        val bulto = resultadoBase(ti = 30.0, csi = null)
        val remesa = RadiactivosCalculator.calcularRemesa(listOf(bulto, bulto))

        assertTrue(remesa.requiereUsoExclusivo)
        assertEquals(VeredictoTransporte.CON_CONDICIONES, remesa.veredicto)
        assertEquals(60.0, remesa.sumaTi, 0.0001)
    }

    @Test
    fun `remesa de bultos exceptuados no lleva placas ni paneles`() {
        val exceptuado = resultadoBase(
            estado = EstadoTransporteRadiactivo.EXCEPTUADO,
            ti = null,
            csi = null
        )
        val remesa = RadiactivosCalculator.calcularRemesa(listOf(exceptuado))

        assertFalse(remesa.placas7D)
        assertFalse(remesa.panelesNaranja)
        assertTrue(remesa.etiquetasVehiculo.isEmpty())
    }

    private fun resultadoBase(
        estado: EstadoTransporteRadiactivo = EstadoTransporteRadiactivo.REGULADO,
        ti: Double?,
        csi: Double?,
        fisionable: Boolean = false
    ) = ResultadoBultoRadiactivo(
        datos = DatosBultoRadiactivo(
            codigoOnu = "2915",
            radionucleido = radionucleido("Co-60"),
            actividadBq = 1e6,
            dosisSuperficieMicroSvH = 10.0
        ),
        onu = null,
        estado = estado,
        veredicto = VeredictoTransporte.SI,
        onuSugerido = null,
        designacionSugerida = null,
        tipoBulto = null,
        categoria = CategoriaRadiactiva.II_AMARILLA,
        ti = ti,
        csi = csi,
        etiquetasBulto = emptyList(),
        mensajes = emptyList(),
        requiereUsoExclusivo = false,
        esFisionable = fisionable,
        resumen = "Prueba"
    )
}
