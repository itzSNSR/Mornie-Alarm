package com.mornie.alarm.ui.screens

import android.app.TimePickerDialog
import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.mornie.alarm.core.LocalAppContainer
import com.mornie.alarm.core.TimeUtils
import com.mornie.alarm.data.BuiltInSounds
import com.mornie.alarm.data.HabitEntity
import com.mornie.alarm.data.UserSettings
import com.mornie.alarm.ui.components.Chip
import com.mornie.alarm.ui.components.DayToggleRow
import com.mornie.alarm.ui.components.InlineChoiceRow
import com.mornie.alarm.ui.components.MornieCard
import com.mornie.alarm.ui.components.MornieDialog
import com.mornie.alarm.ui.components.MornieScaffold
import com.mornie.alarm.ui.components.MornieSwitch
import com.mornie.alarm.ui.components.MornieTextField
import com.mornie.alarm.ui.components.NumberStepper
import com.mornie.alarm.ui.components.PillButton
import com.mornie.alarm.ui.components.PillStyle
import com.mornie.alarm.ui.components.ScreenTitle
import com.mornie.alarm.ui.components.SectionHeader
import com.mornie.alarm.ui.components.SettingRow
import com.mornie.alarm.ui.components.SmallCardShape
import com.mornie.alarm.ui.theme.Lavender
import com.mornie.alarm.ui.theme.LocalMorniePalette
import com.mornie.alarm.ui.theme.Mint
import com.mornie.alarm.ui.theme.Peach
import com.mornie.alarm.ui.theme.Sunshine
import kotlinx.coroutines.launch
import java.time.LocalTime

