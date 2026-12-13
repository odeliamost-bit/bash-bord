package nl.odelia.dashboard.ui.thuis

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import nl.odelia.dashboard.logica.Overzicht
import nl.odelia.dashboard.ui.AppActies
import nl.odelia.dashboard.ui.AppStaat
import nl.odelia.dashboard.ui.Plek
import nl.odelia.dashboard.ui.Scherm
import nl.odelia.dashboard.ui.onderdelen.Icoon
import nl.odelia.dashboard.ui.onderdelen.Icoontjes
import nl.odelia.dashboard.ui.onderdelen.Tekst
import nl.odelia.dashboard.ui.onderdelen.Vorm
import nl.odelia.dashboard.ui.onderdelen.glans
import nl.odelia.dashboard.ui.onderdelen.hoekVerloop
import nl.odelia.dashboard.ui.theme.Kleur

enum class Tab(val label: String) {
    Vandaag("Vandaag"),
    Werk("Werk"),
    Onthoud("Onthoud"),
}

/** Hoofdscherm (ontwerp/Main.dc.html), zonder de onderbalk: we gebruiken de zijbalk. */
@Composable
fun ThuisScherm(
    staat: AppStaat,
    acties: AppActies,
    tab: Tab,
    onTab: (Tab) -> Unit,
    onVoorlezen: (String) -> Unit,
    onMelding: (String) -> Unit,
    onGaNaar: (Scherm) -> Unit,
    onPlek: (Plek) -> Unit,
    modifier: Modifier = Modifier,
) {
    val nu = staat.nu
    val groet = groet(nu)
    val onder = onderregel(nu)
    // Eigen plantje: opnieuw laden als ze er net een koos.
    var plantjeVersie by remember { mutableIntStateOf(0) }
    val plantje = remember(plantjeVersie) { acties.laadPlantje() }
    // Eigen meisje (zelf gekozen bij Instellingen). Geen? Dan het oude meisje.
    val meisje = remember { acties.laadMeisje() }

    Box(modifier.fillMaxSize().verticalScroll(rememberScrollState()), contentAlignment = Alignment.TopCenter) {
        Column(
            Modifier
                .widthIn(max = 560.dp)
                .fillMaxWidth()
                .padding(start = 8.dp, end = 16.dp, top = 24.dp, bottom = 40.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            Bovenbalk(datumTekst(nu))
            WelkomKaart(groet, onder, plantje, meisje, onKiesPlantje = {
                val kan = acties.kiesFoto { pad -> if (pad != null) acties.zetPlantje(pad) { plantjeVersie++ } }
                if (!kan) onMelding("Foto kiezen lukte niet.")
            })
            Tabjes(tab, onTab)
            when (tab) {
                Tab.Vandaag -> VandaagTab(staat, acties, onGaNaar)
                Tab.Werk -> WerkTab(staat, acties, onGaNaar)
                Tab.Onthoud -> OnthoudTab(staat, acties, onGaNaar)
            }
            if (staat.instellingen.tegels.isNotEmpty()) SnelNaar(staat.instellingen.tegels, onGaNaar, onPlek, onLink = { if (!acties.openLink(it)) onMelding("Chrome openen lukte niet.") })
        }
    }
}

/** Bovenaan: "Dashboard" en de datum. Rondje en belletje zijn weg (Thuis rustiger, dec 2026). */
@Composable
private fun Bovenbalk(datum: String) {
    Column(Modifier.padding(start = 8.dp)) {
        Tekst("Dashboard", 26.sp, regel = 29.sp)
        Tekst(datum, 16.sp, dikte = FontWeight.Bold, kleur = Kleur.InktZacht)
    }
}

@Composable
private fun Tabjes(gekozen: Tab, onKies: (Tab) -> Unit) {
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        // Op een smalle telefoon past icoon + woord niet naast elkaar: dan onder elkaar.
        val smal = maxWidth < 340.dp
        Row(
            Modifier
                .fillMaxWidth()
                .background(Kleur.Kaart.copy(alpha = 0.7f), CircleShape)
                .border(1.dp, Color.White.copy(alpha = 0.7f), CircleShape)
                .padding(6.dp),
            horizontalArrangement = Arrangement.spacedBy(if (smal) 4.dp else 8.dp),
        ) {
            Tab.entries.forEach { t ->
                val aan = t == gekozen
                val icoon: List<Vorm> = when (t) {
                    Tab.Vandaag -> Icoontjes.tabVandaag
                    Tab.Werk -> Icoontjes.tabWerk
                    Tab.Onthoud -> Icoontjes.tabOnthoud
                }
                Box(
                    Modifier
                        .weight(1f)
                        .heightIn(min = if (smal) 60.dp else 52.dp)
                        .then(
                            if (aan) {
                                Modifier
                                    .shadow(6.dp, CircleShape, ambientColor = Kleur.KaartSchaduw, spotColor = Kleur.KaartSchaduw)
                                    .background(Kleur.Kaart, CircleShape)
                                    .glans(CircleShape, licht = 0.9f, donker = 0f)
                            } else {
                                Modifier
                            },
                        )
                        .clip(CircleShape)
                        .selectable(selected = aan, onClick = { onKies(t) }, role = Role.Tab),
                    contentAlignment = Alignment.Center,
                ) {
                    val kleur = if (aan) Kleur.Inkt else Kleur.InktZacht
                    if (smal) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(vertical = 6.dp)) {
                            Icoon(icoon, 22.dp)
                            Tekst(t.label, 15.sp, kleur = kleur, eenRegel = true)
                        }
                    } else {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icoon(icoon, 22.dp)
                            Tekst(t.label, 17.sp, kleur = kleur, eenRegel = true)
                        }
                    }
                }
            }
        }
    }
}
