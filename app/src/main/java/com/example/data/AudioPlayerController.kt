package com.example.data

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.media.MediaPlayer
import android.media.PlaybackParams
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import com.example.model.AudioQueueItem
import com.example.model.AudioRepeatMode
import com.example.model.AudioUrlResolver
import com.example.model.OfflineRadioTrack
import com.example.model.QuranRadioStation
import com.example.model.RadioEpisodeDoc
import com.example.model.RadioStationDoc
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.concurrent.atomic.AtomicInteger

data class AudioDiagnosticEntry(
    val timestampMs: Long = System.currentTimeMillis(),
    val stage: String,
    val url: String = "",
    val detail: String = ""
)

object AudioDiagnosticLog {
    private const val MAX_ENTRIES = 60
    private val _entries = MutableStateFlow<List<AudioDiagnosticEntry>>(emptyList())
    val entries: StateFlow<List<AudioDiagnosticEntry>> = _entries.asStateFlow()

    fun record(stage: String, url: String = "", detail: String = "") {
        val entry = AudioDiagnosticEntry(
            timestampMs = System.currentTimeMillis(),
            stage = stage,
            url = url,
            detail = detail
        )
        _entries.update { cur -> (listOf(entry) + cur).take(MAX_ENTRIES) }
        runCatching { android.util.Log.d("NoorAudio", "[$stage] $detail ${if (url.isNotBlank()) "($url)" else ""}") }
    }

    fun clear() {
        _entries.value = emptyList()
    }
}

data class AudioPlayerState(
    val isVisible: Boolean = false,
    val isPlaying: Boolean = false,
    val isBuffering: Boolean = false,
    val isPlayingOffline: Boolean = false,
    val isLiveRadio: Boolean = false,
    val isOfflineRadioPlaylist: Boolean = false,
    val radioStationId: String? = null,
    val radioStationName: String = "",
    val radioEpisodeId: String? = null,
    val radioAyahInfo: String = "",
    val title: String = "",
    val subtitle: String = "",
    val riwayah: String = "حفص عن عاصم",
    val surahNumber: Int = 1,
    val ayahNumber: Int? = null,
    val globalAyahNumber: Int? = null,
    val reciterEdition: String = "ar.alafasy",
    val sourceUrlTemplate: String = "",
    val positionMs: Int = 0,
    val durationMs: Int = 0,
    val playbackSpeed: Float = 1.0f,
    val volume: Float = 1.0f,
    val repeatMode: AudioRepeatMode = AudioRepeatMode.NONE,
    val sleepTimerMinutesLeft: Int = 0,
    val queue: List<AudioQueueItem> = emptyList(),
    val queueIndex: Int = -1,
    val downloadedSurahs: Set<String> = emptySet(),
    val downloadedFiles: List<DownloadedAudioInfo> = emptyList(),
    val downloadingSurahKey: String? = null,
    val liveStreamTimedOut: Boolean = false,
    val errorMessage: String? = null,
    val rangeLoop: com.example.model.AyahRangeLoopState = com.example.model.AyahRangeLoopState()
)

