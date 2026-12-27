package com.example.presentation.dashboard

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Cable
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Hub
import androidx.compose.material.icons.filled.Lan
import androidx.compose.material.icons.filled.MonitorHeart
import androidx.compose.material.icons.filled.NetworkCheck
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Router
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.WifiTethering
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.common.Formatters
import com.example.core.common.SystemSettingsNavigator
import com.example.core.network.LinkPropertiesParser
import com.example.domain.model.DiagnosticReport
import com.example.domain.model.DiagnosticStatus
import com.example.domain.model.EthernetLinkStatus
import com.example.domain.model.EthernetState
import com.example.domain.model.NetworkMetrics
import com.example.domain.model.NetworkOverview
import com.example.domain.model.SpeedTestResult
import com.example.presentation.components.BadgeTone
import com.example.presentation.components.EtherCard
import com.example.presentation.components.LiveTrafficChart
import com.example.presentation.components.MetricCard
import com.example.presentation.components.SectionHeader
import com.example.presentation.components.StatusPill
import com.example.presentation.components.ethernetStatusLabel
import com.example.presentation.components.ethernetStatusTone

@Composable
fun DashboardScreen(
    ethernetState: EthernetState,
    networkOverview: NetworkOverview,
    latestSpeedTest: SpeedTestResult?,
    lastDiagnostic: DiagnosticReport?,
    trafficMetrics: NetworkMetrics,
    onRefresh: () -> Unit,
    onNavigateToEthernet: () -> Unit,
    onNavigateToSpeedTest: () -> Unit,
    onNavigateToSharing: () -> Unit,
    onNavigateToMonitor: () -> Unit,
    onNavigateToNetworks: () -> Unit,
    onNavigateToDiagnostics: () -> Unit,
    onNavigateToHistory: () -> Unit
) {
    val context = LocalContext.current
    val defaultNet = networkOverview.defaultNetwork

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Header Row
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "EtherLink",
                        style = MaterialTheme.typography.headlineLarge,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = "USB Ethernet Internet Manager",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(
                    onClick = onRefresh,
                    modifier = Modifier.testTag("dashboard_refresh_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Refresh,
                        contentDescription = "Refresh network status",
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }

        // Hero Topology Status Banner
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(22.dp))
                    .clickable(onClick = onNavigateToEthernet)
                    .testTag("dashboard_hero_card")
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_topology_hero_1797925146016),
                    contentDescription = "Ethernet to Wi-Fi network topology",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(172.dp)
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(172.dp)
                        .background(
                            Brush.horizontalGradient(
                                0.0f to MaterialTheme.colorScheme.background.copy(alpha = 0.94f),
                                0.58f to MaterialTheme.colorScheme.background.copy(alpha = 0.72f),
                                1.0f to Color.Transparent
                            )
                        )
                )
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(172.dp)
                        .padding(18.dp),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    StatusPill(
                        text = ethernetStatusLabel(ethernetState.status),
                        tone = ethernetStatusTone(ethernetState.status)
                    )
                    Column {
                        Text(
                            text = when (ethernetState.status) {
                                EthernetLinkStatus.CONNECTED_VALIDATED ->
                                    "Wired Internet Active"
                                EthernetLinkStatus.CONNECTED_UNVALIDATED ->
                                    "Link Up • Verifying"
                                EthernetLinkStatus.LINK_NO_INTERNET ->
                                    "Cable Connected • No WAN"
                                EthernetLinkStatus.DISCONNECTED ->
                                    "No Ethernet Adapter"
                            },
                            style = MaterialTheme.typography.titleLarge,
                            color = Color.White,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = when {
                                ethernetState.isAvailable ->
                                    "${ethernetState.interfaceName ?: "eth"} • ${LinkPropertiesParser.stripPrefixLength(ethernetState.primaryIpv4) ?: "No IP"}"
                                defaultNet != null ->
                                    "Using ${defaultNet.transport.displayName} as Android default"
                                else ->
                                    "Connect USB-C Gigabit adapter & RJ45 cable"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = Color(0xFFBBD0F0),
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = onNavigateToSpeedTest,
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                            modifier = Modifier
                                .height(36.dp)
                                .testTag("hero_speed_test_button")
                        ) {
                            Text("Speed Test", style = MaterialTheme.typography.labelLarge)
                        }
                        OutlinedButton(
                            onClick = onNavigateToSharing,
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White),
                            modifier = Modifier
                                .height(36.dp)
                                .testTag("hero_share_button")
                        ) {
                            Text("Share", style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }
            }
        }

        // Core 8 Dashboard Cards Grid (4 rows x 2 columns)
        item { SectionHeader(title = "Network Overview") }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                MetricCard(
                    label = "Ethernet Status",
                    value = ethernetStatusLabel(ethernetState.status),
                    icon = Icons.Filled.Cable,
                    accent = when (ethernetState.status) {
                        EthernetLinkStatus.CONNECTED_VALIDATED -> MaterialTheme.colorScheme.tertiary
                        EthernetLinkStatus.DISCONNECTED -> MaterialTheme.colorScheme.error
                        else -> Color(0xFFFFB020)
                    },
                    subtitle = ethernetState.interfaceName ?: "Not detected",
                    modifier = Modifier.weight(1f),
                    onClick = onNavigateToEthernet
                )
                MetricCard(
                    label = "Internet Status",
                    value = when {
                        ethernetState.isInternetReady -> "Validated"
                        defaultNet?.isValidated == true -> "Via ${defaultNet.transport.displayName}"
                        defaultNet?.hasInternetCapability == true -> "Unvalidated"
                        else -> "Offline"
                    },
                    icon = Icons.Filled.Public,
                    accent = if (ethernetState.isInternetReady || defaultNet?.isValidated == true) {
                        MaterialTheme.colorScheme.tertiary
                    } else {
                        MaterialTheme.colorScheme.error
                    },
                    subtitle = if (ethernetState.isNotMetered) "Unmetered link" else "System status",
                    modifier = Modifier.weight(1f),
                    onClick = onNavigateToNetworks
                )
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                MetricCard(
                    label = "Default Network",
                    value = defaultNet?.transport?.displayName ?: "None",
                    icon = Icons.Filled.Router,
                    accent = MaterialTheme.colorScheme.primary,
                    subtitle = defaultNet?.interfaceName ?: "System route",
                    modifier = Modifier.weight(1f),
                    onClick = onNavigateToNetworks
                )
                MetricCard(
                    label = "IP Address",
                    value = LinkPropertiesParser.stripPrefixLength(
                        ethernetState.primaryIpv4 ?: defaultNet?.ipv4Addresses?.firstOrNull()
                    ) ?: "—",
                    icon = Icons.Filled.Lan,
                    accent = MaterialTheme.colorScheme.secondary,
                    subtitle = ethernetState.gatewayAddress ?: defaultNet?.gateway ?: "No gateway",
                    modifier = Modifier.weight(1f),
                    onClick = onNavigateToEthernet
                )
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                MetricCard(
                    label = "Download Speed",
                    value = Formatters.formatMbps(latestSpeedTest?.downloadMbps),
                    unit = if (latestSpeedTest?.downloadMbps != null) "Mbps" else null,
                    icon = Icons.Filled.ArrowDownward,
                    accent = MaterialTheme.colorScheme.primary,
                    subtitle = latestSpeedTest?.let { "Last: ${it.transportUsed}" } ?: "Tap to test",
                    modifier = Modifier.weight(1f),
                    onClick = onNavigateToSpeedTest
                )
                MetricCard(
                    label = "Upload Speed",
                    value = Formatters.formatMbps(latestSpeedTest?.uploadMbps),
                    unit = if (latestSpeedTest?.uploadMbps != null) "Mbps" else null,
                    icon = Icons.Filled.ArrowUpward,
                    accent = MaterialTheme.colorScheme.secondary,
                    subtitle = latestSpeedTest?.serverName ?: "Tap to test",
                    modifier = Modifier.weight(1f),
                    onClick = onNavigateToSpeedTest
                )
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                MetricCard(
                    label = "Latency",
                    value = latestSpeedTest?.latencyMs?.let {
                        String.format(java.util.Locale.US, "%.1f", it)
                    } ?: "—",
                    unit = if (latestSpeedTest?.latencyMs != null) "ms" else null,
                    icon = Icons.Filled.Timer,
                    accent = MaterialTheme.colorScheme.primary,
                    subtitle = latestSpeedTest?.jitterMs?.let {
                        "Jitter ${Formatters.formatLatencyMs(it)}"
                    } ?: "No test yet",
                    modifier = Modifier.weight(1f),
                    onClick = onNavigateToSpeedTest
                )
                MetricCard(
                    label = "Diagnostics",
                    value = when (lastDiagnostic?.overallStatus) {
                        DiagnosticStatus.PASS -> "Passed"
                        DiagnosticStatus.WARN -> "Warnings"
                        DiagnosticStatus.FAIL -> "Issues"
                        DiagnosticStatus.SKIPPED -> "Skipped"
                        null -> "Not run"
                    },
                    icon = Icons.Filled.NetworkCheck,
                    accent = when (lastDiagnostic?.overallStatus) {
                        DiagnosticStatus.PASS -> MaterialTheme.colorScheme.tertiary
                        DiagnosticStatus.WARN -> Color(0xFFFFB020)
                        DiagnosticStatus.FAIL -> MaterialTheme.colorScheme.error
                        else -> MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    subtitle = lastDiagnostic?.targetDomain ?: "DNS, Gateway, HTTPS",
                    modifier = Modifier.weight(1f),
                    onClick = onNavigateToDiagnostics
                )
            }
        }

        // Live Traffic Snapshot Card
        item {
            EtherCard(
                onClick = onNavigateToMonitor,
                modifier = Modifier.testTag("dashboard_monitor_card")
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "Live Throughput",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "${trafficMetrics.scope.label} • ↓ ${Formatters.formatRateBps(trafficMetrics.downloadBytesPerSec)}  ↑ ${Formatters.formatRateBps(trafficMetrics.uploadBytesPerSec)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    StatusPill(text = trafficMetrics.scope.label, tone = BadgeTone.ACCENT)
                }
                Spacer(modifier = Modifier.height(12.dp))
                LiveTrafficChart(
                    samples = trafficMetrics.samples,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(100.dp)
                )
            }
        }

        // Quick Tools Row
        item { SectionHeader(title = "Quick Tools") }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                QuickActionTile(
                    title = "Monitor",
                    icon = Icons.Filled.MonitorHeart,
                    onClick = onNavigateToMonitor,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("quick_monitor_tile")
                )
                QuickActionTile(
                    title = "Networks",
                    icon = Icons.Filled.Hub,
                    onClick = onNavigateToNetworks,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("quick_networks_tile")
                )
                QuickActionTile(
                    title = "Diagnose",
                    icon = Icons.Filled.NetworkCheck,
                    onClick = onNavigateToDiagnostics,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("quick_diagnostics_tile")
                )
                QuickActionTile(
                    title = "History",
                    icon = Icons.Filled.History,
                    onClick = onNavigateToHistory,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("quick_history_tile")
                )
            }
        }

        // System Settings Shortcut
        item {
            OutlinedButton(
                onClick = { SystemSettingsNavigator.openInternetPanelOrSettings(context) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("dashboard_system_internet_button")
            ) {
                Icon(
                    imageVector = Icons.Filled.WifiTethering,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text("Open Android Internet Settings")
            }
        }
    }
}

@Composable
private fun QuickActionTile(
    title: String,
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .height(74.dp)
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = title,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(22.dp)
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
