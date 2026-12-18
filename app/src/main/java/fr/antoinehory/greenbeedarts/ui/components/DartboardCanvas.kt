package fr.antoinehory.greenbeedarts.ui.components

import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.drag
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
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
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.core.content.res.ResourcesCompat
import fr.antoinehory.greenbeedarts.R
import fr.antoinehory.greenbeedarts.domain.board.DartSegment
import fr.antoinehory.greenbeedarts.domain.board.DartboardGeometry
import fr.antoinehory.greenbeedarts.domain.board.RingType
import fr.antoinehory.greenbeedarts.domain.cosmetics.BoardSkinSpec
import fr.antoinehory.greenbeedarts.domain.cosmetics.DartSkinSpec
import fr.antoinehory.greenbeedarts.domain.physics.FlightPoint
import fr.antoinehory.greenbeedarts.domain.physics.PlantedDart
import fr.antoinehory.greenbeedarts.domain.rules.TargetSpecKind
import fr.antoinehory.greenbeedarts.domain.rules.VariantTargetSpec
import fr.antoinehory.greenbeedarts.ui.theme.LocalCosmeticLoadout
import fr.antoinehory.greenbeedarts.ui.theme.PubTextures
import fr.antoinehory.greenbeedarts.ui.theme.toComposeColor
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * Données de vol actif pour l'animation 2.5D de la fléchette en cours.
 */
data class FlyingDartState(
    val point: FlightPoint,
    val angleOffsetRad: Float,
    val isBouncingOut: Boolean = false,
    val bounceDropProgress: Float = 0f,
)

/**
 * Chemins réutilisables pré-alloués pour dessiner les fléchettes 2.5D sans aucune allocation GC par frame.
 */
private class DartReusablePaths {
    val shadow = Path()
    val steelTip = Path()
    val barrel = Path()
    val shaft = Path()
    val wingUpper = Path()
    val wingLower = Path()
    val dorsalFin = Path()
}

/**
 * Cible WDF/PDC haute précision 100 % Compose Canvas :
 * - Dessin statique mis en cache via [drawWithCache] (0 allocation par frame).
 * - Zoom caméra GPU fluide (`×1.90`) centré sur la zone visée pendant l'armement du tir en Mode Virtuel.
 * - Mire de précision double-contraste réactive (retour visuel direct de la jauge *Beenness* sur le réticule).
 * - Fléchettes plantées en perspective 2.5D sculptée (fût torpille cylindrique + empennage cruciforme 4 ailettes).
 * - Mode Compteur : tap rapide OU appui long (>= 220 ms) affichant une **loupe ×3.8 cerclée laiton**
 *   avec réticule haute visibilité et badge accroché à la lunette.
 */
