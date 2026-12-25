package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Preview
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material.icons.filled.Reorder
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.PrimaryScrollableTabRow
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.Mp3QuranRadioApi
import com.example.data.VisitorAnalyticsController
import com.example.model.AdminSection
import com.example.model.AudioFormat
import com.example.model.AudioQualityResolver
import com.example.model.AudioUrlResolver
import com.example.model.DownloadStatsStore
import com.example.model.RadioHealthStatus
import com.example.ui.admin.AdminActionButton
import com.example.ui.admin.AdminAdhanManagerSection
import com.example.ui.admin.AdminAppSettingsSection
import com.example.ui.admin.AdminAudioDiagnosticsSection
import com.example.ui.admin.AdminAuditLogSection
import com.example.ui.admin.AdminBadgeTone
import com.example.ui.admin.AdminButtonAuditReportSection
import com.example.ui.admin.AdminColors
import com.example.ui.admin.AdminConfirmDeleteDialog
import com.example.ui.admin.AdminDownloadsManagerSection
import com.example.ui.admin.AdminEmptyStateCard
import com.example.ui.admin.AdminEncyclopediaSection
import com.example.ui.admin.AdminExecutiveHubOverview
import com.example.ui.admin.AdminFeatureVisibilitySection
import com.example.ui.admin.AdminFeedbackBanner
import com.example.ui.admin.AdminFeedbackMessage
import com.example.ui.admin.AdminFeedbackType
import com.example.ui.admin.AdminGoldDivider
import com.example.ui.admin.AdminBrandLogoSection
import com.example.ui.admin.AdminHomeLayoutSection
import com.example.ui.admin.AdminHomeTickerSection
import com.example.ui.admin.AdminHubCategories
import com.example.ui.admin.AdminIslamicCalendarSection
import com.example.ui.admin.AdminKpiCard
import com.example.ui.admin.AdminMushafManagerSection
import com.example.ui.admin.AdminNotificationsSection
import com.example.ui.admin.AdminOutlinedActionButton
import com.example.ui.admin.AdminPermissionsAndUsersSection
import com.example.ui.admin.AdminPrayerSettingsSection
import com.example.ui.admin.AdminRadioManagerSection
import com.example.ui.admin.AdminRamadanCountdownSection
import com.example.ui.admin.AdminRamadanImsakiyahSection
import com.example.ui.admin.AdminReportsSection
import com.example.ui.admin.AdminSearchFilterSortBar
import com.example.ui.admin.AdminSectionCard
import com.example.ui.admin.AdminStatusBadge
import com.example.ui.admin.AdminTableHeaderBar
import com.example.ui.admin.AdminTheme
import com.example.ui.admin.AdminToolbarHeader
import com.example.ui.admin.AdminUpdatesManagerSection
import com.example.ui.admin.AdminVisitorAnalyticsSection
import com.example.ui.admin.AdminWeatherManagerSection
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch

