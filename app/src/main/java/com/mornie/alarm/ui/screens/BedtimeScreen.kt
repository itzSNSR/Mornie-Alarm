package com.mornie.alarm.ui.screens

import androidx.compose.foundation.layout.size

import android.app.TimePickerDialog
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.mornie.alarm.bedtime.BedtimeScheduler
import com.mornie.alarm.core.LocalAppContainer
import com.mornie.alarm.core.TimeUtils
import com.mornie.alarm.data.BedtimeScheduleEntity
import com.mornie.alarm.ui.components.Chip
import com.mornie.alarm.ui.components.DayToggleRow
import com.mornie.alarm.ui.components.MornieCard
import com.mornie.alarm.ui.components.MornieMascot
import com.mornie.alarm.ui.components.MornieScaffold
import com.mornie.alarm.ui.components.MornieSwitch
import com.mornie.alarm.ui.components.MornieTextField
import com.mornie.alarm.ui.components.PillButton
import com.mornie.alarm.ui.components.ScreenTitle
import com.mornie.alarm.ui.components.SectionHeader
import com.mornie.alarm.ui.components.SettingRow
import com.mornie.alarm.ui.components.ValueRow
import com.mornie.alarm.ui.components.MascotKind
import com.mornie.alarm.ui.components.MascotMood
import com.mornie.alarm.ui.theme.LocalMorniePalette
import kotlinx.coroutines.launch

@Composable
fun BedtimeScreen(onBack: () -> Unit) {
    val container = LocalAppContainer.current
    val context = LocalContext.current
    val palette = LocalMorniePalette.current
    val scope = rememberCoroutineScope()
    var schedule by remember { mutableStateOf(BedtimeScheduleEntity()) }
    var loaded by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        schedule = container.db.bedtimeDao().get() ?: BedtimeScheduleEntity()
        loaded = true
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
                    title = "Bedtime",
                    subtitle = "A gentle wind-down and a softer morning.",
                    onBack = onBack,
                )
            }
            item {
                MornieCard(contentPadding = PaddingValues(20.dp)) {
                    Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text("Tonight", style = MaterialTheme.typography.labelMedium, color = palette.onSurfaceMuted)
                            Text(
                                TimeUtils.formatTime(schedule.bedtimeHour, schedule.bedtimeMinute, true),
                                style = MaterialTheme.typography.displaySmall,
                                color = palette.onSurface,
                            )
                            Text(
                                "Wake at ${TimeUtils.formatTime(schedule.wakeHour, schedule.wakeMinute, true)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.onSurfaceMuted,
                            )
                        }
                        MornieMascot(
                            kind = MascotKind.MOON,
                            mood = MascotMood.SLEEPY,
                            modifier = Modifier.size(96.dp),
                        )
                    }
                }
            }
            item {
                MornieCard(contentPadding = PaddingValues(16.dp)) {
                    SettingRow(
                        title = "Bedtime reminder",
                        subtitle = "A quiet nudge before wind-down",
                        trailing = {
                            MornieSwitch(schedule.enabled, onCheckedChange = { schedule = schedule.copy(enabled = it) })
                        },
                    )
                    ValueRow("Bedtime", TimeUtils.formatTime(schedule.bedtimeHour, schedule.bedtimeMinute, true), onClick = {
                        TimePickerDialog(context, { _, h, m ->
                            schedule = schedule.copy(bedtimeHour = h, bedtimeMinute = m)
                        }, schedule.bedtimeHour, schedule.bedtimeMinute, true).show()
                    })
                    ValueRow("Wake up", TimeUtils.formatTime(schedule.wakeHour, schedule.wakeMinute, true), onClick = {
                        TimePickerDialog(context, { _, h, m ->
                            schedule = schedule.copy(wakeHour = h, wakeMinute = m)
                        }, schedule.wakeHour, schedule.wakeMinute, true).show()
                    })
                    Text("Remind me before", style = MaterialTheme.typography.bodyMedium, color = palette.onSurfaceMuted)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(15, 30, 45, 60).forEach { minutes ->
                            Chip("$minutes min", selected = schedule.reminderMinutes == minutes, onClick = {
                                schedule = schedule.copy(reminderMinutes = minutes)
                            })
                        }
                    }
                    Text("Days", style = MaterialTheme.typography.bodyMedium, color = palette.onSurfaceMuted)
                    DayToggleRow(
                        selectedMask = schedule.daysMask,
                        onToggle = { schedule = schedule.copy(daysMask = schedule.daysMask xor it) },
                    )
                }
            }
            item {
                SectionHeader(title = "Wind-down")
                MornieCard(contentPadding = PaddingValues(16.dp)) {
                    MornieTextField(
                        label = "Wind-down message",
                        value = schedule.windDownMessage,
                        onValueChange = { schedule = schedule.copy(windDownMessage = it) },
                        singleLine = false,
                        minLines = 2,
                    )
                    SettingRow(
                        title = "Sunrise-style wake-up",
                        subtitle = "Use a gradually brightening ringing screen for morning alarms",
                        trailing = {
                            MornieSwitch(schedule.sunriseAnimation, onCheckedChange = { schedule = schedule.copy(sunriseAnimation = it) })
                        },
                    )
                    Text(
                        "Sleep sounds and sleep tracking are not enabled. Mornie never activates the microphone or camera while you sleep.",
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.onSurfaceMuted,
                    )
                }
            }
            item {
                PillButton(
                    text = "Save bedtime",
                    enabled = loaded,
                    onClick = {
                        scope.launch {
                            container.db.bedtimeDao().upsert(schedule)
                            BedtimeScheduler(context).schedule(schedule)
                            onBack()
                        }
                    },
                )
            }
            item {
                Text(
                    "Mornie cannot measure sleep without dedicated hardware and validated algorithms, so it does not pretend to. Bedtime is a routine reminder, not a medical device.",
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.onSurfaceMuted,
                )
            }
            item { Spacer(Modifier.height(20.dp)) }
        }
    }
}
