package com.example.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

const val BOOTSTRAP_ADMIN_EMAIL = "gx4205587@gmail.com"

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val email: String = "",
    val role: String = "user",
    val lastSurah: Long = 1L,
    val lastAyah: Long = 1L,
    val lastPage: Long = 1L,
    val dailyGoalPages: Long = 4L,
    val pagesReadToday: Long = 0L,
    val totalPagesRead: Long = 0L,
    val streakDays: Long = 0L,
    val khatmahTargetDays: Long = 30L,
    val khatmahCompletedJuz: List<Long> = emptyList(),
    val fontSizeSp: Long = 26L,
    val themeMode: String = "system",
    val language: String = "ar",
    val selectedReciterId: String = "ar.alafasy",
    val selectedTranslationId: String = "en.sahih",
    val selectedTafsirId: String = "ar.muyassar",
    val reminderEnabled: Boolean = false,
    val reminderHour: Long = 20L,
    val reminderMinute: Long = 0L,
    val tasbihTotal: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val hasAdminAccess: Boolean
        get() = role == "admin" || role == "editor" || role == "moderator" || email.equals(BOOTSTRAP_ADMIN_EMAIL, ignoreCase = true)
}

@Keep
@IgnoreExtraProperties
data class AdminAuditLogDoc(
    @DocumentId val id: String = "",
    val actorUid: String = "",
    val actorEmail: String = "",
    val action: String = "",
    val target: String = "",
    val section: String = "",
    val targetCollection: String = "",
    val targetDocId: String = "",
    val previousSnapshotJson: String = "",
    val canUndo: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class BookmarkDoc(
    @DocumentId val id: String = "",
    val userId: String = "",
    val surahNumber: Long = 1L,
    val surahNameAr: String = "",
    val surahNameEn: String = "",
    val ayahNumber: Long = 1L,
    val ayahText: String = "",
    val page: Long = 1L,
    val juz: Long = 1L,
    val note: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AzkarProgressDoc(
    @DocumentId val id: String = "",
    val userId: String = "",
    val category: String = "",
    val count: Long = 0L,
    val target: Long = 1L,
    val dateKey: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ReadingLogDoc(
    @DocumentId val id: String = "",
    val userId: String = "",
    val dateKey: String = "",
    val pagesRead: Long = 0L,
    val ayahsRead: Long = 0L,
    val minutesSpent: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class QuizResultDoc(
    @DocumentId val id: String = "",
    val userId: String = "",
    val surahNumber: Long = 0L,
    val surahNameAr: String = "",
    val score: Long = 0L,
    val totalQuestions: Long = 5L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ReciterDoc(
    @DocumentId val id: String = "",
    val nameAr: String = "",
    val nameEn: String = "",
    val style: String = "مرتل",
    val riwayah: String = "حفص عن عاصم",
    val editionId: String = "",
    val sourceUrl: String = "",
    val photoUrl: String = "",
    val licenseInfo: String = "Islamic Network / Tanzil (Licensed)",
    val verified: Boolean = true,
    val bitrate: Long = 128L,
    val active: Boolean = true,
    val lowQualityUrl: String = "",
    val mediumQualityUrl: String = "",
    val highQualityUrl: String = "",
    val lowBitrate: Long = 0L,
    val mediumBitrate: Long = 0L,
    val highBitrate: Long = 0L,
    val audioFormat: String = "mp3",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AnnouncementDoc(
    @DocumentId val id: String = "",
    val titleAr: String = "",
    val titleEn: String = "",
    val bodyAr: String = "",
    val bodyEn: String = "",
    val category: String = "general",
    val published: Boolean = true,
    val targetAudience: String = "all",
    val scheduledDate: String = "",
    val priority: String = "normal",
    val imageUrl: String = "",
    val targetSection: String = "home",
    val scheduledTime: String = "",
    val dedupeKey: String = "",
    val deliveryStatus: String = "sent",
    val cancelled: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AppConfigDoc(
    @DocumentId val id: String = "",
    val announcementAr: String = "",
    val announcementEn: String = "",
    val defaultReciterId: String = "ar.alafasy",
    val defaultTafsirId: String = "ar.muyassar",
    val maintenanceMode: Boolean = false,
    val enabledLanguages: List<String> = listOf("ar", "en"),
    val seasonMode: String = "auto",
    val manualSeasonKey: String = "",
    val ramadanStartDate: String = "",
    val ramadanEndDate: String = "",
    val ramadanConfirmed: Boolean = false,
    val imsakiyahApprovedMethodId: String = "",
    val imsakOffsetMinutes: Long = 10L,
    val imsakiyahMethodApproved: Boolean = false,
    val imsakiyahMethodNoteAr: String = "",
    val imsakiyahMethodNoteEn: String = "",
    val defaultPrayerMethodId: String = "makkah",
    val defaultAsrMadhabId: String = "shafi",
    val defaultHighLatRuleId: String = "auto",
    val defaultFajrOffset: Long = 0L,
    val defaultMaghribOffset: Long = 0L,
    val hijriDayOffset: Long = 0L,
    val adhanDefaultModeId: String = "adhan",
    val adhanDefaultVoiceId: String = "makkah",
    val adhanDefaultFajrVoiceId: String = "fajr_special",
    val adhanDefaultShortToneId: String = "short_tone",
    val adhanDefaultPreAlertMin: Long = 10L,
    val adhanDefaultEnabledPrayers: List<String> = listOf("fajr", "dhuhr", "asr", "maghrib", "isha"),
    val adhanAudioCatalogVersion: Long = 1L,
    val globalConfigVersion: Long = 1L,
    val lastPublishedBy: String = "",
    val weatherEnabled: Boolean = true,
    val weatherProvider: String = "open_meteo",
    val weatherRefreshMinutes: Long = 30L,
    val weatherProxyUrl: String = "",
    val weatherServerKeyConfigured: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CityDoc(
    @DocumentId val id: String = "",
    val nameAr: String = "",
    val nameEn: String = "",
    val countryAr: String = "",
    val countryEn: String = "",
    val countryCode: String = "",
    val regionAr: String = "",
    val regionEn: String = "",
    val latitude: Double = 0.0,
    val longitude: Double = 0.0,
    val timeZoneId: String = "",
    val defaultMethodId: String = "mwl",
    val source: String = "Open-Meteo Geocoding",
    val verified: Boolean = true,
    val elevationMeters: Double = 0.0,
    val zoneAr: String = "",
    val zoneEn: String = "",
    val districtAr: String = "",
    val districtEn: String = "",
    val defaultFajrOffset: Long = 0L,
    val defaultSunriseOffset: Long = 0L,
    val defaultDhuhrOffset: Long = 0L,
    val defaultAsrOffset: Long = 0L,
    val defaultMaghribOffset: Long = 0L,
    val defaultIshaOffset: Long = 0L,
    val enabled: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toWorldCity(): WorldCity = WorldCity(
        id = id.ifBlank { CityValidator.sanitizeCityId(countryCode, nameEn.ifBlank { nameAr }) },
        countryCode = countryCode.uppercase(java.util.Locale.US),
        countryAr = countryAr,
        countryEn = countryEn,
        regionAr = regionAr,
        regionEn = regionEn,
        nameAr = nameAr,
        nameEn = nameEn,
        latitude = latitude,
        longitude = longitude,
        timeZoneId = timeZoneId,
        defaultMethodId = if (defaultMethodId in CityValidator.VALID_CALC_METHODS) defaultMethodId else "mwl",
        isCustomGps = false,
        elevationMeters = elevationMeters.coerceIn(0.0, 9000.0),
        zoneAr = zoneAr,
        zoneEn = zoneEn,
        districtAr = districtAr,
        districtEn = districtEn,
        defaultFajrOffset = defaultFajrOffset.toInt().coerceIn(-30, 30),
        defaultSunriseOffset = defaultSunriseOffset.toInt().coerceIn(-30, 30),
        defaultDhuhrOffset = defaultDhuhrOffset.toInt().coerceIn(-30, 30),
        defaultAsrOffset = defaultAsrOffset.toInt().coerceIn(-30, 30),
        defaultMaghribOffset = defaultMaghribOffset.toInt().coerceIn(-30, 30),
        defaultIshaOffset = defaultIshaOffset.toInt().coerceIn(-30, 30),
        enabled = enabled
    )
}

object CityValidator {
    val VALID_CALC_METHODS = setOf(
        "makkah", "mwl", "egypt", "isna", "karachi", "dubai", "qatar", "kuwait",
        "jordan", "diyanet", "singapore", "algeria", "morocco", "tunisia", "uoif", "tehran"
    )
    private val COUNTRY_CODE_REGEX = Regex("^[A-Z]{2}$")
    private val IANA_TZ_REGEX = Regex("^(UTC|GMT|[A-Za-z_]+(/[A-Za-z0-9_+\\-]+)+)$")

    fun isValidCountryCode(code: String): Boolean = COUNTRY_CODE_REGEX.matches(code.trim().uppercase(java.util.Locale.US))
    fun isValidCoordinates(lat: Double, lng: Double): Boolean =
        lat.isFinite() && lng.isFinite() && lat in -90.0..90.0 && lng in -180.0..180.0
    fun isValidIanaTimeZone(tz: String): Boolean {
        val clean = tz.trim()
        return clean.length in 2..80 && IANA_TZ_REGEX.matches(clean)
    }

    fun sanitizeCityId(countryCode: String, nameEnOrSlug: String): String {
        val cc = countryCode.trim().lowercase(java.util.Locale.US).replace(Regex("[^a-z]"), "").take(2)
        val slug = nameEnOrSlug.trim().lowercase(java.util.Locale.US)
            .replace(Regex("[^a-z0-9]+"), "_")
            .trim('_')
            .take(64)
        val base = listOf(cc, slug).filter { it.isNotBlank() }.joinToString("_")
        return base.ifBlank { "city_${System.currentTimeMillis()}" }.take(120)
    }

    fun validate(city: WorldCity): String? {
        if (city.nameAr.isBlank() || city.nameAr.length > 120) return "Arabic city name is required (max 120 chars)."
        if (city.nameEn.isBlank() || city.nameEn.length > 120) return "English city name is required (max 120 chars)."
        if (city.countryAr.isBlank() || city.countryAr.length > 100) return "Arabic country name is required."
        if (city.countryEn.isBlank() || city.countryEn.length > 100) return "English country name is required."
        if (!isValidCountryCode(city.countryCode)) return "Country code must be 2 uppercase ISO letters (e.g., SA, EG, GB)."
        if (!isValidCoordinates(city.latitude, city.longitude)) return "Coordinates must be valid (lat -90..90, lng -180..180)."
        if (!isValidIanaTimeZone(city.timeZoneId)) return "Invalid IANA timezone (e.g., Asia/Riyadh, Europe/London)."
        if (city.defaultMethodId !in VALID_CALC_METHODS) return "Unsupported calculation method ID."
        return null
    }
}

