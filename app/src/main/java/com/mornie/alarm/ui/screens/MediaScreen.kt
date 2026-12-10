package com.mornie.alarm.ui.screens

import android.app.Activity
import android.content.Intent
import android.content.SharedPreferences
import android.media.RingtoneManager
import android.net.Uri
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ContentCut
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.mornie.alarm.audio.AudioDownloader
import com.mornie.alarm.audio.AudioFolderScanner
import com.mornie.alarm.audio.OnlineTrack
import com.mornie.alarm.audio.OpenverseProvider
import com.mornie.alarm.audio.SoundResolver
import com.mornie.alarm.audio.FolderTrack
import com.mornie.alarm.audio.rememberSoundPreviewController
import com.mornie.alarm.core.LocalAppContainer
import com.mornie.alarm.data.BuiltInSounds
import com.mornie.alarm.data.MediaAssetEntity
import com.mornie.alarm.data.UserSettings
import com.mornie.alarm.ui.components.AudioTrimmerSheet
import com.mornie.alarm.ui.components.InlineError
import com.mornie.alarm.ui.components.MornieCard
import com.mornie.alarm.ui.components.MornieScaffold
import com.mornie.alarm.ui.components.MornieSwitch
import com.mornie.alarm.ui.components.MornieTextField
import com.mornie.alarm.ui.components.PillButton
import com.mornie.alarm.ui.components.PillStyle
import com.mornie.alarm.ui.components.ProgressPill
import com.mornie.alarm.ui.components.ScreenTitle
import com.mornie.alarm.ui.components.SectionHeader
import com.mornie.alarm.ui.components.SettingRow
import com.mornie.alarm.ui.theme.LocalMorniePalette
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

