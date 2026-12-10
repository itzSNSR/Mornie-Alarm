package com.mornie.alarm.ui.screens

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.view.View
import android.content.Intent
import android.provider.Settings
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CenterFocusStrong
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.mornie.alarm.core.LocalAppContainer
import com.mornie.alarm.core.TimeUtils
import com.mornie.alarm.data.FocusProfileEntity
import com.mornie.alarm.focus.FocusService
import com.mornie.alarm.focus.FocusSessionState
import com.mornie.alarm.focus.FocusSessionStore
import com.mornie.alarm.focus.SessionKind
import com.mornie.alarm.focus.SessionState
import com.mornie.alarm.ui.components.Chip
import com.mornie.alarm.ui.components.MornieCard
import com.mornie.alarm.ui.components.MornieMascot
import com.mornie.alarm.ui.components.MornieScaffold
import com.mornie.alarm.ui.components.MornieSwitch
import com.mornie.alarm.ui.components.PillButton
import com.mornie.alarm.ui.components.PillStyle
import com.mornie.alarm.ui.components.SectionHeader
import com.mornie.alarm.ui.components.SettingRow
import com.mornie.alarm.ui.components.Wordmark
import com.mornie.alarm.ui.nav.Routes
import com.mornie.alarm.ui.theme.Lavender
import com.mornie.alarm.ui.theme.LocalMorniePalette
import com.mornie.alarm.ui.theme.Mint
import com.mornie.alarm.ui.theme.Peach
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun FocusScreen(onNavigate: (String) -> Unit) {
    val container = LocalAppContainer.current
    val context = LocalContext.current
    val palette = LocalMorniePalette.current
    val scope = rememberCoroutineScope()
    val store = remember { FocusSessionStore(context) }
    var session by remember { mutableStateOf(store.load()) }
    var remaining by remember { mutableStateOf(store.remainingMs(session)) }
    var duration by remember { mutableIntStateOf(30) }
    var breakMinutes by remember { mutableIntStateOf(5) }
    var allowBreaks by remember { mutableStateOf(true) }
    var blockApps by remember { mutableStateOf(false) }
    var selectedProfileId by remember { mutableStateOf<Long?>(null) }
    val profiles by container.db.focusDao().observeProfiles().collectAsStateWithLifecycle(emptyList())
    val sessions by container.db.focusDao().observeSessions().collectAsStateWithLifecycle(emptyList())
    var accessibilityEnabled by remember { mutableStateOf(isAccessibilityEnabled(context)) }
    val selectedProfile = profiles.firstOrNull { it.id == selectedProfileId }

    LaunchedEffect(Unit) {
        while (true) {
            session = store.load()
            remaining = store.remainingMs(session)
            accessibilityEnabled = isAccessibilityEnabled(context)
            delay(1000)
        }
    }

    MornieScaffold { padding ->
        LazyColumn(
            contentPadding = PaddingValues(
                start = 20.dp,
                end = 20.dp,
                top = padding.calculateTopPadding() + 12.dp,
                bottom = 130.dp,
            ),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item { Wordmark() }
            item {
                Text("Focus mode", style = MaterialTheme.typography.headlineLarge, color = palette.onSurface)
                Text("Make space for what matters.", style = MaterialTheme.typography.bodyMedium, color = palette.onSurfaceMuted)
            }
            if (session.active) {
                item {
                    ActiveFocusCard(
                        session = session,
                        remaining = remaining,
                        onPause = {
                            startFocusService(context, action = FocusService.ACTION_PAUSE)
                        },
                        onResume = {
                            startFocusService(context, action = FocusService.ACTION_RESUME)
                        },
                        onBreak = { startFocusService(context, action = FocusService.ACTION_BREAK) },
                        onEnd = { startFocusService(context, action = FocusService.ACTION_END) },
                    )
                }
                item {
                    Text(
                        "Emergency exit is always available from the notification or this button. Mornie never prevents you from using your phone.",
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.onSurfaceMuted,
                    )
                }
            } else {
                item {
                    MornieCard(contentPadding = PaddingValues(18.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text("Start a focus session", style = MaterialTheme.typography.titleMedium, color = palette.onSurface)
                                Text("The timer works without any special permission.", style = MaterialTheme.typography.bodySmall, color = palette.onSurfaceMuted)
                            }
                            MornieMascot(
                                mood = com.mornie.alarm.ui.components.MascotMood.FOCUS,
                                modifier = Modifier.size(68.dp),
                            )
                        }
                        Text("Duration · $duration min", style = MaterialTheme.typography.bodyLarge, color = palette.onSurface)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf(15, 25, 30, 45, 60, 90).forEach { minutes ->
                                Chip("$minutes", selected = duration == minutes, onClick = { duration = minutes })
                            }
                        }
                        SettingRow(
                            title = "Allow a break",
                            subtitle = "Take ${breakMinutes} minutes, then return",
                            trailing = { MornieSwitch(allowBreaks, { allowBreaks = it }) },
                        )
                        if (allowBreaks) {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                listOf(3, 5, 10, 15).forEach { minutes ->
                                    Chip("$minutes min", selected = breakMinutes == minutes, onClick = { breakMinutes = minutes })
                                }
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Chip("Timer only", selected = selectedProfileId == null, onClick = {
                                selectedProfileId = null
                                blockApps = false
                            })
                            profiles.take(3).forEach { profile ->
                                Chip(profile.name, selected = selectedProfileId == profile.id, onClick = {
                                    selectedProfileId = profile.id
                                    blockApps = profile.blockApps && profile.blockedPackages.isNotBlank()
                                    duration = profile.durationMinutes
                                    allowBreaks = profile.allowBreaks
                                    breakMinutes = profile.breakMinutes
                                })
                            }
                        }
                        val blockedCount = selectedProfile
                            ?.blockedPackages
                            ?.split('\n')
                            ?.count { it.isNotBlank() }
                            ?: 0
                        SettingRow(
                            title = "Block distracting apps",
                            subtitle = when {
                                selectedProfile == null -> "Choose a profile with selected apps first"
                                blockedCount == 0 -> "This profile has no selected apps"
                                !accessibilityEnabled -> "$blockedCount apps ready · turn on Accessibility"
                                else -> "$blockedCount apps will pause during focus"
                            },
                            icon = Icons.Rounded.Security,
                            trailing = {
                                MornieSwitch(
                                    checked = blockApps,
                                    onCheckedChange = { blockApps = it },
                                    enabled = selectedProfile != null && blockedCount > 0,
                                )
                            },
                        )
                        if (blockApps && !accessibilityEnabled) {
                            Text(
                                "The focus timer still works. App blocking needs Accessibility access, which you can turn on or off at any time.",
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.onSurfaceMuted,
                            )
                            PillButton(
                                text = "Open Accessibility settings",
                                style = PillStyle.Ghost,
                                onClick = { runCatching { context.startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)) } },
                            )
                        }
                        Spacer(Modifier.height(6.dp))
                        PillButton(
                            text = "Start focus",
                            leading = Icons.Rounded.PlayArrow,
                            onClick = {
                                val intent = FocusService.intent(context).apply {
                                    action = FocusService.ACTION_START
                                    putExtra(FocusService.EXTRA_KIND, SessionKind.FOCUS.name)
                                    putExtra(FocusService.EXTRA_FOCUS_MINUTES, duration)
                                    putExtra(FocusService.EXTRA_ALLOW_BREAKS, allowBreaks)
                                    putExtra(FocusService.EXTRA_BREAK_MINUTES, breakMinutes)
                                    putExtra(FocusService.EXTRA_PROFILE_ID, selectedProfile?.id ?: -1L)
                                    putExtra(FocusService.EXTRA_PROFILE_NAME, selectedProfile?.name ?: "")
                                    putExtra(
                                        FocusService.EXTRA_BLOCKED,
                                        ArrayList(
                                            if (blockApps && accessibilityEnabled && blockedCount > 0) {
                                                selectedProfile?.blockedPackages
                                                    ?.split('\n')
                                                    ?.filter { it.isNotBlank() }
                                                    ?: emptyList()
                                            } else {
                                                emptyList()
                                            },
                                        ),
                                    )
                                }
                                ContextCompat.startForegroundService(context, intent)
                            },
                        )
                    }
                }
            }
            item {
                SectionHeader(
                    title = "Your focus profiles",
                    actionLabel = "New",
                    onAction = { onNavigate(Routes.focusProfile(null)) },
                )
            }
            if (profiles.isEmpty()) {
                item {
                    Text(
                        "Create a profile to remember a duration, a break length and the apps you want to pause.",
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.onSurfaceMuted,
                    )
                }
            } else {
                items(profiles, key = { it.id }) { profile ->
                    ProfileCard(profile = profile, onEdit = { onNavigate(Routes.focusProfile(profile.id)) })
                }
            }
            if (sessions.isNotEmpty()) {
                item { SectionHeader(title = "Focus history") }
                items(sessions.take(5), key = { it.id }) { entry ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(androidx.compose.foundation.shape.RoundedCornerShape(18.dp))
                            .background(palette.surface)
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(
                                entry.profileName.ifBlank { "Focus session" },
                                style = MaterialTheme.typography.titleSmall,
                                color = palette.onSurface,
                            )
                            Text(
                                "${TimeUtils.formatDate(TimeUtils.dateOf(entry.startedAt))} · ${entry.plannedMinutes} min",
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.onSurfaceMuted,
                            )
                        }
                        Text(
                            if (entry.completed) "Completed" else "Ended early",
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.onSurfaceMuted,
                        )
                    }
                }
            }
            item {
                PillButton(
                    text = "Pomodoro",
                    style = PillStyle.Lavender,
                    leading = Icons.Rounded.CenterFocusStrong,
                    onClick = { onNavigate(Routes.POMODORO) },
                )
            }
            item { Spacer(Modifier.height(16.dp)) }
        }
    }

    if (session.active) {
        ImmersiveFocusSession(
            session = session,
            remaining = remaining,
            onPause = { startFocusService(context, FocusService.ACTION_PAUSE) },
            onResume = { startFocusService(context, FocusService.ACTION_RESUME) },
            onBreak = { startFocusService(context, FocusService.ACTION_BREAK) },
            onEnd = { startFocusService(context, FocusService.ACTION_END) },
        )
    }
}

