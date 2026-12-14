package fr.antoinehory.greenbeedarts.domain.rules.handlers

import fr.antoinehory.greenbeedarts.domain.board.DartSegment
import fr.antoinehory.greenbeedarts.domain.model.DartThrowRecord
import fr.antoinehory.greenbeedarts.domain.model.MatchState
import fr.antoinehory.greenbeedarts.domain.model.MatchStatus
import fr.antoinehory.greenbeedarts.domain.model.PlayerState
import fr.antoinehory.greenbeedarts.domain.model.RuleFeedbackEvent
import fr.antoinehory.greenbeedarts.domain.model.VisitRecord
import fr.antoinehory.greenbeedarts.domain.rules.DartRulesConfig
import fr.antoinehory.greenbeedarts.domain.rules.RuleHandler
import fr.antoinehory.greenbeedarts.domain.rules.VariantTargetSpec

/**
 * Gestionnaire pur Kotlin pour Halve-It (séquence configurable, pénalité de volée ratée ÷ 2).
 */
class HalveItRuleHandler : RuleHandler {

    override fun initializePlayers(players: List<PlayerState>, rules: DartRulesConfig): List<PlayerState> =
        players.map { player ->
            player.copy(
                score = 0,
                hasStartedScoring = true,
                totalDartsThrown = 0,
                totalPointsScored = 0,
                first9Points = 0,
                first9Darts = 0,
                targetIndex = 0,
                hitAnyTargetThisVisit = false,
                completedVisits = 0,
                isEliminated = false,
                cricketMarks = emptyMap(),
            )
        }

    override fun recommendedTargets(state: MatchState): List<VariantTargetSpec> {
        val sequence = activeSequence(state.rules)
        val target = sequence.getOrNull(state.currentPlayer.targetIndex) ?: return emptyList()
        return listOf(target)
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
        val sequence = activeSequence(rules)
        val player = state.currentPlayer
        val target = sequence.getOrNull(player.targetIndex) ?: return state
        val deadDart = wasBounceOut || wasRobinHood
        val isHit = !deadDart && target.matches(segment)
        val effectivePoints = if (isHit) segment.points else 0
        val hitThisVisit = player.hitAnyTargetThisVisit || isHit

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
        var updatedScore = player.score + effectivePoints
        var feedback: RuleFeedbackEvent? = when {
            wasRobinHood -> RuleFeedbackEvent.RobinHood(player.name)
            wasBounceOut -> RuleFeedbackEvent.BounceOut(player.name)
            isHit -> RuleFeedbackEvent.HitTarget(segment.label)
            else -> state.lastFeedback
        }

        // Application immédiate de la pénalité sur la 3e fléchette si aucun impact valide
        if (updatedThrows.size == 3 && !hitThisVisit) {
            val penaltyPct = rules.halveItPenaltyPercent.coerceIn(0, 100)
            updatedScore = (updatedScore * (100 - penaltyPct)) / 100
            feedback = RuleFeedbackEvent.Halved(player.name, updatedScore)
        }

        val updatedPlayer = player.copy(
            score = updatedScore,
            hitAnyTargetThisVisit = hitThisVisit,
            totalDartsThrown = player.totalDartsThrown + 1,
            totalPointsScored = player.totalPointsScored + effectivePoints,
            first9Darts = player.first9Darts + first9Add,
            first9Points = player.first9Points + if (first9Add > 0) effectivePoints else 0,
        )
        val updatedPlayers = state.players.toMutableList().apply {
            this[state.currentPlayerIndex] = updatedPlayer
        }

        return state.copy(
            players = updatedPlayers,
            currentVisitThrows = updatedThrows,
            lastFeedback = feedback,
        )
    }

    override fun advanceVisit(state: MatchState): MatchState {
        if (state.status != MatchStatus.IN_PROGRESS) return state
        val rules = state.rules
        val sequence = activeSequence(rules)
        val player = state.currentPlayer

        // Si le joueur termine tôt (< 3 fléchettes) sans avoir touché la cible, appliquer la pénalité
        val finalScore = if (state.currentVisitThrows.size < 3 && !player.hitAnyTargetThisVisit) {
            val penaltyPct = rules.halveItPenaltyPercent.coerceIn(0, 100)
            (player.score * (100 - penaltyPct)) / 100
        } else {
            player.score
        }

        val updatedPlayer = player.copy(
            score = finalScore,
            targetIndex = player.targetIndex + 1,
            completedVisits = player.completedVisits + 1,
            hitAnyTargetThisVisit = false,
        )
        val updatedPlayers = state.players.toMutableList().apply {
            this[state.currentPlayerIndex] = updatedPlayer
        }
        val visitRecord = VisitRecord(
            playerId = player.id,
            playerName = player.name,
            visitNumber = state.currentVisitNumber,
            throws = state.currentVisitThrows,
            netScore = finalScore - (state.visitStartSnapshotPlayer?.score ?: player.score),
        )
        val history = if (state.currentVisitThrows.isNotEmpty()) state.history + visitRecord else state.history

        if (updatedPlayers.all { it.targetIndex >= sequence.size }) {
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

    companion object {
        fun activeSequence(rules: DartRulesConfig): List<VariantTargetSpec> =
            rules.halveItSequence.ifEmpty { DartRulesConfig.DEFAULT_HALVE_IT_SEQUENCE }
    }
}
