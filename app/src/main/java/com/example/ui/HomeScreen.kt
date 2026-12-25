package com.example.ui

import android.Manifest
import android.location.Geocoder
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Headphones
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Mosque
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Radio
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.example.R
import com.example.data.OfflinePrayerCalculator
import com.example.data.ShareHelper
import com.example.model.AppFeatureKey
import com.example.model.FeatureFlagEvaluator
import com.example.model.HomeLayoutConfig
import com.example.model.HomeLayoutDefaults
import com.example.model.HomeLayoutTemplateKey
import com.example.model.HomeTileConfig
import com.example.model.HomeTileKey
import com.example.model.HomeTileSize
import com.example.model.RamadanCountdownCalculator
import com.example.model.ShareCardTheme
import com.example.model.toArabicDigits
import com.example.ui.components.NoorCard
import com.example.ui.components.NoorDesign
import com.example.ui.components.NoorIconBadge
import com.example.ui.components.NoorSectionHeader
import com.example.ui.theme.AmiriFontFamily
import com.example.ui.theme.Emerald900
import com.example.ui.theme.Emerald950
import com.example.ui.theme.LocalActiveSeason
import com.example.ui.theme.QuranFontFamily
import com.example.ui.theme.parseSeasonColor
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import kotlinx.coroutines.delay
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

