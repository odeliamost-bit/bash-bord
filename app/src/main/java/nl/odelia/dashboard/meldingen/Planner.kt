package nl.odelia.dashboard.meldingen

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId
import nl.odelia.dashboard.data.Bestanden
import nl.odelia.dashboard.data.Opslag
import nl.odelia.dashboard.logica.Instellingen
import nl.odelia.dashboard.logica.Poort
import nl.odelia.dashboard.logica.Vangnet

/**
 * Zet de "wekkers" voor alle meldingen. Wordt opnieuw gedaan na elke wijziging,
 * na het opstarten van de telefoon en nadat een wekker is afgegaan.
 *
 * We gebruiken gewone (niet-exacte) wekkers: die mogen een paar minuten later afgaan,
 * maar hebben geen extra toestemming nodig.
 */
object Planner {
    const val HERINNER_IN = "nl.odelia.dashboard.HERINNER_IN"
    const val HERINNER_UIT = "nl.odelia.dashboard.HERINNER_UIT"
    const val OCHTEND = "nl.odelia.dashboard.OCHTEND"
    const val URENMAIL = "nl.odelia.dashboard.URENMAIL"
    const val SEINTJE = "nl.odelia.dashboard.SEINTJE"
    const val CYCLUS = "nl.odelia.dashboard.CYCLUS"
    const val HERINNER_UIT_WEER = "nl.odelia.dashboard.HERINNER_UIT_WEER"
    const val VANGNET = "nl.odelia.dashboard.VANGNET"
    const val POORT = "nl.odelia.dashboard.POORT"
    const val EXTRA_ID = "id"

    suspend fun plan(context: Context, nu: LocalDateTime = LocalDateTime.now()) {
        val opslag = Opslag.van(context)
        val klok = opslag.klokNu(nu)
        val ins = Bestanden.instellingen(context).nu()

        if (ins.klokHerinnering) {
            // Vakantie-stand: vakantiedagen tellen niet als werkdag.
            zet(context, HERINNER_IN, 1, volgendeWerkdagOm(ins.inklokken, nu) { !ins.opVakantie(it) })
            zet(context, HERINNER_UIT, 2, volgendeWerkdagOm(ins.uitklokken, nu) { !ins.opVakantie(it) })
        } else {
            stop(context, HERINNER_IN, 1)
            stop(context, HERINNER_UIT, 2)
        }

        // Vangnet: nog ingeklokt? Dan komt de herinnering nog 2 keer, en om 18:00 klokt de app zelf uit.
        val weer = if (klok.isIn && ins.klokHerinnering) Vangnet.nogEens(ins.uitklokken, nu) else null
        if (weer != null) zet(context, HERINNER_UIT_WEER, 6, weer) else stop(context, HERINNER_UIT_WEER, 6)
        val vangnet = nu.toLocalDate().atTime(Vangnet.OM)
        if (klok.isIn && ins.klokHerinnering && vangnet.isAfter(nu)) zet(context, VANGNET, 7, vangnet) else stop(context, VANGNET, 7)

        // Poort-check (bouwnacht 2): na 16:00 om de 17 min, alleen als hij aan staat en ze nog ingeklokt is.
        val poort = Bestanden.poort(context).nu()
        val check = if (klok.isIn && Poort.klaar(poort) && Instellingen.isWerkdag(nu.toLocalDate())) Poort.volgende(nu, Vangnet.OM) else null
        if (check != null) zet(context, POORT, 9, check) else stop(context, POORT, 9)

        // Ochtendmelding: 20 minuten na inklokken (alleen de eerste keer vandaag).
        val ochtend = klok.vandaag.begin?.let { nu.toLocalDate().atTime(it).plusMinutes(Instellingen.OCHTEND_NA_MINUTEN) }
        if (ins.ochtendMelding && klok.isIn && ochtend != null && ochtend.isAfter(nu)) zet(context, OCHTEND, 3, ochtend) else stop(context, OCHTEND, 3)

        // Urenmail: vrijdag, 30 minuten na uitklokken.
        val uit = klok.vandaag.eind
        val mail = uit?.let { nu.toLocalDate().atTime(it).plusMinutes(Instellingen.URENMAIL_NA_MINUTEN) }
        if (ins.urenmailSeintje && nu.dayOfWeek == DayOfWeek.FRIDAY && !ins.opVakantie(nu.toLocalDate()) && !klok.isIn && mail != null && mail.isAfter(nu)) {
            zet(context, URENMAIL, 4, mail)
        } else {
            stop(context, URENMAIL, 4)
        }

        // Eind van de week (bouwnacht 1, nov 2026): vrijdag niet in- en uitgeklokt (vrij, ziek, vergeten)?
        // Dan komt het urenmail-seintje toch, om de uitkloktijd + 30 min. Anders regelt de gewone urenmail het.
        val vrijdag = volgendeVrijdagOm(ins.uitklokken.plusMinutes(Instellingen.URENMAIL_NA_MINUTEN), nu)
        val vandaagGeklokt = vrijdag.toLocalDate() == nu.toLocalDate() && (klok.isIn || klok.vandaag.eind != null)
        if (ins.urenmailSeintje && !vandaagGeklokt && !ins.opVakantie(vrijdag.toLocalDate())) zet(context, URENMAIL, 8, vrijdag) else stop(context, URENMAIL, 8)

        // Seintje de dag ervoor, voor alles met een datum.
        opslag.onthoudNu()
            .filter { it.seintje && !it.klaar && it.wanneer != null }
            .forEach { o ->
                val moment = o.wanneer!!.minusDays(1).atTime(ins.seintjeOm)
                val code = Meldingen.seintjeId(o.id)
                if (ins.deadlineSeintje && moment.isAfter(nu)) zet(context, SEINTJE, code, moment, o.id) else stop(context, SEINTJE, code, o.id)
            }

        // Cyclus: seintje 2 dagen voor de verwachte dag ("Neem verband mee").
        val cyclus = Bestanden.cyclus(context).nu().seintjeOm(nu)
        if (cyclus != null) zet(context, CYCLUS, 5, cyclus) else stop(context, CYCLUS, 5)
    }

