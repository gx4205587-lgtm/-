package com.example.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.LibraryMusic
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.model.AuthenticEditions
import com.example.model.EditionOption
import com.example.model.PersonalRadioTrackDoc
import com.example.model.SurahInfo
import com.example.ui.theme.Emerald900
import com.example.ui.theme.Gold300
import com.example.ui.theme.Gold400

/**
 * Interactive builder modal allowing users (including Guests) to create a custom personal
 * offline radio station selecting multiple reciters & multiple surahs in sequence.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PersonalRadioBuilderSheet(
    reciters: List<EditionOption> = AuthenticEditions.defaultReciters,
    surahs: List<SurahInfo> = emptyList(),
    isArabic: Boolean,
    isOnline: Boolean,
    onDismiss: () -> Unit,
    onCreate: (nameAr: String, tracks: List<PersonalRadioTrackDoc>, autoDownload: Boolean) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val availableReciters = remember(reciters) {
        reciters.ifEmpty { AuthenticEditions.defaultReciters }
    }
    val availableSurahs = remember(surahs) {
        surahs.ifEmpty { fallbackPopularSurahs() }
    }

    var stationName by remember { mutableStateOf("") }
    var activeReciter by remember { mutableStateOf(availableReciters.first()) }
    var surahSearch by remember { mutableStateOf("") }
    var autoDownload by remember { mutableStateOf(isOnline) }
    val selectedTracks = remember { mutableStateListOf<PersonalRadioTrackDoc>() }

    val filteredSurahs = remember(availableSurahs, surahSearch) {
        if (surahSearch.isBlank()) availableSurahs
        else availableSurahs.filter {
            it.nameAr.contains(surahSearch, ignoreCase = true) ||
                it.nameEn.contains(surahSearch, ignoreCase = true) ||
                it.number.toString() == surahSearch.trim()
        }
    }

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.LibraryMusic, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Spacer(Modifier.width(8.dp))
                Text(
                    text = if (isArabic) "إنشاء إذاعة شخصية خاصة" else "Create Personal Radio Station",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }

            OutlinedTextField(
                value = stationName,
                onValueChange = { stationName = it },
                label = { Text(if (isArabic) "اسم الإذاعة الخاصة (مثال: إذاعة الصباح)" else "Station Name (e.g., Morning Quran)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("personal_radio_name_input"),
                shape = RoundedCornerShape(14.dp)
            )

            Text(
                text = if (isArabic) "1) اختر القارئ ثم اضغط على السور لإضافتها (يمكنك اختيار أكثر من قارئ):" else "1) Pick a reciter and tap surahs to add (multi-reciter supported):",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold
            )

            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                availableReciters.forEach { rec ->
                    FilterChip(
                        selected = activeReciter.id == rec.id,
                        onClick = { activeReciter = rec },
                        label = { Text(if (isArabic) rec.nameAr else rec.nameEn, maxLines = 1) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primary,
                            selectedLabelColor = MaterialTheme.colorScheme.secondary
                        )
                    )
                }
            }

            OutlinedTextField(
                value = surahSearch,
                onValueChange = { surahSearch = it },
                placeholder = { Text(if (isArabic) "ابحث عن سورة..." else "Search surah...") },
                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp)
            )

            LazyColumn(
                modifier = Modifier.fillMaxWidth().height(200.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                items(filteredSurahs, key = { it.number }) { s ->
                    val alreadyAdded = selectedTracks.any {
                        it.reciterEdition == activeReciter.id && it.surahNumber == s.number
                    }
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (alreadyAdded) MaterialTheme.colorScheme.primary.copy(alpha = 0.12f) else MaterialTheme.colorScheme.surfaceContainerLow,
                        border = BorderStroke(1.dp, if (alreadyAdded) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                if (alreadyAdded) {
                                    selectedTracks.removeAll { it.reciterEdition == activeReciter.id && it.surahNumber == s.number }
                                } else {
                                    selectedTracks.add(
                                        PersonalRadioTrackDoc(
                                            id = "${activeReciter.id}_${s.number}",
                                            stationId = "",
                                            reciterEdition = activeReciter.id,
                                            reciterNameAr = activeReciter.nameAr,
                                            reciterNameEn = activeReciter.nameEn,
                                            surahNumber = s.number,
                                            surahTitleAr = s.nameAr,
                                            surahTitleEn = s.nameEn,
                                            sortOrder = (selectedTracks.size + 1).toLong()
                                        )
                                    )
                                }
                            }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "${s.number}. ${if (isArabic) s.nameAr else s.nameEn}",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = if (alreadyAdded) FontWeight.Bold else FontWeight.Normal,
                                modifier = Modifier.weight(1f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Icon(
                                imageVector = if (alreadyAdded) Icons.Filled.CheckCircle else Icons.Filled.Add,
                                contentDescription = null,
                                tint = if (alreadyAdded) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }

            if (selectedTracks.isNotEmpty()) {
                Text(
                    text = if (isArabic) "المقاطع المختارة (${selectedTracks.size}):" else "Selected tracks (${selectedTracks.size}):",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    selectedTracks.forEachIndexed { idx, t ->
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.1f),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.6f))
                        ) {
                            Row(
                                modifier = Modifier.padding(start = 10.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "${if (isArabic) t.surahTitleAr else t.surahTitleEn} (${if (isArabic) t.reciterNameAr.substringBefore(" ") else t.reciterNameEn.substringBefore(" ")})",
                                    style = MaterialTheme.typography.labelSmall,
                                    maxLines = 1
                                )
                                IconButton(
                                    onClick = { selectedTracks.removeAt(idx) },
                                    modifier = Modifier.size(24.dp)
                                ) {
                                    Icon(Icons.Filled.Close, contentDescription = null, modifier = Modifier.size(14.dp))
                                }
                            }
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(Icons.Filled.CloudDownload, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                    Text(
                        text = if (isArabic) "تنزيل السور تلقائياً للعمل دون إنترنت" else "Auto-download for offline listening",
                        style = MaterialTheme.typography.bodySmall
                    )
                }
                Switch(checked = autoDownload, enabled = isOnline, onCheckedChange = { autoDownload = it })
            }

            Button(
                onClick = { onCreate(stationName, selectedTracks.toList(), autoDownload && isOnline) },
                enabled = stationName.isNotBlank() && selectedTracks.isNotEmpty(),
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary, contentColor = MaterialTheme.colorScheme.onPrimary),
                modifier = Modifier.fillMaxWidth().height(48.dp).testTag("personal_radio_create_btn")
            ) {
                Text(
                    text = if (isArabic) "إنشاء الإذاعة الخاصة (${selectedTracks.size})" else "Create Station (${selectedTracks.size})",
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

private fun fallbackPopularSurahs(): List<SurahInfo> = listOf(
    SurahInfo(1, "سُورَةُ ٱلْفَاتِحَةِ", "Al-Fatihah", "The Opening", "Meccan", 7),
    SurahInfo(2, "سُورَةُ البَقَرَةِ", "Al-Baqarah", "The Cow", "Medinan", 286),
    SurahInfo(3, "سُورَةُ آلِ عِمۡرَانَ", "Ali 'Imran", "Family of Imran", "Medinan", 200),
    SurahInfo(12, "سُورَةُ يُوسُفَ", "Yusuf", "Joseph", "Meccan", 111),
    SurahInfo(18, "سُورَةُ الكَهۡفِ", "Al-Kahf", "The Cave", "Meccan", 110),
    SurahInfo(19, "سُورَةُ مَرۡيَمَ", "Maryam", "Mary", "Meccan", 98),
    SurahInfo(20, "سُورَةُ طه", "Taha", "Ta-Ha", "Meccan", 135),
    SurahInfo(32, "سُورَةُ السَّجۡدَةِ", "As-Sajdah", "The Prostration", "Meccan", 30),
    SurahInfo(36, "سُورَةُ يسٓ", "Ya-Sin", "Ya Sin", "Meccan", 83),
    SurahInfo(44, "سُورَةُ الدُّخَانِ", "Ad-Dukhan", "The Smoke", "Meccan", 59),
    SurahInfo(55, "سُورَةُ الرَّحۡمَٰن", "Ar-Rahman", "The Beneficent", "Medinan", 78),
    SurahInfo(56, "سُورَةُ الوَاقِعَةِ", "Al-Waqi'ah", "The Inevitable", "Meccan", 96),
    SurahInfo(67, "سُورَةُ المُلۡكِ", "Al-Mulk", "The Sovereignty", "Meccan", 30),
    SurahInfo(78, "سُورَةُ النَّبَإِ", "An-Naba", "The Tidings", "Meccan", 40),
    SurahInfo(87, "سُورَةُ الأَعۡلَىٰ", "Al-A'la", "The Most High", "Meccan", 19),
    SurahInfo(93, "سُورَةُ الضُّحَىٰ", "Ad-Duhaa", "The Morning Hours", "Meccan", 11),
    SurahInfo(109, "سُورَةُ الكَافِرُونَ", "Al-Kafirun", "The Disbelievers", "Meccan", 6),
    SurahInfo(112, "سُورَةُ الإِخۡلَاصِ", "Al-Ikhlas", "The Sincerity", "Meccan", 4),
    SurahInfo(113, "سُورَةُ الفَلَقِ", "Al-Falaq", "The Daybreak", "Meccan", 5),
    SurahInfo(114, "سُورَةُ النَّاسِ", "An-Nas", "Mankind", "Meccan", 6)
)
