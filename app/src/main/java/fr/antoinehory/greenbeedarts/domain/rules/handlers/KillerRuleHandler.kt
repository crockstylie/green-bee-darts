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
import kotlin.random.Random

/**
 * Gestionnaire pur Kotlin pour Killer (numéro personnel unique, charge des vies, mode suicide optionnel).
 */
class KillerRuleHandler : RuleHandler {

    override fun initializePlayers(players: List<PlayerState>, rules: DartRulesConfig): List<PlayerState> =
        initializePlayers(players, rules, randomSeed = 42L)

    override fun initializePlayers(
        players: List<PlayerState>,
        rules: DartRulesConfig,
        randomSeed: Long,
    ): List<PlayerState> {
        val pool = (1..20).shuffled(Random(randomSeed))
        return players.mapIndexed { idx, player ->
            val assigned = pool[idx % pool.size]
            player.copy(
                score = 0,
                hasStartedScoring = true,
                totalDartsThrown = 0,
                totalPointsScored = 0,
                first9Points = 0,
                first9Darts = 0,
                killerNumber = assigned,
                killerLives = 0,
                isKiller = false,
                isEliminated = false,
                completedVisits = 0,
                cricketMarks = emptyMap(),
            )
        }
    }

    override fun recommendedTargets(state: MatchState): List<VariantTargetSpec> {
        val current = state.currentPlayer
        if (!current.isKiller) {
            val own = current.killerNumber ?: return emptyList()
            return listOf(
                if (state.rules.killerChargeOnDoubleOnly) VariantTargetSpec.exactDouble(own)
                else VariantTargetSpec.number(own),
            )
        }
        return state.players
            .filterIndexed { idx, p -> idx != state.currentPlayerIndex && !p.isEliminated && p.killerNumber != null }
            .mapNotNull { p ->
                val num = p.killerNumber ?: return@mapNotNull null
                if (state.rules.killerChargeOnDoubleOnly) VariantTargetSpec.exactDouble(num)
                else VariantTargetSpec.number(num)
            }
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
        val maxLives = rules.killerStartingLives.coerceIn(1, 9)
        val deadDart = wasBounceOut || wasRobinHood
        val isValidRing = !deadDart && segment.ring != RingType.MISS &&
            (!rules.killerChargeOnDoubleOnly || segment.ring.isDouble)
        val hitDelta = if (!isValidRing) 0 else if (rules.killerChargeOnDoubleOnly) 1 else segment.multiplier.coerceAtLeast(1)

        val updatedPlayers = state.players.toMutableList()
        var actor = updatedPlayers[state.currentPlayerIndex]
        var feedback: RuleFeedbackEvent? = when {
            wasRobinHood -> RuleFeedbackEvent.RobinHood(actor.name)
            wasBounceOut -> RuleFeedbackEvent.BounceOut(actor.name)
            else -> null
        }

        val first9Add = if (actor.first9Darts < 9) 1 else 0
        var effectivePoints = 0

        if (hitDelta > 0) {
            val targetIdx = updatedPlayers.indexOfFirst { !it.isEliminated && it.killerNumber == segment.number }
            if (targetIdx == state.currentPlayerIndex) {
                if (!actor.isKiller) {
                    val newLives = (actor.killerLives + hitDelta).coerceAtMost(maxLives)
                    val becameKiller = newLives >= maxLives
                    actor = actor.copy(
                        killerLives = newLives,
                        score = newLives,
                        isKiller = becameKiller,
                    )
                    effectivePoints = hitDelta * 10
                    feedback = if (becameKiller) {
                        RuleFeedbackEvent.BecameKiller(actor.name, actor.killerNumber ?: 0)
                    } else {
                        RuleFeedbackEvent.HitTarget("${actor.killerNumber} ($newLives/$maxLives)")
                    }
                } else if (rules.killerSelfHitSuicide) {
                    val newLives = (actor.killerLives - hitDelta).coerceAtLeast(0)
                    val eliminated = newLives == 0
                    actor = actor.copy(
                        killerLives = newLives,
                        score = newLives,
                        isEliminated = eliminated,
                    )
                    feedback = if (eliminated) {
                        RuleFeedbackEvent.Eliminated(actor.name)
                    } else {
                        RuleFeedbackEvent.KillerAttack(actor.name, newLives)
                    }
                }
            } else if (targetIdx >= 0 && actor.isKiller) {
                val victim = updatedPlayers[targetIdx]
                val newLives = (victim.killerLives - hitDelta).coerceAtLeast(0)
                val eliminated = newLives == 0
                updatedPlayers[targetIdx] = victim.copy(
                    killerLives = newLives,
                    score = newLives,
                    isEliminated = eliminated,
                )
                effectivePoints = hitDelta * 15
                feedback = if (eliminated) {
                    RuleFeedbackEvent.Eliminated(victim.name)
                } else {
                    RuleFeedbackEvent.KillerAttack(victim.name, newLives)
                }
            }
        }

        actor = actor.copy(
            totalDartsThrown = actor.totalDartsThrown + 1,
            totalPointsScored = actor.totalPointsScored + effectivePoints,
            first9Darts = actor.first9Darts + first9Add,
            first9Points = actor.first9Points + if (first9Add > 0) effectivePoints else 0,
        )
        updatedPlayers[state.currentPlayerIndex] = actor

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

        val alive = updatedPlayers.filter { !it.isEliminated }
        if (updatedPlayers.size > 1 && alive.size <= 1) {
            val winner = alive.firstOrNull() ?: actor
            val visitRecord = VisitRecord(
                playerId = actor.id,
                playerName = actor.name,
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
                winnerId = winner.id,
                lastLegWinnerId = winner.id,
                lastFeedback = RuleFeedbackEvent.MatchWon(winner.name),
            )
        }

        return state.copy(
            players = updatedPlayers,
            currentVisitThrows = updatedThrows,
            lastFeedback = feedback ?: state.lastFeedback,
        )
    }

    override fun advanceVisit(state: MatchState): MatchState {
        if (state.status != MatchStatus.IN_PROGRESS) return state
        val updatedPlayers = state.players.toMutableList()
        val actor = updatedPlayers[state.currentPlayerIndex]
        updatedPlayers[state.currentPlayerIndex] = actor.copy(completedVisits = actor.completedVisits + 1)

        val visitRecord = VisitRecord(
            playerId = actor.id,
            playerName = actor.name,
            visitNumber = state.currentVisitNumber,
            throws = state.currentVisitThrows,
            netScore = state.currentVisitThrows.sumOf { it.effectivePoints },
        )

        var nextIndex = (state.currentPlayerIndex + 1) % updatedPlayers.size
        var safety = 0
        while (updatedPlayers[nextIndex].isEliminated && safety < updatedPlayers.size) {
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
            history = if (state.currentVisitThrows.isNotEmpty()) state.history + visitRecord else state.history,
            lastFeedback = null,
        )
    }

    override fun startNextLeg(state: MatchState): MatchState = state
}
