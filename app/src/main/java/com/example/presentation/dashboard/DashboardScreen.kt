package com.example.presentation.dashboard

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Cable
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Hub
import androidx.compose.material.icons.filled.MonitorHeart
import androidx.compose.material.icons.filled.NetworkCheck
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.WifiTethering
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import com.example.core.common.Formatters
import com.example.core.common.SystemSettingsNavigator
import com.example.core.designsystem.LocalEtherLinkGlass
import com.example.core.designsystem.LocalEtherLinkStatusColors
import com.example.core.network.LinkPropertiesParser
import com.example.domain.model.DiagnosticReport
import com.example.domain.model.DiagnosticStatus
import com.example.domain.model.EthernetLinkStatus
import com.example.domain.model.EthernetState
import com.example.domain.model.NetworkMetrics
import com.example.domain.model.NetworkOverview
import com.example.domain.model.SpeedTestResult
import com.example.presentation.components.AuroraHeroCard
import com.example.presentation.components.BadgeTone
import com.example.presentation.components.ExpandableOptionCard
import com.example.presentation.components.FrostedProgressBar
import com.example.presentation.components.GlassIconSquircle
import com.example.presentation.components.InfoKeyValueRow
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
    val statusColors = LocalEtherLinkStatusColors.current
    val glass = LocalEtherLinkGlass.current

    val readinessProgress = when {
        ethernetState.isInternetReady -> 1f
        ethernetState.status == EthernetLinkStatus.CONNECTED_UNVALIDATED -> 0.68f
        ethernetState.status == EthernetLinkStatus.LINK_NO_INTERNET -> 0.42f
        defaultNet?.isValidated == true -> 0.56f
        defaultNet != null -> 0.30f
        else -> 0.08f
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 108.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Minimal Signature Top Bar
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = buildAnnotatedString {
                            append("EtherLink")
                            withStyle(SpanStyle(color = MaterialTheme.colorScheme.primary)) {
                                append(".")
                            }
                        },
                        style = MaterialTheme.typography.headlineLarge,
                        color = MaterialTheme.colorScheme.onBackground,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = when {
                            ethernetState.isInternetReady -> "Wired Ethernet active"
                            defaultNet != null -> "On ${defaultNet.transport.displayName} • Ready for USB Ethernet"
                            else -> "USB Ethernet Internet Manager"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.surface)
                        .border(
                            1.dp,
                            Brush.verticalGradient(listOf(glass.cardRimStart, glass.cardRimEnd)),
                            CircleShape
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    IconButton(
                        onClick = onRefresh,
                        modifier = Modifier.testTag("dashboard_refresh_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Refresh,
                            contentDescription = "Refresh network status",
                            tint = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }

        // Signature Aurora Indigo Liquid-Glass Hero Card
        item {
            AuroraHeroCard(
                onClick = onNavigateToEthernet,
                cornerRadius = 26.dp,
                contentPadding = 20.dp,
                showDeckLayer = true,
                showPlusGrid = true,
                modifier = Modifier.testTag("dashboard_hero_card")
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .background(Color.White.copy(alpha = 0.16f))
                                .border(1.dp, Color.White.copy(alpha = 0.28f), RoundedCornerShape(16.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Cable,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = when (ethernetState.status) {
                                    EthernetLinkStatus.CONNECTED_VALIDATED -> "Wired Internet Active"
                                    EthernetLinkStatus.CONNECTED_UNVALIDATED -> "Link Up • Verifying"
                                    EthernetLinkStatus.LINK_NO_INTERNET -> "Cable Up • No WAN"
                                    EthernetLinkStatus.DISCONNECTED -> "Ready to Connect"
                                },
                                style = MaterialTheme.typography.titleLarge,
                                color = Color.White,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = when {
                                    ethernetState.isAvailable ->
                                        "${ethernetState.interfaceName ?: "eth"} • ${LinkPropertiesParser.stripPrefixLength(ethernetState.primaryIpv4) ?: "No IP assigned"}"
                                    latestSpeedTest?.downloadMbps != null ->
                                        "Last test ${Formatters.formatMbps(latestSpeedTest.downloadMbps)} Mbps on ${latestSpeedTest.transportUsed}"
                                    defaultNet != null ->
                                        "Plug in a USB-C Ethernet adapter anytime"
                                    else ->
                                        "Router → RJ45 → USB-C Adapter"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = Color(0xFFDCE3FA),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    StatusPill(
                        text = ethernetStatusLabel(ethernetState.status),
                        tone = ethernetStatusTone(ethernetState.status),
                        pulse = ethernetState.isAvailable,
                        compact = true
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))
                FrostedProgressBar(progress = readinessProgress, height = 6.dp)
                Spacer(modifier = Modifier.height(16.dp))

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = Color.White.copy(alpha = 0.94f),
                        modifier = Modifier
                            .height(40.dp)
                            .clickable(onClick = onNavigateToSpeedTest)
                            .testTag("hero_speed_test_button")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 18.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                Icons.Filled.Speed,
                                contentDescription = null,
                                tint = Color(0xFF1E2960),
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                "Speed Test",
                                style = MaterialTheme.typography.labelLarge,
                                color = Color(0xFF1E2960),
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = Color.White.copy(alpha = 0.14f),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.30f)),
                        modifier = Modifier
                            .height(40.dp)
                            .clickable(onClick = onNavigateToSharing)
                            .testTag("hero_share_button")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 18.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                "Share",
                                style = MaterialTheme.typography.labelLarge,
                                color = Color.White,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }
        }

        // Extra spacing for the layered deck shadow beneath the hero card
        item {
            Spacer(modifier = Modifier.height(2.dp))
            SectionHeader(
                title = "At a Glance",
                actionLabel = "Run Test",
                onActionClick = onNavigateToSpeedTest
            )
        }

        item {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    MetricCard(
                        label = "Download",
                        value = Formatters.formatMbps(latestSpeedTest?.downloadMbps),
                        unit = if (latestSpeedTest?.downloadMbps != null) "Mbps" else null,
                        icon = Icons.Filled.ArrowDownward,
                        accent = MaterialTheme.colorScheme.primary,
                        subtitle = latestSpeedTest?.transportUsed ?: "Tap to measure",
                        modifier = Modifier.weight(1f),
                        onClick = onNavigateToSpeedTest
                    )
                    MetricCard(
                        label = "Upload",
                        value = Formatters.formatMbps(latestSpeedTest?.uploadMbps),
                        unit = if (latestSpeedTest?.uploadMbps != null) "Mbps" else null,
                        icon = Icons.Filled.ArrowUpward,
                        accent = MaterialTheme.colorScheme.primary,
                        subtitle = latestSpeedTest?.serverName ?: "Tap to measure",
                        modifier = Modifier.weight(1f),
                        onClick = onNavigateToSpeedTest
                    )
                }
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
                        label = "Active Route",
                        value = defaultNet?.transport?.displayName ?: "Offline",
                        icon = Icons.Filled.Cable,
                        accent = if (ethernetState.isInternetReady || defaultNet?.isValidated == true) {
                            statusColors.connected
                        } else {
                            statusColors.warning
                        },
                        subtitle = ethernetState.interfaceName ?: defaultNet?.interfaceName ?: "Not connected",
                        modifier = Modifier.weight(1f),
                        onClick = onNavigateToEthernet
                    )
                }
            }
        }

        // Quick Tools Row
        item { SectionHeader(title = "Tools") }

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

        // Progressive Disclosure: Live Throughput Chart tucked neatly
        item {
            ExpandableOptionCard(
                title = "Live Throughput",
                subtitle = "↓ ${Formatters.formatRateBps(trafficMetrics.downloadBytesPerSec)}  •  ↑ ${Formatters.formatRateBps(trafficMetrics.uploadBytesPerSec)}",
                icon = Icons.Filled.MonitorHeart,
                badgeText = trafficMetrics.scope.label,
                badgeTone = BadgeTone.ACCENT,
                initiallyExpanded = false,
                headerTestTag = "dashboard_monitor_card"
            ) {
                LiveTrafficChart(
                    samples = trafficMetrics.samples,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(120.dp)
                )
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedButton(
                    onClick = onNavigateToMonitor,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(44.dp)
                ) {
                    Text("Open Full Live Monitor")
                }
            }
        }

        // Progressive Disclosure: ALL Technical Details tucked cleanly behind 1 tap!
        item {
            ExpandableOptionCard(
                title = "Technical Details",
                subtitle = "IP, Gateway, Diagnostics, Metered & OS Route",
                icon = Icons.Filled.Tune,
                badgeText = when (lastDiagnostic?.overallStatus) {
                    DiagnosticStatus.PASS -> "PASS"
                    DiagnosticStatus.WARN -> "WARN"
                    DiagnosticStatus.FAIL -> "FAIL"
                    else -> null
                },
                badgeTone = when (lastDiagnostic?.overallStatus) {
                    DiagnosticStatus.PASS -> BadgeTone.POSITIVE
                    DiagnosticStatus.WARN -> BadgeTone.WARNING
                    DiagnosticStatus.FAIL -> BadgeTone.ERROR
                    else -> BadgeTone.NEUTRAL
                },
                initiallyExpanded = false,
                headerTestTag = "dashboard_tech_details_toggle"
            ) {
                InfoKeyValueRow("Ethernet Status", ethernetStatusLabel(ethernetState.status))
                InfoKeyValueRow("Interface", ethernetState.interfaceName ?: "Not detected")
                InfoKeyValueRow(
                    "Internet Validation",
                    when {
                        ethernetState.isInternetReady -> "Validated (Ethernet)"
                        defaultNet?.isValidated == true -> "Validated (${defaultNet.transport.displayName})"
                        defaultNet?.hasInternetCapability == true -> "Unvalidated"
                        else -> "Offline"
                    }
                )
                InfoKeyValueRow(
                    "IP Address",
                    LinkPropertiesParser.stripPrefixLength(
                        ethernetState.primaryIpv4 ?: defaultNet?.ipv4Addresses?.firstOrNull()
                    ) ?: "—"
                )
                InfoKeyValueRow(
                    "Gateway",
                    ethernetState.gatewayAddress ?: defaultNet?.gateway ?: "Not exposed"
                )
                InfoKeyValueRow(
                    "Metered Link",
                    if (ethernetState.isAvailable) {
                        if (ethernetState.isNotMetered) "Unmetered" else "Metered"
                    } else "—"
                )
                InfoKeyValueRow(
                    "Last Diagnostics",
                    lastDiagnostic?.let { "${it.overallStatus.name} (${it.targetDomain})" } ?: "Not run yet"
                )
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedButton(
                    onClick = { SystemSettingsNavigator.openInternetPanelOrSettings(context) },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(44.dp)
                        .testTag("dashboard_system_internet_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.WifiTethering,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Android Internet Settings")
                }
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
    val glass = LocalEtherLinkGlass.current
    val shape = RoundedCornerShape(20.dp)
    Box(
        modifier = modifier
            .height(82.dp)
            .clip(shape)
            .background(MaterialTheme.colorScheme.surface)
            .border(
                1.dp,
                Brush.linearGradient(listOf(glass.cardRimStart, glass.cardRimEnd)),
                shape
            )
            .clickable(onClick = onClick)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            GlassIconSquircle(
                icon = icon,
                contentDescription = title,
                tint = MaterialTheme.colorScheme.primary,
                size = 36.dp,
                iconSize = 18.dp,
                cornerRadius = 11.dp
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurface,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
