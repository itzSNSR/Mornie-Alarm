package com.mornie.alarm.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioManager
import android.os.Handler
import android.os.Looper
import androidx.media3.common.ClippingConfiguration
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Plays the alarm through Media3 with a strict fallback chain. Every failure is caught
 * and the next candidate is tried; the chain always ends with a resource bundled in the APK.
 */
class AlarmAudioPlayer(private val context: Context) {

    private var player: ExoPlayer? = null
    private var fadeJob: Job? = null
    private var scope: CoroutineScope? = null
    private var currentTargetVolume = 0.8f
    private var usedFallbackNotified = false

    var onFallbackUsed: (() -> Unit)? = null
    var onAllFailed: (() -> Unit)? = null
    var onStarted: (() -> Unit)? = null

    fun play(
        candidates: List<String>,
        volume: Float,
        gradualVolume: Boolean,
        loop: Boolean,
        scope: CoroutineScope,
    ) {
        stop()
        this.scope = scope
        currentTargetVolume = volume.coerceIn(0.05f, 1f)
        val list = candidates.ifEmpty { listOf(com.mornie.alarm.data.BuiltInSounds.FALLBACK_ALARM) }
        tryCandidate(list, 0, gradualVolume, loop)
    }

    private fun tryCandidate(candidates: List<String>, index: Int, gradual: Boolean, loop: Boolean) {
        if (index >= candidates.size) {
            onAllFailed?.invoke()
            return
        }
        val ref = candidates[index]
        val resolved = SoundResolver.resolveSpec(context, ref)
        if (resolved == null) {
            if (index > 0) usedFallbackNotified = true
            tryCandidate(candidates, index + 1, gradual, loop)
            return
        }
        try {
            val exo = ExoPlayer.Builder(context).build()
            player = exo
            val attrs = androidx.media3.common.AudioAttributes.Builder()
                .setUsage(androidx.media3.common.C.USAGE_ALARM)
                .setContentType(androidx.media3.common.C.AUDIO_CONTENT_TYPE_SONIFICATION)
                .build()
            exo.setAudioAttributes(attrs, true)
            exo.repeatMode = if (loop) Player.REPEAT_MODE_ONE else Player.REPEAT_MODE_OFF
            exo.volume = if (gradual) 0.08f else currentTargetVolume
            exo.addListener(object : Player.Listener {
                override fun onPlayerError(error: androidx.media3.common.PlaybackException) {
                    if (index + 1 < candidates.size) usedFallbackNotified = true
                    runCatching { exo.release() }
                    if (player === exo) player = null
                    tryCandidate(candidates, index + 1, gradual, loop)
                }

                override fun onPlaybackStateChanged(playbackState: Int) {
                    if (playbackState == Player.STATE_READY && exo.playWhenReady) {
                        onStarted?.invoke()
                    }
                }
            })
            val itemBuilder = MediaItem.Builder().setUri(resolved.uri)
            if (resolved.startMs > 0L || resolved.endMs > resolved.startMs) {
                val clip = ClippingConfiguration.Builder()
                    .setStartPositionMs(resolved.startMs.coerceAtLeast(0L))
                if (resolved.endMs > resolved.startMs) clip.setEndPositionMs(resolved.endMs)
                itemBuilder.setClippingConfiguration(clip.build())
            }
            exo.setMediaItem(itemBuilder.build())
            exo.prepare()
            exo.playWhenReady = true
            if (index > 0) usedFallbackNotified = true
            if (gradual) startFadeIn(exo, currentTargetVolume)
        } catch (t: Throwable) {
            runCatching { player?.release() }
            player = null
            usedFallbackNotified = true
            tryCandidate(candidates, index + 1, gradual, loop)
        }
    }

    private fun startFadeIn(exo: ExoPlayer, target: Float) {
        val s = scope ?: return
        fadeJob?.cancel()
        fadeJob = s.launch {
            val steps = 30
            val stepMs = 800L
            for (i in 1..steps) {
                delay(stepMs)
                if (player !== exo) return@launch
                val fraction = i.toFloat() / steps
                runCatching { exo.volume = (0.08f + (target - 0.08f) * fraction).coerceIn(0f, 1f) }
            }
        }
    }

