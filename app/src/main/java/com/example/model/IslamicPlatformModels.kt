package com.example.model

import com.example.data.CachedAyahEntity
import java.util.Calendar
import java.util.TimeZone
import kotlin.math.roundToInt

// ---------------------------------------------------------------------------
// #5 Voice Search / Arabic Text Normalization
// ---------------------------------------------------------------------------
object ArabicTextNormalizer {
    private val diacriticsRegex = Regex("[\\u0610-\\u061A\\u064B-\\u065F\\u0670\\u06D6-\\u06DC\\u06DF-\\u06E8\\u06EA-\\u06ED\\u0640]")
    private val multiSpaceRegex = Regex("\\s+")

    /**
     * Strips Arabic harakat/tashkeel, tatweel, and normalizes hamza/alif/ta-marbuta/ya
     * so voice transcription and user queries match Uthmani Quran text reliably.
     */
    fun normalize(raw: String): String {
        if (raw.isBlank()) return ""
        return raw
            .replace(diacriticsRegex, "")
            .replace('أ', 'ا')
            .replace('إ', 'ا')
            .replace('آ', 'ا')
            .replace('ٱ', 'ا')
            .replace('ى', 'ي')
            .replace('ة', 'ه')
            .replace('ؤ', 'و')
            .replace('ئ', 'ي')
            .replace(Regex("[^\\p{L}\\p{N}\\s]"), " ")
            .replace(multiSpaceRegex, " ")
            .trim()
            .lowercase()
    }
}

// ---------------------------------------------------------------------------
// #2 Hifz & Spaced Repetition (SM-2 / Leitner)
// ---------------------------------------------------------------------------
enum class ReviewQuality(val rating: Int) {
    HARD(1),
    GOOD(3),
    EASY(5)
}

data class HifzReviewItem(
    val id: String,
    val surahNumber: Int,
    val surahNameAr: String,
    val surahNameEn: String,
    val ayahStart: Int,
    val ayahEnd: Int,
    val masteryLevel: Int = 0, // 0..5
    val intervalDays: Int = 1,
    val easeFactor: Double = 2.5,
    val nextReviewEpochDay: Long = 0L,
    val totalReviews: Int = 0,
    val lastReviewedMs: Long = 0L,
    val note: String = ""
)

object HifzReviewScheduler {
    private const val DAY_MS = 86_400_000L

    fun currentEpochDay(nowMillis: Long = System.currentTimeMillis(), timeZoneId: String? = null): Long {
        val tz = if (timeZoneId.isNullOrBlank()) TimeZone.getDefault() else TimeZone.getTimeZone(timeZoneId)
        val cal = Calendar.getInstance(tz).apply { timeInMillis = nowMillis }
        val utcCal = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
            clear()
            set(cal.get(Calendar.YEAR), cal.get(Calendar.MONTH), cal.get(Calendar.DAY_OF_MONTH))
        }
        return utcCal.timeInMillis / DAY_MS
    }

    /**
     * Pure deterministic SM-2 spaced-repetition update.
     * - HARD resets interval to 1 day and reduces mastery by 1 (min 0).
     * - GOOD advances interval (1 -> 3 -> round(prev * ease)) and increments mastery (max 5).
     * - EASY advances further and slightly raises ease factor.
     */
    fun applyReview(
        item: HifzReviewItem,
        quality: ReviewQuality,
        todayEpochDay: Long = currentEpochDay(),
        nowMillis: Long = System.currentTimeMillis()
    ): HifzReviewItem {
        val q = quality.rating
        val updatedEase = (item.easeFactor + (0.1 - (5 - q) * (0.08 + (5 - q) * 0.02)))
            .coerceIn(1.3, 3.0)

        val (newMastery, newInterval) = when (quality) {
            ReviewQuality.HARD -> (item.masteryLevel - 1).coerceAtLeast(0) to 1
            ReviewQuality.GOOD -> {
                val m = (item.masteryLevel + 1).coerceAtMost(5)
                val iv = when (item.totalReviews) {
                    0 -> 1
                    1 -> 3
                    else -> (item.intervalDays * updatedEase).roundToInt().coerceIn(2, 120)
                }
                m to iv
            }
            ReviewQuality.EASY -> {
                val m = (item.masteryLevel + 2).coerceAtMost(5)
                val iv = when (item.totalReviews) {
                    0 -> 3
                    1 -> 7
                    else -> (item.intervalDays * updatedEase * 1.3).roundToInt().coerceIn(4, 180)
                }
                m to iv
            }
        }

        return item.copy(
            masteryLevel = newMastery,
            intervalDays = newInterval,
            easeFactor = updatedEase,
            nextReviewEpochDay = todayEpochDay + newInterval,
            totalReviews = item.totalReviews + 1,
            lastReviewedMs = nowMillis
        )
    }

    fun dueItems(items: List<HifzReviewItem>, todayEpochDay: Long = currentEpochDay()): List<HifzReviewItem> =
        items.filter { it.nextReviewEpochDay <= todayEpochDay }
            .sortedWith(compareBy<HifzReviewItem> { it.nextReviewEpochDay }.thenBy { it.masteryLevel })

    fun defaultStarterItems(todayEpochDay: Long = currentEpochDay()): List<HifzReviewItem> = listOf(
        HifzReviewItem("hifz_1_1_7", 1, "سُورَةُ ٱلْفَاتِحَةِ", "Al-Fatihah", 1, 7, 0, 1, 2.5, todayEpochDay),
        HifzReviewItem("hifz_67_1_5", 67, "سُورَةُ المُلۡكِ", "Al-Mulk", 1, 5, 0, 1, 2.5, todayEpochDay),
        HifzReviewItem("hifz_112_1_4", 112, "سُورَةُ الإِخۡلَاصِ", "Al-Ikhlas", 1, 4, 0, 1, 2.5, todayEpochDay)
    )
}

