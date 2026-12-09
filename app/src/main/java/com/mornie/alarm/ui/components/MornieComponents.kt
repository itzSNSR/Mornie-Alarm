package com.mornie.alarm.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowBackIosNew
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mornie.alarm.ui.theme.Brown
import com.mornie.alarm.ui.theme.Cream
import com.mornie.alarm.ui.theme.LocalMorniePalette
import com.mornie.alarm.ui.theme.Midnight
import com.mornie.alarm.ui.theme.MornieMotion
import com.mornie.alarm.ui.theme.MorniePalette
import com.mornie.alarm.ui.theme.Sunshine
import com.mornie.alarm.ui.theme.darken
import com.mornie.alarm.ui.theme.lighten
import androidx.compose.material3.MaterialTheme

val CardShape = RoundedCornerShape(26.dp)
val SmallCardShape = RoundedCornerShape(20.dp)
val PillShape = RoundedCornerShape(percent = 50)
val ScreenPadding = 20.dp

@Composable
fun momPalette(): MorniePalette = LocalMorniePalette.current

/**
 * Full-screen backdrop. It is deliberately almost flat: a quiet base colour plus
 * one soft warm glow behind the top of the page. The old large grey gradient made
 * the dark theme muddy, so it is gone.
 */
@Composable
fun MornieBackground(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val palette = LocalMorniePalette.current
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(palette.background)
            .drawBehind {
                drawRect(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            palette.backgroundAlt.copy(alpha = if (palette.isDark) 0.55f else 0.9f),
                            palette.background.copy(alpha = 0f),
                        ),
                        center = Offset(size.width * 0.22f, -size.height * 0.02f),
                        radius = size.width * 1.05f,
                    ),
                )
            },
    ) { content() }
}

@Composable
fun MornieScaffold(
    modifier: Modifier = Modifier,
    topBar: @Composable (() -> Unit)? = null,
    bottomBar: @Composable (() -> Unit)? = null,
    contentWindowInsets: WindowInsets = WindowInsets.safeDrawing,
    content: @Composable (PaddingValues) -> Unit,
) {
    MornieBackground(modifier) {
        Scaffold(
            containerColor = Color.Transparent,
            contentWindowInsets = contentWindowInsets,
            topBar = { topBar?.invoke() },
            bottomBar = { bottomBar?.invoke() },
            content = content,
        )
    }
}

enum class PillStyle { Primary, Peach, Mint, Lavender, Ghost, Danger }

@Composable
fun PillButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    style: PillStyle = PillStyle.Primary,
    enabled: Boolean = true,
    leading: ImageVector? = null,
    trailing: ImageVector? = null,
    fillWidth: Boolean = true,
) {
    val palette = LocalMorniePalette.current
    val haptics = LocalHapticFeedback.current
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed && enabled) 0.965f else 1f,
        animationSpec = spring(dampingRatio = 0.55f, stiffness = 700f),
        label = "pillScale",
    )
    val base = when (style) {
        PillStyle.Primary -> palette.accent
        PillStyle.Peach -> palette.peach
        PillStyle.Mint -> palette.mint
        PillStyle.Lavender -> palette.lavender
        PillStyle.Ghost -> palette.surface
        PillStyle.Danger -> palette.danger
    }
    val contentColor = when (style) {
        PillStyle.Primary -> palette.onAccent
        PillStyle.Peach -> if (palette.isDark) Color(0xFF3B241D) else Color(0xFF4A2E25)
        PillStyle.Mint -> Color(0xFF1F3D2B)
        PillStyle.Lavender -> Color(0xFF2B2142)
        PillStyle.Ghost -> palette.onSurface
        PillStyle.Danger -> if (palette.isDark) Midnight else Color.White
    }
    val disabledBase = if (palette.isDark) palette.surfaceAlt else Color(0xFFE9DCCA)
    val disabledContent = if (palette.isDark) palette.onSurfaceFaint else Color(0xFF8F7F70)
    val start = if (enabled) base.lighten(0.14f) else disabledBase
    val end = if (enabled) base.darken(if (pressed) 0.12f else 0.03f) else disabledBase
    val shape = PillShape
    val elevation by animateDpAsState(
        targetValue = when {
            !enabled -> 0.dp
            pressed -> 2.dp
            style == PillStyle.Ghost -> 2.dp
            else -> 7.dp
        },
        animationSpec = tween(MornieMotion.pressOut),
        label = "pillElevation",
    )
    Box(
        modifier = modifier
            .then(if (fillWidth) Modifier.fillMaxWidth() else Modifier)
            .heightIn(min = 56.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .shadow(
                elevation = elevation,
                shape = shape,
                ambientColor = if (palette.isDark) Color.Transparent else base.copy(alpha = 0.32f),
                spotColor = if (palette.isDark) Color.Transparent else base.copy(alpha = 0.42f),
            )
            .clip(shape)
            .background(
                if (style == PillStyle.Ghost) {
                    Brush.linearGradient(listOf(palette.surface, palette.surfaceAlt))
                } else {
                    Brush.linearGradient(
                        colors = listOf(start, end),
                        start = Offset.Zero,
                        end = Offset(520f, 180f),
                    )
                },
            )
            .then(
                if (style == PillStyle.Ghost) {
                    Modifier.border(1.dp, palette.outline.copy(alpha = 0.85f), shape)
                } else {
                    Modifier.drawBehind {
                        drawLine(
                            color = Color.White.copy(alpha = if (palette.isDark) 0.14f else 0.42f),
                            start = Offset(size.width * 0.22f, 1.4f),
                            end = Offset(size.width * 0.78f, 1.4f),
                            strokeWidth = 1.4f,
                        )
                    }
                },
            )
            .clickable(
                enabled = enabled,
                role = Role.Button,
                interactionSource = interaction,
                indication = null,
                onClick = {
                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                    onClick()
                },
            )
            .padding(horizontal = 22.dp, vertical = 16.dp),
        contentAlignment = Alignment.Center,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            if (leading != null) {
                Icon(leading, contentDescription = null, tint = if (enabled) contentColor else disabledContent, modifier = Modifier.size(20.dp))
            }
            Text(
                text = text,
                style = MaterialTheme.typography.labelLarge,
                color = if (enabled) contentColor else disabledContent,
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            if (trailing != null) {
                Icon(trailing, contentDescription = null, tint = if (enabled) contentColor else disabledContent, modifier = Modifier.size(20.dp))
            }
        }
    }
}

