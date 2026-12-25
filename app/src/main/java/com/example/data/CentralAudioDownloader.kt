package com.example.data

import android.os.StatFs
import com.example.model.AudioUrlResolver
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.EOFException
import java.io.File
import java.io.FileOutputStream
import java.io.InterruptedIOException
import java.io.RandomAccessFile
import java.net.ConnectException
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import java.net.UnknownServiceException
import java.util.concurrent.TimeUnit
import javax.net.ssl.SSLException

enum class DownloadFailureStage(val labelAr: String, val labelEn: String) {
    VALIDATE_URL("فحص الرابط", "URL Validation"),
    CHECK_SPACE("فحص المساحة", "Storage Check"),
    LIVE_STREAM("بث مباشر", "Live Stream Check"),
    RESOLVE_REDIRECT("تتبع التحويل", "Redirect Resolution"),
    HTTP_RESPONSE("استجابة الخادم", "HTTP Response"),
    READ_STREAM("قراءة البيانات", "Stream Read"),
    VERIFY_INTEGRITY("فحص سلامة الملف", "Integrity Verification"),
    COMMIT_FILE("حفظ الملف النهائي", "File Commit")
}

data class CentralDownloadRequest(
    val id: String,
    val displayName: String,
    val candidateUrls: List<String>,
    val partFile: File,
    val targetFile: File,
    val allowedDir: File,
    val savedResolvedUrl: String = "",
    val savedTotalBytes: Long = 0L,
    val minValidBytes: Long = 10_000L,
    val maxTransientRetries: Int = 2,
    val categoryKey: String = "surahs",
    val shouldPause: suspend () -> Boolean,
    val onProgress: suspend (resolvedUrl: String, downloadedBytes: Long, totalBytes: Long) -> Unit,
    val onSpeedProgress: (suspend (resolvedUrl: String, downloadedBytes: Long, totalBytes: Long, speedBytesPerSec: Long) -> Unit)? = null
)

sealed interface CentralDownloadOutcome {
    data class Success(
        val resolvedUrl: String,
        val file: File,
        val sizeBytes: Long,
        val format: String
    ) : CentralDownloadOutcome

    data class Failed(
        val stage: DownloadFailureStage,
        val httpCode: Int = 0,
        val failedUrl: String = "",
        val messageAr: String,
        val messageEn: String
    ) : CentralDownloadOutcome
}

/**
 * Centralized, resilient HTTP GET resumable download engine shared across all Noor Al-Quran
 * modules (Recitations & Offline Radio). Does NOT touch live streaming playback.
 *
 * Guarantees:
 * - Upgrades `http://` redirect hops (e.g. RadioJar) to `https://` without enabling cleartext globally.
 * - Rejects live streams and HTML/JSON error pages before writing junk to disk.
 * - Supports HTTP Range resume (`206 Partial Content`), `Content-Length`, and `Content-Range`.
 * - Retries transient network/5xx errors with exponential backoff while preserving `.part` bytes.
 * - Checks free storage (`StatFs`), validates final file size + MP3/M4A/AAC/OGG headers.
 * - Performs atomic `renameTo` with `copyTo` + size-verification fallback.
 * - Logs exact stage, file ID, URL, HTTP code, and real exception message to [AudioDiagnosticLog].
 */
object CentralAudioDownloader {
    private const val MAX_REDIRECT_HOPS = 5
    private const val BUFFER_BYTES = 16 * 1024
    private const val USER_AGENT = "Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36 NoorAlQuran/1.0"

    private val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(45, TimeUnit.SECONDS)
        .followRedirects(false)
        .followSslRedirects(false)
        .retryOnConnectionFailure(true)
        .build()

    fun getAvailableBytes(dir: File): Long = runCatching {
        StatFs(dir.absolutePath).availableBytes
    }.getOrDefault(0L)

    fun isInsideDir(file: File, dir: File): Boolean =
        runCatching { file.canonicalPath.startsWith(dir.canonicalPath) }.getOrDefault(false)

    fun isTransientError(httpCode: Int, throwable: Throwable?): Boolean {
        if (httpCode in setOf(408, 429, 500, 502, 503, 504)) return true
        return throwable is SocketTimeoutException ||
            throwable is InterruptedIOException ||
            throwable is EOFException ||
            throwable is ConnectException
    }

