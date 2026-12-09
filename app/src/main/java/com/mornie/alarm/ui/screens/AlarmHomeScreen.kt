package com.mornie.alarm.ui.screens

import android.text.format.DateFormat
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.NotificationsOff
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.mornie.alarm.core.LocalAppContainer
import com.mornie.alarm.core.TimeUtils
import com.mornie.alarm.data.AlarmEntity
import com.mornie.alarm.data.AlarmKind
import com.mornie.alarm.data.MissionConfig
import com.mornie.alarm.data.UserSettings
import com.mornie.alarm.ui.components.EmptyState
import com.mornie.alarm.ui.components.MascotKind
import com.mornie.alarm.ui.components.MascotMood
import com.mornie.alarm.ui.components.MornieCard
import com.mornie.alarm.ui.components.MornieDialog
import com.mornie.alarm.ui.components.MornieMascot
import com.mornie.alarm.ui.components.MornieScaffold
import com.mornie.alarm.ui.components.MornieSwitch
import com.mornie.alarm.ui.components.PillButton
import com.mornie.alarm.ui.components.SectionHeader
import com.mornie.alarm.ui.components.SmallPill
import com.mornie.alarm.ui.components.TimeCard
import com.mornie.alarm.ui.components.Wordmark
import com.mornie.alarm.ui.theme.LocalMorniePalette
import com.mornie.alarm.ui.theme.MornieSpacing
import com.mornie.alarm.ui.theme.Sunshine
import com.mornie.alarm.ui.theme.darken
import com.mornie.alarm.ui.theme.lighten
import com.mornie.alarm.ui.util.greetingForHour
import com.mornie.alarm.ui.util.rememberIs24Hour
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.LocalTime

