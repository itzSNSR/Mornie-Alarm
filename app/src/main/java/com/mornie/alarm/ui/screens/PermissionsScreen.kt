package com.mornie.alarm.ui.screens

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import android.provider.Settings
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
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.mornie.alarm.audio.ShortSoundPlayer
import com.mornie.alarm.core.LocalAppContainer
import com.mornie.alarm.core.Notifications
import com.mornie.alarm.data.BuiltInSounds
import com.mornie.alarm.ui.components.MornieCard
import com.mornie.alarm.ui.components.MornieScaffold
import com.mornie.alarm.ui.components.PillButton
import com.mornie.alarm.ui.components.PillStyle
import com.mornie.alarm.ui.components.ScreenTitle
import com.mornie.alarm.ui.components.SectionHeader
import com.mornie.alarm.ui.components.SettingRow
import com.mornie.alarm.ui.theme.LocalMorniePalette

@Composable
fun PermissionsScreen(onBack: () -> Unit) {
    val container = LocalAppContainer.current
    val context = LocalContext.current
    val palette = LocalMorniePalette.current
    var refresh by remember { mutableIntStateOf(0) }
    var testScheduled by remember { mutableStateOf(false) }
    val soundPlayer = remember { ShortSoundPlayer() }

    LifecycleResumeEffect(Unit) {
        refresh++
        onPauseOrDispose { }
    }

    val exact = remember(refresh) { container.scheduler.canScheduleExact() }
    val notifications = remember(refresh) { Notifications.canPost(context) }
    val fullScreen = remember(refresh) { container.scheduler.canUseFullScreenIntent() }
    val battery = remember(refresh) {
        val pm = context.getSystemService(PowerManager::class.java)
        pm?.isIgnoringBatteryOptimizations(context.packageName) == true
    }
    val overlay = remember(refresh) { Settings.canDrawOverlays(context) }
    val camera = remember(refresh) {
        ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
    }
    val activity = remember(refresh) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            ContextCompat.checkSelfPermission(context, Manifest.permission.ACTIVITY_RECOGNITION) == PackageManager.PERMISSION_GRANTED
        } else true
    }
    val accessibility = remember(refresh) { isAccessibilityEnabled(context) }

    val notificationLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { refresh++ }
    val cameraLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { refresh++ }
    val activityLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { refresh++ }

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
                    title = "Permissions & reliability",
                    subtitle = "A reliable alarm needs a little help from Android.",
                    onBack = onBack,
                )
            }
            item {
                MornieCard(contentPadding = PaddingValues(16.dp)) {
                    SettingRow(
                        title = "Exact alarms",
                        subtitle = if (exact) "Granted — alarms can ring at the exact minute" else "Not granted — the system may delay your alarm",
                        onClick = {
                            runCatching { context.startActivity(container.scheduler.exactAlarmSettingsIntent()) }
                        },
                        trailing = { StatusText(exact) },
                    )
                    SettingRow(
                        title = "Notifications",
                        subtitle = if (notifications) "Granted" else "Required for alarms and reminders to appear",
                        onClick = {
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            } else {
                                runCatching {
                                    context.startActivity(
                                        Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
                                            putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
                                        },
                                    )
                                }
                            }
                        },
                        trailing = { StatusText(notifications) },
                    )
                    SettingRow(
                        title = "Full-screen alarms",
                        subtitle = if (fullScreen) "Allowed" else "Android may show the ringing screen only as a notification",
                        onClick = {
                            runCatching { context.startActivity(container.scheduler.fullScreenIntentSettings()) }
                        },
                        trailing = { StatusText(fullScreen) },
                    )
                    SettingRow(
                        title = "Battery optimization",
                        subtitle = if (battery) "Mornie is exempt" else "Some devices delay alarms under battery saver",
                        onClick = {
                            runCatching {
                                context.startActivity(
                                    Intent(
                                        Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS,
                                        Uri.parse("package:${context.packageName}"),
                                    ),
                                )
                            }
                        },
                        trailing = { Text(if (battery) "Exempt" else "Review", style = MaterialTheme.typography.labelSmall, color = palette.onSurfaceMuted) },
                    )
                    SettingRow(
                        title = "Display over other apps",
                        subtitle = if (overlay) "Allowed" else "Shows alarm controls if another app is open",
                        onClick = {
                            runCatching {
                                context.startActivity(
                                    Intent(
                                        Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                                        Uri.parse("package:${context.packageName}"),
                                    ),
                                )
                            }
                        },
                        trailing = { StatusText(overlay) },
                    )
                }
            }
            item {
                SectionHeader(title = "Optional features")
                MornieCard(contentPadding = PaddingValues(16.dp)) {
                    SettingRow(
                        title = "Camera",
                        subtitle = "QR, photo and dance missions, plus wallpapers you choose",
                        onClick = { cameraLauncher.launch(Manifest.permission.CAMERA) },
                        trailing = { StatusText(camera, optional = true) },
                    )
                    SettingRow(
                        title = "Physical activity",
                        subtitle = "Step mission only",
                        onClick = {
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                                activityLauncher.launch(Manifest.permission.ACTIVITY_RECOGNITION)
                            }
                        },
                        trailing = { StatusText(activity, optional = true) },
                    )
                    SettingRow(
                        title = "Accessibility",
                        subtitle = "Only for Focus app blocking. Turn it off any time.",
                        onClick = { runCatching { context.startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)) } },
                        trailing = { StatusText(accessibility, optional = true) },
                    )
                }
            }
            item {
                SectionHeader(title = "Test your alarm")
                MornieCard(contentPadding = PaddingValues(16.dp)) {
                    Text(
                        "Play the chime now and schedule a test alarm in ten seconds. Nothing is added to your alarm list.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = palette.onSurface,
                    )
                    Spacer(Modifier.height(8.dp))
                    PillButton(
                        text = "Play alarm sound",
                        style = PillStyle.Ghost,
                        onClick = { soundPlayer.play(context, BuiltInSounds.DEFAULT_ALARM, 0.7f, 5) },
                    )
                    Spacer(Modifier.height(8.dp))
                    PillButton(
                        text = if (testScheduled) "Test alarm scheduled" else "Schedule a test alarm",
                        enabled = !testScheduled,
                        onClick = {
                            container.scheduler.scheduleTestAlarm(10)
                            testScheduled = true
                        },
                    )
                    if (testScheduled) {
                        Text(
                            "Lock your screen if you like. The test alarm rings once, in ten seconds.",
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.onSurfaceMuted,
                        )
                    }
                }
            }
            item {
                SectionHeader(title = "What Mornie cannot control")
                MornieCard(contentPadding = PaddingValues(16.dp)) {
                    Text(
                        "If you force-stop Mornie from Android settings, Android blocks all scheduled work until you open the app again. Mornie cannot override that.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = palette.onSurface,
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        "On some manufacturer builds (including Vivo, Oppo, Xiaomi and Samsung), background restrictions can delay alarms. Allow Mornie to run in the background, disable aggressive battery saving for Mornie, and avoid clearing it from the recent-apps list. Test a locked-screen alarm before relying on it.",
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.onSurfaceMuted,
                    )
                    Spacer(Modifier.height(10.dp))
                    PillButton(
                        text = "Open app settings",
                        style = PillStyle.Ghost,
                        onClick = {
                            runCatching {
                                context.startActivity(
                                    Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:${context.packageName}")),
                                )
                            }
                        },
                    )
                }
            }
            item { Spacer(Modifier.height(20.dp)) }
        }
    }
    androidx.compose.runtime.DisposableEffect(Unit) {
        onDispose { soundPlayer.stop() }
    }
}

@Composable
private fun StatusText(granted: Boolean, optional: Boolean = false) {
    val palette = LocalMorniePalette.current
    Text(
        when {
            granted -> "Granted"
            optional -> "Optional"
            else -> "Not granted"
        },
        style = MaterialTheme.typography.labelSmall,
        color = if (granted) palette.success else palette.onSurfaceMuted,
    )
}
