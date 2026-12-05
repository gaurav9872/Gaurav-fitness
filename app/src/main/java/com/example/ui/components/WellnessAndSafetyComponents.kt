package com.example.ui.components

import android.content.Intent
import android.net.Uri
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
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Sms
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.CalendarDaySummary
import com.example.model.IntervalConfig
import com.example.model.RecoveryLevel
import com.example.model.RecoveryRecommendation
import com.example.model.RoutePoint
import com.example.model.RunMetricsCalculator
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
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

@Composable
fun RunningCalendarCard(
    year: Int,
    monthZeroBased: Int,
    days: List<CalendarDaySummary>,
    dailyGoalKm: Double,
    thisWeekDistanceKm: Double,
    thisWeekActiveDays: Int,
    thisWeekRestDays: Int,
    onShiftMonth: (Int) -> Unit,
    onToggleRestDay: (String, Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val monthTitle = remember(year, monthZeroBased) {
        val c = Calendar.getInstance().apply {
            set(Calendar.YEAR, year)
            set(Calendar.MONTH, monthZeroBased)
            set(Calendar.DAY_OF_MONTH, 1)
        }
        SimpleDateFormat("MMMM yyyy", Locale.getDefault()).format(c.time)
    }

    val leadingBlanks = remember(year, monthZeroBased) {
        val c = Calendar.getInstance().apply {
            set(Calendar.YEAR, year)
            set(Calendar.MONTH, monthZeroBased)
            set(Calendar.DAY_OF_MONTH, 1)
        }
        // Monday = 0 ... Sunday = 6
        (c.get(Calendar.DAY_OF_WEEK) + 5) % 7
    }

    var selectedDayKey by remember(year, monthZeroBased) {
        val today = days.firstOrNull { it.isToday } ?: days.lastOrNull()
        mutableStateOf(today?.dateKey ?: "")
    }
    val selectedDay = days.firstOrNull { it.dateKey == selectedDayKey } ?: days.firstOrNull()

    val weeklyTargetKm = (dailyGoalKm * 5.0).coerceAtLeast(5.0)
    val weeklyProgress = (thisWeekDistanceKm / weeklyTargetKm).toFloat().coerceIn(0f, 1f)

    NeonCard(modifier = modifier.fillMaxWidth()) {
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
                    imageVector = Icons.Rounded.CalendarMonth,
                    contentDescription = null,
                    tint = NeonVolt,
                    modifier = Modifier.size(20.dp)
                )
                Text(
                    text = "RUNNING CALENDAR",
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontFamily = ChakraPetchFontFamily,
                        letterSpacing = 1.sp
                    ),
                    color = InkWhite
                )
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = { onShiftMonth(-1) },
                    modifier = Modifier
                        .size(40.dp)
                        .testTag("calendar_prev_month")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                        contentDescription = "Previous month",
                        tint = InkSecondary
                    )
                }
                Text(
                    text = monthTitle,
                    style = MaterialTheme.typography.labelLarge,
                    color = InkWhite
                )
                IconButton(
                    onClick = { onShiftMonth(1) },
                    modifier = Modifier
                        .size(40.dp)
                        .testTag("calendar_next_month")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                        contentDescription = "Next month",
                        tint = InkSecondary
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Weekly Progress Summary Strip
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = ObsidianVoid,
            border = BorderStroke(1.dp, SurfaceStroke),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "This Week: ${String.format(Locale.US, "%.2f", thisWeekDistanceKm)} / ${String.format(Locale.US, "%.0f", weeklyTargetKm)} km",
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontFamily = JetBrainsMonoFontFamily,
                            fontWeight = FontWeight.Bold
                        ),
                        color = NeonVolt
                    )
                    Text(
                        text = "${thisWeekActiveDays}d run • ${thisWeekRestDays}d rest",
                        style = MaterialTheme.typography.labelSmall,
                        color = InkSecondary
                    )
                }
                LinearProgressIndicator(
                    progress = { weeklyProgress },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(RoundedCornerShape(50)),
                    color = NeonVolt,
                    trackColor = SurfaceStroke,
                    strokeCap = StrokeCap.Round
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Day-of-week headers
        val weekdays = listOf("M", "T", "W", "T", "F", "S", "S")
        Row(modifier = Modifier.fillMaxWidth()) {
            weekdays.forEach { d ->
                Text(
                    text = d,
                    style = MaterialTheme.typography.labelSmall,
                    color = InkMuted,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        // Calendar grid
        val totalCells = leadingBlanks + days.size
        val rows = (totalCells + 6) / 7
        Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
            for (r in 0 until rows) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    for (c in 0 until 7) {
                        val idx = r * 7 + c - leadingBlanks
                        if (idx < 0 || idx >= days.size) {
                            Spacer(modifier = Modifier.weight(1f))
                        } else {
                            val day = days[idx]
                            val isSelected = day.dateKey == selectedDay?.dateKey
                            val bgColor = when {
                                day.isGoalMet -> NeonVolt.copy(alpha = 0.24f)
                                day.runCount > 0 -> NeonVolt.copy(alpha = 0.11f)
                                day.isRestDay -> CyberMintContainer
                                else -> ObsidianVoid
                            }
                            val borderColor = when {
                                isSelected -> NeonVolt
                                day.isToday -> CyberMint
                                day.isGoalMet -> NeonVolt.copy(alpha = 0.55f)
                                day.isRestDay -> CyberMint.copy(alpha = 0.45f)
                                else -> SurfaceStroke.copy(alpha = 0.5f)
                            }
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .aspectRatio(1f)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(bgColor)
                                    .border(if (isSelected) 1.5.dp else 1.dp, borderColor, RoundedCornerShape(10.dp))
                                    .clickable { selectedDayKey = day.dateKey },
                                contentAlignment = Alignment.Center
                            ) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text(
                                        text = day.dayOfMonth.toString(),
                                        style = MaterialTheme.typography.labelMedium.copy(
                                            fontFamily = JetBrainsMonoFontFamily,
                                            fontWeight = if (day.isToday || day.runCount > 0) FontWeight.Bold else FontWeight.Normal
                                        ),
                                        color = when {
                                            day.isGoalMet -> NeonVolt
                                            day.runCount > 0 -> InkWhite
                                            day.isRestDay -> CyberMint
                                            else -> InkMuted
                                        }
                                    )
                                    if (day.runCount > 0 || day.isRestDay) {
                                        Box(
                                            modifier = Modifier
                                                .size(5.dp)
                                                .clip(CircleShape)
                                                .background(if (day.runCount > 0) NeonVolt else CyberMint)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Selected Day Detail Readout + Rest Day Toggle
        if (selectedDay != null) {
            Spacer(modifier = Modifier.height(12.dp))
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
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = selectedDay.dateKey + if (selectedDay.isToday) " (Today)" else "",
                            style = MaterialTheme.typography.labelLarge,
                            color = InkWhite
                        )
                        if (selectedDay.runCount > 0) {
                            Text(
                                text = "${String.format(Locale.US, "%.2f", selectedDay.distanceKm)} km • ${selectedDay.runCount} run${if (selectedDay.runCount == 1) "" else "s"} • +${selectedDay.elevationGainMeters.toInt()}m elev",
                                style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFontFamily),
                                color = NeonVolt
                            )
                        } else if (selectedDay.isRestDay) {
                            Text(
                                text = "Logged Rest & Recovery Day",
                                style = MaterialTheme.typography.bodySmall,
                                color = CyberMint
                            )
                        } else {
                            Text(
                                text = "No runs logged on this day",
                                style = MaterialTheme.typography.bodySmall,
                                color = InkMuted
                            )
                        }
                    }

                    if (selectedDay.runCount == 0) {
                        OutlinedButton(
                            onClick = { onToggleRestDay(selectedDay.dateKey, selectedDay.isRestDay) },
                            border = BorderStroke(
                                1.dp,
                                if (selectedDay.isRestDay) CyberMint else SurfaceStroke
                            ),
                            shape = RoundedCornerShape(10.dp),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Bedtime,
                                contentDescription = null,
                                tint = if (selectedDay.isRestDay) CyberMint else InkSecondary,
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = if (selectedDay.isRestDay) "Rest On" else "Rest Day",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (selectedDay.isRestDay) CyberMint else InkSecondary
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun WaterTrackerCard(
    currentMl: Int,
    goalMl: Int,
    remindersEnabled: Boolean,
    reminderIntervalMin: Int,
    onAddWater: (Int) -> Unit,
    onUndoWater: () -> Unit,
    onOpenHydrationSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    val progress = (currentMl.toFloat() / goalMl.coerceAtLeast(500).toFloat()).coerceIn(0f, 1f)
    val percent = (progress * 100f).toInt()

    NeonCard(modifier = modifier.fillMaxWidth()) {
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
                    imageVector = Icons.Rounded.WaterDrop,
                    contentDescription = null,
                    tint = CyberMint,
                    modifier = Modifier.size(20.dp)
                )
                Column {
                    Text(
                        text = "HYDRATION TRACKER",
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontFamily = ChakraPetchFontFamily,
                            letterSpacing = 1.sp
                        ),
                        color = InkWhite
                    )
                    Text(
                        text = if (remindersEnabled) "Reminder every ${reminderIntervalMin}m" else "Tap to enable reminders",
                        style = MaterialTheme.typography.bodySmall,
                        color = if (remindersEnabled) CyberMint else InkMuted,
                        modifier = Modifier.clickable(onClick = onOpenHydrationSettings)
                    )
                }
            }

            Text(
                text = "$percent%",
                style = MaterialTheme.typography.titleLarge.copy(
                    fontFamily = JetBrainsMonoFontFamily,
                    fontWeight = FontWeight.Bold
                ),
                color = CyberMint
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Bottom
        ) {
            Text(
                text = "$currentMl ml",
                style = MaterialTheme.typography.headlineMedium.copy(
                    fontFamily = JetBrainsMonoFontFamily,
                    fontWeight = FontWeight.Bold
                ),
                color = InkWhite,
                modifier = Modifier.testTag("water_intake_value")
            )
            Text(
                text = "Goal: $goalMl ml",
                style = MaterialTheme.typography.bodySmall,
                color = InkSecondary
            )
        }

        Spacer(modifier = Modifier.height(8.dp))

        LinearProgressIndicator(
            progress = { progress },
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
                .clip(RoundedCornerShape(50)),
            color = CyberMint,
            trackColor = ObsidianVoid,
            strokeCap = StrokeCap.Round
        )

        Spacer(modifier = Modifier.height(12.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Button(
                onClick = { onAddWater(250) },
                colors = ButtonDefaults.buttonColors(
                    containerColor = CyberMintContainer,
                    contentColor = CyberMint
                ),
                border = BorderStroke(1.dp, CyberMint.copy(alpha = 0.5f)),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .testTag("water_add_250")
            ) {
                Text("+250 ml", style = MaterialTheme.typography.labelLarge)
            }

            Button(
                onClick = { onAddWater(500) },
                colors = ButtonDefaults.buttonColors(
                    containerColor = CyberMint,
                    contentColor = OnNeonDark
                ),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .testTag("water_add_500")
            ) {
                Text("+500 ml", style = MaterialTheme.typography.labelLarge)
            }

            FilledIconButton(
                onClick = onUndoWater,
                enabled = currentMl > 0,
                colors = IconButtonDefaults.filledIconButtonColors(
                    containerColor = ElevatedCardHigh,
                    contentColor = InkSecondary
                ),
                modifier = Modifier
                    .size(48.dp)
                    .testTag("water_undo_button")
            ) {
                Icon(Icons.Rounded.Remove, contentDescription = "Undo last water entry")
            }
        }
    }
}

@Composable
fun RecoveryAdvisorCard(
    recovery: RecoveryRecommendation,
    onToggleTodayRestDay: () -> Unit,
    modifier: Modifier = Modifier
) {
    val accentColor = when (recovery.level) {
        RecoveryLevel.READY -> NeonVolt
        RecoveryLevel.MODERATE -> CyberMint
        RecoveryLevel.ACTIVE_RECOVERY -> AmberFlame
        RecoveryLevel.REST_RECOMMENDED -> CrimsonStop
    }

    NeonCard(modifier = modifier.fillMaxWidth()) {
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
                    imageVector = Icons.Rounded.Favorite,
                    contentDescription = null,
                    tint = accentColor,
                    modifier = Modifier.size(20.dp)
                )
                Text(
                    text = "RECOVERY & READINESS",
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontFamily = ChakraPetchFontFamily,
                        letterSpacing = 1.sp
                    ),
                    color = InkWhite
                )
            }
            Surface(
                shape = RoundedCornerShape(50),
                color = ObsidianVoid,
                border = BorderStroke(1.dp, accentColor.copy(alpha = 0.5f))
            ) {
                Text(
                    text = "${recovery.readinessScore}/100",
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontFamily = JetBrainsMonoFontFamily,
                        fontWeight = FontWeight.Bold
                    ),
                    color = accentColor,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        Text(
            text = recovery.headline,
            style = MaterialTheme.typography.titleMedium,
            color = accentColor
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = recovery.advice,
            style = MaterialTheme.typography.bodySmall,
            color = InkSecondary
        )

        Spacer(modifier = Modifier.height(12.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "7d load: ${String.format(Locale.US, "%.1f", recovery.last7DaysKm)} km • ${recovery.restDaysThisWeek} rest day${if (recovery.restDaysThisWeek == 1) "" else "s"}",
                style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                color = InkMuted
            )

            OutlinedButton(
                onClick = onToggleTodayRestDay,
                border = BorderStroke(1.dp, if (recovery.isTodayRestDay) CyberMint else SurfaceStroke),
                shape = RoundedCornerShape(12.dp),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                modifier = Modifier.testTag("toggle_today_rest_day_button")
            ) {
                Icon(
                    imageVector = if (recovery.isTodayRestDay) Icons.Rounded.Check else Icons.Rounded.Bedtime,
                    contentDescription = null,
                    tint = if (recovery.isTodayRestDay) CyberMint else InkWhite,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = if (recovery.isTodayRestDay) "REST DAY LOGGED" else "LOG REST DAY",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (recovery.isTodayRestDay) CyberMint else InkWhite
                )
            }
        }
    }
}

@Composable
fun ElevationProfileChart(
    points: List<RoutePoint>,
    elevationGainMeters: Double,
    elevationLossMeters: Double,
    modifier: Modifier = Modifier
) {
    val altitudes = remember(points) {
        points.mapNotNull { if (it.altitudeMeters != 0.0) it.altitudeMeters else null }
    }

    NeonCard(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "ELEVATION PROFILE",
                style = MaterialTheme.typography.titleMedium.copy(
                    fontFamily = ChakraPetchFontFamily,
                    letterSpacing = 1.sp
                ),
                color = InkWhite
            )
            Text(
                text = "+${elevationGainMeters.toInt()}m / -${elevationLossMeters.toInt()}m",
                style = MaterialTheme.typography.labelMedium.copy(
                    fontFamily = JetBrainsMonoFontFamily,
                    fontWeight = FontWeight.Bold
                ),
                color = CyberMint
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        if (altitudes.size < 2) {
            Text(
                text = "Elevation altitude profile will appear when GPS altitude samples are recorded outdoors.",
                style = MaterialTheme.typography.bodySmall,
                color = InkMuted
            )
        } else {
            val minAlt = altitudes.minOrNull() ?: 0.0
            val maxAlt = altitudes.maxOrNull() ?: 1.0
            val span = (maxAlt - minAlt).coerceAtLeast(5.0)

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(110.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(ObsidianVoid)
                    .border(1.dp, SurfaceStroke, RoundedCornerShape(12.dp))
                    .padding(10.dp)
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val stepX = size.width / (altitudes.size - 1).coerceAtLeast(1)
                    val linePath = Path()
                    val fillPath = Path()

                    altitudes.forEachIndexed { idx, alt ->
                        val x = idx * stepX
                        val normY = ((alt - minAlt) / span).toFloat().coerceIn(0f, 1f)
                        val y = size.height - (normY * (size.height - 8.dp.toPx())) - 4.dp.toPx()
                        if (idx == 0) {
                            linePath.moveTo(x, y)
                            fillPath.moveTo(x, size.height)
                            fillPath.lineTo(x, y)
                        } else {
                            linePath.lineTo(x, y)
                            fillPath.lineTo(x, y)
                        }
                    }
                    fillPath.lineTo(size.width, size.height)
                    fillPath.close()

                    drawPath(
                        path = fillPath,
                        brush = Brush.verticalGradient(
                            colors = listOf(CyberMint.copy(alpha = 0.35f), Color.Transparent)
                        )
                    )
                    drawPath(
                        path = linePath,
                        color = CyberMint,
                        style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
                    )
                }
            }

            Spacer(modifier = Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Min ${minAlt.toInt()} m",
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                    color = InkMuted
                )
                Text(
                    text = "Max ${maxAlt.toInt()} m",
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                    color = InkMuted
                )
            }
        }
    }
}

@Composable
fun EmergencySosDialog(
    contactName: String,
    contactPhone: String,
    initialIncludeLocation: Boolean,
    currentLocation: RoutePoint?,
    buildSosMessage: (Boolean) -> String,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    var includeLocation by remember(initialIncludeLocation) { mutableStateOf(initialIncludeLocation) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = ElevatedCard,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Warning,
                    contentDescription = null,
                    tint = CrimsonStop
                )
                Text(
                    text = "EMERGENCY SOS",
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontFamily = ChakraPetchFontFamily,
                        fontWeight = FontWeight.Bold
                    ),
                    color = CrimsonStop
                )
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = if (contactPhone.isNotBlank()) {
                        "Emergency Contact: ${contactName.ifBlank { "Saved Contact" }} ($contactPhone)"
                    } else {
                        "No personal contact set yet (add one in Profile). You can still call emergency services or share your live GPS location now."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = InkSecondary
                )

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = ObsidianVoid,
                    border = BorderStroke(1.dp, SurfaceStroke),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Share Live GPS Location",
                                style = MaterialTheme.typography.titleSmall,
                                color = InkWhite
                            )
                            Text(
                                text = if (currentLocation != null) {
                                    String.format(Locale.US, "%.5f, %.5f", currentLocation.latitude, currentLocation.longitude)
                                } else {
                                    "Waiting for GPS fix..."
                                },
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                                color = if (currentLocation != null) NeonVolt else AmberFlame
                            )
                        }
                        Switch(
                            checked = includeLocation,
                            onCheckedChange = { includeLocation = it },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = OnNeonDark,
                                checkedTrackColor = NeonVolt
                            )
                        )
                    }
                }

                // SOS Action Buttons
                Button(
                    onClick = {
                        val msg = buildSosMessage(includeLocation)
                        val smsUri = Uri.parse("smsto:${Uri.encode(contactPhone)}")
                        val smsIntent = Intent(Intent.ACTION_SENDTO, smsUri).apply {
                            putExtra("sms_body", msg)
                        }
                        runCatching { context.startActivity(smsIntent) }
                        onDismiss()
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = CrimsonStop,
                        contentColor = InkWhite
                    ),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("sos_send_sms_button")
                ) {
                    Icon(Icons.Rounded.Sms, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("SEND SOS SMS ALERT", style = MaterialTheme.typography.labelLarge)
                }

                Button(
                    onClick = {
                        val msg = buildSosMessage(includeLocation)
                        val shareIntent = Intent(Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(Intent.EXTRA_SUBJECT, "EMERGENCY SOS • Live Location")
                            putExtra(Intent.EXTRA_TEXT, msg)
                        }
                        context.startActivity(Intent.createChooser(shareIntent, "Share SOS Alert"))
                        onDismiss()
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = CrimsonContainer,
                        contentColor = CrimsonStop
                    ),
                    border = BorderStroke(1.dp, CrimsonStop.copy(alpha = 0.6f)),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("sos_share_location_button")
                ) {
                    Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("SHARE LIVE LOCATION", style = MaterialTheme.typography.labelLarge)
                }

                OutlinedButton(
                    onClick = {
                        val dialNumber = contactPhone.ifBlank { "112" }
                        val dialIntent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:${Uri.encode(dialNumber)}"))
                        runCatching { context.startActivity(dialIntent) }
                        onDismiss()
                    },
                    border = BorderStroke(1.dp, SurfaceStroke),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("sos_dial_button")
                ) {
                    Icon(Icons.Rounded.Call, contentDescription = null, tint = InkWhite, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (contactPhone.isNotBlank()) "CALL EMERGENCY CONTACT" else "DIAL 112 EMERGENCY",
                        color = InkWhite,
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("CLOSE", color = InkSecondary)
            }
        }
    )
}

