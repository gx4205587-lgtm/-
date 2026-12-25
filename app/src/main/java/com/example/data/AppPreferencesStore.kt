package com.example.data

import android.content.Context
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.model.CityPrayerSettings
import com.example.model.DailyDeedsState
import com.example.model.HifzReviewItem
import com.example.model.IslamicSeasonDoc
import com.example.model.ShareCardTheme
import com.example.model.UserAppearanceMode
import com.example.model.WorldCity
import com.squareup.moshi.Moshi
import com.squareup.moshi.Types
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.noorDataStore by preferencesDataStore(name = "noor_al_quran_prefs")

data class CachedSeasonItem(
    val seasonKey: String = "",
    val nameAr: String = "",
    val nameEn: String = "",
    val greetingAr: String = "",
    val greetingEn: String = "",
    val cardTitleAr: String = "",
    val cardTitleEn: String = "",
    val cardBodyAr: String = "",
    val cardBodyEn: String = "",
    val enabled: Boolean = true,
    val priority: Long = 10L,
    val startDate: String = "",
    val endDate: String = "",
    val startTime: String = "",
    val endTime: String = "",
    val hijriMonth: Long = 0L,
    val hijriStartDay: Long = 0L,
    val hijriEndDay: Long = 0L,
    val seasonDateType: String = "both",
    val isWeeklyFriday: Boolean = false,
    val primaryHex: String = "#0B6E4F",
    val secondaryHex: String = "#D4AF37",
    val backgroundLightHex: String = "#FAF8F2",
    val backgroundDarkHex: String = "#071913",
    val textPrimaryLightHex: String = "#13221C",
    val textPrimaryDarkHex: String = "#F4EFE2",
    val heroStartHex: String = "#062B20",
    val heroEndHex: String = "#0B6E4F",
    val motifStyle: String = "none",
    val navStyle: String = "classic",
    val fontFamilyKey: String = "cairo",
    val fontScale: Double = 1.0,
    val iconStyle: String = "rounded",
    val animationStyle: String = "gentle",
    val cardStyle: String = "rounded",
    val preferredDarkMode: String = "follow",
    val bannerImageUrl: String = "",
    val logoUrl: String = ""
) {
    fun toDoc(): IslamicSeasonDoc = IslamicSeasonDoc(
        id = seasonKey,
        seasonKey = seasonKey,
        nameAr = nameAr,
        nameEn = nameEn,
        greetingAr = greetingAr,
        greetingEn = greetingEn,
        cardTitleAr = cardTitleAr,
        cardTitleEn = cardTitleEn,
        cardBodyAr = cardBodyAr,
        cardBodyEn = cardBodyEn,
        enabled = enabled,
        priority = priority,
        startDate = startDate,
        endDate = endDate,
        startTime = startTime,
        endTime = endTime,
        hijriMonth = hijriMonth,
        hijriStartDay = hijriStartDay,
        hijriEndDay = hijriEndDay,
        seasonDateType = seasonDateType,
        isWeeklyFriday = isWeeklyFriday,
        primaryHex = primaryHex,
        secondaryHex = secondaryHex,
        backgroundLightHex = backgroundLightHex,
        backgroundDarkHex = backgroundDarkHex,
        textPrimaryLightHex = textPrimaryLightHex,
        textPrimaryDarkHex = textPrimaryDarkHex,
        heroStartHex = heroStartHex,
        heroEndHex = heroEndHex,
        motifStyle = motifStyle,
        navStyle = navStyle,
        fontFamilyKey = fontFamilyKey,
        fontScale = fontScale,
        iconStyle = iconStyle,
        animationStyle = animationStyle,
        cardStyle = cardStyle,
        preferredDarkMode = preferredDarkMode,
        bannerImageUrl = bannerImageUrl,
        logoUrl = logoUrl
    )

    companion object {
        fun fromDoc(d: IslamicSeasonDoc) = CachedSeasonItem(
            seasonKey = d.seasonKey,
            nameAr = d.nameAr,
            nameEn = d.nameEn,
            greetingAr = d.greetingAr,
            greetingEn = d.greetingEn,
            cardTitleAr = d.cardTitleAr,
            cardTitleEn = d.cardTitleEn,
            cardBodyAr = d.cardBodyAr,
            cardBodyEn = d.cardBodyEn,
            enabled = d.enabled,
            priority = d.priority,
            startDate = d.startDate,
            endDate = d.endDate,
            startTime = d.startTime,
            endTime = d.endTime,
            hijriMonth = d.hijriMonth,
            hijriStartDay = d.hijriStartDay,
            hijriEndDay = d.hijriEndDay,
            seasonDateType = d.seasonDateType,
            isWeeklyFriday = d.isWeeklyFriday,
            primaryHex = d.primaryHex,
            secondaryHex = d.secondaryHex,
            backgroundLightHex = d.backgroundLightHex,
            backgroundDarkHex = d.backgroundDarkHex,
            textPrimaryLightHex = d.textPrimaryLightHex,
            textPrimaryDarkHex = d.textPrimaryDarkHex,
            heroStartHex = d.heroStartHex,
            heroEndHex = d.heroEndHex,
            motifStyle = d.motifStyle,
            navStyle = d.navStyle,
            fontFamilyKey = d.fontFamilyKey,
            fontScale = d.fontScale,
            iconStyle = d.iconStyle,
            animationStyle = d.animationStyle,
            cardStyle = d.cardStyle,
            preferredDarkMode = d.preferredDarkMode,
            bannerImageUrl = d.bannerImageUrl,
            logoUrl = d.logoUrl
        )
    }
}

data class StoredLocationPref(
    val cityId: String = "makkah",
    val countryCode: String = "SA",
    val countryAr: String = "السعودية",
    val countryEn: String = "Saudi Arabia",
    val regionAr: String = "منطقة مكة المكرمة",
    val regionEn: String = "Makkah Region",
    val latitude: Double = 21.4225,
    val longitude: Double = 39.8262,
    val labelAr: String = "مكة المكرمة",
    val labelEn: String = "Makkah",
    val timeZoneId: String = "Asia/Riyadh",
    val defaultMethodId: String = "makkah",
    val isFallback: Boolean = true,
    val isCustomGps: Boolean = false,
    val elevationMeters: Double = 0.0,
    val zoneAr: String = "",
    val zoneEn: String = "",
    val districtAr: String = "",
    val districtEn: String = ""
) {
    fun toWorldCity(): WorldCity = WorldCity(
        id = cityId,
        countryCode = countryCode,
        countryAr = countryAr,
        countryEn = countryEn,
        regionAr = regionAr,
        regionEn = regionEn,
        nameAr = labelAr,
        nameEn = labelEn,
        latitude = latitude,
        longitude = longitude,
        timeZoneId = timeZoneId,
        defaultMethodId = defaultMethodId,
        isCustomGps = isCustomGps,
        elevationMeters = elevationMeters,
        zoneAr = zoneAr,
        zoneEn = zoneEn,
        districtAr = districtAr,
        districtEn = districtEn
    )
}

