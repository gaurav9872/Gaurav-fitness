package com.example.ui.screens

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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.DirectionsRun
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.MilitaryTech
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Route
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Whatshot
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.model.AchievementBadge
import com.example.model.DistancePersonalBest
import com.example.model.RunMetricsCalculator
import com.example.model.StatsPeriod
import com.example.tracking.TrackingStatus
import com.example.ui.components.CoachAvatarBadge
import com.example.ui.components.DailyGoalRing
import com.example.ui.components.DistanceProgressChart
import com.example.ui.components.MetricBadgeTile
import com.example.ui.components.NeonCard
import com.example.ui.components.RecoveryAdvisorCard
import com.example.ui.components.RunningCalendarCard
import com.example.ui.components.WaterTrackerCard
import com.example.ui.theme.AmberFlame
import com.example.ui.theme.ChakraPetchFontFamily
import com.example.ui.theme.CyberMint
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
import java.util.Locale

@Composable
fun DashboardScreen(
    uiState: GaRunnerUiState,
    onSelectPeriod: (StatsPeriod) -> Unit,
    onStartRunClick: () -> Unit,
    onOpenProfileClick: () -> Unit,
    onOpenFitnessCoach: () -> Unit,
    onShiftCalendarMonth: (Int) -> Unit,
    onAddWater: (Int) -> Unit,
    onUndoWater: () -> Unit,
    onToggleRestDay: (String, Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val summary = uiState.periodSummary
    var selectedBarIndex by remember(uiState.selectedPeriod, summary.bars.size) {
        mutableIntStateOf((summary.bars.size - 1).coerceAtLeast(0))
    }

    LaunchedEffect(uiState.selectedPeriod, summary.bars.size) {
        if (summary.bars.isNotEmpty()) {
            selectedBarIndex = summary.bars.lastIndex
        }
    }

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
            // Top Brand & Runner Header
            item {
                DashboardHeader(
                    runnerName = uiState.userProfile.runnerName,
                    coachAvatarPath = uiState.userProfile.coachAvatarPath,
                    streakDays = uiState.personalRecords.currentStreakDays,
                    isTrackingActive = uiState.liveRun.isActiveSession,
                    liveStatus = uiState.liveRun.status,
                    liveDistanceMeters = uiState.liveRun.distanceMeters,
                    onResumeBannerClick = onStartRunClick,
                    onAvatarClick = onOpenProfileClick
                )
            }

            // Daily Goal Hero Card
            item {
                DailyGoalHeroCard(
                    todayKm = uiState.todayDistanceKm,
                    goalKm = uiState.userProfile.dailyGoalKm,
                    isTrackingActive = uiState.liveRun.isActiveSession,
                    onStartRunClick = onStartRunClick,
                    onAdjustGoalClick = onOpenProfileClick
                )
            }

            // Dedicated AI Personal Fitness Coach Quick-Launch Banner
            item {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(22.dp))
                        .clickable(onClick = onOpenFitnessCoach)
                        .testTag("open_ai_fitness_coach_card"),
                    shape = RoundedCornerShape(22.dp),
                    color = ElevatedCard,
                    border = BorderStroke(1.dp, CyberMint.copy(alpha = 0.45f))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                Brush.horizontalGradient(
                                    listOf(CyberMint.copy(alpha = 0.14f), ElevatedCard, NeonVolt.copy(alpha = 0.10f))
                                )
                            )
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            modifier = Modifier.weight(1f),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            CoachAvatarBadge(
                                avatarPath = uiState.userProfile.coachAvatarPath,
                                size = 46.dp
                            )
                            Column {
                                Text(
                                    text = "AI PERSONAL FITNESS COACH",
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontFamily = ChakraPetchFontFamily,
                                        fontWeight = FontWeight.Bold,
                                        letterSpacing = 0.8.sp
                                    ),
                                    color = NeonVolt
                                )
                                Text(
                                    text = "HD Human Exercise Videos • Slow-Mo • Smart Daily Plan • Veg/Non-Veg Diet",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = InkSecondary,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = NeonVolt
                        ) {
                            Text(
                                text = "OPEN",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = OnNeonDark,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                            )
                        }
                    }
                }
            }

            // Daily / Weekly / Monthly Progress Chart & Summary
            item {
                NeonCard(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "PERFORMANCE",
                                style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.6.sp),
                                color = NeonVolt
                            )
                            Text(
                                text = "Running Analytics",
                                style = MaterialTheme.typography.titleLarge,
                                color = InkWhite
                            )
                        }
                        Text(
                            text = "${summary.totalRuns} run${if (summary.totalRuns == 1) "" else "s"}",
                            style = MaterialTheme.typography.labelMedium,
                            color = InkSecondary
                        )
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    // Segmented Daily / Weekly / Monthly switcher
                    PeriodSegmentedBar(
                        selected = uiState.selectedPeriod,
                        onSelect = onSelectPeriod
                    )

                    Spacer(modifier = Modifier.height(16.dp))

                    DistanceProgressChart(
                        bars = summary.bars,
                        selectedIndex = selectedBarIndex,
                        onSelectIndex = { selectedBarIndex = it }
                    )

                    Spacer(modifier = Modifier.height(16.dp))

                    // 2x2 Summary Metrics
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        MetricBadgeTile(
                            label = "Distance",
                            value = String.format(Locale.US, "%.2f", summary.totalDistanceKm),
                            unit = "km",
                            icon = Icons.Rounded.Route,
                            accentColor = NeonVolt,
                            modifier = Modifier.weight(1f)
                        )
                        MetricBadgeTile(
                            label = "Active Time",
                            value = RunMetricsCalculator.formatDuration(summary.totalDurationMillis),
                            unit = "",
                            icon = Icons.Rounded.Timer,
                            accentColor = CyberMint,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        MetricBadgeTile(
                            label = "Avg Pace",
                            value = RunMetricsCalculator.formatPace(summary.avgPaceSecPerKm),
                            unit = "/km",
                            icon = Icons.Rounded.Speed,
                            accentColor = CyberMint,
                            modifier = Modifier.weight(1f)
                        )
                        MetricBadgeTile(
                            label = "Calories",
                            value = RunMetricsCalculator.formatCalories(summary.totalCalories),
                            unit = "kcal",
                            icon = Icons.Rounded.LocalFireDepartment,
                            accentColor = AmberFlame,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            // Personal Records Section
            item {
                val pr = uiState.personalRecords
                NeonCard(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.EmojiEvents,
                            contentDescription = null,
                            tint = NeonVolt,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = stringResource(R.string.label_personal_records),
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontFamily = ChakraPetchFontFamily,
                                letterSpacing = 1.sp
                            ),
                            color = InkWhite
                        )
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        RecordTile(
                            title = "LONGEST RUN",
                            value = String.format(Locale.US, "%.2f km", pr.longestRunKm),
                            subtitle = pr.longestRunDateMillis?.let { RunMetricsCalculator.formatDateShort(it) } ?: "No runs yet",
                            accent = NeonVolt,
                            modifier = Modifier.weight(1f)
                        )
                        RecordTile(
                            title = "FASTEST PACE",
                            value = pr.fastestPaceSecPerKm?.let { "${RunMetricsCalculator.formatPace(it)} /km" } ?: "--:--",
                            subtitle = pr.fastestPaceDateMillis?.let { RunMetricsCalculator.formatDateShort(it) } ?: "Run 0.5+ km",
                            accent = CyberMint,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        RecordTile(
                            title = "MAX CALORIES",
                            value = "${RunMetricsCalculator.formatCalories(pr.maxCaloriesInRun)} kcal",
                            subtitle = pr.maxCaloriesDateMillis?.let { RunMetricsCalculator.formatDateShort(it) } ?: "Single run",
                            accent = AmberFlame,
                            modifier = Modifier.weight(1f)
                        )
                        RecordTile(
                            title = "LIFETIME TOTAL",
                            value = String.format(Locale.US, "%.1f km", pr.totalLifetimeKm),
                            subtitle = "${pr.totalLifetimeRuns} runs • +${pr.totalElevationGainMeters.toInt()}m",
                            accent = InkWhite,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    if (pr.distancePbs.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(14.dp))
                        Text(
                            text = "DISTANCE PERSONAL BESTS (1K • 2K • 5K • 10K)",
                            style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.2.sp),
                            color = NeonVolt
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            pr.distancePbs.chunked(2).forEach { pair ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    pair.forEach { pb ->
                                        DistancePbTile(
                                            pb = pb,
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                    if (pair.size == 1) Spacer(modifier = Modifier.weight(1f))
                                }
                            }
                        }
                    }
                }
            }

            // Running Calendar with Daily & Weekly Progress
            item {
                RunningCalendarCard(
                    year = uiState.calendarYear,
                    monthZeroBased = uiState.calendarMonth,
                    days = uiState.calendarDays,
                    dailyGoalKm = uiState.userProfile.dailyGoalKm,
                    thisWeekDistanceKm = uiState.thisWeekDistanceKm,
                    thisWeekActiveDays = uiState.thisWeekActiveDays,
                    thisWeekRestDays = uiState.thisWeekRestDays,
                    onShiftMonth = onShiftCalendarMonth,
                    onToggleRestDay = onToggleRestDay
                )
            }

            // Recovery Recommendations & Rest Day Tracking
            item {
                val todayKey = RunMetricsCalculator.dateKeyFor(System.currentTimeMillis())
                RecoveryAdvisorCard(
                    recovery = uiState.recovery,
                    onToggleTodayRestDay = {
                        onToggleRestDay(todayKey, uiState.recovery.isTodayRestDay)
                    }
                )
            }

            // Water Intake Tracker & Hydration Reminders
            item {
                WaterTrackerCard(
                    currentMl = uiState.todayWaterMl,
                    goalMl = uiState.userProfile.dailyWaterGoalMl,
                    remindersEnabled = uiState.userProfile.hydrationRemindersEnabled,
                    reminderIntervalMin = uiState.userProfile.hydrationReminderIntervalMin,
                    onAddWater = onAddWater,
                    onUndoWater = onUndoWater,
                    onOpenHydrationSettings = onOpenProfileClick
                )
            }

            // Achievement Badges Section
            item {
                val unlockedCount = uiState.badges.count { it.unlocked }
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
                            Icon(
                                imageVector = Icons.Rounded.WorkspacePremium,
                                contentDescription = null,
                                tint = NeonVolt,
                                modifier = Modifier.size(20.dp)
                            )
                            Text(
                                text = stringResource(R.string.label_achievements),
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontFamily = ChakraPetchFontFamily,
                                    letterSpacing = 1.sp
                                ),
                                color = InkWhite
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = NeonVoltContainer,
                            border = BorderStroke(1.dp, NeonVolt.copy(alpha = 0.4f))
                        ) {
                            Text(
                                text = "$unlockedCount / ${uiState.badges.size}",
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = NeonVolt,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    val rows = uiState.badges.chunked(2)
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        rows.forEach { pair ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                pair.forEach { badge ->
                                    BadgeGridCard(
                                        badge = badge,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                                if (pair.size == 1) {
                                    Spacer(modifier = Modifier.weight(1f))
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DashboardHeader(
    runnerName: String,
    coachAvatarPath: String,
    streakDays: Int,
    isTrackingActive: Boolean,
    liveStatus: TrackingStatus,
    liveDistanceMeters: Double,
    onResumeBannerClick: () -> Unit,
    onAvatarClick: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                CoachAvatarBadge(
                    avatarPath = coachAvatarPath,
                    size = 48.dp,
                    showEditBadge = coachAvatarPath.isBlank(),
                    onClick = onAvatarClick,
                    modifier = Modifier.testTag("dashboard_coach_avatar")
                )
                Column {
                    Text(
                        text = stringResource(R.string.brand_title),
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontFamily = ChakraPetchFontFamily,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.6.sp
                        ),
                        color = InkWhite
                    )
                    Text(
                        text = runnerName,
                        style = MaterialTheme.typography.bodyMedium,
                        color = NeonVolt
                    )
                }
            }

            Surface(
                shape = RoundedCornerShape(50),
                color = ElevatedCard,
                border = BorderStroke(1.dp, if (streakDays > 0) AmberFlame.copy(alpha = 0.5f) else SurfaceStroke)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Whatshot,
                        contentDescription = null,
                        tint = if (streakDays > 0) AmberFlame else InkMuted,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "${streakDays}d",
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontFamily = JetBrainsMonoFontFamily
                        ),
                        color = if (streakDays > 0) InkWhite else InkMuted
                    )
                }
            }
        }

        if (isTrackingActive) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onResumeBannerClick)
                    .testTag("active_run_banner"),
                shape = RoundedCornerShape(16.dp),
                color = NeonVoltContainer,
                border = BorderStroke(1.dp, NeonVolt)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.DirectionsRun,
                            contentDescription = null,
                            tint = NeonVolt
                        )
                        Column {
                            Text(
                                text = if (liveStatus == TrackingStatus.PAUSED) "RUN PAUSED" else "LIVE RUN IN PROGRESS",
                                style = MaterialTheme.typography.labelLarge,
                                color = NeonVolt
                            )
                            Text(
                                text = "${RunMetricsCalculator.formatDistanceKm(liveDistanceMeters)} km • Tap to return to map",
                                style = MaterialTheme.typography.bodySmall,
                                color = InkWhite
                            )
                        }
                    }
                    Icon(
                        imageVector = Icons.Rounded.PlayArrow,
                        contentDescription = null,
                        tint = NeonVolt
                    )
                }
            }
        }
    }
}

