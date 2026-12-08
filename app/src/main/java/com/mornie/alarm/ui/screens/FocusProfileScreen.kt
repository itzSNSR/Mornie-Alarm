package com.mornie.alarm.ui.screens

import android.content.pm.PackageManager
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Checkbox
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.mornie.alarm.core.LocalAppContainer
import com.mornie.alarm.data.FocusProfileEntity
import com.mornie.alarm.ui.components.InlineChoiceRow
import com.mornie.alarm.ui.components.MornieCard
import com.mornie.alarm.ui.components.MornieScaffold
import com.mornie.alarm.ui.components.MornieSwitch
import com.mornie.alarm.ui.components.MornieTextField
import com.mornie.alarm.ui.components.NumberStepper
import com.mornie.alarm.ui.components.PillButton
import com.mornie.alarm.ui.components.ScreenTitle
import com.mornie.alarm.ui.components.SettingRow
import com.mornie.alarm.ui.theme.LocalMorniePalette
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private data class InstalledApp(val packageName: String, val label: String)

@Composable
fun FocusProfileScreen(profileId: Long?, onBack: () -> Unit) {
    val container = LocalAppContainer.current
    val context = LocalContext.current
    val palette = LocalMorniePalette.current
    val scope = rememberCoroutineScope()
    var name by remember { mutableStateOf("Deep work") }
    var duration by remember { mutableIntStateOf(30) }
    var allowBreaks by remember { mutableStateOf(true) }
    var breakMinutes by remember { mutableIntStateOf(5) }
    var blockApps by remember { mutableStateOf(false) }
    var blocked by remember { mutableStateOf<Set<String>>(emptySet()) }
    var apps by remember { mutableStateOf<List<InstalledApp>>(emptyList()) }
    var search by remember { mutableStateOf("") }
    var initialized by remember { mutableStateOf(profileId == null) }

    LaunchedEffect(profileId) {
        if (profileId != null && !initialized) {
            val profile = container.db.focusDao().profile(profileId)
            if (profile != null) {
                name = profile.name
                duration = profile.durationMinutes
                allowBreaks = profile.allowBreaks
                breakMinutes = profile.breakMinutes
                blockApps = profile.blockApps
                blocked = profile.blockedPackages.split('\n').filter { it.isNotBlank() }.toSet()
            }
            initialized = true
        }
        apps = withContext(Dispatchers.IO) { loadInstalledApps(context) }
    }

    val filtered = remember(apps, search) {
        if (search.isBlank()) apps else apps.filter {
            it.label.contains(search, ignoreCase = true) || it.packageName.contains(search, ignoreCase = true)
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
                    title = if (profileId == null) "New focus profile" else "Edit profile",
                    subtitle = "Save a routine you can start in one tap.",
                    onBack = onBack,
                )
            }
            item {
                MornieCard(contentPadding = PaddingValues(16.dp)) {
                    MornieTextField(label = "Profile name", value = name, onValueChange = { name = it })
                    NumberStepper(
                        value = duration,
                        onChange = { duration = it },
                        label = "Focus duration",
                        min = 5,
                        max = 180,
                        step = 5,
                        format = { "$it min" },
                    )
                    SettingRow(
                        title = "Allow a break",
                        subtitle = "A short pause inside the session",
                        trailing = { MornieSwitch(allowBreaks, { allowBreaks = it }) },
                    )
                    if (allowBreaks) {
                        NumberStepper(
                            value = breakMinutes,
                            onChange = { breakMinutes = it },
                            label = "Break length",
                            min = 1,
                            max = 30,
                            format = { "$it min" },
                        )
                    }
                }
            }
            item {
                MornieCard(contentPadding = PaddingValues(16.dp)) {
                    SettingRow(
                        title = "Pause distracting apps",
                        subtitle = "Optional. Requires Accessibility access, never used otherwise.",
                        trailing = { MornieSwitch(blockApps, { blockApps = it }) },
                    )
                    if (blockApps) {
                        MornieTextField(label = "Search apps", value = search, onValueChange = { search = it })
                        Text(
                            "${blocked.size} apps selected",
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.onSurfaceMuted,
                        )
                    }
                }
            }
            if (blockApps) {
                items(filtered.take(80), key = { it.packageName }) { app ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                blocked = if (app.packageName in blocked) blocked - app.packageName else blocked + app.packageName
                            }
                            .padding(vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Checkbox(
                            checked = app.packageName in blocked,
                            onCheckedChange = { checked ->
                                blocked = if (checked) blocked + app.packageName else blocked - app.packageName
                            },
                        )
                        Column(Modifier.weight(1f)) {
                            Text(app.label, style = MaterialTheme.typography.bodyLarge, color = palette.onSurface)
                            Text(app.packageName, style = MaterialTheme.typography.bodySmall, color = palette.onSurfaceMuted)
                        }
                    }
                }
            }
            item { Spacer(Modifier.height(12.dp)) }
            item {
                PillButton(
                    text = "Save profile",
                    enabled = name.isNotBlank(),
                    onClick = {
                        scope.launch {
                            val existing = profileId?.let { container.db.focusDao().profile(it) }
                            container.db.focusDao().upsertProfile(
                                FocusProfileEntity(
                                    id = existing?.id ?: 0L,
                                    name = name,
                                    durationMinutes = duration,
                                    blockedPackages = blocked.joinToString("\n"),
                                    breakMinutes = breakMinutes,
                                    allowBreaks = allowBreaks,
                                    blockApps = blockApps,
                                ),
                            )
                            onBack()
                        }
                    },
                )
            }
        }
    }
}

private fun loadInstalledApps(context: android.content.Context): List<InstalledApp> {
    val pm = context.packageManager
    val intent = android.content.Intent(android.content.Intent.ACTION_MAIN).apply {
        addCategory(android.content.Intent.CATEGORY_LAUNCHER)
    }
    val resolved = if (android.os.Build.VERSION.SDK_INT >= 33) {
        pm.queryIntentActivities(
            intent,
            PackageManager.ResolveInfoFlags.of(PackageManager.GET_META_DATA.toLong()),
        )
    } else {
        @Suppress("DEPRECATION")
        pm.queryIntentActivities(intent, 0)
    }
    return resolved
        .map { info ->
            InstalledApp(
                packageName = info.activityInfo.packageName,
                label = info.loadLabel(pm).toString(),
            )
        }
        .filterNot { it.packageName == context.packageName || it.packageName == "com.mornie.alarm.debug" }
        .distinctBy { it.packageName }
        .sortedBy { it.label.lowercase() }
}