data class StoredAudioPosition(
    val surahNumber: Int = 1,
    val surahTitle: String = "",
    val ayahNumber: Int = 0,
    val reciterEdition: String = "ar.alafasy",
    val positionMs: Int = 0
)

data class CachedAppReleaseItem(
    val androidVersionName: String = "",
    val androidVersionCode: Long = 0L,
    val minSupportedVersionCode: Long = 0L,
    val iosLatestVersion: String = "",
    val iosMinSupportedVersion: String = "",
    val releaseDate: String = "",
    val featuresAr: String = "",
    val featuresEn: String = "",
    val changelogAr: List<String> = emptyList(),
    val changelogEn: List<String> = emptyList(),
    val androidApkUrl: String = "",
    val androidApkSha256: String = "",
    val androidApkSizeBytes: Long = 0L,
    val googlePlayUrl: String = "",
    val iosDirectUrl: String = "",
    val appStoreUrl: String = "",
    val mandatory: Boolean = false,
    val published: Boolean = false,
    val updatedByEmail: String = ""
) {
    fun toDoc(): com.example.model.AppReleaseDoc = com.example.model.AppReleaseDoc(
        id = "current",
        androidVersionName = androidVersionName,
        androidVersionCode = androidVersionCode,
        minSupportedVersionCode = minSupportedVersionCode,
        iosLatestVersion = iosLatestVersion,
        iosMinSupportedVersion = iosMinSupportedVersion,
        releaseDate = releaseDate,
        featuresAr = featuresAr,
        featuresEn = featuresEn,
        changelogAr = changelogAr,
        changelogEn = changelogEn,
        androidApkUrl = androidApkUrl,
        androidApkSha256 = androidApkSha256,
        androidApkSizeBytes = androidApkSizeBytes,
        googlePlayUrl = googlePlayUrl,
        iosDirectUrl = iosDirectUrl,
        appStoreUrl = appStoreUrl,
        mandatory = mandatory,
        published = published,
        updatedByEmail = updatedByEmail
    )

    companion object {
        fun fromDoc(d: com.example.model.AppReleaseDoc) = CachedAppReleaseItem(
            androidVersionName = d.androidVersionName,
            androidVersionCode = d.androidVersionCode,
            minSupportedVersionCode = d.minSupportedVersionCode,
            iosLatestVersion = d.iosLatestVersion,
            iosMinSupportedVersion = d.iosMinSupportedVersion,
            releaseDate = d.releaseDate,
            featuresAr = d.featuresAr,
            featuresEn = d.featuresEn,
            changelogAr = d.changelogAr,
            changelogEn = d.changelogEn,
            androidApkUrl = d.androidApkUrl,
            androidApkSha256 = d.androidApkSha256,
            androidApkSizeBytes = d.androidApkSizeBytes,
            googlePlayUrl = d.googlePlayUrl,
            iosDirectUrl = d.iosDirectUrl,
            appStoreUrl = d.appStoreUrl,
            mandatory = d.mandatory,
            published = d.published,
            updatedByEmail = d.updatedByEmail
        )
    }
}

data class CachedFeatureFlagItem(
    val featureKey: String = "",
    val enabled: Boolean = true,
    val visibility: String = "all",
    val lockedMessageAr: String = "",
    val lockedMessageEn: String = "",
    val updatedByEmail: String = ""
) {
    fun toDoc(): com.example.model.FeatureFlagDoc = com.example.model.FeatureFlagDoc(
        id = featureKey,
        featureKey = featureKey,
        enabled = enabled,
        visibility = visibility,
        lockedMessageAr = lockedMessageAr,
        lockedMessageEn = lockedMessageEn,
        updatedByEmail = updatedByEmail
    )

    companion object {
        fun fromDoc(d: com.example.model.FeatureFlagDoc) = CachedFeatureFlagItem(
            featureKey = d.featureKey.ifBlank { d.id },
            enabled = d.enabled,
            visibility = d.visibility,
            lockedMessageAr = d.lockedMessageAr,
            lockedMessageEn = d.lockedMessageEn,
            updatedByEmail = d.updatedByEmail
        )
    }
}

class AppPreferencesStore(private val context: Context) {
    private val moshi = Moshi.Builder().addLast(KotlinJsonAdapterFactory()).build()
    private val cityListType = Types.newParameterizedType(List::class.java, WorldCity::class.java)
    private val cityListAdapter = moshi.adapter<List<WorldCity>>(cityListType)
    private val settingsMapType = Types.newParameterizedType(Map::class.java, String::class.java, CityPrayerSettings::class.java)
    private val settingsMapAdapter = moshi.adapter<Map<String, CityPrayerSettings>>(settingsMapType)
    private val hifzListType = Types.newParameterizedType(List::class.java, HifzReviewItem::class.java)
    private val hifzListAdapter = moshi.adapter<List<HifzReviewItem>>(hifzListType)
    private val deedsStateAdapter = moshi.adapter(DailyDeedsState::class.java)
    private val mushafSettingsAdapter = moshi.adapter(com.example.model.MushafReaderSettings::class.java)
    private val notifMasterAdapter = moshi.adapter(com.example.model.NotificationMasterSettings::class.java)
    private val cachedSeasonListType = Types.newParameterizedType(List::class.java, CachedSeasonItem::class.java)
    private val cachedSeasonListAdapter = moshi.adapter<List<CachedSeasonItem>>(cachedSeasonListType)
    private val singleCityAdapter = moshi.adapter(WorldCity::class.java)
    private val stringListType = Types.newParameterizedType(List::class.java, String::class.java)
    private val stringListAdapter = moshi.adapter<List<String>>(stringListType)
    private val cachedReleaseAdapter = moshi.adapter(CachedAppReleaseItem::class.java)
    private val cachedFeatureFlagListType = Types.newParameterizedType(List::class.java, CachedFeatureFlagItem::class.java)
    private val cachedFeatureFlagListAdapter = moshi.adapter<List<CachedFeatureFlagItem>>(cachedFeatureFlagListType)

