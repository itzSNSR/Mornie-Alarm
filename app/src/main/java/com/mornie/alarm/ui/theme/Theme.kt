package com.mornie.alarm.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import java.time.LocalTime

enum class ThemeMode { SYSTEM, SUNSHINE, SUNSET, MIDNIGHT, AUTO }

@Immutable
data class ThemeSchedule(
    val sunshineStartHour: Int = 6,
    val sunsetStartHour: Int = 17,
    val midnightStartHour: Int = 20,
)

/**
 * Resolves the palette that should be used. [AUTO] follows a fixed, user-editable
 * day cycle; it never depends on the network.
 */
fun resolveThemeMode(
    mode: ThemeMode,
    systemDark: Boolean,
    time: LocalTime,
    schedule: ThemeSchedule = ThemeSchedule(),
): ThemeMode {
    return when (mode) {
        ThemeMode.SYSTEM -> if (systemDark) ThemeMode.MIDNIGHT else ThemeMode.SUNSHINE
        ThemeMode.AUTO -> {
            val hour = time.hour
            when {
                hour >= schedule.sunshineStartHour && hour < schedule.sunsetStartHour -> ThemeMode.SUNSHINE
                hour >= schedule.sunsetStartHour && hour < schedule.midnightStartHour -> ThemeMode.SUNSET
                else -> ThemeMode.MIDNIGHT
            }
        }
        else -> mode
    }
}

fun paletteFor(mode: ThemeMode, systemDark: Boolean): MorniePalette = when (mode) {
    ThemeMode.MIDNIGHT -> MidnightPalette
    ThemeMode.SUNSET -> SunsetPalette
    ThemeMode.SYSTEM -> if (systemDark) MidnightPalette else SunshinePalette
    else -> SunshinePalette
}

val LocalMorniePalette = staticCompositionLocalOf { SunshinePalette }
val LocalReducedMotion = staticCompositionLocalOf { false }

private fun MorniePalette.toColorScheme() = if (isDark) {
    darkColorScheme(
        primary = accent,
        onPrimary = onAccent,
        secondary = peach,
        onSecondary = Midnight,
        tertiary = lavender,
        onTertiary = Midnight,
        background = background,
        onBackground = onSurface,
        surface = surface,
        onSurface = onSurface,
        surfaceVariant = surfaceAlt,
        onSurfaceVariant = onSurfaceMuted,
        outline = outline,
        error = danger,
    )
} else {
    lightColorScheme(
        primary = accent,
        onPrimary = onAccent,
        secondary = peach,
        onSecondary = Brown,
        tertiary = lavender,
        onTertiary = Brown,
        background = background,
        onBackground = onSurface,
        surface = surface,
        onSurface = onSurface,
        surfaceVariant = surfaceAlt,
        onSurfaceVariant = onSurfaceMuted,
        outline = outline,
        error = danger,
    )
}

@Composable
fun MornieTheme(
    mode: ThemeMode = ThemeMode.SYSTEM,
    reduceMotion: Boolean = false,
    schedule: ThemeSchedule = ThemeSchedule(),
    accentChoice: String = "sunshine",
    fontScale: Float = 1f,
    content: @Composable () -> Unit,
) {
    val systemDark = isSystemInDarkTheme()
    val resolved = resolveThemeMode(mode, systemDark, LocalTime.now(), schedule)
    val palette = paletteFor(resolved, systemDark).withAccent(accentChoice)
    val typography = MornieTypography.withScale(fontScale.coerceIn(0.8f, 1.4f))

    CompositionLocalProvider(
        LocalMorniePalette provides palette,
        LocalReducedMotion provides reduceMotion,
        androidx.compose.material3.LocalContentColor provides palette.onSurface,
    ) {
        MaterialTheme(
            colorScheme = palette.toColorScheme(),
            typography = typography,
            content = content,
        )
    }
}

private fun MorniePalette.withAccent(choice: String): MorniePalette {
    val accent = when (choice) {
        "peach" -> Peach
        "mint" -> Mint
        "lavender" -> Lavender
        else -> Sunshine
    }
    return copy(
        accent = accent,
        onAccent = if (isDark) Color(0xFF241D14) else Color(0xFF3F3021),
    )
}

private fun Typography.withScale(scale: Float): Typography {
    fun TextStyle.scaled(): TextStyle = copy(fontSize = fontSize * scale, lineHeight = lineHeight * scale)
    return Typography(
        displayLarge = displayLarge.scaled(),
        displayMedium = displayMedium.scaled(),
        displaySmall = displaySmall.scaled(),
        headlineLarge = headlineLarge.scaled(),
        headlineMedium = headlineMedium.scaled(),
        headlineSmall = headlineSmall.scaled(),
        titleLarge = titleLarge.scaled(),
        titleMedium = titleMedium.scaled(),
        titleSmall = titleSmall.scaled(),
        bodyLarge = bodyLarge.scaled(),
        bodyMedium = bodyMedium.scaled(),
        bodySmall = bodySmall.scaled(),
        labelLarge = labelLarge.scaled(),
        labelMedium = labelMedium.scaled(),
        labelSmall = labelSmall.scaled(),
    )
}

/** Convenience access to the Mornie token set from screens. */
object MornieThemeTokens {
    val palette: MorniePalette
        @Composable get() = LocalMorniePalette.current
}

val AccentSunshine: Color = Sunshine
