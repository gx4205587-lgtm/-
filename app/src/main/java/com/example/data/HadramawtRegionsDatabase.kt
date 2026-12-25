package com.example.data

import com.example.model.WorldCity

/**
 * Offline administrative database of Hadramawt Governorate (محافظة حضرموت), Yemen.
 *
 * Includes all 28 official districts (deduplicated; شبام appears exactly once):
 * - ساحل حضرموت (Coastal Hadramawt): 12 districts
 * - وادي وصحراء حضرموت (Valley & Desert Hadramawt): 16 districts
 *
 * Plus well-known towns and villages linked to their parent district and sector.
 * Each region uses its own coordinates, approximate elevation above sea level (meters),
 * and Asia/Aden (UTC+3) timezone.
 */
object HadramawtRegionsDatabase {

    const val COUNTRY_CODE_YE = "YE"
    const val COUNTRY_AR = "اليمن"
    const val COUNTRY_EN = "Yemen"
    const val GOVERNORATE_AR = "حضرموت"
    const val GOVERNORATE_EN = "Hadramawt"
    const val TIME_ZONE_ID = "Asia/Aden"
    const val DEFAULT_METHOD_ID = "makkah"

    const val ZONE_COAST_AR = "ساحل حضرموت"
    const val ZONE_COAST_EN = "Hadramawt Coast"
    const val ZONE_VALLEY_DESERT_AR = "وادي وصحراء حضرموت"
    const val ZONE_VALLEY_DESERT_EN = "Hadramawt Valley & Desert"

    private fun entry(
        id: String,
        nameAr: String,
        nameEn: String,
        lat: Double,
        lng: Double,
        elevationMeters: Double,
        zoneAr: String,
        zoneEn: String,
        districtAr: String,
        districtEn: String
    ): WorldCity = WorldCity(
        id = id,
        countryCode = COUNTRY_CODE_YE,
        countryAr = COUNTRY_AR,
        countryEn = COUNTRY_EN,
        regionAr = GOVERNORATE_AR,
        regionEn = GOVERNORATE_EN,
        nameAr = nameAr,
        nameEn = nameEn,
        latitude = lat,
        longitude = lng,
        timeZoneId = TIME_ZONE_ID,
        defaultMethodId = DEFAULT_METHOD_ID,
        elevationMeters = elevationMeters,
        zoneAr = zoneAr,
        zoneEn = zoneEn,
        districtAr = districtAr,
        districtEn = districtEn,
        enabled = true
    )

