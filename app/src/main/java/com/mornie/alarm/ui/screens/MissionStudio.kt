package com.mornie.alarm.ui.screens

import android.text.format.DateFormat
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AddAPhoto
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.Casino
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DirectionsRun
import androidx.compose.material.icons.rounded.DirectionsWalk
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.EmojiEmotions
import androidx.compose.material.icons.rounded.Extension
import androidx.compose.material.icons.rounded.Keyboard
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.MusicOff
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.QrCodeScanner
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.mornie.alarm.alarm.missions.MissionGate
import com.mornie.alarm.audio.rememberSoundPreviewController
import com.mornie.alarm.core.LocalAppContainer
import com.mornie.alarm.data.MissionConfig
import com.mornie.alarm.data.MissionCatalog
import com.mornie.alarm.data.MissionDifficulty
import com.mornie.alarm.data.MissionType
import com.mornie.alarm.ui.components.MornieCard
import com.mornie.alarm.ui.components.MornieSegmentedControl
import com.mornie.alarm.ui.components.MornieSheet
import com.mornie.alarm.ui.components.MornieTextField
import com.mornie.alarm.ui.components.NumberStepper
import com.mornie.alarm.ui.components.PillButton
import com.mornie.alarm.ui.components.PillStyle
import com.mornie.alarm.ui.components.ProgressPill
import com.mornie.alarm.ui.components.SuccessCheck
import com.mornie.alarm.ui.theme.LocalMorniePalette
import com.mornie.alarm.ui.theme.MornieSpacing
import kotlinx.coroutines.delay

fun missionLabel(type: MissionType): String = when (type) {
    MissionType.MATH -> "Maths"
    MissionType.SHAKE -> "Shake"
    MissionType.QR -> "QR / barcode"
    MissionType.PHOTO -> "Photo matching"
    MissionType.MEMORY -> "Memory"
    MissionType.TYPING -> "Typing"
    MissionType.STEP -> "Step counting"
    MissionType.COLOR -> "Color matching"
    MissionType.EMOJI -> "Emoji matching"
    MissionType.SIMON -> "Simon Says"
    MissionType.PUZZLE -> "Sliding puzzle"
    MissionType.DANCE -> "Dance / movement"
    MissionType.MOTIVATION -> "Motivation reading"
    MissionType.CUSTOM -> "Custom task"
    MissionType.RANDOM -> "Random mission"
}

fun missionBlurb(type: MissionType): String = when (type) {
    MissionType.MATH -> "Solve a few quick sums"
    MissionType.SHAKE -> "Shake your phone gently"
    MissionType.QR -> "Scan a code you registered"
    MissionType.PHOTO -> "Match a saved reference photo"
    MissionType.MEMORY -> "Repeat a pattern"
    MissionType.TYPING -> "Type a personal phrase"
    MissionType.STEP -> "Walk a few steps"
    MissionType.COLOR -> "Choose the named colour"
    MissionType.EMOJI -> "Find the matching emoji"
    MissionType.SIMON -> "Repeat a growing sequence"
    MissionType.PUZZLE -> "Slide tiles into order"
    MissionType.DANCE -> "Move in front of the camera"
    MissionType.MOTIVATION -> "Read your morning messages"
    MissionType.CUSTOM -> "Your own text task"
    MissionType.RANDOM -> "Pick from your missions"
}

