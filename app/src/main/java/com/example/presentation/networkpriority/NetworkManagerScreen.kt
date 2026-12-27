package com.example.presentation.networkpriority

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
import androidx.compose.material.icons.filled.Cable
import androidx.compose.material.icons.filled.CellTower
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.VpnKey
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.core.common.SystemSettingsNavigator
import com.example.domain.model.NetworkInfo
import com.example.domain.model.NetworkOverview
import com.example.domain.model.TransportType
import com.example.presentation.components.BadgeTone
import com.example.presentation.components.EtherCard
import com.example.presentation.components.InfoKeyValueRow
import com.example.presentation.components.ScreenTopBar
import com.example.presentation.components.SectionHeader
import com.example.presentation.components.StatusPill

@Composable
fun NetworkManagerScreen(
    overview: NetworkOverview,
    preferEthernetForAppOps: Boolean,
    onTogglePreferEthernet: (Boolean) -> Unit,
    onRefresh: () -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        ScreenTopBar(
            title = "Network Manager",
            subtitle = "Transports, default route & app-scoped binding",
            onBack = onBack,
            trailing = {
                IconButton(
                    onClick = onRefresh,
                    modifier = Modifier.testTag("network_manager_refresh_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Refresh,
                        contentDescription = "Refresh networks",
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
            // App-Level Ethernet Selection Control
            item {
                EtherCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Use Ethernet for EtherLink Ops",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Uses Network.openConnection() and SocketFactory scoped to Speed Test & Diagnostics.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Switch(
                            checked = preferEthernetForAppOps,
                            onCheckedChange = onTogglePreferEthernet,
                            modifier = Modifier.testTag("network_manager_prefer_eth_switch")
                        )
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(verticalAlignment = Alignment.Top) {
                        Icon(
                            imageVector = Icons.Filled.Info,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "This does NOT change Android's system-wide default network or disable Wi-Fi / Mobile Data.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            // Availability Summary Row
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    StatusPill(
                        text = "ETH: ${if (overview.ethernetNetwork != null) "Up" else "Off"}",
                        tone = if (overview.ethernetNetwork?.isValidated == true) BadgeTone.POSITIVE
                        else if (overview.ethernetNetwork != null) BadgeTone.WARNING else BadgeTone.NEUTRAL
                    )
                    StatusPill(
                        text = "Wi-Fi: ${if (overview.wifiNetwork != null) "Up" else "Off"}",
                        tone = if (overview.wifiNetwork != null) BadgeTone.ACCENT else BadgeTone.NEUTRAL
                    )
                    StatusPill(
                        text = "Cell: ${if (overview.cellularNetwork != null) "Up" else "Off"}",
                        tone = if (overview.cellularNetwork != null) BadgeTone.ACCENT else BadgeTone.NEUTRAL
                    )
                }
            }

            // Default Network Card
            item { SectionHeader(title = "Android Default Network") }
            item {
                val def = overview.defaultNetwork
                if (def != null) {
                    NetworkInfoCard(info = def)
                } else {
                    EtherCard {
                        Text(
                            text = "No active default network reported by ConnectivityManager.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            // All Available Networks
            item { SectionHeader(title = "Available Networks (${overview.availableNetworks.size})") }
            if (overview.availableNetworks.isEmpty()) {
                item {
                    EtherCard {
                        Text(
                            text = "No networks with internet capability are currently active.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            } else {
                items(overview.availableNetworks, key = { it.id }) { info ->
                    NetworkInfoCard(info = info)
                }
            }

            // System Settings Buttons
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = { SystemSettingsNavigator.openInternetPanelOrSettings(context) },
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("network_open_internet_panel")
                    ) {
                        Text("Internet Panel")
                        Spacer(modifier = Modifier.width(6.dp))
                        Icon(Icons.Filled.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                    }
                    OutlinedButton(
                        onClick = { SystemSettingsNavigator.openNetworkSettings(context) },
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("network_open_settings")
                    ) {
                        Text("Network Settings")
                    }
                }
            }
        }
    }
}

@Composable
private fun NetworkInfoCard(info: NetworkInfo) {
    val icon = when (info.transport) {
        TransportType.ETHERNET -> Icons.Filled.Cable
        TransportType.WIFI -> Icons.Filled.Wifi
        TransportType.CELLULAR -> Icons.Filled.CellTower
        TransportType.VPN -> Icons.Filled.VpnKey
        else -> Icons.Filled.Info
    }
    EtherCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = icon,
                    contentDescription = info.transport.displayName,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(22.dp)
                )
                Spacer(modifier = Modifier.width(10.dp))
                Column {
                    Text(
                        text = info.transport.displayName,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = info.interfaceName ?: "Handle ${info.id}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                if (info.isDefault) {
                    StatusPill(text = "Default", tone = BadgeTone.ACCENT)
                }
                StatusPill(
                    text = if (info.isValidated) "Validated" else if (info.hasInternetCapability) "Unvalidated" else "Local",
                    tone = if (info.isValidated) BadgeTone.POSITIVE else BadgeTone.WARNING
                )
            }
        }
        Spacer(modifier = Modifier.height(8.dp))
        InfoKeyValueRow(
            "IPv4",
            info.ipv4Addresses.joinToString(", ").ifBlank { "Not exposed" }
        )
        InfoKeyValueRow("Gateway", info.gateway ?: "Not exposed")
        InfoKeyValueRow("DNS", info.dnsServers.joinToString(", ").ifBlank { "Not exposed" })
        InfoKeyValueRow(
            "Capabilities",
            info.capabilitiesSummary.joinToString(" • ").ifBlank { "None" },
            mono = false
        )
    }
}
