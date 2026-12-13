package nl.odelia.dashboard.ui.geld

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import nl.odelia.dashboard.logica.BoekSoort
import nl.odelia.dashboard.logica.Geld
import nl.odelia.dashboard.logica.GeldBoek
import nl.odelia.dashboard.logica.GeldData
import nl.odelia.dashboard.logica.Potje
import nl.odelia.dashboard.ui.AppActies
import nl.odelia.dashboard.ui.AppStaat
import nl.odelia.dashboard.ui.onderdelen.Icoon
import nl.odelia.dashboard.ui.onderdelen.Icoontjes
import nl.odelia.dashboard.ui.onderdelen.Tekst
import nl.odelia.dashboard.ui.onderdelen.TerugBalk
import nl.odelia.dashboard.ui.onderdelen.bol
import nl.odelia.dashboard.ui.onderdelen.glans
import nl.odelia.dashboard.ui.onderdelen.hoekVerloop
import nl.odelia.dashboard.ui.onderdelen.klei
import nl.odelia.dashboard.ui.onderdelen.rondVerloop
import nl.odelia.dashboard.ui.theme.Kleur

/** De tabjes van Geld. Op een breed scherm (tablet) staan Overzicht en Potjes naast elkaar, dan is er geen Potjes-tab. */
enum class GeldTab(val emoji: String, val label: String) {
    Overzicht("🍩", "Overzicht"),
    Potjes("🫙", "Potjes"),
    Grafiek("📊", "Grafiek"),
}

/** Hoe het scherm opent (ontwerp: Geld, GeldUitgaven, GeldGekocht, GeldKalender, GeldVerdelen). */
data class GeldBegin(
    val tab: GeldTab = GeldTab.Overzicht,
    val invoer: Boolean = false,
    val kalender: Boolean = false,
    val verdelen: Boolean = false,
    val overboeken: Boolean = false,
)

/** Vanaf deze breedte staan de ring en de potjes naast elkaar (tablet). */
private val Breed = 720.dp

/**
 * Geld (dec 2026, naar Odelia's voorbeeld-filmpje): 3 tabjes Overzicht (ring), Potjes (lijst) en Grafiek,
 * met één grote ➕ rechtsonder. Op de tablet: ring en potjes naast elkaar.
 * Potjes zijn enveloppen in de app. De app maakt nooit echt geld over; bij een echte rekening
 * (ING-spaarrekening, Giro-rekening) komt alleen een geheugensteuntje. Gaat alleen online na
 * inloggen bij de sync (☁️-kaart), naar Odelia's eigen Supabase.
 */
