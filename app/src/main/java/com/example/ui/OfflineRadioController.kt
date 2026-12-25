package com.example.ui

import android.content.Context
import com.example.data.AudioPlayerController
import com.example.data.Mp3QuranRadioApi
import com.example.data.NetworkConnectivityMonitor
import com.example.data.OfflineRadioDao
import com.example.data.OfflineRadioDownloadManager
import com.example.data.PersonalRadioStationEntity
import com.example.data.PersonalRadioTrackEntity
import com.example.data.RadioAdminRepository
import com.example.data.RadioDownloadManagerState
import com.example.data.RadioEpisodeCacheEntity
import com.example.data.RadioEpisodeDownloadEntity
import com.example.data.RadioFavoriteEntity
import com.example.data.RadioResumeEntity
import com.example.data.RadioStationCacheEntity
import com.example.model.OfflineRadioPresets
import com.example.model.PersonalRadioStationDoc
import com.example.model.PersonalRadioTrackDoc
import com.example.model.QuranRadioStation
import com.example.model.RadioCatalogValidator
import com.example.model.RadioCategory
import com.example.model.RadioDownloadStatus
import com.example.model.RadioEpisodeDoc
import com.example.model.RadioHealthStatus
import com.example.model.RadioStationDoc
import com.example.model.RadioStorageSummary
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/**
 * Unified controller for Internet Live Radio + Offline Local Radio + Personal Custom Radio Stations.
 * - Guest Mode: 100% local Room DB, built-in licensed stations, personal custom stations, and
 *   optional read-only sync from the official public MP3Quran API v3 when online.
 * - Signed-in Admin: adds Firestore catalog management & cloud persistence strictly gated by rules.
 */
