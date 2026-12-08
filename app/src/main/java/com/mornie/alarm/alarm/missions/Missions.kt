package com.mornie.alarm.alarm.missions

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.mornie.alarm.core.AppContainer
import com.mornie.alarm.data.MissionConfig
import com.mornie.alarm.data.MissionDifficulty
import com.mornie.alarm.data.MissionType
import com.mornie.alarm.ui.components.MornieCard
import com.mornie.alarm.ui.components.MornieTextField
import com.mornie.alarm.ui.components.PillButton
import com.mornie.alarm.ui.components.PillStyle
import com.mornie.alarm.ui.components.ProgressPill
import com.mornie.alarm.ui.theme.LocalMorniePalette
import com.mornie.alarm.ui.theme.Lavender
import com.mornie.alarm.ui.theme.Mint
import com.mornie.alarm.ui.theme.Peach
import com.mornie.alarm.ui.theme.Sunshine
import kotlinx.coroutines.delay
import kotlin.math.abs
import kotlin.math.sqrt
import kotlin.random.Random

private val missionNames = mapOf(
    MissionType.MATH to "Mathematics",
    MissionType.SHAKE to "Shake",
    MissionType.QR to "QR / barcode",
    MissionType.PHOTO to "Photo",
    MissionType.MEMORY to "Memory",
    MissionType.TYPING to "Typing",
    MissionType.STEP to "Steps",
    MissionType.COLOR to "Colour match",
    MissionType.EMOJI to "Emoji match",
    MissionType.SIMON to "Simon says",
    MissionType.PUZZLE to "Slide puzzle",
    MissionType.DANCE to "Dance",
    MissionType.MOTIVATION to "Morning reading",
    MissionType.CUSTOM to "Custom task",
    MissionType.RANDOM to "Random",
)

fun resolveMissions(configured: List<MissionConfig>): List<MissionConfig> {
    val enabled = configured.filter { it.enabled && it.typeEnum != MissionType.RANDOM }
    if (enabled.none { it.typeEnum == MissionType.RANDOM }) return enabled
    val fallback = enabled.ifEmpty {
        listOf(MissionConfig(type = MissionType.MATH.name, difficulty = MissionDifficulty.MEDIUM.name, amount = 2))
    }
    val randomPicks = configured.filter { it.enabled && it.typeEnum == MissionType.RANDOM }
    val chosen = fallback.randomOrNull() ?: fallback.first()
    return (enabled + List(randomPicks.size.coerceAtLeast(1)) { chosen }).distinctBy { it.type + it.text + it.amount }
}

@Composable
fun MissionGate(
    missions: List<MissionConfig>,
    container: AppContainer,
    is24Hour: Boolean,
    onAllComplete: () -> Unit,
    onEmergency: () -> Unit,
    title: String,
) {
    val palette = LocalMorniePalette.current
    val resolved = remember(missions) {
        resolveMissions(missions).ifEmpty {
            listOf(MissionConfig(type = MissionType.MATH.name, amount = 2))
        }
    }
    var index by remember { mutableIntStateOf(0) }
    var useAlternative by remember { mutableStateOf(false) }

    LaunchedEffect(index) {
        if (index >= resolved.size) onAllComplete()
    }
    if (index >= resolved.size) return
    val config = resolved[index]

    Column(modifier = Modifier.fillMaxSize().padding(20.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(
                    title.ifBlank { "Wake up" },
                    style = MaterialTheme.typography.labelMedium,
                    color = palette.onSurfaceMuted,
                )
                Text(
                    "Mission ${index + 1} of ${resolved.size} · ${if (useAlternative) "Alternative" else missionNames[config.typeEnum]}",
                    style = MaterialTheme.typography.titleMedium,
                    color = palette.onSurface,
                )
            }
            TextButton(onClick = onEmergency) {
                Text("Emergency", color = palette.onSurfaceMuted)
            }
        }
        Spacer(Modifier.height(6.dp))
        ProgressPill(progress = (index.toFloat() / resolved.size))
        Spacer(Modifier.height(14.dp))
        Box(Modifier.weight(1f)) {
            val done = {
                index++
                useAlternative = false
            }
            val alternative = { useAlternative = true }
            androidx.compose.runtime.key(index, useAlternative) {
                if (useAlternative) {
                    TypingMission(
                        config = MissionConfig(type = MissionType.TYPING.name, amount = 1),
                        onDone = done,
                        onAlternative = null,
                    )
                } else {
                    when (config.typeEnum) {
                        MissionType.MATH -> MathematicsMission(config, done, alternative)
                        MissionType.SHAKE -> ShakeMission(config, done, alternative)
                        MissionType.STEP -> StepMission(config, done, alternative)
                        MissionType.MEMORY -> MemoryMission(config, done, alternative)
                        MissionType.TYPING -> TypingMission(config, done, alternative)
                        MissionType.COLOR -> ColorMission(config, done, alternative)
                        MissionType.EMOJI -> EmojiMission(config, done, alternative)
                        MissionType.SIMON -> SimonMission(config, done, alternative)
                        MissionType.PUZZLE -> PuzzleMission(config, done, alternative)
                        MissionType.MOTIVATION -> MotivationMission(config, done, alternative)
                        MissionType.CUSTOM -> CustomMission(config, done, alternative)
                        MissionType.QR -> QrMission(config, container, done, alternative)
                        MissionType.PHOTO -> PhotoMission(config, container, done, alternative)
                        MissionType.DANCE -> DanceMission(config, done, alternative)
                        MissionType.RANDOM -> TypingMission(MissionConfig(type = MissionType.MATH.name, amount = 2), done, alternative)
                    }
                }
            }
        }
    }
}

