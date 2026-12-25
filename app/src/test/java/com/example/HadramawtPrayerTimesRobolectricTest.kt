package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.AppPreferencesStore
import com.example.data.AsrMadhab
import com.example.data.HadramawtRegionsDatabase
import com.example.data.OfflinePrayerCalculator
import com.example.data.PrayerCalcMethod
import com.example.data.WorldCityDatabase
import com.example.model.CityDoc
import com.example.model.CityPrayerSettings
import com.example.model.CityValidator
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.util.Calendar

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class HadramawtPrayerTimesRobolectricTest {

    private fun minutes(hhmm: String): Int {
        val parts = hhmm.split(":")
        return parts[0].toInt() * 60 + parts[1].toInt()
    }

    @Test
    fun hadramawtDistricts_complete28_deduplicated_andValid() {
        assertEquals(12, HadramawtRegionsDatabase.coastalDistricts.size)
        assertEquals(16, HadramawtRegionsDatabase.valleyDesertDistricts.size)
        assertEquals(28, HadramawtRegionsDatabase.allDistricts.size)
        assertEquals(28, HadramawtRegionsDatabase.uniqueDistrictNamesAr().size)

        // Shibam must appear exactly once in official districts
        assertEquals(1, HadramawtRegionsDatabase.allDistricts.count { it.nameAr == "شبام" })

        // Missing administrative districts explicitly verified & added
        val names = HadramawtRegionsDatabase.allDistricts.map { it.nameAr }.toSet()
        assertTrue(names.contains("أرياف المكلا"))
        assertTrue(names.contains("غيل بن يمين"))
        assertTrue(names.contains("قف العوامر"))
        assertTrue(names.contains("حجر الصيعر"))

        // Zero duplicate IDs across districts + towns/villages
        val allIds = HadramawtRegionsDatabase.allRegions.map { it.id }
        assertEquals(allIds.size, allIds.toSet().size)

        // Every region passes CityValidator & uses Asia/Aden
        HadramawtRegionsDatabase.allRegions.forEach { region ->
            assertNull("Validation failed for ${region.id}", CityValidator.validate(region))
            assertEquals("YE", region.countryCode)
            assertEquals("Asia/Aden", region.timeZoneId)
            assertTrue("Missing zone on ${region.id}", region.zoneAr.isNotBlank())
            assertTrue("Missing district on ${region.id}", region.districtAr.isNotBlank())
            assertTrue("Invalid elevation on ${region.id}", region.elevationMeters >= 0.0)
        }
    }

    @Test
    fun worldCityDatabase_loadsHadramawtWithoutDuplicates_andValidatesKeyTowns() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val loaded = WorldCityDatabase.loadCities(context)
        val ids = loaded.map { it.id }
        assertEquals("Duplicate IDs found in loaded cities", ids.size, ids.toSet().size)

        val mukalla = loaded.firstOrNull { it.id == "mukalla" }
        assertNotNull(mukalla)
        assertEquals(HadramawtRegionsDatabase.ZONE_COAST_AR, mukalla!!.zoneAr)
        assertEquals("مدينة المكلا", mukalla.districtAr)

        // Confirm all Hadramawt towns/villages are present offline
        assertTrue(loaded.any { it.nameAr == "سيئون" })
        assertTrue(loaded.any { it.nameAr == "تريم" })
        assertTrue(loaded.any { it.nameAr == "العبر" })
        assertTrue(loaded.any { it.nameAr == "الخريبة" })
        assertTrue(loaded.any { it.nameAr == "عينات" })
    }

    @Test
    fun comparePrayerTimes_sixHadramawtRegions_distinctAndAstronomicallyOrdered() {
        val targetIds = listOf(
            "mukalla",
            "ye_hadramawt_seiyun",
            "ye_hadramawt_tarim",
            "ye_hadramawt_ash_shihr",
            "ye_hadramawt_al_qatn",
            "ye_hadramawt_al_abr"
        )
        val cities = targetIds.map { id -> HadramawtRegionsDatabase.allRegions.first { it.id == id } }

        val winterResults = cities.associateWith { city ->
            OfflinePrayerCalculator.calculateForCity(
                city = city,
                settings = CityPrayerSettings.forCity(city),
                year = 2026,
                month0Based = Calendar.DECEMBER,
                dayOfMonth = 16
            )
        }

        val summerResults = cities.associateWith { city ->
            OfflinePrayerCalculator.calculateForCity(
                city = city,
                settings = CityPrayerSettings.forCity(city),
                year = 2026,
                month0Based = Calendar.JUNE,
                dayOfMonth = 21
            )
        }

        println("=== HADRAMAWT PRAYER TIMES (2026-12-16, Umm al-Qura, Shafi'i, Asia/Aden UTC+3) ===")
        winterResults.forEach { (city, t) ->
            println(
                "${city.nameAr} (${city.nameEn}) [elev=${city.elevationMeters.toInt()}m, " +
                    "${city.latitude},${city.longitude}]: " +
                    "Fajr=${t.fajr} Sunrise=${t.sunrise} Dhuhr=${t.dhuhr} " +
                    "Asr=${t.asr} Maghrib=${t.maghrib} Isha=${t.isha}"
            )
            assertTrue(t.isOfflineCalculated)
            assertEquals("Asia/Aden", t.timeZoneId)
            assertEquals("UTC+3", t.utcOffsetLabel)
            assertTrue(minutes(t.fajr) < minutes(t.sunrise))
            assertTrue(minutes(t.sunrise) < minutes(t.dhuhr))
            assertTrue(minutes(t.dhuhr) < minutes(t.asr))
            assertTrue(minutes(t.asr) < minutes(t.maghrib))
            assertTrue(minutes(t.maghrib) < minutes(t.isha))
        }

        println("=== HADRAMAWT PRAYER TIMES (2026-06-21, Umm al-Qura, Shafi'i, Asia/Aden UTC+3) ===")
        summerResults.forEach { (city, t) ->
            println(
                "${city.nameAr} (${city.nameEn}): " +
                    "Fajr=${t.fajr} Sunrise=${t.sunrise} Dhuhr=${t.dhuhr} " +
                    "Asr=${t.asr} Maghrib=${t.maghrib} Isha=${t.isha}"
            )
        }

        val mukalla = winterResults.entries.first { it.key.id == "mukalla" }.value
        val ashShihr = winterResults.entries.first { it.key.id == "ye_hadramawt_ash_shihr" }.value
        val tarim = winterResults.entries.first { it.key.id == "ye_hadramawt_tarim" }.value
        val seiyun = winterResults.entries.first { it.key.id == "ye_hadramawt_seiyun" }.value
        val alQatn = winterResults.entries.first { it.key.id == "ye_hadramawt_al_qatn" }.value
        val alAbr = winterResults.entries.first { it.key.id == "ye_hadramawt_al_abr" }.value

        // Never reuse Al-Mukalla's times across Hadramawt
        assertNotEquals(mukalla.dhuhr, alAbr.dhuhr)
        assertNotEquals(mukalla.fajr, alAbr.fajr)
        assertNotEquals(mukalla.maghrib, ashShihr.maghrib)

        // Easternmost (Ash-Shihr 49.61°E) reaches solar noon earlier than Al-Mukalla (49.12°E)
        // which is earlier than Tarim (49.00°E) -> Seiyun (48.79°E) -> Al-Qatn (48.48°E) -> Al-Abr (47.23°E)
        assertTrue(minutes(ashShihr.dhuhr) < minutes(mukalla.dhuhr))
        assertTrue(minutes(mukalla.dhuhr) <= minutes(tarim.dhuhr))
        assertTrue(minutes(tarim.dhuhr) <= minutes(seiyun.dhuhr))
        assertTrue(minutes(seiyun.dhuhr) < minutes(alQatn.dhuhr))
        assertTrue(minutes(alQatn.dhuhr) < minutes(alAbr.dhuhr))
        assertTrue(minutes(ashShihr.fajr) < minutes(alAbr.fajr))
        assertTrue(minutes(ashShihr.maghrib) < minutes(alAbr.maghrib))
    }

    @Test
    fun elevationDip_adjustsSunriseAndSunsetMeasurably() {
        val cal = Calendar.getInstance(OfflinePrayerCalculator.resolveTimeZone("Asia/Aden")).apply {
            set(2026, Calendar.MARCH, 21, 12, 0, 0)
        }
        val seaLevel = OfflinePrayerCalculator.calculate(
            latitude = 15.2642,
            longitude = 48.3408,
            cityLabelAr = "دوعن",
            cityLabelEn = "Daw'an",
            method = PrayerCalcMethod.MAKKAH,
            calendar = cal,
            timeZoneHours = 3.0,
            timeZoneId = "Asia/Aden",
            elevationMeters = 0.0
        )
        val highland = OfflinePrayerCalculator.calculate(
            latitude = 15.2642,
            longitude = 48.3408,
            cityLabelAr = "دوعن",
            cityLabelEn = "Daw'an",
            method = PrayerCalcMethod.MAKKAH,
            calendar = cal,
            timeZoneHours = 3.0,
            timeZoneId = "Asia/Aden",
            elevationMeters = 1000.0
        )
        // Higher elevation sees sunrise earlier and sunset/maghrib later
        assertTrue(
            "Expected highland sunrise (${highland.sunrise}) earlier than sea level (${seaLevel.sunrise})",
            minutes(highland.sunrise) < minutes(seaLevel.sunrise)
        )
        assertTrue(
            "Expected highland maghrib (${highland.maghrib}) later than sea level (${seaLevel.maghrib})",
            minutes(highland.maghrib) > minutes(seaLevel.maghrib)
        )
    }

    @Test
    fun methodMadhabAndManualOffsets_applyAccurately() {
        val seiyun = HadramawtRegionsDatabase.allRegions.first { it.id == "ye_hadramawt_seiyun" }
        val shafi = OfflinePrayerCalculator.calculateForCity(
            city = seiyun,
            settings = CityPrayerSettings(calcMethodId = "makkah", asrMadhabId = AsrMadhab.SHAFI.id),
            year = 2026, month0Based = Calendar.DECEMBER, dayOfMonth = 16
        )
        val hanafi = OfflinePrayerCalculator.calculateForCity(
            city = seiyun,
            settings = CityPrayerSettings(calcMethodId = "makkah", asrMadhabId = AsrMadhab.HANAFI.id),
            year = 2026, month0Based = Calendar.DECEMBER, dayOfMonth = 16
        )
        assertTrue(minutes(hanafi.asr) > minutes(shafi.asr))

        val mwl = OfflinePrayerCalculator.calculateForCity(
            city = seiyun,
            settings = CityPrayerSettings(calcMethodId = "mwl", asrMadhabId = AsrMadhab.SHAFI.id),
            year = 2026, month0Based = Calendar.DECEMBER, dayOfMonth = 16
        )
        assertNotEquals(shafi.isha, mwl.isha)

        // Manual minute offsets (-30..+30)
        val adjusted = OfflinePrayerCalculator.calculateForCity(
            city = seiyun,
            settings = CityPrayerSettings(calcMethodId = "makkah", fajrOffset = 3, maghribOffset = -2),
            year = 2026, month0Based = Calendar.DECEMBER, dayOfMonth = 16
        )
        assertEquals(minutes(shafi.fajr) + 3, minutes(adjusted.fajr))
        assertEquals(minutes(shafi.maghrib) - 2, minutes(adjusted.maghrib))
    }

    @Test
    fun searchFilterGpsAndAdminDisabledToggle_workProperly() {
        // Arabic-normalized search
        val seiyunHits = HadramawtRegionsDatabase.searchHadramawt(query = "سيون")
        assertTrue(seiyunHits.any { it.nameAr == "سيئون" })

        val huraidhahHits = HadramawtRegionsDatabase.searchHadramawt(query = "حريضه")
        assertTrue(huraidhahHits.any { it.nameAr == "حريضة" })

        val dawanHits = HadramawtRegionsDatabase.searchHadramawt(query = "دوعن")
        assertTrue(dawanHits.size >= 4) // district + Al Khuraybah, Qaydun, Al Hajrayn

        // Sector filters strictly separate Coast vs Valley & Desert
        val coast = HadramawtRegionsDatabase.searchHadramawt(zoneFilterAr = HadramawtRegionsDatabase.ZONE_COAST_AR)
        val valley = HadramawtRegionsDatabase.searchHadramawt(zoneFilterAr = HadramawtRegionsDatabase.ZONE_VALLEY_DESERT_AR)
        assertTrue(coast.all { it.zoneAr == HadramawtRegionsDatabase.ZONE_COAST_AR })
        assertTrue(valley.all { it.zoneAr == HadramawtRegionsDatabase.ZONE_VALLEY_DESERT_AR })
        assertTrue(coast.none { it.id in valley.map { v -> v.id } })

        // GPS nearest lookup inside Hadramawt
        val nearTarim = WorldCityDatabase.nearestCity(HadramawtRegionsDatabase.allRegions, 16.055, 49.010)
        assertEquals("ye_hadramawt_tarim", nearTarim?.id)
        val nearAlAbr = WorldCityDatabase.nearestCity(HadramawtRegionsDatabase.allRegions, 16.140, 47.240)
        assertEquals("ye_hadramawt_al_abr", nearAlAbr?.id)

        // Admin enable/disable toggle via CityDoc
        val disabledOverride = CityDoc(
            id = "ye_hadramawt_rumah",
            nameAr = "رماه",
            nameEn = "Rumah",
            countryAr = "اليمن",
            countryEn = "Yemen",
            countryCode = "YE",
            regionAr = "حضرموت",
            regionEn = "Hadramawt",
            latitude = 17.8140,
            longitude = 51.0750,
            timeZoneId = "Asia/Aden",
            defaultMethodId = "makkah",
            zoneAr = HadramawtRegionsDatabase.ZONE_VALLEY_DESERT_AR,
            zoneEn = HadramawtRegionsDatabase.ZONE_VALLEY_DESERT_EN,
            districtAr = "رماه",
            districtEn = "Rumah",
            enabled = false
        ).toWorldCity()

        val userList = WorldCityDatabase.mergeCities(
            bundled = HadramawtRegionsDatabase.allRegions,
            remote = listOf(disabledOverride),
            includeDisabled = false
        )
        assertFalse(userList.any { it.id == "ye_hadramawt_rumah" })

        val adminList = WorldCityDatabase.mergeCities(
            bundled = HadramawtRegionsDatabase.allRegions,
            remote = listOf(disabledOverride),
            includeDisabled = true
        )
        assertTrue(adminList.any { it.id == "ye_hadramawt_rumah" && !it.enabled })
    }

    @Test
    fun preferencesStore_persistsHadramawtRegionFavoritesAndSettingsOffline() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val store = AppPreferencesStore(context)
        val tarim = HadramawtRegionsDatabase.allRegions.first { it.id == "ye_hadramawt_tarim" }
        val customSettings = CityPrayerSettings(calcMethodId = "mwl", asrMadhabId = "hanafi", fajrOffset = 2)

        store.saveWorldCity(tarim, isFallback = false)
        store.saveFavoriteCities(listOf(tarim))
        store.saveCitySettingsMap(mapOf(tarim.id to customSettings))

        val loadedLoc = store.locationFlow.first().toWorldCity()
        assertEquals("ye_hadramawt_tarim", loadedLoc.id)
        assertEquals(HadramawtRegionsDatabase.ZONE_VALLEY_DESERT_AR, loadedLoc.zoneAr)
        assertEquals("تريم", loadedLoc.districtAr)
        assertEquals(615.0, loadedLoc.elevationMeters, 0.01)

        val favs = store.favoriteCitiesFlow.first()
        assertEquals(listOf("ye_hadramawt_tarim"), favs.map { it.id })

        val savedSettings = store.citySettingsMapFlow.first()[tarim.id]
        assertNotNull(savedSettings)
        assertEquals("mwl", savedSettings!!.calcMethodId)
        assertEquals("hanafi", savedSettings.asrMadhabId)
        assertEquals(2, savedSettings.fajrOffset)
    }

    @Test
    fun all24PromptDistricts_presentAndDefaultElevationDipOffForValleys() {
        val required24 = listOf(
            "المكلا", "الشحر", "غيل باوزير", "الديس الشرقية", "الريدة وقصيعر",
            "بروم ميفع", "حجر", "يبعث", "الضليعة", "دوعن",
            "حورة ووادي العين", "حريضة", "عمد", "رخية", "القطن",
            "شبام", "سيئون", "تريم", "ساه", "العبر",
            "ثمود", "رماه", "السوم", "زمخ ومنوخ"
        )
        val allNames = HadramawtRegionsDatabase.allDistricts.map { it.nameAr }
        required24.forEach { req ->
            assertTrue("Missing district: $req", allNames.any { it.contains(req) })
        }

        // Verify Seiyun defaults to standard 0.833° horizon (matches Umm al-Qura/Aladhan without +3.5m valley shift)
        val seiyun = HadramawtRegionsDatabase.allRegions.first { it.id == "ye_hadramawt_seiyun" }
        val standardValley = OfflinePrayerCalculator.calculateForCity(
            city = seiyun,
            settings = CityPrayerSettings.forCity(seiyun), // useElevationAdjustment defaults to false
            year = 2026, month0Based = Calendar.MARCH, dayOfMonth = 21
        )
        assertFalse("Default valley calculation must not apply sea-level horizon dip", standardValley.usedElevationDip)

        val withDip = OfflinePrayerCalculator.calculateForCity(
            city = seiyun,
            settings = CityPrayerSettings.forCity(seiyun).copy(useElevationAdjustment = true),
            year = 2026, month0Based = Calendar.MARCH, dayOfMonth = 21
        )
        assertTrue(withDip.usedElevationDip)
        assertTrue("Dip should shift Seiyun sunrise earlier", minutes(withDip.sunrise) < minutes(standardValley.sunrise))
        assertTrue("Dip should shift Seiyun maghrib later", minutes(withDip.maghrib) > minutes(standardValley.maghrib))
    }

    @Test
    fun customAngles_tomorrowFajrCountdown_andFourSeasonsCheck() {
        val seiyun = HadramawtRegionsDatabase.allRegions.first { it.id == "ye_hadramawt_seiyun" }
        val defaultMakkah = OfflinePrayerCalculator.calculateForCity(
            city = seiyun,
            settings = CityPrayerSettings(calcMethodId = "makkah"),
            year = 2026, month0Based = Calendar.MARCH, dayOfMonth = 21
        )
        val customAngles = OfflinePrayerCalculator.calculateForCity(
            city = seiyun,
            settings = CityPrayerSettings(calcMethodId = "makkah", customFajrAngle = 19.5, customIshaAngle = 17.5),
            year = 2026, month0Based = Calendar.MARCH, dayOfMonth = 21
        )
        assertEquals(19.5, customAngles.effectiveFajrAngle, 0.001)
        assertEquals(17.5, customAngles.effectiveIshaAngle!!, 0.001)
        assertTrue("19.5° Fajr must be earlier than 18.5°", minutes(customAngles.fajr) < minutes(defaultMakkah.fajr))
        assertNotEquals("Custom Isha angle must override +90m", defaultMakkah.isha, customAngles.isha)

        // Verify tomorrowFajr is populated and matches next day's Fajr exactly
        val mar22 = OfflinePrayerCalculator.calculateForCity(
            city = seiyun,
            settings = CityPrayerSettings(calcMethodId = "makkah"),
            year = 2026, month0Based = Calendar.MARCH, dayOfMonth = 22
        )
        assertEquals(mar22.fajr, defaultMakkah.tomorrowFajr)

        // Countdown after Isha must target tomorrowFajr
        val afterIshaMs = Calendar.getInstance(OfflinePrayerCalculator.resolveTimeZone("Asia/Aden")).apply {
            set(2026, Calendar.MARCH, 21, 22, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
        val cd = OfflinePrayerCalculator.computeNextPrayerCountdown(defaultMakkah, afterIshaMs)
        assertEquals("fajr", cd.prayerKey)
        assertTrue(cd.isTomorrow)
        assertEquals(mar22.fajr, cd.prayerTime24)

        // Print 4-season comparison across Mukalla, Seiyun, Tarim, Al-Abr, Rumah for final audit report
        val seasons = listOf(
            Triple("2026-01-15", Calendar.JANUARY, 15),
            Triple("2026-03-21", Calendar.MARCH, 21),
            Triple("2026-06-21", Calendar.JUNE, 21),
            Triple("2026-09-22", Calendar.SEPTEMBER, 22),
            Triple("2026-12-21", Calendar.DECEMBER, 21)
        )
        val reportIds = listOf("mukalla", "ye_hadramawt_ash_shihr", "ye_hadramawt_tarim", "ye_hadramawt_seiyun", "ye_hadramawt_dawan", "ye_hadramawt_al_abr", "ye_hadramawt_rumah")
        println("=== FOUR-SEASON HADRAMAWT AUDIT (Umm al-Qura, Shafi'i, Standard 0.833°, Asia/Aden UTC+3) ===")
        seasons.forEach { (label, m, d) ->
            reportIds.forEach { id ->
                val c = HadramawtRegionsDatabase.allRegions.first { it.id == id }
                val res = OfflinePrayerCalculator.calculateForCity(c, CityPrayerSettings.forCity(c), year = 2026, month0Based = m, dayOfMonth = d)
                assertTrue(minutes(res.fajr) < minutes(res.sunrise))
                assertTrue(minutes(res.sunrise) < minutes(res.dhuhr))
                assertTrue(minutes(res.dhuhr) < minutes(res.asr))
                assertTrue(minutes(res.asr) < minutes(res.maghrib))
                assertTrue(minutes(res.maghrib) < minutes(res.isha))
                println("$label | ${c.nameEn} | F=${res.fajr} S=${res.sunrise} D=${res.dhuhr} A=${res.asr} M=${res.maghrib} I=${res.isha}")
            }
        }
    }

    @Test
    fun offline30DayCache_andAlarmStalenessCheck_workAccurately() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val store = AppPreferencesStore(context)
        val mukalla = HadramawtRegionsDatabase.allRegions.first { it.id == "mukalla" }
        val settings = CityPrayerSettings.forCity(mukalla)

        val cache = OfflinePrayerCalculator.calculateNext30Days(mukalla, settings, hijriDayOffset = 0)
        assertEquals(30, cache.days.size)
        assertTrue(cache.days.first().isToday)
        assertEquals("mukalla", cache.cityId)
        assertEquals("Asia/Aden", cache.timeZoneId)

        store.savePrayerScheduleCache(cache)
        val loaded = store.prayerScheduleCacheFlow.first()
        assertNotNull(loaded)
        assertEquals(30, loaded!!.days.size)
        assertEquals(cache.settingsSignature, loaded.settingsSignature)

        // Changing custom Fajr angle must alter signature so stale cache is rejected
        val modifiedSig = OfflinePrayerCalculator.settingsSignature(
            mukalla,
            settings.copy(customFajrAngle = 19.5),
            hijriDayOffset = 0
        )
        assertNotEquals(cache.settingsSignature, modifiedSig)

        // Verify PrayerAlarmScheduler recomputes if customFajrAngle changed
        val staleTimes = OfflinePrayerCalculator.calculateForCity(mukalla, settings)
        val updatedSettings = settings.copy(customFajrAngle = 20.0)
        val expectedUpdated = OfflinePrayerCalculator.calculateForCity(mukalla, updatedSettings)
        val plan = com.example.data.PrayerAlarmScheduler.buildSchedulePlan(
            city = mukalla,
            todayTimes = staleTimes,
            settings = updatedSettings
        )
        val fajrAlert = plan.first { it.prayerKey == "fajr" }
        if (!fajrAlert.isTomorrow) {
            assertEquals(expectedUpdated.fajr, fajrAlert.displayTime24)
        } else {
            assertEquals(expectedUpdated.tomorrowFajr, fajrAlert.displayTime24)
        }
    }
}
