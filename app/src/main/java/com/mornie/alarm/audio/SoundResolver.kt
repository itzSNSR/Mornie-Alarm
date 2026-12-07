package com.mornie.alarm.audio

import android.content.Context
import android.media.RingtoneManager
import android.net.Uri
import android.provider.Settings
import com.mornie.alarm.R
import com.mornie.alarm.data.BuiltInSounds
import java.io.File

object SoundResolver {

    fun rawResourceFor(ref: String): Int? = when (ref.trim()) {
        BuiltInSounds.DEFAULT_ALARM, "alarm_chime" -> R.raw.alarm_chime
        BuiltInSounds.GENTLE_PING, "gentle_ping" -> R.raw.gentle_ping
        BuiltInSounds.SOFT_SUNRISE, "soft_sunrise" -> R.raw.soft_sunrise
        else -> null
    }

    /** Resolves any stored sound reference into a playable URI, or null if unavailable. */
    fun resolve(context: Context, ref: String?): Uri? {
        if (ref.isNullOrBlank()) return null
        rawResourceFor(ref)?.let { return rawUri(context, it) }
        return when {
            ref == BuiltInSounds.SYSTEM_ALARM ->
                RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
                    ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_RINGTONE)
            ref == BuiltInSounds.SYSTEM_RINGTONE ->
                RingtoneManager.getDefaultUri(RingtoneManager.TYPE_RINGTONE)
                    ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
            ref.startsWith("content://") || ref.startsWith("file://") || ref.startsWith("android.resource://") ->
                Uri.parse(ref)
            ref.startsWith("/") -> {
                val file = File(ref)
                if (file.exists() && file.canRead()) Uri.fromFile(file) else null
            }
            ref.startsWith("system:") -> RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
            ref == "silent" -> Settings.System.DEFAULT_NOTIFICATION_URI
            else -> null
        }
    }

    fun isBuiltIn(ref: String?): Boolean = ref != null && rawResourceFor(ref) != null

    fun rawUri(context: Context, resId: Int): Uri =
        Uri.parse("android.resource://${context.packageName}/$resId")

    fun displayName(context: Context, ref: String?): String {
        if (ref.isNullOrBlank()) return "Mornie chime"
        BuiltInSounds.all.firstOrNull { it.ref == ref }?.let { return it.title }
        if (ref.startsWith("content://") || ref.startsWith("file://")) {
            return ref.substringAfterLast('/').substringAfterLast('%').ifBlank { "Custom audio" }
        }
        return ref.substringAfterLast('/').substringAfterLast(':').ifBlank { "Custom audio" }
    }

    /**
     * The order Mornie tries when an alarm rings. It always ends with an APK-bundled
     * sound so an alarm can never fail silently because of a missing download.
     */
    fun playbackChain(primary: String?, fallback: String?): List<String> {
        val chain = linkedSetOf<String>()
        if (!primary.isNullOrBlank()) chain += primary
        if (!fallback.isNullOrBlank()) chain += fallback
        chain += BuiltInSounds.DEFAULT_ALARM
        return chain.toList()
    }
}
