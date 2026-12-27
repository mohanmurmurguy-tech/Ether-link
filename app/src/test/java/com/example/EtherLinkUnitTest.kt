package com.example

import com.example.core.common.Formatters
import com.example.core.network.LinkPropertiesParser
import com.example.domain.model.EthernetLinkStatus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class EtherLinkUnitTest {

    @Test
    fun calculateSpeedMbps_realBytesAndTime() {
        // 12,500,000 bytes in 1 second = 100 Mbps
        val mbps = Formatters.calculateSpeedMbps(12_500_000L, 1_000_000_000L)
        assertEquals(100.0, mbps, 0.01)
    }

    @Test
    fun calculateSpeedMbps_handlesZeroOrNegativeGracefully() {
        assertEquals(0.0, Formatters.calculateSpeedMbps(0L, 1_000_000_000L), 0.0)
        assertEquals(0.0, Formatters.calculateSpeedMbps(500L, 0L), 0.0)
        assertEquals(0.0, Formatters.calculateSpeedMbps(-10L, 1_000L), 0.0)
    }

    @Test
    fun calculateJitterMs_computesMeanAbsoluteSuccessiveDiff() {
        // |12-10|=2, |16-12|=4, |14-16|=2 => avg = 8/3
        val jitter = Formatters.calculateJitterMs(listOf(10.0, 12.0, 16.0, 14.0))
        assertEquals(8.0 / 3.0, jitter, 0.001)
    }

    @Test
    fun calculateJitterMs_singleSampleReturnsZero() {
        assertEquals(0.0, Formatters.calculateJitterMs(listOf(25.0)), 0.0)
    }

    @Test
    fun resolveEthernetStatus_distinguishesLinkFromInternet() {
        assertEquals(
            EthernetLinkStatus.DISCONNECTED,
            LinkPropertiesParser.resolveEthernetStatus(isAvailable = false, hasInternetCapability = false, isValidated = false)
        )
        assertEquals(
            EthernetLinkStatus.LINK_NO_INTERNET,
            LinkPropertiesParser.resolveEthernetStatus(isAvailable = true, hasInternetCapability = false, isValidated = false)
        )
        assertEquals(
            EthernetLinkStatus.CONNECTED_UNVALIDATED,
            LinkPropertiesParser.resolveEthernetStatus(isAvailable = true, hasInternetCapability = true, isValidated = false)
        )
        assertEquals(
            EthernetLinkStatus.CONNECTED_VALIDATED,
            LinkPropertiesParser.resolveEthernetStatus(isAvailable = true, hasInternetCapability = true, isValidated = true)
        )
    }

    @Test
    fun stripPrefixLength_extractsIpCleanly() {
        assertEquals("192.168.1.42", LinkPropertiesParser.stripPrefixLength("192.168.1.42/24"))
        assertEquals("fe80::1", LinkPropertiesParser.stripPrefixLength("fe80::1/64"))
        assertNull(LinkPropertiesParser.stripPrefixLength(null))
        assertNull(LinkPropertiesParser.stripPrefixLength("   "))
    }

    @Test
    fun formatters_produceHumanReadableUnits() {
        assertEquals("1.5 MB", Formatters.formatBytes(1_572_864L))
        assertEquals("1m 05s", Formatters.formatDuration(65_000L))
        assertEquals("8.0 Mbps", Formatters.formatRateBps(1_000_000L))
        assertTrue(Formatters.formatMbps(null) == "—")
        assertEquals("12.4 ms", Formatters.formatLatencyMs(12.42))
    }
}
