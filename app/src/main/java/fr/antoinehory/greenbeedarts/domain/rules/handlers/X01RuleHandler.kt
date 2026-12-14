package fr.antoinehory.greenbeedarts.domain.rules.handlers

import fr.antoinehory.greenbeedarts.domain.board.DartSegment
import fr.antoinehory.greenbeedarts.domain.model.DartThrowRecord
import fr.antoinehory.greenbeedarts.domain.model.MatchState
import fr.antoinehory.greenbeedarts.domain.model.MatchStatus
import fr.antoinehory.greenbeedarts.domain.model.PlayerState
import fr.antoinehory.greenbeedarts.domain.model.RuleFeedbackEvent
import fr.antoinehory.greenbeedarts.domain.model.VisitRecord
import fr.antoinehory.greenbeedarts.domain.rules.CheckoutCalculator
import fr.antoinehory.greenbeedarts.domain.rules.DartRulesConfig
import fr.antoinehory.greenbeedarts.domain.rules.RuleHandler
import fr.antoinehory.greenbeedarts.domain.rules.X01InMode
import fr.antoinehory.greenbeedarts.domain.rules.X01OutMode

/**
 * Gestionnaire pur Kotlin pour toutes les variantes X01 (101, 301, 501, 701, 1001, custom).
 * Supporte Straight/Double/Master In & Out, Bust avec rollback exact de la volée, Sets & Legs.
 */
class X01RuleHandler : RuleHandler {

