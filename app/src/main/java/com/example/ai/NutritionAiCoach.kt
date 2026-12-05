package com.example.ai

import android.util.Log
import com.example.model.DailyNutritionTargets
import com.example.model.MealPlanItem
import com.example.model.MealSlot
import com.example.model.NutritionProfile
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

private const val TAG = "NutritionAiCoach"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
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

data class AiMealPlanResult(
    val meals: List<MealPlanItem>,
    val coachNote: String
)

class NutritionAiCoach {

    private val safetySystemInstruction = content {
        text(
            """
            You are GA RUNNER's certified Indian sports nutrition & diet coach for runners.
            STRICT SAFETY & QUALITY RULES:
            1. Ground all calories and macros in standard IFCT (Indian Food Composition Tables) and USDA food values.
            2. Always specify exact quantities in grams (g) or milliliters (ml) for every food item.
            3. STRICTLY obey the user's dietary preference (Vegetarian, Eggetarian, or Non-Vegetarian), budget tier (in INR ₹), allergies, and disliked foods. Never include any allergen listed by the user.
            4. NEVER recommend unsafe crash diets, starvation, extreme deficits, fat-burner pills, steroids, or medical diagnoses. Always respect safe daily calorie floors.
            5. Clearly keep tone practical, supportive, and tailored to everyday Indian home kitchens (soya chunks, dal, paneer, curd, sattu, roasted chana, oats, roti, rice, eggs, chicken, fish, banana, seasonal sabzi).
            6. Remember daily nutrition targets ALREADY include today's GPS running calories burned — never double-count exercise burn.
            """.trimIndent()
        )
    }

    private val mealItemSchema = Schema.obj(
        properties = mapOf(
            "slot" to Schema.enumeration(
                values = listOf("BREAKFAST", "PRE_WORKOUT", "POST_WORKOUT", "LUNCH", "DINNER"),
                description = "Exact meal slot enum key"
            ),
            "title" to Schema.string(description = "Short appetizing Indian meal name"),
            "itemsWithGrams" to Schema.string(description = "Comma-separated ingredients with exact quantities in grams or ml"),
            "totalGrams" to Schema.integer(description = "Total approximate edible weight in grams"),
            "calories" to Schema.integer(description = "Estimated kcal for this meal"),
            "proteinGrams" to Schema.double(description = "Estimated protein in grams"),
            "carbsGrams" to Schema.double(description = "Estimated carbohydrates in grams"),
            "fatGrams" to Schema.double(description = "Estimated fat in grams"),
            "approxInrCost" to Schema.integer(description = "Approximate Indian rupee cost for this meal"),
            "notes" to Schema.string(description = "Brief runner fueling or preparation tip")
        )
    )

    private val dietPlanSchema = Schema.obj(
        properties = mapOf(
            "coachNote" to Schema.string(description = "1-2 sentence personalized coaching summary noting these are estimated values"),
            "meals" to Schema.array(
                items = mealItemSchema,
                description = "Exactly 5 meals covering BREAKFAST, PRE_WORKOUT, POST_WORKOUT, LUNCH, and DINNER"
            )
        )
    )

