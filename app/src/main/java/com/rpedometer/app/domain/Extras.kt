package com.rpedometer.app.domain

import java.time.LocalDate

/** Rough estimates; Health Connect distance is preferred when available. */
object Estimates {
    fun distanceKm(steps: Long, measuredMeters: Double): Double =
        if (measuredMeters > 0) measuredMeters / 1000 else steps * 0.00075

    fun calories(steps: Long): Int = (steps * 0.04).toInt()
    fun activeMinutes(steps: Long): Int = (steps / 100).toInt()
}

object Challenges {
    private val tips = listOf(
        "🚶" to "Take a 10-minute walk after lunch — it adds about 1,000 steps.",
        "🪜" to "Skip the lift today and take the stairs.",
        "📞" to "Pace around while you're on your next phone call.",
        "🅿️" to "Park a little farther away and enjoy the extra steps.",
        "🚴" to "Swap one short drive for a bike ride today.",
        "🌇" to "Golden-hour walk? Your streak will thank you.",
        "👟" to "A brisk 5-minute warm-up walk wakes up your whole day.",
    )

    fun today(date: LocalDate) = tips[date.dayOfYear % tips.size]
}
