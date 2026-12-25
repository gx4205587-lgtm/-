package com.example

import com.example.model.IslamicSeasonDoc
import com.example.model.IslamicSeasonPresets
import com.example.model.IslamicSeasonResolver
import com.example.model.SeasonActivationReason
import com.example.model.UserAppearanceMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar

class IslamicSeasonsUnitTest {

    @Test
    fun builtInPresetsContainAllEighteenRequiredThemesAndMawlidDisabledByDefault() {
        val keys = IslamicSeasonPresets.builtInSeasons.map { it.seasonKey }.toSet()
        val expectedBuiltIns = setOf(
            "ramadan",
            "last_ten_ramadan",
            "laylat_al_qadr",
            "eid_fitr",
            "eid_adha",
            "hajj",
            "dhul_hijjah_10",
            "arafah",
            "muharram",
            "mawlid",
            "friday",
            "spring",
            "summer",
            "autumn",
            "winter",
            "night_serenity",
            "calm_reading"
        )
        assertTrue("Missing built-in themes: ${expectedBuiltIns - keys}", keys.containsAll(expectedBuiltIns))
        assertTrue(IslamicSeasonPresets.allPresets.size >= 25)
        assertEquals(IslamicSeasonPresets.KEY_DEFAULT, IslamicSeasonPresets.defaultSeason.seasonKey)

        // Mawlid must be disabled by default and never auto-activate unless explicitly enabled
        val mawlid = IslamicSeasonPresets.builtInSeasons.first { it.seasonKey == "mawlid" }
        assertFalse(mawlid.enabled)

        val onMawlidDate = IslamicSeasonResolver.resolve(
            remoteSeasons = emptyList(),
            seasonMode = "auto",
            manualSeasonKey = "",
            todayIso = "2027-08-14",
            dayOfWeek = Calendar.SATURDAY
        )
        assertEquals(IslamicSeasonPresets.KEY_DEFAULT, onMawlidDate.season.seasonKey)

        val whenAdminEnablesMawlid = IslamicSeasonResolver.resolve(
            remoteSeasons = listOf(mawlid.copy(enabled = true)),
            seasonMode = "auto",
            manualSeasonKey = "",
            todayIso = "2027-08-14",
            dayOfWeek = Calendar.SATURDAY
        )
        assertEquals("mawlid", whenAdminEnablesMawlid.season.seasonKey)
    }

    @Test
    fun manualOverrideBeatsScheduledSeasonAndDefaultModeForcesDefault() {
        val manual = IslamicSeasonResolver.resolve(
            remoteSeasons = emptyList(),
            seasonMode = "manual",
            manualSeasonKey = "eid_fitr",
            todayIso = "2027-02-15", // inside Ramadan window
            dayOfWeek = Calendar.FRIDAY
        )
        assertEquals("eid_fitr", manual.season.seasonKey)
        assertEquals(SeasonActivationReason.MANUAL_OVERRIDE, manual.reason)

        val forcedDefault = IslamicSeasonResolver.resolve(
            remoteSeasons = emptyList(),
            seasonMode = "default",
            manualSeasonKey = "ramadan",
            todayIso = "2027-02-15",
            dayOfWeek = Calendar.FRIDAY
        )
        assertEquals(IslamicSeasonPresets.KEY_DEFAULT, forcedDefault.season.seasonKey)
        assertEquals(SeasonActivationReason.DEFAULT_FALLBACK, forcedDefault.reason)
    }

    @Test
    fun userManualThemePinCannotBeOverwrittenByAutoSchedulerOrAdminManualOverride() {
        val userPinned = IslamicSeasonResolver.resolve(
            remoteSeasons = emptyList(),
            seasonMode = "manual",
            manualSeasonKey = "eid_adha",
            todayIso = "2027-02-15", // inside Ramadan window
            dayOfWeek = Calendar.FRIDAY,
            userAppearanceMode = UserAppearanceMode.MANUAL_THEME,
            userManualSeasonKey = "calm_reading"
        )
        assertEquals("calm_reading", userPinned.season.seasonKey)
        assertEquals(SeasonActivationReason.USER_MANUAL_OVERRIDE, userPinned.reason)

        // Switching user back to AUTO_SEASONAL restores auto/admin control
        val backToAuto = IslamicSeasonResolver.resolve(
            remoteSeasons = emptyList(),
            seasonMode = "auto",
            manualSeasonKey = "",
            todayIso = "2027-02-15",
            dayOfWeek = Calendar.SATURDAY,
            userAppearanceMode = UserAppearanceMode.AUTO_SEASONAL,
            userManualSeasonKey = "calm_reading"
        )
        assertEquals("ramadan", backToAuto.season.seasonKey)
    }

