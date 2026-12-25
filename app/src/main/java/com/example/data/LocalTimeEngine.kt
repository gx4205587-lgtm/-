package com.example.data

import android.content.Context
import android.provider.Settings
import android.util.Log
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import kotlin.math.abs

data class HijriDateResult(
    val day: Int,
    val month: Int,
    val year: Int,
    val monthAr: String,
    val monthEn: String,
    val isOffsetApplied: Boolean,
    val offsetDays: Int
) {
    fun formattedAr(): String = "$day $monthAr $year هـ"
    fun formattedEn(): String = "$day $monthEn $year AH"
}

data class ClockHealthStatus(
    val isSuspicious: Boolean = false,
    val reasonCode: String = "ok",
    val warningAr: String = "",
    val warningEn: String = "",
    val autoTimeEnabled: Boolean = true
)

data class LocalClockSnapshot(
    val epochMillis: Long,
    val cityTimeZoneId: String,
    val deviceTimeZoneId: String,
    val cityUtcOffsetLabel: String,
    val deviceUtcOffsetLabel: String,
    val isTimeZoneMismatch: Boolean,
    val isCityDstActive: Boolean,
    val cityTime24: String,
    val cityTime12Ar: String,
    val cityTime12En: String,
    val cityTimeWithSeconds24: String,
    val gregorianIso: String,
    val gregorianDisplayAr: String,
    val gregorianDisplayEn: String,
    val weekdayAr: String,
    val weekdayEn: String,
    val hijri: HijriDateResult,
    val clockHealth: ClockHealthStatus
)

/**
 * Single source of truth for offline-first local date, time, IANA timezone, DST,
 * Umm al-Qura Hijri calculation, and device clock sanity checking.
 *
 * CRITICAL GUARANTEE:
 * - ALWAYS derives "now" and "today" directly from the device's local clock (`System.currentTimeMillis()`).
 * - NEVER substitutes a last-synced Firebase timestamp or cached API date as "today".
 * - Works 100% offline including airplane mode, reboot, timezone shifts, and DST changes.
 */
object LocalTimeEngine {
    private const val TAG = "LocalTimeEngine"
    const val MIN_SANE_YEAR = 2025
    const val MAX_SANE_YEAR = 2045
    const val MAX_BACKWARD_JUMP_MS = 12L * 60L * 60L * 1000L // 12 hours

    private val VALID_TZ_IDS: Set<String> by lazy { TimeZone.getAvailableIDs().toSet() }

    private val GREG_MONTHS_AR = listOf(
        "يناير", "فبراير", "مارس", "أبريل", "مايو", "يونيو",
        "يوليو", "أغسطس", "سبتمبر", "أكتوبر", "نوفمبر", "ديسمبر"
    )
    private val GREG_MONTHS_EN = listOf(
        "January", "February", "March", "April", "May", "June",
        "July", "August", "September", "October", "November", "December"
    )
    private val WEEKDAYS_AR = listOf(
        "الأحد", "الإثنين", "الثلاثاء", "الأربعاء", "الخميس", "الجمعة", "السبت"
    )
    private val WEEKDAYS_EN = listOf(
        "Sunday", "Monday", "Tuesday", "Wednesday", "Thursday", "Friday", "Saturday"
    )

    private val HIJRI_MONTHS_AR = listOf(
        "محرم", "صفر", "ربيع الأول", "ربيع الآخر", "جمادى الأولى", "جمادى الآخرة",
        "رجب", "شعبان", "رمضان", "شوال", "ذو القعدة", "ذو الحجة"
    )
    private val HIJRI_MONTHS_EN = listOf(
        "Muharram", "Safar", "Rabi' al-Awwal", "Rabi' al-Thani", "Jumada al-Ula", "Jumada al-Akhirah",
        "Rajab", "Sha'ban", "Ramadan", "Shawwal", "Dhu al-Qi'dah", "Dhu al-Hijjah"
    )

    fun isValidIanaZone(timeZoneId: String?): Boolean {
        if (timeZoneId.isNullOrBlank()) return false
        return timeZoneId.trim() in VALID_TZ_IDS
    }

    /**
     * Resolves an IANA timezone ID using the device's ICU/tzdb database with full DST support.
     * Falls back safely to the device's current timezone if the ID is missing or unknown.
     */
    fun resolveTimeZone(timeZoneId: String?): TimeZone {
        val clean = timeZoneId?.trim().orEmpty()
        if (clean.isEmpty()) return TimeZone.getDefault()
        val tz = TimeZone.getTimeZone(clean)
        return if (tz.id == "GMT" && !clean.equals("GMT", ignoreCase = true) && !clean.equals("UTC", ignoreCase = true)) {
            runCatching { Log.w(TAG, "Unknown IANA timezone '$clean', falling back to device default") }
            TimeZone.getDefault()
        } else {
            tz
        }
    }

