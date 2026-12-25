package com.example

import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.example.data.CentralAudioDownloader
import com.example.model.AudioFormat
import com.example.model.AudioQuality
import com.example.model.AudioQualityResolver
import com.example.model.AudioQualityVariant
import com.example.model.DownloadSettingsState
import com.example.model.DownloadStatsStore
import com.example.model.DownloadStorageLocation
import com.example.model.EditionOption
import com.example.model.NetworkCheckOutcome
import com.example.model.RadioEpisodeDoc
import com.example.ui.AudioQualityPickerContent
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
import kotlin.io.path.createTempDirectory

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class MultiQualityAudioDownloadTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun reciterVariantsNeverFakeHighFromLowBitrateSource() {
        val lowOnlyReciter = EditionOption(
            id = "custom.low48",
            nameAr = "قارئ منخفض الجودة",
            nameEn = "Low Bitrate Reciter",
            subtitle = "48 kbps",
            riwayah = "حفص عن عاصم",
            sourceUrl = "https://cdn.example.com/reciter/{surah3}.mp3",
            bitrate = 48L,
            verified = true
        )
        val variants = AudioQualityResolver.getAvailableVariantsForReciter(
            reciter = lowOnlyReciter,
            surahNumber = 2,
            estimatedDurationSec = 600L
        )
        assertEquals(1, variants.size)
        assertEquals(AudioQuality.LOW, variants.first().quality)
        assertEquals(48, variants.first().bitrateKbps)
        assertNull(variants.firstOrNull { it.quality == AudioQuality.HIGH })
        assertNull(variants.firstOrNull { it.quality == AudioQuality.MEDIUM })
    }

    @Test
    fun builtInIslamicNetworkReciterExposesRealMediumAndHighWithoutFakeLow() {
        val alafasy = EditionOption(
            id = "ar.alafasy",
            nameAr = "مشاري العفاسي",
            nameEn = "Mishary Alafasy",
            subtitle = "مرتل",
            riwayah = "حفص عن عاصم",
            sourceUrl = "",
            bitrate = 128L,
            verified = true
        )
        val variants = AudioQualityResolver.getAvailableVariantsForReciter(
            reciter = alafasy,
            surahNumber = 1,
            estimatedDurationSec = 60L
        )
        assertEquals(listOf(AudioQuality.MEDIUM, AudioQuality.HIGH), variants.map { it.quality })
        val med = variants.first { it.quality == AudioQuality.MEDIUM }
        val high = variants.first { it.quality == AudioQuality.HIGH }
        assertTrue(med.url.contains("/audio-surah/64/ar.alafasy/1.mp3"))
        assertFalse(high.candidateUrls.any { it.contains("/audio-surah/64/") })
        assertTrue(high.estimatedSizeBytes > med.estimatedSizeBytes)
    }

    @Test
    fun explicitMultiQualityTemplateReplacesSurahTokensProperly() {
        val reciter = EditionOption(
            id = "custom.multi",
            nameAr = "قارئ متعدد الجودات",
            nameEn = "Multi Quality Reciter",
            subtitle = "مرتل",
            riwayah = "حفص",
            sourceUrl = "https://cdn.example.com/128/{surah3}.mp3",
            lowQualityUrl = "https://cdn.example.com/32/{surah3}.opus",
            mediumQualityUrl = "https://cdn.example.com/64/{surah}.m4a",
            highQualityUrl = "https://cdn.example.com/192/{surah3}.mp3",
            lowBitrate = 32,
            mediumBitrate = 64,
            highBitrate = 192,
            audioFormat = "mp3"
        )
        val variants = AudioQualityResolver.getAvailableVariantsForReciter(reciter, surahNumber = 36, estimatedDurationSec = 300L)
        assertEquals(listOf(AudioQuality.LOW, AudioQuality.MEDIUM, AudioQuality.HIGH), variants.map { it.quality })
        assertEquals("https://cdn.example.com/32/036.opus", variants[0].url)
        assertEquals(AudioFormat.OPUS, variants[0].format)
        assertEquals("https://cdn.example.com/64/36.m4a", variants[1].url)
        assertEquals(AudioFormat.M4A, variants[1].format)
        assertEquals("https://cdn.example.com/192/036.mp3", variants[2].url)
        assertEquals(192, variants[2].bitrateKbps)
    }

    @Test
    fun episodeVariantsBlockDisallowedUnverifiedAndLiveUrls() {
        val liveEp = RadioEpisodeDoc(
            id = "ep_live",
            stationId = "st1",
            audioUrl = "https://radio.example.com/live/stream.m3u8",
            downloadAllowed = true,
            licenseVerified = true,
            published = true
        )
        val unlicensedEp = RadioEpisodeDoc(
            id = "ep_unlic",
            stationId = "st1",
            audioUrl = "https://cdn.example.com/lecture.mp3",
            downloadAllowed = true,
            licenseVerified = false,
            published = true
        )
        val singleEp = RadioEpisodeDoc(
            id = "ep_ok",
            stationId = "st1",
            audioUrl = "https://cdn.example.com/lecture.mp3",
            durationSec = 600L,
            estimatedSizeBytes = 3_600_000L, // ~48 kbps
            downloadAllowed = true,
            licenseVerified = true,
            published = true
        )
        assertTrue(AudioQualityResolver.getAvailableVariantsForEpisode(liveEp).isEmpty())
        assertTrue(AudioQualityResolver.getAvailableVariantsForEpisode(unlicensedEp).isEmpty())
        val okVariants = AudioQualityResolver.getAvailableVariantsForEpisode(singleEp)
        assertEquals(1, okVariants.size)
        assertEquals(AudioQuality.LOW, okVariants.first().quality)
    }

    @Test
    fun networkPolicyLargeFileWarningAndFormattersBehaveAccurately() {
        val wifiOnly = DownloadSettingsState(wifiOnly = true, allowMobileData = true, warnLargeFileMb = 50).normalized()
        assertFalse(wifiOnly.allowMobileData)
        assertEquals(NetworkCheckOutcome.OFFLINE, AudioQualityResolver.checkNetworkPolicy(isOnline = false, isWifi = true, settings = wifiOnly))
        assertEquals(NetworkCheckOutcome.WIFI_REQUIRED, AudioQualityResolver.checkNetworkPolicy(isOnline = true, isWifi = false, settings = wifiOnly))
        assertEquals(NetworkCheckOutcome.ALLOWED, AudioQualityResolver.checkNetworkPolicy(isOnline = true, isWifi = true, settings = wifiOnly))

        val noMobile = DownloadSettingsState(wifiOnly = false, allowMobileData = false)
        assertEquals(NetworkCheckOutcome.MOBILE_DATA_DISABLED, AudioQualityResolver.checkNetworkPolicy(isOnline = true, isWifi = false, settings = noMobile))

        assertTrue(AudioQualityResolver.shouldWarnLargeFile(60L * 1024L * 1024L, wifiOnly))
        assertFalse(AudioQualityResolver.shouldWarnLargeFile(10L * 1024L * 1024L, wifiOnly))

        assertEquals("500 KB/s", AudioQualityResolver.formatSpeed(500L * 1024L, isArabic = false))
        assertTrue(AudioQualityResolver.formatSpeed(2L * 1024L * 1024L, isArabic = true).contains("م.ب/ث"))
        assertTrue(AudioQualityResolver.formatRemainingBytes(10_000_000L, 4_000_000L, isArabic = true).contains("المتبقي"))
        assertEquals("", AudioQualityResolver.formatRemainingBytes(10_000_000L, 10_000_000L, isArabic = false))

        assertTrue(AudioQualityResolver.estimateFullMushafBytes(128) > AudioQualityResolver.estimateFullMushafBytes(64))
        assertTrue(AudioQualityResolver.estimateFullMushafBytes(64) > AudioQualityResolver.estimateFullMushafBytes(32))
    }

    @Test
    fun downloadSettingsRoundTripAndStatsPersistence() {
        val original = DownloadSettingsState(
            defaultQualityKey = AudioQuality.HIGH.key,
            wifiOnly = true,
            allowMobileData = true,
            storageLocation = DownloadStorageLocation.EXTERNAL.key,
            warnLargeFileMb = 100,
            autoRetryCount = 3
        )
        val restored = DownloadSettingsState.fromJson(original.toJson())
        assertEquals(AudioQuality.HIGH, restored.defaultQuality)
        assertTrue(restored.wifiOnly)
        assertFalse(restored.allowMobileData)
        assertEquals(DownloadStorageLocation.EXTERNAL, restored.location)
        assertEquals(100, restored.warnLargeFileMb)
        assertEquals(3, restored.autoRetryCount)

        val tempDir = createTempDirectory("dl_stats_test").toFile()
        try {
            val statsFile = File(tempDir, "download_stats.json")
            DownloadStatsStore.initForTest(statsFile)
            DownloadStatsStore.reset()
            DownloadStatsStore.recordCompleted("low", "ar.alafasy", 1_000_000L)
            DownloadStatsStore.recordCompleted("high", "ar.alafasy", 4_000_000L)
            DownloadStatsStore.recordCompleted("medium", "radio_1", 2_000_000L)

            // Reload from disk to verify persistence
            DownloadStatsStore.initForTest(statsFile)
            val snap = DownloadStatsStore.stats.value
            assertEquals(3, snap.totalDownloads)
            assertEquals(1, snap.lowCount)
            assertEquals(1, snap.mediumCount)
            assertEquals(1, snap.highCount)
            assertEquals(7_000_000L, snap.totalBytes)
            assertEquals(2, snap.bySource["ar.alafasy"])
            assertEquals(1, snap.bySource["radio_1"])
        } finally {
            tempDir.deleteRecursively()
        }
    }

    @Test
    fun centralDownloaderDetectsFormatsAndClearsTempPartFiles() {
        assertEquals("opus", CentralAudioDownloader.detectAudioExtension("https://cdn.example.com/a.opus", ""))
        assertEquals("m4a", CentralAudioDownloader.detectAudioExtension("https://cdn.example.com/a.m4a", ""))
        assertEquals("aac", CentralAudioDownloader.detectAudioExtension("https://cdn.example.com/a.aac", ""))
        assertEquals("mp3", CentralAudioDownloader.detectAudioExtension("https://cdn.example.com/a.mp3", ""))
        assertEquals("opus", CentralAudioDownloader.detectAudioExtension("https://cdn.example.com/stream", "audio/opus"))

        val tempDir = createTempDirectory("dl_part_clean").toFile()
        try {
            val partFile = File(tempDir, "sample.part").apply { writeBytes(ByteArray(2048)) }
            val keepFile = File(tempDir, "complete.mp3").apply { writeBytes(ByteArray(4096)) }
            val freed = CentralAudioDownloader.clearTempPartFiles(tempDir)
            assertEquals(2048L, freed)
            assertFalse(partFile.exists())
            assertTrue(keepFile.exists())
        } finally {
            tempDir.deleteRecursively()
        }
    }

    @Test
    fun qualityPickerSheetRendersOnlyAvailableOptionsWarnsLargeFilesAndReturnsSelection() {
        var confirmed: AudioQualityVariant? = null
        val variants = listOf(
            AudioQualityVariant(
                quality = AudioQuality.MEDIUM,
                url = "https://cdn.example.com/64/001.mp3",
                bitrateKbps = 64,
                estimatedSizeBytes = 20L * 1024L * 1024L,
                format = AudioFormat.MP3
            ),
            AudioQualityVariant(
                quality = AudioQuality.HIGH,
                url = "https://cdn.example.com/128/001.mp3",
                bitrateKbps = 128,
                estimatedSizeBytes = 80L * 1024L * 1024L,
                format = AudioFormat.M4A
            )
        )
        val settings = DownloadSettingsState(
            defaultQualityKey = AudioQuality.MEDIUM.key,
            warnLargeFileMb = 50
        )

        composeRule.setContent {
            MaterialTheme {
                AudioQualityPickerContent(
                    titleAr = "سورة البقرة",
                    titleEn = "Surah Al-Baqarah",
                    availableVariants = variants,
                    settings = settings,
                    isOnline = true,
                    isWifi = true,
                    isArabic = true,
                    onDismiss = {},
                    onConfirm = { confirmed = it }
                )
            }
        }

        // Only MEDIUM and HIGH exist; LOW must NOT appear
        composeRule.onNodeWithTag("quality_option_medium").assertIsDisplayed()
        composeRule.onNodeWithTag("quality_option_high").assertIsDisplayed()
        composeRule.onNodeWithTag("quality_option_low").assertDoesNotExist()
        composeRule.onNodeWithTag("quality_large_file_warning").assertDoesNotExist()

        // Selecting HIGH (80 MB > 50 MB threshold) shows large file warning and confirms HIGH
        composeRule.onNodeWithTag("quality_option_high").performClick()
        composeRule.onNodeWithTag("quality_large_file_warning").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("quality_picker_confirm_btn").performScrollTo().performClick()

        assertNotNull(confirmed)
        assertEquals(AudioQuality.HIGH, confirmed?.quality)
        assertEquals(AudioFormat.M4A, confirmed?.format)
    }
}
