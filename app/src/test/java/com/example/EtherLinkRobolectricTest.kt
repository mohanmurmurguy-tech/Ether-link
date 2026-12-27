package com.example

import android.content.Context
import android.net.LinkProperties
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.core.database.EtherLinkDatabase
import com.example.core.network.LinkPropertiesParser
import com.example.data.history.HistoryRepositoryImpl
import com.example.data.sharing.SharingRepositoryImpl
import com.example.domain.model.EthernetLinkStatus
import com.example.domain.model.EthernetState
import com.example.domain.model.SharingSupportLevel
import com.example.domain.model.SpeedTestResult
import com.example.domain.repository.EthernetRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class EtherLinkRobolectricTest {

    private lateinit var context: Context
    private lateinit var database: EtherLinkDatabase

    @Before
    fun setup() {
        context = ApplicationProvider.getApplicationContext()
        database = Room.inMemoryDatabaseBuilder(context, EtherLinkDatabase::class.java)
            .allowMainThreadQueries()
            .build()
    }

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun appName_matchesEtherLink() {
        assertEquals("EtherLink", context.getString(R.string.app_name))
    }

    @Test
    fun linkPropertiesParser_handlesEmptyAndInterfaceName() {
        val nullParsed = LinkPropertiesParser.parse(null)
        assertNull(nullParsed.interfaceName)
        assertTrue(nullParsed.ipv4Addresses.isEmpty())

        val lp = LinkProperties().apply { interfaceName = "eth0" }
        val parsed = LinkPropertiesParser.parse(lp)
        assertEquals("eth0", parsed.interfaceName)
        assertTrue(parsed.dnsServers.isEmpty())
        assertNull(parsed.gatewayAddress)
    }

    @Test
    fun sharingRepository_neverFalselyReportsVerifiedWithoutUpstreamAndConfirmation() {
        val fakeEthState = MutableStateFlow(EthernetState(status = EthernetLinkStatus.DISCONNECTED))
        val fakeRepo = object : EthernetRepository {
            override val ethernetState: StateFlow<EthernetState> = fakeEthState
            override val activeEthernetNetwork = MutableStateFlow<android.net.Network?>(null)
            override fun startObserving() {}
            override fun stopObserving() {}
            override fun refreshSnapshot() {}
        }

        val sharingRepo = SharingRepositoryImpl(context, fakeRepo)
        assertFalse(sharingRepo.sharingState.value.directControlAvailable)
        assertEquals(SharingSupportLevel.UPSTREAM_MISSING, sharingRepo.sharingState.value.supportLevel)

        // Simulate validated Ethernet upstream
        fakeEthState.value = EthernetState(
            status = EthernetLinkStatus.CONNECTED_VALIDATED,
            isAvailable = true,
            hasInternetCapability = true,
            isValidated = true,
            interfaceName = "eth0",
            ipv4Addresses = listOf("192.168.1.50/24")
        )
        sharingRepo.refreshCapabilities()
        assertEquals(7, sharingRepo.sharingState.value.steps.size)
        assertTrue(sharingRepo.sharingState.value.isEthernetUpstreamReady)

        // Mark unsupported clears verified flag honestly
        sharingRepo.setHotspotEnabledConfirmed(true)
        sharingRepo.setClientConnectedConfirmed(true)
        sharingRepo.setClientInternetVerified(true)
        sharingRepo.setUserReportedUnsupported(true)
        assertEquals(SharingSupportLevel.RESTRICTED_OR_UNSUPPORTED, sharingRepo.sharingState.value.supportLevel)
        assertFalse(sharingRepo.sharingState.value.userConfirmedClientInternetVerified)
    }

    @Test
    fun historyRepository_persistsAndClearsSpeedTestsAndConnectionEvents() = runTest {
        val repo = HistoryRepositoryImpl(database.etherLinkDao())

        repo.saveSpeedTest(
            SpeedTestResult(
                timestampMs = 1_000L,
                transportUsed = "Ethernet (bound)",
                boundToEthernet = true,
                serverName = "Cloudflare Edge",
                downloadMbps = 420.5,
                uploadMbps = 185.2,
                latencyMs = 9.4,
                jitterMs = 1.2,
                packetLossPercent = 0.0,
                durationMs = 8_500L,
                bytesDownloaded = 25_000_000L,
                bytesUploaded = 5_000_000L,
                status = "COMPLETED"
            )
        )
        repo.recordConnectionEvent(
            eventType = "VALIDATED",
            status = "CONNECTED_VALIDATED",
            interfaceName = "eth0",
            ipv4 = "192.168.1.40/24",
            gateway = "192.168.1.1",
            detail = "Test link event"
        )

        val tests = repo.speedTestHistory.first()
        val events = repo.connectionHistory.first()
        assertEquals(1, tests.size)
        assertEquals(420.5, tests.first().downloadMbps ?: 0.0, 0.01)
        assertEquals(1, events.size)
        assertEquals("eth0", events.first().interfaceName)

        repo.clearAllHistory()
        assertTrue(repo.speedTestHistory.first().isEmpty())
        assertTrue(repo.connectionHistory.first().isEmpty())
    }
}
