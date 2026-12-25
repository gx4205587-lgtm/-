package com.example

import com.example.data.OfflinePrayerCalculator
import com.example.data.PrayerAlarmScheduler
import com.example.model.AdhanVoice
import com.example.model.CityPrayerSettings
import com.example.model.PrayerAlertMode
import com.example.model.WorldCity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar
import java.util.TimeZone

class AdhanAlarmUnitTest {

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

    @Test
    fun buildSchedulePlan_schedulesAllFivePrayersAndMovesPastOnesToTomorrow() {
        val tz = TimeZone.getTimeZone("Asia/Riyadh")
        // 13:00 Riyadh time on 2026-12-14 -> Fajr & Dhuhr are in the past; Asr, Maghrib, Isha are today
        val nowMs = Calendar.getInstance(tz).apply {
            set(2026, Calendar.DECEMBER, 14, 13, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis

        val todayTimes = OfflinePrayerCalculator.calculateForCity(
            city = makkah,
            year = 2026,
            month0Based = Calendar.DECEMBER,
            dayOfMonth = 14
        )
        val plan = PrayerAlarmScheduler.buildSchedulePlan(
            city = makkah,
            todayTimes = todayTimes,
            settings = CityPrayerSettings(preAlertMinutes = 10),
            nowMs = nowMs,
            usesExactAlarm = true
        )

        assertEquals(5, plan.size)
        val fajr = plan.first { it.prayerKey == "fajr" }
        val isha = plan.first { it.prayerKey == "isha" }
        assertTrue(fajr.isTomorrow)
        assertFalse(isha.isTomorrow)
        assertTrue(fajr.triggerAtMillis > nowMs)
        assertTrue(isha.triggerAtMillis > nowMs)
        assertTrue(fajr.usesExactAlarm)
        assertEquals(isha.triggerAtMillis - 10 * 60_000L, isha.preAlertTriggerMillis)
    }

    @Test
    fun disablingSinglePrayer_doesNotAffectOtherFourPrayers() {
        val nowMs = Calendar.getInstance(TimeZone.getTimeZone("Asia/Riyadh")).apply {
            set(2026, Calendar.DECEMBER, 14, 2, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis

        val todayTimes = OfflinePrayerCalculator.calculateForCity(
            city = makkah,
            year = 2026,
            month0Based = Calendar.DECEMBER,
            dayOfMonth = 14
        )
        val settings = CityPrayerSettings(dhuhrAdhan = false, preAlertMinutes = 0)
        val plan = PrayerAlarmScheduler.buildSchedulePlan(makkah, todayTimes, settings, nowMs = nowMs)

        assertEquals(4, plan.size)
        assertFalse(plan.any { it.prayerKey == "dhuhr" })
        assertTrue(plan.any { it.prayerKey == "fajr" })
        assertTrue(plan.any { it.prayerKey == "asr" })
        assertTrue(plan.any { it.prayerKey == "maghrib" })
        assertTrue(plan.any { it.prayerKey == "isha" })
        plan.forEach { assertNull(it.preAlertTriggerMillis) }
    }

    @Test
    fun fajrUsesIndependentVoice_andPerPrayerModeOverridesMapToDistinctChannels() {
        val settings = CityPrayerSettings(
            alertModeId = PrayerAlertMode.ADHAN.id,
            adhanVoiceId = AdhanVoice.MADINAH.id,
            useSeparateFajrSound = true,
            fajrVoiceId = AdhanVoice.FAJR_SPECIAL.id,
            dhuhrAlertModeId = PrayerAlertMode.SILENT.id,
            asrAlertModeId = PrayerAlertMode.SHORT.id
        )

        val fajrVoice = settings.effectiveVoice("fajr")
        val maghribVoice = settings.effectiveVoice("maghrib")
        val asrVoice = settings.effectiveVoice("asr")
        assertEquals(AdhanVoice.FAJR_SPECIAL, fajrVoice)
        assertEquals(AdhanVoice.MADINAH, maghribVoice)
        assertEquals(AdhanVoice.SHORT_TONE, asrVoice)

        val fajrCh = PrayerAlarmScheduler.channelIdFor(settings.effectiveAlertMode("fajr"), fajrVoice, useAlarmStream = true)
        val maghribCh = PrayerAlarmScheduler.channelIdFor(settings.effectiveAlertMode("maghrib"), maghribVoice, useAlarmStream = true)
        val dhuhrCh = PrayerAlarmScheduler.channelIdFor(settings.effectiveAlertMode("dhuhr"), settings.effectiveVoice("dhuhr"), useAlarmStream = true)
        val asrCh = PrayerAlarmScheduler.channelIdFor(settings.effectiveAlertMode("asr"), asrVoice, useAlarmStream = true)

        assertNotEquals(fajrCh, maghribCh)
        assertNotEquals(dhuhrCh, maghribCh)
        assertNotEquals(asrCh, maghribCh)
        assertEquals(PrayerAlarmScheduler.CHANNEL_ADHAN_VIBRATE, dhuhrCh)
    }

    @Test
    fun prePrayerAlertMinutes_fiveTenFifteen_computeExactTimestamps() {
        val nowMs = Calendar.getInstance(TimeZone.getTimeZone("Asia/Riyadh")).apply {
            set(2026, Calendar.DECEMBER, 14, 1, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
        val todayTimes = OfflinePrayerCalculator.calculateForCity(
            city = makkah,
            year = 2026,
            month0Based = Calendar.DECEMBER,
            dayOfMonth = 14
        )

        listOf(5, 10, 15).forEach { mins ->
            val plan = PrayerAlarmScheduler.buildSchedulePlan(
                city = makkah,
                todayTimes = todayTimes,
                settings = CityPrayerSettings(preAlertMinutes = mins),
                nowMs = nowMs
            )
            val fajr = plan.first { it.prayerKey == "fajr" }
            assertNotNull(fajr.preAlertTriggerMillis)
            assertEquals(fajr.triggerAtMillis - mins * 60_000L, fajr.preAlertTriggerMillis)
        }
    }

    @Test
    fun adhanManagerValidator_enforcesHttpsOrBuiltInAssetsAndValidVersions() {
        val validBuiltIn = com.example.model.AdhanVoiceDoc(
            nameAr = "أذان الفجر",
            nameEn = "Fajr Adhan",
            category = "fajr",
            localAssetKey = "adhan_fajr_special",
            version = 2L
        )
        assertNull(com.example.model.AdhanManagerValidator.validateVoice(validBuiltIn))

        val validHttps = validBuiltIn.copy(localAssetKey = "", audioUrl = "https://cdn.example.com/adhan.mp3")
        assertNull(com.example.model.AdhanManagerValidator.validateVoice(validHttps))

        val insecureHttp = validBuiltIn.copy(localAssetKey = "", audioUrl = "http://cdn.example.com/adhan.mp3")
        assertNotNull(com.example.model.AdhanManagerValidator.validateVoice(insecureHttp))

        val missingSource = validBuiltIn.copy(localAssetKey = "", audioUrl = "")
        assertNotNull(com.example.model.AdhanManagerValidator.validateVoice(missingSource))

        val badVersion = validBuiltIn.copy(version = 0L)
        assertNotNull(com.example.model.AdhanManagerValidator.validateVoice(badVersion))
    }
}
