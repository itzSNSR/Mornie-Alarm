package com.mornie.alarm.core

import android.content.Context
import android.text.format.DateFormat
import com.mornie.alarm.BuildConfig
import com.mornie.alarm.alarm.AlarmScheduler
import com.mornie.alarm.data.BedtimeScheduleEntity
import com.mornie.alarm.data.MornieDatabase
import com.mornie.alarm.data.MotivationMessageEntity
import com.mornie.alarm.data.SettingsRepository
import com.mornie.alarm.update.UpdateCheckWorker
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/**
 * Small, explicit service container. Mornie deliberately avoids a DI framework:
 * the graph is tiny and every dependency is created once per process.
 */
class AppContainer(val context: Context) {

    val db: MornieDatabase by lazy { MornieDatabase.get(context) }
    val settings: SettingsRepository by lazy { SettingsRepository(context) }
    val scheduler: AlarmScheduler by lazy { AlarmScheduler(context) }
    val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    suspend fun is24Hour(): Boolean = when (settings.current().timeFormat) {
        "24" -> true
        "12" -> false
        else -> DateFormat.is24HourFormat(context)
    }

    /** Seed built-in content and repair scheduling. Runs once per process start. */
    suspend fun bootstrap() {
        seedMotivation()
        ensureBedtimeRow()
        runCatching {
            scheduler.rescheduleAll(db.alarmDao(), db.habitDao())
        }
        runCatching {
            if (BuildConfig.DISTRIBUTION_CHANNEL == "github" && settings.current().autoUpdateCheck) {
                UpdateCheckWorker.schedule(context)
            } else {
                UpdateCheckWorker.cancel(context)
            }
        }
    }

    private suspend fun ensureBedtimeRow() {
        if (db.bedtimeDao().get() == null) {
            db.bedtimeDao().upsert(BedtimeScheduleEntity())
        }
    }

    private suspend fun seedMotivation() {
        val dao = db.motivationDao()
        if (dao.count() > 0) return
        val builtIn = listOf(
            "You don't have to win the whole day. Just the next small thing.",
            "A slow start is still a start.",
            "The morning belongs to you — not to your inbox.",
            "Breathe in. You are allowed to take your time.",
            "One kind choice for yourself today counts.",
            "You are building a life, not racing through one.",
            "Today can be gentle and still be good.",
            "Small steps, repeated, become who you are.",
            "Whatever yesterday was, today is new.",
            "Drink some water. Stretch. Begin.",
            "You have done hard things before.",
            "Progress is quiet. Keep going anyway.",
        )
        dao.insertAll(builtIn.mapIndexed { index, text ->
            MotivationMessageEntity(text = text, orderIndex = index, builtIn = true)
        })
    }

    fun startBootstrap() {
        appScope.launch { runCatching { bootstrap() } }
    }
}
