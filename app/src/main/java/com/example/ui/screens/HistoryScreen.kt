package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.DirectionsRun
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.Route
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Terrain
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.model.RunMetricsCalculator
import com.example.model.RunSession
import com.example.ui.components.RouteMiniCanvas
import com.example.ui.theme.AmberFlame
import com.example.ui.theme.ChakraPetchFontFamily
import com.example.ui.theme.CyberMint
import com.example.ui.theme.ElevatedCard
import com.example.ui.theme.InkMuted
import com.example.ui.theme.InkSecondary
import com.example.ui.theme.InkWhite
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.NeonVolt
import com.example.ui.theme.NeonVoltContainer
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.OnNeonDark
import com.example.ui.theme.SurfaceStroke

@Composable
fun HistoryScreen(
    runs: List<RunSession>,
    onRunClick: (Long) -> Unit,
    onExportCsvSave: () -> Unit,
    onExportCsvShare: () -> Unit,
    onExportPdfSave: () -> Unit,
    onExportPdfShare: () -> Unit,
    onStartFirstRun: () -> Unit,
    modifier: Modifier = Modifier
) {
    val totalElevationGain = runs.sumOf { it.elevationGainMeters }
    val routesWithGps = runs.count { it.routePoints.size >= 2 }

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
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "ROUTE & ELEVATION ARCHIVE",
                                style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.6.sp),
                                color = NeonVolt
                            )
                            Text(
                                text = "Running History",
                                style = MaterialTheme.typography.headlineLarge,
                                color = InkWhite
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = ElevatedCard,
                            border = BorderStroke(1.dp, SurfaceStroke)
                        ) {
                            Text(
                                text = "${runs.size} runs",
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontFamily = JetBrainsMonoFontFamily
                                ),
                                color = NeonVolt,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                            )
                        }
                    }

                    if (runs.isNotEmpty()) {
                        // Route & Elevation Totals Strip
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = ElevatedCard,
                            border = BorderStroke(1.dp, SurfaceStroke),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(Icons.Rounded.Route, contentDescription = null, tint = NeonVolt, modifier = Modifier.size(16.dp))
                                    Text(
                                        text = "$routesWithGps GPS Routes",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = InkWhite
                                    )
                                }
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(Icons.Rounded.Terrain, contentDescription = null, tint = CyberMint, modifier = Modifier.size(16.dp))
                                    Text(
                                        text = "+${totalElevationGain.toInt()} m Total Climb",
                                        style = MaterialTheme.typography.labelMedium.copy(fontFamily = JetBrainsMonoFontFamily),
                                        color = CyberMint
                                    )
                                }
                            }
                        }

                        // CSV & PDF Export Bar
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = onExportCsvSave,
                                border = BorderStroke(1.dp, NeonVolt.copy(alpha = 0.5f)),
                                shape = RoundedCornerShape(12.dp),
                                contentPadding = PaddingValues(horizontal = 10.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("history_export_csv_button")
                            ) {
                                Icon(Icons.Rounded.Download, contentDescription = stringResource(R.string.cd_export_csv), tint = NeonVolt, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(5.dp))
                                Text("CSV", color = NeonVolt, style = MaterialTheme.typography.labelLarge)
                            }

                            OutlinedButton(
                                onClick = onExportPdfSave,
                                border = BorderStroke(1.dp, CyberMint.copy(alpha = 0.55f)),
                                shape = RoundedCornerShape(12.dp),
                                contentPadding = PaddingValues(horizontal = 10.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("history_export_pdf_button")
                            ) {
                                Icon(Icons.Rounded.PictureAsPdf, contentDescription = "Export PDF Report", tint = CyberMint, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(5.dp))
                                Text("PDF", color = CyberMint, style = MaterialTheme.typography.labelLarge)
                            }

                            OutlinedButton(
                                onClick = onExportPdfShare,
                                border = BorderStroke(1.dp, SurfaceStroke),
                                shape = RoundedCornerShape(12.dp),
                                contentPadding = PaddingValues(horizontal = 10.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("history_share_pdf_button")
                            ) {
                                Icon(Icons.Rounded.Share, contentDescription = "Share PDF Report", tint = InkWhite, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(5.dp))
                                Text("SHARE", color = InkWhite, style = MaterialTheme.typography.labelLarge)
                            }
                        }
                    }
                }
            }

            if (runs.isEmpty()) {
                item {
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 28.dp),
                        shape = RoundedCornerShape(24.dp),
                        color = ElevatedCard,
                        border = BorderStroke(1.dp, SurfaceStroke)
                    ) {
                        Column(
                            modifier = Modifier.padding(28.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(72.dp)
                                    .clip(CircleShape)
                                    .background(NeonVoltContainer),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Route,
                                    contentDescription = null,
                                    tint = NeonVolt,
                                    modifier = Modifier.size(36.dp)
                                )
                            }
                            Text(
                                text = "No Runs Recorded Yet",
                                style = MaterialTheme.typography.titleLarge,
                                color = InkWhite
                            )
                            Text(
                                text = "Hit the Track tab to start your first GPS run. Every route, elevation profile, pace split, and calorie count is saved privately on your device.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = InkSecondary,
                                textAlign = TextAlign.Center
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Button(
                                onClick = onStartFirstRun,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = NeonVolt,
                                    contentColor = OnNeonDark
                                ),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .height(50.dp)
                                    .testTag("empty_history_start_run")
                            ) {
                                Icon(Icons.Rounded.DirectionsRun, contentDescription = null)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("START FIRST RUN", style = MaterialTheme.typography.labelLarge)
                            }
                        }
                    }
                }
            } else {
                items(runs, key = { it.id }) { run ->
                    RunHistoryCard(
                        run = run,
                        onClick = { onRunClick(run.id) }
                    )
                }
            }
        }
    }
}

