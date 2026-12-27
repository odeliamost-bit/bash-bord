package nl.odelia.dashboard.ui.onderdelen

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import nl.odelia.dashboard.logica.InstellingenData
import nl.odelia.dashboard.ui.theme.Kleur

/** Eén naam invullen. De knop Bewaar komt pas als er iets veranderd is. */
@Composable
fun NaamVeld(titel: String, hint: String, waarde: String, modifier: Modifier = Modifier, onBewaar: (String) -> Unit) {
    var typ by rememberSaveable(waarde) { mutableStateOf(waarde) }
    val schoon = InstellingenData.schoneNaam(typ)
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Tekst(titel, 16.sp, kleur = Kleur.InktZacht)
        Invoer(typ, onWijzig = { typ = it }, hint = hint)
        if (schoon != waarde) GroteKnop("Bewaar", onClick = { onBewaar(schoon) })
    }
}
