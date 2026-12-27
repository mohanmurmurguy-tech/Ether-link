package com.example.domain.model

enum class TrafficScope(val label: String, val detail: String) {
    DEVICE_WIDE(
        "Device-wide",
        "Total across all active interfaces (Ethernet, Wi-Fi, Cellular)"
    ),
    APP_SPECIFIC(
        "App-specific",
        "Data transferred solely by EtherLink UID"
    ),
    INTERFACE_SPECIFIC(
        "Interface-specific",
        "Measured on the active Ethernet network interface"
    )
}

data class TrafficSample(
    val timestampMs: Long,
    val downloadBytesPerSec: Long,
    val uploadBytesPerSec: Long
)

data class NetworkMetrics(
    val scope: TrafficScope = TrafficScope.DEVICE_WIDE,
    val downloadBytesPerSec: Long = 0L,
    val uploadBytesPerSec: Long = 0L,
    val totalReceivedBytes: Long = 0L,
    val totalTransmittedBytes: Long = 0L,
    val sessionReceivedBytes: Long = 0L,
    val sessionTransmittedBytes: Long = 0L,
    val appReceivedBytes: Long = 0L,
    val appTransmittedBytes: Long = 0L,
    val uptimeMs: Long = 0L,
    val connectionStateLabel: String = "Disconnected",
    val activeTransportLabel: String = "None",
    val networkChangeCount: Int = 0,
    val samples: List<TrafficSample> = emptyList(),
    val isSupported: Boolean = true,
    val statusNote: String? = null
)
