package com.example.core.common

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.abs

object Formatters {

    fun formatMbps(mbps: Double?): String {
        if (mbps == null || mbps.isNaN() || mbps.isInfinite()) return "—"
        return when {
            mbps >= 100 -> String.format(Locale.US, "%.0f", mbps)
            mbps >= 10 -> String.format(Locale.US, "%.1f", mbps)
            else -> String.format(Locale.US, "%.2f", mbps)
        }
    }

    fun formatRateBps(bytesPerSec: Long): String {
        val bitsPerSec = bytesPerSec.coerceAtLeast(0L) * 8.0
        return when {
            bitsPerSec >= 1_000_000_000 -> String.format(Locale.US, "%.2f Gbps", bitsPerSec / 1_000_000_000.0)
            bitsPerSec >= 1_000_000 -> String.format(Locale.US, "%.1f Mbps", bitsPerSec / 1_000_000.0)
            bitsPerSec >= 1_000 -> String.format(Locale.US, "%.0f Kbps", bitsPerSec / 1_000.0)
            else -> String.format(Locale.US, "%.0f bps", bitsPerSec)
        }
    }

    fun formatBytes(bytes: Long): String {
        val safe = bytes.coerceAtLeast(0L).toDouble()
        return when {
            safe >= 1_073_741_824 -> String.format(Locale.US, "%.2f GB", safe / 1_073_741_824.0)
            safe >= 1_048_576 -> String.format(Locale.US, "%.1f MB", safe / 1_048_576.0)
            safe >= 1_024 -> String.format(Locale.US, "%.1f KB", safe / 1_024.0)
            else -> String.format(Locale.US, "%.0f B", safe)
        }
    }

    fun formatLatencyMs(ms: Double?): String {
        if (ms == null || ms.isNaN() || ms.isInfinite()) return "—"
        return if (ms >= 100) {
            String.format(Locale.US, "%.0f ms", ms)
        } else {
            String.format(Locale.US, "%.1f ms", ms)
        }
    }

    fun formatDuration(durationMs: Long): String {
        val totalSeconds = (durationMs / 1000L).coerceAtLeast(0L)
        val hours = totalSeconds / 3600L
        val minutes = (totalSeconds % 3600L) / 60L
        val seconds = totalSeconds % 60L
        return when {
            hours > 0 -> String.format(Locale.US, "%dh %02dm %02ds", hours, minutes, seconds)
            minutes > 0 -> String.format(Locale.US, "%dm %02ds", minutes, seconds)
            else -> String.format(Locale.US, "%ds", seconds)
        }
    }

    fun formatTimestamp(timestampMs: Long): String {
        val formatter = SimpleDateFormat("MMM d, HH:mm:ss", Locale.US)
        return formatter.format(Date(timestampMs))
    }

    fun formatShortTime(timestampMs: Long): String {
        val formatter = SimpleDateFormat("HH:mm", Locale.US)
        return formatter.format(Date(timestampMs))
    }

    fun calculateSpeedMbps(bytesTransferred: Long, elapsedNanos: Long): Double {
        if (bytesTransferred <= 0L || elapsedNanos <= 0L) return 0.0
        val seconds = elapsedNanos / 1_000_000_000.0
        if (seconds <= 0.0) return 0.0
        return (bytesTransferred * 8.0) / (seconds * 1_000_000.0)
    }

    fun calculateJitterMs(samplesMs: List<Double>): Double {
        if (samplesMs.size < 2) return 0.0
        val diffs = samplesMs.zipWithNext { a, b -> abs(b - a) }
        return diffs.average()
    }
}
