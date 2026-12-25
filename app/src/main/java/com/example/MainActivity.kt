package com.example

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material.icons.filled.Mosque
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material.icons.outlined.MoreHoriz
import androidx.compose.material.icons.outlined.Mosque
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.text.font.FontWeight
import com.example.ui.components.NoorIslamicBackground
import com.example.ui.components.NoorSideDrawerContent
import kotlinx.coroutines.launch
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.AdminSuiteRepository
import com.example.data.AppPreferencesStore
import com.example.data.AudioPlayerController
import com.example.data.FirestoreRepository
import com.example.data.GUEST_USER_ID
import com.example.data.GuestUserDb
import com.example.data.GuestUserRepository
import com.example.data.HomeLayoutController
import com.example.data.LocalUse24Hour
import com.example.data.NoorNotificationChannels
import com.example.data.NoorNotificationOrchestrator
import com.example.data.NotificationCenterDb
import com.example.data.OfflineRadioDb
import com.example.data.PrayerAlarmScheduler
import com.example.data.PrayerRepository
import com.example.data.QuranCacheDb
import com.example.data.QuranRepository
import com.example.data.RadioAdminRepository
import com.example.data.ReminderScheduler
import com.example.data.VisitorAnalyticsController
import com.example.data.VisitorAnalyticsDb
import com.example.data.VisitorAnalyticsRepository
import com.example.data.VisitorInstallStore
import com.example.model.AzkarCategory
import com.example.model.VisitorEventType
import com.example.ui.AboutAppScreen
import com.example.ui.AdhanSettingsScreen
import com.example.ui.AdminDashboardScreen
import com.example.ui.ArabicStrings
import com.example.ui.AudioLibraryScreen
import com.example.ui.AudioPlayerBar
import com.example.ui.AuthScreen
import com.example.ui.AzkarScreen
import com.example.ui.BackupRestoreScreen
import com.example.ui.CustomizeInterfaceScreen
import com.example.ui.DeedsAndBadgesScreen
import com.example.ui.DownloadManagerScreen
import com.example.ui.HadithEncyclopediaScreen
import com.example.ui.HifzAndQuizScreen
import com.example.ui.HijriCalendarAndModesScreen
import com.example.ui.HomeScreen
import com.example.ui.ImsakiyahScreen
import com.example.ui.IslamicLibraryScreen
import com.example.ui.KhatmahHubScreen
import com.example.ui.LocalAppStrings
import com.example.ui.MainViewModel
import com.example.ui.MoreScreen
import com.example.ui.MushafReaderScreen
import com.example.ui.NoorSplashScreen
import com.example.ui.NotificationCenterScreen
import com.example.ui.NotificationSettingsScreen
import com.example.ui.OfflineRadioController
import com.example.ui.OfflineRadioScreen
import com.example.ui.PrayerDiagnosticsScreen
import com.example.ui.PrayerQiblaScreen
import com.example.ui.QuranAssistantScreen
import com.example.ui.QuranListScreen
import com.example.ui.ApkInstallConfirmDialog
import com.example.ui.MandatoryUpdateBlockingDialog
import com.example.ui.OptionalUpdatePromptDialog
import com.example.ui.TafsirHubScreen
import com.example.ui.UiState
import com.example.ui.UnifiedSearchScreen
import com.example.ui.UpdatesAndShareScreen
import com.example.ui.UserReportsScreen
import com.example.ui.WeatherScreen
import com.example.ui.ZakatCalculatorScreen
import com.example.ui.stringsForLanguage
import com.example.ui.theme.NoorAlQuranTheme
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.flow.MutableStateFlow

private data class DeepLinkRequest(
    val targetSection: String,
    val targetArg: String = "",
    val inboxId: String = "",
    val token: Long = System.nanoTime()
)

class MainActivity : ComponentActivity() {
    private val deepLinkFlow = MutableStateFlow<DeepLinkRequest?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        ReminderScheduler.ensureChannels(this)
        PrayerAlarmScheduler.ensureChannels(this)
        NoorNotificationChannels.ensureAll(this, isArabic = true)
        handleDeepLinkIntent(intent)
        setContent {
            val deepLinkRequest by deepLinkFlow.collectAsStateWithLifecycle()
            NoorAppRoot(
                deepLinkRequest = deepLinkRequest,
                onDeepLinkConsumed = { deepLinkFlow.value = null }
            )
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleDeepLinkIntent(intent)
    }

    private fun handleDeepLinkIntent(intent: Intent?) {
        val section = intent?.getStringExtra(NoorNotificationOrchestrator.EXTRA_DEEP_LINK_SECTION)
            ?.trim()
            .orEmpty()
        if (section.isBlank()) return
        val arg = intent?.getStringExtra(NoorNotificationOrchestrator.EXTRA_DEEP_LINK_ARG).orEmpty()
        val inboxId = intent?.getStringExtra(NoorNotificationOrchestrator.EXTRA_INBOX_ID).orEmpty()
        deepLinkFlow.value = DeepLinkRequest(
            targetSection = section,
            targetArg = arg,
            inboxId = inboxId
        )
    }
}

