package com.example.data

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import com.example.model.PrayerSoundOption
import com.example.model.RamadanCountdownInfo
import java.util.Calendar

/**
 * Schedules local approaching-Ramadan milestone notifications (30, 14, 7, 3, 1 days before,
 * plus Day 1 Ramadan Mubarak greeting) at 09:00 AM in the user's selected timezone.
 * Reuses [PrayerAlarmReceiver] so no extra manifest receiver is required.
 */
object RamadanNotificationScheduler {
    const val CHANNEL_RAMADAN = "noor_ramadan"
    private const val BASE_REQUEST_CODE = 3100
    private val MILESTONE_DAYS = listOf(30, 14, 7, 3, 1, 0)

    fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        nm.createNotificationChannel(
            NotificationChannel(
                CHANNEL_RAMADAN,
                "تذكيرات شهر رمضان",
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = "Notifications as Ramadan approaches and on the first day of Ramadan"
                enableVibration(true)
            }
        )
    }

    fun cancelAll(context: Context) {
        val alarm = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        MILESTONE_DAYS.indices.forEach { idx ->
            val pi = PendingIntent.getBroadcast(
                context,
                BASE_REQUEST_CODE + idx,
                Intent(context, PrayerAlarmReceiver::class.java),
                PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
            )
            if (pi != null) alarm.cancel(pi)
        }
    }

    fun scheduleMilestones(
        context: Context,
        info: RamadanCountdownInfo,
        timeZoneId: String?,
        enabled: Boolean,
        isArabic: Boolean
    ) {
        ensureChannel(context)
        cancelAll(context)
        if (!enabled || info.isRamadanNow) return

        val alarm = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val tz = OfflinePrayerCalculator.resolveTimeZone(timeZoneId)
        val nowMs = System.currentTimeMillis()
        val estimateSuffixAr = if (info.isConfirmed) "" else " (تاريخ تقديري)"
        val estimateSuffixEn = if (info.isConfirmed) "" else " (estimated)"

        MILESTONE_DAYS.forEachIndexed { idx, daysBefore ->
            val triggerCal = Calendar.getInstance(tz).apply {
                timeInMillis = info.targetStartMillis
                add(Calendar.DAY_OF_YEAR, -daysBefore)
                set(Calendar.HOUR_OF_DAY, 9)
                set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }
            val triggerAt = triggerCal.timeInMillis
            if (triggerAt <= nowMs + 60_000L) return@forEachIndexed

            val title = if (daysBefore == 0) {
                if (isArabic) "رمضان مبارك 🌙" else "Ramadan Mubarak 🌙"
            } else {
                if (isArabic) "اقترب شهر رمضان المبارك" else "Ramadan Is Approaching"
            }
            val body = when (daysBefore) {
                0 -> if (isArabic) "كل عام وأنتم بخير، تقبل الله صيامكم وقيامكم • ${info.targetHijriAr}"
                else "Wishing you a blessed month of Quran and mercy • ${info.targetHijriEn}"
                1 -> if (isArabic) "تبقّى يوم واحد على بداية شهر رمضان${estimateSuffixAr} — ${info.targetGregorianAr}"
                else "1 day remaining until Ramadan${estimateSuffixEn} — ${info.targetGregorianEn}"
                else -> if (isArabic) "تبقّى $daysBefore يوماً على بداية شهر رمضان${estimateSuffixAr} — ${info.targetGregorianAr}"
                else "$daysBefore days remaining until Ramadan${estimateSuffixEn} — ${info.targetGregorianEn}"
            }

            val intent = Intent(context, PrayerAlarmReceiver::class.java).apply {
                putExtra("title", title)
                putExtra("body", body)
                putExtra("channelId", CHANNEL_RAMADAN)
                putExtra("soundOptionId", PrayerSoundOption.DEFAULT.id)
                putExtra("customSoundUri", "")
            }
            val pi = PendingIntent.getBroadcast(
                context,
                BASE_REQUEST_CODE + idx,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            runCatching {
                alarm.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pi)
            }
        }
    }
}
