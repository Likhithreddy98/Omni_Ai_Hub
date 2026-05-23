package com.omni.llmdashboard.ui.navigation

import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.runtime.Composable
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.omni.llmdashboard.data.local.OmniCookieManager
import com.omni.llmdashboard.engine.HeadlessWebViewPool
import com.omni.llmdashboard.ui.screens.home.HomeScreen
import com.omni.llmdashboard.ui.screens.settings.SettingsScreen
import javax.inject.Inject

sealed class Screen(val route: String) {
    object Home     : Screen("home")
    object Settings : Screen("settings")
}

@Composable
fun AppNavigation(
    navController: NavHostController = rememberNavController(),
    webViewPool: HeadlessWebViewPool,
    cookieManager: OmniCookieManager
) {
    NavHost(
        navController = navController,
        startDestination = Screen.Home.route,
        enterTransition  = { slideInHorizontally(initialOffsetX = { it }) + fadeIn(tween(220)) },
        exitTransition   = { slideOutHorizontally(targetOffsetX = { -it / 3 }) + fadeOut(tween(220)) },
        popEnterTransition  = { slideInHorizontally(initialOffsetX = { -it }) + fadeIn(tween(220)) },
        popExitTransition   = { slideOutHorizontally(targetOffsetX = { it }) + fadeOut(tween(220)) }
    ) {
        composable(Screen.Home.route) {
            HomeScreen(
                webViewPool = webViewPool,
                onNavigateToSettings = { navController.navigate(Screen.Settings.route) }
            )
        }

        composable(Screen.Settings.route) {
            SettingsScreen(cookieManager = cookieManager)
        }
    }
}
