package com.example.data

import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import androidx.core.content.FileProvider
import com.example.model.VisitorAnalyticsAggregator
import com.example.model.VisitorDashboardSnapshot
import java.io.File
import java.io.FileOutputStream

object VisitorReportExporter {
    private const val SHARE_DIR_NAME = "shared_analytics"

    private fun shareDir(context: Context): File =
        File(context.cacheDir, SHARE_DIR_NAME).apply { mkdirs() }

    private fun escapeCsv(value: String): String {
        val clean = value.replace("\"", "\"\"")
        return "\"$clean\""
    }

    fun buildCsvContent(
        snapshot: VisitorDashboardSnapshot,
        isArabic: Boolean,
        use24Hour: Boolean
    ): String = buildString {
        // UTF-8 BOM so Microsoft Excel opens Arabic cleanly
        append('\uFEFF')
        val updatedText = TimeDateFormatter.formatEpochDateTime(
            epochMs = snapshot.lastUpdatedAtMs,
            use24Hour = use24Hour,
            isArabic = isArabic,
            includeSeconds = false
        )
        val peakText = TimeDateFormatter.formatEpochDateTime(
            epochMs = snapshot.peakConcurrentAtMs,
            use24Hour = use24Hour,
            isArabic = isArabic,
            includeSeconds = false
        )
        appendLine(if (isArabic) "تقرير إحصائيات الزوار - نور الهجرين" else "Noor Al-Hijrain Visitor Analytics Report")
        appendLine("${escapeCsv(if (isArabic) "آخر تحديث" else "Last Updated")},${escapeCsv(updatedText)}")
        appendLine("${escapeCsv(if (isArabic) "الفترة الزمنية" else "Period")},${escapeCsv(if (isArabic) snapshot.period.labelAr else snapshot.period.labelEn)}")
        appendLine("${escapeCsv(if (isArabic) "نطاق التاريخ" else "Date Range")},${escapeCsv("${snapshot.customStartDateKey} -> ${snapshot.customEndDateKey}")}")
        appendLine()

        appendLine("${escapeCsv(if (isArabic) "المؤشر" else "Metric")},${escapeCsv(if (isArabic) "القيمة" else "Value")}")
        appendLine("${escapeCsv(if (isArabic) "المتصلون الآن" else "Live Online")},${snapshot.liveOnlineCount}")
        appendLine("${escapeCsv(if (isArabic) "إجمالي الزوار الفريدين" else "Total Unique Visitors")},${snapshot.totalUniqueVisitors}")
        appendLine("${escapeCsv(if (isArabic) "زوار اليوم" else "Today Visitors")},${snapshot.todayUniqueVisitors}")
        appendLine("${escapeCsv(if (isArabic) "زوار أمس" else "Yesterday Visitors")},${snapshot.yesterdayUniqueVisitors}")
        appendLine("${escapeCsv(if (isArabic) "زوار الأسبوع" else "This Week")},${snapshot.weekUniqueVisitors}")
        appendLine("${escapeCsv(if (isArabic) "زوار الشهر" else "This Month")},${snapshot.monthUniqueVisitors}")
        appendLine("${escapeCsv(if (isArabic) "زوار السنة" else "This Year")},${snapshot.yearUniqueVisitors}")
        appendLine("${escapeCsv(if (isArabic) "زوار جدد" else "New Visitors")},${snapshot.newVisitors}")
        appendLine("${escapeCsv(if (isArabic) "زوار عائدون" else "Returning Visitors")},${snapshot.returningVisitors}")
        appendLine("${escapeCsv(if (isArabic) "إجمالي الجلسات" else "Total Sessions")},${snapshot.totalSessions}")
        appendLine("${escapeCsv(if (isArabic) "متوسط مدة الجلسة (ثانية)" else "Avg Session Duration (sec)")},${snapshot.avgSessionDurationSec}")
        appendLine("${escapeCsv(if (isArabic) "أعلى عدد متصلين" else "Peak Concurrent")},${snapshot.peakConcurrent}")
        appendLine("${escapeCsv(if (isArabic) "وقت الذروة" else "Peak Time")},${escapeCsv(peakText)}")
        appendLine()

        appendLine("${escapeCsv(if (isArabic) "إحصائيات الاستخدام" else "Usage Metrics")},${escapeCsv(if (isArabic) "العدد" else "Count")}")
        appendLine("${escapeCsv(if (isArabic) "مرات فتح التطبيق" else "App Opens")},${snapshot.appOpensCount}")
        appendLine("${escapeCsv(if (isArabic) "قراءة القرآن" else "Quran Reads")},${snapshot.quranReadsCount}")
        appendLine("${escapeCsv(if (isArabic) "تشغيل التلاوات" else "Recitation Plays")},${snapshot.recitationPlaysCount}")
        appendLine("${escapeCsv(if (isArabic) "تشغيل الإذاعة" else "Radio Plays")},${snapshot.radioPlaysCount}")
        appendLine("${escapeCsv(if (isArabic) "تنزيل الملفات" else "File Downloads")},${snapshot.fileDownloadsCount}")
        appendLine()

        appendLine("${escapeCsv(if (isArabic) "التاريخ" else "Date")},${escapeCsv(if (isArabic) "زوار فريدون" else "Unique Visitors")},${escapeCsv(if (isArabic) "الجلسات" else "Sessions")}")
        snapshot.timeSeries.forEach { pt ->
            appendLine("${escapeCsv(pt.bucketKey)},${pt.uniqueVisitors},${pt.sessions}")
        }
        appendLine()

        appendLine("${escapeCsv(if (isArabic) "الدولة" else "Country")},${escapeCsv(if (isArabic) "العدد" else "Count")}")
        snapshot.countryDistribution.forEach { item ->
            appendLine("${escapeCsv(item.label)},${item.count}")
        }
        appendLine()

        appendLine("${escapeCsv(if (isArabic) "النظام" else "Platform")},${escapeCsv(if (isArabic) "العدد" else "Count")}")
        snapshot.platformDistribution.forEach { item ->
            appendLine("${escapeCsv(item.label)},${item.count}")
        }
        appendLine()

        appendLine("${escapeCsv(if (isArabic) "إصدار التطبيق" else "App Version")},${escapeCsv(if (isArabic) "العدد" else "Count")}")
        snapshot.appVersionDistribution.forEach { item ->
            appendLine("${escapeCsv(item.label)},${item.count}")
        }
    }

