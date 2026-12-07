package com.mornie.alarm.data

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

enum class MissionType {
    MATH, SHAKE, QR, PHOTO, MEMORY, TYPING, STEP, COLOR, EMOJI, SIMON, PUZZLE, DANCE, MOTIVATION, CUSTOM, RANDOM
}

enum class MissionDifficulty { EASY, MEDIUM, HARD }

/**
 * Serialisable mission configuration. One row per selected mission; the alarm
 * stores an ordered list so sequences and random selection both work.
 */
@Serializable
data class MissionConfig(
    val type: String = MissionType.MATH.name,
    val difficulty: String = MissionDifficulty.MEDIUM.name,
    /** Number of questions, rounds, steps or seconds depending on the type. */
    val amount: Int = 3,
    /** Extra per-mission values (phrase, code id, sensitivity…). */
    val text: String = "",
    val codeIds: List<Long> = emptyList(),
    val photoId: Long? = null,
    val enabled: Boolean = true,
) {
    val typeEnum: MissionType get() = runCatching { MissionType.valueOf(type) }.getOrDefault(MissionType.MATH)
    val difficultyEnum: MissionDifficulty get() = runCatching { MissionDifficulty.valueOf(difficulty) }.getOrDefault(MissionDifficulty.MEDIUM)

    companion object {
        private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }

        fun listToJson(list: List<MissionConfig>): String = json.encodeToString(list)
        fun jsonToList(raw: String): List<MissionConfig> = runCatching {
            json.decodeFromString<List<MissionConfig>>(raw)
        }.getOrDefault(emptyList())
    }
}

@Serializable
data class LapEntry(val index: Int, val lapMs: Long, val totalMs: Long)

object MissionCatalog {
    /** Missions that need no hardware or permissions. */
    val alwaysAvailable = setOf(
        MissionType.MATH, MissionType.MEMORY, MissionType.TYPING, MissionType.COLOR,
        MissionType.EMOJI, MissionType.SIMON, MissionType.PUZZLE, MissionType.MOTIVATION,
        MissionType.CUSTOM,
    )
    val cameraMissions = setOf(MissionType.QR, MissionType.PHOTO, MissionType.DANCE)
    val sensorMissions = setOf(MissionType.SHAKE, MissionType.STEP)

    fun displayAmount(type: MissionType, difficulty: MissionDifficulty, configured: Int): Int = configured.coerceAtLeast(1)

    fun defaultAmount(type: MissionType, difficulty: MissionDifficulty): Int = when (type) {
        MissionType.MATH -> when (difficulty) {
            MissionDifficulty.EASY -> 2
            MissionDifficulty.MEDIUM -> 3
            MissionDifficulty.HARD -> 5
        }
        MissionType.MEMORY, MissionType.SIMON -> 3
        MissionType.STEP -> when (difficulty) {
            MissionDifficulty.EASY -> 10
            MissionDifficulty.MEDIUM -> 20
            MissionDifficulty.HARD -> 30
        }
        MissionType.SHAKE -> when (difficulty) {
            MissionDifficulty.EASY -> 8
            MissionDifficulty.MEDIUM -> 15
            MissionDifficulty.HARD -> 25
        }
        MissionType.DANCE -> when (difficulty) {
            MissionDifficulty.EASY -> 10
            MissionDifficulty.MEDIUM -> 20
            MissionDifficulty.HARD -> 40
        }
        MissionType.PUZZLE -> when (difficulty) {
            MissionDifficulty.EASY -> 3
            MissionDifficulty.MEDIUM -> 4
            MissionDifficulty.HARD -> 5
        }
        MissionType.EMOJI, MissionType.COLOR -> 3
        else -> 3
    }
}
