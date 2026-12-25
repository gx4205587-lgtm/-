package com.example.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp
import java.util.Locale
import kotlin.math.abs

enum class WeatherConditionKind {
    CLEAR,
    PARTLY_CLOUDY,
    CLOUDY,
    FOG,
    DRIZZLE,
    RAIN,
    HEAVY_RAIN,
    THUNDERSTORM,
    SNOW,
    WINDY
}

enum class WeatherAlertType(
    val id: String,
    val labelAr: String,
    val labelEn: String
) {
    HEAVY_RAIN("heavy_rain", "أمطار غزيرة", "Heavy Rain"),
    THUNDERSTORM("thunderstorm", "عواصف رعدية", "Thunderstorm"),
    STRONG_WIND("strong_wind", "رياح شديدة", "Strong Winds"),
    HEATWAVE("heatwave", "موجة حرارة مرتفعة", "Extreme Heatwave"),
    COLD_DROP("cold_drop", "انخفاض حاد في الحرارة", "Severe Cold Drop"),
    DUST_FOG("dust_fog", "ضباب كثيف / تدني الرؤية", "Dense Fog / Low Visibility"),
    OFFICIAL_ADVISORY("official_advisory", "تحذير جوي مرصود", "Observed Weather Advisory"),
    ADMIN_ADVISORY("admin_advisory", "تنبيه من إدارة التطبيق", "App Admin Advisory");

    companion object {
        val VALID_IDS: Set<String> = entries.map { it.id }.toSet()
        fun fromId(id: String?): WeatherAlertType = entries.firstOrNull { it.id == id } ?: ADMIN_ADVISORY
    }
}

enum class WeatherAlertSeverity(
    val id: String,
    val labelAr: String,
    val labelEn: String
) {
    LOW("low", "منخفض", "Low"),
    MODERATE("moderate", "متوسط", "Moderate"),
    HIGH("high", "مرتفع", "High"),
    SEVERE("severe", "خطير", "Severe");

    companion object {
        val VALID_IDS: Set<String> = entries.map { it.id }.toSet()
        fun fromId(id: String?): WeatherAlertSeverity = entries.firstOrNull { it.id == id } ?: MODERATE
    }
}

data class HourlyForecastPoint(
    val timeIso: String = "",
    val epochMs: Long = 0L,
    val tempC: Double = 0.0,
    val feelsLikeC: Double = 0.0,
    val humidityPct: Int = 0,
    val precipProbPct: Int = 0,
    val precipMm: Double = 0.0,
    val cloudCoverPct: Int = 0,
    val windSpeedKmh: Double = 0.0,
    val windDirectionDeg: Int = 0,
    val weatherCode: Int = 0
) {
    val hasStormRisk: Boolean
        get() = WeatherCodeInterpreter.isThunderstorm(weatherCode) ||
            WeatherCodeInterpreter.isHeavyRain(weatherCode, precipMm) ||
            windSpeedKmh >= 45.0
}

data class DailyForecastPoint(
    val dateIso: String = "",
    val tempMaxC: Double = 0.0,
    val tempMinC: Double = 0.0,
    val precipProbPct: Int = 0,
    val precipMm: Double = 0.0,
    val maxWindKmh: Double = 0.0,
    val weatherCode: Int = 0,
    val sunriseIso: String = "",
    val sunsetIso: String = ""
) {
    val hasStormRisk: Boolean
        get() = WeatherCodeInterpreter.isThunderstorm(weatherCode) ||
            precipMm >= 12.0 ||
            precipProbPct >= 75 ||
            maxWindKmh >= 45.0
}

