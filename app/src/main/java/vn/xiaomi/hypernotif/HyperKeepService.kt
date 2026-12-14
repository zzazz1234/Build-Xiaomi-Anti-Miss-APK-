package vn.xiaomi.hypernotif

import android.app.AlarmManager
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.net.wifi.WifiManager
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import android.os.SystemClock
import androidx.core.app.NotificationCompat
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.net.InetSocketAddress
import java.net.Socket

class HyperKeepService : Service() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var heartbeatJob: Job? = null
    private var wakeLock: PowerManager.WakeLock? = null
    private var wifiLock: WifiManager.WifiLock? = null
    private lateinit var prefs: PrefsManager

    override fun onCreate() {
        super.onCreate()
        prefs = PrefsManager(this)
        createNotificationChannels()
        startForeground(NOTIFICATION_ID, buildStatusNotification("Đang bảo vệ kết nối thông báo"))
        acquireLocksIfEnabled()
        startHeartbeatLoop()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) {
            prefs.isServiceEnabled = false
            stopSelf()
            return START_NOT_STICKY
        }
        if (intent?.action == ACTION_PING_NOW) {
            serviceScope.launch {
                runFcmHeartbeatProbe()
            }
        }
        prefs.isServiceEnabled = true
        return START_STICKY
    }

    override fun onTaskRemoved(rootIntent: Intent?) {
        if (prefs.isServiceEnabled) {
            scheduleExactWatchdog(this, 1500L)
        }
        super.onTaskRemoved(rootIntent)
    }

    override fun onDestroy() {
        heartbeatJob?.cancel()
        serviceScope.cancel()
        releaseLocks()
        if (prefs.isServiceEnabled) {
            scheduleExactWatchdog(this, 3000L)
        }
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    private fun acquireLocksIfEnabled() {
        if (prefs.useWakeLock) {
            val pm = getSystemService(Context.POWER_SERVICE) as PowerManager
            wakeLock = pm.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "$packageName:HyperKeepWakeLock").apply {
                setReferenceCounted(false)
                acquire(12 * 60 * 60 * 1000L)
            }
        }
        if (prefs.useWifiLock) {
            val wm = applicationContext.getSystemService(Context.WIFI_SERVICE) as WifiManager
            val mode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                WifiManager.WIFI_MODE_FULL_LOW_LATENCY
            } else {
                @Suppress("DEPRECATION")
                WifiManager.WIFI_MODE_FULL_HIGH_PERF
            }
            wifiLock = wm.createWifiLock(mode, "$packageName:HyperKeepWifiLock").apply {
                setReferenceCounted(false)
                acquire()
            }
        }
    }

    private fun releaseLocks() {
        try {
            if (wakeLock?.isHeld == true) wakeLock?.release()
            if (wifiLock?.isHeld == true) wifiLock?.release()
        } catch (_: Exception) {
        }
    }

    private fun startHeartbeatLoop() {
        heartbeatJob?.cancel()
        heartbeatJob = serviceScope.launch {
            while (isActive) {
                runFcmHeartbeatProbe()
                val interval = prefs.heartbeatIntervalMs.coerceAtLeast(30_000L)
                scheduleExactWatchdog(this@HyperKeepService, interval + 15_000L)
                delay(interval)
            }
        }
    }

    private fun runFcmHeartbeatProbe() {
        val latency = probeTcpEndpoint("mtalk.google.com", 5228)
            ?: probeTcpEndpoint("alt1-mtalk.google.com", 5228)
            ?: -1L

        // Nhắc GMS gửi gói MCS/GTALK heartbeat (chỉ hoạt động nếu ROM không chặn implicit broadcast)
        try {
            sendBroadcast(Intent("com.google.android.intent.action.GTALK_HEARTBEAT"))
            sendBroadcast(Intent("com.google.android.intent.action.MCS_HEARTBEAT"))
        } catch (_: Exception) {
        }

        prefs.heartbeatCount = prefs.heartbeatCount + 1
        prefs.lastPingLatencyMs = latency
        prefs.lastPingTimeMillis = System.currentTimeMillis()

        val statusText = if (latency >= 0) {
            "FCM 5228: ${latency}ms · Đã gửi #${prefs.heartbeatCount}"
        } else {
            "Mất kết nối tới mtalk.google.com:5228 · Đang giữ tiến trình"
        }

        val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        nm.notify(NOTIFICATION_ID, buildStatusNotification(statusText))
    }

    private fun probeTcpEndpoint(host: String, port: Int): Long? {
        val start = SystemClock.elapsedRealtime()
        return try {
            Socket().use { socket ->
                socket.connect(InetSocketAddress(host, port), 4500)
                SystemClock.elapsedRealtime() - start
            }
        } catch (_: Exception) {
            null
        }
    }

    private fun buildStatusNotification(contentText: String): Notification {
        val launchIntent = Intent(this, MainActivity::class.java)
        val pendingIntent = PendingIntent.getActivity(
            this,
            0,
            launchIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        return NotificationCompat.Builder(this, CHANNEL_KEEPALIVE)
            .setSmallIcon(R.drawable.ic_shield_notif)
            .setContentTitle(getString(R.string.app_name))
            .setContentText(contentText)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setSilent(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setContentIntent(pendingIntent)
            .build()
    }

    private fun createNotificationChannels() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            val keepAlive = NotificationChannel(
                CHANNEL_KEEPALIVE,
                "Dịch vụ giữ kết nối thông báo",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Giữ tiến trình chạy nền trên Xiaomi HyperOS / MIUI"
                setShowBadge(false)
            }
            val alertChannel = NotificationChannel(
                CHANNEL_URGENT_ALERT,
                "Cảnh báo thông báo ưu tiên cao",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Nhắc lại thông báo quan trọng từ các ứng dụng được bảo vệ"
                enableVibration(true)
            }
            nm.createNotificationChannel(keepAlive)
            nm.createNotificationChannel(alertChannel)
        }
    }

    companion object {
        const val CHANNEL_KEEPALIVE = "hypernotif_keepalive"
        const val CHANNEL_URGENT_ALERT = "hypernotif_alert"
        const val NOTIFICATION_ID = 1001
        const val ACTION_STOP = "vn.xiaomi.hypernotif.ACTION_STOP"
        const val ACTION_PING_NOW = "vn.xiaomi.hypernotif.ACTION_PING_NOW"

        fun start(context: Context) {
            val intent = Intent(context, HyperKeepService::class.java)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(intent)
            } else {
                context.startService(intent)
            }
        }

        fun scheduleExactWatchdog(context: Context, delayMs: Long) {
            val am = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
            val intent = Intent(context, HeartbeatAlarmReceiver::class.java)
            val pi = PendingIntent.getBroadcast(
                context,
                2001,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            val triggerAt = SystemClock.elapsedRealtime() + delayMs
            try {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && !am.canScheduleExactAlarms()) {
                    am.setAndAllowWhileIdle(AlarmManager.ELAPSED_REALTIME_WAKEUP, triggerAt, pi)
                } else {
                    am.setExactAndAllowWhileIdle(AlarmManager.ELAPSED_REALTIME_WAKEUP, triggerAt, pi)
                }
            } catch (_: SecurityException) {
                am.setAndAllowWhileIdle(AlarmManager.ELAPSED_REALTIME_WAKEUP, triggerAt, pi)
            }
        }
    }
}
