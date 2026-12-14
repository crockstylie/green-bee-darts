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
 * Gestionnaire pur Kotlin pour Bob's 27 (séquence D1..D20 + DBull optionnel, élimination ≤ 0 ou entraînement).
 */
class Bobs27RuleHandler : RuleHandler {

    override fun initializePlayers(players: List<PlayerState>, rules: DartRulesConfig): List<PlayerState> =
        players.map { player ->
            player.copy(
                score = rules.bobs27StartScore,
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
        val target = sequence.getOrNull(player.targetIndex) ?: return state
        val deadDart = wasBounceOut || wasRobinHood
        val isHit = !deadDart && target.matches(segment)
        val effectivePoints = if (isHit) target.doubleValue else 0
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
        var eliminated = player.isEliminated
        var feedback: RuleFeedbackEvent? = when {
            wasRobinHood -> RuleFeedbackEvent.RobinHood(player.name)
            wasBounceOut -> RuleFeedbackEvent.BounceOut(player.name)
            isHit -> RuleFeedbackEvent.HitTarget(target.shortLabel)
            else -> state.lastFeedback
        }

        if (updatedThrows.size == 3 && !hitThisVisit) {
            updatedScore -= target.doubleValue
            if (rules.bobs27Elimination && updatedScore <= 0) {
                eliminated = true
                feedback = RuleFeedbackEvent.Eliminated(player.name)
            } else {
                feedback = RuleFeedbackEvent.Halved(player.name, updatedScore)
            }
        }

        val updatedPlayer = player.copy(
            score = updatedScore,
            hitAnyTargetThisVisit = hitThisVisit,
            isEliminated = eliminated,
            totalDartsThrown = player.totalDartsThrown + 1,
            totalPointsScored = player.totalPointsScored + effectivePoints,
            first9Darts = player.first9Darts + first9Add,
            first9Points = player.first9Points + if (first9Add > 0) effectivePoints else 0,
        )
        val updatedPlayers = state.players.toMutableList().apply {
            this[state.currentPlayerIndex] = updatedPlayer
        }

        // En solo, l'élimination met immédiatement fin à la partie
        if (eliminated && updatedPlayers.size == 1) {
            val visitRecord = VisitRecord(
                playerId = player.id,
                playerName = player.name,
                visitNumber = state.currentVisitNumber,
                throws = updatedThrows,
                netScore = updatedScore - (state.visitStartSnapshotPlayer?.score ?: player.score),
            )
            return state.copy(
                players = updatedPlayers,
                currentVisitThrows = updatedThrows,
                history = state.history + visitRecord,
                status = MatchStatus.MATCH_FINISHED,
                winnerId = null,
                lastFeedback = RuleFeedbackEvent.Eliminated(player.name),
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
        val rules = state.rules
        val sequence = buildSequence(rules)
        val player = state.currentPlayer
        val target = sequence.getOrNull(player.targetIndex)

        var updatedScore = player.score
        var eliminated = player.isEliminated
        if (state.currentVisitThrows.size < 3 && !player.hitAnyTargetThisVisit && target != null) {
            updatedScore -= target.doubleValue
            if (rules.bobs27Elimination && updatedScore <= 0) {
                eliminated = true
            }
        }

        val updatedPlayer = player.copy(
            score = updatedScore,
            isEliminated = eliminated,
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
            netScore = updatedScore - (state.visitStartSnapshotPlayer?.score ?: player.score),
        )
        val history = if (state.currentVisitThrows.isNotEmpty()) state.history + visitRecord else state.history

        val activePlayers = updatedPlayers.filter { !it.isEliminated }
        val allFinished = activePlayers.isEmpty() || activePlayers.all { it.targetIndex >= sequence.size }
        if (allFinished) {
            val winner = (activePlayers.ifEmpty { updatedPlayers }).maxByOrNull { it.score }
            return state.copy(
                players = updatedPlayers,
                currentVisitThrows = emptyList(),
                history = history,
                status = MatchStatus.MATCH_FINISHED,
                winnerId = if (activePlayers.isEmpty() && updatedPlayers.size == 1) null else winner?.id,
                lastLegWinnerId = winner?.id,
                lastFeedback = winner?.let { RuleFeedbackEvent.MatchWon(it.name) },
            )
        }

        var nextIndex = (state.currentPlayerIndex + 1) % updatedPlayers.size
        var safety = 0
        while ((updatedPlayers[nextIndex].isEliminated || updatedPlayers[nextIndex].targetIndex >= sequence.size) &&
            safety < updatedPlayers.size
        ) {
            nextIndex = (nextIndex + 1) % updatedPlayers.size
            safety++
        }
        val nextVisitNumber = if (nextIndex <= state.currentPlayerIndex) state.currentVisitNumber + 1 else state.currentVisitNumber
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
        fun buildSequence(rules: DartRulesConfig): List<VariantTargetSpec> {
            val base = (1..20).map(VariantTargetSpec::exactDouble)
            return if (rules.bobs27IncludeBull) base + VariantTargetSpec.DOUBLE_BULL else base
        }
    }
}
