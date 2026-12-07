package nl.odelia.dashboard.logica

import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class GeldGrafiekTest {
    private val nu = LocalDate.of(2026, 12, 6)
    private var n = 0
    private fun b(soort: BoekSoort, cent: Long, cat: String, datum: LocalDate, potje: String = "vrij") =
        Boeking("b${n++}", soort, cent, potje, cat, datum)

    @Test
    fun jaar_bereikEnTekstEnSchuif() {
        val r = Geld.bereik(GeldPeriode.Jaar, nu)
        assertEquals(LocalDate.of(2026, 1, 1), r.start)
        assertEquals(LocalDate.of(2026, 12, 31), r.endInclusive)
        assertEquals("2026", GeldBoek.periodeTekst(GeldPeriode.Jaar, nu))
        assertEquals(2025, GeldBoek.schuif(GeldPeriode.Jaar, nu, -1).year)
    }

    @Test
    fun perCategorie_inkomstenEnEenPotje() {
        val l = listOf(
            b(BoekSoort.In, 100_00, "loon", nu, "inkomsten"),
            b(BoekSoort.Uit, 10_00, "lekkers", nu, "lekkers"),
            b(BoekSoort.Uit, 30_00, "bood", nu, "vrij"),
        )
        val inn = Geld.perCategorie(l, GeldPeriode.Maand, nu, BoekSoort.In)
        assertEquals(listOf("loon"), inn.map { it.categorie })
        val alleenLekkers = Geld.perCategorie(l, GeldPeriode.Maand, nu, BoekSoort.Uit, potjeId = "lekkers")
        assertEquals(1, alleenLekkers.size)
        assertEquals(10_00L, alleenLekkers[0].cent)
        assertEquals(100, alleenLekkers[0].procent)
    }

    @Test
    fun erbijEraf_perMaand_zesStuks_overboekingTeltNiet() {
        val l = listOf(
            b(BoekSoort.In, 500_00, "loon", nu.minusDays(2), "inkomsten"),
            b(BoekSoort.Uit, 20_00, "bood", nu.minusDays(1)),
            Boeking("x", BoekSoort.Over, 99_00, "inkomsten", "verdeel", nu, naarPotjeId = "vrij"),
            b(BoekSoort.Uit, 7_00, "bood", nu.minusMonths(1)),
        )
        val p = GeldGrafiek.erbijEraf(l, GeldPeriode.Maand, nu)
        assertEquals(6, p.size)
        assertEquals("dec", p.last().label)
        assertEquals(500_00L, p.last().erbij)
        assertEquals(20_00L, p.last().eraf)
        assertEquals(7_00L, p[4].eraf)
    }

    @Test
    fun stapels_top4_restInOverig() {
        val cats = listOf("a", "b", "c", "d", "e")
        val l = cats.mapIndexed { i, c -> b(BoekSoort.Uit, (10 - i) * 100L, c, nu) }
        val s = GeldGrafiek.stapels(l, GeldPeriode.Maand, nu)
        val laatste = s.last()
        assertEquals(listOf("a", "b", "c", "d", GeldGrafiek.OVERIG), laatste.delen.map { it.first })
        assertEquals(l.sumOf { it.cent }, laatste.totaal)
        assertEquals(GeldGrafiek.OVERIG, GeldGrafiek.legenda(s).last())
    }

    @Test
    fun verdeelMetProcent_somKlopt_ookMin() {
        val potjes = GeldStart.potjes
        for (cent in listOf(1_00L, 333L, -1_01L, 12_345L)) {
            val d = GeldGrafiek.verdeelMetProcent(cent, potjes)
            assertEquals(cent, d.values.sum())
            assertTrue(d.keys.none { id -> potjes.first { it.id == id }.vastCent != null })
        }
    }

    @Test
    fun zetTotaal_naarPotje_enVerdelen() {
        val d = GeldData(potjes = GeldStart.potjes.map { it.copy(startCent = 10_00) })
        val voor = d.totaal
        val naar = GeldGrafiek.zetTotaal(d, voor + 50_00, VerschilNaar.NaarPotje("inkomsten"))
        assertEquals(voor + 50_00, naar.totaal)
        assertEquals(60_00L, naar.saldo("inkomsten"))
        assertTrue(naar.boekingen.isEmpty()) // geen boeking: telt niet als inkomen

        val minder = GeldGrafiek.zetTotaal(d, voor - 10_00, VerschilNaar.Verdelen)
        assertEquals(voor - 10_00, minder.totaal)
        assertEquals(10_00L, minder.saldo("vast")) // vaste potjes blijven staan
        assertEquals(d, GeldGrafiek.zetTotaal(d, voor, VerschilNaar.Verdelen))
    }
}
