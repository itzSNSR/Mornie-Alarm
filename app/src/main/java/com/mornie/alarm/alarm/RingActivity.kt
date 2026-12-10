package com.mornie.alarm.alarm

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.text.format.DateFormat
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.core.view.WindowCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.mornie.alarm.MornieApp
import com.mornie.alarm.alarm.missions.MissionGate
import com.mornie.alarm.data.AlarmKind
import com.mornie.alarm.ui.components.MascotKind
import com.mornie.alarm.ui.components.MascotMood
import com.mornie.alarm.ui.components.MornieMascot
import com.mornie.alarm.ui.components.PillButton
import com.mornie.alarm.ui.components.PillStyle
import com.mornie.alarm.ui.theme.LocalMorniePalette
import com.mornie.alarm.ui.theme.MornieTheme
import com.mornie.alarm.ui.util.LocalBitmapImage
import com.mornie.alarm.ui.wallpaper.WallpaperCatalog
import com.mornie.alarm.ui.wallpaper.WallpaperStore
import kotlinx.coroutines.delay
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

/**
 * Full-screen ringing experience. It renders [RingSession] and never owns the alarm:
 * audio, vibration and scheduling live in [RingService]. If the UI crashes or is
 * recreated, the service keeps ringing and the system notification remains available.
 */
class RingActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        WindowCompat.setDecorFitsSystemWindows(window, false)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            setShowWhenLocked(true)
            setTurnScreenOn(true)
        } else {
            @Suppress("DEPRECATION")
            window.addFlags(
                WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or
                    WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON,
            )
        }
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        val alarmId = intent.getLongExtra(EXTRA_ALARM_ID, -1L)
        setContent {
            MornieTheme(mode = com.mornie.alarm.ui.theme.ThemeMode.SYSTEM) {
                RingScreen(alarmId = alarmId, onFinished = { finish() })
            }
        }
        if (RingSession.state.value == null && alarmId > 0) {
            // Recover the session if the process was recreated after the alarm started.
            runCatching {
                startService(
                    Intent(this, RingService::class.java).apply {
                        action = RingService.ACTION_RESTORE_RING
                        putExtra(RingService.EXTRA_ALARM_ID, alarmId)
                    },
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
    }

    companion object {
        const val EXTRA_ALARM_ID = "alarm_id"

        fun intent(context: Context, alarmId: Long): Intent =
            Intent(context, RingActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                putExtra(EXTRA_ALARM_ID, alarmId)
            }
    }
}

@Composable
private fun RingScreen(alarmId: Long, onFinished: () -> Unit) {
    val context = LocalContext.current
    val container = (context.applicationContext as MornieApp).container
    val palette = LocalMorniePalette.current
    val state by RingSession.state.collectAsStateWithLifecycle()
    var now by remember { mutableStateOf(java.time.LocalTime.now()) }
    var showEmergency by remember { mutableStateOf(false) }
    var missionActive by remember { mutableStateOf(false) }
    var missionIndex by remember { mutableStateOf(0) }

    LaunchedEffect(Unit) {
        while (true) {
            now = java.time.LocalTime.now()
            delay(1000)
        }
    }

    val is24 = DateFormat.is24HourFormat(context)
    val clock = if (is24) now.format(DateTimeFormatter.ofPattern("HH:mm")) else now.format(DateTimeFormatter.ofPattern("h:mm"))
    val period = if (is24) "" else now.format(DateTimeFormatter.ofPattern("a", Locale.getDefault()))
    val date = LocalDate.now().format(DateTimeFormatter.ofPattern("EEEE, d MMMM"))

    val current = state
    if (current == null) {
        RingFallback(alarmId = alarmId, onFinished = onFinished)
        return
    }

    BackHandler {
        // Ringing screens must not disappear because of a stray back gesture.
    }

    if (missionActive) {
        Box(Modifier.fillMaxSize().background(palette.background)) {
            MissionGate(
                missions = current.missions,
                container = container,
                is24Hour = is24,
                onAllComplete = {
                    control(context, RingService.ACTION_MISSION_COMPLETE, current.alarmId, current.scheduledAt)
                    onFinished()
                },
                onEmergency = { showEmergency = true },
                title = current.label,
            )
        }
        if (showEmergency) {
            EmergencyDialog(
                onDismiss = { showEmergency = false },
                onConfirm = {
                    control(context, RingService.ACTION_EMERGENCY, current.alarmId, current.scheduledAt)
                    showEmergency = false
                    onFinished()
                },
            )
        }
        return
    }

    Box(Modifier.fillMaxSize()) {
        RingWallpaper(current.wallpaperRef, current.wallpaperDim)
        Column(Modifier.fillMaxSize()) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .verticalScroll(rememberScrollState()),
                contentAlignment = Alignment.Center,
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 22.dp)
                        .padding(vertical = 24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
            Text(
                date.uppercase(Locale.getDefault()),
                style = MaterialTheme.typography.labelMedium,
                color = Color.White.copy(alpha = 0.78f),
            )
            Spacer(Modifier.height(6.dp))
            Row(verticalAlignment = Alignment.Bottom) {
                Text(
                    clock,
                    style = MaterialTheme.typography.displayLarge.copy(
                        fontWeight = FontWeight.Bold,
                        fontSize = 94.sp,
                        lineHeight = 100.sp,
                    ),
                    color = Color.White,
                )
                if (period.isNotBlank()) {
                    Text(
                        period,
                        style = MaterialTheme.typography.titleLarge,
                        color = Color.White.copy(alpha = 0.85f),
                        modifier = Modifier.padding(bottom = 16.dp, start = 6.dp),
                    )
                }
            }
            Text(
                current.label.ifBlank { if (current.kind == AlarmKind.TASK) "Task alarm" else "Alarm" },
                style = MaterialTheme.typography.headlineSmall,
                color = Color.White.copy(alpha = 0.94f),
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(10.dp))
            MornieMascot(
                mood = if (current.kind == AlarmKind.TASK) MascotMood.ALARM else MascotMood.HAPPY,
                kind = if (palette.isDark) MascotKind.MOON else MascotKind.SUN,
                modifier = Modifier.size(170.dp),
            )
            if (current.motivationalText.isNotBlank()) {
                Text(
                    current.motivationalText,
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color.White.copy(alpha = 0.85f),
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(horizontal = 12.dp),
                )
            }
                }
            }
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.verticalGradient(
                            listOf(Color.Transparent, Color.Black.copy(alpha = 0.30f)),
                        ),
                    )
                    .navigationBarsPadding()
                    .padding(horizontal = 22.dp, vertical = 16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                if (current.usedFallbackSound) {
                    Text(
                        "Your chosen sound could not be played · Mornie's built-in chime is ringing",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White.copy(alpha = 0.8f),
                        textAlign = TextAlign.Center,
                    )
                    Spacer(Modifier.height(8.dp))
                }
                if (current.kind == AlarmKind.TASK) {
                    Text(
                        "${current.missions.size} wake-up mission${if (current.missions.size == 1) "" else "s"} ahead",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.85f),
                    )
                    Spacer(Modifier.height(8.dp))
                    PillButton(
                        text = "Start wake-up missions",
                        style = PillStyle.Primary,
                        onClick = { missionActive = true },
                    )
                } else {
                    PillButton(text = "Dismiss", onClick = {
                        control(context, RingService.ACTION_DISMISS, current.alarmId, current.scheduledAt)
                        onFinished()
                    })
                }
                if (current.snoozeMinutes > 0 && current.snoozesUsed < current.maxSnoozes) {
                    Spacer(Modifier.height(10.dp))
                    PillButton(
                        text = "Snooze ${current.snoozeMinutes} min · ${current.maxSnoozes - current.snoozesUsed} left",
                        style = PillStyle.Ghost,
                        onClick = {
                            control(context, RingService.ACTION_SNOOZE, current.alarmId, current.scheduledAt)
                            onFinished()
                        },
                    )
                }
                Spacer(Modifier.height(10.dp))
                TextButton(onClick = { showEmergency = true }) {
                    Text(
                        "Emergency dismissal",
                        style = MaterialTheme.typography.labelMedium,
                        color = Color.White.copy(alpha = 0.75f),
                    )
                }
            }
        }
    }

    if (showEmergency) {
        EmergencyDialog(
            onDismiss = { showEmergency = false },
            onConfirm = {
                control(context, RingService.ACTION_EMERGENCY, current.alarmId, current.scheduledAt)
                showEmergency = false
                onFinished()
            },
        )
    }
}

