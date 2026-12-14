package fr.antoinehory.greenbeedarts.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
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
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import fr.antoinehory.greenbeedarts.ui.theme.LocalCosmeticLoadout
import fr.antoinehory.greenbeedarts.ui.theme.toComposeColor

/**
 * Fond boiserie sombre façon cabinet de Pub Irlandais (optimisé OLED basse luminance).
 */
@Composable
fun PubWoodBackground(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit,
) {
    val ambience = LocalCosmeticLoadout.current.pubAmbience
    val woodDark = ambience.woodPanelDarkHex.toComposeColor()
    val woodMid = ambience.woodPanelMidHex.toComposeColor()
    val deep = ambience.backgroundDeepHex.toComposeColor()

    Box(
        modifier = modifier.drawWithCache {
            val plankCount = 7
            val plankWidth = size.width / plankCount
            val baseBrush = Brush.verticalGradient(
                colors = listOf(woodMid.copy(alpha = 0.75f), woodDark, deep),
            )
            val vignetteBrush = Brush.radialGradient(
                colors = listOf(
                    ambience.woodHighlightHex.toComposeColor().copy(alpha = 0.25f),
                    Color.Transparent,
                    deep.copy(alpha = 0.78f),
                ),
                center = Offset(size.width * 0.5f, size.height * 0.28f),
                radius = maxOf(size.width, size.height) * 0.78f,
            )
            onDrawBehind {
                drawRect(brush = baseBrush)
                for (i in 0 until plankCount) {
                    val x = i * plankWidth
                    val alpha = if (i % 2 == 0) 0.14f else 0.05f
                    drawRect(
                        color = woodMid.copy(alpha = alpha),
                        topLeft = Offset(x, 0f),
                        size = Size(plankWidth, size.height),
                    )
                    drawLine(
                        color = deep.copy(alpha = 0.55f),
                        start = Offset(x, 0f),
                        end = Offset(x, size.height),
                        strokeWidth = 2f,
                    )
                }
                drawRect(brush = vignetteBrush)
            }
        },
        content = content,
    )
}

/**
 * Cadre ardoise craie entouré de bois sombre et de rivets laiton aux coins.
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

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(frameWood)
            .border(
                width = 1.5.dp,
                brush = Brush.linearGradient(listOf(brassLight, brassDark, brassLight)),
                shape = RoundedCornerShape(12.dp),
            )
            .padding(5.dp)
            .clip(RoundedCornerShape(8.dp))
            .drawWithCache {
                val borderColor = brassLight.copy(alpha = 0.25f)
                onDrawBehind {
                    drawRoundRect(
                        color = slateBg,
                        cornerRadius = CornerRadius(8.dp.toPx(), 8.dp.toPx()),
                    )
                    drawRoundRect(
                        color = borderColor,
                        cornerRadius = CornerRadius(8.dp.toPx(), 8.dp.toPx()),
                        style = Stroke(width = 1.dp.toPx()),
                    )
                    // Discrets rivets laiton dans les coins
                    val inset = 6.dp.toPx()
                    val r = 2.2.dp.toPx()
                    drawCircle(brassLight, r, Offset(inset, inset))
                    drawCircle(brassLight, r, Offset(size.width - inset, inset))
                    drawCircle(brassLight, r, Offset(inset, size.height - inset))
                    drawCircle(brassLight, r, Offset(size.width - inset, size.height - inset))
                }
            }
            .padding(contentPadding),
        content = content,
    )
}

/**
 * Enseigne verte émeraude cerclée de laiton (façon panneau de pub irlandais).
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

    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(Brush.verticalGradient(listOf(emeraldTop, emeraldBottom)))
            .border(
                width = 2.dp,
                brush = Brush.linearGradient(listOf(brassLight, brassDark, brassLight)),
                shape = RoundedCornerShape(14.dp),
            )
            .padding(horizontal = 16.dp, vertical = 12.dp),
        contentAlignment = Alignment.Center,
    ) {
        androidx.compose.foundation.layout.Column(
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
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
                    color = cream.copy(alpha = 0.85f),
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
) {
    val ambience = LocalCosmeticLoadout.current.pubAmbience
    val brassLight = ambience.brassLightHex.toComposeColor()
    val brassMid = ambience.brassMidHex.toComposeColor()
    val brassDark = ambience.brassDarkHex.toComposeColor()
    val textDark = ambience.woodPanelDarkHex.toComposeColor()

    Button(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier,
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.2.dp, if (enabled) brassLight else brassDark.copy(alpha = 0.4f)),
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
        Text(
            text = text,
            style = if (compact) MaterialTheme.typography.labelSmall else MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.ExtraBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/**
 * Bouton ardoise sombre à liseré laiton (utilisé pour MISS / BULL / DBULL / UNDO).
 */
@Composable
fun SlateActionButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    accent: Color? = null,
) {
    val ambience = LocalCosmeticLoadout.current.pubAmbience
    val bg = ambience.chalkboardBgHex.toComposeColor()
    val border = accent ?: ambience.brassMidHex.toComposeColor()
    val fg = ambience.chalkTextHex.toComposeColor()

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
            Text(
                text = text,
                style = MaterialTheme.typography.labelLarge,
                color = if (enabled) fg else fg.copy(alpha = 0.4f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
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
