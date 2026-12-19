package com.a0768_1.ui.navigation

import androidx.compose.runtime.Composable
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.a0768_1.ui.home.HomeScreen
import com.a0768_1.ui.puzzle.PuzzleScreen
import com.a0768_1.ui.crop.LongImageCropScreen
import com.a0768_1.ui.history.HistoryScreen
import com.a0768_1.ui.settings.SettingsScreen
import com.a0768_1.ui.search.SearchScreen
import com.a0768_1.ui.privatevault.PrivateVaultScreen
import com.a0768_1.ui.player.MediaBrowserScreen

object Routes {
    const val HOME = "home"
    const val PUZZLE = "puzzle"
    const val CROP = "crop"
    const val HISTORY = "history"
    const val SETTINGS = "settings"
    const val SEARCH = "search"
    const val PRIVATE = "private"
    const val MEDIA = "media"
}

@Composable
fun AppNavGraph() {
    val navController = rememberNavController()
    NavHost(navController = navController, startDestination = Routes.HOME) {
        composable(Routes.HOME) {
            HomeScreen(
                onPuzzle = { navController.navigate(Routes.PUZZLE) },
                onCrop = { navController.navigate(Routes.CROP) },
                onHistory = { navController.navigate(Routes.HISTORY) },
                onSettings = { navController.navigate(Routes.SETTINGS) },
                onSearch = { navController.navigate(Routes.SEARCH) },
                onMedia = { navController.navigate(Routes.MEDIA) }
            )
        }
        composable(Routes.PUZZLE) {
            PuzzleScreen(onBack = { navController.popBackStack() })
        }
        composable(Routes.CROP) {
            LongImageCropScreen(onBack = { navController.popBackStack() })
        }
        composable(Routes.HISTORY) {
            HistoryScreen(onBack = { navController.popBackStack() })
        }
        composable(Routes.SETTINGS) {
            SettingsScreen(onBack = { navController.popBackStack() })
        }
        composable(Routes.SEARCH) {
            SearchScreen(
                onBack = { navController.popBackStack() },
                onEnterPrivate = { navController.navigate(Routes.PRIVATE) }
            )
        }
        composable(Routes.PRIVATE) {
            PrivateVaultScreen(onBack = { navController.popBackStack() })
        }
        composable(Routes.MEDIA) {
            MediaBrowserScreen(onBack = { navController.popBackStack() })
        }
    }
}
