package com.mornie.alarm.core

import androidx.compose.runtime.staticCompositionLocalOf

val LocalAppContainer = staticCompositionLocalOf<AppContainer> {
    error("AppContainer must be provided by MainActivity")
}
