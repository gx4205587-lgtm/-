package com.example.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.model.AdminSection
import com.example.model.AdminUndoHelper
import com.example.model.IslamicSeasonDoc
import com.example.model.IslamicSeasonPresets
import com.example.model.IslamicSeasonResolver
import com.example.model.SeasonActivationReason
import com.example.ui.admin.LiveThemePhonePreview
import com.example.ui.admin.SeasonEditorSheet
import com.example.ui.admin.SeasonQuickPreviewSheet
import com.example.ui.theme.parseSeasonColor

@Composable
fun IslamicSeasonsManagerSection(viewModel: MainViewModel) {
    val strings = appStrings()
    val isAr = strings.isArabic
    val seasonsUi by viewModel.seasonsState.collectAsStateWithLifecycle()
    val configUi by viewModel.appConfigState.collectAsStateWithLifecycle()
    val activeResolved by viewModel.activeSeasonTheme.collectAsStateWithLifecycle()
    val themePolicy by viewModel.themePolicyFlow.collectAsStateWithLifecycle()
    val globalPublished by viewModel.globalPublishedThemeFlow.collectAsStateWithLifecycle()
    val syncInfo by viewModel.themeSyncInfoFlow.collectAsStateWithLifecycle()
    val publishState by viewModel.themePublishState.collectAsStateWithLifecycle()
    val adminLogsUi by viewModel.adminLogsState.collectAsStateWithLifecycle()

    val remoteSeasons = (seasonsUi as? UiState.Success)?.data.orEmpty()
    val remoteKeys = remember(remoteSeasons) { remoteSeasons.map { it.seasonKey }.toSet() }
    val allSeasons = remember(remoteSeasons) { IslamicSeasonResolver.mergeWithPresets(remoteSeasons) }
    val config = (configUi as? UiState.Success)?.data
    val currentMode = config?.seasonMode ?: "auto"

    val allLogs = (adminLogsUi as? UiState.Success)?.data.orEmpty()
    val themeLogs = remember(allLogs) {
        allLogs.filter {
            it.section == AdminSection.THEMES.key ||
                it.targetCollection == "islamic_seasons" ||
                it.action.contains("season", ignoreCase = true) ||
                it.action.contains("theme_policy", ignoreCase = true)
        }.take(8)
    }
    val undoneLogIds = remember(allLogs) { AdminUndoHelper.undoneLogIds(allLogs) }

    var searchQuery by remember { mutableStateOf("") }
    var categoryFilter by remember { mutableStateOf("all") } // all, royal, occasions, seasons, moods, custom, enabled
    var editingSeason by remember { mutableStateOf<IslamicSeasonDoc?>(null) }
    var previewOnlySeason by remember { mutableStateOf<IslamicSeasonDoc?>(null) }
    var pendingDeleteSeason by remember { mutableStateOf<IslamicSeasonDoc?>(null) }

    val royalKeys = remember { setOf("emerald_gold", "black_gold", "islamic_turquoise", "classic_ivory", "midnight_navy", "nature_green") }
    val seasonalKeys = remember { setOf("spring", "summer", "autumn", "winter") }
    val moodKeys = remember { setOf("night_serenity", "daylight", "calm_reading", "default") }

    val filteredSeasons = remember(allSeasons, searchQuery, categoryFilter) {
        val q = searchQuery.trim()
        allSeasons.filter { s ->
            val matchesQuery = q.isBlank() ||
                s.nameAr.contains(q, ignoreCase = true) ||
                s.nameEn.contains(q, ignoreCase = true) ||
                s.seasonKey.contains(q, ignoreCase = true)
            val matchesCat = when (categoryFilter) {
                "royal" -> s.seasonKey in royalKeys
                "occasions" -> s.seasonKey !in seasonalKeys && s.seasonKey !in moodKeys && s.seasonKey !in royalKeys && s.seasonKey in IslamicSeasonPresets.builtInKeys
                "seasons" -> s.seasonKey in seasonalKeys
                "moods" -> s.seasonKey in moodKeys
                "custom" -> s.isCustomTheme || s.seasonKey !in IslamicSeasonPresets.builtInKeys
                "enabled" -> s.enabled
                else -> true
            }
            matchesQuery && matchesCat
        }
    }

    LazyColumn(
        contentPadding = PaddingValues(16.dp, 12.dp, 16.dp, 90.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Spotlight + Live Interactive Multi-Screen Phone Preview
        item {
            Card(
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f), RoundedCornerShape(22.dp))
                    .testTag("themes_manager_header")
            ) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            Icon(Icons.Filled.Palette, null, tint = MaterialTheme.colorScheme.primary)
                            Spacer(Modifier.width(8.dp))
                            Column {
                                Text(
                                    text = if (isAr) "إدارة الثيمات الإسلامية" else "Islamic Themes Manager",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                val reasonText = when (activeResolved.reason) {
                                    SeasonActivationReason.ADMIN_FORCED -> if (isAr) "مفروض من المدير للجميع" else "Forced by Admin"
                                    SeasonActivationReason.USER_MANUAL_OVERRIDE -> if (isAr) "تفضيل المستخدم الشخصي" else "User Manual Pin"
                                    SeasonActivationReason.MANUAL_OVERRIDE -> if (isAr) "مطبّق يدوياً من الإدارة" else "Admin Manual Override"
                                    SeasonActivationReason.SCHEDULED -> if (isAr) "مفعّل تلقائياً بالجدولة" else "Auto Scheduled"
                                    SeasonActivationReason.WEEKLY_FRIDAY -> if (isAr) "تفعيل تلقائي ليوم الجمعة" else "Weekly Friday"
                                    SeasonActivationReason.DEFAULT_FALLBACK -> if (isAr) "الثيم الأساسي" else "Default Theme"
                                }
                                Text(
                                    text = "${if (isAr) activeResolved.season.nameAr else activeResolved.season.nameEn} • $reasonText",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }

                    LiveThemePhonePreview(season = activeResolved.season, isArabic = isAr)

                    // Central Firestore `app_settings/theme` Live Sync Status & Controls
                    val syncStatusColor = when (syncInfo.status) {
                        com.example.model.ThemeSyncStatus.SYNCED_LIVE -> MaterialTheme.colorScheme.primary
                        com.example.model.ThemeSyncStatus.SYNCING -> MaterialTheme.colorScheme.secondary
                        com.example.model.ThemeSyncStatus.OFFLINE_CACHE -> MaterialTheme.colorScheme.tertiary
                        com.example.model.ThemeSyncStatus.ERROR -> MaterialTheme.colorScheme.error
                        else -> MaterialTheme.colorScheme.onSurfaceVariant
                    }
                    val syncStatusText = when (syncInfo.status) {
                        com.example.model.ThemeSyncStatus.SYNCED_LIVE -> if (isAr) "متزامن مباشرة مع Firebase ✓" else "Synced live with Firebase ✓"
                        com.example.model.ThemeSyncStatus.SYNCING -> if (isAr) "جارٍ المزامنة..." else "Syncing..."
                        com.example.model.ThemeSyncStatus.OFFLINE_CACHE -> if (isAr) "نسخة محلية (وضع عدم الاتصال)" else "Offline cache active"
                        com.example.model.ThemeSyncStatus.ERROR -> if (isAr) "خطأ في المزامنة السحابية" else "Cloud sync error"
                        else -> if (isAr) "في انتظار المزامنة" else "Waiting to sync"
                    }
                    val lastPubDate = remember(globalPublished?.publishedAtMs, isAr) {
                        val ms = globalPublished?.publishedAtMs ?: 0L
                        if (ms <= 0L) (if (isAr) "لم يُنشر بعد" else "Not published yet")
                        else java.text.SimpleDateFormat("yyyy-MM-dd HH:mm", java.util.Locale.US).format(java.util.Date(ms))
                    }
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        border = BorderStroke(1.dp, syncStatusColor.copy(alpha = 0.4f)),
                        modifier = Modifier.fillMaxWidth().testTag("global_theme_sync_status_card")
                    ) {
                        Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = syncStatusText,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = syncStatusColor
                                )
                                Text(
                                    text = "v${globalPublished?.themeVersion ?: 0}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Text(
                                text = if (globalPublished?.isPublished == true) {
                                    if (isAr) "المنشور حالياً للجميع: ${globalPublished!!.nameAr} • آخر نشر: $lastPubDate"
                                    else "Live for all: ${globalPublished!!.nameEn} • Last: $lastPubDate"
                                } else {
                                    if (isAr) "الحالة: غير منشور (يعمل الافتراضي/المناسبات) • آخر نشر: $lastPubDate"
                                    else "Status: Unpublished (default/seasonal active) • Last: $lastPubDate"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            if (globalPublished?.publishedByEmail?.isNotBlank() == true) {
                                Text(
                                    text = if (isAr) "الناشر: ${globalPublished!!.publishedByEmail}" else "By: ${globalPublished!!.publishedByEmail}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = if (isAr) "السماح للمستخدم باختيار ثيم خاص" else "Allow user custom theme",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.weight(1f)
                                )
                                Switch(
                                    checked = globalPublished?.allowUserThemeSelection ?: themePolicy.allowUserThemeSelection,
                                    onCheckedChange = { allowed -> viewModel.setAllowUserThemeSelectionAdmin(allowed) },
                                    modifier = Modifier.testTag("admin_quick_allow_user_theme_switch")
                                )
                            }
                        }
                    }

                    // Primary Admin Actions: Publish / Unpublish / Restore Previous / Preview
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        Button(
                            onClick = { viewModel.publishGlobalThemeAdmin(activeResolved.season) },
                            modifier = Modifier.weight(1f).testTag("publish_global_theme_btn"),
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp)
                        ) {
                            Icon(Icons.Filled.CloudUpload, null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(
                                if (isAr) "نشر للجميع" else "Publish All",
                                style = MaterialTheme.typography.labelSmall,
                                maxLines = 1
                            )
                        }
                        OutlinedButton(
                            onClick = { viewModel.unpublishGlobalThemeAdmin() },
                            enabled = globalPublished?.isPublished == true,
                            modifier = Modifier.weight(1f).testTag("unpublish_global_theme_btn"),
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp)
                        ) {
                            Icon(Icons.Filled.Close, null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(
                                if (isAr) "إلغاء النشر" else "Unpublish",
                                style = MaterialTheme.typography.labelSmall,
                                maxLines = 1
                            )
                        }
                    }

                    // Global Mode Switcher (Auto / Manual / Default)
                    Text(
                        text = if (isAr) "نظام التشغيل والأولوية العام" else "Global Theme Activation Mode",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        listOf(
                            "auto" to (if (isAr) "تلقائي" else "Auto"),
                            "manual" to (if (isAr) "يدوي" else "Manual"),
                            "default" to (if (isAr) "أساسي" else "Default")
                        ).forEach { (modeKey, label) ->
                            FilterChip(
                                selected = currentMode == modeKey,
                                onClick = {
                                    viewModel.saveSeasonModeAdmin(
                                        mode = modeKey,
                                        manualSeasonKey = if (modeKey == "manual") activeResolved.season.seasonKey else ""
                                    )
                                },
                                label = { Text(label, style = MaterialTheme.typography.labelSmall) },
                                modifier = Modifier.testTag("season_mode_$modeKey")
                            )
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        Button(
                            onClick = {
                                editingSeason = IslamicSeasonDoc(
                                    seasonKey = "custom_${System.currentTimeMillis() / 1000}",
                                    nameAr = "ثيم موسمي مخصص",
                                    nameEn = "Custom Seasonal Theme",
                                    greetingAr = "كل عام وأنتم بخير",
                                    greetingEn = "Blessed Occasion",
                                    enabled = true,
                                    priority = 65L,
                                    seasonDateType = "both",
                                    motifStyle = "stars_geometric",
                                    navStyle = "floating_pill",
                                    fontFamilyKey = "cairo",
                                    isCustomTheme = true
                                )
                            },
                            modifier = Modifier.weight(1f).testTag("create_custom_season_btn"),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp)
                        ) {
                            Icon(Icons.Filled.Add, null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(if (isAr) "إنشاء ثيم جديد" else "Create Theme", style = MaterialTheme.typography.labelSmall)
                        }
                        OutlinedButton(
                            onClick = { viewModel.seedDefaultSeasonsAdmin() },
                            modifier = Modifier.weight(1f).testTag("seed_seasons_btn"),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp)
                        ) {
                            Icon(Icons.Filled.CloudUpload, null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(if (isAr) "مزامنة القوالب (${IslamicSeasonPresets.allPresets.size})" else "Sync Presets", style = MaterialTheme.typography.labelSmall)
                        }
                    }

                    if (publishState.status != com.example.ui.theme.ThemePublishStatus.IDLE) {
                        val (bgCol, fgCol, labelPrefix) = when (publishState.status) {
                            com.example.ui.theme.ThemePublishStatus.PUBLISHING -> Triple(
                                MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f),
                                MaterialTheme.colorScheme.onSecondaryContainer,
                                if (isAr) "جارٍ النشر" else "Publishing"
                            )
                            com.example.ui.theme.ThemePublishStatus.PUBLISHED -> Triple(
                                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f),
                                MaterialTheme.colorScheme.onPrimaryContainer,
                                if (isAr) "تم النشر ✓" else "Published ✓"
                            )
                            com.example.ui.theme.ThemePublishStatus.SAVED_LOCAL -> Triple(
                                MaterialTheme.colorScheme.surfaceContainerHigh,
                                MaterialTheme.colorScheme.onSurface,
                                if (isAr) "محفوظ محلياً" else "Saved locally"
                            )
                            com.example.ui.theme.ThemePublishStatus.FAILED -> Triple(
                                MaterialTheme.colorScheme.errorContainer,
                                MaterialTheme.colorScheme.onErrorContainer,
                                if (isAr) "فشل النشر ✗" else "Publish failed ✗"
                            )
                            else -> Triple(
                                MaterialTheme.colorScheme.surfaceContainerHigh,
                                MaterialTheme.colorScheme.onSurface,
                                ""
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = bgCol,
                            modifier = Modifier.fillMaxWidth().testTag("theme_publish_status_banner")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Column(Modifier.weight(1f)) {
                                    Text(
                                        text = labelPrefix,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = fgCol
                                    )
                                    val detail = if (isAr) publishState.messageAr else publishState.messageEn
                                    if (detail.isNotBlank()) {
                                        Text(
                                            text = detail,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = fgCol.copy(alpha = 0.9f),
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                                if (publishState.status == com.example.ui.theme.ThemePublishStatus.FAILED && publishState.canRetry) {
                                    TextButton(
                                        onClick = { viewModel.retryLastThemePublish() },
                                        modifier = Modifier.testTag("theme_publish_retry_btn")
                                    ) {
                                        Text(if (isAr) "إعادة المحاولة" else "Retry", color = fgCol, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedButton(
                            onClick = { viewModel.restorePreviousThemeAdmin() },
                            modifier = Modifier.weight(1f).testTag("restore_previous_global_theme_btn")
                        ) {
                            Icon(Icons.Filled.Restore, null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(if (isAr) "استعادة السابق" else "Restore Prev", style = MaterialTheme.typography.labelSmall, maxLines = 1)
                        }
                        OutlinedButton(
                            onClick = { viewModel.saveSeasonModeAdmin("default", "") },
                            modifier = Modifier.weight(1f).testTag("reset_default_theme_btn")
                        ) {
                            Text(if (isAr) "الأساسي للجميع" else "Default All", style = MaterialTheme.typography.labelSmall, maxLines = 1)
                        }
                    }
                }
            }
        }

        // Theme Visibility, Priority, Forced Override & Separate Mushaf Theme Policy
        item {
            com.example.ui.admin.AdminThemePolicyPanel(
                currentPolicy = themePolicy,
                allThemes = allSeasons,
                isAr = isAr,
                onSavePolicy = { draft, done ->
                    viewModel.saveThemePolicyAdmin(draft) { ok, _, _ -> done(ok) }
                },
                onRestorePrevious = { viewModel.restorePreviousThemeAdmin() }
            )
        }

        // Search + Category Filters
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text(if (isAr) "ابحث عن ثيم أو مناسبة..." else "Search themes or occasions...") },
                    leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                    trailingIcon = {
                        if (searchQuery.isNotBlank()) {
                            IconButton(onClick = { searchQuery = "" }) {
                                Icon(Icons.Filled.Close, contentDescription = if (isAr) "مسح" else "Clear")
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth().testTag("themes_search_input")
                )

                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf(
                        "all" to (if (isAr) "الكل (${allSeasons.size})" else "All (${allSeasons.size})"),
                        "royal" to (if (isAr) "ملكية وكلاسيكية" else "Royal & Classic"),
                        "occasions" to (if (isAr) "مناسبات إسلامية" else "Occasions"),
                        "seasons" to (if (isAr) "الفصول الأربعة" else "Seasons"),
                        "moods" to (if (isAr) "قراءة وراحة" else "Reading"),
                        "custom" to (if (isAr) "مخصصة" else "Custom"),
                        "enabled" to (if (isAr) "المفعّل فقط" else "Enabled")
                    ).forEach { (key, label) ->
                        FilterChip(
                            selected = categoryFilter == key,
                            onClick = { categoryFilter = key },
                            label = { Text(label, style = MaterialTheme.typography.labelSmall) },
                            modifier = Modifier.testTag("themes_filter_$key")
                        )
                    }
                }
            }
        }

        // Season List
        items(filteredSeasons, key = { it.seasonKey }) { s ->
            val primary = parseSeasonColor(s.primaryHex, Color(0xFF0B6E4F))
            val secondary = parseSeasonColor(s.secondaryHex, Color(0xFFD4AF37))
            val isActiveNow = activeResolved.season.seasonKey == s.seasonKey
            val isSynced = s.seasonKey in remoteKeys
            val conflicts = remember(s, allSeasons) { IslamicSeasonResolver.detectScheduleConflicts(s, allSeasons) }

            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(
                    containerColor = if (isActiveNow) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                    else MaterialTheme.colorScheme.surfaceContainerLowest
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(
                        width = if (isActiveNow) 1.5.dp else 1.dp,
                        color = if (isActiveNow) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline.copy(alpha = 0.4f),
                        shape = RoundedCornerShape(18.dp)
                    )
                    .testTag("season_card_${s.seasonKey}")
            ) {
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(Brush.linearGradient(listOf(primary, secondary)))
                        )
                        Spacer(Modifier.width(10.dp))
                        Column(Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(
                                    text = if (isAr) s.nameAr else s.nameEn,
                                    fontWeight = FontWeight.Bold,
                                    style = MaterialTheme.typography.titleSmall,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f, fill = false)
                                )
                                if (isActiveNow) {
                                    Icon(Icons.Filled.CheckCircle, contentDescription = if (isAr) "نشط حالياً" else "Active", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
                                }
                                if (conflicts.isNotEmpty()) {
                                    Icon(Icons.Filled.Warning, contentDescription = if (isAr) "تداخل جدول" else "Overlap", tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(16.dp))
                                }
                            }
                            val scheduleLabel = buildString {
                                when {
                                    s.isWeeklyFriday -> append(if (isAr) "كل جمعة" else "Every Friday")
                                    s.hijriMonth in 1L..12L -> append(if (isAr) "هجري ${s.hijriMonth}/${s.hijriStartDay}-${s.hijriEndDay}" else "Hijri ${s.hijriMonth}/${s.hijriStartDay}-${s.hijriEndDay}")
                                    s.startDate.isNotBlank() && s.endDate.isNotBlank() -> append("${s.startDate} → ${s.endDate}")
                                    else -> append(if (isAr) "يدوي / بدون تاريخ" else "Manual / Undated")
                                }
                                if (s.startTime.isNotBlank() && s.endTime.isNotBlank()) {
                                    append(" (${s.startTime}-${s.endTime})")
                                }
                            }
                            Text(
                                text = "${if (isAr) "أولوية" else "Priority"} ${s.priority} • $scheduleLabel",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                            if (s.seasonKey == "mawlid" && !s.enabled) {
                                Text(
                                    text = if (isAr) "معطّل افتراضياً — يتطلب تفعيل المدير يدوياً" else "Disabled by default — requires explicit admin enable",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Switch(
                            checked = s.enabled,
                            onCheckedChange = { checked -> viewModel.toggleSeasonEnabledAdmin(s, checked) },
                            modifier = Modifier.testTag("toggle_season_${s.seasonKey}")
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(2.dp), verticalAlignment = Alignment.CenterVertically) {
                            OutlinedButton(
                                onClick = { viewModel.publishGlobalThemeAdmin(s) },
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp),
                                modifier = Modifier.testTag("apply_season_${s.seasonKey}")
                            ) {
                                Text(if (isAr) "نشر للجميع" else "Publish", style = MaterialTheme.typography.labelSmall)
                            }
                            IconButton(
                                onClick = { previewOnlySeason = s },
                                modifier = Modifier.size(48.dp)
                            ) {
                                Icon(Icons.Filled.Visibility, contentDescription = if (isAr) "معاينة" else "Preview", tint = MaterialTheme.colorScheme.primary)
                            }
                            IconButton(
                                onClick = { editingSeason = s },
                                modifier = Modifier.size(48.dp)
                            ) {
                                Icon(Icons.Filled.Edit, contentDescription = if (isAr) "تعديل" else "Edit", tint = MaterialTheme.colorScheme.secondary)
                            }
                            IconButton(
                                onClick = {
                                    editingSeason = s.copy(
                                        id = "",
                                        seasonKey = "${s.seasonKey}_copy_${System.currentTimeMillis() % 10000}",
                                        nameAr = "${s.nameAr} (نسخة)",
                                        nameEn = "${s.nameEn} (Copy)",
                                        enabled = false,
                                        isCustomTheme = true
                                    )
                                },
                                modifier = Modifier.size(48.dp)
                            ) {
                                Icon(Icons.Filled.ContentCopy, contentDescription = if (isAr) "استنساخ" else "Duplicate", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                        if (isSynced && s.seasonKey !in IslamicSeasonPresets.builtInKeys) {
                            IconButton(
                                onClick = { pendingDeleteSeason = s },
                                modifier = Modifier.size(48.dp).testTag("admin_delete_season_${s.seasonKey}")
                            ) {
                                Icon(Icons.Filled.Delete, contentDescription = if (isAr) "حذف" else "Delete", tint = MaterialTheme.colorScheme.error)
                            }
                        } else if (isSynced) {
                            Text(
                                text = if (isAr) "سحابي ✓" else "Cloud ✓",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }
        }

        // Theme Change Audit History & 1-Tap Undo
        if (themeLogs.isNotEmpty()) {
            item {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth().testTag("themes_audit_history_card")
                ) {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(Icons.Filled.History, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                            Text(
                                text = if (isAr) "سجل تعديلات الثيمات" else "Theme Change History",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        themeLogs.forEach { log ->
                            val canUndo = log.canUndo && log.id !in undoneLogIds && log.action != "undo_change"
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(Modifier.weight(1f)) {
                                    Text("${log.action}: ${log.target}", style = MaterialTheme.typography.labelMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text(log.actorEmail.ifBlank { log.actorUid }, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                                }
                                if (canUndo) {
                                    TextButton(onClick = { viewModel.undoAdminChange(log) }) {
                                        Text(if (isAr) "تراجع" else "Undo", style = MaterialTheme.typography.labelSmall)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    previewOnlySeason?.let { season ->
        SeasonQuickPreviewSheet(
            season = season,
            allSeasons = allSeasons,
            isArabic = isAr,
            onDismiss = { previewOnlySeason = null },
            onPublishNow = {
                viewModel.publishGlobalThemeAdmin(season)
                previewOnlySeason = null
            },
            onEdit = {
                previewOnlySeason = null
                editingSeason = season
            }
        )
    }

    editingSeason?.let { initial ->
        SeasonEditorSheet(
            initial = initial,
            allSeasons = allSeasons,
            isArabic = isAr,
            onDismiss = { editingSeason = null },
            onSave = { updated ->
                viewModel.saveSeasonAdmin(updated)
                editingSeason = null
            },
            onPublishNow = { updated ->
                viewModel.publishGlobalThemeAdmin(updated)
                editingSeason = null
            }
        )
    }

    pendingDeleteSeason?.let { s ->
        com.example.ui.admin.AdminConfirmDeleteDialog(
            isArabic = isAr,
            itemLabel = if (isAr) s.nameAr else s.nameEn.ifBlank { s.nameAr },
            onConfirm = {
                viewModel.deleteSeasonAdmin(s.seasonKey)
                pendingDeleteSeason = null
            },
            onDismiss = { pendingDeleteSeason = null }
        )
    }
}
