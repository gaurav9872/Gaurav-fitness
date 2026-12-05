package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.PlayCircleFilled
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.model.CoachExercise
import com.example.ui.theme.AmberContainer
import com.example.ui.theme.AmberFlame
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
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.OnNeonDark
import com.example.ui.theme.SurfaceStroke
import com.example.viewmodel.ActiveWorkoutTimerState

/**
 * Sleek HD Video Preview Thumbnail replacing basic stick-figure icons on exercise cards.
 * Shows play affordance and offline-cached badge so runners can tap any exercise to watch
 * its real human demonstration video in normal or slow motion.
 */
@Composable
fun ExerciseVideoThumbBadge(
    isCachedOffline: Boolean,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(
                Brush.linearGradient(
                    listOf(NeonVoltContainer, ObsidianVoid, CyberMintContainer)
                )
            )
            .border(1.dp, if (isCachedOffline) NeonVolt.copy(alpha = 0.7f) else SurfaceStroke, RoundedCornerShape(14.dp)),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = Icons.Rounded.PlayCircleFilled,
            contentDescription = "Watch HD human exercise demonstration video",
            tint = NeonVolt,
            modifier = Modifier.size(28.dp)
        )
        Surface(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 3.dp),
            shape = RoundedCornerShape(4.dp),
            color = ObsidianVoid.copy(alpha = 0.85f)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                if (isCachedOffline) {
                    Icon(Icons.Rounded.CloudDone, contentDescription = null, tint = CyberMint, modifier = Modifier.size(9.dp))
                }
                Text(
                    text = if (isCachedOffline) "OFFLINE" else "HD DEMO",
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.sp, fontWeight = FontWeight.Bold),
                    color = if (isCachedOffline) CyberMint else NeonVolt
                )
            }
        }
    }
}

/**
 * Full-featured Exercise Demonstration Modal showing the real human HD video with slow-motion,
 * replay, offline caching, sets/reps/duration/rest breakdown, and step-by-step form instructions.
 */
@Composable
fun ExerciseVideoDetailDialog(
    exercise: CoachExercise,
    coachAvatarPath: String,
    onStartRoutine: (() -> Unit)? = null,
    onDismiss: () -> Unit
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 22.dp),
            shape = RoundedCornerShape(26.dp),
            color = ElevatedCard,
            border = BorderStroke(1.dp, NeonVolt.copy(alpha = 0.45f))
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = exercise.category.label.uppercase(),
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = ChakraPetchFontFamily,
                                letterSpacing = 1.sp
                            ),
                            color = NeonVolt
                        )
                        Text(
                            text = exercise.name,
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                            color = InkWhite
                        )
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("exercise_video_detail_close")
                    ) {
                        Icon(Icons.Rounded.Close, contentDescription = "Close exercise video", tint = InkSecondary)
                    }
                }

                // Real Human Demonstration Video Player (Slow-Mo, Replay, Offline Cache, Coach Avatar)
                HumanExerciseVideoPlayer(
                    poseType = exercise.poseType,
                    exerciseTitle = exercise.name,
                    coachAvatarPath = coachAvatarPath,
                    autoPlay = true
                )

                // Technique Metrics Strip: Sets, Reps, Duration, Rest
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ExerciseSpecPill(
                        label = "DURATION",
                        value = "${exercise.durationSec}s",
                        icon = Icons.Rounded.Timer,
                        accent = NeonVolt,
                        modifier = Modifier.weight(1f)
                    )
                    ExerciseSpecPill(
                        label = "SETS / REPS",
                        value = if (exercise.repsHint.isNotBlank()) "${exercise.sets}× ${exercise.repsHint}" else "${exercise.sets} set${if (exercise.sets > 1) "s" else ""}",
                        icon = Icons.Rounded.Repeat,
                        accent = CyberMint,
                        modifier = Modifier.weight(1.3f)
                    )
                    ExerciseSpecPill(
                        label = "REST",
                        value = "${exercise.restSec}s",
                        icon = Icons.Rounded.Schedule,
                        accent = AmberFlame,
                        modifier = Modifier.weight(0.9f)
                    )
                }

                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = CyberMintContainer
                ) {
                    Text(
                        text = "Target Muscles: ${exercise.targetMuscles}",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = CyberMint,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                }

                // Step-by-Step Technique Instructions
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = ElevatedCardHigh,
                    border = BorderStroke(1.dp, SurfaceStroke)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "STEP-BY-STEP TECHNIQUE",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = NeonVolt
                        )
                        exercise.instructions.forEachIndexed { idx, step ->
                            Text(
                                text = "${idx + 1}. $step",
                                style = MaterialTheme.typography.bodySmall,
                                color = InkWhite
                            )
                        }
                    }
                }

                // Safety Cue
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = AmberContainer,
                    border = BorderStroke(1.dp, AmberFlame.copy(alpha = 0.4f))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(10.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Rounded.Shield, contentDescription = null, tint = AmberFlame, modifier = Modifier.size(16.dp))
                        Text(
                            text = "Coach Safety Cue: ${exercise.safetyCue}",
                            style = MaterialTheme.typography.labelSmall,
                            color = InkWhite
                        )
                    }
                }

                if (onStartRoutine != null) {
                    Button(
                        onClick = {
                            onDismiss()
                            onStartRoutine()
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = NeonVolt, contentColor = OnNeonDark),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                    ) {
                        Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(20.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("START GUIDED WORKOUT TIMER", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
private fun ExerciseSpecPill(
    label: String,
    value: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    accent: androidx.compose.ui.graphics.Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        color = ObsidianVoid,
        border = BorderStroke(1.dp, SurfaceStroke)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(12.dp))
                Text(label, style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp), color = InkMuted)
            }
            Text(
                text = value,
                style = MaterialTheme.typography.labelMedium.copy(
                    fontFamily = JetBrainsMonoFontFamily,
                    fontWeight = FontWeight.Bold
                ),
                color = InkWhite,
                maxLines = 2
            )
        }
    }
}

