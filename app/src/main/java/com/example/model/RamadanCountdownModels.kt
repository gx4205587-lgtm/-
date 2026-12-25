package com.example.model

import androidx.annotation.Keep
import com.example.data.OfflinePrayerCalculator
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone

@Keep
data class RamadanCountdownInfo(
    val isRamadanNow: Boolean,
    val ramadanDayNumber: Int,
    val daysRemaining: Long,
    val hoursRemaining: Long,
    val minutesRemaining: Long,
    val targetStartMillis: Long,
    val targetStartIso: String,
    val targetGregorianAr: String,
    val targetGregorianEn: String,
    val targetHijriYear: Int,
    val targetHijriAr: String,
    val targetHijriEn: String,
    val isConfirmed: Boolean,
    val isAdminOverride: Boolean
)

/**
 * Pure calculator for the automatic Ramadan Countdown and Greeting state.
 * Uses the offline tabular Hijri calendar as an estimate until an admin enters/confirms
 * the official sighting date via Firestore app_config/global.
 */
object RamadanCountdownCalculator {

    private val ISO_REGEX = Regex("^[0-9]{4}-[0-9]{2}-[0-9]{2}$")
    private const val DAY_MS = 86_400_000L
    private const val HOUR_MS = 3_600_000L
    private const val MIN_MS = 60_000L

    fun isValidIsoDateOrEmpty(value: String): Boolean {
        val clean = value.trim()
        return clean.isEmpty() || (ISO_REGEX.matches(clean) && parseIsoDate(clean, TimeZone.getTimeZone("UTC")) != null)
    }

    fun parseIsoDate(iso: String, tz: TimeZone): Calendar? {
        val clean = iso.trim()
        if (!ISO_REGEX.matches(clean)) return null
        val parts = clean.split("-")
        val y = parts[0].toIntOrNull() ?: return null
        val m = parts[1].toIntOrNull() ?: return null
        val d = parts[2].toIntOrNull() ?: return null
        if (m !in 1..12 || d !in 1..31) return null
        return runCatching {
            Calendar.getInstance(tz).apply {
                isLenient = false
                set(y, m - 1, d, 0, 0, 0)
                set(Calendar.MILLISECOND, 0)
                timeInMillis // force validation
            }
        }.getOrNull()
    }

    fun shiftIsoDate(iso: String, deltaDays: Int): String {
        val utc = TimeZone.getTimeZone("UTC")
        val cal = parseIsoDate(iso, utc) ?: return iso
        cal.add(Calendar.DAY_OF_YEAR, deltaDays)
        return formatIso(cal, utc)
    }

    fun formatIso(cal: Calendar, tz: TimeZone): String =
        SimpleDateFormat("yyyy-MM-dd", Locale.US).apply { timeZone = tz }.format(cal.time)

