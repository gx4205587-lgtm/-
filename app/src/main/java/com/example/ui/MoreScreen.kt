package com.example.ui

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.AutoStories
import androidx.compose.material.icons.filled.Backup
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Feedback
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Headphones
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.LocalLibrary
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.ManageAccounts
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.NightlightRound
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.PrivacyTip
import androidx.compose.material.icons.filled.QuestionAnswer
import androidx.compose.material.icons.filled.Quiz
import androidx.compose.material.icons.filled.Radio
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Badge
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.example.data.LocalUse24Hour
import com.example.data.ReminderScheduler
import com.example.data.TimeDateFormatter
import com.example.data.TimeFormatPreference
import com.example.data.VisitorAnalyticsController
import com.example.data.signOutUser
import com.example.model.AppFeatureKey
import com.example.model.AudioUrlResolver
import com.example.model.FeatureFlagEvaluator
import com.example.model.IslamicSeasonDoc
import com.example.model.IslamicSeasonPresets
import com.example.model.IslamicSeasonResolver
import com.example.model.UserAppearanceMode
import com.example.ui.admin.SeasonQuickPreviewSheet
import com.example.model.toArabicDigits
import com.example.ui.components.NoorCard
import com.example.ui.components.NoorDesign
import com.example.ui.components.NoorIconBadge
import com.example.ui.components.NoorMenuRow
import com.example.ui.components.NoorSectionHeader
import com.example.ui.components.NoorSettingsSectionCard
import com.example.ui.theme.QuranFontFamily
import com.example.ui.theme.parseSeasonColor
import com.google.firebase.Firebase
import com.google.firebase.auth.auth

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MoreScreen(
    viewModel: MainViewModel,
    showKhatmahInitial: Boolean = false,
    analyticsController: VisitorAnalyticsController? = null,
    onOpenAdmin: () -> Unit,
    onOpenAdhanSettings: () -> Unit = {},
    onOpenDiagnostics: () -> Unit = {},
    onOpenHifz: () -> Unit = {},
    onOpenTafsirHub: () -> Unit = {},
    onOpenCalendar: () -> Unit = {},
    onOpenDeeds: () -> Unit = {},
    onOpenAssistant: () -> Unit = {},
    onOpenOfflineRadio: () -> Unit = {},
    onOpenDownloadManager: () -> Unit = {},
    onOpenNotificationCenter: () -> Unit = {},
    onOpenNotificationSettings: () -> Unit = {},
    onOpenAbout: () -> Unit = {},
    onOpenSignIn: () -> Unit = {},
    onOpenUnifiedSearch: () -> Unit = {},
    onOpenHadith: () -> Unit = {},
    onOpenLibrary: (Int) -> Unit = {},
    onOpenKhatmahHub: () -> Unit = {},
    onOpenZakat: () -> Unit = {},
    onOpenBackupRestore: () -> Unit = {},
    onOpenReports: () -> Unit = {},
    onOpenWeather: () -> Unit = {},
    onOpenUpdates: () -> Unit = {},
    onOpenCustomizeInterface: () -> Unit = {},
    onSignedOut: () -> Unit
) {
    val strings = appStrings()
    val isAr = strings.isArabic
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val isGuest = viewModel.isGuest
    val unreadNotifCount by viewModel.unreadNotificationCount.collectAsStateWithLifecycle()

    val profileUi by viewModel.profileState.collectAsStateWithLifecycle()
    val profile = (profileUi as? UiState.Success)?.data ?: viewModel.currentProfile()
    val bookmarksUi by viewModel.bookmarksState.collectAsStateWithLifecycle()
    val bookmarksCount = (bookmarksUi as? UiState.Success)?.data?.size ?: 0
    val logsUi by viewModel.readingLogsState.collectAsStateWithLifecycle()
    val logs = (logsUi as? UiState.Success)?.data.orEmpty().takeLast(7)
    val quizResultsUi by viewModel.quizResultsState.collectAsStateWithLifecycle()
    val quizResults = (quizResultsUi as? UiState.Success)?.data.orEmpty()
    val quizUi by viewModel.quizState.collectAsStateWithLifecycle()
    val weeklyHifzGoal by viewModel.weeklyHifzGoalFlow.collectAsStateWithLifecycle()
    val showRamadanCountdown by viewModel.showRamadanCountdown.collectAsStateWithLifecycle()
    val ramadanNotifEnabled by viewModel.ramadanNotifEnabled.collectAsStateWithLifecycle()
    val cachedSurahCount by viewModel.cachedSurahCount.collectAsStateWithLifecycle()
    val timeFormatPref by viewModel.timeFormatPrefFlow.collectAsStateWithLifecycle()
    val userAppearanceMode by viewModel.userAppearanceModeFlow.collectAsStateWithLifecycle()
    val userManualSeasonKey by viewModel.userManualSeasonKeyFlow.collectAsStateWithLifecycle()
    val userThemePolarity by viewModel.userThemePolarityFlow.collectAsStateWithLifecycle()
    val cloudThemeSyncEnabled by viewModel.cloudThemeSyncEnabledFlow.collectAsStateWithLifecycle()
    val uiFontScale by viewModel.uiFontScaleFlow.collectAsStateWithLifecycle()
    val activeSeasonResolved by viewModel.activeSeasonTheme.collectAsStateWithLifecycle()
    val seasonsUi by viewModel.seasonsState.collectAsStateWithLifecycle()
    val activeCity by viewModel.activeCity.collectAsStateWithLifecycle()
    val downloadState by viewModel.downloadState.collectAsStateWithLifecycle()
    val downloadSettings by viewModel.downloadSettingsFlow.collectAsStateWithLifecycle()
    val use24Hour = LocalUse24Hour.current
    val featureFlagsMap by viewModel.featureFlagsMap.collectAsStateWithLifecycle()
    val linkedDevicesUi by viewModel.linkedDevicesState.collectAsStateWithLifecycle()
    val currentDeviceId by viewModel.currentLinkedDeviceId.collectAsStateWithLifecycle()
    val isUserAdmin = !isGuest && (viewModel.isBootstrapAdmin || profile.hasAdminAccess)

    fun isVisible(key: AppFeatureKey): Boolean =
        FeatureFlagEvaluator.evaluate(key, featureFlagsMap, isGuest, isUserAdmin).isVisibleInUi

    var showKhatmahDialog by remember { mutableStateOf(showKhatmahInitial) }
    var showLinkedDevicesDialog by remember { mutableStateOf(false) }
    var previewThemeItem by remember { mutableStateOf<IslamicSeasonDoc?>(null) }

    // Collapsible state for the 9 Settings sections (Appearance expanded by default for clarity)
    var expandedSection by remember { mutableStateOf<String?>("appearance") }
    fun toggleSection(key: String) {
        expandedSection = if (expandedSection == key) null else key
    }

    val notifLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) {
            ReminderScheduler.scheduleDailyReminder(context, profile.reminderHour.toInt(), profile.reminderMinute.toInt(), true)
            viewModel.updateReminder(true, profile.reminderHour.toInt(), profile.reminderMinute.toInt())
        }
    }

    val ramadanNotifLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        viewModel.setRamadanNotifEnabled(granted, context)
    }

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier.fillMaxSize().widthIn(max = NoorDesign.MaxContentWidth),
            contentPadding = PaddingValues(18.dp, 16.dp, 18.dp, 128.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            // Profile Card
            item(key = "more_profile") {
                if (isGuest) {
                    NoorCard(
                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                        accentBorder = true,
                        modifier = Modifier.testTag("guest_profile_card")
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(54.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = if (isAr) "ز" else "G",
                                        color = MaterialTheme.colorScheme.onPrimary,
                                        fontSize = 22.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (isAr) "زائر (دون تسجيل)" else "Guest Mode",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = if (isAr) "بياناتك محفوظة محلياً بأمان وتعمل دون إنترنت"
                                    else "Your data is saved safely on this device",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f)
                                )
                            }
                        }
                        Button(
                            onClick = onOpenSignIn,
                            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("open_optional_auth_btn"),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Text(
                                text = if (isAr) "إنشاء حساب أو تسجيل الدخول" else "Sign In or Create Account",
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                } else {
                    val photoUrl = Firebase.auth.currentUser?.photoUrl
                    NoorCard(
                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                        accentBorder = true
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            if (photoUrl != null) {
                                AsyncImage(
                                    model = photoUrl,
                                    contentDescription = profile.displayName,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.size(54.dp).clip(CircleShape)
                                )
                            } else {
                                Surface(shape = CircleShape, color = MaterialTheme.colorScheme.primary, modifier = Modifier.size(54.dp)) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(
                                            text = profile.displayName.take(1).ifBlank { "ن" },
                                            color = MaterialTheme.colorScheme.onPrimary,
                                            fontSize = 22.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(profile.displayName.ifBlank { strings.appName }, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                Text(profile.email, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f))
                                Text(
                                    text = profile.role.uppercase(),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            OutlinedButton(
                                onClick = { signOutUser(credentialManager, scope, onSignedOut) },
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                                modifier = Modifier.heightIn(min = 48.dp).testTag("sign_out_button")
                            ) {
                                Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = if (isAr) "تسجيل الخروج" else "Sign out", modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
            }

            // Admin Shortcut (Strictly hidden for Guests; visible only for signed-in admin / moderator)
            if (!isGuest && profile.hasAdminAccess) {
                item(key = "more_admin_card") {
                    NoorCard(
                        containerColor = MaterialTheme.colorScheme.secondaryContainer,
                        accentBorder = true,
                        modifier = Modifier.testTag("open_admin_panel_card"),
                        onClick = onOpenAdmin
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            NoorIconBadge(
                                icon = Icons.Filled.AdminPanelSettings,
                                size = 44.dp,
                                iconSize = 24.dp,
                                containerColor = MaterialTheme.colorScheme.primary,
                                tint = MaterialTheme.colorScheme.onPrimary
                            )
                            Column(Modifier.weight(1f)) {
                                Text(strings.adminPanel, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                Text(
                                    text = if (isAr) "لوحة التحكم التنفيذية وإدارة كافة أقسام المنصة" else "Executive control hub for all platform sections",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.8f)
                                )
                            }
                        }
                    }
                }
            }

            // Menu Section 1: Islamic Encyclopedia (Zero Duplication)
            item(key = "more_encyclopedia_menu") {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    NoorSectionHeader(
                        title = if (isAr) "الموسوعة الإسلامية" else "Islamic Encyclopedia",
                        icon = Icons.Filled.LocalLibrary
                    )
                    NoorCard(contentPadding = PaddingValues(vertical = 4.dp), accentBorder = true) {
                        NoorMenuRow(
                            icon = Icons.Filled.Search,
                            title = if (isAr) "البحث الشامل بالصوت والنص" else "Unified Voice & Text Search",
                            subtitle = if (isAr) "القرآن والتفسير والحديث والمكتبة" else "Quran, Tafsir, Hadith & Library",
                            showDivider = true,
                            modifier = Modifier.testTag("more_open_unified_search_btn"),
                            onClick = onOpenUnifiedSearch
                        )
                        NoorMenuRow(
                            icon = Icons.Filled.MenuBook,
                            title = if (isAr) "موسوعة الحديث النبوي" else "Hadith Encyclopedia",
                            subtitle = if (isAr) "التخريج ودرجة الصحة والمصادر" else "Takhrij, grading & sources",
                            showDivider = true,
                            modifier = Modifier.testTag("more_open_hadith_btn"),
                            onClick = onOpenHadith
                        )
                        NoorMenuRow(
                            icon = Icons.Filled.LocalLibrary,
                            title = if (isAr) "المكتبة الإسلامية" else "Islamic Library",
                            subtitle = if (isAr) "السيرة والأنبياء وأسماء الله الحسنى" else "Seerah, Prophets & Asma Allah",
                            showDivider = true,
                            modifier = Modifier.testTag("more_open_library_btn"),
                            onClick = { onOpenLibrary(0) }
                        )
                        NoorMenuRow(
                            icon = Icons.Filled.Groups,
                            title = if (isAr) "الختمة الفردية والجماعية" else "Personal & Group Khatmahs",
                            subtitle = if (isAr) "متابعة الإنجاز ومجموعات الختم" else "Track plans & group khatmahs",
                            showDivider = true,
                            modifier = Modifier.testTag("more_open_khatmah_hub_btn"),
                            onClick = onOpenKhatmahHub
                        )
                        NoorMenuRow(
                            icon = Icons.Filled.Calculate,
                            title = if (isAr) "حاسبة الزكاة والصدقات" else "Zakat & Sadaqah Calculator",
                            subtitle = if (isAr) "حساب دقيق للنصاب والزكاة" else "Accurate nisab & zakat calculation",
                            modifier = Modifier.testTag("more_open_zakat_btn"),
                            onClick = onOpenZakat
                        )
                    }
                }
            }

            // Menu Section 2: Platform Tools (Only items not duplicated inside Settings)
            item(key = "more_tools_menu") {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    NoorSectionHeader(
                        title = if (isAr) "الأدوات الإسلامية" else "Islamic Tools",
                        icon = Icons.Filled.AutoStories
                    )
                    NoorCard(contentPadding = PaddingValues(vertical = 4.dp)) {
                        if (isVisible(AppFeatureKey.HIFZ_TASMEE)) {
                            NoorMenuRow(
                                icon = Icons.Filled.School,
                                title = if (isAr) "مساعد الحفظ والتسميع" else "Hifz & Tasmee Assistant",
                                subtitle = if (isAr) "خطط الحفظ والمراجعة والاختبارات" else "Memorization plans & review",
                                showDivider = true,
                                modifier = Modifier.testTag("more_open_hifz_btn"),
                                onClick = onOpenHifz
                            )
                        }
                        if (isVisible(AppFeatureKey.TAFSIR)) {
                            NoorMenuRow(
                                icon = Icons.Filled.Translate,
                                title = if (isAr) "مركز التفاسير والترجمات" else "Tafsir & Translations Hub",
                                subtitle = if (isAr) "مصادر التفسير الموثوقة" else "Verified tafsir sources",
                                showDivider = true,
                                modifier = Modifier.testTag("more_open_tafsir_btn"),
                                onClick = onOpenTafsirHub
                            )
                        }
                        if (isVisible(AppFeatureKey.QURAN_ASSISTANT)) {
                            NoorMenuRow(
                                icon = Icons.Filled.QuestionAnswer,
                                title = if (isAr) "المساعد القرآني بالمراجع" else "Quran Reference Assistant",
                                subtitle = if (isAr) "إجابات موثقة بالمصادر" else "Source-grounded answers",
                                showDivider = true,
                                modifier = Modifier.testTag("more_open_assistant_btn"),
                                onClick = onOpenAssistant
                            )
                        }
                        NoorMenuRow(
                            icon = Icons.Filled.CalendarMonth,
                            title = if (isAr) "التقويم الهجري والمواسم" else "Hijri Calendar & Seasons",
                            subtitle = if (isAr) "المناسبات وأوضاع رمضان والحج" else "Occasions & Ramadan/Hajj modes",
                            showDivider = true,
                            modifier = Modifier.testTag("more_open_calendar_btn"),
                            onClick = onOpenCalendar
                        )
                        if (isVisible(AppFeatureKey.WEATHER)) {
                            NoorMenuRow(
                                icon = Icons.Filled.WbSunny,
                                title = if (isAr) "الطقس والتوقعات" else "Weather & Forecasts",
                                subtitle = if (isAr) "حالة الطقس والتوقعات لـ ٧ أيام" else "Current conditions & 7-day forecast",
                                showDivider = true,
                                modifier = Modifier.testTag("more_open_weather_btn"),
                                onClick = onOpenWeather
                            )
                        }
                        if (isVisible(AppFeatureKey.RADIO)) {
                            NoorMenuRow(
                                icon = Icons.Filled.Radio,
                                title = if (isAr) "الإذاعة الإسلامية والمحلية" else "Islamic Radio (Live & Offline)",
                                subtitle = if (isAr) "بث مباشر وقوائم تشغيل دون إنترنت" else "Official streams & offline playlists",
                                showDivider = isVisible(AppFeatureKey.PERSONAL_STATS),
                                modifier = Modifier.testTag("more_open_offline_radio_btn"),
                                onClick = onOpenOfflineRadio
                            )
                        }
                        if (isVisible(AppFeatureKey.PERSONAL_STATS)) {
                            NoorMenuRow(
                                icon = Icons.Filled.EmojiEvents,
                                title = if (isAr) "الأعمال الصالحة والشارات" else "Good Deeds & Badges",
                                subtitle = if (isAr) "متابعة الإنجازات اليومية" else "Daily achievements & badges",
                                modifier = Modifier.testTag("more_open_deeds_btn"),
                                onClick = onOpenDeeds
                            )
                        }
                    }
                }
            }

            // Reading Statistics & Quick Khatmah / Quiz Row
            item(key = "more_stats_and_khatmah") {
                val primaryColor = MaterialTheme.colorScheme.primary
                val secondaryColor = MaterialTheme.colorScheme.secondary
                NoorCard {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Filled.BarChart, contentDescription = null, tint = primaryColor)
                        Text(strings.statsTitle, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                        StatBadge("${profile.streakDays}", strings.streakDays)
                        StatBadge("${profile.totalPagesRead}", strings.totalPages)
                        StatBadge("$bookmarksCount", strings.totalBookmarks)
                    }
                    if (logs.isNotEmpty()) {
                        val maxPages = logs.maxOf { it.pagesRead }.coerceAtLeast(1L).toFloat()
                        Canvas(modifier = Modifier.fillMaxWidth().height(84.dp).padding(top = 6.dp)) {
                            val barW = size.width / (logs.size * 2f)
                            logs.forEachIndexed { idx, log ->
                                val barH = (log.pagesRead.toFloat() / maxPages) * (size.height - 16f)
                                val x = idx * (size.width / logs.size) + barW / 2f
                                drawRoundRect(
                                    color = if (idx == logs.lastIndex) secondaryColor else primaryColor,
                                    topLeft = Offset(x, size.height - barH),
                                    size = Size(barW, barH.coerceAtLeast(6f)),
                                    cornerRadius = CornerRadius(6f, 6f)
                                )
                            }
                        }
                    }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                    // Compact Khatmah Checklist Entry
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .clickable { showKhatmahDialog = true }
                            .testTag("khatmah_card"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        val dailyJuz = (30f / profile.khatmahTargetDays.toFloat().coerceAtLeast(1f))
                        Column(Modifier.weight(1f)) {
                            Text(strings.khatmahTitle, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            Text(
                                text = "${strings.completedJuz}: ${profile.khatmahCompletedJuz.size}/30 • ${"%.1f".format(dailyJuz)} ${strings.perDay}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Text(if (isAr) "جدول الأجزاء" else "Juz Grid", style = MaterialTheme.typography.labelMedium, color = primaryColor, fontWeight = FontWeight.Bold)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(7, 14, 30, 60).forEach { days ->
                            FilterChip(
                                selected = profile.khatmahTargetDays.toInt() == days,
                                onClick = { viewModel.updateKhatmahTarget(days) },
                                label = { Text("${days}d", style = MaterialTheme.typography.labelSmall) }
                            )
                        }
                    }
                    if (isVisible(AppFeatureKey.HIFZ_TASMEE)) {
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(Icons.Filled.Quiz, contentDescription = null, tint = secondaryColor, modifier = Modifier.size(18.dp))
                            Text(strings.quizTitle, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        }
                        if (quizResults.isNotEmpty()) {
                            val last = quizResults.first()
                            Text(
                                text = "${last.surahNameAr}: ${last.score}/${last.totalQuestions}",
                                style = MaterialTheme.typography.labelSmall,
                                color = primaryColor
                            )
                        }
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Button(onClick = { viewModel.startQuiz(67) }, modifier = Modifier.testTag("start_quiz_mulk")) {
                                Text("تبارك (الملك)")
                            }
                            OutlinedButton(onClick = { viewModel.startQuiz(112) }) {
                                Text("الإخلاص")
                            }
                            OutlinedButton(onClick = { viewModel.startQuiz(36) }) {
                                Text("يس")
                            }
                        }
                    }
                }
            }

            // =========================================================================
            // SETTINGS: Strictly Organized into 9 Clean Collapsible Sections
            // =========================================================================
            item(key = "more_settings_header") {
                NoorSectionHeader(
                    title = strings.settingsTitle,
                    subtitle = if (isAr) "٩ أقسام منظمة لسهولة الوصول والتحكم" else "9 organized sections",
                    modifier = Modifier.padding(top = 6.dp)
                )
            }

            // 1. الحساب والمزامنة (Account & Sync)
            item(key = "settings_1_account") {
                NoorSettingsSectionCard(
                    icon = Icons.Filled.ManageAccounts,
                    title = if (isAr) "الحساب والمزامنة" else "Account & Sync",
                    subtitle = if (isGuest) (if (isAr) "وضع الزائر • مزامنة اختيارية" else "Guest Mode • Optional sync")
                    else profile.email.ifBlank { profile.displayName },
                    expanded = expandedSection == "account",
                    onToggleExpand = { toggleSection("account") },
                    headerTag = "settings_section_account"
                ) {
                    if (isGuest) {
                        Button(
                            onClick = onOpenSignIn,
                            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                        ) {
                            Text(if (isAr) "تسجيل الدخول للمزامنة السحابية" else "Sign in for cloud sync")
                        }
                    } else {
                        OutlinedButton(
                            onClick = { showLinkedDevicesDialog = true },
                            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("open_linked_devices_btn")
                        ) {
                            Text(if (isAr) "إدارة الأجهزة المرتبطة" else "Manage Linked Devices")
                        }
                    }
                    if (isVisible(AppFeatureKey.ACCOUNT_SETTINGS)) {
                        OutlinedButton(
                            onClick = onOpenBackupRestore,
                            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("more_open_backup_btn")
                        ) {
                            Icon(Icons.Filled.Backup, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(if (isAr) "النسخ الاحتياطي والاستعادة (JSON & سحابي)" else "Backup & Restore")
                        }
                    }
                }
            }

            // 2. الموقع الجغرافي (Location)
            item(key = "settings_2_location") {
                val cityTitle = if (isAr) activeCity.nameAr.ifBlank { activeCity.nameEn } else activeCity.nameEn.ifBlank { activeCity.nameAr }
                NoorSettingsSectionCard(
                    icon = Icons.Filled.LocationOn,
                    title = if (isAr) "الموقع الجغرافي" else "Location",
                    subtitle = "$cityTitle • ${activeCity.timeZoneId}",
                    expanded = expandedSection == "location",
                    onToggleExpand = { toggleSection("location") },
                    headerTag = "settings_section_location"
                ) {
                    Text(
                        text = if (isAr) "المدينة الحالية: $cityTitle\nالمنطقة الزمنية: ${activeCity.timeZoneId}"
                        else "Active city: $cityTitle\nTime zone: ${activeCity.timeZoneId}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (isVisible(AppFeatureKey.WEATHER)) {
                        OutlinedButton(
                            onClick = onOpenWeather,
                            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                        ) {
                            Icon(Icons.Filled.WbSunny, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(if (isAr) "إدارة موقع الطقس والمدن" else "Manage weather & location")
                        }
                    }
                }
            }

            // 3. التنبيهات والأذان (Notifications & Adhan)
            item(key = "settings_3_notifications") {
                NoorSettingsSectionCard(
                    icon = Icons.Filled.NotificationsActive,
                    title = if (isAr) "التنبيهات والأذان" else "Notifications & Adhan",
                    subtitle = if (unreadNotifCount > 0) (if (isAr) "$unreadNotifCount إشعارات غير مقروءة" else "$unreadNotifCount unread")
                    else (if (isAr) "الأذان والتذكير اليومي وإشعارات رمضان" else "Adhan, daily reminders & alerts"),
                    expanded = expandedSection == "notifications",
                    onToggleExpand = { toggleSection("notifications") },
                    headerTag = "settings_section_notifications"
                ) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            Icon(Icons.Filled.Notifications, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(strings.dailyReminder, style = MaterialTheme.typography.bodyMedium)
                        }
                        Switch(
                            checked = profile.reminderEnabled,
                            onCheckedChange = { enable ->
                                if (enable && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                                    ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
                                ) {
                                    notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                } else {
                                    ReminderScheduler.scheduleDailyReminder(context, profile.reminderHour.toInt(), profile.reminderMinute.toInt(), enable)
                                    viewModel.updateReminder(enable, profile.reminderHour.toInt(), profile.reminderMinute.toInt())
                                }
                            }
                        )
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            Icon(Icons.Filled.NightlightRound, contentDescription = null, modifier = Modifier.size(18.dp), tint = MaterialTheme.colorScheme.secondary)
                            Spacer(Modifier.width(8.dp))
                            Text(
                                if (isAr) "إشعارات اقتراب شهر رمضان" else "Ramadan Approach Reminders",
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }
                        Switch(
                            checked = ramadanNotifEnabled,
                            onCheckedChange = { enable ->
                                if (enable && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                                    ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
                                ) {
                                    ramadanNotifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                } else {
                                    viewModel.setRamadanNotifEnabled(enable, context)
                                }
                            },
                            modifier = Modifier.testTag("ramadan_notifications_switch")
                        )
                    }
                    OutlinedButton(
                        onClick = onOpenAdhanSettings,
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("more_open_adhan_settings_btn")
                    ) {
                        Icon(Icons.Filled.Notifications, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(if (isAr) "إعدادات الأذان والتنبيهات (دون إنترنت)" else "Adhan Settings (Offline)")
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedButton(
                            onClick = onOpenNotificationCenter,
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("more_open_notif_center_btn")
                        ) {
                            Text(if (isAr) "مركز الإشعارات" else "Inbox", maxLines = 1)
                            if (unreadNotifCount > 0) {
                                Spacer(Modifier.width(4.dp))
                                Badge { Text("$unreadNotifCount") }
                            }
                        }
                        OutlinedButton(
                            onClick = onOpenNotificationSettings,
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("more_open_notif_settings_btn")
                        ) {
                            Text(if (isAr) "إدارة التنبيهات" else "Manage Alerts", maxLines = 1)
                        }
                    }
                    OutlinedButton(
                        onClick = onOpenDiagnostics,
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("more_open_diagnostics_btn")
                    ) {
                        Icon(Icons.Filled.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp), tint = MaterialTheme.colorScheme.primary)
                        Spacer(Modifier.width(8.dp))
                        Text(if (isAr) "تشخيص الوقت ومواقيت الصلاة والأذان" else "Time, Prayer & Adhan Diagnostics")
                    }
                }
            }

            // 4. الصوت والتلاوات (Audio & Recitations)
            item(key = "settings_4_audio") {
                val defaultQLabel = if (isAr) downloadSettings.defaultQuality.labelAr else downloadSettings.defaultQuality.labelEn
                NoorSettingsSectionCard(
                    icon = Icons.Filled.Headphones,
                    title = if (isAr) "الصوت والتلاوات" else "Audio & Recitations",
                    subtitle = if (isAr) "الجودة الافتراضية: $defaultQLabel • الورد والحفظ" else "Default quality: $defaultQLabel",
                    expanded = expandedSection == "audio",
                    onToggleExpand = { toggleSection("audio") },
                    headerTag = "settings_section_audio"
                ) {
                    Text("${strings.dailyGoal}: ${profile.dailyGoalPages} ${strings.pageLabel}", style = MaterialTheme.typography.labelLarge)
                    Slider(
                        value = profile.dailyGoalPages.toFloat(),
                        onValueChange = { viewModel.updateDailyGoal(it.toInt()) },
                        valueRange = 1f..30f
                    )
                    Text(
                        text = if (isAr) "هدف الحفظ الأسبوعي: $weeklyHifzGoal صفحات" else "Weekly Hifz Goal: $weeklyHifzGoal pages",
                        style = MaterialTheme.typography.labelLarge
                    )
                    Slider(
                        value = weeklyHifzGoal.toFloat(),
                        onValueChange = { viewModel.updateWeeklyHifzGoal(it.toInt()) },
                        valueRange = 1f..30f,
                        modifier = Modifier.testTag("weekly_hifz_slider")
                    )
                    if (isVisible(AppFeatureKey.DOWNLOADS)) {
                        Text(
                            text = if (isAr) "جودة التنزيل الافتراضية الحالية: $defaultQLabel (يمكنك تعديلها داخل مدير التنزيلات)"
                            else "Current default download quality: $defaultQLabel (editable in Download Manager)",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            // 5. المظهر والثيمات (Appearance & Themes)
            item(key = "settings_5_appearance") {
                val activeSeasonName = if (isAr) activeSeasonResolved.season.nameAr else activeSeasonResolved.season.nameEn
                NoorSettingsSectionCard(
                    icon = Icons.Filled.DarkMode,
                    title = if (isAr) "المظهر والثيمات" else "Appearance & Themes",
                    subtitle = activeSeasonName,
                    expanded = expandedSection == "appearance",
                    onToggleExpand = { toggleSection("appearance") },
                    headerTag = "settings_section_appearance"
                ) {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f),
                        border = BorderStroke(1.2.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.65f)),
                        onClick = onOpenCustomizeInterface,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 60.dp)
                            .testTag("settings_open_customize_btn")
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            NoorIconBadge(
                                icon = Icons.Filled.Palette,
                                size = 40.dp,
                                iconSize = 22.dp,
                                shapeCorner = 12.dp,
                                containerColor = MaterialTheme.colorScheme.primary,
                                tint = MaterialTheme.colorScheme.onPrimary
                            )
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = if (isAr) "تخصيص واجهتي الكامل" else "Customize My Interface",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                                Text(
                                    text = if (isAr) "القوالب الجاهزة، ترتيب البطاقات بالسحب والإفلات، الألوان، الخطوط، والخلفيات"
                                    else "Presets, drag-and-drop tiles, palettes, fonts & backgrounds",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f)
                                )
                            }
                        }
                    }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
                    Text(
                        text = when (userAppearanceMode) {
                            UserAppearanceMode.MANUAL_THEME ->
                                if (isAr) "تم تثبيت الثيم يدوياً — لن تتغير الألوان تلقائياً حتى تعود للوضع التلقائي"
                                else "Manual theme pinned"
                            UserAppearanceMode.AUTO_SEASONAL ->
                                if (isAr) "يتبدّل تلقائياً حسب المناسبات الإسلامية وتوجيهات الإدارة"
                                else "Automatically adapts to Islamic seasons"
                            UserAppearanceMode.LIGHT -> if (isAr) "الوضع الفاتح الثابت" else "Fixed Light Mode"
                            UserAppearanceMode.DARK -> if (isAr) "الوضع الداكن الثابت" else "Fixed Dark Mode"
                            else -> if (isAr) "يتبع إعدادات الإضاءة على الهاتف" else "Follows system setting"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    val appearanceModes = listOf(
                        UserAppearanceMode.AUTO_SEASONAL to (if (isAr) "تلقائي حسب المناسبات" else "Auto Seasonal"),
                        UserAppearanceMode.MANUAL_THEME to (if (isAr) "اختيار ثيم يدوي" else "Choose Theme"),
                        UserAppearanceMode.LIGHT to strings.themeLight,
                        UserAppearanceMode.DARK to strings.themeDark,
                        UserAppearanceMode.SYSTEM to strings.themeSystem
                    )
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        appearanceModes.forEach { (mode, label) ->
                            FilterChip(
                                selected = userAppearanceMode == mode,
                                onClick = {
                                    if (mode == UserAppearanceMode.MANUAL_THEME) {
                                        val pickKey = userManualSeasonKey.ifBlank { activeSeasonResolved.season.seasonKey }
                                        viewModel.updateUserAppearanceMode(mode, pickKey)
                                    } else {
                                        viewModel.updateUserAppearanceMode(mode)
                                    }
                                },
                                label = { Text(label, maxLines = 1) },
                                modifier = Modifier.testTag("theme_$mode")
                            )
                        }
                    }
                    if (userAppearanceMode == UserAppearanceMode.MANUAL_THEME) {
                        val remoteList = (seasonsUi as? UiState.Success)?.data.orEmpty()
                        val pickableThemes = remember(remoteList, userManualSeasonKey) {
                            val merged = IslamicSeasonResolver.mergeWithPresets(remoteList)
                                .filter { it.enabled || it.seasonKey == userManualSeasonKey }
                            val orderedKeys = listOf(
                                "default",
                                "emerald_gold",
                                "ramadan",
                                "eid_fitr",
                                "eid_adha",
                                "hajj",
                                "arafah",
                                "winter",
                                "summer",
                                "night_serenity",
                                "daylight",
                                "calm_reading"
                            )
                            val all = (listOf(IslamicSeasonPresets.defaultSeason) + merged).distinctBy { it.seasonKey }
                            all.sortedBy { item ->
                                val idx = orderedKeys.indexOf(item.seasonKey)
                                if (idx >= 0) idx else orderedKeys.size + 1
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            pickableThemes.forEach { themeItem ->
                                val isSelected = userManualSeasonKey.ifBlank { activeSeasonResolved.season.seasonKey } == themeItem.seasonKey
                                val pColor = parseSeasonColor(themeItem.primaryHex, MaterialTheme.colorScheme.primary)
                                val sColor = parseSeasonColor(themeItem.secondaryHex, MaterialTheme.colorScheme.secondary)
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = if (isSelected) pColor.copy(alpha = 0.14f) else MaterialTheme.colorScheme.surfaceContainerLow,
                                    border = BorderStroke(
                                        width = if (isSelected) 1.6.dp else 1.dp,
                                        color = if (isSelected) pColor else MaterialTheme.colorScheme.outlineVariant
                                    ),
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .clickable {
                                            viewModel.updateUserAppearanceMode(
                                                UserAppearanceMode.MANUAL_THEME,
                                                themeItem.seasonKey
                                            )
                                        }
                                        .testTag("user_manual_theme_${themeItem.seasonKey}")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(start = 10.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Box(Modifier.size(14.dp).clip(CircleShape).background(pColor))
                                        Box(Modifier.size(10.dp).clip(CircleShape).background(sColor))
                                        Text(
                                            text = if (isAr) themeItem.nameAr else themeItem.nameEn,
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                            maxLines = 1
                                        )
                                        if (isSelected) {
                                            Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = pColor, modifier = Modifier.size(15.dp))
                                        }
                                        androidx.compose.material3.IconButton(
                                            onClick = { previewThemeItem = themeItem },
                                            modifier = Modifier.testTag("user_preview_theme_${themeItem.seasonKey}")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.Visibility,
                                                contentDescription = if (isAr) "معاينة الثيم" else "Preview theme",
                                                tint = pColor,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Independent Light / Dark / System / Follow polarity selector (keeps pinned theme!)
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
                    Text(
                        text = if (isAr) "الإضاءة (فاتح / داكن) مع الحفاظ على الثيم المختار" else "Brightness polarity (preserves selected theme)",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    val polarityOptions = listOf(
                        UserAppearanceMode.POLARITY_FOLLOW to (if (isAr) "تلقائي الثيم" else "Theme Default"),
                        UserAppearanceMode.POLARITY_LIGHT to strings.themeLight,
                        UserAppearanceMode.POLARITY_DARK to strings.themeDark,
                        UserAppearanceMode.POLARITY_SYSTEM to strings.themeSystem
                    )
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        polarityOptions.forEach { (pol, label) ->
                            FilterChip(
                                selected = userThemePolarity == pol,
                                onClick = { viewModel.updateUserThemePolarity(pol) },
                                label = { Text(label, maxLines = 1) },
                                modifier = Modifier.testTag("theme_polarity_$pol")
                            )
                        }
                    }

                    if (!isGuest) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                Icon(Icons.Filled.CloudDone, contentDescription = null, modifier = Modifier.size(18.dp), tint = MaterialTheme.colorScheme.primary)
                                Spacer(Modifier.width(8.dp))
                                Column {
                                    Text(if (isAr) "مزامنة الثيم مع حسابي سحابياً" else "Sync theme with my account", style = MaterialTheme.typography.bodyMedium)
                                    Text(
                                        text = if (isAr) "اختياري — يُحفظ محلياً دائماً ويعمل بدون إنترنت" else "Optional — always saved locally offline",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            Switch(
                                checked = cloudThemeSyncEnabled,
                                onCheckedChange = { viewModel.setCloudThemeSyncEnabled(it) },
                                modifier = Modifier.testTag("sync_theme_to_cloud_switch")
                            )
                        }
                    }

                    // Adjustable UI Font Size (Senior & Low-Vision Accessibility)
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
                    val fontPercent = (uiFontScale * 100f).toInt()
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (isAr) "حجم خط التطبيق (مريح لكبار السن)" else "App Font Size (Accessibility)",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = MaterialTheme.colorScheme.primaryContainer
                        ) {
                            Text(
                                text = "$fontPercent%",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.ExtraBold,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }
                    Slider(
                        value = uiFontScale,
                        onValueChange = { viewModel.updateUiFontScale(it) },
                        valueRange = 0.90f..1.35f,
                        steps = 8,
                        modifier = Modifier.testTag("ui_font_scale_slider")
                    )
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        listOf(
                            0.95f to (if (isAr) "مضغوط" else "Compact"),
                            1.00f to (if (isAr) "عادي" else "Standard"),
                            1.15f to (if (isAr) "كبير" else "Large"),
                            1.30f to (if (isAr) "كبير جداً" else "XL")
                        ).forEach { (scale, label) ->
                            FilterChip(
                                selected = kotlin.math.abs(uiFontScale - scale) < 0.03f,
                                onClick = { viewModel.updateUiFontScale(scale) },
                                label = { Text(label, fontWeight = FontWeight.Bold) },
                                modifier = Modifier.testTag("font_scale_preset_${(scale * 100).toInt()}")
                            )
                        }
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            Icon(Icons.Filled.NightlightRound, contentDescription = null, modifier = Modifier.size(20.dp), tint = MaterialTheme.colorScheme.secondary)
                            Spacer(Modifier.width(8.dp))
                            Text(if (isAr) "إظهار عداد رمضان في الرئيسية" else "Show Ramadan Countdown", style = MaterialTheme.typography.bodyMedium)
                        }
                        Switch(
                            checked = showRamadanCountdown,
                            onCheckedChange = { viewModel.setShowRamadanCountdown(it) },
                            modifier = Modifier.testTag("show_ramadan_countdown_switch")
                        )
                    }
                }
                previewThemeItem?.let { item ->
                    val allList = (seasonsUi as? UiState.Success)?.data.orEmpty()
                    SeasonQuickPreviewSheet(
                        season = item,
                        allSeasons = allList,
                        isArabic = isAr,
                        isUserPreview = true,
                        onDismiss = { previewThemeItem = null },
                        onPublishNow = {
                            viewModel.updateUserAppearanceMode(UserAppearanceMode.MANUAL_THEME, item.seasonKey)
                            previewThemeItem = null
                        }
                    )
                }
            }

            // 6. اللغة (Language & Time Format)
            item(key = "settings_6_language") {
                val activeLangLabel = when (profile.language) {
                    "en" -> "English"
                    "fr" -> "Français"
                    "tr" -> "Türkçe"
                    "ur" -> "اردو"
                    "id" -> "Indonesia"
                    else -> "العربية (RTL)"
                }
                NoorSettingsSectionCard(
                    icon = Icons.Filled.Language,
                    title = if (isAr) "اللغة" else "Language",
                    subtitle = "$activeLangLabel • ${TimeDateFormatter.sampleTime(use24Hour = use24Hour, isArabic = isAr)}",
                    expanded = expandedSection == "language",
                    onToggleExpand = { toggleSection("language") },
                    headerTag = "settings_section_language"
                ) {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        listOf(
                            "ar" to "العربية (RTL)",
                            "en" to "English",
                            "fr" to "Français",
                            "tr" to "Türkçe",
                            "ur" to "اردو (RTL)",
                            "id" to "Indonesia"
                        ).forEach { (code, label) ->
                            FilterChip(
                                selected = profile.language == code,
                                onClick = { viewModel.updateLanguage(code, context) },
                                label = { Text(label) },
                                modifier = Modifier.testTag("lang_$code")
                            )
                        }
                    }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Filled.AccessTime, contentDescription = null, modifier = Modifier.size(18.dp), tint = MaterialTheme.colorScheme.primary)
                            Text(if (isAr) "تنسيق الوقت" else "Time Format", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                        }
                        Text(
                            text = TimeDateFormatter.sampleTime(use24Hour = use24Hour, isArabic = isAr),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.testTag("time_format_preview_text")
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = !use24Hour,
                            onClick = { viewModel.updateTimeFormatPreference(TimeFormatPreference.HOUR_12, context) },
                            label = { Text(if (isAr) "12 ساعة" else "12-hour") },
                            modifier = Modifier.testTag("time_format_12h")
                        )
                        FilterChip(
                            selected = use24Hour,
                            onClick = { viewModel.updateTimeFormatPreference(TimeFormatPreference.HOUR_24, context) },
                            label = { Text(if (isAr) "24 ساعة" else "24-hour") },
                            modifier = Modifier.testTag("time_format_24h")
                        )
                        FilterChip(
                            selected = timeFormatPref == TimeFormatPreference.SYSTEM,
                            onClick = { viewModel.updateTimeFormatPreference(TimeFormatPreference.SYSTEM, context) },
                            label = { Text(if (isAr) "تلقائي" else "Auto") },
                            modifier = Modifier.testTag("time_format_system")
                        )
                    }
                }
            }

            // 7. التنزيلات والتخزين (Downloads & Storage)
            item(key = "settings_7_storage") {
                val usedLabel = AudioUrlResolver.formatBytes(downloadState.totalStorageBytes)
                NoorSettingsSectionCard(
                    icon = Icons.Filled.Storage,
                    title = if (isAr) "التنزيلات والتخزين" else "Downloads & Storage",
                    subtitle = if (isAr) "المساحة المستخدمة: $usedLabel • السور المحفوظة: $cachedSurahCount/114"
                    else "Used: $usedLabel • Cached surahs: $cachedSurahCount/114",
                    expanded = expandedSection == "storage",
                    onToggleExpand = { toggleSection("storage") },
                    headerTag = "settings_section_storage"
                ) {
                    if (isVisible(AppFeatureKey.DOWNLOADS)) {
                        Button(
                            onClick = onOpenDownloadManager,
                            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("more_open_download_manager_btn")
                        ) {
                            Icon(Icons.Filled.CloudDownload, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(if (isAr) "فتح مدير التنزيلات المركزي" else "Open Download Manager")
                        }
                    }
                    Text(
                        text = if (isAr) "السور المحفوظة للقراءة دون إنترنت: $cachedSurahCount / 114"
                        else "Offline Cached Surahs: $cachedSurahCount / 114",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.testTag("offline_cached_surah_count")
                    )
                    Text(
                        text = if (isAr) "مصحف المدينة المنورة: ١١٤ سورة • ٦٢٣٦ آية (نص عثماني موثق)"
                        else "Madinah Mushaf: 114 Surahs • 6,236 Ayahs (Verified Uthmani text)",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(strings.authenticSourceNote, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }

            // 8. الخصوصية (Privacy)
            item(key = "settings_8_privacy") {
                NoorSettingsSectionCard(
                    icon = Icons.Filled.PrivacyTip,
                    title = if (isAr) "الخصوصية" else "Privacy",
                    subtitle = if (isAr) "بياناتك محمية ولا نجمع معلومات شخصية حساسة" else "Anonymous stats & privacy controls",
                    expanded = expandedSection == "privacy",
                    onToggleExpand = { toggleSection("privacy") },
                    headerTag = "settings_section_privacy",
                    modifier = Modifier.testTag("privacy_analytics_card")
                ) {
                    if (analyticsController != null) {
                        val consentEnabled by analyticsController.consentEnabled.collectAsStateWithLifecycle()
                        val pendingCount by analyticsController.pendingQueueCount.collectAsStateWithLifecycle()
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (isAr) "مشاركة إحصائيات استخدام مجهولة الهوية" else "Share anonymous usage stats",
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = if (isAr) "تساعدنا على تحسين أداء التطبيق" else "Helps improve app quality",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Switch(
                                checked = consentEnabled,
                                onCheckedChange = { analyticsController.setConsent(it) },
                                modifier = Modifier.testTag("privacy_analytics_consent_switch")
                            )
                        }
                        Text(
                            text = if (isAr) {
                                "• لا نجمع رقم الهاتف أو البريد أو IMEI أو الموقع الدقيق (GPS).\n" +
                                    "• نستخدم معرّف تثبيت عشوائي مؤقت (${analyticsController.installIdDisplay}).\n" +
                                    "• بيانات الزائر تبقى محلياً ($pendingCount) حتى اختيار تسجيل الدخول."
                            } else {
                                "• We never collect phone, email, IMEI, or precise GPS.\n" +
                                    "• Uses random install ID (${analyticsController.installIdDisplay}).\n" +
                                    "• Guest events stay local ($pendingCount)."
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        Text(
                            text = if (isAr) "لا يتم جمع بيانات شخصية حساسة؛ تعمل كافة القراءة والأذكار محلياً بأمان."
                            else "No sensitive personal data is collected; core features work privately offline.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            // 9. حول التطبيق (About App)
            item(key = "settings_9_about") {
                NoorSettingsSectionCard(
                    icon = Icons.Filled.Info,
                    title = if (isAr) "حول التطبيق" else "About App",
                    subtitle = if (isAr) "التحديثات والمشاركة والبلاغات والمعلومات" else "Updates, sharing, feedback & info",
                    expanded = expandedSection == "about",
                    onToggleExpand = { toggleSection("about") },
                    headerTag = "settings_section_about"
                ) {
                    OutlinedButton(
                        onClick = onOpenUpdates,
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("more_open_updates_btn")
                    ) {
                        Icon(Icons.Filled.SystemUpdate, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(if (isAr) "التحديثات ومشاركة التطبيق" else "Updates & Share App")
                    }
                    OutlinedButton(
                        onClick = onOpenReports,
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("more_open_reports_btn")
                    ) {
                        Icon(Icons.Filled.Feedback, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(if (isAr) "البلاغات والاقتراحات" else "Reports & Feedback")
                    }
                    OutlinedButton(
                        onClick = onOpenAbout,
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("more_open_about_btn")
                    ) {
                        Icon(Icons.Filled.Info, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(if (isAr) "معلومات حول نور الهجرين" else "About Noor Al-Hijrain")
                    }
                }
            }

            // Developer Credits Footer
            item(key = "more_footer") {
                DeveloperCreditsFooter(
                    isArabic = isAr,
                    compact = false,
                    onOpenAbout = onOpenAbout,
                    onShowToast = { viewModel.showToast(it) }
                )
            }
        }
    }

    // Khatmah 30-Juz Interactive Checklist Dialog
    if (showKhatmahDialog) {
        AlertDialog(
            onDismissRequest = { showKhatmahDialog = false },
            title = { Text(strings.khatmahTitle) },
            text = {
                LazyVerticalGrid(
                    columns = GridCells.Fixed(5),
                    modifier = Modifier.height(290.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    items((1..30).toList()) { juz ->
                        val checked = profile.khatmahCompletedJuz.contains(juz.toLong())
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (checked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerLow,
                            modifier = Modifier.heightIn(min = 48.dp).clickable { viewModel.toggleKhatmahJuz(juz) }
                        ) {
                            Column(
                                Modifier.padding(vertical = 10.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                if (checked) Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = MaterialTheme.colorScheme.onPrimary, modifier = Modifier.size(16.dp))
                                Text(
                                    text = if (isAr) juz.toArabicDigits() else juz.toString(),
                                    color = if (checked) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(onClick = { showKhatmahDialog = false }) { Text(strings.closeBtn) }
            }
        )
    }

    // Memorization Quiz Dialog
    if (quizUi.isOpen) {
        AlertDialog(
            onDismissRequest = { viewModel.closeQuiz() },
            title = { Text("${strings.quizTitle} • ${quizUi.surahNameAr}") },
            text = {
                when {
                    quizUi.isLoading -> Box(Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator()
                    }
                    quizUi.isFinished -> Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                        Text(strings.quizComplete, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = "${strings.scoreLabel}: ${quizUi.score} / ${quizUi.questions.size}",
                            style = MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    else -> {
                        val q = quizUi.questions.getOrNull(quizUi.currentIndex)
                        if (q != null) {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Text(
                                    text = if (isAr) "ما الآية التي تلي:" else "Which ayah follows:",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Surface(shape = RoundedCornerShape(12.dp), color = MaterialTheme.colorScheme.surfaceVariant) {
                                    Text(
                                        text = q.promptAyah,
                                        fontFamily = QuranFontFamily,
                                        fontSize = 18.sp,
                                        lineHeight = 32.sp,
                                        textAlign = TextAlign.Center,
                                        modifier = Modifier.padding(12.dp).fillMaxWidth()
                                    )
                                }
                                q.options.forEach { opt ->
                                    val chosen = quizUi.selectedOption != null
                                    val bg = when {
                                        chosen && opt == q.correctAnswer -> MaterialTheme.colorScheme.primaryContainer
                                        chosen && opt == quizUi.selectedOption && opt != q.correctAnswer -> MaterialTheme.colorScheme.errorContainer
                                        else -> MaterialTheme.colorScheme.surfaceContainerLow
                                    }
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = bg,
                                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).clickable { viewModel.selectQuizOption(opt) }
                                    ) {
                                        Text(opt, fontFamily = QuranFontFamily, fontSize = 16.sp, lineHeight = 28.sp, modifier = Modifier.padding(10.dp))
                                    }
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                when {
                    quizUi.isFinished -> Button(onClick = { viewModel.closeQuiz() }) { Text(strings.closeBtn) }
                    quizUi.selectedOption != null -> Button(onClick = { viewModel.nextQuizQuestion() }) { Text(strings.nextQuestion) }
                    else -> TextButton(onClick = { viewModel.closeQuiz() }) { Text(strings.cancelBtn) }
                }
            }
        )
    }

    if (showLinkedDevicesDialog && !isGuest) {
        val devices = (linkedDevicesUi as? UiState.Success)?.data.orEmpty()
        var removingId by remember { mutableStateOf<String?>(null) }
        AlertDialog(
            onDismissRequest = { if (removingId == null) showLinkedDevicesDialog = false },
            modifier = Modifier.testTag("linked_devices_dialog"),
            title = { Text(if (isAr) "الأجهزة المرتبطة بحسابك" else "Linked Devices", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (devices.isEmpty()) {
                        Text(
                            if (isAr) "لا توجد أجهزة مسجلة حالياً." else "No linked devices recorded yet.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        devices.forEach { dev ->
                            val isCurrent = dev.deviceId == currentDeviceId
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerLow,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = dev.deviceName.ifBlank { "Android Device" } +
                                                if (isCurrent) (if (isAr) " (هذا الجهاز)" else " (This device)") else "",
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                        Text(
                                            text = "${dev.platform.uppercase()} • v${dev.appVersion}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    if (!isCurrent) {
                                        TextButton(
                                            enabled = removingId == null,
                                            onClick = {
                                                removingId = dev.deviceId
                                                viewModel.removeLinkedDevice(dev.deviceId) { _, msg ->
                                                    removingId = null
                                                    viewModel.showToast(msg)
                                                }
                                            },
                                            modifier = Modifier.testTag("remove_device_${dev.deviceId}")
                                        ) {
                                            if (removingId == dev.deviceId) {
                                                CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                                            } else {
                                                Text(if (isAr) "فصل" else "Remove", color = MaterialTheme.colorScheme.error)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(onClick = { showLinkedDevicesDialog = false }) { Text(strings.closeBtn) }
            }
        )
    }
}

@Composable
private fun StatBadge(value: String, label: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