@Composable
fun DartboardCanvas(
    plantedDarts: List<PlantedDart>,
    modifier: Modifier = Modifier,
    aimX: Float = 0f,
    aimY: Float = 0f,
    showAimReticle: Boolean = false,
    reticleSpreadRadius: Float = 0f,
    isPullingAim: Boolean = false,
    pullPower01: Float = 0f,
    isPullInSweetSpot: Boolean = false,
    isPullOverflowing: Boolean = false,
    reduceAnimations: Boolean = false,
    checkoutHintSegment: DartSegment? = null,
    recommendedTargets: List<VariantTargetSpec> = emptyList(),
    flyingDart: FlyingDartState? = null,
    isScorerInteractive: Boolean = false,
    isTouchAimInteractive: Boolean = false,
    onScorerSegmentSelected: ((DartSegment, Float, Float) -> Unit)? = null,
    onTouchAimChanged: ((Float, Float) -> Unit)? = null,
) {
    val loadout = LocalCosmeticLoadout.current
    val boardSkin = loadout.boardSkin
    val dartSkin = loadout.dartSkin
    val ambience = loadout.pubAmbience
    val density = LocalDensity.current

    // État local de la loupe (uniquement actif pendant un appui long en Mode Compteur)
    var loupeActive by remember { mutableStateOf(false) }
    var loupeTouchPos by remember { mutableStateOf(Offset.Zero) }
    var loupeNormX by remember { mutableFloatStateOf(0f) }
    var loupeNormY by remember { mutableFloatStateOf(0f) }
    var loupeSegment by remember { mutableStateOf<DartSegment?>(null) }
    var canvasWidthPx by remember { mutableFloatStateOf(0f) }
    var canvasHeightPx by remember { mutableFloatStateOf(0f) }

    val currentOnScorerSelect by rememberUpdatedState(onScorerSegmentSelected)
    val currentOnTouchAim by rememberUpdatedState(onTouchAimChanged)

    val loupeOffsetYPx = with(density) { 124.dp.toPx() }
    val loupeRadiusPx = with(density) { 74.dp.toPx() }
    val dartPaths = remember { DartReusablePaths() }
    val loupeClipPath = remember { Path() }

    // Zoom de focus fluide lors de l'armement de la fléchette en Mode Virtuel (×1.90)
    val targetCameraZoom = if (isPullingAim && !isScorerInteractive && !reduceAnimations) 1.90f else 1.0f
    val cameraZoom by animateFloatAsState(
        targetValue = targetCameraZoom,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = if (isPullingAim) Spring.StiffnessMediumLow else Spring.StiffnessMedium,
        ),
        label = "virtual_aim_zoom",
    )

    val pointerModifier = when {
        isScorerInteractive -> Modifier.pointerInput(Unit) {
            awaitEachGesture {
                val down = awaitFirstDown(requireUnconsumed = false)
                val boardCenter = Offset(size.width / 2f, size.height / 2f)
                val boardRadius = (min(size.width, size.height) / 2f) / DartboardGeometry.OUTER_RIM_RADIUS

                fun normOf(pos: Offset): Pair<Float, Float> =
                    ((pos.x - boardCenter.x) / boardRadius) to ((pos.y - boardCenter.y) / boardRadius)

                val longPressEvent = withTimeoutOrNull(220L) {
                    var resultPos: Offset? = null
                    while (true) {
                        val event = awaitPointerEvent()
                        val change = event.changes.firstOrNull { it.id == down.id } ?: break
                        if (!change.pressed) {
                            resultPos = change.position
                            change.consume()
                            break
                        }
                    }
                    resultPos
                }

                if (longPressEvent != null) {
                    val (nx, ny) = normOf(longPressEvent)
                    val seg = DartboardGeometry.resolveSegment(nx, ny)
                    currentOnScorerSelect?.invoke(seg, nx, ny)
                } else {
                    var currentPos = down.position
                    val (startNx, startNy) = normOf(currentPos)
                    loupeActive = true
                    loupeTouchPos = currentPos
                    loupeNormX = startNx
                    loupeNormY = startNy
                    loupeSegment = DartboardGeometry.resolveSegment(startNx, startNy)

                    var canceledOutside = false
                    while (true) {
                        val event = awaitPointerEvent()
                        val change = event.changes.firstOrNull { it.id == down.id } ?: break
                        currentPos = change.position
                        change.consume()
                        val (nx, ny) = normOf(currentPos)
                        val outside = currentPos.x < -40f || currentPos.x > size.width + 40f ||
                            currentPos.y < -40f || currentPos.y > size.height + 40f
                        canceledOutside = outside
                        loupeTouchPos = currentPos
                        loupeNormX = nx
                        loupeNormY = ny
                        loupeSegment = if (outside) null else DartboardGeometry.resolveSegment(nx, ny)
                        if (!change.pressed) break
                    }

                    val finalSeg = loupeSegment
                    loupeActive = false
                    loupeSegment = null
                    if (!canceledOutside && finalSeg != null) {
                        currentOnScorerSelect?.invoke(finalSeg, loupeNormX, loupeNormY)
                    }
                }
            }
        }

        isTouchAimInteractive -> Modifier.pointerInput(Unit) {
            awaitEachGesture {
                val down = awaitFirstDown(requireUnconsumed = false)
                val boardCenter = Offset(size.width / 2f, size.height / 2f)
                val boardRadius = (min(size.width, size.height) / 2f) / DartboardGeometry.OUTER_RIM_RADIUS
                val nx0 = ((down.position.x - boardCenter.x) / boardRadius).coerceIn(-1.12f, 1.12f)
                val ny0 = ((down.position.y - boardCenter.y) / boardRadius).coerceIn(-1.12f, 1.12f)
                currentOnTouchAim?.invoke(nx0, ny0)
                down.consume()

                drag(down.id) { change ->
                    val dx = change.positionChange()
                    if (dx != Offset.Zero) {
                        val nx = ((change.position.x - boardCenter.x) / boardRadius).coerceIn(-1.12f, 1.12f)
                        val ny = ((change.position.y - boardCenter.y) / boardRadius).coerceIn(-1.12f, 1.12f)
                        currentOnTouchAim?.invoke(nx, ny)
                        change.consume()
                    }
                }
            }
        }

        else -> Modifier
    }

    val numberTextColor = boardSkin.numberTextHex.toComposeColor().toArgb()
    val wireColor = boardSkin.wireHex.toComposeColor()
    val hintColor = boardSkin.checkoutHintHex.toComposeColor()
    val brassLight = ambience.brassLightHex.toComposeColor()
    val brassDark = ambience.brassDarkHex.toComposeColor()
    val emerald = ambience.emeraldBannerHex.toComposeColor()
    val sweetGlow = ambience.sweetSpotGlowHex.toComposeColor()
    val alertRed = ambience.crimsonAlertHex.toComposeColor()
    val dashedEffect = remember(density) {
        val onPx = with(density) { 4.dp.toPx() }
        val offPx = with(density) { 3.5.dp.toPx() }
        PathEffect.dashPathEffect(floatArrayOf(onPx, offPx), 0f)
    }
    val context = LocalContext.current
    val numberTypeface = remember(context) {
        ResourcesCompat.getFont(context, R.font.cinzel_variable)
            ?.let { Typeface.create(it, Typeface.BOLD) }
            ?: Typeface.create(Typeface.SERIF, Typeface.BOLD)
    }
    val sisalBrush = remember {
        ShaderBrush(ImageShader(PubTextures.sisalGrain(), TileMode.Repeated, TileMode.Repeated))
    }
    val loupeNumberPaint = remember(numberTextColor, numberTypeface) {
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = numberTextColor
            textAlign = Paint.Align.CENTER
            typeface = numberTypeface
        }
    }

    Box(
        modifier = modifier
            .clipToBounds()
            .onSizeChanged {
                canvasWidthPx = it.width.toFloat()
                canvasHeightPx = it.height.toFloat()
            }
            .then(pointerModifier),
    ) {
        // Conteneur zoomé par GPU pendant l'armement du tir virtuel (0 ré-allocation du cache statique)
        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    val z = cameraZoom
                    val minDim = min(size.width, size.height)
                    val bRadius = (minDim / 2f) / DartboardGeometry.OUTER_RIM_RADIUS
                    val zoomProgress = ((z - 1f) / 0.90f).coerceIn(0f, 1f)
                    val clampedAimX = aimX.coerceIn(-1.05f, 1.05f)
                    val clampedAimY = aimY.coerceIn(-1.05f, 1.05f)
                    scaleX = z
                    scaleY = z
                    // Suit la visée en douceur tout en gardant le bord extérieur et les chiffres dans le cadre
                    translationX = -clampedAimX * bRadius * (z - 1f) * 1.08f * zoomProgress
                    translationY = -clampedAimY * bRadius * (z - 1f) * 1.08f * zoomProgress
                },
        ) {
            // 1. Couche statique mise en cache (cible WDF/PDC complète)
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .drawWithCache {
                        val center = Offset(size.width / 2f, size.height / 2f)
                        val boardRadius = (min(size.width, size.height) / 2f) / DartboardGeometry.OUTER_RIM_RADIUS
                        val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                            color = numberTextColor
                            textAlign = Paint.Align.CENTER
                            typeface = numberTypeface
                            textSize = boardRadius * 0.142f
                        }
                        onDrawBehind {
                            drawFullDartboard(
                                center = center,
                                boardRadius = boardRadius,
                                skin = boardSkin,
                                wireColor = wireColor,
                                numberPaint = textPaint,
                                sisalBrush = sisalBrush,
                            )
                        }
                    },
            )

            // 2. Couche dynamique (halos, fléchettes 2.5D, mire de précision haute visibilité)
            Canvas(modifier = Modifier.fillMaxSize()) {
                val center = Offset(size.width / 2f, size.height / 2f)
                val boardRadius = (min(size.width, size.height) / 2f) / DartboardGeometry.OUTER_RIM_RADIUS

                if (checkoutHintSegment != null && checkoutHintSegment.ring != RingType.MISS) {
                    drawSegmentHighlight(
                        center = center,
                        boardRadius = boardRadius,
                        segment = checkoutHintSegment,
                        color = hintColor,
                    )
                }

                if (recommendedTargets.isNotEmpty()) {
                    val targetHaloColor = emerald.copy(alpha = 0.85f)
                    for (i in recommendedTargets.indices) {
                        drawTargetSpecHighlight(
                            center = center,
                            boardRadius = boardRadius,
                            spec = recommendedTargets[i],
                            color = targetHaloColor,
                            rimColor = brassLight,
                        )
                    }
                }

                // Fléchettes déjà plantées (perspective 2.5D réaliste)
                for (i in plantedDarts.indices) {
                    val dart = plantedDarts[i]
                    if (dart.isBouncedOut) continue
                    val tip = Offset(center.x + dart.x * boardRadius, center.y + dart.y * boardRadius)
                    drawDart25D(
                        paths = dartPaths,
                        tip = tip,
                        boardCenter = center,
                        scaleFactor = 1.0f,
                        boardRadius = boardRadius,
                        angleOffsetRad = dart.angleOffsetRad,
                        dartSkin = dartSkin,
                        shadowAlpha = 0.48f,
                        flightLift = 0f,
                    )
                }

                // Fléchette en vol ou en rebond
                if (flyingDart != null) {
                    val p = flyingDart.point
                    val pos = Offset(center.x + p.x * boardRadius, center.y + p.y * boardRadius)
                    val dropY = if (flyingDart.isBouncingOut) {
                        flyingDart.bounceDropProgress * flyingDart.bounceDropProgress * boardRadius * 1.4f
                    } else {
                        0f
                    }
                    val spin = if (flyingDart.isBouncingOut) flyingDart.bounceDropProgress * 3.8f else 0f
                    val lift = (1f - p.progress) * boardRadius * 0.25f
                    drawDart25D(
                        paths = dartPaths,
                        tip = Offset(pos.x, pos.y + dropY),
                        boardCenter = center,
                        scaleFactor = p.depthScale,
                        boardRadius = boardRadius,
                        angleOffsetRad = flyingDart.angleOffsetRad + spin,
                        dartSkin = dartSkin,
                        shadowAlpha = 0.18f + p.progress * 0.28f,
                        flightLift = lift,
                    )
                }

                // Mire de visée haute visibilité double-contraste (Mode Virtuel)
                if (showAimReticle) {
                    val aimPos = Offset(center.x + aimX * boardRadius, center.y + aimY * boardRadius)
                    drawHighContrastAimReticle(
                        aimPos = aimPos,
                        boardRadius = boardRadius,
                        cameraZoom = cameraZoom,
                        reticleSpreadRadius = reticleSpreadRadius,
                        isPulling = isPullingAim,
                        pullPower01 = pullPower01,
                        isInSweetSpot = isPullInSweetSpot,
                        isOverflowing = isPullOverflowing,
                        brassLight = brassLight,
                        sweetGlow = sweetGlow,
                        dashedEffect = dashedEffect,
                    )
                }
            }
        }

        // 3. Surcouche Loupe de précision cerclée laiton (×3.8) en Mode Compteur (non affectée par cameraZoom)
        if (loupeActive) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val boardRadius = (min(size.width, size.height) / 2f) / DartboardGeometry.OUTER_RIM_RADIUS
                val marginPx = 10.dp.toPx()
                val rawLoupeCenter = Offset(
                    x = loupeTouchPos.x.coerceIn(loupeRadiusPx + marginPx, size.width - loupeRadiusPx - marginPx),
                    y = (loupeTouchPos.y - loupeOffsetYPx).coerceAtLeast(loupeRadiusPx + 34.dp.toPx()),
                )

                loupeClipPath.rewind()
                loupeClipPath.addOval(
                    Rect(
                        left = rawLoupeCenter.x - loupeRadiusPx,
                        top = rawLoupeCenter.y - loupeRadiusPx,
                        right = rawLoupeCenter.x + loupeRadiusPx,
                        bottom = rawLoupeCenter.y + loupeRadiusPx,
                    ),
                )

                // Ombre portée profonde sous la loupe
                drawCircle(
                    color = Color.Black.copy(alpha = 0.62f),
                    radius = loupeRadiusPx + 5.dp.toPx(),
                    center = rawLoupeCenter + Offset(0f, 4.dp.toPx()),
                )

                clipPath(loupeClipPath) {
                    drawRect(color = Color(0xFF0E110E), topLeft = Offset.Zero, size = size)
                    val zoom = 3.8f
                    loupeNumberPaint.textSize = boardRadius * 0.142f

                    translate(
                        left = rawLoupeCenter.x - loupeNormX * boardRadius * zoom,
                        top = rawLoupeCenter.y - loupeNormY * boardRadius * zoom,
                    ) {
                        scale(scaleX = zoom, scaleY = zoom, pivot = Offset.Zero) {
                            drawFullDartboard(
                                center = Offset.Zero,
                                boardRadius = boardRadius,
                                skin = boardSkin,
                                wireColor = wireColor,
                                numberPaint = loupeNumberPaint,
                                sisalBrush = sisalBrush,
                            )
                            val seg = loupeSegment
                            if (seg != null && seg.ring != RingType.MISS) {
                                drawSegmentHighlight(
                                    center = Offset.Zero,
                                    boardRadius = boardRadius,
                                    segment = seg,
                                    color = sweetGlow,
                                )
                            }
                            for (i in plantedDarts.indices) {
                                val dart = plantedDarts[i]
                                if (dart.isBouncedOut) continue
                                drawDart25D(
                                    paths = dartPaths,
                                    tip = Offset(dart.x * boardRadius, dart.y * boardRadius),
                                    boardCenter = Offset.Zero,
                                    scaleFactor = 0.85f,
                                    boardRadius = boardRadius,
                                    angleOffsetRad = dart.angleOffsetRad,
                                    dartSkin = dartSkin,
                                    shadowAlpha = 0.40f,
                                    flightLift = 0f,
                                )
                            }
                        }
                    }

                    // Mire optique de loupe double-contraste (parfaitement visible sur sisal noir, crème ou rouge)
                    val gapR = 9.dp.toPx()
                    val backStroke = 3.4.dp.toPx()
                    val frontStroke = 1.8.dp.toPx()
                    val darkBack = Color.Black.copy(alpha = 0.78f)
                    val brightCross = Color(0xFFFFF6D6)

                    // Bras gauche, droit, haut, bas avec halo sombre + cœur ivoire-or
                    drawLine(darkBack, Offset(rawLoupeCenter.x - loupeRadiusPx, rawLoupeCenter.y), Offset(rawLoupeCenter.x - gapR, rawLoupeCenter.y), backStroke)
                    drawLine(darkBack, Offset(rawLoupeCenter.x + gapR, rawLoupeCenter.y), Offset(rawLoupeCenter.x + loupeRadiusPx, rawLoupeCenter.y), backStroke)
                    drawLine(darkBack, Offset(rawLoupeCenter.x, rawLoupeCenter.y - loupeRadiusPx), Offset(rawLoupeCenter.x, rawLoupeCenter.y - gapR), backStroke)
                    drawLine(darkBack, Offset(rawLoupeCenter.x, rawLoupeCenter.y + gapR), Offset(rawLoupeCenter.x, rawLoupeCenter.y + loupeRadiusPx), backStroke)

                    drawLine(brightCross, Offset(rawLoupeCenter.x - loupeRadiusPx, rawLoupeCenter.y), Offset(rawLoupeCenter.x - gapR, rawLoupeCenter.y), frontStroke)
                    drawLine(brightCross, Offset(rawLoupeCenter.x + gapR, rawLoupeCenter.y), Offset(rawLoupeCenter.x + loupeRadiusPx, rawLoupeCenter.y), frontStroke)
                    drawLine(brightCross, Offset(rawLoupeCenter.x, rawLoupeCenter.y - loupeRadiusPx), Offset(rawLoupeCenter.x, rawLoupeCenter.y - gapR), frontStroke)
                    drawLine(brightCross, Offset(rawLoupeCenter.x, rawLoupeCenter.y + gapR), Offset(rawLoupeCenter.x, rawLoupeCenter.y + loupeRadiusPx), frontStroke)

                    // Anneau central & point rouge/ivoire haute précision
                    drawCircle(darkBack, radius = gapR, center = rawLoupeCenter, style = Stroke(width = 3.2.dp.toPx()))
                    drawCircle(sweetGlow, radius = gapR, center = rawLoupeCenter, style = Stroke(width = 1.6.dp.toPx()))
                    drawCircle(darkBack, radius = 3.4.dp.toPx(), center = rawLoupeCenter)
                    drawCircle(alertRed, radius = 2.3.dp.toPx(), center = rawLoupeCenter)
                    drawCircle(Color.White, radius = 0.9.dp.toPx(), center = rawLoupeCenter)

                    // Reflet verrier courbé de la lentille ×3.8
                    drawArc(
                        brush = Brush.linearGradient(
                            colors = listOf(Color.White.copy(alpha = 0.28f), Color.Transparent),
                            start = rawLoupeCenter - Offset(loupeRadiusPx * 0.7f, loupeRadiusPx * 0.8f),
                            end = rawLoupeCenter,
                        ),
                        startAngle = 200f,
                        sweepAngle = 82f,
                        useCenter = false,
                        topLeft = rawLoupeCenter - Offset(loupeRadiusPx * 0.84f, loupeRadiusPx * 0.84f),
                        size = Size(loupeRadiusPx * 1.68f, loupeRadiusPx * 1.68f),
                        style = Stroke(width = 5.dp.toPx(), cap = StrokeCap.Round),
                    )
                }

                // Double lunette en laiton biseautée
                drawCircle(
                    brush = Brush.linearGradient(
                        colors = listOf(brassLight, brassDark, brassLight),
                        start = rawLoupeCenter - Offset(loupeRadiusPx, loupeRadiusPx),
                        end = rawLoupeCenter + Offset(loupeRadiusPx, loupeRadiusPx),
                    ),
                    radius = loupeRadiusPx,
                    center = rawLoupeCenter,
                    style = Stroke(width = 5.dp.toPx()),
                )
                drawCircle(
                    color = Color(0xFFFFF3CC).copy(alpha = 0.78f),
                    radius = loupeRadiusPx - 2.6.dp.toPx(),
                    center = rawLoupeCenter,
                    style = Stroke(width = 1.1.dp.toPx()),
                )
            }

            // Badge pilule temps réel directement fixé sur la couronne haute de la loupe
            val seg = loupeSegment
            val marginPx = with(density) { 10.dp.toPx() }
            val minCenterY = loupeRadiusPx + with(density) { 34.dp.toPx() }
            val clampedX = if (canvasWidthPx > 0f) {
                loupeTouchPos.x.coerceIn(loupeRadiusPx + marginPx, canvasWidthPx - loupeRadiusPx - marginPx)
            } else {
                loupeTouchPos.x
            }
            val clampedY = (loupeTouchPos.y - loupeOffsetYPx).coerceAtLeast(minCenterY)
            val pillHeightPx = with(density) { 28.dp.toPx() }
            val badgeCenterXOffset = if (canvasWidthPx > 0f) (clampedX - canvasWidthPx / 2f).roundToInt() else 0
            val badgeTopY = (clampedY - loupeRadiusPx - pillHeightPx - with(density) { 4.dp.toPx() })
                .coerceAtLeast(with(density) { 2.dp.toPx() })
                .roundToInt()

            Surface(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .offset { IntOffset(badgeCenterXOffset, badgeTopY) },
                shape = RoundedCornerShape(999.dp),
                color = ambience.chalkboardBgHex.toComposeColor().copy(alpha = 0.96f),
                border = androidx.compose.foundation.BorderStroke(
                    width = 1.5.dp,
                    color = brassLight,
                ),
            ) {
                Text(
                    text = if (seg != null) "${seg.label} • ${seg.points} pts" else "CANCEL",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.ExtraBold,
                    color = sweetGlow,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 4.dp),
                )
            }
        }
    }
}

