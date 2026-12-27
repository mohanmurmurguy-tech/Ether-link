package com.example.data.sharing

import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import com.example.domain.model.EthernetState
import com.example.domain.model.SharingChecklistStep
import com.example.domain.model.SharingState
import com.example.domain.model.SharingSupportLevel
import com.example.domain.repository.EthernetRepository
import com.example.domain.repository.SharingRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class SharingRepositoryImpl(
    context: Context,
    private val ethernetRepository: EthernetRepository
) : SharingRepository {

    private val appContext = context.applicationContext
    private val hasWifiFeature = appContext.packageManager.hasSystemFeature(PackageManager.FEATURE_WIFI)

    private var hotspotConfirmed = false
    private var clientConnectedConfirmed = false
    private var clientInternetVerified = false
    private var userReportedUnsupported = false

    private val _sharingState = MutableStateFlow(buildState(ethernetRepository.ethernetState.value))
    override val sharingState: StateFlow<SharingState> = _sharingState.asStateFlow()

    override fun refreshCapabilities() {
        _sharingState.value = buildState(ethernetRepository.ethernetState.value)
    }

    override fun setHotspotEnabledConfirmed(confirmed: Boolean) {
        hotspotConfirmed = confirmed
        if (!confirmed) {
            clientConnectedConfirmed = false
            clientInternetVerified = false
        }
        refreshCapabilities()
    }

    override fun setClientConnectedConfirmed(confirmed: Boolean) {
        clientConnectedConfirmed = confirmed
        if (!confirmed) clientInternetVerified = false
        refreshCapabilities()
    }

    override fun setClientInternetVerified(verified: Boolean) {
        clientInternetVerified = verified
        if (verified) userReportedUnsupported = false
        refreshCapabilities()
    }

    override fun setUserReportedUnsupported(unsupported: Boolean) {
        userReportedUnsupported = unsupported
        if (unsupported) clientInternetVerified = false
        refreshCapabilities()
    }

    override fun resetVerificationWorkflow() {
        hotspotConfirmed = false
        clientConnectedConfirmed = false
        clientInternetVerified = false
        userReportedUnsupported = false
        refreshCapabilities()
    }

    private fun buildState(eth: EthernetState): SharingState {
        val ethReady = eth.isInternetReady
        val api = Build.VERSION.SDK_INT

        val supportLevel = when {
            !hasWifiFeature -> SharingSupportLevel.RESTRICTED_OR_UNSUPPORTED
            userReportedUnsupported -> SharingSupportLevel.RESTRICTED_OR_UNSUPPORTED
            clientInternetVerified && ethReady -> SharingSupportLevel.VERIFIED
            hotspotConfirmed && clientConnectedConfirmed && ethReady -> SharingSupportLevel.UNVERIFIED
            !ethReady -> SharingSupportLevel.UPSTREAM_MISSING
            else -> SharingSupportLevel.SUPPORTED_GUIDED
        }

        val statusMessage = when (supportLevel) {
            SharingSupportLevel.VERIFIED ->
                "Ethernet-to-Wi-Fi sharing verified by user test on a second client device."
            SharingSupportLevel.RESTRICTED_OR_UNSUPPORTED ->
                if (!hasWifiFeature) {
                    "This device does not advertise Wi-Fi hardware support."
                } else {
                    "Sharing reported unsupported or blocked by OEM/carrier policy on ${Build.MANUFACTURER} ${Build.MODEL}."
                }
            SharingSupportLevel.UPSTREAM_MISSING ->
                "Connect and validate a USB Ethernet adapter before enabling hotspot sharing."
            SharingSupportLevel.UNVERIFIED ->
                "Hotspot & client confirmed. Test internet access on the connected device to verify upstream routing."
            SharingSupportLevel.SUPPORTED_GUIDED ->
                "Direct programmatic hotspot control requires protected system permissions (TETHER_PRIVILEGED). Use guided Hotspot Settings below."
        }

        val diagnostics = buildList {
            add("Android API: $api (${Build.VERSION.RELEASE ?: "unknown"})")
            add("Device: ${Build.MANUFACTURER} ${Build.MODEL}")
            add("Wi-Fi hardware feature: ${if (hasWifiFeature) "Present" else "Absent"}")
            add("Ethernet upstream: ${if (ethReady) "Validated (${eth.interfaceName ?: "ethernet"})" else "Not ready"}")
            add("Direct tethering API: Restricted on non-root apps (no reflection/hidden APIs used)")
            add("Connected client list: Not exposed to third-party apps on Android 10+")
        }

        val steps = listOf(
            SharingChecklistStep(
                stepNumber = 1,
                title = "Connect USB Ethernet adapter",
                description = "Router → RJ45 Cable → USB-C Gigabit Adapter → Android device.",
                isCompleted = eth.isAvailable
            ),
            SharingChecklistStep(
                stepNumber = 2,
                title = "Verify Ethernet internet",
                description = "Confirm Android validated internet access over Ethernet.",
                isCompleted = ethReady
            ),
            SharingChecklistStep(
                stepNumber = 3,
                title = "Open Android Hotspot Settings",
                description = "Keep Ethernet active as upstream while opening system Tethering & Hotspot settings.",
                isCompleted = hotspotConfirmed,
                isActionable = true
            ),
            SharingChecklistStep(
                stepNumber = 4,
                title = "Enable Wi-Fi Hotspot",
                description = "Toggle Wi-Fi Hotspot ON inside Android Settings. (Not USB Tethering.)",
                isCompleted = hotspotConfirmed
            ),
            SharingChecklistStep(
                stepNumber = 5,
                title = "Connect a second device",
                description = "Join your phone's Wi-Fi Hotspot from a laptop, tablet, or second phone.",
                isCompleted = clientConnectedConfirmed
            ),
            SharingChecklistStep(
                stepNumber = 6,
                title = "Run internet test on second device",
                description = "Load a webpage or speed test on the client device to confirm Ethernet upstream routing.",
                isCompleted = clientInternetVerified || userReportedUnsupported
            ),
            SharingChecklistStep(
                stepNumber = 7,
                title = "Confirm sharing status",
                description = "Record whether this device successfully shares Ethernet over Wi-Fi Hotspot.",
                isCompleted = clientInternetVerified || userReportedUnsupported
            )
        )

        return SharingState(
            supportLevel = supportLevel,
            isEthernetUpstreamReady = ethReady,
            isWifiHardwareAvailable = hasWifiFeature,
            androidApiLevel = api,
            deviceManufacturer = Build.MANUFACTURER.orEmpty(),
            deviceModel = Build.MODEL.orEmpty(),
            directControlAvailable = false,
            tetheringStatusMessage = statusMessage,
            connectedClientsInfo = "Not exposed by public Android APIs (requires privileged system role)",
            userConfirmedHotspotEnabled = hotspotConfirmed,
            userConfirmedClientConnected = clientConnectedConfirmed,
            userConfirmedClientInternetVerified = clientInternetVerified,
            userReportedSharingUnsupported = userReportedUnsupported,
            ethernetInterfaceName = eth.interfaceName,
            ethernetIpv4 = eth.primaryIpv4,
            sharingDiagnostics = diagnostics,
            steps = steps
        )
    }
}
