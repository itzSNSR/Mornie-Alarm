package com.mornie.alarm.ui.screens.setup

import android.Manifest
import android.content.Intent
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.mornie.alarm.core.AlarmPermissions
import com.mornie.alarm.core.AlarmReadiness
import com.mornie.alarm.core.Notifications
import com.mornie.alarm.ui.components.MornieCard
import com.mornie.alarm.ui.components.MornieMascot
import com.mornie.alarm.ui.components.MornieScaffold
import com.mornie.alarm.ui.components.MascotMood
import com.mornie.alarm.ui.components.PillButton
import com.mornie.alarm.ui.components.PillStyle
import com.mornie.alarm.ui.components.ProgressPill
import com.mornie.alarm.ui.components.Wordmark
import com.mornie.alarm.ui.theme.LocalMorniePalette
import com.mornie.alarm.ui.theme.MornieSpacing

/**
 * Mandatory reliability gate. The Continue button stays disabled until all
 * applicable checks pass. Optional camera, activity or accessibility access is
 * never requested here.
 */
@Composable
fun AlarmSetupScreen(
    onContinue: () -> Unit,
) {
    val context = LocalContext.current
    val palette = LocalMorniePalette.current
    var refresh by remember { mutableIntStateOf(0) }
    var oemExpanded by remember { mutableStateOf(false) }
    val readiness = remember(refresh) { AlarmPermissions.evaluate(context) }
    val progress by animateFloatAsState(
        targetValue = if (readiness.totalCount == 0) 1f else readiness.grantedCount.toFloat() / readiness.totalCount,
        animationSpec = spring(dampingRatio = 0.7f, stiffness = 220f),
        label = "setupProgress",
    )

    LifecycleResumeEffect(Unit) {
        refresh++
        onPauseOrDispose { }
    }

    val notificationLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { refresh++ }

    fun open(intent: Intent) {
        runCatching { context.startActivity(intent) }
        refresh++
    }

    fun allow(id: String) {
        when (id) {
            AlarmPermissions.NOTIFICATIONS -> {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                    !AlarmPermissions.notificationsPermissionGranted(context)
                ) {
                    notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                } else {
                    open(AlarmPermissions.notificationSettingsIntent(context))
                }
            }
            AlarmPermissions.EXACT -> open(AlarmPermissions.exactAlarmSettingsIntent(context))
            AlarmPermissions.BATTERY -> {
                open(AlarmPermissions.batterySettingsIntent(context))
            }
            AlarmPermissions.FULL_SCREEN -> open(AlarmPermissions.fullScreenSettingsIntent(context))
            AlarmPermissions.OVERLAY -> open(AlarmPermissions.overlaySettingsIntent(context))
        }
    }

    MornieScaffold { padding ->
        Box(Modifier.fillMaxSize()) {
            LazyColumn(
                contentPadding = PaddingValues(
                    start = MornieSpacing.screen,
                    end = MornieSpacing.screen,
                    top = padding.calculateTopPadding() + 12.dp,
                    bottom = 150.dp,
                ),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                item {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Wordmark(modifier = Modifier.weight(1f))
                        Text(
                            "SETUP",
                            style = MaterialTheme.typography.labelMedium,
                            color = palette.onSurfaceMuted,
                        )
                    }
                }
                item {
                    MornieCard(
                        color = if (palette.isDark) palette.surface else palette.backgroundAlt,
                        elevation = 2.dp,
                        contentPadding = PaddingValues(20.dp),
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            MornieMascot(
                                mood = MascotMood.FOCUS,
                                modifier = Modifier.size(96.dp),
                            )
                            Spacer(Modifier.width(14.dp))
                            Column(Modifier.weight(1f)) {
                                Text(
                                    "Let Mornie reach you",
                                    style = MaterialTheme.typography.headlineSmall,
                                    color = palette.onSurface,
                                )
                                Text(
                                    "These five settings keep your alarm reliable when the screen is off or another app is open.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = palette.onSurfaceMuted,
                                )
                            }
                        }
                        Spacer(Modifier.height(14.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            ProgressPill(progress = progress, modifier = Modifier.weight(1f))
                            Spacer(Modifier.width(10.dp))
                            Text(
                                "${readiness.grantedCount} of ${readiness.totalCount}",
                                style = MaterialTheme.typography.labelLarge,
                                color = palette.onSurface,
                            )
                        }
                    }
                }
                items(5) { index ->
                    val id = listOf(
                        AlarmPermissions.BATTERY,
                        AlarmPermissions.EXACT,
                        AlarmPermissions.NOTIFICATIONS,
                        AlarmPermissions.FULL_SCREEN,
                        AlarmPermissions.OVERLAY,
                    )[index]
                    val item = readiness.item(id) ?: return@items
                    PermissionCard(
                        icon = iconFor(id),
                        title = item.title,
                        description = item.description,
                        granted = item.granted,
                        applicable = item.applicable,
                        actionLabel = item.actionLabel,
                        onAllow = { allow(id) },
                    )
                }
                item {
                    MornieCard(
                        onClick = { oemExpanded = !oemExpanded },
                        elevation = 1.dp,
                        contentPadding = PaddingValues(16.dp),
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                Icons.Rounded.PhoneAndroid,
                                contentDescription = null,
                                tint = palette.onSurfaceMuted,
                                modifier = Modifier.size(20.dp),
                            )
                            Spacer(Modifier.width(10.dp))
                            Column(Modifier.weight(1f)) {
                                Text(
                                    "Phone-specific background settings",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = palette.onSurface,
                                )
                                Text(
                                    "Vivo, Oppo, Realme, Xiaomi, Samsung, OnePlus",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = palette.onSurfaceMuted,
                                )
                            }
                            Icon(
                                if (oemExpanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                                contentDescription = null,
                                tint = palette.onSurfaceMuted,
                            )
                        }
                        AnimatedVisibility(visible = oemExpanded) {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Spacer(Modifier.height(6.dp))
                                OemHint("Vivo / iQOO", "Settings → Battery → Background power consumption management → Mornie → allow. Also enable Auto-start and lock Mornie in recent apps.")
                                OemHint("Oppo / Realme", "Settings → Battery → App battery management → Mornie → allow background activity. Enable Auto-start where offered.")
                                OemHint("Xiaomi / Redmi", "Settings → Apps → Mornie → Battery saver → No restrictions. Enable Autostart.")
                                OemHint("Samsung", "Settings → Battery → Background usage limits → never sleeping apps → add Mornie.")
                                OemHint("OnePlus", "Settings → Battery → Battery optimisation → Mornie → Don't optimise.")
                                Text(
                                    "Android does not expose these manufacturer switches to apps, so Mornie cannot read or confirm them. Open the settings and check them yourself.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = palette.onSurfaceMuted,
                                )
                            }
                        }
                    }
                }
                item {
                    Text(
                        "Camera, physical activity and accessibility stay optional. Mornie asks for them only when you start a mission or Focus blocking that needs them.",
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.onSurfaceMuted,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp),
                    )
                }
            }

            Column(
                modifier = Modifier.align(Alignment.BottomCenter).fillMaxWidth(),
            ) {
                MornieCard(
                    color = palette.surface,
                    elevation = 12.dp,
                    shape = androidx.compose.foundation.shape.RoundedCornerShape(topStart = 26.dp, topEnd = 26.dp),
                    contentPadding = PaddingValues(horizontal = 20.dp, vertical = 14.dp),
                ) {
                    PillButton(
                        text = if (readiness.ready) "Continue to Mornie" else "Allow all ${readiness.totalCount} to continue",
                        enabled = readiness.ready,
                        onClick = onContinue,
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        if (readiness.ready) {
                            "Everything is ready. You can review these settings again in Settings → Permissions."
                        } else {
                            "${readiness.totalCount - readiness.grantedCount} required setting${if (readiness.totalCount - readiness.grantedCount == 1) "" else "s"} left. Mornie does not offer a skip here, because a missed alarm is worse."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.onSurfaceMuted,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        }
    }
}

@Composable
private fun PermissionCard(
    icon: ImageVector,
    title: String,
    description: String,
    granted: Boolean,
    applicable: Boolean,
    actionLabel: String,
    onAllow: () -> Unit,
) {
    val palette = LocalMorniePalette.current
    MornieCard(
        elevation = if (granted) 1.dp else 3.dp,
        color = if (granted) palette.surface else palette.surface,
        contentPadding = PaddingValues(16.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(
                        when {
                            !applicable -> palette.surfaceAlt
                            granted -> palette.mint
                            else -> palette.accent.copy(alpha = 0.24f)
                        },
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    icon,
                    contentDescription = null,
                    tint = if (granted) Color(0xFF1F3D2B) else palette.onSurface,
                    modifier = Modifier.size(21.dp),
                )
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleMedium, color = palette.onSurface)
                Text(description, style = MaterialTheme.typography.bodySmall, color = palette.onSurfaceMuted)
            }
            Spacer(Modifier.width(8.dp))
            if (!applicable) {
                Text(
                    "Not needed",
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.onSurfaceMuted,
                )
            } else if (granted) {
                Icon(
                    Icons.Rounded.CheckCircle,
                    contentDescription = "Allowed",
                    tint = palette.success,
                )
            } else {
                Box(
                    modifier = Modifier
                        .clip(androidx.compose.foundation.shape.RoundedCornerShape(50))
                        .background(palette.accent)
                        .clickable(onClick = onAllow)
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                ) {
                    Text(
                        actionLabel,
                        style = MaterialTheme.typography.labelLarge,
                        color = palette.onAccent,
                    )
                }
            }
        }
        if (!applicable) {
            Text(
                "Your Android version does not use this switch, so it is skipped.",
                style = MaterialTheme.typography.bodySmall,
                color = palette.onSurfaceMuted,
                modifier = Modifier.padding(top = 6.dp),
            )
        }
    }
}

@Composable
private fun OemHint(name: String, text: String) {
    val palette = LocalMorniePalette.current
    Column {
        Text(name, style = MaterialTheme.typography.labelLarge, color = palette.onSurface)
        Text(text, style = MaterialTheme.typography.bodySmall, color = palette.onSurfaceMuted)
    }
}

private fun iconFor(id: String): ImageVector = when (id) {
    AlarmPermissions.BATTERY -> Icons.Rounded.BatteryChargingFull
    AlarmPermissions.EXACT -> Icons.Rounded.Schedule
    AlarmPermissions.NOTIFICATIONS -> Icons.Rounded.NotificationsActive
    AlarmPermissions.FULL_SCREEN -> Icons.Rounded.Alarm
    AlarmPermissions.OVERLAY -> Icons.Rounded.Layers
    else -> Icons.Rounded.RadioButtonUnchecked
}
