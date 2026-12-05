package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.model.BiologicalSex
import com.example.model.CoachPreferences
import com.example.model.DietBudget
import com.example.model.DietPreference
import com.example.model.FitnessGoal
import com.example.model.IntervalConfig
import com.example.model.NutritionProfile
import com.example.model.UserProfile
import com.example.model.VoiceActivationMode
import com.example.model.VoiceAssistantSettings
import com.example.model.VoiceLanguage
import com.example.model.WorkoutIntensity
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.userPrefsDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "ga_runner_user_prefs"
)

class UserPreferencesRepository(private val context: Context) {

    private object Keys {
        val RUNNER_NAME = stringPreferencesKey("runner_name")
        val WEIGHT_KG = doublePreferencesKey("weight_kg")
        val HEIGHT_CM = doublePreferencesKey("height_cm")
        val DAILY_GOAL_KM = doublePreferencesKey("daily_goal_km")
        val VOICE_ANNOUNCEMENTS = booleanPreferencesKey("voice_announcements_enabled")
        val VOICE_INTERVAL_METERS = intPreferencesKey("voice_interval_meters")
        val BATTERY_SAVER_GPS = booleanPreferencesKey("battery_saver_gps")

        // Hydration
        val DAILY_WATER_GOAL_ML = intPreferencesKey("daily_water_goal_ml")
        val HYDRATION_REMINDERS_ENABLED = booleanPreferencesKey("hydration_reminders_enabled")
        val HYDRATION_INTERVAL_MIN = intPreferencesKey("hydration_interval_min")

        // Emergency SOS
        val SOS_CONTACT_NAME = stringPreferencesKey("sos_contact_name")
        val SOS_CONTACT_PHONE = stringPreferencesKey("sos_contact_phone")
        val SOS_INCLUDE_LOCATION = booleanPreferencesKey("sos_include_location")

        // Interval Training
        val INTERVAL_ENABLED = booleanPreferencesKey("interval_enabled")
        val INTERVAL_RUN_SEC = intPreferencesKey("interval_run_sec")
        val INTERVAL_WALK_SEC = intPreferencesKey("interval_walk_sec")
        val INTERVAL_ROUNDS = intPreferencesKey("interval_rounds")

        // Nutrition & Diet Coach Profile
        val AGE_YEARS = intPreferencesKey("nutrition_age_years")
        val BIOLOGICAL_SEX = stringPreferencesKey("nutrition_sex")
        val FITNESS_GOAL = stringPreferencesKey("nutrition_fitness_goal")
        val DIET_PREFERENCE = stringPreferencesKey("nutrition_diet_preference")
        val DIET_BUDGET = stringPreferencesKey("nutrition_diet_budget")
        val ALLERGIES = stringSetPreferencesKey("nutrition_allergies")
        val DISLIKED_FOODS = stringPreferencesKey("nutrition_disliked_foods")
        val SLEEP_GOAL_HOURS = doublePreferencesKey("nutrition_sleep_goal_hours")

        // Personal Fitness Coach Preferences
        val MONTHLY_FOOD_BUDGET_INR = intPreferencesKey("coach_monthly_food_budget_inr")
        val WORKOUT_INTENSITY = stringPreferencesKey("coach_workout_intensity")
        val AI_ASSISTANCE_ENABLED = booleanPreferencesKey("coach_ai_assistance_enabled")

        // GA Voice Assistant Preferences
        val VOICE_LANGUAGE = stringPreferencesKey("voice_assistant_language")
        val VOICE_SPEECH_RATE = floatPreferencesKey("voice_assistant_speech_rate")
        val VOICE_PITCH = floatPreferencesKey("voice_assistant_pitch")
        val VOICE_VOLUME = floatPreferencesKey("voice_assistant_volume")
        val VOICE_MUTED = booleanPreferencesKey("voice_assistant_muted")
        val VOICE_BLUETOOTH_ROUTING = booleanPreferencesKey("voice_assistant_bt_routing")
        val VOICE_ACTIVATION_MODE = stringPreferencesKey("voice_assistant_activation_mode")
        val VOICE_PREFER_OFFLINE = booleanPreferencesKey("voice_assistant_prefer_offline")
        val VOICE_AI_CONVERSATION = booleanPreferencesKey("voice_assistant_ai_conversation")
        val VOICE_BACKGROUND_SCREEN_OFF = booleanPreferencesKey("voice_assistant_bg_screen_off")
        val COACH_AVATAR_PATH = stringPreferencesKey("coach_avatar_local_path")
    }