/**
 * Mire de visée double-contraste ultra-lisible sur toutes les teintes de sisal et les fils métalliques :
 * - Ombre noire de détourage + traits ivoire/or lumineux compensés selon le zoom caméra.
 * - Fenêtre centrale dégagée avec point de visée précis au pixel.
 * - Anneau de tension réactif synchronisé avec la pinte *Beenness* (vert/or plein à l'optimum, ambre si débordement).
 */
private fun DrawScope.drawHighContrastAimReticle(
    aimPos: Offset,
    boardRadius: Float,
    cameraZoom: Float,
    reticleSpreadRadius: Float,
    isPulling: Boolean,
    pullPower01: Float,
    isInSweetSpot: Boolean,
    isOverflowing: Boolean,
    brassLight: Color,
    sweetGlow: Color,
    dashedEffect: PathEffect,
) {
    // Compensation partielle du zoom pour garder un trait net, fin et lisible en gros plan
    val invScale = (1f / cameraZoom.coerceAtLeast(1f)).coerceIn(0.56f, 1f)
    val darkHalo = Color.Black.copy(alpha = 0.80f)

    val primaryColor = when {
        isOverflowing -> Color(0xFFFF9248)
        isInSweetSpot -> Color(0xFF7BFFAE)
        isPulling -> Color(0xFFFFF2B8)
        else -> Color(0xFFFFF6DC)
    }
    val ringAccent = when {
        isOverflowing -> Color(0xFFFF6B2B)
        isInSweetSpot -> sweetGlow
        else -> brassLight
    }

    // Cercle externe de dispersion (selon difficulté)
    val spreadPx = reticleSpreadRadius * boardRadius
    if (spreadPx > 3.dp.toPx()) {
        drawCircle(
            color = Color.Black.copy(alpha = 0.42f),
            radius = spreadPx,
            center = aimPos,
            style = Stroke(width = 2.6.dp.toPx() * invScale, pathEffect = dashedEffect),
        )
        drawCircle(
            color = ringAccent.copy(alpha = 0.58f),
            radius = spreadPx,
            center = aimPos,
            style = Stroke(width = 1.4.dp.toPx() * invScale, pathEffect = dashedEffect),
        )
    }

    val ringRadius = (13.5.dp.toPx() * invScale).coerceAtLeast(boardRadius * 0.042f * invScale)
    val innerGap = ringRadius * 0.58f
    val outerArm = ringRadius * 1.68f
    val haloW = 3.8.dp.toPx() * invScale
    val mainW = 2.0.dp.toPx() * invScale

    // Halo lumineux doux lorsque la pinte atteint l'optimum !
    if (isInSweetSpot) {
        drawCircle(
            color = Color(0xFF5CFF9D).copy(alpha = 0.24f),
            radius = ringRadius * 1.32f,
            center = aimPos,
        )
    }

    // Anneau principal de la mire (détourage sombre + cercle clair)
    drawCircle(
        color = darkHalo,
        radius = ringRadius,
        center = aimPos,
        style = Stroke(width = haloW),
    )
    drawCircle(
        color = ringAccent.copy(alpha = if (isPulling) 0.55f else 0.92f),
        radius = ringRadius,
        center = aimPos,
        style = Stroke(width = mainW * 0.9f),
    )

    // Arc de remplissage temps réel autour de la mire pendant la traction (pas besoin de quitter la cible des yeux !)
    if (isPulling && pullPower01 > 0.02f) {
        drawArc(
            color = primaryColor,
            startAngle = -90f,
            sweepAngle = 360f * pullPower01.coerceIn(0f, 1f),
            useCenter = false,
            topLeft = Offset(aimPos.x - ringRadius, aimPos.y - ringRadius),
            size = Size(ringRadius * 2f, ringRadius * 2f),
            style = Stroke(width = mainW * 1.25f, cap = StrokeCap.Round),
        )
    }

    // 4 branches directionnelles nettes (détourage sombre puis cœur lumineux)
    drawLine(darkHalo, aimPos + Offset(-outerArm, 0f), aimPos + Offset(-innerGap, 0f), haloW, StrokeCap.Round)
    drawLine(darkHalo, aimPos + Offset(innerGap, 0f), aimPos + Offset(outerArm, 0f), haloW, StrokeCap.Round)
    drawLine(darkHalo, aimPos + Offset(0f, -outerArm), aimPos + Offset(0f, -innerGap), haloW, StrokeCap.Round)
    drawLine(darkHalo, aimPos + Offset(0f, innerGap), aimPos + Offset(0f, outerArm), haloW, StrokeCap.Round)

    drawLine(primaryColor, aimPos + Offset(-outerArm, 0f), aimPos + Offset(-innerGap, 0f), mainW, StrokeCap.Round)
    drawLine(primaryColor, aimPos + Offset(innerGap, 0f), aimPos + Offset(outerArm, 0f), mainW, StrokeCap.Round)
    drawLine(primaryColor, aimPos + Offset(0f, -outerArm), aimPos + Offset(0f, -innerGap), mainW, StrokeCap.Round)
    drawLine(primaryColor, aimPos + Offset(0f, innerGap), aimPos + Offset(0f, outerArm), mainW, StrokeCap.Round)

    // Point central de visée ultra-net
    drawCircle(color = darkHalo, radius = 3.2.dp.toPx() * invScale, center = aimPos)
    drawCircle(
        color = if (isInSweetSpot) Color(0xFF7BFFAE) else Color(0xFFFF4D3D),
        radius = 2.0.dp.toPx() * invScale,
        center = aimPos,
    )
    drawCircle(color = Color.White, radius = 0.85.dp.toPx() * invScale, center = aimPos)
}

