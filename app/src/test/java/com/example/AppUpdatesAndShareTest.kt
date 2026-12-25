package com.example

import android.content.Context
import android.content.Intent
import androidx.test.core.app.ApplicationProvider
import com.example.data.ApkUpdateHelper
import com.example.data.AppPreferencesStore
import com.example.data.AppShareActions
import com.example.model.ApkDownloadState
import com.example.model.AppLinkResolver
import com.example.model.AppReleaseDoc
import com.example.model.AppReleaseValidator
import com.example.model.AppShareFormatter
import com.example.model.ShareChannel
import com.example.model.UpdateVersionComparator
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class AppUpdatesAndShareTest {

    @Test
    fun `update comparator detects newer version and ignores unpublished or equal releases`() {
        assertTrue(UpdateVersionComparator.compareSemver("1.10.0", "1.9.9") > 0)
        assertTrue(UpdateVersionComparator.compareSemver("v2.0", "1.9.9") > 0)
        assertEquals(0, UpdateVersionComparator.compareSemver("1.2.0", "1.2"))
        assertTrue(UpdateVersionComparator.compareSemver("1.0.0", "1.0.1") < 0)

        val draftRelease = AppReleaseDoc(
            androidVersionName = "2.0",
            androidVersionCode = 2L,
            published = false
        )
        assertFalse(UpdateVersionComparator.isNewerAndroidRelease(1L, "1.0", draftRelease))

        val sameRelease = AppReleaseDoc(
            androidVersionName = "1.0",
            androidVersionCode = 1L,
            published = true
        )
        assertFalse(UpdateVersionComparator.isNewerAndroidRelease(1L, "1.0", sameRelease))

        val olderRelease = AppReleaseDoc(
            androidVersionName = "0.9",
            androidVersionCode = 1L,
            published = true
        )
        assertFalse(UpdateVersionComparator.isNewerAndroidRelease(2L, "1.1", olderRelease))

        val newerByCode = AppReleaseDoc(
            androidVersionName = "1.1",
            androidVersionCode = 2L,
            published = true
        )
        assertTrue(UpdateVersionComparator.isNewerAndroidRelease(1L, "1.0", newerByCode))

        val newerBySemverSameCode = AppReleaseDoc(
            androidVersionName = "1.10.0",
            androidVersionCode = 1L,
            published = true
        )
        assertTrue(UpdateVersionComparator.isNewerAndroidRelease(1L, "1.9.9", newerBySemverSameCode))
    }

    @Test
    fun `mandatory update triggers for explicit flag or below minSupportedVersionCode`() {
        val optionalRelease = AppReleaseDoc(
            androidVersionName = "1.2",
            androidVersionCode = 3L,
            minSupportedVersionCode = 1L,
            mandatory = false,
            published = true
        )
        assertTrue(UpdateVersionComparator.isNewerAndroidRelease(2L, "1.1", optionalRelease))
        assertFalse(UpdateVersionComparator.isMandatoryUpdateRequired(2L, "1.1", optionalRelease))

        val explicitMandatory = optionalRelease.copy(mandatory = true)
        assertTrue(UpdateVersionComparator.isMandatoryUpdateRequired(2L, "1.1", explicitMandatory))

        val forcedByMinVersion = optionalRelease.copy(minSupportedVersionCode = 3L, mandatory = false)
        assertTrue(UpdateVersionComparator.isMandatoryUpdateRequired(2L, "1.1", forcedByMinVersion))
        assertFalse(UpdateVersionComparator.isMandatoryUpdateRequired(3L, "1.2", forcedByMinVersion))

        val unpublishedMandatory = explicitMandatory.copy(published = false)
        assertFalse(UpdateVersionComparator.isMandatoryUpdateRequired(1L, "1.0", unpublishedMandatory))
    }

    @Test
    fun `platform link resolver prefers store properly and blocks APK flow on iOS or insecure urls`() {
        val multiPlatform = AppReleaseDoc(
            androidVersionName = "2.0",
            androidVersionCode = 2L,
            googlePlayUrl = "https://play.google.com/store/apps/details?id=com.example.noor",
            androidApkUrl = "https://downloads.example.org/noor-2.0.apk",
            appStoreUrl = "https://apps.apple.com/app/id123456789",
            iosDirectUrl = "https://downloads.example.org/noor-2.0.ipa",
            published = true
        )

        assertEquals(
            multiPlatform.googlePlayUrl,
            AppLinkResolver.resolveUpdateActionUrl(multiPlatform, preferStoreOnAndroid = true, isAndroidDevice = true)
        )
        assertEquals(
            multiPlatform.androidApkUrl,
            AppLinkResolver.resolveUpdateActionUrl(multiPlatform, preferStoreOnAndroid = false, isAndroidDevice = true)
        )
        assertEquals(
            multiPlatform.appStoreUrl,
            AppLinkResolver.resolveUpdateActionUrl(multiPlatform, preferStoreOnAndroid = true, isAndroidDevice = false)
        )
        assertEquals(
            multiPlatform.iosDirectUrl,
            AppLinkResolver.resolveUpdateActionUrl(multiPlatform.copy(appStoreUrl = ""), preferStoreOnAndroid = true, isAndroidDevice = false)
        )

        assertTrue(AppLinkResolver.canDownloadAndVerifyApk(multiPlatform, isAndroidDevice = true))
        assertFalse(AppLinkResolver.canDownloadAndVerifyApk(multiPlatform, isAndroidDevice = false))
        assertFalse(
            AppLinkResolver.canDownloadAndVerifyApk(
                multiPlatform.copy(androidApkUrl = "https://apps.apple.com/app/id123456789"),
                isAndroidDevice = true
            )
        )
        assertFalse(
            AppLinkResolver.canDownloadAndVerifyApk(
                multiPlatform.copy(androidApkUrl = "https://downloads.example.org/noor-2.0.ipa"),
                isAndroidDevice = true
            )
        )
        assertFalse(
            AppLinkResolver.canDownloadAndVerifyApk(
                multiPlatform.copy(androidApkUrl = "http://downloads.example.org/noor-2.0.apk"),
                isAndroidDevice = true
            )
        )
    }

    @Test
    fun `sha256 computation and verification catch mismatches and download rejects unsafe links`() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val tempFile = File.createTempFile("noor_update_test_", ".bin", context.cacheDir)
        try {
            tempFile.writeText("noor-al-hijrain-verified-payload", Charsets.UTF_8)
            val actualHash = ApkUpdateHelper.computeSha256Hex(tempFile)
            assertEquals(64, actualHash.length)
            assertTrue(ApkUpdateHelper.verifySha256(actualHash, actualHash.uppercase()))
            assertTrue(ApkUpdateHelper.verifySha256(actualHash, ""))
            assertFalse(ApkUpdateHelper.verifySha256(actualHash, "0".repeat(64)))
            assertFalse(ApkUpdateHelper.verifySha256(actualHash, "not-a-valid-sha"))
        } finally {
            tempFile.delete()
        }

        val httpRes = ApkUpdateHelper.downloadAndVerifyApk(
            context = context,
            apkUrl = "http://downloads.example.org/insecure.apk",
            expectedSha256 = "",
            onProgress = {}
        )
        assertTrue(httpRes is ApkDownloadState.Failed)

        val iosRes = ApkUpdateHelper.downloadAndVerifyApk(
            context = context,
            apkUrl = "https://downloads.example.org/app.ipa",
            expectedSha256 = "",
            onProgress = {}
        )
        assertTrue(iosRes is ApkDownloadState.Failed)

        val badShaRes = ApkUpdateHelper.downloadAndVerifyApk(
            context = context,
            apkUrl = "https://downloads.example.org/app.apk",
            expectedSha256 = "xyz",
            onProgress = {}
        )
        assertTrue(badShaRes is ApkDownloadState.Failed)
    }

    @Test
    fun `validator enforces https links iso dates sha256 format and publish requirements`() {
        val validPublished = AppReleaseDoc(
            androidVersionName = "1.2.0",
            androidVersionCode = 5L,
            minSupportedVersionCode = 2L,
            releaseDate = "2026-12-18",
            googlePlayUrl = "https://play.google.com/store/apps/details?id=com.example.noor",
            androidApkSha256 = "a".repeat(64),
            published = true
        )
        assertNull(AppReleaseValidator.validate(validPublished, isArabic = true))

        assertNotNull(AppReleaseValidator.validate(validPublished.copy(androidApkUrl = "http://bad.example.org/a.apk")))
        assertNotNull(AppReleaseValidator.validate(validPublished.copy(googlePlayUrl = "ftp://bad.example.org")))
        assertNotNull(AppReleaseValidator.validate(validPublished.copy(releaseDate = "18/12/2026")))
        assertNotNull(AppReleaseValidator.validate(validPublished.copy(androidApkSha256 = "12345")))
        assertNotNull(AppReleaseValidator.validate(validPublished.copy(minSupportedVersionCode = 9L)))
        assertNotNull(
            AppReleaseValidator.validate(
                validPublished.copy(googlePlayUrl = "", androidApkUrl = "", appStoreUrl = "", iosDirectUrl = "")
            )
        )
        assertNull(
            AppReleaseValidator.validate(
                AppReleaseDoc(published = false) // empty draft is valid
            )
        )
    }

    @Test
    fun `share formatter preserves exact arabic invite and builds channel intents`() {
        val emptyMsg = AppShareFormatter.buildShareMessage(release = null, isArabic = true)
        assertEquals(AppShareFormatter.SHARE_INVITE_AR, emptyMsg)

        val release = AppReleaseDoc(
            googlePlayUrl = "https://play.google.com/store/apps/details?id=com.example.noor",
            appStoreUrl = "https://apps.apple.com/app/id123456789",
            androidApkUrl = "http://ignored-non-https.example.org/bad.apk",
            published = true
        )
        val fullMsg = AppShareFormatter.buildShareMessage(release = release, isArabic = true)
        assertTrue(fullMsg.startsWith(AppShareFormatter.SHARE_INVITE_AR))
        assertTrue(fullMsg.contains(release.googlePlayUrl))
        assertTrue(fullMsg.contains(release.appStoreUrl))
        assertFalse(fullMsg.contains("ignored-non-https"))

        val native = AppShareActions.buildShareIntent(ShareChannel.NATIVE_SHEET, fullMsg, release.googlePlayUrl)
        assertNotNull(native)
        assertEquals(Intent.ACTION_SEND, native?.action)
        assertEquals(fullMsg, native?.getStringExtra(Intent.EXTRA_TEXT))

        val whatsapp = AppShareActions.buildShareIntent(ShareChannel.WHATSAPP, fullMsg, release.googlePlayUrl)
        assertNotNull(whatsapp)
        assertTrue(whatsapp?.data.toString().startsWith("https://wa.me/?text="))

        val telegram = AppShareActions.buildShareIntent(ShareChannel.TELEGRAM, fullMsg, release.googlePlayUrl)
        assertNotNull(telegram)
        assertTrue(telegram?.data.toString().startsWith("https://t.me/share/url"))

        val facebook = AppShareActions.buildShareIntent(ShareChannel.FACEBOOK, fullMsg, release.googlePlayUrl)
        assertNotNull(facebook)
        assertTrue(facebook?.data.toString().contains("facebook.com/sharer"))

        val sms = AppShareActions.buildShareIntent(ShareChannel.SMS, fullMsg, release.googlePlayUrl)
        assertNotNull(sms)
        assertEquals(Intent.ACTION_SENDTO, sms?.action)
        assertEquals(fullMsg, sms?.getStringExtra("sms_body"))

        assertNull(AppShareActions.buildShareIntent(ShareChannel.COPY_LINK, fullMsg, release.googlePlayUrl))
        assertNull(AppShareActions.buildShareIntent(ShareChannel.COPY_MESSAGE, fullMsg, release.googlePlayUrl))
    }

    @Test
    fun `caching release and snoozing optional update preserve existing user preferences`() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val store = AppPreferencesStore(context)

        store.saveAppLanguage("en")
        store.saveCalcMethod("egypt")

        val release = AppReleaseDoc(
            androidVersionName = "1.5.0",
            androidVersionCode = 5L,
            minSupportedVersionCode = 1L,
            releaseDate = "2026-12-18",
            featuresAr = "تحسينات جديدة",
            featuresEn = "New improvements",
            changelogAr = listOf("إصلاح مشكلة التنبيهات"),
            changelogEn = listOf("Fixed notification scheduling"),
            googlePlayUrl = "https://play.google.com/store/apps/details?id=com.example.noor",
            mandatory = false,
            published = true
        )
        store.saveCachedAppRelease(release)
        store.saveSnoozedUpdateVersionCode(5L)
        store.saveNotifiedUpdateVersionCode(5L)

        // All update metadata round-trips cleanly
        val cached = store.cachedAppReleaseFlow.first()
        assertNotNull(cached)
        assertEquals("1.5.0", cached?.androidVersionName)
        assertEquals(5L, cached?.androidVersionCode)
        assertEquals(listOf("إصلاح مشكلة التنبيهات"), cached?.changelogAr)
        assertEquals(5L, store.snoozedUpdateVersionCodeFlow.first())
        assertEquals(5L, store.notifiedUpdateVersionCodeFlow.first())

        // Existing user preferences remain completely untouched
        assertEquals("en", store.appLanguageFlow.first())
        assertEquals("egypt", store.calcMethodFlow.first())
    }
}
