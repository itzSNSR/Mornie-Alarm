package com.mornie.alarm.ui.screens

import android.app.DatePickerDialog
import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.mornie.alarm.alarm.AlarmScheduler
import com.mornie.alarm.audio.ShortSoundPlayer
import com.mornie.alarm.audio.SoundResolver
import com.mornie.alarm.core.LocalAppContainer
import com.mornie.alarm.core.TimeUtils
import com.mornie.alarm.data.AlarmEntity
import com.mornie.alarm.data.AlarmKind
import com.mornie.alarm.data.AlarmRepeatType
import com.mornie.alarm.data.BuiltInSounds
import com.mornie.alarm.data.MissionConfig
import com.mornie.alarm.data.MissionDifficulty
import com.mornie.alarm.data.MissionType
import com.mornie.alarm.data.UserSettings
import com.mornie.alarm.ui.components.CardShape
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
import com.mornie.alarm.ui.components.ValueRow
import com.mornie.alarm.ui.theme.LocalMorniePalette
import com.mornie.alarm.ui.util.rememberIs24Hour
import com.mornie.alarm.ui.wallpaper.WallpaperCatalog
import com.mornie.alarm.ui.wallpaper.WallpaperStore
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.LocalTime

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AlarmEditorScreen(
    alarmId: Long?,
    onBack: () -> Unit,
) {
    val container = LocalAppContainer.current
    val palette = LocalMorniePalette.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val settings by container.settings.settings.collectAsStateWithLifecycle(UserSettings())
    val is24 = rememberIs24Hour(settings)
    val existingFlow = remember(alarmId) {
        if (alarmId != null) container.db.alarmDao().observeById(alarmId) else null
    }
    val existingState = if (existingFlow != null) {
        existingFlow.collectAsStateWithLifecycle(null)
    } else {
        remember { mutableStateOf<AlarmEntity?>(null) }
    }
    val existing = existingState.value
    var initialized by rememberSaveable(alarmId) { mutableStateOf(alarmId == null) }

    var hour by rememberSaveable { mutableIntStateOf(7) }
    var minute by rememberSaveable { mutableIntStateOf(0) }
    var label by rememberSaveable { mutableStateOf("Wake up") }
    var enabled by rememberSaveable { mutableStateOf(true) }
    var kind by rememberSaveable { mutableStateOf(AlarmKind.NORMAL.name) }
    var repeatType by rememberSaveable { mutableStateOf(AlarmRepeatType.ONCE.name) }
    var repeatMask by rememberSaveable { mutableIntStateOf(0) }
    var specificDateEpochDay by remember { mutableStateOf<Long?>(null) }
    var soundRef by rememberSaveable { mutableStateOf(settings.defaultAlarmSound) }
    var volume by rememberSaveable { mutableFloatStateOf(0.8f) }
    var gradual by rememberSaveable { mutableStateOf(true) }
    var vibrate by rememberSaveable { mutableStateOf(true) }
    var snoozeEnabled by rememberSaveable { mutableStateOf(true) }
    var snoozeMinutes by rememberSaveable { mutableIntStateOf(settings.defaultSnoozeMinutes) }
    var maxSnoozes by rememberSaveable { mutableIntStateOf(settings.defaultMaxSnoozes) }
    var missions by remember { mutableStateOf<List<MissionConfig>>(emptyList()) }
    var wallpaperRef by rememberSaveable { mutableStateOf<String?>(null) }
    var wallpaperDim by rememberSaveable { mutableFloatStateOf(0f) }
    var upcomingMinutes by rememberSaveable { mutableIntStateOf(settings.defaultUpcomingMinutes) }
    var skipNextEpochDay by remember { mutableStateOf<Long?>(null) }
    var motivational by rememberSaveable { mutableStateOf("") }
    var missionDifficulty by rememberSaveable { mutableStateOf(settings.defaultMissionDifficulty) }

    var showTimePicker by remember { mutableStateOf(false) }
    var showSoundDialog by remember { mutableStateOf(false) }
    var showWallpaperDialog by remember { mutableStateOf(false) }
    var showMissionDialog by remember { mutableStateOf(false) }
    var showUpcomingDialog by remember { mutableStateOf(false) }
    var showDeleteDialog by remember { mutableStateOf(false) }
    var errorText by remember { mutableStateOf<String?>(null) }

    val previewPlayer = remember { ShortSoundPlayer() }
    val imagePicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) {
            scope.launch {
                val path = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                    WallpaperStore.import(context, uri)
                }
                if (path != null) wallpaperRef = path else errorText = "That image could not be opened."
            }
        }
    }
    val audioPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            soundRef = uri.toString()
        }
    }

    LaunchedEffect(existing) {
        val a = existing
        if (!initialized && a != null) {
            hour = a.hour
            minute = a.minute
            label = a.label
            enabled = a.enabled
            kind = a.kind
            repeatType = a.repeatType
            repeatMask = a.repeatMask
            specificDateEpochDay = a.specificDateEpochDay
            soundRef = a.soundUri
            volume = a.volume
            gradual = a.gradualVolume
            vibrate = a.vibrate
            snoozeEnabled = a.snoozeEnabled
            snoozeMinutes = a.snoozeMinutes
            maxSnoozes = a.maxSnoozes
            missions = MissionConfig.jsonToList(a.missionsJson)
            wallpaperRef = a.wallpaperRef
            wallpaperDim = a.wallpaperDim
            upcomingMinutes = a.upcomingMinutes
            skipNextEpochDay = a.skipNextEpochDay
            motivational = a.motivationalText
            missionDifficulty = missions.firstOrNull()?.difficulty ?: settings.defaultMissionDifficulty
            initialized = true
        }
    }

    val is24Dial = is24
    if (showTimePicker) {
        val state = rememberTimePickerState(initialHour = hour, initialMinute = minute, is24Hour = is24Dial)
        AlertDialog(
            onDismissRequest = { showTimePicker = false },
            containerColor = palette.surface,
            confirmButton = {
                TextButton(onClick = {
                    hour = state.hour
                    minute = state.minute
                    showTimePicker = false
                }) { Text("Set time", color = palette.onSurface) }
            },
            dismissButton = {
                TextButton(onClick = { showTimePicker = false }) { Text("Cancel", color = palette.onSurfaceMuted) }
            },
            text = {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    TimePicker(state = state)
                }
            },
        )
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
                    title = if (alarmId == null) "New alarm" else "Edit alarm",
                    subtitle = if (alarmId == null) "A gentle start, set your way." else null,
                    onBack = onBack,
                )
            }
            item {
                TimeCardEditor(
                    hour = hour,
                    minute = minute,
                    is24 = is24,
                    label = label,
                    onClick = { showTimePicker = true },
                )
            }
            item {
                MornieCard(contentPadding = PaddingValues(16.dp)) {
                    Text("Alarm type", style = MaterialTheme.typography.titleMedium, color = palette.onSurface)
                    Spacer(Modifier.height(8.dp))
                    InlineChoiceRow(
                        options = listOf(
                            AlarmKind.NORMAL.name to "Normal alarm",
                            AlarmKind.TASK.name to "Task alarm",
                        ),
                        selected = kind,
                        onSelect = { kind = it },
                    )
                    Text(
                        if (kind == AlarmKind.TASK.name) {
                            "Rings until you finish your missions. Emergency dismissal is always available."
                        } else {
                            "Rings until you dismiss or snooze it."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.onSurfaceMuted,
                    )
                }
            }
            item {
                MornieCard(contentPadding = PaddingValues(16.dp)) {
                    Text("Repeat", style = MaterialTheme.typography.titleMedium, color = palette.onSurface)
                    Spacer(Modifier.height(8.dp))
                    InlineChoiceRow(
                        options = listOf(
                            AlarmRepeatType.ONCE.name to "Once",
                            AlarmRepeatType.WEEKLY.name to "Weekly",
                            AlarmRepeatType.DATE.name to "Specific date",
                        ),
                        selected = repeatType,
                        onSelect = { repeatType = it },
                    )
                    if (repeatType == AlarmRepeatType.WEEKLY.name) {
                        Spacer(Modifier.height(10.dp))
                        DayToggleRow(
                            selectedMask = repeatMask,
                            onToggle = { day -> repeatMask = repeatMask xor day },
                        )
                        Text(
                            TimeUtils.dayMaskToLabel(repeatMask),
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.onSurfaceMuted,
                            modifier = Modifier.padding(top = 6.dp),
                        )
                    }
                    if (repeatType == AlarmRepeatType.DATE.name) {
                        Spacer(Modifier.height(6.dp))
                        ValueRow(
                            title = "Date",
                            value = specificDateEpochDay?.let { TimeUtils.formatShortDate(LocalDate.ofEpochDay(it)) } ?: "Choose",
                            onClick = {
                                val initial = specificDateEpochDay?.let { LocalDate.ofEpochDay(it) } ?: LocalDate.now()
                                DatePickerDialog(
                                    context,
                                    { _, year, month, day ->
                                        specificDateEpochDay = LocalDate.of(year, month + 1, day).toEpochDay()
                                    },
                                    initial.year,
                                    initial.monthValue - 1,
                                    initial.dayOfMonth,
                                ).apply { datePicker.minDate = System.currentTimeMillis() - 86_400_000L }.show()
                            },
                        )
                    }
                    if (skipNextEpochDay != null) {
                        Text(
                            "Next occurrence is skipped. Future repeats stay enabled.",
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.onSurfaceMuted,
                        )
                        TextButton(onClick = { skipNextEpochDay = null }) {
                            Text("Undo skip", color = palette.onSurface)
                        }
                    }
                }
            }
            item {
                MornieCard(contentPadding = PaddingValues(16.dp)) {
                    MornieTextField(label = "Alarm name", value = label, onValueChange = { label = it }, placeholder = "Wake up")
                }
            }
            item {
                SectionHeader(title = "Sound & vibration")
                MornieCard(contentPadding = PaddingValues(16.dp)) {
                    SettingRow(
                        title = "Alarm sound",
                        subtitle = SoundResolver.displayName(context, soundRef),
                        icon = Icons.Rounded.MusicNote,
                        onClick = { showSoundDialog = true },
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.VolumeUp, contentDescription = null, tint = palette.onSurfaceMuted, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(10.dp))
                        Slider(
                            value = volume,
                            onValueChange = { volume = it },
                            valueRange = 0.1f..1f,
                            modifier = Modifier.weight(1f),
                        )
                        Text("${(volume * 100).toInt()}%", style = MaterialTheme.typography.bodySmall, color = palette.onSurfaceMuted)
                    }
                    SettingRow(
                        title = "Gradual volume",
                        subtitle = "Increase gently over the first 25 seconds",
                        trailing = { MornieSwitch(gradual, { gradual = it }) },
                    )
                    SettingRow(
                        title = "Vibration",
                        subtitle = "Standard alarm pattern",
                        trailing = { MornieSwitch(vibrate, { vibrate = it }) },
                    )
                    TextButton(onClick = {
                        previewPlayer.play(context, soundRef, volume, 6)
                    }) {
                        Icon(Icons.Rounded.PlayArrow, contentDescription = null, tint = palette.onSurface)
                        Text("  Play preview", color = palette.onSurface)
                    }
                }
            }
            item {
                SectionHeader(title = "Snooze")
                MornieCard(contentPadding = PaddingValues(16.dp)) {
                    SettingRow(
                        title = "Allow snooze",
                        subtitle = "Show snooze while ringing",
                        trailing = { MornieSwitch(snoozeEnabled, { snoozeEnabled = it }) },
                    )
                    if (snoozeEnabled) {
                        Text("Snooze duration", style = MaterialTheme.typography.bodyMedium, color = palette.onSurfaceMuted)
                        InlineChoiceRow(
                            options = listOf(5, 10, 15, 20).map { it.toString() to "$it min" },
                            selected = snoozeMinutes.toString(),
                            onSelect = { snoozeMinutes = it.toIntOrNull() ?: 5 },
                        )
                        NumberStepper(
                            value = maxSnoozes,
                            onChange = { maxSnoozes = it },
                            label = "Maximum snoozes",
                            max = 10,
                        )
                    }
                }
            }
            item {
                SectionHeader(title = "Wake-up missions")
                MornieCard(contentPadding = PaddingValues(16.dp)) {
                    if (kind != AlarmKind.TASK.name) {
                        Text(
                            "Switch to a task alarm to require missions before dismissing.",
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.onSurfaceMuted,
                        )
                    } else {
                        Text(
                            "${missions.size} mission${if (missions.size == 1) "" else "s"} selected",
                            style = MaterialTheme.typography.titleSmall,
                            color = palette.onSurface,
                        )
                        missions.forEach { mission ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        missions = missions.filterNot { it.type == mission.type }
                                    }
                                    .padding(vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    missionLabel(mission.typeEnum),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = palette.onSurface,
                                    modifier = Modifier.weight(1f),
                                )
                                Icon(Icons.Rounded.Delete, contentDescription = "Remove mission", tint = palette.onSurfaceFaint, modifier = Modifier.size(18.dp))
                            }
                        }
                        TextButton(onClick = { showMissionDialog = true }) {
                            Icon(Icons.Rounded.Add, contentDescription = null, tint = palette.onSurface)
                            Text(" Add missions", color = palette.onSurface)
                        }
                        Text("Difficulty", style = MaterialTheme.typography.bodyMedium, color = palette.onSurfaceMuted)
                        InlineChoiceRow(
                            options = MissionDifficulty.entries.map { it.name to it.name.lowercase().replaceFirstChar { c -> c.uppercase() } },
                            selected = missionDifficulty,
                            onSelect = { selected ->
                                missionDifficulty = selected
                                missions = missions.map { it.copy(difficulty = selected) }
                            },
                        )
                    }
                }
            }
            item {
                SectionHeader(title = "Appearance")
                MornieCard(contentPadding = PaddingValues(16.dp)) {
                    SettingRow(
                        title = "Ringing wallpaper",
                        subtitle = when {
                            wallpaperRef == null -> "Built-in Sunshine"
                            wallpaperRef!!.startsWith("builtin:") -> WallpaperCatalog.byRef(wallpaperRef)?.title ?: "Built-in"
                            else -> "Your own photo"
                        },
                        icon = Icons.Rounded.Image,
                        onClick = { showWallpaperDialog = true },
                    )
                    MornieTextField(label = "Motivational line (optional)", value = motivational, onValueChange = { motivational = it })
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("Dimming", style = MaterialTheme.typography.bodyMedium, color = palette.onSurface, modifier = Modifier.weight(1f))
                        Text("${(wallpaperDim * 100).toInt()}%", style = MaterialTheme.typography.bodySmall, color = palette.onSurfaceMuted)
                    }
                    Slider(value = wallpaperDim, onValueChange = { wallpaperDim = it }, valueRange = 0f..0.8f)
                }
            }
            item {
                SectionHeader(title = "Upcoming reminder")
                MornieCard(contentPadding = PaddingValues(16.dp)) {
                    SettingRow(
                        title = "Remind me before this alarm",
                        subtitle = if (upcomingMinutes <= 0) "Off" else "$upcomingMinutes minutes before",
                        icon = Icons.Rounded.NotificationsActive,
                        onClick = { showUpcomingDialog = true },
                    )
                }
            }
            errorText?.let { message ->
                item {
                    Text(message, color = palette.danger, style = MaterialTheme.typography.bodySmall)
                }
            }
            item {
                PillButton(
                    text = if (alarmId == null) "Save alarm" else "Save changes",
                    onClick = {
                        if (skipNextEpochDay == null && repeatType == AlarmRepeatType.DATE.name &&
                            specificDateEpochDay != null && specificDateEpochDay!! < LocalDate.now().toEpochDay()
                        ) {
                            errorText = "Choose a date in the future."
                            return@PillButton
                        }
                        val effectiveMissions = if (kind == AlarmKind.TASK.name && missions.isEmpty()) {
                            listOf(MissionConfig(type = MissionType.MATH.name, difficulty = missionDifficulty, amount = 3))
                        } else {
                            missions
                        }
                        val entity = AlarmEntity(
                            id = existing?.id ?: 0L,
                            hour = hour,
                            minute = minute,
                            label = label,
                            enabled = enabled,
                            kind = kind,
                            repeatMask = if (repeatType == AlarmRepeatType.WEEKLY.name) repeatMask else 0,
                            repeatType = repeatType,
                            specificDateEpochDay = specificDateEpochDay,
                            soundUri = soundRef,
                            fallbackSoundUri = BuiltInSounds.DEFAULT_ALARM,
                            volume = volume,
                            gradualVolume = gradual,
                            vibrate = vibrate,
                            snoozeEnabled = snoozeEnabled,
                            snoozeMinutes = snoozeMinutes,
                            maxSnoozes = maxSnoozes,
                            missionsJson = MissionConfig.listToJson(effectiveMissions),
                            wallpaperRef = wallpaperRef,
                            wallpaperDim = wallpaperDim,
                            upcomingMinutes = upcomingMinutes,
                            skipNextEpochDay = skipNextEpochDay,
                            motivationalText = motivational,
                        )
                        scope.launch {
                            val id = container.db.alarmDao().upsert(entity)
                            val savedId = if (entity.id > 0) entity.id else id
                            val saved = container.db.alarmDao().byId(savedId)
                            if (saved != null) {
                                if (saved.enabled) {
                                    container.scheduler.schedule(saved, container.db.alarmDao())
                                } else {
                                    container.scheduler.cancel(saved.id)
                                    container.db.alarmDao().setNextTrigger(saved.id, null)
                                }
                            }
                            com.mornie.alarm.widgets.MornieWidgetUpdater.updateAll(context)
                            onBack()
                        }
                    },
                )
            }
            if (alarmId != null) {
                item {
                    PillButton(
                        text = "Delete alarm",
                        style = PillStyle.Ghost,
                        leading = Icons.Rounded.Delete,
                        onClick = { showDeleteDialog = true },
                    )
                }
            }
            item { Spacer(Modifier.height(24.dp)) }
        }
    }

    if (showSoundDialog) {
        SoundDialog(
            selected = soundRef,
            onSelect = { soundRef = it; showSoundDialog = false },
            onChooseFile = { showSoundDialog = false; audioPicker.launch(arrayOf("audio/*")) },
            onDismiss = { showSoundDialog = false },
        )
    }
    if (showWallpaperDialog) {
        WallpaperDialog(
            selected = wallpaperRef,
            onSelect = { wallpaperRef = it; showWallpaperDialog = false },
            onChoosePhoto = { showWallpaperDialog = false; imagePicker.launch("image/*") },
            onDismiss = { showWallpaperDialog = false },
        )
    }
    if (showMissionDialog) {
        MissionPickerDialog(
            initial = missions,
            onConfirm = { missions = it; showMissionDialog = false },
            onDismiss = { showMissionDialog = false },
        )
    }
    if (showUpcomingDialog) {
        MornieDialog(
            title = "Upcoming reminder",
            onDismiss = { showUpcomingDialog = false },
            confirmLabel = "Done",
            onConfirm = { showUpcomingDialog = false },
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(0, 5, 10, 15, 30).forEach { minutes ->
                    Row(
                        modifier = Modifier.fillMaxWidth().clickable {
                            upcomingMinutes = minutes
                            showUpcomingDialog = false
                        }.padding(vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            if (minutes == 0) "Off" else "$minutes minutes before",
                            style = MaterialTheme.typography.bodyLarge,
                            color = palette.onSurface,
                            modifier = Modifier.weight(1f),
                        )
                        if (upcomingMinutes == minutes) {
                            Text("Selected", style = MaterialTheme.typography.labelMedium, color = palette.onSurfaceMuted)
                        }
                    }
                }
            }
        }
    }
    if (showDeleteDialog) {
        MornieDialog(
            title = "Delete this alarm?",
            onDismiss = { showDeleteDialog = false },
            confirmLabel = "Delete",
            onConfirm = {
                showDeleteDialog = false
                scope.launch {
                    existing?.let {
                        container.db.occurrenceDao().deleteForAlarm(it.id)
                        container.scheduler.cancel(it.id)
                        container.db.alarmDao().delete(it.id)
                    }
                    com.mornie.alarm.widgets.MornieWidgetUpdater.updateAll(context)
                    onBack()
                }
            },
        ) {
            Text("This alarm and its history will be removed. This cannot be undone.")
        }
    }
}

