package com.mornie.alarm.ui.screens

import android.app.DatePickerDialog
import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.layout.navigationBarsPadding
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
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.mornie.alarm.audio.ShortSoundPlayer
import com.mornie.alarm.audio.SoundResolver
import com.mornie.alarm.audio.rememberSoundPreviewController
import com.mornie.alarm.core.LocalAppContainer
import com.mornie.alarm.core.TimeUtils
import com.mornie.alarm.data.AlarmEntity
import com.mornie.alarm.data.AlarmKind
import com.mornie.alarm.data.AlarmRepeatType
import com.mornie.alarm.data.BuiltInSounds
import com.mornie.alarm.data.MissionConfig
import com.mornie.alarm.data.MissionType
import com.mornie.alarm.data.UserSettings
import com.mornie.alarm.ui.components.AudioTrimmerSheet
import com.mornie.alarm.ui.components.CardShape
import com.mornie.alarm.ui.components.Chip
import com.mornie.alarm.ui.components.DayToggleRow
import com.mornie.alarm.ui.components.InlineError
import com.mornie.alarm.ui.components.MornieCard
import com.mornie.alarm.ui.components.MornieDialog
import com.mornie.alarm.ui.components.MornieScaffold
import com.mornie.alarm.ui.components.MornieSegmentedControl
import com.mornie.alarm.ui.components.MornieSheet
import com.mornie.alarm.ui.components.MornieSwitch
import com.mornie.alarm.ui.components.MornieTextField
import com.mornie.alarm.ui.components.MornieTimeWheel
import com.mornie.alarm.ui.components.NumberStepper
import com.mornie.alarm.ui.components.PillButton
import com.mornie.alarm.ui.components.PillStyle
import com.mornie.alarm.ui.components.ProgressPill
import com.mornie.alarm.ui.components.ScreenTitle
import com.mornie.alarm.ui.components.SectionHeader
import com.mornie.alarm.ui.components.SettingRow
import com.mornie.alarm.ui.components.SmallCardShape
import com.mornie.alarm.ui.components.ValueRow
import com.mornie.alarm.ui.theme.LocalMorniePalette
import com.mornie.alarm.ui.theme.MornieSpacing
import com.mornie.alarm.ui.theme.darken
import com.mornie.alarm.ui.theme.lighten
import com.mornie.alarm.ui.util.rememberIs24Hour
import com.mornie.alarm.ui.wallpaper.WallpaperCatalog
import com.mornie.alarm.ui.wallpaper.WallpaperStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDate
import kotlin.math.absoluteValue

