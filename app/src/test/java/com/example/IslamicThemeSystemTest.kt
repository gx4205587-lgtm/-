package com.example

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.example.model.IslamicSeasonPresets
import com.example.model.IslamicSeasonResolver
import com.example.model.IslamicThemePolicy
import com.example.model.IslamicThemePolicyStore
import com.example.model.SeasonActivationReason
import com.example.model.UserAppearanceMode
import com.example.ui.admin.AdminThemePolicyPanel
import com.example.ui.theme.IslamicThemeManager
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File
import java.util.Calendar

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class IslamicThemeSystemTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun allRequestedIslamicThemes_existAndHaveReadableContrast() {
        val requiredKeys = listOf(
            "emerald_gold",
            "black_gold",
            "islamic_turquoise",
            "classic_ivory",
            "midnight_navy",
            "nature_green",
            "ramadan",
            "last_ten_ramadan",
            "laylat_al_qadr",
            "eid_fitr",
            "eid_adha",
            "hajj",
            "arafah",
            "friday",
            "calm_reading"
        )
        val byKey = IslamicSeasonPresets.allPresets.associateBy { it.seasonKey }
        requiredKeys.forEach { key ->
            val theme = byKey[key]
            assertNotNull("Missing theme preset: $key", theme)
            val report = IslamicSeasonResolver.validateThemeReadability(theme!!)
            assertTrue("Light contrast < 4.5 for $key: ${report.lightTextContrast}", report.lightTextContrast >= 4.5)
            assertTrue("Dark contrast < 4.5 for $key: ${report.darkTextContrast}", report.darkTextContrast >= 4.5)
        }
    }

    @Test
    fun themePolicyPriority_enforcesAdminForce_thenUser_thenSeasonal_thenAudienceDefault() {
        val policyBase = IslamicThemePolicy(
            allowUserThemeSelection = true,
            forceAdminTheme = false,
            forcedThemeKey = "black_gold",
            defaultGuestThemeKey = "classic_ivory",
            defaultRegisteredThemeKey = "islamic_turquoise",
            autoSeasonalEnabled = true
        )

        // 1. Force Admin beats User & Seasonal
        val forced = IslamicThemeManager.resolveAppTheme(
            policy = policyBase.copy(forceAdminTheme = true),
            isGuest = true,
            remoteSeasons = emptyList(),
            seasonMode = "auto",
            manualSeasonKey = "",
            userAppearanceMode = UserAppearanceMode.MANUAL_THEME,
            userManualSeasonKey = "nature_green"
        )
        assertEquals("black_gold", forced.season.seasonKey)
        assertEquals(SeasonActivationReason.ADMIN_FORCED, forced.reason)

        // 2. User pick beats Seasonal when allowed
        val userPick = IslamicThemeManager.resolveAppTheme(
            policy = policyBase,
            isGuest = true,
            remoteSeasons = emptyList(),
            seasonMode = "auto",
            manualSeasonKey = "",
            userAppearanceMode = UserAppearanceMode.MANUAL_THEME,
            userManualSeasonKey = "nature_green"
        )
        assertEquals("nature_green", userPick.season.seasonKey)
        assertEquals(SeasonActivationReason.USER_MANUAL_OVERRIDE, userPick.reason)

        // 3. Disabling user selection falls through to Friday / Audience default
        val blockedUser = IslamicSeasonResolver.resolveWithPolicy(
            policy = policyBase.copy(allowUserThemeSelection = false),
            isGuest = true,
            remoteSeasons = emptyList(),
            seasonMode = "auto",
            manualSeasonKey = "",
            todayIso = "2026-12-25",
            dayOfWeek = Calendar.FRIDAY,
            hijriMonthOverride = 7,
            hijriDayOverride = 15,
            userAppearanceMode = UserAppearanceMode.MANUAL_THEME,
            userManualSeasonKey = "nature_green"
        )
        assertEquals("friday", blockedUser.season.seasonKey)
        assertEquals(SeasonActivationReason.WEEKLY_FRIDAY, blockedUser.reason)

        // 4. Audience default (Guest vs Registered) when no seasonal occasion matches
        val guestDefault = IslamicSeasonResolver.resolveWithPolicy(
            policy = policyBase.copy(autoSeasonalEnabled = false, allowUserThemeSelection = false),
            isGuest = true,
            remoteSeasons = emptyList(),
            seasonMode = "auto",
            manualSeasonKey = ""
        )
        assertEquals("classic_ivory", guestDefault.season.seasonKey)

        val regDefault = IslamicSeasonResolver.resolveWithPolicy(
            policy = policyBase.copy(autoSeasonalEnabled = false, allowUserThemeSelection = false),
            isGuest = false,
            remoteSeasons = emptyList(),
            seasonMode = "auto",
            manualSeasonKey = ""
        )
        assertEquals("islamic_turquoise", regDefault.season.seasonKey)
    }

    @Test
    fun separateMushafTheme_resolvesCalmReadingIndependently() {
        val appTheme = IslamicSeasonPresets.allPresets.first { it.seasonKey == "midnight_navy" }
        val disabledPolicy = IslamicThemePolicy(separateMushafThemeEnabled = false, mushafThemeKey = "calm_reading")
        assertEquals("midnight_navy", IslamicThemeManager.resolveMushafTheme(disabledPolicy, appTheme, emptyList()).seasonKey)

        val enabledPolicy = IslamicThemePolicy(separateMushafThemeEnabled = true, mushafThemeKey = "calm_reading")
        assertEquals("calm_reading", IslamicThemeManager.resolveMushafTheme(enabledPolicy, appTheme, emptyList()).seasonKey)
    }

    @Test
    fun policyStore_clampsHijriOffset_andRoundTripsOfflineJson() {
        val tmp = File.createTempFile("theme_policy_test", ".json")
        tmp.deleteOnExit()
        val initial = IslamicThemePolicy(
            allowUserThemeSelection = false,
            forceAdminTheme = true,
            forcedThemeKey = "black_gold",
            defaultGuestThemeKey = "emerald_gold",
            defaultRegisteredThemeKey = "midnight_navy",
            separateMushafThemeEnabled = true,
            mushafThemeKey = "classic_ivory",
            autoSeasonalEnabled = true,
            globalHijriOffsetDays = 9, // should clamp to +2
            previousThemeKey = "nature_green",
            policyVersion = 5L
        )
        IslamicThemePolicyStore.initForTest(tmp, initial)
        val restored = IslamicThemePolicy.fromJsonString(tmp.readText())
        assertNotNull(restored)
        assertFalse(restored!!.allowUserThemeSelection)
        assertTrue(restored.forceAdminTheme)
        assertEquals("black_gold", restored.forcedThemeKey)
        assertEquals("classic_ivory", restored.mushafThemeKey)
        assertEquals(2, restored.globalHijriOffsetDays)
        assertEquals(5L, restored.policyVersion)
    }

    @Test
    fun adminThemePolicyPanel_expandsAndDisplaysControls() {
        composeRule.setContent {
            MaterialTheme {
                Column(
                    modifier = androidx.compose.ui.Modifier.verticalScroll(
                        rememberScrollState()
                    )
                ) {
                    AdminThemePolicyPanel(
                        currentPolicy = IslamicThemePolicy.default(),
                        allThemes = IslamicSeasonPresets.builtInSeasons,
                        isAr = true,
                        onSavePolicy = { _, done -> done(true) },
                        onRestorePrevious = {}
                    )
                }
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("admin_theme_policy_panel").assertIsDisplayed()
        composeRule.onNodeWithText("سياسة ظهور الثيمات والأولوية").assertIsDisplayed()
        composeRule.onNodeWithTag("admin_theme_policy_expand_btn").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("policy_allow_user_switch").assertIsDisplayed()
        composeRule.onNodeWithTag("policy_force_admin_switch").assertIsDisplayed()
        composeRule.onNodeWithTag("policy_separate_mushaf_switch")
            .performScrollTo()
            .assertIsDisplayed()
    }

    @Test
    fun legacyHomeLayoutEmeraldGold_doesNotOverrideAdminOrSeasonalTheme() {
        val blackGold = IslamicSeasonPresets.allPresets.first { it.seasonKey == "black_gold" }
        val legacyLayout = com.example.model.HomeLayoutDefaults.forTemplate(
            com.example.model.HomeLayoutTemplateKey.LUXURY_ISLAMIC
        ).copy(
            colorPaletteKey = com.example.model.HomeColorPalettes.KEY_EMERALD_GOLD,
            themeModeOverride = "light"
        )
        val policy = IslamicThemePolicy(allowUserThemeSelection = true, forceAdminTheme = false)

        val manualResolved = com.example.model.ResolvedSeasonTheme(
            season = blackGold,
            reason = SeasonActivationReason.MANUAL_OVERRIDE,
            isBuiltIn = true,
            effectiveThemeMode = "dark"
        )
        val displayedManual = IslamicThemeManager.resolveDisplaySeason(manualResolved, policy, legacyLayout)
        assertEquals("black_gold", displayedManual.seasonKey)
        assertEquals(blackGold.primaryHex, displayedManual.primaryHex)
        assertEquals(blackGold.fontFamilyKey, displayedManual.fontFamilyKey)
        assertEquals("dark", IslamicThemeManager.resolveDisplayThemeMode(manualResolved, policy, legacyLayout))

        val ramadan = IslamicSeasonPresets.allPresets.first { it.seasonKey == "ramadan" }
        val seasonalResolved = com.example.model.ResolvedSeasonTheme(
            season = ramadan,
            reason = SeasonActivationReason.SCHEDULED,
            isBuiltIn = true,
            effectiveThemeMode = "dark"
        )
        val displayedSeasonal = IslamicThemeManager.resolveDisplaySeason(seasonalResolved, policy, legacyLayout)
        assertEquals("ramadan", displayedSeasonal.seasonKey)
        assertEquals(ramadan.primaryHex, displayedSeasonal.primaryHex)

        // When user selection is disabled, even a custom palette is ignored
        val customLayout = legacyLayout.copy(
            colorPaletteKey = com.example.model.HomeColorPalettes.KEY_CUSTOM,
            customPrimaryHex = "#FF0000"
        )
        val lockedPolicy = policy.copy(allowUserThemeSelection = false)
        val displayedLocked = IslamicThemeManager.resolveDisplaySeason(seasonalResolved, lockedPolicy, customLayout)
        assertEquals(ramadan.primaryHex, displayedLocked.primaryHex)
    }

    @Test
    fun stalePolicyVersion_cannotOverwriteNewerConfirmedPolicy_andReconnectAppliesNewer() {
        val tmp = File.createTempFile("theme_policy_ver", ".json")
        tmp.deleteOnExit()
        val v5 = IslamicThemePolicy(forcedThemeKey = "black_gold", policyVersion = 5L, updatedAtMs = 5000L)
        val v4Stale = IslamicThemePolicy(forcedThemeKey = "classic_ivory", policyVersion = 4L, updatedAtMs = 9000L)
        val v6Newer = IslamicThemePolicy(forcedThemeKey = "islamic_turquoise", policyVersion = 6L, updatedAtMs = 6000L)

        IslamicThemePolicyStore.initForTest(tmp, v5)
        assertFalse(IslamicThemePolicyStore.applyLocal(v4Stale))
        assertEquals("black_gold", IslamicThemePolicyStore.policy.value.forcedThemeKey)
        assertEquals(5L, IslamicThemePolicyStore.policy.value.policyVersion)

        assertTrue(IslamicThemePolicyStore.applyLocal(v6Newer))
        assertEquals("islamic_turquoise", IslamicThemePolicyStore.policy.value.forcedThemeKey)
        assertEquals(6L, IslamicThemePolicyStore.policy.value.policyVersion)
    }

    @Test
    fun twoDevices_keepIndependentThemesWhenAllowed_andSyncWhenAdminForces() {
        val allowed = IslamicThemePolicy(allowUserThemeSelection = true, forceAdminTheme = false)
        val deviceA = IslamicThemeManager.resolveAppTheme(
            policy = allowed,
            isGuest = true,
            remoteSeasons = emptyList(),
            seasonMode = "auto",
            manualSeasonKey = "",
            userAppearanceMode = UserAppearanceMode.MANUAL_THEME,
            userManualSeasonKey = "nature_green"
        )
        val deviceB = IslamicThemeManager.resolveAppTheme(
            policy = allowed,
            isGuest = false,
            remoteSeasons = emptyList(),
            seasonMode = "auto",
            manualSeasonKey = "",
            userAppearanceMode = UserAppearanceMode.MANUAL_THEME,
            userManualSeasonKey = "midnight_navy"
        )
        assertEquals("nature_green", deviceA.season.seasonKey)
        assertEquals("midnight_navy", deviceB.season.seasonKey)

        val forced = allowed.copy(forceAdminTheme = true, forcedThemeKey = "black_gold")
        val deviceAForced = IslamicThemeManager.resolveAppTheme(
            policy = forced,
            isGuest = true,
            remoteSeasons = emptyList(),
            seasonMode = "auto",
            manualSeasonKey = "",
            userAppearanceMode = UserAppearanceMode.MANUAL_THEME,
            userManualSeasonKey = "nature_green"
        )
        val deviceBForced = IslamicThemeManager.resolveAppTheme(
            policy = forced,
            isGuest = false,
            remoteSeasons = emptyList(),
            seasonMode = "auto",
            manualSeasonKey = "",
            userAppearanceMode = UserAppearanceMode.MANUAL_THEME,
            userManualSeasonKey = "midnight_navy"
        )
        assertEquals("black_gold", deviceAForced.season.seasonKey)
        assertEquals("black_gold", deviceBForced.season.seasonKey)
    }

    @Test
    fun adminThemePolicyPanel_showsFailureStateAndRetry_whenSaveReturnsFalse() {
        composeRule.setContent {
            MaterialTheme {
                Column(
                    modifier = androidx.compose.ui.Modifier.verticalScroll(
                        rememberScrollState()
                    )
                ) {
                    AdminThemePolicyPanel(
                        currentPolicy = IslamicThemePolicy.default(),
                        allThemes = IslamicSeasonPresets.builtInSeasons,
                        isAr = true,
                        onSavePolicy = { _, done -> done(false) },
                        onRestorePrevious = {}
                    )
                }
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("admin_theme_policy_expand_btn").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("policy_allow_user_switch").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("policy_save_btn").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("policy_save_status_chip").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("إعادة المحاولة").assertIsDisplayed()
    }
}
