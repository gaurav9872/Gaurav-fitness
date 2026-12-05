package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DirectionsRun
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.FitnessCenter
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.SelfImprovement
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.GaRunnerApplication
import com.example.media.VideoCacheSummary
import com.example.model.BudgetFoodSwap
import com.example.model.CoachExercise
import com.example.model.DietPreference
import com.example.model.ExerciseCategory
import com.example.model.FitnessGoal
import com.example.model.MealOptionDetail
import com.example.model.MealSlot
import com.example.model.RunMetricsCalculator
import com.example.model.StrengthDayPlan
import com.example.model.VisualPoseType
import com.example.model.WorkoutIntensity
import com.example.ui.components.CoachAvatarBadge
import com.example.ui.components.CoachPreferencesDialog
import com.example.ui.components.DualDietPlanMealCard
import com.example.ui.components.ExerciseVideoDetailDialog
import com.example.ui.components.ExerciseVideoThumbBadge
import com.example.ui.components.GuidedWorkoutTimerDialog
import com.example.ui.components.MonthlyBudgetSwapsCard
import com.example.ui.components.NeonCard
import com.example.ui.theme.AmberContainer
import com.example.ui.theme.AmberFlame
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
import com.example.viewmodel.CoachAiDietState
import com.example.viewmodel.CoachAiReportState
import com.example.viewmodel.DailyWorkoutSuggestion
import com.example.viewmodel.FitnessCoachUiState
import java.util.Locale
import kotlin.math.roundToInt

