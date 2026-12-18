package fr.antoinehory.greenbeedarts.ui.setup

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import fr.antoinehory.greenbeedarts.R
import fr.antoinehory.greenbeedarts.domain.board.DartPhysicsConfig
import fr.antoinehory.greenbeedarts.domain.model.PlaySessionType
import fr.antoinehory.greenbeedarts.domain.model.PlayerType
import fr.antoinehory.greenbeedarts.domain.model.PubBotCatalog
import fr.antoinehory.greenbeedarts.domain.model.SavedRulesFavorite
import fr.antoinehory.greenbeedarts.domain.physics.DifficultyLevel
import fr.antoinehory.greenbeedarts.domain.rules.AllowedRingFilter
import fr.antoinehory.greenbeedarts.domain.rules.AroundTheClockOrder
import fr.antoinehory.greenbeedarts.domain.rules.CricketMode
import fr.antoinehory.greenbeedarts.domain.rules.CustomBaseType
import fr.antoinehory.greenbeedarts.domain.rules.DartRulesConfig
import fr.antoinehory.greenbeedarts.domain.rules.GameModeId
import fr.antoinehory.greenbeedarts.domain.rules.VariantTargetSpec
import fr.antoinehory.greenbeedarts.domain.rules.X01InMode
import fr.antoinehory.greenbeedarts.domain.rules.X01OutMode
import fr.antoinehory.greenbeedarts.ui.common.localizedLabel
import fr.antoinehory.greenbeedarts.ui.components.BrassActionButton
import fr.antoinehory.greenbeedarts.ui.components.ChalkboardFrame
import fr.antoinehory.greenbeedarts.ui.components.PubSelectChip
import fr.antoinehory.greenbeedarts.ui.components.PubWoodBackground
import fr.antoinehory.greenbeedarts.ui.components.SlateActionButton
import fr.antoinehory.greenbeedarts.ui.components.SlateBackButton
import fr.antoinehory.greenbeedarts.ui.game.MatchLaunchConfig
import fr.antoinehory.greenbeedarts.ui.game.PlayerSlotConfig
import fr.antoinehory.greenbeedarts.ui.theme.LocalCosmeticLoadout
import fr.antoinehory.greenbeedarts.ui.theme.toComposeColor

