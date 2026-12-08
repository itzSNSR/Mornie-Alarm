package com.mornie.alarm.ui.screens

import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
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
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.mornie.alarm.core.LocalAppContainer
import com.mornie.alarm.data.RegisteredCodeEntity
import com.mornie.alarm.data.RegisteredPhotoEntity
import com.mornie.alarm.qr.QrCode
import com.mornie.alarm.ui.components.InlineChoiceRow
import com.mornie.alarm.ui.components.InlineError
import com.mornie.alarm.ui.components.MornieCard
import com.mornie.alarm.ui.components.MornieScaffold
import com.mornie.alarm.ui.components.MornieTextField
import com.mornie.alarm.ui.components.PillButton
import com.mornie.alarm.ui.components.ScreenTitle
import com.mornie.alarm.ui.components.SectionHeader
import com.mornie.alarm.ui.theme.LocalMorniePalette
import com.mornie.alarm.ui.util.ImageSignature
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

@Composable
fun CodesScreen(onBack: () -> Unit) {
    val container = LocalAppContainer.current
    val context = LocalContext.current
    val palette = LocalMorniePalette.current
    val scope = rememberCoroutineScope()
    val codes by container.db.codeDao().observeAll().collectAsStateWithLifecycle(emptyList())
    var showAdd by remember { mutableStateOf(false) }
    var showGenerate by remember { mutableStateOf(false) }
    var newLabel by remember { mutableStateOf("Bedroom door") }
    var newValue by remember { mutableStateOf("") }
    var newFormat by remember { mutableStateOf("QR_CODE") }
    val photos by container.db.codeDao().observePhotos().collectAsStateWithLifecycle(emptyList())
    var photoBusy by remember { mutableStateOf(false) }
    var photoError by remember { mutableStateOf<String?>(null) }

    val photoPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        photoBusy = true
        photoError = null
        scope.launch {
            val result = withContext(Dispatchers.IO) {
                runCatching {
                    val dir = File(context.filesDir, "reference_photos").apply { mkdirs() }
                    val file = File(dir, "reference_${System.currentTimeMillis()}.jpg")
                    context.contentResolver.openInputStream(uri)?.use { input ->
                        file.outputStream().use { output -> input.copyTo(output) }
                    } ?: error("The selected photo could not be read.")
                    if (file.length() < 64) error("The selected photo could not be read.")
                    val signature = ImageSignature.fromFile(file.absolutePath)
                        ?: error("The selected photo could not be read.")
                    container.db.codeDao().upsertPhoto(
                        RegisteredPhotoEntity(
                            label = "Morning photo ${photos.size + 1}",
                            filePath = file.absolutePath,
                            signature = signature,
                        ),
                    )
                }
            }
            photoBusy = false
            photoError = result.exceptionOrNull()?.message
        }
    }

    fun pickPhoto() {
        photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
    }

    fun removePhoto(photo: RegisteredPhotoEntity) {
        scope.launch {
            withContext(Dispatchers.IO) { runCatching { File(photo.filePath).delete() } }
            container.db.codeDao().deletePhoto(photo.id)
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
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            item {
                ScreenTitle(
                    title = "QR & barcode",
                    subtitle = "Register a physical code to dismiss a task alarm.",
                    onBack = onBack,
                )
            }
            item {
                MornieCard(contentPadding = PaddingValues(16.dp)) {
                    Text(
                        "Mornie only stores the code value locally. Scanned content is never opened, uploaded or shared automatically.",
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.onSurfaceMuted,
                    )
                }
            }
            item {
                SectionHeader(title = "Registered codes", actionLabel = "Add", onAction = { showAdd = true })
            }
            if (codes.isEmpty()) {
                item {
                    Text(
                        "No codes yet. Register the value printed under a QR code, or scan your own barcode with any scanner app and copy its value here.",
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.onSurfaceMuted,
                    )
                }
            }
            items(codes, key = { it.id }) { code ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .background(palette.surface)
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(Icons.Rounded.QrCode2, contentDescription = null, tint = palette.onSurfaceMuted)
                    Spacer(Modifier.size(10.dp))
                    Column(Modifier.weight(1f)) {
                        Text(code.label, style = MaterialTheme.typography.titleSmall, color = palette.onSurface)
                        Text(code.codeValue, style = MaterialTheme.typography.bodySmall, color = palette.onSurfaceMuted)
                    }
                    IconButton(onClick = { scope.launch { container.db.codeDao().delete(code.id) } }) {
                        Icon(Icons.Rounded.Delete, contentDescription = "Delete code", tint = palette.onSurfaceFaint, modifier = Modifier.size(18.dp))
                    }
                }
            }
            item {
                PillButton(text = "Register a code", leading = Icons.Rounded.Add, onClick = { showAdd = true })
            }
            item {
                PillButton(
                    text = "Create a QR code",
                    style = com.mornie.alarm.ui.components.PillStyle.Ghost,
                    leading = Icons.Rounded.QrCode2,
                    onClick = { showGenerate = true },
                )
            }
            item {
                SectionHeader(title = "Morning photos", actionLabel = "Add", onAction = { pickPhoto() })
            }
            if (photoBusy) {
                item {
                    Text(
                        "Saving reference photo…",
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.onSurfaceMuted,
                    )
                }
            }
            photoError?.let { message ->
                item { InlineError(text = message) }
            }
            if (photos.isEmpty()) {
                item {
                    Text(
                        "A reference photo is used by the photo-matching mission. Pick a scene you can photograph again in the morning. Mornie stores the image privately and compares a tiny local fingerprint — it is not face or object recognition.",
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.onSurfaceMuted,
                    )
                }
                item {
                    PillButton(
                        text = "Add reference photo",
                        style = com.mornie.alarm.ui.components.PillStyle.Ghost,
                        leading = Icons.Rounded.PhotoCamera,
                        onClick = { pickPhoto() },
                    )
                }
            } else {
                items(photos, key = { "photo_${it.id}" }) { photo ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(18.dp))
                            .background(palette.surface)
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(Icons.Rounded.PhotoCamera, contentDescription = null, tint = palette.onSurfaceMuted)
                        Spacer(Modifier.size(10.dp))
                        Column(Modifier.weight(1f)) {
                            Text(photo.label, style = MaterialTheme.typography.titleSmall, color = palette.onSurface)
                            Text(
                                "Reference fingerprint saved",
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.onSurfaceMuted,
                            )
                        }
                        IconButton(onClick = { removePhoto(photo) }) {
                            Icon(Icons.Rounded.Delete, contentDescription = "Delete photo", tint = palette.onSurfaceFaint, modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }
            item {
                Text(
                    "Supported formats: QR Code, EAN-13, EAN-8, UPC-A, UPC-E, Code 128, Code 39 and Data Matrix.",
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.onSurfaceMuted,
                )
            }
            item { Spacer(Modifier.height(20.dp)) }
        }
    }

    if (showAdd) {
        AlertDialog(
            onDismissRequest = { showAdd = false },
            containerColor = palette.surface,
            title = { Text("Register a code") },
            confirmButton = {
                TextButton(
                    enabled = newLabel.isNotBlank() && newValue.isNotBlank(),
                    onClick = {
                        scope.launch {
                            container.db.codeDao().upsert(
                                RegisteredCodeEntity(
                                    label = newLabel.trim(),
                                    codeValue = newValue.trim(),
                                    format = newFormat,
                                ),
                            )
                            newLabel = ""
                            newValue = ""
                            showAdd = false
                        }
                    },
                ) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { showAdd = false }) { Text("Cancel") } },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    MornieTextField(label = "Name", value = newLabel, onValueChange = { newLabel = it })
                    MornieTextField(label = "Code value", value = newValue, onValueChange = { newValue = it })
                    InlineChoiceRow(
                        options = listOf("QR_CODE" to "QR", "EAN_13" to "EAN-13", "CODE_128" to "Code 128", "DATA_MATRIX" to "Data Matrix"),
                        selected = newFormat,
                        onSelect = { newFormat = it },
                    )
                    Text("Only the value is stored. It never leaves your device.", style = MaterialTheme.typography.bodySmall, color = palette.onSurfaceMuted)
                }
            },
        )
    }
    if (showGenerate) {
        var text by remember { mutableStateOf("https://example.com/mornie") }
        val bitmap = remember(text) { QrCode.generate(text, 640) }
        AlertDialog(
            onDismissRequest = { showGenerate = false },
            containerColor = palette.surface,
            title = { Text("Create a QR code") },
            confirmButton = { TextButton(onClick = { showGenerate = false }) { Text("Close") } },
            text = {
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    MornieTextField(label = "Text or link", value = text, onValueChange = { text = it })
                    bitmap?.let {
                        Image(
                            bitmap = it.asImageBitmap(),
                            contentDescription = "Generated QR code",
                            modifier = Modifier.size(220.dp),
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            PillButton(
                                text = "Save",
                                onClick = { QrCode.saveToPictures(context, it) },
                                modifier = Modifier.weight(1f),
                            )
                            PillButton(
                                text = "Share",
                                style = com.mornie.alarm.ui.components.PillStyle.Ghost,
                                leading = Icons.Rounded.Share,
                                onClick = {
                                    val uri = QrCode.shareUri(context, it)
                                    if (uri != null) {
                                        val intent = Intent(Intent.ACTION_SEND).apply {
                                            type = "image/png"
                                            putExtra(Intent.EXTRA_STREAM, uri)
                                            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                        }
                                        runCatching { context.startActivity(Intent.createChooser(intent, "Share QR code")) }
                                    }
                                },
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                }
            },
        )
    }
}
