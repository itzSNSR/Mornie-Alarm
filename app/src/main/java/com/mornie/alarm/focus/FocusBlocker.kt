package com.mornie.alarm.focus

import android.content.Context

/** Shared state for the optional Accessibility-based app blocker. */
object FocusBlocker {
    private const val PREFS = "mornie_blocker"
    private const val KEY_PACKAGES = "blocked_packages"

    fun setBlocked(context: Context, packages: List<String>) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putString(KEY_PACKAGES, packages.filter { it.isNotBlank() }.joinToString("\n"))
            .apply()
    }

    fun blocked(context: Context): Set<String> =
        (context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY_PACKAGES, "") ?: "")
            .split('\n')
            .filter { it.isNotBlank() }
            .toSet()

    fun clear(context: Context) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().clear().apply()
    }
}
