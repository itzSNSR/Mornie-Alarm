package com.mornie.alarm.ui.nav

import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.navArgument
import com.mornie.alarm.ui.components.MornieBottomBar
import com.mornie.alarm.ui.screens.AboutScreen
import com.mornie.alarm.ui.screens.AlarmEditorScreen
import com.mornie.alarm.ui.screens.AlarmHistoryScreen
import com.mornie.alarm.ui.screens.AlarmHomeScreen
import com.mornie.alarm.ui.screens.AppearanceScreen
import com.mornie.alarm.ui.screens.BackupScreen
import com.mornie.alarm.ui.screens.BedtimeScreen
import com.mornie.alarm.ui.screens.CodesScreen
import com.mornie.alarm.ui.screens.FocusScreen
import com.mornie.alarm.ui.screens.HabitEditorScreen
import com.mornie.alarm.ui.screens.HabitsScreen
import com.mornie.alarm.ui.screens.LicensesScreen
import com.mornie.alarm.ui.screens.MediaScreen
import com.mornie.alarm.ui.screens.MoreScreen
import com.mornie.alarm.ui.screens.MotivationScreen
import com.mornie.alarm.ui.screens.PermissionsScreen
import com.mornie.alarm.ui.screens.PomodoroScreen
import com.mornie.alarm.ui.screens.PrivacyScreen
import com.mornie.alarm.ui.screens.SettingsScreen
import com.mornie.alarm.ui.screens.StopwatchScreen
import com.mornie.alarm.ui.screens.TimerScreen
import com.mornie.alarm.ui.screens.UpdatesScreen
import com.mornie.alarm.ui.screens.WidgetGuideScreen
import com.mornie.alarm.ui.screens.WorldClockScreen

@Composable
fun MornieNavHost(navController: NavHostController) {
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route
    val showBottomBar = currentRoute in Routes.bottomDestinations

    Box(Modifier.fillMaxSize()) {
        NavHost(
            navController = navController,
            startDestination = Routes.ALARMS,
            modifier = Modifier.fillMaxSize(),
            enterTransition = { fadeIn(tween(220)) },
            exitTransition = { fadeOut(tween(160)) },
            popEnterTransition = { fadeIn(tween(200)) },
            popExitTransition = { fadeOut(tween(160)) },
        ) {
            composable(Routes.ALARMS) {
                AlarmHomeScreen(
                    onOpenEditor = { id -> navController.navigate(Routes.alarmEditor(id)) },
                    onOpenSettings = { navController.navigate(Routes.SETTINGS) },
                    onOpenMore = { navController.navigate(Routes.MORE) },
                    onOpenPermissions = { navController.navigate(Routes.PERMISSIONS) },
                    onOpenHistory = { navController.navigate(Routes.HISTORY) },
                )
            }
            composable(Routes.WORLD) { WorldClockScreen(onOpenSettings = { navController.navigate(Routes.SETTINGS) }) }
            composable(Routes.TIMER) { TimerScreen() }
            composable(Routes.STOPWATCH) { StopwatchScreen() }
            composable(Routes.FOCUS) {
                FocusScreen(onNavigate = { navController.navigate(it) })
            }
            composable(Routes.MORE) {
                MoreScreen(
                    onNavigate = { route ->
                        if (route in Routes.bottomDestinations) {
                            navController.navigate(route) { popUpTo(Routes.ALARMS) { inclusive = false }; launchSingleTop = true }
                        } else {
                            navController.navigate(route)
                        }
                    },
                    onBack = { navController.popBackStack() },
                )
            }
            composable(Routes.HABITS) {
                HabitsScreen(
                    onBack = { navController.popBackStack() },
                    onOpenEditor = { id -> navController.navigate(Routes.habitEditor(id)) },
                )
            }
            composable(Routes.SETTINGS) {
                SettingsScreen(
                    onBack = { navController.popBackStack() },
                    onNavigate = { navController.navigate(it) },
                )
            }
            composable(Routes.APPEARANCE) { AppearanceScreen(onBack = { navController.popBackStack() }) }
            composable(Routes.PERMISSIONS) { PermissionsScreen(onBack = { navController.popBackStack() }) }
            composable(Routes.BACKUP) { BackupScreen(onBack = { navController.popBackStack() }) }
            composable(Routes.UPDATES) { UpdatesScreen(onBack = { navController.popBackStack() }) }
            composable(Routes.ABOUT) {
                AboutScreen(
                    onBack = { navController.popBackStack() },
                    onNavigate = { navController.navigate(it) },
                )
            }
            composable(Routes.PRIVACY) { PrivacyScreen(onBack = { navController.popBackStack() }) }
            composable(Routes.LICENSES) { LicensesScreen(onBack = { navController.popBackStack() }) }
            composable(Routes.CODES) { CodesScreen(onBack = { navController.popBackStack() }) }
            composable(Routes.MOTIVATION) { MotivationScreen(onBack = { navController.popBackStack() }) }
            composable(Routes.BEDTIME) { BedtimeScreen(onBack = { navController.popBackStack() }) }
            composable(Routes.POMODORO) { PomodoroScreen(onBack = { navController.popBackStack() }) }
            composable(Routes.WIDGET_GUIDE) { WidgetGuideScreen(onBack = { navController.popBackStack() }) }
            composable(Routes.HISTORY) { AlarmHistoryScreen(onBack = { navController.popBackStack() }) }
            composable(Routes.MEDIA) { MediaScreen(onBack = { navController.popBackStack() }) }
            composable(Routes.ONBOARDING) {
                com.mornie.alarm.ui.screens.onboarding.OnboardingScreen(
                    onFinished = { navController.popBackStack() },
                )
            }

            composable(
                route = Routes.ALARM_EDITOR,
                arguments = listOf(navArgument("id") { type = NavType.LongType; defaultValue = -1L }),
            ) { entry ->
                val id = entry.arguments?.getLong("id") ?: -1L
                AlarmEditorScreen(
                    alarmId = id.takeIf { it > 0 },
                    onBack = { navController.popBackStack() },
                    onOpenHabits = { navController.navigate(Routes.HABITS) },
                )
            }
            composable(
                route = Routes.HABIT_EDITOR,
                arguments = listOf(navArgument("id") { type = NavType.LongType; defaultValue = -1L }),
            ) { entry ->
                val id = entry.arguments?.getLong("id") ?: -1L
                HabitEditorScreen(habitId = id.takeIf { it > 0 }, onBack = { navController.popBackStack() })
            }
            composable(
                route = Routes.FOCUS_PROFILE,
                arguments = listOf(navArgument("id") { type = NavType.LongType; defaultValue = -1L }),
            ) { entry ->
                val id = entry.arguments?.getLong("id") ?: -1L
                com.mornie.alarm.ui.screens.FocusProfileScreen(
                    profileId = id.takeIf { it > 0 },
                    onBack = { navController.popBackStack() },
                )
            }
        }
        MornieBottomBar(
            modifier = Modifier.align(Alignment.BottomCenter),
            currentRoute = currentRoute,
            onNavigate = { route ->
                navController.navigate(route) {
                    popUpTo(Routes.ALARMS) { saveState = true; inclusive = false }
                    launchSingleTop = true
                    restoreState = true
                }
            },
            hidden = !showBottomBar,
        )
    }
}