private sealed class AdminActiveRoute {
    data object Overview : AdminActiveRoute()
    data class Section(val section: AdminSection) : AdminActiveRoute()
    data object DownloadsCenter : AdminActiveRoute()
    data object AppSettings : AdminActiveRoute()
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminDashboardScreen(
    viewModel: MainViewModel,
    radioController: OfflineRadioController? = null,
    analyticsController: VisitorAnalyticsController? = null,
    homeLayoutController: com.example.data.HomeLayoutController? = null,
    onBack: () -> Unit
) {
    if (viewModel.isGuest || !viewModel.currentProfile().hasAdminAccess) {
        LaunchedEffect(Unit) { onBack() }
        return
    }

    // Dedicated isolated AdminTheme — completely decoupled from visitor/user app ThemeData!
    AdminTheme {
        val strings = appStrings()
        val isAr = strings.isArabic
        val profile = viewModel.currentProfile()
        val configUi by viewModel.appConfigState.collectAsStateWithLifecycle()
        val config = (configUi as? UiState.Success)?.data
        val latestUndoable by viewModel.latestUndoableLog.collectAsStateWithLifecycle()
        val adminLogsUi by viewModel.adminLogsState.collectAsStateWithLifecycle()
        val recentLogs = (adminLogsUi as? UiState.Success)?.data.orEmpty()
        val currentMember by viewModel.currentAdminMember.collectAsStateWithLifecycle()
        val use24Hour by viewModel.use24HourFlow.collectAsStateWithLifecycle()
        val isBootstrap = viewModel.isBootstrapAdmin

        val visibleSections = remember(currentMember, isBootstrap) {
            AdminSection.entries.filter { sec ->
                if (isBootstrap) true
                else if (currentMember != null) currentMember!!.canAccess(sec, isBootstrapAdmin = false)
                else viewModel.canAccessSection(sec)
            }
        }

        val canAccessAppSettings = isBootstrap ||
            AdminSection.PRAYER_SETTINGS in visibleSections ||
            AdminSection.USERS in visibleSections ||
            AdminSection.THEMES in visibleSections
        val canAccessDownloads = isBootstrap ||
            AdminSection.AUDIO_DIAGNOSTICS in visibleSections ||
            AdminSection.RECITERS in visibleSections

        val remoteRecitersUi by viewModel.remoteRecitersState.collectAsStateWithLifecycle()
        val reciterCount = (remoteRecitersUi as? UiState.Success)?.data?.size ?: 0
        val radioStations by (radioController?.stations ?: MutableStateFlow(emptyList())).collectAsStateWithLifecycle()
        val allReports by viewModel.encyclopedia.allReportsAdmin.collectAsStateWithLifecycle()
        val openReportsCount = allReports.count { it.status == "open" || it.status == "new" }
        val adminUsers by viewModel.adminUsers.collectAsStateWithLifecycle()
        val downloadStats by DownloadStatsStore.stats.collectAsStateWithLifecycle()

        var activeRoute by remember { mutableStateOf<AdminActiveRoute>(AdminActiveRoute.Overview) }
        var isSidebarCollapsed by remember { mutableStateOf(false) }
        var isReorderSidebarMode by remember { mutableStateOf(false) }
        var categoryOrder by remember {
            mutableStateOf(AdminHubCategories.all.map { it.key })
        }
        var showQuickUndoDialog by remember { mutableStateOf(false) }
        var showNotificationsSheet by remember { mutableStateOf(false) }
        var showProfileMenu by remember { mutableStateOf(false) }
        var showExitConfirm by remember { mutableStateOf(false) }

        val drawerState = rememberDrawerState(DrawerValue.Closed)
        val scope = rememberCoroutineScope()

        LaunchedEffect(visibleSections) {
            val cur = activeRoute
            if (cur is AdminActiveRoute.Section && cur.section !in visibleSections) {
                activeRoute = AdminActiveRoute.Overview
            }
        }

        LaunchedEffect(Unit) {
            if (isBootstrap || currentMember?.canAccess(AdminSection.USERS, false) == true) {
                viewModel.loadAdminUsers()
            }
        }

        BackHandler {
            if (activeRoute != AdminActiveRoute.Overview) activeRoute = AdminActiveRoute.Overview
            else onBack()
        }

        fun moveCategory(key: String, delta: Int) {
            val list = categoryOrder.toMutableList()
            val idx = list.indexOf(key)
            val target = (idx + delta).coerceIn(0, list.lastIndex)
            if (idx >= 0 && idx != target) {
                val item = list.removeAt(idx)
                list.add(target, item)
                categoryOrder = list
            }
        }

        val currentTitle = when (val r = activeRoute) {
            AdminActiveRoute.Overview -> if (isAr) "لوحة التحكم التنفيذية" else "Executive Admin Hub"
            is AdminActiveRoute.Section -> AdminHubCategories.displayTitle(r.section, isAr)
            AdminActiveRoute.DownloadsCenter -> if (isAr) "إدارة التنزيلات" else "Downloads Manager"
            AdminActiveRoute.AppSettings -> if (isAr) "إعدادات التطبيق" else "App Settings"
        }

        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .background(AdminColors.Canvas)
        ) {
            val isWide = maxWidth >= 840.dp

            val contentScaffold: @Composable () -> Unit = {
                Scaffold(
                    modifier = Modifier.safeDrawingPadding(),
                    containerColor = AdminColors.Canvas,
                    topBar = {
                        AdminExecutiveTopBar(
                            isAr = isAr,
                            isWide = isWide,
                            isSidebarCollapsed = isSidebarCollapsed,
                            title = currentTitle,
                            configVersion = config?.globalConfigVersion ?: 1L,
                            openReportsCount = openReportsCount,
                            canUndo = latestUndoable != null,
                            adminName = profile.displayName.ifBlank { profile.email.substringBefore("@") },
                            adminEmail = profile.email,
                            isBootstrapAdmin = isBootstrap,
                            allowedSectionsCount = visibleSections.size,
                            showProfileMenu = showProfileMenu,
                            onToggleProfileMenu = { showProfileMenu = it },
                            onToggleSidebarOrDrawer = {
                                if (isWide) isSidebarCollapsed = !isSidebarCollapsed
                                else scope.launch { drawerState.open() }
                            },
                            onBackOrHome = {
                                if (activeRoute != AdminActiveRoute.Overview) activeRoute = AdminActiveRoute.Overview
                                else onBack()
                            },
                            onOpenUndo = { showQuickUndoDialog = true },
                            onOpenNotifications = { showNotificationsSheet = true },
                            onOpenAppSettings = if (canAccessAppSettings) {
                                { showProfileMenu = false; activeRoute = AdminActiveRoute.AppSettings }
                            } else null,
                            onExitAdmin = {
                                showProfileMenu = false
                                showExitConfirm = true
                            }
                        )
                    }
                ) { padding ->
                    if (visibleSections.isEmpty()) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(padding)
                                .padding(24.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            AdminEmptyStateCard(
                                icon = Icons.Filled.Lock,
                                title = if (isAr) "لا تملك صلاحيات لأي قسم في لوحة الإدارة" else "No section permissions",
                                subtitle = if (isAr) "تواصل مع المدير الرئيسي لتفعيل صلاحيات الأقسام المطلوبة." else "Contact primary admin."
                            )
                        }
                        return@Scaffold
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(padding)
                    ) {
                        if (isWide) {
                            AdminLuxurySidebar(
                                isAr = isAr,
                                collapsed = isSidebarCollapsed,
                                visibleSections = visibleSections,
                                categoryOrder = categoryOrder,
                                isReorderMode = isReorderSidebarMode,
                                canReorderSidebar = isBootstrap,
                                canAccessDownloads = canAccessDownloads,
                                canAccessAppSettings = canAccessAppSettings,
                                activeRoute = activeRoute,
                                openReportsCount = openReportsCount,
                                onToggleCollapse = { isSidebarCollapsed = !isSidebarCollapsed },
                                onToggleReorder = { isReorderSidebarMode = !isReorderSidebarMode },
                                onMoveCategory = ::moveCategory,
                                onSelectRoute = { activeRoute = it },
                                onExitAdmin = onBack,
                                modifier = Modifier
                                    .width(if (isSidebarCollapsed) 80.dp else 288.dp)
                                    .fillMaxHeight()
                                    .animateContentSize()
                            )
                        }

                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .background(AdminColors.Canvas)
                        ) {
                            when (val route = activeRoute) {
                                AdminActiveRoute.Overview -> {
                                    AdminExecutiveHubOverview(
                                        modifier = Modifier.fillMaxSize(),
                                        isAr = isAr,
                                        configVersion = config?.globalConfigVersion ?: 1L,
                                        reciterCount = reciterCount,
                                        radioCount = radioStations.size,
                                        openReportsCount = openReportsCount,
                                        visibleSections = visibleSections,
                                        adminName = profile.displayName.ifBlank { profile.email.substringBefore("@") },
                                        isBootstrapAdmin = isBootstrap,
                                        usersCount = adminUsers.size,
                                        downloadsCount = downloadStats.totalDownloads,
                                        maintenanceEnabled = config?.maintenanceMode ?: false,
                                        recentLogs = recentLogs,
                                        categoriesOrder = categoryOrder,
                                        onSelectSection = { activeRoute = AdminActiveRoute.Section(it) },
                                        onOpenDownloadsCenter = if (canAccessDownloads) {
                                            { activeRoute = AdminActiveRoute.DownloadsCenter }
                                        } else null,
                                        onOpenAppSettings = if (canAccessAppSettings) {
                                            { activeRoute = AdminActiveRoute.AppSettings }
                                        } else null
                                    )
                                }
                                AdminActiveRoute.DownloadsCenter -> {
                                    AdminDownloadsManagerSection(
                                        viewModel = viewModel,
                                        radioController = radioController,
                                        isAr = isAr
                                    )
                                }
                                AdminActiveRoute.AppSettings -> {
                                    AdminAppSettingsSection(
                                        viewModel = viewModel,
                                        isAr = isAr
                                    )
                                }
                                is AdminActiveRoute.Section -> {
                                    val currentSection = route.section
                                    val categoryOfActive = AdminHubCategories.all.firstOrNull { currentSection in it.sections }
                                    val siblings = remember(categoryOfActive, visibleSections) {
                                        categoryOfActive?.sections?.filter { it in visibleSections }.orEmpty()
                                    }
                                    Column(modifier = Modifier.fillMaxSize()) {
                                        if (!isWide && siblings.size > 1) {
                                            PrimaryScrollableTabRow(
                                                selectedTabIndex = siblings.indexOf(currentSection).coerceAtLeast(0),
                                                containerColor = AdminColors.SurfaceCard,
                                                contentColor = AdminColors.EmeraldPrimary,
                                                edgePadding = 12.dp
                                            ) {
                                                siblings.forEach { sec ->
                                                    Tab(
                                                        selected = sec == currentSection,
                                                        onClick = { activeRoute = AdminActiveRoute.Section(sec) },
                                                        text = {
                                                            Text(
                                                                text = AdminHubCategories.displayTitle(sec, isAr),
                                                                style = MaterialTheme.typography.labelMedium,
                                                                maxLines = 1,
                                                                fontWeight = if (sec == currentSection) FontWeight.ExtraBold else FontWeight.Medium
                                                            )
                                                        },
                                                        modifier = Modifier
                                                            .heightIn(min = 50.dp)
                                                            .testTag("admin_tab_${sec.key}")
                                                    )
                                                }
                                            }
                                            AdminGoldDivider()
                                        }

                                        when (currentSection) {
                                            AdminSection.ANALYTICS -> if (analyticsController != null) AdminVisitorAnalyticsSection(
                                                viewModel = viewModel,
                                                analyticsController = analyticsController
                                            )
                                            AdminSection.THEMES -> IslamicSeasonsManagerSection(viewModel = viewModel)
                                            AdminSection.ISLAMIC_CALENDAR -> AdminIslamicCalendarSection(viewModel = viewModel)
                                            AdminSection.CITIES -> CitiesManagerSection(viewModel = viewModel)
                                            AdminSection.PRAYER_SETTINGS -> AdminPrayerSettingsSection(viewModel = viewModel)
                                            AdminSection.RAMADAN_COUNTDOWN -> AdminRamadanCountdownSection(viewModel = viewModel)
                                            AdminSection.RAMADAN_IMSAKIYAH -> AdminRamadanImsakiyahSection(viewModel = viewModel)
                                            AdminSection.ADHAN_MANAGER -> AdminAdhanManagerSection(viewModel = viewModel)
                                            AdminSection.NOTIFICATIONS -> AdminNotificationsSection(viewModel = viewModel)
                                            AdminSection.RECITERS -> AdminRecitersSection(viewModel = viewModel, isWide = isWide)
                                            AdminSection.MUSHAF -> AdminMushafManagerSection(viewModel = viewModel)
                                            AdminSection.RADIO -> if (radioController != null) AdminRadioManagerSection(radioController, use24Hour = use24Hour)
                                            AdminSection.AUDIO_DIAGNOSTICS -> AdminDownloadsManagerSection(
                                                viewModel = viewModel,
                                                radioController = radioController,
                                                isAr = isAr
                                            )
                                            AdminSection.WEATHER -> AdminWeatherManagerSection(viewModel = viewModel)
                                            AdminSection.APP_UPDATES -> AdminUpdatesManagerSection(viewModel = viewModel)
                                            AdminSection.ENCYCLOPEDIA -> AdminEncyclopediaSection(viewModel = viewModel)
                                            AdminSection.REPORTS -> AdminReportsSection(viewModel = viewModel)
                                            AdminSection.USERS -> AdminPermissionsAndUsersSection(viewModel = viewModel)
                                            AdminSection.AUDIT -> AdminAuditLogSection(viewModel = viewModel)
                                            AdminSection.FEATURE_FLAGS -> AdminFeatureVisibilitySection(viewModel = viewModel)
                                            AdminSection.HOME_LAYOUT -> AdminHomeLayoutSection(
                                                controller = homeLayoutController,
                                                isAr = isAr,
                                                onToast = { viewModel.showToast(it) }
                                            )
                                            AdminSection.HOME_TICKER -> AdminHomeTickerSection(
                                                viewModel = viewModel,
                                                isAr = isAr
                                            )
                                            AdminSection.BRAND_LOGO -> AdminBrandLogoSection(
                                                viewModel = viewModel,
                                                isAr = isAr
                                            )
                                            AdminSection.AUDIT_REPORT -> AdminButtonAuditReportSection()
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            if (isWide) {
                contentScaffold()
            } else {
                ModalNavigationDrawer(
                    drawerState = drawerState,
                    drawerContent = {
                        ModalDrawerSheet(
                            drawerContainerColor = AdminColors.SidebarDeep,
                            drawerShape = RoundedCornerShape(topEnd = 24.dp, bottomEnd = 24.dp),
                            modifier = Modifier.width(304.dp)
                        ) {
                            AdminLuxurySidebar(
                                isAr = isAr,
                                collapsed = false,
                                visibleSections = visibleSections,
                                categoryOrder = categoryOrder,
                                isReorderMode = isReorderSidebarMode,
                                canReorderSidebar = isBootstrap,
                                canAccessDownloads = canAccessDownloads,
                                canAccessAppSettings = canAccessAppSettings,
                                activeRoute = activeRoute,
                                openReportsCount = openReportsCount,
                                onToggleCollapse = { scope.launch { drawerState.close() } },
                                onToggleReorder = { isReorderSidebarMode = !isReorderSidebarMode },
                                onMoveCategory = ::moveCategory,
                                onSelectRoute = {
                                    activeRoute = it
                                    scope.launch { drawerState.close() }
                                },
                                onExitAdmin = {
                                    scope.launch { drawerState.close() }
                                    onBack()
                                },
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                    }
                ) {
                    contentScaffold()
                }
            }
        }

        // Quick Undo Dialog
        if (showQuickUndoDialog && latestUndoable != null) {
            val log = latestUndoable!!
            AdminConfirmDeleteDialog(
                isArabic = isAr,
                itemLabel = log.target,
                title = if (isAr) "التراجع عن آخر تعديل" else "Undo Last Change",
                message = if (isAr) "هل تريد استعادة الحالة السابقة للعملية:\n${log.action}\nالهدف: ${log.target}؟"
                else "Restore snapshot for:\n${log.action}\nTarget: ${log.target}?",
                confirmLabel = if (isAr) "تأكيد التراجع" else "Confirm Undo",
                onConfirm = {
                    viewModel.undoAdminChange(log)
                    showQuickUndoDialog = false
                },
                onDismiss = { showQuickUndoDialog = false }
            )
        }

        // Notifications / Reports Popover Dialog
        if (showNotificationsSheet) {
            AlertDialog(
                onDismissRequest = { showNotificationsSheet = false },
                containerColor = AdminColors.SurfaceCard,
                shape = RoundedCornerShape(22.dp),
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Icon(Icons.Filled.Notifications, contentDescription = null, tint = AdminColors.GoldDark)
                        Text(if (isAr) "إشعارات وبلاغات الإدارة" else "Admin Alerts", fontWeight = FontWeight.ExtraBold)
                    }
                },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (openReportsCount > 0) AdminColors.DangerSoft else AdminColors.SuccessSoft,
                            onClick = {
                                showNotificationsSheet = false
                                if (AdminSection.REPORTS in visibleSections) {
                                    activeRoute = AdminActiveRoute.Section(AdminSection.REPORTS)
                                }
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = if (isAr) "بلاغات المستخدمين المفتوحة" else "Open user reports",
                                    fontWeight = FontWeight.Bold,
                                    color = if (openReportsCount > 0) AdminColors.Danger else AdminColors.Success
                                )
                                AdminStatusBadge(
                                    text = "$openReportsCount",
                                    tone = if (openReportsCount > 0) AdminBadgeTone.DANGER else AdminBadgeTone.EMERALD
                                )
                            }
                        }
                        if (recentLogs.isNotEmpty()) {
                            Text(
                                text = if (isAr) "أحدث العمليات:" else "Latest actions:",
                                style = MaterialTheme.typography.labelLarge,
                                color = AdminColors.InkSecondary
                            )
                            recentLogs.take(3).forEach { log ->
                                Text(
                                    text = "• ${log.action} (${log.target})",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = AdminColors.InkPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                },
                confirmButton = {
                    if (AdminSection.NOTIFICATIONS in visibleSections) {
                        AdminActionButton(
                            text = if (isAr) "إدارة الإشعارات" else "Open Alerts",
                            onClick = {
                                showNotificationsSheet = false
                                activeRoute = AdminActiveRoute.Section(AdminSection.NOTIFICATIONS)
                            }
                        )
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showNotificationsSheet = false }) {
                        Text(if (isAr) "إغلاق" else "Close")
                    }
                }
            )
        }

        if (showExitConfirm) {
            AlertDialog(
                onDismissRequest = { showExitConfirm = false },
                containerColor = AdminColors.SurfaceCard,
                title = { Text(if (isAr) "العودة إلى تطبيق المستخدمين؟" else "Return to app?", fontWeight = FontWeight.ExtraBold) },
                text = { Text(if (isAr) "سيتم الخروج من لوحة الإدارة دون أي تغيير على إعدادات التطبيق." else "Exit Admin Panel without changing app settings.") },
                confirmButton = {
                    AdminActionButton(
                        text = if (isAr) "خروج من اللوحة" else "Exit",
                        onClick = {
                            showExitConfirm = false
                            onBack()
                        }
                    )
                },
                dismissButton = {
                    TextButton(onClick = { showExitConfirm = false }) {
                        Text(if (isAr) "البقاء" else "Stay")
                    }
                }
            )
        }
    }
}

@Composable
private fun AdminExecutiveTopBar(
    isAr: Boolean,
    isWide: Boolean,
    isSidebarCollapsed: Boolean,
    title: String,
    configVersion: Long,
    openReportsCount: Int,
    canUndo: Boolean,
    adminName: String,
    adminEmail: String,
    isBootstrapAdmin: Boolean,
    allowedSectionsCount: Int,
    showProfileMenu: Boolean,
    onToggleProfileMenu: (Boolean) -> Unit,
    onToggleSidebarOrDrawer: () -> Unit,
    onBackOrHome: () -> Unit,
    onOpenUndo: () -> Unit,
    onOpenNotifications: () -> Unit,
    onOpenAppSettings: (() -> Unit)?,
    onExitAdmin: () -> Unit
) {
    Surface(
        color = AdminColors.SurfaceCard,
        shadowElevation = 3.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 68.dp)
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                IconButton(
                    onClick = onToggleSidebarOrDrawer,
                    modifier = Modifier.testTag("admin_sidebar_toggle_btn")
                ) {
                    Icon(
                        imageVector = if (isWide) {
                            if (isSidebarCollapsed) Icons.Filled.ChevronLeft else Icons.Filled.ChevronRight
                        } else Icons.Filled.Menu,
                        contentDescription = if (isAr) "القائمة الجانبية" else "Menu",
                        tint = AdminColors.EmeraldPrimary,
                        modifier = Modifier.size(26.dp)
                    )
                }

                // Luxury Gold Crest Logo
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(AdminColors.HeroGradient)
                        .clickable { onBackOrHome() },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.AdminPanelSettings,
                        contentDescription = null,
                        tint = AdminColors.GoldLight,
                        modifier = Modifier.size(22.dp)
                    )
                }

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = AdminColors.InkPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.CloudDone,
                            contentDescription = null,
                            tint = AdminColors.Success,
                            modifier = Modifier.size(13.dp)
                        )
                        Text(
                            text = if (isAr) "نور الهجرين • مزامنة Firestore v$configVersion"
                            else "Noor Al-Hijrain • Firestore v$configVersion",
                            style = MaterialTheme.typography.labelSmall,
                            color = AdminColors.InkSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                if (canUndo) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = AdminColors.GoldSoft,
                        border = BorderStroke(1.dp, AdminColors.GoldBorder),
                        onClick = onOpenUndo,
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("admin_header_undo_btn")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(Icons.AutoMirrored.Filled.Undo, contentDescription = null, tint = AdminColors.GoldDark, modifier = Modifier.size(18.dp))
                            if (isWide) {
                                Text(if (isAr) "تراجع" else "Undo", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = AdminColors.GoldDark)
                            }
                        }
                    }
                }

