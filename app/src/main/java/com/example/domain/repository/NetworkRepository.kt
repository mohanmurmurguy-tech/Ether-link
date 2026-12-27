package com.example.domain.repository

import android.net.Network
import com.example.domain.model.NetworkInfo
import com.example.domain.model.NetworkOverview
import kotlinx.coroutines.flow.StateFlow

interface NetworkRepository {
    val networkOverview: StateFlow<NetworkOverview>
    fun startObserving()
    fun stopObserving()
    fun refreshNetworks()
    fun getDefaultNetworkInfo(): NetworkInfo?
    fun getNetworkForOperation(preferEthernet: Boolean): Pair<Network?, String>
}
