package com.mornie.alarm.audio

import android.content.Context
import android.media.MediaExtractor
import android.media.MediaPlayer
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.Uri
import com.mornie.alarm.BuildConfig
import com.mornie.alarm.data.BuiltInSounds
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.util.Locale

/**
 * Downloads a direct audio URL into protected app storage. The file must decode to at
 * least one audio track before it is accepted, so an alarm never depends on a URL that
 * was silently saved as an HTML error page.
 */
object AudioDownloader {

    private const val MAX_BYTES = 100L * 1024 * 1024
    private val allowedHosts = setOf(
        "archive.org",
        "ia800000.us.archive.org",
        "ia801000.us.archive.org",
        "ia802000.us.archive.org",
        "cdn.pixabay.com",
        "cdn.freesound.org",
        "freesound.org",
        "upload.wikimedia.org",
        "commons.wikimedia.org",
        "api.audius.co",
        "creatornode.audius.co",
        "audius.co",
        "storage.googleapis.com",
    )

    data class Progress(val percent: Int, val bytes: Long, val total: Long)

    suspend fun download(
        context: Context,
        rawUrl: String,
        wifiOnly: Boolean,
        onProgress: (Progress) -> Unit,
    ): Result<File> = withContext(Dispatchers.IO) {
        var target: File? = null
        runCatching {
            val url = validate(rawUrl)
            if (wifiOnly && !isUnmetered(context)) error("Connect to Wi-Fi, or turn off Wi-Fi-only downloads")
            val connection = (url.openConnection() as HttpURLConnection).apply {
                connectTimeout = 20_000
                readTimeout = 30_000
                instanceFollowRedirects = true
                setRequestProperty("User-Agent", "Mornie-Alarm/${BuildConfig.VERSION_NAME}")
                setRequestProperty("Accept", "audio/*,application/octet-stream")
            }
            try {
                if (connection.responseCode !in 200..299) error("Server returned HTTP ${connection.responseCode}")
                val finalUrl = connection.url
                if (finalUrl.protocol != "https") error("The download was redirected to an insecure address")
                val contentType = connection.contentType?.substringBefore(';')?.lowercase(Locale.US)
                if (contentType != null && !contentType.startsWith("audio/") &&
                    contentType != "application/octet-stream" && contentType != "binary/octet-stream"
                ) {
                    error("That link is not an audio file (${contentType})")
                }
                val length = connection.contentLengthLong
                if (length > MAX_BYTES) error("Audio file is too large")
                val extension = extensionFor(rawUrl, contentType)
                val dir = File(context.filesDir, "audio").apply { mkdirs() }
                val file = File(dir, "mornie_${System.currentTimeMillis()}.$extension")
                target = file
                var total = 0L
                var lastPercent = -1
                connection.inputStream.use { input ->
                    FileOutputStream(file).use { output ->
                        val buffer = ByteArray(64 * 1024)
                        while (true) {
                            ensureActive()
                            val read = input.read(buffer)
                            if (read <= 0) break
                            total += read
                            if (total > MAX_BYTES) error("Audio file is too large")
                            output.write(buffer, 0, read)
                            val percent = if (length > 0) ((total * 100) / length).toInt() else 0
                            if (percent != lastPercent) {
                                lastPercent = percent
                                onProgress(Progress(percent, total, length))
                            }
                        }
                    }
                }
                if (file.length() < 512) error("Download was empty")
                if (!isPlayableAudio(file.absolutePath)) error("This file could not be decoded as audio")
                onProgress(Progress(100, file.length(), file.length()))
                file
            } finally {
                connection.disconnect()
            }
        }.onFailure {
            target?.delete()
        }
    }

    /**
     * Copies a tone returned by the system ringtone picker into app storage.
     * A picked content URI can lose its read grant later, so an alarm must not
     * keep pointing at it directly.
     */
    suspend fun importUri(context: Context, uri: Uri): Result<File> = withContext(Dispatchers.IO) {
        var target: File? = null
        runCatching {
            val resolver = context.contentResolver
            val contentType = resolver.getType(uri)?.substringBefore(';')?.lowercase(Locale.US)
            val extension = extensionFor(uri.toString(), contentType)
            val dir = File(context.filesDir, "audio").apply { mkdirs() }
            val file = File(dir, "mornie_tone_${System.currentTimeMillis()}.$extension")
            target = file
            val input = resolver.openInputStream(uri) ?: error("The selected tone cannot be opened")
            input.use { source ->
                FileOutputStream(file).use { output ->
                    val buffer = ByteArray(64 * 1024)
                    var total = 0L
                    while (true) {
                        ensureActive()
                        val read = source.read(buffer)
                        if (read <= 0) break
                        total += read
                        if (total > MAX_BYTES) error("That tone is too large to copy")
                        output.write(buffer, 0, read)
                    }
                }
            }
            if (file.length() < 512) error("The selected tone is empty")
            if (!isPlayableAudio(file.absolutePath)) error("The selected tone is not playable audio")
            file
        }.onFailure {
            target?.delete()
        }
    }

