package com.example.ui.admin

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.HealthAndSafety
import androidx.compose.material.icons.filled.LinkOff
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Radio
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.AudioDiagnosticLog
import com.example.data.AudioDiagnosticResult
import com.example.data.AudioDiagnosticSourceType
import com.example.data.AudioDiagnosticTarget
import com.example.data.AudioDiagnosticsEngine
import com.example.data.AudioDiagnosticsStore
import com.example.data.AudioLinkClassification
import com.example.data.TimeDateFormatter
import com.example.model.AudioUrlResolver
import com.example.model.QuranRadioStation
import com.example.ui.MainViewModel
import com.example.ui.OfflineRadioController
import com.example.ui.appStrings

@Composable
fun AdminAudioDiagnosticsSection(
    viewModel: MainViewModel,
    radioController: OfflineRadioController? = null
) {
    val strings = appStrings()
    val isAr = strings.isArabic
    val use24Hour by viewModel.use24HourFlow.collectAsStateWithLifecycle()
    val scanState by AudioDiagnosticsStore.state.collectAsStateWithLifecycle()
    val runtimeLogs by AudioDiagnosticLog.entries.collectAsStateWithLifecycle()
    val remoteRecitersUi by viewModel.remoteRecitersState.collectAsStateWithLifecycle()
    val stations = radioController?.stations?.collectAsStateWithLifecycle()?.value.orEmpty()
    val episodes = radioController?.episodes?.collectAsStateWithLifecycle()?.value.orEmpty()
    val reciters = remember(remoteRecitersUi) { viewModel.allReciters() }

    val allTargets = remember(reciters, stations, episodes) {
        AudioDiagnosticsEngine.buildTargets(reciters, stations, episodes)
    }

    var filterClass by remember { mutableStateOf<AudioLinkClassification?>(null) }
    var filterSource by remember { mutableStateOf<AudioDiagnosticSourceType?>(null) }
    var showRuntimeLogs by remember { mutableStateOf(false) }

    val displayedResults = remember(scanState.results, filterClass, filterSource) {
        scanState.results.filter { res ->
            (filterClass == null || res.classification == filterClass) &&
                (filterSource == null || res.sourceType == filterSource)
        }
    }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f))
            ) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Filled.HealthAndSafety, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Column(Modifier.weight(1f)) {
                            Text(
                                text = if (isAr) "أداة تشخيص الصوت — Audio Diagnostics" else "Audio Diagnostics Tool",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = if (isAr) {
                                    "تفحص فعلياً قراءة أول 4KB من الصوت مع دعم HTTPS Redirect — بدون HEAD فقط وبدون تنزيل الملفات الكبيرة."
                                } else {
                                    "Safely probes the first 4KB of real audio bytes with HTTPS redirect upgrade — never HEAD-only or full downloads."
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
                            )
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        Button(
                            onClick = {
                                if (scanState.isScanning) AudioDiagnosticsStore.cancelScan()
                                else AudioDiagnosticsStore.runScan(allTargets, isFullScan = true)
                            },
                            modifier = Modifier.weight(1f).testTag("audio_diag_test_all_btn")
                        ) {
                            Icon(
                                if (scanState.isScanning) Icons.Filled.Stop else Icons.Filled.PlayArrow,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(
                                if (scanState.isScanning) (if (isAr) "إيقاف الفحص" else "Stop")
                                else (if (isAr) "اختبار جميع الروابط (${allTargets.size})" else "Test All (${allTargets.size})"),
                                style = MaterialTheme.typography.labelMedium,
                                maxLines = 1
                            )
                        }
                        OutlinedButton(
                            onClick = { AudioDiagnosticsStore.retryFailed(allTargets) },
                            enabled = !scanState.isScanning && scanState.failedCount > 0,
                            modifier = Modifier.weight(1f).testTag("audio_diag_retry_failed_btn")
                        ) {
                            Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(
                                if (isAr) "إعادة الفاشلة (${scanState.failedCount})" else "Retry Failed (${scanState.failedCount})",
                                style = MaterialTheme.typography.labelMedium,
                                maxLines = 1
                            )
                        }
                    }

                    if (scanState.isScanning) {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            val progress = if (scanState.totalCount > 0) {
                                scanState.scannedCount.toFloat() / scanState.totalCount.toFloat()
                            } else 0f
                            LinearProgressIndicator(
                                progress = { progress.coerceIn(0f, 1f) },
                                modifier = Modifier.fillMaxWidth()
                            )
                            Text(
                                text = if (isAr) {
                                    "جاري فحص ${scanState.scannedCount} / ${scanState.totalCount}: ${scanState.currentLabel}"
                                } else {
                                    "Scanning ${scanState.scannedCount} / ${scanState.totalCount}: ${scanState.currentLabel}"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    if (scanState.lastFullScanAtMs > 0L) {
                        Text(
                            text = (if (isAr) "آخر فحص شامل: " else "Last full scan: ") +
                                TimeDateFormatter.formatEpochDateTime(
                                    epochMs = scanState.lastFullScanAtMs,
                                    use24Hour = use24Hour,
                                    isArabic = isAr,
                                    includeSeconds = true
                                ),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
        }

        // KPI Summary Row
        if (scanState.results.isNotEmpty()) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    DiagSummaryChip(if (isAr) "بث مباشر" else "Live", scanState.liveCount, Color(0xFF0284C7))
                    DiagSummaryChip(if (isAr) "قابل للتنزيل" else "Downloadable", scanState.downloadableCount, Color(0xFF15803D))
                    DiagSummaryChip(if (isAr) "غير صالح" else "Invalid", scanState.invalidCount, Color(0xFFD97706))
                    DiagSummaryChip(if (isAr) "صلاحيات" else "Auth/403", scanState.authCount, Color(0xFF9333EA))
                    DiagSummaryChip(if (isAr) "محظور/غير متاح" else "Blocked", scanState.blockedCount, Color(0xFFB91C1C))
                }
            }
        }

        // Filter Chips: Source Type & 5 Classifications
        item {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    FilterChip(
                        selected = filterSource == null,
                        onClick = { filterSource = null },
                        label = { Text(if (isAr) "كل المصادر" else "All Sources", style = MaterialTheme.typography.labelSmall) }
                    )
                    AudioDiagnosticSourceType.entries.forEach { st ->
                        FilterChip(
                            selected = filterSource == st,
                            onClick = { filterSource = if (filterSource == st) null else st },
                            label = { Text(if (isAr) st.labelAr else st.labelEn, style = MaterialTheme.typography.labelSmall) }
                        )
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    FilterChip(
                        selected = filterClass == null,
                        onClick = { filterClass = null },
                        label = { Text(if (isAr) "كل الحالات" else "All Statuses", style = MaterialTheme.typography.labelSmall) }
                    )
                    AudioLinkClassification.entries.forEach { cls ->
                        FilterChip(
                            selected = filterClass == cls,
                            onClick = { filterClass = if (filterClass == cls) null else cls },
                            label = { Text(if (isAr) cls.labelAr else cls.labelEn, style = MaterialTheme.typography.labelSmall, maxLines = 1) }
                        )
                    }
                }
            }
        }

        if (scanState.results.isEmpty() && !scanState.isScanning) {
            item {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)
                ) {
                    Column(
                        Modifier.fillMaxWidth().padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(Icons.Filled.HealthAndSafety, null, modifier = Modifier.size(36.dp), tint = MaterialTheme.colorScheme.primary)
                        Text(
                            if (isAr) "اضغط «اختبار جميع الروابط» لفحص ${allTargets.size} رابط" else "Tap 'Test All' to scan ${allTargets.size} links",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            if (isAr) "يشمل: ${reciters.size} قارئ • ${stations.size} إذاعة • ${episodes.size} حلقة"
                            else "Includes: ${reciters.size} reciters • ${stations.size} radios • ${episodes.size} episodes",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        items(displayedResults, key = { it.id }) { res ->
            DiagnosticResultCard(
                res = res,
                isAr = isAr,
                use24Hour = use24Hour,
                onRetest = {
                    val target = allTargets.firstOrNull { it.id == res.id } ?: AudioDiagnosticTarget(
                        id = res.id,
                        sourceType = res.sourceType,
                        nameAr = res.nameAr,
                        nameEn = res.nameEn,
                        url = res.url,
                        declaredLive = res.declaredLive,
                        editionId = res.editionId,
                        surahNumber = res.surahNumber,
                        stationId = res.stationId
                    )
                    AudioDiagnosticsStore.testSingle(target)
                },
                onPlayTest = {
                    when (res.sourceType) {
                        AudioDiagnosticSourceType.RECITER -> {
                            viewModel.audioController.playSurah(
                                surahNumber = res.surahNumber,
                                surahTitle = if (isAr) "اختبار: ${res.nameAr}" else "Test: ${res.nameEn}",
                                reciterEdition = res.editionId.ifBlank { "ar.alafasy" },
                                reciterName = if (isAr) res.nameAr else res.nameEn
                            )
                        }
                        AudioDiagnosticSourceType.RADIO -> {
                            if (res.url.isNotBlank()) {
                                viewModel.audioController.playRadioStation(
                                    QuranRadioStation(res.stationId.ifBlank { res.id }, res.nameAr, res.nameEn, res.url),
                                    isArabic = isAr
                                )
                            }
                        }
                        AudioDiagnosticSourceType.EPISODE -> {
                            val ep = episodes.firstOrNull { "episode_${it.id}" == res.id }
                            val st = stations.firstOrNull { it.id == res.stationId }
                            if (ep != null && st != null) {
                                viewModel.audioController.playRadioEpisodeStream(ep, st, isArabic = isAr)
                            }
                        }
                    }
                }
            )
        }

        // Collapsible Runtime Playback & Download Error Log
        item {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)
            ) {
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            if (isAr) "سجل أخطاء التشغيل والتنزيل (${runtimeLogs.size})" else "Runtime Playback/Download Log (${runtimeLogs.size})",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Row {
                            if (runtimeLogs.isNotEmpty()) {
                                TextButton(onClick = { AudioDiagnosticLog.clear() }) {
                                    Text(if (isAr) "مسح" else "Clear", style = MaterialTheme.typography.labelSmall)
                                }
                            }
                            TextButton(onClick = { showRuntimeLogs = !showRuntimeLogs }) {
                                Text(
                                    if (showRuntimeLogs) (if (isAr) "إخفاء" else "Hide")
                                    else (if (isAr) "عرض" else "Show"),
                                    style = MaterialTheme.typography.labelSmall
                                )
                            }
                        }
                    }
                    if (showRuntimeLogs) {
                        if (runtimeLogs.isEmpty()) {
                            Text(
                                if (isAr) "لا توجد أحداث مسجّلة حتى الآن." else "No runtime events recorded yet.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        } else {
                            runtimeLogs.take(20).forEach { entry ->
                                val ts = TimeDateFormatter.formatEpochDateTime(
                                    epochMs = entry.timestampMs,
                                    use24Hour = use24Hour,
                                    isArabic = isAr,
                                    includeSeconds = true
                                )
                                Text(
                                    text = "[$ts] ${entry.stage}: ${entry.detail}${if (entry.url.isNotBlank()) "\n${entry.url}" else ""}",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontFamily = FontFamily.Monospace,
                                    color = if (entry.stage.contains("ERROR") || entry.stage.contains("FAIL") || entry.stage.contains("TIMEOUT")) {
                                        MaterialTheme.colorScheme.error
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    }
                                )
                                HorizontalDivider()
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DiagSummaryChip(label: String, count: Int, color: Color) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = color.copy(alpha = 0.12f)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text("$count", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = color)
            Text(label, style = MaterialTheme.typography.labelSmall, color = color, maxLines = 1)
        }
    }
}

@Composable
private fun DiagnosticResultCard(
    res: AudioDiagnosticResult,
    isAr: Boolean,
    use24Hour: Boolean,
    onRetest: () -> Unit,
    onPlayTest: () -> Unit
) {
    val (accent, badgeIcon) = when (res.classification) {
        AudioLinkClassification.LIVE_STREAM -> Color(0xFF0284C7) to Icons.Filled.Radio
        AudioLinkClassification.DOWNLOADABLE_AUDIO -> Color(0xFF15803D) to Icons.Filled.CloudDownload
        AudioLinkClassification.INVALID_URL -> Color(0xFFD97706) to Icons.Filled.LinkOff
        AudioLinkClassification.AUTH_REQUIRED -> Color(0xFF9333EA) to Icons.Filled.Lock
        AudioLinkClassification.BLOCKED_OR_UNAVAILABLE -> Color(0xFFB91C1C) to Icons.Filled.Block
    }

    Card(
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
        modifier = Modifier.fillMaxWidth().testTag("audio_diag_row_${res.id}")
    ) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(badgeIcon, contentDescription = null, tint = accent, modifier = Modifier.size(20.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        text = if (isAr) res.nameAr else res.nameEn,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        maxLines = 2
                    )
                    Text(
                        text = (if (isAr) res.sourceType.labelAr else res.sourceType.labelEn) +
                            " • " + (if (isAr) res.classification.labelAr else res.classification.labelEn),
                        style = MaterialTheme.typography.labelSmall,
                        color = accent,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                if (res.playable && res.url.isNotBlank()) {
                    IconButton(onClick = onPlayTest) {
                        Icon(Icons.Filled.PlayArrow, contentDescription = "Test Play", tint = MaterialTheme.colorScheme.primary)
                    }
                }
                IconButton(onClick = onRetest) {
                    Icon(Icons.Filled.Refresh, contentDescription = "Retest")
                }
            }

            // URL
            Text(
                text = res.url.ifBlank { if (isAr) "— (لا يوجد رابط)" else "— (empty)" },
                style = MaterialTheme.typography.labelSmall,
                fontFamily = FontFamily.Monospace,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            if (res.upgradedToHttps && res.finalUrl.isNotBlank() && res.finalUrl != res.url) {
                Text(
                    text = (if (isAr) "تحويل HTTPS آمن: " else "HTTPS Redirect: ") + res.finalUrl,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            HorizontalDivider()

            // Structured Metadata Grid (All 10 requested fields)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                DiagField(
                    label = if (isAr) "الاتصال" else "Connection",
                    value = if (res.connected) (if (isAr) "متصل ✓" else "Connected ✓") else (if (isAr) "فشل ✗" else "Failed ✗"),
                    color = if (res.connected) Color(0xFF15803D) else Color(0xFFB91C1C),
                    modifier = Modifier.weight(1f)
                )
                DiagField(
                    label = "HTTP",
                    value = if (res.httpCode > 0) "${res.httpCode}" else "—",
                    color = if (res.httpCode in 200..299) Color(0xFF15803D) else MaterialTheme.colorScheme.error,
                    modifier = Modifier.weight(0.7f)
                )
                DiagField(
                    label = if (isAr) "الحجم" else "Size",
                    value = res.fileSizeBytes?.let { AudioUrlResolver.formatBytes(it) }
                        ?: if (res.classification == AudioLinkClassification.LIVE_STREAM) (if (isAr) "بث مستمر" else "Live") else "—",
                    modifier = Modifier.weight(1f)
                )
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                DiagField(
                    label = if (isAr) "نوع المحتوى" else "Content-Type",
                    value = res.contentType.ifBlank { "—" } + if (res.detectedFormat.isNotBlank()) " (${res.detectedFormat})" else "",
                    modifier = Modifier.weight(1.3f)
                )
                DiagField(
                    label = if (isAr) "التشغيل" else "Playable",
                    value = if (res.playable) (if (isAr) "نعم ✓" else "Yes ✓") else (if (isAr) "لا ✗" else "No ✗"),
                    color = if (res.playable) Color(0xFF15803D) else Color(0xFFB91C1C),
                    modifier = Modifier.weight(0.7f)
                )
                DiagField(
                    label = if (isAr) "التنزيل" else "Download",
                    value = if (res.downloadable) (if (isAr) "نعم ✓" else "Yes ✓") else (if (isAr) "لا ✗" else "No ✗"),
                    color = if (res.downloadable) Color(0xFF15803D) else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(0.7f)
                )
            }

            if (res.failureReasonAr.isNotBlank() || res.failureReasonEn.isNotBlank()) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.6f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(Modifier.padding(horizontal = 10.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Filled.ErrorOutline, contentDescription = null, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(16.dp))
                        Text(
                            text = (if (isAr) "السبب: " else "Reason: ") + if (isAr) res.failureReasonAr else res.failureReasonEn,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onErrorContainer
                        )
                    }
                }
            }

            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = (if (isAr) "آخر اختبار: " else "Checked: ") +
                        if (res.lastCheckedAtMs > 0L) TimeDateFormatter.formatEpochDateTime(
                            epochMs = res.lastCheckedAtMs,
                            use24Hour = use24Hour,
                            isArabic = isAr,
                            includeSeconds = true
                        ) else "—",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (res.bytesSampled > 0) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                        Icon(Icons.Filled.CheckCircle, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(12.dp))
                        Text(
                            text = "${res.bytesSampled} B",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DiagField(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    color: Color = MaterialTheme.colorScheme.onSurface
) {
    Column(modifier = modifier) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(1.dp))
        Text(
            value,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
            color = color,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
