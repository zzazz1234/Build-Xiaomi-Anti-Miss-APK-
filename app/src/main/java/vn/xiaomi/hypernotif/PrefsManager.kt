package vn.xiaomi.hypernotif

import android.content.Context
import android.content.SharedPreferences

class PrefsManager(context: Context) {
    private val prefs: SharedPreferences =
        context.getSharedPreferences("hypernotif_prefs", Context.MODE_PRIVATE)

    var isServiceEnabled: Boolean
        get() = prefs.getBoolean("service_enabled", true)
        set(value) = prefs.edit().putBoolean("service_enabled", value).apply()

    var useWakeLock: Boolean
        get() = prefs.getBoolean("use_wakelock", true)
        set(value) = prefs.edit().putBoolean("use_wakelock", value).apply()

    var useWifiLock: Boolean
        get() = prefs.getBoolean("use_wifilock", true)
        set(value) = prefs.edit().putBoolean("use_wifilock", value).apply()

    var mirrorImportantNotifications: Boolean
        get() = prefs.getBoolean("mirror_notifs", true)
        set(value) = prefs.edit().putBoolean("mirror_notifs", value).apply()

    var wakeScreenOnImportant: Boolean
        get() = prefs.getBoolean("wake_screen", false)
        set(value) = prefs.edit().putBoolean("wake_screen", value).apply()

    var heartbeatIntervalMs: Long
        get() = prefs.getLong("heartbeat_interval_ms", 300000L)
        set(value) = prefs.edit().putLong("heartbeat_interval_ms", value).apply()

    var heartbeatCount: Long
        get() = prefs.getLong("heartbeat_count", 0L)
        set(value) = prefs.edit().putLong("heartbeat_count", value).apply()

    var lastPingLatencyMs: Long
        get() = prefs.getLong("last_ping_ms", -1L)
        set(value) = prefs.edit().putLong("last_ping_ms", value).apply()

    var lastPingTimeMillis: Long
        get() = prefs.getLong("last_ping_time", 0L)
        set(value) = prefs.edit().putLong("last_ping_time", value).apply()

    var lastInterceptedApp: String
        get() = prefs.getString("last_intercepted_app", "Chưa có") ?: "Chưa có"
        set(value) = prefs.edit().putString("last_intercepted_app", value).apply()

    var guardedPackages: Set<String>
        get() = prefs.getStringSet("guarded_packages", DEFAULT_GUARDED_PACKAGES) ?: DEFAULT_GUARDED_PACKAGES
        set(value) = prefs.edit().putStringSet("guarded_packages", value).apply()

    companion object {
        val DEFAULT_GUARDED_PACKAGES = setOf(
        "com.zing.zalo",
        "com.facebook.orca",
        "org.telegram.messenger",
        "com.google.android.gm",
        "com.google.android.gms"
        )
    }
}
