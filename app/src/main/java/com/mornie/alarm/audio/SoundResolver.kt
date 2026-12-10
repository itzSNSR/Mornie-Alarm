package com.mornie.alarm.audio

import android.content.Context
import android.content.Intent
import android.media.RingtoneManager
import android.net.Uri
import android.provider.Settings
import com.mornie.alarm.R
import com.mornie.alarm.data.BuiltInSounds
import java.io.File

/** A playable sound after resource resolution, including an optional clip window. */
data class ResolvedSound(
    val uri: Uri,
    val startMs: Long = 0L,
    val endMs: Long = -1L,
    val title: String = "Sound",
) {
    val hasClip: Boolean get() = startMs > 0L || endMs > 0L
}

object SoundResolver {

    private const val TRIM_MARKER = "#mornie_trim="

    fun rawResourceFor(ref: String): Int? = when (ref.trim()) {
        BuiltInSounds.DEFAULT_ALARM, "golden_sunrise" -> R.raw.golden_sunrise
        BuiltInSounds.FALLBACK_ALARM, "alarm_chime" -> R.raw.alarm_chime
        BuiltInSounds.GENTLE_PING, "gentle_ping" -> R.raw.gentle_ping
        BuiltInSounds.SOFT_SUNRISE, "soft_sunrise" -> R.raw.soft_sunrise
        BuiltInSounds.MORNING_FOREST -> R.raw.morning_forest
        BuiltInSounds.SOFT_HORIZON -> R.raw.soft_horizon
        BuiltInSounds.DREAM_ESCAPE -> R.raw.dream_escape
        BuiltInSounds.FRESH_START -> R.raw.fresh_start
        BuiltInSounds.MORNING_ENERGY -> R.raw.morning_energy
        BuiltInSounds.MIDNIGHT_ECHO -> R.raw.midnight_echo
        BuiltInSounds.GENTLE_REMINDER -> R.raw.gentle_reminder
        else -> null
    }

    /**
     * A trim is kept as a fragment on the stored reference, so no audio file is
     * copied or re-encoded. Example: /files/music.mp3#mornie_trim=42000-72000
     */
    fun splitTrim(ref: String): Pair<String, Pair<Long, Long>?> {
        val index = ref.indexOf(TRIM_MARKER)
        if (index < 0) return ref to null
        val base = ref.substring(0, index)
        val parts = ref.substring(index + TRIM_MARKER.length).split("-")
        val start = parts.getOrNull(0)?.toLongOrNull()?.coerceAtLeast(0L) ?: 0L
        val end = parts.getOrNull(1)?.toLongOrNull()?.coerceAtLeast(0L) ?: -1L
        return base to (start to end)
    }

    fun trimRef(ref: String, startMs: Long, endMs: Long): String {
        val base = splitTrim(ref).first
        return "$base$TRIM_MARKER${startMs.coerceAtLeast(0)}-${endMs.coerceAtLeast(0)}"
    }

    fun trimWindow(ref: String): Pair<Long, Long>? = splitTrim(ref).second

    fun resolve(context: Context, ref: String?): Uri? = resolveSpec(context, ref)?.uri

    /** Resolves any stored sound reference into a playable specification, or null. */
    fun resolveSpec(context: Context, ref: String?): ResolvedSound? {
        if (ref.isNullOrBlank()) return null
        val (base, trim) = splitTrim(ref)
        val uri = resolveBase(context, base) ?: return null
        return ResolvedSound(
            uri = uri,
            startMs = trim?.first ?: 0L,
            endMs = trim?.second ?: -1L,
            title = displayName(context, base),
        )
    }

