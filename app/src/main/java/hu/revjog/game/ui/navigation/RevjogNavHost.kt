package hu.revjog.game.ui.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import hu.revjog.game.engine.model.GameMode
import hu.revjog.game.ui.screens.AboutScreen
import hu.revjog.game.ui.screens.AchievementsScreen
import hu.revjog.game.ui.screens.GameConfigScreen
import hu.revjog.game.ui.screens.GameplayScreen
import hu.revjog.game.ui.screens.MainMenuScreen
import hu.revjog.game.ui.screens.ReplayScreen
import hu.revjog.game.ui.screens.ResultsScreen
import hu.revjog.game.ui.screens.SettingsScreen
import hu.revjog.game.ui.screens.SplashScreen
import hu.revjog.game.ui.screens.StatisticsScreen
import hu.revjog.game.ui.screens.TutorialScreen
import hu.revjog.game.ui.viewmodel.AchievementsViewModel
import hu.revjog.game.ui.viewmodel.GameplayViewModel
import hu.revjog.game.ui.viewmodel.MainMenuViewModel
import hu.revjog.game.ui.viewmodel.ReplayViewModel
import hu.revjog.game.ui.viewmodel.SettingsViewModel
import hu.revjog.game.ui.viewmodel.StatisticsViewModel
import hu.revjog.game.ui.viewmodel.TutorialViewModel

object Routes {
    const val SPLASH = "splash"
    const val MENU = "menu"
    const val CONFIG = "config/{mode}"
    const val GAMEPLAY = "gameplay"
    const val RESULTS = "results"
    const val REPLAY = "replay/{matchId}"
    const val TUTORIAL = "tutorial"
    const val STATISTICS = "statistics"
    const val ACHIEVEMENTS = "achievements"
    const val SETTINGS = "settings"
    const val ABOUT = "about"

    fun config(mode: GameMode) = "config/${mode.name}"
    fun replay(matchId: Long) = "replay/$matchId"
}

@Composable
fun RevjogNavHost() {
    val navController = rememberNavController()
    // Shared GameplayViewModel scoped to the activity so ResultsScreen reads exact final match state
    val gameplayViewModel: GameplayViewModel = hiltViewModel()
    val settings by gameplayViewModel.settings.collectAsStateWithLifecycle()

    NavHost(navController = navController, startDestination = Routes.SPLASH) {
        composable(Routes.SPLASH) {
            SplashScreen(
                onSplashComplete = {
                    navController.navigate(Routes.MENU) {
                        popUpTo(Routes.SPLASH) { inclusive = true }
                    }
                }
            )
        }

        composable(Routes.MENU) {
            val menuVm: MainMenuViewModel = hiltViewModel()
            val hasSaved by menuVm.hasSavedGame.collectAsStateWithLifecycle()
            MainMenuScreen(
                hasSavedGame = hasSaved,
                onContinueGame = {
                    gameplayViewModel.resumeSavedGame()
                    navController.navigate(Routes.GAMEPLAY)
                },
                onOpenConfig = { mode -> navController.navigate(Routes.config(mode)) },
                onOpenTutorial = { navController.navigate(Routes.TUTORIAL) },
                onOpenStatistics = { navController.navigate(Routes.STATISTICS) },
                onOpenAchievements = { navController.navigate(Routes.ACHIEVEMENTS) },
                onOpenSettings = { navController.navigate(Routes.SETTINGS) },
                onOpenAbout = { navController.navigate(Routes.ABOUT) }
            )
        }

        composable(
            route = Routes.CONFIG,
            arguments = listOf(navArgument("mode") { type = NavType.StringType })
        ) { entry ->
            val modeArg = entry.arguments?.getString("mode")
            val initialMode = runCatching { GameMode.valueOf(modeArg ?: "") }.getOrDefault(GameMode.VS_AI)
            GameConfigScreen(
                initialMode = initialMode,
                onBack = { navController.popBackStack() },
                onStartMatch = { config ->
                    gameplayViewModel.startNewMatch(config)
                    navController.navigate(Routes.GAMEPLAY) {
                        popUpTo(Routes.MENU)
                    }
                }
            )
        }

        composable(Routes.GAMEPLAY) {
            GameplayScreen(
                viewModel = gameplayViewModel,
                onNavigateBackToMenu = {
                    navController.navigate(Routes.MENU) {
                        popUpTo(Routes.MENU) { inclusive = true }
                    }
                },
                onMatchFinished = {
                    navController.navigate(Routes.RESULTS) {
                        popUpTo(Routes.GAMEPLAY) { inclusive = true }
                    }
                }
            )
        }

        composable(Routes.RESULTS) {
            val uiState by gameplayViewModel.uiState.collectAsStateWithLifecycle()
            ResultsScreen(
                gameplayUiState = uiState,
                settings = settings,
                onRematch = {
                    gameplayViewModel.rematch()
                    navController.navigate(Routes.GAMEPLAY) {
                        popUpTo(Routes.RESULTS) { inclusive = true }
                    }
                },
                onReplay = { matchId -> navController.navigate(Routes.replay(matchId)) },
                onMainMenu = {
                    navController.navigate(Routes.MENU) {
                        popUpTo(Routes.MENU) { inclusive = true }
                    }
                }
            )
        }

        composable(
            route = Routes.REPLAY,
            arguments = listOf(navArgument("matchId") { type = NavType.LongType })
        ) { entry ->
            val matchId = entry.arguments?.getLong("matchId") ?: 0L
            val replayVm: ReplayViewModel = hiltViewModel()
            ReplayScreen(
                matchId = matchId,
                viewModel = replayVm,
                settings = settings,
                onBack = { navController.popBackStack() }
            )
        }

        composable(Routes.TUTORIAL) {
            val tutorialVm: TutorialViewModel = hiltViewModel()
            TutorialScreen(
                viewModel = tutorialVm,
                settings = settings,
                onBack = { navController.popBackStack() }
            )
        }

        composable(Routes.STATISTICS) {
            val statsVm: StatisticsViewModel = hiltViewModel()
            StatisticsScreen(
                viewModel = statsVm,
                onBack = { navController.popBackStack() },
                onReplayMatch = { matchId -> navController.navigate(Routes.replay(matchId)) }
            )
        }

        composable(Routes.ACHIEVEMENTS) {
            val achVm: AchievementsViewModel = hiltViewModel()
            AchievementsScreen(
                viewModel = achVm,
                onBack = { navController.popBackStack() }
            )
        }

        composable(Routes.SETTINGS) {
            val settingsVm: SettingsViewModel = hiltViewModel()
            SettingsScreen(
                viewModel = settingsVm,
                onBack = { navController.popBackStack() }
            )
        }

        composable(Routes.ABOUT) {
            AboutScreen(onBack = { navController.popBackStack() })
        }
    }
}
