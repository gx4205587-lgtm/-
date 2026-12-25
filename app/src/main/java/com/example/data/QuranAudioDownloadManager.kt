package com.example.data

import android.content.Context
import android.os.StatFs
import com.example.model.AudioUrlResolver
import com.example.model.RadioHealthStatus
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.concurrent.TimeUnit

enum class DownloadStatus {
    QUEUED,
    DOWNLOADING,
    PAUSED,
    COMPLETED,
    FAILED
}

data class DownloadTaskState(
    val key: String,
    val reciterEdition: String,
    val surahNumber: Int,
    val sourceUrlTemplate: String = "",
    val resolvedUrl: String = "",
    val downloadedBytes: Long = 0L,
    val totalBytes: Long = 0L,
    val status: DownloadStatus = DownloadStatus.QUEUED,
    val errorMessage: String? = null,
    val qualityKey: String = "medium",
    val audioFormat: String = "mp3",
    val bitrateKbps: Int = 0,
    val speedBytesPerSec: Long = 0L
) {
    val progress: Float
        get() = if (totalBytes > 0L) (downloadedBytes.toFloat() / totalBytes.toFloat()).coerceIn(0f, 1f) else 0f

    val remainingBytes: Long
        get() = if (totalBytes > 0L && status != DownloadStatus.COMPLETED) {
            (totalBytes - downloadedBytes).coerceAtLeast(0L)
        } else 0L
}

data class DownloadedAudioInfo(
    val key: String,
    val reciterEdition: String,
    val surahNumber: Int,
    val sizeBytes: Long,
    val qualityKey: String = "medium",
    val audioFormat: String = "mp3",
    val bitrateKbps: Int = 0
)

data class DownloadManagerState(
    val completedKeys: Set<String> = emptySet(),
    val downloadedFiles: List<DownloadedAudioInfo> = emptyList(),
    val totalStorageBytes: Long = 0L,
    val tasks: Map<String, DownloadTaskState> = emptyMap(),
    val activeKey: String? = null,
    val isQueueRunning: Boolean = false
) {
    val partialTasks: List<DownloadTaskState>
        get() = tasks.values.filter { it.status == DownloadStatus.PAUSED || it.status == DownloadStatus.FAILED }
            .sortedWith(compareBy({ it.reciterEdition }, { it.surahNumber }))

    val queuedCount: Int
        get() = tasks.values.count { it.status == DownloadStatus.QUEUED || it.status == DownloadStatus.DOWNLOADING }

    fun sizeForReciter(reciterEdition: String): Long =
        downloadedFiles.filter { it.reciterEdition == reciterEdition }.sumOf { it.sizeBytes }

    fun countForReciter(reciterEdition: String): Int =
        downloadedFiles.count { it.reciterEdition == reciterEdition }
}

/**
 * Resumable HTTP Range download manager storing MP3 files in app-private storage (`filesDir/quran_audio`).
 * Supports single surah, batch multi-surah, full Mushaf (114 surahs), pause/resume across restarts,
 * cancel, retry, re-download, per-file size, and total storage accounting.
 */
