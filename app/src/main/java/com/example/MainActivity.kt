package com.example

import android.content.Intent
import android.graphics.Color as AndroidColor
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.DirectionsRun
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Restaurant
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.DirectionsRun
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.ai.configureAppCheck
import com.example.model.RunSession
import com.example.ui.components.GaVoiceAssistantSheet
import com.example.ui.components.GaVoiceFloatingMicButton
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.FitnessCoachScreen
import com.example.ui.screens.HistoryScreen
import com.example.ui.screens.LiveRunScreen
import com.example.ui.screens.NutritionScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.RunDetailScreen
import com.example.ui.screens.SplashScreen
import com.example.ui.theme.CarbonSurface
import com.example.ui.theme.ElevatedCard
import com.example.ui.theme.GaRunnerTheme
import com.example.ui.theme.InkMuted
import com.example.ui.theme.InkWhite
import com.example.ui.theme.NeonVolt
import com.example.ui.theme.NeonVoltContainer
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.SurfaceStroke
import com.example.viewmodel.FitnessCoachViewModel
import com.example.viewmodel.GaRunnerViewModel
import com.example.viewmodel.NutritionViewModel
import com.example.viewmodel.VoiceAssistantViewModel
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private object GaRoutes {
    const val DASHBOARD = "dashboard"
    const val TRACK = "track"
    const val NUTRITION = "nutrition"
    const val HISTORY = "history"
    const val PROFILE = "profile"
    const val FITNESS_COACH = "fitness_coach"
    const val RUN_DETAIL = "run_detail/{runId}"
    fun runDetail(runId: Long) = "run_detail/$runId"
}

private data class BottomNavItem(
    val route: String,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Configure Firebase App Check with launch intent before any UI, ViewModels, or Firebase calls
        configureAppCheck(this, intent)

        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT)
        )
        setContent {
            GaRunnerTheme {
                GaRunnerRoot()
            }
        }
    }
}

@Composable
private fun GaRunnerRoot(
    viewModel: GaRunnerViewModel = viewModel(),
    nutritionViewModel: NutritionViewModel = viewModel(),
    fitnessCoachViewModel: FitnessCoachViewModel = viewModel(),
    voiceAssistantViewModel: VoiceAssistantViewModel = viewModel()
) {
    var showSplash by rememberSaveable { mutableStateOf(true) }
    val rootUiState by viewModel.uiState.collectAsStateWithLifecycle()

    AnimatedContent(
        targetState = showSplash,
        transitionSpec = { fadeIn() togetherWith fadeOut() },
        label = "splash_transition"
    ) { isSplash ->
        if (isSplash) {
            SplashScreen(
                coachAvatarPath = rootUiState.userProfile.coachAvatarPath,
                onFinished = { showSplash = false }
            )
        } else {
            GaRunnerAppShell(
                viewModel = viewModel,
                nutritionViewModel = nutritionViewModel,
                fitnessCoachViewModel = fitnessCoachViewModel,
                voiceAssistantViewModel = voiceAssistantViewModel
            )
        }
    }
}

