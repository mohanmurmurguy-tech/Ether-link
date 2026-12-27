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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.WifiTethering
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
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
import com.example.presentation.components.InfoKeyValueRow
import com.example.presentation.components.ScreenTopBar
import com.example.presentation.components.SectionHeader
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

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        ScreenTopBar(
            title = "Internet Sharing",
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
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Hero Topology Card
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(20.dp))
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.img_topology_hero_1797925146016),
                        contentDescription = "Ethernet to Wi-Fi hotspot topology",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(144.dp)
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(144.dp)
                            .background(
                                Brush.horizontalGradient(
                                    0.0f to MaterialTheme.colorScheme.background.copy(alpha = 0.94f),
                                    0.65f to MaterialTheme.colorScheme.background.copy(alpha = 0.70f),
                                    1.0f to Color.Transparent
                                )
                            )
                    )
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(144.dp)
                            .padding(16.dp),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        StatusPill(text = sharingState.supportLevel.label, tone = statusTone)
                        Column {
                            Text(
                                text = "Router → USB Ethernet → Phone → Hotspot",
                                style = MonoTextStyles.TechnicalValue,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = sharingState.tetheringStatusMessage,
                                style = MaterialTheme.typography.bodySmall,
                                color = Color(0xFFD9E6FA),
                                maxLines = 3
                            )
                        }
                    }
                }
            }

            // Primary Hotspot Settings Action
            item {
                Button(
                    onClick = { SystemSettingsNavigator.openHotspotSettings(context) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("sharing_open_hotspot_button")
                ) {
                    Icon(Icons.Filled.WifiTethering, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Open Android Hotspot Settings")
                    Spacer(modifier = Modifier.width(6.dp))
                    Icon(Icons.Filled.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                }
            }

            // Important non-root & USB tethering clarity card
            item {
                EtherCard {
                    Row(verticalAlignment = Alignment.Top) {
                        Icon(
                            imageVector = Icons.Filled.Security,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier
                                .padding(top = 2.dp)
                                .size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(
                                text = "Permission & API Transparency",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "EtherLink uses only authorized public Android APIs—no root, hidden APIs, or TETHER_PRIVILEGED bypasses. It will never falsely report that Hotspot sharing started. Keep USB Ethernet connected as upstream (do not confuse this with USB Tethering).",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            // Capability Snapshot
            item { SectionHeader(title = "Capability Diagnostics") }
            item {
                EtherCard {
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
                    InfoKeyValueRow(
                        "Direct Tethering API",
                        "Protected by OS"
                    )
                    InfoKeyValueRow(
                        "Connected Clients",
                        sharingState.connectedClientsInfo,
                        mono = false
                    )
                    InfoKeyValueRow(
                        "Device / API",
                        "${sharingState.deviceManufacturer} ${sharingState.deviceModel} (API ${sharingState.androidApiLevel})"
                    )
                }
            }

            // 7-Step Guided Workflow
            item {
                SectionHeader(
                    title = "7-Step Sharing Workflow",
                    actionLabel = "Reset",
                    onActionClick = onResetWorkflow
                )
            }

            items(sharingState.steps, key = { it.stepNumber }) { step ->
                EtherCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.Top
                    ) {
                        Surface(
                            modifier = Modifier.size(30.dp),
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
                                        modifier = Modifier.size(16.dp)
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
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = step.description,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            if (step.stepNumber == 3) {
                                Spacer(modifier = Modifier.height(8.dp))
                                OutlinedButton(
                                    onClick = { SystemSettingsNavigator.openHotspotSettings(context) },
                                    modifier = Modifier.height(40.dp)
                                ) {
                                    Text("Open Hotspot Settings")
                                }
                            }
                        }
                    }
                }
            }

            // Interactive User Verification Checkboxes
            item { SectionHeader(title = "Post-Activation Verification") }
            item {
                EtherCard {
                    Text(
                        text = "Confirm each physical step below after checking on your device:",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(8.dp))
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
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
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
