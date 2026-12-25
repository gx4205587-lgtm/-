package com.example

import android.Manifest
import android.app.AlarmManager
import android.app.Application
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.media.AudioManager
import android.os.PowerManager
import android.provider.Settings
import androidx.test.core.app.ApplicationProvider
import com.example.data.AdhanAudioPlayer
import com.example.data.AppPreferencesStore
import com.example.data.AsrMadhab
import com.example.data.LocalTimeEngine
import com.example.data.OfflinePrayerCalculator
import com.example.data.PrayerAlarmReceiver
import com.example.data.PrayerAlarmScheduler
import com.example.data.PrayerCalcMethod
import com.example.data.PrayerDiagnostics
import com.example.model.AdhanVoice
import com.example.model.CityPrayerSettings
import com.example.model.HighLatitudeRule
import com.example.model.PrayerAlertMode
import com.example.model.WorldCity
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowAlarmManager
import java.util.Calendar
import java.util.TimeZone

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class PrayerSystemComprehensiveRobolectricTest {

    private lateinit var app: Application
    private lateinit var context: Context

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
        latitude = 51.5072,
        longitude = -0.1276,
        timeZoneId = "Europe/London",
        defaultMethodId = "mwl"
    )

    private val cairo = WorldCity(
        id = "cairo",
        countryCode = "EG",
        countryAr = "مصر",
        countryEn = "Egypt",
        nameAr = "القاهرة",
        nameEn = "Cairo",
        latitude = 30.0444,
        longitude = 31.2357,
        timeZoneId = "Africa/Cairo",
        defaultMethodId = "egypt"
    )

    @Before
    fun setUp() {
        app = ApplicationProvider.getApplicationContext()
        context = app
        shadowOf(app).grantPermissions(Manifest.permission.POST_NOTIFICATIONS)
        ShadowAlarmManager.setCanScheduleExactAlarms(true)
        PrayerAlarmScheduler.cancelAll(context, clearActiveIqama = true)
        PrayerDiagnostics.clearError(context)
    }

    @Test
    fun scenario_02_03_offlineAndAirplaneMode_calculatesAndSchedulesWithoutNetwork() {
        Settings.Global.putInt(context.contentResolver, Settings.Global.AIRPLANE_MODE_ON, 1)
        assertTrue(PrayerDiagnostics.isAirplaneModeOn(context))
        assertFalse(PrayerDiagnostics.isNetworkConnected(context))

        val settings = CityPrayerSettings(
            calcMethodId = PrayerCalcMethod.MAKKAH.id,
            preAlertMinutes = 10,
            iqamaEnabled = false
        )
        val times = OfflinePrayerCalculator.calculateForCity(makkah, settings)
        assertTrue(times.isOfflineCalculated)

        val plan = PrayerAlarmScheduler.scheduleAll(
            context = context,
            city = makkah,
            todayTimes = times,
            settings = settings,
            isArabic = true,
            reason = "offline_airplane_test"
        )
        assertEquals(5, plan.size)
        val activeCount = PrayerAlarmScheduler.countActiveScheduledAlarms(context)
        assertTrue("Expected at least 5 primary alarms + pre-alerts, got $activeCount", activeCount >= 5)

        val diag = PrayerDiagnostics.collectSnapshot(context, makkah, settings, hijriDayOffset = 0)
        assertTrue(diag.isAirplaneModeOn)
        assertFalse(diag.isNetworkConnected)
        assertEquals(activeCount, diag.activeOsAlarmCount)
        assertTrue(diag.audioFiles.filter { !it.isCustom }.all { it.exists && it.isValidAudio })
    }

    @Test
    fun scenario_06_timezoneAndDstTransitions_resolveCorrectly() {
        val springMs = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
            set(2026, Calendar.MARCH, 29, 12, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
        val fallMs = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
            set(2026, Calendar.OCTOBER, 25, 12, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis

        val springTimes = OfflinePrayerCalculator.calculateForCity(
            city = london,
            settings = CityPrayerSettings(calcMethodId = PrayerCalcMethod.MWL.id),
            year = 2026,
            month0Based = Calendar.MARCH,
            dayOfMonth = 29,
            nowMs = springMs
        )
        val fallTimes = OfflinePrayerCalculator.calculateForCity(
            city = london,
            settings = CityPrayerSettings(calcMethodId = PrayerCalcMethod.MWL.id),
            year = 2026,
            month0Based = Calendar.OCTOBER,
            dayOfMonth = 25,
            nowMs = fallMs
        )

        assertTrue("London on 2026-03-29 noon UTC should be BST (DST active)", springTimes.isDstActive)
        assertEquals("UTC+1", springTimes.utcOffsetLabel)
        assertFalse("London on 2026-10-25 noon UTC should be GMT (standard)", fallTimes.isDstActive)
        assertEquals("UTC+0", fallTimes.utcOffsetLabel)

        val springPlan = PrayerAlarmScheduler.buildSchedulePlan(
            city = london,
            todayTimes = springTimes,
            settings = CityPrayerSettings(calcMethodId = PrayerCalcMethod.MWL.id),
            nowMs = springMs
        )
        assertEquals(5, springPlan.size)
        assertTrue(springPlan.all { it.triggerAtMillis > springMs })
    }

    @Test
    fun scenario_07_08_cityAndCalculationMethodChanges_recomputeFreshly() {
        val dateMs = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
            set(2026, Calendar.JUNE, 21, 10, 0, 0)
        }.timeInMillis

        val makkahTimes = OfflinePrayerCalculator.calculateForCity(
            makkah, CityPrayerSettings(calcMethodId = PrayerCalcMethod.MAKKAH.id), nowMs = dateMs
        )
        val cairoEgypt = OfflinePrayerCalculator.calculateForCity(
            cairo, CityPrayerSettings(calcMethodId = PrayerCalcMethod.EGYPT.id), nowMs = dateMs
        )
        val cairoIsna = OfflinePrayerCalculator.calculateForCity(
            cairo, CityPrayerSettings(calcMethodId = PrayerCalcMethod.ISNA.id), nowMs = dateMs
        )
        val cairoHanafi = OfflinePrayerCalculator.calculateForCity(
            cairo, CityPrayerSettings(calcMethodId = PrayerCalcMethod.EGYPT.id, asrMadhabId = AsrMadhab.HANAFI.id), nowMs = dateMs
        )

        assertNotEquals(makkahTimes.dhuhr, cairoEgypt.dhuhr)
        assertNotEquals("Egypt (19.5°) and ISNA (15°) Fajr must differ", cairoEgypt.fajr, cairoIsna.fajr)
        assertNotEquals("Hanafi Asr must be later than Shafi'i Asr", cairoEgypt.asr, cairoHanafi.asr)

        // Ensure stale Makkah times passed into buildSchedulePlan for Cairo are auto-recomputed!
        val cairoPlan = PrayerAlarmScheduler.buildSchedulePlan(
            city = cairo,
            todayTimes = makkahTimes, // deliberately stale city!
            settings = CityPrayerSettings(calcMethodId = PrayerCalcMethod.EGYPT.id),
            nowMs = dateMs
        )
        val dhuhrEntry = cairoPlan.first { it.prayerKey == "dhuhr" }
        assertEquals(cairoEgypt.dhuhr, dhuhrEntry.displayTime24)
    }

    @Test
    fun scenario_09_deviceDateChangeAndClockHealth_warnsOnBadDates() {
        val oldYearMs = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
            set(2020, Calendar.JANUARY, 5, 12, 0, 0)
        }.timeInMillis
        val health = LocalTimeEngine.checkClockHealth(oldYearMs, "Asia/Riyadh", autoTimeEnabled = true)
        assertTrue(health.isSuspicious)
        assertEquals("invalid_year", health.reasonCode)

        // Stale date passed to buildSchedulePlan must auto-recompute to target date
        val dec14Times = OfflinePrayerCalculator.calculateForCity(
            makkah, year = 2026, month0Based = Calendar.DECEMBER, dayOfMonth = 14
        )
        val jun21Ms = Calendar.getInstance(TimeZone.getTimeZone("Asia/Riyadh")).apply {
            set(2026, Calendar.JUNE, 21, 1, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
        val jun21Times = OfflinePrayerCalculator.calculateForCity(
            makkah, year = 2026, month0Based = Calendar.JUNE, dayOfMonth = 21
        )
        val plan = PrayerAlarmScheduler.buildSchedulePlan(
            city = makkah,
            todayTimes = dec14Times, // stale December date!
            settings = CityPrayerSettings(),
            nowMs = jun21Ms
        )
        assertEquals(jun21Times.maghrib, plan.first { it.prayerKey == "maghrib" }.displayTime24)
    }

    @Test
    fun scenario_10_11_12_fivePrayers_audioIntegrity_andPrePrayerAlerts() {
        val audioChecks = PrayerDiagnostics.inspectBundledAudioFiles(context)
        assertEquals(5, audioChecks.size)
        audioChecks.forEach { file ->
            assertTrue("${file.rawResName} should exist", file.exists)
            assertTrue("${file.rawResName} should be valid MP3 audio", file.isValidAudio)
            assertEquals("${file.rawResName} format", "MP3", file.formatLabel)
            assertTrue("${file.rawResName} notification length should be <= 30s", file.isNotificationLengthOk)
            assertTrue("${file.rawResName} size should exceed 8 KB", file.sizeBytes > 8_192L)
        }

        // Verify full in-app recordings are also bundled and loadable
        val fullNames = listOf("adhan_makkah_full", "adhan_madinah_full", "adhan_friday_full", "adhan_fajr_full")
        fullNames.forEach { name ->
            val (ok, size) = AdhanAudioPlayer.verifyAssetLoadable(context, name)
            assertTrue("Full recording $name should be loadable", ok)
            assertTrue("Full recording $name should be > 100 KB, got $size", size > 100_000L)
        }
        assertEquals(9 to 9, AdhanAudioPlayer.countLoadableAssets(context, includeFullRecordings = true))

        val settings = CityPrayerSettings(
            alertModeId = PrayerAlertMode.ADHAN.id,
            adhanVoiceId = AdhanVoice.MADINAH.id,
            useSeparateFajrSound = true,
            fajrVoiceId = AdhanVoice.FAJR_SPECIAL.id,
            preAlertMinutes = 15,
            iqamaEnabled = false
        )
        val times = OfflinePrayerCalculator.calculateForCity(makkah, settings)
        val plan = PrayerAlarmScheduler.scheduleAll(context, makkah, times, settings, isArabic = true)
        assertEquals(5, plan.size)

        val alarm = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val scheduledAlarms = shadowOf(alarm).scheduledAlarms
        val expectedCount = plan.sumOf { 1 + if (it.preAlertTriggerMillis != null) 1 else 0 }
        assertEquals(expectedCount, scheduledAlarms.size)
        assertEquals(expectedCount, PrayerAlarmScheduler.countActiveScheduledAlarms(context))
    }

    @Test
    fun scenario_13_reschedulingAfterAdhan_preservesTodaysPendingIqama() {
        val settings = CityPrayerSettings(
            iqamaEnabled = true,
            iqamaFajrMin = 15,
            preAlertMinutes = 0
        )
        val times = OfflinePrayerCalculator.calculateForCity(makkah, settings)
        // Simulate Fajr Adhan firing -> reschedule tomorrow WITHOUT wiping today's active Iqama slot
        PrayerAlarmScheduler.scheduleAll(
            context = context,
            city = makkah,
            todayTimes = times,
            settings = settings,
            isArabic = true,
            reason = "after_alarm_fajr",
            clearActiveIqama = false,
            scheduleTodayIqamaForPrayerKey = "fajr"
        )
        val activeAfterFajr = PrayerAlarmScheduler.countActiveScheduledAlarms(context)
        // 5 primary + 5 tomorrow/upcoming iqama + 1 active post-Fajr iqama = 11!
        assertEquals(11, activeAfterFajr)

        // Calling reschedule with clearActiveIqama=false (e.g. next prayer event) keeps that slot
        PrayerAlarmScheduler.scheduleAll(
            context = context,
            city = makkah,
            todayTimes = times,
            settings = settings,
            isArabic = true,
            reason = "after_alarm_dhuhr",
            clearActiveIqama = false,
            scheduleTodayIqamaForPrayerKey = null
        )
        assertEquals(11, PrayerAlarmScheduler.countActiveScheduledAlarms(context))
    }

    @Test
    fun scenario_14_15_permissions_exactAlarmFallback_andPowerSaveModeDiagnostics() {
        // 1. Revoke POST_NOTIFICATIONS -> diagnostics MUST report critical failure
        shadowOf(app).denyPermissions(Manifest.permission.POST_NOTIFICATIONS)
        val settings = CityPrayerSettings(preAlertMinutes = 0, iqamaEnabled = false)
        val diagDenied = PrayerDiagnostics.collectSnapshot(context, makkah, settings, 0)
        assertFalse(diagDenied.hasNotificationPermission)
        assertFalse("Must NOT report passed when notifications are denied", diagDenied.allRuntimeChecksPassed)

        // Attempting to show notification while denied records blocked error and posts 0 notifications
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val beforeCount = shadowOf(nm).allNotifications.size
        PrayerAlarmScheduler.showPrayerNotification(
            context = context,
            channelId = PrayerAlarmScheduler.CHANNEL_ADHAN_DEFAULT,
            title = "Fajr",
            body = "Makkah"
        )
        assertEquals(beforeCount, shadowOf(nm).allNotifications.size)
        assertTrue(PrayerDiagnostics.getTelemetry(context).lastBlockedNotificationAtMs > 0L)

        // 2. Grant notifications, revoke exact alarm -> schedules fallback inexact alarms and reports critical issue
        shadowOf(app).grantPermissions(Manifest.permission.POST_NOTIFICATIONS)
        ShadowAlarmManager.setCanScheduleExactAlarms(false)
        val times = OfflinePrayerCalculator.calculateForCity(makkah, settings)
        val inexactPlan = PrayerAlarmScheduler.scheduleAll(context, makkah, times, settings, isArabic = true)
        assertTrue(inexactPlan.all { !it.usesExactAlarm })
        val diagNoExact = PrayerDiagnostics.collectSnapshot(context, makkah, settings, 0)
        assertFalse(diagNoExact.canScheduleExactAlarms)
        assertFalse("Must NOT report passed when exact alarms denied", diagNoExact.allRuntimeChecksPassed)

        // 3. Re-grant exact alarm + enable Power Save Mode -> raises warning without falsely claiming zero warnings
        ShadowAlarmManager.setCanScheduleExactAlarms(true)
        val pm = context.getSystemService(Context.POWER_SERVICE) as PowerManager
        shadowOf(pm).setIsPowerSaveMode(true)
        PrayerAlarmScheduler.scheduleAll(context, makkah, times, settings, isArabic = true)
        val diagPowerSave = PrayerDiagnostics.collectSnapshot(context, makkah, settings, 0)
        assertTrue(diagPowerSave.isPowerSaveMode)
        assertTrue(diagPowerSave.issues.any { it.actionType == "battery" })
    }

    @Test
    fun scenario_05_bootReceiverManifestAndOfflineLanguagePersistence() = runBlocking {
        assertTrue(PrayerDiagnostics.isBootReceiverRegistered(context))

        val pm = context.packageManager
        val requiredActions = listOf(
            Intent.ACTION_BOOT_COMPLETED,
            "android.intent.action.QUICKBOOT_POWERON",
            "com.htc.intent.action.QUICKBOOT_POWERON",
            Intent.ACTION_TIME_CHANGED,
            Intent.ACTION_TIMEZONE_CHANGED,
            Intent.ACTION_DATE_CHANGED,
            Intent.ACTION_MY_PACKAGE_REPLACED,
            "android.app.action.SCHEDULE_EXACT_ALARM_PERMISSION_STATE_CHANGED"
        )
        requiredActions.forEach { action ->
            val resolved = pm.queryBroadcastReceivers(Intent(action), PackageManager.GET_RESOLVED_FILTER)
            val found = resolved.any { it.activityInfo.name == PrayerAlarmReceiver::class.java.name }
            assertTrue("PrayerAlarmReceiver must handle $action in AndroidManifest.xml", found)
        }

        // Verify persisted English language survives offline BroadcastReceiver reschedule
        val store = AppPreferencesStore(context)
        store.saveAppLanguage("en")
        store.saveWorldCity(london, isFallback = false)

        val receiver = PrayerAlarmReceiver()
        receiver.rescheduleEverythingOffline(context, reason = "boot_completed", clearActiveIqama = true)

        val telemetry = PrayerDiagnostics.getTelemetry(context)
        assertEquals("boot_completed", telemetry.lastRescheduleReason)
        assertTrue(telemetry.lastRegisteredCount >= 5)

        val alarm = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val titles = shadowOf(alarm).scheduledAlarms.mapNotNull {
            shadowOf(it.operation).savedIntent.getStringExtra("title")
        }
        assertTrue(
            "Expected English prayer notification title after reboot, got $titles",
            titles.any { it.contains("Prayer") || it.contains("Time") }
        )
    }

    @Test
    fun scenario_01_04_alarmClockPrimaryMode_andClosedAppNotificationDelivery() {
        val settings = CityPrayerSettings(
            useAlarmStream = true,
            preAlertMinutes = 0,
            iqamaEnabled = false
        )
        val times = OfflinePrayerCalculator.calculateForCity(makkah, settings)
        PrayerAlarmScheduler.scheduleAll(context, makkah, times, settings, isArabic = true)

        val alarm = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val nextAlarmClock = alarm.nextAlarmClock
        assertTrue("Primary Adhan with Alarm Stream must register AlarmManager.setAlarmClock to bypass Doze", nextAlarmClock != null)

        // Simulate OS delivering broadcast when app is fully closed with invalid custom URI -> must still notify & not crash
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val before = shadowOf(nm).allNotifications.size
        val receiver = PrayerAlarmReceiver()
        receiver.onReceive(
            context,
            Intent(context, PrayerAlarmReceiver::class.java).apply {
                putExtra("title", "حان الآن موعد أذان الفجر")
                putExtra("body", "مكة المكرمة • 05:15")
                putExtra("channelId", PrayerAlarmScheduler.CHANNEL_ADHAN_ALARM)
                putExtra("alertModeId", PrayerAlertMode.ADHAN.id)
                putExtra("voiceId", AdhanVoice.CUSTOM.id)
                putExtra("customSoundUri", "content://invalid/deleted_file.mp3")
                putExtra("prayerKey", "fajr")
                putExtra("notifId", 3100)
            }
        )
        assertTrue("Notification must be posted even if custom audio fails", shadowOf(nm).allNotifications.size > before)
        assertEquals("fajr", PrayerDiagnostics.getTelemetry(context).lastAlarmFiredPrayer)
    }

    @Test
    fun scenario_16_numericUris_legacyChannelCleanup_andDynamicVersioning() {
        // 1. Numeric URI check
        val makkahUri = PrayerAlarmScheduler.rawUriFor(context, AdhanVoice.MAKKAH)
        assertTrue("URI must exist", makkahUri != null)
        val uriStr = makkahUri.toString()
        assertTrue("URI must start with android.resource://<pkg>/", uriStr.startsWith("android.resource://${context.packageName}/"))
        assertFalse("URI should use numeric resId, not /raw/", uriStr.contains("/raw/"))
        assertTrue("Last path segment must be numeric", makkahUri!!.lastPathSegment?.toIntOrNull()?.let { it > 0 } == true)

        // 2. Legacy v2 channel must be deleted when ensureChannels runs
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        nm.createNotificationChannel(
            NotificationChannel("noor_adhan_makkah_v2", "Old Makkah", NotificationManager.IMPORTANCE_HIGH)
        )
        assertTrue(nm.getNotificationChannel("noor_adhan_makkah_v2") != null)
        PrayerAlarmScheduler.ensureChannels(context)
        assertTrue("Legacy v2 channel must be deleted", nm.getNotificationChannel("noor_adhan_makkah_v2") == null)

        // 3. Muted / null-sound active channel (fresh ID, matching Android O+ semantics where re-creating a deleted ID restores its old sound)
        val corruptPrefs = context.getSharedPreferences("noor_adhan_channels", Context.MODE_PRIVATE)
        corruptPrefs.edit().putInt("ver_noor_adhan_makkah_alarm", 10).commit()
        val initialId = PrayerAlarmScheduler.channelIdFor(context, PrayerAlertMode.ADHAN, AdhanVoice.MAKKAH, useAlarmStream = true)
        assertEquals("noor_adhan_makkah_alarm_v10", initialId)
        nm.createNotificationChannel(
            NotificationChannel(initialId, "Corrupted", NotificationManager.IMPORTANCE_HIGH).apply {
                setSound(null, null)
            }
        )
        PrayerAlarmScheduler.ensureChannels(context)
        val bumpedId = PrayerAlarmScheduler.channelIdFor(context, PrayerAlertMode.ADHAN, AdhanVoice.MAKKAH, useAlarmStream = true)
        assertNotEquals("Channel ID must auto-bump when sound is null", initialId, bumpedId)
        val bumpedChannel = nm.getNotificationChannel(bumpedId)
        assertTrue("Bumped channel must exist", bumpedChannel != null)
        assertEquals("Bumped channel must bind numeric MP3 URI", makkahUri, bumpedChannel?.sound)

        // 4. rebuildAllChannels advances version again
        PrayerAlarmScheduler.rebuildAllChannels(context)
        val rebuiltId = PrayerAlarmScheduler.channelIdFor(context, PrayerAlertMode.ADHAN, AdhanVoice.MAKKAH, useAlarmStream = true)
        assertNotEquals("rebuildAllChannels must advance channel version", bumpedId, rebuiltId)

        // 5. Receiver dynamically resolves active versioned channel even when given obsolete v2 extra
        val beforeCount = shadowOf(nm).allNotifications.size
        PrayerAlarmReceiver().onReceive(
            context,
            Intent(context, PrayerAlarmReceiver::class.java).apply {
                putExtra("title", "حان الآن موعد أذان الظهر")
                putExtra("body", "مكة المكرمة • 12:15")
                putExtra("channelId", "noor_adhan_makkah_v2") // deliberately stale legacy ID!
                putExtra("alertModeId", PrayerAlertMode.ADHAN.id)
                putExtra("voiceId", AdhanVoice.MAKKAH.id)
                putExtra("prayerKey", "dhuhr")
                putExtra("useAlarmStream", true)
                putExtra("notifId", 3101)
            }
        )
        val posted = shadowOf(nm).allNotifications
        assertTrue(posted.size > beforeCount)
        assertEquals("Receiver must post on active channel, never stale v2 extra", rebuiltId, posted.last().channelId)
    }

    @Test
    fun scenario_17_adhanAudioPlayer_volumeInspection_andHonestMutedTest() {
        val am = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
        shadowOf(am).setStreamMaxVolume(15)
        am.setStreamVolume(AudioManager.STREAM_ALARM, 0, 0)

        val (vol, maxVol) = AdhanAudioPlayer.inspectStreamVolume(context, useAlarmStream = true)
        assertEquals(0, vol)
        assertTrue(maxVol > 0)

        var capturedResult: com.example.data.AdhanTestResult? = null
        AdhanAudioPlayer.testSound(
            context = context,
            voice = AdhanVoice.MAKKAH,
            useFullRecording = false,
            useAlarmStream = true,
            customSoundUri = "",
            isArabic = true,
            onResult = { capturedResult = it }
        )
        val result = requireNotNull(capturedResult) { "testSound must always report an honest result" }
        // Whether Robolectric's MediaPlayer stub succeeds or fails, a muted stream MUST NEVER report clean success!
        assertFalse(
            "Muted alarm stream (0/$maxVol) must never be reported as clean audible success",
            result.success && !result.isWarningOnly
        )
    }
}