    /** Detects legacy cached paths known to return HTTP 404 so fresh verified mirrors take precedence. */
    fun isKnownBrokenLegacyUrl(url: String): Boolean {
        val u = url.trim().lowercase()
        return u.contains("/maher_almu3aiqly/") || u.contains("/husaree_mujawad/")
    }

    internal fun normalizeUrl(raw: String, allowLoopbackHttpForTest: Boolean): String? {
        val clean = raw.trim()
        if (clean.isBlank() || clean.contains(" ")) return null
        if (allowLoopbackHttpForTest &&
            (clean.startsWith("http://127.0.0.1:", ignoreCase = true) ||
                clean.startsWith("http://localhost:", ignoreCase = true))
        ) {
            return clean
        }
        return AudioUrlResolver.normalizeHttpsStreamUrl(clean)
    }

    fun formatThrowableArabic(e: Throwable): String = when (e) {
        is UnknownHostException -> "تعذّر الوصول للخادم — تحقق من اتصال الإنترنت (DNS)"
        is SocketTimeoutException, is InterruptedIOException -> "انتهت مهلة الاتصال بالخادم — أعد المحاولة"
        is ConnectException -> "رفض الخادم الاتصال أو لا يوجد إنترنت"
        is EOFException -> "انقطع التنزيل قبل اكتمال الملف"
        is SSLException -> "تعذّر التحقق من شهادة الأمان SSL/TLS"
        is UnknownServiceException -> "رفض النظام اتصالاً غير مشفر HTTP — يتطلب HTTPS"
        else -> e.localizedMessage?.takeIf { it.isNotBlank() } ?: e.javaClass.simpleName
    }

    fun detectAudioExtension(url: String, contentType: String): String {
        val ct = contentType.lowercase()
        val u = url.lowercase().substringBefore('?')
        return when {
            ct.contains("opus") || u.endsWith(".opus") -> "opus"
            ct.contains("mp4") || ct.contains("m4a") || u.endsWith(".m4a") || u.endsWith(".mp4") -> "m4a"
            ct.contains("ogg") || u.endsWith(".ogg") -> "opus"
            ct.contains("aac") || u.endsWith(".aac") -> "aac"
            else -> "mp3"
        }
    }

    /** Deletes temporary `.part` files inside [allowedDir] and returns total freed bytes. */
    fun clearTempPartFiles(allowedDir: File): Long {
        if (!allowedDir.exists()) return 0L
        var freed = 0L
        allowedDir.listFiles()
            ?.filter { it.isFile && it.extension.equals("part", ignoreCase = true) && isInsideDir(it, allowedDir) }
            ?.forEach { f ->
                val len = f.length()
                if (runCatching { f.delete() }.getOrDefault(false)) {
                    freed += len
                }
            }
        return freed
    }

    /** Safely commits `partFile` -> `targetFile`, falling back to copy+verify if `renameTo` fails. */
    fun commitFileSafely(partFile: File, targetFile: File, allowedDir: File): Boolean {
        if (!partFile.exists()) return false
        if (!isInsideDir(partFile, allowedDir) || !isInsideDir(targetFile, allowedDir)) return false
        targetFile.parentFile?.mkdirs()
        if (targetFile.exists()) targetFile.delete()
        if (partFile.renameTo(targetFile) && targetFile.exists() && targetFile.length() > 0L) {
            return true
        }
        return runCatching {
            val expected = partFile.length()
            partFile.copyTo(targetFile, overwrite = true)
            val ok = targetFile.exists() && targetFile.length() == expected
            if (ok) partFile.delete()
            ok
        }.getOrDefault(false)
    }

