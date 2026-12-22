package com.example.server

import android.app.AlarmManager
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.net.wifi.WifiManager
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import android.os.SystemClock
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R

class KitchenServerForegroundService : Service() {

    companion object {
        const val ACTION_START = "com.example.server.ACTION_START_KITCHEN_SERVER"
        const val ACTION_STOP = "com.example.server.ACTION_STOP_KITCHEN_SERVER"
        private const val CHANNEL_ID = "cibus_kitchen_server_channel"
        private const val NOTIFICATION_ID = 8080
        const val PREF_SERVER_KEEP_ALIVE = "server_keep_alive_enabled"

        fun start(context: Context) {
            val appCtx = context.applicationContext
            appCtx.getSharedPreferences("kitchen_settings", Context.MODE_PRIVATE)
                .edit()
                .putBoolean(PREF_SERVER_KEEP_ALIVE, true)
                .apply()

            val intent = Intent(appCtx, KitchenServerForegroundService::class.java).apply {
                action = ACTION_START
            }
            try {
                ContextCompat.startForegroundService(appCtx, intent)
            } catch (_: Exception) {
                try {
                    appCtx.startService(intent)
                } catch (_: Exception) {}
            }
        }

        fun stop(context: Context) {
            val appCtx = context.applicationContext
            appCtx.getSharedPreferences("kitchen_settings", Context.MODE_PRIVATE)
                .edit()
                .putBoolean(PREF_SERVER_KEEP_ALIVE, false)
                .apply()

            LocalKitchenServer.getInstance(appCtx).stopServer()
            val intent = Intent(appCtx, KitchenServerForegroundService::class.java).apply {
                action = ACTION_STOP
            }
            try {
                appCtx.stopService(intent)
            } catch (_: Exception) {}
        }
    }

    private var wakeLock: PowerManager.WakeLock? = null
    private var wifiLock: WifiManager.WifiLock? = null

    override fun onCreate() {
        super.onCreate()
        createNotificationChannel()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) {
            getSharedPreferences("kitchen_settings", Context.MODE_PRIVATE)
                .edit()
                .putBoolean(PREF_SERVER_KEEP_ALIVE, false)
                .apply()
            LocalKitchenServer.getInstance(applicationContext).stopServer()
            releaseLocks()
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                stopForeground(STOP_FOREGROUND_REMOVE)
            } else {
                @Suppress("DEPRECATION")
                stopForeground(true)
            }
            stopSelf()
            return START_NOT_STICKY
        }

        acquireLocks()
        val server = LocalKitchenServer.getInstance(applicationContext)
        server.startServer()
        val ip = server.refreshIpAddress()

        val notification = buildNotification(ip, server.port)
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                startForeground(
                    NOTIFICATION_ID,
                    notification,
                    ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC
                )
            } else {
                startForeground(NOTIFICATION_ID, notification)
            }
        } catch (_: Exception) {
            try {
                startForeground(NOTIFICATION_ID, notification)
            } catch (_: Exception) {}
        }

        return START_STICKY
    }

    override fun onTaskRemoved(rootIntent: Intent?) {
        val keepAlive = getSharedPreferences("kitchen_settings", Context.MODE_PRIVATE)
            .getBoolean(PREF_SERVER_KEEP_ALIVE, false)
        if (keepAlive) {
            try {
                val restartIntent = Intent(applicationContext, KitchenServerForegroundService::class.java).apply {
                    action = ACTION_START
                }
                val piFlags = PendingIntent.FLAG_ONE_SHOT or
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) PendingIntent.FLAG_IMMUTABLE else 0
                val pendingIntent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    PendingIntent.getForegroundService(applicationContext, 8081, restartIntent, piFlags)
                } else {
                    PendingIntent.getService(applicationContext, 8081, restartIntent, piFlags)
                }
                val alarmManager = getSystemService(Context.ALARM_SERVICE) as? AlarmManager
                alarmManager?.set(
                    AlarmManager.ELAPSED_REALTIME_WAKEUP,
                    SystemClock.elapsedRealtime() + 800L,
                    pendingIntent
                )
            } catch (_: Exception) {}
        }
        super.onTaskRemoved(rootIntent)
    }

    override fun onDestroy() {
        val keepAlive = getSharedPreferences("kitchen_settings", Context.MODE_PRIVATE)
            .getBoolean(PREF_SERVER_KEEP_ALIVE, false)
        if (!keepAlive) {
            releaseLocks()
            LocalKitchenServer.getInstance(applicationContext).stopServer()
        }
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    private fun acquireLocks() {
        try {
            if (wakeLock == null) {
                val pm = applicationContext.getSystemService(Context.POWER_SERVICE) as? PowerManager
                wakeLock = pm?.newWakeLock(
                    PowerManager.PARTIAL_WAKE_LOCK,
                    "CibusEdulia::KitchenServerWakeLock"
                )?.apply {
                    setReferenceCounted(false)
                }
            }
            if (wakeLock?.isHeld == false) {
                wakeLock?.acquire()
            }
        } catch (_: Exception) {}

        try {
            if (wifiLock == null) {
                val wm = applicationContext.getSystemService(Context.WIFI_SERVICE) as? WifiManager
                val lockMode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    WifiManager.WIFI_MODE_FULL_LOW_LATENCY
                } else {
                    @Suppress("DEPRECATION")
                    WifiManager.WIFI_MODE_FULL_HIGH_PERF
                }
                wifiLock = wm?.createWifiLock(lockMode, "CibusEdulia::KitchenServerWifiLock")?.apply {
                    setReferenceCounted(false)
                }
            }
            if (wifiLock?.isHeld == false) {
                wifiLock?.acquire()
            }
        } catch (_: Exception) {}
    }

    private fun releaseLocks() {
        try {
            if (wakeLock?.isHeld == true) {
                wakeLock?.release()
            }
        } catch (_: Exception) {}
        try {
            if (wifiLock?.isHeld == true) {
                wifiLock?.release()
            }
        } catch (_: Exception) {}
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Server Cucina in Background",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Mantiene attivo il server Web iOS/Android anche a schermo spento o app chiusa"
                setShowBadge(false)
            }
            val nm = getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
            nm?.createNotificationChannel(channel)
        }
    }

    private fun buildNotification(ip: String, port: Int): Notification {
        val immFlag = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) PendingIntent.FLAG_IMMUTABLE else 0

        val openAppIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val openPendingIntent = PendingIntent.getActivity(this, 0, openAppIntent, immFlag)

        val stopIntent = Intent(this, KitchenServerForegroundService::class.java).apply {
            action = ACTION_STOP
        }
        val stopPendingIntent = PendingIntent.getService(
            this,
            1,
            stopIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or immFlag
        )

        val url = "http://$ip:$port"
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle("🟢 Server Cucina Attivo ($url)")
            .setContentText("Attivo anche a schermo spento • Connetti iPhone/iPad o ESP32")
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setCategory(NotificationCompat.CATEGORY_SERVICE)
            .setContentIntent(openPendingIntent)
            .addAction(android.R.drawable.ic_menu_close_clear_cancel, "Spegni Server", stopPendingIntent)
            .build()
    }
}