@Composable
fun MissionFrame(
    title: String,
    hint: String,
    onAlternative: (() -> Unit)?,
    content: @Composable () -> Unit,
) {
    val palette = LocalMorniePalette.current
    Column(modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        MornieCard(contentPadding = androidx.compose.foundation.layout.PaddingValues(18.dp)) {
            Text(title, style = MaterialTheme.typography.headlineSmall, color = palette.onSurface)
            Text(hint, style = MaterialTheme.typography.bodyMedium, color = palette.onSurfaceMuted)
            Spacer(Modifier.height(12.dp))
            content()
            if (onAlternative != null) {
                Spacer(Modifier.height(12.dp))
                TextButton(onClick = onAlternative) {
                    Text(
                        "Use an accessible alternative task",
                        style = MaterialTheme.typography.labelMedium,
                        color = palette.onSurfaceMuted,
                    )
                }
            }
        }
    }
}

@Composable
private fun MathematicsMission(config: MissionConfig, onDone: () -> Unit, onAlternative: (() -> Unit)?) {
    val palette = LocalMorniePalette.current
    val total = config.amount.coerceIn(1, 20)
    val questions = remember(config) { List(total) { mathQuestion(config.difficultyEnum) } }
    var index by remember { mutableIntStateOf(0) }
    var answer by remember { mutableStateOf("") }
    var wrong by remember { mutableStateOf(false) }
    val question = questions[index]

    MissionFrame(
        title = "A little maths",
        hint = "Answer ${total} question${if (total == 1) "" else "s"} to stop the alarm.",
        onAlternative = onAlternative,
    ) {
        Text(question.first, style = MaterialTheme.typography.displaySmall, color = palette.onSurface)
        Spacer(Modifier.height(10.dp))
        MornieTextField(
            label = "Your answer",
            value = answer,
            onValueChange = { value ->
                answer = value.filter(Char::isDigit).take(5)
                wrong = false
            },
            singleLine = true,
            keyboardType = KeyboardType.Number,
        )
        if (wrong) {
            Text("Not quite — try again.", style = MaterialTheme.typography.bodySmall, color = palette.danger)
        }
        Spacer(Modifier.height(10.dp))
        PillButton(
            text = if (index == total - 1) "Finish" else "Check",
            enabled = answer.isNotBlank(),
            onClick = {
                if (answer.toIntOrNull() == question.second) {
                    if (index == total - 1) onDone() else {
                        index++
                        answer = ""
                    }
                } else {
                    wrong = true
                    answer = ""
                }
            },
        )
        Text(
            "Question ${index + 1} of $total",
            style = MaterialTheme.typography.labelSmall,
            color = palette.onSurfaceMuted,
        )
    }
}