@Composable
fun AlarmHomeScreen(
    onOpenEditor: (Long?) -> Unit,
    onOpenSettings: () -> Unit,
    onOpenMore: () -> Unit,
    onOpenPermissions: () -> Unit,
    onOpenHistory: () -> Unit,
) {
    val container = LocalAppContainer.current
    val context = LocalContext.current
    val palette = LocalMorniePalette.current
    val scope = rememberCoroutineScope()
    val alarms by container.db.alarmDao().observeAll().collectAsStateWithLifecycle(emptyList())
    val nextAlarm by container.db.alarmDao().observeNextAlarm().collectAsStateWithLifecycle(null)
    val settings by container.settings.settings.collectAsStateWithLifecycle(UserSettings())
    val is24 = rememberIs24Hour(settings)
    val now by produceState(System.currentTimeMillis()) {
        while (true) {
            value = System.currentTimeMillis()
            delay(15_000)
        }
    }
    var permissionRefresh by remember { mutableIntStateOf(0) }
    LifecycleResumeEffect(Unit) {
        permissionRefresh++
        onPauseOrDispose { }
    }
    val exactAllowed = remember(permissionRefresh) { container.scheduler.canScheduleExact() }
    val notificationsAllowed = remember(permissionRefresh) { com.mornie.alarm.core.Notifications.canPost(context) }
    val greeting = greetingForHour(LocalTime.now().hour)

    var previewAlarm by remember { mutableStateOf<AlarmEntity?>(null) }
    var deleteAlarm by remember { mutableStateOf<AlarmEntity?>(null) }

    MornieScaffold { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxWidth(),
            contentPadding = PaddingValues(
                start = MornieSpacing.screen,
                end = MornieSpacing.screen,
                top = padding.calculateTopPadding() + 10.dp,
                bottom = 132.dp,
            ),
            verticalArrangement = Arrangement.spacedBy(11.dp),
        ) {
            item {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Wordmark(modifier = Modifier.weight(1f))
                    IconButton(onClick = onOpenHistory) {
                        Icon(Icons.Rounded.History, contentDescription = "Alarm history", tint = palette.onSurfaceMuted)
                    }
                    IconButton(onClick = onOpenMore) {
                        Icon(Icons.Rounded.GridView, contentDescription = "More tools", tint = palette.onSurfaceMuted)
                    }
                    IconButton(onClick = onOpenSettings) {
                        Icon(Icons.Rounded.Settings, contentDescription = "Settings", tint = palette.onSurfaceMuted)
                    }
                }
            }
            item {
                Column(modifier = Modifier.padding(top = 2.dp, bottom = 2.dp)) {
                    Text(greeting, style = MaterialTheme.typography.headlineLarge, color = palette.onSurface)
                    Text(
                        TimeUtils.formatDate(LocalDate.now()),
                        style = MaterialTheme.typography.bodyMedium,
                        color = palette.onSurfaceMuted,
                    )
                }
            }
            if (!exactAllowed || !notificationsAllowed) {
                item {
                    PermissionWarningCard(
                        exactAllowed = exactAllowed,
                        notificationsAllowed = notificationsAllowed,
                        onClick = onOpenPermissions,
                    )
                }
            }
            if (nextAlarm != null) {
                item {
                    NextAlarmCard(
                        alarm = nextAlarm!!,
                        now = now,
                        is24 = is24,
                        onClick = { onOpenEditor(nextAlarm!!.id) },
                    )
                }
            } else {
                item {
                    FirstRunCard(onCreate = { onOpenEditor(null) })
                }
            }
            item {
                Spacer(Modifier.height(4.dp))
                SectionHeader(
                    title = "Your alarms",
                    actionLabel = if (alarms.isEmpty()) null else "${alarms.size}",
                )
            }
            if (alarms.isEmpty()) {
                item {
                    EmptyState(
                        title = "No alarms yet",
                        body = "A fresh start begins with one little alarm.",
                        mood = MascotMood.SLEEPY,
                        actionLabel = "Create your first alarm",
                        onAction = { onOpenEditor(null) },
                    )
                }
            } else {
                items(alarms, key = { it.id }) { alarm ->
                    AlarmRow(
                        alarm = alarm,
                        is24 = is24,
                        onClick = { onOpenEditor(alarm.id) },
                        onToggle = { enabled ->
                            scope.launch {
                                container.db.alarmDao().setEnabled(alarm.id, enabled)
                                if (enabled) {
                                    container.scheduler.schedule(alarm.copy(enabled = true), container.db.alarmDao())
                                } else {
                                    container.scheduler.cancel(alarm.id)
                                    container.db.alarmDao().setNextTrigger(alarm.id, null)
                                }
                            }
                        },
                        onPreview = { previewAlarm = alarm },
                        onDuplicate = {
                            scope.launch {
                                val copy = alarm.copy(
                                    id = 0L,
                                    label = alarm.label.ifBlank { "Alarm" } + " copy",
                                    enabled = false,
                                    nextTriggerAt = null,
                                    skipNextEpochDay = null,
                                )
                                container.db.alarmDao().upsert(copy)
                                com.mornie.alarm.widgets.MornieWidgetUpdater.updateAll(context)
                            }
                        },
                        onSkipNext = {
                            scope.launch {
                                val next = TimeUtils.nextAlarmOccurrence(
                                    hour = alarm.hour,
                                    minute = alarm.minute,
                                    repeatType = alarm.repeatType,
                                    repeatMask = alarm.repeatMask,
                                    specificDateEpochDay = alarm.specificDateEpochDay,
                                    skipNextEpochDay = null,
                                )
                                val skipped = if (next != null) {
                                    alarm.copy(skipNextEpochDay = TimeUtils.dateOf(next).toEpochDay())
                                } else alarm
                                container.db.alarmDao().upsert(skipped)
                                val saved = container.db.alarmDao().byId(alarm.id)
                                if (saved != null && saved.enabled) {
                                    container.scheduler.schedule(saved, container.db.alarmDao())
                                }
                                com.mornie.alarm.widgets.MornieWidgetUpdater.updateAll(context)
                            }
                        },
                        onDelete = { deleteAlarm = alarm },
                    )
                }
                item {
                    Spacer(Modifier.height(4.dp))
                    PillButton(
                        text = "Add alarm",
                        onClick = { onOpenEditor(null) },
                        leading = Icons.Rounded.Add,
                    )
                }
            }
            item {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(top = 12.dp),
                    horizontalArrangement = Arrangement.Center,
                ) {
                    Text(
                        "No ads · No account · Your alarms stay on this phone",
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.onSurfaceFaint,
                        textAlign = TextAlign.Center,
                    )
                }
            }
        }
    }

    previewAlarm?.let { alarm ->
        AlarmPreviewDialog(
            label = alarm.label,
            hour = alarm.hour,
            minute = alarm.minute,
            isTask = alarm.kindEnum == AlarmKind.TASK,
            missions = MissionConfig.jsonToList(alarm.missionsJson),
            soundRef = alarm.soundUri,
            volume = alarm.volume,
            vibrate = alarm.vibrate,
            wallpaperRef = alarm.wallpaperRef,
            wallpaperDim = alarm.wallpaperDim,
            snoozeMinutes = if (alarm.snoozeEnabled) alarm.snoozeMinutes else 0,
            motivational = alarm.motivationalText,
            is24 = is24,
            onDismiss = { previewAlarm = null },
        )
    }
    deleteAlarm?.let { alarm ->
        MornieDialog(
            title = "Delete ${alarm.label.ifBlank { "this alarm" }}?",
            onDismiss = { deleteAlarm = null },
            confirmLabel = "Delete",
            onConfirm = {
                deleteAlarm = null
                scope.launch {
                    container.db.occurrenceDao().deleteForAlarm(alarm.id)
                    container.scheduler.cancel(alarm.id)
                    container.db.alarmDao().delete(alarm.id)
                    com.mornie.alarm.widgets.MornieWidgetUpdater.updateAll(context)
                }
            },
        ) {
            Text("This alarm and its history will be removed. This cannot be undone.")
        }
    }
}

