package com.rpedometer.app.domain

object Motivation {
    fun message(steps: Long, goal: Int, streak: Streak, hour: Int): String {
        val left = (goal - steps).coerceAtLeast(0)
        val pct = if (goal > 0) steps * 100 / goal else 0
        return when {
            steps >= goal && streak.current in StreakCalculator.MILESTONES ->
                "🏆 ${streak.current}-day streak! You're unstoppable."
            steps >= goal -> "🎉 Goal smashed! Streak extended to ${streak.current} days."
            pct >= 75 -> "So close! Just %,d steps to keep your streak alive.".format(left)
            pct >= 40 && streak.current > 0 ->
                "Halfway there. %,d steps protect your ${streak.current}-day streak.".format(left)
            streak.current >= 3 && hour >= 17 ->
                "🔥 ${streak.current}-day streak on the line — a short walk does it (%,d steps).".format(left)
            hour < 10 -> "Good morning! A brisk walk now sets up the whole day."
            steps == 0L -> "Lace up — your first steps today start the streak."
            else -> "Every step counts. %,d to go!".format(left)
        }
    }

    fun streakHint(streak: Streak): String {
        val next = StreakCalculator.nextMilestone(streak.current)
        return when {
            streak.current == 0 -> "Hit your goal today to start a streak."
            next == null -> "Legendary consistency."
            else -> "${next - streak.current} more day${if (next - streak.current == 1) "" else "s"} to the $next-day badge."
        }
    }
}