@Composable
private fun TimeCardEditor(
    hour: Int,
    minute: Int,
    is24: Boolean,
    label: String,
    onClick: () -> Unit,
) {
    val palette = LocalMorniePalette.current
    val (time, computedPeriod) = TimeUtils.formatTimeWithPeriod(hour, minute, is24)
    val actualPeriod = computedPeriod
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(CardShape)
            .background(
                Brush.linearGradient(
                    listOf(palette.sunshine.copy(alpha = 0.9f), palette.peach.copy(alpha = 0.55f)),
                ),
            )
            .clickable(onClick = onClick)
            .padding(22.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Row(verticalAlignment = Alignment.Bottom) {
            Text(
                time,
                style = MaterialTheme.typography.displayLarge.copy(fontSize = 68.sp, fontWeight = FontWeight.ExtraBold),
                color = Color(0xFF4A3928),
            )
            if (actualPeriod.isNotBlank()) {
                Text(
                    actualPeriod,
                    style = MaterialTheme.typography.titleMedium,
                    color = Color(0xFF6B5233),
                    modifier = Modifier.padding(start = 6.dp, bottom = 14.dp),
                )
            }
        }
        Text(
            label.ifBlank { "Alarm" },
            style = MaterialTheme.typography.bodyMedium,
            color = Color(0xFF5B4632),
        )
        Text(
            "Tap to change the time",
            style = MaterialTheme.typography.labelSmall,
            color = Color(0xFF6B5233),
        )
    }
}