    private object Keys {
        val CITY_ID = stringPreferencesKey("prayer_city_id")
        val COUNTRY_CODE = stringPreferencesKey("prayer_country_code")
        val COUNTRY_AR = stringPreferencesKey("prayer_country_ar")
        val COUNTRY_EN = stringPreferencesKey("prayer_country_en")
        val REGION_AR = stringPreferencesKey("prayer_region_ar")
        val REGION_EN = stringPreferencesKey("prayer_region_en")
        val LAT = doublePreferencesKey("prayer_lat")
        val LNG = doublePreferencesKey("prayer_lng")
        val CITY_AR = stringPreferencesKey("prayer_city_ar")
        val CITY_EN = stringPreferencesKey("prayer_city_en")
        val TZ_ID = stringPreferencesKey("prayer_tz_id")
        val DEFAULT_METHOD = stringPreferencesKey("prayer_default_method")
        val IS_FALLBACK = intPreferencesKey("prayer_is_fallback")
        val IS_CUSTOM_GPS = intPreferencesKey("prayer_is_custom_gps")
        val ELEVATION_METERS = doublePreferencesKey("prayer_elevation_meters")
        val ZONE_AR = stringPreferencesKey("prayer_zone_ar")
        val ZONE_EN = stringPreferencesKey("prayer_zone_en")
        val DISTRICT_AR = stringPreferencesKey("prayer_district_ar")
        val DISTRICT_EN = stringPreferencesKey("prayer_district_en")
        val CALC_METHOD = stringPreferencesKey("prayer_calc_method")
        val ASR_MADHAB = stringPreferencesKey("prayer_asr_madhab")
        val FAVORITE_CITIES_JSON = stringPreferencesKey("prayer_favorite_cities_json")
        val RECENT_CITIES_JSON = stringPreferencesKey("prayer_recent_cities_json")
        val CITY_SETTINGS_MAP_JSON = stringPreferencesKey("prayer_city_settings_map_json")
        val AUDIO_SURAH = intPreferencesKey("audio_surah")
        val AUDIO_TITLE = stringPreferencesKey("audio_title")
        val AUDIO_AYAH = intPreferencesKey("audio_ayah")
        val AUDIO_RECITER = stringPreferencesKey("audio_reciter")
        val AUDIO_POS_MS = intPreferencesKey("audio_pos_ms")
        val WEEKLY_HIFZ_GOAL = intPreferencesKey("weekly_hifz_goal")
        val SHOW_RAMADAN_COUNTDOWN = intPreferencesKey("show_ramadan_countdown")
        val RAMADAN_NOTIF_ENABLED = intPreferencesKey("ramadan_notif_enabled")
        val IMSAK_LEAD_MINUTES = intPreferencesKey("imsak_lead_minutes")
        val SUHOOR_ALERT_ENABLED = intPreferencesKey("suhoor_alert_enabled")
        val SUHOOR_WAKE_LEAD_MIN = intPreferencesKey("suhoor_wake_lead_min")
        val IFTAR_ALERT_ENABLED = intPreferencesKey("iftar_alert_enabled")
        val PRE_MAGHRIB_ALERT_MIN = intPreferencesKey("pre_maghrib_alert_min")
        val HIJRI_DAY_OFFSET = intPreferencesKey("hijri_day_offset")
        val LAST_VALID_EPOCH_MS = androidx.datastore.preferences.core.longPreferencesKey("last_valid_epoch_ms")
        val ACK_ADMIN_ADHAN_VERSION = androidx.datastore.preferences.core.longPreferencesKey("ack_admin_adhan_version")
        val APP_LANGUAGE = stringPreferencesKey("app_language")
        val TIME_FORMAT_PREF = stringPreferencesKey("app_time_format_pref")
        val HIFZ_ITEMS_JSON = stringPreferencesKey("hifz_items_json")
        val DAILY_DEEDS_JSON = stringPreferencesKey("daily_deeds_state_json")
        val SHARE_THEME_ID = stringPreferencesKey("preferred_share_theme_id")
        val MUSHAF_SETTINGS_JSON = stringPreferencesKey("mushaf_reader_settings_json")
        val LAST_READING_TS_MS = androidx.datastore.preferences.core.longPreferencesKey("last_reading_ts_ms")
        val NOTIF_MASTER_SETTINGS_JSON = stringPreferencesKey("notification_master_settings_json")
        val USER_APPEARANCE_MODE = stringPreferencesKey("user_appearance_mode")
        val USER_MANUAL_SEASON_KEY = stringPreferencesKey("user_manual_season_key")
        val USER_THEME_POLARITY = stringPreferencesKey("user_theme_polarity")
        val CLOUD_THEME_SYNC_ENABLED = androidx.datastore.preferences.core.booleanPreferencesKey("cloud_theme_sync_enabled")
        val CACHED_SEASONS_JSON = stringPreferencesKey("cached_islamic_seasons_json")
        val CACHED_ADMIN_SEASON_MODE = stringPreferencesKey("cached_admin_season_mode")
        val CACHED_ADMIN_MANUAL_SEASON_KEY = stringPreferencesKey("cached_admin_manual_season_key")
        val WEATHER_SELECTED_CITY_JSON = stringPreferencesKey("weather_selected_city_json")
        val WEATHER_FAVORITE_CITIES_JSON = stringPreferencesKey("weather_favorite_cities_json")
        val WEATHER_TRACKED_ALERT_IDS_JSON = stringPreferencesKey("weather_tracked_alert_ids_json")
        val CACHED_APP_RELEASE_JSON = stringPreferencesKey("cached_app_release_json")
        val SNOOZED_UPDATE_VERSION_CODE = androidx.datastore.preferences.core.longPreferencesKey("snoozed_update_version_code")
        val NOTIFIED_UPDATE_VERSION_CODE = androidx.datastore.preferences.core.longPreferencesKey("notified_update_version_code")
        val ONBOARDING_COMPLETED = androidx.datastore.preferences.core.booleanPreferencesKey("onboarding_completed")
        val CACHED_FEATURE_FLAGS_JSON = stringPreferencesKey("cached_feature_flags_json")
        val LINKED_DEVICE_ID = stringPreferencesKey("linked_device_id")
        val DOWNLOAD_SETTINGS_JSON = stringPreferencesKey("download_settings_json")
        val USER_UI_FONT_SCALE = androidx.datastore.preferences.core.floatPreferencesKey("user_ui_font_scale")
        val GUEST_HOME_LAYOUT_JSON = stringPreferencesKey("guest_home_layout_json")
        val GUEST_HOME_LAYOUT_PREV_JSON = stringPreferencesKey("guest_home_layout_prev_json")
        val CACHED_HOME_LAYOUT_POLICY_JSON = stringPreferencesKey("cached_home_layout_policy_json")
        val PRAYER_SCHEDULE_CACHE_JSON = stringPreferencesKey("prayer_schedule_cache_30d_json")
    }

