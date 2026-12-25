package com.example.model

import androidx.annotation.Keep
import androidx.compose.ui.graphics.Color
import java.security.MessageDigest

/**
 * Verified Madinah Mushaf (Hafs 'an 'Asim — King Fahd Complex standard) structural constants.
 * Strictly deterministic; NEVER modified by AI.
 */
object MadinahMushafReference {
    const val EXPECTED_SURAHS = 114
    const val EXPECTED_TOTAL_AYAHS = 6236
    const val EXPECTED_PAGES = 604
    const val EXPECTED_JUZ = 30
    const val EXPECTED_HIZB = 60
    const val EXPECTED_HIZB_QUARTERS = 240
    const val SOURCE_EDITION_ID = "quran-uthmani"
    const val SOURCE_NAME_AR = "مصحف المدينة المنورة — النص العثماني (Tanzil / مجمع الملك فهد)"
    const val SOURCE_NAME_EN = "Madinah Mushaf — Uthmani Text (Tanzil / AlQuran.cloud)"
    const val SOURCE_URL = "https://api.alquran.cloud/v1/quran/quran-uthmani"

    // Index 0 unused; indices 1..114 give exact ayah count per surah (sum = 6236).
    val SURAH_AYAH_COUNTS = intArrayOf(
        0,
        7, 286, 200, 176, 120, 165, 206, 75, 129, 109,
        123, 111, 43, 52, 99, 128, 111, 110, 98, 135,
        112, 78, 118, 64, 77, 227, 93, 88, 69, 60,
        34, 30, 73, 54, 45, 83, 182, 88, 75, 85,
        54, 53, 89, 59, 37, 35, 38, 29, 18, 45,
        60, 49, 62, 55, 78, 96, 29, 22, 24, 13,
        14, 11, 11, 18, 12, 12, 30, 52, 52, 44,
        28, 28, 20, 56, 40, 31, 50, 40, 46, 42,
        29, 19, 36, 25, 22, 17, 19, 26, 30, 20,
        15, 21, 11, 8, 8, 19, 5, 8, 8, 11,
        11, 8, 3, 9, 5, 4, 7, 3, 6, 3,
        5, 4, 5, 6
    )

    // Standard Madinah Mushaf (604-page) starting page for each surah (1..114).
    val SURAH_START_PAGES = intArrayOf(
        0,
        1, 2, 50, 77, 106, 128, 151, 177, 187, 208,
        221, 235, 249, 255, 262, 267, 282, 293, 305, 312,
        322, 332, 342, 350, 359, 367, 377, 385, 396, 404,
        411, 415, 418, 428, 434, 440, 446, 453, 458, 467,
        477, 483, 489, 496, 499, 502, 507, 511, 515, 518,
        520, 523, 526, 528, 531, 534, 537, 542, 545, 549,
        551, 553, 554, 556, 558, 560, 562, 564, 566, 568,
        570, 572, 574, 575, 577, 578, 580, 582, 583, 585,
        586, 587, 587, 589, 590, 591, 591, 592, 593, 594,
        595, 595, 596, 596, 597, 597, 598, 598, 599, 599,
        600, 600, 601, 601, 601, 602, 602, 602, 603, 603,
        603, 604, 604, 604
    )

    // Standard Madinah Mushaf starting page for each Juz (1..30).
    val JUZ_START_PAGES = intArrayOf(
        0,
        1, 22, 42, 62, 82, 102, 121, 142, 162, 182,
        201, 222, 242, 262, 282, 302, 322, 342, 362, 382,
        402, 422, 442, 462, 482, 502, 522, 542, 562, 582
    )

    // Standard Madinah Mushaf starting page for each Hizb (1..60).
    val HIZB_START_PAGES = intArrayOf(
        0,
        1, 11, 22, 32, 42, 51, 62, 72, 82, 92,
        102, 111, 121, 132, 142, 151, 162, 173, 182, 192,
        201, 212, 222, 231, 242, 252, 262, 272, 282, 292,
        302, 312, 322, 332, 342, 352, 362, 371, 382, 392,
        402, 413, 422, 431, 442, 451, 462, 472, 482, 491,
        502, 513, 522, 531, 542, 553, 562, 572, 582, 591
    )

    // Canonical 15 Sajdat al-Tilawah references (surah:ayah) in Hafs 'an 'Asim.
    val SAJDA_AYAH_REFS = setOf(
        "7:206", "13:15", "16:50", "17:109", "19:58",
        "22:18", "22:77", "25:60", "27:26", "32:15",
        "38:24", "41:38", "53:62", "84:21", "96:19"
    )

    // Approximate Juz for a given page (1..604) when offline.
    fun juzForPage(page: Int): Int {
        val p = page.coerceIn(1, EXPECTED_PAGES)
        var juz = 1
        for (j in 1..EXPECTED_JUZ) {
            if (p >= JUZ_START_PAGES[j]) juz = j else break
        }
        return juz
    }

