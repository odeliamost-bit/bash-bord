package nl.odelia.dashboard.ui.wensen

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import nl.odelia.dashboard.logica.Wens
import nl.odelia.dashboard.logica.WensSoort
import nl.odelia.dashboard.logica.Wensen
import nl.odelia.dashboard.logica.maakWens
import nl.odelia.dashboard.ui.AppActies
import nl.odelia.dashboard.ui.AppStaat
import nl.odelia.dashboard.ui.onderdelen.GroteKnop
import nl.odelia.dashboard.ui.onderdelen.Icoon
import nl.odelia.dashboard.ui.onderdelen.Icoontjes
import nl.odelia.dashboard.ui.onderdelen.Invoer
import nl.odelia.dashboard.ui.onderdelen.Keuze
import nl.odelia.dashboard.ui.onderdelen.Kopje
import nl.odelia.dashboard.ui.onderdelen.Tekst
import nl.odelia.dashboard.ui.onderdelen.TerugBalk
import nl.odelia.dashboard.ui.onderdelen.Vorm
import nl.odelia.dashboard.ui.onderdelen.ZachteKnop
import nl.odelia.dashboard.ui.onderdelen.glans
import nl.odelia.dashboard.ui.onderdelen.hoekVerloop
import nl.odelia.dashboard.ui.onderdelen.klei
import nl.odelia.dashboard.ui.theme.Kleur

private val Bruin = Color(0xFF5A3426)
private val BruinPijl = Color(0xFF7A4A38)
private val Grijs = Color(0xFF8A6A5A)
private val Zalm = Color(0xFFF7B7AE)
private val ZalmDiep = Color(0xFFE8877A)
private val Groen = Color(0xFF6FAE84)
private val hart = "M20.8 5.6a5.5 5.5 0 0 0-7.8 0L12 6.7l-1-1.1a5.5 5.5 0 0 0-7.8 7.8L12 22l8.8-8.6a5.5 5.5 0 0 0 0-7.8z"

/** Kaartkleur per soort, uit het ontwerp. */
fun kaartKleur(s: WensSoort): Color = when (s) {
    WensSoort.Kleding -> Color(0xFFDCE7F2)
    WensSoort.Haken -> Color(0xFFFBE0E8)
    WensSoort.Huis -> Color(0xFFFBEBC4)
    WensSoort.Verzorging -> Color(0xFFE3EDDF)
    WensSoort.Overig -> Color(0xFFEFE7FB)
}

/** Wat er in het venster "Nieuwe wens" staat. [oud] = een bestaande wens aanpassen. */
data class WensVenster(
    val naam: String = "",
    val soort: WensSoort = WensSoort.Overig,
    val links: String = "",
    val oud: Wens? = null,
    val beschrijving: String = oud?.beschrijving.orEmpty(),
)

/** Hoe het scherm opent (handig voor de voorbeeld-plaatjes). */
data class WensenBegin(val soort: WensSoort? = null, val venster: WensVenster? = null)

