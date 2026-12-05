package com.example.viewmodel

import android.app.Application
import android.speech.tts.TextToSpeech
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.GaRunnerApplication
import com.example.ai.FitnessCoachAiService
import com.example.media.VideoCacheSummary
import com.example.model.BudgetFoodSwap
import com.example.model.CoachExercise
import com.example.model.CoachPreferences
import com.example.model.CompletedWorkoutLog
import com.example.model.DailyNutritionTargets
import com.example.model.DietPreference
import com.example.model.DualOptionMeal
import com.example.model.ExerciseCategory
import com.example.model.FitnessCoachEngine
import com.example.model.FitnessGoal
import com.example.model.FoodLogEntry
import com.example.model.MealOptionDetail
import com.example.model.MealPlanItem
import com.example.model.MealSlot
import com.example.model.NutritionCalculator
import com.example.model.NutritionProfile
import com.example.model.RecoveryLevel
import com.example.model.RecoveryRecommendation
import com.example.model.RunMetricsCalculator
import com.example.model.SavedCoachReport
import com.example.model.StrengthDayPlan
import com.example.model.UserProfile
import com.example.model.WorkoutIntensity
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.Locale
import kotlin.math.roundToInt

private const val TAG = "FitnessCoachViewModel"

sealed interface CoachAiDietState {
    data object Idle : CoachAiDietState
    data object Loading : CoachAiDietState
    data class Success(val note: String) : CoachAiDietState
    data class Error(val message: String) : CoachAiDietState
}

sealed interface CoachAiReportState {
    data object Idle : CoachAiReportState
    data object Loading : CoachAiReportState
    data class Streaming(val text: String) : CoachAiReportState
    data class Success(val text: String) : CoachAiReportState
    data class Error(val message: String) : CoachAiReportState
}

data class ActiveWorkoutTimerState(
    val routineTitle: String = "",
    val category: ExerciseCategory = ExerciseCategory.PRE_RUN_WARMUP,
    val exercises: List<CoachExercise> = emptyList(),
    val currentIndex: Int = 0,
    val currentSet: Int = 1,
    val remainingSeconds: Int = 0,
    val totalExerciseSeconds: Int = 30,
    val isResting: Boolean = false,
    val isRunning: Boolean = false,
    val isFinished: Boolean = false,
    val voiceEnabled: Boolean = true,
    val elapsedTotalSeconds: Int = 0
) {
    val currentExercise: CoachExercise? get() = exercises.getOrNull(currentIndex)
}

data class DailyWorkoutSuggestion(
    val badge: String = "SMART DAILY PICK",
    val title: String = "Pre-Run Warm-Up + Easy Run",
    val reason: String = "Prime your joints with dynamic mobility before hitting your daily GPS goal.",
    val targetCategory: ExerciseCategory = ExerciseCategory.PRE_RUN_WARMUP,
    val suggestedExercises: List<CoachExercise> = emptyList(),
    val hydrationCue: String = "Drink 300 ml water 30 min before training"
)

