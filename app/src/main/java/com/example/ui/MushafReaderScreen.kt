package com.example.ui

import android.app.Activity
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.view.WindowManager
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerDefaults
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.CheckBox
import androidx.compose.material.icons.filled.CheckBoxOutlineBlank
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.FullscreenExit
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.NoteAlt
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.TravelExplore
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.AyahNoteEntity
import com.example.data.ShareHelper
import com.example.model.AyahDetail
import com.example.model.MadinahMushafReference
import com.example.model.MushafPaperTheme
import com.example.model.MushafReaderSettings
import com.example.model.ShareCardTheme
import com.example.model.TajweedHighlighter
import com.example.model.toArabicDigits
import com.example.ui.theme.AmiriFontFamily
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MushafReaderScreen(viewModel: MainViewModel) {
    val strings = appStrings()
    val isAr = strings.isArabic
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val reader by viewModel.readerState.collectAsStateWithLifecycle()
    val settings by viewModel.mushafSettingsFlow.collectAsStateWithLifecycle()
    val profileUi by viewModel.profileState.collectAsStateWithLifecycle()
    val profile = (profileUi as? UiState.Success)?.data ?: viewModel.currentProfile()
    val bookmarksUi by viewModel.bookmarksState.collectAsStateWithLifecycle()
    val bookmarks = (bookmarksUi as? UiState.Success)?.data.orEmpty()
    val ayahNotes by viewModel.ayahNotesFlow.collectAsStateWithLifecycle()
    val notesByKey = remember(ayahNotes) { ayahNotes.associateBy { "${it.surahNumber}:${it.numberInSurah}" } }
    val audioState by viewModel.audioState.collectAsStateWithLifecycle()
    val savedShareThemeId by viewModel.shareThemeIdFlow.collectAsStateWithLifecycle()

    val paper = settings.paperTheme
    val fontFamily = mushafFontFamily(settings.fontOption)

    var fullScreen by remember { mutableStateOf(false) }
    var showSettingsSheet by remember { mutableStateOf(false) }
    var showJumpDialog by remember { mutableStateOf(false) }
    var showLoopDialog by remember { mutableStateOf(false) }
    var loopInitialFrom by remember { mutableStateOf(1) }
    var loopInitialTo by remember { mutableStateOf(5) }
    var showTafsirInline by remember { mutableStateOf(false) }
    var showTranslationInline by remember { mutableStateOf(false) }
    var expandedTafsirAyah by remember { mutableStateOf<Int?>(null) }
    var selectedAyahForSheet by remember { mutableStateOf<AyahDetail?>(null) }
    var sharingAyah by remember { mutableStateOf<AyahDetail?>(null) }

    // Multi-ayah selection mode (Verse List View)
    var multiSelectMode by remember { mutableStateOf(false) }
    val selectedGlobalIds = remember { mutableStateListOf<Int>() }

    // Keep screen awake while reading
    DisposableEffect(context, settings.keepScreenOn) {
        val window = (context as? Activity)?.window
        if (settings.keepScreenOn) {
            window?.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
        onDispose {
            window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
    }

    BackHandler {
        when {
            multiSelectMode -> {
                multiSelectMode = false
                selectedGlobalIds.clear()
            }
            fullScreen -> fullScreen = false
            else -> viewModel.closeReader()
        }
    }

    val listState = rememberLazyListState()
    LaunchedEffect(reader.targetAyahScroll, reader.ayahs.size) {
        val target = reader.targetAyahScroll
        if (target != null && reader.ayahs.isNotEmpty() && !reader.pageMode) {
            val idx = reader.ayahs.indexOfFirst { it.numberInSurah == target }
            if (idx >= 0) listState.animateScrollToItem(idx + 1)
        }
    }
    // Auto-scroll to currently playing ayah
    LaunchedEffect(audioState.surahNumber, audioState.ayahNumber, reader.pageMode) {
        val playingAyah = audioState.ayahNumber ?: return@LaunchedEffect
        if (!reader.pageMode && audioState.surahNumber == reader.surahNumber && reader.ayahs.isNotEmpty()) {
            val idx = reader.ayahs.indexOfFirst { it.numberInSurah == playingAyah }
            if (idx >= 0) listState.animateScrollToItem(idx + 1)
        }
    }

    fun copyMultipleSelected() {
        val picked = reader.ayahs.filter { it.globalNumber in selectedGlobalIds }.sortedBy { it.numberInSurah }
        if (picked.isEmpty()) return
        val first = picked.first()
        val last = picked.last()
        val rangeLabel = if (first.numberInSurah == last.numberInSurah) {
            "${first.surahNameAr} (${first.numberInSurah.toArabicDigits()})"
        } else {
            "${first.surahNameAr} (${first.numberInSurah.toArabicDigits()}–${last.numberInSurah.toArabicDigits()})"
        }
        val body = picked.joinToString(" ") { "${it.textUthmani} ﴿${it.numberInSurah.toArabicDigits()}﴾" }
        val formatted = "$body\n— $rangeLabel"
        val cb = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
        cb?.setPrimaryClip(ClipData.newPlainText("Quran", formatted))
        viewModel.showToast(if (isAr) "تم نسخ ${picked.size} آيات" else "Copied ${picked.size} ayahs")
        multiSelectMode = false
        selectedGlobalIds.clear()
    }

    fun shareMultipleSelected() {
        val picked = reader.ayahs.filter { it.globalNumber in selectedGlobalIds }.sortedBy { it.numberInSurah }
        if (picked.isEmpty()) return
        val first = picked.first()
        val last = picked.last()
        val body = picked.joinToString(" ") { "${it.textUthmani} ﴿${it.numberInSurah.toArabicDigits()}﴾" }
        val text = "$body\n\n— ${first.surahNameAr} (${first.numberInSurah}–${last.numberInSurah})\nنور الهجرين • Noor Al-Hijrain"
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, text)
        }
        context.startActivity(Intent.createChooser(intent, if (isAr) "مشاركة الآيات" else "Share Ayahs"))
    }

    val topChromeBg = if (paper.isDark) paper.pageBackground else MaterialTheme.colorScheme.surface
    val topChromeFg = if (paper.isDark) paper.textColor else MaterialTheme.colorScheme.onSurface

    Scaffold(
        modifier = Modifier
            .fillMaxSize()
            .background(paper.pageBackground)
            .safeDrawingPadding(),
        containerColor = paper.pageBackground,
        topBar = {
            AnimatedVisibility(visible = !fullScreen, enter = fadeIn() + slideInVertically(), exit = fadeOut() + slideOutVertically()) {
                val seasonSpec = com.example.ui.theme.LocalSeasonalThemeSpec.current
                Column {
                TopAppBar(
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = topChromeBg,
                        titleContentColor = topChromeFg,
                        navigationIconContentColor = topChromeFg,
                        actionIconContentColor = topChromeFg
                    ),
                    title = {
                        Column(
                            modifier = Modifier.clickable { showJumpDialog = true }
                        ) {
                            Text(
                                text = if (reader.pageMode) {
                                    "${strings.pageLabel} ${reader.currentPage.toArabicDigits()} • ${reader.surahNameAr}"
                                } else reader.surahNameAr,
                                fontFamily = AmiriFontFamily,
                                fontSize = 19.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            val juzNum = MadinahMushafReference.juzForPage(reader.currentPage)
                            val hizbNum = MadinahMushafReference.hizbForPage(reader.currentPage)
                            Text(
                                text = "${strings.juzLabel} ${juzNum.toArabicDigits()} • ${strings.hizbLabel} ${hizbNum.toArabicDigits()} • ${strings.pageLabel} ${reader.currentPage.toArabicDigits()}",
                                style = MaterialTheme.typography.labelSmall,
                                color = paper.secondaryText
                            )
                        }
                    },
                    navigationIcon = {
                        IconButton(onClick = { viewModel.closeReader() }, modifier = Modifier.testTag("reader_back_btn")) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = strings.closeBtn)
                        }
                    },
                    actions = {
                        IconButton(onClick = { showJumpDialog = true }, modifier = Modifier.testTag("reader_jump_btn")) {
                            Icon(Icons.Filled.TravelExplore, contentDescription = strings.jumpToTitle)
                        }
                        IconButton(onClick = { viewModel.toggleMemorizationMode() }, modifier = Modifier.testTag("reader_memorize_toggle")) {
                            Icon(
                                if (reader.memorizationMode) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                                contentDescription = strings.memorizationMode,
                                tint = if (reader.memorizationMode) paper.frameOuter else topChromeFg
                            )
                        }
                        IconButton(onClick = { viewModel.toggleReaderPageMode(!reader.pageMode) }, modifier = Modifier.testTag("reader_page_mode_toggle")) {
                            Icon(
                                Icons.Filled.MenuBook,
                                contentDescription = strings.mushafMode,
                                tint = if (reader.pageMode) paper.headerTint else topChromeFg
                            )
                        }
                        IconButton(onClick = { fullScreen = true }, modifier = Modifier.testTag("reader_fullscreen_btn")) {
                            Icon(Icons.Filled.Fullscreen, contentDescription = if (isAr) "ملء الشاشة" else "Fullscreen")
                        }
                        IconButton(onClick = { showSettingsSheet = true }, modifier = Modifier.testTag("reader_settings_btn")) {
                            Icon(Icons.Filled.Tune, contentDescription = strings.settingsTitle)
                        }
                    }
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(2.dp)
                        .background(seasonSpec.accentColor.copy(alpha = 0.72f))
                )
                }
            }
        }
    ) { padding ->
        Box(modifier = Modifier.fillMaxSize().padding(padding)) {
            Column(modifier = Modifier.fillMaxSize()) {
                // Active Hifz Range Loop Banner
                AnimatedVisibility(visible = audioState.rangeLoop.enabled && !fullScreen) {
                    val rl = audioState.rangeLoop
                    Surface(color = MaterialTheme.colorScheme.secondaryContainer, modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                Icon(Icons.Filled.Repeat, null, modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.onSecondaryContainer)
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = if (isAr) {
                                        val lim = if (rl.repeatLimit == 0) "∞" else rl.repeatLimit.toArabicDigits()
                                        "تكرار الآيات ${rl.fromAyah.toArabicDigits()}–${rl.toAyah.toArabicDigits()} • جولة ${rl.currentRepeat.toArabicDigits()}/$lim"
                                    } else {
                                        val lim = if (rl.repeatLimit == 0) "∞" else rl.repeatLimit.toString()
                                        "Looping ${rl.fromAyah}–${rl.toAyah} • ${rl.currentRepeat}/$lim"
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            IconButton(onClick = {
                                viewModel.audioController.stopAyahRangeLoop()
                                viewModel.audioController.dismiss()
                            }) {
                                Icon(Icons.Filled.Stop, contentDescription = "Stop loop", modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }

                // Multi-select Toolbar (Verse mode)
                AnimatedVisibility(visible = multiSelectMode && !reader.pageMode) {
                    Surface(color = MaterialTheme.colorScheme.primaryContainer, modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = if (isAr) "تم تحديد ${selectedGlobalIds.size} آية" else "${selectedGlobalIds.size} selected",
                                fontWeight = FontWeight.Bold,
                                style = MaterialTheme.typography.labelLarge
                            )
                            Row {
                                IconButton(onClick = { copyMultipleSelected() }) {
                                    Icon(Icons.Filled.ContentCopy, contentDescription = "Copy selected")
                                }
                                IconButton(onClick = { shareMultipleSelected() }) {
                                    Icon(Icons.Filled.Share, contentDescription = "Share selected")
                                }
                                IconButton(onClick = { multiSelectMode = false; selectedGlobalIds.clear() }) {
                                    Icon(Icons.Filled.Close, contentDescription = "Cancel selection")
                                }
                            }
                        }
                    }
                }

                if (reader.pageMode) {
                    // Authentic RTL Madinah Mushaf 604-Page HorizontalPager
                    val pagerState = rememberPagerState(
                        initialPage = (reader.currentPage - 1).coerceIn(0, MadinahMushafReference.EXPECTED_PAGES - 1),
                        pageCount = { MadinahMushafReference.EXPECTED_PAGES }
                    )

                    LaunchedEffect(reader.currentPage) {
                        val target = (reader.currentPage - 1).coerceIn(0, MadinahMushafReference.EXPECTED_PAGES - 1)
                        if (pagerState.currentPage != target) {
                            pagerState.animateScrollToPage(
                                target,
                                animationSpec = spring(stiffness = settings.transitionSpeed.stiffness)
                            )
                        }
                    }

                    LaunchedEffect(pagerState) {
                        snapshotFlow { pagerState.settledPage + 1 }
                            .distinctUntilChanged()
                            .collect { pageNum ->
                                val res = viewModel.loadPageForPager(pageNum)
                                val first = res.getOrNull()?.firstOrNull()
                                viewModel.setCurrentMushafPageOnly(
                                    page = pageNum,
                                    surahNumber = first?.surahNumber ?: 0,
                                    surahNameAr = first?.surahNameAr.orEmpty(),
                                    surahNameEn = first?.surahNameEn.orEmpty(),
                                    firstAyah = first?.numberInSurah ?: 1
                                )
                            }
                    }

                    HorizontalPager(
                        state = pagerState,
                        beyondViewportPageCount = 1,
                        flingBehavior = PagerDefaults.flingBehavior(
                            state = pagerState,
                            snapAnimationSpec = spring(stiffness = settings.transitionSpeed.stiffness)
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                    ) { pageIdx ->
                        val pageNum = pageIdx + 1
                        var pageAyahs by remember(pageNum) { mutableStateOf<List<AyahDetail>?>(null) }
                        var pageErr by remember(pageNum) { mutableStateOf<String?>(null) }

                        LaunchedEffect(pageNum) {
                            pageErr = null
                            viewModel.loadPageForPager(pageNum)
                                .onSuccess { pageAyahs = it }
                                .onFailure { pageErr = it.localizedMessage }
                        }

                        MadinahMushafPageContent(
                            pageNumber = pageNum,
                            ayahs = pageAyahs,
                            errorMessage = pageErr,
                            settings = settings,
                            paper = paper,
                            fontFamily = fontFamily,
                            isArabic = isAr,
                            memorizationMode = reader.memorizationMode,
                            revealedAyahs = reader.revealedAyahs,
                            playingGlobalAyah = audioState.globalAyahNumber,
                            notesByKey = notesByKey,
                            onTapFrame = { fullScreen = !fullScreen },
                            onRevealPageKey = { key -> viewModel.revealAyah(key) },
                            onAyahTap = { ayah -> selectedAyahForSheet = ayah },
                            onRetry = {
                                scope.launch {
                                    pageErr = null
                                    viewModel.loadPageForPager(pageNum)
                                        .onSuccess { pageAyahs = it }
                                        .onFailure { pageErr = it.localizedMessage }
                                }
                            }
                        )
                    }

                    // Bottom Page Navigation Bar (hidden in fullscreen)
                    AnimatedVisibility(visible = !fullScreen, enter = fadeIn(), exit = fadeOut()) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(topChromeBg)
                                .navigationBarsPadding()
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(1.dp)
                                    .background(paper.frameOuter.copy(alpha = 0.28f))
                            )
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 6.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                OutlinedButton(
                                    onClick = {
                                        val prev = (pagerState.currentPage).coerceAtLeast(1)
                                        scope.launch { pagerState.animateScrollToPage(prev - 1) }
                                    },
                                    enabled = pagerState.currentPage > 0,
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                                    modifier = Modifier.heightIn(min = 48.dp).testTag("reader_prev_page_btn")
                                ) {
                                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text(if (isAr) "السابقة" else "Prev", style = MaterialTheme.typography.labelMedium)
                                }
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = paper.ayahBadgeFill,
                                    modifier = Modifier
                                        .heightIn(min = 40.dp)
                                        .clickable { showJumpDialog = true }
                                        .testTag("reader_page_indicator_btn")
                                ) {
                                    Text(
                                        text = "${(pagerState.currentPage + 1).toArabicDigits()} / ٦٠٤",
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = paper.headerTint,
                                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
                                    )
                                }
                                OutlinedButton(
                                    onClick = {
                                        val next = (pagerState.currentPage + 2).coerceAtMost(MadinahMushafReference.EXPECTED_PAGES)
                                        scope.launch { pagerState.animateScrollToPage(next - 1) }
                                    },
                                    enabled = pagerState.currentPage < MadinahMushafReference.EXPECTED_PAGES - 1,
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                                    modifier = Modifier.heightIn(min = 48.dp).testTag("reader_next_page_btn")
                                ) {
                                    Text(if (isAr) "التالية" else "Next", style = MaterialTheme.typography.labelMedium)
                                    Spacer(Modifier.width(4.dp))
                                    Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, modifier = Modifier.size(16.dp))
                                }
                            }
                        }
                    }
                } else {
                    // Sequential Verse List Mode
                    when {
                        reader.isLoading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator(color = paper.headerTint)
                        }
                        reader.errorMessage != null -> Column(
                            Modifier.fillMaxSize().padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Text(reader.errorMessage ?: "", color = MaterialTheme.colorScheme.error, textAlign = TextAlign.Center)
                            Spacer(Modifier.height(12.dp))
                            Button(onClick = { viewModel.openSurah(reader.surahNumber) }) { Text(strings.retryBtn) }
                        }
                        else -> {
                            LazyColumn(
                                state = listState,
                                contentPadding = PaddingValues(
                                    horizontal = settings.horizontalMarginDp.dp,
                                    vertical = 10.dp
                                ),
                                verticalArrangement = Arrangement.spacedBy(12.dp),
                                modifier = Modifier.weight(1f).fillMaxWidth()
                            ) {
                                item {
                                    OrnamentalSurahBanner(reader.surahNameAr, reader.surahNumber, paper, isAr)
                                    if (reader.surahNumber != 1 && reader.surahNumber != 9) {
                                        Text(
                                            text = "بِسۡمِ ٱللَّهِ ٱلرَّحۡمَـٰنِ ٱلرَّحِیمِ",
                                            fontFamily = fontFamily,
                                            fontSize = 27.sp,
                                            color = paper.headerTint,
                                            textAlign = TextAlign.Center,
                                            modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp)
                                        )
                                    }
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        FilterChip(
                                            selected = showTafsirInline,
                                            onClick = { showTafsirInline = !showTafsirInline },
                                            label = { Text(strings.tafsirLabel, style = MaterialTheme.typography.labelSmall) }
                                        )
                                        FilterChip(
                                            selected = showTranslationInline,
                                            onClick = { showTranslationInline = !showTranslationInline },
                                            label = { Text(strings.translationLabel, style = MaterialTheme.typography.labelSmall) }
                                        )
                                        FilterChip(
                                            selected = settings.showTajweedColors,
                                            onClick = { viewModel.updateMushafSettings { it.copy(showTajweedColors = !it.showTajweedColors) } },
                                            label = { Text(if (isAr) "تجويد" else "Tajweed", style = MaterialTheme.typography.labelSmall) }
                                        )
                                        Spacer(Modifier.weight(1f))
                                        IconButton(onClick = {
                                            loopInitialFrom = 1
                                            loopInitialTo = reader.ayahs.size.coerceAtMost(5)
                                            showLoopDialog = true
                                        }) {
                                            Icon(Icons.Filled.Repeat, contentDescription = "Hifz loop", tint = paper.headerTint)
                                        }
                                        IconButton(onClick = {
                                            multiSelectMode = !multiSelectMode
                                            if (!multiSelectMode) selectedGlobalIds.clear()
                                        }) {
                                            Icon(
                                                if (multiSelectMode) Icons.Filled.CheckBox else Icons.Filled.CheckBoxOutlineBlank,
                                                contentDescription = "Multi-select",
                                                tint = paper.headerTint
                                            )
                                        }
                                    }
                                }

                                items(reader.ayahs, key = { it.globalNumber }) { ayah ->
                                    val isSaved = bookmarks.any { it.id == "s${ayah.surahNumber}_a${ayah.numberInSurah}" }
                                    val noteEntity = notesByKey["${ayah.surahNumber}:${ayah.numberInSurah}"]
                                    val isHidden = reader.memorizationMode && !reader.revealedAyahs.contains(ayah.numberInSurah)
                                    val isPlayingThis = audioState.isPlaying && audioState.globalAyahNumber == ayah.globalNumber
                                    val isSelectedMulti = ayah.globalNumber in selectedGlobalIds

                                    MushafVerseCard(
                                        ayah = ayah,
                                        settings = settings,
                                        paper = paper,
                                        fontFamily = fontFamily,
                                        isArabic = isAr,
                                        isBookmarked = isSaved,
                                        noteEntity = noteEntity,
                                        isHidden = isHidden,
                                        isPlaying = isPlayingThis,
                                        multiSelectMode = multiSelectMode,
                                        isSelectedMulti = isSelectedMulti,
                                        showTafsir = showTafsirInline || expandedTafsirAyah == ayah.numberInSurah,
                                        showTranslation = showTranslationInline,
                                        onReveal = { viewModel.revealAyah(ayah.numberInSurah) },
                                        onToggleMultiSelect = {
                                            if (isSelectedMulti) selectedGlobalIds.remove(ayah.globalNumber)
                                            else selectedGlobalIds.add(ayah.globalNumber)
                                        },
                                        onOpenSheet = { selectedAyahForSheet = ayah },
                                        onPlay = {
                                            val rId = profile.selectedReciterId
                                            val rName = viewModel.allReciters().firstOrNull { it.id == rId }?.nameAr ?: rId
                                            viewModel.audioController.playAyah(
                                                ayah.surahNumber, ayah.surahNameAr, ayah.numberInSurah,
                                                ayah.globalNumber, rId, rName
                                            )
                                        },
                                        onBookmark = { viewModel.toggleBookmark(ayah) },
                                        onToggleFav = { viewModel.toggleAyahFavorite(ayah) },
                                        onCopy = {
                                            ShareHelper.copyAyah(context, ayah.textUthmani, ayah.surahNameAr, ayah.numberInSurah)
                                            viewModel.showToast(strings.copiedToast)
                                        },
                                        onShareText = {
                                            ShareHelper.shareAyahText(context, ayah.textUthmani, ayah.surahNameAr, ayah.numberInSurah, ayah.translationText)
                                        },
                                        onShareImage = { sharingAyah = ayah }
                                    )
                                }
                                item { Spacer(Modifier.height(90.dp)) }
                            }
                        }
                    }
                }
            }

            // Floating exit-fullscreen button when immersive mode is active
            if (fullScreen) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = paper.frameOuter.copy(alpha = 0.85f),
                    shadowElevation = 4.dp,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(12.dp)
                        .clickable { fullScreen = false }
                        .testTag("reader_exit_fullscreen_btn")
                ) {
                    Icon(
                        Icons.Filled.FullscreenExit,
                        contentDescription = if (isAr) "إظهار القوائم" else "Exit fullscreen",
                        tint = paper.pageBackground,
                        modifier = Modifier.padding(10.dp).size(20.dp)
                    )
                }
            }
        }
    }

    // Bottom Sheets & Dialogs
    selectedAyahForSheet?.let { ayah ->
        val note = notesByKey["${ayah.surahNumber}:${ayah.numberInSurah}"]
        val isSaved = bookmarks.any { it.id == "s${ayah.surahNumber}_a${ayah.numberInSurah}" }
        MushafAyahDetailSheet(
            viewModel = viewModel,
            ayah = ayah,
            settings = settings,
            existingNote = note,
            isBookmarked = isSaved,
            onPlayAyah = {
                val rId = profile.selectedReciterId
                val rName = viewModel.allReciters().firstOrNull { it.id == rId }?.nameAr ?: rId
                viewModel.audioController.playAyah(
                    ayah.surahNumber, ayah.surahNameAr, ayah.numberInSurah, ayah.globalNumber, rId, rName
                )
            },
            onOpenLoop = {
                selectedAyahForSheet = null
                loopInitialFrom = ayah.numberInSurah
                loopInitialTo = (ayah.numberInSurah + 4).coerceAtMost(
                    MadinahMushafReference.SURAH_AYAH_COUNTS.getOrElse(ayah.surahNumber) { 7 }
                )
                showLoopDialog = true
            },
            onBookmark = { viewModel.toggleBookmark(ayah) },
            onCopy = {
                ShareHelper.copyAyah(context, ayah.textUthmani, ayah.surahNameAr, ayah.numberInSurah)
                viewModel.showToast(strings.copiedToast)
            },
            onShareText = {
                ShareHelper.shareAyahText(context, ayah.textUthmani, ayah.surahNameAr, ayah.numberInSurah, ayah.translationText)
            },
            onShareImage = {
                selectedAyahForSheet = null
                sharingAyah = ayah
            },
            onDismiss = { selectedAyahForSheet = null }
        )
    }

    sharingAyah?.let { ayah ->
        ShareCardStudioDialog(
            mainText = ayah.textUthmani,
            referenceText = "${ayah.surahNameAr} • الآية ${ayah.numberInSurah.toArabicDigits()}",
            subtitleText = ayah.translationText,
            isQuranAyah = true,
            initialTheme = ShareCardTheme.fromId(savedShareThemeId),
            onThemeSelected = { viewModel.saveShareTheme(it) },
            onDismiss = { sharingAyah = null }
        )
    }

    if (showSettingsSheet) {
        MushafSettingsBottomSheet(
            viewModel = viewModel,
            settings = settings,
            onDismiss = { showSettingsSheet = false }
        )
    }

    if (showJumpDialog) {
        MushafQuickJumpDialog(
            isArabic = isAr,
            onJumpPage = { viewModel.openMushafPage(it) },
            onJumpJuz = { viewModel.openJuz(it) },
            onJumpHizb = { viewModel.openHizb(it) },
            onJumpSurah = { viewModel.openSurah(it, openPageMode = reader.pageMode, targetPage = MadinahMushafReference.startPageForSurah(it)) },
            onDismiss = { showJumpDialog = false }
        )
    }

    if (showLoopDialog) {
        val loopSourceAyahs = if (reader.pageMode && reader.pageAyahs.isNotEmpty()) reader.pageAyahs else reader.ayahs
        MushafHifzLoopDialog(
            surahNameAr = reader.surahNameAr,
            ayahs = loopSourceAyahs,
            reciters = viewModel.allReciters(),
            selectedReciterId = profile.selectedReciterId,
            initialFrom = loopInitialFrom,
            initialTo = loopInitialTo,
            currentSpeed = audioState.playbackSpeed,
            isLoopActive = audioState.rangeLoop.enabled,
            isArabic = isAr,
            onStartLoop = { f, t, rep, rId, rName, spd ->
                viewModel.audioController.setPlaybackSpeed(spd)
                viewModel.audioController.playAyahRangeLoop(loopSourceAyahs, f, t, rep, rId, rName)
            },
            onStopLoop = { viewModel.audioController.stopAyahRangeLoop() },
            onDismiss = { showLoopDialog = false }
        )
    }
}

