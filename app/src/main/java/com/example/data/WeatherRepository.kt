package com.example.data

import android.content.Context
import com.example.model.AppConfigDoc
import com.example.model.DailyForecastPoint
import com.example.model.HourlyForecastPoint
import com.example.model.NotificationCategory
import com.example.model.NotificationTargetSection
import com.example.model.WeatherAlertDeriver
import com.example.model.WeatherAlertDoc
import com.example.model.WeatherAlertItem
import com.example.model.WeatherForecastBundle
import com.example.model.WorldCity
import com.squareup.moshi.Types
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.Request
import retrofit2.HttpException
import java.io.IOException
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

data class WeatherConnectionProbeResult(
    val success: Boolean,
    val provider: String,
    val httpCode: Int,
    val latencyMs: Long,
    val message: String
)

sealed interface WeatherFetchOutcome {
    data class Success(val bundle: WeatherForecastBundle) : WeatherFetchOutcome
    data class Failure(
        val httpCode: Int,
        val errorCode: String,
        val message: String
    ) : WeatherFetchOutcome
}

object WeatherResponseMapper {
    private val hourlyListType = Types.newParameterizedType(List::class.java, HourlyForecastPoint::class.java)
    private val hourlyAdapter = NetworkModule.moshi.adapter<List<HourlyForecastPoint>>(hourlyListType)
    private val dailyListType = Types.newParameterizedType(List::class.java, DailyForecastPoint::class.java)
    private val dailyAdapter = NetworkModule.moshi.adapter<List<DailyForecastPoint>>(dailyListType)
    private val forecastAdapter = NetworkModule.moshi.adapter(OpenMeteoForecastResponse::class.java)

    fun serializeHourly(points: List<HourlyForecastPoint>): String =
        runCatching { hourlyAdapter.toJson(points) }.getOrDefault("[]")

    fun deserializeHourly(json: String): List<HourlyForecastPoint> =
        if (json.isBlank()) emptyList()
        else runCatching { hourlyAdapter.fromJson(json).orEmpty() }.getOrDefault(emptyList())

    fun serializeDaily(points: List<DailyForecastPoint>): String =
        runCatching { dailyAdapter.toJson(points) }.getOrDefault("[]")

    fun deserializeDaily(json: String): List<DailyForecastPoint> =
        if (json.isBlank()) emptyList()
        else runCatching { dailyAdapter.fromJson(json).orEmpty() }.getOrDefault(emptyList())

    fun parseForecastJson(rawJson: String): OpenMeteoForecastResponse? =
        runCatching { forecastAdapter.fromJson(rawJson) }.getOrNull()

    fun parseHourlyEpochMs(isoDateTime: String, timeZoneId: String): Long {
        if (isoDateTime.length < 16) return 0L
        return runCatching {
            val fmt = SimpleDateFormat("yyyy-MM-dd'T'HH:mm", Locale.US).apply {
                timeZone = TimeZone.getTimeZone(timeZoneId.ifBlank { "UTC" })
            }
            fmt.parse(isoDateTime.take(16))?.time ?: 0L
        }.getOrDefault(0L)
    }

