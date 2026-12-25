package com.example

import com.example.model.RamadanCountdownCalculator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar
import java.util.TimeZone

class RamadanCountdownUnitTest {

    private val riyadhTz = TimeZone.getTimeZone("Asia/Riyadh")

    private fun millisAt(year: Int, month1Based: Int, day: Int, hour: Int = 0, minute: Int = 0): Long {
        return Calendar.getInstance(riyadhTz).apply {
            set(year, month1Based - 1, day, hour, minute, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
    }

    @Test
    fun autoEstimateIsNeverConfirmedAndFindsUpcomingRamadan() {
        val now = millisAt(2026, 12, 13, 10, 30)
        val info = RamadanCountdownCalculator.calculate(
            nowMillis = now,
            timeZoneId = "Asia/Riyadh"
        )

        assertFalse("Estimated date must never be marked confirmed", info.isConfirmed)
        assertFalse("Auto estimate must not set isAdminOverride", info.isAdminOverride)
        assertFalse("Dec 2026 should not be inside Ramadan", info.isRamadanNow)
        assertTrue("Expected positive days remaining, got ${info.daysRemaining}", info.daysRemaining in 45..70)
        assertTrue("Expected Hijri label starting with 1 رمضان", info.targetHijriAr.startsWith("1 رمضان"))
        assertTrue("Expected valid ISO date", RamadanCountdownCalculator.isValidIsoDateOrEmpty(info.targetStartIso))
        assertTrue("Expected Hijri year >= 1448", info.targetHijriYear >= 1448)
    }

    @Test
    fun adminOverrideUnconfirmedKeepsEstimatedFlagAndExactCountdown() {
        val now = millisAt(2027, 2, 5, 18, 15) // 2d 5h 45m before 2027-02-08 00:00
        val info = RamadanCountdownCalculator.calculate(
            nowMillis = now,
            timeZoneId = "Asia/Riyadh",
            adminStartDateIso = "2027-02-08",
            adminEndDateIso = "2027-03-09",
            adminConfirmed = false
        )

        assertFalse(info.isRamadanNow)
        assertFalse(info.isConfirmed)
        assertTrue(info.isAdminOverride)
        assertEquals("2027-02-08", info.targetStartIso)
        assertEquals(2L, info.daysRemaining)
        assertEquals(5L, info.hoursRemaining)
        assertEquals(45L, info.minutesRemaining)
    }

    @Test
    fun adminConfirmedSetsConfirmedTrue() {
        val now = millisAt(2027, 2, 1, 12, 0)
        val info = RamadanCountdownCalculator.calculate(
            nowMillis = now,
            timeZoneId = "Asia/Riyadh",
            adminStartDateIso = "2027-02-09",
            adminEndDateIso = "",
            adminConfirmed = true
        )

        assertFalse(info.isRamadanNow)
        assertTrue(info.isConfirmed)
        assertTrue(info.isAdminOverride)
        assertEquals("2027-02-09", info.targetStartIso)
        assertEquals(7L, info.daysRemaining)
        assertEquals(12L, info.hoursRemaining)
        assertEquals(0L, info.minutesRemaining)
    }

    @Test
    fun transitionsAutomaticallyToRamadanGreetingDuringMonth() {
        val day1 = RamadanCountdownCalculator.calculate(
            nowMillis = millisAt(2027, 2, 8, 9, 0),
            timeZoneId = "Asia/Riyadh",
            adminStartDateIso = "2027-02-08",
            adminEndDateIso = "2027-03-09",
            adminConfirmed = true
        )
        assertTrue(day1.isRamadanNow)
        assertEquals(1, day1.ramadanDayNumber)
        assertEquals(0L, day1.daysRemaining)

        val day15 = RamadanCountdownCalculator.calculate(
            nowMillis = millisAt(2027, 2, 22, 15, 0),
            timeZoneId = "Asia/Riyadh",
            adminStartDateIso = "2027-02-08",
            adminEndDateIso = "2027-03-09",
            adminConfirmed = true
        )
        assertTrue(day15.isRamadanNow)
        assertEquals(15, day15.ramadanDayNumber)
    }

    @Test
    fun pastAdminOverrideFallsBackToNextRamadanUnconfirmed() {
        val now = millisAt(2027, 4, 1, 12, 0) // After 2027-03-09
        val info = RamadanCountdownCalculator.calculate(
            nowMillis = now,
            timeZoneId = "Asia/Riyadh",
            adminStartDateIso = "2027-02-08",
            adminEndDateIso = "2027-03-09",
            adminConfirmed = true
        )

        assertFalse(info.isRamadanNow)
        assertFalse("Fallback to next year must reset confirmed to false", info.isConfirmed)
        assertFalse(info.isAdminOverride)
        assertTrue("Next Ramadan should be in 2028", info.targetStartIso.startsWith("2028-"))
    }

    @Test
    fun shiftIsoDateAndValidationWorkAcrossMonthBoundaries() {
        assertEquals("2027-03-01", RamadanCountdownCalculator.shiftIsoDate("2027-02-28", 1))
        assertEquals("2027-02-28", RamadanCountdownCalculator.shiftIsoDate("2027-03-01", -1))
        assertEquals("2027-01-01", RamadanCountdownCalculator.shiftIsoDate("2026-12-31", 1))

        assertTrue(RamadanCountdownCalculator.isValidIsoDateOrEmpty(""))
        assertTrue(RamadanCountdownCalculator.isValidIsoDateOrEmpty("2027-02-08"))
        assertFalse(RamadanCountdownCalculator.isValidIsoDateOrEmpty("08-02-2027"))
        assertFalse(RamadanCountdownCalculator.isValidIsoDateOrEmpty("2027-02-30"))
        assertFalse(RamadanCountdownCalculator.isValidIsoDateOrEmpty("2027-13-01"))
    }
}
