package com.example.ui.admin

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.HighQuality
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Radio
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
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
import com.example.data.Mp3QuranRadioApi
import com.example.data.QuranAudioDownloadManager
import com.example.model.AudioQuality
import com.example.model.AudioQualityPolicy
import com.example.model.AudioQualityResolver
import com.example.model.AudioQualitySavingsHelper
import com.example.model.AudioUrlResolver
import com.example.model.RadioHealthStatus
import com.example.ui.MainViewModel
import com.example.ui.OfflineRadioController
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.util.concurrent.TimeUnit

private data class QualitySourceRow(
    val id: String,
    val titleAr: String,
    val titleEn: String,
    val isReciter: Boolean,
    val lowUrl: String,
    val mediumUrl: String,
    val highUrl: String,
    val lowEstBytes: Long,
    val mediumEstBytes: Long,
    val highEstBytes: Long
) {
    fun urlFor(quality: AudioQuality): String = when (quality) {
        AudioQuality.LOW -> lowUrl
        AudioQuality.MEDIUM -> mediumUrl
        AudioQuality.HIGH -> highUrl
    }

    fun estBytesFor(quality: AudioQuality): Long = when (quality) {
        AudioQuality.LOW -> lowEstBytes
        AudioQuality.MEDIUM -> mediumEstBytes
        AudioQuality.HIGH -> highEstBytes
    }
}

private data class LinkProbeResult(
    val ok: Boolean,
    val summary: String,
    val isLiveBlocked: Boolean = false
)

/**
 * Isolated Luxury Admin tab for managing global download quality policy (`audio_quality_policy/global`),
 * inspecting reciter & downloadable radio quality URLs + estimated sizes, and live-testing links.
 */
