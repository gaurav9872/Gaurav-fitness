package com.example.model

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.pow
import kotlin.math.roundToInt

data class RoutePoint(
    val latitude: Double,
    val longitude: Double,
    val timestampMillis: Long,
    val altitudeMeters: Double = 0.0,
    val speedMps: Float = 0f,
    val accuracyMeters: Float = 0f
)

data class KmSplit(
    val kmIndex: Int,
    val splitDurationMillis: Long,
    val cumulativeDurationMillis: Long,
    val paceSecondsPerKm: Double
)

data class RunSession(
    val id: Long = 0L,
    val startTimeMillis: Long,
    val endTimeMillis: Long,
    val durationMillis: Long,
    val distanceMeters: Double,
    val avgPaceSecPerKm: Double,
    val avgSpeedKmh: Double,
    val maxSpeedKmh: Double,
    val caloriesBurned: Double,
    val routePoints: List<RoutePoint>,
    val splits: List<KmSplit>,
    val notes: String = "",
    val elevationGainMeters: Double = 0.0,
    val elevationLossMeters: Double = 0.0
) {
    val distanceKm: Double get() = distanceMeters / 1000.0
}

data class IntervalConfig(
    val enabled: Boolean = false,
    val runDurationSec: Int = 120,
    val walkDurationSec: Int = 60,
    val rounds: Int = 6
)

data class UserProfile(
    val runnerName: String = "Gaurav Agnihotri",
    val weightKg: Double = 70.0,
    val heightCm: Double = 175.0,
    val dailyGoalKm: Double = 5.0,
    val voiceAnnouncementsEnabled: Boolean = true,
    val voiceIntervalMeters: Int = 500,
    val batterySaverGps: Boolean = false,
    val dailyWaterGoalMl: Int = 2500,
    val hydrationRemindersEnabled: Boolean = false,
    val hydrationReminderIntervalMin: Int = 60,
    val sosContactName: String = "",
    val sosContactPhone: String = "",
    val sosIncludeLiveLocation: Boolean = true,
    val intervalConfig: IntervalConfig = IntervalConfig(),
    val coachAvatarPath: String = ""
) {
    val bmi: Double
        get() {
            val heightM = (heightCm / 100.0).coerceAtLeast(0.5)
            return weightKg / heightM.pow(2)
        }

    val bmiCategory: String
        get() = when {
            bmi < 18.5 -> "Underweight"
            bmi < 25.0 -> "Optimal"
            bmi < 30.0 -> "Overweight"
            else -> "High"
        }
}

enum class StatsPeriod(val label: String) {
    DAILY("Daily"),
    WEEKLY("Weekly"),
    MONTHLY("Monthly")
}

data class ChartBarPoint(
    val label: String,
    val fullLabel: String,
    val distanceKm: Double,
    val calories: Double,
    val durationMillis: Long,
    val runCount: Int
)

data class PeriodSummary(
    val period: StatsPeriod,
    val totalDistanceKm: Double,
    val totalDurationMillis: Long,
    val totalCalories: Double,
    val totalRuns: Int,
    val avgPaceSecPerKm: Double,
    val bars: List<ChartBarPoint>
)

data class DistancePersonalBest(
    val distanceLabel: String,
    val targetMeters: Double,
    val bestDurationMillis: Long?,
    val paceSecPerKm: Double?,
    val achievedDateMillis: Long?
)

data class PersonalRecords(
    val longestRunKm: Double = 0.0,
    val longestRunDateMillis: Long? = null,
    val fastestPaceSecPerKm: Double? = null,
    val fastestPaceDateMillis: Long? = null,
    val maxCaloriesInRun: Double = 0.0,
    val maxCaloriesDateMillis: Long? = null,
    val totalLifetimeKm: Double = 0.0,
    val totalLifetimeRuns: Int = 0,
    val totalElevationGainMeters: Double = 0.0,
    val currentStreakDays: Int = 0,
    val distancePbs: List<DistancePersonalBest> = emptyList()
)

data class AchievementBadge(
    val id: String,
    val title: String,
    val description: String,
    val targetLabel: String,
    val progress: Float,
    val unlocked: Boolean,
    val iconKey: String
)

data class WaterLog(
    val id: Long = 0L,
    val dateKey: String,
    val amountMl: Int,
    val timestampMillis: Long
)

data class RestDayLog(
    val dateKey: String,
    val note: String = "Scheduled Rest Day",
    val timestampMillis: Long = System.currentTimeMillis()
)

enum class RecoveryLevel(val label: String) {
    READY("Ready to Push"),
    MODERATE("Steady Training"),
    ACTIVE_RECOVERY("Active Recovery"),
    REST_RECOMMENDED("Rest Day Advised")
}

data class RecoveryRecommendation(
    val level: RecoveryLevel,
    val readinessScore: Int,
    val headline: String,
    val advice: String,
    val last7DaysKm: Double,
    val restDaysThisWeek: Int,
    val isTodayRestDay: Boolean
)

data class CalendarDaySummary(
    val dateKey: String,
    val dayOfMonth: Int,
    val distanceKm: Double,
    val durationMillis: Long,
    val calories: Double,
    val elevationGainMeters: Double,
    val runCount: Int,
    val isRestDay: Boolean,
    val isGoalMet: Boolean,
    val isToday: Boolean
)

object RunMetricsCalculator {

