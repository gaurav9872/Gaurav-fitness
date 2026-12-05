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
import androidx.compose.foundation.layout.ColumnScope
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
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.ChartBarPoint
import com.example.model.RoutePoint
import com.example.model.RunMetricsCalculator
import com.example.ui.theme.CyberMint
import com.example.ui.theme.ElevatedCard
import com.example.ui.theme.ElevatedCardHigh
import com.example.ui.theme.InkMuted
import com.example.ui.theme.InkSecondary
import com.example.ui.theme.InkWhite
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.NeonLime
import com.example.ui.theme.NeonVolt
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.SurfaceStroke
import java.util.Locale
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.sin

@Composable
fun NeonCard(
    modifier: Modifier = Modifier,
    accentBorder: Boolean = false,
    containerColor: Color = ElevatedCard,
    contentPadding: Dp = 18.dp,
    content: @Composable ColumnScope.() -> Unit
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(22.dp),
        color = containerColor,
        border = BorderStroke(
            width = 1.dp,
            color = if (accentBorder) NeonVolt.copy(alpha = 0.35f) else SurfaceStroke
        )
    ) {
        Column(
            modifier = Modifier.padding(contentPadding),
            content = content
        )
    }
}

@Composable
fun MetricBadgeTile(
    label: String,
    value: String,
    unit: String,
    icon: ImageVector,
    accentColor: Color = NeonVolt,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        color = ElevatedCardHigh,
        border = BorderStroke(1.dp, SurfaceStroke)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = accentColor,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = label.uppercase(Locale.US),
                    style = MaterialTheme.typography.labelSmall,
                    color = InkMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Row(
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = value,
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontFamily = JetBrainsMonoFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 20.sp
                    ),
                    color = InkWhite,
                    maxLines = 1
                )
                if (unit.isNotEmpty()) {
                    Text(
                        text = unit,
                        style = MaterialTheme.typography.bodySmall,
                        color = InkSecondary,
                        modifier = Modifier.padding(bottom = 2.dp),
                        maxLines = 1
                    )
                }
            }
        }
    }
}

@Composable
fun DailyGoalRing(
    currentKm: Double,
    goalKm: Double,
    modifier: Modifier = Modifier
) {
    val rawProgress = (currentKm / goalKm.coerceAtLeast(0.5)).toFloat().coerceIn(0f, 1f)
    val animatedProgress by animateFloatAsState(
        targetValue = rawProgress,
        animationSpec = tween(durationMillis = 850, easing = FastOutSlowInEasing),
        label = "goal_progress"
    )
    val percent = ((currentKm / goalKm.coerceAtLeast(0.5)) * 100.0).toInt().coerceAtLeast(0)

    Box(
        modifier = modifier.size(144.dp),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val strokeWidth = 12.dp.toPx()
            val inset = strokeWidth / 2f + 4.dp.toPx()
            val arcSize = Size(size.width - inset * 2, size.height - inset * 2)
            val topLeft = Offset(inset, inset)

            // Track ring
            drawArc(
                color = SurfaceStroke,
                startAngle = -90f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
            )

            if (animatedProgress > 0.005f) {
                val sweep = 360f * animatedProgress
                // Soft outer neon glow
                drawArc(
                    color = NeonVolt.copy(alpha = 0.22f),
                    startAngle = -90f,
                    sweepAngle = sweep,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = strokeWidth + 6.dp.toPx(), cap = StrokeCap.Round)
                )
                // Vivid progress arc
                drawArc(
                    brush = Brush.sweepGradient(
                        colors = listOf(CyberMint, NeonVolt, NeonLime, NeonVolt)
                    ),
                    startAngle = -90f,
                    sweepAngle = sweep,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                )

                // Bright tip dot
                val endRad = (-90f + sweep) * (PI / 180.0)
                val radius = arcSize.width / 2f
                val cx = size.width / 2f + (radius * cos(endRad)).toFloat()
                val cy = size.height / 2f + (radius * sin(endRad)).toFloat()
                drawCircle(
                    color = InkWhite,
                    radius = strokeWidth * 0.34f,
                    center = Offset(cx, cy)
                )
            }
        }

        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = String.format(Locale.US, "%.2f", currentKm),
                style = MaterialTheme.typography.headlineMedium.copy(
                    fontFamily = JetBrainsMonoFontFamily,
                    fontWeight = FontWeight.Bold
                ),
                color = InkWhite
            )
            Text(
                text = "/ ${String.format(Locale.US, "%.1f", goalKm)} km",
                style = MaterialTheme.typography.bodySmall,
                color = InkSecondary
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = "$percent%",
                style = MaterialTheme.typography.labelMedium.copy(
                    fontFamily = JetBrainsMonoFontFamily,
                    fontWeight = FontWeight.Bold
                ),
                color = NeonVolt
            )
        }
    }
}

