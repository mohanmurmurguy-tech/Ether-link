package com.example.di

import android.content.Context
import com.example.core.database.EtherLinkDatabase
import com.example.core.preferences.EtherLinkPreferences
import com.example.data.history.HistoryRepositoryImpl
import com.example.domain.repository.HistoryRepository
import com.example.domain.usecase.CheckTetheringSupport
import com.example.domain.usecase.GetDefaultNetwork
import com.example.domain.usecase.GetNetworkInformation
import com.example.domain.usecase.GetTrafficStatistics
import com.example.domain.usecase.ObserveEthernetConnection
import com.example.domain.usecase.RunDiagnostics
import com.example.domain.usecase.RunSpeedTest

class AppModule(context: Context) {
    private val appContext = context.applicationContext

    val database: EtherLinkDatabase by lazy { EtherLinkDatabase.getInstance(appContext) }
    val preferences: EtherLinkPreferences by lazy { EtherLinkPreferences(appContext) }
    val networkModule: NetworkModule by lazy { NetworkModule(appContext) }

    val historyRepository: HistoryRepository by lazy {
        HistoryRepositoryImpl(database.etherLinkDao())
    }

    val ethernetRepository get() = networkModule.ethernetRepository
    val networkRepository get() = networkModule.networkRepository
    val sharingRepository get() = networkModule.sharingRepository
    val speedTestRepository get() = networkModule.speedTestRepository
    val diagnosticsRepository get() = networkModule.diagnosticsRepository
    val trafficRepository get() = networkModule.trafficRepository

    val observeEthernetConnection by lazy { ObserveEthernetConnection(ethernetRepository) }
    val getNetworkInformation by lazy { GetNetworkInformation(networkRepository) }
    val getDefaultNetwork by lazy { GetDefaultNetwork(networkRepository) }
    val runSpeedTest by lazy { RunSpeedTest(speedTestRepository, historyRepository) }
    val runDiagnostics by lazy { RunDiagnostics(diagnosticsRepository, historyRepository) }
    val getTrafficStatistics by lazy { GetTrafficStatistics(trafficRepository) }
    val checkTetheringSupport by lazy { CheckTetheringSupport(sharingRepository) }
}