private fun DrawScope.drawFullDartboard(
    center: Offset,
    boardRadius: Float,
    skin: BoardSkinSpec,
    wireColor: Color,
    numberPaint: Paint,
    sisalBrush: ShaderBrush,
) {
    val sisalLight = skin.sisalLightHex.toComposeColor()
    val sisalDark = skin.sisalDarkHex.toComposeColor()
    val ringRed = skin.ringRedHex.toComposeColor()
    val ringGreen = skin.ringGreenHex.toComposeColor()
    val bullOuter = skin.bullOuterHex.toComposeColor()
    val bullInner = skin.bullInnerHex.toComposeColor()
    val numberRing = skin.numberRingHex.toComposeColor()
    val outerRim = skin.outerRimHex.toComposeColor()
    val outerRimPx = boardRadius * DartboardGeometry.OUTER_RIM_RADIUS

    // Ombre portée du cabinet 2.5D
    drawCircle(
        color = Color.Black.copy(alpha = 0.60f),
        radius = outerRimPx + boardRadius * 0.045f,
        center = center + Offset(0f, boardRadius * 0.032f),
    )

    // Cadre bois mouluré chanfreiné autour de la cible
    drawCircle(
        brush = Brush.linearGradient(
            colors = listOf(Color(0xFF4A2E1B), Color(0xFF1E120A), Color(0xFF3A2314)),
            start = center - Offset(outerRimPx, outerRimPx),
            end = center + Offset(outerRimPx, outerRimPx),
        ),
        radius = outerRimPx + boardRadius * 0.025f,
        center = center,
    )
    drawCircle(
        color = Color(0xFFCFA54B).copy(alpha = 0.45f),
        radius = outerRimPx + boardRadius * 0.022f,
        center = center,
        style = Stroke(width = 1.6f),
    )

    // Couronne extérieure noire (chiffres)
    drawCircle(color = outerRim, radius = outerRimPx, center = center)
    drawCircle(
        color = numberRing,
        radius = boardRadius * ((DartboardGeometry.OUTER_RIM_RADIUS + 1f) / 2f),
        center = center,
        style = Stroke(width = boardRadius * (DartboardGeometry.OUTER_RIM_RADIUS - 1f)),
    )

    val doubleOuterPx = boardRadius * DartboardGeometry.DOUBLE_OUTER_RADIUS
    val doubleInnerPx = boardRadius * DartboardGeometry.DOUBLE_INNER_RADIUS
    val tripleOuterPx = boardRadius * DartboardGeometry.TRIPLE_OUTER_RADIUS
    val tripleInnerPx = boardRadius * DartboardGeometry.TRIPLE_INNER_RADIUS
    val bullOuterPx = boardRadius * DartboardGeometry.SINGLE_BULL_RADIUS
    val bullInnerPx = boardRadius * DartboardGeometry.DOUBLE_BULL_RADIUS

    val sweepDeg = 18f

    for (index in 0 until 20) {
        val startDeg = -90f - 9f + index * 18f
        val isEven = index % 2 == 0
        val singleColor = if (isEven) sisalDark else sisalLight
        val multiColor = if (isEven) ringRed else ringGreen

        drawArc(
            color = multiColor,
            startAngle = startDeg,
            sweepAngle = sweepDeg,
            useCenter = true,
            topLeft = center - Offset(doubleOuterPx, doubleOuterPx),
            size = Size(doubleOuterPx * 2f, doubleOuterPx * 2f),
        )
        drawArc(
            color = singleColor,
            startAngle = startDeg,
            sweepAngle = sweepDeg,
            useCenter = true,
            topLeft = center - Offset(doubleInnerPx, doubleInnerPx),
            size = Size(doubleInnerPx * 2f, doubleInnerPx * 2f),
        )
        drawArc(
            color = multiColor,
            startAngle = startDeg,
            sweepAngle = sweepDeg,
            useCenter = true,
            topLeft = center - Offset(tripleOuterPx, tripleOuterPx),
            size = Size(tripleOuterPx * 2f, tripleOuterPx * 2f),
        )
        drawArc(
            color = singleColor,
            startAngle = startDeg,
            sweepAngle = sweepDeg,
            useCenter = true,
            topLeft = center - Offset(tripleInnerPx, tripleInnerPx),
            size = Size(tripleInnerPx * 2f, tripleInnerPx * 2f),
        )
    }

    // Bullseye (25 & 50)
    drawCircle(color = bullOuter, radius = bullOuterPx, center = center)
    drawCircle(color = bullInner, radius = bullInnerPx, center = center)

    // Grain de fibre de sisal authentique + vignette spot de pub chaude
    drawCircle(
        brush = sisalBrush,
        radius = doubleOuterPx,
        center = center,
        alpha = 0.55f,
    )
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(
                Color(0xFFFFF3D1).copy(alpha = 0.08f),
                Color.Transparent,
                Color.Black.copy(alpha = 0.28f),
            ),
            center = center - Offset(0f, boardRadius * 0.18f),
            radius = outerRimPx * 1.08f,
        ),
        radius = outerRimPx,
        center = center,
    )

    // Araignée métallique (spider wires) avec ombre portée fine + éclat acier
    val wireShadow = Color.Black.copy(alpha = 0.48f)
    val shadowShift = Offset(1.2f, 1.6f)
    val wireStroke = (boardRadius * 0.0082f).coerceAtLeast(1.3f)
    val rings = floatArrayOf(doubleOuterPx, doubleInnerPx, tripleOuterPx, tripleInnerPx, bullOuterPx, bullInnerPx)
    for (r in rings) {
        drawCircle(color = wireShadow, radius = r, center = center + shadowShift, style = Stroke(width = wireStroke))
        drawCircle(color = wireColor, radius = r, center = center, style = Stroke(width = wireStroke))
    }

    for (index in 0 until 20) {
        val angleRad = -PI / 2.0 - DartboardGeometry.SECTOR_ANGLE_RAD / 2.0 + index * DartboardGeometry.SECTOR_ANGLE_RAD
        val cosA = cos(angleRad).toFloat()
        val sinA = sin(angleRad).toFloat()
        val start = Offset(center.x + cosA * bullOuterPx, center.y + sinA * bullOuterPx)
        val end = Offset(center.x + cosA * doubleOuterPx, center.y + sinA * doubleOuterPx)
        drawLine(color = wireShadow, start = start + shadowShift, end = end + shadowShift, strokeWidth = wireStroke)
        drawLine(color = wireColor, start = start, end = end, strokeWidth = wireStroke)
    }

    // Anneau métallique support des numéros + agrafes laiton
    val numberWireR = boardRadius * (DartboardGeometry.NUMBER_RING_RADIUS - 0.015f)
    drawCircle(
        color = wireColor.copy(alpha = 0.45f),
        radius = numberWireR,
        center = center,
        style = Stroke(width = wireStroke * 0.85f),
    )

    val numRadiusPx = boardRadius * DartboardGeometry.NUMBER_RING_RADIUS
    val textVerticalOffset = (numberPaint.descent() + numberPaint.ascent()) / 2f
    drawContext.canvas.nativeCanvas.apply {
        for ((index, number) in DartboardGeometry.SECTOR_ORDER.withIndex()) {
            val angle = -PI / 2.0 + index * DartboardGeometry.SECTOR_ANGLE_RAD
            val tx = center.x + (cos(angle) * numRadiusPx).toFloat()
            val ty = center.y + (sin(angle) * numRadiusPx).toFloat() - textVerticalOffset
            drawText(number.toString(), tx, ty, numberPaint)
        }
    }
}

