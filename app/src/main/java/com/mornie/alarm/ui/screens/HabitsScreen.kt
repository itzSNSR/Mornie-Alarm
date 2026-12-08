package com.mornie.alarm.ui.screens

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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.PauseCircle
import androidx.compose.material.icons.rounded.Whatshot
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.mornie.alarm.core.LocalAppContainer
import com.mornie.alarm.core.TimeUtils
import com.mornie.alarm.data.HabitCompletionEntity
import com.mornie.alarm.data.HabitEntity
import com.mornie.alarm.data.UserSettings
import com.mornie.alarm.ui.components.EmptyState
import com.mornie.alarm.ui.components.MascotMood
import com.mornie.alarm.ui.components.MornieCard
import com.mornie.alarm.ui.components.MornieScaffold
import com.mornie.alarm.ui.components.PillButton
import com.mornie.alarm.ui.components.ProgressPill
import com.mornie.alarm.ui.components.ScreenTitle
import com.mornie.alarm.ui.components.SectionHeader
import com.mornie.alarm.ui.theme.Lavender
import com.mornie.alarm.ui.theme.LocalMorniePalette
import com.mornie.alarm.ui.theme.Mint
import com.mornie.alarm.ui.theme.Peach
import com.mornie.alarm.ui.theme.Sunshine
import com.mornie.alarm.ui.util.rememberIs24Hour
import com.mornie.alarm.widgets.MornieWidgetUpdater
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.format.DateTimeFormatter

@Composable
fun HabitsScreen(
    onBack: () -> Unit,
    onOpenEditor: (Long?) -> Unit,
) {
    val container = LocalAppContainer.current
    val palette = LocalMorniePalette.current
    val scope = rememberCoroutineScope()
    val settings by container.settings.settings.collectAsStateWithLifecycle(UserSettings())
    val is24 = rememberIs24Hour(settings)
    val habits by container.db.habitDao().observeAll().collectAsStateWithLifecycle(emptyList())
    val today = LocalDate.now().toEpochDay()
    val completions by container.db.habitCompletionDao().observeForDay(today).collectAsStateWithLifecycle(emptyList())
    var streaks by remember { mutableStateOf<Map<Long, Int>>(emptyMap()) }

    LaunchedEffect(habits, completions) {
        val since = today - 90
        val all = container.db.habitCompletionDao().since(since)
        streaks = computeStreaks(all, habits)
    }

    val active = habits.filter { !it.paused }
    val paused = habits.filter { it.paused }
    val completedIds = completions.filter { it.count > 0 && !it.skipped }.map { it.habitId }.toSet()
    val doneCount = active.count { it.id in completedIds }
    val progress = if (active.isEmpty()) 0f else doneCount.toFloat() / active.size

    MornieScaffold { padding ->
        LazyColumn(
            contentPadding = PaddingValues(
                start = 20.dp,
                end = 20.dp,
                top = padding.calculateTopPadding() + 8.dp,
                bottom = 40.dp,
            ),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            item {
                ScreenTitle(
                    title = "Habits & reminders",
                    subtitle = "Gentle nudges for the routines you choose.",
                    onBack = onBack,
                    actions = {},
                )
            }
            if (active.isNotEmpty()) {
                item {
                    MornieCard(contentPadding = PaddingValues(18.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text(
                                    "${doneCount} of ${active.size} today",
                                    style = MaterialTheme.typography.headlineSmall,
                                    color = palette.onSurface,
                                )
                                Text(
                                    LocalDate.now().format(DateTimeFormatter.ofPattern("EEEE, d MMMM")),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = palette.onSurfaceMuted,
                                )
                            }
                            if (doneCount == active.size && active.isNotEmpty()) {
                                Text("All done ✨", style = MaterialTheme.typography.titleSmall, color = palette.onSurface)
                            }
                        }
                        Spacer(Modifier.height(10.dp))
                        ProgressPill(progress = progress, color = palette.mint)
                    }
                }
                item {
                    SectionHeader(title = "Today")
                }
                items(active, key = { it.id }) { habit ->
                    HabitRow(
                        habit = habit,
                        done = habit.id in completedIds,
                        completionCount = completions.firstOrNull { it.habitId == habit.id }?.count ?: 0,
                        streak = streaks[habit.id] ?: 0,
                        is24 = is24,
                        onToggle = {
                            scope.launch {
                                val existing = container.db.habitCompletionDao().find(habit.id, today)
                                if (existing == null) {
                                    container.db.habitCompletionDao().insert(
                                        HabitCompletionEntity(habitId = habit.id, epochDay = today, count = 1),
                                    )
                                } else {
                                    container.db.habitCompletionDao().clearDay(habit.id, today)
                                }
                                MornieWidgetUpdater.updateAll(container.context)
                            }
                        },
                        onClick = { onOpenEditor(habit.id) },
                    )
                }
            } else if (habits.isEmpty()) {
                item {
                    EmptyState(
                        title = "Nothing scheduled yet",
                        body = "Create a reminder for water, medicine, study or anything you like. Sound is always optional.",
                        mood = MascotMood.CALM,
                        actionLabel = "New reminder",
                        onAction = { onOpenEditor(null) },
                    )
                }
            }
            item {
                PillButton(text = "New reminder", leading = Icons.Rounded.Add, onClick = { onOpenEditor(null) })
            }
            if (paused.isNotEmpty()) {
                item { SectionHeader(title = "Paused") }
                items(paused, key = { it.id }) { habit ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(androidx.compose.foundation.shape.RoundedCornerShape(18.dp))
                            .background(palette.surfaceAlt)
                            .clickable { onOpenEditor(habit.id) }
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(Icons.Rounded.PauseCircle, contentDescription = null, tint = palette.onSurfaceMuted, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(habit.title, style = MaterialTheme.typography.titleSmall, color = palette.onSurfaceMuted, modifier = Modifier.weight(1f))
                        Text(habit.times, style = MaterialTheme.typography.bodySmall, color = palette.onSurfaceFaint)
                    }
                }
            }
            item {
                Text(
                    "Completions and streaks are optional. A reminder with no sound, no tracking and no streak is a first-class Mornie reminder.",
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.onSurfaceMuted,
                    modifier = Modifier.padding(top = 6.dp),
                )
            }
            item { Spacer(Modifier.height(20.dp)) }
        }
    }
}

