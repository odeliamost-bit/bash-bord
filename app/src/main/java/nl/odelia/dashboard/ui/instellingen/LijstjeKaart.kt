package nl.odelia.dashboard.ui.instellingen

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import nl.odelia.dashboard.ui.SyncStaat
import nl.odelia.dashboard.ui.onderdelen.Schakelaar
import nl.odelia.dashboard.ui.onderdelen.Tekst
import nl.odelia.dashboard.ui.onderdelen.klei
import nl.odelia.dashboard.ui.theme.Kleur

/** 🎁 Knop: Claude-project "Lijstje" mag de wensen lezen en nieuwe toevoegen. Standaard uit. Alleen als de sync werkt. */
@Composable
fun LijstjeKaart(sync: SyncStaat, onZet: (Boolean) -> Unit) {
    if (sync.email == null || sync.zinNodig) return
    Column(
        Modifier
            .fillMaxWidth()
            .klei(Kleur.Kaart, RoundedCornerShape(26.dp), Kleur.KaartSchaduw, hoogte = 8.dp)
            .padding(horizontal = 18.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(
            Modifier
                .fillMaxWidth()
                .heightIn(min = 56.dp)
                .clip(RoundedCornerShape(16.dp))
                .toggleable(sync.lijstje, role = Role.Switch, onValueChange = onZet),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Tekst("🎁", 28.sp)
            Tekst("Lijstje mag meelezen", 17.sp, Modifier.weight(1f), kleur = Kleur.Inkt)
            Schakelaar(sync.lijstje)
        }
        Tekst(
            if (sync.lijstje) "Aan. Je Claude-project Lijstje ziet je wensen en kan nieuwe toevoegen. Die komen erbij als je de app opent."
            else "Zet je dit aan? Dan ziet je Claude-project Lijstje je wensen, en kan het nieuwe toevoegen.",
            15.sp, dikte = FontWeight.Bold, kleur = Kleur.InktZacht,
        )
        Tekst(
            if (sync.lijstje) "🔓 Je wensen staan nu online niet op slot. De rest wel. Zet je dit uit, dan gaat de open lijst weg."
            else "🔓 Je wensen staan dan online niet meer op slot. De rest blijft op slot.",
            15.sp, dikte = FontWeight.Bold, kleur = Kleur.InktZacht,
        )
    }
}
