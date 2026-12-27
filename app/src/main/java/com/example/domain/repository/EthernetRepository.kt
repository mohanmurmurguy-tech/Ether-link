package com.example.domain.repository

import android.net.Network
import com.example.domain.model.EthernetState
import kotlinx.coroutines.flow.StateFlow

interface EthernetRepository {
    val ethernetState: StateFlow<EthernetState>
    val activeEthernetNetwork: StateFlow<Network?>
    fun startObserving()
    fun stopObserving()
    fun refreshSnapshot()
}
