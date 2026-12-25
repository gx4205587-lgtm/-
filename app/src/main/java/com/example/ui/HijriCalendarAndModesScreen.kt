package com.example.ui

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Event
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Mosque
import androidx.compose.material.icons.filled.NightlightRound
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PrimaryScrollableTabRow
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.LocalTimeEngine
import com.example.model.IslamicEventDoc
import com.example.model.IslamicEventPresets
import com.example.model.IslamicSeasonPresets
import com.example.model.toArabicDigits
import java.util.Calendar
import java.util.Locale

/**
 * User-facing Hijri Calendar & Islamic Occasions Browser (#9) +
 * Ramadan, Hajj, Friday & Islamic Seasons Mode Hub (#15).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HijriCalendarAndModesScreen(
    viewModel: MainViewModel,
    onBack: () -> Unit,
    onOpenImsakiyah: () -> Unit,
    onOpenAzkar: () -> Unit
) {
    val strings = appStrings()
    val localClock by viewModel.localClock.collectAsStateWithLifecycle()
    val hijriOffset by viewModel.hijriDayOffset.collectAsStateWithLifecycle()
    val activeCity by viewModel.activeCity.collectAsStateWithLifecycle()
    val remoteEventsUi by viewModel.islamicEventsState.collectAsStateWithLifecycle()
    val remoteEvents = (remoteEventsUi as? UiState.Success)?.data.orEmpty().filter { it.published }
    val activeSeasonResolved by viewModel.activeSeasonTheme.collectAsStateWithLifecycle()

    val events: List<IslamicEventDoc> = remember(remoteEvents) {
        if (remoteEvents.isNotEmpty()) {
            val remoteIds = remoteEvents.map { it.id }.toSet()
            (remoteEvents + IslamicEventPresets.builtInEvents.filterNot { it.id in remoteIds })
                .sortedWith(compareBy<IslamicEventDoc> { it.hijriMonth }.thenBy { it.hijriDay })
        } else {
            IslamicEventPresets.builtInEvents.sortedWith(compareBy<IslamicEventDoc> { it.hijriMonth }.thenBy { it.hijriDay })
        }
    }

    val upcomingDaysPreview = remember(localClock.gregorianIso, hijriOffset, activeCity.timeZoneId) {
        val tz = LocalTimeEngine.resolveTimeZone(activeCity.timeZoneId)
        (0..13).map { offset ->
            val cal = Calendar.getInstance(tz).apply {
                add(Calendar.DAY_OF_MONTH, offset)
            }
            val hijri = LocalTimeEngine.computeHijri(cal, hijriOffset)
            val snap = LocalTimeEngine.buildSnapshot(
                cityTimeZoneId = activeCity.timeZoneId,
                hijriDayOffset = hijriOffset,
                nowMillis = cal.timeInMillis
            )
            Triple(snap, hijri, cal.get(Calendar.DAY_OF_WEEK) == Calendar.FRIDAY)
        }
    }

    BackHandler(onBack = onBack)
    var activeTab by remember { mutableIntStateOf(0) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        if (strings.isArabic) "التقويم الهجري والمواسم" else "Hijri Calendar & Modes",
                        fontWeight = FontWeight.Bold
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("calendar_back_btn")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = strings.cancelBtn)
                    }
                }
            )
        }
    ) { padding ->
        Column(modifier = Modifier.fillMaxSize().padding(padding)) {
            PrimaryScrollableTabRow(selectedTabIndex = activeTab, edgePadding = 12.dp) {
                Tab(
                    selected = activeTab == 0,
                    onClick = { activeTab = 0 },
                    text = { Text(if (strings.isArabic) "التقويم الشهري والمحول" else "Monthly & Converter", maxLines = 1) },
                    modifier = Modifier.testTag("calendar_tab_monthly")
                )
                Tab(
                    selected = activeTab == 1,
                    onClick = { activeTab = 1 },
                    text = { Text(if (strings.isArabic) "المناسبات الهجرية" else "Occasions", maxLines = 1) },
                    modifier = Modifier.testTag("calendar_tab_events")
                )
                Tab(
                    selected = activeTab == 2,
                    onClick = { activeTab = 2 },
                    text = { Text(if (strings.isArabic) "١٤ يوماً قادمة" else "Next 14 Days", maxLines = 1) },
                    modifier = Modifier.testTag("calendar_tab_days")
                )
                Tab(
                    selected = activeTab == 3,
                    onClick = { activeTab = 3 },
                    text = { Text(if (strings.isArabic) "الأوضاع الموسمية" else "Modes", maxLines = 1) },
                    modifier = Modifier.testTag("calendar_tab_modes")
                )
            }

            LazyColumn(
                contentPadding = PaddingValues(16.dp, 14.dp, 16.dp, 110.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Today Offline Hijri Summary Card
                item {
                    Card(
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(
                                    text = if (strings.isArabic) localClock.hijri.formattedAr() else localClock.hijri.formattedEn(),
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    text = if (strings.isArabic)
                                        "${localClock.weekdayAr} • ${localClock.gregorianDisplayAr}"
                                    else "${localClock.weekdayEn} • ${localClock.gregorianDisplayEn}",
                                    style = MaterialTheme.typography.bodySmall
                                )
                                Text(
                                    text = if (strings.isArabic)
                                        "الموسم النشط: ${activeSeasonResolved.season.nameAr} • حساب محلي (أم القرى)"
                                    else "Active Mode: ${activeSeasonResolved.season.nameEn} • Offline Umm al-Qura",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
                                )
                            }
                            Icon(Icons.Filled.CalendarMonth, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(34.dp))
                        }
                    }
                }

                when (activeTab) {
                    0 -> {
                        item {
                            MonthlyHijriGridAndConverter(
                                timeZoneId = activeCity.timeZoneId,
                                hijriOffset = hijriOffset,
                                events = events,
                                isAr = strings.isArabic
                            )
                        }
                    }
                    1 -> {
                        items(events, key = { it.id }) { ev ->
                            val isThisMonth = ev.hijriMonth.toInt() == localClock.hijri.month
                            Card(
                                shape = RoundedCornerShape(18.dp),
                                colors = CardDefaults.cardColors(
                                    containerColor = if (isThisMonth) MaterialTheme.colorScheme.secondaryContainer
                                    else MaterialTheme.colorScheme.surfaceContainerLowest
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .border(
                                        1.dp,
                                        if (isThisMonth) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.outlineVariant,
                                        RoundedCornerShape(18.dp)
                                    )
                            ) {
                                Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.Top) {
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = MaterialTheme.colorScheme.primaryContainer,
                                        modifier = Modifier.size(54.dp)
                                    ) {
                                        Column(
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.Center
                                        ) {
                                            Text(
                                                text = ev.hijriDay.toInt().toArabicDigits(),
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.primary
                                            )
                                            Text(
                                                text = IslamicEventPresets.hijriMonthName(ev.hijriMonth.toInt(), strings.isArabic).take(6),
                                                style = MaterialTheme.typography.labelSmall
                                            )
                                        }
                                    }
                                    Spacer(Modifier.width(12.dp))
                                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Text(
                                            text = if (strings.isArabic) ev.titleAr else ev.titleEn.ifBlank { ev.titleAr },
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold
                                        )
                                        val desc = if (strings.isArabic) ev.descriptionAr else ev.descriptionEn.ifBlank { ev.descriptionAr }
                                        if (desc.isNotBlank()) {
                                            Text(desc, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                        Text(
                                            text = "${ev.hijriDay} ${IslamicEventPresets.hijriMonthName(ev.hijriMonth.toInt(), strings.isArabic)} • ${IslamicEventPresets.categoryLabel(ev.category, strings.isArabic)}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                }
                            }
                        }
                    }
                    2 -> {
                        items(upcomingDaysPreview) { (snap, hijri, isFriday) ->
                            Card(
                                shape = RoundedCornerShape(16.dp),
                                colors = CardDefaults.cardColors(
                                    containerColor = if (isFriday) MaterialTheme.colorScheme.secondaryContainer
                                    else MaterialTheme.colorScheme.surfaceContainerLowest
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(16.dp))
                            ) {
                                Row(
                                    modifier = Modifier.padding(14.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(Modifier.weight(1f)) {
                                        Text(
                                            text = if (strings.isArabic) "${snap.weekdayAr} • ${hijri.formattedAr()}"
                                            else "${snap.weekdayEn} • ${hijri.formattedEn()}",
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = if (strings.isArabic) snap.gregorianDisplayAr else snap.gregorianDisplayEn,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    if (isFriday) {
                                        Surface(shape = RoundedCornerShape(50), color = MaterialTheme.colorScheme.primary) {
                                            Text(
                                                text = if (strings.isArabic) "الجمعة • الكهف" else "Friday",
                                                color = MaterialTheme.colorScheme.onPrimary,
                                                style = MaterialTheme.typography.labelSmall,
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                    else -> {
                        // Quick interactive season modes (#15)
                        item {
                            SeasonModeActionCard(
                                icon = Icons.Filled.NightlightRound,
                                title = if (strings.isArabic) "وضع رمضان المبارك" else "Ramadan Mode",
                                body = if (strings.isArabic)
                                    "إمساكية رمضان دون إنترنت، تنبيهات السحور والإفطار، ختمة القرآن، وأذكار ليلة القدر."
                                else "Offline Imsakiyah, Suhoor/Iftar alerts, Khatmah tracker, and Laylatul Qadr duas.",
                                primaryBtnText = if (strings.isArabic) "فتح الإمساكية" else "Open Imsakiyah",
                                secondaryBtnText = if (strings.isArabic) "أذكار رمضان" else "Ramadan Azkar",
                                onPrimary = onOpenImsakiyah,
                                onSecondary = onOpenAzkar,
                                tag = "mode_card_ramadan"
                            )
                        }
                        item {
                            SeasonModeActionCard(
                                icon = Icons.Filled.Mosque,
                                title = if (strings.isArabic) "وضع الجمعة المباركة" else "Friday (Jumu'ah) Mode",
                                body = if (strings.isArabic)
                                    "قراءة سورة الكهف مباشرة، الإكثار من الصلاة على النبي ﷺ، وتحري ساعة الإجابة."
                                else "Direct Surah Al-Kahf reading, Salawat reminder, and accepted dua hour.",
                                primaryBtnText = if (strings.isArabic) "قراءة سورة الكهف" else "Read Al-Kahf",
                                secondaryBtnText = if (strings.isArabic) "أذكار الجمعة" else "Friday Azkar",
                                onPrimary = {
                                    onBack()
                                    viewModel.openSurah(18)
                                },
                                onSecondary = onOpenAzkar,
                                tag = "mode_card_friday"
                            )
                        }
                        item {
                            SeasonModeActionCard(
                                icon = Icons.Filled.Event,
                                title = if (strings.isArabic) "وضع الحج وعشر ذي الحجة" else "Hajj & Dhul-Hijjah Mode",
                                body = if (strings.isArabic)
                                    "التلبية، التكبير المطلق والمقيد، خير دعاء يوم عرفة، وآيات الحج في سورة البقرة والحج."
                                else "Talbiyah, Takbeer, best dua of Arafah, and Hajj verses.",
                                primaryBtnText = if (strings.isArabic) "سورة الحج" else "Surah Al-Hajj",
                                secondaryBtnText = if (strings.isArabic) "أذكار الحج" else "Hajj Azkar",
                                onPrimary = {
                                    onBack()
                                    viewModel.openSurah(22)
                                },
                                onSecondary = onOpenAzkar,
                                tag = "mode_card_hajj"
                            )
                        }
                        item {
                            Text(
                                text = if (strings.isArabic) "الثيمات الموسمية المعتمدة (${IslamicSeasonPresets.builtInSeasons.size})"
                                else "Built-in Islamic Themes (${IslamicSeasonPresets.builtInSeasons.size})",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        items(IslamicSeasonPresets.builtInSeasons, key = { it.seasonKey }) { s ->
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerLow,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Icon(Icons.Filled.AutoAwesome, null, tint = MaterialTheme.colorScheme.primary)
                                    Column(Modifier.weight(1f)) {
                                        Text(if (strings.isArabic) s.nameAr else s.nameEn, fontWeight = FontWeight.Bold)
                                        Text(if (strings.isArabic) s.greetingAr else s.greetingEn, style = MaterialTheme.typography.bodySmall)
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

@Composable
private fun SeasonModeActionCard(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    body: String,
    primaryBtnText: String,
    secondaryBtnText: String,
    onPrimary: () -> Unit,
    onSecondary: () -> Unit,
    tag: String
) {
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(18.dp))
            .testTag(tag)
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(icon, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(26.dp))
                Spacer(Modifier.width(10.dp))
                Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            }
            Text(body, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = onPrimary, modifier = Modifier.weight(1f)) {
                    Icon(Icons.Filled.MenuBook, null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(primaryBtnText, maxLines = 1)
                }
                OutlinedButton(onClick = onSecondary, modifier = Modifier.weight(1f)) {
                    Text(secondaryBtnText, maxLines = 1)
                }
            }
        }
    }
}

@Composable
private fun MonthlyHijriGridAndConverter(
    timeZoneId: String,
    hijriOffset: Int,
    events: List<IslamicEventDoc>,
    isAr: Boolean
) {
    val tz = remember(timeZoneId) { LocalTimeEngine.resolveTimeZone(timeZoneId) }
    var monthOffset by remember { mutableIntStateOf(0) }
    val monthCal = remember(monthOffset, tz) {
        Calendar.getInstance(tz).apply {
            set(Calendar.DAY_OF_MONTH, 1)
            add(Calendar.MONTH, monthOffset)
        }
    }
    val daysInMonth = monthCal.getActualMaximum(Calendar.DAY_OF_MONTH)
    val monthHeaderHijri = remember(monthOffset, hijriOffset, tz) {
        LocalTimeEngine.computeHijri(monthCal, hijriOffset)
    }
    val monthDays = remember(monthOffset, hijriOffset, tz) {
        (1..daysInMonth).map { dayNum ->
            val dCal = (monthCal.clone() as Calendar).apply { set(Calendar.DAY_OF_MONTH, dayNum) }
            val h = LocalTimeEngine.computeHijri(dCal, hijriOffset)
            val isFriday = dCal.get(Calendar.DAY_OF_WEEK) == Calendar.FRIDAY
            val hasEvent = events.any { it.hijriMonth.toInt() == h.month && it.hijriDay.toInt() == h.day }
            Triple(dayNum, h, isFriday to hasEvent)
        }
    }

    val todayCal = remember(tz) { Calendar.getInstance(tz) }
    var convYear by remember { mutableStateOf(todayCal.get(Calendar.YEAR).toString()) }
    var convMonth by remember { mutableStateOf((todayCal.get(Calendar.MONTH) + 1).toString()) }
    var convDay by remember { mutableStateOf(todayCal.get(Calendar.DAY_OF_MONTH).toString()) }

    val convertedHijri = remember(convYear, convMonth, convDay, hijriOffset, tz) {
        val y = convYear.toIntOrNull()?.coerceIn(1900, 2200)
        val m = convMonth.toIntOrNull()?.coerceIn(1, 12)
        val d = convDay.toIntOrNull()?.coerceIn(1, 31)
        if (y != null && m != null && d != null) {
            val c = Calendar.getInstance(tz).apply { set(y, m - 1, d, 12, 0, 0) }
            LocalTimeEngine.computeHijri(c, hijriOffset)
        } else null
    }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // Monthly Calendar Grid Card
        Card(
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(18.dp))
                .testTag("hijri_monthly_grid_card")
        ) {
            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = { monthOffset-- }, modifier = Modifier.testTag("calendar_prev_month_btn")) {
                        Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = if (isAr) "الشهر السابق" else "Previous Month")
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = "${monthCal.getDisplayName(Calendar.MONTH, Calendar.LONG, if (isAr) Locale.forLanguageTag("ar") else Locale.US) ?: ""} ${monthCal.get(Calendar.YEAR)}",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = if (isAr) "${monthHeaderHijri.monthAr} ${monthHeaderHijri.year.toArabicDigits()} هـ"
                            else "${monthHeaderHijri.monthEn} ${monthHeaderHijri.year} AH",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    IconButton(onClick = { monthOffset++ }, modifier = Modifier.testTag("calendar_next_month_btn")) {
                        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = if (isAr) "الشهر التالي" else "Next Month")
                    }
                }

                // 7-column grid rendered cleanly in Rows (no nested scrolling conflict in LazyColumn)
                monthDays.chunked(7).forEach { week ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        week.forEach { (gDay, hijri, flags) ->
                            val (isFriday, hasEvent) = flags
                            val isToday = monthOffset == 0 && gDay == todayCal.get(Calendar.DAY_OF_MONTH)
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(
                                        when {
                                            isToday -> MaterialTheme.colorScheme.primary
                                            hasEvent -> MaterialTheme.colorScheme.secondaryContainer
                                            isFriday -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                                            else -> MaterialTheme.colorScheme.surfaceContainerLow
                                        }
                                    )
                                    .padding(vertical = 5.dp)
                            ) {
                                Text(
                                    text = "${hijri.day}",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.sp,
                                    color = if (isToday) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "$gDay",
                                    fontSize = 9.sp,
                                    color = if (isToday) MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.8f)
                                    else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        repeat(7 - week.size) {
                            Spacer(Modifier.weight(1f))
                        }
                    }
                }
            }
        }

        // Gregorian -> Hijri Date Converter Card
        Card(
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(18.dp))
                .testTag("hijri_converter_card")
        ) {
            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(Icons.Filled.SwapHoriz, null, tint = MaterialTheme.colorScheme.primary)
                    Text(
                        if (isAr) "محول التاريخ (ميلادي ← هجري)" else "Date Converter (Gregorian -> Hijri)",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = convDay,
                        onValueChange = { convDay = it.filter { c -> c.isDigit() }.take(2) },
                        label = { Text(if (isAr) "اليوم" else "Day") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f).testTag("conv_day_input")
                    )
                    OutlinedTextField(
                        value = convMonth,
                        onValueChange = { convMonth = it.filter { c -> c.isDigit() }.take(2) },
                        label = { Text(if (isAr) "الشهر" else "Month") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f).testTag("conv_month_input")
                    )
                    OutlinedTextField(
                        value = convYear,
                        onValueChange = { convYear = it.filter { c -> c.isDigit() }.take(4) },
                        label = { Text(if (isAr) "السنة" else "Year") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1.2f).testTag("conv_year_input")
                    )
                }
                convertedHijri?.let { h ->
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.primaryContainer,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = if (isAr) h.formattedAr() else h.formattedEn(),
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                }
            }
        }
    }
}
