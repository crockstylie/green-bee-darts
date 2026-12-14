package fr.antoinehory.greenbeedarts.ui.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import fr.antoinehory.greenbeedarts.domain.model.PlaySessionType
import fr.antoinehory.greenbeedarts.domain.rules.DartRulesConfig
import fr.antoinehory.greenbeedarts.ui.game.GameRoute
import fr.antoinehory.greenbeedarts.ui.game.GameViewModel
import fr.antoinehory.greenbeedarts.ui.game.MatchLaunchConfig
import fr.antoinehory.greenbeedarts.ui.home.HomeScreen
import fr.antoinehory.greenbeedarts.ui.setup.SetupScreen

private object GreenBeeRoutes {
    const val HOME = "home"
    const val SETUP = "setup"
    const val GAME = "game"
}

/**
 * Navigation principale du Lot 1 (HOME -> SETUP -> GAME).
 */
@Composable
fun GreenBeeNavHost(modifier: Modifier = Modifier) {
    val navController = rememberNavController()
    var pendingSessionType by remember { mutableStateOf(PlaySessionType.VIRTUAL_DARTS) }
    var activeLaunchConfig by remember { mutableStateOf(MatchLaunchConfig()) }

    NavHost(
        navController = navController,
        startDestination = GreenBeeRoutes.HOME,
        modifier = modifier,
    ) {
        composable(GreenBeeRoutes.HOME) {
            HomeScreen(
                onOpenVirtualSetup = {
                    pendingSessionType = PlaySessionType.VIRTUAL_DARTS
                    navController.navigate(GreenBeeRoutes.SETUP)
                },
                onOpenScorerSetup = {
                    pendingSessionType = PlaySessionType.REAL_BOARD_SCORER
                    navController.navigate(GreenBeeRoutes.SETUP)
                },
                onQuick501 = {
                    activeLaunchConfig = MatchLaunchConfig(
                        sessionType = PlaySessionType.VIRTUAL_DARTS,
                        rules = DartRulesConfig.quick501(),
                        playerNames = listOf("Crock"),
                    )
                    navController.navigate(GreenBeeRoutes.GAME)
                },
                onQuickCricket = {
                    activeLaunchConfig = MatchLaunchConfig(
                        sessionType = PlaySessionType.REAL_BOARD_SCORER,
                        rules = DartRulesConfig.quickCricket(),
                        playerNames = listOf("Crock", "Sean"),
                    )
                    navController.navigate(GreenBeeRoutes.GAME)
                },
            )
        }

        composable(GreenBeeRoutes.SETUP) {
            SetupScreen(
                initialSessionType = pendingSessionType,
                onBack = { navController.popBackStack() },
                onStartMatch = { config ->
                    activeLaunchConfig = config
                    navController.navigate(GreenBeeRoutes.GAME)
                },
            )
        }

        composable(GreenBeeRoutes.GAME) {
            val gameViewModel: GameViewModel = viewModel()
            GameRoute(
                viewModel = gameViewModel,
                launchConfig = activeLaunchConfig,
                onBackHome = {
                    navController.popBackStack(GreenBeeRoutes.HOME, inclusive = false)
                },
            )
        }
    }
}
