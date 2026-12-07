package nl.odelia.dashboard.logica

import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test

/** Vaste betalingen die vanzelf geboekt worden (dec 2026). Verzonnen bedragen. */
class VasteBetalingTest {
    private val huur = VasteLast("h", "Huur", 50000, 1, "vast")

    @Test
    fun beginVanafVandaag_enBoektOpDeDag() {
        val zevenDec = LocalDate.of(2026, 12, 7)
        // Dag 1 is deze maand al geweest: pas in januari boeken
        val v = Vooruit.zetVanzelf(huur, true, zevenDec)
        assertEquals("2026-12", v.geboekt)
        val d = GeldData(vasteLasten = listOf(v))
        assertSame(d, Vooruit.boekVast(d, zevenDec))
        val jan = Vooruit.boekVast(d, LocalDate.of(2027, 1, 1))
        assertEquals(1, jan.boekingen.size)
        val b = jan.boekingen[0]
        assertEquals(BoekSoort.Uit, b.soort)
        assertEquals(50000L, b.cent)
        assertEquals(LocalDate.of(2027, 1, 1), b.datum)
        assertEquals("2027-01", jan.vasteLasten[0].geboekt)
        // Nog een keer openen dezelfde dag: niks dubbel
        assertSame(jan, Vooruit.boekVast(jan, LocalDate.of(2027, 1, 1)))
    }

    @Test
    fun gemisteMaandenInhalen_enGeenDubbelNaSync() {
        val v = huur.copy(vanzelf = true, geboekt = "2026-10", soort = BoekSoort.In, potjeId = "inkomsten")
        val d = Vooruit.boekVast(GeldData(vasteLasten = listOf(v)), LocalDate.of(2027, 1, 15))
        assertEquals(listOf("2026-11-01", "2026-12-01", "2027-01-01"), d.boekingen.map { it.datum.toString() })
        assertTrue(d.boekingen.all { it.soort == BoekSoort.In })
        // Ander apparaat had dezelfde boekingen al (zelfde id), maar oude 'geboekt': niks erbij
        val ander = d.copy(vasteLasten = listOf(v))
        assertEquals(3, Vooruit.boekVast(ander, LocalDate.of(2027, 1, 15)).boekingen.size)
    }

    @Test
    fun uitOfZonderPotje_boektNiks_enJsonBlijftGoed() {
        val zelf = huur.copy(geboekt = "2026-01")
        val d = GeldData(vasteLasten = listOf(zelf, huur.copy(id = "x", vanzelf = true, geboekt = "2026-01", potjeId = "bestaat-niet")))
        assertSame(d, Vooruit.boekVast(d, LocalDate.of(2026, 6, 1)))
        val terug = GeldJson.lees(GeldJson.schrijf(GeldData(vasteLasten = listOf(huur.copy(vanzelf = true, geboekt = "2026-12", soort = BoekSoort.In)))))
        val t = terug.vasteLasten.single()
        assertEquals(BoekSoort.In, t.soort)
        assertTrue(t.vanzelf)
        assertEquals("2026-12", t.geboekt)
    }
}
