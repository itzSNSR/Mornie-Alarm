package com.mornie.alarm.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.snapping.rememberSnapFlingBehavior
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Keyboard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mornie.alarm.ui.theme.LocalMorniePalette
import com.mornie.alarm.ui.theme.MornieMotion
import com.mornie.alarm.ui.theme.MornieRadius
import com.mornie.alarm.ui.theme.MornieSpacing
import com.mornie.alarm.ui.theme.darken
import com.mornie.alarm.ui.theme.lighten
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * Pill segmented control with a sliding indicator. Used for alarm kinds, theme
 * modes and other small exclusive choices.
 */
@Composable
fun MornieSegmentedControl(
    options: List<Pair<String, String>>,
    selected: String,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    if (options.isEmpty()) return
    val palette = LocalMorniePalette.current
    val haptics = LocalHapticFeedback.current
    val selectedIndex = options.indexOfFirst { it.first == selected }.coerceAtLeast(0)
    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .clip(PillShape)
            .background(palette.surfaceAlt)
            .border(1.dp, palette.outline.copy(alpha = 0.7f), PillShape)
            .padding(4.dp),
    ) {
        val slot = maxWidth / options.size
        val indicatorOffset by animateDpAsState(
            targetValue = slot * selectedIndex.toFloat(),
            animationSpec = spring(dampingRatio = 0.78f, stiffness = 380f),
            label = "segmentOffset",
        )
        Box(
            modifier = Modifier
                .offset(x = indicatorOffset)
                .width(slot)
                .height(44.dp)
                .padding(horizontal = 2.dp)
                .shadow(
                    elevation = if (palette.isDark) 0.dp else 3.dp,
                    shape = PillShape,
                    ambientColor = palette.shadow.copy(alpha = 0.2f),
                    spotColor = palette.shadow.copy(alpha = 0.25f),
                )
                .clip(PillShape)
                .background(
                    Brush.verticalGradient(
                        listOf(palette.accent.lighten(0.1f), palette.accent),
                    ),
                ),
        )
        Row(modifier = Modifier.fillMaxWidth()) {
            options.forEach { (key, label) ->
                val isSelected = key == selected
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(44.dp)
                        .clip(PillShape)
                        .clickable(role = Role.Tab) {
                            if (key != selected) {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onSelect(key)
                            }
                        }
                        .semantics {
                            contentDescription = label
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold,
                        color = if (isSelected) palette.onAccent else palette.onSurfaceMuted,
                        maxLines = 1,
                        textAlign = TextAlign.Center,
                    )
                }
            }
        }
    }
}

private val wheelItemHeight = 52.dp
private const val wheelRows = 5
private const val wheelCycles = 3

/**
 * A real scrolling wheel. Values snap, wrap around and report the row nearest to
 * the centre. The selected row is large and bold; the neighbours fade away.
 */
