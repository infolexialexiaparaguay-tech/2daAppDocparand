package com.example

import com.example.data.model.CsjGroundingSource
import com.example.data.model.CsjOrdenFiltro
import com.example.data.model.CsjPeriodoFiltro
import com.example.data.model.CsjResponseParser
import com.example.data.model.CsjSala
import com.example.data.model.CsjSearchFilter
import com.example.data.model.CsjTipoResolucion
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CsjJurisprudenceTest {

    @Test
    fun `parser extracts synthesis, structured rulings, and official fallback sources`() {
        val raw = """
            [SINTESIS]
            La Sala Constitucional mantiene el criterio de exigir fundamentación expresa y cumplimiento del plazo de 9 días hábiles del Art. 551 del CPC.
            [/SINTESIS]

            [FALLO]
            NUMERO: Acuerdo y Sentencia N° 412/2025
            FECHA: 18/06/2025
            SALA: Sala Constitucional
            TIPO: Acuerdo y Sentencia
            CARATULA: Acción de inconstitucionalidad en autos Pérez c/ Estado Paraguayo
            CRITERIO: La acción exige demostrar agravio concreto y actual contra garantías constitucionales.
            RESUMEN: Se rechazó in limine por falta de fundamentación clara de la lesión constitucional invocada.
            NORMATIVA: Art. 132 CN; Art. 551 CPC; Ley N° 609/95
            URL: https://www.csj.gov.py/jurisprudencia/
            [/FALLO]

            [FALLO]
            NUMERO: Acuerdo y Sentencia N° 108/2025
            FECHA: 12/03/2025
            SALA: Sala Civil y Comercial
            TIPO: Acuerdo y Sentencia
            CARATULA: Banco Regional c/ Comercial Sur s/ Juicio Ejecutivo
            CRITERIO: El pagaré con vencimiento cierto habilita la vía ejecutiva si reúne los requisitos formales del Código Civil.
            RESUMEN: Se confirmó el rechazo de la excepción de inhabilidad de título.
            NORMATIVA: Art. 448 CPC; Art. 1535 CC
            URL: https://www.pj.gov.py/notas/ejemplo
            [/FALLO]
        """.trimIndent()

        val grounded = listOf(
            CsjGroundingSource(
                title = "CSJ Jurisprudencia",
                uri = "https://www.csj.gov.py/jurisprudencia/"
            )
        )

        val report = CsjResponseParser.parse(raw, grounded, "inconstitucionalidad · 2025")

        assertTrue(report.sintesisDoctrinal.contains("Sala Constitucional"))
        assertEquals(2, report.fallos.size)

        val first = report.fallos[0]
        assertEquals("Acuerdo y Sentencia N° 412/2025", first.numeroFallo)
        assertEquals("18/06/2025", first.fecha)
        assertEquals("Sala Constitucional", first.sala)
        assertEquals(3, first.normativaCitada.size)
        assertTrue(first.verificadoEnWeb)

        // Official portal PJ is appended automatically alongside grounded source
        assertTrue(report.sources.any { it.uri == "https://www.csj.gov.py/jurisprudencia/" })
        assertTrue(report.sources.any { it.uri == "https://www.pj.gov.py/" })
    }

    @Test
    fun `parser falls back cleanly when model emits unstructured text`() {
        val raw = "La Corte Suprema recuerda que la prescripción laboral se rige por el Art. 399 del Código del Trabajo."
        val report = CsjResponseParser.parse(raw, emptyList(), "prescripción laboral")

        assertEquals(0, report.fallos.size)
        assertEquals(raw, report.sintesisDoctrinal)
        assertEquals(2, report.sources.size)
    }

    @Test
    fun `filter counts active advanced criteria and builds readable summary`() {
        val defaultFilter = CsjSearchFilter(query = "despido")
        assertEquals(0, defaultFilter.activeAdvancedCount())

        val advancedFilter = CsjSearchFilter(
            query = "despido",
            sala = CsjSala.CONSTITUCIONAL,
            tipoResolucion = CsjTipoResolucion.ACUERDO_Y_SENTENCIA,
            periodo = CsjPeriodoFiltro.ANIO_2025,
            materia = "Laboral",
            magistradoOPartes = "Benítez Riera",
            orden = CsjOrdenFiltro.RELEVANCIA
        )
        assertEquals(6, advancedFilter.activeAdvancedCount())
        val label = advancedFilter.buildReadableLabel()
        assertTrue(label.contains("\"despido\""))
        assertTrue(label.contains("Sala Constitucional"))
        assertTrue(label.contains("Laboral"))
    }
}
