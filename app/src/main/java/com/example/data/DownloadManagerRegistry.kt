package com.example.data

import android.content.Context
import com.example.model.AudioUrlResolver
import com.example.model.EditionOption
import com.example.model.RadioCategory
import com.example.model.RadioDownloadStatus
import com.example.model.RadioEpisodeDoc
import com.example.model.RadioStationDoc
import com.example.model.SurahInfo
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.net.URI
import java.util.concurrent.atomic.AtomicLong

enum class DownloadCategory(val key: String, val labelAr: String, val labelEn: String) {
    ALL("all", "الكل", "All"),
    RECITERS("reciters", "القراء", "Reciters"),
    SURAHS("surahs", "السور والتلاوات", "Surahs & Recitations"),
    RECORDED_RADIO("recorded_radio", "الإذاعات المسجلة", "Recorded Radio"),
    LECTURES("lectures", "المحاضرات والدروس", "Lectures & Lessons")
}

enum class UnifiedDownloadStatus(val labelAr: String, val labelEn: String) {
    DOWNLOADING("قيد التنزيل", "Downloading"),
    QUEUED("في الانتظار", "Queued"),
    PAUSED("متوقف مؤقتاً", "Paused"),
    COMPLETED("مكتمل", "Completed"),
    FAILED("فشل", "Failed")
}

enum class AudioSourceKind(val labelAr: String, val labelEn: String) {
    DOWNLOADABLE_FILE("ملف قابل للتنزيل", "Downloadable File"),
    LIVE_STREAM("بث مباشر (استماع فقط)", "Live Stream (Listen Only)")
}

data class UnifiedDownloadItem(
    val uniqueId: String,
    val dedupeFingerprint: String,
    val rawKey: String,
    val isQuranSource: Boolean,
    val sourceKind: AudioSourceKind = AudioSourceKind.DOWNLOADABLE_FILE,
    val category: DownloadCategory,
    val status: UnifiedDownloadStatus,
    val titleAr: String,
    val titleEn: String,
    val subtitleAr: String,
    val subtitleEn: String,
    val reciterKey: String,
    val reciterNameAr: String,
    val reciterNameEn: String,
    val stationId: String? = null,
    val surahNumber: Int? = null,
    val sourceUrl: String = "",
    val localFilePath: String = "",
    val downloadedBytes: Long = 0L,
    val totalBytes: Long = 0L,
    val errorMessage: String = "",
    val integrityVerified: Boolean = false,
    val updatedAtMs: Long = 0L,
    val qualityKey: String = "medium",
    val audioFormat: String = "mp3",
    val bitrateKbps: Int = 0,
    val speedBytesPerSec: Long = 0L
) {
    val progress: Float
        get() = when {
            status == UnifiedDownloadStatus.COMPLETED -> 1f
            totalBytes > 0L -> (downloadedBytes.toFloat() / totalBytes.toFloat()).coerceIn(0f, 1f)
            else -> 0f
        }

    val remainingBytes: Long
        get() = if (totalBytes > 0L && status != UnifiedDownloadStatus.COMPLETED) {
            (totalBytes - downloadedBytes).coerceAtLeast(0L)
        } else 0L
}

data class ReciterDownloadSummary(
    val reciterKey: String,
    val nameAr: String,
    val nameEn: String,
    val completedCount: Int,
    val activeCount: Int,
    val pausedCount: Int,
    val failedCount: Int,
    val totalBytes: Long
) {
    val totalCount: Int get() = completedCount + activeCount + pausedCount + failedCount
}

data class DownloadErrorLogEntry(
    val id: String,
    val uniqueId: String,
    val displayName: String,
    val categoryKey: String,
    val stage: String,
    val stageLabelAr: String,
    val httpCode: Int,
    val url: String,
    val reasonAr: String,
    val reasonEn: String,
    val timestampMs: Long
)

data class LiveVsDownloadableSplit(
    val liveOnlyStations: List<RadioStationDoc>,
    val downloadableEpisodes: List<RadioEpisodeDoc>,
    val liveStreamUrlsCount: Int
)

/**
 * Persistent on-device error log for ALL downloads (Reciters, Surahs, Radio, Lectures).
 * Stored privately in `filesDir/download_error_log.json` and capped at 200 newest entries.
 */
