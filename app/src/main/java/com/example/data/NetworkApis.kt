package com.example.data

import com.squareup.moshi.JsonClass
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import retrofit2.http.GET
import retrofit2.http.Path
import retrofit2.http.Query
import java.util.concurrent.TimeUnit

@JsonClass(generateAdapter = true)
data class SurahListResponse(val code: Int = 0, val data: List<SurahDto> = emptyList())

@JsonClass(generateAdapter = true)
data class SurahDto(
    val number: Int = 0,
    val name: String = "",
    val englishName: String = "",
    val englishNameTranslation: String = "",
    val revelationType: String = "",
    val numberOfAyahs: Int = 0
)

@JsonClass(generateAdapter = true)
data class MultiEditionSurahResponse(val code: Int = 0, val data: List<EditionSurahDto> = emptyList())

@JsonClass(generateAdapter = true)
data class EditionSurahDto(
    val number: Int = 0,
    val name: String = "",
    val englishName: String = "",
    val ayahs: List<AyahDto> = emptyList(),
    val edition: EditionInfoDto? = null
)

@JsonClass(generateAdapter = true)
data class EditionInfoDto(val identifier: String = "", val name: String = "", val language: String = "")

@JsonClass(generateAdapter = true)
data class AyahDto(
    val number: Int = 0,
    val text: String = "",
    val numberInSurah: Int = 0,
    val juz: Int = 1,
    val hizbQuarter: Int = 1,
    val page: Int = 1,
    val surah: SurahDto? = null
)

@JsonClass(generateAdapter = true)
data class SingleAyahResponse(val code: Int = 0, val data: AyahDto? = null)

@JsonClass(generateAdapter = true)
data class PageResponse(val code: Int = 0, val data: PageDataDto? = null)

@JsonClass(generateAdapter = true)
data class PageDataDto(val number: Int = 0, val ayahs: List<AyahDto> = emptyList())

@JsonClass(generateAdapter = true)
data class SearchResponse(val code: Int = 0, val data: SearchDataDto? = null)

@JsonClass(generateAdapter = true)
data class SearchDataDto(val count: Int = 0, val matches: List<SearchMatchDto> = emptyList())

@JsonClass(generateAdapter = true)
data class SearchMatchDto(
    val number: Int = 0,
    val text: String = "",
    val numberInSurah: Int = 0,
    val surah: SurahDto? = null
)

@JsonClass(generateAdapter = true)
data class FullQuranResponse(val code: Int = 0, val data: FullQuranDataDto? = null)

@JsonClass(generateAdapter = true)
data class FullQuranDataDto(
    val surahs: List<FullSurahDto> = emptyList(),
    val edition: EditionInfoDto? = null
)

@JsonClass(generateAdapter = true)
data class FullSurahDto(
    val number: Int = 0,
    val name: String = "",
    val englishName: String = "",
    val englishNameTranslation: String = "",
    val revelationType: String = "",
    val ayahs: List<AyahDto> = emptyList()
)

interface AlQuranApi {
    @GET("v1/surah")
    suspend fun getAllSurahs(): SurahListResponse

    @GET("v1/surah/{number}/editions/{editions}")
    suspend fun getSurahEditions(
        @Path("number") surahNumber: Int,
        @Path("editions") editions: String
    ): MultiEditionSurahResponse

    @GET("v1/quran/{edition}")
    suspend fun getFullQuranEdition(@Path("edition") edition: String): FullQuranResponse

    @GET("v1/page/{page}/quran-uthmani")
    suspend fun getMushafPage(@Path("page") page: Int): PageResponse

    @GET("v1/juz/{juz}/quran-uthmani")
    suspend fun getJuz(@Path("juz") juz: Int): PageResponse

    @GET("v1/ayah/{ref}/quran-uthmani")
    suspend fun getAyah(@Path("ref") ref: String): SingleAyahResponse

    @GET("v1/search/{keyword}/all/quran-uthmani")
    suspend fun searchQuran(@Path("keyword") keyword: String): SearchResponse
}

