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
import com.example.MainActivity
import com.example.R
import com.example.data.KidShieldRepository
import com.example.model.AppLimitStatus
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.util.Calendar

class UsageMonitorService : Service() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var monitorJob: Job? = null
    private lateinit var repository: KidShieldRepository
    private val alertedTodayPackages = mutableSetOf<String>()
    private var alertedDayOfYear: Int = -1

    override fun onCreate() {
        super.onCreate()
        repository = KidShieldRepository(applicationContext)
        ensureChannels()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) {
            stopMonitoring()
            return START_NOT_STICKY
        }

        val notification = buildOngoingNotification(
            "Active screen time protection",
            "Monitoring daily limits and bedtime schedules"
        )
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            ServiceCompat.startForeground(
                this,
                ONGOING_NOTIFICATION_ID,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
            )
        } else {
            startForeground(ONGOING_NOTIFICATION_ID, notification)
        }

        startMonitorLoop()
        return START_STICKY
    }

    private fun startMonitorLoop() {
        if (monitorJob?.isActive == true) return
        monitorJob = serviceScope.launch {
            while (isActive) {
                runCatching { evaluateUsageAndAlerts() }
                delay(30_000L)
            }
        }
    }

    private suspend fun evaluateUsageAndAlerts() {
        val currentDay = Calendar.getInstance().get(Calendar.DAY_OF_YEAR)
        if (currentDay != alertedDayOfYear) {
            alertedTodayPackages.clear()
            alertedDayOfYear = currentDay
        }

        val settings = repository.settingsFlow.first()
        val rules = repository.getRulesMapOnce()
        val snapshot = repository.loadUsageSnapshot(rules)

        val totalMinutes = (snapshot.totalUsageMillisToday / 60_000L).toInt()
        val manager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        val statusText = if (settings.isDevicePaused) {
            "Device apps are paused by Parent Lock"
        } else {
            "Today: ${formatMinutes(totalMinutes)} / ${formatMinutes(settings.dailyScreenLimitMinutes)}"
        }
        manager.notify(
            ONGOING_NOTIFICATION_ID,
            buildOngoingNotification("KidShield Guardian Active", statusText)
        )

        for (app in snapshot.apps) {
            if (app.status == AppLimitStatus.LIMIT_REACHED &&
                !alertedTodayPackages.contains(app.packageName)
            ) {
                alertedTodayPackages.add(app.packageName)
                sendLimitAlert(
                    id = app.packageName.hashCode(),
                    title = "${app.appName} limit reached",
                    message = "Daily limit of ${app.dailyLimitMinutes}m has been reached today."
                )
                repository.logEvent(
                    title = "Daily limit reached",
                    detail = "${app.appName} reached ${app.dailyLimitMinutes}m limit",
                    eventType = "LIMIT_REACHED"
                )
            }
        }
    }

    private fun sendLimitAlert(id: Int, title: String, message: String) {
        val manager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val launchIntent = Intent(this, MainActivity::class.java)
        val pendingIntent = PendingIntent.getActivity(
            this,
            0,
            launchIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val notification = NotificationCompat.Builder(this, CHANNEL_ALERTS)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle(title)
            .setContentText(message)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .build()
        manager.notify(id, notification)
    }

    private fun buildOngoingNotification(title: String, content: String): Notification {
        val launchIntent = Intent(this, MainActivity::class.java)
        val pendingIntent = PendingIntent.getActivity(
            this,
            0,
            launchIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        return NotificationCompat.Builder(this, CHANNEL_SERVICE)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle(title)
            .setContentText(content)
            .setOngoing(true)
            .setSilent(true)
            .setContentIntent(pendingIntent)
            .build()
    }

    private fun ensureChannels() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            val serviceChannel = NotificationChannel(
                CHANNEL_SERVICE,
                getString(R.string.notification_service_channel_name),
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = getString(R.string.notification_service_channel_desc)
            }
            val alertsChannel = NotificationChannel(
                CHANNEL_ALERTS,
                getString(R.string.notification_alerts_channel_name),
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = getString(R.string.notification_alerts_channel_desc)
            }
            manager.createNotificationChannel(serviceChannel)
            manager.createNotificationChannel(alertsChannel)
        }
    }

    private fun stopMonitoring() {
        monitorJob?.cancel()
        ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    override fun onDestroy() {
        serviceScope.cancel()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    private fun formatMinutes(mins: Int): String {
        val h = mins / 60
        val m = mins % 60
        return if (h > 0) "${h}h ${m}m" else "${m}m"
    }

    companion object {
        private const val CHANNEL_SERVICE = "kidshield_service_channel"
        private const val CHANNEL_ALERTS = "kidshield_alerts_channel"
        private const val ONGOING_NOTIFICATION_ID = 1001
        const val ACTION_STOP = "com.example.service.ACTION_STOP"

        fun start(context: Context) {
            val intent = Intent(context, UsageMonitorService::class.java)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(intent)
            } else {
                context.startService(intent)
            }
        }

        fun stop(context: Context) {
            val intent = Intent(context, UsageMonitorService::class.java).apply {
                action = ACTION_STOP
            }
            context.startService(intent)
        }
    }
}
