package com.example.model

import androidx.annotation.Keep
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONObject
import java.io.File
import java.util.Locale

enum class AudioQuality(
    val key: String,
    val labelAr: String,
    val labelEn: String,
    val shortLabelAr: String,
    val shortLabelEn: String,
    val descriptionAr: String,
    val descriptionEn: String,
    val targetBitrateLabel: String,
    val targetMinKbps: Int,
    val targetMaxKbps: Int,
    val defaultBitrateKbps: Int
) {
    LOW(
        key = "low",
        labelAr = "جودة ضعيفة",
        labelEn = "Low Quality",
        shortLabelAr = "ضعيفة",
        shortLabelEn = "Low",
        descriptionAr = "اقتصادية للإنترنت البطيء والمساحات المحدودة",
        descriptionEn = "Data-saving size for slow networks & low storage",
        targetBitrateLabel = "32–48 kbps",
        targetMinKbps = 32,
        targetMaxKbps = 48,
        defaultBitrateKbps = 40
    ),
    MEDIUM(
        key = "medium",
        labelAr = "جودة متوسطة",
        labelEn = "Medium Quality",
        shortLabelAr = "متوسطة",
        shortLabelEn = "Medium",
        descriptionAr = "توازن ممتاز بين نقاء الصوت وحجم الملف",
        descriptionEn = "Balanced clarity and file size",
        targetBitrateLabel = "64–96 kbps",
        targetMinKbps = 64,
        targetMaxKbps = 96,
        defaultBitrateKbps = 64
    ),
    HIGH(
        key = "high",
        labelAr = "جودة عالية",
        labelEn = "High Quality",
        shortLabelAr = "عالية",
        shortLabelEn = "High",
        descriptionAr = "أعلى نقاء صوتي متاح من المصدر الأصلي",
        descriptionEn = "Highest clarity available from the original source",
        targetBitrateLabel = "128–192 kbps",
        targetMinKbps = 128,
        targetMaxKbps = 192,
        defaultBitrateKbps = 128
    );

    companion object {
        val ALL_KEYS: Set<String> = entries.map { it.key }.toSet()

        fun fromKey(key: String?): AudioQuality? {
            val k = key?.trim()?.lowercase(Locale.US).orEmpty()
            return entries.firstOrNull { it.key == k }
        }

        fun fromKeyOrDefault(key: String?, fallback: AudioQuality = MEDIUM): AudioQuality =
            fromKey(key) ?: fallback

        fun classifyBitrate(bitrateKbps: Int): AudioQuality = when {
            bitrateKbps in 1..55 -> LOW
            bitrateKbps in 56..104 -> MEDIUM
            else -> HIGH
        }
    }
}

enum class AudioFormat(
    val ext: String,
    val label: String,
    val mimeType: String
) {
    MP3("mp3", "MP3", "audio/mpeg"),
    M4A("m4a", "M4A", "audio/mp4"),
    AAC("aac", "AAC", "audio/aac"),
    OPUS("opus", "Opus", "audio/opus");

    companion object {
        val ALL_EXTENSIONS: Set<String> = entries.map { it.ext }.toSet()

        fun fromExtOrUrl(format: String?, url: String = "", contentType: String = ""): AudioFormat {
            val ct = contentType.lowercase(Locale.US)
            val u = url.lowercase(Locale.US).substringBefore('?')
            when {
                ct.contains("opus") || u.endsWith(".opus") -> return OPUS
                ct.contains("mp4") || ct.contains("m4a") || u.endsWith(".m4a") || u.endsWith(".mp4") -> return M4A
                ct.contains("aac") || u.endsWith(".aac") -> return AAC
            }
            val f = format?.trim()?.lowercase(Locale.US).orEmpty()
            entries.firstOrNull { it.ext == f }?.let { return it }
            return MP3
        }
    }
}

@Keep
data class AudioQualityVariant(
    val quality: AudioQuality,
    val url: String,
    val candidateUrls: List<String> = listOf(url),
    val bitrateKbps: Int = quality.defaultBitrateKbps,
    val estimatedSizeBytes: Long = 0L,
    val format: AudioFormat = AudioFormat.MP3,
    val verified: Boolean = true,
    val isTemplate: Boolean = false
) {
    val bitrateLabel: String
        get() = if (bitrateKbps > 0) "$bitrateKbps kbps" else quality.targetBitrateLabel
}