private fun mathQuestion(difficulty: MissionDifficulty): Pair<String, Int> {
    val random = Random.Default
    return when (difficulty) {
        MissionDifficulty.EASY -> {
            if (random.nextBoolean()) {
                val a = random.nextInt(2, 20)
                val b = random.nextInt(1, a)
                "$a + $b" to a + b
            } else {
                val a = random.nextInt(5, 20)
                val b = random.nextInt(1, a)
                "$a − $b" to a - b
            }
        }
        MissionDifficulty.MEDIUM -> {
            when (random.nextInt(3)) {
                0 -> {
                    val a = random.nextInt(5, 30)
                    val b = random.nextInt(1, 30)
                    "$a + $b" to a + b
                }
                1 -> {
                    val a = random.nextInt(10, 40)
                    val b = random.nextInt(1, a)
                    "$a − $b" to a - b
                }
                else -> {
                    val a = random.nextInt(2, 13)
                    val b = random.nextInt(2, 13)
                    "$a × $b" to a * b
                }
            }
        }
        MissionDifficulty.HARD -> {
            when (random.nextInt(3)) {
                0 -> {
                    val a = random.nextInt(4, 21)
                    val b = random.nextInt(2, 16)
                    "$a × $b" to a * b
                }
                1 -> {
                    val b = random.nextInt(2, 13)
                    val answer = random.nextInt(2, 13)
                    "${b * answer} ÷ $b" to answer
                }
                else -> {
                    val a = random.nextInt(20, 120)
                    val b = random.nextInt(10, 90)
                    "$a + $b" to a + b
                }
            }
        }
    }
}

@Composable
private fun ShakeMission(config: MissionConfig, onDone: () -> Unit, onAlternative: (() -> Unit)?) {
    val palette = LocalMorniePalette.current
    val context = LocalContext.current
    val target = config.amount.coerceIn(3, 60)
    var count by remember { mutableIntStateOf(0) }
    val sensorManager = remember { context.getSystemService(SensorManager::class.java) }
    val accelerometer = remember { sensorManager?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER) }
    val threshold = when (config.difficultyEnum) {
        MissionDifficulty.EASY -> 20f
        MissionDifficulty.MEDIUM -> 14f
        MissionDifficulty.HARD -> 11f
    }
    if (accelerometer == null) {
        NoHardwareMission("This device has no accelerometer", onAlternative)
        return
    }

    DisposableEffect(accelerometer) {
        var last = 0f
        var lastShakeAt = 0L
        val listener = object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent) {
                val x = event.values[0]
                val y = event.values[1]
                val z = event.values[2]
                val magnitude = sqrt(x * x + y * y + z * z)
                val delta = abs(magnitude - last)
                last = magnitude
                val now = System.currentTimeMillis()
                if (delta > threshold && now - lastShakeAt > 260) {
                    lastShakeAt = now
                    if (count < target) count++
                }
            }

            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
        }
        sensorManager?.registerListener(listener, accelerometer, SensorManager.SENSOR_DELAY_GAME)
        onDispose { sensorManager?.unregisterListener(listener) }
    }
    LaunchedEffect(count, target) {
        if (count >= target) onDone()
    }

    MissionFrame(
        title = "Shake your phone",
        hint = "Shake firmly $target times. Progress pauses when you stop.",
        onAlternative = onAlternative,
    ) {
        Text("$count / $target", style = MaterialTheme.typography.displayMedium, color = palette.onSurface)
        Spacer(Modifier.height(8.dp))
        ProgressPill(progress = count.toFloat() / target)
        Spacer(Modifier.height(10.dp))
        Text("Keep moving — gentle shakes count too.", style = MaterialTheme.typography.bodySmall, color = palette.onSurfaceMuted)
    }
}

