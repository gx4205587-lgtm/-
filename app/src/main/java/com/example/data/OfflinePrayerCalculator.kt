package com.example.data

import com.example.model.CityPrayerSettings
import com.example.model.HighLatitudeRule
import com.example.model.NextPrayerCountdown
import com.example.model.PrayerDaySchedule
import com.example.model.PrayerTimesData
import com.example.model.WorldCity
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone
import kotlin.math.abs
import kotlin.math.acos
import kotlin.math.asin
import kotlin.math.atan
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.math.tan

enum class PrayerCalcMethod(
    val id: String,
    val nameAr: String,
    val nameEn: String,
    val aladhanId: Int,
    val fajrAngle: Double,
    val ishaAngle: Double? = null,
    val ishaOffsetMinutes: Int? = null,
    val maghribAngle: Double? = null,
    val ramadanIshaOffsetMinutes: Int? = null,
    val summaryEn: String = ""
) {
    MAKKAH("makkah", "أم القرى (مكة)", "Umm al-Qura (Makkah)", 4, 18.5, ishaOffsetMinutes = 90, ramadanIshaOffsetMinutes = 120, summaryEn = "Fajr 18.5°, Isha +90m (+120m Ramadan)"),
    MWL("mwl", "رابطة العالم الإسلامي", "Muslim World League", 3, 18.0, ishaAngle = 17.0, summaryEn = "Fajr 18.0°, Isha 17.0°"),
    EGYPT("egypt", "الهيئة المصرية العامة", "Egyptian Survey Authority", 5, 19.5, ishaAngle = 17.5, summaryEn = "Fajr 19.5°, Isha 17.5°"),
    ISNA("isna", "أمريكا الشمالية (ISNA)", "ISNA (North America)", 2, 15.0, ishaAngle = 15.0, summaryEn = "Fajr 15.0°, Isha 15.0°"),
    KARACHI("karachi", "جامعة العلوم الإسلامية (كراتشي)", "Karachi University", 1, 18.0, ishaAngle = 18.0, summaryEn = "Fajr 18.0°, Isha 18.0°"),
    DUBAI("dubai", "هيئة دبي / الإمارات", "Dubai / UAE", 16, 18.2, ishaAngle = 18.2, summaryEn = "Fajr 18.2°, Isha 18.2°"),
    QATAR("qatar", "دار التقويم القطري", "Qatar Calendar House", 10, 18.0, ishaOffsetMinutes = 90, summaryEn = "Fajr 18.0°, Isha +90m"),
    KUWAIT("kuwait", "الكويت", "Kuwait", 9, 18.0, ishaAngle = 17.5, summaryEn = "Fajr 18.0°, Isha 17.5°"),
    JORDAN("jordan", "أوقاف الأردن وفلسطين", "Jordan Awqaf", 23, 18.0, ishaAngle = 18.0, summaryEn = "Fajr 18.0°, Isha 18.0°"),
    DIYANET("diyanet", "رئاسة الشؤون الدينية (تركيا)", "Diyanet (Turkey)", 13, 18.0, ishaAngle = 17.0, summaryEn = "Fajr 18.0°, Isha 17.0°"),
    SINGAPORE("singapore", "سنغافورة / ماليزيا / إندونيسيا", "Singapore / JAKIM / Kemenag", 11, 20.0, ishaAngle = 18.0, summaryEn = "Fajr 20.0°, Isha 18.0°"),
    ALGERIA("algeria", "الجزائر (وزارة الشؤون الدينية)", "Algeria", 19, 18.0, ishaAngle = 17.0, summaryEn = "Fajr 18.0°, Isha 17.0°"),
    MOROCCO("morocco", "المغرب (وزارة الأوقاف)", "Morocco", 21, 19.0, ishaAngle = 17.0, summaryEn = "Fajr 19.0°, Isha 17.0°"),
    TUNISIA("tunisia", "تونس", "Tunisia", 18, 18.0, ishaAngle = 18.0, summaryEn = "Fajr 18.0°, Isha 18.0°"),
    UOIF("uoif", "فرنسا (UOIF)", "France (UOIF)", 12, 12.0, ishaAngle = 12.0, summaryEn = "Fajr 12.0°, Isha 12.0°"),
    TEHRAN("tehran", "معهد الجيوفيزياء (طهران)", "Tehran Geophysics", 7, 17.7, ishaAngle = 14.0, maghribAngle = 4.5, summaryEn = "Fajr 17.7°, Maghrib 4.5°, Isha 14.0°");

    companion object {
        fun fromId(id: String): PrayerCalcMethod = entries.firstOrNull { it.id == id } ?: MAKKAH
    }
}

