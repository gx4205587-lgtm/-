package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.ShareCardCategory
import com.example.model.ArabicTextNormalizer
import com.example.model.AsmaAllahEntry
import com.example.model.IslamicLibraryData
import com.example.model.ProphetStory
import com.example.model.SeerahChapter
import com.example.model.ShareCardTheme
import com.example.model.TrustedBookItem
import com.example.model.toArabicDigits
import com.example.ui.theme.AmiriFontFamily

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun IslamicLibraryScreen(
    viewModel: MainViewModel,
    initialTab: Int = 0,
    onBack: () -> Unit
) {
    val strings = appStrings()
    val isAr = strings.isArabic
    val bookmarks by viewModel.encyclopedia.libraryBookmarks.collectAsStateWithLifecycle()
    val offlinePacks by viewModel.encyclopedia.offlinePacks.collectAsStateWithLifecycle()
    val cloudBooks by viewModel.encyclopedia.publishedBooks.collectAsStateWithLifecycle()
    val savedShareThemeId by viewModel.shareThemeIdFlow.collectAsStateWithLifecycle()

    val bookmarkedIds = remember(bookmarks) { bookmarks.map { it.itemId }.toSet() }
    val isLibraryOfflineSaved = remember(offlinePacks) { offlinePacks.any { it.packId == "library_core" } }

    var activeTab by remember(initialTab) { mutableIntStateOf(initialTab.coerceIn(0, 3)) }
    var asmaQuery by remember { mutableStateOf("") }
    var selectedAsma by remember { mutableStateOf<AsmaAllahEntry?>(null) }
    var selectedSeerah by remember { mutableStateOf<SeerahChapter?>(null) }
    var selectedProphet by remember { mutableStateOf<ProphetStory?>(null) }
    var selectedBook by remember { mutableStateOf<TrustedBookItem?>(null) }
    var sharingCard by remember { mutableStateOf<Triple<String, String, ShareCardCategory>?>(null) }

    BackHandler(onBack = onBack)

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            if (isAr) "المكتبة الإسلامية الشاملة" else "Islamic Library",
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            if (isAr) "السيرة • قصص الأنبياء • أسماء الله • الكتب الموثوقة"
                            else "Seerah • Prophets • 99 Names • Verified Books",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("library_back_btn")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = strings.closeBtn)
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            PrimaryTabRow(selectedTabIndex = activeTab) {
                Tab(
                    selected = activeTab == 0,
                    onClick = { activeTab = 0 },
                    text = { Text(if (isAr) "السيرة" else "Seerah", maxLines = 1) },
                    modifier = Modifier.testTag("library_tab_seerah")
                )
                Tab(
                    selected = activeTab == 1,
                    onClick = { activeTab = 1 },
                    text = { Text(if (isAr) "الأنبياء" else "Prophets", maxLines = 1) },
                    modifier = Modifier.testTag("library_tab_prophets")
                )
                Tab(
                    selected = activeTab == 2,
                    onClick = { activeTab = 2 },
                    text = { Text(if (isAr) "أسماء الله" else "99 Names", maxLines = 1) },
                    modifier = Modifier.testTag("library_tab_asma")
                )
                Tab(
                    selected = activeTab == 3,
                    onClick = { activeTab = 3 },
                    text = { Text(if (isAr) "الكتب" else "Books", maxLines = 1) },
                    modifier = Modifier.testTag("library_tab_books")
                )
            }

            when (activeTab) {
                0 -> {
                    LazyColumn(
                        contentPadding = PaddingValues(16.dp, 12.dp, 16.dp, 100.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(IslamicLibraryData.seerahChapters, key = { it.id }) { ch ->
                            val isSaved = ch.id in bookmarkedIds
                            Card(
                                shape = RoundedCornerShape(18.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(18.dp))
                                    .clickable { selectedSeerah = ch }
                                    .testTag("seerah_card_${ch.id}")
                            ) {
                                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Surface(
                                            shape = RoundedCornerShape(10.dp),
                                            color = MaterialTheme.colorScheme.primaryContainer
                                        ) {
                                            Text(
                                                if (isAr) "${ch.order.toArabicDigits()}. ${ch.eraAr}" else "${ch.order}. ${ch.eraEn}",
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Bold,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                            )
                                        }
                                        IconButton(
                                            onClick = {
                                                viewModel.encyclopedia.toggleLibraryBookmark(
                                                    itemId = ch.id,
                                                    sectionType = "seerah",
                                                    titleAr = ch.titleAr,
                                                    titleEn = ch.titleEn,
                                                    progressLabel = ch.eraAr
                                                )
                                            }
                                        ) {
                                            Icon(
                                                if (isSaved) Icons.Filled.Bookmark else Icons.Filled.BookmarkBorder,
                                                contentDescription = if (isAr) "حفظ الفصل" else "Bookmark chapter",
                                                tint = if (isSaved) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                    Text(
                                        if (isAr) ch.titleAr else ch.titleEn,
                                        fontFamily = if (isAr) AmiriFontFamily else null,
                                        fontSize = 20.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        if (isAr) ch.summaryAr else ch.summaryEn,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Text(
                                        ch.sourceCitation,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                        }
                    }
                }

                1 -> {
                    LazyColumn(
                        contentPadding = PaddingValues(16.dp, 12.dp, 16.dp, 100.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(IslamicLibraryData.prophetStories, key = { it.id }) { p ->
                            val isSaved = p.id in bookmarkedIds
                            Card(
                                shape = RoundedCornerShape(18.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(18.dp))
                                    .clickable { selectedProphet = p }
                                    .testTag("prophet_card_${p.id}")
                            ) {
                                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            if (isAr) p.prophetAr else p.prophetEn,
                                            fontFamily = if (isAr) AmiriFontFamily else null,
                                            fontSize = 20.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                        IconButton(
                                            onClick = {
                                                viewModel.encyclopedia.toggleLibraryBookmark(
                                                    itemId = p.id,
                                                    sectionType = "prophet",
                                                    titleAr = p.prophetAr,
                                                    titleEn = p.prophetEn,
                                                    progressLabel = p.quranReference
                                                )
                                            }
                                        ) {
                                            Icon(
                                                if (isSaved) Icons.Filled.Bookmark else Icons.Filled.BookmarkBorder,
                                                contentDescription = if (isAr) "حفظ القصة" else "Bookmark story"
                                            )
                                        }
                                    }
                                    Text(
                                        if (isAr) p.titleAr else p.titleEn,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Text(
                                        if (isAr) p.summaryAr else p.summaryEn,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Text(
                                        "${p.quranReference} • ${p.sourceCitation}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                        }
                    }
                }

                2 -> {
                    val norm = ArabicTextNormalizer.normalize(asmaQuery)
                    val filteredAsma = remember(norm, asmaQuery) {
                        if (norm.length < 1 && asmaQuery.isBlank()) IslamicLibraryData.asmaAlHusna
                        else IslamicLibraryData.asmaAlHusna.filter {
                            ArabicTextNormalizer.normalize("${it.arabicName} ${it.meaningAr}").contains(norm) ||
                                it.transliteration.contains(asmaQuery, true) ||
                                it.meaningEn.contains(asmaQuery, true)
                        }
                    }
                    Column(Modifier.fillMaxSize()) {
                        OutlinedTextField(
                            value = asmaQuery,
                            onValueChange = { asmaQuery = it },
                            placeholder = { Text(if (isAr) "ابحث في أسماء الله الحسنى (٩٩)..." else "Search 99 Names of Allah...") },
                            leadingIcon = { Icon(Icons.Filled.Search, null) },
                            trailingIcon = {
                                if (asmaQuery.isNotBlank()) {
                                    IconButton(onClick = { asmaQuery = "" }) {
                                        Icon(Icons.Filled.Close, strings.cancelBtn)
                                    }
                                }
                            },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 8.dp)
                                .testTag("asma_search_input")
                        )
                        LazyVerticalGrid(
                            columns = GridCells.Fixed(2),
                            contentPadding = PaddingValues(16.dp, 6.dp, 16.dp, 100.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            items(filteredAsma, key = { it.number }) { entry ->
                                Card(
                                    shape = RoundedCornerShape(16.dp),
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(16.dp))
                                        .clickable { selectedAsma = entry }
                                        .testTag("asma_card_${entry.number}")
                                ) {
                                    Column(
                                        modifier = Modifier.padding(14.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Surface(
                                            shape = RoundedCornerShape(8.dp),
                                            color = MaterialTheme.colorScheme.primaryContainer
                                        ) {
                                            Text(
                                                entry.number.toArabicDigits(),
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Bold,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                            )
                                        }
                                        Text(
                                            entry.arabicName,
                                            fontFamily = AmiriFontFamily,
                                            fontSize = 24.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.primary,
                                            textAlign = TextAlign.Center
                                        )
                                        if (!isAr) {
                                            Text(
                                                entry.transliteration,
                                                style = MaterialTheme.typography.labelMedium,
                                                fontWeight = FontWeight.SemiBold,
                                                textAlign = TextAlign.Center
                                            )
                                        }
                                        Text(
                                            if (isAr) entry.meaningAr else entry.meaningEn,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            textAlign = TextAlign.Center,
                                            maxLines = 2
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                3 -> {
                    LazyColumn(
                        contentPadding = PaddingValues(16.dp, 12.dp, 16.dp, 100.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        item {
                            Card(
                                shape = RoundedCornerShape(16.dp),
                                colors = CardDefaults.cardColors(
                                    containerColor = if (isLibraryOfflineSaved) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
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
                                            if (isLibraryOfflineSaved) (if (isAr) "المكتبة الموثوقة متاحة دون إنترنت" else "Library Ready Offline")
                                            else (if (isAr) "تنزيل حزمة المكتبة للقراءة دون إنترنت" else "Download Library Offline Pack"),
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            if (isAr) "جميع النصوص مفتوحة المصدر ومرخصة للمطالعة الحرة"
                                            else "All texts carry verified public-domain / open attribution",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    if (isLibraryOfflineSaved) {
                                        OutlinedButton(onClick = { viewModel.encyclopedia.removeOfflinePack("library_core") }) {
                                            Icon(Icons.Filled.CloudDone, null, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text(if (isAr) "أوفلاين ✓" else "Offline ✓")
                                        }
                                    } else {
                                        Button(
                                            onClick = {
                                                viewModel.encyclopedia.markOfflinePackDownloaded(
                                                    packId = "library_core",
                                                    kind = "library",
                                                    titleAr = "المكتبة الإسلامية الموثوقة والسيرة",
                                                    titleEn = "Verified Islamic Library",
                                                    itemCount = IslamicLibraryData.trustedBooks.size +
                                                        IslamicLibraryData.seerahChapters.size +
                                                        IslamicLibraryData.prophetStories.size,
                                                    sizeBytes = 128_000L
                                                )
                                                viewModel.showToast(if (isAr) "تم حفظ المكتبة للاستخدام دون إنترنت" else "Library saved offline")
                                            }
                                        ) {
                                            Icon(Icons.Filled.Download, null, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text(if (isAr) "حفظ" else "Save")
                                        }
                                    }
                                }
                            }
                        }

                        items(IslamicLibraryData.trustedBooks, key = { it.id }) { book ->
                            val isSaved = book.id in bookmarkedIds
                            Card(
                                shape = RoundedCornerShape(18.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(18.dp))
                                    .clickable { selectedBook = book }
                                    .testTag("book_card_${book.id}")
                            ) {
                                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(Modifier.weight(1f)) {
                                            Text(
                                                if (isAr) book.titleAr else book.titleEn,
                                                fontFamily = if (isAr) AmiriFontFamily else null,
                                                fontSize = 20.sp,
                                                fontWeight = FontWeight.Bold
                                            )
                                            Text(
                                                "${if (isAr) book.authorAr else book.authorEn} • ${if (isAr) book.categoryAr else book.categoryEn}",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.primary
                                            )
                                        }
                                        IconButton(
                                            onClick = {
                                                viewModel.encyclopedia.toggleLibraryBookmark(
                                                    itemId = book.id,
                                                    sectionType = "book",
                                                    titleAr = book.titleAr,
                                                    titleEn = book.titleEn,
                                                    progressLabel = "${book.chapters.size} أبواب"
                                                )
                                            }
                                        ) {
                                            Icon(
                                                if (isSaved) Icons.Filled.Bookmark else Icons.Filled.BookmarkBorder,
                                                contentDescription = if (isAr) "حفظ الكتاب" else "Bookmark book"
                                            )
                                        }
                                    }
                                    Text(
                                        if (isAr) book.descriptionAr else book.descriptionEn,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = MaterialTheme.colorScheme.secondaryContainer
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Icon(Icons.Filled.Verified, null, modifier = Modifier.size(13.dp))
                                            Text(
                                                "${book.licenseInfo} • ${book.chapters.size} ${if (isAr) "أقسام" else "sections"}",
                                                style = MaterialTheme.typography.labelSmall
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        if (cloudBooks.isNotEmpty()) {
                            item {
                                Text(
                                    if (isAr) "إضافات المكتبة السحابية الموثقة" else "Verified Cloud Library Additions",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            items(cloudBooks, key = { it.id }) { cb ->
                                Card(
                                    shape = RoundedCornerShape(16.dp),
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Text(
                                            if (isAr) cb.titleAr else cb.titleEn.ifBlank { cb.titleAr },
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            "${cb.authorAr} • ${cb.categoryAr}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                        if (cb.descriptionAr.isNotBlank()) {
                                            Text(cb.descriptionAr, style = MaterialTheme.typography.bodySmall)
                                        }
                                        Text(
                                            "${cb.licenseInfo} • ${cb.sourceUrl}",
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

    selectedAsma?.let { entry ->
        AlertDialog(
            onDismissRequest = { selectedAsma = null },
            title = {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Filled.AutoAwesome, null, tint = MaterialTheme.colorScheme.primary)
                    Text("${entry.arabicName} (${entry.number.toArabicDigits()})", fontFamily = AmiriFontFamily)
                }
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (!isAr) {
                        Text(entry.transliteration, fontWeight = FontWeight.Bold)
                    }
                    Text(if (isAr) entry.meaningAr else entry.meaningEn, style = MaterialTheme.typography.bodyMedium)
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f)
                    ) {
                        Text(
                            if (isAr) "الدليل: ${entry.evidenceRef}" else "Evidence: ${entry.evidenceRef}",
                            style = MaterialTheme.typography.labelMedium,
                            modifier = Modifier.padding(8.dp)
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        sharingCard = Triple(
                            entry.arabicName,
                            "${entry.meaningAr} • ${entry.evidenceRef}",
                            ShareCardCategory.ASMA_ALLAH
                        )
                        selectedAsma = null
                    }
                ) {
                    Icon(Icons.Filled.Image, null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(strings.shareImageBtn)
                }
            },
            dismissButton = {
                TextButton(onClick = { selectedAsma = null }) { Text(strings.closeBtn) }
            }
        )
    }

    selectedSeerah?.let { ch ->
        AlertDialog(
            onDismissRequest = { selectedSeerah = null },
            title = { Text(if (isAr) ch.titleAr else ch.titleEn, fontFamily = if (isAr) AmiriFontFamily else null) },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(if (isAr) ch.eraAr else ch.eraEn, color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.labelMedium)
                    Text(if (isAr) ch.detailsAr else ch.detailsEn, style = MaterialTheme.typography.bodyMedium)
                    Text(if (isAr) "الدروس المستفادة:" else "Key Lessons:", fontWeight = FontWeight.Bold)
                    (if (isAr) ch.keyLessonsAr else ch.keyLessonsEn).forEach { lesson ->
                        Text("• $lesson", style = MaterialTheme.typography.bodySmall)
                    }
                    Text(ch.sourceCitation, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        sharingCard = Triple(
                            if (isAr) ch.summaryAr else ch.summaryEn,
                            "${if (isAr) ch.titleAr else ch.titleEn} • ${ch.sourceCitation}",
                            ShareCardCategory.SEERAH
                        )
                        selectedSeerah = null
                    }
                ) {
                    Text(strings.shareImageBtn)
                }
            },
            dismissButton = {
                TextButton(onClick = { selectedSeerah = null }) { Text(strings.closeBtn) }
            }
        )
    }

    selectedProphet?.let { p ->
        AlertDialog(
            onDismissRequest = { selectedProphet = null },
            title = { Text(if (isAr) p.prophetAr else p.prophetEn, fontFamily = if (isAr) AmiriFontFamily else null) },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(if (isAr) p.titleAr else p.titleEn, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                    Text(if (isAr) p.fullStoryAr else p.fullStoryEn, style = MaterialTheme.typography.bodyMedium)
                    Text(if (isAr) "العبر والدروس:" else "Lessons:", fontWeight = FontWeight.Bold)
                    Text(if (isAr) p.lessonsAr else p.lessonsEn, style = MaterialTheme.typography.bodySmall)
                    Text("${p.quranReference} • ${p.sourceCitation}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        sharingCard = Triple(
                            if (isAr) p.lessonsAr else p.lessonsEn,
                            "${if (isAr) p.prophetAr else p.prophetEn} • ${p.quranReference}",
                            ShareCardCategory.SEERAH
                        )
                        selectedProphet = null
                    }
                ) {
                    Text(strings.shareImageBtn)
                }
            },
            dismissButton = {
                TextButton(onClick = { selectedProphet = null }) { Text(strings.closeBtn) }
            }
        )
    }

    selectedBook?.let { b ->
        AlertDialog(
            onDismissRequest = { selectedBook = null },
            title = { Text(if (isAr) b.titleAr else b.titleEn, fontFamily = if (isAr) AmiriFontFamily else null) },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text("${if (isAr) b.authorAr else b.authorEn} — ${b.licenseInfo}", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                    b.chapters.forEachIndexed { idx, ch ->
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(
                                    "${idx + 1}. ${if (isAr) ch.chapterTitleAr else ch.chapterTitleEn}",
                                    fontWeight = FontWeight.Bold
                                )
                                Text(if (isAr) ch.contentAr else ch.contentEn, style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                    Text(b.sourceAttribution, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            },
            confirmButton = {
                TextButton(onClick = { selectedBook = null }) { Text(strings.closeBtn) }
            }
        )
    }

    sharingCard?.let { (mainText, refText, category) ->
        ShareCardStudioDialog(
            mainText = mainText,
            referenceText = refText,
            isQuranAyah = false,
            category = category,
            initialTheme = ShareCardTheme.fromId(savedShareThemeId),
            onThemeSelected = { viewModel.saveShareTheme(it) },
            onDismiss = { sharingCard = null }
        )
    }
}