@Composable
fun NumberWheel(
    values: List<Int>,
    selected: Int,
    onSelected: (Int) -> Unit,
    modifier: Modifier = Modifier,
    formatter: (Int) -> String = { "%02d".format(it) },
) {
    if (values.isEmpty()) return
    val palette = LocalMorniePalette.current
    val haptics = LocalHapticFeedback.current
    val count = values.size
    val base = count * (wheelCycles / 2)
    val initialIndex = (base + values.indexOf(selected).coerceAtLeast(0) - 2).coerceAtLeast(0)
    val state = rememberLazyListState(initialFirstVisibleItemIndex = initialIndex)
    val fling = rememberSnapFlingBehavior(lazyListState = state)
    val centeredIndex by remember {
        derivedStateOf {
            val info = state.layoutInfo
            val center = (info.viewportStartOffset + info.viewportEndOffset) / 2f
            info.visibleItemsInfo.minByOrNull { abs(it.offset + it.size / 2f - center) }?.index
                ?: (state.firstVisibleItemIndex + 2)
        }
    }
    var lastReported by remember { mutableStateOf(selected) }

    LaunchedEffect(state) {
        snapshotFlow { centeredIndex }
            .map { index -> values[((index % count) + count) % count] }
            .distinctUntilChanged()
            .collect { value ->
                if (value != lastReported) {
                    lastReported = value
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onSelected(value)
                }
            }
    }
    LaunchedEffect(selected) {
        if (lastReported != selected) {
            val target = (base + values.indexOf(selected).coerceAtLeast(0) - 2).coerceAtLeast(0)
            lastReported = selected
            state.animateScrollToItem(target)
        }
    }

    Box(
        modifier = modifier
            .height(wheelItemHeight * wheelRows)
            .widthIn(min = 92.dp),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(wheelItemHeight + 8.dp)
                .padding(horizontal = 4.dp)
                .clip(RoundedCornerShape(18.dp))
                .background(
                    if (palette.isDark) palette.surfaceAlt else palette.accent.copy(alpha = 0.14f),
                )
                .border(
                    1.dp,
                    palette.accent.copy(alpha = if (palette.isDark) 0.35f else 0.5f),
                    RoundedCornerShape(18.dp),
                ),
        )
        LazyColumn(
            state = state,
            flingBehavior = fling,
            contentPadding = PaddingValues(bottom = wheelItemHeight * 2),
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            items(count * wheelCycles) { index ->
                val value = values[index % count]
                val distance = abs(index - centeredIndex).coerceAtMost(3)
                val isCenter = distance == 0
                val alpha by animateFloatAsState(
                    targetValue = when (distance) {
                        0 -> 1f
                        1 -> 0.5f
                        2 -> 0.24f
                        else -> 0.1f
                    },
                    animationSpec = tween(160),
                    label = "wheelAlpha",
                )
                val scale by animateFloatAsState(
                    targetValue = if (isCenter) 1f else 0.82f,
                    animationSpec = spring(dampingRatio = 0.7f, stiffness = 500f),
                    label = "wheelScale",
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(wheelItemHeight)
                        .graphicsLayer {
                            this.alpha = alpha
                            scaleX = scale
                            scaleY = scale
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = formatter(value),
                        style = MaterialTheme.typography.displaySmall.copy(
                            fontSize = if (isCenter) 34.sp else 28.sp,
                            fontWeight = if (isCenter) FontWeight.ExtraBold else FontWeight.Bold,
                        ),
                        color = if (isCenter) palette.onSurface else palette.onSurfaceMuted,
                    )
                }
            }
        }
    }
}

/** Hour and minute wheels with an AM/PM control and a typed fallback. */
@Composable
fun MornieTimeWheel(
    hour: Int,
    minute: Int,
    is24Hour: Boolean,
    onHourChange: (Int) -> Unit,
    onMinuteChange: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = LocalMorniePalette.current
    var typedMode by remember { mutableStateOf(false) }
    var typedHour by remember(hour, typedMode) { mutableStateOf("%02d".format(hour)) }
    var typedMinute by remember(minute, typedMode) { mutableStateOf("%02d".format(minute)) }
    var typedError by remember { mutableStateOf<String?>(null) }

    Column(modifier = modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        if (!typedMode) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                NumberWheel(
                    values = if (is24Hour) (0..23).toList() else (1..12).toList(),
                    selected = if (is24Hour) hour else ((hour % 12).let { if (it == 0) 12 else it }),
                    onSelected = { value ->
                        if (is24Hour) {
                            onHourChange(value)
                        } else {
                            val pm = hour >= 12
                            val converted = (value % 12) + if (pm) 12 else 0
                            onHourChange(converted)
                        }
                    },
                    modifier = Modifier.weight(1f),
                )
                Text(
                    ":",
                    style = MaterialTheme.typography.displaySmall,
                    color = palette.onSurfaceMuted,
                )
                NumberWheel(
                    values = (0..59).toList(),
                    selected = minute,
                    onSelected = onMinuteChange,
                    modifier = Modifier.weight(1f),
                )
                if (!is24Hour) {
                    Spacer(Modifier.width(8.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        PeriodPill("AM", hour < 12) {
                            if (hour >= 12) onHourChange((hour - 12).coerceAtLeast(0))
                        }
                        PeriodPill("PM", hour >= 12) {
                            if (hour < 12) onHourChange((hour + 12).coerceAtMost(23))
                        }
                    }
                }
            }
        } else {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                OutlinedTextField(
                    value = typedHour,
                    onValueChange = { typedHour = it.filter(Char::isDigit).take(2) },
                    label = { Text("Hour") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    colors = wheelFieldColors(),
                    modifier = Modifier.weight(1f),
                )
                OutlinedTextField(
                    value = typedMinute,
                    onValueChange = { typedMinute = it.filter(Char::isDigit).take(2) },
                    label = { Text("Minute") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    colors = wheelFieldColors(),
                    modifier = Modifier.weight(1f),
                )
            }
            Spacer(Modifier.height(8.dp))
            PillButton(
                text = "Set typed time",
                fillWidth = false,
                onClick = {
                    val h = typedHour.toIntOrNull()
                    val m = typedMinute.toIntOrNull()
                    if (h == null || m == null || h !in 0..23 || m !in 0..59) {
                        typedError = "Enter an hour from 0 to 23 and a minute from 0 to 59."
                    } else {
                        typedError = null
                        onHourChange(h)
                        onMinuteChange(m)
                        typedMode = false
                    }
                },
            )
            typedError?.let {
                Text(it, style = MaterialTheme.typography.bodySmall, color = palette.danger)
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Rounded.Keyboard, contentDescription = null, tint = palette.onSurfaceMuted, modifier = Modifier.size(16.dp))
            Text(
                if (typedMode) "Use the wheels" else "Type a time",
                style = MaterialTheme.typography.labelMedium,
                color = palette.onSurfaceMuted,
                modifier = Modifier
                    .clip(PillShape)
                    .clickable { typedMode = !typedMode }
                    .padding(horizontal = 8.dp, vertical = 8.dp),
            )
        }
    }
}

