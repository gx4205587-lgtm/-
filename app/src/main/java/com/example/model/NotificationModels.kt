package com.example.model

import androidx.annotation.Keep
import com.example.data.HijriDateResult
import com.example.data.LocalTimeEngine
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone

enum class NotificationCategory(
    val id: String,
    val labelAr: String,
    val labelEn: String
) {
    PRAYER("prayer", "الصلاة والأذان", "Prayer & Adhan"),
    QURAN("quran", "القرآن والختمة", "Quran & Khatmah"),
    AZKAR("azkar", "الأذكار", "Azkar"),
    OCCASIONS("occasions", "المناسبات الإسلامية", "Islamic Occasions"),
    DAILY_CONTENT("daily", "النفحات اليومية", "Daily Content"),
    WEATHER("weather", "تنبيهات الطقس", "Weather Alerts"),
    ADMIN("admin", "إشعارات الإدارة", "Admin Updates");

    companion object {
        fun fromId(id: String?): NotificationCategory =
            entries.firstOrNull { it.id == id } ?: DAILY_CONTENT
    }
}

enum class NotificationTargetSection(
    val id: String,
    val labelAr: String,
    val labelEn: String
) {
    HOME("home", "الشاشة الرئيسية", "Home"),
    PRAYER("prayer", "مواقيت الصلاة والقبلة", "Prayer & Qibla"),
    MUSHAF_RESUME("mushaf_resume", "متابعة القراءة في المصحف", "Continue Reading"),
    MUSHAF_KAHF("mushaf_kahf", "سورة الكهف في المصحف", "Surah Al-Kahf"),
    QURAN_INDEX("quran", "فهرس السور", "Quran Index"),
    AZKAR("azkar", "الأذكار", "Azkar"),
    AZKAR_MORNING("azkar_morning", "أذكار الصباح", "Morning Azkar"),
    AZKAR_EVENING("azkar_evening", "أذكار المساء", "Evening Azkar"),
    AZKAR_SLEEP("azkar_sleep", "أذكار النوم", "Sleep Azkar"),
    AZKAR_WAKEUP("azkar_wakeup", "أذكار الاستيقاظ", "Wake-up Azkar"),
    AZKAR_AFTER_PRAYER("azkar_after_prayer", "أذكار بعد الصلاة", "After-Prayer Azkar"),
    HIFZ("hifz", "الحفظ والمراجعة", "Hifz & Review"),
    AUDIO("audio", "التلاوات الصوتية", "Audio Library"),
    RADIO("radio", "الإذاعة الإسلامية", "Islamic Radio"),
    CALENDAR("calendar", "التقويم الهجري والمواسم", "Hijri Calendar"),
    IMSAKIYAH("imsakiyah", "إمساكية رمضان", "Ramadan Imsakiyah"),
    TAFSIR("tafsir", "مركز التفاسير", "Tafsir Hub"),
    WEATHER("weather", "حالة الطقس والتوقعات", "Weather & Forecasts"),
    UPDATES("updates", "التحديثات ومشاركة التطبيق", "Updates & Sharing"),
    NOTIFICATIONS("notifications", "مركز الإشعارات", "Notification Center");

    companion object {
        fun fromId(id: String?): NotificationTargetSection =
            entries.firstOrNull { it.id == id } ?: HOME
    }
}

enum class LockScreenVisibility(
    val id: String,
    val labelAr: String,
    val labelEn: String
) {
    PUBLIC("public", "إظهار كامل المحتوى", "Show full content"),
    PRIVATE("private", "إخفاء التفاصيل الحساسة", "Hide sensitive details"),
    SECRET("secret", "إخفاء في شاشة القفل", "Hide on lock screen");

    companion object {
        fun fromId(id: String?): LockScreenVisibility =
            entries.firstOrNull { it.id == id } ?: PUBLIC
    }
}

