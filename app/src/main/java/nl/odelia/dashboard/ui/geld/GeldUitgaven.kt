package nl.odelia.dashboard.ui.geld

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.time.LocalDate
import nl.odelia.dashboard.logica.BoekSoort
import nl.odelia.dashboard.logica.Geld
import nl.odelia.dashboard.logica.GeldBoek
import nl.odelia.dashboard.logica.GeldData
import nl.odelia.dashboard.logica.GeldPeriode
import nl.odelia.dashboard.ui.AppActies
import nl.odelia.dashboard.ui.onderdelen.Tekst
import nl.odelia.dashboard.ui.onderdelen.bol
import nl.odelia.dashboard.ui.theme.Kleur

/** Welke kant de ring laat zien. */
internal enum class RingSoort(val label: String, val soort: BoekSoort) { Uit("💸 Uitgaven", BoekSoort.Uit), In("💰 Inkomsten", BoekSoort.In) }

/**
 * Tab Overzicht (naar Odelia's voorbeeld-filmpje): wissel Uitgaven/Inkomsten, Dag/Week/Maand/Jaar met pijltjes,
 * de ring met het totaal in het midden, per categorie een regel met balkje en procent, en daaronder wat er gekocht is.
 * [potjeId] = alleen dat potje (bovenaan gekozen), `null` = alle potjes.
 */
@Composable
internal fun RingPaneel(data: GeldData, bank: nl.odelia.dashboard.logica.BankData, vandaag: LocalDate, potjeId: String?, acties: AppActies, onMelding: (String) -> Unit, onLees: (String) -> Unit) {
    var ring by remember { mutableStateOf(RingSoort.Uit) }
    var periode by remember { mutableStateOf(GeldPeriode.Maand) }
    var dag by remember { mutableStateOf(vandaag) }
    var weg by remember { mutableStateOf<String?>(null) }
    val totalen = Geld.perCategorie(data.boekingen, periode, dag, ring.soort, potjeId)
    val totaal = totalen.sumOf { it.cent }
    val periodeTekst = GeldBoek.periodeTekst(periode, dag)

    Paneel(ruimte = 14.dp, midden = true) {
        Segment(
            RingSoort.entries, ring, { it.label }, { ring = it },
            achter = Color.Transparent, uit = Kleur.KaartPil, maat = 16.sp, hoogte = 46.dp,
        )
        Segment(
            GeldPeriode.entries, periode, { it.name }, { periode = it; dag = vandaag },
            aan = SolidColor(Bruin), achter = Color.Transparent, uit = Kleur.KaartPil, maat = 15.sp, hoogte = 44.dp,
        )
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Pijl("‹", "Eerder") { dag = GeldBoek.schuif(periode, dag, -1) }
            Tekst(periodeTekst, 17.sp, Modifier.weight(1f), kleur = Bruin, uitlijning = androidx.compose.ui.text.style.TextAlign.Center)
            Pijl("›", "Later") { if (dag < vandaag) dag = minOf(GeldBoek.schuif(periode, dag, 1), vandaag) }
        }
        Box(Modifier.size(220.dp), contentAlignment = Alignment.Center) {
            Ring(totalen.map { Color(categorie(it.categorie).kleur) to it.cent }, Modifier.fillMaxSize())
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Tekst(if (ring == RingSoort.Uit) "uitgegeven" else "erbij", 15.sp, dikte = FontWeight.ExtraBold, kleur = BruinZacht)
                Tekst(Geld.bedrag(totaal), 28.sp, kleur = Bruin)
            }
        }
        Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            if (totalen.isEmpty()) {
                Tekst(
                    if (ring == RingSoort.Uit) "Nog niks uitgegeven in deze tijd." else "Nog niks erbij in deze tijd.",
                    16.sp, dikte = FontWeight.Bold, kleur = Grijs,
                )
            }
            totalen.forEach { t ->
                val c = categorie(t.categorie)
                Row(
                    Modifier.fillMaxWidth().heightIn(min = 56.dp).padding(vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Stip(c.emoji, Color(c.kleur).copy(alpha = 0.4f), maat = 42.dp)
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        Tekst(c.label, 16.sp, dikte = FontWeight.ExtraBold, kleur = Kleur.InktZacht, eenRegel = true)
                        Balkje(t.procent / 100f, Color(c.kleur))
                    }
                    // Bedrag rechts, procent eronder: zo blijft er plek voor de naam
                    Column(horizontalAlignment = Alignment.End) {
                        Tekst(Geld.bedrag(t.cent), 17.sp, kleur = Bruin, eenRegel = true)
                        Tekst("${t.procent}%", 13.sp, dikte = FontWeight.ExtraBold, kleur = Grijs)
                    }
                }
            }
        }
        Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            val dagen = GeldBoek.uitgavenPerDag(data.boekingen, periode, dag, ring.soort, potjeId)
            if (dagen.isNotEmpty()) Tekst(if (ring == RingSoort.Uit) "Wat heb ik gekocht?" else "Wat kwam erbij?", 19.sp, kleur = Bruin)
            dagen.forEach { d ->
                Tekst(GeldBoek.dagTekst(d.datum, vandaag), 15.sp, dikte = FontWeight.ExtraBold, kleur = BruinZacht)
                d.boekingen.forEach { b -> BoekingRegel(b, data, onClick = { weg = b.id }) }
            }
        }
    }
    weg?.let { id -> BoekingVenster(id, data, bank, acties, onMelding) { weg = null } }
}

