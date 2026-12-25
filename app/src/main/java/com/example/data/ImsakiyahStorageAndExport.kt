package com.example.data

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.os.Bundle
import android.os.CancellationSignal
import android.os.ParcelFileDescriptor
import android.print.PageRange
import android.print.PrintAttributes
import android.print.PrintDocumentAdapter
import android.print.PrintDocumentInfo
import android.print.PrintManager
import android.text.TextPaint
import androidx.core.content.FileProvider
import androidx.core.content.res.ResourcesCompat
import com.example.R
import com.example.model.ImsakiyahSchedule
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.util.Locale

object ImsakiyahOfflineStore {
    private val moshi = Moshi.Builder().addLast(KotlinJsonAdapterFactory()).build()
    private val adapter = moshi.adapter(ImsakiyahSchedule::class.java)

    private fun dir(context: Context): File =
        File(context.filesDir, "imsakiyah").apply { mkdirs() }

    private fun fileName(cityId: String, hijriYear: Int): String {
        val safeCity = cityId.replace(Regex("[^a-zA-Z0-9_-]"), "_").take(80)
        return "imsakiyah_${safeCity}_${hijriYear}.json"
    }

    fun save(context: Context, schedule: ImsakiyahSchedule): Result<File> = runCatching {
        val target = File(dir(context), fileName(schedule.cityId, schedule.hijriYear))
        target.writeText(adapter.toJson(schedule))
        target
    }

    fun load(context: Context, cityId: String, hijriYear: Int): ImsakiyahSchedule? = runCatching {
        val target = File(dir(context), fileName(cityId, hijriYear))
        if (!target.exists()) return null
        adapter.fromJson(target.readText())
    }.getOrNull()

    fun listSaved(context: Context): List<ImsakiyahSchedule> = runCatching {
        dir(context).listFiles()
            ?.filter { it.isFile && it.extension == "json" }
            ?.mapNotNull { runCatching { adapter.fromJson(it.readText()) }.getOrNull() }
            ?.sortedByDescending { it.generatedAtMillis }
            .orEmpty()
    }.getOrDefault(emptyList())

    fun delete(context: Context, cityId: String, hijriYear: Int): Boolean {
        val target = File(dir(context), fileName(cityId, hijriYear))
        return !target.exists() || target.delete()
    }
}

object ImsakiyahExporter {

    private fun shareDir(context: Context): File =
        File(context.cacheDir, "shared_imsakiyah").apply { mkdirs() }

