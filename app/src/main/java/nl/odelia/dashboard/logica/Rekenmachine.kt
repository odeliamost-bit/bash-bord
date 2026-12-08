package nl.odelia.dashboard.logica

import java.math.BigDecimal
import java.math.RoundingMode

/**
 * Het rekenmachientje bij de bedrag-vakjes (dec 2026). Rekent met + − × ÷ (keer en delen eerst),
 * komma als decimaalteken, en geeft het antwoord in hele centen. Geen Android, alleen rekenen.
 */
object Rekenmachine {
    const val PLUS = '+'
    const val MIN = '−'
    const val KEER = '×'
    const val DELEN = '÷'
    private val tekens = setOf(PLUS, MIN, KEER, DELEN)
    private const val MAX = 40

    /** Is dit teken een rekenteken? */
    fun isTeken(c: Char) = c in tekens

    /**
     * Eén toets erbij: cijfer, ",", een rekenteken, "⌫" (eentje terug) of "C" (alles weg).
     * Twee rekentekens na elkaar kan niet: het nieuwe vervangt het oude.
     */
    fun toets(som: String, toets: String): String = when (toets) {
        "C" -> ""
        "⌫" -> som.dropLast(1)
        "," -> {
            val laatste = som.takeLastWhile { !isTeken(it) }
            when {
                "," in laatste -> som
                laatste.isEmpty() -> som + "0,"
                else -> "$som,"
            }
        }
        else -> {
            val c = toets.singleOrNull()
            when {
                som.length >= MAX -> som
                c == null -> som
                c.isDigit() -> som + c
                isTeken(c) && som.isEmpty() -> if (c == MIN) "$c" else som
                isTeken(c) && isTeken(som.last()) -> if (som.length == 1) som else som.dropLast(1) + c
                isTeken(c) && som.last() == ',' -> som.dropLast(1) + c
                isTeken(c) -> som + c
                else -> som
            }
        }
    }

    /** De som uitrekenen. `null` als hij nog niet af is (bv. "5+") of bij delen door 0. */
    fun reken(som: String): BigDecimal? {
        val s = som.replace(" ", "").replace('*', KEER).replace('x', KEER).replace('/', DELEN).replace('-', MIN)
        if (s.isEmpty()) return null
        // In stukjes: getallen en tekens. Een min helemaal vooraan hoort bij het eerste getal.
        val getallen = mutableListOf<BigDecimal>()
        val ops = mutableListOf<Char>()
        var i = 0
        while (i < s.length) {
            val negatief = getallen.isEmpty() && ops.isEmpty() && s[i] == MIN
            if (negatief) i++
            val start = i
            while (i < s.length && (s[i].isDigit() || s[i] == ',' || s[i] == '.')) i++
            if (start == i) return null
            val tekst = s.substring(start, i).replace(".", "").replace(',', '.')
            val getal = tekst.toBigDecimalOrNull() ?: return null
            getallen += if (negatief) getal.negate() else getal
            if (i < s.length) {
                if (!isTeken(s[i])) return null
                ops += s[i]
                i++
                if (i == s.length) return null
            }
        }
        // Eerst keer en delen
        val g = mutableListOf(getallen.first())
        val o = mutableListOf<Char>()
        ops.forEachIndexed { n, op ->
            val volgende = getallen[n + 1]
            when (op) {
                KEER -> g[g.lastIndex] = g.last().multiply(volgende)
                DELEN -> {
                    if (volgende.signum() == 0) return null
                    g[g.lastIndex] = g.last().divide(volgende, 10, RoundingMode.HALF_UP)
                }
                else -> { o += op; g += volgende }
            }
        }
        var uit = g.first()
        o.forEachIndexed { n, op -> uit = if (op == PLUS) uit.add(g[n + 1]) else uit.subtract(g[n + 1]) }
        return uit
    }

    /** Uitkomst in hele centen (afgerond), of `null`. */
    fun centen(som: String): Long? =
        reken(som)?.setScale(2, RoundingMode.HALF_UP)?.movePointRight(2)?.longValueExact()
}
