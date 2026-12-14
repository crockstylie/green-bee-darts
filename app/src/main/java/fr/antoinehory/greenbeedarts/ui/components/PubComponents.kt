package fr.antoinehory.greenbeedarts.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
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
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import fr.antoinehory.greenbeedarts.R
import fr.antoinehory.greenbeedarts.ui.theme.LocalCosmeticLoadout
import fr.antoinehory.greenbeedarts.ui.theme.PubTextures
import fr.antoinehory.greenbeedarts.ui.theme.toComposeColor

/**
 * Fond boiserie sombre texturé façon cabinet de Pub Irlandais (optimisé OLED basse luminance).
 */
@Composable
fun PubWoodBackground(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit,
) {
    val ambience = LocalCosmeticLoadout.current.pubAmbience
    val woodDark = ambience.woodPanelDarkHex.toComposeColor()
    val woodMid = ambience.woodPanelMidHex.toComposeColor()
    val woodHighlight = ambience.woodHighlightHex.toComposeColor()
    val deep = ambience.backgroundDeepHex.toComposeColor()
    val grainBrush = remember {
        ShaderBrush(ImageShader(PubTextures.woodGrain(), TileMode.Repeated, TileMode.Repeated))
    }

    Box(
        modifier = modifier.drawWithCache {
            val plankCount = 7
            val plankWidth = size.width / plankCount
            val baseBrush = Brush.verticalGradient(
                colors = listOf(woodMid.copy(alpha = 0.82f), woodDark, deep),
            )
            // Halo chaud d'applique pub au-dessus de la cible/enseigne
            val sconceGlow = Brush.radialGradient(
                colors = listOf(
                    Color(0xFFFFD07B).copy(alpha = 0.14f),
                    woodHighlight.copy(alpha = 0.22f),
                    Color.Transparent,
                ),
                center = Offset(size.width * 0.5f, size.height * 0.20f),
                radius = maxOf(size.width, size.height) * 0.56f,
            )
            val vignetteBrush = Brush.radialGradient(
                colors = listOf(
                    Color.Transparent,
                    deep.copy(alpha = 0.45f),
                    deep.copy(alpha = 0.86f),
                ),
                center = Offset(size.width * 0.5f, size.height * 0.34f),
                radius = maxOf(size.width, size.height) * 0.82f,
            )
            onDrawBehind {
                drawRect(brush = baseBrush)
                for (i in 0 until plankCount) {
                    val x = i * plankWidth
                    val alpha = if (i % 2 == 0) 0.16f else 0.05f
                    drawRect(
                        color = woodMid.copy(alpha = alpha),
                        topLeft = Offset(x, 0f),
                        size = Size(plankWidth, size.height),
                    )
                    // Rainure biseautée entre planches
                    drawLine(
                        color = deep.copy(alpha = 0.65f),
                        start = Offset(x, 0f),
                        end = Offset(x, size.height),
                        strokeWidth = 2.4f,
                    )
                    drawLine(
                        color = woodHighlight.copy(alpha = 0.18f),
                        start = Offset(x + 2.4f, 0f),
                        end = Offset(x + 2.4f, size.height),
                        strokeWidth = 1f,
                    )
                }
                drawRect(brush = grainBrush)
                drawRect(brush = sconceGlow)
                drawRect(brush = vignetteBrush)
            }
        },
        content = content,
    )
}

/**
 * Cadre ardoise craie texturé, moulure bois, double liseré laiton biseauté et vis fendues.
 */
