package com.rpedometer.app.domain

import com.rpedometer.app.data.Settings
import java.time.DayOfWeek
import java.time.LocalDate

data class WeekDay(val date: LocalDate, val steps: Long, val points: Int, val future: Boolean)

data class WeekSummary(
    val start: LocalDate,
    val days: List<WeekDay>,
    val steps: Long,
    val points: Int,
    val stepGoal: Int,
    val pointsGoal: Int,
) {
    val end: LocalDate get() = start.plusDays(6)
    val stepProgress get() = (steps.toFloat() / stepGoal).coerceIn(0f, 1f)
    val pointsProgress get() = (points.toFloat() / pointsGoal).coerceIn(0f, 1f)
    val daysElapsed get() = days.count { !it.future }
    val daysLeft get() = days.count { it.future } + if (days.any { !it.future && it.date == LocalDate.now() }) 1 else 0
}

/** Google Fit style weekly goals: a steps target plus (estimated) heart points. */
object Weekly {
    fun stepGoal(s: Settings) = if (s.weeklyStepGoal > 0) s.weeklyStepGoal else s.dailyGoal * 7

    /**
     * Heart points are estimated: 1 point per minute of walking/cycling/hiking, 2 for running
     * (taken from workouts), or ~1 per 110 steps when there is no workout, whichever is higher.
     */
    fun points(date: LocalDate, steps: Long, sessions: List<ActivitySession>): Int {
        val fromSessions = sessions.filter { it.start.toLocalDate() == date }.sumOf {
            it.duration.toMinutes() * (if (it.type == ActivityType.RUNNING) 2 else 1)
        }.toInt()
        return maxOf(fromSessions, (steps / 110).toInt())
    }

    /** [offset] 0 = this week, -1 = last week, ... (weeks start on Monday). */
    fun summary(
        offset: Int, stepsByDay: Map<LocalDate, Long>, sessions: List<ActivitySession>, s: Settings,
        today: LocalDate = LocalDate.now(),
    ): WeekSummary {
        val start = today.with(DayOfWeek.MONDAY).plusWeeks(offset.toLong())
        val days = (0..6).map {
            val d = start.plusDays(it.toLong())
            val future = d.isAfter(today)
            val steps = if (future) 0L else stepsByDay[d] ?: 0L
            WeekDay(d, steps, if (future) 0 else points(d, steps, sessions), future)
        }
        return WeekSummary(start, days, days.sumOf { it.steps }, days.sumOf { it.points }, stepGoal(s), s.weeklyPointsGoal)
    }

    /** Whether the step goal was met in each of the last [weeks] weeks, oldest first. */
    fun recentWeeks(stepsByDay: Map<LocalDate, Long>, s: Settings, weeks: Int = 8, today: LocalDate = LocalDate.now()): List<Pair<LocalDate, Boolean>> =
        (weeks - 1 downTo 0).map { w ->
            val start = today.with(DayOfWeek.MONDAY).minusWeeks(w.toLong())
            val total = (0..6).sumOf { stepsByDay[start.plusDays(it.toLong())] ?: 0L }
            start to (total >= stepGoal(s))
        }
}