fun missionIcon(type: MissionType): ImageVector = when (type) {
    MissionType.MATH -> Icons.Rounded.Calculate
    MissionType.SHAKE -> Icons.Rounded.Vibration
    MissionType.QR -> Icons.Rounded.QrCodeScanner
    MissionType.PHOTO -> Icons.Rounded.AddAPhoto
    MissionType.MEMORY -> Icons.Rounded.Memory
    MissionType.TYPING -> Icons.Rounded.Keyboard
    MissionType.STEP -> Icons.Rounded.DirectionsWalk
    MissionType.COLOR -> Icons.Rounded.Palette
    MissionType.EMOJI -> Icons.Rounded.EmojiEmotions
    MissionType.SIMON -> Icons.Rounded.Psychology
    MissionType.PUZZLE -> Icons.Rounded.Extension
    MissionType.DANCE -> Icons.Rounded.DirectionsRun
    MissionType.MOTIVATION -> Icons.Rounded.MenuBook
    MissionType.CUSTOM -> Icons.Rounded.EditNote
    MissionType.RANDOM -> Icons.Rounded.Casino
}

fun missionSummary(config: MissionConfig): String {
    val difficulty = config.difficultyEnum.name.lowercase().replaceFirstChar { it.uppercase() }
    return when (config.typeEnum) {
        MissionType.MATH -> "$difficulty · ${config.amount} questions"
        MissionType.SHAKE -> "$difficulty · ${config.amount} shakes"
        MissionType.STEP -> "$difficulty · ${config.amount} steps"
        MissionType.DANCE -> "$difficulty · move for ${config.amount}s"
        MissionType.TYPING -> "${config.amount} repetitions"
        MissionType.QR -> "Registered code"
        MissionType.PHOTO -> "Registered photo"
        MissionType.CUSTOM -> config.text.ifBlank { "Your own task" }
        MissionType.MOTIVATION -> config.text.ifBlank { "Your morning message" }
        MissionType.RANDOM -> "Picks one of your missions"
        MissionType.PUZZLE -> "$difficulty · ${config.amount} × ${config.amount}"
        MissionType.MEMORY, MissionType.SIMON -> "$difficulty · ${config.amount} rounds"
        else -> difficulty
    }
}

private fun defaultConfig(type: MissionType, difficulty: MissionDifficulty): MissionConfig = MissionConfig(
    type = type.name,
    difficulty = difficulty.name,
    amount = MissionCatalog.defaultAmount(type, difficulty),
    text = when (type) {
        MissionType.TYPING -> "I am awake and ready for today"
        MissionType.CUSTOM -> "Write your own wake-up task here"
        MissionType.MOTIVATION -> ""
        else -> ""
    },
)

/**
 * Mission library. Every mission is free and unlocked. Selection is local to the
 * sheet until Apply, so the alarm is never changed halfway through.
 */