                IconButton(
                    onClick = onOpenNotifications,
                    modifier = Modifier.testTag("admin_header_notifications_btn")
                ) {
                    BadgedBox(
                        badge = {
                            if (openReportsCount > 0) {
                                Badge(containerColor = AdminColors.Danger, contentColor = Color.White) {
                                    Text(if (openReportsCount > 99) "99+" else "$openReportsCount")
                                }
                            }
                        }
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Notifications,
                            contentDescription = if (isAr) "إشعارات الإدارة" else "Admin notifications",
                            tint = AdminColors.EmeraldPrimary,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                }

                Box {
                    Surface(
                        shape = CircleShape,
                        color = AdminColors.EmeraldSoft,
                        border = BorderStroke(1.2.dp, AdminColors.GoldPrimary),
                        onClick = { onToggleProfileMenu(true) },
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("admin_profile_menu_btn")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Filled.AccountCircle,
                                contentDescription = if (isAr) "ملف المدير" else "Admin profile",
                                tint = AdminColors.EmeraldPrimary,
                                modifier = Modifier.size(28.dp)
                            )
                        }
                    }

                    DropdownMenu(
                        expanded = showProfileMenu,
                        onDismissRequest = { onToggleProfileMenu(false) },
                        containerColor = AdminColors.SurfaceCard
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(adminName.ifBlank { "Admin" }, fontWeight = FontWeight.ExtraBold, color = AdminColors.InkPrimary)
                            Text(adminEmail, style = MaterialTheme.typography.labelSmall, color = AdminColors.InkSecondary)
                            Spacer(Modifier.height(4.dp))
                            AdminStatusBadge(
                                text = if (isBootstrapAdmin) {
                                    if (isAr) "المدير الرئيسي • كل الصلاحيات" else "Super Admin"
                                } else {
                                    if (isAr) "مشرف • $allowedSectionsCount قسم" else "$allowedSectionsCount sections"
                                },
                                tone = AdminBadgeTone.GOLD
                            )
                        }
                        HorizontalDivider(color = AdminColors.BorderHairline)
                        if (onOpenAppSettings != null) {
                            DropdownMenuItem(
                                text = { Text(if (isAr) "إعدادات التطبيق" else "App Settings") },
                                leadingIcon = { Icon(Icons.Filled.Settings, null, tint = AdminColors.EmeraldPrimary) },
                                onClick = onOpenAppSettings
                            )
                        }
                        DropdownMenuItem(
                            text = { Text(if (isAr) "العودة لتطبيق المستخدمين" else "Return to App", color = AdminColors.Danger) },
                            leadingIcon = { Icon(Icons.AutoMirrored.Filled.ExitToApp, null, tint = AdminColors.Danger) },
                            onClick = onExitAdmin
                        )
                    }
                }
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(2.dp)
                    .background(AdminColors.GoldShimmerBrush)
            )
        }
    }
}