object DownloadErrorLogStore {
    private const val MAX_ENTRIES = 200
    private const val FILE_NAME = "download_error_log.json"

    private val seq = AtomicLong(1L)
    private val lock = Any()
    @Volatile
    private var logFile: File? = null

    private val _entries = MutableStateFlow<List<DownloadErrorLogEntry>>(emptyList())
    val entries: StateFlow<List<DownloadErrorLogEntry>> = _entries.asStateFlow()

    fun init(context: Context) {
        val target = File(context.applicationContext.filesDir, FILE_NAME)
        synchronized(lock) {
            if (logFile?.absolutePath == target.absolutePath) return
            logFile = target
            _entries.value = readFromDiskLocked(target)
        }
    }

    internal fun initForTest(file: File) {
        synchronized(lock) {
            logFile = file
            _entries.value = readFromDiskLocked(file)
        }
    }

    fun record(
        uniqueId: String,
        displayName: String,
        categoryKey: String,
        stage: DownloadFailureStage,
        httpCode: Int,
        url: String,
        reasonAr: String,
        reasonEn: String,
        timestampMs: Long = System.currentTimeMillis()
    ) {
        val entry = DownloadErrorLogEntry(
            id = "${timestampMs}_${seq.getAndIncrement()}",
            uniqueId = uniqueId,
            displayName = displayName,
            categoryKey = categoryKey,
            stage = stage.name,
            stageLabelAr = stage.labelAr,
            httpCode = httpCode,
            url = url,
            reasonAr = reasonAr,
            reasonEn = reasonEn,
            timestampMs = timestampMs
        )
        synchronized(lock) {
            val updated = (listOf(entry) + _entries.value).take(MAX_ENTRIES)
            _entries.value = updated
            logFile?.let { writeToDiskLocked(it, updated) }
        }
    }

    fun clear() {
        synchronized(lock) {
            _entries.value = emptyList()
            logFile?.let { if (it.exists()) it.delete() }
        }
    }

    private fun readFromDiskLocked(file: File): List<DownloadErrorLogEntry> = runCatching {
        if (!file.exists()) return emptyList()
        val arr = JSONArray(file.readText())
        buildList {
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                add(
                    DownloadErrorLogEntry(
                        id = o.optString("id"),
                        uniqueId = o.optString("uniqueId"),
                        displayName = o.optString("displayName"),
                        categoryKey = o.optString("categoryKey"),
                        stage = o.optString("stage"),
                        stageLabelAr = o.optString("stageLabelAr"),
                        httpCode = o.optInt("httpCode", 0),
                        url = o.optString("url"),
                        reasonAr = o.optString("reasonAr"),
                        reasonEn = o.optString("reasonEn"),
                        timestampMs = o.optLong("timestampMs", 0L)
                    )
                )
            }
        }
    }.getOrDefault(emptyList())

    private fun writeToDiskLocked(file: File, entries: List<DownloadErrorLogEntry>) {
        runCatching {
            file.parentFile?.mkdirs()
            val arr = JSONArray()
            entries.forEach { e ->
                arr.put(
                    JSONObject().apply {
                        put("id", e.id)
                        put("uniqueId", e.uniqueId)
                        put("displayName", e.displayName)
                        put("categoryKey", e.categoryKey)
                        put("stage", e.stage)
                        put("stageLabelAr", e.stageLabelAr)
                        put("httpCode", e.httpCode)
                        put("url", e.url)
                        put("reasonAr", e.reasonAr)
                        put("reasonEn", e.reasonEn)
                        put("timestampMs", e.timestampMs)
                    }
                )
            }
            file.writeText(arr.toString())
        }
    }
}

/**
 * Pure, deterministic registry unifying Quran surah downloads, recorded radio episodes,
 * lectures/lessons, and reciter summaries with canonical IDs and duplicate prevention.
 */
object DownloadManagerRegistry {

    private val LECTURE_CATEGORY_KEYS = setOf(
        RadioCategory.LECTURES.key,
        RadioCategory.SEERAH.key,
        RadioCategory.TAFSIR.key,
        RadioCategory.HADITH.key,
        RadioCategory.TAJWEED.key
    )