    fun calculateCalories(
        distanceMeters: Double,
        durationMillis: Long,
        weightKg: Double,
        heightCm: Double
    ): Double {
        if (distanceMeters <= 0.0 || durationMillis <= 0L) return 0.0
        val distanceKm = distanceMeters / 1000.0
        val durationHours = durationMillis / 3_600_000.0
        val speedKmh = if (durationHours > 0.0) distanceKm / durationHours else 0.0

        val heightFactor = (0.92 + ((heightCm.coerceIn(130.0, 220.0) - 130.0) / 90.0) * 0.16)

        val met = when {
            speedKmh < 4.5 -> 3.5
            speedKmh < 6.5 -> 6.0
            speedKmh < 8.0 -> 8.3
            speedKmh < 9.7 -> 9.8
            speedKmh < 11.3 -> 11.0
            speedKmh < 12.9 -> 11.8
            speedKmh < 14.5 -> 12.8
            else -> 14.5
        }

        val metCalories = met * weightKg * durationHours * heightFactor
        val distanceCalories = distanceKm * weightKg * 1.036 * heightFactor
        return ((metCalories * 0.45) + (distanceCalories * 0.55)).coerceAtLeast(0.0)
    }

    fun calculatePaceSecPerKm(distanceMeters: Double, durationMillis: Long): Double {
        if (distanceMeters < 10.0 || durationMillis <= 0L) return 0.0
        val distanceKm = distanceMeters / 1000.0
        val durationSec = durationMillis / 1000.0
        val pace = durationSec / distanceKm
        return pace.coerceIn(0.0, 3600.0)
    }

    fun calculatePaceFromSpeedKmh(speedKmh: Double): Double {
        if (speedKmh < 0.8) return 0.0
        return (3600.0 / speedKmh).coerceIn(0.0, 3600.0)
    }

    fun calculateSpeedKmh(distanceMeters: Double, durationMillis: Long): Double {
        if (distanceMeters <= 0.0 || durationMillis <= 0L) return 0.0
        val hours = durationMillis / 3_600_000.0
        return (distanceMeters / 1000.0) / hours
    }

    fun formatDuration(millis: Long): String {
        val totalSeconds = (millis / 1000L).coerceAtLeast(0L)
        val hours = totalSeconds / 3600L
        val minutes = (totalSeconds % 3600L) / 60L
        val seconds = totalSeconds % 60L
        return if (hours > 0L) {
            String.format(Locale.US, "%02d:%02d:%02d", hours, minutes, seconds)
        } else {
            String.format(Locale.US, "%02d:%02d", minutes, seconds)
        }
    }

    fun formatFullClock(millis: Long): String {
        val totalSeconds = (millis / 1000L).coerceAtLeast(0L)
        val hours = totalSeconds / 3600L
        val minutes = (totalSeconds % 3600L) / 60L
        val seconds = totalSeconds % 60L
        return String.format(Locale.US, "%02d:%02d:%02d", hours, minutes, seconds)
    }

    fun formatTimerSeconds(totalSeconds: Int): String {
        val safe = totalSeconds.coerceAtLeast(0)
        val mins = safe / 60
        val secs = safe % 60
        return String.format(Locale.US, "%02d:%02d", mins, secs)
    }

    fun formatPace(secPerKm: Double): String {
        if (secPerKm <= 0.0 || secPerKm.isNaN() || secPerKm.isInfinite() || secPerKm >= 3599.0) {
            return "--:--"
        }
        val rounded = secPerKm.roundToInt()
        val mins = rounded / 60
        val secs = rounded % 60
        return String.format(Locale.US, "%d:%02d", mins, secs)
    }

    fun formatDistanceKm(distanceMeters: Double): String {
        return String.format(Locale.US, "%.2f", (distanceMeters / 1000.0).coerceAtLeast(0.0))
    }

    fun formatSpeedKmh(speedKmh: Double): String {
        return String.format(Locale.US, "%.1f", speedKmh.coerceAtLeast(0.0))
    }

    fun formatCalories(kcal: Double): String {
        return kcal.roundToInt().coerceAtLeast(0).toString()
    }

    fun formatElevation(meters: Double): String {
        return "${meters.roundToInt().coerceAtLeast(0)} m"
    }

    fun formatDateShort(millis: Long): String {
        val fmt = SimpleDateFormat("dd MMM yyyy", Locale.getDefault())
        return fmt.format(Date(millis))
    }

    fun formatDateTime(millis: Long): String {
        val fmt = SimpleDateFormat("EEE, dd MMM • hh:mm a", Locale.getDefault())
        return fmt.format(Date(millis))
    }

    fun dateKeyFor(millis: Long): String {
        val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        return fmt.format(Date(millis))
    }

    fun formatSpokenDuration(millis: Long): String {
        val totalSeconds = (millis / 1000L).coerceAtLeast(0L)
        val hours = totalSeconds / 3600L
        val minutes = (totalSeconds % 3600L) / 60L
        val seconds = totalSeconds % 60L
        return buildString {
            if (hours > 0) append("$hours hour${if (hours > 1) "s" else ""} ")
            if (minutes > 0) append("$minutes minute${if (minutes > 1) "s" else ""} ")
            append("$seconds second${if (seconds != 1L) "s" else ""}")
        }.trim()
    }

    fun formatSpokenPace(secPerKm: Double): String {
        if (secPerKm <= 0.0 || secPerKm >= 3599.0) return "not available"
        val rounded = secPerKm.roundToInt()
        val mins = rounded / 60
        val secs = rounded % 60
        return "$mins minutes and $secs seconds per kilometer"
    }
}
