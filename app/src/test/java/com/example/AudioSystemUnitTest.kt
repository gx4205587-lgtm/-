package com.example

import com.example.data.DownloadStatus
import com.example.data.DownloadTaskState
import com.example.data.QuranAudioDownloadManager
import com.example.model.AudioUrlResolver
import com.example.model.AuthenticEditions
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AudioSystemUnitTest {

    @Test
    fun `resolveSurahUrl uses verified QuranicAudio mirror for built-in reciters`() {
        val url = AudioUrlResolver.resolveSurahUrl("ar.alafasy", 1)
        assertEquals("https://download.quranicaudio.com/quran/mishaari_raashid_al_3afaasee/001.mp3", url)
    }

    @Test
    fun `resolveSurahUrl supports surah3 and surah placeholders over HTTPS`() {
        val u3 = AudioUrlResolver.resolveSurahUrl(
            "ar.custom",
            2,
            "https://server8.mp3quran.net/afs/{surah3}.mp3"
        )
        assertEquals("https://server8.mp3quran.net/afs/002.mp3", u3)

        val uPlain = AudioUrlResolver.resolveSurahUrl(
            "ar.custom",
            114,
            "https://cdn.example.com/reciter/{surah}.mp3"
        )
        assertEquals("https://cdn.example.com/reciter/114.mp3", uPlain)
    }

    @Test
    fun `resolveSurahUrl ignores insecure http template`() {
        val url = AudioUrlResolver.resolveSurahUrl(
            "ar.alafasy",
            18,
            "http://insecure.example.com/{surah3}.mp3"
        )
        assertTrue(url.startsWith("https://download.quranicaudio.com/"))
        assertFalse(url.contains("insecure.example.com"))
        assertFalse(AudioUrlResolver.isSafeHttpsUrl("http://insecure.example.com/a.mp3"))
        assertTrue(AudioUrlResolver.isSafeHttpsUrl("https://server8.mp3quran.net/afs/{surah3}.mp3"))
        assertTrue(AudioUrlResolver.isSafeHttpsUrl(""))
    }

    @Test
    fun `download key build and parse round-trip`() {
        val key = QuranAudioDownloadManager.buildKey("ar.husary_mujawwad", 36)
        assertEquals("ar.husary_mujawwad_36", key)
        val parsed = QuranAudioDownloadManager.parseKey(key)
        assertEquals("ar.husary_mujawwad", parsed?.first)
        assertEquals(36, parsed?.second)
    }

    @Test
    fun `formatBytes formats B KB MB GB cleanly`() {
        assertEquals("512 B", AudioUrlResolver.formatBytes(512L))
        assertEquals("2 KB", AudioUrlResolver.formatBytes(2048L))
        assertTrue(AudioUrlResolver.formatBytes(5L * 1024L * 1024L).contains("MB"))
        assertTrue(AudioUrlResolver.formatBytes(2L * 1024L * 1024L * 1024L).contains("GB"))
    }

    @Test
    fun `download task progress clamps safely`() {
        val zeroTotal = DownloadTaskState("k", "ar.alafasy", 1, downloadedBytes = 100L, totalBytes = 0L)
        assertEquals(0f, zeroTotal.progress, 0.001f)

        val half = DownloadTaskState("k", "ar.alafasy", 1, downloadedBytes = 500L, totalBytes = 1000L, status = DownloadStatus.DOWNLOADING)
        assertEquals(0.5f, half.progress, 0.001f)
    }

    @Test
    fun `all built-in reciters are verified with riwayah and license info`() {
        assertTrue(AuthenticEditions.defaultReciters.size >= 10)
        AuthenticEditions.defaultReciters.forEach { r ->
            assertTrue("Missing riwayah for ${r.id}", r.riwayah.isNotBlank())
            assertTrue("Missing license for ${r.id}", r.licenseInfo.isNotBlank())
            assertTrue("Expected verified reciter ${r.id}", r.verified)
        }
    }

    @Test
    fun `resolveSurahUrlCandidates returns custom then QuranicAudio then Islamic Network mirrors`() {
        val candidates = AudioUrlResolver.resolveSurahUrlCandidates(
            editionId = "ar.alafasy",
            surahNumber = 36,
            customTemplate = "https://custom.example.com/{surah3}.mp3"
        )
        assertEquals("https://custom.example.com/036.mp3", candidates.first())
        assertTrue(candidates.any { it.contains("download.quranicaudio.com") && it.endsWith("/036.mp3") })
        assertTrue(candidates.any { it == "https://cdn.islamic.network/quran/audio-surah/128/ar.alafasy/36.mp3" })
        assertTrue(candidates.any { it == "https://cdn.islamic.network/quran/audio-surah/64/ar.alafasy/36.mp3" })
    }

    @Test
    fun `normalizeHttpsStreamUrl upgrades http and rejects blanks`() {
        assertEquals(
            "https://backup.qurango.net/radio/tarateel",
            AudioUrlResolver.normalizeHttpsStreamUrl("http://backup.qurango.net/radio/tarateel")
        )
        assertEquals(
            "https://stream.radiojar.com/8s5u5tpdtwzuv",
            AudioUrlResolver.normalizeHttpsStreamUrl("https://stream.radiojar.com/8s5u5tpdtwzuv")
        )
        assertEquals(null, AudioUrlResolver.normalizeHttpsStreamUrl(""))
        assertEquals(null, AudioUrlResolver.normalizeHttpsStreamUrl("https://bad url with spaces"))
    }

    @Test
    fun `all default radio stations use valid HTTPS streams`() {
        assertTrue(AuthenticEditions.defaultRadios.size >= 5)
        AuthenticEditions.defaultRadios.forEach { st ->
            assertTrue("Radio ${st.id} must use HTTPS", st.streamUrl.startsWith("https://"))
            assertTrue("Radio ${st.id} must have Arabic name", st.nameAr.isNotBlank())
            assertTrue("Radio ${st.id} must have English name", st.nameEn.isNotBlank())
        }
    }

    @Test
    fun `isValidMp3Header accepts ID3v2 and MPEG sync and rejects HTML or JSON`() {
        val id3 = byteArrayOf('I'.code.toByte(), 'D'.code.toByte(), '3'.code.toByte(), 0x03, 0x00)
        val mpegSync = byteArrayOf(0xFF.toByte(), 0xFB.toByte(), 0x90.toByte(), 0x00)
        val html = "<!DOCTYPE html>".toByteArray()
        val json = "{\"error\":\"not found\"}".toByteArray()
        val tiny = byteArrayOf(0x49, 0x44)

        assertTrue(QuranAudioDownloadManager.isValidMp3Header(id3))
        assertTrue(QuranAudioDownloadManager.isValidMp3Header(mpegSync))
        assertFalse(QuranAudioDownloadManager.isValidMp3Header(html))
        assertFalse(QuranAudioDownloadManager.isValidMp3Header(json))
        assertFalse(QuranAudioDownloadManager.isValidMp3Header(tiny))
    }

    @Test
    fun `parseTotalBytesFromContentRange extracts total size safely`() {
        assertEquals(50000L, QuranAudioDownloadManager.parseTotalBytesFromContentRange("bytes 1024-4095/50000"))
        assertEquals(123456L, QuranAudioDownloadManager.parseTotalBytesFromContentRange("bytes 0-31/123456"))
        assertEquals(null, QuranAudioDownloadManager.parseTotalBytesFromContentRange("bytes 0-31/*"))
        assertEquals(null, QuranAudioDownloadManager.parseTotalBytesFromContentRange(null))
        assertEquals(null, QuranAudioDownloadManager.parseTotalBytesFromContentRange(""))
    }

    @Test
    fun `download manager state computes per-reciter counts and sizes accurately`() {
        val files = listOf(
            com.example.data.DownloadedAudioInfo("ar.alafasy_1", "ar.alafasy", 1, 100_000L),
            com.example.data.DownloadedAudioInfo("ar.alafasy_2", "ar.alafasy", 2, 250_000L),
            com.example.data.DownloadedAudioInfo("ar.husary_1", "ar.husary", 1, 150_000L)
        )
        val state = com.example.data.DownloadManagerState(
            completedKeys = files.map { it.key }.toSet(),
            downloadedFiles = files,
            totalStorageBytes = files.sumOf { it.sizeBytes }
        )
        assertEquals(2, state.countForReciter("ar.alafasy"))
        assertEquals(350_000L, state.sizeForReciter("ar.alafasy"))
        assertEquals(1, state.countForReciter("ar.husary"))
        assertEquals(500_000L, state.totalStorageBytes)
    }
}
