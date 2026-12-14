package fr.antoinehory.greenbeedarts.domain.rules.handlers

import fr.antoinehory.greenbeedarts.domain.board.DartSegment
import fr.antoinehory.greenbeedarts.domain.model.DartThrowRecord
import fr.antoinehory.greenbeedarts.domain.model.MatchState
import fr.antoinehory.greenbeedarts.domain.model.MatchStatus
import fr.antoinehory.greenbeedarts.domain.model.PlayerState
import fr.antoinehory.greenbeedarts.domain.model.RuleFeedbackEvent
import fr.antoinehory.greenbeedarts.domain.model.VisitRecord
import fr.antoinehory.greenbeedarts.domain.rules.CricketMode
import fr.antoinehory.greenbeedarts.domain.rules.DartRulesConfig
import fr.antoinehory.greenbeedarts.domain.rules.RuleHandler
import kotlin.random.Random

/**
 * Gestionnaire pur Kotlin pour Cricket : Standard, Cut-Throat, No-Score et Random Cricket.
 */
class CricketRuleHandler : RuleHandler {

    override fun initializePlayers(players: List<PlayerState>, rules: DartRulesConfig): List<PlayerState> =
        players.map { player ->
            player.copy(
                score = 0,
                hasStartedScoring = true,
                totalDartsThrown = 0,
                totalPointsScored = 0,
                first9Points = 0,
                first9Darts = 0,
                cricketMarks = emptyMap(),
            )
        }