@Composable
fun FitnessCoachScreen(
    uiState: FitnessCoachUiState,
    onBack: () -> Unit,
    onStartGuidedRoutine: (String, ExerciseCategory, List<CoachExercise>) -> Unit,
    onToggleTimerPlayPause: () -> Unit,
    onToggleTimerVoice: () -> Unit,
    onNextExercise: () -> Unit,
    onPreviousExercise: () -> Unit,
    onDismissTimer: () -> Unit,
    onMarkRoutineDone: (String, ExerciseCategory, Int) -> Unit,
    onRotateOfflineDiet: () -> Unit,
    onGenerateAiDiet: () -> Unit,
    onLogMealOption: (MealSlot, MealOptionDetail) -> Unit,
    onLogBudgetSwap: (BudgetFoodSwap) -> Unit,
    onGenerateAiReport: () -> Unit,
    onSaveOfflineReport: () -> Unit,
    onUpdateCoachSettings: (FitnessGoal, DietPreference, WorkoutIntensity, Int, Boolean) -> Unit,
    onCacheRoutineVideos: (String, List<CoachExercise>) -> Unit = { _, _ -> },
    onClearVideoCache: () -> Unit = {},
    onPickCoachAvatar: () -> Unit = {}
) {
    val context = LocalContext.current
    val videoRepository = remember(context) {
        (context.applicationContext as GaRunnerApplication).exerciseVideoRepository
    }
    var selectedTab by rememberSaveable { mutableIntStateOf(0) } // 0=Overview, 1=Workouts, 2=Daily Diet, 3=Reports
    var selectedStrengthDay by rememberSaveable { mutableIntStateOf(uiState.todayDayOfWeekIndex) }
    var showSettingsDialog by remember { mutableStateOf(false) }
    var inspectedExercise by remember { mutableStateOf<Pair<CoachExercise, (() -> Unit)?>?>(null) }

    val todayStrengthPlan = uiState.weeklyStrengthPlan.firstOrNull { it.dayOfWeekIndex == uiState.todayDayOfWeekIndex }
        ?: uiState.weeklyStrengthPlan.firstOrNull()
    val viewedStrengthPlan = uiState.weeklyStrengthPlan.firstOrNull { it.dayOfWeekIndex == selectedStrengthDay }
        ?: todayStrengthPlan

    val isPoseCached: (VisualPoseType) -> Boolean = remember(uiState.videoCacheSummary.cachedSlugs) {
        { pose -> videoRepository.isPoseCachedOffline(pose) }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianVoid)
            .statusBarsPadding()
            .navigationBarsPadding(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Dedicated AI FITNESS COACH Top Bar with Official Coach Avatar
        item(key = "coach_topbar") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = ElevatedCard,
                        border = BorderStroke(1.dp, SurfaceStroke),
                        modifier = Modifier.size(48.dp)
                    ) {
                        IconButton(onClick = onBack, modifier = Modifier.testTag("coach_back_button")) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = "Back to dashboard",
                                tint = InkWhite
                            )
                        }
                    }
                    CoachAvatarBadge(
                        avatarPath = uiState.userProfile.coachAvatarPath,
                        size = 44.dp,
                        showEditBadge = uiState.userProfile.coachAvatarPath.isBlank(),
                        onClick = onPickCoachAvatar,
                        modifier = Modifier.testTag("coach_topbar_avatar")
                    )
                    Column {
                        Text(
                            text = "AI FITNESS COACH",
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontFamily = ChakraPetchFontFamily,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 1.sp
                            ),
                            color = InkWhite
                        )
                        Text(
                            text = "Coach Gaurav • ${uiState.nutritionProfile.fitnessGoal.shortLabel} • ₹${uiState.coachPreferences.monthlyFoodBudgetInr}/mo",
                            style = MaterialTheme.typography.bodySmall,
                            color = NeonVolt,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = ElevatedCard,
                    border = BorderStroke(1.dp, SurfaceStroke),
                    modifier = Modifier.size(48.dp)
                ) {
                    IconButton(
                        onClick = { showSettingsDialog = true },
                        modifier = Modifier.testTag("coach_settings_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Tune,
                            contentDescription = "Customize coach goals, budget, and workout intensity",
                            tint = NeonVolt
                        )
                    }
                }
            }
        }

        // 4-Section Switcher
        item(key = "coach_tabs") {
            val labels = listOf("Overview", "Workouts", "Daily Diet", "Reports")
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = ElevatedCard,
                border = BorderStroke(1.dp, SurfaceStroke),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    labels.forEachIndexed { idx, label ->
                        val active = selectedTab == idx
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(42.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (active) NeonVolt else Color.Transparent)
                                .clickable { selectedTab = idx }
                                .testTag("coach_tab_$idx"),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontWeight = if (active) FontWeight.Bold else FontWeight.Medium
                                ),
                                color = if (active) OnNeonDark else InkSecondary,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }

        when (selectedTab) {
            0 -> {
                // TAB 0: OVERVIEW — DAILY GPS TELEMETRY ANALYSIS + SMART DAILY SUGGESTION + QUICK HD VIDEO ROUTINES
                item(key = "coach_overview_hero") {
                    CoachOverviewHeroCard(
                        uiState = uiState,
                        onOpenReport = { selectedTab = 3 },
                        onOpenDiet = { selectedTab = 2 }
                    )
                }

                // Intelligent Running Coach: Automatic Daily Workout Suggestion Card
                item(key = "coach_daily_suggestion") {
                    SmartDailySuggestionCard(
                        suggestion = uiState.dailySuggestion,
                        coachAvatarPath = uiState.userProfile.coachAvatarPath,
                        onStartSuggested = {
                            if (uiState.dailySuggestion.suggestedExercises.isNotEmpty()) {
                                onStartGuidedRoutine(
                                    uiState.dailySuggestion.title,
                                    uiState.dailySuggestion.targetCategory,
                                    uiState.dailySuggestion.suggestedExercises
                                )
                            } else {
                                selectedTab = 1
                            }
                        }
                    )
                }

                // Pre-Run Warm-Up & Post-Run Cool-Down Fast Timers
                item(key = "coach_quick_routines") {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        RoutineQuickLaunchCard(
                            badge = "PRE-RUN",
                            title = "Warm-Up & Mobility",
                            subtitle = "${uiState.preRunWarmup.size} HD video drills • Timed",
                            accent = NeonVolt,
                            icon = Icons.Rounded.DirectionsRun,
                            onStart = {
                                onStartGuidedRoutine(
                                    "Pre-Run Warm-Up & Mobility",
                                    ExerciseCategory.PRE_RUN_WARMUP,
                                    uiState.preRunWarmup
                                )
                            },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("start_pre_run_warmup_button")
                        )
                        RoutineQuickLaunchCard(
                            badge = "POST-RUN",
                            title = "Cool-Down & Stretch",
                            subtitle = "${uiState.postRunCooldown.size} HD stretches • Recovery",
                            accent = CyberMint,
                            icon = Icons.Rounded.SelfImprovement,
                            onStart = {
                                onStartGuidedRoutine(
                                    "Post-Run Cool-Down & Recovery",
                                    ExerciseCategory.POST_RUN_COOLDOWN,
                                    uiState.postRunCooldown
                                )
                            },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("start_post_run_cooldown_button")
                        )
                    }
                }

                // Today's Adaptive Strength Plan Preview
                if (todayStrengthPlan != null) {
                    item(key = "today_strength_preview") {
                        StrengthPlanCard(
                            plan = todayStrengthPlan,
                            isToday = true,
                            isPoseCached = isPoseCached,
                            onInspectExercise = { ex ->
                                inspectedExercise = ex to {
                                    onStartGuidedRoutine(
                                        todayStrengthPlan.title,
                                        todayStrengthPlan.focusCategory,
                                        todayStrengthPlan.exercises
                                    )
                                }
                            },
                            onStartTimer = {
                                onStartGuidedRoutine(
                                    todayStrengthPlan.title,
                                    todayStrengthPlan.focusCategory,
                                    todayStrengthPlan.exercises
                                )
                            },
                            onCacheOffline = {
                                onCacheRoutineVideos(todayStrengthPlan.title, todayStrengthPlan.exercises)
                            },
                            onMarkComplete = {
                                onMarkRoutineDone(
                                    todayStrengthPlan.title,
                                    todayStrengthPlan.focusCategory,
                                    todayStrengthPlan.estimatedMinutes
                                )
                            },
                            onViewFullWeek = { selectedTab = 1 }
                        )
                    }
                }

                // Today's Coaching Action Bullets
                item(key = "overview_actions") {
                    NeonCard(modifier = Modifier.fillMaxWidth()) {
                        Text("TODAY'S ADAPTIVE ACTION PLAN", style = MaterialTheme.typography.labelMedium, color = NeonVolt)
                        Spacer(modifier = Modifier.height(8.dp))
                        uiState.todayReport.actionBullets.forEach { bullet ->
                            Row(
                                modifier = Modifier.padding(vertical = 4.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.Top
                            ) {
                                Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = CyberMint, modifier = Modifier.size(16.dp))
                                Text(text = bullet, style = MaterialTheme.typography.bodySmall, color = InkWhite)
                            }
                        }
                    }
                }
            }

            1 -> {
                // TAB 1: WORKOUTS — OFFLINE HD VIDEO CACHE + PRE-RUN WARM-UP, POST-RUN COOL-DOWN, WEEKLY STRENGTH
                item(key = "offline_video_cache_bar") {
                    val todayExercises = remember(uiState.preRunWarmup, uiState.postRunCooldown, todayStrengthPlan) {
                        uiState.preRunWarmup + uiState.postRunCooldown + (todayStrengthPlan?.exercises ?: emptyList())
                    }
                    OfflineVideoCacheCard(
                        summary = uiState.videoCacheSummary,
                        onCacheToday = { onCacheRoutineVideos("Today's Full Routine", todayExercises) },
                        onClearCache = onClearVideoCache
                    )
                }

                item(key = "warmup_preview_card") {
                    RoutinePreviewSectionCard(
                        title = "PRE-RUN WARM-UP & MOBILITY",
                        subtitle = "Real human HD videos • Slow-Mo & Replay • ${uiState.coachPreferences.workoutIntensity.label} intensity",
                        exercises = uiState.preRunWarmup,
                        accent = NeonVolt,
                        isPoseCached = isPoseCached,
                        onInspectExercise = { ex ->
                            inspectedExercise = ex to {
                                onStartGuidedRoutine(
                                    "Pre-Run Warm-Up & Mobility",
                                    ExerciseCategory.PRE_RUN_WARMUP,
                                    uiState.preRunWarmup
                                )
                            }
                        },
                        onCacheOffline = {
                            onCacheRoutineVideos("Pre-Run Warm-Up", uiState.preRunWarmup)
                        },
                        onStart = {
                            onStartGuidedRoutine(
                                "Pre-Run Warm-Up & Mobility",
                                ExerciseCategory.PRE_RUN_WARMUP,
                                uiState.preRunWarmup
                            )
                        }
                    )
                }

                item(key = "cooldown_preview_card") {
                    RoutinePreviewSectionCard(
                        title = "POST-RUN COOL-DOWN & STRETCHING",
                        subtitle = "Real human recovery stretches & breathing to prevent soreness",
                        exercises = uiState.postRunCooldown,
                        accent = CyberMint,
                        isPoseCached = isPoseCached,
                        onInspectExercise = { ex ->
                            inspectedExercise = ex to {
                                onStartGuidedRoutine(
                                    "Post-Run Cool-Down & Recovery",
                                    ExerciseCategory.POST_RUN_COOLDOWN,
                                    uiState.postRunCooldown
                                )
                            }
                        },
                        onCacheOffline = {
                            onCacheRoutineVideos("Post-Run Cool-Down", uiState.postRunCooldown)
                        },
                        onStart = {
                            onStartGuidedRoutine(
                                "Post-Run Cool-Down & Recovery",
                                ExerciseCategory.POST_RUN_COOLDOWN,
                                uiState.postRunCooldown
                            )
                        }
                    )
                }

                // Weekly Strength Split Selector
                item(key = "weekly_strength_header") {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            text = "WEEKLY STRENGTH PLAN (LEGS • CORE • ABS • FULL BODY)",
                            style = MaterialTheme.typography.labelMedium,
                            color = NeonVolt
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            uiState.weeklyStrengthPlan.forEach { dayPlan ->
                                val selected = dayPlan.dayOfWeekIndex == selectedStrengthDay
                                val isToday = dayPlan.dayOfWeekIndex == uiState.todayDayOfWeekIndex
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = if (selected) NeonVolt else ElevatedCard,
                                    border = BorderStroke(
                                        1.dp,
                                        when {
                                            selected -> NeonVolt
                                            isToday -> CyberMint
                                            else -> SurfaceStroke
                                        }
                                    ),
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(12.dp))
                                        .clickable { selectedStrengthDay = dayPlan.dayOfWeekIndex }
                                ) {
                                    Column(
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally
                                    ) {
                                        Text(
                                            text = dayPlan.dayShort.uppercase(Locale.US),
                                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                            color = if (selected) OnNeonDark else InkWhite
                                        )
                                        Text(
                                            text = if (isToday) "TODAY" else dayPlan.focusCategory.label.take(6),
                                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                                            color = if (selected) OnNeonDark else CyberMint
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                if (viewedStrengthPlan != null) {
                    item(key = "selected_day_strength_${viewedStrengthPlan.dayOfWeekIndex}") {
                        StrengthPlanCard(
                            plan = viewedStrengthPlan,
                            isToday = viewedStrengthPlan.dayOfWeekIndex == uiState.todayDayOfWeekIndex,
                            isPoseCached = isPoseCached,
                            onInspectExercise = { ex ->
                                inspectedExercise = ex to {
                                    onStartGuidedRoutine(
                                        viewedStrengthPlan.title,
                                        viewedStrengthPlan.focusCategory,
                                        viewedStrengthPlan.exercises
                                    )
                                }
                            },
                            onStartTimer = {
                                onStartGuidedRoutine(
                                    viewedStrengthPlan.title,
                                    viewedStrengthPlan.focusCategory,
                                    viewedStrengthPlan.exercises
                                )
                            },
                            onCacheOffline = {
                                onCacheRoutineVideos(viewedStrengthPlan.title, viewedStrengthPlan.exercises)
                            },
                            onMarkComplete = {
                                onMarkRoutineDone(
                                    viewedStrengthPlan.title,
                                    viewedStrengthPlan.focusCategory,
                                    viewedStrengthPlan.estimatedMinutes
                                )
                            },
                            onViewFullWeek = null
                        )
                    }
                }
            }

            2 -> {
                // TAB 2: FRESH DAILY DUAL VEG & NON-VEG DIET + MONTHLY BUDGET SWAPS
                item(key = "fresh_diet_header") {
                    FreshCoachDietHeaderCard(
                        uiState = uiState,
                        onGenerateAiDiet = onGenerateAiDiet,
                        onRotateOfflineDiet = onRotateOfflineDiet
                    )
                }

                val defaultNonVeg = uiState.nutritionProfile.dietPreference != DietPreference.VEG
                items(uiState.dualDailyDiet, key = { it.mealSlot.name }) { dualMeal ->
                    DualDietPlanMealCard(
                        meal = dualMeal,
                        defaultShowNonVeg = defaultNonVeg,
                        onLogOption = onLogMealOption
                    )
                }

                item(key = "monthly_budget_swaps") {
                    MonthlyBudgetSwapsCard(
                        monthlyBudgetInr = uiState.coachPreferences.monthlyFoodBudgetInr,
                        dailyBudgetInr = uiState.coachPreferences.dailyFoodBudgetInr,
                        swaps = uiState.budgetFoodSwaps,
                        onEditBudgetClick = { showSettingsDialog = true },
                        onLogSwap = onLogBudgetSwap
                    )
                }
            }

            else -> {
                // TAB 3: PERFORMANCE, NUTRITION & RECOVERY REPORTS (OFFLINE + OPTIONAL AI)
                item(key = "daily_report_card") {
                    DailyPerformanceReportCard(
                        uiState = uiState,
                        onGenerateAiReport = onGenerateAiReport,
                        onSaveOfflineReport = onSaveOfflineReport
                    )
                }

                if (uiState.recentCompletedWorkouts.isNotEmpty()) {
                    item(key = "completed_workouts_history") {
                        NeonCard(modifier = Modifier.fillMaxWidth()) {
                            Text("RECENT COACH WORKOUTS", style = MaterialTheme.typography.labelMedium, color = NeonVolt)
                            Spacer(modifier = Modifier.height(8.dp))
                            uiState.recentCompletedWorkouts.take(6).forEach { log ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 5.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(log.title, style = MaterialTheme.typography.bodyMedium, color = InkWhite)
                                        Text("${log.dateKey} • ${log.category.label}", style = MaterialTheme.typography.labelSmall, color = InkMuted)
                                    }
                                    Text(
                                        text = "${log.durationMinutes} min",
                                        style = MaterialTheme.typography.labelMedium.copy(fontFamily = JetBrainsMonoFontFamily),
                                        color = CyberMint
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // Individual Exercise HD Human Video Detail Modal (Slow-Mo, Replay, Step-by-Step)
    inspectedExercise?.let { (exercise, startRoutineAction) ->
        ExerciseVideoDetailDialog(
            exercise = exercise,
            coachAvatarPath = uiState.userProfile.coachAvatarPath,
            onStartRoutine = startRoutineAction?.let { action ->
                {
                    inspectedExercise = null
                    action()
                }
            },
            onDismiss = { inspectedExercise = null }
        )
    }

    // Interactive Guided Exercise Timer Modal with Real Human HD Videos
    uiState.activeTimer?.let { timerState ->
        GuidedWorkoutTimerDialog(
            state = timerState,
            coachAvatarPath = uiState.userProfile.coachAvatarPath,
            onTogglePlayPause = onToggleTimerPlayPause,
            onToggleVoice = onToggleTimerVoice,
            onNext = onNextExercise,
            onPrevious = onPreviousExercise,
            onDismiss = onDismissTimer
        )
    }

    // Coach Goal / Budget / Intensity / AI Toggle Settings
    if (showSettingsDialog) {
        CoachPreferencesDialog(
            currentGoal = uiState.nutritionProfile.fitnessGoal,
            currentDiet = uiState.nutritionProfile.dietPreference,
            currentPrefs = uiState.coachPreferences,
            onDismiss = { showSettingsDialog = false },
            onSave = onUpdateCoachSettings
        )
    }
}

@Composable
private fun SmartDailySuggestionCard(
    suggestion: DailyWorkoutSuggestion,
    coachAvatarPath: String,
    onStartSuggested: () -> Unit
) {
    NeonCard(modifier = Modifier.fillMaxWidth(), accentBorder = true) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            CoachAvatarBadge(avatarPath = coachAvatarPath, size = 40.dp)
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = suggestion.badge,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = ChakraPetchFontFamily,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.sp
                    ),
                    color = CyberMint
                )
                Text(
                    text = suggestion.title,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = InkWhite
                )
            }
        }
        Spacer(modifier = Modifier.height(8.dp))
        Text(text = suggestion.reason, style = MaterialTheme.typography.bodySmall, color = InkSecondary)
        Spacer(modifier = Modifier.height(8.dp))
        Surface(
            shape = RoundedCornerShape(10.dp),
            color = CyberMintContainer
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(Icons.Rounded.WaterDrop, contentDescription = null, tint = CyberMint, modifier = Modifier.size(15.dp))
                Text(text = suggestion.hydrationCue, style = MaterialTheme.typography.labelSmall, color = CyberMint)
            }
        }
        Spacer(modifier = Modifier.height(10.dp))
        Button(
            onClick = onStartSuggested,
            shape = RoundedCornerShape(12.dp),
            colors = ButtonDefaults.buttonColors(containerColor = NeonVolt, contentColor = OnNeonDark),
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .testTag("start_daily_suggested_workout_button")
        ) {
            Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text("Start HD Video Routine", fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun OfflineVideoCacheCard(
    summary: VideoCacheSummary,
    onCacheToday: () -> Unit,
    onClearCache: () -> Unit
) {
    val isDownloading = summary.activeDownloads.isNotEmpty()
    NeonCard(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "OFFLINE HD EXERCISE VIDEO CACHE",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = CyberMint
                )
                Text(
                    text = if (isDownloading) {
                        "Downloading ${summary.activeDownloads.size} HD clip(s)..."
                    } else {
                        "${summary.cachedFileCount} HD human clips cached (${String.format(Locale.US, "%.1f", summary.totalCacheMb)} MB) • CC0 License"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = InkSecondary
                )
            }
            if (summary.cachedFileCount > 0 && !isDownloading) {
                IconButton(
                    onClick = onClearCache,
                    modifier = Modifier.testTag("clear_offline_videos_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.DeleteOutline,
                        contentDescription = "Clear offline cached exercise videos",
                        tint = InkMuted
                    )
                }
            }
        }
        Spacer(modifier = Modifier.height(10.dp))
        OutlinedButton(
            onClick = onCacheToday,
            enabled = !isDownloading,
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.dp, NeonVolt.copy(alpha = 0.55f)),
            modifier = Modifier
                .fillMaxWidth()
                .height(46.dp)
                .testTag("cache_today_videos_offline_button")
        ) {
            if (isDownloading) {
                CircularProgressIndicator(modifier = Modifier.size(16.dp), color = NeonVolt, strokeWidth = 2.dp)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Caching Videos Offline...", color = NeonVolt)
            } else {
                Icon(Icons.Rounded.CloudDownload, contentDescription = null, tint = NeonVolt, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Download Today's HD Videos for Offline Use", color = NeonVolt, fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

@Composable
private fun CoachOverviewHeroCard(
    uiState: FitnessCoachUiState,
    onOpenReport: () -> Unit,
    onOpenDiet: () -> Unit
) {
    val report = uiState.todayReport
    NeonCard(modifier = Modifier.fillMaxWidth(), accentBorder = true) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text("TODAY'S COACHING BRIEF", style = MaterialTheme.typography.labelSmall, color = NeonVolt)
                Text(
                    text = report.headline,
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    color = InkWhite
                )
            }
            Surface(shape = RoundedCornerShape(10.dp), color = NeonVoltContainer) {
                Text(
                    text = if (uiState.coachPreferences.aiAssistanceEnabled) "AI + OFFLINE" else "OFFLINE MODE",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = NeonVolt,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Triple Score Row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            ScoreBadgeBox("PERFORMANCE", "${report.performanceScore}", NeonVolt, Modifier.weight(1f))
            ScoreBadgeBox("NUTRITION", "${report.nutritionScore}", CyberMint, Modifier.weight(1f))
            ScoreBadgeBox("RECOVERY", "${report.recoveryScore}", AmberFlame, Modifier.weight(1f))
        }

        Spacer(modifier = Modifier.height(12.dp))

        // GPS Run & Target Snapshot
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = ObsidianVoid,
            border = BorderStroke(1.dp, SurfaceStroke)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                val paceText = if (uiState.todayRunPaceSec > 0.0) "${RunMetricsCalculator.formatPace(uiState.todayRunPaceSec)} /km" else "--:--"
                Text(
                    text = "GPS Today: ${String.format(Locale.US, "%.2f", uiState.todayRunKm)} km • Pace $paceText • ${uiState.todayRunCalories} kcal",
                    style = MaterialTheme.typography.labelMedium.copy(fontFamily = JetBrainsMonoFontFamily),
                    color = InkWhite
                )
                Text(
                    text = "Dynamic Target: ${uiState.targets.totalTargetCalories} kcal • ${uiState.targets.proteinGrams}g P (7d: ${String.format(Locale.US, "%.1f", uiState.last7DaysKm)} km)",
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                    color = InkSecondary
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Button(
                onClick = onOpenDiet,
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = NeonVolt, contentColor = OnNeonDark),
                modifier = Modifier.weight(1f)
            ) {
                Text("Fresh Diet Plan", fontWeight = FontWeight.Bold)
            }
            OutlinedButton(
                onClick = onOpenReport,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, CyberMint.copy(alpha = 0.5f)),
                modifier = Modifier.weight(1f)
            ) {
                Text("Full Report", color = CyberMint)
            }
        }
    }
}

@Composable
private fun ScoreBadgeBox(label: String, value: String, accent: Color, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        color = ElevatedCardHigh,
        border = BorderStroke(1.dp, SurfaceStroke)
    ) {
        Column(
            modifier = Modifier.padding(vertical = 10.dp, horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(label, style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp), color = InkMuted)
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge.copy(
                    fontFamily = JetBrainsMonoFontFamily,
                    fontWeight = FontWeight.Bold
                ),
                color = accent
            )
        }
    }
}

@Composable
private fun RoutineQuickLaunchCard(
    badge: String,
    title: String,
    subtitle: String,
    accent: Color,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    onStart: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.clickable(onClick = onStart),
        shape = RoundedCornerShape(20.dp),
        color = ElevatedCard,
        border = BorderStroke(1.dp, accent.copy(alpha = 0.4f))
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(badge, style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = accent)
                Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(18.dp))
            }
            Text(title, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = InkWhite)
            Text(subtitle, style = MaterialTheme.typography.labelSmall, color = InkSecondary)
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = accent.copy(alpha = 0.16f)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 7.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Rounded.PlayArrow, contentDescription = null, tint = accent, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Start Timer", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = accent)
                }
            }
        }
    }
}