@Composable
fun GeldScherm(
    staat: AppStaat,
    acties: AppActies,
    onTerug: () -> Unit,
    onMelding: (String) -> Unit,
    modifier: Modifier = Modifier,
    begin: GeldBegin = GeldBegin(),
) {
    val data = staat.geld
    val vandaag = staat.nu.toLocalDate()
    var tab by remember { mutableStateOf(if (begin.verdelen) GeldTab.Potjes else begin.tab) }
    var invoerOpen by remember { mutableStateOf(begin.invoer) }
    var verdelenOpen by remember { mutableStateOf(begin.verdelen) }
    var logboekOpen by remember { mutableStateOf(false) }
    var invoerSoort by remember { mutableStateOf(BoekSoort.Uit) }
    var bewerk by remember { mutableStateOf<Potje?>(null) }
    var nieuwPotje by remember { mutableStateOf(false) }
    // Welk potje bovenaan gekozen is (null = alle potjes). Geldt voor het totaal en de ring.
    var kijkPotje by remember { mutableStateOf<String?>(null) }
    var potjeKiezen by remember { mutableStateOf(false) }
    var totaalAanpassen by remember { mutableStateOf(false) }
    var overboekOpen by remember { mutableStateOf(begin.overboeken) }

    fun lees(tekst: String) {
        if (!acties.voorlezen(tekst)) onMelding("Voorlezen lukt nog niet. Staat er een Nederlandse stem op je telefoon?")
    }

    val scroll = rememberScrollState()
    val scope = rememberCoroutineScope()
    val gekozen = data.potje(kijkPotje)

    BoxWithConstraints(modifier.fillMaxSize()) {
        val breed = maxWidth >= Breed
        val tabs = if (breed) listOf(GeldTab.Overzicht, GeldTab.Grafiek) else GeldTab.entries.toList()
        val tabNu = if (tab in tabs) tab else GeldTab.Overzicht

        // Slim terug (gewenst door Odelia, 7 dec 2026): eerst wat open staat dicht, dan naar het eerste tabje, dan pas naar Thuis.
        // Geldt voor de ← bovenaan én de terug-knop/veeg van de telefoon. Vensters sluiten zelf al bij terug.
        val ietsOpen = invoerOpen || verdelenOpen || logboekOpen || tabNu != GeldTab.Overzicht
        fun terugSlim() {
            when {
                invoerOpen -> invoerOpen = false
                verdelenOpen -> verdelenOpen = false
                logboekOpen -> logboekOpen = false
                tabNu != GeldTab.Overzicht -> tab = GeldTab.Overzicht
                else -> onTerug()
            }
            scope.launch { scroll.animateScrollTo(0) }
        }
        BackHandler(enabled = ietsOpen) { terugSlim() }

        Box(Modifier.fillMaxSize().verticalScroll(scroll), contentAlignment = Alignment.TopCenter) {
            Column(
                Modifier
                    .widthIn(max = if (breed) 1240.dp else 560.dp)
                    .fillMaxWidth()
                    .padding(start = 8.dp, end = 16.dp, top = 24.dp, bottom = 120.dp),
                verticalArrangement = Arrangement.spacedBy(18.dp),
            ) {
                val kop: @Composable () -> Unit = {
                    TotaalKaart(
                        cent = gekozen?.let { data.saldo(it.id) } ?: data.totaal,
                        wie = gekozen?.let { "${it.emoji} ${it.naam}" } ?: "Alle potjes",
                        onKiesPotje = { potjeKiezen = true },
                        onPotlood = { if (gekozen != null) bewerk = gekozen else totaalAanpassen = true },
                        modifier = if (breed) Modifier.widthIn(max = 400.dp) else Modifier.fillMaxWidth(),
                    )
                }
                val tabjes: @Composable (Modifier) -> Unit = { m -> GeldTabjes(tabs, tabNu, { tab = it }, m) }
                if (breed) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                        // Vaste breedte: de titel in TerugBalk neemt anders alle ruimte
                        Box(Modifier.width(170.dp)) { TerugBalk("Geld", ::terugSlim) }
                        Box(Modifier.weight(1f)) { kop() }
                        tabjes(Modifier.widthIn(max = 360.dp))
                    }
                } else {
                    TerugBalk("Geld", ::terugSlim)
                    kop()
                    tabjes(Modifier)
                }

                BankWachtKaart(staat, acties, onMelding)
                // Sync-kaart alleen als er iets te doen is (inloggen, geheime zin, of een bericht). Anders staat hij bij Instellingen.
                if (staat.sync.email == null || staat.sync.zinNodig || staat.sync.bericht != null) SyncKaart(staat.sync, acties)

                if (invoerOpen) {
                    key(invoerSoort) {
                        InvoerPaneel(
                            data = data,
                            vandaag = vandaag,
                            beginSoort = invoerSoort,
                            beginKalender = begin.kalender,
                            acties = acties,
                            onMelding = onMelding,
                            onKlaar = { soort ->
                                invoerOpen = false
                                if (soort == BoekSoort.Uit && !breed) tab = GeldTab.Overzicht
                            },
                        )
                    }
                }

                val potjesDeel: @Composable ColumnScope.() -> Unit = {
                    ActieKnopjes(
                        verdelenOpen = verdelenOpen,
                        logboekOpen = logboekOpen,
                        onOverboeken = { overboekOpen = true },
                        onVerdelen = { verdelenOpen = !verdelenOpen },
                        onLogboek = { logboekOpen = !logboekOpen },
                    )
                    if (verdelenOpen) VerdeelPaneel(data, vandaag, acties, onMelding, ::lees, onKlaar = { })
                    if (logboekOpen) OverzichtPaneel(data, staat.bank, vandaag, acties, onMelding)
                    PotjesLijst(data, twee = breed, onKies = { bewerk = it }, onNieuw = { nieuwPotje = true })
                    VasteLastenKaart(data, vandaag, acties)
                    BankKaart(staat, acties, onMelding)
                }

                when {
                    tabNu == GeldTab.Grafiek -> GrafiekPaneel(data, vandaag, staat, acties)
                    breed -> Row(horizontalArrangement = Arrangement.spacedBy(20.dp), verticalAlignment = Alignment.Top) {
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(18.dp)) {
                            RingPaneel(data, staat.bank, vandaag, kijkPotje, acties, onMelding, ::lees)
                        }
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(18.dp), content = potjesDeel)
                    }
                    tabNu == GeldTab.Potjes -> Column(verticalArrangement = Arrangement.spacedBy(18.dp), content = potjesDeel)
                    else -> RingPaneel(data, staat.bank, vandaag, kijkPotje, acties, onMelding, ::lees)
                }
            }
        }

        PlusKnop(
            Modifier.align(Alignment.BottomEnd).padding(end = 22.dp, bottom = 26.dp),
            open = invoerOpen,
        ) {
            if (invoerOpen) {
                invoerOpen = false
            } else {
                invoerSoort = BoekSoort.Uit
                invoerOpen = true
                scope.launch { scroll.animateScrollTo(0) }
            }
        }
    }

    if (potjeKiezen) {
        PotjeKeuzeVenster(data, kijkPotje, onKies = { kijkPotje = it; potjeKiezen = false }, onSluit = { potjeKiezen = false })
    }
    if (overboekOpen) {
        OverboekVenster(data, vandaag, acties, onMelding, onSluit = { overboekOpen = false })
    }
    if (totaalAanpassen) {
        TotaalVenster(data, acties, onMelding, onSluit = { totaalAanpassen = false })
    }

    val p = bewerk
    if (p != null || nieuwPotje) {
        PotjeVenster(
            potje = p,
            data = data,
            onBewaar = { nieuw, saldo ->
                acties.wijzigGeld { d ->
                    val met = GeldBoek.zetPotje(d, nieuw)
                    if (saldo != null) GeldBoek.zetSaldo(met, nieuw.id, saldo) else met
                }
                bewerk = null
                nieuwPotje = false
                onMelding("Potje bewaard")
            },
            onWeg = { id ->
                acties.wijzigGeld { GeldBoek.haalPotjeWeg(it, id) }
                if (kijkPotje == id) kijkPotje = null
                bewerk = null
                onMelding("Potje weggehaald")
            },
            onSluit = {
                bewerk = null
                nieuwPotje = false
            },
        )
    }
}

