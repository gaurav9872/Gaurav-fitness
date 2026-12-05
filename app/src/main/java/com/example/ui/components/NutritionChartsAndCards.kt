package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.DirectionsRun
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.MonitorWeight
import androidx.compose.material.icons.rounded.Undo
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.DailyNutritionTargets
import com.example.model.RecoveryRecommendation
import com.example.model.SleepLogEntry
import com.example.model.WeeklyNutritionReport
import com.example.model.WeightLogEntry
import com.example.ui.theme.AmberContainer
import com.example.ui.theme.AmberFlame
import com.example.ui.theme.CyberMint
import com.example.ui.theme.CyberMintContainer
import com.example.ui.theme.ElevatedCardHigh
import com.example.ui.theme.InkMuted
import com.example.ui.theme.InkSecondary
import com.example.ui.theme.InkWhite
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.NeonLime
import com.example.ui.theme.NeonVolt
import com.example.ui.theme.NeonVoltContainer
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.OnNeonDark
import com.example.ui.theme.SurfaceStroke
import java.util.Locale
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.roundToInt
import kotlin.math.sin

@Composable
fun CalorieMacroHeroCard(
    targets: DailyNutritionTargets,
    consumedCalories: Int,
    consumedProtein: Double,
    consumedCarbs: Double,
    consumedFat: Double,
    remainingCalories: Int,
    remainingProtein: Double,
    modifier: Modifier = Modifier
) {
    val rawProgress = (consumedCalories.toFloat() / targets.totalTargetCalories.coerceAtLeast(1)).coerceIn(0f, 1f)
    val animatedProgress by animateFloatAsState(
        targetValue = rawProgress,
        animationSpec = tween(750, easing = FastOutSlowInEasing),
        label = "cal_ring"
    )

    NeonCard(modifier = modifier.fillMaxWidth(), accentBorder = true) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Remaining / Target Calorie Ring
            Box(
                modifier = Modifier.size(132.dp),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val stroke = 11.dp.toPx()
                    val inset = stroke / 2f + 4.dp.toPx()
                    val arcSize = Size(size.width - inset * 2, size.height - inset * 2)
                    val topLeft = Offset(inset, inset)

                    drawArc(
                        color = SurfaceStroke,
                        startAngle = -90f,
                        sweepAngle = 360f,
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        style = Stroke(width = stroke, cap = StrokeCap.Round)
                    )
                    if (animatedProgress > 0.005f) {
                        val sweep = 360f * animatedProgress
                        drawArc(
                            color = NeonVolt.copy(alpha = 0.22f),
                            startAngle = -90f,
                            sweepAngle = sweep,
                            useCenter = false,
                            topLeft = topLeft,
                            size = arcSize,
                            style = Stroke(width = stroke + 5.dp.toPx(), cap = StrokeCap.Round)
                        )
                        drawArc(
                            brush = Brush.sweepGradient(listOf(CyberMint, NeonVolt, NeonLime, NeonVolt)),
                            startAngle = -90f,
                            sweepAngle = sweep,
                            useCenter = false,
                            topLeft = topLeft,
                            size = arcSize,
                            style = Stroke(width = stroke, cap = StrokeCap.Round)
                        )
                        val endRad = (-90f + sweep) * (PI / 180.0)
                        val radius = arcSize.width / 2f
                        drawCircle(
                            color = InkWhite,
                            radius = stroke * 0.33f,
                            center = Offset(
                                size.width / 2f + (radius * cos(endRad)).toFloat(),
                                size.height / 2f + (radius * sin(endRad)).toFloat()
                            )
                        )
                    }
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "$remainingCalories",
                        style = MaterialTheme.typography.headlineSmall.copy(
                            fontFamily = JetBrainsMonoFontFamily,
                            fontWeight = FontWeight.Bold
                        ),
                        color = NeonVolt
                    )
                    Text(
                        text = "KCAL LEFT",
                        style = MaterialTheme.typography.labelSmall,
                        color = InkSecondary
                    )
                    Text(
                        text = "$consumedCalories / ${targets.totalTargetCalories}",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = JetBrainsMonoFontFamily,
                            fontSize = 10.sp
                        ),
                        color = InkMuted
                    )
                }
            }

            // Remaining Protein & Macro Bars
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = NeonVoltContainer,
                    border = BorderStroke(1.dp, NeonVolt.copy(alpha = 0.35f))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 7.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "PROTEIN LEFT",
                            style = MaterialTheme.typography.labelSmall,
                            color = NeonVolt
                        )
                        Text(
                            text = "${String.format(Locale.US, "%.0f", remainingProtein)} g",
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontFamily = JetBrainsMonoFontFamily,
                                fontWeight = FontWeight.Bold
                            ),
                            color = InkWhite
                        )
                    }
                }

                MacroBarRow(
                    label = "Protein",
                    consumed = consumedProtein,
                    target = targets.proteinGrams,
                    color = NeonVolt
                )
                MacroBarRow(
                    label = "Carbs",
                    consumed = consumedCarbs,
                    target = targets.carbsGrams,
                    color = CyberMint
                )
                MacroBarRow(
                    label = "Fats",
                    consumed = consumedFat,
                    target = targets.fatGrams,
                    color = AmberFlame
                )
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        // Zero Double-Counting Transparent Breakdown
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = ObsidianVoid,
            border = BorderStroke(1.dp, SurfaceStroke)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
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
                            imageVector = Icons.Rounded.DirectionsRun,
                            contentDescription = null,
                            tint = NeonVolt,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "AUTO-ADJUSTED FOR RUNS",
                            style = MaterialTheme.typography.labelSmall,
                            color = NeonVolt
                        )
                    }
                    Text(
                        text = "No Double Counting",
                        style = MaterialTheme.typography.labelSmall,
                        color = CyberMint
                    )
                }

                val goalSign = if (targets.goalAdjustmentCalories >= 0) "+" else ""
                Text(
                    text = "Base ${targets.baseNonRunCalories} + Today's Run (${String.format(Locale.US, "%.2f", targets.todayRunDistanceKm)} km: +${targets.runActivityBonusCalories}) ${goalSign}${targets.goalAdjustmentCalories} goal = ${targets.totalTargetCalories} kcal",
                    style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFontFamily, fontSize = 11.sp),
                    color = InkSecondary
                )

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Info,
                        contentDescription = null,
                        tint = InkMuted,
                        modifier = Modifier.size(13.dp)
                    )
                    Text(
                        text = if (targets.floorApplied) {
                            "Safe minimum intake floor applied • ${targets.estimationLabel}"
                        } else {
                            targets.estimationLabel
                        },
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                        color = InkMuted
                    )
                }
            }
        }
    }
}

