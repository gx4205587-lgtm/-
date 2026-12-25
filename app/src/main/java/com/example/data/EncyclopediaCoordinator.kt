package com.example.data

import com.example.model.BookmarkDoc
import com.example.model.EncyclopediaBookDoc
import com.example.model.GroupKhatmahDoc
import com.example.model.KhatmahJuzClaimDoc
import com.example.model.UserBackupDoc
import com.example.model.UserProfile
import com.example.model.UserReportDoc
import com.example.model.UserReportStatus
import com.example.model.UserReportType
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/**
 * Coordinates all Encyclopedia Room persistence (Bookmarks, Azkar Favorites, Offline Packs,
 * Zakat/Sadaqah, Tasmee History, Local Report Drafts) and Firestore collaboration (Group Khatmahs,
 * User Reports, Cloud Backups, Admin Encyclopedia Books) cleanly without bloating MainViewModel.kt.
 */
class EncyclopediaCoordinator(
    private val scope: CoroutineScope,
    private val currentUserId: String,
    private val isGuest: Boolean,
    private val prefsStore: AppPreferencesStore,
    private val encyclopediaRepoProvider: () -> EncyclopediaRepository?,
    private val cloudRepoProvider: () -> EncyclopediaFirestoreRepository?
) {
    private val _localRepoFlow = MutableStateFlow<EncyclopediaRepository?>(encyclopediaRepoProvider())

    fun attachLocalRepo(repo: EncyclopediaRepository) {
        if (_localRepoFlow.value == null) {
            _localRepoFlow.value = repo
        }
    }

    private fun localRepo(): EncyclopediaRepository? =
        _localRepoFlow.value ?: encyclopediaRepoProvider()?.also { _localRepoFlow.value = it }

    @OptIn(ExperimentalCoroutinesApi::class)
    val hadithBookmarks: StateFlow<List<HadithBookmarkEntity>> = _localRepoFlow
        .flatMapLatest { it?.hadithBookmarksFlow ?: flowOf(emptyList()) }
        .stateIn(scope, SharingStarted.WhileSubscribed(5000L), emptyList())

    @OptIn(ExperimentalCoroutinesApi::class)
    val azkarFavorites: StateFlow<List<AzkarFavoriteEntity>> = _localRepoFlow
        .flatMapLatest { it?.azkarFavoritesFlow ?: flowOf(emptyList()) }
        .stateIn(scope, SharingStarted.WhileSubscribed(5000L), emptyList())

    @OptIn(ExperimentalCoroutinesApi::class)
    val libraryBookmarks: StateFlow<List<LibraryBookmarkEntity>> = _localRepoFlow
        .flatMapLatest { it?.libraryBookmarksFlow ?: flowOf(emptyList()) }
        .stateIn(scope, SharingStarted.WhileSubscribed(5000L), emptyList())

    @OptIn(ExperimentalCoroutinesApi::class)
    val offlinePacks: StateFlow<List<OfflineContentPackEntity>> = _localRepoFlow
        .flatMapLatest { it?.offlinePacksFlow ?: flowOf(emptyList()) }
        .stateIn(scope, SharingStarted.WhileSubscribed(5000L), emptyList())

    @OptIn(ExperimentalCoroutinesApi::class)
    val zakatRecords: StateFlow<List<ZakatRecordEntity>> = _localRepoFlow
        .flatMapLatest { it?.zakatRecordsFlow ?: flowOf(emptyList()) }
        .stateIn(scope, SharingStarted.WhileSubscribed(5000L), emptyList())

    @OptIn(ExperimentalCoroutinesApi::class)
    val sadaqahEntries: StateFlow<List<SadaqahEntryEntity>> = _localRepoFlow
        .flatMapLatest { it?.sadaqahEntriesFlow ?: flowOf(emptyList()) }
        .stateIn(scope, SharingStarted.WhileSubscribed(5000L), emptyList())

    @OptIn(ExperimentalCoroutinesApi::class)
    val tasmeeSessions: StateFlow<List<TasmeeSessionEntity>> = _localRepoFlow
        .flatMapLatest { it?.tasmeeSessionsFlow ?: flowOf(emptyList()) }
        .stateIn(scope, SharingStarted.WhileSubscribed(5000L), emptyList())

    @OptIn(ExperimentalCoroutinesApi::class)
    val localReports: StateFlow<List<LocalReportDraftEntity>> = _localRepoFlow
        .flatMapLatest { it?.localReportsFlow ?: flowOf(emptyList()) }
        .stateIn(scope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val myGroupKhatmahs: StateFlow<List<GroupKhatmahDoc>> =
        (if (isGuest) flowOf(emptyList()) else cloudRepoProvider()?.observeMyGroupKhatmahs(currentUserId) ?: flowOf(emptyList()))
            .stateIn(scope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val myReports: StateFlow<List<UserReportDoc>> =
        (if (isGuest) flowOf(emptyList()) else cloudRepoProvider()?.observeMyReports(currentUserId) ?: flowOf(emptyList()))
            .stateIn(scope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val allReportsAdmin: StateFlow<List<UserReportDoc>> =
        (if (isGuest) flowOf(emptyList()) else cloudRepoProvider()?.observeAllReportsForAdmin() ?: flowOf(emptyList()))
            .stateIn(scope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val cloudBackups: StateFlow<List<UserBackupDoc>> =
        (if (isGuest) flowOf(emptyList()) else cloudRepoProvider()?.observeUserBackups(currentUserId) ?: flowOf(emptyList()))
            .stateIn(scope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val publishedBooks: StateFlow<List<EncyclopediaBookDoc>> =
        (if (isGuest) flowOf(emptyList()) else cloudRepoProvider()?.observePublishedBooks() ?: flowOf(emptyList()))
            .stateIn(scope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val allBooksAdmin: StateFlow<List<EncyclopediaBookDoc>> =
        (if (isGuest) flowOf(emptyList()) else cloudRepoProvider()?.observeAllBooksForAdmin() ?: flowOf(emptyList()))
            .stateIn(scope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val allGroupKhatmahsAdmin: StateFlow<List<GroupKhatmahDoc>> =
        (if (isGuest) flowOf(emptyList()) else cloudRepoProvider()?.observeAllGroupKhatmahsForAdmin() ?: flowOf(emptyList()))
            .stateIn(scope, SharingStarted.WhileSubscribed(5000L), emptyList())

    fun observeJuzClaims(khatmahId: String): Flow<List<KhatmahJuzClaimDoc>> =
        if (isGuest) flowOf(emptyList())
        else cloudRepoProvider()?.observeKhatmahJuzClaims(khatmahId) ?: flowOf(emptyList())

    fun toggleHadithBookmark(hadithId: String, collectionAr: String, titleAr: String, onDone: (Boolean) -> Unit = {}) {
        scope.launch {
            val saved = localRepo()?.toggleHadithBookmark(hadithId, collectionAr, titleAr) ?: false
            onDone(saved)
        }
    }

    fun toggleAzkarFavorite(zikrId: String, categoryId: String, onDone: (Boolean) -> Unit = {}) {
        scope.launch {
            val saved = localRepo()?.toggleAzkarFavorite(zikrId, categoryId) ?: false
            onDone(saved)
        }
    }

    fun toggleLibraryBookmark(itemId: String, sectionType: String, titleAr: String, titleEn: String, progressLabel: String = "", onDone: (Boolean) -> Unit = {}) {
        scope.launch {
            val saved = localRepo()?.toggleLibraryBookmark(itemId, sectionType, titleAr, titleEn, progressLabel) ?: false
            onDone(saved)
        }
    }

    fun markOfflinePackDownloaded(packId: String, kind: String, titleAr: String, titleEn: String, itemCount: Int, sizeBytes: Long) {
        scope.launch {
            localRepo()?.markPackDownloaded(
                OfflineContentPackEntity(
                    packId = packId,
                    kind = kind,
                    titleAr = titleAr,
                    titleEn = titleEn,
                    itemCount = itemCount,
                    sizeBytes = sizeBytes
                )
            )
        }
    }

    fun removeOfflinePack(packId: String) {
        scope.launch {
            localRepo()?.removeOfflinePack(packId)
        }
    }

    fun saveZakatRecord(record: ZakatRecordEntity) {
        scope.launch { localRepo()?.saveZakatRecord(record) }
    }

    fun toggleZakatPaid(record: ZakatRecordEntity) {
        scope.launch { localRepo()?.toggleZakatPaid(record) }
    }

    fun deleteZakatRecord(id: String) {
        scope.launch { localRepo()?.deleteZakatRecord(id) }
    }

    fun saveSadaqahEntry(entry: SadaqahEntryEntity) {
        scope.launch { localRepo()?.saveSadaqahEntry(entry) }
    }

    fun deleteSadaqahEntry(id: String) {
        scope.launch { localRepo()?.deleteSadaqahEntry(id) }
    }

    fun saveTasmeeSession(session: TasmeeSessionEntity) {
        scope.launch { localRepo()?.saveTasmeeSession(session) }
    }

    fun createGroupKhatmah(title: String, desc: String, targetDays: Int, ownerName: String, onResult: (Result<GroupKhatmahDoc>) -> Unit) {
        val cloud = cloudRepoProvider()
        if (isGuest || cloud == null) {
            onResult(Result.failure(IllegalStateException("Google Sign-In required")))
            return
        }
        scope.launch { onResult(cloud.createGroupKhatmah(title, desc, targetDays, ownerName)) }
    }

    fun joinGroupKhatmah(code: String, onResult: (Result<GroupKhatmahDoc>) -> Unit) {
        val cloud = cloudRepoProvider()
        if (isGuest || cloud == null) {
            onResult(Result.failure(IllegalStateException("Google Sign-In required")))
            return
        }
        scope.launch { onResult(cloud.joinGroupKhatmahByCode(code)) }
    }

    fun toggleGroupJuz(khatmahId: String, juzNumber: Int, participantName: String, existing: KhatmahJuzClaimDoc?, markCompleted: Boolean? = null, onResult: (Result<Unit>) -> Unit = {}) {
        val cloud = cloudRepoProvider()
        if (isGuest || cloud == null) {
            onResult(Result.failure(IllegalStateException("Google Sign-In required")))
            return
        }
        scope.launch {
            onResult(cloud.toggleJuzClaimOrCompletion(khatmahId, juzNumber, participantName, existing, markCompleted))
        }
    }

    fun deleteGroupKhatmah(khatmahId: String, onResult: (Result<Unit>) -> Unit = {}) {
        val cloud = cloudRepoProvider()
        if (isGuest || cloud == null) {
            onResult(Result.failure(IllegalStateException("Google Sign-In required")))
            return
        }
        scope.launch { onResult(cloud.deleteGroupKhatmah(khatmahId)) }
    }

    fun submitReport(
        type: UserReportType,
        targetRef: String,
        title: String,
        description: String,
        reporterName: String,
        onResult: (Result<String>) -> Unit
    ) {
        scope.launch {
            val draftId = "draft_${System.currentTimeMillis()}"
            val cloud = cloudRepoProvider()
            if (isGuest || cloud == null) {
                localRepo()?.saveLocalReport(
                    LocalReportDraftEntity(
                        id = draftId,
                        type = type.key,
                        targetRef = targetRef.trim().take(160),
                        title = title.trim().take(150),
                        description = description.trim().take(1500),
                        status = "local_saved"
                    )
                )
                onResult(Result.success(draftId))
            } else {
                val res = cloud.submitUserReport(type, targetRef, title, description, reporterName)
                res.onSuccess { reportId ->
                    localRepo()?.saveLocalReport(
                        LocalReportDraftEntity(
                            id = draftId,
                            type = type.key,
                            targetRef = targetRef.trim().take(160),
                            title = title.trim().take(150),
                            description = description.trim().take(1500),
                            status = UserReportStatus.PENDING.key,
                            cloudReportId = reportId
                        )
                    )
                }
                onResult(res)
            }
        }
    }

    fun triageReportAdmin(reportId: String, status: UserReportStatus, adminNote: String, onResult: (Result<Unit>) -> Unit) {
        val cloud = cloudRepoProvider()
        if (isGuest || cloud == null) {
            onResult(Result.failure(IllegalStateException("Admin Sign-In required")))
            return
        }
        scope.launch { onResult(cloud.updateReportStatusByAdmin(reportId, status, adminNote)) }
    }

    fun saveBookAdmin(book: EncyclopediaBookDoc, onResult: (Result<Unit>) -> Unit) {
        val cloud = cloudRepoProvider()
        if (isGuest || cloud == null) {
            onResult(Result.failure(IllegalStateException("Admin Sign-In required")))
            return
        }
        scope.launch { onResult(cloud.saveEncyclopediaBook(book)) }
    }

    fun deleteBookAdmin(bookId: String, onResult: (Result<Unit>) -> Unit) {
        val cloud = cloudRepoProvider()
        if (isGuest || cloud == null) {
            onResult(Result.failure(IllegalStateException("Admin Sign-In required")))
            return
        }
        scope.launch { onResult(cloud.deleteEncyclopediaBook(bookId)) }
    }

    suspend fun buildBackupJson(profile: UserProfile, bookmarks: List<BookmarkDoc>): Pair<NoorBackupPayload, String>? {
        val repo = localRepo() ?: return null
        val payload = BackupRestoreManager.buildCurrentBackup(profile, bookmarks, repo, prefsStore)
        return payload to BackupRestoreManager.encodePayload(payload)
    }

    fun uploadCloudBackup(profile: UserProfile, bookmarks: List<BookmarkDoc>, onResult: (Result<String>) -> Unit) {
        val cloud = cloudRepoProvider()
        if (isGuest || cloud == null) {
            onResult(Result.failure(IllegalStateException("Google Sign-In required for cloud backup.")))
            return
        }
        scope.launch {
            val built = buildBackupJson(profile, bookmarks)
            if (built == null) {
                onResult(Result.failure(IllegalStateException("Local storage unavailable")))
                return@launch
            }
            val (payload, json) = built
            val summary = "${payload.ayahBookmarks.size} آيات • ${payload.hadithBookmarks.size} حديث • ${payload.khatmahCompletedJuz.size}/30 جزء"
            onResult(cloud.uploadUserBackup(summary, payload.totalItemsCount, json))
        }
    }

    fun deleteCloudBackup(backupId: String, onResult: (Result<Unit>) -> Unit = {}) {
        val cloud = cloudRepoProvider()
        if (isGuest || cloud == null) return
        scope.launch { onResult(cloud.deleteUserBackup(backupId)) }
    }

    fun restoreBackupJson(
        rawJson: String,
        currentBookmarks: List<BookmarkDoc>,
        currentProfile: UserProfile,
        onMergeAyahBookmark: suspend (BackupAyahBookmark) -> Unit,
        onMergeProfileKhatmah: suspend (Int, List<Long>, Long) -> Unit,
        onResult: (Result<RestoreSummary>) -> Unit
    ) {
        scope.launch {
            val repo = localRepo()
            if (repo == null) {
                onResult(Result.failure(IllegalStateException("Local storage unavailable")))
                return@launch
            }
            val decoded = BackupRestoreManager.decodePayload(rawJson)
            if (decoded.isFailure) {
                onResult(Result.failure(decoded.exceptionOrNull()!!))
                return@launch
            }
            val res = runCatching {
                BackupRestoreManager.restoreNonDestructive(
                    payload = decoded.getOrThrow(),
                    currentBookmarks = currentBookmarks,
                    currentProfile = currentProfile,
                    encyclopediaRepo = repo,
                    prefs = prefsStore,
                    onMergeAyahBookmark = onMergeAyahBookmark,
                    onMergeProfileKhatmah = onMergeProfileKhatmah
                )
            }
            onResult(res)
        }
    }
}