/** Groene kaart bovenaan: 💰 Totaal (of één potje) met het bedrag, ✏️ om aan te passen, en "Alle potjes ▾" om te kiezen. */
@Composable
private fun TotaalKaart(cent: Long, wie: String, onKiesPotje: () -> Unit, onPotlood: () -> Unit, modifier: Modifier) {
    val vorm = RoundedCornerShape(30.dp)
    Column(
        modifier
            .klei(hoekVerloop(GroenLicht, Groen), vorm, Color(0xFF5A966E), hoogte = 14.dp)
            .bol(vorm, licht = 0.35f, donker = 0.12f)
            .padding(start = 18.dp, end = 12.dp, top = 14.dp, bottom = 14.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Tekst("💰", 38.sp)
            Column(Modifier.weight(1f)) {
                Tekst("Totaal", 16.sp, dikte = FontWeight.ExtraBold, kleur = Color.White.copy(alpha = 0.95f), eenRegel = true)
                Tekst(Geld.bedrag(cent), 28.sp, kleur = Color.White, eenRegel = true)
            }
            Box(
                Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.3f))
                    .clickable(onClickLabel = "Bedrag aanpassen", onClick = onPotlood)
                    .semantics { contentDescription = "Bedrag aanpassen" },
                contentAlignment = Alignment.Center,
            ) { Tekst("✏️", 20.sp) }
        }
        // Pilletje om één potje te kiezen, zoals "Totaal ▾" in het voorbeeld
        Box(
            Modifier
                .heightIn(min = 40.dp)
                .clip(CircleShape)
                .background(Color.White.copy(alpha = 0.3f))
                .clickable(onClickLabel = "Kies een potje", onClick = onKiesPotje)
                .padding(horizontal = 14.dp, vertical = 8.dp),
            contentAlignment = Alignment.CenterStart,
        ) { Tekst("$wie ▾", 15.sp, dikte = FontWeight.ExtraBold, kleur = Color.White, eenRegel = true) }
    }
}

