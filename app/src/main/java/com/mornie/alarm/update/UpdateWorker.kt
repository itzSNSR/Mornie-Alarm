package com.mornie.alarm.update

import android.content.Context
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.mornie.alarm.BuildConfig
import com.mornie.alarm.MainActivity
import com.mornie.alarm.MornieApp
import com.mornie.alarm.R
import com.mornie.alarm.core.Channels
import com.mornie.alarm.core.NotificationIds
import com.mornie.alarm.core.Notifications
import androidx.core.app.NotificationCompat
import java.util.concurrent.TimeUnit

/**
 * Deferrable daily check for the GitHub build. It never downloads an APK on its own;
 * the user sees a notification and chooses what to do.
 */
class UpdateCheckWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        val app = applicationContext as? MornieApp ?: return Result.success()
        val settings = app.container.settings.current()
        if (!settings.autoUpdateCheck) return Result.success()
        if (BuildConfig.DISTRIBUTION_CHANNEL != "github") return Result.success()
        val result = UpdateChecker.check(applicationContext, settings.updateChannel == "BETA")
        app.container.settings.setLastUpdateCheck(System.currentTimeMillis())
        result.onSuccess { info ->
            if (info != null) {
                val content = Notifications.contentIntent(applicationContext, "updates")
                val notification = NotificationCompat.Builder(applicationContext, Channels.UPDATES)
                    .setSmallIcon(R.drawable.ic_stat_download)
                    .setContentTitle("Mornie ${info.versionName} is available")
                    .setContentText("Tap to review and install the update.")
                    .setStyle(NotificationCompat.BigTextStyle().bigText(info.changelog.take(400)))
                    .setAutoCancel(true)
                    .setContentIntent(content)
                    .build()
                Notifications.show(applicationContext, NotificationIds.UPDATE, notification)
            }
        }
        return Result.success()
    }

    companion object {
        private const val UNIQUE_NAME = "mornie-update-check"

        fun schedule(context: Context) {
            val request = PeriodicWorkRequestBuilder<UpdateCheckWorker>(1, TimeUnit.DAYS)
                .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build())
                .build()
            WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                UNIQUE_NAME,
                ExistingPeriodicWorkPolicy.UPDATE,
                request,
            )
        }

        fun cancel(context: Context) {
            WorkManager.getInstance(context).cancelUniqueWork(UNIQUE_NAME)
        }
    }
}