@Composable
private fun HabitRow(
    habit: HabitEntity,
    done: Boolean,
    completionCount: Int,
    streak: Int,
    is24: Boolean,
    onToggle: () -> Unit,
    onClick: () -> Unit,
) {
    val palette = LocalMorniePalette.current
    val accent = when (habit.color) {
        "peach" -> Peach
        "lavender" -> Lavender
        "sunshine" -> Sunshine
        else -> Mint
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(androidx.compose.foundation.shape.RoundedCornerShape(22.dp))
            .background(palette.surface)
            .clickable(onClick = onClick)
            .padding(14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(42.dp)
                .clip(CircleShape)
                .background(accent.copy(alpha = 0.55f)),
            contentAlignment = Alignment.Center,
        ) {
            Text(habitEmoji(habit.icon), style = MaterialTheme.typography.titleMedium)
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(
                habit.title,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                color = if (done) palette.onSurfaceMuted else palette.onSurface,
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    TimeUtils.formatTimes(habit.times, is24),
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.onSurfaceMuted,
                )
                if (habit.trackCompletions && habit.dailyTarget > 1) {
                    Text(
                        "  ·  ${completionCount.coerceAtMost(habit.dailyTarget)}/${habit.dailyTarget}",
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.onSurfaceMuted,
                    )
                }
                if (habit.showStreak && streak > 0) {
                    Icon(Icons.Rounded.Whatshot, contentDescription = null, tint = Peach, modifier = Modifier.size(13.dp).padding(start = 4.dp))
                    Text(
                        " $streak",
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.onSurfaceMuted,
                    )
                }
            }
        }
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(CircleShape)
                .background(if (done) palette.mint else palette.surfaceAlt)
                .clickable(onClick = onToggle),
            contentAlignment = Alignment.Center,
        ) {
            if (done) {
                Icon(Icons.Rounded.Check, contentDescription = "Mark not done", tint = Color(0xFF24402F), modifier = Modifier.size(20.dp))
            } else {
                Icon(Icons.Rounded.ChevronRight, contentDescription = "Mark done", tint = palette.onSurfaceFaint, modifier = Modifier.size(18.dp))
            }
        }
    }
}

fun habitEmoji(icon: String): String = when (icon) {
    "water" -> "💧"
    "medicine" -> "💊"
    "book" -> "📖"
    "walk" -> "🚶"
    "stretch" -> "🤸"
    "sleep" -> "😴"
    "food" -> "🍎"
    "study" -> "📚"
    "work" -> "💻"
    else -> "⭐"
}

private fun computeStreaks(
    completions: List<HabitCompletionEntity>,
    habits: List<HabitEntity>,
): Map<Long, Int> {
    val today = LocalDate.now().toEpochDay()
    return habits.associate { habit ->
        val days = completions.filter { it.habitId == habit.id && it.count > 0 && !it.skipped }
            .map { it.epochDay }
            .toSet()
        var streak = 0
        var day = if (today in days) today else today - 1
        while (day in days) {
            streak++
            day--
        }
        habit.id to streak
    }
}
