package fr.antoinehory.greenbeedarts.domain.rules

import fr.antoinehory.greenbeedarts.domain.board.DartSegment
import fr.antoinehory.greenbeedarts.domain.model.MatchState
import fr.antoinehory.greenbeedarts.domain.model.PlaySessionType
import fr.antoinehory.greenbeedarts.domain.model.PlayerState
import fr.antoinehory.greenbeedarts.domain.rules.handlers.AroundTheClockRuleHandler
import fr.antoinehory.greenbeedarts.domain.rules.handlers.Bobs27RuleHandler
import fr.antoinehory.greenbeedarts.domain.rules.handlers.CricketRuleHandler
import fr.antoinehory.greenbeedarts.domain.rules.handlers.CustomRuleHandler
import fr.antoinehory.greenbeedarts.domain.rules.handlers.HalveItRuleHandler
import fr.antoinehory.greenbeedarts.domain.rules.handlers.HighScoreRuleHandler
import fr.antoinehory.greenbeedarts.domain.rules.handlers.KillerRuleHandler
import fr.antoinehory.greenbeedarts.domain.rules.handlers.ShanghaiRuleHandler
import fr.antoinehory.greenbeedarts.domain.rules.handlers.X01RuleHandler

/**
 * Moteur de règles universel pur Kotlin (partagé Jeu Virtuel + Mode Compteur).
 * Embarque une pile d'annulation (Undo) illimitée par snapshots immuables.
 */
class DartRuleEngine(
    private val handlers: Map<GameModeId, RuleHandler> = mapOf(
        GameModeId.X01 to X01RuleHandler(),
        GameModeId.CRICKET to CricketRuleHandler(),
        GameModeId.AROUND_THE_CLOCK to AroundTheClockRuleHandler(),
        GameModeId.SHANGHAI to ShanghaiRuleHandler(),
        GameModeId.KILLER to KillerRuleHandler(),
        GameModeId.HALVE_IT to HalveItRuleHandler(),
        GameModeId.BOBS_27 to Bobs27RuleHandler(),
        GameModeId.HIGH_SCORE to HighScoreRuleHandler(),
        GameModeId.CUSTOM to CustomRuleHandler(),
    ),
) {
    private val undoStack = ArrayDeque<MatchState>()

    val canUndo: Boolean
        get() = undoStack.isNotEmpty()

    fun createMatch(
        matchId: String,
        sessionType: PlaySessionType,
        rules: DartRulesConfig,
        players: List<PlayerState>,
        randomSeed: Long = 42L,
    ): MatchState {
        require(players.isNotEmpty()) { "A match requires at least one player." }
        undoStack.clear()
        val handler = handlerFor(rules.mode)
        val initializedPlayers = handler.initializePlayers(players, rules, randomSeed)
        val activeCricketNumbers = handler.initializeActiveCricketNumbers(rules, randomSeed)
        return MatchState(
            matchId = matchId,
            sessionType = sessionType,
            rules = rules,
            players = initializedPlayers,
            visitStartSnapshotPlayer = initializedPlayers.first(),
            activeCricketNumbers = activeCricketNumbers,
        )
    }

    /** Retourne les cibles actives recommandées pour le joueur courant (halo + bot IA). */
    fun recommendedTargets(state: MatchState): List<VariantTargetSpec> =
        handlerFor(state.rules.mode).recommendedTargets(state)

    fun applyThrow(
        state: MatchState,
        segment: DartSegment,
        wasBounceOut: Boolean = false,
        wasRobinHood: Boolean = false,
        impactX: Float? = null,
        impactY: Float? = null,
        angleOffsetRad: Float = 0f,
    ): MatchState {
        val next = handlerFor(state.rules.mode).applyThrow(
            state = state,
            segment = segment,
            wasBounceOut = wasBounceOut,
            wasRobinHood = wasRobinHood,
            impactX = impactX,
            impactY = impactY,
            angleOffsetRad = angleOffsetRad,
        )
        if (next != state) {
            undoStack.addLast(state)
        }
        return next
    }

    fun advanceVisit(state: MatchState): MatchState {
        val next = handlerFor(state.rules.mode).advanceVisit(state)
        if (next != state) {
            undoStack.addLast(state)
        }
        return next
    }

    fun startNextLeg(state: MatchState): MatchState {
        val next = handlerFor(state.rules.mode).startNextLeg(state)
        if (next != state) {
            undoStack.addLast(state)
        }
        return next
    }

    fun undo(current: MatchState): MatchState =
        undoStack.removeLastOrNull() ?: current

    fun clearHistory() {
        undoStack.clear()
    }

    private fun handlerFor(mode: GameModeId): RuleHandler =
        handlers[mode] ?: handlers.getValue(GameModeId.X01)
}
