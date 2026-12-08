package nl.odelia.dashboard.logica

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class RekenmachineTest {
    private fun typ(vararg toetsen: String) = toetsen.fold("") { s, t -> Rekenmachine.toets(s, t) }

    @Test
    fun optellenEnKeerEerst() {
        assertEquals(1975L, Rekenmachine.centen("12,50+7,25"))
        assertEquals(1450L, Rekenmachine.centen("12,50+1×2"))
        assertEquals(500L, Rekenmachine.centen("20−15"))
        assertEquals(333L, Rekenmachine.centen("10÷3"))
        assertEquals(-250L, Rekenmachine.centen("−2,5"))
    }

    @Test
    fun nietAfOfDelenDoorNul_geeftNull() {
        assertNull(Rekenmachine.centen("5+"))
        assertNull(Rekenmachine.centen("5÷0"))
        assertNull(Rekenmachine.centen(""))
    }

    @Test
    fun toetsen_geenDubbeleTekensOfKommas() {
        assertEquals("12,5", typ("1", "2", ",", ",", "5"))
        assertEquals("3×", typ("3", "+", "×"))
        assertEquals("0,5", typ(",", "5"))
        assertEquals("", typ("+"))
        assertEquals("−", typ("−", "+"))
        assertEquals("7", typ("7", "8", "⌫"))
        assertEquals("", typ("7", "C"))
    }
}