    fun canonicalQuranId(reciterEdition: String, surahNumber: Int): String =
        "quran:${reciterEdition.trim().lowercase()}:$surahNumber"

    fun canonicalRadioId(episodeId: String): String =
        "radio:${episodeId.trim().lowercase()}"

    fun canonicalUrlFingerprint(rawUrl: String): String {
        val clean = rawUrl.trim()
        if (clean.isBlank()) return ""
        val normalized = AudioUrlResolver.normalizeHttpsStreamUrl(clean) ?: clean
        return runCatching {
            val uri = URI(normalized)
            val host = uri.host?.lowercase().orEmpty()
            val path = uri.path?.trimEnd('/')?.lowercase().orEmpty()
            if (host.isNotBlank() && path.isNotBlank()) "url:$host$path" else "url:${normalized.lowercase()}"
        }.getOrDefault("url:${normalized.lowercase()}")
    }

    fun classifyRadioEpisodeCategory(stationId: String, categoryKey: String): DownloadCategory {
        val cat = categoryKey.trim().lowercase()
        val sid = stationId.trim().lowercase()
        return if (cat in LECTURE_CATEGORY_KEYS ||
            sid.contains("lecture") ||
            sid.contains("lesson") ||
            sid.contains("seerah") ||
            sid.contains("tafsir") ||
            sid.contains("hadith") ||
            sid.contains("fiqh")
        ) {
            DownloadCategory.LECTURES
        } else {
            DownloadCategory.RECORDED_RADIO
        }
    }

