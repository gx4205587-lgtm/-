package com.example.model

import androidx.annotation.Keep
import com.example.data.LocalTimeEngine
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow

@Keep
@IgnoreExtraProperties
data class IslamicSeasonDoc(
    @DocumentId val id: String = "",
    val seasonKey: String = "",
    val nameAr: String = "",
    val nameEn: String = "",
    val greetingAr: String = "",
    val greetingEn: String = "",
    val cardTitleAr: String = "",
    val cardTitleEn: String = "",
    val cardBodyAr: String = "",
    val cardBodyEn: String = "",
    val enabled: Boolean = true,
    val priority: Long = 10L,
    val startDate: String = "",
    val endDate: String = "",
    val startTime: String = "",
    val endTime: String = "",
    val hijriMonth: Long = 0L,
    val hijriStartDay: Long = 0L,
    val hijriEndDay: Long = 0L,
    val seasonDateType: String = "both",
    val isWeeklyFriday: Boolean = false,
    val primaryHex: String = "#0B6E4F",
    val secondaryHex: String = "#D4AF37",
    val backgroundLightHex: String = "#FAF8F2",
    val backgroundDarkHex: String = "#071913",
    val textPrimaryLightHex: String = "#13221C",
    val textPrimaryDarkHex: String = "#F4EFE2",
    val heroStartHex: String = "#062B20",
    val heroEndHex: String = "#0B6E4F",
    val motifStyle: String = "none",
    val navStyle: String = "classic",
    val fontFamilyKey: String = "cairo",
    val fontScale: Double = 1.0,
    val iconStyle: String = "rounded",
    val animationStyle: String = "gentle",
    val cardStyle: String = "rounded",
    val preferredDarkMode: String = "follow",
    val bannerImageUrl: String = "",
    val logoUrl: String = "",
    val cardSurfaceLightHex: String = "",
    val cardSurfaceDarkHex: String = "",
    val fontWeightKey: String = "normal",
    val cornerRadiusDp: Long = 20L,
    val cardElevationDp: Long = 2L,
    val cardOpacity: Double = 1.0,
    val mushafBgHex: String = "",
    val prayerCardAccentHex: String = "",
    val isCustomTheme: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

enum class SeasonActivationReason {
    DEFAULT_FALLBACK,
    SCHEDULED,
    WEEKLY_FRIDAY,
    MANUAL_OVERRIDE,
    USER_MANUAL_OVERRIDE,
    ADMIN_FORCED
}

object UserAppearanceMode {
    const val AUTO_SEASONAL = "auto_seasonal"
    const val MANUAL_THEME = "manual_theme"
    const val LIGHT = "light"
    const val DARK = "dark"
    const val SYSTEM = "system"
    val ALL: Set<String> = setOf(AUTO_SEASONAL, MANUAL_THEME, LIGHT, DARK, SYSTEM)

    const val POLARITY_FOLLOW = "follow"
    const val POLARITY_LIGHT = "light"
    const val POLARITY_DARK = "dark"
    const val POLARITY_SYSTEM = "system"
    val ALL_POLARITIES: Set<String> = setOf(POLARITY_FOLLOW, POLARITY_LIGHT, POLARITY_DARK, POLARITY_SYSTEM)

    fun normalize(raw: String?): String {
        val v = raw?.trim().orEmpty()
        return if (v in ALL) v else AUTO_SEASONAL
    }

    fun normalizePolarity(raw: String?): String {
        val v = raw?.trim()?.lowercase().orEmpty()
        return if (v in ALL_POLARITIES) v else POLARITY_FOLLOW
    }
}

data class ResolvedSeasonTheme(
    val season: IslamicSeasonDoc,
    val reason: SeasonActivationReason,
    val isBuiltIn: Boolean,
    val effectiveThemeMode: String = "system"
)

data class ThemeContrastReport(
    val lightTextContrast: Double,
    val darkTextContrast: Double,
    val heroTitleContrast: Double,
    val isValid: Boolean,
    val warningsAr: List<String>,
    val warningsEn: List<String>
)

object IslamicSeasonPresets {
    const val KEY_DEFAULT = "default"
    val VALID_MOTIFS = listOf("none", "crescent_lanterns", "stars_geometric", "kaaba_rays", "mosque_arch", "olive_minimal")
    val VALID_NAV_STYLES = listOf("classic", "floating_pill", "accent_bar")
    val VALID_FONTS = listOf("cairo", "amiri", "scheherazade")
    val VALID_MODES = listOf("auto", "manual", "default")
    val VALID_ICON_STYLES = listOf("rounded", "outlined", "classic")
    val VALID_ANIMATION_STYLES = listOf("gentle", "sparkles", "crescent_glow", "none")
    val VALID_CARD_STYLES = listOf("rounded", "elevated", "bordered")
    val VALID_FONT_WEIGHTS = listOf("normal", "medium", "bold")
    val VALID_DATE_TYPES = listOf("both", "gregorian", "hijri", "season", "friday", "manual")
    val VALID_PREFERRED_DARK_MODES = listOf("follow", "light", "dark")

    val defaultSeason = IslamicSeasonDoc(
        id = KEY_DEFAULT,
        seasonKey = KEY_DEFAULT,
        nameAr = "الثيم الأساسي (نور الهجرين)",
        nameEn = "Default (Noor Al-Hijrain)",
        greetingAr = "السلام عليكم ورحمة الله وبركاته",
        greetingEn = "Peace be upon you",
        enabled = true,
        priority = 0L,
        seasonDateType = "manual",
        primaryHex = "#0B6E4F",
        secondaryHex = "#D4AF37",
        backgroundLightHex = "#FAF8F2",
        backgroundDarkHex = "#071913",
        textPrimaryLightHex = "#13221C",
        textPrimaryDarkHex = "#F4EFE2",
        heroStartHex = "#062B20",
        heroEndHex = "#0B6E4F",
        motifStyle = "stars_geometric",
        navStyle = "classic",
        fontFamilyKey = "cairo",
        fontScale = 1.0,
        iconStyle = "rounded",
        animationStyle = "gentle",
        cardStyle = "rounded",
        preferredDarkMode = "follow"
    )

    /**
     * 17 additional built-in themes + [defaultSeason] = 18 built-in editable themes covering
     * Islamic occasions, weekly Friday, meteorological seasons, Night/Calm moods, and custom starters.
     * Mawlid is disabled by default and only activates when enabled by an admin.
     */
    val builtInSeasons: List<IslamicSeasonDoc> = listOf(
        IslamicSeasonDoc(
            id = "emerald_gold",
            seasonKey = "emerald_gold",
            nameAr = "الثيم الملكي الأخضر والذهبي",
            nameEn = "Royal Emerald & Gold",
            greetingAr = "نور الهجرين • الفخامة الزمردية والذهبية",
            greetingEn = "Luxury Emerald & Antique Gold",
            cardTitleAr = "الهوية البصرية الزمردية والذهبية",
            cardTitleEn = "Emerald & Gold Identity",
            cardBodyAr = "تدرجات الأخضر الزمردي الملكي مع لمسات الذهب العتيق لراحة العين وصفاء القراءة والذكر.",
            cardBodyEn = "Deep royal emerald surfaces paired with warm brushed gold accents for calm devotion.",
            enabled = true,
            priority = 5L,
            seasonDateType = "manual",
            primaryHex = "#085F42",
            secondaryHex = "#D4AF37",
            backgroundLightHex = "#F7FBF8",
            backgroundDarkHex = "#041610",
            textPrimaryLightHex = "#0E261D",
            textPrimaryDarkHex = "#F7F2E2",
            heroStartHex = "#032117",
            heroEndHex = "#0A6A4A",
            motifStyle = "stars_geometric",
            navStyle = "floating_pill",
            fontFamilyKey = "cairo",
            fontWeightKey = "medium",
            animationStyle = "gentle",
            cardStyle = "elevated",
            cornerRadiusDp = 22L,
            cardElevationDp = 4L
        ),
        IslamicSeasonDoc(
            id = "black_gold",
            seasonKey = "black_gold",
            nameAr = "الثيم الأسود والذهبي",
            nameEn = "Obsidian Black & Gold",
            greetingAr = "نور الهجرين • فخامة الليل والذهب",
            greetingEn = "Refined Obsidian & Gold",
            cardTitleAr = "أناقة الأسود مع الذهب الملكي",
            cardTitleEn = "Obsidian & Antique Gold",
            cardBodyAr = "تباين راقٍ ومريح للعين في الإضاءة الهادئة مع لمسات ذهبية دقيقة.",
            cardBodyEn = "High-contrast obsidian surfaces highlighted with brushed gold accents.",
            enabled = true,
            priority = 4L,
            seasonDateType = "manual",
            primaryHex = "#B88A1E",
            secondaryHex = "#E6C25A",
            backgroundLightHex = "#F7F4EC",
            backgroundDarkHex = "#0B0B0D",
            textPrimaryLightHex = "#17140D",
            textPrimaryDarkHex = "#F7F1E1",
            heroStartHex = "#09090B",
            heroEndHex = "#251E10",
            cardSurfaceLightHex = "#FFFFFF",
            cardSurfaceDarkHex = "#151411",
            motifStyle = "stars_geometric",
            navStyle = "floating_pill",
            fontFamilyKey = "amiri",
            fontWeightKey = "medium",
            animationStyle = "sparkles",
            cardStyle = "bordered",
            preferredDarkMode = "dark",
            cornerRadiusDp = 20L,
            cardElevationDp = 2L
        ),
        IslamicSeasonDoc(
            id = "islamic_turquoise",
            seasonKey = "islamic_turquoise",
            nameAr = "الثيم الإسلامي الفيروزي",
            nameEn = "Islamic Turquoise",
            greetingAr = "نور الهجرين • صفاء الفيروز والزخرفة الإسلامية",
            greetingEn = "Serene Islamic Turquoise",
            cardTitleAr = "العمارة الإسلامية باللون الفيروزي",
            cardTitleEn = "Classic Mosque Turquoise",
            cardBodyAr = "مستوحى من قباب المساجد التاريخية والزخارف الفيروزية الهادئة المريحة للنظر.",
            cardBodyEn = "Inspired by historic mosque domes with calm turquoise and subtle warm gold.",
            enabled = true,
            priority = 4L,
            seasonDateType = "manual",
            primaryHex = "#0E7478",
            secondaryHex = "#D7A94E",
            backgroundLightHex = "#F2FAF9",
            backgroundDarkHex = "#05191C",
            textPrimaryLightHex = "#0D292C",
            textPrimaryDarkHex = "#ECF8F8",
            heroStartHex = "#064044",
            heroEndHex = "#0F878B",
            cardSurfaceLightHex = "#FFFFFF",
            cardSurfaceDarkHex = "#0B262A",
            motifStyle = "mosque_arch",
            navStyle = "floating_pill",
            fontFamilyKey = "cairo",
            animationStyle = "gentle",
            cardStyle = "rounded",
            cornerRadiusDp = 22L,
            cardElevationDp = 3L
        ),
        IslamicSeasonDoc(
            id = "classic_ivory",
            seasonKey = "classic_ivory",
            nameAr = "الثيم الكلاسيكي العاجي",
            nameEn = "Classic Ivory",
            greetingAr = "نور الهجرين • وقار العاج والزخرفة الهادئة",
            greetingEn = "Timeless Ivory Parchment",
            cardTitleAr = "مظهر كلاسيكي دافئ يشبه أوراق المصاحف",
            cardTitleEn = "Warm Classic Ivory",
            cardBodyAr = "درجات عاجية دافئة مريحة للقراءة الطويلة مع خطوط زيتونية وذهبية وقورة.",
            cardBodyEn = "Warm parchment ivory paired with dignified deep olive and gold typography.",
            enabled = true,
            priority = 3L,
            seasonDateType = "manual",
            primaryHex = "#5A5238",
            secondaryHex = "#B68F3C",
            backgroundLightHex = "#FAF5E8",
            backgroundDarkHex = "#17140F",
            textPrimaryLightHex = "#241F15",
            textPrimaryDarkHex = "#F4ECDC",
            heroStartHex = "#3B3422",
            heroEndHex = "#63573A",
            mushafBgHex = "#FBF3DF",
            motifStyle = "olive_minimal",
            navStyle = "classic",
            fontFamilyKey = "amiri",
            animationStyle = "none",
            cardStyle = "bordered",
            preferredDarkMode = "light",
            cornerRadiusDp = 16L,
            cardElevationDp = 1L
        ),
        IslamicSeasonDoc(
            id = "midnight_navy",
            seasonKey = "midnight_navy",
            nameAr = "الثيم الليلي الكحلي",
            nameEn = "Midnight Navy",
            greetingAr = "نور الهجرين • سكون الليل الكحلي",
            greetingEn = "Calm Midnight Navy",
            cardTitleAr = "سكون ليلي عميق بتدرجات الكحلي والذهب",
            cardTitleEn = "Deep Midnight Navy",
            cardBodyAr = "مناسب للقيام والقراءة الليلية دون إجهاد للعين مع وضوح عالٍ للنصوص.",
            cardBodyEn = "Gentle midnight navy palette tailored for night reflection and low glare.",
            enabled = true,
            priority = 4L,
            seasonDateType = "manual",
            primaryHex = "#27497A",
            secondaryHex = "#DFB758",
            backgroundLightHex = "#F3F6FB",
            backgroundDarkHex = "#071022",
            textPrimaryLightHex = "#101B2F",
            textPrimaryDarkHex = "#EDF2FC",
            heroStartHex = "#08142B",
            heroEndHex = "#1D3B68",
            cardSurfaceLightHex = "#FFFFFF",
            cardSurfaceDarkHex = "#0E1B36",
            motifStyle = "stars_geometric",
            navStyle = "accent_bar",
            fontFamilyKey = "cairo",
            animationStyle = "crescent_glow",
            cardStyle = "elevated",
            preferredDarkMode = "dark",
            cornerRadiusDp = 22L,
            cardElevationDp = 3L
        ),
        IslamicSeasonDoc(
            id = "nature_green",
            seasonKey = "nature_green",
            nameAr = "الثيم الطبيعي الأخضر",
            nameEn = "Natural Green",
            greetingAr = "نور الهجرين • سكينة الطبيعة والخضرة",
            greetingEn = "Botanical Serenity",
            cardTitleAr = "ألوان طبيعية هادئة مريحة للنفس",
            cardTitleEn = "Natural Forest Harmony",
            cardBodyAr = "درجات الأخضر الزيتوني والعشبي الهادئ لمنح التطبيق إحساساً بالسكينة والصفاء.",
            cardBodyEn = "Earthy sage and deep forest green tones creating a peaceful atmosphere.",
            enabled = true,
            priority = 3L,
            seasonDateType = "manual",
            primaryHex = "#2E6A45",
            secondaryHex = "#C29C47",
            backgroundLightHex = "#F4F9F3",
            backgroundDarkHex = "#0A170F",
            textPrimaryLightHex = "#15281C",
            textPrimaryDarkHex = "#ECF5EE",
            heroStartHex = "#1B462B",
            heroEndHex = "#33754C",
            motifStyle = "olive_minimal",
            navStyle = "classic",
            fontFamilyKey = "cairo",
            animationStyle = "gentle",
            cardStyle = "rounded",
            cornerRadiusDp = 20L,
            cardElevationDp = 2L
        ),
        IslamicSeasonDoc(
            id = "daylight",
            seasonKey = "daylight",
            nameAr = "الوضع النهاري المشرق",
            nameEn = "Bright Daylight Mode",
            greetingAr = "أصبحنا وأصبح الملك لله",
            greetingEn = "Crisp & Clear Daylight Theme",
            cardTitleAr = "وضوح عالٍ لإضاءة النهار",
            cardTitleEn = "High-Clarity Daylight",
            cardBodyAr = "خلفيات ناصعة وتباين مرتفع مريح للقراءة في ضوء النهار والإضاءة الساطعة.",
            cardBodyEn = "Clean daylight palette with crisp contrast designed for bright environments.",
            enabled = true,
            priority = 0L,
            seasonDateType = "manual",
            primaryHex = "#0D6E52",
            secondaryHex = "#C5961C",
            backgroundLightHex = "#FFFFFF",
            backgroundDarkHex = "#0C1814",
            textPrimaryLightHex = "#10211B",
            textPrimaryDarkHex = "#F2F7F4",
            heroStartHex = "#0A5A42",
            heroEndHex = "#138562",
            motifStyle = "olive_minimal",
            navStyle = "classic",
            fontFamilyKey = "cairo",
            animationStyle = "none",
            cardStyle = "rounded",
            preferredDarkMode = "light"
        ),
        IslamicSeasonDoc(
            id = "ramadan",
            seasonKey = "ramadan",
            nameAr = "شهر رمضان المبارك",
            nameEn = "Ramadan Mubarak",
            greetingAr = "رمضان كريم • شهر القرآن والرحمة",
            greetingEn = "Ramadan Kareem • Month of Quran",
            cardTitleAr = "نفحات شهر رمضان المبارك",
            cardTitleEn = "Blessings of Ramadan",
            cardBodyAr = "﴿شَهْرُ رَمَضَانَ الَّذِي أُنزِلَ فِيهِ الْقُرْآنُ﴾ — اغتنم وقتك بختمة يومية وتدبر آيات الله وقيام الليل.",
            cardBodyEn = "Make the most of Ramadan with your daily Quran khatmah, tafsir reflection, and evening azkar.",
            enabled = true,
            priority = 90L,
            startDate = "2027-02-08",
            endDate = "2027-03-09",
            hijriMonth = 9L,
            hijriStartDay = 1L,
            hijriEndDay = 20L,
            seasonDateType = "both",
            primaryHex = "#1B3B6F",
            secondaryHex = "#E5B94C",
            backgroundLightHex = "#F4F6FB",
            backgroundDarkHex = "#081224",
            textPrimaryLightHex = "#101B2E",
            textPrimaryDarkHex = "#F1F5FF",
            heroStartHex = "#0B1D3A",
            heroEndHex = "#1E4B7A",
            motifStyle = "crescent_lanterns",
            navStyle = "floating_pill",
            fontFamilyKey = "amiri",
            animationStyle = "crescent_glow",
            cardStyle = "elevated"
        ),
        IslamicSeasonDoc(
            id = "last_ten_ramadan",
            seasonKey = "last_ten_ramadan",
            nameAr = "العشر الأواخر من رمضان",
            nameEn = "Last 10 Nights of Ramadan",
            greetingAr = "العشر الأواخر • تحرّوا ليلة القدر",
            greetingEn = "Last 10 Nights • Seek Laylat Al-Qadr",
            cardTitleAr = "الاجتهاد في العشر الأواخر",
            cardTitleEn = "Virtues of the Last Ten Nights",
            cardBodyAr = "كان النبي ﷺ إذا دخل العشر شدّ مئزره وأحيا ليله وأيقظ أهله — أكثر من الدعاء والقيام والقرآن.",
            cardBodyEn = "Dedicate these blessed nights to Qiyam, du'a, istighfar, and deep Quran reflection.",
            enabled = true,
            priority = 105L,
            startDate = "2027-02-28",
            endDate = "2027-03-09",
            hijriMonth = 9L,
            hijriStartDay = 21L,
            hijriEndDay = 30L,
            seasonDateType = "both",
            primaryHex = "#252958",
            secondaryHex = "#F2C94C",
            backgroundLightHex = "#F3F3FA",
            backgroundDarkHex = "#07091C",
            textPrimaryLightHex = "#151738",
            textPrimaryDarkHex = "#F5F2E6",
            heroStartHex = "#0C0F2E",
            heroEndHex = "#282E6E",
            motifStyle = "crescent_lanterns",
            navStyle = "floating_pill",
            fontFamilyKey = "amiri",
            animationStyle = "sparkles",
            cardStyle = "elevated"
        ),
        IslamicSeasonDoc(
            id = "laylat_al_qadr",
            seasonKey = "laylat_al_qadr",
            nameAr = "ليلة القدر المباركة",
            nameEn = "Laylat Al-Qadr",
            greetingAr = "سلامٌ هي حتى مطلع الفجر • ليلة خير من ألف شهر",
            greetingEn = "Laylat Al-Qadr • Better than a thousand months",
            cardTitleAr = "اللهم إنك عفو تحب العفو فاعفُ عنا",
            cardTitleEn = "Du'a of Laylat Al-Qadr",
            cardBodyAr = "﴿لَيْلَةُ الْقَدْرِ خَيْرٌ مِّنْ أَلْفِ شَهْرٍ﴾ — خصّ هذه الليلة بالذكر والاستغفار وتلاوة القرآن.",
            cardBodyEn = "O Allah, You are Pardoning and love to pardon, so pardon us. Devote this night to prayer and Quran.",
            enabled = true,
            priority = 120L,
            hijriMonth = 9L,
            hijriStartDay = 27L,
            hijriEndDay = 27L,
            seasonDateType = "hijri",
            primaryHex = "#1A1F4D",
            secondaryHex = "#F7D060",
            backgroundLightHex = "#F2F3FA",
            backgroundDarkHex = "#050817",
            textPrimaryLightHex = "#11163A",
            textPrimaryDarkHex = "#FAF6E8",
            heroStartHex = "#070A21",
            heroEndHex = "#1F265C",
            motifStyle = "stars_geometric",
            navStyle = "floating_pill",
            fontFamilyKey = "amiri",
            animationStyle = "sparkles",
            cardStyle = "elevated",
            preferredDarkMode = "dark"
        ),
        IslamicSeasonDoc(
            id = "eid_fitr",
            seasonKey = "eid_fitr",
            nameAr = "عيد الفطر المبارك",
            nameEn = "Eid Al-Fitr",
            greetingAr = "عيد فطر مبارك • تقبل الله طاعاتكم",
            greetingEn = "Eid Mubarak • May Allah accept",
            cardTitleAr = "تقبّل الله منا ومنكم صالح الأعمال",
            cardTitleEn = "Eid Al-Fitr Greetings",
            cardBodyAr = "كل عام وأنتم بخير وسعادة، لا تنسَ التكبير وصلاة العيد وصلة الأرحام والصدقة.",
            cardBodyEn = "Wishing you peace, joy, and continued devotion after the blessed month of Ramadan.",
            enabled = true,
            priority = 100L,
            startDate = "2027-03-10",
            endDate = "2027-03-12",
            hijriMonth = 10L,
            hijriStartDay = 1L,
            hijriEndDay = 3L,
            seasonDateType = "both",
            primaryHex = "#0E7490",
            secondaryHex = "#F0B429",
            backgroundLightHex = "#F1FAFC",
            backgroundDarkHex = "#061C24",
            textPrimaryLightHex = "#0E2933",
            textPrimaryDarkHex = "#ECF8FB",
            heroStartHex = "#083A4B",
            heroEndHex = "#12859E",
            motifStyle = "crescent_lanterns",
            navStyle = "floating_pill",
            fontFamilyKey = "cairo",
            animationStyle = "sparkles",
            cardStyle = "rounded"
        ),
        IslamicSeasonDoc(
            id = "eid_adha",
            seasonKey = "eid_adha",
            nameAr = "عيد الأضحى المبارك",
            nameEn = "Eid Al-Adha",
            greetingAr = "عيد أضحى مبارك • كل عام وأنتم بخير",
            greetingEn = "Blessed Eid Al-Adha",
            cardTitleAr = "الله أكبر الله أكبر لا إله إلا الله",
            cardTitleEn = "Takbirat of Eid Al-Adha",
            cardBodyAr = "أيام فرح وذكر وتكبير، تقبل الله أضحياتكم وطاعاتكم وأدام عليكم الخير والبركات.",
            cardBodyEn = "Days of remembrance, gratitude, and sacrifice. May Allah bless your families.",
            enabled = true,
            priority = 100L,
            startDate = "2027-05-16",
            endDate = "2027-05-19",
            hijriMonth = 12L,
            hijriStartDay = 10L,
            hijriEndDay = 13L,
            seasonDateType = "both",
            primaryHex = "#7A283B",
            secondaryHex = "#DFB14B",
            backgroundLightHex = "#FBF6F4",
            backgroundDarkHex = "#1C0B10",
            textPrimaryLightHex = "#291017",
            textPrimaryDarkHex = "#FAF0EE",
            heroStartHex = "#4B1422",
            heroEndHex = "#8A3447",
            motifStyle = "kaaba_rays",
            navStyle = "accent_bar",
            fontFamilyKey = "amiri",
            animationStyle = "sparkles",
            cardStyle = "elevated"
        ),
        IslamicSeasonDoc(
            id = "hajj",
            seasonKey = "hajj",
            nameAr = "موسم الحج المبارك",
            nameEn = "Hajj Season",
            greetingAr = "لبيك اللهم لبيك • موسم الحج العظيم",
            greetingEn = "Labbayk Allahumma Labbayk",
            cardTitleAr = "نفحات بيت الله الحرام",
            cardTitleEn = "Season of Hajj",
            cardBodyAr = "﴿وَأَذِّن فِي النَّاسِ بِالْحَجِّ﴾ — أكثر من التلبية والذكر والدعاء لإخوانك الحجاج.",
            cardBodyEn = "Join in hearts with pilgrims through abundant dhikr, du'a, and Quran recitation.",
            enabled = true,
            priority = 80L,
            startDate = "2027-05-12",
            endDate = "2027-05-17",
            hijriMonth = 12L,
            hijriStartDay = 8L,
            hijriEndDay = 13L,
            seasonDateType = "both",
            primaryHex = "#2A2A2E",
            secondaryHex = "#D4AF37",
            backgroundLightHex = "#F7F6F2",
            backgroundDarkHex = "#0D0D10",
            textPrimaryLightHex = "#1C1B18",
            textPrimaryDarkHex = "#F5F2E8",
            heroStartHex = "#141418",
            heroEndHex = "#342E22",
            motifStyle = "kaaba_rays",
            navStyle = "accent_bar",
            fontFamilyKey = "amiri",
            animationStyle = "gentle",
            cardStyle = "bordered"
        ),
        IslamicSeasonDoc(
            id = "dhul_hijjah_10",
            seasonKey = "dhul_hijjah_10",
            nameAr = "العشر من ذي الحجة",
            nameEn = "First 10 Days of Dhul Hijjah",
            greetingAr = "أيام العشر المباركات • خير أيام الدنيا",
            greetingEn = "Blessed 10 Days of Dhul Hijjah",
            cardTitleAr = "أحب الأيام إلى الله",
            cardTitleEn = "Most Beloved Days",
            cardBodyAr = "أكثر فيها من التهليل والتكبير والتحميد والصيام وقراءة القرآن والصدقة.",
            cardBodyEn = "Increase takbir, tahlil, tahmid, fasting, charity, and Quran recitation.",
            enabled = true,
            priority = 85L,
            startDate = "2027-05-07",
            endDate = "2027-05-15",
            hijriMonth = 12L,
            hijriStartDay = 1L,
            hijriEndDay = 10L,
            seasonDateType = "both",
            primaryHex = "#14532D",
            secondaryHex = "#EAB308",
            backgroundLightHex = "#F4F9F5",
            backgroundDarkHex = "#05190D",
            textPrimaryLightHex = "#0F2918",
            textPrimaryDarkHex = "#ECF7EF",
            heroStartHex = "#0B351C",
            heroEndHex = "#1D6A3B",
            motifStyle = "stars_geometric",
            navStyle = "floating_pill",
            fontFamilyKey = "cairo",
            animationStyle = "gentle",
            cardStyle = "rounded"
        ),
        IslamicSeasonDoc(
            id = "arafah",
            seasonKey = "arafah",
            nameAr = "يوم عرفة المبارك",
            nameEn = "Day of Arafah",
            greetingAr = "خير الدعاء دعاء يوم عرفة",
            greetingEn = "The Best Day of Du'a",
            cardTitleAr = "يوم المغفرة والعتق من النار",
            cardTitleEn = "Day of Arafah",
            cardBodyAr = "لا إله إلا الله وحده لا شريك له، له الملك وله الحمد وهو على كل شيء قدير.",
            cardBodyEn = "Fast, reflect, and devote yourself to heartfelt du'a and remembrance today.",
            enabled = true,
            priority = 110L,
            startDate = "2027-05-15",
            endDate = "2027-05-15",
            hijriMonth = 12L,
            hijriStartDay = 9L,
            hijriEndDay = 9L,
            seasonDateType = "both",
            primaryHex = "#9A4A1C",
            secondaryHex = "#F2C14E",
            backgroundLightHex = "#FDF7F1",
            backgroundDarkHex = "#1D1108",
            textPrimaryLightHex = "#2E170A",
            textPrimaryDarkHex = "#FCF3EA",
            heroStartHex = "#5A280D",
            heroEndHex = "#B05A24",
            motifStyle = "kaaba_rays",
            navStyle = "accent_bar",
            fontFamilyKey = "amiri",
            animationStyle = "crescent_glow",
            cardStyle = "elevated"
        ),
        IslamicSeasonDoc(
            id = "muharram",
            seasonKey = "muharram",
            nameAr = "شهر محرم الحرام",
            nameEn = "Muharram & Hijri New Year",
            greetingAr = "عام هجري مبارك • اللهم أهله علينا بالأمن والإيمان",
            greetingEn = "Blessed Muharram & Hijri New Year",
            cardTitleAr = "شهر الله المحرم وعاشوراء",
            cardTitleEn = "Sacred Month of Muharram",
            cardBodyAr = "أفضل الصيام بعد رمضان شهر الله المحرم — اغتنم فضل صيام عاشوراء وتاسوعاء والدعاء.",
            cardBodyEn = "Begin the new Hijri year with renewed repentance, charity, and recommended fasting.",
            enabled = true,
            priority = 75L,
            hijriMonth = 1L,
            hijriStartDay = 1L,
            hijriEndDay = 10L,
            seasonDateType = "hijri",
            primaryHex = "#165B57",
            secondaryHex = "#D8B354",
            backgroundLightHex = "#F3F9F8",
            backgroundDarkHex = "#071B1A",
            textPrimaryLightHex = "#102826",
            textPrimaryDarkHex = "#EAF6F5",
            heroStartHex = "#0B3634",
            heroEndHex = "#1D6F6A",
            motifStyle = "stars_geometric",
            navStyle = "classic",
            fontFamilyKey = "amiri",
            animationStyle = "gentle",
            cardStyle = "rounded"
        ),
        IslamicSeasonDoc(
            id = "mawlid",
            seasonKey = "mawlid",
            nameAr = "المولد النبوي الشريف",
            nameEn = "Mawlid Al-Nabi",
            greetingAr = "اللهم صلّ وسلّم على نبينا محمد ﷺ",
            greetingEn = "Peace and blessings upon Prophet Muhammad ﷺ",
            cardTitleAr = "السيرة النبوية والصلاة على النبي ﷺ",
            cardTitleEn = "Seerah & Salawat",
            cardBodyAr = "﴿إِنَّ اللَّهَ وَمَلَائِكَتَهُ يُصَلُّونَ عَلَى النَّبِيِّ﴾ — أكثر من الصلاة على النبي ﷺ وتأمل سيرته العطرة.",
            cardBodyEn = "Increase your salawat upon the Prophet ﷺ and reflect upon his timeless mercy and teachings.",
            enabled = false, // Disabled by default; admin must explicitly enable to activate
            priority = 75L,
            startDate = "2027-08-14",
            endDate = "2027-08-15",
            hijriMonth = 3L,
            hijriStartDay = 12L,
            hijriEndDay = 12L,
            seasonDateType = "both",
            primaryHex = "#3E6B4F",
            secondaryHex = "#D8B45E",
            backgroundLightHex = "#F6F8F3",
            backgroundDarkHex = "#0B1912",
            textPrimaryLightHex = "#16261C",
            textPrimaryDarkHex = "#EFF5F0",
            heroStartHex = "#244331",
            heroEndHex = "#487B5B",
            motifStyle = "mosque_arch",
            navStyle = "classic",
            fontFamilyKey = "amiri",
            animationStyle = "gentle",
            cardStyle = "rounded"
        ),
        IslamicSeasonDoc(
            id = "friday",
            seasonKey = "friday",
            nameAr = "يوم الجمعة المبارك",
            nameEn = "Blessed Friday",
            greetingAr = "جمعة مباركة • أكثر من الصلاة على النبي ﷺ",
            greetingEn = "Jumu'ah Mubarak • Send Salawat",
            cardTitleAr = "سُنن يوم الجمعة المبارك",
            cardTitleEn = "Friday Sunnahs",
            cardBodyAr = "لا تنسَ قراءة سورة الكهف، والإكثار من الصلاة على النبي ﷺ، وتحري ساعة الاستجابة.",
            cardBodyEn = "Read Surah Al-Kahf, send abundant salawat, and make du'a before Maghrib.",
            enabled = true,
            priority = 40L,
            seasonDateType = "friday",
            isWeeklyFriday = true,
            primaryHex = "#0F5E57",
            secondaryHex = "#D4B15B",
            backgroundLightHex = "#F3FAF8",
            backgroundDarkHex = "#061A18",
            textPrimaryLightHex = "#102825",
            textPrimaryDarkHex = "#EBF7F5",
            heroStartHex = "#083B37",
            heroEndHex = "#14726A",
            motifStyle = "olive_minimal",
            navStyle = "accent_bar",
            fontFamilyKey = "cairo",
            animationStyle = "gentle",
            cardStyle = "rounded"
        ),
        IslamicSeasonDoc(
            id = "spring",
            seasonKey = "spring",
            nameAr = "ثيم الربيع المزهر",
            nameEn = "Spring Serenity",
            greetingAr = "أجواء الربيع • سبحان من أحيا الأرض بعد موتها",
            greetingEn = "Spring Season • Reflect upon Allah's creation",
            cardTitleAr = "التأمل في بديع خلق الله",
            cardTitleEn = "Signs in Nature",
            cardBodyAr = "جدّد يومك بالأذكار والتسبيح وتلاوة وردك القرآني مع نسمات الربيع.",
            cardBodyEn = "Refresh your daily remembrance and Quran wird with tranquil spring colors.",
            enabled = true,
            priority = 20L,
            seasonDateType = "season",
            primaryHex = "#2E6F40",
            secondaryHex = "#D4A843",
            backgroundLightHex = "#F5FAF4",
            backgroundDarkHex = "#0A1B10",
            textPrimaryLightHex = "#13291A",
            textPrimaryDarkHex = "#EEF7EF",
            heroStartHex = "#194326",
            heroEndHex = "#37804C",
            motifStyle = "olive_minimal",
            navStyle = "floating_pill",
            fontFamilyKey = "cairo",
            animationStyle = "gentle",
            cardStyle = "rounded"
        ),
        IslamicSeasonDoc(
            id = "summer",
            seasonKey = "summer",
            nameAr = "ثيم الصيف المشرق",
            nameEn = "Summer Radiance",
            greetingAr = "إشراقة الصيف • اغتنم الأوقات المباركة بالذكر",
            greetingEn = "Summer Season • Bright & Refreshing",
            cardTitleAr = "الذكر وتنظيم الأوقات",
            cardTitleEn = "Light & Tranquility",
            cardBodyAr = "حافظ على صلاة الفجر والأذكار والورد اليومي أينما كنت في سفرك وإقامتك.",
            cardBodyEn = "Stay consistent with daily prayers, azkar, and Quran reading wherever you travel.",
            enabled = true,
            priority = 20L,
            seasonDateType = "season",
            primaryHex = "#0D7377",
            secondaryHex = "#E5A93B",
            backgroundLightHex = "#F4FBFB",
            backgroundDarkHex = "#071B1E",
            textPrimaryLightHex = "#10282B",
            textPrimaryDarkHex = "#ECF8F9",
            heroStartHex = "#074246",
            heroEndHex = "#14878C",
            motifStyle = "stars_geometric",
            navStyle = "classic",
            fontFamilyKey = "cairo",
            animationStyle = "gentle",
            cardStyle = "rounded"
        ),
        IslamicSeasonDoc(
            id = "autumn",
            seasonKey = "autumn",
            nameAr = "ثيم الخريف الهادئ",
            nameEn = "Autumn Warmth",
            greetingAr = "سكينة الخريف • طمأنينة القلب بذكر الله",
            greetingEn = "Autumn Season • Warm & Contemplative",
            cardTitleAr = "وقفة محاسبة وتدبر",
            cardTitleEn = "Seasonal Reflection",
            cardBodyAr = "درجات دافئة ومريحة للعين تعينك على طول القراءة والتدبر والتفكر.",
            cardBodyEn = "Warm bronze and antique gold tones crafted for comfortable reading and study.",
            enabled = true,
            priority = 20L,
            seasonDateType = "season",
            primaryHex = "#8C4A27",
            secondaryHex = "#D9A441",
            backgroundLightHex = "#FCF7F2",
            backgroundDarkHex = "#1B100A",
            textPrimaryLightHex = "#2A180E",
            textPrimaryDarkHex = "#FAF1EA",
            heroStartHex = "#512814",
            heroEndHex = "#9B5630",
            motifStyle = "olive_minimal",
            navStyle = "classic",
            fontFamilyKey = "amiri",
            animationStyle = "gentle",
            cardStyle = "bordered"
        ),
        IslamicSeasonDoc(
            id = "winter",
            seasonKey = "winter",
            nameAr = "ثيم الشتاء الساكن",
            nameEn = "Winter Calm",
            greetingAr = "هدوء الشتاء • غنيمة المؤمن الصيام والقيام",
            greetingEn = "Winter Season • Short Days, Long Blessed Nights",
            cardTitleAr = "الشتاء ربيع المؤمن",
            cardTitleEn = "Winter Blessings",
            cardBodyAr = "قَصُرَ نهاره فصامه، وطال ليله فقامه — استثمر بركة أوقات الشتاء في الطاعة والقرآن.",
            cardBodyEn = "Embrace peaceful winter nights with longer Qiyam and calm Quran recitation.",
            enabled = true,
            priority = 20L,
            seasonDateType = "season",
            primaryHex = "#1E3F66",
            secondaryHex = "#C8B273",
            backgroundLightHex = "#F3F6FA",
            backgroundDarkHex = "#08121E",
            textPrimaryLightHex = "#122133",
            textPrimaryDarkHex = "#EDF2F8",
            heroStartHex = "#0F233B",
            heroEndHex = "#264F7F",
            motifStyle = "crescent_lanterns",
            navStyle = "classic",
            fontFamilyKey = "cairo",
            animationStyle = "crescent_glow",
            cardStyle = "rounded"
        ),
        IslamicSeasonDoc(
            id = "night_serenity",
            seasonKey = "night_serenity",
            nameAr = "الوضع الليلي الروحاني",
            nameEn = "Night Serenity Mode",
            greetingAr = "قيام الليل والوتر • مناجاة السحر",
            greetingEn = "Deep Night Comfort • Tahajjud & Dhikr",
            cardTitleAr = "راحة البصر في القراءة الليلية",
            cardTitleEn = "Low-Glare Night Mode",
            cardBodyAr = "ألوان ليلية عميقة تقلل إجهاد العين أثناء القراءة والذكر قبل النوم أو في قيام الليل.",
            cardBodyEn = "Velvet dark palette engineered for restful evening Quran and Azkar sessions.",
            enabled = true,
            priority = 0L,
            seasonDateType = "manual",
            primaryHex = "#184E43",
            secondaryHex = "#E5C158",
            backgroundLightHex = "#EEF3F1",
            backgroundDarkHex = "#050E0C",
            textPrimaryLightHex = "#12221E",
            textPrimaryDarkHex = "#F3EFE0",
            heroStartHex = "#071815",
            heroEndHex = "#16443B",
            motifStyle = "crescent_lanterns",
            navStyle = "floating_pill",
            fontFamilyKey = "amiri",
            animationStyle = "crescent_glow",
            cardStyle = "bordered",
            preferredDarkMode = "dark"
        ),
        IslamicSeasonDoc(
            id = "calm_reading",
            seasonKey = "calm_reading",
            nameAr = "ثيم هادئ للقراءة والتدبر",
            nameEn = "Calm Reading Theme",
            greetingAr = "﴿أَفَلَا يَتَدَبَّرُونَ الْقُرْآنَ﴾",
            greetingEn = "Distraction-Free Calm Reading",
            cardTitleAr = "الورق العاجي الهادئ",
            cardTitleEn = "Eye-Comfort Parchment",
            cardBodyAr = "خلفيات كريمية ناعمة وتباين مدروس لقراءة طويلة مريحة في المصحف والموسوعة والأذكار.",
            cardBodyEn = "Gentle ivory paper tones and balanced contrast tailored for extended focus.",
            enabled = true,
            priority = 0L,
            seasonDateType = "manual",
            primaryHex = "#4A6656",
            secondaryHex = "#C29B47",
            backgroundLightHex = "#FBF7EE",
            backgroundDarkHex = "#141813",
            textPrimaryLightHex = "#1F2620",
            textPrimaryDarkHex = "#EFECE2",
            heroStartHex = "#2E4036",
            heroEndHex = "#4E6A5A",
            motifStyle = "olive_minimal",
            navStyle = "classic",
            fontFamilyKey = "scheherazade",
            animationStyle = "none",
            cardStyle = "bordered",
            preferredDarkMode = "light"
        )
    )

    val allPresets: List<IslamicSeasonDoc> = listOf(defaultSeason) + builtInSeasons

    val builtInKeys: Set<String> = allPresets.map { it.seasonKey }.toSet()
}

object IslamicSeasonResolver {

    fun todayIsoDate(now: Date = Date(), timeZoneId: String? = null): String =
        SimpleDateFormat("yyyy-MM-dd", Locale.US).apply {
            if (!timeZoneId.isNullOrBlank()) timeZone = LocalTimeEngine.resolveTimeZone(timeZoneId)
        }.format(now)

    fun nowTimeHHmm(now: Date = Date(), timeZoneId: String? = null): String =
        SimpleDateFormat("HH:mm", Locale.US).apply {
            if (!timeZoneId.isNullOrBlank()) timeZone = LocalTimeEngine.resolveTimeZone(timeZoneId)
        }.format(now)

    fun dayOfWeek(now: Date = Date(), timeZoneId: String? = null): Int =
        Calendar.getInstance(LocalTimeEngine.resolveTimeZone(timeZoneId)).apply { time = now }
            .get(Calendar.DAY_OF_WEEK)

    fun hijriForIsoDate(todayIso: String, hijriDayOffset: Int = 0): Pair<Int, Int> {
        val cal = runCatching {
            val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
            Calendar.getInstance().apply {
                time = fmt.parse(todayIso) ?: Date()
            }
        }.getOrElse { Calendar.getInstance() }
        val h = LocalTimeEngine.computeHijri(cal, hijriDayOffset)
        return h.month to h.day
    }

    fun isValidHexColor(hex: String): Boolean =
        Regex("^#[0-9A-Fa-f]{6}$").matches(hex.trim())

    fun isValidIsoDateOrEmpty(date: String): Boolean =
        date.isEmpty() || Regex("^[0-9]{4}-[0-9]{2}-[0-9]{2}$").matches(date.trim())

    fun isValidTimeOrEmpty(time: String): Boolean =
        time.isEmpty() || Regex("^([01][0-9]|2[0-3]):[0-5][0-9]$").matches(time.trim())

    fun isValidHttpsUrlOrEmpty(url: String): Boolean {
        val clean = url.trim()
        if (clean.isEmpty()) return true
        if (clean.length > 500 || clean.any { it.isWhitespace() }) return false
        return clean.startsWith("https://", ignoreCase = true) && clean.length > 10
    }

    fun calculateRelativeLuminance(hex: String): Double {
        val clean = hex.trim().removePrefix("#")
        if (clean.length != 6) return 0.5
        val r = (clean.substring(0, 2).toIntOrNull(16) ?: 0) / 255.0
        val g = (clean.substring(2, 4).toIntOrNull(16) ?: 0) / 255.0
        val b = (clean.substring(4, 6).toIntOrNull(16) ?: 0) / 255.0
        fun lin(c: Double) = if (c <= 0.03928) c / 12.92 else ((c + 0.055) / 1.055).pow(2.4)
        return 0.2126 * lin(r) + 0.7152 * lin(g) + 0.0722 * lin(b)
    }

    fun contrastRatio(hexA: String, hexB: String): Double {
        val l1 = calculateRelativeLuminance(hexA)
        val l2 = calculateRelativeLuminance(hexB)
        return (max(l1, l2) + 0.05) / (min(l1, l2) + 0.05)
    }

    fun isContrastReadable(fgHex: String, bgHex: String, minRatio: Double = 4.5): Boolean =
        contrastRatio(fgHex, bgHex) >= minRatio

    fun validateThemeReadability(season: IslamicSeasonDoc): ThemeContrastReport {
        val warningsAr = mutableListOf<String>()
        val warningsEn = mutableListOf<String>()

        val lightContrast = contrastRatio(season.textPrimaryLightHex, season.backgroundLightHex)
        val darkContrast = contrastRatio(season.textPrimaryDarkHex, season.backgroundDarkHex)
        val heroContrast = contrastRatio("#FFFFFF", season.heroEndHex)

        if (!isValidHexColor(season.primaryHex) || !isValidHexColor(season.secondaryHex) ||
            !isValidHexColor(season.backgroundLightHex) || !isValidHexColor(season.backgroundDarkHex) ||
            !isValidHexColor(season.textPrimaryLightHex) || !isValidHexColor(season.textPrimaryDarkHex)
        ) {
            warningsAr += "صيغة بعض الألوان غير صحيحة (يجب أن تكون #RRGGBB)"
            warningsEn += "One or more hex colors are invalid (must be #RRGGBB)"
        }
        if (lightContrast < 4.5) {
            warningsAr += "تباين النص في الوضع الفاتح منخفض (${String.format(Locale.US, "%.1f", lightContrast)}:1)؛ يُنصح بألا يقل عن 4.5:1"
            warningsEn += "Light mode text contrast is low (${String.format(Locale.US, "%.1f", lightContrast)}:1); recommended >= 4.5:1"
        }
        if (darkContrast < 4.5) {
            warningsAr += "تباين النص في الوضع الداكن منخفض (${String.format(Locale.US, "%.1f", darkContrast)}:1)"
            warningsEn += "Dark mode text contrast is low (${String.format(Locale.US, "%.1f", darkContrast)}:1)"
        }
        if (heroContrast < 3.0) {
            warningsAr += "خلفية الشريط العلوي فاتحة جداً مقابل النص الأبيض"
            warningsEn += "Hero gradient color is too bright for white text"
        }
        if (!isValidHttpsUrlOrEmpty(season.bannerImageUrl)) {
            warningsAr += "رابط صورة الخلفية يجب أن يبدأ بـ https:// بدون مسافات"
            warningsEn += "Background image URL must start with https:// with no spaces"
        }
        if (!isValidHttpsUrlOrEmpty(season.logoUrl)) {
            warningsAr += "رابط الشعار يجب أن يبدأ بـ https:// بدون مسافات"
            warningsEn += "Logo URL must start with https:// with no spaces"
        }
        if (!isValidIsoDateOrEmpty(season.startDate) || !isValidIsoDateOrEmpty(season.endDate)) {
            warningsAr += "صيغة التاريخ يجب أن تكون YYYY-MM-DD"
            warningsEn += "Date format must be YYYY-MM-DD"
        }
        if (!isValidTimeOrEmpty(season.startTime) || !isValidTimeOrEmpty(season.endTime)) {
            warningsAr += "صيغة الوقت يجب أن تكون HH:mm (نظام 24 ساعة)"
            warningsEn += "Time format must be HH:mm (24-hour)"
        }

        return ThemeContrastReport(
            lightTextContrast = lightContrast,
            darkTextContrast = darkContrast,
            heroTitleContrast = heroContrast,
            isValid = warningsEn.isEmpty(),
            warningsAr = warningsAr,
            warningsEn = warningsEn
        )
    }

    fun detectScheduleConflicts(target: IslamicSeasonDoc, allSeasons: List<IslamicSeasonDoc>): List<IslamicSeasonDoc> {
        if (!target.enabled) return emptyList()
        return allSeasons.filter { other ->
            if (other.seasonKey == target.seasonKey || !other.enabled || other.seasonKey == IslamicSeasonPresets.KEY_DEFAULT) {
                return@filter false
            }
            val gregorianOverlap = target.startDate.length == 10 && target.endDate.length == 10 &&
                other.startDate.length == 10 && other.endDate.length == 10 &&
                target.startDate <= other.endDate && target.endDate >= other.startDate

            val hijriOverlap = target.hijriMonth in 1L..12L && other.hijriMonth == target.hijriMonth &&
                target.hijriStartDay in 1L..30L && target.hijriEndDay in 1L..30L &&
                other.hijriStartDay in 1L..30L && other.hijriEndDay in 1L..30L &&
                target.hijriStartDay <= other.hijriEndDay && target.hijriEndDay >= other.hijriStartDay

            gregorianOverlap || hijriOverlap
        }
    }

    fun sanitizeSeasonForUi(season: IslamicSeasonDoc): IslamicSeasonDoc {
        val def = IslamicSeasonPresets.defaultSeason
        return season.copy(
            primaryHex = if (isValidHexColor(season.primaryHex)) season.primaryHex.trim() else def.primaryHex,
            secondaryHex = if (isValidHexColor(season.secondaryHex)) season.secondaryHex.trim() else def.secondaryHex,
            backgroundLightHex = if (isValidHexColor(season.backgroundLightHex)) season.backgroundLightHex.trim() else def.backgroundLightHex,
            backgroundDarkHex = if (isValidHexColor(season.backgroundDarkHex)) season.backgroundDarkHex.trim() else def.backgroundDarkHex,
            textPrimaryLightHex = if (isValidHexColor(season.textPrimaryLightHex)) season.textPrimaryLightHex.trim() else def.textPrimaryLightHex,
            textPrimaryDarkHex = if (isValidHexColor(season.textPrimaryDarkHex)) season.textPrimaryDarkHex.trim() else def.textPrimaryDarkHex,
            heroStartHex = if (isValidHexColor(season.heroStartHex)) season.heroStartHex.trim() else def.heroStartHex,
            heroEndHex = if (isValidHexColor(season.heroEndHex)) season.heroEndHex.trim() else def.heroEndHex,
            fontScale = season.fontScale.coerceIn(0.85, 1.30),
            bannerImageUrl = if (isValidHttpsUrlOrEmpty(season.bannerImageUrl)) season.bannerImageUrl.trim() else "",
            logoUrl = if (isValidHttpsUrlOrEmpty(season.logoUrl)) season.logoUrl.trim() else "",
            cardSurfaceLightHex = if (isValidHexColor(season.cardSurfaceLightHex)) season.cardSurfaceLightHex.trim() else "",
            cardSurfaceDarkHex = if (isValidHexColor(season.cardSurfaceDarkHex)) season.cardSurfaceDarkHex.trim() else "",
            fontWeightKey = if (season.fontWeightKey in IslamicSeasonPresets.VALID_FONT_WEIGHTS) season.fontWeightKey else "normal",
            cornerRadiusDp = season.cornerRadiusDp.coerceIn(8L, 32L),
            cardElevationDp = season.cardElevationDp.coerceIn(0L, 12L),
            cardOpacity = season.cardOpacity.coerceIn(0.75, 1.0),
            mushafBgHex = if (isValidHexColor(season.mushafBgHex)) season.mushafBgHex.trim() else "",
            prayerCardAccentHex = if (isValidHexColor(season.prayerCardAccentHex)) season.prayerCardAccentHex.trim() else ""
        )
    }

    fun mergeWithPresets(remoteSeasons: List<IslamicSeasonDoc>): List<IslamicSeasonDoc> {
        val merged = linkedMapOf<String, IslamicSeasonDoc>()
        IslamicSeasonPresets.builtInSeasons.forEach { merged[it.seasonKey] = it }
        remoteSeasons.forEach { remote ->
            if (remote.seasonKey.isNotBlank()) {
                val base = merged[remote.seasonKey] ?: IslamicSeasonPresets.defaultSeason
                merged[remote.seasonKey] = remote.copy(
                    textPrimaryLightHex = remote.textPrimaryLightHex.ifBlank { base.textPrimaryLightHex },
                    textPrimaryDarkHex = remote.textPrimaryDarkHex.ifBlank { base.textPrimaryDarkHex },
                    fontScale = if (remote.fontScale in 0.85..1.35) remote.fontScale else base.fontScale,
                    iconStyle = remote.iconStyle.ifBlank { base.iconStyle },
                    animationStyle = remote.animationStyle.ifBlank { base.animationStyle },
                    cardStyle = remote.cardStyle.ifBlank { base.cardStyle },
                    preferredDarkMode = remote.preferredDarkMode.ifBlank { base.preferredDarkMode },
                    fontWeightKey = remote.fontWeightKey.ifBlank { base.fontWeightKey },
                    cornerRadiusDp = if (remote.cornerRadiusDp in 8L..32L) remote.cornerRadiusDp else base.cornerRadiusDp,
                    cardElevationDp = if (remote.cardElevationDp in 0L..12L) remote.cardElevationDp else base.cardElevationDp,
                    cardOpacity = if (remote.cardOpacity in 0.75..1.0) remote.cardOpacity else base.cardOpacity
                )
            }
        }
        return merged.values.sortedByDescending { it.priority }
    }

    /**
     * Policy-aware theme resolution honoring the exact requested priority order:
     * 1. Forced Admin Theme (`policy.forceAdminTheme`)
     * 2. Admin Manual Override (`seasonMode == "manual"`)
     * 3. User's Own Selection (ONLY when `policy.allowUserThemeSelection == true`)
     * 4. Auto Seasonal Islamic Occasion (when `policy.autoSeasonalEnabled == true`)
     * 5. Audience Default (Guest default vs. Registered default, falling back to `default`)
     */
    fun resolveWithPolicy(
        policy: IslamicThemePolicy,
        isGuest: Boolean,
        remoteSeasons: List<IslamicSeasonDoc>,
        seasonMode: String,
        manualSeasonKey: String,
        timeZoneId: String? = null,
        todayIso: String = todayIsoDate(timeZoneId = timeZoneId),
        dayOfWeek: Int = dayOfWeek(timeZoneId = timeZoneId),
        nowTimeHHmm: String = nowTimeHHmm(timeZoneId = timeZoneId),
        hijriDayOffset: Int = policy.globalHijriOffsetDays,
        hijriMonthOverride: Int? = null,
        hijriDayOverride: Int? = null,
        userAppearanceMode: String = UserAppearanceMode.AUTO_SEASONAL,
        userManualSeasonKey: String = "",
        userThemePolarity: String = UserAppearanceMode.POLARITY_FOLLOW
    ): ResolvedSeasonTheme {
        val all = mergeWithPresets(remoteSeasons)
        val appearance = UserAppearanceMode.normalize(userAppearanceMode)
        val polarity = UserAppearanceMode.normalizePolarity(userThemePolarity)

        fun findByKey(key: String): IslamicSeasonDoc? =
            if (key == IslamicSeasonPresets.KEY_DEFAULT) IslamicSeasonPresets.defaultSeason
            else all.firstOrNull { it.seasonKey == key }

        fun effectiveMode(season: IslamicSeasonDoc): String = when (appearance) {
            UserAppearanceMode.LIGHT -> "light"
            UserAppearanceMode.DARK -> "dark"
            UserAppearanceMode.SYSTEM -> "system"
            else -> when (polarity) {
                UserAppearanceMode.POLARITY_LIGHT -> "light"
                UserAppearanceMode.POLARITY_DARK -> "dark"
                UserAppearanceMode.POLARITY_SYSTEM -> "system"
                else -> when (season.preferredDarkMode) {
                    "dark" -> "dark"
                    "light" -> "light"
                    else -> "system"
                }
            }
        }

        // Priority 1: Admin forced override
        if (policy.forceAdminTheme && policy.forcedThemeKey.isNotBlank()) {
            val forced = findByKey(policy.forcedThemeKey)
            if (forced != null) {
                val safe = sanitizeSeasonForUi(forced)
                return ResolvedSeasonTheme(
                    season = safe,
                    reason = SeasonActivationReason.ADMIN_FORCED,
                    isBuiltIn = safe.seasonKey in IslamicSeasonPresets.builtInKeys,
                    effectiveThemeMode = effectiveMode(safe)
                )
            }
        }

        // Priority 2: Admin manual publish mode
        if (seasonMode == "manual" && manualSeasonKey.isNotBlank()) {
            val manual = findByKey(manualSeasonKey)
            if (manual != null) {
                val safe = sanitizeSeasonForUi(manual)
                return ResolvedSeasonTheme(
                    season = safe,
                    reason = SeasonActivationReason.MANUAL_OVERRIDE,
                    isBuiltIn = safe.seasonKey in IslamicSeasonPresets.builtInKeys,
                    effectiveThemeMode = effectiveMode(safe)
                )
            }
        }

        // Priority 3: User selection (only when permitted by admin policy)
        val effectiveUserAppearance = if (policy.allowUserThemeSelection) appearance else UserAppearanceMode.AUTO_SEASONAL
        val effectiveUserKey = if (policy.allowUserThemeSelection) userManualSeasonKey else ""

        // Priority 4: Auto seasonal Islamic occasions (only when enabled in policy)
        val effectiveSeasonMode = if (policy.autoSeasonalEnabled) seasonMode else "default"
        val resolved = resolve(
            remoteSeasons = remoteSeasons,
            seasonMode = effectiveSeasonMode,
            manualSeasonKey = manualSeasonKey,
            timeZoneId = timeZoneId,
            todayIso = todayIso,
            dayOfWeek = dayOfWeek,
            nowTimeHHmm = nowTimeHHmm,
            hijriDayOffset = hijriDayOffset.coerceIn(-2, 2),
            hijriMonthOverride = hijriMonthOverride,
            hijriDayOverride = hijriDayOverride,
            userAppearanceMode = effectiveUserAppearance,
            userManualSeasonKey = effectiveUserKey,
            userThemePolarity = userThemePolarity
        )

        // Priority 5: Audience-specific default (guest vs registered) when falling back to default
        if (resolved.reason == SeasonActivationReason.DEFAULT_FALLBACK &&
            !(policy.allowUserThemeSelection && effectiveUserAppearance in setOf(UserAppearanceMode.LIGHT, UserAppearanceMode.DARK, UserAppearanceMode.SYSTEM) && effectiveUserKey.isNotBlank())
        ) {
            val defaultKey = if (isGuest) policy.defaultGuestThemeKey else policy.defaultRegisteredThemeKey
            val audienceTheme = findByKey(defaultKey)
            if (audienceTheme != null && audienceTheme.seasonKey != IslamicSeasonPresets.KEY_DEFAULT) {
                val safe = sanitizeSeasonForUi(audienceTheme)
                return ResolvedSeasonTheme(
                    season = safe,
                    reason = SeasonActivationReason.DEFAULT_FALLBACK,
                    isBuiltIn = safe.seasonKey in IslamicSeasonPresets.builtInKeys,
                    effectiveThemeMode = effectiveMode(safe)
                )
            }
        }

        return resolved
    }

    /**
     * Resolves a dedicated calm reading theme for the Mushaf reader when configured by Admin.
     */
    fun resolveMushafTheme(
        policy: IslamicThemePolicy,
        appTheme: IslamicSeasonDoc,
        remoteSeasons: List<IslamicSeasonDoc>
    ): IslamicSeasonDoc {
        if (!policy.separateMushafThemeEnabled || policy.mushafThemeKey.isBlank()) {
            return sanitizeSeasonForUi(appTheme)
        }
        val all = mergeWithPresets(remoteSeasons)
        val mushaf = if (policy.mushafThemeKey == IslamicSeasonPresets.KEY_DEFAULT) {
            IslamicSeasonPresets.defaultSeason
        } else {
            all.firstOrNull { it.seasonKey == policy.mushafThemeKey }
        }
        return sanitizeSeasonForUi(mushaf ?: appTheme)
    }

    fun resolve(
        remoteSeasons: List<IslamicSeasonDoc>,
        seasonMode: String,
        manualSeasonKey: String,
        timeZoneId: String? = null,
        todayIso: String = todayIsoDate(timeZoneId = timeZoneId),
        dayOfWeek: Int = dayOfWeek(timeZoneId = timeZoneId),
        nowTimeHHmm: String = nowTimeHHmm(timeZoneId = timeZoneId),
        hijriDayOffset: Int = 0,
        hijriMonthOverride: Int? = null,
        hijriDayOverride: Int? = null,
        userAppearanceMode: String = UserAppearanceMode.AUTO_SEASONAL,
        userManualSeasonKey: String = "",
        userThemePolarity: String = UserAppearanceMode.POLARITY_FOLLOW
    ): ResolvedSeasonTheme {
        val all = mergeWithPresets(remoteSeasons)
        val appearance = UserAppearanceMode.normalize(userAppearanceMode)
        val polarity = UserAppearanceMode.normalizePolarity(userThemePolarity)

        fun findSeasonByKey(key: String): IslamicSeasonDoc? =
            if (key == IslamicSeasonPresets.KEY_DEFAULT) IslamicSeasonPresets.defaultSeason
            else all.firstOrNull { it.seasonKey == key }

        fun effectiveModeForSeason(season: IslamicSeasonDoc): String = when (appearance) {
            UserAppearanceMode.LIGHT -> "light"
            UserAppearanceMode.DARK -> "dark"
            UserAppearanceMode.SYSTEM -> "system"
            UserAppearanceMode.MANUAL_THEME, UserAppearanceMode.AUTO_SEASONAL -> when (polarity) {
                UserAppearanceMode.POLARITY_LIGHT -> "light"
                UserAppearanceMode.POLARITY_DARK -> "dark"
                UserAppearanceMode.POLARITY_SYSTEM -> "system"
                else -> when (season.preferredDarkMode) {
                    "dark" -> "dark"
                    "light" -> "light"
                    else -> "system"
                }
            }
            else -> "system"
        }

        // Strict user respect: if user manually pinned a specific theme, never let auto scheduler overwrite it.
        if (appearance == UserAppearanceMode.MANUAL_THEME && userManualSeasonKey.isNotBlank()) {
            val userSeason = findSeasonByKey(userManualSeasonKey)
            if (userSeason != null) {
                val safe = sanitizeSeasonForUi(userSeason)
                return ResolvedSeasonTheme(
                    season = safe,
                    reason = SeasonActivationReason.USER_MANUAL_OVERRIDE,
                    isBuiltIn = safe.seasonKey in IslamicSeasonPresets.builtInKeys,
                    effectiveThemeMode = effectiveModeForSeason(safe)
                )
            }
        }

        // Explicit Light / Dark / System choices keep the user's pinned theme if one was selected, else default.
        if (appearance == UserAppearanceMode.LIGHT ||
            appearance == UserAppearanceMode.DARK ||
            appearance == UserAppearanceMode.SYSTEM
        ) {
            val pinned = if (userManualSeasonKey.isNotBlank()) findSeasonByKey(userManualSeasonKey) else null
            val chosen = sanitizeSeasonForUi(pinned ?: IslamicSeasonPresets.defaultSeason)
            return ResolvedSeasonTheme(
                season = chosen,
                reason = if (pinned != null) SeasonActivationReason.USER_MANUAL_OVERRIDE else SeasonActivationReason.DEFAULT_FALLBACK,
                isBuiltIn = chosen.seasonKey in IslamicSeasonPresets.builtInKeys,
                effectiveThemeMode = appearance
            )
        }

        if (seasonMode == "default") {
            val def = sanitizeSeasonForUi(IslamicSeasonPresets.defaultSeason)
            return ResolvedSeasonTheme(
                season = def,
                reason = SeasonActivationReason.DEFAULT_FALLBACK,
                isBuiltIn = true,
                effectiveThemeMode = effectiveModeForSeason(def)
            )
        }

        if (seasonMode == "manual" && manualSeasonKey.isNotBlank()) {
            val manual = findSeasonByKey(manualSeasonKey)
            if (manual != null) {
                val safe = sanitizeSeasonForUi(manual)
                return ResolvedSeasonTheme(
                    season = safe,
                    reason = SeasonActivationReason.MANUAL_OVERRIDE,
                    isBuiltIn = safe.seasonKey in IslamicSeasonPresets.builtInKeys,
                    effectiveThemeMode = effectiveModeForSeason(safe)
                )
            }
        }

        val (resolvedHijriMonth, resolvedHijriDay) = if (hijriMonthOverride != null && hijriDayOverride != null) {
            hijriMonthOverride to hijriDayOverride
        } else {
            hijriForIsoDate(todayIso, hijriDayOffset)
        }

        val cleanTime = if (isValidTimeOrEmpty(nowTimeHHmm) && nowTimeHHmm.isNotBlank()) nowTimeHHmm.trim() else "12:00"
        val todayYear = todayIso.take(4).toIntOrNull() ?: 2026

        // Auto schedule resolution with priority & specificity tie-breakers
        data class Candidate(
            val season: IslamicSeasonDoc,
            val reason: SeasonActivationReason,
            val specificityScore: Int,
            val spanDays: Int
        )

        val matches = all.mapNotNull { s ->
            if (!s.enabled || s.seasonKey == IslamicSeasonPresets.KEY_DEFAULT) return@mapNotNull null

            val hasGregorianRange = s.startDate.length == 10 && s.endDate.length == 10
            val startYear = s.startDate.take(4).toIntOrNull()
            val endYear = s.endDate.take(4).toIntOrNull()
            val gregorianYearApplies = hasGregorianRange && startYear != null && endYear != null &&
                todayYear in startYear..endYear
            val gregorianDateMatched = hasGregorianRange && todayIso >= s.startDate && todayIso <= s.endDate

            val hasHijriRange = s.hijriMonth in 1L..12L && s.hijriStartDay in 1L..30L && s.hijriEndDay in 1L..30L
            val hijriDateMatched = hasHijriRange &&
                resolvedHijriMonth.toLong() == s.hijriMonth &&
                resolvedHijriDay.toLong() in s.hijriStartDay..s.hijriEndDay

            val dateMatched = when (s.seasonDateType) {
                "gregorian" -> gregorianDateMatched
                "season" -> gregorianDateMatched
                "hijri" -> hijriDateMatched
                "friday" -> false
                "manual" -> false
                else -> {
                    // "both": If explicit Gregorian dates are set for this calendar year, respect them;
                    // otherwise automatically compute via live Hijri date + moon-sighting offset!
                    if (gregorianYearApplies) gregorianDateMatched
                    else if (hasHijriRange) hijriDateMatched
                    else gregorianDateMatched
                }
            }

            val timeMatched = matchesTimeWindow(
                todayIso = todayIso,
                startDate = s.startDate,
                endDate = s.endDate,
                startTime = s.startTime,
                endTime = s.endTime,
                nowTimeHHmm = cleanTime
            )

            val fridayMatched = s.isWeeklyFriday && dayOfWeek == Calendar.FRIDAY

            when {
                dateMatched && timeMatched -> {
                    val span = when {
                        hasGregorianRange && gregorianYearApplies -> computeSpanDays(s.startDate, s.endDate)
                        hasHijriRange -> ((s.hijriEndDay - s.hijriStartDay).toInt() + 1).coerceAtLeast(1)
                        else -> computeSpanDays(s.startDate, s.endDate)
                    }
                    Candidate(
                        season = s,
                        reason = SeasonActivationReason.SCHEDULED,
                        specificityScore = if (s.startTime.isNotBlank() || s.endTime.isNotBlank()) 3 else 2,
                        spanDays = span
                    )
                }
                fridayMatched && timeMatched -> Candidate(
                    season = s,
                    reason = SeasonActivationReason.WEEKLY_FRIDAY,
                    specificityScore = 1,
                    spanDays = 1
                )
                else -> null
            }
        }

        val winner = matches.sortedWith(
            compareByDescending<Candidate> { it.season.priority }
                .thenByDescending { it.specificityScore }
                .thenBy { it.spanDays }
        ).firstOrNull()

        return if (winner != null) {
            val safe = sanitizeSeasonForUi(winner.season)
            ResolvedSeasonTheme(
                season = safe,
                reason = winner.reason,
                isBuiltIn = safe.seasonKey in IslamicSeasonPresets.builtInKeys,
                effectiveThemeMode = effectiveModeForSeason(safe)
            )
        } else {
            val def = sanitizeSeasonForUi(IslamicSeasonPresets.defaultSeason)
            ResolvedSeasonTheme(
                season = def,
                reason = SeasonActivationReason.DEFAULT_FALLBACK,
                isBuiltIn = true,
                effectiveThemeMode = effectiveModeForSeason(def)
            )
        }
    }

    internal fun matchesTimeWindow(
        todayIso: String,
        startDate: String,
        endDate: String,
        startTime: String,
        endTime: String,
        nowTimeHHmm: String
    ): Boolean {
        val cleanStart = if (isValidTimeOrEmpty(startTime)) startTime.trim() else ""
        val cleanEnd = if (isValidTimeOrEmpty(endTime)) endTime.trim() else ""
        if (cleanStart.isEmpty() && cleanEnd.isEmpty()) return true
        val start = cleanStart.ifEmpty { "00:00" }
        val end = cleanEnd.ifEmpty { "23:59" }

        return if (start <= end) {
            if (startDate.length == 10 && endDate.length == 10 && startDate < endDate) {
                when (todayIso) {
                    startDate -> nowTimeHHmm >= start
                    endDate -> nowTimeHHmm <= end
                    else -> true
                }
            } else {
                nowTimeHHmm >= start && nowTimeHHmm <= end
            }
        } else {
            // Overnight window (e.g., 18:00 to 05:30)
            if (startDate.length == 10 && endDate.length == 10 && startDate < endDate) {
                when (todayIso) {
                    startDate -> nowTimeHHmm >= start
                    endDate -> nowTimeHHmm <= end
                    else -> nowTimeHHmm >= start || nowTimeHHmm <= end
                }
            } else {
                nowTimeHHmm >= start || nowTimeHHmm <= end
            }
        }
    }

    private fun computeSpanDays(startIso: String, endIso: String): Int = runCatching {
        val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val s = fmt.parse(startIso)?.time ?: return 365
        val e = fmt.parse(endIso)?.time ?: return 365
        (((e - s) / 86_400_000L).toInt() + 1).coerceAtLeast(1)
    }.getOrDefault(365)

    internal fun matchesMeteorologicalSeason(seasonKey: String, todayIso: String): Boolean {
        if (todayIso.length < 10) return false
        val mmdd = todayIso.substring(5, 10) // "MM-DD"
        return when (seasonKey) {
            "spring" -> mmdd in "03-21".."06-20"
            "summer" -> mmdd in "06-21".."09-22"
            "autumn" -> mmdd in "09-23".."12-20"
            "winter" -> mmdd >= "12-21" || mmdd <= "03-20"
            else -> false
        }
    }

    fun sanitizeSeasonKey(raw: String): String =
        raw.trim().lowercase(Locale.US)
            .replace(Regex("[^a-z0-9_\\-]"), "_")
            .replace(Regex("_+"), "_")
            .trim('_')
            .take(60)
            .ifBlank { "custom_${System.currentTimeMillis() / 1000}" }
}
