package com.example.domain.model

enum class DiagnosticStatus {
    PASS,
    WARN,
    FAIL,
    SKIPPED
}

enum class DiagnosticCategory(val label: String) {
    ADAPTER("Adapter & Link"),
    IP_CONFIG("IP & Gateway"),
    DNS("DNS Resolution"),
    GATEWAY("Gateway Reachability"),
    INTERNET("HTTP / HTTPS"),
    LATENCY("Latency & Jitter")
}

data class DiagnosticItem(
    val category: DiagnosticCategory,
    val title: String,
    val status: DiagnosticStatus,
    val detail: String,
    val metricValue: String? = null,
    val troubleshootingHint: String? = null
)

data class DiagnosticReport(
    val timestampMs: Long = System.currentTimeMillis(),
    val transportUsed: String,
    val boundToEthernet: Boolean,
    val targetDomain: String,
    val items: List<DiagnosticItem>,
    val overallStatus: DiagnosticStatus,
    val summary: String,
    val durationMs: Long
)