    fun formatUtcOffset(offsetMillis: Int): String {
        val totalMin = offsetMillis / 60_000
        val sign = if (totalMin >= 0) "+" else "-"
        val absMin = abs(totalMin)
        val h = absMin / 60
        val m = absMin % 60
        return if (m == 0) "UTC$sign$h" else "UTC$sign$h:${"%02d".format(Locale.US, m)}"
    }

    /**
     * Formats an epoch instant as YYYY-MM-DD inside the specified IANA timezone.
     */
    fun todayIsoInTimeZone(timeZoneId: String? = null, nowMillis: Long = System.currentTimeMillis()): String {
        val tz = resolveTimeZone(timeZoneId)
        return SimpleDateFormat("yyyy-MM-dd", Locale.US).apply {
            timeZone = tz
        }.format(Date(nowMillis))
    }

    /**
     * Computes Hijri date locally for a Gregorian calendar date in the target city's timezone.
     * Uses Android's built-in ICU Umm al-Qura calendar (`android.icu.util.IslamicCalendar`) when available,
     * with a deterministic pure-JVM Kuwaity astronomical fallback for unit tests.
     */
    fun computeHijri(
        calendar: Calendar,
        dayOffset: Int = 0
    ): HijriDateResult {
        val safeOffset = dayOffset.coerceIn(-2, 2)
        val adjusted = (calendar.clone() as Calendar).apply {
            if (safeOffset != 0) add(Calendar.DAY_OF_MONTH, safeOffset)
        }

        // Try Android ICU Umm al-Qura calendar first (accurate offline on API 24+)
        val icuResult = runCatching {
            val islamic = android.icu.util.IslamicCalendar()
            islamic.calculationType = android.icu.util.IslamicCalendar.CalculationType.ISLAMIC_UMALQURA
            // Compute from exact UTC midday of the target local date to prevent boundary jitter
            val utcCal = android.icu.util.GregorianCalendar(
                android.icu.util.TimeZone.getTimeZone("UTC")
            ).apply {
                set(
                    adjusted.get(Calendar.YEAR),
                    adjusted.get(Calendar.MONTH),
                    adjusted.get(Calendar.DAY_OF_MONTH),
                    12, 0, 0
                )
            }
            islamic.timeZone = android.icu.util.TimeZone.getTimeZone("UTC")
            islamic.timeInMillis = utcCal.timeInMillis
            val hYear = islamic.get(android.icu.util.Calendar.YEAR)
            val hMonth = (islamic.get(android.icu.util.Calendar.MONTH) + 1).coerceIn(1, 12)
            val hDay = islamic.get(android.icu.util.Calendar.DAY_OF_MONTH).coerceIn(1, 30)
            Triple(hDay, hMonth, hYear)
        }.getOrNull()

        val (hDay, hMonth, hYear) = icuResult ?: fallbackTabularHijri(adjusted)
        return HijriDateResult(
            day = hDay,
            month = hMonth,
            year = hYear,
            monthAr = HIJRI_MONTHS_AR[hMonth - 1],
            monthEn = HIJRI_MONTHS_EN[hMonth - 1],
            isOffsetApplied = safeOffset != 0,
            offsetDays = safeOffset
        )
    }

    private fun fallbackTabularHijri(cal: Calendar): Triple<Int, Int, Int> {
        val (month, triple) = OfflinePrayerCalculator.approximateHijriWithMonthRaw(cal)
        val day = triple.first.toIntOrNull()?.coerceIn(1, 30) ?: 1
        val year = triple.third.toIntOrNull() ?: 1448
        return Triple(day, month.coerceIn(1, 12), year)
    }

    fun isAutoTimeEnabled(context: Context): Boolean = runCatching {
        Settings.Global.getInt(context.contentResolver, Settings.Global.AUTO_TIME, 1) == 1
    }.getOrDefault(true)

