package com.example.tracking

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioDeviceCallback
import android.media.AudioDeviceInfo
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.media.ToneGenerator
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.PowerManager
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import com.example.model.BluetoothAudioStatus
import com.example.model.RunMetricsCalculator
import com.example.model.VoiceAssistantSettings
import com.example.model.VoiceLanguage
import java.util.Locale
import java.util.UUID
import kotlin.math.abs
import kotlin.math.roundToInt

class VoiceCoach(
    context: Context,
    private val respectScreenOffSetting: Boolean = false
) {

    private val appContext = context.applicationContext
    private val audioManager = appContext.getSystemService(Context.AUDIO_SERVICE) as AudioManager
    private val powerManager = appContext.getSystemService(Context.POWER_SERVICE) as PowerManager
    private val mainHandler = Handler(Looper.getMainLooper())
    private var tts: TextToSpeech? = null

    @Volatile
    private var isReady: Boolean = false

    @Volatile
    private var hindiTtsAvailable: Boolean = false

    @Volatile
    private var settings: VoiceAssistantSettings = VoiceAssistantSettings()

    private var pendingMessage: Triple<String, VoiceLanguage?, String?>? = null
    private var audioFocusRequest: AudioFocusRequest? = null

    var onSpeechStarted: (() -> Unit)? = null
    var onSpeechFinished: (() -> Unit)? = null
    var onAudioDeviceChanged: ((BluetoothAudioStatus) -> Unit)? = null
    var onTtsReadyChanged: ((Boolean, Boolean) -> Unit)? = null

    private val audioDeviceCallback = object : AudioDeviceCallback() {
        override fun onAudioDevicesAdded(addedDevices: Array<out AudioDeviceInfo>?) {
            val status = detectBluetoothAudioStatus()
            applyTtsAudioAttributes()
            onAudioDeviceChanged?.invoke(status)
        }

        override fun onAudioDevicesRemoved(removedDevices: Array<out AudioDeviceInfo>?) {
            val status = detectBluetoothAudioStatus()
            applyTtsAudioAttributes()
            onAudioDeviceChanged?.invoke(status)
        }
    }

    init {
        runCatching {
            audioManager.registerAudioDeviceCallback(audioDeviceCallback, mainHandler)
        }
        tts = TextToSpeech(appContext) { status ->
            if (status == TextToSpeech.SUCCESS) {
                val hiSupport = tts?.isLanguageAvailable(Locale("hi", "IN")) ?: TextToSpeech.LANG_NOT_SUPPORTED
                hindiTtsAvailable = hiSupport >= TextToSpeech.LANG_AVAILABLE
                applyTtsAudioAttributes()
                applyLocaleFor(settings.language)
                tts?.setSpeechRate(settings.speechRate)
                tts?.setPitch(settings.pitch)
                tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                    override fun onStart(utteranceId: String?) {
                        onSpeechStarted?.invoke()
                    }

                    override fun onDone(utteranceId: String?) {
                        abandonAudioFocus()
                        onSpeechFinished?.invoke()
                    }

                    @Deprecated("Deprecated in Java")
                    override fun onError(utteranceId: String?) {
                        abandonAudioFocus()
                        onSpeechFinished?.invoke()
                    }

                    override fun onError(utteranceId: String?, errorCode: Int) {
                        abandonAudioFocus()
                        onSpeechFinished?.invoke()
                    }
                })
                isReady = true
                onTtsReadyChanged?.invoke(true, hindiTtsAvailable)
                pendingMessage?.let { (msg, lang, fallback) ->
                    pendingMessage = null
                    speakInternal(msg, lang, fallback)
                }
            } else {
                onTtsReadyChanged?.invoke(false, false)
            }
        }
    }

    fun isHindiVoiceInstalled(): Boolean = hindiTtsAvailable

    fun applySettings(newSettings: VoiceAssistantSettings) {
        val wasMuted = settings.isMuted
        settings = newSettings
        if (newSettings.isMuted && !wasMuted) {
            stopSpeaking()
        }
        if (isReady) {
            applyTtsAudioAttributes()
            tts?.setSpeechRate(newSettings.speechRate.coerceIn(0.7f, 1.45f))
            tts?.setPitch(newSettings.pitch.coerceIn(0.75f, 1.35f))
            applyLocaleFor(newSettings.language)
        }
    }

    fun getCurrentSettings(): VoiceAssistantSettings = settings

    fun detectBluetoothAudioStatus(): BluetoothAudioStatus {
        val outputs = audioManager.getDevices(AudioManager.GET_DEVICES_OUTPUTS)
        var btDevice: AudioDeviceInfo? = null
        var wiredDevice: AudioDeviceInfo? = null
        for (device in outputs) {
            when (device.type) {
                AudioDeviceInfo.TYPE_BLUETOOTH_A2DP,
                AudioDeviceInfo.TYPE_BLUETOOTH_SCO,
                AudioDeviceInfo.TYPE_HEARING_AID -> {
                    btDevice = device
                }
                AudioDeviceInfo.TYPE_WIRED_HEADSET,
                AudioDeviceInfo.TYPE_WIRED_HEADPHONES,
                AudioDeviceInfo.TYPE_USB_HEADSET -> {
                    wiredDevice = device
                }
                else -> {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
                        (device.type == AudioDeviceInfo.TYPE_BLE_HEADSET ||
                            device.type == AudioDeviceInfo.TYPE_BLE_SPEAKER)
                    ) {
                        btDevice = device
                    }
                }
            }
        }

        if (btDevice != null) {
            val rawName = btDevice.productName?.toString()?.trim().orEmpty()
            val label = if (rawName.isNotBlank()) "Bluetooth • $rawName" else "Bluetooth Earphones"
            return BluetoothAudioStatus(
                isBluetoothConnected = true,
                isWiredHeadsetConnected = false,
                deviceLabel = label
            )
        }
        if (wiredDevice != null) {
            return BluetoothAudioStatus(
                isBluetoothConnected = false,
                isWiredHeadsetConnected = true,
                deviceLabel = "Wired Earphones"
            )
        }
        return BluetoothAudioStatus(
            isBluetoothConnected = false,
            isWiredHeadsetConnected = false,
            deviceLabel = "Phone Speaker"
        )
    }

    fun announceRunStarted(intervalMode: Boolean = false, firstRunSec: Int = 0) {
        val useHindi = settings.language == VoiceLanguage.HINDI
        val enFallback = if (intervalMode && firstRunSec > 0) {
            "GA Runner interval training started. Round 1, run for ${formatSpokenSec(firstRunSec)}."
        } else {
            "GA Runner tracking started. Have a strong run."
        }
        val hiMsg = if (intervalMode && firstRunSec > 0) {
            "जीए रनर इंटरवल ट्रेनिंग शुरू हो गई है। राउंड 1, ${formatSpokenSecHindi(firstRunSec)} दौड़ें।"
        } else {
            "जीए रनर ट्रैकिंग शुरू हो गई है। शानदार दौड़ के लिए शुभकामनाएं।"
        }
        speak(
            message = if (useHindi) hiMsg else enFallback,
            forceLanguage = if (useHindi) VoiceLanguage.HINDI else VoiceLanguage.ENGLISH,
            englishFallbackIfHindiMissing = enFallback
        )
    }

    fun announceRunPaused() {
        val useHindi = settings.language == VoiceLanguage.HINDI
        speak(
            message = if (useHindi) "दौड़ पॉज़ कर दी गई है।" else "Run paused.",
            forceLanguage = if (useHindi) VoiceLanguage.HINDI else VoiceLanguage.ENGLISH,
            englishFallbackIfHindiMissing = "Run paused."
        )
    }

    fun announceRunResumed() {
        val useHindi = settings.language == VoiceLanguage.HINDI
        speak(
            message = if (useHindi) "दौड़ फिर से शुरू हो गई है। चलिए आगे बढ़ें।" else "Run resumed. Keep pushing.",
            forceLanguage = if (useHindi) VoiceLanguage.HINDI else VoiceLanguage.ENGLISH,
            englishFallbackIfHindiMissing = "Run resumed. Keep pushing."
        )
    }

    /**
     * Intelligent Running Voice Coach update triggered every 500m (or 1000m) with dynamic pace,
     * elevation, hydration, and recovery posture guidance.
     */
    fun announceSmartDistanceUpdate(
        distanceMeters: Double,
        totalDurationMillis: Long,
        segmentPaceSecPerKm: Double,
        avgPaceSecPerKm: Double,
        elevationGainMeters: Double
    ) {
        val useHindi = settings.language == VoiceLanguage.HINDI
        val km = distanceMeters / 1000.0
        val shouldCueHydration = distanceMeters >= 1950.0 && (abs((km % 2.0)) < 0.08 || totalDurationMillis >= 18 * 60_000L && abs((km % 1.5)) < 0.08)

        val distanceSpokenEn = if (distanceMeters < 1000.0) {
            "${distanceMeters.roundToInt()} meters"
        } else if (abs(km - km.roundToInt()) < 0.05) {
            val whole = km.roundToInt()
            "$whole kilometer${if (whole == 1) "" else "s"}"
        } else {
            String.format(Locale.US, "%.1f kilometers", km)
        }
        val coachingCueEn = when {
            segmentPaceSecPerKm <= 0.0 || avgPaceSecPerKm <= 0.0 -> ""
            segmentPaceSecPerKm < avgPaceSecPerKm - 8.0 -> "Strong surge, faster than your average. "
            segmentPaceSecPerKm > avgPaceSecPerKm + 12.0 -> "Relax your shoulders, breathe steadily, and keep an easy cadence. "
            else -> "Great consistent rhythm. "
        }
        val hydrationEn = if (shouldCueHydration) " Take a small sip of water to stay hydrated." else ""
        val totalSpokenEn = RunMetricsCalculator.formatSpokenDuration(totalDurationMillis)
        val paceSpokenEn = RunMetricsCalculator.formatSpokenPace(avgPaceSecPerKm)
        val elevPartEn = if (elevationGainMeters >= 15.0) {
            " Elevation gain ${elevationGainMeters.roundToInt()} meters."
        } else ""
        val enMessage = "$distanceSpokenEn complete. ${coachingCueEn}Time $totalSpokenEn. Average pace $paceSpokenEn.$elevPartEn$hydrationEn"

        if (!useHindi) {
            speak(enMessage, VoiceLanguage.ENGLISH)
            return
        }

        val distanceSpokenHi = if (distanceMeters < 1000.0) {
            "${distanceMeters.roundToInt()} मीटर"
        } else if (abs(km - km.roundToInt()) < 0.05) {
            "${km.roundToInt()} किलोमीटर"
        } else {
            String.format(Locale.US, "%.1f किलोमीटर", km)
        }
        val coachingCueHi = when {
            segmentPaceSecPerKm <= 0.0 || avgPaceSecPerKm <= 0.0 -> ""
            segmentPaceSecPerKm < avgPaceSecPerKm - 8.0 -> "बहुत बढ़िया रफ्तार, औसत से तेज चल रहे हैं। "
            segmentPaceSecPerKm > avgPaceSecPerKm + 12.0 -> "कंधे ढीले रखें, सांस संतुलित करें और हल्की लय बनाए रखें। "
            else -> "शानदार लय बनी हुई है। "
        }
        val hydrationHi = if (shouldCueHydration) " थोड़ा पानी पिएं और हाइड्रेटेड रहें।" else ""
        val totalMin = (totalDurationMillis / 60_000L).toInt()
        val totalSec = ((totalDurationMillis / 1000L) % 60L).toInt()
        val timeSpokenHi = if (totalMin > 0) "$totalMin मिनट $totalSec सेकंड" else "$totalSec सेकंड"
        val paceMin = (avgPaceSecPerKm / 60.0).toInt()
        val paceSec = (avgPaceSecPerKm % 60.0).roundToInt()
        val paceSpokenHi = if (avgPaceSecPerKm > 0.0) "$paceMin मिनट $paceSec सेकंड प्रति किलोमीटर" else "कैलकुलेट हो रहा है"
        val elevPartHi = if (elevationGainMeters >= 15.0) " ऊंचाई चढ़ाव ${elevationGainMeters.roundToInt()} मीटर।" else ""
        val hiMessage = "$distanceSpokenHi पूरे हुए। ${coachingCueHi}समय $timeSpokenHi। औसत पेस $paceSpokenHi।$elevPartHi$hydrationHi"

        speak(hiMessage, VoiceLanguage.HINDI, englishFallbackIfHindiMissing = enMessage)
    }

    fun announceIntervalTransition(phase: IntervalPhase, round: Int, totalRounds: Int, durationSec: Int) {
        if (!settings.isMuted) {
            playIntervalCueBeep(highPitch = phase == IntervalPhase.RUN)
        }
        val useHindi = settings.language == VoiceLanguage.HINDI
        val enMsg = when (phase) {
            IntervalPhase.RUN -> "Round $round of $totalRounds. Run now for ${formatSpokenSec(durationSec)}."
            IntervalPhase.WALK -> "Recovery phase. Walk for ${formatSpokenSec(durationSec)}."
            IntervalPhase.COMPLETED -> "All $totalRounds intervals complete! Great job. Continue running or say stop run to save."
            IntervalPhase.OFF -> return
        }
        val hiMsg = when (phase) {
            IntervalPhase.RUN -> "राउंड $round कुल $totalRounds में से। अब ${formatSpokenSecHindi(durationSec)} दौड़ें।"
            IntervalPhase.WALK -> "रिकवरी फेज़। ${formatSpokenSecHindi(durationSec)} पैदल चलें।"
            IntervalPhase.COMPLETED -> "सभी $totalRounds इंटरवल पूरे हो गए! शानदार प्रदर्शन।"
            IntervalPhase.OFF -> return
        }
        speak(
            message = if (useHindi) hiMsg else enMsg,
            forceLanguage = if (useHindi) VoiceLanguage.HINDI else VoiceLanguage.ENGLISH,
            englishFallbackIfHindiMissing = enMsg
        )
    }

    fun announceRunFinished(distanceKm: Double, durationMillis: Long) {
        val useHindi = settings.language == VoiceLanguage.HINDI
        val distStr = String.format(Locale.US, "%.2f", distanceKm)
        val timeStrEn = RunMetricsCalculator.formatSpokenDuration(durationMillis)
        val enMsg = "Run completed. Total distance $distStr kilometers in $timeStrEn. Great effort! Remember to cool down, stretch, and hydrate."
        val mins = (durationMillis / 60_000L).toInt()
        val secs = ((durationMillis / 1000L) % 60L).toInt()
        val hiMsg = "दौड़ पूरी हुई। कुल दूरी $distStr किलोमीटर, समय $mins मिनट $secs सेकंड। बेहतरीन मेहनत! अब कूल-डाउन स्ट्रेच करें और पानी पिएं।"
        speak(
            message = if (useHindi) hiMsg else enMsg,
            forceLanguage = if (useHindi) VoiceLanguage.HINDI else VoiceLanguage.ENGLISH,
            englishFallbackIfHindiMissing = enMsg
        )
    }

    fun speakSampleTest(intervalMeters: Int) {
        val useHindi = settings.language == VoiceLanguage.HINDI
        val enDist = if (intervalMeters <= 500) "500 meters" else "1 kilometer"
        val enMsg = "GA Voice Assistant active. $enDist complete. Great consistent rhythm. Average pace 5 minutes and 10 seconds per kilometer."
        val hiDist = if (intervalMeters <= 500) "500 मीटर" else "1 किलोमीटर"
        val hiMsg = "जीए वॉयस असिस्टेंट सक्रिय है। $hiDist पूरे हुए। शानदार लय। औसत पेस 5 मिनट 10 सेकंड प्रति किलोमीटर।"
        speak(
            message = if (useHindi) hiMsg else enMsg,
            forceLanguage = if (useHindi) VoiceLanguage.HINDI else VoiceLanguage.ENGLISH,
            ignoreMuteForTest = false,
            englishFallbackIfHindiMissing = enMsg
        )
    }

    fun speak(
        message: String,
        forceLanguage: VoiceLanguage? = null,
        ignoreMuteForTest: Boolean = false,
        englishFallbackIfHindiMissing: String? = null
    ) {
        val sanitized = sanitizeForSpeech(message)
        if (sanitized.isBlank()) return
        if (!ignoreMuteForTest && settings.isMuted) return
        if (respectScreenOffSetting && !powerManager.isInteractive && !settings.backgroundScreenOffAnnouncements) {
            return
        }
        if (!isReady) {
            pendingMessage = Triple(sanitized, forceLanguage, englishFallbackIfHindiMissing)
            return
        }
        speakInternal(sanitized, forceLanguage, englishFallbackIfHindiMissing)
    }

    fun stopSpeaking() {
        tts?.stop()
        abandonAudioFocus()
    }

    private fun sanitizeForSpeech(raw: String): String {
        return raw
            .replace("**", "")
            .replace("*", "")
            .replace("#", "")
            .replace("`", "")
            .replace("•", ", ")
            .replace("₹", " rupees ")
            .replace(Regex("\\s+"), " ")
            .trim()
    }

    private fun containsDevanagari(text: String): Boolean {
        return text.any { ch -> ch in '\u0900'..'\u097F' }
    }

    private fun applyLocaleFor(language: VoiceLanguage, utteranceText: String? = null): Boolean {
        val engine = tts ?: return false
        val wantsHindi = (utteranceText != null && containsDevanagari(utteranceText)) || language == VoiceLanguage.HINDI
        if (wantsHindi) {
            val hiRes = engine.setLanguage(Locale("hi", "IN"))
            if (hiRes != TextToSpeech.LANG_MISSING_DATA && hiRes != TextToSpeech.LANG_NOT_SUPPORTED) {
                hindiTtsAvailable = true
                return true
            }
            // Hindi pack missing on device — fall back to Indian English / US English so TTS still speaks aloud!
            hindiTtsAvailable = false
            val enIn = engine.setLanguage(Locale("en", "IN"))
            if (enIn == TextToSpeech.LANG_MISSING_DATA || enIn == TextToSpeech.LANG_NOT_SUPPORTED) {
                val enUs = engine.setLanguage(Locale.US)
                if (enUs == TextToSpeech.LANG_MISSING_DATA || enUs == TextToSpeech.LANG_NOT_SUPPORTED) {
                    engine.setLanguage(Locale.getDefault())
                }
            }
            return false
        }

        val res = engine.setLanguage(Locale("en", "IN"))
        if (res == TextToSpeech.LANG_MISSING_DATA || res == TextToSpeech.LANG_NOT_SUPPORTED) {
            val usRes = engine.setLanguage(Locale.US)
            if (usRes == TextToSpeech.LANG_MISSING_DATA || usRes == TextToSpeech.LANG_NOT_SUPPORTED) {
                engine.setLanguage(Locale.getDefault())
            }
        }
        return true
    }

    private fun applyTtsAudioAttributes() {
        val btConnected = detectBluetoothAudioStatus().isBluetoothConnected
        val usage = if (btConnected && settings.bluetoothAudioRouting) {
            AudioAttributes.USAGE_MEDIA
        } else {
            AudioAttributes.USAGE_ASSISTANCE_NAVIGATION_GUIDANCE
        }
        val attrs = AudioAttributes.Builder()
            .setUsage(usage)
            .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
            .build()
        tts?.setAudioAttributes(attrs)
    }

    private fun playIntervalCueBeep(highPitch: Boolean) {
        runCatching {
            val volPct = (settings.volume * 90f).roundToInt().coerceIn(20, 95)
            val tone = if (highPitch) ToneGenerator.TONE_PROP_BEEP2 else ToneGenerator.TONE_PROP_BEEP
            val tg = ToneGenerator(AudioManager.STREAM_MUSIC, volPct)
            tg.startTone(tone, 220)
        }
    }

    private fun formatSpokenSec(sec: Int): String {
        val m = sec / 60
        val s = sec % 60
        return buildString {
            if (m > 0) append("$m minute${if (m == 1) "" else "s"}")
            if (m > 0 && s > 0) append(" and ")
            if (s > 0 || m == 0) append("$s second${if (s == 1) "" else "s"}")
        }
    }

    private fun formatSpokenSecHindi(sec: Int): String {
        val m = sec / 60
        val s = sec % 60
        return buildString {
            if (m > 0) append("$m मिनट")
            if (m > 0 && s > 0) append(" ")
            if (s > 0 || m == 0) append("$s सेकंड")
        }
    }

    private fun speakInternal(
        message: String,
        forceLanguage: VoiceLanguage?,
        englishFallbackIfHindiMissing: String?
    ) {
        applyTtsAudioAttributes()
        val matchedDesired = applyLocaleFor(forceLanguage ?: settings.language, message)
        val spokenText = if (!matchedDesired && containsDevanagari(message)) {
            englishFallbackIfHindiMissing?.let { sanitizeForSpeech(it) } ?: transliterateDevanagariToLatin(message)
        } else {
            message
        }
        tts?.setSpeechRate(settings.speechRate.coerceIn(0.7f, 1.45f))
        tts?.setPitch(settings.pitch.coerceIn(0.75f, 1.35f))
        requestAudioFocus()
        val utteranceId = UUID.randomUUID().toString()
        val params = Bundle().apply {
            putFloat(TextToSpeech.Engine.KEY_PARAM_VOLUME, settings.volume.coerceIn(0.15f, 1.0f))
        }
        tts?.speak(spokenText, TextToSpeech.QUEUE_FLUSH, params, utteranceId)
    }

    /**
     * Phonetic fallback if an Android device does not have the Hindi TTS voice pack downloaded yet,
     * ensuring the user still receives spoken Hinglish voice output instead of total silence.
     */
    private fun transliterateDevanagariToLatin(text: String): String {
        val map = mapOf(
            'अ' to "a", 'आ' to "aa", 'इ' to "i", 'ई' to "ee", 'उ' to "u", 'ऊ' to "oo",
            'ए' to "e", 'ऐ' to "ai", 'ओ' to "o", 'औ' to "au",
            'क' to "k", 'ख' to "kh", 'ग' to "g", 'घ' to "gh",
            'च' to "ch", 'छ' to "chh", 'ज' to "j", 'झ' to "jh",
            'ट' to "t", 'ठ' to "th", 'ड' to "d", 'ढ' to "dh", 'ण' to "n",
            'त' to "t", 'थ' to "th", 'द' to "d", 'ध' to "dh", 'न' to "n",
            'प' to "p", 'फ' to "ph", 'ब' to "b", 'भ' to "bh", 'म' to "m",
            'य' to "y", 'र' to "r", 'ल' to "l", 'व' to "v",
            'श' to "sh", 'ष' to "sh", 'स' to "s", 'ह' to "h",
            'ा' to "aa", 'ि' to "i", 'ी' to "ee", 'ु' to "u", 'ू' to "oo",
            'े' to "e", 'ै' to "ai", 'ो' to "o", 'ौ' to "au", 'ं' to "n", 'ँ' to "n", '्' to "",
            '।'.toChar() to ". "
        )
        val sb = StringBuilder(text.length * 2)
        for (i in text.indices) {
            val ch = text[i]
            val mapped = map[ch]
            if (mapped != null) {
                sb.append(mapped)
                val isConsonant = ch in 'क'..'ह'
                val next = text.getOrNull(i + 1)
                val nextIsMatraOrHalant = next != null && (next in '\u093E'..'\u094D' || next == 'ं' || next == 'ँ')
                if (isConsonant && !nextIsMatraOrHalant && next != null && next in 'क'..'ह') {
                    sb.append('a')
                }
            } else {
                sb.append(ch)
            }
        }
        return sb.toString()
    }

    private fun requestAudioFocus() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val btConnected = detectBluetoothAudioStatus().isBluetoothConnected
            val attrs = AudioAttributes.Builder()
                .setUsage(
                    if (btConnected && settings.bluetoothAudioRouting) {
                        AudioAttributes.USAGE_MEDIA
                    } else {
                        AudioAttributes.USAGE_ASSISTANCE_NAVIGATION_GUIDANCE
                    }
                )
                .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                .build()
            val req = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK)
                .setAudioAttributes(attrs)
                .build()
            audioFocusRequest = req
            audioManager.requestAudioFocus(req)
        } else {
            @Suppress("DEPRECATION")
            audioManager.requestAudioFocus(
                null,
                AudioManager.STREAM_MUSIC,
                AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK
            )
        }
    }

    private fun abandonAudioFocus() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            audioFocusRequest?.let { audioManager.abandonAudioFocusRequest(it) }
        } else {
            @Suppress("DEPRECATION")
            audioManager.abandonAudioFocus(null)
        }
    }

    fun shutdown() {
        runCatching { audioManager.unregisterAudioDeviceCallback(audioDeviceCallback) }
        onSpeechStarted = null
        onSpeechFinished = null
        onAudioDeviceChanged = null
        onTtsReadyChanged = null
        abandonAudioFocus()
        tts?.stop()
        tts?.shutdown()
        tts = null
        isReady = false
    }
}
