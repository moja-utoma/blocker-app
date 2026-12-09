package com.whatever.blocker.ui.navigation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.ui.graphics.vector.ImageVector

enum class TopLevelDestination(
    val route: String,
    val label: String,
    val icon: ImageVector,
) {
    DASHBOARD("dashboard", "Dashboard", Icons.Filled.Home),
    GROUPS("groups", "Groups", Icons.Filled.Lock),
    PAUSES("pauses", "Pauses", Icons.Filled.PlayArrow),
    STATUS("status", "Status", Icons.Filled.Info),
}