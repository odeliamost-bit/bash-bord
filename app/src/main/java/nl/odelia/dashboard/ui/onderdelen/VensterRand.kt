package nl.odelia.dashboard.ui.onderdelen

import androidx.compose.ui.window.DialogProperties

/**
 * Venster dat tot de rand van het scherm loopt. De inhoud houdt zelf afstand van
 * knoppenbalk en toetsenbord (met `WindowInsets.safeDrawing`), zodat knoppen onderaan
 * altijd te zien en aan te tikken zijn. Zo werkt het op elke Android-versie hetzelfde.
 */
val VensterTotDeRand = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)