enum class DownloadStorageLocation(
    val key: String,
    val labelAr: String,
    val labelEn: String
) {
    INTERNAL("internal", "التخزين الداخلي للتطبيق", "App Internal Storage"),
    EXTERNAL("external", "التخزين الخارجي الخاص بالتطبيق", "App External Private Storage");

    companion object {
        fun fromKey(key: String?): DownloadStorageLocation =
            if (key.equals("external", ignoreCase = true)) EXTERNAL else INTERNAL
    }
}

@Keep
data class DownloadSettingsState(
    val defaultQualityKey: String = AudioQuality.MEDIUM.key,
    val wifiOnly: Boolean = false,
    val allowMobileData: Boolean = true,
    val storageLocation: String = DownloadStorageLocation.INTERNAL.key,
    val warnLargeFileMb: Int = 50,
    val autoRetryCount: Int = 2
) {
    val defaultQuality: AudioQuality
        get() = AudioQuality.fromKeyOrDefault(defaultQualityKey, AudioQuality.MEDIUM)

    val location: DownloadStorageLocation
        get() = DownloadStorageLocation.fromKey(storageLocation)

    val warnLargeFileBytes: Long
        get() = warnLargeFileMb.coerceAtLeast(10).toLong() * 1024L * 1024L

    fun normalized(): DownloadSettingsState {
        val safeQuality = AudioQuality.fromKeyOrDefault(defaultQualityKey, AudioQuality.MEDIUM).key
        val safeLocation = DownloadStorageLocation.fromKey(storageLocation).key
        // Wi-Fi only always implies mobile data downloads are disabled
        val effectiveMobile = if (wifiOnly) false else allowMobileData
        return copy(
            defaultQualityKey = safeQuality,
            allowMobileData = effectiveMobile,
            storageLocation = safeLocation,
            warnLargeFileMb = warnLargeFileMb.coerceIn(10, 1000),
            autoRetryCount = autoRetryCount.coerceIn(0, 5)
        )
    }

    fun toJson(): String = JSONObject().apply {
        put("defaultQualityKey", defaultQualityKey)
        put("wifiOnly", wifiOnly)
        put("allowMobileData", allowMobileData)
        put("storageLocation", storageLocation)
        put("warnLargeFileMb", warnLargeFileMb)
        put("autoRetryCount", autoRetryCount)
    }.toString()

    companion object {
        val WARN_THRESHOLDS_MB = listOf(25, 50, 100, 250)

        fun fromJson(raw: String?): DownloadSettingsState {
            if (raw.isNullOrBlank()) return DownloadSettingsState()
            return runCatching {
                val o = JSONObject(raw)
                DownloadSettingsState(
                    defaultQualityKey = o.optString("defaultQualityKey", AudioQuality.MEDIUM.key),
                    wifiOnly = o.optBoolean("wifiOnly", false),
                    allowMobileData = o.optBoolean("allowMobileData", true),
                    storageLocation = o.optString("storageLocation", DownloadStorageLocation.INTERNAL.key),
                    warnLargeFileMb = o.optInt("warnLargeFileMb", 50),
                    autoRetryCount = o.optInt("autoRetryCount", 2)
                ).normalized()
            }.getOrDefault(DownloadSettingsState())
        }
    }
}

enum class NetworkCheckOutcome {
    ALLOWED,
    OFFLINE,
    WIFI_REQUIRED,
    MOBILE_DATA_DISABLED
}

/**
 * Resolves ONLY genuine, available audio quality variants from reciters and recorded radio episodes.
 * Never fabricates or upscales a lower-quality source into a higher-quality variant.
 */
object AudioQualityResolver {
    private const val ISLAMIC_NETWORK_64_BASE = "https://cdn.islamic.network/quran/audio-surah/64"
    private const val ISLAMIC_NETWORK_128_BASE = "https://cdn.islamic.network/quran/audio-surah/128"

    // Built-in editions verified to exist on cdn.islamic.network at real 64 kbps and 128 kbps
    private val verifiedIslamicNetwork64Editions = setOf(
        "ar.alafasy",
        "ar.abdurrahmaansudais",
        "ar.husary",
        "ar.minshawi",
        "ar.abdulbasitmurattal",
        "ar.mahermuaiqly",
        "ar.saoodshuraym",
        "ar.ahmedajamy",
        "ar.shaatree",
        "ar.hudhaify"
    )

