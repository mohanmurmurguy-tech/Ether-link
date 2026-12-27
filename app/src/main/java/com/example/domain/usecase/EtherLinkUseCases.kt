package com.example.domain.usecase

import com.example.domain.model.DiagnosticReport
import com.example.domain.model.EthernetState
import com.example.domain.model.NetworkInfo
import com.example.domain.model.NetworkMetrics
import com.example.domain.model.NetworkOverview
import com.example.domain.model.SharingState
import com.example.domain.model.SpeedTestProgress
import com.example.domain.model.SpeedTestResult
import com.example.domain.model.SpeedTestServer
import com.example.domain.repository.DiagnosticsRepository
import com.example.domain.repository.EthernetRepository
import com.example.domain.repository.HistoryRepository
import com.example.domain.repository.NetworkRepository
import com.example.domain.repository.SharingRepository
import com.example.domain.repository.SpeedTestRepository
import com.example.domain.repository.TrafficRepository
import kotlinx.coroutines.flow.StateFlow

class ObserveEthernetConnection(private val repository: EthernetRepository) {
    operator fun invoke(): StateFlow<EthernetState> = repository.ethernetState
}

class GetNetworkInformation(private val repository: NetworkRepository) {
    operator fun invoke(): StateFlow<NetworkOverview> = repository.networkOverview
}

class GetDefaultNetwork(private val repository: NetworkRepository) {
    operator fun invoke(): NetworkInfo? = repository.getDefaultNetworkInfo()
}

class RunSpeedTest(
    private val speedTestRepository: SpeedTestRepository,
    private val historyRepository: HistoryRepository
) {
    val progress: StateFlow<SpeedTestProgress> = speedTestRepository.progress

    suspend operator fun invoke(
        server: SpeedTestServer,
        preferEthernet: Boolean,
        customDownloadUrl: String = "",
        customUploadUrl: String = ""
    ): SpeedTestResult {
        val result = speedTestRepository.runSpeedTest(
            server = server,
            preferEthernet = preferEthernet,
            customDownloadUrl = customDownloadUrl,
            customUploadUrl = customUploadUrl
        )
        historyRepository.saveSpeedTest(result)
        return result
    }

    fun cancel() = speedTestRepository.cancelSpeedTest()
}

class RunDiagnostics(
    private val diagnosticsRepository: DiagnosticsRepository,
    private val historyRepository: HistoryRepository
) {
    suspend operator fun invoke(
        targetDomain: String,
        preferEthernet: Boolean
    ): DiagnosticReport {
        val report = diagnosticsRepository.runDiagnostics(targetDomain, preferEthernet)
        historyRepository.saveDiagnostic(report)
        return report
    }
}

class GetTrafficStatistics(private val repository: TrafficRepository) {
    operator fun invoke(): StateFlow<NetworkMetrics> = repository.metrics
}

class CheckTetheringSupport(private val repository: SharingRepository) {
    operator fun invoke(): StateFlow<SharingState> = repository.sharingState
    fun refresh() = repository.refreshCapabilities()
}
