package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Android
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.PhoneIphone
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Sms
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.ApkUpdateHelper
import com.example.data.AppShareActions
import com.example.data.LocalUse24Hour
import com.example.data.TimeDateFormatter
import com.example.model.ApkDownloadState
import com.example.model.AppLinkResolver
import com.example.model.AppReleaseDoc
import com.example.model.AppShareFormatter
import com.example.model.ShareChannel
import com.example.model.UpdateCheckUiState
import com.example.ui.theme.AmiriFontFamily
import com.example.ui.theme.LocalSeasonalThemeSpec

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun UpdatesAndShareScreen(
    viewModel: MainViewModel,
    onBack: () -> Unit,
    snackbarHostState: SnackbarHostState = remember { SnackbarHostState() }
) {
    val strings = appStrings()
    val isAr = strings.isArabic
    val use24Hour = LocalUse24Hour.current
    val context = LocalContext.current
    val state by viewModel.appUpdates.uiState.collectAsStateWithLifecycle()
    val seasonSpec = LocalSeasonalThemeSpec.current
    val release = state.latestRelease
    val shareMessage = remember(release, isAr) {
        AppShareFormatter.buildShareMessage(release, isArabic = isAr, includePlatformLinks = true)
    }
    val primaryLink = remember(release) {
        AppLinkResolver.resolvePrimaryShareUrl(release, isAndroidDevice = true)
    }

    BackHandler(onBack = onBack)

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = if (isAr) "التحديثات ومشاركة التطبيق" else "Updates & Share App",
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("updates_back_btn")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = if (isAr) "رجوع" else "Back"
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface
                ),
                modifier = Modifier.statusBarsPadding()
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // 1. Branded Header Card
            item {
                Card(
                    shape = RoundedCornerShape(24.dp),
                    colors = CardDefaults.cardColors(containerColor = seasonSpec.heroEndColor),
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 600.dp)
                        .border(1.5.dp, seasonSpec.accentColor.copy(alpha = 0.6f), RoundedCornerShape(24.dp))
                        .testTag("updates_brand_header")
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(Brush.verticalGradient(listOf(seasonSpec.heroStartColor, seasonSpec.heroEndColor)))
                            .padding(20.dp)
                    ) {
                        SeasonMotifOverlay(
                            motifStyle = seasonSpec.motifStyle,
                            accentColor = seasonSpec.accentColor,
                            animationStyle = seasonSpec.animationStyle,
                            modifier = Modifier.matchParentSize()
                        )
                        val updateLogoConfig by com.example.model.BrandLogoStore.config.collectAsState()
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            NoorAnimatedLogo(
                                config = updateLogoConfig,
                                emblemSize = 90.dp,
                                showTitle = true,
                                showEnglishSubtitle = false,
                                titleFontFamily = AmiriFontFamily,
                                titleFontSize = 28.sp,
                                titleColor = seasonSpec.accentColor,
                                isArabic = isAr
                            )
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = seasonSpec.accentColor.copy(alpha = 0.18f),
                                modifier = Modifier.border(1.dp, seasonSpec.accentColor.copy(alpha = 0.5f), RoundedCornerShape(50))
                            ) {
                                Text(
                                    text = if (isAr) {
                                        "الإصدار المثبت: ${state.installedVersionName} (${state.installedVersionCode})"
                                    } else {
                                        "Installed: v${state.installedVersionName} (${state.installedVersionCode})"
                                    },
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = seasonSpec.accentColor,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                                )
                            }
                            Text(
                                text = if (isAr) {
                                    "تصميم وبرمجة: ${AppIdentityConstants.DEVELOPER_NAME_AR} • ${AppIdentityConstants.CONTACT_PHONE_DISPLAY}"
                                } else {
                                    "Design & Dev: ${AppIdentityConstants.DEVELOPER_NAME_EN} • ${AppIdentityConstants.CONTACT_PHONE_DISPLAY}"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = Color(0xFFD9EDE5),
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            }

            // 2. Update App Section Card («تحديث التطبيق»)
            item {
                Card(
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 600.dp)
                        .border(
                            width = 1.dp,
                            color = if (state.isMandatory) MaterialTheme.colorScheme.error.copy(alpha = 0.6f)
                            else MaterialTheme.colorScheme.outline.copy(alpha = 0.45f),
                            shape = RoundedCornerShape(22.dp)
                        )
                        .testTag("updates_section_card")
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.SystemUpdate,
                                    contentDescription = null,
                                    tint = if (state.isMandatory) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    text = if (isAr) "تحديث التطبيق" else "App Update",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            UpdateStatusChip(state = state, isAr = isAr)
                        }

                        // Installed vs Latest version metrics
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            VersionMetricTile(
                                label = if (isAr) "الإصدار الحالي" else "Installed",
                                value = "v${state.installedVersionName}",
                                sub = "Code ${state.installedVersionCode}",
                                modifier = Modifier.weight(1f)
                            )
                            val latestLabel = when {
                                release != null && release.published && release.androidVersionName.isNotBlank() ->
                                    "v${release.androidVersionName}"
                                release != null && release.published && release.androidVersionCode > 0L ->
                                    "#${release.androidVersionCode}"
                                else -> if (isAr) "غير منشور" else "Not set"
                            }
                            val latestSub = when {
                                release != null && release.published && release.releaseDate.isNotBlank() -> release.releaseDate
                                release != null && release.published -> "Code ${release.androidVersionCode}"
                                else -> if (isAr) "يُدار من لوحة التحكم" else "Admin managed"
                            }
                            VersionMetricTile(
                                label = if (isAr) "أحدث إصدار" else "Latest",
                                value = latestLabel,
                                sub = latestSub,
                                highlight = state.updateAvailable,
                                modifier = Modifier.weight(1f)
                            )
                        }

                        if (state.lastCheckedAtMs > 0L) {
                            val checkedStr = remember(state.lastCheckedAtMs, use24Hour, isAr) {
                                TimeDateFormatter.formatEpochDateTime(
                                    epochMs = state.lastCheckedAtMs,
                                    use24Hour = use24Hour,
                                    isArabic = isAr
                                )
                            }
                            Text(
                                text = if (isAr) "آخر فحص: $checkedStr" else "Last checked: $checkedStr",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        state.checkError?.let { err ->
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.7f),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(Icons.Filled.ErrorOutline, contentDescription = null, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(18.dp))
                                    Text(err, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onErrorContainer)
                                }
                            }
                        }

                        // Explicit up-to-date message when no newer release
                        if (!state.updateAvailable) {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("updates_up_to_date_banner")
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                    Column {
                                        Text(
                                            text = if (isAr) "أنت تستخدم أحدث إصدار من التطبيق" else "You are using the latest version",
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.SemiBold,
                                            color = MaterialTheme.colorScheme.onPrimaryContainer
                                        )
                                        if (release == null || !release.published) {
                                            Text(
                                                text = if (isAr) "لا يوجد إصدار أحدث منشور حالياً عبر لوحة التحكم."
                                                else "No newer release is currently published via the Admin Panel.",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
                                            )
                                        }
                                    }
                                }
                            }
                        } else if (release != null) {
                            // Mandatory vs optional notice
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = if (state.isMandatory) MaterialTheme.colorScheme.errorContainer
                                else MaterialTheme.colorScheme.secondaryContainer,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.Top,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Icon(
                                        imageVector = if (state.isMandatory) Icons.Filled.Warning else Icons.Filled.SystemUpdate,
                                        contentDescription = null,
                                        tint = if (state.isMandatory) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSecondaryContainer
                                    )
                                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                        Text(
                                            text = if (state.isMandatory) {
                                                if (isAr) "تحديث إجباري مطلوب" else "Mandatory Update Required"
                                            } else {
                                                if (isAr) "تحديث اختياري جديد متاح" else "Optional Update Available"
                                            },
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = if (state.isMandatory) MaterialTheme.colorScheme.onErrorContainer else MaterialTheme.colorScheme.onSecondaryContainer
                                        )
                                        Text(
                                            text = if (state.isMandatory) {
                                                if (isAr) "يتطلب استمرار استخدام التطبيق التحديث إلى هذا الإصدار لأسباب أمنية أو توافقية."
                                                else "Updating is required to continue using the app for compatibility and security."
                                            } else {
                                                if (isAr) "يمكنك التحديث الآن أو التأجيل دون فقدان أي من بياناتك أو علاماتك."
                                                else "You can update now or defer without losing any of your saved data."
                                            },
                                            style = MaterialTheme.typography.bodySmall,
                                            color = if (state.isMandatory) MaterialTheme.colorScheme.onErrorContainer else MaterialTheme.colorScheme.onSecondaryContainer
                                        )
                                    }
                                }
                            }

                            val featuresText = if (isAr) release.featuresAr.ifBlank { release.featuresEn }
                            else release.featuresEn.ifBlank { release.featuresAr }
                            if (featuresText.isNotBlank()) {
                                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text(
                                        text = if (isAr) "المميزات والتحسينات الجديدة" else "New Features & Improvements",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    Text(
                                        text = featuresText,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }

                            val changelogItems = if (isAr) release.changelogAr.ifEmpty { release.changelogEn }
                            else release.changelogEn.ifEmpty { release.changelogAr }
                            if (changelogItems.isNotEmpty()) {
                                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text(
                                        text = if (isAr) "قائمة الإصلاحات والتغييرات" else "Changelog & Fixes",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    changelogItems.forEach { item ->
                                        Row(
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            verticalAlignment = Alignment.Top
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.CheckCircle,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.secondary,
                                                modifier = Modifier.padding(top = 2.dp).size(16.dp)
                                            )
                                            Text(
                                                text = item,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        // Download progress & SHA-256 verification status
                        ApkDownloadProgressCard(
                            downloadState = state.downloadState,
                            hasExpectedSha256 = release?.androidApkSha256?.isNotBlank() == true,
                            isAr = isAr,
                            onCancel = { viewModel.appUpdates.cancelApkDownload() },
                            onInstallClick = { viewModel.appUpdates.requestInstallConfirmation() }
                        )

                        // Action Buttons
                        Button(
                            onClick = { viewModel.appUpdates.checkForUpdates(manual = true) },
                            enabled = !state.isChecking,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("check_update_btn"),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            if (state.isChecking) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(18.dp),
                                    strokeWidth = 2.dp,
                                    color = MaterialTheme.colorScheme.onPrimary
                                )
                            } else {
                                Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                            }
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = if (isAr) "التحقق من وجود تحديث" else "Check for Update",
                                fontWeight = FontWeight.Bold
                            )
                        }

                        if (state.updateAvailable && release != null) {
                            val canApk = AppLinkResolver.canDownloadAndVerifyApk(release, isAndroidDevice = true)
                            if (release.googlePlayUrl.isNotBlank()) {
                                Button(
                                    onClick = { viewModel.appUpdates.openReleaseStoreOrDirectLink(preferStore = true) },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp)
                                        .testTag("update_google_play_btn"),
                                    shape = RoundedCornerShape(14.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary)
                                ) {
                                    Icon(Icons.Filled.OpenInNew, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        text = if (isAr) "التحديث عبر Google Play" else "Update via Google Play",
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                            if (canApk && state.downloadState !is ApkDownloadState.Downloading && state.downloadState !is ApkDownloadState.VerifyingHash) {
                                OutlinedButton(
                                    onClick = { viewModel.appUpdates.startApkDownload() },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp)
                                        .testTag("download_update_apk_btn"),
                                    shape = RoundedCornerShape(14.dp)
                                ) {
                                    Icon(Icons.Filled.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        text = if (isAr) "تحميل التحديث (APK آمن)" else "Download Update (Verified APK)",
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }
                            if (!state.isMandatory && !state.isSnoozedOptional) {
                                TextButton(
                                    onClick = { viewModel.appUpdates.snoozeOptionalUpdate() },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp)
                                        .testTag("snooze_update_btn")
                                ) {
                                    Text(if (isAr) "تأجيل التحديث الآن" else "Remind me later")
                                }
                            }
                        }

                        if (release?.androidApkSha256?.isNotBlank() == true) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(Icons.Filled.VerifiedUser, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
                                Text(
                                    text = if (isAr) "محمي بالتحقق الأمني SHA-256 قبل التثبيت" else "Protected with SHA-256 verification before install",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }

            // 3. Share App Section Card («شارك التطبيق»)
            item {
                Card(
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 600.dp)
                        .border(1.2.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.5f), RoundedCornerShape(22.dp))
                        .testTag("share_app_section_card")
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Filled.Share, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                            Text(
                                text = if (isAr) "شارك التطبيق" else "Share App",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = shareMessage,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                                lineHeight = 22.sp,
                                modifier = Modifier
                                    .padding(14.dp)
                                    .testTag("share_message_preview")
                            )
                        }

                        if (!AppLinkResolver.hasAnyConfiguredLink(release)) {
                            Text(
                                text = if (isAr) "ملاحظة: لم يتم تعيين رابط تحميل رسمي بعد من لوحة التحكم. سيتم مشاركة رسالة الدعوة فقط حتى يتم إضافة الروابط الرسمية."
                                else "Note: No official download links are configured yet in the Admin Panel. Only the invitation message will be shared until links are added.",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        Button(
                            onClick = {
                                AppShareActions.executeShare(
                                    context = context,
                                    channel = ShareChannel.NATIVE_SHEET,
                                    message = shareMessage,
                                    linkOnly = primaryLink,
                                    isArabic = isAr,
                                    onFeedback = { viewModel.showToast(it) }
                                )
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("share_app_native_btn"),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Icon(Icons.Filled.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = if (isAr) "مشاركة التطبيق" else "Share App",
                                fontWeight = FontWeight.Bold
                            )
                        }

                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            ShareChannelButton(
                                icon = Icons.AutoMirrored.Filled.Chat,
                                label = if (isAr) "واتساب" else "WhatsApp",
                                testTag = "share_whatsapp_btn",
                                onClick = {
                                    AppShareActions.executeShare(context, ShareChannel.WHATSAPP, shareMessage, primaryLink, isAr) {
                                        viewModel.showToast(it)
                                    }
                                }
                            )
                            ShareChannelButton(
                                icon = Icons.AutoMirrored.Filled.Send,
                                label = if (isAr) "تيليجرام" else "Telegram",
                                testTag = "share_telegram_btn",
                                onClick = {
                                    AppShareActions.executeShare(context, ShareChannel.TELEGRAM, shareMessage, primaryLink, isAr) {
                                        viewModel.showToast(it)
                                    }
                                }
                            )
                            ShareChannelButton(
                                icon = Icons.Filled.Share,
                                label = if (isAr) "فيسبوك" else "Facebook",
                                testTag = "share_facebook_btn",
                                onClick = {
                                    AppShareActions.executeShare(context, ShareChannel.FACEBOOK, shareMessage, primaryLink, isAr) {
                                        viewModel.showToast(it)
                                    }
                                }
                            )
                            ShareChannelButton(
                                icon = Icons.Filled.Sms,
                                label = if (isAr) "رسالة نصية" else "SMS",
                                testTag = "share_sms_btn",
                                onClick = {
                                    AppShareActions.executeShare(context, ShareChannel.SMS, shareMessage, primaryLink, isAr) {
                                        viewModel.showToast(it)
                                    }
                                }
                            )
                            ShareChannelButton(
                                icon = Icons.Filled.Link,
                                label = if (isAr) "نسخ الرابط" else "Copy Link",
                                testTag = "copy_app_link_btn",
                                onClick = {
                                    AppShareActions.executeShare(context, ShareChannel.COPY_LINK, shareMessage, primaryLink, isAr) {
                                        viewModel.showToast(it)
                                    }
                                }
                            )
                            ShareChannelButton(
                                icon = Icons.Filled.ContentCopy,
                                label = if (isAr) "نسخ الرسالة" else "Copy Message",
                                testTag = "copy_share_msg_btn",
                                onClick = {
                                    AppShareActions.executeShare(context, ShareChannel.COPY_MESSAGE, shareMessage, primaryLink, isAr) {
                                        viewModel.showToast(it)
                                    }
                                }
                            )
                        }
                    }
                }
            }

            // 4. Official Store & Platform Links Card
            item {
                PlatformLinksCard(
                    release = release,
                    isAr = isAr,
                    onOpenUrl = { url ->
                        ApkUpdateHelper.openExternalHttpsUrl(context, url)
                            .onFailure {
                                viewModel.showToast(
                                    if (isAr) "تعذر فتح الرابط" else "Unable to open link"
                                )
                            }
                    }
                )
            }

            // 5. Credits Footer
            item {
                DeveloperCreditsFooter(
                    isArabic = isAr,
                    compact = false,
                    onShowToast = { viewModel.showToast(it) },
                    modifier = Modifier.widthIn(max = 600.dp)
                )
                Spacer(Modifier.height(24.dp))
            }
        }
    }
}

@Composable
private fun UpdateStatusChip(state: UpdateCheckUiState, isAr: Boolean) {
    val (bg, fg, label) = when {
        state.isMandatory -> Triple(
            MaterialTheme.colorScheme.errorContainer,
            MaterialTheme.colorScheme.onErrorContainer,
            if (isAr) "تحديث إجباري" else "Mandatory"
        )
        state.updateAvailable -> Triple(
            MaterialTheme.colorScheme.secondaryContainer,
            MaterialTheme.colorScheme.onSecondaryContainer,
            if (isAr) "تحديث متاح" else "Available"
        )
        else -> Triple(
            MaterialTheme.colorScheme.primaryContainer,
            MaterialTheme.colorScheme.onPrimaryContainer,
            if (isAr) "محدّث" else "Up to date"
        )
    }
    Surface(shape = RoundedCornerShape(50), color = bg) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = fg,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
        )
    }
}

