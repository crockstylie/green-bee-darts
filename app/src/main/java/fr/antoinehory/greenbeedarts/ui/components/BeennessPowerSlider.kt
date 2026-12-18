package fr.antoinehory.greenbeedarts.ui.components

import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageShader
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import fr.antoinehory.greenbeedarts.R
import fr.antoinehory.greenbeedarts.domain.physics.DifficultyLevel
import fr.antoinehory.greenbeedarts.ui.theme.LocalCosmeticLoadout
import fr.antoinehory.greenbeedarts.ui.theme.PubTextures
import fr.antoinehory.greenbeedarts.ui.theme.toComposeColor
import kotlin.math.cos
import kotlin.math.sin

/**
 * Plaque de commande 1 main « Laiton Brossé Riveté » :
 * - Auto-calibration instantanée du gyroscope dès le poser du pouce ([onPullStart]), sans bouton Calibrer.
 * - Verre tulipe irlandais **Beenness** en perspective cylindrique 3D :
 *   blason abeille & typographie sérif dorée intégrés sous reflet verrier,
 *   maximum de l'optimum lorsque la pinte est **100 % pleine à ras bord**,
 *   et **mousse crémeuse qui déborde et coule le long du verre** en cas de sur-puissance.
 * - Rail usiné large (54.dp) + palet sculpté laiton/émeraude (46.dp) avec retour élastique
 *   et micro-crans haptiques progressifs.
 */
