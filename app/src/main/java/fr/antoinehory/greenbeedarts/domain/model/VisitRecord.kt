package fr.antoinehory.greenbeedarts.domain.model

import fr.antoinehory.greenbeedarts.domain.board.DartSegment

/**
 * Trace immuable d'une fléchette enregistrée (virtuelle ou réelle).
 */
data class DartThrowRecord(
    val segment: DartSegment,
    val effectivePoints: Int,
    val wasBounceOut: Boolean = false,
    val wasRobinHood: Boolean = false,
    val impactX: Float? = null,
    val impactY: Float? = null,
    val angleOffsetRad: Float = 0f,
)

/**
 * Trace immuable d'une volée (jusqu'à 3 fléchettes).
 */
data class VisitRecord(
    val playerId: String,
    val playerName: String,
    val visitNumber: Int,
    val throws: List<DartThrowRecord>,
    val netScore: Int,
    val wasBust: Boolean = false,
    val wasCheckout: Boolean = false,
)