@Composable
private fun PermissionWarningCard(
    exactAllowed: Boolean,
    notificationsAllowed: Boolean,
    onClick: () -> Unit,
) {
    val palette = LocalMorniePalette.current
    MornieCard(
        modifier = Modifier.fillMaxWidth(),
        color = palette.warningSurface,
        elevation = 0.dp,
        onClick = onClick,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Rounded.NotificationsOff, contentDescription = null, tint = palette.onSurface)
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    if (!notificationsAllowed) "Notifications are off" else "Alarm access needs attention",
                    style = MaterialTheme.typography.titleMedium,
                    color = palette.onSurface,
                )
                Text(
                    if (!notificationsAllowed) {
                        "Alarms and reminders may not appear until notifications are allowed."
                    } else {
                        "Exact alarm access is unavailable. The system may delay alarms."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.onSurface.copy(alpha = 0.85f),
                )
            }
        }
        Spacer(Modifier.height(4.dp))
        Text("Review permissions →", style = MaterialTheme.typography.labelLarge, color = palette.onSurface)
    }
}

@Composable
private fun FirstRunCard(onCreate: () -> Unit) {
    val palette = LocalMorniePalette.current
    MornieCard(
        color = if (palette.isDark) palette.surface else palette.surface,
        contentPadding = PaddingValues(18.dp),
        onClick = onCreate,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            MornieMascot(
                mood = MascotMood.FOCUS,
                kind = if (palette.isDark) MascotKind.MOON else MascotKind.SUN,
                modifier = Modifier.size(88.dp),
            )
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text("Your first gentle morning", style = MaterialTheme.typography.titleLarge, color = palette.onSurface)
                Text(
                    "Set one alarm, hear the sound and lock your screen to test it before you trust it.",
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.onSurfaceMuted,
                )
            }
        }
        Spacer(Modifier.height(8.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Rounded.Alarm, contentDescription = null, tint = palette.onSurfaceMuted, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text("Add an alarm", style = MaterialTheme.typography.labelLarge, color = palette.onSurface)
        }
    }
}

