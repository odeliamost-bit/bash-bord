package nl.odelia.dashboard.ui.instellingen

import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.nfc.NfcAdapter
import android.provider.Settings
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import nl.odelia.dashboard.nfc.Nfc
import nl.odelia.dashboard.ui.sticker.StickerKaartInhoud
import nl.odelia.dashboard.ui.sticker.StickerStand

private const val SOORTEN =
    NfcAdapter.FLAG_READER_NFC_A or NfcAdapter.FLAG_READER_NFC_B or NfcAdapter.FLAG_READER_NFC_F or NfcAdapter.FLAG_READER_NFC_V

/** 🏷️ Zelf een sticker maken om in en uit te klokken (dec 2026). Geen andere app nodig. */
@Composable
fun StickerKaart() {
    val ctx = LocalContext.current
    val scherm = remember(ctx) { ctx.alsScherm() }
    val nfc = remember(ctx) { NfcAdapter.getDefaultAdapter(ctx) }
    val levens = LocalLifecycleOwner.current
    var stand by remember { mutableStateOf(StickerStand.Rust) }
    var overschrijf by remember { mutableStateOf(false) }
    var tik by remember { mutableIntStateOf(0) }
    val magOverschrijven by rememberUpdatedState(overschrijf)

    // Terug uit de Android-instellingen: opnieuw kijken of NFC aan staat.
    DisposableEffect(levens) {
        val kijk = LifecycleEventObserver { _, e -> if (e == Lifecycle.Event.ON_RESUME) tik++ }
        levens.lifecycle.addObserver(kijk)
        onDispose { levens.lifecycle.removeObserver(kijk) }
    }
    val nfcAan = remember(tik) { nfc?.isEnabled == true }

    // Zolang ze een sticker maakt, gaat elke sticker naar deze kaart (en klokt hij dus niet).
    val bezig = stand != StickerStand.Rust
    if (bezig && nfc != null && scherm != null) {
        DisposableEffect(nfc, scherm, levens) {
            fun aan() = nfc.enableReaderMode(scherm, { tag ->
                if (stand != StickerStand.Gelukt) {
                    val uitslag = Nfc.schrijf(ctx, tag, magOverschrijven)
                    if (uitslag == StickerStand.Gelukt) Nfc.zetGemaakt(ctx, System.currentTimeMillis())
                    scherm.runOnUiThread { stand = uitslag }
                }
            }, SOORTEN, null)

            fun uit() {
                // Ligt de nieuwe sticker er nog tegenaan? Dan niet meteen klokken.
                if (stand == StickerStand.Gelukt) Nfc.zetGemaakt(ctx, System.currentTimeMillis())
                nfc.disableReaderMode(scherm)
            }
            val volg = LifecycleEventObserver { _, e ->
                if (e == Lifecycle.Event.ON_RESUME) aan()
                if (e == Lifecycle.Event.ON_PAUSE) uit()
            }
            levens.lifecycle.addObserver(volg) // roept ON_RESUME meteen aan als het scherm al open is
            onDispose {
                levens.lifecycle.removeObserver(volg)
                if (levens.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) uit()
            }
        }
    }

    StickerKaartInhoud(
        stand = when {
            nfc == null -> StickerStand.GeenNfc
            !nfcAan -> StickerStand.NfcUit
            else -> stand
        },
        onMaak = { overschrijf = false; stand = StickerStand.Wacht },
        onOverschrijf = { overschrijf = true; stand = StickerStand.Wacht },
        onStop = {
            if (stand == StickerStand.Gelukt) Nfc.zetGemaakt(ctx, System.currentTimeMillis())
            stand = StickerStand.Rust
        },
        onNfcAan = {
            try {
                ctx.startActivity(Intent(Settings.ACTION_NFC_SETTINGS))
            } catch (_: ActivityNotFoundException) {
                ctx.startActivity(Intent(Settings.ACTION_WIRELESS_SETTINGS))
            }
        },
    )
}

private tailrec fun Context.alsScherm(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.alsScherm()
    else -> null
}
