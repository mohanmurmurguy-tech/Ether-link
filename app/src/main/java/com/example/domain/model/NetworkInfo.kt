package com.example.domain.model

enum class TransportType(val displayName: String) {
    ETHERNET("Ethernet"),
    WIFI("Wi-Fi"),
    CELLULAR("Mobile Data"),
    VPN("VPN"),
    BLUETOOTH("Bluetooth"),
    OTHER("Other"),
    NONE("None")
}

data class NetworkInfo(
    val id: Long,
    val transport: TransportType,
    val isDefault: Boolean,
    val hasInternetCapability: Boolean,
    val isValidated: Boolean,
    val isNotMetered: Boolean,
    val isNotVpn: Boolean,
    val interfaceName: String?,
    val ipv4Addresses: List<String>,
    val ipv6Addresses: List<String>,
    val dnsServers: List<String>,
    val gateway: String?,
    val mtu: Int?,
    val downstreamKbps: Int?,
    val upstreamKbps: Int?,
    val capabilitiesSummary: List<String>
)

data class NetworkOverview(
    val defaultNetwork: NetworkInfo? = null,
    val availableNetworks: List<NetworkInfo> = emptyList(),
    val preferEthernetForAppOperations: Boolean = true,
    val isEthernetBoundActive: Boolean = false,
    val lastCheckedMs: Long = System.currentTimeMillis()
) {
    val ethernetNetwork: NetworkInfo?
        get() = availableNetworks.firstOrNull { it.transport == TransportType.ETHERNET }
    val wifiNetwork: NetworkInfo?
        get() = availableNetworks.firstOrNull { it.transport == TransportType.WIFI }
    val cellularNetwork: NetworkInfo?
        get() = availableNetworks.firstOrNull { it.transport == TransportType.CELLULAR }
}