    fun isUsableDownloadUrl(rawUrl: String): Boolean {
        val clean = AudioUrlResolver.normalizeHttpsStreamUrl(rawUrl) ?: return false
        return !AudioUrlResolver.isLiveStreamUrl(clean)
    }

    fun applySurahTemplate(template: String, surahNumber: Int): String {
        val safeSurah = surahNumber.coerceIn(1, 114)
        val surah3 = "%03d".format(Locale.US, safeSurah)
        val trimmed = template.trim()
        return when {
            trimmed.contains("{surah3}") -> trimmed.replace("{surah3}", surah3)
            trimmed.contains("{surah}") -> trimmed.replace("{surah}", safeSurah.toString())
            trimmed.endsWith(".mp3", true) ||
                trimmed.endsWith(".m4a", true) ||
                trimmed.endsWith(".aac", true) ||
                trimmed.endsWith(".opus", true) ||
                trimmed.endsWith(".ogg", true) -> trimmed
            else -> "${trimmed.trimEnd('/')}/$surah3.mp3"
        }
    }

    /** Estimates duration in seconds from ayah count (~11s average per ayah for murattal). */
    fun estimateSurahDurationSec(numberOfAyahs: Int): Long {
        val safeAyahs = numberOfAyahs.coerceAtLeast(1)
        return (safeAyahs * 11L).coerceAtLeast(35L)
    }

    /** Estimates file size in bytes from duration & real bitrate in kbps (1 byte = 8 bits). */
    fun estimateDurationBytes(durationSec: Long, bitrateKbps: Int): Long {
        if (durationSec <= 0L || bitrateKbps <= 0) return 0L
        return (durationSec * bitrateKbps.toLong() * 1000L) / 8L
    }

    fun estimateSurahBytes(numberOfAyahs: Int, bitrateKbps: Int): Long =
        estimateDurationBytes(estimateSurahDurationSec(numberOfAyahs), bitrateKbps)

    fun estimateBatchSurahsBytes(surahs: List<SurahInfo>, bitrateKbps: Int): Long =
        surahs.sumOf { estimateSurahBytes(it.numberOfAyahs, bitrateKbps) }

    fun estimateFullMushafBytes(bitrateKbps: Int): Long =
        // Complete Mushaf ~19–22 hours average (~70,000 sec)
        estimateDurationBytes(70_000L, bitrateKbps)

