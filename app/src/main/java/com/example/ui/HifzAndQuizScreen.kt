package com.example.ui

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.speech.RecognizerIntent
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Quiz
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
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
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PrimaryScrollableTabRow
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.TasmeeEvaluationResult
import com.example.data.TasmeeWordStatus
import com.example.model.HifzReviewItem
import com.example.model.HifzReviewScheduler
import com.example.model.ReviewQuality
import com.example.model.SurahInfo
import com.example.model.toArabicDigits
import com.example.model.AyahDetail
import com.example.ui.theme.AmiriFontFamily
import com.example.ui.theme.QuranFontFamily
import kotlinx.coroutines.launch

/**
 * Hifz Spaced-Repetition Assistant (#2) & Full Surah Memorization Quiz / Repetition (#3).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HifzAndQuizScreen(
    viewModel: MainViewModel,
    onBack: () -> Unit,
    onLaunchQuizForSurah: (Int) -> Unit
) {
    val strings = appStrings()
    val hifzItems by viewModel.hifzItemsFlow.collectAsStateWithLifecycle()
    val ayahNotes by viewModel.ayahNotesFlow.collectAsStateWithLifecycle()
    val reviewFlaggedAyahs = remember(ayahNotes) { ayahNotes.filter { it.needsReview } }
    val surahsUi by viewModel.surahsState.collectAsStateWithLifecycle()
    val surahs = (surahsUi as? UiState.Success)?.data.orEmpty()
    val quizResultsUi by viewModel.quizResultsState.collectAsStateWithLifecycle()
    val quizResults = (quizResultsUi as? UiState.Success)?.data.orEmpty()
    val activeCity by viewModel.activeCity.collectAsStateWithLifecycle()
    val todayDay = remember(activeCity.timeZoneId) {
        HifzReviewScheduler.currentEpochDay(timeZoneId = activeCity.timeZoneId)
    }

    LaunchedEffect(Unit) {
        viewModel.ensureStarterHifzItems()
    }

    BackHandler(onBack = onBack)

    var selectedTab by remember { mutableIntStateOf(0) }
    var repeatTarget by remember { mutableIntStateOf(5) }
    var repeatCount by remember { mutableIntStateOf(0) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        if (strings.isArabic) "الحفظ والمراجعة والاختبارات" else "Hifz, Review & Quizzes",
                        fontWeight = FontWeight.Bold
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("hifz_back_btn")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = strings.cancelBtn)
                    }
                }
            )
        }
    ) { padding ->
        Column(modifier = Modifier.fillMaxSize().padding(padding)) {
            PrimaryScrollableTabRow(selectedTabIndex = selectedTab, edgePadding = 12.dp) {
                Tab(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    text = { Text(if (strings.isArabic) "مراجعة اليوم" else "Due Review", maxLines = 1) },
                    modifier = Modifier.testTag("hifz_tab_review")
                )
                Tab(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    text = { Text(if (strings.isArabic) "التسميع والتحقق" else "Tasmee Check", maxLines = 1) },
                    modifier = Modifier.testTag("hifz_tab_tasmee")
                )
                Tab(
                    selected = selectedTab == 2,
                    onClick = { selectedTab = 2 },
                    text = { Text(if (strings.isArabic) "إضافة ورد" else "Add Wird", maxLines = 1) },
                    modifier = Modifier.testTag("hifz_tab_add")
                )
                Tab(
                    selected = selectedTab == 3,
                    onClick = { selectedTab = 3 },
                    text = { Text(if (strings.isArabic) "اختبار وتكرار" else "Quiz & Loop", maxLines = 1) },
                    modifier = Modifier.testTag("hifz_tab_quiz")
                )
            }

            when (selectedTab) {
                0 -> {
                    val due = remember(hifzItems, todayDay) { HifzReviewScheduler.dueItems(hifzItems, todayDay) }
                    val upcoming = remember(hifzItems, todayDay) { hifzItems.filter { it.nextReviewEpochDay > todayDay } }
                    LazyColumn(
                        contentPadding = PaddingValues(16.dp, 14.dp, 16.dp, 110.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        item {
                            Card(
                                shape = RoundedCornerShape(18.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(16.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(Modifier.weight(1f)) {
                                        Text(
                                            text = if (strings.isArabic) "نظام التكرار المتباعد (SM-2)" else "Spaced Repetition (SM-2)",
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = if (strings.isArabic)
                                                "المستحق اليوم: ${due.size} • إجمالي الأوراد: ${hifzItems.size}"
                                            else "Due today: ${due.size} • Total items: ${hifzItems.size}",
                                            style = MaterialTheme.typography.bodySmall
                                        )
                                    }
                                    Icon(Icons.Filled.School, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(30.dp))
                                }
                            }
                        }

                        if (due.isEmpty()) {
                            item {
                                Surface(
                                    shape = RoundedCornerShape(16.dp),
                                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        modifier = Modifier.padding(24.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally
                                    ) {
                                        Icon(Icons.Filled.CheckCircle, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(40.dp))
                                        Spacer(Modifier.height(8.dp))
                                        Text(
                                            text = if (strings.isArabic) "أحسنت! لا توجد أوراد مستحقة الآن" else "Well done! No items due today",
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }
                        } else {
                            items(due, key = { it.id }) { item ->
                                HifzItemCard(
                                    item = item,
                                    isDue = true,
                                    todayDay = todayDay,
                                    onOpenInMushaf = { viewModel.openSurah(item.surahNumber, scrollToAyah = item.ayahStart) },
                                    onReview = { q -> viewModel.reviewHifzItem(item.id, q) },
                                    onDelete = { viewModel.deleteHifzItem(item.id) }
                                )
                            }
                        }

                        if (reviewFlaggedAyahs.isNotEmpty()) {
                            item {
                                Text(
                                    text = if (strings.isArabic)
                                        "آيات محددة للمراجعة من المصحف (${reviewFlaggedAyahs.size.toArabicDigits()})"
                                    else "Ayahs Flagged for Review (${reviewFlaggedAyahs.size})",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.error,
                                    modifier = Modifier.padding(top = 6.dp)
                                )
                            }
                            items(reviewFlaggedAyahs, key = { "rev_${it.surahNumber}_${it.numberInSurah}" }) { note ->
                                Card(
                                    shape = RoundedCornerShape(16.dp),
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.25f)),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .border(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.45f), RoundedCornerShape(16.dp))
                                ) {
                                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                Icon(Icons.Filled.Flag, null, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(16.dp))
                                                Spacer(Modifier.width(6.dp))
                                                Text(
                                                    text = "${note.surahNameAr} • الآية ${note.numberInSurah.toArabicDigits()}",
                                                    style = MaterialTheme.typography.labelLarge,
                                                    fontWeight = FontWeight.Bold
                                                )
                                            }
                                            Row {
                                                IconButton(onClick = {
                                                    viewModel.openSurah(
                                                        note.surahNumber,
                                                        scrollToAyah = note.numberInSurah,
                                                        targetPage = note.page.coerceIn(1, 604)
                                                    )
                                                }) {
                                                    Icon(Icons.Filled.MenuBook, contentDescription = strings.navQuran, tint = MaterialTheme.colorScheme.primary)
                                                }
                                                IconButton(onClick = {
                                                    viewModel.toggleAyahNeedsReview(
                                                        AyahDetail(
                                                            globalNumber = 0,
                                                            numberInSurah = note.numberInSurah,
                                                            surahNumber = note.surahNumber,
                                                            surahNameAr = note.surahNameAr,
                                                            surahNameEn = note.surahNameEn,
                                                            textUthmani = note.ayahText,
                                                            tafsirText = "",
                                                            translationText = "",
                                                            juz = note.juz,
                                                            hizbQuarter = 1,
                                                            page = note.page
                                                        )
                                                    )
                                                }) {
                                                    Icon(Icons.Filled.CheckCircle, contentDescription = if (strings.isArabic) "إزالة العلامة" else "Mark Reviewed", tint = MaterialTheme.colorScheme.primary)
                                                }
                                            }
                                        }
                                        Text(
                                            text = note.ayahText,
                                            fontFamily = QuranFontFamily,
                                            fontSize = 18.sp,
                                            lineHeight = 34.sp,
                                            maxLines = 2
                                        )
                                        if (note.noteText.isNotBlank()) {
                                            Text(note.noteText, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                    }
                                }
                            }
                        }

                        if (upcoming.isNotEmpty()) {
                            item {
                                Text(
                                    text = if (strings.isArabic) "المراجعات القادمة" else "Upcoming Reviews",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(top = 6.dp)
                                )
                            }
                            items(upcoming, key = { it.id }) { item ->
                                HifzItemCard(
                                    item = item,
                                    isDue = false,
                                    todayDay = todayDay,
                                    onOpenInMushaf = { viewModel.openSurah(item.surahNumber, scrollToAyah = item.ayahStart) },
                                    onReview = { q -> viewModel.reviewHifzItem(item.id, q) },
                                    onDelete = { viewModel.deleteHifzItem(item.id) }
                                )
                            }
                        }
                    }
                }
                1 -> {
                    TasmeeVerificationTab(viewModel = viewModel, surahs = surahs)
                }

                2 -> {
                    var surahInput by remember { mutableStateOf("67") }
                    var startInput by remember { mutableStateOf("1") }
                    var endInput by remember { mutableStateOf("10") }
                    var noteInput by remember { mutableStateOf("") }
                    var filterText by remember { mutableStateOf("") }

                    val filteredSurahs = remember(surahs, filterText) {
                        if (filterText.isBlank()) surahs.take(30)
                        else surahs.filter {
                            it.nameAr.contains(filterText, true) ||
                                it.nameEn.contains(filterText, true) ||
                                it.number.toString() == filterText.trim()
                        }.take(30)
                    }

                    LazyColumn(
                        contentPadding = PaddingValues(16.dp, 14.dp, 16.dp, 110.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        item {
                            Card(
                                shape = RoundedCornerShape(18.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
                                modifier = Modifier.fillMaxWidth().border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f), RoundedCornerShape(18.dp))
                            ) {
                                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Text(
                                        if (strings.isArabic) "إضافة مقطع جديد للحفظ والمراجعة" else "Add New Hifz Range",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        OutlinedTextField(
                                            value = surahInput,
                                            onValueChange = { surahInput = it.filter(Char::isDigit).take(3) },
                                            label = { Text(if (strings.isArabic) "رقم السورة" else "Surah #") },
                                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                            singleLine = true,
                                            modifier = Modifier.weight(1f).testTag("hifz_surah_input")
                                        )
                                        OutlinedTextField(
                                            value = startInput,
                                            onValueChange = { startInput = it.filter(Char::isDigit).take(3) },
                                            label = { Text(if (strings.isArabic) "من آية" else "From") },
                                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                            singleLine = true,
                                            modifier = Modifier.weight(1f).testTag("hifz_start_input")
                                        )
                                        OutlinedTextField(
                                            value = endInput,
                                            onValueChange = { endInput = it.filter(Char::isDigit).take(3) },
                                            label = { Text(if (strings.isArabic) "إلى آية" else "To") },
                                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                            singleLine = true,
                                            modifier = Modifier.weight(1f).testTag("hifz_end_input")
                                        )
                                    }
                                    OutlinedTextField(
                                        value = noteInput,
                                        onValueChange = { noteInput = it },
                                        label = { Text(if (strings.isArabic) "ملاحظة (اختياري)" else "Note (optional)") },
                                        singleLine = true,
                                        modifier = Modifier.fillMaxWidth().testTag("hifz_note_input")
                                    )
                                    Button(
                                        onClick = {
                                            val sn = (surahInput.toIntOrNull() ?: 1).coerceIn(1, 114)
                                            val matched = surahs.firstOrNull { it.number == sn }
                                            val sA = (startInput.toIntOrNull() ?: 1).coerceAtLeast(1)
                                            val eA = (endInput.toIntOrNull() ?: sA).coerceAtLeast(sA)
                                            viewModel.addHifzItem(
                                                surahNumber = sn,
                                                surahNameAr = matched?.nameAr ?: "سورة $sn",
                                                surahNameEn = matched?.nameEn ?: "Surah $sn",
                                                ayahStart = sA,
                                                ayahEnd = if (matched != null) eA.coerceAtMost(matched.numberOfAyahs) else eA,
                                                note = noteInput
                                            )
                                            noteInput = ""
                                            selectedTab = 0
                                        },
                                        modifier = Modifier.fillMaxWidth().testTag("hifz_add_save_btn")
                                    ) {
                                        Icon(Icons.Filled.Add, null, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text(if (strings.isArabic) "حفظ في جدول المراجعة" else "Save to Review Queue")
                                    }
                                }
                            }
                        }

                        if (surahs.isNotEmpty()) {
                            item {
                                OutlinedTextField(
                                    value = filterText,
                                    onValueChange = { filterText = it },
                                    placeholder = { Text(if (strings.isArabic) "اختر سورة بسرعة..." else "Quick pick a surah...") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                            items(filteredSurahs, key = { it.number }) { s ->
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            surahInput = s.number.toString()
                                            startInput = "1"
                                            endInput = s.numberOfAyahs.coerceAtMost(10).toString()
                                        }
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = if (strings.isArabic) "${s.number}. ${s.nameAr}" else "${s.number}. ${s.nameEn}",
                                            fontFamily = if (strings.isArabic) AmiriFontFamily else null,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                        Text(
                                            text = "${s.numberOfAyahs} ${strings.ayahsLabel}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
                else -> {
                    var quizSearch by remember { mutableStateOf("") }
                    val quizSurahs = remember(surahs, quizSearch) {
                        val base = if (surahs.isEmpty()) emptyList() else surahs.filter { it.numberOfAyahs >= 4 }
                        if (quizSearch.isBlank()) base
                        else base.filter {
                            it.nameAr.contains(quizSearch, true) ||
                                it.nameEn.contains(quizSearch, true) ||
                                it.number.toString() == quizSearch.trim()
                        }
                    }
                    LazyColumn(
                        contentPadding = PaddingValues(16.dp, 14.dp, 16.dp, 110.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        // Repetition Counter Helper
                        item {
                            Card(
                                shape = RoundedCornerShape(18.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(Icons.Filled.Repeat, null, tint = MaterialTheme.colorScheme.onSecondaryContainer)
                                        Spacer(Modifier.width(8.dp))
                                        Text(
                                            if (strings.isArabic) "عداد تكرار الآيات للتثبيت" else "Ayah Repetition Counter",
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        listOf(3, 5, 7, 10, 20).forEach { target ->
                                            FilterChip(
                                                selected = repeatTarget == target,
                                                onClick = { repeatTarget = target; repeatCount = 0 },
                                                label = { Text("${target}x") }
                                            )
                                        }
                                    }
                                    LinearProgressIndicator(
                                        progress = { if (repeatTarget > 0) (repeatCount.toFloat() / repeatTarget).coerceIn(0f, 1f) else 0f },
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "${repeatCount.toArabicDigits()} / ${repeatTarget.toArabicDigits()}",
                                            style = MaterialTheme.typography.titleLarge,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            OutlinedButton(onClick = { repeatCount = 0 }) {
                                                Text(strings.reset)
                                            }
                                            Button(
                                                onClick = {
                                                    repeatCount = if (repeatCount >= repeatTarget) 1 else repeatCount + 1
                                                },
                                                modifier = Modifier.testTag("hifz_repeat_tap_btn")
                                            ) {
                                                Text(if (strings.isArabic) "تكرار +" else "Count +")
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        // Last Quiz Results Summary
                        if (quizResults.isNotEmpty()) {
                            item {
                                val last = quizResults.first()
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = if (strings.isArabic)
                                            "آخر اختبار: ${last.surahNameAr} (${last.score}/${last.totalQuestions}) • إجمالي الاختبارات: ${quizResults.size}"
                                        else "Last Quiz: ${last.surahNameAr} (${last.score}/${last.totalQuestions}) • Total: ${quizResults.size}",
                                        modifier = Modifier.padding(14.dp),
                                        style = MaterialTheme.typography.labelLarge
                                    )
                                }
                            }
                        }

                        item {
                            Text(
                                if (strings.isArabic) "اختر أي سورة للاختبار التفاعلي (٤ آيات فأكثر)" else "Pick Any Surah for Quiz (4+ Ayahs)",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        item {
                            OutlinedTextField(
                                value = quizSearch,
                                onValueChange = { quizSearch = it },
                                placeholder = { Text(if (strings.isArabic) "ابحث عن سورة للاختبار..." else "Search surah for quiz...") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth().testTag("quiz_surah_search_input")
                            )
                        }

                        if (quizSurahs.isEmpty()) {
                            // Quick built-in presets even before Surah list finishes loading
                            val presets = listOf(67 to "سُورَةُ المُلۡكِ", 36 to "سُورَةُ يسٓ", 18 to "سُورَةُ الكَهۡفِ", 112 to "سُورَةُ الإِخۡلَاصِ")
                            items(presets) { (num, name) ->
                                Button(
                                    onClick = { onLaunchQuizForSurah(num) },
                                    modifier = Modifier.fillMaxWidth().testTag("launch_quiz_surah_$num")
                                ) {
                                    Icon(Icons.Filled.Quiz, null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(8.dp))
                                    Text(name)
                                }
                            }
                        } else {
                            items(quizSurahs, key = { it.number }) { s ->
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { onLaunchQuizForSurah(s.number) }
                                        .testTag("launch_quiz_surah_${s.number}")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(14.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                            Icon(Icons.Filled.Quiz, null, tint = MaterialTheme.colorScheme.primary)
                                            Spacer(Modifier.width(10.dp))
                                            Text(
                                                text = if (strings.isArabic) "${s.number}. ${s.nameAr}" else "${s.number}. ${s.nameEn}",
                                                fontFamily = if (strings.isArabic) AmiriFontFamily else null,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                        Text(
                                            text = "${s.numberOfAyahs} ${strings.ayahsLabel}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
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

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TasmeeVerificationTab(
    viewModel: MainViewModel,
    surahs: List<SurahInfo>
) {
    val strings = appStrings()
    val isAr = strings.isArabic
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val sessions by viewModel.encyclopedia.tasmeeSessions.collectAsStateWithLifecycle()

    var selectedSurahNumber by remember { mutableIntStateOf(1) }
    var ayahStartInput by remember { mutableStateOf("1") }
    var ayahEndInput by remember { mutableStateOf("7") }
    var referenceAyahs by remember { mutableStateOf<List<AyahDetail>>(emptyList()) }
    var recitedInput by remember { mutableStateOf("") }
    var showReferenceHint by remember { mutableStateOf(false) }
    var isLoadingRef by remember { mutableStateOf(false) }
    var lastResult by remember { mutableStateOf<TasmeeEvaluationResult?>(null) }

    val selectedSurah = remember(surahs, selectedSurahNumber) {
        surahs.firstOrNull { it.number == selectedSurahNumber }
    }

    LaunchedEffect(selectedSurahNumber, ayahStartInput, ayahEndInput) {
        val sNum = selectedSurahNumber.coerceIn(1, 114)
        val aStart = ayahStartInput.toIntOrNull()?.coerceAtLeast(1) ?: 1
        val aEnd = ayahEndInput.toIntOrNull()?.coerceAtLeast(aStart) ?: aStart
        isLoadingRef = true
        referenceAyahs = viewModel.getSurahRangeReferenceText(sNum, aStart, aEnd)
        isLoadingRef = false
    }

    val speechLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { res ->
        if (res.resultCode == Activity.RESULT_OK) {
            val matches = res.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
            val best = matches?.firstOrNull().orEmpty()
            if (best.isNotBlank()) {
                recitedInput = if (recitedInput.isBlank()) best else "$recitedInput $best"
            }
        }
    }

    fun launchSpeechRecognizer() {
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, "ar-SA")
            putExtra(RecognizerIntent.EXTRA_PROMPT, if (isAr) "اتلُ الآيات المطلوبة بوضوح..." else "Recite the selected ayahs...")
        }
        runCatching { speechLauncher.launch(intent) }.onFailure {
            viewModel.showToast(
                if (isAr) "التعرف الصوتي غير متوفر على هذا الجهاز؛ يمكنك الكتابة يدوياً"
                else "Voice recognition unavailable; type your recitation below"
            )
        }
    }

    val micPermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) launchSpeechRecognizer()
        else viewModel.showToast(if (isAr) "يرجى السماح بصلاحية الميكروفون للتسميع الصوتي" else "Microphone permission required for voice Tasmee")
    }

    val presetSurahs = remember(surahs) {
        if (surahs.isNotEmpty()) listOf(1, 112, 113, 114, 103, 108, 67, 36).mapNotNull { num -> surahs.firstOrNull { it.number == num } }
        else listOf(
            SurahInfo(1, "سُورَةُ ٱلْفَاتِحَةِ", "Al-Fatihah", "The Opener", "Meccan", 7),
            SurahInfo(112, "سُورَةُ الإِخۡلَاصِ", "Al-Ikhlas", "The Sincerity", "Meccan", 4),
            SurahInfo(113, "سُورَةُ الفَلَقِ", "Al-Falaq", "The Daybreak", "Meccan", 5),
            SurahInfo(114, "سُورَةُ النَّاسِ", "An-Nas", "Mankind", "Meccan", 6)
        )
    }

    LazyColumn(
        contentPadding = PaddingValues(16.dp, 12.dp, 16.dp, 110.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.65f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Filled.RecordVoiceOver, null, tint = MaterialTheme.colorScheme.primary)
                        Text(
                            if (isAr) "تنبيه حول دقة التسميع الصوتي" else "Recitation Verification Note",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Text(
                        if (isAr) "يقارن النظام الكلمات المنطوقة أو المكتوبة بالرسم العثماني الموثق ويحدد مواضع الخطأ والنقص للمراجعة، ولا يغني التعرف الصوتي الآلي عن التلقي والمشافهة لدى معلم متقن في أحكام التجويد."
                        else "Compares spoken/typed Arabic words against verified Uthmani text and flags review items. Automated speech recognition has limitations with Tajweed and does not replace a certified teacher.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(presetSurahs, key = { it.number }) { s ->
                    FilterChip(
                        selected = selectedSurahNumber == s.number,
                        onClick = {
                            selectedSurahNumber = s.number
                            ayahStartInput = "1"
                            ayahEndInput = s.numberOfAyahs.coerceAtMost(7).toString()
                            lastResult = null
                        },
                        label = { Text(if (isAr) s.nameAr else s.nameEn) },
                        modifier = Modifier.testTag("tasmee_preset_${s.number}")
                    )
                }
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = selectedSurahNumber.toString(),
                    onValueChange = { txt ->
                        val v = txt.filter { it.isDigit() }.toIntOrNull()?.coerceIn(1, 114)
                        if (v != null) {
                            selectedSurahNumber = v
                            lastResult = null
                        }
                    },
                    label = { Text(if (isAr) "السورة (1-114)" else "Surah #") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.weight(1f).testTag("tasmee_surah_input")
                )
                OutlinedTextField(
                    value = ayahStartInput,
                    onValueChange = { ayahStartInput = it.filter { c -> c.isDigit() }.take(3) },
                    label = { Text(if (isAr) "من آية" else "From") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.weight(1f).testTag("tasmee_from_input")
                )
                OutlinedTextField(
                    value = ayahEndInput,
                    onValueChange = { ayahEndInput = it.filter { c -> c.isDigit() }.take(3) },
                    label = { Text(if (isAr) "إلى آية" else "To") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.weight(1f).testTag("tasmee_to_input")
                )
            }
        }

        item {
            val surahLabel = selectedSurah?.let { if (isAr) it.nameAr else it.nameEn }
                ?: (if (isAr) "سورة رقم $selectedSurahNumber" else "Surah #$selectedSurahNumber")
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "$surahLabel • ${referenceAyahs.size} ${strings.ayahsLabel}",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
                OutlinedButton(
                    onClick = { showReferenceHint = !showReferenceHint },
                    modifier = Modifier.testTag("tasmee_toggle_hint_btn")
                ) {
                    Icon(
                        if (showReferenceHint) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        if (showReferenceHint) (if (isAr) "إخفاء النص" else "Hide Text")
                        else (if (isAr) "كشف المساعدة" else "Peek Text")
                    )
                }
            }
            if (showReferenceHint && referenceAyahs.isNotEmpty()) {
                Card(
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                    modifier = Modifier.fillMaxWidth().padding(top = 6.dp)
                ) {
                    Text(
                        text = referenceAyahs.joinToString(" ۝ ") { "${it.textUthmani} (${it.numberInSurah.toArabicDigits()})" },
                        fontFamily = QuranFontFamily,
                        fontSize = 19.sp,
                        lineHeight = 34.sp,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }
        }

        item {
            OutlinedTextField(
                value = recitedInput,
                onValueChange = { recitedInput = it },
                label = {
                    Text(
                        if (isAr) "تلاوتك (بالميكروفون أو الكتابة من حفظك)"
                        else "Your Recitation (via Mic or typed from memory)"
                    )
                },
                minLines = 3,
                maxLines = 6,
                modifier = Modifier.fillMaxWidth().testTag("tasmee_recited_input")
            )
            Spacer(Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = {
                        val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
                            PackageManager.PERMISSION_GRANTED
                        if (granted) launchSpeechRecognizer()
                        else micPermLauncher.launch(Manifest.permission.RECORD_AUDIO)
                    },
                    modifier = Modifier.weight(1f).testTag("tasmee_mic_btn")
                ) {
                    Icon(Icons.Filled.Mic, null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(if (isAr) "تسميع بالصوت" else "Voice Input")
                }
                Button(
                    enabled = referenceAyahs.isNotEmpty() && !isLoadingRef,
                    onClick = {
                        val refText = referenceAyahs.joinToString(" ") { it.textUthmani }
                        val sNameAr = selectedSurah?.nameAr ?: "سورة $selectedSurahNumber"
                        val sNameEn = selectedSurah?.nameEn ?: "Surah $selectedSurahNumber"
                        val aStart = referenceAyahs.first().numberInSurah
                        val aEnd = referenceAyahs.last().numberInSurah
                        lastResult = viewModel.evaluateTasmeeAndRecord(
                            surahNumber = selectedSurahNumber,
                            surahNameAr = sNameAr,
                            surahNameEn = sNameEn,
                            ayahStart = aStart,
                            ayahEnd = aEnd,
                            referenceText = refText,
                            recitedText = recitedInput,
                            allowMinorNoise = true,
                            matchedAyahs = referenceAyahs
                        )
                        if (lastResult?.needsReview == true) {
                            viewModel.showToast(
                                if (isAr) "تم تحديد مواضع الخطأ وإضافتها لقائمة المراجعة"
                                else "Mistakes flagged for Hifz spaced-repetition review"
                            )
                        }
                    },
                    modifier = Modifier.weight(1f).testTag("tasmee_verify_btn")
                ) {
                    Text(if (isAr) "فحص التسميع" else "Verify Recitation")
                }
            }
        }

        lastResult?.let { res ->
            item {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = if (res.accuracyPercent >= 85) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
                        else MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.45f)
                    ),
                    modifier = Modifier.fillMaxWidth().testTag("tasmee_result_card")
                ) {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                if (isAr) "الدقة: ${res.accuracyPercent}%" else "Accuracy: ${res.accuracyPercent}%",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                if (isAr) "صحيح ${res.correctCount} • أخطاء ${res.substitutedCount} • نقص ${res.missedCount}"
                                else "OK ${res.correctCount} • Sub ${res.substitutedCount} • Missed ${res.missedCount}",
                                style = MaterialTheme.typography.labelSmall
                            )
                        }
                        if (!res.isValidInput) {
                            Text(
                                if (isAr) "لم يتم إدخال تلاوة للفحص." else "No recitation input provided.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.error
                            )
                        } else {
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                res.tokens.forEach { tok ->
                                    val (bg, fg, label) = when (tok.status) {
                                        TasmeeWordStatus.CORRECT -> Triple(
                                            Color(0xFF1B5E20).copy(alpha = 0.14f),
                                            Color(0xFF1B5E20),
                                            tok.expectedWord
                                        )
                                        TasmeeWordStatus.SUBSTITUTED -> Triple(
                                            Color(0xFFB71C1C).copy(alpha = 0.16f),
                                            Color(0xFFB71C1C),
                                            "${tok.spokenWord} ← ${tok.expectedWord}"
                                        )
                                        TasmeeWordStatus.MISSED -> Triple(
                                            Color(0xFFE65100).copy(alpha = 0.16f),
                                            Color(0xFFE65100),
                                            if (isAr) "[ناقص: ${tok.expectedWord}]" else "[Missed: ${tok.expectedWord}]"
                                        )
                                        TasmeeWordStatus.EXTRA -> Triple(
                                            Color(0xFF6A1B9A).copy(alpha = 0.14f),
                                            Color(0xFF6A1B9A),
                                            "+${tok.spokenWord}"
                                        )
                                    }
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = bg
                                    ) {
                                        Text(
                                            text = label,
                                            color = fg,
                                            fontWeight = FontWeight.SemiBold,
                                            fontSize = 14.sp,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                        )
                                    }
                                }
                            }
                            if (res.weakWords.isNotEmpty()) {
                                Text(
                                    if (isAr) "مواضع تحتاج تثبيتاً: ${res.weakWords.joinToString(" ، ")}"
                                    else "Words to review: ${res.weakWords.joinToString(", ")}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.error,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }
                }
            }
        }

        if (sessions.isNotEmpty()) {
            item {
                Text(
                    if (isAr) "سجل جلسات التسميع السابقة" else "Recent Tasmee Sessions",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
            }
            items(sessions.take(8), key = { it.id }) { s ->
                Card(
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(
                                "${s.surahNameAr} (${s.ayahStart}-${s.ayahEnd})",
                                fontWeight = FontWeight.Bold
                            )
                            if (s.weakWordsCsv.isNotBlank()) {
                                Text(
                                    if (isAr) "ملاحظات: ${s.weakWordsCsv}" else "Review: ${s.weakWordsCsv}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.error
                                )
                            }
                        }
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (s.accuracyPercent >= 85) MaterialTheme.colorScheme.primaryContainer
                            else MaterialTheme.colorScheme.errorContainer
                        ) {
                            Text(
                                "${s.accuracyPercent}%",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HifzItemCard(
    item: HifzReviewItem,
    isDue: Boolean,
    todayDay: Long,
    onOpenInMushaf: () -> Unit,
    onReview: (ReviewQuality) -> Unit,
    onDelete: () -> Unit
) {
    val strings = appStrings()
    val daysRemaining = (item.nextReviewEpochDay - todayDay).coerceAtLeast(0L)
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (isDue) MaterialTheme.colorScheme.surfaceContainerLowest
            else MaterialTheme.colorScheme.surfaceContainerLow
        ),
        modifier = Modifier
            .fillMaxWidth()
            .border(
                1.dp,
                if (isDue) MaterialTheme.colorScheme.primary.copy(alpha = 0.55f)
                else MaterialTheme.colorScheme.outlineVariant,
                RoundedCornerShape(18.dp)
            )
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(Modifier.weight(1f)) {
                    Text(
                        text = if (strings.isArabic) item.surahNameAr else item.surahNameEn,
                        fontFamily = if (strings.isArabic) AmiriFontFamily else null,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = if (strings.isArabic)
                            "الآيات ${item.ayahStart.toArabicDigits()} - ${item.ayahEnd.toArabicDigits()} • إتقان ${item.masteryLevel}/5"
                        else "Ayahs ${item.ayahStart}-${item.ayahEnd} • Mastery ${item.masteryLevel}/5",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                Row {
                    IconButton(onClick = onOpenInMushaf) {
                        Icon(Icons.Filled.MenuBook, contentDescription = strings.navQuran, tint = MaterialTheme.colorScheme.primary)
                    }
                    IconButton(onClick = onDelete) {
                        Icon(Icons.Filled.Delete, contentDescription = strings.cancelBtn, tint = MaterialTheme.colorScheme.error)
                    }
                }
            }
            LinearProgressIndicator(
                progress = { (item.masteryLevel / 5f).coerceIn(0f, 1f) },
                modifier = Modifier.fillMaxWidth()
            )
            if (item.note.isNotBlank()) {
                Text(item.note, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            if (isDue) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = { onReview(ReviewQuality.HARD) },
                        modifier = Modifier.weight(1f).testTag("hifz_hard_${item.id}"),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error)
                    ) {
                        Text(if (strings.isArabic) "صعب" else "Hard")
                    }
                    Button(
                        onClick = { onReview(ReviewQuality.GOOD) },
                        modifier = Modifier.weight(1f).testTag("hifz_good_${item.id}")
                    ) {
                        Text(if (strings.isArabic) "جيد" else "Good")
                    }
                    Button(
                        onClick = { onReview(ReviewQuality.EASY) },
                        modifier = Modifier.weight(1f).testTag("hifz_easy_${item.id}"),
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary)
                    ) {
                        Text(if (strings.isArabic) "متقن" else "Easy")
                    }
                }
            } else {
                Text(
                    text = if (strings.isArabic)
                        "المراجعة القادمة بعد ${daysRemaining.toInt().toArabicDigits()} يوم (عدد المراجعات: ${item.totalReviews})"
                    else "Next review in $daysRemaining day(s) (Reviews: ${item.totalReviews})",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