@Composable
private fun wheelFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedBorderColor = LocalMorniePalette.current.accent,
    unfocusedBorderColor = LocalMorniePalette.current.outline,
    focusedTextColor = LocalMorniePalette.current.onSurface,
    unfocusedTextColor = LocalMorniePalette.current.onSurface,
    focusedLabelColor = LocalMorniePalette.current.onSurfaceMuted,
    unfocusedLabelColor = LocalMorniePalette.current.onSurfaceMuted,
    focusedContainerColor = LocalMorniePalette.current.surfaceAlt,
    unfocusedContainerColor = LocalMorniePalette.current.surfaceAlt,
)

@Composable
private fun PeriodPill(label: String, selected: Boolean, onClick: () -> Unit) {
    val palette = LocalMorniePalette.current
    val background by animateColorAsState(
        if (selected) palette.accent else palette.surfaceAlt,
        animationSpec = tween(MornieMotion.switch),
        label = "period",
    )
    Box(
        modifier = Modifier
            .width(48.dp)
            .height(42.dp)
            .clip(PillShape)
            .background(background)
            .clickable(role = Role.RadioButton, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            label,
            style = MaterialTheme.typography.labelMedium,
            color = if (selected) palette.onAccent else palette.onSurfaceMuted,
        )
    }
}

/** Bottom sheet with the Mornie surface, rounded top corners and a drag handle. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MornieSheet(
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    scroll: Boolean = false,
    content: @Composable ColumnScope.() -> Unit,
) {
    val palette = LocalMorniePalette.current
    val state = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = state,
        containerColor = palette.surface,
        contentColor = palette.onSurface,
        scrimColor = Color.Black.copy(alpha = 0.45f),
        dragHandle = {
            Box(
                modifier = Modifier
                    .padding(top = 12.dp, bottom = 6.dp)
                    .size(width = 42.dp, height = 5.dp)
                    .clip(PillShape)
                    .background(palette.onSurfaceFaint.copy(alpha = 0.5f)),
            )
        },
        shape = RoundedCornerShape(topStart = MornieRadius.sheet, topEnd = MornieRadius.sheet),
        modifier = modifier,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .then(if (scroll) Modifier.verticalScroll(rememberScrollState()) else Modifier)
                .padding(horizontal = MornieSpacing.lg)
                .padding(bottom = 30.dp),
            content = content,
        )
    }
}

/** Small animated success mark used after a preview or a saved change. */
@Composable
fun SuccessCheck(
    visible: Boolean,
    modifier: Modifier = Modifier,
    size: androidx.compose.ui.unit.Dp = 74.dp,
) {
    val palette = LocalMorniePalette.current
    val scale by animateFloatAsState(
        targetValue = if (visible) 1f else 0f,
        animationSpec = spring(dampingRatio = 0.5f, stiffness = 260f),
        label = "successScale",
    )
    Box(
        modifier = modifier
            .size(size)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(CircleShape)
            .background(palette.mint)
            .border(1.dp, palette.highlight, CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            Icons.Rounded.Check,
            contentDescription = null,
            tint = Color(0xFF1F3D2B),
            modifier = Modifier.size(size * 0.5f),
        )
    }
}

/** Reusable rounded surface for a timer or countdown numeral. */
@Composable
fun WheelSurface(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(MornieRadius.medium))
            .background(LocalMorniePalette.current.surfaceAlt)
            .padding(MornieSpacing.md),
        content = content,
    )
}

@Composable
fun TinyLabel(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text.uppercase(),
        style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.2.sp),
        color = LocalMorniePalette.current.onSurfaceMuted,
        modifier = modifier,
    )
}
