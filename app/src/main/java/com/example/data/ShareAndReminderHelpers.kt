package com.example.data

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.os.Build
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import androidx.core.app.NotificationCompat
import androidx.core.content.FileProvider
import androidx.core.content.res.ResourcesCompat
import com.example.R
import com.example.model.toArabicDigits
import java.io.File
import java.io.FileOutputStream
import java.util.Calendar

enum class ShareCardCategory(val badgeAr: String, val badgeEn: String) {
    QURAN_AYAH("آية قرآنية", "Quran Ayah"),
    HADITH("حديث نبوي شريف", "Prophetic Hadith"),
    DUA_AZKAR("ذكر ودعاء", "Dhikr & Dua"),
    ASMA_ALLAH("من أسماء الله الحسنى", "Names of Allah"),
    SEERAH("من السيرة والمكتبة", "Islamic Library")
}

object ShareHelper {
    fun copyAyah(context: Context, ayahText: String, surahName: String, ayahNumber: Int) {
        val formatted = "﴿$ayahText﴾\n[$surahName: ${ayahNumber.toArabicDigits()}]"
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        clipboard.setPrimaryClip(ClipData.newPlainText("Noor Al-Hijrain", formatted))
    }

    fun copyPlainText(context: Context, label: String, content: String) {
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        clipboard.setPrimaryClip(ClipData.newPlainText(label, content))
    }

    fun shareAyahText(context: Context, ayahText: String, surahName: String, ayahNumber: Int, translation: String = "") {
        val body = buildString {
            append("﴿$ayahText﴾\n")
            if (translation.isNotBlank()) append("\n$translation\n")
            append("\n— $surahName (${ayahNumber})\nنور الهجرين • Noor Al-Hijrain")
        }
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, body)
        }
        context.startActivity(Intent.createChooser(intent, "مشاركة الآية"))
    }

    fun shareAyahAsImage(context: Context, ayahText: String, surahNameAr: String, ayahNumber: Int, translation: String = "") {
        shareStyledCard(
            context = context,
            mainText = ayahText,
            referenceText = "$surahNameAr • الآية ${ayahNumber.toArabicDigits()}",
            subtitleText = translation,
            theme = com.example.model.ShareCardTheme.EMERALD_GOLD,
            isQuranAyah = true,
            category = ShareCardCategory.QURAN_AYAH
        )
    }

    fun renderCardBitmap(
        context: Context,
        mainText: String,
        referenceText: String,
        subtitleText: String = "",
        theme: com.example.model.ShareCardTheme = com.example.model.ShareCardTheme.EMERALD_GOLD,
        isQuranAyah: Boolean = true,
        category: ShareCardCategory = if (isQuranAyah) ShareCardCategory.QURAN_AYAH else ShareCardCategory.DUA_AZKAR
    ): Bitmap {
        val width = 1080
        val height = 1350
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        // Gradient background
        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f, 0f, width.toFloat(), height.toFloat(),
                intArrayOf(theme.gradStart, theme.gradMid, theme.gradEnd),
                floatArrayOf(0f, 0.5f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), bgPaint)

        // Subtle decorative corner arcs
        val decorPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = theme.borderColor
            alpha = 40
            style = Paint.Style.STROKE
            strokeWidth = 3f
        }
        canvas.drawCircle(width / 2f, -120f, 340f, decorPaint)
        canvas.drawCircle(width / 2f, height + 120f, 340f, decorPaint)

        // Ornate double border
        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = theme.borderColor
            style = Paint.Style.STROKE
            strokeWidth = 6f
        }
        canvas.drawRoundRect(RectF(48f, 48f, width - 48f, height - 48f), 40f, 40f, borderPaint)
        borderPaint.strokeWidth = 2f
        canvas.drawRoundRect(RectF(68f, 68f, width - 68f, height - 68f), 32f, 32f, borderPaint)

        val quranTypeface = ResourcesCompat.getFont(context, R.font.scheherazade_new) ?: Typeface.SERIF
        val uiTypeface = ResourcesCompat.getFont(context, R.font.cairo) ?: Typeface.SANS_SERIF

        // Header title & ornament line
        val headerPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = theme.accentColor
            textSize = 44f
            textAlign = Paint.Align.CENTER
            typeface = uiTypeface
        }
        canvas.drawText("نور الهجرين • Noor Al-Hijrain", width / 2f, 165f, headerPaint)
        val badgeText = category.badgeAr
        val badgePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = theme.subTextColor
            textSize = 28f
            textAlign = Paint.Align.CENTER
            typeface = uiTypeface
        }
        canvas.drawText("— $badgeText —", width / 2f, 222f, badgePaint)

        // Main text
        val mainPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = theme.mainTextColor
            textSize = when {
                mainText.length > 300 -> 42f
                mainText.length > 200 -> 48f
                else -> 60f
            }
            typeface = if (category == ShareCardCategory.QURAN_AYAH || isQuranAyah) quranTypeface else uiTypeface
        }
        val formattedMain = when {
            category == ShareCardCategory.QURAN_AYAH || isQuranAyah -> "﴿ $mainText ﴾"
            category == ShareCardCategory.HADITH -> "« $mainText »"
            else -> mainText
        }
        val mainLayout = StaticLayout.Builder.obtain(
            formattedMain, 0, formattedMain.length, mainPaint, width - 200
        ).setAlignment(Layout.Alignment.ALIGN_CENTER)
            .setLineSpacing(16f, 1.2f)
            .build()

        canvas.save()
        val mainTop = (height - mainLayout.height) / 2f - if (subtitleText.isNotBlank()) 90f else 20f
        canvas.translate(100f, mainTop.coerceAtLeast(265f))
        mainLayout.draw(canvas)
        canvas.restore()

        // Optional translation/subtitle
        if (subtitleText.isNotBlank()) {
            val transPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = theme.subTextColor
                textSize = 30f
                typeface = uiTypeface
            }
            val clipped = subtitleText.take(280)
            val transLayout = StaticLayout.Builder.obtain(
                clipped, 0, clipped.length, transPaint, width - 220
            ).setAlignment(Layout.Alignment.ALIGN_CENTER)
                .setLineSpacing(8f, 1.15f)
                .build()
            canvas.save()
            canvas.translate(110f, (mainTop + mainLayout.height + 56f).coerceAtMost(height - 320f))
            transLayout.draw(canvas)
            canvas.restore()
        }

        // Reference footer
        val footerPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = theme.accentColor
            textSize = if (referenceText.length > 42) 30f else 36f
            textAlign = Paint.Align.CENTER
            typeface = uiTypeface
        }
        canvas.drawText(referenceText.take(80), width / 2f, height - 125f, footerPaint)
        return bitmap
    }

    fun shareStyledCard(
        context: Context,
        mainText: String,
        referenceText: String,
        subtitleText: String = "",
        theme: com.example.model.ShareCardTheme = com.example.model.ShareCardTheme.EMERALD_GOLD,
        isQuranAyah: Boolean = true,
        category: ShareCardCategory = if (isQuranAyah) ShareCardCategory.QURAN_AYAH else ShareCardCategory.DUA_AZKAR
    ) {
        val bitmap = renderCardBitmap(context, mainText, referenceText, subtitleText, theme, isQuranAyah, category)
        val dir = File(context.cacheDir, "shared_ayahs").apply { mkdirs() }
        val file = File(dir, "noor_card_${System.currentTimeMillis()}.png")
        FileOutputStream(file).use { out -> bitmap.compress(Bitmap.CompressFormat.PNG, 95, out) }
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)

        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "image/png"
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, category.badgeAr))
    }
}

class PrayerReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val title = intent.getStringExtra("title") ?: context.getString(R.string.daily_reminder_title)
        val body = intent.getStringExtra("body") ?: context.getString(R.string.daily_reminder_body)
        val channelId = intent.getStringExtra("channelId") ?: ReminderScheduler.CHANNEL_REMINDER
        ReminderScheduler.showNotification(context, channelId, title, body)
    }
}

object ReminderScheduler {
    const val CHANNEL_PRAYER = "noor_prayer_channel"
    const val CHANNEL_REMINDER = "noor_daily_reminder_channel"

    fun ensureChannels(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            nm.createNotificationChannel(
                NotificationChannel(
                    CHANNEL_PRAYER,
                    context.getString(R.string.notification_channel_prayer),
                    NotificationManager.IMPORTANCE_HIGH
                )
            )
            nm.createNotificationChannel(
                NotificationChannel(
                    CHANNEL_REMINDER,
                    context.getString(R.string.notification_channel_reminder),
                    NotificationManager.IMPORTANCE_DEFAULT
                )
            )
        }
    }

    fun showNotification(context: Context, channelId: String, title: String, body: String) {
        ensureChannels(context)
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val notification = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(title)
            .setContentText(body)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .build()
        nm.notify((System.currentTimeMillis() % Int.MAX_VALUE).toInt(), notification)
    }

    fun scheduleDailyReminder(context: Context, hour: Int, minute: Int, enabled: Boolean) {
        ensureChannels(context)
        val alarm = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val intent = Intent(context, PrayerReminderReceiver::class.java).apply {
            putExtra("title", context.getString(R.string.daily_reminder_title))
            putExtra("body", context.getString(R.string.daily_reminder_body))
            putExtra("channelId", CHANNEL_REMINDER)
        }
        val pi = PendingIntent.getBroadcast(
            context, 901, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        if (!enabled) {
            alarm.cancel(pi)
            return
        }
        val cal = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, hour)
            set(Calendar.MINUTE, minute)
            set(Calendar.SECOND, 0)
            if (timeInMillis <= System.currentTimeMillis()) add(Calendar.DAY_OF_YEAR, 1)
        }
        alarm.setInexactRepeating(
            AlarmManager.RTC_WAKEUP,
            cal.timeInMillis,
            AlarmManager.INTERVAL_DAY,
            pi
        )
    }
}