// ---------------------------------------------------------------------------
// #10 Daily Good Deeds & Seasonal Challenges
// ---------------------------------------------------------------------------
data class GoodDeedChallenge(
    val id: String,
    val titleAr: String,
    val titleEn: String,
    val descriptionAr: String,
    val descriptionEn: String,
    val referenceAr: String,
    val referenceEn: String,
    val category: String, // "quran", "azkar", "prayer", "charity", "season"
    val seasonTag: String = "daily", // "daily", "friday", "ramadan", "hajj"
    val targetCount: Int = 1,
    val points: Int = 10
)

data class DailyDeedsState(
    val dateIso: String = "",
    val progressById: Map<String, Int> = emptyMap(),
    val totalDeedsCompletedAllTime: Int = 0,
    val deedStreakDays: Int = 0,
    val lastCompletedDateIso: String = ""
)

object GoodDeedsCatalog {
    val allChallenges: List<GoodDeedChallenge> = listOf(
        GoodDeedChallenge(
            id = "deed_quran_wird",
            titleAr = "ورد القرآن اليومي",
            titleEn = "Daily Quran Wird",
            descriptionAr = "تلاوة صفحة على الأقل بتدبر وخشوع.",
            descriptionEn = "Read at least one page of the Quran with reflection.",
            referenceAr = "رواه مسلم: اقرؤوا القرآن فإنه يأتي يوم القيامة شفيعاً لأصحابه",
            referenceEn = "Sahih Muslim: Recite the Quran, for it will come as an intercessor",
            category = "quran",
            seasonTag = "daily",
            points = 20
        ),
        GoodDeedChallenge(
            id = "deed_morning_azkar",
            titleAr = "أذكار الصباح",
            titleEn = "Morning Azkar",
            descriptionAr = "حافظ على أذكار الصباح للتحصين والسكينة.",
            descriptionEn = "Recite morning remembrances for protection and peace.",
            referenceAr = "سورة الرعد: ٢٨",
            referenceEn = "Surah Ar-Ra'd 13:28",
            category = "azkar",
            seasonTag = "daily",
            points = 15
        ),
        GoodDeedChallenge(
            id = "deed_evening_azkar",
            titleAr = "أذكار المساء",
            titleEn = "Evening Azkar",
            descriptionAr = "ختم يومك بذكر الله وشكره على نعمه.",
            descriptionEn = "End your day with remembrance and gratitude to Allah.",
            referenceAr = "سورة الأحزاب: ٤١-٤٢",
            referenceEn = "Surah Al-Ahzab 33:41-42",
            category = "azkar",
            seasonTag = "daily",
            points = 15
        ),
        GoodDeedChallenge(
            id = "deed_duha_prayer",
            titleAr = "صلاة الضحى",
            titleEn = "Duha Prayer",
            descriptionAr = "ركعتان تجزئان عن صدقة كل مفصل.",
            descriptionEn = "Two rak'ahs fulfilling charity for every joint.",
            referenceAr = "رواه مسلم",
            referenceEn = "Sahih Muslim",
            category = "prayer",
            seasonTag = "daily",
            points = 15
        ),
        GoodDeedChallenge(
            id = "deed_salawat_10",
            titleAr = "الصلاة على النبي ﷺ",
            titleEn = "Salawat on the Prophet",
            descriptionAr = "اللهم صلِّ وسلِّم على نبينا محمد (١٠ مرات).",
            descriptionEn = "Send blessings upon Prophet Muhammad ﷺ (10 times).",
            referenceAr = "رواه مسلم: من صلى عليّ واحدة صلى الله عليه بها عشراً",
            referenceEn = "Sahih Muslim",
            category = "azkar",
            seasonTag = "daily",
            targetCount = 10,
            points = 15
        ),
        GoodDeedChallenge(
            id = "deed_charity_kindness",
            titleAr = "صدقة أو كلمة طيبة",
            titleEn = "Charity or Kind Word",
            descriptionAr = "إسعاد إنسان بابتسامة أو صدقة أو قضاء حاجة.",
            descriptionEn = "Give charity, smile, or help someone today.",
            referenceAr = "متفق عليه: الكلمة الطيبة صدقة",
            referenceEn = "Bukhari & Muslim: A good word is charity",
            category = "charity",
            seasonTag = "daily",
            points = 20
        ),
        // Friday seasonal deeds
        GoodDeedChallenge(
            id = "deed_friday_kahf",
            titleAr = "سورة الكهف (سنة الجمعة)",
            titleEn = "Surah Al-Kahf (Friday)",
            descriptionAr = "نور ما بين الجمعتين لمن قرأها يوم الجمعة.",
            descriptionEn = "A light between two Fridays for whoever recites it.",
            referenceAr = "رواه الحاكم والبيهقي",
            referenceEn = "Al-Hakim & Al-Bayhaqi",
            category = "quran",
            seasonTag = "friday",
            points = 30
        ),
        GoodDeedChallenge(
            id = "deed_friday_salawat",
            titleAr = "الإكثار من الصلاة على النبي ﷺ يوم الجمعة",
            titleEn = "Extra Salawat on Friday",
            descriptionAr = "إكثار الذكر والصلاة على النبي يوم الجمعة وليلتها.",
            descriptionEn = "Increase blessings upon the Prophet on Friday.",
            referenceAr = "رواه أبو داود",
            referenceEn = "Abu Dawud",
            category = "season",
            seasonTag = "friday",
            targetCount = 50,
            points = 25
        ),
        // Ramadan seasonal deeds
        GoodDeedChallenge(
            id = "deed_ramadan_taraweeh",
            titleAr = "قيام الليل / التراويح",
            titleEn = "Taraweeh / Night Prayer",
            descriptionAr = "صلاة التراويح إيماناً واحتساباً.",
            descriptionEn = "Pray Taraweeh with faith and seeking reward.",
            referenceAr = "متفق عليه: من قام رمضان إيماناً واحتساباً غُفر له ما تقدم من ذنبه",
            referenceEn = "Bukhari & Muslim",
            category = "season",
            seasonTag = "ramadan",
            points = 35
        ),
        GoodDeedChallenge(
            id = "deed_ramadan_iftar",
            titleAr = "دعاء قبل الإفطار وتفطير صائم",
            titleEn = "Pre-Iftar Dua & Feeding a Fasting Person",
            descriptionAr = "اغتنم ساعة الإجابة عند الغروب.",
            descriptionEn = "Seize the accepted hour of dua before sunset.",
            referenceAr = "رواه الترمذي",
            referenceEn = "At-Tirmidhi",
            category = "season",
            seasonTag = "ramadan",
            points = 30
        ),
        // Hajj / Dhul-Hijjah seasonal deeds
        GoodDeedChallenge(
            id = "deed_hajj_takbeer",
            titleAr = "التكبير والتهليل في عشر ذي الحجة",
            titleEn = "Takbeer in Dhul-Hijjah",
            descriptionAr = "الله أكبر، الله أكبر، لا إله إلا الله، والله أكبر ولله الحمد.",
            descriptionEn = "Multiply Takbeer, Tahleel, and Tahmeed in Dhul-Hijjah.",
            referenceAr = "رواه البخاري: ما من أيام العمل الصالح فيها أحب إلى الله من هذه الأيام",
            referenceEn = "Sahih al-Bukhari",
            category = "season",
            seasonTag = "hajj",
            targetCount = 33,
            points = 30
        )
    )

