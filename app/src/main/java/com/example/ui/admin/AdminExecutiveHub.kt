package com.example.ui.admin

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.Feedback
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.LocationCity
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Mosque
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Radio
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SettingsApplications
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.model.AdminAuditLogDoc
import com.example.model.AdminSection
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class AdminHubCategory(
    val key: String,
    val titleAr: String,
    val titleEn: String,
    val subtitleAr: String,
    val subtitleEn: String,
    val icon: ImageVector,
    val sections: List<AdminSection>
)

object AdminHubCategories {
    val all: List<AdminHubCategory> = listOf(
        AdminHubCategory(
            key = "stats_reports",
            titleAr = "الرئيسية والإحصائيات",
            titleEn = "Overview & Analytics",
            subtitleAr = "تحليل الزوار، تقارير الجودة وفحص الأزرار",
            subtitleEn = "Visitor analytics & quality audit report",
            icon = Icons.Filled.Analytics,
            sections = listOf(
                AdminSection.ANALYTICS,
                AdminSection.AUDIT_REPORT
            )
        ),
        AdminHubCategory(
            key = "users_permissions",
            titleAr = "المستخدمون والصلاحيات والمميزات",
            titleEn = "Users, Roles & Features",
            subtitleAr = "إدارة المستخدمين، صلاحيات المشرفين، المميزات والبلاغات",
            subtitleEn = "Users, admin roles, feature flags & reports",
            icon = Icons.Filled.AdminPanelSettings,
            sections = listOf(
                AdminSection.USERS,
                AdminSection.FEATURE_FLAGS,
                AdminSection.REPORTS
            )
        ),
        AdminHubCategory(
            key = "content_audio",
            titleAr = "المصحف والصوتيات والتنزيلات",
            titleEn = "Quran, Audio & Downloads",
            subtitleAr = "المصحف والتفسير، القراء، الإذاعات، التنزيلات والمكتبة",
            subtitleEn = "Mushaf, reciters, radio, downloads & library",
            icon = Icons.Filled.MenuBook,
            sections = listOf(
                AdminSection.MUSHAF,
                AdminSection.RECITERS,
                AdminSection.RADIO,
                AdminSection.AUDIO_DIAGNOSTICS,
                AdminSection.ENCYCLOPEDIA
            )
        ),
        AdminHubCategory(
            key = "prayer_weather",
            titleAr = "مواقيت الصلاة والمدن والطقس",
            titleEn = "Prayer, Cities & Weather",
            subtitleAr = "الصلاة، المدن، الأذان، رمضان، التقويم والطقس",
            subtitleEn = "Prayer times, cities, adhan, Ramadan & weather",
            icon = Icons.Filled.Mosque,
            sections = listOf(
                AdminSection.PRAYER_SETTINGS,
                AdminSection.CITIES,
                AdminSection.ADHAN_MANAGER,
                AdminSection.WEATHER,
                AdminSection.RAMADAN_COUNTDOWN,
                AdminSection.RAMADAN_IMSAKIYAH,
                AdminSection.ISLAMIC_CALENDAR
            )
        ),
        AdminHubCategory(
            key = "appearance_updates",
            titleAr = "الثيمات والتنبيهات والتحديثات",
            titleEn = "Themes, Alerts & Updates",
            subtitleAr = "الثيمات، تخصيص الواجهات، الإشعارات وإصدارات التطبيق",
            subtitleEn = "Themes, home layout, push alerts & releases",
            icon = Icons.Filled.Palette,
            sections = listOf(
                AdminSection.THEMES,
                AdminSection.HOME_LAYOUT,
                AdminSection.HOME_TICKER,
                AdminSection.BRAND_LOGO,
                AdminSection.NOTIFICATIONS,
                AdminSection.APP_UPDATES
            )
        ),
        AdminHubCategory(
            key = "system_audit",
            titleAr = "سجل نشاط المديرين والنظام",
            titleEn = "Activity Log & System",
            subtitleAr = "تتبع العمليات، التراجع السريع والأمان",
            subtitleEn = "Immutable activity log & rollback",
            icon = Icons.Filled.History,
            sections = listOf(
                AdminSection.AUDIT
            )
        )
    )

