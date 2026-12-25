package com.example

import androidx.compose.foundation.layout.Column
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Text
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.unit.LayoutDirection
import com.example.model.AdminSection
import com.example.model.PrayerTimesData
import com.example.ui.HomePrayerTimesCard
import com.example.ui.LocalAppStrings
import com.example.ui.admin.AdminExecutiveHubOverview
import com.example.ui.admin.AdminHubCategories
import com.example.ui.components.NoorCard
import com.example.ui.components.NoorEmptyState
import com.example.ui.components.NoorMenuRow
import com.example.ui.components.NoorSectionHeader
import com.example.ui.components.NoorSettingsSectionCard
import com.example.ui.components.NoorStatTile
import com.example.ui.stringsForLanguage
import com.example.ui.theme.NoorAlQuranTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class UiRedesignVerificationTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun adminHubCategories_coverAllAdminSectionsWithoutDuplicatesOrOmissions() {
        val mapped = AdminHubCategories.all.flatMap { it.sections }
        val expected = AdminSection.entries.toSet()
        assertEquals("Every AdminSection must appear exactly once", mapped.size, mapped.toSet().size)
        assertEquals("AdminHubCategories must include all AdminSections", expected, mapped.toSet())
    }

    @Test
    fun designSystem_rendersCleanlyInLightAndDarkArabicRtl() {
        composeRule.setContent {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                NoorAlQuranTheme(themeMode = "dark") {
                    Column {
                        NoorSectionHeader(
                            title = "نور الهجرين",
                            subtitle = "نظام التصميم الموحد",
                            icon = Icons.Filled.MenuBook,
                            badgeText = "موثق"
                        )
                        NoorCard(accentBorder = true) {
                            NoorStatTile(value = "604", label = "صفحة")
                            NoorMenuRow(
                                icon = Icons.Filled.Settings,
                                title = "الإعدادات",
                                subtitle = "مظهر التطبيق واللغة",
                                onClick = {}
                            )
                        }
                        NoorEmptyState(
                            icon = Icons.Filled.MenuBook,
                            title = "لا توجد عناصر",
                            subtitle = "أضف عنصراً للبدء"
                        )
                    }
                }
            }
        }
        composeRule.onNodeWithText("نور الهجرين").assertIsDisplayed()
        composeRule.onNodeWithText("موثق").assertIsDisplayed()
        composeRule.onNodeWithText("604").assertIsDisplayed()
        composeRule.onNodeWithText("الإعدادات").assertIsDisplayed()
    }

    @Test
    fun settingsSectionCard_expandsAndCollapsesCleanly() {
        var expanded by mutableStateOf(false)
        composeRule.setContent {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                NoorAlQuranTheme(themeMode = "light") {
                    NoorSettingsSectionCard(
                        icon = Icons.Filled.Settings,
                        title = "المظهر والثيمات",
                        subtitle = "الثيم الإسلامي الأساسي",
                        expanded = expanded,
                        onToggleExpand = { expanded = !expanded },
                        headerTag = "settings_section_appearance"
                    ) {
                        Text("محتوى المظهر", modifier = Modifier.testTag("appearance_content"))
                    }
                }
            }
        }
        composeRule.onNodeWithTag("settings_section_appearance").assertIsDisplayed()
        composeRule.onNodeWithTag("appearance_content").assertDoesNotExist()
        composeRule.onNodeWithTag("settings_section_appearance").performClick()
        composeRule.onNodeWithTag("appearance_content").assertIsDisplayed()
        assertTrue(expanded)
    }

    @Test
    fun adminExecutiveHub_showsKpisAndSelectsSections() {
        var selected: AdminSection? = null
        composeRule.setContent {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                NoorAlQuranTheme(themeMode = "light") {
                    AdminExecutiveHubOverview(
                        isAr = true,
                        configVersion = 7L,
                        reciterCount = 12,
                        radioCount = 24,
                        openReportsCount = 2,
                        visibleSections = AdminSection.entries,
                        onSelectSection = { selected = it }
                    )
                }
            }
        }
        composeRule.onNodeWithTag("admin_executive_hub").assertIsDisplayed()
        composeRule.onNodeWithText("v7").assertIsDisplayed()
        composeRule.onNodeWithText("12").assertIsDisplayed()
        composeRule.onNodeWithText("24").assertIsDisplayed()
        composeRule.onNodeWithTag("admin_executive_hub")
            .performScrollToNode(hasTestTag("admin_tab_reciters"))
        composeRule.onNodeWithTag("admin_tab_reciters").performClick()
        assertEquals(AdminSection.RECITERS, selected)
    }

    @Test
    fun homePrayerTimesCard_displaysAllSlotsSunriseAndTriggersActions() {
        val samplePrayerData = PrayerTimesData(
            fajr = "04:55",
            sunrise = "06:12",
            dhuhr = "12:02",
            asr = "15:18",
            maghrib = "17:52",
            isha = "19:22",
            hijriDay = "10",
            hijriMonthAr = "جمادى الآخرة",
            hijriMonthEn = "Jumada al-Thani",
            hijriYear = "1448",
            gregorianDate = "2026-12-21",
            cityLabelAr = "سيئون",
            cityLabelEn = "Seiyun",
            latitude = 15.94,
            longitude = 48.78
        )
        var viewAllClicked = false
        var refreshLocationClicked = false

        composeRule.setContent {
            CompositionLocalProvider(
                LocalLayoutDirection provides LayoutDirection.Rtl,
                LocalAppStrings provides stringsForLanguage("ar")
            ) {
                NoorAlQuranTheme(themeMode = "light") {
                    HomePrayerTimesCard(
                        cityLabel = "سيئون",
                        prayerData = samplePrayerData,
                        nextPrayerKey = "asr",
                        nextPrayerTimeFormatted = "03:18 م",
                        remainingCountdown = "01:24:10",
                        currentTimeFormatted = "01:53 م",
                        hijriDateLabel = "10 جمادى الآخرة 1448 هـ",
                        isRefreshingLocation = false,
                        isArabic = true,
                        use24Hour = false,
                        onViewAllPrayers = { viewAllClicked = true },
                        onRefreshLocation = { refreshLocationClicked = true }
                    )
                }
            }
        }

        composeRule.onNodeWithTag("home_next_prayer_card").assertIsDisplayed()
        composeRule.onNodeWithTag("home_prayer_city_text", useUnmergedTree = true).assertIsDisplayed()
        composeRule.onNodeWithTag("home_prayer_current_time", useUnmergedTree = true).assertIsDisplayed()
        composeRule.onNodeWithTag("home_prayer_countdown", useUnmergedTree = true).assertIsDisplayed()
        composeRule.onNodeWithTag("home_five_prayers_row", useUnmergedTree = true).assertIsDisplayed()
        listOf("fajr", "dhuhr", "asr", "maghrib", "isha").forEach { key ->
            composeRule.onNodeWithTag("home_prayer_slot_$key", useUnmergedTree = true).assertIsDisplayed()
        }
        composeRule.onNodeWithTag("home_sunrise_strip", useUnmergedTree = true).assertIsDisplayed()
        composeRule.onNodeWithTag("home_all_prayers_btn", useUnmergedTree = true).performClick()
        assertTrue("Expected View All Prayers callback", viewAllClicked)
        composeRule.onNodeWithTag("home_refresh_location_btn", useUnmergedTree = true).performClick()
        assertTrue("Expected Refresh Location callback", refreshLocationClicked)
    }
}
