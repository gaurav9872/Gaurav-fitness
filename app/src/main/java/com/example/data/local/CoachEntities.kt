package com.example.data.local

import androidx.room.Dao
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import com.example.model.CompletedWorkoutLog
import com.example.model.ExerciseCategory
import com.example.model.SavedCoachReport
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "coach_workout_logs")
data class CoachWorkoutLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val dateKey: String,
    val category: String,
    val title: String,
    val durationMinutes: Int,
    val timestampMillis: Long
) {
    fun toDomain(): CompletedWorkoutLog = CompletedWorkoutLog(
        id = id,
        dateKey = dateKey,
        category = runCatching { ExerciseCategory.valueOf(category) }.getOrDefault(ExerciseCategory.STRENGTH_FULL_BODY),
        title = title,
        durationMinutes = durationMinutes,
        timestampMillis = timestampMillis
    )
}

@Entity(tableName = "coach_meal_history")
data class CoachMealHistoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val dateKey: String,
    val mealSlot: String,
    val mealTitle: String,
    val timestampMillis: Long
)

@Entity(tableName = "coach_reports")
data class CoachReportEntity(
    @PrimaryKey val dateKey: String,
    val performanceScore: Int,
    val nutritionScore: Int,
    val recoveryScore: Int,
    val headline: String,
    val activitySummary: String,
    val nutritionSummary: String,
    val recoverySummary: String,
    val actionBulletsJoined: String,
    val aiDeepAnalysis: String,
    val updatedAtMillis: Long
) {
    fun toDomain(): SavedCoachReport = SavedCoachReport(
        dateKey = dateKey,
        performanceScore = performanceScore,
        nutritionScore = nutritionScore,
        recoveryScore = recoveryScore,
        headline = headline,
        activitySummary = activitySummary,
        nutritionSummary = nutritionSummary,
        recoverySummary = recoverySummary,
        actionBullets = actionBulletsJoined.split("||").filter { it.isNotBlank() },
        aiDeepAnalysis = aiDeepAnalysis,
        updatedAtMillis = updatedAtMillis
    )

    companion object {
        fun fromDomain(report: SavedCoachReport): CoachReportEntity = CoachReportEntity(
            dateKey = report.dateKey,
            performanceScore = report.performanceScore,
            nutritionScore = report.nutritionScore,
            recoveryScore = report.recoveryScore,
            headline = report.headline,
            activitySummary = report.activitySummary,
            nutritionSummary = report.nutritionSummary,
            recoverySummary = report.recoverySummary,
            actionBulletsJoined = report.actionBullets.joinToString("||"),
            aiDeepAnalysis = report.aiDeepAnalysis,
            updatedAtMillis = report.updatedAtMillis
        )
    }
}

@Dao
interface CoachDao {
    @Query("SELECT * FROM coach_workout_logs ORDER BY timestampMillis DESC")
    fun observeWorkoutLogs(): Flow<List<CoachWorkoutLogEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertWorkoutLog(log: CoachWorkoutLogEntity): Long

    @Query("SELECT * FROM coach_meal_history ORDER BY timestampMillis DESC LIMIT 40")
    fun observeRecentMealHistory(): Flow<List<CoachMealHistoryEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMealHistory(entries: List<CoachMealHistoryEntity>)

    @Query("SELECT * FROM coach_reports ORDER BY dateKey DESC LIMIT 14")
    fun observeCoachReports(): Flow<List<CoachReportEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCoachReport(report: CoachReportEntity)
}
