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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.mornie.alarm.core.LocalAppContainer
import com.mornie.alarm.data.UserSettings
import com.mornie.alarm.ui.components.CircleColorDot
import com.mornie.alarm.ui.components.MornieCard
import com.mornie.alarm.ui.components.MornieDialog
import com.mornie.alarm.ui.components.MornieMascot
import com.mornie.alarm.ui.components.MornieScaffold
import com.mornie.alarm.ui.components.MornieSwitch
import com.mornie.alarm.ui.components.PillButton
import com.mornie.alarm.ui.components.PillStyle
import com.mornie.alarm.ui.components.ScreenTitle
import com.mornie.alarm.ui.components.SectionHeader
import com.mornie.alarm.ui.components.SettingRow
import com.mornie.alarm.ui.components.ValueRow
import com.mornie.alarm.ui.components.MascotKind
import com.mornie.alarm.ui.theme.Lavender
import com.mornie.alarm.ui.theme.LocalMorniePalette
import com.mornie.alarm.ui.theme.Mint
import com.mornie.alarm.ui.theme.Peach
import com.mornie.alarm.ui.theme.Sunshine
import com.mornie.alarm.ui.theme.ThemeMode
import kotlinx.coroutines.launch

@Composable
fun AppearanceScreen(onBack: () -> Unit) {
    val container = LocalAppContainer.current
    val palette = LocalMorniePalette.current
    val scope = rememberCoroutineScope()
    val settings by container.settings.settings.collectAsStateWithLifecycle(UserSettings())
    var showResetDialog by remember { mutableStateOf(false) }
    var showScheduleDialog by remember { mutableStateOf(false) }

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
                    title = "Make Mornie yours",
                    subtitle = "Your colours, your clock, your little sunshine.",
                    onBack = onBack,
                )
            }
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    ThemePreviewCard(
                        title = "Sunshine",
                        subtitle = "Warm light",
                        top = Sunshine,
                        bottom = Color(0xFFFFE7B0),
                        selected = settings.themeMode == ThemeMode.SUNSHINE.name,
                        modifier = Modifier.weight(1f),
                        onClick = { scope.launch { container.settings.setThemeMode(ThemeMode.SUNSHINE.name) } },
                    )
                    ThemePreviewCard(
                        title = "Midnight",
                        subtitle = "Always dark",
                        top = Color(0xFF2A2A3E),
                        bottom = Color(0xFF15151D),
                        selected = settings.themeMode == ThemeMode.MIDNIGHT.name,
                        modifier = Modifier.weight(1f),
                        onClick = { scope.launch { container.settings.setThemeMode(ThemeMode.MIDNIGHT.name) } },
                    )
                }
            }
            item {
                MornieCard(contentPadding = PaddingValues(16.dp)) {
                    ValueRow("Theme", themeLabel(settings.themeMode))
                    listOf(
                        ThemeMode.SYSTEM.name to "Follow system",
                        ThemeMode.SUNSHINE.name to "Sunshine",
                        ThemeMode.SUNSET.name to "Sunset",
                        ThemeMode.MIDNIGHT.name to "Midnight",
                        ThemeMode.AUTO.name to "Automatic schedule",
                    ).forEach { (mode, label) ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { scope.launch { container.settings.setThemeMode(mode) } }
                                .padding(vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(label, style = MaterialTheme.typography.bodyLarge, color = palette.onSurface, modifier = Modifier.weight(1f))
                            if (settings.themeMode == mode) {
                                Text("Selected", style = MaterialTheme.typography.labelMedium, color = palette.onSurfaceMuted)
                            }
                        }
                    }
                    if (settings.themeMode == ThemeMode.AUTO.name) {
                        ValueRow(
                            "Schedule",
                            "${settings.autoThemeSunshineHour}:00 · ${settings.autoThemeSunsetHour}:00 · ${settings.autoThemeMidnightHour}:00",
                            onClick = { showScheduleDialog = true },
                        )
                        Text(
                            "Sunshine in the morning, Sunset in the evening, Midnight at night. Custom wallpapers are kept.",
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.onSurfaceMuted,
                        )
                    }
                }
            }
            item {
                SectionHeader(title = "Your colours")
                MornieCard(contentPadding = PaddingValues(16.dp)) {
                    Text(
                        "Accent colour is applied to buttons, switches and highlights. Text stays high-contrast.",
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.onSurfaceMuted,
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        CircleColorDot(Sunshine, settings.primaryColor == "sunshine", {
                            scope.launch { container.settings.setPrimaryColor("sunshine") }
                        }, "Sunshine")
                        CircleColorDot(Peach, settings.primaryColor == "peach", {
                            scope.launch { container.settings.setPrimaryColor("peach") }
                        }, "Peach")
                        CircleColorDot(Mint, settings.primaryColor == "mint", {
                            scope.launch { container.settings.setPrimaryColor("mint") }
                        }, "Mint")
                        CircleColorDot(Lavender, settings.primaryColor == "lavender", {
                            scope.launch { container.settings.setPrimaryColor("lavender") }
                        }, "Lavender")
                    }
                }
            }
            item {
                SectionHeader(title = "Mascot")
                MornieCard(contentPadding = PaddingValues(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        MascotChoice("Sunshine", MascotKind.SUN, settings.mascotChoice == "sunshine") {
                            scope.launch { container.settings.setMascotChoice("sunshine") }
                        }
                        MascotChoice("Moon", MascotKind.MOON, settings.mascotChoice == "moon") {
                            scope.launch { container.settings.setMascotChoice("moon") }
                        }
                    }
                    SettingRow(
                        title = "Show mascot",
                        subtitle = "Keep Mornie's little friend visible",
                        trailing = {
                            MornieSwitch(settings.showMascot, onCheckedChange = { enabled ->
                                scope.launch { container.settings.setShowMascot(enabled) }
                            })
                        },
                    )
                }
            }
            item {
                SectionHeader(title = "Reading & motion")
                MornieCard(contentPadding = PaddingValues(16.dp)) {
                    Text("Text size · ${(settings.fontSize * 100).toInt()}%", style = MaterialTheme.typography.bodyLarge, color = palette.onSurface)
                    Slider(
                        value = settings.fontSize,
                        onValueChange = { value -> scope.launch { container.settings.setFontSize(value) } },
                        valueRange = 0.85f..1.3f,
                        onValueChangeFinished = { },
                    )
                    Text(
                        "Android's system font scaling still applies on top of this.",
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.onSurfaceMuted,
                    )
                    SettingRow(
                        title = "Reduce motion",
                        subtitle = "Static mascot and minimal transitions",
                        trailing = {
                            MornieSwitch(settings.reduceMotion, onCheckedChange = { enabled ->
                                scope.launch { container.settings.setReduceMotion(enabled) }
                            })
                        },
                    )
                    Text("Animation speed · ${(settings.motionSpeed * 100).toInt()}%", style = MaterialTheme.typography.bodyLarge, color = palette.onSurface)
                    Slider(
                        value = settings.motionSpeed,
                        onValueChange = { value -> scope.launch { container.settings.setMotionSpeed(value) } },
                        valueRange = 0f..1f,
                    )
                }
            }
            item {
                SectionHeader(title = "Lighting")
                MornieCard(contentPadding = PaddingValues(16.dp)) {
                    Text("Gradient intensity · ${(settings.gradientIntensity * 100).toInt()}%", style = MaterialTheme.typography.bodyLarge, color = palette.onSurface)
                    Slider(
                        value = settings.gradientIntensity,
                        onValueChange = { value -> scope.launch { container.settings.setGradientIntensity(value) } },
                        valueRange = 0f..1f,
                    )
                    Text("Soft shadow intensity · ${(settings.shadowIntensity * 100).toInt()}%", style = MaterialTheme.typography.bodyLarge, color = palette.onSurface)
                    Slider(
                        value = settings.shadowIntensity,
                        onValueChange = { value -> scope.launch { container.settings.setShadowIntensity(value) } },
                        valueRange = 0f..1f,
                    )
                    Text(
                        "Mornie uses flat 2D surfaces with a gentle directional light. There is no glass, gloss or 3D effect.",
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.onSurfaceMuted,
                    )
                }
            }
            item {
                PillButton(
                    text = "Restore appearance defaults",
                    style = PillStyle.Ghost,
                    onClick = { showResetDialog = true },
                )
            }
            item { Spacer(Modifier.height(20.dp)) }
        }
    }

    if (showScheduleDialog) {
        var sunrise by remember { mutableStateOf(settings.autoThemeSunshineHour) }
        var sunset by remember { mutableStateOf(settings.autoThemeSunsetHour) }
        var midnight by remember { mutableStateOf(settings.autoThemeMidnightHour) }
        MornieDialog(
            title = "Theme schedule",
            onDismiss = { showScheduleDialog = false },
            confirmLabel = "Save",
            onConfirm = {
                scope.launch { container.settings.setAutoThemeHours(sunrise, sunset, midnight) }
                showScheduleDialog = false
            },
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Sunshine starts at ${sunrise}:00", style = MaterialTheme.typography.bodyMedium)
                Slider(
                    value = sunrise.toFloat(),
                    onValueChange = { sunrise = it.toInt().coerceIn(0, 23) },
                    valueRange = 0f..23f,
                    steps = 22,
                )
                Text("Sunset starts at ${sunset}:00", style = MaterialTheme.typography.bodyMedium)
                Slider(
                    value = sunset.toFloat(),
                    onValueChange = { sunset = it.toInt().coerceIn(0, 23) },
                    valueRange = 0f..23f,
                    steps = 22,
                )
                Text("Midnight starts at ${midnight}:00", style = MaterialTheme.typography.bodyMedium)
                Slider(
                    value = midnight.toFloat(),
                    onValueChange = { midnight = it.toInt().coerceIn(0, 23) },
                    valueRange = 0f..23f,
                    steps = 22,
                )
            }
        }
    }
    if (showResetDialog) {
        MornieDialog(
            title = "Restore appearance?",
            onDismiss = { showResetDialog = false },
            confirmLabel = "Restore",
            onConfirm = {
                scope.launch {
                    container.settings.setThemeMode(ThemeMode.SYSTEM.name)
                    container.settings.setPrimaryColor("sunshine")
                    container.settings.setMascotChoice("sunshine")
                    container.settings.setShowMascot(true)
                    container.settings.setReduceMotion(false)
                    container.settings.setFontSize(1f)
                    container.settings.setMotionSpeed(0.6f)
                    container.settings.setGradientIntensity(0.6f)
                    container.settings.setShadowIntensity(0.25f)
                }
                showResetDialog = false
            },
        ) {
            Text("Themes, colours, mascot and motion return to their defaults. Your alarms, habits and focus history are not changed.")
        }
    }
}

