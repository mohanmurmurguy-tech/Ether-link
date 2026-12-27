package com.example.data.speedtest

import android.net.Network
import com.example.core.common.Formatters
import com.example.domain.model.SpeedTestPhase
import com.example.domain.model.SpeedTestProgress
import com.example.domain.model.SpeedTestResult
import com.example.domain.model.SpeedTestServer
import com.example.domain.repository.NetworkRepository
import com.example.domain.repository.SpeedTestRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.withContext
import okhttp3.Call
import okhttp3.Dns
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody
import okio.BufferedSink
import java.io.IOException
import java.net.InetAddress
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicReference

class SpeedTestRepositoryImpl(
    private val networkRepository: NetworkRepository
) : SpeedTestRepository {

    override val servers: List<SpeedTestServer> = listOf(
        SpeedTestServer(
            id = "cloudflare",
            name = "Cloudflare Edge",
            pingUrl = "https://speed.cloudflare.com/__down?bytes=0",
            downloadUrl = "https://speed.cloudflare.com/__down?bytes=25000000",
            uploadUrl = "https://speed.cloudflare.com/__up",
            supportsUpload = true,
            description = "Anycast HTTPS benchmark (25 MB download, 5 MB upload)"
        ),
        SpeedTestServer(
            id = "cloudflare_light",
            name = "Cloudflare Quick",
            pingUrl = "https://speed.cloudflare.com/__down?bytes=0",
            downloadUrl = "https://speed.cloudflare.com/__down?bytes=10000000",
            uploadUrl = "https://speed.cloudflare.com/__up",
            supportsUpload = true,
            description = "Lighter test (10 MB download, 2 MB upload)"
        ),
        SpeedTestServer(
            id = "custom",
            name = "Custom HTTP Server",
            pingUrl = "",
            downloadUrl = "",
            uploadUrl = "",
            supportsUpload = true,
            description = "Use your own LAN/WAN HTTP speed-test endpoint configured in Settings"
        )
    )

    private val _progress = MutableStateFlow(SpeedTestProgress())
    override val progress: StateFlow<SpeedTestProgress> = _progress.asStateFlow()

    private val activeCall = AtomicReference<Call?>(null)
    private val cancelled = AtomicBoolean(false)

    override suspend fun runSpeedTest(
        server: SpeedTestServer,
        preferEthernet: Boolean,
        customDownloadUrl: String,
        customUploadUrl: String
    ): SpeedTestResult = withContext(Dispatchers.IO) {
        cancelled.set(false)
        val startedAtMs = System.currentTimeMillis()
        val (selectedNetwork, transportLabel) = networkRepository.getNetworkForOperation(preferEthernet)
        val boundToEthernet = preferEthernet && transportLabel.startsWith("Ethernet")

        val downloadUrl = if (server.id == "custom") customDownloadUrl.trim() else server.downloadUrl
        val uploadUrl = if (server.id == "custom") customUploadUrl.trim() else server.uploadUrl
        val pingUrl = if (server.id == "custom") downloadUrl else server.pingUrl

        if (downloadUrl.isBlank()) {
            val message = if (server.id == "custom") {
                "No custom speed-test URL configured. Set one in Settings or select Cloudflare."
            } else {
                "Speed-test backend URL is missing."
            }
            val failResult = SpeedTestResult(
                timestampMs = startedAtMs,
                transportUsed = transportLabel,
                boundToEthernet = boundToEthernet,
                serverName = server.name,
                downloadMbps = null,
                uploadMbps = null,
                latencyMs = null,
                jitterMs = null,
                packetLossPercent = null,
                durationMs = System.currentTimeMillis() - startedAtMs,
                bytesDownloaded = 0L,
                bytesUploaded = 0L,
                status = "FAILED",
                errorMessage = message
            )
            _progress.value = SpeedTestProgress(
                phase = SpeedTestPhase.FAILED,
                activeServerName = server.name,
                activeTransport = transportLabel,
                result = failResult,
                errorMessage = message
            )
            return@withContext failResult
        }

        if (selectedNetwork == null) {
            val message = "No active network available to run speed test."
            val failResult = SpeedTestResult(
                timestampMs = startedAtMs,
                transportUsed = transportLabel,
                boundToEthernet = false,
                serverName = server.name,
                downloadMbps = null,
                uploadMbps = null,
                latencyMs = null,
                jitterMs = null,
                packetLossPercent = null,
                durationMs = System.currentTimeMillis() - startedAtMs,
                bytesDownloaded = 0L,
                bytesUploaded = 0L,
                status = "FAILED",
                errorMessage = message
            )
            _progress.value = SpeedTestProgress(
                phase = SpeedTestPhase.FAILED,
                activeServerName = server.name,
                activeTransport = transportLabel,
                result = failResult,
                errorMessage = message
            )
            return@withContext failResult
        }

        val client = buildClientForNetwork(selectedNetwork)
        val liveSeries = mutableListOf<Float>()

        var avgLatencyMs: Double? = null
        var jitterMs: Double? = null
        var lossPct: Double? = null
        var downloadMbps: Double? = null
        var uploadMbps: Double? = null
        var totalDownloaded = 0L
        var totalUploaded = 0L

        try {
            // Phase 1: Latency & Jitter (5 real HTTP requests)
            _progress.value = SpeedTestProgress(
                phase = SpeedTestPhase.LATENCY,
                progressFraction = 0.05f,
                activeServerName = server.name,
                activeTransport = transportLabel
            )
            val latencySamples = mutableListOf<Double>()
            val probeCount = 5
            var failures = 0
            for (i in 0 until probeCount) {
                checkActive()
                val req = Request.Builder()
                    .url(pingUrl)
                    .head()
                    .header("Cache-Control", "no-store")
                    .build()
                val t0 = System.nanoTime()
                try {
                    val call = client.newCall(req)
                    activeCall.set(call)
                    call.execute().use { response ->
                        if (response.isSuccessful || response.code in 200..399 || response.code == 405) {
                            val rttMs = (System.nanoTime() - t0) / 1_000_000.0
                            latencySamples.add(rttMs)
                        } else {
                            failures++
                        }
                    }
                } catch (ce: CancellationException) {
                    throw ce
                } catch (_: IOException) {
                    failures++
                } finally {
                    activeCall.set(null)
                }
                if (latencySamples.isNotEmpty()) {
                    avgLatencyMs = latencySamples.average()
                    jitterMs = Formatters.calculateJitterMs(latencySamples)
                }
                _progress.value = _progress.value.copy(
                    progressFraction = 0.05f + 0.15f * ((i + 1).toFloat() / probeCount),
                    currentLatencyMs = avgLatencyMs,
                    currentJitterMs = jitterMs
                )
            }
            lossPct = (failures.toDouble() / probeCount) * 100.0

            // Phase 2: Download Test (streaming actual bytes)
            _progress.value = _progress.value.copy(
                phase = SpeedTestPhase.DOWNLOAD,
                progressFraction = 0.22f
            )
            val downloadReq = Request.Builder()
                .url(downloadUrl)
                .get()
                .header("Cache-Control", "no-store")
                .build()
            val dlCall = client.newCall(downloadReq)
            activeCall.set(dlCall)
            val dlStartNanos = System.nanoTime()
            var lastUiEmitNanos = dlStartNanos
            try {
                dlCall.execute().use { response ->
                    if (!response.isSuccessful) {
                        throw IOException("Download server returned HTTP ${response.code}")
                    }
                    val body = response.body ?: throw IOException("Empty response body from download server")
                    val contentLength = body.contentLength()
                    val buffer = ByteArray(32 * 1024)
                    val maxDurationNanos = TimeUnit.SECONDS.toNanos(12)
                    body.byteStream().use { stream ->
                        while (true) {
                            checkActive()
                            val read = stream.read(buffer)
                            if (read == -1) break
                            totalDownloaded += read
                            val now = System.nanoTime()
                            val elapsed = now - dlStartNanos
                            if (now - lastUiEmitNanos >= TimeUnit.MILLISECONDS.toNanos(140)) {
                                lastUiEmitNanos = now
                                val mbps = Formatters.calculateSpeedMbps(totalDownloaded, elapsed)
                                downloadMbps = mbps
                                liveSeries.add(mbps.toFloat())
                                if (liveSeries.size > 40) liveSeries.removeAt(0)
                                val phaseFrac = if (contentLength > 0) {
                                    (totalDownloaded.toFloat() / contentLength).coerceIn(0f, 1f)
                                } else {
                                    (elapsed.toFloat() / maxDurationNanos).coerceIn(0f, 1f)
                                }
                                _progress.value = _progress.value.copy(
                                    progressFraction = 0.22f + phaseFrac * 0.43f,
                                    currentDownloadMbps = mbps,
                                    liveThroughputSeries = liveSeries.toList()
                                )
                            }
                            if (elapsed >= maxDurationNanos) break
                        }
                    }
                }
            } finally {
                activeCall.set(null)
            }
            val dlElapsed = (System.nanoTime() - dlStartNanos).coerceAtLeast(1L)
            downloadMbps = Formatters.calculateSpeedMbps(totalDownloaded, dlElapsed)

            // Phase 3: Upload Test (real streamed bytes)
            val uploadTargetBytes = if (server.id == "cloudflare_light") 2 * 1024 * 1024L else 5 * 1024 * 1024L
            if (server.supportsUpload && uploadUrl.isNotBlank()) {
                _progress.value = _progress.value.copy(
                    phase = SpeedTestPhase.UPLOAD,
                    progressFraction = 0.67f,
                    currentDownloadMbps = downloadMbps
                )
                val ulStartNanos = System.nanoTime()
                var ulLastEmit = ulStartNanos
                val payload = ByteArray(16 * 1024) { 0x5A }
                val requestBody = object : RequestBody() {
                    override fun contentType() = "application/octet-stream".toMediaType()
                    override fun contentLength(): Long = uploadTargetBytes
                    override fun writeTo(sink: BufferedSink) {
                        var sent = 0L
                        while (sent < uploadTargetBytes) {
                            if (cancelled.get()) throw IOException("Speed test cancelled")
                            val toWrite = minOf(payload.size.toLong(), uploadTargetBytes - sent).toInt()
                            sink.write(payload, 0, toWrite)
                            sink.flush()
                            sent += toWrite
                            totalUploaded = sent
                            val now = System.nanoTime()
                            if (now - ulLastEmit >= TimeUnit.MILLISECONDS.toNanos(140)) {
                                ulLastEmit = now
                                val elapsed = (now - ulStartNanos).coerceAtLeast(1L)
                                val mbps = Formatters.calculateSpeedMbps(sent, elapsed)
                                uploadMbps = mbps
                                liveSeries.add(mbps.toFloat())
                                if (liveSeries.size > 40) liveSeries.removeAt(0)
                                val frac = (sent.toFloat() / uploadTargetBytes).coerceIn(0f, 1f)
                                _progress.value = _progress.value.copy(
                                    progressFraction = 0.67f + frac * 0.30f,
                                    currentUploadMbps = mbps,
                                    liveThroughputSeries = liveSeries.toList()
                                )
                            }
                        }
                    }
                }
                val ulReq = Request.Builder()
                    .url(uploadUrl)
                    .post(requestBody)
                    .header("Cache-Control", "no-store")
                    .build()
                val ulCall = client.newCall(ulReq)
                activeCall.set(ulCall)
                try {
                    ulCall.execute().use { response ->
                        if (!response.isSuccessful) {
                            uploadMbps = null
                        } else {
                            val ulElapsed = (System.nanoTime() - ulStartNanos).coerceAtLeast(1L)
                            uploadMbps = Formatters.calculateSpeedMbps(totalUploaded, ulElapsed)
                        }
                    }
                } catch (ce: CancellationException) {
                    throw ce
                } catch (_: IOException) {
                    if (cancelled.get()) throw CancellationException("Cancelled")
                    uploadMbps = null
                } finally {
                    activeCall.set(null)
                }
            }

            val completedResult = SpeedTestResult(
                timestampMs = startedAtMs,
                transportUsed = transportLabel,
                boundToEthernet = boundToEthernet,
                serverName = server.name,
                downloadMbps = downloadMbps,
                uploadMbps = uploadMbps,
                latencyMs = avgLatencyMs,
                jitterMs = jitterMs,
                packetLossPercent = lossPct,
                durationMs = System.currentTimeMillis() - startedAtMs,
                bytesDownloaded = totalDownloaded,
                bytesUploaded = totalUploaded,
                status = "COMPLETED",
                errorMessage = if (uploadMbps == null && server.supportsUpload && uploadUrl.isNotBlank()) {
                    "Upload endpoint did not accept test payload; download & latency succeeded."
                } else null
            )

            _progress.value = SpeedTestProgress(
                phase = SpeedTestPhase.COMPLETED,
                progressFraction = 1f,
                currentDownloadMbps = downloadMbps,
                currentUploadMbps = uploadMbps,
                currentLatencyMs = avgLatencyMs,
                currentJitterMs = jitterMs,
                liveThroughputSeries = liveSeries.toList(),
                activeServerName = server.name,
                activeTransport = transportLabel,
                result = completedResult
            )
            completedResult
        } catch (_: CancellationException) {
            val cancelResult = SpeedTestResult(
                timestampMs = startedAtMs,
                transportUsed = transportLabel,
                boundToEthernet = boundToEthernet,
                serverName = server.name,
                downloadMbps = downloadMbps,
                uploadMbps = uploadMbps,
                latencyMs = avgLatencyMs,
                jitterMs = jitterMs,
                packetLossPercent = lossPct,
                durationMs = System.currentTimeMillis() - startedAtMs,
                bytesDownloaded = totalDownloaded,
                bytesUploaded = totalUploaded,
                status = "CANCELLED",
                errorMessage = "Cancelled by user."
            )
            _progress.value = SpeedTestProgress(
                phase = SpeedTestPhase.CANCELLED,
                activeServerName = server.name,
                activeTransport = transportLabel,
                result = cancelResult,
                errorMessage = "Speed test cancelled."
            )
            cancelResult
        } catch (e: Exception) {
            val msg = if (cancelled.get()) {
                "Speed test cancelled."
            } else {
                e.localizedMessage ?: "Failed to reach speed-test server."
            }
            val status = if (cancelled.get()) "CANCELLED" else "FAILED"
            val errResult = SpeedTestResult(
                timestampMs = startedAtMs,
                transportUsed = transportLabel,
                boundToEthernet = boundToEthernet,
                serverName = server.name,
                downloadMbps = downloadMbps,
                uploadMbps = uploadMbps,
                latencyMs = avgLatencyMs,
                jitterMs = jitterMs,
                packetLossPercent = lossPct,
                durationMs = System.currentTimeMillis() - startedAtMs,
                bytesDownloaded = totalDownloaded,
                bytesUploaded = totalUploaded,
                status = status,
                errorMessage = msg
            )
            _progress.value = SpeedTestProgress(
                phase = if (cancelled.get()) SpeedTestPhase.CANCELLED else SpeedTestPhase.FAILED,
                activeServerName = server.name,
                activeTransport = transportLabel,
                result = errResult,
                errorMessage = msg
            )
            errResult
        } finally {
            activeCall.set(null)
        }
    }

    override fun cancelSpeedTest() {
        cancelled.set(true)
        activeCall.getAndSet(null)?.cancel()
    }

    private suspend fun checkActive() {
        if (cancelled.get() || !currentCoroutineContext().isActive) {
            throw CancellationException("Speed test cancelled")
        }
    }

    private fun buildClientForNetwork(network: Network): OkHttpClient {
        val networkDns = object : Dns {
            override fun lookup(hostname: String): List<InetAddress> {
                return try {
                    network.getAllByName(hostname).toList()
                } catch (_: Exception) {
                    Dns.SYSTEM.lookup(hostname)
                }
            }
        }
        return OkHttpClient.Builder()
            .socketFactory(network.socketFactory)
            .dns(networkDns)
            .connectTimeout(10, TimeUnit.SECONDS)
            .readTimeout(15, TimeUnit.SECONDS)
            .writeTimeout(15, TimeUnit.SECONDS)
            .retryOnConnectionFailure(false)
            .build()
    }
}
