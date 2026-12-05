package com.example.ai

import android.util.Log
import com.example.model.CoachPreferences
import com.example.model.DailyNutritionTargets
import com.example.model.DualOptionMeal
import com.example.model.MealOptionDetail
import com.example.model.MealSlot
import com.example.model.NutritionProfile
import com.example.model.SavedCoachReport
import com.example.model.UserProfile
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout
import org.json.JSONObject
import java.util.Locale

private const val TAG = "FitnessCoachAiService"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded"
)

data class AiDualDietResult(
    val meals: List<DualOptionMeal>,
    val summaryNote: String
)

class FitnessCoachAiService {

    private val coachSystemInstruction = content {
        text(
            """
            You are GA RUNNER's dynamic AI Personal Fitness & Indian Sports Nutrition Coach.
            MANDATORY SAFETY & COACHING RULES:
            1. Never recommend unsafe starvation diets, dangerous overtraining, fat-burners, steroids, or medical diagnoses.
            2. Ground Indian meal calories and protein in IFCT/USDA standards with exact gram (g) or ml quantities and realistic INR (₹) cost.
            3. Strictly exclude ALL user allergies and disliked foods.
            4. Provide BOTH a Vegetarian option AND a Non-Vegetarian option for every meal slot so the runner can pick flexibly.
            5. NEVER repeat recently served meal titles provided in the prompt—create fresh, varied everyday Indian dishes.
            6. Daily calorie targets ALREADY include today's GPS running burn—never double-count exercise burn.
            """.trimIndent()
        )
    }

    private fun mealDetailSchema() = Schema.obj(
        properties = mapOf(
            "title" to Schema.string(description = "Fresh Indian dish name"),
            "itemsWithGrams" to Schema.string(description = "Comma-separated ingredients with exact quantities in grams or ml"),
            "calories" to Schema.integer(description = "Estimated kcal"),
            "proteinGrams" to Schema.double(description = "Estimated protein grams"),
            "carbsGrams" to Schema.double(description = "Estimated carbs grams"),
            "fatGrams" to Schema.double(description = "Estimated fat grams"),
            "approxInrCost" to Schema.integer(description = "Approximate INR cost"),
            "totalGrams" to Schema.integer(description = "Approximate total weight in grams")
        )
    )

