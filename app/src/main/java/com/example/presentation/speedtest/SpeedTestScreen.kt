package com.example.presentation.speedtest

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Cancel
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.core.common.Formatters
import com.example.domain.model.EthernetState
import com.example.domain.model.SpeedTestPhase
import com.example.domain.model.SpeedTestProgress
import com.example.domain.model.SpeedTestResult
import com.example.domain.model.SpeedTestServer
import com.example.presentation.components.BadgeTone
import com.example.presentation.components.EtherCard
import com.example.presentation.components.ExpandableOptionCard
import com.example.presentation.components.InfoKeyValueRow
import com.example.presentation.components.MetricCard
import com.example.presentation.components.ScreenTopBar
import com.example.presentation.components.SpeedGauge
import com.example.presentation.components.StatusPill
import com.example.presentation.components.ThroughputSparkline

@Composable
fun SpeedTestScreen(
    progress: SpeedTestProgress,
    servers: List<SpeedTestServer>,
    selectedServerId: String,
    ethernetState: EthernetState,
    preferEthernet: Boolean,
    history: List<SpeedTestResult>,
    onSelectServer: (String) -> Unit,
    onTogglePreferEthernet: (Boolean) -> Unit,
    onStartTest: () -> Unit,
    onCancelTest: () -> Unit
) {
    val isRunning = progress.phase == SpeedTestPhase.LATENCY ||
        progress.phase == SpeedTestPhase.DOWNLOAD ||
        progress.phase == SpeedTestPhase.UPLOAD

    val activeGaugeMbps = when (progress.phase) {
        SpeedTestPhase.UPLOAD -> progress.currentUploadMbps
        SpeedTestPhase.DOWNLOAD -> progress.currentDownloadMbps
        else -> progress.currentDownloadMbps ?: progress.result?.downloadMbps
    }

    val activeServer = servers.firstOrNull { it.id == selectedServerId }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        ScreenTopBar(
            title = "Speed Test",
            subtitle = activeServer?.name ?: "Real HTTP throughput benchmark",
            trailing = {
                StatusPill(
                    text = if (preferEthernet && ethernetState.isAvailable) "Ethernet" else "Default Net",
                    tone = if (preferEthernet && ethernetState.isAvailable) BadgeTone.POSITIVE else BadgeTone.ACCENT,
                    pulse = isRunning
                )
            }
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Hero Gauge Card (Clean centerpiece — Ookla / Cloudflare elegance!)
            item {
                EtherCard(
                    modifier = Modifier.fillMaxWidth(),
                    cornerRadius = 24.dp,
                    contentPadding = 20.dp
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        SpeedGauge(
                            valueMbps = activeGaugeMbps,
                            progressFraction = progress.progressFraction,
                            phaseLabel = progress.phase.label,
                            unitLabel = if (progress.phase == SpeedTestPhase.UPLOAD) "Mbps ↑" else "Mbps ↓",
                            isActive = isRunning,
                            modifier = Modifier.size(248.dp)
                        )

                        if (isRunning) {
                            Spacer(modifier = Modifier.height(6.dp))
                            LinearProgressIndicator(
                                progress = { progress.progressFraction },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(5.dp)
                            )
                        }

                        if (!progress.errorMessage.isNullOrBlank()) {
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(
                                text = progress.errorMessage,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.error
                            )
                        }

                        if (progress.liveThroughputSeries.size >= 2) {
                            Spacer(modifier = Modifier.height(12.dp))
                            ThroughputSparkline(
                                points = progress.liveThroughputSeries,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(60.dp)
                            )
                        }

                        Spacer(modifier = Modifier.height(16.dp))

                        if (isRunning) {
                            Button(
                                onClick = onCancelTest,
                                shape = RoundedCornerShape(50),
                                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(52.dp)
                                    .testTag("speed_test_cancel_button")
                            ) {
                                Icon(Icons.Filled.Cancel, contentDescription = null)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Cancel Test", style = MaterialTheme.typography.titleSmall)
                            }
                        } else {
                            Button(
                                onClick = onStartTest,
                                shape = RoundedCornerShape(50),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(52.dp)
                                    .testTag("speed_test_start_button")
                            ) {
                                Icon(Icons.Filled.PlayArrow, contentDescription = null)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Start Speed Test", style = MaterialTheme.typography.titleSmall)
                            }
                        }
                    }
                }
            }

            // Crisp 2x2 Results Grid
            item {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        MetricCard(
                            label = "Download",
                            value = Formatters.formatMbps(progress.currentDownloadMbps ?: progress.result?.downloadMbps),
                            unit = "Mbps",
                            icon = Icons.Filled.ArrowDownward,
                            accent = MaterialTheme.colorScheme.primary,
                            subtitle = progress.result?.let { Formatters.formatBytes(it.bytesDownloaded) },
                            modifier = Modifier.weight(1f)
                        )
                        MetricCard(
                            label = "Upload",
                            value = Formatters.formatMbps(progress.currentUploadMbps ?: progress.result?.uploadMbps),
                            unit = "Mbps",
                            icon = Icons.Filled.ArrowUpward,
                            accent = MaterialTheme.colorScheme.secondary,
                            subtitle = progress.result?.let { Formatters.formatBytes(it.bytesUploaded) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        MetricCard(
                            label = "Ping",
                            value = (progress.currentLatencyMs ?: progress.result?.latencyMs)?.let {
                                String.format(java.util.Locale.US, "%.1f", it)
                            } ?: "—",
                            unit = "ms",
                            icon = Icons.Filled.Timer,
                            accent = MaterialTheme.colorScheme.primary,
                            subtitle = progress.result?.packetLossPercent?.let {
                                "Loss ${String.format(java.util.Locale.US, "%.0f%%", it)}"
                            },
                            modifier = Modifier.weight(1f)
                        )
                        MetricCard(
                            label = "Jitter",
                            value = (progress.currentJitterMs ?: progress.result?.jitterMs)?.let {
                                String.format(java.util.Locale.US, "%.1f", it)
                            } ?: "—",
                            unit = "ms",
                            icon = Icons.Filled.GraphicEq,
                            accent = MaterialTheme.colorScheme.secondary,
                            subtitle = progress.result?.let { Formatters.formatDuration(it.durationMs) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            // Expandable Test Options (Server + Ethernet Binding)
            item {
                ExpandableOptionCard(
                    title = "Test Options",
                    subtitle = "${activeServer?.name ?: "Cloudflare"} • ${if (preferEthernet) "Prefer Ethernet" else "System Default"}",
                    icon = Icons.Filled.Tune,
                    initiallyExpanded = false
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Bind test to Ethernet",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Scopes Network.socketFactory to this test only without overriding system default.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Switch(
                            checked = preferEthernet,
                            onCheckedChange = onTogglePreferEthernet,
                            modifier = Modifier.testTag("speed_test_ethernet_switch")
                        )
                    }

                    Spacer(modifier = Modifier.height(14.dp))
                    Text(
                        text = "Server Endpoint",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(servers) { server ->
                            FilterChip(
                                selected = selectedServerId == server.id,
                                onClick = { if (!isRunning) onSelectServer(server.id) },
                                label = { Text(server.name) },
                                modifier = Modifier.testTag("server_chip_${server.id}")
                            )
                        }
                    }
                    activeServer?.let {
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = it.description,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            // Expandable Recent Results
            if (history.isNotEmpty()) {
                item {
                    ExpandableOptionCard(
                        title = "Recent Results",
                        subtitle = "${history.size.coerceAtMost(5)} latest benchmark run(s)",
                        icon = Icons.Filled.History,
                        initiallyExpanded = false
                    ) {
                        history.take(5).forEachIndexed { idx, item ->
                            if (idx > 0) Spacer(modifier = Modifier.height(10.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = item.serverName,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = "${Formatters.formatTimestamp(item.timestampMs)} • ${item.transportUsed}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                StatusPill(
                                    text = item.status,
                                    compact = true,
                                    tone = when (item.status) {
                                        "COMPLETED" -> BadgeTone.POSITIVE
                                        "CANCELLED" -> BadgeTone.WARNING
                                        else -> BadgeTone.ERROR
                                    }
                                )
                            }
                            InfoKeyValueRow(
                                key = "Down / Up / Ping",
                                value = "${Formatters.formatMbps(item.downloadMbps)} / ${Formatters.formatMbps(item.uploadMbps)} Mbps • ${Formatters.formatLatencyMs(item.latencyMs)}"
                            )
                        }
                    }
                }
            }
        }
    }
}
