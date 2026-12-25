package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.OfflineRadioDb
import com.example.data.OfflineRadioDownloadManager
import com.example.data.RadioEpisodeCacheEntity
import com.example.data.RadioEpisodeDownloadEntity
import com.example.data.RadioFavoriteEntity
import com.example.data.RadioResumeEntity
import com.example.data.RadioStationCacheEntity
import com.example.model.AdminMemberDoc
import com.example.model.AdminSection
import com.example.model.OfflineRadioPresets
import com.example.model.RadioCatalogValidator
import com.example.model.RadioCategory
import com.example.model.RadioDownloadStatus
import com.example.model.RadioEpisodeDoc
import com.example.model.RadioStationDoc
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class OfflineRadioRobolectricTest {

    private lateinit var context: Context
    private lateinit var db: OfflineRadioDb
    private lateinit var testScope: CoroutineScope
    private lateinit var tempFiles: MutableList<File>

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        db = Room.inMemoryDatabaseBuilder(context, OfflineRadioDb::class.java)
            .allowMainThreadQueries()
            .build()
        testScope = CoroutineScope(SupervisorJob() + Dispatchers.Unconfined)
        tempFiles = mutableListOf()
    }

    @After
    fun tearDown() {
        testScope.cancel()
        db.close()
        tempFiles.forEach { runCatching { it.delete() } }
    }

    private fun createDummyValidAudioFile(name: String, sizeBytes: Int = 15_000): File {
        val dir = File(context.filesDir, "offline_radio").apply { mkdirs() }
        val f = File(dir, name)
        val bytes = ByteArray(sizeBytes)
        bytes[0] = 'I'.code.toByte()
        bytes[1] = 'D'.code.toByte()
        bytes[2] = '3'.code.toByte()
        bytes[3] = 0x03
        f.writeBytes(bytes)
        tempFiles.add(f)
        return f
    }

    @Test
    fun builtInCatalog_containsAllTenRequestedStations_withUniqueIdsAndValidSources() {
        val stations = OfflineRadioPresets.builtInStations
        assertEquals(20, stations.size)
        val ids = stations.map { it.id }.toSet()
        assertEquals(20, ids.size)

        val requiredIds = setOf(
            "quran_kareem",
            "mushaf_murattal",
            "mushaf_mujawwad",
            "haram_makki",
            "haram_madani",
            "senior_reciters",
            "azkar_duas",
            "tafsir_tadabbur",
            "seerah",
            "ruqyah_shariah",
            "tajweed_learning",
            "lectures_lessons"
        )
        assertTrue(ids.containsAll(requiredIds))

        stations.forEach { st ->
            assertTrue("Station ${st.id} must be valid", RadioCatalogValidator.isValidStation(st))
            if (st.liveStreamUrl.isNotBlank()) {
                assertTrue("Live station ${st.id} must have licenseVerified=true", st.licenseVerified)
            }
            assertTrue("Station ${st.id} must be builtIn", st.isBuiltIn)
            if (st.liveStreamUrl.isNotBlank()) {
                assertTrue(
                    "Live stream URL must be HTTPS for ${st.id}",
                    st.liveStreamUrl.startsWith("https://")
                )
            }
        }

        // Lecture/Tafsir stations requiring full scholarly series remain truthfully empty until Admin uploads
        val episodesByStation = OfflineRadioPresets.builtInEpisodes.groupBy { it.stationId }
        assertTrue(episodesByStation["tafsir_tadabbur"].isNullOrEmpty())
        assertTrue(episodesByStation["lectures_lessons"].isNullOrEmpty())

        // Built-in Quran, Seerah, Ruqyah & Tajweed episodes must have verifiable HTTPS URLs and valid categories
        OfflineRadioPresets.builtInEpisodes.forEach { ep ->
            assertTrue("Episode ${ep.id} must be valid", RadioCatalogValidator.isValidEpisode(ep))
            assertTrue("Episode ${ep.id} must be download eligible", ep.isDownloadEligible)
            assertTrue(ep.stationId in requiredIds)
        }
    }

    @Test
    fun validator_acceptsValidAndRejectsInvalidUrlsOrBlankNames() {
        val validStation = RadioStationDoc(
            id = "custom_1",
            nameAr = "إذاعة تجريبية",
            nameEn = "Test Radio",
            category = RadioCategory.LECTURES.key,
            liveStreamUrl = "https://example.com/live.mp3",
            imageUrl = "https://example.com/cover.jpg"
        )
        assertTrue(RadioCatalogValidator.isValidStation(validStation))
        assertFalse(RadioCatalogValidator.isValidStation(validStation.copy(nameAr = "")))
        assertFalse(RadioCatalogValidator.isValidStation(validStation.copy(category = "unknown")))
        assertFalse(RadioCatalogValidator.isValidStation(validStation.copy(liveStreamUrl = "http://insecure.com/live.mp3")))

        val validEp = RadioEpisodeDoc(
            id = "ep_1",
            stationId = "seerah",
            titleAr = "الدرس الأول",
            titleEn = "Lesson 1",
            category = RadioCategory.SEERAH.key,
            audioUrl = "https://example.com/seerah_1.mp3"
        )
        assertTrue(RadioCatalogValidator.isValidEpisode(validEp))
        assertFalse(RadioCatalogValidator.isValidEpisode(validEp.copy(audioUrl = "http://example.com/a.mp3")))
        assertFalse(RadioCatalogValidator.isValidEpisode(validEp.copy(audioUrl = "https://example.com/bad url.mp3")))
        assertFalse(RadioCatalogValidator.isValidEpisode(validEp.copy(stationId = "")))
        assertEquals("1:05:09", RadioCatalogValidator.formatDuration(3909L))
        assertEquals("2:30", RadioCatalogValidator.formatDuration(150L))
    }

    @Test
    fun roomPersistence_favoritesResumeDownloadsAndCacheWork() = runBlocking {
        val dao = db.radioDao()

        // Favorites
        dao.addFavorite(RadioFavoriteEntity("quran_kareem"))
        dao.addFavorite(RadioFavoriteEntity("haram_makki"))
        assertEquals(setOf("quran_kareem", "haram_makki"), dao.observeFavoriteIds().first().toSet())
        dao.removeFavorite("haram_makki")
        assertEquals(setOf("quran_kareem"), dao.observeFavoriteIds().first().toSet())

        // Resume state
        dao.upsertResume(RadioResumeEntity("quran_kareem", "qk_yasin", 125_400L))
        val resume = dao.getResume("quran_kareem")
        assertNotNull(resume)
        assertEquals("qk_yasin", resume?.lastEpisodeId)
        assertEquals(125_400L, resume?.lastPositionMs)
        assertNull(dao.getResume("seerah"))

        // Download state persistence
        val dl = RadioEpisodeDownloadEntity(
            episodeId = "qk_fatiha",
            stationId = "quran_kareem",
            titleAr = "سورة الفاتحة",
            titleEn = "Surah Al-Fatihah",
            reciterNameAr = "العفاسي",
            reciterNameEn = "Al-Afasy",
            surahNumber = 1,
            ayahInfo = "1–7",
            audioUrl = "https://example.com/1.mp3",
            localFilePath = "/tmp/qk_fatiha.mp3",
            downloadedBytes = 500_000L,
            totalBytes = 1_000_000L,
            status = RadioDownloadStatus.PAUSED.name
        )
        dao.upsertDownload(dl)
        val fetched = dao.getDownload("qk_fatiha")
        assertNotNull(fetched)
        assertEquals(RadioDownloadStatus.PAUSED, fetched?.downloadStatus)
        assertEquals(0.5f, fetched?.progress ?: 0f, 0.001f)

        dao.deleteDownload("qk_fatiha")
        assertNull(dao.getDownload("qk_fatiha"))

        // Catalog cache
        dao.upsertCachedStations(OfflineRadioPresets.builtInStations.map { RadioStationCacheEntity.fromDoc(it) })
        assertEquals(OfflineRadioPresets.builtInStations.size, dao.observeCachedStations().first().size)
        val sampleEp = OfflineRadioPresets.builtInEpisodes.first()
        dao.upsertCachedEpisodes(listOf(RadioEpisodeCacheEntity.fromDoc(sampleEp)))
        assertEquals(1, dao.observeCachedEpisodes().first().size)
    }

    @Test
    fun audioHeaderValidation_acceptsRealHeadersAndRejectsGarbage() {
        assertTrue(OfflineRadioDownloadManager.isValidAudioHeader(byteArrayOf('I'.code.toByte(), 'D'.code.toByte(), '3'.code.toByte(), 0x03)))
        assertTrue(OfflineRadioDownloadManager.isValidAudioHeader(byteArrayOf(0xFF.toByte(), 0xFB.toByte(), 0x90.toByte(), 0x00)))
        assertTrue(OfflineRadioDownloadManager.isValidAudioHeader(byteArrayOf('O'.code.toByte(), 'g'.code.toByte(), 'g'.code.toByte(), 'S'.code.toByte())))
        assertTrue(
            OfflineRadioDownloadManager.isValidAudioHeader(
                byteArrayOf(0x00, 0x00, 0x00, 0x20, 'f'.code.toByte(), 't'.code.toByte(), 'y'.code.toByte(), 'p'.code.toByte())
            )
        )

        assertFalse(OfflineRadioDownloadManager.isValidAudioHeader("<html>Not found</html>".toByteArray()))
        assertFalse(OfflineRadioDownloadManager.isValidAudioHeader("{\"error\":\"404\"}".toByteArray()))
        assertFalse(OfflineRadioDownloadManager.isValidAudioHeader(byteArrayOf(0x01, 0x02)))
    }

    @Test
    fun buildOfflinePlaylistAndStorageSummary_onlyIncludeCompletedValidFilesSortedByOrder() {
        val manager = OfflineRadioDownloadManager(context, db.radioDao(), testScope)
        val station = OfflineRadioPresets.builtInStations.first { it.id == "quran_kareem" }

        val validFile1 = createDummyValidAudioFile("qk_fatiha.mp3", 12_000)
        val validFile2 = createDummyValidAudioFile("qk_yasin.mp3", 20_000)
        val tinyFile = createDummyValidAudioFile("qk_tiny.mp3", 500) // too small

        val downloads = listOf(
            RadioEpisodeDownloadEntity(
                episodeId = "qk_yasin",
                stationId = "quran_kareem",
                titleAr = "سورة يس",
                titleEn = "Ya-Sin",
                reciterNameAr = "العفاسي",
                reciterNameEn = "Al-Afasy",
                surahNumber = 36,
                ayahInfo = "1–83",
                audioUrl = "https://example.com/36.mp3",
                localFilePath = validFile2.absolutePath,
                downloadedBytes = validFile2.length(),
                totalBytes = validFile2.length(),
                integrityVerified = true,
                status = RadioDownloadStatus.COMPLETED.name,
                sortOrder = 2L
            ),
            RadioEpisodeDownloadEntity(
                episodeId = "qk_fatiha",
                stationId = "quran_kareem",
                titleAr = "سورة الفاتحة",
                titleEn = "Al-Fatihah",
                reciterNameAr = "العفاسي",
                reciterNameEn = "Al-Afasy",
                surahNumber = 1,
                ayahInfo = "1–7",
                audioUrl = "https://example.com/1.mp3",
                localFilePath = validFile1.absolutePath,
                downloadedBytes = validFile1.length(),
                totalBytes = validFile1.length(),
                integrityVerified = true,
                status = RadioDownloadStatus.COMPLETED.name,
                sortOrder = 1L
            ),
            RadioEpisodeDownloadEntity(
                episodeId = "qk_tiny",
                stationId = "quran_kareem",
                titleAr = "تالف",
                titleEn = "Corrupt",
                reciterNameAr = "العفاسي",
                reciterNameEn = "Al-Afasy",
                surahNumber = 2,
                ayahInfo = "1–5",
                audioUrl = "https://example.com/2.mp3",
                localFilePath = tinyFile.absolutePath,
                downloadedBytes = 500L,
                totalBytes = 500L,
                status = RadioDownloadStatus.COMPLETED.name,
                sortOrder = 3L
            ),
            RadioEpisodeDownloadEntity(
                episodeId = "qk_paused",
                stationId = "quran_kareem",
                titleAr = "متوقف",
                titleEn = "Paused",
                reciterNameAr = "العفاسي",
                reciterNameEn = "Al-Afasy",
                surahNumber = 55,
                ayahInfo = "1–78",
                audioUrl = "https://example.com/55.mp3",
                localFilePath = validFile1.absolutePath,
                downloadedBytes = 4_000L,
                totalBytes = 10_000L,
                status = RadioDownloadStatus.PAUSED.name,
                sortOrder = 4L
            )
        )

        val playlist = manager.buildOfflinePlaylist(station, downloads)
        assertEquals(listOf("qk_fatiha", "qk_yasin"), playlist.map { it.episodeId })

        val summary = manager.computeStorageSummary(downloads)
        assertEquals(2, summary.downloadedFilesCount)
        assertEquals(32_000L, summary.totalDownloadedBytes)
        assertEquals(1, summary.partialFilesCount)
        assertEquals(1, summary.offlineReadyStationsCount)
    }

    @Test
    fun mergeCatalog_preservesBuiltInAndAppliesRemoteOverrides() {
        val remoteStationOverride = OfflineRadioPresets.builtInStations
            .first { it.id == "seerah" }
            .copy(descriptionAr = "وصف محدث من الإدارة", isBuiltIn = false)
        val newRemoteStation = RadioStationDoc(
            id = "ramadan_special",
            nameAr = "إذاعة رمضان",
            nameEn = "Ramadan Radio",
            category = RadioCategory.LECTURES.key,
            sortOrder = 11L,
            enabled = true
        )

        val merged = OfflineRadioPresets.mergeStations(listOf(remoteStationOverride, newRemoteStation))
        assertEquals(OfflineRadioPresets.builtInStations.size + 1, merged.size)
        assertEquals("وصف محدث من الإدارة", merged.first { it.id == "seerah" }.descriptionAr)
        assertTrue(merged.any { it.id == "ramadan_special" })

        val newRemoteEpisode = RadioEpisodeDoc(
            id = "seerah_ep_1",
            stationId = "seerah",
            titleAr = "المولد النبوي الشريف",
            titleEn = "Birth of the Prophet",
            category = RadioCategory.SEERAH.key,
            audioUrl = "https://example.com/seerah_1.mp3",
            sortOrder = 1L
        )
        val mergedEpisodes = OfflineRadioPresets.mergeEpisodes(listOf(newRemoteEpisode))
        assertEquals(OfflineRadioPresets.builtInEpisodes.size + 1, mergedEpisodes.size)
        assertTrue(mergedEpisodes.any { it.id == "seerah_ep_1" })
    }

    @Test
    fun adminRadioPermission_respectsSectionGating() {
        val noPerm = AdminMemberDoc(id = "u1", permissions = listOf("themes"), enabled = true)
        val radioMod = AdminMemberDoc(id = "u2", permissions = listOf(AdminSection.RADIO.key), enabled = true)
        val disabledRadioMod = AdminMemberDoc(id = "u3", permissions = listOf(AdminSection.RADIO.key), enabled = false)
        val superAdmin = AdminMemberDoc(id = "u4", permissions = listOf("all"), enabled = true)

        assertFalse(noPerm.canAccess(AdminSection.RADIO, isBootstrapAdmin = false))
        assertTrue(radioMod.canAccess(AdminSection.RADIO, isBootstrapAdmin = false))
        assertFalse(disabledRadioMod.canAccess(AdminSection.RADIO, isBootstrapAdmin = false))
        assertTrue(superAdmin.canAccess(AdminSection.RADIO, isBootstrapAdmin = false))
        assertTrue(noPerm.canAccess(AdminSection.RADIO, isBootstrapAdmin = true))
    }
}