@Composable
fun IntervalSetupDialog(
    initialConfig: IntervalConfig,
    onSave: (IntervalConfig) -> Unit,
    onDismiss: () -> Unit
) {
    var enabled by remember(initialConfig) { mutableStateOf(initialConfig.enabled) }
    var runSec by remember(initialConfig) { mutableIntStateOf(initialConfig.runDurationSec) }
    var walkSec by remember(initialConfig) { mutableIntStateOf(initialConfig.walkDurationSec) }
    var rounds by remember(initialConfig) { mutableIntStateOf(initialConfig.rounds) }

    val totalSec = (runSec * rounds) + (walkSec * (rounds - 1).coerceAtLeast(0))

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = ElevatedCard,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(Icons.Rounded.Timer, contentDescription = null, tint = NeonVolt)
                Text(
                    text = "INTERVAL TRAINING",
                    style = MaterialTheme.typography.titleLarge.copy(fontFamily = ChakraPetchFontFamily),
                    color = InkWhite
                )
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text("Enable Interval Timers", style = MaterialTheme.typography.titleSmall, color = InkWhite)
                        Text("Voice & beep cues for run/walk phases", style = MaterialTheme.typography.bodySmall, color = InkSecondary)
                    }
                    Switch(
                        checked = enabled,
                        onCheckedChange = { enabled = it },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = OnNeonDark,
                            checkedTrackColor = NeonVolt
                        ),
                        modifier = Modifier.testTag("interval_enable_switch")
                    )
                }

                IntervalStepperRow(
                    label = "Run Phase",
                    valueText = RunMetricsCalculator.formatTimerSeconds(runSec),
                    accent = NeonVolt,
                    onMinus = { runSec = (runSec - 15).coerceAtLeast(15) },
                    onPlus = { runSec = (runSec + 15).coerceAtMost(1800) }
                )

                IntervalStepperRow(
                    label = "Walk Recovery",
                    valueText = RunMetricsCalculator.formatTimerSeconds(walkSec),
                    accent = CyberMint,
                    onMinus = { walkSec = (walkSec - 15).coerceAtLeast(15) },
                    onPlus = { walkSec = (walkSec + 15).coerceAtMost(900) }
                )

                IntervalStepperRow(
                    label = "Total Rounds",
                    valueText = "$rounds x",
                    accent = AmberFlame,
                    onMinus = { rounds = (rounds - 1).coerceAtLeast(1) },
                    onPlus = { rounds = (rounds + 1).coerceAtMost(30) }
                )

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = ObsidianVoid,
                    border = BorderStroke(1.dp, SurfaceStroke),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Planned Interval Duration", style = MaterialTheme.typography.bodySmall, color = InkSecondary)
                        Text(
                            text = RunMetricsCalculator.formatDuration(totalSec * 1000L),
                            style = MaterialTheme.typography.labelLarge.copy(fontFamily = JetBrainsMonoFontFamily),
                            color = NeonVolt
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(
                        IntervalConfig(
                            enabled = enabled,
                            runDurationSec = runSec,
                            walkDurationSec = walkSec,
                            rounds = rounds
                        )
                    )
                    onDismiss()
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = NeonVolt,
                    contentColor = OnNeonDark
                ),
                modifier = Modifier.testTag("interval_save_button")
            ) {
                Text("APPLY", style = MaterialTheme.typography.labelLarge)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("CANCEL", color = InkSecondary)
            }
        }
    )
}

@Composable
private fun IntervalStepperRow(
    label: String,
    valueText: String,
    accent: Color,
    onMinus: () -> Unit,
    onPlus: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = InkSecondary)
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FilledIconButton(
                onClick = onMinus,
                colors = IconButtonDefaults.filledIconButtonColors(
                    containerColor = ElevatedCardHigh,
                    contentColor = InkWhite
                ),
                modifier = Modifier.size(40.dp)
            ) {
                Icon(Icons.Rounded.Remove, contentDescription = "Decrease $label")
            }
            Text(
                text = valueText,
                style = MaterialTheme.typography.titleMedium.copy(
                    fontFamily = JetBrainsMonoFontFamily,
                    fontWeight = FontWeight.Bold
                ),
                color = accent,
                modifier = Modifier.width(56.dp),
                textAlign = TextAlign.Center
            )
            FilledIconButton(
                onClick = onPlus,
                colors = IconButtonDefaults.filledIconButtonColors(
                    containerColor = ElevatedCardHigh,
                    contentColor = accent
                ),
                modifier = Modifier.size(40.dp)
            ) {
                Icon(Icons.Rounded.Add, contentDescription = "Increase $label")
            }
        }
    }
}
