package com.example.data.network

import android.content.Context
import android.net.ConnectivityManager
import android.net.LinkProperties
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import com.example.core.network.LinkPropertiesParser
import com.example.domain.model.NetworkInfo
import com.example.domain.model.NetworkOverview
import com.example.domain.model.TransportType
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.concurrent.atomic.AtomicBoolean

class NetworkDataSource(context: Context) {

    private val connectivityManager =
        context.applicationContext.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager

    private val _networkOverview = MutableStateFlow(NetworkOverview())
    val networkOverview: StateFlow<NetworkOverview> = _networkOverview.asStateFlow()

    private val isDefaultRegistered = AtomicBoolean(false)
    private val isAllRegistered = AtomicBoolean(false)

    private val defaultCallback = object : ConnectivityManager.NetworkCallback() {
        override fun onAvailable(network: Network) = refreshNetworks()
        override fun onLost(network: Network) = refreshNetworks()
        override fun onCapabilitiesChanged(network: Network, networkCapabilities: NetworkCapabilities) = refreshNetworks()
        override fun onLinkPropertiesChanged(network: Network, linkProperties: LinkProperties) = refreshNetworks()
    }

    private val allNetworksCallback = object : ConnectivityManager.NetworkCallback() {
        override fun onAvailable(network: Network) = refreshNetworks()
        override fun onLost(network: Network) = refreshNetworks()
        override fun onCapabilitiesChanged(network: Network, networkCapabilities: NetworkCapabilities) = refreshNetworks()
        override fun onLinkPropertiesChanged(network: Network, linkProperties: LinkProperties) = refreshNetworks()
    }

    fun startObserving() {
        refreshNetworks()
        if (isDefaultRegistered.compareAndSet(false, true)) {
            runCatching { connectivityManager.registerDefaultNetworkCallback(defaultCallback) }
                .onFailure { isDefaultRegistered.set(false) }
        }
        if (isAllRegistered.compareAndSet(false, true)) {
            val request = NetworkRequest.Builder()
                .addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
                .build()
            runCatching { connectivityManager.registerNetworkCallback(request, allNetworksCallback) }
                .onFailure { isAllRegistered.set(false) }
        }
    }

    fun stopObserving() {
        if (isDefaultRegistered.compareAndSet(true, false)) {
            runCatching { connectivityManager.unregisterNetworkCallback(defaultCallback) }
        }
        if (isAllRegistered.compareAndSet(true, false)) {
            runCatching { connectivityManager.unregisterNetworkCallback(allNetworksCallback) }
        }
    }

    @Suppress("DEPRECATION")
    fun refreshNetworks() {
        val activeDefault = runCatching { connectivityManager.activeNetwork }.getOrNull()
        val all = runCatching { connectivityManager.allNetworks.toList() }.getOrDefault(emptyList())

        val infos = all.mapNotNull { network ->
            buildNetworkInfo(network, isDefault = (network == activeDefault))
        }.sortedWith(
            compareByDescending<NetworkInfo> { it.transport == TransportType.ETHERNET }
                .thenByDescending { it.isDefault }
                .thenByDescending { it.isValidated }
        )

        val defaultInfo = activeDefault?.let { buildNetworkInfo(it, isDefault = true) }
            ?: infos.firstOrNull { it.isDefault }

        _networkOverview.value = NetworkOverview(
            defaultNetwork = defaultInfo,
            availableNetworks = infos,
            lastCheckedMs = System.currentTimeMillis()
        )
    }

    fun getDefaultNetworkInfo(): NetworkInfo? {
        val active = runCatching { connectivityManager.activeNetwork }.getOrNull() ?: return null
        return buildNetworkInfo(active, isDefault = true)
    }

    @Suppress("DEPRECATION")
    fun findEthernetNetwork(): Network? {
        return runCatching {
            connectivityManager.allNetworks.firstOrNull { network ->
                val caps = connectivityManager.getNetworkCapabilities(network)
                caps?.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) == true
            }
        }.getOrNull()
    }

    fun getNetworkForOperation(preferEthernet: Boolean): Pair<Network?, String> {
        val eth = if (preferEthernet) findEthernetNetwork() else null
        if (eth != null) {
            return eth to "Ethernet (bound)"
        }
        val active = runCatching { connectivityManager.activeNetwork }.getOrNull()
        val caps = active?.let { runCatching { connectivityManager.getNetworkCapabilities(it) }.getOrNull() }
        val transport = LinkPropertiesParser.resolveTransportType(caps)
        return active to if (active != null) "${transport.displayName} (default)" else "None"
    }

    private fun buildNetworkInfo(network: Network, isDefault: Boolean): NetworkInfo? {
        val caps = runCatching { connectivityManager.getNetworkCapabilities(network) }.getOrNull() ?: return null
        val props = runCatching { connectivityManager.getLinkProperties(network) }.getOrNull()
        val parsed = LinkPropertiesParser.parse(props)
        val transport = LinkPropertiesParser.resolveTransportType(caps)
        return NetworkInfo(
            id = network.networkHandle,
            transport = transport,
            isDefault = isDefault,
            hasInternetCapability = caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET),
            isValidated = caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED),
            isNotMetered = caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_NOT_METERED),
            isNotVpn = caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_NOT_VPN),
            interfaceName = parsed.interfaceName,
            ipv4Addresses = parsed.ipv4Addresses,
            ipv6Addresses = parsed.ipv6Addresses,
            dnsServers = parsed.dnsServers,
            gateway = parsed.gatewayAddress,
            mtu = parsed.mtu,
            downstreamKbps = caps.linkDownstreamBandwidthKbps.takeIf { it > 0 },
            upstreamKbps = caps.linkUpstreamBandwidthKbps.takeIf { it > 0 },
            capabilitiesSummary = LinkPropertiesParser.summarizeCapabilities(caps)
        )
    }
}
