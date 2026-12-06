package nl.odelia.dashboard.ui.geld

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import nl.odelia.dashboard.logica.Geld
import nl.odelia.dashboard.logica.GeldBoek
import nl.odelia.dashboard.logica.GeldData
import nl.odelia.dashboard.logica.GeldGrafiek
import nl.odelia.dashboard.logica.VerschilNaar
import nl.odelia.dashboard.ui.AppActies
import nl.odelia.dashboard.ui.onderdelen.Tekst
import nl.odelia.dashboard.ui.onderdelen.Venster

/** "Alle potjes ▾": kies welk potje bovenaan en in de ring staat. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun PotjeKeuzeVenster(data: GeldData, gekozen: String?, onKies: (String?) -> Unit, onSluit: () -> Unit) {
    var keuze by remember { mutableStateOf(gekozen) }
    Venster("Welk potje?", onSluit, onKlaar = { onKies(keuze) }) {
        FlowRow(
            Modifier.widthIn(max = 420.dp).heightIn(max = 460.dp).verticalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Chip("💰 Alle potjes", keuze == null, { keuze = null })
            data.potjes.forEach { p -> Chip("${p.emoji} ${p.naam}", keuze == p.id, { keuze = p.id }) }
        }
    }
}

/**
 * ✏️ Totaal aanpassen: typ wat er echt op de bank staat. De app rekent het verschil uit,
 * en Odelia kiest elke keer waar dat heen gaat (gekozen 6 dec 2026). Inkomsten staat al klaar.
 * Het telt niet als inkomen of uitgave: alleen de bedragen in de potjes schuiven (`GeldGrafiek.zetTotaal`).
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun TotaalVenster(data: GeldData, acties: AppActies, onMelding: (String) -> Unit, onSluit: () -> Unit) {
    var tekst by remember { mutableStateOf(invulTekst(data.totaal)) }
    val start = GeldBoek.lossePotjes(data).firstOrNull()?.id ?: data.potjes.firstOrNull()?.id
    var naar by remember { mutableStateOf<VerschilNaar?>(start?.let { VerschilNaar.NaarPotje(it) }) }
    val nieuw = Geld.leesBedrag(tekst)
    val verschil = nieuw?.let { it - data.totaal }

    Venster("✏️ Totaal aanpassen", onSluit, onKlaar = {
        val n = nieuw ?: return@Venster
        val waar = naar ?: return@Venster
        if (n != data.totaal) {
            acties.wijzigGeld { GeldGrafiek.zetTotaal(it, n, waar) }
            onMelding("Totaal is nu ${Geld.bedrag(n)}")
        }
        onSluit()
    }, klaarTekst = "Klaar") {
        Column(
            Modifier.widthIn(max = 420.dp).heightIn(max = 520.dp).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            GeldKopje("Wat staat er echt op de bank?")
            BedragVeld(tekst, { tekst = it }, "Nieuw totaal", maat = 34.sp, breed = 200.dp)
            when {
                verschil == null -> Tekst("Typ een bedrag, bijv. 1250,00", 15.sp, dikte = FontWeight.Bold, kleur = Grijs)
                verschil == 0L -> Tekst("Dat is precies wat er in de app staat. 👍", 15.sp, dikte = FontWeight.Bold, kleur = BruinZacht)
                else -> {
                    Tekst(
                        "Dat is ${Geld.bedrag(kotlin.math.abs(verschil))} ${if (verschil > 0) "meer" else "minder"} dan in de app.",
                        16.sp, kleur = Bruin, uitlijning = TextAlign.Start,
                    )
                    GeldKopje("Waar moet het verschil heen?")
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        data.potjes.forEach { p ->
                            val k = VerschilNaar.NaarPotje(p.id)
                            Chip("${p.emoji} ${p.naam}", naar == k, { naar = k })
                        }
                        Chip("🔀 Verdelen", naar == VerschilNaar.Verdelen, { naar = VerschilNaar.Verdelen })
                    }
                    if (naar == VerschilNaar.Verdelen) {
                        Tekst("Verdelen gaat met je procenten (Vrije geld, Investeren, …).", 14.sp, dikte = FontWeight.Bold, kleur = Grijs)
                    }
                }
            }
        }
    }
}
