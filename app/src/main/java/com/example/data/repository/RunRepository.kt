package com.example.data.repository

import android.content.Context
import android.content.Intent
import android.location.Location
import android.net.Uri
import androidx.core.content.FileProvider
import com.example.data.local.RestDayEntity
import com.example.data.local.RunSessionDao
import com.example.data.local.RunSessionEntity
import com.example.data.local.WaterLogEntity
import com.example.data.local.WellnessDao
import com.example.model.AchievementBadge
import com.example.model.CalendarDaySummary
import com.example.model.ChartBarPoint
import com.example.model.DistancePersonalBest
import com.example.model.PeriodSummary
import com.example.model.PersonalRecords
import com.example.model.RecoveryLevel
import com.example.model.RecoveryRecommendation
import com.example.model.RestDayLog
import com.example.model.RunMetricsCalculator
import com.example.model.RunSession
import com.example.model.StatsPeriod
import com.example.model.WaterLog
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import java.io.File
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

class RunRepository(
    private val dao: RunSessionDao,
    private val wellnessDao: WellnessDao
) {

    val allRuns: Flow<List<RunSession>> = dao.observeAllRuns().map { list ->
        list.map { it.toDomain() }
    }

    val allWaterLogs: Flow<List<WaterLog>> = wellnessDao.observeAllWaterLogs().map { list ->
        list.map { it.toDomain() }
    }

    val allRestDays: Flow<List<RestDayLog>> = wellnessDao.observeAllRestDays().map { list ->
        list.map { it.toDomain() }
    }

    fun observeRun(runId: Long): Flow<RunSession?> = dao.observeRunById(runId).map { it?.toDomain() }

    suspend fun saveRun(session: RunSession): Long =
        dao.insertRun(RunSessionEntity.fromDomain(session))

    suspend fun updateNotes(runId: Long, notes: String) =
        dao.updateRunNotes(runId, notes)

    suspend fun deleteRun(runId: Long) = dao.deleteRunById(runId)

    suspend fun getAllRunsSnapshot(): List<RunSession> =
        dao.getAllRunsSnapshot().map { it.toDomain() }

    suspend fun addWaterIntake(amountMl: Int, dateKey: String = RunMetricsCalculator.dateKeyFor(System.currentTimeMillis())) {
        wellnessDao.insertWaterLog(
            WaterLogEntity(
                dateKey = dateKey,
                amountMl = amountMl.coerceAtLeast(50),
                timestampMillis = System.currentTimeMillis()
            )
        )
    }

    suspend fun undoLastWaterIntake(dateKey: String = RunMetricsCalculator.dateKeyFor(System.currentTimeMillis())) {
        wellnessDao.deleteLatestWaterForDate(dateKey)
    }

    suspend fun setRestDay(dateKey: String, isRest: Boolean, note: String = "Recovery & Rest Day") {
        if (isRest) {
            wellnessDao.upsertRestDay(
                RestDayEntity(
                    dateKey = dateKey,
                    note = note,
                    timestampMillis = System.currentTimeMillis()
                )
            )
        } else {
            wellnessDao.deleteRestDay(dateKey)
        }
    }

    fun computeTodayDistanceKm(runs: List<RunSession>): Double {
        val todayStart = startOfDayMillis(System.currentTimeMillis())
        return runs.filter { it.startTimeMillis >= todayStart }
            .sumOf { it.distanceKm }
    }

    fun computePeriodSummary(runs: List<RunSession>, period: StatsPeriod): PeriodSummary {
        val now = System.currentTimeMillis()
        val bars = when (period) {
            StatsPeriod.DAILY -> buildDailyBars(runs, now)
            StatsPeriod.WEEKLY -> buildWeeklyBars(runs, now)
            StatsPeriod.MONTHLY -> buildMonthlyBars(runs, now)
        }
        val totalDistance = bars.sumOf { it.distanceKm }
        val totalDuration = bars.sumOf { it.durationMillis }
        val totalCalories = bars.sumOf { it.calories }
        val totalRuns = bars.sumOf { it.runCount }
        val avgPace = if (totalDistance > 0.01 && totalDuration > 0L) {
            RunMetricsCalculator.calculatePaceSecPerKm(totalDistance * 1000.0, totalDuration)
        } else 0.0

        return PeriodSummary(
            period = period,
            totalDistanceKm = totalDistance,
            totalDurationMillis = totalDuration,
            totalCalories = totalCalories,
            totalRuns = totalRuns,
            avgPaceSecPerKm = avgPace,
            bars = bars
        )
    }

    fun computePersonalRecords(runs: List<RunSession>): PersonalRecords {
        val targets = listOf(
            "1 KM" to 1000.0,
            "2 KM" to 2000.0,
            "5 KM" to 5000.0,
            "10 KM" to 10000.0
        )
        val distancePbs = targets.map { (label, meters) ->
            computeBestForTargetDistance(runs, label, meters)
        }

        if (runs.isEmpty()) {
            return PersonalRecords(distancePbs = distancePbs)
        }
        val longest = runs.maxByOrNull { it.distanceMeters }
        val fastest = runs
            .filter { it.distanceMeters >= 500.0 && it.avgPaceSecPerKm > 0.0 }
            .minByOrNull { it.avgPaceSecPerKm }
            ?: runs.filter { it.avgPaceSecPerKm > 0.0 }.minByOrNull { it.avgPaceSecPerKm }
        val maxCal = runs.maxByOrNull { it.caloriesBurned }
        val streak = computeCurrentStreakDays(runs)

        return PersonalRecords(
            longestRunKm = longest?.distanceKm ?: 0.0,
            longestRunDateMillis = longest?.startTimeMillis,
            fastestPaceSecPerKm = fastest?.avgPaceSecPerKm,
            fastestPaceDateMillis = fastest?.startTimeMillis,
            maxCaloriesInRun = maxCal?.caloriesBurned ?: 0.0,
            maxCaloriesDateMillis = maxCal?.startTimeMillis,
            totalLifetimeKm = runs.sumOf { it.distanceKm },
            totalLifetimeRuns = runs.size,
            totalElevationGainMeters = runs.sumOf { it.elevationGainMeters },
            currentStreakDays = streak,
            distancePbs = distancePbs
        )
    }

    /**
     * Finds the true fastest contiguous effort covering [targetMeters] across all recorded runs,
     * scanning GPS route points with a sliding window, km splits, and full-run averages.
     */
    private fun computeBestForTargetDistance(
        runs: List<RunSession>,
        label: String,
        targetMeters: Double
    ): DistancePersonalBest {
        var bestDurationMs: Long? = null
        var bestDateMs: Long? = null
        val targetKmCount = (targetMeters / 1000.0).toInt()

        for (run in runs) {
            if (run.distanceMeters < targetMeters || run.durationMillis <= 0L) continue

            var candidateMs: Long? = null

            // 1) Sliding window on dense GPS route points for exact segment PB
            val pts = run.routePoints
            if (pts.size >= 4) {
                val cumDist = DoubleArray(pts.size)
                val results = FloatArray(1)
                for (i in 1 until pts.size) {
                    Location.distanceBetween(
                        pts[i - 1].latitude, pts[i - 1].longitude,
                        pts[i].latitude, pts[i].longitude,
                        results
                    )
                    cumDist[i] = cumDist[i - 1] + results[0].toDouble()
                }
                if (cumDist.last() >= targetMeters) {
                    var left = 0
                    for (right in 1 until pts.size) {
                        while (left < right && (cumDist[right] - cumDist[left + 1]) >= targetMeters) {
                            left++
                        }
                        val segDist = cumDist[right] - cumDist[left]
                        if (segDist >= targetMeters) {
                            val rawTime = (pts[right].timestampMillis - pts[left].timestampMillis).coerceAtLeast(1000L)
                            val normalized = (rawTime * (targetMeters / segDist)).toLong()
                            if (normalized > 120_000L * (targetMeters / 1000.0)) { // faster than world-record filter sanity (>2:00/km)
                                if (candidateMs == null || normalized < candidateMs) {
                                    candidateMs = normalized
                                }
                            }
                        }
                    }
                }
            }

            // 2) Contiguous KmSplit window check
            if (run.splits.size >= targetKmCount && targetKmCount > 0) {
                for (start in 0..(run.splits.size - targetKmCount)) {
                    var sumMs = 0L
                    for (k in 0 until targetKmCount) {
                        sumMs += run.splits[start + k].splitDurationMillis
                    }
                    if (sumMs > 0L && (candidateMs == null || sumMs < candidateMs)) {
                        candidateMs = sumMs
                    }
                }
            }

            // 3) Fallback proportional duration across full run
            if (candidateMs == null) {
                candidateMs = (run.durationMillis * (targetMeters / run.distanceMeters)).toLong()
            }

            if (candidateMs > 0L && (bestDurationMs == null || candidateMs < bestDurationMs)) {
                bestDurationMs = candidateMs
                bestDateMs = run.startTimeMillis
            }
        }

        val pace = bestDurationMs?.let { RunMetricsCalculator.calculatePaceSecPerKm(targetMeters, it) }
        return DistancePersonalBest(
            distanceLabel = label,
            targetMeters = targetMeters,
            bestDurationMillis = bestDurationMs,
            paceSecPerKm = pace,
            achievedDateMillis = bestDateMs
        )
    }

    fun buildCalendarMonth(
        runs: List<RunSession>,
        restDays: List<RestDayLog>,
        year: Int,
        monthZeroBased: Int,
        dailyGoalKm: Double
    ): List<CalendarDaySummary> {
        val cal = Calendar.getInstance().apply {
            set(Calendar.YEAR, year)
            set(Calendar.MONTH, monthZeroBased)
            set(Calendar.DAY_OF_MONTH, 1)
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val daysInMonth = cal.getActualMaximum(Calendar.DAY_OF_MONTH)
        val todayKey = RunMetricsCalculator.dateKeyFor(System.currentTimeMillis())
        val restSet = restDays.map { it.dateKey }.toHashSet()
        val runsByDate = runs.groupBy { RunMetricsCalculator.dateKeyFor(it.startTimeMillis) }

        return (1..daysInMonth).map { day ->
            cal.set(Calendar.DAY_OF_MONTH, day)
            val key = RunMetricsCalculator.dateKeyFor(cal.timeInMillis)
            val dayRuns = runsByDate[key].orEmpty()
            val distKm = dayRuns.sumOf { it.distanceKm }
            CalendarDaySummary(
                dateKey = key,
                dayOfMonth = day,
                distanceKm = distKm,
                durationMillis = dayRuns.sumOf { it.durationMillis },
                calories = dayRuns.sumOf { it.caloriesBurned },
                elevationGainMeters = dayRuns.sumOf { it.elevationGainMeters },
                runCount = dayRuns.size,
                isRestDay = restSet.contains(key),
                isGoalMet = distKm >= dailyGoalKm,
                isToday = key == todayKey
            )
        }
    }

    fun computeRecoveryRecommendation(
        runs: List<RunSession>,
        restDays: List<RestDayLog>,
        todayWaterMl: Int,
        waterGoalMl: Int,
        dailyGoalKm: Double
    ): RecoveryRecommendation {
        val now = System.currentTimeMillis()
        val todayKey = RunMetricsCalculator.dateKeyFor(now)
        val sevenDaysAgo = startOfDayMillis(now) - 6L * 86_400_000L
        val yesterdayStart = startOfDayMillis(now) - 86_400_000L
        val todayStart = startOfDayMillis(now)

        val recentRuns = runs.filter { it.startTimeMillis >= sevenDaysAgo }
        val last7Km = recentRuns.sumOf { it.distanceKm }
        val yesterdayRuns = runs.filter { it.startTimeMillis in yesterdayStart until todayStart }
        val yesterdayKm = yesterdayRuns.sumOf { it.distanceKm }
        val yesterdayElev = yesterdayRuns.sumOf { it.elevationGainMeters }
        val streak = computeCurrentStreakDays(runs)

        val restKeysLast7 = (0..6).map { offset ->
            RunMetricsCalculator.dateKeyFor(startOfDayMillis(now) - offset * 86_400_000L)
        }.toSet()
        val restCountWeek = restDays.count { restKeysLast7.contains(it.dateKey) }
        val isTodayRest = restDays.any { it.dateKey == todayKey }

        var score = 92
        if (streak >= 5) score -= 24 else if (streak >= 3) score -= 12
        if (yesterdayKm >= dailyGoalKm * 1.6) score -= 18 else if (yesterdayKm >= dailyGoalKm) score -= 8
        if (yesterdayElev >= 120.0) score -= 8
        if (restCountWeek >= 1) score += 6
        if (todayWaterMl < (waterGoalMl * 0.4)) score -= 6
        if (isTodayRest) score = (score + 10).coerceAtMost(95)
        score = score.coerceIn(30, 100)

        val (level, headline, advice) = when {
            isTodayRest -> Triple(
                RecoveryLevel.ACTIVE_RECOVERY,
                "Rest Day Active",
                "Focus on mobility, foam rolling, 8 hours of sleep, and hitting your ${waterGoalMl} ml water target."
            )
            streak >= 5 || yesterdayKm >= 12.0 -> Triple(
                RecoveryLevel.REST_RECOMMENDED,
                "Schedule a Recovery Day",
                "You've logged ${String.format(Locale.US, "%.1f", last7Km)} km across the last 7 days with a $streak-day streak. Taking a rest day lowers injury risk and boosts adaptation."
            )
            yesterdayKm >= dailyGoalKm * 1.2 || yesterdayElev >= 100.0 -> Triple(
                RecoveryLevel.ACTIVE_RECOVERY,
                "Easy Pace or Light Walk",
                "After yesterday's ${String.format(Locale.US, "%.1f", yesterdayKm)} km effort, keep today conversational or try a short walk/run interval session."
            )
            last7Km > 0.0 -> Triple(
                RecoveryLevel.MODERATE,
                "Primed for Steady Training",
                "Good training balance this week ($restCountWeek rest day${if (restCountWeek == 1) "" else "s"}). Ideal day for a threshold run or 500m-coached tempo session."
            )
            else -> Triple(
                RecoveryLevel.READY,
                "Fresh Legs — Ready to Go!",
                "You're well rested. Start with a 5-minute warm-up and aim for your ${String.format(Locale.US, "%.1f", dailyGoalKm)} km daily goal."
            )
        }

        return RecoveryRecommendation(
            level = level,
            readinessScore = score,
            headline = headline,
            advice = advice,
            last7DaysKm = last7Km,
            restDaysThisWeek = restCountWeek,
            isTodayRestDay = isTodayRest
        )
    }

    fun computeBadges(runs: List<RunSession>, dailyGoalKm: Double): List<AchievementBadge> {
        val totalKm = runs.sumOf { it.distanceKm }
        val longestKm = runs.maxOfOrNull { it.distanceKm } ?: 0.0
        val fastestPace = runs
            .filter { it.distanceMeters >= 1000.0 && it.avgPaceSecPerKm > 0.0 }
            .minOfOrNull { it.avgPaceSecPerKm }
        val maxCal = runs.maxOfOrNull { it.caloriesBurned } ?: 0.0
        val streak = computeCurrentStreakDays(runs)
        val bestDayKm = runs
            .groupBy { startOfDayMillis(it.startTimeMillis) }
            .values
            .maxOfOrNull { dayRuns -> dayRuns.sumOf { it.distanceKm } } ?: 0.0

        return listOf(
            AchievementBadge(
                id = "first_stride",
                title = "First Stride",
                description = "Complete your first tracked GPS run",
                targetLabel = "${runs.size.coerceAtMost(1)}/1 run",
                progress = if (runs.isNotEmpty()) 1f else 0f,
                unlocked = runs.isNotEmpty(),
                iconKey = "bolt"
            ),
            AchievementBadge(
                id = "goal_crusher",
                title = "Daily Goal",
                description = "Reach your daily distance target in a single day",
                targetLabel = String.format(Locale.US, "%.1f / %.1f km", bestDayKm.coerceAtMost(dailyGoalKm), dailyGoalKm),
                progress = (bestDayKm / dailyGoalKm.coerceAtLeast(0.5)).toFloat().coerceIn(0f, 1f),
                unlocked = bestDayKm >= dailyGoalKm,
                iconKey = "flag"
            ),
            AchievementBadge(
                id = "five_k",
                title = "5K Finisher",
                description = "Complete a single run of 5.0 KM or more",
                targetLabel = String.format(Locale.US, "%.1f / 5.0 km", longestKm.coerceAtMost(5.0)),
                progress = (longestKm / 5.0).toFloat().coerceIn(0f, 1f),
                unlocked = longestKm >= 5.0,
                iconKey = "medal"
            ),
            AchievementBadge(
                id = "ten_k",
                title = "10K Warrior",
                description = "Conquer a 10.0 KM run in one session",
                targetLabel = String.format(Locale.US, "%.1f / 10.0 km", longestKm.coerceAtMost(10.0)),
                progress = (longestKm / 10.0).toFloat().coerceIn(0f, 1f),
                unlocked = longestKm >= 10.0,
                iconKey = "trophy"
            ),
            AchievementBadge(
                id = "speed_demon",
                title = "Sub-5 Pace",
                description = "Maintain faster than 5:00 min/km over at least 1 KM",
                targetLabel = if (fastestPace != null) "${RunMetricsCalculator.formatPace(fastestPace)} /km" else "Target <5:00",
                progress = when {
                    fastestPace == null -> 0f
                    fastestPace <= 300.0 -> 1f
                    else -> (300.0 / fastestPace).toFloat().coerceIn(0f, 0.95f)
                },
                unlocked = fastestPace != null && fastestPace <= 300.0,
                iconKey = "speed"
            ),
            AchievementBadge(
                id = "calorie_torch",
                title = "Calorie Torch",
                description = "Burn 500+ kcal in a single running workout",
                targetLabel = "${maxCal.toInt().coerceAtMost(500)} / 500 kcal",
                progress = (maxCal / 500.0).toFloat().coerceIn(0f, 1f),
                unlocked = maxCal >= 500.0,
                iconKey = "flame"
            ),
            AchievementBadge(
                id = "streak_7",
                title = "7-Day Streak",
                description = "Log at least one run for 7 consecutive days",
                targetLabel = "${streak.coerceAtMost(7)} / 7 days",
                progress = (streak / 7f).coerceIn(0f, 1f),
                unlocked = streak >= 7,
                iconKey = "streak"
            ),
            AchievementBadge(
                id = "century_club",
                title = "100 KM Club",
                description = "Accumulate 100 total lifetime running kilometers",
                targetLabel = String.format(Locale.US, "%.1f / 100 km", totalKm.coerceAtMost(100.0)),
                progress = (totalKm / 100.0).toFloat().coerceIn(0f, 1f),
                unlocked = totalKm >= 100.0,
                iconKey = "crown"
            )
        )
    }

    private fun buildDailyBars(runs: List<RunSession>, nowMillis: Long): List<ChartBarPoint> {
        val dayFmt = SimpleDateFormat("EEE", Locale.getDefault())
        val fullFmt = SimpleDateFormat("EEE, dd MMM", Locale.getDefault())
        val cal = Calendar.getInstance().apply {
            timeInMillis = startOfDayMillis(nowMillis)
            add(Calendar.DAY_OF_YEAR, -6)
        }
        return (0 until 7).map {
            val start = cal.timeInMillis
            cal.add(Calendar.DAY_OF_YEAR, 1)
            val end = cal.timeInMillis
            val bucket = runs.filter { it.startTimeMillis in start until end }
            ChartBarPoint(
                label = dayFmt.format(Date(start)),
                fullLabel = fullFmt.format(Date(start)),
                distanceKm = bucket.sumOf { it.distanceKm },
                calories = bucket.sumOf { it.caloriesBurned },
                durationMillis = bucket.sumOf { it.durationMillis },
                runCount = bucket.size
            )
        }
    }

    private fun buildWeeklyBars(runs: List<RunSession>, nowMillis: Long): List<ChartBarPoint> {
        val labelFmt = SimpleDateFormat("dd/MM", Locale.getDefault())
        val cal = Calendar.getInstance().apply {
            timeInMillis = startOfDayMillis(nowMillis)
            firstDayOfWeek = Calendar.MONDAY
            set(Calendar.DAY_OF_WEEK, Calendar.MONDAY)
            if (timeInMillis > nowMillis) add(Calendar.WEEK_OF_YEAR, -1)
            add(Calendar.WEEK_OF_YEAR, -7)
        }
        return (0 until 8).map { idx ->
            val start = cal.timeInMillis
            cal.add(Calendar.WEEK_OF_YEAR, 1)
            val end = cal.timeInMillis
            val bucket = runs.filter { it.startTimeMillis in start until end }
            ChartBarPoint(
                label = if (idx == 7) "Now" else "W${idx + 1}",
                fullLabel = "Week of ${labelFmt.format(Date(start))}",
                distanceKm = bucket.sumOf { it.distanceKm },
                calories = bucket.sumOf { it.caloriesBurned },
                durationMillis = bucket.sumOf { it.durationMillis },
                runCount = bucket.size
            )
        }
    }

    private fun buildMonthlyBars(runs: List<RunSession>, nowMillis: Long): List<ChartBarPoint> {
        val monthFmt = SimpleDateFormat("MMM", Locale.getDefault())
        val fullFmt = SimpleDateFormat("MMMM yyyy", Locale.getDefault())
        val cal = Calendar.getInstance().apply {
            timeInMillis = startOfDayMillis(nowMillis)
            set(Calendar.DAY_OF_MONTH, 1)
            add(Calendar.MONTH, -5)
        }
        return (0 until 6).map {
            val start = cal.timeInMillis
            cal.add(Calendar.MONTH, 1)
            val end = cal.timeInMillis
            val bucket = runs.filter { it.startTimeMillis in start until end }
            ChartBarPoint(
                label = monthFmt.format(Date(start)),
                fullLabel = fullFmt.format(Date(start)),
                distanceKm = bucket.sumOf { it.distanceKm },
                calories = bucket.sumOf { it.caloriesBurned },
                durationMillis = bucket.sumOf { it.durationMillis },
                runCount = bucket.size
            )
        }
    }

    private fun computeCurrentStreakDays(runs: List<RunSession>): Int {
        if (runs.isEmpty()) return 0
        val runDays = runs.map { startOfDayMillis(it.startTimeMillis) }.toHashSet()
        val cal = Calendar.getInstance().apply {
            timeInMillis = startOfDayMillis(System.currentTimeMillis())
        }
        if (!runDays.contains(cal.timeInMillis)) {
            cal.add(Calendar.DAY_OF_YEAR, -1)
        }
        var streak = 0
        while (runDays.contains(cal.timeInMillis)) {
            streak++
            cal.add(Calendar.DAY_OF_YEAR, -1)
        }
        return streak
    }

    private fun startOfDayMillis(timestamp: Long): Long {
        val cal = Calendar.getInstance().apply {
            timeInMillis = timestamp
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        return cal.timeInMillis
    }
}

object CsvExporter {

    fun buildCsvContent(runs: List<RunSession>): String {
        val dateFmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val timeFmt = SimpleDateFormat("HH:mm:ss", Locale.US)
        val sb = StringBuilder()
        sb.appendLine(
            "RunID,Date,StartTime,Distance_KM,Duration_Formatted,Duration_Seconds," +
                "Avg_Pace_MinPerKM,Avg_Speed_KMH,Max_Speed_KMH,Elevation_Gain_M,Calories_KCAL,GPS_Points,Notes"
        )
        for (run in runs) {
            val date = dateFmt.format(Date(run.startTimeMillis))
            val time = timeFmt.format(Date(run.startTimeMillis))
            val dist = String.format(Locale.US, "%.3f", run.distanceKm)
            val durFmt = RunMetricsCalculator.formatFullClock(run.durationMillis)
            val durSec = run.durationMillis / 1000L
            val pace = RunMetricsCalculator.formatPace(run.avgPaceSecPerKm)
            val avgSpd = String.format(Locale.US, "%.2f", run.avgSpeedKmh)
            val maxSpd = String.format(Locale.US, "%.2f", run.maxSpeedKmh)
            val elev = String.format(Locale.US, "%.1f", run.elevationGainMeters)
            val cal = String.format(Locale.US, "%.1f", run.caloriesBurned)
            val safeNotes = "\"" + run.notes.replace("\"", "\"\"").replace("\n", " ") + "\""
            sb.appendLine(
                "${run.id},$date,$time,$dist,$durFmt,$durSec,$pace,$avgSpd,$maxSpd,$elev,$cal,${run.routePoints.size},$safeNotes"
            )
        }
        return sb.toString()
    }

    suspend fun writeCsvToUri(context: Context, uri: Uri, runs: List<RunSession>): Result<Int> =
        withContext(Dispatchers.IO) {
            runCatching {
                val csv = buildCsvContent(runs)
                context.contentResolver.openOutputStream(uri)?.use { out ->
                    out.write(csv.toByteArray(Charsets.UTF_8))
                    out.flush()
                } ?: error("Unable to open output destination")
                runs.size
            }
        }

    suspend fun createShareIntent(context: Context, runs: List<RunSession>): Result<Intent> =
        withContext(Dispatchers.IO) {
            runCatching {
                val exportDir = File(context.cacheDir, "exports").apply { mkdirs() }
                val stamp = SimpleDateFormat("yyyyMMdd_HHmm", Locale.US).format(Date())
                val file = File(exportDir, "GA_Runner_History_$stamp.csv")
                file.writeText(buildCsvContent(runs), Charsets.UTF_8)
                val uri = FileProvider.getUriForFile(
                    context,
                    "${context.packageName}.fileprovider",
                    file
                )
                Intent(Intent.ACTION_SEND).apply {
                    type = "text/csv"
                    putExtra(Intent.EXTRA_SUBJECT, "GA RUNNER - Running History CSV")
                    putExtra(Intent.EXTRA_STREAM, uri)
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
            }
        }
}
