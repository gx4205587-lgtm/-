package com.example.model

import androidx.annotation.Keep
import com.squareup.moshi.JsonClass

@Keep
@JsonClass(generateAdapter = true)
data class WorldCity(
    val id: String = "makkah",
    val countryCode: String = "SA",
    val countryAr: String = "السعودية",
    val countryEn: String = "Saudi Arabia",
    val regionAr: String = "منطقة مكة المكرمة",
    val regionEn: String = "Makkah Region",
    val nameAr: String = "مكة المكرمة",
    val nameEn: String = "Makkah",
    val latitude: Double = 21.4225,
    val longitude: Double = 39.8262,
    val timeZoneId: String = "Asia/Riyadh",
    val defaultMethodId: String = "makkah",
    val isCustomGps: Boolean = false,
    val elevationMeters: Double = 0.0,
    val zoneAr: String = "",
    val zoneEn: String = "",
    val districtAr: String = "",
    val districtEn: String = "",
    val defaultFajrOffset: Int = 0,
    val defaultSunriseOffset: Int = 0,
    val defaultDhuhrOffset: Int = 0,
    val defaultAsrOffset: Int = 0,
    val defaultMaghribOffset: Int = 0,
    val defaultIshaOffset: Int = 0,
    val enabled: Boolean = true
)

enum class HighLatitudeRule(
    val id: String,
    val nameAr: String,
    val nameEn: String,
    val aladhanId: Int
) {
    AUTO("auto", "تلقائي (موصى به)", "Auto (Recommended)", 3),
    ANGLE_BASED("angle_based", "الزاوية النسبية", "Angle-Based (Angle/60)", 3),
    MIDDLE_OF_NIGHT("middle_of_night", "منتصف الليل", "Middle of the Night", 1),
    ONE_SEVENTH("one_seventh", "سُبع الليل", "One-Seventh of Night", 2),
    NONE("none", "بدون تعديل", "None (Astronomical)", 0);

    companion object {
        fun fromId(id: String): HighLatitudeRule = entries.firstOrNull { it.id == id } ?: AUTO
    }
}

enum class PrayerSoundOption(
    val id: String,
    val nameAr: String,
    val nameEn: String
) {
    DEFAULT("default", "نغمة الإشعار الافتراضية", "Default Notification"),
    ALARM("alarm", "نغمة منبّه قوية", "Alarm Tone"),
    VIBRATE("vibrate", "اهتزاز فقط (صامت)", "Vibrate Only"),
    CUSTOM("custom", "نغمة مخصصة من الجهاز", "Custom System Tone");

    companion object {
        fun fromId(id: String): PrayerSoundOption = entries.firstOrNull { it.id == id } ?: DEFAULT
    }
}

enum class PrayerAlertMode(
    val id: String,
    val nameAr: String,
    val nameEn: String
) {
    SILENT("silent", "صامت (إشعار فقط)", "Silent (Banner Only)"),
    SHORT("short", "صوت تنبيه قصير", "Short Chime"),
    ADHAN("adhan", "أذان", "Full Adhan");

    companion object {
        fun fromId(id: String): PrayerAlertMode = entries.firstOrNull { it.id == id } ?: ADHAN
    }
}

enum class AdhanVoice(
    val id: String,
    val rawResName: String,
    val nameAr: String,
    val nameEn: String,
    val isFajrRecommended: Boolean = false,
    val fullRawResName: String = rawResName,
    val clipDurationSec: Int = 26
) {
    MAKKAH(
        id = "makkah",
        rawResName = "adhan_makkah",
        nameAr = "أذان مكة المكرمة (الشيخ علي ملا)",
        nameEn = "Makkah Adhan (Sheikh Ali Mullah)",
        fullRawResName = "adhan_makkah_full",
        clipDurationSec = 26
    ),
    MADINAH(
        id = "madinah",
        rawResName = "adhan_madinah",
        nameAr = "أذان المسجد النبوي (المدينة المنورة)",
        nameEn = "Madinah Adhan (Masjid an-Nabawi)",
        fullRawResName = "adhan_madinah_full",
        clipDurationSec = 26
    ),
    ALAFASY(
        id = "alafasy",
        rawResName = "adhan_alafasy",
        nameAr = "أذان الجمعة — الحرم المكي",
        nameEn = "Friday Adhan — Masjid al-Haram",
        fullRawResName = "adhan_friday_full",
        clipDurationSec = 26
    ),
    FAJR_SPECIAL(
        id = "fajr_special",
        rawResName = "adhan_fajr_special",
        nameAr = "أذان الفجر — الحرم المكي (مستقل)",
        nameEn = "Fajr Adhan — Makkah (Independent)",
        isFajrRecommended = true,
        fullRawResName = "adhan_fajr_full",
        clipDurationSec = 26
    ),
    SHORT_TONE(
        id = "short_tone",
        rawResName = "adhan_short_tone",
        nameAr = "تنبيه قصير",
        nameEn = "Short Alert Chime",
        fullRawResName = "adhan_short_tone",
        clipDurationSec = 1
    ),
    CUSTOM(
        id = "custom",
        rawResName = "",
        nameAr = "ملف صوتي من الجهاز",
        nameEn = "Custom Local Audio File",
        fullRawResName = "",
        clipDurationSec = 0
    );

    companion object {
        val standardVoices: List<AdhanVoice> = listOf(MAKKAH, MADINAH, ALAFASY, CUSTOM)
        val fajrVoices: List<AdhanVoice> = listOf(FAJR_SPECIAL, MAKKAH, MADINAH, ALAFASY, CUSTOM)
        val builtInVoices: List<AdhanVoice> = listOf(MAKKAH, MADINAH, ALAFASY, FAJR_SPECIAL, SHORT_TONE)
        fun fromId(id: String): AdhanVoice = entries.firstOrNull { it.id == id } ?: MAKKAH
    }
}

