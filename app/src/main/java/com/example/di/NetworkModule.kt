package com.example.di

import android.content.Context
import com.example.data.diagnostics.DiagnosticsRepositoryImpl
import com.example.data.ethernet.EthernetDataSource
import com.example.data.ethernet.EthernetRepositoryImpl
import com.example.data.monitor.TrafficRepositoryImpl
import com.example.data.network.NetworkDataSource
import com.example.data.network.NetworkRepositoryImpl
import com.example.data.sharing.SharingRepositoryImpl
import com.example.data.speedtest.SpeedTestRepositoryImpl
import com.example.domain.repository.DiagnosticsRepository
import com.example.domain.repository.EthernetRepository
import com.example.domain.repository.NetworkRepository
import com.example.domain.repository.SharingRepository
import com.example.domain.repository.SpeedTestRepository
import com.example.domain.repository.TrafficRepository

class NetworkModule(context: Context) {
    private val appContext = context.applicationContext

    val ethernetDataSource: EthernetDataSource by lazy { EthernetDataSource(appContext) }
    val networkDataSource: NetworkDataSource by lazy { NetworkDataSource(appContext) }

    val ethernetRepository: EthernetRepository by lazy {
        EthernetRepositoryImpl(ethernetDataSource)
    }

    val networkRepository: NetworkRepository by lazy {
        NetworkRepositoryImpl(networkDataSource)
    }

    val sharingRepository: SharingRepository by lazy {
        SharingRepositoryImpl(appContext, ethernetRepository)
    }

    val speedTestRepository: SpeedTestRepository by lazy {
        SpeedTestRepositoryImpl(networkRepository)
    }

    val diagnosticsRepository: DiagnosticsRepository by lazy {
        DiagnosticsRepositoryImpl(ethernetRepository, networkRepository)
    }

    val trafficRepository: TrafficRepository by lazy {
        TrafficRepositoryImpl(ethernetRepository, networkRepository)
    }
}
