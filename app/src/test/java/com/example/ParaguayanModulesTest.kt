package com.example

import com.example.data.model.LexParaguayCatalog
import com.example.data.model.ParaguayanLegalTools
import com.example.data.model.ParaguayanModuleId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ParaguayanModulesTest {

    @Test
    fun `catalog contains all 12 paraguayan legal modules with complete metadata`() {
        val modules = LexParaguayCatalog.modules
        assertEquals(12, modules.size)
        assertEquals(ParaguayanModuleId.entries.toSet(), modules.map { it.id }.toSet())

        modules.forEach { mod ->
            assertTrue("Missing title for ${mod.id}", mod.title.isNotBlank())
            assertTrue("Missing keyLaws for ${mod.id}", mod.keyLaws.isNotEmpty())
            assertTrue("Missing officialUrl for ${mod.id}", mod.officialUrl.startsWith("https://"))
            assertTrue("Missing specializedPresets for ${mod.id}", mod.specializedPresets.size >= 3)
            assertTrue("Missing toolTitle for ${mod.id}", mod.toolTitle.isNotBlank())
        }
    }

    @Test
    fun `civil interest calculation computes interest and penalty accurately`() {
        val res = ParaguayanLegalTools.calculateCivilInterest(
            capitalGs = 100_000_000L,
            tasaAnualPct = 12.0,
            mesesMora = 6,
            clausulaPenalPct = 5.0
        )
        assertEquals(6_000_000L, res.interesMoratorioGs)
        assertEquals(5_000_000L, res.clausulaPenalGs)
        assertEquals(111_000_000L, res.totalReclamableGs)
    }

    @Test
    fun `penal deadline alerts when preparatory stage exceeds 6 months`() {
        val eval = ParaguayanLegalTools.evaluatePenalDeadlines(
            tipoProcedimiento = "Ordinario (6 meses)",
            mesesTranscurridos = 7,
            conPrisionPreventiva = true,
            penaMaximaAnios = 5
        )
        assertTrue(eval.riesgoVencimiento.contains("VENCIDO", ignoreCase = true))
        assertTrue(eval.accionesRecomendadas.any { it.contains("250 CPP") })
    }

    @Test
    fun `constitutional remedy checks inconstitucionalidad 9 day term`() {
        val inTime = ParaguayanLegalTools.evaluateConstitutionalRemedy("Acción de Inconstitucionalidad", 5)
        assertTrue(inTime.esOportuno.contains("EN PLAZO"))

        val late = ParaguayanLegalTools.evaluateConstitutionalRemedy("Acción de Inconstitucionalidad", 12)
        assertTrue(late.esOportuno.contains("CADUCIDAD"))
    }

    @Test
    fun `alimentaria estimate uses minimum jornales floor`() {
        val res = ParaguayanLegalTools.calculateAlimentariaJornales(
            ingresosMensualesGs = 2_800_000L,
            cantidadHijos = 2,
            incluyeGastosEscolaresSalud = false
        )
        assertTrue(res.jornalesSugeridos >= 8)
        assertEquals(res.jornalesSugeridos * ParaguayanLegalTools.JORNAL_MINIMO_MTESS_GS, res.montoEstimadoGs)
    }

    @Test
    fun `tributario computes IVA 10 percent included and IRE simple`() {
        val iva10 = ParaguayanLegalTools.calculateTributarioParaguay(11_000_000L, "IVA 10% (Incluido)")
        assertEquals(1_000_000L, iva10.impuestoCalculadoGs)
        assertEquals(10_000_000L, iva10.baseImponibleGs)

        val ire = ParaguayanLegalTools.calculateTributarioParaguay(100_000_000L, "IRE Simple (30% Renta Neta Presunta · 10%)")
        assertEquals(30_000_000L, ire.baseImponibleGs)
        assertEquals(3_000_000L, ire.impuestoCalculadoGs)
    }

    @Test
    fun `succession splits estate between children and surviving spouse`() {
        val res = ParaguayanLegalTools.calculateSuccessionShares(
            caudalNetoGs = 600_000_000L,
            cantidadHijos = 2,
            conConyugeSupestite = true,
            conAscendientes = false
        )
        assertEquals(480_000_000L, res.legitimaGlobalGs)
        assertEquals(120_000_000L, res.porcionDisponibleGs)
        assertEquals(200_000_000L, res.cuotaPorHijoGs)
        assertEquals(200_000_000L, res.cuotaConyugeGs)
    }

    @Test
    fun `pii anonymizer masks paraguayan CI RUC email and phone`() {
        val raw = "Cliente Juan Pérez, CI 4.556.546, RUC 4556546-5, tel +595 983 649 896, correo abg@ejemplo.com.py"
        val clean = ParaguayanLegalTools.anonymizeParaguayanPii(raw)
        assertFalse(clean.contains("4.556.546"))
        assertFalse(clean.contains("4556546-5"))
        assertFalse(clean.contains("983 649 896"))
        assertFalse(clean.contains("abg@ejemplo.com.py"))
        assertTrue(clean.contains("[CI_RUC_ANONIMIZADO]"))
        assertTrue(clean.contains("[TELEFONO_ANONIMIZADO]"))
        assertTrue(clean.contains("[EMAIL_ANONIMIZADO]"))
    }
}