@Composable
private fun NextAlarmCard(alarm: AlarmEntity, now: Long, is24: Boolean, onClick: () -> Unit) {
    val palette = LocalMorniePalette.current
    val next = alarm.nextTriggerAt ?: return
    val (time, period) = TimeUtils.formatTimeWithPeriod(alarm.hour, alarm.minute, is24)
    val base = if (palette.isDark) palette.lavender else Sunshine
    val contentColor = if (palette.isDark) Color(0xFF1C1C26) else Color(0xFF3F3020)
    val mutedColor = if (palette.isDark) Color(0xFF3A3547) else Color(0xFF5B4122)
    TimeCard(modifier = Modifier.fillMaxWidth().clickable(onClick = onClick), base = base) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(
                    "NEXT ALARM",
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold, letterSpacing = 1.4.sp),
                    color = mutedColor,
                )
                Spacer(Modifier.height(2.dp))
                Row(verticalAlignment = Alignment.Bottom) {
                    Text(
                        time,
                        style = MaterialTheme.typography.displayLarge.copy(fontSize = 58.sp, lineHeight = 62.sp),
                        color = contentColor,
                    )
                    if (period.isNotBlank()) {
                        Text(
                            period,
                            style = MaterialTheme.typography.titleMedium,
                            color = mutedColor,
                            modifier = Modifier.padding(start = 4.dp, bottom = 10.dp),
                        )
                    }
                }
                Text(
                    alarm.label.ifBlank { "Alarm" },
                    style = MaterialTheme.typography.titleSmall,
                    color = contentColor,
                )
                Text(
                    "${TimeUtils.describeRelativeDay(TimeUtils.dateOf(next))} · in ${TimeUtils.formatRemainingShort(next - now)}",
                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                    color = mutedColor,
                )
                if (alarm.kindEnum == AlarmKind.TASK) {
                    Spacer(Modifier.height(6.dp))
                    Text(
                        "Mission before dismissal",
                        style = MaterialTheme.typography.labelSmall,
                        color = contentColor,
                        modifier = Modifier
                            .background(Color.White.copy(alpha = 0.34f), RoundedCornerShape(50))
                            .padding(horizontal = 9.dp, vertical = 4.dp),
                    )
                }
            }
            MornieMascot(
                mood = if (LocalTime.now().hour >= 20 || LocalTime.now().hour < 5) MascotMood.SLEEPY else MascotMood.HAPPY,
                kind = if (palette.isDark) MascotKind.MOON else MascotKind.SUN,
                modifier = Modifier.size(102.dp),
            )
        }
    }
}

