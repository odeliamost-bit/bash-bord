package nl.odelia.dashboard.logica

/**
 * NFC-sticker om in en uit te klokken (gewenst door Odelia, dec 2026).
 * Op de sticker staat alleen "dit is de klok van Bash-bord", verder niks over haar of haar uren.
 * De app bepaalt zelf of het in of uit wordt, net als de knop op de widget.
 */
object Sticker {
    /** Soort op de sticker: "nl.odelia.dashboard:klok". Android zoekt hiermee de app (zie AndroidManifest). */
    const val DOMEIN = "nl.odelia.dashboard"
    const val SOORT = "klok"
    const val PAD = "/$DOMEIN:$SOORT"

    /** Twee tikken binnen één minuut tellen als één keer. */
    const val DUBBEL_MS = 60_000L

    /** Net een sticker gemaakt? Dan ligt de telefoon er nog tegenaan: even niet klokken. */
    const val NET_GEMAAKT_MS = 10_000L

    enum class Uitkomst { Klokken, Dubbel, NetGemaakt }

    /** [laatsteTik] en [gemaakt] in milliseconden sinds 1970; 0 = nog nooit. */
    fun beslis(nu: Long, laatsteTik: Long, gemaakt: Long): Uitkomst = when {
        nu - gemaakt in 0 until NET_GEMAAKT_MS -> Uitkomst.NetGemaakt
        nu - laatsteTik in 0 until DUBBEL_MS -> Uitkomst.Dubbel
        else -> Uitkomst.Klokken
    }
}

/** Wat het grote bericht na een tik laat zien. */
data class StickerBericht(val isIn: Boolean, val titel: String, val uitleg: String) {
    companion object {
        fun maak(uitkomst: Sticker.Uitkomst, klok: KlokStaat): StickerBericht = when (uitkomst) {
            Sticker.Uitkomst.NetGemaakt -> StickerBericht(klok.isIn, "Je sticker werkt", "Haal je telefoon even weg. Tik daarna opnieuw om te klokken.")
            Sticker.Uitkomst.Dubbel ->
                if (klok.isIn) StickerBericht(true, "Je bent al ingeklokt", "Net getikt. Wacht 1 minuut als je wilt uitklokken.")
                else StickerBericht(false, "Je bent al uitgeklokt", "Net getikt. Wacht 1 minuut als je wilt inklokken.")
            Sticker.Uitkomst.Klokken ->
                if (klok.isIn) StickerBericht(true, "Ingeklokt om ${alsKlok(klok.sinds ?: klok.nu.toLocalTime())}", "Fijne werkdag!")
                else StickerBericht(false, "Uitgeklokt om ${alsKlok(klok.nu.toLocalTime())}", "Vandaag ${alsBreuk(klok.vandaag.uren)} uur gewerkt")
        }
    }
}
