package nl.odelia.dashboard.logica

import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Vakantie-stand en leren-minuten (dec 2026). */
class InstellingenTabjesTest {
    private val start = Instant.parse("2026-12-09T13:00:00Z")
    private fun min(m: Long) = start.plus(Duration.ofMinutes(m))

    @Test
    fun vakantie_totEnMetDeLaatsteDag() {
        val ins = InstellingenData(vakantieTot = LocalDate.of(2026, 12, 18))
        assertTrue(ins.opVakantie(LocalDate.of(2026, 12, 10)))
        assertTrue(ins.opVakantie(LocalDate.of(2026, 12, 18)))
        assertFalse(ins.opVakantie(LocalDate.of(2026, 12, 19)))
        assertFalse(InstellingenData().opVakantie(LocalDate.of(2026, 12, 10)))
    }

    @Test
    fun vakantieEnLerenGaanMeeInJson() {
        val ins = InstellingenData(vakantieTot = LocalDate.of(2027, 1, 3), lerenMinuten = 35)
        assertEquals(ins, InstellingenJson.lees(InstellingenJson.schrijf(ins)))
        // Geen vakantie: blijft null.
        assertNull(InstellingenJson.lees(InstellingenJson.schrijf(InstellingenData())).vakantieTot)
        // Oud bestand zonder deze velden: gewone waarden.
        val oud = InstellingenJson.lees("""{"versie":1,"weekdoel":30}""")
        assertNull(oud.vakantieTot)
        assertEquals(20, oud.lerenMinuten)
        // Kapotte datum of rare minuten: veilig.
        val raar = InstellingenJson.lees("""{"vakantieTot":"morgen","lerenMinuten":999}""")
        assertNull(raar.vakantieTot)
        assertEquals(60, raar.lerenMinuten)
    }

    @Test
    fun lerenMinuten_stapjesVan5_tussen10En60() {
        assertEquals(25, InstellingenData.lerenStap(20, 1))
        assertEquals(10, InstellingenData.lerenStap(10, -1))
        assertEquals(60, InstellingenData.lerenStap(60, 1))
    }

    @Test
    fun pauzeSeintje_naGekozenMinuten() {
        val w = PauzeWacht(begin = start, leertijd = Duration.ofMinutes(30))
        assertNull(w.naAntwoord(Duration.ofSeconds(5), min(25)).second)
        assertEquals(PauzeReden.Tijd, w.naAntwoord(Duration.ofSeconds(5), min(30)).second)
        assertEquals("Je bent al 30 minuten bezig. Knap!", PauzeReden.Tijd.tekst(30))
        assertEquals("Je bent al 20 minuten bezig. Knap!", PauzeReden.Tijd.tekst())
        // Na de pauze blijft de gekozen tijd.
        assertEquals(Duration.ofMinutes(30), w.naPauze().leertijd)
    }

    @Test
    fun focusKlok_metGekozenMinuten() {
        val k = FocusKlok.nieuw(Duration.ofMinutes(30)).start(start)
        assertEquals(Duration.ofMinutes(30), k.overOp(start))
        assertNull(k.bijwerken(min(29)).second)
        val (pauze, klaar) = k.bijwerken(min(30))
        assertEquals(FocusFase.Leren, klaar)
        assertEquals(FocusFase.Pauze, pauze.fase)
        // Na de pauze staat hij weer op 30 minuten.
        val (weer, _) = pauze.bijwerken(min(36))
        assertEquals(FocusKlok.nieuw(Duration.ofMinutes(30)), weer)
    }
}
