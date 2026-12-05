package com.example.viewmodel

import android.Manifest
import android.app.Application
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import androidx.core.content.ContextCompat
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.GaRunnerApplication
import com.example.ai.VoiceAssistantAiService
import com.example.model.BluetoothAudioStatus
import com.example.model.CoachPreferences
import com.example.model.DietPreference
import com.example.model.FitnessGoal
import com.example.model.FoodLogEntry
import com.example.model.NutritionCalculator
import com.example.model.NutritionProfile
import com.example.model.RunMetricsCalculator
import com.example.model.RunSession
import com.example.model.UserProfile
import com.example.model.VoiceActivationMode
import com.example.model.VoiceAssistantSettings
import com.example.model.VoiceChatMessage
import com.example.model.VoiceLanguage
import com.example.model.VoiceMessageSource
import com.example.model.WorkoutIntensity
import com.example.tracking.LiveRunState
import com.example.tracking.RunTrackingService
import com.example.tracking.TrackingStateHolder
import com.example.tracking.TrackingStatus
import com.example.tracking.VoiceCoach
import com.example.voice.VoiceCommandEngine
import com.example.voice.VoiceIntent
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.Locale
import kotlin.math.roundToInt

data class VoiceAssistantUiState(
    val isSheetOpen: Boolean = false,
    val isListening: Boolean = false,
    val isSpeaking: Boolean = false,
    val isAiThinking: Boolean = false,
    val partialTranscript: String = "",
    val micLevel: Float = 0f,
    val isSpeechRecognizerAvailable: Boolean = true,
    val hasMicPermission: Boolean = false,
    val hasForegroundLocation: Boolean = false,
    val hasBackgroundLocation: Boolean = false,
    val bluetoothStatus: BluetoothAudioStatus = BluetoothAudioStatus(),
    val settings: VoiceAssistantSettings = VoiceAssistantSettings(),
    val voiceIntervalMeters: Int = 500,
    val liveRunStatus: TrackingStatus = TrackingStatus.IDLE,
    val coachAvatarPath: String = "",
    val isHindiTtsInstalled: Boolean = true,
    val inlineRecognizerUnavailable: Boolean = false,
    val statusHint: String = "Tap mic or say a command in English or हिन्दी",
    val messages: List<VoiceChatMessage> = emptyList()
)

class VoiceAssistantViewModel(application: Application) : AndroidViewModel(application) {

    private val app = application as GaRunnerApplication
    private val prefsRepo = app.userPreferencesRepository
    private val runRepo = app.runRepository
    private val nutritionRepo = app.nutritionRepository
    private val aiService = VoiceAssistantAiService()
    private val mainHandler = Handler(Looper.getMainLooper())

    private val voiceCoach = VoiceCoach(application, respectScreenOffSetting = false)
    private var speechRecognizer: SpeechRecognizer? = null
    private var autoRestartJob: Job? = null
    private var activeAiJob: Job? = null
    private var retriedWithoutOffline: Boolean = false

    private var latestProfile: UserProfile = UserProfile()
    private var latestNutritionProfile: NutritionProfile = NutritionProfile()
    private var latestCoachPrefs: CoachPreferences = CoachPreferences()
    private var latestRuns: List<RunSession> = emptyList()
    private var latestFoodLogs: List<FoodLogEntry> = emptyList()
    private var latestLiveRun: LiveRunState = LiveRunState()

    private val _uiState = MutableStateFlow(
        VoiceAssistantUiState(
            isSpeechRecognizerAvailable = SpeechRecognizer.isRecognitionAvailable(application),
            inlineRecognizerUnavailable = !SpeechRecognizer.isRecognitionAvailable(application),
            messages = listOf(
                VoiceChatMessage(
                    isUser = false,
                    text = "Hi! I am GA Voice Assistant. Say \"Start run\", \"What's my pace?\", \"मेरा वजन 72 किलो सेट करो\", or ask any diet & workout question.",
                    source = VoiceMessageSource.SYSTEM
                )
            )
        )
    )
    val uiState: StateFlow<VoiceAssistantUiState> = _uiState.asStateFlow()

    private val _snackbarMessage = MutableStateFlow<String?>(null)
    val snackbarMessage: StateFlow<String?> = _snackbarMessage.asStateFlow()

    init {
        voiceCoach.onSpeechStarted = {
            _uiState.update { it.copy(isSpeaking = true) }
            mainHandler.post { stopListeningInternal(keepAutoRestart = true) }
        }
        voiceCoach.onSpeechFinished = {
            _uiState.update { it.copy(isSpeaking = false) }
            scheduleHandsFreeRestartIfNeeded(delayMs = 650L)
        }
        voiceCoach.onAudioDeviceChanged = { btStatus ->
            _uiState.update { it.copy(bluetoothStatus = btStatus) }
        }
        voiceCoach.onTtsReadyChanged = { _, hindiAvailable ->
            _uiState.update { it.copy(isHindiTtsInstalled = hindiAvailable) }
        }

        refreshPermissionsAndAudio()

        viewModelScope.launch {
            prefsRepo.voiceSettingsFlow.collect { voiceSettings ->
                voiceCoach.applySettings(voiceSettings)
                _uiState.update {
                    it.copy(
                        settings = voiceSettings,
                        bluetoothStatus = voiceCoach.detectBluetoothAudioStatus()
                    )
                }
            }
        }

        viewModelScope.launch {
            combine(
                prefsRepo.userProfileFlow,
                prefsRepo.nutritionProfileFlow,
                prefsRepo.coachPreferencesFlow,
                TrackingStateHolder.state
            ) { profile, nutrition, coach, liveRun ->
                latestProfile = profile
                latestNutritionProfile = nutrition
                latestCoachPrefs = coach
                latestLiveRun = liveRun
                profile
            }.collect { profile ->
                _uiState.update {
                    it.copy(
                        voiceIntervalMeters = profile.voiceIntervalMeters,
                        coachAvatarPath = profile.coachAvatarPath,
                        liveRunStatus = latestLiveRun.status,
                        bluetoothStatus = voiceCoach.detectBluetoothAudioStatus()
                    )
                }
            }
        }

        viewModelScope.launch {
            runRepo.allRuns.collect { runs -> latestRuns = runs }
        }
        viewModelScope.launch {
            nutritionRepo.allFoodLogs.collect { logs -> latestFoodLogs = logs }
        }
    }

