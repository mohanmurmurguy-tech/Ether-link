package com.example.data.history

import com.example.core.database.EtherLinkDao
import com.example.core.database.EthernetConnectionEntity
import com.example.core.database.NetworkDiagnosticEntity
import com.example.core.database.SpeedTestEntity
import com.example.core.database.TrafficHistoryEntity
import com.example.domain.model.ConnectionHistoryEntry
import com.example.domain.model.DiagnosticCategory
import com.example.domain.model.DiagnosticHistoryEntry
import com.example.domain.model.DiagnosticReport
import com.example.domain.model.SpeedTestResult
import com.example.domain.model.TrafficHistoryEntry
import com.example.domain.repository.HistoryRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class HistoryRepositoryImpl(
    private val dao: EtherLinkDao
) : HistoryRepository {

    override val connectionHistory: Flow<List<ConnectionHistoryEntry>> =
        dao.observeConnectionHistory().map { list ->
            list.map {
                ConnectionHistoryEntry(
                    id = it.id,
                    timestampMs = it.timestampMs,
                    eventType = it.eventType,
                    status = it.status,
                    interfaceName = it.interfaceName,
                    ipv4Address = it.ipv4Address,
                    gatewayAddress = it.gatewayAddress,
                    detail = it.detail
                )
            }
        }

    override val speedTestHistory: Flow<List<SpeedTestResult>> =
        dao.observeSpeedTests().map { list ->
            list.map {
                SpeedTestResult(
                    id = it.id,
                    timestampMs = it.timestampMs,
                    transportUsed = it.transportUsed,
                    boundToEthernet = it.boundToEthernet,
                    serverName = it.serverName,
                    downloadMbps = it.downloadMbps,
                    uploadMbps = it.uploadMbps,
                    latencyMs = it.latencyMs,
                    jitterMs = it.jitterMs,
                    packetLossPercent = it.packetLossPercent,
                    durationMs = it.durationMs,
                    bytesDownloaded = it.bytesDownloaded,
                    bytesUploaded = it.bytesUploaded,
                    status = it.status,
                    errorMessage = it.errorMessage
                )
            }
        }

    override val diagnosticHistory: Flow<List<DiagnosticHistoryEntry>> =
        dao.observeDiagnostics().map { list ->
            list.map {
                DiagnosticHistoryEntry(
                    id = it.id,
                    timestampMs = it.timestampMs,
                    transportUsed = it.transportUsed,
                    boundToEthernet = it.boundToEthernet,
                    targetDomain = it.targetDomain,
                    overallStatus = it.overallStatus,
                    dnsLatencyMs = it.dnsLatencyMs,
                    gatewayStatus = it.gatewayStatus,
                    httpStatus = it.httpStatus,
                    summary = it.summary
                )
            }
        }

    override val trafficHistory: Flow<List<TrafficHistoryEntry>> =
        dao.observeTrafficHistory().map { list ->
            list.map {
                TrafficHistoryEntry(
                    id = it.id,
                    timestampMs = it.timestampMs,
                    scope = it.scope,
                    interfaceName = it.interfaceName,
                    downloadBytesPerSec = it.downloadBytesPerSec,
                    uploadBytesPerSec = it.uploadBytesPerSec,
                    totalRxBytes = it.totalRxBytes,
                    totalTxBytes = it.totalTxBytes
                )
            }
        }

    override suspend fun recordConnectionEvent(
        eventType: String,
        status: String,
        interfaceName: String?,
        ipv4: String?,
        gateway: String?,
        detail: String
    ) {
        dao.insertConnectionEvent(
            EthernetConnectionEntity(
                timestampMs = System.currentTimeMillis(),
                eventType = eventType,
                status = status,
                interfaceName = interfaceName,
                ipv4Address = ipv4,
                gatewayAddress = gateway,
                detail = detail
            )
        )
    }

    override suspend fun saveSpeedTest(result: SpeedTestResult) {
        dao.insertSpeedTest(
            SpeedTestEntity(
                timestampMs = result.timestampMs,
                transportUsed = result.transportUsed,
                boundToEthernet = result.boundToEthernet,
                serverName = result.serverName,
                downloadMbps = result.downloadMbps,
                uploadMbps = result.uploadMbps,
                latencyMs = result.latencyMs,
                jitterMs = result.jitterMs,
                packetLossPercent = result.packetLossPercent,
                durationMs = result.durationMs,
                bytesDownloaded = result.bytesDownloaded,
                bytesUploaded = result.bytesUploaded,
                status = result.status,
                errorMessage = result.errorMessage
            )
        )
    }

    override suspend fun saveDiagnostic(report: DiagnosticReport) {
        val dnsItem = report.items.firstOrNull { it.category == DiagnosticCategory.DNS }
        val dnsMs = dnsItem?.metricValue?.replace("ms", "")?.trim()?.toDoubleOrNull()
        val gwStatus = report.items.firstOrNull { it.category == DiagnosticCategory.GATEWAY }?.status?.name ?: "SKIPPED"
        val httpStatus = report.items.lastOrNull { it.category == DiagnosticCategory.INTERNET }?.status?.name ?: "SKIPPED"
        dao.insertDiagnostic(
            NetworkDiagnosticEntity(
                timestampMs = report.timestampMs,
                transportUsed = report.transportUsed,
                boundToEthernet = report.boundToEthernet,
                targetDomain = report.targetDomain,
                overallStatus = report.overallStatus.name,
                dnsLatencyMs = dnsMs,
                gatewayStatus = gwStatus,
                httpStatus = httpStatus,
                summary = report.summary
            )
        )
    }

    override suspend fun saveTrafficSample(
        scope: String,
        interfaceName: String?,
        downBps: Long,
        upBps: Long,
        totalRx: Long,
        totalTx: Long
    ) {
        dao.insertTrafficHistory(
            TrafficHistoryEntity(
                timestampMs = System.currentTimeMillis(),
                scope = scope,
                interfaceName = interfaceName,
                downloadBytesPerSec = downBps,
                uploadBytesPerSec = upBps,
                totalRxBytes = totalRx,
                totalTxBytes = totalTx
            )
        )
    }

    override suspend fun clearAllHistory() {
        dao.clearConnectionHistory()
        dao.clearSpeedTests()
        dao.clearDiagnostics()
        dao.clearTrafficHistory()
    }
}