@Composable
fun SmallPill(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    color: Color? = null,
    contentColor: Color? = null,
) {
    val palette = LocalMorniePalette.current
    Box(
        modifier = modifier
            .clip(PillShape)
            .background(color ?: palette.surfaceAlt)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 8.dp),
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelMedium,
            color = contentColor ?: palette.onSurface,
        )
    }
}

@Composable
fun MornieCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    color: Color? = null,
    border: Boolean = false,
    elevation: Dp = 3.dp,
    shape: androidx.compose.ui.graphics.Shape = CardShape,
    contentPadding: PaddingValues = PaddingValues(18.dp),
    content: @Composable ColumnScope.() -> Unit,
) {
    val palette = LocalMorniePalette.current
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val haptics = LocalHapticFeedback.current
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.987f else 1f,
        animationSpec = spring(dampingRatio = 0.62f, stiffness = 620f),
        label = "cardPress",
    )
    val surface = color ?: palette.surface
    val clickableModifier = if (onClick != null) {
        Modifier.clickable(
            role = Role.Button,
            interactionSource = interaction,
            indication = null,
        ) {
            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            onClick()
        }
    } else Modifier
    Column(
        modifier = modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .shadow(
                elevation = if (palette.isDark) 0.dp else elevation,
                shape = shape,
                ambientColor = palette.shadow.copy(alpha = 0.16f),
                spotColor = palette.shadow.copy(alpha = 0.24f),
            )
            .clip(shape)
            .background(
                Brush.verticalGradient(
                    listOf(
                        if (palette.isDark) surface.lighten(0.035f) else surface,
                        surface,
                        if (palette.isDark) surface.darken(0.04f) else surface.darken(0.012f),
                    ),
                ),
            )
            .then(
                if (palette.isDark || border) {
                    Modifier.border(
                        1.dp,
                        if (border) palette.accent.copy(alpha = 0.55f) else palette.outline.copy(alpha = 0.8f),
                        shape,
                    )
                } else Modifier,
            )
            .then(clickableModifier)
            .padding(contentPadding),
        content = content,
    )
}

@Composable
fun SectionHeader(
    title: String,
    modifier: Modifier = Modifier,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
) {
    val palette = LocalMorniePalette.current
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(title, style = MaterialTheme.typography.titleLarge, color = palette.onSurface, modifier = Modifier.weight(1f))
        if (actionLabel != null && onAction != null) {
            TextButton(onClick = onAction) {
                Text(actionLabel, style = MaterialTheme.typography.labelLarge, color = palette.onSurfaceMuted)
            }
        }
    }
}

