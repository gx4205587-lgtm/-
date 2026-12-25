package com.example

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.HadramawtRegionsDatabase
import com.example.data.LocalUse24Hour
import com.example.data.SentWeatherAlertEntity
import com.example.data.WeatherCacheDb
import com.example.data.WeatherFetchOutcome
import com.example.data.WeatherRepository
import com.example.data.WeatherResponseMapper
import com.example.data.WeatherResponseMapper.toEntity
import com.example.data.WorldCityDatabase
import com.example.model.DailyForecastPoint
import com.example.model.HourlyForecastPoint
import com.example.model.WeatherAlertDeriver
import com.example.model.WeatherAlertDoc
import com.example.model.WeatherAlertSeverity
import com.example.model.WeatherAlertType
import com.example.model.WeatherCodeInterpreter
import com.example.model.WeatherForecastBundle
import com.example.ui.LocalAppStrings
import com.example.ui.UiState
import com.example.ui.WeatherHomeCard
import com.example.ui.stringsForLanguage
import com.example.ui.theme.NoorAlQuranTheme
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class WeatherSystemTest {

    @get:Rule
    val composeRule = createComposeRule()

    private lateinit var context: Context
    private lateinit var db: WeatherCacheDb

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        db = Room.inMemoryDatabaseBuilder(context, WeatherCacheDb::class.java)
            .allowMainThreadQueries()
            .build()
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun hadramawtAndYemenDatabaseContainsAllRequiredRegionsIncludingNahulah() {
        val loaded = WorldCityDatabase.loadCities(context)
        val namesAr = loaded.map { it.nameAr }

        val requiredHadramawt = listOf(
            "مدينة المكلا",
            "سيئون",
            "تريم",
            "شبام",
            "الشحر",
            "غيل باوزير",
            "دوعن",
            "القطن",
            "حورة",
            "نحولة",
            "ثمود",
            "رماه",
            "حجر",
            "العبر"
        )
        requiredHadramawt.forEach { expected ->
            assertTrue("Missing Hadramawt locality: $expected", namesAr.any { it.contains(expected) })
        }
        assertTrue(loaded.any {
            it.id == "ye_hadramawt_nahulah" &&
                it.zoneAr == HadramawtRegionsDatabase.ZONE_COAST_AR &&
                it.districtAr == "دوعن"
        })
        assertTrue(loaded.any { it.countryCode == "YE" && it.nameAr == "صنعاء" })
        assertTrue(loaded.any { it.countryCode == "YE" && it.nameAr == "عدن" })
    }

    @Test
    fun openMeteoJsonParsesIntoCompleteForecastBundle() {
        val json = """
            {
              "latitude": 15.9,
              "longitude": 48.8,
              "timezone": "Asia/Aden",
              "current": {
                "time": "2026-12-18T14:00",
                "temperature_2m": 31.4,
                "apparent_temperature": 33.0,
                "relative_humidity_2m": 42,
                "weather_code": 2,
                "is_day": 1,
                "cloud_cover": 35,
                "wind_speed_10m": 18.5,
                "wind_direction_10m": 90
              },
              "hourly": {
                "time": ["2026-12-18T14:00", "2026-12-18T15:00", "2026-12-18T16:00"],
                "temperature_2m": [31.4, 30.8, 29.2],
                "apparent_temperature": [33.0, 32.1, 30.0],
                "relative_humidity_2m": [42, 45, 50],
                "precipitation_probability": [10, 25, 80],
                "precipitation": [0.0, 0.2, 12.5],
                "cloud_cover": [35, 50, 85],
                "weather_code": [2, 61, 95],
                "wind_speed_10m": [18.5, 24.0, 48.0],
                "wind_direction_10m": [90, 110, 135]
              },
              "daily": {
                "time": ["2026-12-18", "2026-12-19"],
                "weather_code": [2, 95],
                "temperature_2m_max": [33.0, 29.5],
                "temperature_2m_min": [19.5, 18.0],
                "sunrise": ["2026-12-18T06:08", "2026-12-19T06:09"],
                "sunset": ["2026-12-18T17:28", "2026-12-19T17:29"],
                "precipitation_probability_max": [80, 90],
                "precipitation_sum": [12.7, 22.0],
                "wind_speed_10m_max": [48.0, 52.0]
              }
            }
        """.trimIndent()

        val dto = WeatherResponseMapper.parseForecastJson(json)
        assertNotNull(dto)
        val nahulah = HadramawtRegionsDatabase.allRegions.first { it.id == "ye_hadramawt_nahulah" }
        val bundle = WeatherResponseMapper.toBundle(dto!!, nahulah, "Open-Meteo WMO", fetchedAtMs = 1_700_000_000_000L)

        assertEquals("ye_hadramawt_nahulah", bundle.cityId)
        assertEquals(31.4, bundle.tempC, 0.01)
        assertEquals(33.0, bundle.tempMaxC, 0.01)
        assertEquals(19.5, bundle.tempMinC, 0.01)
        assertEquals("06:08", WeatherCodeInterpreter.extractHHmm(bundle.sunriseIso))
        assertEquals("17:28", WeatherCodeInterpreter.extractHHmm(bundle.sunsetIso))
        assertEquals(3, bundle.hourly.size)
        assertTrue(bundle.hourly[2].hasStormRisk)
        assertEquals(2, bundle.daily.size)
        assertTrue(bundle.daily[1].hasStormRisk)
        assertFalse(bundle.isFromCache)
    }

    @Test
    fun alertDeriverFiltersExpiredAndMarksAdminAdvisoriesNonOfficial() {
        val city = HadramawtRegionsDatabase.allRegions.first { it.id == "mukalla" }
        val nowMs = 1_700_000_000_000L
        val forecast = WeatherForecastBundle(
            cityId = city.id,
            cityNameAr = city.nameAr,
            cityNameEn = city.nameEn,
            regionAr = city.regionAr,
            regionEn = city.regionEn,
            timeZoneId = city.timeZoneId,
            tempC = 43.0,
            feelsLikeC = 45.0,
            tempMaxC = 43.0,
            tempMinC = 28.0,
            humidityPct = 60,
            windSpeedKmh = 52.0,
            windDirectionDeg = 180,
            precipProbPct = 20,
            cloudCoverPct = 20,
            weatherCode = 95,
            isDay = true,
            sunriseIso = "2026-12-18T06:00",
            sunsetIso = "2026-12-18T17:30",
            updatedAtMs = nowMs,
            providerName = "Open-Meteo WMO",
            isFromCache = false,
            hourly = listOf(
                HourlyForecastPoint(
                    timeIso = "2026-12-18T14:00",
                    epochMs = nowMs + 3_600_000L,
                    tempC = 43.0,
                    weatherCode = 95,
                    windSpeedKmh = 52.0
                )
            ),
            daily = listOf(DailyForecastPoint(dateIso = "2026-12-18", tempMaxC = 43.0, tempMinC = 28.0))
        )

        val activeAdminDoc = WeatherAlertDoc(
            id = "adm1",
            titleAr = "تنبيه رياح وأتربة",
            messageAr = "يرجى أخذ الحيطة على الطرق الساحلية",
            alertType = WeatherAlertType.ADMIN_ADVISORY.id,
            severity = WeatherAlertSeverity.HIGH.id,
            regionCityId = "hadramawt",
            active = true,
            isOfficial = true, // Even if true in raw doc, converter enforces isOfficial = false
            issuedAtMs = nowMs - 10_000L,
            expiresAtMs = nowMs + 3_600_000L
        )
        val expiredAdminDoc = WeatherAlertDoc(
            id = "adm_exp",
            titleAr = "تنبيه قديم منتهي",
            messageAr = "منتهي الصلاحية",
            regionCityId = "all",
            active = true,
            issuedAtMs = nowMs - 7_200_000L,
            expiresAtMs = nowMs - 1_000L
        )

        val alerts = WeatherAlertDeriver.buildActiveAlerts(
            forecast = forecast,
            adminAlerts = listOf(activeAdminDoc, expiredAdminDoc),
            city = city,
            nowMs = nowMs
        )

        assertTrue(alerts.any { it.type == WeatherAlertType.THUNDERSTORM && it.isOfficial })
        assertTrue(alerts.any { it.type == WeatherAlertType.STRONG_WIND && it.isOfficial })
        assertTrue(alerts.any { it.type == WeatherAlertType.HEATWAVE && it.isOfficial })

        val adminItem = alerts.firstOrNull { it.id == "admin_adm1" }
        assertNotNull(adminItem)
        assertFalse(adminItem!!.isOfficial)
        assertTrue(adminItem.sourceLabelAr.contains("وليس تحذيراً رسمياً"))
        assertFalse(alerts.any { it.id == "admin_adm_exp" })
    }

    @Test
    fun offlineModeReturnsCachedBundleOrExplicitFailureNeverFabricated() = runBlocking {
        val dao = db.weatherDao()
        val repo = WeatherRepository(dao = dao)
        val city = HadramawtRegionsDatabase.allRegions.first { it.id == "ye_hadramawt_seiyun" }

        // 1. Offline without cache -> Failure (zero fabrication)
        val noCacheOutcome = repo.fetchWeatherForCity(
            city = city,
            forceRefresh = true,
            isOnline = false,
            nowMs = 1_700_000_000_000L
        )
        assertTrue(noCacheOutcome is WeatherFetchOutcome.Failure)

        // 2. Store real cached snapshot, go offline -> Success flagged isFromCache = true
        val realCached = WeatherForecastBundle(
            cityId = city.id,
            cityNameAr = city.nameAr,
            cityNameEn = city.nameEn,
            regionAr = city.regionAr,
            regionEn = city.regionEn,
            timeZoneId = city.timeZoneId,
            tempC = 27.5,
            feelsLikeC = 28.0,
            tempMaxC = 32.0,
            tempMinC = 16.0,
            humidityPct = 35,
            windSpeedKmh = 12.0,
            windDirectionDeg = 45,
            precipProbPct = 5,
            cloudCoverPct = 10,
            weatherCode = 0,
            isDay = true,
            sunriseIso = "2026-12-18T06:05",
            sunsetIso = "2026-12-18T17:25",
            updatedAtMs = 1_700_000_000_000L,
            providerName = "Open-Meteo WMO",
            isFromCache = false
        )
        with(WeatherResponseMapper) {
            dao.upsertWeather(realCached.toEntity())
        }

        val cachedOutcome = repo.fetchWeatherForCity(
            city = city,
            forceRefresh = true,
            isOnline = false,
            nowMs = 1_700_000_500_000L
        )
        assertTrue(cachedOutcome is WeatherFetchOutcome.Success)
        val data = (cachedOutcome as WeatherFetchOutcome.Success).bundle
        assertTrue(data.isFromCache)
        assertEquals(27.5, data.tempC, 0.01)

        // 3. Sent alert dedupe in Room
        val dedupeKey = "wmo_rain_${city.id}_2026-12-18"
        assertEquals(0, dao.countSentAlert(dedupeKey))
        dao.markAlertSent(SentWeatherAlertEntity(dedupeKey, city.id, "heavy_rain", 1_700_000_000_000L))
        assertEquals(1, dao.countSentAlert(dedupeKey))
    }

    @Test
    fun weatherHomeCardDisplaysTelemetryAndCacheBadge() {
        val sampleBundle = WeatherForecastBundle(
            cityId = "ye_hadramawt_nahulah",
            cityNameAr = "نحولة",
            cityNameEn = "Nahulah",
            regionAr = "حضرموت",
            regionEn = "Hadramawt",
            timeZoneId = "Asia/Aden",
            tempC = 29.0,
            feelsLikeC = 30.0,
            tempMaxC = 33.0,
            tempMinC = 17.0,
            humidityPct = 40,
            windSpeedKmh = 14.0,
            windDirectionDeg = 90,
            precipProbPct = 15,
            cloudCoverPct = 25,
            weatherCode = 1,
            isDay = true,
            sunriseIso = "2026-12-18T06:06",
            sunsetIso = "2026-12-18T17:26",
            updatedAtMs = 1_700_000_000_000L,
            providerName = "Open-Meteo WMO",
            isFromCache = true
        )

        var clicked = false

        composeRule.setContent {
            NoorAlQuranTheme(themeMode = "light") {
                androidx.compose.runtime.CompositionLocalProvider(
                    LocalAppStrings provides stringsForLanguage("ar"),
                    LocalUse24Hour provides false
                ) {
                    WeatherHomeCard(
                        weatherUiState = UiState.Success(sampleBundle),
                        activeAlerts = emptyList(),
                        weatherEnabled = true,
                        isArabic = true,
                        use24Hour = false,
                        onOpenWeather = { clicked = true },
                        onRefresh = {}
                    )
                }
            }
        }

        composeRule.onNodeWithTag("home_weather_card").assertIsDisplayed()
        composeRule.onNodeWithTag("home_weather_cache_badge", useUnmergedTree = true).assertIsDisplayed()
        composeRule.onNodeWithText("29°", useUnmergedTree = true).assertIsDisplayed()
        composeRule.onNodeWithTag("home_weather_card").performClick()
        assertTrue(clicked)
    }

    @Test
    fun weatherHomeCardHiddenWhenDisabledByAdmin() {
        val sampleBundle = WeatherForecastBundle(
            cityId = "ye_hadramawt_nahulah",
            cityNameAr = "نحولة",
            cityNameEn = "Nahulah",
            regionAr = "حضرموت",
            regionEn = "Hadramawt",
            timeZoneId = "Asia/Aden",
            tempC = 29.0,
            feelsLikeC = 30.0,
            tempMaxC = 33.0,
            tempMinC = 17.0,
            humidityPct = 40,
            windSpeedKmh = 14.0,
            windDirectionDeg = 90,
            precipProbPct = 15,
            cloudCoverPct = 25,
            weatherCode = 1,
            isDay = true,
            sunriseIso = "2026-12-18T06:06",
            sunsetIso = "2026-12-18T17:26",
            updatedAtMs = 1_700_000_000_000L,
            providerName = "Open-Meteo WMO",
            isFromCache = false
        )

        composeRule.setContent {
            NoorAlQuranTheme(themeMode = "light") {
                androidx.compose.runtime.CompositionLocalProvider(
                    LocalAppStrings provides stringsForLanguage("ar"),
                    LocalUse24Hour provides false
                ) {
                    WeatherHomeCard(
                        weatherUiState = UiState.Success(sampleBundle),
                        activeAlerts = emptyList(),
                        weatherEnabled = false,
                        isArabic = true,
                        use24Hour = false,
                        onOpenWeather = {},
                        onRefresh = {}
                    )
                }
            }
        }
        assertEquals(0, composeRule.onAllNodesWithTag("home_weather_card").fetchSemanticsNodes().size)
    }
}
