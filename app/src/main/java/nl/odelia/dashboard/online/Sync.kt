package nl.odelia.dashboard.online

import android.content.Context
import android.util.AtomicFile
import java.io.File
import java.time.Instant
import java.time.LocalDateTime
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import nl.odelia.dashboard.BuildConfig
import nl.odelia.dashboard.Acties
import nl.odelia.dashboard.data.AdviesOpslag
import nl.odelia.dashboard.data.Bestanden
import nl.odelia.dashboard.data.PlekOpslag
import nl.odelia.dashboard.data.SyncSleutel
import nl.odelia.dashboard.data.GeldOpslag
import nl.odelia.dashboard.data.LerenOpslag
import nl.odelia.dashboard.data.Opslag
import nl.odelia.dashboard.data.ReceptenOpslag
import nl.odelia.dashboard.logica.InstellingenJson
import nl.odelia.dashboard.logica.WensenJson
import nl.odelia.dashboard.logica.LoginLink
import nl.odelia.dashboard.logica.OpenWensen
import nl.odelia.dashboard.logica.WensenData
import nl.odelia.dashboard.data.JsonOpslag
import nl.odelia.dashboard.logica.SyncRegels
import nl.odelia.dashboard.logica.SyncRegels.Stand
import nl.odelia.dashboard.logica.SyncRegels.Stap
import nl.odelia.dashboard.logica.Versleutel
import nl.odelia.dashboard.ui.SyncStaat
import org.json.JSONObject

/**
 * Sync tussen telefoon, tablet en laptop via Odelia's eigen Supabase.
 *
 * - Alles blijft ook op het apparaat; de app werkt dus zonder internet.
 * - Alleen na inloggen, en alleen de onderdelen uit [SyncRegels.ONLINE]
 *   (nu: Geld, Onthoud/Mensen, Wensen, Leren, Recepten, Instellingen, Advies, Zeilweer-plek; foto's nog niet).
 * - Alles gaat **versleuteld** online, met een sleutel uit Odelia's geheime zin ([Versleutel]).
 *   Zonder geheime zin op dit apparaat synct er niks.
 * - Eigen wijziging: meteen versturen. Wijziging van een ander apparaat: meteen ophalen (realtime).
 * - De inlog en de sync-stand staan in `noBackupFilesDir`, niet in de Google-back-up.
 */
object Sync {
    /** Eén onderdeel. [na] = na het overnemen van een ander apparaat (bijv. meldingen opnieuw zetten). */
    private class Deel(val tekst: suspend () -> String, val vervang: suspend (String) -> Unit, val na: suspend () -> Unit = {})

    private val werk = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val slot = Mutex()
    private val _staat = MutableStateFlow(SyncStaat())
    val staat: StateFlow<SyncStaat> = _staat.asStateFlow()

    private var supabase: Supabase? = null
    private lateinit var map: File
    @Volatile private var sessie: Supabase.Sessie? = null
    private lateinit var kluis: SyncSleutel
    @Volatile private var sleutel: ByteArray? = null
    private val delen = mutableMapOf<String, Deel>()
    private val standen = mutableMapOf<String, Stand>()
    private val wachtrij = mutableMapOf<String, Job>()
    private var logboek: (String) -> Unit = {}
    private lateinit var wensenOpslag: JsonOpslag<WensenData>
    private val lijstjeSlot = Mutex()

    @Volatile private var aan = false
    @Volatile private var generatie = 0
    private val verbinding = Any()
    private var sluit: (() -> Unit)? = null
    private var pogingen = 0

