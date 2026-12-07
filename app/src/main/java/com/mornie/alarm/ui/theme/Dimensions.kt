package com.mornie.alarm.ui.theme

import androidx.compose.ui.unit.dp

object MinimumTapTarget {
    val min = 48.dp
    fun min(max: androidx.compose.ui.unit.Dp): androidx.compose.ui.unit.Dp = if (max < min) min else max
}