    fun activeChallengesFor(
        isFriday: Boolean,
        hijriMonth: Int
    ): List<GoodDeedChallenge> = allChallenges.filter { c ->
        when (c.seasonTag) {
            "daily" -> true
            "friday" -> isFriday
            "ramadan" -> hijriMonth == 9
            "hajj" -> hijriMonth == 12
            else -> true
        }
    }
}

// ---------------------------------------------------------------------------
// #12 Achievements & Badges (Strictly Derived From REAL User Activity)
// ---------------------------------------------------------------------------
data class AchievementBadge(
    val id: String,
    val titleAr: String,
    val titleEn: String,
    val descAr: String,
    val descEn: String,
    val currentValue: Int,
    val targetValue: Int,
    val unlocked: Boolean,
    val iconKey: String // "quran", "streak", "tasbih", "quiz", "hifz", "khatmah", "bookmark", "deed"
) {
    val progress: Float
        get() = if (targetValue <= 0) 1f else (currentValue.toFloat() / targetValue.toFloat()).coerceIn(0f, 1f)
}

object AchievementsEngine {
    fun evaluate(
        totalPagesRead: Int,
        streakDays: Int,
        khatmahCompletedJuzCount: Int,
        tasbihTotal: Long,
        bookmarksCount: Int,
        quizCompletedCount: Int,
        hifzReviewedCount: Int,
        deedsCompletedAllTime: Int
    ): List<AchievementBadge> = listOf(
        AchievementBadge(
            id = "first_pages",
            titleAr = "بداية النور",
            titleEn = "First Light",
            descAr = "اقرأ ٥ صفحات من القرآن الكريم",
            descEn = "Read 5 pages of the Quran",
            currentValue = totalPagesRead,
            targetValue = 5,
            unlocked = totalPagesRead >= 5,
            iconKey = "quran"
        ),
        AchievementBadge(
            id = "juz_reader",
            titleAr = "قارئ مجتهد",
            titleEn = "Dedicated Reader",
            descAr = "اقرأ ٢٠ صفحة من القرآن الكريم",
            descEn = "Read 20 pages of the Quran",
            currentValue = totalPagesRead,
            targetValue = 20,
            unlocked = totalPagesRead >= 20,
            iconKey = "quran"
        ),
        AchievementBadge(
            id = "streak_7",
            titleAr = "مداوم لأسبوع",
            titleEn = "7-Day Consistency",
            descAr = "حافظ على التلاوة ٧ أيام متتالية",
            descEn = "Maintain a 7-day reading streak",
            currentValue = streakDays,
            targetValue = 7,
            unlocked = streakDays >= 7,
            iconKey = "streak"
        ),
        AchievementBadge(
            id = "tasbih_100",
            titleAr = "الذاكرون الله",
            titleEn = "Remembrance Keeper",
            descAr = "أكمل ١٠٠ تسبيحة في المسبحة الإلكترونية",
            descEn = "Complete 100 tasbih counts",
            currentValue = tasbihTotal.coerceAtMost(Int.MAX_VALUE.toLong()).toInt(),
            targetValue = 100,
            unlocked = tasbihTotal >= 100L,
            iconKey = "tasbih"
        ),
        AchievementBadge(
            id = "tasbih_1000",
            titleAr = "ألفية الذكر",
            titleEn = "1,000 Remembrances",
            descAr = "أكمل ١٠٠٠ تسبيحة في المسبحة الإلكترونية",
            descEn = "Complete 1,000 tasbih counts",
            currentValue = tasbihTotal.coerceAtMost(Int.MAX_VALUE.toLong()).toInt(),
            targetValue = 1000,
            unlocked = tasbihTotal >= 1000L,
            iconKey = "tasbih"
        ),
        AchievementBadge(
            id = "bookmarks_5",
            titleAr = "حافظ العلامات",
            titleEn = "Ayah Collector",
            descAr = "احفظ ٥ علامات مرجعية لآيات مؤثرة",
            descEn = "Save 5 Quranic bookmarks",
            currentValue = bookmarksCount,
            targetValue = 5,
            unlocked = bookmarksCount >= 5,
            iconKey = "bookmark"
        ),
        AchievementBadge(
            id = "quiz_master",
            titleAr = "متقن الاختبارات",
            titleEn = "Quiz Challenger",
            descAr = "أكمل ٣ اختبارات حفظ",
            descEn = "Complete 3 memorization quizzes",
            currentValue = quizCompletedCount,
            targetValue = 3,
            unlocked = quizCompletedCount >= 3,
            iconKey = "quiz"
        ),
        AchievementBadge(
            id = "hifz_reviewer",
            titleAr = "رفيق الحفظ",
            titleEn = "Hifz Companion",
            descAr = "راجع ٥ أوراد حفظ بنظام التكرار المتباعد",
            descEn = "Complete 5 spaced-repetition Hifz reviews",
            currentValue = hifzReviewedCount,
            targetValue = 5,
            unlocked = hifzReviewedCount >= 5,
            iconKey = "hifz"
        ),
        AchievementBadge(
            id = "khatmah_half",
            titleAr = "نصف الختمة",
            titleEn = "Half Khatmah",
            descAr = "أتمم قراءة ١٥ جزءاً في خطة الختمة",
            descEn = "Complete 15 Juz in your Khatmah plan",
            currentValue = khatmahCompletedJuzCount,
            targetValue = 15,
            unlocked = khatmahCompletedJuzCount >= 15,
            iconKey = "khatmah"
        ),
        AchievementBadge(
            id = "khatmah_full",
            titleAr = "خاتم القرآن",
            titleEn = "Khatmah Complete",
            descAr = "أتمم ٣٠ جزءاً كاملة في خطة الختمة",
            descEn = "Complete all 30 Juz in your Khatmah plan",
            currentValue = khatmahCompletedJuzCount,
            targetValue = 30,
            unlocked = khatmahCompletedJuzCount >= 30,
            iconKey = "khatmah"
        ),
        AchievementBadge(
            id = "deeds_10",
            titleAr = "سابق بالخيرات",
            titleEn = "Good Deeds Champion",
            descAr = "أنجز ١٠ تحديات وأعمال صالحة يومية",
            descEn = "Complete 10 daily good-deed challenges",
            currentValue = deedsCompletedAllTime,
            targetValue = 10,
            unlocked = deedsCompletedAllTime >= 10,
            iconKey = "deed"
        )
    )
}

