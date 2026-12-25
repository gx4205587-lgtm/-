package com.example.ui

import android.Manifest
import android.annotation.SuppressLint
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Air
import androidx.compose.material.icons.filled.Cloud
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material.icons.filled.Thermostat
import androidx.compose.material.icons.filled.Thunderstorm
import androidx.compose.material.icons.filled.Umbrella
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material.icons.filled.WbTwilight
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.HadramawtRegionsDatabase
import com.example.data.LocalUse24Hour
import com.example.data.TimeDateFormatter
import com.example.model.DailyForecastPoint
import com.example.model.HourlyForecastPoint
import com.example.model.WeatherAlertItem
import com.example.model.WeatherAlertSeverity
import com.example.model.WeatherCodeInterpreter
import com.example.model.WeatherForecastBundle
import com.example.model.WorldCity
import com.example.ui.theme.Emerald900
import com.example.ui.theme.Emerald950
import com.example.ui.theme.LocalActiveSeason
import com.example.ui.theme.parseSeasonColor
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import java.util.Calendar
import java.util.TimeZone
import kotlin.math.roundToInt

private enum class WeatherCityFilter {
    ALL, HADRAMAWT_COAST, HADRAMAWT_VALLEY, YEMEN, FAVORITES
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun WeatherScreen(
    viewModel: MainViewModel,
    onBack: () -> Unit,
    onOpenNotificationSettings: () -> Unit = {},
    snackbarHostState: SnackbarHostState = remember { SnackbarHostState() }
) {
    BackHandler { onBack() }

    val context = LocalContext.current
    val strings = appStrings()
    val isArabic = strings.isArabic
    val use24Hour = LocalUse24Hour.current

    val weatherUi by viewModel.weather.weatherState.collectAsStateWithLifecycle()
    val activeAlerts by viewModel.weather.activeAlerts.collectAsStateWithLifecycle()
    val effectiveCity by viewModel.weather.effectiveWeatherCity.collectAsStateWithLifecycle()
    val prayerCity by viewModel.activeCity.collectAsStateWithLifecycle()
    val favoriteCities by viewModel.weather.weatherFavoriteCities.collectAsStateWithLifecycle()
    val trackedAlertIds by viewModel.weather.weatherTrackedAlertCityIds.collectAsStateWithLifecycle()
    val worldCities by viewModel.worldCities.collectAsStateWithLifecycle()
    val isOnline by viewModel.weather.isOnline.collectAsStateWithLifecycle()
    val appConfigUi by viewModel.appConfigState.collectAsStateWithLifecycle()
    val appConfig = (appConfigUi as? UiState.Success)?.data
    val weatherEnabled = appConfig?.weatherEnabled ?: true

    var showCityPicker by remember { mutableStateOf(false) }
    var showTrackedRegionsDialog by remember { mutableStateOf(false) }

    val activeSeason = LocalActiveSeason.current
    val seasonSpec = com.example.ui.theme.LocalSeasonalThemeSpec.current
    val heroStart = seasonSpec.heroStartColor
    val heroEnd = seasonSpec.heroEndColor
    val goldAccent = seasonSpec.accentColor

    @SuppressLint("MissingPermission")
    val gpsLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { perms ->
        val granted = perms[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            perms[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        if (granted) {
            val client = LocationServices.getFusedLocationProviderClient(context)
            client.getCurrentLocation(Priority.PRIORITY_BALANCED_POWER_ACCURACY, null)
                .addOnSuccessListener { loc ->
                    if (loc != null) {
                        viewModel.weather.applyGpsWeatherLocation(
                            lat = loc.latitude,
                            lng = loc.longitude,
                            worldCities = worldCities,
                            timeZoneId = TimeZone.getDefault().id
                        )
                    } else {
                        client.lastLocation.addOnSuccessListener { last ->
                            if (last != null) {
                                viewModel.weather.applyGpsWeatherLocation(
                                    lat = last.latitude,
                                    lng = last.longitude,
                                    worldCities = worldCities,
                                    timeZoneId = TimeZone.getDefault().id
                                )
                            } else {
                                viewModel.showToast(
                                    if (isArabic) "تعذّر الحصول على موقع GPS، اختر المدينة يدوياً"
                                    else "GPS unavailable, select your city manually"
                                )
                            }
                        }
                    }
                }
                .addOnFailureListener {
                    viewModel.showToast(
                        if (isArabic) "تعذّر تحديد الموقع عبر GPS" else "Failed to obtain GPS location"
                    )
                }
        } else {
            viewModel.showToast(
                if (isArabic) "تم إلغاء إذن الموقع؛ يمكنك اختيار المدينة من القائمة يدوياً"
                else "Location permission denied; pick a city manually"
            )
        }
    }

    val isFav = remember(favoriteCities, effectiveCity.id) {
        favoriteCities.any { it.id == effectiveCity.id }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = heroStart,
                    titleContentColor = Color.White,
                    navigationIconContentColor = Color.White,
                    actionIconContentColor = goldAccent
                ),
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("weather_back_btn")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = if (isArabic) "رجوع" else "Back"
                        )
                    }
                },
                title = {
                    Column {
                        Text(
                            text = if (isArabic) "الطقس والأحوال الجوية" else "Weather & Forecasts",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1
                        )
                        Text(
                            text = if (isArabic) effectiveCity.nameAr else effectiveCity.nameEn,
                            style = MaterialTheme.typography.labelSmall,
                            color = goldAccent,
                            maxLines = 1
                        )
                    }
                },
                actions = {
                    IconButton(
                        onClick = { viewModel.weather.toggleWeatherFavorite(effectiveCity) },
                        modifier = Modifier.testTag("weather_fav_btn")
                    ) {
                        Icon(
                            imageVector = if (isFav) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                            contentDescription = if (isArabic) "المفضلة" else "Favorite"
                        )
                    }
                    IconButton(
                        onClick = { showTrackedRegionsDialog = true },
                        modifier = Modifier.testTag("weather_tracked_alerts_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.NotificationsActive,
                            contentDescription = if (isArabic) "مدن التنبيهات" else "Alert Regions"
                        )
                    }
                    IconButton(
                        onClick = {
                            gpsLauncher.launch(
                                arrayOf(
                                    Manifest.permission.ACCESS_FINE_LOCATION,
                                    Manifest.permission.ACCESS_COARSE_LOCATION
                                )
                            )
                        },
                        modifier = Modifier.testTag("weather_gps_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.MyLocation,
                            contentDescription = if (isArabic) "تحديد الموقع تلقائياً" else "Detect Location via GPS"
                        )
                    }
                    IconButton(
                        onClick = { viewModel.weather.refreshWeather(forceRefresh = true) },
                        modifier = Modifier.testTag("weather_refresh_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Refresh,
                            contentDescription = if (isArabic) "تحديث الطقس" else "Refresh"
                        )
                    }
                }
            )
        }
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentAlignment = Alignment.TopCenter
        ) {
            if (!weatherEnabled) {
                Column(
                    modifier = Modifier
                        .widthIn(max = 600.dp)
                        .padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.CloudOff,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(48.dp)
                    )
                    Text(
                        text = if (isArabic) "تم إيقاف قسم الطقس مؤقتاً من لوحة الإدارة" else "Weather section is currently disabled by Admin",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
                return@Box
            }

            LazyColumn(
                modifier = Modifier
                    .widthIn(max = com.example.ui.components.NoorDesign.MaxContentWidth)
                    .fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 18.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(18.dp)
            ) {
                // City switcher & quick favorite bar
                item {
                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                OutlinedButton(
                                    onClick = { showCityPicker = true },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("weather_pick_city_btn")
                                ) {
                                    Icon(Icons.Filled.LocationOn, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        text = if (isArabic) {
                                            "تغيير المدينة (${effectiveCity.nameAr})"
                                        } else {
                                            "Change City (${effectiveCity.nameEn})"
                                        },
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                if (effectiveCity.id != prayerCity.id) {
                                    OutlinedButton(
                                        onClick = { viewModel.weather.syncWithPrayerCity() },
                                        modifier = Modifier.testTag("weather_sync_prayer_city_btn")
                                    ) {
                                        Icon(Icons.Filled.Sync, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text(if (isArabic) "مدينة الصلاة" else "Prayer City", maxLines = 1)
                                    }
                                }
                            }
                            if (favoriteCities.isNotEmpty()) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    favoriteCities.forEach { fav ->
                                        FilterChip(
                                            selected = fav.id == effectiveCity.id,
                                            onClick = { viewModel.weather.selectWeatherCity(fav) },
                                            label = { Text(if (isArabic) fav.nameAr else fav.nameEn, maxLines = 1) }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Weather State Content
                when (val state = weatherUi) {
                    is UiState.Loading -> {
                        item {
                            Card(
                                shape = RoundedCornerShape(22.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(24.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    CircularProgressIndicator(modifier = Modifier.size(26.dp))
                                    Text(
                                        text = if (isArabic) "جاري جلب التوقعات الحية من الرصد الجوي..." else "Loading live meteorological forecast...",
                                        style = MaterialTheme.typography.titleSmall
                                    )
                                }
                            }
                        }
                    }

                    is UiState.Error -> {
                        item {
                            Card(
                                shape = RoundedCornerShape(22.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("weather_error_card")
                            ) {
                                Column(
                                    modifier = Modifier.padding(18.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Icon(Icons.Filled.CloudOff, contentDescription = null)
                                        Text(
                                            text = if (isArabic) "تعذر جلب بيانات الطقس الحية" else "Unable to Load Live Weather",
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                    Text(
                                        text = state.message,
                                        style = MaterialTheme.typography.bodySmall
                                    )
                                    Button(
                                        onClick = { viewModel.weather.refreshWeather(forceRefresh = true) },
                                        modifier = Modifier.testTag("weather_error_retry_btn")
                                    ) {
                                        Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text(if (isArabic) "إعادة المحاولة" else "Retry")
                                    }
                                }
                            }
                        }
                    }

                    is UiState.Success -> {
                        val bundle = state.data
                        val tz = runCatching { TimeZone.getTimeZone(bundle.timeZoneId) }.getOrElse { TimeZone.getDefault() }

                        // Hero summary
                        item {
                            WeatherDetailHeroCard(
                                bundle = bundle,
                                heroStart = heroStart,
                                heroEnd = heroEnd,
                                goldAccent = goldAccent,
                                isArabic = isArabic,
                                use24Hour = use24Hour,
                                isOnline = isOnline,
                                timeZone = tz
                            )
                        }

                        // Active Weather Alerts Section
                        if (activeAlerts.isNotEmpty()) {
                            item {
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = if (isArabic) "التنبيهات والإنذارات الجوية" else "Active Weather Alerts",
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold
                                        )
                                        TextButton(onClick = onOpenNotificationSettings) {
                                            Text(if (isArabic) "إعدادات التنبيهات" else "Alert Settings")
                                        }
                                    }
                                    activeAlerts.forEach { alert ->
                                        WeatherAlertCard(
                                            alert = alert,
                                            isArabic = isArabic,
                                            use24Hour = use24Hour,
                                            timeZone = tz
                                        )
                                    }
                                }
                            }
                        }

                        // 24-Hour Hourly Forecast + Temperature Curve
                        if (bundle.hourly.isNotEmpty()) {
                            item {
                                val next24 = remember(bundle.hourly) { bundle.hourly.take(24) }
                                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Text(
                                        text = if (isArabic) "توقعات الطقس لكل ساعة (24 ساعة)" else "24-Hour Hourly Forecast",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.testTag("weather_24h_title")
                                    )
                                    HourlyTemperatureCurveCard(
                                        points = next24,
                                        lineColor = MaterialTheme.colorScheme.primary,
                                        accentColor = goldAccent,
                                        isArabic = isArabic,
                                        use24Hour = use24Hour
                                    )
                                    LazyRow(
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                        contentPadding = PaddingValues(vertical = 2.dp),
                                        modifier = Modifier.testTag("weather_hourly_row")
                                    ) {
                                        items(next24, key = { it.timeIso }) { point ->
                                            HourlyForecastCard(
                                                point = point,
                                                isArabic = isArabic,
                                                use24Hour = use24Hour
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        // 7-Day Daily Forecast
                        if (bundle.daily.isNotEmpty()) {
                            item {
                                val week = remember(bundle.daily) { bundle.daily.take(7) }
                                val globalMin = remember(week) { week.minOfOrNull { it.tempMinC } ?: 0.0 }
                                val globalMax = remember(week) { week.maxOfOrNull { it.tempMaxC } ?: 40.0 }
                                Card(
                                    shape = RoundedCornerShape(22.dp),
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
                                    border = BorderStroke(1.dp, goldAccent.copy(alpha = 0.4f)),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("weather_7day_card")
                                ) {
                                    Column(
                                        modifier = Modifier.padding(16.dp),
                                        verticalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Text(
                                            text = if (isArabic) "توقعات الأسبوع (7 أيام)" else "7-Day Daily Forecast",
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold
                                        )
                                        week.forEachIndexed { idx, day ->
                                            DailyForecastRow(
                                                day = day,
                                                index = idx,
                                                globalMin = globalMin,
                                                globalMax = globalMax,
                                                goldAccent = goldAccent,
                                                isArabic = isArabic,
                                                use24Hour = use24Hour
                                            )
                                            if (idx < week.lastIndex) {
                                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showCityPicker) {
        WeatherCityPickerDialog(
            worldCities = worldCities,
            favoriteCities = favoriteCities,
            selectedCity = effectiveCity,
            isArabic = isArabic,
            onSelectCity = { city ->
                viewModel.weather.selectWeatherCity(city)
                showCityPicker = false
            },
            onToggleFavorite = { city -> viewModel.weather.toggleWeatherFavorite(city) },
            onDismiss = { showCityPicker = false }
        )
    }

    if (showTrackedRegionsDialog) {
        WeatherTrackedRegionsDialog(
            worldCities = worldCities,
            favoriteCities = favoriteCities,
            effectiveCity = effectiveCity,
            trackedIds = trackedAlertIds,
            isArabic = isArabic,
            onToggleTrack = { cityId -> viewModel.weather.toggleTrackedAlertCity(cityId) },
            onOpenNotificationSettings = {
                showTrackedRegionsDialog = false
                onOpenNotificationSettings()
            },
            onDismiss = { showTrackedRegionsDialog = false }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun WeatherDetailHeroCard(
    bundle: WeatherForecastBundle,
    heroStart: Color,
    heroEnd: Color,
    goldAccent: Color,
    isArabic: Boolean,
    use24Hour: Boolean,
    isOnline: Boolean,
    timeZone: TimeZone
) {
    val unitDeg = if (isArabic) "°م" else "°C"
    val sunriseStr = TimeDateFormatter.formatTime24String(
        WeatherCodeInterpreter.extractHHmm(bundle.sunriseIso),
        use24Hour = use24Hour,
        isArabic = isArabic
    )
    val sunsetStr = TimeDateFormatter.formatTime24String(
        WeatherCodeInterpreter.extractHHmm(bundle.sunsetIso),
        use24Hour = use24Hour,
        isArabic = isArabic
    )
    val updatedStr = TimeDateFormatter.formatEpochDateTime(
        epochMs = bundle.updatedAtMs,
        timeZone = timeZone,
        use24Hour = use24Hour,
        isArabic = isArabic
    )

    Card(
        shape = RoundedCornerShape(24.dp),
        border = BorderStroke(1.2.dp, goldAccent.copy(alpha = 0.55f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("weather_hero_card")
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Brush.verticalGradient(listOf(heroStart, heroEnd)))
                    .padding(18.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (isArabic) bundle.cityNameAr else bundle.cityNameEn,
                                style = MaterialTheme.typography.headlineSmall,
                                color = Color.White,
                                fontWeight = FontWeight.Bold
                            )
                            if (bundle.regionAr.isNotBlank() || bundle.regionEn.isNotBlank()) {
                                Text(
                                    text = if (isArabic) bundle.regionAr else bundle.regionEn,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = goldAccent
                                )
                            }
                        }
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = heroStart.copy(alpha = 0.65f),
                            border = BorderStroke(1.dp, goldAccent.copy(alpha = 0.45f))
                        ) {
                            Text(
                                text = if (bundle.isFromCache || !isOnline) {
                                    if (isArabic) "وضع محفوظ" else "Cached"
                                } else {
                                    if (isArabic) "متصل مباشر" else "Live"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = goldAccent,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = weatherConditionIcon(bundle.conditionKind(), bundle.isDay),
                                contentDescription = bundle.conditionDescription(isArabic),
                                tint = goldAccent,
                                modifier = Modifier.size(48.dp)
                            )
                            Text(
                                text = "${bundle.tempC.roundToInt()}°",
                                fontSize = 46.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = Color.White
                            )
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = bundle.conditionDescription(isArabic),
                                style = MaterialTheme.typography.titleMedium,
                                color = Color.White,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = if (isArabic) {
                                    "العظمى ${bundle.tempMaxC.roundToInt()}$unitDeg • الصغرى ${bundle.tempMinC.roundToInt()}$unitDeg"
                                } else {
                                    "High ${bundle.tempMaxC.roundToInt()}$unitDeg • Low ${bundle.tempMinC.roundToInt()}$unitDeg"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White.copy(alpha = 0.88f)
                            )
                            Text(
                                text = if (isArabic) {
                                    "الإحساس الفعلي: ${bundle.feelsLikeC.roundToInt()}$unitDeg"
                                } else {
                                    "Feels like: ${bundle.feelsLikeC.roundToInt()}$unitDeg"
                                },
                                style = MaterialTheme.typography.labelMedium,
                                color = goldAccent
                            )
                        }
                    }

                    if (bundle.isFromCache) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.tertiaryContainer
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 10.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.CloudOff,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onTertiaryContainer,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = if (isArabic) "بيانات محفوظة — قد لا تكون محدثة" else "Cached data — may not be up to date",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onTertiaryContainer,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.surfaceContainerLowest)
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                FlowRow(
                    maxItemsInEachRow = 3,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    DetailMetricBox(
                        icon = Icons.Filled.WaterDrop,
                        label = if (isArabic) "الرطوبة" else "Humidity",
                        value = "${bundle.humidityPct}%",
                        modifier = Modifier.weight(1f)
                    )
                    DetailMetricBox(
                        icon = Icons.Filled.Air,
                        label = if (isArabic) "الرياح" else "Wind",
                        value = "${bundle.windSpeedKmh.roundToInt()} ${if (isArabic) "كم/س" else "km/h"} ${bundle.windDirectionLabel(isArabic)}",
                        modifier = Modifier.weight(1f)
                    )
                    DetailMetricBox(
                        icon = Icons.Filled.Umbrella,
                        label = if (isArabic) "احتمال المطر" else "Rain Chance",
                        value = "${bundle.precipProbPct}%",
                        modifier = Modifier.weight(1f)
                    )
                    DetailMetricBox(
                        icon = Icons.Filled.Cloud,
                        label = if (isArabic) "الغيوم" else "Cloud Cover",
                        value = "${bundle.cloudCoverPct}%",
                        modifier = Modifier.weight(1f)
                    )
                    DetailMetricBox(
                        icon = Icons.Filled.WbSunny,
                        label = if (isArabic) "الشروق" else "Sunrise",
                        value = sunriseStr,
                        modifier = Modifier.weight(1f)
                    )
                    DetailMetricBox(
                        icon = Icons.Filled.WbTwilight,
                        label = if (isArabic) "الغروب" else "Sunset",
                        value = sunsetStr,
                        modifier = Modifier.weight(1f)
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (isArabic) "آخر تحديث: $updatedStr" else "Last updated: $updatedStr",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = bundle.providerName,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }
    }
}

@Composable
private fun DetailMetricBox(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
                Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
            }
            Text(
                text = value,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun WeatherAlertCard(
    alert: WeatherAlertItem,
    isArabic: Boolean,
    use24Hour: Boolean,
    timeZone: TimeZone
) {
    val container = when (alert.severity) {
        WeatherAlertSeverity.SEVERE -> MaterialTheme.colorScheme.errorContainer
        WeatherAlertSeverity.HIGH -> MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.72f)
        WeatherAlertSeverity.MODERATE -> MaterialTheme.colorScheme.tertiaryContainer
        WeatherAlertSeverity.LOW -> MaterialTheme.colorScheme.secondaryContainer
    }
    val onContainer = when (alert.severity) {
        WeatherAlertSeverity.SEVERE, WeatherAlertSeverity.HIGH -> MaterialTheme.colorScheme.onErrorContainer
        WeatherAlertSeverity.MODERATE -> MaterialTheme.colorScheme.onTertiaryContainer
        WeatherAlertSeverity.LOW -> MaterialTheme.colorScheme.onSecondaryContainer
    }
    val expStr = TimeDateFormatter.formatEpochDateTime(alert.expiresAtMs, timeZone, use24Hour, isArabic)

    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = container),
        border = BorderStroke(1.dp, onContainer.copy(alpha = 0.25f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("weather_alert_item_${alert.id}")
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Filled.Warning, contentDescription = null, tint = onContainer, modifier = Modifier.size(18.dp))
                    Text(
                        text = if (isArabic) alert.titleAr else alert.titleEn,
                        style = MaterialTheme.typography.titleSmall,
                        color = onContainer,
                        fontWeight = FontWeight.Bold
                    )
                }
                Surface(
                    shape = RoundedCornerShape(50),
                    color = onContainer.copy(alpha = 0.14f)
                ) {
                    Text(
                        text = if (isArabic) alert.severity.labelAr else alert.severity.labelEn,
                        style = MaterialTheme.typography.labelSmall,
                        color = onContainer,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
            }
            Text(
                text = if (isArabic) alert.messageAr else alert.messageEn,
                style = MaterialTheme.typography.bodySmall,
                color = onContainer
            )
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.55f)
            ) {
                Text(
                    text = if (isArabic) alert.sourceLabelAr else alert.sourceLabelEn,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                )
            }
            Text(
                text = if (isArabic) "صالح حتى: $expStr" else "Valid until: $expStr",
                style = MaterialTheme.typography.labelSmall,
                color = onContainer.copy(alpha = 0.85f)
            )
        }
    }
}

@Composable
private fun HourlyTemperatureCurveCard(
    points: List<HourlyForecastPoint>,
    lineColor: Color,
    accentColor: Color,
    isArabic: Boolean,
    use24Hour: Boolean
) {
    if (points.size < 2) return
    val minT = remember(points) { points.minOf { it.tempC } }
    val maxT = remember(points) { points.maxOf { it.tempC } }
    val range = (maxT - minT).coerceAtLeast(1.0)
    val startLabel = TimeDateFormatter.formatTime24String(WeatherCodeInterpreter.extractHHmm(points.first().timeIso), use24Hour, isArabic)
    val midLabel = TimeDateFormatter.formatTime24String(WeatherCodeInterpreter.extractHHmm(points[points.size / 2].timeIso), use24Hour, isArabic)
    val endLabel = TimeDateFormatter.formatTime24String(WeatherCodeInterpreter.extractHHmm(points.last().timeIso), use24Hour, isArabic)

    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = if (isArabic) "منحنى درجات الحرارة خلال 24 ساعة" else "24-Hour Temperature Curve",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "${minT.roundToInt()}° .. ${maxT.roundToInt()}°",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold
                )
            }
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(92.dp)
            ) {
                val padX = 14f
                val padY = 16f
                val usableW = (size.width - padX * 2).coerceAtLeast(1f)
                val usableH = (size.height - padY * 2).coerceAtLeast(1f)

                val coords = points.mapIndexed { idx, p ->
                    val x = padX + (idx.toFloat() / (points.size - 1).coerceAtLeast(1)) * usableW
                    val ratio = ((p.tempC - minT) / range).toFloat()
                    val y = padY + (1f - ratio) * usableH
                    Offset(x, y)
                }

                val linePath = Path().apply {
                    coords.forEachIndexed { idx, pt ->
                        if (idx == 0) moveTo(pt.x, pt.y) else lineTo(pt.x, pt.y)
                    }
                }
                val fillPath = Path().apply {
                    addPath(linePath)
                    lineTo(coords.last().x, size.height)
                    lineTo(coords.first().x, size.height)
                    close()
                }

                drawPath(
                    path = fillPath,
                    brush = Brush.verticalGradient(
                        listOf(accentColor.copy(alpha = 0.28f), Color.Transparent)
                    )
                )
                drawPath(
                    path = linePath,
                    color = lineColor,
                    style = Stroke(width = 5f, cap = StrokeCap.Round)
                )
                coords.forEachIndexed { idx, pt ->
                    if (idx == 0 || idx == coords.lastIndex || idx % 4 == 0) {
                        drawCircle(color = accentColor, radius = 6f, center = pt)
                    }
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(startLabel, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(midLabel, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(endLabel, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@Composable
private fun HourlyForecastCard(
    point: HourlyForecastPoint,
    isArabic: Boolean,
    use24Hour: Boolean
) {
    val timeText = TimeDateFormatter.formatTime24String(
        WeatherCodeInterpreter.extractHHmm(point.timeIso),
        use24Hour = use24Hour,
        isArabic = isArabic
    )
    val kind = WeatherCodeInterpreter.kindForCode(point.weatherCode, point.windSpeedKmh)
    val hourNum = WeatherCodeInterpreter.extractHHmm(point.timeIso).substringBefore(":").toIntOrNull() ?: 12
    val isDayHour = hourNum in 6..18

    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (point.hasStormRisk) MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.45f)
            else MaterialTheme.colorScheme.surfaceContainerLowest
        ),
        border = BorderStroke(
            1.dp,
            if (point.hasStormRisk) MaterialTheme.colorScheme.error.copy(alpha = 0.55f)
            else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
        ),
        modifier = Modifier.width(106.dp)
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Text(
                text = timeText,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                maxLines = 1
            )
            Icon(
                imageVector = weatherConditionIcon(kind, isDayHour),
                contentDescription = WeatherCodeInterpreter.describeCode(point.weatherCode, isArabic, isDayHour),
                tint = if (point.hasStormRisk) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(26.dp)
            )
            Text(
                text = "${point.tempC.roundToInt()}°",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.ExtraBold
            )
            Text(
                text = "💧 ${point.precipProbPct}% • ☁️ ${point.cloudCoverPct}%",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1
            )
            Text(
                text = "${point.windSpeedKmh.roundToInt()} ${if (isArabic) "كم/س" else "km/h"}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1
            )
            if (point.hasStormRisk) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = MaterialTheme.colorScheme.error
                ) {
                    Text(
                        text = if (isArabic) "خطر عاصفة" else "Storm Risk",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onError,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                        maxLines = 1
                    )
                }
            }
        }
    }
}

@Composable
private fun DailyForecastRow(
    day: DailyForecastPoint,
    index: Int,
    globalMin: Double,
    globalMax: Double,
    goldAccent: Color,
    isArabic: Boolean,
    use24Hour: Boolean
) {
    val dayTitle = remember(day.dateIso, index, isArabic) {
        if (index == 0) {
            if (isArabic) "اليوم" else "Today"
        } else if (index == 1) {
            if (isArabic) "غداً" else "Tomorrow"
        } else {
            val parts = day.dateIso.split("-")
            val cal = Calendar.getInstance()
            if (parts.size == 3) {
                val y = parts[0].toIntOrNull()
                val m = parts[1].toIntOrNull()
                val d = parts[2].toIntOrNull()
                if (y != null && m != null && d != null) {
                    cal.set(y, m - 1, d)
                }
            }
            val namesAr = listOf("الأحد", "الإثنين", "الثلاثاء", "الأربعاء", "الخميس", "الجمعة", "السبت")
            val namesEn = listOf("Sun", "Mon", "Tue", "Wed", "Thu", "Fri", "Sat")
            val dow = (cal.get(Calendar.DAY_OF_WEEK) - 1).coerceIn(0, 6)
            if (isArabic) namesAr[dow] else namesEn[dow]
        }
    }

    val span = (globalMax - globalMin).coerceAtLeast(1.0)
    val startFrac = ((day.tempMinC - globalMin) / span).toFloat().coerceIn(0f, 1f)
    val endFrac = ((day.tempMaxC - globalMin) / span).toFloat().coerceIn(startFrac, 1f)
    val sunriseStr = TimeDateFormatter.formatTime24String(WeatherCodeInterpreter.extractHHmm(day.sunriseIso), use24Hour, isArabic)
    val sunsetStr = TimeDateFormatter.formatTime24String(WeatherCodeInterpreter.extractHHmm(day.sunsetIso), use24Hour, isArabic)
    val kind = WeatherCodeInterpreter.kindForCode(day.weatherCode, day.maxWindKmh)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        verticalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Column(modifier = Modifier.width(78.dp)) {
                Text(dayTitle, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, maxLines = 1)
                Text(day.dateIso, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
            }
            Icon(
                imageVector = weatherConditionIcon(kind, isDay = true),
                contentDescription = WeatherCodeInterpreter.describeCode(day.weatherCode, isArabic, true),
                tint = if (day.hasStormRisk) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(22.dp)
            )
            Text(
                text = "${day.tempMinC.roundToInt()}°",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            val barPrimary = MaterialTheme.colorScheme.primary
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(8.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(MaterialTheme.colorScheme.surfaceContainerHigh)
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val left = size.width * startFrac
                    val barW = (size.width * (endFrac - startFrac)).coerceAtLeast(10f)
                    drawRoundRect(
                        brush = Brush.horizontalGradient(listOf(barPrimary, goldAccent)),
                        topLeft = Offset(left, 0f),
                        size = androidx.compose.ui.geometry.Size(barW, size.height)
                    )
                }
            }
            Text(
                text = "${day.tempMaxC.roundToInt()}°",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = WeatherCodeInterpreter.describeCode(day.weatherCode, isArabic, true),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Text(
                text = "💧 ${day.precipProbPct}% • 💨 ${day.maxWindKmh.roundToInt()} • ☀ $sunriseStr / $sunsetStr",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1
            )
        }
        if (day.hasStormRisk) {
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = MaterialTheme.colorScheme.errorContainer
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(Icons.Filled.Thunderstorm, contentDescription = null, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(14.dp))
                    Text(
                        text = if (isArabic) "توقعات أمطار غزيرة أو عواصف/رياح نشطة" else "Potential storm, heavy rain or strong winds",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onErrorContainer
                    )
                }
            }
        }
    }
}

@Composable
private fun WeatherCityPickerDialog(
    worldCities: List<WorldCity>,
    favoriteCities: List<WorldCity>,
    selectedCity: WorldCity,
    isArabic: Boolean,
    onSelectCity: (WorldCity) -> Unit,
    onToggleFavorite: (WorldCity) -> Unit,
    onDismiss: () -> Unit
) {
    var query by remember { mutableStateOf("") }
    var filter by remember { mutableStateOf(WeatherCityFilter.ALL) }
    val favIds = remember(favoriteCities) { favoriteCities.map { it.id }.toSet() }

    val filtered = remember(worldCities, favoriteCities, query, filter) {
        val base = when (filter) {
            WeatherCityFilter.ALL -> worldCities
            WeatherCityFilter.HADRAMAWT_COAST -> worldCities.filter {
                it.zoneAr == HadramawtRegionsDatabase.ZONE_COAST_AR || it.id == "mukalla"
            }
            WeatherCityFilter.HADRAMAWT_VALLEY -> worldCities.filter {
                it.zoneAr == HadramawtRegionsDatabase.ZONE_VALLEY_DESERT_AR
            }
            WeatherCityFilter.YEMEN -> worldCities.filter { it.countryCode.equals("YE", ignoreCase = true) }
            WeatherCityFilter.FAVORITES -> favoriteCities
        }
        val q = query.trim().lowercase()
        if (q.isBlank()) base.take(120)
        else base.filter {
            it.nameAr.lowercase().contains(q) ||
                it.nameEn.lowercase().contains(q) ||
                it.districtAr.lowercase().contains(q) ||
                it.regionAr.lowercase().contains(q) ||
                it.regionEn.lowercase().contains(q) ||
                it.countryAr.lowercase().contains(q) ||
                it.countryEn.lowercase().contains(q)
        }.take(120)
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = if (isArabic) "اختيار المدينة والمنطقة" else "Choose City & Region",
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(430.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    singleLine = true,
                    leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                    placeholder = {
                        Text(
                            if (isArabic) "ابحث: المكلا، سيئون، تريم، نحولة، شبام..."
                            else "Search: Mukalla, Seiyun, Tarim, Nahulah..."
                        )
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("weather_city_search_input")
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    FilterChip(
                        selected = filter == WeatherCityFilter.ALL,
                        onClick = { filter = WeatherCityFilter.ALL },
                        label = { Text(if (isArabic) "الكل" else "All") }
                    )
                    FilterChip(
                        selected = filter == WeatherCityFilter.HADRAMAWT_COAST,
                        onClick = { filter = WeatherCityFilter.HADRAMAWT_COAST },
                        label = { Text(if (isArabic) "ساحل حضرموت" else "Coast") }
                    )
                    FilterChip(
                        selected = filter == WeatherCityFilter.HADRAMAWT_VALLEY,
                        onClick = { filter = WeatherCityFilter.HADRAMAWT_VALLEY },
                        label = { Text(if (isArabic) "وادي وصحراء حضرموت" else "Valley & Desert") }
                    )
                    FilterChip(
                        selected = filter == WeatherCityFilter.YEMEN,
                        onClick = { filter = WeatherCityFilter.YEMEN },
                        label = { Text(if (isArabic) "اليمن" else "Yemen") }
                    )
                    FilterChip(
                        selected = filter == WeatherCityFilter.FAVORITES,
                        onClick = { filter = WeatherCityFilter.FAVORITES },
                        label = { Text(if (isArabic) "المفضلة" else "Favorites") }
                    )
                }

                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    items(filtered, key = { it.id }) { city ->
                        val isSelected = city.id == selectedCity.id
                        val isCityFav = city.id in favIds
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (isSelected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerLow,
                            border = BorderStroke(
                                1.dp,
                                if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onSelectCity(city) }
                                .testTag("weather_city_row_${city.id}")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = if (isArabic) city.nameAr else city.nameEn,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                    val sub = buildString {
                                        if (city.zoneAr.isNotBlank()) {
                                            append(if (isArabic) city.zoneAr else city.zoneEn)
                                        } else if (city.regionAr.isNotBlank()) {
                                            append(if (isArabic) city.regionAr else city.regionEn)
                                        }
                                        val ctry = if (isArabic) city.countryAr else city.countryEn
                                        if (ctry.isNotBlank()) {
                                            if (isNotEmpty()) append(" • ")
                                            append(ctry)
                                        }
                                    }
                                    if (sub.isNotBlank()) {
                                        Text(
                                            text = sub,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                                IconButton(onClick = { onToggleFavorite(city) }) {
                                    Icon(
                                        imageVector = if (isCityFav) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                                        contentDescription = if (isArabic) "تفضيل" else "Toggle Favorite",
                                        tint = if (isCityFav) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(if (isArabic) "إغلاق" else "Close")
            }
        }
    )
}

@Composable
private fun WeatherTrackedRegionsDialog(
    worldCities: List<WorldCity>,
    favoriteCities: List<WorldCity>,
    effectiveCity: WorldCity,
    trackedIds: Set<String>,
    isArabic: Boolean,
    onToggleTrack: (String) -> Unit,
    onOpenNotificationSettings: () -> Unit,
    onDismiss: () -> Unit
) {
    val candidates = remember(worldCities, favoriteCities, effectiveCity) {
        val map = linkedMapOf<String, WorldCity>()
        map[effectiveCity.id] = effectiveCity
        favoriteCities.forEach { map[it.id] = it }
        worldCities.filter { it.countryCode == "YE" }.take(25).forEach { map[it.id] = it }
        map.values.toList()
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = if (isArabic) "تنبيهات المدن المتابعة" else "Tracked Alert Regions",
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(340.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = if (isArabic) {
                        "اختر المدن والمناطق التي ترغب في تلقي إشعارات الأحوال الجوية عنها عند صدور تنبيه فعلي."
                    } else {
                        "Select cities to receive weather notifications when severe conditions or admin advisories occur."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    items(candidates, key = { it.id }) { city ->
                        val checked = city.id in trackedIds || city.id == effectiveCity.id
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onToggleTrack(city.id) }
                                .padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Checkbox(
                                checked = checked,
                                onCheckedChange = { onToggleTrack(city.id) }
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (isArabic) city.nameAr else city.nameEn,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = if (isArabic) "${city.zoneAr.ifBlank { city.regionAr }} • ${city.countryAr}"
                                    else "${city.zoneEn.ifBlank { city.regionEn }} • ${city.countryEn}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
                OutlinedButton(
                    onClick = onOpenNotificationSettings,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(if (isArabic) "إعدادات صوت وإشعارات الطقس" else "Notification Sound & Toggle")
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(if (isArabic) "تم" else "Done")
            }
        }
    )
}