    private fun planConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = dietPlanSchema
        maxOutputTokens = 8192
        thinkingConfig = thinkingConfig {
            thinkingLevel = level
        }
    }

    private fun chatConfig(level: ThinkingLevel) = generationConfig {
        maxOutputTokens = 1024
        thinkingConfig = thinkingConfig {
            thinkingLevel = level
        }
    }

    // Lazy initialization prevents startup evaluation before App Check is installed
    private val primaryPlanModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-4-hydrogen",
            generationConfig = planConfig(ThinkingLevel.LOW),
            systemInstruction = safetySystemInstruction
        )
    }

    private val fallbackPlanModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            generationConfig = planConfig(ThinkingLevel.MINIMAL),
            systemInstruction = safetySystemInstruction
        )
    }

    private val primaryChatModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-4-hydrogen",
            generationConfig = chatConfig(ThinkingLevel.LOW),
            systemInstruction = safetySystemInstruction
        )
    }

    private val fallbackChatModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            generationConfig = chatConfig(ThinkingLevel.MINIMAL),
            systemInstruction = safetySystemInstruction
        )
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) {
            return true
        }
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { phrase -> phrase in message }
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
            Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) {
                throw e
            }
            Log.w(TAG, "Primary model hit transient error; falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
    }

    suspend fun generateIndianDietPlan(
        userProfile: UserProfile,
        nutritionProfile: NutritionProfile,
        targets: DailyNutritionTargets,
        customRequest: String = ""
    ): AiMealPlanResult {
        val allergiesText = if (nutritionProfile.allergies.isEmpty()) "None"
        else nutritionProfile.allergies.joinToString(", ")
        val dislikesText = nutritionProfile.dislikedFoods.ifBlank { "None" }
        val customNote = if (customRequest.isBlank()) "" else "\nSpecial user request: $customRequest"

        val prompt = """
            Generate a complete 5-meal Indian daily diet plan for this runner:
            - Runner: ${userProfile.runnerName}, Age ${nutritionProfile.ageYears}, Sex: ${nutritionProfile.sex.label}
            - Body stats: ${String.format(Locale.US, "%.1f", userProfile.weightKg)} kg, ${String.format(Locale.US, "%.0f", userProfile.heightCm)} cm
            - Goal: ${nutritionProfile.fitnessGoal.label}
            - Diet preference: ${nutritionProfile.dietPreference.label}
            - Budget tier: ${nutritionProfile.budget.label} (${nutritionProfile.budget.dailyRangeLabel})
            - Allergies to STRICTLY EXCLUDE: $allergiesText
            - Disliked foods to avoid: $dislikesText
            - Today's GPS running activity: ${String.format(Locale.US, "%.2f", targets.todayRunDistanceKm)} km (${targets.runActivityBonusCalories} kcal burned, already included in total target)
            - Daily Targets (do not double-count running calories):
              * Total Calories: ~${targets.totalTargetCalories} kcal
              * Protein: ~${targets.proteinGrams} g
              * Carbs: ~${targets.carbsGrams} g
              * Fat: ~${targets.fatGrams} g$customNote

            Provide EXACTLY 5 meals covering BREAKFAST, PRE_WORKOUT, POST_WORKOUT, LUNCH, and DINNER whose combined calories and protein closely match the daily targets above. Prioritize practical, affordable Indian high-protein foods with exact gram quantities.
        """.trimIndent()

        val jsonString = runWithFallback(
            primary = primaryPlanModel,
            fallback = fallbackPlanModel
        ) { model ->
            val buffer = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                buffer.append(chunk.text.orEmpty())
            }
            buffer.toString()
        }

        if (jsonString.isBlank()) {
            throw IllegalStateException("AI Coach returned an empty diet plan response.")
        }

        // Parse structured JSON response directly (no regex or code fence stripping)
        val root = JSONObject(jsonString)
        val coachNote = root.optString(
            "coachNote",
            "Personalized Indian runner plan generated (values are estimated using standard nutrition tables)."
        )
        val mealsArray = root.getJSONArray("meals")
        val now = System.currentTimeMillis()
        val parsedMeals = mutableListOf<MealPlanItem>()

        for (i in 0 until mealsArray.length()) {
            val obj = mealsArray.getJSONObject(i)
            val slotKey = obj.optString("slot", "BREAKFAST").uppercase(Locale.US)
            val slot = runCatching { MealSlot.valueOf(slotKey) }.getOrNull() ?: continue
            parsedMeals.add(
                MealPlanItem(
                    mealSlot = slot,
                    title = obj.optString("title", slot.label),
                    itemsWithGrams = obj.optString("itemsWithGrams", ""),
                    totalGrams = obj.optInt("totalGrams", 250).coerceIn(30, 1500),
                    calories = obj.optInt("calories", 350).coerceIn(50, 1800),
                    proteinGrams = obj.optDouble("proteinGrams", 20.0).coerceIn(0.0, 120.0),
                    carbsGrams = obj.optDouble("carbsGrams", 40.0).coerceIn(0.0, 250.0),
                    fatGrams = obj.optDouble("fatGrams", 10.0).coerceIn(0.0, 80.0),
                    approxInrCost = obj.optInt("approxInrCost", 40).coerceIn(5, 800),
                    notes = obj.optString("notes", ""),
                    isAiGenerated = true,
                    updatedAtMillis = now
                )
            )
        }

        if (parsedMeals.isEmpty()) {
            throw IllegalStateException("Could not parse meals from AI response.")
        }

        return AiMealPlanResult(
            meals = parsedMeals.sortedBy { it.mealSlot.sortOrder },
            coachNote = coachNote
        )
    }

    suspend fun askCoachStream(
        question: String,
        contextSummary: String,
        onPartialText: (String) -> Unit
    ): String {
        val prompt = """
            Runner Nutrition Context (today):
            $contextSummary

            Runner's Question:
            $question

            Give a concise, practical, safe Indian sports nutrition answer with exact gram quantities where helpful. Keep it clear and well-structured in under 180 words.
        """.trimIndent()

        return runWithFallback(
            primary = primaryChatModel,
            fallback = fallbackChatModel
        ) { model ->
            val accumulated = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    accumulated.append(delta)
                    onPartialText(accumulated.toString())
                }
            }
            accumulated.toString()
        }
    }
}