// ---------------------------------------------------------------------------
// #13 Pro Card Sharing Themes
// ---------------------------------------------------------------------------
enum class ShareCardTheme(
    val id: String,
    val labelAr: String,
    val labelEn: String,
    val gradStart: Int,
    val gradMid: Int,
    val gradEnd: Int,
    val borderColor: Int,
    val mainTextColor: Int,
    val subTextColor: Int,
    val accentColor: Int
) {
    EMERALD_GOLD(
        id = "emerald_gold",
        labelAr = "الزمرد والذهب",
        labelEn = "Emerald Gold",
        gradStart = 0xFF062C20.toInt(),
        gradMid = 0xFF0A5C40.toInt(),
        gradEnd = 0xFF041C14.toInt(),
        borderColor = 0xFFD8B749.toInt(),
        mainTextColor = 0xFFFDFBF4.toInt(),
        subTextColor = 0xFFCDE6DC.toInt(),
        accentColor = 0xFFE5CA6E.toInt()
    ),
    MIDNIGHT_SAPPHIRE(
        id = "midnight_sapphire",
        labelAr = "ليالي رمضان",
        labelEn = "Midnight Sapphire",
        gradStart = 0xFF081226.toInt(),
        gradMid = 0xFF173A6B.toInt(),
        gradEnd = 0xFF050B18.toInt(),
        borderColor = 0xFFE5B94C.toInt(),
        mainTextColor = 0xFFF8FAFF.toInt(),
        subTextColor = 0xFFC5D5EE.toInt(),
        accentColor = 0xFFF0CB68.toInt()
    ),
    PARCHMENT_CREAM(
        id = "parchment_cream",
        labelAr = "المصحف العتيق",
        labelEn = "Classic Parchment",
        gradStart = 0xFFFDF9EE.toInt(),
        gradMid = 0xFFF4EBD2.toInt(),
        gradEnd = 0xFFEAE0C3.toInt(),
        borderColor = 0xFF0B6E4F.toInt(),
        mainTextColor = 0xFF132A20.toInt(),
        subTextColor = 0xFF3A5247.toInt(),
        accentColor = 0xFF9C721A.toInt()
    ),
    ROYAL_DUSK(
        id = "royal_dusk",
        labelAr = "غسق الحرم",
        labelEn = "Royal Dusk",
        gradStart = 0xFF2B1726.toInt(),
        gradMid = 0xFF4D243C.toInt(),
        gradEnd = 0xFF190C16.toInt(),
        borderColor = 0xFFE0B870.toInt(),
        mainTextColor = 0xFFFFF8F2.toInt(),
        subTextColor = 0xFFE5CDD8.toInt(),
        accentColor = 0xFFECC987.toInt()
    );

    companion object {
        fun fromId(id: String?): ShareCardTheme = entries.firstOrNull { it.id == id } ?: EMERALD_GOLD
    }
}