    override fun initializeActiveCricketNumbers(rules: DartRulesConfig, randomSeed: Long): List<Int> {
        if (!rules.cricketRandomNumbers) return rules.cricketNumbers
        val rng = Random(randomSeed)
        val pool = (1..20).shuffled(rng).take(6).sortedDescending()
        return pool + 25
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
        val activeNumbers = state.activeCricketNumbers.ifEmpty { rules.cricketNumbers }
        val marksToClose = rules.cricketMarksToClose.coerceIn(1, 5)
        val player = state.currentPlayer
        val updatedPlayers = state.players.toMutableList()
        var effectivePoints = 0
        var closedNow = false

        val hitNumber = segment.number
        val hitMarks = if (wasBounceOut || wasRobinHood) 0 else segment.multiplier

        if (hitMarks > 0 && hitNumber in activeNumbers) {
            val currentMarks = player.cricketMarks[hitNumber] ?: 0
            val marksNeededToClose = (marksToClose - currentMarks).coerceAtLeast(0)
            val newMarks = (currentMarks + hitMarks).coerceAtMost(marksToClose)
            val overflowMarks = (hitMarks - marksNeededToClose).coerceAtLeast(0)

            if (currentMarks < marksToClose && newMarks >= marksToClose) {
                closedNow = true
            }

            val updatedMarksMap = player.cricketMarks.toMutableMap().apply {
                this[hitNumber] = newMarks
            }

            var updatedScore = player.score
            val pointValue = if (hitNumber == 25) 25 else hitNumber

            if (overflowMarks > 0 && rules.cricketMode != CricketMode.NO_SCORE) {
                when (rules.cricketMode) {
                    CricketMode.STANDARD -> {
                        val anyOpponentOpen = state.players.indices.any { idx ->
                            idx != state.currentPlayerIndex &&
                                (state.players[idx].cricketMarks[hitNumber] ?: 0) < marksToClose
                        }
                        if (anyOpponentOpen) {
                            effectivePoints = overflowMarks * pointValue
                            updatedScore += effectivePoints
                        }
                    }

                    CricketMode.CUT_THROAT -> {
                        var awardedAny = false
                        for (idx in updatedPlayers.indices) {
                            if (idx == state.currentPlayerIndex) continue
                            val opponent = updatedPlayers[idx]
                            val oppMarks = opponent.cricketMarks[hitNumber] ?: 0
                            if (oppMarks < marksToClose) {
                                updatedPlayers[idx] = opponent.copy(score = opponent.score + overflowMarks * pointValue)
                                awardedAny = true
                            }
                        }
                        if (awardedAny) {
                            effectivePoints = overflowMarks * pointValue
                        }
                    }

                    else -> Unit
                }
            }

            updatedPlayers[state.currentPlayerIndex] = player.copy(
                score = updatedScore,
                totalDartsThrown = player.totalDartsThrown + 1,
                totalPointsScored = player.totalPointsScored + effectivePoints,
                cricketMarks = updatedMarksMap,
            )
        } else {
            updatedPlayers[state.currentPlayerIndex] = player.copy(
                totalDartsThrown = player.totalDartsThrown + 1,
            )
        }

        val throwRecord = DartThrowRecord(
            segment = segment,
            effectivePoints = effectivePoints,
            wasBounceOut = wasBounceOut,
            wasRobinHood = wasRobinHood,
            impactX = impactX,
            impactY = impactY,
            angleOffsetRad = angleOffsetRad,
        )
        val updatedThrows = state.currentVisitThrows + throwRecord

        // Vérifie condition de victoire Cricket
        val currentAfter = updatedPlayers[state.currentPlayerIndex]
        val allClosedByCurrent = activeNumbers.all { (currentAfter.cricketMarks[it] ?: 0) >= marksToClose }
        val isWinner = allClosedByCurrent && when (rules.cricketMode) {
            CricketMode.NO_SCORE -> true
            CricketMode.STANDARD -> updatedPlayers.all { currentAfter.score >= it.score }
            CricketMode.CUT_THROAT -> updatedPlayers.all { currentAfter.score <= it.score }
        }

        val feedback = when {
            isWinner -> RuleFeedbackEvent.MatchWon(currentAfter.name)
            wasRobinHood -> RuleFeedbackEvent.RobinHood(currentAfter.name)
            wasBounceOut -> RuleFeedbackEvent.BounceOut(currentAfter.name)
            closedNow -> RuleFeedbackEvent.CricketClosed(hitNumber)
            else -> null
        }

        val newHistory = if (isWinner || updatedThrows.size == 3) {
            state.history + VisitRecord(
                playerId = currentAfter.id,
                playerName = currentAfter.name,
                visitNumber = state.currentVisitNumber,
                throws = updatedThrows,
                netScore = updatedThrows.sumOf { it.effectivePoints },
                wasCheckout = isWinner,
            )
        } else {
            state.history
        }

        return state.copy(
            players = updatedPlayers,
            currentVisitThrows = updatedThrows,
            history = newHistory,
            status = if (isWinner) MatchStatus.MATCH_FINISHED else MatchStatus.IN_PROGRESS,
            winnerId = if (isWinner) currentAfter.id else null,
            lastFeedback = feedback,
        )
    }

    override fun advanceVisit(state: MatchState): MatchState {
        if (state.status != MatchStatus.IN_PROGRESS) return state

        val alreadyRecorded = state.history.lastOrNull()?.let {
            it.playerId == state.currentPlayer.id &&
                it.visitNumber == state.currentVisitNumber &&
                it.throws == state.currentVisitThrows
        } ?: false

        val newHistory = if (state.currentVisitThrows.isNotEmpty() && !alreadyRecorded) {
            state.history + VisitRecord(
                playerId = state.currentPlayer.id,
                playerName = state.currentPlayer.name,
                visitNumber = state.currentVisitNumber,
                throws = state.currentVisitThrows,
                netScore = state.currentVisitThrows.sumOf { it.effectivePoints },
            )
        } else {
            state.history
        }

        val nextPlayerIndex = (state.currentPlayerIndex + 1) % state.players.size
        val nextVisitNumber = if (nextPlayerIndex == state.legStartingPlayerIndex) {
            state.currentVisitNumber + 1
        } else {
            state.currentVisitNumber
        }

        return state.copy(
            currentPlayerIndex = nextPlayerIndex,
            currentVisitNumber = nextVisitNumber,
            currentVisitThrows = emptyList(),
            history = newHistory,
            lastFeedback = null,
        )
    }

    override fun startNextLeg(state: MatchState): MatchState = state
}
