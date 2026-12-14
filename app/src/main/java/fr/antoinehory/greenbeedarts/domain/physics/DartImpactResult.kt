package fr.antoinehory.greenbeedarts.domain.physics

import fr.antoinehory.greenbeedarts.domain.board.DartSegment

/**
 * Point échantillonné d'une trajectoire 2.5D de vol.
 */
data class FlightPoint(
    val x: Float,
    val y: Float,
    val progress: Float,
    val depthScale: Float,
)

/**
 * Fléchette déjà plantée sur la cible lors de la volée en cours.
 */
data class PlantedDart(
    val x: Float,
    val y: Float,
    val segment: DartSegment,
    val isRobinHood: Boolean = false,
    val isBouncedOut: Boolean = false,
    val angleOffsetRad: Float = 0f,
)

/**
 * Résultat complet et déterministe du calcul balistique d'un lancer virtuel.
 */
data class DartImpactResult(
    val finalX: Float,
    val finalY: Float,
    val segment: DartSegment,
    val isWireDeflection: Boolean,
    val isBounceOut: Boolean,
    val collidedDartIndex: Int?,
    val isRobinHood: Boolean,
    val flightCurve: List<FlightPoint>,
    val dartAngleOffsetRad: Float,
)
