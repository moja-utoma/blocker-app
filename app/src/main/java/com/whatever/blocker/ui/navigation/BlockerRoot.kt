package com.whatever.blocker.ui.navigation

import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.whatever.blocker.service.ForegroundAppDetector
import com.whatever.blocker.service.ServiceStateHolder
import com.whatever.blocker.ui.screens.DashboardScreen
import com.whatever.blocker.ui.screens.HealthAndDebugScreen
import com.whatever.blocker.ui.screens.PlaceholderScreen

private const val PERMISSIONS_ROUTE = "permissions"

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun BlockerRoot(
    serviceStateHolder: ServiceStateHolder,
    foregroundAppDetector: ForegroundAppDetector,
) {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route
    val showBottomBar = TopLevelDestination.entries.any { it.route == currentRoute }

    Scaffold(
        bottomBar = {
            if (showBottomBar) {
                NavigationBar {
                    TopLevelDestination.entries.forEach { destination ->
                        NavigationBarItem(
                            selected = currentRoute == destination.route,
                            onClick = {
                                navController.navigate(destination.route) {
                                    popUpTo(navController.graph.findStartDestination().id) {
                                        saveState = true
                                    }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            },
                            icon = { Icon(destination.icon, contentDescription = destination.label) },
                            label = { Text(destination.label) },
                        )
                    }
                }
            }
        },
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = TopLevelDestination.DASHBOARD.route,
            modifier = Modifier
                .padding(innerPadding)
                .consumeWindowInsets(innerPadding),
        ) {
            TopLevelDestination.entries.forEach { destination ->
                composable(destination.route) {
                    when (destination) {
                        TopLevelDestination.DASHBOARD -> DashboardScreen(
                            onOpenPermissions = {
                                navController.navigate(PERMISSIONS_ROUTE) {
                                    launchSingleTop = true
                                }
                            },
                        )
                        else -> PlaceholderScreen(title = destination.label)
                    }
                }
            }

            composable(PERMISSIONS_ROUTE) {
                HealthAndDebugScreen(
                    serviceStateHolder = serviceStateHolder,
                    foregroundAppDetector = foregroundAppDetector,
                    onNavigateBack = { navController.popBackStack() },
                )
            }
        }
    }
}