enum class AsrMadhab(
    val id: String,
    val nameAr: String,
    val nameEn: String,
    val shadowFactor: Double,
    val aladhanSchool: Int
) {
    SHAFI("shafi", "الجمهور (الشافعي/المالكي/الحنبلي)", "Standard (Shafi'i)", 1.0, 0),
    HANAFI("hanafi", "الحنفي", "Hanafi", 2.0, 1);

    companion object {
        fun fromId(id: String): AsrMadhab = entries.firstOrNull { it.id == id } ?: SHAFI
    }
}

/**
 * High-accuracy offline astronomical prayer-time calculator based on NOAA / Jean Meeus solar equations.
 * Supports:
 * - 16 global calculation methods (including Umm al-Qura Ramadan +120m rule)
 * - Shafi'i / Hanafi Asr shadow factors
 * - High-latitude adjustment rules (Angle-based, Middle of Night, One-Seventh, None, Auto)
 * - Exact IANA TimeZone & DST resolution per target date
 * - Per-city manual minute adjustments
 * - Monthly prayer schedule generation & live second-precision countdown
 */
object OfflinePrayerCalculator {

    private val MONTHS_AR = listOf(
        "محرم", "صفر", "ربيع الأول", "ربيع الآخر", "جمادى الأولى", "جمادى الآخرة",
        "رجب", "شعبان", "رمضان", "شوال", "ذو القعدة", "ذو الحجة"
    )
    private val MONTHS_EN = listOf(
        "Muharram", "Safar", "Rabi al-Awwal", "Rabi al-Thani", "Jumada al-Ula", "Jumada al-Akhirah",
        "Rajab", "Sha'ban", "Ramadan", "Shawwal", "Dhu al-Qi'dah", "Dhu al-Hijjah"
    )
    private val WEEKDAYS_AR = listOf("الأحد", "الإثنين", "الثلاثاء", "الأربعاء", "الخميس", "الجمعة", "السبت")
    private val WEEKDAYS_EN = listOf("Sun", "Mon", "Tue", "Wed", "Thu", "Fri", "Sat")

    private fun degToRad(d: Double) = Math.toRadians(d)
    private fun radToDeg(r: Double) = Math.toDegrees(r)

    private fun fixAngle(a: Double): Double {
        var r = a % 360.0
        if (r < 0.0) r += 360.0
        return r
    }

    private fun fixHour(h: Double): Double {
        var r = h % 24.0
        if (r < 0.0) r += 24.0
        return r
    }

    private fun julianDay(year: Int, month: Int, day: Int): Double {
        var y = year
        var m = month
        if (m <= 2) {
            y -= 1
            m += 12
        }
        val a = floor(y / 100.0)
        val b = 2 - a + floor(a / 4.0)
        return floor(365.25 * (y + 4716)) + floor(30.6001 * (m + 1)) + day + b - 1524.5
    }

    private fun sunPosition(jd: Double): Pair<Double, Double> {
        val d = jd - 2451545.0
        val g = fixAngle(357.529 + 0.98560028 * d)
        val q = fixAngle(280.459 + 0.98564736 * d)
        val l = fixAngle(q + 1.915 * sin(degToRad(g)) + 0.020 * sin(degToRad(2.0 * g)))
        val e = 23.439 - 0.00000036 * d
        val ra = radToDeg(atan2(cos(degToRad(e)) * sin(degToRad(l)), cos(degToRad(l)))) / 15.0
        val decl = radToDeg(asin((sin(degToRad(e)) * sin(degToRad(l))).coerceIn(-1.0, 1.0)))
        var eqt = q / 15.0 - fixHour(ra)
        if (eqt > 12.0) eqt -= 24.0
        if (eqt < -12.0) eqt += 24.0
        return decl to eqt
    }

    /** Returns null if the sun never reaches [angle] below horizon on this date & latitude. */
    private fun sunAngleTimeOrNull(jd: Double, lat: Double, angle: Double, isMorning: Boolean): Double? {
        val (decl, eqt) = sunPosition(jd)
        val noon = fixHour(12.0 - eqt)
        val cosLat = cos(degToRad(lat))
        val cosDecl = cos(degToRad(decl))
        val denom = cosDecl * cosLat
        if (abs(denom) < 1e-9) return null
        val numerator = -sin(degToRad(angle)) - sin(degToRad(decl)) * sin(degToRad(lat))
        val cosH = numerator / denom
        if (cosH < -1.0 || cosH > 1.0 || cosH.isNaN()) return null
        val t = radToDeg(acos(cosH)) / 15.0
        return noon + if (isMorning) -t else t
    }

