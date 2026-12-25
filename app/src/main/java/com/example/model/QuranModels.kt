package com.example.model

import androidx.annotation.Keep

@Keep
data class SurahInfo(
    val number: Int,
    val nameAr: String,
    val nameEn: String,
    val englishTranslation: String,
    val revelationType: String,
    val numberOfAyahs: Int
)

@Keep
data class AyahDetail(
    val globalNumber: Int,
    val numberInSurah: Int,
    val surahNumber: Int,
    val surahNameAr: String,
    val surahNameEn: String,
    val textUthmani: String,
    val tafsirText: String,
    val translationText: String,
    val juz: Int,
    val hizbQuarter: Int,
    val page: Int,
    val hasSajda: Boolean = false
)

@Keep
data class SearchMatch(
    val globalNumber: Int,
    val numberInSurah: Int,
    val surahNumber: Int,
    val surahNameAr: String,
    val surahNameEn: String,
    val text: String
)

@Keep
data class EditionOption(
    val id: String,
    val nameAr: String,
    val nameEn: String,
    val subtitle: String = "",
    val riwayah: String = "حفص عن عاصم",
    val sourceUrl: String = "",
    val photoUrl: String = "",
    val licenseInfo: String = "Islamic Network / Tanzil",
    val verified: Boolean = true,
    val bitrate: Long = 128L,
    val lowQualityUrl: String = "",
    val mediumQualityUrl: String = "",
    val highQualityUrl: String = "",
    val lowBitrate: Int = 0,
    val mediumBitrate: Int = 0,
    val highBitrate: Int = 0,
    val audioFormat: String = "mp3"
)

@Keep
data class AudioQueueItem(
    val surahNumber: Int,
    val surahTitleAr: String,
    val surahTitleEn: String,
    val reciterEdition: String,
    val reciterNameAr: String,
    val reciterNameEn: String,
    val riwayah: String = "حفص عن عاصم",
    val sourceUrlTemplate: String = "",
    val ayahNumber: Int? = null,
    val globalAyahNumber: Int? = null
)

@Keep
data class QuranRadioStation(
    val id: String,
    val nameAr: String,
    val nameEn: String,
    val streamUrl: String,
    val category: String = "general"
)

object AudioUrlResolver {
    private const val DEFAULT_SURAH_CDN = "https://cdn.islamic.network/quran/audio-surah/128"
    private const val FALLBACK_SURAH_CDN_64 = "https://cdn.islamic.network/quran/audio-surah/64"
    private const val DEFAULT_AYAH_CDN = "https://cdn.islamic.network/quran/audio/128"

    // Verified QuranicAudio mirror folders (001.mp3..114.mp3, reliable HTTP Range & full 114 surahs)
    private val quranicAudioFolders = mapOf(
        "ar.alafasy" to "mishaari_raashid_al_3afaasee",
        "ar.abdurrahmaansudais" to "abdurrahmaan_as-sudays",
        "ar.husary" to "mahmood_khaleel_al-husaree_iza3a",
        "ar.minshawi" to "muhammad_siddeeq_al-minshaawee",
        "ar.abdulbasitmurattal" to "abdul_basit_murattal",
        "ar.mahermuaiqly" to "maher_almu3aiqly/year1440",
        "ar.saoodshuraym" to "sa3ood_al-shuraym",
        "ar.ahmedajamy" to "ahmed_ibn_3ali_al-3ajamy",
        "ar.shaatree" to "abu_bakr_ash-shatri_tarawee7",
        "ar.hudhaify" to "huthayfi",
        "ar.muhammadjibreel" to "muhammad_jibreel/complete"
    )

    // Verified primary/backup MP3Quran templates (used when QuranicAudio folder is unavailable or as failover)
    private val primaryOverrides = mapOf(
        "ar.husarymujawwad" to "https://server13.mp3quran.net/husr/Almusshaf-Al-Mojawwad/{surah3}.mp3"
    )

    private val backupTemplates = mapOf(
        "ar.mahermuaiqly" to listOf("https://server12.mp3quran.net/maher/{surah3}.mp3"),
        "ar.husarymujawwad" to listOf("https://server13.mp3quran.net/husr/Almusshaf-Al-Mojawwad/{surah3}.mp3")
    )