@Keep
data class ScheduledPrayerAlert(
    val prayerKey: String,
    val triggerAtMillis: Long,
    val displayTime24: String,
    val isTomorrow: Boolean,
    val mode: PrayerAlertMode,
    val voice: AdhanVoice,
    val preAlertTriggerMillis: Long? = null,
    val usesExactAlarm: Boolean = true
)

@Keep
@JsonClass(generateAdapter = true)
data class CityPrayerSettings(
    val calcMethodId: String = "makkah",
    val asrMadhabId: String = "shafi",
    val highLatRuleId: String = "auto",
    val use24Hour: Boolean = true,
    // Per-prayer manual minute adjustment offsets (-30..+30)
    val fajrOffset: Int = 0,
    val sunriseOffset: Int = 0,
    val dhuhrOffset: Int = 0,
    val asrOffset: Int = 0,
    val maghribOffset: Int = 0,
    val ishaOffset: Int = 0,
    // Adhan toggles per prayer
    val fajrAdhan: Boolean = true,
    val dhuhrAdhan: Boolean = true,
    val asrAdhan: Boolean = true,
    val maghribAdhan: Boolean = true,
    val ishaAdhan: Boolean = true,
    // Pre-prayer alert minutes before Adhan (0 = disabled, 5, 10, 15)
    val preAlertMinutes: Int = 10,
    // Iqama alert settings
    val iqamaEnabled: Boolean = false,
    val iqamaFajrMin: Int = 20,
    val iqamaDhuhrMin: Int = 15,
    val iqamaAsrMin: Int = 15,
    val iqamaMaghribMin: Int = 10,
    val iqamaIshaMin: Int = 15,
    // Legacy customizable alert sound (retained for backward compatibility)
    val soundOptionId: String = "default",
    val customSoundUri: String = "",
    // Offline Adhan Notification Suite settings
    val alertModeId: String = "adhan",
    val adhanVoiceId: String = "makkah",
    val useSeparateFajrSound: Boolean = true,
    val fajrVoiceId: String = "fajr_special",
    val customFajrSoundUri: String = "",
    val fajrAlertModeId: String = "",
    val dhuhrAlertModeId: String = "",
    val asrAlertModeId: String = "",
    val maghribAlertModeId: String = "",
    val ishaAlertModeId: String = "",
    val useAlarmStream: Boolean = true,
    // Optional approved custom twilight angle overrides (null = use method default)
    val customFajrAngle: Double? = null,
    val customIshaAngle: Double? = null,
    // Optional sea-level horizon dip correction (false by default so inland valleys match Umm al-Qura/Aladhan)
    val useElevationAdjustment: Boolean = false
) {
    fun effectiveFajrAngle(defaultAngle: Double): Double =
        customFajrAngle?.takeIf { it.isFinite() }?.coerceIn(10.0, 25.0) ?: defaultAngle

    fun effectiveIshaAngle(): Double? =
        customIshaAngle?.takeIf { it.isFinite() }?.coerceIn(10.0, 25.0)

    fun isPrayerEnabled(key: String): Boolean = when (key) {
        "fajr" -> fajrAdhan
        "dhuhr" -> dhuhrAdhan
        "asr" -> asrAdhan
        "maghrib" -> maghribAdhan
        "isha" -> ishaAdhan
        else -> false
    }

    fun rawAlertModeFor(key: String): String = when (key) {
        "fajr" -> fajrAlertModeId
        "dhuhr" -> dhuhrAlertModeId
        "asr" -> asrAlertModeId
        "maghrib" -> maghribAlertModeId
        "isha" -> ishaAlertModeId
        else -> ""
    }

    fun effectiveAlertMode(key: String): PrayerAlertMode {
        val override = rawAlertModeFor(key)
        return PrayerAlertMode.fromId(override.ifBlank { alertModeId })
    }

    fun withPrayerAlertMode(key: String, modeId: String): CityPrayerSettings = when (key) {
        "fajr" -> copy(fajrAlertModeId = modeId)
        "dhuhr" -> copy(dhuhrAlertModeId = modeId)
        "asr" -> copy(asrAlertModeId = modeId)
        "maghrib" -> copy(maghribAlertModeId = modeId)
        "isha" -> copy(ishaAlertModeId = modeId)
        else -> this
    }

    fun effectiveVoice(key: String): AdhanVoice {
        val mode = effectiveAlertMode(key)
        if (mode == PrayerAlertMode.SHORT) return AdhanVoice.SHORT_TONE
        return if (key == "fajr" && useSeparateFajrSound) {
            AdhanVoice.fromId(fajrVoiceId)
        } else {
            AdhanVoice.fromId(adhanVoiceId)
        }
    }

    fun effectiveCustomUri(key: String): String =
        if (key == "fajr" && useSeparateFajrSound) customFajrSoundUri.ifBlank { customSoundUri }
        else customSoundUri

    fun iqamaMinutesFor(key: String): Int = when (key) {
        "fajr" -> iqamaFajrMin
        "dhuhr" -> iqamaDhuhrMin
        "asr" -> iqamaAsrMin
        "maghrib" -> iqamaMaghribMin
        "isha" -> iqamaIshaMin
        else -> 15
    }

    fun withPrayerEnabled(key: String, enabled: Boolean): CityPrayerSettings = when (key) {
        "fajr" -> copy(fajrAdhan = enabled)
        "dhuhr" -> copy(dhuhrAdhan = enabled)
        "asr" -> copy(asrAdhan = enabled)
        "maghrib" -> copy(maghribAdhan = enabled)
        "isha" -> copy(ishaAdhan = enabled)
        else -> this
    }

    fun offsetFor(key: String): Int = when (key) {
        "fajr" -> fajrOffset
        "sunrise" -> sunriseOffset
        "dhuhr" -> dhuhrOffset
        "asr" -> asrOffset
        "maghrib" -> maghribOffset
        "isha" -> ishaOffset
        else -> 0
    }

    fun withOffset(key: String, value: Int): CityPrayerSettings {
        val clamped = value.coerceIn(-30, 30)
        return when (key) {
            "fajr" -> copy(fajrOffset = clamped)
            "sunrise" -> copy(sunriseOffset = clamped)
            "dhuhr" -> copy(dhuhrOffset = clamped)
            "asr" -> copy(asrOffset = clamped)
            "maghrib" -> copy(maghribOffset = clamped)
            "isha" -> copy(ishaOffset = clamped)
            else -> this
        }
    }

    fun withIqamaMinutes(key: String, value: Int): CityPrayerSettings {
        val clamped = value.coerceIn(1, 60)
        return when (key) {
            "fajr" -> copy(iqamaFajrMin = clamped)
            "dhuhr" -> copy(iqamaDhuhrMin = clamped)
            "asr" -> copy(iqamaAsrMin = clamped)
            "maghrib" -> copy(iqamaMaghribMin = clamped)
            "isha" -> copy(iqamaIshaMin = clamped)
            else -> this
        }
    }

    companion object {
        fun forCity(city: WorldCity): CityPrayerSettings = CityPrayerSettings(
            calcMethodId = city.defaultMethodId.ifBlank { "mwl" },
            asrMadhabId = if (city.countryCode in setOf("PK", "IN", "BD", "AF")) "hanafi" else "shafi",
            highLatRuleId = "auto",
            fajrOffset = city.defaultFajrOffset.coerceIn(-30, 30),
            sunriseOffset = city.defaultSunriseOffset.coerceIn(-30, 30),
            dhuhrOffset = city.defaultDhuhrOffset.coerceIn(-30, 30),
            asrOffset = city.defaultAsrOffset.coerceIn(-30, 30),
            maghribOffset = city.defaultMaghribOffset.coerceIn(-30, 30),
            ishaOffset = city.defaultIshaOffset.coerceIn(-30, 30)
        )
    }
}