@Composable
fun ChalkboardFrame(
    modifier: Modifier = Modifier,
    contentPadding: Dp = 12.dp,
    content: @Composable BoxScope.() -> Unit,
) {
    val ambience = LocalCosmeticLoadout.current.pubAmbience
    val slateBg = ambience.chalkboardBgHex.toComposeColor()
    val frameWood = ambience.chalkboardFrameHex.toComposeColor()
    val brassLight = ambience.brassLightHex.toComposeColor()
    val brassDark = ambience.brassDarkHex.toComposeColor()
    val chalkBrush = remember {
        ShaderBrush(ImageShader(PubTextures.chalkDust(), TileMode.Repeated, TileMode.Repeated))
    }

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(frameWood)
            .border(
                width = 1.6.dp,
                brush = Brush.linearGradient(listOf(brassLight, brassDark, brassLight)),
                shape = RoundedCornerShape(12.dp),
            )
            .padding(5.dp)
            .clip(RoundedCornerShape(8.dp))
            .drawWithCache {
                val radius = CornerRadius(8.dp.toPx(), 8.dp.toPx())
                val innerInset = 2.5.dp.toPx()
                val innerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx())
                val outerLine = brassLight.copy(alpha = 0.34f)
                val innerLine = brassDark.copy(alpha = 0.45f)
                val innerShadow = Brush.verticalGradient(
                    colors = listOf(
                        Color.Black.copy(alpha = 0.34f),
                        Color.Transparent,
                        Color.Black.copy(alpha = 0.16f),
                    ),
                )
                onDrawBehind {
                    drawRoundRect(color = slateBg, cornerRadius = radius)
                    drawRoundRect(brush = chalkBrush, cornerRadius = radius)
                    drawRoundRect(brush = innerShadow, cornerRadius = radius)
                    drawRoundRect(
                        color = outerLine,
                        cornerRadius = radius,
                        style = Stroke(width = 1.dp.toPx()),
                    )
                    drawRoundRect(
                        color = innerLine,
                        topLeft = Offset(innerInset, innerInset),
                        size = Size(size.width - innerInset * 2f, size.height - innerInset * 2f),
                        cornerRadius = innerRadius,
                        style = Stroke(width = 0.8.dp.toPx()),
                    )
                    // Discrets rivets / vis fendues laiton aux coins
                    val inset = 7.dp.toPx()
                    val r = 2.4.dp.toPx()
                    drawBrassRivet(Offset(inset, inset), r, brassLight, brassDark, 0.45f)
                    drawBrassRivet(Offset(size.width - inset, inset), r, brassLight, brassDark, -0.35f)
                    drawBrassRivet(Offset(inset, size.height - inset), r, brassLight, brassDark, -0.6f)
                    drawBrassRivet(Offset(size.width - inset, size.height - inset), r, brassLight, brassDark, 0.2f)
                }
            }
            .padding(contentPadding),
        content = content,
    )
}

/**
 * Enseigne verte émeraude cerclée de double liseré laiton biseauté et motifs celtiques d'angle.
 */
