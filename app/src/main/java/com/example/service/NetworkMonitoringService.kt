package com.example.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import com.example.EtherLinkApp
import com.example.MainActivity
import com.example.R
import com.example.core.permissions.NotificationPermissionHelper
import com.example.domain.model.EthernetLinkStatus
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.distinctUntilChangedBy
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class NetworkMonitoringService : Service() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var previousStatus: EthernetLinkStatus? = null

    override fun onCreate() {
        super.onCreate()
        ensureNotificationChannels(this)
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) {
            stopMonitoringInternal()
            return START_NOT_STICKY
        }

        val initialNotification = buildMonitoringNotification(
            statusText = "Monitoring USB Ethernet link state…"
        )
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            ServiceCompat.startForeground(
                this,
                NOTIFICATION_ID_MONITOR,
                initialNotification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC
            )
        } else {
            startForeground(NOTIFICATION_ID_MONITOR, initialNotification)
        }

        val app = application as EtherLinkApp
        app.container.ethernetRepository.startObserving()

        serviceScope.launch {
            app.container.ethernetRepository.ethernetState
                .distinctUntilChangedBy { "${it.status}-${it.primaryIpv4}-${it.interfaceName}" }
                .collect { state ->
                    val statusLine = when (state.status) {
                        EthernetLinkStatus.CONNECTED_VALIDATED ->
                            "Connected • ${state.interfaceName ?: "eth"} • ${state.primaryIpv4 ?: "IP assigned"}"
                        EthernetLinkStatus.CONNECTED_UNVALIDATED ->
                            "Link up (unvalidated) • ${state.interfaceName ?: "eth"}"
                        EthernetLinkStatus.LINK_NO_INTERNET ->
                            "Link active — no internet • ${state.interfaceName ?: "eth"}"
                        EthernetLinkStatus.DISCONNECTED ->
                            "No USB Ethernet adapter detected"
                    }

                    val manager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
                    if (NotificationPermissionHelper.hasNotificationPermission(this@NetworkMonitoringService)) {
                        manager.notify(
                            NOTIFICATION_ID_MONITOR,
                            buildMonitoringNotification(statusLine)
                        )
                    }

                    val alertsEnabled = runCatching {
                        app.container.preferences.preferencesFlow.first().disconnectAlertsEnabled
                    }.getOrDefault(true)

                    val prev = previousStatus
                    if (alertsEnabled && prev != null && prev != EthernetLinkStatus.DISCONNECTED &&
                        state.status == EthernetLinkStatus.DISCONNECTED
                    ) {
                        postDisconnectAlert(manager)
                    }
                    previousStatus = state.status
                }
        }

        return START_STICKY
    }

    private fun stopMonitoringInternal() {
        val app = application as EtherLinkApp
        serviceScope.launch {
            runCatching { app.container.preferences.setContinuousMonitoring(false) }
            stopForeground(STOP_FOREGROUND_REMOVE)
            stopSelf()
        }
    }

    private fun buildMonitoringNotification(statusText: String): Notification {
        val openAppIntent = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_SINGLE_TOP
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val stopIntent = PendingIntent.getService(
            this,
            1,
            Intent(this, NetworkMonitoringService::class.java).apply { action = ACTION_STOP },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        return NotificationCompat.Builder(this, CHANNEL_MONITOR)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(getString(R.string.notif_monitoring_title))
            .setContentText(statusText)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setContentIntent(openAppIntent)
            .addAction(0, getString(R.string.notif_stop_action), stopIntent)
            .build()
    }

    private fun postDisconnectAlert(manager: NotificationManager) {
        if (!NotificationPermissionHelper.hasNotificationPermission(this)) return
        val alert = NotificationCompat.Builder(this, CHANNEL_ALERTS)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle("Ethernet Adapter Disconnected")
            .setContentText("USB Ethernet link was lost. Reconnect adapter to restore wired access.")
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .build()
        manager.notify(NOTIFICATION_ID_ALERT, alert)
    }

    override fun onDestroy() {
        serviceScope.cancel()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    companion object {
        const val CHANNEL_MONITOR = "etherlink_monitor_channel"
        const val CHANNEL_ALERTS = "etherlink_alerts_channel"
        const val NOTIFICATION_ID_MONITOR = 1001
        const val NOTIFICATION_ID_ALERT = 1002
        const val ACTION_STOP = "com.example.etherlink.ACTION_STOP_MONITOR"

        fun ensureNotificationChannels(context: Context) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
                val monitorChannel = NotificationChannel(
                    CHANNEL_MONITOR,
                    context.getString(R.string.notif_channel_monitor_name),
                    NotificationManager.IMPORTANCE_LOW
                ).apply {
                    description = context.getString(R.string.notif_channel_monitor_desc)
                }
                val alertChannel = NotificationChannel(
                    CHANNEL_ALERTS,
                    context.getString(R.string.notif_channel_alert_name),
                    NotificationManager.IMPORTANCE_HIGH
                ).apply {
                    description = context.getString(R.string.notif_channel_alert_desc)
                }
                manager.createNotificationChannel(monitorChannel)
                manager.createNotificationChannel(alertChannel)
            }
        }

        fun start(context: Context) {
            val intent = Intent(context, NetworkMonitoringService::class.java)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(intent)
            } else {
                context.startService(intent)
            }
        }

        fun stop(context: Context) {
            context.stopService(Intent(context, NetworkMonitoringService::class.java))
        }
    }
}