    @Synchronized
    fun start(context: Context) {
        if (::map.isInitialized) return
        val app = context.applicationContext
        map = app.noBackupFilesDir
        supabase = try {
            Supabase(BuildConfig.SUPABASE_URL.trimEnd('/'), BuildConfig.SUPABASE_ANON_KEY).takeIf { BuildConfig.SUPABASE_ANON_KEY.isNotBlank() }
        } catch (_: Exception) {
            null
        }
        sessie = leesSessie()
        kluis = SyncSleutel(map)
        sleutel = kluis.lees()
        standen.putAll(leesStanden())

        // Volgorde = volgorde van bijwerken. Instellingen als laatste (nieuw in Supabase, zie README).
        val geld = GeldOpslag.van(app)
        delen["geld"] = Deel(geld::alsTekst, geld::vervang)
        geld.naWijziging = { lokaalVeranderd("geld") }

        // Onthoud. Mensen komt hier ook uit (geen eigen bestand). Foto's gaan (nog) niet mee.
        val opslag = Opslag.van(app)
        delen["onthoud"] = Deel(opslag::onthoudAlsTekst, opslag::vervangOnthoud, na = { Acties.naWijziging(app) })
        opslag.naOnthoud = { lokaalVeranderd("onthoud") }

        val wensen = Bestanden.wensen(app)
        wensenOpslag = wensen
        delen["wensen"] = Deel(wensen::alsTekst, { t -> JSONObject(t); wensen.vervang { WensenJson.lees(t) } })
        wensen.naWijziging = { lokaalVeranderd("wensen") }

        val leren = LerenOpslag.van(app)
        delen["leren"] = Deel(leren::alsTekst, leren::vervang)
        leren.naWijziging = { lokaalVeranderd("leren") }

        val recepten = ReceptenOpslag.van(app)
        delen["recepten"] = Deel(recepten::alsTekst, recepten::vervang)
        recepten.naWijziging = { lokaalVeranderd("recepten") }

        // Instellingen: grote tekst en tegels blijven per apparaat.
        val instellingen = Bestanden.instellingen(app)
        delen["instellingen"] = Deel(
            tekst = { InstellingenJson.schrijfGedeeld(instellingen.nu()) },
            vervang = { t -> instellingen.vervang { hier -> InstellingenJson.neemGedeeld(hier, t) } },
            na = { Acties.naWijziging(app) },
        )
        instellingen.naWijziging = { lokaalVeranderd("instellingen") }

        val advies = AdviesOpslag.van(app)
        delen["advies"] = Deel(advies::alsTekst, advies::vervang)
        advies.naWijziging = { lokaalVeranderd("advies") }

        delen["weer"] = Deel({ PlekOpslag.alsTekst(app) }, { t -> PlekOpslag.vervang(app, t) })
        PlekOpslag.naWijziging = { lokaalVeranderd("weer") }

        logboek = { t -> Bestanden.log(app, "☁️", t) }
        _staat.value = SyncStaat(kan = supabase != null, email = sessie?.email, zinNodig = sessie != null && sleutel == null, lijstje = lijstjeAan())
    }

    /** App komt in beeld: alles bijwerken en de realtime-verbinding openen. */
    fun aan() {
        aan = true
        if (sessie != null) werk.launch {
            allesBijwerken()
            verbind()
        }
    }

    /** App uit beeld: verbinding dicht (scheelt batterij). Bij openen wordt alles weer bijgewerkt. */
    fun uit() {
        aan = false
        verbreek()
    }

    // ---------- Inloggen ----------

    fun vraagCode(email: String) = bezig {
        val schoon = email.trim().lowercase()
        supabase!!.vraagCode(schoon)
        _staat.update { it.copy(codeVoor = schoon, bericht = "📬 Mail gestuurd naar $schoon") }
    }

    fun logIn(code: String) = bezig {
        val email = _staat.value.codeVoor ?: return@bezig
        ingelogd(supabase!!.logIn(email, code.filter(Char::isDigit)))
    }

    /** ↩️ Terug naar het e-mailvakje, om een nieuwe mail te vragen. */
    fun nieuweMail() {
        _staat.update { it.copy(codeVoor = null, bericht = null) }
    }

