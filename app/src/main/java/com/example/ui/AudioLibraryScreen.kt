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
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.PlaylistAdd
import androidx.compose.material.icons.filled.CheckBox
import androidx.compose.material.icons.filled.CheckBoxOutlineBlank
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.OfflinePin
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Radio
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.example.data.DownloadStatus
import com.example.data.QuranAudioDownloadManager
import com.example.model.AudioQuality
import com.example.model.AudioQualityResolver
import com.example.model.AudioQueueItem
import com.example.model.AudioUrlResolver
import com.example.model.EditionOption
import com.example.model.toArabicDigits

private data class PendingReciterDownloadRequest(
    val reciter: EditionOption,
    val surahNumbers: List<Int>,
    val forceRedownload: Boolean,
    val titleAr: String,
    val titleEn: String,
    val subtitleAr: String,
    val subtitleEn: String,
    val estimatedDurationSec: Long
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AudioLibraryScreen(
    viewModel: MainViewModel,
    onBack: () -> Unit,
    onOpenDownloadManager: () -> Unit = {},
    initialTab: Int = 0,
    snackbarHostState: SnackbarHostState = remember { SnackbarHostState() }
) {
    val strings = appStrings()
    val surahsUi by viewModel.surahsState.collectAsStateWithLifecycle()
    val surahs = (surahsUi as? UiState.Success)?.data.orEmpty()
    val downloadState by viewModel.downloadState.collectAsStateWithLifecycle()
    val downloadSettings by viewModel.downloadSettingsFlow.collectAsStateWithLifecycle()
    val audioState by viewModel.audioState.collectAsStateWithLifecycle()
    val remoteRecitersUi by viewModel.remoteRecitersState.collectAsStateWithLifecycle()
    val radioStations by viewModel.radioStations.collectAsStateWithLifecycle()
    val isLoadingRadios by viewModel.isLoadingRadios.collectAsStateWithLifecycle()
    val reciters = remember(remoteRecitersUi) { viewModel.allReciters() }

    var selectedTab by remember(initialTab) { mutableIntStateOf(initialTab) }
    var selectedReciterId by remember { mutableStateOf(audioState.reciterEdition.ifBlank { "ar.alafasy" }) }
    val activeReciter = reciters.firstOrNull { it.id == selectedReciterId } ?: reciters.first()

    var reciterQuery by remember { mutableStateOf("") }
    var surahQuery by remember { mutableStateOf("") }
    var radioQuery by remember { mutableStateOf("") }
    var multiSelectMode by remember { mutableStateOf(false) }
    val selectedSurahs = remember { mutableStateListOf<Int>() }
    var pendingQualityRequest by remember { mutableStateOf<PendingReciterDownloadRequest?>(null) }

    BackHandler { onBack() }

    Scaffold(
        modifier = Modifier.safeDrawingPadding(),
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = if (strings.isArabic) "مكتبة القراء والاستماع" else "Reciters & Audio Library",
                            fontWeight = FontWeight.Bold,
                            style = MaterialTheme.typography.titleMedium
                        )
                        Text(
                            text = if (strings.isArabic) {
                                "إجمالي التحميلات: ${AudioUrlResolver.formatBytes(downloadState.totalStorageBytes)}"
                            } else {
                                "Offline storage: ${AudioUrlResolver.formatBytes(downloadState.totalStorageBytes)}"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("audio_library_back_btn")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = strings.closeBtn)
                    }
                },
                actions = {
                    IconButton(
                        onClick = onOpenDownloadManager,
                        modifier = Modifier.testTag("audio_library_open_dm_btn")
                    ) {
                        Icon(
                            Icons.Filled.Download,
                            contentDescription = if (strings.isArabic) "مدير التنزيلات المركزي" else "Download Manager"
                        )
                    }
                }
            )
        }
    ) { padding ->
        Column(modifier = Modifier.fillMaxSize().padding(padding)) {
            // Active Download Queue Banner
            val activeKey = downloadState.activeKey
            val activeTask = activeKey?.let { downloadState.tasks[it] }
            if (activeTask != null) {
                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 6.dp)
                        .testTag("active_download_banner")
                ) {
                    Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                            Column(Modifier.weight(1f)) {
                                val recName = reciters.firstOrNull { it.id == activeTask.reciterEdition }?.let { if (strings.isArabic) it.nameAr else it.nameEn } ?: activeTask.reciterEdition
                                Text(
                                    text = if (strings.isArabic) "جاري تنزيل سورة ${activeTask.surahNumber} • $recName" else "Downloading Surah ${activeTask.surahNumber} • $recName",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                val speedLabel = AudioQualityResolver.formatSpeed(activeTask.speedBytesPerSec, strings.isArabic)
                                val remLabel = AudioQualityResolver.formatRemainingBytes(activeTask.totalBytes, activeTask.downloadedBytes, strings.isArabic)
                                val qLabel = AudioQuality.fromKey(activeTask.qualityKey)?.let { if (strings.isArabic) it.shortLabelAr else it.shortLabelEn }
                                Text(
                                    text = buildString {
                                        append(AudioUrlResolver.formatBytes(activeTask.downloadedBytes))
                                        if (activeTask.totalBytes > 0L) append(" / ${AudioUrlResolver.formatBytes(activeTask.totalBytes)}")
                                        if (qLabel != null) append(" • $qLabel")
                                        if (speedLabel.isNotBlank()) append(" • $speedLabel")
                                        if (remLabel.isNotBlank()) append(" • $remLabel")
                                        append(" • ${downloadState.queuedCount} ${if (strings.isArabic) "في الانتظار" else "queued"}")
                                    },
                                    style = MaterialTheme.typography.labelSmall
                                )
                            }
                            Row {
                                IconButton(onClick = { viewModel.audioController.downloadManager.pauseAll() }) {
                                    Icon(Icons.Filled.Pause, contentDescription = "Pause All")
                                }
                                IconButton(onClick = { viewModel.audioController.downloadManager.cancelDownload(activeTask.key) }) {
                                    Icon(Icons.Filled.Close, contentDescription = "Cancel")
                                }
                            }
                        }
                        if (activeTask.totalBytes > 0L) {
                            LinearProgressIndicator(
                                progress = { activeTask.progress },
                                modifier = Modifier.fillMaxWidth().height(5.dp).clip(RoundedCornerShape(4.dp))
                            )
                        } else {
                            LinearProgressIndicator(modifier = Modifier.fillMaxWidth().height(5.dp))
                        }
                    }
                }
            }

            val tabs = if (strings.isArabic) {
                listOf("القراء", "السور", "الإذاعة", "مكتبتي (${downloadState.downloadedFiles.size})")
            } else {
                listOf("Reciters", "Surahs", "Radio", "Offline (${downloadState.downloadedFiles.size})")
            }
            PrimaryTabRow(selectedTabIndex = selectedTab) {
                tabs.forEachIndexed { idx, label ->
                    Tab(
                        selected = selectedTab == idx,
                        onClick = { selectedTab = idx },
                        text = { Text(label, maxLines = 1, style = MaterialTheme.typography.labelMedium) },
                        modifier = Modifier.testTag("audio_library_tab_$idx")
                    )
                }
            }

            when (selectedTab) {
                0 -> {
                    val filteredReciters = reciters.filter {
                        reciterQuery.isBlank() ||
                            it.nameAr.contains(reciterQuery, ignoreCase = true) ||
                            it.nameEn.contains(reciterQuery, ignoreCase = true) ||
                            it.riwayah.contains(reciterQuery, ignoreCase = true)
                    }
                    LazyColumn(
                        contentPadding = PaddingValues(18.dp, 14.dp, 18.dp, 128.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        item {
                            OutlinedTextField(
                                value = reciterQuery,
                                onValueChange = { reciterQuery = it },
                                leadingIcon = { Icon(Icons.Filled.Search, null) },
                                placeholder = { Text(if (strings.isArabic) "ابحث عن قارئ أو رواية..." else "Search reciter or riwayah...") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth().testTag("reciter_search_input"),
                                shape = RoundedCornerShape(16.dp)
                            )
                        }
                        items(filteredReciters, key = { it.id }) { r ->
                            val count = downloadState.countForReciter(r.id)
                            val sizeBytes = downloadState.sizeForReciter(r.id)
                            ReciterCard(
                                reciter = r,
                                isArabic = strings.isArabic,
                                isSelected = r.id == activeReciter.id,
                                downloadedCount = count,
                                downloadedSize = sizeBytes,
                                onSelect = {
                                    selectedReciterId = r.id
                                    viewModel.updateReciter(r.id)
                                    selectedTab = 1
                                },
                                onDownloadFullMushaf = {
                                    selectedReciterId = r.id
                                    viewModel.updateReciter(r.id)
                                    pendingQualityRequest = PendingReciterDownloadRequest(
                                        reciter = r,
                                        surahNumbers = (1..114).toList(),
                                        forceRedownload = false,
                                        titleAr = r.nameAr,
                                        titleEn = r.nameEn,
                                        subtitleAr = "المصحف كاملاً (114 سورة)",
                                        subtitleEn = "Full Mushaf (114 surahs)",
                                        estimatedDurationSec = 70_000L
                                    )
                                }
                            )
                        }
                    }
                }
                1 -> {
                    val filteredSurahs = surahs.filter {
                        surahQuery.isBlank() ||
                            it.nameAr.contains(surahQuery, ignoreCase = true) ||
                            it.nameEn.contains(surahQuery, ignoreCase = true) ||
                            it.number.toString() == surahQuery.trim()
                    }
                    LazyColumn(
                        contentPadding = PaddingValues(18.dp, 14.dp, 18.dp, 128.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        item {
                            Card(
                                shape = RoundedCornerShape(18.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f))
                            ) {
                                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                        Column(Modifier.weight(1f)) {
                                            Text(if (strings.isArabic) activeReciter.nameAr else activeReciter.nameEn, fontWeight = FontWeight.Bold)
                                            Text("${activeReciter.riwayah} • ${activeReciter.subtitle} • ${downloadState.countForReciter(activeReciter.id)}/114", style = MaterialTheme.typography.labelSmall)
                                        }
                                        Button(
                                            onClick = {
                                                pendingQualityRequest = PendingReciterDownloadRequest(
                                                    reciter = activeReciter,
                                                    surahNumbers = (1..114).toList(),
                                                    forceRedownload = false,
                                                    titleAr = activeReciter.nameAr,
                                                    titleEn = activeReciter.nameEn,
                                                    subtitleAr = "المصحف كاملاً (114 سورة)",
                                                    subtitleEn = "Full Mushaf (114 surahs)",
                                                    estimatedDurationSec = 70_000L
                                                )
                                            },
                                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                            modifier = Modifier.testTag("download_full_mushaf_btn")
                                        ) {
                                            Icon(Icons.Filled.CloudDownload, null, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text(if (strings.isArabic) "المصحف كاملاً" else "Full Mushaf", style = MaterialTheme.typography.labelSmall)
                                        }
                                    }
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                        FilterChip(
                                            selected = multiSelectMode,
                                            onClick = {
                                                multiSelectMode = !multiSelectMode
                                                if (!multiSelectMode) selectedSurahs.clear()
                                            },
                                            label = { Text(if (strings.isArabic) "تحديد متعدد" else "Multi-select", style = MaterialTheme.typography.labelSmall) }
                                        )
                                        if (multiSelectMode && selectedSurahs.isNotEmpty()) {
                                            Button(
                                                onClick = {
                                                    val batch = selectedSurahs.toList().sorted()
                                                    val estSec = batch.sumOf { num ->
                                                        val info = surahs.firstOrNull { it.number == num }
                                                        AudioQualityResolver.estimateSurahDurationSec(info?.numberOfAyahs ?: 30)
                                                    }
                                                    pendingQualityRequest = PendingReciterDownloadRequest(
                                                        reciter = activeReciter,
                                                        surahNumbers = batch,
                                                        forceRedownload = false,
                                                        titleAr = activeReciter.nameAr,
                                                        titleEn = activeReciter.nameEn,
                                                        subtitleAr = "تنزيل ${batch.size} سورة محددة",
                                                        subtitleEn = "Download ${batch.size} selected surahs",
                                                        estimatedDurationSec = estSec
                                                    )
                                                },
                                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                                                modifier = Modifier.testTag("download_selected_surahs_btn")
                                            ) {
                                                Text(if (strings.isArabic) "تنزيل (${selectedSurahs.size})" else "Download (${selectedSurahs.size})", style = MaterialTheme.typography.labelSmall)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                        item {
                            OutlinedTextField(
                                value = surahQuery,
                                onValueChange = { surahQuery = it },
                                leadingIcon = { Icon(Icons.Filled.Search, null) },
                                placeholder = { Text(if (strings.isArabic) "ابحث عن سورة..." else "Search surah...") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth().testTag("audio_surah_search_input"),
                                shape = RoundedCornerShape(16.dp)
                            )
                        }
                        items(filteredSurahs, key = { it.number }) { s ->
                            val key = QuranAudioDownloadManager.buildKey(activeReciter.id, s.number)
                            val isDownloaded = downloadState.completedKeys.contains(key)
                            val task = downloadState.tasks[key]
                            val downloadedInfo = downloadState.downloadedFiles.firstOrNull { it.key == key }
                            val isChecked = selectedSurahs.contains(s.number)

                            Card(
                                shape = RoundedCornerShape(16.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f), RoundedCornerShape(16.dp))
                                    .clickable {
                                        if (multiSelectMode) {
                                            if (isChecked) selectedSurahs.remove(s.number) else selectedSurahs.add(s.number)
                                        } else {
                                            viewModel.audioController.playSurah(
                                                surahNumber = s.number,
                                                surahTitle = if (strings.isArabic) s.nameAr else s.nameEn,
                                                reciterEdition = activeReciter.id,
                                                reciterName = if (strings.isArabic) activeReciter.nameAr else activeReciter.nameEn,
                                                riwayah = activeReciter.riwayah,
                                                customSourceUrl = activeReciter.sourceUrl
                                            )
                                        }
                                    }
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    if (multiSelectMode) {
                                        Icon(
                                            if (isChecked) Icons.Filled.CheckBox else Icons.Filled.CheckBoxOutlineBlank,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary
                                        )
                                        Spacer(Modifier.width(8.dp))
                                    } else {
                                        Box(
                                            modifier = Modifier.size(34.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primaryContainer),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                if (strings.isArabic) s.number.toArabicDigits() else s.number.toString(),
                                                style = MaterialTheme.typography.labelMedium,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.primary
                                            )
                                        }
                                        Spacer(Modifier.width(10.dp))
                                    }
                                    Column(Modifier.weight(1f)) {
                                        Text(if (strings.isArabic) s.nameAr else s.nameEn, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        val isFailed = task?.status == DownloadStatus.FAILED
                                        val meta = buildString {
                                            if (isDownloaded && downloadedInfo != null) {
                                                val qText = AudioQuality.fromKey(downloadedInfo.qualityKey)?.let {
                                                    if (strings.isArabic) it.shortLabelAr else it.shortLabelEn
                                                }
                                                append(if (strings.isArabic) "محفوظة • " else "Offline • ")
                                                if (qText != null) append("$qText • ")
                                                if (downloadedInfo.audioFormat.isNotBlank()) append("${downloadedInfo.audioFormat.uppercase()} • ")
                                                append(AudioUrlResolver.formatBytes(downloadedInfo.sizeBytes))
                                            } else if (isFailed) {
                                                val err = task.errorMessage?.takeIf { it.isNotBlank() }
                                                    ?: (if (strings.isArabic) "تعذر التحميل" else "Failed")
                                                append(if (strings.isArabic) "فشل: $err" else "Failed: $err")
                                            } else if (task != null) {
                                                val statusText = when (task.status) {
                                                    DownloadStatus.QUEUED -> if (strings.isArabic) "في الانتظار" else "Queued"
                                                    DownloadStatus.DOWNLOADING -> {
                                                        val pct = if (task.totalBytes > 0L) " ${(task.progress * 100).toInt()}%" else ""
                                                        if (strings.isArabic) "جاري التنزيل$pct" else "Downloading$pct"
                                                    }
                                                    DownloadStatus.PAUSED -> {
                                                        val pct = if (task.totalBytes > 0L) " ${(task.progress * 100).toInt()}%" else ""
                                                        if (strings.isArabic) "متوقف مؤقتاً$pct" else "Paused$pct"
                                                    }
                                                    DownloadStatus.COMPLETED -> if (strings.isArabic) "مكتمل" else "Completed"
                                                    DownloadStatus.FAILED -> if (strings.isArabic) "فشل" else "Failed"
                                                }
                                                val bytesText = if (task.totalBytes > 0L) {
                                                    "${AudioUrlResolver.formatBytes(task.downloadedBytes)} / ${AudioUrlResolver.formatBytes(task.totalBytes)}"
                                                } else AudioUrlResolver.formatBytes(task.downloadedBytes)
                                                append("$statusText • $bytesText")
                                            } else {
                                                append("${s.numberOfAyahs} ${strings.ayahsLabel}")
                                            }
                                        }
                                        Text(
                                            meta,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = when {
                                                isFailed -> MaterialTheme.colorScheme.error
                                                isDownloaded -> MaterialTheme.colorScheme.primary
                                                else -> MaterialTheme.colorScheme.onSurfaceVariant
                                            },
                                            maxLines = if (isFailed) 2 else 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        if (task?.status == DownloadStatus.DOWNLOADING) {
                                            Spacer(Modifier.height(4.dp))
                                            if (task.totalBytes > 0L) {
                                                LinearProgressIndicator(
                                                    progress = { task.progress },
                                                    modifier = Modifier.fillMaxWidth().height(3.dp).clip(RoundedCornerShape(3.dp))
                                                )
                                            } else {
                                                LinearProgressIndicator(modifier = Modifier.fillMaxWidth().height(3.dp))
                                            }
                                        }
                                    }
                                    // Add to queue
                                    IconButton(
                                        onClick = {
                                            viewModel.audioController.addToQueue(
                                                AudioQueueItem(
                                                    surahNumber = s.number,
                                                    surahTitleAr = s.nameAr,
                                                    surahTitleEn = s.nameEn,
                                                    reciterEdition = activeReciter.id,
                                                    reciterNameAr = activeReciter.nameAr,
                                                    reciterNameEn = activeReciter.nameEn,
                                                    riwayah = activeReciter.riwayah,
                                                    sourceUrlTemplate = activeReciter.sourceUrl
                                                )
                                            )
                                            viewModel.showToast(if (strings.isArabic) "أُضيفت لقائمة التشغيل" else "Added to queue")
                                        }
                                    ) {
                                        Icon(Icons.AutoMirrored.Filled.PlaylistAdd, contentDescription = if (strings.isArabic) "إضافة للقائمة" else "Add to queue", modifier = Modifier.size(20.dp))
                                    }
                                    // Download / Pause / Resume / Retry / Play / Delete controls
                                    when {
                                        isDownloaded -> {
                                            IconButton(onClick = {
                                                viewModel.audioController.playSurah(
                                                    surahNumber = s.number,
                                                    surahTitle = if (strings.isArabic) s.nameAr else s.nameEn,
                                                    reciterEdition = activeReciter.id,
                                                    reciterName = if (strings.isArabic) activeReciter.nameAr else activeReciter.nameEn,
                                                    riwayah = activeReciter.riwayah,
                                                    customSourceUrl = activeReciter.sourceUrl
                                                )
                                            }) {
                                                Icon(Icons.Filled.OfflinePin, contentDescription = if (strings.isArabic) "تشغيل بدون إنترنت" else "Play offline", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                                            }
                                            IconButton(onClick = {
                                                pendingQualityRequest = PendingReciterDownloadRequest(
                                                    reciter = activeReciter,
                                                    surahNumbers = listOf(s.number),
                                                    forceRedownload = true,
                                                    titleAr = s.nameAr,
                                                    titleEn = s.nameEn,
                                                    subtitleAr = "${activeReciter.nameAr} • إعادة تنزيل وتغيير الجودة",
                                                    subtitleEn = "${activeReciter.nameEn} • Re-download / change quality",
                                                    estimatedDurationSec = AudioQualityResolver.estimateSurahDurationSec(s.numberOfAyahs)
                                                )
                                            }) {
                                                Icon(Icons.Filled.Refresh, contentDescription = if (strings.isArabic) "تغيير الجودة" else "Change quality", tint = MaterialTheme.colorScheme.secondary, modifier = Modifier.size(18.dp))
                                            }
                                            IconButton(onClick = { viewModel.audioController.deleteDownloadedFile(key) }) {
                                                Icon(Icons.Filled.Delete, contentDescription = if (strings.isArabic) "حذف" else "Delete", tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(18.dp))
                                            }
                                        }
                                        task?.status == DownloadStatus.DOWNLOADING || task?.status == DownloadStatus.QUEUED -> {
                                            IconButton(onClick = { viewModel.audioController.downloadManager.pauseDownload(key) }) {
                                                Icon(Icons.Filled.Pause, contentDescription = if (strings.isArabic) "إيقاف مؤقت" else "Pause", tint = MaterialTheme.colorScheme.secondary)
                                            }
                                        }
                                        task?.status == DownloadStatus.PAUSED -> {
                                            IconButton(onClick = { viewModel.audioController.downloadManager.resumeDownload(key) }) {
                                                Icon(Icons.Filled.PlayArrow, contentDescription = if (strings.isArabic) "استكمال" else "Resume", tint = MaterialTheme.colorScheme.primary)
                                            }
                                        }
                                        task?.status == DownloadStatus.FAILED -> {
                                            IconButton(onClick = { viewModel.audioController.downloadManager.resumeDownload(key) }) {
                                                Icon(Icons.Filled.Refresh, contentDescription = if (strings.isArabic) "إعادة المحاولة" else "Retry", tint = MaterialTheme.colorScheme.error)
                                            }
                                        }
                                        else -> {
                                            IconButton(
                                                onClick = {
                                                    pendingQualityRequest = PendingReciterDownloadRequest(
                                                        reciter = activeReciter,
                                                        surahNumbers = listOf(s.number),
                                                        forceRedownload = false,
                                                        titleAr = s.nameAr,
                                                        titleEn = s.nameEn,
                                                        subtitleAr = activeReciter.nameAr,
                                                        subtitleEn = activeReciter.nameEn,
                                                        estimatedDurationSec = AudioQualityResolver.estimateSurahDurationSec(s.numberOfAyahs)
                                                    )
                                                },
                                                modifier = Modifier.testTag("download_surah_btn_${s.number}")
                                            ) {
                                                Icon(Icons.Filled.Download, contentDescription = if (strings.isArabic) "تنزيل" else "Download", tint = MaterialTheme.colorScheme.secondary)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                2 -> {
                    // Live Quran Radio Tab
                    val filteredRadios = radioStations.filter {
                        radioQuery.isBlank() ||
                            it.nameAr.contains(radioQuery, ignoreCase = true) ||
                            it.nameEn.contains(radioQuery, ignoreCase = true)
                    }
                    LazyColumn(
                        contentPadding = PaddingValues(18.dp, 14.dp, 18.dp, 128.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        item {
                            Card(
                                shape = RoundedCornerShape(18.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f))
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                        Icon(Icons.Filled.Radio, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(28.dp))
                                        Spacer(Modifier.width(10.dp))
                                        Column {
                                            Text(
                                                text = if (strings.isArabic) "إذاعات القرآن الكريم المباشرة" else "Live Quran Radio",
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.Bold
                                            )
                                            Text(
                                                text = if (strings.isArabic) "${radioStations.size} محطة متاحة • يعمل في الخلفية" else "${radioStations.size} live stations • Background playback",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
                                            )
                                        }
                                    }
                                    if (isLoadingRadios) {
                                        CircularProgressIndicator(modifier = Modifier.size(22.dp), strokeWidth = 2.dp)
                                    } else {
                                        IconButton(
                                            onClick = { viewModel.loadRadioStations(strings.isArabic) },
                                            modifier = Modifier.testTag("refresh_radios_btn")
                                        ) {
                                            Icon(Icons.Filled.Refresh, contentDescription = "Refresh radios", tint = MaterialTheme.colorScheme.primary)
                                        }
                                    }
                                }
                            }
                        }
                        item {
                            OutlinedTextField(
                                value = radioQuery,
                                onValueChange = { radioQuery = it },
                                leadingIcon = { Icon(Icons.Filled.Search, null) },
                                placeholder = { Text(if (strings.isArabic) "ابحث عن إذاعة..." else "Search radio station...") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth().testTag("radio_search_input"),
                                shape = RoundedCornerShape(16.dp)
                            )
                        }
                        items(filteredRadios, key = { it.id }) { station ->
                            val isCurrent = audioState.isLiveRadio && audioState.radioStationId == station.id
                            val isPlayingThis = isCurrent && audioState.isPlaying
                            Card(
                                shape = RoundedCornerShape(18.dp),
                                colors = CardDefaults.cardColors(
                                    containerColor = if (isCurrent) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.75f)
                                    else MaterialTheme.colorScheme.surfaceContainerLowest
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .border(
                                        width = if (isCurrent) 1.5.dp else 1.dp,
                                        color = if (isCurrent) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline.copy(alpha = 0.4f),
                                        shape = RoundedCornerShape(18.dp)
                                    )
                                    .clickable {
                                        if (isCurrent) viewModel.audioController.togglePlayPause()
                                        else viewModel.playRadio(station)
                                    }
                                    .testTag("radio_station_${station.id}")
                            ) {
                                Row(
                                    modifier = Modifier.padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(46.dp)
                                            .clip(CircleShape)
                                            .background(
                                                if (isCurrent) MaterialTheme.colorScheme.primary
                                                else MaterialTheme.colorScheme.secondaryContainer
                                            ),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            Icons.Filled.Radio,
                                            contentDescription = null,
                                            tint = if (isCurrent) MaterialTheme.colorScheme.onPrimary
                                            else MaterialTheme.colorScheme.onSecondaryContainer,
                                            modifier = Modifier.size(22.dp)
                                        )
                                    }
                                    Spacer(Modifier.width(12.dp))
                                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                        Text(
                                            text = if (strings.isArabic) station.nameAr else station.nameEn,
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            if (isCurrent) {
                                                Surface(
                                                    shape = RoundedCornerShape(50),
                                                    color = MaterialTheme.colorScheme.error
                                                ) {
                                                    Text(
                                                        text = if (strings.isArabic) "بث مباشر" else "LIVE",
                                                        color = MaterialTheme.colorScheme.onError,
                                                        style = MaterialTheme.typography.labelSmall,
                                                        fontWeight = FontWeight.Bold,
                                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                                    )
                                                }
                                            }
                                            Text(
                                                text = if (isPlayingThis) {
                                                    if (strings.isArabic) "جاري التشغيل" else "Playing"
                                                } else if (isCurrent && audioState.isBuffering) {
                                                    if (strings.isArabic) "جاري الاتصال..." else "Connecting..."
                                                } else {
                                                    if (strings.isArabic) "اضغط للاستماع المباشر" else "Tap to listen live"
                                                },
                                                style = MaterialTheme.typography.labelSmall,
                                                color = if (isCurrent) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                    IconButton(
                                        onClick = {
                                            if (isCurrent) viewModel.audioController.togglePlayPause()
                                            else viewModel.playRadio(station)
                                        }
                                    ) {
                                        Icon(
                                            if (isPlayingThis) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                                            contentDescription = if (isPlayingThis) "Pause" else "Play",
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(28.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
                else -> {
                    // Offline Library Tab
                    val grouped = downloadState.downloadedFiles.groupBy { it.reciterEdition }
                    LazyColumn(
                        contentPadding = PaddingValues(18.dp, 14.dp, 18.dp, 128.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        // Storage Summary Card
                        item {
                            Card(
                                shape = RoundedCornerShape(20.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
                            ) {
                                Row(Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Filled.Storage, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(30.dp))
                                    Spacer(Modifier.width(12.dp))
                                    Column(Modifier.weight(1f)) {
                                        Text(
                                            if (strings.isArabic) "مساحة التلاوات المحمّلة" else "Downloaded Audio Storage",
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold
                                        )
                                        val freeSpace = remember(downloadState.totalStorageBytes) {
                                            viewModel.audioController.downloadManager.getDeviceFreeBytes()
                                        }
                                        Text(
                                            "${AudioUrlResolver.formatBytes(downloadState.totalStorageBytes)} • ${downloadState.downloadedFiles.size} ${if (strings.isArabic) "ملف صوتي" else "files"}" +
                                                if (freeSpace > 0L) (if (strings.isArabic) " • متاح: ${AudioUrlResolver.formatBytes(freeSpace)}" else " • Free: ${AudioUrlResolver.formatBytes(freeSpace)}") else "",
                                            style = MaterialTheme.typography.bodySmall
                                        )
                                    }
                                    if (downloadState.downloadedFiles.isNotEmpty()) {
                                        Button(
                                            onClick = { viewModel.playAllDownloadedOffline() },
                                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                            modifier = Modifier.testTag("play_all_offline_btn")
                                        ) {
                                            Icon(Icons.Filled.PlayArrow, null, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text(if (strings.isArabic) "تشغيل الكل" else "Play All", style = MaterialTheme.typography.labelSmall)
                                        }
                                    }
                                }
                            }
                        }

                        // Paused / Resumable Downloads
                        if (downloadState.partialTasks.isNotEmpty()) {
                            item {
                                Card(
                                    shape = RoundedCornerShape(18.dp),
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.65f))
                                ) {
                                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                            Text(
                                                if (strings.isArabic) "تنزيلات متوقفة (${downloadState.partialTasks.size})" else "Paused/Failed (${downloadState.partialTasks.size})",
                                                fontWeight = FontWeight.Bold,
                                                style = MaterialTheme.typography.titleSmall
                                            )
                                            Button(onClick = { viewModel.audioController.downloadManager.resumeAllPaused() }) {
                                                Text(if (strings.isArabic) "استكمال الكل" else "Resume All", style = MaterialTheme.typography.labelSmall)
                                            }
                                        }
                                        downloadState.partialTasks.forEach { t ->
                                            val isFailedTask = t.status == DownloadStatus.FAILED
                                            val bytesInfo = if (t.totalBytes > 0L) {
                                                "${AudioUrlResolver.formatBytes(t.downloadedBytes)} / ${AudioUrlResolver.formatBytes(t.totalBytes)} (${(t.progress * 100).toInt()}%)"
                                            } else AudioUrlResolver.formatBytes(t.downloadedBytes)
                                            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                                                Column(Modifier.weight(1f)) {
                                                    Text(
                                                        if (strings.isArabic) "سورة ${t.surahNumber} • $bytesInfo" else "Surah ${t.surahNumber} • $bytesInfo",
                                                        style = MaterialTheme.typography.bodySmall,
                                                        fontWeight = FontWeight.Medium
                                                    )
                                                    t.errorMessage?.let {
                                                        Text(
                                                            it,
                                                            style = MaterialTheme.typography.labelSmall,
                                                            color = MaterialTheme.colorScheme.error,
                                                            maxLines = 2,
                                                            overflow = TextOverflow.Ellipsis
                                                        )
                                                    }
                                                }
                                                Row {
                                                    IconButton(onClick = { viewModel.audioController.downloadManager.resumeDownload(t.key) }) {
                                                        Icon(
                                                            if (isFailedTask) Icons.Filled.Refresh else Icons.Filled.PlayArrow,
                                                            contentDescription = if (isFailedTask) (if (strings.isArabic) "إعادة المحاولة" else "Retry") else (if (strings.isArabic) "استكمال" else "Resume"),
                                                            tint = if (isFailedTask) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
                                                        )
                                                    }
                                                    IconButton(onClick = { viewModel.audioController.downloadManager.cancelDownload(t.key) }) {
                                                        Icon(Icons.Filled.Close, contentDescription = if (strings.isArabic) "إلغاء" else "Cancel", tint = MaterialTheme.colorScheme.error)
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        if (grouped.isEmpty()) {
                            item {
                                Text(
                                    if (strings.isArabic) "لا توجد تلاوات محمّلة بعد. افتح تبويب القراء أو السور لتنزيل سورة أو المصحف كاملاً." else "No offline recitations yet. Browse Reciters or Surahs to download.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(vertical = 24.dp)
                                )
                            }
                        } else {
                            grouped.forEach { (reciterId, files) ->
                                val rOpt = reciters.firstOrNull { it.id == reciterId }
                                val rName = rOpt?.let { if (strings.isArabic) it.nameAr else it.nameEn } ?: reciterId
                                val recSize = files.sumOf { it.sizeBytes }
                                item(key = "hdr_$reciterId") {
                                    Row(Modifier.fillMaxWidth().padding(top = 6.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                                        Column(Modifier.weight(1f)) {
                                            Text(rName, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleSmall)
                                            Text("${files.size} ${if (strings.isArabic) "سورة" else "surahs"} • ${AudioUrlResolver.formatBytes(recSize)}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                                        }
                                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                            IconButton(
                                                onClick = { viewModel.playAllDownloadedOffline(reciterId) },
                                                modifier = Modifier.testTag("play_reciter_offline_$reciterId")
                                            ) {
                                                Icon(Icons.Filled.PlayArrow, contentDescription = "Play All", tint = MaterialTheme.colorScheme.primary)
                                            }
                                            OutlinedButton(
                                                onClick = { viewModel.audioController.downloadManager.deleteAllForReciter(reciterId) },
                                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
                                            ) {
                                                Icon(Icons.Filled.DeleteSweep, null, modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.error)
                                                Spacer(Modifier.width(4.dp))
                                                Text(if (strings.isArabic) "حذف الكل" else "Delete All", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.error)
                                            }
                                        }
                                    }
                                }
                                items(files, key = { it.key }) { f ->
                                    val sInfo = surahs.firstOrNull { it.number == f.surahNumber }
                                    val sLabel = if (strings.isArabic) sInfo?.nameAr ?: "سورة ${f.surahNumber}" else sInfo?.nameEn ?: "Surah ${f.surahNumber}"
                                    Card(
                                        shape = RoundedCornerShape(14.dp),
                                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
                                        modifier = Modifier.fillMaxWidth().clickable {
                                            viewModel.audioController.playSurah(
                                                surahNumber = f.surahNumber,
                                                surahTitle = sLabel,
                                                reciterEdition = f.reciterEdition,
                                                reciterName = rName,
                                                riwayah = rOpt?.riwayah ?: "حفص عن عاصم",
                                                customSourceUrl = rOpt?.sourceUrl.orEmpty()
                                            )
                                        }
                                    ) {
                                        Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                                            Column(Modifier.weight(1f)) {
                                                Text(sLabel, fontWeight = FontWeight.SemiBold)
                                                val qLabel = AudioQuality.fromKey(f.qualityKey)?.let { if (strings.isArabic) it.shortLabelAr else it.shortLabelEn }
                                                val meta = listOfNotNull(
                                                    qLabel,
                                                    f.audioFormat.takeIf { it.isNotBlank() }?.uppercase(),
                                                    AudioUrlResolver.formatBytes(f.sizeBytes)
                                                ).joinToString(" • ")
                                                Text(meta, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                                            }
                                            Row {
                                                IconButton(onClick = {
                                                    val targetReciter = rOpt ?: EditionOption(
                                                        id = f.reciterEdition,
                                                        nameAr = rName,
                                                        nameEn = rName,
                                                        subtitle = "",
                                                        riwayah = "حفص عن عاصم",
                                                        sourceUrl = ""
                                                    )
                                                    pendingQualityRequest = PendingReciterDownloadRequest(
                                                        reciter = targetReciter,
                                                        surahNumbers = listOf(f.surahNumber),
                                                        forceRedownload = true,
                                                        titleAr = sLabel,
                                                        titleEn = sLabel,
                                                        subtitleAr = "$rName • إعادة تنزيل وتغيير الجودة",
                                                        subtitleEn = "$rName • Re-download / change quality",
                                                        estimatedDurationSec = AudioQualityResolver.estimateSurahDurationSec(sInfo?.numberOfAyahs ?: 30)
                                                    )
                                                }) {
                                                    Icon(Icons.Filled.Refresh, contentDescription = if (strings.isArabic) "إعادة تنزيل / تغيير الجودة" else "Re-download / change quality", tint = MaterialTheme.colorScheme.secondary)
                                                }
                                                IconButton(onClick = { viewModel.audioController.deleteDownloadedFile(f.key) }) {
                                                    Icon(Icons.Filled.Delete, contentDescription = "Delete", tint = MaterialTheme.colorScheme.error)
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
    }

    pendingQualityRequest?.let { req ->
        val sampleSurah = req.surahNumbers.firstOrNull() ?: 1
        val variants = remember(req.reciter, req.surahNumbers, req.estimatedDurationSec) {
            AudioQualityResolver.getAvailableVariantsForReciter(
                reciter = req.reciter,
                surahNumber = sampleSurah,
                estimatedDurationSec = req.estimatedDurationSec
            )
        }
        val dm = viewModel.audioController.downloadManager
        val qualityPolicy by viewModel.audioQualityPolicyFlow.collectAsStateWithLifecycle()
        AudioQualityPickerSheet(
            titleAr = req.titleAr,
            titleEn = req.titleEn,
            subtitleAr = req.subtitleAr,
            subtitleEn = req.subtitleEn,
            availableVariants = variants,
            settings = downloadSettings,
            policy = qualityPolicy,
            isOnline = dm.isOnlineNow(),
            isWifi = dm.isWifiConnected(),
            isArabic = strings.isArabic,
            onSaveDefaultQuality = { q ->
                viewModel.saveDownloadSettings(downloadSettings.copy(defaultQualityKey = q.key))
            },
            onDismiss = { pendingQualityRequest = null },
            onConfirm = { chosen ->
                val templateUrl = when {
                    req.surahNumbers.size == 1 -> chosen.url
                    chosen.quality == AudioQuality.LOW && req.reciter.lowQualityUrl.isNotBlank() -> req.reciter.lowQualityUrl
                    chosen.quality == AudioQuality.MEDIUM && req.reciter.mediumQualityUrl.isNotBlank() -> req.reciter.mediumQualityUrl
                    chosen.quality == AudioQuality.MEDIUM && chosen.url.contains("/audio-surah/64/") ->
                        "https://cdn.islamic.network/quran/audio-surah/64/${req.reciter.id}/{surah}.mp3"
                    chosen.quality == AudioQuality.HIGH && req.reciter.highQualityUrl.isNotBlank() -> req.reciter.highQualityUrl
                    else -> req.reciter.sourceUrl
                }
                dm.updateDownloadSettings(downloadSettings)
                if (req.surahNumbers.size == 114) {
                    dm.enqueueFullMushaf(
                        reciterEdition = req.reciter.id,
                        sourceUrlTemplate = templateUrl,
                        qualityKey = chosen.quality.key,
                        audioFormat = chosen.format.ext,
                        bitrateKbps = chosen.bitrateKbps
                    )
                    selectedTab = 1
                    viewModel.showToast(
                        if (strings.isArabic) "تمت إضافة المصحف كاملاً (${chosen.quality.shortLabelAr}) لقائمة التنزيل"
                        else "Full Mushaf (${chosen.quality.shortLabelEn}) queued"
                    )
                } else if (req.surahNumbers.size == 1) {
                    if (req.forceRedownload) {
                        viewModel.audioController.redownloadSurahOffline(
                            reciterEdition = req.reciter.id,
                            surahNumber = sampleSurah,
                            customSourceUrl = templateUrl,
                            qualityKey = chosen.quality.key,
                            audioFormat = chosen.format.ext,
                            bitrateKbps = chosen.bitrateKbps
                        )
                    } else {
                        viewModel.audioController.downloadSurahOffline(
                            reciterEdition = req.reciter.id,
                            surahNumber = sampleSurah,
                            customSourceUrl = templateUrl,
                            qualityKey = chosen.quality.key,
                            audioFormat = chosen.format.ext,
                            bitrateKbps = chosen.bitrateKbps
                        )
                    }
                    viewModel.showToast(
                        if (strings.isArabic) "بدأ تنزيل السورة بجودة ${chosen.quality.shortLabelAr}"
                        else "Downloading surah (${chosen.quality.shortLabelEn})"
                    )
                } else {
                    dm.enqueueBatch(
                        reciterEdition = req.reciter.id,
                        surahNumbers = req.surahNumbers,
                        sourceUrlTemplate = templateUrl,
                        forceRedownload = req.forceRedownload,
                        qualityKey = chosen.quality.key,
                        audioFormat = chosen.format.ext,
                        bitrateKbps = chosen.bitrateKbps
                    )
                    selectedSurahs.clear()
                    multiSelectMode = false
                    viewModel.showToast(
                        if (strings.isArabic) "تمت إضافة ${req.surahNumbers.size} سورة (${chosen.quality.shortLabelAr}) للتنزيل"
                        else "Queued ${req.surahNumbers.size} surahs (${chosen.quality.shortLabelEn})"
                    )
                }
                pendingQualityRequest = null
            }
        )
    }
}

@Composable
private fun ReciterCard(
    reciter: EditionOption,
    isArabic: Boolean,
    isSelected: Boolean,
    downloadedCount: Int,
    downloadedSize: Long,
    onSelect: () -> Unit,
    onDownloadFullMushaf: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (isSelected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f) else MaterialTheme.colorScheme.surfaceContainerLowest
        ),
        modifier = Modifier
            .fillMaxWidth()
            .border(
                width = if (isSelected) 1.5.dp else 1.dp,
                color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline.copy(alpha = 0.4f),
                shape = RoundedCornerShape(20.dp)
            )
            .clickable(onClick = onSelect)
            .testTag("reciter_card_${reciter.id}")
    ) {
        Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
            if (reciter.photoUrl.startsWith("https://", ignoreCase = true)) {
                AsyncImage(
                    model = reciter.photoUrl,
                    contentDescription = if (isArabic) reciter.nameAr else reciter.nameEn,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(54.dp)
                        .clip(CircleShape)
                        .border(1.5.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.65f), CircleShape)
                )
            } else {
                Box(
                    modifier = Modifier
                        .size(54.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primary)
                        .border(1.5.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.65f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = (if (isArabic) reciter.nameAr else reciter.nameEn).take(1),
                        color = MaterialTheme.colorScheme.onPrimary,
                        fontWeight = FontWeight.Bold,
                        style = MaterialTheme.typography.titleLarge
                    )
                }
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = if (isArabic) reciter.nameAr else reciter.nameEn,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (reciter.verified) {
                        Icon(Icons.Filled.Verified, contentDescription = "Verified", tint = MaterialTheme.colorScheme.secondary, modifier = Modifier.size(16.dp))
                    }
                }
                Text(
                    text = "${reciter.riwayah} • ${reciter.subtitle}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = if (downloadedCount > 0) {
                        "$downloadedCount/114 • ${AudioUrlResolver.formatBytes(downloadedSize)}"
                    } else reciter.licenseInfo,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            IconButton(onClick = onSelect) {
                Icon(
                    Icons.Filled.PlayArrow,
                    contentDescription = if (isArabic) "عرض وتشغيل السور" else "Browse & play surahs",
                    tint = MaterialTheme.colorScheme.primary
                )
            }
            IconButton(onClick = onDownloadFullMushaf) {
                Icon(
                    Icons.Filled.CloudDownload,
                    contentDescription = if (isArabic) "تنزيل المصحف كاملاً" else "Download full Mushaf",
                    tint = MaterialTheme.colorScheme.secondary
                )
            }
        }
    }
}