@Composable
private fun AlarmRow(
    alarm: AlarmEntity,
    is24: Boolean,
    onClick: () -> Unit,
    onToggle: (Boolean) -> Unit,
    onPreview: () -> Unit,
    onDuplicate: () -> Unit,
    onSkipNext: () -> Unit,
    onDelete: () -> Unit,
) {
    val palette = LocalMorniePalette.current
    val (time, period) = TimeUtils.formatTimeWithPeriod(alarm.hour, alarm.minute, is24)
    val missions = remember(alarm.missionsJson) { MissionConfig.jsonToList(alarm.missionsJson) }
    var menuOpen by remember { mutableStateOf(false) }
    val alpha by animateFloatAsState(
        targetValue = if (alarm.enabled) 1f else 0.62f,
        animationSpec = tween(220),
        label = "alarmAlpha",
    )
    val border by animateColorAsState(
        targetValue = if (alarm.enabled) palette.outline.copy(alpha = 0f) else palette.outline.copy(alpha = 0.5f),
        animationSpec = tween(220),
        label = "alarmBorder",
    )
    MornieCard(
        modifier = Modifier.fillMaxWidth(),
        onClick = onClick,
        elevation = if (alarm.enabled) 3.dp else 1.dp,
        contentPadding = PaddingValues(start = 16.dp, end = 8.dp, top = 14.dp, bottom = 14.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(
                modifier = Modifier.weight(1f),
            ) {
                Row(verticalAlignment = Alignment.Bottom) {
                    Text(
                        time,
                        style = MaterialTheme.typography.headlineLarge.copy(
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 34.sp,
                        ),
                        color = if (alarm.enabled) palette.onSurface else palette.onSurfaceMuted.copy(alpha = alpha),
                    )
                    if (period.isNotBlank()) {
                        Text(
                            period,
                            style = MaterialTheme.typography.labelMedium,
                            color = palette.onSurfaceMuted,
                            modifier = Modifier.padding(start = 4.dp, bottom = 4.dp),
                        )
                    }
                    if (alarm.kindEnum == AlarmKind.TASK) {
                        SmallPill(
                            text = "Mission",
                            onClick = {},
                            color = if (palette.isDark) palette.lavender.copy(alpha = 0.24f) else palette.lavender.copy(alpha = 0.55f),
                            contentColor = if (palette.isDark) palette.lavender else Color(0xFF3A2C5A),
                            modifier = Modifier.padding(start = 8.dp, bottom = 5.dp),
                        )
                    }
                }
                Text(
                    alarm.label.ifBlank { "Alarm" },
                    style = MaterialTheme.typography.titleSmall,
                    color = if (alarm.enabled) palette.onSurface else palette.onSurfaceMuted,
                )
                Spacer(Modifier.height(2.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        buildString {
                            append(repeatLabel(alarm))
                            if (missions.isNotEmpty()) {
                                append(" · ")
                                append(missions.take(2).joinToString(", ") { missionLabel(it.typeEnum) })
                                if (missions.size > 2) append(" +${missions.size - 2}")
                            }
                            if (alarm.skipNextEpochDay != null) append(" · next skipped")
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.onSurfaceMuted,
                    )
                }
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                MornieSwitch(checked = alarm.enabled, onCheckedChange = onToggle)
                Box {
                    IconButton(onClick = { menuOpen = true }, modifier = Modifier.size(36.dp)) {
                        Icon(Icons.Rounded.MoreVert, contentDescription = "Alarm options", tint = palette.onSurfaceMuted)
                    }
                    DropdownMenu(
                        expanded = menuOpen,
                        onDismissRequest = { menuOpen = false },
                        containerColor = palette.surface,
                    ) {
                        DropdownMenuItem(
                            text = { Text("Edit", color = palette.onSurface) },
                            leadingIcon = { Icon(Icons.Rounded.Edit, contentDescription = null, tint = palette.onSurfaceMuted) },
                            onClick = { menuOpen = false; onClick() },
                        )
                        DropdownMenuItem(
                            text = { Text("Duplicate", color = palette.onSurface) },
                            leadingIcon = { Icon(Icons.Rounded.ContentCopy, contentDescription = null, tint = palette.onSurfaceMuted) },
                            onClick = { menuOpen = false; onDuplicate() },
                        )
                        DropdownMenuItem(
                            text = { Text("Skip next", color = palette.onSurface) },
                            leadingIcon = { Icon(Icons.Rounded.SkipNext, contentDescription = null, tint = palette.onSurfaceMuted) },
                            onClick = { menuOpen = false; onSkipNext() },
                        )
                        DropdownMenuItem(
                            text = { Text("Preview alarm", color = palette.onSurface) },
                            leadingIcon = { Icon(Icons.Rounded.PlayArrow, contentDescription = null, tint = palette.onSurfaceMuted) },
                            onClick = { menuOpen = false; onPreview() },
                        )
                        DropdownMenuItem(
                            text = { Text("Delete", color = palette.danger) },
                            leadingIcon = { Icon(Icons.Rounded.Delete, contentDescription = null, tint = palette.danger) },
                            onClick = { menuOpen = false; onDelete() },
                        )
                    }
                }
            }
        }
    }
}

private fun repeatLabel(alarm: AlarmEntity): String = when {
    alarm.repeatType == "DATE" -> alarm.specificDateEpochDay?.let {
        "Once · ${LocalDate.ofEpochDay(it).month.name.lowercase().replaceFirstChar { c -> c.uppercase() }} ${LocalDate.ofEpochDay(it).dayOfMonth}"
    } ?: "Once"
    alarm.repeatType == "WEEKLY" -> TimeUtils.dayMaskToLabel(alarm.repeatMask)
    else -> "Once"
}
