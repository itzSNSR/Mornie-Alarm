package com.mornie.alarm.ui.screens

import androidx.compose.foundation.layout.size

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.mornie.alarm.core.LocalAppContainer
import com.mornie.alarm.data.MotivationMessageEntity
import com.mornie.alarm.ui.components.MornieCard
import com.mornie.alarm.ui.components.MornieDialog
import com.mornie.alarm.ui.components.MornieMascot
import com.mornie.alarm.ui.components.MornieScaffold
import com.mornie.alarm.ui.components.MornieSwitch
import com.mornie.alarm.ui.components.MornieTextField
import com.mornie.alarm.ui.components.PillButton
import com.mornie.alarm.ui.components.PillStyle
import com.mornie.alarm.ui.components.ProgressPill
import com.mornie.alarm.ui.components.ScreenTitle
import com.mornie.alarm.ui.components.SectionHeader
import com.mornie.alarm.ui.components.SettingRow
import com.mornie.alarm.ui.theme.Lavender
import com.mornie.alarm.ui.theme.LocalMorniePalette
import com.mornie.alarm.ui.theme.Mint
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun MotivationScreen(onBack: () -> Unit) {
    val container = LocalAppContainer.current
    val palette = LocalMorniePalette.current
    val scope = rememberCoroutineScope()
    val messages by container.db.motivationDao().observeAll().collectAsStateWithLifecycle(emptyList())
    var index by remember { mutableIntStateOf(0) }
    var autoScroll by remember { mutableStateOf(false) }
    var secondsPerMessage by remember { mutableStateOf(12f) }
    var showAdd by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf<MotivationMessageEntity?>(null) }

    val current = messages.getOrNull(index)

    LaunchedEffect(autoScroll, secondsPerMessage, index, messages.size) {
        if (autoScroll && messages.isNotEmpty()) {
            delay((secondsPerMessage * 1000).toLong())
            if (index < messages.lastIndex) index++ else autoScroll = false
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
                    title = "Morning motivation",
                    subtitle = "A quiet reading ritual, entirely offline.",
                    onBack = onBack,
                )
            }
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(28.dp))
                        .background(Lavender.copy(alpha = 0.45f))
                        .padding(22.dp),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            "TODAY'S READING",
                            style = MaterialTheme.typography.labelMedium,
                            color = palette.onSurfaceMuted,
                            modifier = Modifier.weight(1f),
                        )
                        Text(
                            if (messages.isEmpty()) "0 of 0" else "${index + 1} of ${messages.size}",
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.onSurfaceMuted,
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                    Text(
                        current?.text ?: "Add a message, a goal or an affirmation you want to read tomorrow morning.",
                        style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.SemiBold, lineHeight = 32.sp),
                        color = palette.onSurface,
                    )
                    Spacer(Modifier.height(14.dp))
                    if (messages.isNotEmpty()) {
                        ProgressPill(progress = (index + 1).toFloat() / messages.size, color = Lavender)
                    }
                    Spacer(Modifier.height(14.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        PillButton(
                            text = "Next",
                            leading = Icons.Rounded.SkipNext,
                            enabled = messages.isNotEmpty(),
                            onClick = { if (index < messages.lastIndex) index++ else index = 0 },
                            modifier = Modifier.weight(1f),
                        )
                        PillButton(
                            text = "Restart",
                            style = PillStyle.Ghost,
                            enabled = messages.isNotEmpty(),
                            onClick = { index = 0 },
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }
            item {
                MornieCard(contentPadding = PaddingValues(16.dp)) {
                    SettingRow(
                        title = "Auto scroll",
                        subtitle = "Advance gently while you read",
                        trailing = { MornieSwitch(autoScroll, { autoScroll = it }) },
                    )
                    Text("Seconds per message · ${secondsPerMessage.toInt()}", style = MaterialTheme.typography.bodyMedium, color = palette.onSurfaceMuted)
                    Slider(
                        value = secondsPerMessage,
                        onValueChange = { secondsPerMessage = it },
                        valueRange = 5f..60f,
                        steps = 10,
                    )
                }
            }
            item {
                SectionHeader(title = "Messages", actionLabel = "Add", onAction = { showAdd = true })
            }
            if (messages.isEmpty()) {
                item {
                    Text(
                        "Mornie includes a set of original affirmations and adds them on first launch. You can add your own too.",
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.onSurfaceMuted,
                    )
                }
            }
            items(messages, key = { it.id }) { message ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .background(palette.surface)
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        message.text,
                        style = MaterialTheme.typography.bodyMedium,
                        color = palette.onSurface,
                        modifier = Modifier.weight(1f),
                    )
                    if (message.builtIn) {
                        Text("Built-in", style = MaterialTheme.typography.labelSmall, color = palette.onSurfaceFaint)
                    } else {
                        IconButton(onClick = { editing = message }) {
                            Icon(Icons.Rounded.Edit, contentDescription = "Edit message", tint = palette.onSurfaceMuted, modifier = Modifier.size(18.dp))
                        }
                        IconButton(onClick = {
                            scope.launch { container.db.motivationDao().delete(message.id) }
                        }) {
                            Icon(Icons.Rounded.Delete, contentDescription = "Delete message", tint = palette.onSurfaceFaint, modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }
            item {
                MornieMascot(
                    mood = com.mornie.alarm.ui.components.MascotMood.HAPPY,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(110.dp),
                )
            }
            item { Spacer(Modifier.height(20.dp)) }
        }
    }

    if (showAdd || editing != null) {
        var text by remember(editing) { mutableStateOf(editing?.text ?: "") }
        MornieDialog(
            title = if (editing == null) "Add a message" else "Edit message",
            onDismiss = { showAdd = false; editing = null },
            confirmLabel = "Save",
            confirmEnabled = text.isNotBlank(),
            onConfirm = {
                scope.launch {
                    val existing = editing
                    container.db.motivationDao().upsert(
                        MotivationMessageEntity(
                            id = existing?.id ?: 0L,
                            text = text.trim(),
                            orderIndex = messages.size,
                            builtIn = existing?.builtIn ?: false,
                        ),
                    )
                    showAdd = false
                    editing = null
                }
            },
        ) {
            MornieTextField(label = "Message", value = text, onValueChange = { text = it }, singleLine = false, minLines = 3)
        }
    }
}
