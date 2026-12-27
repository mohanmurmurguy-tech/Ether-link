package com.example.presentation.navigation

import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.presentation.EtherLinkViewModel
import com.example.presentation.dashboard.DashboardScreen
import com.example.presentation.diagnostics.DiagnosticsScreen
import com.example.presentation.ethernet.EthernetScreen
import com.example.presentation.history.HistoryScreen
import com.example.presentation.monitor.LiveMonitorScreen
import com.example.presentation.networkpriority.NetworkManagerScreen
import com.example.presentation.settings.SettingsScreen
import com.example.presentation.sharing.SharingScreen
import com.example.presentation.speedtest.SpeedTestScreen

@Composable
fun EtherLinkAppRoot(viewModel: EtherLinkViewModel) {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route ?: EtherLinkRoutes.ROUTE_HOME

    val ethernetState by viewModel.ethernetState.collectAsStateWithLifecycle()
    val networkOverview by viewModel.networkOverview.collectAsStateWithLifecycle()
    val sharingState by viewModel.sharingState.collectAsStateWithLifecycle()
    val speedTestProgress by viewModel.speedTestProgress.collectAsStateWithLifecycle()
    val trafficMetrics by viewModel.trafficMetrics.collectAsStateWithLifecycle()
    val preferences by viewModel.preferences.collectAsStateWithLifecycle()
    val selectedServerId by viewModel.selectedServerId.collectAsStateWithLifecycle()
    val lastDiagnostic by viewModel.lastDiagnosticReport.collectAsStateWithLifecycle()
    val isRunningDiagnostics by viewModel.isRunningDiagnostics.collectAsStateWithLifecycle()

    val speedTestHistory by viewModel.speedTestHistory.collectAsStateWithLifecycle()
    val connectionHistory by viewModel.connectionHistory.collectAsStateWithLifecycle()
    val diagnosticHistory by viewModel.diagnosticHistory.collectAsStateWithLifecycle()
    val trafficHistory by viewModel.trafficHistory.collectAsStateWithLifecycle()

    val isTopLevelRoute = etherLinkBottomDestinations.any { it.route == currentRoute }

    fun navigateTopLevel(route: String) {
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useNavRail = maxWidth >= 600.dp

        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            containerColor = MaterialTheme.colorScheme.background,
            bottomBar = {
                if (isTopLevelRoute && !useNavRail) {
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surface,
                        contentColor = MaterialTheme.colorScheme.onSurface
                    ) {
                        etherLinkBottomDestinations.forEach { dest ->
                            val selected = currentRoute == dest.route
                            NavigationBarItem(
                                selected = selected,
                                onClick = { navigateTopLevel(dest.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                        contentDescription = dest.label
                                    )
                                },
                                label = {
                                    Text(
                                        text = dest.label,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                },
                                modifier = Modifier.testTag(dest.testTag)
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (isTopLevelRoute && useNavRail) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surface,
                        modifier = Modifier.fillMaxHeight()
                    ) {
                        etherLinkBottomDestinations.forEach { dest ->
                            val selected = currentRoute == dest.route
                            NavigationRailItem(
                                selected = selected,
                                onClick = { navigateTopLevel(dest.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                        contentDescription = dest.label
                                    )
                                },
                                label = { Text(dest.label, maxLines = 1) },
                                modifier = Modifier.testTag(dest.testTag)
                            )
                        }
                    }
                }

                NavHost(
                    navController = navController,
                    startDestination = EtherLinkRoutes.ROUTE_HOME,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .widthIn(max = 840.dp)
                        .align(Alignment.Top)
                ) {
                    composable(EtherLinkRoutes.ROUTE_HOME) {
                        DashboardScreen(
                            ethernetState = ethernetState,
                            networkOverview = networkOverview,
                            latestSpeedTest = speedTestProgress.result ?: speedTestHistory.firstOrNull(),
                            lastDiagnostic = lastDiagnostic,
                            trafficMetrics = trafficMetrics,
                            onRefresh = viewModel::refreshAllNetworkState,
                            onNavigateToEthernet = { navigateTopLevel(EtherLinkRoutes.ROUTE_ETHERNET) },
                            onNavigateToSpeedTest = { navigateTopLevel(EtherLinkRoutes.ROUTE_SPEED_TEST) },
                            onNavigateToSharing = { navigateTopLevel(EtherLinkRoutes.ROUTE_SHARING) },
                            onNavigateToMonitor = { navController.navigate(EtherLinkRoutes.ROUTE_MONITOR) },
                            onNavigateToNetworks = { navController.navigate(EtherLinkRoutes.ROUTE_NETWORK_MANAGER) },
                            onNavigateToDiagnostics = { navController.navigate(EtherLinkRoutes.ROUTE_DIAGNOSTICS) },
                            onNavigateToHistory = { navController.navigate(EtherLinkRoutes.ROUTE_HISTORY) }
                        )
                    }

                    composable(EtherLinkRoutes.ROUTE_ETHERNET) {
                        EthernetScreen(
                            ethernetState = ethernetState,
                            onRefresh = viewModel::refreshAllNetworkState,
                            onRunDiagnostics = { navController.navigate(EtherLinkRoutes.ROUTE_DIAGNOSTICS) },
                            onOpenNetworkManager = { navController.navigate(EtherLinkRoutes.ROUTE_NETWORK_MANAGER) }
                        )
                    }

                    composable(EtherLinkRoutes.ROUTE_SPEED_TEST) {
                        SpeedTestScreen(
                            progress = speedTestProgress,
                            servers = viewModel.speedTestServers,
                            selectedServerId = selectedServerId,
                            ethernetState = ethernetState,
                            preferEthernet = preferences.preferEthernetForAppOps,
                            history = speedTestHistory,
                            onSelectServer = viewModel::selectSpeedTestServer,
                            onTogglePreferEthernet = viewModel::setPreferEthernet,
                            onStartTest = viewModel::runSpeedTest,
                            onCancelTest = viewModel::cancelSpeedTest
                        )
                    }

                    composable(EtherLinkRoutes.ROUTE_SHARING) {
                        SharingScreen(
                            sharingState = sharingState,
                            onRefresh = viewModel::refreshAllNetworkState,
                            onHotspotConfirmed = viewModel::confirmHotspotEnabled,
                            onClientConnectedConfirmed = viewModel::confirmClientConnected,
                            onClientInternetVerified = viewModel::confirmClientInternetVerified,
                            onReportUnsupported = viewModel::reportSharingUnsupported,
                            onResetWorkflow = viewModel::resetSharingWorkflow
                        )
                    }

                    composable(EtherLinkRoutes.ROUTE_SETTINGS) {
                        SettingsScreen(
                            preferences = preferences,
                            onPreferEthernetChanged = viewModel::setPreferEthernet,
                            onDiagnosticDomainSaved = viewModel::setDiagnosticDomain,
                            onCustomUrlsSaved = viewModel::setCustomSpeedTestUrls,
                            onContinuousMonitoringChanged = viewModel::setContinuousMonitoring,
                            onDisconnectAlertsChanged = viewModel::setDisconnectAlerts,
                            onRefreshIntervalChanged = viewModel::setMonitorRefreshInterval,
                            onDarkThemeChanged = viewModel::setUseDarkTheme,
                            onOpenHistory = { navController.navigate(EtherLinkRoutes.ROUTE_HISTORY) },
                            onClearHistory = viewModel::clearAllHistory
                        )
                    }

                    composable(EtherLinkRoutes.ROUTE_MONITOR) {
                        LiveMonitorScreen(
                            metrics = trafficMetrics,
                            onSelectScope = viewModel::setTrafficScope,
                            onResetSession = viewModel::resetTrafficSession,
                            onBack = { navController.popBackStack() }
                        )
                    }

                    composable(EtherLinkRoutes.ROUTE_NETWORK_MANAGER) {
                        NetworkManagerScreen(
                            overview = networkOverview,
                            preferEthernetForAppOps = preferences.preferEthernetForAppOps,
                            onTogglePreferEthernet = viewModel::setPreferEthernet,
                            onRefresh = viewModel::refreshAllNetworkState,
                            onBack = { navController.popBackStack() }
                        )
                    }

                    composable(EtherLinkRoutes.ROUTE_DIAGNOSTICS) {
                        DiagnosticsScreen(
                            defaultDomain = preferences.diagnosticDomain,
                            report = lastDiagnostic,
                            isRunning = isRunningDiagnostics,
                            preferEthernet = preferences.preferEthernetForAppOps,
                            onRunDiagnostics = viewModel::runDiagnostics,
                            onBack = { navController.popBackStack() }
                        )
                    }

                    composable(EtherLinkRoutes.ROUTE_HISTORY) {
                        HistoryScreen(
                            speedTests = speedTestHistory,
                            connections = connectionHistory,
                            diagnostics = diagnosticHistory,
                            traffic = trafficHistory,
                            onClearAll = viewModel::clearAllHistory,
                            onBack = { navController.popBackStack() }
                        )
                    }
                }
            }
        }
    }
}