/**
 * Configuration complète Lot 2 : 8 variantes + éditeur Custom, Favoris Room,
 * Pass & Play Humains & Bots Pub IA (1–8 joueurs), difficulté, réalisme physique et ergonomie.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SetupScreen(
    initialSessionType: PlaySessionType,
    onBack: () -> Unit,
    onStartMatch: (MatchLaunchConfig) -> Unit,
    onSaveFavorite: (name: String, rules: DartRulesConfig, sessionType: PlaySessionType, existingId: String?) -> Unit,
    initialFavorite: SavedRulesFavorite? = null,
    defaultLeftHanded: Boolean = false,
    defaultTouchOnly: Boolean = false,
    defaultWireBounce: Boolean = true,
    defaultDartCollision: Boolean = true,
    defaultDifficulty: DifficultyLevel = DifficultyLevel.NORMAL,
    modifier: Modifier = Modifier,
) {
    val ambience = LocalCosmeticLoadout.current.pubAmbience
    val brassLight = ambience.brassLightHex.toComposeColor()
    val chalkText = ambience.chalkTextHex.toComposeColor()
    val chalkMuted = ambience.chalkMutedHex.toComposeColor()
    val emerald = ambience.emeraldBannerHex.toComposeColor()
    val chalkBg = ambience.chalkboardBgHex.toComposeColor()

    val seedRules = initialFavorite?.rules
    var sessionType by remember(initialFavorite, initialSessionType) {
        mutableStateOf(initialFavorite?.sessionType ?: initialSessionType)
    }
    var mode by remember(seedRules) { mutableStateOf(seedRules?.mode ?: GameModeId.X01) }

    // X01
    var x01Start by remember(seedRules) { mutableIntStateOf(seedRules?.x01StartScore ?: 501) }
    var x01In by remember(seedRules) { mutableStateOf(seedRules?.x01InMode ?: X01InMode.STRAIGHT_IN) }
    var x01Out by remember(seedRules) { mutableStateOf(seedRules?.x01OutMode ?: X01OutMode.DOUBLE_OUT) }
    var legsToWin by remember(seedRules) { mutableIntStateOf(seedRules?.legsToWinSet ?: 1) }
    var setsToWin by remember(seedRules) { mutableIntStateOf(seedRules?.setsToWinMatch ?: 1) }
    var showCheckoutHint by remember(seedRules) { mutableStateOf(seedRules?.showCheckoutHint ?: true) }

    // Cricket
    var cricketMode by remember(seedRules) { mutableStateOf(seedRules?.cricketMode ?: CricketMode.STANDARD) }
    var cricketRandom by remember(seedRules) { mutableStateOf(seedRules?.cricketRandomNumbers ?: false) }
    var cricketMarks by remember(seedRules) { mutableIntStateOf(seedRules?.cricketMarksToClose ?: 3) }

    // Around the Clock
    var atcOrder by remember(seedRules) { mutableStateOf(seedRules?.atcOrder ?: AroundTheClockOrder.ASC_1_20) }
    var atcSkip by remember(seedRules) { mutableStateOf(seedRules?.atcSkipBonus ?: false) }
    var atcRing by remember(seedRules) { mutableStateOf(seedRules?.atcRingFilter ?: AllowedRingFilter.ALL) }

    // Shanghai
    var shanghaiEnd by remember(seedRules) { mutableIntStateOf(seedRules?.shanghaiEndRound ?: 7) }
    var shanghaiInstant by remember(seedRules) { mutableStateOf(seedRules?.shanghaiInstantWin ?: true) }

    // Killer
    var killerLives by remember(seedRules) { mutableIntStateOf(seedRules?.killerStartingLives ?: 3) }
    var killerDoubleOnly by remember(seedRules) { mutableStateOf(seedRules?.killerChargeOnDoubleOnly ?: true) }
    var killerSuicide by remember(seedRules) { mutableStateOf(seedRules?.killerSelfHitSuicide ?: true) }

    // Halve-It
    var halvePenalty by remember(seedRules) { mutableIntStateOf(seedRules?.halveItPenaltyPercent ?: 50) }

    // Bob's 27
    var bobsStart by remember(seedRules) { mutableIntStateOf(seedRules?.bobs27StartScore ?: 27) }
    var bobsBull by remember(seedRules) { mutableStateOf(seedRules?.bobs27IncludeBull ?: true) }
    var bobsElim by remember(seedRules) { mutableStateOf(seedRules?.bobs27Elimination ?: true) }

    // High Score
    var highScoreVisits by remember(seedRules) { mutableIntStateOf(seedRules?.highScoreVisits ?: 7) }
    var highScoreBonus by remember(seedRules) { mutableStateOf(seedRules?.highScoreMultiplierBonus ?: false) }

    // Custom
    var customBase by remember(seedRules) { mutableStateOf(seedRules?.customBaseType ?: CustomBaseType.ACCUMULATION) }
    var customRing by remember(seedRules) { mutableStateOf(seedRules?.customAllowedRing ?: AllowedRingFilter.ALL) }
    var customPenalty by remember(seedRules) { mutableIntStateOf(seedRules?.customMissPenaltyPercent ?: 0) }
    var customName by remember(seedRules) { mutableStateOf(seedRules?.customName ?: "") }

    // Commun & ergonomie
    var difficulty by remember(seedRules, defaultDifficulty) { mutableStateOf(seedRules?.difficulty ?: defaultDifficulty) }
    var wireBounce by remember(seedRules, defaultWireBounce) {
        mutableStateOf(seedRules?.physicsConfig?.wireBounceEnabled ?: defaultWireBounce)
    }
    var dartCollision by remember(seedRules, defaultDartCollision) {
        mutableStateOf(seedRules?.physicsConfig?.dartCollisionEnabled ?: defaultDartCollision)
    }
    var leftHanded by remember(defaultLeftHanded) { mutableStateOf(defaultLeftHanded) }
    var touchOnly by remember(defaultTouchOnly) { mutableStateOf(defaultTouchOnly) }

    // Joueurs (Humains & Bots IA : 2 humains par défaut en Mode Compteur réel, vs Bot Murphy en Virtuel)
    val defaultSecondPlayer = if ((initialFavorite?.sessionType ?: initialSessionType) == PlaySessionType.REAL_BOARD_SCORER) {
        PlayerSlotConfig(name = "Player 2", type = PlayerType.HUMAN)
    } else {
        PlayerSlotConfig(name = "Murphy", type = PlayerType.BOT, botDifficulty = defaultDifficulty)
    }
    val slots = remember(initialSessionType) {
        mutableStateListOf(
            PlayerSlotConfig(name = "Crock", type = PlayerType.HUMAN),
            defaultSecondPlayer,
        )
    }

    var showSaveDialog by remember { mutableStateOf(false) }
    var favoriteDraftName by remember { mutableStateOf(initialFavorite?.name ?: "") }
    var favoriteSavedFlash by remember { mutableStateOf(false) }

    fun buildCurrentRules(): DartRulesConfig = DartRulesConfig(
        mode = mode,
        x01StartScore = x01Start,
        x01InMode = x01In,
        x01OutMode = x01Out,
        legsToWinSet = legsToWin,
        setsToWinMatch = setsToWin,
        showCheckoutHint = showCheckoutHint && difficulty.showCheckoutBoardHint,
        cricketMode = cricketMode,
        cricketRandomNumbers = cricketRandom,
        cricketMarksToClose = cricketMarks,
        atcOrder = atcOrder,
        atcSkipBonus = atcSkip,
        atcRingFilter = atcRing,
        shanghaiStartRound = 1,
        shanghaiEndRound = shanghaiEnd,
        shanghaiInstantWin = shanghaiInstant,
        killerStartingLives = killerLives,
        killerChargeOnDoubleOnly = killerDoubleOnly,
        killerSelfHitSuicide = killerSuicide,
        halveItPenaltyPercent = halvePenalty,
        bobs27StartScore = bobsStart,
        bobs27IncludeBull = bobsBull,
        bobs27Elimination = bobsElim,
        highScoreVisits = highScoreVisits,
        highScoreMultiplierBonus = highScoreBonus,
        customBaseType = customBase,
        customAllowedRing = customRing,
        customMissPenaltyPercent = customPenalty,
        customName = customName,
        customTargets = if (customBase == CustomBaseType.SEQUENCE) {
            listOf(
                VariantTargetSpec.number(20),
                VariantTargetSpec.ANY_DOUBLE,
                VariantTargetSpec.number(19),
                VariantTargetSpec.ANY_TRIPLE,
                VariantTargetSpec.BULL_ANY,
            )
        } else {
            emptyList()
        },
        difficulty = difficulty,
        physicsConfig = DartPhysicsConfig(
            wireBounceEnabled = wireBounce,
            dartCollisionEnabled = dartCollision,
        ),
    )

    if (showSaveDialog) {
        AlertDialog(
            onDismissRequest = { showSaveDialog = false },
            containerColor = chalkBg,
            title = { Text(stringResource(R.string.setup_save_favorite), color = brassLight) },
            text = {
                OutlinedTextField(
                    value = favoriteDraftName,
                    onValueChange = { favoriteDraftName = it.take(32) },
                    singleLine = true,
                    label = { Text(stringResource(R.string.setup_favorite_name_hint)) },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = brassLight,
                        unfocusedBorderColor = chalkMuted.copy(alpha = 0.5f),
                        focusedTextColor = chalkText,
                        unfocusedTextColor = chalkText,
                    ),
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onSaveFavorite(favoriteDraftName, buildCurrentRules(), sessionType, initialFavorite?.id)
                        showSaveDialog = false
                        favoriteSavedFlash = true
                    },
                ) { Text(stringResource(R.string.setup_save_favorite), color = brassLight) }
            },
            dismissButton = {
                TextButton(onClick = { showSaveDialog = false }) {
                    Text(stringResource(R.string.stats_cancel), color = chalkMuted)
                }
            },
        )
    }

    PubWoodBackground(modifier = modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // En-tête
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    SlateBackButton(onClick = onBack)
                    Spacer(Modifier.width(12.dp))
                    Text(
                        text = stringResource(R.string.setup_title),
                        style = MaterialTheme.typography.headlineMedium,
                        color = brassLight,
                    )
                }
                SlateActionButton(
                    text = if (favoriteSavedFlash) "★ OK" else "★",
                    onClick = {
                        if (favoriteDraftName.isBlank()) favoriteDraftName = mode.name.replace('_', ' ')
                        showSaveDialog = true
                    },
                )
            }

            // Session & 9 Variantes
            ChalkboardFrame(modifier = Modifier.fillMaxWidth()) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    SectionLabel(stringResource(R.string.setup_session_type))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        PubSelectChip(
                            label = stringResource(R.string.setup_virtual),
                            selected = sessionType == PlaySessionType.VIRTUAL_DARTS,
                            onClick = { sessionType = PlaySessionType.VIRTUAL_DARTS },
                            modifier = Modifier.weight(1f),
                        )
                        PubSelectChip(
                            label = stringResource(R.string.setup_scorer),
                            selected = sessionType == PlaySessionType.REAL_BOARD_SCORER,
                            onClick = { sessionType = PlaySessionType.REAL_BOARD_SCORER },
                            modifier = Modifier.weight(1f),
                        )
                    }

                    SectionLabel(stringResource(R.string.setup_variant))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        GameModeId.entries.forEach { variant ->
                            PubSelectChip(
                                label = stringResource(variantLabelRes(variant)),
                                selected = mode == variant,
                                onClick = { mode = variant },
                            )
                        }
                    }
                }
            }

            // Paramètres spécifiques à la variante choisie
            ChalkboardFrame(modifier = Modifier.fillMaxWidth()) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    when (mode) {
                        GameModeId.X01 -> {
                            SectionLabel(stringResource(R.string.setup_x01_start))
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                DartRulesConfig.X01_PRESETS.forEach { score ->
                                    PubSelectChip(score.toString(), x01Start == score, { x01Start = score })
                                }
                            }
                            SectionLabel(stringResource(R.string.setup_x01_in))
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                X01InMode.entries.forEach { opt ->
                                    PubSelectChip(opt.localizedLabel(), x01In == opt, { x01In = opt })
                                }
                            }
                            SectionLabel(stringResource(R.string.setup_x01_out))
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                X01OutMode.entries.forEach { opt ->
                                    PubSelectChip(opt.localizedLabel(), x01Out == opt, { x01Out = opt })
                                }
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                StepperField(
                                    label = stringResource(R.string.setup_legs_to_win),
                                    value = legsToWin,
                                    range = 1..11,
                                    onValueChange = { legsToWin = it },
                                    modifier = Modifier.weight(1f),
                                )
                                StepperField(
                                    label = stringResource(R.string.setup_sets_to_win),
                                    value = setsToWin,
                                    range = 1..7,
                                    onValueChange = { setsToWin = it },
                                    modifier = Modifier.weight(1f),
                                )
                            }
                            SettingSwitchRow(stringResource(R.string.setup_checkout_hint), showCheckoutHint, { showCheckoutHint = it }, emerald, brassLight, chalkText)
                        }

                        GameModeId.CRICKET -> {
                            SectionLabel(stringResource(R.string.setup_cricket_mode))
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                CricketMode.entries.forEach { opt ->
                                    PubSelectChip(opt.localizedLabel(), cricketMode == opt, { cricketMode = opt })
                                }
                            }
                            StepperField("Marks", cricketMarks, 1..5, { cricketMarks = it })
                            SettingSwitchRow(stringResource(R.string.setup_cricket_random), cricketRandom, { cricketRandom = it }, emerald, brassLight, chalkText)
                        }

                        GameModeId.AROUND_THE_CLOCK -> {
                            SectionLabel(stringResource(R.string.setup_atc_order))
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                AroundTheClockOrder.entries.forEach { ord ->
                                    PubSelectChip(ord.localizedLabel(), atcOrder == ord, { atcOrder = ord })
                                }
                            }
                            SectionLabel(stringResource(R.string.setup_ring_filter))
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                AllowedRingFilter.entries.forEach { rf ->
                                    PubSelectChip(rf.localizedLabel(), atcRing == rf, { atcRing = rf })
                                }
                            }
                            SettingSwitchRow(stringResource(R.string.setup_atc_skip), atcSkip, { atcSkip = it }, emerald, brassLight, chalkText)
                        }

                        GameModeId.SHANGHAI -> {
                            SectionLabel(stringResource(R.string.setup_shanghai_rounds))
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                listOf(7, 10, 15, 20).forEach { end ->
                                    PubSelectChip("1–$end", shanghaiEnd == end, { shanghaiEnd = end })
                                }
                            }
                            SettingSwitchRow(stringResource(R.string.setup_shanghai_instant), shanghaiInstant, { shanghaiInstant = it }, emerald, brassLight, chalkText)
                        }

                        GameModeId.KILLER -> {
                            StepperField(stringResource(R.string.setup_killer_lives), killerLives, 3..7, { killerLives = it })
                            SettingSwitchRow(stringResource(R.string.setup_killer_double_only), killerDoubleOnly, { killerDoubleOnly = it }, emerald, brassLight, chalkText)
                            SettingSwitchRow(stringResource(R.string.setup_killer_suicide), killerSuicide, { killerSuicide = it }, emerald, brassLight, chalkText)
                        }

                        GameModeId.HALVE_IT -> {
                            SectionLabel(stringResource(R.string.setup_halve_penalty))
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                listOf(25, 50, 75, 100).forEach { pct ->
                                    PubSelectChip("$pct%", halvePenalty == pct, { halvePenalty = pct })
                                }
                            }
                        }

                        GameModeId.BOBS_27 -> {
                            SectionLabel(stringResource(R.string.setup_bobs27_start))
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                listOf(27, 40, 50, 100).forEach { start ->
                                    PubSelectChip(start.toString(), bobsStart == start, { bobsStart = start })
                                }
                            }
                            SettingSwitchRow(stringResource(R.string.setup_bobs27_bull), bobsBull, { bobsBull = it }, emerald, brassLight, chalkText)
                            SettingSwitchRow(stringResource(R.string.setup_bobs27_elim), bobsElim, { bobsElim = it }, emerald, brassLight, chalkText)
                        }

                        GameModeId.HIGH_SCORE -> {
                            SectionLabel(stringResource(R.string.setup_highscore_visits))
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                DartRulesConfig.HIGH_SCORE_VISIT_PRESETS.forEach { v ->
                                    PubSelectChip("$v", highScoreVisits == v, { highScoreVisits = v })
                                }
                            }
                            SettingSwitchRow(stringResource(R.string.setup_highscore_bonus), highScoreBonus, { highScoreBonus = it }, emerald, brassLight, chalkText)
                        }

                        GameModeId.CUSTOM -> {
                            OutlinedTextField(
                                value = customName,
                                onValueChange = { customName = it.take(28) },
                                singleLine = true,
                                label = { Text(stringResource(R.string.setup_favorite_name_hint)) },
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = brassLight,
                                    unfocusedBorderColor = chalkMuted.copy(alpha = 0.45f),
                                    focusedTextColor = chalkText,
                                    unfocusedTextColor = chalkText,
                                ),
                                modifier = Modifier.fillMaxWidth(),
                            )
                            SectionLabel(stringResource(R.string.setup_custom_base))
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                CustomBaseType.entries.forEach { b ->
                                    PubSelectChip(b.localizedLabel(), customBase == b, { customBase = b })
                                }
                            }
                            SectionLabel(stringResource(R.string.setup_ring_filter))
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                AllowedRingFilter.entries.forEach { rf ->
                                    PubSelectChip(rf.localizedLabel(), customRing == rf, { customRing = rf })
                                }
                            }
                            SectionLabel(stringResource(R.string.setup_custom_penalty))
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                listOf(0, 25, 50).forEach { pct ->
                                    PubSelectChip("$pct%", customPenalty == pct, { customPenalty = pct })
                                }
                            }
                            if (customBase == CustomBaseType.COUNTDOWN) {
                                SectionLabel(stringResource(R.string.setup_x01_start))
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    DartRulesConfig.X01_PRESETS.forEach { score ->
                                        PubSelectChip(score.toString(), x01Start == score, { x01Start = score })
                                    }
                                }
                            }
                            if (customBase == CustomBaseType.ACCUMULATION) {
                                StepperField(stringResource(R.string.setup_highscore_visits), highScoreVisits, 1..20, { highScoreVisits = it })
                            }
                        }
                    }
                }
            }

            // Options de jeu virtuel
            if (sessionType == PlaySessionType.VIRTUAL_DARTS) {
                ChalkboardFrame(modifier = Modifier.fillMaxWidth()) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        SectionLabel(stringResource(R.string.setup_difficulty))
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            DifficultyLevel.entries.forEach { level ->
                                PubSelectChip(level.localizedLabel(), difficulty == level, { difficulty = level })
                            }
                        }
                        SectionLabel(stringResource(R.string.setup_realism))
                        SettingSwitchRow(stringResource(R.string.setup_wire_bounce), wireBounce, { wireBounce = it }, emerald, brassLight, chalkText)
                        SettingSwitchRow(stringResource(R.string.setup_dart_collision), dartCollision, { dartCollision = it }, emerald, brassLight, chalkText)

                        SectionLabel(stringResource(R.string.setup_hand_mode))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            PubSelectChip(stringResource(R.string.setup_right_handed), !leftHanded, { leftHanded = false }, Modifier.weight(1f))
                            PubSelectChip(stringResource(R.string.setup_left_handed), leftHanded, { leftHanded = true }, Modifier.weight(1f))
                        }

                        SectionLabel(stringResource(R.string.setup_aim_mode))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            PubSelectChip(stringResource(R.string.setup_aim_sensor), !touchOnly, { touchOnly = false }, Modifier.weight(1f))
                            PubSelectChip(stringResource(R.string.setup_aim_touch), touchOnly, { touchOnly = true }, Modifier.weight(1f))
                        }
                    }
                }
            }

            // Joueurs Pass & Play + Bots IA Pub Personas
            ChalkboardFrame(modifier = Modifier.fillMaxWidth()) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        SectionLabel(stringResource(R.string.setup_players))
                        if (slots.size < 8) {
                            Row {
                                if (sessionType == PlaySessionType.VIRTUAL_DARTS) {
                                    TextButton(
                                        onClick = {
                                            val persona = PubBotCatalog.personaFor(difficulty)
                                            slots.add(
                                                PlayerSlotConfig(
                                                    name = persona.displayName,
                                                    type = PlayerType.BOT,
                                                    botDifficulty = persona.difficulty,
                                                ),
                                            )
                                        },
                                    ) {
                                        Text(stringResource(R.string.setup_add_bot), color = brassLight, fontWeight = FontWeight.Bold)
                                    }
                                }
                                TextButton(onClick = { slots.add(PlayerSlotConfig(name = "Player ${slots.size + 1}")) }) {
                                    Text(stringResource(R.string.setup_add_player), color = brassLight)
                                }
                            }
                        }
                    }
                    slots.forEachIndexed { idx, slot ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            OutlinedTextField(
                                value = slot.name,
                                onValueChange = { slots[idx] = slot.copy(name = it.take(18)) },
                                singleLine = true,
                                label = {
                                    Text(
                                        if (slot.type == PlayerType.BOT) {
                                            "${stringResource(R.string.setup_bot_badge)} (${(slot.botDifficulty ?: difficulty).localizedLabel()})"
                                        } else {
                                            stringResource(R.string.setup_player_hint, idx + 1)
                                        },
                                    )
                                },
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = brassLight,
                                    unfocusedBorderColor = chalkMuted.copy(alpha = 0.45f),
                                    focusedTextColor = chalkText,
                                    unfocusedTextColor = chalkText,
                                    focusedLabelColor = brassLight,
                                    unfocusedLabelColor = chalkMuted,
                                ),
                                modifier = Modifier.weight(1f),
                            )
                            if (slot.type == PlayerType.BOT) {
                                SlateActionButton(
                                    text = "↻",
                                    onClick = {
                                        val entries = PubBotCatalog.personas
                                        val curIdx = entries.indexOfFirst { it.difficulty == slot.botDifficulty }
                                        val nextPersona = entries[(curIdx + 1) % entries.size]
                                        slots[idx] = slot.copy(
                                            name = nextPersona.displayName,
                                            botDifficulty = nextPersona.difficulty,
                                        )
                                    },
                                )
                            }
                            if (slots.size > 1) {
                                SlateActionButton(text = "✕", onClick = { slots.removeAt(idx) })
                            }
                        }
                    }
                }
            }

            BrassActionButton(
                text = stringResource(R.string.setup_start_match),
                onClick = {
                    val effectiveSlots = if (sessionType == PlaySessionType.REAL_BOARD_SCORER) {
                        slots.map { it.copy(type = PlayerType.HUMAN, botDifficulty = null) }
                    } else {
                        slots.toList()
                    }
                    onStartMatch(
                        MatchLaunchConfig(
                            sessionType = sessionType,
                            rules = buildCurrentRules(),
                            playerNames = effectiveSlots.map { it.name },
                            playerSlots = effectiveSlots,
                            leftHanded = leftHanded,
                            touchOnlyAim = touchOnly,
                        ),
                    )
                },
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(10.dp))
        }
    }
}

private fun variantLabelRes(mode: GameModeId): Int = when (mode) {
    GameModeId.X01 -> R.string.setup_variant_x01
    GameModeId.CRICKET -> R.string.setup_variant_cricket
    GameModeId.AROUND_THE_CLOCK -> R.string.setup_variant_atc
    GameModeId.SHANGHAI -> R.string.setup_variant_shanghai
    GameModeId.KILLER -> R.string.setup_variant_killer
    GameModeId.HALVE_IT -> R.string.setup_variant_halve_it
    GameModeId.BOBS_27 -> R.string.setup_variant_bobs27
    GameModeId.HIGH_SCORE -> R.string.setup_variant_high_score
    GameModeId.CUSTOM -> R.string.setup_variant_custom
}

@Composable
private fun StepperField(
    label: String,
    value: Int,
    range: IntRange,
    onValueChange: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val chalkText = LocalCosmeticLoadout.current.pubAmbience.chalkTextHex.toComposeColor()
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(text = label, style = MaterialTheme.typography.bodyMedium, color = chalkText)
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            SlateActionButton(text = "−", onClick = { onValueChange((value - 1).coerceIn(range)) }, enabled = value > range.first)
            Text(text = value.toString(), style = MaterialTheme.typography.titleMedium, color = chalkText, fontWeight = FontWeight.Bold)
            SlateActionButton(text = "+", onClick = { onValueChange((value + 1).coerceIn(range)) }, enabled = value < range.last)
        }
    }
}

@Composable
private fun SectionLabel(text: String) {
    val brassLight = LocalCosmeticLoadout.current.pubAmbience.brassLightHex.toComposeColor()
    Text(text = text.uppercase(), style = MaterialTheme.typography.labelSmall, color = brassLight)
}

@Composable
private fun SettingSwitchRow(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    emerald: androidx.compose.ui.graphics.Color,
    brassLight: androidx.compose.ui.graphics.Color,
    textColor: androidx.compose.ui.graphics.Color,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .toggleable(
                value = checked,
                role = Role.Switch,
                onValueChange = onCheckedChange,
            )
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(text = label, style = MaterialTheme.typography.bodyMedium, color = textColor, modifier = Modifier.weight(1f))
        Switch(
            checked = checked,
            onCheckedChange = null,
            colors = SwitchDefaults.colors(checkedThumbColor = brassLight, checkedTrackColor = emerald),
        )
    }
}
