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
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody
import okio.BufferedSink
import java.io.IOException
import java.net.InetAddress
import java.net.SocketTimeoutException
import java.net.UnknownServiceException
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicLong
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
            description = "Anycast HTTPS benchmark (25 MB download, 4 MB upload)"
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

        val urlValidationError = when {
            downloadUrl.isBlank() -> if (server.id == "custom") {
                "No custom speed-test URL configured. Set one in Settings or select Cloudflare."
            } else {
                "Speed-test backend URL is missing."
            }
            downloadUrl.toHttpUrlOrNull() == null -> {
                "Invalid download URL. Use a valid http:// or https:// endpoint."
            }
            uploadUrl.isNotBlank() && uploadUrl.toHttpUrlOrNull() == null -> {
                "Invalid upload URL. Use a valid http:// or https:// endpoint or leave blank."
            }
            else -> null
        }

        if (urlValidationError != null) {
            return@withContext emitFailedResult(
                startedAtMs = startedAtMs,
                transportLabel = transportLabel,
                boundToEthernet = boundToEthernet,
                serverName = server.name,
                message = urlValidationError
            )
        }

        if (selectedNetwork == null) {
            return@withContext emitFailedResult(
                startedAtMs = startedAtMs,
                transportLabel = transportLabel,
                boundToEthernet = false,
                serverName = server.name,
                message = "No active network available to run speed test."
            )
        }

        val client = buildClientForNetwork(selectedNetwork)
        val liveSeries = mutableListOf<Float>()

        var avgLatencyMs: Double? = null
        var jitterMs: Double? = null
        var lossPct: Double? = null
        var downloadMbps: Double? = null
        var uploadMbps: Double? = null
        var uploadErrorMessage: String? = null
        var totalDownloaded = 0L
        var totalUploaded = 0L

        try {
            // Phase 1: Latency & Jitter (1 warm-up HEAD excluded from stats + 5 warmed probes)
            _progress.value = SpeedTestProgress(
                phase = SpeedTestPhase.LATENCY,
                progressFraction = 0.04f,
                activeServerName = server.name,
                activeTransport = transportLabel
            )

            // Warm up DNS, TCP, and TLS handshake so RTT reflects steady-state latency.
            try {
                checkActive()
                val warmupReq = Request.Builder()
                    .url(pingUrl)
                    .head()
                    .header("Cache-Control", "no-store")
                    .build()
                val warmupCall = client.newCall(warmupReq)
                activeCall.set(warmupCall)
                warmupCall.execute().use { /* Drain & close headers to keep socket pooled */ }
            } catch (ce: CancellationException) {
                throw ce
            } catch (_: IOException) {
                // Ignore warm-up failures; the measured probes below capture reachability.
            } finally {
                activeCall.set(null)
            }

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
                    if (cancelled.get()) throw CancellationException("Speed test cancelled")
                    failures++
                } finally {
                    activeCall.set(null)
                }
                if (latencySamples.isNotEmpty()) {
                    avgLatencyMs = latencySamples.average()
                    jitterMs = Formatters.calculateJitterMs(latencySamples)
                }
                _progress.value = _progress.value.copy(
                    progressFraction = 0.06f + 0.14f * ((i + 1).toFloat() / probeCount),
                    currentLatencyMs = avgLatencyMs,
                    currentJitterMs = jitterMs
                )
            }
            lossPct = (failures.toDouble() / probeCount) * 100.0

            // Phase 2: Download Test (timer starts after response headers arrive, excluding cold TTFB/TLS)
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
            var dlStartNanos = 0L
            var dlEndNanos = 0L
            val minUiSampleNanos = TimeUnit.MILLISECONDS.toNanos(200)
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
                        dlStartNanos = System.nanoTime()
                        var lastUiEmitNanos = dlStartNanos
                        while (true) {
                            checkActive()
                            val read = stream.read(buffer)
                            if (read == -1) break
                            totalDownloaded += read
                            val now = System.nanoTime()
                            val elapsed = now - dlStartNanos
                            if (elapsed >= minUiSampleNanos &&
                                now - lastUiEmitNanos >= TimeUnit.MILLISECONDS.toNanos(140)
                            ) {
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
                        dlEndNanos = System.nanoTime()
                    }
                }
            } finally {
                activeCall.set(null)
            }
            if (totalDownloaded <= 0L) {
                throw IOException("Download server returned no data.")
            }
            val dlElapsed = (dlEndNanos - dlStartNanos).coerceAtLeast(1L)
            downloadMbps = Formatters.calculateSpeedMbps(totalDownloaded, dlElapsed)

            // Phase 3: Upload Test (final Mbps uses full server-ACK completion time to avoid socket buffer spikes)
            val uploadTargetBytes = if (server.id == "cloudflare_light") 2 * 1024 * 1024L else 4 * 1024 * 1024L
            if (server.supportsUpload && uploadUrl.isNotBlank()) {
                _progress.value = _progress.value.copy(
                    phase = SpeedTestPhase.UPLOAD,
                    progressFraction = 0.67f,
                    currentDownloadMbps = downloadMbps
                )
                val ulStartNanosRef = AtomicLong(0L)
                val minUploadUiNanos = TimeUnit.MILLISECONDS.toNanos(250)
                val payload = ByteArray(16 * 1024) { 0x5A }
                val requestBody = object : RequestBody() {
                    override fun contentType() = "application/octet-stream".toMediaType()
                    override fun contentLength(): Long = uploadTargetBytes
                    override fun writeTo(sink: BufferedSink) {
                        var sent = 0L
                        var chunksSinceFlush = 0
                        val start = System.nanoTime()
                        ulStartNanosRef.set(start)
                        var ulLastEmit = start
                        while (sent < uploadTargetBytes) {
                            if (cancelled.get()) throw IOException("Speed test cancelled")
                            val toWrite = minOf(payload.size.toLong(), uploadTargetBytes - sent).toInt()
                            sink.write(payload, 0, toWrite)
                            sent += toWrite
                            totalUploaded = sent
                            chunksSinceFlush++
                            if (chunksSinceFlush >= 4 || sent >= uploadTargetBytes) {
                                sink.flush()
                                chunksSinceFlush = 0
                            }
                            val now = System.nanoTime()
                            val elapsed = now - start
                            if (elapsed >= minUploadUiNanos &&
                                now - ulLastEmit >= TimeUnit.MILLISECONDS.toNanos(140)
                            ) {
                                ulLastEmit = now
                                val mbps = Formatters.calculateSpeedMbps(sent, elapsed.coerceAtLeast(1L))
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
                        val ulEndNanos = System.nanoTime()
                        if (!response.isSuccessful) {
                            uploadMbps = null
                            uploadErrorMessage = "Upload failed (HTTP ${response.code}). Download & latency succeeded."
                        } else {
                            val ulStart = ulStartNanosRef.get()
                            val ulElapsed = if (ulStart > 0L) (ulEndNanos - ulStart).coerceAtLeast(1L) else 1L
                            uploadMbps = if (totalUploaded > 0L) {
                                Formatters.calculateSpeedMbps(totalUploaded, ulElapsed)
                            } else {
                                uploadErrorMessage = "Upload completed with 0 bytes sent."
                                null
                            }
                        }
                    }
                } catch (ce: CancellationException) {
                    throw ce
                } catch (ioe: IOException) {
                    if (cancelled.get()) throw CancellationException("Cancelled")
                    uploadMbps = null
                    uploadErrorMessage = describeIoError("Upload", ioe)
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
                errorMessage = uploadErrorMessage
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
                result = completedResult,
                errorMessage = uploadErrorMessage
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
            } else if (e is IOException) {
                describeIoError("Speed test", e)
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

    private fun emitFailedResult(
        startedAtMs: Long,
        transportLabel: String,
        boundToEthernet: Boolean,
        serverName: String,
        message: String
    ): SpeedTestResult {
        val failResult = SpeedTestResult(
            timestampMs = startedAtMs,
            transportUsed = transportLabel,
            boundToEthernet = boundToEthernet,
            serverName = serverName,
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
            activeServerName = serverName,
            activeTransport = transportLabel,
            result = failResult,
            errorMessage = message
        )
        return failResult
    }

    private fun describeIoError(phase: String, error: IOException): String {
        val raw = error.localizedMessage.orEmpty()
        return when {
            error is SocketTimeoutException -> "$phase timed out before server responded."
            error is UnknownServiceException || raw.contains("CLEARTEXT", ignoreCase = true) ->
                "$phase blocked: Android 9+ blocks plain http:// by default. Use an https:// endpoint."
            raw.isNotBlank() -> "$phase failed: $raw"
            else -> "$phase failed due to a network I/O error."
        }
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
