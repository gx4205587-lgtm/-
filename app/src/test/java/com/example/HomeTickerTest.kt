package com.example

import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import com.example.model.HomeTickerBundle
import com.example.model.HomeTickerConfig
import com.example.model.HomeTickerFilter
import com.example.model.HomeTickerItem
import com.example.model.HomeTickerStore
import com.example.model.TickerAudience
import com.example.model.TickerContentType
import com.example.model.TickerDisplayMode
import com.example.model.TickerLinkTarget
import com.example.ui.HomeTicker
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.io.File
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.TimeZone

@RunWith(RobolectricTestRunner::class)
class HomeTickerTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun filter_respectsEnabledFlag_schedule_audience_city_andPriority() {
        val fmt = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US).apply {
            timeZone = TimeZone.getTimeZone("UTC")
        }
        val nowMs = fmt.parse("2026-12-23 12:00")!!.time

        val items = listOf(
            HomeTickerItem(
                id = "all_high",
                textAr = "رسالة للجميع أولوية عالية",
                priority = 90,
                enabled = true,
                audienceKey = TickerAudience.ALL.key,
                startDateIso = "2026-12-20",
                endDateIso = "2026-12-30"
            ),
            HomeTickerItem(
                id = "guest_only",
                textAr = "رسالة للزوار فقط",
                priority = 80,
                enabled = true,
                audienceKey = TickerAudience.GUESTS.key
            ),
            HomeTickerItem(
                id = "reg_only",
                textAr = "رسالة للمسجلين فقط",
                priority = 85,
                enabled = true,
                audienceKey = TickerAudience.REGISTERED.key
            ),
            HomeTickerItem(
                id = "expired",
                textAr = "رسالة منتهية",
                priority = 100,
                enabled = true,
                endDateIso = "2026-12-01"
            ),
            HomeTickerItem(
                id = "city_seiyun",
                textAr = "رسالة خاصة بسيئون",
                priority = 95,
                enabled = true,
                targetCityQuery = "سيئون"
            ),
            HomeTickerItem(
                id = "season_ramadan",
                textAr = "تهنئة رمضان",
                priority = 99,
                enabled = true,
                targetSeasonKey = "ramadan"
            )
        )

        val guestBundle = HomeTickerBundle(HomeTickerConfig(enabled = true), items)
        val guestVisible = HomeTickerFilter.resolveVisibleItems(
            bundle = guestBundle,
            isGuest = true,
            activeCityNameAr = "سيئون",
            activeSeasonKey = "default",
            nowMillis = nowMs,
            timeZoneId = "UTC"
        )
        assertEquals(listOf("city_seiyun", "all_high", "guest_only"), guestVisible.map { it.id })

        val regVisible = HomeTickerFilter.resolveVisibleItems(
            bundle = guestBundle,
            isGuest = false,
            activeCityNameAr = "صنعاء",
            activeSeasonKey = "ramadan",
            nowMillis = nowMs,
            timeZoneId = "UTC"
        )
        assertEquals(listOf("season_ramadan", "all_high", "reg_only"), regVisible.map { it.id })

        val disabledBundle = HomeTickerBundle(HomeTickerConfig(enabled = false), items)
        assertTrue(HomeTickerFilter.resolveVisibleItems(disabledBundle, isGuest = false, nowMillis = nowMs).isEmpty())
    }

    @Test
    fun tickerItem_blocksUnsafeExternalLinks_andRoundTripsCacheJson() {
        val unsafe = HomeTickerItem(
            id = "bad_link",
            textAr = "اختبار رابط غير آمن",
            linkTypeKey = TickerLinkTarget.EXTERNAL_HTTPS.key,
            linkUrl = "http://insecure.example.com"
        ).normalized()
        assertNull(unsafe.safeExternalUrl())

        val safe = HomeTickerItem(
            id = "good_link",
            textAr = "اختبار رابط آمن",
            linkTypeKey = TickerLinkTarget.EXTERNAL_HTTPS.key,
            linkUrl = "https://example.com/news"
        ).normalized()
        assertEquals("https://example.com/news", safe.safeExternalUrl())

        val tmp = File.createTempFile("home_ticker_cache_test", ".json")
        tmp.deleteOnExit()
        val bundle = HomeTickerBundle(
            config = HomeTickerConfig(enabled = true, configVersion = 3L, directionKey = "rtl"),
            items = listOf(safe),
            cachedAtMs = 123456L
        )
        HomeTickerStore.initForTest(tmp, bundle)
        val loaded = HomeTickerBundle.fromJsonString(tmp.readText())
        assertEquals(3L, loaded?.config?.configVersion)
        assertEquals(1, loaded?.items?.size)
        assertEquals("https://example.com/news", loaded?.items?.first()?.linkUrl)
    }

    @Test
    fun homeTickerComposable_hidesWhenEmptyOrDisabled_andDisplaysMessageWhenActive() {
        val sample = HomeTickerItem(
            id = "m1",
            textAr = "﴿لَا يُكَلِّفُ اللَّهُ نَفْسًا إِلَّا وُسْعَهَا﴾",
            sourceRef = "سورة البقرة: 286",
            contentTypeKey = TickerContentType.QURAN_VERSE.key,
            iconKey = "menu_book"
        )
        composeRule.setContent {
            MaterialTheme {
                HomeTicker(
                    config = HomeTickerConfig(
                        enabled = true,
                        displayModeKey = TickerDisplayMode.SINGLE_FADE.key
                    ),
                    activeItems = listOf(sample),
                    isArabic = true,
                    forceRunningForPreview = true
                )
            }
        }
        composeRule.onNodeWithTag("home_ticker_bar").assertIsDisplayed()
        composeRule.onNodeWithText("﴿لَا يُكَلِّفُ اللَّهُ نَفْسًا إِلَّا وُسْعَهَا﴾ — (سورة البقرة: 286)").assertIsDisplayed()
    }

    @Test
    fun homeTickerComposable_doesNotRenderWhenDisabled() {
        composeRule.setContent {
            MaterialTheme {
                HomeTicker(
                    config = HomeTickerConfig(enabled = false),
                    activeItems = listOf(HomeTickerItem(id = "x", textAr = "مخفي")),
                    isArabic = true
                )
            }
        }
        composeRule.onNodeWithTag("home_ticker_bar").assertDoesNotExist()
    }
}