/** Drie kleine knopjes op één rij: 🔁 Overboeken, 🔀 Verdelen, 🕒 Logboek. Plaatje boven de tekst, zodat het ook op een smalle telefoon past. */
@Composable
private fun ActieKnopjes(
    verdelenOpen: Boolean,
    logboekOpen: Boolean,
    onOverboeken: () -> Unit,
    onVerdelen: () -> Unit,
    onLogboek: () -> Unit,
) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Knopje("🔁", "Overboeken", GroenLicht, Groen, false, Modifier.weight(1f), onOverboeken)
        Knopje("🔀", "Verdelen", LilaLicht, Lila, verdelenOpen, Modifier.weight(1f), onVerdelen)
        Knopje("🕒", "Logboek", Color(0xFFF9D7A0), Color(0xFFE8A94E), logboekOpen, Modifier.weight(1f), onLogboek)
    }
}

@Composable
private fun Knopje(emoji: String, tekst: String, van: Color, naar: Color, aan: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val vorm = RoundedCornerShape(24.dp)
    Column(
        modifier
            .heightIn(min = 64.dp)
            .klei(if (aan) Color(0xFFF5E8DA) else Kleur.Kaart, vorm, Kleur.KaartSchaduw, hoogte = 6.dp)
            .bol(vorm)
            .clip(vorm)
            .clickable(onClick = onClick)
            .padding(horizontal = 4.dp, vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(3.dp, Alignment.CenterVertically),
    ) {
        Box(
            Modifier.size(30.dp).shadow(3.dp, CircleShape, ambientColor = naar, spotColor = naar)
                .background(hoekVerloop(van, naar), CircleShape).bol(CircleShape, licht = 0.4f),
            contentAlignment = Alignment.Center,
        ) { Tekst(emoji, 15.sp) }
        Tekst(tekst, 13.sp, kleur = Bruin, eenRegel = true)
    }
}

/** Alle potjes als één lijst: plaatje, naam, onderregel en het bedrag rechts (recht onder elkaar). Op de tablet in 2 kolommen. */
@Composable
private fun PotjesLijst(data: GeldData, twee: Boolean, onKies: (Potje) -> Unit, onNieuw: () -> Unit) {
    Paneel(ruimte = 4.dp) {
        GeldKopje("🫙 Potjes")
        val rijen = if (twee) data.potjes.chunked(2) else data.potjes.map { listOf(it) }
        rijen.forEach { rij ->
            Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                rij.forEach { p ->
                    val i = data.potjes.indexOf(p)
                    PotjeRegel(p, potKleuren[i % potKleuren.size], data.saldo(p.id), Modifier.weight(1f)) { onKies(p) }
                }
                if (rij.size == 1 && twee) Box(Modifier.weight(1f))
            }
        }
        Row(
            Modifier.fillMaxWidth().heightIn(min = 48.dp).clip(RoundedCornerShape(16.dp)).clickable(onClickLabel = "Nieuw potje", onClick = onNieuw),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
        ) { Tekst("➕ Nieuw potje", 16.sp, kleur = BruinZacht) }
    }
}

@Composable
private fun PotjeRegel(p: Potje, achter: Color, saldo: Long, modifier: Modifier, onClick: () -> Unit) {
    Row(
        modifier
            .heightIn(min = 60.dp)
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClickLabel = "${p.naam} aanpassen", onClick = onClick)
            .padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Stip(p.emoji.ifEmpty { "🫙" }, achter)
        Column(Modifier.weight(1f)) {
            Tekst(p.naam, 16.sp, dikte = FontWeight.ExtraBold, kleur = Kleur.InktZacht, regel = 19.sp)
            val onder = potjeOnder(p)
            if (onder.isNotEmpty()) Tekst(onder, 13.sp, dikte = FontWeight.Bold, kleur = Grijs)
        }
        Tekst(
            Geld.bedrag(saldo), 17.sp, Modifier.widthIn(min = 84.dp),
            kleur = if (saldo < 0) Color(0xFFC2453A) else Bruin, uitlijning = TextAlign.End, eenRegel = true,
        )
    }
}

