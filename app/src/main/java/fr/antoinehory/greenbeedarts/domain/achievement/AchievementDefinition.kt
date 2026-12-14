package fr.antoinehory.greenbeedarts.domain.achievement

/**
 * Portée d'éligibilité anti-triche (ADR-004, PLAY_GAMES_SPEC.md).
 */
enum class EligibilityScope {
    /** Uniquement en Jeu Virtuel par un joueur humain. */
    VIRTUAL_ONLY,

    /** Uniquement en Mode Compteur réel par un joueur humain. */
    SCORER_ONLY,

    /** Valide dans les deux modes (humain uniquement). */
    ANY_MODE,
}

enum class AchievementType {
    STANDARD,
    INCREMENTAL,
}

/**
 * Rangs de maîtrise locaux alimentés par [lifetimeCount] (même après déblocage Play Jeux).
 */
enum class MasteryRank(val minCount: Int) {
    NONE(0),
    COPPER(1),
    BRASS(5),
    SILVER(15),
    GOLD(50),
    BEENNESS_RESERVE(100);

    companion object {
        fun fromLifetimeCount(count: Int): MasteryRank = when {
            count >= BEENNESS_RESERVE.minCount -> BEENNESS_RESERVE
            count >= GOLD.minCount -> GOLD
            count >= SILVER.minCount -> SILVER
            count >= BRASS.minCount -> BRASS
            count >= COPPER.minCount -> COPPER
            else -> NONE
        }
    }
}

/**
 * Identifiants canoniques des 25 succès Google Play Jeux (1 000 XP exacts).
 */
