package fr.antoinehory.greenbeedarts.ui.game

import android.app.Activity
import android.view.HapticFeedbackConstants
import android.view.WindowManager
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.ui.res.painterResource
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import fr.antoinehory.greenbeedarts.R
import fr.antoinehory.greenbeedarts.data.multiplayer.PubReactionKind
import fr.antoinehory.greenbeedarts.data.sensors.AimSensorController
import fr.antoinehory.greenbeedarts.domain.board.DartSegment
import fr.antoinehory.greenbeedarts.domain.model.MatchStatus
import fr.antoinehory.greenbeedarts.domain.model.PlaySessionType
import fr.antoinehory.greenbeedarts.domain.model.PlayerType
import fr.antoinehory.greenbeedarts.domain.model.RuleFeedbackEvent
import fr.antoinehory.greenbeedarts.domain.physics.DifficultyLevel
import fr.antoinehory.greenbeedarts.ui.components.BeennessPowerSlider
import fr.antoinehory.greenbeedarts.ui.components.BrassActionButton
import fr.antoinehory.greenbeedarts.ui.components.ChalkboardFrame
import fr.antoinehory.greenbeedarts.ui.components.ChalkboardScoreHeader
import kotlinx.coroutines.delay
import fr.antoinehory.greenbeedarts.ui.components.DartboardCanvas
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import fr.antoinehory.greenbeedarts.ui.components.PubMomentKind
import fr.antoinehory.greenbeedarts.ui.components.PubMomentOverlay
import fr.antoinehory.greenbeedarts.ui.components.PubWoodBackground
import fr.antoinehory.greenbeedarts.ui.components.SlateActionButton
import fr.antoinehory.greenbeedarts.ui.theme.LocalCosmeticLoadout
import fr.antoinehory.greenbeedarts.ui.theme.toComposeColor
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Route stateful connectant [GameViewModel] et [AimSensorController] au cycle de vie.
 */
