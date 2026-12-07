package com.mornie.alarm.alarm

import com.mornie.alarm.data.AlarmKind
import com.mornie.alarm.data.MissionConfig
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/**
 * In-memory mirror of the currently ringing alarm. The source of truth is the
 * foreground service + Room occurrence row; this is only what the UI renders.
 */
data class RingUiState(
    val alarmId: Long,
    val scheduledAt: Long,
    val label: String,
    val kind: AlarmKind,
    val missions: List<MissionConfig>,
    val snoozeMinutes: Int,
    val maxSnoozes: Int,
    val snoozesUsed: Int,
    val wallpaperRef: String?,
    val wallpaperFit: String,
    val wallpaperDim: Float,
    val wallpaperBlur: Boolean,
    val mascotMood: String,
    val motivationalText: String,
    val usedFallbackSound: Boolean,
    val recovered: Boolean,
    val emergencyUsed: Boolean = false,
    val missionCompleted: Boolean = false,
)

object RingSession {
    private val _state = MutableStateFlow<RingUiState?>(null)
    val state: StateFlow<RingUiState?> = _state

    fun update(state: RingUiState?) {
        _state.value = state
    }

    fun markMissionCompleted() {
        _state.value = _state.value?.copy(missionCompleted = true)
    }

    fun markRecovered() {
        _state.value = _state.value?.copy(recovered = true)
    }
}
