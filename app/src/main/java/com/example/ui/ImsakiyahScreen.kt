package com.example.ui

import android.Manifest
import android.annotation.SuppressLint
import android.content.pm.PackageManager
import android.location.Geocoder
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.BookmarkAdded
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.LocationCity
import androidx.compose.material.icons.filled.NightsStay
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.filled.WbTwilight
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathOperation
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.AsrMadhab
import com.example.data.ImsakiyahExporter
import com.example.data.OfflinePrayerCalculator
import com.example.data.PrayerCalcMethod
import com.example.model.CityPrayerSettings
import com.example.model.HighLatitudeRule
import com.example.model.ImsakiyahCalculator
import com.example.model.ImsakiyahDayRow
import com.example.model.ImsakiyahSchedule
import com.example.model.WorldCity
import com.example.ui.theme.AmiriFontFamily
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale
import java.util.TimeZone

@SuppressLint("MissingPermission")
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ImsakiyahScreen(
    viewModel: MainViewModel,
    onBack: () -> Unit,
    snackbarHostState: SnackbarHostState = remember { SnackbarHostState() }
) {
    val strings = appStrings()
    val isAr = strings.isArabic
    val use24Hour = com.example.data.LocalUse24Hour.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val activeCity by viewModel.activeCity.collectAsStateWithLifecycle()
    val activeCitySettings by viewModel.activeCitySettings.collectAsStateWithLifecycle()
    val appConfigUi by viewModel.appConfigState.collectAsStateWithLifecycle()
    val appConfig = (appConfigUi as? UiState.Success)?.data

    val imsakLeadMin by viewModel.imsakLeadMinutes.collectAsStateWithLifecycle()
    val suhoorAlertEnabled by viewModel.suhoorAlertEnabled.collectAsStateWithLifecycle()
    val suhoorWakeLeadMin by viewModel.suhoorWakeLeadMin.collectAsStateWithLifecycle()
    val iftarAlertEnabled by viewModel.iftarAlertEnabled.collectAsStateWithLifecycle()
    val preMaghribAlertMin by viewModel.preMaghribAlertMin.collectAsStateWithLifecycle()
    val savedOfflineList by viewModel.savedOfflineImsakiyahs.collectAsStateWithLifecycle()

    var showCityPicker by remember { mutableStateOf(false) }
    var showSettingsSheet by remember { mutableStateOf(false) }
    var isExporting by remember { mutableStateOf(false) }
    var viewingSavedSchedule by remember { mutableStateOf<ImsakiyahSchedule?>(null) }

    BackHandler { onBack() }

    LaunchedEffect(Unit) {
        viewModel.loadSavedOfflineImsakiyahs(context)
    }

    // Live 1-second ticker for exact countdown to Imsak / Iftar
    var nowMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) {
            nowMillis = System.currentTimeMillis()
            delay(1000L)
        }
    }

    val effectiveImsakLead = remember(imsakLeadMin, appConfig?.imsakOffsetMinutes) {
        imsakLeadMin
    }

    val computedSchedule = remember(
        activeCity,
        activeCitySettings,
        effectiveImsakLead,
        appConfig?.ramadanStartDate,
        appConfig?.ramadanEndDate,
        appConfig?.ramadanConfirmed,
        appConfig?.imsakiyahMethodApproved,
        appConfig?.imsakiyahMethodNoteAr,
        appConfig?.imsakiyahMethodNoteEn,
        nowMillis / 60_000L
    ) {
        ImsakiyahCalculator.generateSchedule(
            city = activeCity,
            settings = activeCitySettings,
            imsakMinutesBeforeFajr = effectiveImsakLead,
            adminStartDateIso = appConfig?.ramadanStartDate.orEmpty(),
            adminEndDateIso = appConfig?.ramadanEndDate.orEmpty(),
            adminConfirmed = appConfig?.ramadanConfirmed == true,
            adminMethodApproved = appConfig?.imsakiyahMethodApproved == true,
            adminMethodNoteAr = appConfig?.imsakiyahMethodNoteAr.orEmpty(),
            adminMethodNoteEn = appConfig?.imsakiyahMethodNoteEn.orEmpty(),
            nowMillis = nowMillis
        )
    }

    val schedule = viewingSavedSchedule ?: computedSchedule

    // Automatically keep local offline cache & Suhoor/Iftar/pre-Maghrib alerts in sync
    LaunchedEffect(
        computedSchedule.cityId,
        computedSchedule.methodId,
        computedSchedule.startDateIso,
        computedSchedule.imsakMinutesBeforeFajr,
        suhoorAlertEnabled,
        suhoorWakeLeadMin,
        iftarAlertEnabled,
        preMaghribAlertMin
    ) {
        viewModel.saveImsakiyahOffline(context, computedSchedule, silent = true)
        viewModel.syncImsakiyahAlerts(context, computedSchedule)
    }

    val countdown = remember(schedule, nowMillis) {
        ImsakiyahCalculator.computeLiveCountdown(schedule, nowMillis)
    }

    val isSavedForActive = remember(savedOfflineList, schedule.cityId, schedule.hijriYear) {
        savedOfflineList.any { it.cityId == schedule.cityId && it.hijriYear == schedule.hijriYear }
    }

    val adminApprovedMethodId = appConfig?.imsakiyahApprovedMethodId.orEmpty()
    val showAdminMethodSuggestion = viewingSavedSchedule == null &&
        adminApprovedMethodId.isNotBlank() &&
        adminApprovedMethodId != activeCitySettings.calcMethodId

    val listState = rememberLazyListState()
    LaunchedEffect(schedule.cityId, schedule.days.size) {
        val todayIdx = schedule.days.indexOfFirst { it.isToday }
        if (todayIdx > 0) {
            listState.animateScrollToItem((todayIdx + 4).coerceAtLeast(0))
        }
    }

    val hScroll = rememberScrollState()

    val locationLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { perms ->
        val granted = perms[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            perms[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        if (granted) {
            val client = LocationServices.getFusedLocationProviderClient(context)
            client.getCurrentLocation(Priority.PRIORITY_BALANCED_POWER_ACCURACY, null)
                .addOnSuccessListener { loc ->
                    if (loc != null) {
                        var cityAr = ""; var cityEn = ""; var cAr = ""; var cEn = ""; var cc = ""; var rAr = ""; var rEn = ""
                        runCatching {
                            @Suppress("DEPRECATION")
                            val addr = Geocoder(context, if (isAr) Locale("ar") else Locale.US)
                                .getFromLocation(loc.latitude, loc.longitude, 1)?.firstOrNull()
                            if (addr != null) {
                                val locName = addr.locality ?: addr.subAdminArea ?: addr.adminArea.orEmpty()
                                cityAr = locName; cityEn = locName
                                cAr = addr.countryName.orEmpty(); cEn = addr.countryName.orEmpty()
                                cc = addr.countryCode.orEmpty()
                                rAr = addr.adminArea.orEmpty(); rEn = addr.adminArea.orEmpty()
                            }
                        }
                        viewingSavedSchedule = null
                        viewModel.applyGpsLocation(loc.latitude, loc.longitude, cityAr, cityEn, TimeZone.getDefault().id, cc, cAr, cEn, rAr, rEn, context)
                    }
                }
        }
    }

    Scaffold(
        modifier = Modifier.safeDrawingPadding(),
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = if (isAr) "إمساكية رمضان ${schedule.hijriYear} هـ" else "Ramadan ${schedule.hijriYear} Imsakiyah",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1
                        )
                        Text(
                            text = if (isAr) "${schedule.cityNameAr} • ${schedule.countryAr}" else "${schedule.cityNameEn}, ${schedule.countryEn}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("imsakiyah_back_btn")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = strings.closeBtn)
                    }
                },
                actions = {
                    IconButton(onClick = { showCityPicker = true }, modifier = Modifier.testTag("imsakiyah_city_btn")) {
                        Icon(Icons.Filled.LocationCity, contentDescription = strings.selectCity, tint = MaterialTheme.colorScheme.primary)
                    }
                    IconButton(onClick = { showSettingsSheet = true }, modifier = Modifier.testTag("imsakiyah_settings_btn")) {
                        Icon(Icons.Filled.Tune, contentDescription = if (isAr) "إعدادات الحساب والتنبيهات" else "Calculation & Alerts")
                    }
                }
            )
        }
    ) { padding ->
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(bottom = 36.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // 1. Hero Countdown & Suhoor/Iftar Spotlight Card
            item {
                val seasonSpec = com.example.ui.theme.LocalSeasonalThemeSpec.current
                val gold = seasonSpec.accentColor
                val warmAmber = androidx.compose.ui.graphics.lerp(gold, Color.White, 0.25f)
                val heroShape = RoundedCornerShape(24.dp)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp)
                        .clip(heroShape)
                        .background(Brush.linearGradient(listOf(seasonSpec.heroStartColor, seasonSpec.heroEndColor, androidx.compose.ui.graphics.lerp(seasonSpec.heroStartColor, Color.Black, 0.2f))))
                        .border(1.2.dp, gold.copy(alpha = 0.58f), heroShape)
                        .testTag("imsakiyah_hero_card")
                ) {
                    Canvas(modifier = Modifier.matchParentSize()) {
                        val mc = Offset(size.width * 0.11f, size.height * 0.20f)
                        val mr = 24f
                        val outer = Path().apply { addOval(Rect(mc.x - mr, mc.y - mr, mc.x + mr, mc.y + mr)) }
                        val inner = Path().apply { addOval(Rect(mc.x + mr * 0.35f - mr * 0.8f, mc.y - mr * 0.14f - mr * 0.8f, mc.x + mr * 0.35f + mr * 0.8f, mc.y - mr * 0.14f + mr * 0.8f)) }
                        drawPath(Path.combine(PathOperation.Difference, outer, inner), color = gold.copy(alpha = 0.26f))
                    }

                    Column(
                        modifier = Modifier.fillMaxWidth().padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = if (countdown.currentDayNumber > 0 || schedule.isDateConfirmed) gold.copy(alpha = 0.22f)
                                else Color.White.copy(alpha = 0.12f),
                                modifier = Modifier.border(1.dp, gold.copy(alpha = 0.55f), RoundedCornerShape(50))
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    if (schedule.isDateConfirmed) {
                                        Icon(Icons.Filled.Verified, null, tint = gold, modifier = Modifier.size(13.dp))
                                    }
                                    Text(
                                        text = when {
                                            countdown.currentDayNumber > 0 ->
                                                if (isAr) "اليوم ${countdown.currentDayNumber} من رمضان" else "Day ${countdown.currentDayNumber} of Ramadan"
                                            schedule.isDateConfirmed ->
                                                if (isAr) "موعد مؤكد رسمياً" else "Officially Confirmed"
                                            else ->
                                                if (isAr) "تاريخ تقديري قابل للتعديل" else "Estimated Date"
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (countdown.currentDayNumber > 0 || schedule.isDateConfirmed) gold else warmAmber,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                            Text(
                                text = ImsakiyahCalculator.formatDuration(countdown.fastingDurationMinutes, isAr).let {
                                    if (isAr) "الصيام: $it" else "Fast: $it"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White.copy(alpha = 0.85f)
                            )
                        }

                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = if (isAr) countdown.labelAr else countdown.labelEn,
                                style = MaterialTheme.typography.labelMedium,
                                color = Color.White.copy(alpha = 0.85f)
                            )
                            Text(
                                text = countdown.formattedHms,
                                fontFamily = AmiriFontFamily,
                                fontSize = 36.sp,
                                fontWeight = FontWeight.Bold,
                                color = gold,
                                modifier = Modifier.testTag("imsakiyah_countdown_hms")
                            )
                        }

                        if (countdown.isFastingNow) {
                            LinearProgressIndicator(
                                progress = { countdown.fastingProgress },
                                modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(50)),
                                color = gold,
                                trackColor = Color.White.copy(alpha = 0.16f)
                            )
                        }

                        // Suhoor (Imsak) & Iftar (Maghrib) Spotlight Pair
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = Color(0xFF0E3A2F).copy(alpha = 0.88f),
                                modifier = Modifier
                                    .weight(1f)
                                    .border(1.dp, Color(0xFF4FB294).copy(alpha = 0.55f), RoundedCornerShape(16.dp))
                            ) {
                                Column(
                                    modifier = Modifier.padding(10.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Icon(Icons.Filled.NightsStay, null, tint = Color(0xFF8BE2C7), modifier = Modifier.size(14.dp))
                                        Text(
                                            if (isAr) "السحور / الإمساك" else "Suhoor / Imsak",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = Color(0xFFC2F5E5)
                                        )
                                    }
                                    Text(
                                        com.example.data.TimeDateFormatter.formatTime24String(countdown.suhoorTime24, use24Hour, isAr),
                                        style = MaterialTheme.typography.titleLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White
                                    )
                                }
                            }
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = Color(0xFF4E3B0C).copy(alpha = 0.82f),
                                modifier = Modifier
                                    .weight(1f)
                                    .border(1.dp, gold.copy(alpha = 0.7f), RoundedCornerShape(16.dp))
                            ) {
                                Column(
                                    modifier = Modifier.padding(10.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Icon(Icons.Filled.WbTwilight, null, tint = gold, modifier = Modifier.size(14.dp))
                                        Text(
                                            if (isAr) "الإفطار / المغرب" else "Iftar / Maghrib",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = warmAmber
                                        )
                                    }
                                    Text(
                                        com.example.data.TimeDateFormatter.formatTime24String(countdown.iftarTime24, use24Hour, isAr),
                                        style = MaterialTheme.typography.titleLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 2. Quick Actions Row: City | Save Offline | Share PNG | Share PDF | Print | Settings
            item {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    item {
                        ImsakActionChip(
                            icon = Icons.Filled.LocationCity,
                            label = if (isAr) "تغيير المدينة" else "City",
                            tag = "imsakiyah_change_city_chip",
                            onClick = { showCityPicker = true }
                        )
                    }
                    item {
                        ImsakActionChip(
                            icon = if (isSavedForActive) Icons.Filled.BookmarkAdded else Icons.Filled.Save,
                            label = if (isAr) (if (isSavedForActive) "محفوظة أوفلاين" else "حفظ أوفلاين") else (if (isSavedForActive) "Saved Offline" else "Save Offline"),
                            tag = "imsakiyah_save_offline_chip",
                            highlighted = isSavedForActive,
                            onClick = { viewModel.saveImsakiyahOffline(context, schedule, silent = false) }
                        )
                    }
                    item {
                        ImsakActionChip(
                            icon = Icons.Filled.Image,
                            label = if (isAr) "صورة" else "Image",
                            tag = "imsakiyah_share_img_chip",
                            onClick = {
                                if (!isExporting) {
                                    isExporting = true
                                    scope.launch {
                                        val ok = withContext(Dispatchers.IO) {
                                            runCatching { ImsakiyahExporter.shareAsImage(context, schedule, isAr, use24Hour) }.isSuccess
                                        }
                                        isExporting = false
                                        if (!ok) viewModel.showToast(if (isAr) "تعذر إنشاء الصورة" else "Image export failed")
                                    }
                                }
                            }
                        )
                    }
                    item {
                        ImsakActionChip(
                            icon = Icons.Filled.PictureAsPdf,
                            label = "PDF",
                            tag = "imsakiyah_share_pdf_chip",
                            onClick = {
                                if (!isExporting) {
                                    isExporting = true
                                    scope.launch {
                                        val ok = withContext(Dispatchers.IO) {
                                            runCatching { ImsakiyahExporter.shareAsPdf(context, schedule, isAr, use24Hour) }.isSuccess
                                        }
                                        isExporting = false
                                        if (!ok) viewModel.showToast(if (isAr) "تعذر إنشاء PDF" else "PDF export failed")
                                    }
                                }
                            }
                        )
                    }
                    item {
                        ImsakActionChip(
                            icon = Icons.Filled.Print,
                            label = if (isAr) "طباعة" else "Print",
                            tag = "imsakiyah_print_chip",
                            onClick = {
                                scope.launch {
                                    withContext(Dispatchers.IO) {
                                        runCatching { ImsakiyahExporter.generatePdfFile(context, schedule, isAr, use24Hour) }
                                    }
                                    runCatching { ImsakiyahExporter.printSchedule(context, schedule, isAr, use24Hour) }
                                        .onFailure { viewModel.showToast(if (isAr) "تعذر فتح الطباعة" else "Print unavailable") }
                                }
                            }
                        )
                    }
                    item {
                        ImsakActionChip(
                            icon = Icons.Filled.NotificationsActive,
                            label = if (isAr) "التنبيهات والحساب" else "Alerts & Method",
                            tag = "imsakiyah_alerts_chip",
                            onClick = { showSettingsSheet = true }
                        )
                    }
                }
            }

            // 3. Calculation Method & Official Note Card
            item {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                        .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f), RoundedCornerShape(16.dp))
                ) {
                    Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp), modifier = Modifier.weight(1f)) {
                                if (schedule.isAdminMethodApproved) {
                                    Icon(Icons.Filled.Verified, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
                                }
                                Text(
                                    text = if (isAr) schedule.methodNameAr else schedule.methodNameEn,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Text(
                                text = schedule.timeZoneId,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        Text(
                            text = if (isAr) {
                                "الإحداثيات: ${"%.2f".format(Locale.US, schedule.latitude)}, ${"%.2f".format(Locale.US, schedule.longitude)} • الإمساك قبل الفجر بـ ${schedule.imsakMinutesBeforeFajr} د • من ${schedule.startDateIso} إلى ${schedule.endDateIso}"
                            } else {
                                "Coords: ${"%.2f".format(Locale.US, schedule.latitude)}, ${"%.2f".format(Locale.US, schedule.longitude)} • Imsak -${schedule.imsakMinutesBeforeFajr}m • ${schedule.startDateIso} to ${schedule.endDateIso}"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        val note = if (isAr) schedule.adminMethodNoteAr else schedule.adminMethodNoteEn
                        if (note.isNotBlank()) {
                            Text(note, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                        }
                        if (!schedule.isDateConfirmed) {
                            Text(
                                text = if (isAr) "تاريخ بداية رمضان تقديري وفق التقويم الهجري، ويُحدّث فور الإعلان الرسمي."
                                else "Start date is estimated via Hijri calendar and updates upon official announcement.",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.secondary
                            )
                        }
                        if (showAdminMethodSuggestion) {
                            val approvedMethod = PrayerCalcMethod.fromId(adminApprovedMethodId)
                            TextButton(
                                onClick = {
                                    viewModel.updateCitySettings(
                                        activeCity.id,
                                        activeCitySettings.copy(calcMethodId = approvedMethod.id),
                                        context
                                    )
                                    viewModel.showToast(
                                        if (isAr) "تم تطبيق الطريقة المعتمدة: ${approvedMethod.nameAr}"
                                        else "Applied approved method: ${approvedMethod.nameEn}"
                                    )
                                },
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                            ) {
                                Icon(Icons.Filled.Verified, null, modifier = Modifier.size(15.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(
                                    if (isAr) "تطبيق الطريقة المعتمدة إدارياً: ${approvedMethod.nameAr}"
                                    else "Apply admin-approved method: ${approvedMethod.nameEn}",
                                    style = MaterialTheme.typography.labelSmall
                                )
                            }
                        }
                    }
                }
            }

            // 4. Saved Offline City Imsakiyah Switcher
            if (savedOfflineList.isNotEmpty()) {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = if (isAr) "الإمساكيات المحفوظة دون إنترنت (${savedOfflineList.size})" else "Saved Offline Schedules (${savedOfflineList.size})",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 16.dp)
                        )
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 16.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            item {
                                FilterChip(
                                    selected = viewingSavedSchedule == null,
                                    onClick = { viewingSavedSchedule = null },
                                    label = { Text(if (isAr) "المدينة الحالية" else "Live City", style = MaterialTheme.typography.labelSmall) }
                                )
                            }
                            items(savedOfflineList, key = { "${it.cityId}_${it.hijriYear}" }) { saved ->
                                val isSel = viewingSavedSchedule?.cityId == saved.cityId && viewingSavedSchedule?.hijriYear == saved.hijriYear
                                FilterChip(
                                    selected = isSel,
                                    onClick = { viewingSavedSchedule = if (isSel) null else saved },
                                    label = {
                                        Text(
                                            "${if (isAr) saved.cityNameAr else saved.cityNameEn} (${saved.hijriYear})",
                                            style = MaterialTheme.typography.labelSmall
                                        )
                                    },
                                    trailingIcon = if (saved.cityId != activeCity.id) {
                                        {
                                            Icon(
                                                Icons.Filled.DeleteOutline,
                                                contentDescription = "Delete",
                                                modifier = Modifier
                                                    .size(16.dp)
                                                    .clickable {
                                                        if (isSel) viewingSavedSchedule = null
                                                        viewModel.deleteOfflineImsakiyah(context, saved.cityId, saved.hijriYear)
                                                    }
                                            )
                                        }
                                    } else null
                                )
                            }
                        }
                    }
                }
            }

            // 5. Full Ramadan Schedule Table Header
            item {
                Row(
                    modifier = Modifier
                        .padding(horizontal = 12.dp)
                        .horizontalScroll(hScroll)
                        .clip(RoundedCornerShape(topStart = 14.dp, topEnd = 14.dp))
                        .background(MaterialTheme.colorScheme.primary)
                        .padding(vertical = 10.dp, horizontal = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val timeColW = if (use24Hour) 62.dp else if (isAr) 84.dp else 74.dp
                    TableHeaderCell(if (isAr) "يوم" else "Day", 42.dp)
                    TableHeaderCell(if (isAr) "التاريخ" else "Date", 88.dp)
                    TableHeaderCell(if (isAr) "الإمساك" else "Imsak", timeColW, Color(0xFF9DF0D5))
                    TableHeaderCell(if (isAr) "الفجر" else "Fajr", timeColW)
                    TableHeaderCell(if (isAr) "الشروق" else "Sun", timeColW)
                    TableHeaderCell(if (isAr) "الظهر" else "Dhuhr", timeColW)
                    TableHeaderCell(if (isAr) "العصر" else "Asr", timeColW)
                    TableHeaderCell(if (isAr) "المغرب" else "Maghrib", timeColW + 2.dp, Color(0xFFFFE08A))
                    TableHeaderCell(if (isAr) "العشاء" else "Isha", timeColW)
                }
            }

            // 6. Full 29/30-Day Rows
            items(schedule.days, key = { it.dayNumber }) { row ->
                ImsakiyahTableRow(
                    row = row,
                    isAr = isAr,
                    use24Hour = use24Hour,
                    hScroll = hScroll
                )
            }
        }
    }

    if (showCityPicker) {
        CityPickerSheet(
            viewModel = viewModel,
            onDismiss = { showCityPicker = false },
            onSelectCity = { city ->
                viewingSavedSchedule = null
                viewModel.selectWorldCity(city, usesFallback = false, context = context)
                showCityPicker = false
            },
            onRequestGps = {
                locationLauncher.launch(
                    arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION)
                )
            }
        )
    }

    if (showSettingsSheet) {
        ImsakiyahSettingsSheet(
            city = activeCity,
            initialCitySettings = activeCitySettings,
            initialImsakLead = imsakLeadMin,
            initialSuhoorEnabled = suhoorAlertEnabled,
            initialSuhoorWakeMin = suhoorWakeLeadMin,
            initialIftarEnabled = iftarAlertEnabled,
            initialPreMaghribMin = preMaghribAlertMin,
            onDismiss = { showSettingsSheet = false },
            onApply = { updatedCitySettings, leadMin, suhoorOn, wakeMin, iftarOn, preMagMin ->
                viewingSavedSchedule = null
                viewModel.updateCitySettings(activeCity.id, updatedCitySettings, context)
                val nextSchedule = ImsakiyahCalculator.generateSchedule(
                    city = activeCity,
                    settings = updatedCitySettings,
                    imsakMinutesBeforeFajr = leadMin,
                    adminStartDateIso = appConfig?.ramadanStartDate.orEmpty(),
                    adminEndDateIso = appConfig?.ramadanEndDate.orEmpty(),
                    adminConfirmed = appConfig?.ramadanConfirmed == true,
                    adminMethodApproved = appConfig?.imsakiyahMethodApproved == true,
                    adminMethodNoteAr = appConfig?.imsakiyahMethodNoteAr.orEmpty(),
                    adminMethodNoteEn = appConfig?.imsakiyahMethodNoteEn.orEmpty(),
                    nowMillis = System.currentTimeMillis()
                )
                viewModel.updateImsakiyahAlertPrefs(
                    context = context,
                    imsakLeadMin = leadMin,
                    suhoorEnabled = suhoorOn,
                    suhoorWakeLeadMinutes = wakeMin,
                    iftarEnabled = iftarOn,
                    preMaghribMinutes = preMagMin,
                    schedule = nextSchedule
                )
                showSettingsSheet = false
            }
        )
    }
}

