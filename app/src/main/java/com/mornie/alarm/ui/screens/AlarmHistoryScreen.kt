package com.mornie.alarm.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.mornie.alarm.core.LocalAppContainer
import com.mornie.alarm.core.TimeUtils
import com.mornie.alarm.data.OccurrenceState
import com.mornie.alarm.ui.components.EmptyState
import com.mornie.alarm.ui.components.MascotMood
import com.mornie.alarm.ui.components.MornieScaffold
import com.mornie.alarm.ui.components.ScreenTitle
import com.mornie.alarm.ui.theme.LocalMorniePalette

@Composable
fun AlarmHistoryScreen(onBack: () -> Unit) {
    val container = LocalAppContainer.current
    val palette = LocalMorniePalette.current
    val occurrences by container.db.occurrenceDao().observeRecent(100).collectAsStateWithLifecycle(emptyList())

    MornieScaffold { padding ->
        LazyColumn(
            contentPadding = PaddingValues(
                start = 20.dp,
                end = 20.dp,
                top = padding.calculateTopPadding() + 8.dp,
                bottom = 40.dp,
            ),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            item {
                ScreenTitle(
                    title = "Alarm history",
                    subtitle = "Dismissed, snoozed and missed occurrences.",
                    onBack = onBack,
                )
            }
            if (occurrences.isEmpty()) {
                item {
                    EmptyState(
                        title = "Nothing recorded yet",
                        body = "Once an alarm rings, you will see it here.",
                        mood = MascotMood.SLEEPY,
                    )
                }
            }
            items(occurrences, key = { it.id }) { occurrence ->
                val stateLabel = when (occurrence.state) {
                    OccurrenceState.DISMISSED.name -> "Dismissed"
                    OccurrenceState.SNOOZED.name -> "Snoozed ${occurrence.snoozeCount}×"
                    OccurrenceState.MISSED.name -> "Missed"
                    OccurrenceState.EMERGENCY_DISMISSED.name -> "Emergency dismissal"
                    OccurrenceState.UPCOMING_DISMISSED.name -> "Upcoming dismissed"
                    else -> "Rang"
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .background(palette.surface)
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(
                            TimeUtils.formatClockWithPeriod(occurrence.scheduledAt, true),
                            style = MaterialTheme.typography.titleMedium,
                            color = palette.onSurface,
                        )
                        Text(
                            TimeUtils.formatDate(TimeUtils.dateOf(occurrence.scheduledAt)),
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.onSurfaceMuted,
                        )
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text(stateLabel, style = MaterialTheme.typography.labelMedium, color = palette.onSurfaceMuted)
                        if (occurrence.missionsTotal > 0) {
                            Text(
                                "${occurrence.missionsCompleted}/${occurrence.missionsTotal} missions",
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.onSurfaceFaint,
                            )
                        }
                    }
                }
            }
            item { Spacer(Modifier.height(20.dp)) }
        }
    }
}
