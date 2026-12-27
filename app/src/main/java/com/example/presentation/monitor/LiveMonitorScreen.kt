package com.example.presentation.monitor

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.DataUsage
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.core.common.Formatters
import com.example.domain.model.NetworkMetrics
import com.example.domain.model.TrafficScope
import com.example.presentation.components.BadgeTone
import com.example.presentation.components.EtherCard
import com.example.presentation.components.InfoKeyValueRow
import com.example.presentation.components.LiveTrafficChart
import com.example.presentation.components.MetricCard
import com.example.presentation.components.ScreenTopBar
import com.example.presentation.components.SectionHeader
import com.example.presentation.components.StatusPill

@Composable
fun LiveMonitorScreen(
    metrics: NetworkMetrics,
    onSelectScope: (TrafficScope) -> Unit,
    onResetSession: () -> Unit,
    onBack: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        ScreenTopBar(
            title = "Live Monitor",
            subtitle = "Real TrafficStats throughput & session counters",
            onBack = onBack,
            trailing = {
                IconButton(
                    onClick = onResetSession,
                    modifier = Modifier.testTag("monitor_reset_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.RestartAlt,
                        contentDescription = "Reset session counters",
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
            }
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Scope Selector Chips
            item {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(TrafficScope.entries) { scope ->
                            FilterChip(
                                selected = metrics.scope == scope,
                                onClick = { onSelectScope(scope) },
                                label = { Text(scope.label) },
                                modifier = Modifier.testTag("scope_chip_${scope.name.lowercase()}")
                            )
                        }
                    }
                    if (!metrics.statusNote.isNullOrBlank()) {
                        Text(
                            text = metrics.statusNote,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 4.dp)
                        )
                    }
                }
            }

            // Live Chart Card
            item {
                EtherCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "Real-time Throughput",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Cyan: Download • Blue: Upload",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        StatusPill(text = metrics.scope.label, tone = BadgeTone.ACCENT)
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    LiveTrafficChart(
                        samples = metrics.samples,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(180.dp)
                    )
                }
            }

            // Rates Row
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    MetricCard(
                        label = "Download Rate",
                        value = Formatters.formatRateBps(metrics.downloadBytesPerSec),
                        icon = Icons.Filled.ArrowDownward,
                        accent = MaterialTheme.colorScheme.primary,
                        subtitle = metrics.scope.label,
                        modifier = Modifier.weight(1f)
                    )
                    MetricCard(
                        label = "Upload Rate",
                        value = Formatters.formatRateBps(metrics.uploadBytesPerSec),
                        icon = Icons.Filled.ArrowUpward,
                        accent = MaterialTheme.colorScheme.secondary,
                        subtitle = metrics.scope.label,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // Session Totals & Uptime
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    MetricCard(
                        label = "Ethernet Uptime",
                        value = Formatters.formatDuration(metrics.uptimeMs),
                        icon = Icons.Filled.Timer,
                        accent = MaterialTheme.colorScheme.tertiary,
                        subtitle = metrics.activeTransportLabel,
                        modifier = Modifier.weight(1f)
                    )
                    MetricCard(
                        label = "Network Changes",
                        value = metrics.networkChangeCount.toString(),
                        icon = Icons.Filled.SwapHoriz,
                        accent = MaterialTheme.colorScheme.primary,
                        subtitle = "This session",
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // Detailed Byte Breakdown
            item { SectionHeader(title = "Byte Counters (${metrics.scope.label})") }
            item {
                EtherCard {
                    InfoKeyValueRow("Total Received (boot)", Formatters.formatBytes(metrics.totalReceivedBytes))
                    InfoKeyValueRow("Total Transmitted (boot)", Formatters.formatBytes(metrics.totalTransmittedBytes))
                    InfoKeyValueRow("Session Received", Formatters.formatBytes(metrics.sessionReceivedBytes))
                    InfoKeyValueRow("Session Transmitted", Formatters.formatBytes(metrics.sessionTransmittedBytes))
                    InfoKeyValueRow("EtherLink App RX", Formatters.formatBytes(metrics.appReceivedBytes))
                    InfoKeyValueRow("EtherLink App TX", Formatters.formatBytes(metrics.appTransmittedBytes))
                    InfoKeyValueRow("TrafficStats Support", if (metrics.isSupported) "Supported" else "Unsupported")
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Filled.DataUsage,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Device-wide counters are never labeled as Ethernet-only.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}