@Composable
private fun RoutinePreviewSectionCard(
    title: String,
    subtitle: String,
    exercises: List<CoachExercise>,
    accent: Color,
    isPoseCached: (VisualPoseType) -> Boolean,
    onInspectExercise: (CoachExercise) -> Unit,
    onCacheOffline: () -> Unit,
    onStart: () -> Unit
) {
    NeonCard(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.labelMedium, color = accent)
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = InkSecondary)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onCacheOffline) {
                    Icon(
                        imageVector = Icons.Rounded.CloudDownload,
                        contentDescription = "Cache routine HD videos offline",
                        tint = CyberMint
                    )
                }
                Button(
                    onClick = onStart,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = OnNeonDark),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                ) {
                    Icon(Icons.Rounded.Timer, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Start", fontWeight = FontWeight.Bold)
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            exercises.forEach { ex ->
                ExerciseCompactRow(
                    ex = ex,
                    isCachedOffline = isPoseCached(ex.poseType),
                    onClick = { onInspectExercise(ex) }
                )
            }
        }
    }
}

@Composable
private fun StrengthPlanCard(
    plan: StrengthDayPlan,
    isToday: Boolean,
    isPoseCached: (VisualPoseType) -> Boolean,
    onInspectExercise: (CoachExercise) -> Unit,
    onStartTimer: () -> Unit,
    onCacheOffline: () -> Unit,
    onMarkComplete: () -> Unit,
    onViewFullWeek: (() -> Unit)?
) {
    NeonCard(modifier = Modifier.fillMaxWidth(), accentBorder = isToday) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Rounded.FitnessCenter, contentDescription = null, tint = NeonVolt, modifier = Modifier.size(18.dp))
                Text(
                    text = "${plan.dayShort.uppercase(Locale.US)} • ${plan.focusCategory.label.uppercase(Locale.US)}",
                    style = MaterialTheme.typography.labelMedium,
                    color = NeonVolt
                )
            }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "~${plan.estimatedMinutes} min",
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                    color = CyberMint
                )
                IconButton(onClick = onCacheOffline, modifier = Modifier.size(32.dp)) {
                    Icon(
                        imageVector = Icons.Rounded.CloudDownload,
                        contentDescription = "Cache day strength videos offline",
                        tint = CyberMint,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(4.dp))
        Text(plan.title, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = InkWhite)
        Spacer(modifier = Modifier.height(4.dp))
        Text(plan.coachTip, style = MaterialTheme.typography.bodySmall, color = InkSecondary)

        if (plan.safetyAdjusted) {
            Spacer(modifier = Modifier.height(6.dp))
            Surface(shape = RoundedCornerShape(8.dp), color = AmberContainer) {
                Row(
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Icon(Icons.Rounded.Shield, contentDescription = null, tint = AmberFlame, modifier = Modifier.size(14.dp))
                    Text("Volume safely lowered for your running load & recovery", style = MaterialTheme.typography.labelSmall, color = AmberFlame)
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            plan.exercises.forEach { ex ->
                ExerciseCompactRow(
                    ex = ex,
                    isCachedOffline = isPoseCached(ex.poseType),
                    onClick = { onInspectExercise(ex) }
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Button(
                onClick = onStartTimer,
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = NeonVolt, contentColor = OnNeonDark),
                modifier = Modifier
                    .weight(1f)
                    .testTag("start_strength_timer_button")
            ) {
                Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(17.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("HD Video Timer", fontWeight = FontWeight.Bold)
            }
            OutlinedButton(
                onClick = onMarkComplete,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, CyberMint.copy(alpha = 0.5f)),
                modifier = Modifier.weight(1f)
            ) {
                Text("Mark Done", color = CyberMint)
            }
        }

        if (onViewFullWeek != null) {
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "View all 7 days (Legs, Core, Abs, Full Body) →",
                style = MaterialTheme.typography.labelMedium,
                color = NeonVolt,
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .clickable(onClick = onViewFullWeek)
                    .padding(vertical = 4.dp)
            )
        }
    }
}

@Composable
private fun ExerciseCompactRow(
    ex: CoachExercise,
    isCachedOffline: Boolean,
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .testTag("exercise_video_row_${ex.id}"),
        shape = RoundedCornerShape(12.dp),
        color = ElevatedCardHigh,
        border = BorderStroke(1.dp, if (isCachedOffline) CyberMint.copy(alpha = 0.35f) else SurfaceStroke)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(10.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            ExerciseVideoThumbBadge(
                isCachedOffline = isCachedOffline,
                modifier = Modifier.size(58.dp)
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(ex.name, style = MaterialTheme.typography.titleSmall, color = InkWhite, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(
                    text = if (ex.sets > 1) "${ex.sets} sets • ${ex.repsHint.ifBlank { "${ex.durationSec}s" }} • Rest ${ex.restSec}s"
                    else "${ex.durationSec}s • ${ex.targetMuscles}",
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                    color = CyberMint
                )
                Text(
                    text = "Tap for HD human video, slow-mo & form guide",
                    style = MaterialTheme.typography.labelSmall,
                    color = InkMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun FreshCoachDietHeaderCard(
    uiState: FitnessCoachUiState,
    onGenerateAiDiet: () -> Unit,
    onRotateOfflineDiet: () -> Unit
) {
    NeonCard(modifier = Modifier.fillMaxWidth(), accentBorder = true) {
        Text("FRESH DYNAMIC INDIAN DIET PLAN", style = MaterialTheme.typography.labelMedium, color = NeonVolt)
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = "Both Veg & Non-Veg options • Anti-repetition rotation active • Target ${uiState.targets.totalTargetCalories} kcal / ${uiState.targets.proteinGrams}g protein",
            style = MaterialTheme.typography.bodySmall,
            color = InkSecondary
        )
        Spacer(modifier = Modifier.height(10.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (uiState.coachPreferences.aiAssistanceEnabled) {
                Button(
                    onClick = onGenerateAiDiet,
                    enabled = uiState.aiDietState !is CoachAiDietState.Loading,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = NeonVolt, contentColor = OnNeonDark),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("coach_generate_ai_diet_button")
                ) {
                    if (uiState.aiDietState is CoachAiDietState.Loading) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp), color = OnNeonDark, strokeWidth = 2.dp)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Generating...", fontWeight = FontWeight.Bold)
                    } else {
                        Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(17.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Fresh AI Plan", fontWeight = FontWeight.Bold)
                    }
                }
            }

            OutlinedButton(
                onClick = onRotateOfflineDiet,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, CyberMint.copy(alpha = 0.55f)),
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .testTag("coach_rotate_offline_diet_button")
            ) {
                Icon(Icons.Rounded.Refresh, contentDescription = null, tint = CyberMint, modifier = Modifier.size(17.dp))
                Spacer(modifier = Modifier.width(5.dp))
                Text("Rotate Offline", color = CyberMint)
            }
        }

        when (val st = uiState.aiDietState) {
            is CoachAiDietState.Success -> {
                Spacer(modifier = Modifier.height(8.dp))
                Text(st.note, style = MaterialTheme.typography.bodySmall, color = CyberMint)
            }
            is CoachAiDietState.Error -> {
                Spacer(modifier = Modifier.height(8.dp))
                Surface(shape = RoundedCornerShape(10.dp), color = CrimsonContainer) {
                    Row(modifier = Modifier.padding(10.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Rounded.ErrorOutline, contentDescription = null, tint = CrimsonStop, modifier = Modifier.size(16.dp))
                        Text(st.message, style = MaterialTheme.typography.bodySmall, color = InkWhite)
                    }
                }
            }
            else -> Unit
        }
    }
}

@Composable
private fun DailyPerformanceReportCard(
    uiState: FitnessCoachUiState,
    onGenerateAiReport: () -> Unit,
    onSaveOfflineReport: () -> Unit
) {
    val report = uiState.todayReport
    NeonCard(modifier = Modifier.fillMaxWidth(), accentBorder = true) {
        Text("DAILY PERFORMANCE, NUTRITION & RECOVERY REPORT", style = MaterialTheme.typography.labelMedium, color = NeonVolt)
        Spacer(modifier = Modifier.height(6.dp))
        Text(report.headline, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = InkWhite)

        Spacer(modifier = Modifier.height(10.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            ScoreBadgeBox("FITNESS", "${report.performanceScore}", NeonVolt, Modifier.weight(1f))
            ScoreBadgeBox("DIET", "${report.nutritionScore}", CyberMint, Modifier.weight(1f))
            ScoreBadgeBox("RECOVERY", "${report.recoveryScore}", AmberFlame, Modifier.weight(1f))
        }

        Spacer(modifier = Modifier.height(12.dp))
        ReportSectionBlock("GPS Activity & Workouts", report.activitySummary)
        Spacer(modifier = Modifier.height(8.dp))
        ReportSectionBlock("Nutrition & Budget Balance", report.nutritionSummary)
        Spacer(modifier = Modifier.height(8.dp))
        ReportSectionBlock("Recovery & Readiness", report.recoverySummary)

        Spacer(modifier = Modifier.height(12.dp))

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            if (uiState.coachPreferences.aiAssistanceEnabled) {
                Button(
                    onClick = onGenerateAiReport,
                    enabled = uiState.aiReportState !is CoachAiReportState.Loading,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = NeonVolt, contentColor = OnNeonDark),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("generate_ai_coach_report_button")
                ) {
                    if (uiState.aiReportState is CoachAiReportState.Loading) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp), color = OnNeonDark, strokeWidth = 2.dp)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Analyzing...", fontWeight = FontWeight.Bold)
                    } else {
                        Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(17.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("AI Deep Report", fontWeight = FontWeight.Bold)
                    }
                }
            }
            OutlinedButton(
                onClick = onSaveOfflineReport,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, SurfaceStroke),
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
            ) {
                Text("Save Snapshot", color = InkWhite)
            }
        }

        val liveAiText = when (val st = uiState.aiReportState) {
            is CoachAiReportState.Streaming -> st.text
            is CoachAiReportState.Success -> st.text
            else -> report.aiDeepAnalysis
        }

        if (liveAiText.isNotBlank()) {
            Spacer(modifier = Modifier.height(12.dp))
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = ObsidianVoid,
                border = BorderStroke(1.dp, CyberMint.copy(alpha = 0.4f))
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("AI PERSONAL COACH INSIGHTS", style = MaterialTheme.typography.labelSmall, color = CyberMint)
                    Text(liveAiText, style = MaterialTheme.typography.bodySmall, color = InkWhite)
                }
            }
        }

        if (uiState.aiReportState is CoachAiReportState.Error) {
            Spacer(modifier = Modifier.height(8.dp))
            Surface(shape = RoundedCornerShape(10.dp), color = CrimsonContainer) {
                Text(
                    text = uiState.aiReportState.message,
                    style = MaterialTheme.typography.bodySmall,
                    color = InkWhite,
                    modifier = Modifier.padding(10.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))
        Text(
            text = "Safe Coaching Guardrail: All exercise loads and nutrition values are general fitness estimates saved locally. Stop any exercise immediately if you feel sharp pain.",
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
            color = InkMuted
        )
    }
}

@Composable
private fun ReportSectionBlock(title: String, body: String) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = ElevatedCardHigh,
        border = BorderStroke(1.dp, SurfaceStroke)
    ) {
        Column(modifier = Modifier.fillMaxWidth().padding(10.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(title.uppercase(Locale.US), style = MaterialTheme.typography.labelSmall, color = CyberMint)
            Text(body, style = MaterialTheme.typography.bodySmall, color = InkWhite)
        }
    }
}
