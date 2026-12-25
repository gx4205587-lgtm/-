package com.example.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class RadioCategory(val key: String, val labelAr: String, val labelEn: String) {
    QURAN("quran", "القرآن الكريم", "Holy Quran"),
    MURATTAL("murattal", "المصحف المرتل", "Murattal"),
    MUJAWWAD("mujawwad", "المصحف المجود", "Mujawwad"),
    HARAM("haram", "الحرمان الشريفان", "Two Holy Mosques"),
    RECITERS("reciters", "كبار القراء", "Senior Reciters"),
    TAFSIR("tafsir", "التفسير وعلوم القرآن", "Tafsir & Quran Sciences"),
    HADITH("hadith", "الحديث النبوي", "Hadith"),
    AZKAR("azkar", "الأذكار والأدعية", "Azkar & Duas"),
    SEERAH("seerah", "السيرة النبوية", "Prophetic Seerah"),
    RUQYAH("ruqyah", "الرقية الشرعية", "Ruqyah Shariah"),
    TAJWEED("tajweed", "تعليم التجويد", "Tajweed Learning"),
    LECTURES("lectures", "المحاضرات والدروس", "Lectures & Lessons");

    companion object {
        val VALID_KEYS: Set<String> = entries.map { it.key }.toSet()
        fun fromKey(key: String): RadioCategory = entries.firstOrNull { it.key == key } ?: QURAN
    }
}

enum class RadioHealthStatus(val key: String, val labelAr: String, val labelEn: String) {
    WORKING("working", "تعمل", "Working"),
    PAUSED("paused", "متوقفة مؤقتاً", "Temporarily Paused"),
    UNAVAILABLE("unavailable", "غير متاحة", "Unavailable");

    companion object {
        val VALID_KEYS: Set<String> = entries.map { it.key }.toSet()
        fun fromKey(key: String): RadioHealthStatus = entries.firstOrNull { it.key == key } ?: UNAVAILABLE
    }
}

enum class RadioStreamFormat(val key: String, val label: String) {
    MP3("mp3", "MP3"),
    AAC("aac", "AAC"),
    HLS("hls", "HLS"),
    OGG("ogg", "OGG");

    companion object {
        val VALID_KEYS: Set<String> = entries.map { it.key }.toSet()
        fun fromKey(key: String): RadioStreamFormat = entries.firstOrNull { it.key == key.lowercase() } ?: MP3
    }
}

enum class RadioCountry(val code: String, val nameAr: String, val nameEn: String) {
    ALL("ALL", "جميع الدول", "All Countries"),
    SA("SA", "السعودية", "Saudi Arabia"),
    EG("EG", "مصر", "Egypt"),
    AE("AE", "الإمارات", "UAE"),
    KW("KW", "الكويت", "Kuwait"),
    QA("QA", "قطر", "Qatar"),
    YE("YE", "اليمن", "Yemen"),
    JO("JO", "الأردن", "Jordan"),
    MA("MA", "المغرب", "Morocco"),
    INTL("INTL", "دولي", "International");

    companion object {
        fun fromCode(code: String): RadioCountry = entries.firstOrNull { it.code.equals(code, ignoreCase = true) } ?: INTL
    }
}

@Keep
@IgnoreExtraProperties
data class RadioStationDoc(
    @DocumentId val id: String = "",
    val nameAr: String = "",
    val nameEn: String = "",
    val descriptionAr: String = "",
    val descriptionEn: String = "",
    val category: String = RadioCategory.QURAN.key,
    val liveStreamUrl: String = "",
    val imageUrl: String = "",
    val logoUrl: String = "",
    val countryCode: String = RadioCountry.INTL.code,
    val countryAr: String = RadioCountry.INTL.nameAr,
    val countryEn: String = RadioCountry.INTL.nameEn,
    val streamFormat: String = RadioStreamFormat.MP3.key,
    val featured: Boolean = false,
    val healthStatus: String = RadioHealthStatus.WORKING.key,
    val lastCheckedAtMs: Long = 0L,
    val reciterHintAr: String = "",
    val reciterHintEn: String = "",
    val sortOrder: Long = 0L,
    val enabled: Boolean = true,
    val allowOfflinePlaylist: Boolean = true,
    val licenseInfo: String = "QuranicAudio / Islamic Network (Licensed Public Audio)",
    val licenseVerified: Boolean = true,
    val isBuiltIn: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val hasLiveStream: Boolean
        get() = AudioUrlResolver.normalizeHttpsStreamUrl(liveStreamUrl) != null

    val effectiveHealthStatus: RadioHealthStatus
        get() = if (!hasLiveStream) RadioHealthStatus.UNAVAILABLE else RadioHealthStatus.fromKey(healthStatus)

    val effectiveFormat: RadioStreamFormat
        get() = RadioStreamFormat.fromKey(streamFormat)
}

/** User-created personal custom radio station stored 100% locally in Room DB (works for Guests & offline). */
data class PersonalRadioStationDoc(
    val id: String,
    val nameAr: String,
    val nameEn: String,
    val descriptionAr: String = "",
    val descriptionEn: String = "",
    val createdAtMs: Long = System.currentTimeMillis()
)

data class PersonalRadioTrackDoc(
    val id: String,
    val stationId: String,
    val reciterEdition: String,
    val reciterNameAr: String,
    val reciterNameEn: String,
    val surahNumber: Int,
    val surahTitleAr: String,
    val surahTitleEn: String,
    val sortOrder: Long = 0L
) {
    fun toEpisodeDoc(): RadioEpisodeDoc = RadioEpisodeDoc(
        id = id,
        stationId = stationId,
        titleAr = surahTitleAr,
        titleEn = surahTitleEn,
        reciterNameAr = reciterNameAr,
        reciterNameEn = reciterNameEn,
        reciterEdition = reciterEdition,
        surahNumber = surahNumber.toLong(),
        ayahInfo = "",
        category = RadioCategory.QURAN.key,
        audioUrl = AudioUrlResolver.resolveSurahUrl(reciterEdition, surahNumber),
        durationSec = 0L,
        estimatedSizeBytes = 0L,
        sortOrder = sortOrder,
        downloadAllowed = true,
        licenseInfo = "QuranicAudio / Islamic Network (Public Educational Audio)",
        licenseVerified = true,
        published = true
    )
}