    private fun drawImsakiyahDocument(
        context: Context,
        canvas: Canvas,
        width: Int,
        height: Int,
        schedule: ImsakiyahSchedule,
        isArabic: Boolean,
        use24Hour: Boolean
    ) {
        val sx = width / 595f
        val sy = height / 842f
        val uiFont = ResourcesCompat.getFont(context, R.font.cairo) ?: Typeface.SANS_SERIF
        val boldFont = Typeface.create(uiFont, Typeface.BOLD)

        // Cream parchment background with soft emerald frame
        canvas.drawColor(Color.parseColor("#FAF8F2"))

        val outerBorder = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#0B6E4F")
            style = Paint.Style.STROKE
            strokeWidth = 2.4f * sx
        }
        canvas.drawRoundRect(
            RectF(14f * sx, 14f * sy, width - 14f * sx, height - 14f * sy),
            12f * sx, 12f * sy, outerBorder
        )
        val innerBorder = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#D4AF37")
            style = Paint.Style.STROKE
            strokeWidth = 1.1f * sx
        }
        canvas.drawRoundRect(
            RectF(19f * sx, 19f * sy, width - 19f * sx, height - 19f * sy),
            9f * sx, 9f * sy, innerBorder
        )

        // Emerald Header Banner
        val headerRect = RectF(22f * sx, 22f * sy, width - 22f * sx, 118f * sy)
        val headerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                headerRect.left, headerRect.top, headerRect.right, headerRect.bottom,
                intArrayOf(
                    Color.parseColor("#062B20"),
                    Color.parseColor("#0B6E4F"),
                    Color.parseColor("#0E3B2E")
                ),
                null,
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRoundRect(headerRect, 8f * sx, 8f * sy, headerPaint)

        // Subtle gold crescent emblem inside header
        val crescentPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#E5C158")
            style = Paint.Style.FILL
        }
        val cx = width - 56f * sx
        val cy = 54f * sy
        val cr = 16f * sx
        val outerPath = Path().apply { addCircle(cx, cy, cr, Path.Direction.CW) }
        val innerPath = Path().apply { addCircle(cx - cr * 0.34f, cy - cr * 0.14f, cr * 0.80f, Path.Direction.CW) }
        outerPath.op(innerPath, Path.Op.DIFFERENCE)
        canvas.drawPath(outerPath, crescentPaint)

        val titlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#F4D675")
            textSize = 18.5f * sx
            typeface = boldFont
            textAlign = Paint.Align.CENTER
        }
        val titleText = if (isArabic) "إمساكية شهر رمضان المبارك ${schedule.hijriYear} هـ"
        else "Ramadan Imsakiyah ${schedule.hijriYear} AH"
        canvas.drawText(titleText, width / 2f, 52f * sy, titlePaint)

        val cityPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 12.5f * sx
            typeface = boldFont
            textAlign = Paint.Align.CENTER
        }
        val cityLine = if (isArabic) "${schedule.cityNameAr} • ${schedule.countryAr}"
        else "${schedule.cityNameEn}, ${schedule.countryEn}"
        canvas.drawText(cityLine, width / 2f, 74f * sy, cityPaint)

        val metaPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#D8EEE5")
            textSize = 8.4f * sx
            typeface = uiFont
            textAlign = Paint.Align.CENTER
        }
        val methodName = if (isArabic) schedule.methodNameAr else schedule.methodNameEn
        val coords = "${"%.2f".format(Locale.US, schedule.latitude)}, ${"%.2f".format(Locale.US, schedule.longitude)}"
        canvas.drawText("$methodName • ${schedule.timeZoneId} • ($coords)", width / 2f, 92f * sy, metaPaint)

        val badgeText = if (schedule.isDateConfirmed) {
            if (isArabic) "موعد مؤكد رسمياً • الإمساك قبل الفجر بـ ${schedule.imsakMinutesBeforeFajr} د"
            else "Officially Confirmed • Imsak ${schedule.imsakMinutesBeforeFajr}m before Fajr"
        } else {
            if (isArabic) "تاريخ تقديري قابل للتعديل وفق الإعلان الرسمي • الإمساك قبل الفجر بـ ${schedule.imsakMinutesBeforeFajr} د"
            else "Estimated Date (subject to official announcement) • Imsak ${schedule.imsakMinutesBeforeFajr}m before Fajr"
        }
        val badgePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#FFE08A")
            textSize = 7.6f * sx
            typeface = uiFont
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText(badgeText, width / 2f, 108f * sy, badgePaint)

        // Table Geometry
        val tableLeft = 26f * sx
        val tableRight = width - 26f * sx
        val tableTop = 128f * sy
        val headerH = 24f * sy
        val rows = schedule.days
        val rowCount = rows.size.coerceAtLeast(1)
        val tableBottom = height - 48f * sy
        val rowH = ((tableBottom - tableTop - headerH) / rowCount).coerceAtMost(21.5f * sy)

        // Columns: Day | Date | Imsak | Fajr | Sunrise | Dhuhr | Asr | Maghrib | Isha
        val weights = floatArrayOf(0.85f, 1.40f, 1.05f, 1.05f, 1.05f, 1.05f, 1.05f, 1.15f, 1.05f)
        val totalWeight = weights.sum()
        val tableW = tableRight - tableLeft
        val colLefts = FloatArray(weights.size)
        val colWidths = FloatArray(weights.size)
        var acc = tableLeft
        for (i in weights.indices) {
            colLefts[i] = acc
            colWidths[i] = tableW * (weights[i] / totalWeight)
            acc += colWidths[i]
        }

        // Column header background
        val colHeaderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#0B6E4F") }
        canvas.drawRoundRect(
            RectF(tableLeft, tableTop, tableRight, tableTop + headerH),
            4f * sx, 4f * sy, colHeaderPaint
        )

        val headers = if (isArabic) {
            listOf("رمضان", "التاريخ", "الإمساك", "الفجر", "الشروق", "الظهر", "العصر", "المغرب", "العشاء")
        } else {
            listOf("Day", "Date", "Imsak", "Fajr", "Sunrise", "Dhuhr", "Asr", "Maghrib", "Isha")
        }

        val hTextPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 8.4f * sx
            typeface = boldFont
            textAlign = Paint.Align.CENTER
        }
        headers.forEachIndexed { idx, label ->
            val centerCol = colLefts[idx] + colWidths[idx] / 2f
            hTextPaint.color = when (idx) {
                2 -> Color.parseColor("#FFE08A")
                7 -> Color.parseColor("#FFD166")
                else -> Color.WHITE
            }
            canvas.drawText(label, centerCol, tableTop + headerH * 0.66f, hTextPaint)
        }

        // Highlight background paints for Suhoor (Imsak col) & Iftar (Maghrib col)
        val rowEvenPaint = Paint().apply { color = Color.parseColor("#FFFFFF") }
        val rowOddPaint = Paint().apply { color = Color.parseColor("#F1F6F3") }
        val imsakColPaint = Paint().apply { color = Color.parseColor("#220B6E4F") }
        val maghribColPaint = Paint().apply { color = Color.parseColor("#30D4AF37") }
        val todayRowPaint = Paint().apply { color = Color.parseColor("#44D4AF37") }
        val linePaint = Paint().apply {
            color = Color.parseColor("#CDDCD5")
            strokeWidth = 0.6f * sx
        }

        val cellPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            textSize = 8.2f * sx
            typeface = uiFont
            textAlign = Paint.Align.CENTER
            color = Color.parseColor("#132A22")
        }
        val boldCellPaint = TextPaint(cellPaint).apply { typeface = boldFont }

        rows.forEachIndexed { rIdx, day ->
            val top = tableTop + headerH + rIdx * rowH
            val bottom = top + rowH
            val bgPaint = when {
                day.isToday -> todayRowPaint
                rIdx % 2 == 0 -> rowEvenPaint
                else -> rowOddPaint
            }
            canvas.drawRect(tableLeft, top, tableRight, bottom, bgPaint)
            if (!day.isToday) {
                canvas.drawRect(colLefts[2], top, colLefts[2] + colWidths[2], bottom, imsakColPaint)
                canvas.drawRect(colLefts[7], top, colLefts[7] + colWidths[7], bottom, maghribColPaint)
            }
            canvas.drawLine(tableLeft, bottom, tableRight, bottom, linePaint)

            val dateLabel = if (isArabic) "${day.weekdayAr} ${day.gregorianShort}" else "${day.weekdayEn} ${day.gregorianShort}"
            val values = listOf(
                day.dayNumber.toString(),
                dateLabel,
                OfflinePrayerCalculator.formatTimeDisplay(day.imsak, use24Hour, isArabic),
                OfflinePrayerCalculator.formatTimeDisplay(day.fajr, use24Hour, isArabic),
                OfflinePrayerCalculator.formatTimeDisplay(day.sunrise, use24Hour, isArabic),
                OfflinePrayerCalculator.formatTimeDisplay(day.dhuhr, use24Hour, isArabic),
                OfflinePrayerCalculator.formatTimeDisplay(day.asr, use24Hour, isArabic),
                OfflinePrayerCalculator.formatTimeDisplay(day.maghrib, use24Hour, isArabic),
                OfflinePrayerCalculator.formatTimeDisplay(day.isha, use24Hour, isArabic)
            )
            val baseline = top + rowH * 0.68f
            values.forEachIndexed { cIdx, v ->
                val centerCol = colLefts[cIdx] + colWidths[cIdx] / 2f
                val p = if (cIdx == 0 || cIdx == 2 || cIdx == 7 || day.isToday) boldCellPaint else cellPaint
                p.textSize = if (cIdx == 1) 6.9f * sx else 8.1f * sx
                p.color = when (cIdx) {
                    2 -> Color.parseColor("#0B6E4F")
                    7 -> Color.parseColor("#9A6B00")
                    0 -> Color.parseColor("#062B20")
                    else -> Color.parseColor("#1D332B")
                }
                canvas.drawText(v, centerCol, baseline, p)
            }
        }

        // Outer table frame
        val tableFrame = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#0B6E4F")
            style = Paint.Style.STROKE
            strokeWidth = 0.8f * sx
        }
        canvas.drawRect(tableLeft, tableTop, tableRight, tableTop + headerH + rowCount * rowH, tableFrame)

        // Footer
        val footerPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#4D635B")
            textSize = 7.6f * sx
            typeface = uiFont
            textAlign = Paint.Align.CENTER
        }
        val note = if (isArabic) schedule.adminMethodNoteAr else schedule.adminMethodNoteEn
        val footerLine1 = if (note.isNotBlank()) note else {
            if (isArabic) "تم احتساب المواقيت فلكياً وفق إحداثيات المدينة والطريقة المعتمدة."
            else "Times are astronomically computed from city coordinates and selected method."
        }
        canvas.drawText(footerLine1, width / 2f, height - 30f * sy, footerPaint)
        footerPaint.typeface = boldFont
        footerPaint.color = Color.parseColor("#0B6E4F")
        canvas.drawText("نور الهجرين • Noor Al-Hijrain", width / 2f, height - 20f * sy, footerPaint)
    }

    fun generatePngFile(
        context: Context,
        schedule: ImsakiyahSchedule,
        isArabic: Boolean,
        use24Hour: Boolean
    ): File {
        val width = 1240
        val height = 1754
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        drawImsakiyahDocument(context, canvas, width, height, schedule, isArabic, use24Hour)

        val safeCity = schedule.cityId.replace(Regex("[^a-zA-Z0-9_-]"), "_")
        val outFile = File(shareDir(context), "imsakiyah_${safeCity}_${schedule.hijriYear}.png")
        FileOutputStream(outFile).use { bitmap.compress(Bitmap.CompressFormat.PNG, 96, it) }
        bitmap.recycle()
        return outFile
    }

    fun generatePdfFile(
        context: Context,
        schedule: ImsakiyahSchedule,
        isArabic: Boolean,
        use24Hour: Boolean
    ): File {
        val pdf = PdfDocument()
        val pageInfo = PdfDocument.PageInfo.Builder(595, 842, 1).create()
        val page = pdf.startPage(pageInfo)
        drawImsakiyahDocument(context, page.canvas, 595, 842, schedule, isArabic, use24Hour)
        pdf.finishPage(page)

        val safeCity = schedule.cityId.replace(Regex("[^a-zA-Z0-9_-]"), "_")
        val outFile = File(shareDir(context), "imsakiyah_${safeCity}_${schedule.hijriYear}.pdf")
        FileOutputStream(outFile).use { pdf.writeTo(it) }
        pdf.close()
        return outFile
    }

    fun shareAsImage(
        context: Context,
        schedule: ImsakiyahSchedule,
        isArabic: Boolean,
        use24Hour: Boolean
    ) {
        val file = generatePngFile(context, schedule, isArabic, use24Hour)
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "image/png"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(
                Intent.EXTRA_SUBJECT,
                if (isArabic) "إمساكية رمضان ${schedule.hijriYear} - ${schedule.cityNameAr}"
                else "Ramadan ${schedule.hijriYear} Imsakiyah - ${schedule.cityNameEn}"
            )
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(
            Intent.createChooser(intent, if (isArabic) "مشاركة إمساكية رمضان كصورة" else "Share Imsakiyah Image")
        )
    }

    fun shareAsPdf(
        context: Context,
        schedule: ImsakiyahSchedule,
        isArabic: Boolean,
        use24Hour: Boolean
    ) {
        val file = generatePdfFile(context, schedule, isArabic, use24Hour)
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "application/pdf"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(
                Intent.EXTRA_SUBJECT,
                if (isArabic) "إمساكية رمضان ${schedule.hijriYear} - ${schedule.cityNameAr}"
                else "Ramadan ${schedule.hijriYear} Imsakiyah - ${schedule.cityNameEn}"
            )
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(
            Intent.createChooser(intent, if (isArabic) "مشاركة إمساكية رمضان كملف PDF" else "Share Imsakiyah PDF")
        )
    }

    fun printSchedule(
        context: Context,
        schedule: ImsakiyahSchedule,
        isArabic: Boolean,
        use24Hour: Boolean
    ) {
        val pdfFile = generatePdfFile(context, schedule, isArabic, use24Hour)
        val jobName = if (isArabic) "إمساكية_رمضان_${schedule.cityNameAr}_${schedule.hijriYear}"
        else "Ramadan_Imsakiyah_${schedule.cityNameEn}_${schedule.hijriYear}"
        val printManager = context.getSystemService(Context.PRINT_SERVICE) as PrintManager
        val adapter = object : PrintDocumentAdapter() {
            override fun onLayout(
                oldAttributes: PrintAttributes?,
                newAttributes: PrintAttributes?,
                cancellationSignal: CancellationSignal?,
                callback: LayoutResultCallback,
                extras: Bundle?
            ) {
                if (cancellationSignal?.isCanceled == true) {
                    callback.onLayoutCancelled()
                    return
                }
                val info = PrintDocumentInfo.Builder("$jobName.pdf")
                    .setContentType(PrintDocumentInfo.CONTENT_TYPE_DOCUMENT)
                    .setPageCount(1)
                    .build()
                callback.onLayoutFinished(info, true)
            }

            override fun onWrite(
                pages: Array<out PageRange>?,
                destination: ParcelFileDescriptor?,
                cancellationSignal: CancellationSignal?,
                callback: WriteResultCallback
            ) {
                if (destination == null) {
                    callback.onWriteFailed("Missing destination descriptor")
                    return
                }
                runCatching {
                    FileInputStream(pdfFile).use { input ->
                        FileOutputStream(destination.fileDescriptor).use { output ->
                            input.copyTo(output)
                        }
                    }
                    callback.onWriteFinished(arrayOf(PageRange.ALL_PAGES))
                }.onFailure { err ->
                    callback.onWriteFailed(err.localizedMessage ?: "Print write error")
                }
            }
        }
        val attrs = PrintAttributes.Builder()
            .setMediaSize(PrintAttributes.MediaSize.ISO_A4)
            .setColorMode(PrintAttributes.COLOR_MODE_COLOR)
            .build()
        printManager.print(jobName, adapter, attrs)
    }
}
