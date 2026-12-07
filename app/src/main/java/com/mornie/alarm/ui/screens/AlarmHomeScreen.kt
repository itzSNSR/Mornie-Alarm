package com.mornie.alarm.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.Spacer as LayoutSpacer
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
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.NotificationsOff
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.mornie.alarm.alarm.AlarmScheduler
import com.mornie.alarm.core.LocalAppContainer
import com.mornie.alarm.data.AlarmEntity
import com.mornie.alarm.data.AlarmKind
import com.mornie.alarm.data.MissionConfig
import com.mornie.alarm.data.UserSettings
import com.mornie.alarm.core.TimeUtils
import com.mornie.alarm.ui.components.EmptyState
import com.mornie.alarm.ui.components.MascotKind
import com.mornie.alarm.ui.components.MascotMood
import com.mornie.alarm.ui.components.MornieCard
import com.mornie.alarm.ui.components.MornieMascot
import com.mornie.alarm.ui.components.MornieScaffold
import com.mornie.alarm.ui.components.MornieSwitch
import com.mornie.alarm.ui.components.PillButton
import com.mornie.alarm.ui.components.PillStyle
import com.mornie.alarm.ui.components.SectionHeader
import com.mornie.alarm.ui.components.SmallPill
import com.mornie.alarm.ui.components.TimeCard
import com.mornie.alarm.ui.components.Wordmark
import com.mornie.alarm.ui.theme.LocalMorniePalette
import com.mornie.alarm.ui.theme.Sunshine
import com.mornie.alarm.ui.theme.darken
import com.mornie.alarm.ui.theme.lighten
import com.mornie.alarm.ui.util.greetingForHour
import com.mornie.alarm.ui.util.rememberIs24Hour
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.remember
import androidx.lifecycle.compose.LifecycleResumeEffect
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
            delay(20_000)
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
    val today = LocalDate.now()

    MornieScaffold { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxWidth(),
            contentPadding = PaddingValues(
                start = 20.dp,
                end = 20.dp,
                top = padding.calculateTopPadding() + 12.dp,
                bottom = 130.dp,
            ),
            verticalArrangement = Arrangement.spacedBy(12.dp),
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
                Column(modifier = Modifier.padding(top = 4.dp)) {
                    Text(greeting, style = MaterialTheme.typography.headlineLarge, color = palette.onSurface)
                    Text(
                        TimeUtils.formatDate(today),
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
            }
            item {
                SectionHeader(
                    title = "Your alarms",
                    actionLabel = if (alarms.isNotEmpty()) "${alarms.size} alarm${if (alarms.size == 1) "" else "s"}" else null,
                    onAction = null,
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
                        onOpen = { onOpenEditor(alarm.id) },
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
                    if (!notificationsAllowed) "Notifications are off" else "Alarm access needed",
                    style = MaterialTheme.typography.titleMedium,
                    color = palette.onSurface,
                )
                Text(
                    if (!notificationsAllowed) {
                        "Alarms and reminders may not appear until notifications are allowed."
                    } else {
                        "Exact alarm access is unavailable. Mornie will still try, but the system may delay alarms."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.onSurface.copy(alpha = 0.8f),
                )
            }
        }
        Spacer(Modifier.height(4.dp))
        Text(
            "Review permissions →",
            style = MaterialTheme.typography.labelLarge,
            color = palette.onSurface,
        )
    }
}

