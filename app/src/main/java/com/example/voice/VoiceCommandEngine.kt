package com.example.voice

import com.example.model.DietPreference
import com.example.model.FitnessGoal
import com.example.model.VoiceLanguage
import com.example.model.WorkoutIntensity
import java.util.Locale

sealed interface VoiceIntent {
    // Run Controls
    data object StartRun : VoiceIntent
    data object PauseRun : VoiceIntent
    data object ResumeRun : VoiceIntent
    data object StopAndSaveRun : VoiceIntent

    // Live & Daily Queries
    data object QueryDistance : VoiceIntent
    data object QueryPace : VoiceIntent
    data object QuerySpeed : VoiceIntent
    data object QueryCalories : VoiceIntent
    data object QueryDailyDiet : VoiceIntent
    data object QueryFullStatus : VoiceIntent

    // Voice-based Settings Customization
    data class SetDailyGoalKm(val km: Double) : VoiceIntent
    data class SetWeightKg(val weightKg: Double) : VoiceIntent
    data class SetDietPreference(val preference: DietPreference) : VoiceIntent
    data class SetFitnessGoal(val goal: FitnessGoal) : VoiceIntent
    data class SetWorkoutIntensity(val intensity: WorkoutIntensity) : VoiceIntent
    data class SetMonthlyBudget(val amountInr: Int) : VoiceIntent
    data class SetVoiceIntervalMeters(val meters: Int) : VoiceIntent
    data class SetLanguage(val language: VoiceLanguage) : VoiceIntent
    data class SetMute(val muted: Boolean) : VoiceIntent

    // Natural AI Conversation
    data class GeneralAiQuestion(val question: String) : VoiceIntent
}

data class ParsedVoiceCommand(
    val intent: VoiceIntent,
    val replyInHindi: Boolean,
    val wakeWordDetected: Boolean,
    val cleanedText: String
)

object VoiceCommandEngine {

    private val WAKE_PREFIXES = listOf(
        "hey ga runner",
        "ok ga runner",
        "hello ga runner",
        "ga runner",
        "hey ga",
        "ok ga",
        "hi ga",
        "hello ga",
        "hey ji a",
        "हे जीए रनर",
        "ओके जीए रनर",
        "जीए रनर",
        "हे जीए",
        "ओके जीए",
        "जीए असिस्टेंट"
    )

    private val NUMBER_REGEX = Regex("""(\d+(?:\.\d+)?)""")

    fun normalizeDigits(input: String): String {
        val sb = StringBuilder(input.length)
        for (ch in input) {
            if (ch in '\u0966'..'\u096F') {
                sb.append(('0'.code + (ch.code - '\u0966'.code)).toChar())
            } else {
                sb.append(ch)
            }
        }
        return sb.toString()
    }

    fun containsDevanagari(text: String): Boolean = text.any { it in '\u0900'..'\u097F' }

    fun shouldReplyInHindi(rawUtterance: String, preferredLanguage: VoiceLanguage): Boolean {
        return when (preferredLanguage) {
            VoiceLanguage.HINDI -> true
            VoiceLanguage.ENGLISH -> false
            VoiceLanguage.BILINGUAL -> {
                if (containsDevanagari(rawUtterance)) return true
                val lower = rawUtterance.lowercase(Locale.US)
                val hinglishMarkers = listOf(
                    "kitna", "kitni", "mera", "meri", "karo", "kar do", "batao",
                    "daud", "shuru", "ruko", "band karo", "wajan", "vajan",
                    "khana", "lakshya", "hindi mein", "hindi me"
                )
                hinglishMarkers.any { it in lower }
            }
        }
    }

