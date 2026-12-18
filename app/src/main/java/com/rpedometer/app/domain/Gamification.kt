package com.rpedometer.app.domain

import com.rpedometer.app.data.Settings
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.format.TextStyle
import java.util.Locale

data class LevelInfo(val level: Int, val title: String, val xp: Long, val floor: Long, val next: Long?) {
    val progress: Float get() = if (next == null) 1f else ((xp - floor).toFloat() / (next - floor)).coerceIn(0f, 1f)
}

data class Challenge(
    val emoji: String, val title: String, val desc: String,
    val progress: Float, val label: String, val xp: Int,
) { val done get() = progress >= 1f }

data class Achievement(val emoji: String, val title: String, val desc: String, val unlocked: Boolean)

data class Insights(
    val bestDay: DayStats?,
    val lifetime: Long,
    val goalRate: Int,
    val topWeekday: DayOfWeek?,
    val topWeekdayAvg: Long,
    val monthSteps: Long,
    val lastMonthSamePeriod: Long,
    val avg30: Long,
)

object Gamification {
    private val titles = listOf("Rookie", "Walker", "Strider", "Pacer", "Trekker", "Ranger", "Voyager", "Champion", "Legend", "Mythic")
    private val floors = longArrayOf(0, 500, 1500, 3500, 7000, 12000, 20000, 32000, 50000, 80000)

    /** 1 XP per 100 steps, +25 for every day the goal is reached. */
    fun xp(stepsByDay: Map<LocalDate, Long>, goal: Int): Long =
        stepsByDay.values.sum() / 100 + stepsByDay.values.count { it >= goal } * 25L

    fun level(xp: Long): LevelInfo {
        var i = 0
        while (i + 1 < floors.size && xp >= floors[i + 1]) i++
        return LevelInfo(i + 1, titles[i], xp, floors[i], floors.getOrNull(i + 1))
    }

    fun badgeEmoji(m: Int) = when {
        m >= 365 -> "👑"
        m >= 100 -> "🏆"
        m >= 30 -> "🥇"
        m >= 14 -> "🥈"
        m >= 7 -> "🥉"
        else -> "⭐"
    }

    fun weeklyChallenges(
        stepsByDay: Map<LocalDate, Long>, sessions: List<ActivitySession>, goal: Int, today: LocalDate,
    ): List<Challenge> {
        val monday = today.with(DayOfWeek.MONDAY)
        val steps = (0..6).map { monday.plusDays(it.toLong()) }.filter { !it.isAfter(today) }.map { stepsByDay[it] ?: 0L }
        val week = steps.sum()
        val hit = steps.count { it >= goal }
        val thisWeek = sessions.filter { !it.start.toLocalDate().isBefore(monday) }
        val rideKm = thisWeek.filter { it.type == ActivityType.CYCLING }.sumOf { it.distanceMeters } / 1000
        val longWalk = thisWeek.filter { it.type == ActivityType.WALKING || it.type == ActivityType.HIKING }
            .maxOfOrNull { it.duration.toMinutes() } ?: 0L
        val best = steps.maxOrNull() ?: 0L
        fun f(v: Number, t: Number) = (v.toFloat() / t.toFloat()).coerceIn(0f, 1f)
        return listOf(
            Challenge("🏃", "Weekly walker", "Walk %,d steps this week".format(goal * 6L), f(week, goal * 6L), "%,d / %,d".format(week, goal * 6L), 150),
            Challenge("📅", "Consistency", "Reach your goal on 5 days", f(hit, 5), "$hit / 5 days", 100),
            Challenge("🚴", "Pedal power", "Ride 15 km this week", f(rideKm, 15), "%.1f / 15 km".format(rideKm), 120),
            Challenge("🥾", "Long haul", "Do one 45-minute walk", f(longWalk, 45), "$longWalk / 45 min", 80),
            Challenge("💥", "Big day", "Hit 150% of your goal in a day", f(best, goal * 1.5), "%,d / %,d".format(best, (goal * 1.5).toLong()), 100),
        )
    }