@Composable
fun BeennessPowerSlider(
    difficulty: DifficultyLevel,
    dartsLeftInVisit: Int,
    leftHanded: Boolean,
    enabled: Boolean,
    canUndo: Boolean,
    onPullStart: () -> Unit,
    onPullProgressChanged: (isPulling: Boolean, power01: Float, isInSweetSpot: Boolean, isOverflowing: Boolean) -> Unit,
    onPullTickHaptic: (power01: Float, enteredSweetSpot: Boolean, isOverflowing: Boolean) -> Unit,
    onUndo: () -> Unit,
    onThrowRelease: (power01: Float, holdDurationMs: Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    val ambience = LocalCosmeticLoadout.current.pubAmbience
    val brassLight = ambience.brassLightHex.toComposeColor()
    val brassMid = ambience.brassMidHex.toComposeColor()
    val brassDark = ambience.brassDarkHex.toComposeColor()
    val woodDark = ambience.woodPanelDarkHex.toComposeColor()
    val emerald = ambience.emeraldBannerHex.toComposeColor()
    val foamColor = ambience.foamCreamHex.toComposeColor()
    val sweetGlow = ambience.sweetSpotGlowHex.toComposeColor()

    var power01 by remember { mutableFloatStateOf(0f) }
    var isPulling by remember { mutableStateOf(false) }
    var dragStartMs by remember { mutableLongStateOf(0L) }

    val currentOnPullStart by rememberUpdatedState(onPullStart)
    val currentOnPullProgress by rememberUpdatedState(onPullProgressChanged)
    val currentOnPullTickHaptic by rememberUpdatedState(onPullTickHaptic)
    val currentOnRelease by rememberUpdatedState(onThrowRelease)
    val currentEnabled by rememberUpdatedState(enabled)
    val currentDifficulty by rememberUpdatedState(difficulty)

    val optMin = (DifficultyLevel.SWEET_SPOT_CENTER_POWER - difficulty.sweetSpotHalfWidth).coerceIn(0.10f, 0.90f)
    val optMax = (DifficultyLevel.SWEET_SPOT_CENTER_POWER + difficulty.sweetSpotHalfWidth).coerceIn(optMin + 0.04f, 0.95f)
    val isInSweetSpot = isPulling && power01 in optMin..optMax
    val isOverflowing = isPulling && power01 > optMax

    // Suivi instantané sous le pouce, retour élastique nerveux au lâcher
    val animatedPuckPower by animateFloatAsState(
        targetValue = if (isPulling) power01 else 0f,
        animationSpec = if (isPulling) {
            snap()
        } else {
            spring(
                dampingRatio = Spring.DampingRatioMediumBouncy,
                stiffness = Spring.StiffnessHigh,
            )
        },
        label = "puck_snap",
    )

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(156.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        brassLight.copy(alpha = 0.88f),
                        brassMid.copy(alpha = 0.95f),
                        brassDark.copy(alpha = 0.98f),
                    ),
                ),
            )
            .border(
                width = 2.dp,
                brush = Brush.linearGradient(listOf(brassLight, brassDark, brassLight)),
                shape = RoundedCornerShape(16.dp),
            )
            .drawWithCache {
                val inset = 9.dp.toPx()
                val rivetR = 3.6.dp.toPx()
                val innerPad = 5.dp.toPx()
                val cornerR = 12.dp.toPx()
                val strokeW = 1.2.dp.toPx()
                val brassBrush = ShaderBrush(ImageShader(PubTextures.brushedBrass(), TileMode.Repeated, TileMode.Repeated))
                onDrawBehind {
                    drawRect(brush = brassBrush)
                    drawRoundRect(
                        color = woodDark.copy(alpha = 0.42f),
                        topLeft = Offset(innerPad, innerPad),
                        size = Size(size.width - innerPad * 2f, size.height - innerPad * 2f),
                        cornerRadius = CornerRadius(cornerR, cornerR),
                        style = Stroke(width = strokeW),
                    )
                    drawBrassRivet(Offset(inset, inset), rivetR, brassLight, brassDark, 0.55f)
                    drawBrassRivet(Offset(size.width - inset, inset), rivetR, brassLight, brassDark, -0.35f)
                    drawBrassRivet(Offset(inset, size.height - inset), rivetR, brassLight, brassDark, -0.6f)
                    drawBrassRivet(Offset(size.width - inset, size.height - inset), rivetR, brassLight, brassDark, 0.25f)
                }
            }
            .padding(horizontal = 12.dp, vertical = 9.dp),
    ) {
        val pintSlot: @Composable () -> Unit = {
            BeennessPintMeter(
                powerProvider = { animatedPuckPower },
                optMin = optMin,
                optMax = optMax,
                isSweetSpotActive = isInSweetSpot,
                isOverflowing = isOverflowing,
                isPulling = isPulling,
                foamColor = foamColor,
                brassLight = brassLight,
                sweetGlow = sweetGlow,
                modifier = Modifier
                    .width(102.dp)
                    .fillMaxHeight(),
            )
        }

        val pullSlot: @Composable (Modifier) -> Unit = { slotModifier ->
            Column(
                modifier = slotModifier
                    .fillMaxHeight()
                    .pointerInput(Unit) {
                        awaitEachGesture {
                            val down = awaitFirstDown(requireUnconsumed = false)
                            if (!currentEnabled) return@awaitEachGesture
                            down.consume()

                            val curOptMin = (DifficultyLevel.SWEET_SPOT_CENTER_POWER - currentDifficulty.sweetSpotHalfWidth)
                                .coerceIn(0.10f, 0.90f)
                            val curOptMax = (DifficultyLevel.SWEET_SPOT_CENTER_POWER + currentDifficulty.sweetSpotHalfWidth)
                                .coerceIn(curOptMin + 0.04f, 0.95f)

                            isPulling = true
                            power01 = 0.04f
                            dragStartMs = System.currentTimeMillis()
                            var lastNotch = 0
                            var wasSweet = false

                            // Auto-calibration instantanée du gyroscope dès le contact du pouce
                            currentOnPullStart()
                            currentOnPullProgress(true, power01, false, false)

                            var cancelled = false
                            while (true) {
                                val event = awaitPointerEvent()
                                val change = event.changes.firstOrNull { it.id == down.id }
                                if (change == null) {
                                    cancelled = true
                                    break
                                }
                                if (!change.pressed) {
                                    change.consume()
                                    break
                                }
                                change.consume()
                                val usableTrackPx = (size.height * 0.66f).coerceAtLeast(100f)
                                val dy = (change.position.y - down.position.y).coerceAtLeast(-16f)
                                val nextPower = (0.04f + (dy / usableTrackPx) * 0.96f).coerceIn(0f, 1f)
                                val inSweet = nextPower in curOptMin..curOptMax
                                val overflow = nextPower > curOptMax

                                val notch = (nextPower * 15f).toInt()
                                if (inSweet && !wasSweet) {
                                    currentOnPullTickHaptic(nextPower, true, false)
                                } else if (notch != lastNotch) {
                                    currentOnPullTickHaptic(nextPower, false, overflow)
                                }
                                lastNotch = notch
                                wasSweet = inSweet

                                power01 = nextPower
                                currentOnPullProgress(true, nextPower, inSweet, overflow)
                            }

                            val releasedPower = power01
                            val holdMs = (System.currentTimeMillis() - dragStartMs).coerceAtLeast(0L)
                            isPulling = false
                            power01 = 0f
                            currentOnPullProgress(false, 0f, false, false)

                            if (!cancelled && releasedPower >= 0.10f) {
                                currentOnRelease(releasedPower, holdMs)
                            }
                        }
                    },
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    text = when {
                        isOverflowing -> stringResource(R.string.game_pint_overflow)
                        isInSweetSpot -> stringResource(R.string.game_pint_optimum)
                        else -> stringResource(R.string.game_pull_to_throw)
                    },
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.ExtraBold,
                    color = when {
                        isOverflowing -> Color(0xFF7A2113)
                        isInSweetSpot -> Color(0xFF0B4D2B)
                        else -> woodDark.copy(alpha = 0.88f)
                    },
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(3.dp))
                BeennessThumbRailCanvas(
                    puckPowerProvider = { animatedPuckPower },
                    optMin = optMin,
                    optMax = optMax,
                    isPulling = isPulling,
                    isInSweetSpot = isInSweetSpot,
                    isOverflowing = isOverflowing,
                    woodDark = woodDark,
                    brassLight = brassLight,
                    brassDark = brassDark,
                    emerald = emerald,
                    foamColor = foamColor,
                    sweetGlow = sweetGlow,
                    modifier = Modifier.fillMaxSize(),
                )
            }
        }

        val actionSlot: @Composable () -> Unit = {
            Column(
                modifier = Modifier
                    .width(96.dp)
                    .fillMaxHeight(),
                verticalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterVertically),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                // Voyant 3 fléchettes façon porte-fléchettes en bois et laiton
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = woodDark.copy(alpha = 0.62f),
                    border = BorderStroke(1.dp, brassLight.copy(alpha = 0.55f)),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        for (idx in 1..3) {
                            val active = idx <= dartsLeftInVisit
                            Box(
                                modifier = Modifier
                                    .size(9.dp)
                                    .clip(CircleShape)
                                    .background(
                                        if (active) sweetGlow else woodDark.copy(alpha = 0.85f),
                                    )
                                    .border(
                                        width = 1.dp,
                                        color = if (active) brassLight else brassLight.copy(alpha = 0.30f),
                                        shape = CircleShape,
                                    ),
                            )
                        }
                    }
                }

                PlatePillButton(
                    text = stringResource(R.string.game_undo),
                    iconRes = R.drawable.ic_undo,
                    onClick = onUndo,
                    enabled = canUndo,
                    woodDark = woodDark,
                    brassLight = brassLight,
                    foamColor = foamColor,
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxSize(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            if (leftHanded) {
                actionSlot()
                pullSlot(Modifier.weight(1f))
                pintSlot()
            } else {
                pintSlot()
                pullSlot(Modifier.weight(1f))
                actionSlot()
            }
        }
    }
}

