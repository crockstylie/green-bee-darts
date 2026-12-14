package fr.antoinehory.greenbeedarts.ui.components

import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.ui.res.painterResource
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
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import fr.antoinehory.greenbeedarts.R
import fr.antoinehory.greenbeedarts.domain.physics.DifficultyLevel
import fr.antoinehory.greenbeedarts.ui.theme.LocalCosmeticLoadout
import fr.antoinehory.greenbeedarts.ui.theme.PubTextures
import fr.antoinehory.greenbeedarts.ui.theme.toComposeColor
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import kotlin.math.abs

/**
 * Plaque de commande 1 main « Laiton Brossé Riveté » fidèle au Screen 1 :
 * - Jauge pinte tulipe **Beenness** sculptée en courbes de Bézier (stout dégradée rubis/ébène,
 *   mousse crème bombée, fond de verre épais, reflets latéraux et repère *sweet spot* externe).
 * - Rail tactile central « Tirer vers le bas » encastré dans la plaque.
 * - Boutons pill usinés `CALIBRER ◎` et `UNDO ↩` (inversion miroir automatique en mode Gaucher).
 */
@Composable
fun BeennessPowerSlider(
    difficulty: DifficultyLevel,
    leftHanded: Boolean,
    enabled: Boolean,
    canUndo: Boolean,
    onCalibrate: () -> Unit,
    onUndo: () -> Unit,
    onThrowRelease: (power01: Float, holdDurationMs: Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    val ambience = LocalCosmeticLoadout.current.pubAmbience
    val brassLight = ambience.brassLightHex.toComposeColor()
    val brassMid = ambience.brassMidHex.toComposeColor()
    val brassDark = ambience.brassDarkHex.toComposeColor()
    val woodDark = ambience.woodPanelDarkHex.toComposeColor()
    val foamColor = ambience.foamCreamHex.toComposeColor()
    val sweetGlow = ambience.sweetSpotGlowHex.toComposeColor()

    var power01 by remember { mutableFloatStateOf(0f) }
    var isPulling by remember { mutableStateOf(false) }
    var dragStartMs by remember { mutableLongStateOf(0L) }
    val currentOnRelease by rememberUpdatedState(onThrowRelease)
    val currentEnabled by rememberUpdatedState(enabled)

    val isInSweetSpot = isPulling &&
        abs(power01 - DifficultyLevel.SWEET_SPOT_CENTER_POWER) <= difficulty.sweetSpotHalfWidth

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(156.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        brassLight.copy(alpha = 0.85f),
                        brassMid.copy(alpha = 0.94f),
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
                val brassBrush = ShaderBrush(ImageShader(PubTextures.brushedBrass(), TileMode.Repeated, TileMode.Repeated))
                onDrawBehind {
                    // Micro-stries de laiton brossé en cache
                    drawRect(brush = brassBrush)
                    // Double liseré interne gravé
                    drawRoundRect(
                        color = woodDark.copy(alpha = 0.42f),
                        topLeft = Offset(5.dp.toPx(), 5.dp.toPx()),
                        size = Size(size.width - 10.dp.toPx(), size.height - 10.dp.toPx()),
                        cornerRadius = CornerRadius(12.dp.toPx(), 12.dp.toPx()),
                        style = Stroke(width = 1.2.dp.toPx()),
                    )
                    // 4 vis fendues / rivets bombés aux coins
                    drawBrassRivet(Offset(inset, inset), rivetR, brassLight, brassDark, 0.55f)
                    drawBrassRivet(Offset(size.width - inset, inset), rivetR, brassLight, brassDark, -0.35f)
                    drawBrassRivet(Offset(inset, size.height - inset), rivetR, brassLight, brassDark, -0.6f)
                    drawBrassRivet(Offset(size.width - inset, size.height - inset), rivetR, brassLight, brassDark, 0.25f)
                }
            }
            .padding(horizontal = 12.dp, vertical = 10.dp),
    ) {
        val pintSlot: @Composable () -> Unit = {
            BeennessPintMeter(
                powerProvider = { power01 },
                sweetSpotCenter = DifficultyLevel.SWEET_SPOT_CENTER_POWER,
                sweetSpotHalfWidth = difficulty.sweetSpotHalfWidth,
                isSweetSpotActive = isInSweetSpot,
                isPulling = isPulling,
                foamColor = foamColor,
                brassLight = brassLight,
                woodDark = woodDark,
                sweetGlow = sweetGlow,
                modifier = Modifier
                    .width(90.dp)
                    .fillMaxHeight(),
            )
        }

        val pullSlot: @Composable (Modifier) -> Unit = { slotModifier ->
            Column(
                modifier = slotModifier
                    .fillMaxHeight()
                    .pointerInput(Unit) {
                        detectVerticalDragGestures(
                            onDragStart = {
                                if (!currentEnabled) return@detectVerticalDragGestures
                                isPulling = true
                                power01 = 0.06f
                                dragStartMs = System.currentTimeMillis()
                            },
                            onVerticalDrag = { change, dragAmount ->
                                if (!currentEnabled || !isPulling) return@detectVerticalDragGestures
                                change.consume()
                                val trackHeight = (size.height * 0.70f).coerceAtLeast(80f)
                                power01 = (power01 + dragAmount / trackHeight).coerceIn(0f, 1f)
                            },
                            onDragEnd = {
                                if (isPulling && power01 > 0.08f) {
                                    val holdMs = (System.currentTimeMillis() - dragStartMs).coerceAtLeast(0L)
                                    val releasedPower = power01
                                    isPulling = false
                                    power01 = 0f
                                    currentOnRelease(releasedPower, holdMs)
                                } else {
                                    isPulling = false
                                    power01 = 0f
                                }
                            },
                            onDragCancel = {
                                isPulling = false
                                power01 = 0f
                            },
                        )
                    },
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                Text(
                    text = stringResource(R.string.game_pull_to_throw),
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.ExtraBold,
                    color = woodDark.copy(alpha = 0.92f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(6.dp))
                Canvas(
                    modifier = Modifier
                        .width(74.dp)
                        .height(96.dp),
                ) {
                    val cx = size.width / 2f
                    val trackTop = 8f
                    val trackBottom = size.height - 14f
                    val dash = PathEffect.dashPathEffect(floatArrayOf(7f, 6f), 0f)

                    // Gorge encastrée sombre façon rail laiton usiné
                    drawRoundRect(
                        color = woodDark.copy(alpha = 0.36f),
                        topLeft = Offset(cx - 21f, trackTop - 5f),
                        size = Size(42f, trackBottom - trackTop + 10f),
                        cornerRadius = CornerRadius(21f, 21f),
                    )
                    drawRoundRect(
                        color = brassLight.copy(alpha = 0.35f),
                        topLeft = Offset(cx - 21f, trackTop - 5f),
                        size = Size(42f, trackBottom - trackTop + 10f),
                        cornerRadius = CornerRadius(21f, 21f),
                        style = Stroke(width = 1.5f),
                    )
                    drawLine(
                        color = foamColor.copy(alpha = 0.48f),
                        start = Offset(cx, trackTop + 10f),
                        end = Offset(cx, trackBottom - 4f),
                        strokeWidth = 2.6f,
                        pathEffect = dash,
                    )
                    // Flèche vers le bas
                    drawLine(
                        color = foamColor.copy(alpha = 0.72f),
                        start = Offset(cx - 8f, trackBottom - 9f),
                        end = Offset(cx, trackBottom),
                        strokeWidth = 3f,
                        cap = StrokeCap.Round,
                    )
                    drawLine(
                        color = foamColor.copy(alpha = 0.72f),
                        start = Offset(cx + 8f, trackBottom - 9f),
                        end = Offset(cx, trackBottom),
                        strokeWidth = 3f,
                        cap = StrokeCap.Round,
                    )

                    // Palet tactile doré bombé
                    val puckY = trackTop + 11f + (trackBottom - trackTop - 22f) * power01
                    val puckOuter = if (isInSweetSpot) sweetGlow else brassLight
                    drawCircle(
                        color = Color.Black.copy(alpha = 0.38f),
                        radius = 21f,
                        center = Offset(cx, puckY + 3f),
                    )
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(Color(0xFFFFF3CC), puckOuter, brassDark),
                            center = Offset(cx - 5f, puckY - 6f),
                            radius = 28f,
                        ),
                        radius = 20f,
                        center = Offset(cx, puckY),
                    )
                    drawCircle(
                        color = woodDark.copy(alpha = 0.78f),
                        radius = 20f,
                        center = Offset(cx, puckY),
                        style = Stroke(width = 2f),
                    )
                    drawCircle(
                        color = woodDark.copy(alpha = 0.55f),
                        radius = 8f,
                        center = Offset(cx, puckY),
                        style = Stroke(width = 1.6f),
                    )
                }
            }
        }

        val buttonsSlot: @Composable () -> Unit = {
            Column(
                modifier = Modifier
                    .width(104.dp)
                    .fillMaxHeight(),
                verticalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterVertically),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                PlatePillButton(
                    text = stringResource(R.string.game_calibrate),
                    iconRes = R.drawable.ic_calibrate,
                    onClick = onCalibrate,
                    enabled = true,
                    woodDark = woodDark,
                    brassLight = brassLight,
                    foamColor = foamColor,
                )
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
                buttonsSlot()
                pullSlot(Modifier.weight(1f))
                pintSlot()
            } else {
                pintSlot()
                pullSlot(Modifier.weight(1f))
                buttonsSlot()
            }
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
            .height(40.dp)
            .clip(RoundedCornerShape(10.dp))
            .clickable(enabled = enabled, onClick = onClick),
        shape = RoundedCornerShape(10.dp),
        color = if (enabled) woodDark.copy(alpha = 0.88f) else woodDark.copy(alpha = 0.42f),
        border = BorderStroke(
            width = 1.2.dp,
            color = if (enabled) brassLight.copy(alpha = 0.9f) else brassLight.copy(alpha = 0.28f),
        ),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
        ) {
            if (iconRes != null) {
                Icon(
                    painter = painterResource(iconRes),
                    contentDescription = null,
                    tint = if (enabled) brassLight else brassLight.copy(alpha = 0.35f),
                    modifier = Modifier.size(14.dp),
                )
                Spacer(Modifier.width(4.dp))
            }
            Text(
                text = text,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = contentColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

/**
 * Pinte tulipe irlandaise authentique façon *Beenness* :
 * - Silhouette courbée en Bézier (évasement haut, taille galbée, fond de verre lourd)
 * - Stout sombre dégradée rubis/ébène
 * - Col de mousse crème bombé avec bulles fines
 * - Indicateur *sweet spot* gravé proprement sur le flanc droit du verre
 */
@Composable
private fun BeennessPintMeter(
    powerProvider: () -> Float,
    sweetSpotCenter: Float,
    sweetSpotHalfWidth: Float,
    isSweetSpotActive: Boolean,
    isPulling: Boolean,
    foamColor: Color,
    brassLight: Color,
    woodDark: Color,
    sweetGlow: Color,
    modifier: Modifier = Modifier,
) {
    val labelPaint = remember {
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = brassLight.toArgb()
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
            letterSpacing = 0.08f
        }
    }

    val bubblePhase = if (isPulling) {
        val transition = rememberInfiniteTransition(label = "beenness_bubbles")
        transition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 1100, easing = LinearEasing),
                repeatMode = RepeatMode.Restart,
            ),
            label = "bubble_phase",
        ).value
    } else {
        0f
    }

    Canvas(modifier = modifier) {
        val power = powerProvider().coerceIn(0f, 1f)
        // Niveau repos agréable (~0.72) pour que la pinte soit toujours belle avant de tirer
        val visualFill = if (isPulling) power.coerceIn(0.10f, 0.98f) else 0.72f

        val topY = 8f
        val bottomY = size.height - 6f
        val glassH = bottomY - topY
        val liquidBottomY = bottomY - 11f
        val liquidUsableH = liquidBottomY - (topY + 4f)
        val cx = size.width * 0.46f

        val rimHalfW = size.width * 0.30f
        val shoulderHalfW = size.width * 0.345f
        val waistHalfW = size.width * 0.21f
        val baseHalfW = size.width * 0.225f

        // Silhouette tulipe authentique (inspirée des vraies pintes de pub irlandais)
        val glassPath = Path().apply {
            moveTo(cx - rimHalfW, topY)
            quadraticTo(cx, topY - 4f, cx + rimHalfW, topY)
            cubicTo(
                cx + shoulderHalfW, topY + glassH * 0.20f,
                cx + shoulderHalfW * 0.92f, topY + glassH * 0.46f,
                cx + waistHalfW, topY + glassH * 0.76f,
            )
            cubicTo(
                cx + waistHalfW * 0.96f, bottomY - glassH * 0.10f,
                cx + baseHalfW, bottomY - 2f,
                cx + baseHalfW, bottomY - 2f,
            )
            quadraticTo(cx, bottomY + 3f, cx - baseHalfW, bottomY - 2f)
            cubicTo(
                cx - baseHalfW, bottomY - 2f,
                cx - waistHalfW * 0.96f, bottomY - glassH * 0.10f,
                cx - waistHalfW, topY + glassH * 0.76f,
            )
            cubicTo(
                cx - shoulderHalfW * 0.92f, topY + glassH * 0.46f,
                cx - shoulderHalfW, topY + glassH * 0.20f,
                cx - rimHalfW, topY,
            )
            close()
        }

        // Ombre portée du verre sur la plaque laiton
        drawCircle(
            color = woodDark.copy(alpha = 0.28f),
            radius = baseHalfW * 1.15f,
            center = Offset(cx, bottomY + 1f),
        )

        // Fond interne translucide (verre fumé)
        drawPath(
            path = glassPath,
            brush = Brush.verticalGradient(
                colors = listOf(Color(0xFF282018).copy(alpha = 0.75f), Color(0xFF1A1410).copy(alpha = 0.88f)),
                startY = topY,
                endY = bottomY,
            ),
        )

        clipPath(glassPath) {
            val liquidTopY = liquidBottomY - liquidUsableH * visualFill
            val foamThickness = 15f + visualFill * 8f

            // Stout noire dégradée rubis/ébène
            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        Color(0xFF3E1C10), // Reflet rubis sous la mousse
                        Color(0xFF160B07),
                        Color(0xFF070403),
                    ),
                    startY = liquidTopY,
                    endY = liquidBottomY,
                ),
                topLeft = Offset(0f, liquidTopY),
                size = Size(size.width, liquidBottomY - liquidTopY + 2f),
            )

            // Reflet chaud central subtil dans le stout
            drawRect(
                brush = Brush.horizontalGradient(
                    colors = listOf(
                        Color.Transparent,
                        Color(0xFF5A2D16).copy(alpha = 0.30f),
                        Color.Transparent,
                    ),
                    startX = cx - shoulderHalfW * 0.55f,
                    endX = cx + shoulderHalfW * 0.25f,
                ),
                topLeft = Offset(0f, liquidTopY),
                size = Size(size.width, liquidBottomY - liquidTopY),
            )

            // Micro-bulles montantes animées uniquement pendant la traction (0 FPS au repos)
            if (isPulling) {
                val span = (liquidBottomY - liquidTopY - 8f).coerceAtLeast(16f)
                val b1 = (bubblePhase + 0.12f) % 1f
                val b2 = (bubblePhase + 0.46f) % 1f
                val b3 = (bubblePhase + 0.78f) % 1f
                val b4 = (bubblePhase + 0.31f) % 1f
                drawCircle(foamColor.copy(alpha = 0.50f), 2.1f, Offset(cx - 12f, liquidBottomY - b1 * span))
                drawCircle(foamColor.copy(alpha = 0.42f), 1.6f, Offset(cx + 9f, liquidBottomY - b2 * span))
                drawCircle(foamColor.copy(alpha = 0.38f), 1.9f, Offset(cx - 2f, liquidBottomY - b3 * span))
                drawCircle(foamColor.copy(alpha = 0.32f), 1.4f, Offset(cx + 15f, liquidBottomY - b4 * span))
            }

            // Mousse crème bombée (*proper head*)
            val foamPath = Path().apply {
                moveTo(0f, liquidTopY + 4f)
                quadraticTo(cx * 0.6f, liquidTopY - 4f, cx, liquidTopY + 2f)
                quadraticTo(cx * 1.45f, liquidTopY + 6f, size.width, liquidTopY)
                lineTo(size.width, liquidTopY - foamThickness - 2f)
                quadraticTo(cx, liquidTopY - foamThickness - 11f, 0f, liquidTopY - foamThickness - 1f)
                close()
            }
            drawPath(
                path = foamPath,
                brush = Brush.verticalGradient(
                    colors = if (isSweetSpotActive) {
                        listOf(Color(0xFFFFF4C8), sweetGlow)
                    } else {
                        listOf(Color(0xFFFBF3E0), foamColor, Color(0xFFD8C299))
                    },
                    startY = liquidTopY - foamThickness - 8f,
                    endY = liquidTopY + 5f,
                ),
            )

            // Fond épais de verre transparent
            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(Color(0xFF433628).copy(alpha = 0.72f), Color(0xFF7B6A55).copy(alpha = 0.42f)),
                    startY = liquidBottomY,
                    endY = bottomY,
                ),
                topLeft = Offset(0f, liquidBottomY),
                size = Size(size.width, bottomY - liquidBottomY + 4f),
            )
            drawLine(
                color = Color.White.copy(alpha = 0.25f),
                start = Offset(cx - baseHalfW, liquidBottomY + 1f),
                end = Offset(cx + baseHalfW, liquidBottomY + 1f),
                strokeWidth = 1.6f,
            )

            // Logo serif doré sobre gravé sur le corps sombre
            val crestY = topY + glassH * 0.56f
            labelPaint.textSize = (size.width * 0.105f).coerceAtLeast(8.5f)
            labelPaint.color = brassLight.toArgb()
            // Petit losange/abeille doré au-dessus du nom
            val diamond = Path().apply {
                moveTo(cx, crestY - 17f)
                lineTo(cx + 6f, crestY - 12f)
                lineTo(cx, crestY - 7f)
                lineTo(cx - 6f, crestY - 12f)
                close()
            }
            drawPath(diamond, color = brassLight)
            drawContext.canvas.nativeCanvas.drawText("BEENNESS", cx, crestY, labelPaint)
            drawLine(
                color = brassLight.copy(alpha = 0.75f),
                start = Offset(cx - 16f, crestY + 5f),
                end = Offset(cx + 16f, crestY + 5f),
                strokeWidth = 1.2f,
            )
        }

        // Reflet spéculaire courbé sur le flanc gauche du verre
        val highlightPath = Path().apply {
            moveTo(cx - rimHalfW * 0.72f, topY + 12f)
            cubicTo(
                cx - shoulderHalfW * 0.74f, topY + glassH * 0.24f,
                cx - shoulderHalfW * 0.65f, topY + glassH * 0.48f,
                cx - waistHalfW * 0.65f, topY + glassH * 0.72f,
            )
        }
        drawPath(
            path = highlightPath,
            color = Color.White.copy(alpha = 0.28f),
            style = Stroke(width = 3.2f, cap = StrokeCap.Round),
        )

        // Contour verre / rebord laiton brillant au sweet spot
        drawPath(
            path = glassPath,
            color = if (isSweetSpotActive) sweetGlow else brassLight.copy(alpha = 0.92f),
            style = Stroke(width = if (isSweetSpotActive) 3.0f else 2.0f),
        )
        // Lèvre supérieure elliptique pour l'effet verre épais
        drawLine(
            color = Color.White.copy(alpha = 0.35f),
            start = Offset(cx - rimHalfW + 3f, topY + 1f),
            end = Offset(cx + rimHalfW - 3f, topY + 1f),
            strokeWidth = 1.6f,
            cap = StrokeCap.Round,
        )

        // Crochet *sweet spot* gravé proprement à droite de la pinte (jamais gênant sur le logo)
        val sweetMinY = liquidBottomY - liquidUsableH * (sweetSpotCenter + sweetSpotHalfWidth).coerceIn(0f, 1f)
        val sweetMaxY = liquidBottomY - liquidUsableH * (sweetSpotCenter - sweetSpotHalfWidth).coerceIn(0f, 1f)
        val bracketX = size.width - 10f
        val bracketColor = if (isSweetSpotActive) sweetGlow else woodDark.copy(alpha = 0.78f)
        drawLine(bracketColor, Offset(bracketX, sweetMinY), Offset(bracketX, sweetMaxY), strokeWidth = 3f, cap = StrokeCap.Round)
        drawLine(bracketColor, Offset(bracketX - 6f, sweetMinY), Offset(bracketX, sweetMinY), strokeWidth = 2.6f, cap = StrokeCap.Round)
        drawLine(bracketColor, Offset(bracketX - 6f, sweetMaxY), Offset(bracketX, sweetMaxY), strokeWidth = 2.6f, cap = StrokeCap.Round)
        // Petit triangle de visée à la puissance courante quand on tire
        if (isPulling) {
            val curY = liquidBottomY - liquidUsableH * visualFill
            val ptr = Path().apply {
                moveTo(bracketX + 1f, curY)
                lineTo(bracketX + 8f, curY - 5f)
                lineTo(bracketX + 8f, curY + 5f)
                close()
            }
            drawPath(ptr, color = if (isSweetSpotActive) sweetGlow else foamColor)
        }
    }
}