    val locationFlow: Flow<StoredLocationPref> = context.noorDataStore.data.map { p ->
        StoredLocationPref(
            cityId = p[Keys.CITY_ID] ?: "makkah",
            countryCode = p[Keys.COUNTRY_CODE] ?: "SA",
            countryAr = p[Keys.COUNTRY_AR] ?: "السعودية",
            countryEn = p[Keys.COUNTRY_EN] ?: "Saudi Arabia",
            regionAr = p[Keys.REGION_AR] ?: "منطقة مكة المكرمة",
            regionEn = p[Keys.REGION_EN] ?: "Makkah Region",
            latitude = p[Keys.LAT] ?: 21.4225,
            longitude = p[Keys.LNG] ?: 39.8262,
            labelAr = p[Keys.CITY_AR] ?: "مكة المكرمة",
            labelEn = p[Keys.CITY_EN] ?: "Makkah",
            timeZoneId = p[Keys.TZ_ID] ?: "Asia/Riyadh",
            defaultMethodId = p[Keys.DEFAULT_METHOD] ?: "makkah",
            isFallback = (p[Keys.IS_FALLBACK] ?: 1) == 1,
            isCustomGps = (p[Keys.IS_CUSTOM_GPS] ?: 0) == 1,
            elevationMeters = p[Keys.ELEVATION_METERS] ?: 0.0,
            zoneAr = p[Keys.ZONE_AR] ?: "",
            zoneEn = p[Keys.ZONE_EN] ?: "",
            districtAr = p[Keys.DISTRICT_AR] ?: "",
            districtEn = p[Keys.DISTRICT_EN] ?: ""
        )
    }

    val calcMethodFlow: Flow<String> = context.noorDataStore.data.map { it[Keys.CALC_METHOD] ?: "makkah" }
    val asrMadhabFlow: Flow<String> = context.noorDataStore.data.map { it[Keys.ASR_MADHAB] ?: "shafi" }
    val weeklyHifzGoalFlow: Flow<Int> = context.noorDataStore.data.map { it[Keys.WEEKLY_HIFZ_GOAL] ?: 3 }
    val showRamadanCountdownFlow: Flow<Boolean> = context.noorDataStore.data.map { (it[Keys.SHOW_RAMADAN_COUNTDOWN] ?: 1) == 1 }
    val ramadanNotifEnabledFlow: Flow<Boolean> = context.noorDataStore.data.map { (it[Keys.RAMADAN_NOTIF_ENABLED] ?: 1) == 1 }
    val imsakLeadMinutesFlow: Flow<Int> = context.noorDataStore.data.map { (it[Keys.IMSAK_LEAD_MINUTES] ?: 10).coerceIn(5, 25) }
    val suhoorAlertEnabledFlow: Flow<Boolean> = context.noorDataStore.data.map { (it[Keys.SUHOOR_ALERT_ENABLED] ?: 1) == 1 }
    val suhoorWakeLeadMinFlow: Flow<Int> = context.noorDataStore.data.map { (it[Keys.SUHOOR_WAKE_LEAD_MIN] ?: 30).coerceIn(0, 90) }
    val iftarAlertEnabledFlow: Flow<Boolean> = context.noorDataStore.data.map { (it[Keys.IFTAR_ALERT_ENABLED] ?: 1) == 1 }
    val preMaghribAlertMinFlow: Flow<Int> = context.noorDataStore.data.map { (it[Keys.PRE_MAGHRIB_ALERT_MIN] ?: 15).coerceIn(0, 45) }
    val hijriDayOffsetFlow: Flow<Int> = context.noorDataStore.data.map { (it[Keys.HIJRI_DAY_OFFSET] ?: 0).coerceIn(-2, 2) }
    val lastValidEpochMsFlow: Flow<Long> = context.noorDataStore.data.map { it[Keys.LAST_VALID_EPOCH_MS] ?: 0L }
    val ackAdminAdhanVersionFlow: Flow<Long> = context.noorDataStore.data.map { it[Keys.ACK_ADMIN_ADHAN_VERSION] ?: 0L }
    val appLanguageFlow: Flow<String> = context.noorDataStore.data.map { it[Keys.APP_LANGUAGE] ?: "ar" }
    val timeFormatPrefFlow: Flow<TimeFormatPreference> = context.noorDataStore.data.map {
        TimeFormatPreference.fromKey(it[Keys.TIME_FORMAT_PREF])
    }

    val favoriteCitiesFlow: Flow<List<WorldCity>> = context.noorDataStore.data.map { p ->
        val raw = p[Keys.FAVORITE_CITIES_JSON]
        if (raw.isNullOrBlank()) emptyList()
        else runCatching { cityListAdapter.fromJson(raw).orEmpty() }.getOrDefault(emptyList())
    }

    val recentCitiesFlow: Flow<List<WorldCity>> = context.noorDataStore.data.map { p ->
        val raw = p[Keys.RECENT_CITIES_JSON]
        if (raw.isNullOrBlank()) emptyList()
        else runCatching { cityListAdapter.fromJson(raw).orEmpty() }.getOrDefault(emptyList())
    }

    val citySettingsMapFlow: Flow<Map<String, CityPrayerSettings>> = context.noorDataStore.data.map { p ->
        val raw = p[Keys.CITY_SETTINGS_MAP_JSON]
        if (raw.isNullOrBlank()) emptyMap()
        else runCatching { settingsMapAdapter.fromJson(raw).orEmpty() }.getOrDefault(emptyMap())
    }

