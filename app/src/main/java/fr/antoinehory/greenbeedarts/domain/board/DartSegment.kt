package fr.antoinehory.greenbeedarts.domain.board

/**
 * Anneaux officiels d'une cible traditionnelle WDF/PDC.
 * Pure Kotlin : aucun import Android.
 */
enum class RingType(val multiplier: Int) {
    MISS(0),
    SINGLE_INNER(1),
    SINGLE_OUTER(1),
    DOUBLE(2),
    TRIPLE(3),
    BULL(1),
    DOUBLE_BULL(2);

    val isSingle: Boolean get() = this == SINGLE_INNER || this == SINGLE_OUTER
    val isDouble: Boolean get() = this == DOUBLE || this == DOUBLE_BULL
    val isTriple: Boolean get() = this == TRIPLE
    val isBull: Boolean get() = this == BULL || this == DOUBLE_BULL
}

/**
 * Représentation immuable d'un segment touché ou ciblé.
 * Pour BULL/DOUBLE_BULL, [number] vaut 25. Pour MISS, [number] vaut 0.
 */
data class DartSegment(
    val number: Int,
    val ring: RingType,
) {
    val points: Int
        get() = when (ring) {
            RingType.MISS -> 0
            RingType.BULL -> 25
            RingType.DOUBLE_BULL -> 50
            RingType.SINGLE_INNER, RingType.SINGLE_OUTER -> number
            RingType.DOUBLE -> number * 2
            RingType.TRIPLE -> number * 3
        }

    val multiplier: Int get() = ring.multiplier

    val isDoubleOutValid: Boolean get() = ring.isDouble

    val isMasterOutValid: Boolean get() = ring.isDouble || ring.isTriple

    val label: String
        get() = when (ring) {
            RingType.MISS -> "MISS"
            RingType.BULL -> "BULL"
            RingType.DOUBLE_BULL -> "DBULL"
            RingType.DOUBLE -> "D$number"
            RingType.TRIPLE -> "T$number"
            RingType.SINGLE_INNER, RingType.SINGLE_OUTER -> "S$number"
        }

    val shortLabel: String
        get() = when (ring) {
            RingType.MISS -> "0"
            RingType.BULL -> "25"
            RingType.DOUBLE_BULL -> "50"
            RingType.DOUBLE -> "D$number"
            RingType.TRIPLE -> "T$number"
            RingType.SINGLE_INNER, RingType.SINGLE_OUTER -> "$number"
        }

    companion object {
        val MISS = DartSegment(0, RingType.MISS)
        val BULL = DartSegment(25, RingType.BULL)
        val DOUBLE_BULL = DartSegment(25, RingType.DOUBLE_BULL)

        fun single(number: Int, inner: Boolean = false): DartSegment =
            DartSegment(number, if (inner) RingType.SINGLE_INNER else RingType.SINGLE_OUTER)

        fun double(number: Int): DartSegment =
            if (number == 25) DOUBLE_BULL else DartSegment(number, RingType.DOUBLE)

        fun triple(number: Int): DartSegment = DartSegment(number, RingType.TRIPLE)
    }
}