    /** Tik op de link in de mail opende de app (bashbord://login#…). [deel] = alles na de # of ?. */
    fun logInMetLink(deel: String?) = bezig {
        when (val u = LoginLink.lees(deel)) {
            is LoginLink.Uitkomst.Fout -> _staat.update { it.copy(codeVoor = null, bericht = u.bericht) }
            is LoginLink.Uitkomst.Ok -> {
                val nieuw = supabase!!.logInMetLink(u.ververs)
                val email = nieuw.email.lowercase()
                // Alleen het adres dat hier gevraagd is, en niet stiekem een ander account dan waar je al op zit.
                val gevraagd = _staat.value.codeVoor
                val huidig = sessie?.email?.lowercase()
                if ((gevraagd != null && email != gevraagd) || (huidig != null && email != huidig)) {
                    _staat.update { it.copy(bericht = "😕 Deze link hoort bij een ander e-mailadres.") }
                    return@bezig
                }
                ingelogd(nieuw)
            }
        }
    }

    private suspend fun ingelogd(nieuw: Supabase.Sessie) {
        sessie = nieuw
        bewaarSessie(nieuw)
        _staat.update { it.copy(email = nieuw.email, codeVoor = null, bericht = "✅ Ingelogd", zinNodig = sleutel == null) }
        if (aan) {
            allesBijwerken()
            verbind()
        }
    }

    /** Geheime zin ingetypt: sleutel maken en bewaren (de zin zelf niet), dan alles bijwerken. */
    fun zetZin(zin: String) = bezig {
        val s = sessie ?: return@bezig
        if (!Versleutel.zinOk(zin)) {
            _staat.update { it.copy(bericht = "🔐 Kies minstens 8 tekens.") }
            return@bezig
        }
        val nieuw = Versleutel.sleutel(zin, s.id)
        kluis.bewaar(nieuw)
        sleutel = nieuw
        _staat.update { it.copy(zinNodig = false, bericht = "🔒 Geheime zin ingesteld") }
        allesBijwerken()
        if (aan && !_staat.value.live) verbind()
    }

    fun logUit() = bezig {
        val oud = sessie ?: return@bezig
        // De open lijst voor Lijstje ook weghalen: uitgelogd kan de knop niet meer bediend worden.
        val open = lijstjeAan() && try {
            lijstjeSlot.withLock { supabase!!.wisOpenWensen(geldigeSessie()!!) }
            onthoudLijstje(false)
            false
        } catch (_: Exception) {
            true
        }
        verbreek()
        sessie = null
        File(map, SESSIE).delete()
        kluis.wis()
        sleutel = null
        slot.withLock {
            standen.clear()
            bewaarStanden()
        }
        _staat.value = SyncStaat(
            kan = true, lijstje = open,
            bericht = if (open) "👋 Uitgelogd. De open wensenlijst voor Lijstje kon ik niet weghalen: log later weer in en zet de knop uit."
            else "👋 Uitgelogd. Alles staat nog op dit apparaat.",
        )
        try {
            supabase!!.logUit(oud)
        } catch (_: Exception) {
        }
    }

    fun nu() = bezig {
        allesBijwerken()
        if (aan && !_staat.value.live) verbind()
    }

    private fun bezig(wat: suspend () -> Unit) {
        if (supabase == null) return
        werk.launch {
            _staat.update { it.copy(bezig = true, bericht = null) }
            try {
                wat()
            } catch (e: Exception) {
                _staat.update { it.copy(bericht = uitleg(e)) }
            } finally {
                _staat.update { it.copy(bezig = false) }
            }
        }
    }

    // ---------- Bijwerken ----------