@Composable
fun DistanceProgressChart(
    bars: List<ChartBarPoint>,
    selectedIndex: Int,
    onSelectIndex: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    if (bars.isEmpty()) return

    val maxKm = max(1.0, bars.maxOfOrNull { it.distanceKm } ?: 1.0)
    val safeIndex = selectedIndex.coerceIn(0, bars.lastIndex)
    val selected = bars[safeIndex]

    Column(modifier = modifier.fillMaxWidth()) {
        // Selected point readout pill
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(ObsidianVoid)
                .border(1.dp, SurfaceStroke, RoundedCornerShape(12.dp))
                .padding(horizontal = 12.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = selected.fullLabel,
                    style = MaterialTheme.typography.labelMedium,
                    color = InkSecondary
                )
                Text(
                    text = "${selected.runCount} run${if (selected.runCount == 1) "" else "s"} • ${RunMetricsCalculator.formatDuration(selected.durationMillis)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = InkMuted
                )
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = "${String.format(Locale.US, "%.2f", selected.distanceKm)} km",
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontFamily = JetBrainsMonoFontFamily,
                            fontWeight = FontWeight.Bold
                        ),
                        color = NeonVolt
                    )
                    Text(
                        text = "${RunMetricsCalculator.formatCalories(selected.calories)} kcal",
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontFamily = JetBrainsMonoFontFamily
                        ),
                        color = InkSecondary
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Interactive Bar Chart
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(148.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.Bottom
        ) {
            bars.forEachIndexed { idx, point ->
                val fraction = (point.distanceKm / maxKm).toFloat().coerceIn(0f, 1f)
                val animatedFraction by animateFloatAsState(
                    targetValue = if (point.distanceKm > 0.0) fraction.coerceAtLeast(0.08f) else 0.04f,
                    animationSpec = tween(durationMillis = 550, easing = FastOutSlowInEasing),
                    label = "bar_$idx"
                )
                val isSelected = idx == safeIndex

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { onSelectIndex(idx) }
                        .padding(vertical = 4.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Bottom
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(112.dp),
                        contentAlignment = Alignment.BottomCenter
                    ) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val barWidth = (size.width * 0.56f).coerceIn(10.dp.toPx(), 28.dp.toPx())
                            val barHeight = size.height * animatedFraction
                            val x = (size.width - barWidth) / 2f
                            val y = size.height - barHeight

                            // Subtle track pillar
                            drawRoundRect(
                                color = SurfaceStroke.copy(alpha = 0.45f),
                                topLeft = Offset(x, 0f),
                                size = Size(barWidth, size.height),
                                cornerRadius = CornerRadius(8.dp.toPx(), 8.dp.toPx())
                            )

                            val barBrush = when {
                                point.distanceKm <= 0.0 -> Brush.verticalGradient(
                                    listOf(SurfaceStroke, SurfaceStroke)
                                )
                                isSelected -> Brush.verticalGradient(
                                    listOf(NeonLime, NeonVolt, CyberMint)
                                )
                                else -> Brush.verticalGradient(
                                    listOf(NeonVolt.copy(alpha = 0.72f), NeonVolt.copy(alpha = 0.28f))
                                )
                            }

                            drawRoundRect(
                                brush = barBrush,
                                topLeft = Offset(x, y),
                                size = Size(barWidth, barHeight),
                                cornerRadius = CornerRadius(8.dp.toPx(), 8.dp.toPx())
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(6.dp))

                    Text(
                        text = point.label,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                        ),
                        color = if (isSelected) NeonVolt else InkMuted,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

@Composable
fun RouteMiniCanvas(
    points: List<RoutePoint>,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(ObsidianVoid)
            .border(1.dp, SurfaceStroke, RoundedCornerShape(14.dp)),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            // Subtle tactical radar grid
            val gridStep = size.minDimension / 4f
            if (gridStep > 4f) {
                var x = gridStep
                while (x < size.width) {
                    drawLine(
                        color = SurfaceStroke.copy(alpha = 0.35f),
                        start = Offset(x, 0f),
                        end = Offset(x, size.height),
                        strokeWidth = 1f
                    )
                    x += gridStep
                }
                var y = gridStep
                while (y < size.height) {
                    drawLine(
                        color = SurfaceStroke.copy(alpha = 0.35f),
                        start = Offset(0f, y),
                        end = Offset(size.width, y),
                        strokeWidth = 1f
                    )
                    y += gridStep
                }
            }

            if (points.size >= 2) {
                val minLat = points.minOf { it.latitude }
                val maxLat = points.maxOf { it.latitude }
                val minLng = points.minOf { it.longitude }
                val maxLng = points.maxOf { it.longitude }

                val latSpan = (maxLat - minLat).coerceAtLeast(0.0001)
                val lngSpan = (maxLng - minLng).coerceAtLeast(0.0001)
                val pad = 10.dp.toPx()
                val drawW = (size.width - pad * 2).coerceAtLeast(1f)
                val drawH = (size.height - pad * 2).coerceAtLeast(1f)

                val scale = minOf(drawW / lngSpan.toFloat(), drawH / latSpan.toFloat())
                val offsetX = pad + (drawW - (lngSpan.toFloat() * scale)) / 2f
                val offsetY = pad + (drawH - (latSpan.toFloat() * scale)) / 2f

                fun toOffset(p: RoutePoint): Offset {
                    val px = offsetX + ((p.longitude - minLng).toFloat() * scale)
                    val py = offsetY + ((maxLat - p.latitude).toFloat() * scale)
                    return Offset(px, py)
                }

                val path = Path()
                val first = toOffset(points.first())
                path.moveTo(first.x, first.y)
                for (i in 1 until points.size) {
                    val pt = toOffset(points[i])
                    path.lineTo(pt.x, pt.y)
                }

                // Soft neon glow stroke
                drawPath(
                    path = path,
                    color = NeonVolt.copy(alpha = 0.28f),
                    style = Stroke(width = 7.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
                )
                // Crisp primary route line
                drawPath(
                    path = path,
                    color = NeonVolt,
                    style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
                )

                val last = toOffset(points.last())
                drawCircle(color = CyberMint, radius = 3.5.dp.toPx(), center = first)
                drawCircle(color = InkWhite, radius = 4.dp.toPx(), center = last)
            } else {
                // Single point or indoor/short run marker
                drawCircle(
                    color = NeonVolt.copy(alpha = 0.2f),
                    radius = 12.dp.toPx(),
                    center = center
                )
                drawCircle(
                    color = NeonVolt,
                    radius = 4.dp.toPx(),
                    center = center
                )
            }
        }
    }
}

@Composable
fun StatusPill(
    text: String,
    dotColor: Color,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(50))
            .background(ObsidianVoid.copy(alpha = 0.86f))
            .border(1.dp, dotColor.copy(alpha = 0.45f), RoundedCornerShape(50))
            .padding(horizontal = 12.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(7.dp)
    ) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(dotColor)
        )
        Text(
            text = text,
            style = MaterialTheme.typography.labelMedium,
            color = InkWhite,
            maxLines = 1
        )
    }
}
