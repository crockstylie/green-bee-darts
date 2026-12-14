package fr.antoinehory.greenbeedarts.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import fr.antoinehory.greenbeedarts.ui.theme.LocalCosmeticLoadout
import fr.antoinehory.greenbeedarts.ui.theme.toComposeColor
import kotlinx.coroutines.delay

/** Nature du moment fort affiché façon tampon craie/laiton en pleine partie. */
enum class PubMomentKind {
    ONE_EIGHTY,
    CHECKOUT,
    SHANGHAI,
    BULL,
    ROBIN_HOOD,
    BOUNCE_OUT,
}

data class PubMomentEvent(
    val id: Long,
    val label: String,
    val kind: PubMomentKind,
)

/**
 * Superposition événementielle « Moment Pub » :
 * - Tampon craie/laiton éphémère + halo chaud d'applique pub.
 * - Zéro animation et zéro allocation tant que [event] est nul (0 FPS au repos).
 * - Respecte strictement [reduceAnimations].
 */
@Composable
fun PubMomentOverlay(
    event: PubMomentEvent?,
    reduceAnimations: Boolean,
    modifier: Modifier = Modifier,
) {
    if (event == null) return

    val ambience = LocalCosmeticLoadout.current.pubAmbience
    val brassLight = ambience.brassLightHex.toComposeColor()
    val emerald = ambience.emeraldBannerHex.toComposeColor()
    val crimson = ambience.crimsonAlertHex.toComposeColor()
    val foam = ambience.foamCreamHex.toComposeColor()

    val isAlert = event.kind == PubMomentKind.BOUNCE_OUT || event.kind == PubMomentKind.ROBIN_HOOD
    val accent = if (isAlert) crimson else brassLight
    val bg = if (isAlert) Color(0xFF2B1010) else emerald

    val progress = remember(event.id) { Animatable(if (reduceAnimations) 1f else 0f) }

    LaunchedEffect(event.id, reduceAnimations) {
        if (!reduceAnimations) {
            progress.animateTo(1f, animationSpec = tween(220, easing = FastOutSlowInEasing))
            delay(850L)
            progress.animateTo(0f, animationSpec = tween(260))
        } else {
            delay(950L)
            progress.snapTo(0f)
        }
    }

    val value = progress.value
    if (value <= 0.01f) return

    Box(
        modifier = modifier
            .fillMaxSize()
            .graphicsLayer { alpha = value }
            .background(
                Brush.radialGradient(
                    colors = listOf(
                        accent.copy(alpha = if (isAlert) 0.16f else 0.22f),
                        Color.Transparent,
                    ),
                ),
            ),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .graphicsLayer {
                    val scale = if (reduceAnimations) 1f else 0.78f + value * 0.26f
                    scaleX = scale
                    scaleY = scale
                    rotationZ = if (reduceAnimations) 0f else if (isAlert) 4f else -5f
                }
                .background(bg.copy(alpha = 0.94f), RoundedCornerShape(14.dp))
                .border(2.5.dp, accent, RoundedCornerShape(14.dp))
                .padding(horizontal = 24.dp, vertical = 12.dp),
        ) {
            Text(
                text = event.label,
                style = MaterialTheme.typography.headlineMedium,
                color = if (isAlert) foam else brassLight,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
            )
        }
    }
}