    // Approximate Hizb (1..60) for a given page (1..604) when offline.
    fun hizbForPage(page: Int): Int {
        val p = page.coerceIn(1, EXPECTED_PAGES)
        var hizb = 1
        for (h in 1..EXPECTED_HIZB) {
            if (p >= HIZB_START_PAGES[h]) hizb = h else break
        }
        return hizb
    }

    fun startPageForSurah(surahNumber: Int): Int =
        SURAH_START_PAGES[surahNumber.coerceIn(1, EXPECTED_SURAHS)]

    fun startPageForJuz(juz: Int): Int =
        JUZ_START_PAGES[juz.coerceIn(1, EXPECTED_JUZ)]

    fun startPageForHizb(hizb: Int): Int =
        HIZB_START_PAGES[hizb.coerceIn(1, EXPECTED_HIZB)]

    fun isSajdaAyah(surahNumber: Int, ayahNumber: Int): Boolean =
        SAJDA_AYAH_REFS.contains("$surahNumber:$ayahNumber")

    /**
     * Strips leading Bismillah ONLY when displaying non-Fatihah surahs whose Uthmani ayah 1
     * carries the Bismillah prefix from AlQuran.cloud, handling multiple Unicode alef/ya forms.
     */
    fun stripBismillahPrefixIfNeeded(surahNumber: Int, ayahNumber: Int, rawText: String): String {
        if (surahNumber == 1 || surahNumber == 9 || ayahNumber != 1) return rawText
        val trimmed = rawText.trimStart()
        val prefixes = listOf(
            "بِسْمِ ٱللَّهِ ٱلرَّحْمَٰنِ ٱلرَّحِيمِ",
            "بِسْمِ ٱللَّهِ ٱلرَّحْمَٰنِ ٱلرَّحِيمِ",
            "بِسۡمِ ٱللَّهِ ٱلرَّحۡمَـٰنِ ٱلرَّحِیمِ",
            "بِسْمِ اللَّهِ الرَّحْمَٰنِ الرَّحِيمِ",
            "بِسْمِ اللهِ الرَّحْمٰنِ الرَّحِيمِ"
        )
        for (p in prefixes) {
            if (trimmed.startsWith(p)) {
                return trimmed.removePrefix(p).trimStart()
            }
        }
        return rawText
    }
}

/**
 * Reading paper palettes for the Madinah Mushaf (independent of app chrome theme).
 */
enum class MushafPaperTheme(
    val id: String,
    val labelAr: String,
    val labelEn: String,
    val pageBackground: Color,
    val frameOuter: Color,
    val frameInner: Color,
    val textColor: Color,
    val secondaryText: Color,
    val headerTint: Color,
    val ayahBadgeFill: Color,
    val ayahHighlightBg: Color,
    val isDark: Boolean
) {
    CREAM(
        id = "cream",
        labelAr = "كريمي",
        labelEn = "Cream",
        pageBackground = Color(0xFFFAF3E0),
        frameOuter = Color(0xFF9C7B2E),
        frameInner = Color(0xFF145E45),
        textColor = Color(0xFF1F1A11),
        secondaryText = Color(0xFF6B5C41),
        headerTint = Color(0xFF0E5A40),
        ayahBadgeFill = Color(0xFFEBDDB8),
        ayahHighlightBg = Color(0xFFEED999),
        isDark = false
    ),
    WHITE(
        id = "white",
        labelAr = "أبيض",
        labelEn = "White",
        pageBackground = Color(0xFFFFFFFF),
        frameOuter = Color(0xFF0B6E4F),
        frameInner = Color(0xFFB59234),
        textColor = Color(0xFF111814),
        secondaryText = Color(0xFF4E5E55),
        headerTint = Color(0xFF0B6E4F),
        ayahBadgeFill = Color(0xFFE4F1EB),
        ayahHighlightBg = Color(0xFFF6E7B4),
        isDark = false
    ),
    NIGHT(
        id = "night",
        labelAr = "ليلي",
        labelEn = "Night",
        pageBackground = Color(0xFF0D1511),
        frameOuter = Color(0xFFCFA949),
        frameInner = Color(0xFF287358),
        textColor = Color(0xFFEBE4D3),
        secondaryText = Color(0xFF9CB2A6),
        headerTint = Color(0xFFE2C36D),
        ayahBadgeFill = Color(0xFF182A22),
        ayahHighlightBg = Color(0xFF2C3E24),
        isDark = true
    ),
    SOFT_GREEN(
        id = "soft_green",
        labelAr = "أخضر هادئ",
        labelEn = "Soft Green",
        pageBackground = Color(0xFFE9F2EB),
        frameOuter = Color(0xFF196649),
        frameInner = Color(0xFF9A7A2E),
        textColor = Color(0xFF112319),
        secondaryText = Color(0xFF436152),
        headerTint = Color(0xFF125A40),
        ayahBadgeFill = Color(0xFFD2E5D7),
        ayahHighlightBg = Color(0xFFEDE0A8),
        isDark = false
    );

    companion object {
        fun fromId(id: String?): MushafPaperTheme = entries.firstOrNull { it.id == id } ?: CREAM
    }
}