    val hifzItemsFlow: Flow<List<HifzReviewItem>> = context.noorDataStore.data.map { p ->
        val raw = p[Keys.HIFZ_ITEMS_JSON]
        if (raw.isNullOrBlank()) emptyList()
        else runCatching { hifzListAdapter.fromJson(raw).orEmpty() }.getOrDefault(emptyList())
    }

    val dailyDeedsStateFlow: Flow<DailyDeedsState> = context.noorDataStore.data.map { p ->
        val raw = p[Keys.DAILY_DEEDS_JSON]
        if (raw.isNullOrBlank()) DailyDeedsState()
        else runCatching { deedsStateAdapter.fromJson(raw) ?: DailyDeedsState() }.getOrDefault(DailyDeedsState())
    }

    val shareThemeIdFlow: Flow<String> = context.noorDataStore.data.map { p ->
        p[Keys.SHARE_THEME_ID] ?: ShareCardTheme.EMERALD_GOLD.id
    }

    val mushafReaderSettingsFlow: Flow<com.example.model.MushafReaderSettings> = context.noorDataStore.data.map { p ->
        val raw = p[Keys.MUSHAF_SETTINGS_JSON]
        if (raw.isNullOrBlank()) com.example.model.MushafReaderSettings()
        else runCatching { mushafSettingsAdapter.fromJson(raw) ?: com.example.model.MushafReaderSettings() }
            .getOrDefault(com.example.model.MushafReaderSettings())
    }

    val lastReadingTsMsFlow: Flow<Long> = context.noorDataStore.data.map { p ->
        p[Keys.LAST_READING_TS_MS] ?: 0L
    }

    val notificationMasterSettingsFlow: Flow<com.example.model.NotificationMasterSettings> = context.noorDataStore.data.map { p ->
        val raw = p[Keys.NOTIF_MASTER_SETTINGS_JSON]
        if (raw.isNullOrBlank()) com.example.model.NotificationMasterSettings()
        else runCatching { notifMasterAdapter.fromJson(raw) ?: com.example.model.NotificationMasterSettings() }
            .getOrDefault(com.example.model.NotificationMasterSettings())
    }

    val userAppearanceModeFlow: Flow<String> = context.noorDataStore.data.map { p ->
        UserAppearanceMode.normalize(p[Keys.USER_APPEARANCE_MODE])
    }

    val userManualSeasonKeyFlow: Flow<String> = context.noorDataStore.data.map { p ->
        p[Keys.USER_MANUAL_SEASON_KEY].orEmpty()
    }

    val userThemePolarityFlow: Flow<String> = context.noorDataStore.data.map { p ->
        UserAppearanceMode.normalizePolarity(p[Keys.USER_THEME_POLARITY])
    }

    val cloudThemeSyncEnabledFlow: Flow<Boolean> = context.noorDataStore.data.map { p ->
        p[Keys.CLOUD_THEME_SYNC_ENABLED] ?: false
    }

    val uiFontScaleFlow: Flow<Float> = context.noorDataStore.data.map { p ->
        (p[Keys.USER_UI_FONT_SCALE] ?: 1.0f).coerceIn(0.90f, 1.35f)
    }

    val cachedSeasonsFlow: Flow<List<IslamicSeasonDoc>> = context.noorDataStore.data.map { p ->
        val raw = p[Keys.CACHED_SEASONS_JSON]
        if (raw.isNullOrBlank()) emptyList()
        else runCatching {
            cachedSeasonListAdapter.fromJson(raw).orEmpty().map { it.toDoc() }
        }.getOrDefault(emptyList())
    }

    val cachedAdminSeasonModeFlow: Flow<Pair<String, String>> = context.noorDataStore.data.map { p ->
        val mode = p[Keys.CACHED_ADMIN_SEASON_MODE] ?: "auto"
        val key = p[Keys.CACHED_ADMIN_MANUAL_SEASON_KEY] ?: ""
        mode to key
    }

    val audioPositionFlow: Flow<StoredAudioPosition> = context.noorDataStore.data.map { p ->
        StoredAudioPosition(
            surahNumber = p[Keys.AUDIO_SURAH] ?: 1,
            surahTitle = p[Keys.AUDIO_TITLE] ?: "",
            ayahNumber = p[Keys.AUDIO_AYAH] ?: 0,
            reciterEdition = p[Keys.AUDIO_RECITER] ?: "ar.alafasy",
            positionMs = p[Keys.AUDIO_POS_MS] ?: 0
        )
    }

    val weatherSelectedCityFlow: Flow<WorldCity?> = context.noorDataStore.data.map { p ->
        val raw = p[Keys.WEATHER_SELECTED_CITY_JSON]
        if (raw.isNullOrBlank()) null
        else runCatching { singleCityAdapter.fromJson(raw) }.getOrNull()
    }

    val weatherFavoriteCitiesFlow: Flow<List<WorldCity>> = context.noorDataStore.data.map { p ->
        val raw = p[Keys.WEATHER_FAVORITE_CITIES_JSON]
        if (raw.isNullOrBlank()) emptyList()
        else runCatching { cityListAdapter.fromJson(raw).orEmpty() }.getOrDefault(emptyList())
    }

    val weatherTrackedAlertIdsFlow: Flow<Set<String>> = context.noorDataStore.data.map { p ->
        val raw = p[Keys.WEATHER_TRACKED_ALERT_IDS_JSON]
        if (raw.isNullOrBlank()) emptySet()
        else runCatching { stringListAdapter.fromJson(raw).orEmpty().toSet() }.getOrDefault(emptySet())
    }

    val cachedAppReleaseFlow: Flow<com.example.model.AppReleaseDoc?> = context.noorDataStore.data.map { p ->
        val raw = p[Keys.CACHED_APP_RELEASE_JSON]
        if (raw.isNullOrBlank()) null
        else runCatching { cachedReleaseAdapter.fromJson(raw)?.toDoc() }.getOrNull()
    }

    val snoozedUpdateVersionCodeFlow: Flow<Long> = context.noorDataStore.data.map { p ->
        p[Keys.SNOOZED_UPDATE_VERSION_CODE] ?: 0L
    }

    val notifiedUpdateVersionCodeFlow: Flow<Long> = context.noorDataStore.data.map { p ->
        p[Keys.NOTIFIED_UPDATE_VERSION_CODE] ?: 0L
    }

    val onboardingCompletedFlow: Flow<Boolean> = context.noorDataStore.data.map { p ->
        p[Keys.ONBOARDING_COMPLETED] ?: false
    }

