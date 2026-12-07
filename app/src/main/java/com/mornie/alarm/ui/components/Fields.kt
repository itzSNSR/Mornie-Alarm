package com.mornie.alarm.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import com.mornie.alarm.ui.theme.LocalMorniePalette

@Composable
fun MornieTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    placeholder: String? = null,
    singleLine: Boolean = true,
    keyboardType: KeyboardType = KeyboardType.Text,
    minLines: Int = 1,
) {
    val palette = LocalMorniePalette.current
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = modifier.fillMaxWidth(),
        label = { Text(label) },
        placeholder = if (placeholder != null) {
            { Text(placeholder, color = palette.onSurfaceFaint) }
        } else null,
        singleLine = singleLine,
        minLines = minLines,
        shape = SmallCardShape,
        keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
        colors = OutlinedTextFieldDefaults.colors(
            focusedContainerColor = palette.surface,
            unfocusedContainerColor = palette.surface,
            focusedBorderColor = palette.accent,
            unfocusedBorderColor = palette.outline,
            cursorColor = palette.accent,
            focusedLabelColor = palette.onSurfaceMuted,
            unfocusedLabelColor = palette.onSurfaceMuted,
            focusedTextColor = palette.onSurface,
            unfocusedTextColor = palette.onSurface,
        ),
    )
}

@Composable
fun MornieDialog(
    title: String,
    onDismiss: () -> Unit,
    confirmLabel: String,
    onConfirm: () -> Unit,
    dismissLabel: String = "Cancel",
    confirmEnabled: Boolean = true,
    content: @Composable () -> Unit,
) {
    val palette = LocalMorniePalette.current
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = palette.surface,
        titleContentColor = palette.onSurface,
        textContentColor = palette.onSurfaceMuted,
        title = { Text(title, style = MaterialTheme.typography.headlineSmall) },
        text = { content() },
        confirmButton = {
            TextButton(onClick = onConfirm, enabled = confirmEnabled) {
                Text(confirmLabel, color = if (confirmEnabled) palette.onSurface else palette.onSurfaceFaint)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(dismissLabel, color = palette.onSurfaceMuted)
            }
        },
    )
}

@Composable
fun NumberStepper(
    value: Int,
    onChange: (Int) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    min: Int = 1,
    max: Int = 30,
    step: Int = 1,
    format: (Int) -> String = { it.toString() },
) {
    val palette = LocalMorniePalette.current
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, style = MaterialTheme.typography.bodyLarge, color = palette.onSurface, modifier = Modifier.weight(1f))
        Row(
            modifier = Modifier
                .background(palette.surfaceAlt, PillShape)
                .padding(horizontal = 2.dp, vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(
                onClick = { onChange((value - step).coerceAtLeast(min)) },
                enabled = value > min,
                modifier = Modifier.size(42.dp),
            ) {
                Icon(Icons.Rounded.Remove, contentDescription = "Decrease $label", tint = palette.onSurfaceMuted, modifier = Modifier.size(18.dp))
            }
            Text(
                format(value),
                style = MaterialTheme.typography.titleMedium,
                color = palette.onSurface,
                modifier = Modifier.padding(horizontal = 10.dp),
            )
            IconButton(
                onClick = { onChange((value + step).coerceAtMost(max)) },
                enabled = value < max,
                modifier = Modifier.size(42.dp),
            ) {
                Icon(Icons.Rounded.Add, contentDescription = "Increase $label", tint = palette.onSurfaceMuted, modifier = Modifier.size(18.dp))
            }
        }
    }
}

@Composable
fun MornieSectionCard(
    title: String,
    modifier: Modifier = Modifier,
    content: @Composable androidx.compose.foundation.layout.ColumnScope.() -> Unit,
) {
    val palette = LocalMorniePalette.current
    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(palette.surface, CardShape)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            title.uppercase(),
            style = MaterialTheme.typography.labelMedium,
            color = palette.onSurfaceMuted,
            letterSpacing = 1.2.sp,
        )
        content()
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun InlineChoiceRow(
    options: List<Pair<String, String>>,
    selected: String,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier,
    wrap: Boolean = true,
) {
    val palette = LocalMorniePalette.current
    androidx.compose.foundation.layout.FlowRow(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        options.forEach { (key, label) ->
            Chip(text = label, selected = key == selected, onClick = { onSelect(key) })
        }
    }
}

@Composable
fun CircleColorDot(color: Color, selected: Boolean, onClick: () -> Unit, contentDescription: String) {
    val palette = LocalMorniePalette.current
    IconButton(onClick = onClick, modifier = Modifier.size(52.dp)) {
        androidx.compose.foundation.layout.Box(
            modifier = Modifier
                .size(if (selected) 36.dp else 30.dp)
                .background(color, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            if (selected) {
                androidx.compose.foundation.layout.Box(
                    modifier = Modifier
                        .size(12.dp)
                        .background(palette.surface, CircleShape),
                )
            }
        }
    }
}
