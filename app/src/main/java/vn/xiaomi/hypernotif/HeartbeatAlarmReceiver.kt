package vn.xiaomi.hypernotif

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

class HeartbeatAlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        val prefs = PrefsManager(context)
        if (prefs.isServiceEnabled) {
            val pingIntent = Intent(context, HyperKeepService::class.java).apply {
                action = HyperKeepService.ACTION_PING_NOW
            }
            try {
                context.startForegroundService(pingIntent)
            } catch (_: Exception) {
                HyperKeepService.start(context)
            }
        }
    }
}
