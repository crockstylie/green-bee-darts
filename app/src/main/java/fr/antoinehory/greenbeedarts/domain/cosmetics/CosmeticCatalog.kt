package fr.antoinehory.greenbeedarts.domain.cosmetics

/**
 * Registre central des cosmétiques Green Bee Darts.
 * En v1, seul le set authentique Green Bee Classic / Beenness est actif.
 */
object CosmeticCatalog {

    val defaultBoardSkin: BoardSkinSpec = BoardSkinSpec(
        id = BoardSkinId.GREEN_BEE_CLASSIC,
        displayName = "Green Bee Classic",
        unlockCondition = CosmeticUnlockCondition.UnlockedByDefault,
        sisalLightHex = 0xFFEAE0C6L,
        sisalDarkHex = 0xFF151714L,
        ringRedHex = 0xFFA62424L,
        ringGreenHex = 0xFF165B36L,
        bullOuterHex = 0xFF165B36L,
        bullInnerHex = 0xFFA62424L,
        numberRingHex = 0xFF0C0F0DL,
        numberTextHex = 0xFFF0E4C8L,
        wireHex = 0xFFB8C0BBL,
        outerRimHex = 0xFF2B2418L,
        checkoutHintHex = 0xFFE6C15CL,
    )

    val defaultDartSkin: DartSkinSpec = DartSkinSpec(
        id = DartSkinId.BEENNESS_BRASS,
        displayName = "Beenness Brass",
        unlockCondition = CosmeticUnlockCondition.UnlockedByDefault,
        tipSteelHex = 0xFFD4D9D6L,
        barrelPrimaryHex = 0xFFD5AE56L,
        barrelAccentHex = 0xFF7F6224L,
        shaftHex = 0xFF1B1E1BL,
        flightPrimaryHex = 0xFF1F7A46L,
        flightAccentHex = 0xFFE8C97AL,
    )

    val defaultPubAmbience: PubAmbienceSpec = PubAmbienceSpec(
        id = PubAmbienceId.IRISH_PUB_DARK,
        displayName = "Irish Pub Dark",
        unlockCondition = CosmeticUnlockCondition.UnlockedByDefault,
        backgroundDeepHex = 0xFF0B0E0CL,
        woodPanelDarkHex = 0xFF1E130CL,
        woodPanelMidHex = 0xFF332013L,
        woodHighlightHex = 0xFF4C311DL,
        emeraldBannerHex = 0xFF154E2FL,
        emeraldBannerDarkHex = 0xFF0C301DL,
        brassLightHex = 0xFFEAC978L,
        brassMidHex = 0xFFC59B43L,
        brassDarkHex = 0xFF7A5B1FL,
        chalkboardBgHex = 0xFF171C18L,
        chalkboardFrameHex = 0xFF4A311CL,
        chalkTextHex = 0xFFF2E9D4L,
        chalkMutedHex = 0xFFB3B0A1L,
        stoutHex = 0xFF130D09L,
        foamCreamHex = 0xFFF3E7CBL,
        sweetSpotGlowHex = 0xFFF4C95DL,
        crimsonAlertHex = 0xFFD33F3FL,
    )

    val defaultLoadout: CosmeticLoadout = CosmeticLoadout(
        boardSkin = defaultBoardSkin,
        dartSkin = defaultDartSkin,
        pubAmbience = defaultPubAmbience,
    )
}
