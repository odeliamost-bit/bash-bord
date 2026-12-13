package nl.odelia.dashboard.ui.instellingen

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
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
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.time.LocalDate
import java.time.LocalTime
import nl.odelia.dashboard.logica.InstellingenData
import nl.odelia.dashboard.logica.TegelSoort
import nl.odelia.dashboard.ui.AppActies
import nl.odelia.dashboard.ui.AppStaat
import nl.odelia.dashboard.ui.Plek
import nl.odelia.dashboard.ui.geld.SyncKaart
import nl.odelia.dashboard.ui.menu.MenuIcoon
import nl.odelia.dashboard.ui.onderdelen.DatumKiezer
import nl.odelia.dashboard.ui.onderdelen.GroteKnop
import nl.odelia.dashboard.ui.onderdelen.Schakelaar
import nl.odelia.dashboard.ui.onderdelen.Tekst
import nl.odelia.dashboard.ui.onderdelen.TerugBalk
import nl.odelia.dashboard.ui.onderdelen.TijdKiezer
import nl.odelia.dashboard.ui.onderdelen.ZachteKnop
import nl.odelia.dashboard.ui.onderdelen.klei
import nl.odelia.dashboard.ui.theme.Kleur

/**
 * De tabjes van Instellingen (gekozen door Odelia, dec 2026: tabjes in plaats van één lange lijst).
 * Plaatje boven het woord, net als bij Geld.
 */
private enum class InstTab(val emoji: String, val naam: String) {
    Uiterlijk("🎨", "Uiterlijk"),
    Meldingen("🔔", "Seintjes"),
    Werk("⏱️", "Werk"),
    Online("☁️", "Online"),
    Backup("💾", "Back-up"),
}

