package com.mornie.alarm.ui.nav

object Routes {
    const val ALARMS = "alarms"
    const val WORLD = "world"
    const val TIMER = "timer"
    const val STOPWATCH = "stopwatch"
    const val FOCUS = "focus"
    const val MORE = "more"
    const val HABITS = "habits"
    const val SETTINGS = "settings"
    const val APPEARANCE = "appearance"
    const val PERMISSIONS = "permissions"
    const val BACKUP = "backup"
    const val UPDATES = "updates"
    const val ABOUT = "about"
    const val PRIVACY = "privacy"
    const val LICENSES = "licenses"
    const val CODES = "codes"
    const val MOTIVATION = "motivation"
    const val BEDTIME = "bedtime"
    const val POMODORO = "pomodoro"
    const val WIDGET_GUIDE = "widget_guide"
    const val HISTORY = "history"
    const val MEDIA = "media"
    const val ONBOARDING = "onboarding"

    const val ALARM_EDITOR = "alarm_edit?id={id}"
    const val HABIT_EDITOR = "habit_edit?id={id}"
    const val FOCUS_PROFILE = "focus_profile?id={id}"

    fun alarmEditor(id: Long? = null) = "alarm_edit?id=${id ?: -1L}"
    fun habitEditor(id: Long? = null) = "habit_edit?id=${id ?: -1L}"
    fun focusProfile(id: Long? = null) = "focus_profile?id=${id ?: -1L}"

    val bottomDestinations = listOf(ALARMS, WORLD, TIMER, FOCUS, MORE)
}
