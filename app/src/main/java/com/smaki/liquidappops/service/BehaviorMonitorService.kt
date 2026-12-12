package com.smaki.liquidappops.service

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
import com.smaki.liquidappops.MainActivity
import com.smaki.liquidappops.data.BehaviorMonitorRepository
import com.smaki.liquidappops.data.RootAppOpsRepository
import com.smaki.liquidappops.model.AppInfoItem
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

class BehaviorMonitorService : Service() {

    companion object {
        const val CHANNEL_ID = "liquid_behavior_monitor_channel"
        const val NOTIF_ID = 1024
        const val ACTION_START = "com.smaki.liquidappops.action.START_MONITOR"
        const val ACTION_STOP = "com.smaki.liquidappops.action.STOP_MONITOR"

        fun start(context: Context) {
            val intent = Intent(context, BehaviorMonitorService::class.java).apply {
                action = ACTION_START
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(intent)
            } else {
                context.startService(intent)
            }
        }

        fun stop(context: Context) {
            val intent = Intent(context, BehaviorMonitorService::class.java).apply {
                action = ACTION_STOP
            }
            context.startService(intent)
        }
    }

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var monitorJob: Job? = null
    private var cachedApps: List<AppInfoItem> = emptyList()

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        createNotificationChannel()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) {
            BehaviorMonitorRepository.setBackgroundMonitorEnabled(this, false)
            monitorJob?.cancel()
            stopForeground(STOP_FOREGROUND_REMOVE)
            stopSelf()
            return START_NOT_STICKY
        }

        BehaviorMonitorRepository.setBackgroundMonitorEnabled(this, true)
        val initialNotif = buildNotification("探针引擎已就绪 · 正在监听后台权限与网络连接")
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            startForeground(NOTIF_ID, initialNotif, ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC)
        } else {
            startForeground(NOTIF_ID, initialNotif)
        }

        startMonitorLoop()
        return START_STICKY
    }

    private fun startMonitorLoop() {
        if (monitorJob?.isActive == true) return
        monitorJob = serviceScope.launch {
            BehaviorMonitorRepository.ensureLoadedFromDisk(this@BehaviorMonitorService)
            var loopCount = 0
            while (isActive) {
                if (cachedApps.isEmpty() || loopCount % 20 == 0) {
                    cachedApps = RootAppOpsRepository.loadInstalledApps(this@BehaviorMonitorService)
                }
                val added = BehaviorMonitorRepository.runFullProbeScan(
                    context = this@BehaviorMonitorService,
                    installedApps = cachedApps,
                    includeNetworkProbe = true
                )
                val totalEvents = BehaviorMonitorRepository.eventsFlow.value.size
                val bgEvents = BehaviorMonitorRepository.eventsFlow.value.count { it.isBackground }
                val activeConns = BehaviorMonitorRepository.networkFlow.value.size

                val summary = if (added > 0) {
                    "新增 $added 条记录 · 累计 $totalEvents 条 (后台 $bgEvents) · 活跃连接 $activeConns"
                } else {
                    "累计记录 $totalEvents 条 (后台偷跑 $bgEvents) · 活跃联网 $activeConns 条"
                }
                updateNotification(summary)

                loopCount++
                val intervalSec = BehaviorMonitorRepository.getScanIntervalSeconds(this@BehaviorMonitorService)
                delay(intervalSec * 1000L)
            }
        }
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Liquid AppOps 后台行为监测",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "实时监听应用后台权限调用、拦截记录与异常网络连接"
                setShowBadge(false)
            }
            val nm = getSystemService(NotificationManager::class.java)
            nm.createNotificationChannel(channel)
        }
    }

    private fun buildNotification(contentText: String): Notification {
        val openIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val openPending = PendingIntent.getActivity(
            this,
            0,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val stopIntent = Intent(this, BehaviorMonitorService::class.java).apply {
            action = ACTION_STOP
        }
        val stopPending = PendingIntent.getService(
            this,
            1,
            stopIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_lock_idle_lock)
            .setContentTitle("Liquid AppOps 持续监测运行中")
            .setContentText(contentText)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setContentIntent(openPending)
            .addAction(android.R.drawable.ic_menu_close_clear_cancel, "停止监测", stopPending)
            .build()
    }

    private fun updateNotification(contentText: String) {
        val nm = getSystemService(NotificationManager::class.java)
        nm.notify(NOTIF_ID, buildNotification(contentText))
    }

    override fun onDestroy() {
        monitorJob?.cancel()
        serviceScope.cancel()
        super.onDestroy()
    }
}