// ---------------------------------------------------------------------------
// #6 Source-Grounded Quranic Assistant (Clean Repository Interface)
// ---------------------------------------------------------------------------
data class AssistantCitation(
    val sourceTitle: String,
    val reference: String,
    val excerpt: String
)

data class AssistantResponse(
    val answerAr: String,
    val answerEn: String,
    val citations: List<AssistantCitation>,
    val isLiveAiGenerated: Boolean = false
)

interface QuranAssistantRepository {
    val isLiveAiConnected: Boolean
    suspend fun ask(question: String, isArabic: Boolean, cachedAyahs: List<CachedAyahEntity> = emptyList()): AssistantResponse
    fun suggestedTopics(isArabic: Boolean): List<String>
}

private data class CuratedTopic(
    val keywords: List<String>,
    val titleAr: String,
    val titleEn: String,
    val answerAr: String,
    val answerEn: String,
    val citations: List<AssistantCitation>
)

/**
 * Offline, strictly source-grounded assistant implementation.
 * Every answer quotes verified Quran verses, Tafsir al-Muyassar, or Sahih Hadith references.
 * NOTE: Live generative AI (Gemini via Firebase AI Logic) is NOT enabled because the user
 * declined Firebase AI Logic setup in AI Studio. Never simulates AI answers or uses fake API keys.
 */
