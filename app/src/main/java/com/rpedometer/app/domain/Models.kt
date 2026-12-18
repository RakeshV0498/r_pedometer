package com.rpedometer.app.domain

import java.time.Duration
import java.time.LocalDate
import java.time.LocalDateTime

enum class ActivityType(val label: String, val emoji: String) {
    WALKING("Walking", "🚶"),
    CYCLING("Cycling", "🚴"),
    RUNNING("Running", "🏃"),
    HIKING("Hiking", "🥾"),
    OTHER("Workout", "💪"),
}

data class ActivitySession(
    val type: ActivityType,
    val start: LocalDateTime,
    val duration: Duration,
    val distanceMeters: Double,
    val source: String,
)

data class DayStats(val date: LocalDate, val steps: Long)

data class Streak(val current: Int, val best: Int, val todayDone: Boolean)

data class HeartStats(val avg: Long, val min: Long, val max: Long)
