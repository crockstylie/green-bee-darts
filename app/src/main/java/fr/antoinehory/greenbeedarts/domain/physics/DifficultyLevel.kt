package fr.antoinehory.greenbeedarts.domain.physics

/**
 * Niveaux de difficulté du jeu virtuel (indépendants de la sensibilité de confort des capteurs).
 * Pure Kotlin : aucun import Android.
 */
enum class DifficultyLevel(
    val swayAmplitude: Float,
    val swayFrequencyHz: Float,
    val reticleSpreadRadius: Float,
    val sweetSpotHalfWidth: Float,
    val dispersionSigma: Float,
    val botSigma: Float,
    val showCheckoutBoardHint: Boolean,
    val fatigueAfterMs: Long?,
) {
    EASY(
        swayAmplitude = 0.012f,
        swayFrequencyHz = 0.55f,
        reticleSpreadRadius = 0.0f,
        sweetSpotHalfWidth = 0.18f,
        dispersionSigma = 0.018f,
        botSigma = 0.24f,
        showCheckoutBoardHint = true,
        fatigueAfterMs = null,
    ),
    NORMAL(
        swayAmplitude = 0.036f,
        swayFrequencyHz = 0.85f,
        reticleSpreadRadius = 0.045f,
        sweetSpotHalfWidth = 0.11f,
        dispersionSigma = 0.034f,
        botSigma = 0.14f,
        showCheckoutBoardHint = true,
        fatigueAfterMs = null,
    ),
    HARD(
        swayAmplitude = 0.068f,
        swayFrequencyHz = 1.15f,
        reticleSpreadRadius = 0.085f,
        sweetSpotHalfWidth = 0.06f,
        dispersionSigma = 0.052f,
        botSigma = 0.075f,
        showCheckoutBoardHint = true,
        fatigueAfterMs = null,
    ),
    PUB_LEGEND(
        swayAmplitude = 0.105f,
        swayFrequencyHz = 1.45f,
        reticleSpreadRadius = 0.0f, // Aucun réticule d'aide
        sweetSpotHalfWidth = 0.035f,
        dispersionSigma = 0.068f,
        botSigma = 0.038f,
        showCheckoutBoardHint = false,
        fatigueAfterMs = 2_500L,
    );

    companion object {
        const val SWEET_SPOT_CENTER_POWER: Float = 0.72f
    }
}
