package com.example.data.repository

import com.example.data.local.CoachDao
import com.example.data.local.CoachMealHistoryEntity
import com.example.data.local.CoachReportEntity
import com.example.data.local.CoachWorkoutLogEntity
import com.example.model.CompletedWorkoutLog
import com.example.model.DualOptionMeal
import com.example.model.ExerciseCategory
import com.example.model.RunMetricsCalculator
import com.example.model.SavedCoachReport
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class FitnessCoachRepository(
    private val coachDao: CoachDao
) {
    val workoutLogs: Flow<List<CompletedWorkoutLog>> = coachDao.observeWorkoutLogs().map { list ->
        list.map { it.toDomain() }
    }

    val recentMealTitles: Flow<Set<String>> = coachDao.observeRecentMealHistory().map { list ->
        list.map { it.mealTitle }.toSet()
    }

    val savedReports: Flow<List<SavedCoachReport>> = coachDao.observeCoachReports().map { list ->
        list.map { it.toDomain() }
    }

    suspend fun recordCompletedWorkout(
        category: ExerciseCategory,
        title: String,
        durationMinutes: Int,
        dateKey: String = RunMetricsCalculator.dateKeyFor(System.currentTimeMillis())
    ): Long = coachDao.insertWorkoutLog(
        CoachWorkoutLogEntity(
            dateKey = dateKey,
            category = category.name,
            title = title,
            durationMinutes = durationMinutes.coerceAtLeast(1),
            timestampMillis = System.currentTimeMillis()
        )
    )

    suspend fun recordServedMeals(
        meals: List<DualOptionMeal>,
        dateKey: String = RunMetricsCalculator.dateKeyFor(System.currentTimeMillis())
    ) {
        val now = System.currentTimeMillis()
        val entries = meals.flatMap { meal ->
            listOf(
                CoachMealHistoryEntity(
                    dateKey = dateKey,
                    mealSlot = meal.mealSlot.name,
                    mealTitle = meal.vegOption.title,
                    timestampMillis = now
                ),
                CoachMealHistoryEntity(
                    dateKey = dateKey,
                    mealSlot = meal.mealSlot.name,
                    mealTitle = meal.nonVegOption.title,
                    timestampMillis = now
                )
            )
        }
        coachDao.insertMealHistory(entries)
    }

    suspend fun saveCoachReport(report: SavedCoachReport) {
        coachDao.upsertCoachReport(CoachReportEntity.fromDomain(report))
    }
}
