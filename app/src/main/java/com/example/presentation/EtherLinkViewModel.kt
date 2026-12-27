package com.example.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.di.AppModule
import com.example.domain.model.AppPreferences
import com.example.domain.model.ConnectionHistoryEntry
import com.example.domain.model.DiagnosticHistoryEntry
import com.example.domain.model.DiagnosticReport
import com.example.domain.model.EthernetLinkStatus
import com.example.domain.model.EthernetState
import com.example.domain.model.NetworkMetrics
import com.example.domain.model.NetworkOverview
import com.example.domain.model.SharingState
import com.example.domain.model.SpeedTestProgress
import com.example.domain.model.SpeedTestResult
import com.example.domain.model.SpeedTestServer
import com.example.domain.model.TrafficHistoryEntry
import com.example.domain.model.TrafficScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.distinctUntilChangedBy
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

class EtherLinkViewModel(
    private val appModule: AppModule
) : ViewModel() {

    val ethernetState: StateFlow<EthernetState> = appModule.observeEthernetConnection()
    val networkOverview: StateFlow<NetworkOverview> = appModule.getNetworkInformation()
    val sharingState: StateFlow<SharingState> = appModule.checkTetheringSupport()
    val speedTestProgress: StateFlow<SpeedTestProgress> = appModule.runSpeedTest.progress
    val trafficMetrics: StateFlow<NetworkMetrics> = appModule.getTrafficStatistics()
    val speedTestServers: List<SpeedTestServer> = appModule.speedTestRepository.servers

    val preferences: StateFlow<AppPreferences> = appModule.preferences.preferencesFlow
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = AppPreferences()
        )

    val connectionHistory: StateFlow<List<ConnectionHistoryEntry>> =
        appModule.historyRepository.connectionHistory
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val speedTestHistory: StateFlow<List<SpeedTestResult>> =
        appModule.historyRepository.speedTestHistory
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val diagnosticHistory: StateFlow<List<DiagnosticHistoryEntry>> =
        appModule.historyRepository.diagnosticHistory
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val trafficHistory: StateFlow<List<TrafficHistoryEntry>> =
        appModule.historyRepository.trafficHistory
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    private val _lastDiagnosticReport = MutableStateFlow<DiagnosticReport?>(null)
    val lastDiagnosticReport: StateFlow<DiagnosticReport?> = _lastDiagnosticReport.asStateFlow()

    private val _isRunningDiagnostics = MutableStateFlow(false)
    val isRunningDiagnostics: StateFlow<Boolean> = _isRunningDiagnostics.asStateFlow()

    private val _selectedServerId = MutableStateFlow("cloudflare")
    val selectedServerId: StateFlow<String> = _selectedServerId.asStateFlow()

    private var speedTestJob: Job? = null
    private var monitorJob: Job? = null
    private var lastRecordedEthernetStatus: EthernetLinkStatus? = null
    private var trafficPersistCounter = 0

    init {
        appModule.ethernetRepository.startObserving()
        appModule.networkRepository.startObserving()

        // Keep sharing capabilities synced whenever Ethernet state changes
        viewModelScope.launch {
            ethernetState
                .distinctUntilChangedBy { "${it.status}-${it.interfaceName}-${it.primaryIpv4}" }
                .collect { state ->
                    appModule.checkTetheringSupport.refresh()
                    if (lastRecordedEthernetStatus != null && lastRecordedEthernetStatus != state.status) {
                        val eventType = when (state.status) {
                            EthernetLinkStatus.CONNECTED_VALIDATED -> "VALIDATED"
                            EthernetLinkStatus.CONNECTED_UNVALIDATED -> "CONNECTED"
                            EthernetLinkStatus.LINK_NO_INTERNET -> "LINK_ONLY"
                            EthernetLinkStatus.DISCONNECTED -> "DISCONNECTED"
                        }
                        appModule.historyRepository.recordConnectionEvent(
                            eventType = eventType,
                            status = state.status.name,
                            interfaceName = state.interfaceName,
                            ipv4 = state.primaryIpv4,
                            gateway = state.gatewayAddress,
                            detail = state.errorSummary ?: "State changed from ${lastRecordedEthernetStatus?.name}"
                        )
                    }
                    lastRecordedEthernetStatus = state.status
                }
        }

        // Sync selected speed test server with persisted preference
        viewModelScope.launch {
            preferences.collect { prefs ->
                _selectedServerId.value = prefs.speedTestServerId
                appModule.trafficRepository.setRefreshIntervalSec(prefs.monitorRefreshIntervalSec)
            }
        }

        startTrafficSamplingLoop()
    }

    private fun startTrafficSamplingLoop() {
        monitorJob?.cancel()
        monitorJob = viewModelScope.launch {
            while (isActive) {
                appModule.trafficRepository.sampleNow()
                trafficPersistCounter++
                if (trafficPersistCounter >= 10) {
                    trafficPersistCounter = 0
                    val m = trafficMetrics.value
                    if (m.isSupported && (m.downloadBytesPerSec > 0L || m.uploadBytesPerSec > 0L)) {
                        runCatching {
                            appModule.historyRepository.saveTrafficSample(
                                scope = m.scope.label,
                                interfaceName = ethernetState.value.interfaceName,
                                downBps = m.downloadBytesPerSec,
                                upBps = m.uploadBytesPerSec,
                                totalRx = m.totalReceivedBytes,
                                totalTx = m.totalTransmittedBytes
                            )
                        }
                    }
                }
                val intervalMs = (preferences.value.monitorRefreshIntervalSec.coerceIn(1, 10)) * 1000L
                delay(intervalMs)
            }
        }
    }

    fun refreshAllNetworkState() {
        appModule.ethernetRepository.refreshSnapshot()
        appModule.networkRepository.refreshNetworks()
        appModule.checkTetheringSupport.refresh()
        appModule.trafficRepository.sampleNow()
    }

    fun selectSpeedTestServer(serverId: String) {
        _selectedServerId.value = serverId
        viewModelScope.launch { appModule.preferences.setSpeedTestServerId(serverId) }
    }

    fun runSpeedTest() {
        if (speedTestJob?.isActive == true) return
        val prefs = preferences.value
        val server = speedTestServers.firstOrNull { it.id == _selectedServerId.value }
            ?: speedTestServers.first()
        speedTestJob = viewModelScope.launch {
            appModule.runSpeedTest(
                server = server,
                preferEthernet = prefs.preferEthernetForAppOps,
                customDownloadUrl = prefs.customDownloadUrl,
                customUploadUrl = prefs.customUploadUrl
            )
        }
    }

    fun cancelSpeedTest() {
        appModule.runSpeedTest.cancel()
        speedTestJob?.cancel()
        speedTestJob = null
    }

    fun runDiagnostics(domainOverride: String? = null) {
        if (_isRunningDiagnostics.value) return
        val prefs = preferences.value
        val target = domainOverride?.trim()?.takeIf { it.isNotEmpty() } ?: prefs.diagnosticDomain
        _isRunningDiagnostics.value = true
        viewModelScope.launch {
            try {
                if (domainOverride != null && target != prefs.diagnosticDomain) {
                    appModule.preferences.setDiagnosticDomain(target)
                }
                val report = appModule.runDiagnostics(
                    targetDomain = target,
                    preferEthernet = prefs.preferEthernetForAppOps
                )
                _lastDiagnosticReport.value = report
            } finally {
                _isRunningDiagnostics.value = false
            }
        }
    }

    fun setTrafficScope(scope: TrafficScope) {
        appModule.trafficRepository.setScope(scope)
    }

    fun resetTrafficSession() {
        appModule.trafficRepository.resetSessionCounters()
    }

    // Sharing workflow actions
    fun confirmHotspotEnabled(confirmed: Boolean) =
        appModule.sharingRepository.setHotspotEnabledConfirmed(confirmed)

    fun confirmClientConnected(confirmed: Boolean) =
        appModule.sharingRepository.setClientConnectedConfirmed(confirmed)

    fun confirmClientInternetVerified(verified: Boolean) =
        appModule.sharingRepository.setClientInternetVerified(verified)

    fun reportSharingUnsupported(unsupported: Boolean) =
        appModule.sharingRepository.setUserReportedUnsupported(unsupported)

    fun resetSharingWorkflow() =
        appModule.sharingRepository.resetVerificationWorkflow()

    // Preferences actions
    fun setPreferEthernet(enabled: Boolean) {
        viewModelScope.launch { appModule.preferences.setPreferEthernet(enabled) }
    }

    fun setDiagnosticDomain(domain: String) {
        viewModelScope.launch { appModule.preferences.setDiagnosticDomain(domain) }
    }

    fun setCustomSpeedTestUrls(downloadUrl: String, uploadUrl: String) {
        viewModelScope.launch { appModule.preferences.setCustomSpeedTestUrls(downloadUrl, uploadUrl) }
    }

    fun setContinuousMonitoring(enabled: Boolean) {
        viewModelScope.launch { appModule.preferences.setContinuousMonitoring(enabled) }
    }

    fun setDisconnectAlerts(enabled: Boolean) {
        viewModelScope.launch { appModule.preferences.setDisconnectAlerts(enabled) }
    }

    fun setMonitorRefreshInterval(seconds: Int) {
        viewModelScope.launch {
            appModule.preferences.setMonitorRefreshInterval(seconds)
            appModule.trafficRepository.setRefreshIntervalSec(seconds)
        }
    }

    fun setUseDarkTheme(enabled: Boolean) {
        viewModelScope.launch { appModule.preferences.setUseDarkTheme(enabled) }
    }

    fun clearAllHistory() {
        viewModelScope.launch { appModule.historyRepository.clearAllHistory() }
    }

    override fun onCleared() {
        monitorJob?.cancel()
        speedTestJob?.cancel()
        appModule.ethernetRepository.stopObserving()
        appModule.networkRepository.stopObserving()
        super.onCleared()
    }

    class Factory(private val appModule: AppModule) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return EtherLinkViewModel(appModule) as T
        }
    }
}