@Composable
private fun BeennessThumbRailCanvas(
    puckPowerProvider: () -> Float,
    optMin: Float,
    optMax: Float,
    isPulling: Boolean,
    isInSweetSpot: Boolean,
    isOverflowing: Boolean,
    woodDark: Color,
    brassLight: Color,
    brassDark: Color,
    emerald: Color,
    foamColor: Color,
    sweetGlow: Color,
    modifier: Modifier = Modifier,
) {
    val chevronPath = remember { Path() }

    Canvas(modifier = modifier) {
        val power = puckPowerProvider().coerceIn(0f, 1f)
        val cx = size.width / 2f

        val slotW = 54.dp.toPx()
        val slotHalfW = slotW / 2f
        val puckR = 21.dp.toPx()
        val padV = 4.dp.toPx()
        val slotTop = padV
        val slotBottom = (size.height - padV).coerceAtLeast(slotTop + puckR * 2.2f)
        val slotH = slotBottom - slotTop

        val travelTop = slotTop + puckR + 2.dp.toPx()
        val travelBottom = (slotBottom - puckR - 2.dp.toPx()).coerceAtLeast(travelTop + 10f)
        val travelSpan = travelBottom - travelTop
        val puckY = travelTop + travelSpan * power

        // Gorge encastrée en bois sombre / ardoise avec biseau laiton
        drawRoundRect(
            brush = Brush.horizontalGradient(
                colors = listOf(
                    Color(0xFF140D08),
                    Color(0xFF24180F),
                    Color(0xFF120B07),
                ),
                startX = cx - slotHalfW,
                endX = cx + slotHalfW,
            ),
            topLeft = Offset(cx - slotHalfW, slotTop),
            size = Size(slotW, slotH),
            cornerRadius = CornerRadius(slotHalfW, slotHalfW),
        )

        // Bandeau lumineux discret repérant la zone optimale directement dans la gorge
        val optStartY = travelTop + travelSpan * optMin
        val optEndY = travelTop + travelSpan * optMax
        val innerBarW = (slotW - 14.dp.toPx()).coerceAtLeast(12f)
        drawRoundRect(
            color = if (isInSweetSpot) sweetGlow.copy(alpha = 0.34f) else emerald.copy(alpha = 0.32f),
            topLeft = Offset(cx - innerBarW / 2f, optStartY - 3.dp.toPx()),
            size = Size(innerBarW, (optEndY - optStartY + 6.dp.toPx()).coerceAtLeast(6.dp.toPx())),
            cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx()),
        )

        // Jauge de tension active qui suit le pouce
        if (power > 0.01f) {
            val fillH = (puckY - travelTop + 8.dp.toPx()).coerceAtLeast(8.dp.toPx())
            val fillColors = when {
                isOverflowing -> listOf(Color(0xFF6B2D14), Color(0xFFE07A3C))
                isInSweetSpot -> listOf(emerald, sweetGlow)
                else -> listOf(Color(0xFF2B170C), brassLight.copy(alpha = 0.85f))
            }
            drawRoundRect(
                brush = Brush.verticalGradient(
                    colors = fillColors,
                    startY = travelTop - 6.dp.toPx(),
                    endY = puckY + 6.dp.toPx(),
                ),
                topLeft = Offset(cx - 7.dp.toPx(), travelTop - 4.dp.toPx()),
                size = Size(14.dp.toPx(), fillH),
                cornerRadius = CornerRadius(7.dp.toPx(), 7.dp.toPx()),
            )
        } else {
            // Rail guide central + chevrons d'invitation au repos
            val dashPx = 5.dp.toPx()
            drawLine(
                color = foamColor.copy(alpha = 0.42f),
                start = Offset(cx, travelTop + puckR * 0.7f),
                end = Offset(cx, travelBottom - 6.dp.toPx()),
                strokeWidth = 2.2.dp.toPx(),
                cap = StrokeCap.Round,
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(dashPx, dashPx), 0f),
            )
            val arrowY = travelBottom - 2.dp.toPx()
            val arrowSpan = 6.5.dp.toPx()
            drawLine(
                color = brassLight.copy(alpha = 0.80f),
                start = Offset(cx - arrowSpan, arrowY - arrowSpan),
                end = Offset(cx, arrowY),
                strokeWidth = 2.4.dp.toPx(),
                cap = StrokeCap.Round,
            )
            drawLine(
                color = brassLight.copy(alpha = 0.80f),
                start = Offset(cx + arrowSpan, arrowY - arrowSpan),
                end = Offset(cx, arrowY),
                strokeWidth = 2.4.dp.toPx(),
                cap = StrokeCap.Round,
            )
        }

        // Graduations usinées de part et d'autre de la gorge
        val tickCount = 8
        for (i in 1 until tickCount) {
            val frac = i.toFloat() / tickCount.toFloat()
            val ty = travelTop + travelSpan * frac
            val inOpt = frac in (optMin - 0.03f)..(optMax + 0.03f)
            val tickLen = if (inOpt) 6.5.dp.toPx() else 4.dp.toPx()
            val tickColor = if (inOpt) {
                if (isInSweetSpot) sweetGlow else brassLight
            } else {
                woodDark.copy(alpha = 0.55f)
            }
            val tickStroke = if (inOpt) 2.2.dp.toPx() else 1.4.dp.toPx()
            drawLine(
                color = tickColor,
                start = Offset(cx - slotHalfW - 2.dp.toPx() - tickLen, ty),
                end = Offset(cx - slotHalfW - 2.dp.toPx(), ty),
                strokeWidth = tickStroke,
                cap = StrokeCap.Round,
            )
            drawLine(
                color = tickColor,
                start = Offset(cx + slotHalfW + 2.dp.toPx(), ty),
                end = Offset(cx + slotHalfW + 2.dp.toPx() + tickLen, ty),
                strokeWidth = tickStroke,
                cap = StrokeCap.Round,
            )
        }

        // Liseré biseauté externe de la gorge
        drawRoundRect(
            brush = Brush.verticalGradient(
                colors = listOf(woodDark.copy(alpha = 0.85f), brassLight.copy(alpha = 0.65f)),
                startY = slotTop,
                endY = slotBottom,
            ),
            topLeft = Offset(cx - slotHalfW, slotTop),
            size = Size(slotW, slotH),
            cornerRadius = CornerRadius(slotHalfW, slotHalfW),
            style = Stroke(width = 1.8.dp.toPx()),
        )

        // === Palet tactile sculpté façon jeton de pub laiton & émail émeraude (42.dp+) ===
        val activeScale = if (isPulling) 1.06f else 1.0f
        val r = puckR * activeScale
        val shadowOffset = if (isPulling) 4.5.dp.toPx() else 2.8.dp.toPx()

        // Ombre portée profonde sous le palet
        drawCircle(
            color = Color.Black.copy(alpha = if (isPulling) 0.52f else 0.40f),
            radius = r + 1.5.dp.toPx(),
            center = Offset(cx, puckY + shadowOffset),
        )

        // Halo lumineux au sweet spot ou en sur-pression
        if (isInSweetSpot || isOverflowing) {
            val haloCol = if (isOverflowing) Color(0xFFFF9E44) else sweetGlow
            drawCircle(
                color = haloCol.copy(alpha = 0.36f),
                radius = r + 4.5.dp.toPx(),
                center = Offset(cx, puckY),
            )
        }

        // Couronne extérieure en laiton tourné 3D
        val rimHighlight = if (isInSweetSpot) Color(0xFFFFF8DC) else Color(0xFFFFF0C2)
        val rimMid = if (isInSweetSpot) sweetGlow else brassLight
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(rimHighlight, rimMid, brassDark, Color(0xFF3E290F)),
                center = Offset(cx - r * 0.28f, puckY - r * 0.30f),
                radius = r * 1.45f,
            ),
            radius = r,
            center = Offset(cx, puckY),
        )

        // Crantage moleté périphérique (12 encoches fines)
        val notchInner = r * 0.82f
        val notchOuter = r * 0.95f
        val notchW = 1.3.dp.toPx()
        for (k in 0 until 12) {
            val ang = k * (Math.PI / 6.0)
            val cosA = cos(ang).toFloat()
            val sinA = sin(ang).toFloat()
            drawLine(
                color = woodDark.copy(alpha = 0.55f),
                start = Offset(cx + cosA * notchInner, puckY + sinA * notchInner),
                end = Offset(cx + cosA * notchOuter, puckY + sinA * notchOuter),
                strokeWidth = notchW,
                cap = StrokeCap.Round,
            )
        }

        // Médaillon central émaillé (vert émeraude profond -> or chaud à l'optimum -> ambre mousse au débordement)
        val coreR = r * 0.68f
        val coreColors = when {
            isOverflowing -> listOf(Color(0xFFD96B27), Color(0xFF7A280D))
            isInSweetSpot -> listOf(Color(0xFF28965A), Color(0xFF0B4625))
            else -> listOf(Color(0xFF19613B), Color(0xFF092918))
        }
        drawCircle(
            brush = Brush.radialGradient(
                colors = coreColors,
                center = Offset(cx - coreR * 0.25f, puckY - coreR * 0.25f),
                radius = coreR * 1.35f,
            ),
            radius = coreR,
            center = Offset(cx, puckY),
        )
        drawCircle(
            color = if (isInSweetSpot) sweetGlow else brassLight.copy(alpha = 0.88f),
            radius = coreR,
            center = Offset(cx, puckY),
            style = Stroke(width = 1.5.dp.toPx()),
        )

        // Double chevron doré gravé au centre du jeton (grip visuel directionnel)
        val chevW = coreR * 0.48f
        val chevH = coreR * 0.24f
        val chevCol = if (isInSweetSpot) Color(0xFFFFF6D1) else foamColor.copy(alpha = 0.92f)
        for (row in -1..0) {
            val baseY = puckY + row * (coreR * 0.34f) + coreR * 0.08f
            chevronPath.rewind()
            chevronPath.moveTo(cx - chevW, baseY - chevH * 0.5f)
            chevronPath.lineTo(cx, baseY + chevH * 0.6f)
            chevronPath.lineTo(cx + chevW, baseY - chevH * 0.5f)
            drawPath(
                path = chevronPath,
                color = chevCol,
                style = Stroke(width = 2.1.dp.toPx(), cap = StrokeCap.Round),
            )
        }
    }
}

