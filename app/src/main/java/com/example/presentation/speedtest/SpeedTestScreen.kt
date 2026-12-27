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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Cancel
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Timer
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
import com.example.presentation.components.InfoKeyValueRow
import com.example.presentation.components.MetricCard
import com.example.presentation.components.ScreenTopBar
import com.example.presentation.components.SectionHeader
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

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        ScreenTopBar(
            title = "Speed Test",
            subtitle = "Real HTTP byte-transfer benchmark",
            trailing = {
                StatusPill(
                    text = if (preferEthernet && ethernetState.isAvailable) "Ethernet" else "Default Net",
                    tone = if (preferEthernet && ethernetState.isAvailable) BadgeTone.POSITIVE else BadgeTone.ACCENT
                )
            }
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Gauge Card
            item {
                EtherCard(
                    modifier = Modifier.fillMaxWidth()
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
                            modifier = Modifier.size(230.dp)
                        )

                        if (isRunning) {
                            Spacer(modifier = Modifier.height(6.dp))
                            LinearProgressIndicator(
                                progress = { progress.progressFraction },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(6.dp)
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

                        Spacer(modifier = Modifier.height(14.dp))

                        if (isRunning) {
                            Button(
                                onClick = onCancelTest,
                                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(50.dp)
                                    .testTag("speed_test_cancel_button")
                            ) {
                                Icon(Icons.Filled.Cancel, contentDescription = null)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Cancel Test")
                            }
                        } else {
                            Button(
                                onClick = onStartTest,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(50.dp)
                                    .testTag("speed_test_start_button")
                            ) {
                                Icon(Icons.Filled.PlayArrow, contentDescription = null)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Start Real Speed Test")
                            }
                        }
                    }
                }
            }

            // Live Sparkline
            if (progress.liveThroughputSeries.size >= 2) {
                item {
                    EtherCard {
                        Text(
                            text = "Live Throughput Curve",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        ThroughputSparkline(
                            points = progress.liveThroughputSeries,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(72.dp)
                        )
                    }
                }
            }

            // 4 Metrics Grid
            item {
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
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    MetricCard(
                        label = "Latency",
                        value = (progress.currentLatencyMs ?: progress.result?.latencyMs)?.let {
                            String.format(java.util.Locale.US, "%.1f", it)
                        } ?: "—",
                        unit = "ms",
                        icon = Icons.Filled.Timer,
                        accent = MaterialTheme.colorScheme.primary,
                        subtitle = progress.result?.packetLossPercent?.let {
                            "HTTP loss ${String.format(java.util.Locale.US, "%.0f%%", it)}"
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

            // Server & Binding Controls
            item { SectionHeader(title = "Test Configuration") }

            item {
                EtherCard {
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
                                text = "Uses Network.socketFactory for this test only; does not change system default.",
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

                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = "Endpoint",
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
                    servers.firstOrNull { it.id == selectedServerId }?.let { active ->
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = active.description,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            // Recent Results
            if (history.isNotEmpty()) {
                item { SectionHeader(title = "Recent Results") }
                items(history.take(5), key = { it.id }) { item ->
                    EtherCard {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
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
                                tone = when (item.status) {
                                    "COMPLETED" -> BadgeTone.POSITIVE
                                    "CANCELLED" -> BadgeTone.WARNING
                                    else -> BadgeTone.ERROR
                                }
                            )
                        }
                        Spacer(modifier = Modifier.height(6.dp))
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
