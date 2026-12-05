package com.example.ui.components

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.BluetoothAudio
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.R
import com.example.model.BluetoothAudioStatus
import com.example.model.VoiceActivationMode
import com.example.model.VoiceAssistantSettings
import com.example.model.VoiceLanguage
import com.example.ui.theme.AmberContainer
import com.example.ui.theme.AmberFlame
import com.example.ui.theme.CarbonSurface
import com.example.ui.theme.ChakraPetchFontFamily
import com.example.ui.theme.CyberMint
import com.example.ui.theme.CyberMintContainer
import com.example.ui.theme.ElevatedCard
import com.example.ui.theme.ElevatedCardHigh
import com.example.ui.theme.InkMuted
import com.example.ui.theme.InkSecondary
import com.example.ui.theme.InkWhite
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.NeonVolt
import com.example.ui.theme.NeonVoltContainer
import com.example.ui.theme.OnNeonDark
import com.example.ui.theme.SurfaceStroke
import java.util.Locale

@Composable
fun VoiceSettingsDialog(
    settings: VoiceAssistantSettings,
    voiceIntervalMeters: Int,
    bluetoothStatus: BluetoothAudioStatus,
    hasMicPermission: Boolean,
    hasForegroundLocation: Boolean,
    hasBackgroundLocation: Boolean,
    onRefreshPermissions: () -> Unit,
    onTestVoice: () -> Unit,
    onSave: (VoiceAssistantSettings, Int) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current

    var language by remember(settings) { mutableStateOf(settings.language) }
    var activationMode by remember(settings) { mutableStateOf(settings.activationMode) }
    var speechRate by remember(settings) { mutableFloatStateOf(settings.speechRate) }
    var pitch by remember(settings) { mutableFloatStateOf(settings.pitch) }
    var volume by remember(settings) { mutableFloatStateOf(settings.volume) }
    var isMuted by remember(settings) { mutableStateOf(settings.isMuted) }
    var btRouting by remember(settings) { mutableStateOf(settings.bluetoothAudioRouting) }
    var screenOffUpdates by remember(settings) { mutableStateOf(settings.backgroundScreenOffAnnouncements) }
    var preferOffline by remember(settings) { mutableStateOf(settings.preferOfflineRecognition) }
    var aiChatEnabled by remember(settings) { mutableStateOf(settings.aiConversationEnabled) }
    var intervalMeters by remember(voiceIntervalMeters) { mutableIntStateOf(voiceIntervalMeters) }

    val micPermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { onRefreshPermissions() }

    val fgLocationLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { onRefreshPermissions() }

    val bgLocationLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { onRefreshPermissions() }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 20.dp),
            shape = RoundedCornerShape(24.dp),
            color = CarbonSurface,
            border = BorderStroke(1.dp, SurfaceStroke)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.RecordVoiceOver,
                            contentDescription = null,
                            tint = NeonVolt,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "VOICE & AUDIO SETTINGS",
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontFamily = ChakraPetchFontFamily,
                                fontWeight = FontWeight.Bold
                            ),
                            color = InkWhite
                        )
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("voice_settings_close")
                    ) {
                        Icon(Icons.Rounded.Close, contentDescription = "Close settings", tint = InkSecondary)
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 500.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    // Bluetooth Audio Detection Banner
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = if (bluetoothStatus.isBluetoothConnected) CyberMintContainer else ElevatedCard,
                        border = BorderStroke(
                            1.dp,
                            if (bluetoothStatus.isBluetoothConnected) CyberMint.copy(alpha = 0.5f) else SurfaceStroke
                        )
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(
                                    imageVector = if (bluetoothStatus.isBluetoothConnected) {
                                        Icons.Rounded.BluetoothAudio
                                    } else {
                                        Icons.Rounded.Headphones
                                    },
                                    contentDescription = null,
                                    tint = if (bluetoothStatus.isBluetoothConnected) CyberMint else InkSecondary,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Column {
                                    Text(
                                        text = bluetoothStatus.deviceLabel,
                                        style = MaterialTheme.typography.labelLarge,
                                        color = InkWhite
                                    )
                                    Text(
                                        text = if (bluetoothStatus.isBluetoothConnected) {
                                            "Earphones ready for hands-free voice updates"
                                        } else {
                                            "Connect Bluetooth earphones anytime for private audio"
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = InkSecondary
                                    )
                                }
                            }
                            OutlinedButton(
                                onClick = onRefreshPermissions,
                                border = BorderStroke(1.dp, SurfaceStroke),
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Text("Refresh", color = NeonVolt, style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }

                    // Language Selection
                    Text(
                        text = "VOICE LANGUAGE (HINDI / ENGLISH)",
                        style = MaterialTheme.typography.labelSmall,
                        color = InkMuted
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        VoiceLanguage.entries.forEach { lang ->
                            val selected = language == lang
                            Surface(
                                onClick = { language = lang },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("voice_lang_${lang.name.lowercase()}"),
                                shape = RoundedCornerShape(12.dp),
                                color = if (selected) NeonVoltContainer else ElevatedCard,
                                border = BorderStroke(1.dp, if (selected) NeonVolt else SurfaceStroke)
                            ) {
                                Column(
                                    modifier = Modifier.padding(vertical = 10.dp, horizontal = 6.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Text(
                                        text = lang.shortBadge,
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                        color = if (selected) NeonVolt else InkWhite
                                    )
                                    Text(
                                        text = when (lang) {
                                            VoiceLanguage.ENGLISH -> "English"
                                            VoiceLanguage.HINDI -> "हिन्दी"
                                            VoiceLanguage.BILINGUAL -> "Auto Both"
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        color = InkSecondary
                                    )
                                }
                            }
                        }
                    }

                    // Voice Activation Mode
                    Text(
                        text = "VOICE ACTIVATION MODE",
                        style = MaterialTheme.typography.labelSmall,
                        color = InkMuted
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        VoiceActivationMode.entries.forEach { mode ->
                            val selected = activationMode == mode
                            Surface(
                                onClick = { activationMode = mode },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("voice_mode_${mode.name.lowercase()}"),
                                shape = RoundedCornerShape(12.dp),
                                color = if (selected) NeonVoltContainer else ElevatedCard,
                                border = BorderStroke(1.dp, if (selected) NeonVolt else SurfaceStroke)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = mode.label,
                                            style = MaterialTheme.typography.labelLarge,
                                            color = if (selected) NeonVolt else InkWhite
                                        )
                                        Text(
                                            text = mode.subtitle,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = InkSecondary
                                        )
                                    }
                                    if (selected) {
                                        Icon(
                                            imageVector = Icons.Rounded.CheckCircle,
                                            contentDescription = "Selected",
                                            tint = NeonVolt,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Spoken Running Update Interval (500m vs 1KM)
                    Text(
                        text = "RUNNING VOICE UPDATE INTERVAL",
                        style = MaterialTheme.typography.labelSmall,
                        color = InkMuted
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf(500 to "Every 500 m", 1000 to "Every 1 KM").forEach { (meters, label) ->
                            val selected = intervalMeters == meters
                            Surface(
                                onClick = { intervalMeters = meters },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("voice_interval_$meters"),
                                shape = RoundedCornerShape(12.dp),
                                color = if (selected) CyberMintContainer else ElevatedCard,
                                border = BorderStroke(1.dp, if (selected) CyberMint else SurfaceStroke)
                            ) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (selected) CyberMint else InkWhite,
                                    modifier = Modifier.padding(vertical = 12.dp, horizontal = 10.dp)
                                )
                            }
                        }
                    }

                    // Speech Rate & Pitch Sliders
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = ElevatedCard,
                        border = BorderStroke(1.dp, SurfaceStroke)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("Voice Speed", style = MaterialTheme.typography.labelMedium, color = InkWhite)
                                Text(
                                    text = String.format(Locale.US, "%.2fx", speechRate),
                                    style = MaterialTheme.typography.labelMedium.copy(fontFamily = JetBrainsMonoFontFamily),
                                    color = NeonVolt
                                )
                            }
                            Slider(
                                value = speechRate,
                                onValueChange = { speechRate = it },
                                valueRange = 0.75f..1.40f,
                                colors = SliderDefaults.colors(
                                    thumbColor = NeonVolt,
                                    activeTrackColor = NeonVolt,
                                    inactiveTrackColor = SurfaceStroke
                                )
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("Voice Pitch", style = MaterialTheme.typography.labelMedium, color = InkWhite)
                                Text(
                                    text = String.format(Locale.US, "%.2f", pitch),
                                    style = MaterialTheme.typography.labelMedium.copy(fontFamily = JetBrainsMonoFontFamily),
                                    color = CyberMint
                                )
                            }
                            Slider(
                                value = pitch,
                                onValueChange = { pitch = it },
                                valueRange = 0.80f..1.30f,
                                colors = SliderDefaults.colors(
                                    thumbColor = CyberMint,
                                    activeTrackColor = CyberMint,
                                    inactiveTrackColor = SurfaceStroke
                                )
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("Voice Volume", style = MaterialTheme.typography.labelMedium, color = InkWhite)
                                Text(
                                    text = "${(volume * 100f).toInt()}%",
                                    style = MaterialTheme.typography.labelMedium.copy(fontFamily = JetBrainsMonoFontFamily),
                                    color = NeonVolt
                                )
                            }
                            Slider(
                                value = volume,
                                onValueChange = { volume = it },
                                valueRange = 0.15f..1.0f,
                                colors = SliderDefaults.colors(
                                    thumbColor = NeonVolt,
                                    activeTrackColor = NeonVolt,
                                    inactiveTrackColor = SurfaceStroke
                                )
                            )
                            OutlinedButton(
                                onClick = {
                                    onSave(
                                        VoiceAssistantSettings(
                                            language = language,
                                            speechRate = speechRate,
                                            pitch = pitch,
                                            volume = volume,
                                            isMuted = isMuted,
                                            bluetoothAudioRouting = btRouting,
                                            activationMode = activationMode,
                                            preferOfflineRecognition = preferOffline,
                                            aiConversationEnabled = aiChatEnabled,
                                            backgroundScreenOffAnnouncements = screenOffUpdates
                                        ),
                                        intervalMeters
                                    )
                                    onTestVoice()
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("voice_settings_test_btn"),
                                border = BorderStroke(1.dp, NeonVolt.copy(alpha = 0.6f)),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Icon(
                                    imageVector = if (isMuted) Icons.AutoMirrored.Rounded.VolumeOff else Icons.AutoMirrored.Rounded.VolumeUp,
                                    contentDescription = null,
                                    tint = NeonVolt,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("TEST VOICE SAMPLE", color = NeonVolt)
                            }
                        }
                    }

                    // Audio & Feature Toggles
                    VoiceToggleRow(
                        title = "Mute Voice Output",
                        subtitle = "Silence spoken replies and running audio cues",
                        checked = isMuted,
                        onCheckedChange = { isMuted = it },
                        testTag = "toggle_voice_mute"
                    )
                    VoiceToggleRow(
                        title = "Bluetooth Earphone Audio Routing",
                        subtitle = "Stream crisp voice updates over Bluetooth earphones",
                        checked = btRouting,
                        onCheckedChange = { btRouting = it },
                        testTag = "toggle_bt_routing"
                    )
                    VoiceToggleRow(
                        title = "Background Screen-Off Updates",
                        subtitle = "Keep announcing 500m / 1KM splits with screen off",
                        checked = screenOffUpdates,
                        onCheckedChange = { screenOffUpdates = it },
                        testTag = "toggle_screen_off_voice"
                    )
                    VoiceToggleRow(
                        title = "Natural AI Diet & Fitness Chat",
                        subtitle = "Answer open-ended nutrition & training questions via AI",
                        checked = aiChatEnabled,
                        onCheckedChange = { aiChatEnabled = it },
                        testTag = "toggle_ai_voice_chat"
                    )
                    VoiceToggleRow(
                        title = "Prefer On-Device Offline Speech",
                        subtitle = "Use device offline voice packs when available",
                        checked = preferOffline,
                        onCheckedChange = { preferOffline = it },
                        testTag = "toggle_offline_speech"
                    )

                    // Permissions Section (Microphone + Background GPS Location)
                    Text(
                        text = "MICROPHONE & BACKGROUND PERMISSIONS",
                        style = MaterialTheme.typography.labelSmall,
                        color = InkMuted
                    )
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = ElevatedCardHigh,
                        border = BorderStroke(1.dp, SurfaceStroke)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                    Icon(
                                        imageVector = Icons.Rounded.Mic,
                                        contentDescription = null,
                                        tint = if (hasMicPermission) NeonVolt else AmberFlame,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Column {
                                        Text("Microphone Access", style = MaterialTheme.typography.labelLarge, color = InkWhite)
                                        Text(
                                            text = if (hasMicPermission) "Granted for hands-free voice commands" else "Needed to hear voice commands",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = InkSecondary
                                        )
                                    }
                                }
                                if (!hasMicPermission) {
                                    OutlinedButton(
                                        onClick = { micPermLauncher.launch(Manifest.permission.RECORD_AUDIO) },
                                        border = BorderStroke(1.dp, NeonVolt),
                                        shape = RoundedCornerShape(10.dp)
                                    ) {
                                        Text("Allow", color = NeonVolt, style = MaterialTheme.typography.labelSmall)
                                    }
                                } else {
                                    Icon(Icons.Rounded.CheckCircle, contentDescription = "Granted", tint = NeonVolt)
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                    Icon(
                                        imageVector = Icons.Rounded.LocationOn,
                                        contentDescription = null,
                                        tint = if (hasBackgroundLocation) NeonVolt else AmberFlame,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Column {
                                        Text("Background GPS (Screen Off)", style = MaterialTheme.typography.labelLarge, color = InkWhite)
                                        Text(
                                            text = if (hasBackgroundLocation) {
                                                "Granted — screen-off GPS & voice updates active"
                                            } else {
                                                stringResource(R.string.permission_bg_location_rationale)
                                            },
                                            style = MaterialTheme.typography.bodySmall,
                                            color = InkSecondary
                                        )
                                    }
                                }
                                if (!hasBackgroundLocation) {
                                    Spacer(modifier = Modifier.width(6.dp))
                                    OutlinedButton(
                                        onClick = {
                                            if (!hasForegroundLocation) {
                                                fgLocationLauncher.launch(
                                                    arrayOf(
                                                        Manifest.permission.ACCESS_FINE_LOCATION,
                                                        Manifest.permission.ACCESS_COARSE_LOCATION
                                                    )
                                                )
                                            } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                                                bgLocationLauncher.launch(Manifest.permission.ACCESS_BACKGROUND_LOCATION)
                                            } else {
                                                val intent = Intent(
                                                    Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                                                    Uri.fromParts("package", context.packageName, null)
                                                )
                                                context.startActivity(intent)
                                            }
                                        },
                                        border = BorderStroke(1.dp, AmberFlame),
                                        shape = RoundedCornerShape(10.dp),
                                        modifier = Modifier.testTag("grant_bg_location_btn")
                                    ) {
                                        Text(
                                            text = if (!hasForegroundLocation) "GPS" else "Allow",
                                            color = AmberFlame,
                                            style = MaterialTheme.typography.labelSmall
                                        )
                                    }
                                } else {
                                    Icon(Icons.Rounded.CheckCircle, contentDescription = "Granted", tint = NeonVolt)
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                Button(
                    onClick = {
                        onSave(
                            VoiceAssistantSettings(
                                language = language,
                                speechRate = speechRate,
                                pitch = pitch,
                                volume = volume,
                                isMuted = isMuted,
                                bluetoothAudioRouting = btRouting,
                                activationMode = activationMode,
                                preferOfflineRecognition = preferOffline,
                                aiConversationEnabled = aiChatEnabled,
                                backgroundScreenOffAnnouncements = screenOffUpdates
                            ),
                            intervalMeters
                        )
                        onDismiss()
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("voice_settings_save_btn"),
                    colors = ButtonDefaults.buttonColors(containerColor = NeonVolt, contentColor = OnNeonDark),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Text(
                        text = "SAVE VOICE SETTINGS",
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontFamily = ChakraPetchFontFamily,
                            fontWeight = FontWeight.Bold
                        )
                    )
                }
            }
        }
    }
}

@Composable
private fun VoiceToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = ElevatedCard,
        border = BorderStroke(1.dp, SurfaceStroke)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
                Text(title, style = MaterialTheme.typography.labelLarge, color = InkWhite)
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = InkSecondary)
            }
            Switch(
                checked = checked,
                onCheckedChange = onCheckedChange,
                modifier = Modifier.testTag(testTag),
                colors = SwitchDefaults.colors(
                    checkedThumbColor = OnNeonDark,
                    checkedTrackColor = NeonVolt,
                    uncheckedThumbColor = InkMuted,
                    uncheckedTrackColor = ElevatedCardHigh
                )
            )
        }
    }
}
