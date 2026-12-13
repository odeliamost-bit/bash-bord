package nl.odelia.dashboard.ui

import nl.odelia.dashboard.logica.InstellingenData
import androidx.compose.ui.graphics.ImageBitmap
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import nl.odelia.dashboard.logica.CyclusData
import nl.odelia.dashboard.logica.AdviesData
import nl.odelia.dashboard.logica.DagSoort
import nl.odelia.dashboard.logica.GeldData
import nl.odelia.dashboard.logica.KlokStaat
import nl.odelia.dashboard.logica.LerenData
import nl.odelia.dashboard.logica.Onthoud
import nl.odelia.dashboard.logica.Periode
import nl.odelia.dashboard.logica.Plek
import nl.odelia.dashboard.logica.ReceptenData
import nl.odelia.dashboard.logica.ReceptenStart
import nl.odelia.dashboard.logica.Weerbericht
import nl.odelia.dashboard.logica.WensenData

/** Alles wat de schermen laten zien. Komt uit de opslag op de telefoon. */
data class AppStaat(
    val klok: KlokStaat,
    val perioden: List<Periode> = emptyList(),
    val soorten: Map<LocalDate, DagSoort> = emptyMap(),
    val onthoud: List<Onthoud> = emptyList(),
    val zeilweer: ZeilweerStaat = ZeilweerStaat(),
    val leren: LerenData = LerenData(),
    val cyclus: CyclusData = CyclusData(),
    val wensen: WensenData = WensenData(),
    val geld: GeldData = GeldData(),
    val instellingen: InstellingenData = InstellingenData(),
    /** Foto bij een Onthoud-item: id → pad van het bestand op de telefoon. */
    val fotos: Map<String, String> = emptyMap(),
    val advies: AdviesData = AdviesData(),
    val recepten: ReceptenData = ReceptenData(ReceptenStart.recepten),
    val sync: SyncStaat = SyncStaat(),
    val beleggen: nl.odelia.dashboard.logica.BeleggenData = nl.odelia.dashboard.logica.BeleggenData(),
    /** Uurloon in centen (zelf ingevuld bij Geld). Alleen op dit apparaat, gaat nooit online. */
    val uurloonCent: Long? = null,
    /** Geld uit ING-meldingen: aan/uit, onthouden winkels en wat nog wacht. Alleen op dit apparaat. */
    val bank: nl.odelia.dashboard.logica.BankData = nl.odelia.dashboard.logica.BankData(),
    /** Heeft de app in de Android-instellingen toestemming om meldingen te lezen? */
    val bankToegang: Boolean = false,
    /** Logboek "laatst gebeurd". Alleen op dit apparaat. */
    val logboek: nl.odelia.dashboard.logica.LogboekData = nl.odelia.dashboard.logica.LogboekData(),
    /** Claude-kosten deze maand (zelf ingevuld) + limiet. Alleen op dit apparaat. */
    val apiKosten: nl.odelia.dashboard.logica.ApiKostenData = nl.odelia.dashboard.logica.ApiKostenData(),
) {
    val nu: LocalDateTime get() = klok.nu
}

/** Zeilweer: de gekozen plek, het laatst opgehaalde weer, en of de app nu bezig is. */
data class ZeilweerStaat(
    val plek: Plek? = null,
    val bericht: Weerbericht? = null,
    val plekken: List<Plek> = emptyList(),
    val bezig: Boolean = false,
    val fout: String? = null,
)

/** Sync tussen apparaten (Supabase). */
data class SyncStaat(
    /** Is Supabase ingesteld in deze versie van de app? (GitHub-geheimen, zie README) */
    val kan: Boolean = false,
    /** Ingelogd als … (`null` = niet ingelogd). */
    val email: String? = null,
    /** Code gestuurd naar dit adres; wacht op de code. */
    val codeVoor: String? = null,
    val bezig: Boolean = false,
    /** Realtime-verbinding open: wijzigingen van andere apparaten komen meteen binnen. */
    val live: Boolean = false,
    val laatste: LocalDateTime? = null,
    val bericht: String? = null,
    /** Ingelogd, maar nog geen geheime zin op dit apparaat: dan synct er niks. */
    val zinNodig: Boolean = false,
)

