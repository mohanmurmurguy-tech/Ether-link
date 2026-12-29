package com.example.presentation.ethernet

import androidx.compose.foundation.Image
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.AltRoute
import androidx.compose.material.icons.filled.Cable
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.NetworkCheck
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.SettingsEthernet
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.common.Formatters
import com.example.core.common.SystemSettingsNavigator
import com.example.core.designsystem.MonoTextStyles
import com.example.core.network.LinkPropertiesParser
import com.example.domain.model.EthernetState
import com.example.presentation.components.BadgeTone
import com.example.presentation.components.EtherCard
import com.example.presentation.components.ExpandableOptionCard
import com.example.presentation.components.InfoKeyValueRow
import com.example.presentation.components.ScreenTopBar
import com.example.presentation.components.StatusPill
import com.example.presentation.components.ethernetStatusLabel
import com.example.presentation.components.ethernetStatusTone

@Composable
fun EthernetScreen(
    ethernetState: EthernetState,
    onRefresh: () -> Unit,
    onRunDiagnostics: () -> Unit,
    onOpenNetworkManager: () -> Unit
) {
    val context = LocalContext.current

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        ScreenTopBar(
            title = "Ethernet",
            subtitle = if (ethernetState.isAvailable) "USB adapter detected" else "Waiting for USB Ethernet adapter",
            trailing = {
                IconButton(
                    onClick = onRefresh,
                    modifier = Modifier.testTag("ethernet_refresh_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Refresh,
                        contentDescription = "Refresh Ethernet interface",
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
            // Clean Primary Link Card
            item {
                EtherCard(modifier = Modifier.testTag("ethernet_status_card")) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            Icon(
                                imageVector = Icons.Filled.Cable,
                                contentDescription = "Ethernet link",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(26.dp)
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text(
                                    text = if (ethernetState.isAvailable) {
                                        ethernetState.interfaceName ?: "Ethernet Link"
                                    } else {
                                        "No Adapter Detected"
                                    },
                                    style = MaterialTheme.typography.titleLarge,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = if (ethernetState.isAvailable) {
                                        LinkPropertiesParser.stripPrefixLength(ethernetState.primaryIpv4)
                                            ?: "Waiting for IP address"
                                    } else {
                                        "Updated ${Formatters.formatShortTime(ethernetState.lastUpdatedMs)}"
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        StatusPill(
                            text = ethernetStatusLabel(ethernetState.status),
                            tone = ethernetStatusTone(ethernetState.status),
                            pulse = ethernetState.isAvailable
                        )
                    }

                    if (!ethernetState.errorSummary.isNullOrBlank()) {
                        Spacer(modifier = Modifier.height(12.dp))
                        Row(verticalAlignment = Alignment.Top) {
                            Icon(
                                imageVector = Icons.Filled.Info,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.error,
                                modifier = Modifier.padding(top = 2.dp).size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Column {
                                Text(
                                    text = ethernetState.errorSummary,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.error,
                                    fontWeight = FontWeight.Medium
                                )
                                if (!ethernetState.troubleshootingHint.isNullOrBlank()) {
                                    Text(
                                        text = ethernetState.troubleshootingHint,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = onRunDiagnostics,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(46.dp)
                                .testTag("ethernet_diagnose_button")
                        ) {
                            Icon(Icons.Filled.NetworkCheck, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Diagnostics")
                        }
                        OutlinedButton(
                            onClick = onOpenNetworkManager,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(46.dp)
                                .testTag("ethernet_networks_button")
                        ) {
                            Text("All Networks")
                        }
                    }
                }
            }

            // Friendly visual setup card when disconnected
            if (!ethernetState.isAvailable) {
                item {
                    EtherCard {
                        Image(
                            painter = painterResource(id = R.drawable.img_adapter_guide_1797925161926),
                            contentDescription = "USB-C to Gigabit Ethernet adapter connection diagram",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(168.dp)
                                .clip(RoundedCornerShape(14.dp))
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = "How to Connect",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Router LAN → RJ45 Cable → USB-C Adapter → Phone",
                            style = MonoTextStyles.TechnicalValue,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "Details appear automatically the moment Android detects your adapter.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            // Progressive Disclosure: ALL Interface & LinkProperties details
            item {
                ExpandableOptionCard(
                    title = "Technical LinkProperties",
                    subtitle = "IPv4, IPv6, Gateway, DNS, MTU, Bandwidth & Handle",
                    icon = Icons.Filled.Tune,
                    badgeText = if (ethernetState.isAvailable) "Live" else "Idle",
                    badgeTone = if (ethernetState.isAvailable) BadgeTone.POSITIVE else BadgeTone.NEUTRAL,
                    initiallyExpanded = ethernetState.isAvailable
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(bottom = 10.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        StatusPill(
                            text = if (ethernetState.isAvailable) "Link: Up" else "Link: Down",
                            tone = if (ethernetState.isAvailable) BadgeTone.POSITIVE else BadgeTone.ERROR,
                            compact = true
                        )
                        StatusPill(
                            text = if (ethernetState.hasInternetCapability) "NET_INTERNET" else "No Internet Cap",
                            tone = if (ethernetState.hasInternetCapability) BadgeTone.ACCENT else BadgeTone.WARNING,
                            compact = true
                        )
                        StatusPill(
                            text = if (ethernetState.isValidated) "Validated" else "Unvalidated",
                            tone = if (ethernetState.isValidated) BadgeTone.POSITIVE else BadgeTone.NEUTRAL,
                            compact = true
                        )
                    }
                    InfoKeyValueRow("Interface Name", ethernetState.interfaceName ?: "Not exposed")
                    InfoKeyValueRow(
                        "IPv4 Address(es)",
                        if (ethernetState.ipv4Addresses.isEmpty()) "None assigned"
                        else ethernetState.ipv4Addresses.joinToString("\n")
                    )
                    InfoKeyValueRow(
                        "IPv6 Address(es)",
                        if (ethernetState.ipv6Addresses.isEmpty()) "None assigned"
                        else ethernetState.ipv6Addresses.joinToString("\n")
                    )
                    InfoKeyValueRow("Default Gateway", ethernetState.gatewayAddress ?: "Not exposed")
                    InfoKeyValueRow(
                        "DNS Servers",
                        if (ethernetState.dnsServers.isEmpty()) "None exposed"
                        else ethernetState.dnsServers.joinToString("\n")
                    )
                    InfoKeyValueRow("MTU", ethernetState.mtu?.let { "$it bytes" } ?: "Not exposed")
                    InfoKeyValueRow(
                        "Est. Down Bandwidth",
                        ethernetState.linkDownstreamBandwidthKbps?.let { "${it / 1000} Mbps (OS est.)" } ?: "Not reported"
                    )
                    InfoKeyValueRow(
                        "Est. Up Bandwidth",
                        ethernetState.linkUpstreamBandwidthKbps?.let { "${it / 1000} Mbps (OS est.)" } ?: "Not reported"
                    )
                    InfoKeyValueRow(
                        "Metered Status",
                        if (ethernetState.isAvailable) {
                            if (ethernetState.isNotMetered) "Unmetered" else "Metered"
                        } else "—"
                    )
                    InfoKeyValueRow(
                        "Network Handle",
                        ethernetState.networkHandle?.toString() ?: "—"
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Missing fields indicate Android/OEM restrictions rather than fabricated values.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Expandable Routing Table
            if (ethernetState.routes.isNotEmpty()) {
                item {
                    ExpandableOptionCard(
                        title = "Routing Table",
                        subtitle = "${ethernetState.routes.size} active route(s) reported by OS",
                        icon = Icons.AutoMirrored.Filled.AltRoute,
                        initiallyExpanded = false
                    ) {
                        ethernetState.routes.forEach { route ->
                            InfoKeyValueRow(
                                key = if (route.isDefaultRoute) "${route.destination} (default)" else route.destination,
                                value = "via ${route.gateway ?: "direct link"}"
                            )
                        }
                    }
                }
            }

            // System Settings shortcut
            item {
                OutlinedButton(
                    onClick = { SystemSettingsNavigator.openEthernetSettings(context) },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("ethernet_system_settings_button")
                ) {
                    Icon(Icons.Filled.SettingsEthernet, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Open Android Ethernet Settings")
                }
            }
        }
    }
}
