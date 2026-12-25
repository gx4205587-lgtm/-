package com.example

import android.Manifest
import android.app.Application
import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import androidx.test.core.app.ApplicationProvider
import com.example.data.AppPreferencesStore
import com.example.data.LocalTimeEngine
import com.example.data.NoorNotificationChannels
import com.example.data.NoorNotificationOrchestrator
import com.example.data.NotificationAlarmReceiver
import com.example.data.NotificationCenterDb
import com.example.data.PrayerAlarmReceiver
import com.example.data.PrayerAlarmScheduler
import com.example.model.DailyIslamicContentCatalog
import com.example.model.IslamicOccasionDetector
import com.example.model.NotificationCategory
import com.example.model.NotificationMasterSettings
import com.example.model.NotificationTargetSection
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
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
class NotificationsSystemRobolectricTest {

    private lateinit var app: Application
    private lateinit var context: Context

    @Before
    fun setUp() = runBlocking {
        app = ApplicationProvider.getApplicationContext()
        context = app
        shadowOf(app).grantPermissions(Manifest.permission.POST_NOTIFICATIONS)
        ShadowAlarmManager.setCanScheduleExactAlarms(true)
        AppPreferencesStore(context).saveNotificationMasterSettings(NotificationMasterSettings())
        val dao = NotificationCenterDb.getInstance(context).notificationDao()
        dao.clearInbox()
        dao.clearDiagLogs()
        NoorNotificationOrchestrator.cancelAllManagedAlarms(context)
        PrayerAlarmScheduler.cancelAll(context, clearActiveIqama = true)
    }

    @After
    fun tearDown() = runBlocking {
        NoorNotificationOrchestrator.cancelAllManagedAlarms(context)
        PrayerAlarmScheduler.cancelAll(context, clearActiveIqama = true)
    }

    @Test
    fun overnightQuietHours_wrapsMidnightAccurately() {
        val settings = NotificationMasterSettings(
            dndEnabled = true,
            dndStartHour = 22,
            dndStartMinute = 30,
            dndEndHour = 4,
            dndEndMinute = 30
        )
        assertTrue(settings.isInQuietHours(22, 30))
        assertTrue(settings.isInQuietHours(23, 55))
        assertTrue(settings.isInQuietHours(2, 15))
        assertFalse(settings.isInQuietHours(4, 30))
        assertFalse(settings.isInQuietHours(14, 0))
    }

