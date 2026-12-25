package com.example

import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import com.example.model.BrandLogoConfig
import com.example.model.BrandLogoStore
import com.example.model.LogoAnimationSpeed
import com.example.model.LogoAnimationStyle
import com.example.ui.AppIdentityConstants
import com.example.ui.NoorAnimatedLogo
import com.example.ui.NoorBrandLoadingIndicator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class BrandLogoTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun configNormalized_clampsBounds_validatesHttps_andDefaultsUnknownEnums() {
        val raw = BrandLogoConfig(
            animationEnabled = true,
            styleKey = "unknown_style",
            speedKey = "hyper_fast",
            splashDurationMs = 99999,
            glowIntensity = 2.5f,
            customLogoUrl = "http://insecure.example.com/logo.png",
            configVersion = 0L
        ).normalized()

        assertEquals(LogoAnimationStyle.ROYAL_REVEAL.key, raw.styleKey)
        assertEquals(LogoAnimationSpeed.NORMAL.key, raw.speedKey)
        assertEquals(4000, raw.splashDurationMs)
        assertEquals(1.0f, raw.glowIntensity, 0.0001f)
        assertEquals("", raw.customLogoUrl)
        assertNull(raw.safeCustomLogoUrl())
        assertEquals(1L, raw.configVersion)

        val low = BrandLogoConfig(
            splashDurationMs = 150,
            glowIntensity = -0.5f,
            customLogoUrl = "https://example.com/brand/noor-logo.png"
        ).normalized()

        assertEquals(800, low.splashDurationMs)
        assertEquals(0.0f, low.glowIntensity, 0.0001f)
        assertEquals("https://example.com/brand/noor-logo.png", low.safeCustomLogoUrl())
    }

    @Test
    fun store_roundTripsJsonCacheAccurately() {
        val tmp = File.createTempFile("brand_logo_cache_test", ".json")
        tmp.deleteOnExit()

        val initial = BrandLogoConfig(
            animationEnabled = false,
            styleKey = LogoAnimationStyle.GOLDEN_ORBIT.key,
            speedKey = LogoAnimationSpeed.SLOW.key,
            splashDurationMs = 2400,
            glowIntensity = 0.55f,
            repeatCalmly = false,
            useVectorEmblem = true,
            customLogoUrl = "https://example.com/logo.webp",
            configVersion = 4L,
            updatedByEmail = "admin@example.com",
            updatedAtMs = 1700000000000L
        )
        BrandLogoStore.initForTest(tmp, initial)

        val restored = BrandLogoConfig.fromJsonString(tmp.readText())
        assertNotNull(restored)
        assertFalse(restored!!.animationEnabled)
        assertEquals(LogoAnimationStyle.GOLDEN_ORBIT.key, restored.styleKey)
        assertEquals(LogoAnimationSpeed.SLOW.key, restored.speedKey)
        assertEquals(2400, restored.splashDurationMs)
        assertEquals(0.55f, restored.glowIntensity, 0.001f)
        assertFalse(restored.repeatCalmly)
        assertTrue(restored.useVectorEmblem)
        assertEquals("https://example.com/logo.webp", restored.customLogoUrl)
        assertEquals(4L, restored.configVersion)
        assertEquals("admin@example.com", restored.updatedByEmail)

        val updated = restored.copy(animationEnabled = true, splashDurationMs = 1500)
        BrandLogoStore.applyLocal(updated)
        val reloaded = BrandLogoConfig.fromJsonString(tmp.readText())
        assertTrue(reloaded!!.animationEnabled)
        assertEquals(1500, reloaded.splashDurationMs)
    }

    @Test
    fun animatedLogo_rendersEmblemAndTitle_inStaticFallbackMode() {
        composeRule.setContent {
            MaterialTheme {
                NoorAnimatedLogo(
                    config = BrandLogoConfig(
                        animationEnabled = false,
                        useVectorEmblem = true
                    ),
                    showTitle = true
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("noor_animated_logo").assertIsDisplayed()
        composeRule.onNodeWithTag("noor_vector_emblem").assertIsDisplayed()
        composeRule.onNodeWithTag("noor_animated_logo_title").assertIsDisplayed()
        composeRule.onNodeWithText(AppIdentityConstants.APP_NAME_AR).assertIsDisplayed()
    }

    @Test
    fun animatedLogo_rendersEmblemAndTitle_whenAnimationEnabled() {
        composeRule.setContent {
            MaterialTheme {
                NoorAnimatedLogo(
                    config = BrandLogoConfig(
                        animationEnabled = true,
                        styleKey = LogoAnimationStyle.SERENE_FADE.key,
                        speedKey = LogoAnimationSpeed.FAST.key,
                        repeatCalmly = false,
                        useVectorEmblem = true
                    ),
                    showTitle = true
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("noor_animated_logo").assertIsDisplayed()
        composeRule.onNodeWithTag("noor_vector_emblem").assertIsDisplayed()
        composeRule.onNodeWithTag("noor_animated_logo_title").assertIsDisplayed()
    }

    @Test
    fun defaultDuration_isBetweenTwoAndThreeSeconds() {
        val defaults = BrandLogoConfig.default()
        assertTrue(defaults.splashDurationMs in 2000..3000)
        assertTrue(defaults.animationEnabled)
    }

    @Test
    fun animatedLogo_remainsVisibleAcrossMinorRecomposition() {
        val counter = androidx.compose.runtime.mutableIntStateOf(0)
        composeRule.setContent {
            val tick = counter.intValue
            MaterialTheme {
                NoorAnimatedLogo(
                    config = BrandLogoConfig(
                        animationEnabled = true,
                        styleKey = LogoAnimationStyle.ROYAL_REVEAL.key,
                        speedKey = LogoAnimationSpeed.FAST.key,
                        repeatCalmly = false,
                        useVectorEmblem = true
                    ),
                    showTitle = true,
                    replayKey = 1,
                    isArabic = (tick >= 0)
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("noor_animated_logo_title").assertIsDisplayed()

        // Trigger an unrelated parent recomposition without changing replayKey
        counter.intValue = 1
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("noor_animated_logo").assertIsDisplayed()
        composeRule.onNodeWithTag("noor_vector_emblem").assertIsDisplayed()
        composeRule.onNodeWithTag("noor_animated_logo_title").assertIsDisplayed()
    }

    @Test
    fun brandLoadingIndicator_rendersCompactLogoAndLabel() {
        composeRule.setContent {
            MaterialTheme {
                NoorBrandLoadingIndicator(
                    label = "جاري التحميل...",
                    config = BrandLogoConfig(animationEnabled = false)
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("noor_brand_loading_indicator").assertIsDisplayed()
        composeRule.onNodeWithTag("noor_animated_logo").assertIsDisplayed()
        composeRule.onNodeWithText("جاري التحميل...").assertIsDisplayed()
    }
}
