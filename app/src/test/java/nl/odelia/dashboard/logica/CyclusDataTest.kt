package nl.odelia.dashboard.logica

import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CyclusDataTest {
    private fun d(m: Int, dag: Int) = LocalDate.of(2026, m, dag)

    @Test
    fun beginEnKlaar() {
        val c = CyclusData().begin(d(10, 1)).begin(d(10, 1)).klaar(d(10, 6))
        assertEquals(listOf(Bloeding(d(10, 1), d(10, 5))), c.bloedingen)
    }

    @Test
    fun klaarOpDezelfdeDag_haaltWeg() {
        assertTrue(CyclusData().begin(d(10, 1)).klaar(d(10, 1)).bloedingen.isEmpty())
    }

    @Test
    fun gevoelAanEnUit() {
        val c = CyclusData().wisselGevoel(d(10, 2), Gevoel.Kramp)
        assertEquals(setOf(Gevoel.Kramp), c.gevoel[d(10, 2)])
        assertNull(c.wisselGevoel(d(10, 2), Gevoel.Kramp).gevoel[d(10, 2)])
    }

    @Test
    fun seintjeOmKwartOverVier_enUitAlsUit() {
        val c = CyclusData(listOf(Bloeding(d(10, 1), d(10, 5))))
        assertEquals(d(10, 27).atTime(Instellingen.SEINTJE_OM), c.seintjeOm(d(10, 10).atTime(9, 0)))
        assertNull(c.copy(seintje = false).seintjeOm(d(10, 10).atTime(9, 0)))
    }

    // Begin 1 okt, 28 dagen: verwacht 29 okt, seintje 27 okt om 16:15.
    private val okt = CyclusData(listOf(Bloeding(d(10, 1), d(10, 5))))

    @Test
    fun seintje_ookAlsZeNogOngesteldIsGepland() {
        val c = CyclusData().begin(d(10, 1))
        assertEquals(d(10, 27).atTime(Instellingen.SEINTJE_OM), c.seintjeOm(d(10, 2).atTime(9, 0)))
    }

    @Test
    fun seintje_momentNetVoorbij_komtMeteenAlsnog() {
        val avond = d(10, 27).atTime(16, 20)
        assertEquals(avond, okt.seintjeOm(avond))
        // Telefoon stond uit: niet 's ochtends of 's nachts, wel om 16:15.
        assertEquals(d(10, 28).atTime(Instellingen.SEINTJE_OM), okt.seintjeOm(d(10, 28).atTime(7, 0)))
        assertEquals(d(10, 28).atTime(Instellingen.SEINTJE_OM), okt.seintjeOm(d(10, 27).atTime(23, 0)))
    }

    @Test
    fun seintje_eenKeerPerCyclus_enBlijftOpenTotOke() {
        val nu = d(10, 27).atTime(16, 15)
        val c = okt.seintjeGegeven(nu.toLocalDate())
        assertEquals(d(10, 29), c.gemeld)
        assertTrue(c.meldingOpen)
        assertEquals(d(11, 24).atTime(Instellingen.SEINTJE_OM), c.seintjeOm(nu.plusMinutes(1)))
        assertFalse(c.okeGetikt().meldingOpen)
        assertFalse(c.copy(seintje = false).meldingOpen)
        // Tikt ze "Ik ben ongesteld"? Dan hoeft de melding ook niet meer.
        assertFalse(c.begin(d(10, 28)).meldingOpen)
        assertEquals(c, CyclusJson.lees(CyclusJson.schrijf(c)))
    }

    @Test
    fun seintje_tekstTeltAf() {
        assertEquals("Over ongeveer 2 dagen word je misschien ongesteld.", seintjeTekst(d(10, 29), d(10, 27)))
        assertEquals("Morgen word je misschien ongesteld.", seintjeTekst(d(10, 29), d(10, 28)))
        assertEquals("Je kunt elk moment ongesteld worden.", seintjeTekst(d(10, 29), d(10, 31)))
    }

    @Test
    fun jsonHeenEnTerug() {
        val c = CyclusData(listOf(Bloeding(d(9, 3), d(9, 7)), Bloeding(d(10, 1), null)), mapOf(d(10, 2) to setOf(Gevoel.Moe, Gevoel.Goed)), seintje = false)
        assertEquals(c, CyclusJson.lees(CyclusJson.schrijf(c)))
        assertEquals(CyclusData(), CyclusJson.lees("kapot"))
    }
}
