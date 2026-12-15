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
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.whatever.blocker.AppContainer
import com.whatever.blocker.ui.groups.GroupEditorScreen
import com.whatever.blocker.ui.groups.GroupsScreen
import com.whatever.blocker.ui.screens.DashboardScreen
import com.whatever.blocker.ui.screens.HealthAndDebugScreen
import com.whatever.blocker.ui.screens.PlaceholderScreen

private const val PERMISSIONS_ROUTE = "permissions"
private const val GROUP_EDITOR_ROUTE = "group_editor"

private fun NavHostController.navigateTopLevel(route: String) {
    navigate(route) {
        popUpTo(graph.findStartDestination().id) { saveState = true }
        launchSingleTop = true
        restoreState = true
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun BlockerRoot(container: AppContainer) {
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
                            onClick = { navController.navigateTopLevel(destination.route) },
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
                            container = container,
                            onOpenPermissions = {
                                navController.navigate(PERMISSIONS_ROUTE) { launchSingleTop = true }
                            },
                            onOpenGroups = { navController.navigateTopLevel(TopLevelDestination.GROUPS.route) },
                        )
                        TopLevelDestination.GROUPS -> GroupsScreen(
                            container = container,
                            onNewGroup = { navController.navigate("$GROUP_EDITOR_ROUTE/0") },
                            onEditGroup = { id -> navController.navigate("$GROUP_EDITOR_ROUTE/$id") },
                        )
                        else -> PlaceholderScreen(title = destination.label)
                    }
                }
            }

            composable(PERMISSIONS_ROUTE) {
                HealthAndDebugScreen(
                    serviceStateHolder = container.serviceStateHolder,
                    foregroundAppDetector = container.foregroundAppDetector,
                    onNavigateBack = { navController.popBackStack() },
                )
            }

            composable(
                route = "$GROUP_EDITOR_ROUTE/{groupId}",
                arguments = listOf(navArgument("groupId") { type = NavType.LongType }),
            ) { entry ->
                GroupEditorScreen(
                    container = container,
                    groupId = entry.arguments?.getLong("groupId") ?: 0L,
                    onClose = { navController.popBackStack() },
                )
            }
        }
    }
}