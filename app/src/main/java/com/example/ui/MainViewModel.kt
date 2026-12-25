package com.example.ui

import android.content.Context
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AdminDispatchLogEntity
import com.example.data.AppPreferencesStore
import com.example.data.AsrMadhab
import com.example.data.AudioPlayerController
import com.example.data.AudioPlayerState
import com.example.data.DownloadManagerState
import com.example.data.FirestoreRepository
import com.example.data.GUEST_USER_ID
import com.example.data.GuestUserRepository
import com.example.data.LocalClockSnapshot
import com.example.data.LocalTimeEngine
import com.example.data.NetworkModule
import com.example.data.NoorNotificationOrchestrator
import com.example.data.NotificationCenterDao
import com.example.data.NotificationCenterDb
import com.example.data.NotificationDiagLogEntity
import com.example.data.NotificationInboxEntity
import com.example.data.OfflinePrayerCalculator
import com.example.data.PrayerAlarmScheduler
import com.example.data.PrayerCalcMethod
import com.example.data.PrayerRepository
import com.example.data.QuranRepository
import com.example.data.StoredAudioPosition
import com.example.data.StoredLocationPref
import com.example.data.TimeDateFormatter
import com.example.data.TimeFormatPreference
import com.example.data.WorldCityDatabase
import com.example.model.AdminAuditLogDoc
import com.example.model.AnnouncementDoc
import com.example.model.AppConfigDoc
import com.example.model.AudioQueueItem
import com.example.model.AudioUrlResolver
import com.example.model.AuthenticEditions
import com.example.model.AyahDetail
import com.example.model.AzkarProgressDoc
import com.example.model.BookmarkDoc
import com.example.model.CityDoc
import com.example.model.CityPrayerSettings
import com.example.model.CityPreset
import com.example.model.CountryOption
import com.example.model.EditionOption
import com.example.model.IslamicSeasonDoc
import com.example.model.IslamicSeasonPresets
import com.example.model.IslamicSeasonResolver
import com.example.model.NotificationCategory
import com.example.model.NotificationMasterSettings
import com.example.model.PrayerTimesData
import com.example.model.QuizQuestion
import com.example.model.QuizResultDoc
import com.example.model.QuranRadioStation
import com.example.model.ReadingLogDoc
import com.example.model.ReciterDoc
import com.example.model.ResolvedSeasonTheme
import com.example.model.SearchMatch
import com.example.model.SurahInfo
import com.example.model.UserProfile
import com.example.model.WorldCity
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

data class ReaderUiState(
    val isOpen: Boolean = false,
    val surahNumber: Int = 1,
    val surahNameAr: String = "",
    val surahNameEn: String = "",
    val isLoading: Boolean = false,
    val isOfflineCache: Boolean = false,
    val ayahs: List<AyahDetail> = emptyList(),
    val pageMode: Boolean = false,
    val currentPage: Int = 1,
    val pageAyahs: List<AyahDetail> = emptyList(),
    val memorizationMode: Boolean = false,
    val revealedAyahs: Set<Int> = emptySet(),
    val errorMessage: String? = null,
    val targetAyahScroll: Int? = null
)

data class QuizUiState(
    val isOpen: Boolean = false,
    val isLoading: Boolean = false,
    val questions: List<QuizQuestion> = emptyList(),
    val currentIndex: Int = 0,
    val score: Int = 0,
    val selectedOption: String? = null,
    val isFinished: Boolean = false,
    val surahNumber: Int = 67,
    val surahNameAr: String = "سُورَةُ المُلۡكِ"
)

