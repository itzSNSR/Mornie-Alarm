package com.mornie.alarm.ui.screens.onboarding

import android.Manifest
import android.content.Intent
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.mornie.alarm.alarm.AlarmScheduler
import com.mornie.alarm.audio.ShortSoundPlayer
import com.mornie.alarm.core.LocalAppContainer
import com.mornie.alarm.core.Notifications
import com.mornie.alarm.data.BuiltInSounds
import com.mornie.alarm.ui.components.MornieMascot
import com.mornie.alarm.ui.components.MornieScaffold
import com.mornie.alarm.ui.components.PillButton
import com.mornie.alarm.ui.components.PillStyle
import com.mornie.alarm.ui.components.Wordmark
import com.mornie.alarm.ui.theme.Lavender
import com.mornie.alarm.ui.theme.LocalMorniePalette
import com.mornie.alarm.ui.theme.Mint
import com.mornie.alarm.ui.theme.Peach
import com.mornie.alarm.ui.theme.Sunshine
import com.mornie.alarm.ui.theme.ThemeMode
import kotlinx.coroutines.launch

@Composable
fun OnboardingScreen(onFinished: () -> Unit) {
    val container = LocalAppContainer.current
    val context = LocalContext.current
    val palette = LocalMorniePalette.current
    val scope = rememberCoroutineScope()
    var page by remember { mutableStateOf(0) }
    var testPlayed by remember { mutableStateOf(false) }
    val player = remember { ShortSoundPlayer() }
    val notificationPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { }
    val total = 6

    val pages = listOf(
        OnboardPage(
            title = "Good morning, sunshine!",
            body = "Meet Mornie, your little companion for better mornings and calmer days.",
            tag = "Your time. Your morning. Your rules.",
            background = Sunshine,
            mood = com.mornie.alarm.ui.components.MascotMood.HAPPY,
        ),
        OnboardPage(
            title = "Yours. Always.",
            body = "Every feature is free. Your mornings belong to you, not advertisers.",
            tag = "No ads · No login · No tracking",
            background = Mint,
            mood = com.mornie.alarm.ui.components.MascotMood.CALM,
        ),
        OnboardPage(
            title = "Wake up your way.",
            body = "Make alarms yours with wake-up missions, personal wallpapers and a little motivation.",
            tag = "Maths · QR · Movement · More",
            background = Peach,
            mood = com.mornie.alarm.ui.components.MascotMood.ALARM,
        ),
        OnboardPage(
            title = "Make space for what matters.",
            body = "Set a focus timer, choose distracting apps to pause, and take breaks at your own pace.",
            tag = "Focus · Pomodoro · Gentle reminders",
            background = Mint,
            mood = com.mornie.alarm.ui.components.MascotMood.FOCUS,
        ),
        OnboardPage(
            title = "A look that feels like you.",
            body = "Choose Sunshine, Sunset or Midnight. Or let Mornie follow your day automatically.",
            tag = "Themes · Mascots · Your colours",
            background = Lavender,
            mood = com.mornie.alarm.ui.components.MascotMood.SLEEPY,
        ),
        OnboardPage(
            title = "Ready to wake up?",
            body = "Set up the permissions that help Mornie ring when you need it. You stay in control of every permission.",
            tag = "Alarms · Notifications · Reliability",
            background = Sunshine,
            mood = com.mornie.alarm.ui.components.MascotMood.HAPPY,
        ),
    )

    MornieScaffold { padding ->
        LazyColumn(
            contentPadding = PaddingValues(
                start = 24.dp,
                end = 24.dp,
                top = padding.calculateTopPadding() + 12.dp,
                bottom = 32.dp,
            ),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            item {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Wordmark(modifier = Modifier.weight(1f))
                    if (page < total - 1) {
                        TextButton(onClick = onFinished) { Text("Skip", color = palette.onSurfaceMuted) }
                    }
                }
            }
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                    repeat(total) { index ->
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(4.dp)
                                .background(
                                    if (index <= page) palette.accent else palette.outline,
                                    RoundedCornerShape(2.dp),
                                ),
                        )
                    }
                }
            }
            val current = pages[page]
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(current.background.copy(alpha = 0.45f), RoundedCornerShape(32.dp))
                        .padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    MornieMascot(
                        mood = current.mood,
                        kind = if (current.background == Lavender) com.mornie.alarm.ui.components.MascotKind.MOON else com.mornie.alarm.ui.components.MascotKind.SUN,
                        modifier = Modifier.size(180.dp),
                    )
                    Text(
                        "STEP ${page + 1} OF $total",
                        style = MaterialTheme.typography.labelMedium,
                        color = palette.onSurfaceMuted,
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        current.title,
                        style = MaterialTheme.typography.headlineLarge,
                        color = palette.onSurface,
                        textAlign = TextAlign.Center,
                    )
                    Text(
                        current.body,
                        style = MaterialTheme.typography.bodyMedium,
                        color = palette.onSurfaceMuted,
                        textAlign = TextAlign.Center,
                    )
                    Spacer(Modifier.height(10.dp))
                    Text(
                        current.tag,
                        style = MaterialTheme.typography.labelMedium,
                        color = palette.onSurface,
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .background(Color.White.copy(alpha = 0.55f), CircleShape)
                            .padding(horizontal = 14.dp, vertical = 6.dp),
                    )
                }
            }
            if (page == total - 1) {
                item {
                    OnboardingReliability(
                        onNotifications = {
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                notificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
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
                        onExactAlarms = {
                            runCatching { context.startActivity(container.scheduler.exactAlarmSettingsIntent()) }
                        },
                        onBattery = {
                            runCatching { context.startActivity(Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)) }
                        },
                        onFullScreen = {
                            runCatching { context.startActivity(container.scheduler.fullScreenIntentSettings()) }
                        },
                        onTest = {
                            player.play(context, BuiltInSounds.DEFAULT_ALARM, 0.7f, 5)
                            testPlayed = true
                        },
                        testPlayed = testPlayed,
                        notificationsGranted = Notifications.canPost(context),
                        exactGranted = container.scheduler.canScheduleExact(),
                    )
                }
            }
            item {
                PillButton(
                    text = if (page == total - 1) "Start using Mornie" else "Continue",
                    onClick = {
                        if (page == total - 1) {
                            onFinished()
                        } else {
                            page++
                        }
                    },
                )
            }
            item {
                Row(horizontalArrangement = Arrangement.Center, modifier = Modifier.fillMaxWidth()) {
                    if (page > 0) {
                        TextButton(onClick = { page-- }) {
                            Text("Back", color = palette.onSurfaceMuted)
                        }
                    }
                }
            }
            item {
                Text(
                    "Exact alarm access and notification permission are strongly recommended. You can change them later in Settings. Android may still delay alarms under aggressive battery management, and a force-stop by the user stops all scheduled work until the app is opened again.",
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.onSurfaceMuted,
                    textAlign = TextAlign.Center,
                )
            }
        }
    }
}

