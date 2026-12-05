package com.example.data.repository

import com.example.data.local.FoodLogEntity
import com.example.data.local.MealPlanEntity
import com.example.data.local.NutritionDao
import com.example.data.local.SleepLogEntity
import com.example.data.local.WeightLogEntity
import com.example.model.DailyNutritionDayPoint
import com.example.model.FoodLogEntry
import com.example.model.MealPlanItem
import com.example.model.NutritionCalculator
import com.example.model.NutritionProfile
import com.example.model.RunMetricsCalculator
import com.example.model.RunSession
import com.example.model.SleepLogEntry
import com.example.model.UserProfile
import com.example.model.WeeklyNutritionReport
import com.example.model.WeightLogEntry
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

class NutritionRepository(
    private val nutritionDao: NutritionDao
) {
    val allFoodLogs: Flow<List<FoodLogEntry>> = nutritionDao.observeAllFoodLogs().map { list ->
        list.map { it.toDomain() }
    }

    val savedMealPlan: Flow<List<MealPlanItem>> = nutritionDao.observeMealPlan().map { list ->
        list.map { it.toDomain() }.sortedBy { it.mealSlot.sortOrder }
    }

    val allSleepLogs: Flow<List<SleepLogEntry>> = nutritionDao.observeAllSleepLogs().map { list ->
        list.map { it.toDomain() }
    }

    val allWeightLogs: Flow<List<WeightLogEntry>> = nutritionDao.observeAllWeightLogs().map { list ->
        list.map { it.toDomain() }
    }

    suspend fun logFood(entry: FoodLogEntry): Long =
        nutritionDao.insertFoodLog(FoodLogEntity.fromDomain(entry))

    suspend fun deleteFoodLog(id: Long) =
        nutritionDao.deleteFoodLogById(id)

    suspend fun saveMealPlan(items: List<MealPlanItem>) =
        nutritionDao.upsertMealPlanItems(items.map { MealPlanEntity.fromDomain(it) })

    suspend fun saveSingleMeal(item: MealPlanItem) =
        nutritionDao.upsertMealPlanItem(MealPlanEntity.fromDomain(item))

    suspend fun saveSleepLog(entry: SleepLogEntry) =
        nutritionDao.upsertSleepLog(SleepLogEntity.fromDomain(entry))

    suspend fun logBodyWeight(weightKg: Double, dateKey: String = RunMetricsCalculator.dateKeyFor(System.currentTimeMillis())): Long =
        nutritionDao.insertWeightLog(
            WeightLogEntity(
                dateKey = dateKey,
                weightKg = weightKg.coerceIn(30.0, 220.0),
                timestampMillis = System.currentTimeMillis()
            )
        )

    suspend fun deleteWeightLog(id: Long) =
        nutritionDao.deleteWeightLogById(id)

    fun buildWeeklyNutritionReport(
        foodLogs: List<FoodLogEntry>,
        runs: List<RunSession>,
        sleepLogs: List<SleepLogEntry>,
        userProfile: UserProfile,
        nutritionProfile: NutritionProfile
    ): WeeklyNutritionReport {
        val dayFmt = SimpleDateFormat("EEE", Locale.getDefault())
        val cal = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            add(Calendar.DAY_OF_YEAR, -6)
        }

        val foodByDate = foodLogs.groupBy { it.dateKey }
        val runsByDate = runs.groupBy { RunMetricsCalculator.dateKeyFor(it.startTimeMillis) }
        val sleepByDate = sleepLogs.associateBy { it.dateKey }

        val days = (0 until 7).map {
            val dayMillis = cal.timeInMillis
            val dateKey = RunMetricsCalculator.dateKeyFor(dayMillis)
            val label = dayFmt.format(Date(dayMillis))
            cal.add(Calendar.DAY_OF_YEAR, 1)

            val dayRuns = runsByDate[dateKey].orEmpty()
            val runKm = dayRuns.sumOf { it.distanceKm }
            val runKcal = dayRuns.sumOf { it.caloriesBurned }

            val dayTargets = NutritionCalculator.calculateDailyTargets(
                userProfile = userProfile,
                nutritionProfile = nutritionProfile,
                todayRunDistanceKm = runKm,
                todayRunCaloriesBurned = runKcal
            )
            val dayFoods = foodByDate[dateKey].orEmpty()
            val kcalConsumed = dayFoods.sumOf { it.calories }
            val proteinConsumed = dayFoods.sumOf { it.proteinGrams }

            DailyNutritionDayPoint(
                dateKey = dateKey,
                dayLabel = label,
                caloriesConsumed = kcalConsumed,
                calorieTarget = dayTargets.totalTargetCalories,
                proteinConsumed = proteinConsumed,
                proteinTarget = dayTargets.proteinGrams,
                runDistanceKm = runKm,
                runCaloriesBurned = runKcal.roundToInt()
            )
        }

        val loggedDays = days.filter { it.caloriesConsumed > 0 }
        val avgCal = if (loggedDays.isNotEmpty()) loggedDays.map { it.caloriesConsumed }.average().roundToInt() else 0
        val avgProt = if (loggedDays.isNotEmpty()) loggedDays.map { it.proteinConsumed }.average() else 0.0
        val hitDays = days.count { it.proteinConsumed >= it.proteinTarget * 0.9 }
        val totalRunKcal = days.sumOf { it.runCaloriesBurned }
        val totalRunKm = days.sumOf { it.runDistanceKm }

        val weekDateKeys = days.map { it.dateKey }.toSet()
        val weekSleeps = sleepByDate.filterKeys { it in weekDateKeys }.values
        val avgSleep = if (weekSleeps.isNotEmpty()) weekSleeps.map { it.durationHours }.average() else 0.0

        return WeeklyNutritionReport(
            days = days,
            avgDailyCalories = avgCal,
            avgDailyProtein = avgProt,
            proteinGoalDaysHit = hitDays,
            totalRunCaloriesEarned = totalRunKcal,
            totalWeeklyRunKm = totalRunKm,
            avgSleepHours = avgSleep
        )
    }
}
