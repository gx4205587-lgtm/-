package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.PendingVisitorEventEntity
import com.example.data.PendingVisitorSessionEntity
import com.example.data.VisitorAnalyticsDb
import com.example.data.VisitorInstallStore
import com.example.data.VisitorReportExporter
import com.example.model.AdminSection
import com.example.model.AnalyticsMetaDoc
import com.example.model.AnalyticsPeriod
import com.example.model.VisitorAnalyticsAggregator
import com.example.model.VisitorAnalyticsValidator
import com.example.model.VisitorEventDoc
import com.example.model.VisitorEventType
import com.example.model.VisitorInstallDoc
import com.example.model.VisitorPresenceDoc
import com.example.model.VisitorSessionDoc
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.util.TimeZone

@RunWith(RobolectricTestRunner::class)
class VisitorAnalyticsRobolectricTest {

    private val utc = TimeZone.getTimeZone("UTC")
    private val baseNowMs = 1_765_756_800_000L // 2025-12-15 00:00:00 UTC

    @Test
    fun adminSectionIncludesAnalyticsAndFitsRulesLimit() {
        assertTrue(AdminSection.ANALYTICS.key == "analytics")
        assertTrue(AdminSection.entries.size <= 15)
    }

    @Test
    fun emptyDatasetReturnsZeroFakeNumbers() {
        val snap = VisitorAnalyticsAggregator.computeDashboard(
            presenceDocs = emptyList(),
            installDocs = emptyList(),
            sessionDocs = emptyList(),
            eventDocs = emptyList(),
            metaDoc = null,
            period = AnalyticsPeriod.WEEKLY,
            nowMs = baseNowMs,
            tz = utc
        )
        assertFalse(snap.hasAnyCloudData)
        assertEquals(0, snap.liveOnlineCount)
        assertEquals(0, snap.totalUniqueVisitors)
        assertEquals(0, snap.todayUniqueVisitors)
        assertEquals(0, snap.totalSessions)
        assertEquals(0L, snap.avgSessionDurationSec)
        assertEquals(0, snap.peakConcurrent)
        assertEquals(0, snap.appOpensCount)
    }

    @Test
    fun livePresenceFiltersByTtlAndDeduplicatesSameDevice() {
        val presence = listOf(
            // Same device logged in twice (dedup to 1)
            VisitorPresenceDoc(id = "d1_a", installId = "inst_1", online = true, lastActiveAtMs = baseNowMs - 30_000L),
            VisitorPresenceDoc(id = "d1_b", installId = "inst_1", online = true, lastActiveAtMs = baseNowMs - 10_000L),
            // Active second device
            VisitorPresenceDoc(id = "d2", installId = "inst_2", online = true, lastActiveAtMs = baseNowMs - 120_000L),
            // Stale heartbeat (4 min ago > 3 min TTL) -> must NOT count as online
            VisitorPresenceDoc(id = "d3", installId = "inst_3", online = true, lastActiveAtMs = baseNowMs - 240_000L),
            // Explicitly offline
            VisitorPresenceDoc(id = "d4", installId = "inst_4", online = false, lastActiveAtMs = baseNowMs - 5_000L)
        )
        val liveIds = VisitorAnalyticsAggregator.computeLiveOnlineIds(presence, nowMs = baseNowMs)
        assertEquals(setOf("inst_1", "inst_2"), liveIds)

        val staleIds = VisitorAnalyticsAggregator.computeStalePresenceIds(
            presence + VisitorPresenceDoc(id = "old_1", installId = "inst_9", online = true, lastActiveAtMs = baseNowMs - 48L * 3600_000L),
            nowMs = baseNowMs
        )
        assertTrue("d4" in staleIds)
        assertTrue("old_1" in staleIds)
        assertFalse("d1_a" in staleIds)
    }