    fun calculate(
        nowMillis: Long = System.currentTimeMillis(),
        timeZoneId: String? = null,
        adminStartDateIso: String = "",
        adminEndDateIso: String = "",
        adminConfirmed: Boolean = false
    ): RamadanCountdownInfo {
        val tz = OfflinePrayerCalculator.resolveTimeZone(timeZoneId)
        val gregFmtAr = SimpleDateFormat("d MMMM yyyy", Locale.forLanguageTag("ar")).apply { timeZone = tz }
        val gregFmtEn = SimpleDateFormat("d MMMM yyyy", Locale.US).apply { timeZone = tz }

        // 1) Try admin-supplied start date first (if still upcoming or currently active)
        val overrideStart = parseIsoDate(adminStartDateIso, tz)
        if (overrideStart != null) {
            val parsedEnd = parseIsoDate(adminEndDateIso, tz)
            val overrideEnd = if (parsedEnd != null && parsedEnd.timeInMillis > overrideStart.timeInMillis) {
                (parsedEnd.clone() as Calendar).apply { add(Calendar.DAY_OF_YEAR, 1) } // inclusive end date
            } else {
                (overrideStart.clone() as Calendar).apply { add(Calendar.DAY_OF_YEAR, 30) }
            }

            if (nowMillis < overrideEnd.timeInMillis) {
                val (_, hijriTriple) = OfflinePrayerCalculator.approximateHijriWithMonth(overrideStart)
                val hYear = hijriTriple.third.toIntOrNull() ?: 1448
                val isNow = nowMillis >= overrideStart.timeInMillis
                val dayNum = if (isNow) {
                    (((nowMillis - overrideStart.timeInMillis) / DAY_MS).toInt() + 1).coerceIn(1, 30)
                } else 0
                val diffMs = (overrideStart.timeInMillis - nowMillis).coerceAtLeast(0L)
                val days = diffMs / DAY_MS
                val hours = (diffMs % DAY_MS) / HOUR_MS
                val mins = (diffMs % HOUR_MS) / MIN_MS

                return RamadanCountdownInfo(
                    isRamadanNow = isNow,
                    ramadanDayNumber = dayNum,
                    daysRemaining = days,
                    hoursRemaining = hours,
                    minutesRemaining = mins,
                    targetStartMillis = overrideStart.timeInMillis,
                    targetStartIso = formatIso(overrideStart, tz),
                    targetGregorianAr = gregFmtAr.format(overrideStart.time),
                    targetGregorianEn = gregFmtEn.format(overrideStart.time),
                    targetHijriYear = hYear,
                    targetHijriAr = "1 رمضان $hYear هـ",
                    targetHijriEn = "1 Ramadan $hYear AH",
                    isConfirmed = adminConfirmed,
                    isAdminOverride = true
                )
            }
        }

        // 2) Automatic offline Hijri calendar fallback (always marked as ESTIMATED)
        val todayCal = Calendar.getInstance(tz).apply {
            timeInMillis = nowMillis
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val (todayHijriMonth, todayHijriTriple) = OfflinePrayerCalculator.approximateHijriWithMonth(todayCal)
        if (todayHijriMonth == 9) {
            val todayDay = todayHijriTriple.first.toIntOrNull()?.coerceIn(1, 30) ?: 1
            val hYear = todayHijriTriple.third.toIntOrNull() ?: 1448
            val startCal = (todayCal.clone() as Calendar).apply { add(Calendar.DAY_OF_YEAR, -(todayDay - 1)) }
            return RamadanCountdownInfo(
                isRamadanNow = true,
                ramadanDayNumber = todayDay,
                daysRemaining = 0L,
                hoursRemaining = 0L,
                minutesRemaining = 0L,
                targetStartMillis = startCal.timeInMillis,
                targetStartIso = formatIso(startCal, tz),
                targetGregorianAr = gregFmtAr.format(startCal.time),
                targetGregorianEn = gregFmtEn.format(startCal.time),
                targetHijriYear = hYear,
                targetHijriAr = "1 رمضان $hYear هـ",
                targetHijriEn = "1 Ramadan $hYear AH",
                isConfirmed = false,
                isAdminOverride = false
            )
        }

        // Find next 1st of Ramadan (Hijri month 9, day 1)
        val probe = todayCal.clone() as Calendar
        var targetCal: Calendar? = null
        var targetYear = todayHijriTriple.third.toIntOrNull() ?: 1448
        for (offset in 1..380) {
            probe.add(Calendar.DAY_OF_YEAR, 1)
            val (hMonth, hTriple) = OfflinePrayerCalculator.approximateHijriWithMonth(probe)
            if (hMonth == 9 && hTriple.first.toIntOrNull() == 1) {
                targetCal = probe.clone() as Calendar
                targetYear = hTriple.third.toIntOrNull() ?: targetYear
                break
            }
        }
        val resolvedTarget = targetCal ?: (todayCal.clone() as Calendar).apply { add(Calendar.DAY_OF_YEAR, 60) }
        val diffMs = (resolvedTarget.timeInMillis - nowMillis).coerceAtLeast(0L)
        val days = diffMs / DAY_MS
        val hours = (diffMs % DAY_MS) / HOUR_MS
        val mins = (diffMs % HOUR_MS) / MIN_MS

        return RamadanCountdownInfo(
            isRamadanNow = false,
            ramadanDayNumber = 0,
            daysRemaining = days,
            hoursRemaining = hours,
            minutesRemaining = mins,
            targetStartMillis = resolvedTarget.timeInMillis,
            targetStartIso = formatIso(resolvedTarget, tz),
            targetGregorianAr = gregFmtAr.format(resolvedTarget.time),
            targetGregorianEn = gregFmtEn.format(resolvedTarget.time),
            targetHijriYear = targetYear,
            targetHijriAr = "1 رمضان $targetYear هـ",
            targetHijriEn = "1 Ramadan $targetYear AH",
            isConfirmed = false,
            isAdminOverride = false
        )
    }
}
