package fr.antoinehory.greenbeedarts.domain.rules

import fr.antoinehory.greenbeedarts.domain.board.DartSegment
import fr.antoinehory.greenbeedarts.domain.board.RingType

/**
 * Calculateur de finitions optimales X01 (Double Out, Master Out, Straight Out).
 * Pure Kotlin : aucun import Android.
 */
object CheckoutCalculator {

    private val PREFERRED_FINISHING_DOUBLES: List<DartSegment> = buildList {
        add(DartSegment.double(20))
        add(DartSegment.double(16))
        add(DartSegment.double(18))
        add(DartSegment.double(12))
        add(DartSegment.double(10))
        add(DartSegment.double(8))
        add(DartSegment.DOUBLE_BULL)
        for (n in 19 downTo 1) {
            if (n !in listOf(20, 16, 18, 12, 10, 8)) {
                add(DartSegment.double(n))
            }
        }
    }

    private val SETUP_SEGMENTS: List<DartSegment> = buildList {
        // Priorité aux gros triples, double bull, singles élevés, puis doubles
        for (n in 20 downTo 1) add(DartSegment.triple(n))
        add(DartSegment.DOUBLE_BULL)
        for (n in 20 downTo 1) add(DartSegment.single(n))
        add(DartSegment.BULL)
        for (n in 20 downTo 1) add(DartSegment.double(n))
    }

    private val MASTER_FINISHERS: List<DartSegment> = buildList {
        addAll(PREFERRED_FINISHING_DOUBLES)
        for (n in 20 downTo 1) add(DartSegment.triple(n))
    }

    private val STRAIGHT_FINISHERS: List<DartSegment> = buildList {
        add(DartSegment.DOUBLE_BULL)
        for (n in 20 downTo 1) add(DartSegment.triple(n))
        for (n in 20 downTo 1) add(DartSegment.double(n))
        add(DartSegment.BULL)
        for (n in 20 downTo 1) add(DartSegment.single(n))
    }

    /** Table classique de référence PDC pour les checkouts emblématiques Double Out en 3 fléchettes. */
    private val PRO_DOUBLE_OUT_TABLE: Map<Int, List<DartSegment>> = mapOf(
        170 to listOf(t(20), t(20), DartSegment.DOUBLE_BULL),
        167 to listOf(t(20), t(19), DartSegment.DOUBLE_BULL),
        164 to listOf(t(20), t(18), DartSegment.DOUBLE_BULL),
        161 to listOf(t(20), t(17), DartSegment.DOUBLE_BULL),
        160 to listOf(t(20), t(20), d(20)),
        158 to listOf(t(20), t(20), d(19)),
        157 to listOf(t(20), t(19), d(20)),
        156 to listOf(t(20), t(20), d(18)),
        155 to listOf(t(20), t(19), d(19)),
        154 to listOf(t(20), t(18), d(20)),
        153 to listOf(t(20), t(19), d(18)),
        152 to listOf(t(20), t(20), d(16)),
        151 to listOf(t(20), t(17), d(20)),
        150 to listOf(t(20), t(18), d(18)),
        149 to listOf(t(20), t(19), d(16)),
        148 to listOf(t(20), t(16), d(20)),
        147 to listOf(t(20), t(17), d(18)),
        146 to listOf(t(20), t(18), d(16)),
        145 to listOf(t(20), t(15), d(20)),
        144 to listOf(t(20), t(20), d(12)),
        141 to listOf(t(20), t(19), d(12)),
        140 to listOf(t(20), t(20), d(10)),
        138 to listOf(t(20), t(18), d(12)),
        132 to listOf(DartSegment.DOUBLE_BULL, DartSegment.DOUBLE_BULL, d(16)),
        130 to listOf(t(20), t(20), d(5)),
        129 to listOf(t(19), t(16), d(12)),
        124 to listOf(t(20), t(16), d(8)),
        121 to listOf(t(20), s(11), DartSegment.DOUBLE_BULL),
        120 to listOf(t(20), s(20), d(20)),
        110 to listOf(t(20), s(18), d(16)),
        107 to listOf(t(19), s(18), d(16)),
        104 to listOf(t(18), s(18), d(16)),
        101 to listOf(t(20), s(9), d(16)),
        100 to listOf(t(20), d(20)),
        98 to listOf(t(20), d(19)),
        96 to listOf(t(20), d(18)),
        94 to listOf(t(18), d(20)),
        92 to listOf(t(20), d(16)),
        90 to listOf(t(20), d(15)),
        88 to listOf(t(20), d(14)),
        86 to listOf(t(18), d(16)),
        84 to listOf(t(20), d(12)),
        82 to listOf(DartSegment.DOUBLE_BULL, d(16)),
        80 to listOf(t(20), d(10)),
        76 to listOf(t(20), d(8)),
        72 to listOf(t(16), d(12)),
        68 to listOf(t(20), d(4)),
        64 to listOf(t(16), d(8)),
        60 to listOf(s(20), d(20)),
        52 to listOf(s(20), d(16)),
        50 to listOf(DartSegment.DOUBLE_BULL),
        40 to listOf(d(20)),
        36 to listOf(d(18)),
        32 to listOf(d(16)),
        24 to listOf(d(12)),
        16 to listOf(d(8)),
        8 to listOf(d(4)),
        4 to listOf(d(2)),
        2 to listOf(d(1)),
    )

