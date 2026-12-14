package fr.antoinehory.greenbeedarts

import android.content.Context
import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import fr.antoinehory.greenbeedarts.data.audio.PubSoundEvent
import fr.antoinehory.greenbeedarts.data.preferences.LocaleHelper
import fr.antoinehory.greenbeedarts.data.preferences.UserPreferences
import fr.antoinehory.greenbeedarts.domain.achievement.AchievementProgress
import fr.antoinehory.greenbeedarts.ui.components.AchievementToastBanner
import fr.antoinehory.greenbeedarts.ui.navigation.GreenBeeNavHost
import fr.antoinehory.greenbeedarts.ui.theme.GreenBeeTheme
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {

    override fun attachBaseContext(newBase: Context) {
        super.attachBaseContext(LocaleHelper.wrapContext(newBase))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
        )
        super.onCreate(savedInstanceState)
        window.isNavigationBarContrastEnforced = false

        val app = application as GreenBeeApplication
        app.soundEngine.prewarm()

        // Auth silencieuse Play Jeux v2 & rejeu file d'attente hors-ligne (non bloquant)
        lifecycleScope.launch {
            val signedIn = app.playGamesService.checkSilentAuth(this@MainActivity)
            if (signedIn) {
                app.gameRepository.replayPendingSync(this@MainActivity)
                app.gameRepository.syncCloudSave(this@MainActivity)
            }
        }

        setContent {
            val prefs by app.preferencesRepository.preferencesFlow
                .collectAsStateWithLifecycle(initialValue = UserPreferences())
            var activeToast by remember { mutableStateOf<AchievementProgress?>(null) }

            LaunchedEffect(Unit) {
                app.achievementToasts.collect { unlocked ->
                    activeToast = unlocked
                    app.soundEngine.play(PubSoundEvent.PUB_BELL)
                    app.haptics.trigger(PubSoundEvent.PUB_BELL)
                    delay(3_200L)
                    if (activeToast?.id == unlocked.id) {
                        activeToast = null
                    }
                }
            }

            GreenBeeTheme {
                Box(modifier = Modifier.fillMaxSize()) {
                    GreenBeeNavHost()
                    AchievementToastBanner(
                        achievement = activeToast,
                        reduceAnimations = prefs.reduceAnimations,
                        onDismiss = { activeToast = null },
                        modifier = Modifier.align(Alignment.TopCenter),
                    )
                }
            }
        }
    }
}
