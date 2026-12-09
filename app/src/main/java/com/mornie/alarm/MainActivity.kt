package com.mornie.alarm

import android.content.Intent
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import com.mornie.alarm.alarm.ActiveRingStore
import com.mornie.alarm.alarm.RingService
import com.mornie.alarm.core.LocalAppContainer
import com.mornie.alarm.data.UserSettings
import com.mornie.alarm.ui.MornieRoot
import com.mornie.alarm.ui.MornieSplashScreen
import com.mornie.alarm.ui.theme.MornieTheme
import com.mornie.alarm.ui.theme.ThemeMode
import com.mornie.alarm.ui.theme.ThemeSchedule
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {

    private val pendingRoute = MutableStateFlow<String?>(null)
    private val pendingAlarmId = MutableStateFlow<Long?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setTheme(R.style.Theme_Mornie)
        enableEdgeToEdge()
        val container = (application as MornieApp).container
        handleIntent(intent)
        restoreActiveRing()
        setContent {
            // null means "preferences have not loaded yet". We must not decide
            // between onboarding and the main screen before this arrives.
            val settingsState by container.settings.settings
                .collectAsStateWithLifecycle<UserSettings?>(initialValue = null)
            val settings = settingsState
            val route by pendingRoute.collectAsStateWithLifecycle()
            val alarmId by pendingAlarmId.collectAsStateWithLifecycle()
            val view = LocalView.current
            val systemDark = isSystemInDarkThemeSafe()
            val paletteDark = when (settings?.themeMode) {
                ThemeMode.MIDNIGHT.name -> true
                ThemeMode.SYSTEM.name, null -> systemDark
                else -> false
            }
            LaunchedEffect(paletteDark, view) {
                val window = (view.context as? android.app.Activity)?.window ?: return@LaunchedEffect
                val controller = WindowCompat.getInsetsController(window, view)
                controller.isAppearanceLightStatusBars = !paletteDark
                controller.isAppearanceLightNavigationBars = !paletteDark
                if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
                    window.statusBarColor = android.graphics.Color.TRANSPARENT
                    window.navigationBarColor = android.graphics.Color.TRANSPARENT
                }
            }
            MornieTheme(
                mode = settings?.themeMode?.toThemeMode() ?: ThemeMode.SYSTEM,
                reduceMotion = settings?.reduceMotion ?: false,
                schedule = ThemeSchedule(
                    sunshineStartHour = settings?.autoThemeSunshineHour ?: 6,
                    sunsetStartHour = settings?.autoThemeSunsetHour ?: 17,
                    midnightStartHour = settings?.autoThemeMidnightHour ?: 20,
                ),
                accentChoice = settings?.primaryColor ?: "sunshine",
                fontScale = settings?.fontSize ?: 1f,
            ) {
                CompositionLocalProvider(LocalAppContainer provides container) {
                    if (settings == null) {
                        MornieSplashScreen()
                    } else {
                        MornieRoot(
                            settings = settings,
                            pendingRoute = route,
                            pendingAlarmId = alarmId,
                            onRouteConsumed = {
                                pendingRoute.value = null
                                pendingAlarmId.value = null
                            },
                        )
                    }
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleIntent(intent)
    }

    private fun handleIntent(intent: Intent?) {
        if (intent == null) return
        when (intent.action) {
            Intent.ACTION_VIEW -> {
                val data = intent.data?.toString() ?: return
                val route = data.removePrefix("mornie://").trim('/')
                if (route.isNotBlank()) pendingRoute.value = route
            }
            else -> {
                val destination = intent.getStringExtra(EXTRA_DESTINATION)
                if (!destination.isNullOrBlank()) pendingRoute.value = destination
                val alarmId = intent.getLongExtra(EXTRA_ALARM_ID, -1L)
                if (alarmId > 0) pendingAlarmId.value = alarmId
            }
        }
    }

    private fun restoreActiveRing() {
        val active = ActiveRingStore.active(this) ?: return
        lifecycleScope.launch {
            runCatching {
                androidx.core.content.ContextCompat.startForegroundService(
                    this@MainActivity,
                    Intent(this@MainActivity, RingService::class.java).apply {
                        action = RingService.ACTION_RESTORE_RING
                        putExtra(RingService.EXTRA_ALARM_ID, active.first)
                        putExtra(RingService.EXTRA_SCHEDULED_AT, active.second)
                    },
                )
            }
        }
    }

    private fun isSystemInDarkThemeSafe(): Boolean {
        val nightMode = resources.configuration.uiMode and android.content.res.Configuration.UI_MODE_NIGHT_MASK
        return nightMode == android.content.res.Configuration.UI_MODE_NIGHT_YES
    }

    companion object {
        const val EXTRA_DESTINATION = "destination"
        const val EXTRA_ALARM_ID = "alarm_id"
    }
}

private fun String.toThemeMode(): ThemeMode = runCatching { ThemeMode.valueOf(this) }.getOrDefault(ThemeMode.SYSTEM)
