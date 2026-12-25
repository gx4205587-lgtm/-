package com.example.model

import android.os.Build
import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp
import java.util.Locale

@Keep
@IgnoreExtraProperties
data class AppReleaseDoc(
    @DocumentId val id: String = "current",
    val androidVersionName: String = "",
    val androidVersionCode: Long = 0L,
    val minSupportedVersionCode: Long = 0L,
    val iosLatestVersion: String = "",
    val iosMinSupportedVersion: String = "",
    val releaseDate: String = "",
    val featuresAr: String = "",
    val featuresEn: String = "",
    val changelogAr: List<String> = emptyList(),
    val changelogEn: List<String> = emptyList(),
    val androidApkUrl: String = "",
    val androidApkSha256: String = "",
    val androidApkSizeBytes: Long = 0L,
    val googlePlayUrl: String = "",
    val iosDirectUrl: String = "",
    val appStoreUrl: String = "",
    val mandatory: Boolean = false,
    val published: Boolean = false,
    val updatedByEmail: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

enum class AppDistributionPlatform(
    val id: String,
    val labelAr: String,
    val labelEn: String
) {
    ANDROID_DIRECT("android_direct", "أندرويد (APK مباشر)", "Android Direct APK"),
    GOOGLE_PLAY("google_play", "متجر Google Play", "Google Play Store"),
    IOS_DIRECT("ios_direct", "iOS (رابط مباشر)", "iOS Direct Link"),
    APP_STORE("app_store", "متجر App Store", "Apple App Store")
}

enum class ShareChannel(val id: String) {
    NATIVE_SHEET("native"),
    WHATSAPP("whatsapp"),
    TELEGRAM("telegram"),
    FACEBOOK("facebook"),
    SMS("sms"),
    COPY_LINK("copy_link"),
    COPY_MESSAGE("copy_message")
}

sealed interface ApkDownloadState {
    data object Idle : ApkDownloadState
    data class Downloading(
        val progressPercent: Int,
        val downloadedBytes: Long,
        val totalBytes: Long
    ) : ApkDownloadState

    data object VerifyingHash : ApkDownloadState

    data class VerifiedReady(
        val filePath: String,
        val sha256Hex: String,
        val sizeBytes: Long
    ) : ApkDownloadState

    data class Failed(
        val messageAr: String,
        val messageEn: String
    ) : ApkDownloadState
}

data class UpdateCheckUiState(
    val installedVersionName: String = "1.0",
    val installedVersionCode: Long = 1L,
    val latestRelease: AppReleaseDoc? = null,
    val isChecking: Boolean = false,
    val hasCheckedOnce: Boolean = false,
    val updateAvailable: Boolean = false,
    val isMandatory: Boolean = false,
    val isSnoozedOptional: Boolean = false,
    val lastCheckedAtMs: Long = 0L,
    val checkError: String? = null,
    val downloadState: ApkDownloadState = ApkDownloadState.Idle,
    val pendingInstallConfirmPath: String? = null
)

object UpdateVersionComparator {

    fun parseNumericVersionParts(versionName: String): List<Int> {
        val core = versionName.trim()
            .removePrefix("v")
            .removePrefix("V")
            .substringBefore('-')
            .substringBefore('+')
        if (core.isBlank()) return emptyList()
        return core.split('.')
            .mapNotNull { seg -> seg.filter(Char::isDigit).toIntOrNull() }
    }

    /**
     * Compares semantic version strings numerically by dot-separated parts.
     * Returns > 0 if [a] > [b], < 0 if [a] < [b], 0 if equal.
     */
    fun compareSemver(a: String, b: String): Int {
        val pa = parseNumericVersionParts(a)
        val pb = parseNumericVersionParts(b)
        val maxLen = maxOf(pa.size, pb.size)
        for (i in 0 until maxLen) {
            val va = pa.getOrElse(i) { 0 }
            val vb = pb.getOrElse(i) { 0 }
            if (va != vb) return va.compareTo(vb)
        }
        return 0
    }

    fun isNewerAndroidRelease(
        installedVersionCode: Long,
        installedVersionName: String,
        release: AppReleaseDoc?
    ): Boolean {
        if (release == null || !release.published) return false
        val hasCode = release.androidVersionCode > 0L
        val hasName = release.androidVersionName.isNotBlank()
        if (!hasCode && !hasName) return false

        return when {
            hasCode && release.androidVersionCode != installedVersionCode ->
                release.androidVersionCode > installedVersionCode
            hasName ->
                compareSemver(release.androidVersionName, installedVersionName) > 0
            else -> false
        }
    }

    fun isMandatoryUpdateRequired(
        installedVersionCode: Long,
        installedVersionName: String,
        release: AppReleaseDoc?
    ): Boolean {
        if (release == null || !release.published) return false
        if (!isNewerAndroidRelease(installedVersionCode, installedVersionName, release)) return false
        if (release.mandatory) return true
        return release.minSupportedVersionCode > 0L && installedVersionCode < release.minSupportedVersionCode
    }
}

object AppReleaseValidator {
    private val HTTPS_URL_REGEX = Regex("^https://\\S+$", RegexOption.IGNORE_CASE)
    private val SHA256_REGEX = Regex("^[a-fA-F0-9]{64}$")
    private val ISO_DATE_REGEX = Regex("^[0-9]{4}-[0-9]{2}-[0-9]{2}$")
    private val VERSION_NAME_REGEX = Regex("^[0-9A-Za-z._+\\-]{1,40}$")

    fun isValidHttpsUrlOrEmpty(url: String): Boolean {
        val clean = url.trim()
        return clean.isEmpty() || (clean.length <= 500 && HTTPS_URL_REGEX.matches(clean))
    }

    fun isValidSha256OrEmpty(sha256: String): Boolean {
        val clean = sha256.trim()
        return clean.isEmpty() || SHA256_REGEX.matches(clean)
    }

    fun isValidIsoDateOrEmpty(date: String): Boolean {
        val clean = date.trim()
        return clean.isEmpty() || ISO_DATE_REGEX.matches(clean)
    }

    fun isValidVersionNameOrEmpty(name: String): Boolean {
        val clean = name.trim()
        return clean.isEmpty() || VERSION_NAME_REGEX.matches(clean)
    }

    fun validate(doc: AppReleaseDoc, isArabic: Boolean = true): String? {
        if (doc.published && doc.androidVersionCode <= 0L && doc.androidVersionName.isBlank()) {
            return if (isArabic) "أدخل رقم الإصدار أو رمز البناء قبل النشر" else "Provide version name or code before publishing"
        }
        if (!isValidVersionNameOrEmpty(doc.androidVersionName)) {
            return if (isArabic) "صيغة رقم إصدار أندرويد غير صالحة" else "Invalid Android version name format"
        }
        if (doc.androidVersionCode !in 0L..999_999L) {
            return if (isArabic) "رمز إصدار أندرويد يجب أن يكون بين 0 و 999999" else "Android versionCode must be 0..999999"
        }
        if (doc.minSupportedVersionCode !in 0L..999_999L) {
            return if (isArabic) "الحد الأدنى للإصدار المدعوم غير صالح" else "Minimum supported versionCode is out of range"
        }
        if (doc.androidVersionCode > 0L && doc.minSupportedVersionCode > doc.androidVersionCode) {
            return if (isArabic) "الحد الأدنى المدعوم لا يمكن أن يتجاوز أحدث إصدار" else "Min supported versionCode cannot exceed latest versionCode"
        }
        if (!isValidVersionNameOrEmpty(doc.iosLatestVersion)) {
            return if (isArabic) "صيغة إصدار iOS غير صالحة" else "Invalid iOS version format"
        }
        if (!isValidIsoDateOrEmpty(doc.releaseDate)) {
            return if (isArabic) "تاريخ الإصدار يجب أن يكون بصيغة YYYY-MM-DD" else "Release date must use YYYY-MM-DD format"
        }
        if (!isValidHttpsUrlOrEmpty(doc.androidApkUrl)) {
            return if (isArabic) "رابط APK يجب أن يبدأ بـ https:// دون مسافات" else "Android APK link must start with https://"
        }
        if (!isValidSha256OrEmpty(doc.androidApkSha256)) {
            return if (isArabic) "بصمة SHA-256 يجب أن تكون 64 حرفاً ست عشرياً" else "SHA-256 must be exactly 64 hex characters"
        }
        if (!isValidHttpsUrlOrEmpty(doc.googlePlayUrl)) {
            return if (isArabic) "رابط Google Play يجب أن يبدأ بـ https://" else "Google Play URL must start with https://"
        }
        if (!isValidHttpsUrlOrEmpty(doc.iosDirectUrl)) {
            return if (isArabic) "رابط iOS المباشر يجب أن يبدأ بـ https://" else "iOS Direct URL must start with https://"
        }
        if (!isValidHttpsUrlOrEmpty(doc.appStoreUrl)) {
            return if (isArabic) "رابط App Store يجب أن يبدأ بـ https://" else "App Store URL must start with https://"
        }
        if (doc.androidApkSizeBytes < 0L || doc.androidApkSizeBytes > 2_000_000_000L) {
            return if (isArabic) "حجم الملف خارج النطاق المسموح" else "APK file size out of range"
        }
        if (doc.published &&
            doc.androidApkUrl.isBlank() &&
            doc.googlePlayUrl.isBlank() &&
            doc.iosDirectUrl.isBlank() &&
            doc.appStoreUrl.isBlank()
        ) {
            return if (isArabic) "أضف رابط تحميل واحد على الأقل قبل النشر" else "Add at least one valid HTTPS download link before publishing"
        }
        return null
    }
}

object AppLinkResolver {
    fun isRunningOnAndroid(): Boolean =
        Build.MANUFACTURER.isNotBlank() || System.getProperty("java.vm.name")?.contains("Dalvik", ignoreCase = true) == true

    /**
     * Picks the best HTTPS link for updating on the active device platform.
     * Never returns fake or placeholder URLs.
     */
    fun resolveUpdateActionUrl(
        release: AppReleaseDoc?,
        preferStoreOnAndroid: Boolean = true,
        isAndroidDevice: Boolean = true
    ): String {
        if (release == null) return ""
        val play = release.googlePlayUrl.trim().takeIf { AppReleaseValidator.isValidHttpsUrlOrEmpty(it) }.orEmpty()
        val apk = release.androidApkUrl.trim().takeIf { AppReleaseValidator.isValidHttpsUrlOrEmpty(it) }.orEmpty()
        val appStore = release.appStoreUrl.trim().takeIf { AppReleaseValidator.isValidHttpsUrlOrEmpty(it) }.orEmpty()
        val iosDirect = release.iosDirectUrl.trim().takeIf { AppReleaseValidator.isValidHttpsUrlOrEmpty(it) }.orEmpty()

        return if (isAndroidDevice) {
            if (preferStoreOnAndroid) play.ifBlank { apk } else apk.ifBlank { play }
        } else {
            appStore.ifBlank { iosDirect }
        }
    }

    /**
     * Returns true ONLY when an APK file download + SHA-256 verification flow is appropriate
     * (Android runtime + non-blank HTTPS APK URL + not an iOS/App Store URL).
     */
    fun canDownloadAndVerifyApk(release: AppReleaseDoc?, isAndroidDevice: Boolean = true): Boolean {
        if (!isAndroidDevice || release == null) return false
        val url = release.androidApkUrl.trim()
        if (url.isBlank() || !AppReleaseValidator.isValidHttpsUrlOrEmpty(url)) return false
        val lower = url.lowercase(Locale.US)
        if (lower.contains("apps.apple.com") || lower.endsWith(".ipa") || lower.endsWith(".plist")) return false
        return true
    }

    fun resolvePrimaryShareUrl(release: AppReleaseDoc?, isAndroidDevice: Boolean = true): String {
        if (release == null) return ""
        val candidates = if (isAndroidDevice) {
            listOf(release.googlePlayUrl, release.androidApkUrl, release.appStoreUrl, release.iosDirectUrl)
        } else {
            listOf(release.appStoreUrl, release.iosDirectUrl, release.googlePlayUrl, release.androidApkUrl)
        }
        return candidates
            .map { it.trim() }
            .firstOrNull { it.isNotBlank() && AppReleaseValidator.isValidHttpsUrlOrEmpty(it) }
            .orEmpty()
    }

    fun hasAnyConfiguredLink(release: AppReleaseDoc?): Boolean =
        resolvePrimaryShareUrl(release, isAndroidDevice = true).isNotBlank()
}

object AppShareFormatter {
    const val SHARE_INVITE_AR =
        "اكتشف تطبيق نور الهجرين، رفيقك للقرآن الكريم ومواقيت الصلاة والأذكار والتلاوات والإذاعات الإسلامية. حمّله وشاركه مع من تحب، فالدال على الخير كفاعله"

    const val SHARE_INVITE_EN =
        "Discover Noor Al-Hijrain, your companion for the Holy Quran, prayer times, Azkar, recitations, and Islamic radio. Download it and share with loved ones."

    fun buildShareMessage(
        release: AppReleaseDoc?,
        isArabic: Boolean,
        includePlatformLinks: Boolean = true
    ): String {
        val base = if (isArabic) SHARE_INVITE_AR else SHARE_INVITE_EN
        if (release == null) return base

        val primary = AppLinkResolver.resolvePrimaryShareUrl(release)
        val play = release.googlePlayUrl.trim().takeIf { it.startsWith("https://", ignoreCase = true) }.orEmpty()
        val apk = release.androidApkUrl.trim().takeIf { it.startsWith("https://", ignoreCase = true) }.orEmpty()
        val appStore = release.appStoreUrl.trim().takeIf { it.startsWith("https://", ignoreCase = true) }.orEmpty()
        val iosDirect = release.iosDirectUrl.trim().takeIf { it.startsWith("https://", ignoreCase = true) }.orEmpty()

        val linkLines = buildList {
            if (includePlatformLinks) {
                val androidBest = play.ifBlank { apk }
                val iosBest = appStore.ifBlank { iosDirect }
                if (androidBest.isNotBlank() && iosBest.isNotBlank() && androidBest != iosBest) {
                    add(if (isArabic) "رابط الأندرويد: $androidBest" else "Android: $androidBest")
                    add(if (isArabic) "رابط الآيفون (iOS): $iosBest" else "iOS: $iosBest")
                } else if (primary.isNotBlank()) {
                    add(if (isArabic) "رابط التحميل: $primary" else "Download: $primary")
                }
            } else if (primary.isNotBlank()) {
                add(primary)
            }
        }
        return if (linkLines.isEmpty()) base else "$base\n\n${linkLines.joinToString("\n")}"
    }
}
