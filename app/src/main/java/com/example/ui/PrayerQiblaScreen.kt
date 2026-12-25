package com.example.ui

import android.Manifest
import android.annotation.SuppressLint
import android.content.pm.PackageManager
import android.location.Geocoder
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.LocationCity
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.NotificationsOff
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StarBorder
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.WifiOff
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.AsrMadhab
import com.example.data.OfflinePrayerCalculator
import com.example.data.PrayerAlarmScheduler
import com.example.data.PrayerCalcMethod
import com.example.data.QiblaSensorManager
import com.example.model.HighLatitudeRule
import com.example.model.WorldCity
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import kotlinx.coroutines.delay
import java.util.Locale
import java.util.TimeZone
import kotlin.math.abs

@SuppressLint("MissingPermission")
@Composable
fun PrayerQiblaScreen(
    viewModel: MainViewModel,
    onOpenImsakiyah: () -> Unit = {},
    onOpenAdhanSettings: () -> Unit = {},
    onOpenDiagnostics: () -> Unit = {}
) {
    val strings = appStrings()
    val isAr = strings.isArabic
    val context = LocalContext.current
    val prayerUi by viewModel.prayerTimesState.collectAsStateWithLifecycle()
    val activeCity by viewModel.activeCity.collectAsStateWithLifecycle()
    val citySettings by viewModel.activeCitySettings.collectAsStateWithLifecycle()
    val favoriteCities by viewModel.favoriteCities.collectAsStateWithLifecycle()
    val recentCities by viewModel.recentCities.collectAsStateWithLifecycle()
    val qiblaBearing by viewModel.qiblaBearing.collectAsStateWithLifecycle()
    val qiblaDistanceKm by viewModel.qiblaDistanceKm.collectAsStateWithLifecycle()
    val hijriDayOffset by viewModel.hijriDayOffset.collectAsStateWithLifecycle()
    val vmLocalClock by viewModel.localClock.collectAsStateWithLifecycle()

    val isCurrentFavorite = remember(favoriteCities, activeCity.id) {
        favoriteCities.any { it.id == activeCity.id }
    }

    val use24Hour = com.example.data.LocalUse24Hour.current

    // Live 1-second ticker for accurate countdown with seconds (HH:MM:SS) & local city clock
    var nowMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) {
            nowMillis = System.currentTimeMillis()
            delay(1000L)
        }
    }

    val liveClock = remember(nowMillis, activeCity.timeZoneId, hijriDayOffset, vmLocalClock.clockHealth) {
        com.example.data.LocalTimeEngine.buildSnapshot(
            cityTimeZoneId = activeCity.timeZoneId,
            hijriDayOffset = hijriDayOffset,
            nowMillis = nowMillis,
            lastKnownValidEpochMillis = 0L,
            autoTimeEnabled = vmLocalClock.clockHealth.autoTimeEnabled
        ).copy(clockHealth = vmLocalClock.clockHealth)
    }

    LaunchedEffect(liveClock.gregorianIso, activeCity.timeZoneId) {
        viewModel.refreshLocalTimeAndPrayers(context = context, forceRecalc = false)
    }

    val sensorManager = remember(context) { QiblaSensorManager(context) }
    val compassReading by sensorManager.compassReadingFlow().collectAsState(
        initial = com.example.data.CompassReading()
    )
    val deviceAzimuth = compassReading.azimuth
    val smoothQiblaRotation by animateFloatAsState(targetValue = qiblaBearing - deviceAzimuth, label = "qibla")
    val normalizedDiff = abs(((qiblaBearing - deviceAzimuth + 540f) % 360f) - 180f)
    val isAligned = compassReading.hasSensor && normalizedDiff <= 10f

    var showCityPicker by remember { mutableStateOf(false) }
    var showSettingsSheet by remember { mutableStateOf(false) }
    var showMonthlyCalendar by remember { mutableStateOf(false) }

    val notifLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) {
            PrayerAlarmScheduler.showPrayerNotification(
                context,
                PrayerAlarmScheduler.CHANNEL_ADHAN_DEFAULT,
                strings.adhanAlerts,
                if (isAr) "تم تفعيل تنبيهات الأذان والإقامة بنجاح" else "Adhan & Iqama alerts enabled"
            )
        }
    }

    fun applyLocationCoords(lat: Double, lng: Double, elevationMeters: Double = 0.0) {
        var cityNameAr = ""
        var cityNameEn = ""
        var countryAr = ""
        var countryEn = ""
        var countryCode = ""
        var regionAr = ""
        var regionEn = ""
        runCatching {
            val geocoder = Geocoder(context, if (isAr) Locale("ar") else Locale.US)
            @Suppress("DEPRECATION")
            val results = geocoder.getFromLocation(lat, lng, 1)
            val addr = results?.firstOrNull()
            if (addr != null) {
                val locality = addr.locality ?: addr.subAdminArea ?: addr.adminArea.orEmpty()
                cityNameAr = locality
                cityNameEn = locality
                countryAr = addr.countryName.orEmpty()
                countryEn = addr.countryName.orEmpty()
                countryCode = addr.countryCode.orEmpty()
                regionAr = addr.adminArea.orEmpty()
                regionEn = addr.adminArea.orEmpty()
            }
        }
        viewModel.applyGpsLocation(
            lat = lat,
            lng = lng,
            labelAr = cityNameAr,
            labelEn = cityNameEn,
            timeZoneId = TimeZone.getDefault().id,
            countryCode = countryCode,
            countryAr = countryAr,
            countryEn = countryEn,
            regionAr = regionAr,
            regionEn = regionEn,
            context = context,
            elevationMeters = elevationMeters
        )
        viewModel.showToast(if (isAr) "تم تحديث الموقع وتحديد مواقيت الصلاة" else "Location updated")
    }

    val locationLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { perms ->
        val granted = perms[Manifest.permission.ACCESS_FINE_LOCATION] == true || perms[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        if (granted) {
            val client = LocationServices.getFusedLocationProviderClient(context)
            client.getCurrentLocation(Priority.PRIORITY_BALANCED_POWER_ACCURACY, null)
                .addOnSuccessListener { loc ->
                    if (loc != null) {
                        applyLocationCoords(loc.latitude, loc.longitude, if (loc.hasAltitude()) loc.altitude else 0.0)
                    } else {
                        client.lastLocation.addOnSuccessListener { last ->
                            if (last != null) applyLocationCoords(last.latitude, last.longitude, if (last.hasAltitude()) last.altitude else 0.0)
                            else viewModel.showToast(if (isAr) "تعذّر الحصول على GPS، اختر مدينتك يدوياً" else "GPS unavailable, choose city manually")
                        }
                    }
                }
                .addOnFailureListener {
                    viewModel.showToast(if (isAr) "تعذّر تحديد الموقع عبر GPS" else "Failed to obtain GPS location")
                }
        } else {
            viewModel.showToast(if (isAr) "يرجى منح إذن الموقع أو اختيار مدينة يدوياً" else "Grant location permission or choose a city")
        }
    }

    val requestGps: () -> Unit = {
        locationLauncher.launch(
            arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION)
        )
    }

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = com.example.ui.components.NoorDesign.MaxContentWidth),
            contentPadding = PaddingValues(18.dp, 16.dp, 18.dp, 128.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
        // Title & Favorite star
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(strings.navPrayer, style = MaterialTheme.typography.headlineLarge, fontWeight = FontWeight.Bold)
                    Text(
                        text = listOf(
                            if (isAr) activeCity.nameAr else activeCity.nameEn,
                            if (isAr) activeCity.zoneAr else activeCity.zoneEn,
                            if (isAr) activeCity.countryAr else activeCity.countryEn
                        ).filter { it.isNotBlank() }.joinToString(" • "),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                IconButton(
                    onClick = { viewModel.toggleFavoriteCity(activeCity) },
                    modifier = Modifier.testTag("toggle_favorite_city_btn")
                ) {
                    Icon(
                        if (isCurrentFavorite) Icons.Filled.Star else Icons.Filled.StarBorder,
                        contentDescription = if (isAr) "حفظ المدينة المفضلة" else "Save Favorite City",
                        tint = if (isCurrentFavorite) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        // Device clock health warning banner (non-destructive)
        if (liveClock.clockHealth.isSuspicious) {
            item {
                ClockHealthWarningBanner(
                    health = liveClock.clockHealth,
                    isArabic = isAr
                )
            }
        }

        // Local offline clock + Gregorian/Hijri + Timezone match/DST readout
        item {
            LocalDateTimeStatusCard(
                snapshot = liveClock,
                use24Hour = use24Hour,
                isArabic = isAr
            )
        }

        // Quick Action Row: City Picker | GPS | Settings | Monthly Calendar
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                item {
                    OutlinedButton(onClick = { showCityPicker = true }, modifier = Modifier.testTag("select_city_btn")) {
                        Icon(Icons.Filled.LocationCity, null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(strings.selectCity, style = MaterialTheme.typography.labelSmall)
                    }
                }
                item {
                    Button(onClick = requestGps, modifier = Modifier.testTag("gps_location_btn")) {
                        Icon(Icons.Filled.MyLocation, null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("GPS", style = MaterialTheme.typography.labelSmall)
                    }
                }
                item {
                    OutlinedButton(onClick = onOpenAdhanSettings, modifier = Modifier.testTag("open_adhan_settings_btn")) {
                        Icon(Icons.Filled.NotificationsActive, null, modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.primary)
                        Spacer(Modifier.width(4.dp))
                        Text(if (isAr) "إعدادات الأذان" else "Adhan Alerts", style = MaterialTheme.typography.labelSmall)
                    }
                }
                item {
                    OutlinedButton(onClick = { showSettingsSheet = true }, modifier = Modifier.testTag("prayer_settings_btn")) {
                        Icon(Icons.Filled.Tune, null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(if (isAr) "إعدادات المدينة" else "Settings", style = MaterialTheme.typography.labelSmall)
                    }
                }
                item {
                    OutlinedButton(onClick = { showMonthlyCalendar = true }, modifier = Modifier.testTag("monthly_calendar_btn")) {
                        Icon(Icons.Filled.CalendarMonth, null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(if (isAr) "التقويم الشهري" else "Monthly", style = MaterialTheme.typography.labelSmall)
                    }
                }
                item {
                    OutlinedButton(onClick = onOpenImsakiyah, modifier = Modifier.testTag("prayer_open_imsakiyah_btn")) {
                        Icon(Icons.Filled.CalendarMonth, null, modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.secondary)
                        Spacer(Modifier.width(4.dp))
                        Text(if (isAr) "إمساكية رمضان" else "Imsakiyah", style = MaterialTheme.typography.labelSmall)
                    }
                }
                item {
                    OutlinedButton(onClick = onOpenDiagnostics, modifier = Modifier.testTag("prayer_open_diagnostics_btn")) {
                        Icon(Icons.Filled.Schedule, null, modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.primary)
                        Spacer(Modifier.width(4.dp))
                        Text(if (isAr) "التشخيص" else "Diagnostics", style = MaterialTheme.typography.labelSmall)
                    }
                }
            }
        }

        // Favorite or Recent Cities Quick-Switch Strip
        if (favoriteCities.isNotEmpty() || recentCities.isNotEmpty()) {
            item {
                val quickList = if (favoriteCities.isNotEmpty()) favoriteCities else recentCities.take(6)
                val isFavStrip = favoriteCities.isNotEmpty()
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(quickList, key = { "${if (isFavStrip) "fav" else "rec"}_${it.id}" }) { c ->
                        FilterChip(
                            selected = c.id == activeCity.id,
                            onClick = { viewModel.selectWorldCity(c, usesFallback = false, context = context) },
                            leadingIcon = {
                                Icon(
                                    if (isFavStrip) Icons.Filled.Star else Icons.Filled.History,
                                    null,
                                    modifier = Modifier.size(14.dp),
                                    tint = if (isFavStrip) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.primary
                                )
                            },
                            label = { Text(if (isAr) c.nameAr else c.nameEn, style = MaterialTheme.typography.labelSmall) }
                        )
                    }
                }
            }
        }

        when (val st = prayerUi) {
            is UiState.Loading -> item {
                Box(Modifier.fillMaxWidth().padding(40.dp), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
            }
            is UiState.Error -> item {
                Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(st.message, color = MaterialTheme.colorScheme.error)
                    Spacer(Modifier.height(8.dp))
                    Button(onClick = { viewModel.selectWorldCity(activeCity, context = context) }) {
                        Text(strings.retryBtn)
                    }
                }
            }
            is UiState.Success -> {
                val data = st.data
                val countdown = OfflinePrayerCalculator.computeNextPrayerCountdown(data, nowMillis)
                val nextLabel = when (countdown.prayerKey) {
                    "fajr" -> strings.fajr
                    "dhuhr" -> strings.dhuhr
                    "asr" -> strings.asr
                    "maghrib" -> strings.maghrib
                    else -> strings.isha
                }

                // Hero Next Prayer Countdown Card (LIVE HH:MM:SS)
                item {
                    Card(
                        shape = RoundedCornerShape(24.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primary),
                        modifier = Modifier.fillMaxWidth().testTag("prayer_live_countdown_card")
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(
                                    Brush.verticalGradient(
                                        listOf(
                                            MaterialTheme.colorScheme.primary,
                                            MaterialTheme.colorScheme.primary.copy(alpha = 0.86f)
                                        )
                                    )
                                )
                                .padding(18.dp)
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.Top) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = if (countdown.isTomorrow) {
                                                if (isAr) "الصلاة القادمة (غداً) • $nextLabel" else "Next Prayer (Tomorrow) • $nextLabel"
                                            } else {
                                                "${strings.nextPrayer} • $nextLabel"
                                            },
                                            style = MaterialTheme.typography.labelLarge,
                                            color = MaterialTheme.colorScheme.secondary
                                        )
                                        Text(
                                            text = countdown.formattedHms,
                                            style = MaterialTheme.typography.headlineLarge.copy(fontSize = 36.sp),
                                            color = MaterialTheme.colorScheme.onPrimary,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.testTag("prayer_countdown_hms_text")
                                        )
                                    }
                                    Surface(
                                        shape = RoundedCornerShape(14.dp),
                                        color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.14f)
                                    ) {
                                        Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp), horizontalAlignment = Alignment.End) {
                                            Text(nextLabel, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.secondary)
                                            Text(
                                                com.example.data.TimeDateFormatter.formatTime24String(countdown.prayerTime24, use24Hour, isAr),
                                                style = MaterialTheme.typography.titleMedium,
                                                color = MaterialTheme.colorScheme.onPrimary,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                    }
                                }

                                // Hijri + Gregorian + Timezone/DST Badges (always from local clock)
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Filled.Schedule, null, tint = MaterialTheme.colorScheme.secondary, modifier = Modifier.size(14.dp))
                                    Text(
                                        text = if (isAr) "${liveClock.hijri.formattedAr()} • ${liveClock.gregorianDisplayAr}"
                                        else "${liveClock.hijri.formattedEn()} • ${liveClock.gregorianDisplayEn}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.9f),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }

                                // Metadata pills: Coords | Timezone/DST | Calculation Method | High-Lat | Offline
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    item {
                                        MetadataPill(
                                            text = "${"%.3f".format(Locale.US, data.latitude)}, ${"%.3f".format(Locale.US, data.longitude)}"
                                        )
                                    }
                                    if (data.elevationMeters > 0.0) {
                                        item {
                                            MetadataPill(
                                                text = if (isAr) "الارتفاع: ${data.elevationMeters.toInt()} م"
                                                else "Elev: ${data.elevationMeters.toInt()} m"
                                            )
                                        }
                                    }
                                    if (data.districtAr.isNotBlank() && data.districtAr != data.cityLabelAr) {
                                        item {
                                            MetadataPill(
                                                text = if (isAr) "مديرية ${data.districtAr}" else "District: ${data.districtEn.ifBlank { data.districtAr }}"
                                            )
                                        }
                                    }
                                    item {
                                        MetadataPill(
                                            text = "${data.utcOffsetLabel}${if (data.isDstActive) " • DST" else ""}"
                                        )
                                    }
                                    item {
                                        MetadataPill(
                                            text = if (isAr) data.methodNameAr else data.methodNameEn
                                        )
                                    }
                                    item {
                                        val madhab = AsrMadhab.fromId(data.madhabId)
                                        MetadataPill(
                                            text = if (isAr) (if (madhab == AsrMadhab.HANAFI) "العصر: الحنفي" else "العصر: الجمهور")
                                            else (if (madhab == AsrMadhab.HANAFI) "Asr: Hanafi" else "Asr: Standard")
                                        )
                                    }
                                    if (data.isHighLatAdjusted) {
                                        val rule = HighLatitudeRule.fromId(data.highLatRuleId)
                                        item {
                                            MetadataPill(
                                                text = if (isAr) "خط عرض مرتفع: ${rule.nameAr}" else "High-Lat: ${rule.nameEn}"
                                            )
                                        }
                                    }
                                    if (data.isOfflineCalculated) {
                                        item {
                                            MetadataPill(
                                                text = if (isAr) "حساب محلي دون إنترنت" else "Offline Calculation",
                                                showOfflineIcon = true
                                            )
                                        }
                                    }
                                }

                                if (data.usesFallbackLocation) {
                                    Text(
                                        strings.locationFallbackNote,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.8f)
                                    )
                                }
                            }
                        }
                    }
                }

                // 5 Daily Prayers + Sunrise
                val rows = listOf(
                    Triple("fajr", strings.fajr, data.fajr),
                    Triple("sunrise", strings.sunrise, data.sunrise),
                    Triple("dhuhr", strings.dhuhr, data.dhuhr),
                    Triple("asr", strings.asr, data.asr),
                    Triple("maghrib", strings.maghrib, data.maghrib),
                    Triple("isha", strings.isha, data.isha)
                )
                items(rows) { (key, label, time24) ->
                    val enabled = citySettings.isPrayerEnabled(key)
                    val isNext = (key == countdown.prayerKey)
                    val offsetMin = citySettings.offsetFor(key)
                    val iqamaMin = citySettings.iqamaMinutesFor(key)
                    val displayTime = com.example.data.TimeDateFormatter.formatTime24String(time24, use24Hour, isAr)

                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = if (isNext) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerLowest
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(
                                width = if (isNext) 1.5.dp else 1.dp,
                                color = if (isNext) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline.copy(alpha = 0.45f),
                                shape = RoundedCornerShape(16.dp)
                            )
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text(
                                        label,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = if (isNext) FontWeight.Bold else FontWeight.SemiBold
                                    )
                                    if (offsetMin != 0) {
                                        Text(
                                            text = if (offsetMin > 0) "+$offsetMin د" else "$offsetMin د",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.secondary
                                        )
                                    }
                                }
                                if (key != "sunrise" && citySettings.iqamaEnabled) {
                                    Text(
                                        text = if (isAr) "الإقامة بعد $iqamaMin دقيقة" else "Iqama +$iqamaMin min",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            Text(
                                displayTime,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                            if (key != "sunrise") {
                                IconButton(
                                    onClick = {
                                        val next = !enabled
                                        viewModel.togglePrayerAdhanAlert(key, next, context)
                                        if (next && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                                            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
                                        ) {
                                            notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                        } else {
                                            viewModel.showToast(
                                                if (next) "$label: ${strings.adhanAlerts} ✓" else "$label: OFF"
                                            )
                                        }
                                    },
                                    modifier = Modifier.testTag("toggle_alert_$key")
                                ) {
                                    Icon(
                                        if (enabled) Icons.Filled.NotificationsActive else Icons.Filled.NotificationsOff,
                                        contentDescription = strings.adhanAlerts,
                                        tint = if (enabled) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            } else Spacer(Modifier.width(48.dp))
                        }
                    }
                }
            }
        }

        // Quick Calculation Method & Asr Madhab Switcher
        item {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f), RoundedCornerShape(18.dp))
                    .testTag("prayer_method_settings_card")
            ) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(Icons.Filled.Tune, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                            Text(
                                text = if (isAr) "طريقة الحساب والمذهب" else "Calculation Method & Madhab",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        TextButton(onClick = { showSettingsSheet = true }) {
                            Text(if (isAr) "المزيد (16)" else "All (16)", style = MaterialTheme.typography.labelSmall)
                        }
                    }
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(PrayerCalcMethod.entries) { method ->
                            FilterChip(
                                selected = citySettings.calcMethodId == method.id,
                                onClick = { viewModel.updatePrayerCalcMethod(method.id, context) },
                                label = {
                                    Text(
                                        if (isAr) method.nameAr else method.nameEn,
                                        style = MaterialTheme.typography.labelSmall
                                    )
                                },
                                modifier = Modifier.testTag("calc_method_${method.id}")
                            )
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        AsrMadhab.entries.forEach { madhab ->
                            FilterChip(
                                selected = citySettings.asrMadhabId == madhab.id,
                                onClick = { viewModel.updateAsrMadhab(madhab.id, context) },
                                label = {
                                    Text(
                                        if (isAr) madhab.nameAr else madhab.nameEn,
                                        style = MaterialTheme.typography.labelSmall
                                    )
                                },
                                modifier = Modifier.testTag("asr_madhab_${madhab.id}")
                            )
                        }
                    }
                }
            }
        }

        // Interactive Qibla Compass Card with distance to Makkah
        item {
            val primaryColor = MaterialTheme.colorScheme.primary
            val goldColor = MaterialTheme.colorScheme.secondary
            val outlineColor = MaterialTheme.colorScheme.outline

            Card(
                shape = RoundedCornerShape(26.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(
                        width = if (isAligned) 2.5.dp else 1.dp,
                        color = if (isAligned) goldColor else outlineColor.copy(alpha = 0.5f),
                        shape = RoundedCornerShape(26.dp)
                    )
                    .testTag("qibla_compass_card")
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(strings.qiblaCompass, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    Text(
                        text = "${strings.qiblaAngle}: ${qiblaBearing.toInt()}° • ${if (isAr) "المسافة للكعبة:" else "Distance:"} ${"%,.0f".format(Locale.US, qiblaDistanceKm)} km",
                        style = MaterialTheme.typography.labelLarge,
                        color = primaryColor
                    )
                    Spacer(Modifier.height(16.dp))

                    Box(modifier = Modifier.size(210.dp), contentAlignment = Alignment.Center) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val center = Offset(size.width / 2f, size.height / 2f)
                            val radius = size.minDimension / 2f - 10.dp.toPx()

                            drawCircle(color = outlineColor, radius = radius, center = center, style = Stroke(3.dp.toPx()))
                            drawCircle(color = primaryColor.copy(alpha = 0.08f), radius = radius - 6.dp.toPx(), center = center)

                            rotate(degrees = smoothQiblaRotation, pivot = center) {
                                val needle = Path().apply {
                                    moveTo(center.x, center.y - radius + 16.dp.toPx())
                                    lineTo(center.x - 14.dp.toPx(), center.y)
                                    lineTo(center.x + 14.dp.toPx(), center.y)
                                    close()
                                }
                                drawPath(needle, color = if (isAligned) goldColor else primaryColor)
                                val tail = Path().apply {
                                    moveTo(center.x, center.y + radius - 22.dp.toPx())
                                    lineTo(center.x - 9.dp.toPx(), center.y)
                                    lineTo(center.x + 9.dp.toPx(), center.y)
                                    close()
                                }
                                drawPath(tail, color = outlineColor)
                                drawCircle(color = goldColor, radius = 9.dp.toPx(), center = Offset(center.x, center.y - radius + 16.dp.toPx()))
                            }
                            drawCircle(color = Color.White, radius = 8.dp.toPx(), center = center)
                            drawCircle(color = primaryColor, radius = 5.dp.toPx(), center = center)
                        }
                    }

                    Spacer(Modifier.height(12.dp))
                    val accuracyText = when {
                        !compassReading.hasSensor -> if (isAr) "الجهاز لا يحتوي على مستشعر بوصلة مغناطيسي — اتبع زاوية القبلة (${qiblaBearing.toInt()}°)"
                        else "No magnetometer on device — follow Qibla bearing (${qiblaBearing.toInt()}°)"
                        compassReading.accuracy <= android.hardware.SensorManager.SENSOR_STATUS_ACCURACY_LOW ->
                            if (isAr) "دقة البوصلة منخفضة — حرّك الهاتف على شكل ∞ للمعايرة • فرق الزاوية ${normalizedDiff.toInt()}°"
                            else "Low accuracy — move device in figure-8 • Delta ${normalizedDiff.toInt()}°"
                        else -> if (isAr) "دقة المستشعر جيدة ✓ • فرق الزاوية ${normalizedDiff.toInt()}°"
                        else "Sensor accuracy good ✓ • Delta ${normalizedDiff.toInt()}°"
                    }
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = if (!compassReading.hasSensor || compassReading.accuracy <= android.hardware.SensorManager.SENSOR_STATUS_ACCURACY_LOW)
                            MaterialTheme.colorScheme.errorContainer
                        else MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
                    ) {
                        Text(
                            text = accuracyText,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            textAlign = TextAlign.Center
                        )
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = if (isAligned) strings.qiblaAligned else strings.compassTip,
                        style = MaterialTheme.typography.bodySmall,
                        color = if (isAligned) goldColor else MaterialTheme.colorScheme.onSurfaceVariant,
                        fontWeight = if (isAligned) FontWeight.Bold else FontWeight.Normal,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }
    }
    }

    if (showCityPicker) {
        CityPickerSheet(
            viewModel = viewModel,
            onDismiss = { showCityPicker = false },
            onSelectCity = { city: WorldCity ->
                showCityPicker = false
                viewModel.selectWorldCity(city, usesFallback = false, context = context)
            },
            onRequestGps = requestGps
        )
    }

    if (showSettingsSheet) {
        PrayerSettingsSheet(
            city = activeCity,
            initialSettings = citySettings,
            globalUse24Hour = use24Hour,
            onToggleGlobal24Hour = { is24 ->
                viewModel.updateTimeFormatPreference(
                    if (is24) com.example.data.TimeFormatPreference.HOUR_24
                    else com.example.data.TimeFormatPreference.HOUR_12,
                    context
                )
            },
            onDismiss = { showSettingsSheet = false },
            onSave = { updated ->
                showSettingsSheet = false
                viewModel.updateCitySettings(activeCity.id, updated, context)
                viewModel.showToast(if (isAr) "تم حفظ إعدادات ${activeCity.nameAr} وجدولة التنبيهات" else "Settings saved & alarms scheduled")
            }
        )
    }

    if (showMonthlyCalendar) {
        MonthlyCalendarSheet(
            city = activeCity,
            settings = citySettings,
            hijriDayOffset = hijriDayOffset,
            onDismiss = { showMonthlyCalendar = false }
        )
    }
}

@Composable
private fun MetadataPill(text: String, showOfflineIcon: Boolean = false) {
    Surface(
        shape = RoundedCornerShape(50),
        color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.14f)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            if (showOfflineIcon) {
                Icon(Icons.Filled.WifiOff, null, tint = MaterialTheme.colorScheme.secondary, modifier = Modifier.size(12.dp))
            }
            Text(text, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onPrimary, fontSize = 10.sp, maxLines = 1)
        }
    }
}
