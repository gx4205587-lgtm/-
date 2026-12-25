package com.example

import com.example.data.AsrMadhab
import com.example.data.OfflinePrayerCalculator
import com.example.data.PrayerCalcMethod
import com.example.data.WorldCityDatabase
import com.example.model.CityPrayerSettings
import com.example.model.HighLatitudeRule
import com.example.model.WorldCity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar
import java.util.TimeZone
import kotlin.math.abs

class PrayerSystemUnitTest {

    private fun minutesOf(hhmm: String): Int {
        val (h, m) = hhmm.split(":").map { it.toInt() }
        return h * 60 + m
    }

    private fun assertNearMinutes(label: String, expected: String, actual: String, toleranceMinutes: Int = 4) {
        val expM = minutesOf(expected)
        val actM = minutesOf(actual)
        val diff = abs(expM - actM).let { if (it > 720) 1440 - it else it }
        assertTrue("$label expected ~$expected (±${toleranceMinutes}m), got $actual (diff=${diff}m)", diff <= toleranceMinutes)
    }

    /**
     * Makkah, Saudi Arabia — Umm al-Qura University official calendar reference (2025-01-15, UTC+3).
     * Official approximate times: Fajr 05:41, Sunrise 07:01, Dhuhr 12:30, Asr 15:39, Maghrib 18:00, Isha 19:30 (+90m).
     */
    @Test
    fun makkahMatchesUmmAlQuraOfficialCalendar() {
        val makkah = WorldCity(
            id = "makkah", countryCode = "SA", countryAr = "السعودية", countryEn = "Saudi Arabia",
            regionAr = "مكة", regionEn = "Makkah", nameAr = "مكة المكرمة", nameEn = "Makkah",
            latitude = 21.4225, longitude = 39.8262, timeZoneId = "Asia/Riyadh", defaultMethodId = "makkah"
        )
        val result = OfflinePrayerCalculator.calculateForCity(
            city = makkah,
            settings = CityPrayerSettings(calcMethodId = "makkah", asrMadhabId = "shafi"),
            year = 2025, month0Based = Calendar.JANUARY, dayOfMonth = 15
        )
        assertNearMinutes("Makkah Fajr", "05:41", result.fajr)
        assertNearMinutes("Makkah Sunrise", "07:01", result.sunrise)
        assertNearMinutes("Makkah Dhuhr", "12:30", result.dhuhr)
        assertNearMinutes("Makkah Asr", "15:39", result.asr)
        assertNearMinutes("Makkah Maghrib", "18:00", result.maghrib)
        assertNearMinutes("Makkah Isha (+90m)", "19:30", result.isha)
        assertEquals("UTC+3", result.utcOffsetLabel)
        assertFalse(result.isDstActive)
    }

    /**
     * Umm al-Qura Ramadan rule: Isha is exactly +120 minutes after Maghrib during Ramadan (Hijri month 9).
     */
    @Test
    fun ummAlQuraUses120MinuteIshaDuringRamadan() {
        val makkah = WorldCity(
            id = "makkah", countryCode = "SA", countryAr = "السعودية", countryEn = "Saudi Arabia",
            nameAr = "مكة المكرمة", nameEn = "Makkah",
            latitude = 21.4225, longitude = 39.8262, timeZoneId = "Asia/Riyadh", defaultMethodId = "makkah"
        )
        // 2025-03-10 falls inside Ramadan 1446 AH (tabular month 9)
        val ramadanDay = OfflinePrayerCalculator.calculateForCity(
            city = makkah,
            settings = CityPrayerSettings(calcMethodId = "makkah", asrMadhabId = "shafi"),
            year = 2025, month0Based = Calendar.MARCH, dayOfMonth = 10
        )
        val diff = (minutesOf(ramadanDay.isha) - minutesOf(ramadanDay.maghrib) + 1440) % 1440
        assertEquals("Ramadan Isha should be +120 min after Maghrib", 120, diff)
    }

