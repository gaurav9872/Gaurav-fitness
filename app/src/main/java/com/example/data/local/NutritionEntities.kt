package com.example.data.local

import androidx.room.Dao
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import com.example.model.FoodLogEntry
import com.example.model.MealPlanItem
import com.example.model.MealSlot
import com.example.model.SleepLogEntry
import com.example.model.WeightLogEntry
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "food_logs")
data class FoodLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val dateKey: String,
    val mealSlot: String,
    val foodName: String,
    val quantityGrams: Int,
    val calories: Int,
    val proteinGrams: Double,
    val carbsGrams: Double,
    val fatGrams: Double,
    val timestampMillis: Long
) {
    fun toDomain(): FoodLogEntry = FoodLogEntry(
        id = id,
        dateKey = dateKey,
        mealSlot = runCatching { MealSlot.valueOf(mealSlot) }.getOrDefault(MealSlot.SNACK),
        foodName = foodName,
        quantityGrams = quantityGrams,
        calories = calories,
        proteinGrams = proteinGrams,
        carbsGrams = carbsGrams,
        fatGrams = fatGrams,
        timestampMillis = timestampMillis
    )

    companion object {
        fun fromDomain(entry: FoodLogEntry): FoodLogEntity = FoodLogEntity(
            id = entry.id,
            dateKey = entry.dateKey,
            mealSlot = entry.mealSlot.name,
            foodName = entry.foodName,
            quantityGrams = entry.quantityGrams,
            calories = entry.calories,
            proteinGrams = entry.proteinGrams,
            carbsGrams = entry.carbsGrams,
            fatGrams = entry.fatGrams,
            timestampMillis = entry.timestampMillis
        )
    }
}

@Entity(tableName = "meal_plan_items")
data class MealPlanEntity(
    @PrimaryKey val mealSlot: String,
    val title: String,
    val itemsWithGrams: String,
    val totalGrams: Int,
    val calories: Int,
    val proteinGrams: Double,
    val carbsGrams: Double,
    val fatGrams: Double,
    val approxInrCost: Int,
    val notes: String,
    val isAiGenerated: Boolean,
    val updatedAtMillis: Long
) {
    fun toDomain(): MealPlanItem = MealPlanItem(
        mealSlot = runCatching { MealSlot.valueOf(mealSlot) }.getOrDefault(MealSlot.BREAKFAST),
        title = title,
        itemsWithGrams = itemsWithGrams,
        totalGrams = totalGrams,
        calories = calories,
        proteinGrams = proteinGrams,
        carbsGrams = carbsGrams,
        fatGrams = fatGrams,
        approxInrCost = approxInrCost,
        notes = notes,
        isAiGenerated = isAiGenerated,
        updatedAtMillis = updatedAtMillis
    )

    companion object {
        fun fromDomain(item: MealPlanItem): MealPlanEntity = MealPlanEntity(
            mealSlot = item.mealSlot.name,
            title = item.title,
            itemsWithGrams = item.itemsWithGrams,
            totalGrams = item.totalGrams,
            calories = item.calories,
            proteinGrams = item.proteinGrams,
            carbsGrams = item.carbsGrams,
            fatGrams = item.fatGrams,
            approxInrCost = item.approxInrCost,
            notes = item.notes,
            isAiGenerated = item.isAiGenerated,
            updatedAtMillis = item.updatedAtMillis
        )
    }
}

@Entity(tableName = "sleep_logs")
data class SleepLogEntity(
    @PrimaryKey val dateKey: String,
    val durationHours: Double,
    val qualityRating: Int,
    val note: String,
    val timestampMillis: Long
) {
    fun toDomain(): SleepLogEntry = SleepLogEntry(
        dateKey = dateKey,
        durationHours = durationHours,
        qualityRating = qualityRating,
        note = note,
        timestampMillis = timestampMillis
    )

    companion object {
        fun fromDomain(entry: SleepLogEntry): SleepLogEntity = SleepLogEntity(
            dateKey = entry.dateKey,
            durationHours = entry.durationHours,
            qualityRating = entry.qualityRating,
            note = entry.note,
            timestampMillis = entry.timestampMillis
        )
    }
}

@Entity(tableName = "weight_logs")
data class WeightLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val dateKey: String,
    val weightKg: Double,
    val timestampMillis: Long
) {
    fun toDomain(): WeightLogEntry = WeightLogEntry(
        id = id,
        dateKey = dateKey,
        weightKg = weightKg,
        timestampMillis = timestampMillis
    )
}

@Dao
interface NutritionDao {
    // Food Logs
    @Query("SELECT * FROM food_logs ORDER BY timestampMillis DESC")
    fun observeAllFoodLogs(): Flow<List<FoodLogEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertFoodLog(entry: FoodLogEntity): Long

    @Query("DELETE FROM food_logs WHERE id = :id")
    suspend fun deleteFoodLogById(id: Long)

    // Meal Plan (up to 5 slots: Breakfast, Pre-Workout, Post-Workout, Lunch, Dinner)
    @Query("SELECT * FROM meal_plan_items")
    fun observeMealPlan(): Flow<List<MealPlanEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertMealPlanItems(items: List<MealPlanEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertMealPlanItem(item: MealPlanEntity)

    // Sleep Logs
    @Query("SELECT * FROM sleep_logs ORDER BY dateKey DESC")
    fun observeAllSleepLogs(): Flow<List<SleepLogEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSleepLog(entry: SleepLogEntity)

    // Weight Logs
    @Query("SELECT * FROM weight_logs ORDER BY timestampMillis ASC")
    fun observeAllWeightLogs(): Flow<List<WeightLogEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertWeightLog(entry: WeightLogEntity): Long

    @Query("DELETE FROM weight_logs WHERE id = :id")
    suspend fun deleteWeightLogById(id: Long)
}