@Composable
private fun MacroBarRow(
    label: String,
    consumed: Double,
    target: Int,
    color: Color
) {
    val progress = (consumed / target.coerceAtLeast(1)).toFloat().coerceIn(0f, 1f)
    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(text = label, style = MaterialTheme.typography.labelSmall, color = InkSecondary)
            Text(
                text = "${consumed.roundToInt()} / ${target}g",
                style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                color = InkWhite
            )
        }
        LinearProgressIndicator(
            progress = { progress },
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(RoundedCornerShape(50)),
            color = color,
            trackColor = SurfaceStroke
        )
    }
}

@Composable
fun WellnessRecoveryStripCard(
    todayWaterMl: Int,
    waterGoalMl: Int,
    todaySleep: SleepLogEntry?,
    sleepGoalHours: Double,
    recovery: RecoveryRecommendation,
    onAddWater: (Int) -> Unit,
    onUndoWater: () -> Unit,
    onOpenSleepDialog: () -> Unit,
    modifier: Modifier = Modifier
) {
    val waterProgress = (todayWaterMl.toFloat() / waterGoalMl.coerceAtLeast(500)).coerceIn(0f, 1f)

    NeonCard(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "HYDRATION, SLEEP & RECOVERY",
                style = MaterialTheme.typography.labelMedium,
                color = NeonVolt
            )
            Surface(
                shape = RoundedCornerShape(50),
                color = CyberMintContainer,
                border = BorderStroke(1.dp, CyberMint.copy(alpha = 0.4f))
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Favorite,
                        contentDescription = null,
                        tint = CyberMint,
                        modifier = Modifier.size(13.dp)
                    )
                    Text(
                        text = "Readiness ${recovery.readinessScore}%",
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                        color = CyberMint
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Water Row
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
                    contentDescription = "Water intake",
                    tint = CyberMint,
                    modifier = Modifier.size(18.dp)
                )
                Column {
                    Text(
                        text = "$todayWaterMl / $waterGoalMl ml",
                        style = MaterialTheme.typography.titleSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                        color = InkWhite
                    )
                    Text(text = "Daily Water", style = MaterialTheme.typography.labelSmall, color = InkMuted)
                }
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                OutlinedButton(
                    onClick = { onAddWater(250) },
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, CyberMint.copy(alpha = 0.5f)),
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                    modifier = Modifier.testTag("nutrition_add_water_250")
                ) {
                    Text("+250ml", style = MaterialTheme.typography.labelSmall, color = CyberMint)
                }
                OutlinedButton(
                    onClick = { onAddWater(500) },
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, NeonVolt.copy(alpha = 0.5f)),
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                    modifier = Modifier.testTag("nutrition_add_water_500")
                ) {
                    Text("+500ml", style = MaterialTheme.typography.labelSmall, color = NeonVolt)
                }
                IconButton(
                    onClick = onUndoWater,
                    modifier = Modifier.size(36.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Undo,
                        contentDescription = "Undo last water log",
                        tint = InkMuted,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(6.dp))
        LinearProgressIndicator(
            progress = { waterProgress },
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(RoundedCornerShape(50)),
            color = CyberMint,
            trackColor = SurfaceStroke
        )

        Spacer(modifier = Modifier.height(14.dp))

        // Sleep & Recovery Row
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = ElevatedCardHigh,
            border = BorderStroke(1.dp, SurfaceStroke)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Bedtime,
                        contentDescription = "Sleep log",
                        tint = AmberFlame,
                        modifier = Modifier.size(20.dp)
                    )
                    Column {
                        Text(
                            text = todaySleep?.let {
                                "${String.format(Locale.US, "%.1f", it.durationHours)}h Sleep • Quality ${it.qualityRating}/5"
                            } ?: "No Sleep Logged Today",
                            style = MaterialTheme.typography.titleSmall,
                            color = InkWhite
                        )
                        Text(
                            text = "Goal ${String.format(Locale.US, "%.1f", sleepGoalHours)}h • ${recovery.headline}",
                            style = MaterialTheme.typography.bodySmall,
                            color = InkSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Button(
                    onClick = onOpenSleepDialog,
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = AmberContainer,
                        contentColor = AmberFlame
                    ),
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                    modifier = Modifier.testTag("log_sleep_button")
                ) {
                    Text(
                        text = if (todaySleep == null) "Log Sleep" else "Edit",
                        style = MaterialTheme.typography.labelMedium
                    )
                }
            }
        }
    }
}

