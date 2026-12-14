package fr.antoinehory.greenbeedarts.ui.components

import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.drag
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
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
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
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
 * Cible WDF/PDC haute précision 100 % Compose Canvas :
 * - Dessin statique mis en cache via [drawWithCache] (0 allocation par frame).
 * - Fléchettes plantées en perspective 2.5D + vol/rebond animé événementiellement.
 * - Mode Virtuel : réticule de visée piloté par capteur ou glissement tactile.
 * - Mode Compteur : tap rapide OU appui long (>= 220 ms) affichant une **loupe ×2.5 cerclée laiton**
 *   décalée de -110.dp au-dessus du doigt avec réticule pointillé et badge temps réel.
 */
@Composable
fun DartboardCanvas(
    plantedDarts: List<PlantedDart>,
    modifier: Modifier = Modifier,
    aimX: Float = 0f,
    aimY: Float = 0f,
    showAimReticle: Boolean = false,
    reticleSpreadRadius: Float = 0f,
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
    var loupeNormX by remember { mutableStateOf(0f) }
    var loupeNormY by remember { mutableStateOf(0f) }
    var loupeSegment by remember { mutableStateOf<DartSegment?>(null) }

    // Flash bref à l'impact d'une saisie
    val currentOnScorerSelect by rememberUpdatedState(onScorerSegmentSelected)
    val currentOnTouchAim by rememberUpdatedState(onTouchAimChanged)

    val loupeOffsetYPx = with(density) { 108.dp.toPx() }
    val loupeRadiusPx = with(density) { 62.dp.toPx() }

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
                    // Tap court : saisie directe
                    val (nx, ny) = normOf(longPressEvent)
                    val seg = DartboardGeometry.resolveSegment(nx, ny)
                    currentOnScorerSelect?.invoke(seg, nx, ny)
                } else {
                    // Appui long : loupe de précision ×2.5 suivie jusqu'au relâchement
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

    Box(modifier = modifier.then(pointerModifier)) {
        // Couche statique mise en cache (cible WDF/PDC complète)
        val numberTextColor = boardSkin.numberTextHex.toComposeColor().toArgb()
        val wireColor = boardSkin.wireHex.toComposeColor()
        val hintColor = boardSkin.checkoutHintHex.toComposeColor()
        val brassLight = ambience.brassLightHex.toComposeColor()
        val brassDark = ambience.brassDarkHex.toComposeColor()
        val alertRed = ambience.crimsonAlertHex.toComposeColor()
        val dashedEffect = remember { PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f) }
        val context = LocalContext.current
        val numberTypeface = remember(context) {
            ResourcesCompat.getFont(context, R.font.cinzel_variable)
                ?.let { Typeface.create(it, Typeface.BOLD) }
                ?: Typeface.create(Typeface.SERIF, Typeface.BOLD)
        }
        val sisalBrush = remember {
            ShaderBrush(ImageShader(PubTextures.sisalGrain(), TileMode.Repeated, TileMode.Repeated))
        }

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

        // Couche dynamique légère (halo checkout, fléchettes 2.5D, réticule, loupe)
        Canvas(modifier = Modifier.fillMaxSize()) {
            val center = Offset(size.width / 2f, size.height / 2f)
            val boardRadius = (min(size.width, size.height) / 2f) / DartboardGeometry.OUTER_RIM_RADIUS

            // Halo doré discret sur la case suggérée en X01
            if (checkoutHintSegment != null && checkoutHintSegment.ring != RingType.MISS) {
                drawSegmentHighlight(
                    center = center,
                    boardRadius = boardRadius,
                    segment = checkoutHintSegment,
                    color = hintColor,
                )
            }

            // Halo émeraude/laiton subtil sur les cibles actives des variantes (ATC, Shanghai, Halve-It, Bob's 27, Killer)
            if (recommendedTargets.isNotEmpty()) {
                val targetHaloColor = ambience.emeraldBannerHex.toComposeColor().copy(alpha = 0.85f)
                for (target in recommendedTargets) {
                    drawTargetSpecHighlight(
                        center = center,
                        boardRadius = boardRadius,
                        spec = target,
                        color = targetHaloColor,
                        rimColor = brassLight,
                    )
                }
            }

            // Fléchettes déjà plantées (perspective 2.5D)
            for (dart in plantedDarts) {
                if (dart.isBouncedOut) continue
                val tip = Offset(center.x + dart.x * boardRadius, center.y + dart.y * boardRadius)
                drawDart25D(
                    tip = tip,
                    scaleFactor = 1.0f,
                    boardRadius = boardRadius,
                    angleOffsetRad = dart.angleOffsetRad,
                    dartSkin = dartSkin,
                    shadowAlpha = 0.42f,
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
                    tip = Offset(pos.x, pos.y + dropY),
                    scaleFactor = p.depthScale,
                    boardRadius = boardRadius,
                    angleOffsetRad = flyingDart.angleOffsetRad + spin,
                    dartSkin = dartSkin,
                    shadowAlpha = 0.18f + p.progress * 0.24f,
                    flightLift = lift,
                )
            }

            // Réticule de visée (mode Virtuel, masqué en Légende du Pub si spread == 0 & désactivé)
            if (showAimReticle) {
                val aimPos = Offset(center.x + aimX * boardRadius, center.y + aimY * boardRadius)
                val crossLen = boardRadius * 0.085f
                val spreadPx = reticleSpreadRadius * boardRadius
                if (spreadPx > 2f) {
                    drawCircle(
                        color = brassLight.copy(alpha = 0.28f),
                        radius = spreadPx,
                        center = aimPos,
                        style = Stroke(width = 1.8f, pathEffect = dashedEffect),
                    )
                }
                drawCircle(
                    color = brassLight.copy(alpha = 0.9f),
                    radius = boardRadius * 0.025f,
                    center = aimPos,
                    style = Stroke(width = 2.4f),
                )
                drawLine(brassLight, aimPos + Offset(-crossLen, 0f), aimPos + Offset(-crossLen * 0.3f, 0f), 2.4f, StrokeCap.Round)
                drawLine(brassLight, aimPos + Offset(crossLen * 0.3f, 0f), aimPos + Offset(crossLen, 0f), 2.4f, StrokeCap.Round)
                drawLine(brassLight, aimPos + Offset(0f, -crossLen), aimPos + Offset(0f, -crossLen * 0.3f), 2.4f, StrokeCap.Round)
                drawLine(brassLight, aimPos + Offset(0f, crossLen * 0.3f), aimPos + Offset(0f, crossLen), 2.4f, StrokeCap.Round)
            }

            // Loupe de précision cerclée laiton (×2.5) en Mode Compteur
            if (loupeActive) {
                val rawLoupeCenter = Offset(
                    x = loupeTouchPos.x.coerceIn(loupeRadiusPx + 8f, size.width - loupeRadiusPx - 8f),
                    y = (loupeTouchPos.y - loupeOffsetYPx).coerceAtLeast(loupeRadiusPx + 8f),
                )
                val clipCircle = Path().apply {
                    addOval(
                        androidx.compose.ui.geometry.Rect(
                            left = rawLoupeCenter.x - loupeRadiusPx,
                            top = rawLoupeCenter.y - loupeRadiusPx,
                            right = rawLoupeCenter.x + loupeRadiusPx,
                            bottom = rawLoupeCenter.y + loupeRadiusPx,
                        ),
                    )
                }

                // Ombre portée sous la loupe
                drawCircle(
                    color = Color.Black.copy(alpha = 0.55f),
                    radius = loupeRadiusPx + 6f,
                    center = rawLoupeCenter + Offset(0f, 5f),
                )

                clipPath(clipCircle) {
                    drawRect(color = Color(0xFF0E110E), topLeft = Offset.Zero, size = size)
                    val zoom = 2.5f
                    val paintLoupe = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        color = numberTextColor
                        textAlign = Paint.Align.CENTER
                        typeface = numberTypeface
                        textSize = boardRadius * 0.142f
                    }
                    // On ramène le point exact sous le doigt au centre de la loupe, zoomé ×2.5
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
                                numberPaint = paintLoupe,
                                sisalBrush = sisalBrush,
                            )
                        }
                    }

                    // Double réticule de précision ambre/rouge pointillé
                    drawLine(
                        color = alertRed,
                        start = Offset(rawLoupeCenter.x - loupeRadiusPx, rawLoupeCenter.y),
                        end = Offset(rawLoupeCenter.x + loupeRadiusPx, rawLoupeCenter.y),
                        strokeWidth = 2f,
                        pathEffect = dashedEffect,
                    )
                    drawLine(
                        color = brassLight,
                        start = Offset(rawLoupeCenter.x, rawLoupeCenter.y - loupeRadiusPx),
                        end = Offset(rawLoupeCenter.x, rawLoupeCenter.y + loupeRadiusPx),
                        strokeWidth = 2f,
                        pathEffect = dashedEffect,
                    )
                    drawCircle(
                        color = alertRed,
                        radius = 4f,
                        center = rawLoupeCenter,
                    )
                    // Reflet verre courbé sur la loupe ×2.5
                    drawArc(
                        brush = Brush.linearGradient(
                            colors = listOf(Color.White.copy(alpha = 0.28f), Color.Transparent),
                            start = rawLoupeCenter - Offset(loupeRadiusPx * 0.7f, loupeRadiusPx * 0.8f),
                            end = rawLoupeCenter,
                        ),
                        startAngle = 200f,
                        sweepAngle = 82f,
                        useCenter = false,
                        topLeft = rawLoupeCenter - Offset(loupeRadiusPx * 0.82f, loupeRadiusPx * 0.82f),
                        size = Size(loupeRadiusPx * 1.64f, loupeRadiusPx * 1.64f),
                        style = Stroke(width = 8f, cap = StrokeCap.Round),
                    )
                }

                // Double bague laiton biseautée de la loupe
                drawCircle(
                    brush = Brush.linearGradient(
                        colors = listOf(brassLight, brassDark, brassLight),
                        start = rawLoupeCenter - Offset(loupeRadiusPx, loupeRadiusPx),
                        end = rawLoupeCenter + Offset(loupeRadiusPx, loupeRadiusPx),
                    ),
                    radius = loupeRadiusPx,
                    center = rawLoupeCenter,
                    style = Stroke(width = 8.5f),
                )
                drawCircle(
                    color = brassLight.copy(alpha = 0.7f),
                    radius = loupeRadiusPx - 5f,
                    center = rawLoupeCenter,
                    style = Stroke(width = 1.6f),
                )
            }
        }

        // Badge pilule temps réel en haut de la cible pendant l'utilisation de la loupe
        if (loupeActive) {
            val seg = loupeSegment
            Surface(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 4.dp),
                shape = RoundedCornerShape(999.dp),
                color = ambience.chalkboardBgHex.toComposeColor().copy(alpha = 0.95f),
                border = androidx.compose.foundation.BorderStroke(
                    width = 1.5.dp,
                    color = brassLight,
                ),
            ) {
                Text(
                    text = if (seg != null) "${seg.label} • ${seg.points} pts" else "CANCEL",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.ExtraBold,
                    color = brassLight,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 5.dp),
                )
            }
        }
    }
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
        style = Stroke(width = (boardRadius * 0.008f).coerceAtLeast(1.2f)),
    )

    // Cerclage extérieur et couronne de numéros
    drawCircle(
        color = outerRim,
        radius = outerRimPx,
        center = center,
    )
    drawCircle(
        color = numberRing,
        radius = boardRadius * (DartboardGeometry.OUTER_RIM_RADIUS - 0.028f),
        center = center,
    )

    // 20 secteurs officiels (Double, Single Outer, Triple, Single Inner)
    val sweepDeg = DartboardGeometry.SECTOR_ANGLE_DEG
    val doubleOuterPx = boardRadius * DartboardGeometry.DOUBLE_OUTER_RADIUS
    val doubleInnerPx = boardRadius * DartboardGeometry.DOUBLE_INNER_RADIUS
    val tripleOuterPx = boardRadius * DartboardGeometry.TRIPLE_OUTER_RADIUS
    val tripleInnerPx = boardRadius * DartboardGeometry.TRIPLE_INNER_RADIUS

    for (i in DartboardGeometry.SECTOR_ORDER.indices) {
        val startDeg = -90f - sweepDeg / 2f + i * sweepDeg
        val isEven = i % 2 == 0
        val singleCol = if (isEven) sisalDark else sisalLight
        val ringCol = if (isEven) ringRed else ringGreen

        drawArc(
            color = ringCol,
            startAngle = startDeg,
            sweepAngle = sweepDeg,
            useCenter = true,
            topLeft = center - Offset(doubleOuterPx, doubleOuterPx),
            size = Size(doubleOuterPx * 2f, doubleOuterPx * 2f),
        )
        drawArc(
            color = singleCol,
            startAngle = startDeg,
            sweepAngle = sweepDeg,
            useCenter = true,
            topLeft = center - Offset(doubleInnerPx, doubleInnerPx),
            size = Size(doubleInnerPx * 2f, doubleInnerPx * 2f),
        )
        drawArc(
            color = ringCol,
            startAngle = startDeg,
            sweepAngle = sweepDeg,
            useCenter = true,
            topLeft = center - Offset(tripleOuterPx, tripleOuterPx),
            size = Size(tripleOuterPx * 2f, tripleOuterPx * 2f),
        )
        drawArc(
            color = singleCol,
            startAngle = startDeg,
            sweepAngle = sweepDeg,
            useCenter = true,
            topLeft = center - Offset(tripleInnerPx, tripleInnerPx),
            size = Size(tripleInnerPx * 2f, tripleInnerPx * 2f),
        )
    }

    // Bullseye externe (25) et interne (50)
    val bullOuterPx = boardRadius * DartboardGeometry.SINGLE_BULL_RADIUS
    val bullInnerPx = boardRadius * DartboardGeometry.DOUBLE_BULL_RADIUS
    drawCircle(color = bullOuter, radius = bullOuterPx, center = center)
    drawCircle(color = bullInner, radius = bullInnerPx, center = center)

    // Grain fin de fibre sisal + cône lumineux chaud d'applique pub
    drawCircle(brush = sisalBrush, radius = doubleOuterPx, center = center)
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(Color(0xFFFFE1A0).copy(alpha = 0.14f), Color.Transparent),
            center = center + Offset(0f, -doubleOuterPx * 0.55f),
            radius = doubleOuterPx * 1.35f,
        ),
        radius = doubleOuterPx,
        center = center,
    )
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(Color.Transparent, Color.Black.copy(alpha = 0.24f)),
            center = center,
            radius = outerRimPx,
        ),
        radius = outerRimPx,
        center = center,
    )

    // Fils métalliques radiaux (araignée)
    val wireStroke = (boardRadius * 0.0085f).coerceAtLeast(1.2f)
    for (i in DartboardGeometry.SECTOR_ORDER.indices) {
        val boundaryRad = (-PI / 2.0 - DartboardGeometry.SECTOR_ANGLE_RAD / 2.0 + i * DartboardGeometry.SECTOR_ANGLE_RAD)
        val cosA = cos(boundaryRad).toFloat()
        val sinA = sin(boundaryRad).toFloat()
        drawLine(
            color = wireColor,
            start = Offset(center.x + cosA * bullOuterPx, center.y + sinA * bullOuterPx),
            end = Offset(center.x + cosA * doubleOuterPx, center.y + sinA * doubleOuterPx),
            strokeWidth = wireStroke,
        )
    }

    // Fils métalliques circulaires
    for (rNorm in DartboardGeometry.CIRCULAR_WIRE_RADII) {
        drawCircle(
            color = wireColor,
            radius = boardRadius * rNorm,
            center = center,
            style = Stroke(width = wireStroke),
        )
    }

    // Fil de cerclage externe en laiton/acier autour des chiffres
    drawCircle(
        color = wireColor.copy(alpha = 0.6f),
        radius = boardRadius * (DartboardGeometry.OUTER_RIM_RADIUS - 0.028f),
        center = center,
        style = Stroke(width = wireStroke * 1.4f),
    )

    // Chiffres de la couronne (toujours lisibles à l'endroit)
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
 * Rendu d'une fléchette en perspective 2.5D (pointe acier, fût laiton, tige noire, ailettes Beenness vert/or).
 */