    fun iconForSection(section: AdminSection): ImageVector = when (section) {
        AdminSection.ANALYTICS -> Icons.Filled.Analytics
        AdminSection.THEMES -> Icons.Filled.Palette
        AdminSection.ISLAMIC_CALENDAR -> Icons.Filled.CalendarMonth
        AdminSection.CITIES -> Icons.Filled.LocationCity
        AdminSection.PRAYER_SETTINGS -> Icons.Filled.Schedule
        AdminSection.RAMADAN_COUNTDOWN -> Icons.Filled.CalendarMonth
        AdminSection.RAMADAN_IMSAKIYAH -> Icons.Filled.Schedule
        AdminSection.ADHAN_MANAGER -> Icons.Filled.NotificationsActive
        AdminSection.NOTIFICATIONS -> Icons.Filled.NotificationsActive
        AdminSection.WEATHER -> Icons.Filled.WbSunny
        AdminSection.RADIO -> Icons.Filled.Radio
        AdminSection.AUDIO_DIAGNOSTICS -> Icons.Filled.CloudDownload
        AdminSection.RECITERS -> Icons.Filled.RecordVoiceOver
        AdminSection.MUSHAF -> Icons.Filled.MenuBook
        AdminSection.ENCYCLOPEDIA -> Icons.Filled.MenuBook
        AdminSection.APP_UPDATES -> Icons.Filled.SystemUpdate
        AdminSection.REPORTS -> Icons.Filled.Feedback
        AdminSection.USERS -> Icons.Filled.AdminPanelSettings
        AdminSection.AUDIT -> Icons.Filled.History
        AdminSection.FEATURE_FLAGS -> Icons.Filled.Tune
        AdminSection.HOME_LAYOUT -> Icons.Filled.Palette
        AdminSection.HOME_TICKER -> Icons.Filled.NotificationsActive
        AdminSection.BRAND_LOGO -> Icons.Filled.Verified
        AdminSection.AUDIT_REPORT -> Icons.Filled.Verified
    }

