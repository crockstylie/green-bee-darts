package fr.antoinehory.greenbeedarts.domain.rules

import fr.antoinehory.greenbeedarts.domain.board.DartPhysicsConfig
import fr.antoinehory.greenbeedarts.domain.physics.DifficultyLevel

enum class X01InMode {
    STRAIGHT_IN,
    DOUBLE_IN,
    MASTER_IN,
}

enum class X01OutMode {
    STRAIGHT_OUT,
    DOUBLE_OUT,
    MASTER_OUT,
}

enum class CricketMode {
    STANDARD,
    CUT_THROAT,
    NO_SCORE,
}

/**
 * Configuration exhaustive immuable des règles d'une partie.
 */
data class DartRulesConfig(
    val mode: GameModeId = GameModeId.X01,
    val x01StartScore: Int = 501,
    val x01InMode: X01InMode = X01InMode.STRAIGHT_IN,
    val x01OutMode: X01OutMode = X01OutMode.DOUBLE_OUT,
    val legsToWinSet: Int = 1,
    val setsToWinMatch: Int = 1,
    val showCheckoutHint: Boolean = true,
    val maxVisits: Int? = null,
    val cricketMode: CricketMode = CricketMode.STANDARD,
    val cricketNumbers: List<Int> = DEFAULT_CRICKET_NUMBERS,
    val cricketRandomNumbers: Boolean = false,
    val cricketMarksToClose: Int = 3,
    // Around the Clock
    val atcOrder: AroundTheClockOrder = AroundTheClockOrder.ASC_1_20,
    val atcSkipBonus: Boolean = false,
    val atcRingFilter: AllowedRingFilter = AllowedRingFilter.ALL,
    // Shanghai
    val shanghaiStartRound: Int = 1,
    val shanghaiEndRound: Int = 7,
    val shanghaiInstantWin: Boolean = true,
    // Killer
    val killerStartingLives: Int = 3,
    val killerChargeOnDoubleOnly: Boolean = true,
    val killerSelfHitSuicide: Boolean = true,
    val killerBlindMode: Boolean = false,
    // Halve-It
    val halveItSequence: List<VariantTargetSpec> = DEFAULT_HALVE_IT_SEQUENCE,
    val halveItPenaltyPercent: Int = 50,
    // Bob's 27
    val bobs27StartScore: Int = 27,
    val bobs27IncludeBull: Boolean = true,
    val bobs27Elimination: Boolean = true,
    // High Score
    val highScoreVisits: Int = 7,
    val highScoreMultiplierBonus: Boolean = false,
    // Éditeur Custom
    val customBaseType: CustomBaseType = CustomBaseType.ACCUMULATION,
    val customMissPenaltyPercent: Int = 0,
    val customAllowedRing: AllowedRingFilter = AllowedRingFilter.ALL,
    val customTargets: List<VariantTargetSpec> = emptyList(),
    val customName: String = "",
    // Commun
    val difficulty: DifficultyLevel = DifficultyLevel.NORMAL,
    val physicsConfig: DartPhysicsConfig = DartPhysicsConfig(),
) {
    /** Empreinte canonique pour les futurs classements/favoris. */
    fun fingerprint(): String = buildString {
        append(mode.name)
        when (mode) {
            GameModeId.X01 -> append("_${x01StartScore}_${x01InMode.name}_${x01OutMode.name}_L${legsToWinSet}_S${setsToWinMatch}")
            GameModeId.CRICKET -> append("_${cricketMode.name}_M${cricketMarksToClose}_R${cricketRandomNumbers}")
            GameModeId.AROUND_THE_CLOCK -> append("_${atcOrder.name}_SK${atcSkipBonus}_${atcRingFilter.name}")
            GameModeId.SHANGHAI -> append("_${shanghaiStartRound}_${shanghaiEndRound}_SW${shanghaiInstantWin}")
            GameModeId.KILLER -> append("_L${killerStartingLives}_D${killerChargeOnDoubleOnly}_S${killerSelfHitSuicide}")
            GameModeId.HALVE_IT -> append("_P${halveItPenaltyPercent}_${halveItSequence.size}")
            GameModeId.BOBS_27 -> append("_S${bobs27StartScore}_B${bobs27IncludeBull}_E${bobs27Elimination}")
            GameModeId.HIGH_SCORE -> append("_V${highScoreVisits}_M${highScoreMultiplierBonus}")
            GameModeId.CUSTOM -> append("_${customBaseType.name}_${customAllowedRing.name}_P${customMissPenaltyPercent}_${customTargets.size}")
        }
        append("_${difficulty.name}")
    }

    companion object {
        val DEFAULT_CRICKET_NUMBERS: List<Int> = listOf(20, 19, 18, 17, 16, 15, 25)
        val X01_PRESETS: List<Int> = listOf(101, 301, 501, 701, 1001)
        val HIGH_SCORE_VISIT_PRESETS: List<Int> = listOf(3, 5, 7, 10)
        val DEFAULT_HALVE_IT_SEQUENCE: List<VariantTargetSpec> = listOf(
            VariantTargetSpec.number(15),
            VariantTargetSpec.number(16),
            VariantTargetSpec.ANY_DOUBLE,
            VariantTargetSpec.number(17),
            VariantTargetSpec.number(18),
            VariantTargetSpec.ANY_TRIPLE,
            VariantTargetSpec.number(19),
            VariantTargetSpec.number(20),
            VariantTargetSpec.BULL_ANY,
        )

        fun quick501(
            difficulty: DifficultyLevel = DifficultyLevel.NORMAL,
            physicsConfig: DartPhysicsConfig = DartPhysicsConfig(),
        ): DartRulesConfig = DartRulesConfig(
            mode = GameModeId.X01,
            x01StartScore = 501,
            x01InMode = X01InMode.STRAIGHT_IN,
            x01OutMode = X01OutMode.DOUBLE_OUT,
            legsToWinSet = 1,
            setsToWinMatch = 1,
            difficulty = difficulty,
            physicsConfig = physicsConfig,
        )

        fun quickCricket(
            difficulty: DifficultyLevel = DifficultyLevel.NORMAL,
            physicsConfig: DartPhysicsConfig = DartPhysicsConfig(),
        ): DartRulesConfig = DartRulesConfig(
            mode = GameModeId.CRICKET,
            cricketMode = CricketMode.STANDARD,
            cricketNumbers = DEFAULT_CRICKET_NUMBERS,
            cricketMarksToClose = 3,
            difficulty = difficulty,
            physicsConfig = physicsConfig,
        )
    }
}
