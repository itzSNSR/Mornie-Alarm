package com.mornie.alarm.ui.screens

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
import com.mornie.alarm.BuildConfig
import com.mornie.alarm.alarm.RingSession
import com.mornie.alarm.core.LocalAppContainer
import com.mornie.alarm.core.TimeUtils
import com.mornie.alarm.data.UserSettings
import com.mornie.alarm.ui.components.InlineError
import com.mornie.alarm.ui.components.MornieCard
import com.mornie.alarm.ui.components.MornieScaffold
import com.mornie.alarm.ui.components.MornieSwitch
import com.mornie.alarm.ui.components.PillButton
import com.mornie.alarm.ui.components.PillStyle
import com.mornie.alarm.ui.components.ProgressPill
import com.mornie.alarm.ui.components.ScreenTitle
import com.mornie.alarm.ui.components.SectionHeader
import com.mornie.alarm.ui.components.SettingRow
import com.mornie.alarm.ui.components.ValueRow
import com.mornie.alarm.ui.theme.LocalMorniePalette
import com.mornie.alarm.update.UpdateChecker
import com.mornie.alarm.update.UpdateInfo
import com.mornie.alarm.update.UpdateState
import com.mornie.alarm.update.UpdateCheckWorker
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun UpdatesScreen(onBack: () -> Unit) {
    val container = LocalAppContainer.current
    val context = LocalContext.current
    val palette = LocalMorniePalette.current
    val scope = rememberCoroutineScope()
    val settings by container.settings.settings.collectAsStateWithLifecycle(UserSettings())
    val ringing by RingSession.state.collectAsStateWithLifecycle()
    var state by remember { mutableStateOf<UpdateState>(UpdateState.Idle) }
    var status by remember { mutableStateOf<String?>(null) }
    val isGithub = BuildConfig.DISTRIBUTION_CHANNEL != "play"

    fun check() {
        scope.launch {
            state = UpdateState.Checking
            status = null
            val result = UpdateChecker.check(context, container.settings.current().updateChannel == "BETA")
            state = result.fold(
                onSuccess = { info -> if (info == null) UpdateState.UpToDate else UpdateState.Available(info) },
                onFailure = { UpdateState.Failed(it.message ?: "Could not check for updates") },
            )
            container.settings.setLastUpdateCheck(System.currentTimeMillis())
        }
    }

    fun download(info: UpdateInfo) {
        scope.launch {
            state = UpdateState.Downloading(info, 0, 0, info.apkSize)
            val wifiOnly = container.settings.current().wifiOnlyDownloads
            val result = withContext(Dispatchers.IO) {
                UpdateChecker.download(context, info, wifiOnly) { progress, bytes, total ->
                    state = UpdateState.Downloading(info, progress, bytes, total)
                }
            }
            state = result.fold(
                onSuccess = { file -> UpdateState.Downloaded(info, file) },
                onFailure = { UpdateState.Failed(it.message ?: "Download failed") },
            )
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
                    title = "Updates",
                    subtitle = "Kept simple, kept in your control.",
                    onBack = onBack,
                )
            }
            item {
                MornieCard(contentPadding = PaddingValues(16.dp)) {
                    ValueRow("Installed version", "${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})")
                    ValueRow("Distribution", if (isGithub) "GitHub Releases" else "Google Play")
                    ValueRow(
                        "Last checked",
                        if (settings.lastUpdateCheckAt > 0) {
                            TimeUtils.formatDate(TimeUtils.dateOf(settings.lastUpdateCheckAt))
                        } else {
                            "Never"
                        },
                    )
                    if (!isGithub) {
                        Text(
                            "This is a Google Play build. Updates are delivered by Google Play so that Android can verify and install them safely.",
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.onSurfaceMuted,
                        )
                        Spacer(Modifier.height(10.dp))
                        PillButton(
                            text = "Open Play Store",
                            onClick = {
                                runCatching {
                                    context.startActivity(
                                        android.content.Intent(
                                            android.content.Intent.ACTION_VIEW,
                                            android.net.Uri.parse("market://details?id=${context.packageName}"),
                                        ),
                                    )
                                }
                            },
                        )
                    } else {
                        SettingRow(
                            title = "Check automatically",
                            subtitle = "About once a day, only when a network is available",
                            trailing = {
                                MornieSwitch(settings.autoUpdateCheck, { enabled ->
                                    scope.launch {
                                        container.settings.setAutoUpdateCheck(enabled)
                                        if (enabled) UpdateCheckWorker.schedule(context) else UpdateCheckWorker.cancel(context)
                                    }
                                })
                            },
                        )
                        SettingRow(
                            title = "Beta channel",
                            subtitle = "Include GitHub pre-releases",
                            trailing = {
                                MornieSwitch(settings.updateChannel == "BETA", { beta ->
                                    scope.launch { container.settings.setUpdateChannel(if (beta) "BETA" else "STABLE") }
                                })
                            },
                        )
                        SettingRow(
                            title = "Download over Wi-Fi only",
                            subtitle = "Recommended for metered connections",
                            trailing = {
                                MornieSwitch(settings.wifiOnlyDownloads, { wifi ->
                                    scope.launch { container.settings.setWifiOnly(wifi) }
                                })
                            },
                        )
                        Spacer(Modifier.height(8.dp))
                        PillButton(
                            text = if (state == UpdateState.Checking) "Checking…" else "Check for updates",
                            enabled = state != UpdateState.Checking,
                            onClick = { check() },
                        )
                        Text(
                            "Updates are downloaded only when you ask. Mornie verifies the package name, version and signing certificate before offering installation, and never installs anything silently.",
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.onSurfaceMuted,
                        )
                    }
                }
            }
            when (val current = state) {
                is UpdateState.UpToDate -> item {
                    MornieCard(contentPadding = PaddingValues(16.dp)) {
                        Text("You are up to date.", style = MaterialTheme.typography.titleMedium, color = palette.onSurface)
                        Text("Mornie ${BuildConfig.VERSION_NAME} is the newest ${if (settings.updateChannel == "BETA") "beta" else "stable"} build available.", style = MaterialTheme.typography.bodySmall, color = palette.onSurfaceMuted)
                    }
                }
                is UpdateState.Available -> item {
                    MornieCard(contentPadding = PaddingValues(16.dp)) {
                        SectionHeader(title = "Mornie ${current.info.versionName}")
                        Text(
                            "Released ${current.info.publishedAt.take(10)}" + if (current.info.prerelease) " · beta" else "",
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.onSurfaceMuted,
                        )
                        Spacer(Modifier.height(8.dp))
                        Text(current.info.changelog.ifBlank { "This release does not include a changelog." }, style = MaterialTheme.typography.bodyMedium, color = palette.onSurface)
                        Spacer(Modifier.height(10.dp))
                        PillButton(text = "Download update", onClick = { download(current.info) })
                    }
                }
                is UpdateState.Downloading -> item {
                    MornieCard(contentPadding = PaddingValues(16.dp)) {
                        Text("Downloading Mornie ${current.info.versionName}", style = MaterialTheme.typography.titleMedium, color = palette.onSurface)
                        Spacer(Modifier.height(8.dp))
                        ProgressPill(progress = current.progress / 100f)
                        Text(
                            "${current.progress}% · ${formatBytes(current.bytes)} of ${if (current.total > 0) formatBytes(current.total) else "unknown"}",
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.onSurfaceMuted,
                        )
                    }
                }
                is UpdateState.Downloaded -> item {
                    MornieCard(contentPadding = PaddingValues(16.dp)) {
                        Text("Ready to install", style = MaterialTheme.typography.titleMedium, color = palette.onSurface)
                        Text("Mornie ${current.info.versionName} passed the package and signature checks.", style = MaterialTheme.typography.bodySmall, color = palette.onSurfaceMuted)
                        Spacer(Modifier.height(10.dp))
                        PillButton(
                            text = "Install update",
                            enabled = ringing == null,
                            onClick = {
                                val result = UpdateChecker.install(context, current.file)
                                result.onFailure { status = it.message }
                            },
                        )
                        Text("Android will ask for your approval before installing.", style = MaterialTheme.typography.bodySmall, color = palette.onSurfaceMuted)
                    }
                }
                is UpdateState.Failed -> item { InlineError(text = current.message, onRetry = { check() }) }
                else -> Unit
            }
            status?.let { item { Text(it, style = MaterialTheme.typography.bodySmall, color = palette.danger) } }
            item {
                Text(
                    "No releases are published automatically from the development branch. If no release exists yet, the check simply reports that you are up to date.",
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.onSurfaceMuted,
                )
            }
            item { Spacer(Modifier.height(20.dp)) }
        }
    }
}

private fun formatBytes(bytes: Long): String = when {
    bytes >= 1_048_576 -> "%.1f MB".format(bytes / 1_048_576.0)
    bytes >= 1024 -> "%.0f KB".format(bytes / 1024.0)
    else -> "$bytes B"
}