@Composable
fun HomeScreen(
    viewModel: MainViewModel,
    onNavigateTab: (Int) -> Unit,
    onOpenKhatmah: () -> Unit,
    onOpenQuiz: () -> Unit,
    onOpenAdmin: () -> Unit,
    onOpenAudioLibrary: () -> Unit = {},
    onOpenRadio: () -> Unit = {},
    onOpenImsakiyah: () -> Unit = {},
    onOpenHifz: () -> Unit = {},
    onOpenTafsirHub: () -> Unit = {},
    onOpenCalendar: () -> Unit = {},
    onOpenDeeds: () -> Unit = {},
    onOpenAssistant: () -> Unit = {},
    onOpenAbout: () -> Unit = {},
    onOpenNotificationCenter: () -> Unit = {},
    onOpenUnifiedSearch: () -> Unit = {},
    onOpenHadith: () -> Unit = {},
    onOpenLibrary: (Int) -> Unit = {},
    onOpenZakat: () -> Unit = {},
    onOpenWeather: () -> Unit = {},
    onOpenDrawer: () -> Unit = {},
    homeLayoutController: com.example.data.HomeLayoutController? = null,
    onOpenCustomizeInterface: () -> Unit = {}
) {
    val strings = appStrings()
    val isAr = strings.isArabic
    val unreadNotifCount by viewModel.unreadNotificationCount.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val profileUi by viewModel.profileState.collectAsStateWithLifecycle()
    val profile = (profileUi as? UiState.Success)?.data ?: viewModel.currentProfile()
    val dailyAyahUi by viewModel.dailyAyahState.collectAsStateWithLifecycle()
    val prayerUi by viewModel.prayerTimesState.collectAsStateWithLifecycle()
    val bookmarksUi by viewModel.bookmarksState.collectAsStateWithLifecycle()
    val bookmarks = (bookmarksUi as? UiState.Success)?.data.orEmpty()
    val announcementsUi by viewModel.announcementsState.collectAsStateWithLifecycle()
    val announcements = (announcementsUi as? UiState.Success)?.data.orEmpty()
    val surahsUi by viewModel.surahsState.collectAsStateWithLifecycle()
    val lastSurahInfo = (surahsUi as? UiState.Success)?.data?.firstOrNull { it.number == profile.lastSurah.toInt() }
    val savedAudioPos by viewModel.savedAudioPosFlow.collectAsStateWithLifecycle()
    val appConfigUi by viewModel.appConfigState.collectAsStateWithLifecycle()
    val appConfig = (appConfigUi as? UiState.Success)?.data
    val weatherUi by viewModel.weather.weatherState.collectAsStateWithLifecycle()
    val weatherAlerts by viewModel.weather.activeAlerts.collectAsStateWithLifecycle()
    val activeCity by viewModel.activeCity.collectAsStateWithLifecycle()
    val hijriDayOffset by viewModel.hijriDayOffset.collectAsStateWithLifecycle()
    val vmLocalClock by viewModel.localClock.collectAsStateWithLifecycle()
    val showRamadanCountdown by viewModel.showRamadanCountdown.collectAsStateWithLifecycle()
    val ramadanNotifEnabled by viewModel.ramadanNotifEnabled.collectAsStateWithLifecycle()
    val savedShareThemeId by viewModel.shareThemeIdFlow.collectAsStateWithLifecycle()
    val featureFlagsMap by viewModel.featureFlagsMap.collectAsStateWithLifecycle()
    val layoutConfig by (homeLayoutController?.activeConfig
        ?: remember { kotlinx.coroutines.flow.MutableStateFlow(HomeLayoutDefaults.forTemplate(HomeLayoutTemplateKey.LUXURY_ISLAMIC)) })
        .collectAsStateWithLifecycle()
    val layoutPolicy by (homeLayoutController?.policy
        ?: remember { kotlinx.coroutines.flow.MutableStateFlow(com.example.model.AdminHomeLayoutPolicy()) })
        .collectAsStateWithLifecycle()
    val tickerBundle by viewModel.homeTickerBundleFlow.collectAsStateWithLifecycle()
    LaunchedEffect(context) {
        com.example.model.HomeTickerStore.init(context)
    }
    val spacingSpec = layoutConfig.spacingEnum()
    val allowReorder = layoutPolicy.allowReorder && homeLayoutController != null
    var isReorderMode by remember { mutableStateOf(false) }

    val isUserAdmin = !viewModel.isGuest && (viewModel.isBootstrapAdmin || profile.hasAdminAccess)
    fun isVisible(key: AppFeatureKey): Boolean =
        FeatureFlagEvaluator.evaluate(key, featureFlagsMap, viewModel.isGuest, isUserAdmin).isVisibleInUi

    var sharingDailyAyah by remember { mutableStateOf<com.example.model.AyahDetail?>(null) }
    var isRefreshingLocation by remember { mutableStateOf(false) }

    fun applyHomeLocationCoords(lat: Double, lng: Double, elevationMeters: Double = 0.0) {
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
            val addr = geocoder.getFromLocation(lat, lng, 1)?.firstOrNull()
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
        viewModel.weather.refreshWeather(forceRefresh = true)
        isRefreshingLocation = false
        viewModel.showToast(if (isAr) "تم تحديث الموقع ومواقيت الصلاة والطقس" else "Location, prayers & weather updated")
    }

    val homeLocationLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { perms ->
        val granted = perms[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            perms[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        if (!granted) {
            isRefreshingLocation = false
            viewModel.showToast(
                if (isAr) "يرجى منح إذن الموقع أو اختيار مدينتك من صفحة المواقيت"
                else "Grant location permission or select your city in Prayer tab"
            )
            return@rememberLauncherForActivityResult
        }
        runCatching {
            val client = LocationServices.getFusedLocationProviderClient(context)
            client.getCurrentLocation(Priority.PRIORITY_BALANCED_POWER_ACCURACY, null)
                .addOnSuccessListener { loc ->
                    if (loc != null) {
                        applyHomeLocationCoords(loc.latitude, loc.longitude, if (loc.hasAltitude()) loc.altitude else 0.0)
                    } else {
                        client.lastLocation.addOnSuccessListener { last ->
                            if (last != null) {
                                applyHomeLocationCoords(last.latitude, last.longitude, if (last.hasAltitude()) last.altitude else 0.0)
                            } else {
                                isRefreshingLocation = false
                                viewModel.showToast(if (isAr) "تعذّر الحصول على GPS حالياً" else "GPS unavailable right now")
                            }
                        }.addOnFailureListener {
                            isRefreshingLocation = false
                            viewModel.showToast(if (isAr) "تعذّر تحديد الموقع عبر GPS" else "Failed to get GPS location")
                        }
                    }
                }
                .addOnFailureListener {
                    isRefreshingLocation = false
                    viewModel.showToast(if (isAr) "تعذّر تحديد الموقع عبر GPS" else "Failed to get GPS location")
                }
        }.onFailure {
            isRefreshingLocation = false
            viewModel.showToast(if (isAr) "خدمة الموقع غير متاحة حالياً" else "Location service unavailable")
        }
    }

    val activeSeason = LocalActiveSeason.current
    val seasonSpec = com.example.ui.theme.LocalSeasonalThemeSpec.current
    val heroStartColor = seasonSpec.heroStartColor
    val heroEndColor = seasonSpec.heroEndColor
    val accentColor = seasonSpec.accentColor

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

    val minuteBucket = nowMillis / 60_000L
    val ramadanInfo = remember(
        minuteBucket,
        activeCity.timeZoneId,
        appConfig?.ramadanStartDate,
        appConfig?.ramadanEndDate,
        appConfig?.ramadanConfirmed
    ) {
        RamadanCountdownCalculator.calculate(
            nowMillis = nowMillis,
            timeZoneId = activeCity.timeZoneId,
            adminStartDateIso = appConfig?.ramadanStartDate.orEmpty(),
            adminEndDateIso = appConfig?.ramadanEndDate.orEmpty(),
            adminConfirmed = appConfig?.ramadanConfirmed == true
        )
    }

    LaunchedEffect(ramadanInfo.targetStartIso, ramadanInfo.isConfirmed, ramadanNotifEnabled, activeCity.timeZoneId) {
        viewModel.syncRamadanNotifications(context, ramadanNotifEnabled)
    }

    val use24Hour = com.example.data.LocalUse24Hour.current
    val nextPrayerInfo = remember(prayerUi, nowMillis, use24Hour, isAr) {
        (prayerUi as? UiState.Success)?.data?.let {
            val cd = OfflinePrayerCalculator.computeNextPrayerCountdown(it, nowMillis)
            val formattedTarget = com.example.data.TimeDateFormatter.formatTime24String(
                cd.prayerTime24,
                use24Hour = use24Hour,
                isArabic = isAr
            )
            Triple(cd.prayerKey, formattedTarget, cd.formattedHms)
        }
    }

    val qiblaBearing = remember(activeCity.latitude, activeCity.longitude) {
        computeQiblaBearing(activeCity.latitude, activeCity.longitude)
    }

    val currentHour = remember(minuteBucket) {
        Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
    }
    val smartAzkarInfo = remember(currentHour, isAr) {
        when (currentHour) {
            in 4..11 -> (if (isAr) "أذكار الصباح" else "Morning Azkar") to
                (if (isAr) "ابدأ يومك بذكر الله وطمأنينة القلب" else "Start your day with peaceful remembrance")
            in 12..18 -> (if (isAr) "أذكار المساء" else "Evening Azkar") to
                (if (isAr) "حصّن نفسك بذكر المساء المأثور" else "Protect your evening with authentic adhkar")
            else -> (if (isAr) "أذكار النوم" else "Sleep Azkar") to
                (if (isAr) "اختم يومك بالأدعية والأذكار النبوية" else "Close your night with prophetic duas")
        }
    }

    val goal = profile.dailyGoalPages.toInt().coerceAtLeast(1)
    val done = profile.pagesReadToday.toInt().coerceAtLeast(0)
    val wirdProgress = (done.toFloat() / goal.toFloat()).coerceIn(0f, 1f)

    BoxWithConstraints(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        val allowTwoColumns = layoutConfig.twoColumnGridEnabled && maxWidth >= 340.dp
        val visibleOrderedTiles = remember(layoutConfig.tiles, appConfig?.weatherEnabled, featureFlagsMap, isUserAdmin, viewModel.isGuest) {
            layoutConfig.tiles.sortedBy { it.order }.filter { cfg ->
                if (!cfg.visible) return@filter false
                when (cfg.tileKeyOrNull()) {
                    HomeTileKey.WEATHER -> (appConfig?.weatherEnabled ?: true) && isVisible(AppFeatureKey.WEATHER)
                    HomeTileKey.RECITERS -> isVisible(AppFeatureKey.RECITERS_AUDIO)
                    HomeTileKey.RADIO -> isVisible(AppFeatureKey.RADIO)
                    HomeTileKey.AZKAR -> isVisible(AppFeatureKey.AZKAR)
                    HomeTileKey.QIBLA -> isVisible(AppFeatureKey.QIBLA)
                    else -> true
                }
            }
        }
        val tileRows = remember(visibleOrderedTiles, allowTwoColumns) {
            buildHomeLayoutRows(visibleOrderedTiles, allowTwoColumns)
        }
        val horizontalPad = spacingSpec.horizontalPaddingDp.dp
        val sectionGap = spacingSpec.sectionGapDp.dp

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = NoorDesign.MaxContentWidth),
            contentPadding = PaddingValues(start = horizontalPad, end = horizontalPad, top = 16.dp, bottom = 128.dp),
            verticalArrangement = Arrangement.spacedBy(sectionGap)
        ) {
            // Optional clock warning (shown only when device clock looks wrong)
            if (liveClock.clockHealth.isSuspicious) {
                item(key = "clock_warning") {
                    ClockHealthWarningBanner(
                        health = liveClock.clockHealth,
                        isArabic = isAr
                    )
                }
            }

            // Top Large Brand Header Bar: Side Drawer Menu + Logo + App Name + Greeting + Admin/Notifications
            item(key = "home_brand_header") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLowest,
                            border = BorderStroke(1.2.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.8f)),
                            shadowElevation = 2.dp
                        ) {
                            IconButton(
                                onClick = onOpenDrawer,
                                modifier = Modifier.testTag("home_drawer_menu_btn")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Menu,
                                    contentDescription = if (isAr) "فتح القائمة الجانبية" else "Open menu",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(26.dp)
                                )
                            }
                        }
                        Surface(
                            shape = CircleShape,
                            color = heroStartColor,
                            border = BorderStroke(2.dp, accentColor.copy(alpha = 0.85f)),
                            shadowElevation = 4.dp,
                            modifier = Modifier.size(56.dp)
                        ) {
                            Image(
                                painter = painterResource(id = R.drawable.ic_noor_foreground),
                                contentDescription = strings.appName,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize().clip(CircleShape)
                            )
                        }
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = strings.appName,
                                style = MaterialTheme.typography.headlineMedium,
                                fontWeight = FontWeight.ExtraBold,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = if (viewModel.isGuest || profile.displayName.isBlank()) {
                                    if (isAr) activeSeason.greetingAr.ifBlank { strings.greetingSalam }
                                    else activeSeason.greetingEn.ifBlank { strings.greetingSalam }
                                } else {
                                    if (isAr) "مرحباً، ${profile.displayName}" else "Welcome, ${profile.displayName}"
                                },
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (isUserAdmin) {
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.surfaceContainerLowest,
                                border = BorderStroke(1.2.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.55f)),
                                shadowElevation = 2.dp
                            ) {
                                IconButton(
                                    onClick = onOpenAdmin,
                                    modifier = Modifier.testTag("quick_admin_btn")
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.AdminPanelSettings,
                                        contentDescription = strings.adminPanel,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(24.dp)
                                    )
                                }
                            }
                        }
                        if (layoutPolicy.allowGuestCustomization || !viewModel.isGuest) {
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.surfaceContainerLowest,
                                border = BorderStroke(1.2.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.55f)),
                                shadowElevation = 2.dp
                            ) {
                                IconButton(
                                    onClick = onOpenCustomizeInterface,
                                    modifier = Modifier.testTag("home_customize_btn")
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Palette,
                                        contentDescription = if (isAr) "تخصيص واجهتي" else "Customize UI",
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(22.dp)
                                    )
                                }
                            }
                        }
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.surfaceContainerLowest,
                            border = BorderStroke(1.2.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.8f)),
                            shadowElevation = 2.dp
                        ) {
                            IconButton(
                                onClick = onOpenNotificationCenter,
                                modifier = Modifier.testTag("home_notifications_btn")
                            ) {
                                BadgedBox(
                                    badge = {
                                        if (unreadNotifCount > 0) {
                                            Badge {
                                                Text(if (unreadNotifCount > 99) "99+" else "$unreadNotifCount")
                                            }
                                        }
                                    }
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Notifications,
                                        contentDescription = if (isAr) "مركز الإشعارات" else "Notification Center",
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(24.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Independent Smart Home Ticker (auto-hides when disabled or when zero messages are active)
            item(key = "home_smart_ticker") {
                val activeTickerItems = remember(
                    tickerBundle,
                    viewModel.isGuest,
                    activeCity.nameAr,
                    activeCity.nameEn,
                    activeSeason.seasonKey,
                    minuteBucket,
                    activeCity.timeZoneId
                ) {
                    com.example.model.HomeTickerFilter.resolveVisibleItems(
                        bundle = tickerBundle,
                        isGuest = viewModel.isGuest,
                        activeCityNameAr = activeCity.nameAr,
                        activeCityNameEn = activeCity.nameEn,
                        activeSeasonKey = activeSeason.seasonKey,
                        nowMillis = nowMillis,
                        timeZoneId = activeCity.timeZoneId
                    )
                }
                if (tickerBundle.config.enabled && activeTickerItems.isNotEmpty()) {
                    HomeTicker(
                        config = tickerBundle.config,
                        activeItems = activeTickerItems,
                        isArabic = isAr,
                        onItemClick = { item ->
                            when (item.linkTarget) {
                                com.example.model.TickerLinkTarget.QURAN -> onNavigateTab(1)
                                com.example.model.TickerLinkTarget.PRAYER -> onNavigateTab(2)
                                com.example.model.TickerLinkTarget.AZKAR -> onNavigateTab(3)
                                com.example.model.TickerLinkTarget.AUDIO -> onOpenAudioLibrary()
                                com.example.model.TickerLinkTarget.RADIO -> onOpenRadio()
                                com.example.model.TickerLinkTarget.IMSAKIYAH -> onOpenImsakiyah()
                                com.example.model.TickerLinkTarget.HIFZ -> onOpenHifz()
                                com.example.model.TickerLinkTarget.TAFSIR -> onOpenTafsirHub()
                                com.example.model.TickerLinkTarget.CALENDAR -> onOpenCalendar()
                                com.example.model.TickerLinkTarget.HADITH -> onOpenHadith()
                                com.example.model.TickerLinkTarget.ZAKAT -> onOpenZakat()
                                com.example.model.TickerLinkTarget.WEATHER -> onOpenWeather()
                                com.example.model.TickerLinkTarget.KHATMAH -> onOpenKhatmah()
                                com.example.model.TickerLinkTarget.NOTIFICATIONS -> onOpenNotificationCenter()
                                com.example.model.TickerLinkTarget.EXTERNAL_HTTPS -> {
                                    item.safeExternalUrl()?.let { safeUrl ->
                                        runCatching {
                                            val intent = android.content.Intent(
                                                android.content.Intent.ACTION_VIEW,
                                                android.net.Uri.parse(safeUrl)
                                            )
                                            context.startActivity(intent)
                                        }.onFailure {
                                            viewModel.showToast(if (isAr) "تعذر فتح الرابط الخارجي" else "Could not open link")
                                        }
                                    }
                                }
                                com.example.model.TickerLinkTarget.NONE -> Unit
                            }
                        }
                    )
                }
            }

            if (isReorderMode && allowReorder) {
                item(key = "home_inline_reorder_bar") {
                    HomeReorderControlBar(
                        isArabic = isAr,
                        onOpenFullCustomize = {
                            isReorderMode = false
                            onOpenCustomizeInterface()
                        },
                        onResetOrder = {
                            homeLayoutController?.resetToDefault(isAr)
                        },
                        onDone = { isReorderMode = false }
                    )
                }
            }

            // Unified Search Entry (Large & Easy to Tap)
            item(key = "home_search_entry") {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLowest,
                    border = BorderStroke(1.2.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.8f)),
                    shadowElevation = 2.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 56.dp)
                        .clickable(role = Role.Button, onClick = onOpenUnifiedSearch)
                        .testTag("home_unified_search_btn")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 18.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(Icons.Filled.Search, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(24.dp))
                        Text(
                            text = if (isAr) "ابحث في القرآن والتفسير والحديث والمكتبة..."
                            else "Search Quran, Tafsir, Hadith & Library...",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.weight(1f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Icon(
                            Icons.Filled.Mic,
                            contentDescription = if (isAr) "بحث صوتي" else "Voice Search",
                            tint = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                }
            }

            // Offline Local Clock, Gregorian/Hijri & Timezone Sync Strip (preserved)
            item(key = "home_local_clock_strip") {
                LocalDateTimeStatusCard(
                    snapshot = liveClock,
                    use24Hour = use24Hour,
                    isArabic = isAr
                )
            }

            // DYNAMIC CUSTOMIZABLE 12-TILE ROWS (supports drag-and-drop long-press, resizing, hiding & 2-col grid)
            val orderedIds = visibleOrderedTiles.map { it.key }
            items(
                items = tileRows,
                key = { row ->
                    when (row) {
                        is HomeLayoutRow.Single -> "tile_single_${row.tile.key}"
                        is HomeLayoutRow.Pair -> "tile_pair_${row.first.key}_${row.second.key}"
                    }
                }
            ) { row ->
                val moveTileByDelta: (String, Int) -> Unit = { key, delta ->
                    val idx = orderedIds.indexOf(key)
                    if (idx != -1) {
                        val targetIdx = (idx + delta).coerceIn(0, orderedIds.lastIndex)
                        if (targetIdx != idx) {
                            homeLayoutController?.reorderTileAndSave(key, orderedIds[targetIdx])
                        }
                    }
                }

                @Composable
                fun renderOneTile(tileCfg: HomeTileConfig, isHalfWidth: Boolean, modifier: Modifier) {
                    val idx = orderedIds.indexOf(tileCfg.key)
                    val tileMinH = tileCfg.sizeEnum().minHeightDp(layoutConfig.cardScale)
                    val tKey = tileCfg.tileKeyOrNull() ?: return
                    ReorderableHomeTileWrapper(
                        tileKey = tileCfg.key,
                        isReorderMode = isReorderMode,
                        allowReorder = allowReorder,
                        isFirst = idx <= 0,
                        isLast = idx >= orderedIds.lastIndex,
                        isArabic = isAr,
                        onStartReorderMode = { isReorderMode = true },
                        onMoveUp = { moveTileByDelta(tileCfg.key, -1) },
                        onMoveDown = { moveTileByDelta(tileCfg.key, 1) },
                        onDragSwap = { d -> moveTileByDelta(tileCfg.key, d) },
                        modifier = modifier
                    ) {
                        when (tKey) {
                            HomeTileKey.PRAYER_TIMES -> {
                                val cityLabel = if (isAr) activeCity.nameAr.ifBlank { activeCity.nameEn } else activeCity.nameEn.ifBlank { activeCity.nameAr }
                                val prayerData = (prayerUi as? UiState.Success)?.data
                                val cityTz = remember(activeCity.timeZoneId) {
                                    runCatching { TimeZone.getTimeZone(activeCity.timeZoneId) }.getOrElse { TimeZone.getDefault() }
                                }
                                val currentLocalTimeFormatted = remember(minuteBucket, activeCity.timeZoneId, use24Hour, isAr) {
                                    com.example.data.TimeDateFormatter.formatEpochTime(nowMillis, cityTz, use24Hour, isAr)
                                }
                                HomePrayerTimesCard(
                                    cityLabel = cityLabel,
                                    prayerData = prayerData,
                                    nextPrayerKey = nextPrayerInfo?.first,
                                    nextPrayerTimeFormatted = nextPrayerInfo?.second,
                                    remainingCountdown = nextPrayerInfo?.third,
                                    currentTimeFormatted = currentLocalTimeFormatted,
                                    hijriDateLabel = if (isAr) liveClock.hijri.formattedAr() else liveClock.hijri.formattedEn(),
                                    isRefreshingLocation = isRefreshingLocation,
                                    isArabic = isAr,
                                    use24Hour = use24Hour,
                                    onViewAllPrayers = { onNavigateTab(2) },
                                    onRefreshLocation = {
                                        isRefreshingLocation = true
                                        homeLocationLauncher.launch(
                                            arrayOf(
                                                Manifest.permission.ACCESS_FINE_LOCATION,
                                                Manifest.permission.ACCESS_COARSE_LOCATION
                                            )
                                        )
                                    }
                                )
                            }
                            HomeTileKey.WEATHER -> {
                                if (isHalfWidth) {
                                    val wData = (weatherUi as? UiState.Success)?.data
                                    val tempText = wData?.tempC?.let { "${kotlin.math.round(it).toInt()}°" } ?: "--°"
                                    val cityText = if (isAr) activeCity.nameAr.ifBlank { activeCity.nameEn } else activeCity.nameEn.ifBlank { activeCity.nameAr }
                                    HomeCompactPairTile(
                                        icon = Icons.Filled.WbSunny,
                                        title = if (isAr) "الطقس $tempText" else "Weather $tempText",
                                        subtitle = cityText,
                                        minHeight = tileMinH,
                                        onClick = onOpenWeather,
                                        modifier = Modifier.testTag("home_weather_card")
                                    )
                                } else {
                                    WeatherHomeCard(
                                        weatherUiState = weatherUi,
                                        activeAlerts = weatherAlerts,
                                        weatherEnabled = appConfig?.weatherEnabled ?: true,
                                        isArabic = isAr,
                                        use24Hour = use24Hour,
                                        onOpenWeather = onOpenWeather,
                                        onRefresh = { viewModel.weather.refreshWeather(forceRefresh = true) }
                                    )
                                }
                            }
                            HomeTileKey.SMART_MUSHAF -> {
                                if (isHalfWidth) {
                                    HomeCompactPairTile(
                                        icon = Icons.Filled.MenuBook,
                                        title = if (isAr) "المصحف الذكي" else "Smart Mushaf",
                                        subtitle = if (isAr) "قراءة وتفسير" else "Read & Tafsir",
                                        minHeight = tileMinH,
                                        onClick = { onNavigateTab(1) },
                                        modifier = Modifier.testTag("quick_mushaf_btn")
                                    )
                                } else {
                                    Card(
                                        shape = RoundedCornerShape(NoorDesign.HeroCornerRadius),
                                        colors = CardDefaults.cardColors(containerColor = heroStartColor),
                                        border = BorderStroke(1.5.dp, accentColor.copy(alpha = 0.65f)),
                                        elevation = CardDefaults.cardElevation(defaultElevation = 5.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .heightIn(min = tileMinH)
                                            .clip(RoundedCornerShape(NoorDesign.HeroCornerRadius))
                                            .clickable(role = Role.Button) { onNavigateTab(1) }
                                            .testTag("quick_mushaf_btn")
                                    ) {
                                        Box(modifier = Modifier.fillMaxWidth()) {
                                            Image(
                                                painter = painterResource(id = R.drawable.img_quran_header),
                                                contentDescription = null,
                                                contentScale = ContentScale.Crop,
                                                alpha = 0.38f,
                                                modifier = Modifier.matchParentSize()
                                            )
                                            Box(
                                                modifier = Modifier
                                                    .matchParentSize()
                                                    .background(
                                                        Brush.horizontalGradient(
                                                            listOf(heroStartColor.copy(alpha = 0.90f), heroEndColor.copy(alpha = 0.78f))
                                                        )
                                                    )
                                            )
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(horizontal = 20.dp, vertical = 20.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(16.dp)
                                            ) {
                                                Surface(
                                                    shape = RoundedCornerShape(20.dp),
                                                    color = accentColor.copy(alpha = 0.22f),
                                                    border = BorderStroke(1.4.dp, accentColor.copy(alpha = 0.8f)),
                                                    modifier = Modifier.size(62.dp)
                                                ) {
                                                    Box(contentAlignment = Alignment.Center) {
                                                        Icon(Icons.Filled.MenuBook, contentDescription = null, tint = accentColor, modifier = Modifier.size(32.dp))
                                                    }
                                                }
                                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                                    Text(
                                                        text = if (isAr) "المصحف الذكي" else "Smart Mushaf",
                                                        fontFamily = if (isAr) AmiriFontFamily else null,
                                                        style = MaterialTheme.typography.headlineMedium,
                                                        fontWeight = FontWeight.ExtraBold,
                                                        color = Color.White
                                                    )
                                                    Text(
                                                        text = if (isAr) "قراءة مريحة برواية حفص • التفسير والعلامات المرجعية"
                                                        else "Comfortable Quran reading with Tafsir & bookmarks",
                                                        style = MaterialTheme.typography.bodySmall,
                                                        color = Color.White.copy(alpha = 0.90f),
                                                        maxLines = 2
                                                    )
                                                    Surface(shape = RoundedCornerShape(14.dp), color = accentColor) {
                                                        Row(
                                                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                                                            verticalAlignment = Alignment.CenterVertically,
                                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                                        ) {
                                                            Text(
                                                                text = if (isAr) "فتح المصحف الشريف" else "Open Mushaf",
                                                                style = MaterialTheme.typography.labelLarge,
                                                                fontWeight = FontWeight.ExtraBold,
                                                                color = MaterialTheme.colorScheme.onSecondary
                                                            )
                                                            Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, tint = MaterialTheme.colorScheme.onSecondary, modifier = Modifier.size(18.dp))
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                            HomeTileKey.KHATMAH -> {
                                val primaryColor = MaterialTheme.colorScheme.primary
                                val secondaryColor = MaterialTheme.colorScheme.secondary
                                val trackColor = MaterialTheme.colorScheme.outlineVariant
                                if (isHalfWidth) {
                                    HomeCompactPairTile(
                                        icon = Icons.Filled.Star,
                                        title = if (isAr) "الختمة ${(wirdProgress * 100).toInt()}%" else "Khatmah ${(wirdProgress * 100).toInt()}%",
                                        subtitle = "$done / $goal ${strings.pagesToday}",
                                        minHeight = tileMinH,
                                        onClick = onOpenKhatmah
                                    )
                                } else {
                                    NoorCard(
                                        accentBorder = true,
                                        modifier = Modifier.heightIn(min = tileMinH),
                                        onClick = onOpenKhatmah
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(18.dp)
                                        ) {
                                            Box(modifier = Modifier.size(76.dp), contentAlignment = Alignment.Center) {
                                                Canvas(modifier = Modifier.fillMaxSize()) {
                                                    drawArc(trackColor, 0f, 360f, false, style = Stroke(8.dp.toPx(), cap = StrokeCap.Round))
                                                    drawArc(
                                                        brush = Brush.sweepGradient(listOf(primaryColor, secondaryColor, primaryColor)),
                                                        startAngle = -90f,
                                                        sweepAngle = wirdProgress * 360f,
                                                        useCenter = false,
                                                        style = Stroke(8.dp.toPx(), cap = StrokeCap.Round)
                                                    )
                                                }
                                                Text(
                                                    text = "${(wirdProgress * 100).toInt()}%",
                                                    style = MaterialTheme.typography.titleMedium,
                                                    fontWeight = FontWeight.ExtraBold,
                                                    color = primaryColor
                                                )
                                            }
                                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                                Text(
                                                    text = if (isAr) "الختمة القرآنية والورد" else "Daily Wird & Khatmah",
                                                    style = MaterialTheme.typography.titleLarge,
                                                    fontWeight = FontWeight.Bold,
                                                    color = MaterialTheme.colorScheme.onSurface
                                                )
                                                Text(
                                                    text = "$done / $goal ${strings.pagesToday}",
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                                LinearProgressIndicator(
                                                    progress = { wirdProgress },
                                                    modifier = Modifier.fillMaxWidth().height(9.dp).clip(RoundedCornerShape(6.dp)),
                                                    color = primaryColor,
                                                    trackColor = trackColor.copy(alpha = 0.45f)
                                                )
                                                Text(
                                                    text = "${strings.streakDays}: ${profile.streakDays} • ${strings.completedJuz}: ${profile.khatmahCompletedJuz.size}/30",
                                                    style = MaterialTheme.typography.labelMedium,
                                                    color = primaryColor,
                                                    fontWeight = FontWeight.Bold
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                            HomeTileKey.LAST_READING -> {
                                if (isHalfWidth) {
                                    HomeCompactPairTile(
                                        icon = Icons.Filled.MenuBook,
                                        title = if (isAr) "آخر قراءة" else "Last Reading",
                                        subtitle = if (isAr) lastSurahInfo?.nameAr ?: "الفاتحة" else lastSurahInfo?.nameEn ?: "Al-Fatihah",
                                        minHeight = tileMinH,
                                        onClick = { viewModel.openSurah(profile.lastSurah.toInt(), scrollToAyah = profile.lastAyah.toInt()) },
                                        modifier = Modifier.testTag("continue_reading_card")
                                    )
                                } else {
                                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                        NoorCard(
                                            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                                            modifier = Modifier.heightIn(min = tileMinH).testTag("continue_reading_card"),
                                            onClick = { viewModel.openSurah(profile.lastSurah.toInt(), scrollToAyah = profile.lastAyah.toInt()) }
                                        ) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.SpaceBetween
                                            ) {
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                                    modifier = Modifier.weight(1f)
                                                ) {
                                                    NoorIconBadge(icon = Icons.Filled.MenuBook, size = 48.dp, iconSize = 24.dp, shapeCorner = 14.dp)
                                                    Column {
                                                        Text(
                                                            text = if (isAr) "متابعة آخر موضع قراءة" else strings.continueReading,
                                                            style = MaterialTheme.typography.labelSmall,
                                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                                        )
                                                        Text(
                                                            text = if (isAr) lastSurahInfo?.nameAr ?: "سُورَةُ ٱلْفَاتِحَةِ" else lastSurahInfo?.nameEn ?: "Al-Fatihah",
                                                            fontFamily = if (isAr) AmiriFontFamily else null,
                                                            style = MaterialTheme.typography.titleLarge,
                                                            fontWeight = FontWeight.Bold,
                                                            color = MaterialTheme.colorScheme.onSurface,
                                                            maxLines = 1,
                                                            overflow = TextOverflow.Ellipsis
                                                        )
                                                        Text(
                                                            text = "${strings.pageLabel} ${profile.lastPage} • ${strings.ayahsLabel} ${profile.lastAyah}",
                                                            style = MaterialTheme.typography.labelSmall,
                                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                                        )
                                                    }
                                                }
                                                Button(
                                                    onClick = { viewModel.openSurah(profile.lastSurah.toInt(), scrollToAyah = profile.lastAyah.toInt()) },
                                                    shape = RoundedCornerShape(14.dp),
                                                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                                                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                                                    modifier = Modifier.heightIn(min = 48.dp).testTag("resume_reading_button")
                                                ) {
                                                    Text(strings.resumeBtn, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                                                    Spacer(Modifier.width(4.dp))
                                                    Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, modifier = Modifier.size(16.dp))
                                                }
                                            }
                                        }
                                        if (savedAudioPos.surahTitle.isNotBlank()) {
                                            val mins = (savedAudioPos.positionMs / 1000) / 60
                                            val secs = (savedAudioPos.positionMs / 1000) % 60
                                            val posFormatted = "%02d:%02d".format(mins, secs)
                                            NoorCard(
                                                containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f),
                                                accentBorder = true,
                                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
                                                modifier = Modifier.testTag("resume_listening_card"),
                                                onClick = { viewModel.resumeSavedAudio() }
                                            ) {
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.SpaceBetween
                                                ) {
                                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.weight(1f)) {
                                                        Icon(Icons.Filled.Headphones, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(22.dp))
                                                        Column {
                                                            Text(if (isAr) "متابعة الاستماع" else "Resume Listening", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.8f))
                                                            Text("${savedAudioPos.surahTitle.substringBefore(" •")} • $posFormatted", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                                        }
                                                    }
                                                    Surface(shape = CircleShape, color = MaterialTheme.colorScheme.primary, modifier = Modifier.size(40.dp)) {
                                                        Box(contentAlignment = Alignment.Center) {
                                                            Icon(Icons.Filled.PlayArrow, contentDescription = if (isAr) "تشغيل" else "Play", tint = MaterialTheme.colorScheme.onPrimary, modifier = Modifier.size(22.dp))
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                            HomeTileKey.RECITERS -> {
                                PrimaryShortcutCard(
                                    icon = Icons.Filled.Headphones,
                                    title = if (isAr) "القراء والتلاوات" else "Reciters",
                                    subtitle = if (isAr) "تصفح واستمع وحمّل" else "Stream & download",
                                    modifier = Modifier.fillMaxWidth().heightIn(min = tileMinH).testTag("quick_audio_library_btn"),
                                    onClick = onOpenAudioLibrary
                                )
                            }
                            HomeTileKey.RADIO -> {
                                PrimaryShortcutCard(
                                    icon = Icons.Filled.Radio,
                                    title = if (isAr) "الإذاعات المباشرة" else "Radio",
                                    subtitle = if (isAr) "بث مباشر ومحلي" else "Live & offline",
                                    modifier = Modifier.fillMaxWidth().heightIn(min = tileMinH).testTag("quick_radio_btn"),
                                    onClick = onOpenRadio
                                )
                            }
                            HomeTileKey.AZKAR -> {
                                if (isHalfWidth) {
                                    HomeCompactPairTile(
                                        icon = Icons.Filled.AutoAwesome,
                                        title = if (isAr) "الأذكار" else "Azkar",
                                        subtitle = smartAzkarInfo.first,
                                        minHeight = tileMinH,
                                        onClick = { onNavigateTab(3) },
                                        modifier = Modifier.testTag("home_daily_azkar_card")
                                    )
                                } else {
                                    NoorCard(
                                        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                                        modifier = Modifier.heightIn(min = tileMinH).testTag("home_daily_azkar_card"),
                                        onClick = { onNavigateTab(3) }
                                    ) {
                                        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.weight(1f)) {
                                                NoorIconBadge(icon = Icons.Filled.AutoAwesome, size = 46.dp, iconSize = 23.dp, containerColor = MaterialTheme.colorScheme.secondaryContainer, tint = MaterialTheme.colorScheme.primary)
                                                Column {
                                                    Text(if (isAr) "الأذكار اليومية • مقترح الآن" else "Daily Azkar • Suggested", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.SemiBold)
                                                    Text(smartAzkarInfo.first, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
                                                    Text(smartAzkarInfo.second, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                                }
                                            }
                                            Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = if (isAr) "فتح الأذكار" else "Open Azkar", tint = MaterialTheme.colorScheme.primary)
                                        }
                                    }
                                }
                            }
                            HomeTileKey.QIBLA -> {
                                if (isHalfWidth) {
                                    HomeCompactPairTile(
                                        icon = Icons.Filled.Explore,
                                        title = if (isAr) "القبلة" else "Qibla",
                                        subtitle = "$qiblaBearing°",
                                        minHeight = tileMinH,
                                        onClick = { onNavigateTab(2) },
                                        modifier = Modifier.testTag("quick_qibla_btn")
                                    )
                                } else {
                                    NoorCard(
                                        containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                                        modifier = Modifier.heightIn(min = tileMinH).testTag("quick_qibla_btn"),
                                        onClick = { onNavigateTab(2) }
                                    ) {
                                        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.weight(1f)) {
                                                NoorIconBadge(icon = Icons.Filled.Explore, size = 46.dp, iconSize = 24.dp, containerColor = MaterialTheme.colorScheme.primaryContainer, tint = MaterialTheme.colorScheme.primary)
                                                Column {
                                                    Text(if (isAr) "اتجاه القبلة" else "Qibla Direction", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
                                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                                        Icon(Icons.Filled.LocationOn, contentDescription = null, tint = MaterialTheme.colorScheme.secondary, modifier = Modifier.size(14.dp))
                                                        Text(
                                                            text = if (isAr) "${activeCity.nameAr.ifBlank { activeCity.nameEn }} • ${qiblaBearing}° من الشمال" else "${activeCity.nameEn.ifBlank { activeCity.nameAr }} • ${qiblaBearing}° from North",
                                                            style = MaterialTheme.typography.labelSmall,
                                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                            maxLines = 1,
                                                            overflow = TextOverflow.Ellipsis
                                                        )
                                                    }
                                                }
                                            }
                                            Surface(shape = RoundedCornerShape(12.dp), color = MaterialTheme.colorScheme.primaryContainer) {
                                                Text(if (isAr) "البوصلة" else "Compass", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary, modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp))
                                            }
                                        }
                                    }
                                }
                            }
                            HomeTileKey.BOOKS_TAFSIR -> {
                                HomeBooksTafsirCard(
                                    isArabic = isAr,
                                    isHalfWidth = isHalfWidth,
                                    minHeight = tileMinH,
                                    onOpenLibrary = { onOpenLibrary(0) },
                                    onOpenTafsir = onOpenTafsirHub,
                                    onOpenHadith = onOpenHadith
                                )
                            }
                            HomeTileKey.OCCASIONS -> {
                                if (isHalfWidth) {
                                    HomeCompactPairTile(
                                        icon = Icons.Filled.CalendarMonth,
                                        title = if (isAr) "المناسبات" else "Occasions",
                                        subtitle = if (showRamadanCountdown) (if (isAr) "رمضان ${ramadanInfo.daysRemaining} يوم" else "${ramadanInfo.daysRemaining}d") else (if (isAr) "التقويم الهجري" else "Hijri Calendar"),
                                        minHeight = tileMinH,
                                        onClick = onOpenCalendar
                                    )
                                } else {
                                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                        if (showRamadanCountdown) {
                                            RamadanCountdownCard(
                                                info = ramadanInfo,
                                                isArabic = isAr,
                                                onOpenKhatmah = onOpenKhatmah,
                                                onOpenImsakiyah = onOpenImsakiyah,
                                                onHideCard = { viewModel.setShowRamadanCountdown(false) }
                                            )
                                        }
                                        val seasonCardTitle = if (isAr) activeSeason.cardTitleAr.ifBlank { activeSeason.cardTitleEn } else activeSeason.cardTitleEn.ifBlank { activeSeason.cardTitleAr }
                                        val seasonCardBody = if (isAr) activeSeason.cardBodyAr.ifBlank { activeSeason.cardBodyEn } else activeSeason.cardBodyEn.ifBlank { activeSeason.cardBodyAr }
                                        if (seasonCardTitle.isNotBlank() || seasonCardBody.isNotBlank()) {
                                            NoorCard(
                                                containerColor = MaterialTheme.colorScheme.primaryContainer,
                                                accentBorder = true,
                                                modifier = Modifier.testTag("home_season_special_card")
                                            ) {
                                                Row(verticalAlignment = Alignment.Top, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                                    NoorIconBadge(icon = Icons.Filled.Star, size = 42.dp, iconSize = 22.dp, containerColor = MaterialTheme.colorScheme.secondary.copy(alpha = 0.25f), tint = MaterialTheme.colorScheme.primary)
                                                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                                        Text(if (isAr) activeSeason.nameAr else activeSeason.nameEn, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.SemiBold)
                                                        if (seasonCardTitle.isNotBlank()) Text(seasonCardTitle, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onPrimaryContainer)
                                                        if (seasonCardBody.isNotBlank()) Text(seasonCardBody, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.88f), lineHeight = 20.sp)
                                                    }
                                                }
                                            }
                                        } else if (!showRamadanCountdown) {
                                            NoorCard(containerColor = MaterialTheme.colorScheme.surfaceContainerLow, onClick = onOpenCalendar) {
                                                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                                                    Text(if (isAr) "تصفح التقويم الهجري والمناسبات الإسلامية" else "Browse Hijri Calendar & Occasions", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                                                    Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                            HomeTileKey.ALERTS -> {
                                if (isHalfWidth) {
                                    HomeCompactPairTile(
                                        icon = Icons.Filled.Notifications,
                                        title = if (isAr) "التنبيهات" else "Alerts",
                                        subtitle = if (unreadNotifCount > 0) "$unreadNotifCount" else (if (isAr) "مركز الإشعارات" else "All clear"),
                                        minHeight = tileMinH,
                                        onClick = onOpenNotificationCenter
                                    )
                                } else {
                                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                        if (announcements.isNotEmpty()) {
                                            announcements.take(2).forEach { ann ->
                                                NoorCard(
                                                    containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                                                    contentPadding = PaddingValues(14.dp),
                                                    onClick = onOpenNotificationCenter
                                                ) {
                                                    Row(verticalAlignment = Alignment.Top, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                                        Icon(Icons.Filled.Campaign, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                                            Text(if (isAr) ann.titleAr else ann.titleEn, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                                            Text(if (isAr) ann.bodyAr else ann.bodyEn, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                                        }
                                                    }
                                                }
                                            }
                                        } else {
                                            NoorCard(containerColor = MaterialTheme.colorScheme.surfaceContainerLow, onClick = onOpenNotificationCenter) {
                                                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                                        NoorIconBadge(icon = Icons.Filled.Notifications, size = 44.dp, iconSize = 22.dp)
                                                        Column {
                                                            Text(if (isAr) "التنبيهات ومركز الإشعارات" else "Alerts & Notifications", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                                            Text(if (unreadNotifCount > 0) (if (isAr) "$unreadNotifCount تنبيه غير مقروء" else "$unreadNotifCount unread") else (if (isAr) "لا توجد تنبيهات جديدة حالياً" else "No new alerts"), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                                        }
                                                    }
                                                    Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                when (row) {
                    is HomeLayoutRow.Single -> {
                        renderOneTile(row.tile, false, Modifier.fillMaxWidth())
                    }
                    is HomeLayoutRow.Pair -> {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            renderOneTile(row.first, true, Modifier.weight(1f))
                            renderOneTile(row.second, true, Modifier.weight(1f))
                        }
                    }
                }
            }

            // Daily Ayah Inspiration (kept cleanly at the bottom below section 10)
            item(key = "home_daily_ayah") {
                NoorCard(
                    containerColor = MaterialTheme.colorScheme.surfaceVariant,
                    accentBorder = true,
                    cornerRadius = 24.dp,
                    contentPadding = PaddingValues(18.dp),
                    modifier = Modifier.animateContentSize().testTag("daily_ayah_card")
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = MaterialTheme.colorScheme.secondaryContainer
                        ) {
                            Text(
                                text = strings.dailyAyah,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                        }
                        when (val st = dailyAyahUi) {
                            is UiState.Success -> Text(
                                text = "${st.data.surahNameAr} • ${st.data.numberInSurah.toArabicDigits()}",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.SemiBold
                            )
                            else -> Unit
                        }
                    }

                    when (val st = dailyAyahUi) {
                        is UiState.Loading -> Box(
                            Modifier.fillMaxWidth().padding(18.dp),
                            contentAlignment = Alignment.Center
                        ) { CircularProgressIndicator(modifier = Modifier.size(28.dp)) }

                        is UiState.Error -> Text(
                            strings.offlineNotice,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        is UiState.Success -> {
                            val ayah = st.data
                            val isSaved = bookmarks.any { it.id == "s${ayah.surahNumber}_a${ayah.numberInSurah}" }
                            Text(
                                text = "﴿ ${ayah.textUthmani} ﴾",
                                fontFamily = QuranFontFamily,
                                fontSize = 26.sp,
                                lineHeight = 48.sp,
                                textAlign = TextAlign.Center,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp)
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceEvenly
                            ) {
                                IconButton(
                                    onClick = { viewModel.toggleBookmark(ayah) },
                                    modifier = Modifier.testTag("daily_ayah_bookmark")
                                ) {
                                    Icon(
                                        if (isSaved) Icons.Filled.Bookmark else Icons.Filled.BookmarkBorder,
                                        contentDescription = strings.bookmarkBtn,
                                        tint = MaterialTheme.colorScheme.secondary
                                    )
                                }
                                IconButton(
                                    onClick = {
                                        ShareHelper.copyAyah(context, ayah.textUthmani, ayah.surahNameAr, ayah.numberInSurah)
                                        viewModel.showToast(strings.copiedToast)
                                    }
                                ) {
                                    Icon(Icons.Filled.ContentCopy, contentDescription = strings.copyBtn, tint = MaterialTheme.colorScheme.primary)
                                }
                                IconButton(
                                    onClick = { sharingDailyAyah = ayah },
                                    modifier = Modifier.testTag("daily_ayah_share_studio_btn")
                                ) {
                                    Icon(Icons.Filled.Share, contentDescription = strings.shareImageBtn, tint = MaterialTheme.colorScheme.primary)
                                }
                            }
                        }
                    }
                }
            }

            // Subtle Developer Attribution Footer
            item(key = "home_footer") {
                DeveloperCreditsFooter(
                    isArabic = isAr,
                    compact = true,
                    onOpenAbout = onOpenAbout,
                    onShowToast = { viewModel.showToast(it) },
                    modifier = Modifier.padding(vertical = 4.dp)
                )
            }
        }
    }

    sharingDailyAyah?.let { ayah ->
        ShareCardStudioDialog(
            mainText = ayah.textUthmani,
            referenceText = "${ayah.surahNameAr} • الآية ${ayah.numberInSurah.toArabicDigits()}",
            subtitleText = ayah.translationText,
            isQuranAyah = true,
            initialTheme = ShareCardTheme.fromId(savedShareThemeId),
            onThemeSelected = { viewModel.saveShareTheme(it) },
            onDismiss = { sharingDailyAyah = null }
        )
    }
}

@Composable
private fun PrimaryShortcutCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(NoorDesign.TileCornerRadius),
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(1.3.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.48f)),
        shadowElevation = 3.dp,
        modifier = modifier
            .heightIn(min = 142.dp)
            .clip(RoundedCornerShape(NoorDesign.TileCornerRadius))
            .clickable(role = Role.Button, onClick = onClick)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            NoorIconBadge(
                icon = icon,
                size = 56.dp,
                iconSize = 28.dp,
                shapeCorner = 18.dp,
                containerColor = MaterialTheme.colorScheme.primaryContainer,
                tint = MaterialTheme.colorScheme.primary
            )
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.ExtraBold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center
            )
        }
    }
}

private fun computeQiblaBearing(latDeg: Double, lonDeg: Double): Int {
    val kaabaLat = Math.toRadians(21.4225)
    val kaabaLon = Math.toRadians(39.8262)
    val userLat = Math.toRadians(latDeg)
    val dLon = kaabaLon - Math.toRadians(lonDeg)
    val y = sin(dLon) * cos(kaabaLat)
    val x = cos(userLat) * sin(kaabaLat) - sin(userLat) * cos(kaabaLat) * cos(dLon)
    val bearing = (Math.toDegrees(atan2(y, x)) + 360.0) % 360.0
    return bearing.roundToInt() % 360
}
