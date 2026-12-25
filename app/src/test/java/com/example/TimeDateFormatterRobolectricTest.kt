package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.AppPreferencesStore
import com.example.data.LocalTimeEngine
import com.example.data.OfflinePrayerCalculator
import com.example.data.PrayerDiagnostics
import com.example.data.TimeDateFormatter
import com.example.data.TimeFormatPreference
import com.example.data.WorldCityDatabase
import com.example.model.CityPrayerSettings
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.util.Calendar
import java.util.TimeZone

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class TimeDateFormatterRobolectricTest {

    @Test
    fun twelveHourArabic_usesZeroPaddedDigitsAndFullPeriodLabels() {
        assertEquals("12:00 صباحاً", TimeDateFormatter.formatHourMinute(0, 0, use24Hour = false, isArabic = true))
        assertEquals("12:05 صباحاً", TimeDateFormatter.formatHourMinute(0, 5, use24Hour = false, isArabic = true))
        assertEquals("09:05 صباحاً", TimeDateFormatter.formatHourMinute(9, 5, use24Hour = false, isArabic = true))
        assertEquals("12:00 مساءً", TimeDateFormatter.formatHourMinute(12, 0, use24Hour = false, isArabic = true))
        assertEquals("03:30 مساءً", TimeDateFormatter.formatHourMinute(15, 30, use24Hour = false, isArabic = true))
        assertEquals("11:59 مساءً", TimeDateFormatter.formatHourMinute(23, 59, use24Hour = false, isArabic = true))
    }

    @Test
    fun twelveHourEnglish_usesZeroPaddedDigitsAndAmPm() {
        assertEquals("12:00 AM", TimeDateFormatter.formatHourMinute(0, 0, use24Hour = false, isArabic = false))
        assertEquals("12:05 AM", TimeDateFormatter.formatHourMinute(0, 5, use24Hour = false, isArabic = false))
        assertEquals("09:05 AM", TimeDateFormatter.formatHourMinute(9, 5, use24Hour = false, isArabic = false))
        assertEquals("12:00 PM", TimeDateFormatter.formatHourMinute(12, 0, use24Hour = false, isArabic = false))
        assertEquals("03:30 PM", TimeDateFormatter.formatHourMinute(15, 30, use24Hour = false, isArabic = false))
        assertEquals("11:59 PM", TimeDateFormatter.formatHourMinute(23, 59, use24Hour = false, isArabic = false))
    }

    @Test
    fun twentyFourHour_formatsConsistentlyRegardlessOfLanguage() {
        listOf(true, false).forEach { isAr ->
            assertEquals("00:00", TimeDateFormatter.formatHourMinute(0, 0, use24Hour = true, isArabic = isAr))
            assertEquals("09:05", TimeDateFormatter.formatHourMinute(9, 5, use24Hour = true, isArabic = isAr))
            assertEquals("12:00", TimeDateFormatter.formatHourMinute(12, 0, use24Hour = true, isArabic = isAr))
            assertEquals("15:30", TimeDateFormatter.formatHourMinute(15, 30, use24Hour = true, isArabic = isAr))
            assertEquals("23:59", TimeDateFormatter.formatHourMinute(23, 59, use24Hour = true, isArabic = isAr))
        }
    }

    @Test
    fun secondsAndStringParsing_handleValidAndMalformedInputs() {
        assertEquals("15:30:45", TimeDateFormatter.formatTime24String("15:30:45", use24Hour = true, isArabic = true))
        assertEquals("03:30:45 مساءً", TimeDateFormatter.formatTime24String("15:30:45", use24Hour = false, isArabic = true))
        assertEquals("03:30:45 PM", TimeDateFormatter.formatTime24String("15:30:45", use24Hour = false, isArabic = false))
        assertEquals("03:30 مساءً", TimeDateFormatter.formatTime24String("15:30", use24Hour = false, isArabic = true))
        assertEquals("03:30 PM", TimeDateFormatter.formatTime24String("15:30", use24Hour = false, isArabic = false))
        assertEquals("--:--", TimeDateFormatter.formatTime24String("--:--", use24Hour = false, isArabic = true))
        assertEquals("", TimeDateFormatter.formatTime24String("", use24Hour = false, isArabic = false))

        // OfflinePrayerCalculator delegates directly to centralized formatter
        assertEquals(
            TimeDateFormatter.formatTime24String("18:15", use24Hour = false, isArabic = true),
            OfflinePrayerCalculator.formatTimeDisplay("18:15", use24Hour = false, isArabic = true)
        )
    }

    @Test
    fun preferenceResolution_respectsSystemDefaultAndManualOverrides() {
        assertTrue(TimeDateFormatter.resolveUse24Hour(TimeFormatPreference.SYSTEM, deviceIs24Hour = true))
        assertFalse(TimeDateFormatter.resolveUse24Hour(TimeFormatPreference.SYSTEM, deviceIs24Hour = false))
        assertFalse(TimeDateFormatter.resolveUse24Hour(TimeFormatPreference.HOUR_12, deviceIs24Hour = true))
        assertTrue(TimeDateFormatter.resolveUse24Hour(TimeFormatPreference.HOUR_24, deviceIs24Hour = false))

        assertEquals(TimeFormatPreference.SYSTEM, TimeFormatPreference.fromKey(null))
        assertEquals(TimeFormatPreference.SYSTEM, TimeFormatPreference.fromKey("invalid"))
        assertEquals(TimeFormatPreference.HOUR_12, TimeFormatPreference.fromKey("12h"))
        assertEquals(TimeFormatPreference.HOUR_24, TimeFormatPreference.fromKey("24h"))
    }

    @Test
    fun localClockAndPrayerTimes_changeDisplayOnlyWithoutAlteringActualMoments() {
        val tz = TimeZone.getTimeZone("Asia/Riyadh")
        val cal = Calendar.getInstance(tz).apply {
            set(2026, Calendar.DECEMBER, 15, 15, 30, 45)
            set(Calendar.MILLISECOND, 0)
        }
        val snapshot = LocalTimeEngine.buildSnapshot(
            cityTimeZoneId = "Asia/Riyadh",
            hijriDayOffset = 0,
            nowMillis = cal.timeInMillis
        )
        assertEquals("15:30", snapshot.cityTime24)
        assertEquals("03:30 مساءً", snapshot.cityTime12Ar)
        assertEquals("03:30 PM", snapshot.cityTime12En)
        assertEquals("15:30:45", TimeDateFormatter.formatClockSnapshot(snapshot, use24Hour = true, isArabic = true, includeSeconds = true))
        assertEquals("03:30:45 مساءً", TimeDateFormatter.formatClockSnapshot(snapshot, use24Hour = false, isArabic = true, includeSeconds = true))
        assertEquals("03:30:45 PM", TimeDateFormatter.formatClockSnapshot(snapshot, use24Hour = false, isArabic = false, includeSeconds = true))

        // Diagnostics combined date+time respects format
        val diag12Ar = PrayerDiagnostics.formatTimestampShort(cal.timeInMillis, isArabic = true, use24Hour = false)
        val diag24 = PrayerDiagnostics.formatTimestampShort(cal.timeInMillis, isArabic = false, use24Hour = true)
        assertTrue(diag12Ar.contains("مساءً") || diag12Ar.contains("صباحاً"))
        assertFalse(diag24.contains("AM") || diag24.contains("PM"))

        // Prayer calculation remains identical regardless of display format
        val city = WorldCityDatabase.fallbackCities().first()
        val settings = CityPrayerSettings.forCity(city)
        val p1 = OfflinePrayerCalculator.calculateForCity(city, settings.copy(use24Hour = true), nowMs = cal.timeInMillis)
        val p2 = OfflinePrayerCalculator.calculateForCity(city, settings.copy(use24Hour = false), nowMs = cal.timeInMillis)
        assertEquals(p1.fajr, p2.fajr)
        assertEquals(p1.dhuhr, p2.dhuhr)
        assertEquals(p1.asr, p2.asr)
        assertEquals(p1.maghrib, p2.maghrib)
        assertEquals(p1.isha, p2.isha)
    }

    @Test
    fun preferencesStore_persistsTimeFormatOfflineAcrossReads() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val store = AppPreferencesStore(context)

        store.saveTimeFormatPref(TimeFormatPreference.HOUR_12)
        assertEquals(TimeFormatPreference.HOUR_12, store.timeFormatPrefFlow.first())

        store.saveTimeFormatPref(TimeFormatPreference.HOUR_24)
        assertEquals(TimeFormatPreference.HOUR_24, store.timeFormatPrefFlow.first())

        store.saveTimeFormatPref(TimeFormatPreference.SYSTEM)
        assertEquals(TimeFormatPreference.SYSTEM, store.timeFormatPrefFlow.first())
    }
}