    private fun lokaalVeranderd(naam: String) {
        werk.launch {
            slot.withLock {
                standen[naam] = (standen[naam] ?: Stand()).copy(vies = true, gewijzigd = Instant.now())
                bewaarStanden()
            }
            if (sessie == null) return@launch
            // Even wachten: bij snel tikken maar één keer versturen.
            synchronized(wachtrij) {
                wachtrij[naam]?.cancel()
                wachtrij[naam] = werk.launch {
                    delay(1_500)
                    probeer {
                        bijwerken(naam)
                        if (naam == "wensen") lijstjeBijwerken()
                    }
                }
            }
        }
    }

    private suspend fun allesBijwerken() = probeer {
        for (naam in delen.keys) bijwerken(naam)
        lijstjeBijwerken()
    }

    private suspend fun probeer(wat: suspend () -> Unit) {
        try {
            wat()
            _staat.update { it.copy(laatste = LocalDateTime.now(), bericht = null) }
        } catch (e: Exception) {
            _staat.update { it.copy(bericht = uitleg(e)) }
        }
    }

    private suspend fun bijwerken(naam: String) = slot.withLock {
        val sb = supabase ?: return@withLock
        val deel = delen[naam] ?: return@withLock
        val s = geldigeSessie() ?: return@withLock
        // Zonder sleutel niks versturen of ophalen: alles gaat versleuteld.
        val sl = sleutel ?: run {
            _staat.update { it.copy(zinNodig = true) }
            return@withLock
        }
        val online = sb.haal(s, naam)
        // Eerst kijken of onze zin past bij wat online staat. Zo overschrijft een verkeerde zin nooit iets.
        if (online != null) try {
            Versleutel.open(online.inhoud, sl)
        } catch (_: Versleutel.VerkeerdeZin) {
            _staat.update { it.copy(bericht = "🔐 Je geheime zin is anders dan op je andere apparaat. Log uit en typ dezelfde zin.") }
            return@withLock
        }
        val stand = standen[naam] ?: Stand()
        var stap = SyncRegels.kies(stand, online?.versie)
        // Staat er nog onversleutelde tekst online (van vóór nov 2026)? Dan versleuteld overschrijven.
        if (stap == Stap.Niks && online != null && !Versleutel.isDicht(online.inhoud)) stap = Stap.Verstuur
        when (stap) {
            Stap.Niks -> return@withLock
            Stap.Neem -> {
                online!!
                val tekst = Versleutel.open(online.inhoud, sl)
                // Kan het gelezen worden? Anders niks overschrijven.
                JSONObject(tekst)
                // De eerste keer: wat hier stond als reserve bewaren.
                if (stand.versie == null) {
                    val reserve = File(map, "reserve-$naam.json")
                    if (!reserve.exists()) reserve.writeText(deel.tekst())
                }
                deel.vervang(tekst)
                standen[naam] = Stand(versie = online.versie)
                logboek("Opgehaald: $naam")
                // Stond het er nog onversleuteld (van vóór nov 2026)? Meteen versleuteld terugzetten.
                if (!Versleutel.isDicht(online.inhoud)) standen[naam] = Stand(versie = sb.zet(s, naam, Versleutel.dicht(tekst, sl)).versie)
                try {
                    deel.na()
                } catch (_: Exception) {
                }
            }
            Stap.Verstuur -> {
                val rij = sb.zet(s, naam, Versleutel.dicht(deel.tekst(), sl))
                logboek("Verstuurd: $naam")
                standen[naam] = Stand(versie = rij.versie)
            }
        }
        bewaarStanden()
    }

    // ---------- Verlanglijstje voor Claude-project "Lijstje" ----------

    // De knop staat aan als er online een leesbare kopie staat. Zo zeggen telefoon en tablet altijd hetzelfde.
    // Op het apparaat staat alleen de laatst bekende stand, plus een merk van wat er het laatst verstuurd is.

    private fun lijstjeAan() = lees(LIJSTJE)?.optBoolean("aan") == true

    private fun onthoudLijstje(aan: Boolean, merk: Int? = null) {
        schrijf(LIJSTJE, JSONObject().put("aan", aan).put("merk", merk))
        _staat.update { it.copy(lijstje = aan) }
    }

