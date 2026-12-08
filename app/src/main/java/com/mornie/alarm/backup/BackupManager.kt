package com.mornie.alarm.backup

import android.content.Context
import android.net.Uri
import com.mornie.alarm.data.AlarmEntity
import com.mornie.alarm.data.BedtimeScheduleEntity
import com.mornie.alarm.data.FocusProfileEntity
import com.mornie.alarm.data.HabitCompletionEntity
import com.mornie.alarm.data.HabitEntity
import com.mornie.alarm.data.MediaAssetEntity
import com.mornie.alarm.data.MornieDatabase
import com.mornie.alarm.data.MotivationMessageEntity
import com.mornie.alarm.data.RegisteredCodeEntity
import com.mornie.alarm.data.TimerPresetEntity
import com.mornie.alarm.data.WidgetConfigEntity
import com.mornie.alarm.data.WorldClockCityEntity
import kotlinx.coroutines.flow.first
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.io.BufferedInputStream
import java.io.BufferedOutputStream
import java.io.File
import java.io.InputStream
import java.io.OutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

private const val BACKUP_VERSION = 1
private const val MAX_ENTRY_BYTES = 8L * 1024 * 1024
private const val MAX_TOTAL_BYTES = 120L * 1024 * 1024
private const val MAX_ENTRIES = 2000

@Serializable
data class BackupAlarm(
    val hour: Int, val minute: Int, val label: String, val kind: String,
    val repeatMask: Int, val repeatType: String, val specificDateEpochDay: Long? = null,
    val soundUri: String? = null, val fallbackSoundUri: String? = null,
    val volume: Float = 0.8f, val gradualVolume: Boolean = true, val vibrate: Boolean = true,
    val snoozeEnabled: Boolean = true, val snoozeMinutes: Int = 5, val maxSnoozes: Int = 3,
    val missionsJson: String = "[]", val wallpaperRef: String? = null,
    val wallpaperDim: Float = 0f, val upcomingMinutes: Int = 10,
    val motivationalText: String = "",
)

@Serializable
data class BackupHabit(
    val title: String, val description: String = "", val icon: String = "water",
    val color: String = "mint", val times: String = "09:00", val daysMask: Int = 127,
    val soundMode: String = "SHORT", val soundUri: String? = null, val soundSeconds: Int = 3,
    val vibrate: Boolean = true, val trackCompletions: Boolean = false,
    val dailyTarget: Int = 1, val showStreak: Boolean = false,
    val completions: List<BackupCompletion> = emptyList(),
)

@Serializable
data class BackupCompletion(val epochDay: Long, val count: Int = 1, val skipped: Boolean = false)

@Serializable
data class BackupCity(val zoneId: String, val cityName: String, val country: String = "", val orderIndex: Int = 0)

@Serializable
data class BackupFocusProfile(
    val name: String, val durationMinutes: Int = 30, val blockedPackages: String = "",
    val breakMinutes: Int = 5, val allowBreaks: Boolean = true, val blockApps: Boolean = false,
    val message: String = "Make space for what matters.",
)

@Serializable
data class BackupPayload(
    val schema: Int = BACKUP_VERSION,
    val createdAt: Long = System.currentTimeMillis(),
    val appVersion: String = "",
    val alarms: List<BackupAlarm> = emptyList(),
    val habits: List<BackupHabit> = emptyList(),
    val cities: List<BackupCity> = emptyList(),
    val timerPresets: List<TimerPresetEntity> = emptyList(),
    val motivation: List<String> = emptyList(),
    val focusProfiles: List<BackupFocusProfile> = emptyList(),
    val bedtime: BedtimeScheduleEntity? = null,
    val codes: List<RegisteredCodeEntity> = emptyList(),
    val widgetConfigs: List<WidgetConfigEntity> = emptyList(),
    val media: List<MediaAssetEntity> = emptyList(),
)

data class BackupPreview(
    val alarms: Int,
    val habits: Int,
    val cities: Int,
    val focusProfiles: Int,
    val mediaFiles: Int,
    val createdAt: Long,
    val appVersion: String,
)

data class BackupResult(val preview: BackupPreview, val restored: Boolean)

