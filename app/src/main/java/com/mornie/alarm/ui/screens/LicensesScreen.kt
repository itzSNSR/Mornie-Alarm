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

private data class LicenseEntry(val name: String, val license: String, val purpose: String)

@Composable
fun LicensesScreen(onBack: () -> Unit) {
    val palette = LocalMorniePalette.current
    val entries = listOf(
        LicenseEntry("AndroidX / Jetpack Compose", "Apache License 2.0", "UI, lifecycle, navigation, Room, DataStore, WorkManager, CameraX, Glance"),
        LicenseEntry("Media3 / ExoPlayer", "Apache License 2.0", "Alarm and reminder audio playback"),
        LicenseEntry("Kotlin & kotlinx.coroutines", "Apache License 2.0", "Language runtime, coroutines and serialization"),
        LicenseEntry("ZXing core", "Apache License 2.0", "QR / barcode generation and decoding"),
        LicenseEntry("Nunito typeface", "SIL Open Font License 1.1", "Bundled rounded typography (res/font/nunito.ttf)"),
        LicenseEntry("Mornie mascots and illustrations", "Original work, GPL-3.0", "Drawn in Compose, no third-party assets"),
        LicenseEntry("Mornie built-in sounds", "Original work, GPL-3.0", "Generated chimes bundled in res/raw"),
    )
    MornieScaffold { padding ->
        LazyColumn(
            contentPadding = PaddingValues(
                start = 20.dp,
                end = 20.dp,
                top = padding.calculateTopPadding() + 8.dp,
                bottom = 40.dp,
            ),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            item {
                ScreenTitle(
                    title = "Open-source licenses",
                    subtitle = "Mornie is GPL-3.0. These components make it possible.",
                    onBack = onBack,
                )
            }
            items(entries.size) { index ->
                val entry = entries[index]
                MornieCard(contentPadding = PaddingValues(16.dp)) {
                    Text(entry.name, style = MaterialTheme.typography.titleSmall, color = palette.onSurface)
                    Text(entry.license, style = MaterialTheme.typography.bodySmall, color = palette.onSurfaceMuted)
                    Text(entry.purpose, style = MaterialTheme.typography.bodySmall, color = palette.onSurfaceMuted)
                }
            }
            item {
                MornieCard(contentPadding = PaddingValues(16.dp)) {
                    Text("Full license texts", style = MaterialTheme.typography.titleSmall, color = palette.onSurface)
                    Text(
                        "The complete SIL OFL text for Nunito is bundled at assets/licenses/OFL-Nunito.txt. The GPL-3.0 text is in the project repository's LICENSE file; Apache 2.0 texts are available from each component's upstream project.",
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.onSurfaceMuted,
                    )
                }
            }
            item {
                Text(
                    "Reference repositories were studied for architecture only; no source code from GPL music downloaders has been copied into Mornie.",
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.onSurfaceMuted,
                )
            }
            item { Spacer(Modifier.height(20.dp)) }
        }
    }
}
