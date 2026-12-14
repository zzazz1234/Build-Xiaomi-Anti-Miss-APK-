package vn.xiaomi.hypernotif

import android.app.Notification
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.PowerManager
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import androidx.core.app.NotificationCompat

class NotifGuardListenerService : NotificationListenerService() {

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        val statusBarNotif = sbn ?: return
        val pkgName = statusBarNotif.packageName ?: return
        if (pkgName == packageName) return

        val prefs = PrefsManager(this)
        if (!prefs.guardedPackages.contains(pkgName)) return

        val extras = statusBarNotif.notification.extras
        val title = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString().orEmpty()
        val text = extras.getCharSequence(Notification.EXTRA_TEXT)?.toString().orEmpty()

        prefs.lastInterceptedApp = "$pkgName (${if (title.isNotBlank()) title else "Thông báo mới"})"

        if (prefs.wakeScreenOnImportant) {
            wakeScreenBriefly()
        }

        if (prefs.mirrorImportantNotifications && title.isNotBlank()) {
            repostHighPriorityHeadsUp(pkgName, title, text)
        }
    }

    @Suppress("DEPRECATION")
    private fun wakeScreenBriefly() {
        try {
            val pm = getSystemService(Context.POWER_SERVICE) as PowerManager
            if (!pm.isInteractive) {
                val wl = pm.newWakeLock(
                    PowerManager.SCREEN_BRIGHT_WAKE_LOCK or PowerManager.ACQUIRE_CAUSES_WAKEUP,
                    "$packageName:NotifScreenWake"
                )
                wl.acquire(3500L)
            }
        } catch (_: Exception) {
        }
    }

    private fun repostHighPriorityHeadsUp(sourcePkg: String, title: String, body: String) {
        val launchIntent = packageManager.getLaunchIntentForPackage(sourcePkg)
            ?: Intent(this, MainActivity::class.java)
        val pi = PendingIntent.getActivity(
            this,
            sourcePkg.hashCode(),
            launchIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(this, HyperKeepService.CHANNEL_URGENT_ALERT)
            .setSmallIcon(R.drawable.ic_shield_notif)
            .setContentTitle(title)
            .setContentText(body.ifBlank { "Bạn có thông báo mới từ $sourcePkg" })
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_MESSAGE)
            .setAutoCancel(true)
            .setContentIntent(pi)
            .build()

        val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        nm.notify(sourcePkg.hashCode(), notification)
    }
}