class MainViewModel(
    val currentUserId: String,
    private val userDisplayName: String,
    private val userEmail: String,
    private val firestoreRepo: FirestoreRepository?,
    private val quranRepo: QuranRepository,
    private val prayerRepo: PrayerRepository,
    val audioController: AudioPlayerController,
    private val prefsStore: AppPreferencesStore,
    private val guestRepo: GuestUserRepository,
    val isGuest: Boolean = (currentUserId == GUEST_USER_ID || firestoreRepo == null),
    notificationDao: NotificationCenterDao? = null,
    encyclopediaDao: com.example.data.EncyclopediaDao? = null,
    private val publicThemeDb: com.google.firebase.firestore.FirebaseFirestore? = null
) : ViewModel() {

    private companion object {
        const val TAG = "MainViewModel"
        const val STOP_TIMEOUT = 5000L
    }

    private fun <T> kotlinx.coroutines.flow.Flow<T>.toUiStateFlow(initial: UiState<T> = UiState.Loading): StateFlow<UiState<T>> =
        this.map<T, UiState<T>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val root = firestoreError ?: error
                Log.w(TAG, "Stream error", root)
                emit(UiState.Error(root.message ?: "Error loading data"))
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT), initial)

    private val cloudRepo: FirestoreRepository?
        get() = if (isGuest) null else firestoreRepo

    val profileState: StateFlow<UiState<UserProfile?>> =
        (if (isGuest) guestRepo.profileFlow else firestoreRepo!!.observeUserProfile(currentUserId))
            .toUiStateFlow()

    val bookmarksState: StateFlow<UiState<List<BookmarkDoc>>> =
        (if (isGuest) guestRepo.bookmarksFlow else firestoreRepo!!.observeBookmarks(currentUserId))
            .toUiStateFlow(if (isGuest) UiState.Success(emptyList()) else UiState.Loading)

    val azkarProgressState: StateFlow<UiState<Map<String, AzkarProgressDoc>>> =
        (if (isGuest) guestRepo.azkarProgressFlow else firestoreRepo!!.observeAzkarProgress(currentUserId))
            .toUiStateFlow(if (isGuest) UiState.Success(emptyMap()) else UiState.Loading)

    val readingLogsState: StateFlow<UiState<List<ReadingLogDoc>>> =
        (if (isGuest) guestRepo.readingLogsFlow else firestoreRepo!!.observeReadingLogs(currentUserId))
            .toUiStateFlow(if (isGuest) UiState.Success(emptyList()) else UiState.Loading)

    val quizResultsState: StateFlow<UiState<List<QuizResultDoc>>> =
        (if (isGuest) guestRepo.quizResultsFlow else firestoreRepo!!.observeQuizResults(currentUserId))
            .toUiStateFlow(if (isGuest) UiState.Success(emptyList()) else UiState.Loading)

    val remoteRecitersState: StateFlow<UiState<List<ReciterDoc>>> =
        (if (isGuest) flowOf(emptyList()) else firestoreRepo!!.observeReciters(currentUserId))
            .toUiStateFlow(UiState.Success(emptyList()))

    val announcementsState: StateFlow<UiState<List<AnnouncementDoc>>> =
        (if (isGuest) flowOf(emptyList()) else firestoreRepo!!.observeAnnouncements(currentUserId))
            .toUiStateFlow(UiState.Success(emptyList()))

    val appConfigState: StateFlow<UiState<AppConfigDoc?>> =
        (if (isGuest) flowOf<AppConfigDoc?>(null) else firestoreRepo!!.observeAppConfig(currentUserId))
            .toUiStateFlow(UiState.Success(null))

    val seasonsState: StateFlow<UiState<List<IslamicSeasonDoc>>> =
        (if (isGuest) flowOf(emptyList()) else firestoreRepo!!.observeIslamicSeasons(currentUserId))
            .toUiStateFlow(UiState.Success(emptyList()))

    private val _hijriDayOffset = MutableStateFlow(0)
    val hijriDayOffset: StateFlow<Int> = _hijriDayOffset.asStateFlow()

    private val _activeCity = MutableStateFlow(WorldCityDatabase.fallbackCities().first())
    val activeCity: StateFlow<WorldCity> = _activeCity.asStateFlow()

    private val _themeClockTickMinute = MutableStateFlow(System.currentTimeMillis() / 60_000L)

    val userAppearanceModeFlow: StateFlow<String> = prefsStore.userAppearanceModeFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, com.example.model.UserAppearanceMode.AUTO_SEASONAL)

    val userManualSeasonKeyFlow: StateFlow<String> = prefsStore.userManualSeasonKeyFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, "")

    val userThemePolarityFlow: StateFlow<String> = prefsStore.userThemePolarityFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, com.example.model.UserAppearanceMode.POLARITY_FOLLOW)

    val cloudThemeSyncEnabledFlow: StateFlow<Boolean> = prefsStore.cloudThemeSyncEnabledFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, false)

    val uiFontScaleFlow: StateFlow<Float> = prefsStore.uiFontScaleFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, 1.0f)

    private val cachedSeasonsFlow: StateFlow<List<IslamicSeasonDoc>> = prefsStore.cachedSeasonsFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    private val cachedAdminSeasonModePairFlow: StateFlow<Pair<String, String>> = prefsStore.cachedAdminSeasonModeFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, "auto" to "")

    val themePolicyFlow: StateFlow<com.example.model.IslamicThemePolicy> =
        com.example.model.IslamicThemePolicyStore.policy

    val globalPublishedThemeFlow: StateFlow<com.example.model.GlobalPublishedTheme?> =
        com.example.model.GlobalPublishedThemeStore.theme

    val themeSyncInfoFlow: StateFlow<com.example.model.ThemeSyncInfo> =
        com.example.model.GlobalPublishedThemeStore.syncInfo

    @Suppress("UNCHECKED_CAST")
    val activeSeasonTheme: StateFlow<ResolvedSeasonTheme> =
        combine(
            listOf(
                seasonsState,
                appConfigState,
                cachedSeasonsFlow,
                cachedAdminSeasonModePairFlow,
                userAppearanceModeFlow,
                userManualSeasonKeyFlow,
                userThemePolarityFlow,
                _hijriDayOffset,
                _activeCity,
                _themeClockTickMinute,
                themePolicyFlow,
                globalPublishedThemeFlow
            )
        ) { values ->
            val sUi = values[0] as UiState<List<IslamicSeasonDoc>>
            val cfgUi = values[1] as UiState<AppConfigDoc?>
            val cachedSeasons = values[2] as List<IslamicSeasonDoc>
            val cachedModePair = values[3] as Pair<String, String>
            val userAppearanceMode = values[4] as String
            val userManualKey = values[5] as String
            val userPolarity = values[6] as String
            val hijriOffset = values[7] as Int
            val city = values[8] as WorldCity
            val policy = values[10] as com.example.model.IslamicThemePolicy
            val publishedTheme = values[11] as com.example.model.GlobalPublishedTheme?

            val remoteSeasons = (sUi as? UiState.Success)?.data.orEmpty()
            val cfg = (cfgUi as? UiState.Success)?.data
            val tzId = city.timeZoneId.ifBlank { null }
            val effectiveHijriOffset = when {
                publishedTheme != null && publishedTheme.globalHijriOffsetDays != 0 -> publishedTheme.globalHijriOffsetDays
                policy.globalHijriOffsetDays != 0 -> policy.globalHijriOffsetDays
                else -> hijriOffset
            }
            com.example.ui.theme.IslamicThemeManager.resolveAppTheme(
                policy = policy,
                isGuest = isGuest,
                remoteSeasons = remoteSeasons.ifEmpty { cachedSeasons },
                seasonMode = cfg?.seasonMode ?: cachedModePair.first,
                manualSeasonKey = cfg?.manualSeasonKey ?: cachedModePair.second,
                timeZoneId = tzId,
                hijriDayOffset = effectiveHijriOffset,
                userAppearanceMode = userAppearanceMode,
                userManualSeasonKey = userManualKey,
                userThemePolarity = userPolarity,
                publishedTheme = publishedTheme
            )
        }.stateIn(
            viewModelScope,
            SharingStarted.Eagerly,
            IslamicSeasonResolver.resolve(emptyList(), "auto", "")
        )

    val activeMushafTheme: StateFlow<IslamicSeasonDoc> =
        combine(themePolicyFlow, activeSeasonTheme, seasonsState, cachedSeasonsFlow) { policy, resolved, sUi, cached ->
            val remote = (sUi as? UiState.Success)?.data.orEmpty().ifEmpty { cached }
            com.example.ui.theme.IslamicThemeManager.resolveMushafTheme(policy, resolved.season, remote)
        }.stateIn(
            viewModelScope,
            SharingStarted.Eagerly,
            IslamicSeasonPresets.defaultSeason
        )

    private fun parseArgbFromHex(hex: String, fallback: Int = 0xFF0B6E4F.toInt()): Int {
        val clean = hex.trim()
        return runCatching { android.graphics.Color.parseColor(clean) }.getOrDefault(fallback)
    }

    val audioState: StateFlow<AudioPlayerState> = audioController.state
    val downloadState: StateFlow<DownloadManagerState> = audioController.downloadState

    val downloadSettingsFlow: StateFlow<com.example.model.DownloadSettingsState> = prefsStore.downloadSettingsFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, com.example.model.DownloadSettingsState())

    val audioQualityPolicyFlow: StateFlow<com.example.model.AudioQualityPolicy> =
        com.example.model.AudioQualityPolicyStore.policy

    val homeTickerBundleFlow: StateFlow<com.example.model.HomeTickerBundle> =
        com.example.model.HomeTickerStore.bundle

    val brandLogoConfigFlow: StateFlow<com.example.model.BrandLogoConfig> =
        com.example.model.BrandLogoStore.config

    private var tickerListenerRegs: Pair<com.google.firebase.firestore.ListenerRegistration, com.google.firebase.firestore.ListenerRegistration>? = null
    private var themePolicyListenerReg: com.google.firebase.firestore.ListenerRegistration? = null
    private var globalThemeListenerReg: com.google.firebase.firestore.ListenerRegistration? = null

    private val _themePublishState = MutableStateFlow(com.example.ui.theme.ThemePublishState())
    val themePublishState: StateFlow<com.example.ui.theme.ThemePublishState> = _themePublishState.asStateFlow()
    private var lastRetryThemePublish: (() -> Unit)? = null

    fun retryLastThemePublish() {
        lastRetryThemePublish?.invoke()
    }

    fun clearThemePublishState() {
        _themePublishState.value = com.example.ui.theme.ThemePublishState()
    }

    fun saveDownloadSettings(settings: com.example.model.DownloadSettingsState) {
        val safe = settings.normalized()
        audioController.downloadManager.updateDownloadSettings(safe)
        viewModelScope.launch {
            prefsStore.saveDownloadSettings(safe)
        }
    }

    fun saveAudioQualityPolicyAdmin(
        draft: com.example.model.AudioQualityPolicy,
        onResult: (Boolean, com.example.model.AudioQualityPolicy?, String?) -> Unit
    ) {
        val repo = cloudRepo
        if (isGuest || repo == null) {
            onResult(false, null, "يجب تسجيل الدخول بحساب المدير لحفظ السياسة في السحابة.")
            return
        }
        viewModelScope.launch {
            val res = repo.saveAudioQualityPolicy(draft, userEmail)
            res.onSuccess { confirmed ->
                // Best-effort audit log without failing the confirmed save
                runCatching {
                    repo.logAdminAction(
                        action = "audio_quality_policy_updated",
                        target = "low=${confirmed.lowEnabled}, medium=${confirmed.mediumEnabled}, high=${confirmed.highEnabled}, default=${confirmed.defaultQualityKey}"
                    )
                }
                onResult(true, confirmed, null)
            }.onFailure { err ->
                onResult(false, null, err.localizedMessage)
            }
        }
    }

    fun saveHomeTickerConfigAdmin(
        draft: com.example.model.HomeTickerConfig,
        onResult: (Boolean, com.example.model.HomeTickerConfig?, String?) -> Unit
    ) {
        val repo = cloudRepo
        if (isGuest || repo == null) {
            onResult(false, null, "يجب تسجيل الدخول بحساب المدير لحفظ إعدادات الشريط.")
            return
        }
        viewModelScope.launch {
            val res = repo.saveHomeTickerConfig(draft, userEmail)
            res.onSuccess { confirmed ->
                runCatching {
                    repo.logAdminAction(
                        action = "home_ticker_config_updated",
                        target = "enabled=${confirmed.enabled}, mode=${confirmed.displayModeKey}, speed=${confirmed.speedKey}, dir=${confirmed.directionKey}"
                    )
                }
                onResult(true, confirmed, null)
            }.onFailure { err ->
                onResult(false, null, err.localizedMessage)
            }
        }
    }

    fun upsertHomeTickerItemAdmin(
        draft: com.example.model.HomeTickerItem,
        onResult: (Boolean, com.example.model.HomeTickerItem?, String?) -> Unit
    ) {
        val repo = cloudRepo
        if (isGuest || repo == null) {
            onResult(false, null, "يجب تسجيل الدخول بحساب المدير لحفظ الرسالة.")
            return
        }
        viewModelScope.launch {
            val res = repo.upsertHomeTickerItem(draft, userEmail)
            res.onSuccess { confirmed ->
                runCatching {
                    repo.logAdminAction(
                        action = "home_ticker_item_saved",
                        target = "id=${confirmed.id}, type=${confirmed.contentTypeKey}, enabled=${confirmed.enabled}"
                    )
                }
                onResult(true, confirmed, null)
            }.onFailure { err ->
                onResult(false, null, err.localizedMessage)
            }
        }
    }

    fun deleteHomeTickerItemAdmin(
        itemId: String,
        onResult: (Boolean, String?) -> Unit
    ) {
        val repo = cloudRepo
        if (isGuest || repo == null) {
            onResult(false, "يجب تسجيل الدخول بحساب المدير لحذف الرسالة.")
            return
        }
        viewModelScope.launch {
            val res = repo.deleteHomeTickerItem(itemId)
            res.onSuccess {
                runCatching {
                    repo.logAdminAction(
                        action = "home_ticker_item_deleted",
                        target = "id=$itemId"
                    )
                }
                onResult(true, null)
            }.onFailure { err ->
                onResult(false, err.localizedMessage)
            }
        }
    }

    fun saveBrandLogoConfigAdmin(
        draft: com.example.model.BrandLogoConfig,
        onResult: (Boolean, com.example.model.BrandLogoConfig?, String?) -> Unit
    ) {
        val repo = cloudRepo
        if (isGuest || repo == null) {
            onResult(false, null, "يجب تسجيل الدخول بحساب المدير لحفظ إعدادات الشعار.")
            return
        }
        viewModelScope.launch {
            val res = repo.saveBrandLogoConfig(draft, userEmail)
            res.onSuccess { confirmed ->
                runCatching {
                    repo.logAdminAction(
                        action = "brand_logo_config_updated",
                        target = "enabled=${confirmed.animationEnabled}, style=${confirmed.styleKey}, speed=${confirmed.speedKey}, vector=${confirmed.useVectorEmblem}"
                    )
                }
                onResult(true, confirmed, null)
            }.onFailure { err ->
                onResult(false, null, err.localizedMessage)
            }
        }
    }

    val adminLogsState: StateFlow<UiState<List<AdminAuditLogDoc>>> =
        (if (isGuest) flowOf(emptyList()) else firestoreRepo!!.observeAdminLogs(currentUserId))
            .toUiStateFlow(UiState.Success(emptyList()))

    val islamicEventsState: StateFlow<UiState<List<com.example.model.IslamicEventDoc>>> =
        (if (isGuest) flowOf(emptyList()) else firestoreRepo!!.adminSuite.observeIslamicEvents(currentUserId))
            .toUiStateFlow(UiState.Success(emptyList()))

    val adminMembersState: StateFlow<UiState<List<com.example.model.AdminMemberDoc>>> =
        (if (isGuest) flowOf(emptyList()) else firestoreRepo!!.adminSuite.observeAdminMembers(currentUserId))
            .toUiStateFlow(UiState.Success(emptyList()))

    val adhanVoicesState: StateFlow<UiState<List<com.example.model.AdhanVoiceDoc>>> =
        (if (isGuest) flowOf(emptyList()) else firestoreRepo!!.adminSuite.observeAdhanVoices(currentUserId))
            .toUiStateFlow(UiState.Success(emptyList()))

    val adhanErrorLogsState: StateFlow<UiState<List<com.example.model.AdhanErrorLogDoc>>> =
        (if (isGuest) flowOf(emptyList()) else firestoreRepo!!.adminSuite.observeAdhanErrorLogs(currentUserId))
            .toUiStateFlow(UiState.Success(emptyList()))

    val ackAdminAdhanVersion: StateFlow<Long> = prefsStore.ackAdminAdhanVersionFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT), 0L)

    val currentAdminMember: StateFlow<com.example.model.AdminMemberDoc?> =
        (if (isGuest) flowOf<com.example.model.AdminMemberDoc?>(null) else firestoreRepo!!.adminSuite.observeCurrentAdminMember(currentUserId))
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT), null)

    val latestUndoableLog: StateFlow<AdminAuditLogDoc?> =
        adminLogsState.map { ui ->
            val list = (ui as? UiState.Success)?.data.orEmpty()
            com.example.model.AdminUndoHelper.findLatestUndoableLog(list)
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT), null)

    val isBootstrapAdmin: Boolean
        get() = !isGuest && userEmail.equals(com.example.model.BOOTSTRAP_ADMIN_EMAIL, ignoreCase = true)

    fun canAccessSection(section: com.example.model.AdminSection): Boolean {
        if (isGuest) return false
        if (isBootstrapAdmin) return true
        val member = currentAdminMember.value
        return if (member != null) member.canAccess(section, isBootstrapAdmin = false)
        else currentProfile().hasAdminAccess
    }

    val onboardingCompletedFlow: StateFlow<Boolean> = prefsStore.onboardingCompletedFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT), false)

    fun setOnboardingCompleted(completed: Boolean) {
        viewModelScope.launch { prefsStore.setOnboardingCompleted(completed) }
    }

    private val cachedFeatureFlagsFlow: StateFlow<Map<String, com.example.model.FeatureFlagDoc>> =
        prefsStore.cachedFeatureFlagsFlow
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT), emptyMap())

    private val remoteFeatureFlagsFlow: kotlinx.coroutines.flow.Flow<Map<String, com.example.model.FeatureFlagDoc>> =
        if (isGuest) flowOf(emptyMap())
        else firestoreRepo!!.featureFlagsCloud.observeFeatureFlags(currentUserId)
            .catch { err ->
                Log.w(TAG, "Feature flags stream error: ${err.message}")
                emit(emptyMap())
            }

    val featureFlagsMap: StateFlow<Map<String, com.example.model.FeatureFlagDoc>> =
        combine(remoteFeatureFlagsFlow, cachedFeatureFlagsFlow) { remote, cached ->
            if (remote.isNotEmpty()) {
                viewModelScope.launch { prefsStore.saveCachedFeatureFlags(remote) }
                remote
            } else {
                cached
            }
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT), emptyMap())

    fun evaluateFeature(feature: com.example.model.AppFeatureKey): com.example.model.FeatureEvaluationResult {
        val isAdmin = !isGuest && (isBootstrapAdmin || currentProfile().hasAdminAccess)
        return com.example.model.FeatureFlagEvaluator.evaluate(
            feature = feature,
            flags = featureFlagsMap.value,
            isGuest = isGuest,
            isAdmin = isAdmin
        )
    }

    fun saveFeatureFlagAdmin(
        flag: com.example.model.FeatureFlagDoc,
        onResult: (Boolean, String) -> Unit
    ) {
        val repo = cloudRepo?.featureFlagsCloud ?: run {
            onResult(false, if (latestAppLanguage == "ar") "يلزم تسجيل الدخول كمدير" else "Admin sign-in required")
            return
        }
        viewModelScope.launch {
            repo.saveFeatureFlagAdmin(flag)
                .onSuccess {
                    onResult(
                        true,
                        if (latestAppLanguage == "ar") "تم حفظ إعداد الميزة بنجاح" else "Feature visibility saved"
                    )
                }
                .onFailure { err ->
                    onResult(false, com.example.data.firestoreUserErrorMessage(err, latestAppLanguage == "ar"))
                }
        }
    }

    fun seedDefaultFeatureFlagsAdmin(onResult: (Boolean, String) -> Unit) {
        val repo = cloudRepo?.featureFlagsCloud ?: run {
            onResult(false, if (latestAppLanguage == "ar") "يلزم تسجيل الدخول كمدير" else "Admin sign-in required")
            return
        }
        viewModelScope.launch {
            repo.seedDefaultFeatureFlagsAdmin()
                .onSuccess { count ->
                    onResult(
                        true,
                        if (latestAppLanguage == "ar") "تمت مزامنة $count ميزة افتراضية" else "Synced $count default flags"
                    )
                }
                .onFailure { err ->
                    onResult(false, com.example.data.firestoreUserErrorMessage(err, latestAppLanguage == "ar"))
                }
        }
    }

    val linkedDevicesState: StateFlow<UiState<List<com.example.model.LinkedDeviceDoc>>> =
        (if (isGuest) flowOf(emptyList()) else firestoreRepo!!.featureFlagsCloud.observeLinkedDevices(currentUserId))
            .toUiStateFlow(UiState.Success(emptyList()))

    val currentLinkedDeviceId: StateFlow<String> = prefsStore.linkedDeviceIdFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT), "")

    fun registerCurrentLinkedDevice(appVersion: String) {
        if (isGuest) return
        val repo = cloudRepo?.featureFlagsCloud ?: return
        viewModelScope.launch {
            val deviceId = prefsStore.getOrCreateLinkedDeviceId()
            val label = "${android.os.Build.MANUFACTURER} ${android.os.Build.MODEL}".trim().ifBlank { "Android Device" }
            repo.registerLinkedDevice(
                userId = currentUserId,
                deviceId = deviceId,
                deviceName = label,
                appVersion = appVersion
            )
        }
    }

    fun removeLinkedDevice(deviceId: String, onResult: (Boolean, String) -> Unit) {
        val repo = cloudRepo?.featureFlagsCloud ?: run {
            onResult(false, if (latestAppLanguage == "ar") "يلزم تسجيل الدخول" else "Sign-in required")
            return
        }
        viewModelScope.launch {
            repo.removeLinkedDevice(currentUserId, deviceId)
                .onSuccess {
                    onResult(true, if (latestAppLanguage == "ar") "تم فصل الجهاز بنجاح" else "Device removed")
                }
                .onFailure { err ->
                    onResult(false, com.example.data.firestoreUserErrorMessage(err, latestAppLanguage == "ar"))
                }
        }
    }

    val calcMethodFlow: StateFlow<String> = prefsStore.calcMethodFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT), PrayerCalcMethod.MAKKAH.id)

    val asrMadhabFlow: StateFlow<String> = prefsStore.asrMadhabFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT), AsrMadhab.SHAFI.id)

    val weeklyHifzGoalFlow: StateFlow<Int> = prefsStore.weeklyHifzGoalFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT), 3)

    val showRamadanCountdown: StateFlow<Boolean> = prefsStore.showRamadanCountdownFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT), true)

    val ramadanNotifEnabled: StateFlow<Boolean> = prefsStore.ramadanNotifEnabledFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT), true)

    val imsakLeadMinutes: StateFlow<Int> = prefsStore.imsakLeadMinutesFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT), 10)

    val suhoorAlertEnabled: StateFlow<Boolean> = prefsStore.suhoorAlertEnabledFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT), true)

    val suhoorWakeLeadMin: StateFlow<Int> = prefsStore.suhoorWakeLeadMinFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT), 30)

    val iftarAlertEnabled: StateFlow<Boolean> = prefsStore.iftarAlertEnabledFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT), true)

    val preMaghribAlertMin: StateFlow<Int> = prefsStore.preMaghribAlertMinFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT), 15)

    val hifzItemsFlow: StateFlow<List<com.example.model.HifzReviewItem>> = prefsStore.hifzItemsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT), emptyList())

    val dailyDeedsFlow: StateFlow<com.example.model.DailyDeedsState> = prefsStore.dailyDeedsStateFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT), com.example.model.DailyDeedsState())

    val shareThemeIdFlow: StateFlow<String> = prefsStore.shareThemeIdFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT), com.example.model.ShareCardTheme.EMERALD_GOLD.id)

    val notificationMasterSettings: StateFlow<NotificationMasterSettings> = prefsStore.notificationMasterSettingsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT), NotificationMasterSettings())

    private val _notifDaoFlow = MutableStateFlow(notificationDao)
    private var appContextRef: Context? = null
    private var _encRepo: com.example.data.EncyclopediaRepository? =
        encyclopediaDao?.let { com.example.data.EncyclopediaRepository(it) }

    val encyclopedia: com.example.data.EncyclopediaCoordinator =
        com.example.data.EncyclopediaCoordinator(
            scope = viewModelScope,
            currentUserId = currentUserId,
            isGuest = isGuest,
            prefsStore = prefsStore,
            encyclopediaRepoProvider = { _encRepo },
            cloudRepoProvider = { cloudRepo?.encyclopediaCloud }
        )

    @OptIn(ExperimentalCoroutinesApi::class)
    val notificationInbox: StateFlow<List<NotificationInboxEntity>> = _notifDaoFlow
        .flatMapLatest { dao -> dao?.observeInbox() ?: flowOf(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT), emptyList())

    @OptIn(ExperimentalCoroutinesApi::class)
    val unreadNotificationCount: StateFlow<Int> = _notifDaoFlow
        .flatMapLatest { dao -> dao?.observeUnreadCount() ?: flowOf(0) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT), 0)

    @OptIn(ExperimentalCoroutinesApi::class)
    val adminDispatchLogs: StateFlow<List<AdminDispatchLogEntity>> = _notifDaoFlow
        .flatMapLatest { dao -> dao?.observeAdminDispatchLogs() ?: flowOf(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT), emptyList())

    @OptIn(ExperimentalCoroutinesApi::class)
    val notificationDiagLogs: StateFlow<List<NotificationDiagLogEntity>> = _notifDaoFlow
        .flatMapLatest { dao -> dao?.observeDiagLogs() ?: flowOf(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT), emptyList())

    private val _deviceIs24Hour = MutableStateFlow(true)
    private var latestTimeFormatPref: TimeFormatPreference = TimeFormatPreference.SYSTEM
    val timeFormatPrefFlow: StateFlow<TimeFormatPreference> = prefsStore.timeFormatPrefFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT), TimeFormatPreference.SYSTEM)
    val use24HourFlow: StateFlow<Boolean> = combine(timeFormatPrefFlow, _deviceIs24Hour) { pref, device24 ->
        TimeDateFormatter.resolveUse24Hour(pref, device24)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT), true)

    fun currentUse24Hour(): Boolean =
        TimeDateFormatter.resolveUse24Hour(latestTimeFormatPref, _deviceIs24Hour.value)

    fun refreshDeviceTimeFormat(context: Context) {
        _deviceIs24Hour.value = TimeDateFormatter.isDevice24Hour(context)
    }

    fun updateTimeFormatPreference(pref: TimeFormatPreference, context: Context) {
        latestTimeFormatPref = pref
        val device24 = TimeDateFormatter.isDevice24Hour(context)
        _deviceIs24Hour.value = device24
        val resolvedUse24 = TimeDateFormatter.resolveUse24Hour(pref, device24)
        viewModelScope.launch {
            prefsStore.saveTimeFormatPref(pref)
            // Keep scheduled notifications in sync with the chosen 12h/24h format immediately (100% offline)
            val city = _activeCity.value
            val settings = latestCitySettingsMap[city.id] ?: CityPrayerSettings.forCity(city)
            val calc = (prayerTimesState.value as? UiState.Success)?.data
                ?: OfflinePrayerCalculator.calculateForCity(
                    city = city,
                    settings = settings,
                    usesFallbackLocation = lastLocationPref.isFallback,
                    hijriDayOffset = _hijriDayOffset.value
                )
            PrayerAlarmScheduler.scheduleAll(
                context = context,
                city = city,
                todayTimes = calc,
                settings = settings,
                isArabic = latestAppLanguage == "ar",
                hijriDayOffset = _hijriDayOffset.value,
                reason = "time_format_changed",
                use24Hour = resolvedUse24
            )
            runCatching {
                val schedule = com.example.model.ImsakiyahCalculator.generateSchedule(
                    city = city,
                    settings = settings,
                    imsakMinutesBeforeFajr = imsakLeadMinutes.value
                )
                com.example.data.ImsakiyahNotificationScheduler.scheduleNextAlerts(
                    context = context,
                    schedule = schedule,
                    suhoorEnabled = suhoorAlertEnabled.value,
                    suhoorWakeLeadMinutes = suhoorWakeLeadMin.value,
                    iftarEnabled = iftarAlertEnabled.value,
                    preMaghribMinutes = preMaghribAlertMin.value,
                    isArabic = latestAppLanguage == "ar",
                    use24Hour = resolvedUse24
                )
            }
        }
    }

    private val _savedOfflineImsakiyahs = MutableStateFlow<List<com.example.model.ImsakiyahSchedule>>(emptyList())
    val savedOfflineImsakiyahs: StateFlow<List<com.example.model.ImsakiyahSchedule>> = _savedOfflineImsakiyahs.asStateFlow()

    val savedAudioPosFlow: StateFlow<StoredAudioPosition> = prefsStore.audioPositionFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT), StoredAudioPosition())

    val favoriteCities: StateFlow<List<WorldCity>> = prefsStore.favoriteCitiesFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT), emptyList())

    val recentCities: StateFlow<List<WorldCity>> = prefsStore.recentCitiesFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT), emptyList())

    val citySettingsMap: StateFlow<Map<String, CityPrayerSettings>> = prefsStore.citySettingsMapFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT), emptyMap())

    val remoteCitiesState: StateFlow<UiState<List<CityDoc>>> =
        (if (isGuest) flowOf(emptyList()) else firestoreRepo!!.observeCities(currentUserId))
            .toUiStateFlow(UiState.Success(emptyList()))

    private val _bundledCities = MutableStateFlow<List<WorldCity>>(WorldCityDatabase.fallbackCities())

    val worldCities: StateFlow<List<WorldCity>> = combine(_bundledCities, remoteCitiesState) { bundled, remoteUi ->
        val remote = (remoteUi as? UiState.Success)?.data?.map { it.toWorldCity() }.orEmpty()
        WorldCityDatabase.mergeCities(bundled, remote)
    }.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(STOP_TIMEOUT),
        WorldCityDatabase.fallbackCities()
    )

    val countries: StateFlow<List<CountryOption>> = worldCities
        .map { WorldCityDatabase.getCountries(it) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT), WorldCityDatabase.getCountries(WorldCityDatabase.fallbackCities()))


    val weather: com.example.data.WeatherCoordinator =
        com.example.data.WeatherCoordinator(
            scope = viewModelScope,
            currentUserId = currentUserId,
            isGuest = isGuest,
            prefsStore = prefsStore,
            prayerCityFlow = activeCity,
            appConfigState = appConfigState,
            isArabicProvider = { currentProfile().language == "ar" },
            cloudRepoProvider = { cloudRepo?.weatherCloud },
            onToast = { showToast(it) }
        )

    val appUpdates: com.example.data.AppUpdateCoordinator =
        com.example.data.AppUpdateCoordinator(
            scope = viewModelScope,
            currentUserId = currentUserId,
            isGuest = isGuest,
            prefsStore = prefsStore,
            isArabicProvider = { currentProfile().language == "ar" },
            cloudRepoProvider = { cloudRepo?.appReleaseCloud },
            onToast = { showToast(it) }
        )

    fun adminSuiteRepo(): com.example.data.AdminSuiteRepository? = cloudRepo?.adminSuite

    val activeCitySettings: StateFlow<CityPrayerSettings> =
        combine(_activeCity, citySettingsMap) { city, map ->
            map[city.id] ?: CityPrayerSettings.forCity(city)
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT), CityPrayerSettings())

    private val _remoteCityResults = MutableStateFlow<List<WorldCity>>(emptyList())
    val remoteCityResults: StateFlow<List<WorldCity>> = _remoteCityResults.asStateFlow()

    private val _isSearchingRemoteCities = MutableStateFlow(false)
    val isSearchingRemoteCities: StateFlow<Boolean> = _isSearchingRemoteCities.asStateFlow()

    private val _remoteCitySearchError = MutableStateFlow<String?>(null)
    val remoteCitySearchError: StateFlow<String?> = _remoteCitySearchError.asStateFlow()

    private var remoteCitySearchJob: kotlinx.coroutines.Job? = null

    private val _cachedSurahCount = MutableStateFlow(0)
    val cachedSurahCount: StateFlow<Int> = _cachedSurahCount.asStateFlow()

    private val _masterAyahCount = MutableStateFlow(0)
    val masterAyahCount: StateFlow<Int> = _masterAyahCount.asStateFlow()

    val mushafSettingsFlow: StateFlow<com.example.model.MushafReaderSettings> = prefsStore.mushafReaderSettingsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT), com.example.model.MushafReaderSettings())

    val lastReadingTsMsFlow: StateFlow<Long> = prefsStore.lastReadingTsMsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT), 0L)

    val ayahNotesFlow: StateFlow<List<com.example.data.AyahNoteEntity>> = quranRepo.observeAyahNotes()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT), emptyList())

    val quranSourceMetasFlow: StateFlow<List<com.example.data.QuranSourceMetaEntity>> = quranRepo.observeSourceMetas()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT), emptyList())

    val quranAuditLogsFlow: StateFlow<List<com.example.data.QuranAuditLogEntity>> = quranRepo.observeAuditLogs()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT), emptyList())

    private val _lastIntegrityReport = MutableStateFlow<com.example.model.QuranIntegrityReport?>(null)
    val lastIntegrityReport: StateFlow<com.example.model.QuranIntegrityReport?> = _lastIntegrityReport.asStateFlow()

    private val _mushafDownloadEditionId = MutableStateFlow<String?>(null)
    val mushafDownloadEditionId: StateFlow<String?> = _mushafDownloadEditionId.asStateFlow()

    private val _mushafDownloadProgress = MutableStateFlow(0f)
    val mushafDownloadProgress: StateFlow<Float> = _mushafDownloadProgress.asStateFlow()

    private val _mushafDownloadStatus = MutableStateFlow("")
    val mushafDownloadStatus: StateFlow<String> = _mushafDownloadStatus.asStateFlow()

    private val mushafPageMemoryCache = java.util.Collections.synchronizedMap(
        object : LinkedHashMap<Int, List<AyahDetail>>(32, 0.75f, true) {
            override fun removeEldestEntry(eldest: MutableMap.MutableEntry<Int, List<AyahDetail>>?): Boolean = size > 48
        }
    )

    private var lastKnownValidEpochMs: Long = 0L
    private var lastSavedValidEpochMs: Long = 0L
    private var lastAutoTimeEnabled: Boolean = true
    private var lastCalculatedIsoDate: String = ""
    private var lastCalculatedTzId: String = ""
    private var lastCalculatedHijriOffset: Int = Int.MIN_VALUE
    private var latestCitySettingsMap: Map<String, CityPrayerSettings> = emptyMap()
    private var latestAppLanguage: String = "ar"

    private val _localClock = MutableStateFlow(
        LocalTimeEngine.buildSnapshot(
            cityTimeZoneId = WorldCityDatabase.fallbackCities().first().timeZoneId,
            hijriDayOffset = 0,
            nowMillis = System.currentTimeMillis()
        )
    )
    val localClock: StateFlow<LocalClockSnapshot> = _localClock.asStateFlow()

    private var lastLocationPref: StoredLocationPref = StoredLocationPref()

    private val _surahsState = MutableStateFlow<UiState<List<SurahInfo>>>(UiState.Loading)
    val surahsState: StateFlow<UiState<List<SurahInfo>>> = _surahsState.asStateFlow()

    private val _dailyAyahState = MutableStateFlow<UiState<AyahDetail>>(UiState.Loading)
    val dailyAyahState: StateFlow<UiState<AyahDetail>> = _dailyAyahState.asStateFlow()

    private val _prayerTimesState = MutableStateFlow<UiState<PrayerTimesData>>(UiState.Loading)
    val prayerTimesState: StateFlow<UiState<PrayerTimesData>> = _prayerTimesState.asStateFlow()

    private val _qiblaBearing = MutableStateFlow(0f)
    val qiblaBearing: StateFlow<Float> = _qiblaBearing.asStateFlow()

    private val _qiblaDistanceKm = MutableStateFlow(0.0)
    val qiblaDistanceKm: StateFlow<Double> = _qiblaDistanceKm.asStateFlow()

    private val _readerState = MutableStateFlow(ReaderUiState())
    val readerState: StateFlow<ReaderUiState> = _readerState.asStateFlow()

    private val _searchResults = MutableStateFlow<UiState<List<SearchMatch>>?>(null)
    val searchResults: StateFlow<UiState<List<SearchMatch>>?> = _searchResults.asStateFlow()

    private val _quizState = MutableStateFlow(QuizUiState())
    val quizState: StateFlow<QuizUiState> = _quizState.asStateFlow()

    private val _adminUsers = MutableStateFlow<List<UserProfile>>(emptyList())
    val adminUsers: StateFlow<List<UserProfile>> = _adminUsers.asStateFlow()

    private val _radioStations = MutableStateFlow<List<QuranRadioStation>>(AuthenticEditions.defaultRadios)
    val radioStations: StateFlow<List<QuranRadioStation>> = _radioStations.asStateFlow()

    private val _isLoadingRadios = MutableStateFlow(false)
    val isLoadingRadios: StateFlow<Boolean> = _isLoadingRadios.asStateFlow()

    private val _reciterVerifyStatus = MutableStateFlow<String?>(null)
    val reciterVerifyStatus: StateFlow<String?> = _reciterVerifyStatus.asStateFlow()

    private val _isVerifyingReciter = MutableStateFlow(false)
    val isVerifyingReciter: StateFlow<Boolean> = _isVerifyingReciter.asStateFlow()

    private val _toastMessage = MutableStateFlow<String?>(null)
    val toastMessage: StateFlow<String?> = _toastMessage.asStateFlow()

    init {
        // Public real-time global theme listener for BOTH guests (unauthenticated) and signed-in users.
        // Requires NO login to read `app_settings/theme`.
        publicThemeDb?.let { themeDb ->
            runCatching {
                globalThemeListenerReg?.remove()
                globalThemeListenerReg = com.example.model.GlobalPublishedThemeStore.observeRealtime(themeDb)
            }
            viewModelScope.launch {
                runCatching { com.example.model.GlobalPublishedThemeStore.syncFromFirestore(themeDb) }
            }
        }
        viewModelScope.launch {
            val savedLang = prefsStore.appLanguageFlow.first()
            if (isGuest) {
                guestRepo.ensureInitialized(defaultLanguage = savedLang)
            } else {
                val repo = cloudRepo ?: return@launch
                repo.ensureUserProfile(currentUserId, userDisplayName, userEmail)
                // Automatically and idempotently migrate any local Guest progress to Cloud
                val migRes = guestRepo.migrateToCloud(
                    targetUid = currentUserId,
                    displayName = userDisplayName,
                    email = userEmail,
                    firestoreRepo = repo
                )
                migRes.onSuccess { summary ->
                    if (summary.hadAnyChanges) {
                        showToast(
                            if (savedLang == "ar") "تم نقل بياناتك المحلية إلى حسابك السحابي بأمان"
                            else "Your local guest progress was synced to your account"
                        )
                    }
                }.onFailure { err ->
                    Log.w(TAG, "Guest migration deferred: ${err.message}")
                    showToast(
                        if (savedLang == "ar") "تعذر إكمال مزامنة بيانات الزائر الآن؛ بقيت بياناتك المحلية محفوظة بأمان"
                        else "Guest sync deferred; all local data remains safely preserved"
                    )
                }
                // Register current device for registered account management
                registerCurrentLinkedDevice(appVersion = "1.0")
                runCatching { repo.syncAudioQualityPolicy() }
                runCatching { repo.syncHomeTicker() }
                runCatching { repo.syncBrandLogoConfig() }
                runCatching { repo.syncThemePolicy() }
                runCatching {
                    tickerListenerRegs?.first?.remove()
                    tickerListenerRegs?.second?.remove()
                    tickerListenerRegs = repo.observeHomeTickerRealtime()
                }
                runCatching {
                    themePolicyListenerReg?.remove()
                    themePolicyListenerReg = repo.observeThemePolicyRealtime()
                }
            }
        }
        loadSurahs()
        loadDailyAyah()
        refreshCachedSurahCount()
        loadRadioStations()
        audioController.downloadManager.onDownloadFailed = { surah, msg ->
            showToast("فشل تحميل سورة $surah: $msg")
        }
        viewModelScope.launch {
            latestAppLanguage = prefsStore.appLanguageFlow.first()
            latestTimeFormatPref = prefsStore.timeFormatPrefFlow.first()
            val savedOffset = prefsStore.hijriDayOffsetFlow.first().coerceIn(-2, 2)
            _hijriDayOffset.value = savedOffset
            val savedLastValid = prefsStore.lastValidEpochMsFlow.first()
            lastKnownValidEpochMs = savedLastValid
            lastSavedValidEpochMs = savedLastValid

            val savedLoc = prefsStore.locationFlow.first()
            lastLocationPref = savedLoc
            val savedCity = savedLoc.toWorldCity()
            _activeCity.value = savedCity
            val savedMap = prefsStore.citySettingsMapFlow.first()
            latestCitySettingsMap = savedMap
            val settings = savedMap[savedCity.id] ?: CityPrayerSettings.forCity(savedCity)
            selectWorldCity(savedCity, usesFallback = savedLoc.isFallback, overrideSettings = settings, recordRecent = false)
        }
        // Keep local language, time format & city settings caches warm even before any UI screen subscribes
        viewModelScope.launch {
            prefsStore.citySettingsMapFlow.collect { latestCitySettingsMap = it }
        }
        viewModelScope.launch {
            prefsStore.timeFormatPrefFlow.collect { latestTimeFormatPref = it }
        }
        viewModelScope.launch {
            profileState.collect { ui ->
                val lang = (ui as? UiState.Success)?.data?.language ?: return@collect
                if (lang != latestAppLanguage) {
                    latestAppLanguage = lang
                    prefsStore.saveAppLanguage(lang)
                }
            }
        }
        // Keep local notification accent color synced cleanly outside combine()
        viewModelScope.launch {
            activeSeasonTheme.collect { resolved ->
                prefsStore.saveSeasonAccentArgbSync(parseArgbFromHex(resolved.season.primaryHex))
            }
        }
        // Restore opt-in cloud theme preference on signed-in launch (offline safe)
        if (!isGuest) {
            viewModelScope.launch {
                val syncEnabled = prefsStore.cloudThemeSyncEnabledFlow.first()
                if (syncEnabled) {
                    cloudRepo?.fetchUserThemePreferenceCloud(currentUserId)?.onSuccess { synced ->
                        if (synced != null) {
                            prefsStore.saveUserAppearancePreference(
                                mode = synced.first,
                                manualSeasonKey = synced.second.ifBlank { null },
                                polarity = synced.third
                            )
                        }
                    }
                }
            }
        }
        // Sync admin-published Hijri offset & seasonal config into local DataStore without wiping cached themes
        viewModelScope.launch {
            appConfigState.collect { ui ->
                val cfg = (ui as? UiState.Success)?.data ?: return@collect
                val remoteOffset = cfg.hijriDayOffset.toInt().coerceIn(-2, 2)
                if (remoteOffset != _hijriDayOffset.value) {
                    _hijriDayOffset.value = remoteOffset
                    prefsStore.saveHijriDayOffset(remoteOffset)
                    refreshLocalTimeAndPrayers(context = null, forceRecalc = true)
                }
                val currentSeasons = (seasonsState.value as? UiState.Success)?.data.orEmpty()
                if (currentSeasons.isNotEmpty()) {
                    prefsStore.saveCachedSeasonalState(
                        seasons = currentSeasons,
                        adminMode = cfg.seasonMode,
                        adminManualKey = cfg.manualSeasonKey
                    )
                } else {
                    prefsStore.updateCachedAdminSeasonMode(
                        adminMode = cfg.seasonMode,
                        adminManualKey = cfg.manualSeasonKey
                    )
                }
            }
        }
        viewModelScope.launch {
            seasonsState.collect { sUi ->
                val remoteSeasons = (sUi as? UiState.Success)?.data ?: return@collect
                if (remoteSeasons.isNotEmpty()) {
                    val cfg = (appConfigState.value as? UiState.Success)?.data
                    prefsStore.saveCachedSeasonalState(
                        seasons = remoteSeasons,
                        adminMode = cfg?.seasonMode,
                        adminManualKey = cfg?.manualSeasonKey
                    )
                }
            }
        }
        audioController.onSavePosition = { surah, title, ayah, reciter, posMs ->
            viewModelScope.launch {
                prefsStore.saveAudioPosition(surah, title, ayah, reciter, posMs)
            }
        }
        audioController.onSurahFinished = { nextSurah ->
            val surahList = (_surahsState.value as? UiState.Success)?.data.orEmpty()
            val surah = surahList.firstOrNull { it.number == nextSurah }
            if (surah != null) {
                val reciter = audioState.value.reciterEdition
                val opt = allReciters().firstOrNull { it.id == reciter }
                val reciterName = opt?.nameAr ?: reciter
                audioController.playSurah(
                    surahNumber = surah.number,
                    surahTitle = surah.nameAr,
                    reciterEdition = reciter,
                    reciterName = reciterName,
                    riwayah = opt?.riwayah ?: "حفص عن عاصم",
                    customSourceUrl = opt?.sourceUrl.orEmpty()
                )
            }
        }
    }

    fun clearToast() { _toastMessage.value = null }
    fun showToast(msg: String) { _toastMessage.value = msg }

    fun currentProfile(): UserProfile =
        (profileState.value as? UiState.Success)?.data ?: UserProfile(
            userId = currentUserId,
            displayName = if (isGuest) "" else userDisplayName,
            email = if (isGuest) "" else userEmail,
            role = if (isGuest) "guest" else "user",
            language = latestAppLanguage
        )

    fun allReciters(): List<EditionOption> {
        val remote = (remoteRecitersState.value as? UiState.Success)?.data
            ?.filter { it.active }
            ?.map {
                EditionOption(
                    id = it.editionId,
                    nameAr = it.nameAr,
                    nameEn = it.nameEn,
                    subtitle = it.style,
                    riwayah = it.riwayah.ifBlank { "حفص عن عاصم" },
                    sourceUrl = it.sourceUrl,
                    photoUrl = it.photoUrl,
                    licenseInfo = it.licenseInfo.ifBlank { "Islamic Network / Tanzil" },
                    verified = it.verified,
                    bitrate = it.bitrate,
                    lowQualityUrl = it.lowQualityUrl,
                    mediumQualityUrl = it.mediumQualityUrl,
                    highQualityUrl = it.highQualityUrl,
                    lowBitrate = it.lowBitrate.toInt(),
                    mediumBitrate = it.mediumBitrate.toInt(),
                    highBitrate = it.highBitrate.toInt(),
                    audioFormat = it.audioFormat.ifBlank { "mp3" }
                )
            }
            .orEmpty()
        val merged = linkedMapOf<String, EditionOption>()
        AuthenticEditions.defaultReciters.forEach { merged[it.id] = it }
        remote.forEach { merged[it.id] = it }
        return merged.values.toList()
    }

    fun loadSurahs() {
        _surahsState.value = UiState.Loading
        viewModelScope.launch {
            quranRepo.getAllSurahs()
                .onSuccess { _surahsState.value = UiState.Success(it.data) }
                .onFailure { _surahsState.value = UiState.Error(it.localizedMessage ?: "Failed to load surahs") }
        }
    }

    fun loadDailyAyah() {
        _dailyAyahState.value = UiState.Loading
        viewModelScope.launch {
            quranRepo.getDailyAyah()
                .onSuccess { _dailyAyahState.value = UiState.Success(it) }
                .onFailure { _dailyAyahState.value = UiState.Error(it.localizedMessage ?: "Offline") }
        }
    }

    fun refreshCachedSurahCount() {
        viewModelScope.launch {
            _cachedSurahCount.value = quranRepo.getCachedSurahCount()
            _masterAyahCount.value = quranRepo.getMasterAyahCount()
        }
    }

    fun loadRadioStations(isArabic: Boolean = true) {
        if (_isLoadingRadios.value) return
        _isLoadingRadios.value = true
        viewModelScope.launch {
            try {
                val lang = if (isArabic) "ar" else "en"
                val resp = NetworkModule.mp3QuranApi.getRadios(lang)
                val merged = linkedMapOf<String, QuranRadioStation>()
                AuthenticEditions.defaultRadios.forEach { merged[it.streamUrl] = it }
                resp.radios.forEach { dto ->
                    val normalized = AudioUrlResolver.normalizeHttpsStreamUrl(dto.url)
                    if (normalized != null && dto.name.isNotBlank() && !merged.containsKey(normalized)) {
                        merged[normalized] = QuranRadioStation(
                            id = "mp3q_${dto.id}",
                            nameAr = dto.name.trim(),
                            nameEn = dto.name.trim(),
                            streamUrl = normalized,
                            category = "live"
                        )
                    }
                }
                _radioStations.value = merged.values.toList()
            } catch (e: Exception) {
                if (e is CancellationException) throw e
                Log.w(TAG, "Radio API unavailable, keeping verified defaults", e)
            } finally {
                _isLoadingRadios.value = false
            }
        }
    }

    fun playRadio(station: QuranRadioStation) {
        audioController.playRadioStation(
            station = station,
            allStations = _radioStations.value,
            isArabic = currentProfile().language == "ar"
        )
    }

    fun resumeSavedAudio() {
        val pos = savedAudioPosFlow.value
        if (pos.surahTitle.isBlank()) return
        val opt = allReciters().firstOrNull { it.id == pos.reciterEdition }
        val reciterName = opt?.nameAr ?: pos.reciterEdition
        audioController.playSurah(
            surahNumber = pos.surahNumber,
            surahTitle = pos.surahTitle.substringBefore(" •"),
            reciterEdition = pos.reciterEdition,
            reciterName = reciterName,
            startPositionMs = pos.positionMs,
            riwayah = opt?.riwayah ?: "حفص عن عاصم",
            customSourceUrl = opt?.sourceUrl.orEmpty()
        )
    }

    fun initWorldCities(context: Context) {
        val appCtx = context.applicationContext
        appContextRef = appCtx
        if (_notifDaoFlow.value == null) {
            _notifDaoFlow.value = NotificationCenterDb.getInstance(appCtx).notificationDao()
        }
        if (_encRepo == null) {
            val encRepo = com.example.data.EncyclopediaRepository(
                com.example.data.EncyclopediaDb.getInstance(appCtx).encyclopediaDao()
            )
            _encRepo = encRepo
            encyclopedia.attachLocalRepo(encRepo)
        }
        weather.attachContext(appCtx)
        appUpdates.attachContext(appCtx)
        viewModelScope.launch(kotlinx.coroutines.Dispatchers.IO) {
            val loaded = WorldCityDatabase.loadCities(appCtx)
            _bundledCities.value = loaded
            runCatching {
                NoorNotificationOrchestrator.rescheduleAllOffline(appCtx, reason = "app_init")
            }
        }
    }

    fun updatePrayerCalcMethod(methodId: String, context: Context? = null) {
        val city = _activeCity.value
        val cur = citySettingsMap.value[city.id] ?: CityPrayerSettings.forCity(city)
        updateCitySettings(city.id, cur.copy(calcMethodId = methodId), context)
        viewModelScope.launch { prefsStore.saveCalcMethod(methodId) }
    }

    fun updateAsrMadhab(madhabId: String, context: Context? = null) {
        val city = _activeCity.value
        val cur = citySettingsMap.value[city.id] ?: CityPrayerSettings.forCity(city)
        updateCitySettings(city.id, cur.copy(asrMadhabId = madhabId), context)
        viewModelScope.launch { prefsStore.saveAsrMadhab(madhabId) }
    }

    fun updateWeeklyHifzGoal(pages: Int) {
        viewModelScope.launch {
            prefsStore.saveWeeklyHifzGoal(pages)
        }
    }

    fun setShowRamadanCountdown(show: Boolean) {
        viewModelScope.launch {
            prefsStore.saveShowRamadanCountdown(show)
            val isAr = currentProfile().language == "ar"
            showToast(
                if (show) (if (isAr) "تم إظهار عداد رمضان في الصفحة الرئيسية" else "Ramadan countdown shown on Home")
                else (if (isAr) "تم إخفاء عداد رمضان — يمكنك إعادة إظهاره من الإعدادات" else "Ramadan countdown hidden — re-enable in Settings")
            )
        }
    }

    fun setRamadanNotifEnabled(enabled: Boolean, context: Context) {
        viewModelScope.launch {
            prefsStore.saveRamadanNotifEnabled(enabled)
            syncRamadanNotifications(context, enabled)
            val isAr = currentProfile().language == "ar"
            showToast(
                if (enabled) (if (isAr) "تم تفعيل إشعارات اقتراب شهر رمضان" else "Ramadan approach reminders enabled")
                else (if (isAr) "تم إيقاف إشعارات شهر رمضان" else "Ramadan reminders disabled")
            )
        }
    }

    fun syncRamadanNotifications(context: Context, enabledOverride: Boolean? = null) {
        val cfg = (appConfigState.value as? UiState.Success)?.data
        val info = com.example.model.RamadanCountdownCalculator.calculate(
            nowMillis = System.currentTimeMillis(),
            timeZoneId = _activeCity.value.timeZoneId,
            adminStartDateIso = cfg?.ramadanStartDate.orEmpty(),
            adminEndDateIso = cfg?.ramadanEndDate.orEmpty(),
            adminConfirmed = cfg?.ramadanConfirmed == true
        )
        com.example.data.RamadanNotificationScheduler.scheduleMilestones(
            context = context,
            info = info,
            timeZoneId = _activeCity.value.timeZoneId,
            enabled = enabledOverride ?: ramadanNotifEnabled.value,
            isArabic = currentProfile().language == "ar"
        )
    }

    fun loadSavedOfflineImsakiyahs(context: Context) {
        viewModelScope.launch(kotlinx.coroutines.Dispatchers.IO) {
            _savedOfflineImsakiyahs.value = com.example.data.ImsakiyahOfflineStore.listSaved(context)
        }
    }

    fun saveImsakiyahOffline(context: Context, schedule: com.example.model.ImsakiyahSchedule, silent: Boolean = false) {
        viewModelScope.launch(kotlinx.coroutines.Dispatchers.IO) {
            val res = com.example.data.ImsakiyahOfflineStore.save(context, schedule)
            if (res.isSuccess) {
                _savedOfflineImsakiyahs.value = com.example.data.ImsakiyahOfflineStore.listSaved(context)
                if (!silent) {
                    val isAr = currentProfile().language == "ar"
                    showToast(
                        if (isAr) "تم حفظ إمساكية ${schedule.cityNameAr} للاستخدام دون إنترنت"
                        else "Saved ${schedule.cityNameEn} Imsakiyah for offline use"
                    )
                }
            } else if (!silent) {
                showToast(if (currentProfile().language == "ar") "تعذر حفظ الإمساكية" else "Failed to save Imsakiyah")
            }
        }
    }

    fun deleteOfflineImsakiyah(context: Context, cityId: String, hijriYear: Int) {
        viewModelScope.launch(kotlinx.coroutines.Dispatchers.IO) {
            com.example.data.ImsakiyahOfflineStore.delete(context, cityId, hijriYear)
            _savedOfflineImsakiyahs.value = com.example.data.ImsakiyahOfflineStore.listSaved(context)
            showToast(if (currentProfile().language == "ar") "تم حذف الإمساكية المحفوظة" else "Deleted saved Imsakiyah")
        }
    }

    fun updateImsakiyahAlertPrefs(
        context: Context,
        imsakLeadMin: Int,
        suhoorEnabled: Boolean,
        suhoorWakeLeadMinutes: Int,
        iftarEnabled: Boolean,
        preMaghribMinutes: Int,
        schedule: com.example.model.ImsakiyahSchedule
    ) {
        viewModelScope.launch {
            prefsStore.saveImsakiyahAlertPrefs(
                imsakLeadMin = imsakLeadMin,
                suhoorEnabled = suhoorEnabled,
                suhoorWakeLeadMin = suhoorWakeLeadMinutes,
                iftarEnabled = iftarEnabled,
                preMaghribMin = preMaghribMinutes
            )
            com.example.data.ImsakiyahNotificationScheduler.scheduleNextAlerts(
                context = context,
                schedule = schedule,
                suhoorEnabled = suhoorEnabled,
                suhoorWakeLeadMinutes = suhoorWakeLeadMinutes,
                iftarEnabled = iftarEnabled,
                preMaghribMinutes = preMaghribMinutes,
                isArabic = currentProfile().language == "ar",
                use24Hour = currentUse24Hour()
            )
            showToast(
                if (currentProfile().language == "ar") "تم تحديث إعدادات وتنبيهات الإمساكية"
                else "Imsakiyah settings and alerts updated"
            )
        }
    }

    fun syncImsakiyahAlerts(context: Context, schedule: com.example.model.ImsakiyahSchedule) {
        com.example.data.ImsakiyahNotificationScheduler.scheduleNextAlerts(
            context = context,
            schedule = schedule,
            suhoorEnabled = suhoorAlertEnabled.value,
            suhoorWakeLeadMinutes = suhoorWakeLeadMin.value,
            iftarEnabled = iftarAlertEnabled.value,
            preMaghribMinutes = preMaghribAlertMin.value,
            isArabic = currentProfile().language == "ar",
            use24Hour = currentUse24Hour()
        )
    }

    fun updateCitySettings(cityId: String, newSettings: CityPrayerSettings, context: Context? = null) {
        viewModelScope.launch {
            val updatedMap = latestCitySettingsMap.toMutableMap().apply {
                put(cityId, newSettings)
            }
            latestCitySettingsMap = updatedMap
            prefsStore.saveCitySettingsMap(updatedMap)
            prefsStore.saveCalcMethod(newSettings.calcMethodId)
            prefsStore.saveAsrMadhab(newSettings.asrMadhabId)
            val city = _activeCity.value
            if (city.id == cityId) {
                val calc = OfflinePrayerCalculator.calculateForCity(
                    city = city,
                    settings = newSettings,
                    usesFallbackLocation = lastLocationPref.isFallback,
                    hijriDayOffset = _hijriDayOffset.value
                )
                _prayerTimesState.value = UiState.Success(calc)
                lastCalculatedIsoDate = LocalTimeEngine.todayIsoInTimeZone(city.timeZoneId)
                lastCalculatedTzId = LocalTimeEngine.resolveTimeZone(city.timeZoneId).id
                lastCalculatedHijriOffset = _hijriDayOffset.value
                viewModelScope.launch(kotlinx.coroutines.Dispatchers.IO) {
                    runCatching {
                        val cache30d = OfflinePrayerCalculator.calculateNext30Days(city, newSettings, _hijriDayOffset.value)
                        prefsStore.savePrayerScheduleCache(cache30d)
                    }
                }
                context?.let {
                    PrayerAlarmScheduler.scheduleAll(
                        context = it,
                        city = city,
                        todayTimes = calc,
                        settings = newSettings,
                        isArabic = latestAppLanguage == "ar",
                        hijriDayOffset = _hijriDayOffset.value,
                        reason = "settings_updated",
                        use24Hour = currentUse24Hour()
                    )
                    runCatching {
                        NoorNotificationOrchestrator.rescheduleAllOffline(it, "prayer_settings_updated")
                    }
                }
            }
        }
    }

    /**
     * Re-reads the device's local clock (`System.currentTimeMillis()`), checks clock health,
     * refreshes Gregorian & Umm al-Qura Hijri dates for the active city's IANA timezone,
     * and recalculates prayer times + reschedules alarms on resume, midnight rollover,
     * timezone shift, or manual date/time change — 100% offline.
     */
    fun refreshLocalTimeAndPrayers(context: Context? = null, forceRecalc: Boolean = false) {
        context?.let { refreshDeviceTimeFormat(it) }
        val nowMs = System.currentTimeMillis()
        _themeClockTickMinute.value = nowMs / 60_000L
        val autoTime = context?.let { LocalTimeEngine.isAutoTimeEnabled(it) } ?: lastAutoTimeEnabled
        lastAutoTimeEnabled = autoTime
        val city = _activeCity.value
        val offset = _hijriDayOffset.value

        val snapshot = LocalTimeEngine.buildSnapshot(
            cityTimeZoneId = city.timeZoneId,
            hijriDayOffset = offset,
            nowMillis = nowMs,
            lastKnownValidEpochMillis = lastKnownValidEpochMs,
            autoTimeEnabled = autoTime
        )
        _localClock.value = snapshot

        val yearInt = snapshot.gregorianIso.take(4).toIntOrNull() ?: 0
        if (autoTime && yearInt in LocalTimeEngine.MIN_SANE_YEAR..LocalTimeEngine.MAX_SANE_YEAR && nowMs > lastKnownValidEpochMs) {
            lastKnownValidEpochMs = nowMs
            if (forceRecalc || nowMs - lastSavedValidEpochMs >= 60_000L) {
                lastSavedValidEpochMs = nowMs
                viewModelScope.launch { prefsStore.saveLastValidEpochMs(nowMs) }
            }
        }

        val needsRecalc = forceRecalc ||
            snapshot.gregorianIso != lastCalculatedIsoDate ||
            snapshot.cityTimeZoneId != lastCalculatedTzId ||
            offset != lastCalculatedHijriOffset

        if (needsRecalc) {
            val settings = latestCitySettingsMap[city.id] ?: CityPrayerSettings.forCity(city)
            val calc = OfflinePrayerCalculator.calculateForCity(
                city = city,
                settings = settings,
                usesFallbackLocation = lastLocationPref.isFallback,
                hijriDayOffset = offset
            )
            _prayerTimesState.value = UiState.Success(calc)
            lastCalculatedIsoDate = snapshot.gregorianIso
            lastCalculatedTzId = snapshot.cityTimeZoneId
            lastCalculatedHijriOffset = offset
            viewModelScope.launch(kotlinx.coroutines.Dispatchers.IO) {
                runCatching {
                    val cache30d = OfflinePrayerCalculator.calculateNext30Days(city, settings, offset, nowMs)
                    prefsStore.savePrayerScheduleCache(cache30d)
                }
            }

            context?.let { ctx ->
                PrayerAlarmScheduler.scheduleAll(
                    context = ctx,
                    city = city,
                    todayTimes = calc,
                    settings = settings,
                    isArabic = latestAppLanguage == "ar",
                    hijriDayOffset = offset,
                    reason = if (forceRecalc) "time_or_resume_refresh" else "date_or_tz_rollover",
                    use24Hour = currentUse24Hour()
                )
                viewModelScope.launch(kotlinx.coroutines.Dispatchers.IO) {
                    runCatching {
                        NoorNotificationOrchestrator.rescheduleAllOffline(
                            ctx,
                            reason = if (forceRecalc) "time_or_resume_refresh" else "date_or_tz_rollover"
                        )
                    }
                }
            }
        }
    }

    fun togglePrayerAdhanAlert(prayerKey: String, enabled: Boolean, context: Context) {
        val city = _activeCity.value
        val cur = latestCitySettingsMap[city.id] ?: CityPrayerSettings.forCity(city)
        updateCitySettings(city.id, cur.withPrayerEnabled(prayerKey, enabled), context)
    }

    fun toggleFavoriteCity(city: WorldCity) {
        viewModelScope.launch {
            val current = favoriteCities.value.toMutableList()
            val existingIdx = current.indexOfFirst { it.id == city.id }
            val added = if (existingIdx >= 0) {
                current.removeAt(existingIdx)
                false
            } else {
                current.add(0, city)
                true
            }
            prefsStore.saveFavoriteCities(current)
            val isAr = currentProfile().language == "ar"
            showToast(
                if (added) {
                    if (isAr) "تمت إضافة ${city.nameAr} إلى المدن المفضلة" else "${city.nameEn} added to favorites"
                } else {
                    if (isAr) "تمت إزالة ${city.nameAr} من المفضلة" else "${city.nameEn} removed from favorites"
                }
            )
        }
    }

    fun clearRecentCities() {
        viewModelScope.launch {
            prefsStore.saveRecentCities(emptyList())
            val isAr = currentProfile().language == "ar"
            showToast(if (isAr) "تم مسح آخر المدن المستخدمة" else "Recent cities cleared")
        }
    }

    fun selectWorldCity(
        city: WorldCity,
        usesFallback: Boolean = false,
        context: Context? = null,
        overrideSettings: CityPrayerSettings? = null,
        recordRecent: Boolean = true
    ) {
        _activeCity.value = city
        lastLocationPref = StoredLocationPref(
            cityId = city.id,
            countryCode = city.countryCode,
            countryAr = city.countryAr,
            countryEn = city.countryEn,
            regionAr = city.regionAr,
            regionEn = city.regionEn,
            latitude = city.latitude,
            longitude = city.longitude,
            labelAr = city.nameAr,
            labelEn = city.nameEn,
            timeZoneId = city.timeZoneId,
            defaultMethodId = city.defaultMethodId,
            isFallback = usesFallback,
            isCustomGps = city.isCustomGps,
            elevationMeters = city.elevationMeters,
            zoneAr = city.zoneAr,
            zoneEn = city.zoneEn,
            districtAr = city.districtAr,
            districtEn = city.districtEn
        )
        _qiblaBearing.value = prayerRepo.calculateQiblaBearing(city.latitude, city.longitude)
        _qiblaDistanceKm.value = prayerRepo.distanceToKaabaKm(city.latitude, city.longitude)

        viewModelScope.launch {
            prefsStore.saveWorldCity(city, usesFallback)
            if (recordRecent && !usesFallback) {
                val curRecents = prefsStore.recentCitiesFlow.first()
                prefsStore.saveRecentCities(WorldCityDatabase.pushRecentCity(curRecents, city))
            }
            val map = prefsStore.citySettingsMapFlow.first()
            val settings = overrideSettings ?: map[city.id] ?: CityPrayerSettings.forCity(city)
            prefsStore.saveCalcMethod(settings.calcMethodId)
            prefsStore.saveAsrMadhab(settings.asrMadhabId)

            // Instant 100% offline astronomical calculation (exact IANA timezone, DST & local Hijri)
            val offset = _hijriDayOffset.value
            val offlineResult = OfflinePrayerCalculator.calculateForCity(
                city = city,
                settings = settings,
                usesFallbackLocation = usesFallback,
                hijriDayOffset = offset
            )
            _prayerTimesState.value = UiState.Success(offlineResult)
            val nowSnap = LocalTimeEngine.buildSnapshot(
                cityTimeZoneId = city.timeZoneId,
                hijriDayOffset = offset,
                nowMillis = System.currentTimeMillis(),
                lastKnownValidEpochMillis = lastKnownValidEpochMs,
                autoTimeEnabled = context?.let { LocalTimeEngine.isAutoTimeEnabled(it) } ?: lastAutoTimeEnabled
            )
            _localClock.value = nowSnap
            lastCalculatedIsoDate = nowSnap.gregorianIso
            lastCalculatedTzId = nowSnap.cityTimeZoneId
            lastCalculatedHijriOffset = offset
            viewModelScope.launch(kotlinx.coroutines.Dispatchers.IO) {
                runCatching {
                    val cache30d = OfflinePrayerCalculator.calculateNext30Days(city, settings, offset)
                    prefsStore.savePrayerScheduleCache(cache30d)
                }
            }

            context?.let {
                PrayerAlarmScheduler.scheduleAll(
                    context = it,
                    city = city,
                    todayTimes = offlineResult,
                    settings = settings,
                    isArabic = latestAppLanguage == "ar",
                    hijriDayOffset = offset,
                    reason = "city_changed",
                    use24Hour = currentUse24Hour()
                )
                runCatching {
                    NoorNotificationOrchestrator.rescheduleAllOffline(it, reason = "city_changed")
                }
            }
        }
    }

    fun applyGpsLocation(
        lat: Double,
        lng: Double,
        labelAr: String,
        labelEn: String,
        timeZoneId: String,
        countryCode: String = "",
        countryAr: String = "",
        countryEn: String = "",
        regionAr: String = "",
        regionEn: String = "",
        context: Context? = null,
        elevationMeters: Double = 0.0
    ) {
        val nearest = WorldCityDatabase.nearestCity(worldCities.value, lat, lng)
        val distToNearestKm = nearest?.let {
            WorldCityDatabase.haversineKm(lat, lng, it.latitude, it.longitude)
        } ?: Double.MAX_VALUE
        val inheritNearestMeta = nearest != null && distToNearestKm <= 60.0
        val useNearestTz = nearest != null && distToNearestKm <= 100.0 && nearest.timeZoneId.isNotBlank()
        val resolvedCc = countryCode.ifBlank { nearest?.countryCode.orEmpty() }.ifBlank { "XX" }
        val resolvedTz = if (useNearestTz) nearest!!.timeZoneId
        else timeZoneId.ifBlank { java.util.TimeZone.getDefault().id }
        val resolvedElev = when {
            elevationMeters > 0.0 -> elevationMeters.coerceIn(0.0, 9000.0)
            inheritNearestMeta -> nearest!!.elevationMeters
            else -> 0.0
        }
        val gpsCity = WorldCity(
            id = "gps_current",
            countryCode = resolvedCc,
            countryAr = countryAr.ifBlank { nearest?.countryAr.orEmpty() },
            countryEn = countryEn.ifBlank { nearest?.countryEn.orEmpty() },
            regionAr = regionAr.ifBlank { nearest?.regionAr.orEmpty() },
            regionEn = regionEn.ifBlank { nearest?.regionEn.orEmpty() },
            nameAr = labelAr.ifBlank { nearest?.nameAr ?: "موقعي الحالي" },
            nameEn = labelEn.ifBlank { nearest?.nameEn ?: "My Location" },
            latitude = lat,
            longitude = lng,
            timeZoneId = resolvedTz,
            defaultMethodId = WorldCityDatabase.defaultMethodForCountry(resolvedCc),
            isCustomGps = true,
            elevationMeters = resolvedElev,
            zoneAr = if (inheritNearestMeta) nearest!!.zoneAr else "",
            zoneEn = if (inheritNearestMeta) nearest!!.zoneEn else "",
            districtAr = if (inheritNearestMeta) nearest!!.districtAr else "",
            districtEn = if (inheritNearestMeta) nearest!!.districtEn else ""
        )
        selectWorldCity(gpsCity, usesFallback = false, context = context, recordRecent = true)
    }

    fun searchRemoteCities(query: String, isArabic: Boolean) {
        val trimmed = query.trim()
        remoteCitySearchJob?.cancel()
        if (trimmed.length < 2) {
            _remoteCityResults.value = emptyList()
            _remoteCitySearchError.value = null
            _isSearchingRemoteCities.value = false
            return
        }
        _isSearchingRemoteCities.value = true
        _remoteCitySearchError.value = null
        remoteCitySearchJob = viewModelScope.launch {
            prayerRepo.searchRemoteCities(trimmed, isArabic)
                .onSuccess { list ->
                    _remoteCityResults.value = list
                    if (list.isEmpty()) {
                        _remoteCitySearchError.value = if (isArabic) "لم يتم العثور على نتائج عبر الإنترنت" else "No online results found"
                    }
                }
                .onFailure { err ->
                    if (err is CancellationException) throw err
                    _remoteCitySearchError.value = if (isArabic) "البحث عن المدن الصغيرة يحتاج اتصال إنترنت" else "Online city search requires internet"
                }
            _isSearchingRemoteCities.value = false
        }
    }

    fun clearRemoteCitySearch() {
        remoteCitySearchJob?.cancel()
        _remoteCityResults.value = emptyList()
        _remoteCitySearchError.value = null
        _isSearchingRemoteCities.value = false
    }

    fun loadPrayerTimes(city: CityPreset, usesFallback: Boolean = false) {
        val match = worldCities.value.firstOrNull { it.id == city.id } ?: WorldCity(
            id = city.id,
            nameAr = city.nameAr,
            nameEn = city.nameEn,
            latitude = city.latitude,
            longitude = city.longitude,
            timeZoneId = java.util.TimeZone.getDefault().id
        )
        selectWorldCity(match, usesFallback)
    }

    fun loadPrayerTimesByCoords(lat: Double, lng: Double, labelAr: String, labelEn: String, usesFallback: Boolean = false) {
        applyGpsLocation(lat, lng, labelAr, labelEn, java.util.TimeZone.getDefault().id)
    }

    fun openSurah(surahNumber: Int, scrollToAyah: Int? = null, openPageMode: Boolean = false, targetPage: Int? = null) {
        val safeSurah = surahNumber.coerceIn(1, 114)
        val surahList = (_surahsState.value as? UiState.Success)?.data.orEmpty()
        val info = surahList.firstOrNull { it.number == safeSurah }
        val profile = currentProfile()
        _readerState.update {
            it.copy(
                isOpen = true,
                surahNumber = safeSurah,
                surahNameAr = info?.nameAr ?: "سورة $safeSurah",
                surahNameEn = info?.nameEn ?: "Surah $safeSurah",
                isLoading = true,
                pageMode = openPageMode,
                currentPage = targetPage ?: it.currentPage,
                errorMessage = null,
                targetAyahScroll = scrollToAyah,
                revealedAyahs = emptySet()
            )
        }
        viewModelScope.launch {
            if (openPageMode && targetPage != null) {
                quranRepo.getMushafPage(targetPage)
                    .onSuccess { pageAyahs ->
                        val first = pageAyahs.firstOrNull()
                        _readerState.update {
                            it.copy(
                                isLoading = false,
                                pageAyahs = pageAyahs,
                                currentPage = targetPage,
                                surahNumber = first?.surahNumber ?: safeSurah,
                                surahNameAr = first?.surahNameAr ?: it.surahNameAr
                            )
                        }
                        saveLastPosition(first?.surahNumber ?: safeSurah, first?.numberInSurah ?: 1, targetPage)
                    }
                    .onFailure { e ->
                        _readerState.update { it.copy(isLoading = false, errorMessage = e.localizedMessage) }
                    }
            } else {
                quranRepo.getSurahWithEditions(
                    safeSurah,
                    profile.selectedTafsirId,
                    profile.selectedTranslationId
                ).onSuccess { loaded ->
                    val first = loaded.data.firstOrNull()
                    val ayahPage = if (scrollToAyah != null) {
                        loaded.data.firstOrNull { it.numberInSurah == scrollToAyah }?.page ?: first?.page ?: 1
                    } else first?.page ?: 1
                    _readerState.update {
                        it.copy(
                            isLoading = false,
                            ayahs = loaded.data,
                            isOfflineCache = loaded.fromOfflineCache,
                            currentPage = ayahPage
                        )
                    }
                    saveLastPosition(safeSurah, scrollToAyah ?: 1, ayahPage)
                    refreshCachedSurahCount()
                }.onFailure { e ->
                    _readerState.update { it.copy(isLoading = false, errorMessage = e.localizedMessage) }
                }
            }
        }
    }

    fun openMushafPage(page: Int) {
        val safePage = page.coerceIn(1, 604)
        _readerState.update {
            it.copy(isOpen = true, pageMode = true, currentPage = safePage, isLoading = true, errorMessage = null)
        }
        viewModelScope.launch {
            quranRepo.getMushafPage(safePage)
                .onSuccess { ayahs ->
                    val first = ayahs.firstOrNull()
                    _readerState.update {
                        it.copy(
                            isLoading = false,
                            pageAyahs = ayahs,
                            currentPage = safePage,
                            surahNumber = first?.surahNumber ?: it.surahNumber,
                            surahNameAr = first?.surahNameAr ?: it.surahNameAr,
                            surahNameEn = first?.surahNameEn ?: it.surahNameEn
                        )
                    }
                    saveLastPosition(first?.surahNumber ?: 1, first?.numberInSurah ?: 1, safePage)
                    if (isGuest) {
                        guestRepo.logReadingProgress(addedPages = 1, addedAyahs = ayahs.size)
                    } else {
                        cloudRepo?.logReadingProgress(currentUserId, addedPages = 1, addedAyahs = ayahs.size)
                    }
                }
                .onFailure { e ->
                    _readerState.update { it.copy(isLoading = false, errorMessage = e.localizedMessage) }
                }
        }
    }

    fun openJuz(juz: Int) {
        val safeJuz = juz.coerceIn(1, com.example.model.MadinahMushafReference.EXPECTED_JUZ)
        viewModelScope.launch {
            quranRepo.getJuzStartSurahAndPage(safeJuz)
                .onSuccess { (_, page) -> openMushafPage(page) }
                .onFailure { openMushafPage(com.example.model.MadinahMushafReference.startPageForJuz(safeJuz)) }
        }
    }

    fun openHizb(hizb: Int) {
        val safeHizb = hizb.coerceIn(1, com.example.model.MadinahMushafReference.EXPECTED_HIZB)
        openMushafPage(com.example.model.MadinahMushafReference.startPageForHizb(safeHizb))
    }

    suspend fun loadPageForPager(page: Int): Result<List<AyahDetail>> {
        val safePage = page.coerceIn(1, com.example.model.MadinahMushafReference.EXPECTED_PAGES)
        mushafPageMemoryCache[safePage]?.let { return Result.success(it) }
        return quranRepo.getMushafPage(safePage).onSuccess { list ->
            if (list.isNotEmpty()) mushafPageMemoryCache[safePage] = list
        }
    }

    suspend fun loadAyahCommentary(ayah: AyahDetail): Pair<String, String> {
        val profile = currentProfile()
        return quranRepo.getAyahCommentary(
            globalNumber = ayah.globalNumber,
            surahNumber = ayah.surahNumber,
            numberInSurah = ayah.numberInSurah,
            tafsirEdition = profile.selectedTafsirId,
            translationEdition = profile.selectedTranslationId
        )
    }

    fun updateMushafSettings(transform: (com.example.model.MushafReaderSettings) -> com.example.model.MushafReaderSettings) {
        val next = transform(mushafSettingsFlow.value)
        viewModelScope.launch { prefsStore.saveMushafReaderSettings(next) }
    }

    fun setCurrentMushafPageOnly(page: Int, surahNumber: Int = 0, surahNameAr: String = "", surahNameEn: String = "", firstAyah: Int = 1) {
        val safePage = page.coerceIn(1, com.example.model.MadinahMushafReference.EXPECTED_PAGES)
        _readerState.update {
            it.copy(
                currentPage = safePage,
                surahNumber = if (surahNumber > 0) surahNumber else it.surahNumber,
                surahNameAr = surahNameAr.ifBlank { it.surahNameAr },
                surahNameEn = surahNameEn.ifBlank { it.surahNameEn }
            )
        }
        if (surahNumber > 0) {
            saveLastPosition(surahNumber, firstAyah, safePage)
        }
    }

    fun saveAyahNote(ayah: AyahDetail, noteText: String, isFavorite: Boolean, needsReview: Boolean) {
        viewModelScope.launch {
            quranRepo.saveAyahNote(ayah, noteText, isFavorite, needsReview)
            showToast(if (currentProfile().language == "ar") "تم حفظ الملاحظة محلياً" else "Note saved offline")
        }
    }

    fun toggleAyahFavorite(ayah: AyahDetail) {
        viewModelScope.launch { quranRepo.toggleAyahFavorite(ayah) }
    }

    fun toggleAyahNeedsReview(ayah: AyahDetail) {
        viewModelScope.launch {
            quranRepo.toggleAyahNeedsReview(ayah)
            showToast(if (currentProfile().language == "ar") "تم تحديث علامة المراجعة" else "Review flag updated")
        }
    }

    fun downloadFullOfflineQuranPack() {
        if (_mushafDownloadEditionId.value != null) return
        val reviewer = userEmail.ifBlank { "Local User" }
        _mushafDownloadEditionId.value = com.example.model.MadinahMushafReference.SOURCE_EDITION_ID
        _mushafDownloadProgress.value = 0.05f
        _mushafDownloadStatus.value = if (latestAppLanguage == "ar") "جاري بدء تنزيل المصحف الكامل..." else "Starting full Quran download..."
        viewModelScope.launch {
            quranRepo.downloadFullOfflineQuran(
                reviewerName = reviewer,
                onProgress = { prog, msg ->
                    _mushafDownloadProgress.value = prog
                    _mushafDownloadStatus.value = msg
                }
            ).onSuccess { report ->
                _lastIntegrityReport.value = report
                mushafPageMemoryCache.clear()
                refreshCachedSurahCount()
                showToast(report.summaryAr)
            }.onFailure { err ->
                showToast(err.localizedMessage ?: if (latestAppLanguage == "ar") "تعذّر تنزيل المصحف" else "Download failed")
            }
            _mushafDownloadEditionId.value = null
            _mushafDownloadProgress.value = 0f
            _mushafDownloadStatus.value = ""
        }
    }

    fun downloadQuranEditionPack(edition: EditionOption, kind: String) {
        if (_mushafDownloadEditionId.value != null) return
        val reviewer = userEmail.ifBlank { "Local User" }
        _mushafDownloadEditionId.value = edition.id
        _mushafDownloadProgress.value = 0.05f
        _mushafDownloadStatus.value = if (latestAppLanguage == "ar") "جاري تنزيل ${edition.nameAr}..." else "Downloading ${edition.nameEn}..."
        viewModelScope.launch {
            quranRepo.downloadEditionOffline(
                editionId = edition.id,
                kind = kind,
                nameAr = edition.nameAr,
                nameEn = edition.nameEn,
                sourceUrl = edition.sourceUrl,
                reviewerName = reviewer,
                onProgress = { prog, msg ->
                    _mushafDownloadProgress.value = prog
                    _mushafDownloadStatus.value = msg
                }
            ).onSuccess { meta ->
                showToast(if (latestAppLanguage == "ar") "تم حفظ ${meta.nameAr} للعمل دون إنترنت" else "Saved ${meta.nameEn} offline")
            }.onFailure { err ->
                showToast(err.localizedMessage ?: if (latestAppLanguage == "ar") "تعذّر تنزيل النسخة" else "Edition download failed")
            }
            _mushafDownloadEditionId.value = null
            _mushafDownloadProgress.value = 0f
            _mushafDownloadStatus.value = ""
        }
    }

    fun deleteOfflineQuranEdition(editionId: String) {
        viewModelScope.launch {
            quranRepo.deleteOfflineEdition(editionId, reviewerName = userEmail.ifBlank { "Local User" })
            mushafPageMemoryCache.clear()
            refreshCachedSurahCount()
            showToast(if (latestAppLanguage == "ar") "تم حذف الملف المحلي" else "Offline pack removed")
        }
    }

    fun runQuranIntegrityAudit() {
        viewModelScope.launch {
            val report = quranRepo.runLocalIntegrityAudit(reviewerName = userEmail.ifBlank { "Admin Audit" })
            _lastIntegrityReport.value = report
            showToast(if (latestAppLanguage == "ar") report.summaryAr else report.summaryEn)
        }
    }

    fun logQuranAdminAction(action: String, editionId: String, details: String, checksum: String, status: String) {
        viewModelScope.launch {
            quranRepo.logAuditEvent(
                action = action,
                editionId = editionId,
                details = details,
                checksum = checksum,
                reviewer = userEmail.ifBlank { "Admin" },
                status = status
            )
        }
    }

    fun closeReader() {
        _readerState.update { it.copy(isOpen = false) }
    }

    fun toggleReaderPageMode(enablePageMode: Boolean) {
        updateMushafSettings { it.copy(preferredPageMode = enablePageMode) }
        if (enablePageMode) {
            openMushafPage(_readerState.value.currentPage)
        } else {
            openSurah(_readerState.value.surahNumber, openPageMode = false)
        }
    }

    fun toggleMemorizationMode() {
        _readerState.update { it.copy(memorizationMode = !it.memorizationMode, revealedAyahs = emptySet()) }
    }

    fun revealAyah(ayahNumber: Int) {
        _readerState.update { it.copy(revealedAyahs = it.revealedAyahs + ayahNumber) }
    }

    fun saveLastPosition(surah: Int, ayah: Int, page: Int) {
        val s = surah.coerceIn(1, 114).toLong()
        val a = ayah.coerceIn(1, 286).toLong()
        val p = page.coerceIn(1, 604).toLong()
        viewModelScope.launch {
            prefsStore.saveLastReadingTsMs(System.currentTimeMillis())
            if (isGuest) {
                guestRepo.updateProfile { it.copy(lastSurah = s, lastAyah = a, lastPage = p) }
            } else {
                cloudRepo?.updateUserFields(
                    currentUserId,
                    mapOf("lastSurah" to s, "lastAyah" to a, "lastPage" to p)
                )
            }
        }
    }

    fun markPageAsRead() {
        viewModelScope.launch {
            if (isGuest) {
                guestRepo.logReadingProgress(addedPages = 1, addedAyahs = 15)
                showToast(if (currentProfile().language == "ar") "+1 صفحة مضافة لوردك اليومي" else "+1 page added to today's goal")
            } else {
                cloudRepo?.logReadingProgress(currentUserId, addedPages = 1, addedAyahs = 15)
                    ?.onSuccess { showToast(if (currentProfile().language == "ar") "+1 صفحة مضافة لوردك اليومي" else "+1 page added to today's goal") }
            }
        }
    }

    fun toggleBookmark(ayah: AyahDetail) {
        val currentBookmarks = (bookmarksState.value as? UiState.Success)?.data.orEmpty()
        val id = "s${ayah.surahNumber}_a${ayah.numberInSurah}"
        val existing = currentBookmarks.firstOrNull { it.id == id }
        viewModelScope.launch {
            if (isGuest) {
                if (existing != null) {
                    guestRepo.removeBookmark(id)
                    showToast(if (currentProfile().language == "ar") "تمت إزالة الآية من المفضلة" else "Bookmark removed")
                } else {
                    guestRepo.addBookmark(
                        surahNumber = ayah.surahNumber,
                        surahNameAr = ayah.surahNameAr,
                        surahNameEn = ayah.surahNameEn,
                        ayahNumber = ayah.numberInSurah,
                        ayahText = ayah.textUthmani,
                        page = ayah.page,
                        juz = ayah.juz
                    )
                    showToast(if (currentProfile().language == "ar") "تمت إضافة الآية إلى المفضلة" else "Bookmark saved")
                }
            } else {
                if (existing != null) {
                    cloudRepo?.removeBookmark(currentUserId, id)
                        ?.onSuccess { showToast(if (currentProfile().language == "ar") "تمت إزالة الآية من المفضلة" else "Bookmark removed") }
                } else {
                    cloudRepo?.addBookmark(
                        userId = currentUserId,
                        surahNumber = ayah.surahNumber,
                        surahNameAr = ayah.surahNameAr,
                        surahNameEn = ayah.surahNameEn,
                        ayahNumber = ayah.numberInSurah,
                        ayahText = ayah.textUthmani,
                        page = ayah.page,
                        juz = ayah.juz
                    )?.onSuccess { showToast(if (currentProfile().language == "ar") "تمت إضافة الآية إلى المفضلة" else "Bookmark saved") }
                }
            }
        }
    }

    fun updateFontSize(sp: Int) {
        val safe = sp.coerceIn(18, 40).toLong()
        viewModelScope.launch {
            if (isGuest) guestRepo.updateProfile { it.copy(fontSizeSp = safe) }
            else cloudRepo?.updateUserFields(currentUserId, mapOf("fontSizeSp" to safe))
        }
    }

    fun updateThemeMode(mode: String) {
        updateUserAppearanceMode(mode = mode)
    }

    fun updateUserAppearanceMode(
        mode: String,
        manualSeasonKey: String? = null,
        polarity: String? = null
    ) {
        val safeMode = com.example.model.UserAppearanceMode.normalize(mode)
        val safePolarity = polarity?.let { com.example.model.UserAppearanceMode.normalizePolarity(it) }
        val resolvedKey = manualSeasonKey ?: userManualSeasonKeyFlow.value
        val resolvedPolarity = safePolarity ?: userThemePolarityFlow.value
        viewModelScope.launch {
            prefsStore.saveUserAppearancePreference(safeMode, manualSeasonKey, safePolarity)
            val profileTheme = when {
                safeMode == com.example.model.UserAppearanceMode.LIGHT -> "light"
                safeMode == com.example.model.UserAppearanceMode.DARK -> "dark"
                resolvedPolarity == com.example.model.UserAppearanceMode.POLARITY_LIGHT -> "light"
                resolvedPolarity == com.example.model.UserAppearanceMode.POLARITY_DARK -> "dark"
                else -> "system"
            }
            if (isGuest) {
                guestRepo.updateProfile { it.copy(themeMode = profileTheme) }
            } else {
                cloudRepo?.updateUserFields(currentUserId, mapOf("themeMode" to profileTheme))
                if (cloudThemeSyncEnabledFlow.value) {
                    cloudRepo?.saveUserThemePreferenceCloud(
                        userId = currentUserId,
                        appearanceMode = safeMode,
                        manualSeasonKey = resolvedKey,
                        polarity = resolvedPolarity
                    )
                }
            }
        }
    }

    fun updateUserThemePolarity(polarity: String) {
        val safePolarity = com.example.model.UserAppearanceMode.normalizePolarity(polarity)
        val currentMode = userAppearanceModeFlow.value
        val currentKey = userManualSeasonKeyFlow.value
        viewModelScope.launch {
            prefsStore.saveUserThemePolarity(safePolarity)
            val profileTheme = when (safePolarity) {
                com.example.model.UserAppearanceMode.POLARITY_LIGHT -> "light"
                com.example.model.UserAppearanceMode.POLARITY_DARK -> "dark"
                else -> "system"
            }
            if (isGuest) {
                guestRepo.updateProfile { it.copy(themeMode = profileTheme) }
            } else {
                cloudRepo?.updateUserFields(currentUserId, mapOf("themeMode" to profileTheme))
                if (cloudThemeSyncEnabledFlow.value) {
                    cloudRepo?.saveUserThemePreferenceCloud(
                        userId = currentUserId,
                        appearanceMode = currentMode,
                        manualSeasonKey = currentKey,
                        polarity = safePolarity
                    )
                }
            }
        }
    }

    fun setCloudThemeSyncEnabled(enabled: Boolean) {
        val isAr = currentProfile().language == "ar"
        if (isGuest) {
            showToast(if (isAr) "سجّل الدخول لتفعيل المزامنة السحابية للثيم" else "Sign in to enable cloud theme sync")
            return
        }
        viewModelScope.launch {
            prefsStore.saveCloudThemeSyncEnabled(enabled)
            if (enabled) {
                val res = cloudRepo?.saveUserThemePreferenceCloud(
                    userId = currentUserId,
                    appearanceMode = userAppearanceModeFlow.value,
                    manualSeasonKey = userManualSeasonKeyFlow.value,
                    polarity = userThemePolarityFlow.value
                )
                if (res?.isSuccess == true) {
                    showToast(if (isAr) "تم تفعيل ومزامنة تفضيلات الثيم سحابياً" else "Cloud theme sync enabled")
                } else {
                    showToast(if (isAr) "تم تفعيل المزامنة محلياً؛ ستُرفع عند توفر الإنترنت" else "Sync enabled; will upload when online")
                }
            } else {
                showToast(if (isAr) "تم إيقاف مزامنة الثيم؛ يبقى اختيارك محفوظاً على جهازك" else "Cloud theme sync disabled")
            }
        }
    }

    fun updateUiFontScale(scale: Float) {
        val safe = scale.coerceIn(0.90f, 1.35f)
        viewModelScope.launch {
            prefsStore.saveUiFontScale(safe)
        }
    }

    fun updateLanguage(lang: String, context: Context? = null) {
        val safeLang = lang.takeIf { it in setOf("ar", "en", "fr", "tr", "ur", "id") } ?: "ar"
        latestAppLanguage = safeLang
        viewModelScope.launch {
            prefsStore.saveAppLanguage(safeLang)
            if (isGuest) guestRepo.updateProfile { it.copy(language = safeLang) }
            else cloudRepo?.updateUserFields(currentUserId, mapOf("language" to safeLang))
            context?.let { ctx ->
                val isAr = lang == "ar"
                val use24 = currentUse24Hour()
                val city = _activeCity.value
                val settings = latestCitySettingsMap[city.id] ?: CityPrayerSettings.forCity(city)
                val calc = (prayerTimesState.value as? UiState.Success)?.data
                    ?: OfflinePrayerCalculator.calculateForCity(
                        city = city,
                        settings = settings,
                        usesFallbackLocation = lastLocationPref.isFallback,
                        hijriDayOffset = _hijriDayOffset.value
                    )
                PrayerAlarmScheduler.scheduleAll(
                    context = ctx,
                    city = city,
                    todayTimes = calc,
                    settings = settings,
                    isArabic = isAr,
                    hijriDayOffset = _hijriDayOffset.value,
                    reason = "language_changed",
                    use24Hour = use24
                )
                runCatching {
                    val schedule = com.example.model.ImsakiyahCalculator.generateSchedule(
                        city = city,
                        settings = settings,
                        imsakMinutesBeforeFajr = imsakLeadMinutes.value
                    )
                    com.example.data.ImsakiyahNotificationScheduler.scheduleNextAlerts(
                        context = ctx,
                        schedule = schedule,
                        suhoorEnabled = suhoorAlertEnabled.value,
                        suhoorWakeLeadMinutes = suhoorWakeLeadMin.value,
                        iftarEnabled = iftarAlertEnabled.value,
                        preMaghribMinutes = preMaghribAlertMin.value,
                        isArabic = isAr,
                        use24Hour = use24
                    )
                }
                runCatching {
                    NoorNotificationOrchestrator.rescheduleAllOffline(ctx, reason = "language_changed")
                }
            }
        }
    }

    fun updateDailyGoal(pages: Int) {
        val safe = pages.coerceIn(1, 50).toLong()
        viewModelScope.launch {
            if (isGuest) guestRepo.updateProfile { it.copy(dailyGoalPages = safe) }
            else cloudRepo?.updateUserFields(currentUserId, mapOf("dailyGoalPages" to safe))
        }
    }

    fun updateReciter(editionId: String) {
        viewModelScope.launch {
            if (isGuest) guestRepo.updateProfile { it.copy(selectedReciterId = editionId) }
            else cloudRepo?.updateUserFields(currentUserId, mapOf("selectedReciterId" to editionId))
        }
    }

    fun updateTafsir(editionId: String) {
        viewModelScope.launch {
            if (isGuest) guestRepo.updateProfile { it.copy(selectedTafsirId = editionId) }
            else cloudRepo?.updateUserFields(currentUserId, mapOf("selectedTafsirId" to editionId))
            if (_readerState.value.isOpen && !_readerState.value.pageMode) {
                openSurah(_readerState.value.surahNumber)
            }
        }
    }

    fun updateTranslation(editionId: String) {
        viewModelScope.launch {
            if (isGuest) guestRepo.updateProfile { it.copy(selectedTranslationId = editionId) }
            else cloudRepo?.updateUserFields(currentUserId, mapOf("selectedTranslationId" to editionId))
            if (_readerState.value.isOpen && !_readerState.value.pageMode) {
                openSurah(_readerState.value.surahNumber)
            }
        }
    }

    fun updateReminder(enabled: Boolean, hour: Int, minute: Int) {
        val h = hour.coerceIn(0, 23).toLong()
        val m = minute.coerceIn(0, 59).toLong()
        viewModelScope.launch {
            if (isGuest) {
                guestRepo.updateProfile { it.copy(reminderEnabled = enabled, reminderHour = h, reminderMinute = m) }
            } else {
                cloudRepo?.updateUserFields(
                    currentUserId,
                    mapOf("reminderEnabled" to enabled, "reminderHour" to h, "reminderMinute" to m)
                )
            }
        }
    }

    fun updateKhatmahTarget(days: Int) {
        val safe = days.coerceIn(1, 365).toLong()
        viewModelScope.launch {
            if (isGuest) guestRepo.updateProfile { it.copy(khatmahTargetDays = safe) }
            else cloudRepo?.updateUserFields(currentUserId, mapOf("khatmahTargetDays" to safe))
        }
    }

    fun toggleKhatmahJuz(juz: Int) {
        val current = currentProfile().khatmahCompletedJuz.toMutableSet()
        val juzLong = juz.toLong()
        if (current.contains(juzLong)) current.remove(juzLong) else current.add(juzLong)
        val sorted = current.sorted().take(30)
        viewModelScope.launch {
            if (isGuest) {
                guestRepo.updateProfile { it.copy(khatmahCompletedJuzCsv = sorted.joinToString(",")) }
            } else {
                cloudRepo?.updateUserFields(currentUserId, mapOf("khatmahCompletedJuz" to sorted))
            }
        }
    }

    fun incrementZikr(zikrId: String, category: String, target: Int) {
        val currentMap = (azkarProgressState.value as? UiState.Success)?.data.orEmpty()
        val cur = currentMap[zikrId]?.count?.toInt() ?: 0
        if (cur >= target) return
        viewModelScope.launch {
            if (isGuest) guestRepo.saveAzkarProgress(zikrId, category, cur + 1, target)
            else cloudRepo?.saveAzkarProgress(currentUserId, zikrId, category, cur + 1, target)
        }
    }

    fun resetZikr(zikrId: String, category: String, target: Int) {
        viewModelScope.launch {
            if (isGuest) guestRepo.saveAzkarProgress(zikrId, category, 0, target)
            else cloudRepo?.saveAzkarProgress(currentUserId, zikrId, category, 0, target)
        }
    }

    fun incrementTasbihTotal(delta: Long = 1L) {
        val newTotal = (currentProfile().tasbihTotal + delta).coerceAtLeast(0L)
        viewModelScope.launch {
            if (isGuest) guestRepo.updateProfile { it.copy(tasbihTotal = newTotal) }
            else cloudRepo?.updateUserFields(currentUserId, mapOf("tasbihTotal" to newTotal))
        }
    }

    fun searchQuranKeyword(keyword: String) {
        if (keyword.trim().length < 2) {
            _searchResults.value = null
            return
        }
        _searchResults.value = UiState.Loading
        viewModelScope.launch {
            quranRepo.searchQuran(keyword)
                .onSuccess { _searchResults.value = UiState.Success(it) }
                .onFailure { _searchResults.value = UiState.Error(it.localizedMessage ?: "Search error") }
        }
    }

    fun clearSearchResults() {
        _searchResults.value = null
    }

    // Memorization Quiz built strictly from authentic loaded Quran ayahs
    fun startQuiz(surahNumber: Int = 67) {
        val surahName = (_surahsState.value as? UiState.Success)?.data
            ?.firstOrNull { it.number == surahNumber }?.nameAr ?: "سورة"
        _quizState.value = QuizUiState(isOpen = true, isLoading = true, surahNumber = surahNumber, surahNameAr = surahName)
        viewModelScope.launch {
            quranRepo.getSurahWithEditions(surahNumber, "ar.muyassar", "en.sahih")
                .onSuccess { loaded ->
                    val ayahs = loaded.data
                    if (ayahs.size < 4) {
                        _quizState.update { it.copy(isLoading = false) }
                        showToast("اختر سورة تحتوي على ٤ آيات فأكثر")
                        return@onSuccess
                    }
                    val pool = ayahs.map { it.textUthmani }
                    val maxQ = (ayahs.size - 1).coerceAtMost(5)
                    val indices = (0 until ayahs.size - 1).shuffled().take(maxQ)
                    val questions = indices.map { idx ->
                        val correct = ayahs[idx + 1].textUthmani
                        val distractors = pool.filter { it != correct }.shuffled().take(2)
                        QuizQuestion(
                            surahNumber = surahNumber,
                            surahNameAr = surahName,
                            promptAyah = ayahs[idx].textUthmani,
                            correctAnswer = correct,
                            options = (distractors + correct).shuffled(),
                            ayahNumberPrompt = ayahs[idx].numberInSurah
                        )
                    }
                    _quizState.update {
                        it.copy(isLoading = false, questions = questions, currentIndex = 0, score = 0, selectedOption = null, isFinished = false)
                    }
                }
                .onFailure {
                    _quizState.update { it.copy(isLoading = false) }
                    showToast("تعذّر تحميل آيات الاختبار")
                }
        }
    }

    fun selectQuizOption(option: String) {
        val st = _quizState.value
        if (st.selectedOption != null || st.isFinished) return
        val q = st.questions.getOrNull(st.currentIndex) ?: return
        val isCorrect = option == q.correctAnswer
        _quizState.update {
            it.copy(selectedOption = option, score = if (isCorrect) it.score + 1 else it.score)
        }
    }

    fun nextQuizQuestion() {
        val st = _quizState.value
        if (st.currentIndex + 1 >= st.questions.size) {
            _quizState.update { it.copy(isFinished = true) }
            viewModelScope.launch {
                if (isGuest) {
                    guestRepo.saveQuizResult(st.surahNumber, st.surahNameAr, st.score, st.questions.size)
                } else {
                    cloudRepo?.saveQuizResult(currentUserId, st.surahNumber, st.surahNameAr, st.score, st.questions.size)
                }
            }
        } else {
            _quizState.update { it.copy(currentIndex = it.currentIndex + 1, selectedOption = null) }
        }
    }

    fun closeQuiz() {
        _quizState.update { it.copy(isOpen = false) }
    }

    // Admin actions (strictly blocked in Guest Mode)
    fun loadAdminUsers() {
        val repo = cloudRepo ?: return
        viewModelScope.launch {
            repo.fetchAllUsersAdmin()
                .onSuccess { _adminUsers.value = it }
                .onFailure { showToast("تعذّر جلب المستخدمين: يتطلب صلاحيات المدير") }
        }
    }

    fun addReciterAdmin(
        nameAr: String,
        nameEn: String,
        editionId: String,
        style: String,
        riwayah: String = "حفص عن عاصم",
        sourceUrl: String = "",
        photoUrl: String = "",
        licenseInfo: String = "Islamic Network / Tanzil (Licensed)",
        verified: Boolean = true,
        bitrate: Long = 128L,
        lowQualityUrl: String = "",
        mediumQualityUrl: String = "",
        highQualityUrl: String = "",
        lowBitrate: Long = 0L,
        mediumBitrate: Long = 0L,
        highBitrate: Long = 0L,
        audioFormat: String = "mp3",
        onComplete: ((Boolean) -> Unit)? = null
    ) {
        val isAr = currentProfile().language == "ar"
        val repo = cloudRepo ?: run {
            showToast(if (isAr) "يرجى تسجيل الدخول بحساب المشرف أولاً" else "Sign in with an admin account first")
            onComplete?.invoke(false)
            return
        }
        viewModelScope.launch {
            val docId = editionId.replace(".", "_").replace(Regex("[^a-zA-Z0-9_-]"), "").ifBlank { "reciter" }
            val prevSnap = repo.adminSuite.captureDocumentSnapshot("reciters", docId)
            repo.addReciterAdmin(
                nameAr = nameAr,
                nameEn = nameEn,
                editionId = editionId,
                style = style,
                riwayah = riwayah,
                sourceUrl = sourceUrl,
                photoUrl = photoUrl,
                licenseInfo = licenseInfo,
                verified = verified,
                bitrate = bitrate,
                lowQualityUrl = lowQualityUrl,
                mediumQualityUrl = mediumQualityUrl,
                highQualityUrl = highQualityUrl,
                lowBitrate = lowBitrate,
                mediumBitrate = mediumBitrate,
                highBitrate = highBitrate,
                audioFormat = audioFormat
            )
                .onSuccess {
                    val isUpdate = prevSnap.isNotBlank() && prevSnap != com.example.model.AdminUndoHelper.MARKER_CREATED
                    repo.adminSuite.logActionWithUndo(
                        action = if (isUpdate) "update_reciter" else "add_reciter",
                        target = "$editionId ($riwayah)",
                        section = com.example.model.AdminSection.RECITERS.key,
                        targetCollection = "reciters",
                        targetDocId = docId,
                        previousSnapshotJson = prevSnap,
                        canUndo = true
                    )
                    showToast(
                        if (isAr) (if (isUpdate) "تم تحديث بيانات القارئ بنجاح" else "تمت إضافة القارئ بنجاح")
                        else (if (isUpdate) "Reciter updated successfully" else "Reciter added successfully")
                    )
                    onComplete?.invoke(true)
                }
                .onFailure {
                    showToast(com.example.data.firestoreUserErrorMessage(it, isAr))
                    onComplete?.invoke(false)
                }
        }
    }

    fun deleteReciterAdmin(reciterId: String) {
        val isAr = currentProfile().language == "ar"
        val repo = cloudRepo ?: run {
            showToast(if (isAr) "يرجى تسجيل الدخول بحساب المشرف أولاً" else "Sign in with an admin account first")
            return
        }
        viewModelScope.launch {
            val prevSnap = repo.adminSuite.captureDocumentSnapshot("reciters", reciterId)
            repo.deleteReciterAdmin(reciterId)
                .onSuccess {
                    repo.adminSuite.logActionWithUndo(
                        action = "delete_reciter",
                        target = reciterId,
                        section = com.example.model.AdminSection.RECITERS.key,
                        targetCollection = "reciters",
                        targetDocId = reciterId,
                        previousSnapshotJson = prevSnap,
                        canUndo = prevSnap.isNotBlank() && prevSnap != com.example.model.AdminUndoHelper.MARKER_CREATED
                    )
                    showToast(if (isAr) "تم حذف القارئ" else "Reciter deleted")
                }
                .onFailure { showToast(com.example.data.firestoreUserErrorMessage(it, isAr)) }
        }
    }

    fun toggleReciterVerifiedAdmin(reciterId: String, verified: Boolean) {
        val isAr = currentProfile().language == "ar"
        val repo = cloudRepo ?: run {
            showToast(if (isAr) "يرجى تسجيل الدخول بحساب المشرف أولاً" else "Sign in with an admin account first")
            return
        }
        viewModelScope.launch {
            repo.toggleReciterVerifiedAdmin(reciterId, verified)
                .onSuccess {
                    repo.logAdminAction(if (verified) "verify_reciter" else "unverify_reciter", reciterId)
                    showToast(if (verified) "تم توثيق القارئ" else "تم نقل القارئ لقيد المراجعة")
                }
                .onFailure { showToast(com.example.data.firestoreUserErrorMessage(it, isAr)) }
        }
    }

    fun toggleReciterActiveAdmin(reciterId: String, active: Boolean) {
        val isAr = currentProfile().language == "ar"
        val repo = cloudRepo ?: run {
            showToast(if (isAr) "يرجى تسجيل الدخول بحساب المشرف أولاً" else "Sign in with an admin account first")
            return
        }
        viewModelScope.launch {
            repo.toggleReciterActiveAdmin(reciterId, active)
                .onSuccess {
                    repo.logAdminAction(if (active) "enable_reciter" else "disable_reciter", reciterId)
                    showToast(if (active) "تم تفعيل القارئ" else "تم إيقاف القارئ مؤقتاً")
                }
                .onFailure { showToast(com.example.data.firestoreUserErrorMessage(it, isAr)) }
        }
    }

    fun verifyReciterSourceAdmin(editionId: String, sourceUrl: String) {
        if (_isVerifyingReciter.value) return
        _isVerifyingReciter.value = true
        _reciterVerifyStatus.value = "جاري فحص السور (1، 2، 114)..."
        viewModelScope.launch {
            val (ok, message) = audioController.downloadManager.verifyReciterSource(editionId, sourceUrl)
            _reciterVerifyStatus.value = if (ok) "✓ $message" else "✗ $message"
            _isVerifyingReciter.value = false
        }
    }

    fun clearReciterVerifyStatus() {
        _reciterVerifyStatus.value = null
    }

    fun playAllDownloadedOffline(reciterEditionFilter: String? = null) {
        val files = downloadState.value.downloadedFiles.let { list ->
            if (reciterEditionFilter != null) list.filter { it.reciterEdition == reciterEditionFilter } else list
        }
        if (files.isEmpty()) {
            showToast("لا توجد ملفات محمّلة للتشغيل")
            return
        }
        val surahs = (_surahsState.value as? UiState.Success)?.data.orEmpty()
        val reciters = allReciters()
        val queueItems = files.map { f ->
            val s = surahs.firstOrNull { it.number == f.surahNumber }
            val r = reciters.firstOrNull { it.id == f.reciterEdition }
            AudioQueueItem(
                surahNumber = f.surahNumber,
                surahTitleAr = s?.nameAr ?: "سورة ${f.surahNumber}",
                surahTitleEn = s?.nameEn ?: "Surah ${f.surahNumber}",
                reciterEdition = f.reciterEdition,
                reciterNameAr = r?.nameAr ?: f.reciterEdition,
                reciterNameEn = r?.nameEn ?: f.reciterEdition,
                riwayah = r?.riwayah ?: "حفص عن عاصم",
                sourceUrlTemplate = r?.sourceUrl.orEmpty()
            )
        }
        audioController.playQueue(queueItems, startIndex = 0)
    }

    fun publishAnnouncementAdmin(titleAr: String, titleEn: String, bodyAr: String, bodyEn: String) {
        saveAnnouncementAdmin(
            AnnouncementDoc(
                titleAr = titleAr,
                titleEn = titleEn,
                bodyAr = bodyAr,
                bodyEn = bodyEn,
                published = true,
                targetAudience = "all",
                priority = "normal"
            )
        )
    }

    fun saveAnnouncementAdmin(doc: AnnouncementDoc, onComplete: ((Boolean) -> Unit)? = null) {
        val repo = cloudRepo ?: run {
            onComplete?.invoke(false)
            return
        }
        viewModelScope.launch {
            val dao = _notifDaoFlow.value
                ?: appContextRef?.let { NotificationCenterDb.getInstance(it).notificationDao() }
            val computedStatus = when {
                doc.cancelled -> "cancelled"
                !doc.published -> "draft"
                doc.scheduledDate.isNotBlank() -> "scheduled"
                else -> "sent"
            }
            val safeDedupe = com.example.model.AdminUndoHelper.buildAnnouncementDedupeKey(doc)
            repo.adminSuite.saveAnnouncementAdmin(doc)
                .onSuccess { savedId ->
                    dao?.insertAdminDispatchLog(
                        AdminDispatchLogEntity(
                            id = "adm_${savedId}_${System.currentTimeMillis()}",
                            announcementId = savedId,
                            title = doc.titleAr.ifBlank { doc.titleEn }.take(120),
                            audience = doc.targetAudience,
                            targetSection = doc.targetSection.ifBlank { "home" },
                            scheduledFor = listOf(doc.scheduledDate, doc.scheduledTime).filter { it.isNotBlank() }.joinToString(" "),
                            status = computedStatus,
                            errorMessage = "",
                            dedupeKey = safeDedupe,
                            createdAtMs = System.currentTimeMillis()
                        )
                    )
                    showToast(
                        if (currentProfile().language == "ar") {
                            when {
                                doc.cancelled -> "تم إلغاء الإشعار"
                                doc.published -> "تم حفظ ونشر الإشعار"
                                else -> "تم حفظ الإشعار كمسودة"
                            }
                        } else {
                            when {
                                doc.cancelled -> "Notification cancelled"
                                doc.published -> "Notification saved and published"
                                else -> "Notification saved as draft"
                            }
                        }
                    )
                    onComplete?.invoke(true)
                }
                .onFailure { err ->
                    val errText = err.localizedMessage ?: err.message ?: "Save failed"
                    val failStatus = if (errText.contains("Duplicate", ignoreCase = true)) {
                        "duplicate_blocked"
                    } else {
                        "failed"
                    }
                    dao?.insertAdminDispatchLog(
                        AdminDispatchLogEntity(
                            id = "adm_err_${System.currentTimeMillis()}",
                            announcementId = doc.id,
                            title = doc.titleAr.ifBlank { doc.titleEn }.take(120),
                            audience = doc.targetAudience,
                            targetSection = doc.targetSection.ifBlank { "home" },
                            scheduledFor = listOf(doc.scheduledDate, doc.scheduledTime).filter { it.isNotBlank() }.joinToString(" "),
                            status = failStatus,
                            errorMessage = errText.take(300),
                            dedupeKey = safeDedupe,
                            createdAtMs = System.currentTimeMillis()
                        )
                    )
                    showToast(errText)
                    onComplete?.invoke(false)
                }
        }
    }

    fun cancelAnnouncementAdmin(doc: AnnouncementDoc, onComplete: ((Boolean) -> Unit)? = null) {
        saveAnnouncementAdmin(
            doc.copy(published = false, cancelled = true, deliveryStatus = "cancelled"),
            onComplete = onComplete
        )
    }

    fun toggleAnnouncementPublishedAdmin(doc: AnnouncementDoc, published: Boolean) {
        saveAnnouncementAdmin(doc.copy(published = published, cancelled = false))
    }

    fun deleteAnnouncementAdmin(annId: String, titleLabel: String) {
        val repo = cloudRepo ?: return
        viewModelScope.launch {
            repo.adminSuite.deleteAnnouncementAdmin(annId, titleLabel)
                .onSuccess {
                    showToast(if (currentProfile().language == "ar") "تم حذف الإشعار" else "Notification deleted")
                }
                .onFailure {
                    showToast(if (currentProfile().language == "ar") "تعذر حذف الإشعار" else "Failed to delete notification")
                }
        }
    }

    // ─── Islamic Notifications Center, Settings & Offline Sync ─────────────────

    fun updateNotificationMasterSettings(
        newSettings: NotificationMasterSettings,
        context: Context,
        silent: Boolean = false
    ) {
        viewModelScope.launch {
            prefsStore.saveNotificationMasterSettings(newSettings)
            val ramadanSync = newSettings.masterEnabled &&
                newSettings.occasionsEnabled &&
                newSettings.occasionRamadanEnabled
            prefsStore.saveRamadanNotifEnabled(ramadanSync)
            val scheduledCount = NoorNotificationOrchestrator.rescheduleAllOffline(
                context = context,
                reason = "notif_settings_updated"
            )
            refreshLocalTimeAndPrayers(context = context, forceRecalc = true)
            if (!silent) {
                val isAr = currentProfile().language == "ar"
                showToast(
                    if (isAr) {
                        if (newSettings.masterEnabled) "تم حفظ إعدادات الإشعارات وجدولة $scheduledCount تنبيهاً"
                        else "تم إيقاف جميع التنبيهات مؤقتاً"
                    } else {
                        if (newSettings.masterEnabled) "Notification settings saved ($scheduledCount alerts scheduled)"
                        else "All notifications paused"
                    }
                )
            }
        }
    }

    fun rescheduleAllNotificationsOffline(context: Context, reason: String = "manual", showFeedback: Boolean = true) {
        viewModelScope.launch {
            val count = NoorNotificationOrchestrator.rescheduleAllOffline(context, reason)
            refreshLocalTimeAndPrayers(context = context, forceRecalc = true)
            if (showFeedback) {
                val isAr = currentProfile().language == "ar"
                showToast(
                    if (isAr) "تمت إعادة جدولة $count تنبيهاً وإشعاراً للصلاة دون إنترنت"
                    else "Rescheduled $count reminders & prayer alerts offline"
                )
            }
        }
    }

    fun testNotificationAndSound(context: Context) {
        viewModelScope.launch {
            val isAr = currentProfile().language == "ar"
            val result = NoorNotificationOrchestrator.sendTestNotificationAndSound(
                context = context,
                settings = notificationMasterSettings.value,
                isArabic = isAr
            )
            if (result.delivered) {
                showToast(
                    if (isAr) "تم إرسال إشعار الاختبار وتشغيل الصوت بنجاح"
                    else "Test notification & sound delivered"
                )
            } else {
                showToast(
                    if (isAr) "تعذر الإرسال: ${result.reasonMessage}"
                    else "Blocked: ${result.reasonMessage}"
                )
            }
        }
    }

    fun markNotificationRead(id: String) {
        viewModelScope.launch { _notifDaoFlow.value?.markRead(id) }
    }

    fun markAllNotificationsRead() {
        viewModelScope.launch {
            _notifDaoFlow.value?.markAllRead()
            val isAr = currentProfile().language == "ar"
            showToast(if (isAr) "تم تحديد جميع الإشعارات كمقروءة" else "All notifications marked as read")
        }
    }

    fun toggleNotificationImportant(id: String, important: Boolean) {
        viewModelScope.launch { _notifDaoFlow.value?.setImportant(id, important) }
    }

    fun deleteNotification(id: String) {
        viewModelScope.launch { _notifDaoFlow.value?.deleteById(id) }
    }

    fun clearAllNotifications() {
        viewModelScope.launch {
            _notifDaoFlow.value?.clearInbox()
            val isAr = currentProfile().language == "ar"
            showToast(if (isAr) "تم مسح سجل الإشعارات" else "Notification inbox cleared")
        }
    }

    fun syncPublishedAnnouncementsToInbox(context: Context, announcements: List<AnnouncementDoc>) {
        if (announcements.isEmpty()) return
        val city = _activeCity.value
        val snap = LocalTimeEngine.buildSnapshot(
            cityTimeZoneId = city.timeZoneId,
            hijriDayOffset = _hijriDayOffset.value
        )
        val nowHHmm = snap.cityTime24
        val todayIso = snap.gregorianIso
        val master = notificationMasterSettings.value
        val isAr = latestAppLanguage == "ar"
        val hasHifz = hifzItemsFlow.value.isNotEmpty() || master.quranHifzReviewEnabled
        val isHadramawt = city.regionEn.contains("Hadhramaut", ignoreCase = true) ||
            city.regionAr.contains("حضرموت") ||
            city.countryCode.equals("YE", ignoreCase = true) && city.zoneAr.isNotBlank()

        viewModelScope.launch {
            announcements.forEach { ann ->
                if (!ann.published || ann.cancelled) return@forEach
                val audienceMatches = when (ann.targetAudience) {
                    "all", "" -> true
                    "ar" -> isAr
                    "en" -> !isAr
                    "ramadan_reminders" -> master.occasionRamadanEnabled
                    "hifz_users" -> hasHifz
                    "hadramawt_users" -> isHadramawt
                    else -> true
                }
                if (!audienceMatches) return@forEach

                val isDueNow = when {
                    ann.scheduledDate.isBlank() && ann.scheduledTime.isBlank() -> true
                    ann.scheduledDate.isBlank() -> nowHHmm >= ann.scheduledTime
                    ann.scheduledDate < todayIso -> true
                    ann.scheduledDate == todayIso -> ann.scheduledTime.isBlank() || nowHHmm >= ann.scheduledTime
                    else -> false
                }
                if (!isDueNow) return@forEach

                val dedupe = ann.dedupeKey.ifBlank { "ann_${ann.id}" }
                NoorNotificationOrchestrator.dispatchNotification(
                    context = context,
                    title = if (isAr) ann.titleAr else ann.titleEn.ifBlank { ann.titleAr },
                    body = if (isAr) ann.bodyAr else ann.bodyEn.ifBlank { ann.bodyAr },
                    category = NotificationCategory.ADMIN,
                    targetSection = ann.targetSection.ifBlank { "home" },
                    imageUrl = ann.imageUrl,
                    source = "admin",
                    dedupeKey = dedupe,
                    recordInInboxIfSuppressedByDnd = true
                )
            }
        }
    }

    fun saveAppConfigAdmin(
        defaultReciterId: String,
        defaultTafsirId: String,
        announcementAr: String,
        announcementEn: String,
        maintenance: Boolean,
        onComplete: ((Boolean) -> Unit)? = null
    ) {
        val isAr = currentProfile().language == "ar"
        val repo = cloudRepo ?: run {
            showToast(if (isAr) "يرجى تسجيل الدخول بحساب المشرف أولاً" else "Sign in with an admin account first")
            onComplete?.invoke(false)
            return
        }
        viewModelScope.launch {
            val prevSnap = repo.adminSuite.captureDocumentSnapshot("app_config", "global")
            repo.saveAppConfigAdmin(defaultReciterId, defaultTafsirId, announcementAr, announcementEn, maintenance)
                .onSuccess {
                    repo.adminSuite.bumpGlobalConfigVersion()
                    repo.adminSuite.logActionWithUndo(
                        action = "save_app_config",
                        target = "maintenance=$maintenance",
                        section = com.example.model.AdminSection.PRAYER_SETTINGS.key,
                        targetCollection = "app_config",
                        targetDocId = "global",
                        previousSnapshotJson = prevSnap,
                        canUndo = true
                    )
                    showToast(if (isAr) "تم حفظ إعدادات التطبيق" else "App configuration saved")
                    onComplete?.invoke(true)
                }
                .onFailure {
                    showToast(com.example.data.firestoreUserErrorMessage(it, isAr))
                    onComplete?.invoke(false)
                }
        }
    }

    fun savePrayerDefaultsAdmin(
        defaultMethodId: String,
        defaultAsrMadhabId: String,
        defaultHighLatRuleId: String,
        defaultFajrOffset: Int,
        defaultMaghribOffset: Int
    ) {
        val isAr = currentProfile().language == "ar"
        val repo = cloudRepo ?: run {
            showToast(if (isAr) "يرجى تسجيل الدخول بحساب المشرف أولاً" else "Sign in with an admin account first")
            return
        }
        viewModelScope.launch {
            repo.adminSuite.savePrayerDefaultsAdmin(
                defaultMethodId = defaultMethodId,
                defaultAsrMadhabId = defaultAsrMadhabId,
                defaultHighLatRuleId = defaultHighLatRuleId,
                defaultFajrOffset = defaultFajrOffset,
                defaultMaghribOffset = defaultMaghribOffset
            ).onSuccess { ver ->
                showToast(
                    if (isAr) "تم حفظ ونشر إعدادات مواقيت الصلاة (إصدار v$ver)"
                    else "Prayer settings published live (v$ver)"
                )
            }.onFailure { err ->
                showToast(com.example.data.firestoreUserErrorMessage(err, isAr))
            }
        }
    }

    fun saveHijriDayOffsetAdmin(
        offsetDays: Int,
        context: Context? = null,
        onComplete: ((Boolean) -> Unit)? = null
    ) {
        val isAr = currentProfile().language == "ar"
        val repo = cloudRepo ?: run {
            showToast(if (isAr) "يرجى تسجيل الدخول بحساب المشرف أولاً" else "Sign in with an admin account first")
            onComplete?.invoke(false)
            return
        }
        val safeOffset = offsetDays.coerceIn(-2, 2)
        viewModelScope.launch {
            // Apply locally right away so offline admin/user view stays responsive
            _hijriDayOffset.value = safeOffset
            prefsStore.saveHijriDayOffset(safeOffset)
            refreshLocalTimeAndPrayers(context = context, forceRecalc = true)

            repo.adminSuite.saveHijriDayOffsetAdmin(safeOffset)
                .onSuccess { ver ->
                    val label = if (safeOffset > 0) "+$safeOffset" else "$safeOffset"
                    showToast(
                        if (isAr) "تم ضبط التاريخ الهجري الرسمي ($label يوم • v$ver)"
                        else "Official Hijri offset published ($label d • v$ver)"
                    )
                    onComplete?.invoke(true)
                }.onFailure { err ->
                    showToast(com.example.data.firestoreUserErrorMessage(err, isAr))
                    onComplete?.invoke(false)
                }
        }
    }

    // ─── Adhan & Prayer Notifications Manager Actions ──────────────────────────

    fun saveAdhanVoiceAdmin(doc: com.example.model.AdhanVoiceDoc) {
        val isAr = currentProfile().language == "ar"
        val repo = cloudRepo ?: run {
            showToast(if (isAr) "يرجى تسجيل الدخول بحساب المشرف أولاً" else "Sign in with an admin account first")
            return
        }
        viewModelScope.launch {
            repo.adminSuite.saveAdhanVoiceAdmin(doc)
                .onSuccess {
                    showToast(
                        if (isAr) "تم حفظ صوت الأذان (${doc.nameAr} • v${doc.version})"
                        else "Saved Adhan voice (${doc.nameEn} • v${doc.version})"
                    )
                }
                .onFailure { err -> showToast(com.example.data.firestoreUserErrorMessage(err, isAr)) }
        }
    }

    fun deleteAdhanVoiceAdmin(voiceId: String, label: String) {
        val isAr = currentProfile().language == "ar"
        val repo = cloudRepo ?: run {
            showToast(if (isAr) "يرجى تسجيل الدخول بحساب المشرف أولاً" else "Sign in with an admin account first")
            return
        }
        viewModelScope.launch {
            repo.adminSuite.deleteAdhanVoiceAdmin(voiceId, label)
                .onSuccess {
                    showToast(if (isAr) "تم حذف ملف الصوت" else "Adhan voice deleted")
                }
                .onFailure { err -> showToast(com.example.data.firestoreUserErrorMessage(err, isAr)) }
        }
    }

    fun seedBuiltInAdhanVoicesAdmin() {
        val repo = cloudRepo ?: return
        viewModelScope.launch {
            repo.adminSuite.seedBuiltInAdhanVoicesAdmin()
                .onSuccess {
                    showToast(if (currentProfile().language == "ar") "تم تحميل الأصوات المدمجة في الكتالوج" else "Built-in voices seeded")
                }
                .onFailure { err -> showToast(err.localizedMessage ?: "تعذر تحميل الأصوات المدمجة") }
        }
    }

    fun saveAdhanDefaultsAdmin(
        defaultModeId: String,
        defaultVoiceId: String,
        defaultFajrVoiceId: String,
        defaultShortToneId: String,
        defaultPreAlertMin: Int,
        enabledPrayers: List<String>
    ) {
        val repo = cloudRepo ?: return
        viewModelScope.launch {
            repo.adminSuite.saveAdhanDefaultsAdmin(
                defaultModeId = defaultModeId,
                defaultVoiceId = defaultVoiceId,
                defaultFajrVoiceId = defaultFajrVoiceId,
                defaultShortToneId = defaultShortToneId,
                defaultPreAlertMin = defaultPreAlertMin,
                enabledPrayers = enabledPrayers
            ).onSuccess { catVer ->
                showToast(
                    if (currentProfile().language == "ar") "تم نشر الافتراضيات (v$catVer) دون المساس باختيارات المستخدمين"
                    else "Defaults published (v$catVer) without overriding user settings"
                )
            }.onFailure { err -> showToast(err.localizedMessage ?: "تعذر نشر الإعدادات") }
        }
    }

    fun deleteAdhanErrorLogAdmin(errorId: String) {
        val repo = cloudRepo ?: return
        viewModelScope.launch {
            repo.adminSuite.deleteAdhanErrorLogAdmin(errorId)
                .onSuccess {
                    showToast(if (currentProfile().language == "ar") "تم إغلاق تقرير الخطأ" else "Error report cleared")
                }
                .onFailure { err -> showToast(err.localizedMessage ?: "تعذر الحذف") }
        }
    }

    /**
     * Explicitly applies Admin's published Adhan defaults to the user's local DataStore settings
     * ONLY after the user taps "Apply Defaults". Never invoked automatically!
     */
    fun applyAdminAdhanDefaultsWithConsent(context: Context) {
        val cfg = (appConfigState.value as? UiState.Success)?.data ?: return
        val city = _activeCity.value
        val cur = citySettingsMap.value[city.id] ?: CityPrayerSettings.forCity(city)
        val enabledSet = cfg.adhanDefaultEnabledPrayers.toSet()
        val updated = cur.copy(
            alertModeId = cfg.adhanDefaultModeId.ifBlank { cur.alertModeId },
            adhanVoiceId = cfg.adhanDefaultVoiceId.ifBlank { cur.adhanVoiceId },
            fajrVoiceId = cfg.adhanDefaultFajrVoiceId.ifBlank { cur.fajrVoiceId },
            useSeparateFajrSound = true,
            preAlertMinutes = cfg.adhanDefaultPreAlertMin.toInt().let { if (it in setOf(0, 5, 10, 15)) it else cur.preAlertMinutes },
            fajrAdhan = if (enabledSet.isEmpty()) cur.fajrAdhan else "fajr" in enabledSet,
            dhuhrAdhan = if (enabledSet.isEmpty()) cur.dhuhrAdhan else "dhuhr" in enabledSet,
            asrAdhan = if (enabledSet.isEmpty()) cur.asrAdhan else "asr" in enabledSet,
            maghribAdhan = if (enabledSet.isEmpty()) cur.maghribAdhan else "maghrib" in enabledSet,
            ishaAdhan = if (enabledSet.isEmpty()) cur.ishaAdhan else "isha" in enabledSet
        )
        viewModelScope.launch {
            prefsStore.saveAckAdminAdhanVersion(cfg.adhanAudioCatalogVersion)
            updateCitySettings(city.id, updated, context)
            showToast(
                if (currentProfile().language == "ar") "تم تطبيق الإعدادات الافتراضية الجديدة بموافقتك"
                else "New default Adhan settings applied"
            )
        }
    }

    fun dismissAdminAdhanDefaultsUpdate() {
        val cfg = (appConfigState.value as? UiState.Success)?.data ?: return
        viewModelScope.launch {
            prefsStore.saveAckAdminAdhanVersion(cfg.adhanAudioCatalogVersion)
            showToast(
                if (currentProfile().language == "ar") "تم الاحتفاظ بإعداداتك الشخصية المحلية"
                else "Kept your personal local Adhan settings"
            )
        }
    }

    fun submitAdhanDiagnosticReport(context: Context, prayerKey: String, errorCode: String, errorMessage: String) {
        val repo = cloudRepo ?: run {
            showToast(if (currentProfile().language == "ar") "التشخيص محفوظ محلياً — يتطلب إرسال التقارير للإدارة تسجيل الدخول" else "Diagnostics stay local — sending reports to Admin requires signing in")
            return
        }
        viewModelScope.launch {
            val res = repo.adminSuite.reportAdhanError(
                cityId = _activeCity.value.id,
                prayerKey = prayerKey,
                errorCode = errorCode,
                errorMessage = errorMessage,
                androidApi = android.os.Build.VERSION.SDK_INT,
                canExactAlarm = PrayerAlarmScheduler.canScheduleExactAlarms(context),
                hasNotifPermission = PrayerAlarmScheduler.hasNotificationPermission(context),
                appVersion = "1.0"
            )
            if (res.isSuccess) {
                showToast(if (currentProfile().language == "ar") "تم إرسال تقرير التشخيص للإدارة" else "Diagnostic report sent to Admin")
            }
        }
    }

    fun saveRamadanConfigAdmin(startDateIso: String, endDateIso: String, confirmed: Boolean) {
        val repo = cloudRepo ?: return
        viewModelScope.launch {
            val prevSnap = repo.adminSuite.captureDocumentSnapshot("app_config", "global")
            repo.saveRamadanConfigAdmin(startDateIso, endDateIso, confirmed)
                .onSuccess {
                    repo.adminSuite.bumpGlobalConfigVersion()
                    repo.adminSuite.logActionWithUndo(
                        action = "save_ramadan_date",
                        target = "$startDateIso (confirmed=$confirmed)",
                        section = com.example.model.AdminSection.RAMADAN_COUNTDOWN.key,
                        targetCollection = "app_config",
                        targetDocId = "global",
                        previousSnapshotJson = prevSnap,
                        canUndo = true
                    )
                    showToast(
                        if (currentProfile().language == "ar") "تم تحديث موعد شهر رمضان لجميع المستخدمين"
                        else "Ramadan date updated for all users"
                    )
                }
                .onFailure { err ->
                    showToast(err.localizedMessage ?: "تعذر حفظ موعد رمضان")
                }
        }
    }

    fun saveImsakiyahConfigAdmin(
        approvedMethodId: String,
        imsakOffsetMinutes: Int,
        approved: Boolean,
        noteAr: String,
        noteEn: String
    ) {
        val repo = cloudRepo ?: return
        viewModelScope.launch {
            val prevSnap = repo.adminSuite.captureDocumentSnapshot("app_config", "global")
            repo.saveImsakiyahConfigAdmin(
                approvedMethodId = approvedMethodId,
                imsakOffsetMinutes = imsakOffsetMinutes,
                approved = approved,
                noteAr = noteAr,
                noteEn = noteEn
            ).onSuccess {
                repo.adminSuite.bumpGlobalConfigVersion()
                repo.adminSuite.logActionWithUndo(
                    action = "save_imsakiyah_config",
                    target = "method=${approvedMethodId.ifBlank { "city_default" }},imsak=$imsakOffsetMinutes,approved=$approved",
                    section = com.example.model.AdminSection.RAMADAN_IMSAKIYAH.key,
                    targetCollection = "app_config",
                    targetDocId = "global",
                    previousSnapshotJson = prevSnap,
                    canUndo = true
                )
                showToast(
                    if (currentProfile().language == "ar") "تم اعتماد وحفظ إعدادات إمساكية رمضان"
                    else "Ramadan Imsakiyah settings saved"
                )
            }.onFailure { err ->
                showToast(err.localizedMessage ?: "تعذر حفظ إعدادات الإمساكية")
            }
        }
    }

    fun updateUserRoleAdmin(targetUserId: String, newRole: String) {
        val isAr = currentProfile().language == "ar"
        val repo = cloudRepo ?: run {
            showToast(if (isAr) "يرجى تسجيل الدخول بحساب المشرف أولاً" else "Sign in with an admin account first")
            return
        }
        viewModelScope.launch {
            repo.updateUserRoleAdmin(targetUserId, newRole)
                .onSuccess {
                    showToast(if (isAr) "تم تحديث الصلاحية" else "Role updated")
                    loadAdminUsers()
                }
                .onFailure { showToast(com.example.data.firestoreUserErrorMessage(it, isAr)) }
        }
    }

    // Islamic Seasons Manager Admin actions
    fun saveSeasonAdmin(season: IslamicSeasonDoc) {
        val isAr = currentProfile().language == "ar"
        val repo = cloudRepo ?: run {
            val msg = if (isAr) "يرجى تسجيل الدخول بحساب المشرف أولاً" else "Sign in with an admin account first"
            _themePublishState.value = com.example.ui.theme.ThemePublishState(
                status = com.example.ui.theme.ThemePublishStatus.FAILED,
                messageAr = msg,
                messageEn = "Sign in with an admin account first",
                targetKey = season.seasonKey,
                updatedAtMs = System.currentTimeMillis(),
                canRetry = false
            )
            showToast(msg)
            return
        }
        lastRetryThemePublish = { saveSeasonAdmin(season) }
        _themePublishState.value = com.example.ui.theme.ThemePublishState(
            status = com.example.ui.theme.ThemePublishStatus.PUBLISHING,
            messageAr = "جارٍ حفظ ونشر الثيم في Firestore...",
            messageEn = "Publishing theme to Firestore...",
            targetKey = season.seasonKey,
            updatedAtMs = System.currentTimeMillis()
        )
        viewModelScope.launch {
            val safeKey = IslamicSeasonResolver.sanitizeSeasonKey(season.seasonKey.ifBlank { season.nameEn })
            val prevSnap = repo.adminSuite.captureDocumentSnapshot("islamic_seasons", safeKey)
            repo.saveIslamicSeasonAdmin(season)
                .onSuccess {
                    repo.adminSuite.bumpGlobalConfigVersion()
                    repo.adminSuite.logActionWithUndo(
                        action = if (prevSnap == com.example.model.AdminUndoHelper.MARKER_CREATED) "create_season" else "update_season",
                        target = "${season.seasonKey} (prio=${season.priority})",
                        section = com.example.model.AdminSection.THEMES.key,
                        targetCollection = "islamic_seasons",
                        targetDocId = safeKey,
                        previousSnapshotJson = prevSnap,
                        canUndo = true
                    )
                    val updatedCache = (cachedSeasonsFlow.value.filterNot { it.seasonKey == safeKey } + season.copy(seasonKey = safeKey))
                    prefsStore.saveCachedSeasonalState(seasons = updatedCache)
                    _themePublishState.value = com.example.ui.theme.ThemePublishState(
                        status = com.example.ui.theme.ThemePublishStatus.SAVED_LOCAL,
                        messageAr = "تم حفظ تعديلات (${season.nameAr}) — اضغط «نشر للجميع» لتطبيقها على جميع الأجهزة",
                        messageEn = "Saved edits for ${season.nameEn} — tap Publish to apply globally",
                        targetKey = safeKey,
                        updatedAtMs = System.currentTimeMillis()
                    )
                    showToast(if (isAr) "تم حفظ التعديلات (لم يُنشر بعد للمستخدمين)" else "Changes saved (not yet published)")
                }
                .onFailure { err ->
                    val msg = com.example.data.firestoreUserErrorMessage(err, isAr)
                    _themePublishState.value = com.example.ui.theme.ThemePublishState(
                        status = com.example.ui.theme.ThemePublishStatus.FAILED,
                        messageAr = msg,
                        messageEn = err.message ?: "Publish failed",
                        targetKey = safeKey,
                        updatedAtMs = System.currentTimeMillis(),
                        canRetry = true
                    )
                    showToast(msg)
                }
        }
    }

    fun toggleSeasonEnabledAdmin(season: IslamicSeasonDoc, enabled: Boolean) {
        val isAr = currentProfile().language == "ar"
        val repo = cloudRepo ?: run {
            showToast(if (isAr) "يرجى تسجيل الدخول بحساب المشرف أولاً" else "Sign in with an admin account first")
            return
        }
        viewModelScope.launch {
            val prevSnap = repo.adminSuite.captureDocumentSnapshot("islamic_seasons", season.seasonKey)
            repo.toggleSeasonEnabledAdmin(season, enabled)
                .onSuccess {
                    repo.adminSuite.bumpGlobalConfigVersion()
                    repo.adminSuite.logActionWithUndo(
                        action = if (enabled) "enable_season" else "disable_season",
                        target = season.seasonKey,
                        section = com.example.model.AdminSection.THEMES.key,
                        targetCollection = "islamic_seasons",
                        targetDocId = season.seasonKey,
                        previousSnapshotJson = prevSnap,
                        canUndo = true
                    )
                    val updatedCache = cachedSeasonsFlow.value.map {
                        if (it.seasonKey == season.seasonKey) it.copy(enabled = enabled) else it
                    }
                    if (updatedCache.isNotEmpty()) prefsStore.saveCachedSeasonalState(seasons = updatedCache)
                    showToast(if (enabled) "تم تفعيل الثيم" else "تم تعطيل الثيم")
                }
                .onFailure { showToast(com.example.data.firestoreUserErrorMessage(it, isAr)) }
        }
    }

    fun deleteSeasonAdmin(seasonId: String) {
        val isAr = currentProfile().language == "ar"
        val repo = cloudRepo ?: run {
            showToast(if (isAr) "يرجى تسجيل الدخول بحساب المشرف أولاً" else "Sign in with an admin account first")
            return
        }
        viewModelScope.launch {
            val prevSnap = repo.adminSuite.captureDocumentSnapshot("islamic_seasons", seasonId)
            repo.deleteIslamicSeasonAdmin(seasonId)
                .onSuccess {
                    repo.adminSuite.bumpGlobalConfigVersion()
                    repo.adminSuite.logActionWithUndo(
                        action = "delete_season",
                        target = seasonId,
                        section = com.example.model.AdminSection.THEMES.key,
                        targetCollection = "islamic_seasons",
                        targetDocId = seasonId,
                        previousSnapshotJson = prevSnap,
                        canUndo = prevSnap.isNotBlank() && prevSnap != com.example.model.AdminUndoHelper.MARKER_CREATED
                    )
                    val updatedCache = cachedSeasonsFlow.value.filterNot { it.seasonKey == seasonId }
                    if (updatedCache.isNotEmpty()) prefsStore.saveCachedSeasonalState(seasons = updatedCache)
                    showToast(if (isAr) "تم حذف المناسبة" else "Season deleted")
                }
                .onFailure { showToast(com.example.data.firestoreUserErrorMessage(it, isAr)) }
        }
    }

    fun seedDefaultSeasonsAdmin() {
        val isAr = currentProfile().language == "ar"
        val repo = cloudRepo ?: run {
            showToast(if (isAr) "يرجى تسجيل الدخول بحساب المشرف أولاً" else "Sign in with an admin account first")
            return
        }
        viewModelScope.launch {
            repo.seedDefaultSeasonsAdmin()
                .onSuccess {
                    repo.adminSuite.bumpGlobalConfigVersion()
                    repo.adminSuite.logActionWithUndo(
                        action = "seed_seasons",
                        target = "built_in_presets",
                        section = com.example.model.AdminSection.THEMES.key
                    )
                    showToast(if (isAr) "تمت مزامنة جميع المناسبات الافتراضية إلى Firebase" else "Default seasons synced")
                }
                .onFailure { showToast(com.example.data.firestoreUserErrorMessage(it, isAr)) }
        }
    }

    fun saveSeasonModeAdmin(mode: String, manualSeasonKey: String = "") {
        val isAr = currentProfile().language == "ar"
        val repo = cloudRepo ?: run {
            val msg = if (isAr) "يرجى تسجيل الدخول بحساب المشرف أولاً" else "Sign in with an admin account first"
            _themePublishState.value = com.example.ui.theme.ThemePublishState(
                status = com.example.ui.theme.ThemePublishStatus.FAILED,
                messageAr = msg,
                messageEn = "Sign in with an admin account first",
                targetKey = manualSeasonKey,
                updatedAtMs = System.currentTimeMillis(),
                canRetry = false
            )
            showToast(msg)
            return
        }
        lastRetryThemePublish = { saveSeasonModeAdmin(mode, manualSeasonKey) }
        _themePublishState.value = com.example.ui.theme.ThemePublishState(
            status = com.example.ui.theme.ThemePublishStatus.PUBLISHING,
            messageAr = "جارٍ نشر الثيم المختار لجميع الأجهزة...",
            messageEn = "Publishing active theme to all devices...",
            targetKey = manualSeasonKey,
            updatedAtMs = System.currentTimeMillis()
        )
        viewModelScope.launch {
            val prevSnap = repo.adminSuite.captureDocumentSnapshot("app_config", "global")
            val currentPolicy = themePolicyFlow.value
            val currentEmail = currentProfile().email.ifBlank { "admin" }
            val merged = allMergedSeasons()
            val targetSeason = if (mode == "manual" && manualSeasonKey.isNotBlank()) {
                merged.firstOrNull { it.seasonKey == manualSeasonKey }
                    ?: IslamicSeasonPresets.defaultSeason
            } else null

            // Central atomic publish/unpublish inside `app_settings/theme` FIRST so guests & users sync immediately
            val globalResult = when {
                mode == "manual" && targetSeason != null ->
                    repo.publishGlobalTheme(targetSeason, currentPolicy, currentEmail)
                mode == "default" || mode == "auto" ->
                    repo.unpublishGlobalTheme(currentPolicy, currentEmail)
                else -> Result.success(null)
            }
            if (globalResult.isFailure) {
                val err = globalResult.exceptionOrNull() ?: IllegalStateException("Publish failed")
                val msg = com.example.data.firestoreUserErrorMessage(err, isAr)
                _themePublishState.value = com.example.ui.theme.ThemePublishState(
                    status = com.example.ui.theme.ThemePublishStatus.FAILED,
                    messageAr = msg,
                    messageEn = err.message ?: "Publish failed",
                    targetKey = manualSeasonKey.ifBlank { mode },
                    updatedAtMs = System.currentTimeMillis(),
                    canRetry = true
                )
                showToast(msg)
                return@launch
            }

            repo.saveSeasonModeAdmin(mode, manualSeasonKey)
                .onSuccess {
                    if (currentPolicy.forceAdminTheme) {
                        val alignedPolicy = when {
                            mode == "manual" && manualSeasonKey.isNotBlank() -> currentPolicy.copy(
                                forcedThemeKey = manualSeasonKey,
                                previousThemeKey = activeSeasonTheme.value.season.seasonKey.ifBlank { currentPolicy.previousThemeKey }
                            )
                            mode == "default" || mode == "auto" -> currentPolicy.copy(
                                forceAdminTheme = false,
                                previousThemeKey = activeSeasonTheme.value.season.seasonKey.ifBlank { currentPolicy.previousThemeKey }
                            )
                            else -> null
                        }
                        if (alignedPolicy != null) {
                            repo.saveThemePolicy(alignedPolicy, currentEmail)
                        }
                    } else if (manualSeasonKey.isNotBlank() && manualSeasonKey != activeSeasonTheme.value.season.seasonKey) {
                        val prevUpdate = currentPolicy.copy(
                            previousThemeKey = activeSeasonTheme.value.season.seasonKey.ifBlank { currentPolicy.previousThemeKey }
                        )
                        com.example.model.IslamicThemePolicyStore.applyLocal(prevUpdate, force = true)
                    }

                    repo.adminSuite.bumpGlobalConfigVersion()
                    repo.adminSuite.logActionWithUndo(
                        action = "set_season_mode",
                        target = "$mode:$manualSeasonKey",
                        section = com.example.model.AdminSection.THEMES.key,
                        targetCollection = "app_config",
                        targetDocId = "global",
                        previousSnapshotJson = prevSnap,
                        canUndo = true
                    )
                    prefsStore.updateCachedAdminSeasonMode(mode, manualSeasonKey)
                    val verLabel = globalResult.getOrNull()?.themeVersion?.let { " (v$it)" }.orEmpty()
                    val msgAr = when (mode) {
                        "manual" -> "تم النشر ✓$verLabel وتطبيق الثيم على جميع الزوار والمسجلين"
                        "default" -> "تم إلغاء النشر$verLabel واستعادة الثيم الافتراضي للجميع"
                        else -> "تم النشر$verLabel وتفعيل الجدولة التلقائية للمناسبات"
                    }
                    val msgEn = when (mode) {
                        "manual" -> "Published ✓$verLabel to all guests & signed-in users"
                        "default" -> "Unpublished$verLabel & restored default theme"
                        else -> "Published$verLabel & enabled auto seasonal schedule"
                    }
                    _themePublishState.value = com.example.ui.theme.ThemePublishState(
                        status = com.example.ui.theme.ThemePublishStatus.PUBLISHED,
                        messageAr = msgAr,
                        messageEn = msgEn,
                        targetKey = manualSeasonKey.ifBlank { mode },
                        updatedAtMs = System.currentTimeMillis()
                    )
                    showToast(if (isAr) msgAr else msgEn)
                }
                .onFailure { err ->
                    val msg = com.example.data.firestoreUserErrorMessage(err, isAr)
                    _themePublishState.value = com.example.ui.theme.ThemePublishState(
                        status = com.example.ui.theme.ThemePublishStatus.FAILED,
                        messageAr = msg,
                        messageEn = err.message ?: "Publish failed",
                        targetKey = manualSeasonKey.ifBlank { mode },
                        updatedAtMs = System.currentTimeMillis(),
                        canRetry = true
                    )
                    showToast(msg)
                }
        }
    }

    fun publishGlobalThemeAdmin(season: IslamicSeasonDoc, onComplete: ((Boolean) -> Unit)? = null) {
        val isAr = currentProfile().language == "ar"
        val repo = cloudRepo ?: run {
            val msg = if (isAr) "يرجى تسجيل الدخول بحساب المشرف أولاً" else "Sign in with an admin account first"
            _themePublishState.value = com.example.ui.theme.ThemePublishState(
                status = com.example.ui.theme.ThemePublishStatus.FAILED,
                messageAr = msg,
                messageEn = "Sign in with an admin account first",
                targetKey = season.seasonKey,
                updatedAtMs = System.currentTimeMillis(),
                canRetry = false
            )
            showToast(msg)
            onComplete?.invoke(false)
            return
        }
        lastRetryThemePublish = { publishGlobalThemeAdmin(season, onComplete) }
        _themePublishState.value = com.example.ui.theme.ThemePublishState(
            status = com.example.ui.theme.ThemePublishStatus.PUBLISHING,
            messageAr = "جارٍ نشر «${season.nameAr}» في Firebase لجميع الأجهزة...",
            messageEn = "Publishing ${season.nameEn} to Firebase...",
            targetKey = season.seasonKey,
            updatedAtMs = System.currentTimeMillis()
        )
        viewModelScope.launch {
            val email = currentProfile().email.ifBlank { "admin" }
            val policy = themePolicyFlow.value
            val safeKey = IslamicSeasonResolver.sanitizeSeasonKey(season.seasonKey.ifBlank { season.nameEn })
            val normalized = season.copy(seasonKey = safeKey, enabled = true)
            repo.publishGlobalTheme(normalized, policy, email)
                .onSuccess { confirmed ->
                    runCatching { repo.saveIslamicSeasonAdmin(normalized) }
                    runCatching { repo.saveSeasonModeAdmin("manual", safeKey) }
                    runCatching { repo.adminSuite.bumpGlobalConfigVersion() }
                    runCatching {
                        repo.logAdminAction(
                            action = "publish_global_theme",
                            target = "$safeKey (v${confirmed.themeVersion})"
                        )
                    }
                    prefsStore.updateCachedAdminSeasonMode("manual", safeKey)
                    val msgAr = "تم النشر ✓ (${confirmed.nameAr} • v${confirmed.themeVersion}) — جارٍ تحديث جميع الأجهزة فوراً"
                    val msgEn = "Published ✓ (${confirmed.nameEn} • v${confirmed.themeVersion})"
                    _themePublishState.value = com.example.ui.theme.ThemePublishState(
                        status = com.example.ui.theme.ThemePublishStatus.PUBLISHED,
                        messageAr = msgAr,
                        messageEn = msgEn,
                        targetKey = safeKey,
                        updatedAtMs = System.currentTimeMillis()
                    )
                    showToast(if (isAr) msgAr else msgEn)
                    onComplete?.invoke(true)
                }
                .onFailure { err ->
                    val msg = com.example.data.firestoreUserErrorMessage(err, isAr)
                    _themePublishState.value = com.example.ui.theme.ThemePublishState(
                        status = com.example.ui.theme.ThemePublishStatus.FAILED,
                        messageAr = msg,
                        messageEn = err.message ?: "Publish failed",
                        targetKey = safeKey,
                        updatedAtMs = System.currentTimeMillis(),
                        canRetry = true
                    )
                    showToast(msg)
                    onComplete?.invoke(false)
                }
        }
    }

    fun unpublishGlobalThemeAdmin(onComplete: ((Boolean) -> Unit)? = null) {
        val isAr = currentProfile().language == "ar"
        val repo = cloudRepo ?: run {
            showToast(if (isAr) "يرجى تسجيل الدخول بحساب المشرف أولاً" else "Sign in with an admin account first")
            onComplete?.invoke(false)
            return
        }
        lastRetryThemePublish = { unpublishGlobalThemeAdmin(onComplete) }
        _themePublishState.value = com.example.ui.theme.ThemePublishState(
            status = com.example.ui.theme.ThemePublishStatus.PUBLISHING,
            messageAr = "جارٍ إلغاء نشر الثيم العام...",
            messageEn = "Unpublishing global theme...",
            updatedAtMs = System.currentTimeMillis()
        )
        viewModelScope.launch {
            val email = currentProfile().email.ifBlank { "admin" }
            val policy = themePolicyFlow.value
            repo.unpublishGlobalTheme(policy, email)
                .onSuccess { confirmed ->
                    runCatching { repo.saveSeasonModeAdmin("default", "") }
                    if (policy.forceAdminTheme) {
                        runCatching { repo.saveThemePolicy(policy.copy(forceAdminTheme = false), email) }
                    }
                    runCatching {
                        repo.logAdminAction(
                            action = "unpublish_global_theme",
                            target = "v${confirmed.themeVersion}"
                        )
                    }
                    prefsStore.updateCachedAdminSeasonMode("default", "")
                    val msgAr = "تم إلغاء نشر الثيم العام (v${confirmed.themeVersion}) وعودة الجميع للافتراضي"
                    val msgEn = "Global theme unpublished (v${confirmed.themeVersion})"
                    _themePublishState.value = com.example.ui.theme.ThemePublishState(
                        status = com.example.ui.theme.ThemePublishStatus.PUBLISHED,
                        messageAr = msgAr,
                        messageEn = msgEn,
                        updatedAtMs = System.currentTimeMillis()
                    )
                    showToast(if (isAr) msgAr else msgEn)
                    onComplete?.invoke(true)
                }
                .onFailure { err ->
                    val msg = com.example.data.firestoreUserErrorMessage(err, isAr)
                    _themePublishState.value = com.example.ui.theme.ThemePublishState(
                        status = com.example.ui.theme.ThemePublishStatus.FAILED,
                        messageAr = msg,
                        messageEn = err.message ?: "Unpublish failed",
                        updatedAtMs = System.currentTimeMillis(),
                        canRetry = true
                    )
                    showToast(msg)
                    onComplete?.invoke(false)
                }
        }
    }

    fun setAllowUserThemeSelectionAdmin(allowed: Boolean) {
        val updated = themePolicyFlow.value.copy(allowUserThemeSelection = allowed)
        saveThemePolicyAdmin(updated)
    }

    fun saveThemePolicyAdmin(
        draft: com.example.model.IslamicThemePolicy,
        onResult: (Boolean, com.example.model.IslamicThemePolicy?, String?) -> Unit = { _, _, _ -> }
    ) {
        val isAr = currentProfile().language == "ar"
        val repo = cloudRepo ?: run {
            val msg = if (isAr) "يرجى تسجيل الدخول بحساب المشرف أولاً" else "Sign in with an admin account first"
            _themePublishState.value = com.example.ui.theme.ThemePublishState(
                status = com.example.ui.theme.ThemePublishStatus.FAILED,
                messageAr = msg,
                messageEn = "Sign in with an admin account first",
                updatedAtMs = System.currentTimeMillis(),
                canRetry = false
            )
            showToast(msg)
            onResult(false, null, msg)
            return
        }
        lastRetryThemePublish = { saveThemePolicyAdmin(draft, onResult) }
        _themePublishState.value = com.example.ui.theme.ThemePublishState(
            status = com.example.ui.theme.ThemePublishStatus.PUBLISHING,
            messageAr = "جارٍ حفظ ونشر سياسة الثيمات...",
            messageEn = "Publishing theme policy...",
            targetKey = draft.forcedThemeKey,
            updatedAtMs = System.currentTimeMillis()
        )
        viewModelScope.launch {
            val currentEmail = currentProfile().email.ifBlank { "admin" }
            val withPrev = draft.copy(
                previousThemeKey = activeSeasonTheme.value.season.seasonKey.ifBlank { draft.previousThemeKey }
            )
            repo.saveThemePolicy(withPrev, currentEmail)
                .onSuccess { confirmed ->
                    // Mirror policy flags into central `app_settings/theme` so guests immediately enforce them!
                    repo.syncPolicyFlagsToGlobalTheme(confirmed, currentEmail)
                    repo.adminSuite.bumpGlobalConfigVersion()
                    repo.logAdminAction(
                        action = "update_theme_policy",
                        target = "allowUser=${confirmed.allowUserThemeSelection},force=${confirmed.forceAdminTheme}:${confirmed.forcedThemeKey},v=${confirmed.policyVersion}"
                    )
                    if (confirmed.globalHijriOffsetDays != _hijriDayOffset.value) {
                        _hijriDayOffset.value = confirmed.globalHijriOffsetDays
                        prefsStore.saveHijriDayOffset(confirmed.globalHijriOffsetDays)
                        refreshLocalTimeAndPrayers(context = null, forceRecalc = true)
                    }
                    _themePublishState.value = com.example.ui.theme.ThemePublishState(
                        status = com.example.ui.theme.ThemePublishStatus.PUBLISHED,
                        messageAr = "تم حفظ ونشر سياسة الثيمات (الإصدار v${confirmed.policyVersion})",
                        messageEn = "Theme policy published (v${confirmed.policyVersion})",
                        targetKey = confirmed.forcedThemeKey,
                        updatedAtMs = System.currentTimeMillis()
                    )
                    showToast(if (isAr) "تم حفظ ونشر سياسة الثيمات الإسلامية" else "Theme policy saved & published")
                    onResult(true, confirmed, null)
                }
                .onFailure { err ->
                    val msg = com.example.data.firestoreUserErrorMessage(err, isAr)
                    _themePublishState.value = com.example.ui.theme.ThemePublishState(
                        status = com.example.ui.theme.ThemePublishStatus.FAILED,
                        messageAr = msg,
                        messageEn = err.message ?: "Policy publish failed",
                        updatedAtMs = System.currentTimeMillis(),
                        canRetry = true
                    )
                    showToast(msg)
                    onResult(false, null, msg)
                }
        }
    }

    fun restorePreviousThemeAdmin() {
        val isAr = currentProfile().language == "ar"
        val repo = cloudRepo ?: run {
            showToast(if (isAr) "يرجى تسجيل الدخول بحساب المشرف أولاً" else "Sign in with an admin account first")
            return
        }
        lastRetryThemePublish = { restorePreviousThemeAdmin() }
        _themePublishState.value = com.example.ui.theme.ThemePublishState(
            status = com.example.ui.theme.ThemePublishStatus.PUBLISHING,
            messageAr = "جارٍ استعادة ونشر الثيم السابق...",
            messageEn = "Restoring previous theme...",
            updatedAtMs = System.currentTimeMillis()
        )
        viewModelScope.launch {
            val email = currentProfile().email.ifBlank { "admin" }
            val policy = themePolicyFlow.value
            repo.restorePreviousGlobalTheme(policy, allMergedSeasons(), email)
                .onSuccess { confirmed ->
                    runCatching { repo.saveSeasonModeAdmin("manual", confirmed.publishedThemeKey) }
                    runCatching {
                        repo.logAdminAction(
                            action = "restore_previous_theme",
                            target = "${confirmed.publishedThemeKey} (v${confirmed.themeVersion})"
                        )
                    }
                    prefsStore.updateCachedAdminSeasonMode("manual", confirmed.publishedThemeKey)
                    val msgAr = "تمت استعادة ونشر الثيم السابق: ${confirmed.nameAr} (v${confirmed.themeVersion})"
                    val msgEn = "Restored previous theme: ${confirmed.nameEn} (v${confirmed.themeVersion})"
                    _themePublishState.value = com.example.ui.theme.ThemePublishState(
                        status = com.example.ui.theme.ThemePublishStatus.PUBLISHED,
                        messageAr = msgAr,
                        messageEn = msgEn,
                        targetKey = confirmed.publishedThemeKey,
                        updatedAtMs = System.currentTimeMillis()
                    )
                    showToast(if (isAr) msgAr else msgEn)
                }
                .onFailure { err ->
                    val msg = com.example.data.firestoreUserErrorMessage(err, isAr)
                    _themePublishState.value = com.example.ui.theme.ThemePublishState(
                        status = com.example.ui.theme.ThemePublishStatus.FAILED,
                        messageAr = msg,
                        messageEn = err.message ?: "Restore failed",
                        updatedAtMs = System.currentTimeMillis(),
                        canRetry = true
                    )
                    showToast(msg)
                }
        }
    }

    fun allMergedSeasons(): List<IslamicSeasonDoc> {
        val remote = (seasonsState.value as? UiState.Success)?.data.orEmpty()
        return IslamicSeasonResolver.mergeWithPresets(remote.ifEmpty { cachedSeasonsFlow.value })
    }

    // Islamic Calendar Events Admin actions
    fun saveIslamicEventAdmin(event: com.example.model.IslamicEventDoc, onComplete: ((Boolean) -> Unit)? = null) {
        val isAr = currentProfile().language == "ar"
        val repo = cloudRepo ?: run {
            showToast(if (isAr) "يرجى تسجيل الدخول بحساب المشرف أولاً" else "Sign in with an admin account first")
            onComplete?.invoke(false)
            return
        }
        viewModelScope.launch {
            repo.adminSuite.saveIslamicEventAdmin(event)
                .onSuccess {
                    showToast(if (isAr) "تم حفظ المناسبة في التقويم الإسلامي" else "Islamic event saved")
                    onComplete?.invoke(true)
                }
                .onFailure { err ->
                    showToast(com.example.data.firestoreUserErrorMessage(err, isAr))
                    onComplete?.invoke(false)
                }
        }
    }

    fun toggleIslamicEventPublishedAdmin(event: com.example.model.IslamicEventDoc, published: Boolean) {
        saveIslamicEventAdmin(event.copy(published = published))
    }

    fun deleteIslamicEventAdmin(eventId: String, titleLabel: String) {
        val isAr = currentProfile().language == "ar"
        val repo = cloudRepo ?: run {
            showToast(if (isAr) "يرجى تسجيل الدخول بحساب المشرف أولاً" else "Sign in with an admin account first")
            return
        }
        viewModelScope.launch {
            repo.adminSuite.deleteIslamicEventAdmin(eventId, titleLabel)
                .onSuccess {
                    showToast(if (isAr) "تم حذف المناسبة" else "Event deleted")
                }
                .onFailure {
                    showToast(com.example.data.firestoreUserErrorMessage(it, isAr))
                }
        }
    }

    fun seedDefaultEventsAdmin() {
        val isAr = currentProfile().language == "ar"
        val repo = cloudRepo ?: run {
            showToast(if (isAr) "يرجى تسجيل الدخول بحساب المشرف أولاً" else "Sign in with an admin account first")
            return
        }
        viewModelScope.launch {
            repo.adminSuite.seedDefaultEventsAdmin()
                .onSuccess {
                    showToast(if (isAr) "تمت إضافة المناسبات الإسلامية الأساسية" else "Default Islamic events seeded")
                }
                .onFailure {
                    showToast(com.example.data.firestoreUserErrorMessage(it, isAr))
                }
        }
    }

    // Per-Section Admin Member Permissions
    fun saveAdminMemberPermissions(
        uid: String,
        email: String,
        displayName: String,
        permissions: List<String>,
        enabled: Boolean,
        onComplete: ((Boolean) -> Unit)? = null
    ) {
        val isAr = currentProfile().language == "ar"
        val repo = cloudRepo ?: run {
            showToast(if (isAr) "يرجى تسجيل الدخول بحساب المشرف أولاً" else "Sign in with an admin account first")
            onComplete?.invoke(false)
            return
        }
        viewModelScope.launch {
            repo.adminSuite.saveAdminMemberPermissions(uid, email, displayName, permissions, enabled)
                .onSuccess {
                    showToast(if (isAr) "تم تحديث صلاحيات الأقسام بنجاح" else "Section permissions updated")
                    onComplete?.invoke(true)
                }
                .onFailure { err ->
                    showToast(com.example.data.firestoreUserErrorMessage(err, isAr))
                    onComplete?.invoke(false)
                }
        }
    }

    fun deleteAdminMember(uid: String, emailLabel: String) {
        val isAr = currentProfile().language == "ar"
        val repo = cloudRepo ?: run {
            showToast(if (isAr) "يرجى تسجيل الدخول بحساب المشرف أولاً" else "Sign in with an admin account first")
            return
        }
        viewModelScope.launch {
            repo.adminSuite.deleteAdminMember(uid, emailLabel)
                .onSuccess {
                    showToast(if (isAr) "تم إلغاء صلاحيات المشرف" else "Admin access revoked")
                }
                .onFailure {
                    showToast(com.example.data.firestoreUserErrorMessage(it, isAr))
                }
        }
    }

    fun undoAdminChange(log: AdminAuditLogDoc) {
        val isAr = currentProfile().language == "ar"
        val repo = cloudRepo ?: run {
            showToast(if (isAr) "يرجى تسجيل الدخول بحساب المشرف أولاً" else "Sign in with an admin account first")
            return
        }
        viewModelScope.launch {
            repo.adminSuite.undoAdminChange(log)
                .onSuccess {
                    showToast(
                        if (isAr) "تم التراجع عن التعديل: ${log.action}"
                        else "Undone: ${log.action}"
                    )
                }
                .onFailure { err ->
                    showToast(com.example.data.firestoreUserErrorMessage(err, isAr))
                }
        }
    }

    // Global Cities Manager Admin actions (adds/updates cities globally without app updates)
    fun saveCityAdmin(
        cityId: String?,
        nameAr: String,
        nameEn: String,
        countryAr: String,
        countryEn: String,
        countryCode: String,
        regionAr: String,
        regionEn: String,
        latitude: Double,
        longitude: Double,
        timeZoneId: String,
        defaultMethodId: String,
        source: String = "Open-Meteo Geocoding",
        verified: Boolean = true,
        elevationMeters: Double = 0.0,
        zoneAr: String = "",
        zoneEn: String = "",
        districtAr: String = "",
        districtEn: String = "",
        defaultFajrOffset: Int = 0,
        defaultSunriseOffset: Int = 0,
        defaultDhuhrOffset: Int = 0,
        defaultAsrOffset: Int = 0,
        defaultMaghribOffset: Int = 0,
        defaultIshaOffset: Int = 0,
        enabled: Boolean = true,
        onComplete: ((Boolean) -> Unit)? = null
    ) {
        val isAr = currentProfile().language == "ar"
        val repo = cloudRepo ?: run {
            showToast(if (isAr) "يرجى تسجيل الدخول بحساب المشرف أولاً" else "Sign in with an admin account first")
            onComplete?.invoke(false)
            return
        }
        viewModelScope.launch {
            val cleanCc = countryCode.trim().uppercase(java.util.Locale.US)
            val predictedId = cityId?.takeIf { it.isNotBlank() }
                ?: com.example.model.CityValidator.sanitizeCityId(cleanCc, nameEn.ifBlank { nameAr })
            val prevSnap = repo.adminSuite.captureDocumentSnapshot("cities", predictedId)
            repo.saveCityAdmin(
                cityId = cityId,
                nameAr = nameAr,
                nameEn = nameEn,
                countryAr = countryAr,
                countryEn = countryEn,
                countryCode = countryCode,
                regionAr = regionAr,
                regionEn = regionEn,
                latitude = latitude,
                longitude = longitude,
                timeZoneId = timeZoneId,
                defaultMethodId = defaultMethodId,
                source = source,
                verified = verified,
                elevationMeters = elevationMeters,
                zoneAr = zoneAr,
                zoneEn = zoneEn,
                districtAr = districtAr,
                districtEn = districtEn,
                defaultFajrOffset = defaultFajrOffset,
                defaultSunriseOffset = defaultSunriseOffset,
                defaultDhuhrOffset = defaultDhuhrOffset,
                defaultAsrOffset = defaultAsrOffset,
                defaultMaghribOffset = defaultMaghribOffset,
                defaultIshaOffset = defaultIshaOffset,
                enabled = enabled
            ).onSuccess { savedId ->
                repo.adminSuite.logActionWithUndo(
                    action = if (prevSnap == com.example.model.AdminUndoHelper.MARKER_CREATED) "create_city" else "update_city",
                    target = "$savedId ($countryCode)",
                    section = com.example.model.AdminSection.CITIES.key,
                    targetCollection = "cities",
                    targetDocId = savedId,
                    previousSnapshotJson = prevSnap,
                    canUndo = true
                )
                showToast(if (isAr) "تم حفظ المنطقة/المدينة في قاعدة البيانات العالمية" else "City saved to global database")
                onComplete?.invoke(true)
            }.onFailure { err ->
                showToast(com.example.data.firestoreUserErrorMessage(err, isAr))
                onComplete?.invoke(false)
            }
        }
    }

    fun setCityEnabledAdmin(city: CityDoc, enabled: Boolean) {
        saveCityAdmin(
            cityId = city.id,
            nameAr = city.nameAr,
            nameEn = city.nameEn,
            countryAr = city.countryAr,
            countryEn = city.countryEn,
            countryCode = city.countryCode,
            regionAr = city.regionAr,
            regionEn = city.regionEn,
            latitude = city.latitude,
            longitude = city.longitude,
            timeZoneId = city.timeZoneId,
            defaultMethodId = city.defaultMethodId,
            source = city.source,
            verified = city.verified,
            elevationMeters = city.elevationMeters,
            zoneAr = city.zoneAr,
            zoneEn = city.zoneEn,
            districtAr = city.districtAr,
            districtEn = city.districtEn,
            defaultFajrOffset = city.defaultFajrOffset.toInt(),
            defaultSunriseOffset = city.defaultSunriseOffset.toInt(),
            defaultDhuhrOffset = city.defaultDhuhrOffset.toInt(),
            defaultAsrOffset = city.defaultAsrOffset.toInt(),
            defaultMaghribOffset = city.defaultMaghribOffset.toInt(),
            defaultIshaOffset = city.defaultIshaOffset.toInt(),
            enabled = enabled
        )
    }

    fun deleteCityAdmin(cityId: String) {
        val isAr = currentProfile().language == "ar"
        val repo = cloudRepo ?: run {
            showToast(if (isAr) "يرجى تسجيل الدخول بحساب المشرف أولاً" else "Sign in with an admin account first")
            return
        }
        viewModelScope.launch {
            val prevSnap = repo.adminSuite.captureDocumentSnapshot("cities", cityId)
            repo.deleteCityAdmin(cityId)
                .onSuccess {
                    repo.adminSuite.logActionWithUndo(
                        action = "delete_city",
                        target = cityId,
                        section = com.example.model.AdminSection.CITIES.key,
                        targetCollection = "cities",
                        targetDocId = cityId,
                        previousSnapshotJson = prevSnap,
                        canUndo = prevSnap.isNotBlank() && prevSnap != com.example.model.AdminUndoHelper.MARKER_CREATED
                    )
                    showToast(if (isAr) "تم حذف المدينة من السحابة" else "City deleted from cloud")
                }
                .onFailure {
                    showToast(com.example.data.firestoreUserErrorMessage(it, isAr))
                }
        }
    }

    // -----------------------------------------------------------------------
    // Integrated Islamic Platform Actions (Offline-First, Zero-Risk Local Persistence)
    // -----------------------------------------------------------------------
    private val assistantRepo: com.example.model.QuranAssistantRepository =
        com.example.model.OfflineGroundedAssistantRepository()

    fun getAssistantRepository(): com.example.model.QuranAssistantRepository = assistantRepo

    suspend fun getCachedAyahsForAssistant(limit: Int = 500): List<com.example.data.CachedAyahEntity> =
        quranRepo.getAllCachedAyahsLimited(limit)

    fun saveShareTheme(theme: com.example.model.ShareCardTheme) {
        viewModelScope.launch { prefsStore.saveShareThemeId(theme.id) }
    }

    fun ensureStarterHifzItems() {
        viewModelScope.launch {
            val existing = prefsStore.hifzItemsFlow.first()
            if (existing.isEmpty()) {
                val today = com.example.model.HifzReviewScheduler.currentEpochDay(timeZoneId = activeCity.value.timeZoneId)
                prefsStore.saveHifzItems(com.example.model.HifzReviewScheduler.defaultStarterItems(today))
            }
        }
    }

    fun addHifzItem(
        surahNumber: Int,
        surahNameAr: String,
        surahNameEn: String,
        ayahStart: Int,
        ayahEnd: Int,
        note: String = ""
    ) {
        viewModelScope.launch {
            val current = prefsStore.hifzItemsFlow.first()
            val today = com.example.model.HifzReviewScheduler.currentEpochDay(timeZoneId = activeCity.value.timeZoneId)
            val safeStart = ayahStart.coerceAtLeast(1)
            val safeEnd = ayahEnd.coerceAtLeast(safeStart)
            val id = "hifz_${surahNumber}_${safeStart}_${safeEnd}_${System.currentTimeMillis() % 10000}"
            val item = com.example.model.HifzReviewItem(
                id = id,
                surahNumber = surahNumber,
                surahNameAr = surahNameAr,
                surahNameEn = surahNameEn,
                ayahStart = safeStart,
                ayahEnd = safeEnd,
                masteryLevel = 0,
                intervalDays = 1,
                easeFactor = 2.5,
                nextReviewEpochDay = today,
                totalReviews = 0,
                note = note.trim()
            )
            prefsStore.saveHifzItems(listOf(item) + current)
            showToast(if (currentProfile().language == "ar") "تمت إضافة ورد الحفظ" else "Hifz item added")
        }
    }

    fun reviewHifzItem(itemId: String, quality: com.example.model.ReviewQuality) {
        viewModelScope.launch {
            val current = prefsStore.hifzItemsFlow.first()
            val today = com.example.model.HifzReviewScheduler.currentEpochDay(timeZoneId = activeCity.value.timeZoneId)
            val updated = current.map { item ->
                if (item.id == itemId) com.example.model.HifzReviewScheduler.applyReview(item, quality, today)
                else item
            }
            prefsStore.saveHifzItems(updated)
        }
    }

    fun deleteHifzItem(itemId: String) {
        viewModelScope.launch {
            val current = prefsStore.hifzItemsFlow.first()
            prefsStore.saveHifzItems(current.filterNot { it.id == itemId })
        }
    }

    fun incrementDailyDeed(deedId: String, targetCount: Int) {
        viewModelScope.launch {
            val todayIso = localClock.value.gregorianIso.ifBlank {
                LocalTimeEngine.todayIsoInTimeZone(activeCity.value.timeZoneId)
            }
            val prev = prefsStore.dailyDeedsStateFlow.first()
            val activeMap = if (prev.dateIso == todayIso) prev.progressById.toMutableMap() else mutableMapOf()
            val before = activeMap[deedId] ?: 0
            val after = (before + 1).coerceAtMost(targetCount.coerceAtLeast(1))
            activeMap[deedId] = after
            val justCompleted = before < targetCount && after >= targetCount
            val totalAllTime = if (justCompleted) prev.totalDeedsCompletedAllTime + 1 else prev.totalDeedsCompletedAllTime
            val newStreak = if (justCompleted && prev.lastCompletedDateIso != todayIso) {
                prev.deedStreakDays + 1
            } else prev.deedStreakDays
            val newLastDate = if (justCompleted) todayIso else prev.lastCompletedDateIso
            prefsStore.saveDailyDeedsState(
                com.example.model.DailyDeedsState(
                    dateIso = todayIso,
                    progressById = activeMap,
                    totalDeedsCompletedAllTime = totalAllTime,
                    deedStreakDays = newStreak,
                    lastCompletedDateIso = newLastDate
                )
            )
        }
    }

    fun resetDailyDeed(deedId: String) {
        viewModelScope.launch {
            val todayIso = localClock.value.gregorianIso.ifBlank {
                LocalTimeEngine.todayIsoInTimeZone(activeCity.value.timeZoneId)
            }
            val prev = prefsStore.dailyDeedsStateFlow.first()
            val activeMap = if (prev.dateIso == todayIso) prev.progressById.toMutableMap() else mutableMapOf()
            activeMap[deedId] = 0
            prefsStore.saveDailyDeedsState(prev.copy(dateIso = todayIso, progressById = activeMap))
        }
    }

    fun searchQuranOfflineFallback(keyword: String) {
        val norm = com.example.model.ArabicTextNormalizer.normalize(keyword)
        if (norm.length < 2) {
            _searchResults.value = null
            return
        }
        _searchResults.value = UiState.Loading
        viewModelScope.launch {
            quranRepo.searchQuran(keyword)
                .onSuccess { matches ->
                    if (matches.isNotEmpty()) {
                        _searchResults.value = UiState.Success(matches)
                    } else {
                        val local = quranRepo.searchLocalMasterQuran(keyword, limit = 60)
                        _searchResults.value = UiState.Success(local)
                    }
                }
                .onFailure {
                    // Instant offline search across full 6236-ayah master DB or cached surahs
                    val local = quranRepo.searchLocalMasterQuran(keyword, limit = 60)
                    _searchResults.value = UiState.Success(local)
                }
        }
    }

    suspend fun getSurahRangeReferenceText(
        surahNumber: Int,
        ayahStart: Int,
        ayahEnd: Int
    ): List<AyahDetail> {
        val profile = currentProfile()
        val res = quranRepo.getSurahWithEditions(
            surahNumber = surahNumber,
            translationEdition = profile.selectedTranslationId,
            tafsirEdition = profile.selectedTafsirId
        ).getOrNull()
        val safeStart = ayahStart.coerceAtLeast(1)
        val safeEnd = ayahEnd.coerceAtLeast(safeStart)
        return res?.data?.filter { it.numberInSurah in safeStart..safeEnd }.orEmpty()
    }

    fun evaluateTasmeeAndRecord(
        surahNumber: Int,
        surahNameAr: String,
        surahNameEn: String,
        ayahStart: Int,
        ayahEnd: Int,
        referenceText: String,
        recitedText: String,
        allowMinorNoise: Boolean = true,
        matchedAyahs: List<AyahDetail> = emptyList()
    ): com.example.data.TasmeeEvaluationResult {
        val eval = com.example.data.QuranTasmeeEngine.evaluate(
            surahNumber = surahNumber,
            ayahStart = ayahStart,
            ayahEnd = ayahEnd,
            referenceText = referenceText,
            recitedText = recitedText,
            allowMinorAsrSpellingNoise = allowMinorNoise
        )
        encyclopedia.saveTasmeeSession(
            com.example.data.TasmeeSessionEntity(
                id = "tasmee_${surahNumber}_${ayahStart}_${ayahEnd}_${System.currentTimeMillis()}",
                surahNumber = surahNumber,
                surahNameAr = surahNameAr,
                ayahStart = ayahStart,
                ayahEnd = ayahEnd,
                accuracyPercent = eval.accuracyPercent,
                mistakeCount = eval.substitutedCount + eval.missedCount,
                totalWords = eval.expectedWordsCount,
                weakWordsCsv = eval.weakWords.joinToString(" | ")
            )
        )
        if (eval.isValidInput && eval.needsReview) {
            viewModelScope.launch {
                val today = com.example.model.HifzReviewScheduler.currentEpochDay(timeZoneId = activeCity.value.timeZoneId)
                val current = prefsStore.hifzItemsFlow.first()
                val matchIdx = current.indexOfFirst {
                    it.surahNumber == surahNumber && it.ayahStart <= ayahStart && it.ayahEnd >= ayahEnd
                }
                val updated = if (matchIdx >= 0) {
                    current.mapIndexed { idx, item ->
                        if (idx == matchIdx) {
                            com.example.model.HifzReviewScheduler.applyReview(
                                item = item,
                                quality = com.example.model.ReviewQuality.HARD,
                                todayEpochDay = today
                            )
                        } else item
                    }
                } else {
                    val newItem = com.example.model.HifzReviewScheduler.applyReview(
                        item = com.example.model.HifzReviewItem(
                            id = "hifz_tasmee_${surahNumber}_${ayahStart}_${ayahEnd}_${System.currentTimeMillis() % 10000}",
                            surahNumber = surahNumber,
                            surahNameAr = surahNameAr,
                            surahNameEn = surahNameEn,
                            ayahStart = ayahStart,
                            ayahEnd = ayahEnd,
                            nextReviewEpochDay = today,
                            note = "تحتاج مراجعة التسميع (${eval.accuracyPercent}%)"
                        ),
                        quality = com.example.model.ReviewQuality.HARD,
                        todayEpochDay = today
                    )
                    listOf(newItem) + current
                }
                prefsStore.saveHifzItems(updated)
                val firstAyah = matchedAyahs.firstOrNull()
                if (firstAyah != null) {
                    val existingNote = ayahNotesFlow.value.firstOrNull {
                        it.surahNumber == firstAyah.surahNumber && it.numberInSurah == firstAyah.numberInSurah
                    }
                    quranRepo.saveAyahNote(
                        ayah = firstAyah,
                        noteText = existingNote?.noteText?.ifBlank { "مراجعة تسميع: ${eval.accuracyPercent}%" }
                            ?: "مراجعة تسميع: ${eval.accuracyPercent}%",
                        isFavorite = existingNote?.isFavorite ?: false,
                        needsReview = true
                    )
                }
            }
        }
        return eval
    }

    fun restoreBackupNonDestructive(
        rawJson: String,
        onResult: (Result<com.example.data.RestoreSummary>) -> Unit
    ) {
        val currentBookmarks = (bookmarksState.value as? UiState.Success)?.data.orEmpty()
        val profile = currentProfile()
        encyclopedia.restoreBackupJson(
            rawJson = rawJson,
            currentBookmarks = currentBookmarks,
            currentProfile = profile,
            onMergeAyahBookmark = { bm ->
                if (isGuest) {
                    guestRepo.addBookmark(
                        surahNumber = bm.surahNumber,
                        surahNameAr = bm.surahNameAr,
                        surahNameEn = bm.surahNameEn,
                        ayahNumber = bm.ayahNumber,
                        ayahText = bm.ayahText,
                        page = bm.page,
                        juz = bm.juz,
                        note = bm.note
                    )
                } else {
                    cloudRepo?.addBookmark(
                        userId = currentUserId,
                        surahNumber = bm.surahNumber,
                        surahNameAr = bm.surahNameAr,
                        surahNameEn = bm.surahNameEn,
                        ayahNumber = bm.ayahNumber,
                        ayahText = bm.ayahText,
                        page = bm.page,
                        juz = bm.juz,
                        note = bm.note
                    )
                }
            },
            onMergeProfileKhatmah = { targetDays, mergedJuz, mergedTasbih ->
                val safeDays = targetDays.coerceIn(1, 365).toLong()
                if (isGuest) {
                    guestRepo.updateProfile {
                        it.copy(
                            khatmahTargetDays = safeDays,
                            khatmahCompletedJuzCsv = mergedJuz.joinToString(","),
                            tasbihTotal = mergedTasbih
                        )
                    }
                } else {
                    cloudRepo?.updateUserFields(
                        currentUserId,
                        mapOf(
                            "khatmahTargetDays" to safeDays,
                            "khatmahCompletedJuz" to mergedJuz,
                            "tasbihTotal" to mergedTasbih
                        )
                    )
                }
            },
            onResult = onResult
        )
    }

    suspend fun runUnifiedSearch(
        query: String,
        scope: com.example.data.SearchHitKind
    ): List<com.example.data.UnifiedSearchHit> {
        val norm = com.example.model.ArabicTextNormalizer.normalize(query)
        if (norm.length < 2) return emptyList()
        val master = if (scope == com.example.data.SearchHitKind.ALL ||
            scope == com.example.data.SearchHitKind.QURAN ||
            scope == com.example.data.SearchHitKind.TAFSIR
        ) quranRepo.getAllMasterAyahsForSearch() else emptyList()

        val cached = if (master.isEmpty() &&
            (scope == com.example.data.SearchHitKind.ALL ||
                scope == com.example.data.SearchHitKind.QURAN ||
                scope == com.example.data.SearchHitKind.TAFSIR)
        ) quranRepo.getAllCachedAyahsLimited(1200) else emptyList()

        val tafsirMap = if (scope == com.example.data.SearchHitKind.ALL ||
            scope == com.example.data.SearchHitKind.TAFSIR
        ) quranRepo.getEditionTextsMap(currentProfile().selectedTafsirId) else emptyMap()

        return com.example.data.UnifiedSearchEngine.search(
            query = query,
            scope = scope,
            quranAyahs = master,
            cachedAyahs = cached,
            tafsirTextsByGlobal = tafsirMap
        )
    }

    override fun onCleared() {
        super.onCleared()
        tickerListenerRegs?.first?.remove()
        tickerListenerRegs?.second?.remove()
        tickerListenerRegs = null
        themePolicyListenerReg?.remove()
        themePolicyListenerReg = null
        globalThemeListenerReg?.remove()
        globalThemeListenerReg = null
        audioController.releasePlayer()
        weather.cleanup()
        appUpdates.cleanup()
    }
}