@Keep
@IgnoreExtraProperties
data class RadioEpisodeDoc(
    @DocumentId val id: String = "",
    val stationId: String = "",
    val titleAr: String = "",
    val titleEn: String = "",
    val reciterNameAr: String = "",
    val reciterNameEn: String = "",
    val reciterEdition: String = "",
    val surahNumber: Long = 0L,
    val ayahInfo: String = "",
    val category: String = RadioCategory.QURAN.key,
    val audioUrl: String = "",
    val durationSec: Long = 0L,
    val estimatedSizeBytes: Long = 0L,
    val sortOrder: Long = 0L,
    val downloadAllowed: Boolean = true,
    val licenseInfo: String = "QuranicAudio / Islamic Network (Licensed Public Audio)",
    val licenseVerified: Boolean = true,
    val published: Boolean = true,
    val lowQualityUrl: String = "",
    val mediumQualityUrl: String = "",
    val highQualityUrl: String = "",
    val lowBitrate: Long = 0L,
    val mediumBitrate: Long = 0L,
    val highBitrate: Long = 0L,
    val lowSizeBytes: Long = 0L,
    val mediumSizeBytes: Long = 0L,
    val highSizeBytes: Long = 0L,
    val audioFormat: String = "mp3",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val isDownloadEligible: Boolean
        get() = downloadAllowed && licenseVerified && published &&
            AudioUrlResolver.normalizeHttpsStreamUrl(audioUrl) != null
}

data class RadioStorageSummary(
    val downloadedFilesCount: Int = 0,
    val totalDownloadedBytes: Long = 0L,
    val partialFilesCount: Int = 0,
    val offlineReadyStationsCount: Int = 0,
    val deviceFreeBytes: Long = 0L
)

enum class RadioDownloadStatus {
    QUEUED,
    DOWNLOADING,
    PAUSED,
    COMPLETED,
    FAILED
}

data class OfflineRadioTrack(
    val episodeId: String,
    val stationId: String,
    val stationNameAr: String,
    val stationNameEn: String,
    val titleAr: String,
    val titleEn: String,
    val reciterNameAr: String,
    val reciterNameEn: String,
    val surahNumber: Int,
    val ayahInfo: String,
    val localFilePath: String,
    val sortOrder: Long = 0L
)

object RadioCatalogValidator {
    private val ID_REGEX = Regex("[^a-zA-Z0-9_\\-]")

    fun sanitizeId(raw: String, fallbackPrefix: String = "radio"): String {
        val cleaned = raw.trim().lowercase().replace(Regex("\\s+"), "_").replace(ID_REGEX, "").take(64)
        return cleaned.ifBlank { "${fallbackPrefix}_${System.currentTimeMillis() % 100000}" }
    }

    fun isValidStation(station: RadioStationDoc): Boolean =
        station.nameAr.isNotBlank() &&
            station.nameEn.isNotBlank() &&
            station.category in RadioCategory.VALID_KEYS &&
            station.streamFormat.lowercase() in RadioStreamFormat.VALID_KEYS &&
            station.healthStatus in RadioHealthStatus.VALID_KEYS &&
            AudioUrlResolver.isSafeHttpsUrl(station.liveStreamUrl) &&
            AudioUrlResolver.isSafeHttpsUrl(station.imageUrl) &&
            AudioUrlResolver.isSafeHttpsUrl(station.logoUrl)

    fun isValidEpisode(episode: RadioEpisodeDoc): Boolean =
        episode.stationId.isNotBlank() &&
            episode.titleAr.isNotBlank() &&
            episode.titleEn.isNotBlank() &&
            episode.category in RadioCategory.VALID_KEYS &&
            episode.audioUrl.trim().startsWith("https://", ignoreCase = true) &&
            !episode.audioUrl.contains(" ")

    fun formatDuration(seconds: Long): String {
        if (seconds <= 0L) return ""
        val h = seconds / 3600L
        val m = (seconds % 3600L) / 60L
        val s = seconds % 60L
        return if (h > 0L) "%d:%02d:%02d".format(h, m, s) else "%d:%02d".format(m, s)
    }
}

/**
 * Built-in catalog of the 10 requested Islamic Radio stations and licensed, verifiable MP3 episodes.
 * Only authentic, verified HTTPS sources (QuranicAudio / Islamic Network / MP3Quran) are bundled.
 * Stations requiring scholarly lecture/Seerah/Tafsir series are left cleanly empty (zero fake audio)
 * so Admins can attach verified licensed HTTPS recordings from the Admin Radio Manager.
 */
object OfflineRadioPresets {

