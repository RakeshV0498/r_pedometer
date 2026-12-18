package com.rpedometer.app.domain

import java.time.LocalDate

/** Estimates from the user's profile; measured Health Connect values are preferred when present. */
object Estimates {
    fun distanceKm(steps: Long, measuredMeters: Double, heightCm: Int): Double =
        if (measuredMeters > 0) measuredMeters / 1000 else steps * (heightCm * 0.415 / 100) / 1000

    /** Walking burns roughly 0.53 kcal per kg per km. */
    fun calories(distanceKm: Double, weightKg: Int, measuredActiveKcal: Double): Int =
        if (measuredActiveKcal > 0) measuredActiveKcal.toInt() else (distanceKm * weightKg * 0.53).toInt()

    fun activeMinutes(steps: Long): Int = (steps / 110).toInt()

    fun distanceLabel(km: Double, miles: Boolean) =
        if (miles) "%.2f".format(km * 0.621371) to "mi" else "%.2f".format(km) to "km"
}

object Challenges {
    private val tips = listOf(
        "🚶" to "Take a 10-minute walk after lunch — it adds about 1,000 steps.",
        "🪜" to "Skip the lift today and take the stairs.",
        "📞" to "Pace around while you're on your next phone call.",
        "🅿️" to "Park a little farther away and enjoy the extra steps.",
        "🚴" to "Swap one short drive for a bike ride today.",
        "🌇" to "A golden-hour walk? Your streak will thank you.",
        "👟" to "A brisk 5-minute warm-up walk wakes up your whole day.",
    )

    fun today(date: LocalDate) = tips[date.dayOfYear % tips.size]
}
