package nl.odelia.dashboard.logica

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PrivacyTest {
    @Test
    fun urenEnCyclusAlleenOpTelefoon() {
        val r = Privacy.regels().associateBy { it.naam }
        assertFalse(r.getValue("Uren + uurloon").online)
        assertFalse(r.getValue("Cyclus").online)
        assertTrue(r.getValue("Geld").online)
        assertTrue(r.getValue("Advies (⭐)").online)
        assertTrue(r.getValue("Zeilweer (plek)").online)
    }

    @Test
    fun wensenAlleenOpenAlsDeKnopAanStaat() {
        assertTrue(Privacy.regels().none { it.open })
        assertTrue(Privacy.regels(lijstje = true).filter { it.open }.map { it.naam } == listOf("Wensen"))
    }
}
