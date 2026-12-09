package com.mornie.alarm.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.Checklist
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.ColorLens
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Widgets
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.mornie.alarm.ui.components.CardShape
import com.mornie.alarm.ui.components.MornieCard
import com.mornie.alarm.ui.components.MornieScaffold
import com.mornie.alarm.ui.components.ScreenTitle
import com.mornie.alarm.ui.components.Wordmark
import com.mornie.alarm.ui.nav.Routes
import com.mornie.alarm.ui.theme.LocalMorniePalette

private data class MoreItem(
    val title: String,
    val subtitle: String,
    val icon: ImageVector,
    val route: String,
)

@Composable
fun MoreScreen(
    onNavigate: (String) -> Unit,
    onBack: () -> Unit,
) {
    val palette = LocalMorniePalette.current
    val items = listOf(
        MoreItem("Habits & reminders", "Gentle nudges, optional sounds", Icons.Rounded.Checklist, Routes.HABITS),
        MoreItem("Bedtime", "Wind down and wake gently", Icons.Rounded.Bedtime, Routes.BEDTIME),
        MoreItem("Pomodoro", "Focus and break cycles", Icons.Rounded.Timer, Routes.POMODORO),
        MoreItem("Stopwatch", "Time a run, a task or a lap", Icons.Rounded.Timer, Routes.STOPWATCH),
        MoreItem("Morning motivation", "Your own reading ritual", Icons.Rounded.AutoStories, Routes.MOTIVATION),
        MoreItem("QR & barcode mission", "Register a physical code", Icons.Rounded.QrCode2, Routes.CODES),
        MoreItem("Music library", "Alarm sounds and downloads", Icons.Rounded.MusicNote, Routes.MEDIA),
        MoreItem("Widgets", "Add Mornie to your home screen", Icons.Rounded.Widgets, Routes.WIDGET_GUIDE),
        MoreItem("Appearance", "Themes, mascots and lighting", Icons.Rounded.ColorLens, Routes.APPEARANCE),
        MoreItem("Permissions & reliability", "Make sure alarms can reach you", Icons.Rounded.Shield, Routes.PERMISSIONS),
        MoreItem("Backup & restore", "Your data, in your hands", Icons.Rounded.CloudDownload, Routes.BACKUP),
        MoreItem("Settings", "Everything else", Icons.Rounded.Settings, Routes.SETTINGS),
        MoreItem("About Mornie", "Version, licences and privacy", Icons.Rounded.Info, Routes.ABOUT),
    )

    MornieScaffold { padding ->
        LazyColumn(
            contentPadding = PaddingValues(
                start = 20.dp,
                end = 20.dp,
                top = padding.calculateTopPadding() + 12.dp,
                bottom = 132.dp,
            ),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            item {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Wordmark()
                    Spacer(Modifier.weight(1f))
                }
            }
            item {
                ScreenTitle(
                    title = "More",
                    subtitle = "Everything Mornie can do — all of it free.",
                    onBack = onBack,
                )
            }
            items(items.size) { index ->
                val item = items[index]
                MoreCard(item = item, onClick = { onNavigate(item.route) })
            }
        }
    }
}

@Composable
private fun MoreCard(item: MoreItem, onClick: () -> Unit) {
    val palette = LocalMorniePalette.current
    MornieCard(
        modifier = Modifier.fillMaxWidth(),
        onClick = onClick,
        contentPadding = PaddingValues(14.dp),
        shape = RoundedCornerShape(22.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            androidx.compose.foundation.layout.Box(
                modifier = Modifier
                    .size(42.dp)
                    .background(palette.surfaceAlt, RoundedCornerShape(14.dp)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(item.icon, contentDescription = null, tint = palette.onSurfaceMuted, modifier = Modifier.size(22.dp))
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(item.title, style = MaterialTheme.typography.titleMedium, color = palette.onSurface)
                Text(item.subtitle, style = MaterialTheme.typography.bodySmall, color = palette.onSurfaceMuted)
            }
            Text("›", style = MaterialTheme.typography.headlineSmall, color = palette.onSurfaceFaint)
        }
    }
}