/**
 * Local-only backup. The archive is a plain ZIP containing backup.json and optional
 * media files. Import is defensive: entry names are sanitised, sizes are bounded,
 * JSON is parsed (never executed), and imported alarms are disabled until reviewed.
 */
class BackupManager(private val context: Context) {

    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true; prettyPrint = false }

    suspend fun export(uri: Uri, includeMedia: Boolean): BackupPreview {
        val db = MornieDatabase.get(context)
        val alarms = db.alarmDao().all().map { alarm ->
            BackupAlarm(
                hour = alarm.hour, minute = alarm.minute, label = alarm.label, kind = alarm.kind,
                repeatMask = alarm.repeatMask, repeatType = alarm.repeatType,
                specificDateEpochDay = alarm.specificDateEpochDay, soundUri = alarm.soundUri,
                fallbackSoundUri = alarm.fallbackSoundUri, volume = alarm.volume,
                gradualVolume = alarm.gradualVolume, vibrate = alarm.vibrate,
                snoozeEnabled = alarm.snoozeEnabled, snoozeMinutes = alarm.snoozeMinutes,
                maxSnoozes = alarm.maxSnoozes, missionsJson = alarm.missionsJson,
                wallpaperRef = alarm.wallpaperRef, wallpaperDim = alarm.wallpaperDim,
                upcomingMinutes = alarm.upcomingMinutes, motivationalText = alarm.motivationalText,
            )
        }
        val completions = db.habitCompletionDao().all()
        val habits = db.habitDao().observeAllOnceSnapshot().map { habit ->
            BackupHabit(
                title = habit.title, description = habit.description, icon = habit.icon,
                color = habit.color, times = habit.times, daysMask = habit.daysMask,
                soundMode = habit.soundMode, soundUri = habit.soundUri,
                soundSeconds = habit.soundSeconds, vibrate = habit.vibrate,
                trackCompletions = habit.trackCompletions, dailyTarget = habit.dailyTarget,
                showStreak = habit.showStreak,
                completions = completions.filter { it.habitId == habit.id }.map {
                    BackupCompletion(it.epochDay, it.count, it.skipped)
                },
            )
        }
        val customMessages = db.motivationDao().observeAllOnceSnapshot().filter { !it.builtIn }.map { it.text }
        val payload = BackupPayload(
            appVersion = com.mornie.alarm.BuildConfig.VERSION_NAME,
            alarms = alarms,
            habits = habits,
            cities = db.worldClockDao().all().map { BackupCity(it.zoneId, it.cityName, it.country, it.orderIndex) },
            timerPresets = kotlinx.coroutines.flow.first(db.timerDao().observePresets()),
            motivation = customMessages,
            focusProfiles = db.focusDao().observeProfilesOnceSnapshot().map {
                BackupFocusProfile(it.name, it.durationMinutes, it.blockedPackages, it.breakMinutes, it.allowBreaks, it.blockApps, it.message)
            },
            bedtime = db.bedtimeDao().get(),
            codes = db.codeDao().all(),
            widgetConfigs = db.widgetDao().all(),
            media = db.mediaDao().all(),
        )
        val mediaFiles = if (includeMedia) collectMediaFiles(payload) else emptyList()

        context.contentResolver.openOutputStream(uri)?.use { stream ->
            writeArchive(stream, payload, mediaFiles)
        } ?: error("Could not open the selected file")

        return BackupPreview(
            alarms = payload.alarms.size,
            habits = payload.habits.size,
            cities = payload.cities.size,
            focusProfiles = payload.focusProfiles.size,
            mediaFiles = mediaFiles.size,
            createdAt = payload.createdAt,
            appVersion = payload.appVersion,
        )
    }

    fun inspect(uri: Uri): BackupPreview {
        val (payload, entries) = readArchive(uri)
        return BackupPreview(
            alarms = payload.alarms.size,
            habits = payload.habits.size,
            cities = payload.cities.size,
            focusProfiles = payload.focusProfiles.size,
            mediaFiles = entries.count { it.first.startsWith("media/") },
            createdAt = payload.createdAt,
            appVersion = payload.appVersion,
        )
    }

    suspend fun restore(uri: Uri): BackupResult {
        val (payload, entries) = readArchive(uri)
        if (payload.schema != BACKUP_VERSION) error("Unsupported backup version")
        val db = MornieDatabase.get(context)

        // Media is restored first so alarm references can be rewritten to the new paths.
        val restoredPaths = mutableMapOf<String, String>()
        entries.filter { it.first.startsWith("media/") }.forEach { (name, bytes) ->
            val safeName = name.removePrefix("media/").substringAfterLast('/')
            if (safeName.isBlank() || safeName.contains("..")) return@forEach
            val dir = File(context.filesDir, if (safeName.endsWith(".jpg") || safeName.endsWith(".png")) "wallpapers" else "audio")
            dir.mkdirs()
            val target = File(dir, safeName)
            target.writeBytes(bytes)
            restoredPaths[name] = target.absolutePath
        }

        payload.alarms.forEach { a ->
            db.alarmDao().upsert(
                AlarmEntity(
                    hour = a.hour, minute = a.minute, label = a.label, kind = a.kind,
                    enabled = false, // safety: imported alarms stay off until reviewed
                    repeatMask = a.repeatMask, repeatType = a.repeatType,
                    specificDateEpochDay = a.specificDateEpochDay,
                    soundUri = a.soundUri?.let { rewritePath(it, restoredPaths) } ?: com.mornie.alarm.data.BuiltInSounds.DEFAULT_ALARM,
                    fallbackSoundUri = com.mornie.alarm.data.BuiltInSounds.DEFAULT_ALARM,
                    volume = a.volume, gradualVolume = a.gradualVolume, vibrate = a.vibrate,
                    snoozeEnabled = a.snoozeEnabled, snoozeMinutes = a.snoozeMinutes,
                    maxSnoozes = a.maxSnoozes, missionsJson = a.missionsJson,
                    wallpaperRef = a.wallpaperRef?.let { rewritePath(it, restoredPaths) },
                    wallpaperDim = a.wallpaperDim, upcomingMinutes = a.upcomingMinutes,
                    motivationalText = a.motivationalText,
                ),
            )
        }
        payload.habits.forEach { h ->
            val id = db.habitDao().upsert(
                HabitEntity(
                    title = h.title, description = h.description, icon = h.icon, color = h.color,
                    times = h.times, daysMask = h.daysMask, soundMode = h.soundMode,
                    soundUri = h.soundUri?.let { rewritePath(it, restoredPaths) },
                    soundSeconds = h.soundSeconds, vibrate = h.vibrate,
                    trackCompletions = h.trackCompletions, dailyTarget = h.dailyTarget,
                    showStreak = h.showStreak,
                ),
            )
            h.completions.forEach { c ->
                db.habitCompletionDao().insert(
                    HabitCompletionEntity(habitId = id, epochDay = c.epochDay, count = c.count, skipped = c.skipped),
                )
            }
        }
        payload.cities.forEach { c ->
            db.worldClockDao().insert(
                WorldClockCityEntity(zoneId = c.zoneId, cityName = c.cityName, country = c.country, orderIndex = c.orderIndex),
            )
        }
        payload.motivation.forEach { text ->
            db.motivationDao().upsert(MotivationMessageEntity(text = text, orderIndex = 999, builtIn = false))
        }
        payload.focusProfiles.forEach { p ->
            db.focusDao().upsertProfile(
                FocusProfileEntity(
                    name = p.name, durationMinutes = p.durationMinutes,
                    blockedPackages = p.blockedPackages, breakMinutes = p.breakMinutes,
                    allowBreaks = p.allowBreaks, blockApps = p.blockApps, message = p.message,
                ),
            )
        }
        payload.bedtime?.let { db.bedtimeDao().upsert(it) }
        payload.codes.forEach { code ->
            db.codeDao().upsert(code.copy(id = 0))
        }
        payload.widgetConfigs.forEach { config ->
            // Widget IDs belong to the old device; skip rather than corrupt the launcher.
        }
        payload.media.forEach { asset ->
            db.mediaDao().upsert(asset.copy(id = 0))
        }
        // Re-schedule habits and bedtime; imported alarms remain disabled by design.
        db.habitDao().active().forEach { container ->
            com.mornie.alarm.alarm.AlarmScheduler(context).scheduleHabit(container, db.habitDao())
        }
        payload.bedtime?.let { com.mornie.alarm.bedtime.BedtimeScheduler(context).schedule(it) }

        return BackupResult(
            preview = BackupPreview(
                payload.alarms.size, payload.habits.size, payload.cities.size,
                payload.focusProfiles.size, entries.count { it.first.startsWith("media/") },
                payload.createdAt, payload.appVersion,
            ),
            restored = true,
        )
    }

    private fun rewritePath(ref: String, restored: Map<String, String>): String {
        val key = restored.entries.firstOrNull { ref.endsWith(it.key.removePrefix("media/")) }?.value
        return key ?: ref
    }

    private fun collectMediaFiles(payload: BackupPayload): List<Pair<String, ByteArray>> {
        val refs = mutableSetOf<String>()
        payload.alarms.forEach { alarm ->
            alarm.wallpaperRef?.takeIf { it.startsWith("/") }?.let { refs += it }
            alarm.soundUri?.takeIf { it.startsWith("/") }?.let { refs += it }
        }
        payload.habits.forEach { habit ->
            habit.soundUri?.takeIf { it.startsWith("/") }?.let { refs += it }
        }
        return refs.mapNotNull { path ->
            val file = File(path)
            if (!file.exists() || file.length() > MAX_ENTRY_BYTES) return@mapNotNull null
            runCatching { "media/${file.name}" to file.readBytes() }.getOrNull()
        }
    }

    private fun writeArchive(stream: OutputStream, payload: BackupPayload, media: List<Pair<String, ByteArray>>) {
        ZipOutputStream(BufferedOutputStream(stream)).use { zip ->
            zip.putNextEntry(ZipEntry("backup.json"))
            zip.write(json.encodeToString(BackupPayload.serializer(), payload).toByteArray())
            zip.closeEntry()
            media.forEach { (name, bytes) ->
                zip.putNextEntry(ZipEntry(name))
                zip.write(bytes)
                zip.closeEntry()
            }
        }
    }

    private fun readArchive(uri: Uri): Pair<BackupPayload, List<Pair<String, ByteArray>>> {
        val input: InputStream = context.contentResolver.openInputStream(uri)
            ?: error("Could not open the backup file")
        var total = 0L
        var entries = 0
        var payload: BackupPayload? = null
        val media = mutableListOf<Pair<String, ByteArray>>()
        ZipInputStream(BufferedInputStream(input)).use { zip ->
            var entry: ZipEntry? = zip.nextEntry
            while (entry != null) {
                entries++
                if (entries > MAX_ENTRIES) error("Backup has too many entries")
                val name = entry.name
                if (name.contains("..") || name.startsWith("/")) error("Unsafe entry in backup")
                val bytes = zip.readLimited(MAX_ENTRY_BYTES)
                total += bytes.size
                if (total > MAX_TOTAL_BYTES) error("Backup is too large")
                if (name == "backup.json") {
                    payload = json.decodeFromString(BackupPayload.serializer(), bytes.toString(Charsets.UTF_8))
                } else if (name.startsWith("media/")) {
                    media += name to bytes
                }
                zip.closeEntry()
                entry = zip.nextEntry
            }
        }
        return (payload ?: error("Backup data is missing")) to media
    }

    private fun ZipInputStream.readLimited(limit: Long): ByteArray {
        val out = java.io.ByteArrayOutputStream()
        val buffer = ByteArray(16 * 1024)
        var size = 0L
        while (true) {
            val read = read(buffer)
            if (read <= 0) break
            size += read
            if (size > limit) error("Entry is too large")
            out.write(buffer, 0, read)
        }
        return out.toByteArray()
    }
}

// Snapshot helpers keep backup code independent from Flow collection.
private suspend fun com.mornie.alarm.data.HabitDao.observeAllOnceSnapshot(): List<HabitEntity> =
    observeAll().first()

private suspend fun com.mornie.alarm.data.MotivationDao.observeAllOnceSnapshot(): List<MotivationMessageEntity> =
    observeAll().first()

private suspend fun com.mornie.alarm.data.FocusDao.observeProfilesOnceSnapshot(): List<FocusProfileEntity> =
    observeProfiles().first()
