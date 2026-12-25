package com.example.data

import com.example.model.AudioUrlResolver
import com.example.model.EditionOption
import com.example.model.RadioEpisodeDoc
import com.example.model.RadioStationDoc
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.InterruptedIOException
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import java.util.concurrent.TimeUnit
import javax.net.ssl.SSLException

enum class AudioDiagnosticSourceType(val labelAr: String, val labelEn: String) {
    RECITER("قارئ", "Reciter"),
    RADIO("إذاعة", "Radio"),
    EPISODE("حلقة", "Episode")
}

/**
 * Exact 5-way link classification required by the Audio Diagnostics Admin tool.
 */
enum class AudioLinkClassification(
    val key: String,
    val labelAr: String,
    val labelEn: String,
    val isFailure: Boolean
) {
    LIVE_STREAM("live_stream", "رابط بث مباشر", "Live Stream", isFailure = false),
    DOWNLOADABLE_AUDIO("downloadable_audio", "رابط ملف صوتي قابل للتنزيل", "Downloadable Audio File", isFailure = false),
    INVALID_URL("invalid_url", "رابط غير صالح", "Invalid URL", isFailure = true),
    AUTH_REQUIRED("auth_required", "رابط يحتاج صلاحيات", "Auth / Permission Required", isFailure = true),
    BLOCKED_OR_UNAVAILABLE("blocked_or_unavailable", "رابط محظور أو غير متاح", "Blocked or Unavailable", isFailure = true)
}

data class AudioDiagnosticTarget(
    val id: String,
    val sourceType: AudioDiagnosticSourceType,
    val nameAr: String,
    val nameEn: String,
    val url: String,
    val declaredLive: Boolean = false,
    val editionId: String = "",
    val surahNumber: Int = 1,
    val stationId: String = ""
)

data class AudioDiagnosticResult(
    val id: String,
    val sourceType: AudioDiagnosticSourceType,
    val nameAr: String,
    val nameEn: String,
    val url: String,
    val finalUrl: String = "",
    val connected: Boolean = false,
    val httpCode: Int = 0,
    val contentType: String = "",
    val fileSizeBytes: Long? = null,
    val playable: Boolean = false,
    val downloadable: Boolean = false,
    val classification: AudioLinkClassification,
    val failureReasonAr: String = "",
    val failureReasonEn: String = "",
    val lastCheckedAtMs: Long = 0L,
    val redirectedCount: Int = 0,
    val upgradedToHttps: Boolean = false,
    val bytesSampled: Int = 0,
    val detectedFormat: String = "",
    val declaredLive: Boolean = false,
    val editionId: String = "",
    val surahNumber: Int = 1,
    val stationId: String = ""
)

data class AudioDiagnosticsScanState(
    val isScanning: Boolean = false,
    val scannedCount: Int = 0,
    val totalCount: Int = 0,
    val currentLabel: String = "",
    val results: List<AudioDiagnosticResult> = emptyList(),
    val lastFullScanAtMs: Long = 0L
) {
    val liveCount: Int get() = results.count { it.classification == AudioLinkClassification.LIVE_STREAM }
    val downloadableCount: Int get() = results.count { it.classification == AudioLinkClassification.DOWNLOADABLE_AUDIO }
    val invalidCount: Int get() = results.count { it.classification == AudioLinkClassification.INVALID_URL }
    val authCount: Int get() = results.count { it.classification == AudioLinkClassification.AUTH_REQUIRED }
    val blockedCount: Int get() = results.count { it.classification == AudioLinkClassification.BLOCKED_OR_UNAVAILABLE }
    val failedCount: Int get() = results.count { it.classification.isFailure }
}

/**
 * Safe audio link diagnostics engine that NEVER relies on HTTP HEAD alone.
 * Sends a bounded Range GET (`bytes=0-4095`), follows up to 5 redirects while upgrading
 * cleartext `http://` targets (like RadioJar) to `https://`, reads at most 4 KB to inspect
 * real audio magic bytes (ID3v2, MPEG frame sync, ADTS AAC, OggS, MP4/M4A ftyp, HLS #EXTM3U),
 * and closes the stream immediately so large files are never downloaded in full.
 */