@Composable
fun MissionLibrarySheet(
    initial: List<MissionConfig>,
    soundRef: String = "",
    volume: Float = 0.7f,
    onConfirm: (List<MissionConfig>) -> Unit,
    onDismiss: () -> Unit,
) {
    val palette = LocalMorniePalette.current
    var selected by remember { mutableStateOf(initial) }
    var editing by remember { mutableStateOf<MissionConfig?>(null) }
    val context = LocalContext.current
    val is24 = remember { DateFormat.is24HourFormat(context) }

    MornieSheet(onDismiss = onDismiss) {
        Text("Wake-up missions", style = MaterialTheme.typography.headlineSmall, color = palette.onSurface)
        Text(
            "All missions are free. Add one or more; they run in the order shown.",
            style = MaterialTheme.typography.bodySmall,
            color = palette.onSurfaceMuted,
        )
        Spacer(Modifier.height(10.dp))
        LazyColumn(
            modifier = Modifier.height(430.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            items(MissionType.entries.toList()) { type ->
                val existing = selected.firstOrNull { it.typeEnum == type }
                MissionLibraryRow(
                    type = type,
                    selected = existing != null,
                    onClick = {
                        selected = if (existing == null) {
                            selected + defaultConfig(type, MissionDifficulty.MEDIUM)
                        } else {
                            selected.filterNot { it.typeEnum == type }
                        }
                    },
                    onConfigure = existing?.let { config ->
                        { editing = config }
                    },
                )
            }
        }
        Spacer(Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            PillButton(
                text = "Cancel",
                style = PillStyle.Ghost,
                modifier = Modifier.weight(1f),
                onClick = onDismiss,
            )
            PillButton(
                text = "Apply ${selected.size}",
                modifier = Modifier.weight(1f),
                onClick = { onConfirm(selected) },
            )
        }
    }

    editing?.let { config ->
        MissionConfigSheet(
            initial = config,
            soundRef = soundRef,
            volume = volume,
            onApply = { updated ->
                selected = selected.map { if (it.typeEnum == updated.typeEnum) updated else it }
                editing = null
            },
            onDismiss = { editing = null },
        )
    }
}

@Composable
private fun MissionLibraryRow(
    type: MissionType,
    selected: Boolean,
    onClick: () -> Unit,
    onConfigure: (() -> Unit)?,
) {
    val palette = LocalMorniePalette.current
    MornieCard(
        onClick = onClick,
        elevation = if (selected) 3.dp else 1.dp,
        border = selected,
        color = if (selected) palette.surface else palette.surface,
        contentPadding = PaddingValues(12.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(if (selected) palette.lavender else palette.surfaceAlt),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    missionIcon(type),
                    contentDescription = null,
                    tint = if (selected) androidx.compose.ui.graphics.Color(0xFF2B2142) else palette.onSurfaceMuted,
                    modifier = Modifier.size(20.dp),
                )
            }
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Text(missionLabel(type), style = MaterialTheme.typography.titleSmall, color = palette.onSurface)
                Text(missionBlurb(type), style = MaterialTheme.typography.bodySmall, color = palette.onSurfaceMuted)
            }
            if (selected) {
                Icon(Icons.Rounded.CheckCircle, contentDescription = "Selected", tint = palette.success)
                if (onConfigure != null) {
                    IconButton(onClick = onConfigure) {
                        Icon(Icons.Rounded.Tune, contentDescription = "Configure mission", tint = palette.onSurfaceMuted, modifier = Modifier.size(19.dp))
                    }
                }
            } else {
                Icon(Icons.Rounded.Add, contentDescription = null, tint = palette.onSurfaceFaint, modifier = Modifier.size(18.dp))
            }
        }
    }
}

/**
 * Per-mission configuration with real state. The preview button runs the real
 * mission engine with the selected alarm sound.
 */