    /** Eerstvolgende vrijdag om [tijd], vanaf nu. */
    fun volgendeVrijdagOm(tijd: LocalTime, nu: LocalDateTime): LocalDateTime {
        var dag: LocalDate = nu.toLocalDate()
        while (dag.dayOfWeek != DayOfWeek.FRIDAY || !dag.atTime(tijd).isAfter(nu)) dag = dag.plusDays(1)
        return dag.atTime(tijd)
    }

    /** Eerstvolgende werkdag (ma–vr) om [tijd], vanaf nu. [telt] = false slaat een dag over (bijv. vakantie). */
    fun volgendeWerkdagOm(tijd: LocalTime, nu: LocalDateTime, telt: (LocalDate) -> Boolean = { true }): LocalDateTime {
        var dag: LocalDate = nu.toLocalDate()
        // Hooguit 2 jaar vooruit kijken, zodat een rare vakantiedatum nooit blijft hangen.
        val grens = dag.plusYears(2)
        while ((!Instellingen.isWerkdag(dag) || !telt(dag) || !dag.atTime(tijd).isAfter(nu)) && dag.isBefore(grens)) dag = dag.plusDays(1)
        return dag.atTime(tijd)
    }

    private fun intent(context: Context, actie: String, code: Int, id: String?): PendingIntent {
        val intent = Intent(context, Ontvanger::class.java).setAction(actie).putExtra(EXTRA_ID, id)
        return PendingIntent.getBroadcast(context, code, intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
    }

    private fun zet(context: Context, actie: String, code: Int, moment: LocalDateTime, id: String? = null) {
        val millis = moment.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
        context.getSystemService(AlarmManager::class.java)
            .setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, millis, intent(context, actie, code, id))
    }

    private fun stop(context: Context, actie: String, code: Int, id: String? = null) {
        context.getSystemService(AlarmManager::class.java).cancel(intent(context, actie, code, id))
    }
}