@Composable
fun GameRoute(
    viewModel: GameViewModel,
    launchConfig: MatchLaunchConfig,
    onBackHome: () -> Unit,
    onOpenRules: (Int?) -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val view = LocalView.current

    val sensorController = remember(context) { AimSensorController(context.applicationContext) }
    val hostActivity = context as? Activity

    DisposableEffect(hostActivity) {
        viewModel.attachHostActivity(hostActivity)
        onDispose { viewModel.attachHostActivity(null) }
    }

    LaunchedEffect(launchConfig) {
        viewModel.startMatch(launchConfig, sensorAvailable = sensorController.isSensorAvailable)
    }

    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val sensorAim by sensorController.aimPoint.collectAsStateWithLifecycle()

    val match = uiState.match
    val isScorerMode = match?.sessionType == PlaySessionType.REAL_BOARD_SCORER
    val shouldKeepScreenOn = uiState.isSpectatorScoreboard ||
        if (isScorerMode) uiState.keepScreenOnScorer else uiState.keepScreenOnVirtual
    val isBotTurn = match?.currentPlayer?.type == PlayerType.BOT || uiState.isBotThrowing
    val isMyMultiplayerTurn = !uiState.isMultiplayer || (!uiState.isSpectatorScoreboard && uiState.canControlMultiplayerInput)
    val isActivelyAimingVirtual = match != null &&
        match.sessionType == PlaySessionType.VIRTUAL_DARTS &&
        !isBotTurn &&
        isMyMultiplayerTurn &&
        !uiState.touchOnlyAim &&
        sensorController.isSensorAvailable &&
        !uiState.isAnimatingThrow &&
        match.status == MatchStatus.IN_PROGRESS &&
        match.dartsLeftInVisit > 0 &&
        match.lastFeedback !is RuleFeedbackEvent.Bust

    LaunchedEffect(uiState.sensorSensitivity) {
        sensorController.sensitivity = uiState.sensorSensitivity
    }

    // Eco dimming après 90 s sans interaction en Mode Compteur (+ mise en veille manuelle)
    var lastInteractionMs by remember { mutableLongStateOf(System.currentTimeMillis()) }
    var isEcoDimmed by remember { mutableStateOf(false) }
    val activity = context as? Activity

    LaunchedEffect(isScorerMode, shouldKeepScreenOn, uiState.batteryEcoDimming, isEcoDimmed, lastInteractionMs) {
        if (isScorerMode && shouldKeepScreenOn && uiState.batteryEcoDimming && !isEcoDimmed) {
            delay(90_000L)
            isEcoDimmed = true
        }
    }

    DisposableEffect(isEcoDimmed, activity) {
        val window = activity?.window
        if (window != null) {
            val attrs = window.attributes
            attrs.screenBrightness = if (isEcoDimmed) 0.14f else WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_NONE
            window.attributes = attrs
        }
        onDispose {
            val w = activity?.window
            if (w != null) {
                val attrs = w.attributes
                attrs.screenBrightness = WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_NONE
                w.attributes = attrs
            }
        }
    }

    DisposableEffect(shouldKeepScreenOn) {
        val previous = view.keepScreenOn
        view.keepScreenOn = shouldKeepScreenOn
        onDispose { view.keepScreenOn = previous }
    }

    DisposableEffect(lifecycleOwner, isActivelyAimingVirtual) {
        if (isActivelyAimingVirtual) sensorController.start() else sensorController.stop()

        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> if (isActivelyAimingVirtual) sensorController.start()
                Lifecycle.Event.ON_PAUSE, Lifecycle.Event.ON_STOP -> sensorController.stop()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            sensorController.stop()
        }
    }

    LaunchedEffect(match?.lastFeedback) {
        when (match?.lastFeedback) {
            is RuleFeedbackEvent.Bust,
            is RuleFeedbackEvent.BounceOut,
            is RuleFeedbackEvent.RobinHood,
            is RuleFeedbackEvent.OneEighty,
            is RuleFeedbackEvent.MatchWon,
            -> view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
            else -> Unit
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .pointerInput(Unit) {
                awaitPointerEventScope {
                    while (true) {
                        awaitPointerEvent(PointerEventPass.Initial)
                        lastInteractionMs = System.currentTimeMillis()
                    }
                }
            },
    ) {
        GameScreen(
            uiState = uiState,
            sensorAimX = sensorAim.x,
            sensorAimY = sensorAim.y,
            isEcoDimmed = isEcoDimmed,
            onToggleManualDim = { isEcoDimmed = !isEcoDimmed },
            onWakeFromDim = {
                lastInteractionMs = System.currentTimeMillis()
                isEcoDimmed = false
            },
            onPullStart = {
                if (!uiState.touchOnlyAim && sensorController.isSensorAvailable) {
                    sensorController.calibrate()
                }
                viewModel.onPullEngage()
            },
            onPullTickHaptic = viewModel::onPullIncrement,
            onThrowRelease = { power01, holdMs, swayOffsetX, swayOffsetY ->
                val baseAim = if (uiState.touchOnlyAim || !sensorController.isSensorAvailable) {
                    uiState.touchAimX to uiState.touchAimY
                } else {
                    val stabilized = sensorController.readAntiRecoilAim()
                    stabilized.x to stabilized.y
                }
                viewModel.performVirtualThrow(
                    aimX = baseAim.first + swayOffsetX,
                    aimY = baseAim.second + swayOffsetY,
                    power01 = power01,
                    holdDurationMs = holdMs,
                )
            },
            onTouchAimChanged = viewModel::setTouchAim,
            onToggleTouchAim = viewModel::toggleTouchAimMode,
            onScorerSegment = { seg, x, y ->
                viewModel.recordScorerHit(seg, x, y)
            },
            onAdvanceVisit = {
                viewModel.advanceVisit()
                sensorController.calibrate()
            },
            onUndo = {
                viewModel.undo()
                view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
            },
            onStartNextLeg = {
                viewModel.startNextLeg()
                sensorController.calibrate()
            },
            onRematch = {
                viewModel.rematch()
                sensorController.calibrate()
            },
            onOpenRules = {
                val activeScore = uiState.match?.currentPlayer?.score
                onOpenRules(activeScore)
            },
            onSendReaction = viewModel::sendReaction,
            onPassChalk = viewModel::passChalk,
            onSkipDisconnectedTurn = viewModel::skipDisconnectedTurn,
            onContinueLocally = viewModel::continueLocallyFromMultiplayer,
            onBackHome = {
                viewModel.leaveMultiplayerIfActive()
                onBackHome()
            },
        )
    }
}

/**
 * Écran de jeu unifié à **géométrie figée** : la cible reste ancrée au millimètre près
 * tout au long de la partie (barre supérieure 38.dp fixe, badges superposés en fondu, ardoise stable).
 */