@Composable
private fun VersionMetricTile(
    label: String,
    value: String,
    sub: String,
    highlight: Boolean = false,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = if (highlight) MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.6f)
        else MaterialTheme.colorScheme.surfaceContainerLowest,
        modifier = modifier.border(
            1.dp,
            if (highlight) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.outlineVariant,
            RoundedCornerShape(14.dp)
        )
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(value, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
            Text(sub, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
private fun ShareChannelButton(
    icon: ImageVector,
    label: String,
    testTag: String,
    onClick: () -> Unit
) {
    OutlinedButton(
        onClick = onClick,
        shape = RoundedCornerShape(12.dp),
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
        modifier = Modifier
            .height(48.dp)
            .testTag(testTag)
    ) {
        Icon(icon, contentDescription = label, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(6.dp))
        Text(label, style = MaterialTheme.typography.labelMedium, maxLines = 1)
    }
}

@Composable
private fun PlatformLinksCard(
    release: AppReleaseDoc?,
    isAr: Boolean,
    onOpenUrl: (String) -> Unit
) {
    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        modifier = Modifier
            .fillMaxWidth()
            .widthIn(max = 600.dp)
            .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f), RoundedCornerShape(20.dp))
            .testTag("platform_links_card")
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = if (isAr) "روابط التحميل الرسمية للمنصات" else "Official Platform Download Links",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold
            )

            PlatformLinkRow(
                icon = Icons.Filled.Android,
                title = if (isAr) "متجر Google Play (أندرويد)" else "Google Play Store (Android)",
                url = release?.googlePlayUrl.orEmpty(),
                isAr = isAr,
                testTag = "platform_link_play",
                onOpenUrl = onOpenUrl
            )
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
            PlatformLinkRow(
                icon = Icons.Filled.Android,
                title = if (isAr) "رابط APK مباشر (أندرويد)" else "Direct APK Link (Android)",
                url = release?.androidApkUrl.orEmpty(),
                isAr = isAr,
                testTag = "platform_link_apk",
                onOpenUrl = onOpenUrl
            )
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
            PlatformLinkRow(
                icon = Icons.Filled.PhoneIphone,
                title = if (isAr) "متجر App Store (iOS)" else "App Store (iOS)",
                url = release?.appStoreUrl.orEmpty(),
                isAr = isAr,
                testTag = "platform_link_appstore",
                onOpenUrl = onOpenUrl
            )
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
            PlatformLinkRow(
                icon = Icons.Filled.PhoneIphone,
                title = if (isAr) "رابط مباشر (iOS - متصفح Safari)" else "Direct iOS Link (Open in Safari)",
                url = release?.iosDirectUrl.orEmpty(),
                isAr = isAr,
                testTag = "platform_link_ios_direct",
                onOpenUrl = onOpenUrl
            )
        }
    }
}

