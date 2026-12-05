package com.example.viewmodel

import android.app.Application
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.GaRunnerApplication
import com.example.ai.NutritionAiCoach
import com.example.model.DailyNutritionTargets
import com.example.model.FoodLogEntry
import com.example.model.IndianFoodCatalog
import com.example.model.IndianFoodItem
import com.example.model.MealPlanItem
import com.example.model.MealSlot
import com.example.model.NutritionCalculator
import com.example.model.NutritionProfile
import com.example.model.RecoveryLevel
import com.example.model.RecoveryRecommendation
import com.example.model.RunMetricsCalculator
import com.example.model.SleepLogEntry
import com.example.model.UserProfile
import com.example.model.WeeklyNutritionReport
import com.example.model.WeightLogEntry
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.Locale
import kotlin.math.roundToInt

private const val TAG = "NutritionViewModel"

sealed interface AiPlanUiState {
    data object Idle : AiPlanUiState
    data object Loading : AiPlanUiState
    data class Success(val coachNote: String) : AiPlanUiState
    data class Error(val message: String) : AiPlanUiState
}

sealed interface AiCoachChatState {
    data object Idle : AiCoachChatState
    data object Loading : AiCoachChatState
    data class Streaming(val question: String, val answer: String) : AiCoachChatState
    data class Success(val question: String, val answer: String) : AiCoachChatState
    data class Error(val message: String) : AiCoachChatState
}

data class NutritionUiState(
    val userProfile: UserProfile = UserProfile(),
    val nutritionProfile: NutritionProfile = NutritionProfile(),
    val targets: DailyNutritionTargets = NutritionCalculator.calculateDailyTargets(
        UserProfile(),
        NutritionProfile(),
        0.0,
        0.0
    ),
    val todayFoodLogs: List<FoodLogEntry> = emptyList(),
    val consumedCalories: Int = 0,
    val consumedProtein: Double = 0.0,
    val consumedCarbs: Double = 0.0,
    val consumedFat: Double = 0.0,
    val remainingCalories: Int = 2000,
    val remainingProtein: Double = 110.0,
    val mealPlan: List<MealPlanItem> = emptyList(),
    val isPlanCustomizedOrSaved: Boolean = false,
    val affordableProteinPicks: List<IndianFoodItem> = emptyList(),
    val todayWaterMl: Int = 0,
    val todaySleep: SleepLogEntry? = null,
    val recoveryRecommendation: RecoveryRecommendation = RecoveryRecommendation(
        level = RecoveryLevel.READY,
        readinessScore = 90,
        headline = "Ready to Train",
        advice = "Stay hydrated and fuel well.",
        last7DaysKm = 0.0,
        restDaysThisWeek = 0,
        isTodayRestDay = false
    ),
    val weeklyReport: WeeklyNutritionReport = WeeklyNutritionReport(
        days = emptyList(),
        avgDailyCalories = 0,
        avgDailyProtein = 0.0,
        proteinGoalDaysHit = 0,
        totalRunCaloriesEarned = 0,
        totalWeeklyRunKm = 0.0,
        avgSleepHours = 0.0
    ),
    val weightLogs: List<WeightLogEntry> = emptyList(),
    val aiPlanState: AiPlanUiState = AiPlanUiState.Idle,
    val aiCoachState: AiCoachChatState = AiCoachChatState.Idle
)

class NutritionViewModel(application: Application) : AndroidViewModel(application) {

    private val app = application as GaRunnerApplication
    private val runRepository = app.runRepository
    private val nutritionRepository = app.nutritionRepository
    private val prefsRepository = app.userPreferencesRepository
    private val aiCoach = NutritionAiCoach()

    private val _aiPlanState = MutableStateFlow<AiPlanUiState>(AiPlanUiState.Idle)
    private val _aiCoachState = MutableStateFlow<AiCoachChatState>(AiCoachChatState.Idle)
    private val _snackbarMessage = MutableStateFlow<String?>(null)
    val snackbarMessage: StateFlow<String?> = _snackbarMessage.asStateFlow()

    private val activityAndWellnessFlow = combine(
        runRepository.allRuns,
        runRepository.allWaterLogs,
        runRepository.allRestDays,
        nutritionRepository.allSleepLogs,
        nutritionRepository.allWeightLogs
    ) { runs, waters, restDays, sleeps, weights ->
        ActivityWellnessBundle(runs, waters, restDays, sleeps, weights)
    }

    private val profileAndFoodFlow = combine(
        prefsRepository.userProfileFlow,
        prefsRepository.nutritionProfileFlow,
        nutritionRepository.allFoodLogs,
        nutritionRepository.savedMealPlan
    ) { userProfile, nutritionProfile, foodLogs, mealPlan ->
        ProfileFoodBundle(userProfile, nutritionProfile, foodLogs, mealPlan)
    }

