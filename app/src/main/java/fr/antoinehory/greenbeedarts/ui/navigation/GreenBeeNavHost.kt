package fr.antoinehory.greenbeedarts.ui.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import fr.antoinehory.greenbeedarts.GreenBeeApplication
import fr.antoinehory.greenbeedarts.data.preferences.UserPreferences
import fr.antoinehory.greenbeedarts.domain.model.PlaySessionType
import fr.antoinehory.greenbeedarts.domain.model.SavedRulesFavorite
import fr.antoinehory.greenbeedarts.domain.rules.DartRulesConfig
import fr.antoinehory.greenbeedarts.ui.game.GameRoute
import fr.antoinehory.greenbeedarts.ui.game.GameViewModel
import fr.antoinehory.greenbeedarts.ui.game.MatchLaunchConfig
import fr.antoinehory.greenbeedarts.ui.home.HomeScreen
import fr.antoinehory.greenbeedarts.ui.info.InfoScreen
import fr.antoinehory.greenbeedarts.ui.lobby.LobbyRoute
import fr.antoinehory.greenbeedarts.ui.lobby.LobbyViewModel
import fr.antoinehory.greenbeedarts.ui.rules.RulesScreen
import fr.antoinehory.greenbeedarts.ui.settings.SettingsRoute
import fr.antoinehory.greenbeedarts.ui.settings.SettingsViewModel
import fr.antoinehory.greenbeedarts.ui.setup.SetupScreen
import fr.antoinehory.greenbeedarts.ui.stats.StatsRoute
import fr.antoinehory.greenbeedarts.ui.stats.StatsViewModel
import kotlinx.coroutines.launch

private object GreenBeeRoutes {
    const val HOME = "home"
    const val SETUP = "setup"
    const val GAME = "game"
    const val STATS = "stats"
    const val SETTINGS = "settings"
    const val RULES = "rules"
    const val INFO = "info"
    const val LOBBY = "lobby"
}

/**
 * Navigation principale Lot 3 : HOME, SETUP (9 variantes + Custom + Favoris),
 * GAME (Virtuel + Compteur + Bots + Reprise Room + Moment Pub), STATS, SETTINGS,
 * RULES (codex + calculateur multi-routes Checkout) et INFO (Développeur & Confidentialité).
 */
