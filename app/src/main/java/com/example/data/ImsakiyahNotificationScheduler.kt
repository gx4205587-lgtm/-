package com.example.data

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import com.example.model.ImsakiyahSchedule
import com.example.model.PrayerSoundOption
import com.example.model.RamadanCountdownCalculator
import java.util.Calendar

/**
 * Schedules Suhoor wake-up, Imsak (end of Suhoor), pre-Maghrib reminder, and Iftar (Maghrib) alerts
 * strictly aligned with the selected city's IANA timezone and calculated Imsakiyah schedule.
 * Reuses [PrayerAlarmReceiver] so zero extra manifest entries are needed.
 */
object ImsakiyahNotificationScheduler {
    const val CHANNEL_IMSAKIYAH = "noor_imsakiyah"
    private const val RC_SUHOOR_WAKE = 3200
    private const val RC_IMSAK = 3201
    private const val RC_PRE_MAGHRIB = 3202
    private const val RC_IFTAR = 3203
    private val ALL_CODES = listOf(RC_SUHOOR_WAKE, RC_IMSAK, RC_PRE_MAGHRIB, RC_IFTAR)

    fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        nm.createNotificationChannel(
            NotificationChannel(
                CHANNEL_IMSAKIYAH,
                "تنبيهات السحور والإفطار",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Suhoor, Imsak, pre-Maghrib, and Iftar reminders for Ramadan"
                enableVibration(true)
            }
        )
    }

    fun cancelAll(context: Context) {
        val alarm = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        ALL_CODES.forEach { rc ->
            val pi = PendingIntent.getBroadcast(
                context,
                rc,
                Intent(context, PrayerAlarmReceiver::class.java),
                PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
            )
            if (pi != null) alarm.cancel(pi)
        }
    }

    fun scheduleNextAlerts(
        context: Context,
        schedule: ImsakiyahSchedule,
        suhoorEnabled: Boolean,
        suhoorWakeLeadMinutes: Int,
        iftarEnabled: Boolean,
        preMaghribMinutes: Int,
        isArabic: Boolean,
        use24Hour: Boolean = TimeDateFormatter.isDevice24Hour(context)
    ) {
        ensureChannel(context)
        cancelAll(context)
        val alarm = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val tz = OfflinePrayerCalculator.resolveTimeZone(schedule.timeZoneId)
        val nowMs = System.currentTimeMillis()
        val cityName = if (isArabic) schedule.cityNameAr else schedule.cityNameEn

        fun triggerFor(dateIso: String, time24: String, minuteOffset: Int = 0): Long? {
            val cal = RamadanCountdownCalculator.parseIsoDate(dateIso, tz) ?: return null
            val parts = time24.split(":")
            val h = parts.getOrNull(0)?.toIntOrNull() ?: return null
            val m = parts.getOrNull(1)?.toIntOrNull() ?: return null
            cal.set(Calendar.HOUR_OF_DAY, h)
            cal.set(Calendar.MINUTE, m)
            cal.add(Calendar.MINUTE, minuteOffset)
            return cal.timeInMillis
        }

        fun findNextTrigger(
            timeSelector: (com.example.model.ImsakiyahDayRow) -> String,
            minuteOffset: Int
        ): Pair<com.example.model.ImsakiyahDayRow, Long>? {
            for (row in schedule.days) {
                val at = triggerFor(row.gregorianIso, timeSelector(row), minuteOffset) ?: continue
                if (at > nowMs + 15_000L) return row to at
            }
            return null
        }

        fun scheduleOne(rc: Int, triggerAt: Long, title: String, body: String) {
            val intent = Intent(context, PrayerAlarmReceiver::class.java).apply {
                putExtra("title", title)
                putExtra("body", body)
                putExtra("channelId", CHANNEL_IMSAKIYAH)
                putExtra("soundOptionId", PrayerSoundOption.DEFAULT.id)
                putExtra("customSoundUri", "")
            }
            val pi = PendingIntent.getBroadcast(
                context,
                rc,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            runCatching {
                val canExact = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) alarm.canScheduleExactAlarms() else true
                if (canExact) alarm.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pi)
                else alarm.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pi)
            }.onFailure {
                runCatching { alarm.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pi) }
            }
        }

        // 1) Suhoor wake-up reminder (before Imsak)
        if (suhoorEnabled && suhoorWakeLeadMinutes > 0) {
            findNextTrigger({ it.imsak }, -suhoorWakeLeadMinutes)?.let { (row, at) ->
                val imsakStr = TimeDateFormatter.formatTime24String(row.imsak, use24Hour, isArabic)
                scheduleOne(
                    RC_SUHOOR_WAKE,
                    at,
                    if (isArabic) "وقت السحور المبارك" else "Suhoor Reminder",
                    if (isArabic) "اليوم ${row.dayNumber} رمضان • متبقي $suhoorWakeLeadMinutes د على الإمساك ($imsakStr) • $cityName"
                    else "Ramadan Day ${row.dayNumber} • ${suhoorWakeLeadMinutes}m until Imsak ($imsakStr) • $cityName"
                )
            }
        }

        // 2) Exact Imsak alert
        if (suhoorEnabled) {
            findNextTrigger({ it.imsak }, 0)?.let { (row, at) ->
                val fajrStr = TimeDateFormatter.formatTime24String(row.fajr, use24Hour, isArabic)
                scheduleOne(
                    RC_IMSAK,
                    at,
                    if (isArabic) "حان وقت الإمساك" else "Imsak Time",
                    if (isArabic) "اليوم ${row.dayNumber} رمضان • الفجر الساعة $fajrStr • $cityName"
                    else "Ramadan Day ${row.dayNumber} • Fajr at $fajrStr • $cityName"
                )
            }
        }

        // 3) Pre-Maghrib / Pre-Iftar reminder
        if (preMaghribMinutes > 0) {
            findNextTrigger({ it.maghrib }, -preMaghribMinutes)?.let { (row, at) ->
                val maghribStr = TimeDateFormatter.formatTime24String(row.maghrib, use24Hour, isArabic)
                scheduleOne(
                    RC_PRE_MAGHRIB,
                    at,
                    if (isArabic) "اقترب موعد الإفطار (أذان المغرب)" else "Iftar Approaching",
                    if (isArabic) "متبقي $preMaghribMinutes دقيقة على أذان المغرب ($maghribStr) • $cityName"
                    else "$preMaghribMinutes min until Maghrib ($maghribStr) • $cityName"
                )
            }
        }

        // 4) Exact Iftar / Maghrib alert
        if (iftarEnabled) {
            findNextTrigger({ it.maghrib }, 0)?.let { (row, at) ->
                val maghribStr = TimeDateFormatter.formatTime24String(row.maghrib, use24Hour, isArabic)
                scheduleOne(
                    RC_IFTAR,
                    at,
                    if (isArabic) "موعد الإفطار — أذان المغرب" else "Iftar Time — Maghrib",
                    if (isArabic) "ذهب الظمأ وابتلت العروق وثبت الأجر إن شاء الله • $cityName ($maghribStr)"
                    else "May Allah accept your fast • $cityName ($maghribStr)"
                )
            }
        }
    }
}
