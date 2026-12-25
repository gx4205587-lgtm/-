package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.AppPreferencesStore
import com.example.data.AzkarFavoriteEntity
import com.example.data.BackupAyahBookmark
import com.example.data.BackupHadithItem
import com.example.data.BackupRestoreManager
import com.example.data.CropIrrigationType
import com.example.data.EncyclopediaDb
import com.example.data.EncyclopediaRepository
import com.example.data.HadithBookmarkEntity
import com.example.data.NisabStandard
import com.example.data.QuranTasmeeEngine
import com.example.data.TasmeeSessionEntity
import com.example.data.ZakatCalculatorEngine
import com.example.data.ZakatInput
import com.example.model.AdminSection
import com.example.model.AuthenticEditions
import com.example.model.BookmarkDoc
import com.example.model.HadithEncyclopediaData
import com.example.model.HifzReviewItem
import com.example.model.IslamicLibraryData
import com.example.model.OfflineRadioPresets
import com.example.model.RadioCategory
import com.example.model.UserProfile
import com.example.model.UserReportStatus
import com.example.model.UserReportType
import com.example.ui.stringsForLanguage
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
class Phase2EncyclopediaUiAndFlowRobolectricTest {

    private lateinit var context: Context
    private lateinit var encyclopediaDb: EncyclopediaDb
    private lateinit var encyclopediaRepo: EncyclopediaRepository
    private lateinit var prefsStore: AppPreferencesStore

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        encyclopediaDb = Room.inMemoryDatabaseBuilder(context, EncyclopediaDb::class.java)
            .allowMainThreadQueries()
            .build()
        encyclopediaRepo = EncyclopediaRepository(encyclopediaDb.encyclopediaDao())
        prefsStore = AppPreferencesStore(context)
    }

    @After
    fun tearDown() {
        encyclopediaDb.close()
    }

    @Test
    fun backupRestore_jsonRoundTrip_andNonDestructiveMergePreservesExistingAndUnionsKhatmah() = runBlocking {
        // Prepare state to export
        encyclopediaRepo.toggleHadithBookmark("h_bukhari_1", "صحيح البخاري", "إنما الأعمال بالنيات")
        encyclopediaRepo.toggleAzkarFavorite("morning_1", "morning")
        encyclopediaRepo.toggleLibraryBookmark("asma_1", "asma", "الله", "Allah", "١/٩٩")
        prefsStore.saveHifzItems(
            listOf(
                HifzReviewItem(
                    id = "hifz_export_1",
                    surahNumber = 112,
                    surahNameAr = "الإخلاص",
                    surahNameEn = "Al-Ikhlas",
                    ayahStart = 1,
                    ayahEnd = 4
                )
            )
        )

        val exportProfile = UserProfile(
            userId = "local_guest_user",
            language = "ar",
            khatmahTargetDays = 30L,
            khatmahCompletedJuz = listOf(1L, 2L, 3L),
            tasbihTotal = 250L
        )
        val exportBookmarks = listOf(
            BookmarkDoc(
                id = "s18_a10",
                surahNumber = 18L,
                surahNameAr = "الكهف",
                surahNameEn = "Al-Kahf",
                ayahNumber = 10L,
                ayahText = "رَبَّنَا آتِنَا مِن لَّدُنكَ رَحْمَةً",
                page = 294L,
                juz = 15L
            )
        )

        val payload = BackupRestoreManager.buildCurrentBackup(exportProfile, exportBookmarks, encyclopediaRepo, prefsStore)
        val json = BackupRestoreManager.encodePayload(payload)
        val decoded = BackupRestoreManager.decodePayload(json).getOrThrow()
        assertEquals(exportProfile.khatmahCompletedJuz.map { it.toInt() }, decoded.khatmahCompletedJuz)
        assertEquals(1, decoded.ayahBookmarks.size)
        assertEquals(1, decoded.hadithBookmarks.size)

        // Reset local DB & create *new* current user records before restore to prove non-destructive merge
        val freshDb = Room.inMemoryDatabaseBuilder(context, EncyclopediaDb::class.java)
            .allowMainThreadQueries()
            .build()
        try {
            val freshRepo = EncyclopediaRepository(freshDb.encyclopediaDao())
            freshRepo.toggleHadithBookmark("h_existing_99", "صحيح مسلم", "حديث حالي")
            val currentExistingBookmarks = listOf(
                BookmarkDoc(id = "s2_a255", surahNumber = 2L, ayahNumber = 255L, surahNameAr = "البقرة", ayahText = "آية الكرسي")
            )
            val currentProfile = UserProfile(
                userId = "local_guest_user",
                khatmahTargetDays = 30L,
                khatmahCompletedJuz = listOf(4L, 5L),
                tasbihTotal = 500L
            )

            val mergedAddedBookmarks = mutableListOf<BackupAyahBookmark>()
            var mergedJuzResult = emptyList<Long>()
            var mergedTasbihResult = 0L

            val summary = BackupRestoreManager.restoreNonDestructive(
                payload = decoded,
                currentBookmarks = currentExistingBookmarks,
                currentProfile = currentProfile,
                encyclopediaRepo = freshRepo,
                prefs = prefsStore,
                onMergeAyahBookmark = { mergedAddedBookmarks += it },
                onMergeProfileKhatmah = { _, mergedJuz, maxTasbih ->
                    mergedJuzResult = mergedJuz
                    mergedTasbihResult = maxTasbih
                }
            )

            assertEquals(1, summary.addedAyahBookmarks)
            assertEquals(1, summary.addedHadithBookmarks)
            assertEquals(1, summary.addedAzkarFavorites)
            assertEquals(1, summary.addedLibraryBookmarks)
            assertEquals(listOf(1L, 2L, 3L, 4L, 5L), mergedJuzResult)
            assertEquals(500L, mergedTasbihResult) // preserved higher existing tasbih count

            val afterHadith = freshRepo.hadithBookmarksFlow.first()
            assertEquals(2, afterHadith.size) // Both existing + restored preserved!
            assertTrue(afterHadith.any { it.hadithId == "h_existing_99" })
            assertTrue(afterHadith.any { it.hadithId == "h_bukhari_1" })
        } finally {
            freshDb.close()
        }
    }

    @Test
    fun tasmeeEngine_andEncyclopediaRepo_flagsMistakesAndSavesSessionHistory() = runBlocking {
        val reference = "بِسْمِ اللَّهِ الرَّحْمَٰنِ الرَّحِيمِ الْحَمْدُ لِلَّهِ رَبِّ الْعَالَمِينَ"
        val weakRecitation = "بسم الله الرحمن الحين" // missing & substituted words

        val eval = QuranTasmeeEngine.evaluate(
            surahNumber = 1,
            ayahStart = 1,
            ayahEnd = 2,
            referenceText = reference,
            recitedText = weakRecitation
        )
        assertTrue(eval.isValidInput)
        assertTrue("Weak recitation must trigger needsReview", eval.needsReview)
        assertTrue("Accuracy must be < 85", eval.accuracyPercent < 85)
        assertTrue("Weak words list should not be empty", eval.weakWords.isNotEmpty())

        encyclopediaRepo.saveTasmeeSession(
            TasmeeSessionEntity(
                id = "tasmee_test_1",
                surahNumber = 1,
                surahNameAr = "سورة الفاتحة",
                ayahStart = 1,
                ayahEnd = 2,
                accuracyPercent = eval.accuracyPercent,
                mistakeCount = eval.missedCount + eval.substitutedCount,
                totalWords = eval.expectedWordsCount,
                weakWordsCsv = eval.weakWords.joinToString(" | ")
            )
        )
        val saved = encyclopediaRepo.tasmeeSessionsFlow.first()
        assertEquals(1, saved.size)
        assertEquals(eval.accuracyPercent, saved.first().accuracyPercent)
    }

    @Test
    fun multiLanguage_stringsForLanguage_supportsAllSixLanguagesAndTranslations() {
        val expectedCodes = listOf("ar", "en", "fr", "tr", "ur", "id")
        expectedCodes.forEach { code ->
            val s = stringsForLanguage(code)
            assertTrue("appName should not be blank for $code", s.appName.isNotBlank())
            assertTrue("navHome should not be blank for $code", s.navHome.isNotBlank())
            assertTrue("qiblaCompass should not be blank for $code", s.qiblaCompass.isNotBlank())
            assertTrue("khatmahTitle should not be blank for $code", s.khatmahTitle.isNotBlank())
        }
        assertTrue(stringsForLanguage("ar").isArabic)
        assertFalse(stringsForLanguage("fr").isArabic)

        val translationIds = AuthenticEditions.translationEditions.map { it.id }.toSet()
        assertTrue(translationIds.contains("en.sahih"))
        assertTrue(translationIds.contains("fr.hamidullah"))
        assertTrue(translationIds.contains("tr.diyanet"))
        assertTrue(translationIds.contains("ur.jalandhry"))
        assertTrue(translationIds.contains("id.indonesian"))
        assertTrue(translationIds.contains("es.cortes"))
        assertTrue(translationIds.contains("de.aburida"))
    }

    @Test
    fun audioLibrary_builtInEpisodes_coversRuqyahSeerahTajweedWithHttps() {
        val episodes = OfflineRadioPresets.builtInEpisodes
        val categories = episodes.map { it.category }.toSet()
        assertTrue(categories.contains(RadioCategory.RUQYAH.key))
        assertTrue(categories.contains(RadioCategory.SEERAH.key))
        assertTrue(categories.contains(RadioCategory.TAJWEED.key))

        episodes.filter {
            it.stationId in setOf("ruqyah_shariah", "seerah", "tajweed_learning")
        }.forEach { ep ->
            assertTrue("Episode ${ep.id} URL must be https", ep.audioUrl.startsWith("https://"))
            assertTrue("Episode ${ep.id} must be licenseVerified", ep.licenseVerified)
            assertTrue("Episode ${ep.id} must allow offline download", ep.downloadAllowed)
        }
    }

    @Test
    fun encyclopediaModels_hadithAsmaZakatAndAdminSections_areAuthenticAndConsistent() {
        val hadiths = HadithEncyclopediaData.allHadiths
        assertTrue("Expected curated Hadith encyclopedia entries", hadiths.size >= 15)
        hadiths.forEach { h ->
            assertTrue("Hadith ${h.id} must have Arabic text", h.arabicText.isNotBlank())
            assertTrue("Hadith ${h.id} must have Takhrij", h.takhrijAr.isNotBlank())
            assertTrue("Hadith ${h.id} must have narrator", h.narratorAr.isNotBlank())
            assertTrue("Hadith ${h.id} must have grade", h.grade.labelAr.isNotBlank())
        }

        assertEquals(99, IslamicLibraryData.asmaAlHusna.size)
        assertTrue(IslamicLibraryData.seerahChapters.size >= 5)
        assertTrue(IslamicLibraryData.prophetStories.size >= 5)
        assertTrue(IslamicLibraryData.trustedBooks.size >= 3)

        val zakatSilver = ZakatCalculatorEngine.calculate(
            ZakatInput(
                nisabStandard = NisabStandard.SILVER_595G,
                silverPricePerGram = 4.0, // Nisab = 2380
                cashAndBank = 10000.0,
                cropHarvestKg = 1000.0,
                cropIrrigation = CropIrrigationType.IRRIGATED
            )
        )
        assertEquals(2380.0, zakatSilver.nisabThresholdValue, 0.01)
        assertTrue(zakatSilver.meetsWealthNisab)
        assertEquals(250.0, zakatSilver.wealthZakatDue, 0.01)
        assertEquals(50.0, zakatSilver.cropZakatKg, 0.01)

        assertTrue(AdminSection.ENCYCLOPEDIA.key == "encyclopedia")
        assertTrue(AdminSection.REPORTS.key == "reports")
        assertEquals(4, UserReportType.entries.size)
        assertEquals(4, UserReportStatus.entries.size)
    }
}
