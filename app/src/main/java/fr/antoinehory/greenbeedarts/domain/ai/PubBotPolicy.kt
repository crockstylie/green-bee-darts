package fr.antoinehory.greenbeedarts.domain.ai

import fr.antoinehory.greenbeedarts.domain.board.DartSegment
import fr.antoinehory.greenbeedarts.domain.board.DartboardGeometry
import fr.antoinehory.greenbeedarts.domain.model.MatchState
import fr.antoinehory.greenbeedarts.domain.physics.DifficultyLevel
import fr.antoinehory.greenbeedarts.domain.physics.ThrowInput
import fr.antoinehory.greenbeedarts.domain.rules.AllowedRingFilter
import fr.antoinehory.greenbeedarts.domain.rules.CheckoutCalculator
import fr.antoinehory.greenbeedarts.domain.rules.CustomBaseType
import fr.antoinehory.greenbeedarts.domain.rules.DartRuleEngine
import fr.antoinehory.greenbeedarts.domain.rules.GameModeId
import fr.antoinehory.greenbeedarts.domain.rules.TargetSpecKind
import fr.antoinehory.greenbeedarts.domain.rules.VariantTargetSpec
import fr.antoinehory.greenbeedarts.domain.rules.X01InMode
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.ln
import kotlin.math.sqrt
import kotlin.random.Random

/**
 * Implémentation pure Kotlin de l'IA Pub alignée sur [DifficultyLevel].
 * Choisit la meilleure cible tactique pour chacune des 8 variantes (+ Custom)
 * puis applique une dispersion gaussienne réaliste autour du point visé.
 */
