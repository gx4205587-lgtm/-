package com.example.model

import androidx.annotation.Keep
import com.example.data.AsrMadhab
import com.example.data.OfflinePrayerCalculator
import com.example.data.PrayerCalcMethod
import com.squareup.moshi.JsonClass
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone

@Keep
@JsonClass(generateAdapter = true)
data class ImsakiyahDayRow(
    val dayNumber: Int,
    val gregorianIso: String,
    val gregorianShort: String,
    val weekdayAr: String,
    val weekdayEn: String,
    val imsak: String,
    val fajr: String,
    val sunrise: String,
    val dhuhr: String,
    val asr: String,
    val maghrib: String,
    val isha: String,
    val fastingDurationMinutes: Int,
    val isToday: Boolean,
    val isDstActive: Boolean,
    val utcOffsetLabel: String
)

@Keep
@JsonClass(generateAdapter = true)
data class ImsakiyahSchedule(
    val cityId: String,
    val cityNameAr: String,
    val cityNameEn: String,
    val countryAr: String,
    val countryEn: String,
    val countryCode: String,
    val latitude: Double,
    val longitude: Double,
    val timeZoneId: String,
    val hijriYear: Int,
    val methodId: String,
    val methodNameAr: String,
    val methodNameEn: String,
    val asrMadhabId: String,
    val highLatRuleId: String,
    val imsakMinutesBeforeFajr: Int,
    val fajrOffsetMinutes: Int,
    val maghribOffsetMinutes: Int,
    val isDateConfirmed: Boolean,
    val isAdminMethodApproved: Boolean,
    val adminMethodNoteAr: String,
    val adminMethodNoteEn: String,
    val startDateIso: String,
    val endDateIso: String,
    val generatedAtMillis: Long,
    val days: List<ImsakiyahDayRow>
) {
    val activeDayRow: ImsakiyahDayRow?
        get() = days.firstOrNull { it.isToday }
}

@Keep
data class ImsakiyahCountdown(
    val targetKey: String, // "imsak" | "iftar" | "ramadan_start"
    val labelAr: String,
    val labelEn: String,
    val targetTime24: String,
    val remainingSeconds: Long,
    val formattedHms: String,
    val fastingProgress: Float, // 0f..1f during fasting day
    val isFastingNow: Boolean,
    val currentDayNumber: Int, // 1..30 if today is in Ramadan, else 0
    val suhoorTime24: String,
    val iftarTime24: String,
    val fastingDurationMinutes: Int
)

object ImsakiyahCalculator {
    private val WEEKDAYS_AR = listOf("الأحد", "الإثنين", "الثلاثاء", "الأربعاء", "الخميس", "الجمعة", "السبت")
    private val WEEKDAYS_EN = listOf("Sun", "Mon", "Tue", "Wed", "Thu", "Fri", "Sat")

    private const val DAY_MS = 86_400_000L

    fun subtractMinutesFromTime24(time24: String, minutes: Int): String {
        val parts = time24.trim().split(":")
        val h = parts.getOrNull(0)?.toIntOrNull() ?: return time24
        val m = parts.getOrNull(1)?.toIntOrNull() ?: return time24
        val total = h * 60 + m - minutes
        val wrapped = ((total % 1440) + 1440) % 1440
        return "%02d:%02d".format(Locale.US, wrapped / 60, wrapped % 60)
    }

    fun computeFastingMinutes(fajr24: String, maghrib24: String): Int {
        val fSec = OfflinePrayerCalculator.parseTimeToSeconds(fajr24) ?: return 0
        val mSec = OfflinePrayerCalculator.parseTimeToSeconds(maghrib24) ?: return 0
        val diff = ((mSec - fSec) / 60L).toInt()
        return if (diff > 0) diff else diff + 1440
    }

