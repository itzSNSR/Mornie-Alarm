package com.mornie.alarm.focus

import android.accessibilityservice.AccessibilityService
import android.content.Intent
import android.view.accessibility.AccessibilityEvent

/**
 * Optional app blocking.
 *
 * It listens only for window-state changes, reads only the package name, and never
 * retrieves screen content. Essential apps (phone, system UI, launcher, settings, Mornie)
 * are always allowed, and disabling the service in Android settings ends blocking.
 */
class FocusAccessibilityService : AccessibilityService() {

    private val neverBlock = setOf(
        "com.android.systemui",
        "com.android.settings",
        "com.android.dialer",
        "com.google.android.dialer",
        "com.android.incallui",
        "com.android.server.telecom",
        "com.android.emergency",
        "com.android.camera",
        "com.mornie.alarm",
        "com.mornie.alarm.debug",
    )

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (event?.eventType != AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) return
        val packageName = event.packageName?.toString() ?: return
        if (packageName in neverBlock) return
        val blocked = FocusBlocker.blocked(this)
        if (packageName !in blocked) return
        val state = FocusSessionStore(this).load()
        if (!state.active || state.kind != SessionKind.FOCUS || state.state != SessionState.RUNNING) return
        val intent = Intent(this, FocusBlockedActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(FocusBlockedActivity.EXTRA_BLOCKED_PACKAGE, packageName)
            putExtra(FocusBlockedActivity.EXTRA_PROFILE_NAME, state.profileName)
            putExtra(FocusBlockedActivity.EXTRA_MESSAGE, state.message)
        }
        runCatching { startActivity(intent) }
    }

    override fun onInterrupt() = Unit

    override fun onServiceConnected() {
        super.onServiceConnected()
        val state = FocusSessionStore(this).load()
        if (state.active && state.kind == SessionKind.FOCUS) {
            FocusBlocker.setBlocked(this, state.blockedPackages)
        }
    }

    override fun onDestroy() {
        FocusBlocker.clear(this)
        super.onDestroy()
    }
}
