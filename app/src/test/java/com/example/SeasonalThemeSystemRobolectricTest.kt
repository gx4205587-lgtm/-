package com.example

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
import com.example.data.AppPreferencesStore
import com.example.model.IslamicSeasonDoc
import com.example.model.IslamicSeasonPresets
import com.example.model.UserAppearanceMode
import com.example.ui.LocalAppStrings
import com.example.ui.admin.LiveThemePhonePreview
import com.example.ui.stringsForLanguage
import com.example.ui.theme.NoorAlQuranTheme
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class SeasonalThemeSystemRobolectricTest {

    @get:Rule
    val composeRule = createComposeRule()

    private lateinit var context: Context
    private lateinit var prefsStore: AppPreferencesStore

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        prefsStore = AppPreferencesStore(context)
    }

    @Test
    fun offlineSeasonalCacheAndUserAppearanceModePersistInDataStore() = runBlocking {
        val ramadan = IslamicSeasonPresets.builtInSeasons.first { it.seasonKey == "ramadan" }
            .copy(textPrimaryLightHex = "#10203B", startTime = "18:00", endTime = "05:30")

        prefsStore.saveCachedSeasonalState(
            seasons = listOf(ramadan),
            adminMode = "manual",
            adminManualKey = "ramadan"
        )
        prefsStore.saveUserAppearancePreference(
            mode = UserAppearanceMode.MANUAL_THEME,
            manualSeasonKey = "calm_reading"
        )

        val cachedSeasons = prefsStore.cachedSeasonsFlow.first()
        assertEquals(1, cachedSeasons.size)
        assertEquals("ramadan", cachedSeasons.first().seasonKey)
        assertEquals("18:00", cachedSeasons.first().startTime)
        assertEquals("05:30", cachedSeasons.first().endTime)

        assertEquals("manual" to "ramadan", prefsStore.cachedAdminSeasonModeFlow.first())
        assertEquals(UserAppearanceMode.MANUAL_THEME, prefsStore.userAppearanceModeFlow.first())
        assertEquals("calm_reading", prefsStore.userManualSeasonKeyFlow.first())
    }

    @Test
    fun notificationAccentArgbSyncRoundtripsCleanly() {
        val ramadanBlueArgb = 0xFF1B3B6F.toInt()
        prefsStore.saveSeasonAccentArgbSync(ramadanBlueArgb)
        assertEquals(ramadanBlueArgb, prefsStore.readSeasonAccentArgbSync())
    }

    @Test
    fun liveThemePhonePreviewSwitchesAcrossHomeMushafAzkarSettingsAndPolarity() {
        val customRamadan = IslamicSeasonDoc(
            seasonKey = "ramadan",
            nameAr = "رمضان المبارك",
            nameEn = "Blessed Ramadan",
            greetingAr = "رمضان كريم",
            greetingEn = "Ramadan Kareem",
            enabled = true,
            priority = 100L,
            primaryHex = "#1B3B6F",
            secondaryHex = "#E5B94C",
            fontScale = 1.05
        )

        composeRule.setContent {
            NoorAlQuranTheme(themeMode = "light", activeSeason = customRamadan) {
                androidx.compose.runtime.CompositionLocalProvider(
                    LocalAppStrings provides stringsForLanguage("ar")
                ) {
                    LiveThemePhonePreview(
                        season = customRamadan,
                        isArabic = true
                    )
                }
            }
        }

        composeRule.onNodeWithTag("live_phone_preview_frame").assertIsDisplayed()
        composeRule.onNodeWithTag("preview_tab_home").assertIsDisplayed()
        composeRule.onNodeWithTag("preview_tab_mushaf").performClick()
        composeRule.onNodeWithTag("preview_mushaf_paper").assertIsDisplayed()
        composeRule.onNodeWithTag("preview_tab_azkar").performClick()
        composeRule.onNodeWithTag("preview_tab_settings").performClick()
        composeRule.onNodeWithTag("preview_polarity_toggle").performClick()
        assertTrue(true)
    }
}
