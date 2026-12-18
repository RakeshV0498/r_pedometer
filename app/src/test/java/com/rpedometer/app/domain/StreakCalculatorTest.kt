package com.rpedometer.app.domain

import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class StreakCalculatorTest {
    private val today = LocalDate.of(2026, 12, 18)

    private fun days(vararg stepsFromToday: Long) =
        stepsFromToday.mapIndexed { i, s -> today.minusDays(i.toLong()) to s }.toMap()

    @Test fun streakIncludesToday() {
        val s = StreakCalculator.compute(days(9000, 8500, 8000, 100), 8000, today)
        assertEquals(3, s.current); assertTrue(s.todayDone)
    }

    @Test fun todayNotDoneKeepsStreakAlive() {
        val s = StreakCalculator.compute(days(2000, 9000, 9000), 8000, today)
        assertEquals(2, s.current); assertFalse(s.todayDone)
    }

    @Test fun missedYesterdayBreaksStreak() {
        val s = StreakCalculator.compute(days(2000, 100, 9000), 8000, today)
        assertEquals(0, s.current)
    }

    @Test fun bestStreakFromHistory() {
        val s = StreakCalculator.compute(days(0, 0, 9000, 9000, 9000, 9000, 0, 9000), 8000, today)
        assertEquals(0, s.current); assertEquals(4, s.best)
    }

    @Test fun milestones() {
        assertEquals(3, StreakCalculator.nextMilestone(0))
        assertEquals(14, StreakCalculator.nextMilestone(7))
        assertEquals(null, StreakCalculator.nextMilestone(365))
    }

    @Test fun restDayDoesNotBreakStreak() {
        // today is Friday 2026-12-18; Wednesday (3 days ago... index 2) is a rest day with no steps
        val rest = today.minusDays(2).dayOfWeek
        val s = StreakCalculator.compute(days(9000, 9000, 0, 9000), 8000, today, rest)
        assertEquals(3, s.current)
        assertEquals(2, StreakCalculator.compute(days(9000, 9000, 0, 9000), 8000, today, null).current)
    }
}
