package com.example.data.ethernet

import android.net.Network
import com.example.domain.model.EthernetState
import com.example.domain.repository.EthernetRepository
import kotlinx.coroutines.flow.StateFlow

class EthernetRepositoryImpl(
    private val dataSource: EthernetDataSource
) : EthernetRepository {
    override val ethernetState: StateFlow<EthernetState> = dataSource.ethernetState
    override val activeEthernetNetwork: StateFlow<Network?> = dataSource.activeEthernetNetwork

    override fun startObserving() = dataSource.startObserving()
    override fun stopObserving() = dataSource.stopObserving()
    override fun refreshSnapshot() = dataSource.refreshSnapshot()
}
