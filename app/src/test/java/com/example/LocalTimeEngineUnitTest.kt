package com.example

import com.example.data.LocalTimeEngine
import com.example.data.OfflinePrayerCalculator
import com.example.model.WorldCity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar
import java.util.TimeZone

class LocalTimeEngineUnitTest {

    @Test
    fun resolveTimeZone_validIanaZones_andInvalidFallback() {
        assertTrue(LocalTimeEngine.isValidIanaZone("Asia/Riyadh"))
        assertTrue(LocalTimeEngine.isValidIanaZone("Europe/London"))
        assertTrue(LocalTimeEngine.isValidIanaZone("America/New_York"))
        assertFalse(LocalTimeEngine.isValidIanaZone("Mars/Olympus_Mons"))
        assertFalse(LocalTimeEngine.isValidIanaZone(""))

        assertEquals("Asia/Riyadh", LocalTimeEngine.resolveTimeZone("Asia/Riyadh").id)
        assertEquals("Europe/London", LocalTimeEngine.resolveTimeZone("Europe/London").id)
        assertEquals(TimeZone.getDefault().id, LocalTimeEngine.resolveTimeZone("Invalid/Zone").id)
    }

    @Test
    fun formatUtcOffset_formatsWholeAndHalfHourOffsets() {
        assertEquals("UTC+0", LocalTimeEngine.formatUtcOffset(0))
        assertEquals("UTC+3", LocalTimeEngine.formatUtcOffset(3 * 3_600_000))
        assertEquals("UTC-5", LocalTimeEngine.formatUtcOffset(-5 * 3_600_000))
        assertEquals("UTC+5:30", LocalTimeEngine.formatUtcOffset(5 * 3_600_000 + 30 * 60_000))
    }

    @Test
    fun buildSnapshot_detectsDstDifference_inLondonWinterVsSummer() {
        val winterMs = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
            set(2026, Calendar.JANUARY, 15, 12, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis

        val summerMs = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
            set(2026, Calendar.JULY, 15, 12, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis

        val winterSnap = LocalTimeEngine.buildSnapshot("Europe/London", nowMillis = winterMs)
        val summerSnap = LocalTimeEngine.buildSnapshot("Europe/London", nowMillis = summerMs)

        assertFalse(winterSnap.isCityDstActive)
        assertEquals("UTC+0", winterSnap.cityUtcOffsetLabel)
        assertEquals("12:00", winterSnap.cityTime24)

        assertTrue(summerSnap.isCityDstActive)
        assertEquals("UTC+1", summerSnap.cityUtcOffsetLabel)
        assertEquals("13:00", summerSnap.cityTime24)
    }

    @Test
    fun buildSnapshot_computesGregorianAndTimeFromDeviceEpochAndCityTz() {
        // 2026-12-14 22:30:15 UTC -> in Asia/Riyadh (UTC+3) this is 2026-12-15 01:30:15
        val instantMs = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
            set(2026, Calendar.DECEMBER, 14, 22, 30, 15)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis

        val riyadhSnap = LocalTimeEngine.buildSnapshot("Asia/Riyadh", nowMillis = instantMs)
        assertEquals("2026-12-15", riyadhSnap.gregorianIso)
        assertEquals("01:30", riyadhSnap.cityTime24)
        assertEquals("01:30:15", riyadhSnap.cityTimeWithSeconds24)
        assertEquals("UTC+3", riyadhSnap.cityUtcOffsetLabel)

        val nySnap = LocalTimeEngine.buildSnapshot("America/New_York", nowMillis = instantMs)
        assertEquals("2026-12-14", nySnap.gregorianIso)
        assertEquals("17:30", nySnap.cityTime24)
        assertEquals("UTC-5", nySnap.cityUtcOffsetLabel)
    }

    @Test
    fun computeHijri_respectsAdminDayOffsetAndClampsRange() {
        val cal = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
            set(2026, Calendar.JUNE, 15, 12, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val base = LocalTimeEngine.computeHijri(cal, dayOffset = 0)
        val plusTwo = LocalTimeEngine.computeHijri(cal, dayOffset = 2)
        val minusTwo = LocalTimeEngine.computeHijri(cal, dayOffset = -2)
        val clampedPlus = LocalTimeEngine.computeHijri(cal, dayOffset = 9)

        assertFalse(base.isOffsetApplied)
        assertTrue(plusTwo.isOffsetApplied)
        assertEquals(2, plusTwo.offsetDays)
        assertEquals(-2, minusTwo.offsetDays)
        assertEquals(2, clampedPlus.offsetDays)
        assertEquals(plusTwo.day, clampedPlus.day)
        assertNotEquals(base.day, plusTwo.day)
        assertNotEquals(base.day, minusTwo.day)
    }

    @Test
    fun checkClockHealth_detectsInvalidYearsBackwardJumpAndDisabledAutoTime() {
        val saneMs = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
            set(2026, Calendar.DECEMBER, 14, 12, 0, 0)
        }.timeInMillis
        val year2020Ms = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
            set(2020, Calendar.JANUARY, 1, 12, 0, 0)
        }.timeInMillis
        val year2050Ms = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
            set(2050, Calendar.JANUARY, 1, 12, 0, 0)
        }.timeInMillis

        val ok = LocalTimeEngine.checkClockHealth(saneMs, "Asia/Riyadh", saneMs - 1000L, autoTimeEnabled = true)
        assertFalse(ok.isSuspicious)
        assertEquals("ok", ok.reasonCode)

        val oldYear = LocalTimeEngine.checkClockHealth(year2020Ms, "Asia/Riyadh", autoTimeEnabled = true)
        assertTrue(oldYear.isSuspicious)
        assertEquals("invalid_year", oldYear.reasonCode)

        val futureYear = LocalTimeEngine.checkClockHealth(year2050Ms, "Asia/Riyadh", autoTimeEnabled = true)
        assertTrue(futureYear.isSuspicious)
        assertEquals("invalid_year", futureYear.reasonCode)

        val backward = LocalTimeEngine.checkClockHealth(
            nowMillis = saneMs - (24L * 3_600_000L),
            timeZoneId = "Asia/Riyadh",
            lastKnownValidEpochMillis = saneMs,
            autoTimeEnabled = true
        )
        assertTrue(backward.isSuspicious)
        assertEquals("clock_jumped_backward", backward.reasonCode)

        val manual = LocalTimeEngine.checkClockHealth(saneMs, "Asia/Riyadh", autoTimeEnabled = false)
        assertTrue(manual.isSuspicious)
        assertEquals("auto_time_disabled", manual.reasonCode)
    }

    @Test
    fun offlinePrayerCalculator_appliesHijriOffsetLocally() {
        val makkah = WorldCity(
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
        val p0 = OfflinePrayerCalculator.calculateForCity(makkah, year = 2026, month0Based = Calendar.JUNE, dayOfMonth = 15, hijriDayOffset = 0)
        val p1 = OfflinePrayerCalculator.calculateForCity(makkah, year = 2026, month0Based = Calendar.JUNE, dayOfMonth = 15, hijriDayOffset = 1)
        assertTrue(p0.isOfflineCalculated)
        assertNotEquals(p0.hijriDay, p1.hijriDay)
    }
}