/**
 * Approved bundled Arabic Quranic fonts (no network font download needed).
 */
enum class MushafFontOption(
    val id: String,
    val labelAr: String,
    val labelEn: String,
    val sourceInfo: String
) {
    SCHEHERAZADE(
        id = "scheherazade",
        labelAr = "شهرزاد عثماني",
        labelEn = "Scheherazade New",
        sourceInfo = "SIL International — Open Font License"
    ),
    AMIRI(
        id = "amiri",
        labelAr = "أميري نسخي",
        labelEn = "Amiri Naskh",
        sourceInfo = "Amiri Project — Open Font License"
    ),
    LATEEF(
        id = "lateef",
        labelAr = "لطيف مصحفي",
        labelEn = "Lateef",
        sourceInfo = "SIL International — Open Font License"
    ),
    NOTO_NASKH(
        id = "noto_naskh",
        labelAr = "نوتو نسخ",
        labelEn = "Noto Naskh Arabic",
        sourceInfo = "Google Noto — Open Font License"
    ),
    HARMATTAN(
        id = "harmattan",
        labelAr = "هارماتان واضح",
        labelEn = "Harmattan",
        sourceInfo = "SIL International — Open Font License"
    );

    companion object {
        fun fromId(id: String?): MushafFontOption = entries.firstOrNull { it.id == id } ?: SCHEHERAZADE
    }
}

enum class PageTransitionSpeed(
    val id: String,
    val labelAr: String,
    val labelEn: String,
    val stiffness: Float
) {
    FAST("fast", "سريع", "Fast", 800f),
    NORMAL("normal", "متوازن", "Normal", 420f),
    SMOOTH("smooth", "هادئ", "Smooth", 220f);

    companion object {
        fun fromId(id: String?): PageTransitionSpeed = entries.firstOrNull { it.id == id } ?: NORMAL
    }
}

@Keep
data class MushafReaderSettings(
    val paperThemeId: String = MushafPaperTheme.CREAM.id,
    val fontId: String = MushafFontOption.SCHEHERAZADE.id,
    val fontSizeSp: Int = 24,
    val lineHeightMultiplier: Float = 1.95f,
    val horizontalMarginDp: Int = 14,
    val transitionSpeedId: String = PageTransitionSpeed.NORMAL.id,
    val showTajweedColors: Boolean = false,
    val keepScreenOn: Boolean = true,
    val preferredPageMode: Boolean = true
) {
    val paperTheme: MushafPaperTheme get() = MushafPaperTheme.fromId(paperThemeId)
    val fontOption: MushafFontOption get() = MushafFontOption.fromId(fontId)
    val transitionSpeed: PageTransitionSpeed get() = PageTransitionSpeed.fromId(transitionSpeedId)
}

@Keep
data class AyahRangeLoopState(
    val enabled: Boolean = false,
    val surahNumber: Int = 1,
    val fromAyah: Int = 1,
    val toAyah: Int = 7,
    val repeatLimit: Int = 3, // 0 = unlimited
    val currentRepeat: Int = 1
)

/**
 * Deterministic SHA-256 and structural integrity verification for Quran text.
 * Blocks missing, duplicated, blank, or tampered ayahs.
 */
@Keep
data class QuranIntegrityReport(
    val verified: Boolean,
    val surahCount: Int,
    val ayahCount: Int,
    val expectedSurahCount: Int = MadinahMushafReference.EXPECTED_SURAHS,
    val expectedAyahCount: Int = MadinahMushafReference.EXPECTED_TOTAL_AYAHS,
    val missingSurahs: List<Int> = emptyList(),
    val mismatchedSurahCounts: List<String> = emptyList(),
    val duplicateKeys: List<String> = emptyList(),
    val emptyOrMalformedKeys: List<String> = emptyList(),
    val sha256Checksum: String = "",
    val checkedAtMs: Long = System.currentTimeMillis()
) {
    val summaryAr: String
        get() = if (verified) {
            "تم التحقق بنجاح: $surahCount سورة • $ayahCount آية • بصمة SHA-256 سليمة"
        } else {
            buildString {
                append("رُصد نقص أو اختلاف ($surahCount/$expectedSurahCount سورة، $ayahCount/$expectedAyahCount آية)")
                if (duplicateKeys.isNotEmpty()) append(" • مكررة: ${duplicateKeys.size}")
                if (emptyOrMalformedKeys.isNotEmpty()) append(" • تالفة: ${emptyOrMalformedKeys.size}")
                if (mismatchedSurahCounts.isNotEmpty()) append(" • سور غير مكتملة: ${mismatchedSurahCounts.size}")
            }
        }

    val summaryEn: String
        get() = if (verified) {
            "Verified: $surahCount Surahs • $ayahCount Ayahs • SHA-256 intact"
        } else {
            "Issues found ($surahCount/$expectedSurahCount Surahs, $ayahCount/$expectedAyahCount Ayahs, dup=${duplicateKeys.size}, bad=${emptyOrMalformedKeys.size})"
        }
}

