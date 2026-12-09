package com.mornie.alarm.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.navigation.compose.rememberNavController
import com.mornie.alarm.core.AlarmPermissions
import com.mornie.alarm.core.AlarmReadiness
import com.mornie.alarm.core.LocalAppContainer
import com.mornie.alarm.data.UserSettings
import com.mornie.alarm.ui.nav.MornieNavHost
import com.mornie.alarm.ui.nav.Routes
import com.mornie.alarm.ui.screens.onboarding.OnboardingScreen
import com.mornie.alarm.ui.screens.setup.AlarmSetupScreen
import kotlinx.coroutines.launch

@Composable
fun MornieRoot(
    settings: UserSettings,
    pendingRoute: String?,
    pendingAlarmId: Long?,
    onRouteConsumed: () -> Unit,
) {
    val container = LocalAppContainer.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val navController = rememberNavController()

    // The persisted flag is the source of truth. The local flag only prevents a
    // one-frame flash while the DataStore write finishes.
    var finishedThisSession by rememberSaveable { mutableStateOf(false) }
    var permissionRefresh by remember { mutableIntStateOf(0) }

    LifecycleResumeEffect(Unit) {
        permissionRefresh++
        onPauseOrDispose { }
    }

    val readiness = remember(permissionRefresh, settings.onboardingComplete) {
        AlarmPermissions.evaluate(context)
    }

    if (!settings.onboardingComplete) {
        if (!finishedThisSession) {
            OnboardingScreen(
                onFinished = {
                    finishedThisSession = true
                    scope.launch { container.settings.setOnboardingComplete(true) }
                },
            )
        } else {
            // The intro just ended. Do not flash the main screen while the
            // DataStore write lands; the normal splash covers this short gap.
            com.mornie.alarm.ui.MornieSplashScreen()
        }
        return
    }

    if (!readiness.ready) {
        AlarmSetupScreen(onContinue = { permissionRefresh++ })
        return
    }

    LaunchedEffect(pendingRoute, pendingAlarmId, settings.onboardingComplete, readiness.ready) {
        if (settings.onboardingComplete && readiness.ready && (pendingRoute != null || pendingAlarmId != null)) {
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
