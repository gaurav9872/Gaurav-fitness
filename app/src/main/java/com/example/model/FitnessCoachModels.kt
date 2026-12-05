package com.example.model

enum class WorkoutIntensity(val label: String, val multiplier: Double, val subtitle: String) {
    LIGHT("Light", 0.75, "Beginner / recovery-friendly volume"),
    MODERATE("Moderate", 1.0, "Balanced runner conditioning"),
    INTENSE("Intense", 1.25, "Athletic high-output conditioning")
}

enum class ExerciseCategory(val label: String) {
    PRE_RUN_WARMUP("Pre-Run Warm-Up"),
    POST_RUN_COOLDOWN("Post-Run Cool-Down"),
    STRENGTH_LEGS("Legs & Glutes"),
    STRENGTH_CORE("Core Stability"),
    STRENGTH_ABS("Abs & Anti-Rotation"),
    STRENGTH_FULL_BODY("Full Body"),
    ACTIVE_RECOVERY("Mobility & Recovery")
}

enum class VisualPoseType {
    HIGH_KNEES,
    LEG_SWINGS,
    HIP_CIRCLES,
    WALKING_LUNGE,
    ANKLE_MOBILITY,
    BUTT_KICKS,
    QUAD_STRETCH,
    CALF_STRETCH,
    HAMSTRING_STRETCH,
    HIP_FLEXOR_STRETCH,
    GLUTE_FIGURE_FOUR,
    CHILD_POSE_BREATH,
    SQUAT,
    SPLIT_SQUAT,
    GLUTE_BRIDGE,
    CALF_RAISE,
    WALL_SIT,
    PLANK,
    SIDE_PLANK,
    DEAD_BUG,
    BIRD_DOG,
    BICYCLE_CRUNCH,
    MOUNTAIN_CLIMBER,
    LEG_RAISE,
    PUSH_UP,
    SUPERMAN_HOLD
}

data class CoachExercise(
    val id: String,
    val name: String,
    val category: ExerciseCategory,
    val poseType: VisualPoseType,
    val durationSec: Int,
    val sets: Int = 1,
    val repsHint: String = "",
    val restSec: Int = 15,
    val targetMuscles: String,
    val instructions: List<String>,
    val safetyCue: String
)

data class StrengthDayPlan(
    val dayOfWeekIndex: Int, // 1 = Mon .. 7 = Sun
    val dayShort: String,
    val title: String,
    val focusCategory: ExerciseCategory,
    val estimatedMinutes: Int,
    val exercises: List<CoachExercise>,
    val coachTip: String,
    val safetyAdjusted: Boolean = false
)

data class MealOptionDetail(
    val title: String,
    val itemsWithGrams: String,
    val calories: Int,
    val proteinGrams: Double,
    val carbsGrams: Double,
    val fatGrams: Double,
    val approxInrCost: Int,
    val totalGrams: Int
)

data class DualOptionMeal(
    val mealSlot: MealSlot,
    val vegOption: MealOptionDetail,
    val nonVegOption: MealOptionDetail,
    val timingTip: String,
    val isAiGenerated: Boolean = false
)

data class BudgetFoodSwap(
    val expensiveItem: String,
    val expensiveCostInr: Int,
    val affordableAlternative: String,
    val exactGrams: Int,
    val calories: Int,
    val proteinGrams: Double,
    val affordableCostInr: Int,
    val isVegetarian: Boolean,
    val whyItWorks: String
)

data class CoachPreferences(
    val monthlyFoodBudgetInr: Int = 5500,
    val workoutIntensity: WorkoutIntensity = WorkoutIntensity.MODERATE,
    val aiAssistanceEnabled: Boolean = true
) {
    val dailyFoodBudgetInr: Int
        get() = (monthlyFoodBudgetInr / 30).coerceIn(80, 1500)
}

data class CompletedWorkoutLog(
    val id: Long = 0L,
    val dateKey: String,
    val category: ExerciseCategory,
    val title: String,
    val durationMinutes: Int,
    val timestampMillis: Long = System.currentTimeMillis()
)

data class SavedCoachReport(
    val dateKey: String,
    val performanceScore: Int,
    val nutritionScore: Int,
    val recoveryScore: Int,
    val headline: String,
    val activitySummary: String,
    val nutritionSummary: String,
    val recoverySummary: String,
    val actionBullets: List<String>,
    val aiDeepAnalysis: String = "",
    val updatedAtMillis: Long = System.currentTimeMillis()
)
