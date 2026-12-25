package com.example.data

import android.content.Context
import com.example.model.AdminSection
import com.example.model.AppConfigDoc
import com.example.model.WeatherAdminSecretMetaDoc
import com.example.model.WeatherAlertDeriver
import com.example.model.WeatherAlertDoc
import com.example.model.WeatherAlertItem
import com.example.model.WeatherAlertSeverity
import com.example.model.WeatherAlertType
import com.example.model.WeatherErrorLogDoc
import com.example.model.WeatherForecastBundle
import com.example.model.WeatherUiConnectionStatus
import com.example.model.WorldCity
import com.example.ui.UiState
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class WeatherCoordinator(
    private val scope: CoroutineScope,
    private val currentUserId: String,
    private val isGuest: Boolean,
    private val prefsStore: AppPreferencesStore,
    private val prayerCityFlow: StateFlow<WorldCity>,
    private val appConfigState: StateFlow<UiState<AppConfigDoc?>>,
    private val isArabicProvider: () -> Boolean,
    private val cloudRepoProvider: () -> WeatherFirestoreRepository?,
    private val onToast: (String) -> Unit
) {
    private var appContext: Context? = null
    private var connectivityMonitor: NetworkConnectivityMonitor? = null
    private var weatherRepo: WeatherRepository? = null
    private val daoFlow = MutableStateFlow<WeatherCacheDao?>(null)

    private val _isOnline = MutableStateFlow(true)
    val isOnline: StateFlow<Boolean> = _isOnline.asStateFlow()

    private val _weatherState = MutableStateFlow<UiState<WeatherForecastBundle>>(UiState.Loading)
    val weatherState: StateFlow<UiState<WeatherForecastBundle>> = _weatherState.asStateFlow()

    private val _connectionStatus = MutableStateFlow(WeatherUiConnectionStatus())
    val connectionStatus: StateFlow<WeatherUiConnectionStatus> = _connectionStatus.asStateFlow()

    private val _testProbeResult = MutableStateFlow<WeatherConnectionProbeResult?>(null)
    val testProbeResult: StateFlow<WeatherConnectionProbeResult?> = _testProbeResult.asStateFlow()

    private val _isTestingConnection = MutableStateFlow(false)
    val isTestingConnection: StateFlow<Boolean> = _isTestingConnection.asStateFlow()

    val weatherFavoriteCities: StateFlow<List<WorldCity>> = prefsStore.weatherFavoriteCitiesFlow
        .stateIn(scope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val weatherTrackedAlertCityIds: StateFlow<Set<String>> = prefsStore.weatherTrackedAlertIdsFlow
        .stateIn(scope, SharingStarted.WhileSubscribed(5000L), emptySet())

    private val weatherCustomCity: StateFlow<WorldCity?> = prefsStore.weatherSelectedCityFlow
        .stateIn(scope, SharingStarted.WhileSubscribed(5000L), null)

    val effectiveWeatherCity: StateFlow<WorldCity> =
        combine(weatherCustomCity, prayerCityFlow) { custom, prayer -> custom ?: prayer }
            .stateIn(scope, SharingStarted.WhileSubscribed(5000L), prayerCityFlow.value)

    val adminWeatherAlerts: StateFlow<List<WeatherAlertDoc>> =
        (if (isGuest) flowOf(emptyList()) else cloudRepoProvider()?.observeWeatherAlerts(currentUserId) ?: flowOf(emptyList()))
            .stateIn(scope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val cloudWeatherErrorLogs: StateFlow<List<WeatherErrorLogDoc>> =
        (if (isGuest) flowOf(emptyList()) else cloudRepoProvider()?.observeWeatherErrorLogs(currentUserId) ?: flowOf(emptyList()))
            .stateIn(scope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val adminWeatherSecretMeta: StateFlow<WeatherAdminSecretMetaDoc?> =
        (if (isGuest) flowOf(null) else cloudRepoProvider()?.observeWeatherSecretMeta(currentUserId) ?: flowOf(null))
            .stateIn(scope, SharingStarted.WhileSubscribed(5000L), null)

    @OptIn(ExperimentalCoroutinesApi::class)
    val localErrorLogs: StateFlow<List<LocalWeatherErrorEntity>> = daoFlow
        .flatMapLatest { dao -> dao?.observeErrorLogs() ?: flowOf(emptyList()) }
        .stateIn(scope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val activeAlerts: StateFlow<List<WeatherAlertItem>> =
        combine(weatherState, adminWeatherAlerts, effectiveWeatherCity) { ui, adminList, city ->
            val bundle = (ui as? UiState.Success)?.data
            WeatherAlertDeriver.buildActiveAlerts(
                forecast = bundle,
                adminAlerts = adminList,
                city = city
            )
        }.stateIn(scope, SharingStarted.WhileSubscribed(5000L), emptyList())

    private var lastLoadedCityId: String = ""

    fun attachContext(context: Context) {
        if (appContext != null) return
        val appCtx = context.applicationContext
        appContext = appCtx
        val dao = WeatherCacheDb.getInstance(appCtx).weatherDao()
        daoFlow.value = dao
        weatherRepo = WeatherRepository(
            dao = dao,
            cloudLogger = cloudRepoProvider()
        )
        val monitor = NetworkConnectivityMonitor(appCtx)
        connectivityMonitor = monitor

        scope.launch {
            var wasOnline = monitor.checkCurrentlyOnline()
            _isOnline.value = wasOnline
            monitor.isOnline.collect { nowOnline ->
                _isOnline.value = nowOnline
                if (!wasOnline && nowOnline) {
                    val current = (_weatherState.value as? UiState.Success)?.data
                    if (current == null || current.isFromCache) {
                        refreshWeather(forceRefresh = true)
                    }
                }
                wasOnline = nowOnline
            }
        }

        scope.launch {
            effectiveWeatherCity
                .distinctUntilChanged { a, b -> a.id == b.id && a.latitude == b.latitude && a.longitude == b.longitude }
                .collect { city ->
                    if (city.id != lastLoadedCityId) {
                        lastLoadedCityId = city.id
                        refreshWeather(forceRefresh = false, overrideCity = city)
                    }
                }
        }
    }

    fun refreshWeather(
        forceRefresh: Boolean = false,
        overrideCity: WorldCity? = null
    ) {
        val repo = weatherRepo ?: return
        val ctx = appContext
        val city = overrideCity ?: effectiveWeatherCity.value
        val config = (appConfigState.value as? UiState.Success)?.data
        if (config?.weatherEnabled == false) return

        scope.launch {
            val existingBundle = (_weatherState.value as? UiState.Success)?.data
            val cachedBeforeFetch = repo.getCachedWeather(city.id)
            if (cachedBeforeFetch != null && (existingBundle == null || existingBundle.cityId != city.id)) {
                _weatherState.value = UiState.Success(cachedBeforeFetch)
            } else if (existingBundle == null || existingBundle.cityId != city.id) {
                _weatherState.value = UiState.Loading
            }

            val online = connectivityMonitor?.checkCurrentlyOnline() ?: _isOnline.value
            val nowMs = System.currentTimeMillis()
            when (val res = repo.fetchWeatherForCity(
                city = city,
                forceRefresh = forceRefresh,
                config = config,
                isOnline = online,
                nowMs = nowMs
            )) {
                is WeatherFetchOutcome.Success -> {
                    _weatherState.value = UiState.Success(res.bundle)
                    _connectionStatus.value = WeatherUiConnectionStatus(
                        lastSuccessAtMs = res.bundle.updatedAtMs,
                        lastAttemptAtMs = nowMs,
                        isConnected = online && !res.bundle.isFromCache,
                        activeProvider = res.bundle.providerName,
                        lastErrorSummary = res.bundle.lastErrorMessage.orEmpty()
                    )
                    if (ctx != null && !res.bundle.isFromCache) {
                        launch(Dispatchers.IO) {
                            repo.evaluateAndDispatchAlerts(
                                context = ctx,
                                city = city,
                                forecast = res.bundle,
                                adminAlerts = adminWeatherAlerts.value,
                                trackedCityIds = weatherTrackedAlertCityIds.value,
                                isArabic = isArabicProvider()
                            )
                        }
                    }
                }
                is WeatherFetchOutcome.Failure -> {
                    _connectionStatus.value = _connectionStatus.value.copy(
                        lastAttemptAtMs = nowMs,
                        isConnected = false,
                        activeProvider = config?.weatherProvider ?: "open_meteo",
                        lastErrorSummary = res.message
                    )
                    _weatherState.value = UiState.Error(res.message)
                }
            }
        }
    }

    fun selectWeatherCity(city: WorldCity) {
        scope.launch {
            prefsStore.saveWeatherSelectedCity(city)
            refreshWeather(forceRefresh = false, overrideCity = city)
        }
    }

    fun syncWithPrayerCity() {
        scope.launch {
            prefsStore.saveWeatherSelectedCity(null)
            refreshWeather(forceRefresh = false, overrideCity = prayerCityFlow.value)
        }
    }

    fun toggleWeatherFavorite(city: WorldCity) {
        scope.launch {
            val cur = weatherFavoriteCities.value.toMutableList()
            val idx = cur.indexOfFirst { it.id == city.id }
            val added = if (idx >= 0) {
                cur.removeAt(idx)
                false
            } else {
                cur.add(0, city)
                true
            }
            prefsStore.saveWeatherFavoriteCities(cur)
            val isAr = isArabicProvider()
            onToast(
                if (added) {
                    if (isAr) "تمت إضافة ${city.nameAr} إلى مدن الطقس المفضلة" else "${city.nameEn} added to weather favorites"
                } else {
                    if (isAr) "تمت إزالة ${city.nameAr} من مفضلة الطقس" else "${city.nameEn} removed from weather favorites"
                }
            )
        }
    }

    fun toggleTrackedAlertCity(cityId: String) {
        scope.launch {
            val cur = weatherTrackedAlertCityIds.value.toMutableSet()
            if (cityId in cur) cur.remove(cityId) else cur.add(cityId)
            prefsStore.saveWeatherTrackedAlertIds(cur)
        }
    }

    fun applyGpsWeatherLocation(
        lat: Double,
        lng: Double,
        worldCities: List<WorldCity>,
        timeZoneId: String
    ) {
        val nearest = WorldCityDatabase.nearestCity(worldCities, lat, lng)
        val distKm = nearest?.let { WorldCityDatabase.haversineKm(lat, lng, it.latitude, it.longitude) } ?: Double.MAX_VALUE
        val useNearest = nearest != null && distKm <= 45.0
        val city = if (useNearest) {
            nearest!!
        } else {
            WorldCity(
                id = "weather_gps",
                countryCode = nearest?.countryCode ?: "YE",
                countryAr = nearest?.countryAr ?: "اليمن",
                countryEn = nearest?.countryEn ?: "Yemen",
                regionAr = nearest?.regionAr ?: "",
                regionEn = nearest?.regionEn ?: "",
                nameAr = "موقعي الحالي",
                nameEn = "My GPS Location",
                latitude = lat,
                longitude = lng,
                timeZoneId = timeZoneId.ifBlank { java.util.TimeZone.getDefault().id },
                defaultMethodId = nearest?.defaultMethodId ?: "makkah",
                isCustomGps = true
            )
        }
        selectWeatherCity(city)
    }

    fun testConnectionAdmin() {
        val repo = weatherRepo ?: return
        if (_isTestingConnection.value) return
        _isTestingConnection.value = true
        scope.launch {
            val res = repo.testProviderConnection(
                city = effectiveWeatherCity.value,
                config = (appConfigState.value as? UiState.Success)?.data
            )
            _testProbeResult.value = res
            _isTestingConnection.value = false
            val isAr = isArabicProvider()
            onToast(
                if (res.success) {
                    if (isAr) "اتصال الطقس ناجح (${res.latencyMs} مللي ثانية)" else "Weather connection OK (${res.latencyMs} ms)"
                } else {
                    if (isAr) "فشل اختبار الاتصال: ${res.message}" else "Connection failed: ${res.message}"
                }
            )
        }
    }

    fun saveWeatherAdminSettings(
        enabled: Boolean,
        provider: String,
        refreshMinutes: Int,
        proxyUrl: String,
        serverKeyConfigured: Boolean,
        keyHintLabel: String,
        auditSuite: AdminSuiteRepository?
    ) {
        val repo = cloudRepoProvider() ?: return
        scope.launch {
            val isAr = isArabicProvider()
            val cfgRes = repo.saveWeatherConfigAdmin(
                enabled = enabled,
                provider = provider,
                refreshMinutes = refreshMinutes,
                proxyUrl = proxyUrl,
                serverKeyConfigured = serverKeyConfigured
            )
            if (cfgRes.isSuccess) {
                repo.saveWeatherSecretMetaAdmin(
                    providerName = provider,
                    serverProxyUrl = proxyUrl,
                    keyConfiguredOnServer = serverKeyConfigured,
                    keyHintLabel = keyHintLabel
                )
                auditSuite?.logActionWithUndo(
                    action = "update_weather_settings",
                    target = "$provider (${refreshMinutes}m, enabled=$enabled)",
                    section = AdminSection.WEATHER.key,
                    canUndo = false
                )
                onToast(if (isAr) "تم حفظ إعدادات الطقس ومزامنتها" else "Weather settings saved & synced")
                refreshWeather(forceRefresh = true)
            } else {
                onToast(if (isAr) "تعذر حفظ إعدادات الطقس" else "Failed to save weather settings")
            }
        }
    }

    fun saveWeatherAlertAdmin(
        alertId: String?,
        titleAr: String,
        titleEn: String,
        messageAr: String,
        messageEn: String,
        alertType: WeatherAlertType,
        severity: WeatherAlertSeverity,
        regionCityId: String,
        regionNameAr: String,
        regionNameEn: String,
        durationHours: Int,
        active: Boolean = true
    ) {
        val repo = cloudRepoProvider() ?: return
        scope.launch {
            val isAr = isArabicProvider()
            repo.saveWeatherAlertAdmin(
                alertId = alertId,
                titleAr = titleAr,
                titleEn = titleEn,
                messageAr = messageAr,
                messageEn = messageEn,
                alertType = alertType,
                severity = severity,
                regionCityId = regionCityId,
                regionNameAr = regionNameAr,
                regionNameEn = regionNameEn,
                durationHours = durationHours,
                active = active
            ).onSuccess {
                onToast(if (isAr) "تم نشر تنبيه الطقس الإداري" else "Admin weather advisory published")
            }.onFailure { err ->
                onToast(err.localizedMessage ?: if (isAr) "تعذر نشر التنبيه" else "Failed to publish advisory")
            }
        }
    }

    fun deleteWeatherAlertAdmin(alertId: String) {
        val repo = cloudRepoProvider() ?: return
        scope.launch {
            val isAr = isArabicProvider()
            repo.deleteWeatherAlertAdmin(alertId)
                .onSuccess {
                    onToast(if (isAr) "تم حذف تنبيه الطقس" else "Weather alert deleted")
                }
                .onFailure {
                    onToast(if (isAr) "تعذر حذف التنبيه" else "Failed to delete alert")
                }
        }
    }

    fun deleteWeatherErrorLogAdmin(logId: String) {
        val repo = cloudRepoProvider() ?: return
        scope.launch {
            repo.deleteWeatherErrorLogAdmin(logId)
        }
    }

    fun cleanup() {
        connectivityMonitor?.unregister()
    }
}
