package fr.antoinehory.greenbeedarts.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import fr.antoinehory.greenbeedarts.domain.cosmetics.CosmeticCatalog
import fr.antoinehory.greenbeedarts.domain.cosmetics.CosmeticLoadout

/**
 * Injection de l'équipement cosmétique actif dans tout l'arbre Compose (prêt pour les futurs skins).
 */
val LocalCosmeticLoadout = staticCompositionLocalOf<CosmeticLoadout> {
    CosmeticCatalog.defaultLoadout
}

private val GreenBeeDarkColorScheme = darkColorScheme(
    primary = PubBrassLight,
    onPrimary = PubWoodDark,
    primaryContainer = PubEmerald,
    onPrimaryContainer = PubFoamCream,
    secondary = PubEmeraldBright,
    onSecondary = PubFoamCream,
    secondaryContainer = PubWoodMid,
    onSecondaryContainer = PubChalkText,
    tertiary = PubBrassMid,
    onTertiary = PubWoodDark,
    background = PubBackgroundDeep,
    onBackground = PubChalkText,
    surface = PubChalkBg,
    onSurface = PubChalkText,
    surfaceVariant = PubWoodDark,
    onSurfaceVariant = PubChalkMuted,
    outline = PubBrassDark,
    error = PubCrimsonBright,
    onError = PubFoamCream,
)

@Composable
fun GreenBeeTheme(
    cosmeticLoadout: CosmeticLoadout = CosmeticCatalog.defaultLoadout,
    content: @Composable () -> Unit,
) {
    CompositionLocalProvider(LocalCosmeticLoadout provides cosmeticLoadout) {
        MaterialTheme(
            colorScheme = GreenBeeDarkColorScheme,
            typography = PubTypography,
            content = content,
        )
    }
}

/** Utilitaire conversion ARGB Long pur Kotlin -> Compose Color. */
fun Long.toComposeColor(): Color = Color(this)