    @Test
    fun dispatchNotification_postsToTray_savesInbox_andLogsSent() = runBlocking {
        NoorNotificationChannels.ensureAll(context, isArabic = true)
        val dayCal = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 10)
            set(Calendar.MINUTE, 15)
        }
        val result = NoorNotificationOrchestrator.dispatchNotification(
            context = context,
            title = "ورد التلاوة اليومي",
            body = "واصل قراءتك من سورة الملك.",
            category = NotificationCategory.QURAN,
            targetSection = NotificationTargetSection.MUSHAF_RESUME.id,
            targetArg = "67",
            source = "local",
            dedupeKey = "test_quran_1",
            notifId = 41001,
            calendarNow = dayCal
        )
        assertTrue(result.delivered)
        assertEquals("sent", result.status)

        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val posted = shadowOf(nm).allNotifications
        assertTrue(posted.isNotEmpty())

        val dao = NotificationCenterDb.getInstance(context).notificationDao()
        val inbox = dao.getInboxSnapshot()
        assertEquals(1, inbox.size)
        assertEquals("ورد التلاوة اليومي", inbox.first().title)
        assertEquals("mushaf_resume", inbox.first().targetSection)
        assertEquals("67", inbox.first().targetArg)
        assertFalse(inbox.first().isRead)

        val diag = dao.getDiagLogsSnapshot()
        assertTrue(diag.any { it.category == NotificationCategory.QURAN.id && it.success && it.reason == "delivered" })
    }

    @Test
    fun duplicateDedupeKey_isBlockedAndNeverDuplicatedInInbox() = runBlocking {
        val dayCal = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 11)
            set(Calendar.MINUTE, 0)
        }
        val first = NoorNotificationOrchestrator.dispatchNotification(
            context = context,
            title = "رسالة إدارية",
            body = "إشعار هام",
            category = NotificationCategory.ADMIN,
            dedupeKey = "admin_broadcast_99",
            notifId = 41002,
            calendarNow = dayCal
        )
        assertTrue(first.delivered)

        val second = NoorNotificationOrchestrator.dispatchNotification(
            context = context,
            title = "رسالة إدارية",
            body = "إشعار هام",
            category = NotificationCategory.ADMIN,
            dedupeKey = "admin_broadcast_99",
            notifId = 41003,
            calendarNow = dayCal
        )
        assertFalse(second.delivered)
        assertEquals("duplicate_blocked", second.status)

        val dao = NotificationCenterDb.getInstance(context).notificationDao()
        assertEquals(1, dao.getInboxSnapshot().size)
        assertTrue(dao.getDiagLogsSnapshot().any { !it.success && it.reason.startsWith("duplicate_blocked:") })
    }

    @Test
    fun quietHoursDnd_blocksNonPrayerButAllowsAdhanOverride() = runBlocking {
        val store = AppPreferencesStore(context)
        store.saveNotificationMasterSettings(
            NotificationMasterSettings(
                masterEnabled = true,
                dndEnabled = true,
                dndStartHour = 22,
                dndStartMinute = 0,
                dndEndHour = 5,
                dndEndMinute = 0,
                dndAllowAdhanOverride = true
            )
        )
        val nightCal = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 23)
            set(Calendar.MINUTE, 30)
        }

        val azkarRes = NoorNotificationOrchestrator.dispatchNotification(
            context = context,
            title = "أذكار النوم",
            body = "باسمك اللهم أموت وأحيا",
            category = NotificationCategory.AZKAR,
            dedupeKey = "night_azkar_test",
            notifId = 41004,
            calendarNow = nightCal
        )
        assertFalse(azkarRes.delivered)
        assertEquals("blocked_dnd", azkarRes.status)

        val adhanRes = NoorNotificationOrchestrator.dispatchNotification(
            context = context,
            title = "حان وقت صلاة الفجر",
            body = "حي على الصلاة",
            category = NotificationCategory.PRAYER,
            isPrayerAdhan = true,
            dedupeKey = "night_adhan_override_test",
            notifId = 41005,
            calendarNow = nightCal
        )
        assertTrue(adhanRes.delivered)
        assertEquals("sent", adhanRes.status)

        // When override is disabled, even prayer adhan is suppressed during DND
        store.saveNotificationMasterSettings(
            NotificationMasterSettings(
                masterEnabled = true,
                dndEnabled = true,
                dndStartHour = 22,
                dndStartMinute = 0,
                dndEndHour = 5,
                dndEndMinute = 0,
                dndAllowAdhanOverride = false
            )
        )
        val suppressedAdhan = NoorNotificationOrchestrator.dispatchNotification(
            context = context,
            title = "أذان محجوب",
            body = "تحت وضع عدم الإزعاج",
            category = NotificationCategory.PRAYER,
            isPrayerAdhan = true,
            dedupeKey = "night_adhan_blocked_test",
            notifId = 41006,
            calendarNow = nightCal
        )
        assertFalse(suppressedAdhan.delivered)
        assertEquals("blocked_dnd", suppressedAdhan.status)
    }

    @Test
    fun deniedPermission_blocksNotificationAndLogsFailure_neverMarkedSent() = runBlocking {
        shadowOf(app).denyPermissions(Manifest.permission.POST_NOTIFICATIONS)
        val dayCal = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 12)
            set(Calendar.MINUTE, 0)
        }
        val res = NoorNotificationOrchestrator.dispatchNotification(
            context = context,
            title = "تنبيه بدون إذن",
            body = "يجب عدم اعتباره مرسلاً",
            category = NotificationCategory.DAILY_CONTENT,
            dedupeKey = "perm_denied_test",
            notifId = 41007,
            calendarNow = dayCal
        )
        assertFalse(res.delivered)
        assertEquals("blocked_permission", res.status)

        val diag = NotificationCenterDb.getInstance(context).notificationDao().getDiagLogsSnapshot()
        assertFalse(diag.any { it.success && it.reason == "delivered" })
        assertTrue(diag.any { !it.success && it.reason.contains("blocked_permission") })
    }

    @Test
    fun rescheduleAllOffline_andMasterDisable_manageAlarmsAccurately() = runBlocking {
        val scheduled = NoorNotificationOrchestrator.rescheduleAllOffline(
            context = context,
            reason = "robolectric_init"
        )
        assertTrue(scheduled > 0)
        assertTrue(NoorNotificationOrchestrator.countActiveManagedAlarms(context) > 0)

        AppPreferencesStore(context).saveNotificationMasterSettings(
            NotificationMasterSettings(masterEnabled = false)
        )
        val afterDisable = NoorNotificationOrchestrator.rescheduleAllOffline(
            context = context,
            reason = "robolectric_master_off"
        )
        assertEquals(0, afterDisable)
        assertEquals(0, NoorNotificationOrchestrator.countActiveManagedAlarms(context))
    }

    @Test
    fun bootAndTimeReceivers_rescheduleOfflineAlarms_andNotificationReceiverDispatches() = runBlocking {
        // 1. Trigger NotificationAlarmReceiver directly
        val receiverIntent = Intent(context, NotificationAlarmReceiver::class.java).apply {
            putExtra("title", "أذكار الصباح")
            putExtra("body", "أصبحنا وأصبح الملك لله")
            putExtra("categoryId", NotificationCategory.AZKAR.id)
            putExtra("targetSection", NotificationTargetSection.AZKAR_MORNING.id)
            putExtra("dedupeKey", "rx_azkar_morning_1")
            putExtra("notifId", 42010)
        }
        NotificationAlarmReceiver().onReceive(context, receiverIntent)

        // Wait briefly for goAsync IO coroutine to complete
        val dao = NotificationCenterDb.getInstance(context).notificationDao()
        var attempts = 0
        while (dao.getInboxSnapshot().isEmpty() && attempts < 30) {
            Thread.sleep(100)
            attempts++
        }
        assertTrue(dao.getInboxSnapshot().any { it.dedupeKey == "rx_azkar_morning_1" })

        // 2. Trigger BOOT_COMPLETED and TIMEZONE_CHANGED on PrayerAlarmReceiver
        NoorNotificationOrchestrator.cancelAllManagedAlarms(context)
        assertEquals(0, NoorNotificationOrchestrator.countActiveManagedAlarms(context))

        PrayerAlarmReceiver().onReceive(context, Intent(Intent.ACTION_BOOT_COMPLETED))
        var waitBoot = 0
        while (NoorNotificationOrchestrator.countActiveManagedAlarms(context) == 0 && waitBoot < 40) {
            Thread.sleep(100)
            waitBoot++
        }
        assertTrue(NoorNotificationOrchestrator.countActiveManagedAlarms(context) > 0)

        PrayerAlarmReceiver().onReceive(context, Intent(Intent.ACTION_TIMEZONE_CHANGED))
        Thread.sleep(300)
        assertTrue(NoorNotificationOrchestrator.countActiveManagedAlarms(context) > 0)
    }

    @Test
    fun islamicOccasionDetector_detectsMajorHijriEventsOffline_andCatalogHasVerifiedContent() {
        val settings = NotificationMasterSettings()
        val tz = TimeZone.getTimeZone("Asia/Aden")
        val foundKinds = mutableSetOf<String>()
        val probe = Calendar.getInstance(tz).apply {
            set(2026, Calendar.JANUARY, 1, 8, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }
        // Scan 370 days across 2026 to cover Ramadan, Eids, Arafah, Ashura, White Days, Mon/Thu, Hijri Month Start
        repeat(370) {
            val matches = IslamicOccasionDetector.detectForDate(probe, hijriDayOffset = 0, settings = settings)
            matches.forEach { foundKinds += it.kind }
            probe.add(Calendar.DAY_OF_YEAR, 1)
        }
        assertTrue(foundKinds.contains("hijri_month"))
        assertTrue(foundKinds.contains("ramadan"))
        assertTrue(foundKinds.contains("eid"))
        assertTrue(foundKinds.contains("arafah_ashura"))
        assertTrue(foundKinds.contains("white_days"))
        assertTrue(foundKinds.contains("mon_thu"))

        // Verify Hijri offset shifts detected day cleanly
        val cal = Calendar.getInstance(tz)
        val h0 = LocalTimeEngine.computeHijri(cal, 0)
        val hPlus1 = LocalTimeEngine.computeHijri(cal, 1)
        assertFalse(h0.day == hPlus1.day && h0.month == hPlus1.month)

        // Verify Sahih Hadith / Ayah / Dua curated catalog entries are non-empty and sourced
        assertTrue(DailyIslamicContentCatalog.ayahs.all { it.sourceAr.isNotBlank() && it.bodyAr.isNotBlank() })
        assertTrue(DailyIslamicContentCatalog.authenticHadiths.all {
            (it.sourceAr.contains("البخاري") || it.sourceAr.contains("مسلم")) && it.bodyAr.isNotBlank()
        })
        assertTrue(DailyIslamicContentCatalog.duas.isNotEmpty())
        assertTrue(DailyIslamicContentCatalog.insights.isNotEmpty())
    }

    @Test
    fun notificationCenterDao_supportsReadBookmarkAndDeleteLifecycle() = runBlocking {
        val dao = NotificationCenterDb.getInstance(context).notificationDao()
        val cal = Calendar.getInstance().apply { set(Calendar.HOUR_OF_DAY, 10) }

        val r1 = NoorNotificationOrchestrator.dispatchNotification(
            context = context,
            title = "إشعار ١",
            body = "محتوى ١",
            category = NotificationCategory.QURAN,
            dedupeKey = "life_1",
            notifId = 43001,
            calendarNow = cal
        )
        val r2 = NoorNotificationOrchestrator.dispatchNotification(
            context = context,
            title = "إشعار ٢",
            body = "محتوى ٢",
            category = NotificationCategory.AZKAR,
            dedupeKey = "life_2",
            notifId = 43002,
            calendarNow = cal
        )
        assertEquals(2, dao.getInboxSnapshot().count { !it.isRead })

        dao.setImportant(r1.inboxId, true)
        dao.markRead(r1.inboxId)
        assertTrue(dao.getInboxSnapshot().first { it.id == r1.inboxId }.isImportant)
        assertEquals(1, dao.getInboxSnapshot().count { !it.isRead })

        dao.markAllRead()
        assertEquals(0, dao.getInboxSnapshot().count { !it.isRead })

        dao.deleteById(r2.inboxId)
        assertEquals(1, dao.getInboxSnapshot().size)

        dao.clearInbox()
        assertTrue(dao.getInboxSnapshot().isEmpty())
    }
}
