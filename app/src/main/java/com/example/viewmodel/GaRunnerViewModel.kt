package com.example.viewmodel

import android.app.Application
import android.content.Intent
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.GaRunnerApplication
import com.example.data.repository.CsvExporter
import com.example.data.repository.PdfReportExporter
import com.example.model.AchievementBadge
import com.example.model.CalendarDaySummary
import com.example.model.IntervalConfig
import com.example.model.PeriodSummary
import com.example.model.PersonalRecords
import com.example.model.RecoveryLevel
import com.example.model.RecoveryRecommendation
import com.example.model.RestDayLog
import com.example.model.RunMetricsCalculator
import com.example.model.RunSession
import com.example.model.StatsPeriod
import com.example.model.UserProfile
import com.example.model.WaterLog
import com.example.tracking.HydrationReminderReceiver
import com.example.tracking.LiveRunState
import com.example.tracking.RunTrackingService
import com.example.tracking.TrackingStateHolder
import com.example.tracking.VoiceCoach
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.Calendar
import java.util.Locale

data class GaRunnerUiState(
    val runs: List<RunSession> = emptyList(),
    val userProfile: UserProfile = UserProfile(),
    val selectedPeriod: StatsPeriod = StatsPeriod.DAILY,
    val todayDistanceKm: Double = 0.0,
    val periodSummary: PeriodSummary = PeriodSummary(
        period = StatsPeriod.DAILY,
        totalDistanceKm = 0.0,
        totalDurationMillis = 0L,
        totalCalories = 0.0,
        totalRuns = 0,
        avgPaceSecPerKm = 0.0,
        bars = emptyList()
    ),
    val personalRecords: PersonalRecords = PersonalRecords(),
    val badges: List<AchievementBadge> = emptyList(),
    val liveRun: LiveRunState = LiveRunState(),
    // Upgraded local features
    val todayWaterMl: Int = 0,
    val calendarYear: Int = Calendar.getInstance().get(Calendar.YEAR),
    val calendarMonth: Int = Calendar.getInstance().get(Calendar.MONTH),
    val calendarDays: List<CalendarDaySummary> = emptyList(),
    val thisWeekDistanceKm: Double = 0.0,
    val thisWeekActiveDays: Int = 0,
    val thisWeekRestDays: Int = 0,
    val recovery: RecoveryRecommendation = RecoveryRecommendation(
        level = RecoveryLevel.READY,
        readinessScore = 92,
        headline = "Fresh Legs — Ready to Go!",
        advice = "Start with a warm-up and aim for your daily goal.",
        last7DaysKm = 0.0,
        restDaysThisWeek = 0,
        isTodayRestDay = false
    )
)

private data class CoreInputs(
    val runs: List<RunSession>,
    val profile: UserProfile,
    val waterLogs: List<WaterLog>,
    val restDays: List<RestDayLog>
)

private data class UiControls(
    val period: StatsPeriod,
    val calYearMonth: Pair<Int, Int>,
    val live: LiveRunState
)

class GaRunnerViewModel(application: Application) : AndroidViewModel(application) {

    private val app = application as GaRunnerApplication
    private val runRepository = app.runRepository
    private val prefsRepository = app.userPreferencesRepository

    private val initialCal = Calendar.getInstance()
    private val _selectedPeriod = MutableStateFlow(StatsPeriod.DAILY)
    private val _calendarYearMonth = MutableStateFlow(
        initialCal.get(Calendar.YEAR) to initialCal.get(Calendar.MONTH)
    )
    private val _snackbarMessage = MutableStateFlow<String?>(null)
    val snackbarMessage: StateFlow<String?> = _snackbarMessage.asStateFlow()

    private var previewVoiceCoach: VoiceCoach? = null

    private val coreInputsFlow = combine(
        runRepository.allRuns,
        prefsRepository.userProfileFlow,
        runRepository.allWaterLogs,
        runRepository.allRestDays
    ) { runs, profile, waterLogs, restDays ->
        CoreInputs(runs, profile, waterLogs, restDays)
    }

    private val uiControlsFlow = combine(
        _selectedPeriod,
        _calendarYearMonth,
        TrackingStateHolder.state
    ) { period, ym, live ->
        UiControls(period, ym, live)
    }