@Composable
private fun ImsakActionChip(
    icon: ImageVector,
    label: String,
    tag: String,
    highlighted: Boolean = false,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(50),
        color = if (highlighted) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = Modifier
            .border(
                1.dp,
                if (highlighted) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline.copy(alpha = 0.5f),
                RoundedCornerShape(50)
            )
            .clickable(onClick = onClick)
            .testTag(tag)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Icon(icon, contentDescription = label, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
            Text(label, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.SemiBold, maxLines = 1)
        }
    }
}

@Composable
private fun TableHeaderCell(text: String, width: Dp, color: Color = Color.White) {
    Text(
        text = text,
        color = color,
        style = MaterialTheme.typography.labelSmall,
        fontWeight = FontWeight.Bold,
        textAlign = TextAlign.Center,
        maxLines = 1,
        modifier = Modifier.width(width)
    )
}

@Composable
private fun ImsakiyahTableRow(
    row: ImsakiyahDayRow,
    isAr: Boolean,
    use24Hour: Boolean,
    hScroll: androidx.compose.foundation.ScrollState
) {
    val bgColor = when {
        row.isToday -> MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.72f)
        row.dayNumber % 2 == 0 -> MaterialTheme.colorScheme.surfaceContainerLowest
        else -> MaterialTheme.colorScheme.surfaceContainerLow.copy(alpha = 0.7f)
    }
    val imsakHighlight = if (row.isToday) Color.Transparent else MaterialTheme.colorScheme.primary.copy(alpha = 0.08f)
    val maghribHighlight = if (row.isToday) Color.Transparent else MaterialTheme.colorScheme.secondary.copy(alpha = 0.14f)
    val borderMod = if (row.isToday) {
        Modifier.border(1.5.dp, MaterialTheme.colorScheme.secondary, RoundedCornerShape(10.dp))
    } else Modifier

    Row(
        modifier = Modifier
            .padding(horizontal = 12.dp)
            .horizontalScroll(hScroll)
            .clip(RoundedCornerShape(if (row.isToday) 10.dp else 0.dp))
            .background(bgColor)
            .then(borderMod)
            .padding(horizontal = 6.dp)
            .testTag(if (row.isToday) "imsakiyah_today_row" else "imsakiyah_row_${row.dayNumber}"),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(
            modifier = Modifier.width(42.dp).padding(vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = row.dayNumber.toString(),
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = if (row.isToday) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
            )
            if (row.isToday) {
                Text(
                    text = if (isAr) "اليوم" else "Today",
                    fontSize = 8.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }
        Column(
            modifier = Modifier.width(88.dp).padding(vertical = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = if (isAr) row.weekdayAr else row.weekdayEn,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = if (row.isToday) FontWeight.Bold else FontWeight.Medium,
                maxLines = 1
            )
            Text(
                text = "${row.gregorianShort}${if (row.isDstActive) " • DST" else ""}",
                fontSize = 9.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1
            )
        }
        val timeColW = if (use24Hour) 62.dp else if (isAr) 84.dp else 74.dp
        TableTimeCell(
            text = com.example.data.TimeDateFormatter.formatTime24String(row.imsak, use24Hour, isAr),
            width = timeColW,
            bg = imsakHighlight,
            color = MaterialTheme.colorScheme.primary,
            bold = true
        )
        TableTimeCell(com.example.data.TimeDateFormatter.formatTime24String(row.fajr, use24Hour, isAr), timeColW, bold = row.isToday)
        TableTimeCell(com.example.data.TimeDateFormatter.formatTime24String(row.sunrise, use24Hour, isAr), timeColW)
        TableTimeCell(com.example.data.TimeDateFormatter.formatTime24String(row.dhuhr, use24Hour, isAr), timeColW)
        TableTimeCell(com.example.data.TimeDateFormatter.formatTime24String(row.asr, use24Hour, isAr), timeColW)
        TableTimeCell(
            text = com.example.data.TimeDateFormatter.formatTime24String(row.maghrib, use24Hour, isAr),
            width = timeColW + 2.dp,
            bg = maghribHighlight,
            color = Color(0xFF9A6B00),
            bold = true
        )
        TableTimeCell(com.example.data.TimeDateFormatter.formatTime24String(row.isha, use24Hour, isAr), timeColW)
    }
}

@Composable
private fun TableTimeCell(
    text: String,
    width: Dp,
    bg: Color = Color.Transparent,
    color: Color = MaterialTheme.colorScheme.onSurface,
    bold: Boolean = false
) {
    Box(
        modifier = Modifier.width(width).background(bg).padding(vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = if (bold) FontWeight.Bold else FontWeight.Normal,
            color = color,
            maxLines = 1,
            fontSize = 10.5.sp
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ImsakiyahSettingsSheet(
    city: WorldCity,
    initialCitySettings: CityPrayerSettings,
    initialImsakLead: Int,
    initialSuhoorEnabled: Boolean,
    initialSuhoorWakeMin: Int,
    initialIftarEnabled: Boolean,
    initialPreMaghribMin: Int,
    onDismiss: () -> Unit,
    onApply: (CityPrayerSettings, Int, Boolean, Int, Boolean, Int) -> Unit
) {
    val isAr = appStrings().isArabic
    val context = LocalContext.current
    var draftCity by remember(initialCitySettings) { mutableStateOf(initialCitySettings) }
    var draftLead by remember(initialImsakLead) { mutableIntStateOf(initialImsakLead) }
    var draftSuhoor by remember(initialSuhoorEnabled) { mutableStateOf(initialSuhoorEnabled) }
    var draftWakeMin by remember(initialSuhoorWakeMin) { mutableIntStateOf(initialSuhoorWakeMin) }
    var draftIftar by remember(initialIftarEnabled) { mutableStateOf(initialIftarEnabled) }
    var draftPreMag by remember(initialPreMaghribMin) { mutableIntStateOf(initialPreMaghribMin) }

    val notifPermLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { }

    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.88f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                if (isAr) "إعدادات إمساكية رمضان والتنبيهات" else "Imsakiyah Calculation & Alerts",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
            Text(
                "${if (isAr) city.nameAr else city.nameEn} • ${city.timeZoneId}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.primary
            )

            // Suhoor & Iftar Alerts
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(if (isAr) "إشعار السحور والإمساك" else "Suhoor & Imsak Alert", fontWeight = FontWeight.SemiBold)
                    Text(if (isAr) "تنبيه لوقت السحور وعند الإمساك" else "Reminder for Suhoor and Imsak time", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Switch(
                    checked = draftSuhoor,
                    onCheckedChange = { enabled ->
                        if (enabled && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
                        ) {
                            notifPermLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        }
                        draftSuhoor = enabled
                    },
                    modifier = Modifier.testTag("imsakiyah_suhoor_switch")
                )
            }

            if (draftSuhoor) {
                Text(if (isAr) "التنبيه للاستيقاظ للسحور قبل الإمساك بـ" else "Suhoor wake-up before Imsak", style = MaterialTheme.typography.labelMedium)
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(0, 15, 30, 45, 60).forEach { m ->
                        FilterChip(
                            selected = draftWakeMin == m,
                            onClick = { draftWakeMin = m },
                            label = { Text(if (m == 0) (if (isAr) "عند الإمساك فقط" else "Imsak only") else (if (isAr) "$m د" else "${m}m")) }
                        )
                    }
                }
            }

            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(if (isAr) "إشعار الإفطار (أذان المغرب)" else "Iftar Alert (Maghrib)", fontWeight = FontWeight.SemiBold)
                    Text(if (isAr) "تنبيه فوري عند حلول أذان المغرب" else "Notify immediately at Maghrib", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Switch(
                    checked = draftIftar,
                    onCheckedChange = { enabled ->
                        if (enabled && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
                        ) {
                            notifPermLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        }
                        draftIftar = enabled
                    },
                    modifier = Modifier.testTag("imsakiyah_iftar_switch")
                )
            }

            Text(if (isAr) "تنبيه قبل أذان المغرب بـ" else "Pre-Maghrib Alert", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf(0, 5, 10, 15, 20, 30).forEach { m ->
                    FilterChip(
                        selected = draftPreMag == m,
                        onClick = { draftPreMag = m },
                        label = { Text(if (m == 0) (if (isAr) "إيقاف" else "Off") else (if (isAr) "$m د" else "${m}m")) }
                    )
                }
            }

            HorizontalDivider()

            // Imsak offset before Fajr
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text(if (isAr) "فترة الاحتياط للإمساك قبل الفجر" else "Imsak Lead Time before Fajr", style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = { draftLead = (draftLead - 1).coerceIn(5, 25) }) { Icon(Icons.Filled.Remove, null) }
                    Text(if (isAr) "$draftLead د" else "${draftLead}m", fontWeight = FontWeight.Bold)
                    IconButton(onClick = { draftLead = (draftLead + 1).coerceIn(5, 25) }) { Icon(Icons.Filled.Add, null) }
                }
            }

            // Fajr & Maghrib local authority minute calibration
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text(if (isAr) "تعديل الفجر (مطابقة الجهة المحلية)" else "Fajr Offset (Local Authority)", style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = { draftCity = draftCity.withOffset("fajr", draftCity.fajrOffset - 1) }) { Icon(Icons.Filled.Remove, null) }
                    Text("${if (draftCity.fajrOffset > 0) "+" else ""}${draftCity.fajrOffset}", fontWeight = FontWeight.Bold)
                    IconButton(onClick = { draftCity = draftCity.withOffset("fajr", draftCity.fajrOffset + 1) }) { Icon(Icons.Filled.Add, null) }
                }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text(if (isAr) "تعديل المغرب (مطابقة الجهة المحلية)" else "Maghrib Offset (Local Authority)", style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = { draftCity = draftCity.withOffset("maghrib", draftCity.maghribOffset - 1) }) { Icon(Icons.Filled.Remove, null) }
                    Text("${if (draftCity.maghribOffset > 0) "+" else ""}${draftCity.maghribOffset}", fontWeight = FontWeight.Bold)
                    IconButton(onClick = { draftCity = draftCity.withOffset("maghrib", draftCity.maghribOffset + 1) }) { Icon(Icons.Filled.Add, null) }
                }
            }

            HorizontalDivider()

            // Calculation Method (16 methods with exact Fajr/Maghrib/Isha angles)
            Text(if (isAr) "طريقة حساب الفجر والمغرب المعتمدة" else "Fajr & Maghrib Calculation Method", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                PrayerCalcMethod.entries.forEach { method ->
                    val selected = draftCity.calcMethodId == method.id
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerLow,
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline.copy(alpha = 0.3f), RoundedCornerShape(12.dp))
                            .clickable { draftCity = draftCity.copy(calcMethodId = method.id) }
                    ) {
                        Row(Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text(if (isAr) method.nameAr else method.nameEn, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                                Text(method.summaryEn, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            if (selected) Icon(Icons.Filled.Check, null, tint = MaterialTheme.colorScheme.primary)
                        }
                    }
                }
            }

            // Asr Madhab & High Latitude
            Text(if (isAr) "مذهب العصر" else "Asr Madhab", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                AsrMadhab.entries.forEach { m ->
                    FilterChip(
                        selected = draftCity.asrMadhabId == m.id,
                        onClick = { draftCity = draftCity.copy(asrMadhabId = m.id) },
                        label = { Text(if (isAr) m.nameAr else m.nameEn, style = MaterialTheme.typography.labelSmall) }
                    )
                }
            }

            Text(if (isAr) "خطوط العرض المرتفعة" else "High-Latitude Rule", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                HighLatitudeRule.entries.forEach { rule ->
                    FilterChip(
                        selected = draftCity.highLatRuleId == rule.id,
                        onClick = { draftCity = draftCity.copy(highLatRuleId = rule.id) },
                        label = { Text(if (isAr) rule.nameAr else rule.nameEn, style = MaterialTheme.typography.labelSmall) }
                    )
                }
            }

            Button(
                onClick = { onApply(draftCity, draftLead, draftSuhoor, draftWakeMin, draftIftar, draftPreMag) },
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                modifier = Modifier.fillMaxWidth().height(50.dp).testTag("imsakiyah_save_settings_btn"),
                shape = RoundedCornerShape(14.dp)
            ) {
                Text(if (isAr) "حفظ وتحديث الإمساكية" else "Save & Update Imsakiyah", fontWeight = FontWeight.Bold)
            }
            Spacer(Modifier.height(16.dp))
        }
    }
}