    /** Knop "Lijstje mag meelezen". Aan: een leesbare kopie van de wensen online. Uit: die kopie weer weg. */
    fun zetLijstje(aan: Boolean) = bezig {
        val s = geldigeSessie() ?: return@bezig
        lijstjeSlot.withLock {
            if (aan) {
                val tekst = OpenWensen.schrijf(wensenOpslag.nu())
                supabase!!.zetOpenWensen(s, tekst)
                onthoudLijstje(true, tekst.hashCode())
            } else {
                supabase!!.wisOpenWensen(s)
                onthoudLijstje(false)
            }
        }
        logboek(if (aan) "Lijstje mag je wensen lezen" else "Lijstje mag niet meer meelezen")
        if (aan) lijstjeBijwerken()
    }

    /** Postvakje leeghalen en de leesbare kopie bijwerken. Doet niks als de knop uit staat. */
    private suspend fun lijstjeBijwerken() = lijstjeSlot.withLock {
        val sb = supabase ?: return@withLock
        if (sleutel == null) return@withLock
        val s = geldigeSessie() ?: return@withLock
        if (!sb.heeftOpenWensen(s)) {
            if (lijstjeAan()) onthoudLijstje(false)
            return@withLock
        }
        if (!lijstjeAan()) onthoudLijstje(true)
        val post = OpenWensen.leesPost(sb.haalPostvak(s))
        if (post.isNotEmpty()) {
            wensenOpslag.vervang { OpenWensen.voegToe(it, post, System.currentTimeMillis()) }
            slot.withLock {
                standen["wensen"] = (standen["wensen"] ?: Stand()).copy(vies = true, gewijzigd = Instant.now())
                bewaarStanden()
            }
            bijwerken("wensen")
            // Pas weggooien als ze echt bij de wensen staan én in de sync. Anders blijven ze liggen voor de volgende keer.
            val hier = wensenOpslag.nu().lijst.map { it.id }.toSet()
            if (standen["wensen"]?.vies == false && post.all { it.id in hier }) {
                sb.leegPostvak(s, post.map { it.id })
                logboek("Van Lijstje: ${post.size} ${if (post.size == 1) "nieuwe wens" else "nieuwe wensen"}")
            }
        }
        val tekst = OpenWensen.schrijf(wensenOpslag.nu())
        if (lees(LIJSTJE)?.optString("merk") != tekst.hashCode().toString()) {
            sb.zetOpenWensen(s, tekst)
            onthoudLijstje(true, tekst.hashCode())
        }
    }

    /** De inlog, ververst als hij bijna verloopt. `null` = niet (meer) ingelogd. */
    private suspend fun geldigeSessie(): Supabase.Sessie? {
        val s = sessie ?: return null
        if (s.verloopt - System.currentTimeMillis() > 120_000) return s
        return try {
            supabase!!.ververs(s).also {
                sessie = it
                bewaarSessie(it)
            }
        } catch (e: Supabase.Fout) {
            if (e.code in 400..499) {
                sessie = null
                File(map, SESSIE).delete()
                _staat.value = SyncStaat(kan = true, bericht = "🔑 Log opnieuw in.", lijstje = lijstjeAan())
                null
            } else throw e
        }
    }

    // ---------- Realtime ----------

    private suspend fun verbind() {
        val s = try {
            geldigeSessie()
        } catch (_: Exception) {
            null
        }
        synchronized(verbinding) {
            verbreek()
            if (!aan) return
            val nr = generatie
            if (s == null) {
                opnieuw(nr)
            } else {
                sluit = luister(s, nr)
            }
        }
    }

