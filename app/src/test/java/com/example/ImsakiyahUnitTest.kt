package com.example

import com.example.model.CityPrayerSettings
import com.example.model.ImsakiyahCalculator
import com.example.model.WorldCity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar
import java.util.TimeZone

class ImsakiyahUnitTest {

    private val makkah = WorldCity(
        id = "makkah",
        countryCode = "SA",
        countryAr = "السعودية",
        countryEn = "Saudi Arabia",
        nameAr = "مكة المكرمة",
        nameEn = "Makkah",
        latitude = 21.4225,
        longitude = 39.8262,
        timeZoneId = "Asia/Riyadh",
        defaultMethodId = "makkah"
    )

    private val london = WorldCity(
        id = "london",
        countryCode = "GB",
        countryAr = "المملكة المتحدة",
        countryEn = "United Kingdom",
        nameAr = "لندن",
        nameEn = "London",
        latitude = 51.5074,
        longitude = -0.1278,
        timeZoneId = "Europe/London",
        defaultMethodId = "mwl"
    )

    private fun millisAt(tzId: String, year: Int, month1: Int, day: Int, hour: Int, minute: Int): Long =
        Calendar.getInstance(TimeZone.getTimeZone(tzId)).apply {
            set(year, month1 - 1, day, hour, minute, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis

    @Test
    fun generatesFull30DayOrCustom29DaySchedule() {
        val now = millisAt("Asia/Riyadh", 2027, 1, 10, 10, 0)
        val default30 = ImsakiyahCalculator.generateSchedule(
            city = makkah,
            settings = CityPrayerSettings.forCity(makkah),
            imsakMinutesBeforeFajr = 10,
            adminStartDateIso = "2027-02-08",
            adminEndDateIso = "",
            adminConfirmed = false,
            nowMillis = now
        )
        assertEquals(30, default30.days.size)
        assertFalse(default30.isDateConfirmed)
        assertEquals("2027-02-08", default30.days.first().gregorianIso)

        val custom29 = ImsakiyahCalculator.generateSchedule(
            city = makkah,
            settings = CityPrayerSettings.forCity(makkah),
            imsakMinutesBeforeFajr = 12,
            adminStartDateIso = "2027-02-08",
            adminEndDateIso = "2027-03-08",
            adminConfirmed = true,
            nowMillis = now
        )
        assertEquals(29, custom29.days.size)
        assertTrue(custom29.isDateConfirmed)
        assertEquals(12, custom29.imsakMinutesBeforeFajr)
    }

    @Test
    fun differentCitiesAndCalculationMethodsProduceDistinctTimes() {
        val now = millisAt("Asia/Riyadh", 2027, 2, 10, 12, 0)
        val makkahSched = ImsakiyahCalculator.generateSchedule(
            city = makkah,
            settings = CityPrayerSettings(calcMethodId = "makkah"),
            adminStartDateIso = "2027-02-08",
            nowMillis = now
        )
        val egyptMethodMakkah = ImsakiyahCalculator.generateSchedule(
            city = makkah,
            settings = CityPrayerSettings(calcMethodId = "egypt"),
            adminStartDateIso = "2027-02-08",
            nowMillis = now
        )
        val tehranMethodMakkah = ImsakiyahCalculator.generateSchedule(
            city = makkah,
            settings = CityPrayerSettings(calcMethodId = "tehran"),
            adminStartDateIso = "2027-02-08",
            nowMillis = now
        )
        val londonSched = ImsakiyahCalculator.generateSchedule(
            city = london,
            settings = CityPrayerSettings.forCity(london),
            adminStartDateIso = "2027-02-08",
            nowMillis = now
        )

        // Egypt (19.5°) vs Umm al-Qura (18.5°) -> earlier Fajr
        assertNotEquals(makkahSched.days.first().fajr, egyptMethodMakkah.days.first().fajr)
        // Tehran (Maghrib 4.5°) vs Umm al-Qura (Sunset) -> later Maghrib
        assertNotEquals(makkahSched.days.first().maghrib, tehranMethodMakkah.days.first().maghrib)
        // Makkah vs London -> distinct Imsak/Fajr/Maghrib
        assertNotEquals(makkahSched.days.first().maghrib, londonSched.days.first().maghrib)
    }

    @Test
    fun highlightsTodayAndSwitchesLiveCountdownBetweenImsakAndIftar() {
        val fastingNow = millisAt("Asia/Riyadh", 2027, 2, 12, 12, 0) // Day 5 at noon
        val sched = ImsakiyahCalculator.generateSchedule(
            city = makkah,
            settings = CityPrayerSettings.forCity(makkah),
            adminStartDateIso = "2027-02-08",
            adminConfirmed = true,
            nowMillis = fastingNow
        )

        val todayRow = sched.activeDayRow
        assertNotNull(todayRow)
        assertEquals(5, todayRow!!.dayNumber)

        val iftarCd = ImsakiyahCalculator.computeLiveCountdown(sched, fastingNow)
        assertEquals("iftar", iftarCd.targetKey)
        assertTrue(iftarCd.isFastingNow)
        assertTrue(iftarCd.fastingProgress in 0.05f..0.95f)
        assertEquals(5, iftarCd.currentDayNumber)

        // Pre-dawn (02:00) -> countdown to Imsak
        val preDawn = millisAt("Asia/Riyadh", 2027, 2, 12, 2, 0)
        val imsakCd = ImsakiyahCalculator.computeLiveCountdown(sched, preDawn)
        assertEquals("imsak", imsakCd.targetKey)
        assertFalse(imsakCd.isFastingNow)

        // Evening after Maghrib (21:00) -> countdown to tomorrow's Imsak
        val night = millisAt("Asia/Riyadh", 2027, 2, 12, 21, 0)
        val nextImsakCd = ImsakiyahCalculator.computeLiveCountdown(sched, night)
        assertEquals("imsak", nextImsakCd.targetKey)
        assertFalse(nextImsakCd.isFastingNow)
    }

    @Test
    fun beforeRamadanCountdownTargetsDay1Imsak() {
        val before = millisAt("Asia/Riyadh", 2027, 2, 1, 10, 0)
        val sched = ImsakiyahCalculator.generateSchedule(
            city = makkah,
            settings = CityPrayerSettings.forCity(makkah),
            adminStartDateIso = "2027-02-08",
            nowMillis = before
        )
        val cd = ImsakiyahCalculator.computeLiveCountdown(sched, before)
        assertEquals("ramadan_start", cd.targetKey)
        assertEquals(0, cd.currentDayNumber)
        assertTrue(cd.remainingSeconds > 0L)
    }

    @Test
    fun subtractMinutesHandlesMidnightWrapAndDurationFormatting() {
        assertEquals("05:10", ImsakiyahCalculator.subtractMinutesFromTime24("05:20", 10))
        assertEquals("23:55", ImsakiyahCalculator.subtractMinutesFromTime24("00:05", 10))
        assertEquals(780, ImsakiyahCalculator.computeFastingMinutes("05:00", "18:00"))
        assertEquals("13 س 0 د", ImsakiyahCalculator.formatDuration(780, isArabic = true))
        assertEquals("13h 0m", ImsakiyahCalculator.formatDuration(780, isArabic = false))
    }
}
