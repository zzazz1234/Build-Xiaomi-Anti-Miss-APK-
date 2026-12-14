package vn.xiaomi.hypernotif

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.widget.Button
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import com.google.android.material.switchmaterial.SwitchMaterial
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class MainActivity : AppCompatActivity() {

    private lateinit var prefs: PrefsManager
    private lateinit var tvRomInfo: TextView
    private lateinit var tvHeartbeatStatus: TextView
    private lateinit var tvPermChecklist: TextView
    private lateinit var switchService: SwitchMaterial
    private lateinit var switchWakeLock: SwitchMaterial

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)
        prefs = PrefsManager(this)

        tvRomInfo = findViewById(R.id.tvRomInfo)
        tvHeartbeatStatus = findViewById(R.id.tvHeartbeatStatus)
        tvPermChecklist = findViewById(R.id.tvPermChecklist)
        switchService = findViewById(R.id.switchService)
        switchWakeLock = findViewById(R.id.switchWakeLock)

        requestPostNotificationsIfNeeded()

        switchService.isChecked = prefs.isServiceEnabled
        switchService.setOnCheckedChangeListener { _, isChecked ->
            prefs.isServiceEnabled = isChecked
            if (isChecked) {
                HyperKeepService.start(this)
            } else {
                startService(Intent(this, HyperKeepService::class.java).apply {
                    action = HyperKeepService.ACTION_STOP
                })
            }
            refreshStatusUI()
        }

        switchWakeLock.isChecked = prefs.useWakeLock
        switchWakeLock.setOnCheckedChangeListener { _, isChecked ->
            prefs.useWakeLock = isChecked
            if (prefs.isServiceEnabled) {
                HyperKeepService.start(this)
            }
        }

        findViewById<Button>(R.id.btnPingNow).setOnClickListener {
            val intent = Intent(this, HyperKeepService::class.java).apply {
                action = HyperKeepService.ACTION_PING_NOW
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                startForegroundService(intent)
            } else {
                startService(intent)
            }
            tvHeartbeatStatus.postDelayed({ refreshStatusUI() }, 1200L)
        }

        findViewById<Button>(R.id.btnAutoStart).setOnClickListener {
            MiuiPermissionHelper.openAutoStartSettings(this)
        }
        findViewById<Button>(R.id.btnBatterySaver).setOnClickListener {
            MiuiPermissionHelper.openMiuiBatterySaverSettings(this)
        }
        findViewById<Button>(R.id.btnOtherPerms).setOnClickListener {
            MiuiPermissionHelper.openMiuiOtherPermissions(this)
        }
        findViewById<Button>(R.id.btnIgnoreDoze).setOnClickListener {
            MiuiPermissionHelper.openAndroidIgnoreBatteryDialog(this)
        }
        findViewById<Button>(R.id.btnNotifListener).setOnClickListener {
            MiuiPermissionHelper.openNotificationListenerSettings(this)
        }

        if (prefs.isServiceEnabled) {
            HyperKeepService.start(this)
        }
    }

    override fun onResume() {
        super.onResume()
        refreshStatusUI()
    }

    private fun refreshStatusUI() {
        val romLabel = MiuiPermissionHelper.getXiaomiRomLabel()
        tvRomInfo.text = "Thiết bị: $romLabel · Chu kỳ ping: ${prefs.heartbeatIntervalMs / 1000}s"

        val timeText = if (prefs.lastPingTimeMillis > 0) {
            SimpleDateFormat("HH:mm:ss", Locale.getDefault()).format(Date(prefs.lastPingTimeMillis))
        } else {
            "Chưa chạy"
        }
        val latencyText = if (prefs.lastPingLatencyMs >= 0) "${prefs.lastPingLatencyMs} ms" else "Timeout"
        tvHeartbeatStatus.text = "Trạng thái: ${if (prefs.isServiceEnabled) "Đang bảo vệ" else "Đã tắt"}\n" +
            "FCM 5228: $latencyText · Lần cuối: $timeText · Tổng ping: ${prefs.heartbeatCount}\n" +
            "Thông báo gần nhất: ${prefs.lastInterceptedApp}"

        val notifOk = MiuiPermissionHelper.areNotificationsEnabled(this)
        val dozeOk = MiuiPermissionHelper.isIgnoringBatteryOptimizations(this)
        val listenerOk = MiuiPermissionHelper.isNotificationListenerEnabled(this)

        tvPermChecklist.text = buildString {
            appendLine(if (notifOk) "[OK] Quyền hiển thị thông báo" else "[THIẾU] Quyền hiển thị thông báo")
            appendLine(if (dozeOk) "[OK] Miễn tối ưu hóa pin Android" else "[THIẾU] Chưa miễn tối ưu hóa pin")
            append(if (listenerOk) "[OK] Notification Listener đang bật" else "[TÙY CHỌN] Chưa bật Notification Listener")
        }
    }

    private fun requestPostNotificationsIfNeeded() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS)
                != PackageManager.PERMISSION_GRANTED
            ) {
                ActivityCompat.requestPermissions(this, arrayOf(Manifest.permission.POST_NOTIFICATIONS), 101)
            }
        }
    }
}