/** Instellingen en back-up, met vijf tabjes. */
@Composable
fun InstellingenScherm(
    staat: AppStaat,
    acties: AppActies,
    onTerug: () -> Unit,
    onMelding: (String) -> Unit,
    modifier: Modifier = Modifier,
    begin: Int = 0,
) {
    var tab by rememberSaveable { mutableStateOf(InstTab.entries.getOrElse(begin) { InstTab.Uiterlijk }) }
    val ins = staat.instellingen
    val wijzig = acties::wijzigInstellingen

    Box(modifier.fillMaxSize().verticalScroll(rememberScrollState()), contentAlignment = Alignment.TopCenter) {
        Column(
            Modifier
                .widthIn(max = 560.dp)
                .fillMaxWidth()
                .padding(start = 8.dp, end = 16.dp, top = 24.dp, bottom = 40.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            TerugBalk(Plek.Instellingen.label, onTerug)
            Tabjes(tab) { tab = it }
            when (tab) {
                InstTab.Uiterlijk -> {
                    UiterlijkTab(ins, wijzig)
                    PlantjeKaart(acties, onMelding)
                }
                InstTab.Meldingen -> MeldingenTab(ins, wijzig)
                InstTab.Werk -> {
                    VakantieKaart(ins, staat.nu.toLocalDate(), wijzig)
                    WeekdoelKaart(ins, wijzig)
                    PoortKaart(acties)
                }
                InstTab.Online -> {
                    SyncKaart(staat.sync, acties)
                    PrivacyKaart()
                    ApiKostenKaart(staat.apiKosten, acties::wijzigApiKosten)
                    LogboekKaart(staat.logboek)
                }
                InstTab.Backup -> BackupTab(acties, onMelding)
            }
        }
    }
}

@Composable
private fun Tabjes(gekozen: InstTab, onKies: (InstTab) -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .background(Kleur.Kaart.copy(alpha = 0.7f), RoundedCornerShape(26.dp))
            .border(1.dp, Color.White.copy(alpha = 0.7f), RoundedCornerShape(26.dp))
            .padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        InstTab.entries.forEach { t ->
            val aan = t == gekozen
            val vorm = RoundedCornerShape(22.dp)
            Column(
                Modifier
                    .weight(1f)
                    .heightIn(min = 60.dp)
                    .then(
                        if (aan) Modifier
                            .shadow(6.dp, vorm, ambientColor = Kleur.KaartSchaduw, spotColor = Kleur.KaartSchaduw)
                            .background(Kleur.Kaart, vorm)
                        else Modifier,
                    )
                    .clip(vorm)
                    .selectable(selected = aan, onClick = { onKies(t) }, role = Role.Tab)
                    .padding(vertical = 6.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                // Vaste maat, ook bij grote tekst: anders past het woord niet in het tabje.
                val maat = with(LocalDensity.current) { 11.5.dp.toSp() }
                Tekst(t.emoji, with(LocalDensity.current) { 22.dp.toSp() }, eenRegel = true)
                Tekst(t.naam, maat, dikte = FontWeight.ExtraBold, kleur = if (aan) Kleur.Inkt else Kleur.InktZacht, eenRegel = true)
            }
        }
    }
}

// ---------- Instellingen ----------

@Composable
private fun UiterlijkTab(ins: InstellingenData, wijzig: ((InstellingenData) -> InstellingenData) -> Unit) {
    Kaart("🔠 Tekst") {
        AanUit("Grote tekst", "Alle letters groter (alleen op dit apparaat)", ins.groteTekst) { wijzig { it.copy(groteTekst = !it.groteTekst) } }
    }

    Kaart("🧩 Tegels op Thuis") {
        Tekst("Staan eerst allemaal uit, voor een rustig Thuis. Aan/uit, en ⬆️⬇️ voor de volgorde. Alleen op dit apparaat.", 16.sp, dikte = FontWeight.Bold, kleur = Kleur.InktGrijs)
        val zichtbaar = ins.tegels
        val verborgen = TegelSoort.entries.filterNot { it in zichtbaar }
        (zichtbaar + verborgen).forEach { t ->
            val aan = t in zichtbaar
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    Modifier
                        .weight(1f)
                        .heightIn(min = 52.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .toggleable(aan, role = Role.Switch) { wijzig { it.wisselTegel(t) } },
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Schakelaar(aan)
                    Tekst(t.naam, 18.sp, kleur = if (aan) Kleur.Inkt else Kleur.InktGrijs)
                }
                if (aan) {
                    Pijl("⬆️", "${t.naam} omhoog", zichtbaar.first() != t) { wijzig { it.schuifTegel(t, -1) } }
                    Pijl("⬇️", "${t.naam} omlaag", zichtbaar.last() != t) { wijzig { it.schuifTegel(t, 1) } }
                }
            }
        }
    }

    Kaart("📋 Menu") {
        Tekst("Zet uit wat je niet gebruikt. Thuis en Instellingen blijven altijd.", 16.sp, dikte = FontWeight.Bold, kleur = Kleur.InktGrijs)
        Plek.entries.filterNot { it in Plek.altijd }.forEach { p ->
            val aan = p.name !in ins.verborgenMenu
            Row(
                Modifier
                    .fillMaxWidth()
                    .heightIn(min = 52.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .toggleable(aan, role = Role.Switch) { wijzig { it.wisselMenu(p.name) } },
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Schakelaar(aan)
                MenuIcoon(p, 30.dp)
                Tekst(p.label, 18.sp, kleur = if (aan) Kleur.Inkt else Kleur.InktGrijs)
            }
        }
    }

}

@Composable
private fun MeldingenTab(ins: InstellingenData, wijzig: ((InstellingenData) -> InstellingenData) -> Unit) {
    var kiesTijd by remember { mutableStateOf<TijdVraag?>(null) }

    Kaart("⏰ Klok-seintjes") {
        AanUit("In- en uitklokken", "Seintje op werkdagen", ins.klokHerinnering) { wijzig { it.copy(klokHerinnering = !it.klokHerinnering) } }
        if (ins.klokHerinnering) {
            TijdRegel("Inklokken om", ins.inklokken) { kiesTijd = TijdVraag("Inklokken om", ins.inklokken) { t -> wijzig { it.copy(inklokken = t) } } }
            TijdRegel("Uitklokken om", ins.uitklokken) { kiesTijd = TijdVraag("Uitklokken om", ins.uitklokken) { t -> wijzig { it.copy(uitklokken = t) } } }
        }
    }

    Kaart("📬 Andere seintjes") {
        AanUit("Urenmail-seintje", "Vrijdag na uitklokken", ins.urenmailSeintje) { wijzig { it.copy(urenmailSeintje = !it.urenmailSeintje) } }
        AanUit("Seintje voor afspraken", "De dag ervoor", ins.deadlineSeintje) { wijzig { it.copy(deadlineSeintje = !it.deadlineSeintje) } }
        if (ins.deadlineSeintje) {
            TijdRegel("Seintje om", ins.seintjeOm) { kiesTijd = TijdVraag("Seintje om", ins.seintjeOm) { t -> wijzig { it.copy(seintjeOm = t) } } }
        }
    }

    Kaart("📚 Leren", "Na hoeveel minuten leren krijg je een pauze-seintje? De focus-klok duurt ook zo lang.") {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            ZachteKnop("−", onClick = { wijzig { it.copy(lerenMinuten = InstellingenData.lerenStap(it.lerenMinuten, -1)) } },
                modifier = Modifier.semantics { contentDescription = "5 minuten minder" })
            Tekst("${ins.lerenMinuten} min", 26.sp, modifier = Modifier.weight(1f))
            ZachteKnop("+", onClick = { wijzig { it.copy(lerenMinuten = InstellingenData.lerenStap(it.lerenMinuten, 1)) } },
                modifier = Modifier.semantics { contentDescription = "5 minuten meer" })
        }
    }

    kiesTijd?.let { v ->
        TijdKiezer(v.titel, v.begin, onKies = { v.klaar(it); kiesTijd = null }, onSluit = { kiesTijd = null })
    }
}

