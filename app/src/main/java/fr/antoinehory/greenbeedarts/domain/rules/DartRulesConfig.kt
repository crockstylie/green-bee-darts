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
    val difficulty: DifficultyLevel = DifficultyLevel.NORMAL,
    val physicsConfig: DartPhysicsConfig = DartPhysicsConfig(),
) {
    /** Empreinte canonique pour les futurs classements/favoris. */
    fun fingerprint(): String = buildString {
        append(mode.name)
        when (mode) {
            GameModeId.X01 -> append("_${x01StartScore}_${x01InMode.name}_${x01OutMode.name}_L${legsToWinSet}_S${setsToWinMatch}")
            GameModeId.CRICKET -> append("_${cricketMode.name}_M${cricketMarksToClose}_R${cricketRandomNumbers}")
            else -> append("_${difficulty.name}")
        }
    }

    companion object {
        val DEFAULT_CRICKET_NUMBERS: List<Int> = listOf(20, 19, 18, 17, 16, 15, 25)
        val X01_PRESETS: List<Int> = listOf(101, 301, 501, 701, 1001)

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