@Keep
data class NotificationMasterSettings(
    val masterEnabled: Boolean = true,

    // Main category toggles
    val prayerEnabled: Boolean = true,
    val quranEnabled: Boolean = true,
    val azkarEnabled: Boolean = true,
    val occasionsEnabled: Boolean = true,
    val dailyContentEnabled: Boolean = true,
    val weatherAlertsEnabled: Boolean = true,
    val adminBroadcastsEnabled: Boolean = true,

    // Quran reminders
    val quranDailyReadingEnabled: Boolean = true,
    val quranHour: Int = 20,
    val quranMinute: Int = 0,
    val quranWirdReminderEnabled: Boolean = true,
    val quranKhatmahReminderEnabled: Boolean = true,
    val quranHifzReviewEnabled: Boolean = true,
    val hifzHour: Int = 17,
    val hifzMinute: Int = 30,
    val quranAudioReminderEnabled: Boolean = false,
    val audioHour: Int = 21,
    val audioMinute: Int = 15,

    // Azkar reminders
    val azkarMorningEnabled: Boolean = true,
    val morningHour: Int = 6,
    val morningMinute: Int = 30,
    val azkarEveningEnabled: Boolean = true,
    val eveningHour: Int = 17,
    val eveningMinute: Int = 0,
    val azkarSleepEnabled: Boolean = true,
    val sleepHour: Int = 22,
    val sleepMinute: Int = 0,
    val azkarWakeupEnabled: Boolean = true,
    val wakeupHour: Int = 5,
    val wakeupMinute: Int = 30,
    val azkarAfterPrayerEnabled: Boolean = true,
    val azkarIstighfarSalawatEnabled: Boolean = true,
    val istighfarIntervalHours: Int = 3,

    // Islamic occasions
    val occasionRamadanEnabled: Boolean = true,
    val occasionEidsEnabled: Boolean = true,
    val occasionArafahAshuraEnabled: Boolean = true,
    val occasionWhiteDaysEnabled: Boolean = true,
    val occasionMonThuEnabled: Boolean = true,
    val occasionHijriMonthStartEnabled: Boolean = true,

    // Daily varied content
    val dailyAyahEnabled: Boolean = true,
    val dailyAyahHour: Int = 9,
    val dailyAyahMinute: Int = 0,
    val dailyHadithEnabled: Boolean = true,
    val dailyHadithHour: Int = 13,
    val dailyHadithMinute: Int = 30,
    val dailyDuaEnabled: Boolean = true,
    val dailyDuaHour: Int = 15,
    val dailyDuaMinute: Int = 45,
    val dailyInsightEnabled: Boolean = true,
    val dailyInsightHour: Int = 19,
    val dailyInsightMinute: Int = 15,
    val fridayKahfEnabled: Boolean = true,
    val fridayKahfHour: Int = 10,
    val fridayKahfMinute: Int = 0,
    val morningEveningWelcomeEnabled: Boolean = true,

    // Delivery & Quiet Hours
    val activeWeekdays: List<Int> = listOf(1, 2, 3, 4, 5, 6, 7),
    val soundEnabled: Boolean = true,
    val vibrationEnabled: Boolean = true,
    val lockScreenVisibilityId: String = "public",
    val dndEnabled: Boolean = false,
    val dndStartHour: Int = 22,
    val dndStartMinute: Int = 30,
    val dndEndHour: Int = 4,
    val dndEndMinute: Int = 30,
    val dndAllowAdhanOverride: Boolean = true
) {
    fun lockScreenVisibility(): LockScreenVisibility = LockScreenVisibility.fromId(lockScreenVisibilityId)

    fun isCategoryEnabled(category: NotificationCategory): Boolean {
        if (!masterEnabled) return false
        return when (category) {
            NotificationCategory.PRAYER -> prayerEnabled
            NotificationCategory.QURAN -> quranEnabled
            NotificationCategory.AZKAR -> azkarEnabled
            NotificationCategory.OCCASIONS -> occasionsEnabled
            NotificationCategory.DAILY_CONTENT -> dailyContentEnabled
            NotificationCategory.WEATHER -> weatherAlertsEnabled
            NotificationCategory.ADMIN -> adminBroadcastsEnabled
        }
    }

    fun isWeekdayEnabled(calendarDayOfWeek: Int): Boolean {
        if (activeWeekdays.isEmpty()) return false
        return calendarDayOfWeek in activeWeekdays
    }

    /**
     * Checks whether [hour]:[minute] falls inside the user's Quiet Hours (DND) window.
     * Supports both same-day windows (e.g. 13:00..15:00) and overnight windows (e.g. 22:30..04:30).
     */
    fun isInQuietHours(hour: Int, minute: Int): Boolean {
        if (!dndEnabled) return false
        val start = dndStartHour.coerceIn(0, 23) * 60 + dndStartMinute.coerceIn(0, 59)
        val end = dndEndHour.coerceIn(0, 23) * 60 + dndEndMinute.coerceIn(0, 59)
        if (start == end) return false
        val current = hour.coerceIn(0, 23) * 60 + minute.coerceIn(0, 59)
        return if (start < end) {
            current in start until end
        } else {
            current >= start || current < end
        }
    }
}

