package com.example.data.monitor

import android.net.TrafficStats
import android.os.Process
import com.example.domain.model.NetworkMetrics
import com.example.domain.model.TrafficSample
import com.example.domain.model.TrafficScope
import com.example.domain.repository.EthernetRepository
import com.example.domain.repository.NetworkRepository
import com.example.domain.repository.TrafficRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class TrafficRepositoryImpl(
    private val ethernetRepository: EthernetRepository,
    private val networkRepository: NetworkRepository
) : TrafficRepository {

    private val _metrics = MutableStateFlow(NetworkMetrics())
    override val metrics: StateFlow<NetworkMetrics> = _metrics.asStateFlow()

    private val myUid = Process.myUid()
    private var currentScope = TrafficScope.DEVICE_WIDE
    private var refreshIntervalSec = 2

    private var baselineDeviceRx: Long? = null
    private var baselineDeviceTx: Long? = null
    private var baselineAppRx: Long? = null
    private var baselineAppTx: Long? = null

    private var prevRx: Long? = null
    private var prevTx: Long? = null
    private var prevSampleTimeMs: Long? = null

    private var lastObservedTransport: String? = null
    private var networkChangeCount = 0
    private val samples = ArrayDeque<TrafficSample>()

    override fun setScope(scope: TrafficScope) {
        currentScope = scope
        prevRx = null
        prevTx = null
        prevSampleTimeMs = null
        samples.clear()
        sampleNow()
    }

    override fun setRefreshIntervalSec(seconds: Int) {
        refreshIntervalSec = seconds.coerceIn(1, 10)
    }

    override fun resetSessionCounters() {
        val devRx = readSafe { TrafficStats.getTotalRxBytes() }
        val devTx = readSafe { TrafficStats.getTotalTxBytes() }
        val appRx = readSafe { TrafficStats.getUidRxBytes(myUid) }
        val appTx = readSafe { TrafficStats.getUidTxBytes(myUid) }
        baselineDeviceRx = devRx
        baselineDeviceTx = devTx
        baselineAppRx = appRx
        baselineAppTx = appTx
        prevRx = null
        prevTx = null
        prevSampleTimeMs = null
        samples.clear()
        sampleNow()
    }

    override fun sampleNow() {
        val nowMs = System.currentTimeMillis()
        val devRx = readSafe { TrafficStats.getTotalRxBytes() }
        val devTx = readSafe { TrafficStats.getTotalTxBytes() }
        val appRx = readSafe { TrafficStats.getUidRxBytes(myUid) }
        val appTx = readSafe { TrafficStats.getUidTxBytes(myUid) }

        val supported = when (currentScope) {
            TrafficScope.APP_SPECIFIC -> appRx != null && appTx != null
            else -> devRx != null && devTx != null
        }

        if (baselineDeviceRx == null && devRx != null) baselineDeviceRx = devRx
        if (baselineDeviceTx == null && devTx != null) baselineDeviceTx = devTx
        if (baselineAppRx == null && appRx != null) baselineAppRx = appRx
        if (baselineAppTx == null && appTx != null) baselineAppTx = appTx

        val activeRx = if (currentScope == TrafficScope.APP_SPECIFIC) appRx else devRx
        val activeTx = if (currentScope == TrafficScope.APP_SPECIFIC) appTx else devTx

        var downRate = 0L
        var upRate = 0L
        val lastT = prevSampleTimeMs
        val lastR = prevRx
        val lastX = prevTx
        if (activeRx != null && activeTx != null && lastT != null && lastR != null && lastX != null) {
            val dtSec = ((nowMs - lastT) / 1000.0).coerceAtLeast(0.25)
            downRate = ((activeRx - lastR).coerceAtLeast(0L) / dtSec).toLong()
            upRate = ((activeTx - lastX).coerceAtLeast(0L) / dtSec).toLong()
            samples.addLast(TrafficSample(nowMs, downRate, upRate))
            while (samples.size > 60) samples.removeFirst()
        }

        prevRx = activeRx
        prevTx = activeTx
        prevSampleTimeMs = nowMs

        val ethState = ethernetRepository.ethernetState.value
        val defaultNet = networkRepository.networkOverview.value.defaultNetwork
        val activeTransport = when {
            ethState.isInternetReady -> "Ethernet"
            defaultNet != null -> defaultNet.transport.displayName
            ethState.isAvailable -> "Ethernet (link only)"
            else -> "None"
        }

        if (lastObservedTransport != null && lastObservedTransport != activeTransport) {
            networkChangeCount++
        }
        lastObservedTransport = activeTransport

        val uptimeMs = ethState.connectedSinceMs?.let { (nowMs - it).coerceAtLeast(0L) } ?: 0L

        val sessionRx = when (currentScope) {
            TrafficScope.APP_SPECIFIC -> ((appRx ?: 0L) - (baselineAppRx ?: 0L)).coerceAtLeast(0L)
            else -> ((devRx ?: 0L) - (baselineDeviceRx ?: 0L)).coerceAtLeast(0L)
        }
        val sessionTx = when (currentScope) {
            TrafficScope.APP_SPECIFIC -> ((appTx ?: 0L) - (baselineAppTx ?: 0L)).coerceAtLeast(0L)
            else -> ((devTx ?: 0L) - (baselineDeviceTx ?: 0L)).coerceAtLeast(0L)
        }

        val note = when {
            !supported -> "TrafficStats is unsupported on this device/kernel."
            currentScope == TrafficScope.INTERFACE_SPECIFIC ->
                "Android public TrafficStats APIs do not expose isolated eth0 counters on non-root devices; showing device-wide totals."
            currentScope == TrafficScope.DEVICE_WIDE ->
                "Device-wide totals include Ethernet, Wi-Fi, and Cellular combined."
            else ->
                "App-specific counters measure only EtherLink's own UID traffic."
        }

        _metrics.value = NetworkMetrics(
            scope = currentScope,
            downloadBytesPerSec = downRate,
            uploadBytesPerSec = upRate,
            totalReceivedBytes = activeRx ?: 0L,
            totalTransmittedBytes = activeTx ?: 0L,
            sessionReceivedBytes = sessionRx,
            sessionTransmittedBytes = sessionTx,
            appReceivedBytes = appRx ?: 0L,
            appTransmittedBytes = appTx ?: 0L,
            uptimeMs = uptimeMs,
            connectionStateLabel = ethState.status.name,
            activeTransportLabel = activeTransport,
            networkChangeCount = networkChangeCount,
            samples = samples.toList(),
            isSupported = supported,
            statusNote = note
        )
    }

    private fun readSafe(block: () -> Long): Long? {
        return try {
            val value = block()
            if (value == TrafficStats.UNSUPPORTED.toLong() || value < 0L) null else value
        } catch (_: Exception) {
            null
        }
    }
}