private data class OnboardPage(
    val title: String,
    val body: String,
    val tag: String,
    val background: Color,
    val mood: com.mornie.alarm.ui.components.MascotMood,
)

@Composable
private fun OnboardingReliability(
    onNotifications: () -> Unit,
    onExactAlarms: () -> Unit,
    onBattery: () -> Unit,
    onFullScreen: () -> Unit,
    onTest: () -> Unit,
    testPlayed: Boolean,
    notificationsGranted: Boolean,
    exactGranted: Boolean,
) {
    val palette = LocalMorniePalette.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(palette.surface, RoundedCornerShape(24.dp))
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Text("Make sure Mornie can reach you", style = MaterialTheme.typography.titleMedium, color = palette.onSurface)
        PermissionLine("Alarms & reminders", exactGranted, "Set up" to onExactAlarms)
        PermissionLine("Notifications", notificationsGranted, "Set up" to onNotifications)
        PermissionLine("Battery optimization", null, "Review" to onBattery)
        PermissionLine("Full-screen alarms", null, "Review" to onFullScreen)
        Spacer(Modifier.height(6.dp))
        PillButton(
            text = if (testPlayed) "Play test alarm again" else "Play test alarm",
            style = PillStyle.Ghost,
            onClick = onTest,
        )
        Text(
            if (testPlayed) "You should hear Mornie's chime now. Change the sound later in alarm settings." else "A five-second sound to confirm audio reaches you now.",
            style = MaterialTheme.typography.bodySmall,
            color = palette.onSurfaceMuted,
        )
    }
}

@Composable
private fun PermissionLine(label: String, granted: Boolean?, action: Pair<String, () -> Unit>) {
    val palette = LocalMorniePalette.current
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = palette.onSurface, modifier = Modifier.weight(1f))
        Text(
            when (granted) {
                true -> "Granted"
                false -> "Not granted"
                null -> "Optional"
            },
            style = MaterialTheme.typography.labelSmall,
            color = palette.onSurfaceMuted,
        )
        TextButton(onClick = action.second) {
            Text(action.first, color = palette.onSurface)
        }
    }
}
