package nl.odelia.dashboard.logica

import java.time.LocalDateTime
import java.time.LocalTime

/**
 * Vangnet voor vergeten uit te klokken (nov 2026).
 * De herinnering komt nog 2 keer terug, elk kwartier.
 * Zelf uitklokken om 18:00 doet de app niet meer (gekozen door Odelia, 8 dec 2026).
 * Vergeten? Dan staat de volgende dag de kaart "vergeten uit te klokken" op Thuis.
 */
object Vangnet {
    /** De herinnering komt zoveel minuten later nog eens. */
    val NOG_EENS_NA = listOf(15L, 30L)
    /** Tot zo laat loopt de poort-check. */
    val OM: LocalTime = LocalTime.of(18, 0)

    /** Het eerstvolgende moment voor "nog een keer herinneren", of `null` als ze op zijn. */
    fun nogEens(herinnering: LocalTime, nu: LocalDateTime): LocalDateTime? =
        NOG_EENS_NA.map { nu.toLocalDate().atTime(herinnering).plusMinutes(it) }.firstOrNull { it.isAfter(nu) }
}