private data class FocusQuote(val text: String, val author: String)

/** A starter set of documented, public-domain or widely attributed quotes. */
private val focusQuotes = listOf(
    FocusQuote("You have power over your mind — not outside events. Realize this, and you will find strength.", "Marcus Aurelius"),
    FocusQuote("We suffer more often in imagination than in reality.", "Seneca"),
    FocusQuote("It is not events that disturb people, it is their judgements concerning them.", "Epictetus"),
    FocusQuote("Well done is better than well said.", "Benjamin Franklin"),
    FocusQuote("A journey of a thousand miles begins with a single step.", "Lao Tzu"),
    FocusQuote("Optimism is the faith that leads to achievement.", "Helen Keller"),
    FocusQuote("Where the mind is without fear and the head is held high.", "Rabindranath Tagore"),
    FocusQuote("It always seems impossible until it is done.", "Nelson Mandela"),
    FocusQuote("Arise, awake, and stop not till the goal is reached.", "Swami Vivekananda"),
    FocusQuote("Fall seven times, stand up eight.", "Japanese proverb"),
    FocusQuote("Little by little, one travels far.", "Spanish proverb"),
)

@Composable
private fun ImmersiveFocusSession(
    session: FocusSessionState,
    remaining: Long,
    onPause: () -> Unit,
    onResume: () -> Unit,
    onBreak: () -> Unit,
    onEnd: () -> Unit,
) {
    val view = LocalView.current
    val activity = remember(view.context) { view.context.findActivity() }
    val inBreak = session.state == SessionState.BREAK
    val paused = session.state == SessionState.PAUSED
    var quoteIndex by remember(session.startedAt) { mutableIntStateOf(0) }

    LaunchedEffect(session.startedAt) {
        while (true) {
            delay(120_000)
            quoteIndex = (quoteIndex + 1) % focusQuotes.size
        }
    }

    DisposableEffect(activity) {
        val window = activity?.window
        val controller = window?.let { WindowCompat.getInsetsController(it, view) }
        val previousUi = view.systemUiVisibility
        view.keepScreenOn = true
        @Suppress("DEPRECATION")
        fun applyImmersive() {
            view.systemUiVisibility = (
                View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY or
                    View.SYSTEM_UI_FLAG_FULLSCREEN or
                    View.SYSTEM_UI_FLAG_HIDE_NAVIGATION or
                    View.SYSTEM_UI_FLAG_LAYOUT_STABLE or
                    View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN or
                    View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
                )
            controller?.hide(WindowInsetsCompat.Type.systemBars())
            controller?.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        }
        applyImmersive()
        view.post { applyImmersive() }
        onDispose {
            view.keepScreenOn = false
            @Suppress("DEPRECATION")
            view.systemUiVisibility = previousUi
            controller?.show(WindowInsetsCompat.Type.systemBars())
        }
    }

    val totalMs = (if (inBreak) session.breakMinutes else session.focusMinutes)
        .coerceAtLeast(1) * 60_000L
    val progress = ((totalMs - remaining).toFloat() / totalMs).coerceIn(0f, 1f)

    Dialog(
        onDismissRequest = {},
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false,
            dismissOnBackPress = false,
            dismissOnClickOutside = false,
        ),
    ) {
        Box(Modifier.fillMaxSize().background(Color.Black)) {
            Column(
                modifier = Modifier
                    .align(Alignment.Center)
                    .fillMaxWidth()
                    .padding(horizontal = 28.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    if (inBreak) "BREAK" else "FOCUS",
                    style = MaterialTheme.typography.labelMedium.copy(letterSpacing = 3.sp),
                    color = Color.White.copy(alpha = 0.5f),
                )
                Spacer(Modifier.height(10.dp))
                Text(
                    TimeUtils.formatDuration(remaining),
                    style = MaterialTheme.typography.displayLarge.copy(
                        fontSize = 72.sp,
                        lineHeight = 76.sp,
                        fontWeight = FontWeight.ExtraBold,
                    ),
                    color = Color.White,
                )
                Spacer(Modifier.height(12.dp))
                Box(
                    modifier = Modifier
                        .width(150.dp)
                        .height(3.dp)
                        .background(Color.White.copy(alpha = 0.16f)),
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(progress)
                            .height(3.dp)
                            .background(Color.White.copy(alpha = 0.72f)),
                    )
                }
                Spacer(Modifier.height(34.dp))
                Crossfade(targetState = quoteIndex, animationSpec = tween(650), label = "focusQuote") { index ->
                    val quote = focusQuotes[index % focusQuotes.size]
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            "“${quote.text}”",
                            style = MaterialTheme.typography.headlineSmall.copy(lineHeight = 32.sp),
                            color = Color.White.copy(alpha = 0.92f),
                            textAlign = TextAlign.Center,
                        )
                        Spacer(Modifier.height(10.dp))
                        Text(
                            "— ${quote.author}",
                            style = MaterialTheme.typography.labelLarge,
                            color = Color.White.copy(alpha = 0.55f),
                        )
                    }
                }
            }

            Column(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 20.dp, vertical = 18.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    if (paused) "Paused · emergency exit is always available" else "End the session at any time",
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White.copy(alpha = 0.45f),
                )
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    if (paused) {
                        PillButton("Resume", onClick = onResume, modifier = Modifier.weight(1f))
                    } else {
                        PillButton("Pause", style = PillStyle.Ghost, onClick = onPause, modifier = Modifier.weight(1f))
                    }
                    if (session.allowBreaks && !inBreak) {
                        PillButton("Break", style = PillStyle.Mint, onClick = onBreak, modifier = Modifier.weight(1f))
                    }
                    PillButton("End", style = PillStyle.Peach, onClick = onEnd, modifier = Modifier.weight(1f))
                }
            }
        }
    }
}

