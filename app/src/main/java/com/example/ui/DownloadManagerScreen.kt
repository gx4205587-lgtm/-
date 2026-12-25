package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.material.icons.filled.BugReport
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.OfflinePin
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Podcasts
import androidx.compose.material.icons.filled.Radio
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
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
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.DownloadCategory
import com.example.data.DownloadErrorLogEntry
import com.example.data.DownloadErrorLogStore
import com.example.data.DownloadManagerRegistry
import com.example.data.ReciterDownloadSummary
import com.example.data.TimeDateFormatter
import com.example.data.UnifiedDownloadItem
import com.example.data.UnifiedDownloadStatus
import com.example.model.AudioUrlResolver
import com.example.model.RadioStationDoc
import com.example.ui.theme.Emerald900
import com.example.ui.theme.Emerald950
import com.example.ui.theme.Gold300
import com.example.ui.theme.Gold400

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DownloadManagerScreen(
    viewModel: MainViewModel,
    radioController: OfflineRadioController,
    onBack: () -> Unit,
    onOpenAudioLibrary: () -> Unit = {},
    onOpenOfflineRadio: () -> Unit = {},
    snackbarHostState: SnackbarHostState = remember { SnackbarHostState() }
) {
    val strings = appStrings()
    val isAr = strings.isArabic
    val use24Hour by viewModel.use24HourFlow.collectAsStateWithLifecycle()

    val quranState by viewModel.downloadState.collectAsStateWithLifecycle()
    val radioDownloads by radioController.downloads.collectAsStateWithLifecycle()
    val stations by radioController.stations.collectAsStateWithLifecycle()
    val episodes by radioController.episodes.collectAsStateWithLifecycle()
    val surahsUi by viewModel.surahsState.collectAsStateWithLifecycle()
    val remoteRecitersUi by viewModel.remoteRecitersState.collectAsStateWithLifecycle()
    val isOnline by radioController.isOnline.collectAsStateWithLifecycle()
    val radioDlState by radioController.downloadManager.state.collectAsStateWithLifecycle()
    val downloadSettings by viewModel.downloadSettingsFlow.collectAsStateWithLifecycle()
    val qualityPolicy by viewModel.audioQualityPolicyFlow.collectAsStateWithLifecycle()
    val errorLogs by DownloadErrorLogStore.entries.collectAsStateWithLifecycle()

    val surahs = (surahsUi as? UiState.Success)?.data.orEmpty()
    val reciters = remember(remoteRecitersUi) { viewModel.allReciters() }

    val unifiedItems = remember(quranState, radioDownloads, radioDlState.speedByEpisodeId, stations, episodes, reciters, surahs) {
        DownloadManagerRegistry.buildUnifiedItems(
            quranState = quranState,
            radioDownloads = radioDownloads,
            stations = stations,
            episodes = episodes,
            reciters = reciters,
            surahs = surahs,
            quranFilePathProvider = { edition, surah ->
                viewModel.audioController.downloadManager.getLocalFile(edition, surah).absolutePath
            },
            radioSpeedsByEpisodeId = radioDlState.speedByEpisodeId
        )
    }

    val reciterSummaries = remember(unifiedItems) {
        DownloadManagerRegistry.buildReciterSummaries(unifiedItems)
    }

    val liveSplit = remember(stations, episodes) {
        DownloadManagerRegistry.splitLiveVsDownloadable(stations, episodes)
    }

    val totalCompletedBytes = remember(unifiedItems) {
        unifiedItems.filter { it.status == UnifiedDownloadStatus.COMPLETED }
            .sumOf { it.totalBytes.coerceAtLeast(it.downloadedBytes) }
    }
    val deviceFreeBytes = remember(totalCompletedBytes, downloadSettings.storageLocation) {
        viewModel.audioController.downloadManager.getDeviceFreeBytes()
    }
    val completedCount = unifiedItems.count { it.status == UnifiedDownloadStatus.COMPLETED }
    val activeCount = unifiedItems.count { it.status == UnifiedDownloadStatus.DOWNLOADING || it.status == UnifiedDownloadStatus.QUEUED }
    val pausedCount = unifiedItems.count { it.status == UnifiedDownloadStatus.PAUSED }
    val failedCount = unifiedItems.count { it.status == UnifiedDownloadStatus.FAILED }

    var searchQuery by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf(DownloadCategory.ALL) }
    var selectedStatus by remember { mutableStateOf<UnifiedDownloadStatus?>(null) }
    var selectedReciterKey by remember { mutableStateOf<String?>(null) }
    var showErrorLogSheet by remember { mutableStateOf(false) }
    var showSettingsSheet by remember { mutableStateOf(false) }
    var itemToChangeQuality by remember { mutableStateOf<UnifiedDownloadItem?>(null) }
    var showLiveStreamsSection by remember { mutableStateOf(false) }
    var itemToDelete by remember { mutableStateOf<UnifiedDownloadItem?>(null) }
    var reciterToDelete by remember { mutableStateOf<ReciterDownloadSummary?>(null) }

    val filteredItems = remember(unifiedItems, searchQuery, selectedCategory, selectedReciterKey, selectedStatus) {
        DownloadManagerRegistry.filterItems(
            items = unifiedItems,
            query = searchQuery,
            category = selectedCategory,
            reciterKey = selectedReciterKey,
            status = selectedStatus
        )
    }

    val reciterFilterOptions = remember(unifiedItems) {
        unifiedItems.map { it.reciterKey to (if (isAr) it.reciterNameAr else it.reciterNameEn) }
            .distinctBy { it.first }
            .sortedBy { it.second }
    }

    BackHandler { onBack() }

    val seasonSpec = com.example.ui.theme.LocalSeasonalThemeSpec.current
    val heroStart = seasonSpec.heroStartColor
    val heroEnd = seasonSpec.heroEndColor
    val accent = seasonSpec.accentColor

    Scaffold(
        modifier = Modifier.safeDrawingPadding(),
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = heroStart,
                    titleContentColor = accent,
                    navigationIconContentColor = accent,
                    actionIconContentColor = accent
                ),
                title = {
                    Column {
                        Text(
                            text = if (isAr) "مدير التنزيلات المركزي" else "Download Manager",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1
                        )
                        Text(
                            text = if (isAr) "القراء • السور • الإذاعات المسجلة • المحاضرات" else "Reciters • Surahs • Radio • Lectures",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White.copy(alpha = 0.82f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("dm_back_btn")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = if (isAr) "رجوع" else "Back")
                    }
                },
                actions = {
                    IconButton(
                        onClick = { showSettingsSheet = true },
                        modifier = Modifier.testTag("dm_settings_btn")
                    ) {
                        Icon(Icons.Filled.Settings, contentDescription = if (isAr) "إعدادات التنزيل" else "Download Settings")
                    }
                    IconButton(
                        onClick = { showErrorLogSheet = true },
                        modifier = Modifier.testTag("dm_error_log_btn")
                    ) {
                        BadgedBox(
                            badge = {
                                if (errorLogs.isNotEmpty()) {
                                    Badge { Text("${errorLogs.size.coerceAtMost(99)}") }
                                }
                            }
                        ) {
                            Icon(Icons.Filled.BugReport, contentDescription = if (isAr) "سجل الأخطاء" else "Error Log")
                        }
                    }
                    IconButton(
                        onClick = { viewModel.audioController.downloadManager.refreshFromDisk() },
                        modifier = Modifier.testTag("dm_refresh_btn")
                    ) {
                        Icon(Icons.Filled.Refresh, contentDescription = if (isAr) "تحديث" else "Refresh")
                    }
                }
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(18.dp, 14.dp, 18.dp, 128.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Luxury Summary Card
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(22.dp))
                        .background(Brush.horizontalGradient(listOf(heroStart, heroEnd)))
                        .border(1.dp, accent.copy(alpha = 0.45f), RoundedCornerShape(22.dp))
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.img_hero_emerald),
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        alpha = 0.18f,
                        modifier = Modifier.matchParentSize()
                    )
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Filled.Storage, contentDescription = null, tint = accent, modifier = Modifier.size(22.dp))
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = if (isAr) "ملخص جميع التنزيلات" else "Unified Downloads Summary",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = accent
                                )
                            }
                            Text(
                                text = AudioUrlResolver.formatBytes(totalCompletedBytes),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            DmStatPill(if (isAr) "مكتمل" else "Done", "$completedCount", Modifier.weight(1f))
                            DmStatPill(if (isAr) "نشط" else "Active", "$activeCount", Modifier.weight(1f))
                            DmStatPill(if (isAr) "متوقف" else "Paused", "$pausedCount", Modifier.weight(1f))
                            DmStatPill(if (isAr) "فاشل" else "Failed", "$failedCount", Modifier.weight(1f), highlightError = failedCount > 0)
                        }
                        val totalSpaceRef = (totalCompletedBytes + deviceFreeBytes).coerceAtLeast(1L)
                        val usageFraction = (totalCompletedBytes.toFloat() / totalSpaceRef.toFloat()).coerceIn(0f, 1f)
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            LinearProgressIndicator(
                                progress = { usageFraction.coerceAtLeast(if (totalCompletedBytes > 0L) 0.02f else 0f) },
                                color = accent,
                                trackColor = Color.White.copy(alpha = 0.18f),
                                modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(4.dp))
                            )
                            Text(
                                text = if (isAr) {
                                    "متاح على الجهاز: ${AudioUrlResolver.formatBytes(deviceFreeBytes)} • ملفات قابلة للتنزيل: ${liveSplit.downloadableEpisodes.size} حلقة • بث مباشر (استماع فقط): ${liveSplit.liveStreamUrlsCount} محطة"
                                } else {
                                    "Free: ${AudioUrlResolver.formatBytes(deviceFreeBytes)} • Downloadable: ${liveSplit.downloadableEpisodes.size} • Live only: ${liveSplit.liveStreamUrlsCount}"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White.copy(alpha = 0.85f)
                            )
                        }
                        // Batch controls
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            if (activeCount > 0) {
                                OutlinedButton(
                                    onClick = {
                                        viewModel.audioController.downloadManager.pauseAll()
                                        radioController.downloadManager.pauseAll()
                                    },
                                    border = BorderStroke(1.dp, accent.copy(alpha = 0.7f)),
                                    modifier = Modifier.weight(1f).testTag("dm_pause_all_btn")
                                ) {
                                    Icon(Icons.Filled.Pause, contentDescription = null, tint = accent, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text(if (isAr) "إيقاف الكل" else "Pause All", color = accent, style = MaterialTheme.typography.labelSmall, maxLines = 1)
                                }
                            }
                            if (pausedCount > 0 || failedCount > 0) {
                                Button(
                                    onClick = {
                                        if (!isOnline) {
                                            viewModel.showToast(if (isAr) "اتصل بالإنترنت لإعادة المحاولة والاستكمال" else "Connect to resume/retry")
                                        } else {
                                            viewModel.audioController.downloadManager.resumeAllPaused()
                                            radioController.downloadManager.resumeAllPaused()
                                        }
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = heroStart),
                                    modifier = Modifier.weight(1f).testTag("dm_retry_resume_all_btn")
                                ) {
                                    Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text(
                                        if (failedCount > 0) {
                                            if (isAr) "إعادة الفاشل / استكمال" else "Retry / Resume All"
                                        } else {
                                            if (isAr) "استكمال الكل" else "Resume All"
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Search Bar
            item {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                    trailingIcon = {
                        if (searchQuery.isNotBlank()) {
                            IconButton(onClick = { searchQuery = "" }) {
                                Icon(Icons.Filled.Close, contentDescription = if (isAr) "مسح البحث" else "Clear search")
                            }
                        }
                    },
                    placeholder = {
                        Text(
                            if (isAr) "ابحث بالسورة أو القارئ أو الإذاعة أو سبب الخطأ..." else "Search surah, reciter, radio, or error..."
                        )
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth().testTag("dm_search_input")
                )
            }

            // Category Filter Chips
            item {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        DownloadCategory.entries.forEach { cat ->
                            FilterChip(
                                selected = selectedCategory == cat,
                                onClick = {
                                    selectedCategory = cat
                                    if (cat == DownloadCategory.RECITERS) selectedReciterKey = null
                                },
                                label = { Text(if (isAr) cat.labelAr else cat.labelEn, maxLines = 1) },
                                modifier = Modifier.testTag("dm_cat_${cat.key}")
                            )
                        }
                    }
                    // Status Filter Chips
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilterChip(
                            selected = selectedStatus == null,
                            onClick = { selectedStatus = null },
                            label = { Text(if (isAr) "كل الحالات" else "All Statuses", maxLines = 1) }
                        )
                        UnifiedDownloadStatus.entries.forEach { st ->
                            FilterChip(
                                selected = selectedStatus == st,
                                onClick = { selectedStatus = if (selectedStatus == st) null else st },
                                label = { Text(if (isAr) st.labelAr else st.labelEn, maxLines = 1) },
                                modifier = Modifier.testTag("dm_status_${st.name.lowercase()}")
                            )
                        }
                    }
                    // Reciter Filter Chips (when available)
                    if (reciterFilterOptions.size > 1 && selectedCategory != DownloadCategory.RECITERS) {
                        Row(
                            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            FilterChip(
                                selected = selectedReciterKey == null,
                                onClick = { selectedReciterKey = null },
                                label = { Text(if (isAr) "كل القراء والمصادر" else "All Reciters", maxLines = 1) }
                            )
                            reciterFilterOptions.forEach { (key, label) ->
                                FilterChip(
                                    selected = selectedReciterKey == key,
                                    onClick = { selectedReciterKey = if (selectedReciterKey == key) null else key },
                                    label = { Text(label, maxLines = 1) }
                                )
                            }
                        }
                    }
                }
            }

            // Explicit Live Streams vs Downloadable Separation Banner
            item {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f)),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.4f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth().clickable { showLiveStreamsSection = !showLiveStreamsSection },
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                Icon(Icons.Filled.Radio, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                                Spacer(Modifier.width(8.dp))
                                Column {
                                    Text(
                                        text = if (isAr) "روابط البث المباشر (${liveSplit.liveStreamUrlsCount}) — غير قابلة للتنزيل" else "Live Streams (${liveSplit.liveStreamUrlsCount}) — Listen Only",
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = if (isAr) "مفصولة عن الملفات القابلة للتنزيل لمنع أخطاء التحميل" else "Separated from downloadable MP3/M4A files",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            Icon(
                                if (showLiveStreamsSection) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                                contentDescription = if (isAr) "توسيع" else "Toggle"
                            )
                        }
                        if (showLiveStreamsSection) {
                            liveSplit.liveOnlyStations.take(8).forEach { st ->
                                LiveOnlyStationRow(
                                    station = st,
                                    isAr = isAr,
                                    onListenLive = { radioController.playStationLiveOrFallback(st, isAr) }
                                )
                            }
                            TextButton(onClick = onOpenOfflineRadio) {
                                Icon(Icons.Filled.Podcasts, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(if (isAr) "عرض جميع محطات البث المباشر" else "Browse all live stations")
                            }
                        }
                    }
                }
            }

            // Content: Reciters Grouped View vs Unified Item List
            if (selectedCategory == DownloadCategory.RECITERS) {
                val filteredReciters = reciterSummaries.filter { r ->
                    val q = searchQuery.trim().lowercase()
                    q.isBlank() || r.nameAr.lowercase().contains(q) || r.nameEn.lowercase().contains(q) || r.reciterKey.lowercase().contains(q)
                }
                if (filteredReciters.isEmpty()) {
                    item { EmptyDownloadsCard(isAr = isAr, onOpenAudioLibrary = onOpenAudioLibrary, onOpenOfflineRadio = onOpenOfflineRadio) }
                } else {
                    items(filteredReciters, key = { "rec_${it.reciterKey}" }) { rec ->
                        ReciterSummaryCard(
                            summary = rec,
                            isAr = isAr,
                            onFilterItems = {
                                selectedReciterKey = rec.reciterKey
                                selectedCategory = DownloadCategory.ALL
                            },
                            onPlayAll = {
                                if (!rec.reciterKey.startsWith("station:")) {
                                    viewModel.playAllDownloadedOffline(rec.reciterKey)
                                } else {
                                    val sid = rec.reciterKey.removePrefix("station:")
                                    stations.firstOrNull { it.id == sid }?.let { radioController.playStationOffline(it, isAr) }
                                }
                            },
                            onDeleteAll = { reciterToDelete = rec }
                        )
                    }
                }
            } else {
                if (filteredItems.isEmpty()) {
                    item { EmptyDownloadsCard(isAr = isAr, onOpenAudioLibrary = onOpenAudioLibrary, onOpenOfflineRadio = onOpenOfflineRadio) }
                } else {
                    val ongoingItems = filteredItems.filter { it.status != UnifiedDownloadStatus.COMPLETED }
                    val completedItems = filteredItems.filter { it.status == UnifiedDownloadStatus.COMPLETED }

                    if (ongoingItems.isNotEmpty()) {
                        item(key = "dm_section_ongoing_header") {
                            com.example.ui.components.NoorSectionHeader(
                                title = if (isAr) "التنزيلات الجارية والمنتظرة" else "Ongoing & Pending Downloads",
                                subtitle = if (isAr) "ملفات نشطة أو متوقفة أو تحتاج إعادة محاولة" else "Active, queued, paused or failed items",
                                icon = Icons.Filled.Download,
                                badgeText = "${ongoingItems.size}",
                                modifier = Modifier.padding(top = 4.dp).testTag("dm_section_ongoing")
                            )
                        }
                        items(ongoingItems, key = { "act_${it.uniqueId}" }) { item ->
                            UnifiedDownloadCard(
                                item = item,
                                isAr = isAr,
                                onPlay = {
                                    if (item.isQuranSource && item.surahNumber != null) {
                                        val rOpt = reciters.firstOrNull { it.id == item.reciterKey }
                                        viewModel.audioController.playSurah(
                                            surahNumber = item.surahNumber,
                                            surahTitle = if (isAr) item.titleAr else item.titleEn,
                                            reciterEdition = item.reciterKey,
                                            reciterName = if (isAr) item.reciterNameAr else item.reciterNameEn,
                                            riwayah = rOpt?.riwayah ?: "حفص عن عاصم",
                                            customSourceUrl = rOpt?.sourceUrl.orEmpty()
                                        )
                                    } else if (!item.isQuranSource && item.stationId != null) {
                                        val st = stations.firstOrNull { it.id == item.stationId }
                                        if (st != null) radioController.playStationOffline(st, isAr, startEpisodeId = item.rawKey)
                                    }
                                },
                                onPause = {
                                    if (item.isQuranSource) viewModel.audioController.downloadManager.pauseDownload(item.rawKey)
                                    else radioController.downloadManager.pauseDownload(item.rawKey)
                                },
                                onResumeOrRetry = {
                                    if (!isOnline) {
                                        viewModel.showToast(if (isAr) "اتصل بالإنترنت لإعادة المحاولة" else "Connect to retry")
                                    } else if (item.isQuranSource) {
                                        viewModel.audioController.downloadManager.resumeDownload(item.rawKey)
                                    } else {
                                        radioController.downloadManager.resumeDownload(item.rawKey)
                                    }
                                },
                                onRedownload = {
                                    if (!isOnline) {
                                        viewModel.showToast(if (isAr) "اتصل بالإنترنت لإعادة التنزيل" else "Connect to re-download")
                                    } else {
                                        itemToChangeQuality = item
                                    }
                                },
                                onCancelOrDelete = {
                                    if (item.isQuranSource) viewModel.audioController.downloadManager.cancelDownload(item.rawKey)
                                    else radioController.downloadManager.cancelDownload(item.rawKey)
                                }
                            )
                        }
                    }

                    if (completedItems.isNotEmpty()) {
                        item(key = "dm_section_completed_header") {
                            val completedBytes = completedItems.sumOf { it.totalBytes.coerceAtLeast(it.downloadedBytes) }
                            com.example.ui.components.NoorSectionHeader(
                                title = if (isAr) "التنزيلات المكتملة" else "Completed Downloads",
                                subtitle = if (isAr) "جاهزة للاستماع دون إنترنت • ${AudioUrlResolver.formatBytes(completedBytes)}" else "Ready for offline listening • ${AudioUrlResolver.formatBytes(completedBytes)}",
                                icon = Icons.Filled.OfflinePin,
                                badgeText = "${completedItems.size}",
                                modifier = Modifier.padding(top = 6.dp).testTag("dm_section_completed")
                            )
                        }
                        items(completedItems, key = { "done_${it.uniqueId}" }) { item ->
                            UnifiedDownloadCard(
                                item = item,
                                isAr = isAr,
                                onPlay = {
                                    if (item.isQuranSource && item.surahNumber != null) {
                                        val rOpt = reciters.firstOrNull { it.id == item.reciterKey }
                                        viewModel.audioController.playSurah(
                                            surahNumber = item.surahNumber,
                                            surahTitle = if (isAr) item.titleAr else item.titleEn,
                                            reciterEdition = item.reciterKey,
                                            reciterName = if (isAr) item.reciterNameAr else item.reciterNameEn,
                                            riwayah = rOpt?.riwayah ?: "حفص عن عاصم",
                                            customSourceUrl = rOpt?.sourceUrl.orEmpty()
                                        )
                                    } else if (!item.isQuranSource && item.stationId != null) {
                                        val st = stations.firstOrNull { it.id == item.stationId }
                                        if (st != null) radioController.playStationOffline(st, isAr, startEpisodeId = item.rawKey)
                                    }
                                },
                                onPause = {},
                                onResumeOrRetry = {},
                                onRedownload = {
                                    if (!isOnline) {
                                        viewModel.showToast(if (isAr) "اتصل بالإنترنت لإعادة التنزيل" else "Connect to re-download")
                                    } else {
                                        itemToChangeQuality = item
                                    }
                                },
                                onCancelOrDelete = { itemToDelete = item }
                            )
                        }
                    }
                }
            }
        }
    }

    if (showSettingsSheet) {
        val dm = viewModel.audioController.downloadManager
        DownloadSettingsSheet(
            settings = downloadSettings,
            internalFreeBytes = dm.getFreeBytesForLocation("internal"),
            externalFreeBytes = dm.getFreeBytesForLocation("external"),
            externalAvailable = dm.isExternalAppStorageAvailable(),
            isArabic = isAr,
            policy = qualityPolicy,
            onDismiss = { showSettingsSheet = false },
            onSave = { updated ->
                viewModel.saveDownloadSettings(updated)
                radioController.downloadManager.updateDownloadSettings(updated)
                viewModel.showToast(if (isAr) "تم حفظ إعدادات التنزيل" else "Download settings saved")
            },
            onClearTempFiles = {
                dm.clearTempFiles() + radioController.downloadManager.clearTempFiles()
            }
        )
    }

    itemToChangeQuality?.let { item ->
        val variants = remember(item, reciters, surahs, episodes) {
            if (item.isQuranSource && item.surahNumber != null) {
                val r = reciters.firstOrNull { it.id == item.reciterKey }
                val s = surahs.firstOrNull { it.number == item.surahNumber }
                if (r != null) {
                    val dur = com.example.model.AudioQualityResolver.estimateSurahDurationSec(s?.numberOfAyahs ?: 20)
                    com.example.model.AudioQualityResolver.getAvailableVariantsForReciter(r, item.surahNumber, dur)
                } else emptyList()
            } else {
                val ep = episodes.firstOrNull { it.id == item.rawKey }
                if (ep != null) com.example.model.AudioQualityResolver.getAvailableVariantsForEpisode(ep)
                else emptyList()
            }
        }
        AudioQualityPickerSheet(
            titleAr = item.titleAr,
            titleEn = item.titleEn,
            subtitleAr = if (isAr) "إعادة التنزيل بجودة أخرى" else "Re-download at another quality",
            subtitleEn = "Re-download at another quality",
            availableVariants = variants,
            settings = downloadSettings,
            policy = qualityPolicy,
            isOnline = isOnline,
            isWifi = viewModel.audioController.downloadManager.isWifiConnected(),
            isArabic = isAr,
            onSaveDefaultQuality = { q ->
                val updated = downloadSettings.copy(defaultQualityKey = q.key).normalized()
                viewModel.saveDownloadSettings(updated)
                radioController.downloadManager.updateDownloadSettings(updated)
            },
            onDismiss = { itemToChangeQuality = null },
            onConfirm = { chosen ->
                if (item.isQuranSource && item.surahNumber != null) {
                    viewModel.audioController.redownloadSurahOffline(
                        reciterEdition = item.reciterKey,
                        surahNumber = item.surahNumber,
                        customSourceUrl = chosen.url,
                        qualityKey = chosen.quality.key,
                        audioFormat = chosen.format.ext,
                        bitrateKbps = chosen.bitrateKbps
                    )
                } else {
                    val ep = episodes.firstOrNull { it.id == item.rawKey }
                    if (ep != null) {
                        radioController.downloadManager.enqueueEpisodes(
                            episodes = listOf(ep),
                            preferredQuality = chosen.quality,
                            forceRedownload = true
                        )
                    } else {
                        radioController.downloadManager.redownloadEpisode(item.rawKey)
                    }
                }
                itemToChangeQuality = null
            }
        )
    }

    if (showErrorLogSheet) {
        DownloadErrorLogSheet(
            entries = errorLogs,
            isAr = isAr,
            use24Hour = use24Hour,
            onDismiss = { showErrorLogSheet = false },
            onClear = { DownloadErrorLogStore.clear() }
        )
    }

    itemToDelete?.let { item ->
        AlertDialog(
            onDismissRequest = { itemToDelete = null },
            title = { Text(if (isAr) "حذف الملف المحمّل؟" else "Delete Downloaded File?") },
            text = {
                Text(
                    if (isAr) "هل تريد حذف «${item.titleAr}» (${AudioUrlResolver.formatBytes(item.totalBytes.coerceAtLeast(item.downloadedBytes))}) من تخزين الجهاز؟"
                    else "Remove \"${item.titleEn}\" from device storage?"
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (item.isQuranSource) viewModel.audioController.deleteDownloadedFile(item.rawKey)
                        else radioController.downloadManager.deleteEpisode(item.rawKey)
                        itemToDelete = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) { Text(if (isAr) "حذف" else "Delete") }
            },
            dismissButton = { TextButton(onClick = { itemToDelete = null }) { Text(if (isAr) "إلغاء" else "Cancel") } }
        )
    }

    reciterToDelete?.let { rec ->
        AlertDialog(
            onDismissRequest = { reciterToDelete = null },
            title = { Text(if (isAr) "حذف جميع تنزيلات المصدر؟" else "Delete All Downloads?") },
            text = {
                Text(
                    if (isAr) "سيتم حذف ${rec.totalCount} ملفات تابعة لـ «${rec.nameAr}» من الجهاز. هل تريد المتابعة؟"
                    else "Remove all files for \"${rec.nameEn}\"?"
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (!rec.reciterKey.startsWith("station:")) {
                            viewModel.audioController.downloadManager.deleteAllForReciter(rec.reciterKey)
                        } else {
                            radioController.downloadManager.deleteStationDownloads(rec.reciterKey.removePrefix("station:"))
                        }
                        reciterToDelete = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) { Text(if (isAr) "حذف الكل" else "Delete All") }
            },
            dismissButton = { TextButton(onClick = { reciterToDelete = null }) { Text(if (isAr) "إلغاء" else "Cancel") } }
        )
    }
}