@JsonClass(generateAdapter = true)
data class AladhanResponse(val code: Int = 0, val data: AladhanDataDto? = null)

@JsonClass(generateAdapter = true)
data class AladhanDataDto(val timings: TimingsDto? = null, val date: DateDto? = null)

@JsonClass(generateAdapter = true)
data class TimingsDto(
    val Fajr: String = "",
    val Sunrise: String = "",
    val Dhuhr: String = "",
    val Asr: String = "",
    val Maghrib: String = "",
    val Isha: String = ""
)

@JsonClass(generateAdapter = true)
data class DateDto(val readable: String = "", val hijri: HijriDto? = null)

@JsonClass(generateAdapter = true)
data class HijriDto(
    val day: String = "",
    val year: String = "",
    val month: HijriMonthDto? = null
)

@JsonClass(generateAdapter = true)
data class HijriMonthDto(val ar: String = "", val en: String = "")

interface AladhanApi {
    @GET("v1/timings/{timestamp}")
    suspend fun getTimings(
        @Path("timestamp") epochSeconds: Long,
        @Query("latitude") latitude: Double,
        @Query("longitude") longitude: Double,
        @Query("method") method: Int = 4,
        @Query("school") school: Int = 0,
        @Query("latitudeAdjustmentMethod") latitudeAdjustmentMethod: Int = 3,
        @Query("timezonestring") timeZoneString: String? = null
    ): AladhanResponse
}

@JsonClass(generateAdapter = true)
data class GeocodingResponse(val results: List<GeocodingResultDto> = emptyList())

@JsonClass(generateAdapter = true)
data class GeocodingResultDto(
    val id: Long = 0L,
    val name: String = "",
    val latitude: Double = 0.0,
    val longitude: Double = 0.0,
    val country: String = "",
    val country_code: String = "",
    val admin1: String = "",
    val timezone: String = ""
)

interface OpenMeteoGeocodingApi {
    @GET("v1/search")
    suspend fun searchCity(
        @Query("name") query: String,
        @Query("count") count: Int = 10,
        @Query("language") language: String = "ar",
        @Query("format") format: String = "json"
    ): GeocodingResponse
}

@JsonClass(generateAdapter = true)
data class OpenMeteoCurrentDto(
    val time: String = "",
    val temperature_2m: Double = 0.0,
    val relative_humidity_2m: Int = 0,
    val apparent_temperature: Double = 0.0,
    val is_day: Int = 1,
    val precipitation: Double = 0.0,
    val weather_code: Int = 0,
    val cloud_cover: Int = 0,
    val wind_speed_10m: Double = 0.0,
    val wind_direction_10m: Int = 0
)

@JsonClass(generateAdapter = true)
data class OpenMeteoHourlyDto(
    val time: List<String> = emptyList(),
    val temperature_2m: List<Double> = emptyList(),
    val relative_humidity_2m: List<Int> = emptyList(),
    val apparent_temperature: List<Double> = emptyList(),
    val precipitation_probability: List<Int?> = emptyList(),
    val precipitation: List<Double?> = emptyList(),
    val weather_code: List<Int?> = emptyList(),
    val cloud_cover: List<Int?> = emptyList(),
    val wind_speed_10m: List<Double?> = emptyList(),
    val wind_direction_10m: List<Int?> = emptyList()
)

@JsonClass(generateAdapter = true)
data class OpenMeteoDailyDto(
    val time: List<String> = emptyList(),
    val weather_code: List<Int?> = emptyList(),
    val temperature_2m_max: List<Double?> = emptyList(),
    val temperature_2m_min: List<Double?> = emptyList(),
    val sunrise: List<String> = emptyList(),
    val sunset: List<String> = emptyList(),
    val precipitation_sum: List<Double?> = emptyList(),
    val precipitation_probability_max: List<Int?> = emptyList(),
    val wind_speed_10m_max: List<Double?> = emptyList()
)