private fun Context.findActivity(): Activity? {
    var current: Context = this
    while (current is ContextWrapper) {
        if (current is Activity) return current
        current = current.baseContext
    }
    return current as? Activity
}

@Composable
private fun ActiveFocusCard(
    session: FocusSessionState,
    remaining: Long,
    onPause: () -> Unit,
    onResume: () -> Unit,
    onBreak: () -> Unit,
    onEnd: () -> Unit,
) {
    val palette = LocalMorniePalette.current
    val inBreak = session.state == SessionState.BREAK
    MornieCard(
        color = if (inBreak) Mint.copy(alpha = 0.55f) else palette.surface,
        contentPadding = PaddingValues(20.dp),
    ) {
        Text(
            if (inBreak) "BREAK" else "FOCUS SESSION",
            style = MaterialTheme.typography.labelMedium,
            color = palette.onSurfaceMuted,
        )
        Text(
            TimeUtils.formatDuration(remaining),
            style = MaterialTheme.typography.displayMedium.copy(fontSize = 46.sp, fontWeight = FontWeight.ExtraBold),
            color = palette.onSurface,
        )
        Text(
            if (session.state == SessionState.PAUSED) "Paused" else if (inBreak) "Breathe. Then begin again." else session.message,
            style = MaterialTheme.typography.bodySmall,
            color = palette.onSurfaceMuted,
        )
        Spacer(Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            if (session.state == SessionState.PAUSED) {
                PillButton("Resume", onClick = onResume, modifier = Modifier.weight(1f))
            } else {
                PillButton("Pause", style = PillStyle.Ghost, onClick = onPause, modifier = Modifier.weight(1f))
            }
            if (session.allowBreaks && !inBreak) {
                PillButton("Break", style = PillStyle.Mint, onClick = onBreak, modifier = Modifier.weight(1f))
            } else {
                PillButton("End focus", style = PillStyle.Peach, onClick = onEnd, modifier = Modifier.weight(1f))
            }
        }
        Text(
            "Emergency exit: end the session at any time.",
            style = MaterialTheme.typography.labelSmall,
            color = palette.onSurfaceMuted,
        )
    }
}

