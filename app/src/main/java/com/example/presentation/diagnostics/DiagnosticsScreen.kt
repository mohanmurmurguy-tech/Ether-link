package com.example.presentation.diagnostics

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
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Error
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.RemoveCircleOutline
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.common.Formatters
import com.example.core.designsystem.MonoTextStyles
import com.example.domain.model.DiagnosticReport
import com.example.domain.model.DiagnosticStatus
import com.example.presentation.components.BadgeTone
import com.example.presentation.components.EtherCard
import com.example.presentation.components.ScreenTopBar
import com.example.presentation.components.SectionHeader
import com.example.presentation.components.StatusPill

@Composable
fun DiagnosticsScreen(
    defaultDomain: String,
    report: DiagnosticReport?,
    isRunning: Boolean,
    preferEthernet: Boolean,
    onRunDiagnostics: (String) -> Unit,
    onBack: () -> Unit
) {
    var targetDomain by remember(defaultDomain) { mutableStateOf(defaultDomain) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        ScreenTopBar(
            title = "Diagnostics",
            subtitle = "DNS, Gateway, HTTP/HTTPS, Latency & Troubleshooting",
            onBack = onBack
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                EtherCard {
                    OutlinedTextField(
                        value = targetDomain,
                        onValueChange = { targetDomain = it },
                        label = { Text("Target domain to test") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("diagnostics_domain_input")
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Button(
                        onClick = { onRunDiagnostics(targetDomain) },
                        enabled = !isRunning,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("diagnostics_run_button")
                    ) {
                        if (isRunning) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                strokeWidth = 2.dp,
                                color = MaterialTheme.colorScheme.onPrimary
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Running Diagnostics…")
                        } else {
                            Icon(Icons.Filled.PlayArrow, contentDescription = null)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(if (preferEthernet) "Run Suite (Prefer Ethernet)" else "Run Suite (Default Network)")
                        }
                    }
                }
            }

            if (report == null && !isRunning) {
                item {
                    EtherCard {
                        Text(
                            text = "Ready to Diagnose",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "Tests adapter link state, IPv4/gateway assignment, DNS resolution time, gateway reachability (noting ICMP limits), HTTP/HTTPS connectivity, and repeated TCP latency/jitter.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            if (report != null) {
                item {
                    EtherCard {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = report.summary,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "${report.targetDomain} • ${report.transportUsed} • ${Formatters.formatDuration(report.durationMs)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            StatusPill(
                                text = report.overallStatus.name,
                                tone = when (report.overallStatus) {
                                    DiagnosticStatus.PASS -> BadgeTone.POSITIVE
                                    DiagnosticStatus.WARN -> BadgeTone.WARNING
                                    DiagnosticStatus.FAIL -> BadgeTone.ERROR
                                    DiagnosticStatus.SKIPPED -> BadgeTone.NEUTRAL
                                }
                            )
                        }
                    }
                }

                item { SectionHeader(title = "Check Results (${report.items.size})") }

                items(report.items) { item ->
                    val (icon, tint) = when (item.status) {
                        DiagnosticStatus.PASS -> Icons.Filled.CheckCircle to MaterialTheme.colorScheme.tertiary
                        DiagnosticStatus.WARN -> Icons.Filled.Warning to Color(0xFFFFB020)
                        DiagnosticStatus.FAIL -> Icons.Filled.Error to MaterialTheme.colorScheme.error
                        DiagnosticStatus.SKIPPED -> Icons.Filled.RemoveCircleOutline to MaterialTheme.colorScheme.onSurfaceVariant
                    }
                    EtherCard {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.Top
                        ) {
                            Icon(
                                imageVector = icon,
                                contentDescription = item.status.name,
                                tint = tint,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = item.title,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        fontWeight = FontWeight.SemiBold,
                                        modifier = Modifier.weight(1f)
                                    )
                                    if (!item.metricValue.isNullOrBlank()) {
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = item.metricValue,
                                            style = MonoTextStyles.TechnicalValue,
                                            color = tint
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = item.detail,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                if (!item.troubleshootingHint.isNullOrBlank()) {
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Row(verticalAlignment = Alignment.Top) {
                                        Icon(
                                            imageVector = Icons.Filled.Build,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(14.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = item.troubleshootingHint,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
