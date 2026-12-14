package fr.antoinehory.greenbeedarts.ui.game

import android.view.HapticFeedbackConstants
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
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
import fr.antoinehory.greenbeedarts.data.sensors.AimSensorController
import fr.antoinehory.greenbeedarts.domain.board.DartSegment
import fr.antoinehory.greenbeedarts.domain.model.MatchStatus
import fr.antoinehory.greenbeedarts.domain.model.PlaySessionType
import fr.antoinehory.greenbeedarts.domain.model.RuleFeedbackEvent
import fr.antoinehory.greenbeedarts.domain.physics.DifficultyLevel
import fr.antoinehory.greenbeedarts.ui.components.BeennessPowerSlider
import fr.antoinehory.greenbeedarts.ui.components.BrassActionButton
import fr.antoinehory.greenbeedarts.ui.components.ChalkboardFrame
import fr.antoinehory.greenbeedarts.ui.components.ChalkboardScoreHeader
import fr.antoinehory.greenbeedarts.ui.components.DartboardCanvas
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
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val view = LocalView.current

    val sensorController = remember(context) { AimSensorController(context.applicationContext) }

    LaunchedEffect(launchConfig) {
        viewModel.startMatch(launchConfig, sensorAvailable = sensorController.isSensorAvailable)
    }

    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val sensorAim by sensorController.aimPoint.collectAsStateWithLifecycle()

    val match = uiState.match
    val isScorerMode = match?.sessionType == PlaySessionType.REAL_BOARD_SCORER
    val isActivelyAimingVirtual = match != null &&
        match.sessionType == PlaySessionType.VIRTUAL_DARTS &&
        !uiState.touchOnlyAim &&
        sensorController.isSensorAvailable &&
        !uiState.isAnimatingThrow &&
        match.status == MatchStatus.IN_PROGRESS &&
        match.dartsLeftInVisit > 0 &&
        match.lastFeedback !is RuleFeedbackEvent.Bust

    DisposableEffect(isScorerMode) {
        val previous = view.keepScreenOn
        if (isScorerMode) view.keepScreenOn = true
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

    GameScreen(
        uiState = uiState,
        sensorAimX = sensorAim.x,
        sensorAimY = sensorAim.y,
        onCalibrate = {
            sensorController.calibrate()
            view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
        },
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
            view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
        },
        onTouchAimChanged = viewModel::setTouchAim,
        onToggleTouchAim = viewModel::toggleTouchAimMode,
        onScorerSegment = { seg, x, y ->
            viewModel.recordScorerHit(seg, x, y)
            view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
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
        onBackHome = onBackHome,
        modifier = modifier,
    )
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
    onCalibrate: () -> Unit,
    onThrowRelease: (Float, Long, Float, Float) -> Unit,
    onTouchAimChanged: (Float, Float) -> Unit,
    onToggleTouchAim: () -> Unit,
    onScorerSegment: (DartSegment, Float?, Float?) -> Unit,
    onAdvanceVisit: () -> Unit,
    onUndo: () -> Unit,
    onStartNextLeg: () -> Unit,
    onRematch: () -> Unit,
    onBackHome: () -> Unit,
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

    val swayActive = !isScorerMode &&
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
        !visitComplete &&
        match.status == MatchStatus.IN_PROGRESS &&
        match.rules.difficulty != DifficultyLevel.PUB_LEGEND

    val checkoutHintSeg = if (match.rules.showCheckoutHint && uiState.checkoutSuggestion.isNotEmpty() && !visitComplete) {
        uiState.checkoutSuggestion.first()
    } else {
        null
    }

    val badgeText = when (match.lastFeedback) {
        is RuleFeedbackEvent.Bust -> stringResource(R.string.game_bust)
        is RuleFeedbackEvent.BounceOut -> stringResource(R.string.game_bounce_out)
        is RuleFeedbackEvent.RobinHood -> stringResource(R.string.game_robin_hood)
        is RuleFeedbackEvent.OneEighty -> "180!"
        else -> uiState.lastScoredBanner
    }

    PubWoodBackground(modifier = modifier.fillMaxSize()) {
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
                        Text(
                            text = "‹",
                            color = brassLight,
                            fontSize = 22.sp,
                            fontWeight = FontWeight.Bold,
                            lineHeight = 22.sp,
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

                // Sélecteur compact GYRO / TOUCH (en virtuel)
                if (!isScorerMode && uiState.sensorAvailable) {
                    Surface(
                        modifier = Modifier
                            .align(Alignment.CenterEnd)
                            .height(34.dp)
                            .clip(RoundedCornerShape(999.dp))
                            .clickable(onClick = onToggleTouchAim),
                        shape = RoundedCornerShape(999.dp),
                        color = if (uiState.touchOnlyAim) chalkBg.copy(alpha = 0.82f) else emerald.copy(alpha = 0.90f),
                        border = BorderStroke(1.dp, brassLight.copy(alpha = 0.72f)),
                    ) {
                        Box(
                            modifier = Modifier.padding(horizontal = 12.dp),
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
            }

            if (isScorerMode) {
                // === MODE COMPTEUR (Screen 2) : Ardoise fixe, Cible ancrée + Loupe, Barre 2 rangées ===
                ChalkboardScoreHeader(
                    match = match,
                    checkoutSuggestion = uiState.checkoutSuggestion,
                )

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                ) {
                    DartboardCanvas(
                        plantedDarts = uiState.plantedDarts,
                        checkoutHintSegment = checkoutHintSeg,
                        isScorerInteractive = !visitComplete && match.status == MatchStatus.IN_PROGRESS,
                        onScorerSegmentSelected = { seg, nx, ny -> onScorerSegment(seg, nx, ny) },
                        modifier = Modifier.fillMaxSize(),
                    )
                    // Discret indice en bas de la cible (overlay -> zéro décalage vertical)
                    Text(
                        text = stringResource(R.string.game_loupe_hint),
                        style = MaterialTheme.typography.labelSmall,
                        color = chalkMuted.copy(alpha = 0.72f),
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(bottom = 2.dp),
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    SlateActionButton(
                        text = stringResource(R.string.game_miss),
                        onClick = { onScorerSegment(DartSegment.MISS, null, null) },
                        enabled = !visitComplete && match.status == MatchStatus.IN_PROGRESS,
                        modifier = Modifier.weight(1f),
                    )
                    SlateActionButton(
                        text = stringResource(R.string.game_bull),
                        onClick = { onScorerSegment(DartSegment.BULL, 0f, -0.06f) },
                        enabled = !visitComplete && match.status == MatchStatus.IN_PROGRESS,
                        accent = emerald,
                        modifier = Modifier.weight(1f),
                    )
                    SlateActionButton(
                        text = stringResource(R.string.game_dbull),
                        onClick = { onScorerSegment(DartSegment.DOUBLE_BULL, 0f, 0f) },
                        enabled = !visitComplete && match.status == MatchStatus.IN_PROGRESS,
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
                        text = "↩ ${stringResource(R.string.game_undo)}",
                        onClick = onUndo,
                        enabled = uiState.canUndo,
                        modifier = Modifier.weight(1f),
                    )
                    BrassActionButton(
                        text = "${stringResource(R.string.game_next_visit)} →",
                        onClick = onAdvanceVisit,
                        enabled = match.status == MatchStatus.IN_PROGRESS && match.currentVisitThrows.isNotEmpty(),
                        modifier = Modifier.weight(1.25f),
                    )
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
                        showAimReticle = showReticle,
                        reticleSpreadRadius = match.rules.difficulty.reticleSpreadRadius,
                        checkoutHintSegment = checkoutHintSeg,
                        flyingDart = uiState.flyingDart,
                        isTouchAimInteractive = uiState.touchOnlyAim && !visitComplete && !uiState.isAnimatingThrow,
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
                )

                // Zone basse à hauteur fixe (156.dp) pour ne jamais déplacer la cible en fin de volée
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(156.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    if (visitComplete && match.status == MatchStatus.IN_PROGRESS) {
                        ChalkboardFrame(modifier = Modifier.fillMaxWidth(), contentPadding = 16.dp) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                SlateActionButton(
                                    text = "↩ ${stringResource(R.string.game_undo)}",
                                    onClick = onUndo,
                                    enabled = uiState.canUndo,
                                    modifier = Modifier.weight(0.9f),
                                )
                                BrassActionButton(
                                    text = "${stringResource(R.string.game_next_visit)} →",
                                    onClick = onAdvanceVisit,
                                    modifier = Modifier.weight(1.4f),
                                )
                            }
                        }
                    } else {
                        BeennessPowerSlider(
                            difficulty = match.rules.difficulty,
                            leftHanded = uiState.leftHanded,
                            enabled = !uiState.isAnimatingThrow && !visitComplete && match.status == MatchStatus.IN_PROGRESS,
                            canUndo = uiState.canUndo,
                            onCalibrate = onCalibrate,
                            onUndo = onUndo,
                            onThrowRelease = { power01, holdMs ->
                                onThrowRelease(power01, holdMs, swayX, swayY)
                            },
                        )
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
                                text = "${stringResource(R.string.game_next_visit)} →",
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
    }
}