@Composable
private fun PlatePillButton(
    text: String,
    iconRes: Int? = null,
    onClick: () -> Unit,
    enabled: Boolean,
    woodDark: Color,
    brassLight: Color,
    foamColor: Color,
) {
    val contentColor = if (enabled) foamColor else foamColor.copy(alpha = 0.4f)
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .height(46.dp)
            .clip(RoundedCornerShape(12.dp))
            .clickable(enabled = enabled, onClick = onClick),
        shape = RoundedCornerShape(12.dp),
        color = if (enabled) woodDark.copy(alpha = 0.90f) else woodDark.copy(alpha = 0.42f),
        border = BorderStroke(
            width = 1.4.dp,
            color = if (enabled) brassLight.copy(alpha = 0.92f) else brassLight.copy(alpha = 0.28f),
        ),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
        ) {
            if (iconRes != null) {
                Icon(
                    painter = painterResource(iconRes),
                    contentDescription = null,
                    tint = if (enabled) brassLight else brassLight.copy(alpha = 0.35f),
                    modifier = Modifier.size(16.dp),
                )
                Spacer(Modifier.width(5.dp))
            }
            Text(
                text = text,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = contentColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

/**
 * Verre tulipe irlandais authentique **Beenness** en perspective 3D :
 * - Parois de verre épaisses, ouverture elliptique en perspective et pied en cristal lourd.
 * - Blason Abeille doré & lettrage sérif `BEENNESS` parfaitement calibrés sur le galbe haut,
 *   placés sous les reflets spéculaires du verre pour un effet sérigraphié réaliste.
 * - Remplissage mappé sur la physique : le **maximum de l'optimum (`optMax`) correspond à la
 *   pinte 100 % pleine à ras bord**, et tout dépassement fait **mousser et couler la mousse**
 *   sur les flancs extérieurs du verre.
 */
@Composable
private fun BeennessPintMeter(
    powerProvider: () -> Float,
    optMin: Float,
    optMax: Float,
    isSweetSpotActive: Boolean,
    isOverflowing: Boolean,
    isPulling: Boolean,
    foamColor: Color,
    brassLight: Color,
    sweetGlow: Color,
    modifier: Modifier = Modifier,
) {
    val labelPaint = remember {
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
            letterSpacing = 0.07f
        }
    }
    val subLabelPaint = remember {
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            letterSpacing = 0.16f
        }
    }

    // Chemins pré-alloués et réutilisés (0 allocation GC pendant l'animation de tir)
    val outerGlassPath = remember { Path() }
    val innerChamberPath = remember { Path() }
    val foamCollarPath = remember { Path() }
    val foamCrownPath = remember { Path() }
    val overflowDripPath = remember { Path() }
    val highlightLeftPath = remember { Path() }
    val highlightRightPath = remember { Path() }
    val wingPath = remember { Path() }

    val bubblePhase = if (isPulling) {
        val transition = rememberInfiniteTransition(label = "beenness_nitrogen_cascade")
        transition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 950, easing = LinearEasing),
                repeatMode = RepeatMode.Restart,
            ),
            label = "bubble_phase",
        ).value
    } else {
        0f
    }

    Canvas(modifier = modifier) {
        val power = powerProvider().coerceIn(0f, 1f)

        // Mapping physique -> remplissage visuel :
        // - Au repos (!isPulling && power == 0) : verre de pub vide fumé prêt à être servi (fond de stout résiduel léger)
        // - 0 .. optMin : montée de la stout jusqu'au col doré (0.87)
        // - optMin .. optMax : zone optimale, la mousse couronne le verre jusqu'à 1.00 (plein à ras bord à optMax !)
        // - > optMax : pinte à 1.00 + débordement de mousse proportionnel sur les bords extérieurs
        val fillLevel: Float
        val overflow01: Float
        if (!isPulling && power < 0.01f) {
            fillLevel = 0f
            overflow01 = 0f
        } else if (power <= optMin) {
            fillLevel = (power / optMin.coerceAtLeast(0.05f)).coerceIn(0f, 1f) * 0.87f
            overflow01 = 0f
        } else if (power <= optMax) {
            val t = ((power - optMin) / (optMax - optMin).coerceAtLeast(0.03f)).coerceIn(0f, 1f)
            fillLevel = 0.87f + t * 0.13f
            overflow01 = 0f
        } else {
            fillLevel = 1.0f
            overflow01 = ((power - optMax) / (1f - optMax).coerceAtLeast(0.04f)).coerceIn(0f, 1f)
        }

        val cx = size.width * 0.50f
        val rimY = 12.dp.toPx()
        val bottomY = size.height - 6.dp.toPx()
        val glassH = (bottomY - rimY).coerceAtLeast(40f)

        val rimHalfW = size.width * 0.35f
        val bulbHalfW = size.width * 0.415f
        val waistHalfW = size.width * 0.255f
        val baseHalfW = size.width * 0.285f
        val rimEllipseRy = 3.8.dp.toPx()
        val wallPx = 2.4.dp.toPx()
        val crystalBaseH = 10.dp.toPx()
        val chamberBottomY = bottomY - crystalBaseH

        // 1. Silhouette extérieure du verre tulipe
        buildTulipPath(
            path = outerGlassPath,
            cx = cx,
            topY = rimY,
            bottomY = bottomY,
            rimHalfW = rimHalfW,
            bulbHalfW = bulbHalfW,
            waistHalfW = waistHalfW,
            baseHalfW = baseHalfW,
            bottomCurvePx = 4.dp.toPx(),
        )

        // 2. Chambre liquide intérieure (en retrait de l'épaisseur réelle de paroi + socle cristal)
        buildTulipPath(
            path = innerChamberPath,
            cx = cx,
            topY = rimY + 1.dp.toPx(),
            bottomY = chamberBottomY,
            rimHalfW = (rimHalfW - wallPx).coerceAtLeast(8f),
            bulbHalfW = (bulbHalfW - wallPx).coerceAtLeast(10f),
            waistHalfW = (waistHalfW - wallPx).coerceAtLeast(6f),
            baseHalfW = (waistHalfW - wallPx * 0.8f).coerceAtLeast(6f),
            bottomCurvePx = 2.5.dp.toPx(),
        )

        // Ombre portée elliptique du verre posé sur la plaque laiton
        drawOval(
            color = Color.Black.copy(alpha = 0.36f),
            topLeft = Offset(cx - baseHalfW * 1.18f, bottomY - 2.dp.toPx()),
            size = Size(baseHalfW * 2.36f, 7.dp.toPx()),
        )

        // Halo chaud autour du verre quand la pinte est pleine (optimum)
        if (isSweetSpotActive) {
            drawPath(
                path = outerGlassPath,
                color = sweetGlow.copy(alpha = 0.32f),
                style = Stroke(width = 5.5.dp.toPx()),
            )
        }

        // Corps en verre cristal fumé (donne de la profondeur et fait ressortir les reflets même à vide)
        drawPath(
            path = outerGlassPath,
            brush = Brush.horizontalGradient(
                colors = listOf(
                    Color(0xFF3A2D20).copy(alpha = 0.82f),
                    Color(0xFF1F1711).copy(alpha = 0.74f),
                    Color(0xFF17110C).copy(alpha = 0.78f),
                    Color(0xFF36291D).copy(alpha = 0.86f),
                ),
                startX = cx - bulbHalfW,
                endX = cx + bulbHalfW,
            ),
        )

        // Socle épais en verre massif réfractant la lumière dorée de la plaque
        clipPath(outerGlassPath) {
            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        Color(0xFF8B7352).copy(alpha = 0.46f),
                        Color(0xFFCBB082).copy(alpha = 0.34f),
                        Color(0xFF3B2D1E).copy(alpha = 0.75f),
                    ),
                    startY = chamberBottomY - 2.dp.toPx(),
                    endY = bottomY,
                ),
                topLeft = Offset(cx - bulbHalfW, chamberBottomY - 1.dp.toPx()),
                size = Size(bulbHalfW * 2f, crystalBaseH + 4.dp.toPx()),
            )
            // Ménisque lumineux du fond intérieur en cristal
            drawOval(
                color = Color.White.copy(alpha = 0.28f),
                topLeft = Offset(cx - waistHalfW + wallPx, chamberBottomY - 2.5.dp.toPx()),
                size = Size((waistHalfW - wallPx) * 2f, 4.dp.toPx()),
            )
        }

        // Lèvre arrière de l'ouverture elliptique 3D du verre (visible quand le verre n'est pas plein)
        if (fillLevel < 0.94f) {
            drawOval(
                color = Color.White.copy(alpha = 0.16f),
                topLeft = Offset(cx - rimHalfW, rimY - rimEllipseRy),
                size = Size(rimHalfW * 2f, rimEllipseRy * 2f),
                style = Stroke(width = 1.1.dp.toPx()),
            )
        }

        // === Contenu liquide intérieur : Stout azotée + Col de mousse crémeux ===
        if (fillLevel > 0.01f) {
            val chamberH = (chamberBottomY - rimY).coerceAtLeast(20f)
            val totalSurfaceY = chamberBottomY - chamberH * fillLevel
            val foamHeadH = (5.dp.toPx() + 12.dp.toPx() * fillLevel).coerceAtMost(chamberBottomY - totalSurfaceY)
            val stoutTopY = (totalSurfaceY + foamHeadH).coerceAtMost(chamberBottomY)

            clipPath(innerChamberPath) {
                // Stout irlandaise noire aux reflets acajou/rubis
                if (chamberBottomY > stoutTopY) {
                    drawRect(
                        brush = Brush.verticalGradient(
                            colors = listOf(
                                Color(0xFF54210E), // Cascade azotée rubis juste sous la mousse
                                Color(0xFF210B05),
                                Color(0xFF0A0403),
                                Color(0xFF1A0904),
                            ),
                            startY = stoutTopY,
                            endY = chamberBottomY,
                        ),
                        topLeft = Offset(0f, stoutTopY - 1.dp.toPx()),
                        size = Size(size.width, chamberBottomY - stoutTopY + 3.dp.toPx()),
                    )

                    // Cœur rubis chaud discret par transparence au centre du galbe
                    drawRect(
                        brush = Brush.horizontalGradient(
                            colors = listOf(
                                Color.Transparent,
                                Color(0xFF6E2B12).copy(alpha = 0.28f),
                                Color.Transparent,
                            ),
                            startX = cx - bulbHalfW * 0.55f,
                            endX = cx + bulbHalfW * 0.35f,
                        ),
                        topLeft = Offset(0f, stoutTopY),
                        size = Size(size.width, chamberBottomY - stoutTopY),
                    )
                }

                // Cascade de micro-bulles d'azote montantes pendant la traction
                if (isPulling && chamberBottomY - stoutTopY > 10.dp.toPx()) {
                    val span = chamberBottomY - stoutTopY - 3.dp.toPx()
                    val r1 = 1.6.dp.toPx()
                    val r2 = 1.2.dp.toPx()
                    for (b in 0 until 6) {
                        val p = (bubblePhase + b * 0.17f) % 1f
                        val xOff = ((b % 3) - 1) * (bulbHalfW * 0.34f) + (if (b % 2 == 0) -3.dp.toPx() else 3.dp.toPx())
                        drawCircle(
                            color = foamColor.copy(alpha = 0.22f + (1f - p) * 0.28f),
                            radius = if (b % 2 == 0) r1 else r2,
                            center = Offset(cx + xOff, chamberBottomY - p * span),
                        )
                    }
                }

                // Col de mousse veloutée (Proper Irish Head)
                val curveDip = 2.5.dp.toPx()
                foamCollarPath.rewind()
                foamCollarPath.moveTo(0f, stoutTopY)
                foamCollarPath.quadraticTo(cx, stoutTopY + curveDip, size.width, stoutTopY)
                foamCollarPath.lineTo(size.width, totalSurfaceY - 2.dp.toPx())
                foamCollarPath.quadraticTo(cx, totalSurfaceY - 5.dp.toPx(), 0f, totalSurfaceY - 2.dp.toPx())
                foamCollarPath.close()

                drawPath(
                    path = foamCollarPath,
                    brush = Brush.verticalGradient(
                        colors = if (isSweetSpotActive) {
                            listOf(Color(0xFFFFFEF7), Color(0xFFFFF0C2), Color(0xFFE6C885))
                        } else {
                            listOf(Color(0xFFFFFDF6), foamColor, Color(0xFFD6BE92))
                        },
                        startY = totalSurfaceY - 4.dp.toPx(),
                        endY = stoutTopY + curveDip,
                    ),
                )
            }
        }

        // === Repère de jauge « Trait de service doré » gravé sous le buvant ===
        val collarMarkY = chamberBottomY - (chamberBottomY - rimY) * 0.87f
        val markHalfW = rimHalfW * 0.72f
        drawLine(
            color = if (isSweetSpotActive) sweetGlow else brassLight.copy(alpha = 0.48f),
            start = Offset(cx - markHalfW, collarMarkY),
            end = Offset(cx - markHalfW + 6.dp.toPx(), collarMarkY),
            strokeWidth = 1.3.dp.toPx(),
            cap = StrokeCap.Round,
        )
        drawLine(
            color = if (isSweetSpotActive) sweetGlow else brassLight.copy(alpha = 0.48f),
            start = Offset(cx + markHalfW - 6.dp.toPx(), collarMarkY),
            end = Offset(cx + markHalfW, collarMarkY),
            strokeWidth = 1.3.dp.toPx(),
            cap = StrokeCap.Round,
        )

        // === Blason sérigraphié doré « Abeille + BEENNESS » sur le galbe supérieur ===
        clipPath(innerChamberPath) {
            val crestCenterY = rimY + glassH * 0.43f
            val availableTextWidth = (bulbHalfW - wallPx) * 1.54f

            // Calibrage dynamique de la taille de police pour qu'elle s'intègre toujours avec marge
            var targetTextPx = 10.5.dp.toPx()
            labelPaint.textSize = targetTextPx
            val measured = labelPaint.measureText("BEENNESS")
            if (measured > availableTextWidth && measured > 1f) {
                targetTextPx *= (availableTextWidth / measured)
                labelPaint.textSize = targetTextPx
            }

            val goldAlpha = if (fillLevel > 0.50f) 0.96f else 0.74f
            val goldColor = if (isSweetSpotActive) Color(0xFFFFF2BE) else Color(0xFFE7C36F)

            // Emblème Abeille/Ailes dorées placé proprement AU-DESSUS de la hauteur des capitales
            val capTopY = crestCenterY + labelPaint.fontMetrics.ascent
            val beeCenterY = capTopY - 5.5.dp.toPx()
            drawGoldenBeeCrest(
                wingPath = wingPath,
                cx = cx,
                cy = beeCenterY,
                scalePx = 1.dp.toPx(),
                color = goldColor.copy(alpha = goldAlpha),
            )

            // Ombre de gravure subtile sous les lettres pour rester lisible même sur mousse claire
            labelPaint.color = Color(0xFF120B06).copy(alpha = 0.65f).toArgb()
            drawContext.canvas.nativeCanvas.drawText("BEENNESS", cx, crestCenterY + 1.dp.toPx(), labelPaint)

            // Lettrage doré principal
            labelPaint.color = goldColor.copy(alpha = goldAlpha).toArgb()
            drawContext.canvas.nativeCanvas.drawText("BEENNESS", cx, crestCenterY, labelPaint)

            // Filet fin & mention micro « IRISH STOUT » sous le nom
            val ruleY = crestCenterY + 3.2.dp.toPx()
            val ruleHalfW = availableTextWidth * 0.36f
            drawLine(
                color = goldColor.copy(alpha = goldAlpha * 0.72f),
                start = Offset(cx - ruleHalfW, ruleY),
                end = Offset(cx + ruleHalfW, ruleY),
                strokeWidth = 0.9.dp.toPx(),
                cap = StrokeCap.Round,
            )
            subLabelPaint.textSize = (targetTextPx * 0.42f).coerceAtLeast(4.5.dp.toPx())
            subLabelPaint.color = goldColor.copy(alpha = goldAlpha * 0.80f).toArgb()
            drawContext.canvas.nativeCanvas.drawText(
                "IRISH STOUT",
                cx,
                ruleY + subLabelPaint.textSize + 1.5.dp.toPx(),
                subLabelPaint,
            )
        }

        // === Dôme de mousse à ras bord (optimum) & Coulures extérieures en cas de dépassement ===
        if (fillLevel >= 0.90f) {
            val crownProgress = ((fillLevel - 0.90f) / 0.10f).coerceIn(0f, 1f)
            val domeLiftPx = (1.5.dp.toPx() + 3.8.dp.toPx() * crownProgress) + overflow01 * 2.2.dp.toPx()
            val mouthHalfW = rimHalfW - wallPx * 0.4f

            foamCrownPath.rewind()
            foamCrownPath.moveTo(cx - mouthHalfW, rimY + 0.5.dp.toPx())
            foamCrownPath.cubicTo(
                cx - mouthHalfW * 0.55f, rimY - domeLiftPx * 1.25f,
                cx + mouthHalfW * 0.55f, rimY - domeLiftPx * 1.25f,
                cx + mouthHalfW, rimY + 0.5.dp.toPx(),
            )
            foamCrownPath.quadraticTo(cx, rimY + rimEllipseRy * 0.95f, cx - mouthHalfW, rimY + 0.5.dp.toPx())
            foamCrownPath.close()

            drawPath(
                path = foamCrownPath,
                brush = Brush.verticalGradient(
                    colors = listOf(
                        Color(0xFFFFFFFF),
                        Color(0xFFFFF6E0),
                        Color(0xFFE5CCA0),
                    ),
                    startY = rimY - domeLiftPx,
                    endY = rimY + rimEllipseRy,
                ),
            )
        }

        // Coulures organiques de mousse sur les bords extérieurs du verre quand on dépasse l'optimum !
        if (overflow01 > 0.01f) {
            drawFoamOverflowDrips(
                path = overflowDripPath,
                cx = cx,
                rimY = rimY,
                rimHalfW = rimHalfW,
                bulbHalfW = bulbHalfW,
                glassH = glassH,
                overflow01 = overflow01,
                foamColor = foamColor,
            )
        }

        // === Reflets spéculaires verriers courbés (dessinés AU-DESSUS du liquide et du blason !) ===
        highlightLeftPath.rewind()
        highlightLeftPath.moveTo(cx - rimHalfW * 0.76f, rimY + 6.dp.toPx())
        highlightLeftPath.cubicTo(
            cx - bulbHalfW * 0.80f, rimY + glassH * 0.24f,
            cx - bulbHalfW * 0.72f, rimY + glassH * 0.50f,
            cx - waistHalfW * 0.72f, rimY + glassH * 0.78f,
        )
        drawPath(
            path = highlightLeftPath,
            brush = Brush.verticalGradient(
                colors = listOf(
                    Color.White.copy(alpha = 0.34f),
                    Color.White.copy(alpha = 0.16f),
                    Color.Transparent,
                ),
                startY = rimY + 4.dp.toPx(),
                endY = rimY + glassH * 0.80f,
            ),
            style = Stroke(width = 3.0.dp.toPx(), cap = StrokeCap.Round),
        )

        highlightRightPath.rewind()
        highlightRightPath.moveTo(cx + rimHalfW * 0.80f, rimY + 8.dp.toPx())
        highlightRightPath.cubicTo(
            cx + bulbHalfW * 0.83f, rimY + glassH * 0.26f,
            cx + bulbHalfW * 0.76f, rimY + glassH * 0.48f,
            cx + waistHalfW * 0.76f, rimY + glassH * 0.70f,
        )
        drawPath(
            path = highlightRightPath,
            color = Color.White.copy(alpha = 0.14f),
            style = Stroke(width = 1.4.dp.toPx(), cap = StrokeCap.Round),
        )

        // Contour extérieur en cristal & lèvre elliptique avant du buvant
        val rimStrokeColor = when {
            isOverflowing -> Color(0xFFFFB25C)
            isSweetSpotActive -> sweetGlow
            else -> Color.White.copy(alpha = 0.48f)
        }
        drawPath(
            path = outerGlassPath,
            color = rimStrokeColor,
            style = Stroke(width = if (isSweetSpotActive) 2.2.dp.toPx() else 1.5.dp.toPx()),
        )
        drawArc(
            color = Color.White.copy(alpha = if (fillLevel >= 0.95f) 0.55f else 0.38f),
            startAngle = 8f,
            sweepAngle = 164f,
            useCenter = false,
            topLeft = Offset(cx - rimHalfW, rimY - rimEllipseRy),
            size = Size(rimHalfW * 2f, rimEllipseRy * 2f),
            style = Stroke(width = 1.4.dp.toPx(), cap = StrokeCap.Round),
        )
    }
}