    fun formatDuration(minutes: Int, isArabic: Boolean): String {
        val safe = minutes.coerceAtLeast(0)
        val h = safe / 60
        val m = safe % 60
        return if (isArabic) "${h} س ${m} د" else "${h}h ${m}m"
    }

    fun generateSchedule(
        city: WorldCity,
        settings: CityPrayerSettings,
        imsakMinutesBeforeFajr: Int = 10,
        adminStartDateIso: String = "",
        adminEndDateIso: String = "",
        adminConfirmed: Boolean = false,
        adminMethodApproved: Boolean = false,
        adminMethodNoteAr: String = "",
        adminMethodNoteEn: String = "",
        nowMillis: Long = System.currentTimeMillis()
    ): ImsakiyahSchedule {
        val safeImsakLead = imsakMinutesBeforeFajr.coerceIn(1, 40)
        val tz = OfflinePrayerCalculator.resolveTimeZone(city.timeZoneId)
        val ramadanInfo = RamadanCountdownCalculator.calculate(
            nowMillis = nowMillis,
            timeZoneId = city.timeZoneId,
            adminStartDateIso = adminStartDateIso,
            adminEndDateIso = adminEndDateIso,
            adminConfirmed = adminConfirmed
        )

        val startCal = RamadanCountdownCalculator.parseIsoDate(ramadanInfo.targetStartIso, tz)
            ?: Calendar.getInstance(tz).apply {
                timeInMillis = ramadanInfo.targetStartMillis
                set(Calendar.HOUR_OF_DAY, 0)
                set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }

        // Determine exact day count (29 or 30 if admin provided a valid end date, otherwise 30)
        val parsedEnd = RamadanCountdownCalculator.parseIsoDate(adminEndDateIso, tz)
        val totalDays = if (ramadanInfo.isAdminOverride && parsedEnd != null && parsedEnd.timeInMillis > startCal.timeInMillis) {
            val diffDays = ((parsedEnd.timeInMillis - startCal.timeInMillis) / DAY_MS).toInt() + 1
            diffDays.coerceIn(28, 31)
        } else {
            30
        }

        val todayCal = Calendar.getInstance(tz).apply { timeInMillis = nowMillis }
        val todayIso = RamadanCountdownCalculator.formatIso(todayCal, tz)
        val gregShortFmt = SimpleDateFormat("dd MMM", Locale.US).apply { timeZone = tz }

        val method = PrayerCalcMethod.fromId(settings.calcMethodId)
        val madhab = AsrMadhab.fromId(settings.asrMadhabId)
        val highLat = HighLatitudeRule.fromId(settings.highLatRuleId)

        val cursor = startCal.clone() as Calendar
        val rows = (1..totalDays).map { dayNum ->
            val y = cursor.get(Calendar.YEAR)
            val m0 = cursor.get(Calendar.MONTH)
            val d = cursor.get(Calendar.DAY_OF_MONTH)
            val iso = RamadanCountdownCalculator.formatIso(cursor, tz)
            val dowIdx = (cursor.get(Calendar.DAY_OF_WEEK) - 1).coerceIn(0, 6)

            val times = OfflinePrayerCalculator.calculateForCity(
                city = city,
                settings = settings,
                year = y,
                month0Based = m0,
                dayOfMonth = d
            )
            val imsak = subtractMinutesFromTime24(times.fajr, safeImsakLead)
            val fastingMin = computeFastingMinutes(times.fajr, times.maghrib)

            val row = ImsakiyahDayRow(
                dayNumber = dayNum,
                gregorianIso = iso,
                gregorianShort = gregShortFmt.format(cursor.time),
                weekdayAr = WEEKDAYS_AR[dowIdx],
                weekdayEn = WEEKDAYS_EN[dowIdx],
                imsak = imsak,
                fajr = times.fajr,
                sunrise = times.sunrise,
                dhuhr = times.dhuhr,
                asr = times.asr,
                maghrib = times.maghrib,
                isha = times.isha,
                fastingDurationMinutes = fastingMin,
                isToday = (iso == todayIso),
                isDstActive = times.isDstActive,
                utcOffsetLabel = times.utcOffsetLabel
            )
            cursor.add(Calendar.DAY_OF_YEAR, 1)
            row
        }

        return ImsakiyahSchedule(
            cityId = city.id,
            cityNameAr = city.nameAr,
            cityNameEn = city.nameEn,
            countryAr = city.countryAr,
            countryEn = city.countryEn,
            countryCode = city.countryCode,
            latitude = city.latitude,
            longitude = city.longitude,
            timeZoneId = tz.id,
            hijriYear = ramadanInfo.targetHijriYear,
            methodId = method.id,
            methodNameAr = method.nameAr,
            methodNameEn = method.nameEn,
            asrMadhabId = madhab.id,
            highLatRuleId = highLat.id,
            imsakMinutesBeforeFajr = safeImsakLead,
            fajrOffsetMinutes = settings.fajrOffset,
            maghribOffsetMinutes = settings.maghribOffset,
            isDateConfirmed = ramadanInfo.isConfirmed,
            isAdminMethodApproved = adminMethodApproved,
            adminMethodNoteAr = adminMethodNoteAr,
            adminMethodNoteEn = adminMethodNoteEn,
            startDateIso = rows.firstOrNull()?.gregorianIso ?: ramadanInfo.targetStartIso,
            endDateIso = rows.lastOrNull()?.gregorianIso ?: ramadanInfo.targetStartIso,
            generatedAtMillis = nowMillis,
            days = rows
        )
    }