    fun generateCsvFile(
        context: Context,
        snapshot: VisitorDashboardSnapshot,
        isArabic: Boolean,
        use24Hour: Boolean
    ): File {
        val outFile = File(shareDir(context), "noor_visitors_${snapshot.customEndDateKey.ifBlank { "report" }}.csv")
        outFile.writeText(buildCsvContent(snapshot, isArabic, use24Hour), Charsets.UTF_8)
        return outFile
    }

    fun generatePdfFile(
        context: Context,
        snapshot: VisitorDashboardSnapshot,
        isArabic: Boolean,
        use24Hour: Boolean
    ): File {
        val pdf = PdfDocument()
        val width = 595
        val height = 842
        val pageInfo = PdfDocument.PageInfo.Builder(width, height, 1).create()
        val page = pdf.startPage(pageInfo)
        val canvas = page.canvas

        val emerald = Color.rgb(6, 78, 59)
        val emeraldLight = Color.rgb(236, 253, 245)
        val gold = Color.rgb(180, 140, 44)
        val darkText = Color.rgb(24, 34, 30)
        val mutedText = Color.rgb(95, 110, 104)

        val bgPaint = Paint().apply { color = Color.WHITE }
        canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), bgPaint)

        // Header banner
        val headerPaint = Paint().apply { color = emerald }
        canvas.drawRect(0f, 0f, width.toFloat(), 96f, headerPaint)
        val goldBar = Paint().apply { color = gold }
        canvas.drawRect(0f, 92f, width.toFloat(), 98f, goldBar)

        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 20f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = if (isArabic) Paint.Align.RIGHT else Paint.Align.LEFT
        }
        val subtitlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(220, 245, 232)
            textSize = 11f
            textAlign = if (isArabic) Paint.Align.RIGHT else Paint.Align.LEFT
        }
        val xHeader = if (isArabic) (width - 28f) else 28f
        canvas.drawText(
            if (isArabic) "نور الهجرين • تقرير إحصائيات الزوار" else "Noor Al-Hijrain • Visitor Analytics Report",
            xHeader, 44f, titlePaint
        )
        val updatedText = TimeDateFormatter.formatEpochDateTime(
            snapshot.lastUpdatedAtMs, use24Hour = use24Hour, isArabic = isArabic
        )
        canvas.drawText(
            if (isArabic) "الفترة: ${snapshot.period.labelAr} (${snapshot.customStartDateKey} - ${snapshot.customEndDateKey}) • $updatedText"
            else "Period: ${snapshot.period.labelEn} (${snapshot.customStartDateKey} - ${snapshot.customEndDateKey}) • $updatedText",
            xHeader, 70f, subtitlePaint
        )

        val sectionPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = emerald
            textSize = 13f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = if (isArabic) Paint.Align.RIGHT else Paint.Align.LEFT
        }
        val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = darkText
            textSize = 10.5f
            textAlign = if (isArabic) Paint.Align.RIGHT else Paint.Align.LEFT
        }
        val valPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = emerald
            textSize = 11f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = if (isArabic) Paint.Align.LEFT else Paint.Align.RIGHT
        }
        val cardPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = emeraldLight }
        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = gold
            style = Paint.Style.STROKE
            strokeWidth = 1f
        }

        var y = 126f
        canvas.drawText(if (isArabic) "ملخص مؤشرات الزوار" else "Visitor KPI Summary", xHeader, y, sectionPaint)
        y += 14f

        val kpis = listOf(
            (if (isArabic) "المتصلون الآن" else "Live Online") to snapshot.liveOnlineCount.toString(),
            (if (isArabic) "إجمالي الفريدين" else "Total Unique") to snapshot.totalUniqueVisitors.toString(),
            (if (isArabic) "اليوم" else "Today") to snapshot.todayUniqueVisitors.toString(),
            (if (isArabic) "أمس" else "Yesterday") to snapshot.yesterdayUniqueVisitors.toString(),
            (if (isArabic) "الأسبوع" else "This Week") to snapshot.weekUniqueVisitors.toString(),
            (if (isArabic) "الشهر" else "This Month") to snapshot.monthUniqueVisitors.toString(),
            (if (isArabic) "السنة" else "This Year") to snapshot.yearUniqueVisitors.toString(),
            (if (isArabic) "جدد / عائدون" else "New / Returning") to "${snapshot.newVisitors} / ${snapshot.returningVisitors}",
            (if (isArabic) "إجمالي الجلسات" else "Total Sessions") to snapshot.totalSessions.toString(),
            (if (isArabic) "متوسط الجلسة" else "Avg Session") to VisitorAnalyticsAggregator.formatDuration(snapshot.avgSessionDurationSec, isArabic),
            (if (isArabic) "أعلى ذروة متزامنة" else "Peak Concurrent") to snapshot.peakConcurrent.toString(),
            (if (isArabic) "مرات فتح التطبيق" else "App Opens") to snapshot.appOpensCount.toString()
        )

        val cellW = (width - 56f - 16f) / 3f
        kpis.chunked(3).forEachIndexed { rowIdx, row ->
            val top = y + rowIdx * 46f
            row.forEachIndexed { colIdx, (k, v) ->
                val left = 28f + colIdx * (cellW + 8f)
                canvas.drawRoundRect(left, top, left + cellW, top + 38f, 8f, 8f, cardPaint)
                canvas.drawRoundRect(left, top, left + cellW, top + 38f, 8f, 8f, borderPaint)
                val centerX = left + cellW / 2f
                val kP = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = mutedText; textSize = 9f; textAlign = Paint.Align.CENTER
                }
                val vP = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = emerald; textSize = 13f; typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD); textAlign = Paint.Align.CENTER
                }
                canvas.drawText(k, centerX, top + 14f, kP)
                canvas.drawText(v, centerX, top + 31f, vP)
            }
        }
        y += 4 * 46f + 16f

        canvas.drawText(if (isArabic) "إحصائيات الاستخدام" else "Usage Breakdown", xHeader, y, sectionPaint)
        y += 18f
        val usageRows = listOf(
            (if (isArabic) "قراءة القرآن الكريم" else "Quran Reads") to snapshot.quranReadsCount.toString(),
            (if (isArabic) "تشغيل التلاوات" else "Recitation Plays") to snapshot.recitationPlaysCount.toString(),
            (if (isArabic) "تشغيل الإذاعة" else "Radio Plays") to snapshot.radioPlaysCount.toString(),
            (if (isArabic) "تنزيلات الملفات" else "File Downloads") to snapshot.fileDownloadsCount.toString()
        )
        usageRows.forEach { (k, v) ->
            val xL = if (isArabic) (width - 36f) else 36f
            val xR = if (isArabic) 36f else (width - 36f)
            canvas.drawText(k, xL, y, labelPaint)
            canvas.drawText(v, xR, y, valPaint)
            y += 20f
        }
        y += 14f

        canvas.drawText(if (isArabic) "توزيع الدول والمنصات والإصدارات" else "Country, Platform & Version Distribution", xHeader, y, sectionPaint)
        y += 18f
        val distLines = buildList {
            snapshot.countryDistribution.take(5).forEach { add("${it.label}" to it.count.toString()) }
            snapshot.platformDistribution.forEach { add("${it.label}" to it.count.toString()) }
            snapshot.appVersionDistribution.take(4).forEach { add("Version ${it.label}" to it.count.toString()) }
        }
        distLines.take(12).forEach { (k, v) ->
            val xL = if (isArabic) (width - 36f) else 36f
            val xR = if (isArabic) 36f else (width - 36f)
            canvas.drawText(k, xL, y, labelPaint)
            canvas.drawText(v, xR, y, valPaint)
            y += 18f
        }

        // Footer disclaimer (zero PII)
        val footerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = mutedText
            textSize = 9f
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText(
            if (isArabic) "تقرير مجمّع بدون أي بيانات شخصية أو موقع جغرافي دقيق • بيانات Firestore الموثّقة فقط"
            else "Aggregated zero-PII report (no precise GPS) • Verified Firestore data only",
            width / 2f,
            height - 24f,
            footerPaint
        )

        pdf.finishPage(page)
        val outFile = File(shareDir(context), "noor_visitors_${snapshot.customEndDateKey.ifBlank { "report" }}.pdf")
        FileOutputStream(outFile).use { pdf.writeTo(it) }
        pdf.close()
        return outFile
    }

    fun shareCsv(
        context: Context,
        snapshot: VisitorDashboardSnapshot,
        isArabic: Boolean,
        use24Hour: Boolean
    ) {
        val file = generateCsvFile(context, snapshot, isArabic, use24Hour)
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/csv"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, if (isArabic) "تقرير زوار نور الهجرين (CSV)" else "Noor Al-Hijrain Visitors Report (CSV)")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(
            Intent.createChooser(intent, if (isArabic) "تصدير تقرير CSV" else "Export CSV Report")
        )
    }

    fun sharePdf(
        context: Context,
        snapshot: VisitorDashboardSnapshot,
        isArabic: Boolean,
        use24Hour: Boolean
    ) {
        val file = generatePdfFile(context, snapshot, isArabic, use24Hour)
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "application/pdf"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, if (isArabic) "تقرير زوار نور الهجرين (PDF)" else "Noor Al-Hijrain Visitors Report (PDF)")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(
            Intent.createChooser(intent, if (isArabic) "تصدير تقرير PDF" else "Export PDF Report")
        )
    }
}