@Composable
private fun SoundDialog(
    selected: String,
    onSelect: (String) -> Unit,
    onChooseFile: () -> Unit,
    onDismiss: () -> Unit,
) {
    val palette = LocalMorniePalette.current
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = palette.surface,
        title = { Text("Choose a sound", style = MaterialTheme.typography.headlineSmall) },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Close") } },
        text = {
            LazyColumn(modifier = Modifier.height(360.dp)) {
                items(BuiltInSounds.all) { option ->
                    Row(
                        modifier = Modifier.fillMaxWidth().clickable { onSelect(option.ref) }.padding(vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(option.title, style = MaterialTheme.typography.titleSmall, color = palette.onSurface)
                            Text(option.description, style = MaterialTheme.typography.bodySmall, color = palette.onSurfaceMuted)
                        }
                        if (selected == option.ref) {
                            Text("Selected", style = MaterialTheme.typography.labelSmall, color = palette.onSurfaceMuted)
                        }
                    }
                }
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth().clickable(onClick = onChooseFile).padding(vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(Icons.Rounded.MusicNote, contentDescription = null, tint = palette.onSurfaceMuted)
                        Spacer(Modifier.width(8.dp))
                        Text("Choose an audio file", style = MaterialTheme.typography.titleSmall, color = palette.onSurface)
                    }
                }
                item {
                    Text(
                        "Remote music must be downloaded before it can be used by an alarm.",
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.onSurfaceMuted,
                    )
                }
            }
        },
    )
}

