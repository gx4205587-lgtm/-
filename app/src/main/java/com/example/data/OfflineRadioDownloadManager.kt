package com.example.data

import android.content.Context
import android.os.StatFs
import com.example.model.AudioUrlResolver
import com.example.model.OfflineRadioTrack
import com.example.model.RadioDownloadStatus
import com.example.model.RadioEpisodeDoc
import com.example.model.RadioStationDoc
import com.example.model.RadioStorageSummary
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
import com.example.model.OfflineRadioPresets
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.security.MessageDigest
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit

data class RadioDownloadManagerState(
    val activeEpisodeId: String? = null,
    val isQueueRunning: Boolean = false,
    val integrityReport: String? = null,
    val speedByEpisodeId: Map<String, Long> = emptyMap()
)

/**
 * Resumable HTTP Range download & integrity verification manager for Offline Islamic Radio.
 * - Stores files privately inside `filesDir/offline_radio` (zero broad storage permissions).
 * - Never auto-deletes downloaded files without explicit user confirmation.
 * - Supports pause, resume across restarts, cancel, single episode, selected batch, and full station download.
 */
class OfflineRadioDownloadManager(
    context: Context,
    private val radioDao: OfflineRadioDao,
    private val scope: CoroutineScope
) {
    companion object {
        const val MIN_VALID_AUDIO_BYTES = 10_000L

        fun sanitizeFileName(episodeId: String): String =
            episodeId.replace(Regex("[^a-zA-Z0-9_\\-]"), "_").ifBlank { "ep" }

        /** Verifies opening bytes match ID3v2 tag, MPEG audio frame sync, ADTS AAC, or OGG/MP4 container header. */
        fun isValidAudioHeader(header: ByteArray): Boolean =
            QuranAudioDownloadManager.isValidAudioHeader(header)

        fun computeSha256Prefix(file: File, length: Int = 16): String = runCatching {
            val md = MessageDigest.getInstance("SHA-256")
            file.inputStream().use { input ->
                val buf = ByteArray(16 * 1024)
                while (true) {
                    val read = input.read(buf)
                    if (read == -1) break
                    md.update(buf, 0, read)
                }
            }
            md.digest().joinToString("") { "%02x".format(it) }.take(length)
        }.getOrDefault("")
    }

    private val radioDir = File(context.filesDir, "offline_radio").apply { mkdirs() }
    private val httpClient = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(45, TimeUnit.SECONDS)
        .followRedirects(true)
        .followSslRedirects(true)
        .addInterceptor { chain ->
            val req = chain.request().newBuilder()
                .header("User-Agent", "Mozilla/5.0 (Linux; Android 13) NoorAlQuran/1.0")
                .header("Accept", "audio/mpeg, audio/*, */*")
                .build()
            chain.proceed(req)
        }
        .build()

    private val _state = MutableStateFlow(RadioDownloadManagerState())
    val state: StateFlow<RadioDownloadManagerState> = _state.asStateFlow()

    var onDownloadMessage: ((String) -> Unit)? = null

    private val episodeReciterHints = ConcurrentHashMap<String, String>()
    private var workerJob: Job? = null

    init {
        DownloadErrorLogStore.init(context)
        scope.launch(Dispatchers.IO) {
            normalizeInterruptedDownloadsOnStartup()
        }
    }

    private val appContext: Context = context.applicationContext
    @Volatile
    private var currentSettings: com.example.model.DownloadSettingsState = com.example.model.DownloadSettingsState()

    fun updateDownloadSettings(settings: com.example.model.DownloadSettingsState) {
        currentSettings = settings.normalized()
    }

    fun getTargetFile(episodeId: String, formatExt: String = "mp3"): File {
        val safeExt = formatExt.trim().lowercase().takeIf { it in setOf("mp3", "m4a", "aac", "opus") } ?: "mp3"
        return File(radioDir, "${sanitizeFileName(episodeId)}.$safeExt")
    }

    fun getPartFile(episodeId: String): File =
        File(radioDir, "${sanitizeFileName(episodeId)}.part")

    fun clearTempFiles(): Long = CentralAudioDownloader.clearTempPartFiles(radioDir)

    fun getDeviceFreeBytes(): Long = runCatching {
        StatFs(radioDir.absolutePath).availableBytes
    }.getOrDefault(0L)

    fun isInsideRadioDir(file: File): Boolean =
        runCatching { file.canonicalPath.startsWith(radioDir.canonicalPath) }.getOrDefault(false)

    private suspend fun normalizeInterruptedDownloadsOnStartup() {
        val all = radioDao.getAllDownloads()
        for (entity in all) {
            val status = entity.downloadStatus
            if (status == RadioDownloadStatus.DOWNLOADING || status == RadioDownloadStatus.QUEUED) {
                val partLen = getPartFile(entity.episodeId).takeIf { it.exists() }?.length() ?: entity.downloadedBytes
                radioDao.upsertDownload(
                    entity.copy(
                        status = RadioDownloadStatus.PAUSED.name,
                        downloadedBytes = partLen,
                        updatedAtMs = System.currentTimeMillis()
                    )
                )
            } else if (status == RadioDownloadStatus.COMPLETED) {
                val f = File(entity.localFilePath)
                if (!f.exists() || f.length() <= MIN_VALID_AUDIO_BYTES) {
                    radioDao.upsertDownload(
                        entity.copy(
                            integrityVerified = false,
                            status = RadioDownloadStatus.FAILED.name,
                            errorMessage = "File missing on disk",
                            updatedAtMs = System.currentTimeMillis()
                        )
                    )
                }
            }
        }
    }

    fun computeStorageSummary(downloads: List<RadioEpisodeDownloadEntity>): RadioStorageSummary {
        val completed = downloads.filter {
            it.downloadStatus == RadioDownloadStatus.COMPLETED &&
                File(it.localFilePath).exists() &&
                File(it.localFilePath).length() > MIN_VALID_AUDIO_BYTES
        }
        val partial = downloads.filter {
            it.downloadStatus == RadioDownloadStatus.PAUSED || it.downloadStatus == RadioDownloadStatus.FAILED
        }
        val totalBytes = completed.sumOf { File(it.localFilePath).length() }
        val readyStations = completed.map { it.stationId }.toSet().size
        return RadioStorageSummary(
            downloadedFilesCount = completed.size,
            totalDownloadedBytes = totalBytes,
            partialFilesCount = partial.size,
            offlineReadyStationsCount = readyStations,
            deviceFreeBytes = getDeviceFreeBytes()
        )
    }

    fun buildOfflinePlaylist(
        station: RadioStationDoc,
        downloads: List<RadioEpisodeDownloadEntity>
    ): List<OfflineRadioTrack> =
        downloads
            .filter {
                it.stationId == station.id &&
                    it.downloadStatus == RadioDownloadStatus.COMPLETED &&
                    File(it.localFilePath).exists() &&
                    File(it.localFilePath).length() > MIN_VALID_AUDIO_BYTES
            }
            .sortedWith(compareBy<RadioEpisodeDownloadEntity> { it.sortOrder }.thenBy { it.titleAr })
            .map { dl ->
                OfflineRadioTrack(
                    episodeId = dl.episodeId,
                    stationId = station.id,
                    stationNameAr = station.nameAr,
                    stationNameEn = station.nameEn,
                    titleAr = dl.titleAr,
                    titleEn = dl.titleEn,
                    reciterNameAr = dl.reciterNameAr,
                    reciterNameEn = dl.reciterNameEn,
                    surahNumber = dl.surahNumber,
                    ayahInfo = dl.ayahInfo,
                    localFilePath = dl.localFilePath,
                    sortOrder = dl.sortOrder
                )
            }

    fun enqueueEpisodes(
        episodes: List<RadioEpisodeDoc>,
        preferredQuality: com.example.model.AudioQuality? = null,
        forceRedownload: Boolean = false
    ) {
        val eligible = episodes.filter { it.isDownloadEligible && !AudioUrlResolver.isLiveStreamUrl(it.audioUrl) }
        if (eligible.isEmpty()) {
            val hasLive = episodes.any { AudioUrlResolver.isLiveStreamUrl(it.audioUrl) }
            onDownloadMessage?.invoke(
                if (hasLive) "البث المباشر لا يمكن تنزيله كملف صوتي — اختر الحلقات المسجلة القابلة للتنزيل فقط"
                else "لا توجد ملفات مصرح بتنزيلها في هذا الاختيار"
            )
            return
        }
        val targetQuality = preferredQuality ?: currentSettings.defaultQuality
        val freeBytes = getDeviceFreeBytes()
        val estRequired = eligible.sumOf { it.estimatedSizeBytes.coerceAtLeast(1024L * 1024L) }
        if (freeBytes > 0L && freeBytes < estRequired.coerceAtMost(50L * 1024L * 1024L)) {
            onDownloadMessage?.invoke("مساحة التخزين غير كافية على الجهاز (${AudioUrlResolver.formatBytes(freeBytes)} متاحة)")
            return
        }
        scope.launch(Dispatchers.IO) {
            val allExisting = radioDao.getAllDownloads()
            val seenQualityPairs = allExisting
                .filter {
                    it.downloadStatus == RadioDownloadStatus.COMPLETED ||
                        it.downloadStatus == RadioDownloadStatus.QUEUED ||
                        it.downloadStatus == RadioDownloadStatus.DOWNLOADING
                }
                .map { "${it.episodeId}:${it.qualityKey}" }
                .toMutableSet()
            var skippedDuplicates = 0
            for (ep in eligible) {
                if (ep.reciterEdition.isNotBlank()) {
                    episodeReciterHints[ep.id] = ep.reciterEdition
                }
                val policy = com.example.model.AudioQualityPolicyStore.policy.value
                val rawVariants = com.example.model.AudioQualityResolver.getAvailableVariantsForEpisode(ep)
                val variants = policy.enforceOn(rawVariants).ifEmpty { rawVariants }
                val targetAllowed = policy.effectiveDefault(targetQuality)
                val chosen = com.example.model.AudioQualityResolver.pickPreferredVariant(variants, targetAllowed)
                val safeUrl = AudioUrlResolver.normalizeHttpsStreamUrl(chosen?.url ?: ep.audioUrl) ?: continue
                val chosenQualityKey = chosen?.quality?.key ?: targetQuality.key
                val chosenFormat = chosen?.format?.ext ?: com.example.model.AudioFormat.fromExtOrUrl(ep.audioFormat, safeUrl).ext
                val chosenBitrate = chosen?.bitrateKbps ?: targetQuality.defaultBitrateKbps
                val chosenEstSize = chosen?.estimatedSizeBytes?.takeIf { it > 0L } ?: ep.estimatedSizeBytes

                val existing = radioDao.getDownload(ep.id)
                val targetFile = getTargetFile(ep.id, chosenFormat)
                val qPair = "${ep.id}:$chosenQualityKey"
                if (!forceRedownload && qPair in seenQualityPairs &&
                    (existing?.downloadStatus == RadioDownloadStatus.QUEUED ||
                        existing?.downloadStatus == RadioDownloadStatus.DOWNLOADING ||
                        (existing?.downloadStatus == RadioDownloadStatus.COMPLETED && File(existing.localFilePath).exists()))
                ) {
                    skippedDuplicates++
                    continue
                }
                if (forceRedownload || (existing != null && existing.qualityKey != chosenQualityKey)) {
                    // Switching quality: remove old local file & part cleanly before re-downloading
                    existing?.localFilePath?.takeIf { it.isNotBlank() }?.let { oldPath ->
                        val oldFile = File(oldPath)
                        if (oldFile.exists() && isInsideRadioDir(oldFile)) oldFile.delete()
                    }
                    val oldPart = getPartFile(ep.id)
                    if (oldPart.exists() && isInsideRadioDir(oldPart)) oldPart.delete()
                }
                seenQualityPairs.add(qPair)
                val partLen = getPartFile(ep.id).takeIf { it.exists() }?.length() ?: 0L
                radioDao.upsertDownload(
                    RadioEpisodeDownloadEntity(
                        episodeId = ep.id,
                        stationId = ep.stationId,
                        titleAr = ep.titleAr,
                        titleEn = ep.titleEn,
                        reciterNameAr = ep.reciterNameAr,
                        reciterNameEn = ep.reciterNameEn,
                        surahNumber = ep.surahNumber.toInt(),
                        ayahInfo = ep.ayahInfo,
                        audioUrl = safeUrl,
                        localFilePath = targetFile.absolutePath,
                        downloadedBytes = partLen,
                        totalBytes = if (existing?.qualityKey == chosenQualityKey && existing.totalBytes > 0L) existing.totalBytes else chosenEstSize,
                        sha256Prefix = "",
                        integrityVerified = false,
                        status = RadioDownloadStatus.QUEUED.name,
                        errorMessage = "",
                        sortOrder = ep.sortOrder,
                        updatedAtMs = System.currentTimeMillis(),
                        qualityKey = chosenQualityKey,
                        audioFormat = chosenFormat,
                        bitrateKbps = chosenBitrate
                    )
                )
            }
            if (skippedDuplicates > 0 && skippedDuplicates == eligible.size) {
                onDownloadMessage?.invoke("الملف موجود مسبقاً بنفس الجودة أو قيد التنزيل — تم منع التكرار")
            }
            startWorkerIfNeeded()
        }
    }

    fun pauseDownload(episodeId: String) {
        scope.launch(Dispatchers.IO) {
            val isActive = _state.value.activeEpisodeId == episodeId
            val existing = radioDao.getDownload(episodeId) ?: return@launch
            if (existing.downloadStatus == RadioDownloadStatus.QUEUED ||
                existing.downloadStatus == RadioDownloadStatus.DOWNLOADING
            ) {
                val partLen = getPartFile(episodeId).takeIf { it.exists() }?.length() ?: existing.downloadedBytes
                radioDao.upsertDownload(
                    existing.copy(
                        status = RadioDownloadStatus.PAUSED.name,
                        downloadedBytes = partLen,
                        updatedAtMs = System.currentTimeMillis()
                    )
                )
            }
            if (isActive) {
                workerJob?.cancel()
                workerJob = null
                _state.update { it.copy(activeEpisodeId = null, isQueueRunning = false) }
                startWorkerIfNeeded()
            }
        }
    }

    fun pauseAll() {
        workerJob?.cancel()
        workerJob = null
        scope.launch(Dispatchers.IO) {
            val all = radioDao.getAllDownloads()
            for (e in all) {
                if (e.downloadStatus == RadioDownloadStatus.QUEUED ||
                    e.downloadStatus == RadioDownloadStatus.DOWNLOADING
                ) {
                    val partLen = getPartFile(e.episodeId).takeIf { it.exists() }?.length() ?: e.downloadedBytes
                    radioDao.upsertDownload(
                        e.copy(
                            status = RadioDownloadStatus.PAUSED.name,
                            downloadedBytes = partLen,
                            updatedAtMs = System.currentTimeMillis()
                        )
                    )
                }
            }
            _state.update { it.copy(activeEpisodeId = null, isQueueRunning = false) }
        }
    }

    fun resumeDownload(episodeId: String) {
        scope.launch(Dispatchers.IO) {
            val existing = radioDao.getDownload(episodeId) ?: return@launch
            radioDao.upsertDownload(
                existing.copy(
                    status = RadioDownloadStatus.QUEUED.name,
                    errorMessage = "",
                    updatedAtMs = System.currentTimeMillis()
                )
            )
            startWorkerIfNeeded()
        }
    }

    fun resumeAllPaused() {
        scope.launch(Dispatchers.IO) {
            val all = radioDao.getAllDownloads()
            for (e in all) {
                if (e.downloadStatus == RadioDownloadStatus.PAUSED ||
                    e.downloadStatus == RadioDownloadStatus.FAILED
                ) {
                    radioDao.upsertDownload(
                        e.copy(
                            status = RadioDownloadStatus.QUEUED.name,
                            errorMessage = "",
                            updatedAtMs = System.currentTimeMillis()
                        )
                    )
                }
            }
            startWorkerIfNeeded()
        }
    }

    fun cancelDownload(episodeId: String) {
        scope.launch(Dispatchers.IO) {
            val isActive = _state.value.activeEpisodeId == episodeId
            if (isActive) {
                workerJob?.cancel()
                workerJob = null
                _state.update { it.copy(activeEpisodeId = null, isQueueRunning = false) }
            }
            val part = getPartFile(episodeId)
            if (part.exists() && isInsideRadioDir(part)) part.delete()
            radioDao.deleteDownload(episodeId)
            if (isActive) startWorkerIfNeeded()
        }
    }

    /** Deletes a completed local radio episode file ONLY upon explicit user action. */
    fun deleteEpisode(episodeId: String) {
        scope.launch(Dispatchers.IO) {
            val target = getTargetFile(episodeId)
            val part = getPartFile(episodeId)
            if (target.exists() && isInsideRadioDir(target)) target.delete()
            if (part.exists() && isInsideRadioDir(part)) part.delete()
            radioDao.deleteDownload(episodeId)
        }
    }

    /** Atomically removes an existing local copy and re-queues the episode for a fresh download. */
    fun redownloadEpisode(episodeId: String) {
        scope.launch(Dispatchers.IO) {
            val existing = radioDao.getDownload(episodeId) ?: return@launch
            val target = getTargetFile(episodeId)
            val part = getPartFile(episodeId)
            if (target.exists() && isInsideRadioDir(target)) target.delete()
            if (part.exists() && isInsideRadioDir(part)) part.delete()
            radioDao.upsertDownload(
                existing.copy(
                    downloadedBytes = 0L,
                    sha256Prefix = "",
                    integrityVerified = false,
                    status = RadioDownloadStatus.QUEUED.name,
                    errorMessage = "",
                    updatedAtMs = System.currentTimeMillis()
                )
            )
            startWorkerIfNeeded()
        }
    }

    /** Deletes all downloaded episodes for a station ONLY upon explicit user confirmation. */
    fun deleteStationDownloads(stationId: String) {
        scope.launch(Dispatchers.IO) {
            val rows = radioDao.getAllDownloads().filter { it.stationId == stationId }
            for (r in rows) {
                val target = File(r.localFilePath)
                val part = getPartFile(r.episodeId)
                if (target.exists() && isInsideRadioDir(target)) target.delete()
                if (part.exists() && isInsideRadioDir(part)) part.delete()
            }
            radioDao.deleteDownloadsForStation(stationId)
        }
    }

    suspend fun verifyEpisodeIntegrity(episodeId: String): Boolean = withContext(Dispatchers.IO) {
        val entity = radioDao.getDownload(episodeId) ?: return@withContext false
        val file = File(entity.localFilePath)
        val ok = validateAudioFile(file)
        val sha = if (ok) computeSha256Prefix(file) else ""
        radioDao.upsertDownload(
            entity.copy(
                integrityVerified = ok,
                sha256Prefix = sha,
                downloadedBytes = if (file.exists()) file.length() else 0L,
                totalBytes = if (file.exists() && file.length() > 0L) file.length() else entity.totalBytes,
                status = if (ok) RadioDownloadStatus.COMPLETED.name else RadioDownloadStatus.FAILED.name,
                errorMessage = if (ok) "" else "File integrity check failed",
                updatedAtMs = System.currentTimeMillis()
            )
        )
        ok
    }

    fun verifyAllIntegrity(isArabic: Boolean) {
        scope.launch(Dispatchers.IO) {
            val completed = radioDao.getAllDownloads().filter { it.downloadStatus == RadioDownloadStatus.COMPLETED }
            if (completed.isEmpty()) {
                _state.update {
                    it.copy(integrityReport = if (isArabic) "لا توجد ملفات محمّلة للفحص" else "No downloaded files to verify")
                }
                return@launch
            }
            var okCount = 0
            var failCount = 0
            for (ep in completed) {
                if (verifyEpisodeIntegrity(ep.episodeId)) okCount++ else failCount++
            }
            val msg = if (isArabic) {
                "نتيجة الفحص: $okCount سليم • $failCount يحتاج إعادة تنزيل"
            } else {
                "Integrity check: $okCount valid • $failCount need re-download"
            }
            _state.update { it.copy(integrityReport = msg) }
            onDownloadMessage?.invoke(msg)
        }
    }

    /** Verifies a remote HTTPS audio URL safely by reading at most 4 KB (used in Admin Panel). */
    suspend fun verifyRemoteAudioUrl(url: String): Pair<Boolean, String> = withContext(Dispatchers.IO) {
        val clean = AudioUrlResolver.normalizeHttpsStreamUrl(url)
            ?: return@withContext false to "رابط غير صالح — يجب أن يبدأ بـ https://"
        val probe = Mp3QuranRadioApi.resolveFinalHttpsUrl(clean, timeoutMs = 8000L)
        if (probe.status != com.example.model.RadioHealthStatus.WORKING) {
            return@withContext false to "فشل التحقق (${probe.message})"
        }
        val safeUrl = probe.finalUrl.ifBlank { clean }
        runCatching {
            val req = Request.Builder()
                .url(safeUrl)
                .header("Range", "bytes=0-4095")
                .build()
            httpClient.newCall(req).execute().use { resp ->
                val ct = resp.header("Content-Type").orEmpty()
                val okStatus = resp.isSuccessful || resp.code == 206
                val notText = !ct.contains("text/html", true) && !ct.contains("application/json", true)
                if (!okStatus || !notText) {
                    false to "استجابة غير صوتية (HTTP ${resp.code}, $ct)"
                } else {
                    val bytes = resp.body?.byteStream()?.use { input ->
                        val buf = ByteArray(4096)
                        val n = input.read(buf)
                        if (n > 0) buf.copyOf(n) else ByteArray(0)
                    } ?: ByteArray(0)
                    val isLive = AudioUrlResolver.isLiveStreamUrl(clean) || AudioUrlResolver.isLiveStreamUrl(safeUrl)
                    val size = QuranAudioDownloadManager.parseTotalBytesFromContentRange(resp.header("Content-Range"))
                        ?: resp.header("Content-Length")?.toLongOrNull()
                    val sizeLabel = if (size != null && size > 0L && !isLive) " • ${AudioUrlResolver.formatBytes(size)}" else ""
                    if (isValidAudioHeader(bytes)) {
                        val kind = if (isLive) "بث مباشر" else "ملف قابل للتنزيل"
                        true to "تم التحقق من الرابط وصيغة الصوت بنجاح ✓ ($kind$sizeLabel)"
                    } else {
                        true to "الرابط متاح (${if (isLive) "بث مباشر" else ct.ifBlank { "audio" }}$sizeLabel)"
                    }
                }
            }
        }.getOrElse { err ->
            false to "تعذر الوصول للرابط: ${err.localizedMessage ?: "error"}"
        }
    }

    fun validateAudioFile(file: File): Boolean = runCatching {
        if (!file.exists() || file.length() <= MIN_VALID_AUDIO_BYTES) return false
        val header = ByteArray(16)
        val read = file.inputStream().use { it.read(header) }
        read >= 4 && isValidAudioHeader(header)
    }.getOrDefault(false)

    private fun startWorkerIfNeeded() {
        if (workerJob?.isActive == true) return
        workerJob = scope.launch(Dispatchers.IO) {
            _state.update { it.copy(isQueueRunning = true) }
            try {
                while (true) {
                    val next = radioDao.getAllDownloads()
                        .filter { it.downloadStatus == RadioDownloadStatus.QUEUED }
                        .sortedWith(compareBy<RadioEpisodeDownloadEntity> { it.stationId }.thenBy { it.sortOrder })
                        .firstOrNull()
                        ?: break
                    downloadSingleEpisodeResumable(next)
                }
            } finally {
                _state.update { it.copy(activeEpisodeId = null, isQueueRunning = false) }
            }
        }
    }

    private fun resolveCandidateUrlsForEpisode(entity: RadioEpisodeDownloadEntity): List<String> {
        val preset = OfflineRadioPresets.builtInEpisodes.firstOrNull { it.id == entity.episodeId }
        val reciterHint = episodeReciterHints[entity.episodeId]?.takeIf { it.isNotBlank() }
            ?: preset?.reciterEdition.orEmpty()
        val surahNum = entity.surahNumber.takeIf { it in 1..114 } ?: preset?.surahNumber?.toInt()?.takeIf { it in 1..114 }
        val freshMirrors = if (reciterHint.isNotBlank() && surahNum != null) {
            AudioUrlResolver.resolveSurahUrlCandidates(reciterHint, surahNum)
                .filterNot { CentralAudioDownloader.isKnownBrokenLegacyUrl(it) }
        } else emptyList()

        val savedClean = entity.audioUrl.trim()
        val savedIsLegacyBroken = CentralAudioDownloader.isKnownBrokenLegacyUrl(savedClean)

        return buildList {
            if (!savedIsLegacyBroken && savedClean.isNotBlank() && !AudioUrlResolver.isLiveStreamUrl(savedClean)) {
                if (preset != null && freshMirrors.isNotEmpty()) {
                    // Prefer fresh verified mirrors first when restarting a built-in episode
                    freshMirrors.forEach { if (!contains(it)) add(it) }
                    if (!contains(savedClean)) add(savedClean)
                } else {
                    add(savedClean)
                    freshMirrors.forEach { if (!contains(it)) add(it) }
                }
            } else {
                freshMirrors.forEach { if (!contains(it)) add(it) }
                if (preset != null && preset.audioUrl.isNotBlank() && !contains(preset.audioUrl)) {
                    add(preset.audioUrl)
                }
                if (savedClean.isNotBlank() && !contains(savedClean)) add(savedClean)
            }
        }
    }

    private suspend fun downloadSingleEpisodeResumable(entity: RadioEpisodeDownloadEntity) = withContext(Dispatchers.IO) {
        val epId = entity.episodeId
        val partFile = getPartFile(epId)
        val targetFile = getTargetFile(epId)
        val candidates = resolveCandidateUrlsForEpisode(entity)
        val initialBytes = if (partFile.exists()) partFile.length() else 0L
        var lastPersist = 0L

        _state.update { it.copy(activeEpisodeId = epId) }
        radioDao.upsertDownload(
            entity.copy(
                status = RadioDownloadStatus.DOWNLOADING.name,
                downloadedBytes = initialBytes,
                errorMessage = "",
                updatedAtMs = System.currentTimeMillis()
            )
        )

        try {
            val presetCat = OfflineRadioPresets.builtInEpisodes.firstOrNull { it.id == epId }?.category.orEmpty()
            val classifiedCategory = DownloadManagerRegistry.classifyRadioEpisodeCategory(entity.stationId, presetCat)
            val outcome = CentralAudioDownloader.download(
                CentralDownloadRequest(
                    id = DownloadManagerRegistry.canonicalRadioId(epId),
                    displayName = entity.titleAr.ifBlank { entity.titleEn },
                    candidateUrls = candidates,
                    partFile = partFile,
                    targetFile = targetFile,
                    allowedDir = radioDir,
                    savedResolvedUrl = if (!CentralAudioDownloader.isKnownBrokenLegacyUrl(entity.audioUrl)) entity.audioUrl else "",
                    savedTotalBytes = entity.totalBytes,
                    minValidBytes = MIN_VALID_AUDIO_BYTES,
                    maxTransientRetries = currentSettings.autoRetryCount,
                    categoryKey = classifiedCategory.key,
                    shouldPause = {
                        val currentRow = radioDao.getDownload(epId)
                        currentRow == null || currentRow.downloadStatus == RadioDownloadStatus.PAUSED
                    },
                    onProgress = { resolvedUrl, downloaded, total ->
                        val now = System.currentTimeMillis()
                        if (now - lastPersist > 280L || (total > 0L && downloaded >= total)) {
                            lastPersist = now
                            radioDao.upsertDownload(
                                entity.copy(
                                    audioUrl = resolvedUrl,
                                    status = RadioDownloadStatus.DOWNLOADING.name,
                                    downloadedBytes = downloaded,
                                    totalBytes = total,
                                    errorMessage = "",
                                    updatedAtMs = now
                                )
                            )
                        }
                    },
                    onSpeedProgress = { _, _, _, speedBps ->
                        _state.update { cur ->
                            val nextMap = cur.speedByEpisodeId.toMutableMap()
                            nextMap[epId] = speedBps
                            cur.copy(speedByEpisodeId = nextMap)
                        }
                    }
                )
            )
            _state.update { cur ->
                val nextMap = cur.speedByEpisodeId.toMutableMap()
                nextMap.remove(epId)
                cur.copy(speedByEpisodeId = nextMap)
            }
            when (outcome) {
                is CentralDownloadOutcome.Success -> {
                    val sha = computeSha256Prefix(outcome.file)
                    val detectedFmt = outcome.format.ifBlank { entity.audioFormat }
                    radioDao.upsertDownload(
                        entity.copy(
                            audioUrl = outcome.resolvedUrl,
                            localFilePath = outcome.file.absolutePath,
                            downloadedBytes = outcome.sizeBytes,
                            totalBytes = outcome.sizeBytes,
                            sha256Prefix = sha,
                            integrityVerified = true,
                            status = RadioDownloadStatus.COMPLETED.name,
                            errorMessage = "",
                            updatedAtMs = System.currentTimeMillis(),
                            audioFormat = detectedFmt
                        )
                    )
                    com.example.model.DownloadStatsStore.recordCompleted(
                        qualityKey = entity.qualityKey,
                        sourceKey = "radio:${entity.stationId}",
                        sizeBytes = outcome.sizeBytes
                    )
                }
                is CentralDownloadOutcome.Failed -> {
                    val savedLen = if (partFile.exists()) partFile.length() else 0L
                    radioDao.upsertDownload(
                        entity.copy(
                            status = RadioDownloadStatus.FAILED.name,
                            downloadedBytes = savedLen,
                            errorMessage = outcome.messageAr.take(240),
                            updatedAtMs = System.currentTimeMillis()
                        )
                    )
                    onDownloadMessage?.invoke("تعذر تنزيل ${entity.titleAr}: ${outcome.messageAr}")
                }
            }
        } catch (e: CancellationException) {
            _state.update { cur ->
                val nextMap = cur.speedByEpisodeId.toMutableMap()
                nextMap.remove(epId)
                cur.copy(speedByEpisodeId = nextMap)
            }
            val savedLen = if (partFile.exists()) partFile.length() else initialBytes
            radioDao.getDownload(epId)?.let { cur ->
                if (cur.downloadStatus != RadioDownloadStatus.PAUSED) {
                    radioDao.upsertDownload(
                        cur.copy(
                            status = RadioDownloadStatus.PAUSED.name,
                            downloadedBytes = savedLen,
                            updatedAtMs = System.currentTimeMillis()
                        )
                    )
                }
            }
            throw e
        }
    }
}
