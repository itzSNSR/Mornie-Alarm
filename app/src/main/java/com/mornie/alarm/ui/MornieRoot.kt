package com.mornie.alarm.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.navigation.compose.rememberNavController
import com.mornie.alarm.core.LocalAppContainer
import com.mornie.alarm.data.UserSettings
import com.mornie.alarm.ui.nav.MornieNavHost
import com.mornie.alarm.ui.nav.Routes
import com.mornie.alarm.ui.screens.onboarding.OnboardingScreen
import kotlinx.coroutines.launch
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.remember

@Composable
fun MornieRoot(
    settings: UserSettings,
    pendingRoute: String?,
    pendingAlarmId: Long?,
    onRouteConsumed: () -> Unit,
) {
    val container = LocalAppContainer.current
    val scope = rememberCoroutineScope()
    var onboardingDone by rememberSaveable { mutableStateOf(settings.onboardingComplete) }
    val navController = rememberNavController()

    LaunchedEffect(pendingRoute, pendingAlarmId) {
        if (onboardingDone && (pendingRoute != null || pendingAlarmId != null)) {
            val route = pendingRoute
            when {
                route == "alarm" && pendingAlarmId != null -> navController.navigate(Routes.alarmEditor(pendingAlarmId))
                route != null && route in knownTopDestinations -> navController.navigate(route) {
                    launchSingleTop = true
                }
                route != null -> navController.navigate(route) { launchSingleTop = true }
            }
            onRouteConsumed()
        }
    }

    if (!onboardingDone) {
        OnboardingScreen(
            onFinished = {
                onboardingDone = true
                scope.launch { container.settings.setOnboardingComplete(true) }
            },
        )
        return
    }

    MornieNavHost(navController = navController)
}

private val knownTopDestinations = setOf(
    Routes.ALARMS,
    Routes.WORLD,
    Routes.TIMER,
    Routes.STOPWATCH,
    Routes.FOCUS,
    Routes.MORE,
    Routes.SETTINGS,
    Routes.HABITS,
    Routes.MOTIVATION,
    Routes.BEDTIME,
    Routes.POMODORO,
)
