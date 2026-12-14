package fr.antoinehory.greenbeedarts.domain.rules.handlers

import fr.antoinehory.greenbeedarts.domain.board.DartSegment
import fr.antoinehory.greenbeedarts.domain.model.DartThrowRecord
import fr.antoinehory.greenbeedarts.domain.model.MatchState
import fr.antoinehory.greenbeedarts.domain.model.MatchStatus
import fr.antoinehory.greenbeedarts.domain.model.PlayerState
import fr.antoinehory.greenbeedarts.domain.model.RuleFeedbackEvent
import fr.antoinehory.greenbeedarts.domain.model.VisitRecord
import fr.antoinehory.greenbeedarts.domain.rules.AroundTheClockOrder
import fr.antoinehory.greenbeedarts.domain.rules.DartRulesConfig
import fr.antoinehory.greenbeedarts.domain.rules.RuleHandler
import fr.antoinehory.greenbeedarts.domain.rules.VariantTargetSpec

/**
 * Gestionnaire pur Kotlin pour Tour du Monde (Around the Clock).
 * Supporte l'ordre configurable, les filtres d'anneaux et le bonus de saut (Double=+2, Triple=+3).
 */
class AroundTheClockRuleHandler : RuleHandler {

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
                completedVisits = 0,
                hitAnyTargetThisVisit = false,
                isEliminated = false,
                cricketMarks = emptyMap(),
            )
        }

    override fun recommendedTargets(state: MatchState): List<VariantTargetSpec> {
        val sequence = buildSequence(state.rules)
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
        val sequence = buildSequence(rules)
        val player = state.currentPlayer
        val currentTarget = sequence.getOrNull(player.targetIndex) ?: return state

        val deadDart = wasBounceOut || wasRobinHood
        val isHit = !deadDart && currentTarget.matches(segment, rules.atcRingFilter)
        val advanceBy = when {
            !isHit -> 0
            rules.atcSkipBonus -> segment.multiplier.coerceAtLeast(1)
            else -> 1
        }

        val newIndex = (player.targetIndex + advanceBy).coerceAtMost(sequence.size)
        val effectivePoints = if (isHit) segment.points else 0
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
            score = newIndex,
            targetIndex = newIndex,
            totalDartsThrown = player.totalDartsThrown + 1,
            totalPointsScored = player.totalPointsScored + effectivePoints,
            first9Darts = player.first9Darts + first9Add,
            first9Points = player.first9Points + if (first9Add > 0) effectivePoints else 0,
            hitAnyTargetThisVisit = player.hitAnyTargetThisVisit || isHit,
        )

        val updatedPlayers = state.players.toMutableList().apply {
            this[state.currentPlayerIndex] = updatedPlayer
        }

        val feedback = when {
            wasRobinHood -> RuleFeedbackEvent.RobinHood(player.name)
            wasBounceOut -> RuleFeedbackEvent.BounceOut(player.name)
            isHit -> RuleFeedbackEvent.HitTarget(currentTarget.shortLabel)
            else -> state.lastFeedback
        }

        // Victoire immédiate dès la séquence complétée
        if (newIndex >= sequence.size) {
            val visitRecord = VisitRecord(
                playerId = player.id,
                playerName = player.name,
                visitNumber = state.currentVisitNumber,
                throws = updatedThrows,
                netScore = updatedThrows.sumOf { it.effectivePoints },
                wasCheckout = true,
            )
            return state.copy(
                players = updatedPlayers,
                currentVisitThrows = updatedThrows,
                history = state.history + visitRecord,
                status = MatchStatus.MATCH_FINISHED,
                winnerId = player.id,
                lastLegWinnerId = player.id,
                lastFeedback = RuleFeedbackEvent.MatchWon(player.name),
            )
        }

        return state.copy(
            players = updatedPlayers,
            currentVisitThrows = updatedThrows,
            lastFeedback = feedback,
        )
    }

    override fun advanceVisit(state: MatchState): MatchState {
        if (state.status != MatchStatus.IN_PROGRESS) return state
        val player = state.currentPlayer
        val updatedPlayer = player.copy(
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
            netScore = state.currentVisitThrows.sumOf { it.effectivePoints },
        )
        val nextIndex = (state.currentPlayerIndex + 1) % updatedPlayers.size
        val nextVisitNumber = if (nextIndex == 0) state.currentVisitNumber + 1 else state.currentVisitNumber

        return state.copy(
            players = updatedPlayers,
            currentPlayerIndex = nextIndex,
            currentVisitNumber = nextVisitNumber,
            currentVisitThrows = emptyList(),
            visitStartSnapshotPlayer = updatedPlayers[nextIndex],
            history = if (state.currentVisitThrows.isNotEmpty()) state.history + visitRecord else state.history,
            lastFeedback = null,
        )
    }

    override fun startNextLeg(state: MatchState): MatchState = state

    companion object {
        fun buildSequence(rules: DartRulesConfig): List<VariantTargetSpec> = when (rules.atcOrder) {
            AroundTheClockOrder.ASC_1_20 -> (1..20).map(VariantTargetSpec::number)
            AroundTheClockOrder.DESC_20_1 -> (20 downTo 1).map(VariantTargetSpec::number)
            AroundTheClockOrder.ASC_1_20_BULL -> (1..20).map(VariantTargetSpec::number) + VariantTargetSpec.BULL_ANY
            AroundTheClockOrder.ASC_1_20_BULL_DBULL ->
                (1..20).map(VariantTargetSpec::number) + VariantTargetSpec.BULL_ANY + VariantTargetSpec.DOUBLE_BULL
        }
    }
}