object AudioDiagnosticsEngine {
    private const val MAX_REDIRECT_HOPS = 5
    private const val MAX_SAMPLE_BYTES = 4096
    private const val USER_AGENT = "Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36 NoorAlQuran/1.0"

    private val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(10, TimeUnit.SECONDS)
        .followRedirects(false)
        .followSslRedirects(false)
        .build()

    fun buildTargets(
        reciters: List<EditionOption>,
        stations: List<RadioStationDoc>,
        episodes: List<RadioEpisodeDoc>
    ): List<AudioDiagnosticTarget> {
        val list = mutableListOf<AudioDiagnosticTarget>()

        // 1. All Reciters (primary resolved URL for Surah 1 Al-Fatihah as safe lightweight probe)
        reciters.forEach { r ->
            val primaryUrl = AudioUrlResolver.resolveSurahUrl(r.id, 1, r.sourceUrl)
            list.add(
                AudioDiagnosticTarget(
                    id = "reciter_${r.id}",
                    sourceType = AudioDiagnosticSourceType.RECITER,
                    nameAr = "${r.nameAr} (سورة الفاتحة)",
                    nameEn = "${r.nameEn} (Al-Fatihah)",
                    url = primaryUrl,
                    declaredLive = false,
                    editionId = r.id,
                    surahNumber = 1
                )
            )
        }

        // 2. All Radio Stations
        stations.forEach { st ->
            list.add(
                AudioDiagnosticTarget(
                    id = "radio_${st.id}",
                    sourceType = AudioDiagnosticSourceType.RADIO,
                    nameAr = st.nameAr,
                    nameEn = st.nameEn,
                    url = st.liveStreamUrl.trim(),
                    declaredLive = true,
                    stationId = st.id
                )
            )
        }

        // 3. All downloadable Radio Episodes (deduped by URL? No, show each episode clearly with station context)
        episodes.forEach { ep ->
            list.add(
                AudioDiagnosticTarget(
                    id = "episode_${ep.id}",
                    sourceType = AudioDiagnosticSourceType.EPISODE,
                    nameAr = "${ep.titleAr} — ${ep.reciterNameAr}",
                    nameEn = "${ep.titleEn} — ${ep.reciterNameEn}",
                    url = ep.audioUrl.trim(),
                    declaredLive = false,
                    editionId = ep.reciterEdition,
                    surahNumber = ep.surahNumber.toInt().coerceAtLeast(1),
                    stationId = ep.stationId
                )
            )
        }

        return list
    }

    /** Pure helper validating URL syntax before making any network request. */
    fun isSyntacticallyValidHttpUrl(rawUrl: String): Boolean {
        val t = rawUrl.trim()
        if (t.isBlank() || t.contains(" ")) return false
        val uri = runCatching { java.net.URI(t) }.getOrNull() ?: return false
        val scheme = uri.scheme?.lowercase().orEmpty()
        return (scheme == "https" || scheme == "http") && !uri.host.isNullOrBlank()
    }

    /** Detects audio format label from sampled bytes, content type, and URL. */
    fun detectAudioSignature(bytes: ByteArray, contentType: String, url: String): String {
        val ct = contentType.lowercase()
        val u = url.lowercase()
        if (bytes.size >= 7) {
            val headText = String(bytes, 0, bytes.size.coerceAtMost(64), Charsets.US_ASCII)
            if (headText.startsWith("#EXTM3U")) return "HLS"
        }
        if (bytes.size >= 3) {
            val b0 = bytes[0].toInt() and 0xFF
            val b1 = bytes[1].toInt() and 0xFF
            val b2 = bytes[2].toInt() and 0xFF
            if (b0 == 'I'.code && b1 == 'D'.code && b2 == '3'.code) return "MP3 (ID3)"
            if (b0 == 0xFF && (b1 and 0xE0) == 0xE0 && (b1 and 0x06) != 0x00) return "MP3"
            if (b0 == 0xFF && (b1 and 0xF6) == 0xF0) return "AAC (ADTS)"
        }
        if (bytes.size >= 4) {
            val b0 = bytes[0].toInt() and 0xFF
            val b1 = bytes[1].toInt() and 0xFF
            val b2 = bytes[2].toInt() and 0xFF
            val b3 = bytes[3].toInt() and 0xFF
            if (b0 == 'O'.code && b1 == 'g'.code && b2 == 'g'.code && b3 == 'S'.code) return "OGG"
        }
        if (bytes.size >= 8 &&
            bytes[4].toInt().toChar() == 'f' &&
            bytes[5].toInt().toChar() == 't' &&
            bytes[6].toInt().toChar() == 'y' &&
            bytes[7].toInt().toChar() == 'p'
        ) return "M4A/MP4"
        return when {
            ct.contains("mpegurl") || u.contains(".m3u8") -> "HLS"
            ct.contains("ogg") || u.endsWith(".ogg") -> "OGG"
            ct.contains("aac") || u.endsWith(".aac") -> "AAC"
            ct.contains("mp4") || u.endsWith(".m4a") -> "M4A"
            ct.contains("mpeg") || ct.contains("audio/mp3") || u.endsWith(".mp3") -> "MP3"
            else -> ""
        }
    }