private fun buildTulipPath(
    path: Path,
    cx: Float,
    topY: Float,
    bottomY: Float,
    rimHalfW: Float,
    bulbHalfW: Float,
    waistHalfW: Float,
    baseHalfW: Float,
    bottomCurvePx: Float,
) {
    val h = bottomY - topY
    path.rewind()
    path.moveTo(cx - rimHalfW, topY)
    path.quadraticTo(cx, topY + bottomCurvePx * 0.45f, cx + rimHalfW, topY)
    // Galbe tulipe supérieur droit -> taille cintrée
    path.cubicTo(
        cx + bulbHalfW, topY + h * 0.20f,
        cx + bulbHalfW * 0.95f, topY + h * 0.46f,
        cx + waistHalfW, topY + h * 0.74f,
    )
    // Évasement doux vers l'assise lourde en cristal
    path.cubicTo(
        cx + waistHalfW * 0.96f, topY + h * 0.88f,
        cx + baseHalfW, bottomY - bottomCurvePx * 0.5f,
        cx + baseHalfW, bottomY - bottomCurvePx * 0.5f,
    )
    path.quadraticTo(cx, bottomY + bottomCurvePx, cx - baseHalfW, bottomY - bottomCurvePx * 0.5f)
    // Remontée flanc gauche symétrique
    path.cubicTo(
        cx - baseHalfW, bottomY - bottomCurvePx * 0.5f,
        cx - waistHalfW * 0.96f, topY + h * 0.88f,
        cx - waistHalfW, topY + h * 0.74f,
    )
    path.cubicTo(
        cx - bulbHalfW * 0.95f, topY + h * 0.46f,
        cx - bulbHalfW, topY + h * 0.20f,
        cx - rimHalfW, topY,
    )
    path.close()
}

