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
import fr.antoinehory.greenbeedarts.domain.rules.VariantTargetSpec

/**
 * Gestionnaire pur Kotlin pour Shanghai (tours configurables + victoire instantanée Shanghai).
 */
class ShanghaiRuleHandler : RuleHandler {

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
                roundHitMask = 0,
                completedVisits = 0,
                isEliminated = false,
                cricketMarks = emptyMap(),
            )
        }

    override fun recommendedTargets(state: MatchState): List<VariantTargetSpec> {
        val number = activeRoundNumber(state.rules, state.currentPlayer.targetIndex) ?: return emptyList()
        return listOf(VariantTargetSpec.number(number))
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
        val roundNumber = activeRoundNumber(rules, player.targetIndex) ?: return state
        val deadDart = wasBounceOut || wasRobinHood
        val isHit = !deadDart && segment.number == roundNumber && segment.ring != RingType.MISS
        val effectivePoints = if (isHit) segment.points else 0

        val hitBit = when {
            !isHit -> 0
            segment.ring.isSingle -> MASK_SINGLE
            segment.ring.isDouble -> MASK_DOUBLE
            segment.ring.isTriple -> MASK_TRIPLE
            else -> 0
        }
        val newMask = player.roundHitMask or hitBit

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
            roundHitMask = newMask,
            totalDartsThrown = player.totalDartsThrown + 1,
            totalPointsScored = player.totalPointsScored + effectivePoints,
            first9Darts = player.first9Darts + first9Add,
            first9Points = player.first9Points + if (first9Add > 0) effectivePoints else 0,
        )
        val updatedPlayers = state.players.toMutableList().apply {
            this[state.currentPlayerIndex] = updatedPlayer
        }

        // Victoire instantanée Shanghai : Simple + Double + Triple du numéro actif en 1 volée
        if (rules.shanghaiInstantWin && newMask == MASK_SHANGHAI) {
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
                lastFeedback = RuleFeedbackEvent.Shanghai(player.name, roundNumber),
            )
        }

        val feedback = when {
            wasRobinHood -> RuleFeedbackEvent.RobinHood(player.name)
            wasBounceOut -> RuleFeedbackEvent.BounceOut(player.name)
            isHit -> RuleFeedbackEvent.HitTarget(segment.label)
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
        val rules = state.rules
        val totalRounds = totalRoundsCount(rules)
        val player = state.currentPlayer
        val updatedPlayer = player.copy(
            targetIndex = player.targetIndex + 1,
            completedVisits = player.completedVisits + 1,
            roundHitMask = 0,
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
        val history = if (state.currentVisitThrows.isNotEmpty()) state.history + visitRecord else state.history

        if (updatedPlayers.all { it.targetIndex >= totalRounds }) {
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
        private const val MASK_SINGLE = 0b001
        private const val MASK_DOUBLE = 0b010
        private const val MASK_TRIPLE = 0b100
        private const val MASK_SHANGHAI = 0b111

        fun totalRoundsCount(rules: DartRulesConfig): Int {
            val start = rules.shanghaiStartRound.coerceIn(1, 20)
            val end = rules.shanghaiEndRound.coerceIn(start, 20)
            return (end - start) + 1
        }

        fun activeRoundNumber(rules: DartRulesConfig, targetIndex: Int): Int? {
            val start = rules.shanghaiStartRound.coerceIn(1, 20)
            val end = rules.shanghaiEndRound.coerceIn(start, 20)
            val candidate = start + targetIndex
            return if (candidate <= end) candidate else null
        }
    }
}