    val uiState: StateFlow<NutritionUiState> = combine(
        activityAndWellnessFlow,
        profileAndFoodFlow,
        _aiPlanState,
        _aiCoachState
    ) { activity, profileFood, planState, coachState ->
        val todayKey = RunMetricsCalculator.dateKeyFor(System.currentTimeMillis())
        val todayRuns = activity.runs.filter { RunMetricsCalculator.dateKeyFor(it.startTimeMillis) == todayKey }
        val todayRunKm = todayRuns.sumOf { it.distanceKm }
        val todayRunKcal = todayRuns.sumOf { it.caloriesBurned }

        val targets = NutritionCalculator.calculateDailyTargets(
            userProfile = profileFood.userProfile,
            nutritionProfile = profileFood.nutritionProfile,
            todayRunDistanceKm = todayRunKm,
            todayRunCaloriesBurned = todayRunKcal
        )

        val todayFoods = profileFood.foodLogs.filter { it.dateKey == todayKey }
        val consumedCal = todayFoods.sumOf { it.calories }
        val consumedProt = todayFoods.sumOf { it.proteinGrams }
        val consumedCarbs = todayFoods.sumOf { it.carbsGrams }
        val consumedFat = todayFoods.sumOf { it.fatGrams }

        val remainingCal = (targets.totalTargetCalories - consumedCal).coerceAtLeast(0)
        val remainingProt = (targets.proteinGrams - consumedProt).coerceAtLeast(0.0)

        val effectivePlan = if (profileFood.mealPlan.isNotEmpty()) {
            profileFood.mealPlan
        } else {
            NutritionCalculator.buildOfflineStarterPlan(targets, profileFood.nutritionProfile)
        }

        val todayWaterMl = activity.waters.filter { it.dateKey == todayKey }.sumOf { it.amountMl }
        val todaySleep = activity.sleeps.firstOrNull { it.dateKey == todayKey }

        val baseRecovery = runRepository.computeRecoveryRecommendation(
            runs = activity.runs,
            restDays = activity.restDays,
            todayWaterMl = todayWaterMl,
            waterGoalMl = profileFood.userProfile.dailyWaterGoalMl,
            dailyGoalKm = profileFood.userProfile.dailyGoalKm
        )

        // Blend sleep quality into recovery readiness score cleanly
        val sleepAdjustedScore = when {
            todaySleep == null -> baseRecovery.readinessScore
            todaySleep.durationHours >= profileFood.nutritionProfile.sleepGoalHours ->
                (baseRecovery.readinessScore + 5).coerceAtMost(100)
            todaySleep.durationHours < 6.0 ->
                (baseRecovery.readinessScore - 12).coerceAtLeast(30)
            else -> baseRecovery.readinessScore
        }
        val adjustedRecovery = baseRecovery.copy(readinessScore = sleepAdjustedScore)

        val weeklyReport = nutritionRepository.buildWeeklyNutritionReport(
            foodLogs = profileFood.foodLogs,
            runs = activity.runs,
            sleepLogs = activity.sleeps,
            userProfile = profileFood.userProfile,
            nutritionProfile = profileFood.nutritionProfile
        )

        val affordablePicks = IndianFoodCatalog.affordableHighProteinFor(
            pref = profileFood.nutritionProfile.dietPreference,
            allergies = profileFood.nutritionProfile.allergies
        )

        NutritionUiState(
            userProfile = profileFood.userProfile,
            nutritionProfile = profileFood.nutritionProfile,
            targets = targets,
            todayFoodLogs = todayFoods,
            consumedCalories = consumedCal,
            consumedProtein = consumedProt,
            consumedCarbs = consumedCarbs,
            consumedFat = consumedFat,
            remainingCalories = remainingCal,
            remainingProtein = remainingProt,
            mealPlan = effectivePlan,
            isPlanCustomizedOrSaved = profileFood.mealPlan.isNotEmpty(),
            affordableProteinPicks = affordablePicks,
            todayWaterMl = todayWaterMl,
            todaySleep = todaySleep,
            recoveryRecommendation = adjustedRecovery,
            weeklyReport = weeklyReport,
            weightLogs = activity.weights,
            aiPlanState = planState,
            aiCoachState = coachState
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = NutritionUiState()
    )

    fun clearSnackbar() {
        _snackbarMessage.value = null
    }

    fun generateAiDietPlan(customFocus: String = "") {
        val snapshot = uiState.value
        viewModelScope.launch {
            _aiPlanState.value = AiPlanUiState.Loading
            try {
                val result = aiCoach.generateIndianDietPlan(
                    userProfile = snapshot.userProfile,
                    nutritionProfile = snapshot.nutritionProfile,
                    targets = snapshot.targets,
                    customRequest = customFocus
                )
                // Persist locally so the AI plan is immediately available offline
                nutritionRepository.saveMealPlan(result.meals)
                _aiPlanState.value = AiPlanUiState.Success(result.coachNote)
                _snackbarMessage.value = "AI Indian diet plan generated & saved offline"
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "AI diet plan generation timed out", e)
                _aiPlanState.value = AiPlanUiState.Error(
                    "AI Coach timed out. Check your connection and try again, or use the offline plan."
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "AI diet plan generation failed", e)
                _aiPlanState.value = AiPlanUiState.Error(
                    e.localizedMessage ?: "Unable to reach AI Nutrition Coach. Check network or App Check."
                )
            }
        }
    }

