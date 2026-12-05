package com.example.ui.screens

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.DirectionsWalk
import androidx.compose.material.icons.rounded.GpsFixed
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Route
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Terrain
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.example.R
import com.example.model.IntervalConfig
import com.example.model.RunMetricsCalculator
import com.example.tracking.GpsSignalQuality
import com.example.tracking.IntervalPhase
import com.example.tracking.TrackingStatus
import com.example.ui.components.EmergencySosDialog
import com.example.ui.components.IntervalSetupDialog
import com.example.ui.components.OsmRouteMap
import com.example.ui.components.RouteMiniCanvas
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
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.NeonVolt
import com.example.ui.theme.NeonVoltContainer
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.OnNeonDark
import com.example.ui.theme.SurfaceStroke
import com.example.viewmodel.GaRunnerUiState

@Composable
fun LiveRunScreen(
    uiState: GaRunnerUiState,
    onRequestPreviewLocation: () -> Unit,
    onStartRun: () -> Unit,
    onPauseRun: () -> Unit,
    onResumeRun: () -> Unit,
    onStopAndSaveRun: () -> Unit,
    onStopAndDiscardRun: () -> Unit,
    onToggleVoice: (Boolean) -> Unit,
    onUpdateIntervalConfig: (IntervalConfig) -> Unit,
    buildSosMessage: (Boolean) -> String,
    onOpenSavedRun: (Long) -> Unit,
    onClearSavedBanner: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val live = uiState.liveRun
    var hasLocationPermission by remember { mutableStateOf(checkLocationPermissions(context)) }
    var permissionRequestedOnce by remember { mutableStateOf(false) }
    var showStopConfirmDialog by remember { mutableStateOf(false) }
    var showSosDialog by remember { mutableStateOf(false) }
    var showIntervalDialog by remember { mutableStateOf(false) }
    var recenterTrigger by remember { mutableIntStateOf(0) }
    var useOfflineVectorMode by remember { mutableStateOf(false) }
    var startAfterPermission by remember { mutableStateOf(false) }

    val requiredPermissions = remember {
        buildList {
            add(Manifest.permission.ACCESS_FINE_LOCATION)
            add(Manifest.permission.ACCESS_COARSE_LOCATION)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                add(Manifest.permission.POST_NOTIFICATIONS)
            }
        }.toTypedArray()
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { results ->
        permissionRequestedOnce = true
        val fineGranted = results[Manifest.permission.ACCESS_FINE_LOCATION] == true
        val coarseGranted = results[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        hasLocationPermission = fineGranted || coarseGranted || checkLocationPermissions(context)
        if (hasLocationPermission) {
            onRequestPreviewLocation()
            if (startAfterPermission) {
                startAfterPermission = false
                onStartRun()
            }
        } else {
            startAfterPermission = false
        }
    }

    LaunchedEffect(hasLocationPermission) {
        if (hasLocationPermission) {
            onRequestPreviewLocation()
        }
    }

    LaunchedEffect(live.lastSavedRunId) {
        val savedId = live.lastSavedRunId
        if (savedId != null) {
            onClearSavedBanner()
            onOpenSavedRun(savedId)
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(ObsidianVoid)
    ) {
        // Upper Live Map Section
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
        ) {
            if (useOfflineVectorMode) {
                RouteMiniCanvas(
                    points = live.routePoints,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                OsmRouteMap(
                    routePoints = live.routePoints,
                    currentLocation = live.lastKnownLocation,
                    followUser = true,
                    fitBoundsToRoute = false,
                    recenterTrigger = recenterTrigger,
                    modifier = Modifier.fillMaxSize()
                )
            }

            // Floating Top Map Overlay Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Enhanced GPS Signal Accuracy Pill with visual bars + ±m
                GpsSignalBadge(
                    hasPermission = hasLocationPermission,
                    quality = live.gpsQuality,
                    accuracyMeters = live.gpsAccuracyMeters
                )

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    // Emergency SOS Quick Button
                    FilledIconButton(
                        onClick = { showSosDialog = true },
                        colors = IconButtonDefaults.filledIconButtonColors(
                            containerColor = CrimsonContainer.copy(alpha = 0.94f),
                            contentColor = CrimsonStop
                        ),
                        modifier = Modifier
                            .size(48.dp)
                            .border(1.dp, CrimsonStop.copy(alpha = 0.7f), CircleShape)
                            .testTag("live_sos_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Shield,
                            contentDescription = "Emergency SOS"
                        )
                    }

                    // Toggle Map / Offline Vector Canvas
                    FilledIconButton(
                        onClick = { useOfflineVectorMode = !useOfflineVectorMode },
                        colors = IconButtonDefaults.filledIconButtonColors(
                            containerColor = ObsidianVoid.copy(alpha = 0.88f),
                            contentColor = if (useOfflineVectorMode) NeonVolt else InkWhite
                        ),
                        modifier = Modifier
                            .size(48.dp)
                            .border(1.dp, SurfaceStroke, CircleShape)
                            .testTag("toggle_map_mode_button")
                    ) {
                        Icon(
                            imageVector = if (useOfflineVectorMode) Icons.Rounded.Route else Icons.Rounded.Map,
                            contentDescription = "Switch map or offline route view"
                        )
                    }

                    // Smart Voice Coach Toggle (500m / 1KM)
                    FilledIconButton(
                        onClick = { onToggleVoice(!uiState.userProfile.voiceAnnouncementsEnabled) },
                        colors = IconButtonDefaults.filledIconButtonColors(
                            containerColor = ObsidianVoid.copy(alpha = 0.88f),
                            contentColor = if (uiState.userProfile.voiceAnnouncementsEnabled) NeonVolt else InkMuted
                        ),
                        modifier = Modifier
                            .size(48.dp)
                            .border(
                                1.dp,
                                if (uiState.userProfile.voiceAnnouncementsEnabled) NeonVolt.copy(alpha = 0.45f) else SurfaceStroke,
                                CircleShape
                            )
                            .testTag("voice_toggle_button")
                    ) {
                        Icon(
                            imageVector = if (uiState.userProfile.voiceAnnouncementsEnabled) {
                                Icons.AutoMirrored.Rounded.VolumeUp
                            } else {
                                Icons.AutoMirrored.Rounded.VolumeOff
                            },
                            contentDescription = stringResource(R.string.cd_voice_toggle)
                        )
                    }
                }
            }

            // Recenter Map FAB in bottom-right of map area
            if (!useOfflineVectorMode) {
                FilledIconButton(
                    onClick = {
                        onRequestPreviewLocation()
                        recenterTrigger++
                    },
                    colors = IconButtonDefaults.filledIconButtonColors(
                        containerColor = ObsidianVoid.copy(alpha = 0.9f),
                        contentColor = NeonVolt
                    ),
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(14.dp)
                        .size(48.dp)
                        .border(1.dp, NeonVolt.copy(alpha = 0.45f), CircleShape)
                        .testTag("recenter_map_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.MyLocation,
                        contentDescription = stringResource(R.string.cd_recenter_map)
                    )
                }
            }

            // Live Elevation & Split Badges on bottom-left of Map
            Row(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(start = 12.dp, bottom = 36.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (live.isActiveSession) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = ObsidianVoid.copy(alpha = 0.9f),
                        border = BorderStroke(1.dp, CyberMint.copy(alpha = 0.45f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Terrain,
                                contentDescription = null,
                                tint = CyberMint,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = "+${live.elevationGainMeters.toInt()}m",
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = CyberMint
                            )
                        }
                    }
                }

                if (live.splits.isNotEmpty()) {
                    val lastSplit = live.splits.last()
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = ObsidianVoid.copy(alpha = 0.9f),
                        border = BorderStroke(1.dp, NeonVolt.copy(alpha = 0.5f))
                    ) {
                        Text(
                            text = "KM ${lastSplit.kmIndex} • ${RunMetricsCalculator.formatPace(lastSplit.paceSecondsPerKm)}/km",
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontFamily = JetBrainsMonoFontFamily,
                                fontWeight = FontWeight.Bold
                            ),
                            color = NeonVolt,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        )
                    }
                }
            }
        }

        // Bottom One-Hand Telemetry & Controls Deck
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
            color = CarbonSurface,
            border = BorderStroke(1.dp, SurfaceStroke)
        ) {
            Box(
                modifier = Modifier.fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 600.dp)
                        .padding(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Permission Rationale Card if location not yet granted
                    if (!hasLocationPermission) {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = ElevatedCard,
                            border = BorderStroke(1.dp, AmberFlame.copy(alpha = 0.55f))
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.GpsFixed,
                                        contentDescription = null,
                                        tint = AmberFlame,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Text(
                                        text = stringResource(R.string.permission_location_title),
                                        style = MaterialTheme.typography.titleSmall,
                                        color = InkWhite
                                    )
                                }
                                Text(
                                    text = stringResource(R.string.permission_location_rationale),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = InkSecondary
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Button(
                                        onClick = { permissionLauncher.launch(requiredPermissions) },
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = NeonVolt,
                                            contentColor = OnNeonDark
                                        ),
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier.testTag("grant_gps_button")
                                    ) {
                                        Text(
                                            text = stringResource(R.string.permission_grant_button),
                                            style = MaterialTheme.typography.labelMedium
                                        )
                                    }
                                    if (permissionRequestedOnce) {
                                        OutlinedButton(
                                            onClick = {
                                                val intent = Intent(
                                                    Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                                                    Uri.fromParts("package", context.packageName, null)
                                                )
                                                context.startActivity(intent)
                                            },
                                            border = BorderStroke(1.dp, SurfaceStroke),
                                            shape = RoundedCornerShape(12.dp)
                                        ) {
                                            Text("Settings", color = InkSecondary, style = MaterialTheme.typography.labelMedium)
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Active Interval Phase Countdown Banner (when Interval Training is running)
                    if (live.isIntervalActive) {
                        val isRunPhase = live.intervalPhase == IntervalPhase.RUN
                        val isCompleted = live.intervalPhase == IntervalPhase.COMPLETED
                        val phaseAccent = when {
                            isCompleted -> AmberFlame
                            isRunPhase -> NeonVolt
                            else -> CyberMint
                        }
                        val phaseBg = when {
                            isCompleted -> ElevatedCardHigh
                            isRunPhase -> NeonVoltContainer
                            else -> CyberMintContainer
                        }
                        val progress = if (live.intervalPhaseDurationSec > 0) {
                            1f - (live.intervalRemainingSec.toFloat() / live.intervalPhaseDurationSec.toFloat())
                        } else 1f

                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = phaseBg,
                            border = BorderStroke(1.dp, phaseAccent.copy(alpha = 0.6f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("interval_live_banner")
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Icon(
                                            imageVector = if (isRunPhase) Icons.Rounded.Timer else Icons.Rounded.DirectionsWalk,
                                            contentDescription = null,
                                            tint = phaseAccent,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Text(
                                            text = if (isCompleted) {
                                                "INTERVALS COMPLETE"
                                            } else {
                                                "${live.intervalPhase.label} PHASE • ROUND ${live.intervalCurrentRound}/${live.intervalTotalRounds}"
                                            },
                                            style = MaterialTheme.typography.labelMedium.copy(
                                                fontFamily = ChakraPetchFontFamily,
                                                fontWeight = FontWeight.Bold
                                            ),
                                            color = phaseAccent
                                        )
                                    }
                                    if (!isCompleted) {
                                        Text(
                                            text = RunMetricsCalculator.formatTimerSeconds(live.intervalRemainingSec),
                                            style = MaterialTheme.typography.titleMedium.copy(
                                                fontFamily = JetBrainsMonoFontFamily,
                                                fontWeight = FontWeight.Bold
                                            ),
                                            color = InkWhite
                                        )
                                    }
                                }
                                LinearProgressIndicator(
                                    progress = { progress.coerceIn(0f, 1f) },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(5.dp)
                                        .clip(RoundedCornerShape(50)),
                                    color = phaseAccent,
                                    trackColor = ObsidianVoid,
                                    strokeCap = StrokeCap.Round
                                )
                            }
                        }
                    }

                    // Primary Hero Distance & Live Stopwatch Row
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Bottom
                    ) {
                        Column {
                            Text(
                                text = stringResource(R.string.label_distance_km),
                                style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.4.sp),
                                color = InkMuted
                            )
                            Row(verticalAlignment = Alignment.Bottom) {
                                Text(
                                    text = RunMetricsCalculator.formatDistanceKm(live.distanceMeters),
                                    style = MaterialTheme.typography.displayLarge.copy(
                                        fontFamily = JetBrainsMonoFontFamily,
                                        fontSize = 44.sp,
                                        fontWeight = FontWeight.Bold
                                    ),
                                    color = NeonVolt,
                                    modifier = Modifier.testTag("live_distance_value")
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "KM",
                                    style = MaterialTheme.typography.titleMedium.copy(
                                        fontFamily = ChakraPetchFontFamily
                                    ),
                                    color = InkSecondary,
                                    modifier = Modifier.padding(bottom = 8.dp)
                                )
                            }
                        }

                        Column(horizontalAlignment = Alignment.End) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Timer,
                                    contentDescription = null,
                                    tint = CyberMint,
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = stringResource(R.string.label_duration),
                                    style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.4.sp),
                                    color = InkMuted
                                )
                            }
                            Text(
                                text = RunMetricsCalculator.formatFullClock(live.elapsedMillis),
                                style = MaterialTheme.typography.headlineLarge.copy(
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 27.sp
                                ),
                                color = InkWhite,
                                modifier = Modifier.testTag("live_timer_value")
                            )
                        }
                    }

                    // 4-Cell Live Telemetry Strip: Live Pace | Avg Pace | Speed | Calories
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        LiveMiniStat(
                            label = "LIVE PACE",
                            value = RunMetricsCalculator.formatPace(live.currentPaceSecPerKm),
                            unit = "min/km",
                            accent = NeonVolt,
                            modifier = Modifier.weight(1f)
                        )
                        LiveMiniStat(
                            label = "AVG PACE",
                            value = RunMetricsCalculator.formatPace(live.avgPaceSecPerKm),
                            unit = "min/km",
                            accent = CyberMint,
                            modifier = Modifier.weight(1f)
                        )
                        LiveMiniStat(
                            label = "SPEED",
                            value = RunMetricsCalculator.formatSpeedKmh(live.currentSpeedKmh),
                            unit = "km/h",
                            accent = InkWhite,
                            modifier = Modifier.weight(1f)
                        )
                        LiveMiniStat(
                            label = "CALORIES",
                            value = RunMetricsCalculator.formatCalories(live.caloriesBurned),
                            unit = "kcal",
                            accent = AmberFlame,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    // Pre-run Interval Config Chip (when IDLE)
                    if (live.status == TrackingStatus.IDLE) {
                        val cfg = uiState.userProfile.intervalConfig
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .clickable { showIntervalDialog = true }
                                .testTag("configure_intervals_button"),
                            shape = RoundedCornerShape(14.dp),
                            color = if (cfg.enabled) NeonVoltContainer else ElevatedCardHigh,
                            border = BorderStroke(
                                1.dp,
                                if (cfg.enabled) NeonVolt.copy(alpha = 0.55f) else SurfaceStroke
                            )
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Timer,
                                        contentDescription = null,
                                        tint = if (cfg.enabled) NeonVolt else InkSecondary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Text(
                                        text = if (cfg.enabled) {
                                            "Intervals ON: ${cfg.rounds}x (${RunMetricsCalculator.formatTimerSeconds(cfg.runDurationSec)} run / ${RunMetricsCalculator.formatTimerSeconds(cfg.walkDurationSec)} walk)"
                                        } else {
                                            "Interval Training: Off (Tap to customize)"
                                        },
                                        style = MaterialTheme.typography.labelMedium,
                                        color = if (cfg.enabled) NeonVolt else InkSecondary
                                    )
                                }
                                Text(
                                    text = "EDIT",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = NeonVolt
                                )
                            }
                        }
                    }

                    // One-Hand Thumb-Zone Control Buttons
                    when (live.status) {
                        TrackingStatus.IDLE -> {
                            Button(
                                onClick = {
                                    if (hasLocationPermission) {
                                        onStartRun()
                                    } else {
                                        startAfterPermission = true
                                        permissionLauncher.launch(requiredPermissions)
                                    }
                                },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = NeonVolt,
                                    contentColor = OnNeonDark
                                ),
                                shape = RoundedCornerShape(18.dp),
                                contentPadding = PaddingValues(vertical = 16.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(56.dp)
                                    .testTag("start_run_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.PlayArrow,
                                    contentDescription = null,
                                    modifier = Modifier.size(26.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = if (uiState.userProfile.intervalConfig.enabled) "START INTERVAL RUN" else stringResource(R.string.action_start_run),
                                    style = MaterialTheme.typography.titleMedium.copy(
                                        fontFamily = ChakraPetchFontFamily,
                                        fontWeight = FontWeight.Bold,
                                        letterSpacing = 1.6.sp
                                    )
                                )
                            }
                        }

                        TrackingStatus.RUNNING -> {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Button(
                                    onClick = onPauseRun,
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = AmberFlame,
                                        contentColor = OnNeonDark
                                    ),
                                    shape = RoundedCornerShape(18.dp),
                                    modifier = Modifier
                                        .weight(1.4f)
                                        .height(56.dp)
                                        .testTag("pause_run_button")
                                ) {
                                    Icon(Icons.Rounded.Pause, contentDescription = null, modifier = Modifier.size(24.dp))
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = stringResource(R.string.action_pause),
                                        style = MaterialTheme.typography.titleMedium.copy(
                                            fontFamily = ChakraPetchFontFamily,
                                            fontWeight = FontWeight.Bold,
                                            letterSpacing = 1.4.sp
                                        )
                                    )
                                }

                                Button(
                                    onClick = { showStopConfirmDialog = true },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = CrimsonStop,
                                        contentColor = InkWhite
                                    ),
                                    shape = RoundedCornerShape(18.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(56.dp)
                                        .testTag("stop_run_button")
                                ) {
                                    Icon(Icons.Rounded.Stop, contentDescription = null, modifier = Modifier.size(24.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = stringResource(R.string.action_stop),
                                        style = MaterialTheme.typography.titleMedium.copy(
                                            fontFamily = ChakraPetchFontFamily,
                                            fontWeight = FontWeight.Bold,
                                            letterSpacing = 1.2.sp
                                        )
                                    )
                                }
                            }
                        }

                        TrackingStatus.PAUSED -> {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Button(
                                    onClick = onResumeRun,
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = NeonVolt,
                                        contentColor = OnNeonDark
                                    ),
                                    shape = RoundedCornerShape(18.dp),
                                    modifier = Modifier
                                        .weight(1.4f)
                                        .height(56.dp)
                                        .testTag("resume_run_button")
                                ) {
                                    Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(24.dp))
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = stringResource(R.string.action_resume),
                                        style = MaterialTheme.typography.titleMedium.copy(
                                            fontFamily = ChakraPetchFontFamily,
                                            fontWeight = FontWeight.Bold,
                                            letterSpacing = 1.4.sp
                                        )
                                    )
                                }

                                Button(
                                    onClick = { showStopConfirmDialog = true },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = CrimsonStop,
                                        contentColor = InkWhite
                                    ),
                                    shape = RoundedCornerShape(18.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(56.dp)
                                        .testTag("stop_run_paused_button")
                                ) {
                                    Icon(Icons.Rounded.Stop, contentDescription = null, modifier = Modifier.size(24.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = stringResource(R.string.action_stop),
                                        style = MaterialTheme.typography.titleMedium.copy(
                                            fontFamily = ChakraPetchFontFamily,
                                            fontWeight = FontWeight.Bold,
                                            letterSpacing = 1.2.sp
                                        )
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showStopConfirmDialog) {
        AlertDialog(
            onDismissRequest = { showStopConfirmDialog = false },
            containerColor = ElevatedCard,
            title = { Text("Finish Run Session?", style = MaterialTheme.typography.titleLarge, color = InkWhite) },
            text = {
                Text(
                    text = "Distance: ${RunMetricsCalculator.formatDistanceKm(live.distanceMeters)} km\n" +
                        "Time: ${RunMetricsCalculator.formatFullClock(live.elapsedMillis)}\n" +
                        "Elevation Gain: +${live.elevationGainMeters.toInt()} m\n" +
                        "Calories: ${RunMetricsCalculator.formatCalories(live.caloriesBurned)} kcal\n\n" +
                        "Save this run to your private local history or discard it?",
                    style = MaterialTheme.typography.bodyMedium,
                    color = InkSecondary
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showStopConfirmDialog = false
                        onStopAndSaveRun()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = NeonVolt, contentColor = OnNeonDark),
                    modifier = Modifier.testTag("confirm_save_run_button")
                ) { Text(stringResource(R.string.action_save_run)) }
            },
            dismissButton = {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TextButton(
                        onClick = {
                            showStopConfirmDialog = false
                            onStopAndDiscardRun()
                        },
                        modifier = Modifier.testTag("confirm_discard_run_button")
                    ) { Text(stringResource(R.string.action_discard_run), color = CrimsonStop) }
                    TextButton(onClick = { showStopConfirmDialog = false }) {
                        Text(stringResource(R.string.action_cancel), color = InkSecondary)
                    }
                }
            }
        )
    }

    if (showSosDialog) {
        EmergencySosDialog(
            contactName = uiState.userProfile.sosContactName,
            contactPhone = uiState.userProfile.sosContactPhone,
            initialIncludeLocation = uiState.userProfile.sosIncludeLiveLocation,
            currentLocation = live.lastKnownLocation,
            buildSosMessage = buildSosMessage,
            onDismiss = { showSosDialog = false }
        )
    }

    if (showIntervalDialog) {
        IntervalSetupDialog(
            initialConfig = uiState.userProfile.intervalConfig,
            onSave = onUpdateIntervalConfig,
            onDismiss = { showIntervalDialog = false }
        )
    }
}