/** Dun balkje onder een categorie: hoeveel procent van het totaal. */
@Composable
private fun Balkje(deel: Float, kleur: Color) {
    Box(Modifier.fillMaxWidth().height(9.dp).clip(CircleShape).background(Color(0xFFF1E4D6))) {
        Box(
            Modifier.fillMaxWidth(deel.coerceIn(0.02f, 1f)).height(9.dp).clip(CircleShape).background(kleur)
                .bol(CircleShape, licht = 0.5f, donker = 0.12f),
        )
    }
}

@Composable
private fun Pijl(teken: String, uitleg: String, onClick: () -> Unit) {
    Box(
        Modifier.size(48.dp).shadow(4.dp, CircleShape, ambientColor = Kleur.KaartSchaduw, spotColor = Kleur.KaartSchaduw)
            .clip(CircleShape).background(Kleur.KaartPil).bol(CircleShape, licht = 0.7f)
            .clickable(onClickLabel = uitleg, onClick = onClick)
            .semantics { contentDescription = uitleg },
        contentAlignment = Alignment.Center,
    ) { Tekst(teken, 22.sp, kleur = Color(0xFF7A4A38)) }
}

/** Dunne donut (zoals het eerste voorstel-plaatje): r80, dikte 20 op 210, ronde uiteinden, kleine gaatjes ertussen. */
@Composable
private fun Ring(delen: List<Pair<Color, Long>>, modifier: Modifier) {
    Canvas(modifier) {
        val dikte = size.minDimension * 20f / 210f
        val straal = size.minDimension * 80f / 210f
        val linksBoven = Offset(center.x - straal, center.y - straal)
        val boog = Size(straal * 2, straal * 2)
        drawCircle(Color(0xFFF1E4D6), radius = straal, style = Stroke(dikte))
        val som = delen.sumOf { it.second }.toFloat()
        if (som <= 0f) return@Canvas
        var start = -90f
        delen.forEach { (kleur, cent) ->
            val hoek = cent / som * 360f
            // Ronde uiteinden steken uit: het gaatje moet dus een halve dikte aan elke kant groter zijn.
            val gat = if (delen.size > 1) Math.toDegrees((dikte / straal).toDouble()).toFloat() + 3f else 0f
            if (hoek > gat) {
                drawArc(kleur, start + gat / 2, hoek - gat, useCenter = false, topLeft = linksBoven, size = boog, style = Stroke(dikte, cap = StrokeCap.Round))
            } else if (hoek > 0f) {
                drawArc(kleur, start + hoek / 2, 0.1f, useCenter = false, topLeft = linksBoven, size = boog, style = Stroke(dikte, cap = StrokeCap.Round))
            }
            start += hoek
        }
    }
}
