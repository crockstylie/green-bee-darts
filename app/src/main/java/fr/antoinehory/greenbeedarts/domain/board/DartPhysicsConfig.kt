package fr.antoinehory.greenbeedarts.domain.board

/**
 * Paramètres de réalisme physique activables/désactivables par le joueur.
 * Pure Kotlin : aucun import Android.
 */
data class DartPhysicsConfig(
    val wireBounceEnabled: Boolean = true,
    val dartCollisionEnabled: Boolean = true,
    val wireThicknessFactor: Float = 1.0f,
    val collisionRadius: Float = 0.045f,
)