@Composable
fun WeeklyNutritionReportCard(
    report: WeeklyNutritionReport,
    modifier: Modifier = Modifier
) {
    var selectedIdx by remember(report.days.size) {
        mutableIntStateOf((report.days.lastIndex).coerceAtLeast(0))
    }
    val safeIdx = selectedIdx.coerceIn(0, (report.days.lastIndex).coerceAtLeast(0))
    val selectedDay = report.days.getOrNull(safeIdx)
    val maxCal = max(2000, report.days.maxOfOrNull { max(it.caloriesConsumed, it.calorieTarget) } ?: 2200)

    NeonCard(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = "WEEKLY NUTRITION REPORT",
                    style = MaterialTheme.typography.labelMedium,
                    color = NeonVolt
                )
                Text(
                    text = "7-Day Intake vs Dynamic Run-Adjusted Targets",
                    style = MaterialTheme.typography.bodySmall,
                    color = InkMuted
                )
            }
            Icon(
                imageVector = Icons.Rounded.Bolt,
                contentDescription = null,
                tint = NeonVolt,
                modifier = Modifier.size(20.dp)
            )
        }

        Spacer(modifier = Modifier.height(14.dp))

        // Summary KPI Pills
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            CompactStatPill(
                label = "AVG KCAL",
                value = if (report.avgDailyCalories > 0) "${report.avgDailyCalories}" else "—",
                accent = NeonVolt,
                modifier = Modifier.weight(1f)
            )
            CompactStatPill(
                label = "AVG PROTEIN",
                value = if (report.avgDailyProtein > 0.0) "${report.avgDailyProtein.roundToInt()}g" else "—",
                accent = CyberMint,
                modifier = Modifier.weight(1f)
            )
            CompactStatPill(
                label = "PROTEIN HITS",
                value = "${report.proteinGoalDaysHit}/7d",
                accent = AmberFlame,
                modifier = Modifier.weight(1f)
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        if (selectedDay != null) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(ObsidianVoid)
                    .border(1.dp, SurfaceStroke, RoundedCornerShape(12.dp))
                    .padding(horizontal = 12.dp, vertical = 9.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "${selectedDay.dayLabel} (${selectedDay.dateKey})",
                        style = MaterialTheme.typography.labelMedium,
                        color = InkWhite
                    )
                    Text(
                        text = "Run: ${String.format(Locale.US, "%.1f", selectedDay.runDistanceKm)} km (+${selectedDay.runCaloriesBurned} kcal)",
                        style = MaterialTheme.typography.bodySmall,
                        color = InkMuted
                    )
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = "${selectedDay.caloriesConsumed} / ${selectedDay.calorieTarget} kcal",
                        style = MaterialTheme.typography.labelMedium.copy(fontFamily = JetBrainsMonoFontFamily),
                        color = NeonVolt
                    )
                    Text(
                        text = "Protein: ${selectedDay.proteinConsumed.roundToInt()} / ${selectedDay.proteinTarget}g",
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                        color = CyberMint
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        // 7-day interactive dual bar chart (Calorie & Protein fill)
        if (report.days.isNotEmpty()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(136.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.Bottom
            ) {
                report.days.forEachIndexed { idx, day ->
                    val isSelected = idx == safeIdx
                    val calFrac = (day.caloriesConsumed.toFloat() / maxCal).coerceIn(0f, 1f)
                    val targetFrac = (day.calorieTarget.toFloat() / maxCal).coerceIn(0.1f, 1f)
                    val animFrac by animateFloatAsState(
                        targetValue = if (day.caloriesConsumed > 0) calFrac.coerceAtLeast(0.08f) else 0.04f,
                        animationSpec = tween(500, easing = FastOutSlowInEasing),
                        label = "nut_bar_$idx"
                    )

                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { selectedIdx = idx }
                            .padding(vertical = 2.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(106.dp),
                            contentAlignment = Alignment.BottomCenter
                        ) {
                            Canvas(modifier = Modifier.fillMaxSize()) {
                                val bw = (size.width * 0.56f).coerceIn(10.dp.toPx(), 24.dp.toPx())
                                val x = (size.width - bw) / 2f
                                // Target pillar outline
                                val targetH = size.height * targetFrac
                                drawRoundRect(
                                    color = SurfaceStroke.copy(alpha = 0.5f),
                                    topLeft = Offset(x, size.height - targetH),
                                    size = Size(bw, targetH),
                                    cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx())
                                )
                                val barH = size.height * animFrac
                                val brush = when {
                                    day.caloriesConsumed <= 0 -> Brush.verticalGradient(listOf(SurfaceStroke, SurfaceStroke))
                                    isSelected -> Brush.verticalGradient(listOf(NeonLime, NeonVolt, CyberMint))
                                    else -> Brush.verticalGradient(listOf(NeonVolt.copy(alpha = 0.7f), CyberMint.copy(alpha = 0.45f)))
                                }
                                drawRoundRect(
                                    brush = brush,
                                    topLeft = Offset(x, size.height - barH),
                                    size = Size(bw, barH),
                                    cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx())
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(5.dp))
                        Text(
                            text = day.dayLabel,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                            ),
                            color = if (isSelected) NeonVolt else InkMuted,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun BodyWeightProgressCard(
    currentWeightKg: Double,
    weightLogs: List<WeightLogEntry>,
    onLogWeightClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val latest = weightLogs.lastOrNull()?.weightKg ?: currentWeightKg
    val first = weightLogs.firstOrNull()?.weightKg ?: currentWeightKg
    val delta = latest - first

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
                    imageVector = Icons.Rounded.MonitorWeight,
                    contentDescription = null,
                    tint = NeonVolt,
                    modifier = Modifier.size(20.dp)
                )
                Column {
                    Text(
                        text = "BODY WEIGHT PROGRESS",
                        style = MaterialTheme.typography.labelMedium,
                        color = NeonVolt
                    )
                    Text(
                        text = "${String.format(Locale.US, "%.1f", latest)} kg" +
                            if (weightLogs.size >= 2) {
                                val sign = if (delta >= 0) "+" else ""
                                " (${sign}${String.format(Locale.US, "%.1f", delta)} kg)"
                            } else " • Profile baseline",
                        style = MaterialTheme.typography.titleMedium.copy(fontFamily = JetBrainsMonoFontFamily),
                        color = InkWhite
                    )
                }
            }

            Button(
                onClick = onLogWeightClick,
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = NeonVolt,
                    contentColor = OnNeonDark
                ),
                contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                modifier = Modifier.testTag("log_weight_button")
            ) {
                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("Log", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold))
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(132.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(ObsidianVoid)
                .border(1.dp, SurfaceStroke, RoundedCornerShape(14.dp))
                .padding(12.dp),
            contentAlignment = Alignment.Center
        ) {
            val points = remember(weightLogs, currentWeightKg) {
                if (weightLogs.size >= 2) weightLogs.takeLast(14).map { it.weightKg }
                else listOf(currentWeightKg, latest)
            }

            Canvas(modifier = Modifier.fillMaxSize()) {
                val minW = (points.minOrNull() ?: 60.0) - 1.5
                val maxW = (points.maxOrNull() ?: 80.0) + 1.5
                val span = (maxW - minW).coerceAtLeast(2.0)

                // Horizontal grid lines
                for (i in 0..3) {
                    val y = size.height * (i / 3f)
                    drawLine(
                        color = SurfaceStroke.copy(alpha = 0.45f),
                        start = Offset(0f, y),
                        end = Offset(size.width, y),
                        strokeWidth = 1f
                    )
                }

                val padX = 10.dp.toPx()
                val usableW = (size.width - padX * 2).coerceAtLeast(1f)
                val stepX = if (points.size > 1) usableW / (points.size - 1) else 0f

                val coords = points.mapIndexed { idx, w ->
                    val x = padX + idx * stepX
                    val normY = ((w - minW) / span).toFloat().coerceIn(0f, 1f)
                    val y = size.height - (normY * (size.height - 16.dp.toPx()) + 8.dp.toPx())
                    Offset(x, y)
                }

                val linePath = Path().apply {
                    coords.forEachIndexed { idx, pt ->
                        if (idx == 0) moveTo(pt.x, pt.y) else lineTo(pt.x, pt.y)
                    }
                }
                val areaPath = Path().apply {
                    addPath(linePath)
                    lineTo(coords.last().x, size.height)
                    lineTo(coords.first().x, size.height)
                    close()
                }

                drawPath(
                    path = areaPath,
                    brush = Brush.verticalGradient(
                        listOf(NeonVolt.copy(alpha = 0.25f), Color.Transparent)
                    )
                )
                drawPath(
                    path = linePath,
                    color = NeonVolt,
                    style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
                )
                coords.forEachIndexed { idx, pt ->
                    drawCircle(
                        color = if (idx == coords.lastIndex) InkWhite else NeonVolt,
                        radius = if (idx == coords.lastIndex) 5.dp.toPx() else 3.5.dp.toPx(),
                        center = pt
                    )
                }
            }
        }

        if (weightLogs.isEmpty()) {
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "Log your morning weight once or twice a week to visualize your trend.",
                style = MaterialTheme.typography.bodySmall,
                color = InkMuted
            )
        }
    }
}

@Composable
private fun CompactStatPill(
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        color = ElevatedCardHigh,
        border = BorderStroke(1.dp, SurfaceStroke)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(text = label, style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp), color = InkMuted)
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.titleSmall.copy(
                    fontFamily = JetBrainsMonoFontFamily,
                    fontWeight = FontWeight.Bold
                ),
                color = accent
            )
        }
    }
}