@Composable
private fun GaRunnerAppShell(
    viewModel: GaRunnerViewModel,
    nutritionViewModel: NutritionViewModel,
    fitnessCoachViewModel: FitnessCoachViewModel,
    voiceAssistantViewModel: VoiceAssistantViewModel
) {
    val context = LocalContext.current
    val navController = rememberNavController()
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val nutritionUiState by nutritionViewModel.uiState.collectAsStateWithLifecycle()
    val coachUiState by fitnessCoachViewModel.uiState.collectAsStateWithLifecycle()
    val voiceUiState by voiceAssistantViewModel.uiState.collectAsStateWithLifecycle()
    val snackbarMessage by viewModel.snackbarMessage.collectAsStateWithLifecycle()
    val nutritionSnackbarMessage by nutritionViewModel.snackbarMessage.collectAsStateWithLifecycle()
    val coachSnackbarMessage by fitnessCoachViewModel.snackbarMessage.collectAsStateWithLifecycle()
    val voiceSnackbarMessage by voiceAssistantViewModel.snackbarMessage.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    var pendingSingleRunPdf by remember { mutableStateOf<RunSession?>(null) }

    // CSV Document Launcher
    val csvDocumentLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/csv")
    ) { uri ->
        if (uri != null) viewModel.exportHistoryToUri(uri)
    }

    // Full Report PDF Document Launcher
    val fullPdfDocumentLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/pdf")
    ) { uri ->
        if (uri != null) viewModel.exportFullPdfToUri(uri)
    }

    // Single Workout PDF Document Launcher
    val singleRunPdfLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/pdf")
    ) { uri ->
        val run = pendingSingleRunPdf
        pendingSingleRunPdf = null
        if (uri != null && run != null) {
            viewModel.exportSingleRunPdfToUri(uri, run)
        }
    }

    // Zero-Permission Android Photo Picker for Official Gaurav Agnihotri Coach Avatar
    val coachPhotoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) viewModel.updateCoachAvatarPhoto(uri)
    }

    val launchPickCoachPhoto: () -> Unit = {
        coachPhotoPickerLauncher.launch(
            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
        )
    }

    val launchSaveCsv: () -> Unit = {
        val stamp = SimpleDateFormat("yyyyMMdd_HHmm", Locale.US).format(Date())
        csvDocumentLauncher.launch("GA_Runner_History_$stamp.csv")
    }

    val launchShareCsv: () -> Unit = {
        viewModel.prepareShareCsv { intent ->
            context.startActivity(Intent.createChooser(intent, "Share Running History CSV"))
        }
    }

    val launchSaveFullPdf: () -> Unit = {
        val stamp = SimpleDateFormat("yyyyMMdd_HHmm", Locale.US).format(Date())
        fullPdfDocumentLauncher.launch("GA_Runner_Report_$stamp.pdf")
    }

    val launchShareFullPdf: () -> Unit = {
        viewModel.prepareShareFullPdf { intent ->
            context.startActivity(Intent.createChooser(intent, "Share Training Report PDF"))
        }
    }

    val launchSaveSingleRunPdf: (RunSession) -> Unit = { run ->
        pendingSingleRunPdf = run
        val stamp = SimpleDateFormat("yyyyMMdd_HHmm", Locale.US).format(Date(run.startTimeMillis))
        singleRunPdfLauncher.launch("GA_Runner_Workout_$stamp.pdf")
    }

    val launchShareSingleRunPdf: (RunSession) -> Unit = { run ->
        viewModel.prepareShareSingleRunPdf(run) { intent ->
            context.startActivity(Intent.createChooser(intent, "Share Workout Report PDF"))
        }
    }

    LaunchedEffect(snackbarMessage) {
        snackbarMessage?.let { msg ->
            snackbarHostState.showSnackbar(msg)
            viewModel.clearSnackbar()
        }
    }

    LaunchedEffect(nutritionSnackbarMessage) {
        nutritionSnackbarMessage?.let { msg ->
            snackbarHostState.showSnackbar(msg)
            nutritionViewModel.clearSnackbar()
        }
    }

    LaunchedEffect(coachSnackbarMessage) {
        coachSnackbarMessage?.let { msg ->
            snackbarHostState.showSnackbar(msg)
            fitnessCoachViewModel.clearSnackbar()
        }
    }

    LaunchedEffect(voiceSnackbarMessage) {
        voiceSnackbarMessage?.let { msg ->
            snackbarHostState.showSnackbar(msg)
            voiceAssistantViewModel.clearSnackbar()
        }
    }

    val navItems = remember {
        listOf(
            BottomNavItem(
                route = GaRoutes.DASHBOARD,
                labelRes = R.string.nav_dashboard,
                selectedIcon = Icons.Rounded.Dashboard,
                unselectedIcon = Icons.Outlined.Dashboard,
                testTag = "nav_dashboard"
            ),
            BottomNavItem(
                route = GaRoutes.TRACK,
                labelRes = R.string.nav_run,
                selectedIcon = Icons.Rounded.DirectionsRun,
                unselectedIcon = Icons.Outlined.DirectionsRun,
                testTag = "nav_track"
            ),
            BottomNavItem(
                route = GaRoutes.NUTRITION,
                labelRes = R.string.nav_nutrition,
                selectedIcon = Icons.Rounded.Restaurant,
                unselectedIcon = Icons.Outlined.Restaurant,
                testTag = "nav_nutrition"
            ),
            BottomNavItem(
                route = GaRoutes.HISTORY,
                labelRes = R.string.nav_history,
                selectedIcon = Icons.Rounded.History,
                unselectedIcon = Icons.Outlined.History,
                testTag = "nav_history"
            ),
            BottomNavItem(
                route = GaRoutes.PROFILE,
                labelRes = R.string.nav_profile,
                selectedIcon = Icons.Rounded.Person,
                unselectedIcon = Icons.Outlined.Person,
                testTag = "nav_profile"
            )
        )
    }

    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route
    val showBottomBar = currentRoute in navItems.map { it.route }

    fun navigateToTab(route: String) {
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    Scaffold(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianVoid),
        containerColor = ObsidianVoid,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        snackbarHost = {
            SnackbarHost(
                hostState = snackbarHostState,
                modifier = Modifier.padding(bottom = if (showBottomBar) 8.dp else 16.dp)
            ) { data ->
                Snackbar(
                    snackbarData = data,
                    containerColor = ElevatedCard,
                    contentColor = InkWhite,
                    actionColor = NeonVolt,
                    shape = RoundedCornerShape(14.dp)
                )
            }
        },
        bottomBar = {
            if (showBottomBar) {
                NavigationBar(
                    containerColor = CarbonSurface,
                    tonalElevation = 0.dp,
                    windowInsets = WindowInsets.navigationBars,
                    modifier = Modifier.drawBehind {
                        drawLine(
                            color = SurfaceStroke,
                            start = Offset(0f, 0f),
                            end = Offset(size.width, 0f),
                            strokeWidth = 1.dp.toPx()
                        )
                    }
                ) {
                    navItems.forEach { item ->
                        val selected = currentRoute == item.route
                        NavigationBarItem(
                            selected = selected,
                            onClick = { navigateToTab(item.route) },
                            icon = {
                                Icon(
                                    imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                    contentDescription = stringResource(item.labelRes)
                                )
                            },
                            label = {
                                Text(
                                    text = stringResource(item.labelRes),
                                    style = MaterialTheme.typography.labelSmall
                                )
                            },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = NeonVolt,
                                selectedTextColor = NeonVolt,
                                unselectedIconColor = InkMuted,
                                unselectedTextColor = InkMuted,
                                indicatorColor = NeonVoltContainer
                            ),
                            modifier = Modifier.testTag(item.testTag)
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(bottom = if (showBottomBar) innerPadding.calculateBottomPadding() else 0.dp)
        ) {
            NavHost(
                navController = navController,
                startDestination = GaRoutes.DASHBOARD,
                modifier = Modifier.fillMaxSize()
            ) {
                composable(GaRoutes.DASHBOARD) {
                    DashboardScreen(
                        uiState = uiState,
                        onSelectPeriod = viewModel::selectPeriod,
                        onStartRunClick = { navigateToTab(GaRoutes.TRACK) },
                        onOpenProfileClick = { navigateToTab(GaRoutes.PROFILE) },
                        onOpenFitnessCoach = { navController.navigate(GaRoutes.FITNESS_COACH) },
                        onShiftCalendarMonth = viewModel::shiftCalendarMonth,
                        onAddWater = viewModel::addWater,
                        onUndoWater = viewModel::undoWater,
                        onToggleRestDay = viewModel::toggleRestDay
                    )
                }

                composable(GaRoutes.FITNESS_COACH) {
                    FitnessCoachScreen(
                        uiState = coachUiState,
                        onBack = { navController.popBackStack() },
                        onStartGuidedRoutine = fitnessCoachViewModel::startGuidedRoutine,
                        onToggleTimerPlayPause = fitnessCoachViewModel::toggleTimerPlayPause,
                        onToggleTimerVoice = fitnessCoachViewModel::toggleTimerVoice,
                        onNextExercise = fitnessCoachViewModel::nextExerciseInTimer,
                        onPreviousExercise = fitnessCoachViewModel::previousExerciseInTimer,
                        onDismissTimer = fitnessCoachViewModel::dismissWorkoutTimer,
                        onMarkRoutineDone = fitnessCoachViewModel::markRoutineCompletedManually,
                        onRotateOfflineDiet = fitnessCoachViewModel::rotateFreshOfflineDiet,
                        onGenerateAiDiet = fitnessCoachViewModel::generateFreshAiDietPlan,
                        onLogMealOption = fitnessCoachViewModel::logMealOption,
                        onLogBudgetSwap = fitnessCoachViewModel::logBudgetSwap,
                        onGenerateAiReport = fitnessCoachViewModel::generateAiDailyReport,
                        onSaveOfflineReport = fitnessCoachViewModel::saveOfflineDailyReportSnapshot,
                        onUpdateCoachSettings = fitnessCoachViewModel::updateCoachSettings,
                        onCacheRoutineVideos = fitnessCoachViewModel::cacheRoutineVideosOffline,
                        onClearVideoCache = fitnessCoachViewModel::clearOfflineVideoCache,
                        onPickCoachAvatar = launchPickCoachPhoto
                    )
                }

                composable(GaRoutes.TRACK) {
                    LiveRunScreen(
                        uiState = uiState,
                        onRequestPreviewLocation = viewModel::requestPreviewLocation,
                        onStartRun = viewModel::startRun,
                        onPauseRun = viewModel::pauseRun,
                        onResumeRun = viewModel::resumeRun,
                        onStopAndSaveRun = viewModel::stopAndSaveRun,
                        onStopAndDiscardRun = viewModel::stopAndDiscardRun,
                        onToggleVoice = viewModel::toggleVoiceAnnouncements,
                        onUpdateIntervalConfig = viewModel::updateIntervalConfig,
                        buildSosMessage = viewModel::buildSosMessage,
                        onOpenSavedRun = { runId ->
                            navController.navigate(GaRoutes.runDetail(runId))
                        },
                        onClearSavedBanner = viewModel::clearSavedRunBanner
                    )
                }

                composable(GaRoutes.NUTRITION) {
                    NutritionScreen(
                        uiState = nutritionUiState,
                        onGenerateAiPlan = nutritionViewModel::generateAiDietPlan,
                        onApplyOfflinePlan = nutritionViewModel::applyOfflineStarterPlan,
                        onAskCoach = nutritionViewModel::askNutritionCoach,
                        onLogCatalogFood = nutritionViewModel::logCatalogFood,
                        onLogCustomFood = nutritionViewModel::logCustomFood,
                        onLogMealPlanItem = nutritionViewModel::logMealPlanItem,
                        onDeleteFoodLog = nutritionViewModel::deleteFoodLog,
                        onUpdateCustomMeal = nutritionViewModel::updateCustomMeal,
                        onUpdatePreferences = nutritionViewModel::updateNutritionPreferences,
                        onLogSleep = nutritionViewModel::logSleep,
                        onLogBodyWeight = nutritionViewModel::logBodyWeight,
                        onAddWater = nutritionViewModel::addWater,
                        onUndoWater = nutritionViewModel::undoWater
                    )
                }

                composable(GaRoutes.HISTORY) {
                    HistoryScreen(
                        runs = uiState.runs,
                        onRunClick = { runId ->
                            navController.navigate(GaRoutes.runDetail(runId))
                        },
                        onExportCsvSave = launchSaveCsv,
                        onExportCsvShare = launchShareCsv,
                        onExportPdfSave = launchSaveFullPdf,
                        onExportPdfShare = launchShareFullPdf,
                        onStartFirstRun = { navigateToTab(GaRoutes.TRACK) }
                    )
                }

                composable(GaRoutes.PROFILE) {
                    ProfileScreen(
                        profile = uiState.userProfile,
                        totalRunsCount = uiState.runs.size,
                        lastKnownLocation = uiState.liveRun.lastKnownLocation,
                        onUpdateRunnerName = viewModel::updateRunnerName,
                        onUpdateBodyMetrics = viewModel::updateBodyMetrics,
                        onUpdateDailyGoal = viewModel::updateDailyGoal,
                        onToggleVoice = viewModel::toggleVoiceAnnouncements,
                        onUpdateVoiceIntervalMeters = viewModel::updateVoiceIntervalMeters,
                        onTestVoice = voiceAssistantViewModel::speakTestVoice,
                        onOpenVoiceAssistant = voiceAssistantViewModel::openAssistantSheet,
                        onToggleBatterySaver = viewModel::toggleBatterySaverGps,
                        onUpdateHydrationSettings = viewModel::updateHydrationSettings,
                        onUpdateSosSettings = viewModel::updateSosSettings,
                        buildSosMessage = viewModel::buildSosMessage,
                        onExportCsvSave = launchSaveCsv,
                        onExportCsvShare = launchShareCsv,
                        onExportPdfSave = launchSaveFullPdf,
                        onExportPdfShare = launchShareFullPdf,
                        onPickCoachAvatar = launchPickCoachPhoto
                    )
                }

                composable(
                    route = GaRoutes.RUN_DETAIL,
                    arguments = listOf(navArgument("runId") { type = NavType.LongType })
                ) { entry ->
                    val runId = entry.arguments?.getLong("runId") ?: -1L
                    val run by viewModel.observeRun(runId).collectAsStateWithLifecycle(initialValue = null)
                    RunDetailScreen(
                        run = run,
                        onBack = { navController.popBackStack() },
                        onSaveNotes = viewModel::updateRunNotes,
                        onDeleteRun = viewModel::deleteRun,
                        onExportRunPdf = launchSaveSingleRunPdf,
                        onShareRunPdf = launchShareSingleRunPdf
                    )
                }
            }

            // Floating GA Voice Assistant Mic & Quick Mute Controls (accessible across all screens)
            GaVoiceFloatingMicButton(
                uiState = voiceUiState,
                onOpenAssistant = voiceAssistantViewModel::openAssistantSheet,
                onToggleMute = voiceAssistantViewModel::toggleMute,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(
                        end = 16.dp,
                        bottom = if (currentRoute == GaRoutes.TRACK) 92.dp else 16.dp
                    )
            )
        }
    }

    if (voiceUiState.isSheetOpen) {
        GaVoiceAssistantSheet(
            uiState = voiceUiState,
            onDismiss = voiceAssistantViewModel::closeAssistantSheet,
            onToggleListening = voiceAssistantViewModel::toggleListening,
            onSystemSpeechResult = voiceAssistantViewModel::onSystemSpeechResult,
            onSubmitTextCommand = voiceAssistantViewModel::submitTextCommand,
            onToggleMute = voiceAssistantViewModel::toggleMute,
            onCycleLanguage = voiceAssistantViewModel::cycleLanguage,
            onClearChat = voiceAssistantViewModel::clearConversation,
            onRefreshPermissions = voiceAssistantViewModel::refreshPermissionsAndAudio,
            onTestVoice = voiceAssistantViewModel::speakTestVoice,
            onSaveSettings = voiceAssistantViewModel::updateSettings
        )
    }
}
