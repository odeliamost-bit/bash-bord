package nl.odelia.dashboard.logica

import java.time.LocalDateTime
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class StickerTest {
    private val nu = 1_800_000_000_000L

    @Test
    fun eersteTikKlokt() = assertEquals(Sticker.Uitkomst.Klokken, Sticker.beslis(nu, 0, 0))

    @Test
    fun tweedeTikBinnenEenMinuutTeltNiet() {
        assertEquals(Sticker.Uitkomst.Dubbel, Sticker.beslis(nu, nu - 1_000, 0))
        assertEquals(Sticker.Uitkomst.Dubbel, Sticker.beslis(nu, nu - 59_999, 0))
        assertEquals(Sticker.Uitkomst.Klokken, Sticker.beslis(nu, nu - 60_000, 0))
    }

    @Test
    fun netGemaakteStickerKloktNiet() {
        assertEquals(Sticker.Uitkomst.NetGemaakt, Sticker.beslis(nu, 0, nu - 2_000))
        assertEquals(Sticker.Uitkomst.Klokken, Sticker.beslis(nu, 0, nu - 10_000))
    }

    /** De klok van de telefoon is teruggezet: dan mag de sticker niet op slot blijven. */
    @Test
    fun tijdInDeToekomstBlokkeertNiet() = assertEquals(Sticker.Uitkomst.Klokken, Sticker.beslis(nu, nu + 5_000, nu + 5_000))

    @Test
    fun berichtBijInEnUit() {
        val begin = LocalDateTime.of(2026, 12, 28, 7, 45)
        val bezig = KlokStaat.maak(listOf(Periode(begin, null)), emptyMap(), begin)
        val inn = StickerBericht.maak(Sticker.Uitkomst.Klokken, bezig)
        assertTrue(inn.isIn)
        assertEquals("Ingeklokt om 7:45", inn.titel)

        val eind = begin.withHour(15).withMinute(45)
        val klaar = KlokStaat.maak(listOf(Periode(begin, eind)), emptyMap(), eind)
        val uit = StickerBericht.maak(Sticker.Uitkomst.Klokken, klaar)
        assertFalse(uit.isIn)
        assertEquals("Uitgeklokt om 15:45", uit.titel)
        // 8 uur min 45 minuten pauze
        assertEquals("Vandaag 7¼ uur gewerkt", uit.uitleg)
    }
}
