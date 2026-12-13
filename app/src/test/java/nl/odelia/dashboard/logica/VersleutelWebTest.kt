package nl.odelia.dashboard.logica

import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * De laptop-website (web/js/versleutel.js) en de app moeten elkaars tekst kunnen openen.
 * Verzonnen zin en verzonnen id. Dezelfde gegevens staan in web/test/versleutel.test.mjs.
 */
class VersleutelWebTest {
    private val sleutel = Versleutel.sleutel("verzonnen-zin-voor-testjes", "00000000-1111-2222-3333-444444444444")

    @Test
    fun appOpentTekstVanDeWebsite() {
        val vanWeb = "enc1:wC1TBjRgAmk10eYIfPfVebdmFxOPbNnh2o1QgYOJ4qRXHhKr59H4ugHffTl32sYUhoIVBB4/OGcSGgStJwUzPrVdY9lHqMHXFJA5YdL1aUa2"
        assertEquals("""{"versie":1,"wensen":[{"id":"w1","naam":"Wol 🧶"}]}""", Versleutel.open(vanWeb, sleutel))
    }

    @Test
    fun websiteOpentTekstVanDeApp() {
        // Deze tekst opent de website in zijn testje. Hier controleren we dat de app hem ook zo zou maken.
        val vanApp = "enc1:AAECAwQFBgcICQoLejeBiHjbgzGRgvgFVF0bEgv5x5776GxUWX3FUCvH242k1uLQu2Do1Ed/pbuRns0NqfzRri6X7GSz4Mp/rs5IBhyfVZO1kozkeKNIfT5U9RfDsC3fUA=="
        assertEquals("""{"versie":1,"onthoud":[{"id":"a","tekst":"Gesprek met mentor 🎓"}]}""", Versleutel.open(vanApp, sleutel))
    }
}
