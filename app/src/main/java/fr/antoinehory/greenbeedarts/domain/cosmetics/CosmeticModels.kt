package fr.antoinehory.greenbeedarts.domain.cosmetics

/**
 * Identifiants des skins de cible prévus pour la v1 et les extensions futures.
 * Pure Kotlin : aucun import Android.
 */
enum class BoardSkinId {
    GREEN_BEE_CLASSIC,
}

/**
 * Identifiants des skins de fléchettes prévus pour la v1 et les extensions futures.
 */
enum class DartSkinId {
    BEENNESS_BRASS,
}

/**
 * Identifiants des ambiances de pub prévues pour la v1 et les extensions futures.
 */
enum class PubAmbienceId {
    IRISH_PUB_DARK,
}

/**
 * Condition de déblocage réservée aux futures versions (aucune boutique en v1).
 */
sealed interface CosmeticUnlockCondition {
    data object UnlockedByDefault : CosmeticUnlockCondition
    data class AchievementRequired(val achievementKey: String) : CosmeticUnlockCondition
}

/**
 * Spécification chromatique complète d'une cible de fléchettes (couleurs ARGB 0xAARRGGBB).
 */
data class BoardSkinSpec(
    val id: BoardSkinId,
    val displayName: String,
    val unlockCondition: CosmeticUnlockCondition,
    val sisalLightHex: Long,
    val sisalDarkHex: Long,
    val ringRedHex: Long,
    val ringGreenHex: Long,
    val bullOuterHex: Long,
    val bullInnerHex: Long,
    val numberRingHex: Long,
    val numberTextHex: Long,
    val wireHex: Long,
    val outerRimHex: Long,
    val checkoutHintHex: Long,
)

/**
 * Spécification visuelle d'un jeu de fléchettes 2.5D.
 */
data class DartSkinSpec(
    val id: DartSkinId,
    val displayName: String,
    val unlockCondition: CosmeticUnlockCondition,
    val tipSteelHex: Long,
    val barrelPrimaryHex: Long,
    val barrelAccentHex: Long,
    val shaftHex: Long,
    val flightPrimaryHex: Long,
    val flightAccentHex: Long,
)

/**
 * Spécification d'ambiance Pub (boiseries OLED, ardoise craie, plaque laiton, pinte Beenness).
 */
data class PubAmbienceSpec(
    val id: PubAmbienceId,
    val displayName: String,
    val unlockCondition: CosmeticUnlockCondition,
    val backgroundDeepHex: Long,
    val woodPanelDarkHex: Long,
    val woodPanelMidHex: Long,
    val woodHighlightHex: Long,
    val emeraldBannerHex: Long,
    val emeraldBannerDarkHex: Long,
    val brassLightHex: Long,
    val brassMidHex: Long,
    val brassDarkHex: Long,
    val chalkboardBgHex: Long,
    val chalkboardFrameHex: Long,
    val chalkTextHex: Long,
    val chalkMutedHex: Long,
    val stoutHex: Long,
    val foamCreamHex: Long,
    val sweetSpotGlowHex: Long,
    val crimsonAlertHex: Long,
)

/**
 * Équipement cosmétique actif injecté dans tous les Canvas Compose.
 */
data class CosmeticLoadout(
    val boardSkin: BoardSkinSpec = CosmeticCatalog.defaultBoardSkin,
    val dartSkin: DartSkinSpec = CosmeticCatalog.defaultDartSkin,
    val pubAmbience: PubAmbienceSpec = CosmeticCatalog.defaultPubAmbience,
)
