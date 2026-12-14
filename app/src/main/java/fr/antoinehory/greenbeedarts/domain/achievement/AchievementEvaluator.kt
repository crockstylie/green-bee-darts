package fr.antoinehory.greenbeedarts.domain.achievement

import fr.antoinehory.greenbeedarts.domain.board.RingType
import fr.antoinehory.greenbeedarts.domain.model.DartThrowRecord
import fr.antoinehory.greenbeedarts.domain.model.MatchState
import fr.antoinehory.greenbeedarts.domain.model.MatchStatus
import fr.antoinehory.greenbeedarts.domain.model.PlaySessionType
import fr.antoinehory.greenbeedarts.domain.model.PlayerType
import fr.antoinehory.greenbeedarts.domain.model.RuleFeedbackEvent
import fr.antoinehory.greenbeedarts.domain.physics.DifficultyLevel
import fr.antoinehory.greenbeedarts.domain.rules.CustomBaseType
import fr.antoinehory.greenbeedarts.domain.rules.GameModeId
import fr.antoinehory.greenbeedarts.domain.rules.X01OutMode
import kotlin.math.roundToLong

/**
 * Résultat pur d'évaluation de succès, événements et classements.
 */
data class AchievementEvaluationResult(
    val unlockedIds: Set<AchievementId> = emptySet(),
    val incrementalDeltas: Map<AchievementId, Int> = emptyMap(),
    val lifetimeDeltas: Map<AchievementId, Int> = emptyMap(),
    val absoluteSteps: Map<AchievementId, Int> = emptyMap(),
    val eventsToIncrement: Map<PlayEventId, Int> = emptyMap(),
    val leaderboardScores: Map<LeaderboardId, Long> = emptyMap(),
    val newlyWonMode: GameModeId? = null,
    val beatPubLegend: Boolean = false,
    val fast501Darts: Int? = null,
    val best501ThreeDaX100: Long? = null,
    val highScoreValue: Int? = null,
    val bobs27Value: Int? = null,
) {
    val isEmpty: Boolean
        get() = unlockedIds.isEmpty() &&
            incrementalDeltas.isEmpty() &&
            lifetimeDeltas.isEmpty() &&
            absoluteSteps.isEmpty() &&
            eventsToIncrement.isEmpty() &&
            leaderboardScores.isEmpty()
}

/**
 * Évaluateur pur Kotlin garantissant l'anti-triche strict (`PLAY_GAMES_SPEC.md`) :
 * - Les actions d'un Bot IA (`PlayerType.BOT`) ne déclenchent jamais rien.
 * - Les succès/classements `VIRTUAL_ONLY` ignorent totalement le Mode Compteur réel.
 * - Les succès `SCORER_ONLY` ignorent totalement le Jeu Virtuel.
 */
object AchievementEvaluator {

