package com.rpedometer.app.domain

import java.time.DayOfWeek
import java.time.LocalDate

object StreakCalculator {
    val MILESTONES = listOf(3, 7, 14, 30, 60, 100, 200, 365)

    /**
     * A day counts when steps >= goal. The current streak is the run of
     * consecutive qualifying days ending today; if today is not done yet it
     * ends yesterday, so the streak is "at risk" rather than lost.
     * A [restDay] never breaks the streak (it still counts if you walk).
     */
    fun compute(
        stepsByDay: Map<LocalDate, Long>, goal: Int, today: LocalDate, restDay: DayOfWeek? = null,
    ): Streak {
        fun met(d: LocalDate) = (stepsByDay[d] ?: 0L) >= goal

        val todayDone = met(today)
        var current = 0
        for (i in 0..400) {
            val d = today.minusDays(i.toLong())
            if (met(d)) current++
            else if (i == 0 || d.dayOfWeek == restDay) continue
            else break
        }

        var best = 0
        var run = 0
        val first = stepsByDay.keys.minOrNull()
        if (first != null) {
            var d: LocalDate = first
            while (!d.isAfter(today)) {
                if (met(d)) {
                    run++
                    if (run > best) best = run
                } else if (d.dayOfWeek != restDay) {
                    run = 0
                }
                d = d.plusDays(1)
            }
        }
        return Streak(current, maxOf(best, current), todayDone)
    }

    fun nextMilestone(streak: Int): Int? = MILESTONES.firstOrNull { it > streak }
}
