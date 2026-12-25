package com.example.ui.admin

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.model.HomeTickerConfig
import com.example.model.HomeTickerFilter
import com.example.model.HomeTickerItem
import com.example.model.TickerAudience
import com.example.model.TickerContentType
import com.example.model.TickerDirection
import com.example.model.TickerDisplayMode
import com.example.model.TickerLinkTarget
import com.example.model.TickerSpeed
import com.example.ui.HomeTicker
import com.example.ui.MainViewModel
import com.example.ui.parseTickerColor
import com.example.ui.tickerIconForKey

private val TICKER_BG_PRESETS = listOf(
    "#0B3B2E", "#064E3B", "#1E3A5F", "#4A2C2A", "#1F2937", "#FFFDF7"
)
private val TICKER_TEXT_PRESETS = listOf(
    "#FDF8EC", "#FFFFFF", "#F8E3A3", "#0B3B2E", "#1F2937"
)
private val TICKER_ICON_PRESETS = listOf(
    "#E5B94E", "#FBBF24", "#6EE7B7", "#FFFFFF", "#0B6E4F"
)
private val TICKER_ICON_KEYS = listOf(
    "campaign", "menu_book", "auto_stories", "schedule",
    "volunteer_activism", "nights_stay", "system_update",
    "admin", "new_releases", "notifications"
)

