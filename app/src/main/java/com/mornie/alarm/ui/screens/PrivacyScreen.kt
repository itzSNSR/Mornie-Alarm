package com.mornie.alarm.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.mornie.alarm.ui.components.MornieCard
import com.mornie.alarm.ui.components.MornieScaffold
import com.mornie.alarm.ui.components.ScreenTitle
import com.mornie.alarm.ui.theme.LocalMorniePalette

@Composable
fun PrivacyScreen(onBack: () -> Unit) {
    val palette = LocalMorniePalette.current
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
                    title = "Privacy",
                    subtitle = "Private by design, not by promise alone.",
                    onBack = onBack,
                )
            }
            item {
                MornieCard(contentPadding = PaddingValues(18.dp)) {
                    Section("What stays on your device")
                    Body("Alarms, habit reminders, completion history, world-clock cities, timers, focus profiles and sessions, Pomodoro history, bedtime settings, motivational messages, registered QR/barcode values, registered photos, app preferences and downloaded audio all live in Mornie's private app storage on this device.")
                    Body("Custom alarm wallpapers are copied into Mornie's private files directory. Camera mission frames are analysed in memory and are never recorded or uploaded.")
                }
            }
            item {
                MornieCard(contentPadding = PaddingValues(18.dp)) {
                    Section("When Mornie uses the network")
                    Body("Only when you choose to use a network feature: searching online wallpapers, downloading audio you selected, or checking for an app update. Mornie makes no background analytics requests, no ad requests and no telemetry.")
                    Body("Mornie has no user accounts, no login, no cloud sync and no advertising SDK.")
                }
            }
            item {
                MornieCard(contentPadding = PaddingValues(18.dp)) {
                    Section("Permissions")
                    Body("Notifications and exact alarms are used for alarms and reminders. Camera is used only while a camera mission, dance mission or wallpaper picker is open. Physical activity is used only by the step mission. Accessibility is optional and used only for Focus app blocking while a session is running.")
                    Body("Mornie requests permissions when the related feature is needed and explains why. Denying optional permissions never disables the alarm itself.")
                }
            }
            item {
                MornieCard(contentPadding = PaddingValues(18.dp)) {
                    Section("Your choices")
                    Body("You can export a local backup at any time, remove downloaded files, or delete the app to remove its private data. Backups are ordinary files you choose where to save; Mornie never uploads them.")
                    Body("Mornie does not sell, share or monetise personal information, and it does not include third-party tracking libraries.")
                }
            }
            item {
                Text(
                    "This policy describes the behaviour implemented in this build. If a future build adds an online integration, this screen and the project documentation must be updated with the exact data sent and the provider involved.",
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.onSurfaceMuted,
                )
            }
            item { Spacer(Modifier.height(20.dp)) }
        }
    }
}

@Composable
private fun Section(text: String) {
    val palette = LocalMorniePalette.current
    Text(text, style = MaterialTheme.typography.titleMedium, color = palette.onSurface)
    Spacer(Modifier.height(4.dp))
}

@Composable
private fun Body(text: String) {
    val palette = LocalMorniePalette.current
    Text(text, style = MaterialTheme.typography.bodyMedium, color = palette.onSurfaceMuted)
    Spacer(Modifier.height(8.dp))
}
