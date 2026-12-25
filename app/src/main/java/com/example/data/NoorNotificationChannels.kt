package com.example.data

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.media.AudioAttributes
import android.media.RingtoneManager
import android.os.Build
import com.example.model.NotificationCategory

object NoorNotificationChannels {
    const val CHANNEL_QURAN = "noor_quran_reminders_v1"
    const val CHANNEL_AZKAR = "noor_azkar_reminders_v1"
    const val CHANNEL_OCCASIONS = "noor_occasions_v1"
    const val CHANNEL_DAILY = "noor_daily_content_v1"
    const val CHANNEL_WEATHER = "noor_weather_alerts_v1"
    const val CHANNEL_ADMIN = "noor_admin_broadcasts_v1"
    const val CHANNEL_SILENT = "noor_silent_reminders_v1"

    fun channelIdFor(category: NotificationCategory, soundEnabled: Boolean): String {
        if (!soundEnabled && category != NotificationCategory.PRAYER) return CHANNEL_SILENT
        return when (category) {
            NotificationCategory.PRAYER -> PrayerAlarmScheduler.CHANNEL_ADHAN_DEFAULT
            NotificationCategory.QURAN -> CHANNEL_QURAN
            NotificationCategory.AZKAR -> CHANNEL_AZKAR
            NotificationCategory.OCCASIONS -> CHANNEL_OCCASIONS
            NotificationCategory.DAILY_CONTENT -> CHANNEL_DAILY
            NotificationCategory.WEATHER -> CHANNEL_WEATHER
            NotificationCategory.ADMIN -> CHANNEL_ADMIN
        }
    }

    fun ensureAll(context: Context, isArabic: Boolean = true) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        val shortToneUri = PrayerAlarmScheduler.rawUriFor(context, com.example.model.AdhanVoice.SHORT_TONE)
            ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
        val attrs = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_NOTIFICATION)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()

        val specs = listOf(
            Triple(
                CHANNEL_QURAN,
                if (isArabic) "تذكيرات القرآن والختمة" else "Quran & Khatmah Reminders",
                NotificationManager.IMPORTANCE_HIGH
            ),
            Triple(
                CHANNEL_AZKAR,
                if (isArabic) "تنبيهات الأذكار والاستغفار" else "Azkar & Dhikr Reminders",
                NotificationManager.IMPORTANCE_DEFAULT
            ),
            Triple(
                CHANNEL_OCCASIONS,
                if (isArabic) "المناسبات الدينية والصيام" else "Islamic Occasions & Fasting",
                NotificationManager.IMPORTANCE_HIGH
            ),
            Triple(
                CHANNEL_DAILY,
                if (isArabic) "النفحات اليومية والآية والحديث" else "Daily Ayah, Hadith & Insights",
                NotificationManager.IMPORTANCE_DEFAULT
            ),
            Triple(
                CHANNEL_WEATHER,
                if (isArabic) "تنبيهات الطقس والأحوال الجوية" else "Weather Warnings & Advisories",
                NotificationManager.IMPORTANCE_HIGH
            ),
            Triple(
                CHANNEL_ADMIN,
                if (isArabic) "إشعارات وتنبيهات الإدارة" else "Admin Broadcasts & Updates",
                NotificationManager.IMPORTANCE_HIGH
            )
        )

        specs.forEach { (id, name, importance) ->
            if (nm.getNotificationChannel(id) == null) {
                nm.createNotificationChannel(
                    NotificationChannel(id, name, importance).apply {
                        setSound(shortToneUri, attrs)
                        enableVibration(true)
                        description = name
                    }
                )
            }
        }

        if (nm.getNotificationChannel(CHANNEL_SILENT) == null) {
            nm.createNotificationChannel(
                NotificationChannel(
                    CHANNEL_SILENT,
                    if (isArabic) "تذكيرات صامتة" else "Silent Reminders",
                    NotificationManager.IMPORTANCE_DEFAULT
                ).apply {
                    setSound(null, null)
                    enableVibration(true)
                }
            )
        }
    }
}