    @Test
    fun aggregatesTimeWindowsNewReturningSessionsPeakAndUsage() {
        val today = VisitorAnalyticsValidator.dateKeyFor(baseNowMs, utc)
        val yesterday = VisitorAnalyticsValidator.dateKeyFor(baseNowMs - 86_400_000L, utc)
        val threeDaysAgo = VisitorAnalyticsValidator.dateKeyFor(baseNowMs - 3L * 86_400_000L, utc)
        val earlierThisYear = "2025-02-10"

        val installs = listOf(
            VisitorInstallDoc(
                id = "i1", installId = "inst_1",
                firstSeenAtMs = baseNowMs - 10L * 86_400_000L, firstSeenDateKey = earlierThisYear,
                lastSeenAtMs = baseNowMs, lastSeenDateKey = today,
                isReturning = true, platform = "android", appVersion = "1.0", countryCode = "SA"
            ),
            VisitorInstallDoc(
                id = "i2", installId = "inst_2",
                firstSeenAtMs = baseNowMs, firstSeenDateKey = today,
                lastSeenAtMs = baseNowMs, lastSeenDateKey = today,
                isReturning = false, platform = "android", appVersion = "1.1", countryCode = "EG"
            ),
            VisitorInstallDoc(
                id = "i3", installId = "inst_3",
                firstSeenAtMs = baseNowMs - 86_400_000L, firstSeenDateKey = yesterday,
                lastSeenAtMs = baseNowMs - 86_400_000L, lastSeenDateKey = yesterday,
                isReturning = false, platform = "android", appVersion = "1.0", countryCode = "SA"
            )
        )
        val sessions = listOf(
            VisitorSessionDoc(id = "s1", sessionId = "s1", installId = "inst_1", dateKey = today, startedAtMs = baseNowMs, endedAtMs = baseNowMs + 120_000L, durationSec = 120L, entrySection = "quran", platform = "android", appVersion = "1.0", countryCode = "SA"),
            // Duplicate sessionId should be deduplicated
            VisitorSessionDoc(id = "s1_dup", sessionId = "s1", installId = "inst_1", dateKey = today, startedAtMs = baseNowMs, endedAtMs = baseNowMs + 120_000L, durationSec = 120L, entrySection = "quran", platform = "android", appVersion = "1.0", countryCode = "SA"),
            VisitorSessionDoc(id = "s2", sessionId = "s2", installId = "inst_2", dateKey = today, startedAtMs = baseNowMs, endedAtMs = baseNowMs + 240_000L, durationSec = 240L, entrySection = "radio", platform = "android", appVersion = "1.1", countryCode = "EG"),
            VisitorSessionDoc(id = "s3", sessionId = "s3", installId = "inst_3", dateKey = yesterday, startedAtMs = baseNowMs - 86_400_000L, endedAtMs = baseNowMs - 86_400_000L + 60_000L, durationSec = 60L, entrySection = "home", platform = "android", appVersion = "1.0", countryCode = "SA")
        )
        val events = listOf(
            VisitorEventDoc(eventId = "e1", installId = "inst_1", eventType = VisitorEventType.APP_OPEN.key, dateKey = today, sectionKey = "home"),
            VisitorEventDoc(eventId = "e1", installId = "inst_1", eventType = VisitorEventType.APP_OPEN.key, dateKey = today, sectionKey = "home"), // duplicate
            VisitorEventDoc(eventId = "e2", installId = "inst_1", eventType = VisitorEventType.QURAN_READ.key, dateKey = today, sectionKey = "mushaf_reader", surahNumber = 18L),
            VisitorEventDoc(eventId = "e3", installId = "inst_1", eventType = VisitorEventType.RECITATION_PLAY.key, dateKey = today, sectionKey = "audio_library", reciterName = "مشاري العفاسي", surahNumber = 18L),
            VisitorEventDoc(eventId = "e4", installId = "inst_2", eventType = VisitorEventType.RADIO_PLAY.key, dateKey = today, sectionKey = "radio"),
            VisitorEventDoc(eventId = "e5", installId = "inst_2", eventType = VisitorEventType.FILE_DOWNLOAD.key, dateKey = today, sectionKey = "audio_library"),
            VisitorEventDoc(eventId = "e6", installId = "inst_3", eventType = VisitorEventType.QURAN_READ.key, dateKey = threeDaysAgo, sectionKey = "mushaf_reader", surahNumber = 67L)
        )
        val presence = listOf(
            VisitorPresenceDoc(id = "p1", installId = "inst_1", online = true, lastActiveAtMs = baseNowMs - 10_000L),
            VisitorPresenceDoc(id = "p2", installId = "inst_2", online = true, lastActiveAtMs = baseNowMs - 20_000L)
        )
        val meta = AnalyticsMetaDoc(peakConcurrent = 5L, peakConcurrentAtMs = baseNowMs - 500_000L, totalUniqueSinceLaunch = 3L)

        val snap = VisitorAnalyticsAggregator.computeDashboard(
            presenceDocs = presence,
            installDocs = installs,
            sessionDocs = sessions,
            eventDocs = events,
            metaDoc = meta,
            period = AnalyticsPeriod.WEEKLY,
            nowMs = baseNowMs,
            tz = utc,
            surahNameLookup = { if (it == 18) "الكهف" else "الملك" }
        )

        assertTrue(snap.hasAnyCloudData)
        assertEquals(2, snap.liveOnlineCount)
        assertEquals(5, snap.peakConcurrent) // keeps higher historical meta peak
        assertEquals(3, snap.totalUniqueVisitors)
        assertEquals(2, snap.todayUniqueVisitors)
        assertEquals(1, snap.yesterdayUniqueVisitors)
        assertEquals(3, snap.weekUniqueVisitors)
        assertEquals(3, snap.monthUniqueVisitors)
        assertEquals(3, snap.yearUniqueVisitors)
        assertEquals(2, snap.newVisitors)
        assertEquals(1, snap.returningVisitors)
        assertEquals(3, snap.totalSessions)
        assertEquals(140L, snap.avgSessionDurationSec) // (120+240+60)/3
        assertEquals(1, snap.appOpensCount) // deduplicated!
        assertEquals(2, snap.quranReadsCount)
        assertEquals(1, snap.recitationPlaysCount)
        assertEquals(1, snap.radioPlaysCount)
        assertEquals(1, snap.fileDownloadsCount)
        assertEquals("مشاري العفاسي", snap.topReciters.first().label)
        assertEquals("الكهف", snap.topSurahs.first().label)
        assertEquals(2, snap.countryDistribution.first().count) // SA = 2
    }