class PubBotPolicy(
    private val ruleEngine: DartRuleEngine = DartRuleEngine(),
) : DartBotPolicy {

    override fun chooseTargetSegment(state: MatchState, difficulty: DifficultyLevel): DartSegment {
        val rules = state.rules
        val player = state.currentPlayer
        return when (rules.mode) {
            GameModeId.X01 -> chooseX01Target(state)
            GameModeId.CRICKET -> chooseCricketTarget(state)
            GameModeId.HIGH_SCORE -> if (difficulty == DifficultyLevel.EASY) DartSegment.single(20) else DartSegment.triple(20)
            GameModeId.AROUND_THE_CLOCK -> {
                val target = ruleEngine.recommendedTargets(state).firstOrNull()
                target?.toPreferredSegment(rules.atcRingFilter, preferTriple = rules.atcSkipBonus)
                    ?: DartSegment.single(20)
            }
            GameModeId.SHANGHAI -> {
                val target = ruleEngine.recommendedTargets(state).firstOrNull()
                val num = target?.number ?: 20
                val mask = player.roundHitMask
                // Tente d'abord le Triple, puis le Double, puis le Simple pour viser un Shanghai
                when {
                    (mask and 0b100) == 0 -> DartSegment.triple(num)
                    (mask and 0b010) == 0 -> DartSegment.double(num)
                    else -> DartSegment.single(num)
                }
            }
            GameModeId.KILLER -> {
                val targets = ruleEngine.recommendedTargets(state)
                val chosen = targets.firstOrNull()
                chosen?.toPreferredSegment(
                    if (rules.killerChargeOnDoubleOnly) AllowedRingFilter.DOUBLES_ONLY else AllowedRingFilter.ALL,
                    preferTriple = !rules.killerChargeOnDoubleOnly,
                ) ?: DartSegment.double(20)
            }
            GameModeId.HALVE_IT, GameModeId.BOBS_27 -> {
                val target = ruleEngine.recommendedTargets(state).firstOrNull()
                target?.toPreferredSegment(AllowedRingFilter.ALL, preferTriple = true) ?: DartSegment.triple(20)
            }
            GameModeId.CUSTOM -> when (rules.customBaseType) {
                CustomBaseType.COUNTDOWN -> chooseX01Target(state)
                CustomBaseType.CLOSURE -> chooseCricketTarget(state)
                CustomBaseType.SEQUENCE -> {
                    val target = ruleEngine.recommendedTargets(state).firstOrNull()
                    target?.toPreferredSegment(rules.customAllowedRing, preferTriple = true) ?: DartSegment.triple(20)
                }
                CustomBaseType.ACCUMULATION -> when (rules.customAllowedRing) {
                    AllowedRingFilter.DOUBLES_ONLY -> DartSegment.double(20)
                    AllowedRingFilter.TRIPLES_ONLY -> DartSegment.triple(20)
                    AllowedRingFilter.SINGLES_ONLY -> DartSegment.single(20)
                    AllowedRingFilter.ALL -> if (difficulty == DifficultyLevel.EASY) DartSegment.single(20) else DartSegment.triple(20)
                }
            }
        }
    }

    override fun buildThrowInput(
        state: MatchState,
        difficulty: DifficultyLevel,
        seed: Long,
    ): ThrowInput {
        val targetSegment = chooseTargetSegment(state, difficulty)
        val (baseX, baseY) = DartboardGeometry.centerPointOf(targetSegment)
        val rng = Random(seed)

        // Dispersion d'intention du bot autour du centre de la case visée
        val sigma = difficulty.botSigma
        val aimX = (baseX + nextGaussian(rng) * sigma * 0.85f).coerceIn(-1.25f, 1.25f)
        val aimY = (baseY + nextGaussian(rng) * sigma * 0.85f).coerceIn(-1.25f, 1.25f)
        val powerNoise = nextGaussian(rng) * (difficulty.sweetSpotHalfWidth * 0.45f)
        val power = (DifficultyLevel.SWEET_SPOT_CENTER_POWER + powerNoise).coerceIn(0.25f, 1.0f)

        return ThrowInput(
            aimX = aimX,
            aimY = aimY,
            power01 = power,
            holdDurationMs = 450L,
            seed = seed xor 0x5DEECE66DL,
        )
    }

    private fun chooseX01Target(state: MatchState): DartSegment {
        val player = state.currentPlayer
        val rules = state.rules
        if (!player.hasStartedScoring) {
            return when (rules.x01InMode) {
                X01InMode.DOUBLE_IN -> DartSegment.double(20)
                X01InMode.MASTER_IN -> DartSegment.triple(20)
                X01InMode.STRAIGHT_IN -> DartSegment.triple(20)
            }
        }
        val checkout = CheckoutCalculator.suggest(
            remaining = player.score,
            outMode = rules.x01OutMode,
            dartsLeft = state.dartsLeftInVisit,
        )
        return checkout.firstOrNull() ?: DartSegment.triple(20)
    }

    private fun chooseCricketTarget(state: MatchState): DartSegment {
        val rules = state.rules
        val numbers = state.activeCricketNumbers.ifEmpty { rules.cricketNumbers }
        val marksToClose = rules.cricketMarksToClose
        val player = state.currentPlayer
        val opponents = state.players.filterIndexed { idx, _ -> idx != state.currentPlayerIndex }

        // Priorise un numéro ouvert le plus élevé
        val bestOpen = numbers
            .filter { (player.cricketMarks[it] ?: 0) < marksToClose }
            .maxOrNull()
        if (bestOpen != null) {
            return if (bestOpen == 25) DartSegment.DOUBLE_BULL else DartSegment.triple(bestOpen)
        }

        // Si tout est fermé, marque sur un numéro encore ouvert chez un adversaire
        val scoringNumber = numbers
            .filter { num -> opponents.any { (it.cricketMarks[num] ?: 0) < marksToClose } }
            .maxOrNull()
        if (scoringNumber != null) {
            return if (scoringNumber == 25) DartSegment.DOUBLE_BULL else DartSegment.triple(scoringNumber)
        }
        return DartSegment.triple(20)
    }

    private fun VariantTargetSpec.toPreferredSegment(
        ringFilter: AllowedRingFilter,
        preferTriple: Boolean,
    ): DartSegment = when (kind) {
        TargetSpecKind.NUMBER -> {
            if (number == 25) {
                if (ringFilter == AllowedRingFilter.DOUBLES_ONLY) DartSegment.DOUBLE_BULL else DartSegment.BULL
            } else {
                when (ringFilter) {
                    AllowedRingFilter.SINGLES_ONLY -> DartSegment.single(number)
                    AllowedRingFilter.DOUBLES_ONLY -> DartSegment.double(number)
                    AllowedRingFilter.TRIPLES_ONLY -> DartSegment.triple(number)
                    AllowedRingFilter.ALL -> if (preferTriple) DartSegment.triple(number) else DartSegment.single(number)
                }
            }
        }
        TargetSpecKind.ANY_DOUBLE -> DartSegment.double(20)
        TargetSpecKind.ANY_TRIPLE -> DartSegment.triple(20)
        TargetSpecKind.BULL_ANY -> DartSegment.DOUBLE_BULL
        TargetSpecKind.DOUBLE_BULL -> DartSegment.DOUBLE_BULL
        TargetSpecKind.EXACT_DOUBLE -> if (number == 25) DartSegment.DOUBLE_BULL else DartSegment.double(number)
    }

    private fun nextGaussian(rng: Random): Float {
        val u1 = rng.nextDouble().coerceAtLeast(1e-7)
        val u2 = rng.nextDouble()
        return (sqrt(-2.0 * ln(u1)) * cos(2.0 * PI * u2)).toFloat()
    }
}