data class WeatherForecastBundle(
    val cityId: String,
    val cityNameAr: String,
    val cityNameEn: String,
    val regionAr: String,
    val regionEn: String,
    val timeZoneId: String,
    val tempC: Double,
    val feelsLikeC: Double,
    val tempMaxC: Double,
    val tempMinC: Double,
    val humidityPct: Int,
    val windSpeedKmh: Double,
    val windDirectionDeg: Int,
    val precipProbPct: Int,
    val cloudCoverPct: Int,
    val weatherCode: Int,
    val isDay: Boolean,
    val sunriseIso: String,
    val sunsetIso: String,
    val updatedAtMs: Long,
    val providerName: String,
    val isFromCache: Boolean = false,
    val lastErrorMessage: String? = null,
    val hourly: List<HourlyForecastPoint> = emptyList(),
    val daily: List<DailyForecastPoint> = emptyList()
) {
    fun windDirectionLabel(isArabic: Boolean): String =
        WeatherCodeInterpreter.windDirectionLabel(windDirectionDeg, isArabic)

    fun conditionDescription(isArabic: Boolean): String =
        WeatherCodeInterpreter.describeCode(weatherCode, isArabic, isDay)

    fun conditionKind(): WeatherConditionKind =
        WeatherCodeInterpreter.kindForCode(weatherCode, windSpeedKmh)
}

data class WeatherAlertItem(
    val id: String,
    val type: WeatherAlertType,
    val severity: WeatherAlertSeverity,
    val titleAr: String,
    val titleEn: String,
    val messageAr: String,
    val messageEn: String,
    val sourceLabelAr: String,
    val sourceLabelEn: String,
    val isOfficial: Boolean,
    val regionCityId: String,
    val regionNameAr: String,
    val regionNameEn: String,
    val issuedAtMs: Long,
    val expiresAtMs: Long
) {
    fun isActiveAt(nowMs: Long = System.currentTimeMillis()): Boolean =
        expiresAtMs > nowMs && issuedAtMs <= nowMs + 60_000L

    fun dedupeKey(dateKey: String): String =
        "${id}_${regionCityId}_${type.id}_$dateKey"
}

@Keep
@IgnoreExtraProperties
data class WeatherAlertDoc(
    @DocumentId val id: String = "",
    val titleAr: String = "",
    val titleEn: String = "",
    val messageAr: String = "",
    val messageEn: String = "",
    val alertType: String = WeatherAlertType.ADMIN_ADVISORY.id,
    val severity: String = WeatherAlertSeverity.MODERATE.id,
    val regionCityId: String = "all",
    val regionNameAr: String = "كل المناطق",
    val regionNameEn: String = "All Regions",
    val active: Boolean = true,
    val isOfficial: Boolean = false,
    val sourceNoteAr: String = "تنبيه من إدارة التطبيق — وليس تحذيراً رسمياً",
    val sourceNoteEn: String = "App Admin Advisory — Not an official meteorological warning",
    val issuedAtMs: Long = 0L,
    val expiresAtMs: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toWeatherAlertItem(): WeatherAlertItem = WeatherAlertItem(
        id = "admin_$id",
        type = WeatherAlertType.fromId(alertType),
        severity = WeatherAlertSeverity.fromId(severity),
        titleAr = titleAr,
        titleEn = titleEn.ifBlank { titleAr },
        messageAr = messageAr,
        messageEn = messageEn.ifBlank { messageAr },
        sourceLabelAr = "تنبيه من إدارة التطبيق — وليس تحذيراً رسمياً",
        sourceLabelEn = "App Admin Advisory — Not an official meteorological warning",
        isOfficial = false, // Admin notices are ALWAYS marked clearly as non-official app advisories
        regionCityId = regionCityId.ifBlank { "all" },
        regionNameAr = regionNameAr.ifBlank { "حضرموت واليمن" },
        regionNameEn = regionNameEn.ifBlank { "Hadramawt & Yemen" },
        issuedAtMs = issuedAtMs,
        expiresAtMs = expiresAtMs
    )
}