    val uiState: StateFlow<GaRunnerUiState> = combine(
        coreInputsFlow,
        uiControlsFlow
    ) { core, controls ->
        val todayKey = RunMetricsCalculator.dateKeyFor(System.currentTimeMillis())
        val todayWater = core.waterLogs.filter { it.dateKey == todayKey }.sumOf { it.amountMl }
        val (calYear, calMonth) = controls.calYearMonth

        val calDays = runRepository.buildCalendarMonth(
            runs = core.runs,
            restDays = core.restDays,
            year = calYear,
            monthZeroBased = calMonth,
            dailyGoalKm = core.profile.dailyGoalKm
        )

        // Current week progress (Mon..Sun)
        val weekCal = Calendar.getInstance().apply {
            firstDayOfWeek = Calendar.MONDAY
            set(Calendar.DAY_OF_WEEK, Calendar.MONDAY)
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            if (timeInMillis > System.currentTimeMillis()) add(Calendar.WEEK_OF_YEAR, -1)
        }
        val weekStart = weekCal.timeInMillis
        val weekKeys = (0..6).map { offset ->
            RunMetricsCalculator.dateKeyFor(weekStart + offset * 86_400_000L)
        }.toSet()
        val weekRuns = core.runs.filter { it.startTimeMillis >= weekStart }
        val weekKm = weekRuns.sumOf { it.distanceKm }
        val weekActiveDays = weekRuns.map { RunMetricsCalculator.dateKeyFor(it.startTimeMillis) }.distinct().size
        val weekRestDays = core.restDays.count { weekKeys.contains(it.dateKey) }

        val recovery = runRepository.computeRecoveryRecommendation(
            runs = core.runs,
            restDays = core.restDays,
            todayWaterMl = todayWater,
            waterGoalMl = core.profile.dailyWaterGoalMl,
            dailyGoalKm = core.profile.dailyGoalKm
        )

        GaRunnerUiState(
            runs = core.runs,
            userProfile = core.profile,
            selectedPeriod = controls.period,
            todayDistanceKm = runRepository.computeTodayDistanceKm(core.runs),
            periodSummary = runRepository.computePeriodSummary(core.runs, controls.period),
            personalRecords = runRepository.computePersonalRecords(core.runs),
            badges = runRepository.computeBadges(core.runs, core.profile.dailyGoalKm),
            liveRun = controls.live,
            todayWaterMl = todayWater,
            calendarYear = calYear,
            calendarMonth = calMonth,
            calendarDays = calDays,
            thisWeekDistanceKm = weekKm,
            thisWeekActiveDays = weekActiveDays,
            thisWeekRestDays = weekRestDays,
            recovery = recovery
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000L),
        initialValue = GaRunnerUiState()
    )

    fun observeRun(runId: Long): Flow<RunSession?> = runRepository.observeRun(runId)

    fun selectPeriod(period: StatsPeriod) {
        _selectedPeriod.value = period
    }

    fun shiftCalendarMonth(deltaMonths: Int) {
        val (y, m) = _calendarYearMonth.value
        val cal = Calendar.getInstance().apply {
            set(Calendar.YEAR, y)
            set(Calendar.MONTH, m)
            set(Calendar.DAY_OF_MONTH, 1)
            add(Calendar.MONTH, deltaMonths)
        }
        _calendarYearMonth.value = cal.get(Calendar.YEAR) to cal.get(Calendar.MONTH)
    }

    fun requestPreviewLocation() {
        RunTrackingService.sendCommand(app, RunTrackingService.ACTION_PREVIEW_LOCATION)
    }

    fun startRun() {
        RunTrackingService.sendCommand(app, RunTrackingService.ACTION_START)
    }

    fun pauseRun() {
        RunTrackingService.sendCommand(app, RunTrackingService.ACTION_PAUSE)
    }

    fun resumeRun() {
        RunTrackingService.sendCommand(app, RunTrackingService.ACTION_RESUME)
    }

    fun stopAndSaveRun() {
        RunTrackingService.sendCommand(app, RunTrackingService.ACTION_STOP_AND_SAVE)
    }

    fun stopAndDiscardRun() {
        RunTrackingService.sendCommand(app, RunTrackingService.ACTION_STOP_AND_DISCARD)
        showMessage("Run discarded")
    }

    fun clearSavedRunBanner() {
        TrackingStateHolder.clearSavedRunBanner()
    }

