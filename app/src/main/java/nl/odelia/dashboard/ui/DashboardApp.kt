package nl.odelia.dashboard.ui

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import nl.odelia.dashboard.ui.cyclus.CyclusScherm
import nl.odelia.dashboard.ui.geld.GeldBegin
import nl.odelia.dashboard.ui.geld.GeldScherm
import nl.odelia.dashboard.ui.advies.AdviesBegin
import nl.odelia.dashboard.ui.advies.AdviesScherm
import nl.odelia.dashboard.ui.later.KomtLaterScherm
import nl.odelia.dashboard.ui.instellingen.InstellingenScherm
import nl.odelia.dashboard.ui.leren.LerenBegin
import nl.odelia.dashboard.ui.leren.LerenTab
import nl.odelia.dashboard.ui.leren.LerenScherm
import nl.odelia.dashboard.ui.mail.MailBegin
import nl.odelia.dashboard.ui.mail.MailScherm
import nl.odelia.dashboard.ui.mensen.MensenBegin
import nl.odelia.dashboard.ui.mensen.MensenScherm
import nl.odelia.dashboard.ui.menu.Groep
import nl.odelia.dashboard.ui.leren.LerenTegel
import nl.odelia.dashboard.ui.leren.LerenTegelsScherm
import nl.odelia.dashboard.ui.leren.SimDeel
import nl.odelia.dashboard.ui.leren.SimulatorScherm
import nl.odelia.dashboard.ui.leren.ToetsenScherm
import nl.odelia.dashboard.ui.menu.GroepScherm
import nl.odelia.dashboard.ui.menu.Zijbalk
import nl.odelia.dashboard.ui.menu.ZijbalkRuimte
import nl.odelia.dashboard.ui.onderdelen.Tekst
import nl.odelia.dashboard.ui.onderdelen.klei
import nl.odelia.dashboard.ui.onthoud.OnthoudLijstScherm
import nl.odelia.dashboard.ui.onthoud.ToevoegenScherm
import nl.odelia.dashboard.ui.theme.Kleur
import nl.odelia.dashboard.ui.recepten.ReceptenScherm
import nl.odelia.dashboard.ui.thuis.Tab
import nl.odelia.dashboard.ui.thuis.ThuisScherm
import nl.odelia.dashboard.ui.weer.ZeilweerScherm
import nl.odelia.dashboard.ui.wensen.WensenBegin
import nl.odelia.dashboard.ui.wensen.WensenScherm
import nl.odelia.dashboard.ui.werk.UrenmailScherm

/** Welk scherm rechts van de zijbalk staat. */
sealed interface Scherm {
    data object Thuis : Scherm
    data class Toevoegen(
        val id: String? = null,
        val tekst: String = "",
        val inspreken: Boolean = false,
        val wie: String? = null,
        val groep: String? = null,
    ) : Scherm
    data class Lijst(val perPersoon: Boolean = false) : Scherm
    data object Urenmail : Scherm
    data object Logboek : Scherm
    data object Zeilweer : Scherm
    data class Leren(val begin: LerenBegin = LerenBegin()) : Scherm
    data object Cyclus : Scherm
    data class Wensen(val begin: WensenBegin = WensenBegin()) : Scherm
    data class Geld(val begin: GeldBegin = GeldBegin()) : Scherm
    data object Beleggen : Scherm
    data class Vertalen(val tekst: String = "", val inspreken: Boolean = false, val plak: Boolean = false) : Scherm
    data class Mensen(val begin: MensenBegin = MensenBegin()) : Scherm
    data class Mail(val begin: MailBegin = MailBegin()) : Scherm
    data class Advies(val begin: AdviesBegin = AdviesBegin()) : Scherm
    data class Recepten(val gekozen: String? = null) : Scherm
    /** [tab] = welk tabje eerst open staat (0 = Uiterlijk). */
    data class Instellingen(val tab: Int = 0) : Scherm
    data class Later(val plek: Plek) : Scherm
    data class GroepTegels(val groep: Groep) : Scherm
    data object LerenTegels : Scherm
    data object Toetsen : Scherm
    data class Simulator(val deel: SimDeel = SimDeel.Tekenen) : Scherm
}