private fun DrawScope.drawDart25D(
    tip: Offset,
    scaleFactor: Float,
    boardRadius: Float,
    angleOffsetRad: Float,
    dartSkin: DartSkinSpec,
    shadowAlpha: Float,
    flightLift: Float,
) {
    val unit = boardRadius * 0.105f * scaleFactor
    val dirAngle = (-0.65f + angleOffsetRad) // Inclinée naturellement vers le bas-droite/haut-droit
    val dx = cos(dirAngle.toDouble()).toFloat()
    val dy = -sin(dirAngle.toDouble()).toFloat() // Pointe vers le bas-gauche → corps vers haut-droite
    val perpX = -dy
    val perpY = dx

    val shaftEnd = Offset(tip.x + dx * unit * 2.15f, tip.y + dy * unit * 2.15f - flightLift * 0.25f)
    val barrelStart = Offset(tip.x + dx * unit * 0.42f, tip.y + dy * unit * 0.42f)
    val barrelEnd = Offset(tip.x + dx * unit * 1.15f, tip.y + dy * unit * 1.15f)

    // Ombre portée douce qui converge vers la pointe
    val shadowTail = Offset(
        x = tip.x + dx * unit * 1.55f + unit * 0.35f,
        y = tip.y + dy * unit * 0.9f + unit * 0.55f + flightLift * 0.45f,
    )
    drawLine(
        color = Color.Black.copy(alpha = shadowAlpha),
        start = Offset(tip.x, tip.y + flightLift * 0.25f),
        end = shadowTail,
        strokeWidth = (unit * 0.22f).coerceAtLeast(2f),
        cap = StrokeCap.Round,
    )

    // Pointe en acier
    drawLine(
        color = dartSkin.tipSteelHex.toComposeColor(),
        start = tip,
        end = barrelStart,
        strokeWidth = (unit * 0.11f).coerceAtLeast(1.8f),
        cap = StrokeCap.Round,
    )

    // Fût laiton brossé sculpté avec bagues de moletage
    drawLine(
        color = dartSkin.barrelPrimaryHex.toComposeColor(),
        start = barrelStart,
        end = barrelEnd,
        strokeWidth = (unit * 0.28f).coerceAtLeast(3.2f),
        cap = StrokeCap.Round,
    )
    drawLine(
        color = Color.White.copy(alpha = 0.26f),
        start = Offset(barrelStart.x - perpX * unit * 0.06f, barrelStart.y - perpY * unit * 0.06f),
        end = Offset(barrelEnd.x - perpX * unit * 0.06f, barrelEnd.y - perpY * unit * 0.06f),
        strokeWidth = (unit * 0.06f).coerceAtLeast(1f),
        cap = StrokeCap.Round,
    )
    val accentCol = dartSkin.barrelAccentHex.toComposeColor()
    for (g in 1..3) {
        val t = 0.25f + g * 0.18f
        val gx = barrelStart.x + (barrelEnd.x - barrelStart.x) * t
        val gy = barrelStart.y + (barrelEnd.y - barrelStart.y) * t
        drawLine(
            color = accentCol,
            start = Offset(gx - perpX * unit * 0.14f, gy - perpY * unit * 0.14f),
            end = Offset(gx + perpX * unit * 0.14f, gy + perpY * unit * 0.14f),
            strokeWidth = (unit * 0.065f).coerceAtLeast(1.1f),
        )
    }

    // Tige (shaft) avec bague dorée
    drawLine(
        color = dartSkin.shaftHex.toComposeColor(),
        start = barrelEnd,
        end = shaftEnd,
        strokeWidth = (unit * 0.14f).coerceAtLeast(2f),
        cap = StrokeCap.Round,
    )
    drawCircle(
        color = dartSkin.flightAccentHex.toComposeColor(),
        radius = (unit * 0.09f).coerceAtLeast(1.4f),
        center = barrelEnd,
    )

    // Ailettes (empennage *Beenness* dégradé vert émeraude & liseré or)
    val flightPrimary = dartSkin.flightPrimaryHex.toComposeColor()
    val flightAccent = dartSkin.flightAccentHex.toComposeColor()
    val fTip = Offset(shaftEnd.x + dx * unit * 1.1f, shaftEnd.y + dy * unit * 1.1f)
    val fMid = Offset(shaftEnd.x + dx * unit * 0.55f, shaftEnd.y + dy * unit * 0.55f)
    val wingSpan = unit * 0.62f

    val wingPath = Path().apply {
        moveTo(shaftEnd.x, shaftEnd.y)
        lineTo(fMid.x + perpX * wingSpan, fMid.y + perpY * wingSpan)
        lineTo(fTip.x + perpX * (wingSpan * 0.55f), fTip.y + perpY * (wingSpan * 0.55f))
        lineTo(fTip.x, fTip.y)
        lineTo(fTip.x - perpX * (wingSpan * 0.55f), fTip.y - perpY * (wingSpan * 0.55f))
        lineTo(fMid.x - perpX * wingSpan, fMid.y - perpY * wingSpan)
        close()
    }
    drawPath(
        path = wingPath,
        brush = Brush.linearGradient(
            colors = listOf(flightPrimary.copy(alpha = 0.96f), flightPrimary, Color(0xFF0A2416)),
            start = fMid + Offset(perpX * wingSpan, perpY * wingSpan),
            end = fMid - Offset(perpX * wingSpan, perpY * wingSpan),
        ),
    )
    drawPath(path = wingPath, color = flightAccent, style = Stroke(width = (unit * 0.08f).coerceAtLeast(1.2f)))
    // Nervure dorée centrale
    drawLine(
        color = flightAccent,
        start = shaftEnd,
        end = fTip,
        strokeWidth = (unit * 0.075f).coerceAtLeast(1.1f),
    )
}
