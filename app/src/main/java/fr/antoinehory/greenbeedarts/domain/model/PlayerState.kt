package fr.antoinehory.greenbeedarts.domain.model

import fr.antoinehory.greenbeedarts.domain.physics.DifficultyLevel

/**
 * Nature du joueur (garde essentielle pour les futurs succès et classements Play Jeux).
 */
enum class PlayerType {
    HUMAN,
    BOT,
    REMOTE,
}

/**
 * État immuable d'un joueur au cours d'une partie.
 */
data class PlayerState(
    val id: String,
    val name: String,
    val type: PlayerType = PlayerType.HUMAN,
    val score: Int = 0,
    val hasStartedScoring: Boolean = true,
    val totalDartsThrown: Int = 0,
    val totalPointsScored: Int = 0,
    val first9Points: Int = 0,
    val first9Darts: Int = 0,
    val legsWon: Int = 0,
    val setsWon: Int = 0,
    val cricketMarks: Map<Int, Int> = emptyMap(),
    val targetIndex: Int = 0,
    val killerNumber: Int? = null,
    val killerLives: Int = 0,
    val isKiller: Boolean = false,
    val isEliminated: Boolean = false,
    val completedVisits: Int = 0,
    val roundHitMask: Int = 0,
    val hitAnyTargetThisVisit: Boolean = false,
    val botDifficulty: DifficultyLevel? = null,
) {
    /** Moyenne sur 3 fléchettes (3DA). */
    val threeDartAverage: Float
        get() = if (totalDartsThrown == 0) 0f else (totalPointsScored.toFloat() / totalDartsThrown.toFloat()) * 3f

    /** Moyenne des 9 premières fléchettes. */
    val first9Average: Float
        get() = if (first9Darts == 0) 0f else (first9Points.toFloat() / first9Darts.toFloat()) * 3f
}