@Composable
fun EmeraldPubBanner(
    title: String,
    subtitle: String? = null,
    modifier: Modifier = Modifier,
) {
    val ambience = LocalCosmeticLoadout.current.pubAmbience
    val emeraldTop = ambience.emeraldBannerHex.toComposeColor()
    val emeraldBottom = ambience.emeraldBannerDarkHex.toComposeColor()
    val brassLight = ambience.brassLightHex.toComposeColor()
    val brassDark = ambience.brassDarkHex.toComposeColor()
    val cream = ambience.foamCreamHex.toComposeColor()
    val woodGrain = remember {
        ShaderBrush(ImageShader(PubTextures.woodGrain(), TileMode.Repeated, TileMode.Repeated))
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(Brush.verticalGradient(listOf(emeraldTop, emeraldBottom)))
            .border(
                width = 2.2.dp,
                brush = Brush.linearGradient(listOf(brassLight, brassDark, brassLight)),
                shape = RoundedCornerShape(14.dp),
            )
            .drawWithCache {
                val inset = 4.5.dp.toPx()
                val cr = CornerRadius(10.dp.toPx(), 10.dp.toPx())
                val brassColor = brassLight.copy(alpha = 0.55f)
                val sheen = Brush.verticalGradient(
                    colors = listOf(Color.White.copy(alpha = 0.08f), Color.Transparent),
                    endY = size.height * 0.5f,
                )
                onDrawBehind {
                    drawRect(brush = woodGrain, alpha = 0.35f)
                    drawRect(brush = sheen)
                    drawRoundRect(
                        color = brassColor,
                        topLeft = Offset(inset, inset),
                        size = Size(size.width - inset * 2f, size.height - inset * 2f),
                        cornerRadius = cr,
                        style = Stroke(width = 1.dp.toPx()),
                    )
                    // Petits losanges/trèfles géométriques aux coins
                    val d = inset + 6.5.dp.toPx()
                    val r = 2.5.dp.toPx()
                    drawCircle(brassLight.copy(alpha = 0.72f), r, Offset(d, d))
                    drawCircle(brassLight.copy(alpha = 0.72f), r, Offset(size.width - d, d))
                    drawCircle(brassLight.copy(alpha = 0.72f), r, Offset(d, size.height - d))
                    drawCircle(brassLight.copy(alpha = 0.72f), r, Offset(size.width - d, size.height - d))
                }
            }
            .padding(horizontal = 18.dp, vertical = 12.dp),
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = title,
                style = MaterialTheme.typography.headlineMedium,
                color = brassLight,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = cream.copy(alpha = 0.88f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

/**
 * Bouton laiton brossé principal (style enseigne/plaque pub).
 */
@Composable
fun BrassActionButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    compact: Boolean = false,
    leadingIconRes: Int? = null,
    trailingIconRes: Int? = null,
) {
    val ambience = LocalCosmeticLoadout.current.pubAmbience
    val brassLight = ambience.brassLightHex.toComposeColor()
    val brassMid = ambience.brassMidHex.toComposeColor()
    val brassDark = ambience.brassDarkHex.toComposeColor()
    val textDark = ambience.woodPanelDarkHex.toComposeColor()
    val iconSize = if (compact) 15.dp else 18.dp

    Button(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier,
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.3.dp, if (enabled) brassLight else brassDark.copy(alpha = 0.4f)),
        colors = ButtonDefaults.buttonColors(
            containerColor = brassMid,
            contentColor = textDark,
            disabledContainerColor = brassDark.copy(alpha = 0.35f),
            disabledContentColor = ambience.chalkMutedHex.toComposeColor().copy(alpha = 0.6f),
        ),
        contentPadding = if (compact) {
            PaddingValues(horizontal = 10.dp, vertical = 6.dp)
        } else {
            PaddingValues(horizontal = 18.dp, vertical = 12.dp)
        },
        elevation = ButtonDefaults.buttonElevation(defaultElevation = 3.dp, pressedElevation = 1.dp),
    ) {
        if (leadingIconRes != null) {
            Icon(
                painter = painterResource(leadingIconRes),
                contentDescription = null,
                modifier = Modifier.size(iconSize),
            )
            Spacer(Modifier.width(if (compact) 4.dp else 6.dp))
        }
        Text(
            text = text,
            style = if (compact) MaterialTheme.typography.labelSmall else MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.ExtraBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        if (trailingIconRes != null) {
            Spacer(Modifier.width(if (compact) 4.dp else 6.dp))
            Icon(
                painter = painterResource(trailingIconRes),
                contentDescription = null,
                modifier = Modifier.size(iconSize),
            )
        }
    }
}

/**
 * Bouton retour ardoise à liseré laiton avec flèche vectorielle Material Rounded centrée.
 */
@Composable
fun SlateBackButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    contentDescription: String = stringResource(R.string.game_back),
) {
    val ambience = LocalCosmeticLoadout.current.pubAmbience
    val bg = ambience.chalkboardBgHex.toComposeColor()
    val border = ambience.brassMidHex.toComposeColor()
    val iconTint = ambience.brassLightHex.toComposeColor()

    Surface(
        modifier = modifier
            .size(46.dp)
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(10.dp),
        color = bg,
        border = BorderStroke(1.4.dp, border),
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                painter = painterResource(R.drawable.ic_arrow_back),
                contentDescription = contentDescription,
                tint = iconTint,
                modifier = Modifier.size(22.dp),
            )
        }
    }
}