@Composable
private fun ProfileCard(profile: FocusProfileEntity, onEdit: () -> Unit) {
    val palette = LocalMorniePalette.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(androidx.compose.foundation.shape.RoundedCornerShape(20.dp))
            .background(palette.surface)
            .clickable(onClick = onEdit)
            .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(profile.name, style = MaterialTheme.typography.titleSmall, color = palette.onSurface)
            Text(
                "${profile.durationMinutes} min" +
                    if (profile.blockApps) " · ${profile.blockedPackages.split('\n').count { it.isNotBlank() }} apps paused" else " · timer only",
                style = MaterialTheme.typography.bodySmall,
                color = palette.onSurfaceMuted,
            )
        }
        Icon(Icons.Rounded.Edit, contentDescription = "Edit profile", tint = palette.onSurfaceFaint, modifier = Modifier.size(18.dp))
    }
}

fun startFocusService(context: android.content.Context, action: String) {
    runCatching {
        ContextCompat.startForegroundService(
            context,
            FocusService.intent(context).apply { this.action = action },
        )
    }
}

fun isAccessibilityEnabled(context: android.content.Context): Boolean {
    val enabled = Settings.Secure.getString(
        context.contentResolver,
        Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES,
    ) ?: return false
    return enabled.contains(context.packageName, ignoreCase = true)
}
