package com.mornie.alarm.ui.screens

import android.content.Context
import android.content.Intent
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
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.mornie.alarm.core.LocalAppContainer
import com.mornie.alarm.core.TimeUtils
import com.mornie.alarm.data.TimerEntity
import com.mornie.alarm.timer.TimerService
import com.mornie.alarm.ui.components.Chip
import com.mornie.alarm.ui.components.MornieCard
import com.mornie.alarm.ui.components.MornieScaffold
import com.mornie.alarm.ui.components.MornieTextField
import com.mornie.alarm.ui.components.PillButton
import com.mornie.alarm.ui.components.PillStyle
import com.mornie.alarm.ui.components.ProgressPill
import com.mornie.alarm.ui.components.SectionHeader
import com.mornie.alarm.ui.components.Wordmark
import com.mornie.alarm.ui.theme.LocalMorniePalette
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private const val PRESET_MINUTES = "5,10,15,25,45"

@Composable
fun TimerScreen() {
    val container = LocalAppContainer.current
    val context = LocalContext.current
    val palette = LocalMorniePalette.current
    val scope = rememberCoroutineScope()
    val timers by container.db.timerDao().observeAll().collectAsStateWithLifecycle(emptyList())
    var hours by remember { mutableIntStateOf(0) }
    var minutes by remember { mutableIntStateOf(5) }
    var seconds by remember { mutableIntStateOf(0) }
    var label by remember { mutableStateOf("") }
    val now by produceState(System.currentTimeMillis()) {
        while (true) {
            value = System.currentTimeMillis()
            delay(500)
        }
    }

    MornieScaffold { padding ->
        LazyColumn(
            contentPadding = PaddingValues(
                start = 20.dp,
                end = 20.dp,
                top = padding.calculateTopPadding() + 12.dp,
                bottom = 130.dp,
            ),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item { Wordmark() }
            item {
                androidx.compose.material3.Text(
                    "Timer",
                    style = MaterialTheme.typography.headlineLarge,
                    color = palette.onSurface,
                )
                Text("For tea, a stretch, or the next small thing.", style = MaterialTheme.typography.bodyMedium, color = palette.onSurfaceMuted)
            }
            item {
                MornieCard(contentPadding = PaddingValues(18.dp)) {
                    val totalMs = (hours * 3600L + minutes * 60L + seconds) * 1000L
                    Text(
                        TimeUtils.formatDuration(totalMs),
                        style = MaterialTheme.typography.displayLarge.copy(fontSize = 54.sp, fontWeight = FontWeight.ExtraBold),
                        color = palette.onSurface,
                        modifier = Modifier.align(Alignment.CenterHorizontally),
                    )
                    Spacer(Modifier.height(14.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                        TimeColumn("Hours", hours, 0, 23, Modifier.weight(1f)) { hours = it }
                        TimeColumn("Minutes", minutes, 0, 59, Modifier.weight(1f)) { minutes = it }
                        TimeColumn("Seconds", seconds, 0, 59, Modifier.weight(1f)) { seconds = it }
                    }
                    Spacer(Modifier.height(14.dp))
                    MornieTextField(label = "Timer label (optional)", value = label, onValueChange = { label = it }, placeholder = "Tea, stretch, focus…")
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        PRESET_MINUTES.split(',').forEach { preset ->
                            val p = preset.toInt()
                            Chip("$p min", selected = minutes == p && hours == 0 && seconds == 0, onClick = {
                                hours = 0
                                minutes = p
                                seconds = 0
                            })
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    PillButton(
                        text = "Start timer",
                        leading = Icons.Rounded.PlayArrow,
                        enabled = totalMs > 0,
                        onClick = {
                            scope.launch {
                                val timer = TimerEntity(
                                    label = label.ifBlank { "Timer" },
                                    durationMs = totalMs,
                                    endsAt = System.currentTimeMillis() + totalMs,
                                    remainingMs = totalMs,
                                    running = true,
                                )
                                container.db.timerDao().upsert(timer)
                                TimerActions.start(context)
                                label = ""
                            }
                        },
                    )
                }
            }
            if (timers.isNotEmpty()) {
                item { SectionHeader(title = "Your timers") }
                items(timers, key = { it.id }) { timer ->
                    TimerRow(
                        timer = timer,
                        now = now,
                        onPause = { TimerActions.pause(context, timer.id) },
                        onResume = { TimerActions.resume(context, timer.id) },
                        onAddMinute = { TimerActions.addMinute(context, timer.id) },
                        onCancel = { TimerActions.cancel(context, timer.id) },
                        onDelete = {
                            scope.launch {
                                container.db.timerDao().delete(timer.id)
                            }
                        },
                    )
                }
            } else {
                item {
                    Text(
                        "No timers running. Timers keep counting in the background and show a live notification.",
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.onSurfaceMuted,
                    )
                }
            }
            item { Spacer(Modifier.height(16.dp)) }
        }
    }
}

@Composable
private fun TimeColumn(
    label: String,
    value: Int,
    min: Int,
    max: Int,
    modifier: Modifier = Modifier,
    onChange: (Int) -> Unit,
) {
    val palette = LocalMorniePalette.current
    Column(
        modifier = modifier
            .clip(androidx.compose.foundation.shape.RoundedCornerShape(18.dp))
            .background(palette.surfaceAlt)
            .padding(vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = palette.onSurfaceMuted)
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = { onChange((value - 1).coerceAtLeast(min)) }, modifier = Modifier.size(32.dp)) {
                Icon(Icons.Rounded.Remove, contentDescription = "Decrease $label", tint = palette.onSurfaceMuted, modifier = Modifier.size(16.dp))
            }
            Text(
                "%02d".format(value),
                style = MaterialTheme.typography.headlineMedium,
                color = palette.onSurface,
            )
            IconButton(onClick = { onChange((value + 1).coerceAtMost(max)) }, modifier = Modifier.size(32.dp)) {
                Icon(Icons.Rounded.Add, contentDescription = "Increase $label", tint = palette.onSurfaceMuted, modifier = Modifier.size(16.dp))
            }
        }
    }
}

