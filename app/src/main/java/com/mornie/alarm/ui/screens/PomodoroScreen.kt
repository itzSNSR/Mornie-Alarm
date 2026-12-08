package com.mornie.alarm.ui.screens

import androidx.compose.foundation.layout.size

import android.content.Context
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.mornie.alarm.core.LocalAppContainer
import com.mornie.alarm.core.TimeUtils
import com.mornie.alarm.data.UserSettings
import com.mornie.alarm.focus.FocusService
import com.mornie.alarm.focus.FocusSessionState
import com.mornie.alarm.focus.FocusSessionStore
import com.mornie.alarm.focus.PomodoroPhase
import com.mornie.alarm.focus.SessionKind
import com.mornie.alarm.focus.SessionState
import com.mornie.alarm.ui.components.MornieCard
import com.mornie.alarm.ui.components.MornieMascot
import com.mornie.alarm.ui.components.MornieScaffold
import com.mornie.alarm.ui.components.MornieSwitch
import com.mornie.alarm.ui.components.NumberStepper
import com.mornie.alarm.ui.components.PillButton
import com.mornie.alarm.ui.components.PillStyle
import com.mornie.alarm.ui.components.ScreenTitle
import com.mornie.alarm.ui.components.SectionHeader
import com.mornie.alarm.ui.components.SettingRow
import com.mornie.alarm.ui.theme.LocalMorniePalette
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun PomodoroScreen(onBack: () -> Unit) {
    val container = LocalAppContainer.current
    val context = LocalContext.current
    val palette = LocalMorniePalette.current
    val scope = rememberCoroutineScope()
    val settings by container.settings.settings.collectAsStateWithLifecycle(UserSettings())
    val store = remember { FocusSessionStore(context) }
    var session by remember { mutableStateOf(store.load()) }
    var remaining by remember { mutableStateOf(store.remainingMs(session)) }
    var focus by remember { mutableIntStateOf(settings.pomodoroFocusMinutes) }
    var short by remember { mutableIntStateOf(settings.pomodoroShortBreak) }
    var long by remember { mutableIntStateOf(settings.pomodoroLongBreak) }
    var cycles by remember { mutableIntStateOf(settings.pomodoroCycles) }
    var autoStart by remember { mutableStateOf(settings.pomodoroAutoStart) }
    val history by container.db.focusDao().observePomodoro().collectAsStateWithLifecycle(emptyList())

    LaunchedEffect(Unit) {
        while (true) {
            session = store.load()
            remaining = store.remainingMs(session)
            delay(1000)
        }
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
                    title = "Pomodoro",
                    subtitle = "A little focus, a little rest, repeated.",
                    onBack = onBack,
                )
            }
            if (session.active && session.kind == SessionKind.POMODORO) {
                item {
                    PomodoroActiveCard(
                        session = session,
                        remaining = remaining,
                        onPause = { startFocus(context, FocusService.ACTION_PAUSE) },
                        onResume = { startFocus(context, FocusService.ACTION_RESUME) },
                        onEnd = { startFocus(context, FocusService.ACTION_END) },
                    )
                }
            } else {
                item {
                    MornieCard(contentPadding = PaddingValues(16.dp)) {
                        Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text("Traditional cycle", style = MaterialTheme.typography.titleMedium, color = palette.onSurface)
                                Text("25 → 5 → 25 → 5 → 25 → 15", style = MaterialTheme.typography.bodySmall, color = palette.onSurfaceMuted)
                            }
                            MornieMascot(
                                mood = com.mornie.alarm.ui.components.MascotMood.FOCUS,
                                modifier = Modifier.size(64.dp),
                            )
                        }
                        NumberStepper(focus, { focus = it }, "Focus", min = 5, max = 90, step = 5, format = { "$it min" })
                        NumberStepper(short, { short = it }, "Short break", min = 1, max = 30, format = { "$it min" })
                        NumberStepper(long, { long = it }, "Long break", min = 5, max = 60, step = 5, format = { "$it min" })
                        NumberStepper(cycles, { cycles = it }, "Cycles", min = 1, max = 10)
                        SettingRow(
                            title = "Start next phase automatically",
                            subtitle = "Breaks and focus phases follow each other",
                            trailing = { MornieSwitch(autoStart, { autoStart = it }) },
                        )
                        Spacer(Modifier.height(8.dp))
                        PillButton(
                            text = "Start Pomodoro",
                            onClick = {
                                scope.launch {
                                    container.settings.setPomodoroSettings(focus, short, long, cycles, autoStart)
                                }
                                val intent = FocusService.intent(context).apply {
                                    action = FocusService.ACTION_START
                                    putExtra(FocusService.EXTRA_KIND, SessionKind.POMODORO.name)
                                    putExtra(FocusService.EXTRA_FOCUS_MINUTES, focus)
                                    putExtra(FocusService.EXTRA_CYCLES, cycles)
                                    putExtra(FocusService.EXTRA_AUTO_START, autoStart)
                                    putExtra(FocusService.EXTRA_SHORT_BREAK, short)
                                    putExtra(FocusService.EXTRA_LONG_BREAK, long)
                                    putExtra(FocusService.EXTRA_MESSAGE, "One thing at a time.")
                                }
                                ContextCompat.startForegroundService(context, intent)
                            },
                        )
                    }
                }
            }
            if (history.isNotEmpty()) {
                item { SectionHeader(title = "Session history") }
                items(history.take(6), key = { it.id }) { entry ->
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
                        verticalAlignment = androidx.compose.ui.Alignment.CenterVertically,
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(
                                TimeUtils.formatDate(TimeUtils.dateOf(entry.startedAt)),
                                style = MaterialTheme.typography.titleSmall,
                                color = palette.onSurface,
                            )
                            Text(
                                "${entry.completedCycles} cycles · ${entry.totalFocusMinutes} focus minutes",
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.onSurfaceMuted,
                            )
                        }
                    }
                }
            }
            item {
                Text(
                    "Pomodoro timing continues while Mornie is in the background. A notification with the platform chronometer shows the current phase.",
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.onSurfaceMuted,
                )
            }
            item { Spacer(Modifier.height(20.dp)) }
        }
    }
}

