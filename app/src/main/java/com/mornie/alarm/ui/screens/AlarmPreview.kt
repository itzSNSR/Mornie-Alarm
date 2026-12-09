package com.mornie.alarm.ui.screens

import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.MusicOff
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.mornie.alarm.alarm.missions.MissionGate
import com.mornie.alarm.audio.rememberSoundPreviewController
import com.mornie.alarm.core.LocalAppContainer
import com.mornie.alarm.core.TimeUtils
import com.mornie.alarm.data.MissionConfig
import com.mornie.alarm.ui.components.MascotMood
import com.mornie.alarm.ui.components.MornieMascot
import com.mornie.alarm.ui.components.PillButton
import com.mornie.alarm.ui.components.PillStyle
import com.mornie.alarm.ui.components.SuccessCheck
import com.mornie.alarm.ui.theme.LocalMorniePalette
import com.mornie.alarm.ui.theme.Peach
import com.mornie.alarm.ui.theme.Sunshine
import com.mornie.alarm.ui.theme.darken
import com.mornie.alarm.ui.wallpaper.WallpaperCatalog
import kotlinx.coroutines.delay

/**
 * Full alarm preview. It plays the real sound, shows the configured wallpaper
 * and can run the complete mission sequence. It never schedules, dismisses or
 * records an occurrence.
 */