data class FitnessCoachUiState(
    val userProfile: UserProfile = UserProfile(),
    val nutritionProfile: NutritionProfile = NutritionProfile(),
    val coachPreferences: CoachPreferences = CoachPreferences(),
    val targets: DailyNutritionTargets = NutritionCalculator.calculateDailyTargets(
        UserProfile(), NutritionProfile(), 0.0, 0.0
    ),
    val todayRunKm: Double = 0.0,
    val todayRunPaceSec: Double = 0.0,
    val todayRunCalories: Int = 0,
    val last7DaysKm: Double = 0.0,
    val consumedCalories: Int = 0,
    val consumedProtein: Double = 0.0,
    val recovery: RecoveryRecommendation = RecoveryRecommendation(
        level = RecoveryLevel.READY,
        readinessScore = 90,
        headline = "Ready to Train",
        advice = "Warm up well before running.",
        last7DaysKm = 0.0,
        restDaysThisWeek = 0,
        isTodayRestDay = false
    ),
    val preRunWarmup: List<CoachExercise> = FitnessCoachEngine.buildPreRunWarmup(WorkoutIntensity.MODERATE),
    val postRunCooldown: List<CoachExercise> = FitnessCoachEngine.buildPostRunCooldown(),
    val weeklyStrengthPlan: List<StrengthDayPlan> = emptyList(),
    val todayDayOfWeekIndex: Int = FitnessCoachEngine.currentDayOfWeekMon1ToSun7(),
    val dualDailyDiet: List<DualOptionMeal> = emptyList(),
    val budgetFoodSwaps: List<BudgetFoodSwap> = emptyList(),
    val completedWorkoutsToday: List<CompletedWorkoutLog> = emptyList(),
    val recentCompletedWorkouts: List<CompletedWorkoutLog> = emptyList(),
    val todayReport: SavedCoachReport = SavedCoachReport(
        dateKey = "",
        performanceScore = 75,
        nutritionScore = 75,
        recoveryScore = 85,
        headline = "Ready for Today's Session",
        activitySummary = "",
        nutritionSummary = "",
        recoverySummary = "",
        actionBullets = emptyList()
    ),
    val pastReports: List<SavedCoachReport> = emptyList(),
    val aiDietState: CoachAiDietState = CoachAiDietState.Idle,
    val aiReportState: CoachAiReportState = CoachAiReportState.Idle,
    val activeTimer: ActiveWorkoutTimerState? = null,
    val videoCacheSummary: VideoCacheSummary = VideoCacheSummary(),
    val dailySuggestion: DailyWorkoutSuggestion = DailyWorkoutSuggestion()
)

class FitnessCoachViewModel(application: Application) : AndroidViewModel(application) {

    private val app = application as GaRunnerApplication
    private val runRepository = app.runRepository
    private val nutritionRepository = app.nutritionRepository
    private val coachRepository = app.fitnessCoachRepository
    private val prefsRepository = app.userPreferencesRepository
    private val videoRepository = app.exerciseVideoRepository
    private val aiService = FitnessCoachAiService()

    private val _rotationSalt = MutableStateFlow(0)
    private val _aiGeneratedDualDiet = MutableStateFlow<List<DualOptionMeal>?>(null)
    private val _aiDietState = MutableStateFlow<CoachAiDietState>(CoachAiDietState.Idle)
    private val _aiReportState = MutableStateFlow<CoachAiReportState>(CoachAiReportState.Idle)
    private val _activeTimer = MutableStateFlow<ActiveWorkoutTimerState?>(null)
    private val _snackbarMessage = MutableStateFlow<String?>(null)
    val snackbarMessage: StateFlow<String?> = _snackbarMessage.asStateFlow()

    private var timerJob: Job? = null
    private var tts: TextToSpeech? = null
    private var ttsReady = false

    init {
        tts = TextToSpeech(application.applicationContext) { status ->
            if (status == TextToSpeech.SUCCESS) {
                tts?.language = Locale.US
                ttsReady = true
            }
        }
        viewModelScope.launch {
            videoRepository.ensureManifestLoaded()
        }
    }

    private val baseDataFlow = combine(
        runRepository.allRuns,
        runRepository.allWaterLogs,
        runRepository.allRestDays,
        nutritionRepository.allFoodLogs,
        nutritionRepository.allSleepLogs
    ) { runs, waters, rests, foods, sleeps ->
        BaseTelemetryBundle(runs, waters, rests, foods, sleeps)
    }

    private val prefsAndCoachFlow = combine(
        prefsRepository.userProfileFlow,
        prefsRepository.nutritionProfileFlow,
        prefsRepository.coachPreferencesFlow,
        coachRepository.workoutLogs,
        coachRepository.recentMealTitles
    ) { user, nut, coachPrefs, workouts, recentMeals ->
        PrefsCoachBundle(user, nut, coachPrefs, workouts, recentMeals)
    }