@Composable
private fun PomodoroActiveCard(
    session: FocusSessionState,
    remaining: Long,
    onPause: () -> Unit,
    onResume: () -> Unit,
    onEnd: () -> Unit,
) {
    val palette = LocalMorniePalette.current
    val isBreak = session.phase != PomodoroPhase.FOCUS
    MornieCard(contentPadding = PaddingValues(20.dp)) {
        Text(
            when (session.phase) {
                PomodoroPhase.FOCUS -> "FOCUS · CYCLE ${session.cycle + 1} OF ${session.totalCycles}"
                PomodoroPhase.SHORT_BREAK -> "SHORT BREAK"
                PomodoroPhase.LONG_BREAK -> "LONG BREAK"
            },
            style = MaterialTheme.typography.labelMedium,
            color = palette.onSurfaceMuted,
        )
        Text(
            TimeUtils.formatDuration(remaining),
            style = MaterialTheme.typography.displayMedium.copy(fontSize = 46.sp, fontWeight = FontWeight.ExtraBold),
            color = palette.onSurface,
        )
        Text(
            if (session.state == SessionState.PAUSED) "Paused" else if (isBreak) "Rest your eyes." else "Stay with the one thing.",
            style = MaterialTheme.typography.bodySmall,
            color = palette.onSurfaceMuted,
        )
        Spacer(Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            if (session.state == SessionState.PAUSED) {
                PillButton("Resume", onClick = onResume, modifier = Modifier.weight(1f))
            } else {
                PillButton("Pause", style = PillStyle.Ghost, onClick = onPause, modifier = Modifier.weight(1f))
            }
            PillButton("End", style = PillStyle.Peach, onClick = onEnd, modifier = Modifier.weight(1f))
        }
        Text("Emergency exit: end at any time.", style = MaterialTheme.typography.labelSmall, color = palette.onSurfaceMuted)
    }
}

private fun startFocus(context: Context, action: String) {
    runCatching {
        ContextCompat.startForegroundService(
            context,
            FocusService.intent(context).apply { this.action = action },
        )
    }
}