    fun clearSnackbar() {
        _snackbarMessage.value = null
    }

    fun refreshPermissionsAndAudio() {
        val hasMic = ContextCompat.checkSelfPermission(
            app, Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED
        val hasFine = ContextCompat.checkSelfPermission(
            app, Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        val hasCoarse = ContextCompat.checkSelfPermission(
            app, Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        val hasBg = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            ContextCompat.checkSelfPermission(
                app, Manifest.permission.ACCESS_BACKGROUND_LOCATION
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            hasFine || hasCoarse
        }

        _uiState.update {
            it.copy(
                hasMicPermission = hasMic,
                hasForegroundLocation = hasFine || hasCoarse,
                hasBackgroundLocation = hasBg,
                bluetoothStatus = voiceCoach.detectBluetoothAudioStatus(),
                isSpeechRecognizerAvailable = SpeechRecognizer.isRecognitionAvailable(app)
            )
        }
    }

    fun openAssistantSheet() {
        refreshPermissionsAndAudio()
        _uiState.update { it.copy(isSheetOpen = true) }
        val state = _uiState.value
        if (state.hasMicPermission &&
            state.settings.activationMode != VoiceActivationMode.TAP_TO_TALK &&
            !state.isListening &&
            !state.isSpeaking
        ) {
            startListening()
        }
    }

    fun closeAssistantSheet() {
        autoRestartJob?.cancel()
        mainHandler.post { stopListeningInternal(keepAutoRestart = false) }
        _uiState.update { it.copy(isSheetOpen = false, isListening = false, partialTranscript = "", micLevel = 0f) }
    }

    fun toggleListening() {
        if (_uiState.value.isListening) {
            stopListening()
        } else {
            startListening()
        }
    }

    fun startListening(forceOnlineRetry: Boolean = false) {
        refreshPermissionsAndAudio()
        val state = _uiState.value
        if (!state.hasMicPermission) {
            _snackbarMessage.value = "Microphone permission is required for voice commands."
            return
        }
        if (!state.isSpeechRecognizerAvailable) {
            _uiState.update {
                it.copy(
                    inlineRecognizerUnavailable = true,
                    statusHint = "Tap System Mic button or type a Hindi/English command below"
                )
            }
            return
        }

        if (!forceOnlineRetry) {
            retriedWithoutOffline = false
        }

        autoRestartJob?.cancel()
        voiceCoach.stopSpeaking()
        _uiState.update { it.copy(isSpeaking = false) }

        mainHandler.post {
            runCatching {
                ensureRecognizerOnMainThread()
                val recognizer = speechRecognizer ?: return@post
                val langTag = _uiState.value.settings.language.recognitionTag
                val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                    putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                    putExtra(RecognizerIntent.EXTRA_LANGUAGE, langTag)
                    putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, langTag)
                    putExtra(RecognizerIntent.EXTRA_ONLY_RETURN_LANGUAGE_PREFERENCE, false)
                    putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
                    putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 3)
                    putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_COMPLETE_SILENCE_LENGTH_MILLIS, 2000L)
                    putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_POSSIBLY_COMPLETE_SILENCE_LENGTH_MILLIS, 1600L)
                    if (_uiState.value.settings.preferOfflineRecognition && !forceOnlineRetry) {
                        putExtra(RecognizerIntent.EXTRA_PREFER_OFFLINE, true)
                    }
                }
                _uiState.update {
                    it.copy(
                        isListening = true,
                        partialTranscript = "",
                        inlineRecognizerUnavailable = false,
                        statusHint = when (it.settings.activationMode) {
                            VoiceActivationMode.WAKE_WORD_HEY_GA -> "Listening for \"Hey GA\" or \"जीए रनर\"..."
                            else -> if (it.settings.language == VoiceLanguage.HINDI) {
                                "सुन रहा हूँ... बोलिए"
                            } else {
                                "Listening... speak in English or हिन्दी"
                            }
                        }
                    )
                }
                recognizer.startListening(intent)
            }.onFailure { err ->
                destroyRecognizerOnMainThread()
                _uiState.update {
                    it.copy(
                        isListening = false,
                        micLevel = 0f,
                        inlineRecognizerUnavailable = true,
                        statusHint = "Tap System Voice Mic or type below (${err.localizedMessage ?: "Mic busy"})"
                    )
                }
            }
        }
    }

    fun onSystemSpeechResult(spokenText: String) {
        val cleaned = spokenText.trim()
        if (cleaned.isNotBlank()) {
            handleUtterance(cleaned, fromVoiceInput = true)
        }
    }

    fun stopListening() {
        autoRestartJob?.cancel()
        mainHandler.post { stopListeningInternal(keepAutoRestart = false) }
    }

    private fun stopListeningInternal(keepAutoRestart: Boolean) {
        if (!keepAutoRestart) {
            autoRestartJob?.cancel()
        }
        runCatching { speechRecognizer?.stopListening() }
        runCatching { speechRecognizer?.cancel() }
        _uiState.update {
            it.copy(
                isListening = false,
                micLevel = 0f,
                statusHint = if (it.settings.isMuted) "Voice muted • Tap mic to speak" else "Tap mic or choose a quick command"
            )
        }
    }

    private fun ensureRecognizerOnMainThread() {
        if (speechRecognizer != null) return
        val recognizer = SpeechRecognizer.createSpeechRecognizer(app)
        recognizer.setRecognitionListener(object : RecognitionListener {
            override fun onReadyForSpeech(params: Bundle?) {
                _uiState.update { it.copy(isListening = true) }
            }

            override fun onBeginningOfSpeech() = Unit

            override fun onRmsChanged(rmsdB: Float) {
                val normalized = ((rmsdB + 2f) / 12f).coerceIn(0f, 1f)
                _uiState.update { it.copy(micLevel = normalized) }
            }

            override fun onBufferReceived(buffer: ByteArray?) = Unit

            override fun onEndOfSpeech() {
                _uiState.update { it.copy(micLevel = 0f) }
            }

            override fun onError(error: Int) {
                // If offline-preferred speech pack is missing, retry once seamlessly without EXTRA_PREFER_OFFLINE
                if (_uiState.value.settings.preferOfflineRecognition &&
                    !retriedWithoutOffline &&
                    (error == SpeechRecognizer.ERROR_NETWORK ||
                        error == SpeechRecognizer.ERROR_LANGUAGE_UNAVAILABLE ||
                        error == SpeechRecognizer.ERROR_LANGUAGE_NOT_SUPPORTED)
                ) {
                    retriedWithoutOffline = true
                    destroyRecognizerOnMainThread()
                    startListening(forceOnlineRetry = true)
                    return
                }

                val hardBindingError = error == SpeechRecognizer.ERROR_CLIENT ||
                    error == SpeechRecognizer.ERROR_AUDIO ||
                    error == SpeechRecognizer.ERROR_SERVER
                if (error == SpeechRecognizer.ERROR_RECOGNIZER_BUSY || hardBindingError) {
                    destroyRecognizerOnMainThread()
                }

                val errorText = when (error) {
                    SpeechRecognizer.ERROR_NO_MATCH -> "Didn't catch that — tap mic and speak clearly"
                    SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> "No speech heard — tap mic to speak"
                    SpeechRecognizer.ERROR_AUDIO -> "Inline mic busy — try System Voice Mic button"
                    SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> "Microphone permission required"
                    SpeechRecognizer.ERROR_NETWORK,
                    SpeechRecognizer.ERROR_NETWORK_TIMEOUT -> "Network error — offline voice & text commands still work"
                    SpeechRecognizer.ERROR_RECOGNIZER_BUSY -> "Resetting speech recognizer — tap mic again"
                    else -> "Tap mic or use System Voice Mic button"
                }
                _uiState.update {
                    it.copy(
                        isListening = false,
                        micLevel = 0f,
                        partialTranscript = "",
                        inlineRecognizerUnavailable = hardBindingError || it.inlineRecognizerUnavailable,
                        statusHint = errorText
                    )
                }
                if (error == SpeechRecognizer.ERROR_NO_MATCH || error == SpeechRecognizer.ERROR_SPEECH_TIMEOUT) {
                    scheduleHandsFreeRestartIfNeeded(delayMs = 900L)
                }
            }

            override fun onResults(results: Bundle?) {
                val matches = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION).orEmpty()
                val best = matches.firstOrNull()?.trim().orEmpty()
                _uiState.update {
                    it.copy(
                        isListening = false,
                        micLevel = 0f,
                        partialTranscript = ""
                    )
                }
                if (best.isNotBlank()) {
                    handleUtterance(best, fromVoiceInput = true)
                } else {
                    scheduleHandsFreeRestartIfNeeded(delayMs = 700L)
                }
            }

            override fun onPartialResults(partialResults: Bundle?) {
                val partial = partialResults
                    ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                    ?.firstOrNull()
                    ?.trim()
                    .orEmpty()
                if (partial.isNotBlank()) {
                    _uiState.update { it.copy(partialTranscript = partial) }
                }
            }

            override fun onEvent(eventType: Int, params: Bundle?) = Unit
        })
        speechRecognizer = recognizer
    }

    private fun destroyRecognizerOnMainThread() {
        runCatching { speechRecognizer?.destroy() }
        speechRecognizer = null
    }

    private fun scheduleHandsFreeRestartIfNeeded(delayMs: Long) {
        val state = _uiState.value
        val handsFree = state.settings.activationMode != VoiceActivationMode.TAP_TO_TALK
        if (!handsFree || !state.isSheetOpen || !state.hasMicPermission || state.isAiThinking || state.isSpeaking) {
            return
        }
        autoRestartJob?.cancel()
        autoRestartJob = viewModelScope.launch {
            delay(delayMs)
            val current = _uiState.value
            if (current.isSheetOpen &&
                !current.isListening &&
                !current.isSpeaking &&
                !current.isAiThinking &&
                current.settings.activationMode != VoiceActivationMode.TAP_TO_TALK
            ) {
                startListening()
            }
        }
    }

    fun submitTextCommand(input: String) {
        val trimmed = input.trim()
        if (trimmed.isBlank()) return
        handleUtterance(trimmed, fromVoiceInput = false)
    }

    fun toggleMute() {
        viewModelScope.launch {
            val nextMuted = !_uiState.value.settings.isMuted
            prefsRepo.updateVoiceMuted(nextMuted)
            if (nextMuted) {
                voiceCoach.stopSpeaking()
            }
            _snackbarMessage.value = if (nextMuted) "GA Voice Assistant muted" else "GA Voice Assistant unmuted"
        }
    }

    fun cycleLanguage() {
        viewModelScope.launch {
            val cur = _uiState.value.settings
            val next = when (cur.language) {
                VoiceLanguage.BILINGUAL -> VoiceLanguage.ENGLISH
                VoiceLanguage.ENGLISH -> VoiceLanguage.HINDI
                VoiceLanguage.HINDI -> VoiceLanguage.BILINGUAL
            }
            prefsRepo.updateVoiceAssistantSettings(cur.copy(language = next))
        }
    }

    fun updateSettings(newSettings: VoiceAssistantSettings, voiceIntervalMeters: Int) {
        viewModelScope.launch {
            prefsRepo.updateVoiceAssistantSettings(newSettings)
            prefsRepo.updateVoiceIntervalMeters(voiceIntervalMeters)
            _snackbarMessage.value = "Voice assistant settings saved"
        }
    }

    fun speakTestVoice() {
        voiceCoach.speakSampleTest(_uiState.value.voiceIntervalMeters)
    }

    fun clearConversation() {
        _uiState.update {
            it.copy(
                messages = listOf(
                    VoiceChatMessage(
                        isUser = false,
                        text = if (it.settings.language == VoiceLanguage.HINDI) {
                            "चैट साफ़ हो गई है। अब बोलिए या नीचे से कमांड चुनें।"
                        } else {
                            "Conversation cleared. Tap the mic or try a Hindi/English command."
                        },
                        source = VoiceMessageSource.SYSTEM
                    )
                )
            )
        }
    }

    private fun handleUtterance(rawText: String, fromVoiceInput: Boolean) {
        val currentSettings = _uiState.value.settings
        val parsed = VoiceCommandEngine.parse(rawText, currentSettings.language)

        // If Wake-Word mode is selected and input came from continuous voice, require "Hey GA" / "GA Runner"
        if (fromVoiceInput &&
            currentSettings.activationMode == VoiceActivationMode.WAKE_WORD_HEY_GA &&
            !parsed.wakeWordDetected
        ) {
            _uiState.update {
                it.copy(statusHint = "Say \"Hey GA\" before your command (heard: \"$rawText\")")
            }
            scheduleHandsFreeRestartIfNeeded(delayMs = 600L)
            return
        }

        appendMessage(VoiceChatMessage(isUser = true, text = rawText, source = VoiceMessageSource.USER))
        val hi = parsed.replyInHindi

        viewModelScope.launch {
            when (val intent = parsed.intent) {
                VoiceIntent.StartRun -> executeStartRun(hi)
                VoiceIntent.PauseRun -> executePauseRun(hi)
                VoiceIntent.ResumeRun -> executeResumeRun(hi)
                VoiceIntent.StopAndSaveRun -> executeStopRun(hi)
                VoiceIntent.QueryDistance -> respondOfflineTelemetry(buildDistanceReply(hi), hi)
                VoiceIntent.QueryPace -> respondOfflineTelemetry(buildPaceReply(hi), hi)
                VoiceIntent.QuerySpeed -> respondOfflineTelemetry(buildSpeedReply(hi), hi)
                VoiceIntent.QueryCalories -> respondOfflineTelemetry(buildCaloriesReply(hi), hi)
                VoiceIntent.QueryDailyDiet -> respondOfflineTelemetry(buildDailyDietReply(hi), hi)
                VoiceIntent.QueryFullStatus -> respondOfflineTelemetry(buildFullStatusReply(hi), hi)
                is VoiceIntent.SetDailyGoalKm -> {
                    prefsRepo.updateDailyGoalKm(intent.km)
                    val kmStr = String.format(Locale.US, "%.1f", intent.km)
                    val reply = if (hi) {
                        "आपका दैनिक दौड़ लक्ष्य $kmStr किलोमीटर सेट कर दिया गया है।"
                    } else {
                        "Daily running goal updated to $kmStr kilometers."
                    }
                    respondSettingsUpdated(reply, hi)
                }
                is VoiceIntent.SetWeightKg -> {
                    prefsRepo.updateWeightOnly(intent.weightKg)
                    nutritionRepo.logBodyWeight(intent.weightKg)
                    val wStr = String.format(Locale.US, "%.1f", intent.weightKg)
                    val reply = if (hi) {
                        "आपका वजन $wStr किलोग्राम अपडेट और लॉग कर दिया गया है।"
                    } else {
                        "Body weight updated and logged as $wStr kilograms. Calorie and nutrition targets adjusted."
                    }
                    respondSettingsUpdated(reply, hi)
                }
                is VoiceIntent.SetDietPreference -> {
                    prefsRepo.updateNutritionProfile(latestNutritionProfile.copy(dietPreference = intent.preference))
                    val reply = if (hi) {
                        val labelHi = when (intent.preference) {
                            DietPreference.VEG -> "शाकाहारी"
                            DietPreference.EGGETARIAN -> "एगिटेरियन"
                            DietPreference.NON_VEG -> "मांसाहारी"
                        }
                        "आपकी डाइट प्राथमिकता $labelHi सेट कर दी गई है।"
                    } else {
                        "Diet preference switched to ${intent.preference.label}."
                    }
                    respondSettingsUpdated(reply, hi)
                }
                is VoiceIntent.SetFitnessGoal -> {
                    prefsRepo.updateNutritionProfile(latestNutritionProfile.copy(fitnessGoal = intent.goal))
                    val reply = if (hi) {
                        "आपका फिटनेस लक्ष्य ${intent.goal.shortLabel} सेट कर दिया गया है।"
                    } else {
                        "Fitness goal updated to ${intent.goal.label}."
                    }
                    respondSettingsUpdated(reply, hi)
                }
                is VoiceIntent.SetWorkoutIntensity -> {
                    prefsRepo.updateCoachPreferences(latestCoachPrefs.copy(workoutIntensity = intent.intensity))
                    val reply = if (hi) {
                        "वर्कआउट इंटेंसिटी ${intent.intensity.label} सेट कर दी गई है।"
                    } else {
                        "Workout intensity set to ${intent.intensity.label}."
                    }
                    respondSettingsUpdated(reply, hi)
                }
                is VoiceIntent.SetMonthlyBudget -> {
                    prefsRepo.updateCoachPreferences(latestCoachPrefs.copy(monthlyFoodBudgetInr = intent.amountInr))
                    val reply = if (hi) {
                        "मासिक डाइट बजट ₹${intent.amountInr} सेट कर दिया गया है।"
                    } else {
                        "Monthly food budget updated to rupees ${intent.amountInr}."
                    }
                    respondSettingsUpdated(reply, hi)
                }
                is VoiceIntent.SetVoiceIntervalMeters -> {
                    prefsRepo.updateVoiceIntervalMeters(intent.meters)
                    val reply = if (hi) {
                        if (intent.meters <= 500) "अब हर 500 मीटर पर वॉयस अपडेट मिलेगा।" else "अब हर 1 किलोमीटर पर वॉयस अपडेट मिलेगा।"
                    } else {
                        if (intent.meters <= 500) "Running voice updates set to every 500 meters." else "Running voice updates set to every 1 kilometer."
                    }
                    respondSettingsUpdated(reply, hi)
                }
                is VoiceIntent.SetLanguage -> {
                    prefsRepo.updateVoiceAssistantSettings(currentSettings.copy(language = intent.language))
                    val reply = if (intent.language == VoiceLanguage.HINDI) {
                        "वॉयस असिस्टेंट भाषा हिन्दी सेट हो गई है।"
                    } else {
                        "Voice assistant language switched to English."
                    }
                    respondSettingsUpdated(reply, intent.language == VoiceLanguage.HINDI)
                }
                is VoiceIntent.SetMute -> {
                    prefsRepo.updateVoiceMuted(intent.muted)
                    val reply = if (intent.muted) {
                        if (hi) "वॉयस असिस्टेंट म्यूट कर दिया गया है।" else "Voice assistant muted."
                    } else {
                        if (hi) "वॉयस असिस्टेंट अनम्यूट हो गया है।" else "Voice assistant unmuted and ready."
                    }
                    appendMessage(VoiceChatMessage(isUser = false, text = reply, source = VoiceMessageSource.SETTINGS_UPDATED))
                    if (!intent.muted) {
                        voiceCoach.speak(reply, if (hi) VoiceLanguage.HINDI else VoiceLanguage.ENGLISH)
                    }
                }
                is VoiceIntent.GeneralAiQuestion -> {
                    executeNaturalAiConversation(intent.question, hi)
                }
            }
        }
    }

    private fun executeStartRun(hi: Boolean) {
        refreshPermissionsAndAudio()
        if (!_uiState.value.hasForegroundLocation) {
            val reply = if (hi) {
                "दौड़ शुरू करने के लिए पहले ट्रैक स्क्रीन पर GPS लोकेशन अनुमति दें।"
            } else {
                "Please enable GPS location permission on the Track screen before starting a run."
            }
            respondOfflineCommand(reply, hi)
            return
        }
        val status = TrackingStateHolder.state.value.status
        when (status) {
            TrackingStatus.RUNNING -> {
                val reply = if (hi) "आपकी दौड़ पहले से ही चल रही है।" else "Your run is already active."
                respondOfflineCommand(reply, hi)
            }
            TrackingStatus.PAUSED -> {
                RunTrackingService.sendCommand(app, RunTrackingService.ACTION_RESUME)
                val reply = if (hi) "पॉज़ की गई दौड़ फिर से शुरू कर दी गई है।" else "Resumed your paused run."
                appendMessage(VoiceChatMessage(isUser = false, text = reply, source = VoiceMessageSource.OFFLINE_COMMAND))
            }
            TrackingStatus.IDLE -> {
                RunTrackingService.sendCommand(app, RunTrackingService.ACTION_START)
                val reply = if (hi) "GPS दौड़ ट्रैकिंग शुरू कर दी गई है। शानदार दौड़!" else "GPS run tracking started. Have a strong run!"
                appendMessage(VoiceChatMessage(isUser = false, text = reply, source = VoiceMessageSource.OFFLINE_COMMAND))
                // RunTrackingService VoiceCoach announces start automatically if enabled; if announcements disabled, speak here
                if (!latestProfile.voiceAnnouncementsEnabled) {
                    voiceCoach.speak(reply, if (hi) VoiceLanguage.HINDI else VoiceLanguage.ENGLISH)
                }
            }
        }
    }

    private fun executePauseRun(hi: Boolean) {
        if (TrackingStateHolder.state.value.status != TrackingStatus.RUNNING) {
            val reply = if (hi) "अभी कोई सक्रिय दौड़ नहीं चल रही है।" else "No active run is currently running."
            respondOfflineCommand(reply, hi)
            return
        }
        RunTrackingService.sendCommand(app, RunTrackingService.ACTION_PAUSE)
        val reply = if (hi) "दौड़ पॉज़ कर दी गई है।" else "Run paused."
        appendMessage(VoiceChatMessage(isUser = false, text = reply, source = VoiceMessageSource.OFFLINE_COMMAND))
        if (!latestProfile.voiceAnnouncementsEnabled) {
            voiceCoach.speak(reply, if (hi) VoiceLanguage.HINDI else VoiceLanguage.ENGLISH)
        }
    }

    private fun executeResumeRun(hi: Boolean) {
        if (TrackingStateHolder.state.value.status != TrackingStatus.PAUSED) {
            val reply = if (hi) "कोई पॉज़ की हुई दौड़ नहीं मिली।" else "There is no paused run to resume."
            respondOfflineCommand(reply, hi)
            return
        }
        RunTrackingService.sendCommand(app, RunTrackingService.ACTION_RESUME)
        val reply = if (hi) "दौड़ फिर से शुरू हो गई है।" else "Run resumed."
        appendMessage(VoiceChatMessage(isUser = false, text = reply, source = VoiceMessageSource.OFFLINE_COMMAND))
        if (!latestProfile.voiceAnnouncementsEnabled) {
            voiceCoach.speak(reply, if (hi) VoiceLanguage.HINDI else VoiceLanguage.ENGLISH)
        }
    }

    private fun executeStopRun(hi: Boolean) {
        val status = TrackingStateHolder.state.value.status
        if (status == TrackingStatus.IDLE) {
            val reply = if (hi) "अभी कोई दौड़ चालू नहीं है।" else "There is no active run to stop."
            respondOfflineCommand(reply, hi)
            return
        }
        val distStr = String.format(Locale.US, "%.2f", TrackingStateHolder.state.value.distanceKm)
        RunTrackingService.sendCommand(app, RunTrackingService.ACTION_STOP_AND_SAVE)
        val reply = if (hi) {
            "दौड़ बंद करके सेव कर दी गई है। कुल दूरी $distStr किलोमीटर।"
        } else {
            "Run stopped and saved to history. Total distance $distStr kilometers."
        }
        appendMessage(VoiceChatMessage(isUser = false, text = reply, source = VoiceMessageSource.OFFLINE_COMMAND))
        if (!latestProfile.voiceAnnouncementsEnabled) {
            voiceCoach.speak(reply, if (hi) VoiceLanguage.HINDI else VoiceLanguage.ENGLISH)
        }
    }

    private fun todayRunsSummary(): Pair<Double, Double> {
        val todayKey = RunMetricsCalculator.dateKeyFor(System.currentTimeMillis())
        val todayRuns = latestRuns.filter { RunMetricsCalculator.dateKeyFor(it.startTimeMillis) == todayKey }
        val km = todayRuns.sumOf { it.distanceKm } + if (latestLiveRun.isActiveSession) latestLiveRun.distanceKm else 0.0
        val kcal = todayRuns.sumOf { it.caloriesBurned } + if (latestLiveRun.isActiveSession) latestLiveRun.caloriesBurned else 0.0
        return km to kcal
    }

    private fun buildDistanceReply(hi: Boolean): String {
        val live = latestLiveRun
        if (live.isActiveSession) {
            val d = String.format(Locale.US, "%.2f", live.distanceKm)
            val goal = String.format(Locale.US, "%.1f", latestProfile.dailyGoalKm)
            return if (hi) {
                "आपकी वर्तमान दौड़ की दूरी $d किलोमीटर है। आज का दैनिक लक्ष्य $goal किलोमीटर है।"
            } else {
                "Your live run distance is $d kilometers. Your daily target is $goal kilometers."
            }
        }
        val (todayKm, _) = todayRunsSummary()
        val d = String.format(Locale.US, "%.2f", todayKm)
        val rem = (latestProfile.dailyGoalKm - todayKm).coerceAtLeast(0.0)
        val remStr = String.format(Locale.US, "%.2f", rem)
        return if (hi) {
            "आज आपने कुल $d किलोमीटर दौड़ पूरी की है। दैनिक लक्ष्य के लिए $remStr किलोमीटर बाकी हैं।"
        } else {
            "Today you have covered $d kilometers. You have $remStr kilometers left for your daily goal."
        }
    }

    private fun buildPaceReply(hi: Boolean): String {
        val live = latestLiveRun
        if (live.isActiveSession) {
            val curPace = if (live.currentPaceSecPerKm > 0.0) live.currentPaceSecPerKm else live.avgPaceSecPerKm
            val avgPace = live.avgPaceSecPerKm
            return if (hi) {
                "आपका वर्तमान पेस ${RunMetricsCalculator.formatPace(curPace)} मिनट प्रति किलोमीटर और औसत पेस ${RunMetricsCalculator.formatPace(avgPace)} है।"
            } else {
                "Your live pace is ${RunMetricsCalculator.formatSpokenPace(curPace)} and average pace is ${RunMetricsCalculator.formatSpokenPace(avgPace)}."
            }
        }
        val lastRun = latestRuns.firstOrNull()
        return if (lastRun != null) {
            if (hi) {
                "आपकी पिछली दौड़ का औसत पेस ${RunMetricsCalculator.formatPace(lastRun.avgPaceSecPerKm)} मिनट प्रति किलोमीटर था।"
            } else {
                "Your last run's average pace was ${RunMetricsCalculator.formatSpokenPace(lastRun.avgPaceSecPerKm)}."
            }
        } else {
            if (hi) "अभी कोई दौड़ रिकॉर्ड नहीं हुई है। पेस देखने के लिए दौड़ शुरू करें।" else "No runs recorded yet. Say start run to track your live pace."
        }
    }

    private fun buildSpeedReply(hi: Boolean): String {
        val live = latestLiveRun
        if (live.isActiveSession) {
            val cur = String.format(Locale.US, "%.1f", live.currentSpeedKmh)
            val avg = String.format(Locale.US, "%.1f", live.avgSpeedKmh)
            return if (hi) {
                "आपकी वर्तमान स्पीड $cur किलोमीटर प्रति घंटा और औसत स्पीड $avg किलोमीटर प्रति घंटा है।"
            } else {
                "Your current speed is $cur kilometers per hour, with an average speed of $avg kilometers per hour."
            }
        }
        val lastRun = latestRuns.firstOrNull()
        return if (lastRun != null) {
            val avg = String.format(Locale.US, "%.1f", lastRun.avgSpeedKmh)
            if (hi) "आपकी पिछली दौड़ की औसत स्पीड $avg किलोमीटर प्रति घंटा थी।"
            else "Your last run averaged $avg kilometers per hour."
        } else {
            if (hi) "स्पीड मापने के लिए दौड़ शुरू करें।" else "Start a run to track your live speed in kilometers per hour."
        }
    }

    private fun buildCaloriesReply(hi: Boolean): String {
        val live = latestLiveRun
        val (_, todayKcal) = todayRunsSummary()
        return if (live.isActiveSession) {
            val cur = live.caloriesBurned.roundToInt()
            if (hi) "इस दौड़ में आपने लगभग $cur कैलोरी बर्न की हैं।"
            else "You have burned approximately $cur calories in this run."
        } else {
            val total = todayKcal.roundToInt()
            if (hi) "आज दौड़ से आपने लगभग $total कैलोरी बर्न की हैं।"
            else "You have burned approximately $total running calories today."
        }
    }

    private fun buildDailyDietReply(hi: Boolean): String {
        val todayKey = RunMetricsCalculator.dateKeyFor(System.currentTimeMillis())
        val (todayKm, todayKcal) = todayRunsSummary()
        val targets = NutritionCalculator.calculateDailyTargets(
            userProfile = latestProfile,
            nutritionProfile = latestNutritionProfile,
            todayRunDistanceKm = todayKm,
            todayRunCaloriesBurned = todayKcal
        )
        val todayLogs = latestFoodLogs.filter { it.dateKey == todayKey }
        val eatenKcal = todayLogs.sumOf { it.calories }
        val eatenProtein = todayLogs.sumOf { it.proteinGrams }
        val remKcal = (targets.totalTargetCalories - eatenKcal).coerceAtLeast(0)
        val remProtein = (targets.proteinGrams - eatenProtein).coerceAtLeast(0.0).roundToInt()

        return if (hi) {
            "आज आपका कैलोरी लक्ष्य ${targets.totalTargetCalories} किलो कैलोरी और प्रोटीन लक्ष्य ${targets.proteinGrams} ग्राम है। अब तक $eatenKcal कैलोरी और ${eatenProtein.roundToInt()} ग्राम प्रोटीन लिया है। $remKcal कैलोरी और $remProtein ग्राम प्रोटीन बाकी हैं।"
        } else {
            "Today's estimated target is ${targets.totalTargetCalories} calories and ${targets.proteinGrams} grams of protein. You have logged $eatenKcal calories and ${eatenProtein.roundToInt()} grams of protein, with $remKcal calories and $remProtein grams of protein remaining."
        }
    }

    private fun buildFullStatusReply(hi: Boolean): String {
        val live = latestLiveRun
        return if (live.isActiveSession) {
            val d = String.format(Locale.US, "%.2f", live.distanceKm)
            val spd = String.format(Locale.US, "%.1f", live.currentSpeedKmh)
            val cal = live.caloriesBurned.roundToInt()
            if (hi) {
                "लाइव स्टेटस: दूरी $d किलोमीटर, स्पीड $spd किलोमीटर प्रति घंटा, औसत पेस ${RunMetricsCalculator.formatPace(live.avgPaceSecPerKm)}, और $cal कैलोरी बर्न हुई हैं।"
            } else {
                "Live run status: $d kilometers covered, speed $spd kilometers per hour, average pace ${RunMetricsCalculator.formatSpokenPace(live.avgPaceSecPerKm)}, and $cal calories burned."
            }
        } else {
            "${buildDistanceReply(hi)} ${buildDailyDietReply(hi)}"
        }
    }

    private fun executeNaturalAiConversation(question: String, hi: Boolean) {
        val settings = _uiState.value.settings
        val todayKey = RunMetricsCalculator.dateKeyFor(System.currentTimeMillis())
        val (todayKm, todayKcal) = todayRunsSummary()
        val targets = NutritionCalculator.calculateDailyTargets(
            userProfile = latestProfile,
            nutritionProfile = latestNutritionProfile,
            todayRunDistanceKm = todayKm,
            todayRunCaloriesBurned = todayKcal
        )
        val todayLogs = latestFoodLogs.filter { it.dateKey == todayKey }
        val eatenKcal = todayLogs.sumOf { it.calories }
        val eatenProtein = todayLogs.sumOf { it.proteinGrams }

        if (!settings.aiConversationEnabled) {
            val offlineNote = if (hi) {
                "AI चैट ऑफ है। ऑफलाइन डाइट और रन कमांड काम कर रहे हैं। ${buildDailyDietReply(true)}"
            } else {
                "AI conversation is turned off in Voice Settings. Offline commands are active. ${buildDailyDietReply(false)}"
            }
            respondOfflineTelemetry(offlineNote, hi)
            return
        }

        activeAiJob?.cancel()
        val placeholderId = System.nanoTime()
        appendMessage(
            VoiceChatMessage(
                id = placeholderId,
                isUser = false,
                text = if (hi) "सोच रहा हूँ..." else "Thinking...",
                source = VoiceMessageSource.AI_COACH
            )
        )
        _uiState.update { it.copy(isAiThinking = true) }

        val recentTurns = _uiState.value.messages
            .filter { it.source != VoiceMessageSource.SYSTEM && it.id != placeholderId }
            .takeLast(6)
            .map { it.isUser to it.text }

        activeAiJob = viewModelScope.launch {
            runCatching {
                aiService.streamVoiceAnswer(
                    question = question,
                    replyInHindi = hi,
                    recentTurns = recentTurns,
                    liveRun = latestLiveRun,
                    todayRunKm = todayKm,
                    todayRunKcal = todayKcal,
                    consumedKcal = eatenKcal,
                    consumedProteinG = eatenProtein,
                    targets = targets,
                    userProfile = latestProfile,
                    nutritionProfile = latestNutritionProfile,
                    coachPrefs = latestCoachPrefs,
                    onPartial = { partial ->
                        updateMessageText(placeholderId, partial)
                    }
                )
            }.onSuccess { finalAnswer ->
                val clean = finalAnswer.ifBlank {
                    if (hi) "माफ़ कीजिए, अभी उत्तर नहीं मिल पाया। कृपया दोबारा पूछें।"
                    else "Sorry, I could not generate a response right now. Please try again."
                }
                updateMessageText(placeholderId, clean)
                _uiState.update { it.copy(isAiThinking = false) }
                voiceCoach.speak(clean, if (hi) VoiceLanguage.HINDI else VoiceLanguage.ENGLISH)
            }.onFailure {
                val fallback = buildOfflineCoachingFallback(hi, targets.proteinGrams - eatenProtein, targets.totalTargetCalories - eatenKcal)
                updateMessageText(placeholderId, fallback)
                _uiState.update { it.copy(isAiThinking = false) }
                voiceCoach.speak(fallback, if (hi) VoiceLanguage.HINDI else VoiceLanguage.ENGLISH)
            }
        }
    }

    private fun buildOfflineCoachingFallback(hi: Boolean, remainingProtein: Double, remainingKcal: Int): String {
        val remP = remainingProtein.coerceAtLeast(0.0).roundToInt()
        val remC = remainingKcal.coerceAtLeast(0)
        val foodSuggestion = when (latestNutritionProfile.dietPreference) {
            DietPreference.VEG -> if (hi) "100 ग्राम पनीर या 50 ग्राम सोया चंक्स और दाल" else "100 grams paneer or 50 grams soya chunks with dal"
            DietPreference.EGGETARIAN -> if (hi) "3 उबले अंडे या मूंग दाल चीला" else "3 boiled eggs or moong dal chilla"
            DietPreference.NON_VEG -> if (hi) "120 ग्राम ग्रिल्ड चिकन ब्रेस्ट या 3 अंडे" else "120 grams grilled chicken breast or 3 eggs"
        }
        return if (hi) {
            "अभी नेटवर्क उपलब्ध नहीं है, लेकिन ऑफलाइन कोच सलाह है: आज $remC कैलोरी और $remP ग्राम प्रोटीन बाकी है। आप $foodSuggestion ले सकते हैं और पानी पीते रहें।"
        } else {
            "You are offline right now, so here is local coach advice: you have $remC calories and $remP grams of protein remaining today. Try $foodSuggestion and stay well hydrated."
        }
    }

    private fun respondOfflineCommand(reply: String, hi: Boolean) {
        appendMessage(VoiceChatMessage(isUser = false, text = reply, source = VoiceMessageSource.OFFLINE_COMMAND))
        voiceCoach.speak(reply, if (hi) VoiceLanguage.HINDI else VoiceLanguage.ENGLISH)
    }

    private fun respondOfflineTelemetry(reply: String, hi: Boolean) {
        appendMessage(VoiceChatMessage(isUser = false, text = reply, source = VoiceMessageSource.LIVE_TELEMETRY))
        voiceCoach.speak(reply, if (hi) VoiceLanguage.HINDI else VoiceLanguage.ENGLISH)
    }

    private fun respondSettingsUpdated(reply: String, hi: Boolean) {
        appendMessage(VoiceChatMessage(isUser = false, text = reply, source = VoiceMessageSource.SETTINGS_UPDATED))
        voiceCoach.speak(reply, if (hi) VoiceLanguage.HINDI else VoiceLanguage.ENGLISH)
    }

    private fun appendMessage(msg: VoiceChatMessage) {
        _uiState.update { state ->
            state.copy(messages = (state.messages + msg).takeLast(30))
        }
    }

    private fun updateMessageText(id: Long, newText: String) {
        _uiState.update { state ->
            state.copy(
                messages = state.messages.map { m ->
                    if (m.id == id) m.copy(text = newText) else m
                }
            )
        }
    }

    override fun onCleared() {
        autoRestartJob?.cancel()
        activeAiJob?.cancel()
        mainHandler.post { destroyRecognizerOnMainThread() }
        voiceCoach.shutdown()
        super.onCleared()
    }
}