    fun buildUnifiedItems(
        quranState: DownloadManagerState,
        radioDownloads: List<RadioEpisodeDownloadEntity>,
        stations: List<RadioStationDoc>,
        episodes: List<RadioEpisodeDoc>,
        reciters: List<EditionOption>,
        surahs: List<SurahInfo>,
        quranFilePathProvider: (reciterEdition: String, surahNumber: Int) -> String = { _, _ -> "" },
        radioSpeedsByEpisodeId: Map<String, Long> = emptyMap()
    ): List<UnifiedDownloadItem> {
        val reciterMap = reciters.associateBy { it.id }
        val surahMap = surahs.associateBy { it.number }
        val stationMap = stations.associateBy { it.id }
        val episodeMap = episodes.associateBy { it.id }

        val byUniqueId = linkedMapOf<String, UnifiedDownloadItem>()

        fun putDeduplicated(item: UnifiedDownloadItem) {
            val prev = byUniqueId[item.uniqueId]
            if (prev == null || statusPriority(item.status) >= statusPriority(prev.status)) {
                byUniqueId[item.uniqueId] = item
            }
        }

        // 1. Completed Quran Surah files
        quranState.downloadedFiles.forEach { info ->
            val reciter = reciterMap[info.reciterEdition]
            val surah = surahMap[info.surahNumber]
            val rNameAr = reciter?.nameAr ?: info.reciterEdition
            val rNameEn = reciter?.nameEn ?: info.reciterEdition
            val sTitleAr = surah?.nameAr ?: "سورة ${info.surahNumber}"
            val sTitleEn = surah?.nameEn ?: "Surah ${info.surahNumber}"
            val resolvedUrl = AudioUrlResolver.resolveSurahUrl(info.reciterEdition, info.surahNumber, reciter?.sourceUrl.orEmpty())
            val uid = canonicalQuranId(info.reciterEdition, info.surahNumber)
            putDeduplicated(
                UnifiedDownloadItem(
                    uniqueId = uid,
                    dedupeFingerprint = canonicalUrlFingerprint(resolvedUrl).ifBlank { uid },
                    rawKey = info.key,
                    isQuranSource = true,
                    sourceKind = AudioSourceKind.DOWNLOADABLE_FILE,
                    category = DownloadCategory.SURAHS,
                    status = UnifiedDownloadStatus.COMPLETED,
                    titleAr = sTitleAr,
                    titleEn = sTitleEn,
                    subtitleAr = rNameAr,
                    subtitleEn = rNameEn,
                    reciterKey = info.reciterEdition,
                    reciterNameAr = rNameAr,
                    reciterNameEn = rNameEn,
                    surahNumber = info.surahNumber,
                    sourceUrl = resolvedUrl,
                    localFilePath = quranFilePathProvider(info.reciterEdition, info.surahNumber),
                    downloadedBytes = info.sizeBytes,
                    totalBytes = info.sizeBytes,
                    integrityVerified = true,
                    qualityKey = info.qualityKey,
                    audioFormat = info.audioFormat,
                    bitrateKbps = info.bitrateKbps
                )
            )
        }

        // 2. Active / Queued / Paused / Failed Quran Surah tasks
        quranState.tasks.values.forEach { task ->
            val uid = canonicalQuranId(task.reciterEdition, task.surahNumber)
            if (byUniqueId[uid]?.status == UnifiedDownloadStatus.COMPLETED) return@forEach
            val reciter = reciterMap[task.reciterEdition]
            val surah = surahMap[task.surahNumber]
            val rNameAr = reciter?.nameAr ?: task.reciterEdition
            val rNameEn = reciter?.nameEn ?: task.reciterEdition
            val sTitleAr = surah?.nameAr ?: "سورة ${task.surahNumber}"
            val sTitleEn = surah?.nameEn ?: "Surah ${task.surahNumber}"
            val url = task.resolvedUrl.ifBlank {
                AudioUrlResolver.resolveSurahUrl(task.reciterEdition, task.surahNumber, task.sourceUrlTemplate.ifBlank { reciter?.sourceUrl.orEmpty() })
            }
            val mappedStatus = when (task.status) {
                DownloadStatus.DOWNLOADING -> UnifiedDownloadStatus.DOWNLOADING
                DownloadStatus.QUEUED -> UnifiedDownloadStatus.QUEUED
                DownloadStatus.PAUSED -> UnifiedDownloadStatus.PAUSED
                DownloadStatus.COMPLETED -> UnifiedDownloadStatus.COMPLETED
                DownloadStatus.FAILED -> UnifiedDownloadStatus.FAILED
            }
            putDeduplicated(
                UnifiedDownloadItem(
                    uniqueId = uid,
                    dedupeFingerprint = canonicalUrlFingerprint(url).ifBlank { uid },
                    rawKey = task.key,
                    isQuranSource = true,
                    sourceKind = if (AudioUrlResolver.isLiveStreamUrl(url)) AudioSourceKind.LIVE_STREAM else AudioSourceKind.DOWNLOADABLE_FILE,
                    category = DownloadCategory.SURAHS,
                    status = mappedStatus,
                    titleAr = sTitleAr,
                    titleEn = sTitleEn,
                    subtitleAr = rNameAr,
                    subtitleEn = rNameEn,
                    reciterKey = task.reciterEdition,
                    reciterNameAr = rNameAr,
                    reciterNameEn = rNameEn,
                    surahNumber = task.surahNumber,
                    sourceUrl = url,
                    localFilePath = quranFilePathProvider(task.reciterEdition, task.surahNumber),
                    downloadedBytes = task.downloadedBytes,
                    totalBytes = task.totalBytes,
                    errorMessage = task.errorMessage.orEmpty(),
                    qualityKey = task.qualityKey,
                    audioFormat = task.audioFormat,
                    bitrateKbps = task.bitrateKbps,
                    speedBytesPerSec = if (mappedStatus == UnifiedDownloadStatus.DOWNLOADING) task.speedBytesPerSec else 0L
                )
            )
        }

        // 3. Recorded Radio & Lectures/Lessons episodes
        radioDownloads.forEach { entity ->
            val st = stationMap[entity.stationId]
            val ep = episodeMap[entity.episodeId]
            val catKey = ep?.category ?: st?.category.orEmpty()
            val category = classifyRadioEpisodeCategory(entity.stationId, catKey)
            val uid = canonicalRadioId(entity.episodeId)
            val status = when (entity.downloadStatus) {
                RadioDownloadStatus.DOWNLOADING -> UnifiedDownloadStatus.DOWNLOADING
                RadioDownloadStatus.QUEUED -> UnifiedDownloadStatus.QUEUED
                RadioDownloadStatus.PAUSED -> UnifiedDownloadStatus.PAUSED
                RadioDownloadStatus.COMPLETED -> UnifiedDownloadStatus.COMPLETED
                RadioDownloadStatus.FAILED -> UnifiedDownloadStatus.FAILED
            }
            val recNameAr = entity.reciterNameAr.ifBlank { st?.nameAr ?: entity.stationId }
            val recNameEn = entity.reciterNameEn.ifBlank { st?.nameEn ?: entity.stationId }
            val recKey = ep?.reciterEdition?.takeIf { it.isNotBlank() } ?: "station:${entity.stationId}"
            val subtitleAr = buildString {
                append(st?.nameAr ?: if (category == DownloadCategory.LECTURES) "محاضرات ودروس" else "إذاعة مسجلة")
                if (recNameAr.isNotBlank() && recNameAr != st?.nameAr) append(" • $recNameAr")
            }
            val subtitleEn = buildString {
                append(st?.nameEn ?: if (category == DownloadCategory.LECTURES) "Lectures & Lessons" else "Recorded Radio")
                if (recNameEn.isNotBlank() && recNameEn != st?.nameEn) append(" • $recNameEn")
            }
            putDeduplicated(
                UnifiedDownloadItem(
                    uniqueId = uid,
                    dedupeFingerprint = canonicalUrlFingerprint(entity.audioUrl).ifBlank { uid },
                    rawKey = entity.episodeId,
                    isQuranSource = false,
                    sourceKind = if (AudioUrlResolver.isLiveStreamUrl(entity.audioUrl)) AudioSourceKind.LIVE_STREAM else AudioSourceKind.DOWNLOADABLE_FILE,
                    category = category,
                    status = status,
                    titleAr = entity.titleAr,
                    titleEn = entity.titleEn,
                    subtitleAr = subtitleAr,
                    subtitleEn = subtitleEn,
                    reciterKey = recKey,
                    reciterNameAr = recNameAr,
                    reciterNameEn = recNameEn,
                    stationId = entity.stationId,
                    surahNumber = entity.surahNumber.takeIf { it in 1..114 },
                    sourceUrl = entity.audioUrl,
                    localFilePath = entity.localFilePath,
                    downloadedBytes = entity.downloadedBytes,
                    totalBytes = entity.totalBytes,
                    errorMessage = entity.errorMessage,
                    integrityVerified = entity.integrityVerified,
                    updatedAtMs = entity.updatedAtMs,
                    qualityKey = entity.qualityKey,
                    audioFormat = entity.audioFormat,
                    bitrateKbps = entity.bitrateKbps,
                    speedBytesPerSec = if (status == UnifiedDownloadStatus.DOWNLOADING) {
                        radioSpeedsByEpisodeId[entity.episodeId] ?: 0L
                    } else 0L
                )
            )
        }

        // Prevent duplicate files sharing ANY canonical URL mirror fingerprint across items
        // (keep the highest-priority status, preferring COMPLETED over QUEUED/FAILED)
        val fingerprintToKept = linkedMapOf<String, UnifiedDownloadItem>()
        val result = mutableListOf<UnifiedDownloadItem>()
        for (item in byUniqueId.values.sortedWith(
            compareBy<UnifiedDownloadItem> { sortOrder(it.status) }
                .thenByDescending { it.updatedAtMs }
                .thenBy { it.category.ordinal }
                .thenBy { it.surahNumber ?: Int.MAX_VALUE }
                .thenBy { it.titleAr }
        )) {
            val allFingerprints = buildSet {
                if (item.dedupeFingerprint.isNotBlank()) add(item.dedupeFingerprint)
                if (item.isQuranSource && item.surahNumber != null) {
                    val reciter = reciterMap[item.reciterKey]
                    AudioUrlResolver.resolveSurahUrlCandidates(
                        item.reciterKey,
                        item.surahNumber,
                        reciter?.sourceUrl.orEmpty()
                    ).forEach { mirror ->
                        val fp = canonicalUrlFingerprint(mirror)
                        if (fp.isNotBlank()) add(fp)
                    }
                }
            }
            val existing = allFingerprints.firstNotNullOfOrNull { fingerprintToKept[it] }
            if (existing == null) {
                allFingerprints.forEach { fingerprintToKept[it] = item }
                result.add(item)
            } else if (statusPriority(item.status) > statusPriority(existing.status)) {
                result.remove(existing)
                allFingerprints.forEach { fingerprintToKept[it] = item }
                result.add(item)
            }
        }
        return result
    }

