package com.example.data

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import androidx.core.content.FileProvider
import androidx.core.content.pm.PackageInfoCompat
import com.example.model.ApkDownloadState
import com.example.model.AppReleaseDoc
import com.example.model.AppReleaseValidator
import com.example.model.ShareChannel
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.net.URLEncoder
import java.security.MessageDigest
import java.util.Locale
import java.util.concurrent.TimeUnit

class AppReleaseRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    companion object {
        const val COLLECTION_RELEASES = "app_releases"
        const val DOC_CURRENT = "current"
    }

    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")

    private fun actorEmail(): String = auth.currentUser?.email.orEmpty().take(200)

    private fun handleStreamError(error: Throwable, op: OperationType, path: String, uid: String) {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val exceptionToLog = firestoreError ?: (error as? Exception)
        if (exceptionToLog != null && auth.currentUser?.uid == uid) {
            handleFirestoreError(exceptionToLog, op, path)
        }
        throw error
    }

    fun observeCurrentRelease(userId: String): Flow<AppReleaseDoc?> =
        db.collection(COLLECTION_RELEASES).document(DOC_CURRENT)
            .snapshots()
            .map { snap ->
                if (snap.exists()) {
                    snap.toObject(AppReleaseDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                } else null
            }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                handleStreamError(error, OperationType.GET, "$COLLECTION_RELEASES/$DOC_CURRENT", userId)
            }

    suspend fun fetchCurrentReleaseOnce(): Result<AppReleaseDoc?> {
        val path = "$COLLECTION_RELEASES/$DOC_CURRENT"
        return try {
            requireUserId()
            val snap = db.collection(COLLECTION_RELEASES).document(DOC_CURRENT).get().await()
            val doc = if (snap.exists()) {
                snap.toObject(AppReleaseDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            } else null
            Result.success(doc)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, path)
            Result.failure(e)
        }
    }

    suspend fun saveCurrentReleaseAdmin(release: AppReleaseDoc): Result<Unit> {
        val path = "$COLLECTION_RELEASES/$DOC_CURRENT"
        return try {
            val uid = requireUserId()
            val cleaned = release.copy(
                androidVersionName = release.androidVersionName.trim().take(40),
                androidVersionCode = release.androidVersionCode.coerceIn(0L, 999_999L),
                minSupportedVersionCode = release.minSupportedVersionCode.coerceIn(0L, 999_999L),
                iosLatestVersion = release.iosLatestVersion.trim().take(40),
                iosMinSupportedVersion = release.iosMinSupportedVersion.trim().take(40),
                releaseDate = release.releaseDate.trim(),
                featuresAr = release.featuresAr.trim().take(1500),
                featuresEn = release.featuresEn.trim().take(1500),
                changelogAr = release.changelogAr.map { it.trim() }.filter { it.isNotEmpty() }.take(30),
                changelogEn = release.changelogEn.map { it.trim() }.filter { it.isNotEmpty() }.take(30),
                androidApkUrl = release.androidApkUrl.trim().take(500),
                androidApkSha256 = release.androidApkSha256.trim().lowercase(Locale.US),
                androidApkSizeBytes = release.androidApkSizeBytes.coerceIn(0L, 2_000_000_000L),
                googlePlayUrl = release.googlePlayUrl.trim().take(500),
                iosDirectUrl = release.iosDirectUrl.trim().take(500),
                appStoreUrl = release.appStoreUrl.trim().take(500),
                updatedByEmail = actorEmail()
            )
            val err = AppReleaseValidator.validate(cleaned, isArabic = true)
            require(err == null) { err ?: "Invalid release data" }

            val ref = db.collection(COLLECTION_RELEASES).document(DOC_CURRENT)
            val snap = ref.get().await()
            val payload = linkedMapOf<String, Any>(
                "androidVersionName" to cleaned.androidVersionName,
                "androidVersionCode" to cleaned.androidVersionCode,
                "minSupportedVersionCode" to cleaned.minSupportedVersionCode,
                "iosLatestVersion" to cleaned.iosLatestVersion,
                "iosMinSupportedVersion" to cleaned.iosMinSupportedVersion,
                "releaseDate" to cleaned.releaseDate,
                "featuresAr" to cleaned.featuresAr,
                "featuresEn" to cleaned.featuresEn,
                "changelogAr" to cleaned.changelogAr,
                "changelogEn" to cleaned.changelogEn,
                "androidApkUrl" to cleaned.androidApkUrl,
                "androidApkSha256" to cleaned.androidApkSha256,
                "androidApkSizeBytes" to cleaned.androidApkSizeBytes,
                "googlePlayUrl" to cleaned.googlePlayUrl,
                "iosDirectUrl" to cleaned.iosDirectUrl,
                "appStoreUrl" to cleaned.appStoreUrl,
                "mandatory" to cleaned.mandatory,
                "published" to cleaned.published,
                "updatedByEmail" to cleaned.updatedByEmail,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (snap.exists()) {
                ref.update(payload).await()
            } else {
                payload["createdAt"] = FieldValue.serverTimestamp()
                ref.set(payload).await()
            }
            // Record immutable admin audit entry
            runCatching {
                db.collection("admin_logs").document().set(
                    mapOf(
                        "actorUid" to uid,
                        "actorEmail" to cleaned.updatedByEmail,
                        "action" to if (cleaned.published) "publish_app_release" else "save_app_release_draft",
                        "target" to "v${cleaned.androidVersionName} (${cleaned.androidVersionCode})",
                        "section" to "app_updates",
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }
}

object ApkUpdateHelper {
    private const val UPDATE_DIR_NAME = "app_updates"
    private const val STAGED_FILE_NAME = "noor_al_hijrain_update.apk"
    private const val MAX_APK_BYTES = 500L * 1024L * 1024L // 500 MB safety cap

    private val httpClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(20, TimeUnit.SECONDS)
            .readTimeout(60, TimeUnit.SECONDS)
            .followRedirects(true)
            .followSslRedirects(true)
            .build()
    }

    fun installedVersionInfo(context: Context): Pair<String, Long> = runCatching {
        val pm = context.packageManager
        val info = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            pm.getPackageInfo(context.packageName, PackageManager.PackageInfoFlags.of(0))
        } else {
            @Suppress("DEPRECATION")
            pm.getPackageInfo(context.packageName, 0)
        }
        val name = info.versionName ?: "1.0"
        val code = PackageInfoCompat.getLongVersionCode(info)
        name to code
    }.getOrDefault("1.0" to 1L)

    fun computeSha256Hex(file: File): String {
        val digest = MessageDigest.getInstance("SHA-256")
        FileInputStream(file).use { input ->
            val buf = ByteArray(16 * 1024)
            var read = input.read(buf)
            while (read >= 0) {
                if (read > 0) digest.update(buf, 0, read)
                read = input.read(buf)
            }
        }
        return digest.digest().joinToString("") { "%02x".format(it) }
    }

    fun verifySha256(actualHex: String, expectedHex: String): Boolean {
        val expected = expectedHex.trim().lowercase(Locale.US)
        if (expected.isEmpty()) return true
        if (!AppReleaseValidator.isValidSha256OrEmpty(expected)) return false
        return actualHex.trim().lowercase(Locale.US) == expected
    }

    suspend fun downloadAndVerifyApk(
        context: Context,
        apkUrl: String,
        expectedSha256: String,
        onProgress: (ApkDownloadState) -> Unit
    ): ApkDownloadState = withContext(Dispatchers.IO) {
        val cleanUrl = apkUrl.trim()
        if (cleanUrl.isBlank() || !AppReleaseValidator.isValidHttpsUrlOrEmpty(cleanUrl)) {
            return@withContext ApkDownloadState.Failed(
                messageAr = "رابط التحديث غير صالح أو غير آمن (يجب أن يبدأ بـ https://).",
                messageEn = "Invalid or insecure update URL (must use https://)."
            )
        }
        val lower = cleanUrl.lowercase(Locale.US)
        if (lower.contains("apps.apple.com") || lower.endsWith(".ipa") || lower.endsWith(".plist")) {
            return@withContext ApkDownloadState.Failed(
                messageAr = "هذا الرابط مخصص لنظام iOS ولا يمكن تثبيته كملف APK على أندرويد.",
                messageEn = "This link targets iOS and cannot be installed as an Android APK."
            )
        }
        val cleanExpected = expectedSha256.trim().lowercase(Locale.US)
        if (cleanExpected.isNotEmpty() && !AppReleaseValidator.isValidSha256OrEmpty(cleanExpected)) {
            return@withContext ApkDownloadState.Failed(
                messageAr = "بصمة التحقق SHA-256 المسجلة للتحديث غير صالحة.",
                messageEn = "Configured SHA-256 checksum for this release is invalid."
            )
        }

        val dir = File(context.cacheDir, UPDATE_DIR_NAME).apply { mkdirs() }
        val partFile = File(dir, "$STAGED_FILE_NAME.part")
        val finalFile = File(dir, STAGED_FILE_NAME)
        if (partFile.exists()) partFile.delete()

        try {
            val request = Request.Builder().url(cleanUrl).build()
            httpClient.newCall(request).execute().use { response ->
                // Verify final resolved URL remained HTTPS after redirects
                if (!response.request.url.isHttps) {
                    return@withContext ApkDownloadState.Failed(
                        messageAr = "تم رفض التحويل إلى اتصال غير مشفّر (HTTP).",
                        messageEn = "Refused insecure redirect to non-HTTPS URL."
                    )
                }
                if (!response.isSuccessful) {
                    return@withContext ApkDownloadState.Failed(
                        messageAr = "فشل تحميل التحديث (HTTP ${response.code}).",
                        messageEn = "Failed to download update (HTTP ${response.code})."
                    )
                }
                val body = response.body ?: return@withContext ApkDownloadState.Failed(
                    messageAr = "استجابة الخادم فارغة.",
                    messageEn = "Server returned an empty response."
                )
                val total = body.contentLength()
                if (total > MAX_APK_BYTES) {
                    return@withContext ApkDownloadState.Failed(
                        messageAr = "حجم الملف يتجاوز الحد الآمن المسموح.",
                        messageEn = "File size exceeds safe download limit."
                    )
                }
                var downloaded = 0L
                var lastReportMs = 0L
                val digest = MessageDigest.getInstance("SHA-256")
                body.byteStream().use { input ->
                    FileOutputStream(partFile).use { output ->
                        val buffer = ByteArray(16 * 1024)
                        var read = input.read(buffer)
                        while (read >= 0) {
                            if (read > 0) {
                                downloaded += read
                                if (downloaded > MAX_APK_BYTES) {
                                    throw IllegalStateException("APK exceeded max size")
                                }
                                digest.update(buffer, 0, read)
                                output.write(buffer, 0, read)
                                val now = System.currentTimeMillis()
                                if (now - lastReportMs >= 150L) {
                                    lastReportMs = now
                                    val pct = if (total > 0L) {
                                        ((downloaded * 100L) / total).toInt().coerceIn(0, 99)
                                    } else -1
                                    onProgress(ApkDownloadState.Downloading(pct, downloaded, total))
                                }
                            }
                            read = input.read(buffer)
                        }
                    }
                }
                onProgress(ApkDownloadState.VerifyingHash)
                val actualHex = digest.digest().joinToString("") { "%02x".format(it) }
                if (!verifySha256(actualHex, cleanExpected)) {
                    partFile.delete()
                    return@withContext ApkDownloadState.Failed(
                        messageAr = "فشل التحقق الأمني من سلامة الملف (عدم تطابق SHA-256). تم حذف الملف حفاظاً على أمان جهازك.",
                        messageEn = "Security check failed (SHA-256 mismatch). The downloaded file was deleted for your safety."
                    )
                }
                if (finalFile.exists()) finalFile.delete()
                if (!partFile.renameTo(finalFile)) {
                    partFile.copyTo(finalFile, overwrite = true)
                    partFile.delete()
                }
                ApkDownloadState.VerifiedReady(
                    filePath = finalFile.absolutePath,
                    sha256Hex = actualHex,
                    sizeBytes = finalFile.length()
                )
            }
        } catch (e: CancellationException) {
            partFile.delete()
            throw e
        } catch (e: Exception) {
            partFile.delete()
            ApkDownloadState.Failed(
                messageAr = "تعذر تحميل ملف التحديث: ${e.localizedMessage ?: "تحقق من الاتصال بالإنترنت"}",
                messageEn = "Could not download update: ${e.localizedMessage ?: "Check your internet connection"}"
            )
        }
    }

    /**
     * Opens a verified local APK via FileProvider and standard ACTION_VIEW intent
     * (no REQUEST_INSTALL_PACKAGES manifest permission requested, keeping Play compliance clean).
     */
    fun openVerifiedApkForInstall(context: Context, filePath: String): Result<Unit> = runCatching {
        val file = File(filePath)
        require(file.exists() && file.length() > 0L) { "Update file not found" }
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, "application/vnd.android.package-archive")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    }

    fun openExternalHttpsUrl(context: Context, url: String): Result<Unit> = runCatching {
        val clean = url.trim()
        require(clean.isNotEmpty() && AppReleaseValidator.isValidHttpsUrlOrEmpty(clean)) {
            "Only HTTPS links are allowed"
        }
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(clean)).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    }

    fun formatBytes(bytes: Long): String {
        if (bytes <= 0L) return "0 KB"
        val kb = bytes / 1024.0
        val mb = kb / 1024.0
        return if (mb >= 1.0) String.format(Locale.US, "%.1f MB", mb)
        else String.format(Locale.US, "%.0f KB", kb)
    }
}

