package com.example.domain.model

data class ConnectionHistoryEntry(
    val id: Long,
    val timestampMs: Long,
    val eventType: String,
    val status: String,
    val interfaceName: String?,
    val ipv4Address: String?,
    val gatewayAddress: String?,
    val detail: String
)

data class DiagnosticHistoryEntry(
    val id: Long,
    val timestampMs: Long,
    val transportUsed: String,
    val boundToEthernet: Boolean,
    val targetDomain: String,
    val overallStatus: String,
    val dnsLatencyMs: Double?,
    val gatewayStatus: String,
    val httpStatus: String,
    val summary: String
)

data class TrafficHistoryEntry(
    val id: Long,
    val timestampMs: Long,
    val scope: String,
    val interfaceName: String?,
    val downloadBytesPerSec: Long,
    val uploadBytesPerSec: Long,
    val totalRxBytes: Long,
    val totalTxBytes: Long
)

data class AppPreferences(
    val preferEthernetForAppOps: Boolean = true,
    val diagnosticDomain: String = "cloudflare.com",
    val speedTestServerId: String = "cloudflare",
    val customDownloadUrl: String = "",
    val customUploadUrl: String = "",
    val continuousMonitoringEnabled: Boolean = false,
    val disconnectAlertsEnabled: Boolean = true,
    val monitorRefreshIntervalSec: Int = 2,
    val useDarkTheme: Boolean = true
)
