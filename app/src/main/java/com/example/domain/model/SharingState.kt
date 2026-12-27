package com.example.domain.model

enum class SharingSupportLevel(val label: String) {
    SUPPORTED_GUIDED("Supported (System Settings)"),
    UPSTREAM_MISSING("Ethernet Upstream Required"),
    UNVERIFIED("Needs Second-Device Verification"),
    VERIFIED("Verified"),
    RESTRICTED_OR_UNSUPPORTED("Restricted / Unsupported")
}

data class SharingChecklistStep(
    val stepNumber: Int,
    val title: String,
    val description: String,
    val isCompleted: Boolean,
    val isActionable: Boolean = false
)

data class SharingState(
    val supportLevel: SharingSupportLevel = SharingSupportLevel.UPSTREAM_MISSING,
    val isEthernetUpstreamReady: Boolean = false,
    val isWifiHardwareAvailable: Boolean = false,
    val androidApiLevel: Int = 0,
    val deviceManufacturer: String = "",
    val deviceModel: String = "",
    val directControlAvailable: Boolean = false,
    val tetheringStatusMessage: String = "",
    val connectedClientsInfo: String = "Not accessible to non-root apps on modern Android",
    val userConfirmedHotspotEnabled: Boolean = false,
    val userConfirmedClientConnected: Boolean = false,
    val userConfirmedClientInternetVerified: Boolean = false,
    val userReportedSharingUnsupported: Boolean = false,
    val ethernetInterfaceName: String? = null,
    val ethernetIpv4: String? = null,
    val sharingDiagnostics: List<String> = emptyList(),
    val steps: List<SharingChecklistStep> = emptyList()
)
