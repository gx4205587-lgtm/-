package com.example

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import com.example.data.firestoreUserErrorMessage
import com.example.model.AdminMemberDoc
import com.example.model.AdminSection
import com.example.model.RadioCatalogValidator
import com.example.model.RadioCategory
import com.example.model.RadioEpisodeDoc
import com.example.model.RadioStationDoc
import com.example.ui.AppStrings
import com.example.ui.LocalAppStrings
import com.example.ui.admin.AdminButtonAuditReportSection
import com.example.ui.admin.AdminConfirmDeleteDialog
import com.example.ui.admin.ButtonAuditCatalog
import com.example.ui.admin.ButtonAuditStatus
import com.google.firebase.firestore.FirebaseFirestoreException
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ButtonAndAdminAuditTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `firestoreUserErrorMessage translates all key failure modes into clear Arabic`() {
        val permDenied = FirebaseFirestoreException("denied", FirebaseFirestoreException.Code.PERMISSION_DENIED)
        val permMsg = firestoreUserErrorMessage(permDenied, isArabic = true)
        assertTrue(permMsg.contains("صلاحية"))

        val unauth = FirebaseFirestoreException("unauth", FirebaseFirestoreException.Code.UNAUTHENTICATED)
        val unauthMsg = firestoreUserErrorMessage(unauth, isArabic = true)
        assertTrue(unauthMsg.contains("جلسة"))

        val offline = FirebaseFirestoreException("offline", FirebaseFirestoreException.Code.UNAVAILABLE)
        val offlineMsg = firestoreUserErrorMessage(offline, isArabic = true)
        assertTrue(offlineMsg.contains("إنترنت") || offlineMsg.contains("الخادم"))

        val timeout = FirebaseFirestoreException("timeout", FirebaseFirestoreException.Code.DEADLINE_EXCEEDED)
        val timeoutMsg = firestoreUserErrorMessage(timeout, isArabic = true)
        assertTrue(timeoutMsg.contains("مهلة"))

        val notFound = FirebaseFirestoreException("missing", FirebaseFirestoreException.Code.NOT_FOUND)
        val notFoundMsg = firestoreUserErrorMessage(notFound, isArabic = true)
        assertTrue(notFoundMsg.contains("غير موجود"))

        val invalidArg = FirebaseFirestoreException("invalid", FirebaseFirestoreException.Code.INVALID_ARGUMENT)
        val invalidMsg = firestoreUserErrorMessage(invalidArg, isArabic = true)
        assertTrue(invalidMsg.contains("غير صالحة"))

        val validation = IllegalArgumentException("يجب أن يبدأ رابط الخادم الوسيط بـ https://")
        assertEquals("يجب أن يبدأ رابط الخادم الوسيط بـ https://", firestoreUserErrorMessage(validation, isArabic = true))

        val expiredSessionState = IllegalStateException("User must be signed in")
        assertTrue(firestoreUserErrorMessage(expiredSessionState, isArabic = true).contains("جلسة"))
    }

    @Test
    fun `admin sections fit within firestore rules cap and include audit report`() {
        val allSections = AdminSection.entries
        assertTrue("Expected <= 25 sections matching firestore.rules, got ${allSections.size}", allSections.size <= 25)
        assertTrue(allSections.contains(AdminSection.AUDIT_REPORT))
        assertEquals("audit_report", AdminSection.AUDIT_REPORT.key)
        assertEquals(allSections.size, AdminSection.ALL_KEYS.size)

        val member = AdminMemberDoc(
            id = "mod_1",
            email = "mod@example.com",
            permissions = AdminSection.ALL_KEYS.toList(),
            enabled = true
        )
        assertTrue(member.canAccess(AdminSection.AUDIT_REPORT, isBootstrapAdmin = false))
        assertTrue(member.canAccess(AdminSection.APP_UPDATES, isBootstrapAdmin = false))
        assertFalse(member.copy(enabled = false).canAccess(AdminSection.AUDIT_REPORT, isBootstrapAdmin = false))
    }

    @Test
    fun `radio validator rejects insecure http links and blank titles`() {
        val invalidStation = RadioStationDoc(
            id = "st1",
            nameAr = "إذاعة",
            nameEn = "Radio",
            category = RadioCategory.QURAN.key,
            liveStreamUrl = "http://insecure.example.com/stream.mp3"
        )
        assertFalse(RadioCatalogValidator.isValidStation(invalidStation))

        val blankStation = RadioStationDoc(id = "st2", nameAr = "", nameEn = "")
        assertFalse(RadioCatalogValidator.isValidStation(blankStation))

        val validStation = RadioStationDoc(
            id = "st3",
            nameAr = "إذاعة القرآن",
            nameEn = "Quran Radio",
            category = RadioCategory.QURAN.key,
            liveStreamUrl = "https://stream.example.com/quran.mp3"
        )
        assertTrue(RadioCatalogValidator.isValidStation(validStation))

        val invalidEp = RadioEpisodeDoc(
            id = "ep1",
            stationId = "st3",
            titleAr = "حلقة",
            titleEn = "Episode",
            audioUrl = "http://insecure.example.com/ep.mp3"
        )
        assertFalse(RadioCatalogValidator.isValidEpisode(invalidEp))
    }

    @Test
    fun `audit report catalog has unique ids and complete metadata`() {
        val entries = ButtonAuditCatalog.entries
        assertTrue(entries.isNotEmpty())
        assertEquals(entries.size, entries.map { it.id }.toSet().size)
        assertTrue(entries.any { it.status == ButtonAuditStatus.FIXED })
        assertTrue(entries.any { it.status == ButtonAuditStatus.WORKING })
        assertTrue(entries.any { it.status == ButtonAuditStatus.NEEDS_CONFIG })
        entries.forEach { e ->
            assertTrue(e.pageAr.isNotBlank())
            assertTrue(e.buttonAr.isNotBlank())
            assertTrue(e.functionAr.isNotBlank())
            assertTrue(e.fixAr.isNotBlank())
            assertTrue(e.testResultAr.isNotBlank())
        }
    }

    @Test
    fun `confirm delete dialog cancel does not delete and confirm invokes callback once`() {
        var confirmCount = 0
        var dismissCount = 0
        composeRule.setContent {
            MaterialTheme {
                AdminConfirmDeleteDialog(
                    isArabic = true,
                    itemLabel = "قارئ تجريبي",
                    onConfirm = { confirmCount++ },
                    onDismiss = { dismissCount++ }
                )
            }
        }
        composeRule.onNodeWithText("تأكيد الحذف").assertIsDisplayed()
        composeRule.onNodeWithTag("confirm_delete_dialog_cancel_btn").performClick()
        composeRule.waitForIdle()
        assertEquals(0, confirmCount)
        assertEquals(1, dismissCount)

        composeRule.onNodeWithTag("confirm_delete_dialog_ok_btn").performClick()
        composeRule.waitForIdle()
        assertEquals(1, confirmCount)
    }

    @Test
    fun `admin audit report filters by status and search query accurately`() {
        composeRule.setContent {
            MaterialTheme {
                CompositionLocalProvider(LocalAppStrings provides com.example.ui.ArabicStrings) {
                    AdminButtonAuditReportSection()
                }
            }
        }
        composeRule.onNodeWithTag("admin_audit_report_screen").assertIsDisplayed()
        composeRule.onNodeWithTag("audit_item_reciter_save_update").assertIsDisplayed()

        // Filter to NEEDS_CONFIG — fixed reciter item disappears, weather proxy appears
        composeRule.onNodeWithTag("audit_filter_needs_config").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("audit_item_weather_proxy_external").assertIsDisplayed()
        composeRule.onNodeWithTag("audit_item_reciter_save_update").assertDoesNotExist()

        // Reset filter & test non-matching search shows empty message
        composeRule.onNodeWithTag("audit_filter_all").performClick()
        composeRule.onNodeWithTag("audit_report_search_input").performTextInput("zzz_no_match_999")
        composeRule.waitForIdle()
        composeRule.onNodeWithText("لا توجد عناصر مطابقة للبحث أو التصنيف المحدد.").assertIsDisplayed()
    }
}