    fun achievements(stepsByDay: Map<LocalDate, Long>, sessions: List<ActivitySession>, bestStreak: Int): List<Achievement> {
        val life = stepsByDay.values.sum()
        val best = stepsByDay.values.maxOrNull() ?: 0L
        val streaks = StreakCalculator.MILESTONES.map {
            Achievement(badgeEmoji(it), "$it days", "Reach a $it-day streak", bestStreak >= it)
        }
        return streaks + listOf(
            Achievement("🔟", "10K Club", "10,000 steps in a day", best >= 10_000),
            Achievement("⚡", "Power walker", "15,000 steps in a day", best >= 15_000),
            Achievement("🌍", "100K steps", "100,000 lifetime steps", life >= 100_000),
            Achievement("🚀", "500K steps", "500,000 lifetime steps", life >= 500_000),
            Achievement("💎", "1M steps", "1,000,000 lifetime steps", life >= 1_000_000),
            Achievement("🚴", "Cyclist", "Log a cycling workout", sessions.any { it.type == ActivityType.CYCLING }),
            Achievement("🧭", "Explorer", "A single workout over 10 km", sessions.any { it.distanceMeters >= 10_000 }),
        )
    }

    fun insights(stepsByDay: Map<LocalDate, Long>, goal: Int, today: LocalDate): Insights {
        val past = stepsByDay.filter { !it.key.isAfter(today) }
        val best = past.maxByOrNull { it.value }?.let { DayStats(it.key, it.value) }
        val active = past.filter { it.value > 0 }
        val byWeekday = active.entries.groupBy { it.key.dayOfWeek }.mapValues { e -> e.value.sumOf { it.value } / e.value.size }
        val top = byWeekday.maxByOrNull { it.value }
        val monthStart = today.withDayOfMonth(1)
        val prevStart = monthStart.minusMonths(1)
        val prevEnd = prevStart.plusDays((today.dayOfMonth - 1).toLong())
        val last30 = (0L until 30L).map { past[today.minusDays(it)] ?: 0L }
        return Insights(
            bestDay = best,
            lifetime = past.values.sum(),
            goalRate = if (active.isEmpty()) 0 else (active.count { it.value >= goal } * 100 / active.size),
            topWeekday = top?.key, topWeekdayAvg = top?.value ?: 0L,
            monthSteps = past.filter { !it.key.isBefore(monthStart) }.values.sum(),
            lastMonthSamePeriod = past.filter { !it.key.isBefore(prevStart) && !it.key.isAfter(prevEnd) }.values.sum(),
            avg30 = last30.sum() / 30,
        )
    }

    fun weekdayName(d: DayOfWeek): String = d.getDisplayName(TextStyle.FULL, Locale.getDefault())
}

/** Everything the UI derives from raw Health Connect data + settings. */
class Derived(
    val today: LocalDate,
    val streak: Streak,
    val history: List<DayStats>, // newest first, 35 days
    val level: LevelInfo,
    val challenges: List<Challenge>,
    val achievements: List<Achievement>,
    val insights: Insights,
) {
    companion object {
        fun compute(stepsByDay: Map<LocalDate, Long>, sessions: List<ActivitySession>, s: Settings, today: LocalDate = LocalDate.now()): Derived {
            val rest = if (s.restDay in 1..7) DayOfWeek.of(s.restDay) else null
            val streak = StreakCalculator.compute(stepsByDay, s.dailyGoal, today, rest)
            return Derived(
                today, streak,
                (0L until 35L).map { today.minusDays(it) }.map { DayStats(it, stepsByDay[it] ?: 0L) },
                Gamification.level(Gamification.xp(stepsByDay, s.dailyGoal)),
                Gamification.weeklyChallenges(stepsByDay, sessions, s.dailyGoal, today),
                Gamification.achievements(stepsByDay, sessions, streak.best),
                Gamification.insights(stepsByDay, s.dailyGoal, today),
            )
        }
    }
}
