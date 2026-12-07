package com.mornie.alarm.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color

/* Brand tokens — taken from the Figma design foundations. */
val Cream = Color(0xFFFFF5E6)
val CreamDeep = Color(0xFFF6E7D2)
val Sunshine = Color(0xFFFFD166)
val SunshineDeep = Color(0xFFF0B24A)
val Peach = Color(0xFFFFAB91)
val PeachDeep = Color(0xFFF08A6C)
val Mint = Color(0xFFB9DFC5)
val MintDeep = Color(0xFF8DC9A6)
val Lavender = Color(0xFFC8B6FF)
val LavenderDeep = Color(0xFFA88BF5)
val Midnight = Color(0xFF15151D)
val Charcoal = Color(0xFF23232E)
val Brown = Color(0xFF594439)
val BrownSoft = Color(0xFF7A6558)
val Paper = Color(0xFFFFFFFF)
val Rose = Color(0xFFE57373)
val Leaf = Color(0xFF5E9C76)

/** Adds a slight warm light direction on the same hue, as in the design. */
fun Color.lighten(amount: Float = 0.12f): Color = Color(
    red = red + (1f - red) * amount,
    green = green + (1f - green) * amount,
    blue = blue + (1f - blue) * amount,
    alpha = alpha,
)

fun Color.darken(amount: Float = 0.12f): Color = Color(
    red = red * (1f - amount),
    green = green * (1f - amount),
    blue = blue * (1f - amount),
    alpha = alpha,
)

@Immutable
data class MorniePalette(
    val isDark: Boolean,
    val background: Color,
    val backgroundAlt: Color,
    val surface: Color,
    val surfaceAlt: Color,
    val surfaceElevated: Color,
    val onSurface: Color,
    val onSurfaceMuted: Color,
    val onSurfaceFaint: Color,
    val outline: Color,
    val navSurface: Color,
    val accent: Color,
    val onAccent: Color,
    val sunshine: Color,
    val peach: Color,
    val mint: Color,
    val lavender: Color,
    val danger: Color,
    val success: Color,
    val warningSurface: Color,
)

val SunshinePalette = MorniePalette(
    isDark = false,
    background = Cream,
    backgroundAlt = Color(0xFFFFEFD8),
    surface = Paper,
    surfaceAlt = Color(0xFFFDF3E4),
    surfaceElevated = Paper,
    onSurface = Brown,
    onSurfaceMuted = BrownSoft,
    onSurfaceFaint = Color(0xFFAE9C8F),
    outline = Color(0xFFEFDFC9),
    navSurface = Paper,
    accent = SunshineDeep,
    onAccent = Color(0xFF3F3021),
    sunshine = Sunshine,
    peach = Peach,
    mint = Mint,
    lavender = Lavender,
    danger = Color(0xFFB4604E),
    success = Leaf,
    warningSurface = Color(0xFFF9C7B7),
)

val SunsetPalette = SunshinePalette.copy(
    background = Color(0xFFFFF1E8),
    backgroundAlt = Color(0xFFFFE6D8),
    surfaceAlt = Color(0xFFFFF5EE),
    outline = Color(0xFFF3DCCC),
    accent = PeachDeep,
    onAccent = Color(0xFF3E2822),
    warningSurface = Color(0xFFF8BFAC),
)

val MidnightPalette = MorniePalette(
    isDark = true,
    background = Midnight,
    backgroundAlt = Color(0xFF1B1B25),
    surface = Charcoal,
    surfaceAlt = Color(0xFF2B2B38),
    surfaceElevated = Color(0xFF2E2E3B),
    onSurface = Color(0xFFF6EFE7),
    onSurfaceMuted = Color(0xFFBDB4C8),
    onSurfaceFaint = Color(0xFF8E859B),
    outline = Color(0xFF3A3A49),
    navSurface = Charcoal,
    accent = Sunshine,
    onAccent = Color(0xFF2A2112),
    sunshine = Sunshine,
    peach = Peach,
    mint = Mint,
    lavender = Lavender,
    danger = Color(0xFFFF9A86),
    success = Color(0xFF9FD6B3),
    warningSurface = Color(0xFF4A3239),
)
