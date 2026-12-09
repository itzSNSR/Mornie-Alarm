package com.mornie.alarm.alarm

import android.content.Context
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.provider.Settings
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.view.WindowManager
import android.widget.LinearLayout
import android.widget.TextView

/**
 * A small, non-fullscreen alarm strip. It is used only when the user has allowed
 * overlays and Android will not present the full-screen alarm (for example when
 * the full-screen intent capability is unavailable). It never covers the whole
 * screen, never intercepts unrelated touches and is removed as soon as the alarm
 * ends. It is not an ad, a blocker or a way around background-activity rules:
 * opening the ringing screen still requires a deliberate tap.
 */
class AlarmOverlay(private val context: Context) {

    private var view: View? = null
    private var manager: WindowManager? = null

    fun show(label: String, onOpen: () -> Unit) {
        if (view != null) return
        if (!Settings.canDrawOverlays(context)) return
        runCatching {
            val windowManager = context.getSystemService(WindowManager::class.java) ?: return
            manager = windowManager
            val density = context.resources.displayMetrics.density
            fun dp(value: Int): Int = (value * density).toInt()

            val root = LinearLayout(context).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                setPadding(dp(16), dp(10), dp(10), dp(10))
                background = GradientDrawable().apply {
                    cornerRadius = dp(26).toFloat()
                    setColor(Color.rgb(31, 31, 43))
                    setStroke(dp(1), Color.argb(90, 255, 209, 102))
                }
                elevation = dp(8).toFloat()
            }
            val text = TextView(context).apply {
                this.text = if (label.isBlank()) "Mornie is ringing" else "$label is ringing"
                setTextColor(Color.WHITE)
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f)
                typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
                maxLines = 1
            }
            root.addView(
                text,
                LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f),
            )
            val open = TextView(context).apply {
                this.text = "Open alarm"
                setTextColor(Color.rgb(42, 33, 18))
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f)
                typeface = Typeface.create("sans-serif", Typeface.BOLD)
                setPadding(dp(14), dp(8), dp(14), dp(8))
                background = GradientDrawable().apply {
                    cornerRadius = dp(20).toFloat()
                    setColor(Color.rgb(255, 209, 102))
                }
                setOnClickListener {
                    hide()
                    onOpen()
                }
            }
            root.addView(open, LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT))
            val close = TextView(context).apply {
                this.text = "×"
                setTextColor(Color.argb(170, 255, 255, 255))
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 20f)
                setPadding(dp(10), dp(2), dp(8), dp(2))
                contentDescription = "Hide alarm controls"
                setOnClickListener { hide() }
            }
            root.addView(close)

            val params = WindowManager.LayoutParams(
                WindowManager.LayoutParams.MATCH_PARENT,
                WindowManager.LayoutParams.WRAP_CONTENT,
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                    WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
                PixelFormat.TRANSLUCENT,
            ).apply {
                gravity = Gravity.TOP
                y = dp(72)
                horizontalMargin = 0.04f
            }
            windowManager.addView(root, params)
            view = root
        }.onFailure {
            view = null
        }
    }

    fun hide() {
        runCatching { view?.let { manager?.removeView(it) } }
        view = null
        manager = null
    }
}