    fun parse(
        rawUtterance: String,
        preferredLanguage: VoiceLanguage
    ): ParsedVoiceCommand {
        val normalized = normalizeDigits(rawUtterance).trim()
        val lower = normalized.lowercase(Locale.US)

        var wakeDetected = false
        var stripped = normalized
        for (prefix in WAKE_PREFIXES) {
            if (lower.startsWith(prefix)) {
                wakeDetected = true
                stripped = normalized.substring(prefix.length).trimStart(' ', ',', '.', ':', '-', '!', '?')
                break
            }
        }

        val replyInHindi = shouldReplyInHindi(normalized, preferredLanguage)
        val text = stripped.ifBlank { normalized }
        val q = text.lowercase(Locale.US)

        // 1. Mute / Unmute
        if (matchesAny(q, "unmute", "sound on", "voice on", "आवाज चालू", "आवाज़ चालू", "अनम्यूट", "awaz chalu")) {
            return ParsedVoiceCommand(VoiceIntent.SetMute(false), replyInHindi, wakeDetected, text)
        }
        if (matchesAny(q, "mute", "silent", "quiet", "stop talking", "आवाज बंद", "आवाज़ बंद", "म्यूट", "chup", "awaz band")) {
            return ParsedVoiceCommand(VoiceIntent.SetMute(true), replyInHindi, wakeDetected, text)
        }

        // 2. Language switch
        if (matchesAny(q, "speak in hindi", "switch to hindi", "hindi mode", "हिंदी में बोलो", "हिन्दी में बोलो", "hindi mein bolo", "hindi me bolo")) {
            return ParsedVoiceCommand(VoiceIntent.SetLanguage(VoiceLanguage.HINDI), true, wakeDetected, text)
        }
        if (matchesAny(q, "speak in english", "switch to english", "english mode", "अंग्रेजी में बोलो", "इंग्लिश में बोलो")) {
            return ParsedVoiceCommand(VoiceIntent.SetLanguage(VoiceLanguage.ENGLISH), false, wakeDetected, text)
        }

        // 3. Voice interval setting (500m vs 1km)
        if (matchesAny(q, "500 meter", "500 metre", "500m", "500 मीटर", "आधा किलोमीटर") &&
            matchesAny(q, "update", "interval", "every", "announce", "हर", "बताओ", "सेट", "set", "voice")
        ) {
            return ParsedVoiceCommand(VoiceIntent.SetVoiceIntervalMeters(500), replyInHindi, wakeDetected, text)
        }
        if (matchesAny(q, "1 km", "1 kilometer", "1 kilometre", "1000 meter", "1 किलोमीटर", "एक किलोमीटर") &&
            matchesAny(q, "update", "interval", "every", "announce", "हर", "बताओ", "सेट", "set", "voice")
        ) {
            return ParsedVoiceCommand(VoiceIntent.SetVoiceIntervalMeters(1000), replyInHindi, wakeDetected, text)
        }

        // 4. Settings Customization — Weight
        val number = extractNumber(q)
        if (number != null && matchesAny(q, "weight", "वजन", "वज़न", "wajan", "vajan", "kg", "किलो") &&
            matchesAny(q, "set", "update", "change", "my weight", "मेरा वजन", "कर दो", "सेट", "बदलो", "is ", "hai")
        ) {
            if (number in 30.0..220.0) {
                return ParsedVoiceCommand(VoiceIntent.SetWeightKg(number), replyInHindi, wakeDetected, text)
            }
        }

        // 5. Settings Customization — Daily Goal KM
        if (number != null && matchesAny(q, "goal", "target", "लक्ष्य", "टारगेट", "lakshya") &&
            matchesAny(q, "km", "kilometer", "kilometre", "किलोमीटर", "run", "daily", "दौड़", "सेट", "set", "कर दो")
        ) {
            if (number in 1.0..50.0) {
                return ParsedVoiceCommand(VoiceIntent.SetDailyGoalKm(number), replyInHindi, wakeDetected, text)
            }
        }

        // 6. Settings Customization — Monthly Budget INR
        if (number != null && matchesAny(q, "budget", "बजट", "rupees", "रुपये", "रुपए", "inr")) {
            val amount = number.toInt()
            if (amount in 2000..50000) {
                return ParsedVoiceCommand(VoiceIntent.SetMonthlyBudget(amount), replyInHindi, wakeDetected, text)
            }
        }

        // 7. Settings Customization — Diet Preference
        if (matchesAny(q, "set diet", "switch diet", "change diet", "diet to", "डाइट", "खानपान") ||
            matchesAny(q, "vegetarian mode", "non veg mode", "make me veg", "शाकाहारी कर", "मांसाहारी कर")
        ) {
            when {
                matchesAny(q, "non veg", "non-veg", "non vegetarian", "मांसाहारी", "नॉन वेज") ->
                    return ParsedVoiceCommand(VoiceIntent.SetDietPreference(DietPreference.NON_VEG), replyInHindi, wakeDetected, text)
                matchesAny(q, "eggetarian", "egg ", "अंडा", "एगिटेरियन") ->
                    return ParsedVoiceCommand(VoiceIntent.SetDietPreference(DietPreference.EGGETARIAN), replyInHindi, wakeDetected, text)
                matchesAny(q, "veg", "vegetarian", "शाकाहारी", "वेज") ->
                    return ParsedVoiceCommand(VoiceIntent.SetDietPreference(DietPreference.VEG), replyInHindi, wakeDetected, text)
            }
        }

        // 8. Settings Customization — Fitness Goal
        if (matchesAny(q, "set goal", "fitness goal", "switch goal", "change goal", "goal to", "मेरा लक्ष्य", "लक्ष्य सेट", "गोल्स", "करना है")) {
            when {
                matchesAny(q, "fat loss", "weight loss", "lose weight", "वजन कम", "फैट लॉस", "चर्बी कम") ->
                    return ParsedVoiceCommand(VoiceIntent.SetFitnessGoal(FitnessGoal.FAT_LOSS), replyInHindi, wakeDetected, text)
                matchesAny(q, "muscle", "bulk", "gain", "मसल", "बॉडी बना") ->
                    return ParsedVoiceCommand(VoiceIntent.SetFitnessGoal(FitnessGoal.LEAN_MUSCLE), replyInHindi, wakeDetected, text)
                matchesAny(q, "stamina", "endurance", "स्टैमिना", "सहनशक्ति") ->
                    return ParsedVoiceCommand(VoiceIntent.SetFitnessGoal(FitnessGoal.ENDURANCE_PERFORMANCE), replyInHindi, wakeDetected, text)
                matchesAny(q, "maintain", "maintenance", "फिट रहना", "मेंटेन") ->
                    return ParsedVoiceCommand(VoiceIntent.SetFitnessGoal(FitnessGoal.MAINTENANCE), replyInHindi, wakeDetected, text)
            }
        }

        // 9. Settings Customization — Workout Intensity
        if (matchesAny(q, "intensity", "workout level", "तीव्रता", "वर्कआउट") &&
            matchesAny(q, "set", "change", "switch", "करो", "कर दो", "सेट")
        ) {
            when {
                matchesAny(q, "light", "easy", "beginner", "हल्का", "आसान") ->
                    return ParsedVoiceCommand(VoiceIntent.SetWorkoutIntensity(WorkoutIntensity.LIGHT), replyInHindi, wakeDetected, text)
                matchesAny(q, "intense", "hard", "high", "तेज", "कठिन", "हाई") ->
                    return ParsedVoiceCommand(VoiceIntent.SetWorkoutIntensity(WorkoutIntensity.INTENSE), replyInHindi, wakeDetected, text)
                matchesAny(q, "moderate", "medium", "normal", "मध्यम", "सामान्य") ->
                    return ParsedVoiceCommand(VoiceIntent.SetWorkoutIntensity(WorkoutIntensity.MODERATE), replyInHindi, wakeDetected, text)
            }
        }

        // 10. Run Controls — Resume (check before Start so "resume run" doesn't trigger Start)
        if (matchesAny(
                q,
                "resume run", "resume running", "resume workout", "resume", "continue run", "continue running",
                "फिर से शुरू", "दोबारा शुरू", "जारी रखो", "रन जारी", "wapas shuru", "phir se shuru"
            )
        ) {
            return ParsedVoiceCommand(VoiceIntent.ResumeRun, replyInHindi, wakeDetected, text)
        }

        // 11. Run Controls — Pause
        if (matchesAny(
                q,
                "pause run", "pause running", "pause workout", "pause", "hold run",
                "रोको", "पॉज़", "पॉज", "दौड़ रोको", "रन रोको", "ruko", "pause karo"
            )
        ) {
            return ParsedVoiceCommand(VoiceIntent.PauseRun, replyInHindi, wakeDetected, text)
        }

        // 12. Run Controls — Stop & Save
        if (matchesAny(
                q,
                "stop run", "stop running", "finish run", "end run", "save run", "stop workout",
                "दौड़ बंद", "रन बंद", "रन खत्म", "दौड़ खत्म", "सेव करो", "band karo", "khatam karo"
            )
        ) {
            return ParsedVoiceCommand(VoiceIntent.StopAndSaveRun, replyInHindi, wakeDetected, text)
        }

        // 13. Run Controls — Start
        if (matchesAny(
                q,
                "start run", "start running", "begin run", "begin running", "start tracking", "let's run", "go for a run",
                "दौड़ शुरू", "रन शुरू", "रन स्टार्ट", "दौड़ना शुरू", "shuru karo", "daud shuru"
            )
        ) {
            return ParsedVoiceCommand(VoiceIntent.StartRun, replyInHindi, wakeDetected, text)
        }

        // 14. Live / Daily Status Queries (only when NOT asking an open-ended "how/why/suggest/recommend" AI question)
        val isOpenEndedAdviceQuestion = matchesAny(
            q,
            "suggest", "recommend", "recipe", "tips", "how to", "how can", "why ", "which food",
            "what should i eat", "meal plan", "exercise for", "stretch", "workout for", "knee pain",
            "क्या खाऊं", "क्या खाएं", "सुझाव", "कैसे बढ़ाएं", "कैसे कम", "एक्सरसाइज बताओ", "डाइट प्लान बनाओ"
        )

        if (!isOpenEndedAdviceQuestion) {
            if (matchesAny(q, "status", "summary", "report", "how am i doing", "मेरा स्टेटस", "रिपोर्ट बताओ", "स्टेटस")) {
                return ParsedVoiceCommand(VoiceIntent.QueryFullStatus, replyInHindi, wakeDetected, text)
            }
            if (matchesAny(q, "distance", "how far", "how many km", "दूरी", "कितना दौड़ा", "कितने किलोमीटर", "kitna dauda", "kitna chala")) {
                return ParsedVoiceCommand(VoiceIntent.QueryDistance, replyInHindi, wakeDetected, text)
            }
            if (matchesAny(q, "pace", "पेस", "रफ्तार प्रति किलोमीटर")) {
                return ParsedVoiceCommand(VoiceIntent.QueryPace, replyInHindi, wakeDetected, text)
            }
            if (matchesAny(q, "speed", "how fast", "स्पीड", "गति", "रफ्तार")) {
                return ParsedVoiceCommand(VoiceIntent.QuerySpeed, replyInHindi, wakeDetected, text)
            }
            if (matchesAny(q, "calorie", "calories", "kcal", "कैलोरी", "कितनी कैलोरी", "kitni calorie")) {
                return ParsedVoiceCommand(VoiceIntent.QueryCalories, replyInHindi, wakeDetected, text)
            }
            if (matchesAny(q, "daily diet", "my diet", "diet status", "protein left", "remaining protein", "nutrition", "आज की डाइट", "मेरी डाइट", "प्रोटीन कितना", "कितना खाना")) {
                return ParsedVoiceCommand(VoiceIntent.QueryDailyDiet, replyInHindi, wakeDetected, text)
            }
        }

        // 15. Natural AI Coach Conversation
        return ParsedVoiceCommand(
            intent = VoiceIntent.GeneralAiQuestion(text),
            replyInHindi = replyInHindi,
            wakeWordDetected = wakeDetected,
            cleanedText = text
        )
    }

    private fun extractNumber(text: String): Double? {
        return NUMBER_REGEX.find(text)?.groupValues?.getOrNull(1)?.toDoubleOrNull()
    }

    private fun matchesAny(text: String, vararg keywords: String): Boolean {
        return keywords.any { kw -> text.contains(kw) }
    }
}
