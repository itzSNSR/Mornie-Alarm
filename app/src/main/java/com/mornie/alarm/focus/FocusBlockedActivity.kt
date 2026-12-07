package com.mornie.alarm.focus

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.mornie.alarm.MainActivity
import com.mornie.alarm.ui.components.MornieBackground
import com.mornie.alarm.ui.components.MornieMascot
import com.mornie.alarm.ui.components.MascotMood
import com.mornie.alarm.ui.components.PillButton
import com.mornie.alarm.ui.components.PillStyle
import com.mornie.alarm.ui.theme.MornieTheme

/** The gentle "not now" screen shown when a blocked app is opened during focus. */
class FocusBlockedActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val profile = intent.getStringExtra(EXTRA_PROFILE_NAME) ?: "This app"
        val message = intent.getStringExtra(EXTRA_MESSAGE) ?: "Make space for what matters."
        setContent {
            MornieTheme(mode = com.mornie.alarm.ui.theme.ThemeMode.SYSTEM) {
                MornieBackground {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(28.dp),
                        verticalArrangement = Arrangement.Center,
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        MornieMascot(mood = MascotMood.FOCUS, modifier = Modifier.size(172.dp))
                        Spacer(Modifier.height(18.dp))
                        Text(
                            "Stay with it.",
                            style = MaterialTheme.typography.headlineLarge,
                            textAlign = TextAlign.Center,
                        )
                        Spacer(Modifier.height(8.dp))
                        Text(
                            message,
                            style = MaterialTheme.typography.bodyLarge,
                            textAlign = TextAlign.Center,
                        )
                        Spacer(Modifier.height(8.dp))
                        Text(
                            "This app is paused until your focus session ends or you take a break.",
                            style = MaterialTheme.typography.bodyMedium,
                            textAlign = TextAlign.Center,
                        )
                        Spacer(Modifier.height(26.dp))
                        PillButton(
                            text = "Back to focus",
                            onClick = {
                                startActivity(
                                    Intent(this@FocusBlockedActivity, MainActivity::class.java).apply {
                                        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                                        putExtra(MainActivity.EXTRA_DESTINATION, "focus")
                                    },
                                )
                                finish()
                            },
                        )
                        Spacer(Modifier.height(10.dp))
                        PillButton(
                            text = "Emergency exit",
                            style = PillStyle.Ghost,
                            onClick = {
                                ContextCompat.startForegroundService(
                                    this@FocusBlockedActivity,
                                    Intent(this@FocusBlockedActivity, FocusService::class.java).apply {
                                        action = FocusService.ACTION_EMERGENCY
                                    },
                                )
                                finish()
                            },
                        )
                    }
                }
            }
        }
    }

    companion object {
        const val EXTRA_BLOCKED_PACKAGE = "blocked_package"
        const val EXTRA_PROFILE_NAME = "profile_name"
        const val EXTRA_MESSAGE = "message"
    }
}