    val userProfileFlow: Flow<UserProfile> = context.userPrefsDataStore.data.map { prefs ->
        UserProfile(
            runnerName = prefs[Keys.RUNNER_NAME] ?: "Gaurav Agnihotri",
            weightKg = prefs[Keys.WEIGHT_KG] ?: 70.0,
            heightCm = prefs[Keys.HEIGHT_CM] ?: 175.0,
            dailyGoalKm = prefs[Keys.DAILY_GOAL_KM] ?: 5.0,
            voiceAnnouncementsEnabled = prefs[Keys.VOICE_ANNOUNCEMENTS] ?: true,
            voiceIntervalMeters = prefs[Keys.VOICE_INTERVAL_METERS] ?: 500,
            batterySaverGps = prefs[Keys.BATTERY_SAVER_GPS] ?: false,
            dailyWaterGoalMl = prefs[Keys.DAILY_WATER_GOAL_ML] ?: 2500,
            hydrationRemindersEnabled = prefs[Keys.HYDRATION_REMINDERS_ENABLED] ?: false,
            hydrationReminderIntervalMin = prefs[Keys.HYDRATION_INTERVAL_MIN] ?: 60,
            sosContactName = prefs[Keys.SOS_CONTACT_NAME] ?: "",
            sosContactPhone = prefs[Keys.SOS_CONTACT_PHONE] ?: "",
            sosIncludeLiveLocation = prefs[Keys.SOS_INCLUDE_LOCATION] ?: true,
            intervalConfig = IntervalConfig(
                enabled = prefs[Keys.INTERVAL_ENABLED] ?: false,
                runDurationSec = prefs[Keys.INTERVAL_RUN_SEC] ?: 120,
                walkDurationSec = prefs[Keys.INTERVAL_WALK_SEC] ?: 60,
                rounds = prefs[Keys.INTERVAL_ROUNDS] ?: 6
            ),
            coachAvatarPath = prefs[Keys.COACH_AVATAR_PATH] ?: ""
        )
    }

    val nutritionProfileFlow: Flow<NutritionProfile> = context.userPrefsDataStore.data.map { prefs ->
        NutritionProfile(
            ageYears = prefs[Keys.AGE_YEARS] ?: 26,
            sex = prefs[Keys.BIOLOGICAL_SEX]?.let { runCatching { BiologicalSex.valueOf(it) }.getOrNull() }
                ?: BiologicalSex.MALE,
            fitnessGoal = prefs[Keys.FITNESS_GOAL]?.let { runCatching { FitnessGoal.valueOf(it) }.getOrNull() }
                ?: FitnessGoal.MAINTENANCE,
            dietPreference = prefs[Keys.DIET_PREFERENCE]?.let { runCatching { DietPreference.valueOf(it) }.getOrNull() }
                ?: DietPreference.VEG,
            budget = prefs[Keys.DIET_BUDGET]?.let { runCatching { DietBudget.valueOf(it) }.getOrNull() }
                ?: DietBudget.BUDGET_FRIENDLY,
            allergies = prefs[Keys.ALLERGIES] ?: emptySet(),
            dislikedFoods = prefs[Keys.DISLIKED_FOODS] ?: "",
            sleepGoalHours = prefs[Keys.SLEEP_GOAL_HOURS] ?: 7.5
        )
    }

    val coachPreferencesFlow: Flow<CoachPreferences> = context.userPrefsDataStore.data.map { prefs ->
        CoachPreferences(
            monthlyFoodBudgetInr = prefs[Keys.MONTHLY_FOOD_BUDGET_INR] ?: 5500,
            workoutIntensity = prefs[Keys.WORKOUT_INTENSITY]?.let {
                runCatching { WorkoutIntensity.valueOf(it) }.getOrNull()
            } ?: WorkoutIntensity.MODERATE,
            aiAssistanceEnabled = prefs[Keys.AI_ASSISTANCE_ENABLED] ?: true
        )
    }

