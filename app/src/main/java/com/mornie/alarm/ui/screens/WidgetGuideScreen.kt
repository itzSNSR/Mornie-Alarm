package com.mornie.alarm.ui.screens

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.os.Build
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.Checklist
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.mornie.alarm.ui.components.MornieCard
import com.mornie.alarm.ui.components.MornieScaffold
import com.mornie.alarm.ui.components.PillButton
import com.mornie.alarm.ui.components.ScreenTitle
import com.mornie.alarm.ui.theme.LocalMorniePalette
import com.mornie.alarm.widgets.HabitWidgetReceiver
import com.mornie.alarm.widgets.NextAlarmWidgetReceiver
import com.mornie.alarm.widgets.TimerWidgetReceiver
import com.mornie.alarm.widgets.WorldClockWidgetReceiver

@Composable
fun WidgetGuideScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val palette = LocalMorniePalette.current
    val appWidgetManager = remember { AppWidgetManager.getInstance(context) }
    val canPin = remember {
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.O &&
            appWidgetManager.isRequestPinAppWidgetSupported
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
                    title = "Widgets",
                    subtitle = "A little sunshine, right at home.",
                    onBack = onBack,
                )
            }
            item {
                MornieCard(contentPadding = PaddingValues(16.dp)) {
                    Text(
                        "Mornie widgets are real Android home-screen widgets. They read and write the same local data as the app, so completing a habit or starting a timer is reflected everywhere.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = palette.onSurface,
                    )
                }
            }
            item {
                WidgetOption(
                    title = "Next alarm",
                    body = "Your next alarm, with a tap to open Mornie.",
                    icon = Icons.Rounded.Alarm,
                    onAdd = {
                        requestPin(context, NextAlarmWidgetReceiver::class.java, "next alarm")
                    },
                )
            }
            item {
                WidgetOption(
                    title = "World clock",
                    body = "Up to three saved cities with independent configuration.",
                    icon = Icons.Rounded.Public,
                    onAdd = {
                        requestPin(context, WorldClockWidgetReceiver::class.java, "world clock")
                    },
                )
            }
            item {
                WidgetOption(
                    title = "Habits today",
                    body = "Tap a habit circle to complete it without opening the app.",
                    icon = Icons.Rounded.Checklist,
                    onAdd = {
                        requestPin(context, HabitWidgetReceiver::class.java, "habits")
                    },
                )
            }
            item {
                WidgetOption(
                    title = "Timer",
                    body = "The nearest running timer and its controls.",
                    icon = Icons.Rounded.Timer,
                    onAdd = {
                        requestPin(context, TimerWidgetReceiver::class.java, "timer")
                    },
                )
            }
            item {
                Text(
                    if (canPin) {
                        "Tap Add and confirm the launcher prompt. You can add several widgets of the same type."
                    } else {
                        "Your launcher does not support a direct add prompt. Long-press your home screen, choose Widgets and find Mornie."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.onSurfaceMuted,
                )
            }
            item { Spacer(Modifier.height(20.dp)) }
        }
    }
}

private fun requestPin(context: Context, receiver: Class<*>, label: String) {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
    val manager = AppWidgetManager.getInstance(context)
    if (!manager.isRequestPinAppWidgetSupported) return
    val provider = ComponentName(context, receiver)
    runCatching { manager.requestPinAppWidget(provider, null, null) }
}

@Composable
private fun WidgetOption(
    title: String,
    body: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    onAdd: () -> Unit,
) {
    val palette = LocalMorniePalette.current
    MornieCard(contentPadding = PaddingValues(16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, contentDescription = null, tint = palette.onSurfaceMuted, modifier = Modifier.size(24.dp))
            Column(Modifier.weight(1f).padding(start = 12.dp)) {
                Text(title, style = MaterialTheme.typography.titleMedium, color = palette.onSurface)
                Text(body, style = MaterialTheme.typography.bodySmall, color = palette.onSurfaceMuted)
            }
        }
        Spacer(Modifier.height(10.dp))
        PillButton(text = "Add widget", style = com.mornie.alarm.ui.components.PillStyle.Ghost, onClick = onAdd)
    }
}
