package com.example

import android.content.Context
import android.graphics.Bitmap
import androidx.test.core.app.ApplicationProvider
import com.example.data.CachedAyahEntity
import com.example.data.ShareHelper
import com.example.model.AchievementsEngine
import com.example.model.ArabicTextNormalizer
import com.example.model.AzkarCategory
import com.example.model.AzkarData
import com.example.model.GoodDeedsCatalog
import com.example.model.HifzReviewItem
import com.example.model.HifzReviewScheduler
import com.example.model.OfflineGroundedAssistantRepository
import com.example.model.ReviewQuality
import com.example.model.ShareCardTheme
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class IslamicPlatformFeaturesRobolectricTest {

    @Test
    fun arabicTextNormalizer_stripsDiacriticsAndNormalizesHamza() {
        val uthmani = "بِسۡمِ ٱللَّهِ ٱلرَّحۡمَـٰنِ ٱلرَّحِيمِ"
        val spoken = "بسم الله الرحمن الرحيم"
        assertEquals(ArabicTextNormalizer.normalize(spoken), ArabicTextNormalizer.normalize(uthmani))
        assertEquals("ان الله", ArabicTextNormalizer.normalize("إِنَّ اللَّهَ"))
        assertEquals("صلاه", ArabicTextNormalizer.normalize("صَلاةٌ"))
    }

    @Test
    fun hifzReviewScheduler_spacedRepetitionTransitionsAndDueFilter() {
        val today = 20_000L
        val starter = HifzReviewItem(
            id = "test_1",
            surahNumber = 67,
            surahNameAr = "الملك",
            surahNameEn = "Al-Mulk",
            ayahStart = 1,
            ayahEnd = 5,
            masteryLevel = 0,
            intervalDays = 1,
            easeFactor = 2.5,
            nextReviewEpochDay = today
        )

        // First review GOOD -> interval 1 day, mastery 1
        val afterGood1 = HifzReviewScheduler.applyReview(starter, ReviewQuality.GOOD, todayEpochDay = today)
        assertEquals(1, afterGood1.masteryLevel)
        assertEquals(1, afterGood1.intervalDays)
        assertEquals(today + 1, afterGood1.nextReviewEpochDay)
        assertEquals(1, afterGood1.totalReviews)

        // Second review GOOD -> interval 3 days, mastery 2
        val afterGood2 = HifzReviewScheduler.applyReview(afterGood1, ReviewQuality.GOOD, todayEpochDay = today + 1)
        assertEquals(2, afterGood2.masteryLevel)
        assertEquals(3, afterGood2.intervalDays)

        // Third review EASY -> grows further and clamps mastery <= 5
        val afterEasy = HifzReviewScheduler.applyReview(afterGood2, ReviewQuality.EASY, todayEpochDay = today + 4)
        assertTrue(afterEasy.intervalDays > afterGood2.intervalDays)
        assertEquals(4, afterEasy.masteryLevel)

        // HARD resets interval to 1 and reduces mastery by 1
        val afterHard = HifzReviewScheduler.applyReview(afterEasy, ReviewQuality.HARD, todayEpochDay = today + 5)
        assertEquals(1, afterHard.intervalDays)
        assertEquals(3, afterHard.masteryLevel)

        // Due filter returns only items with nextReviewEpochDay <= today
        val list = listOf(starter, afterGood2)
        val due = HifzReviewScheduler.dueItems(list, todayEpochDay = today)
        assertEquals(1, due.size)
        assertEquals("test_1", due.first().id)
    }

    @Test
    fun achievementsEngine_strictlyDerivedFromRealStats() {
        val emptyBadges = AchievementsEngine.evaluate(
            totalPagesRead = 0,
            streakDays = 0,
            khatmahCompletedJuzCount = 0,
            tasbihTotal = 0L,
            bookmarksCount = 0,
            quizCompletedCount = 0,
            hifzReviewedCount = 0,
            deedsCompletedAllTime = 0
        )
        assertTrue(emptyBadges.none { it.unlocked })

        val progressed = AchievementsEngine.evaluate(
            totalPagesRead = 25,
            streakDays = 7,
            khatmahCompletedJuzCount = 15,
            tasbihTotal = 120L,
            bookmarksCount = 5,
            quizCompletedCount = 3,
            hifzReviewedCount = 6,
            deedsCompletedAllTime = 10
        )
        val unlockedIds = progressed.filter { it.unlocked }.map { it.id }.toSet()
        assertTrue("first_pages" in unlockedIds)
        assertTrue("juz_reader" in unlockedIds)
        assertTrue("streak_7" in unlockedIds)
        assertTrue("tasbih_100" in unlockedIds)
        assertFalse("tasbih_1000" in unlockedIds)
        assertTrue("bookmarks_5" in unlockedIds)
        assertTrue("quiz_master" in unlockedIds)
        assertTrue("hifz_reviewer" in unlockedIds)
        assertTrue("khatmah_half" in unlockedIds)
        assertFalse("khatmah_full" in unlockedIds)
        assertTrue("deeds_10" in unlockedIds)
    }

    @Test
    fun goodDeedsCatalog_filtersSeasonalChallengesAccurately() {
        val normalDay = GoodDeedsCatalog.activeChallengesFor(isFriday = false, hijriMonth = 2)
        assertTrue(normalDay.all { it.seasonTag == "daily" })

        val friday = GoodDeedsCatalog.activeChallengesFor(isFriday = true, hijriMonth = 2)
        assertTrue(friday.any { it.id == "deed_friday_kahf" })
        assertFalse(friday.any { it.id == "deed_ramadan_taraweeh" })

        val ramadan = GoodDeedsCatalog.activeChallengesFor(isFriday = false, hijriMonth = 9)
        assertTrue(ramadan.any { it.id == "deed_ramadan_taraweeh" })

        val hajj = GoodDeedsCatalog.activeChallengesFor(isFriday = false, hijriMonth = 12)
        assertTrue(hajj.any { it.id == "deed_hajj_takbeer" })
    }

    @Test
    fun offlineAssistant_isHonestAboutLiveAiAndReturnsVerifiedCitations() = runBlocking {
        val repo = OfflineGroundedAssistantRepository()
        assertFalse(repo.isLiveAiConnected)

        val reply = repo.ask("آيات عن الصبر", isArabic = true)
        assertFalse(reply.isLiveAiGenerated)
        assertTrue(reply.citations.isNotEmpty())
        assertTrue(reply.citations.any { it.reference.contains("٢:١٥٣") || it.reference.contains("٩٤:٥") })

        val cachedSample = listOf(
            CachedAyahEntity(
                surahNumber = 2,
                numberInSurah = 255,
                tafsirEdition = "ar.muyassar",
                translationEdition = "en.sahih",
                globalNumber = 262,
                surahNameAr = "سورة البقرة",
                surahNameEn = "Al-Baqarah",
                textUthmani = "اللَّهُ لَا إِلَٰهَ إِلَّا هُوَ الْحَيُّ الْقَيُّومُ",
                tafsirText = "آية الكرسي أعظم آية في القرآن الكريم.",
                translationText = "Allah - there is no deity except Him, the Ever-Living.",
                juz = 3,
                hizbQuarter = 17,
                page = 42
            )
        )
        val localSearchReply = repo.ask("الكرسي", isArabic = true, cachedAyahs = cachedSample)
        assertFalse(localSearchReply.isLiveAiGenerated)
        assertEquals(1, localSearchReply.citations.size)
        assertEquals("2:255", localSearchReply.citations.first().reference)
    }

    @Test
    fun expandedAzkarCategories_allHaveAuthenticTextAndReferences() {
        AzkarCategory.entries.forEach { cat ->
            val items = AzkarData.items.filter { it.category == cat }
            assertTrue("Category $cat must have items", items.isNotEmpty())
            items.forEach { z ->
                assertTrue(z.arabicText.isNotBlank())
                assertTrue(z.referenceAr.isNotBlank())
                assertTrue(z.referenceEn.isNotBlank())
                assertTrue(z.targetCount >= 1)
            }
        }
    }

    @Test
    fun shareHelper_rendersValidBitmapForAllFourThemesAndBothModes() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        ShareCardTheme.entries.forEach { theme ->
            val ayahBmp = ShareHelper.renderCardBitmap(
                context = context,
                mainText = "إِنَّ مَعَ الْعُسْرِ يُسْرًا",
                referenceText = "سورة الشرح • الآية ٦",
                subtitleText = "Indeed, with hardship will be ease.",
                theme = theme,
                isQuranAyah = true
            )
            assertNotNull(ayahBmp)
            assertEquals(1080, ayahBmp.width)
            assertEquals(1350, ayahBmp.height)
            assertEquals(Bitmap.Config.ARGB_8888, ayahBmp.config)
            ayahBmp.recycle()

            val zikrBmp = ShareHelper.renderCardBitmap(
                context = context,
                mainText = "اللَّهُمَّ إِنَّكَ عَفُوٌّ تُحِبُّ الْعَفْوَ فَاعْفُ عَنِّي.",
                referenceText = "دعاء ليلة القدر – رواه الترمذي",
                subtitleText = "",
                theme = theme,
                isQuranAyah = false
            )
            assertEquals(1080, zikrBmp.width)
            assertEquals(1350, zikrBmp.height)
            zikrBmp.recycle()
        }
    }
}
