package com.example.presentation.navigation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Cable
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.WifiTethering
import androidx.compose.material.icons.outlined.Cable
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Speed
import androidx.compose.material.icons.outlined.WifiTethering
import androidx.compose.ui.graphics.vector.ImageVector

object EtherLinkRoutes {
    const val ROUTE_HOME = "home"
    const val ROUTE_ETHERNET = "ethernet"
    const val ROUTE_SPEED_TEST = "speed_test"
    const val ROUTE_SHARING = "sharing"
    const val ROUTE_SETTINGS = "settings"

    // Secondary screens
    const val ROUTE_MONITOR = "live_monitor"
    const val ROUTE_NETWORK_MANAGER = "network_manager"
    const val ROUTE_DIAGNOSTICS = "diagnostics"
    const val ROUTE_HISTORY = "history"
}

data class BottomNavDestination(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

val etherLinkBottomDestinations = listOf(
    BottomNavDestination(
        route = EtherLinkRoutes.ROUTE_HOME,
        label = "Home",
        selectedIcon = Icons.Filled.Dashboard,
        unselectedIcon = Icons.Outlined.Dashboard,
        testTag = "nav_home"
    ),
    BottomNavDestination(
        route = EtherLinkRoutes.ROUTE_ETHERNET,
        label = "Ethernet",
        selectedIcon = Icons.Filled.Cable,
        unselectedIcon = Icons.Outlined.Cable,
        testTag = "nav_ethernet"
    ),
    BottomNavDestination(
        route = EtherLinkRoutes.ROUTE_SPEED_TEST,
        label = "Speed Test",
        selectedIcon = Icons.Filled.Speed,
        unselectedIcon = Icons.Outlined.Speed,
        testTag = "nav_speed_test"
    ),
    BottomNavDestination(
        route = EtherLinkRoutes.ROUTE_SHARING,
        label = "Sharing",
        selectedIcon = Icons.Filled.WifiTethering,
        unselectedIcon = Icons.Outlined.WifiTethering,
        testTag = "nav_sharing"
    ),
    BottomNavDestination(
        route = EtherLinkRoutes.ROUTE_SETTINGS,
        label = "Settings",
        selectedIcon = Icons.Filled.Settings,
        unselectedIcon = Icons.Outlined.Settings,
        testTag = "nav_settings"
    )
)
