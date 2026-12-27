package nl.odelia.dashboard.logica

import org.json.JSONArray
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class OpenWensenTest {
    private val sjaal = Wens("a", "Sjaal", "👕", WensSoort.Kleding, "Etsy", listOf("https://www.etsy.com/x"), hartjes = 2, prijsCent = 1250, potjeId = "geheim-potje")

    @Test
    fun kopieHeeftDeWensMaarNietHetPotje() {
        val tekst = OpenWensen.schrijf(WensenData(listOf(sjaal)))
        val x = JSONArray(tekst).getJSONObject(0)
        assertEquals("Sjaal", x.getString("naam"))
        assertEquals(1250, x.getInt("prijs_cent"))
        assertEquals(2, x.getInt("hartjes"))
        assertFalse("potje" in tekst)
    }

    @Test
    fun postWordtEenWensBovenaanEnNooitDubbel() {
        val post = OpenWensen.leesPost(
            """[{"id":"p1","naam":" Groene wol ","soort":"Haken","hartjes":3,"prijs_cent":499,"links":["https://www.hema.nl/wol?utm_source=x"],"beschrijving":"zacht"},
                {"id":"p2","naam":"Kaars","soort":"Onbekend","hartjes":0,"prijs_cent":null,"links":[],"beschrijving":""}]""",
        )
        val d = OpenWensen.voegToe(WensenData(listOf(sjaal)), post, 5)
        assertEquals(listOf("Groene wol", "Kaars", "Sjaal"), d.lijst.map { it.naam })
        assertEquals(WensSoort.Haken, d.lijst[0].soort)
        assertEquals("HEMA", d.lijst[0].winkel)
        assertEquals(listOf("https://www.hema.nl/wol"), d.lijst[0].links)
        assertEquals(WensSoort.Overig, d.lijst[1].soort)
        assertEquals(null, d.lijst[1].prijsCent)
        assertEquals(d, OpenWensen.voegToe(d, post, 9))
    }

    @Test
    fun kapotteRegelWordtOvergeslagen() {
        val post = OpenWensen.leesPost("""[{"naam":"zonder id"},{"id":"p","naam":"  "},{"id":"q","naam":"Goed","links":["javascript:x"]}]""")
        assertEquals(listOf("q"), post.map { it.id })
        assertTrue(post[0].links.isEmpty())
    }
}