    @Test
    fun customDateRangeFiltersCorrectly() {
        val sessions = listOf(
            VisitorSessionDoc(sessionId = "a", installId = "i1", dateKey = "2025-12-01", startedAtMs = 1L, durationSec = 60L),
            VisitorSessionDoc(sessionId = "b", installId = "i2", dateKey = "2025-12-10", startedAtMs = 2L, durationSec = 180L),
            VisitorSessionDoc(sessionId = "c", installId = "i3", dateKey = "2025-12-15", startedAtMs = 3L, durationSec = 300L)
        )
        val snap = VisitorAnalyticsAggregator.computeDashboard(
            presenceDocs = emptyList(),
            installDocs = emptyList(),
            sessionDocs = sessions,
            eventDocs = emptyList(),
            metaDoc = null,
            period = AnalyticsPeriod.CUSTOM,
            customStartDateKey = "2025-12-05",
            customEndDateKey = "2025-12-12",
            nowMs = baseNowMs,
            tz = utc
        )
        assertEquals(1, snap.totalSessions)
        assertEquals(180L, snap.avgSessionDurationSec)
    }

    @Test
    fun roomOfflineQueueDeduplicatesAndClears() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = Room.inMemoryDatabaseBuilder(context, VisitorAnalyticsDb::class.java)
            .allowMainThreadQueries()
            .build()
        try {
            val dao = db.visitorAnalyticsDao()
            val evt = PendingVisitorEventEntity(
                eventId = "evt_same_1",
                installId = "inst_1",
                eventType = VisitorEventType.QURAN_READ.key,
                dateKey = "2025-12-15",
                timestampMs = baseNowMs,
                surahNumber = 1L
            )
            dao.insertEvent(evt)
            dao.insertEvent(evt) // duplicate ignored
            assertEquals(1, dao.pendingEventCount())

            val sess = PendingVisitorSessionEntity(
                sessionId = "sess_1",
                installId = "inst_1",
                dateKey = "2025-12-15",
                startedAtMs = baseNowMs,
                endedAtMs = baseNowMs + 90_000L,
                durationSec = 90L
            )
            dao.upsertSession(sess)
            assertEquals(1, dao.pendingSessionCount())

            dao.deleteEventsByIds(listOf("evt_same_1"))
            dao.deleteSessionsByIds(listOf("sess_1"))
            assertEquals(0, dao.pendingEventCount())
            assertEquals(0, dao.pendingSessionCount())
        } finally {
            db.close()
        }
    }

    @Test
    fun installStoreGeneratesStableRandomIdAndHonorsConsentToggle() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val store = VisitorInstallStore(context)
        val firstId = store.installId
        val secondId = store.installId
        assertEquals(firstId, secondId)
        assertTrue(firstId.startsWith("inst_"))
        assertNotEquals("phone", firstId)

        store.consentEnabled = false
        assertFalse(store.consentEnabled)
        store.consentEnabled = true
        assertTrue(store.consentEnabled)
    }

    @Test
    fun csvExportIncludesUtf8BomAndKpis() {
        val snap = VisitorAnalyticsAggregator.computeDashboard(
            presenceDocs = listOf(VisitorPresenceDoc(id = "p1", installId = "i1", online = true, lastActiveAtMs = baseNowMs)),
            installDocs = listOf(VisitorInstallDoc(id = "i1", installId = "i1", firstSeenDateKey = "2025-12-15", lastSeenDateKey = "2025-12-15", countryCode = "SA")),
            sessionDocs = emptyList(),
            eventDocs = emptyList(),
            metaDoc = null,
            period = AnalyticsPeriod.DAILY,
            nowMs = baseNowMs,
            tz = utc
        )
        val csv = VisitorReportExporter.buildCsvContent(snap, isArabic = true, use24Hour = true)
        assertTrue("CSV must start with UTF-8 BOM for Excel Arabic compatibility", csv.startsWith("\uFEFF"))
        assertTrue(csv.contains("تقرير إحصائيات الزوار"))
        assertTrue(csv.contains("المتصلون الآن"))
    }
}
