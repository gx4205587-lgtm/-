package com.example.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CleaningServices
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.filled.SdStorage
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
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
import com.example.model.AudioQuality
import com.example.model.AudioQualityPolicy
import com.example.model.AudioQualityResolver
import com.example.model.AudioQualitySavingsHelper
import com.example.model.AudioQualityVariant
import com.example.model.AudioUrlResolver
import com.example.model.DownloadSettingsState
import com.example.model.DownloadStorageLocation
import com.example.model.NetworkCheckOutcome
import com.example.ui.theme.Emerald900
import com.example.ui.theme.Emerald950
import com.example.ui.theme.Gold300
import com.example.ui.theme.Gold400

/**
 * Modal bottom sheet presenting ONLY genuinely available audio qualities from the real source.
 * Never fakes or upscales an unavailable quality.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AudioQualityPickerSheet(
    titleAr: String,
    titleEn: String,
    subtitleAr: String = "",
    subtitleEn: String = "",
    availableVariants: List<AudioQualityVariant>,
    settings: DownloadSettingsState,
    policy: AudioQualityPolicy = AudioQualityPolicy(),
    isOnline: Boolean = true,
    isWifi: Boolean = true,
    isArabic: Boolean = true,
    onSaveDefaultQuality: ((AudioQuality) -> Unit)? = null,
    onDismiss: () -> Unit,
    onConfirm: (AudioQualityVariant) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        AudioQualityPickerContent(
            titleAr = titleAr,
            titleEn = titleEn,
            subtitleAr = subtitleAr,
            subtitleEn = subtitleEn,
            availableVariants = availableVariants,
            settings = settings,
            policy = policy,
            isOnline = isOnline,
            isWifi = isWifi,
            isArabic = isArabic,
            onSaveDefaultQuality = onSaveDefaultQuality,
            onDismiss = onDismiss,
            onConfirm = onConfirm
        )
    }
}

@Composable
internal fun AudioQualityPickerContent(
    titleAr: String,
    titleEn: String,
    subtitleAr: String = "",
    subtitleEn: String = "",
    availableVariants: List<AudioQualityVariant>,
    settings: DownloadSettingsState,
    policy: AudioQualityPolicy = AudioQualityPolicy(),
    isOnline: Boolean = true,
    isWifi: Boolean = true,
    isArabic: Boolean = true,
    onSaveDefaultQuality: ((AudioQuality) -> Unit)? = null,
    onDismiss: () -> Unit,
    onConfirm: (AudioQualityVariant) -> Unit
) {
    val enforcedVariants = remember(availableVariants, policy) {
        policy.enforceOn(availableVariants)
    }
    val adminDisabledVariants = remember(availableVariants, policy) {
        policy.disabledFrom(availableVariants)
    }
    val lowMissingFromSource = remember(availableVariants, policy) {
        availableVariants.isNotEmpty() &&
            policy.isEnabled(AudioQuality.LOW) &&
            availableVariants.none { it.quality == AudioQuality.LOW }
    }
    val effectivePreferred = remember(settings.defaultQuality, policy) {
        policy.effectiveDefault(settings.defaultQuality)
    }
    val initialVariant = remember(enforcedVariants, effectivePreferred) {
        AudioQualityResolver.pickPreferredVariant(enforcedVariants, effectivePreferred)
    }
    var selectedQuality by remember(enforcedVariants) {
        mutableStateOf(initialVariant?.quality)
    }
    var saveAsDefault by remember(enforcedVariants) {
        mutableStateOf(false)
    }
    val chosenVariant = enforcedVariants.firstOrNull { it.quality == selectedQuality } ?: initialVariant
    val showLargeWarning = chosenVariant != null &&
        AudioQualityResolver.shouldWarnLargeFile(chosenVariant.estimatedSizeBytes, settings)
    val networkOutcome = AudioQualityResolver.checkNetworkPolicy(isOnline, isWifi, settings)

    val heroStart = Emerald950
    val accent = Gold300

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 18.dp)
            .padding(bottom = 28.dp)
            .testTag("quality_picker_sheet"),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(heroStart)
                    .border(1.dp, accent.copy(alpha = 0.6f), RoundedCornerShape(14.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Filled.GraphicEq, contentDescription = null, tint = accent, modifier = Modifier.size(22.dp))
            }
            Column(Modifier.weight(1f)) {
                Text(
                    text = if (isArabic) "اختر جودة التنزيل" else "Choose Download Quality",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = if (isArabic) titleAr else titleEn,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.primary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                val sub = if (isArabic) subtitleAr else subtitleEn
                if (sub.isNotBlank()) {
                    Text(
                        text = sub,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        if (enforcedVariants.isEmpty()) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.65f),
                modifier = Modifier.fillMaxWidth().testTag("quality_picker_empty")
            ) {
                Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Icon(Icons.Filled.Warning, contentDescription = null, tint = MaterialTheme.colorScheme.error)
                    Text(
                        text = if (adminDisabledVariants.isNotEmpty()) {
                            if (isArabic) "الجودات المتاحة لهذا الملف موقوفة حالياً من إدارة التطبيق."
                            else "Available qualities for this item are currently disabled by Admin."
                        } else {
                            if (isArabic) {
                                "لا توجد جودات صوتية قابلة للتنزيل من المصدر الأصلي لهذا الملف."
                            } else {
                                "No downloadable audio qualities are available from the original source."
                            }
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onErrorContainer
                    )
                }
            }
            TextButton(onClick = onDismiss, modifier = Modifier.align(Alignment.End)) {
                Text(if (isArabic) "إغلاق" else "Close")
            }
            return
        }

        Text(
            text = if (isArabic) {
                "تظهر هنا الجودات المتاحة فعلياً من المصدر الأصلي والمفعّلة من الإدارة فقط دون أي تحويل وهمي."
            } else {
                "Only genuinely available, enabled qualities are listed (no fake upscaling)."
            },
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        enforcedVariants.forEach { variant ->
            val isSelected = chosenVariant?.quality == variant.quality
            val savingsPct = AudioQualitySavingsHelper.savingsPercentVsLargest(variant, enforcedVariants)
            val sizeLabel = if (variant.estimatedSizeBytes > 0L) {
                "~${AudioUrlResolver.formatBytes(variant.estimatedSizeBytes)}"
            } else {
                if (isArabic) "يُحدد عند التنزيل" else "Size from server"
            }

            Surface(
                shape = RoundedCornerShape(16.dp),
                color = if (isSelected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f) else MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(
                    width = if (isSelected) 1.5.dp else 1.dp,
                    color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline.copy(alpha = 0.3f)
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { selectedQuality = variant.quality }
                    .testTag("quality_option_${variant.quality.key}")
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = if (isSelected) Icons.Filled.CheckCircle else Icons.Filled.RadioButtonUnchecked,
                        contentDescription = if (isArabic) variant.quality.labelAr else variant.quality.labelEn,
                        tint = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = if (isArabic) variant.quality.labelAr else variant.quality.labelEn,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = MaterialTheme.colorScheme.secondaryContainer
                            ) {
                                Text(
                                    text = variant.format.label,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                                )
                            }
                            if (variant.quality == settings.defaultQuality) {
                                Surface(shape = RoundedCornerShape(6.dp), color = MaterialTheme.colorScheme.primaryContainer) {
                                    Text(
                                        text = if (isArabic) "افتراضية" else "Default",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                                    )
                                }
                            }
                        }
                        Text(
                            text = if (isArabic) variant.quality.descriptionAr else variant.quality.descriptionEn,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = if (savingsPct > 0) {
                                val saveText = if (isArabic) "توفير ~$savingsPct% من الحجم" else "Save ~$savingsPct%"
                                "${variant.bitrateLabel} (${variant.quality.targetBitrateLabel}) • $saveText"
                            } else {
                                "${variant.bitrateLabel} (${variant.quality.targetBitrateLabel})"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Medium
                        )
                    }
                    Text(
                        text = sizeLabel,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }

        if (lowMissingFromSource) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                modifier = Modifier.fillMaxWidth().testTag("quality_low_unavailable_note")
            ) {
                Text(
                    text = if (isArabic) {
                        "ملاحظة: نسخة الجودة الضعيفة (32–48 kbps) غير متوفرة حالياً من المصدر الأصلي لهذا الملف، لذلك نعرض الجودات الحقيقية المتاحة فقط."
                    } else {
                        "Note: A Low Quality (32–48 kbps) file is not provided by the original source for this item."
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp)
                )
            }
        }

        if (adminDisabledVariants.isNotEmpty()) {
            val disabledNames = adminDisabledVariants.joinToString("، ") {
                if (isArabic) it.quality.shortLabelAr else it.quality.shortLabelEn
            }
            Text(
                text = if (isArabic) "مخفية بقرار الإدارة: $disabledNames" else "Disabled by Admin: $disabledNames",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        if (onSaveDefaultQuality != null && chosenVariant != null) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { saveAsDefault = !saveAsDefault }
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(
                            text = if (isArabic) "حفظ كجودة افتراضية" else "Save as default quality",
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = if (isArabic) "يمكنك تغيير الجودة لاحقاً لكل تنزيل" else "You can still change quality per download",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = saveAsDefault,
                        onCheckedChange = { saveAsDefault = it },
                        modifier = Modifier.testTag("save_as_default_quality_switch")
                    )
                }
            }
        }

        if (showLargeWarning && chosenVariant != null) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = Color(0xFFFEF3C7),
                border = BorderStroke(1.dp, Color(0xFFD97706).copy(alpha = 0.55f)),
                modifier = Modifier.fillMaxWidth().testTag("quality_large_file_warning")
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Filled.Warning, contentDescription = null, tint = Color(0xFFB45309), modifier = Modifier.size(18.dp))
                    Text(
                        text = if (isArabic) {
                            "تنبيه حجم كبير: الحجم المتوقع ~${AudioUrlResolver.formatBytes(chosenVariant.estimatedSizeBytes)} يتجاوز حد التنبيه (${settings.warnLargeFileMb} MB)."
                        } else {
                            "Large file warning: Estimated ~${AudioUrlResolver.formatBytes(chosenVariant.estimatedSizeBytes)} exceeds your ${settings.warnLargeFileMb} MB alert threshold."
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = Color(0xFF78350F)
                    )
                }
            }
        }

        if (networkOutcome != NetworkCheckOutcome.ALLOWED) {
            val netMsg = when (networkOutcome) {
                NetworkCheckOutcome.OFFLINE -> if (isArabic) "لا يوجد اتصال بالإنترنت حالياً." else "You are currently offline."
                NetworkCheckOutcome.WIFI_REQUIRED -> if (isArabic) "إعداد «واي فاي فقط» مفعّل — اتصل بالواي فاي أو عدّل الإعدادات." else "Wi-Fi only is enabled — connect to Wi-Fi or update settings."
                NetworkCheckOutcome.MOBILE_DATA_DISABLED -> if (isArabic) "التنزيل عبر بيانات الهاتف موقوف في إعدادات التنزيل." else "Mobile data downloads are disabled in settings."
                NetworkCheckOutcome.ALLOWED -> ""
            }
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.65f),
                modifier = Modifier.fillMaxWidth().testTag("quality_network_warning")
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Filled.Wifi, contentDescription = null, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(18.dp))
                    Text(netMsg, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onErrorContainer)
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            OutlinedButton(
                onClick = onDismiss,
                modifier = Modifier.weight(0.8f).testTag("quality_picker_cancel_btn")
            ) {
                Text(if (isArabic) "إلغاء" else "Cancel")
            }
            Button(
                onClick = {
                    chosenVariant?.let { v ->
                        if (saveAsDefault) onSaveDefaultQuality?.invoke(v.quality)
                        onConfirm(v)
                    }
                },
                enabled = chosenVariant != null && networkOutcome == NetworkCheckOutcome.ALLOWED,
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                ),
                modifier = Modifier.weight(1.2f).testTag("quality_picker_confirm_btn")
            ) {
                Icon(Icons.Filled.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(
                    text = if (isArabic) {
                        "تنزيل (${chosenVariant?.quality?.shortLabelAr.orEmpty()})"
                    } else {
                        "Download (${chosenVariant?.quality?.shortLabelEn.orEmpty()})"
                    },
                    fontWeight = FontWeight.Bold,
                    maxLines = 1
                )
            }
        }
    }
}

/**
 * Download Settings sheet: default quality, Wi-Fi-only toggle, mobile data toggle,
 * app-private storage location selector, large-file warning threshold, device free space,
 * and temporary `.part` file cleanup.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DownloadSettingsSheet(
    settings: DownloadSettingsState,
    internalFreeBytes: Long,
    externalFreeBytes: Long,
    externalAvailable: Boolean,
    isArabic: Boolean,
    policy: AudioQualityPolicy = AudioQualityPolicy(),
    onDismiss: () -> Unit,
    onSave: (DownloadSettingsState) -> Unit,
    onClearTempFiles: () -> Long
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var draft by remember(settings) { mutableStateOf(settings.normalized()) }
    var cleanupResult by remember { mutableStateOf<String?>(null) }

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp)
                .padding(bottom = 28.dp)
                .testTag("download_settings_sheet"),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = if (isArabic) "إعدادات التنزيل والتخزين" else "Download & Storage Settings",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )

            // Default Quality
            Text(
                text = if (isArabic) "الجودة الافتراضية للتنزيل" else "Default Download Quality",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                AudioQuality.entries.forEach { q ->
                    val allowed = policy.isEnabled(q)
                    FilterChip(
                        selected = draft.defaultQuality == q,
                        enabled = allowed,
                        onClick = { if (allowed) draft = draft.copy(defaultQualityKey = q.key) },
                        label = {
                            Text(
                                text = if (isArabic) q.shortLabelAr else q.shortLabelEn,
                                maxLines = 1
                            )
                        },
                        modifier = Modifier.weight(1f).testTag("dl_pref_quality_${q.key}")
                    )
                }
            }
            if (policy.enabledQualities().size < AudioQuality.entries.size) {
                Text(
                    text = if (isArabic) "بعض الجودات موقوفة حالياً من إدارة التطبيق." else "Some tiers are currently disabled by Admin.",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            HorizontalDivider()

            // Network Switches
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(Modifier.weight(1f)) {
                    Text(if (isArabic) "التنزيل عبر الواي فاي فقط" else "Wi-Fi Only", fontWeight = FontWeight.SemiBold)
                    Text(
                        if (isArabic) "يمنع استهلاك باقة البيانات تلقائياً" else "Prevents mobile data usage automatically",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Switch(
                    checked = draft.wifiOnly,
                    onCheckedChange = { checked ->
                        draft = draft.copy(wifiOnly = checked, allowMobileData = if (checked) false else draft.allowMobileData).normalized()
                    },
                    modifier = Modifier.testTag("dl_pref_wifi_only_switch")
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(Modifier.weight(1f)) {
                    Text(if (isArabic) "السماح بالتنزيل عبر بيانات الهاتف" else "Allow Mobile Data", fontWeight = FontWeight.SemiBold)
                    Text(
                        if (isArabic) "يعمل فقط عند إيقاف خيار الواي فاي فقط" else "Active when Wi-Fi only is disabled",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Switch(
                    checked = !draft.wifiOnly && draft.allowMobileData,
                    enabled = !draft.wifiOnly,
                    onCheckedChange = { draft = draft.copy(allowMobileData = it).normalized() },
                    modifier = Modifier.testTag("dl_pref_mobile_data_switch")
                )
            }

            HorizontalDivider()

            // Storage Location (Zero Broad Permissions — App-Private Only)
            Text(
                text = if (isArabic) "مكان الحفظ (خاص وآمن للتطبيق)" else "Storage Location (App-Private)",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold
            )
            StorageLocationOptionRow(
                icon = Icons.Filled.Storage,
                title = if (isArabic) DownloadStorageLocation.INTERNAL.labelAr else DownloadStorageLocation.INTERNAL.labelEn,
                freeText = if (isArabic) "متاح: ${AudioUrlResolver.formatBytes(internalFreeBytes)}" else "Free: ${AudioUrlResolver.formatBytes(internalFreeBytes)}",
                selected = draft.location == DownloadStorageLocation.INTERNAL,
                enabled = true,
                testTag = "dl_pref_storage_internal",
                onClick = { draft = draft.copy(storageLocation = DownloadStorageLocation.INTERNAL.key) }
            )
            StorageLocationOptionRow(
                icon = Icons.Filled.SdStorage,
                title = if (isArabic) DownloadStorageLocation.EXTERNAL.labelAr else DownloadStorageLocation.EXTERNAL.labelEn,
                freeText = if (externalAvailable) {
                    if (isArabic) "متاح: ${AudioUrlResolver.formatBytes(externalFreeBytes)}" else "Free: ${AudioUrlResolver.formatBytes(externalFreeBytes)}"
                } else {
                    if (isArabic) "غير متاح على هذا الجهاز" else "Unavailable on this device"
                },
                selected = draft.location == DownloadStorageLocation.EXTERNAL,
                enabled = externalAvailable,
                testTag = "dl_pref_storage_external",
                onClick = { draft = draft.copy(storageLocation = DownloadStorageLocation.EXTERNAL.key) }
            )

            HorizontalDivider()

            // Large File Warning Threshold
            Text(
                text = if (isArabic) "التنبيه عند تجاوز حجم الملف" else "Large File Warning Threshold",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold
            )
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                DownloadSettingsState.WARN_THRESHOLDS_MB.forEach { mb ->
                    FilterChip(
                        selected = draft.warnLargeFileMb == mb,
                        onClick = { draft = draft.copy(warnLargeFileMb = mb) },
                        label = { Text("$mb MB", maxLines = 1) },
                        modifier = Modifier.weight(1f).testTag("dl_pref_warn_${mb}")
                    )
                }
            }

            // Clear Temporary Files
            OutlinedButton(
                onClick = {
                    val freed = onClearTempFiles()
                    cleanupResult = if (freed > 0L) {
                        if (isArabic) "تم تنظيف ${AudioUrlResolver.formatBytes(freed)} من الملفات المؤقتة"
                        else "Cleared ${AudioUrlResolver.formatBytes(freed)} of temp files"
                    } else {
                        if (isArabic) "لا توجد ملفات مؤقتة غير مكتملة حالياً"
                        else "No temporary partial files found"
                    }
                },
                modifier = Modifier.fillMaxWidth().testTag("dl_clear_temp_btn")
            ) {
                Icon(Icons.Filled.CleaningServices, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(if (isArabic) "مسح الملفات المؤقتة (.part)" else "Clear Temporary Files (.part)")
            }
            cleanupResult?.let { msg ->
                Text(
                    text = msg,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary
                )
            }

            Spacer(Modifier.height(4.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedButton(onClick = onDismiss, modifier = Modifier.weight(0.8f)) {
                    Text(if (isArabic) "إلغاء" else "Cancel")
                }
                Button(
                    onClick = {
                        onSave(draft.normalized())
                        onDismiss()
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    ),
                    modifier = Modifier.weight(1.2f).testTag("dl_pref_save_btn")
                ) {
                    Text(if (isArabic) "حفظ الإعدادات" else "Save Settings", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun StorageLocationOptionRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    freeText: String,
    selected: Boolean,
    enabled: Boolean,
    testTag: String,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = if (selected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f) else MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(
            width = if (selected) 1.5.dp else 1.dp,
            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline.copy(alpha = 0.3f)
        ),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(enabled = enabled) { onClick() }
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(icon, contentDescription = null, tint = if (enabled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline)
            Column(Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold)
                Text(freeText, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            if (selected) {
                Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            }
        }
    }
}
