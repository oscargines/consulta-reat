package com.oscar.consultareat

import com.oscar.consultareat.data.radiactivos.CategoriaRadiactiva
import com.oscar.consultareat.data.radiactivos.DatosBultoRadiactivo
import com.oscar.consultareat.data.radiactivos.EstadoTransporteRadiactivo
import com.oscar.consultareat.data.radiactivos.EtiquetaRadiactiva
import com.oscar.consultareat.data.radiactivos.ResultadoBultoRadiactivo
import com.oscar.consultareat.data.radiactivos.VeredictoTransporte
import com.oscar.consultareat.ui.radiactivos.categoriaPendiente
import com.oscar.consultareat.ui.radiactivos.etiquetasBultoParaMostrar
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class RadiactivosEtiquetasTest {

    @Test
    fun `regulado sin categoria muestra etiquetas orientativas 7A 7B 7C`() {
        val resultado = resultado(
            estado = EstadoTransporteRadiactivo.REGULADO,
            categoria = null,
            veredicto = VeredictoTransporte.CON_CONDICIONES
        )

        assertTrue(categoriaPendiente(resultado))
        assertEquals(
            listOf(
                EtiquetaRadiactiva.CATEGORIA_I_7A,
                EtiquetaRadiactiva.CATEGORIA_II_7B,
                EtiquetaRadiactiva.CATEGORIA_III_7C
            ),
            etiquetasBultoParaMostrar(resultado)
        )
    }

    @Test
    fun `regulado fisionable sin categoria anade la etiqueta 7E`() {
        val resultado = resultado(
            estado = EstadoTransporteRadiactivo.REGULADO,
            categoria = null,
            veredicto = VeredictoTransporte.CON_CONDICIONES,
            esFisionable = true,
            etiquetasBulto = listOf(EtiquetaRadiactiva.FISIONABLE_7E)
        )

        assertTrue(categoriaPendiente(resultado))
        assertEquals(
            listOf(
                EtiquetaRadiactiva.CATEGORIA_I_7A,
                EtiquetaRadiactiva.CATEGORIA_II_7B,
                EtiquetaRadiactiva.CATEGORIA_III_7C,
                EtiquetaRadiactiva.FISIONABLE_7E
            ),
            etiquetasBultoParaMostrar(resultado)
        )
    }

    @Test
    fun `regulado con categoria usa las etiquetas calculadas`() {
        val etiquetas = listOf(EtiquetaRadiactiva.CATEGORIA_III_7C)
        val resultado = resultado(
            estado = EstadoTransporteRadiactivo.REGULADO,
            categoria = CategoriaRadiactiva.III_AMARILLA,
            veredicto = VeredictoTransporte.SI,
            etiquetasBulto = etiquetas
        )

        assertFalse(categoriaPendiente(resultado))
        assertEquals(etiquetas, etiquetasBultoParaMostrar(resultado))
    }

    @Test
    fun `exceptuado no muestra etiquetas orientativas`() {
        val resultado = resultado(
            estado = EstadoTransporteRadiactivo.EXCEPTUADO,
            categoria = null,
            veredicto = VeredictoTransporte.SI
        )

        assertFalse(categoriaPendiente(resultado))
        assertTrue(etiquetasBultoParaMostrar(resultado).isEmpty())
    }

    @Test
    fun `resultado no transportable muestra etiquetas orientativas con guiones`() {
        val resultado = resultado(
            estado = EstadoTransporteRadiactivo.REGULADO,
            categoria = null,
            veredicto = VeredictoTransporte.NO
        )

        assertTrue(categoriaPendiente(resultado))
        assertEquals(
            listOf(
                EtiquetaRadiactiva.CATEGORIA_I_7A,
                EtiquetaRadiactiva.CATEGORIA_II_7B,
                EtiquetaRadiactiva.CATEGORIA_III_7C
            ),
            etiquetasBultoParaMostrar(resultado)
        )
    }

    @Test
    fun `resultado no transportable fisionable incluye la etiqueta 7E`() {
        val resultado = resultado(
            estado = EstadoTransporteRadiactivo.REGULADO,
            categoria = null,
            veredicto = VeredictoTransporte.NO,
            esFisionable = true
        )

        assertEquals(
            listOf(
                EtiquetaRadiactiva.CATEGORIA_I_7A,
                EtiquetaRadiactiva.CATEGORIA_II_7B,
                EtiquetaRadiactiva.CATEGORIA_III_7C,
                EtiquetaRadiactiva.FISIONABLE_7E
            ),
            etiquetasBultoParaMostrar(resultado)
        )
    }

    private fun resultado(
        estado: EstadoTransporteRadiactivo,
        categoria: CategoriaRadiactiva?,
        veredicto: VeredictoTransporte,
        esFisionable: Boolean = false,
        etiquetasBulto: List<EtiquetaRadiactiva> = emptyList()
    ) = ResultadoBultoRadiactivo(
        datos = DatosBultoRadiactivo(
            codigoOnu = "2915",
            radionucleido = null,
            actividadBq = 1e6
        ),
        onu = null,
        estado = estado,
        veredicto = veredicto,
        onuSugerido = null,
        designacionSugerida = null,
        tipoBulto = null,
        categoria = categoria,
        ti = null,
        csi = null,
        etiquetasBulto = etiquetasBulto,
        mensajes = emptyList(),
        requiereUsoExclusivo = false,
        esFisionable = esFisionable,
        resumen = "Prueba"
    )
}
