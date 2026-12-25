package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Book
import androidx.compose.material.icons.filled.CheckBox
import androidx.compose.material.icons.filled.CheckBoxOutlineBlank
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.HistoryEdu
import androidx.compose.material.icons.filled.LibraryMusic
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Mosque
import androidx.compose.material.icons.filled.OfflinePin
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Radio
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SelfImprovement
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PrimaryScrollableTabRow
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.example.R
import com.example.data.RadioEpisodeDownloadEntity
import com.example.model.AudioUrlResolver
import com.example.model.AuthenticEditions
import com.example.model.EditionOption
import com.example.model.PersonalRadioStationDoc
import com.example.model.RadioCatalogValidator
import com.example.model.RadioCategory
import com.example.model.RadioCountry
import com.example.model.RadioDownloadStatus
import com.example.model.RadioHealthStatus
import com.example.model.RadioStationDoc
import com.example.model.SurahInfo
import com.example.ui.theme.Emerald900
import com.example.ui.theme.Emerald950
import com.example.ui.theme.Gold300
import com.example.ui.theme.Gold400

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OfflineRadioScreen(
    controller: OfflineRadioController,
    audioController: com.example.data.AudioPlayerController,
    onBack: () -> Unit,
    onOpenDownloadManager: () -> Unit = {},
    snackbarHostState: SnackbarHostState = remember { SnackbarHostState() },
    reciters: List<EditionOption> = AuthenticEditions.defaultReciters,
    surahs: List<SurahInfo> = emptyList()
) {
    val strings = appStrings()
    val isAr = strings.isArabic
    val isOnline by controller.isOnline.collectAsStateWithLifecycle()
    val isSyncing by controller.isSyncingDirectory.collectAsStateWithLifecycle()
    val stations by controller.stations.collectAsStateWithLifecycle()
    val episodes by controller.episodes.collectAsStateWithLifecycle()
    val personalStations by controller.personalStations.collectAsStateWithLifecycle()
    val personalTracksMap by controller.personalTracksByStation.collectAsStateWithLifecycle()
    val favorites by controller.favoriteIds.collectAsStateWithLifecycle()
    val downloads by controller.downloads.collectAsStateWithLifecycle()
    val resumeMap by controller.resumeMap.collectAsStateWithLifecycle()
    val storage by controller.storageSummary.collectAsStateWithLifecycle()
    val dlState by controller.downloadManagerState.collectAsStateWithLifecycle()
    val audioState by audioController.state.collectAsStateWithLifecycle()

    var selectedTab by remember { mutableIntStateOf(0) } // 0=Live, 1=Local&Personal, 2=Favorites, 3=Storage
    var searchQuery by remember { mutableStateOf("") }
    var categoryFilter by remember { mutableStateOf("all") }
    var countryFilter by remember { mutableStateOf(RadioCountry.ALL.code) }
    var showCreatePersonalSheet by remember { mutableStateOf(false) }
    var activeStationSheet by remember { mutableStateOf<RadioStationDoc?>(null) }
    var confirmDeleteStation by remember { mutableStateOf<RadioStationDoc?>(null) }
    var confirmDeletePersonal by remember { mutableStateOf<PersonalRadioStationDoc?>(null) }
    var confirmDeleteEpisode by remember { mutableStateOf<RadioEpisodeDownloadEntity?>(null) }

    val enabledStations = remember(stations) { stations.filter { it.enabled } }

    val visibleLiveStations = remember(enabledStations, searchQuery, categoryFilter, countryFilter) {
        enabledStations.filter { st ->
            val q = searchQuery.trim()
            val matchesQuery = q.isBlank() ||
                st.nameAr.contains(q, ignoreCase = true) ||
                st.nameEn.contains(q, ignoreCase = true) ||
                st.descriptionAr.contains(q, ignoreCase = true) ||
                st.reciterHintAr.contains(q, ignoreCase = true) ||
                st.reciterHintEn.contains(q, ignoreCase = true) ||
                st.countryAr.contains(q, ignoreCase = true) ||
                st.countryEn.contains(q, ignoreCase = true)
            val matchesCat = categoryFilter == "all" || st.category == categoryFilter
            val matchesCountry = countryFilter == RadioCountry.ALL.code || st.countryCode.equals(countryFilter, ignoreCase = true)
            matchesQuery && matchesCat && matchesCountry
        }.sortedWith(compareByDescending<RadioStationDoc> { it.featured }.thenByDescending { it.hasLiveStream }.thenBy { it.sortOrder })
    }

    val offlineReadyStations = remember(enabledStations, downloads) {
        enabledStations.filter { st ->
            downloads.any { it.stationId == st.id && it.downloadStatus == RadioDownloadStatus.COMPLETED }
        }
    }

    val favoriteStations = remember(enabledStations, favorites) {
        enabledStations.filter { it.id in favorites }
    }

    BackHandler { onBack() }

    val seasonSpec = com.example.ui.theme.LocalSeasonalThemeSpec.current

    Scaffold(
        modifier = Modifier.safeDrawingPadding(),
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = seasonSpec.heroStartColor,
                    titleContentColor = seasonSpec.accentColor,
                    navigationIconContentColor = seasonSpec.accentColor,
                    actionIconContentColor = seasonSpec.accentColor
                ),
                title = {
                    Column {
                        Text(
                            text = if (isAr) "الإذاعة الإسلامية المباشرة والمحلية" else "Islamic Radio — Live & Offline",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = if (isAr) "بث مباشر رسمي • إذاعات محلية وشخصية دون إنترنت" else "Official live streams • Offline & personal playlists",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White.copy(alpha = 0.84f),
                            maxLines = 1
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.size(48.dp).testTag("radio_back_btn")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = if (isAr) "رجوع" else "Back")
                    }
                },
                actions = {
                    IconButton(
                        onClick = onOpenDownloadManager,
                        modifier = Modifier.size(48.dp).testTag("radio_open_dm_btn")
                    ) {
                        Icon(
                            Icons.Filled.Download,
                            contentDescription = if (isAr) "مدير التنزيلات المركزي" else "Download Manager"
                        )
                    }
                    IconButton(
                        onClick = { controller.syncOfficialLiveDirectory(isAr) },
                        enabled = !isSyncing,
                        modifier = Modifier.size(48.dp).testTag("radio_sync_directory_btn")
                    ) {
                        if (isSyncing) {
                            CircularProgressIndicator(modifier = Modifier.size(20.dp), color = seasonSpec.accentColor, strokeWidth = 2.dp)
                        } else {
                            Icon(Icons.Filled.Sync, contentDescription = if (isAr) "تحديث دليل الإذاعات" else "Sync directory")
                        }
                    }
                }
            )
        }
    ) { padding ->
        Column(modifier = Modifier.fillMaxSize().padding(padding)) {
            // Seasonal Hero Strip with Real Connectivity & Stats
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Brush.horizontalGradient(listOf(seasonSpec.heroStartColor, seasonSpec.heroEndColor)))
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_hero_emerald),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    alpha = 0.22f,
                    modifier = Modifier.matchParentSize()
                )
                SeasonMotifOverlay(
                    motifStyle = seasonSpec.motifStyle,
                    accentColor = seasonSpec.accentColor,
                    animationStyle = seasonSpec.animationStyle,
                    modifier = Modifier.matchParentSize()
                )
                Column(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = if (isOnline) Color(0xFF14532D) else Color(0xFF451A03),
                            border = BorderStroke(1.dp, if (isOnline) seasonSpec.accentColor.copy(alpha = 0.7f) else Color(0xFFF59E0B)),
                            modifier = Modifier.testTag("radio_connectivity_badge")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = if (isOnline) Icons.Filled.Wifi else Icons.Filled.CloudOff,
                                    contentDescription = null,
                                    tint = if (isOnline) seasonSpec.accentColor else Color(0xFFFCD34D),
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = if (isOnline) {
                                        if (isAr) "متصل • البث المباشر والتنزيل متاح" else "Online • Live & Downloads Ready"
                                    } else {
                                        if (isAr) "غير متصل • الإذاعات المحلية فقط" else "Offline • Local Playlists Only"
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White
                                )
                            }
                        }
                        if (isOnline) {
                            TextButton(
                                onClick = { controller.verifyAllLiveStreams(isAr) },
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                            ) {
                                Text(if (isAr) "فحص البث" else "Check Health", style = MaterialTheme.typography.labelSmall, color = seasonSpec.accentColor)
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        RadioStatPill(
                            label = if (isAr) "مباشرة" else "Live",
                            value = "${enabledStations.count { it.hasLiveStream }}",
                            modifier = Modifier.weight(1f)
                        )
                        RadioStatPill(
                            label = if (isAr) "محلية/خاصة" else "Local/Custom",
                            value = "${offlineReadyStations.size + personalStations.size}",
                            modifier = Modifier.weight(1f)
                        )
                        RadioStatPill(
                            label = if (isAr) "المساحة" else "Used",
                            value = AudioUrlResolver.formatBytes(storage.totalDownloadedBytes),
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            // Live stream timeout fallback banner
            if (audioState.liveStreamTimedOut) {
                Surface(
                    color = MaterialTheme.colorScheme.errorContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Filled.CloudOff, contentDescription = null, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(18.dp))
                        Text(
                            text = if (isAr) "تعذّر البث المباشر — انتقل للاستماع دون إنترنت" else "Live stream unavailable — switch to offline",
                            style = MaterialTheme.typography.labelSmall,
                            modifier = Modifier.weight(1f),
                            color = MaterialTheme.colorScheme.onErrorContainer
                        )
                        Button(
                            onClick = {
                                controller.switchToBestOfflineStation(isAr)
                                selectedTab = 1
                            },
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary, contentColor = com.example.ui.theme.LocalSeasonalThemeSpec.current.accentColor),
                            modifier = Modifier.testTag("radio_timeout_fallback_btn")
                        ) {
                            Text(if (isAr) "محلي" else "Offline", style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
            }

            PrimaryScrollableTabRow(selectedTabIndex = selectedTab, edgePadding = 8.dp) {
                Tab(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    text = { Text(if (isAr) "إذاعات الإنترنت (${enabledStations.size})" else "Live Radio (${enabledStations.size})", maxLines = 1) },
                    modifier = Modifier.testTag("radio_tab_live")
                )
                Tab(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    text = { Text(if (isAr) "المحلية والخاصة (${offlineReadyStations.size + personalStations.size})" else "Local & Custom", maxLines = 1) },
                    modifier = Modifier.testTag("radio_tab_local")
                )
                Tab(
                    selected = selectedTab == 2,
                    onClick = { selectedTab = 2 },
                    text = { Text(if (isAr) "المفضلة (${favoriteStations.size})" else "Favorites (${favoriteStations.size})", maxLines = 1) },
                    modifier = Modifier.testTag("radio_tab_favorites")
                )
                Tab(
                    selected = selectedTab == 3,
                    onClick = { selectedTab = 3 },
                    text = { Text(if (isAr) "التنزيلات" else "Storage", maxLines = 1) },
                    modifier = Modifier.testTag("radio_tab_storage")
                )
            }

            when (selectedTab) {
                0 -> {
                    LazyColumn(
                        contentPadding = PaddingValues(18.dp, 14.dp, 18.dp, 128.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        item {
                            OutlinedTextField(
                                value = searchQuery,
                                onValueChange = { searchQuery = it },
                                placeholder = { Text(if (isAr) "ابحث باسم الإذاعة، القارئ، أو الدولة..." else "Search station, reciter, or country...") },
                                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                                trailingIcon = {
                                    if (searchQuery.isNotBlank()) {
                                        IconButton(onClick = { searchQuery = "" }) { Icon(Icons.Filled.Close, null) }
                                    }
                                },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth().testTag("radio_search_input"),
                                shape = RoundedCornerShape(16.dp)
                            )
                        }

                        // Country Filter Chips
                        item {
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(
                                    text = if (isAr) "تصفية حسب الدولة" else "Filter by Country",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    RadioCountry.entries.forEach { country ->
                                        FilterChip(
                                            selected = countryFilter == country.code,
                                            onClick = { countryFilter = country.code },
                                            label = { Text(if (isAr) country.nameAr else country.nameEn, maxLines = 1) },
                                            colors = FilterChipDefaults.filterChipColors(
                                                selectedContainerColor = com.example.ui.theme.LocalSeasonalThemeSpec.current.heroStartColor,
                                                selectedLabelColor = com.example.ui.theme.LocalSeasonalThemeSpec.current.accentColor
                                            ),
                                            modifier = Modifier.testTag("radio_country_${country.code.lowercase()}")
                                        )
                                    }
                                }
                            }
                        }

                        // Category Filter Chips (incl. Hadith, Ruqyah, Tajweed)
                        item {
                            val chips = listOf("all" to (if (isAr) "الكل" else "All")) +
                                RadioCategory.entries.map { it.key to (if (isAr) it.labelAr else it.labelEn) }
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(
                                    text = if (isAr) "تصفية حسب النوع والتصنيف" else "Filter by Type & Category",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    chips.forEach { (key, label) ->
                                        FilterChip(
                                            selected = categoryFilter == key,
                                            onClick = { categoryFilter = key },
                                            label = { Text(label, maxLines = 1) },
                                            colors = FilterChipDefaults.filterChipColors(
                                                selectedContainerColor = MaterialTheme.colorScheme.primary,
                                                selectedLabelColor = com.example.ui.theme.LocalSeasonalThemeSpec.current.accentColor
                                            )
                                        )
                                    }
                                }
                            }
                        }

                        item {
                            OutlinedButton(
                                onClick = { controller.syncOfficialLiveDirectory(isAr) },
                                enabled = isOnline && !isSyncing,
                                modifier = Modifier.fillMaxWidth().testTag("radio_sync_mp3quran_banner")
                            ) {
                                Icon(Icons.Filled.Sync, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = if (isAr) "جلب عشرات الإذاعات الرسمية من دليل MP3Quran" else "Sync Official Stations from MP3Quran Directory",
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        items(visibleLiveStations, key = { it.id }) { st ->
                            val stEps = episodes.filter { it.stationId == st.id && it.published }
                            val stDownloads = downloads.filter { it.stationId == st.id && it.downloadStatus == RadioDownloadStatus.COMPLETED }
                            val stActiveDl = downloads.any {
                                it.stationId == st.id && (it.downloadStatus == RadioDownloadStatus.DOWNLOADING || it.downloadStatus == RadioDownloadStatus.QUEUED)
                            }
                            val isPlayingThis = audioState.isPlaying && audioState.radioStationId == st.id
                            val resume = resumeMap[st.id]
                            RadioStationCard(
                                station = st,
                                isArabic = isAr,
                                isOnline = isOnline,
                                isFavorite = st.id in favorites,
                                isPlaying = isPlayingThis,
                                episodeCount = stEps.size,
                                downloadedCount = stDownloads.size,
                                downloadedBytes = stDownloads.sumOf { it.totalBytes.coerceAtLeast(it.downloadedBytes) },
                                isDownloading = stActiveDl,
                                hasResume = resume != null && stDownloads.any { it.episodeId == resume.lastEpisodeId },
                                onToggleFavorite = { controller.toggleFavorite(st.id, isAr) },
                                onPlayOffline = { controller.playStationOffline(st, isAr) },
                                onPlayLive = { controller.playStationLiveOrFallback(st, isAr) },
                                onOpenEpisodes = { activeStationSheet = st }
                            )
                        }
                    }
                }

                1 -> {
                    LazyColumn(
                        contentPadding = PaddingValues(18.dp, 14.dp, 18.dp, 128.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        item {
                            Button(
                                onClick = { showCreatePersonalSheet = true },
                                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary, contentColor = com.example.ui.theme.LocalSeasonalThemeSpec.current.accentColor),
                                modifier = Modifier.fillMaxWidth().height(48.dp).testTag("radio_new_personal_btn")
                            ) {
                                Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text(if (isAr) "إنشاء إذاعة شخصية (اختر عدة قراء وسور)" else "Create Personal Radio (Multi-Reciter)", fontWeight = FontWeight.Bold)
                            }
                        }

                        if (personalStations.isNotEmpty()) {
                            item {
                                Text(
                                    text = if (isAr) "إذاعاتك الخاصة (${personalStations.size})" else "Your Personal Stations (${personalStations.size})",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            items(personalStations, key = { "p_${it.id}" }) { ps ->
                                val tracks = personalTracksMap[ps.id].orEmpty()
                                val doneCount = downloads.count { it.stationId == ps.id && it.downloadStatus == RadioDownloadStatus.COMPLETED }
                                Card(
                                    shape = RoundedCornerShape(18.dp),
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.55f)),
                                    modifier = Modifier.fillMaxWidth().testTag("personal_station_${ps.id}")
                                ) {
                                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Icon(Icons.Filled.LibraryMusic, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(28.dp))
                                            Spacer(Modifier.width(10.dp))
                                            Column(Modifier.weight(1f)) {
                                                Text(if (isAr) ps.nameAr else ps.nameEn, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                                Text(
                                                    text = if (isAr) "${tracks.size} مقاطع • محمّل $doneCount/${tracks.size}" else "${tracks.size} tracks • Downloaded $doneCount/${tracks.size}",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                            IconButton(onClick = { confirmDeletePersonal = ps }) {
                                                Icon(Icons.Filled.Delete, contentDescription = if (isAr) "حذف الإذاعة الخاصة" else "Delete", tint = MaterialTheme.colorScheme.error)
                                            }
                                        }
                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                            Button(
                                                onClick = { controller.playPersonalStationOffline(ps, isAr) },
                                                enabled = doneCount > 0,
                                                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary, contentColor = com.example.ui.theme.LocalSeasonalThemeSpec.current.accentColor),
                                                modifier = Modifier.weight(1f).height(42.dp)
                                            ) {
                                                Icon(Icons.Filled.OfflinePin, null, modifier = Modifier.size(16.dp))
                                                Spacer(Modifier.width(4.dp))
                                                Text(if (isAr) "تشغيل محلي" else "Play Offline", style = MaterialTheme.typography.labelMedium)
                                            }
                                            if (doneCount < tracks.size) {
                                                OutlinedButton(
                                                    onClick = { controller.downloadPersonalStation(ps, isAr) },
                                                    enabled = isOnline,
                                                    modifier = Modifier.weight(1f).height(42.dp)
                                                ) {
                                                    Icon(Icons.Filled.Download, null, modifier = Modifier.size(16.dp))
                                                    Spacer(Modifier.width(4.dp))
                                                    Text(if (isAr) "تنزيل الكل" else "Download All", style = MaterialTheme.typography.labelMedium)
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        if (offlineReadyStations.isNotEmpty()) {
                            item {
                                Text(
                                    text = if (isAr) "الإذاعات الجاهزة دون إنترنت (${offlineReadyStations.size})" else "Offline-Ready Stations (${offlineReadyStations.size})",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            items(offlineReadyStations, key = { "off_${it.id}" }) { st ->
                                val stDownloads = downloads.filter { it.stationId == st.id && it.downloadStatus == RadioDownloadStatus.COMPLETED }
                                val stEps = episodes.filter { it.stationId == st.id && it.published }
                                val resume = resumeMap[st.id]
                                RadioStationCard(
                                    station = st,
                                    isArabic = isAr,
                                    isOnline = isOnline,
                                    isFavorite = st.id in favorites,
                                    isPlaying = audioState.isPlaying && audioState.radioStationId == st.id && audioState.isOfflineRadioPlaylist,
                                    episodeCount = stEps.size,
                                    downloadedCount = stDownloads.size,
                                    downloadedBytes = stDownloads.sumOf { it.totalBytes.coerceAtLeast(it.downloadedBytes) },
                                    isDownloading = false,
                                    hasResume = resume != null && stDownloads.any { it.episodeId == resume.lastEpisodeId },
                                    onToggleFavorite = { controller.toggleFavorite(st.id, isAr) },
                                    onPlayOffline = { controller.playStationOffline(st, isAr) },
                                    onPlayLive = { controller.playStationLiveOrFallback(st, isAr) },
                                    onOpenEpisodes = { activeStationSheet = st }
                                )
                            }
                        } else if (personalStations.isEmpty()) {
                            item {
                                Card(
                                    shape = RoundedCornerShape(20.dp),
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        modifier = Modifier.padding(24.dp).fillMaxWidth(),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Icon(Icons.Filled.CloudDownload, contentDescription = null, modifier = Modifier.size(44.dp), tint = MaterialTheme.colorScheme.secondary)
                                        Text(
                                            text = if (isAr) "أنشئ إذاعتك الخاصة أو نزّل أي محطة" else "Create a custom station or download tracks",
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = if (isAr) "اضغط «إنشاء إذاعة شخصية» لجمع سور مختارة من أكثر من قارئ في إذاعة متواصلة تعمل دون إنترنت." else "Tap Create Personal Radio to combine surahs from multiple reciters into one continuous offline station.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                2 -> {
                    LazyColumn(
                        contentPadding = PaddingValues(18.dp, 14.dp, 18.dp, 128.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        if (favoriteStations.isEmpty()) {
                            item {
                                Card(
                                    shape = RoundedCornerShape(20.dp),
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        modifier = Modifier.padding(28.dp).fillMaxWidth(),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Icon(Icons.Filled.FavoriteBorder, contentDescription = null, modifier = Modifier.size(44.dp), tint = MaterialTheme.colorScheme.secondary)
                                        Text(if (isAr) "لا توجد محطات في المفضلة بعد" else "No Favorite Stations Yet", fontWeight = FontWeight.Bold)
                                        Text(
                                            text = if (isAr) "اضغط على رمز القلب بجانب أي إذاعة لحفظها هنا للوصول السريع." else "Tap the heart icon on any station to save it here.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        } else {
                            items(favoriteStations, key = { "fav_${it.id}" }) { st ->
                                val stEps = episodes.filter { it.stationId == st.id && it.published }
                                val stDownloads = downloads.filter { it.stationId == st.id && it.downloadStatus == RadioDownloadStatus.COMPLETED }
                                val resume = resumeMap[st.id]
                                RadioStationCard(
                                    station = st,
                                    isArabic = isAr,
                                    isOnline = isOnline,
                                    isFavorite = true,
                                    isPlaying = audioState.isPlaying && audioState.radioStationId == st.id,
                                    episodeCount = stEps.size,
                                    downloadedCount = stDownloads.size,
                                    downloadedBytes = stDownloads.sumOf { it.totalBytes.coerceAtLeast(it.downloadedBytes) },
                                    isDownloading = false,
                                    hasResume = resume != null && stDownloads.any { it.episodeId == resume.lastEpisodeId },
                                    onToggleFavorite = { controller.toggleFavorite(st.id, isAr) },
                                    onPlayOffline = { controller.playStationOffline(st, isAr) },
                                    onPlayLive = { controller.playStationLiveOrFallback(st, isAr) },
                                    onOpenEpisodes = { activeStationSheet = st }
                                )
                            }
                        }
                    }
                }

                else -> {
                    RadioStorageTab(
                        downloads = downloads,
                        stations = stations,
                        storage = storage,
                        integrityReport = dlState.integrityReport,
                        isAr = isAr,
                        onVerifyAll = { controller.downloadManager.verifyAllIntegrity(isAr) },
                        onPauseAll = { controller.downloadManager.pauseAll() },
                        onResumeAll = { controller.downloadManager.resumeAllPaused() },
                        onPauseOne = { controller.downloadManager.pauseDownload(it) },
                        onResumeOne = { controller.downloadManager.resumeDownload(it) },
                        onCancelOne = { controller.downloadManager.cancelDownload(it) },
                        onPlayCompleted = { ep ->
                            val st = stations.firstOrNull { it.id == ep.stationId }
                            if (st != null) controller.playStationOffline(st, isAr, startEpisodeId = ep.episodeId)
                        },
                        onRedownloadEpisode = { ep ->
                            if (isOnline) controller.downloadManager.redownloadEpisode(ep.episodeId)
                            else controller.downloadManager.onDownloadMessage?.invoke(
                                if (isAr) "اتصل بالإنترنت لإعادة التنزيل" else "Connect to re-download"
                            )
                        },
                        onConfirmDeleteStation = { confirmDeleteStation = it },
                        onConfirmDeleteEpisode = { confirmDeleteEpisode = it }
                    )
                }
            }
        }
    }

    if (showCreatePersonalSheet) {
        PersonalRadioBuilderSheet(
            reciters = reciters,
            surahs = surahs,
            isArabic = isAr,
            isOnline = isOnline,
            onDismiss = { showCreatePersonalSheet = false },
            onCreate = { name, tracks, autoDl ->
                controller.createPersonalStation(name, "", tracks, isAr, autoDl) {
                    showCreatePersonalSheet = false
                }
            }
        )
    }

    var pendingRadioDownload by remember {
        mutableStateOf<Triple<com.example.model.RadioStationDoc, List<com.example.model.RadioEpisodeDoc>, Boolean>?>(null)
    }

    activeStationSheet?.let { st ->
        RadioEpisodesBottomSheet(
            station = st,
            stEpisodes = controller.episodesForStation(st.id),
            downloads = downloads,
            audioState = audioState,
            isAr = isAr,
            onDismiss = { activeStationSheet = null },
            onDownloadFull = {
                val eligible = controller.episodesForStation(st.id).filter { it.isDownloadEligible }
                if (eligible.isNotEmpty()) pendingRadioDownload = Triple(st, eligible, true)
                else controller.downloadFullStation(st, isAr)
            },
            onDownloadSelected = { eps ->
                val eligible = eps.filter { it.isDownloadEligible }
                if (eligible.isNotEmpty()) pendingRadioDownload = Triple(st, eligible, false)
            },
            onPlayEpisode = { controller.playEpisode(it, st, isAr) },
            onPauseDownload = { controller.downloadManager.pauseDownload(it) },
            onResumeDownload = { controller.downloadManager.resumeDownload(it) },
            onConfirmDeleteEpisode = { confirmDeleteEpisode = it }
        )
    }

    pendingRadioDownload?.let { (st, eps, isFullStation) ->
        val sampleEp = eps.first()
        val sampleVariants = remember(eps) {
            val base = com.example.model.AudioQualityResolver.getAvailableVariantsForEpisode(sampleEp)
            if (eps.size == 1) base
            else base.map { v ->
                val totalEst = eps.sumOf { ep ->
                    val ev = com.example.model.AudioQualityResolver.pickPreferredVariant(
                        com.example.model.AudioQualityResolver.getAvailableVariantsForEpisode(ep),
                        v.quality
                    )
                    ev?.estimatedSizeBytes?.takeIf { it > 0L } ?: ep.estimatedSizeBytes
                }
                v.copy(estimatedSizeBytes = totalEst)
            }
        }
        val qualityPolicy by com.example.model.AudioQualityPolicyStore.policy.collectAsStateWithLifecycle()
        val radioDmSettings = audioController.downloadManager.getDownloadSettings()
        AudioQualityPickerSheet(
            titleAr = if (isFullStation) st.nameAr else if (eps.size == 1) sampleEp.titleAr else "${eps.size} حلقات محددة",
            titleEn = if (isFullStation) st.nameEn else if (eps.size == 1) sampleEp.titleEn else "${eps.size} selected episodes",
            subtitleAr = if (isFullStation) "${eps.size} حلقة مسجلة قابلة للتنزيل" else st.nameAr,
            subtitleEn = if (isFullStation) "${eps.size} downloadable episodes" else st.nameEn,
            availableVariants = sampleVariants,
            settings = radioDmSettings,
            policy = qualityPolicy,
            isOnline = isOnline,
            isWifi = audioController.downloadManager.isWifiConnected(),
            isArabic = isAr,
            onSaveDefaultQuality = { q ->
                val updated = radioDmSettings.copy(defaultQualityKey = q.key).normalized()
                audioController.downloadManager.updateDownloadSettings(updated)
                controller.downloadManager.updateDownloadSettings(updated)
            },
            onDismiss = { pendingRadioDownload = null },
            onConfirm = { chosen ->
                if (isFullStation) controller.downloadFullStation(st, isAr, chosen.quality)
                else controller.downloadSelectedEpisodes(eps, isAr, chosen.quality)
                pendingRadioDownload = null
            }
        )
    }

    confirmDeleteStation?.let { st ->
        AlertDialog(
            onDismissRequest = { confirmDeleteStation = null },
            title = { Text(if (isAr) "حذف ملفات المحطة؟" else "Delete Station Downloads?") },
            text = {
                Text(
                    if (isAr) "سيتم حذف جميع الملفات الصوتية المحمّلة لإذاعة «${st.nameAr}» من الجهاز فقط. هل تريد المتابعة؟"
                    else "All downloaded audio files for \"${st.nameEn}\" will be removed from this device. Continue?"
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        controller.downloadManager.deleteStationDownloads(st.id)
                        confirmDeleteStation = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) { Text(if (isAr) "حذف" else "Delete") }
            },
            dismissButton = { TextButton(onClick = { confirmDeleteStation = null }) { Text(if (isAr) "إلغاء" else "Cancel") } }
        )
    }

    confirmDeletePersonal?.let { ps ->
        AlertDialog(
            onDismissRequest = { confirmDeletePersonal = null },
            title = { Text(if (isAr) "حذف الإذاعة الخاصة؟" else "Delete Personal Station?") },
            text = {
                Text(
                    if (isAr) "سيتم حذف «${ps.nameAr}» مع ملفاتها الصوتية المحمّلة من الجهاز. هل تريد المتابعة؟"
                    else "Delete \"${ps.nameEn}\" and its downloaded local files?"
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        controller.deletePersonalStation(ps, isAr)
                        confirmDeletePersonal = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) { Text(if (isAr) "حذف" else "Delete") }
            },
            dismissButton = { TextButton(onClick = { confirmDeletePersonal = null }) { Text(if (isAr) "إلغاء" else "Cancel") } }
        )
    }

    confirmDeleteEpisode?.let { ep ->
        AlertDialog(
            onDismissRequest = { confirmDeleteEpisode = null },
            title = { Text(if (isAr) "حذف الملف المحمّل؟" else "Delete Downloaded File?") },
            text = {
                Text(
                    if (isAr) "هل تريد حذف «${ep.titleAr}» (${AudioUrlResolver.formatBytes(ep.totalBytes.coerceAtLeast(ep.downloadedBytes))}) من التخزين المحلي؟"
                    else "Remove \"${ep.titleEn}\" from local storage?"
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        controller.downloadManager.deleteEpisode(ep.episodeId)
                        confirmDeleteEpisode = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) { Text(if (isAr) "حذف" else "Delete") }
            },
            dismissButton = { TextButton(onClick = { confirmDeleteEpisode = null }) { Text(if (isAr) "إلغاء" else "Cancel") } }
        )
    }
}

@Composable
private fun RadioStorageTab(
    downloads: List<RadioEpisodeDownloadEntity>,
    stations: List<RadioStationDoc>,
    storage: com.example.model.RadioStorageSummary,
    integrityReport: String?,
    isAr: Boolean,
    onVerifyAll: () -> Unit,
    onPauseAll: () -> Unit,
    onResumeAll: () -> Unit,
    onPauseOne: (String) -> Unit,
    onResumeOne: (String) -> Unit,
    onCancelOne: (String) -> Unit,
    onPlayCompleted: (RadioEpisodeDownloadEntity) -> Unit,
    onRedownloadEpisode: (RadioEpisodeDownloadEntity) -> Unit,
    onConfirmDeleteStation: (RadioStationDoc) -> Unit,
    onConfirmDeleteEpisode: (RadioEpisodeDownloadEntity) -> Unit
) {
    val activeOrPaused = downloads.filter { it.downloadStatus != RadioDownloadStatus.COMPLETED }
    val completedGrouped = downloads.filter { it.downloadStatus == RadioDownloadStatus.COMPLETED }.groupBy { it.stationId }

    LazyColumn(
        contentPadding = PaddingValues(18.dp, 14.dp, 18.dp, 128.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.45f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.Storage, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(Modifier.width(8.dp))
                        Text(if (isAr) "إدارة مساحة التخزين وسلامة الملفات" else "Storage & Integrity Management", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    }
                    Text(
                        text = if (isAr) {
                            "مستخدم للإذاعة: ${AudioUrlResolver.formatBytes(storage.totalDownloadedBytes)} (${storage.downloadedFilesCount} ملفات) • المساحة الحرة على الجهاز: ${AudioUrlResolver.formatBytes(storage.deviceFreeBytes)}"
                        } else {
                            "Radio storage: ${AudioUrlResolver.formatBytes(storage.totalDownloadedBytes)} (${storage.downloadedFilesCount} files) • Device free: ${AudioUrlResolver.formatBytes(storage.deviceFreeBytes)}"
                        },
                        style = MaterialTheme.typography.bodySmall
                    )
                    Text(
                        text = if (isAr) "لا يتم حذف أي ملف صوتي تلقائياً دون موافقتك الصريحة." else "Files are never auto-deleted without your confirmation.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    integrityReport?.let { rep ->
                        Text(rep, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedButton(onClick = onVerifyAll, modifier = Modifier.weight(1f).testTag("radio_verify_all_btn")) {
                            Icon(Icons.Filled.Verified, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(if (isAr) "فحص السلامة" else "Verify", maxLines = 1)
                        }
                        if (activeOrPaused.any { it.downloadStatus == RadioDownloadStatus.DOWNLOADING || it.downloadStatus == RadioDownloadStatus.QUEUED }) {
                            OutlinedButton(onClick = onPauseAll, modifier = Modifier.weight(1f)) {
                                Icon(Icons.Filled.Pause, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(if (isAr) "إيقاف الكل" else "Pause All", maxLines = 1)
                            }
                        } else if (activeOrPaused.any { it.downloadStatus == RadioDownloadStatus.PAUSED || it.downloadStatus == RadioDownloadStatus.FAILED }) {
                            Button(
                                onClick = onResumeAll,
                                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary, contentColor = com.example.ui.theme.LocalSeasonalThemeSpec.current.accentColor),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(if (isAr) "استكمال الكل" else "Resume All", maxLines = 1)
                            }
                        }
                    }
                }
            }
        }

        if (activeOrPaused.isNotEmpty()) {
            items(activeOrPaused, key = { "task_${it.episodeId}" }) { row ->
                val isFailed = row.downloadStatus == RadioDownloadStatus.FAILED
                val isActiveOrQueued = row.downloadStatus == RadioDownloadStatus.DOWNLOADING || row.downloadStatus == RadioDownloadStatus.QUEUED
                val statusLabel = when (row.downloadStatus) {
                    RadioDownloadStatus.QUEUED -> if (isAr) "في الانتظار" else "Queued"
                    RadioDownloadStatus.DOWNLOADING -> {
                        val pct = if (row.totalBytes > 0L) " ${(row.progress * 100).toInt()}%" else ""
                        if (isAr) "جاري التنزيل$pct" else "Downloading$pct"
                    }
                    RadioDownloadStatus.PAUSED -> if (isAr) "متوقف مؤقتاً" else "Paused"
                    RadioDownloadStatus.FAILED -> if (isAr) "فشل التنزيل" else "Failed"
                    RadioDownloadStatus.COMPLETED -> if (isAr) "مكتمل" else "Completed"
                }
                val bytesSummary = if (row.totalBytes > 0L) {
                    "${AudioUrlResolver.formatBytes(row.downloadedBytes)} / ${AudioUrlResolver.formatBytes(row.totalBytes)}"
                } else {
                    AudioUrlResolver.formatBytes(row.downloadedBytes)
                }
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text(if (isAr) row.titleAr else row.titleEn, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(
                                    text = "$statusLabel • $bytesSummary",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (isFailed) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                if (isFailed && row.errorMessage.isNotBlank()) {
                                    Text(
                                        text = row.errorMessage,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.error,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                            if (isActiveOrQueued) {
                                IconButton(onClick = { onPauseOne(row.episodeId) }) {
                                    Icon(Icons.Filled.Pause, contentDescription = if (isAr) "إيقاف مؤقت" else "Pause")
                                }
                            } else if (isFailed) {
                                IconButton(onClick = { onResumeOne(row.episodeId) }) {
                                    Icon(Icons.Filled.Refresh, contentDescription = if (isAr) "إعادة المحاولة" else "Retry", tint = MaterialTheme.colorScheme.error)
                                }
                            } else {
                                IconButton(onClick = { onResumeOne(row.episodeId) }) {
                                    Icon(Icons.Filled.PlayArrow, contentDescription = if (isAr) "استكمال التنزيل" else "Resume", tint = MaterialTheme.colorScheme.primary)
                                }
                            }
                            IconButton(onClick = { onCancelOne(row.episodeId) }) {
                                Icon(Icons.Filled.Close, contentDescription = if (isAr) "إلغاء وحذف" else "Cancel", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                        if (row.downloadStatus == RadioDownloadStatus.DOWNLOADING && row.totalBytes <= 0L) {
                            LinearProgressIndicator(
                                modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(4.dp)),
                                color = MaterialTheme.colorScheme.primary,
                                trackColor = MaterialTheme.colorScheme.secondary.copy(alpha = 0.25f)
                            )
                        } else {
                            LinearProgressIndicator(
                                progress = { row.progress },
                                modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(4.dp)),
                                color = if (isFailed) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
                                trackColor = MaterialTheme.colorScheme.secondary.copy(alpha = 0.25f)
                            )
                        }
                    }
                }
            }
        }

        completedGrouped.forEach { (stationId, list) ->
            val st = stations.firstOrNull { it.id == stationId }
            item(key = "grp_$stationId") {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.OfflinePin, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Spacer(Modifier.width(8.dp))
                            Column(Modifier.weight(1f)) {
                                Text(if (isAr) (st?.nameAr ?: stationId) else (st?.nameEn ?: stationId), fontWeight = FontWeight.Bold)
                                Text(
                                    text = "${list.size} ${if (isAr) "ملفات" else "files"} • ${AudioUrlResolver.formatBytes(list.sumOf { it.totalBytes.coerceAtLeast(it.downloadedBytes) })}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            if (st != null) {
                                IconButton(onClick = { onConfirmDeleteStation(st) }) {
                                    Icon(Icons.Filled.Delete, contentDescription = if (isAr) "حذف ملفات المحطة" else "Delete station files", tint = MaterialTheme.colorScheme.error)
                                }
                            }
                        }
                        list.forEach { ep ->
                            Row(
                                Modifier.fillMaxWidth().clickable { onPlayCompleted(ep) },
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(Modifier.weight(1f)) {
                                    Text(if (isAr) ep.titleAr else ep.titleEn, style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text(
                                        text = "${AudioUrlResolver.formatBytes(ep.totalBytes.coerceAtLeast(ep.downloadedBytes))}" + if (ep.integrityVerified) (if (isAr) " • سليم ✓" else " • Verified ✓") else "",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (ep.integrityVerified) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                IconButton(onClick = { onPlayCompleted(ep) }) {
                                    Icon(Icons.Filled.PlayArrow, contentDescription = if (isAr) "تشغيل" else "Play", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                                }
                                IconButton(onClick = { onRedownloadEpisode(ep) }) {
                                    Icon(Icons.Filled.Refresh, contentDescription = if (isAr) "إعادة تنزيل" else "Re-download", tint = MaterialTheme.colorScheme.secondary, modifier = Modifier.size(18.dp))
                                }
                                IconButton(onClick = { onConfirmDeleteEpisode(ep) }) {
                                    Icon(Icons.Filled.Delete, contentDescription = if (isAr) "حذف" else "Delete", modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun RadioEpisodesBottomSheet(
    station: RadioStationDoc,
    stEpisodes: List<com.example.model.RadioEpisodeDoc>,
    downloads: List<RadioEpisodeDownloadEntity>,
    audioState: com.example.data.AudioPlayerState,
    isAr: Boolean,
    onDismiss: () -> Unit,
    onDownloadFull: () -> Unit,
    onDownloadSelected: (List<com.example.model.RadioEpisodeDoc>) -> Unit,
    onPlayEpisode: (com.example.model.RadioEpisodeDoc) -> Unit,
    onPauseDownload: (String) -> Unit,
    onResumeDownload: (String) -> Unit,
    onConfirmDeleteEpisode: (RadioEpisodeDownloadEntity) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val selectedIds = remember(station.id) { mutableStateListOf<String>() }
    val totalEstBytes = remember(stEpisodes) { stEpisodes.filter { it.isDownloadEligible }.sumOf { it.estimatedSizeBytes } }

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp).padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                RadioStationArtwork(station, sizeDp = 52)
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(if (isAr) station.nameAr else station.nameEn, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text(if (isAr) station.descriptionAr else station.descriptionEn, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2)
                }
            }

            if (stEpisodes.isNotEmpty()) {
                val estLabel = AudioUrlResolver.formatBytes(totalEstBytes)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    Button(
                        onClick = onDownloadFull,
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary, contentColor = com.example.ui.theme.LocalSeasonalThemeSpec.current.accentColor),
                        modifier = Modifier.weight(1f).testTag("radio_download_full_station_btn")
                    ) {
                        Icon(Icons.Filled.CloudDownload, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(if (isAr) "تنزيل الكل (~$estLabel)" else "Download All (~$estLabel)", maxLines = 1)
                    }
                    if (selectedIds.isNotEmpty()) {
                        OutlinedButton(onClick = {
                            onDownloadSelected(stEpisodes.filter { it.id in selectedIds })
                            selectedIds.clear()
                        }) { Text(if (isAr) "المحدد (${selectedIds.size})" else "Selected (${selectedIds.size})") }
                    }
                }
            }

            if (stEpisodes.isEmpty()) {
                Surface(shape = RoundedCornerShape(14.dp), color = MaterialTheme.colorScheme.surfaceContainerLow, modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            if (station.hasLiveStream) {
                                if (isAr) "محطة بث مباشر فقط — غير قابلة للتنزيل" else "Live Broadcast Only — Not Downloadable"
                            } else {
                                if (isAr) "لم تُضف حلقات مرخصة لهذه الإذاعة بعد" else "No licensed episodes published yet"
                            },
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = if (station.hasLiveStream) {
                                if (isAr) "البث المباشر المستمر لا يُحفظ كملف MP3. يمكنك الاستماع إليه مباشرة عبر الإنترنت أو تنزيل الحلقات الصوتية من المحطات التي توفر ملفات MP3."
                                else "Continuous live streams cannot be saved as MP3 files. Listen live online or download episodes from stations offering direct MP3 files."
                            } else {
                                if (isAr) "لا يضم التطبيق ملفات وهمية. يمكن للإدارة إضافة حلقات HTTPS موثقة من لوحة الإدارة أو مزامنة دليل MP3Quran للبث المباشر."
                                else "No placeholder audio is bundled. Admins can attach verified HTTPS episodes or sync MP3Quran live streams."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            } else {
                LazyColumn(modifier = Modifier.fillMaxWidth().height(340.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(stEpisodes, key = { it.id }) { ep ->
                        val dl = downloads.firstOrNull { it.episodeId == ep.id }
                        val isCompleted = dl?.downloadStatus == RadioDownloadStatus.COMPLETED
                        val isFailed = dl?.downloadStatus == RadioDownloadStatus.FAILED
                        val isSelected = ep.id in selectedIds
                        val isPlayingThis = audioState.isPlaying && audioState.radioEpisodeId == ep.id

                        Card(shape = RoundedCornerShape(14.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow), modifier = Modifier.fillMaxWidth()) {
                            Row(modifier = Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                                if (!isCompleted && ep.isDownloadEligible) {
                                    IconButton(
                                        onClick = { if (isSelected) selectedIds.remove(ep.id) else selectedIds.add(ep.id) }
                                    ) {
                                        Icon(
                                            if (isSelected) Icons.Filled.CheckBox else Icons.Filled.CheckBoxOutlineBlank,
                                            contentDescription = if (isAr) "تحديد الحلقة" else "Select episode",
                                            tint = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                }
                                Column(Modifier.weight(1f).clickable { onPlayEpisode(ep) }) {
                                    Text(if (isAr) ep.titleAr else ep.titleEn, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    val meta = buildString {
                                        append(if (isAr) ep.reciterNameAr.ifBlank { ep.reciterNameEn } else ep.reciterNameEn.ifBlank { ep.reciterNameAr })
                                        if (ep.ayahInfo.isNotBlank()) append(" • ${if (isAr) "آيات" else "Ayah"} ${ep.ayahInfo}")
                                        if (ep.durationSec > 0L) append(" • ${RadioCatalogValidator.formatDuration(ep.durationSec)}")
                                        if (ep.estimatedSizeBytes > 0L) append(" • ~${AudioUrlResolver.formatBytes(ep.estimatedSizeBytes)}")
                                    }
                                    Text(meta, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    if (dl != null && dl.downloadStatus != RadioDownloadStatus.COMPLETED) {
                                        val pct = if (dl.totalBytes > 0L) " ${(dl.progress * 100).toInt()}%" else ""
                                        val statusText = when (dl.downloadStatus) {
                                            RadioDownloadStatus.QUEUED -> if (isAr) "في الانتظار" else "Queued"
                                            RadioDownloadStatus.DOWNLOADING -> if (isAr) "جاري التنزيل$pct" else "Downloading$pct"
                                            RadioDownloadStatus.PAUSED -> if (isAr) "متوقف مؤقتاً$pct" else "Paused$pct"
                                            RadioDownloadStatus.FAILED -> if (isAr) "فشل التنزيل" else "Failed"
                                            RadioDownloadStatus.COMPLETED -> if (isAr) "مكتمل" else "Completed"
                                        }
                                        val bytesText = if (dl.totalBytes > 0L) {
                                            "${AudioUrlResolver.formatBytes(dl.downloadedBytes)} / ${AudioUrlResolver.formatBytes(dl.totalBytes)}"
                                        } else AudioUrlResolver.formatBytes(dl.downloadedBytes)
                                        Text(
                                            text = if (isFailed && dl.errorMessage.isNotBlank()) "$statusText: ${dl.errorMessage}" else "$statusText • $bytesText",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (isFailed) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        if (dl.downloadStatus == RadioDownloadStatus.DOWNLOADING && dl.totalBytes <= 0L) {
                                            LinearProgressIndicator(modifier = Modifier.fillMaxWidth().padding(top = 4.dp).height(4.dp), color = MaterialTheme.colorScheme.primary)
                                        } else {
                                            LinearProgressIndicator(
                                                progress = { dl.progress },
                                                modifier = Modifier.fillMaxWidth().padding(top = 4.dp).height(4.dp),
                                                color = if (isFailed) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
                                            )
                                        }
                                    } else if (isCompleted) {
                                        Text(
                                            text = if (isAr) "محفوظة بدون إنترنت • ${AudioUrlResolver.formatBytes(dl.totalBytes.coerceAtLeast(dl.downloadedBytes))}" else "Offline ready • ${AudioUrlResolver.formatBytes(dl.totalBytes.coerceAtLeast(dl.downloadedBytes))}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                }
                                IconButton(onClick = { onPlayEpisode(ep) }) {
                                    Icon(
                                        if (isPlayingThis) Icons.Filled.GraphicEq else Icons.Filled.PlayArrow,
                                        contentDescription = if (isAr) "تشغيل" else "Play",
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                }
                                when {
                                    isCompleted -> IconButton(onClick = { onConfirmDeleteEpisode(dl) }) {
                                        Icon(Icons.Filled.OfflinePin, contentDescription = if (isAr) "حذف النسخة المحفوظة" else "Delete offline copy", tint = MaterialTheme.colorScheme.primary)
                                    }
                                    dl?.downloadStatus == RadioDownloadStatus.DOWNLOADING || dl?.downloadStatus == RadioDownloadStatus.QUEUED -> IconButton(onClick = { onPauseDownload(ep.id) }) {
                                        Icon(Icons.Filled.Pause, contentDescription = if (isAr) "إيقاف مؤقت" else "Pause")
                                    }
                                    dl?.downloadStatus == RadioDownloadStatus.PAUSED -> IconButton(onClick = { onResumeDownload(ep.id) }) {
                                        Icon(Icons.Filled.PlayArrow, contentDescription = if (isAr) "استكمال" else "Resume", tint = MaterialTheme.colorScheme.primary)
                                    }
                                    dl?.downloadStatus == RadioDownloadStatus.FAILED -> IconButton(onClick = { onResumeDownload(ep.id) }) {
                                        Icon(Icons.Filled.Refresh, contentDescription = if (isAr) "إعادة المحاولة" else "Retry", tint = MaterialTheme.colorScheme.error)
                                    }
                                    ep.isDownloadEligible -> IconButton(onClick = { onDownloadSelected(listOf(ep)) }) {
                                        Icon(Icons.Filled.Download, contentDescription = if (isAr) "تنزيل" else "Download", tint = MaterialTheme.colorScheme.secondary)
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
private fun RadioStatPill(label: String, value: String, modifier: Modifier = Modifier) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = Color.White.copy(alpha = 0.12f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.35f)),
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(vertical = 7.dp, horizontal = 6.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(value, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = com.example.ui.theme.LocalSeasonalThemeSpec.current.accentColor, maxLines = 1)
            Text(label, style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.84f), maxLines = 1)
        }
    }
}

@Composable
private fun RadioStationCard(
    station: RadioStationDoc,
    isArabic: Boolean,
    isOnline: Boolean,
    isFavorite: Boolean,
    isPlaying: Boolean,
    episodeCount: Int,
    downloadedCount: Int,
    downloadedBytes: Long,
    isDownloading: Boolean,
    hasResume: Boolean,
    onToggleFavorite: () -> Unit,
    onPlayOffline: () -> Unit,
    onPlayLive: () -> Unit,
    onOpenEpisodes: () -> Unit
) {
    val health = station.effectiveHealthStatus
    val healthColor = when (health) {
        RadioHealthStatus.WORKING -> Color(0xFF15803D)
        RadioHealthStatus.PAUSED -> Color(0xFFD97706)
        RadioHealthStatus.UNAVAILABLE -> Color(0xFFB91C1C)
    }

    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
        border = BorderStroke(width = if (isPlaying || station.featured) 1.4.dp else 1.dp, color = if (isPlaying) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.primary.copy(alpha = 0.18f)),
        modifier = Modifier.fillMaxWidth().testTag("radio_station_card_${station.id}")
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(9.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                RadioStationArtwork(station, sizeDp = 56)
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        if (station.featured) {
                            Icon(Icons.Filled.Star, contentDescription = null, tint = MaterialTheme.colorScheme.secondary, modifier = Modifier.size(15.dp))
                        }
                        Text(
                            text = if (isArabic) station.nameAr else station.nameEn,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                    }
                    Text(
                        text = if (isArabic) station.descriptionAr else station.descriptionEn,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically, modifier = Modifier.horizontalScroll(rememberScrollState())) {
                        // Country pill
                        Surface(shape = RoundedCornerShape(6.dp), color = MaterialTheme.colorScheme.surfaceContainerHigh) {
                            Text(
                                text = if (isArabic) station.countryAr else station.countryEn,
                                style = MaterialTheme.typography.labelSmall,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                        // Stream Health status badge
                        if (station.hasLiveStream) {
                            Surface(shape = RoundedCornerShape(6.dp), color = healthColor.copy(alpha = 0.14f)) {
                                Text(
                                    text = "${if (isArabic) health.labelAr else health.labelEn} • ${station.effectiveFormat.label}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = healthColor,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        } else {
                            Surface(shape = RoundedCornerShape(6.dp), color = MaterialTheme.colorScheme.surfaceContainerHigh) {
                                Text(
                                    text = if (isArabic) "دون رابط مباشر" else "No live URL",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }
                        if (downloadedCount > 0) {
                            Surface(shape = RoundedCornerShape(6.dp), color = MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)) {
                                Text(
                                    text = if (isArabic) "✓ $downloadedCount محمّل (${AudioUrlResolver.formatBytes(downloadedBytes)})" else "✓ $downloadedCount offline",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        } else if (episodeCount > 0) {
                            Text(if (isArabic) "$episodeCount ملفات" else "$episodeCount tracks", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        if (isDownloading) {
                            Text(if (isArabic) "• جاري التنزيل" else "• Downloading", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.secondary)
                        }
                    }
                }
                IconButton(onClick = onToggleFavorite, modifier = Modifier.size(48.dp).testTag("radio_fav_${station.id}")) {
                    Icon(
                        imageVector = if (isFavorite) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                        contentDescription = if (isArabic) "مفضلة" else "Favorite",
                        tint = if (isFavorite) Color(0xFFD97706) else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                if (downloadedCount > 0) {
                    Button(
                        onClick = onPlayOffline,
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary, contentColor = com.example.ui.theme.LocalSeasonalThemeSpec.current.accentColor),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                        modifier = Modifier.weight(1f).height(44.dp).testTag("radio_play_offline_${station.id}")
                    ) {
                        Icon(Icons.Filled.OfflinePin, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(if (hasResume) (if (isArabic) "استكمال محلي" else "Resume") else (if (isArabic) "تشغيل محلي" else "Play Offline"), style = MaterialTheme.typography.labelMedium, maxLines = 1)
                    }
                }
                if (station.hasLiveStream) {
                    OutlinedButton(
                        onClick = onPlayLive,
                        enabled = isOnline || downloadedCount > 0,
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                        modifier = Modifier.weight(1f).height(44.dp).testTag("radio_play_live_${station.id}")
                    ) {
                        Icon(Icons.Filled.Radio, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(if (isOnline) (if (isArabic) "بث مباشر" else "Live") else (if (isArabic) "غير متصل" else "Offline"), style = MaterialTheme.typography.labelMedium, maxLines = 1)
                    }
                }
                OutlinedButton(
                    onClick = onOpenEpisodes,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                    modifier = Modifier.height(44.dp).testTag("radio_open_eps_${station.id}")
                ) {
                    Icon(Icons.Filled.LibraryMusic, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(if (isArabic) "الحلقات" else "Tracks", style = MaterialTheme.typography.labelMedium, maxLines = 1)
                }
            }
        }
    }
}

@Composable
private fun RadioStationArtwork(station: RadioStationDoc, sizeDp: Int) {
    val icon: ImageVector = when (RadioCategory.fromKey(station.category)) {
        RadioCategory.QURAN -> Icons.Filled.MenuBook
        RadioCategory.MURATTAL -> Icons.Filled.Book
        RadioCategory.MUJAWWAD -> Icons.Filled.GraphicEq
        RadioCategory.HARAM -> Icons.Filled.Mosque
        RadioCategory.RECITERS -> Icons.Filled.RecordVoiceOver
        RadioCategory.TAFSIR -> Icons.Filled.MenuBook
        RadioCategory.HADITH -> Icons.Filled.HistoryEdu
        RadioCategory.AZKAR -> Icons.Filled.SelfImprovement
        RadioCategory.SEERAH -> Icons.Filled.HistoryEdu
        RadioCategory.RUQYAH -> Icons.Filled.SelfImprovement
        RadioCategory.TAJWEED -> Icons.Filled.RecordVoiceOver
        RadioCategory.LECTURES -> Icons.Filled.Radio
    }
    val visualUrl = station.logoUrl.ifBlank { station.imageUrl }
    Box(
        modifier = Modifier
            .size(sizeDp.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(Brush.linearGradient(listOf(com.example.ui.theme.LocalSeasonalThemeSpec.current.heroStartColor, MaterialTheme.colorScheme.primary))),
        contentAlignment = Alignment.Center
    ) {
        if (visualUrl.startsWith("https://")) {
            AsyncImage(
                model = visualUrl,
                contentDescription = station.nameAr,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Icon(icon, contentDescription = null, tint = com.example.ui.theme.LocalSeasonalThemeSpec.current.accentColor, modifier = Modifier.size((sizeDp * 0.48f).dp))
        }
    }
}