@Composable
fun MediaScreen(onBack: () -> Unit) {
    val container = LocalAppContainer.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val palette = LocalMorniePalette.current
    val settings by container.settings.settings.collectAsStateWithLifecycle(UserSettings())
    val assets by container.db.mediaDao().observeAll().collectAsStateWithLifecycle(emptyList())
    val prefs = remember { context.getSharedPreferences("mornie_media", android.content.Context.MODE_PRIVATE) }
    val player = rememberSoundPreviewController()
    val previewState by player.state.collectAsStateWithLifecycle()
    var trimTarget by remember { mutableStateOf<String?>(null) }
    var status by remember { mutableStateOf<String?>(null) }
    var error by remember { mutableStateOf<String?>(null) }

    var folderUri by remember { mutableStateOf(prefs.getString("tree_uri", null)?.let(Uri::parse)) }
    var folderTracks by remember { mutableStateOf<List<FolderTrack>>(emptyList()) }
    var folderScanning by remember { mutableStateOf(false) }
    var showTracks by remember { mutableStateOf(false) }

    var onlineQuery by remember { mutableStateOf("") }
    var onlineTracks by remember { mutableStateOf<List<OnlineTrack>>(emptyList()) }
    var onlineLoading by remember { mutableStateOf(false) }
    var onlineSearched by remember { mutableStateOf(false) }
    var onlineError by remember { mutableStateOf<String?>(null) }
    var onlineDownloading by remember { mutableStateOf<String?>(null) }
    var onlineProgress by remember { mutableIntStateOf(0) }

    var url by remember { mutableStateOf("") }
    var downloading by remember { mutableStateOf(false) }
    var downloadProgress by remember { mutableStateOf(0) }
    var downloadJob by remember { mutableStateOf<Job?>(null) }

    val ringtonePicker = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val uri = pickedRingtoneUri(result.data)
            if (uri != null) {
                scope.launch {
                    error = null
                    status = "Copying the selected tone…"
                    AudioDownloader.importUri(context, uri).fold(
                        onSuccess = { file ->
                            container.settings.setDefaultAlarmSound(file.absolutePath)
                            status = "Device tone copied and set as your default alarm sound."
                        },
                        onFailure = { error = it.message ?: "That tone could not be copied." },
                    )
                }
            }
        }
    }

    val folderPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            prefs.edit().putString("tree_uri", uri.toString()).apply()
            folderUri = uri
            scope.launch {
                folderScanning = true
                folderTracks = withContext(Dispatchers.IO) { AudioFolderScanner.scan(context, uri) }
                folderScanning = false
                showTracks = true
            }
        }
    }

    fun preview(ref: String) {
        if (previewState.ref == ref && previewState.active) {
            player.stop()
        } else {
            player.play(ref, 0.8f)
        }
    }

    fun useAsAlarm(ref: String) {
        scope.launch {
            container.settings.setDefaultAlarmSound(ref)
            status = "Set as the default alarm sound."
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
                    title = "Music & sounds",
                    subtitle = "Every alarm always has an offline sound.",
                    onBack = onBack,
                )
            }
            item {
                MornieCard(contentPadding = PaddingValues(16.dp)) {
                    ValueLine("Default alarm sound", soundName(settings.defaultAlarmSound, assets))
                    ValueLine("Default reminder sound", soundName(settings.defaultReminderSound, assets))
                    Text(
                        "Fallback chain: downloaded URL audio, then a local file, then your selected offline fallback, then Mornie's built-in chime.",
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.onSurfaceMuted,
                    )
                }
            }
            item { SectionHeader(title = "Built-in sounds") }
            items(BuiltInSounds.all) { sound ->
                SoundRow(
                    title = sound.title,
                    subtitle = "${sound.category} · ${sound.description}",
                    playing = previewState.ref == sound.ref && previewState.active,
                    onPlay = { preview(sound.ref) },
                    onUse = { useAsAlarm(sound.ref) },
                    onTrim = if (sound.ref.startsWith("system:")) null else ({ trimTarget = sound.ref }),
                )
            }
            item {
                SectionHeader(title = "Your downloaded sounds")
            }
            if (assets.isEmpty()) {
                item {
                    Text(
                        "Nothing downloaded yet. Add a direct HTTPS audio link below, or pick a local music folder.",
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.onSurfaceMuted,
                    )
                }
            }
            items(assets, key = { it.id }) { asset ->
                SoundRow(
                    title = asset.displayName,
                    subtitle = buildString {
                        append(if (asset.source == "URL") "Downloaded" else "Local")
                        if (asset.sizeBytes > 0) append(" · ${formatSize(asset.sizeBytes)}")
                        append(" · offline ready")
                    },
                    playing = previewState.ref == asset.ref && previewState.active,
                    onPlay = { preview(asset.ref) },
                    onUse = { useAsAlarm(asset.ref) },
                    onTrim = { trimTarget = asset.ref },
                    favorite = asset.favorite,
                    onFavorite = {
                        scope.launch { container.db.mediaDao().setFavorite(asset.ref, !asset.favorite) }
                    },
                    onDelete = {
                        scope.launch {
                            withContext(Dispatchers.IO) {
                                asset.localPath?.let { runCatching { File(it).delete() } }
                            }
                            container.db.mediaDao().delete(asset.ref)
                        }
                    },
                )
            }
            item {
                MornieCard(contentPadding = PaddingValues(16.dp)) {
                    SectionHeader(title = "Download from a URL")
                    Text(
                        "Paste a direct link to an audio file you have the right to use. Mornie downloads it now so your alarm never depends on the network.",
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.onSurfaceMuted,
                    )
                    MornieTextField(label = "https://…", value = url, onValueChange = { url = it }, singleLine = true)
                    Spacer(Modifier.height(6.dp))
                    if (downloading) {
                        ProgressPill(progress = downloadProgress / 100f)
                        Text("$downloadProgress%", style = MaterialTheme.typography.bodySmall, color = palette.onSurfaceMuted)
                        PillButton(
                            text = "Cancel download",
                            style = PillStyle.Ghost,
                            onClick = { downloadJob?.cancel(); downloading = false },
                        )
                    } else {
                        PillButton(
                            text = "Download audio",
                            leading = Icons.Rounded.Download,
                            enabled = url.isNotBlank(),
                            onClick = {
                                error = null
                                status = null
                                downloading = true
                                downloadProgress = 0
                                downloadJob = scope.launch {
                                    val current = container.settings.current()
                                    val result = AudioDownloader.download(
                                        context,
                                        url,
                                        current.wifiOnlyDownloads,
                                    ) { progress -> downloadProgress = progress.percent }
                                    downloading = false
                                    result.fold(
                                        onSuccess = { file ->
                                            container.db.mediaDao().upsert(
                                                MediaAssetEntity(
                                                    ref = file.absolutePath,
                                                    displayName = file.name,
                                                    kind = "AUDIO",
                                                    source = "URL",
                                                    localPath = file.absolutePath,
                                                    originUrl = url,
                                                    sizeBytes = file.length(),
                                                    license = "User-provided link — you are responsible for its licence",
                                                ),
                                            )
                                            container.settings.setDefaultAlarmSound(file.absolutePath)
                                            status = "Downloaded, verified and set as your default alarm sound."
                                            url = ""
                                        },
                                        onFailure = { error = it.message ?: "Download failed" },
                                    )
                                }
                            },
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    SettingRow(
                        title = "Wi-Fi only downloads",
                        subtitle = "Applies to audio and app updates",
                        trailing = {
                            MornieSwitch(settings.wifiOnlyDownloads, {
                                scope.launch { container.settings.setWifiOnly(it) }
                            })
                        },
                    )
                }
            }
            item {
                SectionHeader(title = "Local music folder")
                MornieCard(contentPadding = PaddingValues(16.dp)) {
                    Text(
                        folderUri?.let { "A folder is linked. Mornie only reads audio files inside it." }
                            ?: "Link a folder to use its music for alarms without copying anything.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = palette.onSurface,
                    )
                    Spacer(Modifier.height(8.dp))
                    PillButton(
                        text = if (folderUri == null) "Choose a folder" else "Choose another folder",
                        leading = Icons.Rounded.Folder,
                        style = PillStyle.Ghost,
                        onClick = { folderPicker.launch(null) },
                    )
                    if (folderUri != null) {
                        Spacer(Modifier.height(8.dp))
                        PillButton(
                            text = if (folderScanning) "Scanning…" else "Show ${folderTracks.size} tracks",
                            enabled = !folderScanning,
                            onClick = {
                                scope.launch {
                                    folderScanning = true
                                    folderTracks = withContext(Dispatchers.IO) {
                                        AudioFolderScanner.scan(context, folderUri!!)
                                    }
                                    folderScanning = false
                                    showTracks = true
                                }
                            },
                        )
                        Text(
                            "If you remove the folder or revoke access, alarms automatically fall back to their offline sound.",
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.onSurfaceMuted,
                        )
                    }
                }
            }
            item {
                MornieCard(contentPadding = PaddingValues(16.dp)) {
                    Text("Device alarm tones", style = MaterialTheme.typography.titleMedium, color = palette.onSurface)
                    Text(
                        "Pick a tone from this phone. Mornie copies it into private storage, so the alarm does not depend on a temporary provider permission.",
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.onSurfaceMuted,
                    )
                    Spacer(Modifier.height(8.dp))
                    PillButton(
                        text = "Choose a device alarm tone",
                        leading = Icons.Rounded.MusicNote,
                        style = PillStyle.Ghost,
                        onClick = {
                            val existing = SoundResolver.resolve(context, settings.defaultAlarmSound)
                            ringtonePicker.launch(
                                Intent(RingtoneManager.ACTION_RINGTONE_PICKER).apply {
                                    putExtra(RingtoneManager.EXTRA_RINGTONE_TYPE, RingtoneManager.TYPE_ALARM)
                                    putExtra(RingtoneManager.EXTRA_RINGTONE_SHOW_DEFAULT, true)
                                    putExtra(RingtoneManager.EXTRA_RINGTONE_SHOW_SILENT, false)
                                    putExtra(RingtoneManager.EXTRA_RINGTONE_TITLE, "Choose an alarm tone")
                                    if (existing != null) putExtra(RingtoneManager.EXTRA_RINGTONE_EXISTING_URI, existing)
                                },
                            )
                        },
                    )
                }
            }
            item {
                MornieCard(contentPadding = PaddingValues(16.dp)) {
                    Text("Online music", style = MaterialTheme.typography.titleMedium, color = palette.onSurface)
                    Text(
                        "Search Creative Commons audio from Openverse. Results are CC0 or CC BY, and the attribution is saved with each download.",
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.onSurfaceMuted,
                    )
                    Spacer(Modifier.height(8.dp))
                    MornieTextField(
                        label = "Search online music",
                        value = onlineQuery,
                        onValueChange = { onlineQuery = it },
                        singleLine = true,
                    )
                    Spacer(Modifier.height(6.dp))
                    if (onlineLoading) {
                        Text("Searching Openverse…", style = MaterialTheme.typography.bodySmall, color = palette.onSurfaceMuted)
                    } else {
                        PillButton(
                            text = "Search online",
                            enabled = onlineQuery.trim().length >= 2,
                            onClick = {
                                onlineLoading = true
                                onlineSearched = true
                                onlineError = null
                                scope.launch {
                                    OpenverseProvider.search(onlineQuery).fold(
                                        onSuccess = { onlineTracks = it },
                                        onFailure = { onlineError = it.message ?: "Online search failed"; onlineTracks = emptyList() },
                                    )
                                    onlineLoading = false
                                }
                            },
                        )
                    }
                    onlineError?.let {
                        Spacer(Modifier.height(6.dp))
                        InlineError(text = it)
                    }
                    if (!onlineLoading && onlineSearched && onlineTracks.isEmpty() && onlineError == null) {
                        Spacer(Modifier.height(6.dp))
                        Text(
                            "No CC0 or CC BY audio matched that search. Try another word, or use a local file.",
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.onSurfaceMuted,
                        )
                    }
                    onlineTracks.forEach { track ->
                        OnlineTrackRow(
                            track = track,
                            playing = previewState.ref == track.audioUrl && previewState.active,
                            downloading = onlineDownloading == track.audioUrl,
                            progress = onlineProgress,
                            onPlay = { preview(track.audioUrl) },
                            onDownload = {
                                if (onlineDownloading == null) {
                                    onlineError = null
                                    onlineDownloading = track.audioUrl
                                    onlineProgress = 0
                                    scope.launch {
                                        val result = AudioDownloader.download(
                                            context,
                                            track.audioUrl,
                                            settings.wifiOnlyDownloads,
                                        ) { progress -> onlineProgress = progress.percent }
                                        onlineDownloading = null
                                        result.fold(
                                            onSuccess = { file ->
                                                container.db.mediaDao().upsert(
                                                    MediaAssetEntity(
                                                        ref = file.absolutePath,
                                                        displayName = track.title,
                                                        kind = "AUDIO",
                                                        source = "OPENVERSE",
                                                        localPath = file.absolutePath,
                                                        originUrl = track.audioUrl,
                                                        sizeBytes = file.length(),
                                                        license = track.attribution.ifBlank {
                                                            "CC ${track.license.uppercase()} ${track.licenseVersion}".trim()
                                                        },
                                                    ),
                                                )
                                                status = "Downloaded “${track.title}”. It is ready offline."
                                            },
                                            onFailure = { onlineError = it.message ?: "Download failed" },
                                        )
                                    }
                                }
                            },
                        )
                    }
                    if (onlineTracks.isNotEmpty()) {
                        Spacer(Modifier.height(6.dp))
                        Text(
                            "Every result is free to use under its shown licence. Keep the attribution in your own notes if you share the clip.",
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.onSurfaceMuted,
                        )
                    }
                }
            }
            item {
                PillButton(
                    text = "Clean unused downloads",
                    style = PillStyle.Ghost,
                    onClick = {
                        scope.launch {
                            val alarms = container.db.alarmDao().all()
                            val habits = container.db.habitDao().active()
                            val used = (alarms.mapNotNull { it.soundUri } + alarms.mapNotNull { it.fallbackSoundUri } +
                                habits.mapNotNull { it.soundUri }).toSet()
                            val favorites = container.db.mediaDao().all().filter { it.favorite }.mapNotNull { it.localPath }.toSet()
                            val removed = withContext(Dispatchers.IO) {
                                val dir = File(context.filesDir, "audio")
                                var count = 0
                                dir.listFiles()?.forEach { file ->
                                    if (file.absolutePath !in used && file.absolutePath !in favorites && file.delete()) count++
                                }
                                count
                            }
                            status = "Removed $removed unused file${if (removed == 1) "" else "s"}."
                        }
                    },
                )
            }
            previewState.error?.let { message -> item { InlineError(text = message) } }
            status?.let { item { Text(it, style = MaterialTheme.typography.bodyMedium, color = palette.success) } }
            error?.let { item { InlineError(text = it) } }
            item { Spacer(Modifier.height(20.dp)) }
        }
    }

    trimTarget?.let { target ->
        AudioTrimmerSheet(
            soundRef = target,
            onApply = { trimmed ->
                trimTarget = null
                scope.launch {
                    container.settings.setDefaultAlarmSound(trimmed)
                    status = "Trimmed clip saved as your default alarm sound."
                }
            },
            onDismiss = { trimTarget = null },
        )
    }

    if (showTracks) {
        AlertDialog(
            onDismissRequest = { showTracks = false },
            containerColor = palette.surface,
            title = { Text("Choose music") },
            confirmButton = { TextButton(onClick = { showTracks = false }) { Text("Close") } },
            text = {
                if (folderTracks.isEmpty()) {
                    Text("No supported audio files were found in this folder. Supported: MP3, M4A, AAC, WAV, FLAC, OGG and Opus.")
                } else {
                    LazyColumn(modifier = Modifier.height(320.dp)) {
                        items(folderTracks) { track ->
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Rounded.MusicNote, contentDescription = null, tint = palette.onSurfaceMuted)
                                Text(
                                    track.name,
                                    modifier = Modifier.weight(1f).padding(horizontal = 8.dp),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = palette.onSurface,
                                )
                                TextButton(onClick = {
                                    useAsAlarm(track.uri.toString())
                                    showTracks = false
                                }) { Text("Use") }
                            }
                        }
                    }
                }
            },
        )
    }
}

