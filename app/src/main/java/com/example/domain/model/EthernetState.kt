package com.example.domain.model

enum class EthernetLinkStatus {
    DISCONNECTED,
    LINK_NO_INTERNET,
    CONNECTED_UNVALIDATED,
    CONNECTED_VALIDATED
}

data class EthernetRouteInfo(
    val destination: String,
    val gateway: String?,
    val isDefaultRoute: Boolean
)

data class EthernetState(
    val status: EthernetLinkStatus = EthernetLinkStatus.DISCONNECTED,
    val isAvailable: Boolean = false,
    val hasInternetCapability: Boolean = false,
    val isValidated: Boolean = false,
    val isNotMetered: Boolean = false,
    val isSuspended: Boolean = false,
    val interfaceName: String? = null,
    val ipv4Addresses: List<String> = emptyList(),
    val ipv6Addresses: List<String> = emptyList(),
    val gatewayAddress: String? = null,
    val dnsServers: List<String> = emptyList(),
    val routes: List<EthernetRouteInfo> = emptyList(),
    val mtu: Int? = null,
    val linkDownstreamBandwidthKbps: Int? = null,
    val linkUpstreamBandwidthKbps: Int? = null,
    val connectedSinceMs: Long? = null,
    val lastUpdatedMs: Long = System.currentTimeMillis(),
    val networkHandle: Long? = null,
    val errorSummary: String? = null,
    val troubleshootingHint: String? = null
) {
    val primaryIpv4: String? get() = ipv4Addresses.firstOrNull()
    val isInternetReady: Boolean get() = isAvailable && hasInternetCapability && isValidated
}