@Composable
private fun TimerRow(
    timer: TimerEntity,
    now: Long,
    onPause: () -> Unit,
    onResume: () -> Unit,
    onAddMinute: () -> Unit,
    onCancel: () -> Unit,
    onDelete: () -> Unit,
) {
    val palette = LocalMorniePalette.current
    val remaining = when {
        timer.finished -> 0L
        timer.running -> ((timer.endsAt ?: now) - now).coerceAtLeast(0)
        else -> timer.remainingMs
    }
    val progress = if (timer.durationMs > 0) 1f - remaining.toFloat() / timer.durationMs else 0f
    MornieCard(contentPadding = PaddingValues(16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(timer.label.ifBlank { "Timer" }, style = MaterialTheme.typography.titleSmall, color = palette.onSurface)
                Text(
                    if (timer.finished) "Finished" else TimeUtils.formatDuration(remaining),
                    style = MaterialTheme.typography.headlineMedium,
                    color = if (timer.finished) palette.onSurfaceMuted else palette.onSurface,
                )
            }
            if (!timer.finished) {
                IconButton(onClick = if (timer.running) onPause else onResume) {
                    Icon(
                        if (timer.running) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                        contentDescription = if (timer.running) "Pause timer" else "Resume timer",
                        tint = palette.onSurface,
                    )
                }
                Text(
                    "+1",
                    style = MaterialTheme.typography.labelLarge,
                    color = palette.onSurface,
                    modifier = Modifier
                        .clickable(onClick = onAddMinute)
                        .padding(horizontal = 8.dp, vertical = 10.dp),
                )
                IconButton(onClick = onCancel) {
                    Icon(Icons.Rounded.Delete, contentDescription = "Cancel timer", tint = palette.onSurfaceMuted, modifier = Modifier.size(18.dp))
                }
            } else {
                IconButton(onClick = onDelete) {
                    Icon(Icons.Rounded.Delete, contentDescription = "Remove finished timer", tint = palette.onSurfaceMuted, modifier = Modifier.size(18.dp))
                }
            }
        }
        Spacer(Modifier.height(8.dp))
        ProgressPill(progress = progress)
    }
}

object TimerActions {
    fun start(context: Context) {
        ContextCompat.startForegroundService(context, Intent(context, TimerService::class.java).apply {
            action = TimerService.ACTION_REFRESH
        })
    }
    fun pause(context: Context, id: Long) = send(context, TimerService.ACTION_PAUSE, id)
    fun resume(context: Context, id: Long) = send(context, TimerService.ACTION_RESUME, id)
    fun addMinute(context: Context, id: Long) = send(context, TimerService.ACTION_ADD_MINUTE, id)
    fun cancel(context: Context, id: Long) = send(context, TimerService.ACTION_CANCEL, id)
    private fun send(context: Context, action: String, id: Long) {
        ContextCompat.startForegroundService(context, Intent(context, TimerService::class.java).apply {
            this.action = action
            putExtra(TimerService.EXTRA_TIMER_ID, id)
        })
    }
}