@Composable
private fun StepMission(config: MissionConfig, onDone: () -> Unit, onAlternative: (() -> Unit)?) {
    val palette = LocalMorniePalette.current
    val context = LocalContext.current
    val target = config.amount.coerceIn(5, 500)
    var steps by remember { mutableIntStateOf(0) }
    var baseline by remember { mutableLongStateOf(-1L) }
    val sensorManager = remember { context.getSystemService(SensorManager::class.java) }
    val sensor = remember { sensorManager?.getDefaultSensor(Sensor.TYPE_STEP_COUNTER) }
    if (sensor == null) {
        NoHardwareMission("This device does not expose a step counter", onAlternative)
        return
    }
    val permission = ContextCompat.checkSelfPermission(context, Manifest.permission.ACTIVITY_RECOGNITION) == PackageManager.PERMISSION_GRANTED
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { }

    DisposableEffect(sensor) {
        val listener = object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent) {
                val value = event.values.firstOrNull()?.toLong() ?: return
                if (baseline < 0) baseline = value
                steps = (value - baseline).toInt().coerceAtLeast(0)
            }

            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
        }
        sensorManager?.registerListener(listener, sensor, SensorManager.SENSOR_DELAY_UI)
        onDispose { sensorManager?.unregisterListener(listener) }
    }
    LaunchedEffect(steps, target) {
        if (steps >= target) onDone()
    }

    MissionFrame(
        title = "Take a few steps",
        hint = "Walk $target steps to dismiss this alarm. Steps count only during this alarm.",
        onAlternative = onAlternative,
    ) {
        Text("$steps / $target", style = MaterialTheme.typography.displayMedium, color = palette.onSurface)
        Spacer(Modifier.height(8.dp))
        ProgressPill(progress = steps.toFloat() / target)
        if (!permission) {
            Spacer(Modifier.height(8.dp))
            Text(
                "If your device counts nothing, allow physical activity access. Steps are counted only while this screen is open.",
                style = MaterialTheme.typography.bodySmall,
                color = palette.onSurfaceMuted,
            )
            PillButton(
                text = "Allow activity access",
                style = PillStyle.Ghost,
                onClick = { launcher.launch(Manifest.permission.ACTIVITY_RECOGNITION) },
            )
        }
    }
}

@Composable
private fun NoHardwareMission(message: String, onAlternative: (() -> Unit)?) {
    val palette = LocalMorniePalette.current
    MissionFrame(
        title = "Mission unavailable",
        hint = message + ". Choose another task to dismiss this alarm — no alarm should trap you.",
        onAlternative = onAlternative,
    ) {
        Text(
            "Mornie will not fail your alarm because a sensor is missing. Use the alternative to continue.",
            style = MaterialTheme.typography.bodyMedium,
            color = palette.onSurfaceMuted,
        )
    }
}

@Composable
private fun MemoryMission(config: MissionConfig, onDone: () -> Unit, onAlternative: (() -> Unit)?) {
    val palette = LocalMorniePalette.current
    val gridSize = when (config.difficultyEnum) {
        MissionDifficulty.EASY -> 3
        MissionDifficulty.MEDIUM -> 3
        MissionDifficulty.HARD -> 4
    }
    val rounds = config.amount.coerceIn(1, 8)
    var round by remember { mutableIntStateOf(0) }
    var showPattern by remember { mutableStateOf(true) }
    var selected by remember { mutableStateOf(setOf<Int>()) }
    var wrong by remember { mutableStateOf(false) }
    val target = remember(round, gridSize) {
        (0 until gridSize * gridSize).shuffled().take((3 + round).coerceAtMost(6)).toSet()
    }
    LaunchedEffect(round) {
        showPattern = true
        selected = emptySet()
        wrong = false
        delay(1600)
        showPattern = false
    }

    MissionFrame(
        title = "Remember the pattern",
        hint = "Watch the highlighted tiles, then tap them in any order. Round ${round + 1} of $rounds.",
        onAlternative = onAlternative,
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            repeat(gridSize) { row ->
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                    repeat(gridSize) { col ->
                        val cell = row * gridSize + col
                        val highlighted = showPattern && cell in target
                        val picked = cell in selected
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .aspectRatio(1f)
                                .clip(RoundedCornerShape(12.dp))
                                .background(
                                    when {
                                        highlighted -> palette.accent
                                        picked -> palette.mint
                                        else -> palette.surfaceAlt
                                    },
                                )
                                .clickable(enabled = !showPattern) {
                                    if (cell in target) {
                                        selected = selected + cell
                                        if (selected.containsAll(target)) {
                                            if (round == rounds - 1) onDone() else round++
                                        }
                                    } else {
                                        wrong = true
                                        selected = emptySet()
                                    }
                                }
                                .semantics { contentDescription = "Tile ${cell + 1}" },
                        )
                    }
                }
            }
        }
        if (wrong) {
            Text("That tile was not highlighted. Watch the pattern again.", style = MaterialTheme.typography.bodySmall, color = palette.danger)
        }
    }
}

