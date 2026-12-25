package com.example

import com.example.data.CentralAudioDownloader
import com.example.data.CentralDownloadOutcome
import com.example.data.CentralDownloadRequest
import com.example.data.DownloadFailureStage
import com.example.data.OfflineRadioDownloadManager
import com.sun.net.httpserver.HttpServer
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File
import java.net.InetSocketAddress
import java.nio.file.Files
import java.util.concurrent.atomic.AtomicInteger

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class CentralAudioDownloaderRobolectricTest {

    private lateinit var server: HttpServer
    private lateinit var baseUrl: String
    private lateinit var tempDir: File

    private val shortMp3Bytes = buildFakeMp3(32_000)
    private val longMp3Bytes = buildFakeMp3(620_000)
    private val m4aBytes = buildFakeM4a(48_000)
    private val transientCounter = AtomicInteger(0)

    @Before
    fun setUp() {
        tempDir = Files.createTempDirectory("central_dl_test").toFile()
        server = HttpServer.create(InetSocketAddress("127.0.0.1", 0), 0)
        baseUrl = "http://127.0.0.1:${server.address.port}"

        // 1. Short MP3 with Range support
        server.createContext("/short.mp3") { ex ->
            serveWithRange(ex, shortMp3Bytes, "audio/mpeg")
        }
        // 2. Long MP3 (> 512 KB) with Range support
        server.createContext("/long.mp3") { ex ->
            serveWithRange(ex, longMp3Bytes, "audio/mpeg")
        }
        // 3. M4A file
        server.createContext("/episode.m4a") { ex ->
            serveWithRange(ex, m4aBytes, "audio/mp4")
        }
        // 4. Transient 503 then 200
        transientCounter.set(0)
        server.createContext("/flaky.mp3") { ex ->
            if (transientCounter.incrementAndGet() == 1) {
                val msg = "Service Unavailable".toByteArray()
                ex.responseHeaders.add("Content-Type", "text/plain")
                ex.sendResponseHeaders(503, msg.size.toLong())
                ex.responseBody.use { it.write(msg) }
            } else {
                serveWithRange(ex, shortMp3Bytes, "audio/mpeg")
            }
        }
        // 5. Broken 404 mirror
        server.createContext("/missing.mp3") { ex ->
            val msg = "Not Found".toByteArray()
            ex.sendResponseHeaders(404, msg.size.toLong())
            ex.responseBody.use { it.write(msg) }
        }
        // 6. Redirect 302 -> /short.mp3
        server.createContext("/redirect.mp3") { ex ->
            ex.responseHeaders.add("Location", "$baseUrl/short.mp3")
            ex.sendResponseHeaders(302, -1)
            ex.close()
        }
        // 7. HTML error page disguised as HTTP 200
        server.createContext("/html_page.mp3") { ex ->
            val html = "<html><body>Error page</body></html>".toByteArray()
            ex.responseHeaders.add("Content-Type", "text/html; charset=utf-8")
            ex.sendResponseHeaders(200, html.size.toLong())
            ex.responseBody.use { it.write(html) }
        }
        // 8. Unbounded live stream (chunked, Content-Length unknown = 0)
        server.createContext("/live_stream") { ex ->
            ex.responseHeaders.add("Content-Type", "audio/mpeg")
            ex.sendResponseHeaders(200, 0)
            ex.responseBody.use {
                it.write(shortMp3Bytes.copyOfRange(0, 2048))
                it.flush()
            }
        }
        // 9. Truncated stream (promises 50_000 bytes, sends only 20_000 bytes)
        server.createContext("/truncated.mp3") { ex ->
            ex.responseHeaders.add("Content-Type", "audio/mpeg")
            ex.sendResponseHeaders(200, 50_000L)
            runCatching {
                ex.responseBody.use { it.write(shortMp3Bytes.copyOfRange(0, 20_000)) }
            }
        }
        // 10. Corrupt binary payload (non-audio bytes)
        server.createContext("/corrupt.mp3") { ex ->
            val junk = ByteArray(25_000) { 0x41 }
            ex.responseHeaders.add("Content-Type", "application/octet-stream")
            ex.sendResponseHeaders(200, junk.size.toLong())
            ex.responseBody.use { it.write(junk) }
        }
        // 11. HLS playlist
        server.createContext("/stream.m3u8") { ex ->
            val body = "#EXTM3U\n#EXTINF:-1,Live\n".toByteArray()
            ex.responseHeaders.add("Content-Type", "application/vnd.apple.mpegurl")
            ex.sendResponseHeaders(200, body.size.toLong())
            ex.responseBody.use { it.write(body) }
        }
        server.start()
    }

    @After
    fun tearDown() {
        server.stop(0)
        tempDir.deleteRecursively()
    }

    private fun serveWithRange(ex: com.sun.net.httpserver.HttpExchange, data: ByteArray, contentType: String) {
        val range = ex.requestHeaders.getFirst("Range")
        ex.responseHeaders.add("Content-Type", contentType)
        ex.responseHeaders.add("Accept-Ranges", "bytes")
        if (range != null && range.startsWith("bytes=")) {
            val start = range.removePrefix("bytes=").substringBefore("-").toIntOrNull() ?: 0
            val safeStart = start.coerceIn(0, data.size)
            val slice = data.copyOfRange(safeStart, data.size)
            ex.responseHeaders.add("Content-Range", "bytes $safeStart-${data.size - 1}/${data.size}")
            ex.sendResponseHeaders(206, slice.size.toLong())
            ex.responseBody.use { it.write(slice) }
        } else {
            ex.sendResponseHeaders(200, data.size.toLong())
            ex.responseBody.use { it.write(data) }
        }
    }

    private fun reqFor(
        id: String,
        urls: List<String>,
        targetName: String = "$id.mp3",
        savedResolvedUrl: String = "",
        maxRetries: Int = 2
    ): CentralDownloadRequest {
        val part = File(tempDir, "$id.part")
        val target = File(tempDir, targetName)
        return CentralDownloadRequest(
            id = id,
            displayName = id,
            candidateUrls = urls,
            partFile = part,
            targetFile = target,
            allowedDir = tempDir,
            savedResolvedUrl = savedResolvedUrl,
            minValidBytes = 10_000L,
            maxTransientRetries = maxRetries,
            shouldPause = { false },
            onProgress = { _, _, _ -> }
        )
    }

    @Test
    fun shortMp3DownloadsCompletelyAndIsValidForOfflinePlayback() = runBlocking {
        val req = reqFor("short_test", listOf("$baseUrl/short.mp3"))
        val outcome = CentralAudioDownloader.download(req, allowLoopbackHttpForTest = true)
        assertTrue("Expected Success, got $outcome", outcome is CentralDownloadOutcome.Success)
        val ok = outcome as CentralDownloadOutcome.Success
        assertEquals("mp3", ok.format)
        assertEquals(shortMp3Bytes.size.toLong(), ok.sizeBytes)
        assertArrayEquals(shortMp3Bytes, ok.file.readBytes())
        assertTrue(CentralAudioDownloader.isValidAudioFile(ok.file, 10_000L))
        assertFalse(req.partFile.exists())
    }

    @Test
    fun longMp3OverHalfMegabyteDownloadsWithExactIntegrity() = runBlocking {
        val req = reqFor("long_test", listOf("$baseUrl/long.mp3"))
        val outcome = CentralAudioDownloader.download(req, allowLoopbackHttpForTest = true)
        assertTrue("Expected Success, got $outcome", outcome is CentralDownloadOutcome.Success)
        val ok = outcome as CentralDownloadOutcome.Success
        assertEquals(longMp3Bytes.size.toLong(), ok.sizeBytes)
        assertArrayEquals(longMp3Bytes, ok.file.readBytes())
        assertTrue(OfflineRadioDownloadManager.computeSha256Prefix(ok.file).length == 16)
    }

    @Test
    fun multipleBatchSurahsDownloadSequentiallyWithoutCorruption() = runBlocking {
        val ids = listOf("batch_1", "batch_2", "batch_3")
        for (id in ids) {
            val req = reqFor(id, listOf("$baseUrl/short.mp3"))
            val outcome = CentralAudioDownloader.download(req, allowLoopbackHttpForTest = true)
            assertTrue("Expected Success for $id, got $outcome", outcome is CentralDownloadOutcome.Success)
            assertEquals(shortMp3Bytes.size.toLong(), req.targetFile.length())
        }
    }

    @Test
    fun m4aAudioFileDownloadsAndDetectsFormat() = runBlocking {
        val req = reqFor("m4a_test", listOf("$baseUrl/episode.m4a"), targetName = "m4a_test.m4a")
        val outcome = CentralAudioDownloader.download(req, allowLoopbackHttpForTest = true)
        assertTrue("Expected Success, got $outcome", outcome is CentralDownloadOutcome.Success)
        val ok = outcome as CentralDownloadOutcome.Success
        assertEquals("m4a", ok.format)
        assertArrayEquals(m4aBytes, ok.file.readBytes())
    }

    @Test
    fun rangeResumeAppendsExactRemainingBytesAfterPartialFile() = runBlocking {
        val url = "$baseUrl/long.mp3"
        val req = reqFor("resume_test", listOf(url), savedResolvedUrl = url)
        // Simulate partial download already saved to .part before network drop
        req.partFile.writeBytes(longMp3Bytes.copyOfRange(0, 200_000))

        val outcome = CentralAudioDownloader.download(req, allowLoopbackHttpForTest = true)
        assertTrue("Expected Success after Range resume, got $outcome", outcome is CentralDownloadOutcome.Success)
        val ok = outcome as CentralDownloadOutcome.Success
        assertEquals(longMp3Bytes.size.toLong(), ok.sizeBytes)
        assertArrayEquals(longMp3Bytes, ok.file.readBytes())
    }

    @Test
    fun transient503RetriesAndSucceeds() = runBlocking {
        val req = reqFor("flaky_test", listOf("$baseUrl/flaky.mp3"), maxRetries = 2)
        val outcome = CentralAudioDownloader.download(req, allowLoopbackHttpForTest = true)
        assertTrue("Expected Success after 503 retry, got $outcome", outcome is CentralDownloadOutcome.Success)
        assertEquals(2, transientCounter.get())
    }

    @Test
    fun broken404MirrorFallsBackToWorkingMirror() = runBlocking {
        val req = reqFor("mirror_test", listOf("$baseUrl/missing.mp3", "$baseUrl/short.mp3"))
        val outcome = CentralAudioDownloader.download(req, allowLoopbackHttpForTest = true)
        assertTrue("Expected Success via fallback mirror, got $outcome", outcome is CentralDownloadOutcome.Success)
        assertEquals("$baseUrl/short.mp3", (outcome as CentralDownloadOutcome.Success).resolvedUrl)
    }

    @Test
    fun redirect302FollowsAndDownloadsAudio() = runBlocking {
        val req = reqFor("redirect_test", listOf("$baseUrl/redirect.mp3"))
        val outcome = CentralAudioDownloader.download(req, allowLoopbackHttpForTest = true)
        assertTrue("Expected Success after 302 redirect, got $outcome", outcome is CentralDownloadOutcome.Success)
        assertArrayEquals(shortMp3Bytes, req.targetFile.readBytes())
    }

    @Test
    fun liveRadioJarUrlIsStrictlyRejected() = runBlocking {
        val req = reqFor("radiojar_live", listOf("https://stream.radiojar.com/8s5u5tpdtwzuv"))
        val outcome = CentralAudioDownloader.download(req)
        assertTrue(outcome is CentralDownloadOutcome.Failed)
        val fail = outcome as CentralDownloadOutcome.Failed
        assertEquals(DownloadFailureStage.LIVE_STREAM, fail.stage)
        assertTrue(fail.messageAr.contains("مباشر"))
    }

    @Test
    fun unboundedLiveStreamAndHlsAreRejected() = runBlocking {
        val reqLive = reqFor("unbounded_live", listOf("$baseUrl/live_stream"), maxRetries = 0)
        val outLive = CentralAudioDownloader.download(reqLive, allowLoopbackHttpForTest = true)
        assertTrue(outLive is CentralDownloadOutcome.Failed)
        assertEquals(DownloadFailureStage.LIVE_STREAM, (outLive as CentralDownloadOutcome.Failed).stage)

        val reqHls = reqFor("hls_live", listOf("$baseUrl/stream.m3u8"), maxRetries = 0)
        val outHls = CentralAudioDownloader.download(reqHls, allowLoopbackHttpForTest = true)
        assertTrue(outHls is CentralDownloadOutcome.Failed)
        assertEquals(DownloadFailureStage.LIVE_STREAM, (outHls as CentralDownloadOutcome.Failed).stage)
    }

    @Test
    fun htmlErrorPageIsRejectedAsNonAudio() = runBlocking {
        val req = reqFor("html_err", listOf("$baseUrl/html_page.mp3"), maxRetries = 0)
        val outcome = CentralAudioDownloader.download(req, allowLoopbackHttpForTest = true)
        assertTrue(outcome is CentralDownloadOutcome.Failed)
        assertEquals(DownloadFailureStage.HTTP_RESPONSE, (outcome as CentralDownloadOutcome.Failed).stage)
    }

    @Test
    fun truncatedStreamFailsAndKeepsPartFileForResume() = runBlocking {
        val req = reqFor("trunc_test", listOf("$baseUrl/truncated.mp3"), maxRetries = 0)
        val outcome = CentralAudioDownloader.download(req, allowLoopbackHttpForTest = true)
        assertTrue(outcome is CentralDownloadOutcome.Failed)
        assertFalse(req.targetFile.exists())
        assertTrue("Partial file must be kept on disk for Resume", req.partFile.exists())
        assertEquals(20_000L, req.partFile.length())
    }

    @Test
    fun corruptPayloadIsRejectedAndPartFileDeleted() = runBlocking {
        val req = reqFor("corrupt_test", listOf("$baseUrl/corrupt.mp3"), maxRetries = 0)
        val outcome = CentralAudioDownloader.download(req, allowLoopbackHttpForTest = true)
        assertTrue(outcome is CentralDownloadOutcome.Failed)
        assertEquals(DownloadFailureStage.VERIFY_INTEGRITY, (outcome as CentralDownloadOutcome.Failed).stage)
        assertFalse(req.partFile.exists())
        assertFalse(req.targetFile.exists())
    }

    @Test
    fun legacyBrokenUrlHelperDetectsOnlyKnown404Paths() {
        assertTrue(CentralAudioDownloader.isKnownBrokenLegacyUrl("https://cdn.islamic.network/quran/audio-surah/128/maher_almu3aiqly/001.mp3"))
        assertTrue(CentralAudioDownloader.isKnownBrokenLegacyUrl("https://server13.mp3quran.net/husaree_mujawad/001.mp3"))
        assertFalse(CentralAudioDownloader.isKnownBrokenLegacyUrl("https://server12.mp3quran.net/maher/001.mp3"))
        assertFalse(CentralAudioDownloader.isKnownBrokenLegacyUrl("https://cdn.mp3quran.net/husr/Almusshaf-Al-Mojawwad/002.mp3"))
    }

    @Test
    fun commitFileSafelyMovesAndVerifiesExactSize() {
        val part = File(tempDir, "atomic.part").apply { writeBytes(shortMp3Bytes) }
        val target = File(tempDir, "atomic.mp3")
        assertTrue(CentralAudioDownloader.commitFileSafely(part, target, tempDir))
        assertFalse(part.exists())
        assertTrue(target.exists())
        assertEquals(shortMp3Bytes.size.toLong(), target.length())
    }

    private fun buildFakeMp3(size: Int): ByteArray {
        val arr = ByteArray(size) { i -> ((i * 31 + 7) and 0xFF).toByte() }
        // ID3v2 header
        arr[0] = 'I'.code.toByte()
        arr[1] = 'D'.code.toByte()
        arr[2] = '3'.code.toByte()
        arr[3] = 0x04
        arr[4] = 0x00
        return arr
    }

    private fun buildFakeM4a(size: Int): ByteArray {
        val arr = ByteArray(size) { i -> ((i * 17 + 3) and 0xFF).toByte() }
        // ISO BMFF ftyp box at offset 4
        arr[4] = 'f'.code.toByte()
        arr[5] = 't'.code.toByte()
        arr[6] = 'y'.code.toByte()
        arr[7] = 'p'.code.toByte()
        arr[8] = 'M'.code.toByte()
        arr[9] = '4'.code.toByte()
        arr[10] = 'A'.code.toByte()
        arr[11] = ' '.code.toByte()
        return arr
    }
}