@Composable
private fun NoorAppRoot(
    deepLinkRequest: DeepLinkRequest? = null,
    onDeepLinkConsumed: () -> Unit = {}
) {
    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }
    var showOptionalAuth by remember { mutableStateOf(false) }
    var authInitialMode by remember { mutableStateOf(com.example.ui.AuthFormMode.SIGN_IN) }
    var showSplash by rememberSaveable { mutableStateOf(true) }
    val rootContext = LocalContext.current
    LaunchedEffect(rootContext) {
        com.example.model.IslamicThemePolicyStore.init(rootContext)
        com.example.model.GlobalPublishedThemeStore.init(rootContext)
    }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
            if (auth.currentUser != null) {
                showOptionalAuth = false
            }
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    val user = currentUser
    val sessionKey = user?.uid ?: GUEST_USER_ID

    key(sessionKey) {
        val audioScope = rememberCoroutineScope()
        val vm: MainViewModel = viewModel(
            key = sessionKey,
            factory = viewModelFactory {
                initializer {
                    val app = checkNotNull(this[APPLICATION_KEY])
                    val guestDao = GuestUserDb.getInstance(app).guestUserDao()
                    val guestRepo = GuestUserRepository(guestDao)
                    val dao = QuranCacheDb.getInstance(app).quranCacheDao()
                    val notificationDao = NotificationCenterDb.getInstance(app).notificationDao()
                    val sharedDb = FirebaseFirestore.getInstance(app.getString(R.string.firestore_database_id))
                    val cloudRepo = if (user != null) {
                        FirestoreRepository(sharedDb)
                    } else null
                    MainViewModel(
                        currentUserId = user?.uid ?: GUEST_USER_ID,
                        userDisplayName = user?.displayName.orEmpty(),
                        userEmail = user?.email.orEmpty(),
                        firestoreRepo = cloudRepo,
                        quranRepo = QuranRepository(dao = dao),
                        prayerRepo = PrayerRepository(),
                        audioController = AudioPlayerController(app, audioScope),
                        prefsStore = AppPreferencesStore(app),
                        guestRepo = guestRepo,
                        notificationDao = notificationDao,
                        publicThemeDb = sharedDb
                    ).also { it.initWorldCities(app) }
                }
            }
        )
        val appContext = LocalContext.current.applicationContext
        val radioController = remember(sessionKey, vm) {
            val radioDao = OfflineRadioDb.getInstance(appContext).radioDao()
            val adminRepo = if (user != null) {
                val db = FirebaseFirestore.getInstance(appContext.getString(R.string.firestore_database_id))
                val asRepo = AdminSuiteRepository(db)
                RadioAdminRepository(db, adminSuite = asRepo)
            } else null
            OfflineRadioController(
                context = appContext,
                radioDao = radioDao,
                audioController = vm.audioController,
                scope = audioScope,
                currentUserId = user?.uid ?: GUEST_USER_ID,
                isGuest = (user == null),
                adminRepo = adminRepo,
                onToast = { vm.showToast(it) }
            )
        }
        DisposableEffect(radioController) {
            onDispose { radioController.cleanup() }
        }
        val analyticsController = remember(sessionKey) {
            val analyticsDao = VisitorAnalyticsDb.getInstance(appContext).visitorAnalyticsDao()
            val installStore = VisitorInstallStore(appContext)
            val analyticsRepo = if (user != null) {
                val db = FirebaseFirestore.getInstance(appContext.getString(R.string.firestore_database_id))
                VisitorAnalyticsRepository(db)
            } else null
            VisitorAnalyticsController(
                context = appContext,
                dao = analyticsDao,
                installStore = installStore,
                repository = analyticsRepo,
                scope = audioScope,
                currentUserId = user?.uid ?: GUEST_USER_ID,
                isGuest = (user == null)
            )
        }
        DisposableEffect(analyticsController) {
            onDispose { analyticsController.cleanup() }
        }
        val homeLayoutController = remember(sessionKey) {
            val db = if (user != null) {
                FirebaseFirestore.getInstance(appContext.getString(R.string.firestore_database_id))
            } else null
            HomeLayoutController(
                prefsStore = AppPreferencesStore(appContext),
                scope = audioScope,
                currentUserId = user?.uid ?: GUEST_USER_ID,
                isGuest = (user == null),
                db = db,
                onToast = { vm.showToast(it) }
            )
        }
        DisposableEffect(homeLayoutController) {
            onDispose { homeLayoutController.cleanup() }
        }
        Box(modifier = Modifier.fillMaxSize()) {
            NoorAppShell(
                viewModel = vm,
                radioController = radioController,
                analyticsController = analyticsController,
                homeLayoutController = homeLayoutController,
                deepLinkRequest = deepLinkRequest,
                onDeepLinkConsumed = onDeepLinkConsumed,
                showSplash = showSplash,
                showOptionalAuth = showOptionalAuth && user == null,
                authInitialMode = authInitialMode,
                onOpenSignIn = {
                    authInitialMode = com.example.ui.AuthFormMode.SIGN_IN
                    showOptionalAuth = true
                },
                onOpenSignInWithMode = { mode ->
                    authInitialMode = mode
                    showOptionalAuth = true
                },
                onCloseSignIn = { showOptionalAuth = false },
                onAuthSuccess = {
                    showOptionalAuth = false
                    vm.setOnboardingCompleted(true)
                    currentUser = Firebase.auth.currentUser
                },
                onSignedOut = {
                    showOptionalAuth = false
                    currentUser = null
                }
            )
            val splashSeason by vm.activeSeasonTheme.collectAsStateWithLifecycle()
            AnimatedVisibility(
                visible = showSplash,
                exit = fadeOut(
                    animationSpec = tween(durationMillis = 550, easing = FastOutSlowInEasing)
                )
            ) {
                NoorAlQuranTheme(
                    themeMode = splashSeason.effectiveThemeMode,
                    activeSeason = splashSeason.season,
                    wrapInBackgroundSurface = true
                ) {
                    NoorSplashScreen(
                        isArabic = (vm.currentProfile().language == "ar"),
                        activeSeason = splashSeason.season,
                        onFinished = { showSplash = false }
                    )
                }
            }
        }
    }
}

