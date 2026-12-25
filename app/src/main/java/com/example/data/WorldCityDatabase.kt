package com.example.data

import android.content.Context
import com.example.model.CountryOption
import com.example.model.WorldCity
import org.json.JSONArray
import java.util.Locale
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Offline global database of countries, governorates/regions, major and smaller cities.
 * Loaded from assets/world_cities.json with Arabic-normalized search and haversine nearest lookup.
 */
object WorldCityDatabase {

    private val defaultFallbackCities = listOf(
        WorldCity("makkah", "SA", "السعودية", "Saudi Arabia", "منطقة مكة المكرمة", "Makkah Region", "مكة المكرمة", "Makkah", 21.4225, 39.8262, "Asia/Riyadh", "makkah"),
        WorldCity("madinah", "SA", "السعودية", "Saudi Arabia", "منطقة المدينة المنورة", "Madinah Region", "المدينة المنورة", "Madinah", 24.4672, 39.6111, "Asia/Riyadh", "makkah"),
        WorldCity("riyadh", "SA", "السعودية", "Saudi Arabia", "منطقة الرياض", "Riyadh Region", "الرياض", "Riyadh", 24.7136, 46.6753, "Asia/Riyadh", "makkah"),
        WorldCity("cairo", "EG", "مصر", "Egypt", "محافظة القاهرة", "Cairo Governorate", "القاهرة", "Cairo", 30.0444, 31.2357, "Africa/Cairo", "egypt"),
        WorldCity("dubai", "AE", "الإمارات", "UAE", "إمارة دبي", "Dubai", "دبي", "Dubai", 25.2048, 55.2708, "Asia/Dubai", "dubai"),
        WorldCity("amman", "JO", "الأردن", "Jordan", "عمّان", "Amman", "عمّان", "Amman", 31.9454, 35.9284, "Asia/Amman", "jordan"),
        WorldCity("istanbul", "TR", "تركيا", "Turkey", "إسطنبول", "Istanbul", "إسطنبول", "Istanbul", 41.0082, 28.9784, "Europe/Istanbul", "diyanet"),
        WorldCity("london", "GB", "المملكة المتحدة", "United Kingdom", "إنجلترا", "England", "لندن", "London", 51.5072, -0.1276, "Europe/London", "mwl"),
        WorldCity("new_york", "US", "الولايات المتحدة", "United States", "نيويورك", "New York", "نيويورك", "New York", 40.7128, -74.0060, "America/New_York", "isna"),
        WorldCity("jakarta", "ID", "إندونيسيا", "Indonesia", "جاكرتا", "Jakarta", "جاكرتا", "Jakarta", -6.2088, 106.8456, "Asia/Jakarta", "singapore"),
        WorldCity("karachi", "PK", "باكستان", "Pakistan", "السند", "Sindh", "كراتشي", "Karachi", 24.8607, 67.0011, "Asia/Karachi", "karachi"),
        WorldCity("stockholm", "SE", "السويد", "Sweden", "ستوكهولم", "Stockholm", "ستوكهولم", "Stockholm", 59.3293, 18.0686, "Europe/Stockholm", "mwl"),
        WorldCity("tokyo", "JP", "اليابان", "Japan", "طوكيو", "Tokyo", "طوكيو", "Tokyo", 35.6762, 139.6503, "Asia/Tokyo", "mwl")
    )

    @Volatile
    private var cachedCities: List<WorldCity>? = null

    fun fallbackCities(): List<WorldCity> = mergeCities(defaultFallbackCities, HadramawtRegionsDatabase.allRegions)

    fun loadCities(context: Context): List<WorldCity> {
        cachedCities?.let { return it }
        val loaded = runCatching {
            val raw = context.assets.open("world_cities.json").bufferedReader().use { it.readText() }
            val arr = JSONArray(raw)
            buildList(arr.length()) {
                for (i in 0 until arr.length()) {
                    val obj = arr.getJSONObject(i)
                    add(
                        WorldCity(
                            id = obj.getString("id"),
                            countryCode = obj.getString("cc"),
                            countryAr = obj.getString("cAr"),
                            countryEn = obj.getString("cEn"),
                            regionAr = obj.optString("rAr", ""),
                            regionEn = obj.optString("rEn", ""),
                            nameAr = obj.getString("nAr"),
                            nameEn = obj.getString("nEn"),
                            latitude = obj.getDouble("lat"),
                            longitude = obj.getDouble("lng"),
                            timeZoneId = obj.getString("tz"),
                            defaultMethodId = obj.optString("m", "mwl"),
                            elevationMeters = obj.optDouble("elev", 0.0).coerceIn(0.0, 9000.0),
                            zoneAr = obj.optString("zAr", ""),
                            zoneEn = obj.optString("zEn", ""),
                            districtAr = obj.optString("dAr", ""),
                            districtEn = obj.optString("dEn", ""),
                            enabled = obj.optBoolean("enabled", true)
                        )
                    )
                }
            }
        }.getOrDefault(defaultFallbackCities)
        val mergedWithHadramawt = mergeCities(loaded, HadramawtRegionsDatabase.allRegions)
        cachedCities = mergedWithHadramawt
        return mergedWithHadramawt
    }