    private fun asrTime(jd: Double, lat: Double, factor: Double): Double {
        val (decl, eqt) = sunPosition(jd)
        val noon = fixHour(12.0 - eqt)
        val angle = -radToDeg(atan(1.0 / (factor + tan(degToRad(abs(lat - decl))))))
        val numerator = -sin(degToRad(angle)) - sin(degToRad(decl)) * sin(degToRad(lat))
        val denominator = (cos(degToRad(decl)) * cos(degToRad(lat))).coerceAtLeast(1e-9)
        val cosH = (numerator / denominator).coerceIn(-1.0, 1.0)
        return noon + radToDeg(acos(cosH)) / 15.0
    }

    private fun nightPortion(rule: HighLatitudeRule, angle: Double): Double = when (rule) {
        HighLatitudeRule.MIDDLE_OF_NIGHT -> 0.5
        HighLatitudeRule.ONE_SEVENTH -> 1.0 / 7.0
        HighLatitudeRule.ANGLE_BASED, HighLatitudeRule.AUTO -> angle / 60.0
        HighLatitudeRule.NONE -> 0.5
    }

    private fun formatHours(hours: Double, extraMinutes: Int = 0): String {
        val totalMinutes = ((fixHour(hours) * 60.0) + 0.5).toInt() + extraMinutes
        val wrapped = ((totalMinutes % (24 * 60)) + (24 * 60)) % (24 * 60)
        return "%02d:%02d".format(Locale.US, wrapped / 60, wrapped % 60)
    }

    fun formatUtcOffset(offsetMillis: Int): String {
        val totalMin = offsetMillis / 60_000
        val sign = if (totalMin >= 0) "+" else "-"
        val absMin = abs(totalMin)
        val h = absMin / 60
        val m = absMin % 60
        return if (m == 0) "UTC$sign$h" else "UTC$sign$h:${"%02d".format(Locale.US, m)}"
    }

    fun formatTimeDisplay(time24: String, use24Hour: Boolean, isArabic: Boolean = false): String =
        TimeDateFormatter.formatTime24String(time24 = time24, use24Hour = use24Hour, isArabic = isArabic)

    /**
     * Kuwaity tabular Hijri date approximation for reliable offline operation.
     * Also returns numeric month (1..12) so Umm al-Qura Ramadan rule (+120 min) activates accurately.
     */
    internal fun approximateHijriWithMonthRaw(cal: Calendar): Pair<Int, Triple<String, Pair<String, String>, String>> {
        val jd = julianDay(cal.get(Calendar.YEAR), cal.get(Calendar.MONTH) + 1, cal.get(Calendar.DAY_OF_MONTH))
        val i = jd - 1948440.0 + 10632.0
        val n = floor((i - 1) / 10631.0)
        val l = i - 10631.0 * n + 354.0
        val j = (floor((10985.0 - l) / 5316.0)) * (floor((50.0 * l) / 17719.0)) +
            (floor(l / 5670.0)) * (floor((43.0 * l) / 15238.0))
        val l2 = l - (floor((30.0 - j) / 15.0)) * (floor((17719.0 * j) / 50.0)) -
            (floor(j / 16.0)) * (floor((15238.0 * j) / 43.0)) + 29.0
        val month = floor((24.0 * l2) / 709.0).toInt().coerceIn(1, 12)
        val day = (l2 - floor((709.0 * month) / 24.0)).toInt().coerceIn(1, 30)
        val year = (30.0 * n + j - 30.0).toInt()
        return month to Triple(day.toString(), MONTHS_AR[month - 1] to MONTHS_EN[month - 1], year.toString())
    }

    /**
     * Offline Hijri date using Android ICU Umm al-Qura calendar (with tabular fallback on pure JVM)
     * and optional official admin day adjustment (-2..+2).
     */
    fun approximateHijriWithMonth(
        cal: Calendar,
        hijriDayOffset: Int = 0
    ): Pair<Int, Triple<String, Pair<String, String>, String>> {
        val h = LocalTimeEngine.computeHijri(cal, hijriDayOffset)
        return h.month to Triple(h.day.toString(), h.monthAr to h.monthEn, h.year.toString())
    }

