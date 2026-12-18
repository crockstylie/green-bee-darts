package fr.antoinehory.greenbeedarts.ui.info

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import fr.antoinehory.greenbeedarts.R
import fr.antoinehory.greenbeedarts.ui.components.BrassActionButton
import fr.antoinehory.greenbeedarts.ui.components.ChalkboardFrame
import fr.antoinehory.greenbeedarts.ui.components.PubWoodBackground
import fr.antoinehory.greenbeedarts.ui.components.SlateActionButton
import fr.antoinehory.greenbeedarts.ui.components.SlateBackButton
import fr.antoinehory.greenbeedarts.ui.theme.LocalCosmeticLoadout
import fr.antoinehory.greenbeedarts.ui.theme.toComposeColor

private const val DEV_WEBSITE = "https://antoinehory.fr"
private const val DEV_EMAIL = "contact@antoinehory.fr"
private const val DEV_PAYPAL = "https://paypal.me/kuroku"
private const val PLAY_STORE_APP_MARKET = "market://details?id=fr.antoinehory.greenbeedarts"
private const val PLAY_STORE_APP_WEB = "https://play.google.com/store/apps/details?id=fr.antoinehory.greenbeedarts"
private const val PLAY_STORE_DEV_MARKET = "market://search?q=pub:Crock"
private const val PLAY_STORE_DEV_WEB = "https://play.google.com/store/search?q=pub:Crock&c=apps"

private data class SocialLink(
    val iconRes: Int,
    val label: String,
    val url: String,
)

private val SOCIAL_LINKS = listOf(
    SocialLink(R.drawable.ic_social_web, "Web", "https://antoinehory.fr"),
    SocialLink(R.drawable.ic_social_github, "GitHub", "https://github.com/kuroku"),
    SocialLink(R.drawable.ic_social_x, "X", "https://x.com/antoinehory"),
    SocialLink(R.drawable.ic_social_linkedin, "LinkedIn", "https://www.linkedin.com/in/antoinehory"),
    SocialLink(R.drawable.ic_social_youtube, "YouTube", "https://www.youtube.com/@antoinehory"),
    SocialLink(R.drawable.ic_social_instagram, "Instagram", "https://www.instagram.com/antoinehory"),
)

/**
 * Fiche Développeur & Confidentialité alignée sur le standard Antoine Crock HORY.
 */
@Composable
fun InfoScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val ambience = LocalCosmeticLoadout.current.pubAmbience
    val brassLight = ambience.brassLightHex.toComposeColor()
    val emerald = ambience.emeraldBannerHex.toComposeColor()
    val chalkText = ambience.chalkTextHex.toComposeColor()
    val chalkMuted = ambience.chalkMutedHex.toComposeColor()

    val versionLabel = remember(context) { readVersionName(context) }

    PubWoodBackground(modifier = modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                SlateBackButton(onClick = onBack)
                Spacer(Modifier.width(12.dp))
                Text(
                    text = stringResource(R.string.info_title),
                    style = MaterialTheme.typography.headlineSmall,
                    color = brassLight,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            Image(
                painter = painterResource(R.drawable.green_bee_emblem),
                contentDescription = stringResource(R.string.app_name),
                modifier = Modifier.size(116.dp),
            )

            Text(
                text = "${stringResource(R.string.app_name)} • v$versionLabel",
                style = MaterialTheme.typography.titleLarge,
                color = brassLight,
            )

            // Identité développeur & contacts directs
            ChalkboardFrame(modifier = Modifier.fillMaxWidth()) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = stringResource(R.string.info_developer_header).uppercase(),
                        style = MaterialTheme.typography.labelSmall,
                        color = brassLight,
                    )
                    Text(
                        text = "Antoine « Crock » Hory",
                        style = MaterialTheme.typography.titleMedium,
                        color = chalkText,
                        fontWeight = FontWeight.Bold,
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        SlateActionButton(
                            text = "antoinehory.fr",
                            onClick = { openUrl(context, DEV_WEBSITE) },
                            modifier = Modifier.weight(1f),
                        )
                        SlateActionButton(
                            text = stringResource(R.string.info_contact_mail),
                            onClick = { openEmail(context, DEV_EMAIL) },
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }

            // Actions Play Store & soutien
            ChalkboardFrame(modifier = Modifier.fillMaxWidth()) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    BrassActionButton(
                        text = stringResource(R.string.info_rate_app),
                        leadingIconRes = R.drawable.ic_star,
                        onClick = { openMarketOrWeb(context, PLAY_STORE_APP_MARKET, PLAY_STORE_APP_WEB) },
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        SlateActionButton(
                            text = stringResource(R.string.info_more_apps),
                            onClick = { openMarketOrWeb(context, PLAY_STORE_DEV_MARKET, PLAY_STORE_DEV_WEB) },
                            modifier = Modifier.weight(1f),
                        )
                        SlateActionButton(
                            text = stringResource(R.string.info_support_paypal),
                            leadingIconRes = R.drawable.ic_support_pint,
                            onClick = { openUrl(context, DEV_PAYPAL) },
                            accent = emerald,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }

            // 6 icônes vectorielles réseaux sociaux
            ChalkboardFrame(modifier = Modifier.fillMaxWidth()) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = stringResource(R.string.info_socials).uppercase(),
                        style = MaterialTheme.typography.labelSmall,
                        color = brassLight,
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                    ) {
                        SOCIAL_LINKS.forEach { link ->
                            Surface(
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable { openUrl(context, link.url) },
                                shape = RoundedCornerShape(10.dp),
                                color = emerald.copy(alpha = 0.65f),
                                border = BorderStroke(1.dp, brassLight.copy(alpha = 0.6f)),
                            ) {
                                Icon(
                                    painter = painterResource(link.iconRes),
                                    contentDescription = link.label,
                                    tint = brassLight,
                                    modifier = Modifier.padding(10.dp),
                                )
                            }
                        }
                    }
                }
            }

            // Résumé confidentialité
            ChalkboardFrame(modifier = Modifier.fillMaxWidth()) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = stringResource(R.string.info_privacy_title).uppercase(),
                        style = MaterialTheme.typography.labelSmall,
                        color = brassLight,
                    )
                    Text(
                        text = stringResource(R.string.info_privacy_body),
                        style = MaterialTheme.typography.bodyMedium,
                        color = chalkMuted,
                        textAlign = TextAlign.Start,
                    )
                }
            }

            Text(
                text = "© 2026 Antoine Crock Hory • Green Bee Darts",
                style = MaterialTheme.typography.bodySmall,
                color = chalkMuted.copy(alpha = 0.72f),
            )
            Spacer(Modifier.height(6.dp))
        }
    }
}

private fun readVersionName(context: Context): String = runCatching {
    val pkgInfo = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        context.packageManager.getPackageInfo(
            context.packageName,
            PackageManager.PackageInfoFlags.of(0),
        )
    } else {
        @Suppress("DEPRECATION")
        context.packageManager.getPackageInfo(context.packageName, 0)
    }
    pkgInfo.versionName ?: "1.0.0"
}.getOrDefault("0.3.0")

private fun openUrl(context: Context, url: String) {
    runCatching {
        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
    }
}

private fun openEmail(context: Context, address: String) {
    runCatching {
        context.startActivity(Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:$address")))
    }
}

private fun openMarketOrWeb(context: Context, marketUri: String, webUrl: String) {
    try {
        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(marketUri)))
    } catch (_: ActivityNotFoundException) {
        openUrl(context, webUrl)
    }
}
