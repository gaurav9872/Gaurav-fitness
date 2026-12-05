package com.example.tracking

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.ServiceInfo
import android.location.Location
import android.os.Build
import android.os.IBinder
import android.os.Looper
import android.os.PowerManager
import android.os.SystemClock
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.example.GaRunnerApplication
import com.example.MainActivity
import com.example.R
import com.example.model.IntervalConfig
import com.example.model.KmSplit
import com.example.model.RoutePoint
import com.example.model.RunMetricsCalculator
import com.example.model.RunSession
import com.example.model.UserProfile
import com.google.android.gms.location.FusedLocationProviderClient
import com.google.android.gms.location.LocationCallback
import com.google.android.gms.location.LocationRequest
import com.google.android.gms.location.LocationResult
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.max

class RunTrackingService : Service() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private lateinit var fusedLocationClient: FusedLocationProviderClient
    private lateinit var notificationManager: NotificationManager
    private var voiceCoach: VoiceCoach? = null
    private var wakeLock: PowerManager.WakeLock? = null

    private var timerJob: Job? = null
    private var userProfile: UserProfile = UserProfile()
    private var activeIntervalConfig: IntervalConfig = IntervalConfig()
    private var lastAcceptedLocation: Location? = null
    private var accumulatedActiveMillis: Long = 0L
    private var segmentStartRealtimeMillis: Long = 0L
    private var lastSplitCumulativeMillis: Long = 0L
    private var lastVoiceCheckpointMillis: Long = 0L
    private var smoothedSpeedKmh: Double = 0.0
    private val altitudeWindow = ArrayDeque<Double>()
    private var lastRefAltitude: Double? = null
    private var isLocationRegistered: Boolean = false
    private var isForegroundStarted: Boolean = false

    private val locationCallback = object : LocationCallback() {
        override fun onLocationResult(result: LocationResult) {
            for (location in result.locations) {
                onNewLocation(location)
            }
        }
    }

    override fun onCreate() {
        super.onCreate()
        fusedLocationClient = LocationServices.getFusedLocationProviderClient(this)
        notificationManager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        voiceCoach = VoiceCoach(this, respectScreenOffSetting = true)
        ensureNotificationChannel()

        val app = application as GaRunnerApplication
        serviceScope.launch {
            app.userPreferencesRepository.userProfileFlow.collect { profile ->
                val batteryModeChanged = userProfile.batterySaverGps != profile.batterySaverGps
                userProfile = profile
                if (batteryModeChanged && TrackingStateHolder.state.value.status == TrackingStatus.RUNNING) {
                    stopLocationUpdates()
                    startLocationUpdates()
                }
            }
        }
        serviceScope.launch {
            app.userPreferencesRepository.voiceSettingsFlow.collect { voiceSettings ->
                voiceCoach?.applySettings(voiceSettings)
            }
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_START -> startNewRun()
            ACTION_PAUSE -> pauseRun()
            ACTION_RESUME -> resumeRun()
            ACTION_STOP_AND_SAVE -> stopAndSaveRun()
            ACTION_STOP_AND_DISCARD -> stopAndDiscardRun()
            ACTION_PREVIEW_LOCATION -> fetchSinglePreviewLocation()
        }
        return START_STICKY
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onDestroy() {
        stopTimer()
        stopLocationUpdates()
        releaseWakeLock()
        voiceCoach?.shutdown()
        serviceScope.cancel()
        super.onDestroy()
    }

    private fun startNewRun() {
        if (!hasLocationPermission()) {
            stopSelf()
            return
        }
        serviceScope.launch {
            val app = application as GaRunnerApplication
            userProfile = app.userPreferencesRepository.userProfileFlow.first()
            activeIntervalConfig = userProfile.intervalConfig

            val now = System.currentTimeMillis()
            accumulatedActiveMillis = 0L
            segmentStartRealtimeMillis = SystemClock.elapsedRealtime()
            lastSplitCumulativeMillis = 0L
            lastVoiceCheckpointMillis = 0L
            lastAcceptedLocation = null
            smoothedSpeedKmh = 0.0
            altitudeWindow.clear()
            lastRefAltitude = null

            val existingPreview = TrackingStateHolder.state.value.lastKnownLocation
            val initialPhase = if (activeIntervalConfig.enabled) IntervalPhase.RUN else IntervalPhase.OFF
            TrackingStateHolder.update {
                LiveRunState(
                    status = TrackingStatus.RUNNING,
                    startTimeMillis = now,
                    elapsedMillis = 0L,
                    lastKnownLocation = existingPreview,
                    gpsAccuracyMeters = it.gpsAccuracyMeters,
                    gpsQuality = it.gpsQuality,
                    intervalPhase = initialPhase,
                    intervalCurrentRound = if (activeIntervalConfig.enabled) 1 else 0,
                    intervalTotalRounds = if (activeIntervalConfig.enabled) activeIntervalConfig.rounds else 0,
                    intervalRemainingSec = if (activeIntervalConfig.enabled) activeIntervalConfig.runDurationSec else 0,
                    intervalPhaseDurationSec = if (activeIntervalConfig.enabled) activeIntervalConfig.runDurationSec else 0
                )
            }

            acquireWakeLock()
            promoteToForeground()
            startLocationUpdates()
            startTimer()

            if (userProfile.voiceAnnouncementsEnabled) {
                voiceCoach?.announceRunStarted(
                    intervalMode = activeIntervalConfig.enabled,
                    firstRunSec = activeIntervalConfig.runDurationSec
                )
            }
        }
    }

    private fun pauseRun() {
        if (TrackingStateHolder.state.value.status != TrackingStatus.RUNNING) return
        accumulatedActiveMillis = currentElapsedMillis()
        stopTimer()
        stopLocationUpdates()
        lastAcceptedLocation = null
        smoothedSpeedKmh = 0.0

        TrackingStateHolder.update {
            it.copy(
                status = TrackingStatus.PAUSED,
                elapsedMillis = accumulatedActiveMillis,
                currentSpeedKmh = 0.0,
                currentPaceSecPerKm = 0.0
            )
        }
        updateNotification()
        if (userProfile.voiceAnnouncementsEnabled) {
            voiceCoach?.announceRunPaused()
        }
    }

    private fun resumeRun() {
        if (TrackingStateHolder.state.value.status != TrackingStatus.PAUSED) return
        if (!hasLocationPermission()) return

        segmentStartRealtimeMillis = SystemClock.elapsedRealtime()
        lastAcceptedLocation = null

        TrackingStateHolder.update { it.copy(status = TrackingStatus.RUNNING) }
        startLocationUpdates()
        startTimer()
        updateNotification()
        if (userProfile.voiceAnnouncementsEnabled) {
            voiceCoach?.announceRunResumed()
        }
    }

    private fun stopAndSaveRun() {
        val current = TrackingStateHolder.state.value
        val finalElapsed = if (current.status == TrackingStatus.RUNNING) {
            currentElapsedMillis()
        } else {
            current.elapsedMillis
        }

        stopTimer()
        stopLocationUpdates()
        releaseWakeLock()

        val endTime = System.currentTimeMillis()
        val finalAvgSpeed = RunMetricsCalculator.calculateSpeedKmh(current.distanceMeters, finalElapsed)
        val finalAvgPace = RunMetricsCalculator.calculatePaceSecPerKm(current.distanceMeters, finalElapsed)
        val finalCalories = RunMetricsCalculator.calculateCalories(
            distanceMeters = current.distanceMeters,
            durationMillis = finalElapsed,
            weightKg = userProfile.weightKg,
            heightCm = userProfile.heightCm
        )

        val session = RunSession(
            startTimeMillis = if (current.startTimeMillis > 0L) current.startTimeMillis else endTime - finalElapsed,
            endTimeMillis = endTime,
            durationMillis = finalElapsed,
            distanceMeters = current.distanceMeters,
            avgPaceSecPerKm = finalAvgPace,
            avgSpeedKmh = finalAvgSpeed,
            maxSpeedKmh = max(current.maxSpeedKmh, finalAvgSpeed),
            caloriesBurned = finalCalories,
            routePoints = current.routePoints,
            splits = current.splits,
            elevationGainMeters = current.elevationGainMeters,
            elevationLossMeters = current.elevationLossMeters
        )

        if (userProfile.voiceAnnouncementsEnabled && finalElapsed >= 3000L) {
            voiceCoach?.announceRunFinished(session.distanceKm, finalElapsed)
        }

        serviceScope.launch {
            val savedId = if (finalElapsed >= 1000L || current.distanceMeters >= 5.0) {
                val app = application as GaRunnerApplication
                app.runRepository.saveRun(session)
            } else {
                null
            }
            TrackingStateHolder.resetToIdle(keepLastLocation = true, savedRunId = savedId)
            stopForegroundCompat()
            stopSelf()
        }
    }

    private fun stopAndDiscardRun() {
        stopTimer()
        stopLocationUpdates()
        releaseWakeLock()
        TrackingStateHolder.resetToIdle(keepLastLocation = true, savedRunId = null)
        stopForegroundCompat()
        stopSelf()
    }

    private fun fetchSinglePreviewLocation() {
        if (!hasLocationPermission()) return
        try {
            fusedLocationClient.lastLocation.addOnSuccessListener { loc ->
                if (loc != null) {
                    val point = RoutePoint(
                        latitude = loc.latitude,
                        longitude = loc.longitude,
                        timestampMillis = loc.time,
                        altitudeMeters = if (loc.hasAltitude()) loc.altitude else 0.0,
                        speedMps = loc.speed,
                        accuracyMeters = loc.accuracy
                    )
                    TrackingStateHolder.update {
                        it.copy(
                            lastKnownLocation = point,
                            gpsAccuracyMeters = loc.accuracy,
                            gpsQuality = mapAccuracyToQuality(loc.accuracy),
                            currentAltitudeMeters = if (loc.hasAltitude()) loc.altitude else it.currentAltitudeMeters
                        )
                    }
                }
            }
        } catch (_: SecurityException) {
            // Ignored when permission revoked
        }
    }

    private fun startLocationUpdates() {
        if (!hasLocationPermission() || isLocationRegistered) return

        val priority = if (userProfile.batterySaverGps) {
            Priority.PRIORITY_BALANCED_POWER_ACCURACY
        } else {
            Priority.PRIORITY_HIGH_ACCURACY
        }
        val intervalMs = if (userProfile.batterySaverGps) 4000L else 2000L
        val minIntervalMs = if (userProfile.batterySaverGps) 2000L else 1000L
        val minDistanceMeters = if (userProfile.batterySaverGps) 5f else 2f

        val request = LocationRequest.Builder(priority, intervalMs)
            .setMinUpdateIntervalMillis(minIntervalMs)
            .setMinUpdateDistanceMeters(minDistanceMeters)
            .setWaitForAccurateLocation(false)
            .build()

        try {
            fusedLocationClient.requestLocationUpdates(
                request,
                locationCallback,
                Looper.getMainLooper()
            )
            isLocationRegistered = true
        } catch (_: SecurityException) {
            isLocationRegistered = false
        }
    }

    private fun stopLocationUpdates() {
        if (!isLocationRegistered) return
        fusedLocationClient.removeLocationUpdates(locationCallback)
        isLocationRegistered = false
    }

    private fun onNewLocation(location: Location) {
        val quality = mapAccuracyToQuality(location.accuracy)
        val hasAlt = location.hasAltitude() && location.altitude != 0.0
        val point = RoutePoint(
            latitude = location.latitude,
            longitude = location.longitude,
            timestampMillis = if (location.time > 0L) location.time else System.currentTimeMillis(),
            altitudeMeters = if (hasAlt) location.altitude else 0.0,
            speedMps = if (location.hasSpeed()) location.speed else 0f,
            accuracyMeters = location.accuracy
        )

        val current = TrackingStateHolder.state.value
        if (current.status != TrackingStatus.RUNNING) {
            TrackingStateHolder.update {
                it.copy(
                    lastKnownLocation = point,
                    gpsAccuracyMeters = location.accuracy,
                    gpsQuality = quality,
                    currentAltitudeMeters = if (hasAlt) location.altitude else it.currentAltitudeMeters
                )
            }
            return
        }

        // Filter noisy GPS readings (> 35m accuracy)
        if (location.hasAccuracy() && location.accuracy > 35f) {
            TrackingStateHolder.update {
                it.copy(gpsAccuracyMeters = location.accuracy, gpsQuality = quality)
            }
            return
        }

        val prev = lastAcceptedLocation
        var addedDistance = 0.0
        var instantSpeedKmh = if (location.hasSpeed() && location.speed >= 0.3f) {
            (location.speed * 3.6).coerceAtMost(45.0)
        } else {
            0.0
        }

        if (prev != null) {
            val results = FloatArray(1)
            Location.distanceBetween(
                prev.latitude, prev.longitude,
                location.latitude, location.longitude,
                results
            )
            val deltaMeters = results[0].toDouble()
            val deltaSeconds = ((location.time - prev.time).coerceAtLeast(500L)) / 1000.0
            val impliedSpeedMps = deltaMeters / deltaSeconds

            val minJitterThreshold = max(1.5, (location.accuracy * 0.25).coerceAtMost(4.0))
            if (impliedSpeedMps > 12.5) {
                TrackingStateHolder.update {
                    it.copy(gpsAccuracyMeters = location.accuracy, gpsQuality = quality)
                }
                return
            }
            if (deltaMeters < minJitterThreshold && (!location.hasSpeed() || location.speed < 0.5f)) {
                smoothedSpeedKmh *= 0.5
                TrackingStateHolder.update {
                    it.copy(
                        lastKnownLocation = point,
                        gpsAccuracyMeters = location.accuracy,
                        gpsQuality = quality,
                        currentSpeedKmh = if (smoothedSpeedKmh < 0.5) 0.0 else smoothedSpeedKmh,
                        currentPaceSecPerKm = RunMetricsCalculator.calculatePaceFromSpeedKmh(smoothedSpeedKmh)
                    )
                }
                return
            }
            addedDistance = deltaMeters
            if (instantSpeedKmh <= 0.1 && deltaSeconds > 0.0) {
                instantSpeedKmh = (impliedSpeedMps * 3.6).coerceAtMost(45.0)
            }
        }

        lastAcceptedLocation = location

        // Smooth live speed & compute accurate live pace (min/km)
        smoothedSpeedKmh = if (smoothedSpeedKmh <= 0.1) {
            instantSpeedKmh
        } else {
            (smoothedSpeedKmh * 0.6) + (instantSpeedKmh * 0.4)
        }
        val livePaceSecPerKm = RunMetricsCalculator.calculatePaceFromSpeedKmh(smoothedSpeedKmh)

        // Smooth elevation gain / loss with 3-sample moving average + 2.0m jitter deadband
        var newElevGain = current.elevationGainMeters
        var newElevLoss = current.elevationLossMeters
        if (hasAlt) {
            altitudeWindow.addLast(location.altitude)
            if (altitudeWindow.size > 3) altitudeWindow.removeFirst()
            val smoothedAlt = altitudeWindow.average()
            val ref = lastRefAltitude
            if (ref == null) {
                lastRefAltitude = smoothedAlt
            } else {
                val diff = smoothedAlt - ref
                if (diff >= 2.0) {
                    newElevGain += diff
                    lastRefAltitude = smoothedAlt
                } else if (diff <= -2.0) {
                    newElevLoss += -diff
                    lastRefAltitude = smoothedAlt
                }
            }
        }

        val elapsed = currentElapsedMillis()
        val newDistanceMeters = current.distanceMeters + addedDistance
        val newAvgSpeed = RunMetricsCalculator.calculateSpeedKmh(newDistanceMeters, elapsed)
        val newMaxSpeed = max(current.maxSpeedKmh, instantSpeedKmh)
        val newAvgPace = RunMetricsCalculator.calculatePaceSecPerKm(newDistanceMeters, elapsed)
        val newCalories = RunMetricsCalculator.calculateCalories(
            distanceMeters = newDistanceMeters,
            durationMillis = elapsed,
            weightKg = userProfile.weightKg,
            heightCm = userProfile.heightCm
        )

        // Record full 1 KM splits
        val completedKm = (newDistanceMeters / 1000.0).toInt()
        val updatedSplits = current.splits.toMutableList()
        var recordedKm = current.lastRecordedKmSplit
        if (completedKm > recordedKm) {
            for (km in (recordedKm + 1)..completedKm) {
                val splitDuration = (elapsed - lastSplitCumulativeMillis).coerceAtLeast(1000L)
                lastSplitCumulativeMillis = elapsed
                val splitPace = splitDuration / 1000.0
                updatedSplits.add(
                    KmSplit(
                        kmIndex = km,
                        splitDurationMillis = splitDuration,
                        cumulativeDurationMillis = elapsed,
                        paceSecondsPerKm = splitPace
                    )
                )
            }
            recordedKm = completedKm
        }

        // Smart Voice Coach update every 500m (or configured 1000m)
        val voiceStepMeters = userProfile.voiceIntervalMeters.coerceAtLeast(500).toDouble()
        val completedVoiceStep = (newDistanceMeters / voiceStepMeters).toInt()
        var announcedStep = current.lastAnnouncedCheckpoint
        if (completedVoiceStep > announcedStep) {
            val segmentDuration = (elapsed - lastVoiceCheckpointMillis).coerceAtLeast(1000L)
            lastVoiceCheckpointMillis = elapsed
            val segmentPace = RunMetricsCalculator.calculatePaceSecPerKm(voiceStepMeters, segmentDuration)
            if (userProfile.voiceAnnouncementsEnabled) {
                voiceCoach?.announceSmartDistanceUpdate(
                    distanceMeters = completedVoiceStep * voiceStepMeters,
                    totalDurationMillis = elapsed,
                    segmentPaceSecPerKm = segmentPace,
                    avgPaceSecPerKm = newAvgPace,
                    elevationGainMeters = newElevGain
                )
            }
            announcedStep = completedVoiceStep
        }

        TrackingStateHolder.update {
            it.copy(
                elapsedMillis = elapsed,
                distanceMeters = newDistanceMeters,
                currentSpeedKmh = smoothedSpeedKmh,
                currentPaceSecPerKm = livePaceSecPerKm,
                avgSpeedKmh = newAvgSpeed,
                maxSpeedKmh = newMaxSpeed,
                avgPaceSecPerKm = newAvgPace,
                caloriesBurned = newCalories,
                elevationGainMeters = newElevGain,
                elevationLossMeters = newElevLoss,
                currentAltitudeMeters = if (hasAlt) location.altitude else it.currentAltitudeMeters,
                routePoints = it.routePoints + point,
                splits = updatedSplits,
                lastKnownLocation = point,
                gpsAccuracyMeters = location.accuracy,
                gpsQuality = quality,
                lastAnnouncedCheckpoint = announcedStep,
                lastRecordedKmSplit = recordedKm
            )
        }
        updateNotification()
    }

    private fun startTimer() {
        stopTimer()
        timerJob = serviceScope.launch {
            while (isActive) {
                delay(1000L)
                val elapsed = currentElapsedMillis()
                val cur = TrackingStateHolder.state.value
                val avgSpeed = RunMetricsCalculator.calculateSpeedKmh(cur.distanceMeters, elapsed)
                val avgPace = RunMetricsCalculator.calculatePaceSecPerKm(cur.distanceMeters, elapsed)
                val cals = RunMetricsCalculator.calculateCalories(
                    distanceMeters = cur.distanceMeters,
                    durationMillis = elapsed,
                    weightKg = userProfile.weightKg,
                    heightCm = userProfile.heightCm
                )

                // Advance Interval Training countdown if active
                var nextPhase = cur.intervalPhase
                var nextRound = cur.intervalCurrentRound
                var nextRemaining = cur.intervalRemainingSec
                var nextPhaseDuration = cur.intervalPhaseDurationSec

                if (cur.intervalPhase == IntervalPhase.RUN || cur.intervalPhase == IntervalPhase.WALK) {
                    if (nextRemaining > 1) {
                        nextRemaining -= 1
                    } else {
                        // Transition to next phase
                        if (cur.intervalPhase == IntervalPhase.RUN) {
                            if (nextRound >= cur.intervalTotalRounds) {
                                nextPhase = IntervalPhase.COMPLETED
                                nextRemaining = 0
                                nextPhaseDuration = 0
                                if (userProfile.voiceAnnouncementsEnabled) {
                                    voiceCoach?.announceIntervalTransition(
                                        IntervalPhase.COMPLETED,
                                        nextRound,
                                        cur.intervalTotalRounds,
                                        0
                                    )
                                }
                            } else {
                                nextPhase = IntervalPhase.WALK
                                nextRemaining = activeIntervalConfig.walkDurationSec
                                nextPhaseDuration = activeIntervalConfig.walkDurationSec
                                if (userProfile.voiceAnnouncementsEnabled) {
                                    voiceCoach?.announceIntervalTransition(
                                        IntervalPhase.WALK,
                                        nextRound,
                                        cur.intervalTotalRounds,
                                        nextRemaining
                                    )
                                }
                            }
                        } else {
                            // WALK -> next RUN round
                            nextRound += 1
                            nextPhase = IntervalPhase.RUN
                            nextRemaining = activeIntervalConfig.runDurationSec
                            nextPhaseDuration = activeIntervalConfig.runDurationSec
                            if (userProfile.voiceAnnouncementsEnabled) {
                                voiceCoach?.announceIntervalTransition(
                                    IntervalPhase.RUN,
                                    nextRound,
                                    cur.intervalTotalRounds,
                                    nextRemaining
                                )
                            }
                        }
                    }
                }

                TrackingStateHolder.update {
                    it.copy(
                        elapsedMillis = elapsed,
                        avgSpeedKmh = avgSpeed,
                        avgPaceSecPerKm = avgPace,
                        caloriesBurned = cals,
                        intervalPhase = nextPhase,
                        intervalCurrentRound = nextRound,
                        intervalRemainingSec = nextRemaining,
                        intervalPhaseDurationSec = nextPhaseDuration
                    )
                }
                updateNotification()
            }
        }
    }

    private fun stopTimer() {
        timerJob?.cancel()
        timerJob = null
    }

    private fun currentElapsedMillis(): Long {
        return accumulatedActiveMillis + (SystemClock.elapsedRealtime() - segmentStartRealtimeMillis).coerceAtLeast(0L)
    }

    private fun mapAccuracyToQuality(accuracyMeters: Float): GpsSignalQuality = when {
        accuracyMeters <= 0f -> GpsSignalQuality.SEARCHING
        accuracyMeters <= 10f -> GpsSignalQuality.EXCELLENT
        accuracyMeters <= 25f -> GpsSignalQuality.GOOD
        else -> GpsSignalQuality.WEAK
    }

    private fun hasLocationPermission(): Boolean {
        val fine = ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
        val coarse = ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
        return fine || coarse
    }

    private fun acquireWakeLock() {
        if (wakeLock?.isHeld == true) return
        val pm = getSystemService(Context.POWER_SERVICE) as PowerManager
        wakeLock = pm.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "GaRunner::RunTrackingWakeLock").apply {
            setReferenceCounted(false)
            acquire(6 * 60 * 60 * 1000L)
        }
    }

    private fun releaseWakeLock() {
        if (wakeLock?.isHeld == true) {
            wakeLock?.release()
        }
        wakeLock = null
    }

    private fun ensureNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                getString(R.string.tracking_channel_name),
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = getString(R.string.tracking_channel_desc)
                setShowBadge(false)
            }
            notificationManager.createNotificationChannel(channel)
        }
    }

    private fun promoteToForeground() {
        val notification = buildNotification()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            startForeground(
                NOTIFICATION_ID,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_LOCATION
            )
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }
        isForegroundStarted = true
    }

    private fun stopForegroundCompat() {
        if (isForegroundStarted) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                stopForeground(STOP_FOREGROUND_REMOVE)
            } else {
                @Suppress("DEPRECATION")
                stopForeground(true)
            }
            isForegroundStarted = false
        }
    }

    private fun updateNotification() {
        if (isForegroundStarted) {
            notificationManager.notify(NOTIFICATION_ID, buildNotification())
        }
    }

    private fun buildNotification(): Notification {
        val state = TrackingStateHolder.state.value
        val openAppIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val contentPendingIntent = PendingIntent.getActivity(
            this,
            0,
            openAppIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val dist = RunMetricsCalculator.formatDistanceKm(state.distanceMeters)
        val time = RunMetricsCalculator.formatFullClock(state.elapsedMillis)
        val pace = RunMetricsCalculator.formatPace(
            if (state.currentPaceSecPerKm > 0.0) state.currentPaceSecPerKm else state.avgPaceSecPerKm
        )
        val intervalSuffix = if (state.intervalPhase == IntervalPhase.RUN || state.intervalPhase == IntervalPhase.WALK) {
            " • ${state.intervalPhase.label} ${RunMetricsCalculator.formatTimerSeconds(state.intervalRemainingSec)}"
        } else ""

        val title = if (state.status == TrackingStatus.PAUSED) {
            getString(R.string.tracking_notification_paused)
        } else {
            getString(R.string.tracking_notification_title)
        }
        val body = "$dist km • $time • $pace /km$intervalSuffix"

        val toggleAction = if (state.status == TrackingStatus.PAUSED) ACTION_RESUME else ACTION_PAUSE
        val toggleLabel = if (state.status == TrackingStatus.PAUSED) "Resume" else "Pause"
        val togglePending = PendingIntent.getService(
            this,
            1,
            Intent(this, RunTrackingService::class.java).apply { action = toggleAction },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(title)
            .setContentText(body)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setColor(ContextCompat.getColor(this, R.color.neon_green))
            .setCategory(NotificationCompat.CATEGORY_WORKOUT)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setContentIntent(contentPendingIntent)
            .addAction(0, toggleLabel, togglePending)
            .build()
    }

    companion object {
        const val CHANNEL_ID = "ga_runner_tracking_channel"
        const val NOTIFICATION_ID = 1042

        const val ACTION_START = "com.example.tracking.ACTION_START"
        const val ACTION_PAUSE = "com.example.tracking.ACTION_PAUSE"
        const val ACTION_RESUME = "com.example.tracking.ACTION_RESUME"
        const val ACTION_STOP_AND_SAVE = "com.example.tracking.ACTION_STOP_AND_SAVE"
        const val ACTION_STOP_AND_DISCARD = "com.example.tracking.ACTION_STOP_AND_DISCARD"
        const val ACTION_PREVIEW_LOCATION = "com.example.tracking.ACTION_PREVIEW_LOCATION"

        fun sendCommand(context: Context, action: String) {
            val intent = Intent(context, RunTrackingService::class.java).apply {
                this.action = action
            }
            if (action == ACTION_START && Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(intent)
            } else {
                context.startService(intent)
            }
        }
    }
}