@Composable
private fun WallpaperDialog(
    selected: String?,
    onSelect: (String?) -> Unit,
    onChoosePhoto: () -> Unit,
    onDismiss: () -> Unit,
) {
    val palette = LocalMorniePalette.current
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = palette.surface,
        title = { Text("Ringing wallpaper", style = MaterialTheme.typography.headlineSmall) },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Close") } },
        text = {
            LazyColumn(modifier = Modifier.height(380.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth().clickable { onSelect(null) }.padding(vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text("Follow my default wallpaper", style = MaterialTheme.typography.bodyLarge, color = palette.onSurface)
                    }
                }
                items(WallpaperCatalog.all) { wallpaper ->
                    Row(
                        modifier = Modifier.fillMaxWidth().clickable { onSelect(wallpaper.ref) }.padding(vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(width = 56.dp, height = 40.dp)
                                .clip(SmallCardShape)
                                .background(Brush.verticalGradient(listOf(wallpaper.top, wallpaper.bottom))),
                        )
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(wallpaper.title, style = MaterialTheme.typography.titleSmall, color = palette.onSurface)
                            Text(wallpaper.description, style = MaterialTheme.typography.bodySmall, color = palette.onSurfaceMuted)
                        }
                        if (selected == wallpaper.ref) {
                            Text("Selected", style = MaterialTheme.typography.labelSmall, color = palette.onSurfaceMuted)
                        }
                    }
                }
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth().clickable(onClick = onChoosePhoto).padding(vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(Icons.Rounded.Image, contentDescription = null, tint = palette.onSurfaceMuted)
                        Spacer(Modifier.width(8.dp))
                        Text("Choose a photo", style = MaterialTheme.typography.titleSmall, color = palette.onSurface)
                    }
                    Text(
                        "Photos are copied into Mornie's private storage and work offline.",
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.onSurfaceMuted,
                    )
                }
            }
        },
    )
}

