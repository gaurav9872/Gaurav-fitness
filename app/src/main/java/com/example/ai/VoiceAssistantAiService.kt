package com.example.ai

import android.util.Log
import com.example.model.CoachPreferences
import com.example.model.DailyNutritionTargets
import com.example.model.NutritionProfile
import com.example.model.RunMetricsCalculator
import com.example.model.UserProfile
import com.example.tracking.LiveRunState
import com.example.tracking.TrackingStatus
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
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
import java.util.Locale

private const val TAG = "VoiceAssistantAiService"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

private val VOICE_TRANSIENT_HTTP_REGEX = Regex("\\b(?:429|503|504)\\b")
private val VOICE_NON_TRANSIENT_HTTP_REGEX = Regex("\\b(?:400|401|403)\\b")
private val VOICE_TRANSIENT_PHRASES = listOf(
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

class VoiceAssistantAiService {

    private val systemInstruction = content {
        text(
            """
            You are GA VOICE ASSISTANT, the hands-free running, Indian nutrition, and fitness voice coach inside GA RUNNER.
            RULES FOR SPOKEN VOICE REPLIES:
            1. Keep answers crisp, warm, and natural for Text-to-Speech: 2 to 4 short sentences max (under 85 words).
            2. NEVER use markdown formatting (*, **, #, bullet lists, or tables) because your response is read aloud.
            3. Reply strictly in simple conversational Hindi (Devanagari script) if asked to reply in Hindi; otherwise reply in crisp Indian English.
            4. Give practical Indian food quantities in grams and safe running/strength coaching grounded in the runner's live telemetry.
            5. NEVER recommend starvation diets, extreme deficits, unsafe exercises, or medical diagnoses. Remind users if needed that numbers are fitness estimates.
            """.trimIndent()
        )
    }

    private fun voiceConfig(level: ThinkingLevel) = generationConfig {
        maxOutputTokens = 512
        thinkingConfig = thinkingConfig { thinkingLevel = level }
    }

    private val primaryModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-4-hydrogen",
            generationConfig = voiceConfig(ThinkingLevel.LOW),
            systemInstruction = systemInstruction
        )
    }

    private val fallbackModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            generationConfig = voiceConfig(ThinkingLevel.MINIMAL),
            systemInstruction = systemInstruction
        )
    }

    private fun isTransientFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) return true
        if (e is ServerException) {
            val msg = e.message.orEmpty().lowercase()
            if ("app check" in msg || VOICE_NON_TRANSIENT_HTTP_REGEX.containsMatchIn(msg)) return false
            return VOICE_TRANSIENT_HTTP_REGEX.containsMatchIn(msg) || VOICE_TRANSIENT_PHRASES.any { it in msg }
        }
        return false
    }

    private suspend fun <T> runWithFallback(block: suspend (GenerativeModel) -> T): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primaryModel) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary voice AI model timed out; failing over to flash-lite", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientFailure(e)) throw e
            Log.w(TAG, "Primary voice AI model transient error; failing over", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallbackModel) }
    }

    suspend fun streamVoiceAnswer(
        question: String,
        replyInHindi: Boolean,
        recentTurns: List<Pair<Boolean, String>>,
        liveRun: LiveRunState,
        todayRunKm: Double,
        todayRunKcal: Double,
        consumedKcal: Int,
        consumedProteinG: Double,
        targets: DailyNutritionTargets,
        userProfile: UserProfile,
        nutritionProfile: NutritionProfile,
        coachPrefs: CoachPreferences,
        onPartial: (String) -> Unit
    ): String {
        val runContext = if (liveRun.status != TrackingStatus.IDLE) {
            "ACTIVE RUN (${liveRun.status.name}): ${String.format(Locale.US, "%.2f", liveRun.distanceKm)} km, " +
                "Time ${RunMetricsCalculator.formatFullClock(liveRun.elapsedMillis)}, " +
                "Pace ${RunMetricsCalculator.formatPace(liveRun.avgPaceSecPerKm)} /km, " +
                "Speed ${String.format(Locale.US, "%.1f", liveRun.currentSpeedKmh)} km/h, " +
                "Calories ${liveRun.caloriesBurned.toInt()} kcal."
        } else {
            "IDLE: Today's completed running is ${String.format(Locale.US, "%.2f", todayRunKm)} km (${todayRunKcal.toInt()} kcal burned). Daily goal: ${String.format(Locale.US, "%.1f", userProfile.dailyGoalKm)} km."
        }

        val remainingKcal = (targets.totalTargetCalories - consumedKcal).coerceAtLeast(0)
        val remainingProtein = (targets.proteinGrams - consumedProteinG).coerceAtLeast(0.0)
        val langInstruction = if (replyInHindi) {
            "Reply ONLY in natural spoken Hindi (Devanagari script, warm coaching tone, 2-4 crisp sentences)."
        } else {
            "Reply ONLY in crisp natural spoken English (warm coaching tone, 2-4 crisp sentences)."
        }
        val historyBlock = if (recentTurns.isNotEmpty()) {
            val formatted = recentTurns.takeLast(6).joinToString("\n") { (isUser, msg) ->
                "${if (isUser) "Runner" else "Coach"}: ${msg.take(180)}"
            }
            "Recent conversation:\n$formatted\n"
        } else ""

        val prompt = """
            Runner: ${userProfile.runnerName}, ${String.format(Locale.US, "%.1f", userProfile.weightKg)} kg, ${String.format(Locale.US, "%.0f", userProfile.heightCm)} cm, Age ${nutritionProfile.ageYears}.
            Goal: ${nutritionProfile.fitnessGoal.label} | Diet: ${nutritionProfile.dietPreference.label} | Intensity: ${coachPrefs.workoutIntensity.label} | Budget: Rs ${coachPrefs.monthlyFoodBudgetInr}/month.
            Allergies: ${nutritionProfile.allergies.joinToString(", ").ifBlank { "None" }}.
            $runContext
            Daily Nutrition: Consumed $consumedKcal / ${targets.totalTargetCalories} kcal ($remainingKcal kcal remaining), Protein ${String.format(Locale.US, "%.0f", consumedProteinG)}g / ${targets.proteinGrams}g (${String.format(Locale.US, "%.0f", remainingProtein)}g remaining).
            $historyBlock$langInstruction
            Runner now says: "$question"
        """.trimIndent()

        return runWithFallback { model ->
            val sb = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    sb.append(delta)
                    onPartial(sb.toString())
                }
            }
            sb.toString().trim()
        }
    }
}