@Composable
private fun WeekdoelKaart(ins: InstellingenData, wijzig: ((InstellingenData) -> InstellingenData) -> Unit) {
    Kaart("🎯 Weekdoel") {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            ZachteKnop("−", onClick = { wijzig { it.copy(weekdoel = InstellingenData.weekdoelStap(it.weekdoel, -1)) } },
                modifier = Modifier.semantics { contentDescription = "Uur minder" })
            Tekst("${ins.weekdoel.toInt()} uur", 26.sp, modifier = Modifier.weight(1f))
            ZachteKnop("+", onClick = { wijzig { it.copy(weekdoel = InstellingenData.weekdoelStap(it.weekdoel, 1)) } },
                modifier = Modifier.semantics { contentDescription = "Uur meer" })
        }
    }
}

/** Vakantie-stand (gekozen door Odelia, dec 2026): tot en met een datum geen klok-seintjes en geen urenmail-seintje. */
@Composable
private fun VakantieKaart(ins: InstellingenData, vandaag: LocalDate, wijzig: ((InstellingenData) -> InstellingenData) -> Unit) {
    var kiesDatum by remember { mutableStateOf(false) }
    val tot = ins.vakantieTot?.takeIf { !it.isBefore(vandaag) }
    Kaart(
        "🌴 Vakantie",
        if (tot != null) "Geen seintjes om in of uit te klokken, en geen urenmail-seintje."
        else "Ga je op vakantie? Kies tot wanneer. Dan krijg je geen seintjes om in of uit te klokken.",
    ) {
        if (tot != null) {
            Tekst("🌴 Vakantie tot en met ${datumTekst(tot)}", 18.sp, kleur = Kleur.Koraal)
            ZachteKnop("📅 Andere datum", onClick = { kiesDatum = true }, modifier = Modifier.fillMaxWidth())
            ZachteKnop("🏢 Ik werk weer", onClick = { wijzig { it.copy(vakantieTot = null) } }, modifier = Modifier.fillMaxWidth())
        } else {
            GroteKnop("Ik ga op vakantie", onClick = { kiesDatum = true })
        }
    }
    if (kiesDatum) {
        DatumKiezer(
            begin = tot ?: vandaag.plusDays(7),
            onKies = { d ->
                kiesDatum = false
                wijzig { it.copy(vakantieTot = if (d.isBefore(vandaag)) null else d) }
            },
            onSluit = { kiesDatum = false },
        )
    }
}

private val maanden = listOf("jan", "feb", "mrt", "apr", "mei", "jun", "jul", "aug", "sep", "okt", "nov", "dec")
private val dagen = listOf("ma", "di", "wo", "do", "vr", "za", "zo")

/** "vr 18 dec" */
private fun datumTekst(d: LocalDate): String = "${dagen[d.dayOfWeek.value - 1]} ${d.dayOfMonth} ${maanden[d.monthValue - 1]}"

private class TijdVraag(val titel: String, val begin: LocalTime, val klaar: (LocalTime) -> Unit)

