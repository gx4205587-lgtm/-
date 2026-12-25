package com.example.data

import android.content.Context
import android.text.format.DateFormat
import androidx.compose.runtime.compositionLocalOf
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone

/**
 * Persisted user preference for clock & time display across the entire app.
 * - [SYSTEM]: Automatically follows the device's 12h/24h setting (`DateFormat.is24HourFormat`).
 * - [HOUR_12]: Always displays 12-hour format (`03:30 مساءً` / `03:30 صباحاً` in Arabic, `03:30 PM` / `03:30 AM` in English).
 * - [HOUR_24]: Always displays 24-hour format (`15:30`).
 */
enum class TimeFormatPreference(val key: String) {
    SYSTEM("system"),
    HOUR_12("12h"),
    HOUR_24("24h");

    companion object {
        fun fromKey(key: String?): TimeFormatPreference =
            entries.firstOrNull { it.key.equals(key?.trim(), ignoreCase = true) } ?: SYSTEM
    }
}

/**
 * Reactive Compose local providing the currently resolved effective 24-hour flag to every screen.
 * Changing the preference updates all Composables immediately without restarting the app.
 */
val LocalUse24Hour = compositionLocalOf { true }

/**
 * Single centralized service for ALL time & date display formatting in Noor Al-Quran.
 * Guarantees consistent 12-hour (Arabic: صباحاً/مساءً, English: AM/PM) and 24-hour formatting
 * across Home clock, prayer times, Adhan alerts, countdown targets, calendar, Imsakiyah,
 * diagnostics, and notifications without altering actual timestamps, timezones, or schedules.
 */
object TimeDateFormatter {

    const val PERIOD_AM_AR = "صباحاً"
    const val PERIOD_PM_AR = "مساءً"
    const val PERIOD_AM_EN = "AM"
    const val PERIOD_PM_EN = "PM"

    private val GREG_MONTHS_AR = listOf(
        "يناير", "فبراير", "مارس", "أبريل", "مايو", "يونيو",
        "يوليو", "أغسطس", "سبتمبر", "أكتوبر", "نوفمبر", "ديسمبر"
    )
    private val GREG_MONTHS_EN = listOf(
        "January", "February", "March", "April", "May", "June",
        "July", "August", "September", "October", "November", "December"
    )

    fun isDevice24Hour(context: Context): Boolean = runCatching {
        DateFormat.is24HourFormat(context)
    }.getOrDefault(true)

    fun resolveUse24Hour(preference: TimeFormatPreference, context: Context): Boolean =
        resolveUse24Hour(preference, isDevice24Hour(context))

    fun resolveUse24Hour(preference: TimeFormatPreference, deviceIs24Hour: Boolean): Boolean =
        when (preference) {
            TimeFormatPreference.SYSTEM -> deviceIs24Hour
            TimeFormatPreference.HOUR_12 -> false
            TimeFormatPreference.HOUR_24 -> true
        }

    fun periodLabel(isPm: Boolean, isArabic: Boolean): String =
        if (isArabic) {
            if (isPm) PERIOD_PM_AR else PERIOD_AM_AR
        } else {
            if (isPm) PERIOD_PM_EN else PERIOD_AM_EN
        }

    fun formatHourMinute(
        hour24: Int,
        minute: Int,
        use24Hour: Boolean,
        isArabic: Boolean
    ): String {
        val h = hour24.coerceIn(0, 23)
        val m = minute.coerceIn(0, 59)
        if (use24Hour) {
            return "%02d:%02d".format(Locale.US, h, m)
        }
        val isPm = h >= 12
        val h12 = when {
            h == 0 -> 12
            h > 12 -> h - 12
            else -> h
        }
        val period = periodLabel(isPm, isArabic)
        return "%02d:%02d %s".format(Locale.US, h12, m, period)
    }

