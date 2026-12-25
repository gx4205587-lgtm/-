package com.example

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import com.example.data.AppPreferencesStore
import com.example.data.GuestAccountUpgradeCoordinator
import com.example.model.AdminSection
import com.example.model.AppFeatureKey
import com.example.model.AuthFormValidator
import com.example.model.BookmarkDoc
import com.example.model.FeatureAccessState
import com.example.model.FeatureEvaluationResult
import com.example.model.FeatureFlagDoc
import com.example.model.FeatureFlagEvaluator
import com.example.model.FeatureVisibility
import com.example.model.HifzReviewItem
import com.example.model.UserProfile
import com.example.ui.AuthFormMode
import com.example.ui.AuthScreen
import com.example.ui.FeatureLockedDialog
import com.example.ui.OnboardingWelcomeScreen
import com.example.ui.theme.NoorAlQuranTheme
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class AuthAndFeatureFlagsTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun all19RequestedFeaturesExistAndHaveValidKeys() {
        val keys = AppFeatureKey.entries.map { it.key }.toSet()
        assertEquals(19, keys.size)
        val required = setOf(
            "mushaf", "tafsir", "reciters_audio", "radio", "downloads",
            "favorites", "bookmarks", "hifz_tasmee", "khatmah", "personal_stats",
            "azkar", "qibla", "prayer_times", "weather", "islamic_library",
            "quran_assistant", "share_content", "account_settings", "future_features"
        )
        assertEquals(required, keys)
        assertTrue(AdminSection.FEATURE_FLAGS in AdminSection.entries)
        assertTrue(AdminSection.entries.size <= 25)
    }

    @Test
    fun evaluatorHandlesAllFiveVisibilityModesAcrossRoles() {
        val allFlags = mapOf(
            "mushaf" to FeatureFlagDoc(featureKey = "mushaf", enabled = true, visibility = FeatureVisibility.ALL.key),
            "radio" to FeatureFlagDoc(featureKey = "radio", enabled = true, visibility = FeatureVisibility.USERS_AND_GUESTS.key),
            "account_settings" to FeatureFlagDoc(
                featureKey = "account_settings",
                enabled = true,
                visibility = FeatureVisibility.REGISTERED_ONLY.key,
                lockedMessageAr = "سجّل دخولك أولاً"
            ),
            "future_features" to FeatureFlagDoc(featureKey = "future_features", enabled = true, visibility = FeatureVisibility.ADMIN_ONLY.key),
            "weather" to FeatureFlagDoc(featureKey = "weather", enabled = true, visibility = FeatureVisibility.HIDDEN.key),
            "tafsir" to FeatureFlagDoc(
                featureKey = "tafsir",
                enabled = false,
                visibility = FeatureVisibility.ALL.key,
                lockedMessageAr = "التفسير متوقف للصيانة"
            )
        )

        // ALL & USERS_AND_GUESTS
        assertEquals(FeatureAccessState.ALLOWED, FeatureFlagEvaluator.evaluate(AppFeatureKey.MUSHAF, allFlags, isGuest = true, isAdmin = false).access)
        assertEquals(FeatureAccessState.ALLOWED, FeatureFlagEvaluator.evaluate(AppFeatureKey.RADIO, allFlags, isGuest = true, isAdmin = false).access)

        // REGISTERED_ONLY
        val regForGuest = FeatureFlagEvaluator.evaluate(AppFeatureKey.ACCOUNT_SETTINGS, allFlags, isGuest = true, isAdmin = false)
        assertEquals(FeatureAccessState.LOCKED_AUTH_REQUIRED, regForGuest.access)
        assertEquals("سجّل دخولك أولاً", regForGuest.messageAr)
        assertEquals(FeatureAccessState.ALLOWED, FeatureFlagEvaluator.evaluate(AppFeatureKey.ACCOUNT_SETTINGS, allFlags, isGuest = false, isAdmin = false).access)

        // ADMIN_ONLY
        assertEquals(FeatureAccessState.HIDDEN, FeatureFlagEvaluator.evaluate(AppFeatureKey.FUTURE_FEATURES, allFlags, isGuest = true, isAdmin = false).access)
        assertEquals(FeatureAccessState.HIDDEN, FeatureFlagEvaluator.evaluate(AppFeatureKey.FUTURE_FEATURES, allFlags, isGuest = false, isAdmin = false).access)
        assertEquals(FeatureAccessState.ALLOWED, FeatureFlagEvaluator.evaluate(AppFeatureKey.FUTURE_FEATURES, allFlags, isGuest = false, isAdmin = true).access)

        // HIDDEN
        assertEquals(FeatureAccessState.HIDDEN, FeatureFlagEvaluator.evaluate(AppFeatureKey.WEATHER, allFlags, isGuest = true, isAdmin = false).access)
        assertEquals(FeatureAccessState.HIDDEN, FeatureFlagEvaluator.evaluate(AppFeatureKey.WEATHER, allFlags, isGuest = false, isAdmin = false).access)
        assertTrue(FeatureFlagEvaluator.evaluate(AppFeatureKey.WEATHER, allFlags, isGuest = false, isAdmin = true).isAllowed)

        // Disabled toggle
        val disabled = FeatureFlagEvaluator.evaluate(AppFeatureKey.TAFSIR, allFlags, isGuest = false, isAdmin = false)
        assertEquals(FeatureAccessState.LOCKED_DISABLED, disabled.access)
        assertEquals("التفسير متوقف للصيانة", disabled.messageAr)
    }

    @Test
    fun authFormValidatorChecksSignInSignUpAndReset() {
        val badSignIn = AuthFormValidator.validateSignIn("not-an-email", "123", isArabic = true)
        assertFalse(badSignIn.isValid)
        assertNotNull(badSignIn.emailError)
        assertNotNull(badSignIn.passwordError)

        val goodSignIn = AuthFormValidator.validateSignIn("user@example.com", "secret123", isArabic = true)
        assertTrue(goodSignIn.isValid)
        assertNull(goodSignIn.emailError)
        assertNull(goodSignIn.passwordError)

        val mismatchSignUp = AuthFormValidator.validateSignUp("user@example.com", "secret123", "other123", isArabic = true)
        assertFalse(mismatchSignUp.isValid)
        assertNotNull(mismatchSignUp.confirmPasswordError)

        val goodReset = AuthFormValidator.validateReset("user@example.com", isArabic = true)
        assertTrue(goodReset.isValid)
    }

    @Test
    fun guestUpgradeDeduplicatesBookmarksMergesJuzAndRetainsLocalDataOnFailure() {
        val localProfile = UserProfile(
            userId = "local_guest",
            lastSurah = 18,
            lastAyah = 10,
            lastPage = 294,
            totalPagesRead = 12,
            pagesReadToday = 4,
            streakDays = 5,
            tasbihTotal = 100,
            khatmahCompletedJuz = listOf(1L, 2L, 3L)
        )
        val cloudProfile = UserProfile(
            userId = "uid_123",
            lastSurah = 2,
            lastAyah = 25,
            lastPage = 5,
            totalPagesRead = 20,
            pagesReadToday = 2,
            streakDays = 3,
            tasbihTotal = 250,
            khatmahCompletedJuz = listOf(2L, 4L)
        )
        val localBookmarks = listOf(
            BookmarkDoc(id = "s18_a10", surahNumber = 18, ayahNumber = 10, ayahText = "إِذْ أَوَى"),
            BookmarkDoc(id = "s2_a255", surahNumber = 2, ayahNumber = 255, ayahText = "اللَّهُ لَا إِلَهَ")
        )
        val cloudBookmarks = listOf(
            BookmarkDoc(id = "s2_a255", surahNumber = 2, ayahNumber = 255, ayahText = "اللَّهُ لَا إِلَهَ")
        )
        val localHifz = listOf(
            HifzReviewItem(id = "s67_1_5", surahNumber = 67, surahNameAr = "الملك", surahNameEn = "Al-Mulk", ayahStart = 1, ayahEnd = 5, lastReviewedMs = 5000L)
        )
        val cloudHifz = listOf(
            HifzReviewItem(id = "s67_1_5", surahNumber = 67, surahNameAr = "الملك", surahNameEn = "Al-Mulk", ayahStart = 1, ayahEnd = 5, lastReviewedMs = 1000L)
        )

        val plan = GuestAccountUpgradeCoordinator.buildMergePlan(
            localProfile = localProfile,
            localUpdatedAtMs = 9000L,
            localBookmarks = localBookmarks,
            localHifzItems = localHifz,
            cloudProfile = cloudProfile,
            cloudUpdatedAtMs = 3000L,
            cloudBookmarks = cloudBookmarks,
            cloudHifzItems = cloudHifz,
            pagesBaseline = 2L,
            tasbihBaseline = 20L
        )

        assertEquals(1, plan.bookmarksToUpload.size)
        assertEquals("s18_a10", plan.bookmarksToUpload.first().id)
        assertEquals(1, plan.skippedDuplicateBookmarks)
        assertEquals(listOf(1L, 2L, 3L, 4L), plan.mergedCompletedJuz)
        assertEquals(18L, plan.winningReadingPosition.surah)
        assertEquals(30L, plan.mergedTotalPages) // 20 + (12 - 2)
        assertEquals(330L, plan.mergedTasbihTotal) // 250 + (100 - 20)
        assertEquals(5L, plan.mergedStreakDays)
        assertEquals(5000L, plan.mergedHifzItems.first().lastReviewedMs)

        // Never delete local data on failure or success
        assertTrue(GuestAccountUpgradeCoordinator.shouldRetainLocalGuestData(syncSucceeded = false, pendingFailuresCount = 2))
        assertTrue(GuestAccountUpgradeCoordinator.shouldRetainLocalGuestData(syncSucceeded = true, pendingFailuresCount = 0))
    }

    @Test
    fun preferencesStorePersistsOnboardingAndCachedFeatureFlags() = runBlocking {
        val ctx = RuntimeEnvironment.getApplication()
        val store = AppPreferencesStore(ctx)
        store.setOnboardingCompleted(true)
        assertTrue(store.onboardingCompletedFlow.first())

        val flags = mapOf(
            "khatmah" to FeatureFlagDoc(
                featureKey = "khatmah",
                enabled = true,
                visibility = FeatureVisibility.REGISTERED_ONLY.key,
                lockedMessageAr = "متاح للمسجلين"
            )
        )
        store.saveCachedFeatureFlags(flags)
        val loaded = store.cachedFeatureFlagsFlow.first()
        assertEquals("registered_only", loaded["khatmah"]?.visibility)
        assertEquals("متاح للمسجلين", loaded["khatmah"]?.lockedMessageAr)

        val devId1 = store.getOrCreateLinkedDeviceId()
        val devId2 = store.getOrCreateLinkedDeviceId()
        assertTrue(devId1.startsWith("dev_"))
        assertEquals(devId1, devId2)
    }

    @Test
    fun onboardingStepByStepAndGuestEntryWork() {
        var guestEntered = false
        var selectedLang = "ar"
        composeRule.setContent {
            NoorAlQuranTheme {
                OnboardingWelcomeScreen(
                    currentLanguage = selectedLang,
                    onLanguageSelected = { selectedLang = it },
                    onEnterAsGuest = { guestEntered = true },
                    onOpenSignIn = {}
                )
            }
        }
        composeRule.onNodeWithTag("onboarding_welcome_screen").assertIsDisplayed()
        composeRule.onNodeWithTag("onboarding_lang_en_btn").performScrollTo().performClick()
        composeRule.waitForIdle()
        assertEquals("en", selectedLang)
        // Skip straight to final entry choices
        composeRule.onNodeWithTag("onboarding_skip_btn").performClick()
        composeRule.onNodeWithTag("onboarding_enter_guest_btn").performClick()
        assertTrue(guestEntered)
    }

    @Test
    fun featureLockedDialogShowsCustomMessageAndSignInAction() {
        var signInClicked = false
        val eval = FeatureEvaluationResult(
            feature = AppFeatureKey.ACCOUNT_SETTINGS,
            access = FeatureAccessState.LOCKED_AUTH_REQUIRED,
            messageAr = "يرجى تسجيل الدخول لإدارة الحساب",
            messageEn = "Please sign in"
        )
        composeRule.setContent {
            NoorAlQuranTheme {
                FeatureLockedDialog(
                    evaluation = eval,
                    isArabic = true,
                    onSignInClick = { signInClicked = true },
                    onDismiss = {}
                )
            }
        }
        composeRule.onNodeWithTag("feature_locked_dialog").assertIsDisplayed()
        composeRule.onNodeWithTag("feature_locked_signin_btn").performClick()
        assertTrue(signInClicked)
    }

    @Test
    fun authScreenValidatesEmailAndShowsHonestNoticeWithoutFakeSuccess() {
        val prevConfig = com.example.model.BrandLogoStore.config.value
        val tmpFile = java.io.File.createTempFile("brand_logo_auth_test", ".json").apply { deleteOnExit() }
        com.example.model.BrandLogoStore.initForTest(
            tmpFile,
            prevConfig.copy(repeatCalmly = false)
        )
        try {
            var authed = false
            var backClicked = false
            composeRule.setContent {
                NoorAlQuranTheme {
                    AuthScreen(
                        onAuthSuccess = { authed = true },
                        onBack = { backClicked = true },
                        initialMode = AuthFormMode.SIGN_IN
                    )
                }
            }
            composeRule.onNodeWithTag("auth_email_input").performScrollTo().performTextInput("test@example.com")
            composeRule.onNodeWithTag("auth_password_input").performScrollTo().performTextInput("password123")
            composeRule.onNodeWithTag("auth_email_submit_btn").performScrollTo().performClick()
            composeRule.onNodeWithTag("auth_info_banner").performScrollTo().assertIsDisplayed()
            assertFalse(authed)

            composeRule.onNodeWithTag("continue_as_guest_button").performScrollTo().performClick()
            assertTrue(backClicked)
        } finally {
            com.example.model.BrandLogoStore.applyLocal(prevConfig)
        }
    }
}
