package com.example.core.database

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "ethernet_connections")
data class EthernetConnectionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val timestampMs: Long,
    val eventType: String,
    val status: String,
    val interfaceName: String?,
    val ipv4Address: String?,
    val gatewayAddress: String?,
    val detail: String
)

@Entity(tableName = "speed_tests")
data class SpeedTestEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val timestampMs: Long,
    val transportUsed: String,
    val boundToEthernet: Boolean,
    val serverName: String,
    val downloadMbps: Double?,
    val uploadMbps: Double?,
    val latencyMs: Double?,
    val jitterMs: Double?,
    val packetLossPercent: Double?,
    val durationMs: Long,
    val bytesDownloaded: Long,
    val bytesUploaded: Long,
    val status: String,
    val errorMessage: String?
)

@Entity(tableName = "network_diagnostics")
data class NetworkDiagnosticEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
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

@Entity(tableName = "traffic_history")
data class TrafficHistoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val timestampMs: Long,
    val scope: String,
    val interfaceName: String?,
    val downloadBytesPerSec: Long,
    val uploadBytesPerSec: Long,
    val totalRxBytes: Long,
    val totalTxBytes: Long
)