@Composable
private fun TypingMission(config: MissionConfig, onDone: () -> Unit, onAlternative: (() -> Unit)?) {
    val palette = LocalMorniePalette.current
    val phrases = listOf(
        "The morning is mine and I am awake",
        "I will get out of bed and begin",
        "Today I choose one small good thing",
        "Breathe in, breathe out, stand up",
        "I am awake and ready for the day",
    )
    val total = config.amount.coerceIn(1, 5)
    var index by remember { mutableIntStateOf(0) }
    var typed by remember { mutableStateOf("") }
    val phrase = config.text.takeIf { it.isNotBlank() } ?: phrases[index % phrases.size]
    val matches = typed.trim().lowercase() == phrase.lowercase()

    MissionFrame(
        title = "Type the phrase",
        hint = "Type it exactly, with spaces. Phrase ${index + 1} of $total.",
        onAlternative = onAlternative,
    ) {
        Text(
            phrase,
            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.SemiBold),
            color = palette.onSurface,
        )
        Spacer(Modifier.height(10.dp))
        MornieTextField(
            label = "Type here",
            value = typed,
            onValueChange = { typed = it },
            singleLine = false,
            minLines = 2,
        )
        Spacer(Modifier.height(8.dp))
        PillButton(
            text = if (index == total - 1) "Finish" else "Continue",
            enabled = matches,
            onClick = {
                if (index == total - 1) onDone() else {
                    index++
                    typed = ""
                }
            },
        )
        Text("${typed.length} / ${phrase.length} characters", style = MaterialTheme.typography.labelSmall, color = palette.onSurfaceMuted)
    }
}

@Composable
private fun ColorMission(config: MissionConfig, onDone: () -> Unit, onAlternative: (() -> Unit)?) {
    val palette = LocalMorniePalette.current
    val rounds = config.amount.coerceIn(1, 8)
    var round by remember { mutableIntStateOf(0) }
    var wrong by remember { mutableStateOf(false) }
    val roundColors = remember(round) {
        val hue = Random.nextInt(0, 360)
        val saturation = Random.nextFloat() * 0.3f + 0.55f
        val base = Color.hsv(hue.toFloat(), saturation, 0.9f)
        val spread = when (config.difficultyEnum) {
            MissionDifficulty.EASY -> 0.16f
            MissionDifficulty.MEDIUM -> 0.09f
            MissionDifficulty.HARD -> 0.05f
        }
        val options = (0..3).map { i ->
            Color.hsv(
                hue.toFloat(),
                saturation,
                (0.9f - i * spread).coerceIn(0.35f, 0.98f),
            )
        }.shuffled()
        base to options
    }

    MissionFrame(
        title = "Match the colour",
        hint = "Tap the tile that matches the large square. Round ${round + 1} of $rounds.",
        onAlternative = onAlternative,
    ) {
        Box(
            Modifier
                .fillMaxWidth()
                .height(110.dp)
                .clip(RoundedCornerShape(18.dp))
                .background(roundColors.first),
        )
        Spacer(Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            roundColors.second.forEachIndexed { index, color ->
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .aspectRatio(1f)
                        .clip(RoundedCornerShape(14.dp))
                        .background(color)
                        .clickable {
                            if (color == roundColors.first) {
                                if (round == rounds - 1) onDone() else round++
                                wrong = false
                            } else {
                                wrong = true
                            }
                        }
                        .semantics { contentDescription = "Colour option ${index + 1}" },
                )
            }
        }
        if (wrong) {
            Text("Not this one — look at the brightness.", style = MaterialTheme.typography.bodySmall, color = palette.danger)
        }
        Text(
            "Colour perception varies. Use the accessible alternative if this task is difficult.",
            style = MaterialTheme.typography.bodySmall,
            color = palette.onSurfaceMuted,
        )
    }
}

