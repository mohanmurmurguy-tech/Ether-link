package com.example.core.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.domain.model.AppPreferences
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.etherLinkDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "etherlink_preferences"
)

class EtherLinkPreferences(private val context: Context) {

    private object Keys {
        val PREFER_ETHERNET = booleanPreferencesKey("prefer_ethernet_for_app_ops")
        val DIAGNOSTIC_DOMAIN = stringPreferencesKey("diagnostic_domain")
        val SPEED_TEST_SERVER_ID = stringPreferencesKey("speed_test_server_id")
        val CUSTOM_DOWNLOAD_URL = stringPreferencesKey("custom_download_url")
        val CUSTOM_UPLOAD_URL = stringPreferencesKey("custom_upload_url")
        val CONTINUOUS_MONITORING = booleanPreferencesKey("continuous_monitoring_enabled")
        val DISCONNECT_ALERTS = booleanPreferencesKey("disconnect_alerts_enabled")
        val MONITOR_REFRESH_SEC = intPreferencesKey("monitor_refresh_interval_sec")
        val USE_DARK_THEME = booleanPreferencesKey("use_dark_theme")
    }

    val preferencesFlow: Flow<AppPreferences> = context.etherLinkDataStore.data.map { prefs ->
        AppPreferences(
            preferEthernetForAppOps = prefs[Keys.PREFER_ETHERNET] ?: true,
            diagnosticDomain = prefs[Keys.DIAGNOSTIC_DOMAIN] ?: "cloudflare.com",
            speedTestServerId = prefs[Keys.SPEED_TEST_SERVER_ID] ?: "cloudflare",
            customDownloadUrl = prefs[Keys.CUSTOM_DOWNLOAD_URL] ?: "",
            customUploadUrl = prefs[Keys.CUSTOM_UPLOAD_URL] ?: "",
            continuousMonitoringEnabled = prefs[Keys.CONTINUOUS_MONITORING] ?: false,
            disconnectAlertsEnabled = prefs[Keys.DISCONNECT_ALERTS] ?: true,
            monitorRefreshIntervalSec = (prefs[Keys.MONITOR_REFRESH_SEC] ?: 2).coerceIn(1, 10),
            useDarkTheme = prefs[Keys.USE_DARK_THEME] ?: true
        )
    }

    suspend fun setPreferEthernet(enabled: Boolean) {
        context.etherLinkDataStore.edit { it[Keys.PREFER_ETHERNET] = enabled }
    }

    suspend fun setDiagnosticDomain(domain: String) {
        context.etherLinkDataStore.edit { it[Keys.DIAGNOSTIC_DOMAIN] = domain.trim().ifBlank { "cloudflare.com" } }
    }

    suspend fun setSpeedTestServerId(serverId: String) {
        context.etherLinkDataStore.edit { it[Keys.SPEED_TEST_SERVER_ID] = serverId }
    }

    suspend fun setCustomSpeedTestUrls(downloadUrl: String, uploadUrl: String) {
        context.etherLinkDataStore.edit {
            it[Keys.CUSTOM_DOWNLOAD_URL] = downloadUrl.trim()
            it[Keys.CUSTOM_UPLOAD_URL] = uploadUrl.trim()
        }
    }

    suspend fun setContinuousMonitoring(enabled: Boolean) {
        context.etherLinkDataStore.edit { it[Keys.CONTINUOUS_MONITORING] = enabled }
    }

    suspend fun setDisconnectAlerts(enabled: Boolean) {
        context.etherLinkDataStore.edit { it[Keys.DISCONNECT_ALERTS] = enabled }
    }

    suspend fun setMonitorRefreshInterval(seconds: Int) {
        context.etherLinkDataStore.edit { it[Keys.MONITOR_REFRESH_SEC] = seconds.coerceIn(1, 10) }
    }

    suspend fun setUseDarkTheme(enabled: Boolean) {
        context.etherLinkDataStore.edit { it[Keys.USE_DARK_THEME] = enabled }
    }
}
