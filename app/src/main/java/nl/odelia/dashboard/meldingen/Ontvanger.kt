package nl.odelia.dashboard.meldingen

import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import java.time.LocalDate
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import nl.odelia.dashboard.Acties
import nl.odelia.dashboard.data.Bestanden
import nl.odelia.dashboard.data.Opslag
import nl.odelia.dashboard.logica.Cyclus
import nl.odelia.dashboard.logica.DagSoort
import nl.odelia.dashboard.logica.Instellingen

/** Hier komen de wekkers van [Planner] en de knoppen in meldingen binnen. */
class Ontvanger : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val bezig = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                verwerk(context.applicationContext, intent)
                Planner.plan(context.applicationContext)
            } finally {
                bezig.finish()
            }
        }
    }

    private suspend fun verwerk(context: Context, intent: Intent) {
        val opslag = Opslag.van(context)
        val klok = opslag.klokNu()
        when (intent.action) {
            Planner.HERINNER_IN -> {
                val vakantie = Bestanden.instellingen(context).nu().opVakantie(LocalDate.now())
                if (Instellingen.isWerkdag(LocalDate.now()) && !vakantie && !klok.isIn && klok.vandaag.soort == DagSoort.Leeg) {
                    Meldingen.toon(
                        context, Meldingen.ID_KLOK, Meldingen.KANAAL_KLOK,
                        "Vergeet niet in te klokken", "Tik op Inklokken als je begonnen bent.",
                        knop = "Inklokken" to knop(context, INKLOKKEN),
                    )
                }
            }

            Planner.HERINNER_UIT_WEER ->
                if (klok.isIn) {
                    Meldingen.toon(
                        context, Meldingen.ID_KLOK, Meldingen.KANAAL_UITKLOK,
                        "Je staat nog ingeklokt", "Klaar met werken? Tik op Uitklokken.",
                        knop = "Uitklokken" to knop(context, UITKLOKKEN),
                    )
                }

            // Poort-check: buiten de poort en nog ingeklokt? Zoempje.
            Planner.POORT -> if (klok.isIn) {
                val poort = Bestanden.poort(context).nu()
                val plek = nl.odelia.dashboard.data.Locatie.eenKeer(context)
                if (plek != null && nl.odelia.dashboard.logica.Poort.buiten(poort, plek.latitude, plek.longitude, plek.accuracy)) {
                    Meldingen.toon(
                        context, Meldingen.ID_KLOK, Meldingen.KANAAL_UITKLOK,
                        "📍 Je bent buiten de poort", "Vergeten uit te klokken? Tik op Uitklokken.",
                        knop = "Uitklokken" to knop(context, UITKLOKKEN),
                    )
                }
            }

            KLOPT -> Meldingen.weg(context, Meldingen.ID_VANGNET)

            // Knop in de melding "Uit welk potje?" (Geld uit ING-meldingen).
            BankInbox.KIES -> {
                val wacht = intent.getStringExtra(BankInbox.EXTRA_WACHT) ?: return
                val keuze = intent.getStringExtra(BankInbox.EXTRA_KEUZE) ?: return
                BankInbox.kies(context, wacht, keuze)
            }

            Planner.HERINNER_UIT ->
                if (klok.isIn) {
                    Meldingen.toon(
                        context, Meldingen.ID_KLOK, Meldingen.KANAAL_UITKLOK,
                        "Vergeet niet uit te klokken", "Klaar met werken? Tik op Uitklokken.",
                        knop = "Uitklokken" to knop(context, UITKLOKKEN),
                    )
                }

            INKLOKKEN -> {
                if (!klok.isIn) Acties.wisselKlok(context)
                Meldingen.weg(context, Meldingen.ID_KLOK)
            }

            UITKLOKKEN -> {
                if (klok.isIn) Acties.wisselKlok(context)
                Meldingen.weg(context, Meldingen.ID_KLOK)
            }

            Planner.URENMAIL -> Meldingen.toon(
                context, Meldingen.ID_URENMAIL, Meldingen.KANAAL_URENMAIL,
                "Urenmail voor Kim staat klaar", "Tik om de mail te bekijken en in Gmail te zetten.",
                scherm = "urenmail",
            )

            Planner.CYCLUS -> {
                val c = Bestanden.cyclus(context).nu()
                val vandaag = LocalDate.now()
                if (c.seintje && Cyclus.seintjeDag(c.stand(vandaag), vandaag) == vandaag) {
                    Meldingen.toon(
                        context, Meldingen.ID_CYCLUS, Meldingen.KANAAL_CYCLUS,
                        "Neem verband mee", "Over ongeveer 2 dagen word je misschien ongesteld.",
                        scherm = "cyclus", geheim = true,
                    )
                }
            }

            Planner.SEINTJE -> {
                val id = intent.getStringExtra(Planner.EXTRA_ID) ?: return
                val o = opslag.onthoudMet(id) ?: return
                if (o.klaar || !o.seintje) return
                Meldingen.toon(
                    context, Meldingen.seintjeId(id), Meldingen.KANAAL_ONTHOUD,
                    "Morgen: ${o.titel}", listOfNotNull(o.wie, o.waar).joinToString(" · ").ifBlank { "Niet vergeten!" },
                    scherm = "onthoud",
                )
            }
        }
    }

    private fun knop(context: Context, actie: String): PendingIntent = PendingIntent.getBroadcast(
        context, actie.hashCode(), Intent(context, Ontvanger::class.java).setAction(actie),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )

    companion object {
        const val INKLOKKEN = "nl.odelia.dashboard.INKLOKKEN"
        const val UITKLOKKEN = "nl.odelia.dashboard.UITKLOKKEN"
        const val KLOPT = "nl.odelia.dashboard.KLOPT"
    }
}

/** Na het opstarten van de telefoon (of na een update) zijn alle wekkers weg: opnieuw zetten. */
class OpstartOntvanger : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        // Alleen echte berichten van Android; al het andere negeren.
        if (intent.action !in SYSTEEM) return
        val bezig = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                Planner.plan(context.applicationContext)
            } finally {
                bezig.finish()
            }
        }
    }
}

private val SYSTEEM = setOf(
    Intent.ACTION_BOOT_COMPLETED,
    Intent.ACTION_MY_PACKAGE_REPLACED,
    Intent.ACTION_TIME_CHANGED,
    Intent.ACTION_TIMEZONE_CHANGED,
)