    fun resolveSurahUrl(editionId: String, surahNumber: Int, customTemplate: String = ""): String =
        resolveSurahUrlCandidates(editionId, surahNumber, customTemplate).first()

    fun resolveSurahUrlCandidates(
        editionId: String,
        surahNumber: Int,
        customTemplate: String = ""
    ): List<String> {
        val safeSurah = surahNumber.coerceIn(1, 114)
        val surah3 = "%03d".format(safeSurah)
        val candidates = linkedSetOf<String>()

        val trimmed = customTemplate.trim()
        if (trimmed.isNotEmpty() && trimmed.startsWith("https://", ignoreCase = true)) {
            val resolved = when {
                trimmed.contains("{surah3}") -> trimmed.replace("{surah3}", surah3)
                trimmed.contains("{surah}") -> trimmed.replace("{surah}", safeSurah.toString())
                trimmed.endsWith(".mp3", ignoreCase = true) ||
                    trimmed.endsWith(".m4a", ignoreCase = true) ||
                    trimmed.endsWith(".aac", ignoreCase = true) ||
                    trimmed.endsWith(".ogg", ignoreCase = true) -> trimmed
                else -> "${trimmed.trimEnd('/')}/$surah3.mp3"
            }
            candidates.add(resolved)
        }

        primaryOverrides[editionId]?.let { tpl ->
            candidates.add(tpl.replace("{surah3}", surah3).replace("{surah}", safeSurah.toString()))
        }

        quranicAudioFolders[editionId]?.let { folder ->
            candidates.add("https://download.quranicaudio.com/quran/$folder/$surah3.mp3")
        }

        backupTemplates[editionId]?.forEach { tpl ->
            candidates.add(tpl.replace("{surah3}", surah3).replace("{surah}", safeSurah.toString()))
        }

        candidates.add("$DEFAULT_SURAH_CDN/$editionId/$safeSurah.mp3")
        candidates.add("$FALLBACK_SURAH_CDN_64/$editionId/$safeSurah.mp3")
        return candidates.toList()
    }

    /**
     * Returns backup mirror URLs for live radio streams (e.g. qurango.net <-> backup.qurango.net)
     * so playback recovers automatically when a primary radio relay returns 502/timeout.
     */
    fun resolveBackupRadioUrls(streamUrl: String): List<String> {
        val normalized = normalizeHttpsStreamUrl(streamUrl) ?: return emptyList()
        val backups = linkedSetOf<String>()
        when {
            normalized.contains("://qurango.net/", ignoreCase = true) -> {
                backups.add(normalized.replace("://qurango.net/", "://backup.qurango.net/", ignoreCase = true))
            }
            normalized.contains("://backup.qurango.net/", ignoreCase = true) -> {
                backups.add(normalized.replace("://backup.qurango.net/", "://qurango.net/", ignoreCase = true))
            }
        }
        backups.remove(normalized)
        return backups.toList()
    }

    /**
     * Detects continuous live broadcast / playlist URLs that must NEVER be queued as MP3 downloads.
     */
    fun isLiveStreamUrl(rawUrl: String): Boolean {
        val u = rawUrl.trim().lowercase()
        if (u.isBlank()) return false
        return u.contains("stream.radiojar.com") ||
            u.contains("qurango.net/radio/") ||
            u.contains(".m3u8") ||
            u.contains(".pls") ||
            u.contains("/live") && !u.endsWith(".mp3") && !u.endsWith(".m4a")
    }

    fun resolveAyahUrl(editionId: String, globalAyahNumber: Int): String =
        "$DEFAULT_AYAH_CDN/$editionId/$globalAyahNumber.mp3"

    fun normalizeHttpsStreamUrl(rawUrl: String): String? {
        val clean = rawUrl.trim()
        if (clean.isBlank()) return null
        val upgraded = if (clean.startsWith("http://", ignoreCase = true)) {
            "https://" + clean.substring(7)
        } else clean
        return upgraded.takeIf { it.startsWith("https://", ignoreCase = true) && !it.contains(" ") }
    }