    /** 12 official districts of Coastal Hadramawt (ساحل حضرموت). */
    val coastalDistricts: List<WorldCity> = listOf(
        entry(
            id = "mukalla",
            nameAr = "مدينة المكلا",
            nameEn = "Al Mukalla",
            lat = 14.5425, lng = 49.1242, elevationMeters = 10.0,
            zoneAr = ZONE_COAST_AR, zoneEn = ZONE_COAST_EN,
            districtAr = "مدينة المكلا", districtEn = "Al Mukalla City"
        ),
        entry(
            id = "ye_hadramawt_mukalla_rural",
            nameAr = "أرياف المكلا",
            nameEn = "Al Mukalla Rural",
            lat = 14.6600, lng = 49.0400, elevationMeters = 150.0,
            zoneAr = ZONE_COAST_AR, zoneEn = ZONE_COAST_EN,
            districtAr = "أرياف المكلا", districtEn = "Al Mukalla Rural"
        ),
        entry(
            id = "ye_hadramawt_ash_shihr",
            nameAr = "الشحر",
            nameEn = "Ash Shihr",
            lat = 14.7608, lng = 49.6069, elevationMeters = 10.0,
            zoneAr = ZONE_COAST_AR, zoneEn = ZONE_COAST_EN,
            districtAr = "الشحر", districtEn = "Ash Shihr"
        ),
        entry(
            id = "ye_hadramawt_ghayl_ba_wazir",
            nameAr = "غيل باوزير",
            nameEn = "Ghayl Ba Wazir",
            lat = 14.7731, lng = 49.3805, elevationMeters = 80.0,
            zoneAr = ZONE_COAST_AR, zoneEn = ZONE_COAST_EN,
            districtAr = "غيل باوزير", districtEn = "Ghayl Ba Wazir"
        ),
        entry(
            id = "ye_hadramawt_brom_mayfa",
            nameAr = "بروم ميفع",
            nameEn = "Brom Mayfa",
            lat = 14.3423, lng = 48.7281, elevationMeters = 15.0,
            zoneAr = ZONE_COAST_AR, zoneEn = ZONE_COAST_EN,
            districtAr = "بروم ميفع", districtEn = "Brom Mayfa"
        ),
        entry(
            id = "ye_hadramawt_raydah_qusayar",
            nameAr = "الريدة وقصيعر",
            nameEn = "Ar Raydah wa Qusayar",
            lat = 15.0500, lng = 50.3300, elevationMeters = 15.0,
            zoneAr = ZONE_COAST_AR, zoneEn = ZONE_COAST_EN,
            districtAr = "الريدة وقصيعر", districtEn = "Ar Raydah wa Qusayar"
        ),
        entry(
            id = "ye_hadramawt_ad_dis",
            nameAr = "الديس الشرقية",
            nameEn = "Ad Dis ash Sharqiyah",
            lat = 14.9084, lng = 49.9485, elevationMeters = 15.0,
            zoneAr = ZONE_COAST_AR, zoneEn = ZONE_COAST_EN,
            districtAr = "الديس الشرقية", districtEn = "Ad Dis ash Sharqiyah"
        ),
        entry(
            id = "ye_hadramawt_ghayl_bin_yamin",
            nameAr = "غيل بن يمين",
            nameEn = "Ghayl Bin Yamin",
            lat = 15.2300, lng = 49.2800, elevationMeters = 700.0,
            zoneAr = ZONE_COAST_AR, zoneEn = ZONE_COAST_EN,
            districtAr = "غيل بن يمين", districtEn = "Ghayl Bin Yamin"
        ),
        entry(
            id = "ye_hadramawt_hajr",
            nameAr = "حجر",
            nameEn = "Hajr",
            lat = 14.4833, lng = 48.4167, elevationMeters = 350.0,
            zoneAr = ZONE_COAST_AR, zoneEn = ZONE_COAST_EN,
            districtAr = "حجر", districtEn = "Hajr"
        ),
        entry(
            id = "ye_hadramawt_dawan",
            nameAr = "دوعن",
            nameEn = "Daw'an",
            lat = 15.2642, lng = 48.3408, elevationMeters = 950.0,
            zoneAr = ZONE_COAST_AR, zoneEn = ZONE_COAST_EN,
            districtAr = "دوعن", districtEn = "Daw'an"
        ),
        entry(
            id = "ye_hadramawt_yabuth",
            nameAr = "يبعث",
            nameEn = "Yabuth",
            lat = 14.7180, lng = 47.7350, elevationMeters = 850.0,
            zoneAr = ZONE_COAST_AR, zoneEn = ZONE_COAST_EN,
            districtAr = "يبعث", districtEn = "Yabuth"
        ),
        entry(
            id = "ye_hadramawt_adh_dhliaah",
            nameAr = "الضليعة",
            nameEn = "Adh Dhlia'ah",
            lat = 15.0130, lng = 47.8970, elevationMeters = 900.0,
            zoneAr = ZONE_COAST_AR, zoneEn = ZONE_COAST_EN,
            districtAr = "الضليعة", districtEn = "Adh Dhlia'ah"
        )
    )

