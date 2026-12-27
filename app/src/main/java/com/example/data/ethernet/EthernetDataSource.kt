package com.example.data.ethernet

import android.content.Context
import android.net.ConnectivityManager
import android.net.LinkProperties
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import android.os.Build
import com.example.core.network.LinkPropertiesParser
import com.example.domain.model.EthernetLinkStatus
import com.example.domain.model.EthernetState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.concurrent.atomic.AtomicBoolean

class EthernetDataSource(context: Context) {

    private val connectivityManager =
        context.applicationContext.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager

    private val _ethernetState = MutableStateFlow(EthernetState())
    val ethernetState: StateFlow<EthernetState> = _ethernetState.asStateFlow()

    private val _activeEthernetNetwork = MutableStateFlow<Network?>(null)
    val activeEthernetNetwork: StateFlow<Network?> = _activeEthernetNetwork.asStateFlow()

    private val isRegistered = AtomicBoolean(false)
    private var currentConnectedSinceMs: Long? = null

    private val networkCallback = object : ConnectivityManager.NetworkCallback() {
        override fun onAvailable(network: Network) {
            val caps = runCatching { connectivityManager.getNetworkCapabilities(network) }.getOrNull()
            val props = runCatching { connectivityManager.getLinkProperties(network) }.getOrNull()
            if (currentConnectedSinceMs == null) {
                currentConnectedSinceMs = System.currentTimeMillis()
            }
            _activeEthernetNetwork.value = network
            updateFromSystem(network, caps, props)
        }

        override fun onCapabilitiesChanged(network: Network, networkCapabilities: NetworkCapabilities) {
            if (_activeEthernetNetwork.value == null || _activeEthernetNetwork.value == network) {
                _activeEthernetNetwork.value = network
                val props = runCatching { connectivityManager.getLinkProperties(network) }.getOrNull()
                updateFromSystem(network, networkCapabilities, props)
            }
        }

        override fun onLinkPropertiesChanged(network: Network, linkProperties: LinkProperties) {
            if (_activeEthernetNetwork.value == null || _activeEthernetNetwork.value == network) {
                _activeEthernetNetwork.value = network
                val caps = runCatching { connectivityManager.getNetworkCapabilities(network) }.getOrNull()
                updateFromSystem(network, caps, linkProperties)
            }
        }

        override fun onLost(network: Network) {
            if (_activeEthernetNetwork.value == network || _activeEthernetNetwork.value == null) {
                val fallback = findExistingEthernetNetwork(exclude = network)
                if (fallback != null) {
                    _activeEthernetNetwork.value = fallback
                    val caps = runCatching { connectivityManager.getNetworkCapabilities(fallback) }.getOrNull()
                    val props = runCatching { connectivityManager.getLinkProperties(fallback) }.getOrNull()
                    updateFromSystem(fallback, caps, props)
                } else {
                    _activeEthernetNetwork.value = null
                    currentConnectedSinceMs = null
                    _ethernetState.value = EthernetState(
                        status = EthernetLinkStatus.DISCONNECTED,
                        isAvailable = false,
                        lastUpdatedMs = System.currentTimeMillis(),
                        errorSummary = "Ethernet adapter disconnected",
                        troubleshootingHint = "Reconnect the USB-C to Gigabit Ethernet adapter and verify the RJ45 cable click."
                    )
                }
            }
        }
    }

    fun startObserving() {
        refreshSnapshot()
        if (isRegistered.compareAndSet(false, true)) {
            val request = NetworkRequest.Builder()
                .addTransportType(NetworkCapabilities.TRANSPORT_ETHERNET)
                .build()
            try {
                connectivityManager.registerNetworkCallback(request, networkCallback)
            } catch (_: SecurityException) {
                isRegistered.set(false)
                _ethernetState.value = _ethernetState.value.copy(
                    errorSummary = "Network state permission denied",
                    troubleshootingHint = "Ensure ACCESS_NETWORK_STATE permission is available."
                )
            } catch (_: RuntimeException) {
                isRegistered.set(false)
            }
        }
    }

    fun stopObserving() {
        if (isRegistered.compareAndSet(true, false)) {
            runCatching { connectivityManager.unregisterNetworkCallback(networkCallback) }
        }
    }

