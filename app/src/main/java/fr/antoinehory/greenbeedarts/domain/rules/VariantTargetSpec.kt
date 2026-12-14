package fr.antoinehory.greenbeedarts.domain.rules

import fr.antoinehory.greenbeedarts.domain.board.DartSegment
import fr.antoinehory.greenbeedarts.domain.board.RingType

/**
 * Filtre d'anneaux autorisés pour le Tour du Monde ou les règles personnalisées.
 */
enum class AllowedRingFilter {
    ALL,
    SINGLES_ONLY,
    DOUBLES_ONLY,
    TRIPLES_ONLY;

    fun matches(segment: DartSegment): Boolean {
        if (segment.ring == RingType.MISS) return false
        return when (this) {
            ALL -> true
            SINGLES_ONLY -> segment.ring.isSingle || segment.ring == RingType.BULL
            DOUBLES_ONLY -> segment.ring.isDouble
            TRIPLES_ONLY -> segment.ring.isTriple
        }
    }
}

/**
 * Ordre de progression pour la variante Tour du Monde (Around the Clock).
 */
enum class AroundTheClockOrder {
    ASC_1_20,
    DESC_20_1,
    ASC_1_20_BULL,
    ASC_1_20_BULL_DBULL,
}

/**
 * Socle logique choisi dans l'éditeur Custom.
 */
enum class CustomBaseType {
    COUNTDOWN,
    ACCUMULATION,
    CLOSURE,
    SEQUENCE,
}

/**
 * Nature d'une cible dans une séquence (Halve-It, Bob's 27, Tour du Monde, Shanghai, Custom).
 */
enum class TargetSpecKind {
    NUMBER,
    ANY_DOUBLE,
    ANY_TRIPLE,
    BULL_ANY,
    DOUBLE_BULL,
    EXACT_DOUBLE,
}

/**
 * Spécification immuable d'une cible active (Kotlin pur, sans annotation externe).
 */
data class VariantTargetSpec(
    val kind: TargetSpecKind,
    val number: Int = 0,
) {
    /** Libellé concis affiché sur l'ardoise et le halo de cible. */
    val shortLabel: String
        get() = when (kind) {
            TargetSpecKind.NUMBER -> if (number == 25) "BULL" else number.toString()
            TargetSpecKind.ANY_DOUBLE -> "D*"
            TargetSpecKind.ANY_TRIPLE -> "T*"
            TargetSpecKind.BULL_ANY -> "BULL"
            TargetSpecKind.DOUBLE_BULL -> "DBULL"
            TargetSpecKind.EXACT_DOUBLE -> if (number == 25) "DBULL" else "D$number"
        }

    /** Vérifie si le segment touché valide cette cible (avec filtre d'anneau optionnel). */
    fun matches(segment: DartSegment, ringFilter: AllowedRingFilter = AllowedRingFilter.ALL): Boolean {
        if (segment.ring == RingType.MISS) return false
        return when (kind) {
            TargetSpecKind.NUMBER -> {
                if (number == 25) {
                    segment.ring.isBull && (ringFilter == AllowedRingFilter.ALL || ringFilter.matches(segment))
                } else {
                    segment.number == number && ringFilter.matches(segment)
                }
            }
            TargetSpecKind.ANY_DOUBLE -> segment.ring.isDouble
            TargetSpecKind.ANY_TRIPLE -> segment.ring.isTriple
            TargetSpecKind.BULL_ANY -> segment.ring.isBull
            TargetSpecKind.DOUBLE_BULL -> segment.ring == RingType.DOUBLE_BULL
            TargetSpecKind.EXACT_DOUBLE -> {
                if (number == 25) segment.ring == RingType.DOUBLE_BULL
                else segment.ring == RingType.DOUBLE && segment.number == number
            }
        }
    }

    /** Valeur de pénalité Bob's 27 si le double n'est pas touché. */
    val doubleValue: Int
        get() = if (number == 25) 50 else (number * 2)

    /** Encodage texte compact sans virgule pour persistance JSON/CSV. */
    fun encode(): String = "${kind.name}:$number"

    companion object {
        fun number(n: Int): VariantTargetSpec = VariantTargetSpec(TargetSpecKind.NUMBER, n)
        fun exactDouble(n: Int): VariantTargetSpec = VariantTargetSpec(TargetSpecKind.EXACT_DOUBLE, n)
        val ANY_DOUBLE = VariantTargetSpec(TargetSpecKind.ANY_DOUBLE)
        val ANY_TRIPLE = VariantTargetSpec(TargetSpecKind.ANY_TRIPLE)
        val BULL_ANY = VariantTargetSpec(TargetSpecKind.BULL_ANY, 25)
        val DOUBLE_BULL = VariantTargetSpec(TargetSpecKind.DOUBLE_BULL, 25)

        fun decode(raw: String): VariantTargetSpec? {
            val parts = raw.split(':')
            if (parts.isEmpty()) return null
            val kind = TargetSpecKind.entries.firstOrNull { it.name == parts[0] } ?: return null
            val number = parts.getOrNull(1)?.toIntOrNull() ?: 0
            return VariantTargetSpec(kind, number)
        }
    }
}