@Composable
private fun SoundRow(
    title: String,
    subtitle: String,
    playing: Boolean,
    onPlay: () -> Unit,
    onUse: () -> Unit,
    favorite: Boolean = false,
    onFavorite: (() -> Unit)? = null,
    onDelete: (() -> Unit)? = null,
    onTrim: (() -> Unit)? = null,
) {
    val palette = LocalMorniePalette.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(palette.surface)
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconButton(onClick = onPlay) {
            Icon(
                if (playing) Icons.Rounded.Stop else Icons.Rounded.PlayArrow,
                contentDescription = if (playing) "Stop preview" else "Preview",
                tint = palette.onSurface,
            )
        }
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall, color = palette.onSurface)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = palette.onSurfaceMuted)
        }
        if (onFavorite != null) {
            IconButton(onClick = onFavorite) {
                Icon(
                    Icons.Rounded.Star,
                    contentDescription = "Favourite",
                    tint = if (favorite) palette.accent else palette.onSurfaceFaint,
                    modifier = Modifier.size(18.dp),
                )
            }
        }
        if (onTrim != null) {
            IconButton(onClick = onTrim) {
                Icon(Icons.Rounded.ContentCut, contentDescription = "Trim sound", tint = palette.onSurfaceMuted, modifier = Modifier.size(18.dp))
            }
        }
        TextButton(onClick = onUse) { Text("Use", color = palette.onSurfaceMuted) }
        if (onDelete != null) {
            IconButton(onClick = onDelete) {
                Icon(Icons.Rounded.Delete, contentDescription = "Delete", tint = palette.onSurfaceFaint, modifier = Modifier.size(18.dp))
            }
        }
    }
}

