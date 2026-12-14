package fr.antoinehory.greenbeedarts.domain.physics

/**
 * Vecteur de lancer issu des capteurs ou du fallback tactile.
 * [aimX] et [aimY] sont exprimés en coordonnées normalisées de cible (bord Double = 1.0).
 * [power01] est dans [0f, 1f], la zone idéale étant centrée autour de [DifficultyLevel.SWEET_SPOT_CENTER_POWER].
 */
data class ThrowInput(
    val aimX: Float,
    val aimY: Float,
    val power01: Float,
    val holdDurationMs: Long = 0L,
    val seed: Long = 0L,
)