/** Alles wat de schermen kunnen laten gebeuren. Standaard doet alles niks (handig voor voorbeelden). */
interface AppActies {
    fun wisselKlok() {}
    fun zetDag(datum: LocalDate, soort: DagSoort, begin: LocalTime?, eind: LocalTime?) {}
    fun sluitVergeten(eind: LocalDateTime) {}

    /** Leest tekst voor. Geeft `false` als dat (nog) niet lukt. */
    fun voorlezen(tekst: String): Boolean = false

    /** Start inspreken; [klaar] krijgt de herkende tekst. Geeft `false` als inspreken niet kan. */
    fun inspreken(klaar: (String) -> Unit): Boolean = false

    fun bewaar(onthoud: Onthoud) {}
    fun verwijder(id: String) {}

    /** Open Gmail (of een andere mail-app) met een nieuwe mail. Verstuurt niks. */
    fun openMail(onderwerp: String, tekst: String): Boolean = false

    /** Open een https-link in Chrome of Google Maps (de app zelf gaat dan niet online). */
    fun openLink(link: String): Boolean = false

    /** Het icoontje van een app op de telefoon, of `null` als die app er niet op staat. */
    fun appIcoon(pakket: String): ImageBitmap? = null

    /** Open een andere app (bijv. een weer-app). Geeft `false` als dat niet lukt. */
    fun openApp(pakket: String): Boolean = false

    // Zeilweer. Deze gaan wél online: alleen aanroepen nadat Odelia "ja" heeft gezegd.
    fun haalZeilweer() {}
    fun zoekPlek(naam: String) {}
    fun kiesPlek(plek: Plek?) {}

    /** Leren aanpassen (bakjes, quiz, eigen kaarten). Wordt meteen op de telefoon bewaard. Gaat nooit online. */
    fun wijzigLeren(wat: (LerenData) -> LerenData) {}

    /** Cyclus aanpassen. Alleen op de telefoon (niet in de back-up), gaat nooit online. Zet ook het seintje opnieuw. */
    fun wijzigCyclus(wat: (CyclusData) -> CyclusData) {}

    /** Wensen aanpassen. Wordt meteen op de telefoon bewaard. Gaat nooit online. */
    fun wijzigWensen(wat: (WensenData) -> WensenData) {}
    /** Geld aanpassen (potjes, uitgaven, tags). Wordt meteen bewaard, en gesynct als Odelia is ingelogd. */
    fun wijzigGeld(wat: (GeldData) -> GeldData) {}

    /** Zet een vraag klaar in de Claude-app (bijv. vertalen). Verstuurt niks. Geeft `false` als dat niet lukt. */
    fun vraagClaude(tekst: String): Boolean = false

    /** Deel tekst met een andere app (bijv. Google Drive of Sheets). Geeft `false` als dat niet lukt. */
    fun deelTekst(titel: String, tekst: String): Boolean = false
    // Foto's bij Onthoud. Blijven op de telefoon (filesDir), gaan nooit online.
    /** Camera openen; [klaar] krijgt het pad van de bewaarde foto (of null). Geeft `false` als het niet kan. */
    fun maakFoto(klaar: (String?) -> Unit): Boolean = false
    /** Foto kiezen uit de galerij; [klaar] krijgt het pad van de kopie in de app (of null). */
    fun kiesFoto(klaar: (String?) -> Unit): Boolean = false
    /** Foto bij een Onthoud-item zetten, of weghalen met `null`. */
    fun zetFoto(id: String, pad: String?) {}
    /** Een foto die niet bewaard wordt (bv. na het kruisje) weer weggooien. */
    fun gooiFotoWeg(pad: String) {}
    /** Klein plaatje van een foto, of `null`. */
    fun laadFoto(pad: String): ImageBitmap? = null
    /** Eigen plantje op de welkomkaart, of `null` als ze er (nog) geen koos. Alleen op dit apparaat. */
    fun laadPlantje(): ImageBitmap? = null
    /** Foto uit [kiesFoto] als plantje bewaren, of weghalen met `null`. Daarna [klaar]. */
    fun zetPlantje(pad: String?, klaar: () -> Unit = {}) {}
    /** Advies aanpassen (⭐-favorieten). Wordt meteen op de telefoon bewaard (advies.json). Gaat nooit online. */
    fun wijzigAdvies(wat: (AdviesData) -> AdviesData) {}
    /** Recepten en ideeën aanpassen. Wordt meteen bewaard in recepten.json. */
    fun wijzigRecepten(wat: (ReceptenData) -> ReceptenData) {}
    /** Beleggen aanpassen. Alleen op de telefoon, gaat nooit online. */
    fun wijzigBeleggen(wat: (nl.odelia.dashboard.logica.BeleggenData) -> nl.odelia.dashboard.logica.BeleggenData) {}
    /** Koers van Ahold ophalen (Yahoo Finance). Gaat online: alleen na "ja". [klaar] krijgt een kort berichtje. */
    fun haalKoers(klaar: (String) -> Unit) {}