    /**
     * Returns ONLY genuine available quality variants for a Quran reciter.
     * - Low quality (32–48 kbps): only when an explicit HTTPS `lowQualityUrl` is configured (or the
     *   reciter's primary bitrate is genuinely <= 55 kbps).
     * - Medium quality (64–96 kbps): when `mediumQualityUrl` is configured OR the reciter is a verified
     *   Islamic Network edition with a real `/audio-surah/64/` endpoint OR primary bitrate is 56–104 kbps.
     * - High quality (128–192+ kbps): when `highQualityUrl` is configured OR the primary source is
     *   genuinely >= 105 kbps. Never upscales a low/medium source into HIGH.
     */
    fun getAvailableVariantsForReciter(
        reciter: EditionOption,
        surahNumber: Int = 1,
        estimatedDurationSec: Long = 0L
    ): List<AudioQualityVariant> {
        val list = mutableListOf<AudioQualityVariant>()
        val safeSurah = surahNumber.coerceIn(1, 114)
        val baseFormat = AudioFormat.fromExtOrUrl(reciter.audioFormat, reciter.sourceUrl)

        val explicitLow = reciter.lowQualityUrl.takeIf { isUsableDownloadUrl(it) }
        val explicitMed = reciter.mediumQualityUrl.takeIf { isUsableDownloadUrl(it) }
        val explicitHigh = reciter.highQualityUrl.takeIf { isUsableDownloadUrl(it) }

        val hasAnyExplicit = explicitLow != null || explicitMed != null || explicitHigh != null
        val primaryBitrate = reciter.bitrate.toInt().takeIf { it > 0 } ?: 128

        // 1. LOW (32–48 kbps)
        if (explicitLow != null) {
            val url = applySurahTemplate(explicitLow, safeSurah)
            val br = reciter.lowBitrate.takeIf { it in 16..64 } ?: AudioQuality.LOW.defaultBitrateKbps
            list.add(
                AudioQualityVariant(
                    quality = AudioQuality.LOW,
                    url = url,
                    candidateUrls = listOf(url),
                    bitrateKbps = br,
                    estimatedSizeBytes = estimateDurationBytes(estimatedDurationSec, br),
                    format = AudioFormat.fromExtOrUrl(reciter.audioFormat, url),
                    verified = reciter.verified,
                    isTemplate = explicitLow.contains("{surah")
                )
            )
        } else if (!hasAnyExplicit && primaryBitrate <= 55) {
            val candidates = AudioUrlResolver.resolveSurahUrlCandidates(reciter.id, safeSurah, reciter.sourceUrl)
                .filter { isUsableDownloadUrl(it) }
            if (candidates.isNotEmpty()) {
                list.add(
                    AudioQualityVariant(
                        quality = AudioQuality.LOW,
                        url = candidates.first(),
                        candidateUrls = candidates,
                        bitrateKbps = primaryBitrate,
                        estimatedSizeBytes = estimateDurationBytes(estimatedDurationSec, primaryBitrate),
                        format = AudioFormat.fromExtOrUrl(reciter.audioFormat, candidates.first()),
                        verified = reciter.verified
                    )
                )
            }
        }

        // 2. MEDIUM (64–96 kbps)
        if (explicitMed != null) {
            val url = applySurahTemplate(explicitMed, safeSurah)
            val br = reciter.mediumBitrate.takeIf { it in 48..112 } ?: AudioQuality.MEDIUM.defaultBitrateKbps
            list.add(
                AudioQualityVariant(
                    quality = AudioQuality.MEDIUM,
                    url = url,
                    candidateUrls = listOf(url),
                    bitrateKbps = br,
                    estimatedSizeBytes = estimateDurationBytes(estimatedDurationSec, br),
                    format = AudioFormat.fromExtOrUrl(reciter.audioFormat, url),
                    verified = reciter.verified,
                    isTemplate = explicitMed.contains("{surah")
                )
            )
        } else if (reciter.id in verifiedIslamicNetwork64Editions && primaryBitrate >= 64) {
            val url64 = "$ISLAMIC_NETWORK_64_BASE/${reciter.id}/$safeSurah.mp3"
            list.add(
                AudioQualityVariant(
                    quality = AudioQuality.MEDIUM,
                    url = url64,
                    candidateUrls = listOf(url64),
                    bitrateKbps = 64,
                    estimatedSizeBytes = estimateDurationBytes(estimatedDurationSec, 64),
                    format = AudioFormat.MP3,
                    verified = true
                )
            )
        } else if (!hasAnyExplicit && primaryBitrate in 56..104) {
            val candidates = AudioUrlResolver.resolveSurahUrlCandidates(reciter.id, safeSurah, reciter.sourceUrl)
                .filter { isUsableDownloadUrl(it) }
            if (candidates.isNotEmpty()) {
                list.add(
                    AudioQualityVariant(
                        quality = AudioQuality.MEDIUM,
                        url = candidates.first(),
                        candidateUrls = candidates,
                        bitrateKbps = primaryBitrate,
                        estimatedSizeBytes = estimateDurationBytes(estimatedDurationSec, primaryBitrate),
                        format = AudioFormat.fromExtOrUrl(reciter.audioFormat, candidates.first()),
                        verified = reciter.verified
                    )
                )
            }
        }

        // 3. HIGH (128–192+ kbps)
        if (explicitHigh != null) {
            val url = applySurahTemplate(explicitHigh, safeSurah)
            val br = reciter.highBitrate.takeIf { it in 96..320 } ?: AudioQuality.HIGH.defaultBitrateKbps
            list.add(
                AudioQualityVariant(
                    quality = AudioQuality.HIGH,
                    url = url,
                    candidateUrls = listOf(url),
                    bitrateKbps = br,
                    estimatedSizeBytes = estimateDurationBytes(estimatedDurationSec, br),
                    format = AudioFormat.fromExtOrUrl(reciter.audioFormat, url),
                    verified = reciter.verified,
                    isTemplate = explicitHigh.contains("{surah")
                )
            )
        } else if (!hasAnyExplicit && primaryBitrate >= 105) {
            // Do NOT include the 64 kbps fallback inside HIGH candidates — keep HIGH genuine!
            val primaryCandidates = AudioUrlResolver.resolveSurahUrlCandidates(reciter.id, safeSurah, reciter.sourceUrl)
                .filter { isUsableDownloadUrl(it) && !it.contains("/audio-surah/64/") }
                .ifEmpty {
                    listOf("$ISLAMIC_NETWORK_128_BASE/${reciter.id}/$safeSurah.mp3")
                        .takeIf { reciter.id in verifiedIslamicNetwork64Editions }
                        .orEmpty()
                }
            if (primaryCandidates.isNotEmpty()) {
                list.add(
                    AudioQualityVariant(
                        quality = AudioQuality.HIGH,
                        url = primaryCandidates.first(),
                        candidateUrls = primaryCandidates,
                        bitrateKbps = primaryBitrate,
                        estimatedSizeBytes = estimateDurationBytes(estimatedDurationSec, primaryBitrate),
                        format = baseFormat,
                        verified = reciter.verified
                    )
                )
            }
        }

        return list.sortedBy { it.quality.ordinal }
    }