@Composable
private fun RunHistoryCard(
    run: RunSession,
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .clickable(onClick = onClick)
            .testTag("run_history_item_${run.id}"),
        shape = RoundedCornerShape(20.dp),
        color = ElevatedCard,
        border = BorderStroke(1.dp, SurfaceStroke)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            RouteMiniCanvas(
                points = run.routePoints,
                modifier = Modifier.size(78.dp)
            )

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = RunMetricsCalculator.formatDateTime(run.startTimeMillis),
                    style = MaterialTheme.typography.labelMedium,
                    color = InkSecondary
                )

                Row(verticalAlignment = Alignment.Bottom) {
                    Text(
                        text = RunMetricsCalculator.formatDistanceKm(run.distanceMeters),
                        style = MaterialTheme.typography.headlineMedium.copy(
                            fontFamily = JetBrainsMonoFontFamily,
                            fontWeight = FontWeight.Bold
                        ),
                        color = NeonVolt
                    )
                    Spacer(modifier = Modifier.width(5.dp))
                    Text(
                        text = "KM",
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontFamily = ChakraPetchFontFamily
                        ),
                        color = InkSecondary,
                        modifier = Modifier.padding(bottom = 3.dp)
                    )
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    SmallIconMetric(
                        icon = Icons.Rounded.Timer,
                        text = RunMetricsCalculator.formatDuration(run.durationMillis),
                        tint = InkWhite
                    )
                    SmallIconMetric(
                        icon = Icons.Rounded.Speed,
                        text = "${RunMetricsCalculator.formatPace(run.avgPaceSecPerKm)}/km",
                        tint = CyberMint
                    )
                    SmallIconMetric(
                        icon = Icons.Rounded.Terrain,
                        text = "+${run.elevationGainMeters.toInt()}m",
                        tint = CyberMint
                    )
                    SmallIconMetric(
                        icon = Icons.Rounded.LocalFireDepartment,
                        text = "${RunMetricsCalculator.formatCalories(run.caloriesBurned)}",
                        tint = AmberFlame
                    )
                }
            }

            Icon(
                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                contentDescription = "View run details",
                tint = InkMuted
            )
        }
    }
}

@Composable
private fun SmallIconMetric(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    text: String,
    tint: androidx.compose.ui.graphics.Color
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(13.dp)
        )
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall.copy(
                fontFamily = JetBrainsMonoFontFamily
            ),
            color = InkSecondary
        )
    }
}
