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
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.core.common.Formatters
import com.example.core.designsystem.LocalEtherLinkStatusColors
import com.example.core.designsystem.MonoTextStyles
import com.example.domain.model.DiagnosticReport
import com.example.domain.model.DiagnosticStatus
import com.example.presentation.components.BadgeTone
import com.example.presentation.components.EtherCard
import com.example.presentation.components.ExpandableOptionCard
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
    val statusColors = LocalEtherLinkStatusColors.current

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        ScreenTopBar(
            title = "Diagnostics",
            subtitle = "One-tap connection health check",
            onBack = onBack
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                EtherCard(cornerRadius = 22.dp) {
                    OutlinedTextField(
                        value = targetDomain,
                        onValueChange = { targetDomain = it },
                        label = { Text("Target domain") },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("diagnostics_domain_input")
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Button(
                        onClick = { onRunDiagnostics(targetDomain) },
                        enabled = !isRunning,
                        shape = RoundedCornerShape(50),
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
                            Text("Running Checks…")
                        } else {
                            Icon(Icons.Filled.PlayArrow, contentDescription = null)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(if (preferEthernet) "Run Diagnostics (Ethernet)" else "Run Diagnostics")
                        }
                    }
                }
            }

            if (report == null && !isRunning) {
                item {
                    EtherCard {
                        Text(
                            text = "What Gets Checked",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "Adapter link, IP & gateway, DNS lookup speed, router reachability, HTTP/HTTPS access, and TCP latency/jitter — each result expands for technical details.",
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
                                Spacer(modifier = Modifier.height(2.dp))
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

                item { SectionHeader(title = "RESULTS (${report.items.size})") }

                items(report.items) { item ->
                    val (icon, tone, tint) = when (item.status) {
                        DiagnosticStatus.PASS -> Triple(Icons.Filled.CheckCircle, BadgeTone.POSITIVE, statusColors.connected)
                        DiagnosticStatus.WARN -> Triple(Icons.Filled.Warning, BadgeTone.WARNING, statusColors.warning)
                        DiagnosticStatus.FAIL -> Triple(Icons.Filled.Error, BadgeTone.ERROR, statusColors.error)
                        DiagnosticStatus.SKIPPED -> Triple(Icons.Filled.RemoveCircleOutline, BadgeTone.NEUTRAL, MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    ExpandableOptionCard(
                        title = item.title,
                        subtitle = item.metricValue ?: item.status.name,
                        icon = icon,
                        badgeText = item.status.name,
                        badgeTone = tone,
                        initiallyExpanded = item.status == DiagnosticStatus.FAIL || item.status == DiagnosticStatus.WARN
                    ) {
                        Text(
                            text = item.detail,
                            style = MonoTextStyles.TechnicalValue,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        if (!item.troubleshootingHint.isNullOrBlank()) {
                            Spacer(modifier = Modifier.height(10.dp))
                            Row(verticalAlignment = Alignment.Top) {
                                Icon(
                                    imageVector = Icons.Filled.Build,
                                    contentDescription = null,
                                    tint = tint,
                                    modifier = Modifier.size(15.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = item.troubleshootingHint,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
