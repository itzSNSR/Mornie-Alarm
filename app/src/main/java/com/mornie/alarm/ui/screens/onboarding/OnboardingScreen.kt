package com.mornie.alarm.ui.screens.onboarding

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mornie.alarm.ui.components.MascotKind
import com.mornie.alarm.ui.components.MascotMood
import com.mornie.alarm.ui.components.MornieMascot
import com.mornie.alarm.ui.components.MornieScaffold
import com.mornie.alarm.ui.components.PillButton
import com.mornie.alarm.ui.components.PillStyle
import com.mornie.alarm.ui.components.Wordmark
import com.mornie.alarm.ui.theme.Lavender
import com.mornie.alarm.ui.theme.LocalMorniePalette
import com.mornie.alarm.ui.theme.Mint
import com.mornie.alarm.ui.theme.Peach
import com.mornie.alarm.ui.theme.Sunshine
import com.mornie.alarm.ui.theme.darken
import com.mornie.alarm.ui.theme.lighten
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowBackIosNew
import androidx.compose.material.icons.rounded.ArrowForwardIos
import com.mornie.alarm.ui.theme.MornieSpacing

/**
 * Six short introduction pages. The introduction is separate from permission setup
 * and is saved permanently when it ends or is skipped.
 */
@Composable
fun OnboardingScreen(onFinished: () -> Unit) {
    var page by rememberSaveable { mutableIntStateOf(0) }
    val palette = LocalMorniePalette.current
    val pages = remember { onboardingPages() }
    val total = pages.size

    MornieScaffold { padding ->
        LazyColumn(
            contentPadding = PaddingValues(
                start = MornieSpacing.screen,
                end = MornieSpacing.screen,
                top = padding.calculateTopPadding() + 10.dp,
                bottom = 32.dp,
            ),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Wordmark(modifier = Modifier.weight(1f))
                    if (page < total - 1) {
                        Text(
                            "Skip intro",
                            style = MaterialTheme.typography.labelLarge,
                            color = palette.onSurfaceMuted,
                            modifier = Modifier
                                .background(palette.surfaceAlt, CircleShape)
                                .clickable(onClick = onFinished)
                                .padding(horizontal = 14.dp, vertical = 8.dp),
                        )
                    }
                }
            }
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                    repeat(total) { index ->
                        val active by animateFloatAsState(
                            targetValue = if (index <= page) 1f else 0f,
                            animationSpec = tween(220),
                            label = "introProgress",
                        )
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(5.dp)
                                .background(
                                    palette.outline.copy(alpha = 1f - active * 0.55f),
                                    RoundedCornerShape(3.dp),
                                ),
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(active)
                                    .height(5.dp)
                                    .background(palette.accent, RoundedCornerShape(3.dp)),
                            )
                        }
                    }
                }
            }
            item {
                AnimatedContent(targetState = page, label = "introPage") { index ->
                    IntroPanel(pages[index], index + 1, total)
                }
            }
            item {
                PillButton(
                    text = if (page == total - 1) "Set up alarm reliability" else "Continue",
                    trailing = Icons.Rounded.ArrowForwardIos,
                    onClick = {
                        if (page == total - 1) onFinished() else page++
                    },
                )
            }
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (page > 0) {
                        Row(
                            modifier = Modifier
                                .clip(CircleShape)
                                .clickable { page-- }
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                Icons.Rounded.ArrowBackIosNew,
                                contentDescription = null,
                                tint = palette.onSurfaceMuted,
                                modifier = Modifier.size(13.dp),
                            )
                            Spacer(Modifier.width(6.dp))
                            Text("Back", style = MaterialTheme.typography.labelLarge, color = palette.onSurfaceMuted)
                        }
                    }
                }
            }
            item {
                Text(
                    if (page == total - 1) {
                        "Next, Mornie shows five required alarm settings. It does not ask for camera, activity or accessibility access here."
                    } else {
                        "No account. No ads. No tracking. Everything stays on your phone."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.onSurfaceMuted,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp),
                )
            }
        }
    }
}

