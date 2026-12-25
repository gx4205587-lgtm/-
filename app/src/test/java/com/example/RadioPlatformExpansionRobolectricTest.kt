package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.AudioPlayerController
import com.example.data.AudioPlayerState
import com.example.data.Mp3QuranRadioApi
import com.example.data.OfflineRadioDb
import com.example.data.PersonalRadioStationEntity
import com.example.data.PersonalRadioTrackEntity
import com.example.data.RadioStationCacheEntity
import com.example.model.OfflineRadioPresets
import com.example.model.RadioCatalogValidator
import com.example.model.RadioCategory
import com.example.model.RadioCountry
import com.example.model.RadioHealthStatus
import com.example.model.RadioStationDoc
import com.example.model.RadioStreamFormat
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class RadioPlatformExpansionRobolectricTest {

    private lateinit var db: OfflineRadioDb

    @Before
    fun setUp() {
        val ctx = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(ctx, OfflineRadioDb::class.java)
            .allowMainThreadQueries()
            .build()
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun expandedCategoriesAndCountriesArePresent() {
        assertTrue(RadioCategory.HADITH.key in RadioCategory.VALID_KEYS)
        assertTrue(RadioCategory.RUQYAH.key in RadioCategory.VALID_KEYS)
        assertTrue(RadioCategory.TAJWEED.key in RadioCategory.VALID_KEYS)
        val requiredCountries = setOf("SA", "EG", "AE", "KW", "QA", "YE", "JO", "MA")
        val presetCodes = OfflineRadioPresets.builtInStations.map { it.countryCode }.toSet()
        assertTrue("Built-in stations must cover required Arab countries", presetCodes.containsAll(requiredCountries))
    }

    @Test
    fun builtInStationsHaveNoFakeStreamsAndReportHonestHealth() {
        OfflineRadioPresets.builtInStations.forEach { st ->
            assertTrue("Station ${st.id} failed validator", RadioCatalogValidator.isValidStation(st))
            if (st.liveStreamUrl.isBlank()) {
                assertEquals(
                    "Unconfigured stream ${st.id} must report UNAVAILABLE",
                    RadioHealthStatus.UNAVAILABLE,
                    st.effectiveHealthStatus
                )
            } else {
                assertTrue("Live URL must be HTTPS for ${st.id}", st.liveStreamUrl.startsWith("https://"))
            }
        }
    }

    @Test
    fun validatorRejectsInsecureLogoAndInvalidEnums() {
        val valid = RadioStationDoc(
            id = "test_ok",
            nameAr = "إذاعة اختبار",
            nameEn = "Test Radio",
            category = RadioCategory.HADITH.key,
            liveStreamUrl = "https://example.com/live.mp3",
            logoUrl = "https://example.com/logo.png",
            streamFormat = RadioStreamFormat.AAC.key,
            healthStatus = RadioHealthStatus.WORKING.key
        )
        assertTrue(RadioCatalogValidator.isValidStation(valid))
        assertFalse(RadioCatalogValidator.isValidStation(valid.copy(logoUrl = "http://insecure.example/logo.png")))
        assertFalse(RadioCatalogValidator.isValidStation(valid.copy(streamFormat = "wma")))
        assertFalse(RadioCatalogValidator.isValidStation(valid.copy(healthStatus = "broken")))
    }

    @Test
    fun mp3QuranParserFiltersInsecureUrlsAndClassifiesMetadata() {
        val arJson = """
            {
              "radios": [
                {"id": 1, "name": "إذاعة القرآن الكريم - السعودية", "url": "https://stream.example.org/saudi.mp3"},
                {"id": 2, "name": "إذاعة الرقية الشرعية", "url": "https://stream.example.org/ruqyah.m3u8"},
                {"id": 3, "name": "إذاعة غير آمنة", "url": "http://insecure.example.org/bad.mp3"},
                {"id": 4, "name": "مكررة", "url": "https://stream.example.org/saudi.mp3"},
                {"id": 5, "name": "إذاعة الحديث النبوي - مصر", "url": "https://stream.example.org/hadith.aac"}
              ]
            }
        """.trimIndent()
        val enJson = """
            {
              "radios": [
                {"id": 1, "name": "Saudi Quran Radio"},
                {"id": 2, "name": "Ruqyah Shariah Radio"},
                {"id": 5, "name": "Hadith Radio Egypt"}
              ]
            }
        """.trimIndent()

        val parsed = Mp3QuranRadioApi.parseRadiosJson(arJson, enJson)
        assertEquals(3, parsed.size)

        val sa = parsed[0]
        assertEquals(RadioCountry.SA.code, sa.countryCode)
        assertEquals(RadioCategory.QURAN.key, sa.category)
        assertEquals(RadioStreamFormat.MP3.key, sa.streamFormat)

        val ruqyah = parsed[1]
        assertEquals(RadioCategory.RUQYAH.key, ruqyah.category)
        assertEquals(RadioStreamFormat.HLS.key, ruqyah.streamFormat)

        val hadith = parsed[2]
        assertEquals(RadioCategory.HADITH.key, hadith.category)
        assertEquals(RadioCountry.EG.code, hadith.countryCode)
        assertEquals(RadioStreamFormat.AAC.key, hadith.streamFormat)
    }

    @Test
    fun personalCustomStationAndTracksPersistAndResolveOfflineEpisodes() = runBlocking {
        val dao = db.radioDao()
        val station = PersonalRadioStationEntity(
            id = "custom_morning",
            nameAr = "إذاعة الصباح الخاصة",
            nameEn = "Morning Personal Radio",
            descriptionAr = "مختارات الصباح",
            descriptionEn = "Morning picks",
            createdAtMs = 1000L
        )
        dao.upsertPersonalStation(station)
        dao.upsertPersonalTracks(
            listOf(
                PersonalRadioTrackEntity(
                    id = "t1", stationId = station.id, reciterEdition = "ar.alafasy",
                    reciterNameAr = "العفاسي", reciterNameEn = "Al-Afasy",
                    surahNumber = 36, surahTitleAr = "يس", surahTitleEn = "Ya-Sin", sortOrder = 1L
                ),
                PersonalRadioTrackEntity(
                    id = "t2", stationId = station.id, reciterEdition = "ar.husary",
                    reciterNameAr = "الحصري", reciterNameEn = "Al-Husary",
                    surahNumber = 67, surahTitleAr = "الملك", surahTitleEn = "Al-Mulk", sortOrder = 2L
                )
            )
        )

        val stations = dao.getAllPersonalStations()
        assertEquals(1, stations.size)
        val tracks = dao.getPersonalTracks(station.id)
        assertEquals(2, tracks.size)
        assertEquals(36, tracks[0].surahNumber)
        assertEquals(67, tracks[1].surahNumber)

        val ep = tracks[0].toDoc().toEpisodeDoc()
        assertTrue(ep.audioUrl.startsWith("https://"))
        assertTrue(ep.isDownloadEligible)

        // Update health status on cached station
        dao.upsertCachedStations(
            listOf(RadioStationCacheEntity.fromDoc(OfflineRadioPresets.builtInStations.first()))
        )
        dao.updateStationHealth("quran_kareem", RadioHealthStatus.PAUSED.key, 99999L)
        val updated = dao.observeCachedStations().first().first { it.id == "quran_kareem" }
        assertEquals(RadioHealthStatus.PAUSED.key, updated.healthStatus)
        assertEquals(99999L, updated.lastCheckedAtMs)

        // Cleanup personal station
        dao.deleteAllPersonalTracksForStation(station.id)
        dao.deletePersonalStation(station.id)
        assertTrue(dao.getAllPersonalStations().isEmpty())
        assertTrue(dao.getPersonalTracks(station.id).isEmpty())
    }

    @Test
    fun playerStateDefaultsSupportVolumeAndLiveTimeout() {
        val state = AudioPlayerState()
        assertEquals(1.0f, state.volume, 0.001f)
        assertFalse(state.liveStreamTimedOut)
        assertTrue(AudioPlayerController.LIVE_STREAM_TIMEOUT_MS >= 8_000L)
    }
}