@Composable
fun AdminAudioQualityPolicySection(
    viewModel: MainViewModel,
    radioController: OfflineRadioController?,
    isAr: Boolean
) {
    val scope = rememberCoroutineScope()
    val remotePolicy by viewModel.audioQualityPolicyFlow.collectAsStateWithLifecycle()
    val remoteRecitersUi by viewModel.remoteRecitersState.collectAsStateWithLifecycle()
    val radioEpisodes = radioController?.episodes?.collectAsStateWithLifecycle()?.value.orEmpty()

    var draft by remember { mutableStateOf(remotePolicy) }
    var isSaving by remember { mutableStateOf(false) }
    var feedback by remember { mutableStateOf<AdminFeedbackMessage?>(null) }
    var confirmDisableTier by remember { mutableStateOf<AudioQuality?>(null) }
    var searchQuery by remember { mutableStateOf("") }
    var sourceFilter by remember { mutableStateOf("all") } // all, reciters, radio, missing_low
    var sortByLowMissing by remember { mutableStateOf(false) }

    val probeResults = remember { mutableStateMapOf<String, LinkProbeResult>() }
    val probingKeys = remember { mutableStateMapOf<String, Boolean>() }

    LaunchedEffect(remotePolicy.policyVersion) {
        if (!isSaving) draft = remotePolicy
    }

    val hasUnsavedChanges = draft.lowEnabled != remotePolicy.lowEnabled ||
        draft.mediumEnabled != remotePolicy.mediumEnabled ||
        draft.highEnabled != remotePolicy.highEnabled ||
        draft.defaultQualityKey != remotePolicy.defaultQualityKey

    val allSources = remember(remoteRecitersUi, radioEpisodes) {
        val reciterRows = viewModel.allReciters().map { r ->
            val variants = AudioQualityResolver.getAvailableVariantsForReciter(
                reciter = r,
                surahNumber = 1,
                estimatedDurationSec = 70_000L
            )
            val lowV = variants.firstOrNull { it.quality == AudioQuality.LOW }
            val medV = variants.firstOrNull { it.quality == AudioQuality.MEDIUM }
            val highV = variants.firstOrNull { it.quality == AudioQuality.HIGH }
            QualitySourceRow(
                id = "reciter:${r.id}",
                titleAr = r.nameAr,
                titleEn = r.nameEn,
                isReciter = true,
                lowUrl = lowV?.url.orEmpty().ifBlank { r.lowQualityUrl },
                mediumUrl = medV?.url.orEmpty().ifBlank { r.mediumQualityUrl },
                highUrl = highV?.url.orEmpty().ifBlank { r.highQualityUrl },
                lowEstBytes = lowV?.estimatedSizeBytes ?: if (r.lowQualityUrl.isNotBlank()) AudioQualitySavingsHelper.estimateFullMushafBytes(r.lowBitrate.takeIf { it > 0 } ?: 40) else 0L,
                mediumEstBytes = medV?.estimatedSizeBytes ?: 0L,
                highEstBytes = highV?.estimatedSizeBytes ?: 0L
            )
        }
        val radioRows = radioEpisodes
            .filter { it.isDownloadEligible && !AudioUrlResolver.isLiveStreamUrl(it.audioUrl) }
            .map { ep ->
                val variants = AudioQualityResolver.getAvailableVariantsForEpisode(ep)
                val lowV = variants.firstOrNull { it.quality == AudioQuality.LOW }
                val medV = variants.firstOrNull { it.quality == AudioQuality.MEDIUM }
                val highV = variants.firstOrNull { it.quality == AudioQuality.HIGH }
                QualitySourceRow(
                    id = "radio:${ep.id}",
                    titleAr = ep.titleAr,
                    titleEn = ep.titleEn,
                    isReciter = false,
                    lowUrl = lowV?.url.orEmpty().ifBlank { ep.lowQualityUrl },
                    mediumUrl = medV?.url.orEmpty().ifBlank { ep.mediumQualityUrl },
                    highUrl = highV?.url.orEmpty().ifBlank { ep.highQualityUrl },
                    lowEstBytes = lowV?.estimatedSizeBytes ?: 0L,
                    mediumEstBytes = medV?.estimatedSizeBytes ?: ep.estimatedSizeBytes,
                    highEstBytes = highV?.estimatedSizeBytes ?: 0L
                )
            }
        reciterRows + radioRows
    }

    val filteredSources = remember(allSources, searchQuery, sourceFilter, sortByLowMissing) {
        val q = searchQuery.trim().lowercase()
        allSources.filter { row ->
            val matchQ = q.isBlank() ||
                row.titleAr.lowercase().contains(q) ||
                row.titleEn.lowercase().contains(q) ||
                row.id.lowercase().contains(q)
            val matchFilter = when (sourceFilter) {
                "reciters" -> row.isReciter
                "radio" -> !row.isReciter
                "missing_low" -> row.lowUrl.isBlank()
                else -> true
            }
            matchQ && matchFilter
        }.let { list ->
            if (sortByLowMissing) list.sortedBy { it.lowUrl.isNotBlank() }
            else list.sortedByDescending { it.lowUrl.isNotBlank() }
        }
    }

    val lowAvailableCount = remember(allSources) { allSources.count { it.lowUrl.isNotBlank() } }

    fun testUrl(key: String, rawUrl: String) {
        if (probingKeys[key] == true) return
        val resolved = rawUrl.replace("{surah}", "001").replace("{surah3}", "001").trim()
        if (resolved.isBlank()) return
        probingKeys[key] = true
        scope.launch {
            val result = probeDownloadLink(resolved, isAr)
            probeResults[key] = result
            probingKeys[key] = false
        }
    }

    fun savePolicy() {
        if (isSaving) return
        isSaving = true
        feedback = null
        viewModel.saveAudioQualityPolicyAdmin(draft.normalized()) { ok, confirmed, errMsg ->
            isSaving = false
            feedback = if (ok && confirmed != null) {
                draft = confirmed
                AdminFeedbackMessage(
                    text = if (isAr) "تم تأكيد حفظ سياسة الجودات (v${confirmed.policyVersion}) في قاعدة البيانات Firestore."
                    else "Audio quality policy (v${confirmed.policyVersion}) confirmed in Firestore.",
                    type = AdminFeedbackType.SUCCESS
                )
            } else {
                AdminFeedbackMessage(
                    text = errMsg ?: if (isAr) "تعذّر حفظ سياسة الجودات في قاعدة البيانات." else "Failed to save quality policy.",
                    type = AdminFeedbackType.ERROR
                )
            }
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(AdminColors.Canvas)
            .testTag("admin_audio_quality_policy_screen"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            AdminFeedbackBanner(message = feedback, onDismiss = { feedback = null })
        }

        item {
            AdminSectionCard(goldBorder = true) {
                AdminToolbarHeader(
                    icon = Icons.Filled.Tune,
                    title = if (isAr) "سياسة جودات التحميل العالمية" else "Global Quality Policy",
                    subtitle = if (isAr) "تفعيل/تعطيل كل جودة عالمياً وتحديد الجودة الافتراضية دون حذف أي ملفات محمّلة مسبقاً لدى المستخدمين"
                    else "Enable/disable quality tiers and set global default without deleting existing downloads",
                    badgeText = "v${remotePolicy.policyVersion}"
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    AdminStatusBadge(
                        text = if (isAr) "ضعيفة متوفرة: $lowAvailableCount / ${allSources.size}" else "Low ready: $lowAvailableCount / ${allSources.size}",
                        tone = if (lowAvailableCount > 0) AdminBadgeTone.EMERALD else AdminBadgeTone.GOLD
                    )
                    AdminStatusBadge(
                        text = if (isAr) "الافتراضية: ${draft.defaultQuality.shortLabelAr}" else "Default: ${draft.defaultQuality.shortLabelEn}",
                        tone = AdminBadgeTone.INFO
                    )
                }
            }
        }

        item {
            AdminSectionCard {
                Text(
                    text = if (isAr) "التحكم في تفعيل مستويات الجودة" else "Quality Tier Availability",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = AdminColors.InkPrimary
                )
                AudioQuality.entries.forEach { q ->
                    val enabled = draft.isEnabled(q)
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = if (enabled) AdminColors.EmeraldSoft.copy(alpha = 0.55f) else AdminColors.SurfaceSubtle,
                        border = BorderStroke(1.dp, if (enabled) AdminColors.EmeraldPrimary.copy(alpha = 0.35f) else AdminColors.BorderHairline),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = "${if (isAr) q.labelAr else q.labelEn} (${q.targetBitrateLabel})",
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = AdminColors.InkPrimary
                                )
                                Text(
                                    text = if (isAr) q.descriptionAr else q.descriptionEn,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = AdminColors.InkSecondary
                                )
                            }
                            Switch(
                                checked = enabled,
                                onCheckedChange = { wantEnable ->
                                    if (!wantEnable && !draft.canSetTierEnabled(q, false)) {
                                        feedback = AdminFeedbackMessage(
                                            text = if (isAr) "لا يمكن إيقاف جميع الجودات في وقت واحد — يجب إبقاء جودة واحدة مفعّلة على الأقل."
                                            else "At least one quality tier must remain enabled.",
                                            type = AdminFeedbackType.WARNING
                                        )
                                    } else if (!wantEnable) {
                                        confirmDisableTier = q
                                    } else {
                                        draft = draft.withTierEnabled(q, true)
                                    }
                                },
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = Color.White,
                                    checkedTrackColor = AdminColors.EmeraldPrimary
                                ),
                                modifier = Modifier.testTag("admin_policy_toggle_${q.key}")
                            )
                        }
                    }
                }

                Text(
                    text = if (isAr) "الجودة الافتراضية للتنزيلات الجديدة" else "Default Quality for New Downloads",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = AdminColors.InkPrimary
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    AudioQuality.entries.forEach { q ->
                        val allowed = draft.isEnabled(q)
                        FilterChip(
                            selected = draft.defaultQuality == q,
                            enabled = allowed,
                            onClick = { if (allowed) draft = draft.copy(defaultQualityKey = q.key).normalized() },
                            label = { Text(if (isAr) q.shortLabelAr else q.shortLabelEn, fontWeight = FontWeight.Bold, maxLines = 1) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = AdminColors.EmeraldPrimary,
                                selectedLabelColor = Color.White
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("admin_policy_default_${q.key}")
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (hasUnsavedChanges) {
                        TextButton(
                            onClick = { draft = remotePolicy },
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) {
                            Text(if (isAr) "تراجع" else "Discard", color = AdminColors.InkSecondary)
                        }
                    }
                    Spacer(Modifier.weight(1f))
                    AdminActionButton(
                        text = if (isSaving) (if (isAr) "جارٍ الحفظ..." else "Saving...") else (if (isAr) "حفظ ونشر السياسة" else "Save Policy"),
                        icon = Icons.Filled.Save,
                        enabled = !isSaving && hasUnsavedChanges,
                        onClick = { savePolicy() },
                        modifier = Modifier.testTag("admin_policy_save_btn")
                    )
                }
            }
        }

        item {
            AdminSectionCard {
                AdminToolbarHeader(
                    icon = Icons.Filled.Link,
                    title = if (isAr) "فحص روابط الجودات والأحجام" else "Quality URLs & Sizes",
                    subtitle = if (isAr) "يُستثنى البث المباشر تلقائياً. اختبر كل رابط حقيقي للتحقق من الحالة والحجم قبل النشر."
                    else "Live streams are excluded automatically. Test each real HTTPS link before publishing."
                )
                AdminSearchFilterSortBar(
                    searchQuery = searchQuery,
                    onSearchChange = { searchQuery = it },
                    searchPlaceholder = if (isAr) "ابحث عن قارئ أو حلقة إذاعية..." else "Search reciter or episode...",
                    filterOptions = listOf(
                        "all" to (if (isAr) "الكل" else "All"),
                        "reciters" to (if (isAr) "القراء" else "Reciters"),
                        "radio" to (if (isAr) "الإذاعات المسجلة" else "Radio"),
                        "missing_low" to (if (isAr) "بدون ضعيفة" else "No Low")
                    ),
                    selectedFilter = sourceFilter,
                    onSelectFilter = { sourceFilter = it },
                    sortLabel = if (sortByLowMissing) (if (isAr) "الناقص أولاً" else "Missing first") else (if (isAr) "المكتمل أولاً" else "Ready first"),
                    onCycleSort = { sortByLowMissing = !sortByLowMissing },
                    searchTag = "admin_quality_sources_search"
                )
            }
        }

        if (filteredSources.isEmpty()) {
            item {
                AdminEmptyStateCard(
                    icon = Icons.Filled.HighQuality,
                    title = if (isAr) "لا توجد مصادر مطابقة" else "No matching sources",
                    subtitle = if (isAr) "عدّل البحث أو الفلتر لعرض القراء والحلقات المسجلة." else "Adjust filters to view sources."
                )
            }
        } else {
            items(filteredSources, key = { it.id }) { row ->
                AdminSectionCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = if (row.isReciter) Icons.Filled.RecordVoiceOver else Icons.Filled.Radio,
                                contentDescription = null,
                                tint = AdminColors.EmeraldPrimary,
                                modifier = Modifier.size(20.dp)
                            )
                            Column {
                                Text(
                                    text = if (isAr) row.titleAr else row.titleEn,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = if (row.isReciter) {
                                        if (isAr) "قارئ • تقدير المصحف الكامل (114 سورة)" else "Reciter • Full Mushaf est."
                                    } else {
                                        if (isAr) "حلقة إذاعية مسجلة قابلة للتنزيل" else "Downloadable recorded episode"
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = AdminColors.InkSecondary
                                )
                            }
                        }
                        AdminStatusBadge(
                            text = if (row.lowUrl.isNotBlank()) (if (isAr) "ضعيفة متاحة" else "Low OK") else (if (isAr) "بدون ضعيفة" else "No Low"),
                            tone = if (row.lowUrl.isNotBlank()) AdminBadgeTone.EMERALD else AdminBadgeTone.GOLD
                        )
                    }

                    AudioQuality.entries.forEach { q ->
                        val url = row.urlFor(q)
                        val estBytes = row.estBytesFor(q)
                        val probeKey = "${row.id}:${q.key}"
                        val isProbing = probingKeys[probeKey] == true
                        val probe = probeResults[probeKey]
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = AdminColors.SurfaceSubtle,
                            border = BorderStroke(1.dp, AdminColors.BorderHairline),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(10.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Text(
                                            text = "${if (isAr) q.shortLabelAr else q.shortLabelEn} (${q.targetBitrateLabel})",
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = AdminColors.InkPrimary
                                        )
                                        if (estBytes > 0L) {
                                            Text(
                                                text = "~${AudioUrlResolver.formatBytes(estBytes)}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = AdminColors.EmeraldPrimary,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                        }
                                    }
                                    if (url.isNotBlank()) {
                                        if (isProbing) {
                                            CircularProgressIndicator(
                                                modifier = Modifier.size(18.dp),
                                                strokeWidth = 2.dp,
                                                color = AdminColors.EmeraldPrimary
                                            )
                                        } else {
                                            AdminOutlinedActionButton(
                                                text = if (isAr) "اختبار" else "Test",
                                                icon = Icons.Filled.PlayArrow,
                                                onClick = { testUrl(probeKey, url) },
                                                modifier = Modifier.testTag("admin_test_link_${probeKey}")
                                            )
                                        }
                                    } else {
                                        AdminStatusBadge(
                                            text = if (isAr) "غير متاح" else "Missing",
                                            tone = AdminBadgeTone.NEUTRAL
                                        )
                                    }
                                }
                                if (url.isNotBlank()) {
                                    Text(
                                        text = url,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontFamily = FontFamily.Monospace,
                                        color = AdminColors.InkSecondary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                probe?.let { res ->
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Icon(
                                            imageVector = if (res.ok && !res.isLiveBlocked) Icons.Filled.CheckCircle else Icons.Filled.ErrorOutline,
                                            contentDescription = null,
                                            tint = if (res.ok && !res.isLiveBlocked) AdminColors.EmeraldPrimary else AdminColors.Danger,
                                            modifier = Modifier.size(14.dp)
                                        )
                                        Text(
                                            text = res.summary,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (res.ok && !res.isLiveBlocked) AdminColors.EmeraldPrimary else AdminColors.Danger
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    confirmDisableTier?.let { tier ->
        AdminConfirmDeleteDialog(
            isArabic = isAr,
            itemLabel = if (isAr) tier.labelAr else tier.labelEn,
            title = if (isAr) "تأكيد تعطيل الجودة" else "Disable Quality Tier",
            message = if (isAr) {
                "سيتم إخفاء «${tier.labelAr} (${tier.targetBitrateLabel})» من التنزيلات الجديدة بعد حفظ السياسة. لن تُحذف الملفات المحمّلة مسبقاً لدى المستخدمين."
            } else {
                "${tier.labelEn} will be hidden for new downloads after saving. Existing downloaded files remain safe."
            },
            confirmLabel = if (isAr) "تعطيل الجودة" else "Disable Tier",
            onConfirm = {
                draft = draft.withTierEnabled(tier, false)
                confirmDisableTier = null
            },
            onDismiss = { confirmDisableTier = null }
        )
    }
}

private suspend fun probeDownloadLink(url: String, isAr: Boolean): LinkProbeResult = withContext(Dispatchers.IO) {
    val clean = AudioUrlResolver.normalizeHttpsStreamUrl(url)
        ?: return@withContext LinkProbeResult(
            ok = false,
            summary = if (isAr) "رابط غير صالح — يجب أن يبدأ بـ https://" else "Invalid non-HTTPS URL"
        )
    if (AudioUrlResolver.isLiveStreamUrl(clean)) {
        return@withContext LinkProbeResult(
            ok = false,
            isLiveBlocked = true,
            summary = if (isAr) "بث مباشر — غير مسموح بتنزيله كملف صوتي" else "Live stream — blocked from download"
        )
    }
    val report = Mp3QuranRadioApi.resolveFinalHttpsUrl(clean, timeoutMs = 8000L)
    if (report.status != RadioHealthStatus.WORKING) {
        return@withContext LinkProbeResult(
            ok = false,
            summary = if (isAr) "فشل الفحص (${report.message})" else "Probe failed (${report.message})"
        )
    }
    val finalUrl = report.finalUrl.ifBlank { clean }
    val client = OkHttpClient.Builder()
        .connectTimeout(8, TimeUnit.SECONDS)
        .readTimeout(8, TimeUnit.SECONDS)
        .build()
    runCatching {
        val req = Request.Builder()
            .url(finalUrl)
            .header("Range", "bytes=0-1023")
            .build()
        client.newCall(req).execute().use { resp ->
            val okStatus = resp.isSuccessful || resp.code == 206
            val size = QuranAudioDownloadManager.parseTotalBytesFromContentRange(resp.header("Content-Range"))
                ?: resp.header("Content-Length")?.toLongOrNull()
                ?: -1L
            val sizePart = if (size > 0L) " • ${AudioUrlResolver.formatBytes(size)}" else ""
            if (okStatus) {
                LinkProbeResult(
                    ok = true,
                    summary = if (isAr) "سليم ✓ HTTP ${resp.code}$sizePart" else "OK ✓ HTTP ${resp.code}$sizePart"
                )
            } else {
                LinkProbeResult(
                    ok = false,
                    summary = "HTTP ${resp.code}$sizePart"
                )
            }
        }
    }.getOrElse { err ->
        LinkProbeResult(
            ok = false,
            summary = err.localizedMessage ?: if (isAr) "تعذر الاتصال بالرابط" else "Network error"
        )
    }
}