@Composable
fun AlarmPreviewDialog(
    label: String,
    hour: Int,
    minute: Int,
    isTask: Boolean,
    missions: List<MissionConfig>,
    soundRef: String,
    volume: Float,
    vibrate: Boolean,
    wallpaperRef: String?,
    wallpaperDim: Float,
    snoozeMinutes: Int,
    motivational: String,
    is24: Boolean,
    onDismiss: () -> Unit,
) {
    val palette = LocalMorniePalette.current
    val context = LocalContext.current
    val container = LocalAppContainer.current
    val controller = rememberSoundPreviewController()
    var phase by remember { mutableStateOf(PreviewPhase.RINGING) }
    var muted by remember { mutableStateOf(false) }
    var showExitNote by remember { mutableStateOf(false) }
    val previewVolume = volume.coerceIn(0.05f, 1f)

    val (time, period) = TimeUtils.formatTimeWithPeriod(hour, minute, is24)
    val wallpaper = WallpaperCatalog.byRef(wallpaperRef)
    val top = wallpaper?.top ?: Sunshine
    val bottom = wallpaper?.bottom ?: Peach

    LaunchedEffect(Unit) {
        controller.play(soundRef, previewVolume, loop = true)
        if (vibrate) vibrateOnce(context)
        delay(300_000)
        onDismiss()
    }
    LaunchedEffect(muted) {
        controller.setVolume(if (muted) 0f else previewVolume)
    }
    LaunchedEffect(phase) {
        if (phase == PreviewPhase.MISSIONS) controller.play(soundRef, previewVolume, loop = true)
        if (phase == PreviewPhase.DONE) {
            controller.stop()
            delay(1_600)
            onDismiss()
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Brush.verticalGradient(listOf(top.darken(0.15f), bottom.darken(0.28f)))),
        ) {
            Box(
                Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = (0.18f + wallpaperDim * 0.5f).coerceIn(0f, 0.75f))),
            )
            when (phase) {
                PreviewPhase.RINGING -> {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .statusBarsPadding()
                            .navigationBarsPadding()
                            .padding(horizontal = 22.dp, vertical = 16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(50))
                                    .background(Color.Black.copy(alpha = 0.28f))
                                    .padding(horizontal = 10.dp, vertical = 5.dp),
                            ) {
                                Text(
                                    "ALARM PREVIEW",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = Color.White.copy(alpha = 0.9f),
                                )
                            }
                            Spacer(Modifier.weight(1f))
                            IconButton(onClick = { muted = !muted }) {
                                Icon(
                                    if (muted) Icons.Rounded.MusicOff else Icons.Rounded.VolumeUp,
                                    contentDescription = if (muted) "Unmute" else "Mute",
                                    tint = Color.White.copy(alpha = 0.9f),
                                )
                            }
                            IconButton(onClick = onDismiss) {
                                Icon(Icons.Rounded.Close, contentDescription = "Exit preview", tint = Color.White)
                            }
                        }
                        Spacer(Modifier.height(8.dp))
                        Text(
                            java.time.LocalDate.now().format(java.time.format.DateTimeFormatter.ofPattern("EEEE, d MMMM")).uppercase(),
                            style = MaterialTheme.typography.labelMedium,
                            color = Color.White.copy(alpha = 0.8f),
                        )
                        Row(verticalAlignment = Alignment.Bottom) {
                            Text(
                                time,
                                style = MaterialTheme.typography.displayLarge.copy(
                                    fontSize = 88.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    lineHeight = 94.sp,
                                ),
                                color = Color.White,
                            )
                            if (period.isNotBlank()) {
                                Text(
                                    period,
                                    style = MaterialTheme.typography.titleLarge,
                                    color = Color.White.copy(alpha = 0.86f),
                                    modifier = Modifier.padding(start = 5.dp, bottom = 14.dp),
                                )
                            }
                        }
                        Text(
                            label.ifBlank { "Alarm" },
                            style = MaterialTheme.typography.headlineSmall,
                            color = Color.White.copy(alpha = 0.95f),
                            textAlign = TextAlign.Center,
                        )
                        Spacer(Modifier.height(8.dp))
                        MornieMascot(
                            mood = if (isTask) MascotMood.ALARM else MascotMood.HAPPY,
                            modifier = Modifier.size(150.dp),
                        )
                        if (motivational.isNotBlank()) {
                            Text(
                                motivational,
                                style = MaterialTheme.typography.bodyMedium,
                                color = Color.White.copy(alpha = 0.86f),
                                textAlign = TextAlign.Center,
                            )
                        }
                        Spacer(Modifier.weight(1f))
                        if (snoozeMinutes > 0) {
                            Text(
                                "Snooze would offer $snoozeMinutes minutes",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White.copy(alpha = 0.72f),
                            )
                            Spacer(Modifier.height(8.dp))
                        }
                        if (isTask) {
                            PillButton(
                                text = "Start mission preview",
                                leading = Icons.Rounded.MusicNote,
                                onClick = { phase = PreviewPhase.MISSIONS },
                            )
                        } else {
                            PillButton(text = "Dismiss preview", onClick = { phase = PreviewPhase.DONE })
                        }
                        Spacer(Modifier.height(8.dp))
                        PillButton(
                            text = "Exit preview",
                            style = PillStyle.Ghost,
                            onClick = onDismiss,
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            "Preview only. Your alarm, history and snooze allowance are unchanged.",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.7f),
                            textAlign = TextAlign.Center,
                        )
                    }
                }
                PreviewPhase.MISSIONS -> {
                    Column(
                        Modifier
                            .fillMaxSize()
                            .statusBarsPadding()
                            .navigationBarsPadding(),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                "PREVIEW · missions",
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.onSurface,
                            )
                            Spacer(Modifier.weight(1f))
                            IconButton(onClick = { muted = !muted }) {
                                Icon(
                                    if (muted) Icons.Rounded.MusicOff else Icons.Rounded.VolumeUp,
                                    contentDescription = if (muted) "Unmute" else "Mute",
                                    tint = palette.onSurfaceMuted,
                                )
                            }
                            IconButton(onClick = onDismiss) {
                                Icon(Icons.Rounded.Close, contentDescription = "Exit preview", tint = palette.onSurface)
                            }
                        }
                        Box(Modifier.weight(1f)) {
                            MissionGate(
                                missions = missions,
                                container = container,
                                is24Hour = is24,
                                onAllComplete = { phase = PreviewPhase.DONE },
                                onEmergency = { onDismiss() },
                                title = label,
                            )
                        }
                    }
                }
                PreviewPhase.DONE -> {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(28.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                    ) {
                        SuccessCheck(visible = true, size = 92.dp)
                        Spacer(Modifier.height(16.dp))
                        Text(
                            "Preview finished",
                            style = MaterialTheme.typography.headlineMedium,
                            color = Color.White,
                            textAlign = TextAlign.Center,
                        )
                        Text(
                            "The alarm sound stopped. Your real alarm is still scheduled exactly as before.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color.White.copy(alpha = 0.8f),
                            textAlign = TextAlign.Center,
                        )
                    }
                }
            }
        }
    }
}

private enum class PreviewPhase { RINGING, MISSIONS, DONE }

private fun vibrateOnce(context: Context) {
    runCatching {
        val vibrator = context.getSystemService(Vibrator::class.java) ?: return
        if (!vibrator.hasVibrator()) return
        val pattern = longArrayOf(0, 180, 120, 260)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            vibrator.vibrate(VibrationEffect.createWaveform(pattern, -1))
        } else {
            @Suppress("DEPRECATION")
            vibrator.vibrate(pattern, -1)
        }
    }
}
