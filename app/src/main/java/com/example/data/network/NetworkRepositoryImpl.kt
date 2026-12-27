package com.example.data.network

import android.net.Network
import com.example.domain.model.NetworkInfo
import com.example.domain.model.NetworkOverview
import com.example.domain.repository.NetworkRepository
import kotlinx.coroutines.flow.StateFlow

class NetworkRepositoryImpl(
    private val dataSource: NetworkDataSource
) : NetworkRepository {
    override val networkOverview: StateFlow<NetworkOverview> = dataSource.networkOverview

    override fun startObserving() = dataSource.startObserving()
    override fun stopObserving() = dataSource.stopObserving()
    override fun refreshNetworks() = dataSource.refreshNetworks()
    override fun getDefaultNetworkInfo(): NetworkInfo? = dataSource.getDefaultNetworkInfo()
    override fun getNetworkForOperation(preferEthernet: Boolean): Pair<Network?, String> =
        dataSource.getNetworkForOperation(preferEthernet)
}
