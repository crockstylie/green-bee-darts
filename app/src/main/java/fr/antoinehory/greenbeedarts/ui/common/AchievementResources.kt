package fr.antoinehory.greenbeedarts.ui.common

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import fr.antoinehory.greenbeedarts.R
import fr.antoinehory.greenbeedarts.domain.achievement.AchievementId
import fr.antoinehory.greenbeedarts.domain.achievement.MasteryRank

/**
 * Mapping compile-time entre les 25 [AchievementId], leurs médaillons WebP `drawable-nodpi`
 * et leurs titres/descriptions localisés (aucune réflexion, sûr avec R8 shrinkResources).
 */
@DrawableRes
fun AchievementId.iconDrawableRes(): Int = when (this) {
    AchievementId.FIRST_POUR -> R.drawable.achievement_01_first_pour
    AchievementId.ON_THE_OCHE -> R.drawable.achievement_02_on_the_oche
    AchievementId.TON_UP -> R.drawable.achievement_03_ton_up
    AchievementId.TON_40 -> R.drawable.achievement_04_ton_forty
    AchievementId.ONE_HUNDRED_AND_EIGHTY -> R.drawable.achievement_05_maximum_180
    AchievementId.BEE_STING_BULL -> R.drawable.achievement_06_bullseye_bee
    AchievementId.HAT_TRICK -> R.drawable.achievement_07_hat_trick_bull
    AchievementId.TON_CHECKOUT -> R.drawable.achievement_08_ton_checkout
    AchievementId.THE_BIG_FISH -> R.drawable.achievement_09_big_fish_170
    AchievementId.NINE_DARTER_LEGEND -> R.drawable.achievement_10_nine_darter
    AchievementId.ROBIN_HOOD -> R.drawable.achievement_11_robin_hood
    AchievementId.CURSE_OF_THE_WIRE -> R.drawable.achievement_12_wire_curse
    AchievementId.CRICKET_MASTER -> R.drawable.achievement_13_cricket_master
    AchievementId.WHITE_HORSE -> R.drawable.achievement_14_white_horse
    AchievementId.AROUND_THE_PUB -> R.drawable.achievement_15_around_the_pub
    AchievementId.SHANGHAI_EXPRESS -> R.drawable.achievement_16_shanghai_express
    AchievementId.PUB_KILLER -> R.drawable.achievement_17_pub_killer
    AchievementId.UNSCATHED_HALVE_IT -> R.drawable.achievement_18_halve_it_unscathed
    AchievementId.BOBS_27_SURVIVOR -> R.drawable.achievement_19_bobs_27_survivor
    AchievementId.CHALK_KEEPER -> R.drawable.achievement_20_chalk_keeper
    AchievementId.BEENNESS_LEGEND -> R.drawable.achievement_21_beenness_legend
    AchievementId.STEADY_HAND -> R.drawable.achievement_22_steady_hand
    AchievementId.PUB_REGULAR -> R.drawable.achievement_23_pub_regular
    AchievementId.A_ROUND_FOR_FRIENDS -> R.drawable.achievement_24_friendly_pint
    AchievementId.RULE_CONNOISSEUR -> R.drawable.achievement_25_variant_explorer
}

