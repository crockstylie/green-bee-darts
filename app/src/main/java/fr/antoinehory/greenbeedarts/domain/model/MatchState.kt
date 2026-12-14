package fr.antoinehory.greenbeedarts.domain.model

import fr.antoinehory.greenbeedarts.domain.rules.DartRulesConfig

/**
 * Statut global du cycle de vie d'une partie.
 */
enum class MatchStatus {
    IN_PROGRESS,
    LEG_FINISHED,
    MATCH_FINISHED,
}

/**
 * Événement court déclenché par le moteur de règles (pour bannière UI, son ou haptique).
 */
sealed interface RuleFeedbackEvent {
    data class Bust(val playerName: String) : RuleFeedbackEvent
    data class BounceOut(val playerName: String) : RuleFeedbackEvent
    data class RobinHood(val playerName: String) : RuleFeedbackEvent
    data class OneEighty(val playerName: String) : RuleFeedbackEvent
    data class LegWon(val playerName: String) : RuleFeedbackEvent
    data class MatchWon(val playerName: String) : RuleFeedbackEvent
    data class CricketClosed(val number: Int) : RuleFeedbackEvent
    data class Shanghai(val playerName: String, val roundNumber: Int) : RuleFeedbackEvent
    data class Halved(val playerName: String, val newScore: Int) : RuleFeedbackEvent
    data class Eliminated(val playerName: String) : RuleFeedbackEvent
    data class BecameKiller(val playerName: String, val number: Int) : RuleFeedbackEvent
    data class HitTarget(val label: String) : RuleFeedbackEvent
    data class KillerAttack(val targetName: String, val livesLeft: Int) : RuleFeedbackEvent
}

/**
 * État complet immuable d'une partie, partagé à l'identique entre Jeu Virtuel et Mode Compteur.
 */
data class MatchState(
    val matchId: String,
    val sessionType: PlaySessionType,
    val rules: DartRulesConfig,
    val players: List<PlayerState>,
    val currentPlayerIndex: Int = 0,
    val legStartingPlayerIndex: Int = 0,
    val setStartingPlayerIndex: Int = 0,
    val currentLegNumber: Int = 1,
    val currentSetNumber: Int = 1,
    val currentVisitNumber: Int = 1,
    val currentVisitThrows: List<DartThrowRecord> = emptyList(),
    val visitStartSnapshotPlayer: PlayerState? = null,
    val activeCricketNumbers: List<Int> = emptyList(),
    val history: List<VisitRecord> = emptyList(),
    val status: MatchStatus = MatchStatus.IN_PROGRESS,
    val winnerId: String? = null,
    val lastLegWinnerId: String? = null,
    val lastFeedback: RuleFeedbackEvent? = null,
) {
    val currentPlayer: PlayerState
        get() = players[currentPlayerIndex]

    val dartsLeftInVisit: Int
        get() = (3 - currentVisitThrows.size).coerceAtLeast(0)

    val winner: PlayerState?
        get() = winnerId?.let { id -> players.firstOrNull { it.id == id } }

    val lastLegWinner: PlayerState?
        get() = lastLegWinnerId?.let { id -> players.firstOrNull { it.id == id } }
}
