package com.example

import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.example.model.AudioFormat
import com.example.model.AudioQuality
import com.example.model.AudioQualityPolicy
import com.example.model.AudioQualityPolicyStore
import com.example.model.AudioQualityResolver
import com.example.model.AudioQualitySavingsHelper
import com.example.model.AudioQualityVariant
import com.example.model.DownloadSettingsState
import com.example.model.EditionOption
import com.example.model.RadioEpisodeDoc
import com.example.ui.AudioQualityPickerContent
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.io.File

@RunWith(RobolectricTestRunner::class)
class LowQualityAudioDownloadTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun policy_preventsDisablingAllThreeTiers_andNormalizesDefault() {
        val allOff = AudioQualityPolicy(
            lowEnabled = false,
            mediumEnabled = false,
            highEnabled = false,
            defaultQualityKey = "low"
        ).normalized()
        assertTrue(allOff.enabledQualities().isNotEmpty())
        assertEquals(AudioQuality.MEDIUM, allOff.defaultQuality)

        val onlyLow = AudioQualityPolicy(
            lowEnabled = true,
            mediumEnabled = false,
            highEnabled = false,
            defaultQualityKey = "high"
        ).normalized()
        assertEquals(AudioQuality.LOW, onlyLow.defaultQuality)
        assertFalse(onlyLow.canSetTierEnabled(AudioQuality.LOW, false))
        assertTrue(onlyLow.canSetTierEnabled(AudioQuality.MEDIUM, true))
        // Attempting to disable last remaining tier must keep it enabled
        assertTrue(onlyLow.withTierEnabled(AudioQuality.LOW, false).lowEnabled)
    }

    @Test
    fun policy_enforceOnFiltersDisabledTiers_andRoundTripsJson() {
        val tmpFile = File.createTempFile("aqp_test", ".json")
        tmpFile.deleteOnExit()
        val policy = AudioQualityPolicy(
            lowEnabled = true,
            mediumEnabled = false,
            highEnabled = true,
            defaultQualityKey = "low",
            policyVersion = 4L
        )
        AudioQualityPolicyStore.initForTest(tmpFile, policy)
        val decoded = AudioQualityPolicy.fromJsonString(tmpFile.readText())
        assertEquals(4L, decoded?.policyVersion)
        assertEquals(false, decoded?.mediumEnabled)
        assertEquals(true, decoded?.lowEnabled)

        val variants = listOf(
            AudioQualityVariant(AudioQuality.LOW, "https://example.com/low.mp3", bitrateKbps = 40, estimatedSizeBytes = 10_000_000L),
            AudioQualityVariant(AudioQuality.MEDIUM, "https://example.com/med.mp3", bitrateKbps = 64, estimatedSizeBytes = 16_000_000L),
            AudioQualityVariant(AudioQuality.HIGH, "https://example.com/high.mp3", bitrateKbps = 128, estimatedSizeBytes = 32_000_000L)
        )
        val enforced = policy.enforceOn(variants)
        assertEquals(listOf(AudioQuality.LOW, AudioQuality.HIGH), enforced.map { it.quality })
        assertEquals(listOf(AudioQuality.MEDIUM), policy.disabledFrom(variants).map { it.quality })
    }

    @Test
    fun resolver_neverFakesLowOrUpscaledHigh_andBlocksLiveStreams() {
        val lowOnlyReciter = EditionOption(
            id = "test.lowonly",
            nameAr = "قارئ تجريبي",
            nameEn = "Test Reciter",
            subtitle = "",
            riwayah = "حفص عن عاصم",
            lowQualityUrl = "https://cdn.example.com/low/{surah}.mp3",
            lowBitrate = 40
        )
        val variants = AudioQualityResolver.getAvailableVariantsForReciter(
            reciter = lowOnlyReciter,
            surahNumber = 1,
            estimatedDurationSec = 70_000L
        )
        assertEquals(listOf(AudioQuality.LOW), variants.map { it.quality })
        assertTrue(variants.first().estimatedSizeBytes > 0L)

        val liveEpisode = RadioEpisodeDoc(
            id = "ep_live",
            stationId = "st1",
            titleAr = "بث مباشر",
            titleEn = "Live",
            audioUrl = "https://stream.radiojar.com/live.m3u8",
            downloadAllowed = true,
            licenseVerified = true,
            published = true
        )
        assertTrue(AudioQualityResolver.getAvailableVariantsForEpisode(liveEpisode).isEmpty())
    }

    @Test
    fun savingsHelper_calculatesAccurateLowVsHighSavings() {
        val variants = listOf(
            AudioQualityVariant(AudioQuality.LOW, "https://example.com/l.mp3", bitrateKbps = 40, estimatedSizeBytes = 350_000_000L, format = AudioFormat.MP3),
            AudioQualityVariant(AudioQuality.MEDIUM, "https://example.com/m.mp3", bitrateKbps = 64, estimatedSizeBytes = 560_000_000L, format = AudioFormat.MP3),
            AudioQualityVariant(AudioQuality.HIGH, "https://example.com/h.mp3", bitrateKbps = 128, estimatedSizeBytes = 1_120_000_000L, format = AudioFormat.MP3)
        )
        val lowSave = AudioQualitySavingsHelper.savingsPercentVsLargest(variants[0], variants)
        val medSave = AudioQualitySavingsHelper.savingsPercentVsLargest(variants[1], variants)
        val highSave = AudioQualitySavingsHelper.savingsPercentVsLargest(variants[2], variants)
        assertEquals(68, lowSave)
        assertEquals(50, medSave)
        assertEquals(0, highSave)
    }

    @Test
    fun pickerSheet_showsLowOption_andSavesAsDefaultWhenToggled() {
        val variants = listOf(
            AudioQualityVariant(AudioQuality.LOW, "https://example.com/low.mp3", bitrateKbps = 40, estimatedSizeBytes = 3_000_000L),
            AudioQualityVariant(AudioQuality.MEDIUM, "https://example.com/med.mp3", bitrateKbps = 64, estimatedSizeBytes = 5_000_000L),
            AudioQualityVariant(AudioQuality.HIGH, "https://example.com/high.mp3", bitrateKbps = 128, estimatedSizeBytes = 10_000_000L)
        )
        var savedDefault: AudioQuality? = null
        var confirmedVariant: AudioQualityVariant? = null

        composeRule.setContent {
            MaterialTheme {
                AudioQualityPickerContent(
                    titleAr = "سورة الفاتحة",
                    titleEn = "Al-Fatiha",
                    subtitleAr = "المصحف التجريبي",
                    availableVariants = variants,
                    settings = DownloadSettingsState(defaultQualityKey = "medium"),
                    policy = AudioQualityPolicy(),
                    isOnline = true,
                    isWifi = true,
                    isArabic = true,
                    onSaveDefaultQuality = { savedDefault = it },
                    onDismiss = {},
                    onConfirm = { confirmedVariant = it }
                )
            }
        }

        composeRule.onNodeWithTag("quality_option_low").assertIsDisplayed().performClick()
        composeRule.onNodeWithTag("save_as_default_quality_switch").performScrollTo().performClick()
        composeRule.onNodeWithTag("quality_picker_confirm_btn").performScrollTo().performClick()

        assertEquals(AudioQuality.LOW, savedDefault)
        assertEquals(AudioQuality.LOW, confirmedVariant?.quality)
    }

    @Test
    fun pickerSheet_showsHonestNoticeWhenLowUnavailableFromSource() {
        val variants = listOf(
            AudioQualityVariant(AudioQuality.MEDIUM, "https://example.com/med.mp3", bitrateKbps = 64, estimatedSizeBytes = 5_000_000L)
        )
        composeRule.setContent {
            MaterialTheme {
                AudioQualityPickerContent(
                    titleAr = "سورة البقرة",
                    titleEn = "Al-Baqarah",
                    availableVariants = variants,
                    settings = DownloadSettingsState(),
                    policy = AudioQualityPolicy(lowEnabled = true),
                    isArabic = true,
                    onDismiss = {},
                    onConfirm = {}
                )
            }
        }
        composeRule.onNodeWithTag("quality_low_unavailable_note").assertIsDisplayed()
    }
}
