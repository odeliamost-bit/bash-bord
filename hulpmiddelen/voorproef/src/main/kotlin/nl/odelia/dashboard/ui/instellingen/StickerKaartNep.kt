package nl.odelia.dashboard.ui.instellingen

import androidx.compose.runtime.Composable
import nl.odelia.dashboard.ui.sticker.StickerKaartInhoud
import nl.odelia.dashboard.ui.sticker.StickerStand

/** Nep-versie voor de voorproef: de echte StickerKaart gebruikt Android (NFC). */
@Composable
fun StickerKaart() = StickerKaartInhoud(StickerStand.Rust, {}, {}, {}, {})