    fun getCountries(cities: List<WorldCity>): List<CountryOption> =
        cities.groupBy { it.countryCode }
            .map { (code, list) ->
                val first = list.first()
                CountryOption(
                    code = code,
                    nameAr = first.countryAr,
                    nameEn = first.countryEn,
                    cityCount = list.size
                )
            }

    fun normalizeForSearch(input: String): String {
        val lower = input.trim().lowercase(Locale.ROOT)
        val sb = StringBuilder(lower.length)
        for (ch in lower) {
            when (ch) {
                '\u064B', '\u064C', '\u064D', '\u064E', '\u064F', '\u0650', '\u0651', '\u0652', '\u0653', '\u0670', '\u0640' -> Unit
                'أ', 'إ', 'آ', 'ٱ' -> sb.append('ا')
                'ة' -> sb.append('ه')
                'ى' -> sb.append('ي')
                'ؤ' -> sb.append('و')
                'ئ' -> sb.append('ي')
                else -> sb.append(ch)
            }
        }
        return sb.toString().replace(Regex("ي{2,}"), "ي")
    }

    fun searchCities(
        cities: List<WorldCity>,
        query: String,
        countryCode: String? = null
    ): List<WorldCity> {
        val scoped = if (!countryCode.isNullOrBlank()) cities.filter { it.countryCode == countryCode } else cities
        val q = normalizeForSearch(query)
        if (q.isEmpty()) return scoped
        return scoped.filter { city ->
            normalizeForSearch(city.nameAr).contains(q) ||
                normalizeForSearch(city.nameEn).contains(q) ||
                normalizeForSearch(city.regionAr).contains(q) ||
                normalizeForSearch(city.regionEn).contains(q) ||
                normalizeForSearch(city.zoneAr).contains(q) ||
                normalizeForSearch(city.zoneEn).contains(q) ||
                normalizeForSearch(city.districtAr).contains(q) ||
                normalizeForSearch(city.districtEn).contains(q) ||
                normalizeForSearch(city.countryAr).contains(q) ||
                normalizeForSearch(city.countryEn).contains(q)
        }
    }

    fun haversineKm(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double {
        val r = 6371.0
        val dLat = Math.toRadians(lat2 - lat1)
        val dLon = Math.toRadians(lon2 - lon1)
        val a = sin(dLat / 2).pow(2.0) +
            cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) * sin(dLon / 2).pow(2.0)
        val c = 2 * atan2(sqrt(a), sqrt((1 - a).coerceAtLeast(0.0)))
        return r * c
    }

    fun distanceToKaabaKm(latitude: Double, longitude: Double): Double =
        haversineKm(latitude, longitude, 21.422487, 39.826206)

    fun nearestCity(cities: List<WorldCity>, latitude: Double, longitude: Double): WorldCity? =
        cities.minByOrNull { haversineKm(latitude, longitude, it.latitude, it.longitude) }

    fun defaultMethodForCountry(countryCode: String): String = when (countryCode.uppercase(Locale.US)) {
        "SA", "BH", "OM", "YE" -> "makkah"
        "EG", "SY", "LB", "LY", "SD", "NG" -> "egypt"
        "AE" -> "dubai"
        "QA" -> "qatar"
        "KW" -> "kuwait"
        "JO", "PS" -> "jordan"
        "MA" -> "morocco"
        "DZ" -> "algeria"
        "TN" -> "tunisia"
        "TR" -> "diyanet"
        "IR" -> "tehran"
        "PK", "IN", "BD", "AF" -> "karachi"
        "ID", "MY", "SG", "BN", "TH" -> "singapore"
        "FR" -> "uoif"
        "US", "CA", "MX" -> "isna"
        else -> "mwl"
    }

    /**
     * Merges offline bundled cities with cloud-managed Firestore cities (remote entries override by ID).
     */
    fun mergeCities(
        bundled: List<WorldCity>,
        remote: List<WorldCity>,
        includeDisabled: Boolean = false
    ): List<WorldCity> {
        val merged = LinkedHashMap<String, WorldCity>(bundled.size + remote.size)
        bundled.forEach { merged[it.id] = it }
        remote.forEach { merged[it.id] = it }
        return if (includeDisabled) merged.values.toList()
        else merged.values.filter { it.enabled }
    }

    /**
     * Prepends a city to recently used cities, deduplicating by ID and capping list size.
     */
    fun pushRecentCity(existing: List<WorldCity>, city: WorldCity, maxCount: Int = 10): List<WorldCity> {
        val filtered = existing.filterNot { it.id == city.id }
        return (listOf(city) + filtered).take(maxCount)
    }

    /**
     * Returns top autocomplete suggestions combining local/cloud matches and online results without duplicates.
     */
    fun buildSuggestions(
        localMatches: List<WorldCity>,
        remoteMatches: List<WorldCity>,
        limit: Int = 8
    ): List<WorldCity> {
        val out = LinkedHashMap<String, WorldCity>()
        localMatches.take(limit).forEach { out[it.id] = it }
        remoteMatches.forEach { city ->
            if (out.size >= limit) return@forEach
            val alreadyNear = out.values.any {
                normalizeForSearch(it.nameEn) == normalizeForSearch(city.nameEn) &&
                    it.countryCode.equals(city.countryCode, ignoreCase = true)
            }
            if (!alreadyNear) out[city.id] = city
        }
        return out.values.take(limit).toList()
    }
}