class QuranAudioDownloadManager(
    context: Context,
    private val scope: CoroutineScope
) {
    companion object {
        private const val MIN_VALID_MP3_BYTES = 10_000L

        fun buildKey(reciterEdition: String, surahNumber: Int): String = "${reciterEdition}_$surahNumber"

        fun parseKey(key: String): Pair<String, Int>? {
            val splitIdx = key.lastIndexOf('_')
            if (splitIdx <= 0) return null
            val reciter = key.substring(0, splitIdx)
            val surah = key.substring(splitIdx + 1).toIntOrNull() ?: return null
            return reciter to surah
        }

        /** Verifies that opening bytes match ID3v2, MPEG frame sync, ADTS AAC, OggS, or MP4/M4A ftyp header. */
        fun isValidAudioHeader(header: ByteArray): Boolean {
            if (header.size < 3) return false
            if (isValidMp3Header(header)) return true
            val b0 = header[0].toInt() and 0xFF
            val b1 = header[1].toInt() and 0xFF
            val b2 = header[2].toInt() and 0xFF
            // ADTS AAC sync word: 0xFFF (12 bits) with layer == 00
            if (b0 == 0xFF && (b1 and 0xF6) == 0xF0) return true
            if (header.size >= 4) {
                val b3 = header[3].toInt() and 0xFF
                // OggS
                if (b0 == 'O'.code && b1 == 'g'.code && b2 == 'g'.code && b3 == 'S'.code) return true
            }
            // MP4/M4A ftyp box at offset 4
            if (header.size >= 8 &&
                header[4].toInt().toChar() == 'f' &&
                header[5].toInt().toChar() == 't' &&
                header[6].toInt().toChar() == 'y' &&
                header[7].toInt().toChar() == 'p'
            ) return true
            return false
        }

        /** Verifies that the opening bytes match an ID3v2 tag or a valid MPEG audio frame sync word. */
        fun isValidMp3Header(header: ByteArray): Boolean {
            if (header.size < 3) return false
            val b0 = header[0].toInt() and 0xFF
            val b1 = header[1].toInt() and 0xFF
            val b2 = header[2].toInt() and 0xFF
            // ID3v2 tag ("ID3")
            if (b0 == 'I'.code && b1 == 'D'.code && b2 == '3'.code) return true
            // MPEG Audio frame sync: 11 set bits (0xFF followed by 0xE0..0xFF), valid layer != 00
            if (b0 == 0xFF && (b1 and 0xE0) == 0xE0 && (b1 and 0x06) != 0x00) return true
            return false
        }

        /** Checks whether downloaded byte count matches server's expected size (with small 0-byte tolerance). */
        fun isFileSizeComplete(actualBytes: Long, expectedTotalBytes: Long): Boolean {
            if (actualBytes <= MIN_VALID_MP3_BYTES) return false
            if (expectedTotalBytes <= 0L) return true
            return actualBytes >= expectedTotalBytes
        }

        fun formatHttpErrorArabic(code: Int): String = when (code) {
            401 -> "يتطلب صلاحية دخول (HTTP 401)"
            403 -> "ممنوع / يحتاج صلاحيات (HTTP 403)"
            404 -> "الملف غير موجود (HTTP 404)"
            410 -> "الرابط محذوف نهائياً (HTTP 410)"
            429 -> "طلبات كثيرة مؤقتاً (HTTP 429)"
            451 -> "محجوب قانونياً أو جغرافياً (HTTP 451)"
            500, 502, 503, 504 -> "الخادم غير متاح مؤقتاً (HTTP $code)"
            else -> "خطأ خادم (HTTP $code)"
        }

        /** Extracts total file size from an HTTP Content-Range header like "bytes 1024-2047/98765". */
        fun parseTotalBytesFromContentRange(contentRange: String?): Long? {
            if (contentRange.isNullOrBlank()) return null
            val slashIdx = contentRange.lastIndexOf('/')
            if (slashIdx <= 0 || slashIdx == contentRange.lastIndex) return null
            val totalStr = contentRange.substring(slashIdx + 1).trim()
            return totalStr.toLongOrNull()?.takeIf { it > 0L }
        }
    }

    private val appContext: Context = context.applicationContext
    private val internalAudioDir = File(context.filesDir, "quran_audio").apply { mkdirs() }
    private val externalAudioDir: File? = runCatching {
        context.getExternalFilesDir(android.os.Environment.DIRECTORY_MUSIC)?.let { File(it, "quran_audio") }
    }.getOrNull()
    private val audioDir: File get() = internalAudioDir
    private val metaFile = File(internalAudioDir, "downloads_meta.json")
    private val qualityMetaFile = File(internalAudioDir, "downloads_quality_meta.json")
    private val supportedExtensions = setOf("mp3", "m4a", "aac", "opus")
    @Volatile
    private var currentSettings: com.example.model.DownloadSettingsState = com.example.model.DownloadSettingsState()
    private val fileQualityMeta = java.util.concurrent.ConcurrentHashMap<String, Triple<String, String, Int>>()

    private val httpClient = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(45, TimeUnit.SECONDS)
        .followRedirects(true)
        .followSslRedirects(true)
        .addInterceptor { chain ->
            val req = chain.request().newBuilder()
                .header("User-Agent", "Mozilla/5.0 (Linux; Android 13) AppleWebKit/537.36 NoorAlQuran/1.0")
                .header("Accept", "audio/mpeg, audio/mp4, audio/aac, audio/opus, audio/*, */*")
                .build()
            chain.proceed(req)
        }
        .build()

    var onDownloadFailed: ((surahNumber: Int, message: String) -> Unit)? = null

    private var workerJob: Job? = null
    private val _state = MutableStateFlow(DownloadManagerState())
    val state: StateFlow<DownloadManagerState> = _state.asStateFlow()

    init {
        DownloadErrorLogStore.init(context)
        com.example.model.DownloadStatsStore.init(context)
        com.example.model.AudioQualityPolicyStore.init(context)
        loadQualityMeta()
        refreshFromDisk()
    }

    fun updateDownloadSettings(settings: com.example.model.DownloadSettingsState) {
        currentSettings = settings.normalized()
    }

    fun getDownloadSettings(): com.example.model.DownloadSettingsState = currentSettings

    fun getStorageDir(locationKey: String = currentSettings.storageLocation): File {
        val wantExternal = locationKey.equals("external", ignoreCase = true)
        val ext = externalAudioDir
        if (wantExternal && ext != null) {
            runCatching { ext.mkdirs() }
            if (ext.exists() && ext.canWrite()) return ext
        }
        return internalAudioDir.apply { mkdirs() }
    }

    fun getFreeBytesForLocation(locationKey: String): Long = runCatching {
        val dir = if (locationKey.equals("external", ignoreCase = true) && externalAudioDir != null) {
            externalAudioDir.apply { mkdirs() }
        } else internalAudioDir
        StatFs(dir.absolutePath).availableBytes
    }.getOrDefault(0L)

    fun isExternalAppStorageAvailable(): Boolean = externalAudioDir != null

    fun isWifiConnected(): Boolean = runCatching {
        val cm = appContext.getSystemService(Context.CONNECTIVITY_SERVICE) as? android.net.ConnectivityManager
            ?: return false
        val net = cm.activeNetwork ?: return false
        val caps = cm.getNetworkCapabilities(net) ?: return false
        caps.hasTransport(android.net.NetworkCapabilities.TRANSPORT_WIFI) ||
            caps.hasTransport(android.net.NetworkCapabilities.TRANSPORT_ETHERNET)
    }.getOrDefault(false)

    fun isOnlineNow(): Boolean = runCatching {
        val cm = appContext.getSystemService(Context.CONNECTIVITY_SERVICE) as? android.net.ConnectivityManager
            ?: return false
        val net = cm.activeNetwork ?: return false
        val caps = cm.getNetworkCapabilities(net) ?: return false
        caps.hasCapability(android.net.NetworkCapabilities.NET_CAPABILITY_INTERNET)
    }.getOrDefault(false)

    fun checkNetworkAllowed(): com.example.model.NetworkCheckOutcome =
        com.example.model.AudioQualityResolver.checkNetworkPolicy(
            isOnline = isOnlineNow(),
            isWifi = isWifiConnected(),
            settings = currentSettings
        )

    private fun allStorageDirs(): List<File> =
        listOfNotNull(internalAudioDir, externalAudioDir).distinctBy { it.absolutePath }

    fun getLocalFile(reciterEdition: String, surahNumber: Int): File {
        val key = buildKey(reciterEdition, surahNumber)
        for (dir in allStorageDirs()) {
            for (ext in supportedExtensions) {
                val candidate = File(dir, "$key.$ext")
                if (candidate.exists() && candidate.length() > MIN_VALID_MP3_BYTES) return candidate
            }
        }
        return File(getStorageDir(), "$key.mp3")
    }

    private fun getTargetFileForFormat(reciterEdition: String, surahNumber: Int, formatExt: String): File {
        val safeExt = formatExt.trim().lowercase().takeIf { it in supportedExtensions } ?: "mp3"
        return File(getStorageDir(), "${buildKey(reciterEdition, surahNumber)}.$safeExt")
    }

    private fun getPartFile(key: String): File {
        for (dir in allStorageDirs()) {
            val existing = File(dir, "$key.part")
            if (existing.exists()) return existing
        }
        return File(getStorageDir(), "$key.part")
    }

    fun clearTempFiles(): Long {
        var freed = 0L
        allStorageDirs().forEach { dir ->
            freed += CentralAudioDownloader.clearTempPartFiles(dir)
        }
        refreshFromDisk()
        return freed
    }

    fun getDeviceFreeBytes(): Long = getFreeBytesForLocation(currentSettings.storageLocation)

    fun hasEnoughFreeSpace(requiredBytes: Long = 5L * 1024L * 1024L): Boolean {
        val free = getDeviceFreeBytes()
        // On Robolectric/virtual filesystems StatFs may return 0; only block when genuinely known low
        return free <= 0L || free >= requiredBytes
    }

    fun hasCompleteLocalFile(reciterEdition: String, surahNumber: Int): Boolean {
        val f = getLocalFile(reciterEdition, surahNumber)
        return f.exists() && f.length() > MIN_VALID_MP3_BYTES && validateAudioFile(f)
    }

    private fun validateAudioFile(file: File): Boolean = runCatching {
        if (!file.exists() || file.length() <= MIN_VALID_MP3_BYTES) return false
        val header = ByteArray(16)
        val read = file.inputStream().use { it.read(header) }
        read >= 3 && isValidAudioHeader(header)
    }.getOrDefault(false)

    /**
     * Tests real HTTPS audio availability and audio frame integrity for sample surahs (1, 2, 114)
     * without downloading full files (reads at most 1 KB via HTTP Range GET).
     */
    suspend fun verifyReciterSource(
        editionId: String,
        customSourceUrl: String = "",
        sampleSurahs: List<Int> = listOf(1, 2, 114)
    ): Pair<Boolean, String> = withContext(Dispatchers.IO) {
        val failures = mutableListOf<String>()
        var verifiedCount = 0
        var usedFallback = false
        for (surah in sampleSurahs) {
            val candidates = AudioUrlResolver.resolveSurahUrlCandidates(editionId, surah, customSourceUrl)
            var surahOk = false
            var lastReason = ""
            for ((idx, rawUrl) in candidates.withIndex()) {
                val report = Mp3QuranRadioApi.resolveFinalHttpsUrl(rawUrl, timeoutMs = 8000L)
                if (report.status != RadioHealthStatus.WORKING) {
                    lastReason = if (report.httpCode > 0) "HTTP ${report.httpCode}" else report.message
                    continue
                }
                val safeUrl = report.finalUrl.ifBlank { rawUrl }
                runCatching {
                    val req = Request.Builder()
                        .url(safeUrl)
                        .header("Range", "bytes=0-1023")
                        .build()
                    httpClient.newCall(req).execute().use { resp ->
                        val ct = resp.header("Content-Type").orEmpty()
                        val validStatus = resp.isSuccessful || resp.code == 206
                        val notHtml = !ct.contains("text/html", true) && !ct.contains("application/json", true)
                        if (validStatus && notHtml) {
                            val bytes = resp.body?.byteStream()?.use { stream ->
                                val buf = ByteArray(1024)
                                val n = stream.read(buf)
                                if (n > 0) buf.copyOf(n) else ByteArray(0)
                            } ?: ByteArray(0)
                            if (bytes.size >= 3 && isValidAudioHeader(bytes)) {
                                surahOk = true
                                if (idx > 0) usedFallback = true
                            } else {
                                lastReason = "ترويسة صوت غير صالحة"
                            }
                        } else {
                            lastReason = if (!validStatus) "HTTP ${resp.code}" else ct
                        }
                    }
                }.onFailure { lastReason = it.localizedMessage ?: "error" }
                if (surahOk) break
            }
            if (surahOk) verifiedCount++ else failures.add("$surah ($lastReason)")
        }
        if (failures.isEmpty()) {
            val suffix = if (usedFallback) " — عبر رابط احتياطي" else ""
            true to "تم التحقق من $verifiedCount/${sampleSurahs.size} سور بنجاح (صوت سليم$suffix)"
        } else {
            false to "تعذر التحقق من السور: ${failures.joinToString("، ")}"
        }
    }

    fun refreshFromDisk() {
        val files = scanCompletedFiles()
        val persistedTasks = loadPersistedTasks()
        // Keep any in-memory tasks merged with persisted partial files on disk
        val mergedTasks = linkedMapOf<String, DownloadTaskState>()
        persistedTasks.forEach { (k, v) -> mergedTasks[k] = v }
        _state.value.tasks.forEach { (k, v) ->
            if (v.status != DownloadStatus.COMPLETED && !files.any { it.key == k }) {
                mergedTasks[k] = v
            }
        }
        // Detect orphan .part files even if meta wasn't written yet
        audioDir.listFiles()
            ?.filter { it.isFile && it.extension == "part" && it.length() > 0L }
            ?.forEach { part ->
                val key = part.nameWithoutExtension
                if (!mergedTasks.containsKey(key)) {
                    parseKey(key)?.let { (reciter, surah) ->
                        mergedTasks[key] = DownloadTaskState(
                            key = key,
                            reciterEdition = reciter,
                            surahNumber = surah,
                            downloadedBytes = part.length(),
                            status = DownloadStatus.PAUSED
                        )
                    }
                }
            }
        _state.update {
            it.copy(
                completedKeys = files.map { f -> f.key }.toSet(),
                downloadedFiles = files,
                totalStorageBytes = files.sumOf { f -> f.sizeBytes },
                tasks = mergedTasks
            )
        }
    }

    fun enqueueSurah(
        reciterEdition: String,
        surahNumber: Int,
        sourceUrlTemplate: String = "",
        forceRedownload: Boolean = false,
        qualityKey: String = currentSettings.defaultQualityKey,
        audioFormat: String = "mp3",
        bitrateKbps: Int = 0
    ) {
        enqueueBatch(
            reciterEdition = reciterEdition,
            surahNumbers = listOf(surahNumber),
            sourceUrlTemplate = sourceUrlTemplate,
            forceRedownload = forceRedownload,
            qualityKey = qualityKey,
            audioFormat = audioFormat,
            bitrateKbps = bitrateKbps
        )
    }

    fun enqueueFullMushaf(
        reciterEdition: String,
        sourceUrlTemplate: String = "",
        qualityKey: String = currentSettings.defaultQualityKey,
        audioFormat: String = "mp3",
        bitrateKbps: Int = 0
    ) {
        enqueueBatch(
            reciterEdition = reciterEdition,
            surahNumbers = (1..114).toList(),
            sourceUrlTemplate = sourceUrlTemplate,
            forceRedownload = false,
            qualityKey = qualityKey,
            audioFormat = audioFormat,
            bitrateKbps = bitrateKbps
        )
    }

    fun enqueueBatch(
        reciterEdition: String,
        surahNumbers: List<Int>,
        sourceUrlTemplate: String = "",
        forceRedownload: Boolean = false,
        qualityKey: String = currentSettings.defaultQualityKey,
        audioFormat: String = "mp3",
        bitrateKbps: Int = 0
    ) {
        if (surahNumbers.isEmpty()) return
        val policy = com.example.model.AudioQualityPolicyStore.policy.value
        val requestedQuality = com.example.model.AudioQuality.fromKeyOrDefault(qualityKey, currentSettings.defaultQuality)
        val safeQuality = policy.effectiveDefault(requestedQuality).key
        val safeFormat = com.example.model.AudioFormat.fromExtOrUrl(audioFormat, sourceUrlTemplate).ext
        if (AudioUrlResolver.isLiveStreamUrl(sourceUrlTemplate)) {
            val msg = "لا يمكن تنزيل رابط البث المباشر كملف صوتي"
            AudioDiagnosticLog.record("DL_BLOCKED_LIVE", sourceUrlTemplate, msg)
            onDownloadFailed?.invoke(surahNumbers.first(), msg)
            return
        }
        // Respect Wi-Fi-only / mobile data setting when network info is available
        if (isOnlineNow()) {
            when (checkNetworkAllowed()) {
                com.example.model.NetworkCheckOutcome.WIFI_REQUIRED -> {
                    val msg = "التنزيل متاح عبر الواي فاي فقط حسب إعداداتك"
                    onDownloadFailed?.invoke(surahNumbers.first(), msg)
                    return
                }
                com.example.model.NetworkCheckOutcome.MOBILE_DATA_DISABLED -> {
                    val msg = "التنزيل عبر بيانات الهاتف موقوف في الإعدادات"
                    onDownloadFailed?.invoke(surahNumbers.first(), msg)
                    return
                }
                else -> Unit
            }
        }
        if (!hasEnoughFreeSpace(if (surahNumbers.size > 20) 50L * 1024L * 1024L else 5L * 1024L * 1024L)) {
            val msg = "مساحة التخزين غير كافية على الجهاز — حرّر مساحة ثم أعد المحاولة"
            AudioDiagnosticLog.record("DL_NO_SPACE", reciterEdition, msg)
            onDownloadFailed?.invoke(surahNumbers.first(), msg)
            return
        }
        if (forceRedownload) {
            surahNumbers.forEach { deleteFile(reciterEdition, it, removeTask = true) }
        }
        _state.update { cur ->
            val updated = cur.tasks.toMutableMap()
            val activeFingerprints = mutableSetOf<String>()
            // Prevent duplicates of the exact same file & quality
            cur.downloadedFiles.forEach { df ->
                if (df.qualityKey == safeQuality) {
                    val fpKey = "${df.reciterEdition}:${df.surahNumber}:$safeQuality"
                    activeFingerprints.add(fpKey)
                }
            }
            cur.tasks.values.forEach { t ->
                if ((t.status == DownloadStatus.QUEUED || t.status == DownloadStatus.DOWNLOADING) && t.qualityKey == safeQuality) {
                    activeFingerprints.add("${t.reciterEdition}:${t.surahNumber}:$safeQuality")
                }
            }
            surahNumbers.distinct().sorted().forEach { s ->
                val key = buildKey(reciterEdition, s)
                val prev = updated[key]
                val existingDone = cur.downloadedFiles.firstOrNull { it.key == key }
                val sameQualityDone = existingDone != null && existingDone.qualityKey == safeQuality
                val sameQualityActive = (prev?.status == DownloadStatus.DOWNLOADING || prev?.status == DownloadStatus.QUEUED) && prev.qualityKey == safeQuality
                if (!forceRedownload && (sameQualityDone || sameQualityActive)) {
                    return@forEach
                }
                val qFp = "$reciterEdition:$s:$safeQuality"
                if (!forceRedownload && qFp in activeFingerprints) {
                    AudioDiagnosticLog.record("DL_DEDUPE_SKIP", sourceUrlTemplate, "Duplicate skipped for $qFp")
                    return@forEach
                }
                activeFingerprints.add(qFp)
                val existingPart = getPartFile(key)
                val sameQualityPart = !forceRedownload && existingPart.exists() && (prev == null || prev.qualityKey == safeQuality)
                updated[key] = DownloadTaskState(
                    key = key,
                    reciterEdition = reciterEdition,
                    surahNumber = s,
                    sourceUrlTemplate = sourceUrlTemplate.ifBlank { prev?.sourceUrlTemplate.orEmpty() },
                    resolvedUrl = if (sameQualityPart) prev?.resolvedUrl.orEmpty() else "",
                    downloadedBytes = if (sameQualityPart) existingPart.length() else 0L,
                    totalBytes = if (sameQualityPart) prev?.totalBytes ?: 0L else 0L,
                    status = DownloadStatus.QUEUED,
                    errorMessage = null,
                    qualityKey = safeQuality,
                    audioFormat = safeFormat,
                    bitrateKbps = bitrateKbps
                )
            }
            cur.copy(tasks = updated)
        }
        persistTasks()
        startWorkerIfNeeded()
    }

    fun pauseDownload(key: String) {
        val isActive = _state.value.activeKey == key
        _state.update { cur ->
            val updated = cur.tasks.toMutableMap()
            updated[key]?.let { t ->
                if (t.status == DownloadStatus.QUEUED || t.status == DownloadStatus.DOWNLOADING) {
                    updated[key] = t.copy(status = DownloadStatus.PAUSED)
                }
            }
            cur.copy(tasks = updated)
        }
        if (isActive) {
            workerJob?.cancel()
            workerJob = null
            _state.update { it.copy(activeKey = null, isQueueRunning = false) }
            startWorkerIfNeeded()
        }
        persistTasks()
    }

    fun pauseAll() {
        workerJob?.cancel()
        workerJob = null
        _state.update { cur ->
            val updated = cur.tasks.mapValues { (_, t) ->
                if (t.status == DownloadStatus.QUEUED || t.status == DownloadStatus.DOWNLOADING) {
                    t.copy(status = DownloadStatus.PAUSED)
                } else t
            }
            cur.copy(tasks = updated, activeKey = null, isQueueRunning = false)
        }
        persistTasks()
    }

    fun resumeDownload(key: String) {
        val task = _state.value.tasks[key] ?: return
        _state.update { cur ->
            val updated = cur.tasks.toMutableMap()
            updated[key] = task.copy(status = DownloadStatus.QUEUED, errorMessage = null)
            cur.copy(tasks = updated)
        }
        persistTasks()
        startWorkerIfNeeded()
    }

    fun resumeAllPaused() {
        _state.update { cur ->
            val updated = cur.tasks.mapValues { (_, t) ->
                if (t.status == DownloadStatus.PAUSED || t.status == DownloadStatus.FAILED) {
                    t.copy(status = DownloadStatus.QUEUED, errorMessage = null)
                } else t
            }
            cur.copy(tasks = updated)
        }
        persistTasks()
        startWorkerIfNeeded()
    }

    fun cancelDownload(key: String) {
        val isActive = _state.value.activeKey == key
        if (isActive) {
            workerJob?.cancel()
            workerJob = null
        }
        val part = getPartFile(key)
        if (part.exists() && isInsideAudioDir(part)) part.delete()
        _state.update { cur ->
            val updated = cur.tasks.toMutableMap()
            updated.remove(key)
            cur.copy(
                tasks = updated,
                activeKey = if (isActive) null else cur.activeKey,
                isQueueRunning = if (isActive) false else cur.isQueueRunning
            )
        }
        persistTasks()
        if (isActive) startWorkerIfNeeded()
    }

    fun deleteFileByKey(key: String) {
        val parsed = parseKey(key) ?: return
        deleteFile(parsed.first, parsed.second, removeTask = true)
    }

    fun deleteFile(reciterEdition: String, surahNumber: Int, removeTask: Boolean = true) {
        val key = buildKey(reciterEdition, surahNumber)
        allStorageDirs().forEach { dir ->
            supportedExtensions.forEach { ext ->
                val f = File(dir, "$key.$ext")
                if (f.exists() && isInsideAudioDir(f)) f.delete()
            }
            val part = File(dir, "$key.part")
            if (part.exists() && isInsideAudioDir(part)) part.delete()
        }
        fileQualityMeta.remove(key)
        persistQualityMeta()
        val files = scanCompletedFiles()
        _state.update { cur ->
            val updatedTasks = cur.tasks.toMutableMap()
            if (removeTask) updatedTasks.remove(key)
            cur.copy(
                completedKeys = files.map { f -> f.key }.toSet(),
                downloadedFiles = files,
                totalStorageBytes = files.sumOf { f -> f.sizeBytes },
                tasks = updatedTasks
            )
        }
        persistTasks()
    }

    fun deleteAllForReciter(reciterEdition: String) {
        val toDelete = _state.value.downloadedFiles.filter { it.reciterEdition == reciterEdition }.map { it.key }
        val tasksToCancel = _state.value.tasks.values.filter { it.reciterEdition == reciterEdition }.map { it.key }
        tasksToCancel.forEach { cancelDownload(it) }
        toDelete.forEach { deleteFileByKey(it) }
    }

    private fun startWorkerIfNeeded() {
        if (workerJob?.isActive == true) return
        val hasQueued = _state.value.tasks.values.any { it.status == DownloadStatus.QUEUED }
        if (!hasQueued) return

        workerJob = scope.launch(Dispatchers.IO) {
            _state.update { it.copy(isQueueRunning = true) }
            try {
                while (true) {
                    val nextTask = _state.value.tasks.values
                        .filter { it.status == DownloadStatus.QUEUED }
                        .sortedWith(compareBy({ it.reciterEdition }, { it.surahNumber }))
                        .firstOrNull()
                        ?: break
                    downloadSingleResumable(nextTask)
                }
            } finally {
                _state.update { it.copy(activeKey = null, isQueueRunning = false) }
                persistTasks()
            }
        }
    }

    private suspend fun downloadSingleResumable(task: DownloadTaskState) = withContext(Dispatchers.IO) {
        val key = task.key
        val targetDir = getStorageDir()
        val partFile = File(targetDir, "$key.part")
        val targetFile = getTargetFileForFormat(task.reciterEdition, task.surahNumber, task.audioFormat)

        val freshCandidates = AudioUrlResolver.resolveSurahUrlCandidates(
            task.reciterEdition,
            task.surahNumber,
            task.sourceUrlTemplate
        ).filterNot { CentralAudioDownloader.isKnownBrokenLegacyUrl(it) }

        val hasReusablePart = partFile.exists() && partFile.length() > 0L
        val savedValid = task.resolvedUrl.startsWith("https://", ignoreCase = true) &&
            !CentralAudioDownloader.isKnownBrokenLegacyUrl(task.resolvedUrl)

        val candidates = buildList {
            if (hasReusablePart && savedValid) add(task.resolvedUrl)
            // Keep quality strict: if user chose a specific template URL, try it first without silently degrading
            if (task.sourceUrlTemplate.startsWith("https://", ignoreCase = true)) {
                val resolvedFromTpl = com.example.model.AudioQualityResolver.applySurahTemplate(task.sourceUrlTemplate, task.surahNumber)
                if (!contains(resolvedFromTpl)) add(resolvedFromTpl)
            } else {
                freshCandidates.forEach { if (!contains(it)) add(it) }
            }
            if (savedValid && !contains(task.resolvedUrl)) add(task.resolvedUrl)
        }

        val initialBytes = if (hasReusablePart) partFile.length() else 0L
        _state.update { cur ->
            val updated = cur.tasks.toMutableMap()
            updated[key] = task.copy(
                status = DownloadStatus.DOWNLOADING,
                resolvedUrl = candidates.firstOrNull().orEmpty(),
                downloadedBytes = initialBytes,
                errorMessage = null,
                speedBytesPerSec = 0L
            )
            cur.copy(tasks = updated, activeKey = key)
        }

        try {
            val outcome = CentralAudioDownloader.download(
                CentralDownloadRequest(
                    id = DownloadManagerRegistry.canonicalQuranId(task.reciterEdition, task.surahNumber),
                    displayName = "${task.reciterEdition} #${task.surahNumber} (${task.qualityKey})",
                    candidateUrls = candidates,
                    partFile = partFile,
                    targetFile = targetFile,
                    allowedDir = targetDir,
                    savedResolvedUrl = if (savedValid) task.resolvedUrl else "",
                    savedTotalBytes = task.totalBytes,
                    minValidBytes = MIN_VALID_MP3_BYTES,
                    maxTransientRetries = currentSettings.autoRetryCount,
                    categoryKey = DownloadCategory.SURAHS.key,
                    shouldPause = {
                        val s = _state.value.tasks[key]?.status
                        s == DownloadStatus.PAUSED || s == null
                    },
                    onProgress = { resolvedUrl, downloaded, total ->
                        _state.update { cur ->
                            val updated = cur.tasks.toMutableMap()
                            updated[key]?.let { t ->
                                updated[key] = t.copy(
                                    resolvedUrl = resolvedUrl,
                                    downloadedBytes = downloaded,
                                    totalBytes = total
                                )
                            }
                            cur.copy(tasks = updated)
                        }
                    },
                    onSpeedProgress = { resolvedUrl, downloaded, total, speedBps ->
                        _state.update { cur ->
                            val updated = cur.tasks.toMutableMap()
                            updated[key]?.let { t ->
                                updated[key] = t.copy(
                                    resolvedUrl = resolvedUrl,
                                    downloadedBytes = downloaded,
                                    totalBytes = total,
                                    speedBytesPerSec = speedBps
                                )
                            }
                            cur.copy(tasks = updated)
                        }
                    }
                )
            )
            when (outcome) {
                is CentralDownloadOutcome.Success -> {
                    val detectedFmt = outcome.format.ifBlank { task.audioFormat }
                    val finalBitrate = task.bitrateKbps.takeIf { it > 0 }
                        ?: com.example.model.AudioQuality.fromKeyOrDefault(task.qualityKey).defaultBitrateKbps
                    fileQualityMeta[key] = Triple(task.qualityKey, detectedFmt, finalBitrate)
                    persistQualityMeta()
                    com.example.model.DownloadStatsStore.recordCompleted(
                        qualityKey = task.qualityKey,
                        sourceKey = "reciter:${task.reciterEdition}",
                        sizeBytes = outcome.sizeBytes
                    )
                    markCompleted(key)
                }
                is CentralDownloadOutcome.Failed -> {
                    val bytesSaved = if (partFile.exists()) partFile.length() else 0L
                    _state.update { cur ->
                        val updated = cur.tasks.toMutableMap()
                        updated[key]?.let { t ->
                            updated[key] = t.copy(
                                status = DownloadStatus.FAILED,
                                downloadedBytes = bytesSaved,
                                errorMessage = outcome.messageAr,
                                speedBytesPerSec = 0L
                            )
                        }
                        cur.copy(tasks = updated)
                    }
                    persistTasks()
                    onDownloadFailed?.invoke(task.surahNumber, outcome.messageAr)
                }
            }
        } catch (e: CancellationException) {
            val bytesSaved = if (partFile.exists()) partFile.length() else initialBytes
            _state.update { cur ->
                val updated = cur.tasks.toMutableMap()
                updated[key]?.let { t ->
                    updated[key] = t.copy(status = DownloadStatus.PAUSED, downloadedBytes = bytesSaved, speedBytesPerSec = 0L)
                }
                cur.copy(tasks = updated)
            }
            persistTasks()
            throw e
        }
    }

    private fun emitProgress(key: String, downloaded: Long, total: Long) {
        _state.update { cur ->
            val updated = cur.tasks.toMutableMap()
            updated[key]?.let { t ->
                updated[key] = t.copy(downloadedBytes = downloaded, totalBytes = total)
            }
            cur.copy(tasks = updated)
        }
    }

    private fun markCompleted(key: String) {
        val files = scanCompletedFiles()
        _state.update { cur ->
            val updated = cur.tasks.toMutableMap()
            updated.remove(key)
            cur.copy(
                completedKeys = files.map { f -> f.key }.toSet(),
                downloadedFiles = files,
                totalStorageBytes = files.sumOf { f -> f.sizeBytes },
                tasks = updated
            )
        }
        persistTasks()
    }

    private fun scanCompletedFiles(): List<DownloadedAudioInfo> {
        val seen = linkedMapOf<String, DownloadedAudioInfo>()
        allStorageDirs().forEach { dir ->
            dir.listFiles()
                ?.filter { it.isFile && it.extension.lowercase() in supportedExtensions && it.length() > MIN_VALID_MP3_BYTES }
                ?.forEach { file ->
                    val key = file.nameWithoutExtension
                    if (!seen.containsKey(key)) {
                        val parsed = parseKey(key) ?: return@forEach
                        val qMeta = fileQualityMeta[key]
                        seen[key] = DownloadedAudioInfo(
                            key = key,
                            reciterEdition = parsed.first,
                            surahNumber = parsed.second,
                            sizeBytes = file.length(),
                            qualityKey = qMeta?.first ?: "medium",
                            audioFormat = qMeta?.second ?: file.extension.lowercase(),
                            bitrateKbps = qMeta?.third ?: 0
                        )
                    }
                }
        }
        return seen.values.sortedWith(compareBy({ it.reciterEdition }, { it.surahNumber }))
    }

    private fun isInsideAudioDir(file: File): Boolean =
        allStorageDirs().any { dir ->
            runCatching { file.canonicalPath.startsWith(dir.canonicalPath) }.getOrDefault(false)
        }

    private fun persistQualityMeta() {
        runCatching {
            val obj = JSONObject()
            fileQualityMeta.forEach { (key, meta) ->
                obj.put(
                    key,
                    JSONObject().apply {
                        put("q", meta.first)
                        put("fmt", meta.second)
                        put("br", meta.third)
                    }
                )
            }
            qualityMetaFile.writeText(obj.toString())
        }
    }

    private fun loadQualityMeta() {
        runCatching {
            if (!qualityMetaFile.exists()) return
            val obj = JSONObject(qualityMetaFile.readText())
            val keys = obj.keys()
            while (keys.hasNext()) {
                val key = keys.next()
                val o = obj.optJSONObject(key) ?: continue
                fileQualityMeta[key] = Triple(
                    o.optString("q", "medium"),
                    o.optString("fmt", "mp3"),
                    o.optInt("br", 0)
                )
            }
        }
    }

    private fun persistTasks() {
        runCatching {
            val arr = JSONArray()
            _state.value.tasks.values.forEach { t ->
                val savedStatus = if (t.status == DownloadStatus.DOWNLOADING) DownloadStatus.PAUSED else t.status
                arr.put(
                    JSONObject().apply {
                        put("key", t.key)
                        put("reciterEdition", t.reciterEdition)
                        put("surahNumber", t.surahNumber)
                        put("sourceUrlTemplate", t.sourceUrlTemplate)
                        put("resolvedUrl", t.resolvedUrl)
                        put("downloadedBytes", t.downloadedBytes)
                        put("totalBytes", t.totalBytes)
                        put("status", savedStatus.name)
                        put("errorMessage", t.errorMessage ?: "")
                        put("qualityKey", t.qualityKey)
                        put("audioFormat", t.audioFormat)
                        put("bitrateKbps", t.bitrateKbps)
                    }
                )
            }
            metaFile.writeText(arr.toString())
        }
    }

    private fun loadPersistedTasks(): Map<String, DownloadTaskState> = runCatching {
        if (!metaFile.exists()) return emptyMap()
        val arr = JSONArray(metaFile.readText())
        val map = linkedMapOf<String, DownloadTaskState>()
        for (i in 0 until arr.length()) {
            val o = arr.getJSONObject(i)
            val key = o.getString("key")
            val statusStr = o.optString("status", DownloadStatus.PAUSED.name)
            val status = runCatching { DownloadStatus.valueOf(statusStr) }.getOrDefault(DownloadStatus.PAUSED)
            val partLen = getPartFile(key).takeIf { it.exists() }?.length() ?: o.optLong("downloadedBytes", 0L)
            map[key] = DownloadTaskState(
                key = key,
                reciterEdition = o.getString("reciterEdition"),
                surahNumber = o.getInt("surahNumber"),
                sourceUrlTemplate = o.optString("sourceUrlTemplate", ""),
                resolvedUrl = o.optString("resolvedUrl", ""),
                downloadedBytes = partLen,
                totalBytes = o.optLong("totalBytes", 0L),
                status = if (status == DownloadStatus.DOWNLOADING) DownloadStatus.PAUSED else status,
                errorMessage = o.optString("errorMessage").takeIf { it.isNotBlank() },
                qualityKey = o.optString("qualityKey", "medium"),
                audioFormat = o.optString("audioFormat", "mp3"),
                bitrateKbps = o.optInt("bitrateKbps", 0)
            )
        }
        map
    }.getOrDefault(emptyMap())
}
