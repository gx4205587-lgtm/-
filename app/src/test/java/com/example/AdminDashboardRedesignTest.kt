package com.example

import androidx.compose.foundation.layout.Column
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Save
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.unit.LayoutDirection
import com.example.model.AdminSection
import com.example.ui.admin.AdminActionButton
import com.example.ui.admin.AdminColors
import com.example.ui.admin.AdminConfirmDeleteDialog
import com.example.ui.admin.AdminExecutiveHubOverview
import com.example.ui.admin.AdminSearchFilterSortBar
import com.example.ui.admin.AdminTheme
import com.example.ui.admin.AdminUnsavedChangesBar
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class AdminDashboardRedesignTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun adminTheme_isStrictlyIsolatedFromVisitorAppColors() {
        var primaryMatch = false
        var backgroundMatch = false
        composeRule.setContent {
            AdminTheme {
                primaryMatch = MaterialTheme.colorScheme.primary == AdminColors.EmeraldPrimary
                backgroundMatch = MaterialTheme.colorScheme.background == AdminColors.Canvas
            }
        }
        composeRule.waitForIdle()
        assertTrue("Admin primary must match isolated AdminColors.EmeraldPrimary", primaryMatch)
        assertTrue("Admin canvas must match isolated AdminColors.Canvas", backgroundMatch)
    }

    @Test
    fun executiveHub_filtersStrictlyByPermissionsAndSearch() {
        var clicked: AdminSection? = null
        val allowed = listOf(AdminSection.RECITERS, AdminSection.WEATHER)

        composeRule.setContent {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                AdminTheme {
                    AdminExecutiveHubOverview(
                        isAr = true,
                        configVersion = 9L,
                        reciterCount = 14,
                        radioCount = 20,
                        openReportsCount = 3,
                        usersCount = 55,
                        downloadsCount = 120,
                        adminName = "المدير التنفيذي",
                        isBootstrapAdmin = false,
                        visibleSections = allowed,
                        onSelectSection = { clicked = it }
                    )
                }
            }
        }

        // Verify KPI values & unauthorized section is hidden
        composeRule.onNodeWithText("v9").assertIsDisplayed()
        composeRule.onNodeWithText("14").assertIsDisplayed()
        composeRule.onNodeWithText("20").assertIsDisplayed()
        composeRule.onNodeWithTag("admin_tab_users").assertDoesNotExist()

        // Search filters down to Weather
        composeRule.onNodeWithTag("admin_executive_hub")
            .performScrollToNode(hasTestTag("admin_hub_search_input"))
        composeRule.onNodeWithTag("admin_hub_search_input").performTextInput("الطقس")
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("admin_executive_hub")
            .performScrollToNode(hasTestTag("admin_tab_weather"))
        composeRule.onNodeWithTag("admin_tab_weather").performClick()
        assertEquals(AdminSection.WEATHER, clicked)
    }

    @Test
    fun adminActionButton_preventsDuplicateTapsWhileLoading() {
        var clicks = 0
        composeRule.setContent {
            AdminTheme {
                AdminActionButton(
                    text = "حفظ",
                    icon = Icons.Filled.Save,
                    isLoading = true,
                    onClick = { clicks++ }
                )
            }
        }
        composeRule.onNodeWithText("حفظ").assertIsNotEnabled()
        assertEquals(0, clicks)
    }

    @Test
    fun confirmDeleteDialog_disablesConfirmDuringProcessingAndSupportsCancel() {
        var cancelled = false
        var confirmed = false
        composeRule.setContent {
            AdminTheme {
                AdminConfirmDeleteDialog(
                    isArabic = true,
                    itemLabel = "قارئ تجريبي",
                    isProcessing = true,
                    onConfirm = { confirmed = true },
                    onDismiss = { cancelled = true }
                )
            }
        }
        composeRule.onNodeWithTag("confirm_delete_dialog_ok_btn").assertIsNotEnabled()
        composeRule.onNodeWithTag("confirm_delete_dialog_cancel_btn").assertIsNotEnabled()
        assertFalse(confirmed)
        assertFalse(cancelled)
    }

    @Test
    fun searchFilterSortAndUnsavedBar_workInteractively() {
        var discarded = false
        var saved = false
        var sortCycles = 0

        composeRule.setContent {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                AdminTheme {
                    var q by remember { mutableStateOf("") }
                    var filter by remember { mutableStateOf("all") }
                    var sortIdx by remember { mutableIntStateOf(0) }
                    Column {
                        AdminSearchFilterSortBar(
                            searchQuery = q,
                            onSearchChange = { q = it },
                            searchPlaceholder = "بحث",
                            filterOptions = listOf("all" to "الكل", "active" to "مفعّل"),
                            selectedFilter = filter,
                            onSelectFilter = { filter = it },
                            sortLabel = if (sortIdx == 0) "أ-ي" else "الأحدث",
                            onCycleSort = { sortIdx++; sortCycles++ }
                        )
                        AdminUnsavedChangesBar(
                            isAr = true,
                            hasUnsavedChanges = true,
                            isSaving = false,
                            onSave = { saved = true },
                            onDiscard = { discarded = true }
                        )
                    }
                }
            }
        }

        composeRule.onNodeWithText("مفعّل").performClick()
        composeRule.onNodeWithText("أ-ي").performClick()
        composeRule.onNodeWithText("تراجع").performClick()
        composeRule.onNodeWithText("حفظ ونشر").performClick()

        assertEquals(1, sortCycles)
        assertTrue(discarded)
        assertTrue(saved)
    }
}
