package com.example.presentation.settings

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Checklist
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.core.common.SystemSettingsNavigator
import com.example.core.permissions.NotificationPermissionHelper
import com.example.domain.model.AppPreferences
import com.example.presentation.components.EtherCard
import com.example.presentation.components.ExpandableOptionCard
import com.example.presentation.components.ScreenTopBar
import com.example.presentation.components.SectionHeader
import com.example.service.NetworkMonitoringService

@Composable
fun SettingsScreen(
    preferences: AppPreferences,
    onPreferEthernetChanged: (Boolean) -> Unit,
    onDiagnosticDomainSaved: (String) -> Unit,
    onCustomUrlsSaved: (String, String) -> Unit,
    onContinuousMonitoringChanged: (Boolean) -> Unit,
    onDisconnectAlertsChanged: (Boolean) -> Unit,
    onRefreshIntervalChanged: (Int) -> Unit,
    onDarkThemeChanged: (Boolean) -> Unit,
    onOpenHistory: () -> Unit,
    onClearHistory: () -> Unit
) {
    val context = LocalContext.current
    var domainText by remember(preferences.diagnosticDomain) { mutableStateOf(preferences.diagnosticDomain) }
    var customDlText by remember(preferences.customDownloadUrl) { mutableStateOf(preferences.customDownloadUrl) }
    var customUlText by remember(preferences.customUploadUrl) { mutableStateOf(preferences.customUploadUrl) }
    var showClearDialog by remember { mutableStateOf(false) }
    var notificationStatusNote by remember { mutableStateOf<String?>(null) }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            notificationStatusNote = null
            onContinuousMonitoringChanged(true)
            NetworkMonitoringService.start(context)
        } else {
            onContinuousMonitoringChanged(false)
            notificationStatusNote = "Notification permission denied. Grant it in System Settings to run the foreground monitor."
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        ScreenTopBar(
            title = "Settings",
            subtitle = "Simple defaults, advanced options below"
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Simple Primary Preferences
            item { SectionHeader(title = "PREFERENCES") }
            item {
                EtherCard {
                    SettingSwitchRow(
                        title = "Prefer Ethernet",
                        subtitle = "Bind Speed Test & Diagnostics to Ethernet when connected",
                        checked = preferences.preferEthernetForAppOps,
                        onCheckedChange = onPreferEthernetChanged,
                        testTag = "setting_prefer_ethernet"
                    )
                    HorizontalDivider(
                        color = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f),
                        modifier = Modifier.padding(vertical = 10.dp)
                    )
                    SettingSwitchRow(
                        title = "Dark Theme",
                        subtitle = "Midnight navy & cyan appearance",
                        checked = preferences.useDarkTheme,
                        onCheckedChange = onDarkThemeChanged,
                        testTag = "setting_dark_theme"
                    )
                }
            }

            // Expandable Monitoring Options
            item {
                ExpandableOptionCard(
                    title = "Background Monitoring",
                    subtitle = if (preferences.continuousMonitoringEnabled) "Active • ${preferences.monitorRefreshIntervalSec}s refresh" else "Off • Optional live status bar",
                    icon = Icons.Filled.Notifications,
                    initiallyExpanded = false
                ) {
                    SettingSwitchRow(
                        title = "Continuous foreground monitor",
                        subtitle = "Persistent notification with Stop button",
                        checked = preferences.continuousMonitoringEnabled,
                        onCheckedChange = { enable ->
                            if (enable) {
                                if (NotificationPermissionHelper.hasNotificationPermission(context)) {
                                    notificationStatusNote = null
                                    onContinuousMonitoringChanged(true)
                                    NetworkMonitoringService.start(context)
                                } else if (NotificationPermissionHelper.isNotificationPermissionRequired()) {
                                    permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                }
                            } else {
                                onContinuousMonitoringChanged(false)
                                NetworkMonitoringService.stop(context)
                            }
                        },
                        testTag = "setting_continuous_monitoring"
                    )
                    if (!notificationStatusNote.isNullOrBlank()) {
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = notificationStatusNote!!,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    SettingSwitchRow(
                        title = "Adapter disconnect alerts",
                        subtitle = "Alert when USB Ethernet link drops",
                        checked = preferences.disconnectAlertsEnabled,
                        onCheckedChange = onDisconnectAlertsChanged,
                        testTag = "setting_disconnect_alerts"
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = "Refresh interval",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(1, 2, 3, 5).forEach { sec ->
                            FilterChip(
                                selected = preferences.monitorRefreshIntervalSec == sec,
                                onClick = { onRefreshIntervalChanged(sec) },
                                label = { Text("${sec}s") },
                                modifier = Modifier.testTag("refresh_interval_${sec}s")
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    TextButton(
                        onClick = { SystemSettingsNavigator.openAppNotificationSettings(context) },
                        modifier = Modifier.testTag("setting_notification_settings_button")
                    ) {
                        Text("Manage Notification Settings")
                    }
                }
            }

            // Expandable Advanced Endpoints
            item {
                ExpandableOptionCard(
                    title = "Advanced Endpoints",
                    subtitle = "Diagnostic domain & custom speed-test URLs",
                    icon = Icons.Filled.Tune,
                    initiallyExpanded = false
                ) {
                    OutlinedTextField(
                        value = domainText,
                        onValueChange = { domainText = it },
                        label = { Text("Diagnostic target domain") },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("setting_diagnostic_domain_input")
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Button(
                        onClick = { onDiagnosticDomainSaved(domainText) },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(44.dp)
                            .testTag("setting_save_domain_button")
                    ) {
                        Text("Save Domain")
                    }
                    Spacer(modifier = Modifier.height(14.dp))
                    OutlinedTextField(
                        value = customDlText,
                        onValueChange = { customDlText = it },
                        label = { Text("Custom download URL (optional)") },
                        placeholder = { Text("https://your-server/test-25mb.bin") },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("setting_custom_dl_input")
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(
                        value = customUlText,
                        onValueChange = { customUlText = it },
                        label = { Text("Custom upload URL (optional)") },
                        placeholder = { Text("https://your-server/upload") },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("setting_custom_ul_input")
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedButton(
                        onClick = { onCustomUrlsSaved(customDlText, customUlText) },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(44.dp)
                            .testTag("setting_save_custom_urls_button")
                    ) {
                        Text("Save Custom Endpoints")
                    }
                }
            }

            // Expandable Hardware Checklist
            item {
                ExpandableOptionCard(
                    title = "Hardware Test Checklist",
                    subtitle = "7-step physical USB Ethernet adapter verification",
                    icon = Icons.Filled.Checklist,
                    initiallyExpanded = false
                ) {
                    val checklist = listOf(
                        "1. Plug USB-C Gigabit adapter (RTL8153 / AX88179) into phone.",
                        "2. Connect working RJ45 cable to a DHCP router LAN port.",
                        "3. Confirm EtherLink shows Connected + real IPv4, gateway & DNS.",
                        "4. Run Diagnostics & Speed Test bound to Ethernet.",
                        "5. Enable Android Wi-Fi Hotspot while keeping Ethernet active.",
                        "6. Connect a second device and verify internet browsing.",
                        "7. Unplug & replug adapter to verify disconnect alerts."
                    )
                    checklist.forEach { line ->
                        Text(
                            text = line,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(vertical = 3.dp)
                        )
                    }
                }
            }

            // Data & History Row
            item { SectionHeader(title = "DATA") }
            item {
                EtherCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = onOpenHistory,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(46.dp)
                                .testTag("setting_open_history_button")
                        ) {
                            Text("View History")
                        }
                        OutlinedButton(
                            onClick = { showClearDialog = true },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(46.dp)
                                .testTag("setting_clear_history_button")
                        ) {
                            Text("Clear Data", color = MaterialTheme.colorScheme.error)
                        }
                    }
                }
            }

            item {
                Text(
                    text = "EtherLink v1.1 • Local storage only • Zero tracking",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 4.dp)
                )
            }
        }
    }

    if (showClearDialog) {
        AlertDialog(
            onDismissRequest = { showClearDialog = false },
            title = { Text("Clear EtherLink History?") },
            text = { Text("This deletes all saved connection events, speed tests, diagnostic reports, and traffic samples from the local Room database.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        onClearHistory()
                        showClearDialog = false
                    },
                    modifier = Modifier.testTag("confirm_clear_history_button")
                ) {
                    Text("Clear", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
private fun SettingSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Spacer(modifier = Modifier.width(10.dp))
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = Modifier.testTag(testTag)
        )
    }
}