/**
 * Bouton ardoise sombre à liseré laiton (utilisé pour MISS / BULL / DBULL / UNDO / navigation).
 */
@Composable
fun SlateActionButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    accent: Color? = null,
    leadingIconRes: Int? = null,
    trailingIconRes: Int? = null,
    iconTint: Color? = null,
) {
    val ambience = LocalCosmeticLoadout.current.pubAmbience
    val bg = ambience.chalkboardBgHex.toComposeColor()
    val border = accent ?: ambience.brassMidHex.toComposeColor()
    val fg = ambience.chalkTextHex.toComposeColor()
    val resolvedFg = if (enabled) fg else fg.copy(alpha = 0.4f)
    val resolvedIconTint = when {
        !enabled -> fg.copy(alpha = 0.4f)
        iconTint != null -> iconTint
        else -> ambience.brassLightHex.toComposeColor()
    }

    Surface(
        modifier = modifier
            .heightIn(min = 46.dp)
            .clip(RoundedCornerShape(10.dp))
            .clickable(enabled = enabled, onClick = onClick),
        shape = RoundedCornerShape(10.dp),
        color = if (enabled) bg else bg.copy(alpha = 0.5f),
        border = BorderStroke(1.4.dp, if (enabled) border else border.copy(alpha = 0.3f)),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (leadingIconRes != null) {
                Icon(
                    painter = painterResource(leadingIconRes),
                    contentDescription = null,
                    tint = resolvedIconTint,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(Modifier.width(6.dp))
            }
            Text(
                text = text,
                style = MaterialTheme.typography.labelLarge,
                color = resolvedFg,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (trailingIconRes != null) {
                Spacer(Modifier.width(6.dp))
                Icon(
                    painter = painterResource(trailingIconRes),
                    contentDescription = null,
                    tint = resolvedIconTint,
                    modifier = Modifier.size(18.dp),
                )
            }
        }
    }
}

/**
 * Petit pill de sélection (variante, score de départ, difficulté, mode main).
 */
@Composable
fun PubSelectChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val ambience = LocalCosmeticLoadout.current.pubAmbience
    val bg = if (selected) ambience.emeraldBannerHex.toComposeColor() else ambience.chalkboardBgHex.toComposeColor()
    val border = if (selected) ambience.brassLightHex.toComposeColor() else ambience.brassDarkHex.toComposeColor().copy(alpha = 0.65f)
    val fg = if (selected) ambience.foamCreamHex.toComposeColor() else ambience.chalkMutedHex.toComposeColor()

    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(9.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(9.dp),
        color = bg,
        border = BorderStroke(if (selected) 1.6.dp else 1.dp, border),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (selected) {
                Box(
                    modifier = Modifier
                        .size(6.dp)
                        .clip(RoundedCornerShape(50))
                        .background(ambience.brassLightHex.toComposeColor()),
                )
                Spacer(Modifier.width(6.dp))
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                color = fg,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

/** Dessine un rivet / tête de vis fendue laiton en relief. */
internal fun DrawScope.drawBrassRivet(
    center: Offset,
    radius: Float,
    brassLight: Color,
    brassDark: Color,
    slotAngleRad: Float = 0.4f,
) {
    drawCircle(Color.Black.copy(alpha = 0.5f), radius * 1.15f, center + Offset(0.8f, 1.0f))
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(brassLight, brassDark),
            center = center + Offset(-radius * 0.3f, -radius * 0.3f),
            radius = radius * 1.6f,
        ),
        radius = radius,
        center = center,
    )
    val dx = kotlin.math.cos(slotAngleRad) * radius * 0.65f
    val dy = kotlin.math.sin(slotAngleRad) * radius * 0.65f
    drawLine(
        color = brassDark.copy(alpha = 0.85f),
        start = Offset(center.x - dx, center.y - dy),
        end = Offset(center.x + dx, center.y + dy),
        strokeWidth = maxOf(0.8f, radius * 0.24f),
    )
}
