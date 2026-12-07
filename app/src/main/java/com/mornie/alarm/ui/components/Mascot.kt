package com.mornie.alarm.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathOperation
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.unit.dp
import com.mornie.alarm.ui.theme.Lavender
import com.mornie.alarm.ui.theme.LocalReducedMotion
import com.mornie.alarm.ui.theme.Peach
import com.mornie.alarm.ui.theme.Sunshine
import com.mornie.alarm.ui.theme.SunshineDeep
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

enum class MascotMood { HAPPY, SLEEPY, THINKING, CELEBRATE, FOCUS, ALARM, CALM }
enum class MascotKind { SUN, MOON }

/**
 * Flat 2D mascot drawn with Canvas — no bitmaps, no external animation library.
 * Blinking is a single low-frequency alpha/scale animation and is skipped when
 * reduced motion is on.
 */
@Composable
fun MornieMascot(
    mood: MascotMood = MascotMood.HAPPY,
    modifier: Modifier = Modifier,
    kind: MascotKind = MascotKind.SUN,
    animate: Boolean = true,
    bodyColor: Color = Sunshine,
    rayColor: Color = SunshineDeep,
) {
    val reduced = LocalReducedMotion.current
    val blinking = animate && !reduced
    val transition = rememberInfiniteTransition(label = "mascot")
    val blink by transition.animateFloat(
        initialValue = 1f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(4200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "blink",
    )
    val bob by transition.animateFloat(
        initialValue = 0f,
        targetValue = if (blinking) 1f else 0f,
        animationSpec = infiniteRepeatable(
            animation = tween(3200, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "bob",
    )
    val eyeOpen = if (blinking) {
        val cycle = (blink * 4200f) % 4200f
        if (cycle in 3900f..4050f) 0.15f else 1f
    } else 1f

    Canvas(modifier = modifier.size(160.dp)) {
        val s = size.minDimension
        val center = Offset(size.width / 2f, size.height / 2f + (bob - 0.5f) * s * 0.02f)
        if (kind == MascotKind.SUN) {
            drawSun(center, s, mood, bodyColor, rayColor, eyeOpen)
        } else {
            drawMoon(center, s, mood, eyeOpen)
        }
    }
}

private fun DrawScope.drawSun(
    center: Offset,
    s: Float,
    mood: MascotMood,
    bodyColor: Color,
    rayColor: Color,
    eyeOpen: Float,
) {
    val radius = s * 0.30f
    val rayInner = radius * 1.18f
    val rayOuter = radius * (if (mood == MascotMood.ALARM) 1.62f else 1.52f)
    val rayWidth = s * 0.028f
    for (i in 0 until 12) {
        val angle = (i * 30.0 + 15.0) * PI / 180.0
        val start = Offset(center.x + cos(angle).toFloat() * rayInner, center.y + sin(angle).toFloat() * rayInner)
        val end = Offset(center.x + cos(angle).toFloat() * rayOuter, center.y + sin(angle).toFloat() * rayOuter)
        drawLine(rayColor.copy(alpha = 0.9f), start, end, strokeWidth = rayWidth, cap = androidx.compose.ui.graphics.StrokeCap.Round)
    }
    // soft directional shading inside the body
    drawCircle(bodyColor, radius, center)
    drawArc(
        color = rayColor.copy(alpha = 0.18f),
        startAngle = 150f,
        sweepAngle = 120f,
        useCenter = true,
        topLeft = Offset(center.x - radius, center.y - radius),
        size = Size(radius * 2, radius * 2),
    )

    // cheeks
    drawCircle(Peach.copy(alpha = 0.75f), radius * 0.16f, Offset(center.x - radius * 0.55f, center.y + radius * 0.22f))
    drawCircle(Peach.copy(alpha = 0.75f), radius * 0.16f, Offset(center.x + radius * 0.55f, center.y + radius * 0.22f))

    val eyeY = center.y - radius * 0.12f
    val eyeDx = radius * 0.38f
    val ink = Color(0xFF594439)
    when (mood) {
        MascotMood.SLEEPY, MascotMood.CALM -> {
            drawEyeClosed(Offset(center.x - eyeDx, eyeY), radius * 0.17f, ink)
            drawEyeClosed(Offset(center.x + eyeDx, eyeY), radius * 0.17f, ink)
        }
        MascotMood.FOCUS, MascotMood.THINKING -> {
            drawEyeOpen(Offset(center.x - eyeDx, eyeY), radius * 0.12f, ink.copy(alpha = eyeOpen))
            drawEyeOpen(Offset(center.x + eyeDx, eyeY), radius * 0.12f, ink.copy(alpha = eyeOpen))
            // glasses hint for focus
            if (mood == MascotMood.FOCUS) {
                drawCircle(ink, radius * 0.24f, Offset(center.x - eyeDx, eyeY), style = Stroke(width = radius * 0.055f))
                drawCircle(ink, radius * 0.24f, Offset(center.x + eyeDx, eyeY), style = Stroke(width = radius * 0.055f))
                drawLine(
                    ink,
                    Offset(center.x - eyeDx + radius * 0.24f, eyeY),
                    Offset(center.x + eyeDx - radius * 0.24f, eyeY),
                    strokeWidth = radius * 0.05f,
                )
            }
        }
        MascotMood.ALARM, MascotMood.CELEBRATE -> {
            drawEyeCurve(Offset(center.x - eyeDx, eyeY), radius * 0.16f, ink, up = true)
            drawEyeCurve(Offset(center.x + eyeDx, eyeY), radius * 0.16f, ink, up = true)
        }
        MascotMood.HAPPY -> {
            drawEyeOpen(Offset(center.x - eyeDx, eyeY), radius * 0.12f, ink.copy(alpha = eyeOpen))
            drawEyeOpen(Offset(center.x + eyeDx, eyeY), radius * 0.12f, ink.copy(alpha = eyeOpen))
        }
    }

    val mouthY = center.y + radius * 0.30f
    when (mood) {
        MascotMood.ALARM -> {
            drawCircle(ink, radius * 0.13f, Offset(center.x, mouthY))
        }
        MascotMood.THINKING -> {
            drawLine(ink, Offset(center.x - radius * 0.12f, mouthY), Offset(center.x + radius * 0.12f, mouthY), strokeWidth = radius * 0.055f, cap = androidx.compose.ui.graphics.StrokeCap.Round)
        }
        MascotMood.CALM, MascotMood.SLEEPY -> {
            drawArc(
                ink,
                startAngle = 20f,
                sweepAngle = 140f,
                useCenter = false,
                topLeft = Offset(center.x - radius * 0.14f, mouthY - radius * 0.1f),
                size = Size(radius * 0.28f, radius * 0.18f),
                style = Stroke(width = radius * 0.05f, cap = androidx.compose.ui.graphics.StrokeCap.Round),
            )
        }
        else -> {
            val mouth = Path().apply {
                moveTo(center.x - radius * 0.22f, mouthY - radius * 0.05f)
                quadraticTo(center.x, mouthY + radius * 0.22f, center.x + radius * 0.22f, mouthY - radius * 0.05f)
            }
            drawPath(mouth, ink, style = Stroke(width = radius * 0.055f, cap = androidx.compose.ui.graphics.StrokeCap.Round))
        }
    }

    if (mood == MascotMood.CELEBRATE || mood == MascotMood.ALARM) {
        // little sparkles around the sun
        val sparks = listOf(-0.85f to -0.75f, 0.95f to -0.6f, 0.78f to 0.72f)
        sparks.forEach { (dx, dy) ->
            drawCircle(rayColor, radius * 0.08f, Offset(center.x + radius * dx, center.y + radius * dy))
        }
    }
}

private fun DrawScope.drawMoon(center: Offset, s: Float, mood: MascotMood, eyeOpen: Float) {
    val radius = s * 0.32f
    val body = Path().apply {
        addOval(androidx.compose.ui.geometry.Rect(center - Offset(radius, radius), Size(radius * 2, radius * 2)))
    }
    val cut = Path().apply {
        addOval(
            androidx.compose.ui.geometry.Rect(
                center - Offset(radius * 0.55f, radius * 1.05f),
                Size(radius * 2, radius * 2),
            ),
        )
    }
    val crescent = Path().apply { op(body, cut, PathOperation.Difference) }
    drawPath(crescent, Lavender)
    // shading on the crescent edge
    drawPath(crescent, Color(0xFF8E74D8).copy(alpha = 0.25f), style = Stroke(width = radius * 0.06f))

    val ink = Color(0xFF3B3350)
    val eyeBase = Offset(center.x - radius * 0.32f, center.y - radius * 0.1f)
    if (mood == MascotMood.SLEEPY || mood == MascotMood.CALM) {
        drawEyeClosed(Offset(eyeBase.x - radius * 0.06f, eyeBase.y), radius * 0.15f, ink)
        drawEyeClosed(Offset(eyeBase.x + radius * 0.42f, eyeBase.y), radius * 0.15f, ink)
    } else {
        drawEyeOpen(eyeBase, radius * 0.1f, ink.copy(alpha = eyeOpen))
        drawEyeOpen(Offset(eyeBase.x + radius * 0.5f, eyeBase.y), radius * 0.1f, ink.copy(alpha = eyeOpen))
    }
    drawArc(
        ink,
        startAngle = 20f,
        sweepAngle = 140f,
        useCenter = false,
        topLeft = Offset(eyeBase.x + radius * 0.06f, eyeBase.y + radius * 0.24f),
        size = Size(radius * 0.3f, radius * 0.2f),
        style = Stroke(width = radius * 0.045f, cap = androidx.compose.ui.graphics.StrokeCap.Round),
    )
    // stars
    drawStar(Offset(center.x + radius * 0.85f, center.y - radius * 0.75f), radius * 0.12f, Sunshine)
    drawStar(Offset(center.x + radius * 1.05f, center.y + radius * 0.15f), radius * 0.08f, Sunshine.copy(alpha = 0.8f))
    drawStar(Offset(center.x + radius * 0.45f, center.y - radius * 1.02f), radius * 0.07f, Sunshine.copy(alpha = 0.7f))
}

private fun DrawScope.drawEyeOpen(center: Offset, radius: Float, color: Color) {
    drawCircle(color, radius, center)
}

private fun DrawScope.drawEyeClosed(center: Offset, width: Float, color: Color) {
    val path = Path().apply {
        moveTo(center.x - width, center.y)
        quadraticTo(center.x, center.y + width * 0.9f, center.x + width, center.y)
    }
    drawPath(path, color, style = Stroke(width = width * 0.45f, cap = androidx.compose.ui.graphics.StrokeCap.Round))
}

private fun DrawScope.drawEyeCurve(center: Offset, width: Float, color: Color, up: Boolean) {
    val path = Path().apply {
        moveTo(center.x - width, center.y + if (up) width * 0.4f else 0f)
        quadraticTo(center.x, center.y - width * 0.7f, center.x + width, center.y + if (up) width * 0.4f else 0f)
    }
    drawPath(path, color, style = Stroke(width = width * 0.45f, cap = androidx.compose.ui.graphics.StrokeCap.Round))
}

private fun DrawScope.drawStar(center: Offset, radius: Float, color: Color) {
    rotate(0f, center) {
        val path = Path().apply {
            moveTo(center.x, center.y - radius)
            quadraticTo(center.x + radius * 0.25f, center.y - radius * 0.25f, center.x + radius, center.y)
            quadraticTo(center.x + radius * 0.25f, center.y + radius * 0.25f, center.x, center.y + radius)
            quadraticTo(center.x - radius * 0.25f, center.y + radius * 0.25f, center.x - radius, center.y)
            quadraticTo(center.x - radius * 0.25f, center.y - radius * 0.25f, center.x, center.y - radius)
            close()
        }
        drawPath(path, color)
    }
}