    val cachedFeatureFlagsFlow: Flow<Map<String, com.example.model.FeatureFlagDoc>> = context.noorDataStore.data.map { p ->
        val raw = p[Keys.CACHED_FEATURE_FLAGS_JSON]
        if (raw.isNullOrBlank()) emptyMap()
        else runCatching {
            cachedFeatureFlagListAdapter.fromJson(raw).orEmpty()
                .filter { it.featureKey.isNotBlank() }
                .associate { it.featureKey to it.toDoc() }
        }.getOrDefault(emptyMap())
    }

    val linkedDeviceIdFlow: Flow<String> = context.noorDataStore.data.map { p ->
        p[Keys.LINKED_DEVICE_ID].orEmpty()
    }

    val downloadSettingsFlow: Flow<com.example.model.DownloadSettingsState> = context.noorDataStore.data.map { p ->
        com.example.model.DownloadSettingsState.fromJson(p[Keys.DOWNLOAD_SETTINGS_JSON])
    }

    suspend fun saveWorldCity(city: WorldCity, isFallback: Boolean) {
        context.noorDataStore.edit { p ->
            p[Keys.CITY_ID] = city.id
            p[Keys.COUNTRY_CODE] = city.countryCode
            p[Keys.COUNTRY_AR] = city.countryAr
            p[Keys.COUNTRY_EN] = city.countryEn
            p[Keys.REGION_AR] = city.regionAr
            p[Keys.REGION_EN] = city.regionEn
            p[Keys.LAT] = city.latitude
            p[Keys.LNG] = city.longitude
            p[Keys.CITY_AR] = city.nameAr
            p[Keys.CITY_EN] = city.nameEn
            p[Keys.TZ_ID] = city.timeZoneId
            p[Keys.DEFAULT_METHOD] = city.defaultMethodId
            p[Keys.IS_FALLBACK] = if (isFallback) 1 else 0
            p[Keys.IS_CUSTOM_GPS] = if (city.isCustomGps) 1 else 0
            p[Keys.ELEVATION_METERS] = city.elevationMeters.coerceIn(0.0, 9000.0)
            p[Keys.ZONE_AR] = city.zoneAr
            p[Keys.ZONE_EN] = city.zoneEn
            p[Keys.DISTRICT_AR] = city.districtAr
            p[Keys.DISTRICT_EN] = city.districtEn
        }
    }

    suspend fun saveFavoriteCities(cities: List<WorldCity>) {
        val json = runCatching { cityListAdapter.toJson(cities.distinctBy { it.id }.take(25)) }.getOrDefault("[]")
        context.noorDataStore.edit { it[Keys.FAVORITE_CITIES_JSON] = json }
    }

    suspend fun saveRecentCities(cities: List<WorldCity>) {
        val json = runCatching { cityListAdapter.toJson(cities.distinctBy { it.id }.take(10)) }.getOrDefault("[]")
        context.noorDataStore.edit { it[Keys.RECENT_CITIES_JSON] = json }
    }

    suspend fun saveCitySettingsMap(map: Map<String, CityPrayerSettings>) {
        val json = runCatching { settingsMapAdapter.toJson(map) }.getOrDefault("{}")
        context.noorDataStore.edit { it[Keys.CITY_SETTINGS_MAP_JSON] = json }
    }

    val prayerScheduleCacheFlow: Flow<com.example.model.PrayerScheduleCachePayload?> = context.noorDataStore.data.map { p ->
        val raw = p[Keys.PRAYER_SCHEDULE_CACHE_JSON]
        if (raw.isNullOrBlank()) null
        else runCatching {
            moshi.adapter(com.example.model.PrayerScheduleCachePayload::class.java).fromJson(raw)
        }.getOrNull()
    }

    suspend fun savePrayerScheduleCache(payload: com.example.model.PrayerScheduleCachePayload) {
        val json = runCatching {
            moshi.adapter(com.example.model.PrayerScheduleCachePayload::class.java).toJson(payload)
        }.getOrNull() ?: return
        context.noorDataStore.edit { it[Keys.PRAYER_SCHEDULE_CACHE_JSON] = json }
    }

    suspend fun clearPrayerScheduleCache() {
        context.noorDataStore.edit { it.remove(Keys.PRAYER_SCHEDULE_CACHE_JSON) }
    }

    suspend fun saveCalcMethod(methodId: String) {
        context.noorDataStore.edit { it[Keys.CALC_METHOD] = methodId }
    }

    suspend fun saveAsrMadhab(madhabId: String) {
        context.noorDataStore.edit { it[Keys.ASR_MADHAB] = madhabId }
    }

    suspend fun saveWeeklyHifzGoal(pagesOrLines: Int) {
        context.noorDataStore.edit { it[Keys.WEEKLY_HIFZ_GOAL] = pagesOrLines.coerceIn(1, 50) }
    }

    suspend fun saveShowRamadanCountdown(show: Boolean) {
        context.noorDataStore.edit { it[Keys.SHOW_RAMADAN_COUNTDOWN] = if (show) 1 else 0 }
    }

    suspend fun saveRamadanNotifEnabled(enabled: Boolean) {
        context.noorDataStore.edit { it[Keys.RAMADAN_NOTIF_ENABLED] = if (enabled) 1 else 0 }
    }

    suspend fun saveImsakiyahAlertPrefs(
        imsakLeadMin: Int,
        suhoorEnabled: Boolean,
        suhoorWakeLeadMin: Int,
        iftarEnabled: Boolean,
        preMaghribMin: Int
    ) {
        context.noorDataStore.edit { p ->
            p[Keys.IMSAK_LEAD_MINUTES] = imsakLeadMin.coerceIn(5, 25)
            p[Keys.SUHOOR_ALERT_ENABLED] = if (suhoorEnabled) 1 else 0
            p[Keys.SUHOOR_WAKE_LEAD_MIN] = suhoorWakeLeadMin.coerceIn(0, 90)
            p[Keys.IFTAR_ALERT_ENABLED] = if (iftarEnabled) 1 else 0
            p[Keys.PRE_MAGHRIB_ALERT_MIN] = preMaghribMin.coerceIn(0, 45)
        }
    }

    suspend fun saveHijriDayOffset(offset: Int) {
        context.noorDataStore.edit { it[Keys.HIJRI_DAY_OFFSET] = offset.coerceIn(-2, 2) }
    }

