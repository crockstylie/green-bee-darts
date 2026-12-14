package fr.antoinehory.greenbeedarts

import android.content.Context
import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import fr.antoinehory.greenbeedarts.data.preferences.LocaleHelper
import fr.antoinehory.greenbeedarts.ui.navigation.GreenBeeNavHost
import fr.antoinehory.greenbeedarts.ui.theme.GreenBeeTheme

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

        setContent {
            GreenBeeTheme {
                GreenBeeNavHost()
            }
        }
    }
}