/**
 * Wensen (ontwerp/Wensen.dc.html): een verlanglijst met links, zodat je niet meteen koopt.
 * Links gaan open in Chrome; de app zelf gaat niet online.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun WensenScherm(
    staat: AppStaat,
    acties: AppActies,
    onTerug: () -> Unit,
    onMelding: (String) -> Unit,
    modifier: Modifier = Modifier,
    begin: WensenBegin = WensenBegin(),
) {
    val alle = staat.wensen.lijst
    var soort by remember { mutableStateOf(begin.soort) }
    var venster by remember { mutableStateOf(begin.venster) }
    var kiesLink by remember { mutableStateOf<Wens?>(null) }
    var bekijk by remember { mutableStateOf<Wens?>(null) }
    var zoek by remember { mutableStateOf("") }
    // Geplakt lijstje (bijv. uit Google Lens): eerst vragen of het losse wensen moeten worden.
    var geplakt by remember { mutableStateOf<Pair<String, List<nl.odelia.dashboard.logica.NieuweWens>>?>(null) }
    val klembord = LocalClipboardManager.current
    val telling = Wensen.tel(alle)
    val lijst = Wensen.zoek(Wensen.sorteer(Wensen.filter(alle, soort)), zoek)

    fun nu() = System.currentTimeMillis()

    fun uitTekst(tekst: String) {
        val n = Wensen.uitTekst(tekst)
        venster = WensVenster(naam = n.naam.orEmpty(), soort = soort ?: WensSoort.Overig, links = n.links.joinToString("\n"))
    }

    fun open(link: String) {
        if (!acties.openLink(link)) onMelding("Deze link openen lukte niet.")
    }

    // Nieuwe wens / aanpassen staat op het scherm zelf, niet in een los venster: zo blijft
    // Bewaar altijd boven de knoppenbalk en het toetsenbord (16-18 dec 2026, Odelia).
    if (venster == null && bekijk == null) Box(modifier.fillMaxSize().verticalScroll(rememberScrollState()), contentAlignment = Alignment.TopCenter) {
        Column(
            Modifier
                .widthIn(max = 560.dp)
                .fillMaxWidth()
                .padding(start = 8.dp, end = 16.dp, top = 24.dp, bottom = 40.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            TerugBalk("Wensen", onTerug) {
                Box(
                    Modifier
                        .size(52.dp)
                        .shadow(6.dp, CircleShape, ambientColor = ZalmDiep, spotColor = ZalmDiep)
                        .background(hoekVerloop(Zalm, ZalmDiep), CircleShape)
                        .glans(CircleShape, licht = 0.5f, donker = 0f),
                    contentAlignment = Alignment.Center,
                ) { Icoon(listOf(Vorm(hart, vul = Color.White)), 26.dp) }
            }

            // Totaal
            Row(
                Modifier
                    .fillMaxWidth()
                    .klei(hoekVerloop(Zalm, ZalmDiep), RoundedCornerShape(30.dp), ZalmDiep)
                    .padding(horizontal = 20.dp, vertical = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Tekst("🛍️", 40.sp)
                Column(Modifier.weight(1f)) {
                    Tekst("mijn verlanglijst", 15.sp, dikte = FontWeight.ExtraBold, kleur = Color.White)
                    Tekst("${telling.open} wensen", 28.sp, kleur = Color.White, regel = 31.sp)
                }
                Column(horizontalAlignment = Alignment.End) {
                    Tekst("al gekocht", 13.sp, dikte = FontWeight.ExtraBold, kleur = Color.White)
                    Tekst("${telling.gekocht} ✓", 22.sp, kleur = Color.White)
                }
            }

            // Toevoegen
            GroteKnop("Nieuwe wens", { venster = WensVenster(soort = soort ?: WensSoort.Overig) })
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                // Uitleg over Google Lens staat altijd in de knop (gewenst door Odelia, 18 dec 2026).
                PlakKnop(Modifier.weight(1f)) {
                    val tekst = klembord.getText()?.text.orEmpty()
                    val losse = Wensen.uitLijstje(tekst)
                    when {
                        tekst.isBlank() -> onMelding("Er staat niks om te plakken.")
                        losse.size >= 2 -> geplakt = tekst to losse
                        else -> uitTekst(tekst)
                    }
                }
                Box(
                    Modifier
                        .size(60.dp)
                        .shadow(6.dp, RoundedCornerShape(20.dp), ambientColor = Kleur.KaartSchaduw, spotColor = Kleur.KaartSchaduw)
                        .clip(RoundedCornerShape(20.dp))
                        .background(Kleur.Kaart)
                        .clickable {
                            val gelukt = acties.inspreken { gehoord -> uitTekst(gehoord) }
                            if (!gelukt) onMelding("Inspreken lukt niet op deze telefoon.")
                        }
                        .semantics { contentDescription = "Inspreken" },
                    contentAlignment = Alignment.Center,
                ) { Tekst("🎤", 22.sp) }
            }

            geplakt?.let { (tekst, losse) ->
                LijstjeKaart(
                    losse.mapNotNull { it.naam },
                    onLos = {
                        acties.wijzigWensen { d ->
                            losse.reversed().fold(d) { acc, n ->
                                acc.bewaar(maakWens(n.naam.orEmpty(), soort ?: WensSoort.Overig, n.links.joinToString("\n"), null, nu()))
                            }
                        }
                        geplakt = null
                        onMelding("${losse.size} wensen bewaard ✓")
                    },
                    onEen = { geplakt = null; uitTekst(tekst) },
                    onWeg = { geplakt = null },
                )
            }

            // Soorten
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                SoortKnop("Alles", soort == null) { soort = null }
                WensSoort.entries.forEach { s -> SoortKnop("${s.emoji} ${s.label}", soort == s) { soort = s } }
            }

            // Zoeken (gewenst door Odelia, 18 dec 2026): naam, beschrijving, winkel en soort.
            Invoer(zoek, { zoek = it }, hint = "🔍 Zoek in je wensen") {
                if (zoek.isNotEmpty()) {
                    Box(
                        Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .clickable { zoek = "" }
                            .semantics { contentDescription = "Zoeken wissen" },
                        contentAlignment = Alignment.Center,
                    ) { Tekst("✕", 20.sp, kleur = Grijs) }
                }
            }

            if (lijst.isEmpty()) {
                Tekst(
                    if (zoek.isNotBlank()) "Niks gevonden voor \u201c${zoek.trim()}\u201d." else "Nog geen wensen hier. Tik op Nieuwe wens.",
                    17.sp, Modifier.padding(8.dp), dikte = FontWeight.ExtraBold, kleur = Grijs,
                )
            }

            // Lijst: één regel per wens met het belangrijkste; tik = alle info (gewenst door Odelia, 18 dec 2026).
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                lijst.forEach { w -> WensRegel(w, potjeNaam(staat, w)) { bekijk = w } }
            }

            Tekst(
                "💡 Twijfel je? Zet het hier eerst neer en wacht een paar dagen.",
                15.sp, Modifier.padding(horizontal = 8.dp), dikte = FontWeight.Bold, kleur = Grijs,
            )
        }
    }

    venster?.let { v ->
        WensBewerken(
            v,
            modifier = modifier,
            potjes = staat.geld.potjes,
            onSluit = { venster = null },
            onBewaar = { naam, s, links, uitleg, hartjes, prijs, potje ->
                acties.wijzigWensen { it.bewaar(maakWens(naam, s, links, v.oud, nu(), uitleg, hartjes, prijs, potje)) }
                venster = null
                onMelding(if (v.oud == null) "Wens bewaard" else "Aangepast")
            },
            onWeg = v.oud?.let { oud ->
                {
                    acties.wijzigWensen { it.verwijder(oud.id) }
                    venster = null
                    onMelding("Weggehaald")
                }
            },
        )
    }

    bekijk?.let { b ->
        val w = alle.firstOrNull { it.id == b.id } ?: b
        WensDetail(
            w,
            sparen = nl.odelia.dashboard.logica.Vooruit.sparen(w, staat.geld, java.time.YearMonth.from(staat.nu))
                ?.let { nl.odelia.dashboard.logica.Vooruit.sparenTekst(it, java.time.YearMonth.from(staat.nu)) },
            potje = potjeNaam(staat, w),
            modifier = modifier,
            onSluit = { bekijk = null },
            onHartje = { acties.wijzigWensen { it.volgendHartje(w.id, nu()) } },
            onGekocht = { acties.wijzigWensen { it.wisselGekocht(w.id, nu()) } },
            onBekijk = { if (w.links.size == 1) open(w.links.first()) else kiesLink = w },
            onAanpassen = {
                bekijk = null
                venster = WensVenster(w.naam, w.soort, w.links.joinToString("\n"), w)
            },
        )
    }

    kiesLink?.let { w ->
        Dialog(onDismissRequest = { kiesLink = null }, properties = DialogProperties(usePlatformDefaultWidth = false)) {
            Column(
                Modifier
                    .padding(16.dp)
                    .klei(Kleur.Kaart, RoundedCornerShape(30.dp), Kleur.KaartSchaduw)
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Tekst(w.naam, 22.sp, kleur = Bruin)
                w.links.forEachIndexed { i, link ->
                    ZachteKnop("🔗 ${Wensen.winkel(link) ?: "Link ${i + 1}"}", { open(link); kiesLink = null }, Modifier.fillMaxWidth(), kleur = BruinPijl)
                }
                ZachteKnop("Terug", { kiesLink = null }, Modifier.fillMaxWidth())
            }
        }
    }
}

@Composable
private fun SoortKnop(tekst: String, aan: Boolean, onClick: () -> Unit) {
    Box(
        Modifier
            .heightIn(min = 48.dp)
            .shadow(if (aan) 6.dp else 3.dp, CircleShape, ambientColor = if (aan) Kleur.Koraal else Kleur.KaartSchaduw, spotColor = if (aan) Kleur.Koraal else Kleur.KaartSchaduw)
            .clip(CircleShape)
            .background(if (aan) hoekVerloop(Kleur.KoraalLicht, Kleur.Koraal) else androidx.compose.ui.graphics.SolidColor(Kleur.Kaart.copy(alpha = 0.85f)))
            .selectable(selected = aan, role = Role.Tab, onClick = onClick)
            .padding(horizontal = 14.dp),
        contentAlignment = Alignment.Center,
    ) {
        Tekst(tekst, 15.sp, kleur = if (aan) Color.White else BruinPijl)
    }
}

private fun potjeNaam(staat: AppStaat, w: Wens): String? =
    w.potjeId?.let { id -> staat.geld.potjes.firstOrNull { it.id == id } }?.let { "${it.emoji} ${it.naam}" }

/** Plakken, met de uitleg over Google Lens er altijd bij (zonder ergens op te tikken). */
@Composable
private fun PlakKnop(modifier: Modifier, onClick: () -> Unit) {
    val vorm = RoundedCornerShape(20.dp)
    Column(
        modifier
            .heightIn(min = 60.dp)
            .shadow(6.dp, vorm, ambientColor = Kleur.KaartSchaduw, spotColor = Kleur.KaartSchaduw)
            .clip(vorm)
            .background(Kleur.Kaart)
            .glans(vorm, licht = 0.9f, donker = 0.05f)
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Tekst("📋 Plakken", 17.sp, kleur = Kleur.Inkt)
        Tekst(
            "📷 Lijstje op papier? Maak een foto met Google Lens → Tekst → Kopiëren → tik hier.",
            13.sp, dikte = FontWeight.Bold, kleur = Kleur.InktZacht,
        )
    }
}