class AudioPlayerController(
    private val context: Context,
    private val scope: CoroutineScope
) {
    val downloadManager = QuranAudioDownloadManager(context, scope)
    val downloadState: StateFlow<DownloadManagerState> = downloadManager.state

    private val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
    private var focusRequest: AudioFocusRequest? = null
    private var resumeOnFocusGain = false

    private var mediaPlayer: MediaPlayer? = null
    private var prepareJob: Job? = null
    private var progressJob: Job? = null
    private var sleepTimerJob: Job? = null
    private var liveTimeoutJob: Job? = null
    private val playbackGeneration = AtomicInteger(0)
    private var lastPlaybackRequest: (() -> Unit)? = null
    private var radioPlaylist: List<QuranRadioStation> = emptyList()
    private var currentRadioIndex: Int = -1
    private var lastRadioIsArabic: Boolean = true
    private var offlineRadioTracks: List<OfflineRadioTrack> = emptyList()
    private var currentOfflineRadioIndex: Int = -1

    private val _state = MutableStateFlow(AudioPlayerState())
    val state: StateFlow<AudioPlayerState> = _state.asStateFlow()

    var onSurahFinished: ((Int) -> Unit)? = null
    var onSavePosition: ((surahNumber: Int, title: String, ayahNumber: Int, reciterEdition: String, positionMs: Int) -> Unit)? = null
    var onSaveRadioResume: ((stationId: String, episodeId: String, positionMs: Long) -> Unit)? = null
    var onSwitchToOfflineRadio: (() -> Unit)? = null

    init {
        scope.launch {
            downloadManager.state.collect { dl ->
                _state.update {
                    it.copy(
                        downloadedSurahs = dl.completedKeys,
                        downloadedFiles = dl.downloadedFiles,
                        downloadingSurahKey = dl.activeKey
                    )
                }
            }
        }
        bindServiceCallbacks()
    }

    private fun bindServiceCallbacks() {
        QuranAudioService.onTogglePlayPause = { togglePlayPause() }
        QuranAudioService.onNextTrack = { playNext() }
        QuranAudioService.onPrevTrack = { playPrevious() }
        QuranAudioService.onSeekTo = { posMs -> seekTo(posMs.toInt()) }
        QuranAudioService.onStopPlayback = { dismiss() }
    }

    private fun pushServiceNotification() {
        val s = _state.value
        if (!s.isVisible) return
        val subtitleWithInfo = buildString {
            append(s.subtitle)
            if (s.radioStationName.isNotBlank() && s.isOfflineRadioPlaylist) {
                append(" • ")
                append(s.radioStationName)
            } else if (s.riwayah.isNotBlank()) {
                append(" • ")
                append(s.riwayah)
            }
            if (s.radioAyahInfo.isNotBlank()) {
                append(" (آيات ")
                append(s.radioAyahInfo)
                append(")")
            }
        }
        QuranAudioService.sync(
            context,
            AudioNotificationSnapshot(
                title = s.title,
                subtitle = subtitleWithInfo,
                isPlaying = s.isPlaying,
                isOffline = s.isPlayingOffline,
                positionMs = s.positionMs.toLong(),
                durationMs = s.durationMs.toLong(),
                playbackSpeed = s.playbackSpeed,
                isLiveRadio = s.isLiveRadio
            )
        )
    }

    fun playSurah(
        surahNumber: Int,
        surahTitle: String,
        reciterEdition: String,
        reciterName: String,
        startPositionMs: Int = 0,
        riwayah: String = "حفص عن عاصم",
        customSourceUrl: String = "",
        keepQueue: Boolean = false
    ) {
        val hasLocal = downloadManager.hasCompleteLocalFile(reciterEdition, surahNumber)
        val localFile = downloadManager.getLocalFile(reciterEdition, surahNumber)
        val candidates = if (hasLocal) {
            listOf(localFile.absolutePath)
        } else {
            AudioUrlResolver.resolveSurahUrlCandidates(reciterEdition, surahNumber, customSourceUrl)
        }
        val queueItem = AudioQueueItem(
            surahNumber = surahNumber,
            surahTitleAr = surahTitle,
            surahTitleEn = surahTitle,
            reciterEdition = reciterEdition,
            reciterNameAr = reciterName,
            reciterNameEn = reciterName,
            riwayah = riwayah,
            sourceUrlTemplate = customSourceUrl
        )
        if (!keepQueue) {
            _state.update { it.copy(queue = listOf(queueItem), queueIndex = 0) }
        }
        startPlayback(
            source = candidates.first(),
            fallbackSources = candidates.drop(1),
            isLocal = hasLocal,
            isLiveRadio = false,
            radioStationId = null,
            title = surahTitle,
            subtitle = reciterName,
            riwayah = riwayah,
            surahNumber = surahNumber,
            ayahNumber = null,
            globalAyahNumber = null,
            reciterEdition = reciterEdition,
            sourceUrlTemplate = customSourceUrl,
            startPositionMs = startPositionMs
        )
    }

    fun playRadioStation(station: QuranRadioStation, allStations: List<QuranRadioStation> = listOf(station), isArabic: Boolean = true) {
        val streamUrl = AudioUrlResolver.normalizeHttpsStreamUrl(station.streamUrl) ?: return
        offlineRadioTracks = emptyList()
        currentOfflineRadioIndex = -1
        radioPlaylist = allStations
        currentRadioIndex = allStations.indexOfFirst { it.id == station.id }.coerceAtLeast(0)
        lastRadioIsArabic = isArabic
        _state.update {
            it.copy(
                isOfflineRadioPlaylist = false,
                radioStationName = if (isArabic) station.nameAr else station.nameEn,
                radioEpisodeId = null,
                radioAyahInfo = ""
            )
        }
        val backupStreams = AudioUrlResolver.resolveBackupRadioUrls(streamUrl)
        startPlayback(
            source = streamUrl,
            fallbackSources = backupStreams,
            isLocal = false,
            isLiveRadio = true,
            radioStationId = station.id,
            title = if (isArabic) station.nameAr else station.nameEn,
            subtitle = if (isArabic) "إذاعة مباشرة ٢٤/٧" else "Live Radio 24/7",
            riwayah = if (isArabic) "بث مباشر" else "LIVE",
            surahNumber = 0,
            ayahNumber = null,
            globalAyahNumber = null,
            reciterEdition = "radio",
            sourceUrlTemplate = "",
            startPositionMs = 0
        )
    }

    /**
     * Plays downloaded local episodes as a continuous looping offline radio playlist.
     * Works 100% offline with zero network calls and persists resume position per station.
     */
    fun playOfflineRadioPlaylist(
        tracks: List<OfflineRadioTrack>,
        startIndex: Int = 0,
        startPositionMs: Int = 0,
        isArabic: Boolean = true
    ) {
        if (tracks.isEmpty()) return
        val safeIdx = startIndex.coerceIn(0, tracks.lastIndex)
        val track = tracks[safeIdx]
        offlineRadioTracks = tracks
        currentOfflineRadioIndex = safeIdx
        lastRadioIsArabic = isArabic
        val reciterLabel = if (isArabic) track.reciterNameAr.ifBlank { track.reciterNameEn } else track.reciterNameEn.ifBlank { track.reciterNameAr }
        val stationLabel = if (isArabic) track.stationNameAr else track.stationNameEn
        val queueItems = tracks.map { t ->
            AudioQueueItem(
                surahNumber = t.surahNumber,
                surahTitleAr = t.titleAr,
                surahTitleEn = t.titleEn,
                reciterEdition = "offline_radio_${t.stationId}",
                reciterNameAr = t.reciterNameAr,
                reciterNameEn = t.reciterNameEn,
                riwayah = if (isArabic) "إذاعة دون إنترنت" else "Offline Radio"
            )
        }
        _state.update {
            it.copy(
                queue = queueItems,
                queueIndex = safeIdx,
                isOfflineRadioPlaylist = true,
                radioStationName = stationLabel,
                radioEpisodeId = track.episodeId,
                radioAyahInfo = track.ayahInfo
            )
        }
        onSaveRadioResume?.invoke(track.stationId, track.episodeId, startPositionMs.coerceAtLeast(0).toLong())
        startPlayback(
            source = track.localFilePath,
            fallbackSources = emptyList(),
            isLocal = true,
            isLiveRadio = false,
            radioStationId = track.stationId,
            title = if (isArabic) track.titleAr else track.titleEn,
            subtitle = reciterLabel.ifBlank { stationLabel },
            riwayah = if (isArabic) "قائمة إذاعية محلية" else "Offline Radio",
            surahNumber = track.surahNumber,
            ayahNumber = null,
            globalAyahNumber = null,
            reciterEdition = "offline_radio_${track.stationId}",
            sourceUrlTemplate = "",
            startPositionMs = startPositionMs
        )
    }

    /** Streams a single radio episode online (when user taps play before downloading). */
    fun playRadioEpisodeStream(
        episode: RadioEpisodeDoc,
        station: RadioStationDoc,
        isArabic: Boolean = true
    ) {
        val url = AudioUrlResolver.normalizeHttpsStreamUrl(episode.audioUrl) ?: return
        offlineRadioTracks = emptyList()
        currentOfflineRadioIndex = -1
        val stationLabel = if (isArabic) station.nameAr else station.nameEn
        val reciterLabel = if (isArabic) episode.reciterNameAr.ifBlank { episode.reciterNameEn } else episode.reciterNameEn.ifBlank { episode.reciterNameAr }
        _state.update {
            it.copy(
                isOfflineRadioPlaylist = false,
                radioStationName = stationLabel,
                radioEpisodeId = episode.id,
                radioAyahInfo = episode.ayahInfo
            )
        }
        startPlayback(
            source = url,
            fallbackSources = emptyList(),
            isLocal = false,
            isLiveRadio = false,
            radioStationId = station.id,
            title = if (isArabic) episode.titleAr else episode.titleEn,
            subtitle = reciterLabel.ifBlank { stationLabel },
            riwayah = if (isArabic) "بث عبر الإنترنت" else "Streaming",
            surahNumber = episode.surahNumber.toInt(),
            ayahNumber = null,
            globalAyahNumber = null,
            reciterEdition = episode.reciterEdition.ifBlank { "radio_ep" },
            sourceUrlTemplate = "",
            startPositionMs = 0
        )
    }

    fun playQueue(items: List<AudioQueueItem>, startIndex: Int = 0, startPositionMs: Int = 0) {
        if (items.isEmpty()) return
        val safeIdx = startIndex.coerceIn(0, items.lastIndex)
        val item = items[safeIdx]
        _state.update { it.copy(queue = items, queueIndex = safeIdx) }
        if (item.globalAyahNumber != null && item.ayahNumber != null) {
            playAyah(
                surahNumber = item.surahNumber,
                surahTitle = item.surahTitleAr,
                ayahNumber = item.ayahNumber,
                globalAyahNumber = item.globalAyahNumber,
                reciterEdition = item.reciterEdition,
                reciterName = item.reciterNameAr,
                keepQueue = true
            )
        } else {
            playSurah(
                surahNumber = item.surahNumber,
                surahTitle = item.surahTitleAr,
                reciterEdition = item.reciterEdition,
                reciterName = item.reciterNameAr,
                startPositionMs = startPositionMs,
                riwayah = item.riwayah,
                customSourceUrl = item.sourceUrlTemplate,
                keepQueue = true
            )
        }
    }

    fun addToQueue(item: AudioQueueItem) {
        _state.update { cur ->
            val exists = cur.queue.any { it.surahNumber == item.surahNumber && it.reciterEdition == item.reciterEdition && it.ayahNumber == item.ayahNumber }
            if (exists) cur else {
                val nextQueue = cur.queue + item
                cur.copy(queue = nextQueue, queueIndex = if (cur.queueIndex < 0) 0 else cur.queueIndex)
            }
        }
    }

    fun removeFromQueue(index: Int) {
        _state.update { cur ->
            if (index !in cur.queue.indices) return@update cur
            val next = cur.queue.toMutableList().apply { removeAt(index) }
            val newIdx = when {
                next.isEmpty() -> -1
                index < cur.queueIndex -> cur.queueIndex - 1
                index == cur.queueIndex -> cur.queueIndex.coerceAtMost(next.lastIndex)
                else -> cur.queueIndex
            }
            cur.copy(queue = next, queueIndex = newIdx)
        }
    }

    fun playQueueIndex(index: Int) {
        val cur = _state.value
        if (index in cur.queue.indices) {
            playQueue(cur.queue, index)
        }
    }

    fun clearQueue() {
        _state.update { cur ->
            val currentItem = cur.queue.getOrNull(cur.queueIndex)
            if (currentItem != null) {
                cur.copy(queue = listOf(currentItem), queueIndex = 0)
            } else {
                cur.copy(queue = emptyList(), queueIndex = -1)
            }
        }
    }

    fun playNext() {
        val cur = _state.value
        if (cur.isOfflineRadioPlaylist && offlineRadioTracks.isNotEmpty()) {
            val nextIdx = (currentOfflineRadioIndex + 1) % offlineRadioTracks.size
            playOfflineRadioPlaylist(offlineRadioTracks, nextIdx, startPositionMs = 0, isArabic = lastRadioIsArabic)
            return
        }
        if (cur.isLiveRadio && radioPlaylist.isNotEmpty()) {
            val nextIdx = (currentRadioIndex + 1) % radioPlaylist.size
            playRadioStation(radioPlaylist[nextIdx], radioPlaylist, lastRadioIsArabic)
            return
        }
        if (cur.queue.size > 1 && cur.queueIndex >= 0) {
            val nextIdx = cur.queueIndex + 1
            if (nextIdx < cur.queue.size) {
                playQueue(cur.queue, nextIdx)
                return
            } else if (cur.repeatMode == AudioRepeatMode.REPEAT_QUEUE) {
                playQueue(cur.queue, 0)
                return
            }
        }
        if (cur.surahNumber < 114) {
            onSurahFinished?.invoke(cur.surahNumber + 1)
        }
    }

    fun playPrevious() {
        val cur = _state.value
        if (cur.isOfflineRadioPlaylist && offlineRadioTracks.isNotEmpty()) {
            if (cur.positionMs > 4_000) {
                seekTo(0)
                return
            }
            val prevIdx = if (currentOfflineRadioIndex <= 0) offlineRadioTracks.lastIndex else currentOfflineRadioIndex - 1
            playOfflineRadioPlaylist(offlineRadioTracks, prevIdx, startPositionMs = 0, isArabic = lastRadioIsArabic)
            return
        }
        if (cur.isLiveRadio && radioPlaylist.isNotEmpty()) {
            val prevIdx = if (currentRadioIndex <= 0) radioPlaylist.lastIndex else currentRadioIndex - 1
            playRadioStation(radioPlaylist[prevIdx], radioPlaylist, lastRadioIsArabic)
            return
        }
        if (cur.positionMs > 4_000) {
            seekTo(0)
            return
        }
        if (cur.queue.size > 1 && cur.queueIndex > 0) {
            playQueue(cur.queue, cur.queueIndex - 1)
            return
        }
        if (cur.surahNumber > 1) {
            onSurahFinished?.invoke(cur.surahNumber - 1)
        }
    }

    /**
     * Plays a contiguous range of ayahs (e.g. for Hifz memorization) and loops either
     * a fixed repeat count or infinitely (repeatLimit == 0).
     */
    fun playAyahRangeLoop(
        ayahs: List<com.example.model.AyahDetail>,
        fromAyah: Int,
        toAyah: Int,
        repeatLimit: Int, // 0 = unlimited
        reciterEdition: String,
        reciterName: String
    ) {
        val lo = minOf(fromAyah, toAyah).coerceAtLeast(1)
        val hi = maxOf(fromAyah, toAyah)
        val slice = ayahs.filter { it.numberInSurah in lo..hi }.sortedBy { it.numberInSurah }
        if (slice.isEmpty()) return
        val items = slice.map { a ->
            AudioQueueItem(
                surahNumber = a.surahNumber,
                surahTitleAr = "${a.surahNameAr} • ${a.numberInSurah}",
                surahTitleEn = "${a.surahNameEn} • ${a.numberInSurah}",
                reciterEdition = reciterEdition,
                reciterNameAr = reciterName,
                reciterNameEn = reciterName,
                ayahNumber = a.numberInSurah,
                globalAyahNumber = a.globalNumber
            )
        }
        val first = slice.first()
        _state.update {
            it.copy(
                repeatMode = AudioRepeatMode.NONE,
                rangeLoop = com.example.model.AyahRangeLoopState(
                    enabled = true,
                    surahNumber = first.surahNumber,
                    fromAyah = lo,
                    toAyah = hi,
                    repeatLimit = repeatLimit.coerceAtLeast(0),
                    currentRepeat = 1
                )
            )
        }
        playQueue(items, startIndex = 0)
    }

    fun stopAyahRangeLoop() {
        _state.update { it.copy(rangeLoop = com.example.model.AyahRangeLoopState()) }
    }

    fun playAyah(
        surahNumber: Int,
        surahTitle: String,
        ayahNumber: Int,
        globalAyahNumber: Int,
        reciterEdition: String,
        reciterName: String,
        keepQueue: Boolean = false
    ) {
        val url = AudioUrlResolver.resolveAyahUrl(reciterEdition, globalAyahNumber)
        if (!keepQueue) {
            val item = AudioQueueItem(
                surahNumber = surahNumber,
                surahTitleAr = "$surahTitle • $ayahNumber",
                surahTitleEn = "$surahTitle • $ayahNumber",
                reciterEdition = reciterEdition,
                reciterNameAr = reciterName,
                reciterNameEn = reciterName,
                ayahNumber = ayahNumber,
                globalAyahNumber = globalAyahNumber
            )
            _state.update { it.copy(queue = listOf(item), queueIndex = 0) }
        }
        startPlayback(
            source = url,
            fallbackSources = emptyList(),
            isLocal = false,
            isLiveRadio = false,
            radioStationId = null,
            title = "$surahTitle • $ayahNumber",
            subtitle = reciterName,
            riwayah = "حفص عن عاصم",
            surahNumber = surahNumber,
            ayahNumber = ayahNumber,
            globalAyahNumber = globalAyahNumber,
            reciterEdition = reciterEdition,
            sourceUrlTemplate = "",
            startPositionMs = 0
        )
    }

    fun retryLastPlayback() {
        val retryAction = lastPlaybackRequest ?: return
        AudioDiagnosticLog.record("RETRY", _state.value.title, "User triggered retry")
        retryAction()
    }

    private fun startPlayback(
        source: String,
        fallbackSources: List<String>,
        isLocal: Boolean,
        isLiveRadio: Boolean,
        radioStationId: String?,
        title: String,
        subtitle: String,
        riwayah: String,
        surahNumber: Int,
        ayahNumber: Int?,
        globalAyahNumber: Int?,
        reciterEdition: String,
        sourceUrlTemplate: String,
        startPositionMs: Int = 0
    ) {
        lastPlaybackRequest = {
            startPlayback(
                source = source,
                fallbackSources = fallbackSources,
                isLocal = isLocal,
                isLiveRadio = isLiveRadio,
                radioStationId = radioStationId,
                title = title,
                subtitle = subtitle,
                riwayah = riwayah,
                surahNumber = surahNumber,
                ayahNumber = ayahNumber,
                globalAyahNumber = globalAyahNumber,
                reciterEdition = reciterEdition,
                sourceUrlTemplate = sourceUrlTemplate,
                startPositionMs = startPositionMs
            )
        }
        val gen = playbackGeneration.incrementAndGet()
        releasePlayer()
        bindServiceCallbacks()
        requestAudioFocus()
        AudioDiagnosticLog.record("PLAY_START", source, "local=$isLocal live=$isLiveRadio title=$title fallbacks=${fallbackSources.size}")

        _state.update {
            it.copy(
                isVisible = true,
                isBuffering = true,
                isPlaying = false,
                isPlayingOffline = isLocal,
                isLiveRadio = isLiveRadio,
                radioStationId = radioStationId,
                title = title,
                subtitle = subtitle,
                riwayah = riwayah,
                surahNumber = surahNumber,
                ayahNumber = ayahNumber,
                globalAyahNumber = globalAyahNumber,
                reciterEdition = reciterEdition,
                sourceUrlTemplate = sourceUrlTemplate,
                positionMs = startPositionMs.coerceAtLeast(0),
                durationMs = 0,
                liveStreamTimedOut = false,
                errorMessage = null
            )
        }
        pushServiceNotification()

        if (isLiveRadio) {
            liveTimeoutJob?.cancel()
            liveTimeoutJob = scope.launch {
                delay(LIVE_STREAM_TIMEOUT_MS)
                if (gen != playbackGeneration.get()) return@launch
                val cur = _state.value
                if (cur.isLiveRadio && cur.isBuffering && !cur.isPlaying) {
                    AudioDiagnosticLog.record("TIMEOUT", source, "Live stream exceeded ${LIVE_STREAM_TIMEOUT_MS}ms")
                    if (fallbackSources.isNotEmpty()) {
                        AudioDiagnosticLog.record("FALLBACK", fallbackSources.first(), "Switching after live timeout")
                        startPlayback(
                            source = fallbackSources.first(),
                            fallbackSources = fallbackSources.drop(1),
                            isLocal = false,
                            isLiveRadio = true,
                            radioStationId = radioStationId,
                            title = title,
                            subtitle = subtitle,
                            riwayah = riwayah,
                            surahNumber = surahNumber,
                            ayahNumber = ayahNumber,
                            globalAyahNumber = globalAyahNumber,
                            reciterEdition = reciterEdition,
                            sourceUrlTemplate = sourceUrlTemplate,
                            startPositionMs = 0
                        )
                        return@launch
                    }
                    releasePlayer()
                    _state.update {
                        it.copy(
                            isBuffering = false,
                            isPlaying = false,
                            liveStreamTimedOut = true,
                            errorMessage = if (lastRadioIsArabic) {
                                "انتهت مهلة الاتصال بالبث المباشر — جرّب إعادة المحاولة أو المحطات المحلية"
                            } else {
                                "Live stream timed out — retry or switch to downloaded offline radio"
                            }
                        )
                    }
                    pushServiceNotification()
                }
            }
        }

        prepareJob = scope.launch {
            val resolvedSource: String = if (!isLocal && (source.startsWith("https://", true) || source.startsWith("http://", true))) {
                val report = withContext(Dispatchers.IO) {
                    Mp3QuranRadioApi.resolveFinalHttpsUrl(source, timeoutMs = 8000L)
                }
                if (gen != playbackGeneration.get()) return@launch
                if (report.upgradedToHttps || report.redirectedCount > 0) {
                    AudioDiagnosticLog.record(
                        "REDIRECT",
                        report.finalUrl,
                        "hops=${report.redirectedCount} upgradedHttps=${report.upgradedToHttps} http=${report.httpCode} ctype=${report.contentType}"
                    )
                }
                if (report.httpCode in 400..599 && fallbackSources.isNotEmpty()) {
                    AudioDiagnosticLog.record(
                        "FALLBACK",
                        fallbackSources.first(),
                        "Primary failed (${report.message}) for $source"
                    )
                    startPlayback(
                        source = fallbackSources.first(),
                        fallbackSources = fallbackSources.drop(1),
                        isLocal = false,
                        isLiveRadio = isLiveRadio,
                        radioStationId = radioStationId,
                        title = title,
                        subtitle = subtitle,
                        riwayah = riwayah,
                        surahNumber = surahNumber,
                        ayahNumber = ayahNumber,
                        globalAyahNumber = globalAyahNumber,
                        reciterEdition = reciterEdition,
                        sourceUrlTemplate = sourceUrlTemplate,
                        startPositionMs = startPositionMs
                    )
                    return@launch
                }
                if (report.finalUrl.startsWith("https://", ignoreCase = true) && report.httpCode in 200..299) {
                    report.finalUrl
                } else {
                    source
                }
            } else {
                source
            }

            if (gen != playbackGeneration.get()) return@launch

            try {
                val mp = MediaPlayer().apply {
                    setWakeMode(context, PowerManager.PARTIAL_WAKE_LOCK)
                    setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_MEDIA)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                            .build()
                    )
                    val vol = _state.value.volume.coerceIn(0f, 1f)
                    setVolume(vol, vol)
                    if (!isLocal && (resolvedSource.startsWith("https://", true) || resolvedSource.startsWith("http://", true))) {
                        val headers = mapOf(
                            "User-Agent" to "Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36 NoorAlQuran/1.0",
                            "Accept" to "audio/mpeg, audio/*, */*"
                        )
                        setDataSource(context, Uri.parse(resolvedSource), headers)
                    } else {
                        setDataSource(resolvedSource)
                    }
                    setOnPreparedListener { player ->
                        if (gen != playbackGeneration.get()) {
                            runCatching { player.release() }
                            return@setOnPreparedListener
                        }
                        liveTimeoutJob?.cancel()
                        if (!isLiveRadio && startPositionMs > 0 && player.duration > 0 && startPositionMs < player.duration) {
                            runCatching { player.seekTo(startPositionMs) }
                        }
                        if (!isLiveRadio) applySpeed(player, _state.value.playbackSpeed)
                        val curVol = _state.value.volume.coerceIn(0f, 1f)
                        runCatching { player.setVolume(curVol, curVol) }
                        player.start()
                        AudioDiagnosticLog.record("PLAYING", resolvedSource, "durationMs=${if (isLiveRadio) 0 else player.duration}")
                        _state.update {
                            it.copy(
                                isBuffering = false,
                                isPlaying = true,
                                liveStreamTimedOut = false,
                                errorMessage = null,
                                positionMs = if (isLiveRadio) 0 else startPositionMs.coerceAtLeast(0),
                                durationMs = if (isLiveRadio) 0 else player.duration.coerceAtLeast(0)
                            )
                        }
                        pushServiceNotification()
                        if (!isLiveRadio) startProgressTicker()
                    }
                    setOnCompletionListener {
                        if (gen != playbackGeneration.get()) return@setOnCompletionListener
                        if (isLiveRadio) return@setOnCompletionListener
                        val current = _state.value
                        when {
                            current.isOfflineRadioPlaylist && offlineRadioTracks.isNotEmpty() -> {
                                playNext()
                            }
                            current.repeatMode == AudioRepeatMode.REPEAT_AYAH ||
                                (current.repeatMode == AudioRepeatMode.REPEAT_SURAH && current.ayahNumber == null) -> {
                                it.seekTo(0)
                                it.start()
                                pushServiceNotification()
                            }
                            current.queue.size > 1 && current.queueIndex < current.queue.lastIndex -> {
                                playNext()
                            }
                            current.rangeLoop.enabled && current.queue.isNotEmpty() -> {
                                val nextRep = current.rangeLoop.currentRepeat + 1
                                if (current.rangeLoop.repeatLimit == 0 || nextRep <= current.rangeLoop.repeatLimit) {
                                    _state.update { s -> s.copy(rangeLoop = s.rangeLoop.copy(currentRepeat = nextRep)) }
                                    playQueue(current.queue, 0)
                                } else {
                                    _state.update { s ->
                                        s.copy(
                                            isPlaying = false,
                                            positionMs = s.durationMs,
                                            rangeLoop = com.example.model.AyahRangeLoopState()
                                        )
                                    }
                                    pushServiceNotification()
                                }
                            }
                            current.repeatMode == AudioRepeatMode.REPEAT_QUEUE && current.queue.isNotEmpty() -> {
                                playQueue(current.queue, 0)
                            }
                            current.ayahNumber == null && current.surahNumber < 114 -> {
                                onSurahFinished?.invoke(current.surahNumber + 1)
                            }
                            else -> {
                                _state.update { s -> s.copy(isPlaying = false, positionMs = s.durationMs) }
                                pushServiceNotification()
                            }
                        }
                    }
                    setOnErrorListener { _, what, extra ->
                        if (gen != playbackGeneration.get()) return@setOnErrorListener true
                        AudioDiagnosticLog.record("ERROR", resolvedSource, "MediaPlayer error what=$what extra=$extra")
                        if (fallbackSources.isNotEmpty()) {
                            AudioDiagnosticLog.record("FALLBACK", fallbackSources.first(), "Retrying after MediaPlayer error $what/$extra")
                            startPlayback(
                                source = fallbackSources.first(),
                                fallbackSources = fallbackSources.drop(1),
                                isLocal = false,
                                isLiveRadio = isLiveRadio,
                                radioStationId = radioStationId,
                                title = title,
                                subtitle = subtitle,
                                riwayah = riwayah,
                                surahNumber = surahNumber,
                                ayahNumber = ayahNumber,
                                globalAyahNumber = globalAyahNumber,
                                reciterEdition = reciterEdition,
                                sourceUrlTemplate = sourceUrlTemplate,
                                startPositionMs = startPositionMs
                            )
                        } else {
                            liveTimeoutJob?.cancel()
                            _state.update {
                                it.copy(
                                    isBuffering = false,
                                    isPlaying = false,
                                    liveStreamTimedOut = isLiveRadio,
                                    errorMessage = when {
                                        isLocal -> "تعذّر تشغيل الملف المحفوظ (رمز $what/$extra) — جرّب إعادة التنزيل"
                                        isLiveRadio -> if (lastRadioIsArabic) "تعذّر تشغيل البث المباشر (رمز $what/$extra) — جرّب إعادة المحاولة أو المحطات المحلية" else "Live stream unavailable (code $what/$extra) — retry or use offline radio"
                                        else -> "تعذّر تشغيل التلاوة (رمز $what/$extra)، تأكد من الاتصال بالإنترنت"
                                    }
                                )
                            }
                            pushServiceNotification()
                        }
                        true
                    }
                    prepareAsync()
                }
                mediaPlayer = mp
            } catch (e: Exception) {
                if (gen != playbackGeneration.get()) return@launch
                AudioDiagnosticLog.record("EXCEPTION", resolvedSource, e.localizedMessage ?: e.javaClass.simpleName)
                if (fallbackSources.isNotEmpty()) {
                    startPlayback(
                        source = fallbackSources.first(),
                        fallbackSources = fallbackSources.drop(1),
                        isLocal = false,
                        isLiveRadio = isLiveRadio,
                        radioStationId = radioStationId,
                        title = title,
                        subtitle = subtitle,
                        riwayah = riwayah,
                        surahNumber = surahNumber,
                        ayahNumber = ayahNumber,
                        globalAyahNumber = globalAyahNumber,
                        reciterEdition = reciterEdition,
                        sourceUrlTemplate = sourceUrlTemplate,
                        startPositionMs = startPositionMs
                    )
                } else {
                    _state.update { it.copy(isBuffering = false, isPlaying = false, errorMessage = e.localizedMessage) }
                    pushServiceNotification()
                }
            }
        }
    }

    fun togglePlayPause() {
        val mp = mediaPlayer ?: return
        if (mp.isPlaying) {
            mp.pause()
            val pos = runCatching { mp.currentPosition }.getOrDefault(_state.value.positionMs)
            _state.update { it.copy(isPlaying = false, positionMs = pos) }
            persistCurrentResume(pos)
        } else {
            requestAudioFocus()
            if (!_state.value.isLiveRadio) applySpeed(mp, _state.value.playbackSpeed)
            mp.start()
            _state.update { it.copy(isPlaying = true) }
        }
        pushServiceNotification()
    }

    fun seekTo(ms: Int) {
        val target = ms.coerceAtLeast(0)
        mediaPlayer?.seekTo(target)
        _state.update { it.copy(positionMs = target) }
        pushServiceNotification()
    }

    fun setPlaybackSpeed(speed: Float) {
        val clamped = speed.coerceIn(0.5f, 2.0f)
        _state.update { it.copy(playbackSpeed = clamped) }
        mediaPlayer?.let { if (it.isPlaying) applySpeed(it, clamped) }
        pushServiceNotification()
    }

    fun setVolume(level: Float) {
        val clamped = level.coerceIn(0f, 1f)
        _state.update { it.copy(volume = clamped) }
        runCatching { mediaPlayer?.setVolume(clamped, clamped) }
    }

    fun switchToOfflineRadio() {
        liveTimeoutJob?.cancel()
        onSwitchToOfflineRadio?.invoke()
    }

    private fun applySpeed(mp: MediaPlayer, speed: Float) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            runCatching {
                val params = mp.playbackParams
                params.speed = speed
                mp.playbackParams = params
            }
        }
    }

    fun cycleRepeatMode() {
        val next = when (_state.value.repeatMode) {
            AudioRepeatMode.NONE -> AudioRepeatMode.REPEAT_AYAH
            AudioRepeatMode.REPEAT_AYAH -> AudioRepeatMode.REPEAT_SURAH
            AudioRepeatMode.REPEAT_SURAH -> AudioRepeatMode.REPEAT_QUEUE
            AudioRepeatMode.REPEAT_QUEUE -> AudioRepeatMode.NONE
        }
        _state.update { it.copy(repeatMode = next) }
    }

    fun setSleepTimer(minutes: Int) {
        sleepTimerJob?.cancel()
        if (minutes <= 0) {
            _state.update { it.copy(sleepTimerMinutesLeft = 0) }
            return
        }
        _state.update { it.copy(sleepTimerMinutesLeft = minutes) }
        sleepTimerJob = scope.launch {
            var remaining = minutes
            while (remaining > 0) {
                delay(60_000L)
                remaining--
                _state.update { it.copy(sleepTimerMinutesLeft = remaining) }
            }
            mediaPlayer?.pause()
            _state.update { it.copy(isPlaying = false, sleepTimerMinutesLeft = 0) }
            pushServiceNotification()
        }
    }

    fun downloadSurahOffline(
        reciterEdition: String,
        surahNumber: Int,
        customSourceUrl: String = "",
        qualityKey: String = "medium",
        audioFormat: String = "mp3",
        bitrateKbps: Int = 0
    ) {
        downloadManager.enqueueSurah(
            reciterEdition = reciterEdition,
            surahNumber = surahNumber,
            sourceUrlTemplate = customSourceUrl,
            forceRedownload = false,
            qualityKey = qualityKey,
            audioFormat = audioFormat,
            bitrateKbps = bitrateKbps
        )
    }

    fun redownloadSurahOffline(
        reciterEdition: String,
        surahNumber: Int,
        customSourceUrl: String = "",
        qualityKey: String = "medium",
        audioFormat: String = "mp3",
        bitrateKbps: Int = 0
    ) {
        downloadManager.enqueueSurah(
            reciterEdition = reciterEdition,
            surahNumber = surahNumber,
            sourceUrlTemplate = customSourceUrl,
            forceRedownload = true,
            qualityKey = qualityKey,
            audioFormat = audioFormat,
            bitrateKbps = bitrateKbps
        )
    }

    fun deleteDownloadedFile(key: String) {
        downloadManager.deleteFileByKey(key)
    }

    fun dismiss() {
        persistCurrentResume(_state.value.positionMs)
        releasePlayer()
        abandonAudioFocus()
        QuranAudioService.stop(context)
        _state.update { it.copy(isVisible = false, isPlaying = false, isBuffering = false) }
    }

    private fun persistCurrentResume(posMs: Int) {
        val s = _state.value
        if (s.isOfflineRadioPlaylist && !s.radioStationId.isNullOrBlank() && !s.radioEpisodeId.isNullOrBlank()) {
            onSaveRadioResume?.invoke(s.radioStationId, s.radioEpisodeId, posMs.coerceAtLeast(0).toLong())
        } else {
            onSavePosition?.invoke(s.surahNumber, s.title, s.ayahNumber ?: 0, s.reciterEdition, posMs)
        }
    }

    private fun startProgressTicker() {
        progressJob?.cancel()
        progressJob = scope.launch {
            var tick = 0
            while (true) {
                delay(500L)
                val mp = mediaPlayer
                if (mp != null && _state.value.isPlaying) {
                    runCatching {
                        val pos = mp.currentPosition
                        val dur = mp.duration.coerceAtLeast(0)
                        _state.update { it.copy(positionMs = pos, durationMs = dur) }
                        tick++
                        if (tick % 6 == 0) {
                            persistCurrentResume(pos)
                            pushServiceNotification()
                        }
                    }
                }
            }
        }
    }

    private val audioFocusListener = AudioManager.OnAudioFocusChangeListener { change ->
        when (change) {
            AudioManager.AUDIOFOCUS_LOSS,
            AudioManager.AUDIOFOCUS_LOSS_TRANSIENT -> {
                if (mediaPlayer?.isPlaying == true) {
                    resumeOnFocusGain = true
                    mediaPlayer?.pause()
                    _state.update { it.copy(isPlaying = false) }
                    pushServiceNotification()
                }
            }
            AudioManager.AUDIOFOCUS_GAIN -> {
                if (resumeOnFocusGain) {
                    resumeOnFocusGain = false
                    mediaPlayer?.start()
                    _state.update { it.copy(isPlaying = true) }
                    pushServiceNotification()
                }
            }
        }
    }

    private fun requestAudioFocus() {
        val am = audioManager ?: return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val req = focusRequest ?: AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN)
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                        .build()
                )
                .setOnAudioFocusChangeListener(audioFocusListener)
                .build()
                .also { focusRequest = it }
            am.requestAudioFocus(req)
        } else {
            @Suppress("DEPRECATION")
            am.requestAudioFocus(audioFocusListener, AudioManager.STREAM_MUSIC, AudioManager.AUDIOFOCUS_GAIN)
        }
    }

    private fun abandonAudioFocus() {
        val am = audioManager ?: return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            focusRequest?.let { am.abandonAudioFocusRequest(it) }
        } else {
            @Suppress("DEPRECATION")
            am.abandonAudioFocus(audioFocusListener)
        }
    }

    fun releasePlayer() {
        prepareJob?.cancel()
        prepareJob = null
        progressJob?.cancel()
        liveTimeoutJob?.cancel()
        runCatching {
            mediaPlayer?.stop()
            mediaPlayer?.release()
        }
        mediaPlayer = null
    }

    companion object {
        const val LIVE_STREAM_TIMEOUT_MS = 14_000L
    }
}
