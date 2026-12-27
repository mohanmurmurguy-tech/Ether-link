package com.example.domain.model

enum class SpeedTestPhase(val label: String) {
    IDLE("Ready"),
    LATENCY("Measuring latency & jitter…"),
    DOWNLOAD("Testing download…"),
    UPLOAD("Testing upload…"),
    COMPLETED("Completed"),
    CANCELLED("Cancelled"),
    FAILED("Failed")
}

data class SpeedTestServer(
    val id: String,
    val name: String,
    val pingUrl: String,
    val downloadUrl: String,
    val uploadUrl: String,
    val supportsUpload: Boolean,
    val description: String
)

data class SpeedTestResult(
    val id: Long = 0L,
    val timestampMs: Long = System.currentTimeMillis(),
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
    val errorMessage: String? = null
)

data class SpeedTestProgress(
    val phase: SpeedTestPhase = SpeedTestPhase.IDLE,
    val progressFraction: Float = 0f,
    val currentDownloadMbps: Double? = null,
    val currentUploadMbps: Double? = null,
    val currentLatencyMs: Double? = null,
    val currentJitterMs: Double? = null,
    val liveThroughputSeries: List<Float> = emptyList(),
    val activeServerName: String = "",
    val activeTransport: String = "Default",
    val result: SpeedTestResult? = null,
    val errorMessage: String? = null
)