    /**
     * Pure classification helper covering all 5 required diagnostic categories.
     * Tested directly in unit/Robolectric tests without network dependencies.
     */
    fun classifyResponse(
        rawUrl: String,
        finalUrl: String,
        httpCode: Int,
        contentType: String,
        sampledBytes: ByteArray,
        contentRangeHeader: String?,
        contentLengthHeader: Long?,
        declaredLive: Boolean,
        ioErrorReasonAr: String? = null,
        ioErrorReasonEn: String? = null
    ): Triple<AudioLinkClassification, Pair<Boolean, Boolean>, Pair<String, String>> {
        if (rawUrl.isBlank()) {
            return Triple(
                AudioLinkClassification.INVALID_URL,
                false to false,
                "لا يوجد رابط مُعدّ لهذه المحطة" to "No URL configured for this item"
            )
        }
        if (!isSyntacticallyValidHttpUrl(rawUrl)) {
            return Triple(
                AudioLinkClassification.INVALID_URL,
                false to false,
                "صيغة الرابط غير صالحة" to "Malformed URL syntax"
            )
        }
        if (!ioErrorReasonAr.isNullOrBlank()) {
            return Triple(
                AudioLinkClassification.BLOCKED_OR_UNAVAILABLE,
                false to false,
                ioErrorReasonAr to (ioErrorReasonEn ?: ioErrorReasonAr)
            )
        }
        if (httpCode == 401 || httpCode == 403) {
            return Triple(
                AudioLinkClassification.AUTH_REQUIRED,
                false to false,
                "يحتاج صلاحيات أو محظور الوصول (HTTP $httpCode)" to "Unauthorized or forbidden (HTTP $httpCode)"
            )
        }
        if (httpCode !in 200..299) {
            val ar = QuranAudioDownloadManager.formatHttpErrorArabic(httpCode)
            return Triple(
                AudioLinkClassification.BLOCKED_OR_UNAVAILABLE,
                false to false,
                ar to "HTTP $httpCode"
            )
        }

        val ctLower = contentType.lowercase()
        val isHtmlOrJson = ctLower.contains("text/html") || ctLower.contains("application/json") || ctLower.contains("text/plain")
        val headText = if (sampledBytes.isNotEmpty()) {
            String(sampledBytes, 0, sampledBytes.size.coerceAtMost(32), Charsets.US_ASCII).lowercase()
        } else ""
        val looksLikeHls = headText.startsWith("#extm3u") || ctLower.contains("mpegurl") || finalUrl.lowercase().contains(".m3u8")
        if ((isHtmlOrJson && !looksLikeHls) || headText.contains("<!doctype") || headText.contains("<html")) {
            return Triple(
                AudioLinkClassification.INVALID_URL,
                false to false,
                "الرابط يُرجع صفحة ويب أو نصاً وليس صوتاً ($contentType)" to "Non-audio response ($contentType)"
            )
        }

        val hasAudioMagic = QuranAudioDownloadManager.isValidAudioHeader(sampledBytes) || looksLikeHls
        val hasAudioContentType = ctLower.contains("audio") || ctLower.contains("mpeg") || ctLower.contains("aac") ||
            ctLower.contains("ogg") || ctLower.contains("mp4") || ctLower.contains("octet-stream") || looksLikeHls

        if (sampledBytes.isEmpty()) {
            return Triple(
                AudioLinkClassification.BLOCKED_OR_UNAVAILABLE,
                false to false,
                "الاتصال نجح لكن لم تصل أي بيانات صوتية" to "Connected but returned zero audio bytes"
            )
        }
        if (!hasAudioMagic && !hasAudioContentType) {
            return Triple(
                AudioLinkClassification.INVALID_URL,
                false to false,
                "البيانات المقروءة ليست بصيغة صوتية صالحة ($contentType)" to "Sampled bytes are not a valid audio format ($contentType)"
            )
        }

        val hasKnownFileSize = (QuranAudioDownloadManager.parseTotalBytesFromContentRange(contentRangeHeader) ?: 0L) > 0L ||
            ((contentLengthHeader ?: 0L) > 0L && httpCode == 200)
        val isLive = declaredLive ||
            looksLikeHls ||
            AudioUrlResolver.isLiveStreamUrl(rawUrl) ||
            AudioUrlResolver.isLiveStreamUrl(finalUrl) ||
            (httpCode == 200 && !hasKnownFileSize && contentRangeHeader.isNullOrBlank())

        return if (isLive) {
            Triple(
                AudioLinkClassification.LIVE_STREAM,
                true to false,
                "" to ""
            )
        } else {
            Triple(
                AudioLinkClassification.DOWNLOADABLE_AUDIO,
                true to true,
                "" to ""
            )
        }
    }