@Composable
fun GameScreen(
    uiState: GameUiState,
    sensorAimX: Float,
    sensorAimY: Float,
    onPullStart: () -> Unit,
    onPullTickHaptic: (Float, Boolean, Boolean) -> Unit,
    onThrowRelease: (Float, Long, Float, Float) -> Unit,
    onTouchAimChanged: (Float, Float) -> Unit,
    onToggleTouchAim: () -> Unit,
    onScorerSegment: (DartSegment, Float?, Float?) -> Unit,
    onAdvanceVisit: () -> Unit,
    onUndo: () -> Unit,
    onStartNextLeg: () -> Unit,
    onRematch: () -> Unit,
    onBackHome: () -> Unit,
    isEcoDimmed: Boolean = false,
    onToggleManualDim: () -> Unit = {},
    onWakeFromDim: () -> Unit = {},
    onOpenRules: () -> Unit = {},
    onSendReaction: (PubReactionKind) -> Unit = {},
    onPassChalk: (String) -> Unit = {},
    onSkipDisconnectedTurn: () -> Unit = {},
    onContinueLocally: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val match = uiState.match ?: return
    val ambience = LocalCosmeticLoadout.current.pubAmbience
    val brassLight = ambience.brassLightHex.toComposeColor()
    val brassDark = ambience.brassDarkHex.toComposeColor()
    val emerald = ambience.emeraldBannerHex.toComposeColor()
    val chalkBg = ambience.chalkboardBgHex.toComposeColor()
    val chalkText = ambience.chalkTextHex.toComposeColor()
    val chalkMuted = ambience.chalkMutedHex.toComposeColor()
    val crimson = ambience.crimsonAlertHex.toComposeColor()

    val isScorerMode = match.sessionType == PlaySessionType.REAL_BOARD_SCORER
    val isBust = match.lastFeedback is RuleFeedbackEvent.Bust
    val visitComplete = match.currentVisitThrows.size >= 3 || isBust
    val canInputNow = !uiState.isSpectatorScoreboard && (!uiState.isMultiplayer || uiState.canControlMultiplayerInput)
    var showPassChalkPicker by remember { mutableStateOf(false) }

    var isPullingAim by remember { mutableStateOf(false) }
    var pullPower01 by remember { mutableFloatStateOf(0f) }
    var isPullInSweetSpot by remember { mutableStateOf(false) }
    var isPullOverflowing by remember { mutableStateOf(false) }

    LaunchedEffect(visitComplete, uiState.isAnimatingThrow, isScorerMode) {
        if (visitComplete || uiState.isAnimatingThrow || isScorerMode) {
            isPullingAim = false
            pullPower01 = 0f
            isPullInSweetSpot = false
            isPullOverflowing = false
        }
    }

    val swayActive = !isScorerMode &&
        canInputNow &&
        !uiState.isAnimatingThrow &&
        !visitComplete &&
        match.status == MatchStatus.IN_PROGRESS

    var swayX by remember { mutableFloatStateOf(0f) }
    var swayY by remember { mutableFloatStateOf(0f) }

    LaunchedEffect(swayActive, match.rules.difficulty) {
        if (!swayActive) {
            swayX = 0f
            swayY = 0f
            return@LaunchedEffect
        }
        val amp = match.rules.difficulty.swayAmplitude
        val freq = match.rules.difficulty.swayFrequencyHz
        var startNs = 0L
        while (true) {
            withFrameNanos { frameNs ->
                if (startNs == 0L) startNs = frameNs
                val tSec = (frameNs - startNs) / 1_000_000_000f
                val phase = tSec * freq * (2f * PI.toFloat())
                swayX = sin(phase.toDouble()).toFloat() * amp
                swayY = cos((phase * 0.72f).toDouble()).toFloat() * amp * 0.7f
            }
        }
    }

    val effectiveAimX = (if (uiState.touchOnlyAim) uiState.touchAimX else sensorAimX) + swayX
    val effectiveAimY = (if (uiState.touchOnlyAim) uiState.touchAimY else sensorAimY) + swayY
    val showReticle = !isScorerMode &&
        canInputNow &&
        !visitComplete &&
        match.status == MatchStatus.IN_PROGRESS &&
        match.rules.difficulty != DifficultyLevel.PUB_LEGEND

    val checkoutHintSeg = if (match.rules.showCheckoutHint && uiState.checkoutSuggestion.isNotEmpty() && !visitComplete) {
        uiState.checkoutSuggestion.first()
    } else {
        null
    }

    val isBotTurn = match.currentPlayer.type == PlayerType.BOT || uiState.isBotThrowing

    val badgeText = when (val fb = match.lastFeedback) {
        is RuleFeedbackEvent.Bust -> stringResource(R.string.game_bust)
        is RuleFeedbackEvent.BounceOut -> stringResource(R.string.game_bounce_out)
        is RuleFeedbackEvent.RobinHood -> stringResource(R.string.game_robin_hood)
        is RuleFeedbackEvent.OneEighty -> "180!"
        is RuleFeedbackEvent.Shanghai -> stringResource(R.string.game_shanghai)
        is RuleFeedbackEvent.Halved -> stringResource(R.string.game_halved)
        is RuleFeedbackEvent.Eliminated -> "${fb.playerName} • ${stringResource(R.string.game_eliminated)}"
        is RuleFeedbackEvent.BecameKiller -> stringResource(R.string.game_became_killer, fb.playerName)
        is RuleFeedbackEvent.KillerAttack -> "${fb.targetName} (${fb.livesLeft})"
        is RuleFeedbackEvent.HitTarget -> fb.label
        else -> when {
            isEcoDimmed -> stringResource(R.string.game_eco_dimmed)
            isBotTurn && match.status == MatchStatus.IN_PROGRESS ->
                stringResource(R.string.game_bot_thinking, match.currentPlayer.name)
            else -> uiState.lastScoredBanner
        }
    }

    val activeTargetHalo = if (uiState.showTargetHalo && !visitComplete && match.status == MatchStatus.IN_PROGRESS) {
        uiState.recommendedTargets
    } else {
        emptyList()
    }

    // Micro-secousse subtile du cabinet lors d'un temps fort (0 animation si reduceAnimations)
    val shakeX = remember { Animatable(0f) }
    LaunchedEffect(uiState.pubMoment?.id, uiState.reduceAnimations) {
        val m = uiState.pubMoment ?: return@LaunchedEffect
        if (uiState.reduceAnimations) return@LaunchedEffect
        if (m.kind == PubMomentKind.ONE_EIGHTY || m.kind == PubMomentKind.BOUNCE_OUT || m.kind == PubMomentKind.ROBIN_HOOD) {
            val amp = if (m.kind == PubMomentKind.ONE_EIGHTY) 10f else 14f
            shakeX.animateTo(amp, tween(45))
            shakeX.animateTo(-amp * 0.7f, tween(55))
            shakeX.animateTo(amp * 0.35f, tween(50))
            shakeX.animateTo(0f, tween(60))
        }
    }

    PubWoodBackground(
        modifier = modifier
            .fillMaxSize()
            .graphicsLayer { translationX = shakeX.value },
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .padding(horizontal = 12.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            // === Barre supérieure raffinée à HAUTEUR FIXE (38.dp) et centrage optique parfait ===
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(38.dp),
            ) {
                // Bouton retour compact façon laiton fumé
                Surface(
                    modifier = Modifier
                        .align(Alignment.CenterStart)
                        .height(34.dp)
                        .width(42.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .clickable(onClick = onBackHome),
                    shape = RoundedCornerShape(999.dp),
                    color = chalkBg.copy(alpha = 0.78f),
                    border = BorderStroke(1.dp, brassDark.copy(alpha = 0.85f)),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            painter = painterResource(R.drawable.ic_arrow_back),
                            contentDescription = stringResource(R.string.game_back),
                            tint = brassLight,
                            modifier = Modifier.size(19.dp),
                        )
                    }
                }

                // Coaster central fixe, rigoureusement centré
                Surface(
                    modifier = Modifier
                        .align(Alignment.Center)
                        .height(30.dp)
                        .alpha(if (badgeText != null) 1f else 0.72f),
                    shape = RoundedCornerShape(999.dp),
                    color = when {
                        badgeText == null -> chalkBg.copy(alpha = 0.65f)
                        isBust || match.lastFeedback is RuleFeedbackEvent.BounceOut -> crimson
                        else -> emerald
                    },
                    border = BorderStroke(
                        width = if (badgeText != null) 1.2.dp else 0.8.dp,
                        color = if (badgeText != null) brassLight else brassDark.copy(alpha = 0.65f),
                    ),
                ) {
                    Box(
                        modifier = Modifier.padding(horizontal = 16.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = badgeText ?: match.rules.mode.name.replace('_', ' '),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = if (badgeText != null) brassLight else chalkMuted,
                            maxLines = 1,
                            softWrap = false,
                        )
                    }
                }

                // Actions droites : [?] Aide Checkout/Règles + bougie veille éco (Compteur) ou GYRO/TOUCH (Virtuel)
                Row(
                    modifier = Modifier.align(Alignment.CenterEnd),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (isScorerMode) {
                        Surface(
                            modifier = Modifier
                                .height(34.dp)
                                .width(34.dp)
                                .clip(RoundedCornerShape(999.dp))
                                .clickable(onClick = onToggleManualDim),
                            shape = RoundedCornerShape(999.dp),
                            color = if (isEcoDimmed) brassLight.copy(alpha = 0.25f) else chalkBg.copy(alpha = 0.78f),
                            border = BorderStroke(1.dp, brassDark.copy(alpha = 0.85f)),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    painter = painterResource(R.drawable.ic_eco_moon),
                                    contentDescription = stringResource(R.string.game_eco_dimmed),
                                    tint = brassLight,
                                    modifier = Modifier.size(17.dp),
                                )
                            }
                        }
                    } else if (uiState.sensorAvailable) {
                        Surface(
                            modifier = Modifier
                                .height(34.dp)
                                .clip(RoundedCornerShape(999.dp))
                                .clickable(onClick = onToggleTouchAim),
                            shape = RoundedCornerShape(999.dp),
                            color = if (uiState.touchOnlyAim) chalkBg.copy(alpha = 0.82f) else emerald.copy(alpha = 0.90f),
                            border = BorderStroke(1.dp, brassLight.copy(alpha = 0.72f)),
                        ) {
                            Box(
                                modifier = Modifier.padding(horizontal = 10.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = if (uiState.touchOnlyAim) "TOUCH" else "GYRO",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = brassLight,
                                    maxLines = 1,
                                )
                            }
                        }
                    }
                    Surface(
                        modifier = Modifier
                            .height(34.dp)
                            .width(34.dp)
                            .clip(RoundedCornerShape(999.dp))
                            .clickable(onClick = onOpenRules),
                        shape = RoundedCornerShape(999.dp),
                        color = chalkBg.copy(alpha = 0.78f),
                        border = BorderStroke(1.dp, brassDark.copy(alpha = 0.85f)),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(text = "?", color = brassLight, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            // Bandeau compact multijoueur (résilience micro-déconnexion + 3 réactions sous-bock)
            if (uiState.isMultiplayer) {
                if (uiState.isHostDisconnected) {
                    ChalkboardFrame(modifier = Modifier.fillMaxWidth(), contentPadding = 10.dp) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = stringResource(R.string.mp_reconnecting_table),
                                style = MaterialTheme.typography.bodySmall,
                                color = brassLight,
                                modifier = Modifier.weight(1f),
                            )
                            SlateActionButton(
                                text = stringResource(R.string.mp_continue_locally),
                                onClick = onContinueLocally,
                            )
                        }
                    }
                } else if (uiState.isMultiplayerHost && uiState.canSkipDisconnectedTurn) {
                    ChalkboardFrame(modifier = Modifier.fillMaxWidth(), contentPadding = 10.dp) {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = stringResource(
                                    R.string.mp_peer_disconnected_banner,
                                    uiState.disconnectedPlayerName ?: match.currentPlayer.name,
                                ),
                                style = MaterialTheme.typography.bodySmall,
                                color = brassLight,
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                if (uiState.isCurrentPlayerDisconnected) {
                                    SlateActionButton(
                                        text = stringResource(R.string.mp_skip_turn),
                                        onClick = onSkipDisconnectedTurn,
                                        modifier = Modifier.weight(1f),
                                    )
                                }
                                BrassActionButton(
                                    text = stringResource(R.string.mp_continue_pass_play),
                                    onClick = onContinueLocally,
                                    modifier = Modifier.weight(1f),
                                )
                            }
                        }
                    }
                }

                // Barre discrète de table + 3 réactions conviviales
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = buildString {
                            append(uiState.multiplayerTableLabel ?: stringResource(R.string.lobby_title))
                            if (uiState.isSpectatorScoreboard) {
                                append(" • ")
                                append(stringResource(R.string.lobby_badge_scoreboard))
                            } else if (isScorerMode && uiState.hasChalk) {
                                append(" • ")
                                append(stringResource(R.string.mp_chalk_yours))
                            }
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = brassLight.copy(alpha = 0.85f),
                        maxLines = 1,
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(
                            PubReactionKind.SLAINTE to "🍺",
                            PubReactionKind.NICE to "🎯",
                            PubReactionKind.ONE_EIGHTY to "🔥",
                        ).forEach { (kind, glyph) ->
                            Surface(
                                modifier = Modifier
                                    .size(30.dp)
                                    .clip(RoundedCornerShape(999.dp))
                                    .clickable { onSendReaction(kind) },
                                shape = RoundedCornerShape(999.dp),
                                color = chalkBg.copy(alpha = 0.82f),
                                border = BorderStroke(1.dp, brassDark.copy(alpha = 0.8f)),
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(text = glyph, fontSize = 14.sp)
                                }
                            }
                        }
                    }
                }
            }

            if (isScorerMode) {
                // === MODE COMPTEUR (Screen 2) : Ardoise fixe, Cible ancrée + Loupe, Barre 2 rangées ===
                ChalkboardScoreHeader(
                    match = match,
                    checkoutSuggestion = uiState.checkoutSuggestion,
                    recommendedTargets = uiState.recommendedTargets,
                )

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                ) {
                    DartboardCanvas(
                        plantedDarts = uiState.plantedDarts,
                        checkoutHintSegment = checkoutHintSeg,
                        recommendedTargets = activeTargetHalo,
                        isScorerInteractive = canInputNow && !visitComplete && match.status == MatchStatus.IN_PROGRESS,
                        onScorerSegmentSelected = { seg, nx, ny -> onScorerSegment(seg, nx, ny) },
                        modifier = Modifier.fillMaxSize(),
                    )
                    // Discret indice en bas de la cible (overlay -> zéro décalage vertical)
                    Text(
                        text = when {
                            uiState.isSpectatorScoreboard -> stringResource(R.string.mp_scoreboard_readonly_hint)
                            !canInputNow -> stringResource(R.string.mp_waiting_chalk)
                            else -> stringResource(R.string.game_loupe_hint)
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = chalkMuted.copy(alpha = 0.72f),
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(bottom = 2.dp),
                    )
                }

                if (!uiState.isSpectatorScoreboard) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        SlateActionButton(
                            text = stringResource(R.string.game_miss),
                            onClick = { onScorerSegment(DartSegment.MISS, null, null) },
                            enabled = canInputNow && !visitComplete && match.status == MatchStatus.IN_PROGRESS,
                            modifier = Modifier.weight(1f),
                        )
                        SlateActionButton(
                            text = stringResource(R.string.game_bull),
                            onClick = { onScorerSegment(DartSegment.BULL, 0f, -0.06f) },
                            enabled = canInputNow && !visitComplete && match.status == MatchStatus.IN_PROGRESS,
                            accent = emerald,
                            modifier = Modifier.weight(1f),
                        )
                        SlateActionButton(
                            text = stringResource(R.string.game_dbull),
                            onClick = { onScorerSegment(DartSegment.DOUBLE_BULL, 0f, 0f) },
                            enabled = canInputNow && !visitComplete && match.status == MatchStatus.IN_PROGRESS,
                            accent = crimson,
                            modifier = Modifier.weight(1f),
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        SlateActionButton(
                            text = stringResource(R.string.game_undo),
                            leadingIconRes = R.drawable.ic_undo,
                            onClick = onUndo,
                            enabled = canInputNow && uiState.canUndo,
                            modifier = Modifier.weight(1f),
                        )
                        if (uiState.isMultiplayer && uiState.hasChalk && uiState.availableChalkTargets.isNotEmpty()) {
                            SlateActionButton(
                                text = stringResource(R.string.mp_pass_chalk),
                                onClick = { showPassChalkPicker = true },
                                modifier = Modifier.weight(1f),
                            )
                        }
                        BrassActionButton(
                            text = stringResource(R.string.game_next_visit),
                            trailingIconRes = R.drawable.ic_arrow_forward,
                            onClick = onAdvanceVisit,
                            enabled = canInputNow && match.status == MatchStatus.IN_PROGRESS && match.currentVisitThrows.isNotEmpty(),
                            modifier = Modifier.weight(1.25f),
                        )
                    }
                }
            } else {
                // === MODE VIRTUEL 1 MAIN (Screen 1) : Cible 2.5D ancrée, Ardoise fixe, Plaque Beenness ===
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                ) {
                    DartboardCanvas(
                        plantedDarts = uiState.plantedDarts,
                        aimX = effectiveAimX,
                        aimY = effectiveAimY,
                        showAimReticle = showReticle && !isBotTurn,
                        reticleSpreadRadius = match.rules.difficulty.reticleSpreadRadius,
                        isPullingAim = isPullingAim && !isBotTurn && !uiState.isAnimatingThrow,
                        pullPower01 = pullPower01,
                        isPullInSweetSpot = isPullInSweetSpot,
                        isPullOverflowing = isPullOverflowing,
                        reduceAnimations = uiState.reduceAnimations,
                        checkoutHintSegment = checkoutHintSeg,
                        recommendedTargets = activeTargetHalo,
                        flyingDart = uiState.flyingDart,
                        isTouchAimInteractive = canInputNow && uiState.touchOnlyAim && !isBotTurn && !visitComplete && !uiState.isAnimatingThrow,
                        onTouchAimChanged = onTouchAimChanged,
                        modifier = Modifier.fillMaxSize(),
                    )
                    if (!uiState.sensorAvailable) {
                        Text(
                            text = stringResource(R.string.game_sensor_fallback),
                            style = MaterialTheme.typography.labelSmall,
                            color = brassLight.copy(alpha = 0.85f),
                            textAlign = TextAlign.Center,
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .padding(bottom = 2.dp),
                        )
                    }
                }

                ChalkboardScoreHeader(
                    match = match,
                    checkoutSuggestion = uiState.checkoutSuggestion,
                    recommendedTargets = uiState.recommendedTargets,
                )

                // Zone basse à hauteur fixe (156.dp) pour ne jamais déplacer la cible en fin de volée
                if (!uiState.isSpectatorScoreboard) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(156.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        if (!canInputNow && uiState.isMultiplayer) {
                            ChalkboardFrame(modifier = Modifier.fillMaxWidth(), contentPadding = 16.dp) {
                                Text(
                                    text = stringResource(R.string.mp_waiting_turn, match.currentPlayer.name),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = brassLight,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.fillMaxWidth(),
                                )
                            }
                        } else if (visitComplete && match.status == MatchStatus.IN_PROGRESS && !isBotTurn) {
                            ChalkboardFrame(modifier = Modifier.fillMaxWidth(), contentPadding = 16.dp) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    SlateActionButton(
                                        text = stringResource(R.string.game_undo),
                                        leadingIconRes = R.drawable.ic_undo,
                                        onClick = onUndo,
                                        enabled = uiState.canUndo,
                                        modifier = Modifier.weight(0.9f),
                                    )
                                    BrassActionButton(
                                        text = stringResource(R.string.game_next_visit),
                                        trailingIconRes = R.drawable.ic_arrow_forward,
                                        onClick = onAdvanceVisit,
                                        modifier = Modifier.weight(1.4f),
                                    )
                                }
                            }
                        } else {
                            BeennessPowerSlider(
                                difficulty = match.rules.difficulty,
                                dartsLeftInVisit = match.dartsLeftInVisit,
                                leftHanded = uiState.leftHanded,
                                enabled = canInputNow && !isBotTurn && !uiState.isAnimatingThrow && !visitComplete && match.status == MatchStatus.IN_PROGRESS,
                                canUndo = uiState.canUndo,
                                onPullStart = onPullStart,
                                onPullProgressChanged = { pulling, pwr, sweet, overflow ->
                                    isPullingAim = pulling
                                    pullPower01 = pwr
                                    isPullInSweetSpot = sweet
                                    isPullOverflowing = overflow
                                },
                                onPullTickHaptic = onPullTickHaptic,
                                onUndo = onUndo,
                                onThrowRelease = { power01, holdMs ->
                                    onThrowRelease(power01, holdMs, swayX, swayY)
                                },
                            )
                        }
                    }
                }
            }
        }

        // Overlay fin de manche ou victoire du match
        if (match.status == MatchStatus.LEG_FINISHED || match.status == MatchStatus.MATCH_FINISHED) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(24.dp),
                contentAlignment = Alignment.Center,
            ) {
                ChalkboardFrame(modifier = Modifier.fillMaxWidth(), contentPadding = 22.dp) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        val isMatchOver = match.status == MatchStatus.MATCH_FINISHED
                        Text(
                            text = if (isMatchOver) {
                                stringResource(R.string.game_winner_title)
                            } else {
                                stringResource(R.string.game_leg_won, match.lastLegWinner?.name.orEmpty())
                            },
                            style = MaterialTheme.typography.headlineMedium,
                            color = brassLight,
                            textAlign = TextAlign.Center,
                        )
                        if (isMatchOver) {
                            Text(
                                text = stringResource(R.string.game_winner_subtitle, match.winner?.name.orEmpty()),
                                style = MaterialTheme.typography.titleMedium,
                                color = chalkText,
                                textAlign = TextAlign.Center,
                            )
                        }
                        Spacer(Modifier.height(6.dp))
                        if (isMatchOver) {
                            BrassActionButton(
                                text = stringResource(R.string.game_rematch),
                                onClick = onRematch,
                                modifier = Modifier.fillMaxWidth(),
                            )
                        } else {
                            BrassActionButton(
                                text = stringResource(R.string.game_next_visit),
                                trailingIconRes = R.drawable.ic_arrow_forward,
                                onClick = onStartNextLeg,
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                        SlateActionButton(
                            text = stringResource(R.string.game_back_home),
                            onClick = onBackHome,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
            }
        }

        // Toast réaction sous-bock flottant en haut de l'écran
        uiState.activeReactionBanner?.let { banner ->
            val label = when (banner.kind) {
                PubReactionKind.SLAINTE -> "🍺 Sláinte!"
                PubReactionKind.NICE -> "🎯 Nice!"
                PubReactionKind.ONE_EIGHTY -> "🔥 180!"
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .safeDrawingPadding()
                    .padding(top = 44.dp),
                contentAlignment = Alignment.TopCenter,
            ) {
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = emerald.copy(alpha = 0.94f),
                    border = BorderStroke(1.5.dp, brassLight),
                ) {
                    Text(
                        text = "${banner.senderName}: $label",
                        style = MaterialTheme.typography.labelLarge,
                        color = brassLight,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 7.dp),
                    )
                }
            }
        }

        // Sélecteur 1-tap pour passer la craie à un autre joueur en Mode Compteur
        if (showPassChalkPicker) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.55f))
                    .clickable { showPassChalkPicker = false }
                    .padding(24.dp),
                contentAlignment = Alignment.Center,
            ) {
                ChalkboardFrame(modifier = Modifier.fillMaxWidth(), contentPadding = 18.dp) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            text = stringResource(R.string.mp_pass_chalk_title),
                            style = MaterialTheme.typography.titleMedium,
                            color = brassLight,
                            fontWeight = FontWeight.Bold,
                        )
                        uiState.availableChalkTargets.forEach { target ->
                            BrassActionButton(
                                text = target.name,
                                onClick = {
                                    onPassChalk(target.peerId)
                                    showPassChalkPicker = false
                                },
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                        SlateActionButton(
                            text = stringResource(R.string.game_back),
                            onClick = { showPassChalkPicker = false },
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
            }
        }

        // Moment Pub éphémère (tampon craie/laiton + halo chaud d'applique)
        PubMomentOverlay(
            event = uiState.pubMoment,
            reduceAnimations = uiState.reduceAnimations,
        )

        // Bouclier de réveil anti-fausse-saisie lorsque l'écran Mode Compteur est atténué
        if (isEcoDimmed) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.56f))
                    .pointerInput(Unit) {
                        detectTapGestures { onWakeFromDim() }
                    },
                contentAlignment = Alignment.Center,
            ) {
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = chalkBg.copy(alpha = 0.92f),
                    border = BorderStroke(1.5.dp, brassLight),
                ) {
                    Text(
                        text = stringResource(R.string.game_eco_wake_hint),
                        style = MaterialTheme.typography.labelLarge,
                        color = brassLight,
                        modifier = Modifier.padding(horizontal = 20.dp, vertical = 10.dp),
                    )
                }
            }
        }
    }
}
