package com.example

import com.example.data.OfflinePrayerCalculator
import com.example.data.WorldCityDatabase
import com.example.model.CityPrayerSettings
import com.example.model.CityValidator
import com.example.model.WorldCity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar

class GlobalCitiesUnitTest {

    @Test
    fun mergeCities_overridesByIdAndAppendsNew() {
        val bundled = listOf(
            WorldCity(id = "makkah", countryCode = "SA", nameAr = "مكة", nameEn = "Makkah", latitude = 21.4225, longitude = 39.8262, timeZoneId = "Asia/Riyadh"),
            WorldCity(id = "cairo", countryCode = "EG", nameAr = "القاهرة", nameEn = "Cairo", latitude = 30.0444, longitude = 31.2357, timeZoneId = "Africa/Cairo")
        )
        val remote = listOf(
            WorldCity(id = "cairo", countryCode = "EG", nameAr = "القاهرة الكبرى", nameEn = "Greater Cairo", latitude = 30.0444, longitude = 31.2357, timeZoneId = "Africa/Cairo"),
            WorldCity(id = "sa_khobar", countryCode = "SA", nameAr = "الخبر", nameEn = "Khobar", latitude = 26.2172, longitude = 50.1971, timeZoneId = "Asia/Riyadh")
        )
        val merged = WorldCityDatabase.mergeCities(bundled, remote)
        assertEquals(3, merged.size)
        assertEquals("Greater Cairo", merged.first { it.id == "cairo" }.nameEn)
        assertTrue(merged.any { it.id == "sa_khobar" })
    }

    @Test
    fun pushRecentCity_deduplicatesAndCapsAtTen() {
        var list = emptyList<WorldCity>()
        for (i in 1..12) {
            list = WorldCityDatabase.pushRecentCity(
                list,
                WorldCity(id = "c_$i", nameAr = "مدينة $i", nameEn = "City $i"),
                maxCount = 10
            )
        }
        assertEquals(10, list.size)
        assertEquals("c_12", list.first().id)
        assertEquals("c_3", list.last().id)

        // Selecting c_5 again moves it to the top without duplicating
        list = WorldCityDatabase.pushRecentCity(
            list,
            WorldCity(id = "c_5", nameAr = "مدينة 5", nameEn = "City 5"),
            maxCount = 10
        )
        assertEquals(10, list.size)
        assertEquals("c_5", list.first().id)
        assertEquals(1, list.count { it.id == "c_5" })
    }

    @Test
    fun buildSuggestions_deduplicatesNearDuplicateRemoteEntries() {
        val local = listOf(
            WorldCity(id = "london", countryCode = "GB", nameAr = "لندن", nameEn = "London", latitude = 51.5072, longitude = -0.1276, timeZoneId = "Europe/London")
        )
        val remote = listOf(
            WorldCity(id = "geo_2643743", countryCode = "GB", nameAr = "لندن", nameEn = "London", latitude = 51.5085, longitude = -0.1257, timeZoneId = "Europe/London"),
            WorldCity(id = "geo_1234", countryCode = "CA", nameAr = "لندن أونتاريو", nameEn = "London", latitude = 42.9834, longitude = -81.2330, timeZoneId = "America/Toronto")
        )
        val sug = WorldCityDatabase.buildSuggestions(local, remote, limit = 8)
        assertEquals(2, sug.size)
        assertEquals("GB", sug[0].countryCode)
        assertEquals("CA", sug[1].countryCode)
    }

    @Test
    fun cityValidator_enforcesAuthoritativeGeoFields() {
        val valid = WorldCity(
            id = "sa_khobar",
            countryCode = "SA",
            countryAr = "السعودية",
            countryEn = "Saudi Arabia",
            regionAr = "المنطقة الشرقية",
            regionEn = "Eastern Province",
            nameAr = "الخبر",
            nameEn = "Khobar",
            latitude = 26.2172,
            longitude = 50.1971,
            timeZoneId = "Asia/Riyadh",
            defaultMethodId = "makkah"
        )
        assertNull(CityValidator.validate(valid))
        assertNotNull(CityValidator.validate(valid.copy(latitude = 95.0)))
        assertNotNull(CityValidator.validate(valid.copy(longitude = -181.0)))
        assertNotNull(CityValidator.validate(valid.copy(latitude = Double.NaN)))
        assertNotNull(CityValidator.validate(valid.copy(countryCode = "SAU")))
        assertNotNull(CityValidator.validate(valid.copy(timeZoneId = "badtz")))
        assertNotNull(CityValidator.validate(valid.copy(defaultMethodId = "invalid_method")))
        assertEquals("sa_al_khobar", CityValidator.sanitizeCityId("SA", "Al Khobar!"))
    }

    @Test
    fun prayerTimes_dependStrictlyOnActualCoordinatesNotCityName() {
        val cityA = WorldCity(
            id = "same_a",
            countryCode = "SA",
            nameAr = "نفس الاسم",
            nameEn = "Same Name",
            latitude = 21.4225,
            longitude = 39.8262,
            timeZoneId = "Asia/Riyadh",
            defaultMethodId = "mwl"
        )
        val cityB = WorldCity(
            id = "same_b",
            countryCode = "GB",
            nameAr = "نفس الاسم",
            nameEn = "Same Name",
            latitude = 51.5072,
            longitude = -0.1276,
            timeZoneId = "Europe/London",
            defaultMethodId = "mwl"
        )
        val settings = CityPrayerSettings(calcMethodId = "mwl")
        val tA = OfflinePrayerCalculator.calculateForCity(cityA, settings, false, 2026, Calendar.MARCH, 20)
        val tB = OfflinePrayerCalculator.calculateForCity(cityB, settings, false, 2026, Calendar.MARCH, 20)

        assertNotEquals(tA.fajr, tB.fajr)
        assertNotEquals(tA.dhuhr, tB.dhuhr)
        assertNotEquals(tA.maghrib, tB.maghrib)
    }
}