    fun computeLiveCountdown(
        schedule: ImsakiyahSchedule,
        nowMillis: Long = System.currentTimeMillis()
    ): ImsakiyahCountdown {
        val tz = OfflinePrayerCalculator.resolveTimeZone(schedule.timeZoneId)
        val firstDay = schedule.days.firstOrNull()
        val todayRow = schedule.activeDayRow

        // Before Ramadan starts: countdown to Day 1 Imsak
        if (todayRow == null) {
            val reference = firstDay ?: return ImsakiyahCountdown(
                targetKey = "ramadan_start",
                labelAr = "بداية رمضان",
                labelEn = "Ramadan Start",
                targetTime24 = "--:--",
                remainingSeconds = 0L,
                formattedHms = "00:00:00",
                fastingProgress = 0f,
                isFastingNow = false,
                currentDayNumber = 0,
                suhoorTime24 = "--:--",
                iftarTime24 = "--:--",
                fastingDurationMinutes = 0
            )
            val startCal = RamadanCountdownCalculator.parseIsoDate(reference.gregorianIso, tz)
            val imsakSec = OfflinePrayerCalculator.parseTimeToSeconds(reference.imsak) ?: (5 * 3600L)
            val targetMs = (startCal?.timeInMillis ?: nowMillis) + imsakSec * 1000L
            val diffSec = ((targetMs - nowMillis) / 1000L).coerceAtLeast(0L)
            val days = diffSec / 86_400L
            val remSec = diffSec % 86_400L
            val hms = if (days > 0) {
                "${days}d ${OfflinePrayerCalculator.formatSecondsHms(remSec)}"
            } else {
                OfflinePrayerCalculator.formatSecondsHms(remSec)
            }
            return ImsakiyahCountdown(
                targetKey = "ramadan_start",
                labelAr = "حتى إمساك اليوم الأول",
                labelEn = "Until Day 1 Imsak",
                targetTime24 = reference.imsak,
                remainingSeconds = diffSec,
                formattedHms = hms,
                fastingProgress = 0f,
                isFastingNow = false,
                currentDayNumber = 0,
                suhoorTime24 = reference.imsak,
                iftarTime24 = reference.maghrib,
                fastingDurationMinutes = reference.fastingDurationMinutes
            )
        }

        // Today IS a day of Ramadan
        val nowCal = Calendar.getInstance(tz).apply { timeInMillis = nowMillis }
        val nowSec = nowCal.get(Calendar.HOUR_OF_DAY) * 3600L +
            nowCal.get(Calendar.MINUTE) * 60L +
            nowCal.get(Calendar.SECOND)

        val imsakSec = OfflinePrayerCalculator.parseTimeToSeconds(todayRow.imsak) ?: (4 * 3600L + 30 * 60L)
        val fajrSec = OfflinePrayerCalculator.parseTimeToSeconds(todayRow.fajr) ?: (4 * 3600L + 40 * 60L)
        val maghribSec = OfflinePrayerCalculator.parseTimeToSeconds(todayRow.maghrib) ?: (18 * 3600L)

        return when {
            nowSec < imsakSec -> {
                val diff = (imsakSec - nowSec).coerceAtLeast(0L)
                ImsakiyahCountdown(
                    targetKey = "imsak",
                    labelAr = "المتبقي للإمساك (نهاية السحور)",
                    labelEn = "Remaining to Imsak (Suhoor)",
                    targetTime24 = todayRow.imsak,
                    remainingSeconds = diff,
                    formattedHms = OfflinePrayerCalculator.formatSecondsHms(diff),
                    fastingProgress = 0f,
                    isFastingNow = false,
                    currentDayNumber = todayRow.dayNumber,
                    suhoorTime24 = todayRow.imsak,
                    iftarTime24 = todayRow.maghrib,
                    fastingDurationMinutes = todayRow.fastingDurationMinutes
                )
            }
            nowSec < maghribSec -> {
                val diff = (maghribSec - nowSec).coerceAtLeast(0L)
                val totalFastSec = (maghribSec - fajrSec).coerceAtLeast(1L)
                val elapsedSec = (nowSec - fajrSec).coerceIn(0L, totalFastSec)
                ImsakiyahCountdown(
                    targetKey = "iftar",
                    labelAr = "المتبقي للإفطار (أذان المغرب)",
                    labelEn = "Remaining to Iftar (Maghrib)",
                    targetTime24 = todayRow.maghrib,
                    remainingSeconds = diff,
                    formattedHms = OfflinePrayerCalculator.formatSecondsHms(diff),
                    fastingProgress = elapsedSec.toFloat() / totalFastSec.toFloat(),
                    isFastingNow = true,
                    currentDayNumber = todayRow.dayNumber,
                    suhoorTime24 = todayRow.imsak,
                    iftarTime24 = todayRow.maghrib,
                    fastingDurationMinutes = todayRow.fastingDurationMinutes
                )
            }
            else -> {
                val tomorrowRow = schedule.days.firstOrNull { it.dayNumber == todayRow.dayNumber + 1 } ?: todayRow
                val nextImsakSec = OfflinePrayerCalculator.parseTimeToSeconds(tomorrowRow.imsak) ?: imsakSec
                val diff = (86_400L - nowSec) + nextImsakSec
                ImsakiyahCountdown(
                    targetKey = "imsak",
                    labelAr = "المتبقي لإمساك الغد",
                    labelEn = "Remaining to Tomorrow's Imsak",
                    targetTime24 = tomorrowRow.imsak,
                    remainingSeconds = diff,
                    formattedHms = OfflinePrayerCalculator.formatSecondsHms(diff),
                    fastingProgress = 1f,
                    isFastingNow = false,
                    currentDayNumber = todayRow.dayNumber,
                    suhoorTime24 = tomorrowRow.imsak,
                    iftarTime24 = todayRow.maghrib,
                    fastingDurationMinutes = tomorrowRow.fastingDurationMinutes
                )
            }
        }
    }

    /**
     * Checks if admin has approved a specific method that differs from current city method.
     */
    fun isValidMethodId(methodId: String): Boolean =
        methodId.isEmpty() || methodId in CityValidator.VALID_CALC_METHODS
}