data class DailyCuratedItem(
    val key: String,
    val kind: String, // "ayah" | "hadith" | "dua" | "insight"
    val titleAr: String,
    val titleEn: String,
    val bodyAr: String,
    val bodyEn: String,
    val sourceAr: String,
    val sourceEn: String,
    val targetSection: String
)

/**
 * Curated daily Islamic content using ONLY verified Quranic verses,
 * Sahih al-Bukhari / Sahih Muslim Hadiths, and authentic Prophetic Duas.
 */
object DailyIslamicContentCatalog {
    val ayahs = listOf(
        DailyCuratedItem(
            key = "ayah_baqarah_186",
            kind = "ayah",
            titleAr = "آية اليوم — البقرة ١٨٦",
            titleEn = "Ayah of the Day — Al-Baqarah 186",
            bodyAr = "﴿وَإِذَا سَأَلَكَ عِبَادِي عَنِّي فَإِنِّي قَرِيبٌ ۖ أُجِيبُ دَعْوَةَ الدَّاعِ إِذَا دَعَانِ﴾",
            bodyEn = "And when My servants ask you concerning Me - indeed I am near. I respond to the invocation of the supplicant when he calls upon Me.",
            sourceAr = "سورة البقرة: ١٨٦",
            sourceEn = "Surah Al-Baqarah: 186",
            targetSection = NotificationTargetSection.QURAN_INDEX.id
        ),
        DailyCuratedItem(
            key = "ayah_rad_28",
            kind = "ayah",
            titleAr = "آية اليوم — الرعد ٢٨",
            titleEn = "Ayah of the Day — Ar-Ra'd 28",
            bodyAr = "﴿الَّذِينَ آمَنُوا وَتَطْمَئِنُّ قُلُوبُهُم بِذِكْرِ اللَّهِ ۗ أَلَا بِذِكْرِ اللَّهِ تَطْمَئِنُّ الْقُلُوبُ﴾",
            bodyEn = "Those who have believed and whose hearts are assured by the remembrance of Allah. Unquestionably, by the remembrance of Allah hearts are assured.",
            sourceAr = "سورة الرعد: ٢٨",
            sourceEn = "Surah Ar-Ra'd: 28",
            targetSection = NotificationTargetSection.AZKAR.id
        ),
        DailyCuratedItem(
            key = "ayah_inshirah_5_6",
            kind = "ayah",
            titleAr = "آية اليوم — الشرح ٥-٦",
            titleEn = "Ayah of the Day — Ash-Sharh 5-6",
            bodyAr = "﴿فَإِنَّ مَعَ الْعُسْرِ يُسْرًا ۝ إِنَّ مَعَ الْعُسْرِ يُسْرًا﴾",
            bodyEn = "For indeed, with hardship will be ease. Indeed, with hardship will be ease.",
            sourceAr = "سورة الشرح: ٥-٦",
            sourceEn = "Surah Ash-Sharh: 5-6",
            targetSection = NotificationTargetSection.MUSHAF_RESUME.id
        ),
        DailyCuratedItem(
            key = "ayah_nahl_97",
            kind = "ayah",
            titleAr = "آية اليوم — النحل ٩٧",
            titleEn = "Ayah of the Day — An-Nahl 97",
            bodyAr = "﴿مَنْ عَمِلَ صَالِحًا مِّن ذَكَرٍ أَوْ أُنثَىٰ وَهُوَ مُؤْمِنٌ فَلَنُحْيِيَنَّهُ حَيَاةً طَيِّبَةً﴾",
            bodyEn = "Whoever does righteousness, whether male or female, while a believer - We will surely cause them to live a good life.",
            sourceAr = "سورة النحل: ٩٧",
            sourceEn = "Surah An-Nahl: 97",
            targetSection = NotificationTargetSection.MUSHAF_RESUME.id
        ),
        DailyCuratedItem(
            key = "ayah_ahzab_41",
            kind = "ayah",
            titleAr = "آية اليوم — الأحزاب ٤١-٤٢",
            titleEn = "Ayah of the Day — Al-Ahzab 41-42",
            bodyAr = "﴿يَا أَيُّهَا الَّذِينَ آمَنُوا اذْكُرُوا اللَّهَ ذِكْرًا كَثِيرًا ۝ وَسَبِّحُوهُ بُكْرَةً وَأَصِيلًا﴾",
            bodyEn = "O you who have believed, remember Allah with much remembrance and exalt Him morning and afternoon.",
            sourceAr = "سورة الأحزاب: ٤١-٤٢",
            sourceEn = "Surah Al-Ahzab: 41-42",
            targetSection = NotificationTargetSection.AZKAR_MORNING.id
        )
    )