private fun DrawScope.drawGoldenBeeCrest(
    wingPath: Path,
    cx: Float,
    cy: Float,
    scalePx: Float,
    color: Color,
) {
    // Aile gauche déployée
    wingPath.rewind()
    wingPath.moveTo(cx - 1.0f * scalePx, cy)
    wingPath.cubicTo(
        cx - 4.5f * scalePx, cy - 4.2f * scalePx,
        cx - 8.2f * scalePx, cy - 2.2f * scalePx,
        cx - 7.0f * scalePx, cy + 0.6f * scalePx,
    )
    wingPath.quadraticTo(cx - 4.2f * scalePx, cy + 2.0f * scalePx, cx - 1.0f * scalePx, cy + 0.6f * scalePx)
    wingPath.close()
    drawPath(path = wingPath, color = color)

    // Aile droite déployée
    wingPath.rewind()
    wingPath.moveTo(cx + 1.0f * scalePx, cy)
    wingPath.cubicTo(
        cx + 4.5f * scalePx, cy - 4.2f * scalePx,
        cx + 8.2f * scalePx, cy - 2.2f * scalePx,
        cx + 7.0f * scalePx, cy + 0.6f * scalePx,
    )
    wingPath.quadraticTo(cx + 4.2f * scalePx, cy + 2.0f * scalePx, cx + 1.0f * scalePx, cy + 0.6f * scalePx)
    wingPath.close()
    drawPath(path = wingPath, color = color)

    // Tête & abdomen d'abeille stylisés en goutte d'or
    drawCircle(
        color = color,
        radius = 1.3f * scalePx,
        center = Offset(cx, cy - 2.1f * scalePx),
    )
    drawOval(
        color = color,
        topLeft = Offset(cx - 1.8f * scalePx, cy - 0.8f * scalePx),
        size = Size(3.6f * scalePx, 4.6f * scalePx),
    )
}

