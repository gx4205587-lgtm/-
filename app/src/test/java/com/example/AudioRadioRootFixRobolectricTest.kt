package com.example

import com.example.data.AudioDiagnosticSourceType
import com.example.data.AudioDiagnosticsEngine
import com.example.data.AudioLinkClassification
import com.example.data.Mp3QuranRadioApi
import com.example.data.OfflineRadioDownloadManager
import com.example.data.QuranAudioDownloadManager
import com.example.model.AdminSection
import com.example.model.AudioUrlResolver
import com.example.model.AuthenticEditions
import com.example.model.OfflineRadioPresets
import com.example.model.RadioHealthStatus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class AudioRadioRootFixRobolectricTest {

    @Test
    fun reciterMirrorsAvoidBrokenMaherAndHusaryMujawwadFolders() {
        val maherUrls = AudioUrlResolver.resolveSurahUrlCandidates("ar.mahermuaiqly", 1)
        assertTrue(maherUrls.first().contains("maher_almu3aiqly/year1440/001.mp3"))
        assertTrue(maherUrls.any { it.contains("server12.mp3quran.net/maher/001.mp3") })
        assertFalse(maherUrls.any { it.endsWith("/maher_almu3aiqly/001.mp3") })

        val husaryMojUrls = AudioUrlResolver.resolveSurahUrlCandidates("ar.husarymujawwad", 1)
        assertTrue(husaryMojUrls.first().contains("server13.mp3quran.net/husr/Almusshaf-Al-Mojawwad/001.mp3"))
        assertFalse(husaryMojUrls.any { it.contains("mahmood_khaleel_al-husaree_mujawad") })

        // Verify built-in offline radio episodes inherit the fixed URLs
        val hmMulk = OfflineRadioPresets.builtInEpisodes.first { it.id == "hm_mulk" }
        assertTrue(hmMulk.audioUrl.contains("maher_almu3aiqly/year1440/067.mp3"))

        val mjFatiha = OfflineRadioPresets.builtInEpisodes.first { it.id == "mj_fatiha" }
        assertTrue(mjFatiha.audioUrl.contains("server13.mp3quran.net/husr/Almusshaf-Al-Mojawwad/001.mp3"))
    }

    @Test
    fun defaultRadiosUseBackupMirrorForHusaryWarshAndIncludeSaudi() {
        val warsh = AuthenticEditions.defaultRadios.first { it.id == "husary_warsh" }
        assertEquals("https://backup.qurango.net/radio/mahmoud_khalil_alhussary_warsh", warsh.streamUrl)

        val saudi = AuthenticEditions.defaultRadios.first { it.id == "saudi" }
        assertEquals("https://stream.radiojar.com/0tpy1h0kxtzuv", saudi.streamUrl)

        // Backup failover helper
        val backups = AudioUrlResolver.resolveBackupRadioUrls("https://qurango.net/radio/tarateel")
        assertEquals(listOf("https://backup.qurango.net/radio/tarateel"), backups)
        val reverseBackups = AudioUrlResolver.resolveBackupRadioUrls("https://backup.qurango.net/radio/roqiah")
        assertEquals(listOf("https://qurango.net/radio/roqiah"), reverseBackups)
    }

    @Test
    fun radioJarCleartextRedirectUpgradesSafelyToHttps() {
        val upgraded = Mp3QuranRadioApi.upgradeRedirectLocationToHttps(
            currentUrl = "https://stream.radiojar.com/8s5u5tpdtwzuv",
            locationHeader = "http://n13.radiojar.com/8s5u5tpdtwzuv?rj-ttl=5"
        )
        assertEquals("https://n13.radiojar.com/8s5u5tpdtwzuv?rj-ttl=5", upgraded)

        val relative = Mp3QuranRadioApi.upgradeRedirectLocationToHttps(
            currentUrl = "https://example.com/audio/start",
            locationHeader = "/stream/001.mp3"
        )
        assertEquals("https://example.com/stream/001.mp3", relative)
    }

    @Test
    fun liveStreamDetectorBlocksLiveUrlsFromFileDownloads() {
        assertTrue(AudioUrlResolver.isLiveStreamUrl("https://stream.radiojar.com/8s5u5tpdtwzuv"))
        assertTrue(AudioUrlResolver.isLiveStreamUrl("https://qurango.net/radio/tarateel"))
        assertTrue(AudioUrlResolver.isLiveStreamUrl("https://example.com/radio/live.m3u8"))
        assertFalse(AudioUrlResolver.isLiveStreamUrl("https://download.quranicaudio.com/quran/mishaari_raashid_al_3afaasee/001.mp3"))
        assertFalse(AudioUrlResolver.isLiveStreamUrl("https://server13.mp3quran.net/husr/Almusshaf-Al-Mojawwad/001.mp3"))
    }

    @Test
    fun builtInStationsIncludeVerifiedLiveUrlsForSaudiAzkarTafsirSeerahRuqyah() {
        val byId = OfflineRadioPresets.builtInStations.associateBy { it.id }
        listOf("quran_saudi", "azkar_duas", "tafsir_tadabbur", "seerah", "ruqyah_shariah").forEach { id ->
            val st = byId[id]
            assertNotNull("Station $id must exist", st)
            assertTrue("Station $id must have HTTPS live URL", st!!.liveStreamUrl.startsWith("https://"))
            assertEquals("Station $id must report WORKING", RadioHealthStatus.WORKING.key, st.healthStatus)
        }
    }

    @Test
    fun audioHeaderAndSizeIntegrityValidatorsWorkForMp3AacOggM4a() {
        val id3 = byteArrayOf('I'.code.toByte(), 'D'.code.toByte(), '3'.code.toByte(), 0x03, 0x00)
        val mp3Sync = byteArrayOf(0xFF.toByte(), 0xFB.toByte(), 0x50.toByte(), 0x64.toByte())
        val adtsAac = byteArrayOf(0xFF.toByte(), 0xF1.toByte(), 0x50.toByte(), 0x80.toByte())
        val ogg = byteArrayOf('O'.code.toByte(), 'g'.code.toByte(), 'g'.code.toByte(), 'S'.code.toByte())
        val m4a = byteArrayOf(0x00, 0x00, 0x00, 0x20, 'f'.code.toByte(), 't'.code.toByte(), 'y'.code.toByte(), 'p'.code.toByte())
        val html = "<!DOCTYPE html><html>".toByteArray()

        assertTrue(QuranAudioDownloadManager.isValidAudioHeader(id3))
        assertTrue(QuranAudioDownloadManager.isValidAudioHeader(mp3Sync))
        assertTrue(QuranAudioDownloadManager.isValidAudioHeader(adtsAac))
        assertTrue(QuranAudioDownloadManager.isValidAudioHeader(ogg))
        assertTrue(QuranAudioDownloadManager.isValidAudioHeader(m4a))
        assertFalse(QuranAudioDownloadManager.isValidAudioHeader(html))
        assertTrue(OfflineRadioDownloadManager.isValidAudioHeader(adtsAac))

        // Truncated file rejection
        assertFalse(QuranAudioDownloadManager.isFileSizeComplete(actualBytes = 50_000L, expectedTotalBytes = 100_000L))
        assertTrue(QuranAudioDownloadManager.isFileSizeComplete(actualBytes = 100_000L, expectedTotalBytes = 100_000L))
        assertFalse(QuranAudioDownloadManager.isFileSizeComplete(actualBytes = 1_000L, expectedTotalBytes = 0L))
    }

    @Test
    fun audioDiagnosticsEngineClassifiesAllFiveRequiredCategories() {
        val id3 = byteArrayOf('I'.code.toByte(), 'D'.code.toByte(), '3'.code.toByte(), 0x03, 0x00, 0x00, 0x00, 0x00)
        val mp3Sync = byteArrayOf(0xFF.toByte(), 0xFB.toByte(), 0x50.toByte(), 0x64.toByte())
        val html = "<!DOCTYPE html><html>error</html>".toByteArray()

        // 1. Live Stream
        val live = AudioDiagnosticsEngine.classifyResponse(
            rawUrl = "https://stream.radiojar.com/8s5u5tpdtwzuv",
            finalUrl = "https://n13.radiojar.com/8s5u5tpdtwzuv",
            httpCode = 200,
            contentType = "audio/mpeg",
            sampledBytes = mp3Sync,
            contentRangeHeader = null,
            contentLengthHeader = null,
            declaredLive = true
        )
        assertEquals(AudioLinkClassification.LIVE_STREAM, live.first)
        assertTrue(live.second.first) // playable
        assertFalse(live.second.second) // NOT downloadable

        // 2. Downloadable Audio File
        val downloadable = AudioDiagnosticsEngine.classifyResponse(
            rawUrl = "https://download.quranicaudio.com/quran/mishaari_raashid_al_3afaasee/001.mp3",
            finalUrl = "https://download.quranicaudio.com/quran/mishaari_raashid_al_3afaasee/001.mp3",
            httpCode = 206,
            contentType = "audio/mpeg",
            sampledBytes = id3,
            contentRangeHeader = "bytes 0-4095/832000",
            contentLengthHeader = 4096L,
            declaredLive = false
        )
        assertEquals(AudioLinkClassification.DOWNLOADABLE_AUDIO, downloadable.first)
        assertTrue(downloadable.second.first) // playable
        assertTrue(downloadable.second.second) // downloadable

        // 3. Invalid URL (empty, malformed, or returning HTML)
        val empty = AudioDiagnosticsEngine.classifyResponse(
            rawUrl = "",
            finalUrl = "",
            httpCode = 0,
            contentType = "",
            sampledBytes = ByteArray(0),
            contentRangeHeader = null,
            contentLengthHeader = null,
            declaredLive = true
        )
        assertEquals(AudioLinkClassification.INVALID_URL, empty.first)

        val htmlResp = AudioDiagnosticsEngine.classifyResponse(
            rawUrl = "https://example.com/fake.mp3",
            finalUrl = "https://example.com/fake.mp3",
            httpCode = 200,
            contentType = "text/html; charset=utf-8",
            sampledBytes = html,
            contentRangeHeader = null,
            contentLengthHeader = 250L,
            declaredLive = false
        )
        assertEquals(AudioLinkClassification.INVALID_URL, htmlResp.first)

        // 4. Auth Required (401 / 403)
        val forbidden = AudioDiagnosticsEngine.classifyResponse(
            rawUrl = "https://cdn.islamic.network/quran/audio-surah/128/ar.mahermuaiqly/1.mp3",
            finalUrl = "https://cdn.islamic.network/quran/audio-surah/128/ar.mahermuaiqly/1.mp3",
            httpCode = 403,
            contentType = "text/plain",
            sampledBytes = ByteArray(0),
            contentRangeHeader = null,
            contentLengthHeader = null,
            declaredLive = false
        )
        assertEquals(AudioLinkClassification.AUTH_REQUIRED, forbidden.first)

        // 5. Blocked / Unavailable (404 / 502 / IO error)
        val notFound = AudioDiagnosticsEngine.classifyResponse(
            rawUrl = "https://download.quranicaudio.com/quran/maher_almu3aiqly/001.mp3",
            finalUrl = "https://download.quranicaudio.com/quran/maher_almu3aiqly/001.mp3",
            httpCode = 404,
            contentType = "text/html",
            sampledBytes = ByteArray(0),
            contentRangeHeader = null,
            contentLengthHeader = null,
            declaredLive = false
        )
        assertEquals(AudioLinkClassification.BLOCKED_OR_UNAVAILABLE, notFound.first)
        assertTrue(notFound.third.first.contains("404"))
    }

    @Test
    fun audioDiagnosticsBuildTargetsCoversAllRecitersStationsAndEpisodes() {
        val targets = AudioDiagnosticsEngine.buildTargets(
            reciters = AuthenticEditions.defaultReciters,
            stations = OfflineRadioPresets.builtInStations,
            episodes = OfflineRadioPresets.builtInEpisodes
        )
        assertEquals(AuthenticEditions.defaultReciters.size, targets.count { it.sourceType == AudioDiagnosticSourceType.RECITER })
        assertEquals(OfflineRadioPresets.builtInStations.size, targets.count { it.sourceType == AudioDiagnosticSourceType.RADIO })
        assertEquals(OfflineRadioPresets.builtInEpisodes.size, targets.count { it.sourceType == AudioDiagnosticSourceType.EPISODE })
        assertNotNull(AdminSection.fromKey("audio_diagnostics"))
    }
}