class OfflineRadioController(
    context: Context,
    private val radioDao: OfflineRadioDao,
    private val audioController: AudioPlayerController,
    private val scope: CoroutineScope,
    private val currentUserId: String,
    private val isGuest: Boolean,
    private val adminRepo: RadioAdminRepository?,
    private val onToast: (String) -> Unit
) {
    val connectivityMonitor = NetworkConnectivityMonitor(context)
    val isOnline: StateFlow<Boolean> = connectivityMonitor.isOnline

    val downloadManager = OfflineRadioDownloadManager(context, radioDao, scope).apply {
        onDownloadMessage = { onToast(it) }
    }
    val downloadManagerState: StateFlow<RadioDownloadManagerState> = downloadManager.state

    private val _isSyncingDirectory = MutableStateFlow(false)
    val isSyncingDirectory: StateFlow<Boolean> = _isSyncingDirectory.asStateFlow()

    private val _isCheckingHealth = MutableStateFlow(false)
    val isCheckingHealth: StateFlow<Boolean> = _isCheckingHealth.asStateFlow()

    private val remoteStationsFlow: Flow<List<RadioStationDoc>> =
        if (isGuest || adminRepo == null) flowOf(emptyList())
        else adminRepo.observeStations(currentUserId)

    private val remoteEpisodesFlow: Flow<List<RadioEpisodeDoc>> =
        if (isGuest || adminRepo == null) flowOf(emptyList())
        else adminRepo.observeEpisodes(currentUserId)

    val favoriteIds: StateFlow<Set<String>> = radioDao.observeFavoriteIds()
        .map { it.toSet() }
        .stateIn(scope, SharingStarted.WhileSubscribed(5000), emptySet())

    val resumeMap: StateFlow<Map<String, RadioResumeEntity>> = radioDao.observeResumeStates()
        .map { list -> list.associateBy { it.stationId } }
        .stateIn(scope, SharingStarted.WhileSubscribed(5000), emptyMap())

    val downloads: StateFlow<List<RadioEpisodeDownloadEntity>> = radioDao.observeDownloads()
        .stateIn(scope, SharingStarted.WhileSubscribed(5000), emptyList())

    val stations: StateFlow<List<RadioStationDoc>> = combine(
        radioDao.observeCachedStations(),
        remoteStationsFlow
    ) { cached, remote ->
        val cachedDocs = cached.map { it.toDoc() }
        val mergedRemote = linkedMapOf<String, RadioStationDoc>()
        cachedDocs.forEach { mergedRemote[it.id] = it }
        remote.forEach { mergedRemote[it.id] = it }
        OfflineRadioPresets.mergeStations(mergedRemote.values.toList())
    }.stateIn(scope, SharingStarted.WhileSubscribed(5000), OfflineRadioPresets.builtInStations)

    val episodes: StateFlow<List<RadioEpisodeDoc>> = combine(
        radioDao.observeCachedEpisodes(),
        remoteEpisodesFlow
    ) { cached, remote ->
        val source = if (remote.isNotEmpty()) remote else cached.map { it.toDoc() }
        OfflineRadioPresets.mergeEpisodes(source)
    }.stateIn(scope, SharingStarted.WhileSubscribed(5000), OfflineRadioPresets.builtInEpisodes)

    val personalStations: StateFlow<List<PersonalRadioStationDoc>> = radioDao.observePersonalStations()
        .map { list -> list.map { it.toDoc() } }
        .stateIn(scope, SharingStarted.WhileSubscribed(5000), emptyList())

    val personalTracksByStation: StateFlow<Map<String, List<PersonalRadioTrackDoc>>> = radioDao.observeAllPersonalTracks()
        .map { list -> list.map { it.toDoc() }.groupBy { it.stationId } }
        .stateIn(scope, SharingStarted.WhileSubscribed(5000), emptyMap())

    val storageSummary: StateFlow<RadioStorageSummary> = downloads
        .map { list -> downloadManager.computeStorageSummary(list) }
        .stateIn(scope, SharingStarted.WhileSubscribed(5000), RadioStorageSummary())

    init {
        audioController.onSaveRadioResume = { stationId, episodeId, posMs ->
            scope.launch(Dispatchers.IO) {
                radioDao.upsertResume(
                    RadioResumeEntity(
                        stationId = stationId,
                        lastEpisodeId = episodeId,
                        lastPositionMs = posMs.coerceAtLeast(0L),
                        updatedAtMs = System.currentTimeMillis()
                    )
                )
            }
        }
        audioController.onSwitchToOfflineRadio = {
            switchToBestOfflineStation(isArabic = true)
        }
        if (!isGuest && adminRepo != null) {
            scope.launch(Dispatchers.IO) {
                runCatching {
                    remoteStationsFlow.collect { list ->
                        if (list.isNotEmpty()) {
                            radioDao.upsertCachedStations(list.map { RadioStationCacheEntity.fromDoc(it) })
                        }
                    }
                }
            }
            scope.launch(Dispatchers.IO) {
                runCatching {
                    remoteEpisodesFlow.collect { list ->
                        if (list.isNotEmpty()) {
                            radioDao.upsertCachedEpisodes(list.map { RadioEpisodeCacheEntity.fromDoc(it) })
                        }
                    }
                }
            }
        }
    }

    fun episodesForStation(stationId: String, includeUnpublished: Boolean = false): List<RadioEpisodeDoc> =
        episodes.value
            .filter { it.stationId == stationId && (includeUnpublished || it.published) }
            .sortedWith(compareBy<RadioEpisodeDoc> { it.sortOrder }.thenBy { it.titleAr })

    fun downloadedForStation(stationId: String): List<RadioEpisodeDownloadEntity> =
        downloads.value.filter { it.stationId == stationId && it.downloadStatus == RadioDownloadStatus.COMPLETED }

    fun toggleFavorite(stationId: String, isArabic: Boolean) {
        scope.launch(Dispatchers.IO) {
            val isFav = favoriteIds.value.contains(stationId)
            if (isFav) {
                radioDao.removeFavorite(stationId)
                onToast(if (isArabic) "تمت الإزالة من المفضلة" else "Removed from favorites")
            } else {
                radioDao.addFavorite(RadioFavoriteEntity(stationId = stationId))
                onToast(if (isArabic) "تم الحفظ في المحطات المفضلة" else "Saved to favorite stations")
            }
        }
    }

    /** Pulls verified HTTPS live stations from the official public MP3Quran API v3 into local Room cache. */
    fun syncOfficialLiveDirectory(isArabic: Boolean) {
        if (!connectivityMonitor.checkCurrentlyOnline()) {
            onToast(if (isArabic) "لا يوجد اتصال — اتصل بالإنترنت لتحديث دليل الإذاعات" else "Offline — connect to sync official radio directory")
            return
        }
        if (_isSyncingDirectory.value) return
        _isSyncingDirectory.value = true
        scope.launch(Dispatchers.IO) {
            try {
                Mp3QuranRadioApi.fetchOfficialStations()
                    .onSuccess { fetched ->
                        if (fetched.isNotEmpty()) {
                            radioDao.upsertCachedStations(fetched.map { RadioStationCacheEntity.fromDoc(it) })
                            onToast(
                                if (isArabic) "تم تحديث دليل البث المباشر (${fetched.size} إذاعة رسمية من MP3Quran)"
                                else "Synced ${fetched.size} official live stations from MP3Quran"
                            )
                        } else {
                            onToast(if (isArabic) "لم يتم العثور على إذاعات جديدة" else "No new stations returned")
                        }
                    }
                    .onFailure {
                        onToast(if (isArabic) "تعذّر تحديث دليل الإذاعات حالياً" else "Could not sync directory right now")
                    }
            } finally {
                _isSyncingDirectory.value = false
            }
        }
    }

    /** Tests a single station's HTTPS stream URL and persists its real health status. */
    fun verifyStationStreamHealth(station: RadioStationDoc, isArabic: Boolean, onDone: ((RadioHealthStatus) -> Unit)? = null) {
        if (!station.hasLiveStream) {
            onDone?.invoke(RadioHealthStatus.UNAVAILABLE)
            return
        }
        scope.launch(Dispatchers.IO) {
            val status = Mp3QuranRadioApi.checkStreamHealth(station.liveStreamUrl)
            val now = System.currentTimeMillis()
            radioDao.updateStationHealth(station.id, status.key, now)
            if (!isGuest && adminRepo != null) {
                runCatching {
                    adminRepo.saveStation(station.copy(healthStatus = status.key, lastCheckedAtMs = now))
                }
            }
            val label = if (isArabic) status.labelAr else status.labelEn
            onToast(if (isArabic) "حالة «${station.nameAr}»: $label" else "${station.nameEn}: $label")
            onDone?.invoke(status)
        }
    }

    fun verifyAllLiveStreams(isArabic: Boolean) {
        if (!connectivityMonitor.checkCurrentlyOnline()) {
            onToast(if (isArabic) "لا يوجد اتصال لفحص حالة البث" else "Offline — cannot check live stream health")
            return
        }
        if (_isCheckingHealth.value) return
        _isCheckingHealth.value = true
        scope.launch(Dispatchers.IO) {
            try {
                val liveStations = stations.value.filter { it.enabled && it.hasLiveStream }.take(25)
                var okCount = 0
                liveStations.forEach { st ->
                    val status = Mp3QuranRadioApi.checkStreamHealth(st.liveStreamUrl, timeoutMs = 5000L)
                    if (status == RadioHealthStatus.WORKING) okCount++
                    radioDao.updateStationHealth(st.id, status.key, System.currentTimeMillis())
                }
                onToast(
                    if (isArabic) "تم فحص ${liveStations.size} إذاعات: $okCount تعمل بنجاح"
                    else "Checked ${liveStations.size} streams: $okCount working"
                )
            } finally {
                _isCheckingHealth.value = false
            }
        }
    }

    fun switchToBestOfflineStation(isArabic: Boolean) {
        val currentId = audioController.state.value.radioStationId
        val activeStation = stations.value.firstOrNull { it.id == currentId }
        if (activeStation != null && downloadedForStation(activeStation.id).isNotEmpty()) {
            playStationOffline(activeStation, isArabic)
            return
        }
        val firstReady = stations.value.firstOrNull { it.enabled && downloadedForStation(it.id).isNotEmpty() }
        if (firstReady != null) {
            playStationOffline(firstReady, isArabic)
            return
        }
        val firstPersonalReady = personalStations.value.firstOrNull { downloadedForStation(it.id).isNotEmpty() }
        if (firstPersonalReady != null) {
            playPersonalStationOffline(firstPersonalReady, isArabic)
            return
        }
        onToast(
            if (isArabic) "لا توجد ملفات محلية محمّلة بعد — افتح تبويب «المحلية والخاصة» لتنزيل السور"
            else "No offline files downloaded yet — open Local & Personal tab to download surahs"
        )
    }

    /**
     * Plays downloaded episodes as a continuous looping offline radio playlist.
     * Automatically resumes from the last saved episode & position when available.
     */
    fun playStationOffline(station: RadioStationDoc, isArabic: Boolean, startEpisodeId: String? = null) {
        val tracks = downloadManager.buildOfflinePlaylist(station, downloads.value)
        if (tracks.isEmpty()) {
            onToast(
                if (isArabic) "لا توجد ملفات محمّلة لهذه الإذاعة بعد — نزّل حلقات للاستماع دون إنترنت"
                else "No downloaded episodes yet — download tracks for offline playback"
            )
            return
        }
        val resume = resumeMap.value[station.id]
        val startIdx = when {
            startEpisodeId != null -> tracks.indexOfFirst { it.episodeId == startEpisodeId }.coerceAtLeast(0)
            resume != null -> tracks.indexOfFirst { it.episodeId == resume.lastEpisodeId }.coerceAtLeast(0)
            else -> 0
        }
        val startPosMs = if (startEpisodeId == null && resume != null && tracks[startIdx].episodeId == resume.lastEpisodeId) {
            resume.lastPositionMs.toInt().coerceAtLeast(0)
        } else 0

        audioController.playOfflineRadioPlaylist(
            tracks = tracks,
            startIndex = startIdx,
            startPositionMs = startPosMs,
            isArabic = isArabic
        )
        onToast(
            if (isArabic) "تشغيل ${station.nameAr} دون إنترنت (${tracks.size} ملفات)"
            else "Playing ${station.nameEn} offline (${tracks.size} tracks)"
        )
    }

    fun playStationLiveOrFallback(station: RadioStationDoc, isArabic: Boolean) {
        val online = connectivityMonitor.checkCurrentlyOnline()
        if (!online) {
            val tracks = downloadManager.buildOfflinePlaylist(station, downloads.value)
            if (tracks.isNotEmpty()) {
                onToast(
                    if (isArabic) "لا يوجد اتصال — تم التحويل تلقائياً للقائمة المحلية دون إنترنت"
                    else "Offline — switched automatically to downloaded local playlist"
                )
                playStationOffline(station, isArabic)
            } else {
                onToast(
                    if (isArabic) "البث المباشر يحتاج إنترنت — يمكنك تشغيل المحطات المحلية المحمّلة"
                    else "Live stream requires internet — switch to downloaded local stations"
                )
            }
            return
        }
        if (!station.hasLiveStream) {
            val tracks = downloadManager.buildOfflinePlaylist(station, downloads.value)
            if (tracks.isNotEmpty()) {
                playStationOffline(station, isArabic)
            } else {
                onToast(
                    if (isArabic) "لا يوجد رابط بث مباشر موثق لهذه المحطة بعد — حدّث دليل MP3Quran أو أضف رابطاً من لوحة الإدارة"
                    else "No verified live stream URL configured — sync MP3Quran directory or configure via Admin Panel"
                )
            }
            return
        }
        val livePool = stations.value.filter { it.enabled && it.hasLiveStream }.map {
            QuranRadioStation(it.id, it.nameAr, it.nameEn, it.liveStreamUrl, it.category)
        }
        audioController.playRadioStation(
            station = QuranRadioStation(station.id, station.nameAr, station.nameEn, station.liveStreamUrl, station.category),
            allStations = livePool,
            isArabic = isArabic
        )
    }

    fun playEpisode(episode: RadioEpisodeDoc, station: RadioStationDoc, isArabic: Boolean) {
        val localRow = downloads.value.firstOrNull {
            it.episodeId == episode.id && it.downloadStatus == RadioDownloadStatus.COMPLETED
        }
        if (localRow != null) {
            playStationOffline(station, isArabic, startEpisodeId = episode.id)
            return
        }
        if (!connectivityMonitor.checkCurrentlyOnline()) {
            onToast(
                if (isArabic) "هذا الملف غير محمّل بعد — اتصل بالإنترنت للتشغيل أو التنزيل"
                else "Episode not downloaded — connect to stream or download"
            )
            return
        }
        audioController.playRadioEpisodeStream(episode, station, isArabic)
    }

    fun downloadFullStation(
        station: RadioStationDoc,
        isArabic: Boolean,
        preferredQuality: com.example.model.AudioQuality? = null
    ) {
        val eps = episodesForStation(station.id).filter { it.isDownloadEligible }
        if (eps.isEmpty()) {
            onToast(
                if (isArabic) "لا توجد حلقات مرخصة ومتاحة للتنزيل في هذه المحطة حالياً"
                else "No download-eligible episodes available for this station yet"
            )
            return
        }
        if (!connectivityMonitor.checkCurrentlyOnline()) {
            onToast(if (isArabic) "يرجى الاتصال بالإنترنت لبدء التنزيل" else "Connect to the internet to download")
            return
        }
        val neededBytes = eps.sumOf { it.estimatedSizeBytes }
        val freeBytes = downloadManager.getDeviceFreeBytes()
        if (freeBytes in 1L until neededBytes) {
            onToast(if (isArabic) "المساحة المتوفرة غير كافية لتنزيل المحطة كاملة" else "Insufficient storage space")
            return
        }
        downloadManager.enqueueEpisodes(eps, preferredQuality = preferredQuality)
        val qLabel = preferredQuality?.let { if (isArabic) " (${it.shortLabelAr})" else " (${it.shortLabelEn})" }.orEmpty()
        onToast(
            if (isArabic) "تمت إضافة ${eps.size} ملفات لقائمة التنزيل$qLabel"
            else "Queued ${eps.size} episodes for download$qLabel"
        )
    }

    fun downloadSelectedEpisodes(
        episodesToDownload: List<RadioEpisodeDoc>,
        isArabic: Boolean,
        preferredQuality: com.example.model.AudioQuality? = null
    ) {
        if (!connectivityMonitor.checkCurrentlyOnline()) {
            onToast(if (isArabic) "يرجى الاتصال بالإنترنت لبدء التنزيل" else "Connect to the internet to download")
            return
        }
        val eligible = episodesToDownload.filter { it.isDownloadEligible }
        if (eligible.isEmpty()) {
            onToast(if (isArabic) "لا توجد ملفات مصرح بتنزيلها" else "No eligible episodes selected")
            return
        }
        downloadManager.enqueueEpisodes(eligible, preferredQuality = preferredQuality)
        val qLabel = preferredQuality?.let { if (isArabic) " (${it.shortLabelAr})" else " (${it.shortLabelEn})" }.orEmpty()
        onToast(if (isArabic) "تم بدء تنزيل ${eligible.size} ملفات$qLabel" else "Started downloading ${eligible.size} episodes$qLabel")
    }

    // ---- Personal Custom Radio Stations (100% local Room DB, works offline & in Guest Mode) ----

    fun personalStationAsDoc(station: PersonalRadioStationDoc): RadioStationDoc = RadioStationDoc(
        id = station.id,
        nameAr = station.nameAr,
        nameEn = station.nameEn.ifBlank { station.nameAr },
        descriptionAr = station.descriptionAr.ifBlank { "إذاعة شخصية مخصصة تعمل دون إنترنت بعد تنزيل السور" },
        descriptionEn = station.descriptionEn.ifBlank { "Personal custom radio station — works offline after downloading surahs" },
        category = RadioCategory.QURAN.key,
        liveStreamUrl = "",
        enabled = true,
        allowOfflinePlaylist = true,
        licenseInfo = "QuranicAudio / Islamic Network (Personal Offline Playlist)",
        licenseVerified = true,
        isBuiltIn = false
    )

    fun createPersonalStation(
        nameAr: String,
        nameEn: String = "",
        tracks: List<PersonalRadioTrackDoc>,
        isArabic: Boolean,
        autoDownload: Boolean = false,
        onDone: (PersonalRadioStationDoc?) -> Unit = {}
    ) {
        val cleanAr = nameAr.trim()
        if (cleanAr.isBlank() || tracks.isEmpty()) {
            onToast(if (isArabic) "أدخل اسم الإذاعة واختر سورة واحدة على الأقل" else "Enter station name and pick at least one surah")
            onDone(null)
            return
        }
        val id = RadioCatalogValidator.sanitizeId("custom_${System.currentTimeMillis()}", "custom")
        val station = PersonalRadioStationDoc(
            id = id,
            nameAr = cleanAr.take(80),
            nameEn = nameEn.trim().ifBlank { cleanAr }.take(80),
            descriptionAr = "قائمة شخصية (${tracks.size} مقاطع)",
            descriptionEn = "Personal playlist (${tracks.size} tracks)"
        )
        val entities = tracks.mapIndexed { idx, t ->
            val trackId = "${id}_${t.reciterEdition.replace(".", "_")}_${t.surahNumber}_$idx"
            PersonalRadioTrackEntity(
                id = trackId,
                stationId = id,
                reciterEdition = t.reciterEdition,
                reciterNameAr = t.reciterNameAr,
                reciterNameEn = t.reciterNameEn,
                surahNumber = t.surahNumber,
                surahTitleAr = t.surahTitleAr,
                surahTitleEn = t.surahTitleEn,
                sortOrder = (idx + 1).toLong()
            )
        }
        scope.launch(Dispatchers.IO) {
            radioDao.upsertPersonalStation(
                PersonalRadioStationEntity(
                    id = station.id,
                    nameAr = station.nameAr,
                    nameEn = station.nameEn,
                    descriptionAr = station.descriptionAr,
                    descriptionEn = station.descriptionEn,
                    createdAtMs = station.createdAtMs
                )
            )
            radioDao.upsertPersonalTracks(entities)
            onToast(
                if (isArabic) "تم إنشاء إذاعتك الخاصة «${station.nameAr}» (${entities.size} مقاطع)"
                else "Created personal station \"${station.nameEn}\" (${entities.size} tracks)"
            )
            if (autoDownload && connectivityMonitor.checkCurrentlyOnline()) {
                val eps = entities.map { it.toDoc().toEpisodeDoc() }
                downloadManager.enqueueEpisodes(eps)
            }
            onDone(station)
        }
    }

    fun deletePersonalStation(station: PersonalRadioStationDoc, isArabic: Boolean) {
        scope.launch(Dispatchers.IO) {
            downloadManager.deleteStationDownloads(station.id)
            radioDao.deleteAllPersonalTracksForStation(station.id)
            radioDao.deletePersonalStation(station.id)
            onToast(if (isArabic) "تم حذف الإذاعة الخاصة وملفاتها المحلية" else "Deleted personal station and its local files")
        }
    }

    fun downloadPersonalStation(station: PersonalRadioStationDoc, isArabic: Boolean) {
        val tracks = personalTracksByStation.value[station.id].orEmpty()
        if (tracks.isEmpty()) return
        if (!connectivityMonitor.checkCurrentlyOnline()) {
            onToast(if (isArabic) "يرجى الاتصال بالإنترنت لبدء التنزيل" else "Connect to the internet to download")
            return
        }
        downloadManager.enqueueEpisodes(tracks.map { it.toEpisodeDoc() })
        onToast(
            if (isArabic) "جاري تنزيل ${tracks.size} مقاطع لإذاعتك الخاصة"
            else "Queued ${tracks.size} tracks for your personal station"
        )
    }

    fun playPersonalStationOffline(station: PersonalRadioStationDoc, isArabic: Boolean, startEpisodeId: String? = null) {
        playStationOffline(personalStationAsDoc(station), isArabic, startEpisodeId)
    }

    // Admin actions (strictly guarded — zero Firestore access in Guest Mode)
    fun saveStationAdmin(station: RadioStationDoc, isArabic: Boolean, onDone: (Boolean) -> Unit = {}) {
        val repo = adminRepo ?: run {
            onToast(if (isArabic) "انتهت جلسة تسجيل الدخول. يرجى تسجيل الدخول بحساب المشرف." else "Sign in with an admin account first.")
            onDone(false)
            return
        }
        scope.launch {
            repo.saveStation(station)
                .onSuccess {
                    onToast(if (isArabic) "تم حفظ المحطة الإذاعية بنجاح" else "Radio station saved")
                    onDone(true)
                }
                .onFailure {
                    onToast(com.example.data.firestoreUserErrorMessage(it, isArabic))
                    onDone(false)
                }
        }
    }

    fun deleteStationAdmin(stationId: String, label: String, isArabic: Boolean) {
        val repo = adminRepo ?: run {
            onToast(if (isArabic) "انتهت جلسة تسجيل الدخول. يرجى تسجيل الدخول بحساب المشرف." else "Sign in with an admin account first.")
            return
        }
        scope.launch {
            repo.deleteStation(stationId, label)
                .onSuccess { onToast(if (isArabic) "تم حذف المحطة من السحابة" else "Station deleted") }
                .onFailure { onToast(com.example.data.firestoreUserErrorMessage(it, isArabic)) }
        }
    }

    fun saveEpisodeAdmin(episode: RadioEpisodeDoc, isArabic: Boolean, onDone: (Boolean) -> Unit = {}) {
        val repo = adminRepo ?: run {
            onToast(if (isArabic) "انتهت جلسة تسجيل الدخول. يرجى تسجيل الدخول بحساب المشرف." else "Sign in with an admin account first.")
            onDone(false)
            return
        }
        scope.launch {
            repo.saveEpisode(episode)
                .onSuccess {
                    onToast(if (isArabic) "تم حفظ الحلقة الإذاعية بنجاح" else "Radio episode saved")
                    onDone(true)
                }
                .onFailure {
                    onToast(com.example.data.firestoreUserErrorMessage(it, isArabic))
                    onDone(false)
                }
        }
    }

    fun deleteEpisodeAdmin(episodeId: String, label: String, isArabic: Boolean) {
        val repo = adminRepo ?: run {
            onToast(if (isArabic) "انتهت جلسة تسجيل الدخول. يرجى تسجيل الدخول بحساب المشرف." else "Sign in with an admin account first.")
            return
        }
        scope.launch {
            repo.deleteEpisode(episodeId, label)
                .onSuccess { onToast(if (isArabic) "تم حذف الحلقة" else "Episode deleted") }
                .onFailure { onToast(com.example.data.firestoreUserErrorMessage(it, isArabic)) }
        }
    }

    fun reorderEpisodesAdmin(stationId: String, ordered: List<RadioEpisodeDoc>, isArabic: Boolean) {
        val repo = adminRepo ?: run {
            onToast(if (isArabic) "انتهت جلسة تسجيل الدخول. يرجى تسجيل الدخول بحساب المشرف." else "Sign in with an admin account first.")
            return
        }
        scope.launch {
            repo.reorderEpisodes(stationId, ordered)
                .onSuccess { onToast(if (isArabic) "تم حفظ ترتيب قائمة التشغيل" else "Playlist order saved") }
                .onFailure { onToast(com.example.data.firestoreUserErrorMessage(it, isArabic)) }
        }
    }

    fun seedBuiltInStationsAdmin(isArabic: Boolean) {
        val repo = adminRepo ?: run {
            onToast(if (isArabic) "انتهت جلسة تسجيل الدخول. يرجى تسجيل الدخول بحساب المشرف." else "Sign in with an admin account first.")
            return
        }
        scope.launch {
            repo.seedBuiltInStations()
                .onSuccess { cnt ->
                    onToast(if (isArabic) "تمت مزامنة $cnt عنصراً (المحطات والحلقات المدمجة)" else "Seeded $cnt stations & episodes")
                }
                .onFailure { onToast(com.example.data.firestoreUserErrorMessage(it, isArabic)) }
        }
    }

    fun cleanup() {
        connectivityMonitor.unregister()
    }
}