private fun themeLabel(mode: String): String = when (mode) {
    ThemeMode.SUNSHINE.name -> "Sunshine"
    ThemeMode.SUNSET.name -> "Sunset"
    ThemeMode.MIDNIGHT.name -> "Midnight"
    ThemeMode.AUTO.name -> "Automatic"
    else -> "Follow system"
}

@Composable
private fun ThemePreviewCard(
    title: String,
    subtitle: String,
    top: Color,
    bottom: Color,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val palette = LocalMorniePalette.current
    Column(
        modifier = modifier
            .background(Brush.verticalGradient(listOf(top, bottom)), com.mornie.alarm.ui.components.CardShape)
            .clickable(onClick = onClick)
            .padding(14.dp),
    ) {
        Text("06:30", style = MaterialTheme.typography.headlineMedium, color = if (top == Sunshine) Color(0xFF4A3928) else Color(0xFFF6EFE7))
        Text(title, style = MaterialTheme.typography.titleSmall, color = if (top == Sunshine) Color(0xFF5B4632) else Color(0xFFF6EFE7))
        Text(subtitle, style = MaterialTheme.typography.bodySmall, color = if (top == Sunshine) Color(0xFF6B5233) else Color(0xFFBDB4C8))
        if (selected) {
            Spacer(Modifier.height(6.dp))
            Text("Selected", style = MaterialTheme.typography.labelSmall, color = if (top == Sunshine) Color(0xFF4A3928) else Color(0xFFF6EFE7))
        }
    }
}

@Composable
private fun MascotChoice(
    label: String,
    kind: MascotKind,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val palette = LocalMorniePalette.current
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .clickable(onClick = onClick)
            .padding(10.dp),
    ) {
        Box(
            modifier = Modifier
                .size(96.dp)
                .background(if (selected) palette.surfaceAlt else Color.Transparent, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            MornieMascot(
                kind = kind,
                mood = com.mornie.alarm.ui.components.MascotMood.HAPPY,
                modifier = Modifier.size(88.dp),
            )
        }
        Text(label, style = MaterialTheme.typography.labelLarge, color = palette.onSurface, textAlign = TextAlign.Center)
        if (selected) {
            Text("Selected", style = MaterialTheme.typography.labelSmall, color = palette.onSurfaceMuted)
        }
    }
}