@Composable
fun MornieSwitch(checked: Boolean, onCheckedChange: (Boolean) -> Unit, enabled: Boolean = true) {
    val palette = LocalMorniePalette.current
    val haptics = LocalHapticFeedback.current
    val track by animateColorAsState(
        targetValue = when {
            !enabled -> palette.outline.copy(alpha = 0.45f)
            checked -> palette.accent
            else -> if (palette.isDark) palette.surfaceAlt else Color(0xFFE9DCCA)
        },
        animationSpec = tween(MornieMotion.switch),
        label = "switchTrack",
    )
    val offset by animateDpAsState(
        targetValue = if (checked) 22.dp else 2.dp,
        animationSpec = spring(dampingRatio = 0.66f, stiffness = 520f),
        label = "switchThumb",
    )
    Box(
        modifier = Modifier
            .size(width = 52.dp, height = 32.dp)
            .clip(PillShape)
            .background(track)
            .border(1.dp, if (palette.isDark) palette.outline.copy(alpha = 0.7f) else Color.Transparent, PillShape)
            .toggleable(
                value = checked,
                enabled = enabled,
                role = Role.Switch,
                onValueChange = {
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onCheckedChange(it)
                },
            )
            .padding(2.dp),
        contentAlignment = Alignment.CenterStart,
    ) {
        Box(
            modifier = Modifier
                .offset(x = offset)
                .size(26.dp)
                .shadow(2.dp, CircleShape, ambientColor = palette.shadow.copy(alpha = 0.3f), spotColor = palette.shadow)
                .background(if (checked) palette.onAccent else palette.surface, CircleShape),
        )
    }
}

@Composable
fun SettingRow(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    icon: ImageVector? = null,
    onClick: (() -> Unit)? = null,
    trailing: (@Composable RowScope.() -> Unit)? = null,
    showChevron: Boolean = onClick != null,
) {
    val palette = LocalMorniePalette.current
    Row(
        modifier = modifier
            .fillMaxWidth()
            .then(if (onClick != null) Modifier.clickable(role = Role.Button, onClick = onClick) else Modifier)
            .heightIn(min = 56.dp)
            .padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(palette.surfaceAlt),
                contentAlignment = Alignment.Center,
            ) {
                Icon(icon, contentDescription = null, tint = palette.onSurfaceMuted, modifier = Modifier.size(20.dp))
            }
            Spacer(Modifier.width(12.dp))
        }
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleMedium, color = palette.onSurface)
            if (subtitle != null) {
                Text(
                    subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.onSurfaceMuted,
                )
            }
        }
        if (trailing != null) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp), content = trailing)
        } else if (showChevron) {
            Icon(Icons.Rounded.ChevronRight, contentDescription = null, tint = palette.onSurfaceFaint)
        }
    }
}

@Composable
fun ValueRow(
    title: String,
    value: String,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
) {
    val palette = LocalMorniePalette.current
    Row(
        modifier = modifier
            .fillMaxWidth()
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .heightIn(min = 52.dp)
            .padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(title, style = MaterialTheme.typography.bodyLarge, color = palette.onSurface, modifier = Modifier.weight(1f))
        Text(value, style = MaterialTheme.typography.bodyMedium, color = palette.onSurfaceMuted)
        if (onClick != null) {
            Spacer(Modifier.width(4.dp))
            Icon(Icons.Rounded.ChevronRight, contentDescription = null, tint = palette.onSurfaceFaint, modifier = Modifier.size(18.dp))
        }
    }
}

@Composable
fun ScreenTitle(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    onBack: (() -> Unit)? = null,
    actions: @Composable RowScope.() -> Unit = {},
) {
    val palette = LocalMorniePalette.current
    Column(modifier = modifier.fillMaxWidth().padding(horizontal = ScreenPadding)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (onBack != null) {
                IconButton(onClick = onBack, modifier = Modifier.size(44.dp)) {
                    Icon(Icons.Rounded.ArrowBackIosNew, contentDescription = "Back", tint = palette.onSurface, modifier = Modifier.size(20.dp))
                }
                Spacer(Modifier.width(6.dp))
            }
            Text(
                text = title,
                style = MaterialTheme.typography.headlineLarge,
                color = palette.onSurface,
                modifier = Modifier.weight(1f),
            )
            Row(verticalAlignment = Alignment.CenterVertically, content = actions)
        }
        if (subtitle != null) {
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = palette.onSurfaceMuted,
                modifier = Modifier.padding(top = 4.dp),
            )
        }
    }
}