    /**
     * Returns ONLY genuine available quality variants for a recorded/downloadable radio episode.
     * Live broadcast URLs always return an empty list.
     */
    fun getAvailableVariantsForEpisode(episode: RadioEpisodeDoc): List<AudioQualityVariant> {
        if (!episode.downloadAllowed || !episode.licenseVerified || !episode.published) return emptyList()
        val list = mutableListOf<AudioQualityVariant>()
        val fmt = AudioFormat.fromExtOrUrl(episode.audioFormat, episode.audioUrl)

        val lowUrl = episode.lowQualityUrl.takeIf { isUsableDownloadUrl(it) }
        val medUrl = episode.mediumQualityUrl.takeIf { isUsableDownloadUrl(it) }
        val highUrl = episode.highQualityUrl.takeIf { isUsableDownloadUrl(it) }

        if (lowUrl != null) {
            val br = episode.lowBitrate.toInt().takeIf { it in 16..64 } ?: AudioQuality.LOW.defaultBitrateKbps
            val est = episode.lowSizeBytes.takeIf { it > 0L }
                ?: estimateDurationBytes(episode.durationSec, br)
            list.add(
                AudioQualityVariant(
                    quality = AudioQuality.LOW,
                    url = lowUrl,
                    candidateUrls = listOf(lowUrl),
                    bitrateKbps = br,
                    estimatedSizeBytes = est,
                    format = AudioFormat.fromExtOrUrl(episode.audioFormat, lowUrl),
                    verified = episode.licenseVerified
                )
            )
        }
        if (medUrl != null) {
            val br = episode.mediumBitrate.toInt().takeIf { it in 48..112 } ?: AudioQuality.MEDIUM.defaultBitrateKbps
            val est = episode.mediumSizeBytes.takeIf { it > 0L }
                ?: estimateDurationBytes(episode.durationSec, br)
            list.add(
                AudioQualityVariant(
                    quality = AudioQuality.MEDIUM,
                    url = medUrl,
                    candidateUrls = listOf(medUrl),
                    bitrateKbps = br,
                    estimatedSizeBytes = est,
                    format = AudioFormat.fromExtOrUrl(episode.audioFormat, medUrl),
                    verified = episode.licenseVerified
                )
            )
        }
        if (highUrl != null) {
            val br = episode.highBitrate.toInt().takeIf { it in 96..320 } ?: AudioQuality.HIGH.defaultBitrateKbps
            val est = episode.highSizeBytes.takeIf { it > 0L }
                ?: estimateDurationBytes(episode.durationSec, br)
            list.add(
                AudioQualityVariant(
                    quality = AudioQuality.HIGH,
                    url = highUrl,
                    candidateUrls = listOf(highUrl),
                    bitrateKbps = br,
                    estimatedSizeBytes = est,
                    format = AudioFormat.fromExtOrUrl(episode.audioFormat, highUrl),
                    verified = episode.licenseVerified
                )
            )
        }

        // Fallback when admin only provided the single original `audioUrl` (never invent extra qualities)
        if (list.isEmpty() && isUsableDownloadUrl(episode.audioUrl)) {
            val normalizedUrl = AudioUrlResolver.normalizeHttpsStreamUrl(episode.audioUrl)!!
            // If it maps cleanly to a verified Islamic Network reciter surah, offer real 64 & 128 kbps
            if (episode.reciterEdition in verifiedIslamicNetwork64Editions && episode.surahNumber in 1L..114L) {
                val surahNum = episode.surahNumber.toInt()
                val url64 = "$ISLAMIC_NETWORK_64_BASE/${episode.reciterEdition}/$surahNum.mp3"
                val url128 = normalizedUrl
                list.add(
                    AudioQualityVariant(
                        quality = AudioQuality.MEDIUM,
                        url = url64,
                        candidateUrls = listOf(url64),
                        bitrateKbps = 64,
                        estimatedSizeBytes = if (episode.estimatedSizeBytes > 0L) (episode.estimatedSizeBytes * 0.5).toLong()
                        else estimateDurationBytes(episode.durationSec, 64),
                        format = AudioFormat.MP3,
                        verified = true
                    )
                )
                list.add(
                    AudioQualityVariant(
                        quality = AudioQuality.HIGH,
                        url = url128,
                        candidateUrls = listOf(url128),
                        bitrateKbps = 128,
                        estimatedSizeBytes = episode.estimatedSizeBytes.takeIf { it > 0L }
                            ?: estimateDurationBytes(episode.durationSec, 128),
                        format = fmt,
                        verified = episode.licenseVerified
                    )
                )
            } else {
                // Single real source only — infer bitrate strictly from known fields, never fake HIGH
                val inferredBitrate = when {
                    episode.highBitrate > 0L -> episode.highBitrate.toInt()
                    episode.mediumBitrate > 0L -> episode.mediumBitrate.toInt()
                    episode.lowBitrate > 0L -> episode.lowBitrate.toInt()
                    episode.durationSec > 0L && episode.estimatedSizeBytes > 0L ->
                        ((episode.estimatedSizeBytes * 8L) / (episode.durationSec * 1000L)).toInt().coerceIn(32, 320)
                    else -> AudioQuality.MEDIUM.defaultBitrateKbps
                }
                val q = AudioQuality.classifyBitrate(inferredBitrate)
                list.add(
                    AudioQualityVariant(
                        quality = q,
                        url = normalizedUrl,
                        candidateUrls = listOf(normalizedUrl),
                        bitrateKbps = inferredBitrate,
                        estimatedSizeBytes = episode.estimatedSizeBytes.takeIf { it > 0L }
                            ?: estimateDurationBytes(episode.durationSec, inferredBitrate),
                        format = fmt,
                        verified = episode.licenseVerified
                    )
                )
            }
        }

        return list.sortedBy { it.quality.ordinal }
    }