    fun toBundle(
        dto: OpenMeteoForecastResponse,
        city: WorldCity,
        providerName: String,
        fetchedAtMs: Long = System.currentTimeMillis()
    ): WeatherForecastBundle {
        val effectiveTz = city.timeZoneId.ifBlank { dto.timezone.ifBlank { "UTC" } }
        val current = dto.current ?: error("Open-Meteo response missing 'current' weather block")
        val hourlyDto = dto.hourly
        val dailyDto = dto.daily

        val hourlyCount = hourlyDto?.time?.size ?: 0
        val hourlyAll = ArrayList<HourlyForecastPoint>(hourlyCount)
        for (i in 0 until hourlyCount) {
            val timeStr = hourlyDto?.time?.getOrNull(i).orEmpty()
            hourlyAll += HourlyForecastPoint(
                timeIso = timeStr,
                epochMs = parseHourlyEpochMs(timeStr, effectiveTz),
                tempC = hourlyDto?.temperature_2m?.getOrNull(i) ?: current.temperature_2m,
                feelsLikeC = hourlyDto?.apparent_temperature?.getOrNull(i) ?: current.apparent_temperature,
                humidityPct = hourlyDto?.relative_humidity_2m?.getOrNull(i) ?: current.relative_humidity_2m,
                precipProbPct = hourlyDto?.precipitation_probability?.getOrNull(i) ?: 0,
                precipMm = hourlyDto?.precipitation?.getOrNull(i) ?: 0.0,
                cloudCoverPct = hourlyDto?.cloud_cover?.getOrNull(i) ?: current.cloud_cover,
                windSpeedKmh = hourlyDto?.wind_speed_10m?.getOrNull(i) ?: current.wind_speed_10m,
                windDirectionDeg = hourlyDto?.wind_direction_10m?.getOrNull(i) ?: current.wind_direction_10m,
                weatherCode = hourlyDto?.weather_code?.getOrNull(i) ?: current.weather_code
            )
        }

        // Keep up to 48 hours starting from the current hour (so 24h view stays rich even from cache for a while)
        val startIdx = hourlyAll.indexOfFirst { it.epochMs >= fetchedAtMs - 3_600_000L }.coerceAtLeast(0)
        val trimmedHourly = hourlyAll.drop(startIdx).take(48)

        val dailyCount = dailyDto?.time?.size ?: 0
        val dailyPoints = ArrayList<DailyForecastPoint>(dailyCount)
        for (i in 0 until dailyCount) {
            dailyPoints += DailyForecastPoint(
                dateIso = dailyDto?.time?.getOrNull(i).orEmpty(),
                tempMaxC = dailyDto?.temperature_2m_max?.getOrNull(i) ?: current.temperature_2m,
                tempMinC = dailyDto?.temperature_2m_min?.getOrNull(i) ?: current.temperature_2m,
                precipProbPct = dailyDto?.precipitation_probability_max?.getOrNull(i) ?: 0,
                precipMm = dailyDto?.precipitation_sum?.getOrNull(i) ?: 0.0,
                maxWindKmh = dailyDto?.wind_speed_10m_max?.getOrNull(i) ?: current.wind_speed_10m,
                weatherCode = dailyDto?.weather_code?.getOrNull(i) ?: current.weather_code,
                sunriseIso = dailyDto?.sunrise?.getOrNull(i).orEmpty(),
                sunsetIso = dailyDto?.sunset?.getOrNull(i).orEmpty()
            )
        }

        val todayDaily = dailyPoints.firstOrNull()
        val nextHourPrecip = trimmedHourly.firstOrNull()?.precipProbPct ?: (todayDaily?.precipProbPct ?: 0)

        return WeatherForecastBundle(
            cityId = city.id,
            cityNameAr = city.nameAr,
            cityNameEn = city.nameEn,
            regionAr = listOf(city.zoneAr.ifBlank { city.regionAr }, city.countryAr).filter { it.isNotBlank() }.distinct().joinToString(" • "),
            regionEn = listOf(city.zoneEn.ifBlank { city.regionEn }, city.countryEn).filter { it.isNotBlank() }.distinct().joinToString(" • "),
            timeZoneId = effectiveTz,
            tempC = current.temperature_2m,
            feelsLikeC = current.apparent_temperature,
            tempMaxC = todayDaily?.tempMaxC ?: current.temperature_2m,
            tempMinC = todayDaily?.tempMinC ?: current.temperature_2m,
            humidityPct = current.relative_humidity_2m,
            windSpeedKmh = current.wind_speed_10m,
            windDirectionDeg = current.wind_direction_10m,
            precipProbPct = nextHourPrecip.coerceIn(0, 100),
            cloudCoverPct = current.cloud_cover,
            weatherCode = current.weather_code,
            isDay = current.is_day == 1,
            sunriseIso = todayDaily?.sunriseIso.orEmpty(),
            sunsetIso = todayDaily?.sunsetIso.orEmpty(),
            updatedAtMs = fetchedAtMs,
            providerName = providerName,
            isFromCache = false,
            lastErrorMessage = null,
            hourly = trimmedHourly,
            daily = dailyPoints
        )
    }