    fun buildReciterSummaries(items: List<UnifiedDownloadItem>): List<ReciterDownloadSummary> =
        items.groupBy { it.reciterKey }
            .map { (key, list) ->
                val sample = list.first()
                ReciterDownloadSummary(
                    reciterKey = key,
                    nameAr = sample.reciterNameAr,
                    nameEn = sample.reciterNameEn,
                    completedCount = list.count { it.status == UnifiedDownloadStatus.COMPLETED },
                    activeCount = list.count { it.status == UnifiedDownloadStatus.DOWNLOADING || it.status == UnifiedDownloadStatus.QUEUED },
                    pausedCount = list.count { it.status == UnifiedDownloadStatus.PAUSED },
                    failedCount = list.count { it.status == UnifiedDownloadStatus.FAILED },
                    totalBytes = list.filter { it.status == UnifiedDownloadStatus.COMPLETED }.sumOf { it.totalBytes.coerceAtLeast(it.downloadedBytes) }
                )
            }
            .sortedWith(compareByDescending<ReciterDownloadSummary> { it.activeCount + it.failedCount }.thenByDescending { it.totalBytes }.thenBy { it.nameAr })

    fun filterItems(
        items: List<UnifiedDownloadItem>,
        query: String,
        category: DownloadCategory,
        reciterKey: String?,
        status: UnifiedDownloadStatus?
    ): List<UnifiedDownloadItem> {
        val q = query.trim().lowercase()
        return items.filter { item ->
            val catOk = when (category) {
                DownloadCategory.ALL, DownloadCategory.RECITERS -> true
                else -> item.category == category
            }
            val recOk = reciterKey.isNullOrBlank() || item.reciterKey == reciterKey
            val statusOk = status == null || item.status == status
            val queryOk = q.isBlank() ||
                item.titleAr.lowercase().contains(q) ||
                item.titleEn.lowercase().contains(q) ||
                item.subtitleAr.lowercase().contains(q) ||
                item.subtitleEn.lowercase().contains(q) ||
                item.reciterNameAr.lowercase().contains(q) ||
                item.reciterNameEn.lowercase().contains(q) ||
                item.errorMessage.lowercase().contains(q) ||
                item.uniqueId.lowercase().contains(q)
            catOk && recOk && statusOk && queryOk
        }
    }

