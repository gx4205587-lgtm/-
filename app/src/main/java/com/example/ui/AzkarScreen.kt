package com.example.ui

import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.ShareHelper
import com.example.model.AzkarCategory
import com.example.model.AzkarData
import com.example.model.toArabicDigits
import com.example.ui.theme.AmiriFontFamily
import com.example.ui.theme.Emerald900
import com.example.ui.theme.Emerald950
import com.example.ui.theme.Gold300
import com.example.ui.theme.QuranFontFamily

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AzkarScreen(
    viewModel: MainViewModel,
    selectedCategoryInitial: AzkarCategory? = null
) {
    val strings = appStrings()
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val progressUi by viewModel.azkarProgressState.collectAsStateWithLifecycle()
    val progressMap = (progressUi as? UiState.Success)?.data.orEmpty()
    val profileUi by viewModel.profileState.collectAsStateWithLifecycle()
    val profile = (profileUi as? UiState.Success)?.data ?: viewModel.currentProfile()
    val savedShareThemeId by viewModel.shareThemeIdFlow.collectAsStateWithLifecycle()
    val favorites by viewModel.encyclopedia.azkarFavorites.collectAsStateWithLifecycle()
    val offlinePacks by viewModel.encyclopedia.offlinePacks.collectAsStateWithLifecycle()
    val favoriteIds = remember(favorites) { favorites.map { it.zikrId }.toSet() }
    val isAzkarOffline = remember(offlinePacks) { offlinePacks.any { it.packId == "azkar_full" } }

    var activeTab by remember { mutableIntStateOf(0) }
    var selectedCategory by remember { mutableStateOf(selectedCategoryInitial ?: AzkarCategory.MORNING) }
    var onlyFavorites by remember { mutableStateOf(false) }
    LaunchedEffect(selectedCategoryInitial) {
        if (selectedCategoryInitial != null) {
            selectedCategory = selectedCategoryInitial
            onlyFavorites = false
            activeTab = 0
        }
    }
    var zikrSearchQuery by remember { mutableStateOf("") }
    var sharingZikr by remember { mutableStateOf<com.example.model.ZikrItem?>(null) }

    var ttsReady by remember { mutableStateOf(false) }
    var speakingZikrId by remember { mutableStateOf<String?>(null) }
    val tts = remember(context) {
        var engine: TextToSpeech? = null
        engine = TextToSpeech(context.applicationContext) { status ->
            if (status == TextToSpeech.SUCCESS) {
                val res = engine?.setLanguage(java.util.Locale.forLanguageTag("ar"))
                ttsReady = res != TextToSpeech.LANG_MISSING_DATA && res != TextToSpeech.LANG_NOT_SUPPORTED
            } else {
                ttsReady = false
            }
        }
        engine.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
            override fun onStart(utteranceId: String?) {}
            override fun onDone(utteranceId: String?) { speakingZikrId = null }
            @Deprecated("Deprecated in Java")
            override fun onError(utteranceId: String?) { speakingZikrId = null }
        })
        engine
    }
    DisposableEffect(tts) {
        onDispose {
            runCatching {
                tts.stop()
                tts.shutdown()
            }
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        // Serene seasonal header banner
        val seasonSpec = com.example.ui.theme.LocalSeasonalThemeSpec.current
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(138.dp)
                .padding(horizontal = 18.dp, vertical = 12.dp)
                .clip(RoundedCornerShape(26.dp))
        ) {
            Image(
                painter = painterResource(id = R.drawable.img_azkar_sunrise),
                contentDescription = stringResource(R.string.content_desc_azkar_banner),
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.horizontalGradient(
                            listOf(
                                seasonSpec.heroStartColor.copy(alpha = 0.82f),
                                seasonSpec.heroEndColor.copy(alpha = 0.48f)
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
            Column(
                modifier = Modifier.align(Alignment.CenterStart).padding(horizontal = 24.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(strings.azkarTitle, fontFamily = AmiriFontFamily, fontSize = 30.sp, fontWeight = FontWeight.Bold, color = seasonSpec.accentColor)
                Text(
                    text = if (strings.isArabic) "أَلَا بِذِكْرِ اللَّهِ تَطْمَئِنُّ الْقُلُوبُ" else "Verily in the remembrance of Allah do hearts find rest",
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.White
                )
            }
        }

        PrimaryTabRow(selectedTabIndex = activeTab) {
            Tab(selected = activeTab == 0, onClick = { activeTab = 0 }, text = { Text(strings.navAzkar) }, modifier = Modifier.testTag("azkar_tab_list"))
            Tab(selected = activeTab == 1, onClick = { activeTab = 1 }, text = { Text(strings.tasbihTitle) }, modifier = Modifier.testTag("azkar_tab_tasbih"))
        }

        if (activeTab == 0) {
            val cats = listOf(
                AzkarCategory.MORNING to strings.catMorning,
                AzkarCategory.EVENING to strings.catEvening,
                AzkarCategory.AFTER_PRAYER to strings.catAfterPrayer,
                AzkarCategory.QURANIC_DUAS to strings.catQuranicDuas,
                AzkarCategory.FRIDAY to (if (strings.isArabic) "الجمعة" else "Friday"),
                AzkarCategory.RAMADAN to (if (strings.isArabic) "رمضان" else "Ramadan"),
                AzkarCategory.HAJJ_UMRAH to (if (strings.isArabic) "الحج والعمرة" else "Hajj & Umrah"),
                AzkarCategory.PROTECTION to (if (strings.isArabic) "التحصين والرقية" else "Protection"),
                AzkarCategory.TRAVEL to (if (strings.isArabic) "السفر" else "Travel"),
                AzkarCategory.SLEEP to strings.catSleep,
                AzkarCategory.WAKEUP to strings.catWakeup
            )
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                item {
                    FilterChip(
                        selected = onlyFavorites && zikrSearchQuery.isBlank(),
                        onClick = {
                            onlyFavorites = !onlyFavorites
                            zikrSearchQuery = ""
                        },
                        label = {
                            Text(
                                if (strings.isArabic) "المفضلة (${favoriteIds.size})"
                                else "Favorites (${favoriteIds.size})"
                            )
                        },
                        modifier = Modifier.testTag("azkar_cat_favorites")
                    )
                }
                items(cats) { (cat, label) ->
                    FilterChip(
                        selected = !onlyFavorites && selectedCategory == cat && zikrSearchQuery.isBlank(),
                        onClick = {
                            selectedCategory = cat
                            onlyFavorites = false
                            zikrSearchQuery = ""
                        },
                        label = { Text(label) },
                        modifier = Modifier.testTag("azkar_cat_${cat.id}")
                    )
                }
            }

            OutlinedTextField(
                value = zikrSearchQuery,
                onValueChange = { zikrSearchQuery = it },
                placeholder = { Text(if (strings.isArabic) "ابحث في جميع الأذكار والأدعية..." else "Search all Azkar & Duas...") },
                leadingIcon = { Icon(Icons.Filled.Search, null) },
                trailingIcon = {
                    if (zikrSearchQuery.isNotBlank()) {
                        IconButton(onClick = { zikrSearchQuery = "" }) {
                            Icon(Icons.Filled.Close, contentDescription = strings.cancelBtn)
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp)
                    .testTag("azkar_search_input")
            )

            val itemsList = remember(selectedCategory, zikrSearchQuery, onlyFavorites, favoriteIds) {
                when {
                    zikrSearchQuery.isNotBlank() -> {
                        val norm = com.example.model.ArabicTextNormalizer.normalize(zikrSearchQuery)
                        AzkarData.items.filter {
                            com.example.model.ArabicTextNormalizer.normalize(it.arabicText).contains(norm) ||
                                it.translationEn.contains(zikrSearchQuery, true) ||
                                it.referenceAr.contains(zikrSearchQuery, true) ||
                                it.referenceEn.contains(zikrSearchQuery, true)
                        }
                    }
                    onlyFavorites -> AzkarData.items.filter { it.id in favoriteIds }
                    else -> AzkarData.items.filter { it.category == selectedCategory }
                }
            }
            LazyColumn(
                contentPadding = PaddingValues(16.dp, 4.dp, 16.dp, 110.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = if (isAzkarOffline) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f)
                            else MaterialTheme.colorScheme.surfaceContainerLow
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(Modifier.weight(1f)) {
                                Text(
                                    if (isAzkarOffline) (if (strings.isArabic) "حصن المسلم جاهز دون إنترنت" else "Hisn al-Muslim Available Offline")
                                    else (if (strings.isArabic) "تثبيت جميع الأذكار والصوت دون إنترنت" else "Save All Azkar Offline"),
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    if (strings.isArabic) "يدعم النطق الصوتي العربي غير المتصل عند توفر محرك TTS"
                                    else "Includes offline Arabic audio recitation via device TTS",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            if (isAzkarOffline) {
                                OutlinedButton(onClick = { viewModel.encyclopedia.removeOfflinePack("azkar_full") }) {
                                    Icon(Icons.Filled.CloudDone, null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text(if (strings.isArabic) "أوفلاين ✓" else "Offline ✓")
                                }
                            } else {
                                Button(
                                    onClick = {
                                        viewModel.encyclopedia.markOfflinePackDownloaded(
                                            packId = "azkar_full",
                                            kind = "azkar",
                                            titleAr = "حصن المسلم والأذكار اليومية",
                                            titleEn = "Hisn al-Muslim & Daily Azkar",
                                            itemCount = AzkarData.items.size,
                                            sizeBytes = 42_000L
                                        )
                                        viewModel.showToast(if (strings.isArabic) "تم تثبيت الأذكار دون إنترنت" else "Azkar pack saved offline")
                                    }
                                ) {
                                    Icon(Icons.Filled.Download, null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text(if (strings.isArabic) "تثبيت" else "Save")
                                }
                            }
                        }
                    }
                }
                items(itemsList, key = { it.id }) { zikr ->
                    val savedCount = progressMap[zikr.id]?.count?.toInt() ?: 0
                    val done = savedCount >= zikr.targetCount
                    val isFav = zikr.id in favoriteIds
                    val isSpeaking = speakingZikrId == zikr.id
                    Card(
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = if (done) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
                            else MaterialTheme.colorScheme.surfaceContainerLowest
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f), RoundedCornerShape(20.dp))
                    ) {
                        Column(Modifier.padding(16.dp)) {
                            Text(
                                text = zikr.arabicText,
                                fontFamily = QuranFontFamily,
                                fontSize = 21.sp,
                                lineHeight = 38.sp,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Spacer(Modifier.height(8.dp))
                            if (!strings.isArabic) {
                                Text(zikr.translationEn, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Spacer(Modifier.height(6.dp))
                            }
                            Text(
                                text = if (strings.isArabic) zikr.referenceAr else zikr.referenceEn,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Spacer(Modifier.height(12.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row {
                                    IconButton(
                                        onClick = {
                                            if (isSpeaking) {
                                                tts.stop()
                                                speakingZikrId = null
                                            } else if (ttsReady) {
                                                speakingZikrId = zikr.id
                                                tts.speak(zikr.arabicText, TextToSpeech.QUEUE_FLUSH, null, zikr.id)
                                            } else {
                                                viewModel.showToast(
                                                    if (strings.isArabic) "محرك النطق العربي غير مثبت على هذا الجهاز"
                                                    else "Arabic TTS engine unavailable on this device"
                                                )
                                            }
                                        },
                                        modifier = Modifier.testTag("zikr_audio_${zikr.id}")
                                    ) {
                                        Icon(
                                            if (isSpeaking) Icons.Filled.Stop else Icons.Filled.VolumeUp,
                                            contentDescription = if (isSpeaking) (if (strings.isArabic) "إيقاف الصوت" else "Stop audio")
                                            else (if (strings.isArabic) "استماع للذكر" else "Listen to Zikr"),
                                            tint = if (isSpeaking) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
                                        )
                                    }
                                    IconButton(
                                        onClick = {
                                            viewModel.encyclopedia.toggleAzkarFavorite(zikr.id, zikr.category.id) { savedNow ->
                                                viewModel.showToast(
                                                    if (savedNow) (if (strings.isArabic) "تمت الإضافة للمفضلة" else "Added to favorites")
                                                    else (if (strings.isArabic) "تمت الإزالة من المفضلة" else "Removed from favorites")
                                                )
                                            }
                                        },
                                        modifier = Modifier.testTag("zikr_fav_${zikr.id}")
                                    ) {
                                        Icon(
                                            if (isFav) Icons.Filled.Bookmark else Icons.Filled.BookmarkBorder,
                                            contentDescription = if (strings.isArabic) "حفظ في المفضلة" else "Favorite Zikr",
                                            tint = if (isFav) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    IconButton(onClick = { viewModel.resetZikr(zikr.id, zikr.category.id, zikr.targetCount) }) {
                                        Icon(Icons.Filled.Refresh, strings.reset)
                                    }
                                    IconButton(onClick = {
                                        ShareHelper.copyAyah(context, zikr.arabicText, zikr.referenceAr, 1)
                                        viewModel.showToast(strings.copiedToast)
                                    }) {
                                        Icon(Icons.Filled.ContentCopy, strings.copyBtn)
                                    }
                                    IconButton(
                                        onClick = { sharingZikr = zikr },
                                        modifier = Modifier.testTag("zikr_share_${zikr.id}")
                                    ) {
                                        Icon(Icons.Filled.Share, strings.shareImageBtn, tint = MaterialTheme.colorScheme.primary)
                                    }
                                }
                                Button(
                                    onClick = {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        viewModel.incrementZikr(zikr.id, zikr.category.id, zikr.targetCount)
                                    },
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier.testTag("zikr_btn_${zikr.id}")
                                ) {
                                    if (done) {
                                        Icon(Icons.Filled.CheckCircle, null, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text(strings.completed)
                                    } else {
                                        Text("${savedCount.toArabicDigits()} / ${zikr.targetCount.toArabicDigits()}", fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        } else {
            // Electronic Tasbih
            var phraseIdx by remember { mutableIntStateOf(0) }
            var sessionCount by remember { mutableIntStateOf(0) }
            var target by remember { mutableIntStateOf(33) }
            val progress = if (target > 0) (sessionCount.toFloat() / target.toFloat()).coerceIn(0f, 1f) else 0f
            val primaryColor = MaterialTheme.colorScheme.primary
            val goldColor = MaterialTheme.colorScheme.secondary
            val trackColor = MaterialTheme.colorScheme.outlineVariant

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 20.dp, vertical = 14.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(AzkarData.tasbihPhrases.indices.toList()) { idx ->
                        val (ar, en) = AzkarData.tasbihPhrases[idx]
                        FilterChip(
                            selected = phraseIdx == idx,
                            onClick = { phraseIdx = idx; sessionCount = 0 },
                            label = { Text(if (strings.isArabic) ar else en) }
                        )
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(33, 99, 100, 1000).forEach { t ->
                        FilterChip(
                            selected = target == t,
                            onClick = { target = t },
                            label = { Text("${strings.targetLabel} $t") }
                        )
                    }
                }

                Text(
                    text = AzkarData.tasbihPhrases[phraseIdx].first,
                    fontFamily = AmiriFontFamily,
                    fontSize = 30.sp,
                    fontWeight = FontWeight.Bold,
                    color = primaryColor,
                    textAlign = TextAlign.Center
                )

                // Large tactile radial counter button
                Box(
                    modifier = Modifier
                        .size(216.dp)
                        .clip(CircleShape)
                        .clickable {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            sessionCount = if (sessionCount + 1 > target) 1 else sessionCount + 1
                            viewModel.incrementTasbihTotal(1L)
                        }
                        .testTag("tasbih_tap_circle"),
                    contentAlignment = Alignment.Center
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        drawArc(trackColor, 0f, 360f, false, style = Stroke(14.dp.toPx(), cap = StrokeCap.Round))
                        drawArc(
                            brush = Brush.sweepGradient(listOf(primaryColor, goldColor, primaryColor)),
                            startAngle = -90f,
                            sweepAngle = progress * 360f,
                            useCenter = false,
                            style = Stroke(14.dp.toPx(), cap = StrokeCap.Round)
                        )
                    }
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primaryContainer,
                        modifier = Modifier.size(172.dp)
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Text(
                                text = sessionCount.toArabicDigits(),
                                fontSize = 54.sp,
                                fontWeight = FontWeight.Bold,
                                color = primaryColor
                            )
                            Text("/ $target", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onPrimaryContainer)
                        }
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(16.dp), verticalAlignment = Alignment.CenterVertically) {
                    Surface(shape = RoundedCornerShape(50), color = MaterialTheme.colorScheme.secondaryContainer) {
                        Text(
                            text = "${strings.totalCount}: ${profile.tasbihTotal}",
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    IconButton(onClick = { sessionCount = 0 }) {
                        Icon(Icons.Filled.Refresh, strings.reset)
                    }
                }
            }
        }
    }

    sharingZikr?.let { zikr ->
        ShareCardStudioDialog(
            mainText = zikr.arabicText,
            referenceText = if (strings.isArabic) zikr.referenceAr else zikr.referenceEn,
            subtitleText = if (strings.isArabic) "" else zikr.translationEn,
            isQuranAyah = false,
            initialTheme = com.example.model.ShareCardTheme.fromId(savedShareThemeId),
            onThemeSelected = { viewModel.saveShareTheme(it) },
            onDismiss = { sharingZikr = null }
        )
    }
}
