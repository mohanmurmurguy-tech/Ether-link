package com.example.presentation.sharing

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Checklist
import androidx.compose.material.icons.filled.FormatListNumbered
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.WifiTethering
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.common.SystemSettingsNavigator
import com.example.core.designsystem.MonoTextStyles
import com.example.domain.model.SharingState
import com.example.domain.model.SharingSupportLevel
import com.example.presentation.components.BadgeTone
import com.example.presentation.components.EtherCard
import com.example.presentation.components.ExpandableOptionCard
import com.example.presentation.components.InfoKeyValueRow
import com.example.presentation.components.ScreenTopBar
import com.example.presentation.components.StatusPill

@Composable
fun SharingScreen(
    sharingState: SharingState,
    onRefresh: () -> Unit,
    onHotspotConfirmed: (Boolean) -> Unit,
    onClientConnectedConfirmed: (Boolean) -> Unit,
    onClientInternetVerified: (Boolean) -> Unit,
    onReportUnsupported: (Boolean) -> Unit,
    onResetWorkflow: () -> Unit
) {
    val context = LocalContext.current

    val statusTone = when (sharingState.supportLevel) {
        SharingSupportLevel.VERIFIED -> BadgeTone.POSITIVE
        SharingSupportLevel.SUPPORTED_GUIDED -> BadgeTone.ACCENT
        SharingSupportLevel.UNVERIFIED -> BadgeTone.WARNING
        SharingSupportLevel.UPSTREAM_MISSING -> BadgeTone.WARNING
        SharingSupportLevel.RESTRICTED_OR_UNSUPPORTED -> BadgeTone.ERROR
    }

    val completedSteps = sharingState.steps.count { it.isCompleted }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        ScreenTopBar(
            title = "Share Internet",
            subtitle = "USB Ethernet → Wi-Fi Hotspot (Guided)",
            trailing = {
                IconButton(
                    onClick = onRefresh,
                    modifier = Modifier.testTag("sharing_refresh_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Refresh,
                        contentDescription = "Refresh sharing capabilities",
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
            }
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Hero Topology Card (Crisp dark scrim works in Light & Dark modes)
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(22.dp))
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.img_topology_hero_1797925146016),
                        contentDescription = "Ethernet to Wi-Fi hotspot topology",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(152.dp)
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(152.dp)
                            .background(
                                Brush.horizontalGradient(
                                    0.0f to Color(0xFF040A16).copy(alpha = 0.96f),
                                    0.65f to Color(0xFF040A16).copy(alpha = 0.76f),
                                    1.0f to Color(0xFF040A16).copy(alpha = 0.28f)
                                )
                            )
                    )
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(152.dp)
                            .padding(18.dp),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        StatusPill(text = sharingState.supportLevel.label, tone = statusTone)
                        Column {
                            Text(
                                text = "Router → USB Ethernet → Phone → Hotspot",
                                style = MonoTextStyles.TechnicalValue,
                                color = Color(0xFF00DDF7)
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = sharingState.tetheringStatusMessage,
                                style = MaterialTheme.typography.bodySmall,
                                color = Color(0xFFDDEAFF),
                                maxLines = 3
                            )
                        }
                    }
                }
            }

            // Primary Action
            item {
                Button(
                    onClick = { SystemSettingsNavigator.openHotspotSettings(context) },
                    shape = RoundedCornerShape(50),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("sharing_open_hotspot_button")
                ) {
                    Icon(Icons.Filled.WifiTethering, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Open Android Hotspot Settings")
                    Spacer(modifier = Modifier.width(6.dp))
                    Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                }
            }

            // Expandable 7-Step Guide
            item {
                ExpandableOptionCard(
                    title = "7-Step Sharing Guide",
                    subtitle = "$completedSteps of ${sharingState.steps.size} steps completed",
                    icon = Icons.Filled.FormatListNumbered,
                    badgeText = "$completedSteps/${sharingState.steps.size}",
                    badgeTone = if (completedSteps == sharingState.steps.size) BadgeTone.POSITIVE else BadgeTone.ACCENT,
                    initiallyExpanded = true
                ) {
                    sharingState.steps.forEachIndexed { idx, step ->
                        if (idx > 0) Spacer(modifier = Modifier.height(12.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.Top
                        ) {
                            Surface(
                                modifier = Modifier.size(28.dp),
                                shape = CircleShape,
                                color = if (step.isCompleted) {
                                    MaterialTheme.colorScheme.tertiary
                                } else {
                                    MaterialTheme.colorScheme.surfaceVariant
                                }
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    if (step.isCompleted) {
                                        Icon(
                                            imageVector = Icons.Filled.Check,
                                            contentDescription = "Step completed",
                                            tint = MaterialTheme.colorScheme.onTertiary,
                                            modifier = Modifier.size(15.dp)
                                        )
                                    } else {
                                        Text(
                                            text = step.stepNumber.toString(),
                                            style = MaterialTheme.typography.labelLarge,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = step.title,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = step.description,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    TextButton(onClick = onResetWorkflow) {
                        Text("Reset Checklist")
                    }
                }
            }

            // Expandable Verification Checklist
            item {
                ExpandableOptionCard(
                    title = "Verify Hotspot Connection",
                    subtitle = "Confirm each step on your second device",
                    icon = Icons.Filled.Checklist,
                    initiallyExpanded = false
                ) {
                    VerificationCheckRow(
                        label = "I enabled Wi-Fi Hotspot in Android Settings",
                        checked = sharingState.userConfirmedHotspotEnabled,
                        onCheckedChange = onHotspotConfirmed,
                        testTag = "check_hotspot_enabled"
                    )
                    VerificationCheckRow(
                        label = "A second device is connected to the Hotspot",
                        checked = sharingState.userConfirmedClientConnected,
                        onCheckedChange = onClientConnectedConfirmed,
                        enabled = sharingState.userConfirmedHotspotEnabled,
                        testTag = "check_client_connected"
                    )
                    VerificationCheckRow(
                        label = "The second device verified working Ethernet internet",
                        checked = sharingState.userConfirmedClientInternetVerified,
                        onCheckedChange = onClientInternetVerified,
                        enabled = sharingState.userConfirmedClientConnected && sharingState.isEthernetUpstreamReady,
                        testTag = "check_client_verified"
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedButton(
                        onClick = { onReportUnsupported(!sharingState.userReportedSharingUnsupported) },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(44.dp)
                            .testTag("report_unsupported_button")
                    ) {
                        Text(
                            if (sharingState.userReportedSharingUnsupported) {
                                "Clear Unsupported Flag"
                            } else {
                                "Mark Sharing Unsupported on This Device"
                            }
                        )
                    }
                }
            }

            // Expandable Technical Capabilities & Transparency
            item {
                ExpandableOptionCard(
                    title = "Technical Capabilities & API Notes",
                    subtitle = "Device info, upstream state & non-root policy",
                    icon = Icons.Filled.Tune,
                    initiallyExpanded = false
                ) {
                    InfoKeyValueRow(
                        "Ethernet Upstream",
                        if (sharingState.isEthernetUpstreamReady) {
                            "Ready (${sharingState.ethernetInterfaceName ?: "eth"})"
                        } else "Not ready"
                    )
                    InfoKeyValueRow("Upstream IPv4", sharingState.ethernetIpv4 ?: "—")
                    InfoKeyValueRow(
                        "Wi-Fi Hardware",
                        if (sharingState.isWifiHardwareAvailable) "Available" else "Unavailable"
                    )
                    InfoKeyValueRow("Direct Tethering API", "Protected by OS")
                    InfoKeyValueRow("Connected Clients", sharingState.connectedClientsInfo, mono = false)
                    InfoKeyValueRow(
                        "Device / API",
                        "${sharingState.deviceManufacturer} ${sharingState.deviceModel} (API ${sharingState.androidApiLevel})"
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(verticalAlignment = Alignment.Top) {
                        Icon(
                            imageVector = Icons.Filled.Security,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(top = 2.dp).size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "EtherLink uses only public Android APIs—no root, hidden APIs, or TETHER_PRIVILEGED bypasses.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun VerificationCheckRow(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    enabled: Boolean = true,
    testTag: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Checkbox(
            checked = checked,
            onCheckedChange = onCheckedChange,
            enabled = enabled,
            modifier = Modifier.testTag(testTag)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = if (enabled) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
