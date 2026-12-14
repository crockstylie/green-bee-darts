package fr.antoinehory.greenbeedarts.domain.rules.handlers

import fr.antoinehory.greenbeedarts.domain.board.DartSegment
import fr.antoinehory.greenbeedarts.domain.board.RingType
import fr.antoinehory.greenbeedarts.domain.model.DartThrowRecord
import fr.antoinehory.greenbeedarts.domain.model.MatchState
import fr.antoinehory.greenbeedarts.domain.model.MatchStatus
import fr.antoinehory.greenbeedarts.domain.model.PlayerState
import fr.antoinehory.greenbeedarts.domain.model.RuleFeedbackEvent
import fr.antoinehory.greenbeedarts.domain.model.VisitRecord
import fr.antoinehory.greenbeedarts.domain.rules.DartRulesConfig
import fr.antoinehory.greenbeedarts.domain.rules.RuleHandler

/**
 * Gestionnaire pur Kotlin pour High Score (nombre de volées configurable + bonus multiplicateurs optionnel).
 */
class HighScoreRuleHandler : RuleHandler {

    override fun initializePlayers(players: List<PlayerState>, rules: DartRulesConfig): List<PlayerState> =
        players.map { player ->
            player.copy(
                score = 0,
                hasStartedScoring = true,
                totalDartsThrown = 0,
                totalPointsScored = 0,
                first9Points = 0,
                first9Darts = 0,
                completedVisits = 0,
                isEliminated = false,
                cricketMarks = emptyMap(),
            )
        }

    override fun applyThrow(
        state: MatchState,
        segment: DartSegment,
        wasBounceOut: Boolean,
        wasRobinHood: Boolean,
        impactX: Float?,
        impactY: Float?,
        angleOffsetRad: Float,
    ): MatchState {
        if (state.status != MatchStatus.IN_PROGRESS || state.currentVisitThrows.size >= 3) {
            return state
        }

        val rules = state.rules
        val player = state.currentPlayer
        val deadDart = wasBounceOut || wasRobinHood
        val bonus = if (!deadDart && rules.highScoreMultiplierBonus) {
            when {
                segment.ring == RingType.TRIPLE -> 20
                segment.ring.isDouble -> 10
                else -> 0
            }
        } else {
            0
        }
        val effectivePoints = if (deadDart) 0 else segment.points + bonus

        val record = DartThrowRecord(
            segment = segment,
            effectivePoints = effectivePoints,
            wasBounceOut = wasBounceOut,
            wasRobinHood = wasRobinHood,
            impactX = impactX,
            impactY = impactY,
            angleOffsetRad = angleOffsetRad,
        )
        val updatedThrows = state.currentVisitThrows + record
        val first9Add = if (player.first9Darts < 9) 1 else 0
        val updatedPlayer = player.copy(
            score = player.score + effectivePoints,
            totalDartsThrown = player.totalDartsThrown + 1,
            totalPointsScored = player.totalPointsScored + effectivePoints,
            first9Darts = player.first9Darts + first9Add,
            first9Points = player.first9Points + if (first9Add > 0) effectivePoints else 0,
        )
        val updatedPlayers = state.players.toMutableList().apply {
            this[state.currentPlayerIndex] = updatedPlayer
        }

        val feedback = when {
            wasRobinHood -> RuleFeedbackEvent.RobinHood(player.name)
            wasBounceOut -> RuleFeedbackEvent.BounceOut(player.name)
            updatedThrows.size == 3 && updatedThrows.sumOf { it.effectivePoints } >= 180 ->
                RuleFeedbackEvent.OneEighty(player.name)
            else -> state.lastFeedback
        }

        return state.copy(
            players = updatedPlayers,
            currentVisitThrows = updatedThrows,
            lastFeedback = feedback,
        )
    }

    override fun advanceVisit(state: MatchState): MatchState {
        if (state.status != MatchStatus.IN_PROGRESS) return state
        val maxVisits = state.rules.highScoreVisits.coerceIn(1, 30)
        val player = state.currentPlayer
        val updatedPlayer = player.copy(completedVisits = player.completedVisits + 1)
        val updatedPlayers = state.players.toMutableList().apply {
            this[state.currentPlayerIndex] = updatedPlayer
        }
        val visitRecord = VisitRecord(
            playerId = player.id,
            playerName = player.name,
            visitNumber = state.currentVisitNumber,
            throws = state.currentVisitThrows,
            netScore = state.currentVisitThrows.sumOf { it.effectivePoints },
        )
        val history = if (state.currentVisitThrows.isNotEmpty()) state.history + visitRecord else state.history

        if (updatedPlayers.all { it.completedVisits >= maxVisits }) {
            val winner = updatedPlayers.maxByOrNull { it.score }
            return state.copy(
                players = updatedPlayers,
                currentVisitThrows = emptyList(),
                history = history,
                status = MatchStatus.MATCH_FINISHED,
                winnerId = winner?.id,
                lastLegWinnerId = winner?.id,
                lastFeedback = winner?.let { RuleFeedbackEvent.MatchWon(it.name) },
            )
        }

        val nextIndex = (state.currentPlayerIndex + 1) % updatedPlayers.size
        val nextVisitNumber = if (nextIndex == 0) state.currentVisitNumber + 1 else state.currentVisitNumber
        return state.copy(
            players = updatedPlayers,
            currentPlayerIndex = nextIndex,
            currentVisitNumber = nextVisitNumber,
            currentVisitThrows = emptyList(),
            visitStartSnapshotPlayer = updatedPlayers[nextIndex],
            history = history,
            lastFeedback = null,
        )
    }

    override fun startNextLeg(state: MatchState): MatchState = state
}
