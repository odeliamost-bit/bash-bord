package nl.odelia.dashboard.ui.geld

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.time.LocalDate
import nl.odelia.dashboard.logica.Geld
import nl.odelia.dashboard.logica.GeldData
import nl.odelia.dashboard.logica.GeldGrafiek
import nl.odelia.dashboard.logica.GeldPeriode
import nl.odelia.dashboard.ui.AppActies
import nl.odelia.dashboard.ui.AppStaat
import nl.odelia.dashboard.ui.onderdelen.Tekst
import nl.odelia.dashboard.ui.onderdelen.bol
import nl.odelia.dashboard.ui.theme.Kleur

private val ErbijKleur = Color(0xFF6FAE84)
private val ErafKleur = Color(0xFFF49A8E)
private val OverigKleur = Color(0xFFD9CFC6)

/** Tab 📊 Grafiek: erbij en eraf per week/maand/jaar, waar het geld heen ging, en uren en loon. */
@Composable
internal fun GrafiekPaneel(data: GeldData, vandaag: LocalDate, staat: AppStaat, acties: AppActies) {
    var stap by remember { mutableStateOf(GeldPeriode.Maand) }
    Column(verticalArrangement = Arrangement.spacedBy(18.dp)) {
        Segment(
            listOf(GeldPeriode.Week, GeldPeriode.Maand, GeldPeriode.Jaar), stap, { "per " + it.name.lowercase() }, { stap = it },
            aan = SolidColor(Bruin), achter = Color(0xB3FBF3EA), uit = Color.Transparent, maat = 15.sp, hoogte = 46.dp,
        )
        val paren = GeldGrafiek.erbijEraf(data.boekingen, stap, vandaag)
        Paneel {
            GeldKopje("⚖️ Erbij en eraf")
            ErbijErafStaven(paren)
            Legenda(listOf("Erbij" to ErbijKleur, "Eraf" to ErafKleur))
            val nu = paren.last()
            Tekst(
                "Deze ${stap.name.lowercase()}: + ${Geld.bedrag(nu.erbij)} erbij, − ${Geld.bedrag(nu.eraf)} eraf",
                14.sp, dikte = FontWeight.Bold, kleur = BruinZacht,
            )
        }
        val stapels = GeldGrafiek.stapels(data.boekingen, stap, vandaag)
        Paneel {
            GeldKopje("🧺 Waar ging het heen?")
            if (stapels.all { it.totaal == 0L }) {
                Tekst("Nog geen uitgaven in deze tijd.", 15.sp, dikte = FontWeight.Bold, kleur = Grijs)
            } else {
                StapelStaven(stapels)
                Legenda(GeldGrafiek.legenda(stapels).map { c -> if (c == GeldGrafiek.OVERIG) "Overig" to OverigKleur else categorie(c).let { it.label to Color(it.kleur) } })
            }
        }
        UrenKaart(staat, acties)
    }
}

private const val HOOGTE = 140

/** Per periode twee ronde staafjes naast elkaar: groen erbij, koraal eraf. */
@Composable
private fun ErbijErafStaven(paren: List<nl.odelia.dashboard.logica.ErbijEraf>) {
    val max = paren.maxOfOrNull { maxOf(it.erbij, it.eraf) }?.takeIf { it > 0 } ?: 1L
    Row(
        Modifier.fillMaxWidth().semantics {
            contentDescription = paren.joinToString { "${it.label}: erbij ${Geld.bedrag(it.erbij)}, eraf ${Geld.bedrag(it.eraf)}" }
        },
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.Bottom,
    ) {
        paren.forEach { p ->
            Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                Row(Modifier.height(HOOGTE.dp), horizontalArrangement = Arrangement.spacedBy(3.dp), verticalAlignment = Alignment.Bottom) {
                    Staaf(p.erbij.toFloat() / max, ErbijKleur)
                    Staaf(p.eraf.toFloat() / max, ErafKleur)
                }
                Tekst(p.label, 12.sp, dikte = FontWeight.Bold, kleur = BruinZacht, uitlijning = TextAlign.Center, eenRegel = true)
            }
        }
    }
}

@Composable
private fun Staaf(deel: Float, kleur: Color) {
    val vorm = RoundedCornerShape(topStart = 9.dp, topEnd = 9.dp, bottomStart = 4.dp, bottomEnd = 4.dp)
    Box(
        Modifier
            .width(16.dp)
            .fillMaxHeight(deel.coerceIn(0.03f, 1f))
            .shadow(3.dp, vorm, ambientColor = kleur, spotColor = kleur)
            .background(kleur, vorm)
            .bol(vorm, licht = 0.5f, donker = 0.14f),
    )
}

/** Uitgaven per periode, gestapeld per categorie (grootste onderaan). */
@Composable
private fun StapelStaven(stapels: List<nl.odelia.dashboard.logica.Stapel>) {
    val max = stapels.maxOfOrNull { it.totaal }?.takeIf { it > 0 } ?: 1L
    Row(
        Modifier.fillMaxWidth().semantics {
            contentDescription = stapels.joinToString { "${it.label}: ${Geld.bedrag(it.totaal)}" }
        },
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.Bottom,
    ) {
        stapels.forEach { s ->
            Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                Column(
                    Modifier.height(HOOGTE.dp).width(26.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp, Alignment.Bottom),
                ) {
                    // Bovenste blokje eerst, grootste categorie onderaan
                    s.delen.reversed().forEach { (cat, cent) ->
                        val kleur = if (cat == GeldGrafiek.OVERIG) OverigKleur else Color(categorie(cat).kleur)
                        val vorm = RoundedCornerShape(6.dp)
                        Box(
                            Modifier
                                .fillMaxWidth()
                                .height(((HOOGTE - 2 * s.delen.size) * cent.toFloat() / max).coerceAtLeast(4f).dp)
                                .background(kleur, vorm)
                                .bol(vorm, licht = 0.5f, donker = 0.12f),
                        )
                    }
                }
                Tekst(s.label, 12.sp, dikte = FontWeight.Bold, kleur = BruinZacht, uitlijning = TextAlign.Center, eenRegel = true)
            }
        }
    }
}

/** Legenda met vierkantjes (zoals de uren-ring). */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun Legenda(items: List<Pair<String, Color>>) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        items.forEach { (naam, kleur) ->
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Box(Modifier.size(12.dp).background(kleur, RoundedCornerShape(3.dp)))
                Tekst(naam, 13.sp, dikte = FontWeight.Bold, kleur = Kleur.InktZacht)
            }
        }
    }
}