@Composable
fun MissionConfigSheet(
    initial: MissionConfig,
    soundRef: String,
    volume: Float,
    onApply: (MissionConfig) -> Unit,
    onDismiss: () -> Unit,
) {
    val palette = LocalMorniePalette.current
    var config by remember { mutableStateOf(initial) }
    var previewing by remember { mutableStateOf(false) }
    val context = LocalContext.current
    val is24 = remember { DateFormat.is24HourFormat(context) }
    val type = config.typeEnum
    val canPreview = soundRef.isNotBlank()

    MornieSheet(onDismiss = onDismiss, scroll = true) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(missionIcon(type), contentDescription = null, tint = palette.onSurfaceMuted)
            Spacer(Modifier.width(8.dp))
            Column(Modifier.weight(1f)) {
                Text(missionLabel(type), style = MaterialTheme.typography.headlineSmall, color = palette.onSurface)
                Text(missionBlurb(type), style = MaterialTheme.typography.bodySmall, color = palette.onSurfaceMuted)
            }
        }
        Spacer(Modifier.height(12.dp))
        if (type !in setOf(MissionType.QR, MissionType.PHOTO, MissionType.RANDOM)) {
            Text("Difficulty", style = MaterialTheme.typography.labelLarge, color = palette.onSurface)
            Spacer(Modifier.height(6.dp))
            MornieSegmentedControl(
                options = MissionDifficulty.entries.map {
                    it.name to it.name.lowercase().replaceFirstChar { c -> c.uppercase() }
                },
                selected = config.difficulty,
                onSelect = { value ->
                    val difficulty = MissionDifficulty.valueOf(value)
                    config = config.copy(
                        difficulty = value,
                        amount = MissionCatalog.defaultAmount(type, difficulty),
                    )
                },
            )
            Spacer(Modifier.height(10.dp))
        }
        when (type) {
            MissionType.TYPING -> {
                MornieTextField(
                    label = "Phrase to type",
                    value = config.text,
                    onValueChange = { config = config.copy(text = it) },
                )
                Spacer(Modifier.height(8.dp))
                NumberStepper(
                    value = config.amount,
                    onChange = { config = config.copy(amount = it) },
                    label = "Repetitions",
                    min = 1,
                    max = 5,
                )
            }
            MissionType.CUSTOM -> {
                MornieTextField(
                    label = "Your task",
                    value = config.text,
                    onValueChange = { config = config.copy(text = it) },
                    singleLine = false,
                    minLines = 2,
                )
            }
            MissionType.MOTIVATION -> {
                MornieTextField(
                    label = "Message to read (optional)",
                    value = config.text,
                    onValueChange = { config = config.copy(text = it) },
                    singleLine = false,
                    minLines = 2,
                )
                Text(
                    "Leave empty to use the messages saved in Motivation.",
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.onSurfaceMuted,
                )
            }
            MissionType.QR -> {
                MissionText("Uses the codes registered in Settings → Missions. Add at least one code before the alarm rings.")
            }
            MissionType.PHOTO -> {
                MissionText("Uses the reference photo registered in Settings → Missions. Take it again if the scene changes.")
            }
            MissionType.DANCE -> {
                NumberStepper(
                    value = config.amount,
                    onChange = { config = config.copy(amount = it) },
                    label = "Seconds of movement",
                    min = 5,
                    max = 90,
                    step = 5,
                )
            }
            MissionType.SHAKE -> {
                NumberStepper(
                    value = config.amount,
                    onChange = { config = config.copy(amount = it) },
                    label = "Shakes required",
                    min = 5,
                    max = 60,
                    step = 5,
                )
            }
            MissionType.STEP -> {
                NumberStepper(
                    value = config.amount,
                    onChange = { config = config.copy(amount = it) },
                    label = "Steps required",
                    min = 5,
                    max = 80,
                    step = 5,
                )
            }
            MissionType.PUZZLE -> {
                NumberStepper(
                    value = config.amount,
                    onChange = { config = config.copy(amount = it) },
                    label = "Grid size",
                    min = 3,
                    max = 5,
                )
            }
            MissionType.MATH -> {
                NumberStepper(
                    value = config.amount,
                    onChange = { config = config.copy(amount = it) },
                    label = "Questions",
                    min = 1,
                    max = 12,
                )
            }
            MissionType.MEMORY, MissionType.SIMON -> {
                NumberStepper(
                    value = config.amount,
                    onChange = { config = config.copy(amount = it) },
                    label = "Rounds",
                    min = 1,
                    max = 8,
                )
            }
            else -> {
                NumberStepper(
                    value = config.amount,
                    onChange = { config = config.copy(amount = it) },
                    label = "Rounds",
                    min = 1,
                    max = 10,
                )
            }
        }
        Spacer(Modifier.height(14.dp))
        if (canPreview) {
            PillButton(
                text = "Preview with sound",
                leading = Icons.Rounded.MusicNote,
                style = PillStyle.Lavender,
                onClick = { previewing = true },
            )
            Spacer(Modifier.height(8.dp))
            Text(
                "The real mission runs, with your selected alarm sound. It does not change this alarm.",
                style = MaterialTheme.typography.bodySmall,
                color = palette.onSurfaceMuted,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(8.dp))
        } else {
            Text(
                "Choose an alarm sound in the alarm editor to preview this mission with audio.",
                style = MaterialTheme.typography.bodySmall,
                color = palette.onSurfaceMuted,
            )
            Spacer(Modifier.height(8.dp))
        }
        PillButton(text = "Apply", onClick = { onApply(config) })
    }

    if (previewing) {
        MissionPreviewDialog(
            missions = listOf(config),
            title = "Mission preview",
            soundRef = soundRef,
            volume = volume,
            is24 = is24,
            onDismiss = { previewing = false },
        )
    }
}

