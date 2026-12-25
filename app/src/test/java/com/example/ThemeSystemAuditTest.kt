package com.example

import android.content.Context
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.unit.LayoutDirection
import androidx.test.core.app.ApplicationProvider
import com.example.data.AppPreferencesStore
import com.example.data.LocalUse24Hour
import com.example.model.IslamicSeasonDoc
import com.example.model.IslamicSeasonPresets
import com.example.model.IslamicSeasonResolver
import com.example.model.PrayerTimesData
import com.example.model.SeasonActivationReason
import com.example.model.UserAppearanceMode
import com.example.model.WeatherForecastBundle
import com.example.ui.HomePrayerTimesCard
import com.example.ui.LocalAppStrings
import com.example.ui.UiState
import com.example.ui.WeatherHomeCard
import com.example.ui.components.NoorCard
import com.example.ui.stringsForLanguage
import com.example.ui.theme.LocalSeasonalThemeSpec
import com.example.ui.theme.NoorAlQuranTheme
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class ThemeSystemAuditTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val requiredThemeKeys = listOf(
        "default",
        "emerald_gold",
        "ramadan",
        "eid_fitr",
        "eid_adha",
        "hajj",
        "arafah",
        "winter",
        "summer",
        "night_serenity",
        "daylight",
        "calm_reading"
    )

    @Test
    fun allRequiredThemes_existAndPassReadabilityChecks() {
        val byKey = IslamicSeasonPresets.allPresets.associateBy { it.seasonKey }
        requiredThemeKeys.forEach { key ->
            val theme = byKey[key]
            assertTrue("Required theme '$key' must exist in presets", theme != null)
            val report = IslamicSeasonResolver.validateThemeReadability(theme!!)
            assertTrue(
                "Theme '$key' failed readability: light=${report.lightTextContrast}, dark=${report.darkTextContrast}, warnings=${report.warningsEn}",
                report.isValid
            )
        }
    }

    @Test
    fun liveThemeSwitching_updatesColorSchemeAndSeasonSpecWithoutRestart() {
        val byKey = IslamicSeasonPresets.allPresets.associateBy { it.seasonKey }
        var activeTheme by mutableStateOf(byKey.getValue("default"))
        var activeMode by mutableStateOf("light")
        var observedPrimary by mutableStateOf(Color.Unspecified)
        var observedBg by mutableStateOf(Color.Unspecified)
        var observedSeasonKey by mutableStateOf("")
        var observedRadius by mutableStateOf(0f)

        composeRule.setContent {
            CompositionLocalProvider(
                LocalLayoutDirection provides LayoutDirection.Rtl,
                LocalAppStrings provides stringsForLanguage("ar")
            ) {
                NoorAlQuranTheme(
                    themeMode = activeMode,
                    activeSeason = activeTheme,
                    wrapInBackgroundSurface = true
                ) {
                    val spec = LocalSeasonalThemeSpec.current
                    observedPrimary = MaterialTheme.colorScheme.primary
                    observedBg = MaterialTheme.colorScheme.background
                    observedSeasonKey = spec.activeSeason.seasonKey
                    observedRadius = spec.cardCornerRadiusDp
                    NoorCard(modifier = Modifier.testTag("audit_theme_card")) {
                        Text(activeTheme.nameAr)
                    }
                }
            }
        }

        // Verify switching through EVERY required theme updates composition immediately
        var lastPrimaryArgb = observedPrimary.toArgb()
        requiredThemeKeys.forEach { key ->
            val theme = byKey.getValue(key)
            val mode = when (theme.preferredDarkMode) {
                "dark" -> "dark"
                "light" -> "light"
                else -> if (key == "night_serenity") "dark" else "light"
            }
            composeRule.runOnIdle {
                activeTheme = theme
                activeMode = mode
            }
            composeRule.waitForIdle()
            assertEquals("Active season key should switch live to $key", key, observedSeasonKey)
            if (mode == "dark") {
                assertTrue("Dark theme $key should have dark background luminance", observedBg.luminance() < 0.25f)
            } else {
                assertTrue("Light theme $key should have light background luminance", observedBg.luminance() > 0.55f)
            }
            assertTrue("Card corner radius must be valid for $key", observedRadius >= 8f)
            composeRule.onNodeWithTag("audit_theme_card").assertIsDisplayed()
            if (key == "ramadan") {
                assertNotEquals("Ramadan primary must differ from default", lastPrimaryArgb, observedPrimary.toArgb())
            }
            lastPrimaryArgb = observedPrimary.toArgb()
        }
    }

    @Test
    fun independentPolarityToggle_preservesPinnedManualTheme() {
        val ramadanLight = IslamicSeasonResolver.resolve(
            remoteSeasons = emptyList(),
            seasonMode = "auto",
            manualSeasonKey = "",
            userAppearanceMode = UserAppearanceMode.MANUAL_THEME,
            userManualSeasonKey = "ramadan",
            userThemePolarity = UserAppearanceMode.POLARITY_LIGHT
        )
        assertEquals("ramadan", ramadanLight.season.seasonKey)
        assertEquals("light", ramadanLight.effectiveThemeMode)

        val daylightDark = IslamicSeasonResolver.resolve(
            remoteSeasons = emptyList(),
            seasonMode = "auto",
            manualSeasonKey = "",
            userAppearanceMode = UserAppearanceMode.MANUAL_THEME,
            userManualSeasonKey = "daylight",
            userThemePolarity = UserAppearanceMode.POLARITY_DARK
        )
        assertEquals("daylight", daylightDark.season.seasonKey)
        assertEquals("dark", daylightDark.effectiveThemeMode)

        val nightFollow = IslamicSeasonResolver.resolve(
            remoteSeasons = emptyList(),
            seasonMode = "auto",
            manualSeasonKey = "",
            userAppearanceMode = UserAppearanceMode.MANUAL_THEME,
            userManualSeasonKey = "night_serenity",
            userThemePolarity = UserAppearanceMode.POLARITY_FOLLOW
        )
        assertEquals("night_serenity", nightFollow.season.seasonKey)
        assertEquals("dark", nightFollow.effectiveThemeMode)

        // Top-level LIGHT/DARK mode also preserves a pinned manual theme
        val topLevelDarkPinned = IslamicSeasonResolver.resolve(
            remoteSeasons = emptyList(),
            seasonMode = "auto",
            manualSeasonKey = "",
            userAppearanceMode = UserAppearanceMode.DARK,
            userManualSeasonKey = "emerald_gold"
        )
        assertEquals("emerald_gold", topLevelDarkPinned.season.seasonKey)
        assertEquals("dark", topLevelDarkPinned.effectiveThemeMode)
    }

    @Test
    fun meteorologicalAndHijriAutoActivation_workCorrectly() {
        assertTrue(IslamicSeasonResolver.matchesMeteorologicalSeason("winter", "2026-01-15"))
        assertTrue(IslamicSeasonResolver.matchesMeteorologicalSeason("winter", "2026-12-25"))
        assertTrue(IslamicSeasonResolver.matchesMeteorologicalSeason("spring", "2026-04-10"))
        assertTrue(IslamicSeasonResolver.matchesMeteorologicalSeason("summer", "2026-07-20"))
        assertTrue(IslamicSeasonResolver.matchesMeteorologicalSeason("autumn", "2026-10-15"))

        val regularDayResolved = IslamicSeasonResolver.resolve(
            remoteSeasons = emptyList(),
            seasonMode = "auto",
            manualSeasonKey = "",
            todayIso = "2026-07-15",
            dayOfWeek = 4, // Wednesday (not Friday)
            nowTimeHHmm = "12:00",
            hijriMonthOverride = 2, // Safar (no Hijri holiday)
            hijriDayOverride = 15,
            userAppearanceMode = UserAppearanceMode.AUTO_SEASONAL
        )
        assertEquals(IslamicSeasonPresets.KEY_DEFAULT, regularDayResolved.season.seasonKey)

        val ramadanResolved = IslamicSeasonResolver.resolve(
            remoteSeasons = emptyList(),
            seasonMode = "auto",
            manualSeasonKey = "",
            todayIso = "2026-01-15",
            dayOfWeek = 5, // Thursday
            nowTimeHHmm = "12:00",
            hijriMonthOverride = 9, // Ramadan
            hijriDayOverride = 5,
            userAppearanceMode = UserAppearanceMode.AUTO_SEASONAL
        )
        assertEquals("ramadan", ramadanResolved.season.seasonKey)
    }

    @Test
    fun adminModeAndUserManualOverride_followPrecedenceRules() {
        val customAdminTheme = IslamicSeasonPresets.builtInSeasons.first { it.seasonKey == "eid_fitr" }
            .copy(enabled = true)

        val adminWinsForAutoUser = IslamicSeasonResolver.resolve(
            remoteSeasons = listOf(customAdminTheme),
            seasonMode = "manual",
            manualSeasonKey = "eid_fitr",
            userAppearanceMode = UserAppearanceMode.AUTO_SEASONAL
        )
        assertEquals("eid_fitr", adminWinsForAutoUser.season.seasonKey)
        assertEquals(SeasonActivationReason.MANUAL_OVERRIDE, adminWinsForAutoUser.reason)

        val userOverridesAdmin = IslamicSeasonResolver.resolve(
            remoteSeasons = listOf(customAdminTheme),
            seasonMode = "manual",
            manualSeasonKey = "eid_fitr",
            userAppearanceMode = UserAppearanceMode.MANUAL_THEME,
            userManualSeasonKey = "emerald_gold"
        )
        assertEquals("emerald_gold", userOverridesAdmin.season.seasonKey)
        assertEquals(SeasonActivationReason.USER_MANUAL_OVERRIDE, userOverridesAdmin.reason)

        val qadrDay = IslamicSeasonResolver.resolve(
            remoteSeasons = emptyList(),
            seasonMode = "auto",
            manualSeasonKey = "",
            todayIso = "2026-03-17",
            dayOfWeek = 3,
            nowTimeHHmm = "22:00",
            hijriMonthOverride = 9,
            hijriDayOverride = 27,
            userAppearanceMode = UserAppearanceMode.AUTO_SEASONAL
        )
        assertEquals("laylat_al_qadr", qadrDay.season.seasonKey)
    }

    @Test
    fun preferencesStore_persistsThemeOfflineAndDoesNotWipeCachedSeasons() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val store = AppPreferencesStore(context)

        store.saveUserAppearancePreference(
            mode = UserAppearanceMode.MANUAL_THEME,
            manualSeasonKey = "emerald_gold",
            polarity = UserAppearanceMode.POLARITY_DARK
        )
        store.saveCloudThemeSyncEnabled(true)

        assertEquals(UserAppearanceMode.MANUAL_THEME, store.userAppearanceModeFlow.first())
        assertEquals("emerald_gold", store.userManualSeasonKeyFlow.first())
        assertEquals(UserAppearanceMode.POLARITY_DARK, store.userThemePolarityFlow.first())
        assertTrue(store.cloudThemeSyncEnabledFlow.first())

        val cachedDoc = IslamicSeasonDoc(
            seasonKey = "custom_eid",
            nameAr = "ثيم العيد المخصص",
            nameEn = "Custom Eid",
            primaryHex = "#0E7490",
            secondaryHex = "#F0B429",
            enabled = true
        )
        store.saveCachedSeasonalState(
            seasons = listOf(cachedDoc),
            adminMode = "manual",
            adminManualKey = "custom_eid"
        )

        store.saveCachedSeasonalState(
            seasons = emptyList(),
            adminMode = "auto",
            adminManualKey = ""
        )
        store.updateCachedAdminSeasonMode(adminMode = "manual", adminManualKey = "ramadan")

        val reloadedSeasons = store.cachedSeasonsFlow.first()
        assertTrue("Cached seasons must not be wiped by empty snapshot", reloadedSeasons.any { it.seasonKey == "custom_eid" })
        val (adminMode, adminKey) = store.cachedAdminSeasonModeFlow.first()
        assertEquals("manual", adminMode)
        assertEquals("ramadan", adminKey)
    }

    @Test
    fun multipleComponents_renderAndRecomposeCleanlyAcrossThemes() {
        val byKey = IslamicSeasonPresets.allPresets.associateBy { it.seasonKey }
        var activeSeason by mutableStateOf(byKey.getValue("emerald_gold"))
        var activeMode by mutableStateOf("light")

        val samplePrayerData = PrayerTimesData(
            fajr = "04:55",
            sunrise = "06:12",
            dhuhr = "12:02",
            asr = "15:18",
            maghrib = "17:52",
            isha = "19:22",
            hijriDay = "10",
            hijriMonthAr = "جمادى الآخرة",
            hijriMonthEn = "Jumada al-Thani",
            hijriYear = "1448",
            gregorianDate = "2026-12-21",
            cityLabelAr = "سيئون",
            cityLabelEn = "Seiyun",
            latitude = 15.94,
            longitude = 48.78
        )
        val sampleWeather = WeatherForecastBundle(
            cityId = "ye_hadramawt_seiyun",
            cityNameAr = "سيئون",
            cityNameEn = "Seiyun",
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
            sunriseIso = "2026-12-21T06:06",
            sunsetIso = "2026-12-21T17:26",
            updatedAtMs = 1_700_000_000_000L,
            providerName = "Open-Meteo WMO",
            isFromCache = false
        )

        composeRule.setContent {
            CompositionLocalProvider(
                LocalLayoutDirection provides LayoutDirection.Rtl,
                LocalAppStrings provides stringsForLanguage("ar"),
                LocalUse24Hour provides false
            ) {
                NoorAlQuranTheme(
                    themeMode = activeMode,
                    activeSeason = activeSeason,
                    wrapInBackgroundSurface = true
                ) {
                    Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                        HomePrayerTimesCard(
                            cityLabel = "سيئون",
                            prayerData = samplePrayerData,
                            nextPrayerKey = "asr",
                            nextPrayerTimeFormatted = "03:18 م",
                            remainingCountdown = "01:24:10",
                            currentTimeFormatted = "01:53 م",
                            hijriDateLabel = "10 جمادى الآخرة 1448 هـ",
                            isRefreshingLocation = false,
                            isArabic = true,
                            use24Hour = false,
                            onViewAllPrayers = {},
                            onRefreshLocation = {}
                        )
                        WeatherHomeCard(
                            weatherUiState = UiState.Success(sampleWeather),
                            activeAlerts = emptyList(),
                            weatherEnabled = true,
                            isArabic = true,
                            use24Hour = false,
                            onOpenWeather = {},
                            onRefresh = {}
                        )
                    }
                }
            }
        }

        listOf(
            "emerald_gold" to "light",
            "ramadan" to "dark",
            "winter" to "light",
            "daylight" to "light",
            "night_serenity" to "dark"
        ).forEach { (key, mode) ->
            composeRule.runOnIdle {
                activeSeason = byKey.getValue(key)
                activeMode = mode
            }
            composeRule.waitForIdle()
            composeRule.onNodeWithTag("home_next_prayer_card").performScrollTo().assertIsDisplayed()
            composeRule.onNodeWithTag("home_weather_card").performScrollTo().assertIsDisplayed()
        }
    }
}
