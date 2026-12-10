package com.mornie.alarm.audio

import android.content.Context
import android.media.Ringtone
import android.media.RingtoneManager
import android.os.Build
import android.util.Log
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import com.mornie.alarm.data.BuiltInSounds
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class SoundPreviewState(
    val ref: String? = null,
    val title: String = "",
    val playing: Boolean = false,
    val loading: Boolean = false,
    val error: String? = null,
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val clipStartMs: Long = 0L,
    val clipEndMs: Long = -1L,
) {
    val active: Boolean get() = playing || loading
}

/**
 * One reliable preview player for the whole app. It uses the same Media3 engine
 * as the alarm, supports the stored trim window, reports every error and keeps
 * exactly one sound active at a time.
 */
class SoundPreviewController(private val context: Context) {

    private val scope = CoroutineScope(Dispatchers.Main + Job())
    private var player: ExoPlayer? = null
    private var ringtone: Ringtone? = null
    private var progressJob: Job? = null
    private val _state = MutableStateFlow(SoundPreviewState())
    val state: StateFlow<SoundPreviewState> = _state.asStateFlow()

    fun play(ref: String, volume: Float = 0.8f, loop: Boolean = false) {
        stop()
        if (ref.startsWith("system:")) {
            playSystemRingtone(ref)
            return
        }
        val resolved = SoundResolver.resolveSpec(context, ref)
        if (resolved == null) {
            _state.value = SoundPreviewState(
                ref = ref,
                error = "This sound cannot be opened. Try another file.",
            )
            return
        }
        _state.value = SoundPreviewState(
            ref = ref,
            title = resolved.title,
            loading = true,
            clipStartMs = resolved.startMs,
            clipEndMs = resolved.endMs,
        )
        try {
            val exo = ExoPlayer.Builder(context).build()
            player = exo
            exo.setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(C.USAGE_MEDIA)
                    .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC)
                    .build(),
                true,
            )
            exo.volume = volume.coerceIn(0f, 1f)
            exo.repeatMode = if (loop) Player.REPEAT_MODE_ONE else Player.REPEAT_MODE_OFF
            val itemBuilder = MediaItem.Builder().setUri(resolved.uri)
            if (resolved.startMs > 0L || resolved.endMs > resolved.startMs) {
                val clip = MediaItem.ClippingConfiguration.Builder()
                    .setStartPositionMs(resolved.startMs.coerceAtLeast(0L))
                if (resolved.endMs > resolved.startMs) clip.setEndPositionMs(resolved.endMs)
                itemBuilder.setClippingConfiguration(clip.build())
            }
            exo.addListener(object : Player.Listener {
                override fun onPlaybackStateChanged(playbackState: Int) {
                    if (player !== exo) return
                    when (playbackState) {
                        Player.STATE_READY -> {
                            _state.value = _state.value.copy(
                                loading = false,
                                playing = exo.playWhenReady,
                                durationMs = exo.duration.coerceAtLeast(0L),
                            )
                            startProgress(exo)
                        }
                        Player.STATE_ENDED -> {
                            stop()
                        }
                    }
                }

                override fun onPlayerError(error: PlaybackException) {
                    if (player !== exo) return
                    Log.e(
                        "MornieSound",
                        "Preview failed: ${error.errorCodeName}; uri=${resolved.uri}; title=${resolved.title}",
                        error,
                    )
                    _state.value = _state.value.copy(
                        playing = false,
                        loading = false,
                        error = "This sound cannot be played on this phone (${error.errorCodeName}). Choose another sound.",
                    )
                    runCatching { exo.release() }
                    player = null
                }
            })
            exo.setMediaItem(itemBuilder.build())
            exo.prepare()
            exo.playWhenReady = true
        } catch (t: Throwable) {
            runCatching { player?.release() }
            player = null
            _state.value = _state.value.copy(
                playing = false,
                loading = false,
                error = t.message?.take(160) ?: "Playback failed. Try another sound.",
            )
        }
    }

    /**
     * OEM ringtone providers sometimes reject ExoPlayer's data-source request even
     * when the tone is playable. Native Ringtone is the supported engine for the
     * device's own alarm and ringtone sounds, so use it for system references.
     */
    private fun playSystemRingtone(ref: String) {
        val type = if (ref == BuiltInSounds.SYSTEM_RINGTONE) {
            RingtoneManager.TYPE_RINGTONE
        } else {
            RingtoneManager.TYPE_ALARM
        }
        val uri = RingtoneManager.getActualDefaultRingtoneUri(context, type)
            ?: RingtoneManager.getDefaultUri(type)
        if (uri == null) {
            _state.value = SoundPreviewState(
                ref = ref,
                error = "This phone has no default ${if (type == RingtoneManager.TYPE_ALARM) "alarm" else "ringtone"} sound. Choose another sound.",
            )
            return
        }
        val tone = RingtoneManager.getRingtone(context, uri)
        if (tone == null) {
            _state.value = SoundPreviewState(
                ref = ref,
                error = "The system sound could not be opened. Choose another sound.",
            )
            return
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            tone.isLooping = true
        }
        ringtone = tone
        _state.value = SoundPreviewState(
            ref = ref,
            title = SoundResolver.displayName(context, ref),
            playing = true,
        )
        runCatching { tone.play() }.onFailure { throwable ->
            Log.e("MornieSound", "System ringtone failed: $uri", throwable)
            stop()
            _state.value = SoundPreviewState(
                ref = ref,
                error = "The system sound could not be played. Choose another sound.",
            )
        }
    }

    private fun startProgress(exo: ExoPlayer) {
        progressJob?.cancel()
        progressJob = scope.launch {
            while (player === exo) {
                _state.value = _state.value.copy(
                    positionMs = exo.currentPosition.coerceAtLeast(0L),
                    durationMs = exo.duration.coerceAtLeast(0L),
                    playing = exo.isPlaying,
                )
                delay(180)
            }
        }
    }

    /** Changes the live preview volume without restarting the sound. */
    fun setVolume(volume: Float) {
        runCatching { player?.volume = volume.coerceIn(0f, 1f) }
    }

    fun stop() {
        progressJob?.cancel()
        progressJob = null
        runCatching { ringtone?.stop() }
        ringtone = null
        runCatching {
            player?.pause()
            player?.release()
        }
        player = null
        _state.value = SoundPreviewState()
    }

    fun release() = stop()
}

/** Remembers a controller for one screen and releases it when the screen leaves. */
@Composable
fun rememberSoundPreviewController(): SoundPreviewController {
    val context = androidx.compose.ui.platform.LocalContext.current
    val controller = remember(context.applicationContext) {
        SoundPreviewController(context.applicationContext)
    }
    DisposableEffect(controller) {
        onDispose { controller.release() }
    }
    return controller
}
