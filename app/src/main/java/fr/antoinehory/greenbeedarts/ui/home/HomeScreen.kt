package fr.antoinehory.greenbeedarts.ui.home

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import fr.antoinehory.greenbeedarts.R
import fr.antoinehory.greenbeedarts.ui.components.BrassActionButton
import fr.antoinehory.greenbeedarts.ui.components.ChalkboardFrame
import fr.antoinehory.greenbeedarts.ui.components.EmeraldPubBanner
import fr.antoinehory.greenbeedarts.ui.components.PubWoodBackground
import fr.antoinehory.greenbeedarts.ui.theme.LocalCosmeticLoadout
import fr.antoinehory.greenbeedarts.ui.theme.toComposeColor

/**
 * Écran d'accueil Pub Irlandais Green Bee Darts (Lot 1).
 */
@Composable
fun HomeScreen(
    onOpenVirtualSetup: () -> Unit,
    onOpenScorerSetup: () -> Unit,
    onQuick501: () -> Unit,
    onQuickCricket: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val ambience = LocalCosmeticLoadout.current.pubAmbience
    val brassLight = ambience.brassLightHex.toComposeColor()
    val emerald = ambience.emeraldBannerHex.toComposeColor()
    val chalkText = ambience.chalkTextHex.toComposeColor()
    val chalkMuted = ambience.chalkMutedHex.toComposeColor()

    PubWoodBackground(modifier = modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 18.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Spacer(Modifier.height(8.dp))

            // Enseigne principale verte émeraude cerclée laiton
            EmeraldPubBanner(
                title = stringResource(R.string.app_name).uppercase(),
                subtitle = stringResource(R.string.app_tagline),
            )

            Spacer(Modifier.height(22.dp))

            // Médaillon émaillé Abeille & Cible (fort contraste sur la boiserie)
            Surface(
                modifier = Modifier.size(168.dp),
                shape = androidx.compose.foundation.shape.CircleShape,
                color = ambience.emeraldBannerDarkHex.toComposeColor(),
                border = BorderStroke(2.5.dp, brassLight),
                shadowElevation = 8.dp,
            ) {
                Image(
                    painter = painterResource(R.drawable.ic_launcher_foreground),
                    contentDescription = stringResource(R.string.app_name),
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(4.dp),
                )
            }

            Spacer(Modifier.height(22.dp))

            // Carte principale 1 : Jeu Virtuel à 1 main
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .clickable(onClick = onOpenVirtualSetup),
                shape = RoundedCornerShape(14.dp),
                color = emerald,
                border = BorderStroke(1.8.dp, brassLight),
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(
                        text = stringResource(R.string.home_play_virtual),
                        style = MaterialTheme.typography.titleLarge,
                        color = brassLight,
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = stringResource(R.string.home_play_virtual_sub),
                        style = MaterialTheme.typography.bodyMedium,
                        color = ambience.foamCreamHex.toComposeColor().copy(alpha = 0.88f),
                        textAlign = TextAlign.Center,
                    )
                }
            }

            Spacer(Modifier.height(14.dp))

            // Carte principale 2 : Mode Compteur (cible réelle + loupe ×2.5)
            ChalkboardFrame(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onOpenScorerSetup),
                contentPadding = 16.dp,
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(
                        text = stringResource(R.string.home_scorer_mode),
                        style = MaterialTheme.typography.titleLarge,
                        color = chalkText,
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = stringResource(R.string.home_scorer_mode_sub),
                        style = MaterialTheme.typography.bodyMedium,
                        color = chalkMuted,
                        textAlign = TextAlign.Center,
                    )
                }
            }

            Spacer(Modifier.height(20.dp))

            // Raccourcis rapides façon sous-bock
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                BrassActionButton(
                    text = stringResource(R.string.home_quick_501),
                    onClick = onQuick501,
                    modifier = Modifier.weight(1f),
                )
                BrassActionButton(
                    text = stringResource(R.string.home_quick_cricket),
                    onClick = onQuickCricket,
                    modifier = Modifier.weight(1f),
                )
            }

            Spacer(Modifier.height(24.dp))

            Text(
                text = stringResource(R.string.home_lot1_badge),
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Medium,
                color = chalkMuted.copy(alpha = 0.72f),
            )
        }
    }
}
