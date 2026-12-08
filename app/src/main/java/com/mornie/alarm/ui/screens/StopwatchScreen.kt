package com.mornie.alarm.ui.screens

import android.content.Intent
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mornie.alarm.stopwatch.StopwatchNotification
import com.mornie.alarm.stopwatch.StopwatchStore
import com.mornie.alarm.ui.components.MornieCard
import com.mornie.alarm.ui.components.MornieScaffold
import com.mornie.alarm.ui.components.PillButton
import com.mornie.alarm.ui.components.PillStyle
import com.mornie.alarm.ui.components.SectionHeader
import com.mornie.alarm.ui.components.Wordmark
import com.mornie.alarm.ui.theme.LocalMorniePalette
import kotlinx.coroutines.delay

@Composable
fun StopwatchScreen() {
    val context = LocalContext.current
    val palette = LocalMorniePalette.current
    val store = remember { StopwatchStore(context) }
    var running by remember { mutableStateOf(store.running) }
    var elapsed by remember { mutableLongStateOf(store.elapsedMs()) }
    var laps by remember { mutableStateOf(store.laps) }

    LaunchedEffect(running) {
        while (true) {
            elapsed = store.elapsedMs()
            if (!store.running && !running) break
            delay(50)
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
                Text("Stopwatch", style = MaterialTheme.typography.headlineLarge, color = palette.onSurface)
                Text("Accurate elapsed time, even in the background.", style = MaterialTheme.typography.bodyMedium, color = palette.onSurfaceMuted)
            }
            item {
                MornieCard(contentPadding = PaddingValues(22.dp)) {
                    Text(
                        StopwatchStore.formatTotal(elapsed),
                        style = MaterialTheme.typography.displayLarge.copy(fontSize = 52.sp, fontWeight = FontWeight.ExtraBold),
                        color = palette.onSurface,
                        modifier = Modifier.align(Alignment.CenterHorizontally),
                    )
                    Text(
                        if (running) "Running" else if (elapsed > 0) "Paused" else "Ready",
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.onSurfaceMuted,
                        modifier = Modifier.align(Alignment.CenterHorizontally),
                    )
                    Spacer(Modifier.height(16.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                        PillButton(
                            text = if (running) "Pause" else if (elapsed > 0) "Resume" else "Start",
                            leading = if (running) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                            onClick = {
                                store.toggle()
                                running = store.running
                                elapsed = store.elapsedMs()
                                StopwatchNotification.update(context, store)
                            },
                            modifier = Modifier.weight(1f),
                        )
                        PillButton(
                            text = "Lap",
                            style = PillStyle.Mint,
                            leading = Icons.Rounded.Flag,
                            enabled = elapsed > 0,
                            onClick = {
                                store.lap()
                                laps = store.laps
                                StopwatchNotification.update(context, store)
                            },
                            modifier = Modifier.weight(1f),
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                        PillButton(
                            text = "Reset",
                            style = PillStyle.Ghost,
                            leading = Icons.Rounded.Refresh,
                            enabled = elapsed > 0,
                            onClick = {
                                store.reset()
                                running = false
                                elapsed = 0
                                laps = emptyList()
                                StopwatchNotification.update(context, store)
                            },
                            modifier = Modifier.weight(1f),
                        )
                        PillButton(
                            text = "Share",
                            style = PillStyle.Ghost,
                            leading = Icons.Rounded.Share,
                            enabled = laps.isNotEmpty(),
                            onClick = {
                                val intent = Intent(Intent.ACTION_SEND).apply {
                                    type = "text/plain"
                                    putExtra(Intent.EXTRA_TEXT, store.shareText())
                                }
                                runCatching {
                                    context.startActivity(Intent.createChooser(intent, "Share laps"))
                                }
                            },
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }
            if (laps.isNotEmpty()) {
                item { SectionHeader(title = "Laps", actionLabel = "${laps.size}") }
                val fastest = laps.minByOrNull { it.lapMs }
                val slowest = laps.maxByOrNull { it.lapMs }
                items(laps.reversed(), key = { it.index }) { lap ->
                    val label = when (lap.index) {
                        fastest?.index -> "Fastest"
                        slowest?.index -> "Slowest"
                        else -> null
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                if (label != null) palette.surfaceAlt else palette.surface,
                                RoundedCornerShape(18.dp),
                            )
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            "Lap ${lap.index}",
                            style = MaterialTheme.typography.titleSmall,
                            color = palette.onSurface,
                            modifier = Modifier.weight(1f),
                        )
                        if (label != null) {
                            Text(
                                label,
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.onSurfaceMuted,
                                modifier = Modifier.padding(end = 10.dp),
                            )
                        }
                        Text(
                            StopwatchStore.formatTotal(lap.lapMs),
                            style = MaterialTheme.typography.bodyMedium,
                            color = palette.onSurface,
                        )
                    }
                }
            } else {
                item {
                    Text(
                        "No laps yet. Tap Lap while the stopwatch runs.",
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.onSurfaceMuted,
                    )
                }
            }
            item { Spacer(Modifier.height(16.dp)) }
        }
    }
}