    /** Explicitly separates live-broadcast stations from downloadable audio file episodes. */
    fun splitLiveVsDownloadable(
        stations: List<RadioStationDoc>,
        episodes: List<RadioEpisodeDoc>
    ): LiveVsDownloadableSplit {
        val downloadable = episodes.filter { ep ->
            ep.isDownloadEligible && ep.audioUrl.isNotBlank() && !AudioUrlResolver.isLiveStreamUrl(ep.audioUrl)
        }
        val downloadableStationIds = downloadable.map { it.stationId }.toSet()
        val liveOnly = stations.filter { st ->
            st.enabled && st.hasLiveStream && (st.id !in downloadableStationIds || AudioUrlResolver.isLiveStreamUrl(st.liveStreamUrl))
        }
        val liveUrlCount = stations.count { it.enabled && it.hasLiveStream }
        return LiveVsDownloadableSplit(
            liveOnlyStations = liveOnly,
            downloadableEpisodes = downloadable,
            liveStreamUrlsCount = liveUrlCount
        )
    }

    private fun statusPriority(status: UnifiedDownloadStatus): Int = when (status) {
        UnifiedDownloadStatus.COMPLETED -> 5
        UnifiedDownloadStatus.DOWNLOADING -> 4
        UnifiedDownloadStatus.QUEUED -> 3
        UnifiedDownloadStatus.PAUSED -> 2
        UnifiedDownloadStatus.FAILED -> 1
    }

    private fun sortOrder(status: UnifiedDownloadStatus): Int = when (status) {
        UnifiedDownloadStatus.DOWNLOADING -> 0
        UnifiedDownloadStatus.QUEUED -> 1
        UnifiedDownloadStatus.FAILED -> 2
        UnifiedDownloadStatus.PAUSED -> 3
        UnifiedDownloadStatus.COMPLETED -> 4
    }
}