    @Test
    fun priorityConflictResolutionPrefersArafahOverDhulHijjahAndHajj() {
        val resolved = IslamicSeasonResolver.resolve(
            remoteSeasons = emptyList(),
            seasonMode = "auto",
            manualSeasonKey = "",
            todayIso = "2027-05-15", // matches arafah (110), dhul_hijjah_10 (85), hajj (80)
            dayOfWeek = Calendar.SATURDAY
        )
        assertEquals("arafah", resolved.season.seasonKey)
        assertEquals(SeasonActivationReason.SCHEDULED, resolved.reason)
    }

    @Test
    fun tieBreakerPrefersNarrowerDateSpanAndDatedOverWeeklyFriday() {
        val longEvent = IslamicSeasonDoc(
            seasonKey = "long_event",
            nameEn = "Long",
            enabled = true,
            priority = 70L,
            startDate = "2027-04-01",
            endDate = "2027-04-30"
        )
        val shortEvent = IslamicSeasonDoc(
            seasonKey = "short_event",
            nameEn = "Short",
            enabled = true,
            priority = 70L,
            startDate = "2027-04-10",
            endDate = "2027-04-12"
        )
        val fridayEqualPriority = IslamicSeasonPresets.builtInSeasons
            .first { it.seasonKey == "friday" }
            .copy(priority = 70L)

        val resolved = IslamicSeasonResolver.resolve(
            remoteSeasons = listOf(longEvent, shortEvent, fridayEqualPriority),
            seasonMode = "auto",
            manualSeasonKey = "",
            todayIso = "2027-04-11",
            dayOfWeek = Calendar.FRIDAY
        )
        assertEquals("short_event", resolved.season.seasonKey)
        assertEquals(SeasonActivationReason.SCHEDULED, resolved.reason)
    }

    @Test
    fun hijriMatchingAndOvernightTimeWindowsWorkWithHijriOffset() {
        val nightQiyam = IslamicSeasonDoc(
            seasonKey = "night_qiyam_custom",
            nameEn = "Night Qiyam",
            enabled = true,
            priority = 130L,
            seasonDateType = "hijri",
            hijriMonth = 9L,
            hijriStartDay = 21L,
            hijriEndDay = 29L,
            startTime = "22:00",
            endTime = "04:30"
        )

        // Active at 23:30 on 21 Ramadan
        val lateNight = IslamicSeasonResolver.resolve(
            remoteSeasons = listOf(nightQiyam),
            seasonMode = "auto",
            manualSeasonKey = "",
            todayIso = "2027-02-28",
            dayOfWeek = Calendar.SUNDAY,
            nowTimeHHmm = "23:30",
            hijriMonthOverride = 9,
            hijriDayOverride = 21
        )
        assertEquals("night_qiyam_custom", lateNight.season.seasonKey)

        // Active before dawn at 03:15
        val preDawn = IslamicSeasonResolver.resolve(
            remoteSeasons = listOf(nightQiyam),
            seasonMode = "auto",
            manualSeasonKey = "",
            todayIso = "2027-03-01",
            dayOfWeek = Calendar.MONDAY,
            nowTimeHHmm = "03:15",
            hijriMonthOverride = 9,
            hijriDayOverride = 22
        )
        assertEquals("night_qiyam_custom", preDawn.season.seasonKey)

        // Inactive at 13:00 noon -> falls back to built-in last_ten_ramadan or ramadan
        val midday = IslamicSeasonResolver.resolve(
            remoteSeasons = listOf(nightQiyam),
            seasonMode = "auto",
            manualSeasonKey = "",
            todayIso = "2027-02-28",
            dayOfWeek = Calendar.SUNDAY,
            nowTimeHHmm = "13:00",
            hijriMonthOverride = 9,
            hijriDayOverride = 22
        )
        assertFalse(midday.season.seasonKey == "night_qiyam_custom")
    }