    suspend fun probeTarget(target: AudioDiagnosticTarget): AudioDiagnosticResult = withContext(Dispatchers.IO) {
        val now = System.currentTimeMillis()
        val rawUrl = target.url.trim()
        if (rawUrl.isBlank()) {
            return@withContext AudioDiagnosticResult(
                id = target.id,
                sourceType = target.sourceType,
                nameAr = target.nameAr,
                nameEn = target.nameEn,
                url = "",
                classification = AudioLinkClassification.INVALID_URL,
                failureReasonAr = "لا يوجد رابط مُعدّ لهذه المحطة",
                failureReasonEn = "No URL configured",
                lastCheckedAtMs = now,
                declaredLive = target.declaredLive,
                editionId = target.editionId,
                surahNumber = target.surahNumber,
                stationId = target.stationId
            )
        }
        if (!isSyntacticallyValidHttpUrl(rawUrl)) {
            return@withContext AudioDiagnosticResult(
                id = target.id,
                sourceType = target.sourceType,
                nameAr = target.nameAr,
                nameEn = target.nameEn,
                url = rawUrl,
                classification = AudioLinkClassification.INVALID_URL,
                failureReasonAr = "صيغة الرابط غير صالحة",
                failureReasonEn = "Invalid URL syntax",
                lastCheckedAtMs = now,
                declaredLive = target.declaredLive,
                editionId = target.editionId,
                surahNumber = target.surahNumber,
                stationId = target.stationId
            )
        }

        val startUrl = AudioUrlResolver.normalizeHttpsStreamUrl(rawUrl) ?: rawUrl
        var currentUrl = startUrl
        var redirects = 0
        var upgradedHttps = rawUrl.startsWith("http://", ignoreCase = true)

        try {
            while (redirects <= MAX_REDIRECT_HOPS) {
                val req = Request.Builder()
                    .url(currentUrl)
                    .header("User-Agent", USER_AGENT)
                    .header("Accept", "audio/mpeg, audio/*, */*")
                    .header("Range", "bytes=0-${MAX_SAMPLE_BYTES - 1}")
                    .build()

                client.newCall(req).execute().use { resp ->
                    val code = resp.code
                    val ctype = resp.header("Content-Type").orEmpty()
                    val location = resp.header("Location").orEmpty()

                    if (code in listOf(301, 302, 303, 307, 308) && location.isNotBlank()) {
                        if (location.trim().startsWith("http://", ignoreCase = true)) {
                            upgradedHttps = true
                        }
                        val nextUrl = Mp3QuranRadioApi.upgradeRedirectLocationToHttps(currentUrl, location)
                            ?: return@withContext AudioDiagnosticResult(
                                id = target.id,
                                sourceType = target.sourceType,
                                nameAr = target.nameAr,
                                nameEn = target.nameEn,
                                url = rawUrl,
                                finalUrl = location,
                                connected = false,
                                httpCode = code,
                                contentType = ctype,
                                classification = AudioLinkClassification.INVALID_URL,
                                failureReasonAr = "تحويل غير آمن أو غير صالح: $location",
                                failureReasonEn = "Invalid redirect target: $location",
                                lastCheckedAtMs = now,
                                redirectedCount = redirects,
                                upgradedToHttps = upgradedHttps,
                                declaredLive = target.declaredLive,
                                editionId = target.editionId,
                                surahNumber = target.surahNumber,
                                stationId = target.stationId
                            )
                        currentUrl = nextUrl
                        redirects++
                    } else {
                        val contentRange = resp.header("Content-Range")
                        val contentLengthHeader = resp.header("Content-Length")?.toLongOrNull()
                        val sampledBytes = if (code in 200..299) {
                            resp.body?.byteStream()?.use { stream ->
                                val buf = ByteArray(MAX_SAMPLE_BYTES)
                                var totalRead = 0
                                while (totalRead < MAX_SAMPLE_BYTES) {
                                    val n = stream.read(buf, totalRead, MAX_SAMPLE_BYTES - totalRead)
                                    if (n <= 0) break
                                    totalRead += n
                                    // Stop early once we have enough bytes to verify signature on live streams
                                    if (target.declaredLive && totalRead >= 512) break
                                }
                                buf.copyOf(totalRead)
                            } ?: ByteArray(0)
                        } else {
                            ByteArray(0)
                        }

                        val (classification, playDl, reasons) = classifyResponse(
                            rawUrl = rawUrl,
                            finalUrl = currentUrl,
                            httpCode = code,
                            contentType = ctype,
                            sampledBytes = sampledBytes,
                            contentRangeHeader = contentRange,
                            contentLengthHeader = contentLengthHeader,
                            declaredLive = target.declaredLive
                        )
                        val fileSize = if (classification == AudioLinkClassification.DOWNLOADABLE_AUDIO) {
                            QuranAudioDownloadManager.parseTotalBytesFromContentRange(contentRange)
                                ?: contentLengthHeader?.takeIf { it > 0L && code == 200 }
                        } else {
                            null
                        }
                        val fmt = detectAudioSignature(sampledBytes, ctype, currentUrl)
                        val reasonAr = if (classification.isFailure) reasons.first else ""
                        val reasonEn = if (classification.isFailure) reasons.second else ""
                        return@withContext AudioDiagnosticResult(
                            id = target.id,
                            sourceType = target.sourceType,
                            nameAr = target.nameAr,
                            nameEn = target.nameEn,
                            url = rawUrl,
                            finalUrl = currentUrl,
                            connected = code in 200..299,
                            httpCode = code,
                            contentType = ctype.ifBlank { if (fmt.isNotBlank()) "audio/$fmt" else "—" },
                            fileSizeBytes = fileSize,
                            playable = playDl.first,
                            downloadable = playDl.second,
                            classification = classification,
                            failureReasonAr = reasonAr,
                            failureReasonEn = reasonEn,
                            lastCheckedAtMs = now,
                            redirectedCount = redirects,
                            upgradedToHttps = upgradedHttps,
                            bytesSampled = sampledBytes.size,
                            detectedFormat = fmt,
                            declaredLive = target.declaredLive,
                            editionId = target.editionId,
                            surahNumber = target.surahNumber,
                            stationId = target.stationId
                        )
                    }
                }
            }
            AudioDiagnosticResult(
                id = target.id,
                sourceType = target.sourceType,
                nameAr = target.nameAr,
                nameEn = target.nameEn,
                url = rawUrl,
                finalUrl = currentUrl,
                classification = AudioLinkClassification.BLOCKED_OR_UNAVAILABLE,
                failureReasonAr = "عدد التحويلات تجاوز الحد الأقصى ($MAX_REDIRECT_HOPS)",
                failureReasonEn = "Too many redirects (>$MAX_REDIRECT_HOPS)",
                lastCheckedAtMs = now,
                redirectedCount = redirects,
                upgradedToHttps = upgradedHttps,
                declaredLive = target.declaredLive,
                editionId = target.editionId,
                surahNumber = target.surahNumber,
                stationId = target.stationId
            )
        } catch (ce: CancellationException) {
            throw ce
        } catch (e: Exception) {
            val (arMsg, enMsg) = when (e) {
                is UnknownHostException -> "تعذّر العثور على النطاق (DNS)" to "DNS lookup failed"
                is SocketTimeoutException, is InterruptedIOException -> "انتهت مهلة الاتصال بالخادم" to "Connection timed out"
                is SSLException -> "خطأ في شهادة الأمان SSL/TLS" to "SSL/TLS handshake failed"
                else -> "فشل الاتصال: ${e.localizedMessage ?: e.javaClass.simpleName}" to (e.localizedMessage ?: e.javaClass.simpleName)
            }
            AudioDiagnosticResult(
                id = target.id,
                sourceType = target.sourceType,
                nameAr = target.nameAr,
                nameEn = target.nameEn,
                url = rawUrl,
                finalUrl = currentUrl,
                connected = false,
                classification = AudioLinkClassification.BLOCKED_OR_UNAVAILABLE,
                failureReasonAr = arMsg,
                failureReasonEn = enMsg,
                lastCheckedAtMs = now,
                redirectedCount = redirects,
                upgradedToHttps = upgradedHttps,
                declaredLive = target.declaredLive,
                editionId = target.editionId,
                surahNumber = target.surahNumber,
                stationId = target.stationId
            )
        }
    }
}