@Composable
private fun MadinahMushafPageContent(
    pageNumber: Int,
    ayahs: List<AyahDetail>?,
    errorMessage: String?,
    settings: MushafReaderSettings,
    paper: MushafPaperTheme,
    fontFamily: androidx.compose.ui.text.font.FontFamily,
    isArabic: Boolean,
    memorizationMode: Boolean,
    revealedAyahs: Set<Int>,
    playingGlobalAyah: Int?,
    notesByKey: Map<String, AyahNoteEntity>,
    onTapFrame: () -> Unit,
    onRevealPageKey: (Int) -> Unit,
    onAyahTap: (AyahDetail) -> Unit,
    onRetry: () -> Unit
) {
    val juzNum = ayahs?.firstOrNull()?.juz ?: MadinahMushafReference.juzForPage(pageNumber)
    val hizbNum = MadinahMushafReference.hizbForPage(pageNumber)
    val firstSurahName = ayahs?.firstOrNull()?.surahNameAr.orEmpty()

    OrnamentalMadinahFrame(
        paperTheme = paper,
        contentPadding = 16.dp,
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = settings.horizontalMarginDp.dp, vertical = 6.dp)
            .clickable(
                indication = null,
                interactionSource = remember { MutableInteractionSource() },
                onClick = onTapFrame
            )
    ) {
        when {
            errorMessage != null -> Column(
                modifier = Modifier.fillMaxSize(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Text(errorMessage, color = MaterialTheme.colorScheme.error, textAlign = TextAlign.Center)
                Spacer(Modifier.height(10.dp))
                Button(onClick = onRetry) { Text(if (isArabic) "إعادة المحاولة" else "Retry") }
            }
            ayahs == null -> Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = paper.headerTint)
            }
            else -> Column(modifier = Modifier.fillMaxSize()) {
                // Authentic Top Running Header
                Row(
                    modifier = Modifier.fillMaxWidth().padding(bottom = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (isArabic) "الجزء ${juzNum.toArabicDigits()} • الحزب ${hizbNum.toArabicDigits()}" else "Juz $juzNum • Hizb $hizbNum",
                        style = MaterialTheme.typography.labelSmall,
                        color = paper.secondaryText,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = firstSurahName,
                        fontFamily = AmiriFontFamily,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = paper.headerTint
                    )
                }
                HorizontalDivider(color = paper.frameOuter.copy(alpha = 0.4f))

                // Scrollable Page Body
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(vertical = 8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    val grouped = remember(ayahs) { ayahs.groupBy { it.surahNumber } }
                    grouped.forEach { (surahNo, list) ->
                        val first = list.first()
                        if (first.numberInSurah == 1) {
                            OrnamentalSurahBanner(first.surahNameAr, surahNo, paper, isArabic)
                            if (surahNo != 1 && surahNo != 9) {
                                Text(
                                    text = "بِسۡمِ ٱللَّهِ ٱلرَّحۡمَـٰنِ ٱلرَّحِیمِ",
                                    fontFamily = fontFamily,
                                    fontSize = (settings.fontSizeSp + 1).sp,
                                    color = paper.headerTint,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.padding(vertical = 6.dp)
                                )
                            }
                        }
                        val hideKey = pageNumber * 1000 + surahNo
                        if (memorizationMode && !revealedAyahs.contains(hideKey)) {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = paper.ayahBadgeFill,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 12.dp)
                                    .clickable { onRevealPageKey(hideKey) }
                            ) {
                                Text(
                                    text = if (isArabic) "اضغط لإظهار آيات هذه الصفحة للتسميع" else "Tap to reveal page ayahs",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = paper.headerTint,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.padding(24.dp)
                                )
                            }
                        } else {
                            // Continuous Madinah reading flow (character-exact with optional Tajweed colors)
                            val lineText = buildString {
                                list.forEachIndexed { idx, a ->
                                    val clean = MadinahMushafReference.stripBismillahPrefixIfNeeded(
                                        a.surahNumber, a.numberInSurah, a.textUthmani
                                    )
                                    if (idx > 0) append("  ")
                                    append(clean)
                                    append(" ﴿")
                                    append(a.numberInSurah.toArabicDigits())
                                    append("﴾")
                                    if (a.hasSajda) append(" ۩")
                                }
                            }
                            Text(
                                text = TajweedHighlighter.buildAnnotated(lineText, settings.showTajweedColors, paper.isDark),
                                fontFamily = fontFamily,
                                fontSize = settings.fontSizeSp.sp,
                                lineHeight = (settings.fontSizeSp * settings.lineHeightMultiplier).sp,
                                textAlign = TextAlign.Justify,
                                color = paper.textColor,
                                modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)
                            )

                            // Compact interactive ayah chip strip below the surah section for instant Tafsir/Audio/Notes
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = if (isArabic) "آيات:" else "Ayahs:",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = paper.secondaryText
                                )
                                androidx.compose.foundation.lazy.LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    items(list, key = { it.globalNumber }) { a ->
                                        val isPlaying = playingGlobalAyah == a.globalNumber
                                        val note = notesByKey["${a.surahNumber}:${a.numberInSurah}"]
                                        val marked = note?.isFavorite == true || note?.needsReview == true || !note?.noteText.isNullOrBlank()
                                        Surface(
                                            shape = RoundedCornerShape(8.dp),
                                            color = when {
                                                isPlaying -> paper.ayahHighlightBg
                                                marked -> paper.frameOuter.copy(alpha = 0.25f)
                                                else -> paper.ayahBadgeFill
                                            },
                                            modifier = Modifier
                                                .clickable { onAyahTap(a) }
                                                .testTag("page_ayah_chip_${a.surahNumber}_${a.numberInSurah}")
                                        ) {
                                            Text(
                                                text = a.numberInSurah.toArabicDigits() + (if (note?.isFavorite == true) " ★" else ""),
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = paper.headerTint,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                HorizontalDivider(color = paper.frameOuter.copy(alpha = 0.4f))
                Box(modifier = Modifier.fillMaxWidth().padding(top = 6.dp), contentAlignment = Alignment.Center) {
                    Text(
                        text = pageNumber.toArabicDigits(),
                        fontFamily = AmiriFontFamily,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = paper.headerTint
                    )
                }
            }
        }
    }
}