@Composable
private fun MissionText(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.bodySmall,
        color = LocalMorniePalette.current.onSurfaceMuted,
    )
}

/**
 * Runs the actual mission engine with the actual alarm sound. It never touches
 * schedules, history, streaks or snooze counters.
 */
@Composable
fun MissionPreviewDialog(
    missions: List<MissionConfig>,
    title: String,
    soundRef: String,
    volume: Float,
    is24: Boolean,
    onDismiss: () -> Unit,
) {
    val palette = LocalMorniePalette.current
    val container = LocalAppContainer.current
    val controller = rememberSoundPreviewController()
    var completed by remember { mutableStateOf(false) }
    var muted by remember { mutableStateOf(false) }
    val previewVolume = volume.coerceIn(0.05f, 1f)

    LaunchedEffect(Unit) {
        if (soundRef.isNotBlank()) controller.play(soundRef, previewVolume, loop = true)
        delay(180_000)
        onDismiss()
    }
    LaunchedEffect(muted) {
        controller.setVolume(if (muted) 0f else previewVolume)
    }
    LaunchedEffect(completed) {
        if (completed) {
            controller.stop()
            delay(1_600)
            onDismiss()
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false,
        ),
    ) {
        Box(Modifier.fillMaxSize().background(palette.background)) {
            Column(Modifier.fillMaxSize()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        modifier = Modifier
                            .clip(androidx.compose.foundation.shape.RoundedCornerShape(50))
                            .background(palette.accent.copy(alpha = 0.22f))
                            .padding(horizontal = 10.dp, vertical = 5.dp),
                    ) {
                        Text(
                            "PREVIEW",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = palette.onSurface,
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                    Text(
                        "This does not change your alarm",
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.onSurfaceMuted,
                        modifier = Modifier.weight(1f),
                    )
                    IconButton(onClick = {
                        muted = !muted
                    }) {
                        Icon(
                            if (muted) Icons.Rounded.MusicOff else Icons.Rounded.VolumeUp,
                            contentDescription = if (muted) "Unmute preview" else "Mute preview",
                            tint = palette.onSurfaceMuted,
                        )
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Rounded.Close, contentDescription = "Exit preview", tint = palette.onSurface)
                    }
                }
                if (completed) {
                    Column(
                        modifier = Modifier.fillMaxSize().padding(28.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                    ) {
                        SuccessCheck(visible = true)
                        Spacer(Modifier.height(16.dp))
                        Text("Mission complete", style = MaterialTheme.typography.headlineSmall, color = palette.onSurface)
                        Text(
                            "The sound stopped and your real alarm is unchanged.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = palette.onSurfaceMuted,
                            textAlign = TextAlign.Center,
                        )
                    }
                } else {
                    Box(Modifier.fillMaxSize()) {
                        MissionGate(
                            missions = missions,
                            container = container,
                            is24Hour = is24,
                            onAllComplete = { completed = true },
                            onEmergency = {
                                controller.stop()
                                onDismiss()
                            },
                            title = title,
                        )
                        Box(
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .padding(bottom = 18.dp)
                                .clip(androidx.compose.foundation.shape.RoundedCornerShape(50))
                                .background(palette.surface.copy(alpha = 0.9f))
                                .clickable {
                                    controller.stop()
                                    onDismiss()
                                }
                                .padding(horizontal = 18.dp, vertical = 10.dp),
                        ) {
                            Text(
                                "Exit preview",
                                style = MaterialTheme.typography.labelLarge,
                                color = palette.onSurface,
                            )
                        }
                    }
                }
            }
        }
    }
}