    /** Uurloon zetten (centen), of weghalen met `null`. Alleen op dit apparaat (uurloon.json), gaat nooit online. */
    fun zetUurloon(cent: Long?) {}

    // Geld uit ING-meldingen. Alles blijft op dit apparaat; alleen de boeking komt bij Geld.
    fun zetBankAan(aan: Boolean) {}
    /** Opent de Android-instellingen "Meldingen lezen". Geeft `false` als dat niet lukt. */
    fun openMeldingToegang(): Boolean = false
    /** Opnieuw kijken of de toestemming er is (na terugkomen uit de instellingen). */
    fun kijkBankToegang() {}
    /** Wachtende betaling boeken. [keuze] = potje (uitgave) of categorie (inkomen). De keuze wordt onthouden. */
    fun kiesBank(wachtId: String, keuze: String) {}
    fun gooiBankWeg(wachtId: String) {}
    fun vergeetBankRegel(regel: nl.odelia.dashboard.logica.BankRegel) {}
    fun wisBankNietHerkend() {}
    /**
     * Boeking aanpassen in "Alles wat er gebeurde": naam, potje, soort. [onthoud] = bij een 🔔-boeking ook de volgende keer zo,
     * en andere boekingen van dezelfde winkel meteen mee. [klaar] krijgt hoeveel andere boekingen mee veranderden (-1 = niet onthouden).
     */
    fun pasBoekingAan(boekingId: String, naam: String, potjeId: String, categorie: String, onthoud: Boolean, klaar: (Int) -> Unit) {}

    /** Instellingen aanpassen. Wordt meteen bewaard (alleen op het apparaat) en zet de meldingen opnieuw. */
    fun wijzigInstellingen(wat: (InstellingenData) -> InstellingenData) {}

    // Back-up en Kompas. Odelia kiest zelf waar het bestand komt; de app gaat niet online.
    /** Back-up maken (.zip). [klaar] krijgt een kort berichtje. Geeft `false` als het niet kan. */
    fun maakBackup(klaar: (String) -> Unit): Boolean = false
    /** Back-up terugzetten. Vervangt alles; daarna start de app opnieuw. */
    fun zetBackupTerug(klaar: (String) -> Unit): Boolean = false
    /** Taken, ideeën en wensen uit een Kompas-back-up (.json) inlezen. */
    fun leesKompas(klaar: (String) -> Unit): Boolean = false

    // Sync tussen apparaten. Inloggen met een code per e-mail, geen wachtwoord.
    fun vraagSyncCode(email: String) {}
    fun logInSync(code: String) {}
    fun nieuweSyncMail() {}
    fun logUitSync() {}
    fun syncNu() {}
    /** Geheime zin voor het versleutelen van de sync (wordt niet bewaard). */
    fun zetSyncZin(zin: String) {}
    /** Vraag Android om de plek (voor de poort-check). [klaar] krijgt true als het mag. */
    fun vraagLocatie(klaar: (Boolean) -> Unit): Boolean = false
    /** Nieuwskoppen van de NOS ophalen (alleen na een tik). Lukt het niet: lege lijst. */
    suspend fun haalNieuws(): List<nl.odelia.dashboard.logica.Nieuws.Kop> = emptyList()
    fun wijzigApiKosten(wat: (nl.odelia.dashboard.logica.ApiKostenData) -> nl.odelia.dashboard.logica.ApiKostenData) {}
}

/** Opdracht van buitenaf: een melding, widget of andere app opent een bepaald scherm. */
data class Opdracht(val scherm: String, val tekst: String? = null)
