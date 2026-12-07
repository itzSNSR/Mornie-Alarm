package com.mornie.alarm.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.AvTimer
import androidx.compose.material.icons.rounded.CenterFocusStrong
import androidx.compose.material.icons.rounded.HourglassBottom
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mornie.alarm.ui.nav.Routes
import com.mornie.alarm.ui.theme.LocalMorniePalette
import com.mornie.alarm.ui.theme.MinimumTapTarget
import com.mornie.alarm.ui.theme.PillShape

private data class BottomDestination(val route: String, val label: String, val icon: ImageVector)

private val destinations = listOf(
    BottomDestination(Routes.ALARMS, "Alarm", Icons.Rounded.Alarm),
    BottomDestination(Routes.WORLD, "World", Icons.Rounded.Public),
    BottomDestination(Routes.TIMER, "Timer", Icons.Rounded.HourglassBottom),
    BottomDestination(Routes.STOPWATCH, "Stopwatch", Icons.Rounded.AvTimer),
    BottomDestination(Routes.FOCUS, "Focus", Icons.Rounded.CenterFocusStrong),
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
    Box(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 16.dp, vertical = 10.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .shadow(8.dp, PillShape, ambientColor = Color(0x1A5A4030), spotColor = Color(0x1F5A4030))
                .background(palette.navSurface, PillShape)
                .padding(horizontal = 6.dp, vertical = 7.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            destinations.forEach { destination ->
                val selected = currentRoute == destination.route
                BottomItem(
                    destination = destination,
                    selected = selected,
                    onClick = { onNavigate(destination.route) },
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

@Composable
private fun BottomItem(
    destination: BottomDestination,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = LocalMorniePalette.current
    val background by animateColorAsState(
        targetValue = if (selected) palette.accent else Color.Transparent,
        label = "navBackground",
    )
    val contentColor by animateColorAsState(
        targetValue = if (selected) palette.onAccent else palette.onSurfaceMuted,
        label = "navContent",
    )
    val circleSize by animateDpAsState(if (selected) 34.dp else 30.dp, label = "navCircle")
    Column(
        modifier = modifier
            .clickable(role = Role.Tab, onClick = onClick)
            .padding(vertical = 2.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            modifier = Modifier
                .size(MinimumTapTarget.min(46.dp))
                .background(Color.Transparent, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Box(
                modifier = Modifier
                    .size(circleSize)
                    .background(background, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    destination.icon,
                    contentDescription = destination.label,
                    tint = contentColor,
                    modifier = Modifier.size(19.dp),
                )
            }
        }
        Text(
            destination.label,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, fontWeight = FontWeight.Bold),
            color = contentColor,
            maxLines = 1,
            overflow = TextOverflow.Clip,
        )
        Spacer(Modifier.height(2.dp))
    }
}
