package com.mornie.alarm.ui.screens

import android.content.Intent
import android.provider.Settings
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Accessibility
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.Backup
import androidx.compose.material.icons.rounded.ColorLens
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.mornie.alarm.core.LocalAppContainer
import com.mornie.alarm.data.BuiltInSounds
import com.mornie.alarm.data.UserSettings
import com.mornie.alarm.ui.components.InlineChoiceRow
import com.mornie.alarm.ui.components.MornieCard
import com.mornie.alarm.ui.components.MornieDialog
import com.mornie.alarm.ui.components.MornieScaffold
import com.mornie.alarm.ui.components.MornieSwitch
import com.mornie.alarm.ui.components.NumberStepper
import com.mornie.alarm.ui.components.ScreenTitle
import com.mornie.alarm.ui.components.SectionHeader
import com.mornie.alarm.ui.components.SettingRow
import com.mornie.alarm.ui.components.ValueRow
import com.mornie.alarm.ui.nav.Routes
import com.mornie.alarm.ui.theme.LocalMorniePalette
import com.mornie.alarm.ui.util.rememberIs24Hour
import kotlinx.coroutines.launch

@Composable
fun SettingsScreen(
    onBack: () -> Unit,
    onNavigate: (String) -> Unit,
) {
    val container = LocalAppContainer.current
    val context = LocalContext.current
    val palette = LocalMorniePalette.current
    val scope = rememberCoroutineScope()
    val settings by container.settings.settings.collectAsStateWithLifecycle(UserSettings())
    var showSnoozeDialog by remember { mutableStateOf(false) }
    var showUpcomingDialog by remember { mutableStateOf(false) }
    var showDifficultyDialog by remember { mutableStateOf(false) }
    var showReminderSoundDialog by remember { mutableStateOf(false) }
    var showLanguageDialog by remember { mutableStateOf(false) }
    var language by remember { mutableStateOf("English") }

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
            item { ScreenTitle(title = "Settings", subtitle = "No account. No ads. No tracking.", onBack = onBack) }

            item {
                SectionHeader(title = "General")
                MornieCard(contentPadding = PaddingValues(16.dp)) {
                    ValueRow("Time format", when (settings.timeFormat) {
                        "24" -> "24-hour"
                        "12" -> "12-hour"
                        else -> "Follow system"
                    })
                    InlineChoiceRow(
                        options = listOf("SYSTEM" to "System", "12" to "12-hour", "24" to "24-hour"),
                        selected = settings.timeFormat,
                        onSelect = { scope.launch { container.settings.setTimeFormat(it) } },
                    )
                    SettingRow(
                        title = "Week starts on",
                        subtitle = if (settings.weekStartsMonday) "Monday" else "Sunday",
                        trailing = {
                            MornieSwitch(settings.weekStartsMonday, onCheckedChange = { enabled ->
                                scope.launch { container.settings.setWeekStartsMonday(enabled) }
                            })
                        },
                    )
                    ValueRow("Language", language, onClick = { showLanguageDialog = true })
                }
            }

            item {
                SectionHeader(title = "Alarm defaults")
                MornieCard(contentPadding = PaddingValues(16.dp)) {
                    ValueRow("Default snooze", "${settings.defaultSnoozeMinutes} min", onClick = { showSnoozeDialog = true })
                    ValueRow("Maximum snoozes", "${settings.defaultMaxSnoozes}", onClick = { showSnoozeDialog = true })
                    ValueRow(
                        "Upcoming reminder",
                        if (settings.defaultUpcomingMinutes <= 0) "Off" else "${settings.defaultUpcomingMinutes} min before",
                        onClick = { showUpcomingDialog = true },
                    )
                    ValueRow(
                        "Default alarm sound",
                        BuiltInSounds.all.firstOrNull { it.ref == settings.defaultAlarmSound }?.title ?: "Mornie chime",
                        onClick = { onNavigate(Routes.MEDIA) },
                    )
                    ValueRow(
                        "Default mission difficulty",
                        settings.defaultMissionDifficulty.lowercase().replaceFirstChar { it.uppercase() },
                        onClick = { showDifficultyDialog = true },
                    )
                }
            }

            item {
                SectionHeader(title = "Habits & reminders")
                MornieCard(contentPadding = PaddingValues(16.dp)) {
                    ValueRow(
                        "Default reminder sound",
                        BuiltInSounds.all.firstOrNull { it.ref == settings.defaultReminderSound }?.title ?: "Gentle ping",
                        onClick = { showReminderSoundDialog = true },
                    )
                    SettingRow(
                        title = "Advance reminders",
                        subtitle = "Offer a heads-up before habit reminders that support it",
                        trailing = {
                            MornieSwitch(settings.habitAdvanceNotifications, onCheckedChange = { enabled ->
                                scope.launch { container.settings.setHabitAdvanceNotifications(enabled) }
                            })
                        },
                    )
                    Text(
                        "Reminder sounds are always optional. Silent, vibration-only and notification-only reminders are fully supported.",
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.onSurfaceMuted,
                    )
                }
            }

            item {
                SectionHeader(title = "Notifications")
                MornieCard(contentPadding = PaddingValues(16.dp)) {
                    SettingRow(
                        title = "Snoozed alarm countdown",
                        subtitle = "Show a live countdown while an alarm is snoozed",
                        trailing = {
                            MornieSwitch(settings.snoozeNotificationEnabled, onCheckedChange = { enabled ->
                                scope.launch { container.settings.setSnoozeNotification(enabled) }
                            })
                        },
                    )
                    SettingRow(
                        title = "System notification settings",
                        subtitle = "Channels and permissions",
                        icon = Icons.Rounded.Notifications,
                        onClick = {
                            val intent = Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
                                putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
                            }
                            runCatching { context.startActivity(intent) }
                        },
                    )
                }
            }

            item {
                SectionHeader(title = "Display & appearance")
                MornieCard(contentPadding = PaddingValues(16.dp)) {
                    SettingRow(
                        title = "Themes, mascots & motion",
                        subtitle = "Make Mornie yours",
                        icon = Icons.Rounded.ColorLens,
                        onClick = { onNavigate(Routes.APPEARANCE) },
                    )
                    SettingRow(
                        title = "Reduce motion",
                        subtitle = "Use static or minimal transitions",
                        icon = Icons.Rounded.Accessibility,
                        trailing = {
                            MornieSwitch(settings.reduceMotion, onCheckedChange = { enabled ->
                                scope.launch { container.settings.setReduceMotion(enabled) }
                            })
                        },
                    )
                }
            }

            item {
                SectionHeader(title = "Reliability")
                MornieCard(contentPadding = PaddingValues(16.dp)) {
                    SettingRow(
                        title = "Permissions & alarm reliability",
                        subtitle = "Exact alarms, notifications, full-screen access",
                        icon = Icons.Rounded.Shield,
                        onClick = { onNavigate(Routes.PERMISSIONS) },
                    )
                    SettingRow(
                        title = "Focus app blocking",
                        subtitle = "Optional Accessibility access. Timer-only focus always works.",
                        icon = Icons.Rounded.Security,
                        onClick = { onNavigate(Routes.FOCUS) },
                    )
                }
            }

            item {
                SectionHeader(title = "Music & wallpapers")
                MornieCard(contentPadding = PaddingValues(16.dp)) {
                    SettingRow(
                        title = "Music library",
                        subtitle = "Built-in sounds, local folders and downloads",
                        icon = Icons.Rounded.MusicNote,
                        onClick = { onNavigate(Routes.MEDIA) },
                    )
                    SettingRow(
                        title = "Widgets",
                        subtitle = "World clock, alarms, habits and timers",
                        icon = Icons.Rounded.Timer,
                        onClick = { onNavigate(Routes.WIDGET_GUIDE) },
                    )
                }
            }

            item {
                SectionHeader(title = "Data & privacy")
                MornieCard(contentPadding = PaddingValues(16.dp)) {
                    SettingRow(
                        title = "Backup & restore",
                        subtitle = "Export a local file you control",
                        icon = Icons.Rounded.Backup,
                        onClick = { onNavigate(Routes.BACKUP) },
                    )
                    SettingRow(
                        title = "Privacy",
                        subtitle = "What Mornie stores, and what it never does",
                        icon = Icons.Rounded.Shield,
                        onClick = { onNavigate(Routes.PRIVACY) },
                    )
                }
            }

            item {
                SectionHeader(title = "About")
                MornieCard(contentPadding = PaddingValues(16.dp)) {
                    SettingRow(
                        title = "Updates",
                        subtitle = "Check for a new Mornie version",
                        icon = Icons.Rounded.SystemUpdate,
                        onClick = { onNavigate(Routes.UPDATES) },
                    )
                    SettingRow(
                        title = "Open-source licenses",
                        subtitle = "Everything Mornie is built on",
                        icon = Icons.Rounded.Info,
                        onClick = { onNavigate(Routes.LICENSES) },
                    )
                    SettingRow(
                        title = "About Mornie",
                        subtitle = "Version and project information",
                        icon = Icons.Rounded.Info,
                        onClick = { onNavigate(Routes.ABOUT) },
                    )
                    SettingRow(
                        title = "Replay introduction",
                        subtitle = "See the six welcome pages again",
                        icon = Icons.Rounded.Info,
                        onClick = { onNavigate(Routes.ONBOARDING) },
                    )
                    ValueRow("Version", com.mornie.alarm.BuildConfig.VERSION_NAME)
                }
            }

            item { Spacer(Modifier.height(20.dp)) }
        }
    }

    if (showSnoozeDialog) {
        var minutes by remember { mutableStateOf(settings.defaultSnoozeMinutes) }
        var max by remember { mutableStateOf(settings.defaultMaxSnoozes) }
        MornieDialog(
            title = "Alarm defaults",
            onDismiss = { showSnoozeDialog = false },
            confirmLabel = "Save",
            onConfirm = {
                scope.launch {
                    container.settings.setDefaultSnooze(minutes)
                    container.settings.setDefaultMaxSnoozes(max)
                }
                showSnoozeDialog = false
            },
        ) {
            Column {
                InlineChoiceRow(
                    options = listOf(5, 10, 15, 20).map { it.toString() to "$it min" },
                    selected = minutes.toString(),
                    onSelect = { minutes = it.toIntOrNull() ?: 5 },
                )
                NumberStepper(value = max, onChange = { max = it }, label = "Maximum snoozes", max = 10)
            }
        }
    }
    if (showUpcomingDialog) {
        MornieDialog(
            title = "Upcoming reminder",
            onDismiss = { showUpcomingDialog = false },
            confirmLabel = "Done",
            onConfirm = { showUpcomingDialog = false },
        ) {
            Column {
                listOf(0, 5, 10, 15, 30).forEach { minutes ->
                    ValueRow(
                        if (minutes == 0) "Off" else "$minutes minutes before",
                        if (settings.defaultUpcomingMinutes == minutes) "Selected" else "",
                        onClick = {
                            scope.launch { container.settings.setDefaultUpcoming(minutes) }
                            showUpcomingDialog = false
                        },
                    )
                }
            }
        }
    }
    if (showDifficultyDialog) {
        MornieDialog(
            title = "Default difficulty",
            onDismiss = { showDifficultyDialog = false },
            confirmLabel = "Done",
            onConfirm = { showDifficultyDialog = false },
        ) {
            Column {
                listOf("EASY", "MEDIUM", "HARD").forEach { level ->
                    ValueRow(
                        level.lowercase().replaceFirstChar { it.uppercase() },
                        if (settings.defaultMissionDifficulty == level) "Selected" else "",
                        onClick = {
                            scope.launch { container.settings.setDefaultMissionDifficulty(level) }
                            showDifficultyDialog = false
                        },
                    )
                }
            }
        }
    }
    if (showReminderSoundDialog) {
        MornieDialog(
            title = "Default reminder sound",
            onDismiss = { showReminderSoundDialog = false },
            confirmLabel = "Done",
            onConfirm = { showReminderSoundDialog = false },
        ) {
            Column {
                BuiltInSounds.all.take(3).forEach { sound ->
                    ValueRow(
                        sound.title,
                        if (settings.defaultReminderSound == sound.ref) "Selected" else "",
                        onClick = {
                            scope.launch { container.settings.setDefaultReminderSound(sound.ref) }
                            showReminderSoundDialog = false
                        },
                    )
                }
            }
        }
    }
    if (showLanguageDialog) {
        MornieDialog(
            title = "Language",
            onDismiss = { showLanguageDialog = false },
            confirmLabel = "Done",
            onConfirm = { showLanguageDialog = false },
        ) {
            Column {
                Text(
                    "Mornie ships in English. The interface is built on Android string resources so community translations can be added without code changes.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = palette.onSurfaceMuted,
                )
                Spacer(Modifier.height(8.dp))
                ValueRow(language, "System default")
            }
        }
    }
}