@Composable
private fun NextAlarmCard(alarm: AlarmEntity, now: Long, is24: Boolean, onClick: () -> Unit) {
    val palette = LocalMorniePalette.current
    val next = alarm.nextTriggerAt ?: return
    val (time, period) = TimeUtils.formatTimeWithPeriod(alarm.hour, alarm.minute, is24)
    val base = if (palette.isDark) palette.lavender else Sunshine
    TimeCard(modifier = Modifier.fillMaxWidth().clickable(onClick = onClick), base = base) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(
                    "NEXT ALARM",
                    style = MaterialTheme.typography.labelMedium,
                    color = if (palette.isDark) palette.onSurfaceMuted else Color(0xFF6B5233),
                    letterSpacing = 1.4.sp,
                )
                Spacer(Modifier.height(6.dp))
                Row(verticalAlignment = Alignment.Bottom) {
                    Text(
                        time,
                        style = MaterialTheme.typography.displayLarge.copy(fontSize = 56.sp),
                        color = if (palette.isDark) palette.onSurface else Color(0xFF4A3928),
                    )
                    if (period.isNotBlank()) {
                        Text(
                            period,
                            style = MaterialTheme.typography.titleMedium,
                            color = if (palette.isDark) palette.onSurfaceMuted else Color(0xFF6B5233),
                            modifier = Modifier.padding(start = 4.dp, bottom = 10.dp),
                        )
                    }
                }
                Text(
                    alarm.label.ifBlank { "Alarm" },
                    style = MaterialTheme.typography.titleSmall,
                    color = if (palette.isDark) palette.onSurface else Color(0xFF5B4632),
                )
                Text(
                    "${TimeUtils.describeRelativeDay(TimeUtils.dateOf(next))} · in ${TimeUtils.formatRemainingShort(next - now)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = if (palette.isDark) palette.onSurfaceMuted else Color(0xFF6B5233),
                )
            }
            MornieMascot(
                mood = if (LocalTime.now().hour >= 20 || LocalTime.now().hour < 5) MascotMood.SLEEPY else MascotMood.HAPPY,
                kind = if (palette.isDark) MascotKind.MOON else MascotKind.SUN,
                modifier = Modifier.size(96.dp),
            )
        }
    }
}

@Composable
fun AlarmRow(
    alarm: AlarmEntity,
    is24: Boolean,
    onOpen: () -> Unit,
    onToggle: (Boolean) -> Unit,
) {
    val palette = LocalMorniePalette.current
    val (time, period) = TimeUtils.formatTimeWithPeriod(alarm.hour, alarm.minute, is24)
    MornieCard(modifier = Modifier.fillMaxWidth(), onClick = onOpen, contentPadding = PaddingValues(16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.Bottom) {
                    Text(
                        time,
                        style = MaterialTheme.typography.headlineLarge.copy(fontWeight = FontWeight.Bold),
                        color = if (alarm.enabled) palette.onSurface else palette.onSurfaceFaint,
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
                            color = if (palette.isDark) palette.surfaceAlt else Color(0xFFFFE9B8),
                            modifier = Modifier.padding(start = 8.dp, bottom = 6.dp),
                        )
                    }
                }
                Text(
                    alarm.label.ifBlank { "Alarm" },
                    style = MaterialTheme.typography.titleSmall,
                    color = if (alarm.enabled) palette.onSurface else palette.onSurfaceFaint,
                )
                Text(
                    buildString {
                        append(TimeUtils.dayMaskToLabel(alarm.repeatMask).let { if (alarm.repeatType == "WEEKLY") it else if (alarm.repeatType == "DATE") TimeUtils.describeRelativeDay(LocalDate.ofEpochDay(alarm.specificDateEpochDay ?: LocalDate.now().toEpochDay())) else "Once" })
                        val missions = MissionConfig.jsonToList(alarm.missionsJson)
                        if (missions.isNotEmpty()) {
                            append(" · ")
                            append(missions.joinToString(", ") { it.typeEnum.name.lowercase().replaceFirstChar { c -> c.uppercase() } })
                        }
                        if (alarm.skipNextEpochDay != null) append(" · next skipped")
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.onSurfaceMuted,
                )
            }
            MornieSwitch(checked = alarm.enabled, onCheckedChange = onToggle)
        }
    }
}

@Composable
fun AlarmToolRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
) {
    val palette = LocalMorniePalette.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .clickable(role = Role.Button, onClick = onClick)
            .background(palette.surface)
            .padding(14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(CircleShape)
                .background(palette.surfaceAlt),
            contentAlignment = Alignment.Center,
        ) {
            Icon(icon, contentDescription = null, tint = palette.onSurfaceMuted, modifier = Modifier.size(20.dp))
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall, color = palette.onSurface)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = palette.onSurfaceMuted)
        }
    }
}