    fun refreshSnapshot() {
        val network = findExistingEthernetNetwork(exclude = null)
        if (network != null) {
            if (currentConnectedSinceMs == null) {
                currentConnectedSinceMs = System.currentTimeMillis()
            }
            _activeEthernetNetwork.value = network
            val caps = runCatching { connectivityManager.getNetworkCapabilities(network) }.getOrNull()
            val props = runCatching { connectivityManager.getLinkProperties(network) }.getOrNull()
            updateFromSystem(network, caps, props)
        } else {
            _activeEthernetNetwork.value = null
            currentConnectedSinceMs = null
            _ethernetState.value = EthernetState(
                status = EthernetLinkStatus.DISCONNECTED,
                isAvailable = false,
                lastUpdatedMs = System.currentTimeMillis()
            )
        }
    }

    @Suppress("DEPRECATION")
    private fun findExistingEthernetNetwork(exclude: Network?): Network? {
        return try {
            connectivityManager.allNetworks.firstOrNull { candidate ->
                if (candidate == exclude) return@firstOrNull false
                val caps = connectivityManager.getNetworkCapabilities(candidate)
                caps?.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) == true
            }
        } catch (_: Exception) {
            null
        }
    }

    private fun updateFromSystem(
        network: Network,
        capabilities: NetworkCapabilities?,
        linkProperties: LinkProperties?
    ) {
        val hasInternet = capabilities?.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) == true
        val isValidated = capabilities?.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED) == true
        val isNotMetered = capabilities?.hasCapability(NetworkCapabilities.NET_CAPABILITY_NOT_METERED) == true
        val isSuspended = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            capabilities?.hasCapability(NetworkCapabilities.NET_CAPABILITY_NOT_SUSPENDED) == false
        } else {
            false
        }
        val parsed = LinkPropertiesParser.parse(linkProperties)
        val status = LinkPropertiesParser.resolveEthernetStatus(
            isAvailable = true,
            hasInternetCapability = hasInternet,
            isValidated = isValidated
        )

        val (errorSummary, hint) = when {
            parsed.ipv4Addresses.isEmpty() && parsed.ipv6Addresses.isEmpty() ->
                "No IP address assigned" to "Check router DHCP server or verify the Ethernet cable connects to an active LAN port."
            status == EthernetLinkStatus.LINK_NO_INTERNET ->
                "Ethernet link active without internet capability" to "Verify the upstream router has WAN access and provides DHCP/gateway settings."
            status == EthernetLinkStatus.CONNECTED_UNVALIDATED ->
                "Ethernet connected — internet not yet validated" to "Run Diagnostics to test DNS, gateway reachability, and HTTPS connectivity."
            parsed.gatewayAddress == null ->
                "No default gateway reported" to "The adapter may be connected to a local-only switch without a DHCP router."
            parsed.dnsServers.isEmpty() ->
                "No DNS servers exposed" to "Configure DHCP DNS on the router or check if Android restricted LinkProperties."
            else -> null to null
        }

        val handle = network.networkHandle

        _ethernetState.value = EthernetState(
            status = status,
            isAvailable = true,
            hasInternetCapability = hasInternet,
            isValidated = isValidated,
            isNotMetered = isNotMetered,
            isSuspended = isSuspended,
            interfaceName = parsed.interfaceName,
            ipv4Addresses = parsed.ipv4Addresses,
            ipv6Addresses = parsed.ipv6Addresses,
            gatewayAddress = parsed.gatewayAddress,
            dnsServers = parsed.dnsServers,
            routes = parsed.routes,
            mtu = parsed.mtu,
            linkDownstreamBandwidthKbps = capabilities?.linkDownstreamBandwidthKbps?.takeIf { it > 0 },
            linkUpstreamBandwidthKbps = capabilities?.linkUpstreamBandwidthKbps?.takeIf { it > 0 },
            connectedSinceMs = currentConnectedSinceMs,
            lastUpdatedMs = System.currentTimeMillis(),
            networkHandle = handle,
            errorSummary = errorSummary,
            troubleshootingHint = hint
        )
    }
}
