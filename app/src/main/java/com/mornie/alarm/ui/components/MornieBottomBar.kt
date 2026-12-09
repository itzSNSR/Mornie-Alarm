package com.mornie.alarm.ui.components

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.CenterFocusStrong
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.HourglassBottom
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mornie.alarm.ui.nav.Routes
import com.mornie.alarm.ui.theme.LocalMorniePalette
import com.mornie.alarm.ui.theme.MornieElevation
import com.mornie.alarm.ui.theme.MornieMotion
import com.mornie.alarm.ui.theme.darken
import com.mornie.alarm.ui.theme.lighten

private data class BottomDestination(val route: String, val label: String, val icon: ImageVector)

private val destinations = listOf(
    BottomDestination(Routes.ALARMS, "Alarm", Icons.Rounded.Alarm),
    BottomDestination(Routes.WORLD, "World", Icons.Rounded.Public),
    BottomDestination(Routes.TIMER, "Timer", Icons.Rounded.HourglassBottom),
    BottomDestination(Routes.FOCUS, "Focus", Icons.Rounded.CenterFocusStrong),
    BottomDestination(Routes.MORE, "More", Icons.Rounded.GridView),
)

@Composable
fun MornieBottomBar(
    currentRoute: String?,
    onNavigate: (String) -> Unit,
    modifier: Modifier = Modifier,
    hidden: Boolean = false,
) {
    if (hidden) return
    val palette = LocalMorniePalette.current
    val haptics = LocalHapticFeedback.current
    Box(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 18.dp, vertical = 10.dp),
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .shadow(
                    elevation = if (palette.isDark) 0.dp else MornieElevation.floating,
                    shape = PillShape,
                    ambientColor = palette.shadow.copy(alpha = 0.22f),
                    spotColor = palette.shadow.copy(alpha = 0.32f),
                )
                .clip(PillShape)
                .background(
                    Brush.verticalGradient(
                        listOf(
                            palette.navSurface.lighten(if (palette.isDark) 0.05f else 0.0f),
                            palette.navSurface,
                            if (palette.isDark) palette.navSurface.darken(0.08f) else palette.navSurface,
                        ),
                    ),
                )
                .border(
                    1.dp,
                    if (palette.isDark) palette.outline.copy(alpha = 0.85f) else Color.White.copy(alpha = 0.9f),
                    PillShape,
                )
                .padding(horizontal = 6.dp, vertical = 6.dp),
        ) {
            val selectedIndex = destinations.indexOfFirst { it.route == currentRoute }
                .let { if (it < 0) 0 else it }
            val slot = maxWidth / destinations.size
            val indicatorOffset by animateDpAsState(
                targetValue = slot * selectedIndex,
                animationSpec = spring(dampingRatio = 0.78f, stiffness = 340f),
                label = "navIndicator",
            )
            Box(
                modifier = Modifier
                    .offset(x = indicatorOffset)
                    .width(slot)
                    .height(56.dp)
                    .padding(horizontal = 3.dp)
                    .clip(PillShape)
                    .background(
                        if (palette.isDark) {
                            Brush.verticalGradient(
                                listOf(palette.accent.copy(alpha = 0.24f), palette.accent.copy(alpha = 0.13f)),
                            )
                        } else {
                            Brush.verticalGradient(
                                listOf(palette.accent.copy(alpha = 0.34f), palette.accent.copy(alpha = 0.2f)),
                            )
                        },
                    )
                    .border(1.dp, palette.accent.copy(alpha = 0.45f), PillShape),
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                destinations.forEach { destination ->
                    val selected = destination.route == currentRoute ||
                        (currentRoute == Routes.MORE && destination.route == Routes.MORE)
                    val iconScale by animateFloatAsState(
                        targetValue = if (selected) 1.1f else 1f,
                        animationSpec = spring(dampingRatio = 0.55f, stiffness = 500f),
                        label = "navIconScale",
                    )
                    Column(
                        modifier = Modifier
                            .width(slot)
                            .height(56.dp)
                            .clip(PillShape)
                            .clickable(role = Role.Tab) {
                                if (!selected) {
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onNavigate(destination.route)
                                }
                            },
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                    ) {
                        Icon(
                            destination.icon,
                            contentDescription = destination.label,
                            tint = if (selected) palette.onSurface else palette.onSurfaceMuted,
                            modifier = Modifier
                                .size(21.dp)
                                .graphicsLayer {
                                    scaleX = iconScale
                                    scaleY = iconScale
                                },
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            destination.label,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 10.sp,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
                            ),
                            color = if (selected) palette.onSurface else palette.onSurfaceMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Clip,
                        )
                    }
                }
            }
        }
    }
}