    /** Chooses preferred variant if genuinely available, else closest available without faking. */
    fun pickPreferredVariant(
        available: List<AudioQualityVariant>,
        preferred: AudioQuality
    ): AudioQualityVariant? {
        if (available.isEmpty()) return null
        available.firstOrNull { it.quality == preferred }?.let { return it }
        return available.minByOrNull { kotlin.math.abs(it.quality.ordinal - preferred.ordinal) }
    }

    fun checkNetworkPolicy(
        isOnline: Boolean,
        isWifi: Boolean,
        settings: DownloadSettingsState
    ): NetworkCheckOutcome {
        if (!isOnline) return NetworkCheckOutcome.OFFLINE
        val s = settings.normalized()
        if (s.wifiOnly && !isWifi) return NetworkCheckOutcome.WIFI_REQUIRED
        if (!s.allowMobileData && !isWifi) return NetworkCheckOutcome.MOBILE_DATA_DISABLED
        return NetworkCheckOutcome.ALLOWED
    }

    fun shouldWarnLargeFile(estimatedBytes: Long, settings: DownloadSettingsState): Boolean {
        if (estimatedBytes <= 0L) return false
        return estimatedBytes >= settings.normalized().warnLargeFileBytes
    }

    fun formatSpeed(bytesPerSec: Long, isArabic: Boolean): String {
        if (bytesPerSec <= 0L) return ""
        val kb = bytesPerSec / 1024.0
        return if (kb < 1024.0) {
            if (isArabic) "%.0f ك.ب/ث".format(Locale.US, kb) else "%.0f KB/s".format(Locale.US, kb)
        } else {
            val mb = kb / 1024.0
            if (isArabic) "%.1f م.ب/ث".format(Locale.US, mb) else "%.1f MB/s".format(Locale.US, mb)
        }
    }

    fun formatRemainingBytes(totalBytes: Long, downloadedBytes: Long, isArabic: Boolean): String {
        if (totalBytes <= 0L) return ""
        val rem = (totalBytes - downloadedBytes).coerceAtLeast(0L)
        if (rem == 0L) return ""
        val sizeStr = AudioUrlResolver.formatBytes(rem)
        return if (isArabic) "المتبقي $sizeStr" else "$sizeStr left"
    }
}