object AppShareActions {

    fun copyToClipboard(context: Context, label: String, text: String) {
        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager ?: return
        cm.setPrimaryClip(ClipData.newPlainText(label, text))
    }

    fun buildShareIntent(channel: ShareChannel, message: String, linkOnly: String): Intent? {
        return when (channel) {
            ShareChannel.NATIVE_SHEET -> Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_TEXT, message)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            ShareChannel.WHATSAPP -> {
                val encoded = URLEncoder.encode(message, "UTF-8")
                Intent(Intent.ACTION_VIEW, Uri.parse("https://wa.me/?text=$encoded")).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
            }
            ShareChannel.TELEGRAM -> {
                val encodedText = URLEncoder.encode(message, "UTF-8")
                val encodedUrl = URLEncoder.encode(linkOnly.ifBlank { "https://t.me/share/url" }, "UTF-8")
                val uri = if (linkOnly.isNotBlank()) {
                    "https://t.me/share/url?url=$encodedUrl&text=$encodedText"
                } else {
                    "https://t.me/share/url?text=$encodedText"
                }
                Intent(Intent.ACTION_VIEW, Uri.parse(uri)).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
            }
            ShareChannel.FACEBOOK -> {
                val target = if (linkOnly.isNotBlank()) {
                    "https://www.facebook.com/sharer/sharer.php?u=${URLEncoder.encode(linkOnly, "UTF-8")}"
                } else {
                    "https://www.facebook.com/sharer/sharer.php?quote=${URLEncoder.encode(message, "UTF-8")}"
                }
                Intent(Intent.ACTION_VIEW, Uri.parse(target)).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
            }
            ShareChannel.SMS -> Intent(Intent.ACTION_SENDTO, Uri.parse("smsto:")).apply {
                putExtra("sms_body", message)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            ShareChannel.COPY_LINK, ShareChannel.COPY_MESSAGE -> null
        }
    }

