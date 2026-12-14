package fr.antoinehory.greenbeedarts.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import fr.antoinehory.greenbeedarts.R
import fr.antoinehory.greenbeedarts.domain.achievement.AchievementProgress
import fr.antoinehory.greenbeedarts.ui.common.iconDrawableRes
import fr.antoinehory.greenbeedarts.ui.common.titleStringRes
import fr.antoinehory.greenbeedarts.ui.theme.LocalCosmeticLoadout
import fr.antoinehory.greenbeedarts.ui.theme.toComposeColor

/**
 * Bannière toast style « sous-bock de pub » affichée en haut de l'écran (hors zone de tir)
 * lorsqu'un succès est débloqué. Respecte `reduceAnimations`.
 */
@Composable
fun AchievementToastBanner(
    achievement: AchievementProgress?,
    reduceAnimations: Boolean,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val ambience = LocalCosmeticLoadout.current.pubAmbience
    val brassLight = ambience.brassLightHex.toComposeColor()
    val emerald = ambience.emeraldBannerHex.toComposeColor()
    val chalkText = ambience.chalkTextHex.toComposeColor()

    val enterAnim = if (reduceAnimations) fadeIn() else slideInVertically { -it } + fadeIn()
    val exitAnim = if (reduceAnimations) fadeOut() else slideOutVertically { -it } + fadeOut()

    AnimatedVisibility(
        visible = achievement != null,
        enter = enterAnim,
        exit = exitAnim,
        modifier = modifier
            .statusBarsPadding()
            .padding(horizontal = 16.dp, vertical = 10.dp),
    ) {
        if (achievement != null) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .clickable(onClick = onDismiss)
                    .semantics { liveRegion = LiveRegionMode.Polite },
                shape = RoundedCornerShape(14.dp),
                color = emerald.copy(alpha = 0.96f),
                border = BorderStroke(2.dp, brassLight),
                shadowElevation = 8.dp,
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Start,
                ) {
                    Image(
                        painter = painterResource(achievement.id.iconDrawableRes()),
                        contentDescription = stringResource(achievement.id.titleStringRes()),
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape),
                    )
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.ach_toast_unlocked).uppercase(),
                            style = MaterialTheme.typography.labelSmall,
                            color = brassLight,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = stringResource(achievement.id.titleStringRes()),
                            style = MaterialTheme.typography.titleMedium,
                            color = chalkText,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = brassLight.copy(alpha = 0.18f),
                        border = BorderStroke(1.dp, brassLight.copy(alpha = 0.7f)),
                    ) {
                        Text(
                            text = "+${achievement.id.xpPoints} XP",
                            style = MaterialTheme.typography.labelSmall,
                            color = brassLight,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        )
                    }
                }
            }
        }
    }
}
