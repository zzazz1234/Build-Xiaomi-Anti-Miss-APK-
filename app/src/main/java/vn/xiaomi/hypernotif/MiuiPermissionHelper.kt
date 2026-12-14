package vn.xiaomi.hypernotif

import android.annotation.SuppressLint
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import android.provider.Settings
import android.widget.Toast
import androidx.core.app.NotificationManagerCompat

object MiuiPermissionHelper {

    fun isXiaomiDevice(): Boolean {
        val m = Build.MANUFACTURER.lowercase()
        val b = Build.BRAND.lowercase()
        return m.contains("xiaomi") || m.contains("redmi") || m.contains("poco") ||
            b.contains("xiaomi") || b.contains("redmi") || b.contains("poco")
    }

    @SuppressLint("PrivateApi")
    fun getSystemProperty(key: String): String {
        return try {
            val clazz = Class.forName("android.os.SystemProperties")
            val getMethod = clazz.getMethod("get", String::class.java, String::class.java)
            getMethod.invoke(null, key, "") as String
        } catch (_: Exception) {
            ""
        }
    }

    fun getXiaomiRomLabel(): String {
        val hyperOs = getSystemProperty("ro.mi.os.version.name")
        val miui = getSystemProperty("ro.miui.ui.version.name")
        return when {
            hyperOs.isNotBlank() -> "HyperOS $hyperOs"
            miui.isNotBlank() -> "MIUI $miui"
            else -> "${Build.MANUFACTURER} Android ${Build.VERSION.RELEASE}"
        }
    }

    fun isIgnoringBatteryOptimizations(context: Context): Boolean {
        val pm = context.getSystemService(Context.POWER_SERVICE) as PowerManager
        return pm.isIgnoringBatteryOptimizations(context.packageName)
    }

    fun isNotificationListenerEnabled(context: Context): Boolean {
        val flat = Settings.Secure.getString(context.contentResolver, "enabled_notification_listeners")
        return !flat.isNullOrBlank() && flat.contains(context.packageName)
    }

    fun areNotificationsEnabled(context: Context): Boolean {
        return NotificationManagerCompat.from(context).areNotificationsEnabled()
    }

    fun openAutoStartSettings(context: Context) {
        val intents = listOf(
            Intent().setComponent(
                ComponentName("com.miui.securitycenter", "com.miui.permcenter.autostart.AutoStartManagementActivity")
            ),
            Intent("miui.intent.action.OP_AUTO_START").addCategory(Intent.CATEGORY_DEFAULT)
        )
        launchFirstAvailable(context, intents, "Không mở được mục Tự khởi chạy, hãy mở Bảo mật -> Quyền -> Tự khởi chạy.")
    }

    fun openMiuiBatterySaverSettings(context: Context) {
        val appLabel = context.applicationInfo.loadLabel(context.packageManager).toString()
        val intents = listOf(
            Intent().apply {
                component = ComponentName("com.miui.powerkeeper", "com.miui.powerkeeper.ui.HiddenAppsConfigActivity")
                putExtra("package_name", context.packageName)
                putExtra("package_label", appLabel)
            },
            Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS).apply {
                data = Uri.parse("package:${context.packageName}")
            }
        )
        launchFirstAvailable(context, intents, "Hãy vào Thông tin ứng dụng -> Tiết kiệm pin -> Không hạn chế.")
    }

    fun openMiuiOtherPermissions(context: Context) {
        val intents = listOf(
            Intent("miui.intent.action.APP_PERM_EDITOR").apply {
                setClassName("com.miui.securitycenter", "com.miui.permcenter.permissions.PermissionsEditorActivity")
                putExtra("extra_pkgname", context.packageName)
            },
            Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                data = Uri.parse("package:${context.packageName}")
            }
        )
        launchFirstAvailable(context, intents, "Không mở được Trình chỉnh sửa quyền MIUI.")
    }

    fun openAndroidIgnoreBatteryDialog(context: Context) {
        try {
            val intent = Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS).apply {
                data = Uri.parse("package:${context.packageName}")
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        } catch (_: Exception) {
            openMiuiBatterySaverSettings(context)
        }
    }

    fun openNotificationListenerSettings(context: Context) {
        val intent = Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    }

    private fun launchFirstAvailable(context: Context, intents: List<Intent>, fallbackMsg: String) {
        for (intent in intents) {
            try {
                intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                context.startActivity(intent)
                return
            } catch (_: Exception) {
            }
        }
        Toast.makeText(context, fallbackMsg, Toast.LENGTH_LONG).show()
    }
}
