package com.example.ui.admin

import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.FontDownload
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.model.AuthenticEditions
import com.example.model.MadinahMushafReference
import com.example.model.MushafFontOption
import com.example.ui.MainViewModel
import com.example.ui.appStrings
import com.example.ui.mushafFontFamily
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Admin Mushaf Manager (إدارة المصحف الشريف):
 * - Verified source, version, counts (114 / 6236), and SHA-256 checksum
 * - Live Integrity Audit & Full Offline Quran re-download
 * - Tafsir & Translation offline pack manager
 * - Approved bundled Quran fonts catalog with live preview
 * - Read-only governance blocking direct unreviewed edits to Quran text
 * - Quran Audit Log (`quran_audit_log`)
 */
@Composable
fun AdminMushafManagerSection(viewModel: MainViewModel) {
    val strings = appStrings()
    val isAr = strings.isArabic
    val masterCount by viewModel.masterAyahCount.collectAsStateWithLifecycle()
    val sourceMetas by viewModel.quranSourceMetasFlow.collectAsStateWithLifecycle()
    val auditLogs by viewModel.quranAuditLogsFlow.collectAsStateWithLifecycle()
    val integrityReport by viewModel.lastIntegrityReport.collectAsStateWithLifecycle()
    val downloadId by viewModel.mushafDownloadEditionId.collectAsStateWithLifecycle()
    val downloadProgress by viewModel.mushafDownloadProgress.collectAsStateWithLifecycle()
    val downloadStatus by viewModel.mushafDownloadStatus.collectAsStateWithLifecycle()

    val metaById = remember(sourceMetas) { sourceMetas.associateBy { it.editionId } }
    val fullMeta = metaById[MadinahMushafReference.SOURCE_EDITION_ID]
    val dateFmt = remember(isAr) { SimpleDateFormat("yyyy-MM-dd HH:mm", if (isAr) Locale("ar") else Locale.ENGLISH) }
    var pendingDeleteEdition by remember { androidx.compose.runtime.mutableStateOf<Pair<String, String>?>(null) }

    LazyColumn(
        contentPadding = PaddingValues(16.dp, 14.dp, 16.dp, 100.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // 1. Strict Quran Governance Notice (blocks unreviewed direct text edits)
        item {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(Icons.Filled.Lock, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Column(Modifier.weight(1f)) {
                        Text(
                            text = if (isAr) "حماية النص القرآني مفعّلة (للقراءة فقط)" else "Quran Text Protection Active (Read-Only)",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = if (isAr)
                                "يُمنع تعديل الآيات يدوياً أو عبر الذكاء الاصطناعي. تُحدّث النسخ فقط من مصادر موثقة مع مطابقة ١١٤ سورة / ٦٬٢٣٦ آية وبصمة SHA-256."
                            else "Direct manual or AI edits to Quran text are blocked. Updates are accepted only from verified sources matching 114 surahs / 6,236 ayahs & SHA-256.",
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
            }
        }

        // 2. Source Metadata + Live SHA-256 Integrity Check
        item {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(18.dp))
            ) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Filled.Security, null, tint = MaterialTheme.colorScheme.primary)
                        Text(
                            text = if (isAr) "بيانات المصدر وفحص السلامة" else "Source Metadata & Integrity Audit",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Text(
                        text = if (isAr) MadinahMushafReference.SOURCE_NAME_AR else MadinahMushafReference.SOURCE_NAME_EN,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = "${MadinahMushafReference.SOURCE_EDITION_ID} • ${MadinahMushafReference.SOURCE_URL}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = if (isAr)
                            "الآيات المحفوظة محلياً: $masterCount / ${MadinahMushafReference.EXPECTED_TOTAL_AYAHS}"
                        else "Local Master Ayahs: $masterCount / ${MadinahMushafReference.EXPECTED_TOTAL_AYAHS}",
                        style = MaterialTheme.typography.labelLarge,
                        color = if (masterCount == MadinahMushafReference.EXPECTED_TOTAL_AYAHS) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error
                    )
                    if (fullMeta != null) {
                        Text(
                            text = "Version: ${fullMeta.version} • SHA-256: ${fullMeta.sha256.take(24)}…",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = if (isAr) "آخر تحقق: ${dateFmt.format(Date(fullMeta.downloadedAtMs))}"
                            else "Last verified: ${dateFmt.format(Date(fullMeta.downloadedAtMs))}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    integrityReport?.let { report ->
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (report.verified) MaterialTheme.colorScheme.primaryContainer
                            else MaterialTheme.colorScheme.errorContainer,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    if (report.verified) Icons.Filled.Verified else Icons.Filled.Warning,
                                    null,
                                    tint = if (report.verified) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error
                                )
                                Column(Modifier.weight(1f)) {
                                    Text(
                                        text = if (isAr) report.summaryAr else report.summaryEn,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                    if (report.sha256Checksum.isNotBlank()) {
                                        Text(
                                            text = "SHA-256: ${report.sha256Checksum.take(32)}…",
                                            style = MaterialTheme.typography.labelSmall
                                        )
                                    }
                                }
                            }
                        }
                    }

                    if (downloadId != null) {
                        LinearProgressIndicator(
                            progress = { downloadProgress.coerceIn(0f, 1f) },
                            modifier = Modifier.fillMaxWidth()
                        )
                        if (downloadStatus.isNotBlank()) {
                            Text(downloadStatus, style = MaterialTheme.typography.labelSmall)
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedButton(
                            onClick = { viewModel.runQuranIntegrityAudit() },
                            modifier = Modifier.weight(1f).testTag("admin_run_quran_audit_btn")
                        ) {
                            Icon(Icons.Filled.Verified, null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(if (isAr) "فحص السلامة" else "Run Audit", style = MaterialTheme.typography.labelSmall)
                        }
                        Button(
                            onClick = { viewModel.downloadFullOfflineQuranPack() },
                            enabled = downloadId == null,
                            modifier = Modifier.weight(1f).testTag("admin_download_quran_btn")
                        ) {
                            if (downloadId == MadinahMushafReference.SOURCE_EDITION_ID) {
                                CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.onPrimary)
                            } else {
                                Icon(Icons.Filled.CloudDownload, null, modifier = Modifier.size(16.dp))
                            }
                            Spacer(Modifier.width(4.dp))
                            Text(if (isAr) "تنزيل وتوثيق" else "Sync & Verify", style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
            }
        }

        // 3. Tafsirs & Translations Offline Editions Manager
        item {
            Text(
                text = if (isAr) "التفاسير والترجمات المعتمدة (${AuthenticEditions.tafsirEditions.size + AuthenticEditions.translationEditions.size})"
                else "Verified Tafsirs & Translations",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold
            )
        }
        items(AuthenticEditions.tafsirEditions + AuthenticEditions.translationEditions, key = { it.id }) { ed ->
            val meta = metaById[ed.id]
            val isOffline = meta != null && meta.ayahCount >= MadinahMushafReference.EXPECTED_TOTAL_AYAHS
            val kind = if (AuthenticEditions.tafsirEditions.any { it.id == ed.id }) "tafsir" else "translation"
            Card(
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(
                            text = if (isAr) ed.nameAr else ed.nameEn,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "${ed.id} • ${if (kind == "tafsir") (if (isAr) "تفسير" else "Tafsir") else (if (isAr) "ترجمة" else "Translation")} • ${ed.licenseInfo}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (meta != null) {
                            Text(
                                text = "✓ ${meta.ayahCount} آية • SHA-256: ${meta.sha256.take(12)}…",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                    if (isOffline) {
                        Row {
                            Icon(Icons.Filled.CheckCircle, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.padding(end = 4.dp).align(Alignment.CenterVertically))
                            IconButton(
                                onClick = { pendingDeleteEdition = ed.id to (if (isAr) ed.nameAr else ed.nameEn) },
                                modifier = Modifier.testTag("admin_delete_edition_${ed.id}")
                            ) {
                                Icon(Icons.Filled.Delete, contentDescription = if (isAr) "حذف الحزمة" else "Delete pack", tint = MaterialTheme.colorScheme.error)
                            }
                        }
                    } else {
                        IconButton(
                            onClick = { if (downloadId == null) viewModel.downloadQuranEditionPack(ed, kind) },
                            enabled = downloadId == null
                        ) {
                            if (downloadId == ed.id) {
                                CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                            } else {
                                Icon(Icons.Filled.CloudDownload, contentDescription = "Download", tint = MaterialTheme.colorScheme.primary)
                            }
                        }
                    }
                }
            }
        }

        // 4. Approved Quran Fonts Catalog (bundled OFL fonts)
        item {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Icon(Icons.Filled.FontDownload, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                Text(
                    text = if (isAr) "الخطوط القرآنية المعتمدة والمدمجة (${MushafFontOption.entries.size})" else "Approved Bundled Quran Fonts",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
            }
        }
        items(MushafFontOption.entries, key = { it.id }) { fontOpt ->
            Card(
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(14.dp))
            ) {
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text(if (isAr) fontOpt.labelAr else fontOpt.labelEn, fontWeight = FontWeight.Bold)
                        Text(fontOpt.sourceInfo, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Text(
                        text = "بِسْمِ ٱللَّهِ ٱلرَّحْمَٰنِ ٱلرَّحِيمِ ﴿١﴾",
                        fontFamily = mushafFontFamily(fontOpt),
                        fontSize = 22.sp,
                        lineHeight = 36.sp,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }

        // 5. Quran Audit & Approval Log
        item {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Icon(Icons.Filled.History, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                Text(
                    text = if (isAr) "سجل المراجعة والتحقق القرآني (${auditLogs.size})" else "Quran Audit & Review Log (${auditLogs.size})",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
            }
        }
        if (auditLogs.isEmpty()) {
            item {
                Text(
                    text = if (isAr) "لا توجد عمليات مسجلة بعد. اضغط «فحص السلامة» أو «تنزيل وتوثيق» لإنشاء أول سجل."
                    else "No audit entries yet. Run an audit or download a pack to record verification events.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        } else {
            items(auditLogs.take(30), key = { it.id }) { log ->
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(
                                text = "${log.action} • ${log.editionId}",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = log.status.uppercase(Locale.ENGLISH),
                                style = MaterialTheme.typography.labelSmall,
                                color = if (log.status in setOf("verified", "approved")) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error
                            )
                        }
                        if (log.details.isNotBlank()) {
                            Text(log.details, style = MaterialTheme.typography.bodySmall)
                        }
                        Text(
                            text = "${dateFmt.format(Date(log.createdAtMs))} • ${log.reviewer}" +
                                if (log.checksum.isNotBlank()) " • ${log.checksum.take(12)}…" else "",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }

    pendingDeleteEdition?.let { (id, label) ->
        AdminConfirmDeleteDialog(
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