@Composable
fun AlarmEditorScreen(
    alarmId: Long?,
    onBack: () -> Unit,
    onOpenHabits: () -> Unit = {},
) {
    val container = LocalAppContainer.current
    val palette = LocalMorniePalette.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val settings by container.settings.settings.collectAsStateWithLifecycle(UserSettings())
    val is24 = rememberIs24Hour(settings)
    val assets by container.db.mediaDao().observeAll().collectAsStateWithLifecycle(emptyList())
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
    var errorText by remember { mutableStateOf<String?>(null) }

    var showTimeSheet by remember { mutableStateOf(false) }
    var showSoundSheet by remember { mutableStateOf(false) }
    var showWallpaperSheet by remember { mutableStateOf(false) }
    var showMissionLibrary by remember { mutableStateOf(false) }
    var configuringMission by remember { mutableStateOf<MissionConfig?>(null) }
    var previewMission by remember { mutableStateOf<MissionConfig?>(null) }
    var showAlarmPreview by remember { mutableStateOf(false) }
    var showTrimmer by remember { mutableStateOf(false) }
    var showDeleteDialog by remember { mutableStateOf(false) }

    val soundPreview = rememberSoundPreviewController()
    val previewState by soundPreview.state.collectAsStateWithLifecycle()

    val imagePicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) {
            scope.launch {
                val path = withContext(Dispatchers.IO) { WallpaperStore.import(context, uri) }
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
            soundPreview.stop()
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
            initialized = true
        }
    }

    val nextRing by produceState<Long?>(initialValue = null, hour, minute, repeatType, repeatMask, specificDateEpochDay, skipNextEpochDay) {
        while (true) {
            value = TimeUtils.nextAlarmOccurrence(
                hour = hour,
                minute = minute,
                repeatType = repeatType,
                repeatMask = repeatMask,
                specificDateEpochDay = specificDateEpochDay,
                skipNextEpochDay = skipNextEpochDay,
            )
            delay(1_000)
        }
    }

    fun previewSound() {
        if (previewState.ref == soundRef && previewState.active) {
            soundPreview.stop()
        } else {
            soundPreview.play(soundRef, volume)
        }
    }

    fun save() {
        if (kind == AlarmKind.HABIT.name) return
        if (repeatType == AlarmRepeatType.WEEKLY.name && repeatMask == 0) {
            errorText = "Choose at least one day, or use Once."
            return
        }
        if (repeatType == AlarmRepeatType.DATE.name && specificDateEpochDay == null) {
            errorText = "Choose a date for this alarm."
            return
        }
        val effectiveMissions = if (kind == AlarmKind.TASK.name && missions.isEmpty()) {
            listOf(MissionConfig(type = MissionType.MATH.name, amount = 3))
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
            fallbackSoundUri = BuiltInSounds.FALLBACK_ALARM,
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
            soundPreview.stop()
            onBack()
        }
    }

    MornieScaffold { padding ->
        Box(Modifier.fillMaxSize()) {
            LazyColumn(
                contentPadding = PaddingValues(
                    start = MornieSpacing.screen,
                    end = MornieSpacing.screen,
                    top = padding.calculateTopPadding() + 8.dp,
                    bottom = 158.dp,
                ),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                item {
                    ScreenTitle(
                        title = if (alarmId == null) "New alarm" else "Edit alarm",
                        subtitle = if (alarmId == null) "A gentle start, set your way." else null,
                        onBack = onBack,
                        actions = {
                            if (alarmId != null) {
                                IconButton(onClick = { showDeleteDialog = true }) {
                                    Icon(Icons.Rounded.Delete, contentDescription = "Delete alarm", tint = palette.onSurfaceMuted)
                                }
                            }
                        },
                    )
                }
                item {
                    AlarmTimeHero(
                        hour = hour,
                        minute = minute,
                        is24 = is24,
                        kind = kind,
                        label = label,
                        nextRing = nextRing,
                        onClick = { showTimeSheet = true },
                    )
                }
                item {
                    MornieCard(contentPadding = PaddingValues(16.dp)) {
                        Text("Alarm type", style = MaterialTheme.typography.titleMedium, color = palette.onSurface)
                        Spacer(Modifier.height(8.dp))
                        MornieSegmentedControl(
                            options = listOf(
                                AlarmKind.NORMAL.name to "Normal",
                                AlarmKind.TASK.name to "Missions",
                                AlarmKind.HABIT.name to "Habit",
                            ),
                            selected = kind,
                            onSelect = { kind = it },
                        )
                        Spacer(Modifier.height(8.dp))
                        Text(
                            when (kind) {
                                AlarmKind.TASK.name -> "Rings until you finish your missions. Emergency dismissal stays available."
                                AlarmKind.HABIT.name -> "Habit reminders have their own gentle schedule and optional sound."
                                else -> "Rings until you dismiss or snooze it."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.onSurfaceMuted,
                        )
                        if (kind == AlarmKind.HABIT.name) {
                            Spacer(Modifier.height(6.dp))
                            PillButton(
                                text = "Open habit reminders",
                                style = PillStyle.Mint,
                                onClick = onOpenHabits,
                            )
                        }
                    }
                }
                item {
                    MornieCard(contentPadding = PaddingValues(16.dp)) {
                        Text("Repeat", style = MaterialTheme.typography.titleMedium, color = palette.onSurface)
                        Spacer(Modifier.height(8.dp))
                        MornieSegmentedControl(
                            options = listOf(
                                AlarmRepeatType.ONCE.name to "Once",
                                AlarmRepeatType.WEEKLY.name to "Weekly",
                                AlarmRepeatType.DATE.name to "Date",
                            ),
                            selected = repeatType,
                            onSelect = { repeatType = it },
                        )
                        AnimatedVisibility(visible = repeatType == AlarmRepeatType.WEEKLY.name) {
                            Column {
                                Spacer(Modifier.height(10.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Chip("Every day", repeatMask == 0b1111111, { repeatMask = 0b1111111 })
                                    Chip("Weekdays", repeatMask == 0b0011111, { repeatMask = 0b0011111 })
                                    Chip("Weekend", repeatMask == 0b1100000, { repeatMask = 0b1100000 })
                                }
                                Spacer(Modifier.height(8.dp))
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
                        }
                        if (repeatType == AlarmRepeatType.DATE.name) {
                            Spacer(Modifier.height(6.dp))
                            ValueRow(
                                title = "Date",
                                value = specificDateEpochDay?.let {
                                    TimeUtils.formatShortDate(LocalDate.ofEpochDay(it))
                                } ?: "Choose",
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
                        MornieTextField(
                            label = "Alarm name",
                            value = label,
                            onValueChange = { label = it },
                            placeholder = "Wake up",
                        )
                        Spacer(Modifier.height(8.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("Enabled", style = MaterialTheme.typography.bodyLarge, color = palette.onSurface, modifier = Modifier.weight(1f))
                            MornieSwitch(enabled, { enabled = it })
                        }
                    }
                }
                item {
                    SectionHeader(title = "Sound & vibration")
                    MornieCard(contentPadding = PaddingValues(16.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(42.dp)
                                    .clip(CircleShape)
                                    .background(palette.accent.copy(alpha = 0.2f)),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(Icons.Rounded.MusicNote, contentDescription = null, tint = palette.onSurface, modifier = Modifier.size(20.dp))
                            }
                            Spacer(Modifier.width(10.dp))
                            Column(Modifier.weight(1f)) {
                                Text(
                                    SoundResolver.displayName(context, soundRef),
                                    style = MaterialTheme.typography.titleSmall,
                                    color = palette.onSurface,
                                )
                                Text(
                                    if (SoundResolver.trimWindow(soundRef) != null) "Trimmed clip · offline" else "Offline alarm sound",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = palette.onSurfaceMuted,
                                )
                            }
                            IconButton(onClick = { previewSound() }) {
                                Icon(
                                    if (previewState.active && previewState.ref == soundRef) Icons.Rounded.Stop else Icons.Rounded.PlayArrow,
                                    contentDescription = if (previewState.active) "Stop preview" else "Play preview",
                                    tint = palette.onSurface,
                                )
                            }
                        }
                        if (previewState.active && previewState.ref == soundRef) {
                            ProgressPill(
                                progress = if (previewState.durationMs > 0) {
                                    previewState.positionMs.toFloat() / previewState.durationMs
                                } else 0.02f,
                                modifier = Modifier.padding(vertical = 6.dp),
                            )
                            Text(
                                "Preview playing · ${SoundResolver.displayName(context, soundRef)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.success,
                            )
                        }
                        previewState.error?.let {
                            InlineError(text = it)
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.VolumeUp, contentDescription = null, tint = palette.onSurfaceMuted, modifier = Modifier.size(20.dp))
                            Spacer(Modifier.width(10.dp))
                            Slider(
                                value = volume,
                                onValueChange = {
                                    volume = it
                                    soundPreview.setVolume(it)
                                },
                                valueRange = 0.1f..1f,
                                modifier = Modifier.weight(1f),
                            )
                            Text("${(volume * 100).toInt()}%", style = MaterialTheme.typography.bodySmall, color = palette.onSurfaceMuted)
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            PillButton(
                                text = "Change sound",
                                style = PillStyle.Ghost,
                                modifier = Modifier.weight(1f),
                                onClick = { showSoundSheet = true },
                            )
                            PillButton(
                                text = "Trim",
                                style = PillStyle.Ghost,
                                modifier = Modifier.weight(1f),
                                onClick = {
                                    soundPreview.stop()
                                    showTrimmer = true
                                },
                            )
                        }
                        Spacer(Modifier.height(8.dp))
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
                        AnimatedVisibility(visible = snoozeEnabled) {
                            Column {
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    listOf(5, 10, 15, 20).forEach { minutes ->
                                        Chip("$minutes min", snoozeMinutes == minutes, { snoozeMinutes = minutes })
                                    }
                                }
                                NumberStepper(
                                    value = maxSnoozes,
                                    onChange = { maxSnoozes = it },
                                    label = "Maximum snoozes",
                                    max = 10,
                                )
                            }
                        }
                    }
                }
                item {
                    SectionHeader(title = "Wake-up missions")
                    MornieCard(contentPadding = PaddingValues(16.dp)) {
                        if (kind != AlarmKind.TASK.name) {
                            Text(
                                "Switch to a Missions alarm to require a task before dismissing.",
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.onSurfaceMuted,
                            )
                        } else {
                            if (missions.isEmpty()) {
                                Text(
                                    "No mission yet. If you save now, Mornie adds three maths questions.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = palette.onSurfaceMuted,
                                )
                                Spacer(Modifier.height(6.dp))
                            }
                            missions.forEachIndexed { index, mission ->
                                MissionEditorRow(
                                    config = mission,
                                    first = index == 0,
                                    last = index == missions.lastIndex,
                                    onUp = {
                                        missions = missions.toMutableList().apply {
                                            val previous = this[index - 1]
                                            this[index - 1] = this[index]
                                            this[index] = previous
                                        }
                                    },
                                    onDown = {
                                        missions = missions.toMutableList().apply {
                                            val next = this[index + 1]
                                            this[index + 1] = this[index]
                                            this[index] = next
                                        }
                                    },
                                    onConfigure = { configuringMission = mission },
                                    onPreview = { previewMission = mission },
                                    onRemove = { missions = missions.filterNot { it.type == mission.type } },
                                )
                            }
                            Spacer(Modifier.height(8.dp))
                            PillButton(
                                text = "Add or edit missions",
                                leading = Icons.Rounded.Add,
                                style = PillStyle.Lavender,
                                onClick = { showMissionLibrary = true },
                            )
                            Spacer(Modifier.height(6.dp))
                            Text(
                                "Every mission is free. Emergency dismissal remains available at all times.",
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.onSurfaceMuted,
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
                                wallpaperRef == null -> "Mornie Sunshine"
                                wallpaperRef!!.startsWith("builtin:") -> WallpaperCatalog.byRef(wallpaperRef)?.title ?: "Built-in"
                                else -> "Your own photo"
                            },
                            icon = Icons.Rounded.Image,
                            onClick = { showWallpaperSheet = true },
                        )
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("Dimming", style = MaterialTheme.typography.bodyMedium, color = palette.onSurface, modifier = Modifier.weight(1f))
                            Text("${(wallpaperDim * 100).toInt()}%", style = MaterialTheme.typography.bodySmall, color = palette.onSurfaceMuted)
                        }
                        Slider(value = wallpaperDim, onValueChange = { wallpaperDim = it }, valueRange = 0f..0.8f)
                        MornieTextField(
                            label = "Motivational line (optional)",
                            value = motivational,
                            onValueChange = { motivational = it },
                        )
                    }
                }
                item {
                    SectionHeader(title = "Upcoming reminder")
                    MornieCard(contentPadding = PaddingValues(16.dp)) {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf(0, 5, 10, 15, 30).forEach { minutes ->
                                Chip(
                                    if (minutes == 0) "Off" else "$minutes min",
                                    upcomingMinutes == minutes,
                                    { upcomingMinutes = minutes },
                                )
                            }
                        }
                        SettingRow(
                            title = "Remind me before this alarm",
                            subtitle = if (upcomingMinutes <= 0) "Off" else "$upcomingMinutes minutes before",
                            icon = Icons.Rounded.NotificationsActive,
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
                        text = "Preview the whole alarm",
                        leading = Icons.Rounded.PlayArrow,
                        style = PillStyle.Peach,
                        onClick = { showAlarmPreview = true },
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
                item { Spacer(Modifier.height(8.dp)) }
            }

            Column(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .background(
                        Brush.verticalGradient(
                            listOf(palette.background.copy(alpha = 0f), palette.background, palette.background),
                        ),
                    )
                    .navigationBarsPadding()
                    .padding(horizontal = MornieSpacing.screen, vertical = 12.dp),
            ) {
                PillButton(
                    text = if (alarmId == null) "Save alarm" else "Save changes",
                    enabled = kind != AlarmKind.HABIT.name,
                    onClick = { save() },
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    if (kind == AlarmKind.HABIT.name) "Habit reminders use their own editor." else "Saved as an offline alarm on this phone.",
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.onSurfaceMuted,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }

    if (showTimeSheet) {
        MornieSheet(onDismiss = { showTimeSheet = false }) {
            Text("Set the time", style = MaterialTheme.typography.headlineSmall, color = palette.onSurface)
            Spacer(Modifier.height(6.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Chip("7:00", hour == 7 && minute == 0, { hour = 7; minute = 0 })
                Chip("8:00", hour == 8 && minute == 0, { hour = 8; minute = 0 })
                Chip("+10 min", false, {
                    val total = (hour * 60 + minute + 10) % (24 * 60)
                    hour = total / 60
                    minute = total % 60
                })
                Chip("+30 min", false, {
                    val total = (hour * 60 + minute + 30) % (24 * 60)
                    hour = total / 60
                    minute = total % 60
                })
            }
            Spacer(Modifier.height(8.dp))
            MornieTimeWheel(
                hour = hour,
                minute = minute,
                is24Hour = is24,
                onHourChange = { hour = it },
                onMinuteChange = { minute = it },
            )
            Spacer(Modifier.height(10.dp))
            PillButton(text = "Done", onClick = { showTimeSheet = false })
        }
    }
    if (showSoundSheet) {
        SoundPickerSheet(
            selected = soundRef,
            assets = assets,
            volume = volume,
            onSelect = {
                soundRef = it
                soundPreview.stop()
                showSoundSheet = false
            },
            onChooseFile = {
                showSoundSheet = false
                audioPicker.launch(arrayOf("audio/*"))
            },
            onDismiss = { showSoundSheet = false },
        )
    }
    if (showWallpaperSheet) {
        WallpaperSheet(
            selected = wallpaperRef,
            dim = wallpaperDim,
            onDim = { wallpaperDim = it },
            onSelect = { wallpaperRef = it },
            onChoosePhoto = { imagePicker.launch("image/*") },
            onDismiss = { showWallpaperSheet = false },
        )
    }
    if (showMissionLibrary) {
        MissionLibrarySheet(
            initial = missions,
            soundRef = soundRef,
            volume = volume,
            onConfirm = { selected ->
                missions = selected
                showMissionLibrary = false
            },
            onDismiss = { showMissionLibrary = false },
        )
    }
    configuringMission?.let { mission ->
        MissionConfigSheet(
            initial = mission,
            soundRef = soundRef,
            volume = volume,
            onApply = { updated ->
                missions = missions.map { if (it.typeEnum == updated.typeEnum) updated else it }
                configuringMission = null
            },
            onDismiss = { configuringMission = null },
        )
    }
    previewMission?.let { mission ->
        MissionPreviewDialog(
            missions = listOf(mission),
            title = label.ifBlank { "Alarm" },
            soundRef = soundRef,
            volume = volume,
            is24 = is24,
            onDismiss = { previewMission = null },
        )
    }
    if (showTrimmer) {
        AudioTrimmerSheet(
            soundRef = soundRef,
            onApply = { trimmed ->
                soundRef = trimmed
                showTrimmer = false
                soundPreview.stop()
            },
            onDismiss = { showTrimmer = false },
        )
    }
    if (showAlarmPreview) {
        AlarmPreviewDialog(
            label = label,
            hour = hour,
            minute = minute,
            isTask = kind == AlarmKind.TASK.name,
            missions = missions.ifEmpty {
                listOf(MissionConfig(type = MissionType.MATH.name, amount = 3))
            },
            soundRef = soundRef,
            volume = volume,
            vibrate = vibrate,
            wallpaperRef = wallpaperRef,
            wallpaperDim = wallpaperDim,
            snoozeMinutes = if (snoozeEnabled) snoozeMinutes else 0,
            motivational = motivational,
            is24 = is24,
            onDismiss = { showAlarmPreview = false },
        )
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
private fun AlarmTimeHero(
    hour: Int,
    minute: Int,
    is24: Boolean,
    kind: String,
    label: String,
    nextRing: Long?,
    onClick: () -> Unit,
) {
    val palette = LocalMorniePalette.current
    val (time, period) = TimeUtils.formatTimeWithPeriod(hour, minute, is24)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(CardShape)
            .background(
                Brush.linearGradient(
                    listOf(
                        palette.sunshine.lighten(0.16f),
                        palette.sunshine,
                        palette.peach.copy(alpha = 0.92f),
                    ),
                ),
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 22.dp, vertical = 20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                when (kind) {
                    AlarmKind.TASK.name -> "MISSION ALARM"
                    AlarmKind.HABIT.name -> "HABIT REMINDER"
                    else -> "ALARM"
                },
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold, letterSpacing = 1.6.sp),
                color = Color(0xFF5B4122),
            )
            Spacer(Modifier.weight(1f))
            Text(
                "Tap to change",
                style = MaterialTheme.typography.labelSmall,
                color = Color(0xFF6B5233),
            )
        }
        Spacer(Modifier.height(4.dp))
        Row(verticalAlignment = Alignment.Bottom) {
            Text(
                time,
                style = MaterialTheme.typography.displayLarge.copy(
                    fontSize = 74.sp,
                    lineHeight = 78.sp,
                    fontWeight = FontWeight.ExtraBold,
                ),
                color = Color(0xFF3F3020),
            )
            if (period.isNotBlank()) {
                Text(
                    period,
                    style = MaterialTheme.typography.titleMedium,
                    color = Color(0xFF5B4122),
                    modifier = Modifier.padding(start = 6.dp, bottom = 14.dp),
                )
            }
        }
        Text(
            label.ifBlank { "Alarm" },
            style = MaterialTheme.typography.titleMedium,
            color = Color(0xFF4A3726),
        )
        Spacer(Modifier.height(6.dp))
        Text(
            when {
                nextRing == null -> "Choose a future time"
                nextRing - System.currentTimeMillis() <= 0 -> "Ringing now"
                else -> "Rings ${TimeUtils.describeRelativeDay(TimeUtils.dateOf(nextRing))} · in ${TimeUtils.formatRemainingShort(nextRing - System.currentTimeMillis())}"
            },
            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
            color = Color(0xFF5B4122),
            modifier = Modifier
                .background(Color.White.copy(alpha = 0.35f), RoundedCornerShape(50))
                .padding(horizontal = 12.dp, vertical = 5.dp),
        )
    }
}

@Composable
private fun MissionEditorRow(
    config: MissionConfig,
    first: Boolean,
    last: Boolean,
    onUp: () -> Unit,
    onDown: () -> Unit,
    onConfigure: () -> Unit,
    onPreview: () -> Unit,
    onRemove: () -> Unit,
) {
    val palette = LocalMorniePalette.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 3.dp)
            .clip(SmallCardShape)
            .background(palette.surfaceAlt)
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(34.dp)
                .clip(CircleShape)
                .background(palette.lavender.copy(alpha = 0.55f)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                missionIcon(config.typeEnum),
                contentDescription = null,
                tint = Color(0xFF2B2142),
                modifier = Modifier.size(18.dp),
            )
        }
        Spacer(Modifier.width(8.dp))
        Column(Modifier.weight(1f)) {
            Text(missionLabel(config.typeEnum), style = MaterialTheme.typography.titleSmall, color = palette.onSurface)
            Text(missionSummary(config), style = MaterialTheme.typography.bodySmall, color = palette.onSurfaceMuted)
        }
        Column {
            Row {
                IconButton(onClick = onUp, enabled = !first, modifier = Modifier.size(30.dp)) {
                    Icon(Icons.Rounded.KeyboardArrowUp, contentDescription = "Move up", tint = if (first) palette.onSurfaceFaint else palette.onSurfaceMuted, modifier = Modifier.size(18.dp))
                }
                IconButton(onClick = onDown, enabled = !last, modifier = Modifier.size(30.dp)) {
                    Icon(Icons.Rounded.KeyboardArrowDown, contentDescription = "Move down", tint = if (last) palette.onSurfaceFaint else palette.onSurfaceMuted, modifier = Modifier.size(18.dp))
                }
            }
            Row {
                IconButton(onClick = onConfigure, modifier = Modifier.size(30.dp)) {
                    Icon(Icons.Rounded.Tune, contentDescription = "Configure", tint = palette.onSurfaceMuted, modifier = Modifier.size(17.dp))
                }
                IconButton(onClick = onPreview, modifier = Modifier.size(30.dp)) {
                    Icon(Icons.Rounded.PlayArrow, contentDescription = "Preview with sound", tint = palette.onSurface, modifier = Modifier.size(19.dp))
                }
                IconButton(onClick = onRemove, modifier = Modifier.size(30.dp)) {
                    Icon(Icons.Rounded.Delete, contentDescription = "Remove", tint = palette.onSurfaceFaint, modifier = Modifier.size(16.dp))
                }
            }
        }
    }
}

@Composable
private fun SoundPickerSheet(
    selected: String,
    assets: List<com.mornie.alarm.data.MediaAssetEntity>,
    volume: Float,
    onSelect: (String) -> Unit,
    onChooseFile: () -> Unit,
    onDismiss: () -> Unit,
) {
    val palette = LocalMorniePalette.current
    val controller = rememberSoundPreviewController()
    val state by controller.state.collectAsStateWithLifecycle()
    var query by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("All") }
    val categories = listOf("All", "Gentle morning", "Nature", "Peaceful", "Energetic", "Reminder", "System", "My music")
    val builtIns = BuiltInSounds.all.filter {
        (category == "All" || it.category == category) &&
            (query.isBlank() || it.title.contains(query, ignoreCase = true))
    }
    val local = assets.filter {
        category in setOf("All", "My music") &&
            (query.isBlank() || it.displayName.contains(query, ignoreCase = true))
    }

    MornieSheet(onDismiss = onDismiss) {
        Text("Choose an alarm sound", style = MaterialTheme.typography.headlineSmall, color = palette.onSurface)
        Spacer(Modifier.height(8.dp))
        MornieTextField(label = "Search sounds", value = query, onValueChange = { query = it })
        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            categories.forEach { option ->
                Chip(option, category == option, { category = option })
            }
        }
        Spacer(Modifier.height(8.dp))
        LazyColumn(modifier = Modifier.height(320.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            items(builtIns, key = { it.ref }) { sound ->
                SoundPickerRow(
                    title = sound.title,
                    subtitle = "${sound.category} · ${if (sound.durationMs > 0) "${sound.durationMs / 1000}s" else "system"}",
                    selected = selected == sound.ref,
                    playing = state.ref == sound.ref && state.active,
                    onPlay = {
                        if (state.ref == sound.ref && state.active) controller.stop()
                        else controller.play(sound.ref, volume)
                    },
                    onClick = { onSelect(sound.ref) },
                )
            }
            items(local, key = { it.ref }) { asset ->
                SoundPickerRow(
                    title = asset.displayName,
                    subtitle = "Downloaded · offline",
                    selected = selected == asset.ref,
                    playing = state.ref == asset.ref && state.active,
                    onPlay = {
                        if (state.ref == asset.ref && state.active) controller.stop()
                        else controller.play(asset.ref, volume)
                    },
                    onClick = { onSelect(asset.ref) },
                )
            }
        }
        state.error?.let { InlineError(text = it) }
        Spacer(Modifier.height(8.dp))
        PillButton(text = "Choose a file", style = PillStyle.Ghost, onClick = onChooseFile)
        Spacer(Modifier.height(6.dp))
        Text(
            "Every alarm keeps an offline fallback, even if a file is moved or deleted.",
            style = MaterialTheme.typography.bodySmall,
            color = palette.onSurfaceMuted,
        )
    }
}

@Composable
private fun SoundPickerRow(
    title: String,
    subtitle: String,
    selected: Boolean,
    playing: Boolean,
    onPlay: () -> Unit,
    onClick: () -> Unit,
) {
    val palette = LocalMorniePalette.current
    val background by animateColorAsState(
        if (selected) palette.accent.copy(alpha = 0.18f) else palette.surfaceAlt,
        animationSpec = tween(180),
        label = "soundRow",
    )
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(SmallCardShape)
            .background(background)
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconButton(onClick = onPlay) {
            Icon(
                if (playing) Icons.Rounded.Stop else Icons.Rounded.PlayArrow,
                contentDescription = if (playing) "Stop preview" else "Play preview",
                tint = palette.onSurface,
            )
        }
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall, color = palette.onSurface)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = palette.onSurfaceMuted)
        }
        if (selected) {
            Text("Selected", style = MaterialTheme.typography.labelSmall, color = palette.success)
        }
    }
}

