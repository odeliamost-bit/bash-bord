package nl.odelia.dashboard.logica

import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Versie 0.30: ING-tekst bewaren, boekingen aanpassen en onthouden. De ING-teksten zijn verzonnen. */
class BankAanpassenTest {
    private val dag = LocalDate.of(2026, 12, 13)
    private val ing = "ING — Betaald € 7,95 · CCV*BAKKERIJ DE ZOETE 13-12 14:02"

    @Test
    fun tekstSleutelLaatGewoneWoordenWeg() {
        assertEquals("tekst:ccv bakkerij zoete", BankMelding.tekstSleutel(ing))
        // Zelfde winkel, ander bedrag en andere dag: zelfde sleutel.
        assertEquals(BankMelding.tekstSleutel(ing), BankMelding.tekstSleutel("ING — Betaald € 3,10 · CCV*BAKKERIJ DE ZOETE 2-1 09:15"))
        // Niks bijzonders in de tekst: niet te herkennen (anders zou elke betaling hetzelfde worden).
        assertEquals("", BankMelding.tekstSleutel("ING — Er is € 12,50 afgeschreven van je betaalrekening"))
        // Met een naam wint de naam.
        assertEquals("albert heijn", BankMelding.sleutelVoor("Albert Heijn 1234", ing))
        assertEquals(BankMelding.tekstSleutel(ing), BankMelding.sleutelVoor("Onbekend", ing))
        assertEquals("Titel — tekst met spaties", BankMelding.ingTekst(" Titel ", "tekst  met\nspaties"))
        assertEquals("Betaald € 3,10", BankMelding.ingTekst("ING", "Betaald € 3,10"))
    }

    @Test
    fun meldingLaatIngTekstZien() {
        val w = BankWacht("w1", BoekSoort.Uit, 7_95, "Onbekend", dag, ing)
        assertEquals("€ 7,95 betaald", Bank.vraagTitel(w))
        assertTrue(Bank.vraagTekst(w).startsWith("ING: $ing\n"))
        assertEquals("€ 7,95 ontvangen", Bank.vraagTitel(w.copy(soort = BoekSoort.In)))
        assertFalse(Bank.vraagTekst(w.copy(ingTekst = "")).contains("ING:"))
    }

    @Test
    fun kiezenBewaartSpoorEnOnthoudtOokZonderNaam() {
        val geld = GeldData()
        val w = BankWacht("w1", BoekSoort.Uit, 7_95, "Onbekend", dag, ing)
        val (d, b) = Bank.kies(BankData(wachtrij = listOf(w)), geld, "w1", "vrij", "b1")
        assertEquals("🔔 Onbekend", b?.notitie)
        assertEquals(ing, Bank.spoor(d, "b1")?.tekst)
        // De volgende keer, zelfde bakker: vanzelf.
        val regel = Bank.regelVoor(d, geld, BankBericht(BoekSoort.Uit, 2_00, "Onbekend"), "ING — Betaald € 2,00 · CCV*BAKKERIJ DE ZOETE 20-12 10:00")
        assertEquals("vrij", regel?.potjeId)
        // Een andere winkel zonder naam: niet.
        assertNull(Bank.regelVoor(d, geld, BankBericht(BoekSoort.Uit, 2_00, "Onbekend"), "ING — Betaald € 2,00 · SUMUP*FIETSMAKER"))
    }

    @Test
    fun aanpassenEnOnthouden() {
        val sleutel = BankMelding.tekstSleutel(ing)
        val oud1 = Boeking("b1", BoekSoort.Uit, 7_95, "vrij", "shop", dag, notitie = "🔔 Onbekend")
        val oud2 = Boeking("b2", BoekSoort.Uit, 3_10, "vrij", "shop", dag.minusDays(3), notitie = "🔔 Onbekend")
        val ander = Boeking("b3", BoekSoort.Uit, 9_99, "vrij", "shop", dag, notitie = "🔔 Onbekend")
        val geld = GeldData(boekingen = listOf(oud1, oud2, ander))
        val bank = BankData(sporen = listOf(BankSpoor("b1", ing, sleutel), BankSpoor("b2", ing, sleutel), BankSpoor("b3", "x", "tekst:fietsmaker")))

        val uit = Bank.pasAan(bank, geld, "b1", "  Bakker  ", "inkomsten", "lekkers", onthoud = true)
        assertTrue(uit.onthouden)
        assertEquals(1, uit.ookAnders)
        assertEquals(listOf("🔔 Bakker", "🔔 Bakker", "🔔 Onbekend"), uit.geld.boekingen.map { it.notitie })
        assertEquals(listOf("lekkers", "lekkers", "shop"), uit.geld.boekingen.map { it.categorie })
        assertEquals("inkomsten", uit.geld.boekingen[1].potjeId)
        // De volgende keer krijgt de boeking haar eigen naam.
        val regel = Bank.regelVoor(uit.bank, geld, BankBericht(BoekSoort.Uit, 1_00, "Onbekend"), ing)!!
        assertEquals("Bakker", Bank.naamVoor(regel, BankBericht(BoekSoort.Uit, 1_00, "Onbekend")))
        assertEquals(uit.bank, BankJson.lees(BankJson.schrijf(uit.bank)))

        // Zonder onthouden: alleen deze ene.
        val los = Bank.pasAan(bank, geld, "b1", "Bakker", "vrij", "lekkers", onthoud = false)
        assertFalse(los.onthouden)
        assertEquals(listOf("🔔 Bakker", "🔔 Onbekend", "🔔 Onbekend"), los.geld.boekingen.map { it.notitie })
        assertTrue(los.bank.regels.isEmpty())
    }

    @Test
    fun ouderOfZelfIngetiktKanNietOnthouden() {
        // Van vóór 0.30: geen spoor, dus alleen deze aanpassen.
        val oud = Boeking("b1", BoekSoort.Uit, 7_95, "vrij", "shop", dag, notitie = "🔔 Onbekend")
        val uit = Bank.pasAan(BankData(), GeldData(boekingen = listOf(oud)), "b1", "Bakker", "vrij", "lekkers", onthoud = true)
        assertFalse(uit.onthouden)
        assertEquals("🔔 Bakker", uit.geld.boekingen[0].notitie)
        // Zelf ingetikt: geen 🔔 erbij, lege naam = geen notitie.
        val zelf = Boeking("b2", BoekSoort.Uit, 1_00, "vrij", "shop", dag, notitie = "Koekje")
        assertNull(Bank.pasAan(BankData(), GeldData(boekingen = listOf(zelf)), "b2", " ", "vrij", "lekkers", true).geld.boekingen[0].notitie)
        // Potje dat niet bestaat: potje blijft hetzelfde.
        assertEquals("vrij", Bank.pasAan(BankData(), GeldData(boekingen = listOf(zelf)), "b2", "x", "bestaat-niet", "lekkers", false).geld.boekingen[0].potjeId)
    }
}