@Composable
private fun AdminLuxurySidebar(
    isAr: Boolean,
    collapsed: Boolean,
    visibleSections: List<AdminSection>,
    categoryOrder: List<String>,
    isReorderMode: Boolean,
    canReorderSidebar: Boolean,
    canAccessDownloads: Boolean,
    canAccessAppSettings: Boolean,
    activeRoute: AdminActiveRoute,
    openReportsCount: Int,
    onToggleCollapse: () -> Unit,
    onToggleReorder: () -> Unit,
    onMoveCategory: (String, Int) -> Unit,
    onSelectRoute: (AdminActiveRoute) -> Unit,
    onExitAdmin: () -> Unit,
    modifier: Modifier = Modifier
) {
    val orderedCategories = remember(categoryOrder) {
        val byKey = AdminHubCategories.all.associateBy { it.key }
        val explicit = categoryOrder.mapNotNull { byKey[it] }
        val remaining = AdminHubCategories.all.filter { it.key !in categoryOrder }
        explicit + remaining
    }

    Box(
        modifier = modifier.background(AdminColors.SidebarGradient)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Sidebar Brand Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = if (collapsed) 12.dp else 16.dp, vertical = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = if (collapsed) Arrangement.Center else Arrangement.SpaceBetween
            ) {
                if (!collapsed) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (isAr) "نور الهجرين" else "Noor Al-Hijrain",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color.White,
                            maxLines = 1
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(Icons.Filled.Shield, null, tint = AdminColors.GoldLight, modifier = Modifier.size(13.dp))
                            Text(
                                text = if (isAr) "الإدارة التنفيذية" else "Executive Console",
                                style = MaterialTheme.typography.labelSmall,
                                color = AdminColors.GoldLight,
                                maxLines = 1
                            )
                        }
                    }
                    if (canReorderSidebar) {
                        IconButton(onClick = onToggleReorder) {
                            Icon(
                                imageVector = Icons.Filled.Reorder,
                                contentDescription = if (isAr) "ترتيب القائمة" else "Reorder menu",
                                tint = if (isReorderMode) AdminColors.GoldLight else AdminColors.OnDarkSecondary
                            )
                        }
                    }
                } else {
                    IconButton(onClick = onToggleCollapse) {
                        Icon(
                            imageVector = Icons.Filled.AdminPanelSettings,
                            contentDescription = if (isAr) "توسيع القائمة" else "Expand",
                            tint = AdminColors.GoldLight,
                            modifier = Modifier.size(28.dp)
                        )
                    }
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp)
                    .height(1.dp)
                    .background(AdminColors.GoldPrimary.copy(alpha = 0.35f))
            )

            LazyColumn(
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(horizontal = if (collapsed) 10.dp else 12.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                item(key = "side_overview") {
                    SidebarNavItem(
                        icon = Icons.Filled.Dashboard,
                        label = if (isAr) "الرئيسية والإحصائيات" else "Executive Overview",
                        selected = activeRoute == AdminActiveRoute.Overview,
                        collapsed = collapsed,
                        onClick = { onSelectRoute(AdminActiveRoute.Overview) },
                        modifier = Modifier.testTag("admin_side_hub_home")
                    )
                }

                orderedCategories.forEachIndexed { catIdx, category ->
                    val catSections = category.sections.filter { it in visibleSections }
                    if (catSections.isNotEmpty()) {
                        if (!collapsed) {
                            item(key = "cat_header_${category.key}") {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(start = 10.dp, end = 6.dp, top = 12.dp, bottom = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = if (isAr) category.titleAr else category.titleEn,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = AdminColors.GoldLight.copy(alpha = 0.9f),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                    if (isReorderMode && canReorderSidebar) {
                                        Row {
                                            IconButton(
                                                onClick = { onMoveCategory(category.key, -1) },
                                                enabled = catIdx > 0
                                            ) {
                                                Icon(Icons.Filled.ArrowUpward, null, tint = AdminColors.GoldLight, modifier = Modifier.size(16.dp))
                                            }
                                            IconButton(
                                                onClick = { onMoveCategory(category.key, +1) },
                                                enabled = catIdx < orderedCategories.lastIndex
                                            ) {
                                                Icon(Icons.Filled.ArrowDownward, null, tint = AdminColors.GoldLight, modifier = Modifier.size(16.dp))
                                            }
                                        }
                                    }
                                }
                            }
                        }
                        items(catSections, key = { "side_sec_${it.key}" }) { sec ->
                            val badge = if (sec == AdminSection.REPORTS && openReportsCount > 0) openReportsCount else 0
                            SidebarNavItem(
                                icon = AdminHubCategories.iconForSection(sec),
                                label = AdminHubCategories.displayTitle(sec, isAr),
                                selected = activeRoute is AdminActiveRoute.Section && activeRoute.section == sec,
                                collapsed = collapsed,
                                badgeCount = badge,
                                onClick = { onSelectRoute(AdminActiveRoute.Section(sec)) },
                                modifier = Modifier.testTag("admin_side_tab_${sec.key}")
                            )
                        }
                    }
                }

                if (canAccessDownloads || canAccessAppSettings) {
                    if (!collapsed) {
                        item(key = "side_system_lbl") {
                            Text(
                                text = if (isAr) "إدارة النظام" else "System Tools",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = AdminColors.GoldLight.copy(alpha = 0.9f),
                                modifier = Modifier.padding(start = 10.dp, end = 10.dp, top = 12.dp, bottom = 4.dp)
                            )
                        }
                    }
                    if (canAccessDownloads) {
                        item(key = "side_downloads_center") {
                            SidebarNavItem(
                                icon = Icons.Filled.CloudDownload,
                                label = if (isAr) "إدارة التنزيلات" else "Downloads Manager",
                                selected = activeRoute == AdminActiveRoute.DownloadsCenter,
                                collapsed = collapsed,
                                onClick = { onSelectRoute(AdminActiveRoute.DownloadsCenter) },
                                modifier = Modifier.testTag("admin_side_downloads_center")
                            )
                        }
                    }
                    if (canAccessAppSettings) {
                        item(key = "side_app_settings") {
                            SidebarNavItem(
                                icon = Icons.Filled.Settings,
                                label = if (isAr) "إعدادات التطبيق" else "App Settings",
                                selected = activeRoute == AdminActiveRoute.AppSettings,
                                collapsed = collapsed,
                                onClick = { onSelectRoute(AdminActiveRoute.AppSettings) },
                                modifier = Modifier.testTag("admin_side_app_settings")
                            )
                        }
                    }
                }
            }

            // Bottom Exit to User App action
            HorizontalDivider(color = Color.White.copy(alpha = 0.12f))
            Box(modifier = Modifier.padding(horizontal = if (collapsed) 10.dp else 12.dp, vertical = 10.dp)) {
                SidebarNavItem(
                    icon = Icons.AutoMirrored.Filled.ArrowBack,
                    label = if (isAr) "العودة للتطبيق" else "Exit Console",
                    selected = false,
                    collapsed = collapsed,
                    onClick = onExitAdmin,
                    modifier = Modifier.testTag("admin_back_btn")
                )
            }
        }
    }
}

