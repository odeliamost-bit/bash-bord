package nl.odelia.dashboard.logica

import org.json.JSONArray
import org.json.JSONObject

/**
 * Verlanglijstje delen met Odelia's andere Claude-project "Lijstje" (gekozen door Odelia, 27 dec 2026).
 *
 * - [schrijf]: leesbare kopie van alleen de wensen. Die staat **niet** versleuteld online, en alleen
 *   zolang ze de knop aan heeft staan.
 * - [leesPost] en [voegToe]: nieuwe wensen die Lijstje in het postvakje legde.
 *
 * Zie `supabase/lijstje.sql`. Het online-deel staat in `online/Sync.kt`.
 */
object OpenWensen {
    /** Een nieuwe wens uit het postvakje, met het id van het postvakje. */
    data class Post(
        val id: String,
        val naam: String,
        val soort: WensSoort = WensSoort.Overig,
        val hartjes: Int = 0,
        val prijsCent: Long? = null,
        val links: List<String> = emptyList(),
        val beschrijving: String = "",
    )

    /** De wensen voor Lijstje. Het potje gaat niet mee: dat hoort bij Geld. */
    fun schrijf(d: WensenData): String = JSONArray().apply {
        d.lijst.forEach { w ->
            put(
                JSONObject()
                    .put("id", w.id)
                    .put("naam", w.naam)
                    .put("soort", w.soort.name)
                    .put("hartjes", w.hartjes)
                    .put("gekocht", w.gekocht)
                    .put("prijs_cent", w.prijsCent ?: JSONObject.NULL)
                    .put("winkel", w.winkel ?: JSONObject.NULL)
                    .put("links", JSONArray(w.links))
                    .put("beschrijving", w.beschrijving),
            )
        }
    }.toString()

    /** Wat in het postvakje ligt. Kapotte regels worden overgeslagen (en blijven dus liggen). */
    fun leesPost(tekst: String): List<Post> {
        val a = JSONArray(tekst)
        return (0 until a.length()).mapNotNull { i ->
            try {
                val x = a.getJSONObject(i)
                Post(
                    id = x.getString("id"),
                    naam = x.getString("naam").trim().ifEmpty { return@mapNotNull null },
                    soort = WensSoort.entries.firstOrNull { it.name == x.optString("soort") } ?: WensSoort.Overig,
                    hartjes = x.optInt("hartjes").coerceIn(0, Wensen.MAX_HARTJES),
                    prijsCent = if (x.isNull("prijs_cent")) null else x.getLong("prijs_cent"),
                    links = x.optJSONArray("links")?.let { l -> (0 until l.length()).flatMap { Wensen.linksUit(l.getString(it)) } }.orEmpty().distinct(),
                    beschrijving = x.optString("beschrijving").trim(),
                )
            } catch (_: Exception) {
                null
            }
        }
    }

    /** Nieuwe wensen bovenaan. Het id van het postvakje wordt het id van de wens, dus nooit dubbel. */
    fun voegToe(d: WensenData, post: List<Post>, nu: Long): WensenData {
        val heeft = d.lijst.map { it.id }.toSet()
        val nieuw = post.filter { it.id !in heeft }.distinctBy { it.id }.map { p ->
            Wens(
                id = p.id,
                naam = p.naam,
                emoji = p.soort.emoji,
                soort = p.soort,
                winkel = p.links.firstNotNullOfOrNull { Wensen.winkel(it) },
                links = p.links,
                hartjes = p.hartjes,
                beschrijving = p.beschrijving,
                prijsCent = p.prijsCent,
                updatedAt = nu,
            )
        }
        return if (nieuw.isEmpty()) d else d.copy(lijst = nieuw + d.lijst)
    }
}
