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

    // ---------- Herkennen uit ING-meldingen ----------

    private var n = 0
    private fun ing(naam: String, cent: Long, datum: String, soort: BoekSoort = BoekSoort.Uit, potje: String = "vast") =
        Bank.boeking("b${n++}", soort, cent, naam, LocalDate.parse(datum), potje, "abo")

    @Test
    fun elkeMaandEenKeer_wordtVasteBetaling_opZelf() {
        val d = GeldData(boekingen = listOf(ing("SIMYO BV", 1250, "2026-11-25"), ing("SIMYO BV", 1299, "2026-12-26")))
        val v = Vooruit.herkenVast(d, LocalDate.of(2026, 12, 27)).single()
        assertEquals("SIMYO BV", v.naam)
        assertEquals(1299L, v.cent)
        assertEquals(26, v.dag)
        assertEquals(false, v.vanzelf)
        assertEquals("simyo bv", v.ing)
        // bijwerken voegt hem toe, maar boekt niks (ING doet dat al)
        val na = Vooruit.bijwerken(d, LocalDate.of(2026, 12, 27))
        assertEquals(1, na.vasteLasten.size)
        assertEquals(2, na.boekingen.size)
        // Nog een keer: niet dubbel
        assertSame(na, Vooruit.bijwerken(na, LocalDate.of(2026, 12, 27)))
    }

    @Test
    fun boodschappenEnRareBedragen_nietHerkend() {
        val vaak = listOf(ing("Albert Heijn 1234", 2300, "2026-11-03"), ing("Albert Heijn 99", 4100, "2026-11-20"), ing("Albert Heijn 1234", 1800, "2026-12-04"))
        val anderBedrag = listOf(ing("Bol.com", 2000, "2026-11-10"), ing("Bol.com", 5000, "2026-12-10"))
        val gat = listOf(ing("Kapper Knip", 2500, "2026-09-10"), ing("Kapper Knip", 2500, "2026-11-10"))
        val andereDag = listOf(ing("Netflix", 1199, "2026-11-02"), ing("Netflix", 1199, "2026-12-20"))
        val d = GeldData(boekingen = vaak + anderBedrag + gat + andereDag)
        assertTrue(Vooruit.herkenVast(d, LocalDate.of(2026, 12, 21)).isEmpty())
    }

    @Test
    fun weggegooid_komtNietTerug() {
        val d = Vooruit.bijwerken(GeldData(boekingen = listOf(ing("Huur Woning", 50000, "2026-11-01"), ing("Huur Woning", 50000, "2026-12-01"))), LocalDate.of(2026, 12, 7))
        val id = d.vasteLasten.single().id
        val weg = Vooruit.gooiVastWeg(d, id)
        assertTrue(weg.vasteLasten.isEmpty())
        assertEquals(listOf("huur woning"), weg.vastNee)
        assertSame(weg, Vooruit.bijwerken(weg, LocalDate.of(2026, 12, 8)))
        assertEquals(listOf("huur woning"), GeldJson.lees(GeldJson.schrijf(weg)).vastNee)
        assertEquals("huur woning", GeldJson.lees(GeldJson.schrijf(d)).vasteLasten.single().ing)
    }
}