@Composable
fun GuidedWorkoutTimerDialog(
    state: ActiveWorkoutTimerState,
    coachAvatarPath: String,
    onTogglePlayPause: () -> Unit,
    onToggleVoice: () -> Unit,
    onNext: () -> Unit,
    onPrevious: () -> Unit,
    onDismiss: () -> Unit
) {
    val exercise = state.currentExercise
    val progress = if (state.totalExerciseSeconds > 0) {
        (state.remainingSeconds.toFloat() / state.totalExerciseSeconds).coerceIn(0f, 1f)
    } else 0f

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 20.dp),
            shape = RoundedCornerShape(26.dp),
            color = ElevatedCard,
            border = BorderStroke(1.dp, NeonVolt.copy(alpha = 0.45f))
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = state.routineTitle.uppercase(),
                            style = MaterialTheme.typography.labelMedium.copy(fontFamily = ChakraPetchFontFamily),
                            color = NeonVolt
                        )
                        Text(
                            text = "Exercise ${state.currentIndex + 1} of ${state.exercises.size}" +
                                if (exercise != null && exercise.sets > 1) " • Set ${state.currentSet}/${exercise.sets}" else "",
                            style = MaterialTheme.typography.bodySmall,
                            color = InkSecondary
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        IconButton(onClick = onToggleVoice) {
                            Icon(
                                imageVector = if (state.voiceEnabled) Icons.AutoMirrored.Rounded.VolumeUp else Icons.AutoMirrored.Rounded.VolumeOff,
                                contentDescription = "Toggle voice cues",
                                tint = if (state.voiceEnabled) NeonVolt else InkMuted
                            )
                        }
                        IconButton(onClick = onDismiss) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "Close guided workout timer",
                                tint = InkSecondary
                            )
                        }
                    }
                }

                if (state.isFinished) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        CoachAvatarBadge(avatarPath = coachAvatarPath, size = 68.dp)
                        Icon(
                            imageVector = Icons.Rounded.CheckCircle,
                            contentDescription = null,
                            tint = NeonVolt,
                            modifier = Modifier.size(44.dp)
                        )
                        Text(
                            text = "Session Completed!",
                            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                            color = InkWhite
                        )
                        Text(
                            text = "${state.routineTitle} has been logged to your local training history.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = InkSecondary
                        )
                        Button(
                            onClick = onDismiss,
                            colors = ButtonDefaults.buttonColors(containerColor = NeonVolt, contentColor = OnNeonDark),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                        ) {
                            Text("Done", fontWeight = FontWeight.Bold)
                        }
                    }
                } else if (exercise != null) {
                    // Real Human Demonstration HD Video Player (with slow motion, replay, offline cache & Coach Gaurav avatar)
                    HumanExerciseVideoPlayer(
                        poseType = exercise.poseType,
                        exerciseTitle = exercise.name,
                        coachAvatarPath = coachAvatarPath,
                        autoPlay = !state.isResting
                    )

                    // Exercise Title + Live Countdown Ring Row
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = exercise.name,
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = InkWhite
                            )
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = CyberMintContainer
                            ) {
                                Text(
                                    text = exercise.targetMuscles,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = CyberMint,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                if (exercise.repsHint.isNotBlank()) {
                                    Surface(shape = RoundedCornerShape(8.dp), color = NeonVoltContainer) {
                                        Text(
                                            text = exercise.repsHint,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = NeonVolt,
                                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                                        )
                                    }
                                }
                                Surface(shape = RoundedCornerShape(8.dp), color = AmberContainer) {
                                    Text(
                                        text = "Rest ${exercise.restSec}s",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = AmberFlame,
                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                                    )
                                }
                            }
                        }

                        Box(
                            modifier = Modifier.size(92.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            val ringColor = if (state.isResting) AmberFlame else NeonVolt
                            Canvas(modifier = Modifier.fillMaxSize()) {
                                val sw = 8.dp.toPx()
                                val inset = sw / 2f + 2.dp.toPx()
                                val sz = Size(size.width - inset * 2, size.height - inset * 2)
                                drawArc(
                                    color = SurfaceStroke,
                                    startAngle = -90f,
                                    sweepAngle = 360f,
                                    useCenter = false,
                                    topLeft = Offset(inset, inset),
                                    size = sz,
                                    style = Stroke(width = sw, cap = StrokeCap.Round)
                                )
                                drawArc(
                                    color = ringColor,
                                    startAngle = -90f,
                                    sweepAngle = 360f * progress,
                                    useCenter = false,
                                    topLeft = Offset(inset, inset),
                                    size = sz,
                                    style = Stroke(width = sw, cap = StrokeCap.Round)
                                )
                            }
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    text = if (state.isResting) "REST" else "WORK",
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, fontWeight = FontWeight.Bold),
                                    color = if (state.isResting) AmberFlame else NeonVolt
                                )
                                Text(
                                    text = "${state.remainingSeconds}s",
                                    style = MaterialTheme.typography.titleLarge.copy(
                                        fontFamily = JetBrainsMonoFontFamily,
                                        fontWeight = FontWeight.Bold
                                    ),
                                    color = InkWhite
                                )
                            }
                        }
                    }

                    // Step-by-step Instructions
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = ElevatedCardHigh,
                        border = BorderStroke(1.dp, SurfaceStroke)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Text("STEP-BY-STEP TECHNIQUE", style = MaterialTheme.typography.labelSmall, color = NeonVolt)
                            exercise.instructions.forEachIndexed { i, step ->
                                Text(
                                    text = "${i + 1}. $step",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = InkWhite
                                )
                            }
                        }
                    }

                    // Safety Form Cue
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = AmberContainer,
                        border = BorderStroke(1.dp, AmberFlame.copy(alpha = 0.4f))
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(10.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Rounded.Shield, contentDescription = null, tint = AmberFlame, modifier = Modifier.size(16.dp))
                            Text(
                                text = "Safety: ${exercise.safetyCue}",
                                style = MaterialTheme.typography.labelSmall,
                                color = InkWhite
                            )
                        }
                    }

                    // Transport Controls
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(
                            onClick = onPrevious,
                            enabled = state.currentIndex > 0,
                            modifier = Modifier
                                .size(52.dp)
                                .clip(CircleShape)
                                .background(ElevatedCardHigh)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.SkipPrevious,
                                contentDescription = "Previous exercise",
                                tint = if (state.currentIndex > 0) InkWhite else InkMuted
                            )
                        }

                        Button(
                            onClick = onTogglePlayPause,
                            shape = CircleShape,
                            colors = ButtonDefaults.buttonColors(containerColor = NeonVolt, contentColor = OnNeonDark),
                            modifier = Modifier
                                .size(66.dp)
                                .testTag("timer_play_pause_button")
                        ) {
                            Icon(
                                imageVector = if (state.isRunning) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                contentDescription = if (state.isRunning) "Pause timer" else "Start timer",
                                modifier = Modifier.size(30.dp)
                            )
                        }

                        IconButton(
                            onClick = onNext,
                            modifier = Modifier
                                .size(52.dp)
                                .clip(CircleShape)
                                .background(ElevatedCardHigh)
                                .testTag("timer_next_exercise_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.SkipNext,
                                contentDescription = "Next exercise",
                                tint = InkWhite
                            )
                        }
                    }
                }
            }
        }
    }
}
