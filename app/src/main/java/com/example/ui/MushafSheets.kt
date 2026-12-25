package com.example.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.OutlinedFlag
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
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
import com.example.data.AyahNoteEntity
import com.example.model.AuthenticEditions
import com.example.model.AyahDetail
import com.example.model.EditionOption
import com.example.model.MadinahMushafReference
import com.example.model.MushafFontOption
import com.example.model.MushafPaperTheme
import com.example.model.MushafReaderSettings
import com.example.model.PageTransitionSpeed
import com.example.model.TajweedHighlighter
import com.example.model.toArabicDigits

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MushafSettingsBottomSheet(
    viewModel: MainViewModel,
    settings: MushafReaderSettings,
    onDismiss: () -> Unit
) {
    val strings = appStrings()
    val isAr = strings.isArabic
    val profileUi by viewModel.profileState.collectAsStateWithLifecycle()
    val profile = (profileUi as? UiState.Success)?.data ?: viewModel.currentProfile()
    val metas by viewModel.quranSourceMetasFlow.collectAsStateWithLifecycle()
    val downloadedIds = remember(metas) { metas.map { it.editionId }.toSet() }
    val activeDownloadId by viewModel.mushafDownloadEditionId.collectAsStateWithLifecycle()
    val paper = settings.paperTheme

    var showLegend by remember { mutableStateOf(false) }

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 10.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                text = if (isAr) "تخصيص عرض المصحف الشريف" else "Mushaf Reading Settings",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )

            // 1. Paper Theme Picker
            Text(if (isAr) "خلفية القراءة" else "Reading Theme", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                MushafPaperTheme.entries.forEach { t ->
                    val selected = t.id == settings.paperThemeId
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = t.pageBackground,
                        modifier = Modifier
                            .weight(1f)
                            .border(
                                width = if (selected) 2.5.dp else 1.dp,
                                color = if (selected) MaterialTheme.colorScheme.primary else t.frameOuter.copy(alpha = 0.6f),
                                shape = RoundedCornerShape(12.dp)
                            )
                            .clickable { viewModel.updateMushafSettings { it.copy(paperThemeId = t.id) } }
                            .testTag("mushaf_theme_${t.id}")
                    ) {
                        Column(
                            modifier = Modifier.padding(vertical = 10.dp, horizontal = 4.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(18.dp)
                                    .clip(CircleShape)
                                    .background(t.frameOuter)
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = if (isAr) t.labelAr else t.labelEn,
                                style = MaterialTheme.typography.labelSmall,
                                color = t.textColor,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                maxLines = 1
                            )
                        }
                    }
                }
            }

            // 2. Approved Quran Font Picker
            Text(if (isAr) "الخط القرآني المعتمد" else "Approved Quran Font", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(MushafFontOption.entries) { fontOpt ->
                    val selected = fontOpt.id == settings.fontId
                    FilterChip(
                        selected = selected,
                        onClick = { viewModel.updateMushafSettings { it.copy(fontId = fontOpt.id) } },
                        label = {
                            Text(
                                text = if (isAr) fontOpt.labelAr else fontOpt.labelEn,
                                fontFamily = mushafFontFamily(fontOpt),
                                fontSize = 15.sp
                            )
                        },
                        modifier = Modifier.testTag("mushaf_font_${fontOpt.id}")
                    )
                }
            }

            // 3. Font Size, Line Height & Margin Sliders
            Text(
                "${strings.fontSizeLabel}: ${settings.fontSizeSp}sp",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold
            )
            Slider(
                value = settings.fontSizeSp.toFloat(),
                onValueChange = {
                    val v = it.toInt()
                    viewModel.updateMushafSettings { s -> s.copy(fontSizeSp = v) }
                    viewModel.updateFontSize(v)
                },
                valueRange = 18f..42f
            )

            Text(
                if (isAr) "تباعد الأسطر والآيات: ${"%.2f".format(settings.lineHeightMultiplier)}x"
                else "Line Spacing: ${"%.2f".format(settings.lineHeightMultiplier)}x",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold
            )
            Slider(
                value = settings.lineHeightMultiplier,
                onValueChange = { viewModel.updateMushafSettings { s -> s.copy(lineHeightMultiplier = it) } },
                valueRange = 1.55f..2.6f
            )

            Text(
                if (isAr) "هوامش الصفحة: ${settings.horizontalMarginDp}dp" else "Page Margins: ${settings.horizontalMarginDp}dp",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold
            )
            Slider(
                value = settings.horizontalMarginDp.toFloat(),
                onValueChange = { viewModel.updateMushafSettings { s -> s.copy(horizontalMarginDp = it.toInt()) } },
                valueRange = 6f..28f
            )

            // 4. Page Transition Speed
            Text(if (isAr) "سرعة الانتقال بين الصفحات" else "Page Flip Speed", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                PageTransitionSpeed.entries.forEach { spd ->
                    FilterChip(
                        selected = settings.transitionSpeedId == spd.id,
                        onClick = { viewModel.updateMushafSettings { it.copy(transitionSpeedId = spd.id) } },
                        label = { Text(if (isAr) spd.labelAr else spd.labelEn) }
                    )
                }
            }

            HorizontalDivider()

            // 5. Tajweed Colors & Keep Screen On
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(if (isAr) "ألوان أحكام التجويد" else "Tajweed Color Guide", fontWeight = FontWeight.SemiBold)
                    Text(
                        if (isAr) "تلوين الأحكام دون تغيير أي حرف من النص العثماني" else "Color rules without modifying Uthmani text",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Switch(
                    checked = settings.showTajweedColors,
                    onCheckedChange = { checked -> viewModel.updateMushafSettings { it.copy(showTajweedColors = checked) } },
                    modifier = Modifier.testTag("mushaf_tajweed_switch")
                )
            }
            TextButton(onClick = { showLegend = !showLegend }) {
                Text(
                    if (showLegend) (if (isAr) "إخفاء مفتاح التجويد والوقف" else "Hide Tajweed Legend")
                    else (if (isAr) "عرض مفتاح ألوان التجويد وعلامات الوقف" else "Show Tajweed & Waqf Legend")
                )
            }
            if (showLegend) {
                TajweedLegendCard(isDark = paper.isDark, isArabic = isAr)
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text(if (isAr) "إبقاء الشاشة مضاءة أثناء القراءة" else "Keep screen awake while reading", fontWeight = FontWeight.SemiBold)
                Switch(
                    checked = settings.keepScreenOn,
                    onCheckedChange = { checked -> viewModel.updateMushafSettings { it.copy(keepScreenOn = checked) } }
                )
            }

            HorizontalDivider()

            // 6. Preferred Tafsir & Offline Download
            Text(strings.tafsirLabel, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            AuthenticEditions.tafsirEditions.forEach { ed ->
                val isSelected = profile.selectedTafsirId == ed.id
                val isOffline = ed.id in downloadedIds
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = if (isSelected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerLow,
                    modifier = Modifier.fillMaxWidth().clickable { viewModel.updateTafsir(ed.id) }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(if (isAr) ed.nameAr else ed.nameEn, fontWeight = FontWeight.Medium)
                            Text(ed.subtitle, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        if (isOffline) {
                            Icon(Icons.Filled.CheckCircle, contentDescription = "Offline", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                        } else if (activeDownloadId == ed.id) {
                            CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                        } else {
                            IconButton(onClick = { viewModel.downloadQuranEditionPack(ed, "tafsir") }) {
                                Icon(Icons.Filled.Download, contentDescription = "Download offline")
                            }
                        }
                    }
                }
            }

            HorizontalDivider()

            // 7. Translation Editions
            Text(strings.translationLabel, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            AuthenticEditions.translationEditions.forEach { ed ->
                val isSelected = profile.selectedTranslationId == ed.id
                val isOffline = ed.id in downloadedIds
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = if (isSelected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerLow,
                    modifier = Modifier.fillMaxWidth().clickable { viewModel.updateTranslation(ed.id) }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(if (isAr) ed.nameAr else ed.nameEn, fontWeight = FontWeight.Medium)
                            Text(ed.licenseInfo, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        if (isOffline) {
                            Icon(Icons.Filled.CheckCircle, contentDescription = "Offline", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                        } else if (activeDownloadId == ed.id) {
                            CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                        } else {
                            IconButton(onClick = { viewModel.downloadQuranEditionPack(ed, "translation") }) {
                                Icon(Icons.Filled.Download, contentDescription = "Download offline")
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(22.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MushafAyahDetailSheet(
    viewModel: MainViewModel,
    ayah: AyahDetail,
    settings: MushafReaderSettings,
    existingNote: AyahNoteEntity?,
    isBookmarked: Boolean,
    onPlayAyah: () -> Unit,
    onOpenLoop: () -> Unit,
    onBookmark: () -> Unit,
    onCopy: () -> Unit,
    onShareText: () -> Unit,
    onShareImage: () -> Unit,
    onDismiss: () -> Unit
) {
    val strings = appStrings()
    val isAr = strings.isArabic
    val profileUi by viewModel.profileState.collectAsStateWithLifecycle()
    val profile = (profileUi as? UiState.Success)?.data ?: viewModel.currentProfile()

    var tafsirText by remember(ayah.globalNumber, profile.selectedTafsirId) { mutableStateOf(ayah.tafsirText) }
    var translationText by remember(ayah.globalNumber, profile.selectedTranslationId) { mutableStateOf(ayah.translationText) }
    var loadingCommentary by remember(ayah.globalNumber) { mutableStateOf(tafsirText.isBlank() || translationText.isBlank()) }

    var noteText by remember(ayah.globalNumber) { mutableStateOf(existingNote?.noteText.orEmpty()) }
    var isFav by remember(ayah.globalNumber, existingNote?.isFavorite) { mutableStateOf(existingNote?.isFavorite ?: false) }
    var needsReview by remember(ayah.globalNumber, existingNote?.needsReview) { mutableStateOf(existingNote?.needsReview ?: false) }

    val tafsirSource = remember(profile.selectedTafsirId) {
        AuthenticEditions.tafsirEditions.firstOrNull { it.id == profile.selectedTafsirId }
    }
    val transSource = remember(profile.selectedTranslationId) {
        AuthenticEditions.translationEditions.firstOrNull { it.id == profile.selectedTranslationId }
    }
    val waqfInfos = remember(ayah.textUthmani) { TajweedHighlighter.extractWaqfInfos(ayah.textUthmani) }

    LaunchedEffect(ayah.globalNumber, profile.selectedTafsirId, profile.selectedTranslationId) {
        if (tafsirText.isBlank() || translationText.isBlank()) {
            loadingCommentary = true
            val (t, tr) = viewModel.loadAyahCommentary(ayah)
            if (t.isNotBlank()) tafsirText = t
            if (tr.isNotBlank()) translationText = tr
            loadingCommentary = false
        }
    }

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 10.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(Modifier.weight(1f)) {
                    Text(
                        text = "${ayah.surahNameAr} • الآية ${ayah.numberInSurah.toArabicDigits()}",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = "${strings.juzLabel} ${ayah.juz} • ${strings.hizbLabel} ${MadinahMushafReference.hizbForPage(ayah.page)} • ${strings.pageLabel} ${ayah.page}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Row {
                    IconButton(onClick = {
                        isFav = !isFav
                        viewModel.saveAyahNote(ayah, noteText, isFav, needsReview)
                    }, modifier = Modifier.testTag("sheet_ayah_fav_btn")) {
                        Icon(
                            if (isFav) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                            contentDescription = "Favorite",
                            tint = if (isFav) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(onClick = {
                        needsReview = !needsReview
                        viewModel.saveAyahNote(ayah, noteText, isFav, needsReview)
                    }, modifier = Modifier.testTag("sheet_ayah_review_btn")) {
                        Icon(
                            if (needsReview) Icons.Filled.Flag else Icons.Filled.OutlinedFlag,
                            contentDescription = "Needs Review",
                            tint = if (needsReview) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(onClick = onBookmark) {
                        Icon(
                            if (isBookmarked) Icons.Filled.Bookmark else Icons.Filled.BookmarkBorder,
                            contentDescription = "Bookmark",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }

            Surface(
                shape = RoundedCornerShape(14.dp),
                color = settings.paperTheme.pageBackground,
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, settings.paperTheme.frameOuter.copy(alpha = 0.5f), RoundedCornerShape(14.dp))
            ) {
                Text(
                    text = TajweedHighlighter.buildAnnotated(ayah.textUthmani, settings.showTajweedColors, settings.paperTheme.isDark),
                    fontFamily = mushafFontFamily(settings.fontOption),
                    fontSize = 23.sp,
                    lineHeight = 42.sp,
                    textAlign = TextAlign.Start,
                    color = settings.paperTheme.textColor,
                    modifier = Modifier.padding(14.dp)
                )
            }

            // Quick Actions Row
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                item {
                    Button(onClick = onPlayAyah, contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)) {
                        Icon(Icons.Filled.PlayArrow, null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(if (isAr) "تلاوة" else "Play")
                    }
                }
                item {
                    OutlinedButton(onClick = onOpenLoop, contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)) {
                        Icon(Icons.Filled.Repeat, null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(if (isAr) "تكرار للحفظ" else "Hifz Loop")
                    }
                }
                item {
                    OutlinedButton(onClick = onCopy, contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)) {
                        Icon(Icons.Filled.ContentCopy, null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(if (isAr) "نسخ" else "Copy")
                    }
                }
                item {
                    OutlinedButton(onClick = onShareText, contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)) {
                        Icon(Icons.Filled.Share, null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(if (isAr) "مشاركة" else "Share")
                    }
                }
                item {
                    OutlinedButton(onClick = onShareImage, contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)) {
                        Icon(Icons.Filled.Image, null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(if (isAr) "بطاقة" else "Card")
                    }
                }
            }

            // Waqf Marks present in this ayah
            if (waqfInfos.isNotEmpty() && isAr) {
                Surface(shape = RoundedCornerShape(12.dp), color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f)) {
                    Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("علامات الوقف والابتداء في الآية", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                        waqfInfos.forEach { w ->
                            Text("• ${w.titleAr}: ${w.descAr}", style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
            }

            // Tafsir with source attribution
            Surface(shape = RoundedCornerShape(12.dp), color = MaterialTheme.colorScheme.surfaceContainerLow, modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = if (isAr) "التفسير — ${tafsirSource?.nameAr ?: profile.selectedTafsirId}"
                        else "Tafsir — ${tafsirSource?.nameEn ?: profile.selectedTafsirId}",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    if (loadingCommentary && tafsirText.isBlank()) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                    } else if (tafsirText.isNotBlank()) {
                        Text(tafsirText, style = MaterialTheme.typography.bodySmall, lineHeight = 23.sp)
                    } else {
                        Text(
                            if (isAr) "غير متوفر دون إنترنت حالياً — حمّل التفسير من إعدادات المصحف."
                            else "Unavailable offline — download this Tafsir in settings.",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    tafsirSource?.let {
                        Text(
                            text = if (isAr) "المصدر: ${it.subtitle} (${it.licenseInfo})" else "Source: ${it.subtitle} (${it.licenseInfo})",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            // Translation with source attribution
            if (translationText.isNotBlank()) {
                Surface(shape = RoundedCornerShape(12.dp), color = MaterialTheme.colorScheme.surfaceContainerLow, modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = if (isAr) "الترجمة — ${transSource?.nameAr ?: profile.selectedTranslationId}"
                            else "Translation — ${transSource?.nameEn ?: profile.selectedTranslationId}",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(translationText, style = MaterialTheme.typography.bodySmall, lineHeight = 21.sp)
                        transSource?.let {
                            Text(
                                text = "Source: ${it.licenseInfo}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            // Personal Note Editor
            OutlinedTextField(
                value = noteText,
                onValueChange = { noteText = it },
                label = { Text(if (isAr) "ملاحظتك الشخصية أو تدبرك على الآية" else "Personal reflection / note") },
                minLines = 2,
                maxLines = 4,
                modifier = Modifier.fillMaxWidth().testTag("ayah_note_input")
            )
            Button(
                onClick = {
                    viewModel.saveAyahNote(ayah, noteText, isFav, needsReview)
                },
                modifier = Modifier.fillMaxWidth().testTag("ayah_note_save_btn")
            ) {
                Text(if (isAr) "حفظ الملاحظة محلياً" else "Save Note Offline")
            }

            Spacer(Modifier.height(20.dp))
        }
    }
}

@Composable
fun MushafHifzLoopDialog(
    surahNameAr: String,
    ayahs: List<AyahDetail>,
    reciters: List<EditionOption>,
    selectedReciterId: String,
    initialFrom: Int,
    initialTo: Int,
    currentSpeed: Float,
    isLoopActive: Boolean,
    isArabic: Boolean,
    onStartLoop: (fromAyah: Int, toAyah: Int, repeatLimit: Int, reciterId: String, reciterName: String, speed: Float) -> Unit,
    onStopLoop: () -> Unit,
    onDismiss: () -> Unit
) {
    val maxAyah = ayahs.maxOfOrNull { it.numberInSurah } ?: 7
    var fromText by remember { mutableStateOf(initialFrom.coerceIn(1, maxAyah).toString()) }
    var toText by remember { mutableStateOf(initialTo.coerceIn(1, maxAyah).toString()) }
    var repeatLimit by remember { mutableIntStateOf(3) } // 0 = unlimited
    var reciterId by remember { mutableStateOf(selectedReciterId) }
    var speed by remember { mutableFloatStateOf(currentSpeed) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (isArabic) "تكرار الآيات للحفظ — $surahNameAr" else "Ayah Range Hifz Loop") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = fromText,
                        onValueChange = { fromText = it.filter(Char::isDigit).take(3) },
                        label = { Text(if (isArabic) "من آية" else "From") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = toText,
                        onValueChange = { toText = it.filter(Char::isDigit).take(3) },
                        label = { Text(if (isArabic) "إلى آية" else "To") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                Text(if (isArabic) "عدد مرات التكرار" else "Repeat Count", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(listOf(1, 3, 5, 7, 10, 0)) { rep ->
                        FilterChip(
                            selected = repeatLimit == rep,
                            onClick = { repeatLimit = rep },
                            label = { Text(if (rep == 0) "∞" else "${rep}x") }
                        )
                    }
                }
                Text(if (isArabic) "سرعة التلاوة" else "Recitation Speed", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(listOf(0.5f, 0.75f, 1.0f, 1.25f, 1.5f)) { spd ->
                        FilterChip(
                            selected = speed == spd,
                            onClick = { speed = spd },
                            label = { Text("${spd}x") }
                        )
                    }
                }
                Text(if (isArabic) "اختر القارئ" else "Reciter", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(reciters.take(10)) { r ->
                        FilterChip(
                            selected = reciterId == r.id,
                            onClick = { reciterId = r.id },
                            label = { Text(if (isArabic) r.nameAr else r.nameEn, maxLines = 1) }
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val f = (fromText.toIntOrNull() ?: 1).coerceIn(1, maxAyah)
                    val t = (toText.toIntOrNull() ?: f).coerceIn(1, maxAyah)
                    val rName = reciters.firstOrNull { it.id == reciterId }?.let { if (isArabic) it.nameAr else it.nameEn } ?: reciterId
                    onStartLoop(f, t, repeatLimit, reciterId, rName, speed)
                    onDismiss()
                },
                modifier = Modifier.testTag("start_hifz_loop_btn")
            ) {
                Icon(Icons.Filled.PlayArrow, null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text(if (isArabic) "بدء التكرار" else "Start Loop")
            }
        },
        dismissButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                if (isLoopActive) {
                    TextButton(onClick = { onStopLoop(); onDismiss() }, colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)) {
                        Icon(Icons.Filled.Stop, null, modifier = Modifier.size(16.dp))
                        Text(if (isArabic) "إيقاف" else "Stop")
                    }
                }
                TextButton(onClick = onDismiss) { Text(if (isArabic) "إلغاء" else "Cancel") }
            }
        }
    )
}

@Composable
fun MushafQuickJumpDialog(
    isArabic: Boolean,
    onJumpPage: (Int) -> Unit,
    onJumpJuz: (Int) -> Unit,
    onJumpHizb: (Int) -> Unit,
    onJumpSurah: (Int) -> Unit,
    onDismiss: () -> Unit
) {
    var pageText by remember { mutableStateOf("") }
    var juzText by remember { mutableStateOf("") }
    var hizbText by remember { mutableStateOf("") }
    var surahText by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (isArabic) "الانتقال السريع في المصحف" else "Quick Jump") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = pageText,
                    onValueChange = { pageText = it.filter(Char::isDigit).take(3) },
                    label = { Text(if (isArabic) "رقم الصفحة (١–٦٠٤)" else "Page (1–604)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true
                )
                OutlinedTextField(
                    value = juzText,
                    onValueChange = { juzText = it.filter(Char::isDigit).take(2) },
                    label = { Text(if (isArabic) "رقم الجزء (١–٣٠)" else "Juz (1–30)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true
                )
                OutlinedTextField(
                    value = hizbText,
                    onValueChange = { hizbText = it.filter(Char::isDigit).take(2) },
                    label = { Text(if (isArabic) "رقم الحزب (١–٦٠)" else "Hizb (1–60)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true
                )
                OutlinedTextField(
                    value = surahText,
                    onValueChange = { surahText = it.filter(Char::isDigit).take(3) },
                    label = { Text(if (isArabic) "رقم السورة (١–١١٤)" else "Surah (1–114)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true
                )
            }
        },
        confirmButton = {
            Button(onClick = {
                onDismiss()
                pageText.toIntOrNull()?.let { onJumpPage(it.coerceIn(1, 604)); return@Button }
                juzText.toIntOrNull()?.let { onJumpJuz(it.coerceIn(1, 30)); return@Button }
                hizbText.toIntOrNull()?.let { onJumpHizb(it.coerceIn(1, 60)); return@Button }
                surahText.toIntOrNull()?.let { onJumpSurah(it.coerceIn(1, 114)); return@Button }
            }) { Text(if (isArabic) "انتقال" else "Jump") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(if (isArabic) "إلغاء" else "Cancel") }
        }
    )
}