@Composable
private fun DailyGoalHeroCard(
    todayKm: Double,
    goalKm: Double,
    isTrackingActive: Boolean,
    onStartRunClick: () -> Unit,
    onAdjustGoalClick: () -> Unit
) {
    val remaining = (goalKm - todayKm).coerceAtLeast(0.0)
    val goalReached = todayKm >= goalKm

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        color = ElevatedCard,
        border = BorderStroke(1.dp, NeonVolt.copy(alpha = 0.35f))
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.linearGradient(
                        colors = listOf(
                            NeonVolt.copy(alpha = 0.10f),
                            ElevatedCard,
                            CyberMint.copy(alpha = 0.06f)
                        )
                    )
                )
                .padding(18.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = stringResource(R.string.label_daily_goal),
                        style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.6.sp),
                        color = NeonVolt
                    )
                    Text(
                        text = if (goalReached) "Target Crushed!" else "Keep Moving",
                        style = MaterialTheme.typography.headlineMedium,
                        color = InkWhite
                    )
                    Text(
                        text = if (goalReached) {
                            "You surpassed your ${String.format(Locale.US, "%.1f", goalKm)} km daily target."
                        } else {
                            "${String.format(Locale.US, "%.2f", remaining)} km left to reach today's goal."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = InkSecondary
                    )

                    Spacer(modifier = Modifier.height(4.dp))

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Button(
                            onClick = onStartRunClick,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = NeonVolt,
                                contentColor = OnNeonDark
                            ),
                            shape = RoundedCornerShape(14.dp),
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                            modifier = Modifier.testTag("dashboard_start_run_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.DirectionsRun,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = if (isTrackingActive) "OPEN RUN" else "RUN NOW",
                                style = MaterialTheme.typography.labelLarge
                            )
                        }

                        Surface(
                            modifier = Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .clickable(onClick = onAdjustGoalClick),
                            shape = RoundedCornerShape(12.dp),
                            color = ObsidianVoid,
                            border = BorderStroke(1.dp, SurfaceStroke)
                        ) {
                            Text(
                                text = "Goal",
                                style = MaterialTheme.typography.labelMedium,
                                color = InkSecondary,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.width(12.dp))

                DailyGoalRing(
                    currentKm = todayKm,
                    goalKm = goalKm
                )
            }
        }
    }
}