    val authenticHadiths = listOf(
        DailyCuratedItem(
            key = "hadith_bukhari_5027",
            kind = "hadith",
            titleAr = "حديث اليوم (صحيح البخاري)",
            titleEn = "Hadith of the Day (Sahih al-Bukhari)",
            bodyAr = "قال رسول الله ﷺ: «خَيْرُكُمْ مَنْ تَعَلَّمَ القُرْآنَ وَعَلَّمَهُ»",
            bodyEn = "The Messenger of Allah ﷺ said: \"The best among you are those who learn the Quran and teach it.\"",
            sourceAr = "صحيح البخاري (5027)",
            sourceEn = "Sahih al-Bukhari 5027",
            targetSection = NotificationTargetSection.MUSHAF_RESUME.id
        ),
        DailyCuratedItem(
            key = "hadith_muslim_804",
            kind = "hadith",
            titleAr = "حديث اليوم (صحيح مسلم)",
            titleEn = "Hadith of the Day (Sahih Muslim)",
            bodyAr = "قال رسول الله ﷺ: «اقْرَؤُوا القُرْآنَ؛ فإنَّه يَأْتي يَومَ القِيامَةِ شَفِيعًا لأَصْحابِهِ»",
            bodyEn = "The Messenger of Allah ﷺ said: \"Recite the Quran, for on the Day of Resurrection it will come as an intercessor for its companions.\"",
            sourceAr = "صحيح مسلم (804)",
            sourceEn = "Sahih Muslim 804",
            targetSection = NotificationTargetSection.MUSHAF_RESUME.id
        ),
        DailyCuratedItem(
            key = "hadith_bukhari_6406",
            kind = "hadith",
            titleAr = "حديث اليوم (متفق عليه)",
            titleEn = "Hadith of the Day (Agreed Upon)",
            bodyAr = "قال رسول الله ﷺ: «كَلِمَتَانِ خَفِيفَتَانِ عَلَى اللِّسَانِ، ثَقِيلَتَانِ فِي المِيزَانِ، حَبِيبَتَانِ إِلَى الرَّحْمَنِ: سُبْحَانَ اللَّهِ وَبِحَمْدِهِ، سُبْحَانَ اللَّهِ العَظِيمِ»",
            bodyEn = "The Prophet ﷺ said: \"Two words are light on the tongue, heavy on the Scale, and beloved to the Most Merciful: SubhanAllahi wa bihamdihi, SubhanAllahil-Azim.\"",
            sourceAr = "صحيح البخاري (6406) ومسلم (2694)",
            sourceEn = "Sahih al-Bukhari 6406 & Muslim 2694",
            targetSection = NotificationTargetSection.AZKAR.id
        ),
        DailyCuratedItem(
            key = "hadith_bukhari_6465",
            kind = "hadith",
            titleAr = "حديث اليوم (متفق عليه)",
            titleEn = "Hadith of the Day (Agreed Upon)",
            bodyAr = "قال رسول الله ﷺ: «أَحَبُّ الأَعْمَالِ إِلَى اللَّهِ تَعَالَى أَدْوَمُهَا وَإِنْ قَلَّ»",
            bodyEn = "The Prophet ﷺ said: \"The most beloved deeds to Allah are those done consistently, even if they are small.\"",
            sourceAr = "صحيح البخاري (6465) ومسلم (783)",
            sourceEn = "Sahih al-Bukhari 6465 & Muslim 783",
            targetSection = NotificationTargetSection.HIFZ.id
        ),
        DailyCuratedItem(
            key = "hadith_muslim_2699",
            kind = "hadith",
            titleAr = "حديث اليوم (صحيح مسلم)",
            titleEn = "Hadith of the Day (Sahih Muslim)",
            bodyAr = "قال رسول الله ﷺ: «وَمَنْ سَلَكَ طَرِيقًا يَلْتَمِسُ فِيهِ عِلْمًا، سَهَّلَ اللَّهُ لَهُ بِهِ طَرِيقًا إِلَى الجَنَّةِ»",
            bodyEn = "The Prophet ﷺ said: \"Whoever treads a path in search of knowledge, Allah makes easy for him a path to Paradise.\"",
            sourceAr = "صحيح مسلم (2699)",
            sourceEn = "Sahih Muslim 2699",
            targetSection = NotificationTargetSection.TAFSIR.id
        )
    )

