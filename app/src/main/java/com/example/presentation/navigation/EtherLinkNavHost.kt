package com.example.presentation.navigation

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.core.designsystem.LocalEtherLinkGlass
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
    val glass = LocalEtherLinkGlass.current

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
            containerColor = MaterialTheme.colorScheme.background
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            0f to glass.ambientTop,
                            0.28f to MaterialTheme.colorScheme.background,
                            1f to MaterialTheme.colorScheme.background
                        )
                    )
                    .padding(innerPadding)
            ) {
                Row(modifier = Modifier.fillMaxSize()) {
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

                // Soft bottom scrim + Floating Smoked-Glass Pill Navigation Dock
                if (isTopLevelRoute && !useNavRail) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth()
                            .height(106.dp)
                            .background(
                                Brush.verticalGradient(
                                    0f to Color.Transparent,
                                    0.48f to MaterialTheme.colorScheme.background.copy(alpha = 0.72f),
                                    1f to MaterialTheme.colorScheme.background.copy(alpha = 0.96f)
                                )
                            )
                    )

                    FloatingGlassBottomDock(
                        currentRoute = currentRoute,
                        onSelectRoute = ::navigateTopLevel,
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(horizontal = 14.dp, vertical = 12.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun FloatingGlassBottomDock(
    currentRoute: String,
    onSelectRoute: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val glass = LocalEtherLinkGlass.current
    val dockShape = RoundedCornerShape(34.dp)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(68.dp)
            .shadow(
                elevation = if (glass.isDark) 24.dp else 14.dp,
                shape = dockShape,
                ambientColor = Color.Black.copy(alpha = if (glass.isDark) 0.75f else 0.25f),
                spotColor = Color.Black.copy(alpha = if (glass.isDark) 0.75f else 0.25f)
            )
            .clip(dockShape)
            .background(glass.dockSurface)
            .border(
                width = 1.dp,
                brush = Brush.verticalGradient(
                    0f to glass.dockRimTop,
                    1f to glass.dockRimBottom
                ),
                shape = dockShape
            )
            .padding(horizontal = 6.dp, vertical = 6.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxSize(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            etherLinkBottomDestinations.forEach { dest ->
                val selected = currentRoute == dest.route
                val contentColor by animateColorAsState(
                    targetValue = if (selected) glass.dockActiveContent else glass.dockInactiveContent,
                    animationSpec = tween(durationMillis = 180),
                    label = "dock_item_color"
                )
                val pillShape = RoundedCornerShape(28.dp)

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clip(pillShape)
                        .then(
                            if (selected) {
                                Modifier
                                    .background(
                                        Brush.verticalGradient(
                                            listOf(glass.dockActiveTop, glass.dockActiveBottom)
                                        )
                                    )
                                    .border(
                                        1.dp,
                                        Color.White.copy(alpha = if (glass.isDark) 0.22f else 0.16f),
                                        pillShape
                                    )
                            } else {
                                Modifier
                            }
                        )
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = { onSelectRoute(dest.route) }
                        )
                        .testTag(dest.testTag),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                            contentDescription = dest.label,
                            tint = contentColor,
                            modifier = Modifier.size(21.dp)
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = if (dest.route == EtherLinkRoutes.ROUTE_SPEED_TEST) "Speed" else dest.label,
                            style = MaterialTheme.typography.labelSmall,
                            color = contentColor,
                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}