@JsonClass(generateAdapter = true)
data class OpenMeteoForecastResponse(
    val latitude: Double = 0.0,
    val longitude: Double = 0.0,
    val timezone: String = "",
    val current: OpenMeteoCurrentDto? = null,
    val hourly: OpenMeteoHourlyDto? = null,
    val daily: OpenMeteoDailyDto? = null
)

interface OpenMeteoWeatherApi {
    @GET("v1/forecast")
    suspend fun getForecast(
        @Query("latitude") latitude: Double,
        @Query("longitude") longitude: Double,
        @Query("timezone") timeZone: String = "auto",
        @Query("forecast_days") forecastDays: Int = 7,
        @Query("current") current: String = "temperature_2m,relative_humidity_2m,apparent_temperature,is_day,precipitation,weather_code,cloud_cover,wind_speed_10m,wind_direction_10m",
        @Query("hourly") hourly: String = "temperature_2m,relative_humidity_2m,apparent_temperature,precipitation_probability,precipitation,weather_code,cloud_cover,wind_speed_10m,wind_direction_10m",
        @Query("daily") daily: String = "weather_code,temperature_2m_max,temperature_2m_min,sunrise,sunset,precipitation_sum,precipitation_probability_max,wind_speed_10m_max"
    ): OpenMeteoForecastResponse
}

@JsonClass(generateAdapter = true)
data class Mp3QuranRadiosResponse(val radios: List<Mp3QuranRadioDto> = emptyList())

@JsonClass(generateAdapter = true)
data class Mp3QuranRadioDto(
    val id: Int = 0,
    val name: String = "",
    val url: String = ""
)

interface Mp3QuranApi {
    @GET("api/v3/radios")
    suspend fun getRadios(@Query("language") language: String = "ar"): Mp3QuranRadiosResponse
}

object NetworkModule {
    internal val moshi: Moshi by lazy {
        Moshi.Builder()
            .addLast(KotlinJsonAdapterFactory())
            .build()
    }

    internal val okHttp: OkHttpClient by lazy {
        val logging = HttpLoggingInterceptor().apply { level = HttpLoggingInterceptor.Level.BASIC }
        OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(25, TimeUnit.SECONDS)
            .addInterceptor { chain ->
                val req = chain.request().newBuilder()
                    .header("User-Agent", "Mozilla/5.0 (Linux; Android 13) NoorAlHijrain/1.0")
                    .build()
                chain.proceed(req)
            }
            .addInterceptor(logging)
            .build()
    }

    val alQuranApi: AlQuranApi by lazy {
        Retrofit.Builder()
            .baseUrl("https://api.alquran.cloud/")
            .client(okHttp)
            .addConverterFactory(MoshiConverterFactory.create(moshi))
            .build()
            .create(AlQuranApi::class.java)
    }

    val aladhanApi: AladhanApi by lazy {
        Retrofit.Builder()
            .baseUrl("https://api.aladhan.com/")
            .client(okHttp)
            .addConverterFactory(MoshiConverterFactory.create(moshi))
            .build()
            .create(AladhanApi::class.java)
    }

    val mp3QuranApi: Mp3QuranApi by lazy {
        Retrofit.Builder()
            .baseUrl("https://www.mp3quran.net/")
            .client(okHttp)
            .addConverterFactory(MoshiConverterFactory.create(moshi))
            .build()
            .create(Mp3QuranApi::class.java)
    }

    val geocodingApi: OpenMeteoGeocodingApi by lazy {
        Retrofit.Builder()
            .baseUrl("https://geocoding-api.open-meteo.com/")
            .client(okHttp)
            .addConverterFactory(MoshiConverterFactory.create(moshi))
            .build()
            .create(OpenMeteoGeocodingApi::class.java)
    }

    val weatherApi: OpenMeteoWeatherApi by lazy {
        Retrofit.Builder()
            .baseUrl("https://api.open-meteo.com/")
            .client(okHttp)
            .addConverterFactory(MoshiConverterFactory.create(moshi))
            .build()
            .create(OpenMeteoWeatherApi::class.java)
    }
}