private fun DrawScope.drawSegmentHighlight(
    center: Offset,
    boardRadius: Float,
    segment: DartSegment,
    color: Color,
) {
    when (segment.ring) {
        RingType.DOUBLE_BULL -> {
            drawCircle(
                color = color.copy(alpha = 0.45f),
                radius = boardRadius * DartboardGeometry.DOUBLE_BULL_RADIUS,
                center = center,
            )
            drawCircle(
                color = color,
                radius = boardRadius * (DartboardGeometry.DOUBLE_BULL_RADIUS + 0.012f),
                center = center,
                style = Stroke(width = 3.5f),
            )
        }

        RingType.BULL -> {
            drawCircle(
                color = color.copy(alpha = 0.42f),
                radius = boardRadius * DartboardGeometry.SINGLE_BULL_RADIUS,
                center = center,
                style = Stroke(width = boardRadius * 0.055f),
            )
        }

        else -> {
            val (startRad, sweepRad) = DartboardGeometry.sectorArcBoundsRad(segment.number)
            val startDeg = Math.toDegrees(startRad.toDouble()).toFloat()
            val sweepDeg = Math.toDegrees(sweepRad.toDouble()).toFloat()
            val midRadius = boardRadius * when (segment.ring) {
                RingType.TRIPLE -> (DartboardGeometry.TRIPLE_INNER_RADIUS + DartboardGeometry.TRIPLE_OUTER_RADIUS) / 2f
                RingType.DOUBLE -> (DartboardGeometry.DOUBLE_INNER_RADIUS + DartboardGeometry.DOUBLE_OUTER_RADIUS) / 2f
                RingType.SINGLE_INNER -> (DartboardGeometry.SINGLE_BULL_RADIUS + DartboardGeometry.TRIPLE_INNER_RADIUS) / 2f
                else -> (DartboardGeometry.TRIPLE_OUTER_RADIUS + DartboardGeometry.DOUBLE_INNER_RADIUS) / 2f
            }
            val bandThickness = boardRadius * when (segment.ring) {
                RingType.TRIPLE, RingType.DOUBLE -> 0.055f
                else -> 0.24f
            }
            drawArc(
                color = color.copy(alpha = 0.42f),
                startAngle = startDeg,
                sweepAngle = sweepDeg,
                useCenter = false,
                topLeft = center - Offset(midRadius, midRadius),
                size = Size(midRadius * 2f, midRadius * 2f),
                style = Stroke(width = bandThickness),
            )
            drawArc(
                color = color,
                startAngle = startDeg,
                sweepAngle = sweepDeg,
                useCenter = false,
                topLeft = center - Offset(midRadius, midRadius),
                size = Size(midRadius * 2f, midRadius * 2f),
                style = Stroke(width = 3.2f),
            )
        }
    }
}

