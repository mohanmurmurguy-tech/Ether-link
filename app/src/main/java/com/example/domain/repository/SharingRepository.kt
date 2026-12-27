package com.example.domain.repository

import com.example.domain.model.SharingState
import kotlinx.coroutines.flow.StateFlow

interface SharingRepository {
    val sharingState: StateFlow<SharingState>
    fun refreshCapabilities()
    fun setHotspotEnabledConfirmed(confirmed: Boolean)
    fun setClientConnectedConfirmed(confirmed: Boolean)
    fun setClientInternetVerified(verified: Boolean)
    fun setUserReportedUnsupported(unsupported: Boolean)
    fun resetVerificationWorkflow()
}
