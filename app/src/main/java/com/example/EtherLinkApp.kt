package com.example

import android.app.Application
import com.example.di.AppModule
import com.example.service.NetworkMonitoringService

class EtherLinkApp : Application() {
    lateinit var container: AppModule
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppModule(this)
        NetworkMonitoringService.ensureNotificationChannels(this)
    }
}