@Keep
data class NextPrayerCountdown(
    val prayerKey: String,
    val prayerTime24: String,
    val remainingSeconds: Long,
    val formattedHms: String,
    val isTomorrow: Boolean,
    val isHighLatAdjusted: Boolean = false
)

@Keep
@JsonClass(generateAdapter = true)
data class PrayerDaySchedule(
    val dayOfMonth: Int,
    val weekdayAr: String,
    val weekdayEn: String,
    val gregorianShort: String,
    val hijriDay: String,
    val hijriMonthAr: String,
    val hijriMonthEn: String,
    val fajr: String,
    val sunrise: String,
    val dhuhr: String,
    val asr: String,
    val maghrib: String,
    val isha: String,
    val isToday: Boolean,
    val isDstActive: Boolean,
    val utcOffsetLabel: String,
    val gregorianIso: String = ""
)

@Keep
@JsonClass(generateAdapter = true)
data class PrayerScheduleCachePayload(
    val cityId: String,
    val cityNameAr: String,
    val cityNameEn: String,
    val timeZoneId: String,
    val methodId: String,
    val settingsSignature: String,
    val generatedAtMillis: Long,
    val startIsoDate: String,
    val days: List<PrayerDaySchedule>
)

@Keep
data class CountryOption(
    val code: String,
    val nameAr: String,
    val nameEn: String,
    val cityCount: Int
)
