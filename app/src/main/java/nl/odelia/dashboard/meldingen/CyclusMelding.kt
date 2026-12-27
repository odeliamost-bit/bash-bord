package nl.odelia.dashboard.meldingen

import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationManagerCompat
import java.time.LocalDate
import java.time.LocalDateTime
import nl.odelia.dashboard.data.Bestanden
import nl.odelia.dashboard.logica.seintjeTekst

/**
 * Het seintje 2 dagen voor de verwachte dag. Blijft staan tot Odelia op "Oké" tikt
 * (gevraagd door Odelia, 27 dec 2026). Android laat zo'n melding toch wegvegen;
 * dan komt hij meteen stil terug. Ook na het opstarten van de telefoon.
 */
object CyclusMelding {
    const val OKE = "nl.odelia.dashboard.CYCLUS_OKE"
    const val WEGGEVEEGD = "nl.odelia.dashboard.CYCLUS_WEGGEVEEGD"
    const val PROEF_OKE = "nl.odelia.dashboard.CYCLUS_PROEF_OKE"
    const val PROEF_WEGGEVEEGD = "nl.odelia.dashboard.CYCLUS_PROEF_WEGGEVEEGD"

    /** Staan meldingen voor Cyclus aan in Android? */
    fun kan(context: Context): Boolean {
        if (!NotificationManagerCompat.from(context).areNotificationsEnabled()) return false
        val kanaal = context.getSystemService(NotificationManager::class.java).getNotificationChannel(Meldingen.KANAAL_CYCLUS)
        return kanaal == null || kanaal.importance != NotificationManager.IMPORTANCE_NONE
    }

    /**
     * Geeft het seintje als het zover is, en houdt een open melding in beeld (of haalt hem weg).
     * Geeft terug wanneer de volgende wekker moet gaan, of `null`.
     */
    suspend fun bijwerken(context: Context, nu: LocalDateTime): LocalDateTime? {
        val opslag = Bestanden.cyclus(context)
        val vandaag = nu.toLocalDate()
        val moment = opslag.nu().seintjeOm(nu)
        if (moment != null && !moment.isAfter(nu)) {
            Meldingen.maakKanalen(context)
            // Staan meldingen uit? Dan niet "gegeven" noteren: na aanzetten komt hij alsnog.
            if (kan(context)) {
                opslag.vervang { it.seintjeGegeven(vandaag) }
                toon(context, opslag.nu().gemeld ?: vandaag, vandaag, stil = false)
            }
        } else if (opslag.nu().meldingOpen) {
            if (!staatEr(context)) toon(context, opslag.nu().gemeld ?: vandaag, vandaag, stil = true)
        } else {
            Meldingen.weg(context, Meldingen.ID_CYCLUS)
        }
        return opslag.nu().seintjeOm(nu)?.takeIf { it.isAfter(nu) }
    }

    /** "Oké" getikt: melding weg, en hij komt niet terug tot de volgende keer. */
    suspend fun oke(context: Context) {
        Bestanden.cyclus(context).vervang { it.okeGetikt() }
        Meldingen.weg(context, Meldingen.ID_CYCLUS)
    }

    /** Voorbeeld-melding, om te kijken of het werkt. Geeft `false` als meldingen uit staan. */
    fun proef(context: Context, stil: Boolean = false): Boolean {
        Meldingen.maakKanalen(context)
        if (!kan(context)) return false
        Meldingen.toon(
            context, Meldingen.ID_CYCLUS_PROEF, Meldingen.KANAAL_CYCLUS,
            "Neem verband mee", "Dit is een proef. Zo ziet je seintje eruit. Tik op Oké.",
            scherm = "cyclus", geheim = true, stil = stil,
            knop = "Oké" to seinNaar(context, PROEF_OKE), blijft = seinNaar(context, PROEF_WEGGEVEEGD),
        )
        return true
    }

    private fun toon(context: Context, verwacht: LocalDate, vandaag: LocalDate, stil: Boolean) = Meldingen.toon(
        context, Meldingen.ID_CYCLUS, Meldingen.KANAAL_CYCLUS,
        "Neem verband mee", seintjeTekst(verwacht, vandaag),
        scherm = "cyclus", geheim = true, stil = stil,
        knop = "Oké" to seinNaar(context, OKE), blijft = seinNaar(context, WEGGEVEEGD),
    )

    private fun staatEr(context: Context): Boolean =
        context.getSystemService(NotificationManager::class.java).activeNotifications.any { it.id == Meldingen.ID_CYCLUS }

    private fun seinNaar(context: Context, actie: String): PendingIntent = PendingIntent.getBroadcast(
        context, actie.hashCode(), Intent(context, Ontvanger::class.java).setAction(actie),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )
}