@Composable
private fun IntroPanel(page: IntroPage, step: Int, total: Int) {
    val palette = LocalMorniePalette.current
    val base = page.color
    val panelStart = if (palette.isDark) base.darken(0.45f) else base.lighten(0.18f)
    val panelEnd = if (palette.isDark) base.darken(0.62f) else base.darken(0.08f)
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .shadow(
                    elevation = if (palette.isDark) 0.dp else 9.dp,
                    shape = RoundedCornerShape(34.dp),
                    ambientColor = base.copy(alpha = 0.3f),
                    spotColor = base.copy(alpha = 0.4f),
                )
                .background(Brush.linearGradient(listOf(panelStart, panelEnd)), RoundedCornerShape(34.dp))
                .padding(vertical = 24.dp, horizontal = 20.dp),
            contentAlignment = Alignment.Center,
        ) {
            Box(
                modifier = Modifier
                    .size(230.dp)
                    .background(Color.White.copy(alpha = 0.22f), CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                MornieMascot(
                    mood = page.mood,
                    kind = page.kind,
                    modifier = Modifier.size(196.dp),
                )
            }
            Text(
                "STEP $step OF $total",
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                color = if (palette.isDark) palette.onSurfaceMuted else Color(0xFF5D4231),
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .background(Color.White.copy(alpha = 0.45f), CircleShape)
                    .padding(horizontal = 10.dp, vertical = 4.dp),
            )
        }
        Spacer(Modifier.height(18.dp))
        Text(
            page.title,
            style = MaterialTheme.typography.headlineLarge,
            color = palette.onSurface,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(6.dp))
        Text(
            page.body,
            style = MaterialTheme.typography.bodyMedium,
            color = palette.onSurfaceMuted,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(horizontal = 12.dp),
        )
        Spacer(Modifier.height(12.dp))
        Text(
            page.tag,
            style = MaterialTheme.typography.labelMedium,
            color = palette.onSurface,
            modifier = Modifier
                .background(palette.surface, CircleShape)
                .padding(horizontal = 16.dp, vertical = 8.dp),
        )
    }
}

private data class IntroPage(
    val title: String,
    val body: String,
    val tag: String,
    val color: Color,
    val mood: MascotMood,
    val kind: MascotKind = MascotKind.SUN,
)

private fun onboardingPages() = listOf(
    IntroPage(
        title = "Good morning, sunshine!",
        body = "Meet Mornie, your little companion for better mornings and calmer days.",
        tag = "Your time. Your morning. Your rules.",
        color = Sunshine,
        mood = MascotMood.HAPPY,
    ),
    IntroPage(
        title = "Yours. Always.",
        body = "Every feature is free. Your mornings belong to you, not advertisers.",
        tag = "No ads · No login · No tracking",
        color = Mint,
        mood = MascotMood.CALM,
    ),
    IntroPage(
        title = "Wake up your way.",
        body = "Make alarms yours with wake-up missions, personal wallpapers and a little motivation.",
        tag = "Maths · QR · Movement · More",
        color = Peach,
        mood = MascotMood.ALARM,
    ),
    IntroPage(
        title = "Make space for what matters.",
        body = "Set a focus timer, choose distracting apps to pause, and take breaks at your own pace.",
        tag = "Focus · Pomodoro · Gentle reminders",
        color = Mint,
        mood = MascotMood.FOCUS,
    ),
    IntroPage(
        title = "A look that feels like you.",
        body = "Choose Sunshine, Sunset or Midnight. Or let Mornie follow your day automatically.",
        tag = "Themes · Mascots · Your colours",
        color = Lavender,
        mood = MascotMood.SLEEPY,
        kind = MascotKind.MOON,
    ),
    IntroPage(
        title = "Almost ready.",
        body = "One short, required setup makes sure your alarm can actually reach you when the screen is off.",
        tag = "Five essential settings · No skip",
        color = Sunshine,
        mood = MascotMood.HAPPY,
    ),
)
