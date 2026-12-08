package com.mornie.alarm.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.mornie.alarm.BuildConfig
import com.mornie.alarm.ui.components.MornieCard
import com.mornie.alarm.ui.components.MornieMascot
import com.mornie.alarm.ui.components.MornieScaffold
import com.mornie.alarm.ui.components.ScreenTitle
import com.mornie.alarm.ui.components.SettingRow
import com.mornie.alarm.ui.components.Wordmark
import com.mornie.alarm.ui.theme.LocalMorniePalette
import com.mornie.alarm.ui.theme.Sunshine

@Composable
fun AboutScreen(onBack: () -> Unit, onNavigate: (String) -> Unit) {
    val context = LocalContext.current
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
            item { ScreenTitle(title = "About Mornie", onBack = onBack) }
            item {
                Column(modifier = Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                    MornieMascot(mood = com.mornie.alarm.ui.components.MascotMood.CELEBRATE, modifier = Modifier.size(150.dp))
                    Wordmark()
                    Text(
                        "Version ${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})",
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.onSurfaceMuted,
                    )
                    Text(
                        BuildConfig.DISTRIBUTION_CHANNEL.let { if (it == "play") "Google Play build" else "GitHub build" },
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.onSurfaceMuted,
                    )
                }
            }
            item {
                MornieCard(contentPadding = PaddingValues(18.dp)) {
                    Text(
                        "Mornie is a free, open-source alarm and gentle productivity companion. No ads, no subscriptions, no account, no tracking.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = palette.onSurface,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        "GPL-3.0 licensed. Built with Kotlin and Jetpack Compose.",
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.onSurfaceMuted,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
            item {
                MornieCard(contentPadding = PaddingValues(16.dp)) {
                    SettingRow(
                        title = "Privacy policy",
                        subtitle = "What Mornie stores and what it never does",
                        icon = Icons.Rounded.Lock,
                        onClick = { onNavigate(com.mornie.alarm.ui.nav.Routes.PRIVACY) },
                    )
                    SettingRow(
                        title = "Open-source licenses",
                        subtitle = "Dependencies, fonts and bundled assets",
                        icon = Icons.Rounded.Description,
                        onClick = { onNavigate(com.mornie.alarm.ui.nav.Routes.LICENSES) },
                    )
                    SettingRow(
                        title = "Source code",
                        subtitle = "github.com/itzSNSR/Mornie-Alarm",
                        icon = Icons.Rounded.Code,
                        onClick = {
                            runCatching {
                                context.startActivity(
                                    Intent(Intent.ACTION_VIEW, Uri.parse("https://github.com/itzSNSR/Mornie-Alarm")),
                                )
                            }
                        },
                    )
                    SettingRow(
                        title = "Report an issue",
                        subtitle = "GitHub issue tracker",
                        icon = Icons.Rounded.Email,
                        onClick = {
                            runCatching {
                                context.startActivity(
                                    Intent(Intent.ACTION_VIEW, Uri.parse("https://github.com/itzSNSR/Mornie-Alarm/issues")),
                                )
                            }
                        },
                    )
                }
            }
            item {
                Text(
                    "Mornie cannot guarantee that every alarm rings under every manufacturer restriction. Please read the reliability guide and test an alarm on your device.",
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.onSurfaceMuted,
                )
            }
            item { Spacer(Modifier.height(20.dp)) }
        }
    }
}