@Composable
fun Wordmark(modifier: Modifier = Modifier, onClick: (() -> Unit)? = null) {
    val palette = LocalMorniePalette.current
    Text(
        text = "mornie.",
        style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold, fontSize = 24.sp),
        color = palette.onSurface,
        modifier = if (onClick != null) modifier.clickable(onClick = onClick) else modifier,
    )
}

@Composable
fun EmptyState(
    title: String,
    body: String,
    modifier: Modifier = Modifier,
    mood: MascotMood = MascotMood.CALM,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
) {
    val palette = LocalMorniePalette.current
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 24.dp, horizontal = ScreenPadding),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        MornieMascot(mood = mood, modifier = Modifier.size(132.dp))
        Text(title, style = MaterialTheme.typography.headlineSmall, color = palette.onSurface, textAlign = TextAlign.Center)
        Text(body, style = MaterialTheme.typography.bodyMedium, color = palette.onSurfaceMuted, textAlign = TextAlign.Center)
        if (actionLabel != null && onAction != null) {
            Spacer(Modifier.height(6.dp))
            PillButton(text = actionLabel, onClick = onAction, leading = Icons.Rounded.Add, modifier = Modifier.widthIn(max = 320.dp))
        }
    }
}

@Composable
fun InlineError(
    text: String,
    modifier: Modifier = Modifier,
    onRetry: (() -> Unit)? = null,
) {
    val palette = LocalMorniePalette.current
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(SmallCardShape)
            .background(palette.warningSurface)
            .padding(14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(text, style = MaterialTheme.typography.bodySmall, color = palette.onSurface, modifier = Modifier.weight(1f))
        if (onRetry != null) {
            TextButton(onClick = onRetry) { Text("Retry", color = palette.onSurface) }
        }
    }
}

@Composable
fun LoadingState(modifier: Modifier = Modifier, label: String? = null) {
    val palette = LocalMorniePalette.current
    Column(
        modifier = modifier.fillMaxWidth().padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        CircularProgressIndicator(color = palette.accent, strokeWidth = 3.dp, modifier = Modifier.size(28.dp))
        if (label != null) {
            Text(label, style = MaterialTheme.typography.bodySmall, color = palette.onSurfaceMuted)
        }
    }
}

@Composable
fun Chip(
    text: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    val palette = LocalMorniePalette.current
    val bg = if (selected) palette.accent else palette.surfaceAlt
    val fg = if (selected) palette.onAccent else palette.onSurfaceMuted
    Box(
        modifier = modifier
            .clip(PillShape)
            .background(bg)
            .clickable(enabled = enabled, role = Role.Tab, onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 9.dp),
    ) {
        Text(text, style = MaterialTheme.typography.labelMedium, color = fg)
    }
}

@Composable
fun DayToggleRow(
    selectedMask: Int,
    onToggle: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = LocalMorniePalette.current
    val haptics = LocalHapticFeedback.current
    val days = listOf("M", "T", "W", "T", "F", "S", "S")
    val names = listOf("Monday", "Tuesday", "Wednesday", "Thursday", "Friday", "Saturday", "Sunday")
    Row(modifier = modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        days.forEachIndexed { index, label ->
            val selected = selectedMask and (1 shl index) != 0
            val background by animateColorAsState(
                targetValue = if (selected) palette.accent else palette.surfaceAlt,
                animationSpec = tween(MornieMotion.switch),
                label = "dayBackground",
            )
            val scale by animateFloatAsState(
                targetValue = if (selected) 1.04f else 1f,
                animationSpec = spring(dampingRatio = 0.6f, stiffness = 600f),
                label = "dayScale",
            )
            Box(
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 46.dp)
                    .graphicsLayer {
                        scaleX = scale
                        scaleY = scale
                    }
                    .shadow(
                        elevation = if (selected && !palette.isDark) 3.dp else 0.dp,
                        shape = CircleShape,
                        ambientColor = palette.shadow.copy(alpha = 0.18f),
                        spotColor = palette.shadow.copy(alpha = 0.22f),
                    )
                    .clip(CircleShape)
                    .background(background)
                    .clickable(role = Role.Checkbox) {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onToggle(1 shl index)
                    }
                    .semantics { contentDescription = "$names${if (selected) ", selected" else ""}" },
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    label,
                    style = MaterialTheme.typography.labelLarge,
                    color = if (selected) palette.onAccent else palette.onSurfaceMuted,
                )
            }
        }
    }
}