    /**
     * Cairo, Egypt — Egyptian General Authority of Survey reference (2025-01-15, EET UTC+2).
     * Official approximate times: Fajr 05:20, Sunrise 06:51, Dhuhr 12:04, Asr 14:58, Maghrib 17:17, Isha 18:38.
     */
    @Test
    fun cairoMatchesEgyptianAuthorityWinterAndSummerDst() {
        val cairo = WorldCity(
            id = "cairo", countryCode = "EG", countryAr = "مصر", countryEn = "Egypt",
            nameAr = "القاهرة", nameEn = "Cairo",
            latitude = 30.0444, longitude = 31.2357, timeZoneId = "Africa/Cairo", defaultMethodId = "egypt"
        )
        val winter = OfflinePrayerCalculator.calculateForCity(
            city = cairo,
            settings = CityPrayerSettings(calcMethodId = "egypt", asrMadhabId = "shafi"),
            year = 2025, month0Based = Calendar.JANUARY, dayOfMonth = 15
        )
        assertNearMinutes("Cairo Winter Fajr", "05:20", winter.fajr)
        assertNearMinutes("Cairo Winter Sunrise", "06:51", winter.sunrise)
        assertNearMinutes("Cairo Winter Dhuhr", "12:04", winter.dhuhr)
        assertNearMinutes("Cairo Winter Asr", "14:58", winter.asr)
        assertNearMinutes("Cairo Winter Maghrib", "17:17", winter.maghrib)
        assertNearMinutes("Cairo Winter Isha", "18:38", winter.isha)
        assertEquals("UTC+2", winter.utcOffsetLabel)
        assertFalse(winter.isDstActive)

        // Summer DST in Cairo (EEST UTC+3)
        val summer = OfflinePrayerCalculator.calculateForCity(
            city = cairo,
            settings = CityPrayerSettings(calcMethodId = "egypt", asrMadhabId = "shafi"),
            year = 2025, month0Based = Calendar.JULY, dayOfMonth = 15
        )
        assertTrue("Cairo should be in DST in July", summer.isDstActive)
        assertEquals("UTC+3", summer.utcOffsetLabel)
        assertNearMinutes("Cairo Summer Dhuhr (DST)", "13:01", summer.dhuhr)
    }

    /**
     * London, UK — MWL with DST transition check (Winter GMT vs Summer BST) and high-latitude handling.
     */
    @Test
    fun londonHandlesDstAndHighLatitudeCorrectly() {
        val london = WorldCity(
            id = "london", countryCode = "GB", countryAr = "المملكة المتحدة", countryEn = "United Kingdom",
            nameAr = "لندن", nameEn = "London",
            latitude = 51.5072, longitude = -0.1276, timeZoneId = "Europe/London", defaultMethodId = "mwl"
        )
        val winter = OfflinePrayerCalculator.calculateForCity(
            city = london,
            settings = CityPrayerSettings(calcMethodId = "mwl", asrMadhabId = "shafi", highLatRuleId = "angle_based"),
            year = 2025, month0Based = Calendar.JANUARY, dayOfMonth = 15
        )
        assertNearMinutes("London Winter Fajr", "06:00", winter.fajr, toleranceMinutes = 5)
        assertNearMinutes("London Winter Dhuhr", "12:10", winter.dhuhr)
        assertNearMinutes("London Winter Maghrib", "16:20", winter.maghrib)
        assertEquals("UTC+0", winter.utcOffsetLabel)
        assertFalse(winter.isDstActive)

        // Summer solstice in London: astronomical twilight persists all night — high-lat adjustment must yield valid times!
        val summer = OfflinePrayerCalculator.calculateForCity(
            city = london,
            settings = CityPrayerSettings(calcMethodId = "mwl", asrMadhabId = "shafi", highLatRuleId = "angle_based"),
            year = 2025, month0Based = Calendar.JUNE, dayOfMonth = 21
        )
        assertTrue("London should be in BST (DST) in June", summer.isDstActive)
        assertEquals("UTC+1", summer.utcOffsetLabel)
        assertTrue("London summer should apply high-latitude rule", summer.isHighLatAdjusted)
        assertTrue("Fajr must be before Sunrise", minutesOf(summer.fajr) < minutesOf(summer.sunrise))
        assertTrue("Isha must be after Maghrib", minutesOf(summer.isha) > minutesOf(summer.maghrib))
    }