    private val dynamicUiFlow = combine(
        coachRepository.savedReports,
        _rotationSalt,
        _aiGeneratedDualDiet,
        _aiDietState,
        _aiReportState
    ) { reports, salt, aiDiet, aiDietState, aiReportState ->
        DynamicAiBundle(reports, salt, aiDiet, aiDietState, aiReportState)
    }

    val uiState: StateFlow<FitnessCoachUiState> = combine(
        baseDataFlow,
        prefsAndCoachFlow,
        dynamicUiFlow,
        _activeTimer,
        videoRepository.cacheSummary
    ) { base, prefs, dyn, activeTimer, videoCache ->
        val todayKey = RunMetricsCalculator.dateKeyFor(System.currentTimeMillis())
        val todayRuns = base.runs.filter { RunMetricsCalculator.dateKeyFor(it.startTimeMillis) == todayKey }
        val todayRunKm = todayRuns.sumOf { it.distanceKm }
        val todayRunCal = todayRuns.sumOf { it.caloriesBurned }
        val todayPace = if (todayRuns.isNotEmpty()) {
            RunMetricsCalculator.calculatePaceSecPerKm(
                todayRuns.sumOf { it.distanceMeters },
                todayRuns.sumOf { it.durationMillis }
            )
        } else 0.0

        val weekCutoff = System.currentTimeMillis() - 7L * 86_400_000L
        val last7Km = base.runs.filter { it.startTimeMillis >= weekCutoff }.sumOf { it.distanceKm }

        val targets = NutritionCalculator.calculateDailyTargets(
            userProfile = prefs.userProfile,
            nutritionProfile = prefs.nutritionProfile,
            todayRunDistanceKm = todayRunKm,
            todayRunCaloriesBurned = todayRunCal
        )

        val todayFoods = base.foodLogs.filter { it.dateKey == todayKey }
        val consumedCal = todayFoods.sumOf { it.calories }
        val consumedProt = todayFoods.sumOf { it.proteinGrams }
        val todayWaterMl = base.waterLogs.filter { it.dateKey == todayKey }.sumOf { it.amountMl }
        val todaySleep = base.sleepLogs.firstOrNull { it.dateKey == todayKey }

        val recovery = runRepository.computeRecoveryRecommendation(
            runs = base.runs,
            restDays = base.restDays,
            todayWaterMl = todayWaterMl,
            waterGoalMl = prefs.userProfile.dailyWaterGoalMl,
            dailyGoalKm = prefs.userProfile.dailyGoalKm
        )

        val warmup = FitnessCoachEngine.buildPreRunWarmup(prefs.coachPreferences.workoutIntensity)
        val cooldown = FitnessCoachEngine.buildPostRunCooldown()
        val weeklyPlan = FitnessCoachEngine.buildWeeklyStrengthPlan(
            goal = prefs.nutritionProfile.fitnessGoal,
            intensity = prefs.coachPreferences.workoutIntensity,
            todayRunKm = todayRunKm,
            recoveryScore = recovery.readinessScore
        )

        val dualDiet = dyn.aiDiet ?: FitnessCoachEngine.generateFreshOfflineDualDiet(
            targets = targets,
            nutritionProfile = prefs.nutritionProfile,
            coachPreferences = prefs.coachPreferences,
            recentMealTitles = prefs.recentMealTitles,
            rotationSalt = dyn.rotationSalt
        )

        val budgetSwaps = FitnessCoachEngine.buildMonthlyBudgetSwaps(
            monthlyBudgetInr = prefs.coachPreferences.monthlyFoodBudgetInr,
            dietPreference = prefs.nutritionProfile.dietPreference,
            allergies = prefs.nutritionProfile.allergies
        )

        val completedToday = prefs.workoutLogs.filter { it.dateKey == todayKey }
        val offlineReport = FitnessCoachEngine.buildOfflineDailyReport(
            todayDateKey = todayKey,
            runs = base.runs,
            targets = targets,
            consumedCalories = consumedCal,
            consumedProtein = consumedProt,
            todayWaterMl = todayWaterMl,
            waterGoalMl = prefs.userProfile.dailyWaterGoalMl,
            todaySleep = todaySleep,
            sleepGoalHours = prefs.nutritionProfile.sleepGoalHours,
            recovery = recovery,
            completedWorkoutsToday = completedToday,
            nutritionProfile = prefs.nutritionProfile,
            coachPrefs = prefs.coachPreferences
        )

        val savedToday = dyn.savedReports.firstOrNull { it.dateKey == todayKey }
        val mergedTodayReport = if (savedToday != null && savedToday.aiDeepAnalysis.isNotBlank()) {
            offlineReport.copy(aiDeepAnalysis = savedToday.aiDeepAnalysis)
        } else offlineReport

        val todayDow = FitnessCoachEngine.currentDayOfWeekMon1ToSun7()
        val todayStrength = weeklyPlan.firstOrNull { it.dayOfWeekIndex == todayDow } ?: weeklyPlan.firstOrNull()
        val waterLeftMl = (prefs.userProfile.dailyWaterGoalMl - todayWaterMl).coerceAtLeast(0)
        val hydrationCue = if (waterLeftMl > 0) {
            "Hydration focus: $waterLeftMl ml remaining toward your ${prefs.userProfile.dailyWaterGoalMl} ml goal"
        } else {
            "Hydration target hit! Sip electrolytes after intense sessions"
        }
        val dailySuggestion = when {
            recovery.readinessScore < 60 || recovery.isTodayRestDay -> DailyWorkoutSuggestion(
                badge = "RECOVERY-FIRST PICK",
                title = "Post-Run Stretching & Active Recovery",
                reason = "Readiness is ${recovery.readinessScore}% — prioritize mobility, breathing, and joint recovery today.",
                targetCategory = ExerciseCategory.POST_RUN_COOLDOWN,
                suggestedExercises = cooldown,
                hydrationCue = hydrationCue
            )
            todayRunKm >= prefs.userProfile.dailyGoalKm * 0.6 -> DailyWorkoutSuggestion(
                badge = "POST-RUN SMART PICK",
                title = "Runner Cool-Down + Mobility Video Flow",
                reason = "You already logged ${String.format(Locale.US, "%.2f", todayRunKm)} km today. Release calves, quads, and hips now.",
                targetCategory = ExerciseCategory.POST_RUN_COOLDOWN,
                suggestedExercises = cooldown,
                hydrationCue = hydrationCue
            )
            todayRunKm > 0.0 && todayStrength != null -> DailyWorkoutSuggestion(
                badge = "STRENGTH + RUN COMBO",
                title = todayStrength.title,
                reason = "Great job running ${String.format(Locale.US, "%.1f", todayRunKm)} km! Pair it with today's ${todayStrength.focusCategory.label} videos.",
                targetCategory = todayStrength.focusCategory,
                suggestedExercises = todayStrength.exercises,
                hydrationCue = hydrationCue
            )
            else -> DailyWorkoutSuggestion(
                badge = "DAILY COACH PICK",
                title = "Pre-Run Dynamic Warm-Up → ${String.format(Locale.US, "%.1f", prefs.userProfile.dailyGoalKm)} km Run",
                reason = "Readiness is ${recovery.readinessScore}%. Complete the 4-min HD warm-up before your run, then hit ${todayStrength?.title ?: "Core Strength"}.",
                targetCategory = ExerciseCategory.PRE_RUN_WARMUP,
                suggestedExercises = warmup,
                hydrationCue = hydrationCue
            )
        }

        FitnessCoachUiState(
            userProfile = prefs.userProfile,
            nutritionProfile = prefs.nutritionProfile,
            coachPreferences = prefs.coachPreferences,
            targets = targets,
            todayRunKm = todayRunKm,
            todayRunPaceSec = todayPace,
            todayRunCalories = todayRunCal.roundToInt(),
            last7DaysKm = last7Km,
            consumedCalories = consumedCal,
            consumedProtein = consumedProt,
            recovery = recovery,
            preRunWarmup = warmup,
            postRunCooldown = cooldown,
            weeklyStrengthPlan = weeklyPlan,
            todayDayOfWeekIndex = todayDow,
            dualDailyDiet = dualDiet,
            budgetFoodSwaps = budgetSwaps,
            completedWorkoutsToday = completedToday,
            recentCompletedWorkouts = prefs.workoutLogs.take(10),
            todayReport = mergedTodayReport,
            pastReports = dyn.savedReports.filter { it.dateKey != todayKey },
            aiDietState = dyn.aiDietState,
            aiReportState = dyn.aiReportState,
            activeTimer = activeTimer,
            videoCacheSummary = videoCache,
            dailySuggestion = dailySuggestion
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = FitnessCoachUiState()
    )

    fun clearSnackbar() {
        _snackbarMessage.value = null
    }

    fun cacheRoutineVideosOffline(title: String, exercises: List<CoachExercise>) {
        viewModelScope.launch {
            _snackbarMessage.value = "Caching HD human videos for $title..."
            val (cached, total) = videoRepository.cacheRoutineVideos(exercises)
            _snackbarMessage.value = if (cached > 0) {
                "Cached $cached/$total HD videos for offline playback"
            } else {
                "Connect to internet once to cache exercise videos offline"
            }
        }
    }

    fun clearOfflineVideoCache() {
        viewModelScope.launch {
            videoRepository.clearAllCachedVideos()
            _snackbarMessage.value = "Offline video cache cleared"
        }
    }

    fun rotateFreshOfflineDiet() {
        val current = uiState.value.dualDailyDiet
        viewModelScope.launch {
            if (current.isNotEmpty()) {
                coachRepository.recordServedMeals(current)
            }
            _aiGeneratedDualDiet.value = null
            _rotationSalt.value += 1
            _aiDietState.value = CoachAiDietState.Idle
            _snackbarMessage.value = "Rotated fresh Indian Veg & Non-Veg meals (avoiding repeats)"
        }
    }

    fun generateFreshAiDietPlan() {
        val s = uiState.value
        if (!s.coachPreferences.aiAssistanceEnabled) {
            _snackbarMessage.value = "AI assistance is disabled in Coach Settings. Using offline engine."
            rotateFreshOfflineDiet()
            return
        }
        viewModelScope.launch {
            _aiDietState.value = CoachAiDietState.Loading
            try {
                val recentTitles = s.dualDailyDiet.flatMap { listOf(it.vegOption.title, it.nonVegOption.title) }.toSet()
                val result = aiService.generateFreshDualDietPlan(
                    userProfile = s.userProfile,
                    nutritionProfile = s.nutritionProfile,
                    coachPrefs = s.coachPreferences,
                    targets = s.targets,
                    recoveryReadiness = s.recovery.readinessScore,
                    recentMealTitles = recentTitles
                )
                _aiGeneratedDualDiet.value = result.meals
                coachRepository.recordServedMeals(result.meals)
                // Also sync user's preferred option into Nutrition tab's offline meal plan!
                val preferredMeals = result.meals.map { dual ->
                    val chosen = if (s.nutritionProfile.dietPreference == DietPreference.VEG) dual.vegOption else dual.nonVegOption
                    MealPlanItem(
                        mealSlot = dual.mealSlot,
                        title = chosen.title,
                        itemsWithGrams = chosen.itemsWithGrams,
                        totalGrams = chosen.totalGrams,
                        calories = chosen.calories,
                        proteinGrams = chosen.proteinGrams,
                        carbsGrams = chosen.carbsGrams,
                        fatGrams = chosen.fatGrams,
                        approxInrCost = chosen.approxInrCost,
                        notes = dual.timingTip,
                        isAiGenerated = true
                    )
                }
                nutritionRepository.saveMealPlan(preferredMeals)
                _aiDietState.value = CoachAiDietState.Success(result.summaryNote)
                _snackbarMessage.value = "Fresh AI Veg & Non-Veg plan generated & saved offline"
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "AI dual diet timed out", e)
                _aiDietState.value = CoachAiDietState.Error("AI Coach timed out. Try again or tap Fresh Offline Plan.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "AI dual diet failed", e)
                _aiDietState.value = CoachAiDietState.Error(
                    e.localizedMessage ?: "AI Coach unreachable. Offline rule-based plan remains ready."
                )
            }
        }
    }

    fun generateAiDailyReport() {
        val s = uiState.value
        if (!s.coachPreferences.aiAssistanceEnabled) {
            saveOfflineDailyReportSnapshot()
            return
        }
        viewModelScope.launch {
            _aiReportState.value = CoachAiReportState.Loading
            try {
                val fullAnalysis = aiService.streamDailyPerformanceReport(
                    userProfile = s.userProfile,
                    nutritionProfile = s.nutritionProfile,
                    coachPrefs = s.coachPreferences,
                    offlineReport = s.todayReport,
                    onPartial = { partial ->
                        _aiReportState.value = CoachAiReportState.Streaming(partial)
                    }
                )
                if (fullAnalysis.isNotBlank()) {
                    coachRepository.saveCoachReport(
                        s.todayReport.copy(
                            aiDeepAnalysis = fullAnalysis,
                            updatedAtMillis = System.currentTimeMillis()
                        )
                    )
                    _aiReportState.value = CoachAiReportState.Success(fullAnalysis)
                    _snackbarMessage.value = "AI Daily Report saved offline"
                } else {
                    _aiReportState.value = CoachAiReportState.Error("AI Coach returned an empty report.")
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "AI report timed out", e)
                _aiReportState.value = CoachAiReportState.Error("AI report timed out. Offline report is available above.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "AI report failed", e)
                _aiReportState.value = CoachAiReportState.Error(
                    e.localizedMessage ?: "Unable to generate AI report right now."
                )
            }
        }
    }

    fun saveOfflineDailyReportSnapshot() {
        val report = uiState.value.todayReport
        viewModelScope.launch {
            coachRepository.saveCoachReport(report.copy(updatedAtMillis = System.currentTimeMillis()))
            _snackbarMessage.value = "Daily report snapshot saved locally"
        }
    }

    fun logMealOption(slot: MealSlot, option: MealOptionDetail) {
        viewModelScope.launch {
            val todayKey = RunMetricsCalculator.dateKeyFor(System.currentTimeMillis())
            nutritionRepository.logFood(
                FoodLogEntry(
                    dateKey = todayKey,
                    mealSlot = slot,
                    foodName = option.title,
                    quantityGrams = option.totalGrams,
                    calories = option.calories,
                    proteinGrams = option.proteinGrams,
                    carbsGrams = option.carbsGrams,
                    fatGrams = option.fatGrams
                )
            )
            _snackbarMessage.value = "Logged ${option.title} (+${option.calories} kcal, ${option.proteinGrams.roundToInt()}g P)"
        }
    }

    fun logBudgetSwap(swap: BudgetFoodSwap) {
        viewModelScope.launch {
            val todayKey = RunMetricsCalculator.dateKeyFor(System.currentTimeMillis())
            nutritionRepository.logFood(
                FoodLogEntry(
                    dateKey = todayKey,
                    mealSlot = MealSlot.SNACK,
                    foodName = swap.affordableAlternative,
                    quantityGrams = swap.exactGrams,
                    calories = swap.calories,
                    proteinGrams = swap.proteinGrams,
                    carbsGrams = 20.0,
                    fatGrams = 5.0
                )
            )
            _snackbarMessage.value = "Logged ${swap.affordableAlternative} (${swap.exactGrams}g)"
        }
    }

    fun updateCoachSettings(
        goal: FitnessGoal,
        dietPreference: DietPreference,
        intensity: WorkoutIntensity,
        monthlyBudgetInr: Int,
        aiEnabled: Boolean
    ) {
        val currentNut = uiState.value.nutritionProfile
        viewModelScope.launch {
            prefsRepository.updateNutritionProfile(
                currentNut.copy(
                    fitnessGoal = goal,
                    dietPreference = dietPreference
                )
            )
            prefsRepository.updateCoachPreferences(
                CoachPreferences(
                    monthlyFoodBudgetInr = monthlyBudgetInr,
                    workoutIntensity = intensity,
                    aiAssistanceEnabled = aiEnabled
                )
            )
            _aiGeneratedDualDiet.value = null
            _snackbarMessage.value = "Coach goals, budget & intensity updated"
        }
    }

    // --- Interactive Guided Exercise Timer ---

    fun startGuidedRoutine(
        title: String,
        category: ExerciseCategory,
        exercises: List<CoachExercise>
    ) {
        if (exercises.isEmpty()) return
        timerJob?.cancel()
        val first = exercises.first()
        _activeTimer.value = ActiveWorkoutTimerState(
            routineTitle = title,
            category = category,
            exercises = exercises,
            currentIndex = 0,
            currentSet = 1,
            remainingSeconds = first.durationSec,
            totalExerciseSeconds = first.durationSec,
            isResting = false,
            isRunning = true,
            isFinished = false,
            voiceEnabled = uiState.value.userProfile.voiceAnnouncementsEnabled
        )
        speakCue("Starting $title. First exercise: ${first.name}.")
        launchTicker()
    }

    fun toggleTimerPlayPause() {
        val st = _activeTimer.value ?: return
        if (st.isFinished) return
        val nextRunning = !st.isRunning
        _activeTimer.value = st.copy(isRunning = nextRunning)
        if (nextRunning) launchTicker() else timerJob?.cancel()
    }

    fun toggleTimerVoice() {
        val st = _activeTimer.value ?: return
        _activeTimer.value = st.copy(voiceEnabled = !st.voiceEnabled)
    }

    fun nextExerciseInTimer() {
        val st = _activeTimer.value ?: return
        val nextIdx = st.currentIndex + 1
        if (nextIdx >= st.exercises.size) {
            finishRoutine(st)
        } else {
            val nextEx = st.exercises[nextIdx]
            _activeTimer.value = st.copy(
                currentIndex = nextIdx,
                currentSet = 1,
                remainingSeconds = nextEx.durationSec,
                totalExerciseSeconds = nextEx.durationSec,
                isResting = false
            )
            speakCue("Next: ${nextEx.name}.")
        }
    }

    fun previousExerciseInTimer() {
        val st = _activeTimer.value ?: return
        val prevIdx = (st.currentIndex - 1).coerceAtLeast(0)
        val prevEx = st.exercises[prevIdx]
        _activeTimer.value = st.copy(
            currentIndex = prevIdx,
            currentSet = 1,
            remainingSeconds = prevEx.durationSec,
            totalExerciseSeconds = prevEx.durationSec,
            isResting = false
        )
    }

    fun dismissWorkoutTimer() {
        timerJob?.cancel()
        _activeTimer.value = null
    }

    private fun launchTicker() {
        timerJob?.cancel()
        timerJob = viewModelScope.launch {
            while (true) {
                delay(1000L)
                val st = _activeTimer.value ?: break
                if (!st.isRunning || st.isFinished) break

                val nextRem = st.remainingSeconds - 1
                val elapsed = st.elapsedTotalSeconds + 1
                if (nextRem in 1..3) {
                    speakCue("$nextRem")
                }

                if (nextRem > 0) {
                    _activeTimer.value = st.copy(remainingSeconds = nextRem, elapsedTotalSeconds = elapsed)
                } else {
                    val currentEx = st.currentExercise ?: break
                    if (st.isResting) {
                        // Rest ended -> begin next set or next exercise
                        if (st.currentSet < currentEx.sets) {
                            val nextSet = st.currentSet + 1
                            _activeTimer.value = st.copy(
                                currentSet = nextSet,
                                isResting = false,
                                remainingSeconds = currentEx.durationSec,
                                totalExerciseSeconds = currentEx.durationSec,
                                elapsedTotalSeconds = elapsed
                            )
                            speakCue("Set $nextSet of ${currentEx.name}. Go!")
                        } else {
                            val nextIdx = st.currentIndex + 1
                            if (nextIdx >= st.exercises.size) {
                                finishRoutine(st.copy(elapsedTotalSeconds = elapsed))
                                break
                            } else {
                                val nextEx = st.exercises[nextIdx]
                                _activeTimer.value = st.copy(
                                    currentIndex = nextIdx,
                                    currentSet = 1,
                                    isResting = false,
                                    remainingSeconds = nextEx.durationSec,
                                    totalExerciseSeconds = nextEx.durationSec,
                                    elapsedTotalSeconds = elapsed
                                )
                                speakCue("Next exercise: ${nextEx.name}.")
                            }
                        }
                    } else {
                        // Work interval finished -> rest before next set/exercise or finish
                        val hasMoreSets = st.currentSet < currentEx.sets
                        val hasMoreExercises = st.currentIndex < st.exercises.lastIndex
                        if (!hasMoreSets && !hasMoreExercises) {
                            finishRoutine(st.copy(elapsedTotalSeconds = elapsed))
                            break
                        } else {
                            val rest = currentEx.restSec.coerceAtLeast(10)
                            _activeTimer.value = st.copy(
                                isResting = true,
                                remainingSeconds = rest,
                                totalExerciseSeconds = rest,
                                elapsedTotalSeconds = elapsed
                            )
                            speakCue("Rest for $rest seconds.")
                        }
                    }
                }
            }
        }
    }

    private fun finishRoutine(st: ActiveWorkoutTimerState) {
        timerJob?.cancel()
        _activeTimer.value = st.copy(isRunning = false, isFinished = true, remainingSeconds = 0)
        speakCue("Workout complete! Great work.")
        val mins = (st.elapsedTotalSeconds / 60).coerceAtLeast(1)
        viewModelScope.launch {
            coachRepository.recordCompletedWorkout(
                category = st.category,
                title = st.routineTitle,
                durationMinutes = mins
            )
            _snackbarMessage.value = "Completed ${st.routineTitle} ($mins min) • Logged offline"
        }
    }

    fun markRoutineCompletedManually(title: String, category: ExerciseCategory, estMinutes: Int) {
        viewModelScope.launch {
            coachRepository.recordCompletedWorkout(category, title, estMinutes)
            _snackbarMessage.value = "Marked $title complete!"
        }
    }

    private fun speakCue(message: String) {
        val enabled = _activeTimer.value?.voiceEnabled ?: false
        if (enabled && ttsReady) {
            tts?.speak(message, TextToSpeech.QUEUE_FLUSH, null, "coach_cue_${System.currentTimeMillis()}")
        }
    }

    override fun onCleared() {
        super.onCleared()
        timerJob?.cancel()
        tts?.stop()
        tts?.shutdown()
    }

    private data class BaseTelemetryBundle(
        val runs: List<com.example.model.RunSession>,
        val waterLogs: List<com.example.model.WaterLog>,
        val restDays: List<com.example.model.RestDayLog>,
        val foodLogs: List<FoodLogEntry>,
        val sleepLogs: List<com.example.model.SleepLogEntry>
    )

    private data class PrefsCoachBundle(
        val userProfile: UserProfile,
        val nutritionProfile: NutritionProfile,
        val coachPreferences: CoachPreferences,
        val workoutLogs: List<CompletedWorkoutLog>,
        val recentMealTitles: Set<String>
    )

    private data class DynamicAiBundle(
        val savedReports: List<SavedCoachReport>,
        val rotationSalt: Int,
        val aiDiet: List<DualOptionMeal>?,
        val aiDietState: CoachAiDietState,
        val aiReportState: CoachAiReportState
    )
}
