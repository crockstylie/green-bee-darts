package fr.antoinehory.greenbeedarts.domain.model

import fr.antoinehory.greenbeedarts.domain.rules.GameModeId

/**
 * Filtre d'affichage des statistiques dans StatsScreen (séparation stricte Virtuel vs Compteur).
 */
enum class StatsScopeFilter {
    VIRTUAL,
    SCORER,
    COMPARISON,
}

/**
 * Point d'impact agrégé normalisé pour la Heatmap sur la cible.
 */
data class HeatmapPoint(
    val x: Float,
    val y: Float,
    val weight: Int = 1,
)

/**
 * Résumé de statistiques pour un scope donné (VIRTUAL_DARTS ou REAL_BOARD_SCORER).
 */
data class ScopeStatsSummary(
    val scope: PlaySessionType,
    val matchesPlayed: Int = 0,
    val matchesWon: Int = 0,
    val totalDartsThrown: Int = 0,
    val totalPointsScored: Int = 0,
    val totalFirst9Points: Int = 0,
    val totalFirst9Darts: Int = 0,
    val bestCheckout: Int = 0,
    val count180s: Int = 0,
    val count140Plus: Int = 0,
    val count100Plus: Int = 0,
    val averageHistory3da: List<Float> = emptyList(),
    val segmentCounts: Map<String, Int> = emptyMap(),
    val heatmapPoints: List<HeatmapPoint> = emptyList(),
) {
    val average3da: Float
        get() = if (totalDartsThrown == 0) 0f else (totalPointsScored.toFloat() / totalDartsThrown.toFloat()) * 3f

    val averageFirst9: Float
        get() = if (totalFirst9Darts == 0) 0f else (totalFirst9Points.toFloat() / totalFirst9Darts.toFloat()) * 3f

    val winRatePercent: Int
        get() = if (matchesPlayed == 0) 0 else ((matchesWon * 100f) / matchesPlayed).toInt()
}

/**
 * Résumé d'une partie sauvegardée (en cours ou terminée) pour l'accueil et l'historique.
 */
data class SavedMatchSummary(
    val matchId: String,
    val sessionType: PlaySessionType,
    val mode: GameModeId,
    val title: String,
    val playerNames: List<String>,
    val scoresPreview: String,
    val winnerName: String?,
    val isFinished: Boolean,
    val updatedAtEpochMs: Long,
    val visits: List<VisitRecord> = emptyList(),
)
