package com.example.data

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import com.example.model.PrayerTimesData
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.withContext
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin

import com.example.model.CityPrayerSettings
import com.example.model.HighLatitudeRule
import com.example.model.WorldCity
import java.util.Locale

class PrayerRepository(
    private val api: AladhanApi = NetworkModule.aladhanApi,
    private val geocodingApi: OpenMeteoGeocodingApi = NetworkModule.geocodingApi
) {

    suspend fun fetchPrayerTimes(
        city: WorldCity,
        settings: CityPrayerSettings,
        usesFallback: Boolean
    ): Result<PrayerTimesData> = withContext(Dispatchers.IO) {
        try {
            val epoch = System.currentTimeMillis() / 1000L
            val method = PrayerCalcMethod.fromId(settings.calcMethodId)
            val madhab = AsrMadhab.fromId(settings.asrMadhabId)
            val highLat = HighLatitudeRule.fromId(settings.highLatRuleId)
            val tz = OfflinePrayerCalculator.resolveTimeZone(city.timeZoneId)
            val resp = api.getTimings(
                epochSeconds = epoch,
                latitude = city.latitude,
                longitude = city.longitude,
                method = method.aladhanId,
                school = madhab.aladhanSchool,
                latitudeAdjustmentMethod = highLat.aladhanId,
                timeZoneString = tz.id
            )
            val timings = resp.data?.timings
                ?: return@withContext Result.failure(IllegalStateException("Missing prayer timings"))
            val date = resp.data.date
            val nowMs = System.currentTimeMillis()
            val offsetMillis = tz.getOffset(nowMs)
            Result.success(
                PrayerTimesData(
                    fajr = applyMinuteOffset(timings.Fajr.substringBefore(" "), settings.fajrOffset),
                    sunrise = applyMinuteOffset(timings.Sunrise.substringBefore(" "), settings.sunriseOffset),
                    dhuhr = applyMinuteOffset(timings.Dhuhr.substringBefore(" "), settings.dhuhrOffset),
                    asr = applyMinuteOffset(timings.Asr.substringBefore(" "), settings.asrOffset),
                    maghrib = applyMinuteOffset(timings.Maghrib.substringBefore(" "), settings.maghribOffset),
                    isha = applyMinuteOffset(timings.Isha.substringBefore(" "), settings.ishaOffset),
                    hijriDay = date?.hijri?.day.orEmpty(),
                    hijriMonthAr = date?.hijri?.month?.ar.orEmpty(),
                    hijriMonthEn = date?.hijri?.month?.en.orEmpty(),
                    hijriYear = date?.hijri?.year.orEmpty(),
                    gregorianDate = date?.readable.orEmpty(),
                    cityLabelAr = city.nameAr,
                    cityLabelEn = city.nameEn,
                    latitude = city.latitude,
                    longitude = city.longitude,
                    usesFallbackLocation = usesFallback,
                    cityId = city.id,
                    countryAr = city.countryAr,
                    countryEn = city.countryEn,
                    regionAr = city.regionAr,
                    regionEn = city.regionEn,
                    timeZoneId = tz.id,
                    utcOffsetLabel = OfflinePrayerCalculator.formatUtcOffset(offsetMillis),
                    isDstActive = tz.inDaylightTime(java.util.Date(nowMs)),
                    methodId = method.id,
                    methodNameAr = method.nameAr,
                    methodNameEn = method.nameEn,
                    madhabId = madhab.id,
                    highLatRuleId = highLat.id,
                    isHighLatAdjusted = kotlin.math.abs(city.latitude) >= 48.0 && highLat != HighLatitudeRule.NONE,
                    isOfflineCalculated = false
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    /**
     * Searches small towns, villages, districts, and regions worldwide via Open-Meteo Geocoding API
     * (HTTPS, free, zero API key required).
     */
    suspend fun searchRemoteCities(query: String, isArabic: Boolean): Result<List<WorldCity>> = withContext(Dispatchers.IO) {
        try {
            val trimmed = query.trim()
            if (trimmed.length < 2) return@withContext Result.success(emptyList())
            val lang = if (isArabic) "ar" else "en"
            val resp = geocodingApi.searchCity(query = trimmed, count = 12, language = lang)
            val list = resp.results.mapNotNull { dto ->
                if (dto.name.isBlank() || dto.timezone.isBlank()) return@mapNotNull null
                val cc = dto.country_code.uppercase(Locale.US).ifBlank { "XX" }
                WorldCity(
                    id = "geo_${dto.id}",
                    countryCode = cc,
                    countryAr = dto.country.ifBlank { cc },
                    countryEn = dto.country.ifBlank { cc },
                    regionAr = dto.admin1,
                    regionEn = dto.admin1,
                    nameAr = dto.name,
                    nameEn = dto.name,
                    latitude = dto.latitude,
                    longitude = dto.longitude,
                    timeZoneId = dto.timezone,
                    defaultMethodId = WorldCityDatabase.defaultMethodForCountry(cc)
                )
            }
            Result.success(list)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private fun applyMinuteOffset(time24: String, deltaMin: Int): String {
        if (deltaMin == 0) return time24
        val parts = time24.trim().split(":")
        val h = parts.getOrNull(0)?.toIntOrNull() ?: return time24
        val m = parts.getOrNull(1)?.toIntOrNull() ?: return time24
        val total = (((h * 60 + m) + deltaMin) % 1440 + 1440) % 1440
        return "%02d:%02d".format(Locale.US, total / 60, total % 60)
    }

    /**
     * Exact great-circle spherical bearing from (latitude, longitude) to the Holy Kaaba.
     */
    fun calculateQiblaBearing(latitude: Double, longitude: Double): Float {
        val kaabaLat = Math.toRadians(21.422487)
        val kaabaLng = Math.toRadians(39.826206)
        val userLat = Math.toRadians(latitude)
        val userLng = Math.toRadians(longitude)
        val dLng = kaabaLng - userLng
        val y = sin(dLng)
        val x = cos(userLat) * Math.tan(kaabaLat) - sin(userLat) * cos(dLng)
        val bearing = Math.toDegrees(atan2(y, x))
        return ((bearing + 360.0) % 360.0).toFloat()
    }

    fun distanceToKaabaKm(latitude: Double, longitude: Double): Double =
        WorldCityDatabase.distanceToKaabaKm(latitude, longitude)
}

data class CompassReading(
    val azimuth: Float = 0f,
    val accuracy: Int = SensorManager.SENSOR_STATUS_ACCURACY_MEDIUM,
    val hasSensor: Boolean = true
)

class QiblaSensorManager(context: Context) {
    private val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as SensorManager

    fun azimuthFlow(): Flow<Float> = kotlinx.coroutines.flow.flow {
        compassReadingFlow().collect { emit(it.azimuth) }
    }

    fun compassReadingFlow(): Flow<CompassReading> = callbackFlow {
        val rotationSensor = sensorManager.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR)
        val accelSensor = sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
        val magnetSensor = sensorManager.getDefaultSensor(Sensor.TYPE_MAGNETIC_FIELD)
        val hasHardware = rotationSensor != null || (accelSensor != null && magnetSensor != null)
        if (!hasHardware) {
            trySend(CompassReading(azimuth = 0f, accuracy = SensorManager.SENSOR_STATUS_UNRELIABLE, hasSensor = false))
            awaitClose { }
            return@callbackFlow
        }

        val gravity = FloatArray(3)
        val geomagnetic = FloatArray(3)
        val rotationMatrix = FloatArray(9)
        val orientation = FloatArray(3)
        var lastAzimuth = 0f
        var currentAccuracy = SensorManager.SENSOR_STATUS_ACCURACY_MEDIUM

        val listener = object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent) {
                val rawAzimuth: Float? = when (event.sensor.type) {
                    Sensor.TYPE_ROTATION_VECTOR -> {
                        SensorManager.getRotationMatrixFromVector(rotationMatrix, event.values)
                        SensorManager.getOrientation(rotationMatrix, orientation)
                        Math.toDegrees(orientation[0].toDouble()).toFloat()
                    }
                    Sensor.TYPE_ACCELEROMETER -> {
                        System.arraycopy(event.values, 0, gravity, 0, 3)
                        if (SensorManager.getRotationMatrix(rotationMatrix, null, gravity, geomagnetic)) {
                            SensorManager.getOrientation(rotationMatrix, orientation)
                            Math.toDegrees(orientation[0].toDouble()).toFloat()
                        } else null
                    }
                    Sensor.TYPE_MAGNETIC_FIELD -> {
                        System.arraycopy(event.values, 0, geomagnetic, 0, 3)
                        if (SensorManager.getRotationMatrix(rotationMatrix, null, gravity, geomagnetic)) {
                            SensorManager.getOrientation(rotationMatrix, orientation)
                            Math.toDegrees(orientation[0].toDouble()).toFloat()
                        } else null
                    }
                    else -> null
                }
                rawAzimuth?.let {
                    val normalized = (it + 360f) % 360f
                    var delta = normalized - lastAzimuth
                    if (delta > 180f) delta -= 360f
                    if (delta < -180f) delta += 360f
                    lastAzimuth = (lastAzimuth + delta * 0.25f + 360f) % 360f
                    trySend(CompassReading(azimuth = lastAzimuth, accuracy = currentAccuracy, hasSensor = true))
                }
            }

            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {
                currentAccuracy = accuracy
                trySend(CompassReading(azimuth = lastAzimuth, accuracy = accuracy, hasSensor = true))
            }
        }

        if (rotationSensor != null) {
            sensorManager.registerListener(listener, rotationSensor, SensorManager.SENSOR_DELAY_UI)
        } else {
            accelSensor?.let { sensorManager.registerListener(listener, it, SensorManager.SENSOR_DELAY_UI) }
            magnetSensor?.let { sensorManager.registerListener(listener, it, SensorManager.SENSOR_DELAY_UI) }
        }

        awaitClose { sensorManager.unregisterListener(listener) }
    }
}
