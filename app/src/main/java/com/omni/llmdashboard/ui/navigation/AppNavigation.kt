package com.omni.llmdashboard.ui.navigation

import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChatBubbleOutline
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.PersonOutline
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.omni.llmdashboard.data.local.OmniCookieManager
import com.omni.llmdashboard.engine.HeadlessWebViewPool
import com.omni.llmdashboard.ui.screens.history.HistoryScreen
import com.omni.llmdashboard.ui.screens.home.HomeScreen
import com.omni.llmdashboard.ui.screens.settings.SettingsScreen
import com.omni.llmdashboard.ui.theme.*
import javax.inject.Inject

sealed class Screen(val route: String, val icon: androidx.compose.ui.graphics.vector.ImageVector, val label: String) {
    object Home     : Screen("home", Icons.Rounded.ChatBubbleOutline, "Chat")
    object History  : Screen("history", Icons.Rounded.History, "History")
    object Settings : Screen("settings", Icons.Rounded.PersonOutline, "Accounts")
}

@Composable
fun AppNavigation(
    navController: NavHostController = rememberNavController(),
    webViewPool: HeadlessWebViewPool,
    cookieManager: OmniCookieManager
) {
    val items = listOf(Screen.Home, Screen.History, Screen.Settings)
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = navBackStackEntry?.destination

    Scaffold(
        bottomBar = {
            NavigationBar(
                containerColor = Paper,
                contentColor = Ink
            ) {
                items.forEach { screen ->
                    NavigationBarItem(
                        icon = { Icon(screen.icon, contentDescription = screen.label) },
                        label = { Text(screen.label) },
                        selected = currentDestination?.hierarchy?.any { it.route == screen.route } == true,
                        onClick = {
                            navController.navigate(screen.route) {
                                popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                                launchSingleTop = true
                                restoreState = true
                            }
                        },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = Ink,
                            selectedTextColor = Ink,
                            unselectedIconColor = Ink4,
                            unselectedTextColor = Ink4,
                            indicatorColor = Paper2
                        )
                    )
                }
            }
        }
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = Screen.Home.route,
            modifier = Modifier.padding(innerPadding),
            enterTransition  = { fadeIn(tween(220)) },
            exitTransition   = { fadeOut(tween(220)) },
            popEnterTransition  = { fadeIn(tween(220)) },
            popExitTransition   = { fadeOut(tween(220)) }
        ) {
            composable(Screen.Home.route) {
                HomeScreen(
                    webViewPool = webViewPool,
                    onNavigateToSettings = { navController.navigate(Screen.Settings.route) }
                )
            }

            composable(Screen.History.route) {
                HistoryScreen()
            }

            composable(Screen.Settings.route) {
                SettingsScreen(cookieManager = cookieManager)
            }
        }
    }
}