@Composable
private fun MushafVerseCard(
    ayah: AyahDetail,
    settings: MushafReaderSettings,
    paper: MushafPaperTheme,
    fontFamily: androidx.compose.ui.text.font.FontFamily,
    isArabic: Boolean,
    isBookmarked: Boolean,
    noteEntity: AyahNoteEntity?,
    isHidden: Boolean,
    isPlaying: Boolean,
    multiSelectMode: Boolean,
    isSelectedMulti: Boolean,
    showTafsir: Boolean,
    showTranslation: Boolean,
    onReveal: () -> Unit,
    onToggleMultiSelect: () -> Unit,
    onOpenSheet: () -> Unit,
    onPlay: () -> Unit,
    onBookmark: () -> Unit,
    onToggleFav: () -> Unit,
    onCopy: () -> Unit,
    onShareText: () -> Unit,
    onShareImage: () -> Unit
) {
    val bg = when {
        isPlaying || isSelectedMulti -> paper.ayahHighlightBg
        else -> paper.pageBackground
    }
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = bg),
        modifier = Modifier
            .fillMaxWidth()
            .border(
                width = if (isPlaying || isSelectedMulti) 1.8.dp else 1.dp,
                color = if (isPlaying || isSelectedMulti) paper.frameOuter else paper.frameInner.copy(alpha = 0.35f),
                shape = RoundedCornerShape(18.dp)
            )
            .clickable {
                if (multiSelectMode) onToggleMultiSelect() else onOpenSheet()
            }
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (multiSelectMode) {
                        Icon(
                            if (isSelectedMulti) Icons.Filled.CheckBox else Icons.Filled.CheckBoxOutlineBlank,
                            contentDescription = "Select",
                            tint = paper.headerTint
                        )
                    }
                    AyahRosetteBadge(ayah.numberInSurah, paper, isHighlighted = isPlaying)
                    Text(
                        text = "ص${ayah.page.toArabicDigits()} • ج${ayah.juz.toArabicDigits()}" + (if (ayah.hasSajda) " • ۩" else ""),
                        style = MaterialTheme.typography.labelSmall,
                        color = paper.secondaryText
                    )
                    if (noteEntity?.needsReview == true) {
                        Icon(Icons.Filled.Flag, contentDescription = "Needs review", tint = paper.frameOuter, modifier = Modifier.size(14.dp))
                    }
                    if (!noteEntity?.noteText.isNullOrBlank()) {
                        Icon(Icons.Filled.NoteAlt, contentDescription = "Has note", tint = paper.headerTint, modifier = Modifier.size(14.dp))
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onPlay) {
                        Icon(Icons.Filled.PlayArrow, contentDescription = "Play", tint = paper.headerTint, modifier = Modifier.size(20.dp))
                    }
                    IconButton(onClick = onToggleFav) {
                        Icon(
                            if (noteEntity?.isFavorite == true) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                            contentDescription = "Favorite",
                            tint = if (noteEntity?.isFavorite == true) MaterialTheme.colorScheme.error else paper.secondaryText,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    IconButton(onClick = onBookmark) {
                        Icon(
                            if (isBookmarked) Icons.Filled.Bookmark else Icons.Filled.BookmarkBorder,
                            contentDescription = "Bookmark",
                            tint = paper.frameOuter,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    IconButton(onClick = onCopy) {
                        Icon(Icons.Filled.ContentCopy, contentDescription = "Copy", tint = paper.secondaryText, modifier = Modifier.size(17.dp))
                    }
                    IconButton(onClick = onShareImage) {
                        Icon(Icons.Filled.Image, contentDescription = "Share card", tint = paper.headerTint, modifier = Modifier.size(17.dp))
                    }
                }
            }

            Spacer(Modifier.height(10.dp))
            if (isHidden) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = paper.ayahBadgeFill,
                    modifier = Modifier.fillMaxWidth().clickable(onClick = onReveal)
                ) {
                    Text(
                        text = if (isArabic) "اضغط لإظهار الآية للتسميع" else "Tap to reveal ayah",
                        style = MaterialTheme.typography.bodyMedium,
                        textAlign = TextAlign.Center,
                        color = paper.headerTint,
                        modifier = Modifier.padding(18.dp)
                    )
                }
            } else {
                val annotated = remember(ayah.textUthmani, settings.showTajweedColors, paper.isDark) {
                    TajweedHighlighter.buildAnnotated(ayah.textUthmani, settings.showTajweedColors, paper.isDark)
                }
                Text(
                    text = annotated,
                    fontFamily = fontFamily,
                    fontSize = settings.fontSizeSp.sp,
                    lineHeight = (settings.fontSizeSp * settings.lineHeightMultiplier).sp,
                    textAlign = TextAlign.Start,
                    color = paper.textColor,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            if (showTranslation && ayah.translationText.isNotBlank() && !isHidden) {
                Spacer(Modifier.height(8.dp))
                HorizontalDivider(color = paper.frameOuter.copy(alpha = 0.25f))
                Spacer(Modifier.height(6.dp))
                Text(
                    text = ayah.translationText,
                    style = MaterialTheme.typography.bodySmall,
                    color = paper.secondaryText,
                    lineHeight = 20.sp
                )
            }
            if (showTafsir && ayah.tafsirText.isNotBlank() && !isHidden) {
                Spacer(Modifier.height(8.dp))
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = paper.ayahBadgeFill.copy(alpha = 0.55f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = ayah.tafsirText,
                        style = MaterialTheme.typography.bodySmall,
                        color = paper.textColor,
                        lineHeight = 22.sp,
                        modifier = Modifier.padding(10.dp)
                    )
                }
            }
        }
    }
}
