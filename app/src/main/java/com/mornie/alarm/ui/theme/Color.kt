package com.mornie.alarm.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color

/* Brand tokens — the Mornie palette stays warm, but text and surfaces now carry
 * enough contrast for real use. The old dark palette mixed cream into its
 * surfaces, which made lavender and mint look muddy. */
val Cream = Color(0xFFFFF6E9)
val CreamDeep = Color(0xFFFFEEDB)
val Sunshine = Color(0xFFFFD166)
val SunshineDeep = Color(0xFFF3B63F)
val Peach = Color(0xFFFFAB91)
val PeachDeep = Color(0xFFF08A6C)
val Mint = Color(0xFFB9DFC5)
val MintDeep = Color(0xFF69AE86)
val Lavender = Color(0xFFC8B6FF)
val LavenderDeep = Color(0xFF9D7FF0)
val Midnight = Color(0xFF121219)
val Charcoal = Color(0xFF1F1F2B)
val Brown = Color(0xFF49372B)
val BrownSoft = Color(0xFF75604F)
val Paper = Color(0xFFFFFFFF)
val Rose = Color(0xFFE57373)
val Leaf = Color(0xFF4F8A66)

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
    /** Warm light that catches the top-left edge of a raised surface. */
    val highlight: Color,
    /** Diffused shadow. Transparent in dark mode, where a soft border does the work. */
    val shadow: Color,
)

val SunshinePalette = MorniePalette(
    isDark = false,
    background = Cream,
    backgroundAlt = Color(0xFFFFEFD9),
    surface = Paper,
    surfaceAlt = Color(0xFFFFF8EE),
    surfaceElevated = Paper,
    onSurface = Brown,
    onSurfaceMuted = BrownSoft,
    onSurfaceFaint = Color(0xFF9B8877),
    outline = Color(0xFFEBD9C2),
    navSurface = Color(0xFFFFFCF6),
    accent = SunshineDeep,
    onAccent = Color(0xFF3A2A10),
    sunshine = Sunshine,
    peach = Peach,
    mint = Mint,
    lavender = Lavender,
    danger = Color(0xFFB4523E),
    success = Leaf,
    warningSurface = Color(0xFFFFDDD0),
    highlight = Color(0xFFFFFFFF),
    shadow = Color(0x335A4030),
)

val SunsetPalette = SunshinePalette.copy(
    background = Color(0xFFFFF2E9),
    backgroundAlt = Color(0xFFFFE7D9),
    surfaceAlt = Color(0xFFFFF6F0),
    outline = Color(0xFFF2D8C7),
    accent = PeachDeep,
    onAccent = Color(0xFF3B241D),
    warningSurface = Color(0xFFFFD2C2),
    shadow = Color(0x33A05A40),
)

val MidnightPalette = MorniePalette(
    isDark = true,
    background = Midnight,
    backgroundAlt = Color(0xFF181822),
    surface = Charcoal,
    surfaceAlt = Color(0xFF2A2A37),
    surfaceElevated = Color(0xFF333341),
    onSurface = Color(0xFFFAF3E9),
    onSurfaceMuted = Color(0xFFCBC2D4),
    onSurfaceFaint = Color(0xFF9C92A8),
    outline = Color(0xFF3D3D4E),
    navSurface = Color(0xFF23232F),
    accent = Sunshine,
    onAccent = Color(0xFF2A2112),
    sunshine = Sunshine,
    peach = Peach,
    mint = Mint,
    lavender = Color(0xFFD0C2FF),
    danger = Color(0xFFFF9A86),
    success = Color(0xFF9FD6B3),
    warningSurface = Color(0xFF49313A),
    highlight = Color(0x1FFFFFFF),
    shadow = Color.Transparent,
)