    fun addWater(amountMl: Int) {
        viewModelScope.launch {
            runRepository.addWaterIntake(amountMl)
            showMessage("Added +$amountMl ml water")
        }
    }

    fun undoWater() {
        viewModelScope.launch {
            runRepository.undoLastWaterIntake()
        }
    }

    fun toggleRestDay(dateKey: String, currentlyRest: Boolean) {
        viewModelScope.launch {
            runRepository.setRestDay(dateKey = dateKey, isRest = !currentlyRest)
            showMessage(if (!currentlyRest) "Logged as Rest & Recovery Day" else "Rest Day removed")
        }
    }

    fun updateCoachAvatarPhoto(uri: Uri) {
        viewModelScope.launch {
            val savedPath = com.example.ui.components.CoachAvatarStorage.persistPickedPhoto(app, uri)
            if (savedPath != null) {
                prefsRepository.updateCoachAvatarPath(savedPath)
                showMessage("Official Gaurav Agnihotri Coach avatar updated")
            } else {
                showMessage("Could not save selected photo — please try another image")
            }
        }
    }

    fun updateRunnerName(name: String) {
        viewModelScope.launch {
            prefsRepository.updateRunnerName(name)
            showMessage("Runner profile updated")
        }
    }

    fun updateBodyMetrics(weightKg: Double, heightCm: Double) {
        viewModelScope.launch {
            prefsRepository.updateBodyMetrics(weightKg, heightCm)
            showMessage("Body settings saved for calorie estimation")
        }
    }

    fun updateDailyGoal(goalKm: Double) {
        viewModelScope.launch {
            prefsRepository.updateDailyGoalKm(goalKm)
        }
    }

    fun toggleVoiceAnnouncements(enabled: Boolean) {
        viewModelScope.launch {
            prefsRepository.updateVoiceAnnouncements(enabled)
        }
    }

    fun updateVoiceIntervalMeters(meters: Int) {
        viewModelScope.launch {
            prefsRepository.updateVoiceIntervalMeters(meters)
            showMessage("Smart voice coach set to every ${if (meters <= 500) "500 m" else "1 KM"}")
        }
    }

    fun toggleBatterySaverGps(enabled: Boolean) {
        viewModelScope.launch {
            prefsRepository.updateBatterySaverGps(enabled)
        }
    }

    fun updateHydrationSettings(goalMl: Int, remindersEnabled: Boolean, intervalMin: Int) {
        viewModelScope.launch {
            prefsRepository.updateHydrationSettings(goalMl, remindersEnabled, intervalMin)
            HydrationReminderReceiver.schedule(app, remindersEnabled, intervalMin)
            showMessage(
                if (remindersEnabled) "Hydration reminder active every $intervalMin min"
                else "Hydration settings saved"
            )
        }
    }

    fun updateSosSettings(name: String, phone: String, includeLiveLocation: Boolean) {
        viewModelScope.launch {
            prefsRepository.updateSosSettings(name, phone, includeLiveLocation)
            showMessage("Emergency SOS settings saved")
        }
    }

    fun updateIntervalConfig(config: IntervalConfig) {
        viewModelScope.launch {
            prefsRepository.updateIntervalConfig(config)
            showMessage(
                if (config.enabled) "Interval mode: ${config.rounds}x (${config.runDurationSec}s run / ${config.walkDurationSec}s walk)"
                else "Standard continuous running mode enabled"
            )
        }
    }

    fun buildSosMessage(includeLiveLocation: Boolean): String {
        val state = uiState.value
        val runner = state.userProfile.runnerName
        val loc = state.liveRun.lastKnownLocation
        val distStr = RunMetricsCalculator.formatDistanceKm(state.liveRun.distanceMeters)
        return buildString {
            append("EMERGENCY SOS from $runner (via GA RUNNER). I need immediate assistance.")
            if (state.liveRun.isActiveSession) {
                append(" Active run distance: $distStr km.")
            }
            if (includeLiveLocation && loc != null) {
                val lat = String.format(Locale.US, "%.6f", loc.latitude)
                val lng = String.format(Locale.US, "%.6f", loc.longitude)
                append("\nLive GPS Location: $lat, $lng")
                append("\nMap: https://maps.google.com/?q=$lat,$lng")
                append("\nOSM: https://www.openstreetmap.org/?mlat=$lat&mlon=$lng#map=17/$lat/$lng")
            } else if (includeLiveLocation) {
                append("\nGPS fix is currently acquiring — please call me immediately.")
            }
        }
    }