@Composable
fun CheckBadge(checked: Boolean, modifier: Modifier = Modifier, size: Dp = 26.dp) {
    val palette = LocalMorniePalette.current
    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(if (checked) palette.mint else palette.surfaceAlt),
        contentAlignment = Alignment.Center,
    ) {
        if (checked) {
            Icon(Icons.Rounded.Check, contentDescription = null, tint = Color(0xFF24402F), modifier = Modifier.size(size * 0.62f))
        }
    }
}

@Composable
fun ProgressPill(progress: Float, modifier: Modifier = Modifier, color: Color? = null) {
    val palette = LocalMorniePalette.current
    val animated by animateFloatAsState(progress.coerceIn(0f, 1f), label = "progress")
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(10.dp)
            .clip(PillShape)
            .background(palette.surfaceAlt),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth(animated)
                .height(10.dp)
                .clip(PillShape)
                .background(color ?: palette.accent),
        )
    }
}

/** A tactile card used for large time readouts (next alarm, timer, clock). */
@Composable
fun TimeCard(
    modifier: Modifier = Modifier,
    base: Color = Cream,
    content: @Composable ColumnScope.() -> Unit,
) {
    val palette = LocalMorniePalette.current
    Column(
        modifier = modifier
            .shadow(
                elevation = if (palette.isDark) 0.dp else 9.dp,
                shape = CardShape,
                ambientColor = base.copy(alpha = 0.26f),
                spotColor = base.copy(alpha = 0.38f),
            )
            .clip(CardShape)
            .background(
                Brush.linearGradient(
                    colors = listOf(base.lighten(0.16f), base, base.darken(0.1f)),
                    start = Offset.Zero,
                    end = Offset(700f, 260f),
                ),
            )
            .then(
                if (palette.isDark) Modifier.border(1.dp, palette.highlight, CardShape) else Modifier,
            )
            .padding(20.dp),
        content = content,
    )
}

@Composable
fun ScreenHorizontalPadding(): Dp = ScreenPadding

@Composable
fun SoftDivider(modifier: Modifier = Modifier) {
    val palette = LocalMorniePalette.current
    Box(modifier.fillMaxWidth().height(1.dp).background(palette.outline))
}

@Composable
fun MornieBadge(text: String, color: Color? = null, modifier: Modifier = Modifier) {
    val palette = LocalMorniePalette.current
    Box(
        modifier = modifier
            .clip(PillShape)
            .background(color ?: palette.surfaceAlt)
            .padding(horizontal = 10.dp, vertical = 4.dp),
    ) {
        Text(text, style = MaterialTheme.typography.labelSmall, color = palette.onSurface)
    }
}

@Composable
fun OutlinedCardButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
) {
    val palette = LocalMorniePalette.current
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(CardShape)
            .background(palette.surface)
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        if (icon != null) Icon(icon, contentDescription = null, tint = palette.onSurfaceMuted, modifier = Modifier.size(20.dp))
        Text(text, style = MaterialTheme.typography.titleMedium, color = palette.onSurface, modifier = Modifier.weight(1f))
        Icon(Icons.Rounded.ChevronRight, contentDescription = null, tint = palette.onSurfaceFaint)
    }
}

@Composable
fun SoftBorderCard(
    modifier: Modifier = Modifier,
    color: Color? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val palette = LocalMorniePalette.current
    MornieCard(modifier = modifier, border = true, elevation = 0.dp, color = color ?: palette.surfaceAlt, content = content)
}

@Composable
fun AccentCard(
    modifier: Modifier = Modifier,
    base: Color = Sunshine,
    content: @Composable ColumnScope.() -> Unit,
) {
    val palette = LocalMorniePalette.current
    Column(
        modifier = modifier
            .clip(CardShape)
            .background(
                Brush.linearGradient(
                    colors = listOf(base.lighten(0.18f), base, base.darken(0.1f)),
                    start = Offset.Zero,
                    end = Offset(620f, 240f),
                ),
            )
            .padding(16.dp),
        content = content,
    )
}

@Composable
fun StatText(value: String, label: String, modifier: Modifier = Modifier) {
    val palette = LocalMorniePalette.current
    Column(modifier) {
        Text(value, style = MaterialTheme.typography.headlineMedium, color = palette.onSurface)
        Text(label, style = MaterialTheme.typography.bodySmall, color = palette.onSurfaceMuted)
    }
}

/* Re-exported so screens do not depend on Material internals. */
val MornieBorderStroke: BorderStroke
    @Composable get() = BorderStroke(1.dp, LocalMorniePalette.current.outline)
