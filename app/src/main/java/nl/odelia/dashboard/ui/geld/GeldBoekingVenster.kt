package nl.odelia.dashboard.ui.geld

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.time.LocalDate
import nl.odelia.dashboard.logica.Bank
import nl.odelia.dashboard.logica.BankData
import nl.odelia.dashboard.logica.BoekSoort
import nl.odelia.dashboard.logica.Geld
import nl.odelia.dashboard.logica.GeldBoek
import nl.odelia.dashboard.logica.GeldData
import nl.odelia.dashboard.ui.AppActies
import nl.odelia.dashboard.ui.onderdelen.Invoer
import nl.odelia.dashboard.ui.onderdelen.Schakelaar
import nl.odelia.dashboard.ui.onderdelen.Tekst
import nl.odelia.dashboard.ui.onderdelen.Venster
import nl.odelia.dashboard.ui.onderdelen.ZachteKnop
import nl.odelia.dashboard.ui.theme.Kleur

// Tik op een boeking in "Alles wat er gebeurde" (gewenst door Odelia, 13 dec 2026):
// naam of beschrijving, potje en soort aanpassen. Bij een 🔔-boeking (uit een ING-melding) ook:
// laten zien wat ING schreef, en "Onthoud voor deze winkel". De regels staan in logica/BankMelding.kt (Bank.pasAan).

/** Venster om een boeking aan te passen of weg te halen. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun BoekingVenster(id: String, data: GeldData, bank: BankData, acties: AppActies, onMelding: (String) -> Unit, onSluit: () -> Unit) {
    val b = data.boekingen.find { it.id == id } ?: return onSluit()
    val melding = Bank.uitMelding(b)
    val spoor = Bank.spoor(bank, b.id)
    val begin = if (melding) Bank.losseNaam(b).takeIf { it != "Onbekend" }.orEmpty() else b.notitie.orEmpty()
    var naam by remember { mutableStateOf(begin) }
    var potjeId by remember { mutableStateOf(b.potjeId) }
    var cat by remember { mutableStateOf(b.categorie) }
    val kanOnthouden = melding && b.soort != BoekSoort.Over && !spoor?.sleutel.isNullOrEmpty()
    var onthoud by remember { mutableStateOf(kanOnthouden) }
    var vraagWeg by remember { mutableStateOf(false) }

    if (vraagWeg) {
        WegVenster(b.id, data, acties, onMelding, onSluit = { vraagWeg = false }, klaar = onSluit)
        return
    }

    Venster("✏️ Aanpassen", onSluit, onKlaar = {
        acties.pasBoekingAan(b.id, naam, potjeId, cat, kanOnthouden && onthoud) { ook ->
            onMelding(
                when {
                    ook > 0 -> "✓ Aangepast en onthouden. Nog $ook van deze winkel ook aangepast."
                    ook == 0 -> "✓ Aangepast en onthouden"
                    else -> "✓ Aangepast"
                },
            )
        }
        onSluit()
    }, klaarTekst = "Bewaar") {
        Column(
            Modifier.widthIn(max = 440.dp).heightIn(max = 560.dp).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            val teken = if (b.soort == BoekSoort.In) "+ " else ""
            Tekst(
                "$teken${Geld.bedrag(b.cent)} · ${GeldBoek.dagTekst(b.datum, LocalDate.now())}",
                20.sp, Modifier.fillMaxWidth(), kleur = if (b.soort == BoekSoort.In) GroenDonker else Bruin, uitlijning = TextAlign.Center,
            )

            if (melding) IngTekst(spoor?.tekst)

            GeldKopje("📝 Naam of beschrijving")
            Invoer(naam, { naam = it.take(40) }, if (melding) "Bijv. Albert Heijn" else "Bijv. cadeautje voor oma")

            if (b.soort != BoekSoort.Over) {
                GeldKopje(if (b.soort == BoekSoort.In) "🫙 In welk potje?" else "🫙 Uit welk potje?")
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    data.potjes.forEach { p -> Chip("${p.emoji} ${p.naam}".trim(), potjeId == p.id, { potjeId = p.id }) }
                }
                GeldKopje("🏷️ Wat voor soort?")
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Geld.categorieen(b.soort).forEach { c -> Chip("${c.emoji} ${c.label}", cat == c.id, { cat = c.id }) }
                }
            }

            if (melding && b.soort != BoekSoort.Over) {
                if (kanOnthouden) {
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .background(Color.White, RoundedCornerShape(22.dp))
                            .toggleable(value = onthoud, role = Role.Switch, onValueChange = { onthoud = it })
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Tekst("🧠 Onthoud voor deze winkel", 16.sp, kleur = Bruin)
                            Tekst("Volgende keer gaat het vanzelf. Andere boekingen van deze winkel pas ik ook aan.", 13.sp, dikte = FontWeight.Bold, kleur = Grijs)
                        }
                        Schakelaar(onthoud)
                    }
                } else if (spoor != null) {
                    Tekst("🧠 Onthouden lukt hier niet: in de tekst van ING staat geen winkel.", 13.sp, dikte = FontWeight.Bold, kleur = Grijs)
                }
            }

            ZachteKnop("🗑️ Weghalen", { vraagWeg = true }, Modifier.fillMaxWidth(), kleur = Kleur.KoraalDiep)
        }
    }
}

/** Wat ING zelf schreef, in een wit vakje. Zo zie je waar het geld vandaan kwam of heen ging. */
@Composable
internal fun IngTekst(tekst: String?) {
    Column(
        Modifier.fillMaxWidth().background(Color.White, RoundedCornerShape(22.dp)).padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Tekst("🏦 ING schreef:", 14.sp, kleur = BruinZacht)
        if (tekst.isNullOrBlank()) {
            Tekst("Dat weet ik niet meer. Deze boeking is van vóór versie 0.30.", 14.sp, dikte = FontWeight.Bold, kleur = Grijs)
        } else {
            Tekst(tekst, 15.sp, dikte = FontWeight.Bold, kleur = Kleur.InktZacht)
        }
    }
}

/** Nog één keer vragen voor het weghalen. */
@Composable
private fun WegVenster(id: String, data: GeldData, acties: AppActies, onMelding: (String) -> Unit, onSluit: () -> Unit, klaar: () -> Unit) {
    val b = data.boekingen.find { it.id == id } ?: return klaar()
    Venster("Weghalen?", onSluit, onKlaar = {
        acties.wijzigGeld { GeldBoek.verwijder(it, id) }
        onMelding("Weggehaald")
        klaar()
    }, klaarTekst = "Weg") {
        Tekst(
            "${b.notitie ?: categorie(b.categorie).label}: ${Geld.bedrag(b.cent)}",
            18.sp, dikte = FontWeight.ExtraBold, kleur = Kleur.InktZacht, uitlijning = TextAlign.Center,
        )
    }
}