@Composable
private fun PlatformLinkRow(
    icon: ImageVector,
    title: String,
    url: String,
    isAr: Boolean,
    testTag: String,
    onOpenUrl: (String) -> Unit
) {
    val available = url.trim().startsWith("https://", ignoreCase = true)
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            modifier = Modifier.weight(1f),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (available) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                modifier = Modifier.size(22.dp)
            )
            Column {
                Text(title, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                Text(
                    text = if (available) url else (if (isAr) "غير مفعّل بعد من لوحة التحكم" else "Not configured yet"),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        if (available) {
            OutlinedButton(
                onClick = { onOpenUrl(url) },
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                modifier = Modifier
                    .height(48.dp)
                    .testTag(testTag)
            ) {
                Text(if (isAr) "فتح" else "Open", style = MaterialTheme.typography.labelSmall)
            }
        }
    }
}

@Composable
fun ApkDownloadProgressCard(
    downloadState: ApkDownloadState,
    hasExpectedSha256: Boolean,
    isAr: Boolean,
    onCancel: () -> Unit,
    onInstallClick: () -> Unit
) {
    when (downloadState) {
        ApkDownloadState.Idle -> Unit
        is ApkDownloadState.Downloading -> {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                modifier = Modifier.fillMaxWidth().testTag("apk_download_progress_card")
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val sizeText = if (downloadState.totalBytes > 0L) {
                            "${ApkUpdateHelper.formatBytes(downloadState.downloadedBytes)} / ${ApkUpdateHelper.formatBytes(downloadState.totalBytes)}"
                        } else {
                            ApkUpdateHelper.formatBytes(downloadState.downloadedBytes)
                        }
                        Text(
                            text = if (isAr) "جاري تحميل التحديث... $sizeText" else "Downloading update... $sizeText",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        TextButton(onClick = onCancel, modifier = Modifier.height(48.dp)) {
                            Text(if (isAr) "إلغاء" else "Cancel")
                        }
                    }
                    if (downloadState.progressPercent >= 0) {
                        LinearProgressIndicator(
                            progress = { downloadState.progressPercent / 100f },
                            modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp))
                        )
                    } else {
                        LinearProgressIndicator(
                            modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp))
                        )
                    }
                }
            }
        }
        ApkDownloadState.VerifyingHash -> {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.6f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                    Text(
                        text = if (isAr) "جاري التحقق من سلامة الملف (SHA-256)..." else "Verifying file integrity (SHA-256)...",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
        is ApkDownloadState.VerifiedReady -> {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.primaryContainer,
                modifier = Modifier.fillMaxWidth().testTag("apk_verified_ready_card")
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Filled.Security, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Text(
                            text = if (hasExpectedSha256) {
                                if (isAr) "تم التحقق من سلامة الملف (SHA-256 مطابق)" else "File integrity verified (SHA-256 matched)"
                            } else {
                                if (isAr) "اكتمل التحميل (${ApkUpdateHelper.formatBytes(downloadState.sizeBytes)})"
                                else "Download complete (${ApkUpdateHelper.formatBytes(downloadState.sizeBytes)})"
                            },
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Button(
                        onClick = onInstallClick,
                        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("install_verified_apk_btn"),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text(if (isAr) "متابعة لتثبيت التحديث" else "Proceed to Install Update", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
        is ApkDownloadState.Failed -> {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.errorContainer,
                modifier = Modifier.fillMaxWidth().testTag("apk_download_failed_card")
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Filled.ErrorOutline, contentDescription = null, tint = MaterialTheme.colorScheme.error)
                    Text(
                        text = if (isAr) downloadState.messageAr else downloadState.messageEn,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onErrorContainer
                    )
                }
            }
        }
    }
}

@Composable
fun MandatoryUpdateBlockingDialog(
    state: UpdateCheckUiState,
    isAr: Boolean,
    onUpdateStore: () -> Unit,
    onDownloadApk: () -> Unit,
    onCancelDownload: () -> Unit,
    onRequestInstall: () -> Unit
) {
    val release = state.latestRelease ?: return
    val versionLabel = release.androidVersionName.ifBlank { release.androidVersionCode.toString() }
    val canApk = AppLinkResolver.canDownloadAndVerifyApk(release, isAndroidDevice = true)

    AlertDialog(
        onDismissRequest = { /* Mandatory update cannot be dismissed */ },
        properties = DialogProperties(dismissOnBackPress = false, dismissOnClickOutside = false),
        icon = { Icon(Icons.Filled.Warning, contentDescription = null, tint = MaterialTheme.colorScheme.error) },
        title = {
            Text(
                text = if (isAr) "تحديث إجباري مطلوب ($versionLabel)" else "Required Update ($versionLabel)",
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.testTag("mandatory_update_dialog")) {
                Text(
                    text = if (isAr) {
                        "لضمان أمان التطبيق واستمرار عمل جميع الخدمات بشكل صحيح، يرجى التحديث إلى أحدث إصدار قبل المتابعة."
                    } else {
                        "To keep the app secure and compatible, please update to the latest version before continuing."
                    },
                    style = MaterialTheme.typography.bodyMedium
                )
                val notes = if (isAr) release.featuresAr.ifBlank { release.featuresEn } else release.featuresEn.ifBlank { release.featuresAr }
                if (notes.isNotBlank()) {
                    Text(notes, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                ApkDownloadProgressCard(
                    downloadState = state.downloadState,
                    hasExpectedSha256 = release.androidApkSha256.isNotBlank(),
                    isAr = isAr,
                    onCancel = onCancelDownload,
                    onInstallClick = onRequestInstall
                )
            }
        },
        confirmButton = {
            if (release.googlePlayUrl.isNotBlank()) {
                Button(
                    onClick = onUpdateStore,
                    modifier = Modifier.height(48.dp).testTag("mandatory_update_store_btn")
                ) {
                    Text(if (isAr) "تحديث الآن" else "Update Now")
                }
            } else if (canApk) {
                Button(
                    onClick = onDownloadApk,
                    enabled = state.downloadState !is ApkDownloadState.Downloading && state.downloadState !is ApkDownloadState.VerifyingHash,
                    modifier = Modifier.height(48.dp).testTag("mandatory_update_apk_btn")
                ) {
                    Text(if (isAr) "تحميل التحديث" else "Download Update")
                }
            }
        },
        dismissButton = if (release.googlePlayUrl.isNotBlank() && canApk) {
            {
                OutlinedButton(
                    onClick = onDownloadApk,
                    enabled = state.downloadState !is ApkDownloadState.Downloading && state.downloadState !is ApkDownloadState.VerifyingHash,
                    modifier = Modifier.height(48.dp)
                ) {
                    Text(if (isAr) "تحميل APK" else "APK")
                }
            }
        } else null
    )
}

@Composable
fun OptionalUpdatePromptDialog(
    state: UpdateCheckUiState,
    isAr: Boolean,
    onOpenUpdatesScreen: () -> Unit,
    onSnooze: () -> Unit
) {
    val release = state.latestRelease ?: return
    val versionLabel = release.androidVersionName.ifBlank { release.androidVersionCode.toString() }
    AlertDialog(
        onDismissRequest = onSnooze,
        icon = { Icon(Icons.Filled.SystemUpdate, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
        title = {
            Text(
                text = if (isAr) "تحديث جديد متاح ($versionLabel)" else "New Update Available ($versionLabel)",
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.testTag("optional_update_dialog")) {
                val notes = if (isAr) release.featuresAr.ifBlank { release.featuresEn } else release.featuresEn.ifBlank { release.featuresAr }
                Text(
                    text = notes.ifBlank {
                        if (isAr) "يتوفر إصدار جديد من تطبيق نور الهجرين يتضمن تحسينات وإصلاحات."
                        else "A newer version of Noor Al-Hijrain is available with improvements and fixes."
                    },
                    style = MaterialTheme.typography.bodyMedium
                )
                Text(
                    text = if (isAr) "يمكنك التأجيل الآن دون فقدان أي من بياناتك."
                    else "You can defer now without losing any of your saved data.",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        confirmButton = {
            Button(
                onClick = onOpenUpdatesScreen,
                modifier = Modifier.height(48.dp).testTag("optional_update_now_btn")
            ) {
                Text(if (isAr) "عرض التحديث" else "View Update")
            }
        },
        dismissButton = {
            TextButton(
                onClick = onSnooze,
                modifier = Modifier.height(48.dp).testTag("optional_update_later_btn")
            ) {
                Text(if (isAr) "تأجيل" else "Later")
            }
        }
    )
}

@Composable
fun ApkInstallConfirmDialog(
    isAr: Boolean,
    hasExpectedSha256: Boolean,
    onConfirmInstall: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = { Icon(Icons.Filled.VerifiedUser, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
        title = {
            Text(
                text = if (isAr) "تأكيد تثبيت التحديث" else "Confirm Update Installation",
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Text(
                text = if (isAr) {
                    if (hasExpectedSha256) {
                        "تم تحميل ملف التحديث والتحقق من تطابق بصمة SHA-256 الرسمية. هل ترغب في فتح مثبّت النظام لتثبيت التحديث الآن؟ سيتم الحفاظ على جميع بياناتك."
                    } else {
                        "اكتمل تحميل ملف التحديث. هل ترغب في فتح مثبّت النظام الآن؟ تنبيه: لم يُعيّن المدير بصمة SHA-256 لهذا الإصدار."
                    }
                } else {
                    if (hasExpectedSha256) {
                        "The update package was downloaded and matched the official SHA-256 checksum. Open the system installer now? All your data will be preserved."
                    } else {
                        "Download complete. Open the system installer now? Note: No SHA-256 checksum was configured by the Admin for this release."
                    }
                },
                style = MaterialTheme.typography.bodyMedium
            )
        },
        confirmButton = {
            Button(
                onClick = onConfirmInstall,
                modifier = Modifier.height(48.dp).testTag("confirm_install_apk_btn")
            ) {
                Text(if (isAr) "تثبيت الآن" else "Install Now")
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.height(48.dp).testTag("cancel_install_apk_btn")
            ) {
                Text(if (isAr) "لاحقاً" else "Later")
            }
        }
    )
}