    fun executeShare(
        context: Context,
        channel: ShareChannel,
        message: String,
        linkOnly: String,
        isArabic: Boolean,
        onFeedback: (String) -> Unit
    ) {
        when (channel) {
            ShareChannel.COPY_LINK -> {
                if (linkOnly.isBlank()) {
                    onFeedback(
                        if (isArabic) "لم يتم تعيين رابط تحميل رسمي بعد من لوحة التحكم"
                        else "No official download link has been configured yet"
                    )
                } else {
                    copyToClipboard(context, "Noor Al-Hijrain Link", linkOnly)
                    onFeedback(if (isArabic) "تم نسخ رابط التطبيق" else "App link copied")
                }
            }
            ShareChannel.COPY_MESSAGE -> {
                copyToClipboard(context, "Noor Al-Hijrain Share", message)
                onFeedback(if (isArabic) "تم نسخ رسالة المشاركة" else "Share message copied")
            }
            ShareChannel.NATIVE_SHEET -> {
                val chooser = Intent.createChooser(
                    buildShareIntent(channel, message, linkOnly),
                    if (isArabic) "مشاركة تطبيق نور الهجرين" else "Share Noor Al-Hijrain"
                ).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                runCatching { context.startActivity(chooser) }
                    .onFailure {
                        copyToClipboard(context, "Noor Al-Hijrain Share", message)
                        onFeedback(if (isArabic) "تم نسخ رسالة المشاركة" else "Share message copied")
                    }
            }
            else -> {
                val intent = buildShareIntent(channel, message, linkOnly) ?: return
                runCatching { context.startActivity(intent) }
                    .onFailure {
                        // Graceful fallback to native chooser
                        executeShare(context, ShareChannel.NATIVE_SHEET, message, linkOnly, isArabic, onFeedback)
                    }
            }
        }
    }
}
