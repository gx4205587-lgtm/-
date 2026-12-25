package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.model.AuthenticEditions
import com.example.model.MadinahMushafReference

/**
 * Trusted Tafsir & Translations Hub with independent offline pack downloads,
 * SHA-256 verification status, storage manager, and clear source attribution.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TafsirHubScreen(
    viewModel: MainViewModel,
    onBack: () -> Unit
) {
    val strings = appStrings()
    val isAr = strings.isArabic
    val profileUi by viewModel.profileState.collectAsStateWithLifecycle()
    val profile = (profileUi as? UiState.Success)?.data ?: viewModel.currentProfile()
    val cachedCount by viewModel.cachedSurahCount.collectAsStateWithLifecycle()
    val masterAyahCount by viewModel.masterAyahCount.collectAsStateWithLifecycle()
    val sourceMetas by viewModel.quranSourceMetasFlow.collectAsStateWithLifecycle()
    val downloadId by viewModel.mushafDownloadEditionId.collectAsStateWithLifecycle()
    val downloadProgress by viewModel.mushafDownloadProgress.collectAsStateWithLifecycle()
    val downloadStatus by viewModel.mushafDownloadStatus.collectAsStateWithLifecycle()
    var activeTab by remember { mutableIntStateOf(0) }
    var pendingDeleteEdition by remember { androidx.compose.runtime.mutableStateOf<Pair<String, String>?>(null) }

    val metaById = remember(sourceMetas) { sourceMetas.associateBy { it.editionId } }
    val totalStorageMb = remember(sourceMetas) {
        val bytes = sourceMetas.sumOf { it.sizeBytes }
        String.format(java.util.Locale.ENGLISH, "%.1f MB", bytes / (1024.0 * 1024.0))
    }
    val isFullQuranDownloaded = masterAyahCount >= MadinahMushafReference.EXPECTED_TOTAL_AYAHS

    BackHandler(onBack = onBack)

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        if (isAr) "مركز التفاسير والترجمات والتنزيل" else "Tafsir, Translations & Offline",
                        fontWeight = FontWeight.Bold
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("tafsir_hub_back_btn")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = strings.cancelBtn)
                    }
                }
            )
        }
    ) { padding ->
        Column(modifier = Modifier.fillMaxSize().padding(padding)) {
            PrimaryTabRow(selectedTabIndex = activeTab) {
                Tab(
                    selected = activeTab == 0,
                    onClick = { activeTab = 0 },
                    text = { Text(if (isAr) "التفاسير المعتمدة" else "Tafsirs", maxLines = 1) },
                    modifier = Modifier.testTag("tafsir_tab_tafsirs")
                )
                Tab(
                    selected = activeTab == 1,
                    onClick = { activeTab = 1 },
                    text = { Text(if (isAr) "الترجمات الموثوقة" else "Translations", maxLines = 1) },
                    modifier = Modifier.testTag("tafsir_tab_translations")
                )
            }

            val itemsList = if (activeTab == 0) AuthenticEditions.tafsirEditions else AuthenticEditions.translationEditions
            val activeId = if (activeTab == 0) profile.selectedTafsirId else profile.selectedTranslationId

            LazyColumn(
                contentPadding = PaddingValues(16.dp, 14.dp, 16.dp, 110.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Storage & Full Offline Mushaf card
                item {
                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Filled.Storage, null, tint = MaterialTheme.colorScheme.primary)
                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        text = if (isAr) "إدارة القراءة دون إنترنت" else "Offline Library & Storage",
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = MaterialTheme.colorScheme.surface
                                ) {
                                    Text(
                                        text = totalStorageMb,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    )
                                }
                            }
                            Text(
                                text = if (isAr)
                                    "المصحف العثماني المحفوظ: $masterAyahCount / 6236 آية • السور المخزنة مؤقتاً: $cachedCount / 114."
                                else "Master Uthmani text: $masterAyahCount / 6236 ayahs • Cached surahs: $cachedCount / 114.",
                                style = MaterialTheme.typography.bodySmall
                            )
                            Text(
                                text = if (isAr)
                                    "ملاحظة علمية: نعتمد فقط التفاسير والترجمات الموثقة من AlQuran.cloud / Tanzil، ولا نعرض أسباب نزول أو إعراب غير موثق أو مولّد."
                                else "Note: Only verified AlQuran.cloud / Tanzil tafsirs and translations are used; no fabricated Asbab al-Nuzul or I'rab.",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f)
                            )
                            if (downloadId != null) {
                                LinearProgressIndicator(
                                    progress = { downloadProgress.coerceIn(0f, 1f) },
                                    modifier = Modifier.fillMaxWidth()
                                )
                                if (downloadStatus.isNotBlank()) {
                                    Text(downloadStatus, style = MaterialTheme.typography.labelSmall)
                                }
                            }
                            val isDownloadingFull = downloadId == MadinahMushafReference.SOURCE_EDITION_ID
                            Button(
                                onClick = {
                                    if (isFullQuranDownloaded) viewModel.runQuranIntegrityAudit()
                                    else viewModel.downloadFullOfflineQuranPack()
                                },
                                enabled = downloadId == null,
                                modifier = Modifier.fillMaxWidth().testTag("tafsir_hub_download_quran_btn")
                            ) {
                                if (isDownloadingFull) {
                                    CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.onPrimary)
                                } else {
                                    Icon(
                                        if (isFullQuranDownloaded) Icons.Filled.Verified else Icons.Filled.CloudDownload,
                                        null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    if (isFullQuranDownloaded) {
                                        if (isAr) "المصحف مكتمل — إعادة فحص SHA-256" else "Full Quran Offline — Re-verify SHA-256"
                                    } else {
                                        if (isAr) "تحميل المصحف العثماني الكامل (٦٬٢٣٦ آية)" else "Download Full Uthmani Quran (6,236 ayahs)"
                                    }
                                )
                            }
                        }
                    }
                }

                items(itemsList, key = { it.id }) { edition ->
                    val isSelected = edition.id == activeId
                    val meta = metaById[edition.id]
                    val isOffline = meta != null && meta.ayahCount >= MadinahMushafReference.EXPECTED_TOTAL_AYAHS
                    val isDownloadingThis = downloadId == edition.id
                    val sizeMb = meta?.let { String.format(java.util.Locale.ENGLISH, "%.1f MB", it.sizeBytes / (1024.0 * 1024.0)) }

                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = if (isSelected) MaterialTheme.colorScheme.secondaryContainer
                            else MaterialTheme.colorScheme.surfaceContainerLowest
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(
                                width = if (isSelected) 2.dp else 1.dp,
                                color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                                shape = RoundedCornerShape(18.dp)
                            )
                            .clickable {
                                if (activeTab == 0) viewModel.updateTafsir(edition.id)
                                else viewModel.updateTranslation(edition.id)
                                viewModel.showToast(
                                    if (isAr) "تم اعتماد: ${edition.nameAr}" else "Selected: ${edition.nameEn}"
                                )
                            }
                            .testTag("edition_card_${edition.id}")
                    ) {
                        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(
                                            if (activeTab == 0) Icons.Filled.MenuBook else Icons.Filled.Translate,
                                            null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(Modifier.width(6.dp))
                                        Text(
                                            text = if (isAr) edition.nameAr else edition.nameEn,
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Spacer(Modifier.width(6.dp))
                                        Icon(
                                            Icons.Filled.Verified,
                                            contentDescription = "Verified Source",
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                    if (edition.subtitle.isNotBlank()) {
                                        Text(
                                            text = edition.subtitle,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = MaterialTheme.colorScheme.surfaceVariant
                                    ) {
                                        Text(
                                            text = "${edition.id} • ${edition.licenseInfo}",
                                            style = MaterialTheme.typography.labelSmall,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                        )
                                    }
                                }
                                if (isSelected) {
                                    Icon(
                                        Icons.Filled.CheckCircle,
                                        contentDescription = "Active",
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(26.dp)
                                    )
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                if (isOffline) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Icon(Icons.Filled.CloudDone, null, modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.primary)
                                        Text(
                                            text = if (isAr) "محفوظ أوفلاين • $sizeMb • ${meta?.sha256?.take(8)}…"
                                            else "Offline • $sizeMb • ${meta?.sha256?.take(8)}…",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                    IconButton(
                                        onClick = { pendingDeleteEdition = edition.id to (if (isAr) edition.nameAr else edition.nameEn) },
                                        modifier = Modifier.testTag("delete_edition_${edition.id}")
                                    ) {
                                        Icon(
                                            Icons.Filled.Delete,
                                            contentDescription = if (isAr) "حذف الحزمة" else "Delete Pack",
                                            tint = MaterialTheme.colorScheme.error
                                        )
                                    }
                                } else {
                                    Text(
                                        text = if (isAr) "يتطلب إنترنت أو تنزيل مستقل" else "Requires network or offline pack",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = MaterialTheme.colorScheme.primaryContainer,
                                        onClick = {
                                            if (downloadId == null) {
                                                viewModel.downloadQuranEditionPack(
                                                    edition,
                                                    if (activeTab == 0) "tafsir" else "translation"
                                                )
                                            }
                                        },
                                        modifier = Modifier.testTag("download_edition_${edition.id}")
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            if (isDownloadingThis) {
                                                CircularProgressIndicator(modifier = Modifier.size(14.dp), strokeWidth = 2.dp)
                                            } else {
                                                Icon(Icons.Filled.CloudDownload, null, modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.primary)
                                            }
                                            Text(
                                                text = if (isDownloadingThis) "${(downloadProgress * 100).toInt()}%"
                                                else if (isAr) "تنزيل" else "Download",
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                item {
                    Spacer(Modifier.height(4.dp))
                    Button(
                        onClick = {
                            onBack()
                            viewModel.openSurah(
                                profile.lastSurah.toInt().coerceIn(1, 114),
                                scrollToAyah = profile.lastAyah.toInt().coerceAtLeast(1)
                            )
                        },
                        modifier = Modifier.fillMaxWidth().testTag("tafsir_open_reader_btn")
                    ) {
                        Icon(Icons.Filled.MenuBook, null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(if (isAr) "فتح المصحف بهذه النسخة" else "Open Mushaf with Active Edition")
                    }
                }
            }
        }
    }

    pendingDeleteEdition?.let { (id, label) ->
        com.example.ui.admin.AdminConfirmDeleteDialog(
            isArabic = isAr,
            itemLabel = label,
            onConfirm = {
                viewModel.deleteOfflineQuranEdition(id)
                pendingDeleteEdition = null
            },
            onDismiss = { pendingDeleteEdition = null }
        )
    }
}
