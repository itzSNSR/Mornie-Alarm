package com.mornie.alarm.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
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
import com.mornie.alarm.backup.BackupManager
import com.mornie.alarm.backup.BackupPreview
import com.mornie.alarm.core.LocalAppContainer
import com.mornie.alarm.core.TimeUtils
import com.mornie.alarm.data.UserSettings
import com.mornie.alarm.ui.components.InlineError
import com.mornie.alarm.ui.components.MornieCard
import com.mornie.alarm.ui.components.MornieDialog
import com.mornie.alarm.ui.components.MornieScaffold
import com.mornie.alarm.ui.components.MornieSwitch
import com.mornie.alarm.ui.components.PillButton
import com.mornie.alarm.ui.components.PillStyle
import com.mornie.alarm.ui.components.ScreenTitle
import com.mornie.alarm.ui.components.SectionHeader
import com.mornie.alarm.ui.components.SettingRow
import com.mornie.alarm.ui.theme.LocalMorniePalette
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun BackupScreen(onBack: () -> Unit) {
    val container = LocalAppContainer.current
    val context = LocalContext.current
    val palette = LocalMorniePalette.current
    val scope = rememberCoroutineScope()
    val settings by container.settings.settings.collectAsStateWithLifecycle(UserSettings())
    var includeMedia by remember { mutableStateOf(false) }
    var status by remember { mutableStateOf<String?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    var preview by remember { mutableStateOf<BackupPreview?>(null) }
    var importingUri by remember { mutableStateOf<android.net.Uri?>(null) }
    var busy by remember { mutableStateOf(false) }
    val manager = remember { BackupManager(context) }

    val exportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/zip")) { uri ->
        if (uri != null) {
            scope.launch {
                busy = true
                error = null
                val result = withContext(Dispatchers.IO) {
                    runCatching { manager.export(uri, includeMedia) }
                }
                busy = false
                result.fold(
                    onSuccess = {
                        status = "Backup saved · ${it.alarms} alarms, ${it.habits} reminders"
                        container.settings.setLastBackup(System.currentTimeMillis())
                    },
                    onFailure = { error = it.message ?: "Backup failed" },
                )
            }
        }
    }
    val importLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            scope.launch {
                busy = true
                error = null
                val result = withContext(Dispatchers.IO) { runCatching { manager.inspect(uri) } }
                busy = false
                result.fold(
                    onSuccess = {
                        preview = it
                        importingUri = uri
                    },
                    onFailure = { error = "This file is not a valid Mornie backup." },
                )
            }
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
                    title = "Backup & restore",
                    subtitle = "Your data, in your hands.",
                    onBack = onBack,
                )
            }
            item {
                MornieCard(contentPadding = PaddingValues(16.dp)) {
                    Text(
                        "Backups are ordinary ZIP files saved wherever you choose. No cloud account is involved.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = palette.onSurface,
                    )
                    SettingRow(
                        title = "Include images and audio",
                        subtitle = "Wallpapers and downloaded sounds referenced by your alarms",
                        trailing = { MornieSwitch(includeMedia, { includeMedia = it }) },
                    )
                    if (settings.lastBackupAt > 0) {
                        Text(
                            "Last backup · ${TimeUtils.formatDate(TimeUtils.dateOf(settings.lastBackupAt))}",
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.onSurfaceMuted,
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    PillButton(
                        text = "Export backup",
                        enabled = !busy,
                        onClick = {
                            val date = java.time.LocalDate.now().toString()
                            exportLauncher.launch("Mornie-backup-$date.zip")
                        },
                    )
                }
            }
            item {
                SectionHeader(title = "Restore")
                MornieCard(contentPadding = PaddingValues(16.dp)) {
                    Text(
                        "Imported alarms stay disabled until you review them, so nothing rings unexpectedly.",
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.onSurfaceMuted,
                    )
                    Spacer(Modifier.height(8.dp))
                    PillButton(
                        text = "Import backup",
                        style = PillStyle.Ghost,
                        enabled = !busy,
                        onClick = { importLauncher.launch(arrayOf("application/zip", "application/octet-stream")) },
                    )
                }
            }
            if (busy) {
                item { Text("Working…", style = MaterialTheme.typography.bodySmall, color = palette.onSurfaceMuted) }
            }
            status?.let {
                item { Text(it, style = MaterialTheme.typography.bodyMedium, color = palette.success) }
            }
            error?.let {
                item { InlineError(text = it) }
            }
            item {
                MornieCard(contentPadding = PaddingValues(16.dp)) {
                    Text("What a backup contains", style = MaterialTheme.typography.titleSmall, color = palette.onSurface)
                    Text(
                        "Alarms, reminder schedules and completions, world-clock cities, focus profiles, Pomodoro and focus history, bedtime settings, custom motivation messages, registered code values, widget configurations, downloaded media metadata and your preferences.",
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.onSurfaceMuted,
                    )
                    Text(
                        "External service tokens are never included. Camera mission calibration photos are not exported.",
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.onSurfaceMuted,
                    )
                }
            }
            item { Spacer(Modifier.height(20.dp)) }
        }
    }

    preview?.let { p ->
        MornieDialog(
            title = "Restore this backup?",
            onDismiss = { preview = null; importingUri = null },
            confirmLabel = "Restore",
            onConfirm = {
                val uri = importingUri
                preview = null
                if (uri != null) {
                    scope.launch {
                        busy = true
                        val result = withContext(Dispatchers.IO) { runCatching { manager.restore(uri) } }
                        busy = false
                        result.fold(
                            onSuccess = {
                                status = "Backup restored · ${it.preview.alarms} alarms (disabled), ${it.preview.habits} reminders"
                                com.mornie.alarm.widgets.MornieWidgetUpdater.updateAll(context)
                            },
                            onFailure = { error = "Restore failed: ${it.message}" },
                        )
                        importingUri = null
                    }
                }
            },
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("Created ${TimeUtils.formatDate(TimeUtils.dateOf(p.createdAt))} · Mornie ${p.appVersion}")
                Text("${p.alarms} alarms · ${p.habits} reminders · ${p.cities} cities")
                Text("${p.focusProfiles} focus profiles · ${p.mediaFiles} media files")
                Text("Restoring is additive. Existing entries are kept.")
            }
        }
    }
}