private fun DrawScope.drawTargetSpecHighlight(
    center: Offset,
    boardRadius: Float,
    spec: VariantTargetSpec,
    color: Color,
    rimColor: Color,
) {
    when (spec.kind) {
        TargetSpecKind.DOUBLE_BULL -> {
            drawCircle(
                color = color.copy(alpha = 0.45f),
                radius = boardRadius * DartboardGeometry.DOUBLE_BULL_RADIUS,
                center = center,
            )
            drawCircle(
                color = rimColor,
                radius = boardRadius * (DartboardGeometry.DOUBLE_BULL_RADIUS + 0.015f),
                center = center,
                style = Stroke(width = 3.0f),
            )
        }
        TargetSpecKind.BULL_ANY -> {
            drawCircle(
                color = color.copy(alpha = 0.36f),
                radius = boardRadius * DartboardGeometry.SINGLE_BULL_RADIUS,
                center = center,
            )
            drawCircle(
                color = rimColor,
                radius = boardRadius * DartboardGeometry.SINGLE_BULL_RADIUS,
                center = center,
                style = Stroke(width = 3.0f),
            )
        }
        TargetSpecKind.ANY_DOUBLE -> {
            val mid = boardRadius * (DartboardGeometry.DOUBLE_INNER_RADIUS + DartboardGeometry.DOUBLE_OUTER_RADIUS) / 2f
            drawCircle(color = color.copy(alpha = 0.30f), radius = mid, center = center, style = Stroke(width = boardRadius * 0.052f))
            drawCircle(color = rimColor, radius = boardRadius * DartboardGeometry.DOUBLE_OUTER_RADIUS, center = center, style = Stroke(width = 2.6f))
        }
        TargetSpecKind.ANY_TRIPLE -> {
            val mid = boardRadius * (DartboardGeometry.TRIPLE_INNER_RADIUS + DartboardGeometry.TRIPLE_OUTER_RADIUS) / 2f
            drawCircle(color = color.copy(alpha = 0.30f), radius = mid, center = center, style = Stroke(width = boardRadius * 0.052f))
            drawCircle(color = rimColor, radius = boardRadius * DartboardGeometry.TRIPLE_OUTER_RADIUS, center = center, style = Stroke(width = 2.6f))
        }
        TargetSpecKind.EXACT_DOUBLE -> {
            val seg = DartSegment.double(spec.number)
            drawSegmentHighlight(center = center, boardRadius = boardRadius, segment = seg, color = rimColor)
        }
        TargetSpecKind.NUMBER -> {
            if (spec.number == 25) {
                drawCircle(color = color.copy(alpha = 0.36f), radius = boardRadius * DartboardGeometry.SINGLE_BULL_RADIUS, center = center)
                drawCircle(color = rimColor, radius = boardRadius * DartboardGeometry.SINGLE_BULL_RADIUS, center = center, style = Stroke(width = 3.0f))
            } else {
                val (startRad, sweepRad) = DartboardGeometry.sectorArcBoundsRad(spec.number)
                val startDeg = Math.toDegrees(startRad.toDouble()).toFloat()
                val sweepDeg = Math.toDegrees(sweepRad.toDouble()).toFloat()
                val outerPx = boardRadius * DartboardGeometry.DOUBLE_OUTER_RADIUS
                drawArc(
                    color = color.copy(alpha = 0.24f),
                    startAngle = startDeg,
                    sweepAngle = sweepDeg,
                    useCenter = true,
                    topLeft = center - Offset(outerPx, outerPx),
                    size = Size(outerPx * 2f, outerPx * 2f),
                )
                drawArc(
                    color = rimColor,
                    startAngle = startDeg,
                    sweepAngle = sweepDeg,
                    useCenter = true,
                    topLeft = center - Offset(outerPx, outerPx),
                    size = Size(outerPx * 2f, outerPx * 2f),
                    style = Stroke(width = 2.8f),
                )
            }
        }
    }
}

/**
 * Rendu sculpté d'une fléchette de pub en perspective 2.5D :
 * - Impact réaliste dans le sisal (cratère d'entrée sombre + pointe acier conique majoritairement fichée).
 * - Ombre portée conique projetée par l'éclairage zénithal du pub.
 * - Fût torpille en laiton/tungstène tourné avec dégradé cylindrique spéculaire et bagues moletées enchâssées.
 * - Tige carbone fuselée + virole laiton.
 * - Empennage cruciforme 4 ailettes en 3D (2 ailettes latérales éclairée/ombrée à chevron *Beenness* or
 *   + ailette dorsale verticale en raccourci perspectif et nervure laiton).
 */