@Composable
private fun EmojiMission(config: MissionConfig, onDone: () -> Unit, onAlternative: (() -> Unit)?) {
    val palette = LocalMorniePalette.current
    val emojis = listOf("🌞", "🌙", "⭐", "☁️", "🌸", "🍑", "🌿", "☕", "🐝", "🫧", "🌻", "🍋")
    val rounds = config.amount.coerceIn(1, 8)
    var round by remember { mutableIntStateOf(0) }
    val target = remember(round) { emojis.random() }
    val options = remember(round, target) {
        (emojis.filter { it != target }.shuffled().take(8) + target).shuffled()
    }
    var wrong by remember { mutableStateOf(false) }

    MissionFrame(
        title = "Find the emoji",
        hint = "Tap this one: ${target.uppercase()}. Round ${round + 1} of $rounds.",
        onAlternative = onAlternative,
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            options.chunked(3).forEach { row ->
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    row.forEach { emoji ->
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .aspectRatio(1f)
                                .clip(RoundedCornerShape(16.dp))
                                .background(palette.surfaceAlt)
                                .clickable {
                                    if (emoji == target) {
                                        if (round == rounds - 1) onDone() else round++
                                        wrong = false
                                    } else wrong = true
                                },
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(emoji, fontSize = 34.sp)
                        }
                    }
                }
            }
        }
        if (wrong) Text("Look again — the target is shown above.", style = MaterialTheme.typography.bodySmall, color = palette.danger)
    }
}

@Composable
private fun SimonMission(config: MissionConfig, onDone: () -> Unit, onAlternative: (() -> Unit)?) {
    val palette = LocalMorniePalette.current
    val rounds = config.amount.coerceIn(1, 8)
    val colors = listOf(Sunshine, Peach, Mint, Lavender)
    var round by remember { mutableIntStateOf(0) }
    var sequence by remember { mutableStateOf(listOf<Int>()) }
    var position by remember { mutableIntStateOf(0) }
    var highlight by remember { mutableIntStateOf(-1) }
    var playing by remember { mutableStateOf(true) }
    var wrong by remember { mutableStateOf(false) }
    var attempt by remember { mutableIntStateOf(0) }

    LaunchedEffect(round, attempt) {
        val next = (sequence + Random.nextInt(0, 4)).ifEmpty { listOf(Random.nextInt(0, 4)) }
        sequence = next
        position = 0
        playing = true
        wrong = false
        delay(500)
        for (index in next) {
            highlight = index
            delay(450)
            highlight = -1
            delay(220)
        }
        playing = false
    }

    MissionFrame(
        title = "Simon says",
        hint = "Watch the sequence, then repeat it. Round ${round + 1} of $rounds.",
        onAlternative = onAlternative,
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
            colors.forEachIndexed { index, color ->
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .aspectRatio(1f)
                        .clip(RoundedCornerShape(16.dp))
                        .background(if (highlight == index) color else color.copy(alpha = 0.35f))
                        .clickable(enabled = !playing) {
                            if (sequence.getOrNull(position) == index) {
                                position++
                                if (position >= sequence.size) {
                                    if (round == rounds - 1) onDone() else round++
                                }
                            } else {
                                wrong = true
                                playing = true
                                sequence = sequence.dropLast(1)
                                attempt++
                            }
                        },
                )
            }
        }
        if (playing) {
            Text("Watch…", style = MaterialTheme.typography.bodyMedium, color = palette.onSurfaceMuted)
        } else {
            Text("Your turn · ${position} / ${sequence.size}", style = MaterialTheme.typography.bodyMedium, color = palette.onSurfaceMuted)
        }
        if (wrong) Text("Wrong colour — watch the sequence again.", style = MaterialTheme.typography.bodySmall, color = palette.danger)
    }
}

@Composable
private fun PuzzleMission(config: MissionConfig, onDone: () -> Unit, onAlternative: (() -> Unit)?) {
    val palette = LocalMorniePalette.current
    val size = config.amount.coerceIn(3, 4)
    val goal = remember(size) { (1 until size * size).toList() + 0 }
    var tiles by remember(size) { mutableStateOf(shuffledPuzzle(size)) }
    var moves by remember { mutableIntStateOf(0) }
    val solved = tiles == goal
    LaunchedEffect(solved) { if (solved) onDone() }

    MissionFrame(
        title = "Slide the puzzle",
        hint = "Arrange the numbers in order, with the empty square last.",
        onAlternative = onAlternative,
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
            for (row in 0 until size) {
                Row(horizontalArrangement = Arrangement.spacedBy(5.dp), modifier = Modifier.fillMaxWidth()) {
                    for (col in 0 until size) {
                        val index = row * size + col
                        val value = tiles[index]
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .aspectRatio(1f)
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (value == 0) palette.surfaceAlt.copy(alpha = 0.4f) else palette.mint)
                                .clickable(enabled = value != 0) {
                                    val blank = tiles.indexOf(0)
                                    val rowA = index / size
                                    val colA = index % size
                                    val rowB = blank / size
                                    val colB = blank % size
                                    if (abs(rowA - rowB) + abs(colA - colB) == 1) {
                                        tiles = tiles.toMutableList().apply {
                                            this[blank] = value
                                            this[index] = 0
                                        }
                                        moves++
                                    }
                                }
                                .semantics { contentDescription = if (value == 0) "Empty square" else "Tile $value" },
                            contentAlignment = Alignment.Center,
                        ) {
                            if (value != 0) {
                                Text(value.toString(), style = MaterialTheme.typography.titleLarge, color = palette.onSurface)
                            }
                        }
                    }
                }
            }
        }
        Text("$moves moves", style = MaterialTheme.typography.labelSmall, color = palette.onSurfaceMuted)
    }
}