@Composable
private fun PeriodSegmentedBar(
    selected: StatsPeriod,
    onSelect: (StatsPeriod) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(ObsidianVoid)
            .border(1.dp, SurfaceStroke, RoundedCornerShape(14.dp))
            .padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        StatsPeriod.entries.forEach { period ->
            val isSelected = period == selected
            Box(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(10.dp))
                    .background(if (isSelected) NeonVolt else Color.Transparent)
                    .clickable { onSelect(period) }
                    .padding(vertical = 10.dp)
                    .testTag("period_tab_${period.name.lowercase(Locale.US)}"),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = period.label,
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontWeight = FontWeight.Bold
                    ),
                    color = if (isSelected) OnNeonDark else InkSecondary
                )
            }
        }
    }
}

@Composable
private fun RecordTile(
    title: String,
    value: String,
    subtitle: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        color = ElevatedCardHigh,
        border = BorderStroke(1.dp, SurfaceStroke)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelSmall,
                color = InkMuted,
                maxLines = 1
            )
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge.copy(
                    fontFamily = JetBrainsMonoFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 19.sp
                ),
                color = accent,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = InkSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun BadgeGridCard(
    badge: AchievementBadge,
    modifier: Modifier = Modifier
) {
    val icon: ImageVector = when (badge.iconKey) {
        "bolt" -> Icons.Rounded.Bolt
        "flag" -> Icons.Rounded.Flag
        "medal" -> Icons.Rounded.MilitaryTech
        "trophy" -> Icons.Rounded.EmojiEvents
        "speed" -> Icons.Rounded.Speed
        "flame" -> Icons.Rounded.LocalFireDepartment
        "streak" -> Icons.Rounded.Whatshot
        else -> Icons.Rounded.WorkspacePremium
    }

    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        color = if (badge.unlocked) NeonVoltContainer.copy(alpha = 0.7f) else ElevatedCardHigh,
        border = BorderStroke(
            width = 1.dp,
            color = if (badge.unlocked) NeonVolt.copy(alpha = 0.55f) else SurfaceStroke
        )
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(
                            if (badge.unlocked) NeonVolt else ObsidianVoid
                        )
                        .border(
                            1.dp,
                            if (badge.unlocked) NeonVolt else SurfaceStroke,
                            CircleShape
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = badge.title,
                        tint = if (badge.unlocked) OnNeonDark else InkMuted,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = badge.title,
                        style = MaterialTheme.typography.titleSmall,
                        color = if (badge.unlocked) InkWhite else InkSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = if (badge.unlocked) "Unlocked" else badge.targetLabel,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = JetBrainsMonoFontFamily
                        ),
                        color = if (badge.unlocked) NeonVolt else InkMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            LinearProgressIndicator(
                progress = { badge.progress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(5.dp)
                    .clip(RoundedCornerShape(50)),
                color = if (badge.unlocked) NeonVolt else CyberMint,
                trackColor = ObsidianVoid,
                strokeCap = StrokeCap.Round
            )
        }
    }
}