class OfflineGroundedAssistantRepository : QuranAssistantRepository {
    override val isLiveAiConnected: Boolean = false

    private val curatedTopics = listOf(
        CuratedTopic(
            keywords = listOf("صبر", "بلاء", "ابتلاء", "حزن", "هم", "ضيق", "patience", "hardship", "sabr", "stress", "sad"),
            titleAr = "الآيات عن الصبر والطمأنينة",
            titleEn = "Verses on patience & peace",
            answerAr = "يُرشدنا القرآن الكريم إلى أن الصبر والذكر والصلاة من أعظم أسباب السكينة وتجاوز الشدائد، ويؤكد أن مع كل عسر يسراً.",
            answerEn = "The Quran teaches that patience, prayer, and remembrance bring inner peace during hardship, and promises ease alongside difficulty.",
            citations = listOf(
                AssistantCitation("القرآن الكريم", "سورة البقرة ٢:١٥٣", "﴿يَا أَيُّهَا الَّذِينَ آمَنُوا اسْتَعِينُوا بِالصَّبْرِ وَالصَّلَاةِ إِنَّ اللَّهَ مَعَ الصَّابِرِينَ﴾"),
                AssistantCitation("القرآن الكريم", "سورة الشرح ٩٤:٥-٦", "﴿فَإِنَّ مَعَ الْعُسْرِ يُسْرًا ۝ إِنَّ مَعَ الْعُسْرِ يُسْرًا﴾"),
                AssistantCitation("القرآن الكريم", "سورة الرعد ١٣:٢٨", "﴿أَلَا بِذِكْرِ اللَّهِ تَطْمَئِنُّ الْقُلُوبُ﴾")
            )
        ),
        CuratedTopic(
            keywords = listOf("حفظ", "مراجعة", "تثبيت", "memorize", "hifz", "review", "forget"),
            titleAr = "منهجية حفظ ومراجعة القرآن",
            titleEn = "How to memorize & retain Quran",
            answerAr = "لثبات الحفظ يُنصح بالورد اليومي الثابت، وتقسيم الآيات إلى مقاطع قصيرة، والتكرار، والمراجعة المستمرة بنظام التكرار المتباعد المتاح في قسم (الحفظ والمراجعة).",
            answerEn = "Consistent daily portions, chunking verses, repetition, and spaced-repetition review (available in the Hifz & Review section) strongly preserve memorization.",
            citations = listOf(
                AssistantCitation("القرآن الكريم", "سورة القمر ٥٤:١٧", "﴿وَلَقَدْ يَسَّرْنَا الْقُرْآنَ لِلذِّكْرِ فَهَلْ مِن مُّدَّكِرٍ﴾"),
                AssistantCitation("صحيح البخاري", "كتاب فضائل القرآن (٥٠٣٢)", "تَعَاهَدُوا القُرْآنَ، فَوَ الَّذِي نَفْسِي بِيَدِهِ لَهُوَ أَشَدُّ تَفَصِّيًا مِنَ الإِبِلِ فِي عُقُلِهَا")
            )
        ),
        CuratedTopic(
            keywords = listOf("رمضان", "صيام", "ليلة القدر", "ramadan", "fasting", "laylatul qadr"),
            titleAr = "فضل رمضان وليلة القدر",
            titleEn = "Virtues of Ramadan & Laylatul Qadr",
            answerAr = "شهر رمضان هو شهر نزول القرآن الكريم، وفيه ليلة القدر التي هي خير من ألف شهر، ويُستحب فيه الإكثار من التلاوة والقيام والدعاء والصدقة.",
            answerEn = "Ramadan is the month in which the Quran was revealed, containing Laylatul Qadr which is better than a thousand months. Increase recitation, night prayer, dua, and charity.",
            citations = listOf(
                AssistantCitation("القرآن الكريم", "سورة البقرة ٢:١٨٥", "﴿شَهْرُ رَمَضَانَ الَّذِي أُنزِلَ فِيهِ الْقُرْآنُ هُدًى لِّلنَّاسِ وَبَيِّنَاتٍ مِّنَ الْهُدَىٰ وَالْفُرْقَانِ﴾"),
                AssistantCitation("القرآن الكريم", "سورة القدر ٩٧:٣", "﴿لَيْلَةُ الْقَدْرِ خَيْرٌ مِّنْ أَلْفِ شَهْرٍ﴾"),
                AssistantCitation("سنن الترمذي", "دعاء ليلة القدر (٣٥١٣)", "اللَّهُمَّ إِنَّكَ عَفُوٌّ تُحِبُّ الْعَفْوَ فَاعْفُ عَنِّي")
            )
        ),
        CuratedTopic(
            keywords = listOf("الجمعة", "الكهف", "ساعة الإجابة", "friday", "kahf", "jumuah"),
            titleAr = "سنن يوم الجمعة وفضل الكهف",
            titleEn = "Friday Sunnah & Surah Al-Kahf",
            answerAr = "يُسن يوم الجمعة قراءة سورة الكهف، والإكثار من الصلاة على النبي ﷺ، والاغتسال والتبكير إلى الصلاة، وتحري ساعة الإجابة في الدعاء.",
            answerEn = "On Friday, it is Sunnah to recite Surah Al-Kahf, increase salawat upon the Prophet ﷺ, arrive early to Jumu'ah prayer, and seek the accepted hour of dua.",
            citations = listOf(
                AssistantCitation("القرآن الكريم", "سورة الجمعة ٦٢:٩", "﴿يَا أَيُّهَا الَّذِينَ آمَنُوا إِذَا نُودِيَ لِلصَّلَاةِ مِن يَوْمِ الْجُمُعَةِ فَاسْعَوْا إِلَىٰ ذِكْرِ اللَّهِ﴾"),
                AssistantCitation("سنن أبي داود", "كتاب الصلاة (١٠٤٧)", "إِنَّ مِنْ أَفْضَلِ أَيَّامِكُمْ يَوْمَ الْجُمُعَةِ، فَأَكْثِرُوا عَلَيَّ مِنَ الصَّلَاةِ فِيهِ")
            )
        ),
        CuratedTopic(
            keywords = listOf("توبة", "مغفرة", "رحمة", "ذنب", "استغفار", "repent", "forgive", "mercy", "tawbah"),
            titleAr = "الرجاء والمغفرة والتوبة في القرآن",
            titleEn = "Mercy & repentance in the Quran",
            answerAr = "يفتح الله باب التوبة والمغفرة لعباده جميعاً مهما عظمت الذنوب، وينهانا عن القنوط من رحمته سبحانه وتعالى.",
            answerEn = "Allah's door of mercy and forgiveness remains open to everyone who turns back sincerely, and He forbids despairing of His mercy.",
            citations = listOf(
                AssistantCitation("القرآن الكريم", "سورة الزمر ٣٩:٥٣", "﴿قُلْ يَا عِبَادِيَ الَّذِينَ أَسْرَفُوا عَلَىٰ أَنفُسِهِمْ لَا تَقْنَطُوا مِن رَّحْمَةِ اللَّهِ إِنَّ اللَّهَ يَغْفِرُ الذُّنُوبَ جَمِيعًا﴾"),
                AssistantCitation("صحيح البخاري", "سيد الاستغفار (٦٣٠٦)", "اللَّهُمَّ أَنْتَ رَبِّي لَا إِلَهَ إِلَّا أَنْتَ... فَاغْفِرْ لِي فَإِنَّهُ لَا يَغْفِرُ الذُّنُوبَ إِلَّا أَنْتَ")
            )
        ),
        CuratedTopic(
            keywords = listOf("حج", "عمرة", "ذي الحجة", "عرفة", "تلبية", "hajj", "umrah", "arafah", "dhul hijjah"),
            titleAr = "فضل الحج وعشر ذي الحجة",
            titleEn = "Virtues of Hajj & Dhul-Hijjah",
            answerAr = "أيام العشر الأوائل من ذي الحجة من أعظم أيام السنة في العمل الصالح، وفي يوم عرفة يُكفّر صيامه لغير الحاج سنة ماضية وسنة قادمة.",
            answerEn = "The first ten days of Dhul-Hijjah are among the most beloved days for righteous deeds. Fasting the Day of Arafah (for non-pilgrims) expiates the sins of the previous and coming year.",
            citations = listOf(
                AssistantCitation("القرآن الكريم", "سورة الفجر ٨٩:١-٢", "﴿وَالْفَجْرِ ۝ وَلَيَالٍ عَشْرٍ﴾"),
                AssistantCitation("صحيح البخاري", "كتاب العيدين (٩٦٩)", "مَا مِنْ أَيَّامٍ العَمَلُ الصَّالِحُ فِيهِنَّ أَحَبُّ إِلَى اللَّهِ مِنْ هَذِهِ الأَيَّامِ العَشْرِ"),
                AssistantCitation("صحيح مسلم", "صيام يوم عرفة (١١٦٢)", "صِيَامُ يَوْمِ عَرَفَةَ، أَحْتَسِبُ عَلَى اللَّهِ أَنْ يُكَفِّرَ السَّنَةَ الَّتِي قَبْلَهُ وَالسَّنَةَ الَّتِي بَعْدَهُ")
            )
        )
    )