@Composable
private fun WallpaperSheet(
    selected: String?,
    dim: Float,
    onDim: (Float) -> Unit,
    onSelect: (String?) -> Unit,
    onChoosePhoto: () -> Unit,
    onDismiss: () -> Unit,
) {
    val palette = LocalMorniePalette.current
    MornieSheet(onDismiss = onDismiss, scroll = true) {
        Text("Ringing wallpaper", style = MaterialTheme.typography.headlineSmall, color = palette.onSurface)
        Text(
            "Every wallpaper works offline. Photos are copied into Mornie's private storage.",
            style = MaterialTheme.typography.bodySmall,
            color = palette.onSurfaceMuted,
        )
        Spacer(Modifier.height(10.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(SmallCardShape)
                .background(if (selected == null) palette.accent.copy(alpha = 0.18f) else palette.surfaceAlt)
                .clickable { onSelect(null) }
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text("Follow my default wallpaper", style = MaterialTheme.typography.bodyLarge, color = palette.onSurface, modifier = Modifier.weight(1f))
            if (selected == null) Text("Selected", style = MaterialTheme.typography.labelSmall, color = palette.success)
        }
        Spacer(Modifier.height(8.dp))
        WallpaperCatalog.all.forEach { wallpaper ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 3.dp)
                    .clip(SmallCardShape)
                    .background(if (selected == wallpaper.ref) palette.accent.copy(alpha = 0.18f) else palette.surfaceAlt)
                    .clickable { onSelect(wallpaper.ref) }
                    .padding(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .size(width = 58.dp, height = 40.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(Brush.verticalGradient(listOf(wallpaper.top, wallpaper.bottom))),
                )
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    Text(wallpaper.title, style = MaterialTheme.typography.titleSmall, color = palette.onSurface)
                    Text(wallpaper.description, style = MaterialTheme.typography.bodySmall, color = palette.onSurfaceMuted)
                }
                if (selected == wallpaper.ref) {
                    Text("Selected", style = MaterialTheme.typography.labelSmall, color = palette.success)
                }
            }
        }
        Spacer(Modifier.height(8.dp))
        PillButton(text = "Choose a photo", style = PillStyle.Ghost, onClick = onChoosePhoto)
        Spacer(Modifier.height(10.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Dimming", style = MaterialTheme.typography.bodyMedium, color = palette.onSurface, modifier = Modifier.weight(1f))
            Text("${(dim * 100).toInt()}%", style = MaterialTheme.typography.bodySmall, color = palette.onSurfaceMuted)
        }
        Slider(value = dim, onValueChange = onDim, valueRange = 0f..0.8f)
        PillButton(text = "Done", onClick = onDismiss)
    }
}
