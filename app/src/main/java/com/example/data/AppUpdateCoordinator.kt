package com.example.data

import android.content.Context
import com.example.model.ApkDownloadState
import com.example.model.AppLinkResolver
import com.example.model.AppReleaseDoc
import com.example.model.NotificationCategory
import com.example.model.NotificationTargetSection
import com.example.model.UpdateCheckUiState
import com.example.model.UpdateVersionComparator
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class AppUpdateCoordinator(
    private val scope: CoroutineScope,
    private val currentUserId: String,
    private val isGuest: Boolean,
    private val prefsStore: AppPreferencesStore,
    private val isArabicProvider: () -> Boolean,
    private val cloudRepoProvider: () -> AppReleaseRepository?,
    private val onToast: (String) -> Unit
) {
    private var appContext: Context? = null
    private var downloadJob: Job? = null

    private val _installedVersion = MutableStateFlow("1.0" to 1L)
    private val _isChecking = MutableStateFlow(false)
    private val _hasCheckedOnce = MutableStateFlow(false)
    private val _lastCheckedAtMs = MutableStateFlow(0L)
    private val _checkError = MutableStateFlow<String?>(null)
    private val _downloadState = MutableStateFlow<ApkDownloadState>(ApkDownloadState.Idle)
    private val _pendingInstallConfirmPath = MutableStateFlow<String?>(null)
    private val _optionalDialogDismissedThisSession = MutableStateFlow(false)

    val cloudRelease: StateFlow<AppReleaseDoc?> =
        (if (isGuest) flowOf<AppReleaseDoc?>(null)
        else cloudRepoProvider()?.observeCurrentRelease(currentUserId) ?: flowOf(null))
            .stateIn(scope, SharingStarted.WhileSubscribed(5000L), null)

    val cachedRelease: StateFlow<AppReleaseDoc?> = prefsStore.cachedAppReleaseFlow
        .stateIn(scope, SharingStarted.WhileSubscribed(5000L), null)

    val snoozedVersionCode: StateFlow<Long> = prefsStore.snoozedUpdateVersionCodeFlow
        .stateIn(scope, SharingStarted.WhileSubscribed(5000L), 0L)

    val effectiveRelease: StateFlow<AppReleaseDoc?> =
        combine(cloudRelease, cachedRelease) { cloud, cached -> cloud ?: cached }
            .stateIn(scope, SharingStarted.WhileSubscribed(5000L), null)

    @Suppress("UNCHECKED_CAST")
    val uiState: StateFlow<UpdateCheckUiState> =
        combine(
            listOf(
                _installedVersion,
                effectiveRelease,
                _isChecking,
                _hasCheckedOnce,
                _lastCheckedAtMs,
                _checkError,
                _downloadState,
                _pendingInstallConfirmPath,
                snoozedVersionCode,
                _optionalDialogDismissedThisSession
            )
        ) { values ->
            val installed = values[0] as Pair<String, Long>
            val release = values[1] as AppReleaseDoc?
            val checking = values[2] as Boolean
            val checkedOnce = values[3] as Boolean
            val lastChecked = values[4] as Long
            val checkErr = values[5] as String?
            val dlState = values[6] as ApkDownloadState
            val pendingPath = values[7] as String?
            val snoozedCode = values[8] as Long
            val dismissedSession = values[9] as Boolean

            val available = UpdateVersionComparator.isNewerAndroidRelease(
                installedVersionCode = installed.second,
                installedVersionName = installed.first,
                release = release
            )
            val mandatory = UpdateVersionComparator.isMandatoryUpdateRequired(
                installedVersionCode = installed.second,
                installedVersionName = installed.first,
                release = release
            )
            val snoozed = !mandatory && available && (
                dismissedSession || (release != null && release.androidVersionCode > 0L && snoozedCode >= release.androidVersionCode)
            )
            UpdateCheckUiState(
                installedVersionName = installed.first,
                installedVersionCode = installed.second,
                latestRelease = release,
                isChecking = checking,
                hasCheckedOnce = checkedOnce,
                updateAvailable = available,
                isMandatory = mandatory,
                isSnoozedOptional = snoozed,
                lastCheckedAtMs = lastChecked,
                checkError = checkErr,
                downloadState = dlState,
                pendingInstallConfirmPath = pendingPath
            )
        }.stateIn(scope, SharingStarted.WhileSubscribed(5000L), UpdateCheckUiState())

    fun attachContext(context: Context) {
        if (appContext != null) return
        val appCtx = context.applicationContext
        appContext = appCtx
        _installedVersion.value = ApkUpdateHelper.installedVersionInfo(appCtx)

        // Persist synced cloud releases locally for offline/guest visibility & notify once per newer version
        scope.launch {
            cloudRelease.collect { rel ->
                if (rel != null) {
                    prefsStore.saveCachedAppRelease(rel)
                    _hasCheckedOnce.value = true
                    _lastCheckedAtMs.value = System.currentTimeMillis()
                    _checkError.value = null
                    maybeNotifyNewRelease(appCtx, rel)
                }
            }
        }
    }

    private suspend fun maybeNotifyNewRelease(context: Context, release: AppReleaseDoc) {
        val (instName, instCode) = _installedVersion.value
        if (!UpdateVersionComparator.isNewerAndroidRelease(instCode, instName, release)) return
        val releaseCode = release.androidVersionCode.takeIf { it > 0L } ?: return
        val lastNotified = prefsStore.notifiedUpdateVersionCodeFlow.first()
        if (lastNotified >= releaseCode) return

        val isAr = isArabicProvider()
        val versionLabel = release.androidVersionName.ifBlank { releaseCode.toString() }
        val isMandatory = UpdateVersionComparator.isMandatoryUpdateRequired(instCode, instName, release)
        val title = if (isAr) {
            if (isMandatory) "تحديث ضروري لنور الهجرين ($versionLabel)"
            else "تحديث جديد متاح لنور الهجرين ($versionLabel)"
        } else {
            if (isMandatory) "Required update for Noor Al-Hijrain ($versionLabel)"
            else "New update available for Noor Al-Hijrain ($versionLabel)"
        }
        val body = if (isAr) {
            release.featuresAr.ifBlank { "يتوفر إصدار أحدث من التطبيق. اضغط لعرض التفاصيل والتحديث." }
        } else {
            release.featuresEn.ifBlank { "A newer version of the app is available. Tap to view details and update." }
        }
        runCatching {
            NoorNotificationOrchestrator.dispatchNotification(
                context = context,
                title = title,
                body = body.take(240),
                category = NotificationCategory.ADMIN,
                targetSection = NotificationTargetSection.UPDATES.id,
                dedupeKey = "app_update_available_v$releaseCode",
                postSystemNotification = true
            )
            prefsStore.saveNotifiedUpdateVersionCode(releaseCode)
        }
    }

    fun checkForUpdates(manual: Boolean = true) {
        val isAr = isArabicProvider()
        scope.launch {
            _isChecking.value = true
            _checkError.value = null
            try {
                val repo = if (isGuest) null else cloudRepoProvider()
                val fetched = if (repo != null) {
                    val res = repo.fetchCurrentReleaseOnce()
                    if (res.isSuccess) {
                        val doc = res.getOrNull()
                        if (doc != null) prefsStore.saveCachedAppRelease(doc)
                        doc
                    } else {
                        _checkError.value = if (isAr) {
                            "تعذر الاتصال بخادم التحديثات حالياً. يتم عرض آخر بيانات محفوظة."
                        } else {
                            "Could not reach the update server. Showing last cached info."
                        }
                        prefsStore.cachedAppReleaseFlow.first()
                    }
                } else {
                    prefsStore.cachedAppReleaseFlow.first()
                }

                _hasCheckedOnce.value = true
                _lastCheckedAtMs.value = System.currentTimeMillis()
                val ctx = appContext
                if (ctx != null && fetched != null) {
                    maybeNotifyNewRelease(ctx, fetched)
                }

                if (manual) {
                    val (instName, instCode) = _installedVersion.value
                    when {
                        fetched == null || !fetched.published -> {
                            onToast(
                                if (isAr) "أنت تستخدم أحدث إصدار من التطبيق حالياً"
                                else "You are currently using the latest version"
                            )
                        }
                        UpdateVersionComparator.isNewerAndroidRelease(instCode, instName, fetched) -> {
                            val ver = fetched.androidVersionName.ifBlank { fetched.androidVersionCode.toString() }
                            onToast(
                                if (isAr) "يتوفر تحديث جديد: الإصدار $ver"
                                else "New update available: version $ver"
                            )
                        }
                        else -> {
                            onToast(
                                if (isAr) "أنت تستخدم أحدث إصدار من التطبيق ($instName)"
                                else "You are on the latest version ($instName)"
                            )
                        }
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _checkError.value = if (isAr) "تعذر التحقق من التحديثات حالياً" else "Unable to check for updates"
            } finally {
                _isChecking.value = false
            }
        }
    }

    fun snoozeOptionalUpdate() {
        val state = uiState.value
        if (state.isMandatory) return
        _optionalDialogDismissedThisSession.value = true
        val code = state.latestRelease?.androidVersionCode ?: 0L
        if (code > 0L) {
            scope.launch { prefsStore.saveSnoozedUpdateVersionCode(code) }
        }
    }

    fun startApkDownload() {
        val ctx = appContext ?: return
        val release = uiState.value.latestRelease ?: return
        val isAr = isArabicProvider()
        if (!AppLinkResolver.canDownloadAndVerifyApk(release, isAndroidDevice = true)) {
            onToast(
                if (isAr) "لا يوجد رابط APK مباشر صالح لهذا الإصدار"
                else "No valid direct APK link is configured for this release"
            )
            return
        }
        downloadJob?.cancel()
        _downloadState.value = ApkDownloadState.Downloading(0, 0L, release.androidApkSizeBytes)
        downloadJob = scope.launch {
            val result = ApkUpdateHelper.downloadAndVerifyApk(
                context = ctx,
                apkUrl = release.androidApkUrl,
                expectedSha256 = release.androidApkSha256,
                onProgress = { progress -> _downloadState.value = progress }
            )
            _downloadState.value = result
            when (result) {
                is ApkDownloadState.VerifiedReady -> {
                    _pendingInstallConfirmPath.value = result.filePath
                    onToast(
                        if (isAr) "تم تحميل التحديث والتحقق من سلامته بنجاح"
                        else "Update downloaded and verified successfully"
                    )
                }
                is ApkDownloadState.Failed -> {
                    onToast(if (isAr) result.messageAr else result.messageEn)
                }
                else -> Unit
            }
        }
    }

    fun cancelApkDownload() {
        downloadJob?.cancel()
        downloadJob = null
        _downloadState.value = ApkDownloadState.Idle
    }

    fun requestInstallConfirmation() {
        val ready = _downloadState.value as? ApkDownloadState.VerifiedReady ?: return
        _pendingInstallConfirmPath.value = ready.filePath
    }

    fun dismissInstallConfirmation() {
        _pendingInstallConfirmPath.value = null
    }

    fun confirmInstallVerifiedApk() {
        val ctx = appContext ?: return
        val path = _pendingInstallConfirmPath.value ?: return
        val isAr = isArabicProvider()
        _pendingInstallConfirmPath.value = null
        ApkUpdateHelper.openVerifiedApkForInstall(ctx, path)
            .onFailure {
                onToast(
                    if (isAr) "تعذر تشغيل مثبّت النظام تلقائياً. يمكنك التحميل عبر الرابط الرسمي أو المتجر."
                    else "Unable to launch the system installer. Please update via the official store or browser link."
                )
            }
    }

    fun openReleaseStoreOrDirectLink(preferStore: Boolean = true) {
        val ctx = appContext ?: return
        val release = uiState.value.latestRelease
        val isAr = isArabicProvider()
        val url = AppLinkResolver.resolveUpdateActionUrl(
            release = release,
            preferStoreOnAndroid = preferStore,
            isAndroidDevice = true
        )
        if (url.isBlank()) {
            onToast(
                if (isAr) "لم يتم تعيين رابط تحميل رسمي بعد من لوحة التحكم"
                else "No official download link has been configured yet"
            )
            return
        }
        ApkUpdateHelper.openExternalHttpsUrl(ctx, url)
            .onFailure {
                onToast(
                    if (isAr) "تعذر فتح الرابط الخارجي"
                    else "Unable to open external link"
                )
            }
    }

    fun saveReleaseAdmin(
        release: AppReleaseDoc,
        onResult: (Result<Unit>) -> Unit
    ) {
        val isAr = isArabicProvider()
        val repo = cloudRepoProvider()
        if (repo == null) {
            onResult(Result.failure(IllegalStateException(if (isAr) "يتطلب صلاحية المدير" else "Admin sign-in required")))
            return
        }
        scope.launch {
            val res = repo.saveCurrentReleaseAdmin(release)
            res.onSuccess {
                prefsStore.saveCachedAppRelease(release)
                onToast(
                    if (isAr) {
                        if (release.published) "تم نشر التحديث بنجاح" else "تم حفظ مسودة التحديث بنجاح"
                    } else {
                        if (release.published) "Release published successfully" else "Release draft saved"
                    }
                )
            }.onFailure { err ->
                onToast(err.localizedMessage ?: if (isAr) "تعذر حفظ بيانات التحديث" else "Failed to save release")
            }
            onResult(res)
        }
    }

    fun cleanup() {
        downloadJob?.cancel()
        downloadJob = null
    }
}