private fun DrawScope.drawFoamOverflowDrips(
    path: Path,
    cx: Float,
    rimY: Float,
    rimHalfW: Float,
    bulbHalfW: Float,
    glassH: Float,
    overflow01: Float,
    foamColor: Color,
) {
    val leftEdgeX = cx - rimHalfW
    val rightEdgeX = cx + rimHalfW
    val swellOut = (bulbHalfW - rimHalfW) * 0.72f

    // Coulure principale flanc gauche (épouse le bombé extérieur du verre)
    val leftLen = 5.dp.toPx() + 30.dp.toPx() * overflow01
    val leftW = 4.2.dp.toPx() + 2.4.dp.toPx() * overflow01
    val leftDropX = leftEdgeX - swellOut * (leftLen / (glassH * 0.28f)).coerceIn(0f, 1f)

    path.rewind()
    path.moveTo(leftEdgeX + leftW * 0.65f, rimY - 1.dp.toPx())
    path.quadraticTo(leftEdgeX - leftW * 0.55f, rimY + leftLen * 0.35f, leftDropX - leftW * 0.38f, rimY + leftLen)
    path.cubicTo(
        leftDropX - leftW * 0.38f, rimY + leftLen + leftW * 0.75f,
        leftDropX + leftW * 0.62f, rimY + leftLen + leftW * 0.75f,
        leftDropX + leftW * 0.58f, rimY + leftLen * 0.92f,
    )
    path.quadraticTo(leftEdgeX + leftW * 0.35f, rimY + leftLen * 0.40f, leftEdgeX + leftW * 1.15f, rimY + 1.dp.toPx())
    path.close()

    // Ombre douce sous la goutte de mousse + corps crème brillant
    drawCircle(
        color = Color.Black.copy(alpha = 0.25f),
        radius = leftW * 0.52f,
        center = Offset(leftDropX + 0.1f * leftW, rimY + leftLen + 2.dp.toPx()),
    )
    drawPath(
        path = path,
        brush = Brush.verticalGradient(
            colors = listOf(Color.White, Color(0xFFFFF6E2), foamColor),
            startY = rimY - 2.dp.toPx(),
            endY = rimY + leftLen + leftW,
        ),
    )

    // Coulure généreuse flanc droit + petite perle secondaire
    val rightLen = 7.dp.toPx() + 36.dp.toPx() * overflow01
    val rightW = 4.6.dp.toPx() + 2.8.dp.toPx() * overflow01
    val rightDropX = rightEdgeX + swellOut * (rightLen / (glassH * 0.28f)).coerceIn(0f, 1f)

    path.rewind()
    path.moveTo(rightEdgeX - rightW * 1.15f, rimY + 1.dp.toPx())
    path.quadraticTo(rightEdgeX - rightW * 0.25f, rimY + rightLen * 0.38f, rightDropX - rightW * 0.52f, rimY + rightLen * 0.92f)
    path.cubicTo(
        rightDropX - rightW * 0.55f, rimY + rightLen + rightW * 0.78f,
        rightDropX + rightW * 0.45f, rimY + rightLen + rightW * 0.78f,
        rightDropX + rightW * 0.42f, rimY + rightLen,
    )
    path.quadraticTo(rightEdgeX + rightW * 0.55f, rimY + rightLen * 0.35f, rightEdgeX - rightW * 0.55f, rimY - 1.dp.toPx())
    path.close()

    drawCircle(
        color = Color.Black.copy(alpha = 0.25f),
        radius = rightW * 0.52f,
        center = Offset(rightDropX - 0.05f * rightW, rimY + rightLen + 2.dp.toPx()),
    )
    drawPath(
        path = path,
        brush = Brush.verticalGradient(
            colors = listOf(Color.White, Color(0xFFFFF6E2), foamColor),
            startY = rimY - 2.dp.toPx(),
            endY = rimY + rightLen + rightW,
        ),
    )

    // Bourrelet mousseux débordant sur l'avant de la lèvre lorsque le dépassement s'accentue
    if (overflow01 > 0.25f) {
        val midDrip = 3.dp.toPx() + 13.dp.toPx() * ((overflow01 - 0.25f) / 0.75f)
        drawOval(
            color = Color(0xFFFFF9EA),
            topLeft = Offset(rightEdgeX - rightW * 1.85f, rimY + 0.5.dp.toPx()),
            size = Size(rightW * 0.95f, midDrip),
        )
    }
}
