package com.example.model

import java.util.Locale

enum class VoiceLanguage(
    val recognitionTag: String,
    val displayLabel: String,
    val shortBadge: String,
    val ttsLocale: Locale
) {
    ENGLISH(
        recognitionTag = "en-IN",
        displayLabel = "English (India)",
        shortBadge = "EN",
        ttsLocale = Locale("en", "IN")
    ),
    HINDI(
        recognitionTag = "hi-IN",
        displayLabel = "हिन्दी (Hindi)",
        shortBadge = "हिन्दी",
        ttsLocale = Locale("hi", "IN")
    ),
    BILINGUAL(
        recognitionTag = "hi-IN",
        displayLabel = "Hindi + English",
        shortBadge = "EN/HI",
        ttsLocale = Locale("en", "IN")
    )
}

enum class VoiceActivationMode(
    val label: String,
    val subtitle: String
) {
    TAP_TO_TALK(
        label = "Tap to Speak",
        subtitle = "Tap mic whenever you want to give a command"
    ),
    HANDS_FREE_CONTINUOUS(
        label = "Hands-Free Auto",
        subtitle = "Listens continuously while assistant is open"
    ),
    WAKE_WORD_HEY_GA(
        label = "Wake Word (\"Hey GA\")",
        subtitle = "Say \"Hey GA\" or \"GA Runner\" before commands"
    )
}

data class VoiceAssistantSettings(
    val language: VoiceLanguage = VoiceLanguage.BILINGUAL,
    val speechRate: Float = 1.02f,
    val pitch: Float = 1.0f,
    val volume: Float = 1.0f,
    val isMuted: Boolean = false,
    val bluetoothAudioRouting: Boolean = true,
    val activationMode: VoiceActivationMode = VoiceActivationMode.TAP_TO_TALK,
    val preferOfflineRecognition: Boolean = false,
    val aiConversationEnabled: Boolean = true,
    val backgroundScreenOffAnnouncements: Boolean = true
)

data class BluetoothAudioStatus(
    val isBluetoothConnected: Boolean = false,
    val isWiredHeadsetConnected: Boolean = false,
    val deviceLabel: String = "Phone Speaker"
)

enum class VoiceMessageSource(val badge: String) {
    USER("You"),
    OFFLINE_COMMAND("Offline Command"),
    LIVE_TELEMETRY("Live Telemetry"),
    SETTINGS_UPDATED("Settings Updated"),
    AI_COACH("AI Coach"),
    SYSTEM("GA Voice")
}

data class VoiceChatMessage(
    val id: Long = System.nanoTime(),
    val isUser: Boolean,
    val text: String,
    val source: VoiceMessageSource,
    val timestampMillis: Long = System.currentTimeMillis()
)