/** Geplakt lijstje: in één tik losse wensen, of toch één wens. */
@Composable
private fun LijstjeKaart(namen: List<String>, onLos: () -> Unit, onEen: () -> Unit, onWeg: () -> Unit) {
    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .background(Color(0xFFFFF1C9))
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Tekst("📋 Dit is een lijstje met ${namen.size} dingen", 17.sp, kleur = Kleur.Inkt)
        namen.take(6).forEach { Tekst("• $it", 15.sp, dikte = FontWeight.Bold, kleur = Kleur.InktZacht) }
        if (namen.size > 6) Tekst("… en nog ${namen.size - 6}", 15.sp, dikte = FontWeight.Bold, kleur = Kleur.InktZacht)
        GroteKnop("Maak er ${namen.size} wensen van", onLos, Modifier.fillMaxWidth(), icoon = Icoontjes.vinkje)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            ZachteKnop("Eén wens", onEen, Modifier.weight(1f))
            ZachteKnop("Laat maar", onWeg, Modifier.weight(1f))
        }
    }
}

/** Eén regel in de lijst: emoji, naam en kort de gegevens. Tik = alle info. */
@Composable
private fun WensRegel(w: Wens, potje: String?, onTik: () -> Unit) {
    val vorm = RoundedCornerShape(22.dp)
    Row(
        Modifier
            .fillMaxWidth()
            .alpha(if (w.gekocht) 0.55f else 1f)
            .klei(kaartKleur(w.soort), vorm, Kleur.KaartSchaduw, hoogte = 6.dp)
            .clip(vorm)
            .clickable(onClickLabel = "Meer info", onClick = onTik)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(
            Modifier.size(48.dp).background(Color.White.copy(alpha = 0.75f), RoundedCornerShape(16.dp)),
            contentAlignment = Alignment.Center,
        ) { Tekst(w.emoji, 26.sp) }
        Column(Modifier.weight(1f)) {
            androidx.compose.material3.Text(
                w.naam,
                fontSize = 17.sp,
                fontWeight = FontWeight.Black,
                color = Bruin,
                lineHeight = 20.sp,
                maxLines = 2,
                overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                textDecoration = if (w.gekocht) TextDecoration.LineThrough else null,
            )
            val kort = listOfNotNull(
                if (w.hartjes > 0) "❤️".repeat(w.hartjes) else null,
                w.prijsCent?.let { nl.odelia.dashboard.logica.Geld.bedrag(it) },
                w.winkel ?: potje,
                if (w.gekocht) "✓ gekocht" else null,
            ).joinToString(" · ")
            if (kort.isNotEmpty()) Tekst(kort, 14.sp, dikte = FontWeight.Bold, kleur = Grijs)
        }
        Tekst("›", 28.sp, kleur = BruinPijl)
    }
}