@Keep
data class DownloadStatsSnapshot(
    val totalDownloads: Int = 0,
    val lowCount: Int = 0,
    val mediumCount: Int = 0,
    val highCount: Int = 0,
    val totalBytes: Long = 0L,
    val bySource: Map<String, Int> = emptyMap(),
    val updatedAtMs: Long = 0L
)

/**
 * Persistent local download statistics tracker (zero-PII, stored in `filesDir/download_stats.json`).
 * Tracks total completed downloads, counts by quality (low/medium/high), bytes, and counts by source.
 */
object DownloadStatsStore {
    private const val FILE_NAME = "download_stats.json"
    private val lock = Any()
    @Volatile
    private var statsFile: File? = null

    private val _stats = MutableStateFlow(DownloadStatsSnapshot())
    val stats: StateFlow<DownloadStatsSnapshot> = _stats.asStateFlow()

    fun init(context: android.content.Context) {
        val target = File(context.applicationContext.filesDir, FILE_NAME)
        synchronized(lock) {
            if (statsFile?.absolutePath == target.absolutePath) return
            statsFile = target
            _stats.value = readFromDiskLocked(target)
        }
    }

    internal fun initForTest(file: File) {
        synchronized(lock) {
            statsFile = file
            _stats.value = readFromDiskLocked(file)
        }
    }

    fun recordCompleted(
        qualityKey: String,
        sourceKey: String,
        sizeBytes: Long,
        nowMs: Long = System.currentTimeMillis()
    ) {
        val q = AudioQuality.fromKeyOrDefault(qualityKey, AudioQuality.MEDIUM)
        val cleanSource = sourceKey.trim().ifBlank { "unknown" }.take(64)
        synchronized(lock) {
            val cur = _stats.value
            val updatedBySource = cur.bySource.toMutableMap()
            updatedBySource[cleanSource] = (updatedBySource[cleanSource] ?: 0) + 1
            val next = cur.copy(
                totalDownloads = cur.totalDownloads + 1,
                lowCount = cur.lowCount + if (q == AudioQuality.LOW) 1 else 0,
                mediumCount = cur.mediumCount + if (q == AudioQuality.MEDIUM) 1 else 0,
                highCount = cur.highCount + if (q == AudioQuality.HIGH) 1 else 0,
                totalBytes = cur.totalBytes + sizeBytes.coerceAtLeast(0L),
                bySource = updatedBySource,
                updatedAtMs = nowMs
            )
            _stats.value = next
            statsFile?.let { writeToDiskLocked(it, next) }
        }
    }

    fun reset() {
        synchronized(lock) {
            val empty = DownloadStatsSnapshot()
            _stats.value = empty
            statsFile?.let { if (it.exists()) it.delete() }
        }
    }

    private fun readFromDiskLocked(file: File): DownloadStatsSnapshot = runCatching {
        if (!file.exists()) return DownloadStatsSnapshot()
        val o = JSONObject(file.readText())
        val bySrcObj = o.optJSONObject("bySource")
        val bySrc = linkedMapOf<String, Int>()
        if (bySrcObj != null) {
            val keys = bySrcObj.keys()
            while (keys.hasNext()) {
                val k = keys.next()
                bySrc[k] = bySrcObj.optInt(k, 0)
            }
        }
        DownloadStatsSnapshot(
            totalDownloads = o.optInt("totalDownloads", 0),
            lowCount = o.optInt("lowCount", 0),
            mediumCount = o.optInt("mediumCount", 0),
            highCount = o.optInt("highCount", 0),
            totalBytes = o.optLong("totalBytes", 0L),
            bySource = bySrc,
            updatedAtMs = o.optLong("updatedAtMs", 0L)
        )
    }.getOrDefault(DownloadStatsSnapshot())

    private fun writeToDiskLocked(file: File, snap: DownloadStatsSnapshot) {
        runCatching {
            file.parentFile?.mkdirs()
            val bySrcObj = JSONObject()
            snap.bySource.forEach { (k, v) -> bySrcObj.put(k, v) }
            val o = JSONObject().apply {
                put("totalDownloads", snap.totalDownloads)
                put("lowCount", snap.lowCount)
                put("mediumCount", snap.mediumCount)
                put("highCount", snap.highCount)
                put("totalBytes", snap.totalBytes)
                put("bySource", bySrcObj)
                put("updatedAtMs", snap.updatedAtMs)
            }
            file.writeText(o.toString())
        }
    }
}
