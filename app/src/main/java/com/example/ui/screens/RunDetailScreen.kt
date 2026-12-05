package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.Route
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Terrain
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.model.RunMetricsCalculator
import com.example.model.RunSession
import com.example.ui.components.ElevationProfileChart
import com.example.ui.components.MetricBadgeTile
import com.example.ui.components.NeonCard
import com.example.ui.components.OsmRouteMap
import com.example.ui.components.RouteMiniCanvas
import com.example.ui.theme.AmberFlame
import com.example.ui.theme.ChakraPetchFontFamily
import com.example.ui.theme.CrimsonStop
import com.example.ui.theme.CyberMint
import com.example.ui.theme.ElevatedCard
import com.example.ui.theme.InkMuted
import com.example.ui.theme.InkSecondary
import com.example.ui.theme.InkWhite
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.NeonVolt
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.OnNeonDark
import com.example.ui.theme.SurfaceStroke

@Composable
fun RunDetailScreen(
    run: RunSession?,
    onBack: () -> Unit,
    onSaveNotes: (Long, String) -> Unit,
    onDeleteRun: (Long) -> Unit,
    onExportRunPdf: (RunSession) -> Unit,
    onShareRunPdf: (RunSession) -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)

    var showDeleteDialog by remember { mutableStateOf(false) }
    var notesDraft by remember(run?.id, run?.notes) { mutableStateOf(run?.notes ?: "") }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(ObsidianVoid),
        contentAlignment = Alignment.TopCenter
    ) {
        if (run == null) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .padding(24.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text("Run not found", style = MaterialTheme.typography.titleLarge, color = InkWhite)
                Spacer(modifier = Modifier.height(12.dp))
                Button(onClick = onBack) { Text("Back") }
            }
            return@Box
        }

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 640.dp)
                .statusBarsPadding()
                .navigationBarsPadding(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Top Bar
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = onBack,
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("run_detail_back_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = stringResource(R.string.cd_back),
                                tint = InkWhite
                            )
                        }
                        Column {
                            Text(
                                text = "RUN SUMMARY",
                                style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.6.sp),
                                color = NeonVolt
                            )
                            Text(
                                text = RunMetricsCalculator.formatDateTime(run.startTimeMillis),
                                style = MaterialTheme.typography.titleMedium,
                                color = InkWhite
                            )
                        }
                    }

                    IconButton(
                        onClick = { showDeleteDialog = true },
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("run_detail_delete_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Delete,
                            contentDescription = stringResource(R.string.action_delete),
                            tint = CrimsonStop
                        )
                    }
                }
            }

            // Route Map Preview
            item {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(250.dp),
                    shape = RoundedCornerShape(22.dp),
                    color = ElevatedCard,
                    border = BorderStroke(1.dp, SurfaceStroke)
                ) {
                    if (run.routePoints.size >= 2) {
                        OsmRouteMap(
                            routePoints = run.routePoints,
                            currentLocation = run.routePoints.lastOrNull(),
                            followUser = false,
                            fitBoundsToRoute = true,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        RouteMiniCanvas(
                            points = run.routePoints,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                }
            }

            // Export Single Workout PDF Action Row
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = { onExportRunPdf(run) },
                        border = BorderStroke(1.dp, NeonVolt.copy(alpha = 0.55f)),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("run_detail_export_pdf_button")
                    ) {
                        Icon(Icons.Rounded.PictureAsPdf, contentDescription = null, tint = NeonVolt, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("SAVE PDF REPORT", color = NeonVolt, style = MaterialTheme.typography.labelLarge)
                    }
                    OutlinedButton(
                        onClick = { onShareRunPdf(run) },
                        border = BorderStroke(1.dp, SurfaceStroke),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("run_detail_share_pdf_button")
                    ) {
                        Icon(Icons.Rounded.Share, contentDescription = null, tint = InkWhite, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("SHARE PDF", color = InkWhite, style = MaterialTheme.typography.labelLarge)
                    }
                }
            }

            // Hero Distance & Telemetry Card
            item {
                NeonCard(accentBorder = true, modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text("TOTAL DISTANCE", style = MaterialTheme.typography.labelSmall, color = InkMuted)
                            Row(verticalAlignment = Alignment.Bottom) {
                                Text(
                                    text = RunMetricsCalculator.formatDistanceKm(run.distanceMeters),
                                    style = MaterialTheme.typography.displayLarge.copy(
                                        fontFamily = JetBrainsMonoFontFamily,
                                        fontWeight = FontWeight.Bold
                                    ),
                                    color = NeonVolt
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "KM",
                                    style = MaterialTheme.typography.titleMedium.copy(fontFamily = ChakraPetchFontFamily),
                                    color = InkSecondary,
                                    modifier = Modifier.padding(bottom = 8.dp)
                                )
                            }
                        }

                        Column(horizontalAlignment = Alignment.End) {
                            Text("DURATION", style = MaterialTheme.typography.labelSmall, color = InkMuted)
                            Text(
                                text = RunMetricsCalculator.formatFullClock(run.durationMillis),
                                style = MaterialTheme.typography.headlineMedium.copy(
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = InkWhite
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        MetricBadgeTile(
                            label = "Avg Pace",
                            value = RunMetricsCalculator.formatPace(run.avgPaceSecPerKm),
                            unit = "/km",
                            icon = Icons.Rounded.Speed,
                            accentColor = CyberMint,
                            modifier = Modifier.weight(1f)
                        )
                        MetricBadgeTile(
                            label = "Calories",
                            value = RunMetricsCalculator.formatCalories(run.caloriesBurned),
                            unit = "kcal",
                            icon = Icons.Rounded.LocalFireDepartment,
                            accentColor = AmberFlame,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        MetricBadgeTile(
                            label = "Avg Speed",
                            value = RunMetricsCalculator.formatSpeedKmh(run.avgSpeedKmh),
                            unit = "km/h",
                            icon = Icons.Rounded.Route,
                            accentColor = NeonVolt,
                            modifier = Modifier.weight(1f)
                        )
                        MetricBadgeTile(
                            label = "Max Speed",
                            value = RunMetricsCalculator.formatSpeedKmh(run.maxSpeedKmh),
                            unit = "km/h",
                            icon = Icons.Rounded.Bolt,
                            accentColor = NeonVolt,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        MetricBadgeTile(
                            label = "Elev. Gain",
                            value = "+${run.elevationGainMeters.toInt()}",
                            unit = "m",
                            icon = Icons.Rounded.Terrain,
                            accentColor = CyberMint,
                            modifier = Modifier.weight(1f)
                        )
                        MetricBadgeTile(
                            label = "GPS Points",
                            value = "${run.routePoints.size}",
                            unit = "pts",
                            icon = Icons.Rounded.Route,
                            accentColor = InkWhite,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            // Elevation Profile Chart
            item {
                ElevationProfileChart(
                    points = run.routePoints,
                    elevationGainMeters = run.elevationGainMeters,
                    elevationLossMeters = run.elevationLossMeters
                )
            }

            // Kilometer Splits Breakdown
            if (run.splits.isNotEmpty()) {
                item {
                    val fastestPace = run.splits.minOfOrNull { it.paceSecondsPerKm } ?: 0.0

                    NeonCard(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Rounded.Timer, contentDescription = null, tint = NeonVolt, modifier = Modifier.size(18.dp))
                            Text(
                                text = stringResource(R.string.label_km_splits),
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontFamily = ChakraPetchFontFamily,
                                    letterSpacing = 1.sp
                                ),
                                color = InkWhite
                            )
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            run.splits.forEach { split ->
                                val isFastest = split.paceSecondsPerKm <= fastestPace + 0.5
                                val barFraction = (fastestPace.coerceAtLeast(1.0) / split.paceSecondsPerKm.coerceAtLeast(1.0))
                                    .toFloat().coerceIn(0.25f, 1f)
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Text(
                                        text = "KM ${split.kmIndex}",
                                        style = MaterialTheme.typography.labelMedium.copy(fontFamily = JetBrainsMonoFontFamily),
                                        color = if (isFastest) NeonVolt else InkSecondary,
                                        modifier = Modifier.width(48.dp)
                                    )
                                    LinearProgressIndicator(
                                        progress = { barFraction },
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(8.dp)
                                            .clip(RoundedCornerShape(50)),
                                        color = if (isFastest) NeonVolt else CyberMint,
                                        trackColor = ObsidianVoid,
                                        strokeCap = StrokeCap.Round
                                    )
                                    Text(
                                        text = "${RunMetricsCalculator.formatPace(split.paceSecondsPerKm)} /km",
                                        style = MaterialTheme.typography.labelMedium.copy(
                                            fontFamily = JetBrainsMonoFontFamily,
                                            fontWeight = FontWeight.Bold
                                        ),
                                        color = if (isFastest) NeonVolt else InkWhite,
                                        modifier = Modifier.width(74.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Run Notes Section
            item {
                NeonCard(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = "WORKOUT NOTES",
                        style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.4.sp),
                        color = NeonVolt
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(
                        value = notesDraft,
                        onValueChange = { notesDraft = it },
                        placeholder = { Text("How did the run feel? Terrain, shoes, weather...", color = InkMuted) },
                        minLines = 2,
                        maxLines = 4,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = NeonVolt,
                            unfocusedBorderColor = SurfaceStroke,
                            focusedTextColor = InkWhite,
                            unfocusedTextColor = InkWhite,
                            cursorColor = NeonVolt
                        ),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("run_notes_input")
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Button(
                        onClick = { onSaveNotes(run.id, notesDraft) },
                        colors = ButtonDefaults.buttonColors(containerColor = NeonVolt, contentColor = OnNeonDark),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .align(Alignment.End)
                            .testTag("save_notes_button")
                    ) {
                        Text("SAVE NOTES", style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }
    }

    if (showDeleteDialog && run != null) {
        AlertDialog(
            onDismissRequest = { showDeleteDialog = false },
            containerColor = ElevatedCard,
            title = { Text("Delete Run?", color = InkWhite) },
            text = {
                Text(
                    "This will permanently remove this run and its GPS route from your local device history.",
                    color = InkSecondary
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showDeleteDialog = false
                        onDeleteRun(run.id)
                        onBack()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = CrimsonStop, contentColor = InkWhite)
                ) { Text(stringResource(R.string.action_delete)) }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteDialog = false }) {
                    Text(stringResource(R.string.action_cancel), color = InkSecondary)
                }
            }
        )
    }
}
