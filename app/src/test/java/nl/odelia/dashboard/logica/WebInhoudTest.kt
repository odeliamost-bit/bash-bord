package nl.odelia.dashboard.logica

import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Test
import java.io.File

/**
 * De laptop-website (web/) gebruikt dezelfde vaste kaarten, quizvragen en Advies-uitleg als de app.
 * Die staan als kopie in web/inhoud/vast.json. Dit testje faalt als de kopie niet meer klopt.
 *
 * Bijwerken: draai de testjes met omgevingsvariabele MAAK_WEB=1 (schrijft het bestand opnieuw).
 */
class WebInhoudTest {
    private fun inhoud(): String = JSONObject().apply {
        put("vakken", JSONArray(LerenInhoud.vakken.map { JSONObject().put("id", it.id).put("naam", it.naam).put("emoji", it.emoji) }))
        put("onderwerpen", JSONArray(LerenInhoud.onderwerpen.map { JSONObject().put("id", it.id).put("vak", it.vak).put("naam", it.naam) }))
        put("kaarten", JSONArray(LerenInhoud.kaarten.map { JSONObject().put("id", it.id).put("onderwerp", it.onderwerp).put("vraag", it.vraag).put("antwoord", it.antwoord) }))
        put("vragen", JSONArray(LerenInhoud.vragen.map { v ->
            JSONObject().put("id", v.id).put("onderwerp", v.onderwerp).put("vraag", v.vraag).put("uitleg", v.uitleg).apply {
                when (v) {
                    is Meerkeuze -> put("opties", JSONArray(v.opties)).put("goed", v.goed)
                    is Rekenvraag -> put("antwoord", v.antwoord).put("eenheid", v.eenheid)
                }
            }
        }))
        put("wachtdagen", JSONArray(Leren.WACHTDAGEN))
        put("adviesSoorten", JSONArray(Advies.soorten.map { JSONObject().put("id", it.id).put("emoji", it.emoji).put("label", it.label) }))
        put("advies", JSONArray(Advies.uitleg.map { u ->
            JSONObject().put("id", u.id).put("soort", u.soort).put("vraag", u.vraag).put("intro", u.intro)
                .put("nodig", JSONArray(u.nodig.map { JSONObject().put("emoji", it.emoji).put("label", it.label) }))
                .put("stappen", JSONArray(u.stappen.map { JSONObject().put("emoji", it.emoji).put("tekst", it.tekst) }))
                .put("woorden", JSONArray(u.woorden))
        }))
        put("geld", JSONObject()
            .put("uitgaven", categorieen(Geld.uitgaven))
            .put("inkomen", categorieen(Geld.inkomen))
            .put("sparen", categorieen(Geld.sparen)))
        put("wensSoorten", JSONArray(WensSoort.entries.map { JSONObject().put("id", it.name).put("label", it.label).put("emoji", it.emoji) }))
        put("receptSoorten", JSONArray(ReceptSoort.entries.map { JSONObject().put("id", it.name).put("label", it.label).put("emoji", it.emoji) }))
    }.toString(1) + "\n"

    private fun categorieen(l: List<Categorie>) = JSONArray(l.map {
        JSONObject().put("id", it.id).put("label", it.label).put("emoji", it.emoji)
            .put("kleur", "#" + (it.kleur and 0xFFFFFF).toString(16).padStart(6, '0').uppercase()).put("vaak", it.vaak)
    })

    /** web/inhoud/vast.json, gezocht vanaf de map waar de testjes draaien (app/ of hulpmiddelen/voorproef/). */
    private fun bestand(): File? {
        var map: File? = File(System.getProperty("user.dir")).absoluteFile
        while (map != null) {
            val f = File(map, "web/inhoud/vast.json")
            if (File(map, "web").isDirectory) return f
            map = map.parentFile
        }
        return null
    }

    @Test
    fun webKopieKlopt() {
        val f = bestand()
        assumeTrue("web/ niet gevonden", f != null)
        if (System.getenv("MAAK_WEB") == "1") f!!.writeText(inhoud())
        // Inhoud vergelijken (niet de tekst): de volgorde van sleutels kan per JSON-versie anders zijn.
        assertTrue("web/inhoud/vast.json is oud: draai de testjes met MAAK_WEB=1", JSONObject(inhoud()).similar(JSONObject(f!!.readText())))
    }
}