    private val dualDietSchema = Schema.obj(
        properties = mapOf(
            "summaryNote" to Schema.string(description = "1-2 sentence daily fueling summary noting values are estimates"),
            "meals" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "slot" to Schema.enumeration(
                            values = listOf("BREAKFAST", "PRE_WORKOUT", "POST_WORKOUT", "LUNCH", "DINNER")
                        ),
                        "timingTip" to Schema.string(description = "Short runner timing tip"),
                        "vegOption" to mealDetailSchema(),
                        "nonVegOption" to mealDetailSchema()
                    )
                ),
                description = "Exactly 5 slots: BREAKFAST, PRE_WORKOUT, POST_WORKOUT, LUNCH, DINNER"
            )
        )
    )

    private fun dietConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = dualDietSchema
        maxOutputTokens = 8192
        thinkingConfig = thinkingConfig { thinkingLevel = level }
    }

    private fun reportConfig(level: ThinkingLevel) = generationConfig {
        maxOutputTokens = 1200
        thinkingConfig = thinkingConfig { thinkingLevel = level }
    }

    private val primaryDietModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-4-hydrogen",
            generationConfig = dietConfig(ThinkingLevel.LOW),
            systemInstruction = coachSystemInstruction
        )
    }

    private val fallbackDietModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            generationConfig = dietConfig(ThinkingLevel.MINIMAL),
            systemInstruction = coachSystemInstruction
        )
    }

    private val primaryReportModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-4-hydrogen",
            generationConfig = reportConfig(ThinkingLevel.LOW),
            systemInstruction = coachSystemInstruction
        )
    }

    private val fallbackReportModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            generationConfig = reportConfig(ThinkingLevel.MINIMAL),
            systemInstruction = coachSystemInstruction
        )
    }

    private fun isTransientFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) return true
        if (e is ServerException) {
            val msg = e.message.orEmpty().lowercase()
            if ("app check" in msg || NON_TRANSIENT_HTTP_REGEX.containsMatchIn(msg)) return false
            return TRANSIENT_HTTP_REGEX.containsMatchIn(msg) || TRANSIENT_PHRASES.any { it in msg }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        primary: GenerativeModel,
        fallback: GenerativeModel,
        block: suspend (GenerativeModel) -> T
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primary) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out; failing over to flash-lite", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientFailure(e)) throw e
            Log.w(TAG, "Primary model transient failure; failing over", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
    }

    suspend fun generateFreshDualDietPlan(
        userProfile: UserProfile,
        nutritionProfile: NutritionProfile,
        coachPrefs: CoachPreferences,
        targets: DailyNutritionTargets,
        recoveryReadiness: Int,
        recentMealTitles: Set<String>
    ): AiDualDietResult {
        val avoidList = recentMealTitles.take(15).joinToString("; ").ifBlank { "None" }
        val allergies = nutritionProfile.allergies.joinToString(", ").ifBlank { "None" }
        val dislikes = nutritionProfile.dislikedFoods.ifBlank { "None" }

        val prompt = """
            Build a FRESH 5-meal Indian runner daily diet plan with BOTH Vegetarian and Non-Vegetarian options per slot:
            - Runner: ${userProfile.runnerName}, Age ${nutritionProfile.ageYears}, Sex ${nutritionProfile.sex.label}, ${String.format(Locale.US, "%.1f", userProfile.weightKg)} kg, ${String.format(Locale.US, "%.0f", userProfile.heightCm)} cm
            - Fitness Goal: ${nutritionProfile.fitnessGoal.label} | Workout Intensity: ${coachPrefs.workoutIntensity.label}
            - Recovery Readiness: $recoveryReadiness%
            - Today's GPS Running: ${String.format(Locale.US, "%.2f", targets.todayRunDistanceKm)} km (${targets.runActivityBonusCalories} kcal burned, already included in target)
            - Daily Targets: ~${targets.totalTargetCalories} kcal | Protein ~${targets.proteinGrams}g | Carbs ~${targets.carbsGrams}g | Fat ~${targets.fatGrams}g
            - Monthly Food Budget: ₹${coachPrefs.monthlyFoodBudgetInr}/month (~₹${coachPrefs.dailyFoodBudgetInr}/day)
            - STRICTLY EXCLUDE Allergies: $allergies | Dislikes: $dislikes
            - DO NOT REPEAT these recently served meals: $avoidList

            Return EXACTLY 5 slots (BREAKFAST, PRE_WORKOUT, POST_WORKOUT, LUNCH, DINNER). Keep daily veg total and daily non-veg total close to the target calories, protein, and ~₹${coachPrefs.dailyFoodBudgetInr}/day budget.
        """.trimIndent()

        val jsonStr = runWithFallback(primaryDietModel, fallbackDietModel) { model ->
            val sb = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                sb.append(chunk.text.orEmpty())
            }
            sb.toString()
        }

        if (jsonStr.isBlank()) throw IllegalStateException("AI Coach returned an empty diet plan.")

        val root = JSONObject(jsonStr)
        val summaryNote = root.optString(
            "summaryNote",
            "Fresh AI Indian diet plan generated for today's run load and monthly budget (estimated values)."
        )
        val arr = root.getJSONArray("meals")
        val meals = mutableListOf<DualOptionMeal>()

        for (i in 0 until arr.length()) {
            val item = arr.getJSONObject(i)
            val slot = runCatching { MealSlot.valueOf(item.optString("slot").uppercase(Locale.US)) }.getOrNull() ?: continue
            val veg = parseMealDetail(item.getJSONObject("vegOption"), "Veg ${slot.label}")
            val nonVeg = parseMealDetail(item.getJSONObject("nonVegOption"), "Non-Veg ${slot.label}")
            meals.add(
                DualOptionMeal(
                    mealSlot = slot,
                    vegOption = veg,
                    nonVegOption = nonVeg,
                    timingTip = item.optString("timingTip", slot.timingHint),
                    isAiGenerated = true
                )
            )
        }

        if (meals.isEmpty()) throw IllegalStateException("Could not parse fresh dual diet meals.")
        return AiDualDietResult(
            meals = meals.sortedBy { it.mealSlot.sortOrder },
            summaryNote = summaryNote
        )
    }

    private fun parseMealDetail(obj: JSONObject, fallbackTitle: String): MealOptionDetail = MealOptionDetail(
        title = obj.optString("title", fallbackTitle),
        itemsWithGrams = obj.optString("itemsWithGrams", ""),
        calories = obj.optInt("calories", 380).coerceIn(60, 1600),
        proteinGrams = obj.optDouble("proteinGrams", 22.0).coerceIn(0.0, 120.0),
        carbsGrams = obj.optDouble("carbsGrams", 45.0).coerceIn(0.0, 260.0),
        fatGrams = obj.optDouble("fatGrams", 10.0).coerceIn(0.0, 80.0),
        approxInrCost = obj.optInt("approxInrCost", 45).coerceIn(5, 600),
        totalGrams = obj.optInt("totalGrams", 260).coerceIn(30, 1500)
    )

    suspend fun streamDailyPerformanceReport(
        userProfile: UserProfile,
        nutritionProfile: NutritionProfile,
        coachPrefs: CoachPreferences,
        offlineReport: SavedCoachReport,
        onPartial: (String) -> Unit
    ): String {
        val prompt = """
            Analyze this runner's real data today and write a concise, motivating, safe Indian Personal Fitness Coach Daily Report:
            - Runner: ${userProfile.runnerName} | Age ${nutritionProfile.ageYears}, ${String.format(Locale.US, "%.1f", userProfile.weightKg)} kg, Goal: ${nutritionProfile.fitnessGoal.label}, Intensity: ${coachPrefs.workoutIntensity.label}
            - Monthly Food Budget: ₹${coachPrefs.monthlyFoodBudgetInr}/month (~₹${coachPrefs.dailyFoodBudgetInr}/day)
            - Scores: Performance ${offlineReport.performanceScore}/100 | Nutrition ${offlineReport.nutritionScore}/100 | Recovery ${offlineReport.recoveryScore}/100
            - GPS & Workout Telemetry: ${offlineReport.activitySummary}
            - Nutrition Status: ${offlineReport.nutritionSummary}
            - Recovery Status: ${offlineReport.recoverySummary}

            Structure your report into 3 short bullet sections:
            1. Running & Strength Verdict (specific to today's km, pace, and workout load)
            2. Nutrition & Budget Fueling Fix (practical Indian food suggestion in exact grams for remaining macros)
            3. Recovery & Tomorrow's Gameplan (safe intensity guidance)
            Keep under 200 words, plain clean text, and note that targets are fitness estimates.
        """.trimIndent()

        return runWithFallback(primaryReportModel, fallbackReportModel) { model ->
            val acc = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    acc.append(delta)
                    onPartial(acc.toString())
                }
            }
            acc.toString()
        }
    }
}