/** De hele app: zijbalk links, het gekozen scherm rechts. */
@Composable
fun DashboardApp(
    staat: AppStaat,
    acties: AppActies,
    opdracht: Opdracht? = null,
    onOpdrachtGedaan: () -> Unit = {},
    beginScherm: Scherm = Scherm.Thuis,
    beginTab: Tab = Tab.Vandaag,
    beginMenuOpen: Boolean = false,
) {
    val stapel = remember { mutableStateListOf(beginScherm) }
    val scherm = stapel.last()
    var tab by remember { mutableStateOf(beginTab) }
    var menuOpen by remember { mutableStateOf(beginMenuOpen) }
    var melding by remember { mutableStateOf<Melding?>(null) }

    fun ga(naar: Scherm) {
        if (naar == Scherm.Thuis) {
            stapel.clear()
            stapel.add(Scherm.Thuis)
        } else {
            stapel.add(naar)
        }
    }

    fun terug() {
        if (stapel.size > 1) stapel.removeAt(stapel.lastIndex) else ga(Scherm.Thuis)
    }

    fun toon(tekst: String) {
        melding = Melding(tekst)
    }

    fun naarPlek(plek: Plek) {
        when (plek) {
            Plek.Thuis -> { ga(Scherm.Thuis); tab = Tab.Vandaag }
            Plek.Werk -> { ga(Scherm.Thuis); tab = Tab.Werk }
            Plek.Onthoud -> { ga(Scherm.Thuis); ga(Scherm.Lijst()) }
            Plek.Mensen -> { ga(Scherm.Thuis); ga(Scherm.Mensen()) }
            Plek.Mail -> { ga(Scherm.Thuis); ga(Scherm.Mail()) }
            Plek.Advies -> { ga(Scherm.Thuis); ga(Scherm.Advies()) }
            Plek.Vertalen -> { ga(Scherm.Thuis); ga(Scherm.Vertalen()) }
            Plek.Zeilweer -> { ga(Scherm.Thuis); ga(Scherm.Zeilweer) }
            Plek.Leren -> { ga(Scherm.Thuis); ga(Scherm.LerenTegels) }
            Plek.Cyclus -> { ga(Scherm.Thuis); ga(Scherm.Cyclus) }
            Plek.Wensen -> { ga(Scherm.Thuis); ga(Scherm.Wensen()) }
            Plek.Geld -> { ga(Scherm.Thuis); ga(Scherm.Geld()) }
            Plek.Beleggen -> { ga(Scherm.Thuis); ga(Scherm.Beleggen) }
            Plek.Recepten -> { ga(Scherm.Thuis); ga(Scherm.Recepten()) }
            Plek.Instellingen -> { ga(Scherm.Thuis); ga(Scherm.Instellingen()) }
            else -> { ga(Scherm.Thuis); ga(Scherm.Later(plek)) }
        }
    }

    /** Knop in de zijbalk: één plek = meteen erheen, meer plekken = tegelscherm. */
    fun naarGroep(groep: Groep) {
        val plekken = groep.zichtbaar(staat.instellingen.verborgenMenu)
        if (plekken.size == 1) naarPlek(plekken[0]) else { ga(Scherm.Thuis); ga(Scherm.GroepTegels(groep)) }
    }

    // Van buitenaf: melding, widget of een andere app die iets deelt.
    LaunchedEffect(opdracht) {
        val o = opdracht ?: return@LaunchedEffect
        menuOpen = false
        when (o.scherm) {
            "toevoegen" -> { ga(Scherm.Thuis); ga(Scherm.Toevoegen(tekst = o.tekst.orEmpty())) }
            "inspreken" -> { ga(Scherm.Thuis); ga(Scherm.Toevoegen(inspreken = true)) }
            "onthoud" -> naarPlek(Plek.Onthoud)
            "vertalen" -> { ga(Scherm.Thuis); ga(Scherm.Vertalen(tekst = o.tekst.orEmpty())) }
            "vertalen-plak" -> { ga(Scherm.Thuis); ga(Scherm.Vertalen(plak = true)) }
            "vertalen-spreek" -> { ga(Scherm.Thuis); ga(Scherm.Vertalen(inspreken = true)) }
            "urenmail" -> { ga(Scherm.Thuis); tab = Tab.Werk; ga(Scherm.Urenmail) }
            "werk" -> { ga(Scherm.Thuis); tab = Tab.Werk }
            "werk" -> naarPlek(Plek.Werk)
            "cyclus" -> naarPlek(Plek.Cyclus)
            "geld" -> naarPlek(Plek.Geld)
        }
        onOpdrachtGedaan()
    }

    // Vaste betalingen: ING-betalingen die elke maand terugkomen herkennen, en 🔁 Vanzelf-betalingen boeken.
    // Bij openen, als de dag wisselt en als er iets bij Geld verandert.
    val vandaagGeld = staat.nu.toLocalDate()
    LaunchedEffect(vandaagGeld, staat.geld) {
        val g = staat.geld
        if (nl.odelia.dashboard.logica.Vooruit.bijwerken(g, vandaagGeld) != g) {
            val herkend = nl.odelia.dashboard.logica.Vooruit.herkenVast(g, vandaagGeld)
            acties.wijzigGeld { nl.odelia.dashboard.logica.Vooruit.bijwerken(it, vandaagGeld) }
            herkend.firstOrNull()?.let { v ->
                toon("📅 Nieuwe vaste betaling: ${v.naam}, elke ${v.dag}e. Staat bij Geld → Potjes.")
            }
        }
    }

    // Terug-knop van de telefoon: eerst menu dicht, dan een scherm terug.
    BackHandler(enabled = menuOpen || scherm != Scherm.Thuis) {
        if (menuOpen) menuOpen = false else terug()
    }

    val gekozen = when (scherm) {
        Scherm.Thuis -> when (tab) {
            Tab.Vandaag -> Plek.Thuis
            Tab.Werk -> Plek.Werk
            Tab.Onthoud -> Plek.Onthoud
        }
        is Scherm.Toevoegen -> Plek.Onthoud
        is Scherm.Lijst -> if (scherm.perPersoon) Plek.Mensen else Plek.Onthoud
        Scherm.Urenmail, Scherm.Logboek -> Plek.Werk
        Scherm.Zeilweer -> Plek.Zeilweer
        is Scherm.Leren -> Plek.Leren
        Scherm.Cyclus -> Plek.Cyclus
        is Scherm.Wensen -> Plek.Wensen
        is Scherm.Geld -> Plek.Geld
        Scherm.Beleggen -> Plek.Beleggen
        is Scherm.Mensen -> Plek.Mensen
        is Scherm.Mail -> Plek.Mail
        is Scherm.Advies -> Plek.Advies
        is Scherm.Vertalen -> Plek.Vertalen
        is Scherm.Recepten -> Plek.Recepten
        is Scherm.Instellingen -> Plek.Instellingen
        is Scherm.Later -> scherm.plek
        is Scherm.GroepTegels -> scherm.groep.plekken.first()
        Scherm.LerenTegels, Scherm.Toetsen, is Scherm.Simulator -> Plek.Leren
    }.let(Groep::van)

    // Grote tekst (instelling): alle letters 20% groter.
    val dichtheid = LocalDensity.current
    val tekstSchaal = if (staat.instellingen.groteTekst) GROTE_TEKST else 1f
    CompositionLocalProvider(LocalDensity provides Density(dichtheid.density, dichtheid.fontScale * tekstSchaal)) {
    Box(Modifier.fillMaxSize().background(Kleur.Achtergrond)) {
        Box(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing)) {
            val inhoud = Modifier.padding(start = ZijbalkRuimte)
            when (scherm) {
                Scherm.Thuis -> ThuisScherm(
                    staat = staat,
                    acties = acties,
                    tab = tab,
                    onTab = { tab = it },
                    onVoorlezen = { tekst ->
                        if (!acties.voorlezen(tekst)) toon("Voorlezen lukt nog niet. Staat er een Nederlandse stem op je telefoon?")
                    },
                    onMelding = ::toon,
                    onGaNaar = ::ga,
                    onPlek = ::naarPlek,
                    modifier = inhoud,
                )
                is Scherm.Toevoegen -> ToevoegenScherm(
                    start = scherm,
                    staat = staat,
                    acties = acties,
                    onKlaar = ::terug,
                    onMelding = ::toon,
                    modifier = inhoud,
                )
                is Scherm.Lijst -> OnthoudLijstScherm(
                    perPersoon = scherm.perPersoon,
                    staat = staat,
                    acties = acties,
                    onTerug = ::terug,
                    onGaNaar = ::ga,
                    onMelding = ::toon,
                    modifier = inhoud,
                )
                Scherm.Logboek -> nl.odelia.dashboard.ui.werk.LogboekScherm(staat, acties, onTerug = ::terug, modifier = inhoud)
                Scherm.Urenmail -> UrenmailScherm(
                    staat = staat,
                    acties = acties,
                    onTerug = ::terug,
                    onNaarWerk = { naarPlek(Plek.Werk) },
                    onMelding = ::toon,
                    modifier = inhoud,
                )
                Scherm.Zeilweer -> ZeilweerScherm(staat, acties, onTerug = ::terug, modifier = inhoud)
                is Scherm.Leren -> LerenScherm(staat, acties, onTerug = ::terug, onMelding = ::toon, modifier = inhoud, begin = scherm.begin)
                Scherm.Cyclus -> CyclusScherm(staat, acties, onTerug = ::terug, onMelding = ::toon, modifier = inhoud)
                is Scherm.Wensen -> WensenScherm(staat, acties, onTerug = ::terug, onMelding = ::toon, modifier = inhoud, begin = scherm.begin)
                is Scherm.Vertalen -> nl.odelia.dashboard.ui.vertalen.VertalenScherm(scherm, acties, onTerug = ::terug, onMelding = ::toon, modifier = inhoud)
                Scherm.Beleggen -> nl.odelia.dashboard.ui.beleggen.BeleggenScherm(staat, acties, onTerug = ::terug, onMelding = ::toon, modifier = inhoud)
                is Scherm.Geld -> GeldScherm(staat, acties, onTerug = ::terug, onMelding = ::toon, modifier = inhoud, begin = scherm.begin)
                is Scherm.Mensen -> MensenScherm(staat, acties, onTerug = ::terug, onGaNaar = ::ga, onMelding = ::toon, modifier = inhoud, begin = scherm.begin)
                is Scherm.Mail -> MailScherm(staat, acties, onTerug = ::terug, onMelding = ::toon, modifier = inhoud, begin = scherm.begin)
                is Scherm.Advies -> AdviesScherm(staat, acties, onTerug = ::terug, onMelding = ::toon, modifier = inhoud, begin = scherm.begin)
                is Scherm.Recepten -> ReceptenScherm(staat, acties, onTerug = ::terug, onMelding = ::toon, modifier = inhoud, begin = scherm.gekozen)
                is Scherm.Instellingen -> InstellingenScherm(staat, acties, onTerug = ::terug, onMelding = ::toon, modifier = inhoud, begin = scherm.tab)
                is Scherm.Later -> KomtLaterScherm(scherm.plek, onTerug = ::terug, modifier = inhoud)
                Scherm.LerenTegels -> LerenTegelsScherm(
                    onTerug = ::terug,
                    onKies = { t ->
                        when (t) {
                            LerenTegel.Simulator -> ga(Scherm.Simulator())
                            LerenTegel.Formules -> ga(Scherm.Simulator(SimDeel.Formules))
                            LerenTegel.Kaarten -> ga(Scherm.Leren(LerenBegin(tab = LerenTab.Kaarten)))
                            LerenTegel.Quiz -> ga(Scherm.Leren(LerenBegin(tab = LerenTab.Quiz)))
                            LerenTegel.Maken -> ga(Scherm.Leren(LerenBegin(tab = LerenTab.Maken)))
                            LerenTegel.Overzicht -> ga(Scherm.Leren(LerenBegin(tab = LerenTab.Overzicht)))
                            LerenTegel.Toetsen -> ga(Scherm.Toetsen)
                            LerenTegel.Tutor -> toon("De tutor kan pas met een eigen server voor de sleutel.")
                        }
                    },
                    modifier = inhoud,
                )
                Scherm.Toetsen -> ToetsenScherm(
                    leren = staat.leren,
                    vandaag = staat.nu.toLocalDate(),
                    onWijzig = acties::wijzigLeren,
                    onTerug = ::terug,
                    modifier = inhoud,
                )
                is Scherm.Simulator -> SimulatorScherm(
                    begin = scherm.deel,
                    onTerug = ::terug,
                    onVoorlezen = { tekst -> if (!acties.voorlezen(tekst)) toon("Voorlezen lukt nog niet. Staat er een Nederlandse stem op je telefoon?") },
                    modifier = inhoud,
                )
                is Scherm.GroepTegels -> GroepScherm(
                    groep = scherm.groep,
                    verborgen = staat.instellingen.verborgenMenu,
                    onTerug = ::terug,
                    onPlek = ::naarPlek,
                    modifier = inhoud,
                )
            }

            // Waas achter het open menu: tik = menu dicht
            if (menuOpen) {
                Box(
                    Modifier
                        .fillMaxSize()
                        .background(Color(0x593A3046))
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClickLabel = "Menu sluiten",
                        ) { menuOpen = false },
                )
            }

            Zijbalk(
                open = menuOpen,
                gekozen = gekozen,
                verborgen = staat.instellingen.verborgenMenu,
                onWissel = { menuOpen = !menuOpen },
                onKies = { groep ->
                    // Tik op een icoontje = meteen daarheen. Uitschuiven alleen met de bovenste knop.
                    naarGroep(groep)
                    menuOpen = false
                },
                modifier = Modifier.padding(12.dp),
            )

            melding?.let { m ->
                MeldingBalk(
                    melding = m,
                    onWeg = { if (melding === m) melding = null },
                    modifier = Modifier.align(Alignment.BottomCenter),
                )
            }
        }
    }
    }
}

private const val GROTE_TEKST = 1.2f

/** Kort berichtje onderin. Elk berichtje is nieuw, ook als de tekst hetzelfde is. */
private class Melding(val tekst: String)

@Composable
private fun MeldingBalk(melding: Melding, onWeg: () -> Unit, modifier: Modifier) {
    LaunchedEffect(melding) {
        delay(3000)
        onWeg()
    }
    Row(
        modifier
            .padding(start = ZijbalkRuimte + 8.dp, end = 16.dp, bottom = 20.dp)
            .klei(Kleur.Kaart, CircleShape, Kleur.KaartSchaduw, hoogte = 14.dp)
            .padding(horizontal = 18.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Box(Modifier.size(12.dp).background(Kleur.Koraal, CircleShape))
        Tekst(melding.tekst, 16.sp, dikte = FontWeight.ExtraBold)
    }
}