    fun evaluateThrow(
        previousState: MatchState,
        updatedState: MatchState,
        record: DartThrowRecord,
    ): AchievementEvaluationResult {
        val actor = previousState.currentPlayer
        if (actor.type != PlayerType.HUMAN) {
            return AchievementEvaluationResult()
        }

        val isVirtual = updatedState.sessionType == PlaySessionType.VIRTUAL_DARTS
        if (!isVirtual) {
            // En Mode Compteur, aucun succès/événement d'adresse virtuelle n'est accordé.
            return AchievementEvaluationResult()
        }

        val unlocked = linkedSetOf<AchievementId>()
        val lifetimeDeltas = linkedMapOf<AchievementId, Int>()
        val incrementalDeltas = linkedMapOf<AchievementId, Int>()
        val events = linkedMapOf<PlayEventId, Int>()

        fun unlock(id: AchievementId) {
            unlocked += id
            lifetimeDeltas[id] = (lifetimeDeltas[id] ?: 0) + 1
        }

        fun incEvent(eventId: PlayEventId, delta: Int = 1) {
            if (delta > 0) events[eventId] = (events[eventId] ?: 0) + delta
        }

        // Fléchette lancée virtuelle
        incEvent(PlayEventId.DARTS_THROWN, 1)
        incrementalDeltas[AchievementId.PUB_REGULAR] = 1
        lifetimeDeltas[AchievementId.PUB_REGULAR] = 1

        // Collisions & rebonds réalistes
        if (record.wasRobinHood && updatedState.rules.physicsConfig.dartCollisionEnabled) {
            unlock(AchievementId.ROBIN_HOOD)
        }
        if (record.wasBounceOut && updatedState.rules.physicsConfig.wireBounceEnabled) {
            unlock(AchievementId.CURSE_OF_THE_WIRE)
            incEvent(PlayEventId.WIRE_BOUNCEOUTS, 1)
        }

        // Double Bull (50)
        if (!record.wasBounceOut && !record.wasRobinHood && record.segment.ring == RingType.DOUBLE_BULL) {
            unlock(AchievementId.BEE_STING_BULL)
            incEvent(PlayEventId.BULLSEYES_HIT, 1)
        }

        // Analyse de la volée en cours (1..3 fléchettes)
        val visitThrows = updatedState.currentVisitThrows.ifEmpty {
            updatedState.history.lastOrNull()?.takeIf { it.playerId == actor.id }?.throws.orEmpty()
        }
        val visitPoints = visitThrows
            .filterNot { it.wasBounceOut || it.wasRobinHood }
            .sumOf { it.effectivePoints }
        val visitIsBust = updatedState.lastFeedback is RuleFeedbackEvent.Bust

        val isX01 = updatedState.rules.mode == GameModeId.X01 ||
            (updatedState.rules.mode == GameModeId.CUSTOM && updatedState.rules.customBaseType == CustomBaseType.COUNTDOWN)

        if (!visitIsBust) {
            if (visitPoints >= 60) {
                unlock(AchievementId.ON_THE_OCHE)
            }
            if (isX01 && visitPoints >= 100 && visitThrows.size == 3) {
                unlock(AchievementId.TON_UP)
            }
            if (isX01 && visitPoints >= 140 && visitThrows.size == 3) {
                unlock(AchievementId.TON_40)
            }
            val threeT20 = visitThrows.size == 3 && visitThrows.all {
                !it.wasBounceOut && !it.wasRobinHood && it.segment.number == 20 && it.segment.ring == RingType.TRIPLE
            }
            if (threeT20) {
                unlock(AchievementId.ONE_HUNDRED_AND_EIGHTY)
                incEvent(PlayEventId.ONE_EIGHTIES_SCORED, 1)
            }
            val threeBulls = visitThrows.size == 3 && visitThrows.all {
                !it.wasBounceOut && !it.wasRobinHood &&
                    (it.segment.ring == RingType.BULL || it.segment.ring == RingType.DOUBLE_BULL)
            }
            if (threeBulls) {
                unlock(AchievementId.HAT_TRICK)
            }
        }

        // Shanghai
        if (updatedState.lastFeedback is RuleFeedbackEvent.Shanghai) {
            unlock(AchievementId.SHANGHAI_EXPRESS)
        }

        // White Horse (3 triples distincts sur des numéros Cricket ouverts en début de volée)
        if (updatedState.rules.mode == GameModeId.CRICKET && visitThrows.size == 3) {
            val activeNums = updatedState.activeCricketNumbers.ifEmpty { updatedState.rules.cricketNumbers }
            val startMarks = previousState.visitStartSnapshotPlayer?.cricketMarks ?: emptyMap()
            val marksToClose = updatedState.rules.cricketMarksToClose.coerceIn(1, 5)
            val validTriples = visitThrows.filter {
                !it.wasBounceOut && !it.wasRobinHood &&
                    it.segment.ring == RingType.TRIPLE &&
                    it.segment.number in activeNums &&
                    (startMarks[it.segment.number] ?: 0) < marksToClose
            }
            if (validTriples.size == 3 && validTriples.map { it.segment.number }.distinct().size == 3) {
                unlock(AchievementId.WHITE_HORSE)
            }
        }

        // Checkout / Leg won / 170 / 9-Darter
        val legJustWon = updatedState.status == MatchStatus.LEG_FINISHED ||
            updatedState.status == MatchStatus.MATCH_FINISHED
        if (legJustWon && isX01 && updatedState.lastLegWinnerId == actor.id) {
            incEvent(PlayEventId.CHECKOUTS_COMPLETED, 1)
            val checkoutScore = visitThrows
                .filterNot { it.wasBounceOut || it.wasRobinHood }
                .sumOf { it.effectivePoints }
            if (checkoutScore >= 100) {
                unlock(AchievementId.TON_CHECKOUT)
            }
            if (checkoutScore == 170 && updatedState.rules.x01StartScore >= 170) {
                unlock(AchievementId.THE_BIG_FISH)
            }
            val isStandard501DoubleOut = updatedState.rules.mode == GameModeId.X01 &&
                updatedState.rules.x01StartScore == 501 &&
                updatedState.rules.x01OutMode == X01OutMode.DOUBLE_OUT
            if (isStandard501DoubleOut && updatedState.players.firstOrNull { it.id == actor.id }?.totalDartsThrown == 9) {
                unlock(AchievementId.NINE_DARTER_LEGEND)
            }
        }

        return AchievementEvaluationResult(
            unlockedIds = unlocked,
            incrementalDeltas = incrementalDeltas,
            lifetimeDeltas = lifetimeDeltas,
            eventsToIncrement = events,
        )
    }