@Composable
fun GreenBeeNavHost(modifier: Modifier = Modifier) {
    val navController = rememberNavController()
    val context = LocalContext.current
    val app = context.applicationContext as GreenBeeApplication
    val scope = rememberCoroutineScope()

    val latestInProgress by app.gameRepository.observeLatestInProgress()
        .collectAsStateWithLifecycle(initialValue = null)
    val favorites by app.gameRepository.observeFavorites()
        .collectAsStateWithLifecycle(initialValue = emptyList())
    val userPrefs by app.preferencesRepository.preferencesFlow
        .collectAsStateWithLifecycle(initialValue = UserPreferences())

    var pendingSessionType by remember { mutableStateOf(PlaySessionType.VIRTUAL_DARTS) }
    var editingFavorite by remember { mutableStateOf<SavedRulesFavorite?>(null) }
    var activeLaunchConfig by remember { mutableStateOf(MatchLaunchConfig()) }
    var pendingRulesScore by remember { mutableStateOf<Int?>(null) }

    NavHost(
        navController = navController,
        startDestination = GreenBeeRoutes.HOME,
        modifier = modifier,
    ) {
        composable(GreenBeeRoutes.HOME) {
            HomeScreen(
                onOpenVirtualSetup = {
                    editingFavorite = null
                    pendingSessionType = PlaySessionType.VIRTUAL_DARTS
                    navController.navigate(GreenBeeRoutes.SETUP)
                },
                onOpenScorerSetup = {
                    editingFavorite = null
                    pendingSessionType = PlaySessionType.REAL_BOARD_SCORER
                    navController.navigate(GreenBeeRoutes.SETUP)
                },
                onQuick501 = {
                    activeLaunchConfig = MatchLaunchConfig(
                        sessionType = PlaySessionType.VIRTUAL_DARTS,
                        rules = DartRulesConfig.quick501(difficulty = userPrefs.defaultDifficulty),
                        playerNames = listOf("Crock"),
                    )
                    navController.navigate(GreenBeeRoutes.GAME)
                },
                onQuickCricket = {
                    activeLaunchConfig = MatchLaunchConfig(
                        sessionType = PlaySessionType.REAL_BOARD_SCORER,
                        rules = DartRulesConfig.quickCricket(difficulty = userPrefs.defaultDifficulty),
                        playerNames = listOf("Crock", "Sean"),
                    )
                    navController.navigate(GreenBeeRoutes.GAME)
                },
                latestInProgress = latestInProgress,
                favorites = favorites,
                onResumeMatch = { summary ->
                    activeLaunchConfig = MatchLaunchConfig(
                        sessionType = summary.sessionType,
                        resumeMatchId = summary.matchId,
                    )
                    navController.navigate(GreenBeeRoutes.GAME)
                },
                onLaunchFavorite = { fav ->
                    activeLaunchConfig = MatchLaunchConfig(
                        sessionType = fav.sessionType,
                        rules = fav.rules,
                        playerNames = listOf("Crock"),
                    )
                    navController.navigate(GreenBeeRoutes.GAME)
                },
                onEditFavorite = { fav ->
                    editingFavorite = fav
                    pendingSessionType = fav.sessionType
                    navController.navigate(GreenBeeRoutes.SETUP)
                },
                onDuplicateFavorite = { fav ->
                    scope.launch { app.gameRepository.duplicateFavorite(fav) }
                },
                onDeleteFavorite = { fav ->
                    scope.launch { app.gameRepository.deleteFavorite(fav.id) }
                },
                onOpenStats = { navController.navigate(GreenBeeRoutes.STATS) },
                onOpenSettings = { navController.navigate(GreenBeeRoutes.SETTINGS) },
                onOpenRules = {
                    pendingRulesScore = null
                    navController.navigate(GreenBeeRoutes.RULES)
                },
                onOpenInfo = { navController.navigate(GreenBeeRoutes.INFO) },
                onOpenLobby = { navController.navigate(GreenBeeRoutes.LOBBY) },
            )
        }

        composable(GreenBeeRoutes.SETUP) {
            SetupScreen(
                initialSessionType = pendingSessionType,
                initialFavorite = editingFavorite,
                defaultLeftHanded = userPrefs.leftHanded,
                defaultTouchOnly = userPrefs.touchOnlyAim,
                defaultWireBounce = userPrefs.wireBounceEnabled,
                defaultDartCollision = userPrefs.dartCollisionEnabled,
                defaultDifficulty = userPrefs.defaultDifficulty,
                onBack = { navController.popBackStack() },
                onSaveFavorite = { name, rules, session, existingId ->
                    scope.launch {
                        app.gameRepository.saveFavorite(
                            name = name,
                            rules = rules,
                            sessionType = session,
                            existingId = existingId,
                        )
                    }
                },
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
                onOpenRules = { remainingScore ->
                    pendingRulesScore = remainingScore
                    navController.navigate(GreenBeeRoutes.RULES)
                },
            )
        }

        composable(GreenBeeRoutes.STATS) {
            val statsViewModel: StatsViewModel = viewModel()
            StatsRoute(
                viewModel = statsViewModel,
                onBack = { navController.popBackStack() },
            )
        }

        composable(GreenBeeRoutes.SETTINGS) {
            val settingsViewModel: SettingsViewModel = viewModel()
            SettingsRoute(
                viewModel = settingsViewModel,
                onBack = { navController.popBackStack() },
                onOpenRules = {
                    pendingRulesScore = null
                    navController.navigate(GreenBeeRoutes.RULES)
                },
                onOpenInfo = { navController.navigate(GreenBeeRoutes.INFO) },
            )
        }

        composable(GreenBeeRoutes.RULES) {
            RulesScreen(
                initialScore = pendingRulesScore,
                defaultPreferredDouble = userPrefs.preferredDouble,
                onPreferredDoubleChange = { doubleNum ->
                    scope.launch { app.preferencesRepository.setPreferredDouble(doubleNum) }
                },
                onBack = { navController.popBackStack() },
            )
        }

        composable(GreenBeeRoutes.INFO) {
            InfoScreen(
                onBack = { navController.popBackStack() },
            )
        }

        composable(GreenBeeRoutes.LOBBY) {
            val lobbyViewModel: LobbyViewModel = viewModel()
            LobbyRoute(
                viewModel = lobbyViewModel,
                onBack = { navController.popBackStack() },
                onMatchStarted = {
                    val mpSession = app.multiplayerController.state.value
                    activeLaunchConfig = MatchLaunchConfig(
                        sessionType = mpSession.currentSessionType,
                        isMultiplayer = true,
                    )
                    navController.navigate(GreenBeeRoutes.GAME)
                },
            )
        }
    }
}