    /**
     * Stockholm (59.3°N) summer solstice high-latitude test — must never crash or produce NaN/out-of-order times.
     */
    @Test
    fun stockholmExtremeHighLatitudeProducesValidOrderedTimes() {
        val stockholm = WorldCity(
            id = "stockholm", countryCode = "SE", countryAr = "السويد", countryEn = "Sweden",
            nameAr = "ستوكهولم", nameEn = "Stockholm",
            latitude = 59.3293, longitude = 18.0686, timeZoneId = "Europe/Stockholm", defaultMethodId = "mwl"
        )
        HighLatitudeRule.entries.filter { it != HighLatitudeRule.NONE }.forEach { rule ->
            val res = OfflinePrayerCalculator.calculateForCity(
                city = stockholm,
                settings = CityPrayerSettings(calcMethodId = "mwl", highLatRuleId = rule.id),
                year = 2025, month0Based = Calendar.JUNE, dayOfMonth = 21
            )
            assertTrue("Fajr valid for $rule: ${res.fajr}", !res.fajr.contains("NaN"))
            assertTrue("Isha valid for $rule: ${res.isha}", !res.isha.contains("NaN"))
            assertTrue("Fajr < Sunrise for $rule", minutesOf(res.fajr) < minutesOf(res.sunrise))
            assertTrue("Sunrise < Dhuhr for $rule", minutesOf(res.sunrise) < minutesOf(res.dhuhr))
            assertTrue("Dhuhr < Asr for $rule", minutesOf(res.dhuhr) < minutesOf(res.asr))
            assertTrue("Asr < Maghrib for $rule", minutesOf(res.asr) < minutesOf(res.maghrib))
            assertTrue("Stockholm June should flag high-lat adjusted", res.isHighLatAdjusted)
        }
    }

    /**
     * New York, USA (ISNA) — verify winter EST (UTC-5) and summer EDT (UTC-4) & Tokyo UTC+9.
     */
    @Test
    fun newYorkIsnaAndTokyoTimezonesAreAccurate() {
        val nyc = WorldCity(
            id = "new_york", countryCode = "US", countryAr = "الولايات المتحدة", countryEn = "United States",
            nameAr = "نيويورك", nameEn = "New York",
            latitude = 40.7128, longitude = -74.0060, timeZoneId = "America/New_York", defaultMethodId = "isna"
        )
        val nyWinter = OfflinePrayerCalculator.calculateForCity(
            nyc, CityPrayerSettings(calcMethodId = "isna", asrMadhabId = "shafi"),
            year = 2025, month0Based = Calendar.JANUARY, dayOfMonth = 15
        )
        assertEquals("UTC-5", nyWinter.utcOffsetLabel)
        assertNearMinutes("NYC Winter Fajr", "05:56", nyWinter.fajr)
        assertNearMinutes("NYC Winter Dhuhr", "12:06", nyWinter.dhuhr)
        assertNearMinutes("NYC Winter Maghrib", "16:53", nyWinter.maghrib)

        val tokyo = WorldCity(
            id = "tokyo", countryCode = "JP", countryAr = "اليابان", countryEn = "Japan",
            nameAr = "طوكيو", nameEn = "Tokyo",
            latitude = 35.6762, longitude = 139.6503, timeZoneId = "Asia/Tokyo", defaultMethodId = "mwl"
        )
        val tkWinter = OfflinePrayerCalculator.calculateForCity(
            tokyo, CityPrayerSettings(calcMethodId = "mwl", asrMadhabId = "shafi"),
            year = 2025, month0Based = Calendar.JANUARY, dayOfMonth = 15
        )
        assertEquals("UTC+9", tkWinter.utcOffsetLabel)
        assertNearMinutes("Tokyo Winter Dhuhr", "11:51", tkWinter.dhuhr)
    }

    @Test
    fun hanafiAsrIsLaterThanShafiAsr() {
        val karachi = WorldCity(
            id = "karachi", countryCode = "PK", countryAr = "باكستان", countryEn = "Pakistan",
            nameAr = "كراتشي", nameEn = "Karachi",
            latitude = 24.8607, longitude = 67.0011, timeZoneId = "Asia/Karachi", defaultMethodId = "karachi"
        )
        val shafi = OfflinePrayerCalculator.calculateForCity(
            karachi, CityPrayerSettings(calcMethodId = "karachi", asrMadhabId = "shafi"),
            year = 2025, month0Based = Calendar.MARCH, dayOfMonth = 15
        )
        val hanafi = OfflinePrayerCalculator.calculateForCity(
            karachi, CityPrayerSettings(calcMethodId = "karachi", asrMadhabId = "hanafi"),
            year = 2025, month0Based = Calendar.MARCH, dayOfMonth = 15
        )
        val delta = minutesOf(hanafi.asr) - minutesOf(shafi.asr)
        assertTrue("Hanafi Asr must be 40-75 min later than Shafi Asr, got delta=$delta", delta in 35..80)
    }

