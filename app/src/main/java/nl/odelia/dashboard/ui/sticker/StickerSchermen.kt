package nl.odelia.dashboard.ui.sticker

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import nl.odelia.dashboard.logica.StickerBericht
import nl.odelia.dashboard.ui.onderdelen.Tekst
import nl.odelia.dashboard.ui.onderdelen.ZachteKnop
import nl.odelia.dashboard.ui.onderdelen.klei
import nl.odelia.dashboard.ui.theme.Kleur
import nl.odelia.dashboard.ui.theme.Pastels

/** Groot bericht na een tik op de sticker: groen = ingeklokt, roze = uitgeklokt. */
@Composable
fun StickerBerichtScherm(bericht: StickerBericht?, onKlaar: () -> Unit, onOpen: () -> Unit) {
    Box(Modifier.fillMaxSize().background(Kleur.Achtergrond).padding(24.dp), contentAlignment = Alignment.Center) {
        if (bericht == null) return@Box
        val pastel = if (bericht.isIn) Pastels.Salie else Pastels.Roze
        Column(
            Modifier
                .widthIn(max = 480.dp)
                .fillMaxWidth()
                .klei(Kleur.Kaart, RoundedCornerShape(30.dp), Kleur.KaartSchaduw)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 22.dp, vertical = 32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(18.dp),
        ) {
            Box(Modifier.size(140.dp).background(pastel.donker, CircleShape), contentAlignment = Alignment.Center) {
                Tekst(if (bericht.isIn) "IN" else "UIT", 44.sp, kleur = Color.White)
            }
            Tekst(bericht.titel, 30.sp, kleur = pastel.groot, uitlijning = TextAlign.Center)
            Tekst(bericht.uitleg, 20.sp, dikte = FontWeight.Bold, kleur = Kleur.InktZacht, uitlijning = TextAlign.Center)
            ZachteKnop("✅ Klaar", onKlaar, Modifier.fillMaxWidth())
            ZachteKnop("🏠 Open Bash-bord", onOpen, Modifier.fillMaxWidth())
        }
    }
}

/** Hoe ver het maken van een sticker is. */
enum class StickerStand { GeenNfc, NfcUit, Rust, Wacht, Bezet, Gelukt, Mislukt, TeKlein, OpSlot }

/** Kaart bij Instellingen: zelf een sticker maken. Zonder Android-code, zodat de voorproef hem kan tekenen. */
@Composable
fun StickerKaartInhoud(
    stand: StickerStand,
    onMaak: () -> Unit,
    onOverschrijf: () -> Unit,
    onStop: () -> Unit,
    onNfcAan: () -> Unit,
) {
    Column(
        Modifier
            .fillMaxWidth()
            .klei(Kleur.Kaart, RoundedCornerShape(26.dp), Kleur.KaartSchaduw, hoogte = 8.dp)
            .padding(horizontal = 18.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Tekst("🏷️ Klokken met een sticker", 20.sp, kleur = Kleur.Inkt)
        when (stand) {
            StickerStand.GeenNfc -> Uitleg("Dit apparaat heeft geen NFC. De sticker werkt hier niet.")
            StickerStand.NfcUit -> {
                Uitleg("NFC staat uit. Zet het één keer aan.")
                ZachteKnop("⚙️ NFC aanzetten", onNfcAan)
            }
            StickerStand.Rust -> {
                Uitleg("Hou je telefoon tegen de sticker. De app klokt je in of uit.")
                ZachteKnop("🏷️ Sticker maken", onMaak)
            }
            StickerStand.Wacht -> {
                Uitleg("📲 Hou de sticker nu tegen de achterkant van je telefoon. Even stil houden.")
                ZachteKnop("Stoppen", onStop)
            }
            StickerStand.Bezet -> {
                Uitleg("⚠️ Op deze sticker staat al iets anders. Dat gaat dan weg.")
                ZachteKnop("Toch gebruiken", onOverschrijf)
                ZachteKnop("Stoppen", onStop)
            }
            StickerStand.Gelukt -> {
                Uitleg("✅ Je sticker is klaar! Haal hem weg van je telefoon en tik op Klaar.")
                ZachteKnop("Klaar", onStop)
            }
            StickerStand.Mislukt -> {
                Uitleg("Dat lukte niet. Hou de sticker nog een keer tegen je telefoon, iets langer.")
                ZachteKnop("Stoppen", onStop)
            }
            StickerStand.TeKlein -> {
                Uitleg("Op deze sticker past het niet. Probeer een andere sticker (NTAG213).")
                ZachteKnop("Stoppen", onStop)
            }
            StickerStand.OpSlot -> {
                Uitleg("Deze sticker zit op slot. Probeer een andere sticker.")
                ZachteKnop("Stoppen", onStop)
            }
        }
    }
}

@Composable
private fun Uitleg(tekst: String) = Tekst(tekst, 17.sp, dikte = FontWeight.Bold, kleur = Kleur.InktZacht)