@Composable
private fun DmStatPill(label: String, value: String, modifier: Modifier = Modifier, highlightError: Boolean = false) {
    val accent = com.example.ui.theme.LocalSeasonalThemeSpec.current.accentColor
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = if (highlightError) Color(0xFF7F1D1D) else Color.White.copy(alpha = 0.14f),
        border = BorderStroke(1.dp, if (highlightError) Color(0xFFFCA5A5) else accent.copy(alpha = 0.45f)),
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(vertical = 7.dp, horizontal = 4.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(value, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = if (highlightError) Color(0xFFFEE2E2) else accent, maxLines = 1)
            Text(label, style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.88f), maxLines = 1)
        }
    }
}

@Composable
private fun LiveOnlyStationRow(station: RadioStationDoc, isAr: Boolean, onListenLive: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(Modifier.weight(1f)) {
            Text(if (isAr) station.nameAr else station.nameEn, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(
                text = if (isAr) "بث مباشر فقط • غير قابل للتنزيل" else "Live stream only • Not downloadable",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        TextButton(onClick = onListenLive) {
            Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(4.dp))
            Text(if (isAr) "استماع" else "Listen", style = MaterialTheme.typography.labelSmall)
        }
    }
}

@Composable
private fun ReciterSummaryCard(
    summary: ReciterDownloadSummary,
    isAr: Boolean,
    onFilterItems: () -> Unit,
    onPlayAll: () -> Unit,
    onDeleteAll: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)),
        modifier = Modifier.fillMaxWidth().clickable { onFilterItems() }
    ) {
        Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(if (isAr) summary.nameAr else summary.nameEn, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(
                    text = if (isAr) {
                        "مكتمل: ${summary.completedCount} • نشط: ${summary.activeCount} • متوقف: ${summary.pausedCount} • فاشل: ${summary.failedCount}"
                    } else {
                        "Done: ${summary.completedCount} • Active: ${summary.activeCount} • Paused: ${summary.pausedCount} • Failed: ${summary.failedCount}"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = if (summary.failedCount > 0) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(AudioUrlResolver.formatBytes(summary.totalBytes), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
            }
            if (summary.completedCount > 0) {
                IconButton(onClick = onPlayAll) {
                    Icon(Icons.Filled.PlayArrow, contentDescription = if (isAr) "تشغيل الكل" else "Play All", tint = MaterialTheme.colorScheme.primary)
                }
            }
            IconButton(onClick = onDeleteAll) {
                Icon(Icons.Filled.Delete, contentDescription = if (isAr) "حذف الكل" else "Delete All", tint = MaterialTheme.colorScheme.error)
            }
        }
    }
}

@Composable
private fun UnifiedDownloadCard(
    item: UnifiedDownloadItem,
    isAr: Boolean,
    onPlay: () -> Unit,
    onPause: () -> Unit,
    onResumeOrRetry: () -> Unit,
    onRedownload: () -> Unit,
    onCancelOrDelete: () -> Unit
) {
    val isFailed = item.status == UnifiedDownloadStatus.FAILED
    val isCompleted = item.status == UnifiedDownloadStatus.COMPLETED
    val isActiveOrQueued = item.status == UnifiedDownloadStatus.DOWNLOADING || item.status == UnifiedDownloadStatus.QUEUED
    val statusColor = when (item.status) {
        UnifiedDownloadStatus.COMPLETED -> Color(0xFF15803D)
        UnifiedDownloadStatus.DOWNLOADING, UnifiedDownloadStatus.QUEUED -> MaterialTheme.colorScheme.primary
        UnifiedDownloadStatus.PAUSED -> Color(0xFFD97706)
        UnifiedDownloadStatus.FAILED -> MaterialTheme.colorScheme.error
    }
    val bytesLabel = if (item.totalBytes > 0L) {
        val pct = if (isCompleted) "" else " (${(item.progress * 100).toInt()}%)"
        "${AudioUrlResolver.formatBytes(item.downloadedBytes)} / ${AudioUrlResolver.formatBytes(item.totalBytes)}$pct"
    } else AudioUrlResolver.formatBytes(item.downloadedBytes)

    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
        border = BorderStroke(
            width = 1.dp,
            color = if (isFailed) MaterialTheme.colorScheme.error.copy(alpha = 0.55f) else MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)
        ),
        modifier = Modifier.fillMaxWidth().testTag("dm_item_${item.uniqueId}")
    ) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    val speedText = if (item.status == UnifiedDownloadStatus.DOWNLOADING) {
                        com.example.model.AudioQualityResolver.formatSpeed(item.speedBytesPerSec, isAr)
                    } else ""
                    val remText = if (item.status == UnifiedDownloadStatus.DOWNLOADING || item.status == UnifiedDownloadStatus.PAUSED) {
                        com.example.model.AudioQualityResolver.formatRemainingBytes(item.totalBytes, item.downloadedBytes, isAr)
                    } else ""
                    val qualityEnum = com.example.model.AudioQuality.fromKeyOrDefault(item.qualityKey)
                    val fmtLabel = item.audioFormat.uppercase().ifBlank { "MP3" }
                    Row(horizontalArrangement = Arrangement.spacedBy(5.dp), verticalAlignment = Alignment.CenterVertically) {
                        Surface(shape = RoundedCornerShape(6.dp), color = MaterialTheme.colorScheme.primaryContainer) {
                            Text(
                                text = if (isAr) item.category.labelAr else item.category.labelEn,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                        Surface(shape = RoundedCornerShape(6.dp), color = statusColor.copy(alpha = 0.14f)) {
                            Text(
                                text = if (isAr) item.status.labelAr else item.status.labelEn,
                                style = MaterialTheme.typography.labelSmall,
                                color = statusColor,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                        Surface(shape = RoundedCornerShape(6.dp), color = MaterialTheme.colorScheme.secondaryContainer) {
                            Text(
                                text = "${if (isAr) qualityEnum.shortLabelAr else qualityEnum.shortLabelEn} • $fmtLabel",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                        if (isCompleted) {
                            Surface(shape = RoundedCornerShape(6.dp), color = Color(0xFFDCFCE7)) {
                                Text(
                                    text = if (isAr) "سليم ✓" else "Verified ✓",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color(0xFF166534),
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }
                    Text(if (isAr) item.titleAr else item.titleEn, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    val metaLine = buildString {
                        append(if (isAr) item.subtitleAr else item.subtitleEn)
                        append(" • ")
                        append(bytesLabel)
                        if (speedText.isNotBlank()) append(" • $speedText")
                        if (remText.isNotBlank()) append(" • $remText")
                    }
                    Text(
                        text = metaLine,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "ID: ${item.uniqueId}",
                        style = MaterialTheme.typography.labelSmall,
                        fontFamily = FontFamily.Monospace,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (isCompleted) {
                    IconButton(onClick = onPlay) {
                        Icon(Icons.Filled.OfflinePin, contentDescription = if (isAr) "تشغيل بدون إنترنت" else "Play offline", tint = MaterialTheme.colorScheme.primary)
                    }
                    IconButton(onClick = onRedownload) {
                        Icon(Icons.Filled.Refresh, contentDescription = if (isAr) "إعادة تنزيل" else "Re-download", tint = MaterialTheme.colorScheme.secondary)
                    }
                    IconButton(onClick = onCancelOrDelete) {
                        Icon(Icons.Filled.Delete, contentDescription = if (isAr) "حذف" else "Delete", tint = MaterialTheme.colorScheme.error)
                    }
                } else {
                    if (isActiveOrQueued) {
                        IconButton(onClick = onPause) {
                            Icon(Icons.Filled.Pause, contentDescription = if (isAr) "إيقاف مؤقت" else "Pause", tint = MaterialTheme.colorScheme.primary)
                        }
                    } else if (isFailed) {
                        IconButton(onClick = onResumeOrRetry, modifier = Modifier.testTag("dm_retry_${item.uniqueId}")) {
                            Icon(Icons.Filled.Refresh, contentDescription = if (isAr) "إعادة المحاولة" else "Retry", tint = MaterialTheme.colorScheme.error)
                        }
                    } else {
                        IconButton(onClick = onResumeOrRetry) {
                            Icon(Icons.Filled.PlayArrow, contentDescription = if (isAr) "استكمال" else "Resume", tint = MaterialTheme.colorScheme.primary)
                        }
                    }
                    IconButton(onClick = onCancelOrDelete) {
                        Icon(Icons.Filled.Close, contentDescription = if (isAr) "إلغاء" else "Cancel")
                    }
                }
            }

            if (!isCompleted) {
                if (item.status == UnifiedDownloadStatus.DOWNLOADING && item.totalBytes <= 0L) {
                    LinearProgressIndicator(modifier = Modifier.fillMaxWidth().height(5.dp).clip(RoundedCornerShape(4.dp)), color = MaterialTheme.colorScheme.primary)
                } else {
                    LinearProgressIndicator(
                        progress = { item.progress },
                        modifier = Modifier.fillMaxWidth().height(5.dp).clip(RoundedCornerShape(4.dp)),
                        color = statusColor
                    )
                }
            }

            if (isFailed && item.errorMessage.isNotBlank()) {
                Surface(shape = RoundedCornerShape(10.dp), color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.65f), modifier = Modifier.fillMaxWidth()) {
                    Row(Modifier.padding(8.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Filled.ErrorOutline, contentDescription = null, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(16.dp))
                        Text(
                            text = item.errorMessage,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            maxLines = 3,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun EmptyDownloadsCard(isAr: Boolean, onOpenAudioLibrary: () -> Unit, onOpenOfflineRadio: () -> Unit) {
    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(24.dp).fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(Icons.Filled.Download, contentDescription = null, tint = MaterialTheme.colorScheme.secondary, modifier = Modifier.size(40.dp))
            Text(if (isAr) "لا توجد تنزيلات مطابقة" else "No matching downloads", fontWeight = FontWeight.Bold)
            Text(
                text = if (isAr) "يمكنك تنزيل السور والتلاوات من مكتبة القراء أو الحلقات المسجلة من قسم الإذاعة الإسلامية." else "Download surahs from the Audio Library or recorded episodes from Islamic Radio.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = onOpenAudioLibrary) { Text(if (isAr) "مكتبة القراء" else "Reciters") }
                OutlinedButton(onClick = onOpenOfflineRadio) { Text(if (isAr) "الإذاعة" else "Radio") }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DownloadErrorLogSheet(
    entries: List<DownloadErrorLogEntry>,
    isAr: Boolean,
    use24Hour: Boolean,
    onDismiss: () -> Unit,
    onClear: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp).padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                Text(
                    text = if (isAr) "سجل أخطاء التنزيل (${entries.size})" else "Download Error Log (${entries.size})",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                if (entries.isNotEmpty()) {
                    TextButton(onClick = onClear) {
                        Text(if (isAr) "مسح السجل" else "Clear Log", color = MaterialTheme.colorScheme.error)
                    }
                }
            }
            if (entries.isEmpty()) {
                Text(
                    text = if (isAr) "لا توجد أخطاء مسجّلة حتى الآن." else "No recorded download errors yet.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(vertical = 20.dp)
                )
            } else {
                LazyColumn(modifier = Modifier.fillMaxWidth().height(360.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(entries, key = { it.id }) { e ->
                        val formattedTime = TimeDateFormatter.formatEpochDateTime(
                            epochMs = e.timestampMs,
                            use24Hour = use24Hour,
                            isArabic = isAr,
                            includeSeconds = true
                        )
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.4f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text(e.displayName, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                                    Text(formattedTime, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                Text(
                                    text = "${if (isAr) e.reasonAr else e.reasonEn}${if (e.httpCode > 0) " (HTTP ${e.httpCode})" else ""}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.error
                                )
                                Text(
                                    text = "ID: ${e.uniqueId} • ${e.stageLabelAr}",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontFamily = FontFamily.Monospace,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