    fun formatHourMinuteSeconds(
        hour24: Int,
        minute: Int,
        second: Int,
        use24Hour: Boolean,
        isArabic: Boolean
    ): String {
        val h = hour24.coerceIn(0, 23)
        val m = minute.coerceIn(0, 59)
        val s = second.coerceIn(0, 59)
        if (use24Hour) {
            return "%02d:%02d:%02d".format(Locale.US, h, m, s)
        }
        val isPm = h >= 12
        val h12 = when {
            h == 0 -> 12
            h > 12 -> h - 12
            else -> h
        }
        val period = periodLabel(isPm, isArabic)
        return "%02d:%02d:%02d %s".format(Locale.US, h12, m, s, period)
    }

    /**
     * Parses a canonical `"HH:mm"` or `"HH:mm:ss"` string and formats it according to the active
     * 12h/24h preference and language. Returns the input unchanged if unparseable (e.g. `"--:--"`).
     */
    fun formatTime24String(
        time24: String,
        use24Hour: Boolean,
        isArabic: Boolean
    ): String {
        val trimmed = time24.trim()
        val parts = trimmed.split(":")
        val h = parts.getOrNull(0)?.toIntOrNull() ?: return time24
        val m = parts.getOrNull(1)?.toIntOrNull() ?: return time24
        if (h !in 0..23 || m !in 0..59) return time24
        val s = parts.getOrNull(2)?.toIntOrNull()
        return if (s != null && s in 0..59) {
            formatHourMinuteSeconds(h, m, s, use24Hour, isArabic)
        } else {
            formatHourMinute(h, m, use24Hour, isArabic)
        }
    }

    /**
     * Formats an epoch instant as a local clock time string inside [timeZone].
     */
    fun formatEpochTime(
        epochMs: Long,
        timeZone: TimeZone = TimeZone.getDefault(),
        use24Hour: Boolean,
        isArabic: Boolean,
        includeSeconds: Boolean = false
    ): String {
        val cal = Calendar.getInstance(timeZone).apply { timeInMillis = epochMs }
        val h = cal.get(Calendar.HOUR_OF_DAY)
        val m = cal.get(Calendar.MINUTE)
        return if (includeSeconds) {
            formatHourMinuteSeconds(h, m, cal.get(Calendar.SECOND), use24Hour, isArabic)
        } else {
            formatHourMinute(h, m, use24Hour, isArabic)
        }
    }

    /**
     * Formats an epoch instant as a combined date + time string inside [timeZone].
     */
    fun formatEpochDateTime(
        epochMs: Long,
        timeZone: TimeZone = TimeZone.getDefault(),
        use24Hour: Boolean,
        isArabic: Boolean,
        includeSeconds: Boolean = false
    ): String {
        if (epochMs <= 0L) return if (isArabic) "لم يُسجّل بعد" else "Not recorded yet"
        val cal = Calendar.getInstance(timeZone).apply { timeInMillis = epochMs }
        val year = cal.get(Calendar.YEAR)
        val monthIdx = cal.get(Calendar.MONTH).coerceIn(0, 11)
        val day = cal.get(Calendar.DAY_OF_MONTH)
        val datePart = if (isArabic) {
            "$day ${GREG_MONTHS_AR[monthIdx]} $year"
        } else {
            "$day ${GREG_MONTHS_EN[monthIdx]} $year"
        }
        val timePart = formatEpochTime(epochMs, timeZone, use24Hour, isArabic, includeSeconds)
        return "$datePart • $timePart"
    }

    /**
     * Formats a [LocalClockSnapshot] consistently using the active 12h/24h preference & language.
     */
    fun formatClockSnapshot(
        snapshot: LocalClockSnapshot,
        use24Hour: Boolean,
        isArabic: Boolean,
        includeSeconds: Boolean = true
    ): String = formatTime24String(
        time24 = if (includeSeconds) snapshot.cityTimeWithSeconds24 else snapshot.cityTime24,
        use24Hour = use24Hour,
        isArabic = isArabic
    )

    /**
     * Returns a live example string for the Settings UI (e.g. `03:30 مساءً`, `03:30 PM`, `15:30`).
     */
    fun sampleTime(use24Hour: Boolean, isArabic: Boolean): String =
        formatHourMinute(hour24 = 15, minute = 30, use24Hour = use24Hour, isArabic = isArabic)
}
