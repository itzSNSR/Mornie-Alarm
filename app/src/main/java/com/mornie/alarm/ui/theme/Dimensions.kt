package com.mornie.alarm.ui.theme

import androidx.compose.ui.unit.dp

object MinimumTapTarget {
    val min = 48.dp
    fun min(max: androidx.compose.ui.unit.Dp): androidx.compose.ui.unit.Dp = if (max < min) min else max
}

/** One spacing scale for every screen. */
object MornieSpacing {
    val xxs = 4.dp
    val xs = 6.dp
    val sm = 10.dp
    val md = 14.dp
    val lg = 20.dp
    val xl = 26.dp
    val xxl = 34.dp
    val screen = 20.dp
    /** Space that the floating navigation needs under scrolling content. */
    val navClearance = 128.dp
}

object MornieRadius {
    val chipPercent = 50
    val small = 16.dp
    val medium = 22.dp
    val card = 26.dp
    val large = 32.dp
    val sheet = 30.dp
}

/** Soft, diffused depth. Dark mode uses borders and surface steps instead of shadow. */
object MornieElevation {
    val flat = 0.dp
    val chip = 1.dp
    val card = 3.dp
    val raised = 6.dp
    val floating = 14.dp
    val modal = 22.dp
}

object MornieMotion {
    const val pressIn = 90
    const val pressOut = 150
    const val switch = 220
    const val tab = 260
    const val screen = 300
    const val celebration = 650
}