/**
 * Isolated Luxury Admin section: «إدارة الشريط المتحرك»
 * Complete control over ticker config, live preview, scheduling, audience targeting,
 * priorities, ordering, custom colors, icons, safe links, and Firestore-confirmed CRUD.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AdminHomeTickerSection(
    viewModel: MainViewModel,
    isAr: Boolean
) {
    val bundle by viewModel.homeTickerBundleFlow.collectAsStateWithLifecycle()
    val remoteConfig = bundle.config
    val items = bundle.items

    var draftConfig by remember { mutableStateOf(remoteConfig) }
    var isSavingConfig by remember { mutableStateOf(false) }
    var isSavingItem by remember { mutableStateOf(false) }
    var feedback by remember { mutableStateOf<AdminFeedbackMessage?>(null) }

    var searchQuery by remember { mutableStateOf("") }
    var typeFilter by remember { mutableStateOf("all") }
    var sortDesc by remember { mutableStateOf(true) }

    var editingItem by remember { mutableStateOf<HomeTickerItem?>(null) }
    var itemToDelete by remember { mutableStateOf<HomeTickerItem?>(null) }
    var showTemplatesConfirm by remember { mutableStateOf(false) }

    LaunchedEffect(remoteConfig.configVersion) {
        if (!isSavingConfig) draftConfig = remoteConfig
    }

    val hasUnsavedConfig = draftConfig.enabled != remoteConfig.enabled ||
        draftConfig.displayModeKey != remoteConfig.displayModeKey ||
        draftConfig.speedKey != remoteConfig.speedKey ||
        draftConfig.directionKey != remoteConfig.directionKey ||
        draftConfig.defaultBackgroundHex != remoteConfig.defaultBackgroundHex ||
        draftConfig.defaultTextHex != remoteConfig.defaultTextHex ||
        draftConfig.defaultIconHex != remoteConfig.defaultIconHex ||
        draftConfig.showLastUpdated != remoteConfig.showLastUpdated

    val filteredItems = remember(items, searchQuery, typeFilter, sortDesc) {
        val q = searchQuery.trim().lowercase()
        items.filter { it ->
            val matchQ = q.isBlank() ||
                it.textAr.lowercase().contains(q) ||
                it.textEn.lowercase().contains(q) ||
                it.sourceRef.lowercase().contains(q)
            val matchType = when (typeFilter) {
                "enabled" -> it.enabled
                "disabled" -> !it.enabled
                "all" -> true
                else -> it.contentTypeKey == typeFilter
            }
            matchQ && matchType
        }.let { list ->
            if (sortDesc) list.sortedWith(compareByDescending<HomeTickerItem> { it.priority }.thenBy { it.order })
            else list.sortedWith(compareBy<HomeTickerItem> { it.priority }.thenBy { it.order })
        }
    }

    val previewItems = remember(items, draftConfig) {
        val enabled = items.filter { it.enabled && (it.textAr.isNotBlank() || it.textEn.isNotBlank()) }
        if (enabled.isNotEmpty()) enabled
        else listOf(
            HomeTickerItem(
                id = "preview_sample",
                textAr = "معاينة مباشرة لشريط نور الهجرين المتحرك — أضف رسالتك الأولى لتظهر هنا",
                textEn = "Live preview of the Noor Al-Hijrayn ticker",
                contentTypeKey = TickerContentType.ANNOUNCEMENT.key,
                iconKey = "campaign"
            )
        )
    }

    fun saveConfig() {
        if (isSavingConfig) return
        isSavingConfig = true
        feedback = null
        viewModel.saveHomeTickerConfigAdmin(draftConfig.normalized()) { ok, confirmed, err ->
            isSavingConfig = false
            feedback = if (ok && confirmed != null) {
                draftConfig = confirmed
                AdminFeedbackMessage(
                    text = if (isAr) "تم تأكيد حفظ إعدادات الشريط المتحرك (v${confirmed.configVersion}) في Firestore."
                    else "Ticker settings saved (v${confirmed.configVersion}).",
                    type = AdminFeedbackType.SUCCESS
                )
            } else {
                AdminFeedbackMessage(
                    text = err ?: if (isAr) "تعذّر حفظ إعدادات الشريط المتحرك." else "Failed to save ticker settings.",
                    type = AdminFeedbackType.ERROR
                )
            }
        }
    }

    fun moveItemOrder(idx: Int, delta: Int) {
        val target = idx + delta
        if (idx !in filteredItems.indices || target !in filteredItems.indices) return
        val a = filteredItems[idx]
        val b = filteredItems[target]
        val updatedA = a.copy(priority = b.priority, order = target)
        val updatedB = b.copy(priority = a.priority, order = idx)
        viewModel.upsertHomeTickerItemAdmin(updatedA) { ok, _, _ ->
            if (ok) viewModel.upsertHomeTickerItemAdmin(updatedB) { _, _, _ -> }
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(AdminColors.Canvas)
            .testTag("admin_home_ticker_screen"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item { AdminFeedbackBanner(message = feedback, onDismiss = { feedback = null }) }

        // Header + KPIs
        item {
            AdminSectionCard(goldBorder = true) {
                AdminToolbarHeader(
                    icon = Icons.Filled.Campaign,
                    title = if (isAr) "إدارة الشريط المتحرك الذكي" else "Smart Home Ticker Manager",
                    subtitle = if (isAr) "تحكم كامل بالمحتوى، السرعة، الاتجاه، الألوان، الجدولة والجمهور مع تحديث فوري عبر Firestore"
                    else "Full control over ticker messages, speed, direction, colors, schedule & audience",
                    badgeText = "v${remoteConfig.configVersion}",
                    trailing = {
                        AdminActionButton(
                            text = if (isAr) "رسالة جديدة" else "New Message",
                            icon = Icons.Filled.Add,
                            onClick = {
                                editingItem = HomeTickerItem(
                                    order = items.size,
                                    priority = 60,
                                    enabled = true
                                )
                            },
                            modifier = Modifier.testTag("admin_ticker_add_btn")
                        )
                    }
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    AdminStatusBadge(
                        text = if (remoteConfig.enabled) (if (isAr) "الشريط: مفعّل" else "Ticker: ON") else (if (isAr) "الشريط: مخفي" else "Ticker: OFF"),
                        tone = if (remoteConfig.enabled) AdminBadgeTone.EMERALD else AdminBadgeTone.DANGER
                    )
                    AdminStatusBadge(
                        text = if (isAr) "الرسائل النشطة: ${items.count { it.enabled }} / ${items.size}" else "Active: ${items.count { it.enabled }} / ${items.size}",
                        tone = AdminBadgeTone.GOLD
                    )
                }
            }
        }

        // Live Preview Card
        item {
            AdminSectionCard {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(Icons.Filled.Visibility, contentDescription = null, tint = AdminColors.EmeraldPrimary, modifier = Modifier.size(18.dp))
                    Text(
                        text = if (isAr) "معاينة مباشرة قبل النشر (اضغط مطولاً لإيقاف الحركة مؤقتاً)" else "Live Preview (long-press to pause)",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = AdminColors.InkPrimary
                    )
                }
                HomeTicker(
                    config = draftConfig.copy(enabled = true),
                    activeItems = previewItems,
                    isArabic = isAr,
                    forceRunningForPreview = true,
                    modifier = Modifier.testTag("admin_ticker_live_preview")
                )
            }
        }

        // Global Display Controls
        item {
            AdminSectionCard {
                Text(
                    text = if (isAr) "إعدادات العرض والحركة العامة" else "Global Display & Motion",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(if (isAr) "إظهار الشريط في الصفحة الرئيسية" else "Show Ticker on Home", fontWeight = FontWeight.SemiBold)
                        Text(
                            if (isAr) "عند الإيقاف يُخفى الشريط بالكامل دون حذف الرسائل" else "Hides the bar without deleting items",
                            style = MaterialTheme.typography.labelSmall,
                            color = AdminColors.InkSecondary
                        )
                    }
                    Switch(
                        checked = draftConfig.enabled,
                        onCheckedChange = { draftConfig = draftConfig.copy(enabled = it) },
                        colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = AdminColors.EmeraldPrimary),
                        modifier = Modifier.testTag("admin_ticker_enabled_switch")
                    )
                }

                Text(if (isAr) "نمط العرض" else "Display Mode", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TickerDisplayMode.entries.forEach { mode ->
                        FilterChip(
                            selected = draftConfig.displayMode == mode,
                            onClick = { draftConfig = draftConfig.copy(displayModeKey = mode.key) },
                            label = { Text(if (isAr) mode.labelAr else mode.labelEn) },
                            colors = FilterChipDefaults.filterChipColors(selectedContainerColor = AdminColors.EmeraldPrimary, selectedLabelColor = Color.White),
                            modifier = Modifier.heightIn(min = 48.dp)
                        )
                    }
                }

                Text(if (isAr) "سرعة الحركة" else "Motion Speed", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    TickerSpeed.entries.forEach { sp ->
                        FilterChip(
                            selected = draftConfig.speed == sp,
                            onClick = { draftConfig = draftConfig.copy(speedKey = sp.key) },
                            label = { Text(if (isAr) sp.labelAr else sp.labelEn, maxLines = 1) },
                            colors = FilterChipDefaults.filterChipColors(selectedContainerColor = AdminColors.EmeraldPrimary, selectedLabelColor = Color.White),
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                        )
                    }
                }

                Text(if (isAr) "اتجاه الحركة" else "Scroll Direction", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TickerDirection.entries.forEach { dir ->
                        FilterChip(
                            selected = draftConfig.direction == dir,
                            onClick = { draftConfig = draftConfig.copy(directionKey = dir.key) },
                            label = { Text(if (isAr) dir.labelAr else dir.labelEn) },
                            colors = FilterChipDefaults.filterChipColors(selectedContainerColor = AdminColors.EmeraldPrimary, selectedLabelColor = Color.White),
                            modifier = Modifier.heightIn(min = 48.dp)
                        )
                    }
                }

                TickerColorPickerRow(
                    label = if (isAr) "لون الخلفية الافتراضي" else "Default Background",
                    presets = TICKER_BG_PRESETS,
                    selectedHex = draftConfig.defaultBackgroundHex,
                    onSelect = { draftConfig = draftConfig.copy(defaultBackgroundHex = it) }
                )
                TickerColorPickerRow(
                    label = if (isAr) "لون النص الافتراضي" else "Default Text Color",
                    presets = TICKER_TEXT_PRESETS,
                    selectedHex = draftConfig.defaultTextHex,
                    onSelect = { draftConfig = draftConfig.copy(defaultTextHex = it) }
                )
                TickerColorPickerRow(
                    label = if (isAr) "لون الأيقونة والإطار" else "Default Icon & Border",
                    presets = TICKER_ICON_PRESETS,
                    selectedHex = draftConfig.defaultIconHex,
                    onSelect = { draftConfig = draftConfig.copy(defaultIconHex = it) }
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(if (isAr) "إظهار وقت آخر تحديث للمحتوى" else "Show last updated time", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
                    Switch(
                        checked = draftConfig.showLastUpdated,
                        onCheckedChange = { draftConfig = draftConfig.copy(showLastUpdated = it) },
                        colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = AdminColors.EmeraldPrimary)
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (hasUnsavedConfig) {
                        TextButton(onClick = { draftConfig = remoteConfig }, modifier = Modifier.heightIn(min = 48.dp)) {
                            Text(if (isAr) "تراجع" else "Discard")
                        }
                    }
                    Spacer(Modifier.width(8.dp))
                    AdminActionButton(
                        text = if (isSavingConfig) (if (isAr) "جارٍ الحفظ..." else "Saving...") else (if (isAr) "حفظ الإعدادات" else "Save Settings"),
                        icon = Icons.Filled.Save,
                        enabled = !isSavingConfig && hasUnsavedConfig,
                        onClick = { saveConfig() },
                        modifier = Modifier.testTag("admin_ticker_save_config_btn")
                    )
                }
            }
        }

        // Messages Search & Filter + Templates
        item {
            AdminSectionCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (isAr) "رسائل الشريط المتحرك (${items.size})" else "Ticker Messages (${items.size})",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    AdminOutlinedActionButton(
                        text = if (isAr) "قوالب موثقة" else "Templates",
                        icon = Icons.Filled.AutoAwesome,
                        onClick = { showTemplatesConfirm = true },
                        modifier = Modifier.testTag("admin_ticker_templates_btn")
                    )
                }
                AdminSearchFilterSortBar(
                    searchQuery = searchQuery,
                    onSearchChange = { searchQuery = it },
                    searchPlaceholder = if (isAr) "ابحث في نصوص الرسائل أو المراجع..." else "Search messages...",
                    filterOptions = listOf(
                        "all" to (if (isAr) "الكل" else "All"),
                        "enabled" to (if (isAr) "نشطة" else "Enabled"),
                        "disabled" to (if (isAr) "موقوفة" else "Disabled"),
                        TickerContentType.QURAN_VERSE.key to (if (isAr) "قرآن" else "Quran"),
                        TickerContentType.HADITH.key to (if (isAr) "حديث" else "Hadith"),
                        TickerContentType.AZKAR_REMINDER.key to (if (isAr) "أذكار" else "Azkar")
                    ),
                    selectedFilter = typeFilter,
                    onSelectFilter = { typeFilter = it },
                    sortLabel = if (sortDesc) (if (isAr) "الأعلى أولوية" else "Highest first") else (if (isAr) "الأقل أولوية" else "Lowest first"),
                    onCycleSort = { sortDesc = !sortDesc },
                    searchTag = "admin_ticker_search_input"
                )
            }
        }

        if (filteredItems.isEmpty()) {
            item {
                AdminEmptyStateCard(
                    icon = Icons.Filled.Campaign,
                    title = if (isAr) "لا توجد رسائل مطابقة حالياً" else "No ticker messages yet",
                    subtitle = if (isAr) "أضف رسالة جديدة أو أدرج قوالب موثقة لتظهر فوراً في أعلى الصفحة الرئيسية."
                    else "Add a message or insert curated templates to display on the Home screen."
                )
            }
        } else {
            itemsIndexed(filteredItems, key = { _, item -> item.id }) { idx, item ->
                AdminSectionCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Top
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .background(parseTickerColor(item.backgroundHex, parseTickerColor(remoteConfig.defaultBackgroundHex, AdminColors.EmeraldPrimary))),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = tickerIconForKey(item.resolvedIconKey()),
                                    contentDescription = null,
                                    tint = parseTickerColor(item.iconHex, parseTickerColor(remoteConfig.defaultIconHex, AdminColors.GoldLight)),
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = item.displayText(isAr),
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    AdminStatusBadge(text = if (isAr) item.contentType.labelAr else item.contentType.labelEn, tone = AdminBadgeTone.EMERALD)
                                    AdminStatusBadge(text = if (isAr) "أولوية ${item.priority}" else "P${item.priority}", tone = AdminBadgeTone.GOLD)
                                    AdminStatusBadge(text = if (isAr) item.audience.labelAr else item.audience.labelEn, tone = AdminBadgeTone.INFO)
                                    AdminStatusBadge(text = "${item.displayDurationSec}s", tone = AdminBadgeTone.NEUTRAL)
                                }
                                if (item.startDateIso.isNotBlank() || item.endDateIso.isNotBlank() || item.targetCityQuery.isNotBlank() || item.targetSeasonKey.isNotBlank()) {
                                    val meta = buildList {
                                        if (item.startDateIso.isNotBlank()) add("من ${item.startDateIso}")
                                        if (item.endDateIso.isNotBlank()) add("إلى ${item.endDateIso}")
                                        if (item.targetCityQuery.isNotBlank()) add("المدينة: ${item.targetCityQuery}")
                                        if (item.targetSeasonKey.isNotBlank()) add("المناسبة: ${item.targetSeasonKey}")
                                    }.joinToString(" • ")
                                    Text(meta, style = MaterialTheme.typography.labelSmall, color = AdminColors.InkSecondary)
                                }
                            }
                        }

                        Switch(
                            checked = item.enabled,
                            onCheckedChange = { want ->
                                viewModel.upsertHomeTickerItemAdmin(item.copy(enabled = want)) { ok, _, err ->
                                    if (!ok) {
                                        feedback = AdminFeedbackMessage(err ?: "فشل تحديث حالة الرسالة", AdminFeedbackType.ERROR)
                                    }
                                }
                            },
                            colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = AdminColors.EmeraldPrimary)
                        )
                    }

                    HorizontalDivider(color = AdminColors.BorderHairline)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row {
                            IconButton(enabled = idx > 0, onClick = { moveItemOrder(idx, -1) }) {
                                Icon(Icons.Filled.ArrowUpward, contentDescription = if (isAr) "رفع الترتيب" else "Move up")
                            }
                            IconButton(enabled = idx < filteredItems.lastIndex, onClick = { moveItemOrder(idx, 1) }) {
                                Icon(Icons.Filled.ArrowDownward, contentDescription = if (isAr) "خفض الترتيب" else "Move down")
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            AdminOutlinedActionButton(
                                text = if (isAr) "تعديل" else "Edit",
                                icon = Icons.Filled.Edit,
                                onClick = { editingItem = item }
                            )
                            AdminOutlinedActionButton(
                                text = if (isAr) "حذف" else "Delete",
                                icon = Icons.Filled.Delete,
                                isDanger = true,
                                onClick = { itemToDelete = item }
                            )
                        }
                    }
                }
            }
        }
    }

    editingItem?.let { draft ->
        TickerItemEditorDialog(
            initial = draft,
            defaultConfig = draftConfig,
            isAr = isAr,
            isSaving = isSavingItem,
            onDismiss = { if (!isSavingItem) editingItem = null },
            onSave = { toSave ->
                if (isSavingItem) return@TickerItemEditorDialog
                isSavingItem = true
                viewModel.upsertHomeTickerItemAdmin(toSave) { ok, _, err ->
                    isSavingItem = false
                    if (ok) {
                        editingItem = null
                        feedback = AdminFeedbackMessage(
                            text = if (isAr) "تم حفظ ونشر رسالة الشريط المتحرك بنجاح في Firestore." else "Ticker item saved.",
                            type = AdminFeedbackType.SUCCESS
                        )
                    } else {
                        feedback = AdminFeedbackMessage(
                            text = err ?: if (isAr) "تعذّر حفظ الرسالة." else "Failed to save item.",
                            type = AdminFeedbackType.ERROR
                        )
                    }
                }
            }
        )
    }

    itemToDelete?.let { del ->
        AdminConfirmDeleteDialog(
            isArabic = isAr,
            itemLabel = del.displayText(isAr).take(60),
            title = if (isAr) "تأكيد حذف رسالة الشريط" else "Delete Ticker Message",
            message = if (isAr) "سيتم حذف هذه الرسالة نهائياً من Firestore ولن تظهر للمستخدمين." else "Delete permanently from Firestore?",
            onConfirm = {
                val id = del.id
                itemToDelete = null
                viewModel.deleteHomeTickerItemAdmin(id) { ok, err ->
                    feedback = if (ok) {
                        AdminFeedbackMessage(
                            text = if (isAr) "تم حذف الرسالة بنجاح." else "Message deleted.",
                            type = AdminFeedbackType.SUCCESS
                        )
                    } else {
                        AdminFeedbackMessage(err ?: "فشل حذف الرسالة", AdminFeedbackType.ERROR)
                    }
                }
            },
            onDismiss = { itemToDelete = null }
        )
    }

    if (showTemplatesConfirm) {
        AlertDialog(
            onDismissRequest = { showTemplatesConfirm = false },
            title = { Text(if (isAr) "إدراج قوالب موثقة؟" else "Insert Curated Templates?", fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    if (isAr) "سيتم إضافة 3 رسائل جاهزة وموثقة (آية قرآنية، تذكير أذكار، وتذكير مواقيت الصلاة) يمكنك تعديلها أو تعطيلها لاحقاً."
                    else "Adds 3 curated starter messages (Quran verse, Azkar reminder, Prayer alert) you can customize anytime."
                )
            },
            confirmButton = {
                AdminActionButton(
                    text = if (isAr) "إدراج الآن" else "Insert",
                    onClick = {
                        showTemplatesConfirm = false
                        val templates = HomeTickerFilter.curatedAdminTemplates()
                        var okCount = 0
                        templates.forEach { tpl ->
                            viewModel.upsertHomeTickerItemAdmin(tpl) { ok, _, _ ->
                                if (ok) okCount++
                                if (okCount == templates.size) {
                                    feedback = AdminFeedbackMessage(
                                        text = if (isAr) "تم إدراج القوالب الموثقة بنجاح." else "Templates added.",
                                        type = AdminFeedbackType.SUCCESS
                                    )
                                }
                            }
                        }
                    }
                )
            },
            dismissButton = {
                TextButton(onClick = { showTemplatesConfirm = false }) { Text(if (isAr) "إلغاء" else "Cancel") }
            }
        )
    }
}

@Composable
private fun TickerColorPickerRow(
    label: String,
    presets: List<String>,
    selectedHex: String,
    onSelect: (String) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(label, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            presets.forEach { hex ->
                val color = parseTickerColor(hex, AdminColors.EmeraldPrimary)
                val selected = selectedHex.equals(hex, ignoreCase = true)
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(color)
                        .border(
                            width = if (selected) 3.dp else 1.dp,
                            color = if (selected) AdminColors.GoldPrimary else AdminColors.BorderHairline,
                            shape = CircleShape
                        )
                        .clickable { onSelect(hex) }
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TickerItemEditorDialog(
    initial: HomeTickerItem,
    defaultConfig: HomeTickerConfig,
    isAr: Boolean,
    isSaving: Boolean,
    onDismiss: () -> Unit,
    onSave: (HomeTickerItem) -> Unit
) {
    var textAr by remember(initial) { mutableStateOf(initial.textAr) }
    var textEn by remember(initial) { mutableStateOf(initial.textEn) }
    var sourceRef by remember(initial) { mutableStateOf(initial.sourceRef) }
    var contentType by remember(initial) { mutableStateOf(initial.contentType) }
    var iconKey by remember(initial) { mutableStateOf(initial.resolvedIconKey()) }
    var bgHex by remember(initial) { mutableStateOf(initial.backgroundHex) }
    var textHex by remember(initial) { mutableStateOf(initial.textHex) }
    var iconHex by remember(initial) { mutableStateOf(initial.iconHex) }
    var priorityText by remember(initial) { mutableStateOf(initial.priority.toString()) }
    var durationSec by remember(initial) { mutableIntStateOf(initial.displayDurationSec.coerceIn(4, 60)) }
    var audience by remember(initial) { mutableStateOf(initial.audience) }
    var startDate by remember(initial) { mutableStateOf(initial.startDateIso) }
    var endDate by remember(initial) { mutableStateOf(initial.endDateIso) }
    var startTime by remember(initial) { mutableStateOf(initial.startTime) }
    var endTime by remember(initial) { mutableStateOf(initial.endTime) }
    var targetCity by remember(initial) { mutableStateOf(initial.targetCityQuery) }
    var targetSeason by remember(initial) { mutableStateOf(initial.targetSeasonKey) }
    var linkTarget by remember(initial) { mutableStateOf(initial.linkTarget) }
    var linkUrl by remember(initial) { mutableStateOf(initial.linkUrl) }
    var validationError by remember { mutableStateOf<String?>(null) }

    val previewItem = HomeTickerItem(
        id = initial.id.ifBlank { "preview" },
        textAr = textAr.ifBlank { if (isAr) "نص الرسالة..." else "Message preview" },
        textEn = textEn.ifBlank { textAr },
        sourceRef = sourceRef,
        contentTypeKey = contentType.key,
        iconKey = iconKey,
        backgroundHex = bgHex,
        textHex = textHex,
        iconHex = iconHex,
        displayDurationSec = durationSec,
        linkTypeKey = linkTarget.key,
        linkUrl = linkUrl
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                if (initial.id.isBlank()) (if (isAr) "إضافة رسالة جديدة" else "New Ticker Message")
                else (if (isAr) "تعديل رسالة الشريط" else "Edit Ticker Message"),
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                HomeTicker(
                    config = defaultConfig.copy(enabled = true, showLastUpdated = false),
                    activeItems = listOf(previewItem),
                    isArabic = isAr,
                    forceRunningForPreview = true
                )

                OutlinedTextField(
                    value = textAr,
                    onValueChange = { textAr = it; validationError = null },
                    label = { Text(if (isAr) "النص بالعربية *" else "Arabic Text *") },
                    modifier = Modifier.fillMaxWidth().testTag("ticker_editor_text_ar")
                )
                OutlinedTextField(
                    value = textEn,
                    onValueChange = { textEn = it },
                    label = { Text(if (isAr) "النص بالإنجليزية (اختياري)" else "English Text (optional)") },
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = sourceRef,
                    onValueChange = { sourceRef = it },
                    label = { Text(if (isAr) "المصدر الموثق (مثل: سورة البقرة: 286 / صحيح مسلم)" else "Source citation") },
                    modifier = Modifier.fillMaxWidth()
                )

                Text(if (isAr) "نوع المحتوى" else "Content Type", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    TickerContentType.entries.forEach { t ->
                        FilterChip(
                            selected = contentType == t,
                            onClick = { contentType = t; iconKey = t.defaultIconKey },
                            label = { Text(if (isAr) t.labelAr else t.labelEn, style = MaterialTheme.typography.labelSmall) }
                        )
                    }
                }

                Text(if (isAr) "الأيقونة" else "Icon", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    TICKER_ICON_KEYS.forEach { k ->
                        val selected = iconKey == k
                        Surface(
                            shape = CircleShape,
                            color = if (selected) AdminColors.EmeraldPrimary else AdminColors.SurfaceSubtle,
                            border = BorderStroke(1.dp, if (selected) AdminColors.GoldPrimary else AdminColors.BorderHairline),
                            modifier = Modifier.size(44.dp).clickable { iconKey = k }
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = tickerIconForKey(k),
                                    contentDescription = k,
                                    tint = if (selected) AdminColors.GoldLight else AdminColors.InkSecondary,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedTextField(
                        value = priorityText,
                        onValueChange = { priorityText = it.filter { c -> c.isDigit() }.take(4) },
                        label = { Text(if (isAr) "الأولوية (0-1000)" else "Priority") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = durationSec.toString(),
                        onValueChange = { durationSec = (it.filter { c -> c.isDigit() }.toIntOrNull() ?: 10).coerceIn(4, 60) },
                        label = { Text(if (isAr) "المدة (ثانية)" else "Sec (4-60)") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }

                Text(if (isAr) "الجمهور المستهدف" else "Audience", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    TickerAudience.entries.forEach { aud ->
                        FilterChip(
                            selected = audience == aud,
                            onClick = { audience = aud },
                            label = { Text(if (isAr) aud.labelAr else aud.labelEn) }
                        )
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedTextField(
                        value = startDate,
                        onValueChange = { startDate = it },
                        label = { Text(if (isAr) "بداية yyyy-MM-dd" else "Start date") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = endDate,
                        onValueChange = { endDate = it },
                        label = { Text(if (isAr) "نهاية yyyy-MM-dd" else "End date") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedTextField(
                        value = startTime,
                        onValueChange = { startTime = it },
                        label = { Text(if (isAr) "وقت البداية HH:mm" else "Start HH:mm") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = endTime,
                        onValueChange = { endTime = it },
                        label = { Text(if (isAr) "وقت النهاية HH:mm" else "End HH:mm") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedTextField(
                        value = targetCity,
                        onValueChange = { targetCity = it },
                        label = { Text(if (isAr) "مدينة محددة (اختياري)" else "City filter") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = targetSeason,
                        onValueChange = { targetSeason = it },
                        label = { Text(if (isAr) "موسم/مناسبة (اختياري)" else "Season key") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }

                Text(if (isAr) "الرابط عند الضغط" else "Click Destination", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    TickerLinkTarget.entries.forEach { lt ->
                        FilterChip(
                            selected = linkTarget == lt,
                            onClick = { linkTarget = lt },
                            label = { Text(if (isAr) lt.labelAr else lt.labelEn, style = MaterialTheme.typography.labelSmall) }
                        )
                    }
                }
                if (linkTarget == TickerLinkTarget.EXTERNAL_HTTPS) {
                    OutlinedTextField(
                        value = linkUrl,
                        onValueChange = { linkUrl = it; validationError = null },
                        label = { Text("https://...") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                TickerColorPickerRow(
                    label = if (isAr) "لون خلفية مخصص (اختياري)" else "Custom BG",
                    presets = listOf("") + TICKER_BG_PRESETS,
                    selectedHex = bgHex,
                    onSelect = { bgHex = it }
                )
                TickerColorPickerRow(
                    label = if (isAr) "لون نص مخصص (اختياري)" else "Custom Text",
                    presets = listOf("") + TICKER_TEXT_PRESETS,
                    selectedHex = textHex,
                    onSelect = { textHex = it }
                )
                TickerColorPickerRow(
                    label = if (isAr) "لون أيقونة مخصص (اختياري)" else "Custom Icon",
                    presets = listOf("") + TICKER_ICON_PRESETS,
                    selectedHex = iconHex,
                    onSelect = { iconHex = it }
                )

                validationError?.let { err ->
                    Text(err, color = AdminColors.Danger, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                }
            }
        },
        confirmButton = {
            AdminActionButton(
                text = if (isSaving) (if (isAr) "جارٍ الحفظ..." else "Saving...") else (if (isAr) "حفظ الرسالة" else "Save"),
                enabled = !isSaving,
                onClick = {
                    if (textAr.isBlank() && textEn.isBlank()) {
                        validationError = if (isAr) "يرجى كتابة نص الرسالة." else "Enter message text."
                        return@AdminActionButton
                    }
                    if (linkTarget == TickerLinkTarget.EXTERNAL_HTTPS && !linkUrl.trim().startsWith("https://", ignoreCase = true)) {
                        validationError = if (isAr) "الرابط الخارجي يجب أن يبدأ بـ https://" else "External URL must start with https://"
                        return@AdminActionButton
                    }
                    onSave(
                        initial.copy(
                            textAr = textAr,
                            textEn = textEn,
                            sourceRef = sourceRef,
                            contentTypeKey = contentType.key,
                            iconKey = iconKey,
                            backgroundHex = bgHex,
                            textHex = textHex,
                            iconHex = iconHex,
                            priority = priorityText.toIntOrNull() ?: 50,
                            displayDurationSec = durationSec,
                            audienceKey = audience.key,
                            startDateIso = startDate,
                            endDateIso = endDate,
                            startTime = startTime,
                            endTime = endTime,
                            targetCityQuery = targetCity,
                            targetSeasonKey = targetSeason,
                            linkTypeKey = linkTarget.key,
                            linkUrl = linkUrl
                        ).normalized()
                    )
                },
                modifier = Modifier.testTag("ticker_editor_save_btn")
            )
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !isSaving) {
                Text(if (isAr) "إلغاء" else "Cancel")
            }
        }
    )
}
