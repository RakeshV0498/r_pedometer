package com.rpedometer.app.data

import android.content.Context
import android.content.Intent
import androidx.health.connect.client.HealthConnectClient
import androidx.health.connect.client.permission.HealthPermission
import androidx.health.connect.client.records.DistanceRecord
import androidx.health.connect.client.records.ExerciseSessionRecord
import androidx.health.connect.client.records.StepsRecord
import androidx.health.connect.client.request.AggregateGroupByPeriodRequest
import androidx.health.connect.client.request.AggregateRequest
import androidx.health.connect.client.request.ReadRecordsRequest
import androidx.health.connect.client.time.TimeRangeFilter
import com.rpedometer.app.domain.ActivitySession
import com.rpedometer.app.domain.ActivityType
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.Period
import java.time.ZoneId

/**
 * Reads fitness data from Health Connect. Zepp (Amazfit) and Google Fit both
 * sync into Health Connect, which de-duplicates overlapping step data, so one
 * integration covers both apps.
 */
class HealthRepository(private val context: Context) {

    companion object {
        val corePermissions = setOf(
            HealthPermission.getReadPermission(StepsRecord::class),
            HealthPermission.getReadPermission(DistanceRecord::class),
            HealthPermission.getReadPermission(ExerciseSessionRecord::class),
        )

        /** Also asks for background reads so reminders can show live progress. */
        val requestedPermissions = corePermissions + HealthPermission.PERMISSION_READ_HEALTH_DATA_IN_BACKGROUND

        private const val PROVIDER = "com.google.android.apps.healthdata"
    }

    enum class Availability { AVAILABLE, NEEDS_INSTALL_OR_UPDATE, UNSUPPORTED }

    fun availability(): Availability = when (HealthConnectClient.getSdkStatus(context)) {
        HealthConnectClient.SDK_AVAILABLE -> Availability.AVAILABLE
        HealthConnectClient.SDK_UNAVAILABLE_PROVIDER_UPDATE_REQUIRED -> Availability.NEEDS_INSTALL_OR_UPDATE
        else -> Availability.UNSUPPORTED
    }

    private val client: HealthConnectClient by lazy { HealthConnectClient.getOrCreate(context) }

    suspend fun hasCorePermissions(): Boolean =
        client.permissionController.getGrantedPermissions().containsAll(corePermissions)

    /** Intent that opens the Health Connect app (data sources / permissions screen). */
    fun settingsIntent(): Intent = Intent(HealthConnectClient.ACTION_HEALTH_CONNECT_SETTINGS)

    fun installIntent(): Intent = Intent(Intent.ACTION_VIEW).apply {
        setPackage("com.android.vending")
        data = android.net.Uri.parse("market://details?id=$PROVIDER&url=healthconnect%3A%2F%2Fonboarding")
        putExtra("overlay", true)
        putExtra("callerId", context.packageName)
    }

    /** Total steps per local day, inclusive of both ends. Missing days are 0. */
    suspend fun stepsPerDay(from: LocalDate, to: LocalDate): Map<LocalDate, Long> {
        val result = client.aggregateGroupByPeriod(
            AggregateGroupByPeriodRequest(
                metrics = setOf(StepsRecord.COUNT_TOTAL),
                timeRangeFilter = TimeRangeFilter.between(from.atStartOfDay(), to.plusDays(1).atStartOfDay()),
                timeRangeSlicer = Period.ofDays(1),
            )
        )
        val map = HashMap<LocalDate, Long>()
        var d = from
        while (!d.isAfter(to)) { map[d] = 0L; d = d.plusDays(1) }
        for (g in result) map[g.startTime.toLocalDate()] = g.result[StepsRecord.COUNT_TOTAL] ?: 0L
        return map
    }

    suspend fun todaySteps(): Long {
        val today = LocalDate.now()
        return stepsPerDay(today, today)[today] ?: 0L
    }

    suspend fun distanceTodayMeters(): Double {
        val start = LocalDate.now().atStartOfDay(ZoneId.systemDefault()).toInstant()
        return client.aggregate(
            AggregateRequest(setOf(DistanceRecord.DISTANCE_TOTAL), TimeRangeFilter.between(start, Instant.now()))
        )[DistanceRecord.DISTANCE_TOTAL]?.inMeters ?: 0.0
    }

    /** Walks, rides, runs and hikes recorded by the connected apps/watch. */
    suspend fun sessions(from: LocalDate, to: LocalDate): List<ActivitySession> {
        val zone = ZoneId.systemDefault()
        val filter = TimeRangeFilter.between(
            from.atStartOfDay(zone).toInstant(),
            to.plusDays(1).atStartOfDay(zone).toInstant(),
        )
        val records = mutableListOf<ExerciseSessionRecord>()
        var token: String? = null
        do {
            val page = client.readRecords(
                ReadRecordsRequest(ExerciseSessionRecord::class, filter, pageSize = 100, pageToken = token)
            )
            records += page.records
            token = page.pageToken
        } while (token != null && records.size < 300)

        return records.sortedByDescending { it.startTime }.map { r ->
            val meters = runCatching {
                client.aggregate(
                    AggregateRequest(
                        setOf(DistanceRecord.DISTANCE_TOTAL),
                        TimeRangeFilter.between(r.startTime, r.endTime),
                    )
                )[DistanceRecord.DISTANCE_TOTAL]?.inMeters
            }.getOrNull() ?: 0.0
            ActivitySession(
                type = r.exerciseType.toActivityType(),
                start = r.startTime.atZone(zone).toLocalDateTime(),
                duration = Duration.between(r.startTime, r.endTime),
                distanceMeters = meters,
                source = r.metadata.dataOrigin.packageName.toSourceName(),
            )
        }
    }

    private fun Int.toActivityType() = when (this) {
        ExerciseSessionRecord.EXERCISE_TYPE_WALKING -> ActivityType.WALKING
        ExerciseSessionRecord.EXERCISE_TYPE_BIKING,
        ExerciseSessionRecord.EXERCISE_TYPE_BIKING_STATIONARY -> ActivityType.CYCLING
        ExerciseSessionRecord.EXERCISE_TYPE_RUNNING,
        ExerciseSessionRecord.EXERCISE_TYPE_RUNNING_TREADMILL -> ActivityType.RUNNING
        ExerciseSessionRecord.EXERCISE_TYPE_HIKING -> ActivityType.HIKING
        else -> ActivityType.OTHER
    }

    private fun String.toSourceName() = when {
        contains("zepp") || contains("huami") -> "Zepp"
        contains("fitness") || contains("gms") -> "Google Fit"
        else -> substringAfterLast('.')
    }
}
