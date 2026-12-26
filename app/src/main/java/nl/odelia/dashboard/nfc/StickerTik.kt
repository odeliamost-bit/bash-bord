package nl.odelia.dashboard.nfc

import android.content.Intent
import android.nfc.NfcAdapter
import android.os.Bundle
import android.view.HapticFeedbackConstants
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import nl.odelia.dashboard.Acties
import nl.odelia.dashboard.MainActivity
import nl.odelia.dashboard.data.Opslag
import nl.odelia.dashboard.logica.Sticker
import nl.odelia.dashboard.logica.StickerBericht
import nl.odelia.dashboard.meldingen.Meldingen
import nl.odelia.dashboard.ui.sticker.StickerBerichtScherm
import nl.odelia.dashboard.ui.theme.DashboardThema

/**
 * Android opent dit scherm als de telefoon (van het slot) tegen de klok-sticker komt.
 * Het klokt in of uit, net als de knop op de widget, en laat groot zien wat er gebeurd is.
 */
class StickerTik : ComponentActivity() {
    private var bericht by mutableStateOf<StickerBericht?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            DashboardThema {
                StickerBerichtScherm(
                    bericht,
                    onKlaar = ::finish,
                    onOpen = {
                        startActivity(Intent(this, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                        finish()
                    },
                )
            }
        }
        // Alleen bij een echte tik. Niet als Android dit scherm later zelf opnieuw opbouwt.
        if (savedInstanceState == null) lees(intent) else finish()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        lees(intent)
    }

    private fun lees(intent: Intent) {
        val uitGeschiedenis = intent.flags and Intent.FLAG_ACTIVITY_LAUNCHED_FROM_HISTORY != 0
        // Android stuurt bij een echte sticker altijd de sticker zelf mee. Zonder = een andere app die het probeert.
        val echt = intent.action == NfcAdapter.ACTION_NDEF_DISCOVERED && intent.data?.path == Sticker.PAD &&
            intent.hasExtra(NfcAdapter.EXTRA_TAG)
        if (uitGeschiedenis || !echt) {
            finish()
            return
        }
        lifecycleScope.launch {
            // Ook afmaken als ze het scherm meteen wegklikt.
            bericht = withContext(NonCancellable + Dispatchers.IO) { klok() }
            window.decorView.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
        }
    }

    private suspend fun klok(): StickerBericht = slot.withLock {
        val ctx = applicationContext
        val nu = System.currentTimeMillis()
        val uitkomst = Sticker.beslis(nu, Nfc.laatsteTik(ctx), Nfc.gemaakt(ctx))
        if (uitkomst == Sticker.Uitkomst.Klokken) {
            Nfc.zetTik(ctx, nu)
            Acties.wisselKlok(ctx)
            // De herinnering "vergeet niet in/uit te klokken" is nu niet meer nodig.
            Meldingen.weg(ctx, Meldingen.ID_KLOK)
        }
        StickerBericht.maak(uitkomst, Opslag.van(ctx).klokNu())
    }

    private companion object {
        val slot = Mutex()
    }
}
