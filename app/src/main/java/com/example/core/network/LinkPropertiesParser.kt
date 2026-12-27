package com.example.core.network

import android.net.LinkProperties
import android.net.NetworkCapabilities
import android.os.Build
import com.example.domain.model.EthernetLinkStatus
import com.example.domain.model.EthernetRouteInfo
import com.example.domain.model.TransportType
import java.net.Inet4Address
import java.net.Inet6Address

data class ParsedLinkDetails(
    val interfaceName: String?,
    val ipv4Addresses: List<String>,
    val ipv6Addresses: List<String>,
    val gatewayAddress: String?,
    val dnsServers: List<String>,
    val routes: List<EthernetRouteInfo>,
    val mtu: Int?
)

object LinkPropertiesParser {

    fun parse(linkProperties: LinkProperties?): ParsedLinkDetails {
        if (linkProperties == null) {
            return ParsedLinkDetails(
                interfaceName = null,
                ipv4Addresses = emptyList(),
                ipv6Addresses = emptyList(),
                gatewayAddress = null,
                dnsServers = emptyList(),
                routes = emptyList(),
                mtu = null
            )
        }

        val ipv4 = mutableListOf<String>()
        val ipv6 = mutableListOf<String>()
        for (linkAddress in linkProperties.linkAddresses) {
            val addr = linkAddress.address ?: continue
            val host = addr.hostAddress ?: continue
            when (addr) {
                is Inet4Address -> ipv4.add("$host/${linkAddress.prefixLength}")
                is Inet6Address -> {
                    val clean = host.substringBefore('%')
                    ipv6.add("$clean/${linkAddress.prefixLength}")
                }
            }
        }

        val routes = linkProperties.routes.mapNotNull { route ->
            val dest = route.destination?.toString() ?: return@mapNotNull null
            val gw = route.gateway?.hostAddress?.takeIf {
                it.isNotBlank() && it != "0.0.0.0" && it != "::"
            }
            EthernetRouteInfo(
                destination = dest,
                gateway = gw,
                isDefaultRoute = route.isDefaultRoute
            )
        }

        val defaultGateway = routes
            .firstOrNull { it.isDefaultRoute && !it.gateway.isNullOrBlank() }
            ?.gateway
            ?: routes.firstOrNull { !it.gateway.isNullOrBlank() }?.gateway

        val dnsServers = linkProperties.dnsServers.mapNotNull { addr ->
            addr.hostAddress?.substringBefore('%')?.takeIf { it.isNotBlank() }
        }.distinct()

        val mtu = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            linkProperties.mtu.takeIf { it > 0 }
        } else {
            null
        }

        return ParsedLinkDetails(
            interfaceName = linkProperties.interfaceName,
            ipv4Addresses = ipv4.distinct(),
            ipv6Addresses = ipv6.distinct(),
            gatewayAddress = defaultGateway,
            dnsServers = dnsServers,
            routes = routes,
            mtu = mtu
        )
    }

    fun resolveEthernetStatus(
        isAvailable: Boolean,
        hasInternetCapability: Boolean,
        isValidated: Boolean
    ): EthernetLinkStatus {
        return when {
            !isAvailable -> EthernetLinkStatus.DISCONNECTED
            !hasInternetCapability -> EthernetLinkStatus.LINK_NO_INTERNET
            !isValidated -> EthernetLinkStatus.CONNECTED_UNVALIDATED
            else -> EthernetLinkStatus.CONNECTED_VALIDATED
        }
    }

    fun resolveTransportType(capabilities: NetworkCapabilities?): TransportType {
        if (capabilities == null) return TransportType.NONE
        return when {
            capabilities.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) -> TransportType.ETHERNET
            capabilities.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) -> TransportType.WIFI
            capabilities.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) -> TransportType.CELLULAR
            capabilities.hasTransport(NetworkCapabilities.TRANSPORT_VPN) -> TransportType.VPN
            capabilities.hasTransport(NetworkCapabilities.TRANSPORT_BLUETOOTH) -> TransportType.BLUETOOTH
            else -> TransportType.OTHER
        }
    }

    fun summarizeCapabilities(capabilities: NetworkCapabilities?): List<String> {
        if (capabilities == null) return emptyList()
        return buildList {
            if (capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)) add("INTERNET")
            if (capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)) add("VALIDATED")
            if (capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_NOT_METERED)) add("UNMETERED")
            if (capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_NOT_VPN)) add("NOT_VPN")
            if (capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_NOT_RESTRICTED)) add("UNRESTRICTED")
            if (capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_TRUSTED)) add("TRUSTED")
            if (capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_CAPTIVE_PORTAL)) add("CAPTIVE_PORTAL")
        }
    }

    fun stripPrefixLength(cidr: String?): String? {
        if (cidr.isNullOrBlank()) return null
        return cidr.substringBefore('/').trim().takeIf { it.isNotEmpty() }
    }
}