@StringRes
fun AchievementId.titleStringRes(): Int = when (this) {
    AchievementId.FIRST_POUR -> R.string.ach_01_title
    AchievementId.ON_THE_OCHE -> R.string.ach_02_title
    AchievementId.TON_UP -> R.string.ach_03_title
    AchievementId.TON_40 -> R.string.ach_04_title
    AchievementId.ONE_HUNDRED_AND_EIGHTY -> R.string.ach_05_title
    AchievementId.BEE_STING_BULL -> R.string.ach_06_title
    AchievementId.HAT_TRICK -> R.string.ach_07_title
    AchievementId.TON_CHECKOUT -> R.string.ach_08_title
    AchievementId.THE_BIG_FISH -> R.string.ach_09_title
    AchievementId.NINE_DARTER_LEGEND -> R.string.ach_10_title
    AchievementId.ROBIN_HOOD -> R.string.ach_11_title
    AchievementId.CURSE_OF_THE_WIRE -> R.string.ach_12_title
    AchievementId.CRICKET_MASTER -> R.string.ach_13_title
    AchievementId.WHITE_HORSE -> R.string.ach_14_title
    AchievementId.AROUND_THE_PUB -> R.string.ach_15_title
    AchievementId.SHANGHAI_EXPRESS -> R.string.ach_16_title
    AchievementId.PUB_KILLER -> R.string.ach_17_title
    AchievementId.UNSCATHED_HALVE_IT -> R.string.ach_18_title
    AchievementId.BOBS_27_SURVIVOR -> R.string.ach_19_title
    AchievementId.CHALK_KEEPER -> R.string.ach_20_title
    AchievementId.BEENNESS_LEGEND -> R.string.ach_21_title
    AchievementId.STEADY_HAND -> R.string.ach_22_title
    AchievementId.PUB_REGULAR -> R.string.ach_23_title
    AchievementId.A_ROUND_FOR_FRIENDS -> R.string.ach_24_title
    AchievementId.RULE_CONNOISSEUR -> R.string.ach_25_title
}

@StringRes
fun AchievementId.descStringRes(): Int = when (this) {
    AchievementId.FIRST_POUR -> R.string.ach_01_desc
    AchievementId.ON_THE_OCHE -> R.string.ach_02_desc
    AchievementId.TON_UP -> R.string.ach_03_desc
    AchievementId.TON_40 -> R.string.ach_04_desc
    AchievementId.ONE_HUNDRED_AND_EIGHTY -> R.string.ach_05_desc
    AchievementId.BEE_STING_BULL -> R.string.ach_06_desc
    AchievementId.HAT_TRICK -> R.string.ach_07_desc
    AchievementId.TON_CHECKOUT -> R.string.ach_08_desc
    AchievementId.THE_BIG_FISH -> R.string.ach_09_desc
    AchievementId.NINE_DARTER_LEGEND -> R.string.ach_10_desc
    AchievementId.ROBIN_HOOD -> R.string.ach_11_desc
    AchievementId.CURSE_OF_THE_WIRE -> R.string.ach_12_desc
    AchievementId.CRICKET_MASTER -> R.string.ach_13_desc
    AchievementId.WHITE_HORSE -> R.string.ach_14_desc
    AchievementId.AROUND_THE_PUB -> R.string.ach_15_desc
    AchievementId.SHANGHAI_EXPRESS -> R.string.ach_16_desc
    AchievementId.PUB_KILLER -> R.string.ach_17_desc
    AchievementId.UNSCATHED_HALVE_IT -> R.string.ach_18_desc
    AchievementId.BOBS_27_SURVIVOR -> R.string.ach_19_desc
    AchievementId.CHALK_KEEPER -> R.string.ach_20_desc
    AchievementId.BEENNESS_LEGEND -> R.string.ach_21_desc
    AchievementId.STEADY_HAND -> R.string.ach_22_desc
    AchievementId.PUB_REGULAR -> R.string.ach_23_desc
    AchievementId.A_ROUND_FOR_FRIENDS -> R.string.ach_24_desc
    AchievementId.RULE_CONNOISSEUR -> R.string.ach_25_desc
}

@StringRes
fun MasteryRank.labelStringRes(): Int? = when (this) {
    MasteryRank.NONE -> null
    MasteryRank.COPPER -> R.string.ach_rank_copper
    MasteryRank.BRASS -> R.string.ach_rank_brass
    MasteryRank.SILVER -> R.string.ach_rank_silver
    MasteryRank.GOLD -> R.string.ach_rank_gold
    MasteryRank.BEENNESS_RESERVE -> R.string.ach_rank_reserve
}
