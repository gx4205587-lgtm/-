package com.example.ui

import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.ShareCardCategory
import com.example.data.ShareHelper
import com.example.model.ArabicTextNormalizer
import com.example.model.HadithCollection
import com.example.model.HadithEncyclopediaData
import com.example.model.HadithEntry
import com.example.model.HadithTopic
import com.example.model.ShareCardTheme
import com.example.ui.theme.QuranFontFamily

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun HadithEncyclopediaScreen(
    viewModel: MainViewModel,
    initialHadithId: String? = null,
    onBack: () -> Unit
) {
    val strings = appStrings()
    val isAr = strings.isArabic
    val context = LocalContext.current
    val bookmarks by viewModel.encyclopedia.hadithBookmarks.collectAsStateWithLifecycle()
    val offlinePacks by viewModel.encyclopedia.offlinePacks.collectAsStateWithLifecycle()
    val savedShareThemeId by viewModel.shareThemeIdFlow.collectAsStateWithLifecycle()

    val bookmarkedIds = remember(bookmarks) { bookmarks.map { it.hadithId }.toSet() }
    val isHadithOfflineSaved = remember(offlinePacks) { offlinePacks.any { it.packId == "hadith_core" } }

    var searchQuery by remember { mutableStateOf("") }
    var selectedCollection by remember { mutableStateOf<HadithCollection?>(null) }
    var selectedTopic by remember { mutableStateOf(HadithTopic.ALL) }
    var onlyBookmarks by remember { mutableStateOf(false) }
    var sharingCardHadith by remember { mutableStateOf<HadithEntry?>(null) }

    val filtered = remember(searchQuery, selectedCollection, selectedTopic, onlyBookmarks, bookmarkedIds, initialHadithId) {
        val norm = ArabicTextNormalizer.normalize(searchQuery)
        HadithEncyclopediaData.allHadiths.filter { h ->
            val colOk = selectedCollection == null || h.collection == selectedCollection
            val topicOk = selectedTopic == HadithTopic.ALL || h.topic == selectedTopic
            val bmOk = !onlyBookmarks || h.id in bookmarkedIds
            val searchOk = if (norm.length < 2) {
                true
            } else {
                val hay = ArabicTextNormalizer.normalize(
                    "${h.arabicText} ${h.englishText} ${h.narratorAr} ${h.narratorEn} ${h.takhrijAr} ${h.bookChapterAr} ${h.briefBenefitAr}"
                )
                hay.contains(norm) || h.hadithNumber == searchQuery.trim()
            }
            colOk && topicOk && bmOk && searchOk
        }.let { list ->
            if (!initialHadithId.isNullOrBlank()) {
                val focused = list.firstOrNull { it.id == initialHadithId }
                if (focused != null) listOf(focused) + list.filterNot { it.id == initialHadithId } else list
            } else list
        }
    }

    BackHandler(onBack = onBack)

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            if (isAr) "موسوعة الحديث النبوي" else "Hadith Encyclopedia",
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            if (isAr) "تخريج موثق • درجات الصحة • بحث فوري"
                            else "Verified Takhrij • Authenticity Grades • Offline Search",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("hadith_back_btn")) {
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
            // Search box
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = {
                    Text(
                        if (isAr) "ابحث في المتن أو الراوي أو التخريج أو رقم الحديث..."
                        else "Search text, narrator, source, or hadith #..."
                    )
                },
                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                trailingIcon = {
                    if (searchQuery.isNotBlank()) {
                        IconButton(onClick = { searchQuery = "" }) {
                            Icon(Icons.Filled.Close, contentDescription = strings.cancelBtn)
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp)
                    .testTag("hadith_search_input")
            )

            // Collections + Bookmarks Filter
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                item {
                    FilterChip(
                        selected = selectedCollection == null && !onlyBookmarks,
                        onClick = {
                            selectedCollection = null
                            onlyBookmarks = false
                        },
                        label = { Text(if (isAr) "جميع المصادر (${HadithEncyclopediaData.allHadiths.size})" else "All (${HadithEncyclopediaData.allHadiths.size})") },
                        modifier = Modifier.testTag("hadith_filter_all")
                    )
                }
                item {
                    FilterChip(
                        selected = onlyBookmarks,
                        onClick = { onlyBookmarks = !onlyBookmarks },
                        label = { Text(if (isAr) "المحفوظة (${bookmarkedIds.size})" else "Saved (${bookmarkedIds.size})") },
                        modifier = Modifier.testTag("hadith_filter_saved")
                    )
                }
                items(HadithCollection.entries) { col ->
                    FilterChip(
                        selected = selectedCollection == col,
                        onClick = { selectedCollection = if (selectedCollection == col) null else col },
                        label = { Text(if (isAr) col.nameAr else col.nameEn) },
                        modifier = Modifier.testTag("hadith_col_${col.id}")
                    )
                }
            }

            // Topics filter row
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 2.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(HadithTopic.entries) { topic ->
                    FilterChip(
                        selected = selectedTopic == topic,
                        onClick = { selectedTopic = topic },
                        label = { Text(if (isAr) topic.labelAr else topic.labelEn) },
                        modifier = Modifier.testTag("hadith_topic_${topic.id}")
                    )
                }
            }

            LazyColumn(
                contentPadding = PaddingValues(16.dp, 8.dp, 16.dp, 100.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Offline status banner
                item {
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = if (isHadithOfflineSaved) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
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
                                    if (isHadithOfflineSaved) (if (isAr) "حزمة الحديث محفوظة للعمل دون إنترنت" else "Hadith Pack Available Offline")
                                    else (if (isAr) "تنزيل حزمة الأحاديث للقراءة دون إنترنت" else "Download Offline Hadith Pack"),
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    if (isAr) "${HadithEncyclopediaData.allHadiths.size} حديثاً موثقاً من الأمهات الست"
                                    else "${HadithEncyclopediaData.allHadiths.size} verified Hadiths with Takhrij",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            if (isHadithOfflineSaved) {
                                OutlinedButton(
                                    onClick = {
                                        viewModel.encyclopedia.removeOfflinePack("hadith_core")
                                        viewModel.showToast(if (isAr) "تمت إزالة علامة الحزمة المحلية" else "Offline pack badge removed")
                                    },
                                    modifier = Modifier.testTag("hadith_offline_pack_btn")
                                ) {
                                    Icon(Icons.Filled.CloudDone, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text(if (isAr) "متاح أوفلاين" else "Offline Ready")
                                }
                            } else {
                                Button(
                                    onClick = {
                                        viewModel.encyclopedia.markOfflinePackDownloaded(
                                            packId = "hadith_core",
                                            kind = "hadith",
                                            titleAr = "موسوعة الأحاديث النبوية الموثقة",
                                            titleEn = "Verified Hadith Encyclopedia",
                                            itemCount = HadithEncyclopediaData.allHadiths.size,
                                            sizeBytes = 64_000L
                                        )
                                        viewModel.showToast(if (isAr) "تم تثبيت حزمة الأحاديث دون إنترنت" else "Hadith pack saved offline")
                                    },
                                    modifier = Modifier.testTag("hadith_offline_pack_btn")
                                ) {
                                    Icon(Icons.Filled.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text(if (isAr) "تثبيت أوفلاين" else "Save Offline")
                                }
                            }
                        }
                    }
                }

                if (filtered.isEmpty()) {
                    item {
                        Card(
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                if (isAr) "لا توجد أحاديث مطابقة لبحثك الحالي." else "No Hadiths match your current filter.",
                                style = MaterialTheme.typography.bodyMedium,
                                modifier = Modifier.padding(18.dp)
                            )
                        }
                    }
                } else {
                    items(filtered, key = { it.id }) { h ->
                        val isSaved = h.id in bookmarkedIds
                        Card(
                            shape = RoundedCornerShape(20.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(20.dp))
                                .testTag("hadith_card_${h.id}")
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = MaterialTheme.colorScheme.primaryContainer
                                    ) {
                                        Text(
                                            text = "${if (isAr) h.collection.nameAr else h.collection.nameEn} (${h.hadithNumber})",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                        )
                                    }
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = MaterialTheme.colorScheme.secondaryContainer
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Icon(Icons.Filled.Verified, contentDescription = null, modifier = Modifier.size(12.dp))
                                            Text(
                                                text = if (isAr) h.grade.labelAr else h.grade.labelEn,
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                        }
                                    }
                                }

                                Text(
                                    text = if (isAr) h.bookChapterAr else h.bookChapterEn,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    text = if (isAr) "عن ${h.narratorAr}:" else "Narrated by ${h.narratorEn}:",
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )

                                Text(
                                    text = h.arabicText,
                                    fontFamily = QuranFontFamily,
                                    fontSize = 20.sp,
                                    lineHeight = 36.sp,
                                    color = MaterialTheme.colorScheme.onSurface
                                )

                                if (!isAr) {
                                    Text(
                                        text = h.englishText,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }

                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        modifier = Modifier.padding(10.dp),
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Text(
                                            text = if (isAr) "التخريج: ${h.takhrijAr}" else "Source: ${h.takhrijEn}",
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                        Text(
                                            text = if (isAr) h.briefBenefitAr else h.briefBenefitEn,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.End
                                ) {
                                    IconButton(
                                        onClick = {
                                            viewModel.encyclopedia.toggleHadithBookmark(
                                                hadithId = h.id,
                                                collectionAr = h.collection.nameAr,
                                                titleAr = h.bookChapterAr
                                            ) { savedNow ->
                                                viewModel.showToast(
                                                    if (savedNow) (if (isAr) "تم حفظ الحديث في المفضلة" else "Hadith saved")
                                                    else (if (isAr) "تمت إزالة الحديث من المفضلة" else "Hadith removed")
                                                )
                                            }
                                        },
                                        modifier = Modifier.testTag("hadith_bookmark_${h.id}")
                                    ) {
                                        Icon(
                                            if (isSaved) Icons.Filled.Bookmark else Icons.Filled.BookmarkBorder,
                                            contentDescription = if (isAr) "حفظ الحديث" else "Save Hadith",
                                            tint = if (isSaved) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    IconButton(
                                        onClick = {
                                            val formatted = "${h.arabicText}\n\n— ${h.narratorAr} (${h.takhrijAr})"
                                            ShareHelper.copyPlainText(context, "Hadith", formatted)
                                            viewModel.showToast(strings.copiedToast)
                                        },
                                        modifier = Modifier.testTag("hadith_copy_${h.id}")
                                    ) {
                                        Icon(Icons.Filled.ContentCopy, contentDescription = strings.copyBtn)
                                    }
                                    IconButton(
                                        onClick = {
                                            val body = "${h.arabicText}\n\n${h.englishText}\n\n— ${h.takhrijAr} [${h.grade.labelAr}]\nنور الهجرين • Noor Al-Hijrain"
                                            val intent = Intent(Intent.ACTION_SEND).apply {
                                                type = "text/plain"
                                                putExtra(Intent.EXTRA_TEXT, body)
                                            }
                                            context.startActivity(Intent.createChooser(intent, if (isAr) "مشاركة الحديث" else "Share Hadith"))
                                        },
                                        modifier = Modifier.testTag("hadith_share_text_${h.id}")
                                    ) {
                                        Icon(Icons.Filled.Share, contentDescription = strings.shareTextBtn)
                                    }
                                    IconButton(
                                        onClick = { sharingCardHadith = h },
                                        modifier = Modifier.testTag("hadith_share_card_${h.id}")
                                    ) {
                                        Icon(
                                            Icons.Filled.Image,
                                            contentDescription = strings.shareImageBtn,
                                            tint = MaterialTheme.colorScheme.primary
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

    sharingCardHadith?.let { h ->
        ShareCardStudioDialog(
            mainText = h.arabicText,
            referenceText = "${h.takhrijAr} • ${h.grade.labelAr}",
            subtitleText = if (isAr) "عن ${h.narratorAr}" else h.englishText,
            isQuranAyah = false,
            category = ShareCardCategory.HADITH,
            initialTheme = ShareCardTheme.fromId(savedShareThemeId),
            onThemeSelected = { viewModel.saveShareTheme(it) },
            onDismiss = { sharingCardHadith = null }
        )
    }
}