    fun approximateHijri(cal: Calendar, hijriDayOffset: Int = 0): Triple<String, Pair<String, String>, String> =
        approximateHijriWithMonth(cal, hijriDayOffset).second

    fun resolveTimeZone(timeZoneId: String?): TimeZone =
        LocalTimeEngine.resolveTimeZone(timeZoneId)

    fun settingsSignature(city: WorldCity, settings: CityPrayerSettings, hijriDayOffset: Int): String =
        buildString {
            append(city.id).append('|')
            append("%.4f".format(Locale.US, city.latitude)).append(',')
            append("%.4f".format(Locale.US, city.longitude)).append('|')
            append(city.elevationMeters.toInt()).append('|')
            append(city.timeZoneId).append('|')
            append(settings.calcMethodId).append('|')
            append(settings.asrMadhabId).append('|')
            append(settings.highLatRuleId).append('|')
            append(settings.customFajrAngle ?: "def").append('|')
            append(settings.customIshaAngle ?: "def").append('|')
            append(settings.useElevationAdjustment).append('|')
            append(settings.fajrOffset).append(',').append(settings.sunriseOffset).append(',')
            append(settings.dhuhrOffset).append(',').append(settings.asrOffset).append(',')
            append(settings.maghribOffset).append(',').append(settings.ishaOffset).append('|')
            append(hijriDayOffset)
        }

    /**
     * Calculate exact prayer times for a [WorldCity] and [CityPrayerSettings] on a target date.
     * Also computes tomorrow's Fajr so countdown after Isha shows tomorrow's exact time.
     */
    fun calculateForCity(
        city: WorldCity,
        settings: CityPrayerSettings = CityPrayerSettings.forCity(city),
        usesFallbackLocation: Boolean = false,
        year: Int? = null,
        month0Based: Int? = null,
        dayOfMonth: Int? = null,
        hijriDayOffset: Int = 0,
        nowMs: Long = System.currentTimeMillis()
    ): PrayerTimesData {
        val tz = resolveTimeZone(city.timeZoneId)
        val cal = Calendar.getInstance(tz).apply { timeInMillis = nowMs }
        if (year != null && month0Based != null && dayOfMonth != null) {
            cal.set(Calendar.YEAR, year)
            cal.set(Calendar.MONTH, month0Based)
            cal.set(Calendar.DAY_OF_MONTH, dayOfMonth)
            cal.set(Calendar.HOUR_OF_DAY, 12)
            cal.set(Calendar.MINUTE, 0)
            cal.set(Calendar.SECOND, 0)
            cal.set(Calendar.MILLISECOND, 0)
        }
        val offsetMillis = tz.getOffset(cal.timeInMillis)
        val isDst = tz.inDaylightTime(cal.time)
        val timeZoneHours = offsetMillis / 3_600_000.0
        val method = PrayerCalcMethod.fromId(settings.calcMethodId)
        val madhab = AsrMadhab.fromId(settings.asrMadhabId)
        val highLatRule = HighLatitudeRule.fromId(settings.highLatRuleId)

        val base = calculate(
            latitude = city.latitude,
            longitude = city.longitude,
            cityLabelAr = city.nameAr,
            cityLabelEn = city.nameEn,
            method = method,
            madhab = madhab,
            highLatRule = highLatRule,
            usesFallbackLocation = usesFallbackLocation,
            calendar = cal,
            timeZoneHours = timeZoneHours,
            timeZoneId = tz.id,
            isDstActive = isDst,
            utcOffsetLabel = formatUtcOffset(offsetMillis),
            offsets = settings,
            hijriDayOffset = hijriDayOffset,
            elevationMeters = city.elevationMeters,
            applyElevationDip = settings.useElevationAdjustment
        )

        // Compute tomorrow's exact Fajr for accurate after-Isha countdown
        val tomorrowCal = (cal.clone() as Calendar).apply { add(Calendar.DAY_OF_YEAR, 1) }
        val tomorrowOffsetMs = tz.getOffset(tomorrowCal.timeInMillis)
        val tomorrowFajrTime = calculate(
            latitude = city.latitude,
            longitude = city.longitude,
            cityLabelAr = city.nameAr,
            cityLabelEn = city.nameEn,
            method = method,
            madhab = madhab,
            highLatRule = highLatRule,
            usesFallbackLocation = usesFallbackLocation,
            calendar = tomorrowCal,
            timeZoneHours = tomorrowOffsetMs / 3_600_000.0,
            timeZoneId = tz.id,
            isDstActive = tz.inDaylightTime(tomorrowCal.time),
            utcOffsetLabel = formatUtcOffset(tomorrowOffsetMs),
            offsets = settings,
            hijriDayOffset = hijriDayOffset,
            elevationMeters = city.elevationMeters,
            applyElevationDip = settings.useElevationAdjustment
        ).fajr

        return base.copy(
            cityId = city.id,
            countryAr = city.countryAr,
            countryEn = city.countryEn,
            regionAr = city.regionAr,
            regionEn = city.regionEn,
            elevationMeters = city.elevationMeters,
            zoneAr = city.zoneAr,
            zoneEn = city.zoneEn,
            districtAr = city.districtAr,
            districtEn = city.districtEn,
            tomorrowFajr = tomorrowFajrTime
        )
    }