@Composable
private fun RingWallpaper(ref: String?, dim: Float) {
    val builtIn = WallpaperCatalog.byRef(ref)
    Box(Modifier.fillMaxSize()) {
        if (ref != null && ref.startsWith("/")) {
            LocalBitmapImage(
                path = ref,
                contentDescription = null,
                modifier = Modifier.fillMaxSize(),
                maxDimension = 1440,
            )
            Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.25f)))
        } else {
            val top = builtIn?.top ?: com.mornie.alarm.ui.theme.Sunshine
            val bottom = builtIn?.bottom ?: com.mornie.alarm.ui.theme.Peach
            Box(
                Modifier
                    .fillMaxSize()
                    .background(Brush.verticalGradient(listOf(top, bottom))),
            )
        }
        Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = (0.25f + dim * 0.50f).coerceIn(0f, 0.8f))))
    }
}

@Composable
private fun RingFallback(alarmId: Long, onFinished: () -> Unit) {
    val context = LocalContext.current
    val palette = LocalMorniePalette.current
    Column(
        modifier = Modifier.fillMaxSize().background(palette.background).padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        MornieMascot(mood = MascotMood.ALARM, modifier = Modifier.size(150.dp))
        Text("Your alarm is ringing", style = MaterialTheme.typography.headlineMedium, color = palette.onSurface, textAlign = TextAlign.Center)
        Text(
            "The ringing screen could not load its details, but the alarm service is still running. Use the controls below or the notification.",
            style = MaterialTheme.typography.bodyMedium,
            color = palette.onSurfaceMuted,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(20.dp))
        PillButton(text = "Stop alarm", style = PillStyle.Danger, onClick = {
            control(context, RingService.ACTION_DISMISS, alarmId, 0L)
            onFinished()
        })
        Spacer(Modifier.height(10.dp))
        PillButton(text = "Return to Mornie", style = PillStyle.Ghost, onClick = onFinished)
    }
}

@Composable
private fun EmergencyDialog(onDismiss: () -> Unit, onConfirm: () -> Unit) {
    val palette = LocalMorniePalette.current
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = palette.surface,
        title = { Text("End this alarm?") },
        text = {
            Text(
                "Emergency dismissal stops the alarm without completing its missions. Use it if you feel unwell, need to reach your phone quickly, or an accessibility need makes the mission impossible. The alarm will not ring again for this occurrence.",
            )
        },
        confirmButton = {
            TextButton(onClick = onConfirm) { Text("End alarm", color = palette.danger) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Keep ringing", color = palette.onSurfaceMuted) } },
    )
}

private fun control(context: Context, action: String, alarmId: Long, scheduledAt: Long) {
    val intent = Intent(context, RingService::class.java).apply {
        this.action = action
        putExtra(RingService.EXTRA_ALARM_ID, alarmId)
        putExtra(RingService.EXTRA_SCHEDULED_AT, scheduledAt)
    }
    runCatching { context.startService(intent) }
}