    fun formatBytes(bytes: Long): String {
        if (bytes < 1024L) return "$bytes B"
        val kb = bytes / 1024.0
        if (kb < 1024.0) return "%.0f KB".format(kb)
        val mb = kb / 1024.0
        if (mb < 1024.0) return "%.1f MB".format(mb)
        return "%.2f GB".format(mb / 1024.0)
    }

    fun isSafeHttpsUrl(url: String): Boolean {
        val t = url.trim()
        return t.isEmpty() || (t.startsWith("https://", ignoreCase = true) && !t.contains(" "))
    }
}

@Keep
data class PrayerTimesData(
    val fajr: String,
    val sunrise: String,
    val dhuhr: String,
    val asr: String,
    val maghrib: String,
    val isha: String,
    val hijriDay: String,
    val hijriMonthAr: String,
    val hijriMonthEn: String,
    val hijriYear: String,
    val gregorianDate: String,
    val cityLabelAr: String,
    val cityLabelEn: String,
    val latitude: Double,
    val longitude: Double,
    val usesFallbackLocation: Boolean = false,
    val cityId: String = "makkah",
    val countryAr: String = "",
    val countryEn: String = "",
    val regionAr: String = "",
    val regionEn: String = "",
    val timeZoneId: String = "Asia/Riyadh",
    val utcOffsetLabel: String = "UTC+3",
    val isDstActive: Boolean = false,
    val methodId: String = "makkah",
    val methodNameAr: String = "أم القرى (مكة)",
    val methodNameEn: String = "Umm al-Qura (Makkah)",
    val madhabId: String = "shafi",
    val highLatRuleId: String = "auto",
    val isHighLatAdjusted: Boolean = false,
    val isOfflineCalculated: Boolean = true,
    val elevationMeters: Double = 0.0,
    val zoneAr: String = "",
    val zoneEn: String = "",
    val districtAr: String = "",
    val districtEn: String = "",
    val tomorrowFajr: String = "",
    val effectiveFajrAngle: Double = 18.5,
    val effectiveIshaAngle: Double? = null,
    val usedElevationDip: Boolean = false,
    val cacheAgeLabel: String = ""
)

@Keep
data class CityPreset(
    val id: String,
    val nameAr: String,
    val nameEn: String,
    val latitude: Double,
    val longitude: Double
)

@Keep
data class QuizQuestion(
    val surahNumber: Int,
    val surahNameAr: String,
    val promptAyah: String,
    val correctAnswer: String,
    val options: List<String>,
    val ayahNumberPrompt: Int
)

enum class AudioRepeatMode {
    NONE,
    REPEAT_AYAH,
    REPEAT_SURAH,
    REPEAT_QUEUE
}

object AuthenticEditions {
    val defaultReciters = listOf(
        EditionOption("ar.alafasy", "مشاري راشد العفاسي", "Mishary Alafasy", "مرتل", "حفص عن عاصم", licenseInfo = "Islamic Network / Al-Quran Cloud"),
        EditionOption("ar.abdurrahmaansudais", "عبدالرحمن السديس", "Abdulrahman Al-Sudais", "مرتل", "حفص عن عاصم", licenseInfo = "Islamic Network / Al-Quran Cloud"),
        EditionOption("ar.husary", "محمود خليل الحصري", "Mahmoud Al-Husary", "مرتل", "حفص عن عاصم", licenseInfo = "Islamic Network / Al-Quran Cloud"),
        EditionOption("ar.minshawi", "محمد صديق المنشاوي", "Mohamed Al-Minshawi", "مرتل", "حفص عن عاصم", licenseInfo = "Islamic Network / Al-Quran Cloud"),
        EditionOption("ar.abdulbasitmurattal", "عبدالباسط عبدالصمد", "Abdul Basit", "مرتل", "حفص عن عاصم", licenseInfo = "Islamic Network / Al-Quran Cloud"),
        EditionOption("ar.mahermuaiqly", "ماهر المعيقلي", "Maher Al-Muaiqly", "مرتل", "حفص عن عاصم", licenseInfo = "Islamic Network / Al-Quran Cloud"),
        EditionOption("ar.saoodshuraym", "سعود الشريم", "Saud Al-Shuraim", "مرتل", "حفص عن عاصم", licenseInfo = "Islamic Network / Al-Quran Cloud"),
        EditionOption("ar.ahmedajamy", "أحمد بن علي العجمي", "Ahmed Al-Ajamy", "مرتل", "حفص عن عاصم", licenseInfo = "Islamic Network / Al-Quran Cloud"),
        EditionOption("ar.shaatree", "أبو بكر الشاطري", "Abu Bakr Al-Shatri", "مرتل", "حفص عن عاصم", licenseInfo = "Islamic Network / Al-Quran Cloud"),
        EditionOption("ar.hudhaify", "علي بن عبدالرحمن الحذيفي", "Ali Al-Hudhaify", "مرتل", "حفص عن عاصم", licenseInfo = "Islamic Network / Al-Quran Cloud"),
        EditionOption("ar.muhammadjibreel", "محمد جبريل", "Muhammad Jibreel", "مرتل", "حفص عن عاصم", licenseInfo = "QuranicAudio / Islamic Network"),
        EditionOption("ar.husarymujawwad", "محمود خليل الحصري (مجود)", "Al-Husary (Mujawwad)", "مجود", "حفص عن عاصم", licenseInfo = "QuranicAudio / Islamic Network")
    )