    /**
     * Retourne la séquence recommandée pour finir [remaining] en au plus [dartsLeft] fléchettes.
     * Retourne une liste vide si aucun checkout n'est possible.
     */
    fun suggest(
        remaining: Int,
        outMode: X01OutMode = X01OutMode.DOUBLE_OUT,
        dartsLeft: Int = 3,
    ): List<DartSegment> {
        if (dartsLeft <= 0 || remaining <= 0) return emptyList()
        val maxScore = 60 * dartsLeft
        if (remaining > maxScore) return emptyList()
        if (outMode != X01OutMode.STRAIGHT_OUT && remaining == 1) return emptyList()

        if (outMode == X01OutMode.DOUBLE_OUT) {
            val pro = PRO_DOUBLE_OUT_TABLE[remaining]
            if (pro != null && pro.size <= dartsLeft) return pro
        }

        val finishers = when (outMode) {
            X01OutMode.DOUBLE_OUT -> PREFERRED_FINISHING_DOUBLES
            X01OutMode.MASTER_OUT -> MASTER_FINISHERS
            X01OutMode.STRAIGHT_OUT -> STRAIGHT_FINISHERS
        }

        // Recherche en 1 fléchette
        finishers.firstOrNull { it.points == remaining }?.let { return listOf(it) }
        if (dartsLeft == 1) return emptyList()

        // Recherche en 2 fléchettes
        for (first in SETUP_SEGMENTS) {
            val leftAfterFirst = remaining - first.points
            if (leftAfterFirst <= 0) continue
            val second = finishers.firstOrNull { it.points == leftAfterFirst }
            if (second != null) return listOf(first, second)
        }
        if (dartsLeft == 2) return emptyList()

        // Recherche en 3 fléchettes
        for (first in SETUP_SEGMENTS) {
            val afterFirst = remaining - first.points
            if (afterFirst <= 1 && outMode != X01OutMode.STRAIGHT_OUT) continue
            if (afterFirst <= 0) continue
            for (second in SETUP_SEGMENTS) {
                val afterSecond = afterFirst - second.points
                if (afterSecond <= 0) continue
                val third = finishers.firstOrNull { it.points == afterSecond }
                if (third != null) return listOf(first, second, third)
            }
        }
        return emptyList()
    }

    /** Indique si une fléchette respecte la règle de sortie X01. */
    fun isValidFinish(segment: DartSegment, outMode: X01OutMode): Boolean = when (outMode) {
        X01OutMode.STRAIGHT_OUT -> segment.ring != RingType.MISS
        X01OutMode.DOUBLE_OUT -> segment.isDoubleOutValid
        X01OutMode.MASTER_OUT -> segment.isMasterOutValid
    }

    /** Formate une suggestion de checkout façon ardoise de pub (ex. "T20 • D16 • D16"). */
    fun format(segments: List<DartSegment>): String =
        segments.joinToString(separator = " • ") { it.label }

    private fun s(number: Int) = DartSegment.single(number)
    private fun d(number: Int) = DartSegment.double(number)
    private fun t(number: Int) = DartSegment.triple(number)
}