    fun applyOfflineStarterPlan() {
        val snapshot = uiState.value
        viewModelScope.launch {
            val starter = NutritionCalculator.buildOfflineStarterPlan(
                targets = snapshot.targets,
                profile = snapshot.nutritionProfile
            )
            nutritionRepository.saveMealPlan(starter)
            _aiPlanState.value = AiPlanUiState.Idle
            _snackbarMessage.value = "Offline Indian starter plan refreshed for today's targets"
        }
    }

    fun askNutritionCoach(question: String) {
        val trimmed = question.trim()
        if (trimmed.isEmpty()) return
        val s = uiState.value
        val contextSummary = """
            Age: ${s.nutritionProfile.ageYears}, Sex: ${s.nutritionProfile.sex.label}, Weight: ${String.format(Locale.US, "%.1f", s.userProfile.weightKg)} kg, Height: ${String.format(Locale.US, "%.0f", s.userProfile.heightCm)} cm
            Goal: ${s.nutritionProfile.fitnessGoal.label}, Diet: ${s.nutritionProfile.dietPreference.label}, Budget: ${s.nutritionProfile.budget.label} (${s.nutritionProfile.budget.dailyRangeLabel})
            Allergies: ${s.nutritionProfile.allergies.ifEmpty { setOf("None") }.joinToString(", ")}
            Today's Run: ${String.format(Locale.US, "%.2f", s.targets.todayRunDistanceKm)} km (+${s.targets.runActivityBonusCalories} kcal burned, already included in target)
            Daily Target: ${s.targets.totalTargetCalories} kcal | Protein ${s.targets.proteinGrams}g | Carbs ${s.targets.carbsGrams}g | Fat ${s.targets.fatGrams}g
            Consumed So Far: ${s.consumedCalories} kcal | ${String.format(Locale.US, "%.1f", s.consumedProtein)}g protein
            Remaining Today: ${s.remainingCalories} kcal | ${String.format(Locale.US, "%.1f", s.remainingProtein)}g protein
            Hydration: ${s.todayWaterMl} / ${s.userProfile.dailyWaterGoalMl} ml | Sleep: ${s.todaySleep?.durationHours?.let { String.format(Locale.US, "%.1f h", it) } ?: "Not logged"}
        """.trimIndent()

        viewModelScope.launch {
            _aiCoachState.value = AiCoachChatState.Loading
            try {
                val fullReply = aiCoach.askCoachStream(
                    question = trimmed,
                    contextSummary = contextSummary,
                    onPartialText = { partial ->
                        _aiCoachState.value = AiCoachChatState.Streaming(trimmed, partial)
                    }
                )
                if (fullReply.isNotBlank()) {
                    _aiCoachState.value = AiCoachChatState.Success(trimmed, fullReply)
                } else {
                    _aiCoachState.value = AiCoachChatState.Error("AI Coach returned an empty response.")
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "AI coach question timed out", e)
                _aiCoachState.value = AiCoachChatState.Error("Coach request timed out. Please try again.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "AI coach question failed", e)
                _aiCoachState.value = AiCoachChatState.Error(
                    e.localizedMessage ?: "Unable to answer right now. Verify internet connection."
                )
            }
        }
    }

    fun logCatalogFood(item: IndianFoodItem, grams: Int, slot: MealSlot) {
        val safeGrams = grams.coerceIn(5, 2000)
        viewModelScope.launch {
            val todayKey = RunMetricsCalculator.dateKeyFor(System.currentTimeMillis())
            nutritionRepository.logFood(
                FoodLogEntry(
                    dateKey = todayKey,
                    mealSlot = slot,
                    foodName = item.name,
                    quantityGrams = safeGrams,
                    calories = item.caloriesFor(safeGrams),
                    proteinGrams = (item.proteinFor(safeGrams) * 10.0).roundToInt() / 10.0,
                    carbsGrams = (item.carbsFor(safeGrams) * 10.0).roundToInt() / 10.0,
                    fatGrams = (item.fatFor(safeGrams) * 10.0).roundToInt() / 10.0
                )
            )
            _snackbarMessage.value = "Logged ${safeGrams}g ${item.name} (+${item.caloriesFor(safeGrams)} kcal)"
        }
    }

    fun logCustomFood(
        foodName: String,
        grams: Int,
        calories: Int,
        protein: Double,
        carbs: Double,
        fat: Double,
        slot: MealSlot
    ) {
        val cleanName = foodName.trim().ifEmpty { "Custom Meal" }
        viewModelScope.launch {
            val todayKey = RunMetricsCalculator.dateKeyFor(System.currentTimeMillis())
            nutritionRepository.logFood(
                FoodLogEntry(
                    dateKey = todayKey,
                    mealSlot = slot,
                    foodName = cleanName,
                    quantityGrams = grams.coerceIn(1, 3000),
                    calories = calories.coerceIn(0, 4000),
                    proteinGrams = protein.coerceIn(0.0, 250.0),
                    carbsGrams = carbs.coerceIn(0.0, 500.0),
                    fatGrams = fat.coerceIn(0.0, 200.0)
                )
            )
            _snackbarMessage.value = "Logged $cleanName (+$calories kcal)"
        }
    }

    fun logMealPlanItem(meal: MealPlanItem) {
        viewModelScope.launch {
            val todayKey = RunMetricsCalculator.dateKeyFor(System.currentTimeMillis())
            nutritionRepository.logFood(
                FoodLogEntry(
                    dateKey = todayKey,
                    mealSlot = meal.mealSlot,
                    foodName = meal.title,
                    quantityGrams = meal.totalGrams,
                    calories = meal.calories,
                    proteinGrams = meal.proteinGrams,
                    carbsGrams = meal.carbsGrams,
                    fatGrams = meal.fatGrams
                )
            )
            _snackbarMessage.value = "Logged ${meal.mealSlot.label}: ${meal.title}"
        }
    }

    fun deleteFoodLog(id: Long) {
        viewModelScope.launch {
            nutritionRepository.deleteFoodLog(id)
            _snackbarMessage.value = "Food entry removed"
        }
    }

    fun updateCustomMeal(meal: MealPlanItem) {
        viewModelScope.launch {
            val currentPlan = uiState.value.mealPlan
            // Ensure all 5 slots are persisted when user customizes any single meal
            val updated = currentPlan.map { existing ->
                if (existing.mealSlot == meal.mealSlot) meal.copy(updatedAtMillis = System.currentTimeMillis())
                else existing
            }
            nutritionRepository.saveMealPlan(updated)
            _snackbarMessage.value = "${meal.mealSlot.label} meal updated & saved offline"
        }
    }

    fun updateNutritionPreferences(
        profile: NutritionProfile,
        weightKg: Double,
        heightCm: Double
    ) {
        viewModelScope.launch {
            prefsRepository.updateBodyMetrics(weightKg, heightCm)
            prefsRepository.updateNutritionProfile(profile)
            _snackbarMessage.value = "Nutrition profile & targets updated"
        }
    }

    fun logSleep(hours: Double, quality: Int, note: String) {
        val safeHours = hours.coerceIn(1.0, 16.0)
        val safeQuality = quality.coerceIn(1, 5)
        viewModelScope.launch {
            val todayKey = RunMetricsCalculator.dateKeyFor(System.currentTimeMillis())
            nutritionRepository.saveSleepLog(
                SleepLogEntry(
                    dateKey = todayKey,
                    durationHours = safeHours,
                    qualityRating = safeQuality,
                    note = note.trim()
                )
            )
            _snackbarMessage.value = "Sleep logged: ${String.format(Locale.US, "%.1f", safeHours)}h"
        }
    }

    fun logBodyWeight(weightKg: Double) {
        val safeWeight = weightKg.coerceIn(30.0, 220.0)
        viewModelScope.launch {
            nutritionRepository.logBodyWeight(safeWeight)
            // Keep running calorie calculator & nutrition profile weight automatically synced
            prefsRepository.updateWeightOnly(safeWeight)
            _snackbarMessage.value = "Weight logged: ${String.format(Locale.US, "%.1f", safeWeight)} kg"
        }
    }

    fun addWater(amountMl: Int) {
        viewModelScope.launch {
            runRepository.addWaterIntake(amountMl)
            _snackbarMessage.value = "+${amountMl} ml water logged"
        }
    }

    fun undoWater() {
        viewModelScope.launch {
            runRepository.undoLastWaterIntake()
        }
    }

    private data class ActivityWellnessBundle(
        val runs: List<com.example.model.RunSession>,
        val waters: List<com.example.model.WaterLog>,
        val restDays: List<com.example.model.RestDayLog>,
        val sleeps: List<SleepLogEntry>,
        val weights: List<WeightLogEntry>
    )

    private data class ProfileFoodBundle(
        val userProfile: UserProfile,
        val nutritionProfile: NutritionProfile,
        val foodLogs: List<FoodLogEntry>,
        val mealPlan: List<MealPlanItem>
    )
}
