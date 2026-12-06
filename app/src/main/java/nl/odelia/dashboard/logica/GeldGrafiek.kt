package nl.odelia.dashboard.logica

import java.time.LocalDate
import java.time.temporal.IsoFields

// Rekenwerk voor het tabje 📊 Grafiek en voor ✏️ Totaal aanpassen. Geen Android, alleen rekenen.

/** Eén staafje-paar: wat erbij kwam en wat eraf ging. */
data class ErbijEraf(val label: String, val erbij: Long, val eraf: Long)

/** Eén gestapelde staaf: uitgaven per categorie (grootste eerst). */
data class Stapel(val label: String, val delen: List<Pair<String, Long>>) {
    val totaal: Long get() = delen.sumOf { it.second }
}

/** Waar het verschil heen gaat bij ✏️ Totaal aanpassen: één potje, of verdelen met de procenten. */
sealed interface VerschilNaar {
    data class NaarPotje(val potjeId: String) : VerschilNaar
    data object Verdelen : VerschilNaar
}

object GeldGrafiek {
    /** Categorie-id voor "de rest" in een gestapelde staaf. */
    const val OVERIG = "overig"

    private val kortMaand = listOf("jan", "feb", "mrt", "apr", "mei", "jun", "jul", "aug", "sep", "okt", "nov", "dec")

    /** De laatste [aantal] periodes tot en met die van [nu], oudste eerst. Dag telt als week. */
    fun periodes(stap: GeldPeriode, nu: LocalDate, aantal: Int = 6): List<Pair<String, ClosedRange<LocalDate>>> {
        val s = if (stap == GeldPeriode.Dag) GeldPeriode.Week else stap
        return (aantal - 1 downTo 0).map { terug ->
            val dag = GeldBoek.schuif(s, nu, -terug.toLong())
            val r = Geld.bereik(s, dag)
            val label = when (s) {
                GeldPeriode.Jaar -> "${dag.year}"
                GeldPeriode.Maand -> kortMaand[dag.monthValue - 1]
                else -> "wk ${r.start.get(IsoFields.WEEK_OF_WEEK_BASED_YEAR)}"
            }
            label to r
        }
    }

    /** Erbij (inkomsten) en eraf (uitgaven) per periode. Overboekingen tussen potjes tellen niet mee. */
    fun erbijEraf(boekingen: List<Boeking>, stap: GeldPeriode, nu: LocalDate, aantal: Int = 6): List<ErbijEraf> =
        periodes(stap, nu, aantal).map { (label, r) ->
            val binnen = boekingen.filter { it.datum in r }
            ErbijEraf(
                label,
                binnen.filter { it.soort == BoekSoort.In }.sumOf { it.cent },
                binnen.filter { it.soort == BoekSoort.Uit }.sumOf { it.cent },
            )
        }

    /**
     * Uitgaven per periode, gestapeld per categorie. Alleen de [top] grootste categorieën (over alle periodes samen)
     * krijgen een eigen kleur; de rest gaat samen in [OVERIG]. Zo blijft de legenda kort.
     */
    fun stapels(boekingen: List<Boeking>, stap: GeldPeriode, nu: LocalDate, aantal: Int = 6, top: Int = 4): List<Stapel> {
        val periodes = periodes(stap, nu, aantal)
        val alle = periodes.first().second.start..periodes.last().second.endInclusive
        val uit = boekingen.filter { it.soort == BoekSoort.Uit && it.datum in alle }
        val grootste = uit.groupBy { it.categorie }.mapValues { (_, l) -> l.sumOf { it.cent } }
            .entries.sortedByDescending { it.value }.take(top).map { it.key }
        return periodes.map { (label, r) ->
            val som = uit.filter { it.datum in r }
                .groupBy { if (it.categorie in grootste) it.categorie else OVERIG }
                .mapValues { (_, l) -> l.sumOf { it.cent } }
            val volgorde = grootste + OVERIG
            Stapel(label, volgorde.mapNotNull { c -> som[c]?.takeIf { it > 0 }?.let { c to it } })
        }
    }

    /** Welke categorieën in de stapels voorkomen, in vaste volgorde (voor de legenda). */
    fun legenda(stapels: List<Stapel>): List<String> =
        stapels.flatMap { s -> s.delen.map { it.first } }.distinct().sortedBy { if (it == OVERIG) 1 else 0 }

    /**
     * Verdeelt [cent] (mag ook min zijn) over de potjes met een procent, naar hun procent.
     * Samen precies [cent]: de losse centjes gaan naar de grootste potjes.
     */
    fun verdeelMetProcent(cent: Long, potjes: List<Potje>): Map<String, Long> {
        val met = potjes.filter { it.vastCent == null && (it.procent ?: 0) > 0 }
        if (met.isEmpty() || cent == 0L) return emptyMap()
        val samen = met.sumOf { it.procent ?: 0 }.toLong()
        val teken = if (cent < 0) -1L else 1L
        val heel = kotlin.math.abs(cent)
        val deel = met.associate { it.id to heel * (it.procent ?: 0) / samen }.toMutableMap()
        var over = heel - deel.values.sum()
        met.sortedByDescending { it.procent ?: 0 }.forEach { p -> if (over > 0) { deel[p.id] = deel.getValue(p.id) + 1; over-- } }
        return deel.mapValues { it.value * teken }
    }

    /**
     * ✏️ Totaal aanpassen: zet het totaal van alle potjes op [nieuw]. Het verschil gaat naar [naar].
     * Er komt geen boeking bij (het telt dus niet als inkomen of uitgave): alleen het beginbedrag van de potjes schuift.
     */
    fun zetTotaal(d: GeldData, nieuw: Long, naar: VerschilNaar): GeldData {
        val verschil = nieuw - d.totaal
        if (verschil == 0L) return d
        val delen: Map<String, Long> = when (naar) {
            is VerschilNaar.NaarPotje -> if (d.potje(naar.potjeId) != null) mapOf(naar.potjeId to verschil) else emptyMap()
            VerschilNaar.Verdelen -> verdeelMetProcent(verschil, d.potjes).ifEmpty {
                d.potjes.firstOrNull()?.let { mapOf(it.id to verschil) } ?: emptyMap()
            }
        }
        return delen.entries.fold(d) { acc, (id, c) -> GeldBoek.zetSaldo(acc, id, acc.saldo(id) + c) }
    }
}