private fun shuffledPuzzle(size: Int): List<Int> {
    val goal = (1 until size * size).toList() + 0
    val tiles = goal.toMutableList()
    var blank = tiles.indexOf(0)
    repeat(250) {
        val row = blank / size
        val col = blank % size
        val candidates = buildList {
            if (row > 0) add(blank - size)
            if (row < size - 1) add(blank + size)
            if (col > 0) add(blank - 1)
            if (col < size - 1) add(blank + 1)
        }
        val pick = candidates.random()
        tiles[blank] = tiles[pick]
        tiles[pick] = 0
        blank = pick
    }
    return if (tiles == goal) shuffledPuzzle(size) else tiles
}

@Composable
private fun MotivationMission(config: MissionConfig, onDone: () -> Unit, onAlternative: (() -> Unit)?) {
    val palette = LocalMorniePalette.current
    val container = com.mornie.alarm.core.LocalAppContainer.current
    val messages by container.db.motivationDao().observeEnabled().collectAsStateWithLifecycle(emptyList())
    val fallback = listOf(
        "A slow start is still a start.",
        "You don't have to win the whole day. Just the next small thing.",
        "Breathe in. You are allowed to take your time.",
    )
    val list = messages.map { it.text }.ifEmpty { fallback }
    val total = config.amount.coerceIn(1, 6)
    var index by remember { mutableIntStateOf(0) }
    var canAdvance by remember { mutableStateOf(false) }
    LaunchedEffect(index) {
        canAdvance = false
        delay(2200)
        canAdvance = true
    }
    val current = list[index % list.size]

    MissionFrame(
        title = "Read this slowly",
        hint = "Message ${index + 1} of $total. Take one breath before continuing.",
        onAlternative = onAlternative,
    ) {
        Text(
            current,
            style = MaterialTheme.typography.headlineSmall.copy(lineHeight = 34.sp),
            color = palette.onSurface,
        )
        Spacer(Modifier.height(16.dp))
        PillButton(
            text = if (index == total - 1) "I'm awake" else "Next message",
            enabled = canAdvance,
            onClick = { if (index == total - 1) onDone() else index++ },
        )
    }
}

@Composable
private fun CustomMission(config: MissionConfig, onDone: () -> Unit, onAlternative: (() -> Unit)?) {
    val palette = LocalMorniePalette.current
    val prompt = config.text.takeIf { it.isNotBlank() }
        ?: "Write down one thing you want to do today."
    var text by remember { mutableStateOf("") }
    MissionFrame(
        title = "Your own task",
        hint = prompt,
        onAlternative = onAlternative,
    ) {
        MornieTextField(
            label = "Your note",
            value = text,
            onValueChange = { text = it },
            singleLine = false,
            minLines = 3,
        )
        Spacer(Modifier.height(8.dp))
        PillButton(text = "Done", enabled = text.trim().length >= 3, onClick = onDone)
        Text(
            "Custom missions stay on this device and are not sent anywhere.",
            style = MaterialTheme.typography.bodySmall,
            color = palette.onSurfaceMuted,
        )
    }
}

@Composable
fun AlternativeTask(onDone: () -> Unit) {
    TypingMission(
        config = MissionConfig(type = MissionType.TYPING.name, amount = 1),
        onDone = onDone,
        onAlternative = null,
    )
}