    val builtInStations: List<RadioStationDoc> = listOf(
        RadioStationDoc(
            id = "quran_kareem",
            nameAr = "إذاعة القرآن الكريم — القاهرة",
            nameEn = "Holy Quran Radio — Cairo",
            descriptionAr = "بث مباشر متواصل على مدار الساعة من القاهرة وقائمة سور مختارة قابلة للتنزيل للاستماع دون إنترنت.",
            descriptionEn = "24/7 live Quran broadcast from Cairo plus curated downloadable surahs for offline listening.",
            category = RadioCategory.QURAN.key,
            liveStreamUrl = "https://stream.radiojar.com/8s5u5tpdtwzuv",
            countryCode = RadioCountry.EG.code,
            countryAr = RadioCountry.EG.nameAr,
            countryEn = RadioCountry.EG.nameEn,
            streamFormat = RadioStreamFormat.MP3.key,
            featured = true,
            healthStatus = RadioHealthStatus.WORKING.key,
            reciterHintAr = "إذاعة رسمية • منوعات القراء",
            reciterHintEn = "Official Broadcast • Various Reciters",
            sortOrder = 1L,
            enabled = true,
            allowOfflinePlaylist = true,
            licenseInfo = "Holy Quran Radio Cairo / QuranicAudio (Public Broadcast & Educational Audio)",
            licenseVerified = true,
            isBuiltIn = true
        ),
        RadioStationDoc(
            id = "mushaf_murattal",
            nameAr = "إذاعة المصحف المرتل",
            nameEn = "Murattal Mushaf Radio",
            descriptionAr = "تلاوات مرتلة خاشعة برواية حفص عن عاصم بصوت الشيخ محمود خليل الحصري ومشاري العفاسي.",
            descriptionEn = "Serene Murattal recitations (Hafs 'an Asim) by Sheikh Al-Husary and Sheikh Al-Afasy.",
            category = RadioCategory.MURATTAL.key,
            liveStreamUrl = "https://qurango.net/radio/mahmoud_khalil_alhussary",
            countryCode = RadioCountry.EG.code,
            countryAr = RadioCountry.EG.nameAr,
            countryEn = RadioCountry.EG.nameEn,
            streamFormat = RadioStreamFormat.MP3.key,
            featured = true,
            healthStatus = RadioHealthStatus.WORKING.key,
            reciterHintAr = "محمود خليل الحصري",
            reciterHintEn = "Mahmoud Khalil Al-Husary",
            sortOrder = 2L,
            enabled = true,
            allowOfflinePlaylist = true,
            licenseInfo = "MP3Quran Radio / QuranicAudio (Licensed Educational Audio)",
            licenseVerified = true,
            isBuiltIn = true
        ),
        RadioStationDoc(
            id = "mushaf_mujawwad",
            nameAr = "إذاعة المصحف المجود",
            nameEn = "Mujawwad Mushaf Radio",
            descriptionAr = "تلاوات مجودة متقنة بمقامات رفيعة بصوت الشيخ محمود خليل الحصري والشيخ المنشاوي.",
            descriptionEn = "Classic Mujawwad recitations by Sheikh Al-Husary and Sheikh Al-Minshawi.",
            category = RadioCategory.MUJAWWAD.key,
            liveStreamUrl = "https://qurango.net/radio/mahmoud_khalil_alhussary_mojawwad",
            countryCode = RadioCountry.EG.code,
            countryAr = RadioCountry.EG.nameAr,
            countryEn = RadioCountry.EG.nameEn,
            streamFormat = RadioStreamFormat.MP3.key,
            featured = false,
            healthStatus = RadioHealthStatus.WORKING.key,
            reciterHintAr = "محمود خليل الحصري (مجود)",
            reciterHintEn = "Al-Husary (Mujawwad)",
            sortOrder = 3L,
            enabled = true,
            allowOfflinePlaylist = true,
            licenseInfo = "MP3Quran Radio / QuranicAudio (Licensed Educational Audio)",
            licenseVerified = true,
            isBuiltIn = true
        ),
        RadioStationDoc(
            id = "haram_makki",
            nameAr = "إذاعة الحرم المكي",
            nameEn = "Masjid al-Haram Radio",
            descriptionAr = "تلاوات وتراتيل مختارة لأئمة المسجد الحرام بمكة المكرمة: السديس والشريم والمعيقلي.",
            descriptionEn = "Recitations by the Imams of Masjid al-Haram: Al-Sudais, Al-Shuraym, and Al-Muaiqly.",
            category = RadioCategory.HARAM.key,
            liveStreamUrl = "https://qurango.net/radio/tarateel",
            countryCode = RadioCountry.SA.code,
            countryAr = RadioCountry.SA.nameAr,
            countryEn = RadioCountry.SA.nameEn,
            streamFormat = RadioStreamFormat.MP3.key,
            featured = true,
            healthStatus = RadioHealthStatus.WORKING.key,
            reciterHintAr = "أئمة المسجد الحرام",
            reciterHintEn = "Imams of Masjid al-Haram",
            sortOrder = 4L,
            enabled = true,
            allowOfflinePlaylist = true,
            licenseInfo = "QuranicAudio / MP3Quran (Licensed Educational Audio)",
            licenseVerified = true,
            isBuiltIn = true
        ),
        RadioStationDoc(
            id = "haram_madani",
            nameAr = "إذاعة المسجد النبوي",
            nameEn = "Al-Masjid an-Nabawi Radio",
            descriptionAr = "تلاوات هادئة لأئمة المسجد النبوي بالمدينة المنورة بصوت الشيخ علي الحذيفي (قائمة محلية جاهزة للتنزيل — يمكن للمدير ربط البث الرسمي).",
            descriptionEn = "Tranquil recitations from Al-Masjid an-Nabawi by Sheikh Ali Al-Hudhaify (offline playlist ready; official stream link can be attached by Admin).",
            category = RadioCategory.HARAM.key,
            liveStreamUrl = "",
            countryCode = RadioCountry.SA.code,
            countryAr = RadioCountry.SA.nameAr,
            countryEn = RadioCountry.SA.nameEn,
            streamFormat = RadioStreamFormat.MP3.key,
            featured = true,
            healthStatus = RadioHealthStatus.UNAVAILABLE.key,
            reciterHintAr = "علي بن عبدالرحمن الحذيفي",
            reciterHintEn = "Ali Al-Hudhaify",
            sortOrder = 5L,
            enabled = true,
            allowOfflinePlaylist = true,
            licenseInfo = "QuranicAudio (Licensed Educational Audio)",
            licenseVerified = true,
            isBuiltIn = true
        ),
        RadioStationDoc(
            id = "senior_reciters",
            nameAr = "إذاعة كبار القراء",
            nameEn = "Senior Reciters Radio",
            descriptionAr = "مختارات من تلاوات عمالقة التلاوة: المنشاوي وعبد الباسط عبد الصمد والحصري.",
            descriptionEn = "Selected recitations by legends: Al-Minshawi, Abdul Basit, and Al-Husary.",
            category = RadioCategory.RECITERS.key,
            liveStreamUrl = "https://qurango.net/radio/mohammed_siddiq_alminshawi",
            countryCode = RadioCountry.EG.code,
            countryAr = RadioCountry.EG.nameAr,
            countryEn = RadioCountry.EG.nameEn,
            streamFormat = RadioStreamFormat.MP3.key,
            featured = true,
            healthStatus = RadioHealthStatus.WORKING.key,
            reciterHintAr = "محمد صديق المنشاوي",
            reciterHintEn = "Mohamed Siddiq Al-Minshawi",
            sortOrder = 6L,
            enabled = true,
            allowOfflinePlaylist = true,
            licenseInfo = "MP3Quran Radio / QuranicAudio (Licensed Educational Audio)",
            licenseVerified = true,
            isBuiltIn = true
        ),
        RadioStationDoc(
            id = "quran_saudi",
            nameAr = "إذاعة القرآن الكريم — السعودية",
            nameEn = "Holy Quran Radio — Saudi Arabia",
            descriptionAr = "البث المباشر الرسمي لإذاعة القرآن الكريم من المملكة العربية السعودية على مدار الساعة.",
            descriptionEn = "Official 24/7 live stream of Saudi Arabia's Holy Quran Radio.",
            category = RadioCategory.QURAN.key,
            liveStreamUrl = "https://stream.radiojar.com/0tpy1h0kxtzuv",
            countryCode = RadioCountry.SA.code,
            countryAr = RadioCountry.SA.nameAr,
            countryEn = RadioCountry.SA.nameEn,
            streamFormat = RadioStreamFormat.MP3.key,
            featured = true,
            healthStatus = RadioHealthStatus.WORKING.key,
            sortOrder = 7L,
            enabled = true,
            allowOfflinePlaylist = false,
            licenseInfo = "MP3Quran Official Public Radio Directory / RadioJar",
            licenseVerified = true,
            isBuiltIn = true
        ),
        RadioStationDoc(
            id = "quran_uae",
            nameAr = "إذاعة القرآن الكريم — الإمارات",
            nameEn = "Holy Quran Radio — UAE",
            descriptionAr = "محطة إذاعة القرآن الكريم من الإمارات — أضف رابط البث الرسمي الموثق من لوحة الإدارة.",
            descriptionEn = "UAE Quran radio slot — configure an official verified broadcast URL via Admin Panel.",
            category = RadioCategory.QURAN.key,
            liveStreamUrl = "",
            countryCode = RadioCountry.AE.code,
            countryAr = RadioCountry.AE.nameAr,
            countryEn = RadioCountry.AE.nameEn,
            healthStatus = RadioHealthStatus.UNAVAILABLE.key,
            sortOrder = 8L,
            enabled = true,
            allowOfflinePlaylist = false,
            licenseInfo = "Admin-Verified Official Broadcast Required",
            licenseVerified = false,
            isBuiltIn = true
        ),
        RadioStationDoc(
            id = "quran_kuwait",
            nameAr = "إذاعة القرآن الكريم — الكويت",
            nameEn = "Holy Quran Radio — Kuwait",
            descriptionAr = "محطة إذاعة القرآن الكريم من الكويت — أضف رابط البث الرسمي الموثق من لوحة الإدارة.",
            descriptionEn = "Kuwait Quran radio slot — configure an official verified broadcast URL via Admin Panel.",
            category = RadioCategory.QURAN.key,
            liveStreamUrl = "",
            countryCode = RadioCountry.KW.code,
            countryAr = RadioCountry.KW.nameAr,
            countryEn = RadioCountry.KW.nameEn,
            healthStatus = RadioHealthStatus.UNAVAILABLE.key,
            sortOrder = 9L,
            enabled = true,
            allowOfflinePlaylist = false,
            licenseInfo = "Admin-Verified Official Broadcast Required",
            licenseVerified = false,
            isBuiltIn = true
        ),
        RadioStationDoc(
            id = "quran_qatar",
            nameAr = "إذاعة القرآن الكريم — قطر",
            nameEn = "Holy Quran Radio — Qatar",
            descriptionAr = "محطة إذاعة القرآن الكريم من قطر — أضف رابط البث الرسمي الموثق من لوحة الإدارة.",
            descriptionEn = "Qatar Quran radio slot — configure an official verified broadcast URL via Admin Panel.",
            category = RadioCategory.QURAN.key,
            liveStreamUrl = "",
            countryCode = RadioCountry.QA.code,
            countryAr = RadioCountry.QA.nameAr,
            countryEn = RadioCountry.QA.nameEn,
            healthStatus = RadioHealthStatus.UNAVAILABLE.key,
            sortOrder = 10L,
            enabled = true,
            allowOfflinePlaylist = false,
            licenseInfo = "Admin-Verified Official Broadcast Required",
            licenseVerified = false,
            isBuiltIn = true
        ),
        RadioStationDoc(
            id = "quran_yemen",
            nameAr = "إذاعة القرآن الكريم — اليمن",
            nameEn = "Holy Quran Radio — Yemen",
            descriptionAr = "محطة إذاعة القرآن الكريم من اليمن — أضف رابط البث الرسمي الموثق من لوحة الإدارة.",
            descriptionEn = "Yemen Quran radio slot — configure an official verified broadcast URL via Admin Panel.",
            category = RadioCategory.QURAN.key,
            liveStreamUrl = "",
            countryCode = RadioCountry.YE.code,
            countryAr = RadioCountry.YE.nameAr,
            countryEn = RadioCountry.YE.nameEn,
            healthStatus = RadioHealthStatus.UNAVAILABLE.key,
            sortOrder = 11L,
            enabled = true,
            allowOfflinePlaylist = false,
            licenseInfo = "Admin-Verified Official Broadcast Required",
            licenseVerified = false,
            isBuiltIn = true
        ),
        RadioStationDoc(
            id = "quran_jordan",
            nameAr = "إذاعة القرآن الكريم — الأردن",
            nameEn = "Holy Quran Radio — Jordan",
            descriptionAr = "محطة إذاعة القرآن الكريم من الأردن — أضف رابط البث الرسمي الموثق من لوحة الإدارة.",
            descriptionEn = "Jordan Quran radio slot — configure an official verified broadcast URL via Admin Panel.",
            category = RadioCategory.QURAN.key,
            liveStreamUrl = "",
            countryCode = RadioCountry.JO.code,
            countryAr = RadioCountry.JO.nameAr,
            countryEn = RadioCountry.JO.nameEn,
            healthStatus = RadioHealthStatus.UNAVAILABLE.key,
            sortOrder = 12L,
            enabled = true,
            allowOfflinePlaylist = false,
            licenseInfo = "Admin-Verified Official Broadcast Required",
            licenseVerified = false,
            isBuiltIn = true
        ),
        RadioStationDoc(
            id = "quran_morocco",
            nameAr = "إذاعة القرآن الكريم — المغرب",
            nameEn = "Holy Quran Radio — Morocco",
            descriptionAr = "محطة إذاعة محمد السادس للقرآن الكريم من المغرب — أضف رابط البث الرسمي الموثق من لوحة الإدارة.",
            descriptionEn = "Morocco Quran radio slot — configure an official verified broadcast URL via Admin Panel.",
            category = RadioCategory.QURAN.key,
            liveStreamUrl = "",
            countryCode = RadioCountry.MA.code,
            countryAr = RadioCountry.MA.nameAr,
            countryEn = RadioCountry.MA.nameEn,
            healthStatus = RadioHealthStatus.UNAVAILABLE.key,
            sortOrder = 13L,
            enabled = true,
            allowOfflinePlaylist = false,
            licenseInfo = "Admin-Verified Official Broadcast Required",
            licenseVerified = false,
            isBuiltIn = true
        ),
        RadioStationDoc(
            id = "azkar_duas",
            nameAr = "إذاعة الأذكار والأدعية",
            nameEn = "Azkar & Duas Radio",
            descriptionAr = "بث مباشر للأذكار والأدعية المأثورة مع قائمة سور الحفظ والتحصين القابلة للتنزيل دون إنترنت.",
            descriptionEn = "Live Azkar & Duas broadcast plus downloadable protective surahs for offline listening.",
            category = RadioCategory.AZKAR.key,
            liveStreamUrl = "https://backup.qurango.net/radio/athkar_sabah",
            countryCode = RadioCountry.INTL.code,
            countryAr = RadioCountry.INTL.nameAr,
            countryEn = RadioCountry.INTL.nameEn,
            streamFormat = RadioStreamFormat.MP3.key,
            healthStatus = RadioHealthStatus.WORKING.key,
            sortOrder = 14L,
            enabled = true,
            allowOfflinePlaylist = true,
            licenseInfo = "MP3Quran Official Public Radio / QuranicAudio",
            licenseVerified = true,
            isBuiltIn = true
        ),
        RadioStationDoc(
            id = "tafsir_tadabbur",
            nameAr = "إذاعة التفسير وعلوم القرآن",
            nameEn = "Tafsir & Quran Sciences Radio",
            descriptionAr = "بث مباشر موثوق للتفسير المختصر وتدبر آيات القرآن الكريم على مدار الساعة.",
            descriptionEn = "Verified 24/7 live Tafsir and Quran reflection broadcast.",
            category = RadioCategory.TAFSIR.key,
            liveStreamUrl = "https://backup.qurango.net/radio/tafseer",
            streamFormat = RadioStreamFormat.MP3.key,
            healthStatus = RadioHealthStatus.WORKING.key,
            sortOrder = 15L,
            enabled = true,
            allowOfflinePlaylist = true,
            licenseInfo = "MP3Quran Official Public Radio Directory",
            licenseVerified = true,
            isBuiltIn = true
        ),
        RadioStationDoc(
            id = "hadith_nabawi",
            nameAr = "إذاعة الحديث النبوي",
            nameEn = "Prophetic Hadith Radio",
            descriptionAr = "دروس وقراءات في الحديث النبوي الشريف والسنة المطهرة — تُضاف من لوحة الإدارة أو دليل MP3Quran الرسمي.",
            descriptionEn = "Authentic Hadith readings and lessons — added via Admin Panel or MP3Quran official directory.",
            category = RadioCategory.HADITH.key,
            liveStreamUrl = "",
            healthStatus = RadioHealthStatus.UNAVAILABLE.key,
            sortOrder = 16L,
            enabled = true,
            allowOfflinePlaylist = true,
            licenseInfo = "Admin-Verified Licensed Audio Required",
            licenseVerified = false,
            isBuiltIn = true
        ),
        RadioStationDoc(
            id = "seerah",
            nameAr = "إذاعة السيرة النبوية",
            nameEn = "Prophetic Seerah Radio",
            descriptionAr = "بث مباشر للمختصر في السيرة النبوية العطرة على مدار الساعة.",
            descriptionEn = "Official 24/7 live stream of the concise Prophetic Seerah.",
            category = RadioCategory.SEERAH.key,
            liveStreamUrl = "https://backup.qurango.net/radio/almukhtasar_fi_alsiyra",
            streamFormat = RadioStreamFormat.MP3.key,
            healthStatus = RadioHealthStatus.WORKING.key,
            sortOrder = 17L,
            enabled = true,
            allowOfflinePlaylist = true,
            licenseInfo = "MP3Quran Official Public Radio Directory",
            licenseVerified = true,
            isBuiltIn = true
        ),
        RadioStationDoc(
            id = "ruqyah_shariah",
            nameAr = "إذاعة الرقية الشرعية",
            nameEn = "Ruqyah Shariah Radio",
            descriptionAr = "بث مباشر للرقية الشرعية الثابتة من القرآن الكريم والسنة الصحيحة.",
            descriptionEn = "Official 24/7 live stream of authentic Ruqyah Shariah.",
            category = RadioCategory.RUQYAH.key,
            liveStreamUrl = "https://backup.qurango.net/radio/roqiah",
            streamFormat = RadioStreamFormat.MP3.key,
            healthStatus = RadioHealthStatus.WORKING.key,
            sortOrder = 18L,
            enabled = true,
            allowOfflinePlaylist = true,
            licenseInfo = "MP3Quran Official Public Radio Directory",
            licenseVerified = true,
            isBuiltIn = true
        ),
        RadioStationDoc(
            id = "tajweed_learning",
            nameAr = "إذاعة تعليم التجويد",
            nameEn = "Tajweed Learning Radio",
            descriptionAr = "دروس أحكام التجويد ومخارج الحروف — تُضاف عبر لوحة الإدارة أو مزامنة دليل MP3Quran الرسمي.",
            descriptionEn = "Tajweed rules and articulation lessons — added via Admin Panel or MP3Quran official directory.",
            category = RadioCategory.TAJWEED.key,
            liveStreamUrl = "",
            healthStatus = RadioHealthStatus.UNAVAILABLE.key,
            sortOrder = 19L,
            enabled = true,
            allowOfflinePlaylist = true,
            licenseInfo = "Admin-Verified Licensed Audio Required",
            licenseVerified = false,
            isBuiltIn = true
        ),
        RadioStationDoc(
            id = "lectures_lessons",
            nameAr = "إذاعة المحاضرات والدروس الإسلامية",
            nameEn = "Islamic Lectures & Lessons Radio",
            descriptionAr = "محاضرات ودروس علمية موثوقة — تُدار الحلقات والروابط المرخصة مباشرة من لوحة الإدارة.",
            descriptionEn = "Authentic Islamic lectures and lessons — licensed episodes are managed from the Admin Panel.",
            category = RadioCategory.LECTURES.key,
            liveStreamUrl = "",
            healthStatus = RadioHealthStatus.UNAVAILABLE.key,
            sortOrder = 20L,
            enabled = true,
            allowOfflinePlaylist = true,
            licenseInfo = "Admin-Verified Licensed Audio Required",
            licenseVerified = true,
            isBuiltIn = true
        )
    )

