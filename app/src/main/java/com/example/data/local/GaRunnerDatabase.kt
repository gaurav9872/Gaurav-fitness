package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        RunSessionEntity::class,
        WaterLogEntity::class,
        RestDayEntity::class,
        FoodLogEntity::class,
        MealPlanEntity::class,
        SleepLogEntity::class,
        WeightLogEntity::class,
        CoachWorkoutLogEntity::class,
        CoachMealHistoryEntity::class,
        CoachReportEntity::class
    ],
    version = 4,
    exportSchema = false
)
abstract class GaRunnerDatabase : RoomDatabase() {
    abstract fun runSessionDao(): RunSessionDao
    abstract fun wellnessDao(): WellnessDao
    abstract fun nutritionDao(): NutritionDao
    abstract fun coachDao(): CoachDao

    companion object {
        @Volatile
        private var INSTANCE: GaRunnerDatabase? = null

        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE run_sessions ADD COLUMN elevationGainMeters REAL NOT NULL DEFAULT 0.0")
                db.execSQL("ALTER TABLE run_sessions ADD COLUMN elevationLossMeters REAL NOT NULL DEFAULT 0.0")
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `water_logs` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `dateKey` TEXT NOT NULL,
                        `amountMl` INTEGER NOT NULL,
                        `timestampMillis` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `rest_days` (
                        `dateKey` TEXT NOT NULL,
                        `note` TEXT NOT NULL,
                        `timestampMillis` INTEGER NOT NULL,
                        PRIMARY KEY(`dateKey`)
                    )
                    """.trimIndent()
                )
            }
        }

        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `food_logs` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `dateKey` TEXT NOT NULL,
                        `mealSlot` TEXT NOT NULL,
                        `foodName` TEXT NOT NULL,
                        `quantityGrams` INTEGER NOT NULL,
                        `calories` INTEGER NOT NULL,
                        `proteinGrams` REAL NOT NULL,
                        `carbsGrams` REAL NOT NULL,
                        `fatGrams` REAL NOT NULL,
                        `timestampMillis` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `meal_plan_items` (
                        `mealSlot` TEXT NOT NULL,
                        `title` TEXT NOT NULL,
                        `itemsWithGrams` TEXT NOT NULL,
                        `totalGrams` INTEGER NOT NULL,
                        `calories` INTEGER NOT NULL,
                        `proteinGrams` REAL NOT NULL,
                        `carbsGrams` REAL NOT NULL,
                        `fatGrams` REAL NOT NULL,
                        `approxInrCost` INTEGER NOT NULL,
                        `notes` TEXT NOT NULL,
                        `isAiGenerated` INTEGER NOT NULL,
                        `updatedAtMillis` INTEGER NOT NULL,
                        PRIMARY KEY(`mealSlot`)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `sleep_logs` (
                        `dateKey` TEXT NOT NULL,
                        `durationHours` REAL NOT NULL,
                        `qualityRating` INTEGER NOT NULL,
                        `note` TEXT NOT NULL,
                        `timestampMillis` INTEGER NOT NULL,
                        PRIMARY KEY(`dateKey`)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `weight_logs` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `dateKey` TEXT NOT NULL,
                        `weightKg` REAL NOT NULL,
                        `timestampMillis` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
            }
        }

        /**
         * Preserves all existing running, wellness, and nutrition records while adding AI Fitness Coach tables (v3 -> v4).
         */
        val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `coach_workout_logs` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `dateKey` TEXT NOT NULL,
                        `category` TEXT NOT NULL,
                        `title` TEXT NOT NULL,
                        `durationMinutes` INTEGER NOT NULL,
                        `timestampMillis` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `coach_meal_history` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `dateKey` TEXT NOT NULL,
                        `mealSlot` TEXT NOT NULL,
                        `mealTitle` TEXT NOT NULL,
                        `timestampMillis` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `coach_reports` (
                        `dateKey` TEXT NOT NULL,
                        `performanceScore` INTEGER NOT NULL,
                        `nutritionScore` INTEGER NOT NULL,
                        `recoveryScore` INTEGER NOT NULL,
                        `headline` TEXT NOT NULL,
                        `activitySummary` TEXT NOT NULL,
                        `nutritionSummary` TEXT NOT NULL,
                        `recoverySummary` TEXT NOT NULL,
                        `actionBulletsJoined` TEXT NOT NULL,
                        `aiDeepAnalysis` TEXT NOT NULL,
                        `updatedAtMillis` INTEGER NOT NULL,
                        PRIMARY KEY(`dateKey`)
                    )
                    """.trimIndent()
                )
            }
        }

        fun getInstance(context: Context): GaRunnerDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    GaRunnerDatabase::class.java,
                    "ga_runner_local.db"
                )
                    .addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