    @Test
    fun autoRevertsToDefaultAfterSeasonEndDate() {
        val during = IslamicSeasonResolver.resolve(
            remoteSeasons = emptyList(),
            seasonMode = "auto",
            manualSeasonKey = "",
            todayIso = "2027-03-12", // last day of Eid Al-Fitr
            dayOfWeek = Calendar.SATURDAY
        )
        assertEquals("eid_fitr", during.season.seasonKey)

        val after = IslamicSeasonResolver.resolve(
            remoteSeasons = emptyList(),
            seasonMode = "auto",
            manualSeasonKey = "",
            todayIso = "2027-03-13", // day after Eid Al-Fitr ends
            dayOfWeek = Calendar.SATURDAY
        )
        assertEquals(IslamicSeasonPresets.KEY_DEFAULT, after.season.seasonKey)
        assertEquals(SeasonActivationReason.DEFAULT_FALLBACK, after.reason)
    }

    @Test
    fun weeklyFridayActivatesWhenNoHigherPrioritySeasonMatchesAndRespectsDisabledFlag() {
        val onFriday = IslamicSeasonResolver.resolve(
            remoteSeasons = emptyList(),
            seasonMode = "auto",
            manualSeasonKey = "",
            todayIso = "2027-06-18",
            dayOfWeek = Calendar.FRIDAY
        )
        assertEquals("friday", onFriday.season.seasonKey)
        assertEquals(SeasonActivationReason.WEEKLY_FRIDAY, onFriday.reason)

        val disabledFriday = IslamicSeasonPresets.builtInSeasons
            .first { it.seasonKey == "friday" }
            .copy(enabled = false)
        val afterDisable = IslamicSeasonResolver.resolve(
            remoteSeasons = listOf(disabledFriday),
            seasonMode = "auto",
            manualSeasonKey = "",
            todayIso = "2027-06-18",
            dayOfWeek = Calendar.FRIDAY
        )
        assertEquals(IslamicSeasonPresets.KEY_DEFAULT, afterDisable.season.seasonKey)
    }

    @Test
    fun customSeasonOverridesContrastValidationConflictsAndSanitizationWork() {
        val custom = IslamicSeasonDoc(
            seasonKey = "my_custom_ramadan_night",
            nameAr = "ليلة مخصصة",
            nameEn = "Custom Night",
            enabled = true,
            priority = 120L,
            startDate = "2027-03-04",
            endDate = "2027-03-06",
            primaryHex = "#1A1F4D",
            secondaryHex = "#F5D061"
        )
        val resolved = IslamicSeasonResolver.resolve(
            remoteSeasons = listOf(custom),
            seasonMode = "auto",
            manualSeasonKey = "",
            todayIso = "2027-03-05",
            dayOfWeek = Calendar.FRIDAY
        )
        assertEquals("my_custom_ramadan_night", resolved.season.seasonKey)
        assertFalse(resolved.isBuiltIn)

        // Contrast & sanitization checks
        val lowContrast = custom.copy(
            textPrimaryLightHex = "#FAFAFA",
            backgroundLightHex = "#FFFFFF",
            primaryHex = "bad_hex",
            bannerImageUrl = "http://insecure.example.com/bg.png"
        )
        val report = IslamicSeasonResolver.validateThemeReadability(lowContrast)
        assertFalse(report.isValid)
        assertTrue(report.warningsEn.isNotEmpty())

        val sanitized = IslamicSeasonResolver.sanitizeSeasonForUi(lowContrast)
        assertEquals(IslamicSeasonPresets.defaultSeason.primaryHex, sanitized.primaryHex)
        assertEquals("", sanitized.bannerImageUrl)

        // Conflict detection checks
        val conflicts = IslamicSeasonResolver.detectScheduleConflicts(
            custom,
            IslamicSeasonPresets.builtInSeasons
        )
        assertTrue(conflicts.any { it.seasonKey == "ramadan" })

        assertTrue(IslamicSeasonResolver.isValidHexColor("#0B6E4F"))
        assertFalse(IslamicSeasonResolver.isValidHexColor("0B6E4F"))
        assertFalse(IslamicSeasonResolver.isValidHexColor("#GGG000"))

        assertTrue(IslamicSeasonResolver.isValidIsoDateOrEmpty(""))
        assertTrue(IslamicSeasonResolver.isValidIsoDateOrEmpty("2027-02-08"))
        assertFalse(IslamicSeasonResolver.isValidIsoDateOrEmpty("08-02-2027"))

        assertTrue(IslamicSeasonResolver.isValidTimeOrEmpty("23:59"))
        assertFalse(IslamicSeasonResolver.isValidTimeOrEmpty("25:00"))

        assertEquals("ramadan_special_2027", IslamicSeasonResolver.sanitizeSeasonKey("  Ramadan Special! 2027  "))
    }
}