    /** 16 official districts of Valley & Desert Hadramawt (وادي وصحراء حضرموت). */
    val valleyDesertDistricts: List<WorldCity> = listOf(
        entry(
            id = "ye_hadramawt_seiyun",
            nameAr = "سيئون",
            nameEn = "Seiyun",
            lat = 15.9432, lng = 48.7873, elevationMeters = 675.0,
            zoneAr = ZONE_VALLEY_DESERT_AR, zoneEn = ZONE_VALLEY_DESERT_EN,
            districtAr = "سيئون", districtEn = "Seiyun"
        ),
        entry(
            id = "ye_hadramawt_tarim",
            nameAr = "تريم",
            nameEn = "Tarim",
            lat = 16.0529, lng = 49.0047, elevationMeters = 615.0,
            zoneAr = ZONE_VALLEY_DESERT_AR, zoneEn = ZONE_VALLEY_DESERT_EN,
            districtAr = "تريم", districtEn = "Tarim"
        ),
        entry(
            id = "ye_hadramawt_shibam",
            nameAr = "شبام",
            nameEn = "Shibam",
            lat = 15.9269, lng = 48.6261, elevationMeters = 680.0,
            zoneAr = ZONE_VALLEY_DESERT_AR, zoneEn = ZONE_VALLEY_DESERT_EN,
            districtAr = "شبام", districtEn = "Shibam"
        ),
        entry(
            id = "ye_hadramawt_al_qatn",
            nameAr = "القطن",
            nameEn = "Al Qatn",
            lat = 15.8409, lng = 48.4837, elevationMeters = 700.0,
            zoneAr = ZONE_VALLEY_DESERT_AR, zoneEn = ZONE_VALLEY_DESERT_EN,
            districtAr = "القطن", districtEn = "Al Qatn"
        ),
        entry(
            id = "ye_hadramawt_huraidhah",
            nameAr = "حريضة",
            nameEn = "Huraidhah",
            lat = 15.5954, lng = 48.1871, elevationMeters = 740.0,
            zoneAr = ZONE_VALLEY_DESERT_AR, zoneEn = ZONE_VALLEY_DESERT_EN,
            districtAr = "حريضة", districtEn = "Huraidhah"
        ),
        entry(
            id = "ye_hadramawt_sah",
            nameAr = "ساه",
            nameEn = "Sah",
            lat = 15.5772, lng = 48.8506, elevationMeters = 680.0,
            zoneAr = ZONE_VALLEY_DESERT_AR, zoneEn = ZONE_VALLEY_DESERT_EN,
            districtAr = "ساه", districtEn = "Sah"
        ),
        entry(
            id = "ye_hadramawt_hawrah_wadi_al_ayn",
            nameAr = "حورة ووادي العين",
            nameEn = "Hawrah wa Wadi Al-Ayn",
            lat = 15.6500, lng = 48.2000, elevationMeters = 730.0,
            zoneAr = ZONE_VALLEY_DESERT_AR, zoneEn = ZONE_VALLEY_DESERT_EN,
            districtAr = "حورة ووادي العين", districtEn = "Hawrah wa Wadi Al-Ayn"
        ),
        entry(
            id = "ye_hadramawt_rakhyah",
            nameAr = "رخية",
            nameEn = "Rakhyah",
            lat = 15.4697, lng = 47.7728, elevationMeters = 850.0,
            zoneAr = ZONE_VALLEY_DESERT_AR, zoneEn = ZONE_VALLEY_DESERT_EN,
            districtAr = "رخية", districtEn = "Rakhyah"
        ),
        entry(
            id = "ye_hadramawt_amd",
            nameAr = "عمد",
            nameEn = "Amd",
            lat = 15.3041, lng = 47.9886, elevationMeters = 900.0,
            zoneAr = ZONE_VALLEY_DESERT_AR, zoneEn = ZONE_VALLEY_DESERT_EN,
            districtAr = "عمد", districtEn = "Amd"
        ),
        entry(
            id = "ye_hadramawt_as_sawm",
            nameAr = "السوم",
            nameEn = "As Sawm",
            lat = 15.9980, lng = 49.6686, elevationMeters = 560.0,
            zoneAr = ZONE_VALLEY_DESERT_AR, zoneEn = ZONE_VALLEY_DESERT_EN,
            districtAr = "السوم", districtEn = "As Sawm"
        ),
        entry(
            id = "ye_hadramawt_thamud",
            nameAr = "ثمود",
            nameEn = "Thamud",
            lat = 17.3000, lng = 49.9170, elevationMeters = 720.0,
            zoneAr = ZONE_VALLEY_DESERT_AR, zoneEn = ZONE_VALLEY_DESERT_EN,
            districtAr = "ثمود", districtEn = "Thamud"
        ),
        entry(
            id = "ye_hadramawt_rumah",
            nameAr = "رماه",
            nameEn = "Rumah",
            lat = 17.8140, lng = 51.0750, elevationMeters = 550.0,
            zoneAr = ZONE_VALLEY_DESERT_AR, zoneEn = ZONE_VALLEY_DESERT_EN,
            districtAr = "رماه", districtEn = "Rumah"
        ),
        entry(
            id = "ye_hadramawt_qaf_al_awamir",
            nameAr = "قف العوامر",
            nameEn = "Al Qaf",
            lat = 17.0000, lng = 49.1670, elevationMeters = 660.0,
            zoneAr = ZONE_VALLEY_DESERT_AR, zoneEn = ZONE_VALLEY_DESERT_EN,
            districtAr = "قف العوامر", districtEn = "Al Qaf"
        ),
        entry(
            id = "ye_hadramawt_zamakh_manwakh",
            nameAr = "زمخ ومنوخ",
            nameEn = "Zamakh wa Manwakh",
            lat = 16.4410, lng = 47.5980, elevationMeters = 680.0,
            zoneAr = ZONE_VALLEY_DESERT_AR, zoneEn = ZONE_VALLEY_DESERT_EN,
            districtAr = "زمخ ومنوخ", districtEn = "Zamakh wa Manwakh"
        ),
        entry(
            id = "ye_hadramawt_al_abr",
            nameAr = "العبر",
            nameEn = "Al Abr",
            lat = 16.1330, lng = 47.2330, elevationMeters = 690.0,
            zoneAr = ZONE_VALLEY_DESERT_AR, zoneEn = ZONE_VALLEY_DESERT_EN,
            districtAr = "العبر", districtEn = "Al Abr"
        ),
        entry(
            id = "ye_hadramawt_hagr_as_saiar",
            nameAr = "حجر الصيعر",
            nameEn = "Hagr As-Sai'ar",
            lat = 16.3050, lng = 47.9530, elevationMeters = 720.0,
            zoneAr = ZONE_VALLEY_DESERT_AR, zoneEn = ZONE_VALLEY_DESERT_EN,
            districtAr = "حجر الصيعر", districtEn = "Hagr As-Sai'ar"
        )
    )