private fun DrawScope.drawDart25D(
    paths: DartReusablePaths,
    tip: Offset,
    boardCenter: Offset,
    scaleFactor: Float,
    boardRadius: Float,
    angleOffsetRad: Float,
    dartSkin: DartSkinSpec,
    shadowAlpha: Float,
    flightLift: Float,
) {
    val unit = boardRadius * 0.112f * scaleFactor
    // Légère perspective radiale naturelle selon la position sur la cible + inclinaison vue du pas de tir
    val perspectiveTilt = ((tip.x - boardCenter.x) / boardRadius.coerceAtLeast(1f)).coerceIn(-1f, 1f) * 0.22f
    val dirAngle = (-0.82f + angleOffsetRad * 0.65f + perspectiveTilt)
    val dx = cos(dirAngle.toDouble()).toFloat()
    val dy = -sin(dirAngle.toDouble()).toFloat()
    // Vecteur perpendiculaire pointant vers le flanc supérieur-gauche (côté éclairé par le spot du pub)
    val perpX = dy
    val perpY = -dx

    // Repères longitudinaux le long de l'axe de la fléchette (la majeure partie de la pointe est fichée dans le sisal !)
    val barrelNose = Offset(tip.x + dx * unit * 0.20f, tip.y + dy * unit * 0.20f - flightLift * 0.04f)
    val barrelBelly = Offset(tip.x + dx * unit * 0.56f, tip.y + dy * unit * 0.56f - flightLift * 0.10f)
    val barrelTail = Offset(tip.x + dx * unit * 1.06f, tip.y + dy * unit * 1.06f - flightLift * 0.18f)
    val shaftEnd = Offset(tip.x + dx * unit * 1.72f, tip.y + dy * unit * 1.72f - flightLift * 0.28f)
    val flightStart = Offset(tip.x + dx * unit * 1.56f, tip.y + dy * unit * 1.56f - flightLift * 0.25f)
    val flightMid = Offset(tip.x + dx * unit * 2.12f, tip.y + dy * unit * 2.12f - flightLift * 0.34f)
    val flightEnd = Offset(tip.x + dx * unit * 2.64f, tip.y + dy * unit * 2.64f - flightLift * 0.40f)

    // 1. Ombre portée réaliste projetée vers le bas sur le sisal (converge exactement vers le trou d'impact)
    val shadowBase = Offset(tip.x, tip.y + flightLift * 0.32f)
    val shadowDrop = unit * 0.62f + flightLift * 0.55f
    val shadowFlightCenter = Offset(flightMid.x + unit * 0.16f, flightMid.y + shadowDrop)
    paths.shadow.rewind()
    paths.shadow.moveTo(shadowBase.x, shadowBase.y)
    paths.shadow.lineTo(shadowFlightCenter.x - perpX * unit * 0.26f, shadowFlightCenter.y - perpY * unit * 0.26f)
    paths.shadow.lineTo(flightEnd.x + unit * 0.20f, flightEnd.y + shadowDrop * 1.08f)
    paths.shadow.lineTo(shadowFlightCenter.x + perpX * unit * 0.26f, shadowFlightCenter.y + perpY * unit * 0.26f)
    paths.shadow.close()
    drawPath(
        path = paths.shadow,
        brush = Brush.linearGradient(
            colors = listOf(
                Color.Black.copy(alpha = shadowAlpha * 0.95f),
                Color.Black.copy(alpha = shadowAlpha * 0.45f),
                Color.Transparent,
            ),
            start = shadowBase,
            end = Offset(flightEnd.x + unit * 0.20f, flightEnd.y + shadowDrop * 1.15f),
        ),
    )

    // 2. Cratère d'entrée dans le sisal (uniquement quand la fléchette est plantée)
    if (flightLift < 2f) {
        drawCircle(
            color = Color.Black.copy(alpha = 0.72f),
            radius = (unit * 0.085f).coerceAtLeast(1.6f),
            center = tip,
        )
    }

    // 3. Cône court de pointe en acier trempé
    val tipSteel = dartSkin.tipSteelHex.toComposeColor()
    val noseHalfW = (unit * 0.085f).coerceAtLeast(1.4f)
    paths.steelTip.rewind()
    paths.steelTip.moveTo(tip.x - perpX * (noseHalfW * 0.25f), tip.y - perpY * (noseHalfW * 0.25f))
    paths.steelTip.lineTo(barrelNose.x - perpX * noseHalfW, barrelNose.y - perpY * noseHalfW)
    paths.steelTip.lineTo(barrelNose.x + perpX * noseHalfW, barrelNose.y + perpY * noseHalfW)
    paths.steelTip.lineTo(tip.x + perpX * (noseHalfW * 0.25f), tip.y + perpY * (noseHalfW * 0.25f))
    paths.steelTip.close()
    drawPath(
        path = paths.steelTip,
        brush = Brush.linearGradient(
            colors = listOf(Color(0xFFF0F4F8), tipSteel, Color(0xFF424A52)),
            start = barrelNose + Offset(perpX * noseHalfW, perpY * noseHalfW),
            end = barrelNose - Offset(perpX * noseHalfW, perpY * noseHalfW),
        ),
    )

    // 4. Fût torpille en laiton/tungstène usiné avec ombrage cylindrique 3D
    val barrelPrimary = dartSkin.barrelPrimaryHex.toComposeColor()
    val barrelAccent = dartSkin.barrelAccentHex.toComposeColor()
    val bellyHalfW = (unit * 0.175f).coerceAtLeast(2.8f)
    val tailHalfW = (unit * 0.105f).coerceAtLeast(1.8f)

    paths.barrel.rewind()
    paths.barrel.moveTo(barrelNose.x + perpX * noseHalfW, barrelNose.y + perpY * noseHalfW)
    paths.barrel.quadraticTo(
        barrelBelly.x + perpX * (bellyHalfW * 1.08f),
        barrelBelly.y + perpY * (bellyHalfW * 1.08f),
        barrelTail.x + perpX * tailHalfW,
        barrelTail.y + perpY * tailHalfW,
    )
    paths.barrel.lineTo(barrelTail.x - perpX * tailHalfW, barrelTail.y - perpY * tailHalfW)
    paths.barrel.quadraticTo(
        barrelBelly.x - perpX * (bellyHalfW * 1.08f),
        barrelBelly.y - perpY * (bellyHalfW * 1.08f),
        barrelNose.x - perpX * noseHalfW,
        barrelNose.y - perpY * noseHalfW,
    )
    paths.barrel.close()

    drawPath(
        path = paths.barrel,
        brush = Brush.linearGradient(
            colors = listOf(
                Color(0xFF5A3D14),
                Color(0xFFFFF4C8), // Arête spéculaire dorée
                barrelPrimary,
                barrelAccent,
                Color(0xFF2B1B07),
            ),
            start = barrelBelly + Offset(perpX * bellyHalfW, perpY * bellyHalfW),
            end = barrelBelly - Offset(perpX * bellyHalfW, perpY * bellyHalfW),
        ),
    )

    // Bagues de grip moletées (strictement clippées à l'intérieur du fût torpille !)
    val emeraldGrip = dartSkin.flightPrimaryHex.toComposeColor()
    clipPath(paths.barrel) {
        val ringFractions = floatArrayOf(0.24f, 0.40f, 0.56f, 0.72f)
        for (idx in ringFractions.indices) {
            val f = ringFractions[idx]
            val rx = barrelNose.x + (barrelTail.x - barrelNose.x) * f
            val ry = barrelNose.y + (barrelTail.y - barrelNose.y) * f
            val grooveCol = if (idx == 1 || idx == 2) emeraldGrip else Color(0xFF1F1408)
            drawLine(
                color = grooveCol,
                start = Offset(rx - perpX * bellyHalfW * 1.3f, ry - perpY * bellyHalfW * 1.3f),
                end = Offset(rx + perpX * bellyHalfW * 1.3f, ry + perpY * bellyHalfW * 1.3f),
                strokeWidth = (unit * 0.055f).coerceAtLeast(1.0f),
            )
            drawLine(
                color = Color(0xFFFFF6D6).copy(alpha = 0.45f),
                start = Offset(rx + dx * unit * 0.03f - perpX * bellyHalfW, ry + dy * unit * 0.03f - perpY * bellyHalfW),
                end = Offset(rx + dx * unit * 0.03f + perpX * bellyHalfW, ry + dy * unit * 0.03f + perpY * bellyHalfW),
                strokeWidth = (unit * 0.025f).coerceAtLeast(0.7f),
            )
        }
    }
    drawPath(
        path = paths.barrel,
        color = Color(0xFF261707).copy(alpha = 0.70f),
        style = Stroke(width = (unit * 0.032f).coerceAtLeast(0.8f)),
    )

    // 5. Tige (shaft) carbone fuselée + virole laiton
    val shaftCol = dartSkin.shaftHex.toComposeColor()
    val shaftBaseHalfW = tailHalfW * 0.78f
    val shaftTipHalfW = tailHalfW * 0.54f
    paths.shaft.rewind()
    paths.shaft.moveTo(barrelTail.x + perpX * shaftBaseHalfW, barrelTail.y + perpY * shaftBaseHalfW)
    paths.shaft.lineTo(shaftEnd.x + perpX * shaftTipHalfW, shaftEnd.y + perpY * shaftTipHalfW)
    paths.shaft.lineTo(shaftEnd.x - perpX * shaftTipHalfW, shaftEnd.y - perpY * shaftTipHalfW)
    paths.shaft.lineTo(barrelTail.x - perpX * shaftBaseHalfW, barrelTail.y - perpY * shaftBaseHalfW)
    paths.shaft.close()
    drawPath(
        path = paths.shaft,
        brush = Brush.linearGradient(
            colors = listOf(Color(0xFF4C5054), shaftCol, Color(0xFF090A0B)),
            start = barrelTail + Offset(perpX * shaftBaseHalfW, perpY * shaftBaseHalfW),
            end = barrelTail - Offset(perpX * shaftBaseHalfW, perpY * shaftBaseHalfW),
        ),
    )
    // Virole dorée à la jonction fût / tige
    drawLine(
        color = Color(0xFFF5D57A),
        start = Offset(barrelTail.x - perpX * tailHalfW * 0.92f, barrelTail.y - perpY * tailHalfW * 0.92f),
        end = Offset(barrelTail.x + perpX * tailHalfW * 0.92f, barrelTail.y + perpY * tailHalfW * 0.92f),
        strokeWidth = (unit * 0.065f).coerceAtLeast(1.2f),
        cap = StrokeCap.Round,
    )

    // 6. Empennage cruciforme 4 ailettes 3D (forme Pro Standard No.2 *Beenness* vert émeraude & chevron or)
    val flightPrimary = dartSkin.flightPrimaryHex.toComposeColor()
    val flightAccent = dartSkin.flightAccentHex.toComposeColor()
    val wingSpan = unit * 0.56f
    val shoulderPt = Offset(
        x = flightStart.x + (flightEnd.x - flightStart.x) * 0.34f,
        y = flightStart.y + (flightEnd.y - flightStart.y) * 0.34f,
    )
    val rearCornerPt = Offset(
        x = flightStart.x + (flightEnd.x - flightStart.x) * 0.88f,
        y = flightStart.y + (flightEnd.y - flightStart.y) * 0.88f,
    )

    // Ailette inférieure-droite (dans l'ombre)
    paths.wingLower.rewind()
    paths.wingLower.moveTo(flightStart.x, flightStart.y)
    paths.wingLower.cubicTo(
        shoulderPt.x - perpX * (wingSpan * 0.88f), shoulderPt.y - perpY * (wingSpan * 0.88f),
        rearCornerPt.x - perpX * (wingSpan * 1.02f), rearCornerPt.y - perpY * (wingSpan * 1.02f),
        rearCornerPt.x - perpX * (wingSpan * 0.78f), rearCornerPt.y - perpY * (wingSpan * 0.78f),
    )
    paths.wingLower.quadraticTo(
        flightEnd.x - perpX * (wingSpan * 0.35f), flightEnd.y - perpY * (wingSpan * 0.35f),
        flightEnd.x, flightEnd.y,
    )
    paths.wingLower.close()
    drawPath(
        path = paths.wingLower,
        brush = Brush.linearGradient(
            colors = listOf(flightPrimary.copy(alpha = 0.88f), Color(0xFF072214)),
            start = flightMid,
            end = flightMid - Offset(perpX * wingSpan, perpY * wingSpan),
        ),
    )
    drawPath(
        path = paths.wingLower,
        color = flightAccent.copy(alpha = 0.75f),
        style = Stroke(width = (unit * 0.045f).coerceAtLeast(0.9f)),
    )

    // Ailette supérieure-gauche (éclairée par le spot)
    paths.wingUpper.rewind()
    paths.wingUpper.moveTo(flightStart.x, flightStart.y)
    paths.wingUpper.cubicTo(
        shoulderPt.x + perpX * (wingSpan * 0.92f), shoulderPt.y + perpY * (wingSpan * 0.92f),
        rearCornerPt.x + perpX * (wingSpan * 1.06f), rearCornerPt.y + perpY * (wingSpan * 1.06f),
        rearCornerPt.x + perpX * (wingSpan * 0.82f), rearCornerPt.y + perpY * (wingSpan * 0.82f),
    )
    paths.wingUpper.quadraticTo(
        flightEnd.x + perpX * (wingSpan * 0.38f), flightEnd.y + perpY * (wingSpan * 0.38f),
        flightEnd.x, flightEnd.y,
    )
    paths.wingUpper.close()
    drawPath(
        path = paths.wingUpper,
        brush = Brush.linearGradient(
            colors = listOf(Color(0xFF28965A), flightPrimary, Color(0xFF0C3821)),
            start = flightMid + Offset(perpX * wingSpan, perpY * wingSpan),
            end = flightMid,
        ),
    )

    // Bande chevron dorée *Beenness* sur les deux ailettes latérales
    clipPath(paths.wingUpper) {
        val c1 = Offset(flightStart.x + (flightEnd.x - flightStart.x) * 0.48f, flightStart.y + (flightEnd.y - flightStart.y) * 0.48f)
        val c2 = Offset(c1.x - dx * unit * 0.14f + perpX * wingSpan, c1.y - dy * unit * 0.14f + perpY * wingSpan)
        drawLine(
            color = flightAccent,
            start = c1,
            end = c2,
            strokeWidth = (unit * 0.09f).coerceAtLeast(1.3f),
        )
    }
    clipPath(paths.wingLower) {
        val c1 = Offset(flightStart.x + (flightEnd.x - flightStart.x) * 0.48f, flightStart.y + (flightEnd.y - flightStart.y) * 0.48f)
        val c2 = Offset(c1.x - dx * unit * 0.14f - perpX * wingSpan, c1.y - dy * unit * 0.14f - perpY * wingSpan)
        drawLine(
            color = flightAccent.copy(alpha = 0.78f),
            start = c1,
            end = c2,
            strokeWidth = (unit * 0.085f).coerceAtLeast(1.2f),
        )
    }
    drawPath(
        path = paths.wingUpper,
        color = flightAccent,
        style = Stroke(width = (unit * 0.048f).coerceAtLeast(1.0f)),
    )

    // 3ème ailette dorsale debout en perspective 3D (crée la vraie croix '+' d'une fléchette réelle)
    val dorsalLiftX = perpX * unit * 0.16f - dx * unit * 0.04f
    val dorsalLiftY = perpY * unit * 0.16f - unit * 0.15f
    paths.dorsalFin.rewind()
    paths.dorsalFin.moveTo(flightStart.x, flightStart.y)
    paths.dorsalFin.quadraticTo(
        flightMid.x + dorsalLiftX,
        flightMid.y + dorsalLiftY,
        flightEnd.x + dorsalLiftX * 0.55f,
        flightEnd.y + dorsalLiftY * 0.55f,
    )
    paths.dorsalFin.lineTo(flightEnd.x, flightEnd.y)
    paths.dorsalFin.close()

    // Fine ombre de l'ailette dorsale sur l'ailette inférieure
    drawLine(
        color = Color.Black.copy(alpha = 0.38f),
        start = Offset(flightStart.x - perpX * unit * 0.05f, flightStart.y - perpY * unit * 0.05f),
        end = Offset(flightEnd.x - perpX * unit * 0.07f, flightEnd.y - perpY * unit * 0.07f),
        strokeWidth = (unit * 0.08f).coerceAtLeast(1.2f),
        cap = StrokeCap.Round,
    )
    drawPath(
        path = paths.dorsalFin,
        brush = Brush.linearGradient(
            colors = listOf(Color(0xFF40B876), flightPrimary),
            start = Offset(flightMid.x + dorsalLiftX, flightMid.y + dorsalLiftY),
            end = flightMid,
        ),
    )
    drawPath(
        path = paths.dorsalFin,
        color = Color(0xFFFFF0BA),
        style = Stroke(width = (unit * 0.042f).coerceAtLeast(0.9f)),
    )

    // Nervure centrale & capuchon protecteur d'empennage en laiton
    drawLine(
        color = flightAccent,
        start = flightStart,
        end = flightEnd,
        strokeWidth = (unit * 0.068f).coerceAtLeast(1.1f),
        cap = StrokeCap.Round,
    )
    drawCircle(
        color = Color(0xFFFFF3CC),
        radius = (unit * 0.055f).coerceAtLeast(1.0f),
        center = flightEnd,
    )
}
