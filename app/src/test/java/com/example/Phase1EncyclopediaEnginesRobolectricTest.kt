package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.AzkarFavoriteEntity
import com.example.data.CropIrrigationType
import com.example.data.EncyclopediaDb
import com.example.data.EncyclopediaRepository
import com.example.data.EncyclopediaSnapshot
import com.example.data.HadithBookmarkEntity
import com.example.data.MasterAyahEntity
import com.example.data.NisabStandard
import com.example.data.OfflineContentPackEntity
import com.example.data.QuranTasmeeEngine
import com.example.data.SearchHitKind
import com.example.data.ShareCardCategory
import com.example.data.ShareHelper
import com.example.data.TasmeeWordStatus
import com.example.data.UnifiedSearchEngine
import com.example.data.ZakatCalculatorEngine
import com.example.data.ZakatInput
import com.example.data.ZakatRecordEntity
import com.example.model.HadithEncyclopediaData
import com.example.model.IslamicLibraryData
import com.example.model.ShareCardTheme
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class Phase1EncyclopediaEnginesRobolectricTest {

    private lateinit var context: Context
    private lateinit var db: EncyclopediaDb
    private lateinit var repo: EncyclopediaRepository

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        db = Room.inMemoryDatabaseBuilder(context, EncyclopediaDb::class.java)
            .allowMainThreadQueries()
            .build()
        repo = EncyclopediaRepository(db.encyclopediaDao())
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun tasmeeEngine_exactRecitationWithoutTashkeel_scores100AndNoReviewNeeded() {
        val reference = "قُلْ هُوَ اللَّهُ أَحَدٌ ۝ اللَّهُ الصَّمَدُ"
        val spoken = "قل هو الله احد الله الصمد"

        val result = QuranTasmeeEngine.evaluate(
            surahNumber = 112,
            ayahStart = 1,
            ayahEnd = 2,
            referenceText = reference,
            recitedText = spoken
        )

        assertTrue(result.isValidInput)
        assertEquals(6, result.expectedWordsCount)
        assertEquals(6, result.correctCount)
        assertEquals(0, result.missedCount)
        assertEquals(0, result.substitutedCount)
        assertEquals(0, result.extraCount)
        assertEquals(100, result.accuracyPercent)
        assertFalse(result.needsReview)
        assertTrue(result.weakWords.isEmpty())
    }

    @Test
    fun tasmeeEngine_detectsMissingSubstitutedAndExtraWordsHonestly() {
        val reference = "الْحَمْدُ لِلَّهِ رَبِّ الْعَالَمِينَ الرَّحْمَٰنِ الرَّحِيمِ"
        // Missed "لله", substituted "العالمين" -> "الكريمين", extra word "جدا"
        val spoken = "الحمد رب الكريمين الرحمن الرحيم جدا"

        val result = QuranTasmeeEngine.evaluate(
            surahNumber = 1,
            ayahStart = 2,
            ayahEnd = 3,
            referenceText = reference,
            recitedText = spoken
        )

        assertTrue(result.isValidInput)
        assertTrue(result.missedCount >= 1)
        assertTrue(result.substitutedCount >= 1)
        assertTrue(result.extraCount >= 1)
        assertTrue("Expected needsReview when errors occur", result.needsReview)
        assertTrue(result.accuracyPercent in 1..84)
        assertTrue(result.weakWords.isNotEmpty())
        assertTrue(result.tokens.any { it.status == TasmeeWordStatus.MISSED })
        assertTrue(result.tokens.any { it.status == TasmeeWordStatus.SUBSTITUTED })
        assertTrue(result.tokens.any { it.status == TasmeeWordStatus.EXTRA })
    }

    @Test
    fun tasmeeEngine_blankInput_returnsZeroAndInvalidInput() {
        val result = QuranTasmeeEngine.evaluate(
            surahNumber = 112,
            ayahStart = 1,
            ayahEnd = 1,
            referenceText = "قُلْ هُوَ اللَّهُ أَحَدٌ",
            recitedText = "   "
        )

        assertFalse(result.isValidInput)
        assertEquals(0, result.accuracyPercent)
        assertTrue(result.needsReview)
    }

    @Test
    fun zakatCalculator_belowNisab_returnsZeroDue() {
        val res = ZakatCalculatorEngine.calculate(
            ZakatInput(
                cashAndBank = 5000.0,
                shortTermDebts = 1000.0,
                goldPricePerGram24k = 85.0, // Nisab = 7225
                nisabStandard = NisabStandard.GOLD_85G
            )
        )
        assertEquals(4000.0, res.netZakatableWealth, 0.01)
        assertEquals(7225.0, res.nisabThresholdValue, 0.01)
        assertFalse(res.meetsWealthNisab)
        assertEquals(0.0, res.wealthZakatDue, 0.01)
    }

    @Test
    fun zakatCalculator_aboveNisabWithGoldKaratsAndCrops_calculatesExactRates() {
        val res = ZakatCalculatorEngine.calculate(
            ZakatInput(
                cashAndBank = 10000.0,
                gold24kGrams = 50.0, // 50 * 80 = 4000
                gold21kGrams = 24.0, // 21g pure * 80 = 1680
                tradeGoodsValue = 6000.0,
                shortTermDebts = 1680.0,
                goldPricePerGram24k = 80.0, // Nisab = 6800
                nisabStandard = NisabStandard.GOLD_85G,
                cropHarvestKg = 1000.0,
                cropValuePerKg = 2.0,
                cropIrrigation = CropIrrigationType.IRRIGATED // 5%
            )
        )
        assertEquals(20000.0, res.netZakatableWealth, 0.01)
        assertTrue(res.meetsWealthNisab)
        assertEquals(500.0, res.wealthZakatDue, 0.01) // 2.5% of 20,000
        assertTrue(res.meetsCropNisab)
        assertEquals(50.0, res.cropZakatKg, 0.01)
        assertEquals(100.0, res.cropZakatValue, 0.01)
        assertEquals(600.0, res.totalFinancialZakatDue, 0.01)
    }

    @Test
    fun encyclopediaCatalogs_andUnifiedSearch_areAuthenticAndSearchable() {
        // Complete 99 Names
        assertEquals(99, IslamicLibraryData.asmaAlHusna.size)
        assertEquals((1..99).toSet(), IslamicLibraryData.asmaAlHusna.map { it.number }.toSet())
        assertTrue(IslamicLibraryData.seerahChapters.size >= 5)
        assertTrue(IslamicLibraryData.prophetStories.size >= 5)
        assertTrue(IslamicLibraryData.trustedBooks.all { it.licenseInfo.isNotBlank() && it.chapters.isNotEmpty() })

        // Verified Hadiths
        assertTrue(HadithEncyclopediaData.allHadiths.size >= 20)
        assertTrue(HadithEncyclopediaData.allHadiths.all {
            it.takhrijAr.isNotBlank() && it.hadithNumber.isNotBlank() && it.narratorAr.isNotBlank()
        })

        val quranSample = listOf(
            MasterAyahEntity(
                globalNumber = 1,
                surahNumber = 1,
                numberInSurah = 1,
                surahNameAr = "سورة الفاتحة",
                surahNameEn = "Al-Fatihah",
                textUthmani = "بِسْمِ اللَّهِ الرَّحْمَٰنِ الرَّحِيمِ",
                juz = 1,
                hizbQuarter = 1,
                page = 1
            )
        )
        val tafsirSample = mapOf(1 to "أبدأ تلاوة القرآن باسم الله مستعيناً به الرحمن الرحيم")

        val allHits = UnifiedSearchEngine.search(
            query = "الرحمن",
            scope = SearchHitKind.ALL,
            quranAyahs = quranSample,
            tafsirTextsByGlobal = tafsirSample
        )
        assertTrue(allHits.any { it.kind == SearchHitKind.QURAN })
        assertTrue(allHits.any { it.kind == SearchHitKind.TAFSIR })
        assertTrue(allHits.any { it.kind == SearchHitKind.HADITH })
        assertTrue(allHits.any { it.kind == SearchHitKind.LIBRARY })

        val intentionsHadithHits = UnifiedSearchEngine.search(
            query = "الاعمال بالنيات",
            scope = SearchHitKind.HADITH
        )
        assertTrue(intentionsHadithHits.isNotEmpty())
    }

    @Test
    fun shareHelper_rendersBitmapsForAllCategories() {
        ShareCardCategory.entries.forEach { cat ->
            val bmp = ShareHelper.renderCardBitmap(
                context = context,
                mainText = "إِنَّمَا الأَعْمَالُ بِالنِّيَّاتِ",
                referenceText = "متفق عليه • البخاري (١)",
                subtitleText = "Actions are judged by intentions.",
                theme = ShareCardTheme.EMERALD_GOLD,
                isQuranAyah = (cat == ShareCardCategory.QURAN_AYAH),
                category = cat
            )
            assertNotNull(bmp)
            assertEquals(1080, bmp.width)
            assertEquals(1350, bmp.height)
            bmp.recycle()
        }
    }

    @Test
    fun encyclopediaDb_crudAndNonDestructiveMerge_preservesExistingData() = runBlocking {
        repo.toggleHadithBookmark("h_intentions_1", "صحيح البخاري", "إنما الأعمال بالنيات")
        repo.toggleAzkarFavorite("morning_1", "morning")
        repo.markPackDownloaded(
            OfflineContentPackEntity(
                packId = "hadith_core",
                kind = "hadith",
                titleAr = "موسوعة الحديث",
                titleEn = "Hadith Encyclopedia",
                itemCount = 25,
                sizeBytes = 64000L
            )
        )
        repo.saveZakatRecord(
            ZakatRecordEntity(
                id = "z1",
                nisabStandard = "gold_85g",
                nisabThreshold = 7000.0,
                netWealth = 10000.0,
                zakatDue = 250.0,
                currencyCode = "USD",
                summaryNote = "Annual Zakat"
            )
        )

        // Merge incoming snapshot containing 1 duplicate + 1 new item
        val incoming = EncyclopediaSnapshot(
            hadithBookmarks = listOf(
                HadithBookmarkEntity("h_intentions_1", "OVERWRITE_SHOULD_NOT_HAPPEN", "Old"),
                HadithBookmarkEntity("h_best_quran_5027", "صحيح البخاري", "خيركم من تعلم القرآن")
            ),
            azkarFavorites = listOf(
                AzkarFavoriteEntity("evening_1", "evening")
            )
        )
        repo.mergeSnapshotNonDestructive(incoming)

        val snap = repo.getAllSnapshotData()
        assertEquals(2, snap.hadithBookmarks.size)
        assertEquals(
            "Existing bookmark must not be overwritten during non-destructive merge",
            "صحيح البخاري",
            snap.hadithBookmarks.first { it.hadithId == "h_intentions_1" }.collectionAr
        )
        assertEquals(2, snap.azkarFavorites.size)
        assertEquals(1, snap.zakatRecords.size)
    }
}
