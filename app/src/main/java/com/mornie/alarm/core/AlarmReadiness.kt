package com.mornie.alarm.core

import android.Manifest
import android.app.AlarmManager
import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import android.provider.Settings
import androidx.core.content.ContextCompat

/**
 * The five capabilities Mornie needs before it can promise a reliable alarm.
 *
 * A check is only marked applicable when the running Android version actually
 * exposes it. That avoids an impossible gate on older devices.
 */
data class ReadinessItem(
    val id: String,
    val title: String,
    val description: String,
    val granted: Boolean,
    val applicable: Boolean,
    val actionLabel: String,
)

data class AlarmReadiness(val items: List<ReadinessItem>) {
    val applicable: List<ReadinessItem> get() = items.filter { it.applicable }
    val grantedCount: Int get() = applicable.count { it.granted }
    val totalCount: Int get() = applicable.size
    val ready: Boolean get() = applicable.all { it.granted }
    fun item(id: String): ReadinessItem? = items.firstOrNull { it.id == id }
}

object AlarmPermissions {

    const val EXACT = "exact"
    const val BATTERY = "battery"
    const val NOTIFICATIONS = "notifications"
    const val FULL_SCREEN = "full_screen"
    const val OVERLAY = "overlay"

    fun evaluate(context: Context): AlarmReadiness {
        val paletteHints = false
        val exactApplicable = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
        val exactGranted = !exactApplicable ||
            (context.getSystemService(AlarmManager::class.java)?.canScheduleExactAlarms() == true)

        val batteryGranted = batteryExempt(context)
        val notificationsGranted = Notifications.canPost(context)
        val fullScreenApplicable = Build.VERSION.SDK_INT >= 34
        val fullScreenGranted = !fullScreenApplicable || canUseFullScreen(context)
        val overlayGranted = Settings.canDrawOverlays(context)

        return AlarmReadiness(
            listOf(
                ReadinessItem(
                    id = BATTERY,
                    title = "Unrestricted battery",
                    description = "Stop Android from delaying Mornie when the screen is off.",
                    granted = batteryGranted,
                    applicable = true,
                    actionLabel = if (batteryGranted) "Allowed" else "Allow",
                ),
                ReadinessItem(
                    id = EXACT,
                    title = "Alarms & reminders",
                    description = "Schedule the alarm at the exact minute you chose.",
                    granted = exactGranted,
                    applicable = exactApplicable,
                    actionLabel = if (exactGranted) "Allowed" else "Allow",
                ),
                ReadinessItem(
                    id = NOTIFICATIONS,
                    title = "Notifications",
                    description = "Show ringing alarms, snoozes, timers and reminders.",
                    granted = notificationsGranted,
                    applicable = true,
                    actionLabel = if (notificationsGranted) "Allowed" else "Allow",
                ),
                ReadinessItem(
                    id = FULL_SCREEN,
                    title = "Full-screen alarms",
                    description = "Open the ringing screen over the lock screen.",
                    granted = fullScreenGranted,
                    applicable = fullScreenApplicable,
                    actionLabel = if (fullScreenGranted) "Allowed" else "Allow",
                ),
                ReadinessItem(
                    id = OVERLAY,
                    title = "Display over other apps",
                    description = "Show alarm controls if another app is open and Android blocks the full screen.",
                    granted = overlayGranted,
                    applicable = true,
                    actionLabel = if (overlayGranted) "Allowed" else "Allow",
                ),
            ),
        )
    }

    fun batteryExempt(context: Context): Boolean =
        context.getSystemService(PowerManager::class.java)
            ?.isIgnoringBatteryOptimizations(context.packageName) == true

    fun canUseFullScreen(context: Context): Boolean {
        if (Build.VERSION.SDK_INT < 34) return true
        val manager = context.getSystemService(NotificationManager::class.java) ?: return false
        return manager.canUseFullScreenIntent()
    }

    fun notificationsPermissionGranted(context: Context): Boolean =
        Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
            PackageManager.PERMISSION_GRANTED

    fun exactAlarmSettingsIntent(context: Context): Intent =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, packageUri(context))
        } else {
            appDetailsIntent(context)
        }

    fun fullScreenSettingsIntent(context: Context): Intent =
        if (Build.VERSION.SDK_INT >= 34) {
            Intent(Settings.ACTION_MANAGE_APP_USE_FULL_SCREEN_INTENT, packageUri(context))
        } else {
            appDetailsIntent(context)
        }

    fun overlaySettingsIntent(context: Context): Intent =
        Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, packageUri(context))

    fun batterySettingsIntent(context: Context): Intent =
        Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS, packageUri(context))

    fun batterySettingsListIntent(): Intent =
        Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)

    fun notificationSettingsIntent(context: Context): Intent =
        Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
            putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
        }

    fun appDetailsIntent(context: Context): Intent =
        Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, packageUri(context))

    private fun packageUri(context: Context): Uri = Uri.parse("package:${context.packageName}")
}
