package com.example.ui

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.speech.RecognizerIntent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.TravelExplore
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
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PrimaryScrollableTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.model.AyahDetail
import com.example.model.MadinahMushafReference
import com.example.model.SurahInfo
import com.example.model.toArabicDigits
import com.example.ui.theme.AmiriFontFamily
import com.example.ui.theme.Emerald900
import com.example.ui.theme.Emerald950
import com.example.ui.theme.Gold300
import com.example.ui.theme.QuranFontFamily
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QuranListScreen(viewModel: MainViewModel) {
    val strings = appStrings()
    val isAr = strings.isArabic
    val context = LocalContext.current
    val surahsUi by viewModel.surahsState.collectAsStateWithLifecycle()
    val bookmarksUi by viewModel.bookmarksState.collectAsStateWithLifecycle()
    val searchResultsUi by viewModel.searchResults.collectAsStateWithLifecycle()
    val profileUi by viewModel.profileState.collectAsStateWithLifecycle()
    val profile = (profileUi as? UiState.Success)?.data ?: viewModel.currentProfile()
    val mushafSettings by viewModel.mushafSettingsFlow.collectAsStateWithLifecycle()
    val masterAyahCount by viewModel.masterAyahCount.collectAsStateWithLifecycle()
    val sourceMetas by viewModel.quranSourceMetasFlow.collectAsStateWithLifecycle()
    val ayahNotes by viewModel.ayahNotesFlow.collectAsStateWithLifecycle()
    val lastReadingTs by viewModel.lastReadingTsMsFlow.collectAsStateWithLifecycle()
    val downloadEditionId by viewModel.mushafDownloadEditionId.collectAsStateWithLifecycle()
    val downloadProgress by viewModel.mushafDownloadProgress.collectAsStateWithLifecycle()
    val downloadStatus by viewModel.mushafDownloadStatus.collectAsStateWithLifecycle()

    val isFullQuranOffline = masterAyahCount >= MadinahMushafReference.EXPECTED_TOTAL_AYAHS
    val fullQuranMeta = remember(sourceMetas) {
        sourceMetas.firstOrNull { it.editionId == MadinahMushafReference.SOURCE_EDITION_ID }
    }
    val surahsList = (surahsUi as? UiState.Success)?.data.orEmpty()
    val lastSurahInfo = remember(surahsList, profile.lastSurah) {
        surahsList.firstOrNull { it.number == profile.lastSurah.toInt() }
    }

    var selectedTab by remember { mutableIntStateOf(0) }
    var savedFilter by remember { mutableIntStateOf(0) } // 0=Bookmarks, 1=Favorites, 2=Notes, 3=Review
    var searchQuery by remember { mutableStateOf("") }
    var showJumpDialog by remember { mutableStateOf(false) }

    val voiceResultLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        val spoken = result.data
            ?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
            ?.firstOrNull()
            ?.trim()
            .orEmpty()
        if (spoken.isNotBlank()) {
            searchQuery = spoken
            viewModel.searchQuranOfflineFallback(spoken)
        }
    }

    fun launchSystemVoiceSearch() {
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, if (isAr) "ar-SA" else "en-US")
            putExtra(
                RecognizerIntent.EXTRA_PROMPT,
                if (isAr) "انطق آية أو كلمة للبحث في القرآن..." else "Speak an ayah or keyword to search..."
            )
        }
        runCatching { voiceResultLauncher.launch(intent) }
            .onFailure {
                viewModel.showToast(
                    if (isAr) "التعرف الصوتي غير متوفر على هذا الجهاز"
                    else "Voice recognition is unavailable on this device"
                )
            }
    }

    val micPermLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) launchSystemVoiceSearch()
        else viewModel.showToast(
            if (isAr) "يلزم إذن الميكروفون للبحث الصوتي"
            else "Microphone permission is required for voice search"
        )
    }

    Column(modifier = Modifier.fillMaxSize()) {
        // Ornate seasonal header banner
        val seasonSpec = com.example.ui.theme.LocalSeasonalThemeSpec.current
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(136.dp)
                .padding(horizontal = 18.dp, vertical = 12.dp)
                .clip(RoundedCornerShape(26.dp))
        ) {
            Image(
                painter = painterResource(id = R.drawable.img_quran_header),
                contentDescription = stringResource(R.string.content_desc_quran_header),
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.horizontalGradient(
                            listOf(
                                seasonSpec.heroStartColor.copy(alpha = 0.84f),
                                seasonSpec.heroEndColor.copy(alpha = 0.66f)
                            )
                        )
                    )
            )
            SeasonMotifOverlay(
                motifStyle = seasonSpec.motifStyle,
                accentColor = seasonSpec.accentColor,
                animationStyle = seasonSpec.animationStyle,
                modifier = Modifier.fillMaxSize()
            )
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 20.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = if (isAr) "المصحف الشريف" else strings.navQuran,
                        fontFamily = AmiriFontFamily,
                        fontSize = 30.sp,
                        fontWeight = FontWeight.Bold,
                        color = seasonSpec.accentColor
                    )
                    Text(
                        text = if (isAr)
                            "١١٤ سورة • ٣٠ جزءاً • ٦٠ حزباً • ٦٠٤ صفحة"
                        else "114 Surahs • 30 Juz • 60 Hizb • 604 Pages",
                        style = MaterialTheme.typography.labelMedium,
                        color = Color.White.copy(alpha = 0.88f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Button(
                    onClick = { showJumpDialog = true },
                    shape = RoundedCornerShape(16.dp),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                    modifier = Modifier.testTag("jump_to_button")
                ) {
                    Icon(Icons.Filled.TravelExplore, null, modifier = Modifier.size(20.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(strings.jumpToTitle, style = MaterialTheme.typography.labelLarge)
                }
            }
        }

        // Resume Reading Reminder + Quick Full-Offline Quran Pack card
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            val lastSurahNum = profile.lastSurah.toInt().coerceIn(1, 114)
            val lastPageNum = profile.lastPage.toInt().coerceIn(1, MadinahMushafReference.EXPECTED_PAGES)
            val lastAyahNum = profile.lastAyah.toInt().coerceAtLeast(1)
            val lastTimeLabel = remember(lastReadingTs, isAr) {
                if (lastReadingTs <= 0L) ""
                else {
                    val fmt = SimpleDateFormat("dd MMM HH:mm", if (isAr) Locale("ar") else Locale.ENGLISH)
                    fmt.format(Date(lastReadingTs))
                }
            }
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f),
                modifier = Modifier
                    .weight(1.25f)
                    .clickable {
                        if (mushafSettings.preferredPageMode) {
                            viewModel.openMushafPage(lastPageNum)
                        } else {
                            viewModel.openSurah(lastSurahNum, scrollToAyah = lastAyahNum)
                        }
                    }
                    .testTag("resume_reading_card")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        Icons.Filled.MenuBook,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(22.dp)
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (isAr) "متابعة القراءة" else "Resume",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            maxLines = 1
                        )
                        Text(
                            text = if (isAr) {
                                val sn = lastSurahInfo?.nameAr ?: "سورة ${lastSurahNum.toArabicDigits()}"
                                "$sn • ص ${lastPageNum.toArabicDigits()}" + if (lastTimeLabel.isNotBlank()) " • $lastTimeLabel" else ""
                            } else {
                                val sn = lastSurahInfo?.nameEn ?: "Surah $lastSurahNum"
                                "$sn • p.$lastPageNum"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            val isDownloadingFull = downloadEditionId == MadinahMushafReference.SOURCE_EDITION_ID
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = if (isFullQuranOffline) MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.72f)
                else MaterialTheme.colorScheme.surfaceContainerHigh,
                modifier = Modifier
                    .weight(0.9f)
                    .clickable(enabled = !isDownloadingFull) {
                        if (isFullQuranOffline) viewModel.runQuranIntegrityAudit()
                        else viewModel.downloadFullOfflineQuranPack()
                    }
                    .testTag("offline_full_quran_btn")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (isDownloadingFull) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                    } else {
                        Icon(
                            if (isFullQuranOffline) Icons.Filled.Verified else Icons.Filled.CloudDownload,
                            contentDescription = null,
                            tint = if (isFullQuranOffline) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (isFullQuranOffline) (if (isAr) "موثق أوفلاين" else "Verified")
                            else if (isDownloadingFull) "${(downloadProgress * 100).toInt()}%"
                            else (if (isAr) "تحميل المصحف" else "Download"),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1
                        )
                        Text(
                            text = if (isFullQuranOffline) (if (isAr) "٦٬٢٣٦ آية" else "6,236 ayahs")
                            else (if (isAr) "للعمل بلا نت" else "Offline pack"),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }

        if (downloadEditionId == MadinahMushafReference.SOURCE_EDITION_ID) {
            Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp)) {
                LinearProgressIndicator(
                    progress = { downloadProgress.coerceIn(0f, 1f) },
                    modifier = Modifier.fillMaxWidth()
                )
                if (downloadStatus.isNotBlank()) {
                    Text(
                        text = downloadStatus,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        } else if (isFullQuranOffline && fullQuranMeta != null) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Icon(Icons.Filled.CloudDone, null, modifier = Modifier.size(13.dp), tint = MaterialTheme.colorScheme.primary)
                Text(
                    text = if (isAr)
                        "النص العثماني محفوظ ومفحوص SHA-256: ${fullQuranMeta.sha256.take(10)}…"
                    else "Uthmani text verified offline SHA-256: ${fullQuranMeta.sha256.take(10)}…",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        // Search input (searches all 6,236 ayahs offline when downloaded!)
        OutlinedTextField(
            value = searchQuery,
            onValueChange = {
                searchQuery = it
                if (it.isBlank()) viewModel.clearSearchResults()
            },
            placeholder = {
                Text(
                    if (isFullQuranOffline) {
                        if (isAr) "ابحث في السور أو ٦٬٢٣٦ آية بلا إنترنت..." else "Search surahs or 6,236 ayahs offline..."
                    } else strings.searchHint,
                    style = MaterialTheme.typography.bodyMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            },
            leadingIcon = { Icon(Icons.Filled.Search, null) },
            trailingIcon = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = {
                            if (ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO)
                                == PackageManager.PERMISSION_GRANTED
                            ) {
                                launchSystemVoiceSearch()
                            } else {
                                micPermLauncher.launch(Manifest.permission.RECORD_AUDIO)
                            }
                        },
                        modifier = Modifier.testTag("quran_voice_search_btn")
                    ) {
                        Icon(
                            Icons.Filled.Mic,
                            contentDescription = if (isAr) "البحث الصوتي" else "Voice Search",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                    if (searchQuery.isNotBlank()) {
                        IconButton(onClick = {
                            searchQuery = ""
                            viewModel.clearSearchResults()
                        }) { Icon(Icons.Filled.Close, contentDescription = strings.cancelBtn) }
                        TextButton(onClick = { viewModel.searchQuranOfflineFallback(searchQuery) }) {
                            Text(strings.searchQuranBtn, style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
            },
            singleLine = true,
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .testTag("quran_search_input")
        )

        Spacer(modifier = Modifier.height(8.dp))

        // If keyword search results are active, show them cleanly
        if (searchResultsUi != null) {
            when (val res = searchResultsUi) {
                is UiState.Loading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
                is UiState.Error -> Box(Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
                    Text(res.message, color = MaterialTheme.colorScheme.error)
                }
                is UiState.Success -> {
                    if (res.data.isEmpty()) {
                        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Text(strings.noResults)
                        }
                    } else {
                        LazyColumn(
                            contentPadding = PaddingValues(16.dp, 8.dp, 16.dp, 110.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            item {
                                Text(
                                    text = if (isAr)
                                        "عدد النتائج: ${res.data.size.toArabicDigits()}" + if (isFullQuranOffline) " (بحث محلي كامل)" else ""
                                    else "Found ${res.data.size} results" + if (isFullQuranOffline) " (full offline)" else "",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            items(res.data) { m ->
                                Card(
                                    shape = RoundedCornerShape(16.dp),
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            viewModel.openSurah(
                                                m.surahNumber,
                                                scrollToAyah = m.numberInSurah,
                                                openPageMode = mushafSettings.preferredPageMode
                                            )
                                        }
                                ) {
                                    Column(Modifier.padding(14.dp)) {
                                        Text(
                                            text = "${m.surahNameAr} (${m.surahNumber}:${m.numberInSurah})",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                        Spacer(Modifier.height(6.dp))
                                        Text(
                                            text = m.text,
                                            fontFamily = QuranFontFamily,
                                            fontSize = 20.sp,
                                            lineHeight = 36.sp
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
                null -> Unit
            }
            return@Column
        }

        // Scrollable tabs: Surahs | Juz | Hizb | Pages | Saved & Notes
        val tabs = listOf(
            strings.surahsTab,
            strings.juzTab,
            if (isAr) "الأحزاب" else "Hizb",
            strings.pagesTab,
            if (isAr) "المحفوظات" else "Saved"
        )
        PrimaryScrollableTabRow(selectedTabIndex = selectedTab, edgePadding = 12.dp) {
            tabs.forEachIndexed { idx, label ->
                Tab(
                    selected = selectedTab == idx,
                    onClick = { selectedTab = idx },
                    text = { Text(label, style = MaterialTheme.typography.labelLarge, maxLines = 1) },
                    modifier = Modifier.testTag("quran_tab_$idx")
                )
            }
        }

        when (selectedTab) {
            0 -> {
                when (val st = surahsUi) {
                    is UiState.Loading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator()
                    }
                    is UiState.Error -> Column(
                        Modifier.fillMaxSize().padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Text(st.message, color = MaterialTheme.colorScheme.error)
                        Spacer(Modifier.height(12.dp))
                        Button(onClick = { viewModel.loadSurahs() }) { Text(strings.retryBtn) }
                    }
                    is UiState.Success -> {
                        val filtered = remember(st.data, searchQuery) {
                            if (searchQuery.isBlank()) st.data
                            else st.data.filter {
                                it.nameAr.contains(searchQuery, ignoreCase = true) ||
                                    it.nameEn.contains(searchQuery, ignoreCase = true) ||
                                    it.number.toString() == searchQuery.trim()
                            }
                        }
                        LazyColumn(
                            contentPadding = PaddingValues(16.dp, 12.dp, 16.dp, 110.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            items(filtered, key = { it.number }) { surah ->
                                SurahRowCard(
                                    surah = surah,
                                    isArabic = isAr,
                                    meccanLabel = strings.meccan,
                                    medinanLabel = strings.medinan,
                                    ayahsLabel = strings.ayahsLabel,
                                    pageLabel = strings.pageLabel,
                                    startPage = MadinahMushafReference.startPageForSurah(surah.number),
                                    onOpen = {
                                        viewModel.openSurah(
                                            surah.number,
                                            openPageMode = mushafSettings.preferredPageMode,
                                            targetPage = MadinahMushafReference.startPageForSurah(surah.number)
                                        )
                                    },
                                    onPlay = {
                                        val reciterId = viewModel.currentProfile().selectedReciterId
                                        val reciterName = viewModel.allReciters().firstOrNull { it.id == reciterId }?.nameAr ?: reciterId
                                        viewModel.audioController.playSurah(surah.number, surah.nameAr, reciterId, reciterName)
                                    }
                                )
                            }
                        }
                    }
                }
            }
            1 -> {
                LazyVerticalGrid(
                    columns = GridCells.Adaptive(108.dp),
                    contentPadding = PaddingValues(16.dp, 16.dp, 16.dp, 110.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items((1..30).toList()) { juz ->
                        val startPage = MadinahMushafReference.startPageForJuz(juz)
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            modifier = Modifier
                                .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.6f), RoundedCornerShape(18.dp))
                                .clickable { viewModel.openJuz(juz) }
                                .testTag("juz_card_$juz")
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    text = if (isAr) juz.toArabicDigits() else juz.toString(),
                                    fontFamily = AmiriFontFamily,
                                    fontSize = 24.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Text("${strings.juzLabel} $juz", style = MaterialTheme.typography.labelMedium)
                                Text(
                                    "${strings.hizbLabel} ${(juz - 1) * 2 + 1}-${juz * 2} • ص $startPage",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }
            2 -> {
                LazyVerticalGrid(
                    columns = GridCells.Adaptive(96.dp),
                    contentPadding = PaddingValues(16.dp, 16.dp, 16.dp, 110.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items((1..60).toList()) { hizb ->
                        val startPage = MadinahMushafReference.startPageForHizb(hizb)
                        val juz = (hizb + 1) / 2
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            modifier = Modifier
                                .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f), RoundedCornerShape(14.dp))
                                .clickable { viewModel.openHizb(hizb) }
                                .testTag("hizb_card_$hizb")
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    text = if (isAr) hizb.toArabicDigits() else hizb.toString(),
                                    fontFamily = AmiriFontFamily,
                                    fontSize = 22.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    text = "${strings.hizbLabel} $hizb",
                                    style = MaterialTheme.typography.labelMedium,
                                    maxLines = 1
                                )
                                Text(
                                    text = if (isAr) "ج $juz • ص $startPage" else "J$juz • p.$startPage",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }
            3 -> {
                LazyVerticalGrid(
                    columns = GridCells.Adaptive(76.dp),
                    contentPadding = PaddingValues(16.dp, 16.dp, 16.dp, 110.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items((1..604).toList()) { page ->
                        val isLast = page == profile.lastPage.toInt()
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (isLast) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant,
                            modifier = Modifier
                                .border(
                                    width = if (isLast) 2.dp else 1.dp,
                                    color = if (isLast) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline.copy(alpha = 0.45f),
                                    shape = RoundedCornerShape(12.dp)
                                )
                                .clickable { viewModel.openMushafPage(page) }
                        ) {
                            Box(modifier = Modifier.padding(vertical = 12.dp), contentAlignment = Alignment.Center) {
                                Text(
                                    text = if (isAr) page.toArabicDigits() else page.toString(),
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isLast) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }
            }
            4 -> {
                val bookmarks = (bookmarksUi as? UiState.Success)?.data.orEmpty()
                val favorites = remember(ayahNotes) { ayahNotes.filter { it.isFavorite } }
                val notesOnly = remember(ayahNotes) { ayahNotes.filter { it.noteText.isNotBlank() } }
                val reviewOnly = remember(ayahNotes) { ayahNotes.filter { it.needsReview } }

                Column(modifier = Modifier.fillMaxSize()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        FilterChip(
                            selected = savedFilter == 0,
                            onClick = { savedFilter = 0 },
                            label = { Text(if (isAr) "فواصل (${bookmarks.size})" else "Marks (${bookmarks.size})", maxLines = 1) }
                        )
                        FilterChip(
                            selected = savedFilter == 1,
                            onClick = { savedFilter = 1 },
                            label = { Text(if (isAr) "مفضلة (${favorites.size})" else "Fav (${favorites.size})", maxLines = 1) }
                        )
                        FilterChip(
                            selected = savedFilter == 2,
                            onClick = { savedFilter = 2 },
                            label = { Text(if (isAr) "ملاحظات (${notesOnly.size})" else "Notes (${notesOnly.size})", maxLines = 1) }
                        )
                        FilterChip(
                            selected = savedFilter == 3,
                            onClick = { savedFilter = 3 },
                            label = { Text(if (isAr) "مراجعة (${reviewOnly.size})" else "Review (${reviewOnly.size})", maxLines = 1) }
                        )
                    }

                    when (savedFilter) {
                        0 -> {
                            if (bookmarks.isEmpty()) {
                                EmptySavedState(
                                    icon = Icons.Filled.Bookmark,
                                    message = strings.noBookmarks
                                )
                            } else {
                                LazyColumn(
                                    contentPadding = PaddingValues(16.dp, 4.dp, 16.dp, 110.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    items(bookmarks, key = { it.id }) { bm ->
                                        Card(
                                            shape = RoundedCornerShape(18.dp),
                                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clickable {
                                                    viewModel.openSurah(
                                                        bm.surahNumber.toInt(),
                                                        scrollToAyah = bm.ayahNumber.toInt(),
                                                        openPageMode = mushafSettings.preferredPageMode,
                                                        targetPage = bm.page.toInt().coerceIn(1, 604)
                                                    )
                                                }
                                        ) {
                                            Column(Modifier.padding(14.dp)) {
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.SpaceBetween,
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Text(
                                                        text = "${bm.surahNameAr} • الآية ${bm.ayahNumber} • ص ${bm.page}",
                                                        style = MaterialTheme.typography.labelLarge,
                                                        color = MaterialTheme.colorScheme.primary
                                                    )
                                                    IconButton(onClick = {
                                                        viewModel.toggleBookmark(
                                                            AyahDetail(
                                                                0, bm.ayahNumber.toInt(), bm.surahNumber.toInt(),
                                                                bm.surahNameAr, bm.surahNameEn, bm.ayahText,
                                                                "", "", bm.juz.toInt(), 1, bm.page.toInt()
                                                            )
                                                        )
                                                    }) {
                                                        Icon(Icons.Filled.Delete, contentDescription = strings.cancelBtn, tint = MaterialTheme.colorScheme.error)
                                                    }
                                                }
                                                Text(
                                                    text = bm.ayahText,
                                                    fontFamily = QuranFontFamily,
                                                    fontSize = 20.sp,
                                                    lineHeight = 36.sp,
                                                    maxLines = 3,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                        else -> {
                            val list = when (savedFilter) {
                                1 -> favorites
                                2 -> notesOnly
                                else -> reviewOnly
                            }
                            if (list.isEmpty()) {
                                EmptySavedState(
                                    icon = when (savedFilter) {
                                        1 -> Icons.Filled.Favorite
                                        2 -> Icons.Filled.EditNote
                                        else -> Icons.Filled.Flag
                                    },
                                    message = when (savedFilter) {
                                        1 -> if (isAr) "لم تُضف آيات إلى المفضلة بعد. اضغط على أي آية داخل المصحف لتمييزها." else "No favorite ayahs yet. Tap any ayah inside the Mushaf."
                                        2 -> if (isAr) "لا توجد ملاحظات شخصية بعد. اضغط على أي آية لتدوين خواطرك." else "No personal notes yet. Tap any ayah to add one."
                                        else -> if (isAr) "لا توجد آيات محددة للمراجعة حالياً." else "No ayahs currently flagged for review."
                                    }
                                )
                            } else {
                                LazyColumn(
                                    contentPadding = PaddingValues(16.dp, 4.dp, 16.dp, 110.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    items(list, key = { "${it.surahNumber}:${it.numberInSurah}" }) { note ->
                                        Card(
                                            shape = RoundedCornerShape(18.dp),
                                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clickable {
                                                    viewModel.openSurah(
                                                        note.surahNumber,
                                                        scrollToAyah = note.numberInSurah,
                                                        openPageMode = mushafSettings.preferredPageMode,
                                                        targetPage = note.page.coerceIn(1, 604)
                                                    )
                                                }
                                        ) {
                                            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.SpaceBetween,
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Text(
                                                        text = "${note.surahNameAr} • الآية ${note.numberInSurah} • ص ${note.page}",
                                                        style = MaterialTheme.typography.labelLarge,
                                                        color = MaterialTheme.colorScheme.primary
                                                    )
                                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                                        if (note.isFavorite) Icon(Icons.Filled.Favorite, null, modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.secondary)
                                                        if (note.needsReview) Icon(Icons.Filled.Flag, null, modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.error)
                                                        if (note.isFavorite || note.needsReview) {
                                                            Icon(Icons.Filled.CheckCircle, null, modifier = Modifier.size(14.dp), tint = MaterialTheme.colorScheme.primary)
                                                        }
                                                    }
                                                }
                                                Text(
                                                    text = note.ayahText,
                                                    fontFamily = QuranFontFamily,
                                                    fontSize = 19.sp,
                                                    lineHeight = 34.sp,
                                                    maxLines = 3,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                if (note.noteText.isNotBlank()) {
                                                    Surface(
                                                        shape = RoundedCornerShape(10.dp),
                                                        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f),
                                                        modifier = Modifier.fillMaxWidth()
                                                    ) {
                                                        Text(
                                                            text = note.noteText,
                                                            style = MaterialTheme.typography.bodySmall,
                                                            modifier = Modifier.padding(10.dp)
                                                        )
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
    }

    if (showJumpDialog) {
        MushafQuickJumpDialog(
            isArabic = isAr,
            onJumpPage = { viewModel.openMushafPage(it) },
            onJumpJuz = { viewModel.openJuz(it) },
            onJumpHizb = { viewModel.openHizb(it) },
            onJumpSurah = {
                viewModel.openSurah(
                    it,
                    openPageMode = mushafSettings.preferredPageMode,
                    targetPage = MadinahMushafReference.startPageForSurah(it)
                )
            },
            onDismiss = { showJumpDialog = false }
        )
    }
}

@Composable
private fun EmptySavedState(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    message: String
) {
    Column(
        Modifier.fillMaxSize().padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(icon, null, tint = MaterialTheme.colorScheme.secondary, modifier = Modifier.size(48.dp))
        Spacer(Modifier.height(12.dp))
        Text(message, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun SurahRowCard(
    surah: SurahInfo,
    isArabic: Boolean,
    meccanLabel: String,
    medinanLabel: String,
    ayahsLabel: String,
    pageLabel: String,
    startPage: Int,
    onOpen: () -> Unit,
    onPlay: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.55f), RoundedCornerShape(18.dp))
            .clickable(onClick = onOpen)
            .testTag("surah_card_${surah.number}")
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.primaryContainer,
                modifier = Modifier.size(44.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        text = if (isArabic) surah.number.toArabicDigits() else surah.number.toString(),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (isArabic) surah.nameAr else surah.nameEn,
                    fontFamily = if (isArabic) AmiriFontFamily else null,
                    fontSize = 19.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "${if (surah.revelationType.equals("Meccan", true)) meccanLabel else medinanLabel} • ${surah.numberOfAyahs} $ayahsLabel • $pageLabel $startPage",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (!isArabic) {
                Text(
                    text = surah.nameAr,
                    fontFamily = AmiriFontFamily,
                    fontSize = 18.sp,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(end = 6.dp)
                )
            }
            IconButton(onClick = onPlay, modifier = Modifier.testTag("play_surah_${surah.number}")) {
                Icon(Icons.Filled.PlayArrow, contentDescription = if (isArabic) "تشغيل السورة" else "Play Surah", tint = MaterialTheme.colorScheme.secondary)
            }
        }
    }
}
