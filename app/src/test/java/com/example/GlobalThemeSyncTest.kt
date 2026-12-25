package com.example

import com.example.model.GlobalPublishedTheme
import com.example.model.GlobalPublishedThemeStore
import com.example.model.HomeColorPalettes
import com.example.model.HomeLayoutConfig
import com.example.model.IslamicSeasonPresets
import com.example.model.IslamicThemePolicy
import com.example.model.SeasonActivationReason
import com.example.model.UserAppearanceMode
import com.example.ui.theme.IslamicThemeManager
import com.example.ui.theme.buildSeasonColorScheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class GlobalThemeSyncTest {

    private fun ramadanPublished(
        allowUser: Boolean = true,
        isPublished: Boolean = true,
        version: Long = 2L,
        prevJson: String = ""
    ): GlobalPublishedTheme {
        val ramadan = IslamicSeasonPresets.allPresets.first { it.seasonKey == "ramadan" }
        return GlobalPublishedTheme.fromSeasonDoc(
            season = ramadan,
            policy = IslamicThemePolicy(
                allowUserThemeSelection = allowUser,
                autoSeasonalEnabled = true,
                separateMushafThemeEnabled = true,
                mushafThemeKey = "calm_reading"
            ),
            isPublished = isPublished,
            previousThemeKey = "emerald_gold",
            previousThemeJson = prevJson,
            themeVersion = version,
            publishedByEmail = "gx4205587@gmail.com",
            publishedAtMs = 1766600000000L
        ).copy(updatedAtMs = version * 1000L)
    }

    @Test
    fun guestAndRegisteredUsers_receiveAdminPublishedGlobalThemeEqually() {
        val published = ramadanPublished(allowUser = false, version = 3L)
        val guestResolved = IslamicThemeManager.resolveAppTheme(
            policy = IslamicThemePolicy.default(),
            isGuest = true,
            remoteSeasons = emptyList(),
            seasonMode = "auto",
            manualSeasonKey = "",
            publishedTheme = published
        )
        val userResolved = IslamicThemeManager.resolveAppTheme(
            policy = IslamicThemePolicy.default(),
            isGuest = false,
            remoteSeasons = emptyList(),
            seasonMode = "auto",
            manualSeasonKey = "",
            publishedTheme = published
        )
        assertEquals("ramadan", guestResolved.season.seasonKey)
        assertEquals("ramadan", userResolved.season.seasonKey)
        assertEquals(published.primaryHex, guestResolved.season.primaryHex)
        assertEquals(published.primaryHex, userResolved.season.primaryHex)
        assertEquals(SeasonActivationReason.MANUAL_OVERRIDE, guestResolved.reason)
        assertEquals(SeasonActivationReason.MANUAL_OVERRIDE, userResolved.reason)
    }

    @Test
    fun priorityOrder_userWinsWhenAllowed_adminPublishedWinsWhenDisallowed() {
        // 1. User manual theme wins when allowUserThemeSelection == true
        val allowedPublished = ramadanPublished(allowUser = true, version = 4L)
        val userAllowed = IslamicThemeManager.resolveAppTheme(
            policy = IslamicThemePolicy(allowUserThemeSelection = true),
            isGuest = true,
            remoteSeasons = emptyList(),
            seasonMode = "auto",
            manualSeasonKey = "",
            userAppearanceMode = UserAppearanceMode.MANUAL_THEME,
            userManualSeasonKey = "nature_green",
            publishedTheme = allowedPublished
        )
        assertEquals("nature_green", userAllowed.season.seasonKey)
        assertEquals(SeasonActivationReason.USER_MANUAL_OVERRIDE, userAllowed.reason)

        // 2. When admin disables user customization, published theme overrides local user choice immediately
        val lockedPublished = ramadanPublished(allowUser = false, version = 5L)
        val userLocked = IslamicThemeManager.resolveAppTheme(
            policy = IslamicThemePolicy(allowUserThemeSelection = true), // even if stale local policy still says true!
            isGuest = false,
            remoteSeasons = emptyList(),
            seasonMode = "auto",
            manualSeasonKey = "",
            userAppearanceMode = UserAppearanceMode.MANUAL_THEME,
            userManualSeasonKey = "nature_green",
            publishedTheme = lockedPublished
        )
        assertEquals("ramadan", userLocked.season.seasonKey)
        assertEquals(SeasonActivationReason.MANUAL_OVERRIDE, userLocked.reason)

        // Local HomeLayoutConfig palette cannot overwrite locked admin-published theme
        val staleLayout = HomeLayoutConfig(colorPaletteKey = HomeColorPalettes.KEY_CALM_BLUE, themeModeOverride = "dark")
        val displayed = IslamicThemeManager.resolveDisplaySeason(
            resolved = userLocked,
            policy = IslamicThemePolicy(allowUserThemeSelection = false),
            layoutConfig = staleLayout
        )
        assertEquals("ramadan", displayed.seasonKey)
        assertEquals(lockedPublished.primaryHex, displayed.primaryHex)
    }

    @Test
    fun liveUpdate_unpublish_andRollbackRestoreFullThemeSnapshot() {
        val emerald = IslamicSeasonPresets.allPresets.first { it.seasonKey == "emerald_gold" }
        val prevSnapshotJson = GlobalPublishedTheme.fromSeasonDoc(
            season = emerald,
            policy = IslamicThemePolicy.default()
        ).toThemeSnapshotJson()

        val tmp = File.createTempFile("global_theme_sync_test", ".json")
        tmp.deleteOnExit()
        GlobalPublishedThemeStore.initForTest(tmp, null)

        val v2 = ramadanPublished(allowUser = false, version = 2L, prevJson = prevSnapshotJson)
        assertTrue(GlobalPublishedThemeStore.applyLocal(v2, fromServer = true))
        assertEquals("ramadan", GlobalPublishedThemeStore.theme.value?.publishedThemeKey)

        // Simulate stale older snapshot arriving from cache -> MUST be ignored
        val v1Stale = ramadanPublished(allowUser = true, version = 1L).copy(publishedThemeKey = "classic_ivory", updatedAtMs = 999999L)
        assertFalse(GlobalPublishedThemeStore.applyLocal(v1Stale, fromServer = false))
        assertEquals("ramadan", GlobalPublishedThemeStore.theme.value?.publishedThemeKey)
        assertEquals(2L, GlobalPublishedThemeStore.theme.value?.themeVersion)

        // Simulate offline restart reading persisted JSON cache
        val restoredJson = GlobalPublishedTheme.fromJsonString(tmp.readText())
        assertNotNull(restoredJson)
        assertEquals("ramadan", restoredJson!!.publishedThemeKey)
        assertEquals(2L, restoredJson.themeVersion)
        assertFalse(restoredJson.allowUserThemeSelection)

        // Restore previous theme snapshot accurately from previousThemeJson
        val restoredPrevSeason = GlobalPublishedTheme.seasonFromSnapshotJson(restoredJson.previousThemeJson)
        assertNotNull(restoredPrevSeason)
        assertEquals("emerald_gold", restoredPrevSeason!!.seasonKey)
        assertEquals(emerald.primaryHex, restoredPrevSeason.primaryHex)

        // Simulate admin unpublishing (isPublished = false, v3) -> devices revert to default
        val v3Unpub = v2.copy(isPublished = false, themeVersion = 3L, updatedAtMs = 3000L)
        assertTrue(GlobalPublishedThemeStore.applyLocal(v3Unpub, fromServer = true))
        val afterUnpub = IslamicThemeManager.resolveAppTheme(
            policy = IslamicThemePolicy(autoSeasonalEnabled = false, allowUserThemeSelection = false),
            isGuest = true,
            remoteSeasons = emptyList(),
            seasonMode = "default",
            manualSeasonKey = "",
            publishedTheme = GlobalPublishedThemeStore.theme.value
        )
        assertEquals(IslamicSeasonPresets.KEY_DEFAULT, afterUnpub.season.seasonKey)
    }

    @Test
    fun colorSchemeAndMushafTheme_reflectPublishedGlobalThemeAcrossScreens() {
        val ramadan = ramadanPublished(allowUser = false, version = 10L).toSeasonDoc()
        val defaultLight = buildSeasonColorScheme(IslamicSeasonPresets.defaultSeason, darkTheme = false)
        val ramadanLight = buildSeasonColorScheme(ramadan, darkTheme = false)
        val ramadanDark = buildSeasonColorScheme(ramadan, darkTheme = true)

        assertNotEquals(defaultLight.primary, ramadanLight.primary)
        assertNotEquals(ramadanLight.background, ramadanDark.background)

        val separateMushaf = IslamicThemeManager.resolveMushafTheme(
            policy = IslamicThemePolicy(separateMushafThemeEnabled = true, mushafThemeKey = "calm_reading"),
            appTheme = ramadan,
            remoteSeasons = emptyList()
        )
        assertEquals("calm_reading", separateMushaf.seasonKey)
    }
}