    fun CachedCityWeatherEntity.toBundle(
        isFromCache: Boolean,
        lastErrorMessage: String? = null
    ): WeatherForecastBundle = WeatherForecastBundle(
        cityId = cityId,
        cityNameAr = cityNameAr,
        cityNameEn = cityNameEn,
        regionAr = regionAr,
        regionEn = regionEn,
        timeZoneId = timeZoneId,
        tempC = tempC,
        feelsLikeC = feelsLikeC,
        tempMaxC = tempMaxC,
        tempMinC = tempMinC,
        humidityPct = humidityPct,
        windSpeedKmh = windSpeedKmh,
        windDirectionDeg = windDirectionDeg,
        precipProbPct = precipProbPct,
        cloudCoverPct = cloudCoverPct,
        weatherCode = weatherCode,
        isDay = isDay,
        sunriseIso = sunriseIso,
        sunsetIso = sunsetIso,
        updatedAtMs = updatedAtMs,
        providerName = providerName,
        isFromCache = isFromCache,
        lastErrorMessage = lastErrorMessage,
        hourly = deserializeHourly(hourlyJson),
        daily = deserializeDaily(dailyJson)
    )

    fun WeatherForecastBundle.toEntity(): CachedCityWeatherEntity = CachedCityWeatherEntity(
        cityId = cityId,
        cityNameAr = cityNameAr,
        cityNameEn = cityNameEn,
        regionAr = regionAr,
        regionEn = regionEn,
        timeZoneId = timeZoneId,
        tempC = tempC,
        feelsLikeC = feelsLikeC,
        tempMaxC = tempMaxC,
        tempMinC = tempMinC,
        humidityPct = humidityPct,
        windSpeedKmh = windSpeedKmh,
        windDirectionDeg = windDirectionDeg,
        precipProbPct = precipProbPct,
        cloudCoverPct = cloudCoverPct,
        weatherCode = weatherCode,
        isDay = isDay,
        sunriseIso = sunriseIso,
        sunsetIso = sunsetIso,
        updatedAtMs = updatedAtMs,
        providerName = providerName,
        hourlyJson = serializeHourly(hourly),
        dailyJson = serializeDaily(daily)
    )
}