enum class AchievementId(
    val xmlKey: String,
    val fallbackPlayGamesId: String,
    val iconResName: String,
    val type: AchievementType,
    val targetSteps: Int,
    val isSecret: Boolean,
    val scope: EligibilityScope,
    val xpPoints: Int,
    val displayOrder: Int,
) {
    FIRST_POUR(
        xmlKey = "achievement_first_pour",
        fallbackPlayGamesId = "CgkI_Ku1m5kfEAIQEw",
        iconResName = "achievement_01_first_pour",
        type = AchievementType.STANDARD,
        targetSteps = 1,
        isSecret = false,
        scope = EligibilityScope.ANY_MODE,
        xpPoints = 25,
        displayOrder = 1,
    ),
    ON_THE_OCHE(
        xmlKey = "achievement_on_the_oche",
        fallbackPlayGamesId = "CgkI_Ku1m5kfEAIQAA",
        iconResName = "achievement_02_on_the_oche",
        type = AchievementType.STANDARD,
        targetSteps = 1,
        isSecret = false,
        scope = EligibilityScope.VIRTUAL_ONLY,
        xpPoints = 25,
        displayOrder = 2,
    ),
    TON_UP(
        xmlKey = "achievement_ton_up",
        fallbackPlayGamesId = "CgkI_Ku1m5kfEAIQAg",
        iconResName = "achievement_03_ton_up",
        type = AchievementType.STANDARD,
        targetSteps = 1,
        isSecret = false,
        scope = EligibilityScope.VIRTUAL_ONLY,
        xpPoints = 25,
        displayOrder = 3,
    ),
    TON_40(
        xmlKey = "achievement_ton40",
        fallbackPlayGamesId = "CgkI_Ku1m5kfEAIQEQ",
        iconResName = "achievement_04_ton_forty",
        type = AchievementType.STANDARD,
        targetSteps = 1,
        isSecret = false,
        scope = EligibilityScope.VIRTUAL_ONLY,
        xpPoints = 50,
        displayOrder = 4,
    ),
    ONE_HUNDRED_AND_EIGHTY(
        xmlKey = "achievement_one_hundred_and_eighty",
        fallbackPlayGamesId = "CgkI_Ku1m5kfEAIQBw",
        iconResName = "achievement_05_maximum_180",
        type = AchievementType.STANDARD,
        targetSteps = 1,
        isSecret = false,
        scope = EligibilityScope.VIRTUAL_ONLY,
        xpPoints = 75,
        displayOrder = 5,
    ),
    BEE_STING_BULL(
        xmlKey = "achievement_bee_sting_bull",
        fallbackPlayGamesId = "CgkI_Ku1m5kfEAIQFg",
        iconResName = "achievement_06_bullseye_bee",
        type = AchievementType.STANDARD,
        targetSteps = 1,
        isSecret = false,
        scope = EligibilityScope.VIRTUAL_ONLY,
        xpPoints = 25,
        displayOrder = 6,
    ),
    HAT_TRICK(
        xmlKey = "achievement_hat_trick",
        fallbackPlayGamesId = "CgkI_Ku1m5kfEAIQBg",
        iconResName = "achievement_07_hat_trick_bull",
        type = AchievementType.STANDARD,
        targetSteps = 1,
        isSecret = false,
        scope = EligibilityScope.VIRTUAL_ONLY,
        xpPoints = 50,
        displayOrder = 7,
    ),
    TON_CHECKOUT(
        xmlKey = "achievement_ton_checkout",
        fallbackPlayGamesId = "CgkI_Ku1m5kfEAIQAw",
        iconResName = "achievement_08_ton_checkout",
        type = AchievementType.STANDARD,
        targetSteps = 1,
        isSecret = false,
        scope = EligibilityScope.VIRTUAL_ONLY,
        xpPoints = 50,
        displayOrder = 8,
    ),
    THE_BIG_FISH(
        xmlKey = "achievement_the_big_fish",
        fallbackPlayGamesId = "CgkI_Ku1m5kfEAIQFQ",
        iconResName = "achievement_09_big_fish_170",
        type = AchievementType.STANDARD,
        targetSteps = 1,
        isSecret = true,
        scope = EligibilityScope.VIRTUAL_ONLY,
        xpPoints = 50,
        displayOrder = 9,
    ),
    NINE_DARTER_LEGEND(
        xmlKey = "achievement_ninedarter_legend",
        fallbackPlayGamesId = "CgkI_Ku1m5kfEAIQBA",
        iconResName = "achievement_10_nine_darter",
        type = AchievementType.STANDARD,
        targetSteps = 1,
        isSecret = true,
        scope = EligibilityScope.VIRTUAL_ONLY,
        xpPoints = 100,
        displayOrder = 10,
    ),
    ROBIN_HOOD(
        xmlKey = "achievement_robin_hood",
        fallbackPlayGamesId = "CgkI_Ku1m5kfEAIQFw",
        iconResName = "achievement_11_robin_hood",
        type = AchievementType.STANDARD,
        targetSteps = 1,
        isSecret = true,
        scope = EligibilityScope.VIRTUAL_ONLY,
        xpPoints = 25,
        displayOrder = 11,
    ),
    CURSE_OF_THE_WIRE(
        xmlKey = "achievement_curse_of_the_wire",
        fallbackPlayGamesId = "CgkI_Ku1m5kfEAIQAQ",
        iconResName = "achievement_12_wire_curse",
        type = AchievementType.STANDARD,
        targetSteps = 1,
        isSecret = false,
        scope = EligibilityScope.VIRTUAL_ONLY,
        xpPoints = 25,
        displayOrder = 12,
    ),
    CRICKET_MASTER(
        xmlKey = "achievement_cricket_master",
        fallbackPlayGamesId = "CgkI_Ku1m5kfEAIQBQ",
        iconResName = "achievement_13_cricket_master",
        type = AchievementType.STANDARD,
        targetSteps = 1,
        isSecret = false,
        scope = EligibilityScope.VIRTUAL_ONLY,
        xpPoints = 25,
        displayOrder = 13,
    ),
    WHITE_HORSE(
        xmlKey = "achievement_white_horse",
        fallbackPlayGamesId = "CgkI_Ku1m5kfEAIQCw",
        iconResName = "achievement_14_white_horse",
        type = AchievementType.STANDARD,
        targetSteps = 1,
        isSecret = false,
        scope = EligibilityScope.VIRTUAL_ONLY,
        xpPoints = 50,
        displayOrder = 14,
    ),
    AROUND_THE_PUB(
        xmlKey = "achievement_around_the_pub",
        fallbackPlayGamesId = "CgkI_Ku1m5kfEAIQEg",
        iconResName = "achievement_15_around_the_pub",
        type = AchievementType.STANDARD,
        targetSteps = 1,
        isSecret = false,
        scope = EligibilityScope.VIRTUAL_ONLY,
        xpPoints = 25,
        displayOrder = 15,
    ),
    SHANGHAI_EXPRESS(
        xmlKey = "achievement_shanghai_express",
        fallbackPlayGamesId = "CgkI_Ku1m5kfEAIQGA",
        iconResName = "achievement_16_shanghai_express",
        type = AchievementType.STANDARD,
        targetSteps = 1,
        isSecret = false,
        scope = EligibilityScope.VIRTUAL_ONLY,
        xpPoints = 50,
        displayOrder = 16,
    ),
    PUB_KILLER(
        xmlKey = "achievement_pub_killer",
        fallbackPlayGamesId = "CgkI_Ku1m5kfEAIQCQ",
        iconResName = "achievement_17_pub_killer",
        type = AchievementType.STANDARD,
        targetSteps = 1,
        isSecret = false,
        scope = EligibilityScope.VIRTUAL_ONLY,
        xpPoints = 25,
        displayOrder = 17,
    ),
    UNSCATHED_HALVE_IT(
        xmlKey = "achievement_unscathed_halveit",
        fallbackPlayGamesId = "CgkI_Ku1m5kfEAIQDw",
        iconResName = "achievement_18_halve_it_unscathed",
        type = AchievementType.STANDARD,
        targetSteps = 1,
        isSecret = false,
        scope = EligibilityScope.VIRTUAL_ONLY,
        xpPoints = 50,
        displayOrder = 18,
    ),
    BOBS_27_SURVIVOR(
        xmlKey = "achievement_bobs_27_survivor",
        fallbackPlayGamesId = "CgkI_Ku1m5kfEAIQCg",
        iconResName = "achievement_19_bobs_27_survivor",
        type = AchievementType.STANDARD,
        targetSteps = 1,
        isSecret = false,
        scope = EligibilityScope.VIRTUAL_ONLY,
        xpPoints = 50,
        displayOrder = 19,
    ),
    CHALK_KEEPER(
        xmlKey = "achievement_chalk_keeper",
        fallbackPlayGamesId = "CgkI_Ku1m5kfEAIQDg",
        iconResName = "achievement_20_chalk_keeper",
        type = AchievementType.INCREMENTAL,
        targetSteps = 10,
        isSecret = false,
        scope = EligibilityScope.SCORER_ONLY,
        xpPoints = 25,
        displayOrder = 20,
    ),
    BEENNESS_LEGEND(
        xmlKey = "achievement_beenness_legend",
        fallbackPlayGamesId = "CgkI_Ku1m5kfEAIQFA",
        iconResName = "achievement_21_beenness_legend",
        type = AchievementType.STANDARD,
        targetSteps = 1,
        isSecret = false,
        scope = EligibilityScope.VIRTUAL_ONLY,
        xpPoints = 50,
        displayOrder = 21,
    ),
    STEADY_HAND(
        xmlKey = "achievement_steady_hand",
        fallbackPlayGamesId = "CgkI_Ku1m5kfEAIQEA",
        iconResName = "achievement_22_steady_hand",
        type = AchievementType.STANDARD,
        targetSteps = 1,
        isSecret = false,
        scope = EligibilityScope.VIRTUAL_ONLY,
        xpPoints = 50,
        displayOrder = 22,
    ),
    PUB_REGULAR(
        xmlKey = "achievement_pub_regular",
        fallbackPlayGamesId = "CgkI_Ku1m5kfEAIQCA",
        iconResName = "achievement_23_pub_regular",
        type = AchievementType.INCREMENTAL,
        targetSteps = 1000,
        isSecret = false,
        scope = EligibilityScope.VIRTUAL_ONLY,
        xpPoints = 25,
        displayOrder = 23,
    ),
    A_ROUND_FOR_FRIENDS(
        xmlKey = "achievement_a_round_for_friends",
        fallbackPlayGamesId = "CgkI_Ku1m5kfEAIQDA",
        iconResName = "achievement_24_friendly_pint",
        type = AchievementType.STANDARD,
        targetSteps = 1,
        isSecret = false,
        scope = EligibilityScope.ANY_MODE,
        xpPoints = 25,
        displayOrder = 24,
    ),
    RULE_CONNOISSEUR(
        xmlKey = "achievement_rule_connoisseur",
        fallbackPlayGamesId = "CgkI_Ku1m5kfEAIQDQ",
        iconResName = "achievement_25_variant_explorer",
        type = AchievementType.INCREMENTAL,
        targetSteps = 5,
        isSecret = false,
        scope = EligibilityScope.ANY_MODE,
        xpPoints = 25,
        displayOrder = 25,
    );

    companion object {
        const val TOTAL_XP = 1000

        fun fromXmlKey(key: String): AchievementId? = entries.firstOrNull { it.xmlKey == key }
    }
}

/**
 * État immuable local d'un succès affiché dans `StatsScreen` et synchronisé avec Play Jeux.
 */
data class AchievementProgress(
    val id: AchievementId,
    val isUnlocked: Boolean = false,
    val unlockedAtEpochMs: Long? = null,
    val progressSteps: Int = 0,
    val lifetimeCount: Int = 0,
    val syncedWithPlayGames: Boolean = false,
) {
    val masteryRank: MasteryRank
        get() = MasteryRank.fromLifetimeCount(lifetimeCount)

    val progressFraction: Float
        get() = if (id.type == AchievementType.INCREMENTAL) {
            (progressSteps.toFloat() / id.targetSteps.toFloat()).coerceIn(0f, 1f)
        } else {
            if (isUnlocked) 1f else 0f
        }
}