    val voiceSettingsFlow: Flow<VoiceAssistantSettings> = context.userPrefsDataStore.data.map { prefs ->
        VoiceAssistantSettings(
            language = prefs[Keys.VOICE_LANGUAGE]?.let {
                runCatching { VoiceLanguage.valueOf(it) }.getOrNull()
            } ?: VoiceLanguage.BILINGUAL,
            speechRate = (prefs[Keys.VOICE_SPEECH_RATE] ?: 1.02f).coerceIn(0.7f, 1.45f),
            pitch = (prefs[Keys.VOICE_PITCH] ?: 1.0f).coerceIn(0.75f, 1.35f),
            volume = (prefs[Keys.VOICE_VOLUME] ?: 1.0f).coerceIn(0.15f, 1.0f),
            isMuted = prefs[Keys.VOICE_MUTED] ?: false,
            bluetoothAudioRouting = prefs[Keys.VOICE_BLUETOOTH_ROUTING] ?: true,
            activationMode = prefs[Keys.VOICE_ACTIVATION_MODE]?.let {
                runCatching { VoiceActivationMode.valueOf(it) }.getOrNull()
            } ?: VoiceActivationMode.TAP_TO_TALK,
            preferOfflineRecognition = prefs[Keys.VOICE_PREFER_OFFLINE] ?: false,
            aiConversationEnabled = prefs[Keys.VOICE_AI_CONVERSATION] ?: true,
            backgroundScreenOffAnnouncements = prefs[Keys.VOICE_BACKGROUND_SCREEN_OFF] ?: true
        )
    }

    suspend fun updateVoiceAssistantSettings(settings: VoiceAssistantSettings) {
        context.userPrefsDataStore.edit { prefs ->
            prefs[Keys.VOICE_LANGUAGE] = settings.language.name
            prefs[Keys.VOICE_SPEECH_RATE] = settings.speechRate.coerceIn(0.7f, 1.45f)
            prefs[Keys.VOICE_PITCH] = settings.pitch.coerceIn(0.75f, 1.35f)
            prefs[Keys.VOICE_VOLUME] = settings.volume.coerceIn(0.15f, 1.0f)
            prefs[Keys.VOICE_MUTED] = settings.isMuted
            prefs[Keys.VOICE_BLUETOOTH_ROUTING] = settings.bluetoothAudioRouting
            prefs[Keys.VOICE_ACTIVATION_MODE] = settings.activationMode.name
            prefs[Keys.VOICE_PREFER_OFFLINE] = settings.preferOfflineRecognition
            prefs[Keys.VOICE_AI_CONVERSATION] = settings.aiConversationEnabled
            prefs[Keys.VOICE_BACKGROUND_SCREEN_OFF] = settings.backgroundScreenOffAnnouncements
        }
    }

    suspend fun updateCoachAvatarPath(path: String) {
        context.userPrefsDataStore.edit { prefs ->
            prefs[Keys.COACH_AVATAR_PATH] = path.trim()
        }
    }

    suspend fun updateVoiceMuted(muted: Boolean) {
        context.userPrefsDataStore.edit { prefs ->
            prefs[Keys.VOICE_MUTED] = muted
        }
    }

    suspend fun updateCoachPreferences(preferences: CoachPreferences) {
        context.userPrefsDataStore.edit { prefs ->
            prefs[Keys.MONTHLY_FOOD_BUDGET_INR] = preferences.monthlyFoodBudgetInr.coerceIn(2500, 30000)
            prefs[Keys.WORKOUT_INTENSITY] = preferences.workoutIntensity.name
            prefs[Keys.AI_ASSISTANCE_ENABLED] = preferences.aiAssistanceEnabled
        }
    }

