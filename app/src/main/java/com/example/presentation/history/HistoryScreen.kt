package com.example.presentation.history

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.PrimaryScrollableTabRow
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.core.common.Formatters
import com.example.domain.model.ConnectionHistoryEntry
import com.example.domain.model.DiagnosticHistoryEntry
import com.example.domain.model.SpeedTestResult
import com.example.domain.model.TrafficHistoryEntry
import com.example.presentation.components.BadgeTone
import com.example.presentation.components.EtherCard
import com.example.presentation.components.InfoKeyValueRow
import com.example.presentation.components.ScreenTopBar
import com.example.presentation.components.StatusPill

@Composable
fun HistoryScreen(
    speedTests: List<SpeedTestResult>,
    connections: List<ConnectionHistoryEntry>,
    diagnostics: List<DiagnosticHistoryEntry>,
    traffic: List<TrafficHistoryEntry>,
    onClearAll: () -> Unit,
    onBack: () -> Unit
) {
    val tabs = listOf("Speed Tests", "Connections", "Diagnostics", "Traffic")
    var selectedTab by remember { mutableIntStateOf(0) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        ScreenTopBar(
            title = "History",
            subtitle = "Stored locally via Room Database",
            onBack = onBack,
            trailing = {
                IconButton(
                    onClick = onClearAll,
                    modifier = Modifier.testTag("history_clear_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.DeleteSweep,
                        contentDescription = "Clear all history",
                        tint = MaterialTheme.colorScheme.error
                    )
                }
            }
        )

        PrimaryScrollableTabRow(
            selectedTabIndex = selectedTab,
            edgePadding = 16.dp,
            containerColor = MaterialTheme.colorScheme.background
        ) {
            tabs.forEachIndexed { index, title ->
                Tab(
                    selected = selectedTab == index,
                    onClick = { selectedTab = index },
                    text = { Text(title) },
                    modifier = Modifier.testTag("history_tab_$index")
                )
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            when (selectedTab) {
                0 -> {
                    if (speedTests.isEmpty()) {
                        item { EmptyHistoryCard("No speed test runs saved yet. Run a benchmark from the Speed Test tab.") }
                    } else {
                        items(speedTests, key = { "st_${it.id}" }) { res ->
                            EtherCard {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(res.serverName, style = MaterialTheme.typography.titleSmall)
                                    StatusPill(
                                        text = res.status,
                                        tone = if (res.status == "COMPLETED") BadgeTone.POSITIVE else BadgeTone.WARNING
                                    )
                                }
                                Text(
                                    "${Formatters.formatTimestamp(res.timestampMs)} • ${res.transportUsed}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                InfoKeyValueRow("Download", "${Formatters.formatMbps(res.downloadMbps)} Mbps")
                                InfoKeyValueRow("Upload", "${Formatters.formatMbps(res.uploadMbps)} Mbps")
                                InfoKeyValueRow("Latency / Jitter", "${Formatters.formatLatencyMs(res.latencyMs)} / ${Formatters.formatLatencyMs(res.jitterMs)}")
                            }
                        }
                    }
                }
                1 -> {
                    if (connections.isEmpty()) {
                        item { EmptyHistoryCard("No Ethernet link transitions recorded yet. Connect or disconnect a USB Ethernet adapter.") }
                    } else {
                        items(connections, key = { "conn_${it.id}" }) { ev ->
                            EtherCard {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(ev.eventType, style = MaterialTheme.typography.titleSmall)
                                    StatusPill(
                                        text = ev.interfaceName ?: "eth",
                                        tone = BadgeTone.ACCENT
                                    )
                                }
                                Text(
                                    Formatters.formatTimestamp(ev.timestampMs),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                InfoKeyValueRow("IPv4 / Gateway", "${ev.ipv4Address ?: "—"} • ${ev.gatewayAddress ?: "—"}")
                                InfoKeyValueRow("Detail", ev.detail, mono = false)
                            }
                        }
                    }
                }
                2 -> {
                    if (diagnostics.isEmpty()) {
                        item { EmptyHistoryCard("No diagnostic runs saved yet. Run a check from Diagnostics.") }
                    } else {
                        items(diagnostics, key = { "diag_${it.id}" }) { diag ->
                            EtherCard {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(diag.targetDomain, style = MaterialTheme.typography.titleSmall)
                                    StatusPill(
                                        text = diag.overallStatus,
                                        tone = when (diag.overallStatus) {
                                            "PASS" -> BadgeTone.POSITIVE
                                            "WARN" -> BadgeTone.WARNING
                                            else -> BadgeTone.ERROR
                                        }
                                    )
                                }
                                Text(
                                    "${Formatters.formatTimestamp(diag.timestampMs)} • ${diag.transportUsed}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                InfoKeyValueRow("DNS Latency", Formatters.formatLatencyMs(diag.dnsLatencyMs))
                                InfoKeyValueRow("Gateway / HTTP", "${diag.gatewayStatus} / ${diag.httpStatus}")
                            }
                        }
                    }
                }
                else -> {
                    if (traffic.isEmpty()) {
                        item { EmptyHistoryCard("No periodic traffic samples stored yet. Samples save automatically as live data flows.") }
                    } else {
                        items(traffic, key = { "tr_${it.id}" }) { item ->
                            EtherCard {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(item.scope, style = MaterialTheme.typography.titleSmall)
                                    Text(
                                        Formatters.formatTimestamp(item.timestampMs),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Spacer(modifier = Modifier.height(4.dp))
                                InfoKeyValueRow(
                                    "Down / Up Rate",
                                    "↓ ${Formatters.formatRateBps(item.downloadBytesPerSec)} • ↑ ${Formatters.formatRateBps(item.uploadBytesPerSec)}"
                                )
                                InfoKeyValueRow(
                                    "Total RX / TX",
                                    "${Formatters.formatBytes(item.totalRxBytes)} / ${Formatters.formatBytes(item.totalTxBytes)}"
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun EmptyHistoryCard(message: String) {
    EtherCard {
        Text(
            text = "No Records Yet",
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = message,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