    fun calculate(
        latitude: Double,
        longitude: Double,
        cityLabelAr: String,
        cityLabelEn: String,
        method: PrayerCalcMethod = PrayerCalcMethod.MAKKAH,
        madhab: AsrMadhab = AsrMadhab.SHAFI,
        highLatRule: HighLatitudeRule = HighLatitudeRule.AUTO,
        usesFallbackLocation: Boolean = false,
        calendar: Calendar = Calendar.getInstance(),
        timeZoneHours: Double = TimeZone.getDefault().getOffset(calendar.timeInMillis) / 3_600_000.0,
        timeZoneId: String = TimeZone.getDefault().id,
        isDstActive: Boolean = TimeZone.getDefault().inDaylightTime(calendar.time),
        utcOffsetLabel: String = formatUtcOffset((timeZoneHours * 3_600_000.0).toInt()),
        offsets: CityPrayerSettings? = null,
        hijriDayOffset: Int = 0,
        elevationMeters: Double = 0.0,
        applyElevationDip: Boolean = true
    ): PrayerTimesData {
        val safeLat = latitude.coerceIn(-66.0, 66.0)
        val safeElevation = elevationMeters.coerceIn(0.0, 9000.0)
        val jdBase = julianDay(
            calendar.get(Calendar.YEAR),
            calendar.get(Calendar.MONTH) + 1,
            calendar.get(Calendar.DAY_OF_MONTH)
        ) - longitude / (15.0 * 24.0)

        val tzLonOffset = timeZoneHours - longitude / 15.0

        // Iterative per-prayer Julian Day refinement (PrayTimes v2.3 / Meeus):
        // evaluates solar declination & equation of time at each prayer's actual UTC instant.
        fun refineAngle(initialHour: Double, angle: Double, isMorning: Boolean): Double? {
            var jdEst = jdBase + initialHour / 24.0
            var result = sunAngleTimeOrNull(jdEst, safeLat, angle, isMorning) ?: return null
            jdEst = jdBase + fixHour(result) / 24.0
            result = sunAngleTimeOrNull(jdEst, safeLat, angle, isMorning) ?: result
            return result + tzLonOffset
        }

        // Solar Noon (Dhuhr) refined at ~12:00 local solar time
        val (_, eqtMidday) = sunPosition(jdBase + 12.0 / 24.0)
        val dhuhrEst = fixHour(12.0 - eqtMidday)
        val (_, eqtRefined) = sunPosition(jdBase + dhuhrEst / 24.0)
        val dhuhr = fixHour(12.0 - eqtRefined) + tzLonOffset

        // Astronomical horizon dip adjustment only when explicitly enabled (or direct calculate call).
        // Inland valley cities (e.g. Seiyun, Tarim, Daw'an) default to standard 0.833° to match Umm al-Qura/Aladhan.
        val horizonDipDeg = if (applyElevationDip && safeElevation > 0.0) 0.0347 * sqrt(safeElevation) else 0.0
        val sunriseSunsetAngle = 0.833 + horizonDipDeg

        // Sunrise / Sunset (handle polar day/night gracefully at extreme latitudes)
        var sunrise = refineAngle(6.0, sunriseSunsetAngle, isMorning = true)
        var sunset = refineAngle(18.0, sunriseSunsetAngle, isMorning = false)
        var highLatApplied = false

        if (sunrise == null || sunset == null) {
            highLatApplied = true
            sunrise = dhuhr - 6.0
            sunset = dhuhr + 6.0
        }

        // Asr refined at ~13:00 -> refined solar time
        var asrRaw = asrTime(jdBase + 13.0 / 24.0, safeLat, madhab.shadowFactor)
        asrRaw = asrTime(jdBase + fixHour(asrRaw) / 24.0, safeLat, madhab.shadowFactor)
        val asr = asrRaw + tzLonOffset

        val maghrib = if (method.maghribAngle != null) {
            refineAngle(18.0, method.maghribAngle, isMorning = false) ?: sunset
        } else {
            sunset
        }

        // Tomorrow's sunrise for exact night duration
        val nextSunrise = sunAngleTimeOrNull(jdBase + 1.0 + 6.0 / 24.0, safeLat, sunriseSunsetAngle, isMorning = true)
            ?.plus(tzLonOffset) ?: sunrise
        val nightDuration = fixHour(nextSunrise + 24.0 - sunset)

        val effectiveRule = if (highLatRule == HighLatitudeRule.AUTO) {
            HighLatitudeRule.ANGLE_BASED
        } else highLatRule

        // Custom approved angles override method defaults when explicitly provided
        val effectiveFajrAngle = offsets?.effectiveFajrAngle(method.fajrAngle) ?: method.fajrAngle
        val customIshaAngleOverride = offsets?.effectiveIshaAngle()

        // Fajr with iterative refinement & high-latitude adjustment
        var fajr = refineAngle(5.0, effectiveFajrAngle, isMorning = true)
        val fajrFallbackLimit = sunrise - nightDuration * nightPortion(effectiveRule, effectiveFajrAngle)
        val shouldApplyHighLat = highLatRule != HighLatitudeRule.NONE
        if (fajr == null) {
            highLatApplied = true
            fajr = if (shouldApplyHighLat) fajrFallbackLimit else (sunrise - 1.5)
        } else if (shouldApplyHighLat && abs(safeLat) >= 48.0) {
            val fajrDiff = fixHour(sunrise - fajr)
            val maxDiff = nightDuration * nightPortion(effectiveRule, effectiveFajrAngle)
            if (fajrDiff > maxDiff) {
                fajr = fajrFallbackLimit
                highLatApplied = true
            }
        }

        // Hijri date & Ramadan check (for Umm al-Qura +120 min rule)
        val (hijriMonthNum, hijriTriple) = approximateHijriWithMonth(calendar, hijriDayOffset)
        val ishaOffsetMin = if (customIshaAngleOverride != null) {
            null
        } else if (hijriMonthNum == 9 && method.ramadanIshaOffsetMinutes != null) {
            method.ramadanIshaOffsetMinutes
        } else {
            method.ishaOffsetMinutes
        }

        // Isha with custom angle, fixed offset, or iterative twilight angle + high-latitude rule
        var isha: Double
        val usedIshaAngle: Double?
        if (ishaOffsetMin != null) {
            usedIshaAngle = null
            isha = maghrib + ishaOffsetMin / 60.0
        } else {
            val ishaAngle = customIshaAngleOverride ?: method.ishaAngle ?: 17.0
            usedIshaAngle = ishaAngle
            val rawIsha = refineAngle(19.0, ishaAngle, isMorning = false)
            val ishaFallbackLimit = sunset + nightDuration * nightPortion(effectiveRule, ishaAngle)
            if (rawIsha == null) {
                highLatApplied = true
                isha = if (shouldApplyHighLat) ishaFallbackLimit else (sunset + 1.5)
            } else if (shouldApplyHighLat && abs(safeLat) >= 48.0) {
                val ishaDiff = fixHour(rawIsha - sunset)
                val maxDiff = nightDuration * nightPortion(effectiveRule, ishaAngle)
                if (ishaDiff > maxDiff) {
                    isha = ishaFallbackLimit
                    highLatApplied = true
                } else {
                    isha = rawIsha
                }
            } else {
                isha = rawIsha
            }
        }

        val greg = SimpleDateFormat("dd MMM yyyy", Locale.US).apply {
            timeZone = resolveTimeZone(timeZoneId)
        }.format(calendar.time)

        return PrayerTimesData(
            fajr = formatHours(fajr, offsets?.fajrOffset ?: 0),
            sunrise = formatHours(sunrise, offsets?.sunriseOffset ?: 0),
            dhuhr = formatHours(dhuhr, offsets?.dhuhrOffset ?: 0),
            asr = formatHours(asr, offsets?.asrOffset ?: 0),
            maghrib = formatHours(maghrib, offsets?.maghribOffset ?: 0),
            isha = formatHours(isha, offsets?.ishaOffset ?: 0),
            hijriDay = hijriTriple.first,
            hijriMonthAr = hijriTriple.second.first,
            hijriMonthEn = hijriTriple.second.second,
            hijriYear = hijriTriple.third,
            gregorianDate = greg,
            cityLabelAr = cityLabelAr,
            cityLabelEn = cityLabelEn,
            latitude = latitude,
            longitude = longitude,
            usesFallbackLocation = usesFallbackLocation,
            timeZoneId = timeZoneId,
            utcOffsetLabel = utcOffsetLabel,
            isDstActive = isDstActive,
            methodId = method.id,
            methodNameAr = method.nameAr,
            methodNameEn = method.nameEn,
            madhabId = madhab.id,
            highLatRuleId = highLatRule.id,
            isHighLatAdjusted = highLatApplied,
            isOfflineCalculated = true,
            elevationMeters = safeElevation,
            effectiveFajrAngle = effectiveFajrAngle,
            effectiveIshaAngle = usedIshaAngle,
            usedElevationDip = applyElevationDip && safeElevation > 0.0
        )
    }