    /** Major towns and villages linked to their parent official district and sector. */
    val keyTownsAndVillages: List<WorldCity> = listOf(
        // Coast towns & villages
        entry(
            id = "ye_hadramawt_fuwwah",
            nameAr = "فوة",
            nameEn = "Fuwwah",
            lat = 14.5020, lng = 49.0510, elevationMeters = 12.0,
            zoneAr = ZONE_COAST_AR, zoneEn = ZONE_COAST_EN,
            districtAr = "مدينة المكلا", districtEn = "Al Mukalla City"
        ),
        entry(
            id = "ye_hadramawt_khalf",
            nameAr = "خلف",
            nameEn = "Khalf",
            lat = 14.5210, lng = 49.1520, elevationMeters = 10.0,
            zoneAr = ZONE_COAST_AR, zoneEn = ZONE_COAST_EN,
            districtAr = "مدينة المكلا", districtEn = "Al Mukalla City"
        ),
        entry(
            id = "ye_hadramawt_buwaish",
            nameAr = "بويش",
            nameEn = "Buwaish",
            lat = 14.5730, lng = 49.1790, elevationMeters = 15.0,
            zoneAr = ZONE_COAST_AR, zoneEn = ZONE_COAST_EN,
            districtAr = "مدينة المكلا", districtEn = "Al Mukalla City"
        ),
        entry(
            id = "ye_hadramawt_shuhayr",
            nameAr = "شحير",
            nameEn = "Shuhayr",
            lat = 14.6960, lng = 49.3830, elevationMeters = 18.0,
            zoneAr = ZONE_COAST_AR, zoneEn = ZONE_COAST_EN,
            districtAr = "غيل باوزير", districtEn = "Ghayl Ba Wazir"
        ),
        entry(
            id = "ye_hadramawt_al_hami",
            nameAr = "الحامي",
            nameEn = "Al Hami",
            lat = 14.8190, lng = 49.8260, elevationMeters = 15.0,
            zoneAr = ZONE_COAST_AR, zoneEn = ZONE_COAST_EN,
            districtAr = "الشحر", districtEn = "Ash Shihr"
        ),
        entry(
            id = "ye_hadramawt_qusayar",
            nameAr = "قصيعر",
            nameEn = "Qusayar",
            lat = 14.9220, lng = 50.1450, elevationMeters = 10.0,
            zoneAr = ZONE_COAST_AR, zoneEn = ZONE_COAST_EN,
            districtAr = "الريدة وقصيعر", districtEn = "Ar Raydah wa Qusayar"
        ),
        entry(
            id = "ye_hadramawt_mayfa",
            nameAr = "ميفع",
            nameEn = "Mayfa",
            lat = 14.2740, lng = 48.6220, elevationMeters = 20.0,
            zoneAr = ZONE_COAST_AR, zoneEn = ZONE_COAST_EN,
            districtAr = "بروم ميفع", districtEn = "Brom Mayfa"
        ),
        entry(
            id = "ye_hadramawt_al_khuraybah",
            nameAr = "الخريبة",
            nameEn = "Al Khuraybah",
            lat = 15.1060, lng = 48.3290, elevationMeters = 960.0,
            zoneAr = ZONE_COAST_AR, zoneEn = ZONE_COAST_EN,
            districtAr = "دوعن", districtEn = "Daw'an"
        ),
        entry(
            id = "ye_hadramawt_qaydun",
            nameAr = "قيدون",
            nameEn = "Qaydun",
            lat = 15.2740, lng = 48.3650, elevationMeters = 900.0,
            zoneAr = ZONE_COAST_AR, zoneEn = ZONE_COAST_EN,
            districtAr = "دوعن", districtEn = "Daw'an"
        ),
        entry(
            id = "ye_hadramawt_al_hajrayn",
            nameAr = "الهجرين",
            nameEn = "Al Hajrayn",
            lat = 15.4870, lng = 48.3480, elevationMeters = 800.0,
            zoneAr = ZONE_COAST_AR, zoneEn = ZONE_COAST_EN,
            districtAr = "دوعن", districtEn = "Daw'an"
        ),
        entry(
            id = "ye_hadramawt_nahulah",
            nameAr = "نحولة",
            nameEn = "Nahulah",
            lat = 15.1450, lng = 48.2850, elevationMeters = 940.0,
            zoneAr = ZONE_COAST_AR, zoneEn = ZONE_COAST_EN,
            districtAr = "دوعن", districtEn = "Daw'an"
        ),
        // Valley & Desert towns & villages
        entry(
            id = "ye_hadramawt_al_ghurfah",
            nameAr = "الغرفة",
            nameEn = "Al Ghurfah",
            lat = 15.9270, lng = 48.7110, elevationMeters = 680.0,
            zoneAr = ZONE_VALLEY_DESERT_AR, zoneEn = ZONE_VALLEY_DESERT_EN,
            districtAr = "سيئون", districtEn = "Seiyun"
        ),
        entry(
            id = "ye_hadramawt_bor",
            nameAr = "بور",
            nameEn = "Bor",
            lat = 15.9940, lng = 48.8710, elevationMeters = 650.0,
            zoneAr = ZONE_VALLEY_DESERT_AR, zoneEn = ZONE_VALLEY_DESERT_EN,
            districtAr = "سيئون", districtEn = "Seiyun"
        ),
        entry(
            id = "ye_hadramawt_taris",
            nameAr = "تريس",
            nameEn = "Taris",
            lat = 15.9480, lng = 48.7310, elevationMeters = 675.0,
            zoneAr = ZONE_VALLEY_DESERT_AR, zoneEn = ZONE_VALLEY_DESERT_EN,
            districtAr = "سيئون", districtEn = "Seiyun"
        ),
        entry(
            id = "ye_hadramawt_taribah",
            nameAr = "تاربة",
            nameEn = "Taribah",
            lat = 16.0120, lng = 48.9280, elevationMeters = 640.0,
            zoneAr = ZONE_VALLEY_DESERT_AR, zoneEn = ZONE_VALLEY_DESERT_EN,
            districtAr = "سيئون", districtEn = "Seiyun"
        ),
        entry(
            id = "ye_hadramawt_aynat",
            nameAr = "عينات",
            nameEn = "Aynat",
            lat = 16.0910, lng = 49.0920, elevationMeters = 600.0,
            zoneAr = ZONE_VALLEY_DESERT_AR, zoneEn = ZONE_VALLEY_DESERT_EN,
            districtAr = "تريم", districtEn = "Tarim"
        ),
        entry(
            id = "ye_hadramawt_damun",
            nameAr = "دمون",
            nameEn = "Damun",
            lat = 16.0920, lng = 48.9830, elevationMeters = 620.0,
            zoneAr = ZONE_VALLEY_DESERT_AR, zoneEn = ZONE_VALLEY_DESERT_EN,
            districtAr = "تريم", districtEn = "Tarim"
        ),
        entry(
            id = "ye_hadramawt_hawrah",
            nameAr = "حورة",
            nameEn = "Hawrah",
            lat = 15.7020, lng = 48.3220, elevationMeters = 715.0,
            zoneAr = ZONE_VALLEY_DESERT_AR, zoneEn = ZONE_VALLEY_DESERT_EN,
            districtAr = "حورة ووادي العين", districtEn = "Hawrah wa Wadi Al-Ayn"
        ),
        entry(
            id = "ye_hadramawt_wadi_al_ayn",
            nameAr = "وادي العين",
            nameEn = "Wadi Al-Ayn",
            lat = 15.6310, lng = 48.1980, elevationMeters = 740.0,
            zoneAr = ZONE_VALLEY_DESERT_AR, zoneEn = ZONE_VALLEY_DESERT_EN,
            districtAr = "حورة ووادي العين", districtEn = "Hawrah wa Wadi Al-Ayn"
        ),
        entry(
            id = "ye_hadramawt_al_khashah",
            nameAr = "الخشعة",
            nameEn = "Al Khashah",
            lat = 15.8150, lng = 48.3520, elevationMeters = 735.0,
            zoneAr = ZONE_VALLEY_DESERT_AR, zoneEn = ZONE_VALLEY_DESERT_EN,
            districtAr = "القطن", districtEn = "Al Qatn"
        ),
        entry(
            id = "ye_hadramawt_manwakh",
            nameAr = "منوخ",
            nameEn = "Manwakh",
            lat = 16.5350, lng = 47.6480, elevationMeters = 670.0,
            zoneAr = ZONE_VALLEY_DESERT_AR, zoneEn = ZONE_VALLEY_DESERT_EN,
            districtAr = "زمخ ومنوخ", districtEn = "Zamakh wa Manwakh"
        )
    )