@Composable
private fun ValueLine(title: String, value: String) {
    val palette = LocalMorniePalette.current
    Row(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
        Text(title, style = MaterialTheme.typography.bodyMedium, color = palette.onSurfaceMuted, modifier = Modifier.weight(1f))
        Text(value, style = MaterialTheme.typography.bodyMedium, color = palette.onSurface)
    }
}

private fun soundName(ref: String, assets: List<MediaAssetEntity>): String =
    BuiltInSounds.all.firstOrNull { it.ref == ref }?.title
        ?: assets.firstOrNull { it.ref == ref }?.displayName
        ?: File(ref).name.ifBlank { "Custom sound" }

@Composable
private fun OnlineTrackRow(
    track: OnlineTrack,
    playing: Boolean,
    downloading: Boolean,
    progress: Int,
    onPlay: () -> Unit,
    onDownload: () -> Unit,
) {
    val palette = LocalMorniePalette.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 8.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(palette.surfaceAlt)
            .padding(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconButton(onClick = onPlay) {
            Icon(
                if (playing) Icons.Rounded.Stop else Icons.Rounded.PlayArrow,
                contentDescription = if (playing) "Stop preview" else "Preview online track",
                tint = palette.onSurface,
            )
        }
        Column(Modifier.weight(1f)) {
            Text(track.title, style = MaterialTheme.typography.titleSmall, color = palette.onSurface, maxLines = 1)
            Text(
                "${track.creator} · CC ${track.license.uppercase()} ${track.licenseVersion}",
                style = MaterialTheme.typography.bodySmall,
                color = palette.onSurfaceMuted,
                maxLines = 1,
            )
            if (downloading) {
                Text("Downloading · $progress%", style = MaterialTheme.typography.labelSmall, color = palette.success)
            }
        }
        TextButton(onClick = onDownload, enabled = !downloading) {
            Text(if (downloading) "…" else "Download", color = palette.onSurfaceMuted)
        }
    }
}

private fun formatSize(bytes: Long): String =
    if (bytes >= 1_048_576) "%.1f MB".format(bytes / 1_048_576.0) else "%.0f KB".format(bytes / 1024.0)

private fun pickedRingtoneUri(data: Intent?): Uri? =
    if (Build.VERSION.SDK_INT >= 33) {
        data?.getParcelableExtra(RingtoneManager.EXTRA_RINGTONE_PICKED_URI, Uri::class.java)
    } else {
        @Suppress("DEPRECATION")
        data?.getParcelableExtra(RingtoneManager.EXTRA_RINGTONE_PICKED_URI)
    }