    suspend fun download(
        req: CentralDownloadRequest,
        allowLoopbackHttpForTest: Boolean = false
    ): CentralDownloadOutcome {
        req.allowedDir.mkdirs()

        // 1. Validate candidates & filter empty/live URLs
        val cleanCandidates = req.candidateUrls
            .map { it.trim() }
            .filter { it.isNotBlank() }
            .distinct()

        if (cleanCandidates.isEmpty()) {
            return fail(
                req.id, req.displayName, DownloadFailureStage.VALIDATE_URL, 0, "",
                "لا يوجد رابط تنزيل لهذا الملف",
                "No download URL configured"
            )
        }

        val downloadableCandidates = mutableListOf<String>()
        var sawLiveUrl = false
        for (raw in cleanCandidates) {
            val normalized = normalizeUrl(raw, allowLoopbackHttpForTest) ?: continue
            if (AudioUrlResolver.isLiveStreamUrl(normalized)) {
                sawLiveUrl = true
                continue
            }
            downloadableCandidates.add(normalized)
        }

        if (downloadableCandidates.isEmpty()) {
            return if (sawLiveUrl) {
                fail(
                    req.id, req.displayName, DownloadFailureStage.LIVE_STREAM, 0, cleanCandidates.first(),
                    "هذا رابط بث مباشر ولا يمكن تنزيله كملف صوتي",
                    "Live broadcast stream cannot be downloaded as a file"
                )
            } else {
                fail(
                    req.id, req.displayName, DownloadFailureStage.VALIDATE_URL, 0, cleanCandidates.first(),
                    "رابط الملف غير صالح — يجب أن يبدأ بـ https://",
                    "Invalid HTTPS download URL"
                )
            }
        }

        // 2. Check free storage before downloading
        val minRequired = (req.savedTotalBytes.takeIf { it > 0L } ?: (5L * 1024L * 1024L))
            .coerceAtLeast(1024L * 1024L)
        val freeBytes = getAvailableBytes(req.allowedDir)
        if (freeBytes > 0L && freeBytes < minRequired) {
            return fail(
                req.id, req.displayName, DownloadFailureStage.CHECK_SPACE, 0, downloadableCandidates.first(),
                "مساحة التخزين غير كافية (${AudioUrlResolver.formatBytes(freeBytes)} متاحة، المطلوب ${AudioUrlResolver.formatBytes(minRequired)})",
                "Insufficient storage space (${AudioUrlResolver.formatBytes(freeBytes)} free)"
            )
        }

        var lastFailure: CentralDownloadOutcome.Failed? = null

        for ((mirrorIdx, startUrl) in downloadableCandidates.withIndex()) {
            var attempt = 0
            while (attempt <= req.maxTransientRetries) {
                if (req.shouldPause()) throw CancellationException("Download paused")

                val resumeMatches = req.partFile.exists() &&
                    req.partFile.length() > 0L &&
                    mirrorIdx == 0 &&
                    (req.savedResolvedUrl.isBlank() || req.savedResolvedUrl == startUrl)
                var existingBytes = if (resumeMatches) req.partFile.length() else 0L
                if (!resumeMatches && req.partFile.exists() && isInsideDir(req.partFile, req.allowedDir)) {
                    req.partFile.delete()
                }

                var currentUrl = startUrl
                var redirects = 0
                var lastHttpCode = 0
                var shouldRetryThisMirror = false

                try {
                    // Follow redirects manually, upgrading any http:// redirect target to https://
                    var finalResp: okhttp3.Response? = null
                    while (redirects <= MAX_REDIRECT_HOPS) {
                        val httpReqBuilder = Request.Builder()
                            .url(currentUrl)
                            .header("User-Agent", USER_AGENT)
                            .header("Accept", "audio/mpeg, audio/mp4, audio/aac, audio/ogg, audio/*, */*")
                        if (existingBytes > 0L) {
                            httpReqBuilder.header("Range", "bytes=$existingBytes-")
                        }
                        val resp = client.newCall(httpReqBuilder.build()).execute()
                        lastHttpCode = resp.code
                        val loc = resp.header("Location").orEmpty()
                        if (resp.code in listOf(301, 302, 303, 307, 308) && loc.isNotBlank()) {
                            resp.close()
                            val nextUrl = if (allowLoopbackHttpForTest &&
                                (loc.startsWith("http://127.0.0.1:", ignoreCase = true) ||
                                    loc.startsWith("http://localhost:", ignoreCase = true) ||
                                    loc.startsWith("/"))
                            ) {
                                if (loc.startsWith("/")) {
                                    val base = java.net.URI(currentUrl)
                                    "${base.scheme}://${base.authority}$loc"
                                } else loc
                            } else {
                                Mp3QuranRadioApi.upgradeRedirectLocationToHttps(currentUrl, loc)
                            }
                            if (nextUrl == null) {
                                lastFailure = fail(
                                    req.id, req.displayName, DownloadFailureStage.RESOLVE_REDIRECT, lastHttpCode, currentUrl,
                                    "تحويل رابط غير صالح أو محظور: $loc",
                                    "Invalid redirect target: $loc"
                                )
                                break
                            }
                            if (AudioUrlResolver.isLiveStreamUrl(nextUrl)) {
                                lastFailure = fail(
                                    req.id, req.displayName, DownloadFailureStage.LIVE_STREAM, lastHttpCode, nextUrl,
                                    "يتجه الرابط إلى بث مباشر ولا يمكن تنزيله كملف",
                                    "Redirect points to a live stream"
                                )
                                break
                            }
                            currentUrl = nextUrl
                            redirects++
                            continue
                        }
                        finalResp = resp
                        break
                    }

                    if (finalResp == null) {
                        if (lastFailure == null) {
                            lastFailure = fail(
                                req.id, req.displayName, DownloadFailureStage.RESOLVE_REDIRECT, lastHttpCode, currentUrl,
                                "تجاوز الرابط الحد الأقصى للتحويلات ($MAX_REDIRECT_HOPS)",
                                "Too many redirects (>$MAX_REDIRECT_HOPS)"
                            )
                        }
                        break
                    }

                    finalResp.use { resp ->
                        val code = resp.code
                        lastHttpCode = code

                        if (code == 416) {
                            val localOk = existingBytes > req.minValidBytes && isValidAudioFile(req.partFile, req.minValidBytes)
                            if (localOk && commitFileSafely(req.partFile, req.targetFile, req.allowedDir)) {
                                val fmt = detectAudioExtension(currentUrl, resp.header("Content-Type").orEmpty())
                                return CentralDownloadOutcome.Success(currentUrl, req.targetFile, req.targetFile.length(), fmt)
                            }
                            // Range mismatch (stale/corrupt .part) -> delete .part and retry fresh from byte 0
                            if (req.partFile.exists() && isInsideDir(req.partFile, req.allowedDir)) req.partFile.delete()
                            existingBytes = 0L
                            shouldRetryThisMirror = attempt < req.maxTransientRetries
                            if (!shouldRetryThisMirror) {
                                lastFailure = fail(
                                    req.id, req.displayName, DownloadFailureStage.HTTP_RESPONSE, code, currentUrl,
                                    "تعارض في موضع الاستكمال (HTTP 416) — أعد المحاولة",
                                    "Range conflict (HTTP 416)"
                                )
                            }
                            return@use
                        }

                        if (!resp.isSuccessful) {
                            val errAr = QuranAudioDownloadManager.formatHttpErrorArabic(code)
                            lastFailure = fail(
                                req.id, req.displayName, DownloadFailureStage.HTTP_RESPONSE, code, currentUrl,
                                errAr, "HTTP $code"
                            )
                            shouldRetryThisMirror = isTransientError(code, null) && attempt < req.maxTransientRetries
                            return@use
                        }

                        val contentType = resp.header("Content-Type").orEmpty()
                        val ctLower = contentType.lowercase()
                        if (ctLower.contains("text/html") || ctLower.contains("application/json") || ctLower.contains("text/plain")) {
                            lastFailure = fail(
                                req.id, req.displayName, DownloadFailureStage.HTTP_RESPONSE, code, currentUrl,
                                "الخادم أرجع صفحة أو نصاً وليس ملفاً صوتياً ($contentType)",
                                "Non-audio Content-Type: $contentType"
                            )
                            return@use
                        }
                        if (ctLower.contains("mpegurl")) {
                            lastFailure = fail(
                                req.id, req.displayName, DownloadFailureStage.LIVE_STREAM, code, currentUrl,
                                "الرابط عبارة عن قائمة بث مباشر (HLS) وليس ملفاً صوتياً",
                                "HLS live playlist is not downloadable"
                            )
                            return@use
                        }

                        val isPartial = code == 206
                        if (!isPartial && existingBytes > 0L) {
                            existingBytes = 0L
                        }

                        val body = resp.body ?: run {
                            lastFailure = fail(
                                req.id, req.displayName, DownloadFailureStage.HTTP_RESPONSE, code, currentUrl,
                                "استجابة فارغة من الخادم",
                                "Empty response body"
                            )
                            shouldRetryThisMirror = attempt < req.maxTransientRetries
                            return@use
                        }

                        val contentLength = body.contentLength()
                        val rangeTotal = QuranAudioDownloadManager.parseTotalBytesFromContentRange(resp.header("Content-Range"))
                        val totalExpected = rangeTotal
                            ?: (if (contentLength > 0L) existingBytes + contentLength else req.savedTotalBytes)

                        // Refuse to download unbounded live streams (200 OK with no Content-Length and no Range)
                        if (code == 200 && contentLength <= 0L && resp.header("Content-Range").isNullOrBlank() && req.savedTotalBytes <= 0L) {
                            lastFailure = fail(
                                req.id, req.displayName, DownloadFailureStage.LIVE_STREAM, code, currentUrl,
                                "هذا الرابط يعمل كبث مستمر بلا حجم ملف ثابت ولا يمكن تنزيله",
                                "Unbounded live stream without Content-Length"
                            )
                            return@use
                        }

                        // Re-check free space once server reports the real file size
                        val remainingNeeded = (totalExpected - existingBytes).coerceAtLeast(0L)
                        val freeNow = getAvailableBytes(req.allowedDir)
                        if (remainingNeeded > 0L && freeNow > 0L && freeNow < remainingNeeded) {
                            lastFailure = fail(
                                req.id, req.displayName, DownloadFailureStage.CHECK_SPACE, code, currentUrl,
                                "مساحة التخزين غير كافية لهذا الملف (متاح ${AudioUrlResolver.formatBytes(freeNow)}، مطلوب ${AudioUrlResolver.formatBytes(remainingNeeded)})",
                                "Insufficient space for real Content-Length ($freeNow < $remainingNeeded)"
                            )
                            return@use
                        }

                        req.onProgress(startUrl, existingBytes, totalExpected)

                        val buffer = ByteArray(BUFFER_BYTES)
                        var downloaded = existingBytes
                        var lastEmitMs = 0L
                        var speedWindowStartMs = System.currentTimeMillis()
                        var speedWindowBytes = existingBytes
                        var currentSpeedBps = 0L

                        suspend fun pump(writeChunk: (ByteArray, Int) -> Unit) {
                            body.byteStream().use { input ->
                                while (true) {
                                    if (req.shouldPause()) throw CancellationException("Download paused")
                                    val read = input.read(buffer)
                                    if (read == -1) break
                                    writeChunk(buffer, read)
                                    downloaded += read
                                    val now = System.currentTimeMillis()
                                    val elapsed = now - speedWindowStartMs
                                    if (elapsed >= 450L) {
                                        val deltaBytes = (downloaded - speedWindowBytes).coerceAtLeast(0L)
                                        currentSpeedBps = (deltaBytes * 1000L) / elapsed.coerceAtLeast(1L)
                                        speedWindowStartMs = now
                                        speedWindowBytes = downloaded
                                    }
                                    if (now - lastEmitMs > 180L) {
                                        lastEmitMs = now
                                        req.onProgress(startUrl, downloaded, totalExpected)
                                        req.onSpeedProgress?.invoke(startUrl, downloaded, totalExpected, currentSpeedBps)
                                    }
                                }
                            }
                        }

                        if (isPartial && existingBytes > 0L) {
                            RandomAccessFile(req.partFile, "rw").use { raf ->
                                raf.seek(existingBytes)
                                pump { b, len -> raf.write(b, 0, len) }
                            }
                        } else {
                            FileOutputStream(req.partFile, false).use { fos ->
                                pump { b, len -> fos.write(b, 0, len) }
                            }
                        }

                        req.onProgress(startUrl, downloaded, totalExpected)

                        val actualLen = if (req.partFile.exists()) req.partFile.length() else 0L
                        val sizeOk = QuranAudioDownloadManager.isFileSizeComplete(actualLen, totalExpected)
                        val headerOk = isValidAudioFile(req.partFile, req.minValidBytes)

                        if (!sizeOk) {
                            // Keep partial file on disk so Resume / Retry continues from where it stopped
                            lastFailure = fail(
                                req.id, req.displayName, DownloadFailureStage.VERIFY_INTEGRITY, code, currentUrl,
                                "انقطع التنزيل قبل اكتمال الملف (${AudioUrlResolver.formatBytes(actualLen)} من ${AudioUrlResolver.formatBytes(totalExpected)})",
                                "Incomplete file ($actualLen/$totalExpected bytes)"
                            )
                            shouldRetryThisMirror = attempt < req.maxTransientRetries
                            return@use
                        }
                        if (!headerOk) {
                            if (req.partFile.exists() && isInsideDir(req.partFile, req.allowedDir)) req.partFile.delete()
                            lastFailure = fail(
                                req.id, req.displayName, DownloadFailureStage.VERIFY_INTEGRITY, code, currentUrl,
                                "الملف الذي تم تنزيله تالف أو ليس بصيغة صوتية مدعومة (MP3/M4A/AAC/OGG)",
                                "Downloaded file failed audio header check"
                            )
                            return@use
                        }

                        if (!commitFileSafely(req.partFile, req.targetFile, req.allowedDir)) {
                            lastFailure = fail(
                                req.id, req.displayName, DownloadFailureStage.COMMIT_FILE, code, currentUrl,
                                "تعذّر حفظ الملف في مجلد التطبيق الخاص — تحقق من المساحة المتاحة",
                                "Failed to commit downloaded file to private storage"
                            )
                            return@use
                        }

                        val fmt = detectAudioExtension(currentUrl, contentType)
                        AudioDiagnosticLog.record("DL_OK", currentUrl, "id=${req.id} bytes=$actualLen fmt=$fmt")
                        return CentralDownloadOutcome.Success(
                            resolvedUrl = startUrl,
                            file = req.targetFile,
                            sizeBytes = req.targetFile.length(),
                            format = fmt
                        )
                    }
                } catch (ce: CancellationException) {
                    throw ce
                } catch (e: Exception) {
                    val stage = if (e is java.io.IOException && req.partFile.exists() && req.partFile.length() > existingBytes) {
                        DownloadFailureStage.READ_STREAM
                    } else {
                        DownloadFailureStage.HTTP_RESPONSE
                    }
                    lastFailure = fail(
                        req.id, req.displayName, stage, lastHttpCode, currentUrl,
                        formatThrowableArabic(e),
                        "${e.javaClass.simpleName}: ${e.localizedMessage.orEmpty()}"
                    )
                    shouldRetryThisMirror = isTransientError(lastHttpCode, e) && attempt < req.maxTransientRetries
                }

                if (shouldRetryThisMirror) {
                    attempt++
                    val backoffMs = 800L * attempt
                    AudioDiagnosticLog.record("DL_RETRY", currentUrl, "id=${req.id} attempt=$attempt backoff=${backoffMs}ms")
                    delay(backoffMs)
                } else {
                    break
                }
            }
        }

        return lastFailure ?: fail(
            req.id, req.displayName, DownloadFailureStage.HTTP_RESPONSE, 0, downloadableCandidates.first(),
            "فشلت جميع روابط التحميل المتاحة — تحقق من الإنترنت وأعد المحاولة",
            "All download mirrors failed"
        )
    }

