package com.example.ui.admin

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Announcement
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.HighQuality
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.model.AudioUrlResolver
import com.example.model.DownloadStatsStore
import com.example.ui.MainViewModel
import com.example.ui.OfflineRadioController
import com.example.ui.UiState

/**
 * Dedicated Downloads Manager section inside the Admin Dashboard:
 * Live KPI cards, quality breakdown, searchable source table, reset confirmation,
 * and integrated tab for Audio Diagnostics.
 */
@OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable
fun AdminDownloadsManagerSection(
    viewModel: MainViewModel,
    radioController: OfflineRadioController?,
    isAr: Boolean
) {
    val stats by DownloadStatsStore.stats.collectAsStateWithLifecycle()
    var activeTab by remember { mutableIntStateOf(0) }
    var searchQuery by remember { mutableStateOf("") }
    var qualityFilter by remember { mutableStateOf("all") }
    var sortDesc by remember { mutableStateOf(true) }
    var confirmReset by remember { mutableStateOf(false) }
    var feedback by remember { mutableStateOf<AdminFeedbackMessage?>(null) }

    val filteredSources = remember(stats.bySource, searchQuery, sortDesc) {
        val q = searchQuery.trim().lowercase()
        stats.bySource.entries
            .filter { q.isBlank() || it.key.lowercase().contains(q) }
            .let { list -> if (sortDesc) list.sortedByDescending { it.value } else list.sortedBy { it.value } }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(AdminColors.Canvas)
    ) {
        androidx.compose.foundation.layout.FlowRow(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            listOf(
                Triple(0, if (isAr) "إحصائيات التنزيلات" else "Download Stats", Icons.Filled.CloudDownload),
                Triple(1, if (isAr) "تشخيص الروابط والصوت" else "Audio Diagnostics", Icons.Filled.GraphicEq),
                Triple(2, if (isAr) "سياسة الجودات والروابط" else "Quality Policy", Icons.Filled.HighQuality)
            ).forEach { (idx, label, icon) ->
                val selected = activeTab == idx
                FilterChip(
                    selected = selected,
                    onClick = { activeTab = idx },
                    label = { Text(label, fontWeight = FontWeight.Bold) },
                    leadingIcon = {
                        Icon(
                            icon,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                    },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = AdminColors.EmeraldPrimary,
                        selectedLabelColor = Color.White,
                        selectedLeadingIconColor = AdminColors.GoldLight
                    ),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("admin_downloads_tab_$idx")
                )
            }
        }

        if (activeTab == 2) {
            AdminAudioQualityPolicySection(
                viewModel = viewModel,
                radioController = radioController,
                isAr = isAr
            )
        } else if (activeTab == 1) {
            AdminAudioDiagnosticsSection(viewModel = viewModel, radioController = radioController)
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .testTag("admin_downloads_manager_screen"),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                item {
                    AdminFeedbackBanner(message = feedback, onDismiss = { feedback = null })
                }

                item {
                    AdminSectionCard(goldBorder = true) {
                        AdminToolbarHeader(
                            icon = Icons.Filled.CloudDownload,
                            title = if (isAr) "إدارة التنزيلات وجودات الصوت" else "Downloads & Audio Quality",
                            subtitle = if (isAr) "مراقبة التنزيلات وتوزيع الجودات (ضعيفة / متوسطة / عالية) بدون جمع بيانات شخصية"
                            else "Monitor completed downloads & quality distribution",
                            trailing = {
                                if (stats.totalDownloads > 0) {
                                    AdminOutlinedActionButton(
                                        text = if (isAr) "تصفير" else "Reset",
                                        icon = Icons.Filled.DeleteSweep,
                                        isDanger = true,
                                        onClick = { confirmReset = true }
                                    )
                                }
                            }
                        )
                    }
                }

                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        AdminKpiCard(
                            value = "${stats.totalDownloads}",
                            label = if (isAr) "إجمالي التنزيلات" else "Total Downloads",
                            icon = Icons.Filled.CloudDownload,
                            tone = AdminBadgeTone.EMERALD,
                            modifier = Modifier.weight(1f)
                        )
                        AdminKpiCard(
                            value = AudioUrlResolver.formatBytes(stats.totalBytes),
                            label = if (isAr) "الحجم الكلي" else "Total Size",
                            icon = Icons.Filled.Storage,
                            tone = AdminBadgeTone.GOLD,
                            goldAccent = true,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                item {
                    val totalQ = (stats.lowCount + stats.mediumCount + stats.highCount).coerceAtLeast(1)
                    AdminSectionCard {
                        AdminToolbarHeader(
                            icon = Icons.Filled.HighQuality,
                            title = if (isAr) "توزيع الجودات" else "Quality Breakdown",
                            subtitle = if (isAr) "نسبة اختيار المستخدمين لكل جودة صوتية" else "User selection across audio tiers"
                        )
                        QualityBarRow(if (isAr) "جودة عالية (128–192+ kbps)" else "High Quality", stats.highCount, totalQ, AdminColors.EmeraldPrimary)
                        QualityBarRow(if (isAr) "جودة متوسطة (64–96 kbps)" else "Medium Quality", stats.mediumCount, totalQ, AdminColors.GoldPrimary)
                        QualityBarRow(if (isAr) "جودة اقتصادية (32–48 kbps)" else "Low Quality", stats.lowCount, totalQ, AdminColors.Info)
                    }
                }

                item {
                    AdminSectionCard {
                        AdminSearchFilterSortBar(
                            searchQuery = searchQuery,
                            onSearchChange = { searchQuery = it },
                            searchPlaceholder = if (isAr) "ابحث في مصادر التنزيل..." else "Search sources...",
                            filterOptions = listOf(
                                "all" to (if (isAr) "كل المصادر" else "All Sources")
                            ),
                            selectedFilter = qualityFilter,
                            onSelectFilter = { qualityFilter = it },
                            sortLabel = if (sortDesc) (if (isAr) "الأكثر تنزيلاً" else "Most") else (if (isAr) "الأقل" else "Least"),
                            onCycleSort = { sortDesc = !sortDesc },
                            searchTag = "admin_downloads_search"
                        )
                        if (filteredSources.isEmpty()) {
                            AdminEmptyStateCard(
                                icon = Icons.Filled.CloudDownload,
                                title = if (isAr) "لا توجد بيانات تنزيل مطابقة" else "No download records",
                                subtitle = if (isAr) "ستظهر إحصائيات المصادر هنا تلقائياً بعد إتمام عمليات التنزيل." else "Sources appear once downloads finish."
                            )
                        } else {
                            AdminTableHeaderBar(
                                columns = listOf(
                                    (if (isAr) "المصدر / القارئ" else "Source") to 0.7f,
                                    (if (isAr) "العدد" else "Count") to 0.3f
                                )
                            )
                            filteredSources.forEach { (source, count) ->
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = AdminColors.SurfaceSubtle,
                                    border = BorderStroke(1.dp, AdminColors.BorderHairline),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 14.dp, vertical = 12.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(source, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(0.7f))
                                        AdminStatusBadge(text = "$count", tone = AdminBadgeTone.EMERALD)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (confirmReset) {
        AdminConfirmDeleteDialog(
            isArabic = isAr,
            itemLabel = if (isAr) "إحصائيات التنزيل المحلية" else "Local Download Stats",
            title = if (isAr) "تأكيد تصفير الإحصائيات" else "Reset Statistics",
            message = if (isAr) "سيتم تصفير عدادات التنزيل المحلية فقط دون حذف أي ملفات صوتية محمّلة على الجهاز."
            else "Counters will reset without deleting downloaded audio files.",
            confirmLabel = if (isAr) "تصفير العدادات" else "Reset",
            onConfirm = {
                DownloadStatsStore.reset()
                confirmReset = false
                feedback = AdminFeedbackMessage(
                    text = if (isAr) "تم تصفير إحصائيات التنزيل بنجاح." else "Download statistics reset.",
                    type = AdminFeedbackType.SUCCESS
                )
            },
            onDismiss = { confirmReset = false }
        )
    }
}

@Composable
private fun QualityBarRow(
    label: String,
    count: Int,
    total: Int,
    barColor: Color
) {
    val pct = (count.toFloat() / total.coerceAtLeast(1).toFloat()).coerceIn(0f, 1f)
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(label, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold, color = AdminColors.InkPrimary)
            Text("$count (${(pct * 100).toInt()}%)", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = barColor)
        }
        LinearProgressIndicator(
            progress = { pct },
            color = barColor,
            trackColor = AdminColors.TableHeaderBg,
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
                .clip(RoundedCornerShape(50))
        )
    }
}

/**
 * Dedicated App Settings panel (`app_config/global`) with Maintenance Mode confirmation,
 * announcement live preview, discard unsaved changes, duplicate-tap prevention,
 * and strict Firestore-confirmed success/error banners.
 */
@Composable
fun AdminAppSettingsSection(
    viewModel: MainViewModel,
    isAr: Boolean
) {
    val configUi by viewModel.appConfigState.collectAsStateWithLifecycle()
    val config = (configUi as? UiState.Success)?.data

    var defaultReciterId by remember { mutableStateOf(config?.defaultReciterId ?: "ar.alafasy") }
    var defaultTafsirId by remember { mutableStateOf(config?.defaultTafsirId ?: "ar.muyassar") }
    var announcementAr by remember { mutableStateOf(config?.announcementAr.orEmpty()) }
    var announcementEn by remember { mutableStateOf(config?.announcementEn.orEmpty()) }
    var maintenanceMode by remember { mutableStateOf(config?.maintenanceMode ?: false) }

    var isSaving by remember { mutableStateOf(false) }
    var showPreview by remember { mutableStateOf(false) }
    var confirmMaintenance by remember { mutableStateOf(false) }
    var feedback by remember { mutableStateOf<AdminFeedbackMessage?>(null) }

    fun resetFromRemote() {
        defaultReciterId = config?.defaultReciterId ?: "ar.alafasy"
        defaultTafsirId = config?.defaultTafsirId ?: "ar.muyassar"
        announcementAr = config?.announcementAr.orEmpty()
        announcementEn = config?.announcementEn.orEmpty()
        maintenanceMode = config?.maintenanceMode ?: false
    }

    LaunchedEffect(config?.globalConfigVersion) {
        if (!isSaving) resetFromRemote()
    }

    val hasUnsavedChanges = defaultReciterId != (config?.defaultReciterId ?: "ar.alafasy") ||
        defaultTafsirId != (config?.defaultTafsirId ?: "ar.muyassar") ||
        announcementAr != config?.announcementAr.orEmpty() ||
        announcementEn != config?.announcementEn.orEmpty() ||
        maintenanceMode != (config?.maintenanceMode ?: false)

    fun performSave() {
        if (isSaving) return
        if (defaultReciterId.isBlank() || defaultTafsirId.isBlank()) {
            feedback = AdminFeedbackMessage(
                text = if (isAr) "يرجى تحديد معرّف القارئ الافتراضي ومعرّف التفسير الافتراضي."
                else "Please specify default reciter and tafsir IDs.",
                type = AdminFeedbackType.WARNING
            )
            return
        }
        isSaving = true
        feedback = null
        viewModel.saveAppConfigAdmin(
            defaultReciterId = defaultReciterId.trim(),
            defaultTafsirId = defaultTafsirId.trim(),
            announcementAr = announcementAr.trim(),
            announcementEn = announcementEn.trim(),
            maintenance = maintenanceMode
        ) { ok ->
            isSaving = false
            feedback = if (ok) {
                AdminFeedbackMessage(
                    text = if (isAr) "تم تأكيد حفظ ونشر إعدادات التطبيق في قاعدة البيانات Firestore."
                    else "App settings saved and confirmed in Firestore.",
                    type = AdminFeedbackType.SUCCESS
                )
            } else {
                AdminFeedbackMessage(
                    text = if (isAr) "تعذّر حفظ الإعدادات في قاعدة البيانات. تحقّق من الاتصال أو الصلاحيات."
                    else "Failed to save settings in Firestore.",
                    type = AdminFeedbackType.ERROR
                )
            }
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(AdminColors.Canvas)
            .testTag("admin_app_settings_screen"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            AdminFeedbackBanner(message = feedback, onDismiss = { feedback = null })
        }

        item {
            AdminSectionCard(goldBorder = true) {
                AdminToolbarHeader(
                    icon = Icons.Filled.Settings,
                    title = if (isAr) "إعدادات التطبيق العامة" else "Global App Settings",
                    subtitle = if (isAr) "تُحفظ في app_config/global وتُؤكَّد مباشرة من Firestore قبل عرض رسالة النجاح"
                    else "Stored in app_config/global with DB-confirmed save feedback",
                    badgeText = "v${config?.globalConfigVersion ?: 1L}"
                )
            }
        }

        item {
            AdminSectionCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (maintenanceMode) AdminColors.DangerSoft else AdminColors.EmeraldSoft),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                Icons.Filled.WarningAmber,
                                contentDescription = null,
                                tint = if (maintenanceMode) AdminColors.Danger else AdminColors.EmeraldPrimary
                            )
                        }
                        Column {
                            Text(
                                text = if (isAr) "وضع الصيانة العام" else "Maintenance Mode",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = if (maintenanceMode) {
                                    if (isAr) "تنبيه: وضع الصيانة مفعّل حالياً" else "Warning: maintenance is active"
                                } else {
                                    if (isAr) "التطبيق متاح للجميع بشكل طبيعي" else "App is live for all users"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = if (maintenanceMode) AdminColors.Danger else AdminColors.InkSecondary
                            )
                        }
                    }
                    Switch(
                        checked = maintenanceMode,
                        onCheckedChange = { maintenanceMode = it },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = Color.White,
                            checkedTrackColor = AdminColors.Danger,
                            uncheckedThumbColor = AdminColors.EmeraldPrimary,
                            uncheckedTrackColor = AdminColors.EmeraldSoft
                        ),
                        modifier = Modifier.testTag("admin_maintenance_switch")
                    )
                }
            }
        }

        item {
            AdminSectionCard {
                Text(
                    text = if (isAr) "المصادر الافتراضية" else "Default Content Sources",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.ExtraBold
                )
                OutlinedTextField(
                    value = defaultReciterId,
                    onValueChange = { defaultReciterId = it },
                    label = { Text(if (isAr) "معرّف القارئ الافتراضي" else "Default Reciter ID") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = AdminColors.EmeraldPrimary),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = defaultTafsirId,
                    onValueChange = { defaultTafsirId = it },
                    label = { Text(if (isAr) "معرّف التفسير الافتراضي" else "Default Tafsir ID") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = AdminColors.EmeraldPrimary),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        item {
            AdminSectionCard {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Filled.Announcement, contentDescription = null, tint = AdminColors.GoldDark)
                    Text(
                        text = if (isAr) "شريط الإعلان العام (اختياري)" else "Global Announcement Banner",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
                OutlinedTextField(
                    value = announcementAr,
                    onValueChange = { announcementAr = it.take(500) },
                    label = { Text(if (isAr) "نص الإعلان بالعربية" else "Arabic Announcement") },
                    minLines = 2,
                    maxLines = 4,
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = AdminColors.EmeraldPrimary),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = announcementEn,
                    onValueChange = { announcementEn = it.take(500) },
                    label = { Text(if (isAr) "نص الإعلان بالإنجليزية" else "English Announcement") },
                    minLines = 2,
                    maxLines = 4,
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = AdminColors.EmeraldPrimary),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        item {
            AdminUnsavedChangesBar(
                isAr = isAr,
                hasUnsavedChanges = hasUnsavedChanges,
                isSaving = isSaving,
                onPreview = { showPreview = true },
                onDiscard = { resetFromRemote(); feedback = null },
                onSave = {
                    if (maintenanceMode && config?.maintenanceMode != true) {
                        confirmMaintenance = true
                    } else {
                        performSave()
                    }
                }
            )
        }
        item { Spacer(Modifier.height(24.dp)) }
    }

    if (confirmMaintenance) {
        AdminConfirmDeleteDialog(
            isArabic = isAr,
            itemLabel = if (isAr) "تفعيل وضع الصيانة" else "Enable Maintenance Mode",
            title = if (isAr) "تأكيد عملية حساسة" else "Confirm Sensitive Action",
            message = if (isAr) "تفعيل وضع الصيانة سيؤثر على جميع مستخدمي التطبيق فور النشر. هل تريد المتابعة؟"
            else "Enabling maintenance mode affects all users immediately. Continue?",
            confirmLabel = if (isAr) "نعم، حفظ ونشر" else "Yes, Publish",
            isProcessing = isSaving,
            onConfirm = {
                confirmMaintenance = false
                performSave()
            },
            onDismiss = { confirmMaintenance = false }
        )
    }

    if (showPreview) {
        AlertDialog(
            onDismissRequest = { showPreview = false },
            containerColor = AdminColors.SurfaceCard,
            title = {
                Text(if (isAr) "معاينة الإعدادات قبل النشر" else "Settings Preview", fontWeight = FontWeight.ExtraBold)
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    AdminStatusBadge(
                        text = if (maintenanceMode) (if (isAr) "وضع الصيانة: مفعّل" else "Maintenance: ON")
                        else (if (isAr) "وضع الصيانة: متوقف" else "Maintenance: OFF"),
                        tone = if (maintenanceMode) AdminBadgeTone.DANGER else AdminBadgeTone.EMERALD
                    )
                    Text("${if (isAr) "القارئ الافتراضي" else "Default Reciter"}: $defaultReciterId", style = MaterialTheme.typography.bodySmall)
                    Text("${if (isAr) "التفسير الافتراضي" else "Default Tafsir"}: $defaultTafsirId", style = MaterialTheme.typography.bodySmall)
                    if (announcementAr.isNotBlank()) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = AdminColors.GoldSoft,
                            border = BorderStroke(1.dp, AdminColors.GoldBorder)
                        ) {
                            Text(
                                text = announcementAr,
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Bold,
                                color = AdminColors.InkPrimary,
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                    }
                }
            },
            confirmButton = {
                AdminActionButton(
                    text = if (isAr) "إغلاق المعاينة" else "Close",
                    onClick = { showPreview = false }
                )
            }
        )
    }
}