    val allDistricts: List<WorldCity> = coastalDistricts + valleyDesertDistricts

    val allRegions: List<WorldCity> = allDistricts + keyTownsAndVillages

    fun uniqueDistrictNamesAr(): List<String> = allDistricts.map { it.districtAr }.distinct()

    fun isHadramawt(city: WorldCity): Boolean =
        city.countryCode.equals(COUNTRY_CODE_YE, ignoreCase = true) && (
            city.regionAr.contains("حضرموت") ||
                city.regionEn.contains("hadram", ignoreCase = true) ||
                city.regionEn.contains("hadhram", ignoreCase = true) ||
                city.zoneAr.contains("حضرموت") ||
                city.id.startsWith("ye_hadramawt_") ||
                city.id == "mukalla"
            )

    fun searchHadramawt(
        regions: List<WorldCity> = allRegions,
        query: String = "",
        zoneFilterAr: String? = null
    ): List<WorldCity> {
        val scoped = regions
            .filter { isHadramawt(it) }
            .filter { zoneFilterAr.isNullOrBlank() || it.zoneAr == zoneFilterAr }
        val q = WorldCityDatabase.normalizeForSearch(query)
        if (q.isEmpty()) return scoped
        return scoped.filter { city ->
            WorldCityDatabase.normalizeForSearch(city.nameAr).contains(q) ||
                WorldCityDatabase.normalizeForSearch(city.nameEn).contains(q) ||
                WorldCityDatabase.normalizeForSearch(city.districtAr).contains(q) ||
                WorldCityDatabase.normalizeForSearch(city.districtEn).contains(q) ||
                WorldCityDatabase.normalizeForSearch(city.zoneAr).contains(q) ||
                WorldCityDatabase.normalizeForSearch(city.zoneEn).contains(q)
        }
    }
}