    fun stop() {
        fadeJob?.cancel()
        fadeJob = null
        runCatching {
            player?.pause()
            player?.release()
        }
        player = null
    }

    fun wasFallbackUsed(): Boolean = usedFallbackNotified
}

/**
 * Plays short reminder sounds with an automatic stop. It uses the same resolver
 * as ringing, so a trimmed clip starts and ends at the saved boundaries. The
 * player prepares asynchronously and reports a real error instead of failing
 * silently.
 */
class ShortSoundPlayer(
    private val usage: Int = AudioAttributes.USAGE_ALARM,
) {

    private var player: android.media.MediaPlayer? = null
    private val handler = Handler(Looper.getMainLooper())
    private var stopRunnable: Runnable? = null

    var onError: ((String) -> Unit)? = null

    fun play(context: Context, ref: String, volume: Float, seconds: Int, onFinished: (() -> Unit)? = null) {
        stop()
        val resolved = SoundResolver.resolveSpec(context, ref)
        if (resolved == null) {
            onError?.invoke("This sound cannot be opened.")
            return
        }
        try {
            val mp = android.media.MediaPlayer()
            player = mp
            mp.setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(usage)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build(),
            )
            mp.setDataSource(context, resolved.uri)
            mp.setVolume(volume.coerceIn(0f, 1f), volume.coerceIn(0f, 1f))
            mp.isLooping = false
            mp.setOnErrorListener { _, what, extra ->
                onError?.invoke("Playback failed ($what/$extra).")
                stop()
                true
            }
            mp.setOnCompletionListener {
                stop()
                onFinished?.invoke()
            }
            mp.setOnPreparedListener { prepared ->
                if (player !== prepared) return@setOnPreparedListener
                val start = resolved.startMs.coerceIn(0L, prepared.duration.toLong().coerceAtLeast(0L))
                val end = if (resolved.endMs > start) {
                    resolved.endMs.coerceAtMost(prepared.duration.toLong().coerceAtLeast(resolved.endMs))
                } else {
                    prepared.duration.toLong()
                }
                prepared.seekTo(start.toInt())
                prepared.start()
                val configured = end - start
                val limit = when {
                    seconds <= 0 -> configured
                    else -> minOf(configured, seconds * 1000L)
                }
                if (limit > 0) {
                    val runnable = Runnable {
                        stop()
                        onFinished?.invoke()
                    }
                    stopRunnable = runnable
                    handler.postDelayed(runnable, limit)
                }
            }
            mp.prepareAsync()
        } catch (t: Throwable) {
            onError?.invoke(t.message?.take(140) ?: "Playback failed.")
            stop()
        }
    }

    fun stop() {
        stopRunnable?.let { handler.removeCallbacks(it) }
        stopRunnable = null
        runCatching {
            player?.stop()
            player?.release()
        }
        player = null
    }
}

/** Requests alarm audio focus for the duration of a ringing session. */
class AlarmAudioFocus(context: Context) {
    private val audioManager = context.getSystemService(AudioManager::class.java)
    private var request: android.media.AudioFocusRequest? = null
    var onFocusLost: (() -> Unit)? = null
    var onFocusGained: (() -> Unit)? = null

    fun request(): Boolean {
        val manager = audioManager ?: return false
        val attrs = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_ALARM)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()
        val req = android.media.AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT)
            .setAudioAttributes(attrs)
            .setAcceptsDelayedFocusGain(false)
            .setWillPauseWhenDucked(false)
            .setOnAudioFocusChangeListener { change ->
                when (change) {
                    AudioManager.AUDIOFOCUS_LOSS, AudioManager.AUDIOFOCUS_LOSS_TRANSIENT -> onFocusLost?.invoke()
                    AudioManager.AUDIOFOCUS_GAIN -> onFocusGained?.invoke()
                }
            }
            .build()
        request = req
        return manager.requestAudioFocus(req) == AudioManager.AUDIOFOCUS_REQUEST_GRANTED
    }

    fun abandon() {
        request?.let { audioManager?.abandonAudioFocusRequest(it) }
        request = null
    }
}
