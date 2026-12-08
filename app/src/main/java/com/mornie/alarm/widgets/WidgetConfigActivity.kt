package com.mornie.alarm.widgets

import android.appwidget.AppWidgetManager
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.mornie.alarm.MainActivity
import com.mornie.alarm.MornieApp
import com.mornie.alarm.core.LocalAppContainer
import com.mornie.alarm.core.TimeUtils
import com.mornie.alarm.data.UserSettings
import com.mornie.alarm.data.WidgetConfigEntity
import com.mornie.alarm.ui.components.CheckBadge
import com.mornie.alarm.ui.components.InlineChoiceRow
import com.mornie.alarm.ui.components.MornieCard
import com.mornie.alarm.ui.components.MornieScaffold
import com.mornie.alarm.ui.components.PillButton
import com.mornie.alarm.ui.components.PillStyle
import com.mornie.alarm.ui.components.ScreenTitle
import com.mornie.alarm.ui.components.SectionHeader
import com.mornie.alarm.ui.theme.LocalMorniePalette
import com.mornie.alarm.ui.theme.MornieTheme
import com.mornie.alarm.ui.theme.ThemeMode
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.ZoneId

/**
 * Configuration screen for the world-clock widget. The launcher requires the
 * activity to return RESULT_OK with the widget id, otherwise the widget is discarded.
 */
class WidgetConfigActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val appWidgetId = intent?.extras?.getInt(
            AppWidgetManager.EXTRA_APPWIDGET_ID,
            AppWidgetManager.INVALID_APPWIDGET_ID,
        ) ?: AppWidgetManager.INVALID_APPWIDGET_ID
        setResult(RESULT_CANCELED)
        if (appWidgetId == AppWidgetManager.INVALID_APPWIDGET_ID) {
            finish()
            return
        }
        val container = (application as MornieApp).container
        setContent {
            MornieTheme(mode = ThemeMode.SYSTEM) {
                CompositionLocalProvider(LocalAppContainer provides container) {
                    WidgetConfigContent(
                        appWidgetId = appWidgetId,
                        onCancel = { finish() },
                        onSaved = {
                            setResult(
                                RESULT_OK,
                                Intent().putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId),
                            )
                            finish()
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun WidgetConfigContent(
    appWidgetId: Int,
    onCancel: () -> Unit,
    onSaved: () -> Unit,
) {
    val container = LocalAppContainer.current
    val context = LocalContext.current
    val palette = LocalMorniePalette.current
    val scope = rememberCoroutineScope()
    val settings by container.settings.settings.collectAsStateWithLifecycle(UserSettings())
    val cities by container.db.worldClockDao().observeAll().collectAsStateWithLifecycle(emptyList())
    var selected by remember { mutableStateOf<Set<String>>(emptySet()) }
    var format by remember { mutableStateOf("SYSTEM") }
    var loaded by remember { mutableStateOf(false) }
    var system24 by remember { mutableStateOf(true) }

    LaunchedEffect(Unit) {
        system24 = container.is24Hour()
    }

    LaunchedEffect(appWidgetId) {
        val config = withContext(Dispatchers.IO) {
            runCatching { container.db.widgetDao().byId(appWidgetId) }.getOrNull()
        }
        if (config != null) {
            selected = config.payload.lines()
                .map { it.trim() }
                .filter { it.isNotBlank() }
                .toSet()
            format = config.timeFormat
        }
        loaded = true
    }

    MornieScaffold { padding ->
        LazyColumn(
            contentPadding = PaddingValues(
                start = 20.dp,
                end = 20.dp,
                top = padding.calculateTopPadding() + 8.dp,
                bottom = padding.calculateBottomPadding() + 32.dp,
            ),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            item {
                ScreenTitle(
                    title = "World clock widget",
                    subtitle = "Choose up to three cities.",
                    onBack = onCancel,
                )
            }
            item {
                MornieCard(contentPadding = PaddingValues(16.dp)) {
                    Text(
                        "Each widget can show a different set of cities. Times update about once a minute and follow daylight-saving rules from your device's time-zone data.",
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.onSurfaceMuted,
                    )
                }
            }
            item {
                SectionHeader(
                    title = "Cities",
                    actionLabel = if (selected.isNotEmpty()) "Clear" else null,
                    onAction = { selected = emptySet() },
                )
            }
            if (cities.isEmpty()) {
                item {
                    MornieCard(contentPadding = PaddingValues(16.dp)) {
                        Text(
                            "No saved cities yet. Add cities in the World clock screen, then add this widget again.",
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.onSurfaceMuted,
                        )
                        Spacer(Modifier.height(10.dp))
                        PillButton(
                            text = "Open world clock",
                            style = PillStyle.Ghost,
                            onClick = {
                                context.startActivity(
                                    Intent(context, MainActivity::class.java).apply {
                                        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                                        putExtra(MainActivity.EXTRA_DESTINATION, "world")
                                    },
                                )
                                onCancel()
                            },
                        )
                    }
                }
            } else {
                items(cities, key = { it.id }) { city ->
                    val isSelected = city.zoneId in selected
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(20.dp))
                            .background(palette.surface)
                            .clickable {
                                selected = when {
                                    isSelected -> selected - city.zoneId
                                    selected.size < 3 -> selected + city.zoneId
                                    else -> selected
                                }
                            }
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(
                                city.cityName,
                                style = MaterialTheme.typography.titleSmall,
                                color = palette.onSurface,
                            )
                            Text(
                                buildString {
                                    append(city.country.ifBlank { "World clock" })
                                    val abbreviation = runCatching {
                                        TimeUtils.zoneAbbreviation(ZoneId.of(city.zoneId))
                                    }.getOrNull()
                                    if (!abbreviation.isNullOrBlank()) append(" · $abbreviation")
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.onSurfaceMuted,
                            )
                        }
                        CheckBadge(checked = isSelected, size = 26.dp)
                    }
                }
            }
            item {
                SectionHeader(title = "Time format")
            }
            item {
                MornieCard(contentPadding = PaddingValues(16.dp)) {
                    InlineChoiceRow(
                        options = listOf(
                            "SYSTEM" to "System",
                            "12" to "12-hour",
                            "24" to "24-hour",
                        ),
                        selected = format,
                        onSelect = { format = it },
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        if (settings.timeFormat == "SYSTEM") {
                            "System currently uses ${if (system24) "24-hour" else "12-hour"} time."
                        } else {
                            "You can override the app-wide time format for this widget."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.onSurfaceMuted,
                    )
                }
            }
            item {
                PillButton(
                    text = "Add widget",
                    enabled = loaded && selected.isNotEmpty(),
                    onClick = {
                        scope.launch {
                            container.db.widgetDao().upsert(
                                WidgetConfigEntity(
                                    appWidgetId = appWidgetId,
                                    type = MornieWidgetUpdater.TYPE_WORLD_CLOCK,
                                    payload = selected.joinToString("\n"),
                                    timeFormat = format,
                                ),
                            )
                            MornieWidgetUpdater.refresh(context.applicationContext)
                            onSaved()
                        }
                    },
                )
            }
            item {
                Text(
                    "You can change the cities later by removing and re-adding the widget.",
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.onSurfaceMuted,
                )
            }
        }
    }
}