    fun evaluateMatchFinished(
        state: MatchState,
        usedSensorAim: Boolean,
        previouslyWonModes: Set<GameModeId>,
        total180sAfterMatch: Int,
        pubLegendWinsAfterMatch: Int,
    ): AchievementEvaluationResult {
        if (state.status != MatchStatus.MATCH_FINISHED) return AchievementEvaluationResult()

        val humanPlayers = state.players.filter { it.type == PlayerType.HUMAN }
        if (humanPlayers.isEmpty()) return AchievementEvaluationResult()

        val isVirtual = state.sessionType == PlaySessionType.VIRTUAL_DARTS
        val isScorer = state.sessionType == PlaySessionType.REAL_BOARD_SCORER
        val humanIds = humanPlayers.map { it.id }.toSet()
        val winnerIsHuman = state.winnerId != null && state.winnerId in humanIds
        val primaryHuman = state.winner?.takeIf { it.type == PlayerType.HUMAN } ?: humanPlayers.first()
        val isMultiplayer = state.players.size >= 2

        val unlocked = linkedSetOf<AchievementId>()
        val incrementalDeltas = linkedMapOf<AchievementId, Int>()
        val lifetimeDeltas = linkedMapOf<AchievementId, Int>()
        val absoluteSteps = linkedMapOf<AchievementId, Int>()
        val events = linkedMapOf<PlayEventId, Int>()
        val leaderboards = linkedMapOf<LeaderboardId, Long>()

        fun unlock(id: AchievementId) {
            unlocked += id
            lifetimeDeltas[id] = (lifetimeDeltas[id] ?: 0) + 1
        }

        fun incEvent(eventId: PlayEventId, delta: Int = 1) {
            if (delta > 0) events[eventId] = (events[eventId] ?: 0) + delta
        }

        // ANY_MODE
        unlock(AchievementId.FIRST_POUR)
        incEvent(PlayEventId.MATCHES_COMPLETED, 1)

        if (isMultiplayer) {
            unlock(AchievementId.A_ROUND_FOR_FRIENDS)
            incEvent(PlayEventId.MULTIPLAYER_MATCHES, 1)
        }

        var newlyWonMode: GameModeId? = null
        if (winnerIsHuman) {
            val allWonModes = previouslyWonModes + state.rules.mode
            newlyWonMode = state.rules.mode
            absoluteSteps[AchievementId.RULE_CONNOISSEUR] = allWonModes.size.coerceAtMost(AchievementId.RULE_CONNOISSEUR.targetSteps)
            lifetimeDeltas[AchievementId.RULE_CONNOISSEUR] = 1
            if (allWonModes.size >= AchievementId.RULE_CONNOISSEUR.targetSteps) {
                unlocked += AchievementId.RULE_CONNOISSEUR
            }
        }

        // SCORER_ONLY
        if (isScorer) {
            incrementalDeltas[AchievementId.CHALK_KEEPER] = 1
            lifetimeDeltas[AchievementId.CHALK_KEEPER] = 1
            incEvent(PlayEventId.SCORER_MATCHES, 1)
        }

        // VIRTUAL_ONLY
        var beatPubLegend = false
        var fast501Darts: Int? = null
        var best501ThreeDaX100: Long? = null
        var highScoreValue: Int? = null
        var bobs27Value: Int? = null

        if (isVirtual) {
            val hasBotLegend = state.players.any {
                it.type == PlayerType.BOT && (it.botDifficulty ?: state.rules.difficulty) == DifficultyLevel.PUB_LEGEND
            }
            if (winnerIsHuman) {
                when (state.rules.mode) {
                    GameModeId.CRICKET -> unlock(AchievementId.CRICKET_MASTER)
                    GameModeId.KILLER -> unlock(AchievementId.PUB_KILLER)
                    GameModeId.AROUND_THE_CLOCK -> unlock(AchievementId.AROUND_THE_PUB)
                    GameModeId.HALVE_IT -> {
                        val humanVisits = state.history.filter { it.playerId == primaryHuman.id }
                        val wasHalved = humanVisits.any { v ->
                            v.throws.size == 3 && v.throws.all { it.effectivePoints == 0 }
                        }
                        if (!wasHalved) unlock(AchievementId.UNSCATHED_HALVE_IT)
                    }
                    GameModeId.BOBS_27 -> {
                        if (primaryHuman.score > 0 && !primaryHuman.isEliminated) {
                            unlock(AchievementId.BOBS_27_SURVIVOR)
                            bobs27Value = primaryHuman.score
                            leaderboards[LeaderboardId.BOBS_27_HIGH_SCORE] = primaryHuman.score.toLong()
                        }
                    }
                    GameModeId.HIGH_SCORE -> {
                        if (state.rules.highScoreVisits == 7 && primaryHuman.score > 0) {
                            highScoreValue = primaryHuman.score
                            leaderboards[LeaderboardId.BEST_HIGH_SCORE] = primaryHuman.score.toLong()
                        }
                    }
                    GameModeId.X01 -> {
                        if (state.rules.x01StartScore == 501 && state.rules.x01OutMode == X01OutMode.DOUBLE_OUT) {
                            val avgX100 = (primaryHuman.threeDartAverage * 100f).roundToLong()
                            if (avgX100 > 0L) {
                                best501ThreeDaX100 = avgX100
                                leaderboards[LeaderboardId.BEST_501_3DART_AVERAGE] = avgX100
                            }
                            if (state.rules.setsToWinMatch == 1 && state.rules.legsToWinSet == 1 && primaryHuman.totalDartsThrown >= 9) {
                                fast501Darts = primaryHuman.totalDartsThrown
                                leaderboards[LeaderboardId.FASTEST_501_DARTS] = primaryHuman.totalDartsThrown.toLong()
                            }
                        }
                    }
                    else -> Unit
                }

                // Around the clock terminé même en solo
                if (hasBotLegend) {
                    unlock(AchievementId.BEENNESS_LEGEND)
                    beatPubLegend = true
                    leaderboards[LeaderboardId.PUB_LEGEND_WINS] = (pubLegendWinsAfterMatch + 1).toLong()
                }
                if (usedSensorAim && (state.rules.difficulty == DifficultyLevel.HARD || state.rules.difficulty == DifficultyLevel.PUB_LEGEND)) {
                    unlock(AchievementId.STEADY_HAND)
                }
            }

            if (total180sAfterMatch > 0) {
                leaderboards[LeaderboardId.TOTAL_180S] = total180sAfterMatch.toLong()
            }
        }

        return AchievementEvaluationResult(
            unlockedIds = unlocked,
            incrementalDeltas = incrementalDeltas,
            lifetimeDeltas = lifetimeDeltas,
            absoluteSteps = absoluteSteps,
            eventsToIncrement = events,
            leaderboardScores = leaderboards,
            newlyWonMode = newlyWonMode,
            beatPubLegend = beatPubLegend,
            fast501Darts = fast501Darts,
            best501ThreeDaX100 = best501ThreeDaX100,
            highScoreValue = highScoreValue,
            bobs27Value = bobs27Value,
        )
    }
}
