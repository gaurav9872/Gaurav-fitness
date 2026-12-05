package com.example.ui.components

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.speech.RecognizerIntent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.BluetoothAudio
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MicOff
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.model.VoiceAssistantSettings
import com.example.model.VoiceChatMessage
import com.example.model.VoiceMessageSource
import com.example.ui.theme.AmberContainer
import com.example.ui.theme.AmberFlame
import com.example.ui.theme.CarbonSurface
import com.example.ui.theme.ChakraPetchFontFamily
import com.example.ui.theme.CrimsonContainer
import com.example.ui.theme.CrimsonStop
import com.example.ui.theme.CyberMint
import com.example.ui.theme.CyberMintContainer
import com.example.ui.theme.ElevatedCard
import com.example.ui.theme.ElevatedCardHigh
import com.example.ui.theme.InkMuted
import com.example.ui.theme.InkSecondary
import com.example.ui.theme.InkWhite
import com.example.ui.theme.NeonVolt
import com.example.ui.theme.NeonVoltContainer
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.OnNeonDark
import com.example.ui.theme.SurfaceStroke
import com.example.viewmodel.VoiceAssistantUiState
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin

@Composable
fun GaVoiceFloatingMicButton(
    uiState: VoiceAssistantUiState,
    onOpenAssistant: () -> Unit,
    onToggleMute: () -> Unit,
    modifier: Modifier = Modifier
) {
    val infiniteTransition = rememberInfiniteTransition(label = "voice_fab_pulse")
    val pulse by infiniteTransition.animateFloat(
        initialValue = 0.85f,
        targetValue = 1.15f,
        animationSpec = infiniteRepeatable(
            animation = tween(900, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse_scale"
    )

    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // Compact quick mute/unmute button (48dp touch target)
        Surface(
            onClick = onToggleMute,
            modifier = Modifier
                .size(48.dp)
                .testTag("floating_voice_mute_btn"),
            shape = CircleShape,
            color = if (uiState.settings.isMuted) CrimsonContainer else ElevatedCardHigh,
            border = BorderStroke(
                1.dp,
                if (uiState.settings.isMuted) CrimsonStop else SurfaceStroke
            ),
            shadowElevation = 6.dp
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = if (uiState.settings.isMuted) {
                        Icons.AutoMirrored.Rounded.VolumeOff
                    } else {
                        Icons.AutoMirrored.Rounded.VolumeUp
                    },
                    contentDescription = stringResource(R.string.cd_voice_mute),
                    tint = if (uiState.settings.isMuted) CrimsonStop else InkSecondary,
                    modifier = Modifier.size(20.dp)
                )
            }
        }

        // Primary Neon Green GA Voice Assistant Mic Orb (56dp touch target)
        val activeColor = when {
            uiState.isListening -> NeonVolt
            uiState.isSpeaking -> CyberMint
            else -> NeonVolt
        }
        Surface(
            onClick = onOpenAssistant,
            modifier = Modifier
                .size(56.dp)
                .testTag("floating_voice_assistant_fab"),
            shape = CircleShape,
            color = if (uiState.isListening || uiState.isSpeaking) activeColor else NeonVoltContainer,
            border = BorderStroke(
                width = if (uiState.isListening || uiState.isSpeaking) (2.dp * pulse) else 1.5.dp,
                color = activeColor
            ),
            shadowElevation = 10.dp
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = if (uiState.isListening) Icons.Rounded.GraphicEq else Icons.Rounded.Mic,
                    contentDescription = stringResource(R.string.cd_voice_assistant_fab),
                    tint = if (uiState.isListening || uiState.isSpeaking) OnNeonDark else NeonVolt,
                    modifier = Modifier.size(26.dp)
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GaVoiceAssistantSheet(
    uiState: VoiceAssistantUiState,
    onDismiss: () -> Unit,
    onToggleListening: () -> Unit,
    onSystemSpeechResult: (String) -> Unit,
    onSubmitTextCommand: (String) -> Unit,
    onToggleMute: () -> Unit,
    onCycleLanguage: () -> Unit,
    onClearChat: () -> Unit,
    onRefreshPermissions: () -> Unit,
    onTestVoice: () -> Unit,
    onSaveSettings: (VoiceAssistantSettings, Int) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var showSettingsDialog by remember { mutableStateOf(false) }
    var textCommand by remember { mutableStateOf("") }
    var micDeniedOnce by remember { mutableStateOf(false) }
    val listState = rememberLazyListState()

    val systemSpeechLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val spoken = result.data
                ?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
                ?.firstOrNull()
                ?.trim()
                .orEmpty()
            if (spoken.isNotBlank()) {
                onSystemSpeechResult(spoken)
            }
        }
    }

    val launchSystemSpeechDialog: () -> Unit = {
        runCatching {
            val langTag = uiState.settings.language.recognitionTag
            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                putExtra(RecognizerIntent.EXTRA_LANGUAGE, langTag)
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, langTag)
                putExtra(RecognizerIntent.EXTRA_PROMPT, "Speak in English or हिन्दी (GA Runner)")
            }
            systemSpeechLauncher.launch(intent)
        }
    }

    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        onRefreshPermissions()
        if (granted) {
            micDeniedOnce = false
            if (uiState.inlineRecognizerUnavailable) {
                launchSystemSpeechDialog()
            } else {
                onToggleListening()
            }
        } else {
            micDeniedOnce = true
        }
    }

    LaunchedEffect(uiState.messages.size) {
        if (uiState.messages.isNotEmpty()) {
            listState.animateScrollToItem(uiState.messages.lastIndex)
        }
    }

    val quickCommands = remember {
        listOf(
            "Start run",
            "Pause run",
            "Resume run",
            "Stop run",
            "What's my pace?",
            "Daily diet status",
            "मेरा वजन 72 किलो सेट करो",
            "लक्ष्य 6 किलोमीटर सेट करो",
            "Best budget Indian post-run protein?"
        )
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = CarbonSurface,
        contentColor = InkWhite,
        dragHandle = {
            Box(
                modifier = Modifier
                    .padding(top = 10.dp, bottom = 4.dp)
                    .size(width = 44.dp, height = 4.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(SurfaceStroke)
            )
        }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .padding(bottom = 22.dp)
        ) {
            // Header Row with Official Coach Avatar
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                CoachAvatarBadge(
                    avatarPath = uiState.coachAvatarPath,
                    size = 42.dp
                )
                Spacer(modifier = Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.voice_assistant_title),
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontFamily = ChakraPetchFontFamily,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.sp
                        ),
                        color = NeonVolt
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        if (uiState.bluetoothStatus.isBluetoothConnected) {
                            Icon(
                                imageVector = Icons.Rounded.BluetoothAudio,
                                contentDescription = null,
                                tint = CyberMint,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                        Text(
                            text = "${uiState.bluetoothStatus.deviceLabel} • ${uiState.voiceIntervalMeters}m updates",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (uiState.bluetoothStatus.isBluetoothConnected) CyberMint else InkSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                // Quick Language Chip
                Surface(
                    onClick = onCycleLanguage,
                    shape = RoundedCornerShape(10.dp),
                    color = NeonVoltContainer,
                    border = BorderStroke(1.dp, NeonVolt.copy(alpha = 0.6f)),
                    modifier = Modifier.testTag("voice_sheet_lang_btn")
                ) {
                    Text(
                        text = uiState.settings.language.shortBadge,
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = NeonVolt,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                    )
                }

                Spacer(modifier = Modifier.width(6.dp))

                IconButton(
                    onClick = onToggleMute,
                    modifier = Modifier.testTag("voice_sheet_mute_btn")
                ) {
                    Icon(
                        imageVector = if (uiState.settings.isMuted) {
                            Icons.AutoMirrored.Rounded.VolumeOff
                        } else {
                            Icons.AutoMirrored.Rounded.VolumeUp
                        },
                        contentDescription = stringResource(R.string.cd_voice_mute),
                        tint = if (uiState.settings.isMuted) CrimsonStop else InkWhite
                    )
                }

                IconButton(
                    onClick = { showSettingsDialog = true },
                    modifier = Modifier.testTag("voice_sheet_settings_btn")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Tune,
                        contentDescription = stringResource(R.string.cd_voice_settings),
                        tint = CyberMint
                    )
                }

                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("voice_sheet_close_btn")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Close voice assistant",
                        tint = InkSecondary
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Live Audio Waveform + Partial Transcript Panel
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                color = ObsidianVoid,
                border = BorderStroke(
                    1.dp,
                    when {
                        uiState.isListening -> NeonVolt
                        uiState.isSpeaking -> CyberMint
                        else -> SurfaceStroke
                    }
                )
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    VoiceWaveformCanvas(
                        isListening = uiState.isListening,
                        isSpeaking = uiState.isSpeaking,
                        micLevel = uiState.micLevel,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(38.dp)
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = when {
                            uiState.partialTranscript.isNotBlank() -> "\"${uiState.partialTranscript}\""
                            uiState.isAiThinking -> "AI Coach crafting personalized reply..."
                            uiState.isSpeaking -> "Speaking reply..."
                            else -> uiState.statusHint
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = if (uiState.partialTranscript.isNotBlank()) NeonVolt else InkSecondary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            if (micDeniedOnce && !uiState.hasMicPermission) {
                Spacer(modifier = Modifier.height(8.dp))
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = AmberContainer,
                    border = BorderStroke(1.dp, AmberFlame.copy(alpha = 0.5f))
                ) {
                    Text(
                        text = stringResource(R.string.permission_mic_rationale),
                        style = MaterialTheme.typography.bodySmall,
                        color = AmberFlame,
                        modifier = Modifier.padding(10.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Conversation Transcript
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 120.dp, max = 230.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(vertical = 4.dp)
            ) {
                items(uiState.messages, key = { it.id }) { msg ->
                    VoiceMessageBubble(message = msg)
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Quick Bilingual Suggestion Chips
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(horizontal = 2.dp)
            ) {
                items(quickCommands) { cmd ->
                    Surface(
                        onClick = { onSubmitTextCommand(cmd) },
                        shape = RoundedCornerShape(20.dp),
                        color = ElevatedCard,
                        border = BorderStroke(1.dp, SurfaceStroke)
                    ) {
                        Text(
                            text = cmd,
                            style = MaterialTheme.typography.labelSmall,
                            color = InkWhite,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Mic Orb + Clear Chat Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                IconButton(
                    onClick = onClearChat,
                    modifier = Modifier.testTag("voice_clear_chat_btn")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.DeleteSweep,
                        contentDescription = "Clear voice transcript",
                        tint = InkMuted
                    )
                }

                // Large Central Mic Button (automatically falls back to System Voice Dialog if inline service is unavailable)
                Button(
                    onClick = {
                        if (!uiState.hasMicPermission) {
                            micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                        } else if (uiState.inlineRecognizerUnavailable) {
                            launchSystemSpeechDialog()
                        } else {
                            onToggleListening()
                        }
                    },
                    modifier = Modifier
                        .height(56.dp)
                        .weight(1f)
                        .padding(horizontal = 8.dp)
                        .testTag("voice_primary_mic_btn"),
                    shape = RoundedCornerShape(28.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (uiState.isListening) CrimsonStop else NeonVolt,
                        contentColor = if (uiState.isListening) InkWhite else OnNeonDark
                    )
                ) {
                    Icon(
                        imageVector = when {
                            !uiState.hasMicPermission -> Icons.Rounded.MicOff
                            uiState.isListening -> Icons.Rounded.Stop
                            else -> Icons.Rounded.Mic
                        },
                        contentDescription = stringResource(R.string.cd_voice_mic),
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = when {
                            !uiState.hasMicPermission -> "ENABLE MICROPHONE"
                            uiState.isListening -> "STOP LISTENING"
                            else -> "TAP TO SPEAK (EN / हिन्दी)"
                        },
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontFamily = ChakraPetchFontFamily,
                            fontWeight = FontWeight.Bold
                        )
                    )
                }

                // Always-available System Voice Dialog fallback button (48dp touch target)
                Surface(
                    onClick = {
                        if (!uiState.hasMicPermission) {
                            micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                        } else {
                            launchSystemSpeechDialog()
                        }
                    },
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("voice_system_dialog_btn"),
                    shape = CircleShape,
                    color = CyberMintContainer,
                    border = BorderStroke(1.dp, CyberMint.copy(alpha = 0.6f))
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.RecordVoiceOver,
                            contentDescription = "Open Android System Voice Input",
                            tint = CyberMint,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Compact Typed Fallback Command Bar (useful when mic unavailable or in quiet places)
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = textCommand,
                    onValueChange = { textCommand = it },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("voice_text_command_input"),
                    placeholder = {
                        Text(
                            text = "Or type Hindi/English command...",
                            style = MaterialTheme.typography.bodySmall,
                            color = InkMuted
                        )
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = NeonVolt,
                        unfocusedBorderColor = SurfaceStroke,
                        focusedTextColor = InkWhite,
                        unfocusedTextColor = InkWhite,
                        cursorColor = NeonVolt,
                        focusedContainerColor = ObsidianVoid,
                        unfocusedContainerColor = ObsidianVoid
                    ),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                    keyboardActions = KeyboardActions(
                        onSend = {
                            if (textCommand.isNotBlank()) {
                                onSubmitTextCommand(textCommand)
                                textCommand = ""
                            }
                        }
                    )
                )
                Surface(
                    onClick = {
                        if (textCommand.isNotBlank()) {
                            onSubmitTextCommand(textCommand)
                            textCommand = ""
                        }
                    },
                    modifier = Modifier
                        .size(50.dp)
                        .testTag("voice_text_command_send"),
                    shape = RoundedCornerShape(14.dp),
                    color = NeonVoltContainer,
                    border = BorderStroke(1.dp, NeonVolt)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.Send,
                            contentDescription = "Send voice command",
                            tint = NeonVolt,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }
    }

    if (showSettingsDialog) {
        VoiceSettingsDialog(
            settings = uiState.settings,
            voiceIntervalMeters = uiState.voiceIntervalMeters,
            bluetoothStatus = uiState.bluetoothStatus,
            hasMicPermission = uiState.hasMicPermission,
            hasForegroundLocation = uiState.hasForegroundLocation,
            hasBackgroundLocation = uiState.hasBackgroundLocation,
            onRefreshPermissions = onRefreshPermissions,
            onTestVoice = onTestVoice,
            onSave = onSaveSettings,
            onDismiss = { showSettingsDialog = false }
        )
    }
}

@Composable
private fun VoiceMessageBubble(message: VoiceChatMessage) {
    val badgeColor = when (message.source) {
        VoiceMessageSource.USER -> NeonVolt
        VoiceMessageSource.OFFLINE_COMMAND -> NeonVolt
        VoiceMessageSource.LIVE_TELEMETRY -> CyberMint
        VoiceMessageSource.SETTINGS_UPDATED -> AmberFlame
        VoiceMessageSource.AI_COACH -> CyberMint
        VoiceMessageSource.SYSTEM -> InkMuted
    }
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = if (message.isUser) Arrangement.End else Arrangement.Start
    ) {
        Surface(
            modifier = Modifier.fillMaxWidth(0.9f),
            shape = RoundedCornerShape(
                topStart = 14.dp,
                topEnd = 14.dp,
                bottomStart = if (message.isUser) 14.dp else 4.dp,
                bottomEnd = if (message.isUser) 4.dp else 14.dp
            ),
            color = if (message.isUser) NeonVoltContainer else ElevatedCard,
            border = BorderStroke(
                1.dp,
                if (message.isUser) NeonVolt.copy(alpha = 0.5f) else SurfaceStroke
            )
        ) {
            Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp)) {
                Text(
                    text = message.source.badge.uppercase(),
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold
                    ),
                    color = badgeColor
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = message.text,
                    style = MaterialTheme.typography.bodyMedium,
                    color = InkWhite
                )
            }
        }
    }
}

@Composable
private fun VoiceWaveformCanvas(
    isListening: Boolean,
    isSpeaking: Boolean,
    micLevel: Float,
    modifier: Modifier = Modifier
) {
    val infiniteTransition = rememberInfiniteTransition(label = "waveform")
    val phase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = (2.0 * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(1100, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "wave_phase"
    )

    val barColor = when {
        isListening -> NeonVolt
        isSpeaking -> CyberMint
        else -> InkMuted.copy(alpha = 0.5f)
    }

    Canvas(modifier = modifier) {
        val barCount = 24
        val gap = 6.dp.toPx()
        val totalGap = gap * (barCount - 1)
        val barWidth = ((size.width - totalGap) / barCount).coerceAtLeast(3.dp.toPx())
        val centerY = size.height / 2f

        for (i in 0 until barCount) {
            val normalizedPos = abs((i - barCount / 2f) / (barCount / 2f))
            val envelope = 1f - (normalizedPos * 0.65f)
            val amplitude = when {
                isListening -> {
                    val dynamicBoost = 0.25f + (micLevel * 0.75f)
                    val wave = (0.5f + 0.5f * sin(phase + i * 0.55f))
                    (0.18f + wave * dynamicBoost * envelope).coerceIn(0.14f, 0.96f)
                }
                isSpeaking -> {
                    val wave = (0.5f + 0.5f * sin(phase * 1.4f + i * 0.45f))
                    (0.20f + wave * 0.65f * envelope).coerceIn(0.15f, 0.9f)
                }
                else -> 0.16f + (0.06f * envelope)
            }

            val barHeight = size.height * amplitude
            val x = i * (barWidth + gap)
            drawRoundRect(
                brush = Brush.verticalGradient(
                    colors = listOf(barColor, barColor.copy(alpha = 0.55f))
                ),
                topLeft = Offset(x, centerY - barHeight / 2f),
                size = Size(barWidth, barHeight),
                cornerRadius = CornerRadius(barWidth / 2f, barWidth / 2f)
            )
        }
    }
}
