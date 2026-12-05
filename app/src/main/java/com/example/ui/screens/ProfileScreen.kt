package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.BatterySaver
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MonitorWeight
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.example.R
import com.example.model.RoutePoint
import com.example.model.RunMetricsCalculator
import com.example.model.UserProfile
import com.example.ui.components.CoachAvatarBadge
import com.example.ui.components.EmergencySosDialog
import com.example.ui.components.NeonCard
import com.example.ui.theme.AmberFlame
import com.example.ui.theme.ChakraPetchFontFamily
import com.example.ui.theme.CrimsonContainer
import com.example.ui.theme.CrimsonStop
import com.example.ui.theme.CyberMint
import com.example.ui.theme.CyberMintContainer
import com.example.ui.theme.ElevatedCardHigh
import com.example.ui.theme.InkMuted
import com.example.ui.theme.InkSecondary
import com.example.ui.theme.InkWhite
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.NeonVolt
import com.example.ui.theme.NeonVoltContainer
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.OnNeonDark
import com.example.ui.theme.SurfaceStroke
import java.util.Locale
import kotlin.math.roundToInt

@Composable
fun ProfileScreen(
    profile: UserProfile,
    totalRunsCount: Int,
    lastKnownLocation: RoutePoint?,
    onUpdateRunnerName: (String) -> Unit,
    onUpdateBodyMetrics: (Double, Double) -> Unit,
    onUpdateDailyGoal: (Double) -> Unit,
    onToggleVoice: (Boolean) -> Unit,
    onUpdateVoiceIntervalMeters: (Int) -> Unit,
    onTestVoice: () -> Unit,
    onOpenVoiceAssistant: () -> Unit = {},
    onToggleBatterySaver: (Boolean) -> Unit,
    onUpdateHydrationSettings: (Int, Boolean, Int) -> Unit,
    onUpdateSosSettings: (String, String, Boolean) -> Unit,
    buildSosMessage: (Boolean) -> String,
    onExportCsvSave: () -> Unit,
    onExportCsvShare: () -> Unit,
    onExportPdfSave: () -> Unit,
    onExportPdfShare: () -> Unit,
    onPickCoachAvatar: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var nameDraft by remember(profile.runnerName) { mutableStateOf(profile.runnerName) }
    var weightDraft by remember(profile.weightKg) { mutableDoubleStateOf(profile.weightKg) }
    var heightDraft by remember(profile.heightCm) { mutableDoubleStateOf(profile.heightCm) }
    var goalDraft by remember(profile.dailyGoalKm) { mutableDoubleStateOf(profile.dailyGoalKm) }

    var waterGoalDraft by remember(profile.dailyWaterGoalMl) { mutableIntStateOf(profile.dailyWaterGoalMl) }
    var hydrationReminderDraft by remember(profile.hydrationRemindersEnabled) { mutableStateOf(profile.hydrationRemindersEnabled) }
    var hydrationIntervalDraft by remember(profile.hydrationReminderIntervalMin) { mutableIntStateOf(profile.hydrationReminderIntervalMin) }

    var sosNameDraft by remember(profile.sosContactName) { mutableStateOf(profile.sosContactName) }
    var sosPhoneDraft by remember(profile.sosContactPhone) { mutableStateOf(profile.sosContactPhone) }
    var sosIncludeLocDraft by remember(profile.sosIncludeLiveLocation) { mutableStateOf(profile.sosIncludeLiveLocation) }
    var showSosDialog by remember { mutableStateOf(false) }

    val notifPermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            hydrationReminderDraft = true
            onUpdateHydrationSettings(waterGoalDraft, true, hydrationIntervalDraft)
        }
    }

    val preview5kCalories = RunMetricsCalculator.calculateCalories(
        distanceMeters = 5000.0,
        durationMillis = 30 * 60 * 1000L,
        weightKg = weightDraft,
        heightCm = heightDraft
    )

    val liveProfile = profile.copy(weightKg = weightDraft, heightCm = heightDraft)

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(ObsidianVoid),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 640.dp)
                .statusBarsPadding(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Athlete & Official Coach Profile Header
            item {
                NeonCard(accentBorder = true, modifier = Modifier.fillMaxWidth()) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        CoachAvatarBadge(
                            avatarPath = profile.coachAvatarPath,
                            size = 76.dp,
                            showEditBadge = true,
                            onClick = onPickCoachAvatar,
                            modifier = Modifier.testTag("profile_coach_avatar_badge")
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "OFFICIAL GA FITNESS COACH",
                                style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.4.sp),
                                color = NeonVolt
                            )
                            Text(
                                text = profile.runnerName,
                                style = MaterialTheme.typography.headlineMedium,
                                color = InkWhite
                            )
                            Text(
                                text = "BMI ${String.format(Locale.US, "%.1f", liveProfile.bmi)} • ${liveProfile.bmiCategory}",
                                style = MaterialTheme.typography.bodySmall,
                                color = CyberMint
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    OutlinedButton(
                        onClick = onPickCoachAvatar,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, NeonVolt.copy(alpha = 0.6f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("pick_coach_photo_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CameraAlt,
                            contentDescription = null,
                            tint = NeonVolt,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (profile.coachAvatarPath.isBlank()) {
                                "Set Official Coach Photo (Gaurav Agnihotri)"
                            } else {
                                "Update Official Coach Photo"
                            },
                            color = NeonVolt,
                            fontWeight = FontWeight.SemiBold
                        )
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = nameDraft,
                            onValueChange = { nameDraft = it },
                            label = { Text("Athlete Name") },
                            singleLine = true,
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = NeonVolt,
                                unfocusedBorderColor = SurfaceStroke,
                                focusedLabelColor = NeonVolt,
                                unfocusedLabelColor = InkMuted,
                                focusedTextColor = InkWhite,
                                unfocusedTextColor = InkWhite,
                                cursorColor = NeonVolt
                            ),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("profile_name_input")
                        )
                        Button(
                            onClick = { onUpdateRunnerName(nameDraft) },
                            colors = ButtonDefaults.buttonColors(containerColor = NeonVolt, contentColor = OnNeonDark),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .height(54.dp)
                                .testTag("profile_save_name_button")
                        ) { Text("SAVE", style = MaterialTheme.typography.labelLarge) }
                    }
                }
            }

            // Body Weight & Height Settings (Calorie Estimation)
            item {
                NeonCard(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Rounded.MonitorWeight, contentDescription = null, tint = NeonVolt, modifier = Modifier.size(20.dp))
                        Column {
                            Text(
                                text = "BODY METRICS & CALORIES",
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontFamily = ChakraPetchFontFamily,
                                    letterSpacing = 1.sp
                                ),
                                color = InkWhite
                            )
                            Text(
                                text = "Used to calculate accurate running calorie expenditure",
                                style = MaterialTheme.typography.bodySmall,
                                color = InkSecondary
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    MetricStepperRow(
                        label = "Body Weight",
                        valueText = "${String.format(Locale.US, "%.1f", weightDraft)} kg",
                        onDecrement = { weightDraft = (weightDraft - 0.5).coerceAtLeast(30.0) },
                        onIncrement = { weightDraft = (weightDraft + 0.5).coerceAtMost(200.0) }
                    )
                    Slider(
                        value = weightDraft.toFloat(),
                        onValueChange = { weightDraft = (it * 2f).roundToInt() / 2.0 },
                        valueRange = 35f..160f,
                        colors = SliderDefaults.colors(
                            thumbColor = NeonVolt,
                            activeTrackColor = NeonVolt,
                            inactiveTrackColor = SurfaceStroke
                        )
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    MetricStepperRow(
                        label = "Height",
                        valueText = "${heightDraft.roundToInt()} cm",
                        onDecrement = { heightDraft = (heightDraft - 1.0).coerceAtLeast(110.0) },
                        onIncrement = { heightDraft = (heightDraft + 1.0).coerceAtMost(230.0) }
                    )
                    Slider(
                        value = heightDraft.toFloat(),
                        onValueChange = { heightDraft = it.roundToInt().toDouble() },
                        valueRange = 130f..220f,
                        colors = SliderDefaults.colors(
                            thumbColor = CyberMint,
                            activeTrackColor = CyberMint,
                            inactiveTrackColor = SurfaceStroke
                        )
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = ElevatedCardHigh,
                        border = BorderStroke(1.dp, SurfaceStroke),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Est. burn per 5 KM run", style = MaterialTheme.typography.bodySmall, color = InkSecondary)
                            Text(
                                text = "~${RunMetricsCalculator.formatCalories(preview5kCalories)} kcal",
                                style = MaterialTheme.typography.titleSmall.copy(
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = AmberFlame
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    Button(
                        onClick = { onUpdateBodyMetrics(weightDraft, heightDraft) },
                        colors = ButtonDefaults.buttonColors(containerColor = NeonVolt, contentColor = OnNeonDark),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("save_body_metrics_button")
                    ) { Text("SAVE BODY SETTINGS", style = MaterialTheme.typography.labelLarge) }
                }
            }

            // Daily Distance Goal
            item {
                NeonCard(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Rounded.Flag, contentDescription = null, tint = NeonVolt, modifier = Modifier.size(20.dp))
                            Text(
                                text = "DAILY DISTANCE GOAL",
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontFamily = ChakraPetchFontFamily,
                                    letterSpacing = 1.sp
                                ),
                                color = InkWhite
                            )
                        }
                        Text(
                            text = "${String.format(Locale.US, "%.1f", goalDraft)} km",
                            style = MaterialTheme.typography.titleLarge.copy(
                                fontFamily = JetBrainsMonoFontFamily,
                                fontWeight = FontWeight.Bold
                            ),
                            color = NeonVolt
                        )
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    Slider(
                        value = goalDraft.toFloat(),
                        onValueChange = { goalDraft = (it * 2f).roundToInt() / 2.0 },
                        onValueChangeFinished = { onUpdateDailyGoal(goalDraft) },
                        valueRange = 1f..30f,
                        colors = SliderDefaults.colors(
                            thumbColor = NeonVolt,
                            activeTrackColor = NeonVolt,
                            inactiveTrackColor = SurfaceStroke
                        ),
                        modifier = Modifier.testTag("daily_goal_slider")
                    )
                    Text(
                        text = "Slide to adjust your daily running target (1.0 – 30.0 km)",
                        style = MaterialTheme.typography.bodySmall,
                        color = InkMuted
                    )
                }
            }

            // Smart Voice Coach (500m / 1KM) & Battery GPS Settings
            item {
                NeonCard(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = "SMART VOICE COACH & GPS",
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontFamily = ChakraPetchFontFamily,
                            letterSpacing = 1.sp
                        ),
                        color = InkWhite
                    )

                    Spacer(modifier = Modifier.height(14.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            modifier = Modifier.weight(1f),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.VolumeUp, contentDescription = null, tint = NeonVolt)
                            Column {
                                Text("Smart Voice Coaching", style = MaterialTheme.typography.titleSmall, color = InkWhite)
                                Text(
                                    text = "Spoken pacing feedback, time & elevation cues",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = InkSecondary
                                )
                            }
                        }
                        Switch(
                            checked = profile.voiceAnnouncementsEnabled,
                            onCheckedChange = onToggleVoice,
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = OnNeonDark,
                                checkedTrackColor = NeonVolt,
                                uncheckedThumbColor = InkMuted,
                                uncheckedTrackColor = ObsidianVoid
                            ),
                            modifier = Modifier.testTag("profile_voice_switch")
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    // Voice Update Distance Selector: 500m vs 1KM
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(ObsidianVoid)
                            .border(1.dp, SurfaceStroke, RoundedCornerShape(12.dp))
                            .padding(4.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        listOf(500 to "Every 500 m", 1000 to "Every 1 KM").forEach { (meters, label) ->
                            val selected = profile.voiceIntervalMeters == meters
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(if (selected) NeonVolt else Color.Transparent)
                                    .clickable { onUpdateVoiceIntervalMeters(meters) }
                                    .padding(vertical = 9.dp)
                                    .testTag("voice_interval_$meters"),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = if (selected) OnNeonDark else InkSecondary
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    OutlinedButton(
                        onClick = onTestVoice,
                        border = BorderStroke(1.dp, NeonVolt.copy(alpha = 0.45f)),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("test_voice_button")
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.VolumeUp, contentDescription = null, tint = NeonVolt, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("TEST VOICE ANNOUNCEMENT", color = NeonVolt, style = MaterialTheme.typography.labelLarge)
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    Button(
                        onClick = onOpenVoiceAssistant,
                        colors = ButtonDefaults.buttonColors(containerColor = NeonVoltContainer, contentColor = NeonVolt),
                        border = BorderStroke(1.dp, NeonVolt),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("profile_open_voice_assistant_btn")
                    ) {
                        Icon(Icons.Rounded.Mic, contentDescription = null, tint = NeonVolt, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("GA VOICE ASSISTANT & HINDI/BT SETTINGS", color = NeonVolt, style = MaterialTheme.typography.labelLarge)
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            modifier = Modifier.weight(1f),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(Icons.Rounded.BatterySaver, contentDescription = null, tint = CyberMint)
                            Column {
                                Text("Battery-Saver GPS Mode", style = MaterialTheme.typography.titleSmall, color = InkWhite)
                                Text(
                                    text = if (profile.batterySaverGps) "Balanced GPS (4s interval) for ultra-long runs"
                                    else "High Accuracy GPS (2s interval, best precision)",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = InkSecondary
                                )
                            }
                        }
                        Switch(
                            checked = profile.batterySaverGps,
                            onCheckedChange = onToggleBatterySaver,
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = OnNeonDark,
                                checkedTrackColor = CyberMint,
                                uncheckedThumbColor = InkMuted,
                                uncheckedTrackColor = ObsidianVoid
                            ),
                            modifier = Modifier.testTag("profile_battery_gps_switch")
                        )
                    }
                }
            }

            // Hydration Goal & Periodic Reminders
            item {
                NeonCard(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Rounded.WaterDrop, contentDescription = null, tint = CyberMint, modifier = Modifier.size(20.dp))
                            Text(
                                text = "HYDRATION REMINDERS",
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontFamily = ChakraPetchFontFamily,
                                    letterSpacing = 1.sp
                                ),
                                color = InkWhite
                            )
                        }
                        Text(
                            text = "$waterGoalDraft ml",
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontFamily = JetBrainsMonoFontFamily,
                                fontWeight = FontWeight.Bold
                            ),
                            color = CyberMint
                        )
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    Slider(
                        value = waterGoalDraft.toFloat(),
                        onValueChange = { waterGoalDraft = ((it / 250f).roundToInt() * 250).coerceIn(1000, 5000) },
                        onValueChangeFinished = {
                            onUpdateHydrationSettings(waterGoalDraft, hydrationReminderDraft, hydrationIntervalDraft)
                        },
                        valueRange = 1000f..5000f,
                        colors = SliderDefaults.colors(
                            thumbColor = CyberMint,
                            activeTrackColor = CyberMint,
                            inactiveTrackColor = SurfaceStroke
                        )
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Periodic Water Reminders", style = MaterialTheme.typography.titleSmall, color = InkWhite)
                            Text("Offline notification alerts to keep hydrated", style = MaterialTheme.typography.bodySmall, color = InkSecondary)
                        }
                        Switch(
                            checked = hydrationReminderDraft,
                            onCheckedChange = { wantEnable ->
                                if (wantEnable && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                    val granted = ContextCompat.checkSelfPermission(
                                        context,
                                        Manifest.permission.POST_NOTIFICATIONS
                                    ) == PackageManager.PERMISSION_GRANTED
                                    if (!granted) {
                                        notifPermLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                        return@Switch
                                    }
                                }
                                hydrationReminderDraft = wantEnable
                                onUpdateHydrationSettings(waterGoalDraft, wantEnable, hydrationIntervalDraft)
                            },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = OnNeonDark,
                                checkedTrackColor = CyberMint
                            ),
                            modifier = Modifier.testTag("hydration_reminder_switch")
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf(45, 60, 90, 120).forEach { mins ->
                            val selected = hydrationIntervalDraft == mins
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(if (selected) CyberMintContainer else ObsidianVoid)
                                    .border(1.dp, if (selected) CyberMint else SurfaceStroke, RoundedCornerShape(10.dp))
                                    .clickable {
                                        hydrationIntervalDraft = mins
                                        onUpdateHydrationSettings(waterGoalDraft, hydrationReminderDraft, mins)
                                    }
                                    .padding(vertical = 8.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "${mins}m",
                                    style = MaterialTheme.typography.labelMedium.copy(fontFamily = JetBrainsMonoFontFamily),
                                    color = if (selected) CyberMint else InkSecondary
                                )
                            }
                        }
                    }
                }
            }

            // Emergency SOS Contact & Live Location Card
            item {
                NeonCard(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Rounded.Warning, contentDescription = null, tint = CrimsonStop, modifier = Modifier.size(20.dp))
                        Text(
                            text = "EMERGENCY SOS SAFETY",
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontFamily = ChakraPetchFontFamily,
                                letterSpacing = 1.sp
                            ),
                            color = InkWhite
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    OutlinedTextField(
                        value = sosNameDraft,
                        onValueChange = { sosNameDraft = it },
                        label = { Text("Emergency Contact Name") },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = CrimsonStop,
                            unfocusedBorderColor = SurfaceStroke,
                            focusedTextColor = InkWhite,
                            unfocusedTextColor = InkWhite
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("sos_contact_name_input")
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    OutlinedTextField(
                        value = sosPhoneDraft,
                        onValueChange = { sosPhoneDraft = it },
                        label = { Text("Emergency Phone Number") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = CrimsonStop,
                            unfocusedBorderColor = SurfaceStroke,
                            focusedTextColor = InkWhite,
                            unfocusedTextColor = InkWhite
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("sos_contact_phone_input")
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Include Live GPS Location", style = MaterialTheme.typography.titleSmall, color = InkWhite)
                            Text("Attach live coordinates & map link to SOS alerts", style = MaterialTheme.typography.bodySmall, color = InkSecondary)
                        }
                        Switch(
                            checked = sosIncludeLocDraft,
                            onCheckedChange = { sosIncludeLocDraft = it },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = OnNeonDark,
                                checkedTrackColor = NeonVolt
                            )
                        )
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = { onUpdateSosSettings(sosNameDraft, sosPhoneDraft, sosIncludeLocDraft) },
                            colors = ButtonDefaults.buttonColors(containerColor = NeonVolt, contentColor = OnNeonDark),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("save_sos_settings_button")
                        ) { Text("SAVE SOS", style = MaterialTheme.typography.labelLarge) }

                        Button(
                            onClick = { showSosDialog = true },
                            colors = ButtonDefaults.buttonColors(containerColor = CrimsonContainer, contentColor = CrimsonStop),
                            border = BorderStroke(1.dp, CrimsonStop.copy(alpha = 0.6f)),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("profile_trigger_sos_button")
                        ) { Text("TRIGGER SOS", style = MaterialTheme.typography.labelLarge) }
                    }
                }
            }

            // Export CSV & Detailed PDF Reports + Privacy Panel
            item {
                NeonCard(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Rounded.Shield, contentDescription = null, tint = NeonVolt, modifier = Modifier.size(20.dp))
                        Text(
                            text = "DATA PRIVACY & REPORTS",
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontFamily = ChakraPetchFontFamily,
                                letterSpacing = 1.sp
                            ),
                            color = InkWhite
                        )
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    Text(
                        text = "Your $totalRunsCount tracked run${if (totalRunsCount == 1) "" else "s"}, routes, hydration logs, and SOS settings are stored 100% offline and privately on this device.",
                        style = MaterialTheme.typography.bodySmall,
                        color = InkSecondary
                    )

                    Spacer(modifier = Modifier.height(14.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = onExportPdfSave,
                            colors = ButtonDefaults.buttonColors(containerColor = CyberMintContainer, contentColor = CyberMint),
                            border = BorderStroke(1.dp, CyberMint.copy(alpha = 0.55f)),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("profile_export_pdf_button")
                        ) {
                            Icon(Icons.Rounded.PictureAsPdf, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("SAVE PDF", style = MaterialTheme.typography.labelLarge)
                        }

                        OutlinedButton(
                            onClick = onExportPdfShare,
                            border = BorderStroke(1.dp, SurfaceStroke),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("profile_share_pdf_button")
                        ) {
                            Icon(Icons.Rounded.Share, contentDescription = null, tint = InkWhite, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("SHARE PDF", color = InkWhite, style = MaterialTheme.typography.labelLarge)
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = onExportCsvSave,
                            colors = ButtonDefaults.buttonColors(containerColor = NeonVoltContainer, contentColor = NeonVolt),
                            border = BorderStroke(1.dp, NeonVolt.copy(alpha = 0.5f)),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("profile_export_csv_button")
                        ) {
                            Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("SAVE CSV", style = MaterialTheme.typography.labelLarge)
                        }

                        OutlinedButton(
                            onClick = onExportCsvShare,
                            border = BorderStroke(1.dp, SurfaceStroke),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("profile_share_csv_button")
                        ) {
                            Icon(Icons.Rounded.Share, contentDescription = null, tint = InkWhite, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("SHARE CSV", color = InkWhite, style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }
            }
        }
    }

    if (showSosDialog) {
        EmergencySosDialog(
            contactName = sosNameDraft,
            contactPhone = sosPhoneDraft,
            initialIncludeLocation = sosIncludeLocDraft,
            currentLocation = lastKnownLocation,
            buildSosMessage = buildSosMessage,
            onDismiss = { showSosDialog = false }
        )
    }
}

@Composable
private fun MetricStepperRow(
    label: String,
    valueText: String,
    onDecrement: () -> Unit,
    onIncrement: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(text = label, style = MaterialTheme.typography.titleSmall, color = InkSecondary)
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            FilledIconButton(
                onClick = onDecrement,
                colors = IconButtonDefaults.filledIconButtonColors(containerColor = ElevatedCardHigh, contentColor = InkWhite),
                modifier = Modifier.size(48.dp)
            ) { Icon(Icons.Rounded.Remove, contentDescription = "Decrease $label") }
            Text(
                text = valueText,
                style = MaterialTheme.typography.titleMedium.copy(
                    fontFamily = JetBrainsMonoFontFamily,
                    fontWeight = FontWeight.Bold
                ),
                color = InkWhite
            )
            FilledIconButton(
                onClick = onIncrement,
                colors = IconButtonDefaults.filledIconButtonColors(containerColor = ElevatedCardHigh, contentColor = NeonVolt),
                modifier = Modifier.size(48.dp)
            ) { Icon(Icons.Rounded.Add, contentDescription = "Increase $label") }
        }
    }
}