/** Alle info van een wens, op het scherm zelf. Terug en Aanpassen staan altijd onderaan in beeld. */
@Composable
private fun WensDetail(
    w: Wens,
    sparen: String?,
    potje: String?,
    modifier: Modifier,
    onSluit: () -> Unit,
    onHartje: () -> Unit,
    onGekocht: () -> Unit,
    onBekijk: () -> Unit,
    onAanpassen: () -> Unit,
) {
    BackHandler(onBack = onSluit)
    Box(modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        Column(
            Modifier
                .widthIn(max = 560.dp)
                .fillMaxWidth()
                .padding(start = 8.dp, end = 16.dp, top = 16.dp, bottom = 12.dp)
                .klei(Kleur.Kaart, RoundedCornerShape(30.dp), Kleur.KaartSchaduw)
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Column(
                Modifier
                    .weight(1f, fill = false)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Tekst(w.emoji, 30.sp)
                    Tekst(w.naam, 22.sp, Modifier.weight(1f), kleur = Bruin)
                }
                Tekst(listOfNotNull(w.winkel, "${w.soort.emoji} ${w.soort.label}").joinToString(" · "), 15.sp, dikte = FontWeight.Bold, kleur = Grijs)
                Box(
                    Modifier
                        .heightIn(min = 48.dp)
                        .clip(CircleShape)
                        .clickable(onClick = onHartje)
                        .semantics { contentDescription = "${w.hartjes} van ${Wensen.MAX_HARTJES} hartjes, tik om te veranderen" }
                        .padding(horizontal = 6.dp),
                    contentAlignment = Alignment.CenterStart,
                ) { Tekst("❤️".repeat(w.hartjes) + "🤍".repeat(Wensen.MAX_HARTJES - w.hartjes), 26.sp) }
                if (w.prijsCent != null || potje != null) {
                    Tekst(
                        listOfNotNull(w.prijsCent?.let { "💶 " + nl.odelia.dashboard.logica.Geld.bedrag(it) }, potje?.let { "sparen in $it" }).joinToString(" · "),
                        17.sp, dikte = FontWeight.Bold, kleur = Bruin,
                    )
                }
                if (sparen != null) Tekst(sparen, 16.sp, dikte = FontWeight.Bold, kleur = Bruin)
                Kopje("📝 Beschrijving")
                Tekst(
                    w.beschrijving.ifBlank { "Nog geen beschrijving. Tik op Aanpassen om er een te schrijven." },
                    17.sp,
                    dikte = FontWeight.Bold,
                    kleur = if (w.beschrijving.isBlank()) Grijs else Bruin,
                )
                if (w.links.isNotEmpty()) {
                    ZachteKnop("🔗 Bekijken" + if (w.links.size > 1) " (${w.links.size})" else "", onBekijk, Modifier.fillMaxWidth(), kleur = BruinPijl)
                }
                Box(
                    Modifier
                        .fillMaxWidth()
                        .heightIn(min = 52.dp)
                        .clip(CircleShape)
                        .background(if (w.gekocht) Groen else Color.White)
                        .toggleable(value = w.gekocht, role = Role.Checkbox, onValueChange = { onGekocht() }),
                    contentAlignment = Alignment.Center,
                ) {
                    Tekst(if (w.gekocht) "✓ gekocht" else "Gekocht?", 17.sp, kleur = if (w.gekocht) Color.White else BruinPijl)
                }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                ZachteKnop("Terug", onSluit, Modifier.weight(1f))
                ZachteKnop("✏️ Aanpassen", onAanpassen, Modifier.weight(1f), kleur = BruinPijl)
            }
        }
    }
}

