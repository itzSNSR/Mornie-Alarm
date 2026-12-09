package com.mornie.alarm.ui.components

import android.net.Uri
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mornie.alarm.audio.SoundResolver
import com.mornie.alarm.audio.WaveformData
import com.mornie.alarm.audio.WaveformExtractor
import com.mornie.alarm.audio.rememberSoundPreviewController
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.mornie.alarm.ui.theme.LocalMorniePalette
import com.mornie.alarm.ui.theme.MornieSpacing
import kotlin.math.abs
import kotlin.math.roundToLong

/**
 * Trims the selected audio without re-encoding it. The stored reference keeps the
 * start and end milliseconds, and Media3 plays only that window.
 */
@Composable
fun AudioTrimmerSheet(
    soundRef: String,
    onApply: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val palette = LocalMorniePalette.current
    val controller = rememberSoundPreviewController()
    val state by controller.state.collectAsStateWithLifecycle()
    val resolved = remember(soundRef) { SoundResolver.resolveSpec(context, soundRef) }
    val uri: Uri? = resolved?.uri
    val waveform by produceState<WaveformData?>(initialValue = null, uri) {
        value = if (uri != null) WaveformExtractor.load(context, uri) else null
    }
    val duration = waveform?.durationMs ?: 0L

    var startMs by remember(soundRef) { mutableLongStateOf(0L) }
    var endMs by remember(soundRef) { mutableLongStateOf(30_000L) }
    var initialized by remember(soundRef) { mutableStateOf(false) }
    var activeHandle by remember { mutableStateOf(Handle.END) }
    var manualStart by remember { mutableFloatStateOf(0f) }
    var manualEnd by remember { mutableFloatStateOf(30f) }

    LaunchedEffect(waveform) {
        val data = waveform ?: return@LaunchedEffect
        if (!initialized) {
            val existing = SoundResolver.trimWindow(soundRef)
            startMs = existing?.first?.coerceIn(0L, (data.durationMs - 1_000L).coerceAtLeast(0L)) ?: 0L
            endMs = existing?.second?.takeIf { it > startMs }?.coerceAtMost(data.durationMs)
                ?: minOf(data.durationMs, startMs + 30_000L)
            initialized = true
        }
    }
    LaunchedEffect(startMs, endMs, duration) {
        manualStart = if (duration > 0) startMs.toFloat() / duration else 0f
        manualEnd = if (duration > 0) endMs.toFloat() / duration else 0f
    }
    MornieSheet(onDismiss = onDismiss, scroll = true) {
        Text("Trim this sound", style = MaterialTheme.typography.headlineSmall, color = palette.onSurface)
        Text(
            SoundResolver.displayName(context, soundRef),
            style = MaterialTheme.typography.bodySmall,
            color = palette.onSurfaceMuted,
        )
        Spacer(Modifier.height(10.dp))
        if (waveform == null) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(132.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .background(palette.surfaceAlt),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    if (uri == null) "This sound cannot be opened." else "Reading the audio waveform…",
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.onSurfaceMuted,
                )
            }
        } else {
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(142.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .background(palette.surfaceAlt),
            ) {
                val widthPx = constraints.maxWidth.toFloat()
                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(142.dp)
                        .pointerInput(duration) {
                            if (duration <= 0) return@pointerInput
                            detectDragGestures(
                                onDragStart = { offset ->
                                    val startX = startMs.toFloat() / duration * widthPx
                                    val endX = endMs.toFloat() / duration * widthPx
                                    activeHandle = if (abs(offset.x - startX) < abs(offset.x - endX)) {
                                        Handle.START
                                    } else {
                                        Handle.END
                                    }
                                },
                                onDrag = { change, _ ->
                                    change.consume()
                                    val ms = (change.position.x / widthPx * duration).roundToLong()
                                    if (activeHandle == Handle.START) {
                                        startMs = ms.coerceIn(0L, (endMs - 1_000L).coerceAtLeast(0L))
                                    } else {
                                        endMs = ms.coerceIn(startMs + 1_000L, duration)
                                    }
                                },
                            )
                        },
                ) {
                    val peaks = waveform!!.peaks
                    val barWidth = size.width / peaks.size
                    val startX = startMs.toFloat() / duration * size.width
                    val endX = endMs.toFloat() / duration * size.width
                    drawRoundRect(
                        color = palette.accent.copy(alpha = 0.16f),
                        topLeft = Offset(startX, 0f),
                        size = Size((endX - startX).coerceAtLeast(1f), size.height),
                        cornerRadius = androidx.compose.ui.geometry.CornerRadius(10f, 10f),
                    )
                    peaks.forEachIndexed { index, peak ->
                        val x = index * barWidth
                        val h = (peak * size.height * 0.82f).coerceAtLeast(3f)
                        val inSelection = x in startX..endX
                        drawRoundRect(
                            color = if (inSelection) palette.accent else palette.onSurfaceFaint.copy(alpha = 0.45f),
                            topLeft = Offset(x + barWidth * 0.18f, (size.height - h) / 2f),
                            size = Size(barWidth * 0.64f, h),
                            cornerRadius = androidx.compose.ui.geometry.CornerRadius(barWidth * 0.32f),
                        )
                    }
                    drawRect(
                        color = palette.onSurface,
                        topLeft = Offset(startX - 1.5f, 0f),
                        size = Size(3f, size.height),
                    )
                    drawRect(
                        color = palette.onSurface,
                        topLeft = Offset(endX - 1.5f, 0f),
                        size = Size(3f, size.height),
                    )
                    drawCircle(
                        color = palette.onSurface,
                        radius = 12f,
                        center = Offset(startX, size.height / 2f),
                    )
                    drawCircle(
                        color = palette.onSurface,
                        radius = 12f,
                        center = Offset(endX, size.height / 2f),
                    )
                }
                Row(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(formatMs(startMs), style = MaterialTheme.typography.labelSmall, color = palette.onSurface)
                    Text(formatMs(duration), style = MaterialTheme.typography.labelSmall, color = palette.onSurfaceMuted)
                }
            }
        }
        Spacer(Modifier.height(6.dp))
        Text(
            "Start ${formatMs(startMs)}   ·   End ${formatMs(endMs)}   ·   Clip ${formatMs(endMs - startMs)}",
            style = MaterialTheme.typography.labelMedium,
            color = palette.onSurface,
        )
        if (duration > 0) {
            Text("Start", style = MaterialTheme.typography.labelSmall, color = palette.onSurfaceMuted)
            Slider(
                value = manualStart.coerceIn(0f, 1f),
                onValueChange = { value ->
                    manualStart = value
                    startMs = (value * duration).roundToLong().coerceIn(0L, (endMs - 1_000L).coerceAtLeast(0L))
                },
            )
            Text("End", style = MaterialTheme.typography.labelSmall, color = palette.onSurfaceMuted)
            Slider(
                value = manualEnd.coerceIn(0f, 1f),
                onValueChange = { value ->
                    manualEnd = value
                    endMs = (value * duration).roundToLong().coerceIn(startMs + 1_000L, duration)
                },
            )
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = {
                if (state.active) controller.stop()
                else {
                    controller.play(
                        SoundResolver.trimRef(soundRef, startMs, endMs),
                        volume = 0.8f,
                        loop = true,
                    )
                }
            }) {
                Icon(
                    if (state.active) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                    contentDescription = if (state.active) "Stop clip preview" else "Preview clip",
                    tint = palette.onSurface,
                )
            }
            Text(
                if (state.active) "Playing the selected clip" else "Preview the selected clip",
                style = MaterialTheme.typography.bodyMedium,
                color = palette.onSurface,
                modifier = Modifier.weight(1f),
            )
            IconButton(onClick = {
                controller.stop()
                startMs = 0L
                endMs = minOf(duration, 30_000L).coerceAtLeast(1L)
            }) {
                Icon(Icons.Rounded.Restore, contentDescription = "Reset trim", tint = palette.onSurfaceMuted)
            }
        }
        state.error?.let {
            Text(it, style = MaterialTheme.typography.bodySmall, color = palette.danger)
        }
        Spacer(Modifier.height(6.dp))
        PillButton(
            text = "Apply clip · ${formatMs(endMs - startMs)}",
            enabled = duration > 0 && endMs > startMs,
            onClick = {
                controller.stop()
                onApply(SoundResolver.trimRef(soundRef, startMs, endMs))
            },
        )
        Spacer(Modifier.height(6.dp))
        Text(
            "The clip repeats while the alarm rings. Fade-in follows the alarm's gradual-volume setting.",
            style = MaterialTheme.typography.bodySmall,
            color = palette.onSurfaceMuted,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

private enum class Handle { START, END }

private fun formatMs(ms: Long): String {
    val safe = ms.coerceAtLeast(0L)
    val totalSeconds = safe / 1000
    return "%d:%02d".format(totalSeconds / 60, totalSeconds % 60)
}