    override fun initializePlayers(players: List<PlayerState>, rules: DartRulesConfig): List<PlayerState> =
        players.map { player ->
            player.copy(
                score = rules.x01StartScore,
                hasStartedScoring = rules.x01InMode == X01InMode.STRAIGHT_IN,
                totalDartsThrown = 0,
                totalPointsScored = 0,
                first9Points = 0,
                first9Darts = 0,
                legsWon = 0,
                setsWon = 0,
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
        val visitSnapshot = state.visitStartSnapshotPlayer ?: player
        val rawPoints = if (wasBounceOut || wasRobinHood) 0 else segment.points

        // Vérification de la règle d'entrée (Straight/Double/Master In)
        val hasOpenedNow = player.hasStartedScoring || isValidIn(segment, rules.x01InMode, wasBounceOut || wasRobinHood)
        val pointsToSubtract = if (hasOpenedNow) rawPoints else 0
        val candidateRemaining = player.score - pointsToSubtract

        val isBust = hasOpenedNow && isBustScore(candidateRemaining, segment, rules.x01OutMode, wasBounceOut || wasRobinHood)
        val isCheckout = hasOpenedNow && candidateRemaining == 0 && !isBust

        val effectivePoints = when {
            isBust -> 0
            !hasOpenedNow -> 0
            else -> pointsToSubtract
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

        // Cas Bust : rollback immédiat au score du début de la volée et fin de tour
        if (isBust) {
            val totalDartsAfter = visitSnapshot.totalDartsThrown + updatedThrows.size
            val first9DartsAdd = (9 - visitSnapshot.first9Darts).coerceAtLeast(0).coerceAtMost(updatedThrows.size)
            val bustedPlayer = visitSnapshot.copy(
                totalDartsThrown = totalDartsAfter,
                first9Darts = visitSnapshot.first9Darts + first9DartsAdd,
            )
            val record = VisitRecord(
                playerId = player.id,
                playerName = player.name,
                visitNumber = state.currentVisitNumber,
                throws = updatedThrows,
                netScore = 0,
                wasBust = true,
            )
            val updatedPlayers = state.players.toMutableList().apply {
                this[state.currentPlayerIndex] = bustedPlayer
            }
            return state.copy(
                players = updatedPlayers,
                currentVisitThrows = updatedThrows,
                visitStartSnapshotPlayer = null,
                history = state.history + record,
                lastFeedback = RuleFeedbackEvent.Bust(player.name),
            )
        }

        val newTotalDarts = player.totalDartsThrown + 1
        val newTotalPoints = player.totalPointsScored + effectivePoints
        val countsInFirst9 = player.first9Darts < 9
        val updatedPlayer = player.copy(
            score = candidateRemaining,
            hasStartedScoring = hasOpenedNow,
            totalDartsThrown = newTotalDarts,
            totalPointsScored = newTotalPoints,
            first9Points = if (countsInFirst9) player.first9Points + effectivePoints else player.first9Points,
            first9Darts = if (countsInFirst9) player.first9Darts + 1 else player.first9Darts,
        )

        val feedback = when {
            wasRobinHood -> RuleFeedbackEvent.RobinHood(player.name)
            wasBounceOut -> RuleFeedbackEvent.BounceOut(player.name)
            updatedThrows.size == 3 && updatedThrows.sumOf { it.effectivePoints } == 180 ->
                RuleFeedbackEvent.OneEighty(player.name)
            else -> state.lastFeedback
        }

        // Cas Checkout : victoire du leg (et éventuellement du set / match)
        if (isCheckout) {
            return handleLegWin(state, updatedPlayer, updatedThrows)
        }

        val updatedPlayers = state.players.toMutableList().apply {
            this[state.currentPlayerIndex] = updatedPlayer
        }

        // Fin de volée automatique après 3 fléchettes : on enregistre la volée mais on laisse les fléchettes
        // visibles jusqu'à la transition (ou le clic "VOLÉE SUIV." en Mode Compteur).
        val newHistory = if (updatedThrows.size == 3) {
            state.history + VisitRecord(
                playerId = player.id,
                playerName = player.name,
                visitNumber = state.currentVisitNumber,
                throws = updatedThrows,
                netScore = updatedThrows.sumOf { it.effectivePoints },
            )
        } else {
            state.history
        }

        return state.copy(
            players = updatedPlayers,
            currentVisitThrows = updatedThrows,
            visitStartSnapshotPlayer = visitSnapshot,
            history = newHistory,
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

        // Limite de volées optionnelle
        val maxVisits = state.rules.maxVisits
        if (maxVisits != null && nextVisitNumber > maxVisits) {
            val best = state.players.minByOrNull { it.score }
            return state.copy(
                history = newHistory,
                currentVisitThrows = emptyList(),
                visitStartSnapshotPlayer = null,
                status = MatchStatus.MATCH_FINISHED,
                winnerId = best?.id,
                lastFeedback = best?.let { RuleFeedbackEvent.MatchWon(it.name) },
            )
        }

        return state.copy(
            currentPlayerIndex = nextPlayerIndex,
            currentVisitNumber = nextVisitNumber,
            currentVisitThrows = emptyList(),
            visitStartSnapshotPlayer = null,
            history = newHistory,
            lastFeedback = null,
        )
    }

    override fun startNextLeg(state: MatchState): MatchState {
        if (state.status != MatchStatus.LEG_FINISHED) return state
        val rules = state.rules
        val nextStarter = (state.legStartingPlayerIndex + 1) % state.players.size
        val resetPlayers = state.players.map {
            it.copy(
                score = rules.x01StartScore,
                hasStartedScoring = rules.x01InMode == X01InMode.STRAIGHT_IN,
            )
        }
        return state.copy(
            players = resetPlayers,
            currentPlayerIndex = nextStarter,
            legStartingPlayerIndex = nextStarter,
            currentLegNumber = state.currentLegNumber + 1,
            currentVisitNumber = 1,
            currentVisitThrows = emptyList(),
            visitStartSnapshotPlayer = null,
            status = MatchStatus.IN_PROGRESS,
            lastLegWinnerId = null,
            lastFeedback = null,
        )
    }

    private fun handleLegWin(
        state: MatchState,
        winnerBeforeCounts: PlayerState,
        throws: List<DartThrowRecord>,
    ): MatchState {
        val rules = state.rules
        var newLegs = winnerBeforeCounts.legsWon + 1
        var newSets = winnerBeforeCounts.setsWon
        var wonSet = false

        if (newLegs >= rules.legsToWinSet) {
            newSets += 1
            wonSet = true
            if (newSets < rules.setsToWinMatch) {
                newLegs = 0
            }
        }

        val updatedWinner = winnerBeforeCounts.copy(legsWon = newLegs, setsWon = newSets)
        val updatedPlayers = state.players.toMutableList().apply {
            this[state.currentPlayerIndex] = updatedWinner
            if (wonSet && newSets < rules.setsToWinMatch) {
                // Remise à zéro des legs des autres joueurs pour le nouveau set
                for (i in indices) {
                    if (i != state.currentPlayerIndex) {
                        this[i] = this[i].copy(legsWon = 0)
                    }
                }
            }
        }

        val record = VisitRecord(
            playerId = updatedWinner.id,
            playerName = updatedWinner.name,
            visitNumber = state.currentVisitNumber,
            throws = throws,
            netScore = throws.sumOf { it.effectivePoints },
            wasCheckout = true,
        )

        val matchFinished = newSets >= rules.setsToWinMatch
        return state.copy(
            players = updatedPlayers,
            currentVisitThrows = throws,
            visitStartSnapshotPlayer = null,
            history = state.history + record,
            currentSetNumber = if (wonSet && !matchFinished) state.currentSetNumber + 1 else state.currentSetNumber,
            status = if (matchFinished) MatchStatus.MATCH_FINISHED else MatchStatus.LEG_FINISHED,
            winnerId = if (matchFinished) updatedWinner.id else null,
            lastLegWinnerId = updatedWinner.id,
            lastFeedback = if (matchFinished) {
                RuleFeedbackEvent.MatchWon(updatedWinner.name)
            } else {
                RuleFeedbackEvent.LegWon(updatedWinner.name)
            },
        )
    }

    private fun isValidIn(segment: DartSegment, inMode: X01InMode, invalidHit: Boolean): Boolean {
        if (invalidHit) return false
        return when (inMode) {
            X01InMode.STRAIGHT_IN -> true
            X01InMode.DOUBLE_IN -> segment.isDoubleOutValid
            X01InMode.MASTER_IN -> segment.isMasterOutValid
        }
    }

    private fun isBustScore(
        remaining: Int,
        segment: DartSegment,
        outMode: X01OutMode,
        invalidHit: Boolean,
    ): Boolean {
        if (remaining < 0) return true
        if (remaining == 1 && outMode != X01OutMode.STRAIGHT_OUT) return true
        if (remaining == 0) {
            return invalidHit || !CheckoutCalculator.isValidFinish(segment, outMode)
        }
        return false
    }
}