    private fun luister(s: Supabase.Sessie, nr: Int) =
        supabase!!.luister(s, object : Supabase.Luisteraar {
            override fun open() {
                if (nr != generatie) return
                // Na een onderbreking kan er iets gemist zijn.
                if (pogingen > 0) werk.launch { allesBijwerken() }
                pogingen = 0
                _staat.update { it.copy(live = true) }
            }

            override fun wijziging(naam: String?) {
                if (nr != generatie) return
                werk.launch { if (naam != null && naam in delen) probeer {
                    bijwerken(naam)
                    if (naam == "wensen") lijstjeBijwerken()
                } else allesBijwerken() }
            }

            override fun dicht() {
                if (nr != generatie) return
                _staat.update { it.copy(live = false) }
                opnieuw(nr)
            }
        })

    /** Verbinding kwijt (geen internet, inlog verlopen …): over een tijdje opnieuw. */
    private fun opnieuw(nr: Int) {
        if (!aan || sessie == null) return
        val wacht = minOf(60_000L, 5_000L shl minOf(pogingen, 4))
        pogingen++
        werk.launch {
            delay(wacht)
            if (nr == generatie && aan) verbind()
        }
    }

    private fun verbreek() = synchronized(verbinding) {
        generatie++
        sluit?.invoke()
        sluit = null
        _staat.update { it.copy(live = false) }
    }

    // ---------- Bewaren op het apparaat ----------

    private fun bewaarSessie(s: Supabase.Sessie) = schrijf(
        SESSIE,
        JSONObject().put("email", s.email).put("id", s.id).put("toegang", s.toegang).put("ververs", s.ververs).put("verloopt", s.verloopt),
    )

    private fun leesSessie(): Supabase.Sessie? = lees(SESSIE)?.let {
        Supabase.Sessie(it.getString("email"), it.getString("id"), it.getString("toegang"), it.getString("ververs"), it.getLong("verloopt"))
    }

    private fun bewaarStanden() = schrijf(STANDEN, JSONObject().apply {
        for ((naam, s) in standen) put(naam, JSONObject().put("versie", s.versie?.toString()).put("vies", s.vies).put("gewijzigd", s.gewijzigd?.toString()))
    })

    private fun leesStanden(): Map<String, Stand> = lees(STANDEN)?.let { o ->
        o.keys().asSequence().associateWith { naam ->
            val s = o.getJSONObject(naam)
            Stand(
                versie = s.optString("versie").takeIf { it.isNotEmpty() }?.let(Instant::parse),
                vies = s.optBoolean("vies"),
                gewijzigd = s.optString("gewijzigd").takeIf { it.isNotEmpty() }?.let(Instant::parse),
            )
        }
    } ?: emptyMap()

    private fun lees(naam: String): JSONObject? = try {
        JSONObject(String(AtomicFile(File(map, naam)).readFully(), Charsets.UTF_8))
    } catch (_: Exception) {
        null
    }

    private fun schrijf(naam: String, o: JSONObject) {
        val bestand = AtomicFile(File(map, naam))
        val uit = try {
            bestand.startWrite()
        } catch (_: Exception) {
            return
        }
        try {
            uit.write(o.toString().toByteArray(Charsets.UTF_8))
            bestand.finishWrite(uit)
        } catch (_: Exception) {
            bestand.failWrite(uit)
        }
    }

    private fun uitleg(e: Exception): String = when {
        e is Supabase.Fout && e.code == 429 -> "⏳ Even wachten, probeer het over een minuut opnieuw."
        e is Supabase.Fout && e.code in listOf(400, 401, 403) && _staat.value.codeVoor != null -> "❌ Die code klopt niet of is verlopen."
        e is Supabase.Fout -> "⚠️ Supabase gaf een fout (${e.code})."
        else -> "📵 Geen verbinding. Alles staat veilig op dit apparaat; ik probeer het later opnieuw."
    }

    private const val SESSIE = "sync-inlog.json"
    private const val STANDEN = "sync-stand.json"
    private const val LIJSTJE = "lijstje-meelezen.json"
}