@Composable
private fun GpsSignalBadge(
    hasPermission: Boolean,
    quality: GpsSignalQuality,
    accuracyMeters: Float?
) {
    val activeColor = when {
        !hasPermission -> CrimsonStop
        quality == GpsSignalQuality.EXCELLENT -> NeonVolt
        quality == GpsSignalQuality.GOOD -> CyberMint
        quality == GpsSignalQuality.WEAK -> AmberFlame
        else -> InkMuted
    }
    val activeBars = if (!hasPermission) 0 else quality.bars
    val text = buildString {
        append(if (!hasPermission) "GPS Off" else quality.label)
        if (hasPermission && accuracyMeters != null && accuracyMeters > 0f) {
            append(" ±${accuracyMeters.toInt()}m")
        }
    }

    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(ObsidianVoid.copy(alpha = 0.88f))
            .border(1.dp, activeColor.copy(alpha = 0.5f), RoundedCornerShape(50))
            .padding(horizontal = 11.dp, vertical = 7.dp)
            .testTag("gps_accuracy_badge"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(7.dp)
    ) {
        // 3-Bar Signal Strength Meter
        Row(
            verticalAlignment = Alignment.Bottom,
            horizontalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            listOf(6.dp, 10.dp, 14.dp).forEachIndexed { idx, height ->
                Box(
                    modifier = Modifier
                        .width(3.dp)
                        .height(height)
                        .clip(RoundedCornerShape(2.dp))
                        .background(if (idx < activeBars) activeColor else SurfaceStroke)
                )
            }
        }
        Text(
            text = text,
            style = MaterialTheme.typography.labelMedium,
            color = InkWhite,
            maxLines = 1
        )
    }
}

@Composable
private fun LiveMiniStat(
    label: String,
    value: String,
    unit: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = ElevatedCardHigh,
        border = BorderStroke(1.dp, SurfaceStroke)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 9.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                color = InkMuted,
                maxLines = 1
            )
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium.copy(
                    fontFamily = JetBrainsMonoFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 17.sp
                ),
                color = accent,
                textAlign = TextAlign.Center,
                maxLines = 1
            )
            Text(
                text = unit,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                color = InkSecondary,
                maxLines = 1
            )
        }
    }
}

private fun checkLocationPermissions(context: Context): Boolean {
    val fine = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
    val coarse = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
    return fine || coarse
}
