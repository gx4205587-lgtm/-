package com.example

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.AyahNoteEntity
import com.example.data.QuranAuditLogEntity
import com.example.data.QuranCacheDb
import com.example.data.QuranSourceMetaEntity
import com.example.model.AyahDetail
import com.example.model.MadinahMushafReference
import com.example.model.QuranIntegrityEngine
import com.example.model.TajweedHighlighter
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class MushafIntegrityRobolectricTest {

    private lateinit var db: QuranCacheDb

    @Before
    fun setup() {
        db = Room.inMemoryDatabaseBuilder(
            ApplicationProvider.getApplicationContext(),
            QuranCacheDb::class.java
        ).allowMainThreadQueries().build()
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun madinahReference_countsMatchCanonical114And6236() {
        assertEquals(115, MadinahMushafReference.SURAH_AYAH_COUNTS.size) // index 0 unused
        val total = (1..114).sumOf { MadinahMushafReference.SURAH_AYAH_COUNTS[it] }
        assertEquals(MadinahMushafReference.EXPECTED_TOTAL_AYAHS, total)
        assertEquals(6236, total)
        assertEquals(15, MadinahMushafReference.SAJDA_AYAH_REFS.size)
    }

    @Test
    fun madinahReference_pageIndicesAreBoundedAndMonotonic() {
        var prevSurahPage = 1
        for (s in 1..114) {
            val p = MadinahMushafReference.startPageForSurah(s)
            assertTrue("Surah $s page $p out of range", p in 1..604)
            assertTrue("Surah $s page $p decreased from $prevSurahPage", p >= prevSurahPage)
            prevSurahPage = p
        }

        var prevJuzPage = 1
        for (j in 1..30) {
            val p = MadinahMushafReference.startPageForJuz(j)
            assertTrue("Juz $j page $p out of range", p in 1..604)
            assertTrue("Juz $j page $p decreased from $prevJuzPage", p >= prevJuzPage)
            prevJuzPage = p
            assertEquals(j, MadinahMushafReference.juzForPage(p))
        }

        var prevHizbPage = 1
        for (h in 1..60) {
            val p = MadinahMushafReference.startPageForHizb(h)
            assertTrue("Hizb $h page $p out of range", p in 1..604)
            assertTrue("Hizb $h page $p decreased from $prevHizbPage", p >= prevHizbPage)
            prevHizbPage = p
            assertEquals(h, MadinahMushafReference.hizbForPage(p))
        }
    }

    @Test
    fun integrityEngine_verifiesCompleteDatasetAndProducesDeterministicSha256() {
        val full = buildSyntheticFullQuran()
        val report1 = QuranIntegrityEngine.verifyFullQuran(full)
        val report2 = QuranIntegrityEngine.verifyFullQuran(full.reversed())

        assertTrue("Expected full valid report, got: ${report1.summaryEn}", report1.verified)
        assertEquals(114, report1.surahCount)
        assertEquals(6236, report1.ayahCount)
        assertTrue(report1.sha256Checksum.length == 64)
        assertEquals(report1.sha256Checksum, report2.sha256Checksum)
    }

    @Test
    fun integrityEngine_blocksMissingDuplicateAndBlankAyahs() {
        val full = buildSyntheticFullQuran().toMutableList()
        // Remove last ayah (missing)
        full.removeAt(full.lastIndex)
        // Duplicate first ayah
        full.add(full.first())
        // Blank text corruption
        full[1] = full[1].copy(textUthmani = "   ")

        val report = QuranIntegrityEngine.verifyFullQuran(full)
        assertFalse(report.verified)
        assertTrue(report.mismatchedSurahCounts.isNotEmpty())
        assertTrue(report.duplicateKeys.contains("1:1"))
        assertTrue(report.emptyOrMalformedKeys.isNotEmpty())
        assertNotEquals(report.sha256Checksum, QuranIntegrityEngine.computeSha256(buildSyntheticFullQuran()))
    }

    @Test
    fun tajweedHighlighter_preservesEveryCharacterWithoutModification() {
        val samples = listOf(
            "بِسْمِ ٱللَّهِ ٱلرَّحْمَٰنِ ٱلرَّحِيمِ",
            "قُلْ هُوَ ٱللَّهُ أَحَدٌ ۝ ٱللَّهُ ٱلصَّمَدُ",
            "إِنَّا أَعْطَيْنَٰكَ ٱلْكَوْثَرَ ۖ فَصَلِّ لِرَبِّكَ وَٱنْحَرْ",
            "مِنۢ بَعْدِ وَصِيَّةٍ يُوصَىٰ بِهَآ أَوْ دَيْنٍ ۗ"
        )
        for (sample in samples) {
            val annotatedLight = TajweedHighlighter.buildAnnotated(sample, enabled = true, isDark = false)
            val annotatedDark = TajweedHighlighter.buildAnnotated(sample, enabled = true, isDark = true)
            assertEquals("Light Tajweed altered characters!", sample, annotatedLight.text)
            assertEquals("Dark Tajweed altered characters!", sample, annotatedDark.text)
        }
        val waqfInfos = TajweedHighlighter.extractWaqfInfos("وَٱلْعَصْرِ ۖ إِنَّ ٱلْإِنسَٰنَ ۗ لَفِى خُسْرٍ ۩")
        assertTrue(waqfInfos.size >= 3)
    }

    @Test
    fun stripBismillah_preservesFatihahAndTawbahAndStripsOthers() {
        val bismillah = "بِسْمِ ٱللَّهِ ٱلرَّحْمَٰنِ ٱلرَّحِيمِ"
        assertEquals(
            bismillah,
            MadinahMushafReference.stripBismillahPrefixIfNeeded(1, 1, bismillah)
        )
        val tawbahStart = "بَرَآءَةٌ مِّنَ ٱللَّهِ وَرَسُولِهِ"
        assertEquals(
            tawbahStart,
            MadinahMushafReference.stripBismillahPrefixIfNeeded(9, 1, tawbahStart)
        )
        assertEquals(
            "الٓمٓ",
            MadinahMushafReference.stripBismillahPrefixIfNeeded(2, 1, "$bismillah الٓمٓ")
        )
    }

    @Test
    fun roomDb_persistsAyahNotesSourceMetaAndAuditLogs() = runBlocking {
        val dao = db.quranCacheDao()
        val note = AyahNoteEntity(
            surahNumber = 2,
            numberInSurah = 255,
            surahNameAr = "سُورَةُ البَقَرَةِ",
            surahNameEn = "Al-Baqarah",
            ayahText = "ٱللَّهُ لَآ إِلَٰهَ إِلَّا هُوَ ٱلْحَىُّ ٱلْقَيُّومُ",
            page = 42,
            juz = 3,
            noteText = "آية الكرسي — للحفظ والمراجعة اليومية",
            isFavorite = true,
            needsReview = true
        )
        dao.upsertAyahNote(note)
        val notes = dao.observeAllAyahNotes().first()
        assertEquals(1, notes.size)
        assertTrue(notes.first().isFavorite)
        assertTrue(notes.first().needsReview)
        assertEquals("آية الكرسي — للحفظ والمراجعة اليومية", notes.first().noteText)

        dao.upsertSourceMeta(
            QuranSourceMetaEntity(
                editionId = MadinahMushafReference.SOURCE_EDITION_ID,
                kind = "text",
                nameAr = MadinahMushafReference.SOURCE_NAME_AR,
                nameEn = MadinahMushafReference.SOURCE_NAME_EN,
                sourceUrl = MadinahMushafReference.SOURCE_URL,
                version = "v1",
                sha256 = "abc123",
                surahCount = 114,
                ayahCount = 6236,
                verified = true,
                sizeBytes = 123456L,
                downloadedAtMs = 1000L
            )
        )
        val metas = dao.observeSourceMetas().first()
        assertEquals(1, metas.size)
        assertEquals(6236, metas.first().ayahCount)

        dao.insertAuditLog(
            QuranAuditLogEntity(
                id = "log_1",
                action = "verify_full_quran",
                editionId = "quran-uthmani",
                details = "All 114 surahs / 6236 ayahs verified",
                checksum = "abc123",
                reviewer = "System",
                status = "verified"
            )
        )
        val logs = dao.observeAuditLogs().first()
        assertEquals(1, logs.size)
        assertEquals("verified", logs.first().status)
    }

    private fun buildSyntheticFullQuran(): List<AyahDetail> {
        val list = mutableListOf<AyahDetail>()
        var global = 1
        for (s in 1..114) {
            val count = MadinahMushafReference.SURAH_AYAH_COUNTS[s]
            val page = MadinahMushafReference.startPageForSurah(s)
            val juz = MadinahMushafReference.juzForPage(page)
            for (a in 1..count) {
                list.add(
                    AyahDetail(
                        globalNumber = global++,
                        numberInSurah = a,
                        surahNumber = s,
                        surahNameAr = "سورة $s",
                        surahNameEn = "Surah $s",
                        textUthmani = "بِسْمِ ٱللَّهِ ٱلرَّحْمَٰنِ ٱلرَّحِيمِ",
                        tafsirText = "",
                        translationText = "",
                        juz = juz,
                        hizbQuarter = ((juz - 1) * 8 + 1).coerceIn(1, 240),
                        page = page
                    )
                )
            }
        }
        return list
    }
}