    suspend fun saveLastValidEpochMs(epochMs: Long) {
        context.noorDataStore.edit { it[Keys.LAST_VALID_EPOCH_MS] = epochMs }
    }

    suspend fun saveAckAdminAdhanVersion(version: Long) {
        context.noorDataStore.edit { it[Keys.ACK_ADMIN_ADHAN_VERSION] = version }
    }

    suspend fun saveAppLanguage(language: String) {
        val normalized = language.trim().lowercase()
        val clean = if (normalized in setOf("ar", "en", "fr", "tr", "ur", "id")) normalized else "ar"
        context.noorDataStore.edit { it[Keys.APP_LANGUAGE] = clean }
    }

    suspend fun saveTimeFormatPref(pref: TimeFormatPreference) {
        context.noorDataStore.edit { it[Keys.TIME_FORMAT_PREF] = pref.key }
    }

    suspend fun saveAudioPosition(surah: Int, title: String, ayah: Int, reciter: String, posMs: Int) {
        context.noorDataStore.edit { p ->
            p[Keys.AUDIO_SURAH] = surah
            p[Keys.AUDIO_TITLE] = title
            p[Keys.AUDIO_AYAH] = ayah
            p[Keys.AUDIO_RECITER] = reciter
            p[Keys.AUDIO_POS_MS] = posMs.coerceAtLeast(0)
        }
    }

    suspend fun saveHifzItems(items: List<HifzReviewItem>) {
        val json = runCatching { hifzListAdapter.toJson(items) }.getOrDefault("[]")
        context.noorDataStore.edit { it[Keys.HIFZ_ITEMS_JSON] = json }
    }

    suspend fun saveDailyDeedsState(state: DailyDeedsState) {
        val json = runCatching { deedsStateAdapter.toJson(state) }.getOrDefault("{}")
        context.noorDataStore.edit { it[Keys.DAILY_DEEDS_JSON] = json }
    }

    suspend fun saveShareThemeId(themeId: String) {
        context.noorDataStore.edit { it[Keys.SHARE_THEME_ID] = ShareCardTheme.fromId(themeId).id }
    }

    suspend fun saveMushafReaderSettings(settings: com.example.model.MushafReaderSettings) {
        val json = runCatching { mushafSettingsAdapter.toJson(settings) }.getOrDefault("{}")
        context.noorDataStore.edit { it[Keys.MUSHAF_SETTINGS_JSON] = json }
    }

    suspend fun saveLastReadingTsMs(tsMs: Long) {
        context.noorDataStore.edit { it[Keys.LAST_READING_TS_MS] = tsMs }
    }

    suspend fun saveNotificationMasterSettings(settings: com.example.model.NotificationMasterSettings) {
        val json = runCatching { notifMasterAdapter.toJson(settings) }.getOrDefault("{}")
        context.getSharedPreferences("noor_notif_master_sync", Context.MODE_PRIVATE)
            .edit()
            .putString("settings_json", json)
            .commit()
        context.noorDataStore.edit { it[Keys.NOTIF_MASTER_SETTINGS_JSON] = json }
    }

    fun readNotificationMasterSettingsSync(): com.example.model.NotificationMasterSettings {
        val raw = context.getSharedPreferences("noor_notif_master_sync", Context.MODE_PRIVATE)
            .getString("settings_json", null)
        return if (raw.isNullOrBlank()) {
            com.example.model.NotificationMasterSettings()
        } else {
            runCatching { notifMasterAdapter.fromJson(raw) ?: com.example.model.NotificationMasterSettings() }
                .getOrDefault(com.example.model.NotificationMasterSettings())
        }
    }

    fun saveSeasonAccentArgbSync(argb: Int) {
        context.getSharedPreferences("noor_notif_master_sync", Context.MODE_PRIVATE)
            .edit()
            .putInt("season_accent_argb", argb)
            .apply()
    }

    fun readSeasonAccentArgbSync(defaultArgb: Int = 0xFF0B6E4F.toInt()): Int {
        return context.getSharedPreferences("noor_notif_master_sync", Context.MODE_PRIVATE)
            .getInt("season_accent_argb", defaultArgb)
    }

    suspend fun saveUserAppearancePreference(
        mode: String,
        manualSeasonKey: String? = null,
        polarity: String? = null
    ) {
        val safeMode = UserAppearanceMode.normalize(mode)
        context.noorDataStore.edit { p ->
            p[Keys.USER_APPEARANCE_MODE] = safeMode
            if (manualSeasonKey != null) {
                p[Keys.USER_MANUAL_SEASON_KEY] = manualSeasonKey.take(60)
            }
            if (polarity != null) {
                p[Keys.USER_THEME_POLARITY] = UserAppearanceMode.normalizePolarity(polarity)
            }
        }
    }

    suspend fun saveUserThemePolarity(polarity: String) {
        val safe = UserAppearanceMode.normalizePolarity(polarity)
        context.noorDataStore.edit { p ->
            p[Keys.USER_THEME_POLARITY] = safe
        }
    }

    suspend fun saveCloudThemeSyncEnabled(enabled: Boolean) {
        context.noorDataStore.edit { p ->
            p[Keys.CLOUD_THEME_SYNC_ENABLED] = enabled
        }
    }

    suspend fun updateCachedAdminSeasonMode(adminMode: String, adminManualKey: String) {
        context.noorDataStore.edit { p ->
            p[Keys.CACHED_ADMIN_SEASON_MODE] = adminMode
            p[Keys.CACHED_ADMIN_MANUAL_SEASON_KEY] = adminManualKey.take(60)
        }
    }

    suspend fun saveCachedSeasonalState(
        seasons: List<IslamicSeasonDoc>,
        adminMode: String? = null,
        adminManualKey: String? = null
    ) {
        val json = runCatching {
            cachedSeasonListAdapter.toJson(seasons.map { CachedSeasonItem.fromDoc(it) })
        }.getOrDefault("[]")
        context.noorDataStore.edit { p ->
            if (seasons.isNotEmpty() || p[Keys.CACHED_SEASONS_JSON].isNullOrBlank()) {
                p[Keys.CACHED_SEASONS_JSON] = json
            }
            if (adminMode != null) p[Keys.CACHED_ADMIN_SEASON_MODE] = adminMode
            if (adminManualKey != null) p[Keys.CACHED_ADMIN_MANUAL_SEASON_KEY] = adminManualKey.take(60)
        }
    }