    val duas = listOf(
        DailyCuratedItem(
            key = "dua_rabbana_atina",
            kind = "dua",
            titleAr = "دعاء اليوم — من القرآن الكريم",
            titleEn = "Daily Dua — From the Noble Quran",
            bodyAr = "﴿رَبَّنَا آتِنَا فِي الدُّنْيَا حَسَنَةً وَفِي الْآخِرَةِ حَسَنَةً وَقِنَا عَذَابَ النَّارِ﴾",
            bodyEn = "Our Lord, give us in this world that which is good and in the Hereafter that which is good and protect us from the punishment of the Fire.",
            sourceAr = "سورة البقرة: ٢٠١",
            sourceEn = "Surah Al-Baqarah: 201",
            targetSection = NotificationTargetSection.AZKAR.id
        ),
        DailyCuratedItem(
            key = "dua_muslim_2721",
            kind = "dua",
            titleAr = "دعاء اليوم (صحيح مسلم)",
            titleEn = "Daily Dua (Sahih Muslim)",
            bodyAr = "«اللَّهُمَّ إِنِّي أَسْأَلُكَ الهُدَى وَالتُّقَى وَالعَفَافَ وَالغِنَى»",
            bodyEn = "\"O Allah, I ask You for guidance, piety, chastity, and contentment.\"",
            sourceAr = "صحيح مسلم (2721)",
            sourceEn = "Sahih Muslim 2721",
            targetSection = NotificationTargetSection.AZKAR.id
        ),
        DailyCuratedItem(
            key = "dua_muadh_sunnah",
            kind = "dua",
            titleAr = "دعاء اليوم (وصية نبوية)",
            titleEn = "Daily Dua (Prophetic Advice)",
            bodyAr = "«اللَّهُمَّ أَعِنِّي عَلَى ذِكْرِكَ، وَشُكْرِكَ، وَحُسْنِ عِبَادَتِكَ»",
            bodyEn = "\"O Allah, help me to remember You, thank You, and worship You in the best manner.\"",
            sourceAr = "سنن أبي داود (1522) بإسناد صحيح",
            sourceEn = "Sunan Abi Dawud 1522 (Sahih)",
            targetSection = NotificationTargetSection.AZKAR_AFTER_PRAYER.id
        ),
        DailyCuratedItem(
            key = "dua_taha_25",
            kind = "dua",
            titleAr = "دعاء اليوم — من القرآن الكريم",
            titleEn = "Daily Dua — From the Noble Quran",
            bodyAr = "﴿رَبِّ اشْرَحْ لِي صَدْرِي ۝ وَيَسِّرْ لِي أَمْرِي﴾",
            bodyEn = "My Lord, expand for me my breast [with assurance] and ease for me my task.",
            sourceAr = "سورة طه: ٢٥-٢٦",
            sourceEn = "Surah Taha: 25-26",
            targetSection = NotificationTargetSection.AZKAR.id
        )
    )

