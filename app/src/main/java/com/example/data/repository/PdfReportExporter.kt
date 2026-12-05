package com.example.data.repository

import android.content.Context
import android.content.Intent
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.net.Uri
import androidx.core.content.FileProvider
import com.example.model.PersonalRecords
import com.example.model.RecoveryRecommendation
import com.example.model.RoutePoint
import com.example.model.RunMetricsCalculator
import com.example.model.RunSession
import com.example.model.UserProfile
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.OutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object PdfReportExporter {

    private const val PAGE_WIDTH = 595 // A4 width in pt
    private const val PAGE_HEIGHT = 842 // A4 height in pt
    private const val MARGIN = 36f

    private val bgDark = Color.parseColor("#0A0D0C")
    private val cardLight = Color.parseColor("#F4F7F5")
    private val borderLight = Color.parseColor("#D8E2DC")
    private val neonGreen = Color.parseColor("#39FF14")
    private val darkGreen = Color.parseColor("#136B07")
    private val inkDark = Color.parseColor("#111714")
    private val inkMuted = Color.parseColor("#54645C")

    suspend fun writeFullReportToUri(
        context: Context,
        uri: Uri,
        profile: UserProfile,
        runs: List<RunSession>,
        records: PersonalRecords,
        recovery: RecoveryRecommendation
    ): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            context.contentResolver.openOutputStream(uri)?.use { out ->
                renderFullReportPdf(out, profile, runs, records, recovery)
            } ?: error("Unable to open PDF destination")
        }
    }

    suspend fun createFullReportShareIntent(
        context: Context,
        profile: UserProfile,
        runs: List<RunSession>,
        records: PersonalRecords,
        recovery: RecoveryRecommendation
    ): Result<Intent> = withContext(Dispatchers.IO) {
        runCatching {
            val exportDir = File(context.cacheDir, "exports").apply { mkdirs() }
            val stamp = SimpleDateFormat("yyyyMMdd_HHmm", Locale.US).format(Date())
            val file = File(exportDir, "GA_Runner_Report_$stamp.pdf")
            file.outputStream().use { out ->
                renderFullReportPdf(out, profile, runs, records, recovery)
            }
            val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
            Intent(Intent.ACTION_SEND).apply {
                type = "application/pdf"
                putExtra(Intent.EXTRA_SUBJECT, "GA RUNNER - Detailed Training Report PDF")
                putExtra(Intent.EXTRA_STREAM, uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
        }
    }

    suspend fun writeSingleRunPdfToUri(
        context: Context,
        uri: Uri,
        profile: UserProfile,
        run: RunSession
    ): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            context.contentResolver.openOutputStream(uri)?.use { out ->
                renderSingleRunPdf(out, profile, run)
            } ?: error("Unable to open PDF destination")
        }
    }

    suspend fun createSingleRunShareIntent(
        context: Context,
        profile: UserProfile,
        run: RunSession
    ): Result<Intent> = withContext(Dispatchers.IO) {
        runCatching {
            val exportDir = File(context.cacheDir, "exports").apply { mkdirs() }
            val stamp = SimpleDateFormat("yyyyMMdd_HHmm", Locale.US).format(Date(run.startTimeMillis))
            val file = File(exportDir, "GA_Runner_Workout_$stamp.pdf")
            file.outputStream().use { out ->
                renderSingleRunPdf(out, profile, run)
            }
            val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
            Intent(Intent.ACTION_SEND).apply {
                type = "application/pdf"
                putExtra(Intent.EXTRA_SUBJECT, "GA RUNNER - Workout Report (${RunMetricsCalculator.formatDistanceKm(run.distanceMeters)} km)")
                putExtra(Intent.EXTRA_STREAM, uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
        }
    }

    private fun renderFullReportPdf(
        output: OutputStream,
        profile: UserProfile,
        runs: List<RunSession>,
        records: PersonalRecords,
        recovery: RecoveryRecommendation
    ) {
        val doc = PdfDocument()
        val pageInfo = PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, 1).create()
        val page = doc.startPage(pageInfo)
        val canvas = page.canvas

        var y = drawBrandHeader(
            canvas = canvas,
            title = "GA RUNNER • TRAINING REPORT",
            subtitle = "${profile.runnerName}  •  Generated ${RunMetricsCalculator.formatDateTime(System.currentTimeMillis())}"
        )

        // Section 1: Athlete & Lifetime Summary
        y = drawSectionTitle(canvas, "ATHLETE & LIFETIME SUMMARY", y + 18f)
        val summaryItems = listOf(
            "Lifetime Distance" to String.format(Locale.US, "%.2f km", records.totalLifetimeKm),
            "Total Workouts" to "${records.totalLifetimeRuns} runs",
            "Total Elev. Gain" to RunMetricsCalculator.formatElevation(records.totalElevationGainMeters),
            "Current Streak" to "${records.currentStreakDays} days",
            "Body Metrics" to "${String.format(Locale.US, "%.1f", profile.weightKg)} kg • ${profile.heightCm.toInt()} cm (BMI ${String.format(Locale.US, "%.1f", profile.bmi)})",
            "Recovery Status" to "${recovery.level.label} (${recovery.readinessScore}/100)"
        )
        y = drawTwoColMetricsGrid(canvas, summaryItems, y + 8f)

        // Section 2: Personal Best Records (1K, 2K, 5K, 10K)
        y = drawSectionTitle(canvas, "PERSONAL BEST RECORDS (1KM / 2KM / 5KM / 10KM)", y + 18f)
        val pbItems = records.distancePbs.map { pb ->
            val valStr = if (pb.bestDurationMillis != null && pb.paceSecPerKm != null) {
                "${RunMetricsCalculator.formatDuration(pb.bestDurationMillis)} (${RunMetricsCalculator.formatPace(pb.paceSecPerKm)} /km)"
            } else {
                "Not set yet"
            }
            "${pb.distanceLabel} Best" to valStr
        }
        y = drawTwoColMetricsGrid(canvas, pbItems, y + 8f)

        // Section 3: Recent Workout History Table
        y = drawSectionTitle(canvas, "RECENT RUNNING HISTORY (${runs.size} TOTAL)", y + 18f)
        y += 8f

        val colHeaders = listOf("Date", "Dist (km)", "Time", "Avg Pace", "Elev +", "Calories")
        val colX = floatArrayOf(MARGIN, 155f, 235f, 320f, 405f, 480f)
        drawTableHeader(canvas, colHeaders, colX, y)
        y += 22f

        val rowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = inkDark
            textSize = 9.5f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
        }
        val dividerPaint = Paint().apply {
            color = borderLight
            strokeWidth = 0.8f
        }

        val maxRows = ((PAGE_HEIGHT - MARGIN - 28f - y) / 20f).toInt().coerceAtLeast(1)
        runs.take(maxRows).forEach { run ->
            canvas.drawText(RunMetricsCalculator.formatDateShort(run.startTimeMillis), colX[0], y, rowPaint)
            canvas.drawText(RunMetricsCalculator.formatDistanceKm(run.distanceMeters), colX[1], y, rowPaint)
            canvas.drawText(RunMetricsCalculator.formatDuration(run.durationMillis), colX[2], y, rowPaint)
            canvas.drawText("${RunMetricsCalculator.formatPace(run.avgPaceSecPerKm)}/km", colX[3], y, rowPaint)
            canvas.drawText(RunMetricsCalculator.formatElevation(run.elevationGainMeters), colX[4], y, rowPaint)
            canvas.drawText("${RunMetricsCalculator.formatCalories(run.caloriesBurned)} kcal", colX[5], y, rowPaint)
            canvas.drawLine(MARGIN, y + 6f, PAGE_WIDTH - MARGIN, y + 6f, dividerPaint)
            y += 20f
        }

        drawFooter(canvas, "GA RUNNER – Gaurav Agnihotri • 100% Private Local Data")
        doc.finishPage(page)
        doc.writeTo(output)
        doc.close()
    }

    private fun renderSingleRunPdf(
        output: OutputStream,
        profile: UserProfile,
        run: RunSession
    ) {
        val doc = PdfDocument()
        val pageInfo = PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, 1).create()
        val page = doc.startPage(pageInfo)
        val canvas = page.canvas

        var y = drawBrandHeader(
            canvas = canvas,
            title = "GA RUNNER • WORKOUT REPORT",
            subtitle = "${profile.runnerName}  •  ${RunMetricsCalculator.formatDateTime(run.startTimeMillis)}"
        )

        // Route Map Vector Graphic Box
        y += 14f
        val mapBox = RectF(MARGIN, y, PAGE_WIDTH - MARGIN, y + 175f)
        drawRouteBox(canvas, mapBox, run.routePoints)
        y = mapBox.bottom

        // Core Telemetry Grid
        y = drawSectionTitle(canvas, "WORKOUT TELEMETRY", y + 18f)
        val metrics = listOf(
            "Total Distance" to "${RunMetricsCalculator.formatDistanceKm(run.distanceMeters)} km",
            "Duration" to RunMetricsCalculator.formatFullClock(run.durationMillis),
            "Average Pace" to "${RunMetricsCalculator.formatPace(run.avgPaceSecPerKm)} /km",
            "Avg / Max Speed" to "${RunMetricsCalculator.formatSpeedKmh(run.avgSpeedKmh)} / ${RunMetricsCalculator.formatSpeedKmh(run.maxSpeedKmh)} km/h",
            "Elevation Gain / Loss" to "+${run.elevationGainMeters.toInt()} m / -${run.elevationLossMeters.toInt()} m",
            "Calories Burned" to "${RunMetricsCalculator.formatCalories(run.caloriesBurned)} kcal"
        )
        y = drawTwoColMetricsGrid(canvas, metrics, y + 8f)

        // KM Splits Table
        if (run.splits.isNotEmpty()) {
            y = drawSectionTitle(canvas, "KILOMETER SPLITS", y + 18f)
            y += 8f
            val headers = listOf("Split", "Split Time", "Cumulative", "Pace (/km)")
            val cols = floatArrayOf(MARGIN, 140f, 280f, 430f)
            drawTableHeader(canvas, headers, cols, y)
            y += 22f

            val rowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = inkDark
                textSize = 10f
            }
            val dividerPaint = Paint().apply {
                color = borderLight
                strokeWidth = 0.8f
            }

            run.splits.take(12).forEach { split ->
                if (y < PAGE_HEIGHT - 110f) {
                    canvas.drawText("KM ${split.kmIndex}", cols[0], y, rowPaint)
                    canvas.drawText(RunMetricsCalculator.formatDuration(split.splitDurationMillis), cols[1], y, rowPaint)
                    canvas.drawText(RunMetricsCalculator.formatFullClock(split.cumulativeDurationMillis), cols[2], y, rowPaint)
                    canvas.drawText("${RunMetricsCalculator.formatPace(split.paceSecondsPerKm)} /km", cols[3], y, rowPaint)
                    canvas.drawLine(MARGIN, y + 6f, PAGE_WIDTH - MARGIN, y + 6f, dividerPaint)
                    y += 20f
                }
            }
        }

        if (run.notes.isNotBlank() && y < PAGE_HEIGHT - 80f) {
            y = drawSectionTitle(canvas, "WORKOUT NOTES", y + 14f)
            val notePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = inkMuted
                textSize = 10.5f
            }
            canvas.drawText(run.notes.take(110), MARGIN, y + 16f, notePaint)
        }

        drawFooter(canvas, "GA RUNNER – Gaurav Agnihotri • Generated Offline on Device")
        doc.finishPage(page)
        doc.writeTo(output)
        doc.close()
    }

    private fun drawBrandHeader(canvas: Canvas, title: String, subtitle: String): Float {
        val headerHeight = 88f
        val bgPaint = Paint().apply { color = bgDark }
        canvas.drawRect(0f, 0f, PAGE_WIDTH.toFloat(), headerHeight, bgPaint)

        val accentPaint = Paint().apply { color = neonGreen }
        canvas.drawRect(0f, headerHeight - 4f, PAGE_WIDTH.toFloat(), headerHeight, accentPaint)

        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 20f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val subPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = neonGreen
            textSize = 11f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
        }
        canvas.drawText(title, MARGIN, 40f, titlePaint)
        canvas.drawText(subtitle, MARGIN, 62f, subPaint)
        return headerHeight
    }

    private fun drawSectionTitle(canvas: Canvas, text: String, topY: Float): Float {
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = darkGreen
            textSize = 11f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            letterSpacing = 0.08f
        }
        canvas.drawText(text, MARGIN, topY + 12f, paint)
        return topY + 16f
    }

    private fun drawTwoColMetricsGrid(
        canvas: Canvas,
        items: List<Pair<String, String>>,
        startY: Float
    ): Float {
        val cardPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = cardLight }
        val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = borderLight
            style = Paint.Style.STROKE
            strokeWidth = 1f
        }
        val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = inkMuted
            textSize = 9f
        }
        val valuePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = inkDark
            textSize = 12.5f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }

        val colGap = 12f
        val colWidth = (PAGE_WIDTH - MARGIN * 2 - colGap) / 2f
        val cardHeight = 44f
        var y = startY

        items.chunked(2).forEach { pair ->
            pair.forEachIndexed { idx, (label, value) ->
                val left = MARGIN + idx * (colWidth + colGap)
                val rect = RectF(left, y, left + colWidth, y + cardHeight)
                canvas.drawRoundRect(rect, 8f, 8f, cardPaint)
                canvas.drawRoundRect(rect, 8f, 8f, strokePaint)
                canvas.drawText(label, left + 12f, y + 16f, labelPaint)
                canvas.drawText(value, left + 12f, y + 34f, valuePaint)
            }
            y += cardHeight + 8f
        }
        return y
    }

    private fun drawTableHeader(canvas: Canvas, headers: List<String>, colX: FloatArray, y: Float) {
        val bgPaint = Paint().apply { color = bgDark }
        canvas.drawRect(MARGIN - 4f, y - 14f, PAGE_WIDTH - MARGIN + 4f, y + 6f, bgPaint)
        val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = neonGreen
            textSize = 9.5f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        headers.forEachIndexed { i, title ->
            canvas.drawText(title, colX[i], y, textPaint)
        }
    }

    private fun drawRouteBox(canvas: Canvas, box: RectF, points: List<RoutePoint>) {
        val bg = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = bgDark }
        canvas.drawRoundRect(box, 12f, 12f, bg)

        val gridPaint = Paint().apply {
            color = Color.parseColor("#1D2923")
            strokeWidth = 0.8f
        }
        val stepX = box.width() / 6f
        val stepY = box.height() / 4f
        for (i in 1..5) {
            canvas.drawLine(box.left + stepX * i, box.top, box.left + stepX * i, box.bottom, gridPaint)
        }
        for (j in 1..3) {
            canvas.drawLine(box.left, box.top + stepY * j, box.right, box.top + stepY * j, gridPaint)
        }

        if (points.size >= 2) {
            val minLat = points.minOf { it.latitude }
            val maxLat = points.maxOf { it.latitude }
            val minLng = points.minOf { it.longitude }
            val maxLng = points.maxOf { it.longitude }
            val latSpan = (maxLat - minLat).coerceAtLeast(0.0001)
            val lngSpan = (maxLng - minLng).coerceAtLeast(0.0001)
            val pad = 22f
            val drawW = box.width() - pad * 2
            val drawH = box.height() - pad * 2
            val scale = minOf(drawW / lngSpan.toFloat(), drawH / latSpan.toFloat())
            val offX = box.left + pad + (drawW - lngSpan.toFloat() * scale) / 2f
            val offY = box.top + pad + (drawH - latSpan.toFloat() * scale) / 2f

            val path = Path()
            points.forEachIndexed { index, p ->
                val px = offX + ((p.longitude - minLng).toFloat() * scale)
                val py = offY + ((maxLat - p.latitude).toFloat() * scale)
                if (index == 0) path.moveTo(px, py) else path.lineTo(px, py)
            }

            val glowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.argb(80, 57, 255, 20)
                style = Paint.Style.STROKE
                strokeWidth = 7f
                strokeCap = Paint.Cap.ROUND
                strokeJoin = Paint.Join.ROUND
            }
            val linePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = neonGreen
                style = Paint.Style.STROKE
                strokeWidth = 2.8f
                strokeCap = Paint.Cap.ROUND
                strokeJoin = Paint.Join.ROUND
            }
            canvas.drawPath(path, glowPaint)
            canvas.drawPath(path, linePaint)
        } else {
            val label = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#8FA398")
                textSize = 11f
                textAlign = Paint.Align.CENTER
            }
            canvas.drawText("GPS Route Map (${points.size} points)", box.centerX(), box.centerY() + 4f, label)
        }
    }

    private fun drawFooter(canvas: Canvas, text: String) {
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = inkMuted
            textSize = 9f
        }
        canvas.drawText(text, MARGIN, PAGE_HEIGHT - 20f, paint)
    }
}