/**
 * Retains Audio Diagnostics scan state across Admin Dashboard tab switches without forcing re-scans.
 */
object AudioDiagnosticsStore {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var scanJob: Job? = null

    private val _state = MutableStateFlow(AudioDiagnosticsScanState())
    val state: StateFlow<AudioDiagnosticsScanState> = _state.asStateFlow()

    fun runScan(targets: List<AudioDiagnosticTarget>, isFullScan: Boolean = true) {
        if (targets.isEmpty()) return
        scanJob?.cancel()
        scanJob = scope.launch {
            val existingById = _state.value.results.associateBy { it.id }.toMutableMap()
            _state.update {
                it.copy(
                    isScanning = true,
                    scannedCount = 0,
                    totalCount = targets.size,
                    currentLabel = targets.first().nameAr
                )
            }
            try {
                targets.forEachIndexed { idx, target ->
                    _state.update { it.copy(currentLabel = target.nameAr, scannedCount = idx) }
                    val res = AudioDiagnosticsEngine.probeTarget(target)
                    existingById[res.id] = res
                    val ordered = existingById.values.sortedWith(
                        compareBy<AudioDiagnosticResult> { !it.classification.isFailure }
                            .thenBy { it.sourceType.ordinal }
                            .thenBy { it.nameAr }
                    )
                    _state.update {
                        it.copy(
                            scannedCount = idx + 1,
                            results = ordered
                        )
                    }
                    if (res.classification.isFailure) {
                        AudioDiagnosticLog.record(
                            "DIAG_FAIL",
                            res.url,
                            "${res.classification.key} http=${res.httpCode} ${res.failureReasonEn}"
                        )
                    }
                }
            } finally {
                _state.update {
                    it.copy(
                        isScanning = false,
                        currentLabel = "",
                        lastFullScanAtMs = if (isFullScan) System.currentTimeMillis() else it.lastFullScanAtMs
                    )
                }
            }
        }
    }

    fun retryFailed(allTargets: List<AudioDiagnosticTarget>) {
        val failedIds = _state.value.results.filter { it.classification.isFailure }.map { it.id }.toSet()
        if (failedIds.isEmpty()) return
        val subset = allTargets.filter { it.id in failedIds }
        runScan(subset, isFullScan = false)
    }

    fun testSingle(target: AudioDiagnosticTarget) {
        runScan(listOf(target), isFullScan = false)
    }

    fun cancelScan() {
        scanJob?.cancel()
        scanJob = null
        _state.update { it.copy(isScanning = false, currentLabel = "") }
    }
}
