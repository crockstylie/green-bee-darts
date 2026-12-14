package fr.antoinehory.greenbeedarts.domain.rules

import fr.antoinehory.greenbeedarts.domain.board.DartSegment
import fr.antoinehory.greenbeedarts.domain.model.MatchState
import fr.antoinehory.greenbeedarts.domain.model.PlayerState

/**
 * Contrat modulaire d'une variante de règles.
 * Chaque variante (X01, Cricket, puis les 6 autres au Lot 2) implémente cette interface.
 */
interface RuleHandler {
    fun initializePlayers(players: List<PlayerState>, rules: DartRulesConfig): List<PlayerState>

    fun initializeActiveCricketNumbers(rules: DartRulesConfig, randomSeed: Long): List<Int> = emptyList()

    fun applyThrow(
        state: MatchState,
        segment: DartSegment,
        wasBounceOut: Boolean,
        wasRobinHood: Boolean,
        impactX: Float?,
        impactY: Float?,
        angleOffsetRad: Float,
    ): MatchState

    fun advanceVisit(state: MatchState): MatchState

    fun startNextLeg(state: MatchState): MatchState
}