@Composable
private fun SidebarNavItem(
    icon: ImageVector,
    label: String,
    selected: Boolean,
    collapsed: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    badgeCount: Int = 0
) {
    Surface(
        shape = RoundedCornerShape(13.dp),
        color = if (selected) AdminColors.SidebarActiveBg else Color.Transparent,
        border = if (selected) BorderStroke(1.dp, AdminColors.GoldPrimary.copy(alpha = 0.55f)) else null,
        onClick = onClick,
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = if (collapsed) 0.dp else 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = if (collapsed) Arrangement.Center else Arrangement.spacedBy(10.dp)
        ) {
            if (selected && !collapsed) {
                Box(
                    modifier = Modifier
                        .width(3.dp)
                        .height(22.dp)
                        .clip(RoundedCornerShape(50))
                        .background(AdminColors.GoldLight)
                )
            }
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = if (selected) AdminColors.GoldLight else AdminColors.OnDarkSecondary,
                modifier = Modifier.size(21.dp)
            )
            if (!collapsed) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                    color = if (selected) Color.White else AdminColors.OnDarkSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                if (badgeCount > 0) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = AdminColors.Danger
                    ) {
                        Text(
                            text = if (badgeCount > 99) "99+" else "$badgeCount",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AdminRecitersSection(
    viewModel: MainViewModel,
    isWide: Boolean
) {
    val strings = appStrings()
    val isAr = strings.isArabic
    val remoteRecitersUi by viewModel.remoteRecitersState.collectAsStateWithLifecycle()
    val remoteReciters = (remoteRecitersUi as? UiState.Success)?.data.orEmpty()
    val verifyStatus by viewModel.reciterVerifyStatus.collectAsStateWithLifecycle()
    val isVerifying by viewModel.isVerifyingReciter.collectAsStateWithLifecycle()
    val downloadStats by DownloadStatsStore.stats.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()

    var nameAr by remember { mutableStateOf("") }
    var nameEn by remember { mutableStateOf("") }
    var editionId by remember { mutableStateOf("") }
    var style by remember { mutableStateOf("مرتل") }
    var riwayah by remember { mutableStateOf("حفص عن عاصم") }
    var sourceUrl by remember { mutableStateOf("") }
    var photoUrl by remember { mutableStateOf("") }
    var licenseInfo by remember { mutableStateOf("Islamic Network / QuranicAudio (Licensed)") }
    var bitrateText by remember { mutableStateOf("128") }
    var audioFormat by remember { mutableStateOf("mp3") }
    var lowUrl by remember { mutableStateOf("") }
    var lowBitrateText by remember { mutableStateOf("40") }
    var medUrl by remember { mutableStateOf("") }
    var medBitrateText by remember { mutableStateOf("64") }
    var highUrl by remember { mutableStateOf("") }
    var highBitrateText by remember { mutableStateOf("128") }
    var qualityVerifyMsg by remember { mutableStateOf<String?>(null) }
    var isVerifyingQualities by remember { mutableStateOf(false) }
    var verified by remember { mutableStateOf(true) }
    var editingMode by remember { mutableStateOf(false) }
    var isSavingReciter by remember { mutableStateOf(false) }
    var pendingDeleteReciter by remember { mutableStateOf<com.example.model.ReciterDoc?>(null) }
    var showPreviewDialog by remember { mutableStateOf(false) }
    var feedback by remember { mutableStateOf<AdminFeedbackMessage?>(null) }

    // Search, Filter & Sort state for Reciters table
    var searchQuery by remember { mutableStateOf("") }
    var statusFilter by remember { mutableStateOf("all") }
    var sortMode by remember { mutableIntStateOf(0) } // 0=Name, 1=Bitrate desc, 2=Bitrate asc

    val filteredReciters = remember(remoteReciters, searchQuery, statusFilter, sortMode) {
        val q = searchQuery.trim().lowercase()
        val matched = remoteReciters.filter { r ->
            val hitsQuery = q.isBlank() ||
                r.nameAr.lowercase().contains(q) ||
                r.nameEn.lowercase().contains(q) ||
                r.editionId.lowercase().contains(q) ||
                r.riwayah.lowercase().contains(q)
            val hitsFilter = when (statusFilter) {
                "active" -> r.active
                "inactive" -> !r.active
                "verified" -> r.verified
                "unverified" -> !r.verified
                else -> true
            }
            hitsQuery && hitsFilter
        }
        when (sortMode) {
            1 -> matched.sortedByDescending { it.bitrate }
            2 -> matched.sortedBy { it.bitrate }
            else -> matched.sortedBy { it.nameAr }
        }
    }

    fun clearForm() {
        nameAr = ""; nameEn = ""; editionId = ""; sourceUrl = ""; photoUrl = ""
        lowUrl = ""; medUrl = ""; highUrl = ""
        lowBitrateText = "40"; medBitrateText = "64"; highBitrateText = "128"
        audioFormat = "mp3"; bitrateText = "128"; editingMode = false
        qualityVerifyMsg = null
        viewModel.clearReciterVerifyStatus()
    }

    val hasFormDraft = nameAr.isNotBlank() || nameEn.isNotBlank() || editionId.isNotBlank() || sourceUrl.isNotBlank()

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(AdminColors.Canvas),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item { AdminFeedbackBanner(message = feedback, onDismiss = { feedback = null }) }

        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                AdminKpiCard(
                    value = "${remoteReciters.size}",
                    label = if (isAr) "إجمالي القراء" else "Total Reciters",
                    icon = Icons.Filled.RecordVoiceOver,
                    tone = AdminBadgeTone.EMERALD,
                    modifier = Modifier.weight(1f)
                )
                AdminKpiCard(
                    value = "${remoteReciters.count { it.verified }}",
                    label = if (isAr) "قراء موثّقون" else "Verified",
                    icon = Icons.Filled.Verified,
                    tone = AdminBadgeTone.GOLD,
                    goldAccent = true,
                    modifier = Modifier.weight(1f)
                )
                if (isWide) {
                    AdminKpiCard(
                        value = "${downloadStats.totalDownloads}",
                        label = if (isAr) "التنزيلات" else "Downloads",
                        icon = Icons.Filled.CloudDownload,
                        tone = AdminBadgeTone.INFO,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // Reciter Add / Edit Form Card
        item {
            AdminSectionCard(goldBorder = editingMode) {
                AdminToolbarHeader(
                    icon = if (editingMode) Icons.Filled.Edit else Icons.Filled.RecordVoiceOver,
                    title = if (editingMode) {
                        if (isAr) "تعديل بيانات القارئ والجودات" else "Edit Reciter"
                    } else strings.addReciter,
                    subtitle = if (isAr) "لا يُعتمد الحفظ إلا بعد تأكيد قاعدة البيانات Firestore" else "Saved strictly after DB confirmation",
                    trailing = if (hasFormDraft) {
                        {
                            TextButton(onClick = { clearForm() }) {
                                Icon(Icons.Filled.RestartAlt, null, tint = AdminColors.Danger, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(if (isAr) "تراجع" else "Discard", color = AdminColors.Danger, fontWeight = FontWeight.Bold)
                            }
                        }
                    } else null
                )
                OutlinedTextField(value = nameAr, onValueChange = { nameAr = it }, label = { Text("الاسم بالعربية") }, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = nameEn, onValueChange = { nameEn = it }, label = { Text("English Name") }, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = editionId, onValueChange = { editionId = it }, label = { Text("Edition ID (e.g. ar.husarymujawwad)") }, enabled = !editingMode, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedTextField(value = style, onValueChange = { style = it }, label = { Text("النمط") }, shape = RoundedCornerShape(12.dp), modifier = Modifier.weight(1f))
                    OutlinedTextField(value = bitrateText, onValueChange = { bitrateText = it.filter(Char::isDigit).take(3) }, label = { Text("kbps") }, shape = RoundedCornerShape(12.dp), modifier = Modifier.weight(0.7f))
                }
                OutlinedTextField(value = riwayah, onValueChange = { riwayah = it }, label = { Text("الرواية") }, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = sourceUrl, onValueChange = { sourceUrl = it }, label = { Text("رابط مصدر الصوت الرئيسي HTTPS") }, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth())

                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                    AudioFormat.entries.forEach { fmt ->
                        FilterChip(
                            selected = audioFormat.equals(fmt.ext, ignoreCase = true),
                            onClick = { audioFormat = fmt.ext },
                            label = { Text(fmt.label, style = MaterialTheme.typography.labelSmall) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = AdminColors.EmeraldPrimary,
                                selectedLabelColor = Color.White
                            ),
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                Text(
                    text = if (isAr) "روابط الجودات الفعلية (اختياري)" else "Quality URLs (optional)",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = AdminColors.EmeraldPrimary
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedTextField(value = lowUrl, onValueChange = { lowUrl = it }, label = { Text("ضعيفة HTTPS") }, shape = RoundedCornerShape(12.dp), modifier = Modifier.weight(1f))
                    OutlinedTextField(value = lowBitrateText, onValueChange = { lowBitrateText = it.filter(Char::isDigit).take(3) }, label = { Text("kbps") }, shape = RoundedCornerShape(12.dp), modifier = Modifier.width(80.dp))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedTextField(value = medUrl, onValueChange = { medUrl = it }, label = { Text("متوسطة HTTPS") }, shape = RoundedCornerShape(12.dp), modifier = Modifier.weight(1f))
                    OutlinedTextField(value = medBitrateText, onValueChange = { medBitrateText = it.filter(Char::isDigit).take(3) }, label = { Text("kbps") }, shape = RoundedCornerShape(12.dp), modifier = Modifier.width(80.dp))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedTextField(value = highUrl, onValueChange = { highUrl = it }, label = { Text("عالية HTTPS") }, shape = RoundedCornerShape(12.dp), modifier = Modifier.weight(1f))
                    OutlinedTextField(value = highBitrateText, onValueChange = { highBitrateText = it.filter(Char::isDigit).take(3) }, label = { Text("kbps") }, shape = RoundedCornerShape(12.dp), modifier = Modifier.width(80.dp))
                }

                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text(if (isAr) "تلاوة موثّقة ومطابقة" else "Verified recitation", fontWeight = FontWeight.SemiBold)
                    Switch(
                        checked = verified,
                        onCheckedChange = { verified = it },
                        colors = SwitchDefaults.colors(checkedTrackColor = AdminColors.EmeraldPrimary, checkedThumbColor = Color.White)
                    )
                }

                verifyStatus?.let { status ->
                    AdminStatusBadge(
                        text = status,
                        tone = when {
                            status.startsWith("✓") -> AdminBadgeTone.EMERALD
                            status.startsWith("✗") -> AdminBadgeTone.DANGER
                            else -> AdminBadgeTone.INFO
                        }
                    )
                }
                qualityVerifyMsg?.let { msg ->
                    AdminStatusBadge(
                        text = msg,
                        tone = if (msg.contains("✗")) AdminBadgeTone.DANGER else AdminBadgeTone.EMERALD
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    AdminOutlinedActionButton(
                        text = if (isAr) "فحص الروابط" else "Verify",
                        icon = Icons.Filled.Verified,
                        isLoading = isVerifying || isVerifyingQualities,
                        onClick = {
                            if (editionId.isNotBlank() || sourceUrl.isNotBlank()) {
                                viewModel.verifyReciterSourceAdmin(editionId.trim(), sourceUrl.trim())
                            }
                            val qualityEntries = listOfNotNull(
                                lowUrl.trim().takeIf { it.isNotBlank() }?.let { "ضعيفة" to it },
                                medUrl.trim().takeIf { it.isNotBlank() }?.let { "متوسطة" to it },
                                highUrl.trim().takeIf { it.isNotBlank() }?.let { "عالية" to it }
                            )
                            if (qualityEntries.isNotEmpty() && !isVerifyingQualities) {
                                isVerifyingQualities = true
                                qualityVerifyMsg = if (isAr) "جاري فحص روابط الجودات..." else "Checking..."
                                scope.launch {
                                    val results = qualityEntries.map { (label, raw) ->
                                        val sample = AudioQualityResolver.applySurahTemplate(raw, 1)
                                        val report = Mp3QuranRadioApi.resolveFinalHttpsUrl(sample, timeoutMs = 8000L)
                                        if (report.status == RadioHealthStatus.WORKING) "✓ $label" else "✗ $label"
                                    }
                                    qualityVerifyMsg = results.joinToString(" • ")
                                    isVerifyingQualities = false
                                }
                            }
                        },
                        modifier = Modifier.weight(1f).testTag("admin_verify_reciter_btn")
                    )
                    AdminOutlinedActionButton(
                        text = if (isAr) "معاينة" else "Preview",
                        icon = Icons.Filled.Preview,
                        onClick = { showPreviewDialog = true },
                        modifier = Modifier.weight(0.8f)
                    )
                }
                AdminActionButton(
                    text = if (editingMode) strings.saveBtn else strings.addReciter,
                    icon = Icons.Filled.Save,
                    isLoading = isSavingReciter,
                    onClick = {
                        if (isSavingReciter) return@AdminActionButton
                        if (nameAr.isBlank() || nameEn.isBlank() || editionId.isBlank()) {
                            feedback = AdminFeedbackMessage(
                                text = if (isAr) "أدخل الاسم بالعربية والإنجليزية ومعرّف الإصدار." else "Fill required fields.",
                                type = AdminFeedbackType.WARNING
                            )
                            return@AdminActionButton
                        }
                        val checkFailed = verifyStatus?.startsWith("✗") == true || qualityVerifyMsg?.contains("✗") == true
                        isSavingReciter = true
                        feedback = null
                        viewModel.addReciterAdmin(
                            nameAr = nameAr.trim(),
                            nameEn = nameEn.trim(),
                            editionId = editionId.trim(),
                            style = style.trim(),
                            riwayah = riwayah.trim().ifBlank { "حفص عن عاصم" },
                            sourceUrl = sourceUrl.trim(),
                            photoUrl = photoUrl.trim(),
                            licenseInfo = licenseInfo.trim(),
                            verified = if (checkFailed) false else verified,
                            bitrate = bitrateText.toLongOrNull()?.coerceIn(32L, 320L) ?: 128L,
                            lowQualityUrl = lowUrl.trim(),
                            mediumQualityUrl = medUrl.trim(),
                            highQualityUrl = highUrl.trim(),
                            lowBitrate = if (lowUrl.isNotBlank()) lowBitrateText.toLongOrNull()?.coerceIn(32L, 64L) ?: 40L else 0L,
                            mediumBitrate = if (medUrl.isNotBlank()) medBitrateText.toLongOrNull()?.coerceIn(48L, 112L) ?: 64L else 0L,
                            highBitrate = if (highUrl.isNotBlank()) highBitrateText.toLongOrNull()?.coerceIn(96L, 320L) ?: 128L else 0L,
                            audioFormat = audioFormat
                        ) { ok ->
                            isSavingReciter = false
                            if (ok) {
                                feedback = AdminFeedbackMessage(
                                    text = if (isAr) "تم تأكيد حفظ القارئ في قاعدة البيانات بنجاح." else "Reciter saved in Firestore.",
                                    type = AdminFeedbackType.SUCCESS
                                )
                                clearForm()
                            } else {
                                feedback = AdminFeedbackMessage(
                                    text = if (isAr) "فشل حفظ القارئ في قاعدة البيانات. تحقّق من الصلاحيات أو البيانات." else "Failed to save reciter.",
                                    type = AdminFeedbackType.ERROR
                                )
                            }
                        }
                    },
                    modifier = Modifier.fillMaxWidth().testTag("admin_add_reciter_btn")
                )
            }
        }

        // Professional Search / Filter / Sort Table Bar
        item {
            AdminSectionCard {
                AdminSearchFilterSortBar(
                    searchQuery = searchQuery,
                    onSearchChange = { searchQuery = it },
                    searchPlaceholder = if (isAr) "ابحث باسم القارئ أو الرواية أو editionId..." else "Search reciters...",
                    filterOptions = listOf(
                        "all" to (if (isAr) "الكل (${remoteReciters.size})" else "All"),
                        "active" to (if (isAr) "مفعّل" else "Active"),
                        "inactive" to (if (isAr) "موقوف" else "Disabled"),
                        "verified" to (if (isAr) "موثق" else "Verified"),
                        "unverified" to (if (isAr) "قيد المراجعة" else "Pending")
                    ),
                    selectedFilter = statusFilter,
                    onSelectFilter = { statusFilter = it },
                    sortLabel = when (sortMode) {
                        1 -> if (isAr) "الأعلى جودة" else "Bitrate ↓"
                        2 -> if (isAr) "الأدنى جودة" else "Bitrate ↑"
                        else -> if (isAr) "الاسم أ-ي" else "Name"
                    },
                    onCycleSort = { sortMode = (sortMode + 1) % 3 },
                    searchTag = "admin_reciters_search"
                )
                if (isWide && filteredReciters.isNotEmpty()) {
                    AdminTableHeaderBar(
                        columns = listOf(
                            (if (isAr) "القارئ والرواية" else "Reciter") to 0.40f,
                            (if (isAr) "الجودة" else "Quality") to 0.20f,
                            (if (isAr) "الحالة" else "Status") to 0.20f,
                            (if (isAr) "الإجراءات" else "Actions") to 0.20f
                        )
                    )
                }
            }
        }

        if (filteredReciters.isEmpty()) {
            item {
                AdminEmptyStateCard(
                    icon = Icons.Filled.RecordVoiceOver,
                    title = if (isAr) "لا يوجد قراء مطابقون" else "No matching reciters",
                    subtitle = if (isAr) "عدّل البحث أو أضف قارئاً جديداً من النموذج أعلاه." else "Adjust filters or add a reciter."
                )
            }
        } else {
            items(filteredReciters, key = { it.id }) { r ->
                val qTags = buildList {
                    if (r.lowQualityUrl.isNotBlank()) add(if (isAr) "ضعيفة" else "Low")
                    if (r.mediumQualityUrl.isNotBlank()) add(if (isAr) "متوسطة" else "Med")
                    if (r.highQualityUrl.isNotBlank()) add(if (isAr) "عالية" else "High")
                }
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = AdminColors.SurfaceCard,
                    border = BorderStroke(1.dp, AdminColors.BorderHairline),
                    shadowElevation = 1.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text("${r.nameAr} (${r.nameEn})", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.ExtraBold)
                                Text(
                                    "${r.editionId} • ${r.riwayah} • ${r.bitrate} kbps • ${r.audioFormat.uppercase()}" +
                                        if (qTags.isNotEmpty()) " • [${qTags.joinToString("/")}]" else "",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = AdminColors.EmeraldPrimary
                                )
                            }
                            Row {
                                IconButton(onClick = {
                                    viewModel.audioController.playSurah(
                                        surahNumber = 1,
                                        surahTitle = if (isAr) "اختبار: الفاتحة" else "Test: Al-Fatihah",
                                        reciterEdition = r.editionId,
                                        reciterName = if (isAr) r.nameAr else r.nameEn,
                                        riwayah = r.riwayah,
                                        customSourceUrl = r.sourceUrl
                                    )
                                }) { Icon(Icons.Filled.PlayArrow, contentDescription = "Test Play", tint = AdminColors.EmeraldPrimary) }
                                IconButton(onClick = {
                                    nameAr = r.nameAr; nameEn = r.nameEn; editionId = r.editionId
                                    style = r.style; riwayah = r.riwayah; sourceUrl = r.sourceUrl
                                    photoUrl = r.photoUrl; licenseInfo = r.licenseInfo
                                    bitrateText = r.bitrate.toString(); verified = r.verified
                                    audioFormat = r.audioFormat.ifBlank { "mp3" }
                                    lowUrl = r.lowQualityUrl; medUrl = r.mediumQualityUrl; highUrl = r.highQualityUrl
                                    lowBitrateText = if (r.lowBitrate > 0L) r.lowBitrate.toString() else "40"
                                    medBitrateText = if (r.mediumBitrate > 0L) r.mediumBitrate.toString() else "64"
                                    highBitrateText = if (r.highBitrate > 0L) r.highBitrate.toString() else "128"
                                    qualityVerifyMsg = null
                                    editingMode = true; viewModel.clearReciterVerifyStatus()
                                }) { Icon(Icons.Filled.Edit, contentDescription = "Edit", tint = AdminColors.GoldDark) }
                                IconButton(
                                    onClick = { pendingDeleteReciter = r },
                                    modifier = Modifier.testTag("admin_delete_reciter_${r.id}")
                                ) { Icon(Icons.Filled.Delete, contentDescription = "Delete", tint = AdminColors.Danger) }
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilterChip(
                                selected = r.verified,
                                onClick = { viewModel.toggleReciterVerifiedAdmin(r.id, !r.verified) },
                                label = { Text(if (r.verified) "موثق ✓" else "قيد المراجعة", style = MaterialTheme.typography.labelSmall) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = AdminColors.GoldSoft,
                                    selectedLabelColor = AdminColors.GoldDark
                                )
                            )
                            FilterChip(
                                selected = r.active,
                                onClick = { viewModel.toggleReciterActiveAdmin(r.id, !r.active) },
                                label = { Text(if (r.active) "مفعّل" else "موقوف", style = MaterialTheme.typography.labelSmall) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = AdminColors.SuccessSoft,
                                    selectedLabelColor = AdminColors.Success
                                )
                            )
                        }
                    }
                }
            }
        }
    }

    if (showPreviewDialog) {
        AlertDialog(
            onDismissRequest = { showPreviewDialog = false },
            containerColor = AdminColors.SurfaceCard,
            title = { Text(if (isAr) "معاينة بطاقة القارئ" else "Reciter Preview", fontWeight = FontWeight.ExtraBold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(nameAr.ifBlank { "—" }, fontWeight = FontWeight.Bold)
                    Text(nameEn.ifBlank { "—" }, style = MaterialTheme.typography.bodySmall, color = AdminColors.InkSecondary)
                    AdminStatusBadge(text = "$editionId • $riwayah • $bitrateText kbps", tone = AdminBadgeTone.EMERALD)
                    AdminStatusBadge(
                        text = if (verified) (if (isAr) "موثق" else "Verified") else (if (isAr) "قيد المراجعة" else "Pending"),
                        tone = if (verified) AdminBadgeTone.GOLD else AdminBadgeTone.WARNING
                    )
                }
            },
            confirmButton = {
                AdminActionButton(text = if (isAr) "إغلاق" else "Close", onClick = { showPreviewDialog = false })
            }
        )
    }

    pendingDeleteReciter?.let { target ->
        AdminConfirmDeleteDialog(
            isArabic = isAr,
            itemLabel = if (isAr) target.nameAr else target.nameEn,
            onConfirm = {
                viewModel.deleteReciterAdmin(target.id)
                pendingDeleteReciter = null
                feedback = AdminFeedbackMessage(
                    text = if (isAr) "تم إرسال طلب حذف القارئ وتأكيده عبر قاعدة البيانات." else "Delete requested.",
                    type = AdminFeedbackType.INFO
                )
            },
            onDismiss = { pendingDeleteReciter = null }
        )
    }
}