/**
 * Wens maken of aanpassen, op het scherm zelf (geen los venster). Terug en Bewaar staan
 * altijd onderaan in beeld; de rest scrolt erboven.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun WensBewerken(
    begin: WensVenster,
    potjes: List<nl.odelia.dashboard.logica.Potje>,
    onSluit: () -> Unit,
    onBewaar: (String, WensSoort, String, String, Int, Long?, String?) -> Unit,
    onWeg: (() -> Unit)?,
    modifier: Modifier = Modifier,
) {
    var prijs by remember(begin) { mutableStateOf(begin.oud?.prijsCent?.let { nl.odelia.dashboard.logica.Geld.bedrag(it).removePrefix("€").trim() } ?: "") }
    var potje by remember(begin) { mutableStateOf(begin.oud?.potjeId) }
    var hartjes by remember(begin) { mutableStateOf(begin.oud?.hartjes ?: 0) }
    var naam by remember(begin) { mutableStateOf(begin.naam) }
    var soort by remember(begin) { mutableStateOf(begin.soort) }
    var links by remember(begin) { mutableStateOf(begin.links) }
    var uitleg by remember(begin) { mutableStateOf(begin.beschrijving) }
    BackHandler(onBack = onSluit)
    Box(modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        Column(
            Modifier
                .widthIn(max = 560.dp)
                .fillMaxWidth()
                .padding(start = 8.dp, end = 16.dp, top = 16.dp, bottom = 12.dp)
                .klei(Kleur.Kaart, RoundedCornerShape(30.dp), Kleur.KaartSchaduw)
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            // Alles wat lang kan worden scrolt; Terug en Bewaar staan altijd zichtbaar onderaan.
            Column(
                Modifier
                    .weight(1f, fill = false)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Tekst(if (begin.oud == null) "Nieuwe wens" else "Wens aanpassen", 22.sp, kleur = Bruin)
                Kopje("✨ Wat wil je?")
                Invoer(naam, { naam = it }, hint = "Bijv. Glazen mok")
                Kopje("🗂️ Soort")
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    WensSoort.entries.forEach { s -> Keuze("${s.emoji} ${s.label}", soort == s, { soort = s }, achter = kaartKleur(s)) }
                }
                Kopje("❤️ Hoe graag wil je het?")
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    (1..Wensen.MAX_HARTJES).forEach { i ->
                        Box(
                            Modifier
                                .size(48.dp)
                                .clickable { hartjes = if (hartjes == i) i - 1 else i }
                                .semantics { contentDescription = "$i van ${Wensen.MAX_HARTJES} hartjes" },
                            contentAlignment = Alignment.Center,
                        ) { Tekst(if (i <= hartjes) "❤️" else "🤍", 28.sp) }
                    }
                }
                Kopje("🫙 Sparen uit potje (mag leeg)")
                Invoer(prijs, { prijs = it }, "Wat kost het? bijv. 25", toetsen = androidx.compose.ui.text.input.KeyboardType.Decimal)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    potjes.forEach { p -> Keuze("${p.emoji} ${p.naam}", potje == p.id, { potje = if (potje == p.id) null else p.id }) }
                }
                Kopje("🔗 Link (mag leeg)")
                Invoer(links, { links = it }, hint = "https://…", regels = 2)
                Kopje("📝 Beschrijving (mag leeg)")
                Invoer(uitleg, { uitleg = it }, hint = "Bijv. maat, kleur, waarom je het wilt", regels = 3)
                if (onWeg != null) ZachteKnop("🗑️ Weghalen", onWeg, Modifier.fillMaxWidth(), kleur = Kleur.KoraalDiep)
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                ZachteKnop("Terug", onSluit, Modifier.weight(0.8f))
                GroteKnop("Bewaar", { if (naam.isNotBlank()) onBewaar(naam, soort, links, uitleg, hartjes, nl.odelia.dashboard.logica.Geld.leesBedrag(prijs)?.takeIf { it > 0 }, potje) }, Modifier.weight(1.2f), icoon = Icoontjes.vinkje)
            }
        }
    }
}