    /**
     * Checks device clock health without modifying the device clock and without replacing "today".
     */
    fun checkClockHealth(
        nowMillis: Long = System.currentTimeMillis(),
        timeZoneId: String? = null,
        lastKnownValidEpochMillis: Long = 0L,
        autoTimeEnabled: Boolean = true
    ): ClockHealthStatus {
        val tz = resolveTimeZone(timeZoneId)
        val cal = Calendar.getInstance(tz).apply { timeInMillis = nowMillis }
        val year = cal.get(Calendar.YEAR)

        if (year < MIN_SANE_YEAR || year > MAX_SANE_YEAR) {
            return ClockHealthStatus(
                isSuspicious = true,
                reasonCode = "invalid_year",
                warningAr = "تاريخ الهاتف يبدو غير صحيح ($year). اضبط التاريخ والوقت من إعدادات الجهاز لضمان دقة المواقيت.",
                warningEn = "Device date looks incorrect ($year). Please adjust Date & Time in system settings for accurate prayer times.",
                autoTimeEnabled = autoTimeEnabled
            )
        }

        if (lastKnownValidEpochMillis > 0L && nowMillis + MAX_BACKWARD_JUMP_MS < lastKnownValidEpochMillis) {
            return ClockHealthStatus(
                isSuspicious = true,
                reasonCode = "clock_jumped_backward",
                warningAr = "تم اكتشاف رجوع ساعة الجهاز إلى تاريخ سابق. تحقق من ضبط التاريخ والوقت التلقائي.",
                warningEn = "Device clock appears to have jumped backward. Please check automatic date & time settings.",
                autoTimeEnabled = autoTimeEnabled
            )
        }

        if (!autoTimeEnabled) {
            return ClockHealthStatus(
                isSuspicious = true,
                reasonCode = "auto_time_disabled",
                warningAr = "الضبط التلقائي للوقت متوقف في جهازك؛ يُفضّل تفعيله لضمان دقة مواقيت الصلاة والتاريخ.",
                warningEn = "Automatic date & time is disabled on your device; enable it for accurate prayer times.",
                autoTimeEnabled = false
            )
        }

        return ClockHealthStatus(isSuspicious = false, reasonCode = "ok", autoTimeEnabled = true)
    }

    /**
     * Builds a complete live snapshot using strictly the device clock + selected city's IANA timezone.
     */
    fun buildSnapshot(
        cityTimeZoneId: String?,
        hijriDayOffset: Int = 0,
        nowMillis: Long = System.currentTimeMillis(),
        lastKnownValidEpochMillis: Long = 0L,
        autoTimeEnabled: Boolean = true
    ): LocalClockSnapshot {
        val cityTz = resolveTimeZone(cityTimeZoneId)
        val deviceTz = TimeZone.getDefault()

        val cityOffsetMs = cityTz.getOffset(nowMillis)
        val deviceOffsetMs = deviceTz.getOffset(nowMillis)
        val isMismatch = cityOffsetMs != deviceOffsetMs

        val cal = Calendar.getInstance(cityTz).apply { timeInMillis = nowMillis }
        val hour24 = cal.get(Calendar.HOUR_OF_DAY)
        val min = cal.get(Calendar.MINUTE)
        val sec = cal.get(Calendar.SECOND)
        val day = cal.get(Calendar.DAY_OF_MONTH)
        val monthIdx = cal.get(Calendar.MONTH).coerceIn(0, 11)
        val year = cal.get(Calendar.YEAR)
        val dowIdx = (cal.get(Calendar.DAY_OF_WEEK) - 1).coerceIn(0, 6)

        val time24 = TimeDateFormatter.formatHourMinute(hour24, min, use24Hour = true, isArabic = false)
        val timeSec24 = TimeDateFormatter.formatHourMinuteSeconds(hour24, min, sec, use24Hour = true, isArabic = false)
        val time12Ar = TimeDateFormatter.formatHourMinute(hour24, min, use24Hour = false, isArabic = true)
        val time12En = TimeDateFormatter.formatHourMinute(hour24, min, use24Hour = false, isArabic = false)

        val gregIso = "%04d-%02d-%02d".format(Locale.US, year, monthIdx + 1, day)
        val gregAr = "${WEEKDAYS_AR[dowIdx]}، $day ${GREG_MONTHS_AR[monthIdx]} $year"
        val gregEn = "${WEEKDAYS_EN[dowIdx]}, $day ${GREG_MONTHS_EN[monthIdx]} $year"

        val hijri = computeHijri(cal, hijriDayOffset)
        val health = checkClockHealth(
            nowMillis = nowMillis,
            timeZoneId = cityTz.id,
            lastKnownValidEpochMillis = lastKnownValidEpochMillis,
            autoTimeEnabled = autoTimeEnabled
        )

        return LocalClockSnapshot(
            epochMillis = nowMillis,
            cityTimeZoneId = cityTz.id,
            deviceTimeZoneId = deviceTz.id,
            cityUtcOffsetLabel = formatUtcOffset(cityOffsetMs),
            deviceUtcOffsetLabel = formatUtcOffset(deviceOffsetMs),
            isTimeZoneMismatch = isMismatch,
            isCityDstActive = cityTz.inDaylightTime(Date(nowMillis)),
            cityTime24 = time24,
            cityTime12Ar = time12Ar,
            cityTime12En = time12En,
            cityTimeWithSeconds24 = timeSec24,
            gregorianIso = gregIso,
            gregorianDisplayAr = gregAr,
            gregorianDisplayEn = gregEn,
            weekdayAr = WEEKDAYS_AR[dowIdx],
            weekdayEn = WEEKDAYS_EN[dowIdx],
            hijri = hijri,
            clockHealth = health
        )
    }
}