@Composable
private fun DistancePbTile(
    pb: DistancePersonalBest,
    modifier: Modifier = Modifier
) {
    val achieved = pb.bestDurationMillis != null
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = if (achieved) NeonVoltContainer.copy(alpha = 0.55f) else ObsidianVoid,
        border = BorderStroke(
            width = 1.dp,
            color = if (achieved) NeonVolt.copy(alpha = 0.45f) else SurfaceStroke
        )
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = pb.distanceLabel,
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontFamily = ChakraPetchFontFamily,
                        fontWeight = FontWeight.Bold
                    ),
                    color = if (achieved) NeonVolt else InkMuted
                )
                if (pb.paceSecPerKm != null) {
                    Text(
                        text = "${RunMetricsCalculator.formatPace(pb.paceSecPerKm)}/km",
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                        color = CyberMint
                    )
                }
            }
            Text(
                text = pb.bestDurationMillis?.let { RunMetricsCalculator.formatDuration(it) } ?: "--:--",
                style = MaterialTheme.typography.titleMedium.copy(
                    fontFamily = JetBrainsMonoFontFamily,
                    fontWeight = FontWeight.Bold
                ),
                color = if (achieved) InkWhite else InkMuted
            )
            Text(
                text = pb.achievedDateMillis?.let { RunMetricsCalculator.formatDateShort(it) } ?: "Complete ${pb.distanceLabel}",
                style = MaterialTheme.typography.labelSmall,
                color = InkSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

