package com.mornie.alarm.ui.util

import android.text.format.DateFormat
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import com.mornie.alarm.data.UserSettings

@Composable
fun rememberIs24Hour(settings: UserSettings): Boolean {
    val context = LocalContext.current
    return remember(settings.timeFormat, context) {
        when (settings.timeFormat) {
            "24" -> true
            "12" -> false
            else -> DateFormat.is24HourFormat(context)
        }
    }
}

fun greetingForHour(hour: Int): String = when {
    hour < 12 -> "Good morning!"
    hour < 17 -> "Good afternoon!"
    else -> "Good evening!"
}