@Composable
private fun MissionPickerDialog(
    initial: List<MissionConfig>,
    onConfirm: (List<MissionConfig>) -> Unit,
    onDismiss: () -> Unit,
) {
    val palette = LocalMorniePalette.current
    val selected = remember { initial.map { it.type }.toMutableSet() }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = palette.surface,
        title = { Text("Wake-up missions", style = MaterialTheme.typography.headlineSmall) },
        confirmButton = {
            TextButton(onClick = {
                val result = selected.map { type ->
                    initial.firstOrNull { it.type == type }
                        ?: MissionConfig(type = type, amount = 3, difficulty = "MEDIUM")
                }
                onConfirm(result)
            }) { Text("Apply") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
        text = {
            LazyColumn(modifier = Modifier.height(400.dp)) {
                items(MissionType.entries.toList()) { type ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { if (!selected.add(type.name)) selected.remove(type.name) }
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Checkbox(
                            checked = type.name in selected,
                            onCheckedChange = { checked ->
                                if (checked) selected.add(type.name) else selected.remove(type.name)
                            },
                        )
                        Column(Modifier.weight(1f)) {
                            Text(missionLabel(type), style = MaterialTheme.typography.titleSmall, color = palette.onSurface)
                            Text(missionBlurb(type), style = MaterialTheme.typography.bodySmall, color = palette.onSurfaceMuted)
                        }
                    }
                }
            }
        },
    )
}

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