    /**
     * Generates a complete monthly schedule respecting DST transitions mid-month, leap years,
     * and the official Hijri day offset (so Ramadan +120m rule triggers on the exact day).
     */
    fun calculateMonth(
        city: WorldCity,
        year: Int,
        month0Based: Int,
        settings: CityPrayerSettings = CityPrayerSettings.forCity(city),
        hijriDayOffset: Int = 0
    ): List<PrayerDaySchedule> {
        val tz = resolveTimeZone(city.timeZoneId)
        val nowCal = Calendar.getInstance(tz)
        val todayYear = nowCal.get(Calendar.YEAR)
        val todayMonth = nowCal.get(Calendar.MONTH)
        val todayDay = nowCal.get(Calendar.DAY_OF_MONTH)

        val cal = Calendar.getInstance(tz).apply {
            set(Calendar.YEAR, year)
            set(Calendar.MONTH, month0Based)
            set(Calendar.DAY_OF_MONTH, 1)
            set(Calendar.HOUR_OF_DAY, 12)
        }
        val daysInMonth = cal.getActualMaximum(Calendar.DAY_OF_MONTH)
        val gregFmt = SimpleDateFormat("dd MMM", Locale.US).apply { timeZone = tz }
        val isoFmt = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply { timeZone = tz }

        return (1..daysInMonth).map { day ->
            cal.set(Calendar.DAY_OF_MONTH, day)
            val data = calculateForCity(
                city = city,
                settings = settings,
                year = year,
                month0Based = month0Based,
                dayOfMonth = day,
                hijriDayOffset = hijriDayOffset
            )
            val dowIdx = (cal.get(Calendar.DAY_OF_WEEK) - 1).coerceIn(0, 6)
            PrayerDaySchedule(
                dayOfMonth = day,
                weekdayAr = WEEKDAYS_AR[dowIdx],
                weekdayEn = WEEKDAYS_EN[dowIdx],
                gregorianShort = gregFmt.format(cal.time),
                hijriDay = data.hijriDay,
                hijriMonthAr = data.hijriMonthAr,
                hijriMonthEn = data.hijriMonthEn,
                fajr = data.fajr,
                sunrise = data.sunrise,
                dhuhr = data.dhuhr,
                asr = data.asr,
                maghrib = data.maghrib,
                isha = data.isha,
                isToday = (year == todayYear && month0Based == todayMonth && day == todayDay),
                isDstActive = data.isDstActive,
                utcOffsetLabel = data.utcOffsetLabel,
                gregorianIso = isoFmt.format(cal.time)
            )
        }
    }