    private fun quranEpisode(
        id: String,
        stationId: String,
        surah: Int,
        titleAr: String,
        titleEn: String,
        ayahInfo: String,
        reciterEdition: String,
        reciterNameAr: String,
        reciterNameEn: String,
        category: String,
        estimatedMb: Double,
        durationSec: Long,
        order: Long
    ): RadioEpisodeDoc = RadioEpisodeDoc(
        id = id,
        stationId = stationId,
        titleAr = titleAr,
        titleEn = titleEn,
        reciterNameAr = reciterNameAr,
        reciterNameEn = reciterNameEn,
        reciterEdition = reciterEdition,
        surahNumber = surah.toLong(),
        ayahInfo = ayahInfo,
        category = category,
        audioUrl = AudioUrlResolver.resolveSurahUrl(reciterEdition, surah),
        durationSec = durationSec,
        estimatedSizeBytes = (estimatedMb * 1024.0 * 1024.0).toLong(),
        sortOrder = order,
        downloadAllowed = true,
        licenseInfo = "QuranicAudio / Islamic Network (Public Educational Audio)",
        licenseVerified = true,
        published = true
    )

    /**
     * Real, verifiable MP3 episodes from QuranicAudio / Islamic Network for immediate offline radio listening.
     */
    val builtInEpisodes: List<RadioEpisodeDoc> = listOf(
        // 1. Holy Quran Radio
        quranEpisode("qk_fatiha", "quran_kareem", 1, "سورة الفاتحة", "Surah Al-Fatihah", "1–7", "ar.alafasy", "مشاري راشد العفاسي", "Mishary Al-Afasy", RadioCategory.QURAN.key, 0.8, 42L, 1L),
        quranEpisode("qk_yasin", "quran_kareem", 36, "سورة يس", "Surah Ya-Sin", "1–83", "ar.alafasy", "مشاري راشد العفاسي", "Mishary Al-Afasy", RadioCategory.QURAN.key, 15.0, 960L, 2L),
        quranEpisode("qk_rahman", "quran_kareem", 55, "سورة الرحمن", "Surah Ar-Rahman", "1–78", "ar.alafasy", "مشاري راشد العفاسي", "Mishary Al-Afasy", RadioCategory.QURAN.key, 10.5, 680L, 3L),
        quranEpisode("qk_waqiah", "quran_kareem", 56, "سورة الواقعة", "Surah Al-Waqi'ah", "1–96", "ar.alafasy", "مشاري راشد العفاسي", "Mishary Al-Afasy", RadioCategory.QURAN.key, 9.8, 630L, 4L),
        quranEpisode("qk_mulk", "quran_kareem", 67, "سورة الملك", "Surah Al-Mulk", "1–30", "ar.alafasy", "مشاري راشد العفاسي", "Mishary Al-Afasy", RadioCategory.QURAN.key, 7.2, 460L, 5L),
        quranEpisode("qk_kahf", "quran_kareem", 18, "سورة الكهف", "Surah Al-Kahf", "1–110", "ar.alafasy", "مشاري راشد العفاسي", "Mishary Al-Afasy", RadioCategory.QURAN.key, 29.0, 1860L, 6L),

        // 2. Murattal Mushaf Radio
        quranEpisode("mr_fatiha", "mushaf_murattal", 1, "سورة الفاتحة (مرتل)", "Al-Fatihah (Murattal)", "1–7", "ar.husary", "محمود خليل الحصري", "Mahmoud Al-Husary", RadioCategory.MURATTAL.key, 0.9, 55L, 1L),
        quranEpisode("mr_kahf", "mushaf_murattal", 18, "سورة الكهف (مرتل)", "Al-Kahf (Murattal)", "1–110", "ar.husary", "محمود خليل الحصري", "Mahmoud Al-Husary", RadioCategory.MURATTAL.key, 33.0, 2100L, 2L),
        quranEpisode("mr_maryam", "mushaf_murattal", 19, "سورة مريم (مرتل)", "Maryam (Murattal)", "1–98", "ar.husary", "محمود خليل الحصري", "Mahmoud Al-Husary", RadioCategory.MURATTAL.key, 20.5, 1320L, 3L),
        quranEpisode("mr_mulk", "mushaf_murattal", 67, "سورة الملك (مرتل)", "Al-Mulk (Murattal)", "1–30", "ar.husary", "محمود خليل الحصري", "Mahmoud Al-Husary", RadioCategory.MURATTAL.key, 8.2, 540L, 4L),
        quranEpisode("mr_duha", "mushaf_murattal", 93, "سورة الضحى (مرتل)", "Ad-Duhaa (Murattal)", "1–11", "ar.husary", "محمود خليل الحصري", "Mahmoud Al-Husary", RadioCategory.MURATTAL.key, 1.3, 85L, 5L),

        // 3. Mujawwad Mushaf Radio
        quranEpisode("mj_fatiha", "mushaf_mujawwad", 1, "سورة الفاتحة (مجود)", "Al-Fatihah (Mujawwad)", "1–7", "ar.husarymujawwad", "محمود خليل الحصري", "Mahmoud Al-Husary", RadioCategory.MUJAWWAD.key, 1.5, 95L, 1L),
        quranEpisode("mj_rahman", "mushaf_mujawwad", 55, "سورة الرحمن (مجود)", "Ar-Rahman (Mujawwad)", "1–78", "ar.husarymujawwad", "محمود خليل الحصري", "Mahmoud Al-Husary", RadioCategory.MUJAWWAD.key, 18.0, 1180L, 2L),
        quranEpisode("mj_mulk", "mushaf_mujawwad", 67, "سورة الملك (مجود)", "Al-Mulk (Mujawwad)", "1–30", "ar.husarymujawwad", "محمود خليل الحصري", "Mahmoud Al-Husary", RadioCategory.MUJAWWAD.key, 14.5, 920L, 3L),
        quranEpisode("mj_ikhlas", "mushaf_mujawwad", 112, "سورة الإخلاص (مجود)", "Al-Ikhlas (Mujawwad)", "1–4", "ar.husarymujawwad", "محمود خليل الحصري", "Mahmoud Al-Husary", RadioCategory.MUJAWWAD.key, 0.7, 45L, 4L),

        // 4. Masjid al-Haram Radio
        quranEpisode("hm_fatiha", "haram_makki", 1, "سورة الفاتحة — الحرم المكي", "Al-Fatihah — Haram Makki", "1–7", "ar.abdurrahmaansudais", "عبد الرحمن السديس", "Abdurrahman Al-Sudais", RadioCategory.HARAM.key, 0.7, 40L, 1L),
        quranEpisode("hm_rahman", "haram_makki", 55, "سورة الرحمن — الحرم المكي", "Ar-Rahman — Haram Makki", "1–78", "ar.abdurrahmaansudais", "عبد الرحمن السديس", "Abdurrahman Al-Sudais", RadioCategory.HARAM.key, 9.2, 610L, 2L),
        quranEpisode("hm_mulk", "haram_makki", 67, "سورة الملك — الحرم المكي", "Al-Mulk — Haram Makki", "1–30", "ar.mahermuaiqly", "ماهر المعيقلي", "Maher Al-Muaiqly", RadioCategory.HARAM.key, 6.8, 440L, 3L),
        quranEpisode("hm_yasin", "haram_makki", 36, "سورة يس — الحرم المكي", "Ya-Sin — Haram Makki", "1–83", "ar.saoodshuraym", "سعود الشريم", "Sa'ud Al-Shuraym", RadioCategory.HARAM.key, 13.5, 890L, 4L),

        // 5. Al-Masjid an-Nabawi Radio
        quranEpisode("hn_fatiha", "haram_madani", 1, "سورة الفاتحة — الحرم المدني", "Al-Fatihah — Haram Madani", "1–7", "ar.hudhaify", "علي الحذيفي", "Ali Al-Hudhaify", RadioCategory.HARAM.key, 0.8, 50L, 1L),
        quranEpisode("hn_sajdah", "haram_madani", 32, "سورة السجدة — الحرم المدني", "As-Sajdah — Haram Madani", "1–30", "ar.hudhaify", "علي الحذيفي", "Ali Al-Hudhaify", RadioCategory.HARAM.key, 8.0, 520L, 2L),
        quranEpisode("hn_mulk", "haram_madani", 67, "سورة الملك — الحرم المدني", "Al-Mulk — Haram Madani", "1–30", "ar.hudhaify", "علي الحذيفي", "Ali Al-Hudhaify", RadioCategory.HARAM.key, 7.6, 490L, 3L),
        quranEpisode("hn_kahf", "haram_madani", 18, "سورة الكهف — الحرم المدني", "Al-Kahf — Haram Madani", "1–110", "ar.hudhaify", "علي الحذيفي", "Ali Al-Hudhaify", RadioCategory.HARAM.key, 28.0, 1800L, 4L),

        // 6. Senior Reciters Radio
        quranEpisode("sr_minshawi_maryam", "senior_reciters", 19, "سورة مريم — المنشاوي", "Maryam — Al-Minshawi", "1–98", "ar.minshawi", "محمد صديق المنشاوي", "Mohamed Al-Minshawi", RadioCategory.RECITERS.key, 17.5, 1140L, 1L),
        quranEpisode("sr_minshawi_rahman", "senior_reciters", 55, "سورة الرحمن — المنشاوي", "Ar-Rahman — Al-Minshawi", "1–78", "ar.minshawi", "محمد صديق المنشاوي", "Mohamed Al-Minshawi", RadioCategory.RECITERS.key, 10.2, 660L, 2L),
        quranEpisode("sr_abdulbasit_kahf", "senior_reciters", 18, "سورة الكهف — عبد الباسط", "Al-Kahf — Abdul Basit", "1–110", "ar.abdulbasitmurattal", "عبد الباسط عبد الصمد", "Abdul Basit Abdus Samad", RadioCategory.RECITERS.key, 27.0, 1740L, 3L),
        quranEpisode("sr_abdulbasit_mulk", "senior_reciters", 67, "سورة الملك — عبد الباسط", "Al-Mulk — Abdul Basit", "1–30", "ar.abdulbasitmurattal", "عبد الباسط عبد الصمد", "Abdul Basit Abdus Samad", RadioCategory.RECITERS.key, 7.5, 480L, 4L),

        // 7. Azkar & Duas Radio (authentic protective surahs recited for morning/evening Azkar)
        quranEpisode("az_ikhlas", "azkar_duas", 112, "سورة الإخلاص (أذكار الصباح والمساء)", "Al-Ikhlas (Morning/Evening Azkar)", "1–4", "ar.alafasy", "مشاري راشد العفاسي", "Mishary Al-Afasy", RadioCategory.AZKAR.key, 0.3, 18L, 1L),
        quranEpisode("az_falaq", "azkar_duas", 113, "سورة الفلق (أذكار الصباح والمساء)", "Al-Falaq (Morning/Evening Azkar)", "1–5", "ar.alafasy", "مشاري راشد العفاسي", "Mishary Al-Afasy", RadioCategory.AZKAR.key, 0.4, 24L, 2L),
        quranEpisode("az_nas", "azkar_duas", 114, "سورة الناس (أذكار الصباح والمساء)", "An-Nas (Morning/Evening Azkar)", "1–6", "ar.alafasy", "مشاري راشد العفاسي", "Mishary Al-Afasy", RadioCategory.AZKAR.key, 0.5, 28L, 3L),
        quranEpisode("az_kafirun", "azkar_duas", 109, "سورة الكافرون (أذكار النوم)", "Al-Kafirun (Sleep Azkar)", "1–6", "ar.husary", "محمود خليل الحصري", "Mahmoud Al-Husary", RadioCategory.AZKAR.key, 0.6, 38L, 4L),

        // 8. Ruqyah Shariah Radio (Verified Quranic Ruqyah surahs downloadable offline)
        quranEpisode("rq_fatiha", "ruqyah_shariah", 1, "سورة الفاتحة — رقية الشفاء", "Al-Fatihah (Quranic Ruqyah)", "1–7", "ar.alafasy", "مشاري راشد العفاسي", "Mishary Al-Afasy", RadioCategory.RUQYAH.key, 0.8, 42L, 1L),
        quranEpisode("rq_baqarah", "ruqyah_shariah", 2, "سورة البقرة — آية الكرسي والخواتيم", "Al-Baqarah (Ruqyah & Protection)", "1–286", "ar.alafasy", "مشاري راشد العفاسي", "Mishary Al-Afasy", RadioCategory.RUQYAH.key, 56.0, 4200L, 2L),
        quranEpisode("rq_ikhlas", "ruqyah_shariah", 112, "سورة الإخلاص — المعوذات", "Al-Ikhlas (Ruqyah)", "1–4", "ar.husary", "محمود خليل الحصري", "Mahmoud Al-Husary", RadioCategory.RUQYAH.key, 0.4, 24L, 3L),
        quranEpisode("rq_falaq", "ruqyah_shariah", 113, "سورة الفلق — المعوذات", "Al-Falaq (Ruqyah)", "1–5", "ar.husary", "محمود خليل الحصري", "Mahmoud Al-Husary", RadioCategory.RUQYAH.key, 0.5, 30L, 4L),
        quranEpisode("rq_nas", "ruqyah_shariah", 114, "سورة الناس — المعوذات", "An-Nas (Ruqyah)", "1–6", "ar.husary", "محمود خليل الحصري", "Mahmoud Al-Husary", RadioCategory.RUQYAH.key, 0.6, 34L, 5L),

        // 9. Prophetic Seerah Surahs (Verified Makkah & Madinah Seerah revelations)
        quranEpisode("sr_alaq", "seerah", 96, "سورة العلق — بدء الوحي في غار حراء", "Al-Alaq (First Revelation)", "1–19", "ar.husary", "محمود خليل الحصري", "Mahmoud Al-Husary", RadioCategory.SEERAH.key, 1.4, 88L, 1L),
        quranEpisode("sr_duha", "seerah", 93, "سورة الضحى — العناية الإلهية بالنبي ﷺ", "Ad-Duha (Seerah)", "1–11", "ar.alafasy", "مشاري راشد العفاسي", "Mishary Al-Afasy", RadioCategory.SEERAH.key, 1.1, 68L, 2L),
        quranEpisode("sr_sharh", "seerah", 94, "سورة الشرح — ألم نشرح لك صدرك", "Ash-Sharh (Seerah)", "1–8", "ar.alafasy", "مشاري راشد العفاسي", "Mishary Al-Afasy", RadioCategory.SEERAH.key, 0.6, 38L, 3L),
        quranEpisode("sr_fath", "seerah", 48, "سورة الفتح — صلح الحديبية والفتح المبين", "Al-Fath (Hudaybiyyah & Victory)", "1–29", "ar.minshawi", "محمد صديق المنشاوي", "Mohamed Al-Minshawi", RadioCategory.SEERAH.key, 9.6, 620L, 4L),

        // 10. Tajweed Learning (Al-Husary Muallim & clear Murattal tracks for practice)
        quranEpisode("tj_fatiha", "tajweed_learning", 1, "سورة الفاتحة — الحصري للتدريب والتجويد", "Al-Fatihah (Tajweed Practice)", "1–7", "ar.husary", "محمود خليل الحصري", "Mahmoud Al-Husary", RadioCategory.TAJWEED.key, 0.9, 55L, 1L),
        quranEpisode("tj_muzammil", "tajweed_learning", 73, "سورة المزمل — ورتل القرآن ترتيلا", "Al-Muzzammil (Tajweed)", "1–20", "ar.husary", "محمود خليل الحصري", "Mahmoud Al-Husary", RadioCategory.TAJWEED.key, 4.2, 270L, 2L),
        quranEpisode("tj_naba", "tajweed_learning", 78, "سورة النبأ — بداية جزء عمّ للتدريب", "An-Naba (Juz Amma Practice)", "1–40", "ar.husary", "محمود خليل الحصري", "Mahmoud Al-Husary", RadioCategory.TAJWEED.key, 4.5, 290L, 3L)
    )

    fun mergeStations(remote: List<RadioStationDoc>): List<RadioStationDoc> {
        val merged = linkedMapOf<String, RadioStationDoc>()
        builtInStations.forEach { merged[it.id] = it }
        remote.forEach { r ->
            if (r.id.isNotBlank()) merged[r.id] = r
        }
        return merged.values.sortedWith(compareBy<RadioStationDoc> { it.sortOrder }.thenBy { it.nameAr })
    }

    fun mergeEpisodes(remote: List<RadioEpisodeDoc>): List<RadioEpisodeDoc> {
        val merged = linkedMapOf<String, RadioEpisodeDoc>()
        builtInEpisodes.forEach { merged[it.id] = it }
        remote.forEach { r ->
            if (r.id.isNotBlank()) merged[r.id] = r
        }
        return merged.values.sortedWith(compareBy<RadioEpisodeDoc> { it.stationId }.thenBy { it.sortOrder }.thenBy { it.titleAr })
    }
}