    suspend fun updateBodyMetrics(weightKg: Double, heightCm: Double) {
        context.userPrefsDataStore.edit { prefs ->
            prefs[Keys.WEIGHT_KG] = weightKg.coerceIn(30.0, 220.0)
            prefs[Keys.HEIGHT_CM] = heightCm.coerceIn(110.0, 230.0)
        }
    }

    suspend fun updateWeightOnly(weightKg: Double) {
        context.userPrefsDataStore.edit { prefs ->
            prefs[Keys.WEIGHT_KG] = weightKg.coerceIn(30.0, 220.0)
        }
    }

    suspend fun updateNutritionProfile(profile: NutritionProfile) {
        context.userPrefsDataStore.edit { prefs ->
            prefs[Keys.AGE_YEARS] = profile.ageYears.coerceIn(16, 85)
            prefs[Keys.BIOLOGICAL_SEX] = profile.sex.name
            prefs[Keys.FITNESS_GOAL] = profile.fitnessGoal.name
            prefs[Keys.DIET_PREFERENCE] = profile.dietPreference.name
            prefs[Keys.DIET_BUDGET] = profile.budget.name
            prefs[Keys.ALLERGIES] = profile.allergies
            prefs[Keys.DISLIKED_FOODS] = profile.dislikedFoods.trim()
            prefs[Keys.SLEEP_GOAL_HOURS] = profile.sleepGoalHours.coerceIn(5.0, 11.0)
        }
    }

    suspend fun updateRunnerName(name: String) {
        val cleaned = name.trim().ifEmpty { "Gaurav Agnihotri" }
        context.userPrefsDataStore.edit { prefs ->
            prefs[Keys.RUNNER_NAME] = cleaned
        }
    }

    suspend fun updateDailyGoalKm(goalKm: Double) {
        context.userPrefsDataStore.edit { prefs ->
            prefs[Keys.DAILY_GOAL_KM] = goalKm.coerceIn(1.0, 50.0)
        }
    }

    suspend fun updateVoiceAnnouncements(enabled: Boolean) {
        context.userPrefsDataStore.edit { prefs ->
            prefs[Keys.VOICE_ANNOUNCEMENTS] = enabled
        }
    }

    suspend fun updateVoiceIntervalMeters(meters: Int) {
        context.userPrefsDataStore.edit { prefs ->
            prefs[Keys.VOICE_INTERVAL_METERS] = if (meters <= 500) 500 else 1000
        }
    }

    suspend fun updateBatterySaverGps(enabled: Boolean) {
        context.userPrefsDataStore.edit { prefs ->
            prefs[Keys.BATTERY_SAVER_GPS] = enabled
        }
    }

    suspend fun updateHydrationSettings(goalMl: Int, remindersEnabled: Boolean, intervalMin: Int) {
        context.userPrefsDataStore.edit { prefs ->
            prefs[Keys.DAILY_WATER_GOAL_ML] = goalMl.coerceIn(1000, 6000)
            prefs[Keys.HYDRATION_REMINDERS_ENABLED] = remindersEnabled
            prefs[Keys.HYDRATION_INTERVAL_MIN] = intervalMin.coerceIn(30, 240)
        }
    }

    suspend fun updateSosSettings(contactName: String, contactPhone: String, includeLiveLocation: Boolean) {
        context.userPrefsDataStore.edit { prefs ->
            prefs[Keys.SOS_CONTACT_NAME] = contactName.trim()
            prefs[Keys.SOS_CONTACT_PHONE] = contactPhone.trim()
            prefs[Keys.SOS_INCLUDE_LOCATION] = includeLiveLocation
        }
    }

    suspend fun updateIntervalConfig(config: IntervalConfig) {
        context.userPrefsDataStore.edit { prefs ->
            prefs[Keys.INTERVAL_ENABLED] = config.enabled
            prefs[Keys.INTERVAL_RUN_SEC] = config.runDurationSec.coerceIn(15, 1800)
            prefs[Keys.INTERVAL_WALK_SEC] = config.walkDurationSec.coerceIn(10, 900)
            prefs[Keys.INTERVAL_ROUNDS] = config.rounds.coerceIn(1, 30)
        }
    }
}