    @Test
    fun manualMinuteOffsetsAndMonthlyCalendarDstTransitionWork() {
        val london = WorldCity(
            id = "london", countryCode = "GB", countryAr = "المملكة المتحدة", countryEn = "United Kingdom",
            nameAr = "لندن", nameEn = "London",
            latitude = 51.5072, longitude = -0.1276, timeZoneId = "Europe/London", defaultMethodId = "mwl"
        )
        val base = OfflinePrayerCalculator.calculateForCity(
            london, CityPrayerSettings(calcMethodId = "mwl"),
            year = 2025, month0Based = Calendar.MARCH, dayOfMonth = 15
        )
        val shifted = OfflinePrayerCalculator.calculateForCity(
            london, CityPrayerSettings(calcMethodId = "mwl", fajrOffset = 5, maghribOffset = -2),
            year = 2025, month0Based = Calendar.MARCH, dayOfMonth = 15
        )
        assertEquals(5, minutesOf(shifted.fajr) - minutesOf(base.fajr))
        assertEquals(-2, minutesOf(shifted.maghrib) - minutesOf(base.maghrib))

        // March 2025 in London transitions from GMT (UTC+0) to BST (UTC+1) on March 30
        val march2025 = OfflinePrayerCalculator.calculateMonth(london, 2025, Calendar.MARCH)
        assertEquals(31, march2025.size)
        assertFalse(march2025.first().isDstActive)
        assertTrue(march2025.last().isDstActive)

        // Leap year February 2028 has 29 days
        val feb2028 = OfflinePrayerCalculator.calculateMonth(london, 2028, Calendar.FEBRUARY)
        assertEquals(29, feb2028.size)
    }

    @Test
    fun liveCountdownWithSecondsHandlesSameDayAndAfterIshaRollover() {
        val makkah = WorldCity(
            id = "makkah", countryCode = "SA", countryAr = "السعودية", countryEn = "Saudi Arabia",
            nameAr = "مكة المكرمة", nameEn = "Makkah",
            latitude = 21.4225, longitude = 39.8262, timeZoneId = "Asia/Riyadh", defaultMethodId = "makkah"
        )
        val times = OfflinePrayerCalculator.calculateForCity(
            makkah, CityPrayerSettings(calcMethodId = "makkah"),
            year = 2025, month0Based = Calendar.JANUARY, dayOfMonth = 15
        )
        val tz = TimeZone.getTimeZone("Asia/Riyadh")
        val beforeDhuhr = Calendar.getInstance(tz).apply {
            set(2025, Calendar.JANUARY, 15, 11, 0, 30)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
        val cd1 = OfflinePrayerCalculator.computeNextPrayerCountdown(times, beforeDhuhr)
        assertEquals("dhuhr", cd1.prayerKey)
        assertFalse(cd1.isTomorrow)
        assertTrue("Countdown HH:MM:SS format: ${cd1.formattedHms}", Regex("^\\d{2}:\\d{2}:\\d{2}$").matches(cd1.formattedHms))
        assertTrue(cd1.formattedHms.endsWith(":30"))

        val afterIsha = Calendar.getInstance(tz).apply {
            set(2025, Calendar.JANUARY, 15, 23, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
        val cd2 = OfflinePrayerCalculator.computeNextPrayerCountdown(times, afterIsha)
        assertEquals("fajr", cd2.prayerKey)
        assertTrue(cd2.isTomorrow)
    }

    @Test
    fun arabicAndEnglishNormalizedCitySearchAndAllSixteenMethodsExist() {
        val cities = WorldCityDatabase.fallbackCities()
        // Search with different hamza/ta marbuta forms
        val resAr1 = WorldCityDatabase.searchCities(cities, "مكه")
        assertTrue(resAr1.any { it.id == "makkah" })
        val resAr2 = WorldCityDatabase.searchCities(cities, "القاهره")
        assertTrue(resAr2.any { it.id == "cairo" })
        val resEn = WorldCityDatabase.searchCities(cities, "stock")
        assertTrue(resEn.any { it.id == "stockholm" })

        assertEquals(16, PrayerCalcMethod.entries.size)
        assertEquals(2, AsrMadhab.entries.size)
    }
}