    /**
     * Generates a rolling 30-day offline schedule payload starting at [startMillis] in the city's timezone.
     */
    fun calculateNext30Days(
        city: WorldCity,
        settings: CityPrayerSettings = CityPrayerSettings.forCity(city),
        hijriDayOffset: Int = 0,
        startMillis: Long = System.currentTimeMillis()
    ): com.example.model.PrayerScheduleCachePayload {
        val tz = resolveTimeZone(city.timeZoneId)
        val gregFmt = SimpleDateFormat("dd MMM", Locale.US).apply { timeZone = tz }
        val isoFmt = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply { timeZone = tz }
        val startCal = Calendar.getInstance(tz).apply {
            timeInMillis = startMillis
            set(Calendar.HOUR_OF_DAY, 12)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val startIso = isoFmt.format(startCal.time)
        val days = (0 until 30).map { offsetDays ->
            val cal = (startCal.clone() as Calendar).apply { add(Calendar.DAY_OF_YEAR, offsetDays) }
            val data = calculateForCity(
                city = city,
                settings = settings,
                year = cal.get(Calendar.YEAR),
                month0Based = cal.get(Calendar.MONTH),
                dayOfMonth = cal.get(Calendar.DAY_OF_MONTH),
                hijriDayOffset = hijriDayOffset,
                nowMs = cal.timeInMillis
            )
            val dowIdx = (cal.get(Calendar.DAY_OF_WEEK) - 1).coerceIn(0, 6)
            PrayerDaySchedule(
                dayOfMonth = cal.get(Calendar.DAY_OF_MONTH),
                weekdayAr = WEEKDAYS_AR[dowIdx],
                weekdayEn = WEEKDAYS_EN[dowIdx],
                gregorianShort = gregFmt.format(cal.time),
                hijriDay = data.hijriDay,
                hijriMonthAr = data.hijriMonthAr,
                hijriMonthEn = data.hijriMonthEn,
                fajr = data.fajr,
                sunrise = data.sunrise,
                dhuhr = data.dhuhr,
                asr = data.asr,
                maghrib = data.maghrib,
                isha = data.isha,
                isToday = (offsetDays == 0),
                isDstActive = data.isDstActive,
                utcOffsetLabel = data.utcOffsetLabel,
                gregorianIso = isoFmt.format(cal.time)
            )
        }
        return com.example.model.PrayerScheduleCachePayload(
            cityId = city.id,
            cityNameAr = city.nameAr,
            cityNameEn = city.nameEn,
            timeZoneId = tz.id,
            methodId = settings.calcMethodId,
            settingsSignature = settingsSignature(city, settings, hijriDayOffset),
            generatedAtMillis = startMillis,
            startIsoDate = startIso,
            days = days
        )
    }

    /**
     * Exact second-precision countdown to the next obligatory prayer in the selected city's timezone.
     * After Isha, uses [PrayerTimesData.tomorrowFajr] when available instead of today's Fajr.
     */
    fun computeNextPrayerCountdown(
        data: PrayerTimesData,
        nowMillis: Long = System.currentTimeMillis()
    ): NextPrayerCountdown {
        val tz = resolveTimeZone(data.timeZoneId)
        val nowCal = Calendar.getInstance(tz).apply { timeInMillis = nowMillis }
        val nowSec = nowCal.get(Calendar.HOUR_OF_DAY) * 3600L +
            nowCal.get(Calendar.MINUTE) * 60L +
            nowCal.get(Calendar.SECOND)

        val prayers = listOf(
            "fajr" to data.fajr,
            "dhuhr" to data.dhuhr,
            "asr" to data.asr,
            "maghrib" to data.maghrib,
            "isha" to data.isha
        )

        for ((key, timeStr) in prayers) {
            val targetSec = parseTimeToSeconds(timeStr) ?: continue
            if (targetSec > nowSec) {
                val diff = targetSec - nowSec
                return NextPrayerCountdown(
                    prayerKey = key,
                    prayerTime24 = timeStr,
                    remainingSeconds = diff,
                    formattedHms = formatSecondsHms(diff),
                    isTomorrow = false,
                    isHighLatAdjusted = data.isHighLatAdjusted
                )
            }
        }

        // Next Fajr is tomorrow — prefer exact tomorrowFajr when available
        val nextFajrStr = data.tomorrowFajr.ifBlank { data.fajr }
        val fajrSec = parseTimeToSeconds(nextFajrStr) ?: (5L * 3600L)
        val diff = (86_400L - nowSec) + fajrSec
        return NextPrayerCountdown(
            prayerKey = "fajr",
            prayerTime24 = nextFajrStr,
            remainingSeconds = diff,
            formattedHms = formatSecondsHms(diff),
            isTomorrow = true,
            isHighLatAdjusted = data.isHighLatAdjusted
        )
    }

    fun parseTimeToSeconds(timeStr: String): Long? {
        val parts = timeStr.trim().split(":")
        val h = parts.getOrNull(0)?.toLongOrNull() ?: return null
        val m = parts.getOrNull(1)?.toLongOrNull() ?: return null
        return h * 3600L + m * 60L
    }

    fun formatSecondsHms(totalSeconds: Long): String {
        val safe = totalSeconds.coerceAtLeast(0L)
        val h = safe / 3600L
        val m = (safe % 3600L) / 60L
        val s = safe % 60L
        return "%02d:%02d:%02d".format(Locale.US, h, m, s)
    }
}