    suspend fun saveWeatherSelectedCity(city: WorldCity?) {
        val json = if (city == null) "" else runCatching { singleCityAdapter.toJson(city) }.getOrDefault("")
        context.noorDataStore.edit { it[Keys.WEATHER_SELECTED_CITY_JSON] = json }
    }

    suspend fun saveWeatherFavoriteCities(cities: List<WorldCity>) {
        val json = runCatching { cityListAdapter.toJson(cities.distinctBy { it.id }.take(25)) }.getOrDefault("[]")
        context.noorDataStore.edit { it[Keys.WEATHER_FAVORITE_CITIES_JSON] = json }
    }

    suspend fun saveWeatherTrackedAlertIds(ids: Set<String>) {
        val json = runCatching { stringListAdapter.toJson(ids.filter { it.isNotBlank() }.take(30)) }.getOrDefault("[]")
        context.noorDataStore.edit { it[Keys.WEATHER_TRACKED_ALERT_IDS_JSON] = json }
    }

    suspend fun saveCachedAppRelease(release: com.example.model.AppReleaseDoc?) {
        val json = if (release == null) "" else runCatching {
            cachedReleaseAdapter.toJson(CachedAppReleaseItem.fromDoc(release))
        }.getOrDefault("")
        context.noorDataStore.edit { it[Keys.CACHED_APP_RELEASE_JSON] = json }
    }

    suspend fun saveSnoozedUpdateVersionCode(versionCode: Long) {
        context.noorDataStore.edit { it[Keys.SNOOZED_UPDATE_VERSION_CODE] = versionCode.coerceAtLeast(0L) }
    }

    suspend fun saveNotifiedUpdateVersionCode(versionCode: Long) {
        context.noorDataStore.edit { it[Keys.NOTIFIED_UPDATE_VERSION_CODE] = versionCode.coerceAtLeast(0L) }
    }

    suspend fun setOnboardingCompleted(completed: Boolean) {
        context.noorDataStore.edit { it[Keys.ONBOARDING_COMPLETED] = completed }
    }

    suspend fun saveCachedFeatureFlags(flags: Map<String, com.example.model.FeatureFlagDoc>) {
        val json = runCatching {
            cachedFeatureFlagListAdapter.toJson(flags.values.map { CachedFeatureFlagItem.fromDoc(it) })
        }.getOrDefault("[]")
        context.noorDataStore.edit { it[Keys.CACHED_FEATURE_FLAGS_JSON] = json }
    }

    suspend fun getOrCreateLinkedDeviceId(): String {
        var result = ""
        context.noorDataStore.edit { prefs ->
            val existing = prefs[Keys.LINKED_DEVICE_ID].orEmpty()
            if (existing.isNotBlank()) {
                result = existing
            } else {
                val created = "dev_${java.util.UUID.randomUUID().toString().replace("-", "").take(20)}"
                prefs[Keys.LINKED_DEVICE_ID] = created
                result = created
            }
        }
        return result
    }

    suspend fun saveDownloadSettings(settings: com.example.model.DownloadSettingsState) {
        val json = settings.normalized().toJson()
        context.noorDataStore.edit { it[Keys.DOWNLOAD_SETTINGS_JSON] = json }
    }

    suspend fun saveUiFontScale(scale: Float) {
        val safe = scale.coerceIn(0.90f, 1.35f)
        context.noorDataStore.edit { it[Keys.USER_UI_FONT_SCALE] = safe }
    }

    private fun userLayoutKey(uid: String) = stringPreferencesKey("user_home_layout_json_$uid")
    private fun userLayoutPrevKey(uid: String) = stringPreferencesKey("user_home_layout_prev_json_$uid")
    private fun userLayoutSyncKey(uid: String) = androidx.datastore.preferences.core.booleanPreferencesKey("user_home_layout_sync_$uid")
    private fun guestImportHandledKey(uid: String) = androidx.datastore.preferences.core.booleanPreferencesKey("guest_layout_import_handled_$uid")

    fun guestHomeLayoutFlow(): Flow<String> =
        context.noorDataStore.data.map { it[Keys.GUEST_HOME_LAYOUT_JSON].orEmpty() }

    fun guestHomeLayoutPrevFlow(): Flow<String> =
        context.noorDataStore.data.map { it[Keys.GUEST_HOME_LAYOUT_PREV_JSON].orEmpty() }

    fun userHomeLayoutFlow(uid: String): Flow<String> =
        context.noorDataStore.data.map { it[userLayoutKey(uid)].orEmpty() }

    fun userHomeLayoutPrevFlow(uid: String): Flow<String> =
        context.noorDataStore.data.map { it[userLayoutPrevKey(uid)].orEmpty() }

    fun userHomeLayoutCloudSyncFlow(uid: String): Flow<Boolean> =
        context.noorDataStore.data.map { it[userLayoutSyncKey(uid)] ?: true }

    fun guestLayoutImportHandledFlow(uid: String): Flow<Boolean> =
        context.noorDataStore.data.map { it[guestImportHandledKey(uid)] ?: false }

    val cachedHomeLayoutPolicyFlow: Flow<String> =
        context.noorDataStore.data.map { it[Keys.CACHED_HOME_LAYOUT_POLICY_JSON].orEmpty() }

    suspend fun saveGuestHomeLayoutJson(json: String, prevJson: String? = null) {
        context.noorDataStore.edit { p ->
            if (prevJson != null) p[Keys.GUEST_HOME_LAYOUT_PREV_JSON] = prevJson
            p[Keys.GUEST_HOME_LAYOUT_JSON] = json
        }
    }

    suspend fun saveUserHomeLayoutJson(uid: String, json: String, prevJson: String? = null) {
        context.noorDataStore.edit { p ->
            if (prevJson != null) p[userLayoutPrevKey(uid)] = prevJson
            p[userLayoutKey(uid)] = json
        }
    }

    suspend fun setUserHomeLayoutCloudSync(uid: String, enabled: Boolean) {
        context.noorDataStore.edit { it[userLayoutSyncKey(uid)] = enabled }
    }

    suspend fun setGuestLayoutImportHandled(uid: String, handled: Boolean) {
        context.noorDataStore.edit { it[guestImportHandledKey(uid)] = handled }
    }

    suspend fun saveCachedHomeLayoutPolicyJson(json: String) {
        context.noorDataStore.edit { it[Keys.CACHED_HOME_LAYOUT_POLICY_JSON] = json }
    }
}
