package com.example.domain.repository

import com.example.domain.model.DiagnosticReport
import com.example.domain.model.NetworkMetrics
import com.example.domain.model.SpeedTestProgress
import com.example.domain.model.SpeedTestResult
import com.example.domain.model.SpeedTestServer
import com.example.domain.model.TrafficScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow

interface SpeedTestRepository {
    val progress: StateFlow<SpeedTestProgress>
    val servers: List<SpeedTestServer>
    suspend fun runSpeedTest(
        server: SpeedTestServer,
        preferEthernet: Boolean,
        customDownloadUrl: String = "",
        customUploadUrl: String = ""
    ): SpeedTestResult
    fun cancelSpeedTest()
}

interface DiagnosticsRepository {
    suspend fun runDiagnostics(
        targetDomain: String,
        preferEthernet: Boolean
    ): DiagnosticReport
}

interface TrafficRepository {
    val metrics: StateFlow<NetworkMetrics>
    fun setScope(scope: TrafficScope)
    fun setRefreshIntervalSec(seconds: Int)
    fun sampleNow()
    fun resetSessionCounters()
}

interface HistoryRepository {
    val connectionHistory: Flow<List<com.example.domain.model.ConnectionHistoryEntry>>
    val speedTestHistory: Flow<List<SpeedTestResult>>
    val diagnosticHistory: Flow<List<com.example.domain.model.DiagnosticHistoryEntry>>
    val trafficHistory: Flow<List<com.example.domain.model.TrafficHistoryEntry>>
    suspend fun recordConnectionEvent(
        eventType: String,
        status: String,
        interfaceName: String?,
        ipv4: String?,
        gateway: String?,
        detail: String
    )
    suspend fun saveSpeedTest(result: SpeedTestResult)
    suspend fun saveDiagnostic(report: DiagnosticReport)
    suspend fun saveTrafficSample(
        scope: String,
        interfaceName: String?,
        downBps: Long,
        upBps: Long,
        totalRx: Long,
        totalTx: Long
    )
    suspend fun clearAllHistory()
}
