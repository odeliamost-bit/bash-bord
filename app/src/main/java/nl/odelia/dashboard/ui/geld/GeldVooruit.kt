package nl.odelia.dashboard.ui.geld

import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.time.LocalDate
import java.util.UUID
import nl.odelia.dashboard.logica.BoekSoort
import nl.odelia.dashboard.logica.Geld
import nl.odelia.dashboard.logica.GeldData
import nl.odelia.dashboard.logica.VasteLast
import nl.odelia.dashboard.logica.Vooruit
import nl.odelia.dashboard.ui.AppActies
import nl.odelia.dashboard.ui.onderdelen.Invoer
import nl.odelia.dashboard.ui.onderdelen.Keuze
import nl.odelia.dashboard.ui.onderdelen.Tekst
import nl.odelia.dashboard.ui.onderdelen.ZachteKnop

/** ⚠️ Waarschuwing: een potje kan de vaste lasten van de komende maand niet betalen. Ook op Thuis. */
@Composable
fun VasteLastenWaarschuwing(data: GeldData, vandaag: LocalDate) {
    Vooruit.waarschuwingen(data, vandaag).forEach { w ->
        Tekst(
            "⚠️ ${w.potje.emoji} ${w.potje.naam} heeft ${Geld.bedrag(w.saldo)}, maar de vaste lasten tot ${w.eerste.plusDays(30).dayOfMonth}-${w.eerste.plusDays(30).monthValue} kosten ${Geld.bedrag(w.nodig)}. Zet er ${Geld.bedrag(w.nodig - w.saldo)} bij.",
            15.sp, kleur = Color(0xFFB4442E),
        )
    }
}

/**
 * 📅 Vaste betalingen: wat komt eraan, en kan het potje het betalen?
 * Dec 2026 (gewenst door Odelia): met "🔁 Vanzelf" boekt de app hem elke maand zelf op de gekozen dag (`Vooruit.boekVast`).
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun VasteLastenKaart(data: GeldData, vandaag: LocalDate, acties: AppActies) {
    var naam by remember { mutableStateOf("") }
    var bedrag by remember { mutableStateOf("") }
    var dag by remember { mutableStateOf("") }
    var pot by remember { mutableStateOf("vast") }
    var soort by remember { mutableStateOf(BoekSoort.Uit) }
    var vanzelf by remember { mutableStateOf(true) }
    var nieuw by remember { mutableStateOf(false) }
    Paneel {
        GeldKopje("📅 Vaste betalingen")
        VasteLastenWaarschuwing(data, vandaag)
        val komend = Vooruit.komend(data.vasteLasten, vandaag)
        if (data.vasteLasten.isEmpty()) {
            Tekst("Nog niks. Voeg bijv. huur of je telefoon toe. Met 🔁 Vanzelf boekt de app hem elke maand zelf.", 15.sp, dikte = FontWeight.Bold, kleur = BruinZacht)
        } else {
            Tekst("Komende maand:", 15.sp, dikte = FontWeight.Bold, kleur = BruinZacht)
            komend.forEach { k ->
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Tekst("${k.datum.dayOfMonth}-${k.datum.monthValue}  ${k.last.naam}", 15.sp, Modifier.weight(1f), kleur = Bruin)
                    val teken = if (k.last.soort == BoekSoort.In) "+ " else ""
                    Tekst(teken + Geld.bedrag(k.last.cent), 15.sp, kleur = if (k.last.soort == BoekSoort.In) Groen else Bruin)
                }
            }
            Tekst("Alle vaste betalingen:", 15.sp, dikte = FontWeight.Bold, kleur = BruinZacht)
            data.vasteLasten.forEach { v ->
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    val pijl = if (v.ing != null) "🔔" else if (v.soort == BoekSoort.In) "💰" else "💸"
                    Tekst("$pijl ${data.potje(v.potjeId)?.emoji ?: "•"} ${v.naam} · elke ${v.dag}e", 14.sp, Modifier.weight(1f), dikte = FontWeight.Bold, kleur = BruinZacht)
                    Chip(if (v.vanzelf) "🔁 Vanzelf" else "✋ Zelf", v.vanzelf, {
                        acties.wijzigGeld { d -> d.copy(vasteLasten = d.vasteLasten.map { if (it.id == v.id) Vooruit.zetVanzelf(it, !v.vanzelf, vandaag) else it }) }
                    })
                    ZachteKnop("✕", { acties.wijzigGeld { d -> Vooruit.gooiVastWeg(d, v.id) } })
                }
            }
            if (data.vasteLasten.any { it.vanzelf }) {
                Tekst("Boekt een ING-melding hem al? Zet hem dan op ✋ Zelf, anders telt hij dubbel.", 13.sp, dikte = FontWeight.Bold, kleur = Grijs)
            }
            if (data.vasteLasten.any { it.ing != null }) {
                Tekst("🔔 = vanzelf gevonden in je ING-meldingen (kwam elke maand terug). ING boekt hem al, dus hij staat op ✋ Zelf.", 13.sp, dikte = FontWeight.Bold, kleur = Grijs)
            }
        }
        if (!nieuw) {
            ZachteKnop("➕ Vaste betaling", { nieuw = true })
        } else {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Chip("💸 Eraf (bijv. huur)", soort == BoekSoort.Uit, { soort = BoekSoort.Uit })
                Chip("💰 Erbij (bijv. loon)", soort == BoekSoort.In, {
                    soort = BoekSoort.In
                    if (pot == "vast") data.potjes.firstOrNull { it.id == "inkomsten" }?.let { pot = it.id }
                })
            }
            Invoer(naam, { naam = it }, if (soort == BoekSoort.In) "Naam, bijv. Loon" else "Naam, bijv. Huur")
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Box(Modifier.weight(1f)) { Invoer(bedrag, { bedrag = it }, "Bedrag, bijv. 12,50", toetsen = KeyboardType.Decimal) }
                RekenKnop(bedrag) { bedrag = it }
            }
            Invoer(dag, { dag = it.filter(Char::isDigit).take(2) }, "Dag van de maand (1–28)", toetsen = KeyboardType.Number)
            Tekst(if (soort == BoekSoort.In) "In welk potje?" else "Uit welk potje?", 15.sp, dikte = FontWeight.Bold, kleur = BruinZacht)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                data.potjes.forEach { p -> Keuze("${p.emoji} ${p.naam}", pot == p.id, { pot = p.id }) }
            }
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Chip("🔁 Vanzelf boeken", vanzelf, { vanzelf = true })
                Chip("✋ Ik boek zelf", !vanzelf, { vanzelf = false })
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                ZachteKnop("Annuleer", { nieuw = false })
                ZachteKnop("✅ Bewaar", {
                    val c = Geld.leesBedrag(bedrag)
                    val d = dag.toIntOrNull()
                    if (naam.isNotBlank() && c != null && c > 0 && d != null && d in 1..28) {
                        val v = Vooruit.zetVanzelf(VasteLast(UUID.randomUUID().toString(), naam.trim(), c, d, pot, soort = soort), vanzelf, vandaag)
                        acties.wijzigGeld { g -> g.copy(vasteLasten = g.vasteLasten + v) }
                        naam = ""; bedrag = ""; dag = ""; nieuw = false
                    }
                })
            }
        }
    }
}