    val defaultRadios = listOf(
        QuranRadioStation("saudi", "إذاعة القرآن الكريم من السعودية", "Quran Radio Saudi Arabia", "https://stream.radiojar.com/0tpy1h0kxtzuv", "official"),
        QuranRadioStation("cairo", "إذاعة القرآن الكريم من القاهرة", "Quran Radio Cairo", "https://stream.radiojar.com/8s5u5tpdtwzuv", "official"),
        QuranRadioStation("tarateel", "تراتيل قصيرة متميزة", "Short Distinguished Recitations", "https://qurango.net/radio/tarateel", "general"),
        QuranRadioStation("husary", "إذاعة محمود خليل الحصري", "Mahmoud Al-Husary Radio", "https://qurango.net/radio/mahmoud_khalil_alhussary", "reciter"),
        QuranRadioStation("husary_moj", "إذاعة الحصري - مجود", "Al-Husary Mujawwad Radio", "https://qurango.net/radio/mahmoud_khalil_alhussary_mojawwad", "reciter"),
        QuranRadioStation("husary_warsh", "إذاعة الحصري - ورش عن نافع", "Al-Husary Warsh Radio", "https://backup.qurango.net/radio/mahmoud_khalil_alhussary_warsh", "reciter"),
        QuranRadioStation("minshawi", "إذاعة محمد صديق المنشاوي", "Mohamed Al-Minshawi Radio", "https://qurango.net/radio/mohammed_siddiq_alminshawi", "reciter"),
        QuranRadioStation("minshawi_moj", "إذاعة المنشاوي - مجود", "Al-Minshawi Mujawwad Radio", "https://qurango.net/radio/mohammed_siddiq_alminshawi_mojawwad", "reciter")
    )

    val tafsirEditions = listOf(
        EditionOption("ar.muyassar", "التفسير الميسر", "Al-Muyassar", "مجمع الملك فهد لطباعة المصحف الشريف", sourceUrl = "https://api.alquran.cloud/v1/quran/ar.muyassar", licenseInfo = "King Fahd Complex / AlQuran.cloud"),
        EditionOption("ar.jalalayn", "تفسير الجلالين", "Al-Jalalayn", "جلال الدين المحلي وجلال الدين السيوطي", sourceUrl = "https://api.alquran.cloud/v1/quran/ar.jalalayn", licenseInfo = "Tanzil / AlQuran.cloud"),
        EditionOption("ar.qurtubi", "تفسير القرطبي", "Al-Qurtubi", "الجامع لأحكام القرآن", sourceUrl = "https://api.alquran.cloud/v1/quran/ar.qurtubi", licenseInfo = "AlQuran.cloud Verified Edition"),
        EditionOption("ar.baghawi", "تفسير البغوي", "Al-Baghawi", "معالم التنزيل", sourceUrl = "https://api.alquran.cloud/v1/quran/ar.baghawi", licenseInfo = "AlQuran.cloud Verified Edition"),
        EditionOption("ar.waseet", "التفسير الوسيط", "Al-Waseet", "د. محمد سيد طنطاوي", sourceUrl = "https://api.alquran.cloud/v1/quran/ar.waseet", licenseInfo = "AlQuran.cloud Verified Edition"),
        EditionOption("ar.miqbas", "تنوير المقباس (معاني الكلمات)", "Tanwir al-Miqbas", "منسوب لابن عباس — معاني وغريب القرآن", sourceUrl = "https://api.alquran.cloud/v1/quran/ar.miqbas", licenseInfo = "AlQuran.cloud Verified Edition")
    )