@Composable
private fun AanUit(titel: String, uitleg: String, aan: Boolean, onWissel: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .clip(RoundedCornerShape(16.dp))
            .toggleable(aan, role = Role.Switch) { onWissel() },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Column(Modifier.weight(1f)) {
            Tekst(titel, 18.sp)
            Tekst(uitleg, 15.sp, dikte = FontWeight.Bold, kleur = Kleur.InktGrijs)
        }
        Schakelaar(aan)
    }
}

@Composable
private fun TijdRegel(titel: String, tijd: LocalTime, onClick: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(Color.White)
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Tekst("🕒 $titel", 17.sp, dikte = FontWeight.ExtraBold, modifier = Modifier.weight(1f))
        Tekst("%d:%02d".format(tijd.hour, tijd.minute), 20.sp, kleur = Kleur.Koraal)
    }
}

@Composable
private fun Pijl(teken: String, uitleg: String, kan: Boolean, onClick: () -> Unit) {
    Box(
        Modifier
            .size(48.dp)
            .clip(CircleShape)
            .background(if (kan) Kleur.Kaart else Color.Transparent)
            .clickable(enabled = kan, onClick = onClick)
            .semantics { contentDescription = uitleg },
        contentAlignment = Alignment.Center,
    ) {
        if (kan) Tekst(teken, 20.sp)
    }
}

// ---------- Back-up ----------

/** Eigen plantje op de welkomkaart (Thuis): foto kiezen of weghalen. Alleen op dit apparaat. */
@Composable
private fun PlantjeKaart(acties: AppActies, onMelding: (String) -> Unit) {
    var heeft by remember { mutableStateOf(acties.laadPlantje() != null) }
    Kaart(
        "🪴 Plantje op Thuis",
        "Kies een foto van je telefoon. Het mooist is een plaatje zonder achtergrond (.png). Hij blijft op dit apparaat.",
    ) {
        GroteKnop(if (heeft) "Ander plantje kiezen" else "Plantje kiezen", onClick = {
            val kan = acties.kiesFoto { pad ->
                if (pad != null) acties.zetPlantje(pad) { heeft = true; onMelding("Plantje staat op Thuis 🪴") }
            }
            if (!kan) onMelding("Foto kiezen lukt hier niet.")
        })
        if (heeft) ZachteKnop("Plantje weghalen", onClick = { acties.zetPlantje(null) { heeft = false } })
    }
}

@Composable
private fun BackupTab(acties: AppActies, onMelding: (String) -> Unit) {
    var zekerTerug by remember { mutableStateOf(false) }

    Kaart("💾 Back-up", "Alles uit de app in één bestand. Bewaar het in Downloads of Google Drive.") {
        GroteKnop("Back-up maken", onClick = {
            if (!acties.maakBackup(onMelding)) onMelding("Opslaan lukt hier niet.")
        })
    }

    Kaart(
        "♻️ Terugzetten",
        if (zekerTerug) "Let op: alles wat nu in de app staat, wordt vervangen. Daarna start de app opnieuw."
        else "Een oude back-up terugzetten.",
    ) {
        if (!zekerTerug) {
            GroteKnop("Back-up terugzetten", onClick = { zekerTerug = true })
        } else {
            GroteKnop("Ja, kies het bestand", onClick = {
                zekerTerug = false
                if (!acties.zetBackupTerug(onMelding)) onMelding("Bestand kiezen lukt hier niet.")
            })
            GroteKnop("Nee, toch niet", onClick = { zekerTerug = false })
        }
    }

    Kaart(
        "🧭 Uit Kompas halen",
        "Kies je kompas-backup-….json. Open taken en ideeën gaan naar Onthoud (groep Kompas), wensen naar Wensen. Twee keer inlezen geeft geen dubbele.",
    ) {
        GroteKnop("Kompas-bestand kiezen", onClick = {
            if (!acties.leesKompas(onMelding)) onMelding("Bestand kiezen lukt hier niet.")
        })
    }
}

@Composable
private fun Kaart(titel: String, uitleg: String? = null, inhoud: @Composable () -> Unit) {
    Column(
        Modifier
            .fillMaxWidth()
            .klei(Kleur.Kaart, RoundedCornerShape(30.dp), Kleur.KaartSchaduw)
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Tekst(titel, 22.sp)
        if (uitleg != null) Tekst(uitleg, 17.sp, dikte = FontWeight.Bold, kleur = Kleur.InktGrijs)
        inhoud()
    }
}