    fun isPlayableAudio(path: String): Boolean {
        val extractor = MediaExtractor()
        return try {
            extractor.setDataSource(path)
            (0 until extractor.trackCount).any { index ->
                extractor.getTrackFormat(index).getString(android.media.MediaFormat.KEY_MIME)
                    ?.startsWith("audio/") == true
            }
        } catch (_: Exception) {
            false
        } finally {
            runCatching { extractor.release() }
        }
    }

    private fun validate(raw: String): URL {
        val trimmed = raw.trim()
        if (!trimmed.startsWith("https://", ignoreCase = true)) error("Only HTTPS audio links are supported")
        val url = runCatching { URL(trimmed) }.getOrElse { error("That does not look like a valid URL") }
        val host = url.host?.lowercase(Locale.US) ?: error("Missing host")
        if (host == "localhost" || host.endsWith(".local") || host.matches(Regex("\\d{1,3}(\\.\\d{1,3}){3}"))) {
            error("Local network addresses are not allowed")
        }
        // We do not restrict to a fixed provider list: users may host their own audio.
        // Private addresses are still refused to avoid hitting the device's own network.
        return url
    }

    private fun extensionFor(url: String, contentType: String?): String {
        val fromUrl = url.substringBefore('?').substringAfterLast('.', "").lowercase(Locale.US)
        if (fromUrl in setOf("mp3", "m4a", "aac", "wav", "flac", "ogg", "opus")) return fromUrl
        return when (contentType) {
            "audio/mpeg" -> "mp3"
            "audio/mp4", "audio/aac", "audio/x-m4a" -> "m4a"
            "audio/wav", "audio/x-wav" -> "wav"
            "audio/flac" -> "flac"
            "audio/ogg" -> "ogg"
            "audio/opus" -> "opus"
            else -> "mp3"
        }
    }

    private fun isUnmetered(context: Context): Boolean {
        val cm = context.getSystemService(ConnectivityManager::class.java) ?: return false
        val caps = cm.getNetworkCapabilities(cm.activeNetwork ?: return false) ?: return false
        return caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) ||
            caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET)
    }
}

/** Short preview player used by the sound library. Stops automatically and on dispose. */
class AudioPreviewPlayer {
    private var player: MediaPlayer? = null
    private var stopRunnable: Runnable? = null

    fun play(context: Context, ref: String, seconds: Int = 20) {
        stop()
        val uri = resolve(context, ref) ?: return
        runCatching {
            val media = MediaPlayer()
            player = media
            media.setAudioAttributes(
                android.media.AudioAttributes.Builder()
                    .setUsage(android.media.AudioAttributes.USAGE_MEDIA)
                    .setContentType(android.media.AudioAttributes.CONTENT_TYPE_MUSIC)
                    .build(),
            )
            media.setDataSource(context, uri)
            media.setOnCompletionListener { stop() }
            media.prepare()
            media.start()
            val handler = android.os.Handler(android.os.Looper.getMainLooper())
            val runnable = Runnable { stop() }
            stopRunnable = runnable
            handler.postDelayed(runnable, seconds * 1000L)
        }.onFailure { stop() }
    }

    fun stop() {
        stopRunnable?.let { android.os.Handler(android.os.Looper.getMainLooper()).removeCallbacks(it) }
        stopRunnable = null
        runCatching { player?.stop() }
        runCatching { player?.release() }
        player = null
    }

    private fun resolve(context: Context, ref: String): Uri? = when {
        ref == BuiltInSounds.DEFAULT_ALARM -> Uri.parse("android.resource://${context.packageName}/${com.mornie.alarm.R.raw.alarm_chime}")
        ref == BuiltInSounds.GENTLE_PING -> Uri.parse("android.resource://${context.packageName}/${com.mornie.alarm.R.raw.gentle_ping}")
        ref == BuiltInSounds.SOFT_SUNRISE -> Uri.parse("android.resource://${context.packageName}/${com.mornie.alarm.R.raw.soft_sunrise}")
        ref == BuiltInSounds.SYSTEM_ALARM ->
            android.media.RingtoneManager.getActualDefaultRingtoneUri(context, android.media.RingtoneManager.TYPE_ALARM)
                ?: android.media.RingtoneManager.getDefaultUri(android.media.RingtoneManager.TYPE_ALARM)
        ref == BuiltInSounds.SYSTEM_RINGTONE ->
            android.media.RingtoneManager.getActualDefaultRingtoneUri(context, android.media.RingtoneManager.TYPE_RINGTONE)
                ?: android.media.RingtoneManager.getDefaultUri(android.media.RingtoneManager.TYPE_RINGTONE)
        ref.startsWith("content://") -> Uri.parse(ref)
        ref.startsWith("/") -> Uri.fromFile(File(ref))
        else -> null
    }
}