    fun isValidAudioFile(file: File, minValidBytes: Long): Boolean = runCatching {
        if (!file.exists() || file.length() <= minValidBytes) return false
        val header = ByteArray(16)
        val read = file.inputStream().use { it.read(header) }
        read >= 3 && QuranAudioDownloadManager.isValidAudioHeader(header)
    }.getOrDefault(false)

    private fun fail(
        id: String,
        name: String,
        stage: DownloadFailureStage,
        httpCode: Int,
        url: String,
        msgAr: String,
        msgEn: String,
        categoryKey: String = "surahs"
    ): CentralDownloadOutcome.Failed {
        val fullAr = "[${stage.labelAr}] $msgAr"
        val fullEn = "[${stage.labelEn}] $msgEn"
        AudioDiagnosticLog.record("DL_FAIL", url, "id=$id name=$name stage=${stage.name} http=$httpCode $msgEn")
        DownloadErrorLogStore.record(
            uniqueId = id,
            displayName = name,
            categoryKey = categoryKey,
            stage = stage,
            httpCode = httpCode,
            url = url,
            reasonAr = fullAr,
            reasonEn = fullEn
        )
        return CentralDownloadOutcome.Failed(
            stage = stage,
            httpCode = httpCode,
            failedUrl = url,
            messageAr = fullAr,
            messageEn = fullEn
        )
    }
}