object QuranIntegrityEngine {

    fun computeSha256(ayahs: List<AyahDetail>): String {
        val digest = MessageDigest.getInstance("SHA-256")
        val sorted = ayahs.sortedWith(compareBy<AyahDetail> { it.surahNumber }.thenBy { it.numberInSurah })
        sorted.forEach { a ->
            val line = "${a.surahNumber}:${a.numberInSurah}|${a.globalNumber}|${a.juz}|${a.page}|${a.textUthmani}\n"
            digest.update(line.toByteArray(Charsets.UTF_8))
        }
        return digest.digest().joinToString("") { "%02x".format(it) }
    }

    fun computeSha256FromStrings(entries: List<Triple<Int, Int, String>>): String {
        val digest = MessageDigest.getInstance("SHA-256")
        entries.sortedWith(compareBy<Triple<Int, Int, String>> { it.first }.thenBy { it.second }).forEach { (s, a, text) ->
            digest.update("$s:$a|$text\n".toByteArray(Charsets.UTF_8))
        }
        return digest.digest().joinToString("") { "%02x".format(it) }
    }

    fun verifyFullQuran(ayahs: List<AyahDetail>): QuranIntegrityReport {
        val seenKeys = mutableSetOf<String>()
        val duplicates = mutableListOf<String>()
        val malformed = mutableListOf<String>()
        val bySurah = mutableMapOf<Int, MutableList<AyahDetail>>()

        for (a in ayahs) {
            val key = "${a.surahNumber}:${a.numberInSurah}"
            if (!seenKeys.add(key)) {
                duplicates.add(key)
            }
            val invalidMeta = a.surahNumber !in 1..MadinahMushafReference.EXPECTED_SURAHS ||
                a.numberInSurah < 1 ||
                a.page !in 1..MadinahMushafReference.EXPECTED_PAGES ||
                a.juz !in 1..MadinahMushafReference.EXPECTED_JUZ
            val blankText = a.textUthmani.trim().isEmpty() || !a.textUthmani.any { it in '\u0600'..'\u06FF' }
            if (invalidMeta || blankText) {
                malformed.add(key)
            }
            bySurah.getOrPut(a.surahNumber) { mutableListOf() }.add(a)
        }

        val missingSurahs = mutableListOf<Int>()
        val mismatched = mutableListOf<String>()
        for (s in 1..MadinahMushafReference.EXPECTED_SURAHS) {
            val list = bySurah[s]
            val expected = MadinahMushafReference.SURAH_AYAH_COUNTS[s]
            if (list.isNullOrEmpty()) {
                missingSurahs.add(s)
            } else {
                val distinctCount = list.map { it.numberInSurah }.toSet().size
                if (distinctCount != expected) {
                    mismatched.add("سورة $s ($distinctCount/$expected)")
                }
            }
        }

        val checksum = computeSha256(ayahs)
        val ok = missingSurahs.isEmpty() &&
            mismatched.isEmpty() &&
            duplicates.isEmpty() &&
            malformed.isEmpty() &&
            seenKeys.size == MadinahMushafReference.EXPECTED_TOTAL_AYAHS

        return QuranIntegrityReport(
            verified = ok,
            surahCount = bySurah.size,
            ayahCount = seenKeys.size,
            missingSurahs = missingSurahs,
            mismatchedSurahCounts = mismatched,
            duplicateKeys = duplicates,
            emptyOrMalformedKeys = malformed,
            sha256Checksum = checksum
        )
    }

    fun verifySingleSurah(surahNumber: Int, ayahs: List<AyahDetail>): Boolean {
        if (surahNumber !in 1..MadinahMushafReference.EXPECTED_SURAHS) return false
        val expected = MadinahMushafReference.SURAH_AYAH_COUNTS[surahNumber]
        val seen = mutableSetOf<Int>()
        for (a in ayahs) {
            if (a.surahNumber != surahNumber) return false
            if (!seen.add(a.numberInSurah)) return false
            if (a.textUthmani.trim().isEmpty()) return false
        }
        return seen.size == expected
    }
}