@Composable
private fun NoorAppShell(
    viewModel: MainViewModel,
    radioController: OfflineRadioController,
    analyticsController: VisitorAnalyticsController,
    homeLayoutController: HomeLayoutController,
    deepLinkRequest: DeepLinkRequest?,
    onDeepLinkConsumed: () -> Unit,
    showSplash: Boolean,
    showOptionalAuth: Boolean,
    authInitialMode: com.example.ui.AuthFormMode = com.example.ui.AuthFormMode.SIGN_IN,
    onOpenSignIn: () -> Unit,
    onOpenSignInWithMode: (com.example.ui.AuthFormMode) -> Unit = { onOpenSignIn() },
    onCloseSignIn: () -> Unit,
    onAuthSuccess: () -> Unit,
    onSignedOut: () -> Unit
) {
    val profileUi by viewModel.profileState.collectAsStateWithLifecycle()
    val profile = (profileUi as? UiState.Success)?.data
    val activeLang = profile?.language ?: "ar"
    val isArabic = activeLang == "ar"
    val strings = stringsForLanguage(activeLang)
    val layoutDirection = if (activeLang in setOf("ar", "ur")) LayoutDirection.Rtl else LayoutDirection.Ltr
    val activeSeasonResolved by viewModel.activeSeasonTheme.collectAsStateWithLifecycle()
    val layoutConfig by homeLayoutController.activeConfig.collectAsStateWithLifecycle()
    val pendingGuestImport by homeLayoutController.pendingGuestImport.collectAsStateWithLifecycle()
    val themePolicy by viewModel.themePolicyFlow.collectAsStateWithLifecycle()
    val publishedGlobalTheme by viewModel.globalPublishedThemeFlow.collectAsStateWithLifecycle()
    val themeSyncInfo by viewModel.themeSyncInfoFlow.collectAsStateWithLifecycle()
    val activeMushafSeason by viewModel.activeMushafTheme.collectAsStateWithLifecycle()
    val effectivePolicy = remember(themePolicy, publishedGlobalTheme) {
        if (publishedGlobalTheme != null) {
            themePolicy.copy(
                allowUserThemeSelection = publishedGlobalTheme!!.allowUserThemeSelection,
                autoSeasonalEnabled = publishedGlobalTheme!!.autoSeasonalEnabled,
                separateMushafThemeEnabled = publishedGlobalTheme!!.separateMushafThemeEnabled,
                mushafThemeKey = publishedGlobalTheme!!.mushafThemeKey,
                globalHijriOffsetDays = publishedGlobalTheme!!.globalHijriOffsetDays
            )
        } else themePolicy
    }
    val activeSeason = remember(activeSeasonResolved, effectivePolicy, layoutConfig) {
        com.example.ui.theme.IslamicThemeManager.resolveDisplaySeason(
            resolved = activeSeasonResolved,
            policy = effectivePolicy,
            layoutConfig = layoutConfig
        )
    }
    val themeMode = remember(activeSeasonResolved, effectivePolicy, layoutConfig, profile?.themeMode) {
        com.example.ui.theme.IslamicThemeManager.resolveDisplayThemeMode(
            resolved = activeSeasonResolved,
            policy = effectivePolicy,
            layoutConfig = layoutConfig,
            profileThemeMode = profile?.themeMode ?: "system"
        )
    }
    val userAppearanceMode by viewModel.userAppearanceModeFlow.collectAsStateWithLifecycle()
    val userManualSeasonKey by viewModel.userManualSeasonKeyFlow.collectAsStateWithLifecycle()
    val userThemePolarity by viewModel.userThemePolarityFlow.collectAsStateWithLifecycle()
    val cloudThemeSyncEnabled by viewModel.cloudThemeSyncEnabledFlow.collectAsStateWithLifecycle()
    val uiFontScale by viewModel.uiFontScaleFlow.collectAsStateWithLifecycle()
    val effectiveUiFontScale = (uiFontScale * layoutConfig.fontScale).coerceIn(0.85f, 1.45f)
    val unreadNotifCount by viewModel.unreadNotificationCount.collectAsStateWithLifecycle()
    val themeController = remember(
        activeSeasonResolved,
        activeMushafSeason,
        effectivePolicy,
        publishedGlobalTheme,
        themeSyncInfo,
        themeMode,
        userAppearanceMode,
        userManualSeasonKey,
        userThemePolarity,
        cloudThemeSyncEnabled,
        viewModel
    ) {
        com.example.ui.theme.ThemeController(
            state = com.example.ui.theme.NoorThemeState(
                activeSeason = activeSeason,
                mushafSeason = activeMushafSeason,
                policy = effectivePolicy,
                publishedTheme = publishedGlobalTheme,
                syncInfo = themeSyncInfo,
                effectiveThemeMode = themeMode,
                userAppearanceMode = userAppearanceMode,
                userManualSeasonKey = userManualSeasonKey,
                userThemePolarity = userThemePolarity,
                activationReason = activeSeasonResolved.reason,
                cloudSyncEnabled = cloudThemeSyncEnabled
            ),
            selectAppearanceMode = { mode, key -> viewModel.updateUserAppearanceMode(mode, key) },
            selectPolarity = { pol -> viewModel.updateUserThemePolarity(pol) },
            pinTheme = { key -> viewModel.updateUserAppearanceMode(com.example.model.UserAppearanceMode.MANUAL_THEME, key) },
            resetToAutoSeasonal = { viewModel.updateUserAppearanceMode(com.example.model.UserAppearanceMode.AUTO_SEASONAL) },
            setCloudSyncEnabled = { enabled -> viewModel.setCloudThemeSyncEnabled(enabled) }
        )
    }

    val readerState by viewModel.readerState.collectAsStateWithLifecycle()
    val toastMsg by viewModel.toastMessage.collectAsStateWithLifecycle()
    val use24Hour by viewModel.use24HourFlow.collectAsStateWithLifecycle()
    val announcementsUi by viewModel.announcementsState.collectAsStateWithLifecycle()
    val updateState by viewModel.appUpdates.uiState.collectAsStateWithLifecycle()
    val onboardingCompleted by viewModel.onboardingCompletedFlow.collectAsStateWithLifecycle()
    val featureFlagsMap by viewModel.featureFlagsMap.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    var lockedFeatureDialog by remember { mutableStateOf<com.example.model.FeatureEvaluationResult?>(null) }

    fun guardFeature(feature: com.example.model.AppFeatureKey, action: () -> Unit) {
        val eval = com.example.model.FeatureFlagEvaluator.evaluate(
            feature = feature,
            flags = featureFlagsMap,
            isGuest = viewModel.isGuest,
            isAdmin = !viewModel.isGuest && (viewModel.isBootstrapAdmin || viewModel.currentProfile().hasAdminAccess)
        )
        if (eval.isAllowed) {
            action()
        } else {
            lockedFeatureDialog = eval
        }
    }

    var selectedTab by remember { mutableIntStateOf(0) }
    var showAdminScreen by remember { mutableStateOf(false) }
    var showAudioLibrary by remember { mutableStateOf(false) }
    var showOfflineRadio by remember { mutableStateOf(false) }
    var showDownloadManager by remember { mutableStateOf(false) }
    var showImsakiyah by remember { mutableStateOf(false) }
    var showAdhanSettings by remember { mutableStateOf(false) }
    var showDiagnostics by remember { mutableStateOf(false) }
    var showHifzScreen by remember { mutableStateOf(false) }
    var showTafsirHub by remember { mutableStateOf(false) }
    var showCalendarModes by remember { mutableStateOf(false) }
    var showDeedsBadges by remember { mutableStateOf(false) }
    var showAssistant by remember { mutableStateOf(false) }
    var showAboutApp by remember { mutableStateOf(false) }
    var showNotificationCenter by remember { mutableStateOf(false) }
    var showNotificationSettings by remember { mutableStateOf(false) }
    var showHadithScreen by remember { mutableStateOf(false) }
    var requestedHadithId by remember { mutableStateOf<String?>(null) }
    var showIslamicLibrary by remember { mutableStateOf(false) }
    var requestedLibraryTab by remember { mutableIntStateOf(0) }
    var showKhatmahHub by remember { mutableStateOf(false) }
    var showUnifiedSearch by remember { mutableStateOf(false) }
    var showZakatScreen by remember { mutableStateOf(false) }
    var showBackupRestore by remember { mutableStateOf(false) }
    var showReportsScreen by remember { mutableStateOf(false) }
    var showWeatherScreen by remember { mutableStateOf(false) }
    var showUpdatesAndShare by remember { mutableStateOf(false) }
    var showCustomizeInterface by remember { mutableStateOf(false) }
    var requestedReportTargetRef by remember { mutableStateOf("") }
    var requestedAzkarCategory by remember { mutableStateOf<AzkarCategory?>(null) }
    var initialAudioTab by remember { mutableIntStateOf(0) }
    var openKhatmahOnMore by remember { mutableStateOf(false) }

    val context = LocalContext.current

    fun resetSubScreens() {
        viewModel.closeReader()
        showAdminScreen = false
        showAudioLibrary = false
        showOfflineRadio = false
        showDownloadManager = false
        showImsakiyah = false
        showAdhanSettings = false
        showDiagnostics = false
        showHifzScreen = false
        showTafsirHub = false
        showCalendarModes = false
        showDeedsBadges = false
        showAssistant = false
        showAboutApp = false
        showNotificationCenter = false
        showNotificationSettings = false
        showHadithScreen = false
        showIslamicLibrary = false
        showKhatmahHub = false
        showUnifiedSearch = false
        showZakatScreen = false
        showBackupRestore = false
        showReportsScreen = false
        showWeatherScreen = false
        showUpdatesAndShare = false
        showCustomizeInterface = false
    }

    fun navigateToNotificationTarget(targetSection: String, targetArg: String = "") {
        resetSubScreens()
        val cleanSection = targetSection.trim().lowercase()
        when (cleanSection) {
            "mushaf_resume" -> {
                val surahArg = targetArg.toIntOrNull()?.takeIf { it in 1..114 }
                val prof = viewModel.currentProfile()
                val targetSurah = surahArg ?: prof.lastSurah.toInt().coerceIn(1, 114)
                val targetAyah = if (surahArg != null) 1 else prof.lastAyah.toInt().coerceAtLeast(1)
                viewModel.openSurah(targetSurah, scrollToAyah = targetAyah)
            }
            "mushaf_kahf" -> {
                viewModel.openSurah(18, scrollToAyah = 1)
            }
            "quran" -> {
                selectedTab = 1
            }
            "prayer" -> {
                selectedTab = 2
            }
            "azkar" -> {
                requestedAzkarCategory = null
                selectedTab = 3
            }
            "azkar_morning" -> {
                requestedAzkarCategory = AzkarCategory.MORNING
                selectedTab = 3
            }
            "azkar_evening" -> {
                requestedAzkarCategory = AzkarCategory.EVENING
                selectedTab = 3
            }
            "azkar_sleep" -> {
                requestedAzkarCategory = AzkarCategory.SLEEP
                selectedTab = 3
            }
            "azkar_wakeup" -> {
                requestedAzkarCategory = AzkarCategory.WAKEUP
                selectedTab = 3
            }
            "azkar_after_prayer" -> {
                requestedAzkarCategory = AzkarCategory.AFTER_PRAYER
                selectedTab = 3
            }
            "hifz" -> {
                showHifzScreen = true
            }
            "audio" -> {
                initialAudioTab = 0
                showAudioLibrary = true
            }
            "radio" -> {
                showOfflineRadio = true
            }
            "calendar" -> {
                showCalendarModes = true
            }
            "imsakiyah" -> {
                showImsakiyah = true
            }
            "tafsir" -> {
                showTafsirHub = true
            }
            "notifications" -> {
                showNotificationCenter = true
            }
            "hadith" -> {
                requestedHadithId = targetArg.ifBlank { null }
                showHadithScreen = true
            }
            "library" -> {
                requestedLibraryTab = targetArg.toIntOrNull()?.coerceIn(0, 3) ?: 0
                showIslamicLibrary = true
            }
            "khatmah" -> {
                showKhatmahHub = true
            }
            "search" -> {
                showUnifiedSearch = true
            }
            "zakat" -> {
                showZakatScreen = true
            }
            "backup" -> {
                showBackupRestore = true
            }
            "reports" -> {
                requestedReportTargetRef = targetArg
                showReportsScreen = true
            }
            "weather" -> {
                if (targetArg.isNotBlank()) {
                    val matched = viewModel.worldCities.value.firstOrNull { it.id == targetArg }
                    if (matched != null) {
                        viewModel.weather.selectWeatherCity(matched)
                    }
                }
                showWeatherScreen = true
            }
            "updates" -> {
                showUpdatesAndShare = true
            }
            else -> {
                selectedTab = 0
            }
        }
    }

    LaunchedEffect(deepLinkRequest?.token) {
        val req = deepLinkRequest ?: return@LaunchedEffect
        if (req.inboxId.isNotBlank()) {
            viewModel.markNotificationRead(req.inboxId)
        }
        navigateToNotificationTarget(req.targetSection, req.targetArg)
        onDeepLinkConsumed()
    }

    val loadedAnnouncements = (announcementsUi as? UiState.Success)?.data
    LaunchedEffect(loadedAnnouncements) {
        if (loadedAnnouncements != null) {
            viewModel.syncPublishedAnnouncementsToInbox(context, loadedAnnouncements)
        }
    }
    val lifecycleOwner = LocalLifecycleOwner.current

    DisposableEffect(lifecycleOwner, context, viewModel, analyticsController) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_START -> analyticsController.onAppForeground()
                Lifecycle.Event.ON_RESUME -> viewModel.refreshLocalTimeAndPrayers(context = context, forceRecalc = true)
                Lifecycle.Event.ON_STOP -> analyticsController.onAppBackground()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)

        val receiver = object : BroadcastReceiver() {
            override fun onReceive(ctx: Context?, intent: Intent?) {
                val action = intent?.action ?: return
                val forceRecalc = action != Intent.ACTION_TIME_TICK
                viewModel.refreshLocalTimeAndPrayers(context = ctx ?: context, forceRecalc = forceRecalc)
            }
        }
        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_TIME_CHANGED)
            addAction(Intent.ACTION_TIMEZONE_CHANGED)
            addAction(Intent.ACTION_DATE_CHANGED)
            addAction(Intent.ACTION_TIME_TICK)
        }
        ContextCompat.registerReceiver(context, receiver, filter, ContextCompat.RECEIVER_NOT_EXPORTED)

        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            runCatching { context.unregisterReceiver(receiver) }
        }
    }

    // Track active section visits (non-PII)
    val activeAnalyticsSection = when {
        readerState.isOpen -> "mushaf_reader"
        showAudioLibrary -> "audio_library"
        showOfflineRadio -> "radio"
        showDownloadManager -> "download_manager"
        showImsakiyah -> "imsakiyah"
        showDiagnostics -> "diagnostics"
        showAdhanSettings -> "adhan_settings"
        showHifzScreen -> "hifz"
        showTafsirHub -> "tafsir"
        showCalendarModes -> "calendar"
        showDeedsBadges -> "deeds"
        showAssistant -> "assistant"
        showNotificationCenter -> "notification_center"
        showNotificationSettings -> "notification_settings"
        showHadithScreen -> "hadith"
        showIslamicLibrary -> "library"
        showKhatmahHub -> "khatmah"
        showUnifiedSearch -> "search"
        showZakatScreen -> "zakat"
        showBackupRestore -> "backup"
        showReportsScreen -> "reports"
        showWeatherScreen -> "weather"
        showUpdatesAndShare -> "updates_and_share"
        showAdminScreen -> "" // do not pollute visitor section analytics with admin browsing
        selectedTab == 0 -> "home"
        selectedTab == 1 -> "quran"
        selectedTab == 2 -> "prayer"
        selectedTab == 3 -> "azkar"
        else -> "more"
    }
    LaunchedEffect(activeAnalyticsSection) {
        if (activeAnalyticsSection.isNotBlank()) {
            analyticsController.onSectionVisited(activeAnalyticsSection)
        }
    }
    LaunchedEffect(readerState.isOpen, readerState.surahNumber) {
        if (readerState.isOpen && readerState.surahNumber in 1..114) {
            analyticsController.recordEvent(
                type = VisitorEventType.QURAN_READ,
                sectionKey = "mushaf_reader",
                surahNumber = readerState.surahNumber
            )
        }
    }
    // Observe audio playback & completed downloads for real usage stats (deduped by key changes)
    val audioState by viewModel.audioController.state.collectAsStateWithLifecycle()
    val prevPlaybackKey = remember { mutableStateOf("") }
    LaunchedEffect(audioState.isPlaying, audioState.isLiveRadio, audioState.isOfflineRadioPlaylist, audioState.surahNumber, audioState.reciterEdition, audioState.radioStationId) {
        if (!audioState.isPlaying) return@LaunchedEffect
        val key = if (audioState.isLiveRadio || audioState.isOfflineRadioPlaylist) {
            "radio:${audioState.radioStationId.orEmpty()}:${audioState.radioEpisodeId.orEmpty()}"
        } else {
            "rec:${audioState.reciterEdition}:${audioState.surahNumber}"
        }
        if (key != prevPlaybackKey.value) {
            prevPlaybackKey.value = key
            if (audioState.isLiveRadio || audioState.isOfflineRadioPlaylist) {
                analyticsController.recordEvent(
                    type = VisitorEventType.RADIO_PLAY,
                    sectionKey = "radio",
                    reciterName = audioState.subtitle.ifBlank { audioState.radioStationName }
                )
            } else {
                analyticsController.recordEvent(
                    type = VisitorEventType.RECITATION_PLAY,
                    sectionKey = "audio_library",
                    reciterName = audioState.subtitle.ifBlank { audioState.reciterEdition },
                    surahNumber = audioState.surahNumber
                )
            }
        }
    }
    val prevDownloadCount = remember { mutableIntStateOf(audioState.downloadedSurahs.size) }
    LaunchedEffect(audioState.downloadedSurahs.size) {
        if (audioState.downloadedSurahs.size > prevDownloadCount.intValue) {
            analyticsController.recordEvent(
                type = VisitorEventType.FILE_DOWNLOAD,
                sectionKey = "audio_library",
                surahNumber = audioState.surahNumber
            )
        }
        prevDownloadCount.intValue = audioState.downloadedSurahs.size
    }

    LaunchedEffect(toastMsg) {
        toastMsg?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.clearToast()
        }
    }

    LaunchedEffect(context, viewModel) {
        viewModel.refreshDeviceTimeFormat(context)
    }

    NoorAlQuranTheme(
        themeMode = themeMode,
        activeSeason = activeSeason,
        userFontScaleOverride = effectiveUiFontScale,
        wrapInBackgroundSurface = true
    ) {
        CompositionLocalProvider(
            LocalAppStrings provides strings,
            LocalLayoutDirection provides layoutDirection,
            LocalUse24Hour provides use24Hour,
            com.example.ui.theme.LocalThemeController provides themeController
        ) {
            when {
                showOptionalAuth -> {
                    AuthScreen(
                        onAuthSuccess = onAuthSuccess,
                        onBack = onCloseSignIn,
                        autoAttemptSignIn = false,
                        initialMode = authInitialMode
                    )
                }
                !showSplash && !onboardingCompleted && viewModel.isGuest -> {
                    com.example.ui.OnboardingWelcomeScreen(
                        currentLanguage = activeLang,
                        onLanguageSelected = { lang -> viewModel.updateLanguage(lang) },
                        onEnterAsGuest = { viewModel.setOnboardingCompleted(true) },
                        onOpenSignIn = { mode ->
                            viewModel.setOnboardingCompleted(true)
                            onOpenSignInWithMode(mode)
                        },
                        onLocationPermissionResult = { granted ->
                            if (granted) {
                                viewModel.refreshLocalTimeAndPrayers(context = context, forceRecalc = true)
                            }
                        }
                    )
                }
                readerState.isOpen -> {
                    Box(Modifier.fillMaxSize()) {
                        if (effectivePolicy.separateMushafThemeEnabled) {
                            val mushafMode = when (activeMushafSeason.preferredDarkMode) {
                                "dark" -> "dark"
                                "light" -> "light"
                                else -> themeMode
                            }
                            NoorAlQuranTheme(
                                themeMode = mushafMode,
                                activeSeason = activeMushafSeason,
                                userFontScaleOverride = effectiveUiFontScale,
                                wrapInBackgroundSurface = true
                            ) {
                                MushafReaderScreen(viewModel)
                            }
                        } else {
                            MushafReaderScreen(viewModel)
                        }
                        AudioPlayerBar(
                            viewModel = viewModel,
                            modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 16.dp),
                            onOpenAudioLibrary = {
                                viewModel.closeReader()
                                initialAudioTab = 0
                                showAudioLibrary = true
                            }
                        )
                    }
                }
                showAudioLibrary -> {
                    Box(Modifier.fillMaxSize()) {
                        AudioLibraryScreen(
                            viewModel = viewModel,
                            onBack = { showAudioLibrary = false },
                            onOpenDownloadManager = {
                                showAudioLibrary = false
                                showDownloadManager = true
                            },
                            initialTab = initialAudioTab,
                            snackbarHostState = snackbarHostState
                        )
                        AudioPlayerBar(
                            viewModel = viewModel,
                            modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 16.dp),
                            onOpenAudioLibrary = {}
                        )
                    }
                }
                showOfflineRadio -> {
                    val surahsState by viewModel.surahsState.collectAsStateWithLifecycle()
                    val loadedSurahs = (surahsState as? com.example.ui.UiState.Success)?.data.orEmpty()
                    Box(Modifier.fillMaxSize()) {
                        OfflineRadioScreen(
                            controller = radioController,
                            audioController = viewModel.audioController,
                            onBack = { showOfflineRadio = false },
                            onOpenDownloadManager = {
                                showOfflineRadio = false
                                showDownloadManager = true
                            },
                            snackbarHostState = snackbarHostState,
                            reciters = viewModel.allReciters(),
                            surahs = loadedSurahs
                        )
                        AudioPlayerBar(
                            viewModel = viewModel,
                            modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 16.dp),
                            onOpenAudioLibrary = {
                                showOfflineRadio = false
                                initialAudioTab = 0
                                showAudioLibrary = true
                            }
                        )
                    }
                }
                showDownloadManager -> {
                    Box(Modifier.fillMaxSize()) {
                        DownloadManagerScreen(
                            viewModel = viewModel,
                            radioController = radioController,
                            onBack = { showDownloadManager = false },
                            onOpenAudioLibrary = {
                                showDownloadManager = false
                                initialAudioTab = 0
                                showAudioLibrary = true
                            },
                            onOpenOfflineRadio = {
                                showDownloadManager = false
                                showOfflineRadio = true
                            },
                            snackbarHostState = snackbarHostState
                        )
                        AudioPlayerBar(
                            viewModel = viewModel,
                            modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 16.dp),
                            onOpenAudioLibrary = {
                                showDownloadManager = false
                                initialAudioTab = 0
                                showAudioLibrary = true
                            }
                        )
                    }
                }
                showImsakiyah -> {
                    ImsakiyahScreen(
                        viewModel = viewModel,
                        onBack = { showImsakiyah = false },
                        snackbarHostState = snackbarHostState
                    )
                }
                showDiagnostics -> {
                    PrayerDiagnosticsScreen(
                        viewModel = viewModel,
                        onBack = { showDiagnostics = false },
                        snackbarHostState = snackbarHostState
                    )
                }
                showAdhanSettings -> {
                    AdhanSettingsScreen(
                        viewModel = viewModel,
                        onBack = { showAdhanSettings = false },
                        onOpenDiagnostics = { showDiagnostics = true },
                        onOpenNotificationSettings = {
                            showAdhanSettings = false
                            showNotificationSettings = true
                        },
                        snackbarHostState = snackbarHostState
                    )
                }
                showNotificationCenter -> {
                    NotificationCenterScreen(
                        viewModel = viewModel,
                        onBack = { showNotificationCenter = false },
                        onOpenSettings = {
                            showNotificationCenter = false
                            showNotificationSettings = true
                        },
                        onNavigateTarget = { sec, arg ->
                            showNotificationCenter = false
                            navigateToNotificationTarget(sec, arg)
                        },
                        snackbarHostState = snackbarHostState
                    )
                }
                showNotificationSettings -> {
                    NotificationSettingsScreen(
                        viewModel = viewModel,
                        onBack = { showNotificationSettings = false },
                        onOpenAdhanSettings = {
                            showNotificationSettings = false
                            showAdhanSettings = true
                        },
                        onOpenImsakiyah = {
                            showNotificationSettings = false
                            showImsakiyah = true
                        },
                        onOpenCenter = {
                            showNotificationSettings = false
                            showNotificationCenter = true
                        },
                        snackbarHostState = snackbarHostState
                    )
                }
                showAdminScreen && !viewModel.isGuest && profile?.hasAdminAccess == true -> {
                    AdminDashboardScreen(
                        viewModel = viewModel,
                        radioController = radioController,
                        analyticsController = analyticsController,
                        homeLayoutController = homeLayoutController,
                        onBack = { showAdminScreen = false }
                    )
                }
                showHifzScreen -> {
                    HifzAndQuizScreen(
                        viewModel = viewModel,
                        onBack = { showHifzScreen = false },
                        onLaunchQuizForSurah = { surahNum ->
                            showHifzScreen = false
                            selectedTab = 4
                            viewModel.startQuiz(surahNum)
                        }
                    )
                }
                showTafsirHub -> {
                    TafsirHubScreen(
                        viewModel = viewModel,
                        onBack = { showTafsirHub = false }
                    )
                }
                showCalendarModes -> {
                    HijriCalendarAndModesScreen(
                        viewModel = viewModel,
                        onBack = { showCalendarModes = false },
                        onOpenImsakiyah = {
                            showCalendarModes = false
                            showImsakiyah = true
                        },
                        onOpenAzkar = {
                            showCalendarModes = false
                            selectedTab = 3
                        }
                    )
                }
                showDeedsBadges -> {
                    DeedsAndBadgesScreen(
                        viewModel = viewModel,
                        onBack = { showDeedsBadges = false }
                    )
                }
                showAssistant -> {
                    QuranAssistantScreen(
                        viewModel = viewModel,
                        onBack = { showAssistant = false }
                    )
                }
                showAboutApp -> {
                    AboutAppScreen(
                        isArabic = isArabic,
                        onBack = { showAboutApp = false },
                        onShowToast = { viewModel.showToast(it) }
                    )
                }
                showHadithScreen -> {
                    HadithEncyclopediaScreen(
                        viewModel = viewModel,
                        initialHadithId = requestedHadithId,
                        onBack = {
                            showHadithScreen = false
                            requestedHadithId = null
                        }
                    )
                }
                showIslamicLibrary -> {
                    IslamicLibraryScreen(
                        viewModel = viewModel,
                        initialTab = requestedLibraryTab,
                        onBack = { showIslamicLibrary = false }
                    )
                }
                showKhatmahHub -> {
                    KhatmahHubScreen(
                        viewModel = viewModel,
                        onOpenJuzInMushaf = { juz ->
                            showKhatmahHub = false
                            viewModel.openJuz(juz)
                        },
                        onRequestSignIn = {
                            showKhatmahHub = false
                            onOpenSignIn()
                        },
                        onBack = { showKhatmahHub = false }
                    )
                }
                showUnifiedSearch -> {
                    UnifiedSearchScreen(
                        viewModel = viewModel,
                        onOpenQuranAyah = { surah, ayah ->
                            showUnifiedSearch = false
                            viewModel.openSurah(surah, scrollToAyah = ayah)
                        },
                        onOpenHadith = { hid ->
                            showUnifiedSearch = false
                            requestedHadithId = hid
                            showHadithScreen = true
                        },
                        onOpenLibraryTab = { tabIdx ->
                            showUnifiedSearch = false
                            requestedLibraryTab = tabIdx
                            showIslamicLibrary = true
                        },
                        onOpenAzkar = {
                            showUnifiedSearch = false
                            selectedTab = 3
                        },
                        onBack = { showUnifiedSearch = false }
                    )
                }
                showZakatScreen -> {
                    ZakatCalculatorScreen(
                        viewModel = viewModel,
                        onBack = { showZakatScreen = false }
                    )
                }
                showBackupRestore -> {
                    BackupRestoreScreen(
                        viewModel = viewModel,
                        onRequestSignIn = {
                            showBackupRestore = false
                            onOpenSignIn()
                        },
                        onBack = { showBackupRestore = false }
                    )
                }
                showReportsScreen -> {
                    UserReportsScreen(
                        viewModel = viewModel,
                        initialTargetRef = requestedReportTargetRef,
                        onRequestSignIn = {
                            showReportsScreen = false
                            onOpenSignIn()
                        },
                        onBack = {
                            showReportsScreen = false
                            requestedReportTargetRef = ""
                        }
                    )
                }
                showWeatherScreen -> {
                    WeatherScreen(
                        viewModel = viewModel,
                        onBack = { showWeatherScreen = false },
                        onOpenNotificationSettings = {
                            showWeatherScreen = false
                            showNotificationSettings = true
                        },
                        snackbarHostState = snackbarHostState
                    )
                }
                showUpdatesAndShare -> {
                    UpdatesAndShareScreen(
                        viewModel = viewModel,
                        onBack = { showUpdatesAndShare = false },
                        snackbarHostState = snackbarHostState
                    )
                }
                showCustomizeInterface -> {
                    CustomizeInterfaceScreen(
                        controller = homeLayoutController,
                        isArabic = isArabic,
                        isGuest = viewModel.isGuest,
                        onBack = { showCustomizeInterface = false }
                    )
                }
                else -> {
                    val navItems = listOf(
                        Triple(strings.navHome, Icons.Filled.Home, Icons.Outlined.Home),
                        Triple(strings.navQuran, Icons.Filled.MenuBook, Icons.Outlined.MenuBook),
                        Triple(strings.navPrayer, Icons.Filled.Mosque, Icons.Outlined.Mosque),
                        Triple(strings.navAzkar, Icons.Filled.AutoAwesome, Icons.Outlined.AutoAwesome),
                        Triple(strings.navMore, Icons.Filled.MoreHoriz, Icons.Outlined.MoreHoriz)
                    )
                    val drawerState = rememberDrawerState(DrawerValue.Closed)
                    val drawerScope = rememberCoroutineScope()
                    val isUserAdmin = !viewModel.isGuest && (viewModel.isBootstrapAdmin || viewModel.currentProfile().hasAdminAccess)

                    ModalNavigationDrawer(
                        drawerState = drawerState,
                        drawerContent = {
                            NoorSideDrawerContent(
                                appName = strings.appName,
                                userName = profile?.displayName.orEmpty(),
                                isGuest = viewModel.isGuest,
                                isAdmin = isUserAdmin,
                                isArabic = isArabic,
                                unreadNotifCount = unreadNotifCount,
                                onClose = { drawerScope.launch { drawerState.close() } },
                                onOpenAudioLibrary = { guardFeature(com.example.model.AppFeatureKey.RECITERS_AUDIO) { initialAudioTab = 0; showAudioLibrary = true } },
                                onOpenRadio = { guardFeature(com.example.model.AppFeatureKey.RADIO) { showOfflineRadio = true } },
                                onOpenDownloads = { guardFeature(com.example.model.AppFeatureKey.DOWNLOADS) { showDownloadManager = true } },
                                onOpenSearch = { showUnifiedSearch = true },
                                onOpenHadith = { guardFeature(com.example.model.AppFeatureKey.ISLAMIC_LIBRARY) { requestedHadithId = null; showHadithScreen = true } },
                                onOpenLibrary = { guardFeature(com.example.model.AppFeatureKey.ISLAMIC_LIBRARY) { requestedLibraryTab = 0; showIslamicLibrary = true } },
                                onOpenKhatmah = { guardFeature(com.example.model.AppFeatureKey.KHATMAH) { showKhatmahHub = true } },
                                onOpenHifz = { guardFeature(com.example.model.AppFeatureKey.HIFZ_TASMEE) { showHifzScreen = true } },
                                onOpenTafsir = { guardFeature(com.example.model.AppFeatureKey.TAFSIR) { showTafsirHub = true } },
                                onOpenAssistant = { guardFeature(com.example.model.AppFeatureKey.QURAN_ASSISTANT) { showAssistant = true } },
                                onOpenCalendar = { showCalendarModes = true },
                                onOpenWeather = { guardFeature(com.example.model.AppFeatureKey.WEATHER) { showWeatherScreen = true } },
                                onOpenZakat = { showZakatScreen = true },
                                onOpenDeeds = { guardFeature(com.example.model.AppFeatureKey.PERSONAL_STATS) { showDeedsBadges = true } },
                                onOpenNotifications = { showNotificationCenter = true },
                                onOpenUpdates = { showUpdatesAndShare = true },
                                onOpenReports = { requestedReportTargetRef = ""; showReportsScreen = true },
                                onOpenAbout = { showAboutApp = true },
                                onOpenCustomizeInterface = { showCustomizeInterface = true },
                                onOpenAdmin = {
                                    if (isUserAdmin) showAdminScreen = true
                                }
                            )
                        }
                    ) {
                        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                            val useRail = maxWidth >= 700.dp
                            Scaffold(
                                containerColor = androidx.compose.ui.graphics.Color.Transparent,
                                snackbarHost = { SnackbarHost(snackbarHostState) },
                                bottomBar = {
                                    if (!useRail) {
                                        when (activeSeason.navStyle) {
                                            "floating_pill" -> {
                                                Box(
                                                    modifier = Modifier
                                                        .navigationBarsPadding()
                                                        .padding(horizontal = 14.dp, vertical = 10.dp)
                                                ) {
                                                    Surface(
                                                        shape = RoundedCornerShape(30.dp),
                                                        tonalElevation = 8.dp,
                                                        shadowElevation = 8.dp,
                                                        color = MaterialTheme.colorScheme.surfaceContainerLowest,
                                                        border = BorderStroke(
                                                            1.4.dp,
                                                            MaterialTheme.colorScheme.secondary.copy(alpha = 0.55f)
                                                        )
                                                    ) {
                                                        NavigationBar(
                                                            containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                                                            tonalElevation = 0.dp,
                                                            windowInsets = WindowInsets(0, 0, 0, 0),
                                                            modifier = Modifier.height(86.dp)
                                                        ) {
                                                            navItems.forEachIndexed { idx, (label, filled, outlined) ->
                                                                val isSelected = selectedTab == idx
                                                                NavigationBarItem(
                                                                    selected = isSelected,
                                                                    onClick = {
                                                                        selectedTab = idx
                                                                        if (idx != 4) openKhatmahOnMore = false
                                                                    },
                                                                    icon = {
                                                                        Icon(
                                                                            if (isSelected) filled else outlined,
                                                                            contentDescription = label,
                                                                            modifier = Modifier.size(if (isSelected) 28.dp else 25.dp)
                                                                        )
                                                                    },
                                                                    label = {
                                                                        Text(
                                                                            label,
                                                                            style = MaterialTheme.typography.labelMedium,
                                                                            fontWeight = if (isSelected) FontWeight.ExtraBold else FontWeight.SemiBold,
                                                                            maxLines = 1
                                                                        )
                                                                    },
                                                                    modifier = Modifier.testTag("nav_tab_$idx")
                                                                )
                                                            }
                                                        }
                                                    }
                                                }
                                            }
                                            "accent_bar" -> {
                                                val itemColors = NavigationBarItemDefaults.colors(
                                                    selectedIconColor = MaterialTheme.colorScheme.onPrimary,
                                                    selectedTextColor = MaterialTheme.colorScheme.secondary,
                                                    indicatorColor = MaterialTheme.colorScheme.secondary.copy(alpha = 0.30f),
                                                    unselectedIconColor = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.78f),
                                                    unselectedTextColor = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.78f)
                                                )
                                                NavigationBar(
                                                    containerColor = MaterialTheme.colorScheme.primary,
                                                    modifier = Modifier.height(86.dp)
                                                ) {
                                                    navItems.forEachIndexed { idx, (label, filled, outlined) ->
                                                        val isSelected = selectedTab == idx
                                                        NavigationBarItem(
                                                            selected = isSelected,
                                                            onClick = {
                                                                selectedTab = idx
                                                                if (idx != 4) openKhatmahOnMore = false
                                                            },
                                                            icon = {
                                                                Icon(
                                                                    if (isSelected) filled else outlined,
                                                                    contentDescription = label,
                                                                    modifier = Modifier.size(if (isSelected) 28.dp else 25.dp)
                                                                )
                                                            },
                                                            label = {
                                                                Text(
                                                                    label,
                                                                    style = MaterialTheme.typography.labelMedium,
                                                                    fontWeight = if (isSelected) FontWeight.ExtraBold else FontWeight.SemiBold,
                                                                    maxLines = 1
                                                                )
                                                            },
                                                            colors = itemColors,
                                                            modifier = Modifier.testTag("nav_tab_$idx")
                                                        )
                                                    }
                                                }
                                            }
                                            else -> {
                                                val defaultNavColors = NavigationBarItemDefaults.colors(
                                                    selectedIconColor = MaterialTheme.colorScheme.primary,
                                                    selectedTextColor = MaterialTheme.colorScheme.primary,
                                                    indicatorColor = MaterialTheme.colorScheme.secondary.copy(alpha = 0.28f),
                                                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                                Surface(
                                                    color = MaterialTheme.colorScheme.surfaceContainerLowest,
                                                    tonalElevation = 4.dp,
                                                    shadowElevation = 8.dp
                                                ) {
                                                    Column(modifier = Modifier.navigationBarsPadding()) {
                                                        Box(
                                                            modifier = Modifier
                                                                .fillMaxWidth()
                                                                .height(2.dp)
                                                                .background(
                                                                    androidx.compose.ui.graphics.Brush.horizontalGradient(
                                                                        listOf(
                                                                            MaterialTheme.colorScheme.primary.copy(alpha = 0.25f),
                                                                            MaterialTheme.colorScheme.secondary.copy(alpha = 0.72f),
                                                                            MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)
                                                                        )
                                                                    )
                                                                )
                                                        )
                                                        NavigationBar(
                                                            containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                                                            tonalElevation = 0.dp,
                                                            windowInsets = WindowInsets(0, 0, 0, 0),
                                                            modifier = Modifier.height(84.dp)
                                                        ) {
                                                            navItems.forEachIndexed { idx, (label, filled, outlined) ->
                                                                val isSelected = selectedTab == idx
                                                                NavigationBarItem(
                                                                    selected = isSelected,
                                                                    onClick = {
                                                                        selectedTab = idx
                                                                        if (idx != 4) openKhatmahOnMore = false
                                                                    },
                                                                    icon = {
                                                                        Icon(
                                                                            if (isSelected) filled else outlined,
                                                                            contentDescription = label,
                                                                            modifier = Modifier.size(if (isSelected) 28.dp else 25.dp)
                                                                        )
                                                                    },
                                                                    label = {
                                                                        Text(
                                                                            label,
                                                                            style = MaterialTheme.typography.labelMedium,
                                                                            fontWeight = if (isSelected) FontWeight.ExtraBold else FontWeight.SemiBold,
                                                                            maxLines = 1
                                                                        )
                                                                    },
                                                                    colors = defaultNavColors,
                                                                    modifier = Modifier.testTag("nav_tab_$idx")
                                                                )
                                                            }
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            ) { padding ->
                                NoorIslamicBackground(
                                    modifier = Modifier.fillMaxSize().padding(padding),
                                    backgroundStyle = layoutConfig.backgroundStyle
                                ) {
                                    Row(modifier = Modifier.fillMaxSize()) {
                                        if (useRail) {
                                            val isAccent = activeSeason.navStyle == "accent_bar"
                                            val railItemColors = if (isAccent) {
                                                NavigationRailItemDefaults.colors(
                                                    selectedIconColor = MaterialTheme.colorScheme.onPrimary,
                                                    selectedTextColor = MaterialTheme.colorScheme.secondary,
                                                    indicatorColor = MaterialTheme.colorScheme.secondary.copy(alpha = 0.28f),
                                                    unselectedIconColor = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.78f),
                                                    unselectedTextColor = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.78f)
                                                )
                                            } else {
                                                NavigationRailItemDefaults.colors(
                                                    selectedIconColor = MaterialTheme.colorScheme.primary,
                                                    selectedTextColor = MaterialTheme.colorScheme.primary,
                                                    indicatorColor = MaterialTheme.colorScheme.secondary.copy(alpha = 0.28f)
                                                )
                                            }
                                            NavigationRail(
                                                containerColor = if (isAccent) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerLowest,
                                                header = {
                                                    IconButton(
                                                        onClick = { drawerScope.launch { drawerState.open() } },
                                                        modifier = Modifier.testTag("rail_open_drawer_btn")
                                                    ) {
                                                        Icon(
                                                            imageVector = Icons.Filled.Menu,
                                                            contentDescription = if (isArabic) "القائمة الجانبية" else "Menu",
                                                            tint = if (isAccent) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.primary,
                                                            modifier = Modifier.size(28.dp)
                                                        )
                                                    }
                                                }
                                            ) {
                                                navItems.forEachIndexed { idx, (label, filled, outlined) ->
                                                    val isSelected = selectedTab == idx
                                                    NavigationRailItem(
                                                        selected = isSelected,
                                                        onClick = {
                                                            selectedTab = idx
                                                            if (idx != 4) openKhatmahOnMore = false
                                                        },
                                                        icon = {
                                                            Icon(
                                                                if (isSelected) filled else outlined,
                                                                contentDescription = label,
                                                                modifier = Modifier.size(if (isSelected) 28.dp else 25.dp)
                                                            )
                                                        },
                                                        label = {
                                                            Text(
                                                                label,
                                                                style = MaterialTheme.typography.labelMedium,
                                                                fontWeight = if (isSelected) FontWeight.ExtraBold else FontWeight.SemiBold,
                                                                maxLines = 1
                                                            )
                                                        },
                                                        colors = railItemColors
                                                    )
                                                }
                                            }
                                        }

                                        Box(modifier = Modifier.weight(1f).fillMaxSize()) {
                                            Crossfade(
                                                targetState = selectedTab,
                                                animationSpec = tween(220),
                                                label = "main_tab_crossfade"
                                            ) { tabIndex ->
                                                when (tabIndex) {
                                                    0 -> HomeScreen(
                                                        viewModel = viewModel,
                                                        homeLayoutController = homeLayoutController,
                                                        onOpenCustomizeInterface = { showCustomizeInterface = true },
                                                        onNavigateTab = { tab ->
                                                            when (tab) {
                                                                1 -> guardFeature(com.example.model.AppFeatureKey.MUSHAF) { selectedTab = 1 }
                                                                2 -> guardFeature(com.example.model.AppFeatureKey.PRAYER_TIMES) { selectedTab = 2 }
                                                                3 -> guardFeature(com.example.model.AppFeatureKey.AZKAR) { selectedTab = 3 }
                                                                else -> selectedTab = tab
                                                            }
                                                        },
                                                        onOpenDrawer = { drawerScope.launch { drawerState.open() } },
                                                        onOpenKhatmah = { guardFeature(com.example.model.AppFeatureKey.KHATMAH) { showKhatmahHub = true } },
                                                        onOpenQuiz = { guardFeature(com.example.model.AppFeatureKey.HIFZ_TASMEE) { selectedTab = 4; viewModel.startQuiz(67) } },
                                                        onOpenAdmin = {
                                                            if (!viewModel.isGuest && viewModel.currentProfile().hasAdminAccess) {
                                                                showAdminScreen = true
                                                            }
                                                        },
                                                        onOpenAudioLibrary = { guardFeature(com.example.model.AppFeatureKey.RECITERS_AUDIO) { initialAudioTab = 0; showAudioLibrary = true } },
                                                        onOpenRadio = { guardFeature(com.example.model.AppFeatureKey.RADIO) { showOfflineRadio = true } },
                                                        onOpenImsakiyah = { guardFeature(com.example.model.AppFeatureKey.PRAYER_TIMES) { showImsakiyah = true } },
                                                        onOpenHifz = { guardFeature(com.example.model.AppFeatureKey.HIFZ_TASMEE) { showHifzScreen = true } },
                                                        onOpenTafsirHub = { guardFeature(com.example.model.AppFeatureKey.TAFSIR) { showTafsirHub = true } },
                                                        onOpenCalendar = { showCalendarModes = true },
                                                        onOpenDeeds = { guardFeature(com.example.model.AppFeatureKey.PERSONAL_STATS) { showDeedsBadges = true } },
                                                        onOpenAssistant = { guardFeature(com.example.model.AppFeatureKey.QURAN_ASSISTANT) { showAssistant = true } },
                                                        onOpenAbout = { showAboutApp = true },
                                                        onOpenNotificationCenter = { showNotificationCenter = true },
                                                        onOpenUnifiedSearch = { showUnifiedSearch = true },
                                                        onOpenHadith = { guardFeature(com.example.model.AppFeatureKey.ISLAMIC_LIBRARY) { requestedHadithId = null; showHadithScreen = true } },
                                                        onOpenLibrary = { tab -> guardFeature(com.example.model.AppFeatureKey.ISLAMIC_LIBRARY) { requestedLibraryTab = tab; showIslamicLibrary = true } },
                                                        onOpenZakat = { showZakatScreen = true },
                                                        onOpenWeather = { guardFeature(com.example.model.AppFeatureKey.WEATHER) { showWeatherScreen = true } }
                                                    )
                                                    1 -> QuranListScreen(viewModel)
                                                    2 -> PrayerQiblaScreen(
                                                        viewModel = viewModel,
                                                        onOpenImsakiyah = { guardFeature(com.example.model.AppFeatureKey.PRAYER_TIMES) { showImsakiyah = true } },
                                                        onOpenAdhanSettings = { guardFeature(com.example.model.AppFeatureKey.PRAYER_TIMES) { showAdhanSettings = true } },
                                                        onOpenDiagnostics = { showDiagnostics = true }
                                                    )
                                                    3 -> AzkarScreen(
                                                        viewModel = viewModel,
                                                        selectedCategoryInitial = requestedAzkarCategory
                                                    )
                                                    else -> MoreScreen(
                                                        viewModel = viewModel,
                                                        showKhatmahInitial = openKhatmahOnMore,
                                                        analyticsController = analyticsController,
                                                        onOpenAdmin = {
                                                            if (!viewModel.isGuest && viewModel.currentProfile().hasAdminAccess) {
                                                                showAdminScreen = true
                                                            }
                                                        },
                                                        onOpenAdhanSettings = { guardFeature(com.example.model.AppFeatureKey.PRAYER_TIMES) { showAdhanSettings = true } },
                                                        onOpenDiagnostics = { showDiagnostics = true },
                                                        onOpenHifz = { guardFeature(com.example.model.AppFeatureKey.HIFZ_TASMEE) { showHifzScreen = true } },
                                                        onOpenTafsirHub = { guardFeature(com.example.model.AppFeatureKey.TAFSIR) { showTafsirHub = true } },
                                                        onOpenCalendar = { showCalendarModes = true },
                                                        onOpenDeeds = { guardFeature(com.example.model.AppFeatureKey.PERSONAL_STATS) { showDeedsBadges = true } },
                                                        onOpenAssistant = { guardFeature(com.example.model.AppFeatureKey.QURAN_ASSISTANT) { showAssistant = true } },
                                                        onOpenOfflineRadio = { guardFeature(com.example.model.AppFeatureKey.RADIO) { showOfflineRadio = true } },
                                                        onOpenDownloadManager = { guardFeature(com.example.model.AppFeatureKey.DOWNLOADS) { showDownloadManager = true } },
                                                        onOpenNotificationCenter = { showNotificationCenter = true },
                                                        onOpenNotificationSettings = { showNotificationSettings = true },
                                                        onOpenAbout = { showAboutApp = true },
                                                        onOpenSignIn = onOpenSignIn,
                                                        onOpenUnifiedSearch = { showUnifiedSearch = true },
                                                        onOpenHadith = { guardFeature(com.example.model.AppFeatureKey.ISLAMIC_LIBRARY) { requestedHadithId = null; showHadithScreen = true } },
                                                        onOpenLibrary = { tab -> guardFeature(com.example.model.AppFeatureKey.ISLAMIC_LIBRARY) { requestedLibraryTab = tab; showIslamicLibrary = true } },
                                                        onOpenKhatmahHub = { guardFeature(com.example.model.AppFeatureKey.KHATMAH) { showKhatmahHub = true } },
                                                        onOpenZakat = { showZakatScreen = true },
                                                        onOpenBackupRestore = { guardFeature(com.example.model.AppFeatureKey.ACCOUNT_SETTINGS) { showBackupRestore = true } },
                                                        onOpenReports = { requestedReportTargetRef = ""; showReportsScreen = true },
                                                        onOpenWeather = { guardFeature(com.example.model.AppFeatureKey.WEATHER) { showWeatherScreen = true } },
                                                        onOpenUpdates = { showUpdatesAndShare = true },
                                                        onOpenCustomizeInterface = { showCustomizeInterface = true },
                                                        onSignedOut = onSignedOut
                                                    )
                                                }
                                            }

                                            AudioPlayerBar(
                                                viewModel = viewModel,
                                                modifier = Modifier.align(Alignment.BottomCenter),
                                                onOpenAudioLibrary = { initialAudioTab = 0; showAudioLibrary = true }
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            if (updateState.pendingInstallConfirmPath != null) {
                ApkInstallConfirmDialog(
                    isAr = isArabic,
                    hasExpectedSha256 = updateState.latestRelease?.androidApkSha256?.isNotBlank() == true,
                    onConfirmInstall = { viewModel.appUpdates.confirmInstallVerifiedApk() },
                    onDismiss = { viewModel.appUpdates.dismissInstallConfirmation() }
                )
            } else if (
                updateState.isMandatory &&
                !showSplash &&
                !(showAdminScreen && !viewModel.isGuest && profile?.hasAdminAccess == true)
            ) {
                MandatoryUpdateBlockingDialog(
                    state = updateState,
                    isAr = isArabic,
                    onUpdateStore = { viewModel.appUpdates.openReleaseStoreOrDirectLink(preferStore = true) },
                    onDownloadApk = { viewModel.appUpdates.startApkDownload() },
                    onCancelDownload = { viewModel.appUpdates.cancelApkDownload() },
                    onRequestInstall = { viewModel.appUpdates.requestInstallConfirmation() }
                )
            } else if (
                updateState.updateAvailable &&
                !updateState.isSnoozedOptional &&
                !showUpdatesAndShare &&
                !showSplash
            ) {
                OptionalUpdatePromptDialog(
                    state = updateState,
                    isAr = isArabic,
                    onOpenUpdatesScreen = { showUpdatesAndShare = true },
                    onSnooze = { viewModel.appUpdates.snoozeOptionalUpdate() }
                )
            }
            lockedFeatureDialog?.let { eval ->
                com.example.ui.FeatureLockedDialog(
                    evaluation = eval,
                    isArabic = isArabic,
                    onSignInClick = onOpenSignIn,
                    onDismiss = { lockedFeatureDialog = null }
                )
            }
            if (pendingGuestImport != null && !viewModel.isGuest) {
                androidx.compose.material3.AlertDialog(
                    onDismissRequest = { homeLayoutController.declineGuestImport() },
                    title = {
                        Text(
                            text = if (isArabic) "نقل تخصيص الواجهة إلى حسابك؟" else "Import guest layout to account?",
                            fontWeight = FontWeight.ExtraBold
                        )
                    },
                    text = {
                        Text(
                            text = if (isArabic)
                                "لديك تخصيص محفوظ محلياً من وضع الزائر (قالب وترتيب وألوان). هل ترغب في نقله ومزامنته مع حسابك الجديد؟"
                            else
                                "You have a locally saved guest layout customization. Would you like to import and sync it with your account?"
                        )
                    },
                    confirmButton = {
                        androidx.compose.material3.Button(
                            onClick = { homeLayoutController.acceptGuestImport() },
                            modifier = Modifier.testTag("guest_layout_import_accept_btn")
                        ) {
                            Text(if (isArabic) "نعم، انقل التخصيص" else "Yes, Import")
                        }
                    },
                    dismissButton = {
                        androidx.compose.material3.TextButton(
                            onClick = { homeLayoutController.declineGuestImport() },
                            modifier = Modifier.testTag("guest_layout_import_decline_btn")
                        ) {
                            Text(if (isArabic) "الاحتفاظ بالافتراضي" else "Keep Default")
                        }
                    }
                )
            }
        }
    }
}