    fun displayTitle(section: AdminSection, isAr: Boolean): String = when (section) {
        AdminSection.AUDIO_DIAGNOSTICS -> if (isAr) "إدارة التنزيلات وتشخيص الصوت" else "Downloads & Audio Diagnostics"
        AdminSection.USERS -> if (isAr) "المستخدمون والصلاحيات" else "Users & Permissions"
        AdminSection.MUSHAF -> if (isAr) "إدارة المصحف والتفسير" else "Mushaf & Tafsir"
        AdminSection.RECITERS -> if (isAr) "إدارة القراء والتلاوات" else "Reciters & Audio"
        AdminSection.ENCYCLOPEDIA -> if (isAr) "إدارة المحتوى والأقسام" else "Content & Library"
        AdminSection.APP_UPDATES -> if (isAr) "التحديثات وروابط التطبيق" else "Updates & Links"
        AdminSection.AUDIT -> if (isAr) "سجل نشاط المديرين" else "Admin Activity Log"
        AdminSection.THEMES -> if (isAr) "إدارة الثيمات" else "Themes Manager"
        AdminSection.PRAYER_SETTINGS -> if (isAr) "إدارة مواقيت الصلاة" else "Prayer Times"
        else -> if (isAr) section.titleAr else section.titleEn
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AdminExecutiveHubOverview(
    isAr: Boolean,
    configVersion: Long,
    reciterCount: Int,
    radioCount: Int,
    openReportsCount: Int,
    visibleSections: List<AdminSection>,
    onSelectSection: (AdminSection) -> Unit,
    modifier: Modifier = Modifier,
    adminName: String = "",
    isBootstrapAdmin: Boolean = false,
    usersCount: Int = 0,
    downloadsCount: Int = 0,
    maintenanceEnabled: Boolean = false,
    recentLogs: List<AdminAuditLogDoc> = emptyList(),
    categoriesOrder: List<String> = emptyList(),
    onOpenAppSettings: (() -> Unit)? = null,
    onOpenDownloadsCenter: (() -> Unit)? = null
) {
    var searchQuery by remember { mutableStateOf("") }
    val dateFmt = remember { SimpleDateFormat("MM-dd HH:mm", Locale.US) }

    val orderedCategories = remember(categoriesOrder) {
        if (categoriesOrder.isEmpty()) AdminHubCategories.all
        else {
            val byKey = AdminHubCategories.all.associateBy { it.key }
            val explicit = categoriesOrder.mapNotNull { byKey[it] }
            val remaining = AdminHubCategories.all.filter { it.key !in categoriesOrder }
            explicit + remaining
        }
    }

    val filteredCategories = remember(orderedCategories, visibleSections, searchQuery) {
        val q = searchQuery.trim().lowercase(Locale.getDefault())
        orderedCategories.mapNotNull { cat ->
            val allowed = cat.sections.filter { it in visibleSections }
            val matched = if (q.isBlank()) allowed else allowed.filter { sec ->
                AdminHubCategories.displayTitle(sec, true).lowercase().contains(q) ||
                    AdminHubCategories.displayTitle(sec, false).lowercase().contains(q) ||
                    sec.titleAr.lowercase().contains(q) ||
                    sec.key.lowercase().contains(q)
            }
            if (matched.isEmpty()) null else cat to matched
        }
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(AdminColors.Canvas),
        contentAlignment = Alignment.TopCenter
    ) {
        val isWide = maxWidth >= 820.dp
        val isMedium = maxWidth >= 560.dp

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 1180.dp)
                .testTag("admin_executive_hub"),
            contentPadding = PaddingValues(
                horizontal = if (isWide) 24.dp else 16.dp,
                vertical = 18.dp
            ),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            // 1. Luxury Executive Emerald & Gold Hero Card
            item(key = "admin_hub_hero") {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(22.dp))
                        .background(AdminColors.HeroGradient)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = if (isWide) 28.dp else 20.dp, vertical = 22.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.Top
                        ) {
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(50),
                                        color = AdminColors.GoldPrimary.copy(alpha = 0.22f),
                                        border = BorderStroke(1.dp, AdminColors.GoldLight.copy(alpha = 0.65f))
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.Shield,
                                                contentDescription = null,
                                                tint = AdminColors.GoldLight,
                                                modifier = Modifier.size(14.dp)
                                            )
                                            Text(
                                                text = if (isBootstrapAdmin) {
                                                    if (isAr) "المدير الرئيسي" else "Super Admin"
                                                } else {
                                                    if (isAr) "مشرف لوحة الإدارة" else "Admin Operator"
                                                },
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = AdminColors.GoldLight
                                            )
                                        }
                                    }
                                    if (maintenanceEnabled) {
                                        Surface(
                                            shape = RoundedCornerShape(50),
                                            color = AdminColors.Danger.copy(alpha = 0.85f)
                                        ) {
                                            Text(
                                                text = if (isAr) "وضع الصيانة مفعّل" else "Maintenance ON",
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = Color.White,
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                            )
                                        }
                                    }
                                }
                                Text(
                                    text = if (isAr) {
                                        if (adminName.isNotBlank()) "أهلاً بك، $adminName" else "مركز القيادة التنفيذي — نور الهجرين"
                                    } else {
                                        if (adminName.isNotBlank()) "Welcome, $adminName" else "Executive Admin Hub"
                                    },
                                    style = MaterialTheme.typography.headlineMedium,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = Color.White
                                )
                                Text(
                                    text = if (isAr)
                                        "بيئة إدارة مستقلة بالكامل عن واجهة المستخدمين والزوار • جميع العمليات مؤكدة عبر Firestore"
                                    else
                                        "Isolated admin console • Every action is confirmed via Firestore",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = AdminColors.OnDarkSecondary
                                )
                            }
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = Color.White.copy(alpha = 0.14f),
                                border = BorderStroke(1.dp, AdminColors.GoldLight.copy(alpha = 0.55f))
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.CloudDone,
                                        contentDescription = null,
                                        tint = AdminColors.GoldLight,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = "v$configVersion",
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = Color.White
                                    )
                                }
                            }
                        }

                        // Thin luxury gold divider
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(1.5.dp)
                                .background(AdminColors.GoldShimmerBrush)
                        )

                        // Quick Executive Actions
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            if (AdminSection.NOTIFICATIONS in visibleSections) {
                                HeroQuickChip(
                                    icon = Icons.Filled.NotificationsActive,
                                    label = if (isAr) "إرسال إشعار" else "Send Alert",
                                    onClick = { onSelectSection(AdminSection.NOTIFICATIONS) }
                                )
                            }
                            if (AdminSection.RECITERS in visibleSections) {
                                HeroQuickChip(
                                    icon = Icons.Filled.RecordVoiceOver,
                                    label = if (isAr) "إدارة القراء" else "Reciters",
                                    onClick = { onSelectSection(AdminSection.RECITERS) }
                                )
                            }
                            if (AdminSection.THEMES in visibleSections) {
                                HeroQuickChip(
                                    icon = Icons.Filled.Palette,
                                    label = if (isAr) "الثيمات" else "Themes",
                                    onClick = { onSelectSection(AdminSection.THEMES) }
                                )
                            }
                            if (onOpenDownloadsCenter != null) {
                                HeroQuickChip(
                                    icon = Icons.Filled.CloudDownload,
                                    label = if (isAr) "إدارة التنزيلات" else "Downloads",
                                    onClick = onOpenDownloadsCenter
                                )
                            }
                            if (onOpenAppSettings != null) {
                                HeroQuickChip(
                                    icon = Icons.Filled.Settings,
                                    label = if (isAr) "إعدادات التطبيق" else "App Settings",
                                    onClick = onOpenAppSettings
                                )
                            }
                        }
                    }
                }
            }

            // 2. Large Executive KPI Cards
            item(key = "admin_hub_kpis") {
                val kpis = listOf(
                    Triple(
                        "$reciterCount",
                        if (isAr) "القراء المعتمدون" else "Reciters",
                        Triple(Icons.Filled.RecordVoiceOver, AdminBadgeTone.EMERALD, AdminSection.RECITERS)
                    ),
                    Triple(
                        "$radioCount",
                        if (isAr) "الإذاعات المباشرة" else "Radio Stations",
                        Triple(Icons.Filled.Radio, AdminBadgeTone.INFO, AdminSection.RADIO)
                    ),
                    Triple(
                        "${visibleSections.size}",
                        if (isAr) "الأقسام المتاحة" else "Active Sections",
                        Triple(Icons.Filled.SettingsApplications, AdminBadgeTone.GOLD, null)
                    ),
                    Triple(
                        "$openReportsCount",
                        if (isAr) "بلاغات مفتوحة" else "Open Reports",
                        Triple(
                            Icons.Filled.Feedback,
                            if (openReportsCount > 0) AdminBadgeTone.DANGER else AdminBadgeTone.EMERALD,
                            AdminSection.REPORTS
                        )
                    ),
                    Triple(
                        "$usersCount",
                        if (isAr) "المستخدمون المسجلون" else "Registered Users",
                        Triple(Icons.Filled.Groups, AdminBadgeTone.EMERALD, AdminSection.USERS)
                    ),
                    Triple(
                        "$downloadsCount",
                        if (isAr) "عمليات التنزيل" else "Downloads",
                        Triple(Icons.Filled.CloudDownload, AdminBadgeTone.GOLD, AdminSection.AUDIO_DIAGNOSTICS)
                    )
                )
                val cols = if (isWide) 3 else 2
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    kpis.chunked(cols).forEach { rowItems ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            rowItems.forEach { (value, label, meta) ->
                                val (icon, tone, targetSec) = meta
                                AdminKpiCard(
                                    value = value,
                                    label = label,
                                    icon = icon,
                                    tone = tone,
                                    goldAccent = tone == AdminBadgeTone.GOLD,
                                    onClick = targetSec?.takeIf { it in visibleSections }?.let { sec ->
                                        { onSelectSection(sec) }
                                    },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            repeat(cols - rowItems.size) {
                                Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }
            }

            // 3. Global Instant Section Search
            item(key = "admin_hub_search") {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = {
                        Text(
                            if (isAr) "ابحث في أقسام لوحة الإدارة (القراء، الطقس، الصلاحيات، الثيمات...)"
                            else "Search admin sections...",
                            color = AdminColors.InkMuted
                        )
                    },
                    leadingIcon = {
                        Icon(Icons.Filled.Search, contentDescription = null, tint = AdminColors.EmeraldPrimary)
                    },
                    trailingIcon = {
                        if (searchQuery.isNotBlank()) {
                            IconButton(onClick = { searchQuery = "" }) {
                                Icon(Icons.Filled.Close, contentDescription = "مسح")
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = AdminColors.EmeraldPrimary,
                        unfocusedBorderColor = AdminColors.BorderHairline,
                        focusedContainerColor = AdminColors.SurfaceCard,
                        unfocusedContainerColor = AdminColors.SurfaceCard
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("admin_hub_search_input")
                )
            }

            // 4. Recent Activity Snapshot (only when audit logs exist and not filtering)
            if (recentLogs.isNotEmpty() && searchQuery.isBlank() && AdminSection.AUDIT in visibleSections) {
                item(key = "admin_hub_recent_activity") {
                    AdminSectionCard(goldBorder = false) {
                        AdminToolbarHeader(
                            icon = Icons.Filled.History,
                            title = if (isAr) "آخر نشاط المديرين" else "Recent Admin Activity",
                            subtitle = if (isAr) "سجل فوري غير قابل للحذف لتتبع جميع العمليات" else "Live immutable activity stream",
                            trailing = {
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = AdminColors.EmeraldSoft,
                                    onClick = { onSelectSection(AdminSection.AUDIT) },
                                    modifier = Modifier.heightIn(min = 40.dp)
                                ) {
                                    Text(
                                        text = if (isAr) "عرض السجل" else "View All",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = AdminColors.EmeraldPrimary,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                                    )
                                }
                            }
                        )
                        AdminGoldDivider()
                        recentLogs.take(3).forEachIndexed { idx, log ->
                            val timeText = log.createdAt?.toDate()?.let { dateFmt.format(Date(it.time)) }.orEmpty()
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clip(CircleShape)
                                        .background(AdminColors.GoldSoft),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.CheckCircle,
                                        contentDescription = null,
                                        tint = AdminColors.GoldDark,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "${log.action} • ${log.target}",
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = FontWeight.Bold,
                                        color = AdminColors.InkPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${log.actorEmail.ifBlank { log.actorUid }}${if (timeText.isNotBlank()) " • $timeText" else ""}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = AdminColors.InkMuted,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                if (log.section.isNotBlank()) {
                                    AdminStatusBadge(text = log.section, tone = AdminBadgeTone.NEUTRAL)
                                }
                            }
                            if (idx < recentLogs.take(3).lastIndex) {
                                AdminGoldDivider()
                            }
                        }
                    }
                }
            }

            // 5. Categorized Section Cards Grid
            if (filteredCategories.isEmpty()) {
                item(key = "admin_hub_empty_search") {
                    AdminEmptyStateCard(
                        icon = Icons.Filled.Search,
                        title = if (isAr) "لا توجد أقسام مطابقة" else "No matching sections",
                        subtitle = if (isAr) "جرّب البحث باسم آخر مثل القراء أو الطقس أو الثيمات." else "Try a different keyword."
                    )
                }
            } else {
                filteredCategories.forEach { (category, catSections) ->
                    item(key = "admin_cat_${category.key}") {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(36.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(AdminColors.EmeraldPrimary),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = category.icon,
                                            contentDescription = null,
                                            tint = AdminColors.GoldLight,
                                            modifier = Modifier.size(19.dp)
                                        )
                                    }
                                    Column {
                                        Text(
                                            text = if (isAr) category.titleAr else category.titleEn,
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = AdminColors.InkPrimary
                                        )
                                        Text(
                                            text = if (isAr) category.subtitleAr else category.subtitleEn,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = AdminColors.InkSecondary
                                        )
                                    }
                                }
                                AdminStatusBadge(text = "${catSections.size}", tone = AdminBadgeTone.GOLD)
                            }

                            val cols = when {
                                isWide -> 3
                                isMedium -> 2
                                else -> 2
                            }
                            catSections.chunked(cols).forEach { rowItems ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    rowItems.forEach { section ->
                                        AdminSectionGridTile(
                                            section = section,
                                            isAr = isAr,
                                            onClick = { onSelectSection(section) },
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                    repeat(cols - rowItems.size) {
                                        Spacer(modifier = Modifier.weight(1f))
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 6. Special Dedicated Tools Strip (App Settings & Downloads Center)
            if ((onOpenAppSettings != null || onOpenDownloadsCenter != null) && searchQuery.isBlank()) {
                item(key = "admin_hub_system_shortcuts") {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        if (onOpenDownloadsCenter != null) {
                            AdminSpecialToolTile(
                                icon = Icons.Filled.CloudDownload,
                                title = if (isAr) "إدارة التنزيلات" else "Downloads Manager",
                                subtitle = if (isAr) "الإحصائيات وتوزيع الجودات" else "Stats & quality breakdown",
                                onClick = onOpenDownloadsCenter,
                                modifier = Modifier.weight(1f)
                            )
                        }
                        if (onOpenAppSettings != null) {
                            AdminSpecialToolTile(
                                icon = Icons.Filled.Settings,
                                title = if (isAr) "إعدادات التطبيق" else "App Settings",
                                subtitle = if (isAr) "وضع الصيانة والإعلان العام" else "Maintenance & announcements",
                                onClick = onOpenAppSettings,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }

            item { Spacer(Modifier.height(24.dp)) }
        }
    }
}

@Composable
private fun HeroQuickChip(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = Color.White.copy(alpha = 0.14f),
        border = BorderStroke(1.dp, AdminColors.GoldLight.copy(alpha = 0.45f)),
        onClick = onClick,
        modifier = Modifier.heightIn(min = 48.dp)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(icon, contentDescription = null, tint = AdminColors.GoldLight, modifier = Modifier.size(18.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = Color.White,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun AdminSectionGridTile(
    section: AdminSection,
    isAr: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(18.dp)
    Surface(
        shape = shape,
        color = AdminColors.SurfaceCard,
        border = BorderStroke(1.dp, AdminColors.BorderHairline),
        shadowElevation = 2.dp,
        modifier = modifier
            .heightIn(min = 92.dp)
            .clip(shape)
            .clickable(role = Role.Button, onClick = onClick)
            .testTag("admin_tab_${section.key}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(13.dp))
                    .background(AdminColors.EmeraldSoft),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = AdminHubCategories.iconForSection(section),
                    contentDescription = null,
                    tint = AdminColors.EmeraldPrimary,
                    modifier = Modifier.size(22.dp)
                )
            }
            Text(
                text = AdminHubCategories.displayTitle(section, isAr),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = AdminColors.InkPrimary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun AdminSpecialToolTile(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(18.dp)
    Surface(
        shape = shape,
        color = AdminColors.GoldSoft,
        border = BorderStroke(1.2.dp, AdminColors.GoldBorder),
        modifier = modifier
            .heightIn(min = 84.dp)
            .clip(shape)
            .clickable(role = Role.Button, onClick = onClick)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(AdminColors.GoldPrimary),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = AdminColors.SidebarDeep, modifier = Modifier.size(22.dp))
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.ExtraBold, color = AdminColors.InkPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(subtitle, style = MaterialTheme.typography.labelSmall, color = AdminColors.GoldDark, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, tint = AdminColors.GoldDark, modifier = Modifier.size(18.dp))
        }
    }
}