    fun testVoiceCoach() {
        if (previewVoiceCoach == null) {
            previewVoiceCoach = VoiceCoach(app)
        }
        val interval = uiState.value.userProfile.voiceIntervalMeters
        previewVoiceCoach?.speakSampleTest(interval)
        showMessage("Playing sample ${if (interval <= 500) "500m" else "1KM"} smart voice update")
    }

    fun updateRunNotes(runId: Long, notes: String) {
        viewModelScope.launch {
            runRepository.updateNotes(runId, notes)
            showMessage("Run notes saved")
        }
    }

    fun deleteRun(runId: Long) {
        viewModelScope.launch {
            runRepository.deleteRun(runId)
            showMessage("Run removed from history")
        }
    }

    fun exportHistoryToUri(uri: Uri) {
        viewModelScope.launch {
            val runs = runRepository.getAllRunsSnapshot()
            if (runs.isEmpty()) {
                showMessage("No recorded runs yet to export")
                return@launch
            }
            val result = CsvExporter.writeCsvToUri(app, uri, runs)
            result.onSuccess { count ->
                showMessage("Exported $count run${if (count == 1) "" else "s"} to CSV")
            }.onFailure { err ->
                showMessage("CSV export failed: ${err.localizedMessage ?: "Unknown error"}")
            }
        }
    }

    fun prepareShareCsv(onIntentReady: (Intent) -> Unit) {
        viewModelScope.launch {
            val runs = runRepository.getAllRunsSnapshot()
            if (runs.isEmpty()) {
                showMessage("No recorded runs yet to share")
                return@launch
            }
            val result = CsvExporter.createShareIntent(app, runs)
            result.onSuccess { intent -> onIntentReady(intent) }
                .onFailure { err -> showMessage("Could not prepare CSV: ${err.localizedMessage ?: "Unknown error"}") }
        }
    }

    fun exportFullPdfToUri(uri: Uri) {
        viewModelScope.launch {
            val state = uiState.value
            val result = PdfReportExporter.writeFullReportToUri(
                context = app,
                uri = uri,
                profile = state.userProfile,
                runs = state.runs,
                records = state.personalRecords,
                recovery = state.recovery
            )
            result.onSuccess { showMessage("Detailed PDF report saved") }
                .onFailure { err -> showMessage("PDF export failed: ${err.localizedMessage ?: "Unknown error"}") }
        }
    }

    fun prepareShareFullPdf(onIntentReady: (Intent) -> Unit) {
        viewModelScope.launch {
            val state = uiState.value
            val result = PdfReportExporter.createFullReportShareIntent(
                context = app,
                profile = state.userProfile,
                runs = state.runs,
                records = state.personalRecords,
                recovery = state.recovery
            )
            result.onSuccess { onIntentReady(it) }
                .onFailure { err -> showMessage("PDF share failed: ${err.localizedMessage ?: "Unknown error"}") }
        }
    }

    fun exportSingleRunPdfToUri(uri: Uri, run: RunSession) {
        viewModelScope.launch {
            val result = PdfReportExporter.writeSingleRunPdfToUri(
                context = app,
                uri = uri,
                profile = uiState.value.userProfile,
                run = run
            )
            result.onSuccess { showMessage("Workout PDF report saved") }
                .onFailure { err -> showMessage("PDF export failed: ${err.localizedMessage ?: "Unknown error"}") }
        }
    }

    fun prepareShareSingleRunPdf(run: RunSession, onIntentReady: (Intent) -> Unit) {
        viewModelScope.launch {
            val result = PdfReportExporter.createSingleRunShareIntent(
                context = app,
                profile = uiState.value.userProfile,
                run = run
            )
            result.onSuccess { onIntentReady(it) }
                .onFailure { err -> showMessage("PDF share failed: ${err.localizedMessage ?: "Unknown error"}") }
        }
    }

    fun clearSnackbar() {
        _snackbarMessage.value = null
    }

    private fun showMessage(msg: String) {
        _snackbarMessage.value = msg
    }

    override fun onCleared() {
        previewVoiceCoach?.shutdown()
        previewVoiceCoach = null
        super.onCleared()
    }
}
