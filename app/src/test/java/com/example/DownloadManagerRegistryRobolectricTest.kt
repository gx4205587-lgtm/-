package com.example

import com.example.data.DownloadCategory
import com.example.data.DownloadErrorLogStore
import com.example.data.DownloadFailureStage
import com.example.data.DownloadManagerRegistry
import com.example.data.DownloadManagerState
import com.example.data.DownloadStatus
import com.example.data.DownloadTaskState
import com.example.data.DownloadedAudioInfo
import com.example.data.RadioEpisodeDownloadEntity
import com.example.data.UnifiedDownloadStatus
import com.example.model.AuthenticEditions
import com.example.model.RadioCategory
import com.example.model.RadioDownloadStatus
import com.example.model.RadioEpisodeDoc
import com.example.model.RadioStationDoc
import com.example.model.SurahInfo
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File
import java.nio.file.Files

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class DownloadManagerRegistryRobolectricTest {

    private lateinit var tempDir: File
    private lateinit var logFile: File

    @Before
    fun setUp() {
        tempDir = Files.createTempDirectory("dm_registry_test").toFile()
        logFile = File(tempDir, "download_error_log.json")
        DownloadErrorLogStore.initForTest(logFile)
        DownloadErrorLogStore.clear()
    }

    @After
    fun tearDown() {
        DownloadErrorLogStore.clear()
        tempDir.deleteRecursively()
    }

    @Test
    fun canonicalIdsAndUrlFingerprintsDeduplicateConsistently() {
        assertEquals("quran:ar.alafasy:1", DownloadManagerRegistry.canonicalQuranId("AR.Alafasy ", 1))
        assertEquals("radio:qk_fatiha", DownloadManagerRegistry.canonicalRadioId("QK_Fatiha"))
        val fp1 = DownloadManagerRegistry.canonicalUrlFingerprint("https://server8.mp3quran.net/afs/001.mp3?token=abc")
        val fp2 = DownloadManagerRegistry.canonicalUrlFingerprint("http://SERVER8.MP3QURAN.NET/afs/001.mp3/")
        assertEquals(fp1, fp2)
    }

    @Test
    fun unifiesSurahsRecordedRadioAndLecturesWithUniqueIdsAndPreventsDuplicates() {
        val quranState = DownloadManagerState(
            completedKeys = setOf("ar.alafasy_1"),
            downloadedFiles = listOf(DownloadedAudioInfo("ar.alafasy_1", "ar.alafasy", 1, 500_000L)),
            tasks = mapOf(
                // Duplicate task for already-completed surah 1 -> must NOT appear twice
                "ar.alafasy_1" to DownloadTaskState("ar.alafasy_1", "ar.alafasy", 1, status = DownloadStatus.QUEUED),
                // Failed task for surah 2
                "ar.husary_2" to DownloadTaskState(
                    key = "ar.husary_2",
                    reciterEdition = "ar.husary",
                    surahNumber = 2,
                    status = DownloadStatus.FAILED,
                    errorMessage = "[استجابة الخادم] HTTP 404"
                )
            )
        )
        val radioDownloads = listOf(
            // Recorded radio episode
            RadioEpisodeDownloadEntity(
                episodeId = "qk_yasin",
                stationId = "quran_kareem",
                titleAr = "سورة يس",
                titleEn = "Surah Ya-Sin",
                reciterNameAr = "العفاسي",
                reciterNameEn = "Al-Afasy",
                surahNumber = 36,
                ayahInfo = "1-83",
                audioUrl = "https://server8.mp3quran.net/afs/036.mp3",
                localFilePath = "/tmp/qk_yasin.mp3",
                downloadedBytes = 100_000L,
                totalBytes = 200_000L,
                sha256Prefix = "",
                integrityVerified = false,
                status = RadioDownloadStatus.PAUSED.name,
                errorMessage = "",
                sortOrder = 1L,
                updatedAtMs = 1000L
            ),
            // Duplicate file URL under a different episode ID (backup mirror of ar.alafasy surah 1) -> must collapse to COMPLETED entry
            RadioEpisodeDownloadEntity(
                episodeId = "dup_fatiha",
                stationId = "quran_kareem",
                titleAr = "الفاتحة المكررة",
                titleEn = "Dup Fatihah",
                reciterNameAr = "العفاسي",
                reciterNameEn = "Al-Afasy",
                surahNumber = 1,
                ayahInfo = "1-7",
                audioUrl = "https://cdn.islamic.network/quran/audio-surah/128/ar.alafasy/1.mp3",
                localFilePath = "/tmp/dup_fatiha.mp3",
                downloadedBytes = 0L,
                totalBytes = 500_000L,
                sha256Prefix = "",
                integrityVerified = false,
                status = RadioDownloadStatus.QUEUED.name,
                errorMessage = "",
                sortOrder = 2L,
                updatedAtMs = 900L
            ),
            // Lecture / Lesson episode
            RadioEpisodeDownloadEntity(
                episodeId = "lec_01",
                stationId = "lectures_lessons",
                titleAr = "درس العقيدة الأول",
                titleEn = "Aqeedah Lesson 1",
                reciterNameAr = "الشيخ المحاضر",
                reciterNameEn = "Lecturer",
                surahNumber = 0,
                ayahInfo = "",
                audioUrl = "https://cdn.example.org/lectures/lesson_01.mp3",
                localFilePath = "/tmp/lec_01.mp3",
                downloadedBytes = 300_000L,
                totalBytes = 300_000L,
                sha256Prefix = "abcdef",
                integrityVerified = true,
                status = RadioDownloadStatus.COMPLETED.name,
                errorMessage = "",
                sortOrder = 1L,
                updatedAtMs = 2000L
            )
        )
        val stations = listOf(
            RadioStationDoc(id = "quran_kareem", nameAr = "إذاعة القرآن", nameEn = "Quran Radio", category = RadioCategory.QURAN.key, liveStreamUrl = "https://stream.radiojar.com/8s5u5tpdtwzuv", enabled = true),
            RadioStationDoc(id = "lectures_lessons", nameAr = "إذاعة المحاضرات", nameEn = "Lectures Radio", category = RadioCategory.LECTURES.key, liveStreamUrl = "", enabled = true)
        )
        val surahs = listOf(
            SurahInfo(1, "سورة الفاتحة", "Al-Fatihah", "The Opening", "Meccan", 7),
            SurahInfo(2, "سورة البقرة", "Al-Baqarah", "The Cow", "Medinan", 286)
        )

        val items = DownloadManagerRegistry.buildUnifiedItems(
            quranState = quranState,
            radioDownloads = radioDownloads,
            stations = stations,
            episodes = emptyList(),
            reciters = AuthenticEditions.defaultReciters,
            surahs = surahs
        )

        // Expected 4 unique items (duplicate Fatihah URL collapsed into completed Quran entry)
        assertEquals(4, items.size)
        assertEquals(items.size, items.map { it.uniqueId }.toSet().size)
        assertTrue(items.none { it.rawKey == "dup_fatiha" })
        assertTrue(items.any { it.category == DownloadCategory.SURAHS && it.status == UnifiedDownloadStatus.COMPLETED })
        assertTrue(items.any { it.category == DownloadCategory.SURAHS && it.status == UnifiedDownloadStatus.FAILED })
        assertTrue(items.any { it.category == DownloadCategory.RECORDED_RADIO && it.status == UnifiedDownloadStatus.PAUSED })
        assertTrue(items.any { it.category == DownloadCategory.LECTURES && it.status == UnifiedDownloadStatus.COMPLETED })

        // Verify reciter summaries
        val summaries = DownloadManagerRegistry.buildReciterSummaries(items)
        val husary = summaries.first { it.reciterKey == "ar.husary" }
        assertEquals(1, husary.failedCount)
        assertEquals(0, husary.completedCount)

        // Verify filtering by category, status, reciter, and error message search
        assertEquals(2, DownloadManagerRegistry.filterItems(items, "", DownloadCategory.SURAHS, null, null).size)
        assertEquals(1, DownloadManagerRegistry.filterItems(items, "", DownloadCategory.LECTURES, null, null).size)
        assertEquals(1, DownloadManagerRegistry.filterItems(items, "", DownloadCategory.RECORDED_RADIO, null, null).size)
        assertEquals(1, DownloadManagerRegistry.filterItems(items, "404", DownloadCategory.ALL, null, UnifiedDownloadStatus.FAILED).size)
        assertEquals(1, DownloadManagerRegistry.filterItems(items, "", DownloadCategory.ALL, "ar.husary", null).size)
    }

    @Test
    fun separatesLiveStreamsFromDownloadableEpisodes() {
        val stations = listOf(
            RadioStationDoc(id = "live_sa", nameAr = "إذاعة مكة مباشر", nameEn = "Makkah Live", liveStreamUrl = "https://stream.radiojar.com/0tpy1h0kxtzuv", enabled = true),
            RadioStationDoc(id = "recorded_only", nameAr = "محاضرات مسجلة", nameEn = "Recorded Lectures", liveStreamUrl = "", enabled = true)
        )
        val episodes = listOf(
            RadioEpisodeDoc(id = "ep_live", stationId = "live_sa", titleAr = "بث حي", titleEn = "Live", audioUrl = "https://stream.radiojar.com/0tpy1h0kxtzuv", downloadAllowed = true, licenseVerified = true, published = true),
            RadioEpisodeDoc(id = "ep_file", stationId = "recorded_only", titleAr = "درس مسجل", titleEn = "Recorded Lesson", audioUrl = "https://cdn.example.org/lesson.mp3", downloadAllowed = true, licenseVerified = true, published = true)
        )

        val split = DownloadManagerRegistry.splitLiveVsDownloadable(stations, episodes)
        assertEquals(1, split.liveStreamUrlsCount)
        assertEquals(1, split.liveOnlyStations.size)
        assertEquals("live_sa", split.liveOnlyStations.first().id)
        assertEquals(1, split.downloadableEpisodes.size)
        assertEquals("ep_file", split.downloadableEpisodes.first().id)
        assertFalse(split.downloadableEpisodes.any { it.id == "ep_live" })
    }

    @Test
    fun errorLogStorePersistsReloadsAndClearsCleanly() {
        DownloadErrorLogStore.record(
            uniqueId = "quran:ar.husary:2",
            displayName = "سورة البقرة",
            categoryKey = DownloadCategory.SURAHS.key,
            stage = DownloadFailureStage.HTTP_RESPONSE,
            httpCode = 404,
            url = "https://example.org/002.mp3",
            reasonAr = "[استجابة الخادم] الملف غير موجود (HTTP 404)",
            reasonEn = "[HTTP Response] HTTP 404",
            timestampMs = 1_700_000_000_000L
        )
        assertEquals(1, DownloadErrorLogStore.entries.value.size)
        assertTrue(logFile.exists())

        // Simulate app restart reload from disk
        DownloadErrorLogStore.initForTest(logFile)
        val reloaded = DownloadErrorLogStore.entries.value
        assertEquals(1, reloaded.size)
        assertEquals("quran:ar.husary:2", reloaded.first().uniqueId)
        assertEquals(404, reloaded.first().httpCode)
        assertTrue(reloaded.first().reasonAr.contains("404"))

        DownloadErrorLogStore.clear()
        assertTrue(DownloadErrorLogStore.entries.value.isEmpty())
    }
}