    val insights = listOf(
        DailyCuratedItem(
            key = "insight_fatihah_guidance",
            kind = "insight",
            titleAr = "فائدة قرآنية",
            titleEn = "Quranic Insight",
            bodyAr = "في كل ركعة ندعو بـ ﴿اهْدِنَا الصِّرَاطَ الْمُسْتَقِيمَ﴾؛ فالهداية حاجة متجددة في كل لحظة علمًا وعملاً وثباتًا.",
            bodyEn = "In every rak'ah we recite \"Guide us to the straight path\"—reminding us that guidance in knowledge, action, and steadfastness is a continual need.",
            sourceAr = "تدبر سورة الفاتحة",
            sourceEn = "Reflection on Al-Fatihah",
            targetSection = NotificationTargetSection.TAFSIR.id
        ),
        DailyCuratedItem(
            key = "insight_tadabbur_muzzammil",
            kind = "insight",
            titleAr = "فائدة قرآنية",
            titleEn = "Quranic Insight",
            bodyAr = "﴿وَرَتِّلِ الْقُرْآنَ تَرْتِيلًا﴾ — التمهّل عند القراءة يفتح أبواب التدبر وفهم المعاني ويعين على حفظ الآيات.",
            bodyEn = "\"And recite the Quran with measured recitation\" — Measured, unhurried recitation unlocks reflection and aids memorization.",
            sourceAr = "سورة المزمل: ٤",
            sourceEn = "Surah Al-Muzzammil: 4",
            targetSection = NotificationTargetSection.MUSHAF_RESUME.id
        ),
        DailyCuratedItem(
            key = "insight_dhikr_constancy",
            kind = "insight",
            titleAr = "فائدة قرآنية",
            titleEn = "Quranic Insight",
            bodyAr = "قليلٌ دائم من تلاوة القرآن والذكر يوميًا يُحدث أثرًا عميقًا في سكينة القلب وبركة الوقت.",
            bodyEn = "A small, consistent daily portion of Quran recitation and dhikr brings lasting serenity and blessing to your time.",
            sourceAr = "سورة ص: ٢٩",
            sourceEn = "Surah Sad: 29",
            targetSection = NotificationTargetSection.HIFZ.id
        )
    )

    fun pickForDay(items: List<DailyCuratedItem>, dayOfYear: Int): DailyCuratedItem {
        val safeIdx = ((dayOfYear % items.size) + items.size) % items.size
        return items[safeIdx]
    }
}

data class IslamicOccasionMatch(
    val id: String,
    val titleAr: String,
    val titleEn: String,
    val bodyAr: String,
    val bodyEn: String,
    val targetSection: String,
    val kind: String // "ramadan" | "eid" | "arafah_ashura" | "white_days" | "mon_thu" | "hijri_month"
)

