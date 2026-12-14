package fr.antoinehory.greenbeedarts.domain.rules.handlers

import fr.antoinehory.greenbeedarts.domain.board.DartSegment
import fr.antoinehory.greenbeedarts.domain.model.DartThrowRecord
import fr.antoinehory.greenbeedarts.domain.model.MatchState
import fr.antoinehory.greenbeedarts.domain.model.MatchStatus
import fr.antoinehory.greenbeedarts.domain.model.PlayerState
import fr.antoinehory.greenbeedarts.domain.model.RuleFeedbackEvent
import fr.antoinehory.greenbeedarts.domain.model.VisitRecord
import fr.antoinehory.greenbeedarts.domain.rules.CustomBaseType
import fr.antoinehory.greenbeedarts.domain.rules.DartRulesConfig
import fr.antoinehory.greenbeedarts.domain.rules.RuleHandler
import fr.antoinehory.greenbeedarts.domain.rules.VariantTargetSpec

/**
 * Gestionnaire pur Kotlin pour l'éditeur de règles Custom.
 * Combine librement un socle (Décompte, Accumulation, Fermeture, Séquence),
 * le filtre d'anneaux, les pénalités de volée nulle et la séquence de cibles.
 */
class CustomRuleHandler(
    private val x01Handler: X01RuleHandler = X01RuleHandler(),
    private val cricketHandler: CricketRuleHandler = CricketRuleHandler(),
) : RuleHandler {

    override fun initializePlayers(players: List<PlayerState>, rules: DartRulesConfig): List<PlayerState> =
        when (rules.customBaseType) {
            CustomBaseType.COUNTDOWN -> x01Handler.initializePlayers(players, rules)
            CustomBaseType.CLOSURE -> cricketHandler.initializePlayers(players, rules)
            CustomBaseType.ACCUMULATION, CustomBaseType.SEQUENCE -> players.map { p ->
                p.copy(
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
        }

    override fun initializeActiveCricketNumbers(rules: DartRulesConfig, randomSeed: Long): List<Int> =
        if (rules.customBaseType == CustomBaseType.CLOSURE) {
            cricketHandler.initializeActiveCricketNumbers(rules, randomSeed)
        } else {
            emptyList()
        }

    override fun recommendedTargets(state: MatchState): List<VariantTargetSpec> {
        if (state.rules.customBaseType != CustomBaseType.SEQUENCE) return emptyList()
        val seq = state.rules.customTargets.ifEmpty { DartRulesConfig.DEFAULT_HALVE_IT_SEQUENCE }
        return listOfNotNull(seq.getOrNull(state.currentPlayer.targetIndex))
    }

    override fun applyThrow(
        state: MatchState,
        segment: DartSegment,
        wasBounceOut: Boolean,
        wasRobinHood: Boolean,
        impactX: Float?,
        impactY: Float?,
        angleOffsetRad: Float,
    ): MatchState = when (state.rules.customBaseType) {
        CustomBaseType.COUNTDOWN -> x01Handler.applyThrow(state, segment, wasBounceOut, wasRobinHood, impactX, impactY, angleOffsetRad)
        CustomBaseType.CLOSURE -> cricketHandler.applyThrow(state, segment, wasBounceOut, wasRobinHood, impactX, impactY, angleOffsetRad)
        CustomBaseType.ACCUMULATION, CustomBaseType.SEQUENCE ->
            applyAccumulationOrSequenceThrow(state, segment, wasBounceOut, wasRobinHood, impactX, impactY, angleOffsetRad)
    }

    override fun advanceVisit(state: MatchState): MatchState = when (state.rules.customBaseType) {
        CustomBaseType.COUNTDOWN -> {
            val next = x01Handler.advanceVisit(state)
            val limit = state.rules.maxVisits
            if (limit != null && next.status == MatchStatus.IN_PROGRESS && next.currentVisitNumber > limit) {
                val winner = next.players.minByOrNull { it.score }
                next.copy(
                    status = MatchStatus.MATCH_FINISHED,
                    winnerId = winner?.id,
                    lastLegWinnerId = winner?.id,
                    lastFeedback = winner?.let { RuleFeedbackEvent.MatchWon(it.name) },
                )
            } else {
                next
            }
        }
        CustomBaseType.CLOSURE -> cricketHandler.advanceVisit(state)
        CustomBaseType.ACCUMULATION, CustomBaseType.SEQUENCE -> advanceAccumulationOrSequence(state)
    }

    override fun startNextLeg(state: MatchState): MatchState = when (state.rules.customBaseType) {
        CustomBaseType.COUNTDOWN -> x01Handler.startNextLeg(state)
        CustomBaseType.CLOSURE -> cricketHandler.startNextLeg(state)
        else -> state
    }

    private fun applyAccumulationOrSequenceThrow(
        state: MatchState,
        segment: DartSegment,
        wasBounceOut: Boolean,
        wasRobinHood: Boolean,
        impactX: Float?,
        impactY: Float?,
        angleOffsetRad: Float,
    ): MatchState {
        if (state.status != MatchStatus.IN_PROGRESS || state.currentVisitThrows.size >= 3) return state
        val rules = state.rules
        val player = state.currentPlayer
        val dead = wasBounceOut || wasRobinHood
        val isSequence = rules.customBaseType == CustomBaseType.SEQUENCE
        val activeTarget = if (isSequence) {
            rules.customTargets.ifEmpty { DartRulesConfig.DEFAULT_HALVE_IT_SEQUENCE }.getOrNull(player.targetIndex)
        } else {
            null
        }
        val validHit = !dead && if (activeTarget != null) {
            activeTarget.matches(segment, rules.customAllowedRing)
        } else {
            rules.customAllowedRing.matches(segment)
        }
        val effectivePoints = if (validHit) segment.points else 0
        val hitThisVisit = player.hitAnyTargetThisVisit || validHit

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
        var updatedScore = player.score + effectivePoints
        var feedback: RuleFeedbackEvent? = when {
            wasRobinHood -> RuleFeedbackEvent.RobinHood(player.name)
            wasBounceOut -> RuleFeedbackEvent.BounceOut(player.name)
            validHit && activeTarget != null -> RuleFeedbackEvent.HitTarget(segment.label)
            else -> state.lastFeedback
        }

        if (updatedThrows.size == 3 && !hitThisVisit && rules.customMissPenaltyPercent > 0) {
            val pct = rules.customMissPenaltyPercent.coerceIn(0, 100)
            updatedScore = (updatedScore * (100 - pct)) / 100
            feedback = RuleFeedbackEvent.Halved(player.name, updatedScore)
        }

        val first9Add = if (player.first9Darts < 9) 1 else 0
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
        return state.copy(players = updatedPlayers, currentVisitThrows = updatedThrows, lastFeedback = feedback)
    }

    private fun advanceAccumulationOrSequence(state: MatchState): MatchState {
        if (state.status != MatchStatus.IN_PROGRESS) return state
        val rules = state.rules
        val player = state.currentPlayer
        val isSequence = rules.customBaseType == CustomBaseType.SEQUENCE
        val totalRounds = if (isSequence) {
            rules.customTargets.ifEmpty { DartRulesConfig.DEFAULT_HALVE_IT_SEQUENCE }.size
        } else {
            rules.highScoreVisits.coerceIn(1, 30)
        }

        val finalScore = if (state.currentVisitThrows.size < 3 && !player.hitAnyTargetThisVisit && rules.customMissPenaltyPercent > 0) {
            val pct = rules.customMissPenaltyPercent.coerceIn(0, 100)
            (player.score * (100 - pct)) / 100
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

        if (updatedPlayers.all { it.completedVisits >= totalRounds }) {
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
}
