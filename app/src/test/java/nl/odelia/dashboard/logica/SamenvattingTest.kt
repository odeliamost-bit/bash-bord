package nl.odelia.dashboard.logica

import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Test

class SamenvattingTest {
    private val vrijdag = LocalDate.of(2026, 10, 23)

    @Test
    fun teLaat() {
        val o = Overzicht.van(listOf(Onthoud(tekst = "Vergeten", wanneer = vrijdag.minusDays(2))), vrijdag)
        assertEquals(1, o.teLaat.size)
    }
}
