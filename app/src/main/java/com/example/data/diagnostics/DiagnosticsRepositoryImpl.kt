package com.example.data.diagnostics

import android.net.Network
import com.example.core.common.Formatters
import com.example.core.network.LinkPropertiesParser
import com.example.domain.model.DiagnosticCategory
import com.example.domain.model.DiagnosticItem
import com.example.domain.model.DiagnosticReport
import com.example.domain.model.DiagnosticStatus
import com.example.domain.model.EthernetLinkStatus
import com.example.domain.repository.DiagnosticsRepository
import com.example.domain.repository.EthernetRepository
import com.example.domain.repository.NetworkRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.IOException
import java.net.HttpURLConnection
import java.net.InetAddress
import java.net.InetSocketAddress
import java.net.URL
import javax.net.ssl.HttpsURLConnection

class DiagnosticsRepositoryImpl(
    private val ethernetRepository: EthernetRepository,
    private val networkRepository: NetworkRepository
) : DiagnosticsRepository {

    override suspend fun runDiagnostics(
        targetDomain: String,
        preferEthernet: Boolean
    ): DiagnosticReport = withContext(Dispatchers.IO) {
        val startMs = System.currentTimeMillis()
        val cleanDomain = targetDomain.trim().ifBlank { "cloudflare.com" }
            .removePrefix("https://")
            .removePrefix("http://")
            .substringBefore('/')

        val ethState = ethernetRepository.ethernetState.value
        val (network, transportLabel) = networkRepository.getNetworkForOperation(preferEthernet)
        val boundToEthernet = preferEthernet && transportLabel.startsWith("Ethernet")

        val items = mutableListOf<DiagnosticItem>()

        // 1. Adapter & Link check
        items += when (ethState.status) {
            EthernetLinkStatus.DISCONNECTED -> DiagnosticItem(
                category = DiagnosticCategory.ADAPTER,
                title = "USB Ethernet Adapter",
                status = DiagnosticStatus.WARN,
                detail = "No TRANSPORT_ETHERNET network detected by Android.",
                metricValue = "Not detected",
                troubleshootingHint = "Connect Router → RJ45 cable → USB-C Gigabit adapter. Check if the adapter supports Android kernel drivers (e.g. RTL8153 / AX88179)."
            )
            EthernetLinkStatus.LINK_NO_INTERNET -> DiagnosticItem(
                category = DiagnosticCategory.ADAPTER,
                title = "Ethernet Link State",
                status = DiagnosticStatus.WARN,
                detail = "Adapter link is up on ${ethState.interfaceName ?: "ethernet"}, but NET_CAPABILITY_INTERNET is absent.",
                metricValue = "Link only",
                troubleshootingHint = "Check router WAN connection and verify DHCP is handing out a gateway and DNS."
            )
            EthernetLinkStatus.CONNECTED_UNVALIDATED -> DiagnosticItem(
                category = DiagnosticCategory.ADAPTER,
                title = "Ethernet Link State",
                status = DiagnosticStatus.WARN,
                detail = "Link up (${ethState.interfaceName ?: "eth"}), internet capability present but not yet validated by Android.",
                metricValue = "Unvalidated",
                troubleshootingHint = "Wait a few seconds or inspect DNS and HTTPS test results below for captive portal or firewall blocks."
            )
            EthernetLinkStatus.CONNECTED_VALIDATED -> DiagnosticItem(
                category = DiagnosticCategory.ADAPTER,
                title = "Ethernet Link State",
                status = DiagnosticStatus.PASS,
                detail = "Validated internet over ${ethState.interfaceName ?: "Ethernet interface"}.",
                metricValue = "Validated"
            )
        }

        // 2. IP & Gateway Configuration check
        val hasIp = ethState.isAvailable && (ethState.ipv4Addresses.isNotEmpty() || ethState.ipv6Addresses.isNotEmpty())
        val fallbackDefault = networkRepository.getDefaultNetworkInfo()
        val activeGateway = ethState.gatewayAddress ?: fallbackDefault?.gateway
        val activeIpv4 = LinkPropertiesParser.stripPrefixLength(ethState.primaryIpv4)
            ?: LinkPropertiesParser.stripPrefixLength(fallbackDefault?.ipv4Addresses?.firstOrNull())

        items += when {
            ethState.isAvailable && !hasIp -> DiagnosticItem(
                category = DiagnosticCategory.IP_CONFIG,
                title = "IP Address Assignment",
                status = DiagnosticStatus.FAIL,
                detail = "Ethernet link detected with no IPv4 or IPv6 address.",
                metricValue = "No IP",
                troubleshootingHint = "Ensure router DHCP is enabled and reconnect the RJ45 cable."
            )
            activeIpv4 != null -> DiagnosticItem(
                category = DiagnosticCategory.IP_CONFIG,
                title = "IP & Gateway Config",
                status = if (activeGateway != null) DiagnosticStatus.PASS else DiagnosticStatus.WARN,
                detail = "IPv4: $activeIpv4 • Gateway: ${activeGateway ?: "Not exposed"}",
                metricValue = activeIpv4,
                troubleshootingHint = if (activeGateway == null) {
                    "No default gateway exposed in LinkProperties. Check router DHCP configuration."
                } else null
            )
            else -> DiagnosticItem(
                category = DiagnosticCategory.IP_CONFIG,
                title = "IP & Gateway Config",
                status = DiagnosticStatus.SKIPPED,
                detail = "No active IPv4 address exposed by system LinkProperties.",
                metricValue = "—"
            )
        }

        // 3. DNS Resolution test
        var resolvedAddresses: List<InetAddress> = emptyList()
        if (network != null) {
            val t0 = System.nanoTime()
            try {
                resolvedAddresses = network.getAllByName(cleanDomain).toList()
                val dnsMs = (System.nanoTime() - t0) / 1_000_000.0
                items += DiagnosticItem(
                    category = DiagnosticCategory.DNS,
                    title = "DNS Resolution ($cleanDomain)",
                    status = DiagnosticStatus.PASS,
                    detail = "Resolved ${resolvedAddresses.size} record(s): ${resolvedAddresses.firstOrNull()?.hostAddress ?: "ok"}",
                    metricValue = Formatters.formatLatencyMs(dnsMs)
                )
            } catch (e: Exception) {
                items += DiagnosticItem(
                    category = DiagnosticCategory.DNS,
                    title = "DNS Resolution ($cleanDomain)",
                    status = DiagnosticStatus.FAIL,
                    detail = "DNS lookup failed: ${e.localizedMessage ?: e.javaClass.simpleName}",
                    metricValue = "Failed",
                    troubleshootingHint = "Check router DNS settings (e.g. 1.1.1.1 or 8.8.8.8), Private DNS setting, or firewall rules."
                )
            }
        } else {
            items += DiagnosticItem(
                category = DiagnosticCategory.DNS,
                title = "DNS Resolution",
                status = DiagnosticStatus.SKIPPED,
                detail = "No active network available to perform DNS resolution.",
                metricValue = "—"
            )
        }

        // 4. Gateway Reachability test (honestly notes ICMP limitations)
        items += runGatewayCheck(network, activeGateway)

        // 5. HTTP & HTTPS Connectivity test
        items += runHttpCheck(network, "http://$cleanDomain", isHttps = false)
        items += runHttpCheck(network, "https://$cleanDomain", isHttps = true)

        // 6. Repeated TCP / Socket Latency & Jitter
        items += runLatencyAndJitterCheck(network, resolvedAddresses.firstOrNull(), cleanDomain)

        val failCount = items.count { it.status == DiagnosticStatus.FAIL }
        val warnCount = items.count { it.status == DiagnosticStatus.WARN }
        val overall = when {
            failCount > 0 -> DiagnosticStatus.FAIL
            warnCount > 0 -> DiagnosticStatus.WARN
            else -> DiagnosticStatus.PASS
        }
        val summary = when (overall) {
            DiagnosticStatus.PASS -> "All active checks passed via $transportLabel."
            DiagnosticStatus.WARN -> "$warnCount warning(s) detected via $transportLabel. Review hints below."
            DiagnosticStatus.FAIL -> "$failCount check(s) failed via $transportLabel. Follow troubleshooting guidance."
            DiagnosticStatus.SKIPPED -> "Checks skipped."
        }

        DiagnosticReport(
            timestampMs = startMs,
            transportUsed = transportLabel,
            boundToEthernet = boundToEthernet,
            targetDomain = cleanDomain,
            items = items,
            overallStatus = overall,
            summary = summary,
            durationMs = System.currentTimeMillis() - startMs
        )
    }

    private fun runGatewayCheck(network: Network?, gatewayIp: String?): DiagnosticItem {
        if (gatewayIp.isNullOrBlank()) {
            return DiagnosticItem(
                category = DiagnosticCategory.GATEWAY,
                title = "Gateway Reachability",
                status = DiagnosticStatus.SKIPPED,
                detail = "No default gateway address reported by LinkProperties.",
                metricValue = "—",
                troubleshootingHint = "Some Android OEM builds omit gateway routes on secondary interfaces."
            )
        }
        if (network == null) {
            return DiagnosticItem(
                category = DiagnosticCategory.GATEWAY,
                title = "Gateway Reachability",
                status = DiagnosticStatus.SKIPPED,
                detail = "No active network to probe gateway $gatewayIp.",
                metricValue = "—"
            )
        }
        val portsToTry = listOf(80, 443, 53)
        for (port in portsToTry) {
            val t0 = System.nanoTime()
            try {
                network.socketFactory.createSocket().use { socket ->
                    socket.connect(InetSocketAddress(gatewayIp, port), 1500)
                }
                val ms = (System.nanoTime() - t0) / 1_000_000.0
                return DiagnosticItem(
                    category = DiagnosticCategory.GATEWAY,
                    title = "Gateway Reachability ($gatewayIp)",
                    status = DiagnosticStatus.PASS,
                    detail = "Gateway responded on TCP port $port.",
                    metricValue = Formatters.formatLatencyMs(ms)
                )
            } catch (_: IOException) {
                // Try next port
            }
        }
        val icmpReachable = runCatching {
            InetAddress.getByName(gatewayIp).isReachable(1200)
        }.getOrDefault(false)
        return if (icmpReachable) {
            DiagnosticItem(
                category = DiagnosticCategory.GATEWAY,
                title = "Gateway Reachability ($gatewayIp)",
                status = DiagnosticStatus.PASS,
                detail = "Gateway responded to reachability check.",
                metricValue = "Reachable"
            )
        } else {
            DiagnosticItem(
                category = DiagnosticCategory.GATEWAY,
                title = "Gateway Reachability ($gatewayIp)",
                status = DiagnosticStatus.WARN,
                detail = "No TCP response on ports 80/443/53; ICMP ping is commonly restricted for non-root Android apps.",
                metricValue = "Restricted",
                troubleshootingHint = "If DNS and HTTPS pass below, your router simply blocks direct admin/ICMP probes."
            )
        }
    }

    private fun runHttpCheck(network: Network?, urlString: String, isHttps: Boolean): DiagnosticItem {
        val label = if (isHttps) "HTTPS Connectivity" else "HTTP Connectivity"
        if (network == null) {
            return DiagnosticItem(
                category = DiagnosticCategory.INTERNET,
                title = label,
                status = DiagnosticStatus.SKIPPED,
                detail = "No active network available.",
                metricValue = "—"
            )
        }
        val t0 = System.nanoTime()
        var conn: HttpURLConnection? = null
        return try {
            conn = (network.openConnection(URL(urlString)) as HttpURLConnection).apply {
                instanceFollowRedirects = false
                requestMethod = "HEAD"
                connectTimeout = 5000
                readTimeout = 5000
                setRequestProperty("Cache-Control", "no-store")
            }
            val code = conn.responseCode
            val ms = (System.nanoTime() - t0) / 1_000_000.0
            DiagnosticItem(
                category = DiagnosticCategory.INTERNET,
                title = label,
                status = if (code in 200..499) DiagnosticStatus.PASS else DiagnosticStatus.WARN,
                detail = "$urlString returned HTTP $code",
                metricValue = "HTTP $code • ${Formatters.formatLatencyMs(ms)}"
            )
        } catch (e: Exception) {
            DiagnosticItem(
                category = DiagnosticCategory.INTERNET,
                title = label,
                status = DiagnosticStatus.FAIL,
                detail = "Request failed: ${e.localizedMessage ?: e.javaClass.simpleName}",
                metricValue = "Failed",
                troubleshootingHint = if (isHttps) {
                    "Check device date/time, captive portal login, or upstream firewall blocking port 443."
                } else {
                    "Verify router WAN connectivity and ensure no firewall blocks outbound port 80."
                }
            )
        } finally {
            runCatching { conn?.disconnect() }
        }
    }

    private fun runLatencyAndJitterCheck(
        network: Network?,
        resolvedAddress: InetAddress?,
        domain: String
    ): DiagnosticItem {
        if (network == null || resolvedAddress == null) {
            return DiagnosticItem(
                category = DiagnosticCategory.LATENCY,
                title = "TCP Latency & Jitter",
                status = DiagnosticStatus.SKIPPED,
                detail = "Requires an active network and resolved host.",
                metricValue = "—"
            )
        }
        val samples = mutableListOf<Double>()
        repeat(4) {
            val t0 = System.nanoTime()
            try {
                network.socketFactory.createSocket().use { socket ->
                    socket.connect(InetSocketAddress(resolvedAddress, 443), 3000)
                }
                samples.add((System.nanoTime() - t0) / 1_000_000.0)
            } catch (_: IOException) {
                // Skip failed sample
            }
        }
        if (samples.isEmpty()) {
            return DiagnosticItem(
                category = DiagnosticCategory.LATENCY,
                title = "TCP Latency & Jitter ($domain)",
                status = DiagnosticStatus.FAIL,
                detail = "Could not complete TCP handshake on port 443.",
                metricValue = "Timeout",
                troubleshootingHint = "Ensure outbound port 443 is permitted on the Ethernet network."
            )
        }
        val avg = samples.average()
        val jitter = Formatters.calculateJitterMs(samples)
        return DiagnosticItem(
            category = DiagnosticCategory.LATENCY,
            title = "TCP Latency & Jitter (${samples.size}/4)",
            status = when {
                avg < 80 -> DiagnosticStatus.PASS
                avg < 200 -> DiagnosticStatus.WARN
                else -> DiagnosticStatus.WARN
            },
            detail = "Avg ${Formatters.formatLatencyMs(avg)} • Jitter ${Formatters.formatLatencyMs(jitter)}",
            metricValue = Formatters.formatLatencyMs(avg)
        )
    }
}
