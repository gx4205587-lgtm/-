package com.example

import com.example.model.AdminHomeLayoutPolicy
import com.example.model.HomeBackgroundOption
import com.example.model.HomeColorPalettes
import com.example.model.HomeIconStyle
import com.example.model.HomeLayoutConfig
import com.example.model.HomeLayoutDefaults
import com.example.model.HomeLayoutJson
import com.example.model.HomeLayoutTemplateDoc
import com.example.model.HomeLayoutTemplateKey
import com.example.model.HomeSpacingOption
import com.example.model.HomeTileConfig
import com.example.model.HomeTileKey
import com.example.model.HomeTileSize
import com.example.model.IslamicSeasonPresets
import com.example.ui.HomeLayoutRow
import com.example.ui.buildHomeLayoutRows
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class HomeLayoutCustomizationTest {

    @Test
    fun allSixPresets_containAllTwelveTilesInUniqueSequentialOrder() {
        assertEquals(6, HomeLayoutTemplateKey.entries.size)
        assertEquals(12, HomeTileKey.entries.size)

        HomeLayoutTemplateKey.entries.forEach { preset ->
            val cfg = HomeLayoutDefaults.forTemplate(preset).sanitized()
            assertEquals("Template ${preset.id} must have 12 tiles", 12, cfg.tiles.size)
            assertEquals(
                "Template ${preset.id} must contain all tile keys",
                HomeTileKey.ALL_IDS,
                cfg.tiles.map { it.key }.toSet()
            )
            assertEquals(
                "Template ${preset.id} must have sequential order 0..11",
                (0 until 12).toList(),
                cfg.tiles.map { it.order }
            )
        }
    }

    @Test
    fun colorPalettes_containsEightPalettesAndOverlaysGlobally() {
        assertEquals(8, HomeColorPalettes.all.size)
        val base = IslamicSeasonPresets.defaultSeason

        // Classic emerald/gold keeps default seasonKey
        val defaultCfg = HomeLayoutDefaults.forTemplate(HomeLayoutTemplateKey.LUXURY_ISLAMIC)
        val overlaidDefault = HomeColorPalettes.applyOverlayToSeason(base, defaultCfg)
        assertEquals(IslamicSeasonPresets.KEY_DEFAULT, overlaidDefault.seasonKey)

        // Custom palette updates primary, secondary, bgLight, bgDark, and iconStyle
        val customCfg = defaultCfg.copy(
            colorPaletteKey = HomeColorPalettes.KEY_CUSTOM,
            customPrimaryHex = "1d5b79",
            customSecondaryHex = "#d4af37",
            customBgLightHex = "#ffffff",
            customBgDarkHex = "#091720",
            iconStyle = HomeIconStyle.OUTLINED.id
        )
        val overlaidCustom = HomeColorPalettes.applyOverlayToSeason(base, customCfg)
        assertEquals("#1D5B79", overlaidCustom.primaryHex)
        assertEquals("#D4AF37", overlaidCustom.secondaryHex)
        assertEquals("#FFFFFF", overlaidCustom.backgroundLightHex)
        assertEquals("#091720", overlaidCustom.backgroundDarkHex)
        assertEquals(HomeIconStyle.OUTLINED.id, overlaidCustom.iconStyle)

        // Seasonal mode preserves base season colors while still honoring iconStyle
        val seasonalCfg = defaultCfg.copy(
            colorPaletteKey = HomeColorPalettes.KEY_SEASONAL,
            iconStyle = HomeIconStyle.CLASSIC.id
        )
        val ramadan = IslamicSeasonPresets.allPresets.first { it.seasonKey == "ramadan" }
        val overlaidSeasonal = HomeColorPalettes.applyOverlayToSeason(ramadan, seasonalCfg)
        assertEquals(ramadan.primaryHex, overlaidSeasonal.primaryHex)
        assertEquals(ramadan.secondaryHex, overlaidSeasonal.secondaryHex)
        assertEquals(HomeIconStyle.CLASSIC.id, overlaidSeasonal.iconStyle)
    }

    @Test
    fun adminPolicy_enforcesMandatoryTilesAndLocks() {
        val policy = AdminHomeLayoutPolicy(
            mandatoryTileKeys = listOf(HomeTileKey.PRAYER_TIMES.id, HomeTileKey.SMART_MUSHAF.id),
            allowColorCustomization = false,
            allowFontCustomization = false,
            allowBackgroundCustomization = false,
            defaultBackgroundStyle = HomeBackgroundOption.GOLD_AMBIENT.id
        )

        val userAttempt = HomeLayoutDefaults.forTemplate(HomeLayoutTemplateKey.CUSTOM).copy(
            colorPaletteKey = HomeColorPalettes.KEY_CALM_BLUE,
            fontScale = 1.3f,
            backgroundStyle = HomeBackgroundOption.PLAIN.id,
            tiles = HomeLayoutDefaults.defaultTiles().map {
                if (it.key == HomeTileKey.PRAYER_TIMES.id || it.key == HomeTileKey.WEATHER.id) {
                    it.copy(visible = false)
                } else it
            }
        )

        val enforced = policy.enforcedOn(userAttempt)
        assertTrue(enforced.tiles.first { it.key == HomeTileKey.PRAYER_TIMES.id }.visible)
        assertFalse(enforced.tiles.first { it.key == HomeTileKey.WEATHER.id }.visible)
        assertEquals(HomeColorPalettes.KEY_EMERALD_GOLD, enforced.colorPaletteKey)
        assertEquals(1.0f, enforced.fontScale, 0.001f)
        assertEquals(HomeBackgroundOption.GOLD_AMBIENT.id, enforced.backgroundStyle)
    }

    @Test
    fun jsonRoundTrip_preservesConfigAndPolicy() {
        val cfg = HomeLayoutDefaults.forTemplate(HomeLayoutTemplateKey.MULTI_CARD_GRID).copy(
            spacingOption = HomeSpacingOption.COMPACT.id,
            cardScale = 1.1f,
            fontScale = 1.05f,
            themeModeOverride = "dark",
            updatedAtMs = 123456789L
        )
        val encoded = HomeLayoutJson.encodeConfig(cfg)
        val decoded = HomeLayoutJson.decodeConfig(encoded)
        assertNotNull(decoded)
        assertEquals(cfg.sanitized(), decoded)

        val policy = AdminHomeLayoutPolicy(
            customTemplates = listOf(
                HomeLayoutTemplateDoc(
                    id = "admin_ramadan_layout",
                    titleAr = "تخطيط رمضان",
                    titleEn = "Ramadan Layout",
                    enabled = true,
                    configJson = encoded
                )
            ),
            policyVersion = 5L
        )
        val policyJson = HomeLayoutJson.encodePolicy(policy)
        val decodedPolicy = HomeLayoutJson.decodePolicy(policyJson)
        assertNotNull(decodedPolicy)
        assertEquals(5L, decodedPolicy!!.policyVersion)
        assertEquals(1, decodedPolicy.customTemplates.size)
        assertEquals("admin_ramadan_layout", decodedPolicy.customTemplates.first().id)
    }

    @Test
    fun buildHomeLayoutRows_pairsHalfWidthTilesAndRespectsFullWidth() {
        val tiles = listOf(
            HomeTileConfig(HomeTileKey.PRAYER_TIMES.id, true, HomeTileSize.MEDIUM.id, 0), // supportsHalfWidth = false
            HomeTileConfig(HomeTileKey.RECITERS.id, true, HomeTileSize.MEDIUM.id, 1),
            HomeTileConfig(HomeTileKey.RADIO.id, true, HomeTileSize.SMALL.id, 2),
            HomeTileConfig(HomeTileKey.AZKAR.id, true, HomeTileSize.WIDE.id, 3),
            HomeTileConfig(HomeTileKey.QIBLA.id, false, HomeTileSize.SMALL.id, 4), // hidden
            HomeTileConfig(HomeTileKey.KHATMAH.id, true, HomeTileSize.MEDIUM.id, 5)
        )

        val twoCol = buildHomeLayoutRows(tiles, allowTwoColumns = true)
        assertEquals(4, twoCol.size)
        assertTrue(twoCol[0] is HomeLayoutRow.Single) // Prayer always full width
        assertTrue(twoCol[1] is HomeLayoutRow.Pair)   // Reciters + Radio paired
        assertTrue(twoCol[2] is HomeLayoutRow.Single) // Azkar wide
        assertTrue(twoCol[3] is HomeLayoutRow.Single) // Khatmah alone after hidden Qibla

        val oneCol = buildHomeLayoutRows(tiles, allowTwoColumns = false)
        assertEquals(5, oneCol.size)
        assertTrue(oneCol.all { it is HomeLayoutRow.Single })
    }

    @Test
    fun meaningfulDifference_detectsEditsAndIgnoresIdenticalSnapshots() {
        val base = HomeLayoutDefaults.forTemplate(HomeLayoutTemplateKey.LUXURY_ISLAMIC)
        assertFalse(base.isMeaningfullyDifferentFrom(base.copy(updatedAtMs = 9999L)))
        assertTrue(base.isMeaningfullyDifferentFrom(base.copy(colorPaletteKey = HomeColorPalettes.KEY_CALM_BLUE)))
    }
}