    val translationEditions = listOf(
        EditionOption("en.sahih", "الإنجليزية (صحيح إنترناشيونال)", "English (Sahih International)", "Saheeh International", sourceUrl = "https://api.alquran.cloud/v1/quran/en.sahih", licenseInfo = "Tanzil / AlQuran.cloud"),
        EditionOption("en.pickthall", "الإنجليزية (بيكثال)", "English (Pickthall)", "Mohammed Marmaduke Pickthall", sourceUrl = "https://api.alquran.cloud/v1/quran/en.pickthall", licenseInfo = "Tanzil / AlQuran.cloud"),
        EditionOption("fr.hamidullah", "الفرنسية (حميد الله)", "French (Hamidullah)", "Muhammad Hamidullah", sourceUrl = "https://api.alquran.cloud/v1/quran/fr.hamidullah", licenseInfo = "Tanzil / AlQuran.cloud"),
        EditionOption("tr.diyanet", "التركية (ديانت)", "Turkish (Diyanet)", "Diyanet İşleri Başkanlığı", sourceUrl = "https://api.alquran.cloud/v1/quran/tr.diyanet", licenseInfo = "Tanzil / AlQuran.cloud"),
        EditionOption("ur.jalandhry", "الأردية (جالندھری)", "Urdu (Jalandhry)", "Fateh Muhammad Jalandhry", sourceUrl = "https://api.alquran.cloud/v1/quran/ur.jalandhry", licenseInfo = "Tanzil / AlQuran.cloud"),
        EditionOption("id.indonesian", "الإندونيسية (وزارة الشؤون الدينية)", "Indonesian (Kemenag)", "Indonesian Ministry of Religious Affairs", sourceUrl = "https://api.alquran.cloud/v1/quran/id.indonesian", licenseInfo = "Tanzil / AlQuran.cloud"),
        EditionOption("es.cortes", "الإسبانية (كورتيس)", "Spanish (Julio Cortes)", "Julio Cortes", sourceUrl = "https://api.alquran.cloud/v1/quran/es.cortes", licenseInfo = "Tanzil / AlQuran.cloud"),
        EditionOption("de.aburida", "الألمانية (أبو رضا)", "German (Abu Rida)", "Abu Rida Muhammad ibn Ahmad ibn Rassoul", sourceUrl = "https://api.alquran.cloud/v1/quran/de.aburida", licenseInfo = "Tanzil / AlQuran.cloud")
    )

    val cityPresets = listOf(
        CityPreset("makkah", "مكة المكرمة", "Makkah", 21.4225, 39.8262),
        CityPreset("madinah", "المدينة المنورة", "Madinah", 24.4672, 39.6111),
        CityPreset("riyadh", "الرياض", "Riyadh", 24.7136, 46.6753),
        CityPreset("cairo", "القاهرة", "Cairo", 30.0444, 31.2357),
        CityPreset("dubai", "دبي", "Dubai", 25.2048, 55.2708),
        CityPreset("amman", "عمّان", "Amman", 31.9454, 35.9284),
        CityPreset("istanbul", "إسطنبول", "Istanbul", 41.0082, 28.9784),
        CityPreset("london", "لندن", "London", 51.5072, -0.1276),
        CityPreset("new_york", "نيويورك", "New York", 40.7128, -74.0060)
    )
}

fun Int.toArabicDigits(): String {
    val arabicDigits = charArrayOf('٠', '١', '٢', '٣', '٤', '٥', '٦', '٧', '٨', '٩')
    return toString().map { ch ->
        if (ch in '0'..'9') arabicDigits[ch - '0'] else ch
    }.joinToString("")
}