private val HABIT_ICONS = listOf("water", "medicine", "book", "study", "walk", "stretch", "sleep", "food", "work", "star")
private val HABIT_COLORS = listOf("mint", "peach", "lavender", "sunshine")

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HabitEditorScreen(habitId: Long?, onBack: () -> Unit) {
    val container = LocalAppContainer.current
    val context = LocalContext.current
    val palette = LocalMorniePalette.current
    val scope = rememberCoroutineScope()
    val settings by container.settings.settings.collectAsStateWithLifecycle(UserSettings())
    val habitFlow = remember(habitId) { habitId?.let { container.db.habitDao().observeById(it) } }
    val existingState = if (habitFlow != null) {
        habitFlow.collectAsStateWithLifecycle(null)
    } else {
        remember { mutableStateOf<HabitEntity?>(null) }
    }
    val existing = existingState.value

    var initialized by rememberSaveable(habitId) { mutableStateOf(habitId == null) }
    var title by rememberSaveable { mutableStateOf("") }
    var description by rememberSaveable { mutableStateOf("") }
    var icon by rememberSaveable { mutableStateOf("water") }
    var color by rememberSaveable { mutableStateOf("mint") }
    var times by remember { mutableStateOf(listOf(LocalTime.of(9, 0))) }
    var daysMask by rememberSaveable { mutableIntStateOf(0b1111111) }
    var enabled by rememberSaveable { mutableStateOf(true) }
    var paused by rememberSaveable { mutableStateOf(false) }
    var soundMode by rememberSaveable { mutableStateOf("SHORT") }
    var soundSeconds by rememberSaveable { mutableIntStateOf(3) }
    var soundUri by remember { mutableStateOf<String?>(null) }
    var vibrate by rememberSaveable { mutableStateOf(true) }
    var track by rememberSaveable { mutableStateOf(false) }
    var dailyTarget by rememberSaveable { mutableIntStateOf(1) }
    var showStreak by rememberSaveable { mutableStateOf(false) }
    var showTimeDialog by remember { mutableStateOf(false) }
    var showDelete by remember { mutableStateOf(false) }

    val audioPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            runCatching { context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION) }
            soundUri = uri.toString()
            soundMode = "CUSTOM"
        }
    }

    LaunchedEffect(existing) {
        val h = existing
        if (!initialized && h != null) {
            title = h.title
            description = h.description
            icon = h.icon
            color = h.color
            times = TimeUtils.parseTimes(h.times).ifEmpty { listOf(LocalTime.of(9, 0)) }
            daysMask = h.daysMask
            enabled = h.enabled
            paused = h.paused
            soundMode = h.soundMode
            soundSeconds = h.soundSeconds
            soundUri = h.soundUri
            vibrate = h.vibrate
            track = h.trackCompletions
            dailyTarget = h.dailyTarget
            showStreak = h.showStreak
            initialized = true
        }
    }

    if (showTimeDialog) {
        val initial = times.lastOrNull() ?: LocalTime.of(9, 0)
        TimePickerDialog(
            context,
            { _, hour, minute ->
                val newTime = LocalTime.of(hour, minute)
                times = (times + newTime).distinct().sortedBy { it.toSecondOfDay() }
                showTimeDialog = false
            },
            initial.hour,
            initial.minute,
            android.text.format.DateFormat.is24HourFormat(context),
        ).show()
    }

    MornieScaffold { padding ->
        LazyColumn(
            contentPadding = PaddingValues(
                start = 20.dp,
                end = 20.dp,
                top = padding.calculateTopPadding() + 8.dp,
                bottom = 40.dp,
            ),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                ScreenTitle(
                    title = if (habitId == null) "New reminder" else "Edit reminder",
                    subtitle = "Sound is optional. So is tracking.",
                    onBack = onBack,
                )
            }
            item {
                MornieCard(contentPadding = PaddingValues(16.dp)) {
                    MornieTextField(label = "Reminder name", value = title, onValueChange = { title = it }, placeholder = "Drink water")
                    MornieTextField(
                        label = "Description (optional)",
                        value = description,
                        onValueChange = { description = it },
                        singleLine = false,
                        minLines = 2,
                    )
                    Text("Icon", style = MaterialTheme.typography.bodyMedium, color = palette.onSurfaceMuted)
                    androidx.compose.foundation.layout.FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        HABIT_ICONS.forEach { key ->
                            Chip(
                                text = habitEmoji(key),
                                selected = icon == key,
                                onClick = { icon = key },
                            )
                        }
                    }
                    Text("Colour", style = MaterialTheme.typography.bodyMedium, color = palette.onSurfaceMuted)
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        HABIT_COLORS.forEach { key ->
                            val c = when (key) {
                                "peach" -> Peach
                                "lavender" -> Lavender
                                "sunshine" -> Sunshine
                                else -> Mint
                            }
                            androidx.compose.foundation.layout.Box(
                                modifier = Modifier
                                    .size(if (color == key) 40.dp else 34.dp)
                                    .clip(CircleShape)
                                    .background(c)
                                    .clickable { color = key },
                            )
                        }
                    }
                }
            }
            item {
                SectionHeader(title = "Schedule")
                MornieCard(contentPadding = PaddingValues(16.dp)) {
                    Text("Times", style = MaterialTheme.typography.bodyMedium, color = palette.onSurfaceMuted)
                    times.forEach { time ->
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                TimeUtils.formatTime(time.hour, time.minute, true),
                                style = MaterialTheme.typography.titleMedium,
                                color = palette.onSurface,
                                modifier = Modifier.weight(1f),
                            )
                            Icon(
                                Icons.Rounded.Close,
                                contentDescription = "Remove time",
                                tint = palette.onSurfaceFaint,
                                modifier = Modifier.size(18.dp).clickable {
                                    if (times.size > 1) times = times - time
                                },
                            )
                        }
                    }
                    TextButton(onClick = { showTimeDialog = true }) {
                        Icon(Icons.Rounded.Add, contentDescription = null, tint = palette.onSurface)
                        Text(" Add another time", color = palette.onSurface)
                    }
                    Text("Days", style = MaterialTheme.typography.bodyMedium, color = palette.onSurfaceMuted)
                    DayToggleRow(selectedMask = daysMask, onToggle = { daysMask = daysMask xor it })
                    Text(
                        TimeUtils.dayMaskToLabel(daysMask),
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.onSurfaceMuted,
                    )
                }
            }
            item {
                SectionHeader(title = "Reminder sound")
                MornieCard(contentPadding = PaddingValues(16.dp)) {
                    InlineChoiceRow(
                        options = listOf(
                            "SILENT" to "Silent",
                            "VIBRATE" to "Vibrate only",
                            "SHORT" to "Short sound",
                            "CUSTOM" to "Custom audio",
                        ),
                        selected = soundMode,
                        onSelect = { mode ->
                            soundMode = mode
                            if (mode == "SHORT") soundUri = null
                        },
                    )
                    Text(
                        when (soundMode) {
                            "SILENT" -> "The notification appears without any sound."
                            "VIBRATE" -> "A short vibration and a silent notification."
                            "CUSTOM" -> "Use an audio file you choose. The sound stops automatically."
                            else -> "A gentle built-in ping that stops on its own."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.onSurfaceMuted,
                    )
                    if (soundMode == "SHORT" || soundMode == "CUSTOM") {
                        Text("Sound duration", style = MaterialTheme.typography.bodyMedium, color = palette.onSurfaceMuted)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf(1, 3, 5, 10, 15, 30).forEach { seconds ->
                                Chip("${seconds}s", selected = soundSeconds == seconds, onClick = { soundSeconds = seconds })
                            }
                        }
                        if (soundMode == "CUSTOM") {
                            SettingRow(
                                title = "Audio file",
                                subtitle = soundUri?.let { "Selected file" } ?: "Choose a local audio file",
                                onClick = { audioPicker.launch(arrayOf("audio/*")) },
                            )
                        }
                        Text(
                            "The sound stops automatically after the chosen duration. The notification stays available.",
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.onSurfaceMuted,
                        )
                    }
                    SettingRow(
                        title = "Vibrate",
                        subtitle = "Only when the sound mode allows it",
                        trailing = { MornieSwitch(vibrate, { vibrate = it }) },
                    )
                }
            }
            item {
                SectionHeader(title = "Tracking (optional)")
                MornieCard(contentPadding = PaddingValues(16.dp)) {
                    SettingRow(
                        title = "Track completions",
                        subtitle = "Adds history and streaks",
                        trailing = { MornieSwitch(track, { track = it }) },
                    )
                    if (track) {
                        NumberStepper(
                            value = dailyTarget,
                            onChange = { dailyTarget = it },
                            label = "Daily target",
                            min = 1,
                            max = 20,
                        )
                        SettingRow(
                            title = "Show streak",
                            subtitle = "Current streak on this reminder",
                            trailing = { MornieSwitch(showStreak, { showStreak = it }) },
                        )
                    }
                }
            }
            item {
                MornieCard(contentPadding = PaddingValues(16.dp)) {
                    SettingRow(
                        title = "Enabled",
                        subtitle = "Keep this reminder scheduled",
                        trailing = { MornieSwitch(enabled, { enabled = it }) },
                    )
                    SettingRow(
                        title = "Paused",
                        subtitle = "Temporarily pause without deleting",
                        trailing = { MornieSwitch(paused, { paused = it }) },
                    )
                    PrivacyNote()
                }
            }
            item {
                PillButton(
                    text = "Save reminder",
                    enabled = title.isNotBlank() && times.isNotEmpty(),
                    onClick = {
                        scope.launch {
                            val entity = HabitEntity(
                                id = existing?.id ?: 0L,
                                title = title,
                                description = description,
                                icon = icon,
                                color = color,
                                times = times.sortedBy { it.toSecondOfDay() }
                                    .joinToString(",") { "%02d:%02d".format(it.hour, it.minute) },
                                daysMask = daysMask,
                                enabled = enabled,
                                paused = paused,
                                soundMode = soundMode,
                                soundUri = when (soundMode) {
                                    "SHORT" -> BuiltInSounds.GENTLE_PING
                                    "CUSTOM" -> soundUri
                                    else -> null
                                },
                                soundSeconds = soundSeconds,
                                vibrate = vibrate && soundMode != "SILENT",
                                trackCompletions = track,
                                dailyTarget = dailyTarget,
                                showStreak = showStreak && track,
                                lastFiredAt = existing?.lastFiredAt,
                            )
                            val id = container.db.habitDao().upsert(entity)
                            val saved = container.db.habitDao().byId(if (entity.id > 0) entity.id else id)
                            if (saved != null) container.scheduler.scheduleHabit(saved, container.db.habitDao())
                            com.mornie.alarm.widgets.MornieWidgetUpdater.updateAll(context)
                            onBack()
                        }
                    },
                )
            }
            if (habitId != null) {
                item {
                    PillButton(
                        text = "Delete reminder",
                        style = PillStyle.Ghost,
                        leading = Icons.Rounded.Delete,
                        onClick = { showDelete = true },
                    )
                }
            }
            item { Spacer(Modifier.height(20.dp)) }
        }
    }
    if (showDelete) {
        MornieDialog(
            title = "Delete this reminder?",
            onDismiss = { showDelete = false },
            confirmLabel = "Delete",
            onConfirm = {
                showDelete = false
                scope.launch {
                    container.scheduler.cancelHabit(habitId!!)
                    container.db.habitDao().delete(habitId!!)
                    com.mornie.alarm.widgets.MornieWidgetUpdater.updateAll(context)
                    onBack()
                }
            },
        ) {
            Text("The reminder and its completion history will be removed.")
        }
    }
}

@Composable
private fun PrivacyNote() {
    val palette = LocalMorniePalette.current
    Text(
        "Your reminders are stored on this device. Mornie does not send them anywhere.",
        style = MaterialTheme.typography.bodySmall,
        color = palette.onSurfaceMuted,
    )
}