    override fun suggestedTopics(isArabic: Boolean): List<String> =
        curatedTopics.map { if (isArabic) it.titleAr else it.titleEn }

    override suspend fun ask(
        question: String,
        isArabic: Boolean,
        cachedAyahs: List<CachedAyahEntity>
    ): AssistantResponse {
        val normQ = ArabicTextNormalizer.normalize(question)
        if (normQ.isBlank()) {
            return AssistantResponse(
                answerAr = "اكتب سؤالاً أو اختر أحد الموضوعات المقترحة للبحث في المراجع الموثوقة.",
                answerEn = "Type a question or choose a suggested topic to search verified sources.",
                citations = emptyList()
            )
        }

        // 1. Check curated verified topics first
        val topicMatch = curatedTopics.firstOrNull { topic ->
            topic.keywords.any { kw -> normQ.contains(ArabicTextNormalizer.normalize(kw)) } ||
                normQ.contains(ArabicTextNormalizer.normalize(topic.titleAr)) ||
                normQ.contains(ArabicTextNormalizer.normalize(topic.titleEn))
        }
        if (topicMatch != null) {
            return AssistantResponse(
                answerAr = topicMatch.answerAr,
                answerEn = topicMatch.answerEn,
                citations = topicMatch.citations,
                isLiveAiGenerated = false
            )
        }

        // 2. Search locally cached Quran ayahs & Tafsir al-Muyassar
        val terms = normQ.split(" ").filter { it.length >= 2 }
        val localMatches = if (terms.isNotEmpty() && cachedAyahs.isNotEmpty()) {
            cachedAyahs.filter { ayah ->
                val normAyah = ArabicTextNormalizer.normalize(ayah.textUthmani)
                val normTafsir = ArabicTextNormalizer.normalize(ayah.tafsirText)
                val normTrans = ArabicTextNormalizer.normalize(ayah.translationText)
                terms.any { t -> normAyah.contains(t) || normTafsir.contains(t) || normTrans.contains(t) }
            }.take(4)
        } else emptyList()

        if (localMatches.isNotEmpty()) {
            val cites = localMatches.map { a ->
                AssistantCitation(
                    sourceTitle = if (isArabic) "${a.surahNameAr} (${a.tafsirEdition})" else "${a.surahNameEn} (${a.translationEdition})",
                    reference = "${a.surahNumber}:${a.numberInSurah}",
                    excerpt = if (isArabic && a.tafsirText.isNotBlank()) {
                        "﴿${a.textUthmani}﴾\n${a.tafsirText}"
                    } else if (!isArabic && a.translationText.isNotBlank()) {
                        "﴿${a.textUthmani}﴾\n${a.translationText}"
                    } else "﴿${a.textUthmani}﴾"
                )
            }
            return AssistantResponse(
                answerAr = "تم العثور على ${cites.size} مراجع مطابقة داخل الآيات والتفاسير المحفوظة محلياً:",
                answerEn = "Found ${cites.size} matching references in your offline cached Quran & Tafsir:",
                citations = cites,
                isLiveAiGenerated = false
            )
        }

        // 3. Honest fallback — never invent or fake an Islamic ruling/answer
        return AssistantResponse(
            answerAr = "لم أجد مطابقة مباشرة في قاعدة المراجع المحلية الموثقة. جرّب موضوعاً مقترحاً (مثل: الصبر، الحفظ، رمضان، الجمعة، التوبة، الحج) أو افتح السورة في المصحف لحفظها محلياً ثم ابحث فيها. ملاحظة: الأسئلة المفتوحة بالذكاء الاصطناعي المباشر تتطلب تفعيل Firebase AI Logic من لوحة AI Studio.",
            answerEn = "No direct match was found in the offline verified reference library. Try a suggested topic (Patience, Hifz, Ramadan, Friday, Repentance, Hajj) or open Surahs in the Mushaf to cache them for offline lookup. Note: Open-ended generative AI requires enabling Firebase AI Logic in AI Studio.",
            citations = emptyList(),
            isLiveAiGenerated = false
        )
    }
}