class WeatherRepository(
    private val dao: WeatherCacheDao,
    private val weatherApi: OpenMeteoWeatherApi = NetworkModule.weatherApi,
    private val cloudLogger: WeatherFirestoreRepository? = null
) {
    fun observeErrorLogs(): Flow<List<LocalWeatherErrorEntity>> = dao.observeErrorLogs()

    suspend fun getCachedWeather(cityId: String): WeatherForecastBundle? {
        val entity = dao.getWeatherByCity(cityId) ?: return null
        return with(WeatherResponseMapper) {
            entity.toBundle(isFromCache = true)
        }
    }

    /**
     * Fetches real weather for [city].
     * - Respects admin refresh interval [AppConfigDoc.weatherRefreshMinutes].
     * - Never fabricates weather data: returns real API response, or last cached real data clearly flagged
     *   with `isFromCache = true`, or an explicit failure if no cache exists.
     */
    suspend fun fetchWeatherForCity(
        city: WorldCity,
        forceRefresh: Boolean = false,
        config: AppConfigDoc? = null,
        isOnline: Boolean = true,
        nowMs: Long = System.currentTimeMillis()
    ): WeatherFetchOutcome = withContext(Dispatchers.IO) {
        val cached = dao.getWeatherByCity(city.id)
        val refreshWindowMs = (config?.weatherRefreshMinutes ?: 30L).coerceIn(15L, 360L) * 60_000L

        if (!forceRefresh && cached != null && (nowMs - cached.updatedAtMs) < refreshWindowMs) {
            val bundle = with(WeatherResponseMapper) {
                cached.toBundle(isFromCache = !isOnline)
            }
            return@withContext WeatherFetchOutcome.Success(bundle)
        }

        if (!isOnline) {
            return@withContext if (cached != null) {
                val bundle = with(WeatherResponseMapper) {
                    cached.toBundle(
                        isFromCache = true,
                        lastErrorMessage = "Offline mode"
                    )
                }
                WeatherFetchOutcome.Success(bundle)
            } else {
                WeatherFetchOutcome.Failure(
                    httpCode = 0,
                    errorCode = "offline_no_cache",
                    message = "No internet connection and no saved weather data"
                )
            }
        }

        val useProxy = config?.weatherProvider == "server_proxy" && config.weatherProxyUrl.startsWith("https://")
        val providerName = if (useProxy) "Server Relay Proxy" else "Open-Meteo"

        return@withContext try {
            val dto = if (useProxy) {
                fetchViaHttpsProxy(
                    proxyUrl = config!!.weatherProxyUrl,
                    lat = city.latitude,
                    lng = city.longitude,
                    timeZoneId = city.timeZoneId
                )
            } else {
                weatherApi.getForecast(
                    latitude = city.latitude,
                    longitude = city.longitude,
                    timeZone = city.timeZoneId.ifBlank { "auto" }
                )
            }
            val bundle = WeatherResponseMapper.toBundle(
                dto = dto,
                city = city,
                providerName = providerName,
                fetchedAtMs = nowMs
            )
            dao.upsertWeather(with(WeatherResponseMapper) { bundle.toEntity() })
            WeatherFetchOutcome.Success(bundle)
        } catch (e: HttpException) {
            val code = e.code()
            val msg = "HTTP $code: ${e.message()}"
            recordError(city.id, providerName, code, "http_$code", msg, nowMs)
            fallbackOrFailure(cached, code, "http_$code", msg)
        } catch (e: IOException) {
            val msg = e.message ?: "Network timeout or unreachable"
            recordError(city.id, providerName, 0, "network_io", msg, nowMs)
            fallbackOrFailure(cached, 0, "network_io", msg)
        } catch (e: Exception) {
            val msg = e.message ?: e::class.java.simpleName
            recordError(city.id, providerName, 0, "parse_or_client", msg, nowMs)
            fallbackOrFailure(cached, 0, "parse_or_client", msg)
        }
    }

    private fun fallbackOrFailure(
        cached: CachedCityWeatherEntity?,
        httpCode: Int,
        errorCode: String,
        message: String
    ): WeatherFetchOutcome {
        return if (cached != null) {
            WeatherFetchOutcome.Success(
                with(WeatherResponseMapper) {
                    cached.toBundle(isFromCache = true, lastErrorMessage = message)
                }
            )
        } else {
            WeatherFetchOutcome.Failure(httpCode = httpCode, errorCode = errorCode, message = message)
        }
    }

    private suspend fun recordError(
        cityId: String,
        provider: String,
        httpCode: Int,
        errorCode: String,
        errorMessage: String,
        nowMs: Long
    ) {
        runCatching {
            dao.insertErrorLog(
                LocalWeatherErrorEntity(
                    cityId = cityId,
                    provider = provider,
                    httpCode = httpCode,
                    errorCode = errorCode,
                    errorMessage = errorMessage.take(500),
                    createdAtMs = nowMs
                )
            )
            dao.trimErrorLogs()
        }
        runCatching {
            cloudLogger?.logWeatherError(cityId, provider, httpCode, errorCode, errorMessage)
        }
    }

    private fun fetchViaHttpsProxy(
        proxyUrl: String,
        lat: Double,
        lng: Double,
        timeZoneId: String
    ): OpenMeteoForecastResponse {
        val parsed = proxyUrl.toHttpUrlOrNull()
            ?: throw IllegalArgumentException("Invalid proxy URL")
        require(parsed.scheme == "https") { "Proxy URL must use HTTPS" }
        val url = parsed.newBuilder()
            .addQueryParameter("latitude", lat.toString())
            .addQueryParameter("longitude", lng.toString())
            .addQueryParameter("timezone", timeZoneId.ifBlank { "auto" })
            .addQueryParameter("forecast_days", "7")
            .build()
        val req = Request.Builder().url(url).get().build()
        NetworkModule.okHttp.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) {
                throw IOException("Proxy HTTP ${resp.code}: ${resp.message}")
            }
            val body = resp.body?.string().orEmpty()
            return WeatherResponseMapper.parseForecastJson(body)
                ?: throw IllegalStateException("Proxy returned invalid weather JSON")
        }
    }

    suspend fun testProviderConnection(
        city: WorldCity,
        config: AppConfigDoc?
    ): WeatherConnectionProbeResult = withContext(Dispatchers.IO) {
        val started = System.currentTimeMillis()
        val useProxy = config?.weatherProvider == "server_proxy" && config.weatherProxyUrl.startsWith("https://")
        val provider = if (useProxy) "server_proxy" else "open_meteo"
        return@withContext try {
            val dto = if (useProxy) {
                fetchViaHttpsProxy(config!!.weatherProxyUrl, city.latitude, city.longitude, city.timeZoneId)
            } else {
                weatherApi.getForecast(
                    latitude = city.latitude,
                    longitude = city.longitude,
                    timeZone = city.timeZoneId.ifBlank { "auto" },
                    forecastDays = 1
                )
            }
            val latency = (System.currentTimeMillis() - started).coerceAtLeast(1L)
            val temp = dto.current?.temperature_2m
            WeatherConnectionProbeResult(
                success = temp != null,
                provider = provider,
                httpCode = 200,
                latencyMs = latency,
                message = if (temp != null) "OK (${temp}°C)" else "Missing current weather payload"
            )
        } catch (e: HttpException) {
            WeatherConnectionProbeResult(
                success = false,
                provider = provider,
                httpCode = e.code(),
                latencyMs = System.currentTimeMillis() - started,
                message = "HTTP ${e.code()}: ${e.message()}"
            )
        } catch (e: Exception) {
            WeatherConnectionProbeResult(
                success = false,
                provider = provider,
                httpCode = 0,
                latencyMs = System.currentTimeMillis() - started,
                message = e.message ?: e::class.java.simpleName
            )
        }
    }

    suspend fun evaluateAndDispatchAlerts(
        context: Context,
        city: WorldCity,
        forecast: WeatherForecastBundle?,
        adminAlerts: List<WeatherAlertDoc>,
        trackedCityIds: Set<String>,
        isArabic: Boolean,
        nowMs: Long = System.currentTimeMillis()
    ): List<WeatherAlertItem> {
        val active = WeatherAlertDeriver.buildActiveAlerts(
            forecast = forecast,
            adminAlerts = adminAlerts,
            city = city,
            nowMs = nowMs
        )
        if (active.isEmpty()) return emptyList()

        // Prune dedupe records older than 7 days
        runCatching { dao.pruneSentAlerts(nowMs - 7L * 24L * 3_600_000L) }

        val todayKey = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply {
            timeZone = TimeZone.getTimeZone(city.timeZoneId.ifBlank { "UTC" })
        }.format(Date(nowMs))

        val isCityFollowed = trackedCityIds.isEmpty() || city.id in trackedCityIds
        if (!isCityFollowed) return active

        for (alert in active) {
            // Only send push alerts for moderate+ severity (avoid noisy low alerts)
            if (alert.severity.ordinal < 1) continue
            val dedupeKey = alert.dedupeKey(todayKey)
            if (dao.countSentAlert(dedupeKey) > 0) continue

            val title = if (isArabic) alert.titleAr else alert.titleEn
            val body = buildString {
                append(if (isArabic) alert.messageAr else alert.messageEn)
                append(" — ")
                append(if (isArabic) alert.sourceLabelAr else alert.sourceLabelEn)
            }
            val result = NoorNotificationOrchestrator.dispatchNotification(
                context = context,
                title = title,
                body = body,
                category = NotificationCategory.WEATHER,
                targetSection = NotificationTargetSection.WEATHER.id,
                targetArg = alert.regionCityId,
                source = if (alert.isOfficial) "weather" else "admin",
                dedupeKey = dedupeKey,
                recordInInboxIfSuppressedByDnd = true,
                nowMillis = nowMs
            )
            if (result.delivered || result.status == "blocked_dnd" || result.status == "blocked_permission") {
                dao.markAlertSent(
                    SentWeatherAlertEntity(
                        dedupeKey = dedupeKey,
                        cityId = alert.regionCityId,
                        alertType = alert.type.id,
                        sentAtMs = nowMs
                    )
                )
            }
        }
        return active
    }
}
