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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.time.LocalDate
import nl.odelia.dashboard.logica.BoekSoort
import nl.odelia.dashboard.logica.Boeking
import nl.odelia.dashboard.logica.Geld
import nl.odelia.dashboard.logica.GeldBoek
import nl.odelia.dashboard.logica.GeldData
import nl.odelia.dashboard.ui.AppActies
import nl.odelia.dashboard.ui.onderdelen.Tekst
import nl.odelia.dashboard.ui.onderdelen.Venster

/**
 * 🔁 Overboeken tussen potjes (gewenst door Odelia, 7 dec 2026): Van 🫙 → Naar 🫙 + bedrag (met 🧮).
 * Het telt niet als uitgave of inkomen: het geld schuift alleen van het ene potje naar het andere.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun OverboekVenster(
    data: GeldData,
    vandaag: LocalDate,
    acties: AppActies,
    onMelding: (String) -> Unit,
    onSluit: () -> Unit,
) {
    var van by remember { mutableStateOf<String?>(null) }
    var naar by remember { mutableStateOf<String?>(null) }
    var tekst by remember { mutableStateOf("") }
    val cent = Geld.leesBedrag(tekst)

    Venster("🔁 Overboeken", onSluit, onKlaar = {
        val c = cent
        val bron = van
        val doel = naar
        when {
            bron == null -> return@Venster onMelding("Kies eerst: van welk potje?")
            doel == null || doel == bron -> return@Venster onMelding("Kies naar welk potje")
            c == null || c <= 0L -> return@Venster onMelding("Typ eerst een bedrag")
        }
        val b = Boeking(
            id = GeldBoek.nieuwId(),
            soort = BoekSoort.Over,
            cent = c!!,
            potjeId = bron!!,
            categorie = OVERBOEKEN,
            datum = vandaag,
            naarPotjeId = doel,
        )
        acties.wijzigGeld { GeldBoek.voegToe(it, b) }
        val a = data.potje(bron)
        val n = data.potje(doel)
        onMelding("✓ ${Geld.bedrag(c)} van ${a?.naam ?: "?"} naar ${n?.naam ?: "?"}")
        onSluit()
    }, klaarTekst = "Klaar") {
        Column(
            Modifier.widthIn(max = 440.dp).heightIn(max = 560.dp).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            GeldKopje("🫙 Van welk potje?")
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                data.potjes.forEach { p ->
                    Chip("${p.emoji} ${p.naam}", van == p.id, {
                        van = p.id
                        if (naar == p.id) naar = null
                    })
                }
            }
            van?.let { id ->
                Tekst("Er zit nu ${Geld.bedrag(data.saldo(id))} in.", 15.sp, dikte = FontWeight.Bold, kleur = BruinZacht)
            }
            GeldKopje("➡️ Naar welk potje?")
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                data.potjes.filter { it.id != van }.forEach { p ->
                    Chip("${p.emoji} ${p.naam}", naar == p.id, { naar = p.id })
                }
            }
            GeldKopje("💶 Hoeveel?")
            BedragVeld(tekst, { tekst = it }, "Bedrag om over te boeken", maat = 34.sp, breed = 160.dp)
            val bron = van?.let { data.saldo(it) }
            if (bron != null && bron > 0) {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Chip("Alles (${Geld.bedrag(bron)})", cent == bron, { tekst = invulTekst(bron) })
                }
            }
            if (bron != null && cent != null && cent > bron) {
                Tekst("⚠️ Er zit maar ${Geld.bedrag(bron)} in. Het potje komt dan onder nul.", 14.sp, dikte = FontWeight.Bold, kleur = Grijs)
            }
        }
    }
}