object IslamicOccasionDetector {
    /**
     * Evaluates all Islamic calendar occasions for [localCalendar] using [LocalTimeEngine.computeHijri]
     * with the admin/user [hijriDayOffset] (-2..+2). Works 100% offline.
     */
    fun detectForDate(
        localCalendar: Calendar,
        hijriDayOffset: Int,
        settings: NotificationMasterSettings
    ): List<IslamicOccasionMatch> {
        val hijri: HijriDateResult = LocalTimeEngine.computeHijri(localCalendar, hijriDayOffset)
        val dow = localCalendar.get(Calendar.DAY_OF_WEEK)
        val matches = mutableListOf<IslamicOccasionMatch>()

        // 1. Start of Hijri Month (Day 1)
        if (settings.occasionHijriMonthStartEnabled && hijri.day == 1) {
            matches += IslamicOccasionMatch(
                id = "hijri_month_${hijri.year}_${hijri.month}",
                titleAr = "غرة شهر ${hijri.monthAr} ${hijri.year} هـ",
                titleEn = "Start of ${hijri.monthEn} ${hijri.year} AH",
                bodyAr = "اللهم أهلّه علينا بالأمن والإيمان والسلامة والإسلام، ربي وربك الله.",
                bodyEn = "May Allah begin this new Hijri month upon us with peace, faith, safety, and blessings.",
                targetSection = NotificationTargetSection.CALENDAR.id,
                kind = "hijri_month"
            )
        }

        // 2. Ramadan occasions
        if (settings.occasionRamadanEnabled && hijri.month == 9) {
            when (hijri.day) {
                1 -> matches += IslamicOccasionMatch(
                    id = "ramadan_start_${hijri.year}",
                    titleAr = "مبارك عليكم شهر رمضان ${hijri.year} هـ",
                    titleEn = "Ramadan Mubarak ${hijri.year} AH",
                    bodyAr = "أهلاً بشهر القرآن والرحمة؛ تفقد الإمساكية وابدأ خطة الختمة.",
                    bodyEn = "Welcome to the month of the Quran and mercy. Check Imsakiyah and your Khatmah plan.",
                    targetSection = NotificationTargetSection.IMSAKIYAH.id,
                    kind = "ramadan"
                )
                in 21..29 -> matches += IslamicOccasionMatch(
                    id = "ramadan_last10_${hijri.year}_${hijri.day}",
                    titleAr = if (hijri.day % 2 == 1) "العشر الأواخر وليلة وتر (${hijri.day} رمضان)" else "العشر الأواخر من رمضان (${hijri.day} رمضان)",
                    titleEn = if (hijri.day % 2 == 1) "Odd Night of Last 10 Days (${hijri.day} Ramadan)" else "Last 10 Days of Ramadan (${hijri.day} Ramadan)",
                    bodyAr = "تحرّوا ليلة القدر وأكثروا من: «اللهم إنك عفو تحب العفو فاعف عني».",
                    bodyEn = "Seek Laylat al-Qadr and supplicate abundantly: \"O Allah, You are Pardoning and love to pardon, so pardon me.\"",
                    targetSection = NotificationTargetSection.AZKAR.id,
                    kind = "ramadan"
                )
            }
        }

        // 3. Eids
        if (settings.occasionEidsEnabled) {
            if (hijri.month == 10 && hijri.day == 1) {
                matches += IslamicOccasionMatch(
                    id = "eid_fitr_${hijri.year}",
                    titleAr = "عيد الفطر المبارك 🌙",
                    titleEn = "Eid al-Fitr Mubarak 🌙",
                    bodyAr = "تقبّل الله منا ومنكم صالح الأعمال، وأعاد الله عليكم العيد باليمن والبركات.",
                    bodyEn = "Taqabbal Allahu minna wa minkum! May Allah accept our fasting and good deeds.",
                    targetSection = NotificationTargetSection.CALENDAR.id,
                    kind = "eid"
                )
            }
            if (hijri.month == 12 && hijri.day == 10) {
                matches += IslamicOccasionMatch(
                    id = "eid_adha_${hijri.year}",
                    titleAr = "عيد الأضحى المبارك ✨",
                    titleEn = "Eid al-Adha Mubarak ✨",
                    bodyAr = "كل عام وأنتم بخير؛ تقبّل الله طاعاتكم وأدام عليكم الأفراح والمسرات.",
                    bodyEn = "Eid al-Adha Mubarak! May Allah accept your worship and bless your gatherings.",
                    targetSection = NotificationTargetSection.CALENDAR.id,
                    kind = "eid"
                )
            }
        }

        // 4. Day of Arafah (12/9), 10th Muharram Ashura (1/10), & Dhul Hijjah first 9
        if (settings.occasionArafahAshuraEnabled) {
            if (hijri.month == 12 && hijri.day == 9) {
                matches += IslamicOccasionMatch(
                    id = "arafah_${hijri.year}",
                    titleAr = "يوم عرفة — ٩ ذو الحجة",
                    titleEn = "Day of Arafah — 9 Dhu al-Hijjah",
                    bodyAr = "يوم عظيم الدعاء؛ صيامه لغير الحاج يُكفّر السنة الماضية والباقية (صحيح مسلم).",
                    bodyEn = "The Day of Arafah: fasting expiates sins of the past and coming year (Sahih Muslim).",
                    targetSection = NotificationTargetSection.AZKAR.id,
                    kind = "arafah_ashura"
                )
            }
            if (hijri.month == 1 && hijri.day == 10) {
                matches += IslamicOccasionMatch(
                    id = "ashura_${hijri.year}",
                    titleAr = "يوم عاشوراء — ١٠ محرم",
                    titleEn = "Day of Ashura — 10 Muharram",
                    bodyAr = "يُستحب صيامه مع استحضار الشكر لله، وصيامه يُكفّر السنة الماضية (صحيح مسلم).",
                    bodyEn = "Recommended day of fasting; fasting Ashura expiates sins of the previous year (Sahih Muslim).",
                    targetSection = NotificationTargetSection.CALENDAR.id,
                    kind = "arafah_ashura"
                )
            }
            if (hijri.month == 1 && hijri.day == 9) {
                matches += IslamicOccasionMatch(
                    id = "tasua_${hijri.year}",
                    titleAr = "يوم تاسوعاء — ٩ محرم",
                    titleEn = "9th of Muharram (Tasu'a)",
                    bodyAr = "تذكير بصيام تاسوعاء وعاشوراء اقتداءً بهدي النبي ﷺ.",
                    bodyEn = "Reminder to fast the 9th and 10th of Muharram following the Prophetic Sunnah.",
                    targetSection = NotificationTargetSection.CALENDAR.id,
                    kind = "arafah_ashura"
                )
            }
        }

        // 5. White Days (13, 14, 15 of every Hijri month except 12/13 which is Tashreeq)
        if (settings.occasionWhiteDaysEnabled && hijri.day in 13..15 && !(hijri.month == 12 && hijri.day == 13)) {
            matches += IslamicOccasionMatch(
                id = "white_day_${hijri.year}_${hijri.month}_${hijri.day}",
                titleAr = "الأيام البيض (${hijri.day} ${hijri.monthAr})",
                titleEn = "White Days Fasting (${hijri.day} ${hijri.monthEn})",
                bodyAr = "تذكير بفضل صيام الأيام البيض من كل شهر هجري (١٣، ١٤، ١٥).",
                bodyEn = "Reminder of the virtue of fasting the White Days (13th, 14th, 15th of the Hijri month).",
                targetSection = NotificationTargetSection.CALENDAR.id,
                kind = "white_days"
            )
        }

        // 6. Monday & Thursday fasting
        if (settings.occasionMonThuEnabled && (dow == Calendar.MONDAY || dow == Calendar.THURSDAY)) {
            val isMon = dow == Calendar.MONDAY
            matches += IslamicOccasionMatch(
                id = "fasting_sunnah_${localCalendar.get(Calendar.YEAR)}_${localCalendar.get(Calendar.DAY_OF_YEAR)}",
                titleAr = if (isMon) "تذكير صيام يوم الإثنين" else "تذكير صيام يوم الخميس",
                titleEn = if (isMon) "Monday Sunnah Fasting Reminder" else "Thursday Sunnah Fasting Reminder",
                bodyAr = "تُعرض الأعمال يوم الإثنين والخميس؛ اغتنم فضل الصيام والذكر اليوم.",
                bodyEn = "Deeds are presented on Mondays and Thursdays; take part in fasting and remembrance today.",
                targetSection = NotificationTargetSection.AZKAR.id,
                kind = "mon_thu"
            )
        }

        return matches
    }
}
