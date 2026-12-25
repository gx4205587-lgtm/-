package com.example.ui.admin

import androidx.compose.foundation.border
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Android
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.PhoneIphone
import androidx.compose.material.icons.filled.Preview
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.model.AppReleaseDoc
import com.example.model.AppReleaseValidator
import com.example.model.AppShareFormatter
import com.example.ui.MainViewModel
import com.example.ui.appStrings

@Composable
fun AdminUpdatesManagerSection(viewModel: MainViewModel) {
    val strings = appStrings()
    val isAr = strings.isArabic
    val releaseState by viewModel.appUpdates.uiState.collectAsStateWithLifecycle()
    val currentRemote = releaseState.latestRelease

    var hydrated by remember { mutableStateOf(false) }
    var androidVersionName by remember { mutableStateOf("") }
    var androidVersionCodeText by remember { mutableStateOf("") }
    var minSupportedCodeText by remember { mutableStateOf("") }
    var iosLatestVersion by remember { mutableStateOf("") }
    var iosMinVersion by remember { mutableStateOf("") }
    var releaseDate by remember { mutableStateOf("") }
    var featuresAr by remember { mutableStateOf("") }
    var featuresEn by remember { mutableStateOf("") }
    var changelogArText by remember { mutableStateOf("") }
    var changelogEnText by remember { mutableStateOf("") }
    var androidApkUrl by remember { mutableStateOf("") }
    var androidApkSha256 by remember { mutableStateOf("") }
    var googlePlayUrl by remember { mutableStateOf("") }
    var iosDirectUrl by remember { mutableStateOf("") }
    var appStoreUrl by remember { mutableStateOf("") }
    var mandatory by remember { mutableStateOf(false) }
    var published by remember { mutableStateOf(false) }

    var validationError by remember { mutableStateOf<String?>(null) }
    var isSaving by remember { mutableStateOf(false) }
    var showPreviewDialog by remember { mutableStateOf(false) }

    LaunchedEffect(currentRemote) {
        if (!hydrated && currentRemote != null) {
            androidVersionName = currentRemote.androidVersionName
            androidVersionCodeText = currentRemote.androidVersionCode.takeIf { it > 0L }?.toString().orEmpty()
            minSupportedCodeText = currentRemote.minSupportedVersionCode.takeIf { it > 0L }?.toString().orEmpty()
            iosLatestVersion = currentRemote.iosLatestVersion
            iosMinVersion = currentRemote.iosMinSupportedVersion
            releaseDate = currentRemote.releaseDate
            featuresAr = currentRemote.featuresAr
            featuresEn = currentRemote.featuresEn
            changelogArText = currentRemote.changelogAr.joinToString("\n")
            changelogEnText = currentRemote.changelogEn.joinToString("\n")
            androidApkUrl = currentRemote.androidApkUrl
            androidApkSha256 = currentRemote.androidApkSha256
            googlePlayUrl = currentRemote.googlePlayUrl
            iosDirectUrl = currentRemote.iosDirectUrl
            appStoreUrl = currentRemote.appStoreUrl
            mandatory = currentRemote.mandatory
            published = currentRemote.published
            hydrated = true
        }
    }

    fun buildCandidate(overridePublished: Boolean = published): AppReleaseDoc {
        return AppReleaseDoc(
            id = "current",
            androidVersionName = androidVersionName.trim(),
            androidVersionCode = androidVersionCodeText.trim().toLongOrNull() ?: 0L,
            minSupportedVersionCode = minSupportedCodeText.trim().toLongOrNull() ?: 0L,
            iosLatestVersion = iosLatestVersion.trim(),
            iosMinSupportedVersion = iosMinVersion.trim(),
            releaseDate = releaseDate.trim(),
            featuresAr = featuresAr.trim(),
            featuresEn = featuresEn.trim(),
            changelogAr = changelogArText.lines().map { it.trim() }.filter { it.isNotEmpty() },
            changelogEn = changelogEnText.lines().map { it.trim() }.filter { it.isNotEmpty() },
            androidApkUrl = androidApkUrl.trim(),
            androidApkSha256 = androidApkSha256.trim().lowercase(),
            googlePlayUrl = googlePlayUrl.trim(),
            iosDirectUrl = iosDirectUrl.trim(),
            appStoreUrl = appStoreUrl.trim(),
            mandatory = mandatory,
            published = overridePublished
        )
    }

    fun submitRelease(overridePublished: Boolean) {
        val candidate = buildCandidate(overridePublished)
        val err = AppReleaseValidator.validate(candidate, isArabic = isAr)
        if (err != null) {
            validationError = err
            return
        }
        validationError = null
        isSaving = true
        viewModel.appUpdates.saveReleaseAdmin(candidate) { res ->
            isSaving = false
            if (res.isSuccess) {
                published = overridePublished
            } else {
                validationError = res.exceptionOrNull()?.localizedMessage
            }
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp, 14.dp, 16.dp, 40.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Overview Header
        item {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)),
                modifier = Modifier.fillMaxWidth().testTag("admin_updates_header")
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Filled.SystemUpdate, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Text(
                            text = if (isAr) "إدارة تحديثات التطبيق وروابط التحميل" else "App Updates & Download Links",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Text(
                        text = if (isAr) {
                            "الإصدار المثبت على هذا الجهاز: ${releaseState.installedVersionName} (${releaseState.installedVersionCode})\n" +
                                "الحالة الحالية في السحابة: ${if (currentRemote?.published == true) "منشور (${currentRemote.androidVersionName})" else "غير منشور / مسودة"}"
                        } else {
                            "Installed on this device: v${releaseState.installedVersionName} (${releaseState.installedVersionCode})\n" +
                                "Cloud status: ${if (currentRemote?.published == true) "Published (${currentRemote.androidVersionName})" else "Unpublished / Draft"}"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }
            }
        }

        // Release Metadata Card
        item {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = if (isAr) "بيانات الإصدار الجديد" else "Release Metadata",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedTextField(
                            value = androidVersionName,
                            onValueChange = { androidVersionName = it },
                            label = { Text(if (isAr) "رقم إصدار أندرويد" else "Android Version") },
                            placeholder = { Text("1.2.0") },
                            singleLine = true,
                            modifier = Modifier.weight(1f).testTag("admin_upd_ver_name")
                        )
                        OutlinedTextField(
                            value = androidVersionCodeText,
                            onValueChange = { androidVersionCodeText = it.filter(Char::isDigit).take(6) },
                            label = { Text("VersionCode") },
                            placeholder = { Text("2") },
                            singleLine = true,
                            modifier = Modifier.weight(0.9f).testTag("admin_upd_ver_code")
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedTextField(
                            value = minSupportedCodeText,
                            onValueChange = { minSupportedCodeText = it.filter(Char::isDigit).take(6) },
                            label = { Text(if (isAr) "أدنى كود مدعوم" else "Min Supported Code") },
                            placeholder = { Text("1") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = releaseDate,
                            onValueChange = { releaseDate = it },
                            label = { Text(if (isAr) "تاريخ الإصدار" else "Release Date") },
                            placeholder = { Text("YYYY-MM-DD") },
                            singleLine = true,
                            modifier = Modifier.weight(1f).testTag("admin_upd_release_date")
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedTextField(
                            value = iosLatestVersion,
                            onValueChange = { iosLatestVersion = it },
                            label = { Text(if (isAr) "أحدث إصدار iOS" else "iOS Latest Version") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = iosMinVersion,
                            onValueChange = { iosMinVersion = it },
                            label = { Text(if (isAr) "أدنى إصدار iOS" else "iOS Min Version") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }

        // Release Links & Security Card
        item {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Filled.Android, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                        Text(
                            text = if (isAr) "روابط أندرويد (HTTPS فقط)" else "Android Links (HTTPS only)",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    OutlinedTextField(
                        value = googlePlayUrl,
                        onValueChange = { googlePlayUrl = it },
                        label = { Text(if (isAr) "رابط متجر Google Play" else "Google Play URL") },
                        placeholder = { Text("https://play.google.com/store/apps/details?id=...") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("admin_upd_play_url")
                    )
                    OutlinedTextField(
                        value = androidApkUrl,
                        onValueChange = { androidApkUrl = it },
                        label = { Text(if (isAr) "رابط تحميل APK مباشر" else "Direct APK HTTPS URL") },
                        placeholder = { Text("https://.../noor-al-hijrain.apk") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("admin_upd_apk_url")
                    )
                    OutlinedTextField(
                        value = androidApkSha256,
                        onValueChange = { androidApkSha256 = it.trim() },
                        label = { Text(if (isAr) "بصمة SHA-256 لملف APK (64 حرفاً)" else "APK SHA-256 Checksum (64 hex chars)") },
                        leadingIcon = { Icon(Icons.Filled.Security, contentDescription = null) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("admin_upd_sha256")
                    )

                    HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))

                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Filled.PhoneIphone, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                        Text(
                            text = if (isAr) "روابط iOS (HTTPS فقط)" else "iOS Links (HTTPS only)",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    OutlinedTextField(
                        value = appStoreUrl,
                        onValueChange = { appStoreUrl = it },
                        label = { Text(if (isAr) "رابط متجر App Store" else "App Store URL") },
                        placeholder = { Text("https://apps.apple.com/app/...") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("admin_upd_appstore_url")
                    )
                    OutlinedTextField(
                        value = iosDirectUrl,
                        onValueChange = { iosDirectUrl = it },
                        label = { Text(if (isAr) "رابط مباشر لـ iOS (يُفتح في Safari)" else "iOS Direct HTTPS Link") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("admin_upd_ios_direct_url")
                    )
                }
            }
        }

        // Descriptions & Changelogs Card
        item {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = if (isAr) "وصف المميزات وسجل التغييرات" else "Features & Changelog",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    OutlinedTextField(
                        value = featuresAr,
                        onValueChange = { featuresAr = it },
                        label = { Text(if (isAr) "وصف المميزات والتحسينات (عربي)" else "Features Description (Arabic)") },
                        minLines = 2,
                        modifier = Modifier.fillMaxWidth().testTag("admin_upd_features_ar")
                    )
                    OutlinedTextField(
                        value = featuresEn,
                        onValueChange = { featuresEn = it },
                        label = { Text(if (isAr) "وصف المميزات (إنجليزي - اختياري)" else "Features Description (English)") },
                        minLines = 2,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = changelogArText,
                        onValueChange = { changelogArText = it },
                        label = { Text(if (isAr) "قائمة الإصلاحات (سطر لكل نقطة - عربي)" else "Changelog Items (one per line, AR)") },
                        minLines = 3,
                        modifier = Modifier.fillMaxWidth().testTag("admin_upd_changelog_ar")
                    )
                    OutlinedTextField(
                        value = changelogEnText,
                        onValueChange = { changelogEnText = it },
                        label = { Text(if (isAr) "قائمة الإصلاحات (سطر لكل نقطة - إنجليزي)" else "Changelog Items (one per line, EN)") },
                        minLines = 2,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }

        // Policy Toggles & Actions Card
        item {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(
                        1.dp,
                        if (mandatory) MaterialTheme.colorScheme.error.copy(alpha = 0.5f)
                        else MaterialTheme.colorScheme.outlineVariant,
                        RoundedCornerShape(18.dp)
                    )
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (isAr) "تحديث إجباري (إلزام المستخدم)" else "Mandatory Update",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = if (isAr) "يمنع تجاوز رسالة التحديث حتى يحدّث المستخدم"
                                else "Blocks dismissal until user updates",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = mandatory,
                            onCheckedChange = { mandatory = it },
                            modifier = Modifier.testTag("admin_upd_mandatory_switch")
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (isAr) "نشر الإصدار للمستخدمين" else "Published to Users",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = if (isAr) "إيقافه يحول الإصدار إلى مسودة مخفية مؤقتاً"
                                else "Turning off hides the update prompt as a draft",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = published,
                            onCheckedChange = { published = it },
                            modifier = Modifier.testTag("admin_upd_published_switch")
                        )
                    }

                    validationError?.let { err ->
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.errorContainer,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(Icons.Filled.Warning, contentDescription = null, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(18.dp))
                                Text(err, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onErrorContainer)
                            }
                        }
                    }

                    OutlinedButton(
                        onClick = { showPreviewDialog = true },
                        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("admin_upd_preview_btn"),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Filled.Preview, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(if (isAr) "معاينة رسالة التحديث والمشاركة" else "Preview Update & Share Message")
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedButton(
                            onClick = { submitRelease(overridePublished = false) },
                            enabled = !isSaving,
                            modifier = Modifier.weight(1f).height(48.dp).testTag("admin_upd_save_draft_btn"),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(Icons.Filled.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(if (isAr) "حفظ كمسودة" else "Save Draft", maxLines = 1)
                        }
                        Button(
                            onClick = { submitRelease(overridePublished = true) },
                            enabled = !isSaving,
                            modifier = Modifier.weight(1f).height(48.dp).testTag("admin_upd_publish_btn"),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            if (isSaving) {
                                CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.onPrimary)
                            } else {
                                Icon(Icons.Filled.CloudUpload, contentDescription = null, modifier = Modifier.size(18.dp))
                            }
                            Spacer(Modifier.width(6.dp))
                            Text(if (isAr) "نشر التحديث" else "Publish", fontWeight = FontWeight.Bold, maxLines = 1)
                        }
                    }
                }
            }
        }
    }

    if (showPreviewDialog) {
        val candidate = buildCandidate(overridePublished = true)
        val previewShare = AppShareFormatter.buildShareMessage(candidate, isArabic = isAr, includePlatformLinks = true)
        AlertDialog(
            onDismissRequest = { showPreviewDialog = false },
            icon = {
                Icon(
                    imageVector = if (candidate.mandatory) Icons.Filled.Warning else Icons.Filled.CheckCircle,
                    contentDescription = null,
                    tint = if (candidate.mandatory) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
                )
            },
            title = {
                Text(
                    text = if (isAr) {
                        "معاينة التحديث ${candidate.androidVersionName.ifBlank { "(غير محدد)" }}"
                    } else {
                        "Preview Release ${candidate.androidVersionName.ifBlank { "(unset)" }}"
                    },
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = if (candidate.mandatory) {
                            if (isAr) "النوع: تحديث إجباري" else "Policy: Mandatory"
                        } else {
                            if (isAr) "النوع: تحديث اختياري (قابل للتأجيل)" else "Policy: Optional (snoozable)"
                        },
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold
                    )
                    if (candidate.featuresAr.isNotBlank() || candidate.featuresEn.isNotBlank()) {
                        Text(
                            text = if (isAr) candidate.featuresAr.ifBlank { candidate.featuresEn } else candidate.featuresEn.ifBlank { candidate.featuresAr },
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                    HorizontalDivider()
                    Text(
                        text = if (isAr) "معاينة رسالة المشاركة:" else "Share message preview:",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(previewShare, style = MaterialTheme.typography.bodySmall)
                }
            },
            confirmButton = {
                TextButton(onClick = { showPreviewDialog = false }) {
                    Text(if (isAr) "إغلاق" else "Close")
                }
            }
        )
    }
}