/** Rond-vierkant 3D-tegeltje met een emoji (zoals de icoontjes in het voorbeeld). */
@Composable
internal fun Stip(emoji: String, kleur: Color, maat: Dp = 44.dp) {
    val vorm = RoundedCornerShape(maat * 0.34f)
    Box(
        Modifier
            .size(maat)
            .shadow(4.dp, vorm, ambientColor = Kleur.KaartSchaduw, spotColor = Kleur.KaartSchaduw)
            .background(kleur, vorm)
            .bol(vorm, licht = 0.7f, donker = 0.1f)
            .glans(vorm, licht = 0.8f, donker = 0.06f, boven = 2.dp, onder = 3.dp),
        contentAlignment = Alignment.Center,
    ) { Tekst(emoji, (maat.value * 0.5f).sp) }
}

/** Ondertitel van een potje: "€ 100 per maand", "30% van de rest", of de echte rekening. */
internal fun potjeOnder(p: Potje): String = listOfNotNull(
    p.vastCent?.let { "${Geld.bedrag(it).removeSuffix(",00")} per maand" },
    p.procent?.takeIf { it > 0 && p.vastCent == null }?.let { "$it% van de rest" },
    p.rekening?.let { "🏦 $it" },
).joinToString(" · ")

/** Grote ronde ➕ rechtsonder: iets gekocht (of erbij) invoeren. Altijd op dezelfde plek. */
@Composable
private fun PlusKnop(modifier: Modifier, open: Boolean, onClick: () -> Unit) {
    Box(
        modifier
            .size(72.dp)
            .shadow(14.dp, CircleShape, ambientColor = Kleur.Koraal, spotColor = Kleur.Koraal)
            .clip(CircleShape)
            .background(rondVerloop(0f to Color(0xFFF7B9A3), 0.55f to Color(0xFFE88468), 1f to Kleur.Koraal))
            .bol(CircleShape, licht = 0.35f, donker = 0.15f)
            .glans(CircleShape, licht = 0.5f, donker = 0.12f, boven = 3.dp, onder = 4.dp)
            .clickable(onClickLabel = if (open) "Sluiten" else "Ik heb iets gekocht", onClick = onClick)
            .semantics { contentDescription = if (open) "Sluiten" else "Ik heb iets gekocht" },
        contentAlignment = Alignment.Center,
    ) {
        if (open) Tekst("✕", 30.sp, kleur = Color.White) else Icoon(Icoontjes.plus, 34.dp)
    }
}

/** De tabjes: emoji boven het woord (past ook op een smalle telefoon), het gekozen tabje koraal en bol. */
@Composable
private fun GeldTabjes(tabs: List<GeldTab>, gekozen: GeldTab, onKies: (GeldTab) -> Unit, modifier: Modifier) {
    Row(
        modifier
            .fillMaxWidth()
            .background(Color(0xB3FBF3EA), RoundedCornerShape(28.dp))
            .padding(5.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        tabs.forEach { t ->
            val op = t == gekozen
            val vorm = RoundedCornerShape(23.dp)
            Column(
                Modifier
                    .weight(1f)
                    .heightIn(min = 58.dp)
                    .let { if (op) it.shadow(6.dp, vorm, ambientColor = Kleur.Koraal, spotColor = Kleur.Koraal) else it }
                    .clip(vorm)
                    .background(if (op) hoekVerloop(Kleur.KoraalLicht, Kleur.Koraal) else androidx.compose.ui.graphics.SolidColor(Color.Transparent))
                    .let { if (op) it.bol(vorm, licht = 0.35f, donker = 0.12f) else it }
                    .selectable(selected = op, role = Role.Tab, onClick = { onKies(t) })
                    .padding(vertical = 6.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                Tekst(t.emoji, 18.sp)
                Tekst(t.label, 14.sp, kleur = if (op) Color.White else Color(0xFF7A4A38), eenRegel = true)
            }
        }
    }
}