    private fun resolveBase(context: Context, ref: String): Uri? {
        rawResourceFor(ref)?.let { return rawUri(context, it) }
        return when {
            ref == BuiltInSounds.SYSTEM_ALARM -> systemAlarmUri(context)
            ref == BuiltInSounds.SYSTEM_RINGTONE ->
                actualOrFallback(context, RingtoneManager.TYPE_RINGTONE)
                    ?: actualOrFallback(context, RingtoneManager.TYPE_NOTIFICATION)
            ref.startsWith("content://") || ref.startsWith("file://") || ref.startsWith("android.resource://") ->
                Uri.parse(ref)
            ref.startsWith("/") -> {
                val file = File(ref)
                if (file.exists() && file.canRead()) Uri.fromFile(file) else null
            }
            ref.startsWith("system:") -> systemAlarmUri(context)
            ref == "silent" -> Settings.System.DEFAULT_NOTIFICATION_URI
            else -> null
        }
    }

    /**
     * [RingtoneManager.getDefaultUri] can return a symbolic settings URI that some
     * OEM media providers cannot open. Resolve the real alarm/ringtone document first
     * and keep the symbolic value only as a last resort.
     */
    private fun actualOrFallback(context: Context, type: Int): Uri? =
        RingtoneManager.getActualDefaultRingtoneUri(context, type)
            ?: RingtoneManager.getDefaultUri(type)

    private fun systemAlarmUri(context: Context): Uri? =
        actualOrFallback(context, RingtoneManager.TYPE_ALARM)
            ?: actualOrFallback(context, RingtoneManager.TYPE_RINGTONE)
            ?: actualOrFallback(context, RingtoneManager.TYPE_NOTIFICATION)

    fun isBuiltIn(ref: String?): Boolean =
        ref != null && rawResourceFor(splitTrim(ref).first) != null

    fun rawUri(context: Context, resId: Int): Uri =
        Uri.parse("android.resource://${context.packageName}/$resId")

    /** Prefer the AOSP sound picker over file-manager apps that also claim the intent. */
    fun ringtonePickerIntent(context: Context, existing: Uri?): Intent {
        val intent = Intent(RingtoneManager.ACTION_RINGTONE_PICKER).apply {
            putExtra(RingtoneManager.EXTRA_RINGTONE_TYPE, RingtoneManager.TYPE_ALARM)
            putExtra(RingtoneManager.EXTRA_RINGTONE_SHOW_DEFAULT, true)
            putExtra(RingtoneManager.EXTRA_RINGTONE_SHOW_SILENT, false)
            putExtra(RingtoneManager.EXTRA_RINGTONE_TITLE, "Choose an alarm tone")
            if (existing != null) putExtra(RingtoneManager.EXTRA_RINGTONE_EXISTING_URI, existing)
        }
        val systemPicker = context.packageManager.queryIntentActivities(intent, 0)
            .map { it.activityInfo.packageName }
            .firstOrNull { it == "com.android.soundpicker" || it == "com.android.settings" }
        if (systemPicker != null) intent.setPackage(systemPicker)
        return intent
    }

    fun displayName(context: Context, ref: String?): String {
        if (ref.isNullOrBlank()) return "Golden Sunrise"
        val base = splitTrim(ref).first
        BuiltInSounds.all.firstOrNull { it.ref == base }?.let { return it.title }
        if (base.startsWith("/") && File(base).name.startsWith("mornie_tone_")) return "Device alarm tone"
        if (base.startsWith("content://") || base.startsWith("file://")) {
            return base.substringAfterLast('/').substringAfterLast('%').ifBlank { "Custom audio" }
        }
        return base.substringAfterLast('/').substringAfterLast(':').ifBlank { "Custom audio" }
    }

    /**
     * The order Mornie tries when an alarm rings. It always ends with an
     * APK-bundled sound so an alarm can never fail silently.
     */
    fun playbackChain(primary: String?, fallback: String?): List<String> {
        val chain = linkedSetOf<String>()
        if (!primary.isNullOrBlank()) chain += primary
        if (!fallback.isNullOrBlank()) chain += fallback
        chain += BuiltInSounds.FALLBACK_ALARM
        return chain.toList()
    }
}
