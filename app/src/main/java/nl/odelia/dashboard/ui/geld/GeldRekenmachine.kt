package nl.odelia.dashboard.ui.geld

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import nl.odelia.dashboard.logica.Geld
import nl.odelia.dashboard.logica.Rekenmachine
import nl.odelia.dashboard.ui.onderdelen.Tekst
import nl.odelia.dashboard.ui.onderdelen.Venster
import nl.odelia.dashboard.ui.onderdelen.bol
import nl.odelia.dashboard.ui.onderdelen.hoekVerloop
import nl.odelia.dashboard.ui.theme.Kleur

/**
 * 🧮-knopje naast een bedrag-vakje. Opent het rekenmachientje; de uitkomst gaat als tekst ("19,75") terug het vakje in.
 * [huidig] = wat er nu in het vakje staat (daar begint de som mee).
 */
@Composable
internal fun RekenKnop(huidig: String, onUitkomst: (String) -> Unit) {
    var open by remember { mutableStateOf(false) }
    Box(
        Modifier
            .size(52.dp)
            .shadow(4.dp, CircleShape, ambientColor = Kleur.KaartSchaduw, spotColor = Kleur.KaartSchaduw)
            .clip(CircleShape)
            .background(Kleur.KaartPil)
            .bol(CircleShape, licht = 0.7f)
            .clickable(onClickLabel = "Rekenmachine") { open = true }
            .semantics { contentDescription = "Rekenmachine" },
        contentAlignment = Alignment.Center,
    ) { Tekst("🧮", 24.sp) }
    if (open) {
        RekenVenster(huidig, onKlaar = { cent -> onUitkomst(invulTekst(cent)); open = false }, onSluit = { open = false })
    }
}

/** Het rekenmachientje: grote knoppen, de som bovenaan en meteen de uitkomst eronder. */
@Composable
internal fun RekenVenster(begin: String, onKlaar: (Long) -> Unit, onSluit: () -> Unit) {
    var som by remember { mutableStateOf(begin.filter { it.isDigit() || it == ',' }.trimEnd(',').removeSuffix(",00")) }
    val uit = Rekenmachine.centen(som)
    Venster("🧮 Rekenen", onSluit, onKlaar = { if (uit != null && uit >= 0) onKlaar(uit) }, klaarTekst = "Gebruik") {
        Column(Modifier.widthIn(max = 360.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            // Schermpje
            Column(
                Modifier
                    .fillMaxWidth()
                    .heightIn(min = 86.dp)
                    .background(Color.White, RoundedCornerShape(20.dp))
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                horizontalAlignment = Alignment.End,
            ) {
                Tekst(som.ifEmpty { "0" }, 26.sp, kleur = Bruin, uitlijning = TextAlign.End)
                Tekst(
                    when {
                        uit == null -> " "
                        uit < 0 -> "= ${Geld.bedrag(uit)} (min kan hier niet)"
                        else -> "= ${Geld.bedrag(uit)}"
                    },
                    18.sp, dikte = FontWeight.ExtraBold, kleur = if (uit != null && uit < 0) Color(0xFFC2453A) else GroenDonker,
                )
            }
            val rijen = listOf(
                listOf("7", "8", "9", "${Rekenmachine.DELEN}"),
                listOf("4", "5", "6", "${Rekenmachine.KEER}"),
                listOf("1", "2", "3", "${Rekenmachine.MIN}"),
                listOf("0", ",", "⌫", "${Rekenmachine.PLUS}"),
            )
            rijen.forEach { rij ->
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    rij.forEach { t -> RekenToets(t, Modifier.weight(1f)) { som = Rekenmachine.toets(som, t) } }
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                RekenToets("C", Modifier.weight(1f), uitleg = "Alles wissen") { som = "" }
            }
        }
    }
}

@Composable
private fun RekenToets(t: String, modifier: Modifier, uitleg: String = t, onClick: () -> Unit) {
    val teken = t.length == 1 && Rekenmachine.isTeken(t[0])
    val vorm = RoundedCornerShape(18.dp)
    Box(
        modifier
            .heightIn(min = 58.dp)
            .shadow(4.dp, vorm, ambientColor = Kleur.KaartSchaduw, spotColor = Kleur.KaartSchaduw)
            .clip(vorm)
            .background(if (teken) hoekVerloop(Kleur.KoraalLicht, Kleur.Koraal) else hoekVerloop(Color.White, Kleur.KaartPil))
            .bol(vorm, licht = 0.5f)
            .clickable(onClickLabel = uitleg, onClick = onClick)
            .semantics { contentDescription = uitleg },
        contentAlignment = Alignment.Center,
    ) { Tekst(t, 26.sp, kleur = if (teken) Color.White else Bruin) }
}