@Keep
@IgnoreExtraProperties
data class WeatherErrorLogDoc(
    @DocumentId val id: String = "",
    val userId: String = "",
    val cityId: String = "",
    val provider: String = "open_meteo",
    val httpCode: Int = 0,
    val errorCode: String = "",
    val errorMessage: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class WeatherAdminSecretMetaDoc(
    @DocumentId val id: String = "",
    val providerName: String = "",
    val serverProxyUrl: String = "",
    val keyConfiguredOnServer: Boolean = false,
    val keyHintLabel: String = "",
    val updatedByEmail: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

data class WeatherUiConnectionStatus(
    val lastSuccessAtMs: Long = 0L,
    val lastAttemptAtMs: Long = 0L,
    val isConnected: Boolean = true,
    val activeProvider: String = "open_meteo",
    val lastErrorSummary: String = ""
)

object WeatherCodeInterpreter {

    fun isThunderstorm(code: Int): Boolean = code in setOf(95, 96, 99)

    fun isHeavyRain(code: Int, precipMm: Double = 0.0): Boolean =
        code in setOf(65, 67, 82) || precipMm >= 10.0

    fun kindForCode(code: Int, windSpeedKmh: Double = 0.0): WeatherConditionKind = when (code) {
        0 -> if (windSpeedKmh >= 42.0) WeatherConditionKind.WINDY else WeatherConditionKind.CLEAR
        1, 2 -> if (windSpeedKmh >= 45.0) WeatherConditionKind.WINDY else WeatherConditionKind.PARTLY_CLOUDY
        3 -> WeatherConditionKind.CLOUDY
        45, 48 -> WeatherConditionKind.FOG
        51, 53, 55, 56, 57 -> WeatherConditionKind.DRIZZLE
        61, 63, 66, 80, 81 -> WeatherConditionKind.RAIN
        65, 67, 82 -> WeatherConditionKind.HEAVY_RAIN
        71, 73, 75, 77, 85, 86 -> WeatherConditionKind.SNOW
        95, 96, 99 -> WeatherConditionKind.THUNDERSTORM
        else -> WeatherConditionKind.PARTLY_CLOUDY
    }

    fun describeCode(code: Int, isArabic: Boolean, isDay: Boolean = true): String = when (code) {
        0 -> if (isArabic) (if (isDay) "سماء صافية ومشمسة" else "سماء صافية") else (if (isDay) "Clear & Sunny" else "Clear Sky")
        1 -> if (isArabic) "صافي غالباً" else "Mainly Clear"
        2 -> if (isArabic) "غائم جزئياً" else "Partly Cloudy"
        3 -> if (isArabic) "غائم كلياً" else "Overcast"
        45, 48 -> if (isArabic) "ضباب أو تدنٍ في الرؤية" else "Fog / Reduced Visibility"
        51, 53, 55 -> if (isArabic) "رذاذ خفيف" else "Drizzle"
        56, 57 -> if (isArabic) "رذاذ متجمد" else "Freezing Drizzle"
        61 -> if (isArabic) "أمطار خفيفة" else "Light Rain"
        63 -> if (isArabic) "أمطار متوسطة" else "Moderate Rain"
        65 -> if (isArabic) "أمطار غزيرة" else "Heavy Rain"
        66, 67 -> if (isArabic) "أمطار متجمدة" else "Freezing Rain"
        71, 73, 75, 77 -> if (isArabic) "تساقط ثلوج" else "Snowfall"
        80 -> if (isArabic) "زخات مطر خفيفة" else "Light Rain Showers"
        81 -> if (isArabic) "زخات مطر متوسطة" else "Moderate Rain Showers"
        82 -> if (isArabic) "زخات مطر غزيرة وعنيفة" else "Violent Rain Showers"
        85, 86 -> if (isArabic) "زخات ثلجية" else "Snow Showers"
        95 -> if (isArabic) "عاصفة رعدية" else "Thunderstorm"
        96, 99 -> if (isArabic) "عاصفة رعدية مصحوبة ببرد" else "Thunderstorm with Hail"
        else -> if (isArabic) "متقلب" else "Variable"
    }

    fun windDirectionLabel(degrees: Int, isArabic: Boolean): String {
        val norm = ((degrees % 360) + 360) % 360
        return when {
            norm >= 338 || norm < 23 -> if (isArabic) "شمالية" else "N"
            norm < 68 -> if (isArabic) "شمالية شرقية" else "NE"
            norm < 113 -> if (isArabic) "شرقية" else "E"
            norm < 158 -> if (isArabic) "جنوبية شرقية" else "SE"
            norm < 203 -> if (isArabic) "جنوبية" else "S"
            norm < 248 -> if (isArabic) "جنوبية غربية" else "SW"
            norm < 293 -> if (isArabic) "غربية" else "W"
            else -> if (isArabic) "شمالية غربية" else "NW"
        }
    }

    /** Formats ISO timestamp `2026-12-18T06:12` to `06:12`. */
    fun extractHHmm(isoDateTime: String): String {
        val idx = isoDateTime.indexOf('T')
        if (idx < 0 || idx + 5 >= isoDateTime.length) return isoDateTime.take(5)
        return isoDateTime.substring(idx + 1, idx + 6)
    }
}

object WeatherAlertDeriver {

    private const val HORIZON_24H_MS = 24L * 3_600_000L

    /**
     * Evaluates observed/forecasted meteorological thresholds from real weather data
     * and generates grounded alerts (never fabricated). Merges active non-expired admin notices.
     */
    fun buildActiveAlerts(
        forecast: WeatherForecastBundle?,
        adminAlerts: List<WeatherAlertDoc>,
        city: WorldCity,
        nowMs: Long = System.currentTimeMillis()
    ): List<WeatherAlertItem> {
        val out = mutableListOf<WeatherAlertItem>()

        if (forecast != null && !forecast.isFromCache || (forecast != null && (nowMs - forecast.updatedAtMs) < 12 * 3_600_000L)) {
            val next24h = forecast.hourly.filter { it.epochMs in nowMs..(nowMs + HORIZON_24H_MS) }
                .ifEmpty { forecast.hourly.take(24) }

            val thunderHours = next24h.filter { WeatherCodeInterpreter.isThunderstorm(it.weatherCode) }
            if (WeatherCodeInterpreter.isThunderstorm(forecast.weatherCode) || thunderHours.isNotEmpty()) {
                val firstAt = thunderHours.firstOrNull()?.epochMs ?: nowMs
                val lastAt = thunderHours.lastOrNull()?.epochMs ?: (nowMs + 6 * 3_600_000L)
                out += WeatherAlertItem(
                    id = "wmo_thunder_${forecast.cityId}",
                    type = WeatherAlertType.THUNDERSTORM,
                    severity = WeatherAlertSeverity.SEVERE,
                    titleAr = "تحذير: عواصف رعدية في ${forecast.cityNameAr}",
                    titleEn = "Warning: Thunderstorm Risk in ${forecast.cityNameEn}",
                    messageAr = "تشير بيانات الرصد الجوي الموثوقة إلى نشاط عواصف رعدية محتملة خلال الساعات القادمة. يُرجى تجنب مجاري السيول والأودية.",
                    messageEn = "Meteorological observations indicate thunderstorm activity ahead. Please avoid flash-flood valleys and exposed areas.",
                    sourceLabelAr = "بيانات الرصد الجوي (Open-Meteo WMO)",
                    sourceLabelEn = "Meteorological Forecast (Open-Meteo WMO)",
                    isOfficial = true,
                    regionCityId = forecast.cityId,
                    regionNameAr = forecast.cityNameAr,
                    regionNameEn = forecast.cityNameEn,
                    issuedAtMs = minOf(nowMs, firstAt),
                    expiresAtMs = maxOf(nowMs + 3_600_000L, lastAt + 3_600_000L)
                )
            }

            val heavyRainHours = next24h.filter { WeatherCodeInterpreter.isHeavyRain(it.weatherCode, it.precipMm) || (it.precipProbPct >= 75 && it.precipMm >= 4.0) }
            if (WeatherCodeInterpreter.isHeavyRain(forecast.weatherCode, 0.0) || heavyRainHours.isNotEmpty()) {
                val maxMm = heavyRainHours.maxOfOrNull { it.precipMm } ?: 0.0
                val maxProb = heavyRainHours.maxOfOrNull { it.precipProbPct } ?: forecast.precipProbPct
                val exp = heavyRainHours.lastOrNull()?.epochMs ?: (nowMs + 6 * 3_600_000L)
                out += WeatherAlertItem(
                    id = "wmo_rain_${forecast.cityId}",
                    type = WeatherAlertType.HEAVY_RAIN,
                    severity = if (maxMm >= 15.0) WeatherAlertSeverity.SEVERE else WeatherAlertSeverity.HIGH,
                    titleAr = "تنبيه أمطار غزيرة في ${forecast.cityNameAr}",
                    titleEn = "Heavy Rain Alert in ${forecast.cityNameEn}",
                    messageAr = "احتمال هطول أمطار تصل نسبته إلى $maxProb% (كمية متوقعة حتى ${String.format(Locale.US, "%.1f", maxMm)} ملم/س). توخّ الحذر في الطرق والوديان.",
                    messageEn = "Rain probability up to $maxProb% (up to ${String.format(Locale.US, "%.1f", maxMm)} mm/h). Exercise caution near wadis and roads.",
                    sourceLabelAr = "بيانات الرصد الجوي (Open-Meteo WMO)",
                    sourceLabelEn = "Meteorological Forecast (Open-Meteo WMO)",
                    isOfficial = true,
                    regionCityId = forecast.cityId,
                    regionNameAr = forecast.cityNameAr,
                    regionNameEn = forecast.cityNameEn,
                    issuedAtMs = nowMs,
                    expiresAtMs = maxOf(nowMs + 3_600_000L, exp + 3_600_000L)
                )
            }

            val maxWind = maxOf(forecast.windSpeedKmh, next24h.maxOfOrNull { it.windSpeedKmh } ?: 0.0)
            if (maxWind >= 45.0) {
                out += WeatherAlertItem(
                    id = "wmo_wind_${forecast.cityId}",
                    type = WeatherAlertType.STRONG_WIND,
                    severity = if (maxWind >= 65.0) WeatherAlertSeverity.HIGH else WeatherAlertSeverity.MODERATE,
                    titleAr = "تحذير رياح شديدة في ${forecast.cityNameAr}",
                    titleEn = "Strong Wind Warning in ${forecast.cityNameEn}",
                    messageAr = "تصل سرعة الرياح إلى ${maxWind.toInt()} كم/س (${forecast.windDirectionLabel(true)})، وقد تثير الغبار والأتربة.",
                    messageEn = "Wind gusts reaching ${maxWind.toInt()} km/h (${forecast.windDirectionLabel(false)}) with possible blowing dust.",
                    sourceLabelAr = "بيانات الرصد الجوي (Open-Meteo WMO)",
                    sourceLabelEn = "Meteorological Forecast (Open-Meteo WMO)",
                    isOfficial = true,
                    regionCityId = forecast.cityId,
                    regionNameAr = forecast.cityNameAr,
                    regionNameEn = forecast.cityNameEn,
                    issuedAtMs = nowMs,
                    expiresAtMs = nowMs + 8 * 3_600_000L
                )
            }

            val maxTemp = maxOf(forecast.tempC, forecast.tempMaxC, next24h.maxOfOrNull { it.tempC } ?: -99.0)
            if (maxTemp >= 41.0) {
                out += WeatherAlertItem(
                    id = "wmo_heat_${forecast.cityId}",
                    type = WeatherAlertType.HEATWAVE,
                    severity = if (maxTemp >= 45.0) WeatherAlertSeverity.SEVERE else WeatherAlertSeverity.HIGH,
                    titleAr = "موجة حرارة مرتفعة (${maxTemp.toInt()}°م)",
                    titleEn = "Heatwave Advisory (${maxTemp.toInt()}°C)",
                    messageAr = "ارتفاع شديد في درجات الحرارة في ${forecast.cityNameAr}. يُنصح بالإكثار من شرب الماء وتجنب التعرض المباشر للشمس وقت الظهيرة.",
                    messageEn = "High temperatures forecast in ${forecast.cityNameEn}. Stay hydrated and limit direct midday sun exposure.",
                    sourceLabelAr = "بيانات الرصد الجوي (Open-Meteo WMO)",
                    sourceLabelEn = "Meteorological Forecast (Open-Meteo WMO)",
                    isOfficial = true,
                    regionCityId = forecast.cityId,
                    regionNameAr = forecast.cityNameAr,
                    regionNameEn = forecast.cityNameEn,
                    issuedAtMs = nowMs,
                    expiresAtMs = nowMs + 12 * 3_600_000L
                )
            }

            val minTemp = minOf(forecast.tempC, forecast.tempMinC, next24h.minOfOrNull { it.tempC } ?: 99.0)
            val diurnalSwing = abs(maxTemp - minTemp)
            if (minTemp <= 8.0 || (diurnalSwing >= 18.0 && minTemp <= 13.0)) {
                out += WeatherAlertItem(
                    id = "wmo_cold_${forecast.cityId}",
                    type = WeatherAlertType.COLD_DROP,
                    severity = if (minTemp <= 4.0) WeatherAlertSeverity.HIGH else WeatherAlertSeverity.MODERATE,
                    titleAr = "انخفاض ملحوظ في الحرارة (${minTemp.toInt()}°م)",
                    titleEn = "Cold Temperature Drop (${minTemp.toInt()}°C)",
                    messageAr = "تنخفض درجة الحرارة الصغرى إلى ${minTemp.toInt()}°م في ${forecast.cityNameAr}، مع برودة في ساعات الفجر والليل.",
                    messageEn = "Minimum temperature drops to ${minTemp.toInt()}°C in ${forecast.cityNameEn} overnight and around Fajr.",
                    sourceLabelAr = "بيانات الرصد الجوي (Open-Meteo WMO)",
                    sourceLabelEn = "Meteorological Forecast (Open-Meteo WMO)",
                    isOfficial = true,
                    regionCityId = forecast.cityId,
                    regionNameAr = forecast.cityNameAr,
                    regionNameEn = forecast.cityNameEn,
                    issuedAtMs = nowMs,
                    expiresAtMs = nowMs + 12 * 3_600_000L
                )
            }

            val fogHours = next24h.filter { it.weatherCode == 45 || it.weatherCode == 48 }
            if (forecast.weatherCode in setOf(45, 48) || fogHours.isNotEmpty()) {
                out += WeatherAlertItem(
                    id = "wmo_fog_${forecast.cityId}",
                    type = WeatherAlertType.DUST_FOG,
                    severity = WeatherAlertSeverity.MODERATE,
                    titleAr = "تنبيه ضباب وتدني مدى الرؤية",
                    titleEn = "Fog & Reduced Visibility Advisory",
                    messageAr = "تشكل الضباب متوقع في ${forecast.cityNameAr} وقد ينخفض مدى الرؤية الأفقية، خاصة في المرتفعات والصباح الباكر.",
                    messageEn = "Fog expected in ${forecast.cityNameEn} with reduced horizontal visibility, especially at dawn and highlands.",
                    sourceLabelAr = "بيانات الرصد الجوي (Open-Meteo WMO)",
                    sourceLabelEn = "Meteorological Forecast (Open-Meteo WMO)",
                    isOfficial = true,
                    regionCityId = forecast.cityId,
                    regionNameAr = forecast.cityNameAr,
                    regionNameEn = forecast.cityNameEn,
                    issuedAtMs = nowMs,
                    expiresAtMs = nowMs + 8 * 3_600_000L
                )
            }
        }

        // Merge non-expired admin advisories targeting this city or "all" or "hadramawt"
        adminAlerts.forEach { doc ->
            if (!doc.active) return@forEach
            val item = doc.toWeatherAlertItem()
            if (!item.isActiveAt(nowMs)) return@forEach
            val matchesCity = doc.regionCityId == "all" ||
                doc.regionCityId.equals(city.id, ignoreCase = true) ||
                (doc.regionCityId == "hadramawt" && (city.regionAr.contains("حضرموت") || city.id.startsWith("ye_hadramawt_") || city.id == "mukalla"))
            if (matchesCity) {
                out += item
            }
        }

        return out.filter { it.isActiveAt(nowMs) }
            .sortedWith(compareByDescending<WeatherAlertItem> { it.severity.ordinal }.thenByDescending { it.issuedAtMs })
    }
}
