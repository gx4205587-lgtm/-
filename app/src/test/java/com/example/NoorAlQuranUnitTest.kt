package com.example

import com.example.data.AsrMadhab
import com.example.data.OfflinePrayerCalculator
import com.example.data.PrayerCalcMethod
import com.example.data.PrayerRepository
import com.example.model.AzkarCategory
import com.example.model.AzkarData
import com.example.model.toArabicDigits
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar

class NoorAlQuranUnitTest {

    private fun toMinutes(hhmm: String): Int {
        val parts = hhmm.split(":")
        return parts[0].toInt() * 60 + parts[1].toInt()
    }

    @Test
    fun qiblaBearing_riyadhAndCairoAndLondon_areAccurate() {
        val repo = PrayerRepository()
        val riyadh = repo.calculateQiblaBearing(24.7136, 46.6753)
        val cairo = repo.calculateQiblaBearing(30.0444, 31.2357)
        val london = repo.calculateQiblaBearing(51.5072, -0.1276)

        assertTrue("Riyadh Qibla should be ~244° (SW), got $riyadh", riyadh in 238f..250f)
        assertTrue("Cairo Qibla should be ~136° (SE), got $cairo", cairo in 130f..142f)
        assertTrue("London Qibla should be ~119° (ESE), got $london", london in 114f..124f)
    }

    @Test
    fun offlinePrayerTimes_strictChronologicalOrder_makkah() {
        val cal = Calendar.getInstance().apply { set(2026, Calendar.MARCH, 21) }
        val shafi = OfflinePrayerCalculator.calculate(
            latitude = 21.4225,
            longitude = 39.8262,
            cityLabelAr = "مكة المكرمة",
            cityLabelEn = "Makkah",
            method = PrayerCalcMethod.MAKKAH,
            madhab = AsrMadhab.SHAFI,
            calendar = cal,
            timeZoneHours = 3.0
        )
        val hanafi = OfflinePrayerCalculator.calculate(
            latitude = 21.4225,
            longitude = 39.8262,
            cityLabelAr = "مكة المكرمة",
            cityLabelEn = "Makkah",
            method = PrayerCalcMethod.MAKKAH,
            madhab = AsrMadhab.HANAFI,
            calendar = cal,
            timeZoneHours = 3.0
        )

        val fajr = toMinutes(shafi.fajr)
        val sunrise = toMinutes(shafi.sunrise)
        val dhuhr = toMinutes(shafi.dhuhr)
        val asrShafi = toMinutes(shafi.asr)
        val asrHanafi = toMinutes(hanafi.asr)
        val maghrib = toMinutes(shafi.maghrib)
        val isha = toMinutes(shafi.isha)

        assertTrue("Fajr < Sunrise", fajr < sunrise)
        assertTrue("Sunrise < Dhuhr", sunrise < dhuhr)
        assertTrue("Dhuhr < Asr (Shafi)", dhuhr < asrShafi)
        assertTrue("Hanafi Asr ($asrHanafi) > Shafi Asr ($asrShafi)", asrHanafi > asrShafi)
        assertTrue("Asr < Maghrib", asrHanafi < maghrib)
        assertTrue("Maghrib < Isha", maghrib < isha)
    }

    @Test
    fun arabicDigitsAndAzkarDataset_areComplete() {
        assertEquals("١١٤", 114.toArabicDigits())
        assertEquals("٦٢٣٦", 6236.toArabicDigits())
        AzkarCategory.entries.forEach { cat ->
            assertTrue("Category $cat must have authentic items", AzkarData.items.any { it.category == cat })
        }
    }
}
