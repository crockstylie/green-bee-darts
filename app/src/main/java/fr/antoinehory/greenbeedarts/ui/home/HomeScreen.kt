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
import androidx.compose.material3.TextButton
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
import fr.antoinehory.greenbeedarts.domain.model.SavedMatchSummary
import fr.antoinehory.greenbeedarts.domain.model.SavedRulesFavorite
import fr.antoinehory.greenbeedarts.ui.components.BrassActionButton
import fr.antoinehory.greenbeedarts.ui.components.ChalkboardFrame
import fr.antoinehory.greenbeedarts.ui.components.EmeraldPubBanner
import fr.antoinehory.greenbeedarts.ui.components.PubWoodBackground
import fr.antoinehory.greenbeedarts.ui.components.SlateActionButton
import fr.antoinehory.greenbeedarts.ui.theme.LocalCosmeticLoadout
import fr.antoinehory.greenbeedarts.ui.theme.toComposeColor
import androidx.compose.material3.Icon

/**
 * Écran d'accueil Pub Irlandais Green Bee Darts (Lot 2 : reprise auto, favoris 1-tap,
 * accès Stats & Réglages).
 */
@Composable
fun HomeScreen(
    onOpenVirtualSetup: () -> Unit,
    onOpenScorerSetup: () -> Unit,
    onQuick501: () -> Unit,
    onQuickCricket: () -> Unit,
    latestInProgress: SavedMatchSummary? = null,
    favorites: List<SavedRulesFavorite> = emptyList(),
    onResumeMatch: (SavedMatchSummary) -> Unit = {},
    onLaunchFavorite: (SavedRulesFavorite) -> Unit = {},
    onEditFavorite: (SavedRulesFavorite) -> Unit = {},
    onDuplicateFavorite: (SavedRulesFavorite) -> Unit = {},
    onDeleteFavorite: (SavedRulesFavorite) -> Unit = {},
    onOpenStats: () -> Unit = {},
    onOpenSettings: () -> Unit = {},
    onOpenRules: () -> Unit = {},
    onOpenInfo: () -> Unit = {},
    onOpenLobby: () -> Unit = {},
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
                .padding(horizontal = 20.dp, vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            EmeraldPubBanner(
                title = stringResource(R.string.app_name).uppercase(),
                subtitle = stringResource(R.string.app_tagline),
            )

            Spacer(Modifier.height(18.dp))

            Image(
                painter = painterResource(R.drawable.green_bee_emblem),
                contentDescription = stringResource(R.string.app_name),
                modifier = Modifier.size(220.dp),
            )

            Spacer(Modifier.height(18.dp))

            // Carte Reprise automatique depuis Room
            if (latestInProgress != null) {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { onResumeMatch(latestInProgress) },
                    shape = RoundedCornerShape(12.dp),
                    color = brassLight.copy(alpha = 0.14f),
                    border = BorderStroke(1.5.dp, brassLight),
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Icon(
                                painter = painterResource(R.drawable.ic_play),
                                contentDescription = null,
                                tint = brassLight,
                                modifier = Modifier.size(18.dp),
                            )
                            Text(
                                text = "${stringResource(R.string.home_resume_match)} • ${formatMatchTitleForDisplay(latestInProgress.title)}",
                                style = MaterialTheme.typography.titleMedium,
                                color = brassLight,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                            )
                        }
                        Text(
                            text = latestInProgress.scoresPreview,
                            style = MaterialTheme.typography.bodySmall,
                            color = chalkText.copy(alpha = 0.85f),
                            maxLines = 1,
                        )
                    }
                }
                Spacer(Modifier.height(12.dp))
            }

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
                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 14.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(
                        text = stringResource(R.string.home_play_virtual),
                        style = MaterialTheme.typography.titleLarge,
                        color = brassLight,
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = stringResource(R.string.home_play_virtual_sub),
                        style = MaterialTheme.typography.bodyMedium,
                        color = ambience.foamCreamHex.toComposeColor().copy(alpha = 0.88f),
                        textAlign = TextAlign.Center,
                    )
                }
            }

            Spacer(Modifier.height(12.dp))

            // Carte principale 2 : Mode Compteur (cible réelle + loupe ×2.5)
            ChalkboardFrame(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onOpenScorerSetup),
                contentPadding = 14.dp,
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
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = stringResource(R.string.home_scorer_mode_sub),
                        style = MaterialTheme.typography.bodyMedium,
                        color = chalkMuted,
                        textAlign = TextAlign.Center,
                    )
                }
            }

            Spacer(Modifier.height(12.dp))

            // Carte principale 3 : Multijoueur local hors-ligne (Nearby P2P_STAR)
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .clickable(onClick = onOpenLobby),
                shape = RoundedCornerShape(12.dp),
                color = brassLight.copy(alpha = 0.12f),
                border = BorderStroke(1.3.dp, brassLight.copy(alpha = 0.78f)),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.home_local_multiplayer),
                            style = MaterialTheme.typography.titleMedium,
                            color = brassLight,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = stringResource(R.string.home_local_multiplayer_sub),
                            style = MaterialTheme.typography.bodySmall,
                            color = chalkMuted,
                        )
                    }
                    Icon(
                        painter = painterResource(R.drawable.ic_arrow_forward),
                        contentDescription = null,
                        tint = brassLight,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }

            Spacer(Modifier.height(14.dp))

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

            Spacer(Modifier.height(12.dp))

            // Navigation secondaire : Stats, Règles, Réglages & Infos
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                SlateActionButton(
                    text = stringResource(R.string.home_nav_stats),
                    leadingIconRes = R.drawable.ic_stats,
                    onClick = onOpenStats,
                    modifier = Modifier.weight(1f),
                )
                SlateActionButton(
                    text = stringResource(R.string.home_nav_settings),
                    leadingIconRes = R.drawable.ic_settings,
                    onClick = onOpenSettings,
                    modifier = Modifier.weight(1f),
                )
            }

            Spacer(Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                SlateActionButton(
                    text = stringResource(R.string.home_nav_rules),
                    leadingIconRes = R.drawable.ic_rules_book,
                    onClick = onOpenRules,
                    modifier = Modifier.weight(1f),
                )
                SlateActionButton(
                    text = stringResource(R.string.home_nav_info),
                    leadingIconRes = R.drawable.ic_info,
                    onClick = onOpenInfo,
                    modifier = Modifier.weight(1f),
                )
            }

            // Favoris Custom 1-tap avec duplication / édition / suppression (Bonus Lot 2)
            if (favorites.isNotEmpty()) {
                Spacer(Modifier.height(16.dp))
                Text(
                    text = stringResource(R.string.home_favorites).uppercase(),
                    style = MaterialTheme.typography.labelSmall,
                    color = brassLight,
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(6.dp))
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    favorites.take(5).forEach { fav ->
                        ChalkboardFrame(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onLaunchFavorite(fav) },
                            contentPadding = 10.dp,
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "★ ${fav.name}",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = chalkText,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                    )
                                    Text(
                                        text = "${fav.rules.mode.name.replace('_', ' ')} • ${fav.sessionType.name.take(7)}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = chalkMuted,
                                    )
                                }
                                Row {
                                    TextButton(onClick = { onEditFavorite(fav) }) {
                                        Text(stringResource(R.string.home_edit), color = brassLight, style = MaterialTheme.typography.labelSmall)
                                    }
                                    TextButton(onClick = { onDuplicateFavorite(fav) }) {
                                        Text(stringResource(R.string.home_duplicate), color = chalkMuted, style = MaterialTheme.typography.labelSmall)
                                    }
                                    TextButton(onClick = { onDeleteFavorite(fav) }) {
                                        Text("✕", color = chalkMuted, style = MaterialTheme.typography.labelSmall)
                                    }
                                }
                            }
                        }
                    }
                }
            } else {
                // Carte sous-bock d'ambiance pour équilibrer l'écran sur les grands formats
                Spacer(Modifier.height(16.dp))
                ChalkboardFrame(
                    modifier = Modifier.fillMaxWidth(),
                    contentPadding = 12.dp,
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("8+", style = MaterialTheme.typography.titleLarge, color = brassLight)
                            Text(stringResource(R.string.home_stat_modes), style = MaterialTheme.typography.labelSmall, color = chalkMuted)
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("100%", style = MaterialTheme.typography.titleLarge, color = brassLight)
                            Text(stringResource(R.string.home_stat_offline), style = MaterialTheme.typography.labelSmall, color = chalkMuted)
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("×2.5", style = MaterialTheme.typography.titleLarge, color = brassLight)
                            Text(stringResource(R.string.home_stat_loupe), style = MaterialTheme.typography.labelSmall, color = chalkMuted)
                        }
                    }
                }
            }

            Spacer(Modifier.height(18.dp))

            Text(
                text = stringResource(R.string.home_edition_badge),
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Medium,
                color = chalkMuted.copy(alpha = 0.72f),
            )
        }
    }
}

private fun formatMatchTitleForDisplay(raw: String): String =
    raw.split(' ').joinToString(" ") { token ->
        if (token.length > 2 && token == token.uppercase() && token.all { it.isLetter() }) {
            token.lowercase().replaceFirstChar { it.titlecase() }
        } else {
            token
        }
    }
