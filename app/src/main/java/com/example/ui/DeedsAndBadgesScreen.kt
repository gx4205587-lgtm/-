package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.border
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Quiz
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.VolunteerActivism
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.model.AchievementsEngine
import com.example.model.GoodDeedsCatalog
import com.example.model.toArabicDigits
import java.util.Calendar

/**
 * Daily Good Deeds & Challenges (#10), Expanded Stats (#11),
 * Real Achievements & Badges (#12), and Cloud Sync Status (#14).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DeedsAndBadgesScreen(
    viewModel: MainViewModel,
    onBack: () -> Unit
) {
    val strings = appStrings()
    val profileUi by viewModel.profileState.collectAsStateWithLifecycle()
    val profile = (profileUi as? UiState.Success)?.data ?: viewModel.currentProfile()
    val bookmarksUi by viewModel.bookmarksState.collectAsStateWithLifecycle()
    val bookmarksCount = (bookmarksUi as? UiState.Success)?.data?.size ?: 0
    val quizResultsUi by viewModel.quizResultsState.collectAsStateWithLifecycle()
    val quizCount = (quizResultsUi as? UiState.Success)?.data?.size ?: 0
    val hifzItems by viewModel.hifzItemsFlow.collectAsStateWithLifecycle()
    val totalHifzReviews = remember(hifzItems) { hifzItems.sumOf { it.totalReviews } }
    val deedsState by viewModel.dailyDeedsFlow.collectAsStateWithLifecycle()
    val localClock by viewModel.localClock.collectAsStateWithLifecycle()
    val cachedSurahs by viewModel.cachedSurahCount.collectAsStateWithLifecycle()

    val isFriday = remember(localClock.gregorianIso) {
        Calendar.getInstance().get(Calendar.DAY_OF_WEEK) == Calendar.FRIDAY
    }
    val todayIso = localClock.gregorianIso
    val activeChallenges = remember(isFriday, localClock.hijri.month) {
        GoodDeedsCatalog.activeChallengesFor(isFriday = isFriday, hijriMonth = localClock.hijri.month)
    }
    val todayProgressMap = if (deedsState.dateIso == todayIso) deedsState.progressById else emptyMap()
    val completedToday = activeChallenges.count { (todayProgressMap[it.id] ?: 0) >= it.targetCount }

    val badges = remember(
        profile.totalPagesRead,
        profile.streakDays,
        profile.khatmahCompletedJuz.size,
        profile.tasbihTotal,
        bookmarksCount,
        quizCount,
        totalHifzReviews,
        deedsState.totalDeedsCompletedAllTime
    ) {
        AchievementsEngine.evaluate(
            totalPagesRead = profile.totalPagesRead.toInt(),
            streakDays = profile.streakDays.toInt(),
            khatmahCompletedJuzCount = profile.khatmahCompletedJuz.size,
            tasbihTotal = profile.tasbihTotal,
            bookmarksCount = bookmarksCount,
            quizCompletedCount = quizCount,
            hifzReviewedCount = totalHifzReviews,
            deedsCompletedAllTime = deedsState.totalDeedsCompletedAllTime
        )
    }
    val unlockedCount = badges.count { it.unlocked }

    BackHandler(onBack = onBack)
    var activeTab by remember { mutableIntStateOf(0) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        if (strings.isArabic) "الأعمال الصالحة والإنجازات" else "Deeds & Achievements",
                        fontWeight = FontWeight.Bold
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("deeds_back_btn")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = strings.cancelBtn)
                    }
                }
            )
        }
    ) { padding ->
        Column(modifier = Modifier.fillMaxSize().padding(padding)) {
            PrimaryTabRow(selectedTabIndex = activeTab) {
                Tab(
                    selected = activeTab == 0,
                    onClick = { activeTab = 0 },
                    text = { Text(if (strings.isArabic) "تحديات اليوم" else "Challenges", maxLines = 1) },
                    modifier = Modifier.testTag("deeds_tab_challenges")
                )
                Tab(
                    selected = activeTab == 1,
                    onClick = { activeTab = 1 },
                    text = { Text(if (strings.isArabic) "الشارات ($unlockedCount)" else "Badges ($unlockedCount)", maxLines = 1) },
                    modifier = Modifier.testTag("deeds_tab_badges")
                )
                Tab(
                    selected = activeTab == 2,
                    onClick = { activeTab = 2 },
                    text = { Text(if (strings.isArabic) "الإحصاء والمزامنة" else "Stats & Sync", maxLines = 1) },
                    modifier = Modifier.testTag("deeds_tab_stats")
                )
            }

            LazyColumn(
                contentPadding = PaddingValues(16.dp, 14.dp, 16.dp, 110.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                when (activeTab) {
                    0 -> {
                        item {
                            Card(
                                shape = RoundedCornerShape(18.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(Icons.Filled.VolunteerActivism, null, tint = MaterialTheme.colorScheme.primary)
                                        Spacer(Modifier.width(8.dp))
                                        Text(
                                            text = if (strings.isArabic)
                                                "أنجزت $completedToday من ${activeChallenges.size} اليوم"
                                            else "Completed $completedToday of ${activeChallenges.size} today",
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                    LinearProgressIndicator(
                                        progress = {
                                            if (activeChallenges.isEmpty()) 0f
                                            else (completedToday.toFloat() / activeChallenges.size).coerceIn(0f, 1f)
                                        },
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                    Text(
                                        text = if (strings.isArabic)
                                            "سلسلة الأعمال الصالحة: ${deedsState.deedStreakDays} يوم • الإجمالي: ${deedsState.totalDeedsCompletedAllTime}"
                                        else "Deeds streak: ${deedsState.deedStreakDays}d • All-time: ${deedsState.totalDeedsCompletedAllTime}",
                                        style = MaterialTheme.typography.labelSmall
                                    )
                                }
                            }
                        }

                        items(activeChallenges, key = { it.id }) { deed ->
                            val count = todayProgressMap[deed.id] ?: 0
                            val done = count >= deed.targetCount
                            Card(
                                shape = RoundedCornerShape(18.dp),
                                colors = CardDefaults.cardColors(
                                    containerColor = if (done) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
                                    else MaterialTheme.colorScheme.surfaceContainerLowest
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(18.dp))
                            ) {
                                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = if (strings.isArabic) deed.titleAr else deed.titleEn,
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.weight(1f)
                                        )
                                        if (deed.seasonTag != "daily") {
                                            Surface(
                                                shape = RoundedCornerShape(50),
                                                color = MaterialTheme.colorScheme.secondaryContainer
                                            ) {
                                                Text(
                                                    text = deed.seasonTag.uppercase(),
                                                    style = MaterialTheme.typography.labelSmall,
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                                )
                                            }
                                        }
                                    }
                                    Text(
                                        text = if (strings.isArabic) deed.descriptionAr else deed.descriptionEn,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Text(
                                        text = if (strings.isArabic) deed.referenceAr else deed.referenceEn,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        IconButton(onClick = { viewModel.resetDailyDeed(deed.id) }) {
                                            Icon(Icons.Filled.Refresh, contentDescription = strings.reset)
                                        }
                                        Button(
                                            onClick = { viewModel.incrementDailyDeed(deed.id, deed.targetCount) },
                                            enabled = !done,
                                            modifier = Modifier.testTag("deed_btn_${deed.id}")
                                        ) {
                                            if (done) {
                                                Icon(Icons.Filled.CheckCircle, null, modifier = Modifier.size(18.dp))
                                                Spacer(Modifier.width(6.dp))
                                                Text(strings.completed)
                                            } else {
                                                Text(
                                                    if (deed.targetCount == 1) {
                                                        if (strings.isArabic) "تم الإنجاز" else "Mark Done"
                                                    } else "${count.toArabicDigits()} / ${deed.targetCount.toArabicDigits()}"
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                    1 -> {
                        item {
                            Text(
                                text = if (strings.isArabic)
                                    "تُفتح الشارات تلقائياً بناءً على نشاطك الفعلي داخل التطبيق ($unlockedCount/${badges.size})"
                                else "Badges unlock automatically from your real activity ($unlockedCount/${badges.size})",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        items(badges, key = { it.id }) { badge ->
                            val icon = when (badge.iconKey) {
                                "quran" -> Icons.Filled.MenuBook
                                "streak" -> Icons.Filled.LocalFireDepartment
                                "tasbih" -> Icons.Filled.AutoAwesome
                                "bookmark" -> Icons.Filled.Bookmark
                                "quiz" -> Icons.Filled.Quiz
                                "hifz" -> Icons.Filled.School
                                "khatmah" -> Icons.Filled.EmojiEvents
                                else -> Icons.Filled.VolunteerActivism
                            }
                            Card(
                                shape = RoundedCornerShape(18.dp),
                                colors = CardDefaults.cardColors(
                                    containerColor = if (badge.unlocked) MaterialTheme.colorScheme.secondaryContainer
                                    else MaterialTheme.colorScheme.surfaceContainerLow
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .border(
                                        1.dp,
                                        if (badge.unlocked) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.outlineVariant,
                                        RoundedCornerShape(18.dp)
                                    )
                            ) {
                                Row(
                                    modifier = Modifier.padding(16.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Surface(
                                        shape = CircleShape,
                                        color = if (badge.unlocked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                                        modifier = Modifier.size(48.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                imageVector = if (badge.unlocked) icon else Icons.Filled.Lock,
                                                contentDescription = null,
                                                tint = if (badge.unlocked) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Text(
                                            text = if (strings.isArabic) badge.titleAr else badge.titleEn,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = if (strings.isArabic) badge.descAr else badge.descEn,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        LinearProgressIndicator(
                                            progress = { badge.progress },
                                            modifier = Modifier.fillMaxWidth()
                                        )
                                        Text(
                                            text = "${badge.currentValue.coerceAtMost(badge.targetValue)} / ${badge.targetValue}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                }
                            }
                        }
                    }
                    else -> {
                        // Expanded Stats (#11) & Cross-device Sync Status (#14)
                        item {
                            Card(
                                shape = RoundedCornerShape(18.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(Icons.Filled.CloudDone, null, tint = MaterialTheme.colorScheme.primary)
                                        Spacer(Modifier.width(8.dp))
                                        Text(
                                            text = if (viewModel.isGuest) {
                                                if (strings.isArabic) "حالة الحفظ المحلي (وضع الزائر)" else "Local Storage Status (Guest Mode)"
                                            } else {
                                                if (strings.isArabic) "حالة المزامنة السحابية بين الأجهزة" else "Cross-Device Cloud Sync Status"
                                            },
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                    Text(
                                        text = if (viewModel.isGuest) {
                                            if (strings.isArabic)
                                                "بياناتك محفوظة محلياً بأمان على هذا الجهاز دون الحاجة للإنترنت: العلامات المرجعية ($bookmarksCount)، تقدم الأذكار، سجل التلاوة، نتائج الاختبارات ($quizCount)، وخطة الختمة.\nيمكنك ربط حساب اختيارياً من الإعدادات في أي وقت لنقل بياناتك دون فقدان."
                                            else
                                                "Your data is stored safely on this device and works offline: bookmarks ($bookmarksCount), Azkar progress, reading logs, quiz results ($quizCount), and Khatmah plan.\nOptional sign-in is available anytime in Settings to transfer your data without loss."
                                        } else {
                                            if (strings.isArabic)
                                                "الحساب المرتبط: ${profile.email.ifBlank { viewModel.currentUserId }}\n" +
                                                    "تتم مزامنة الملف الشخصي، العلامات المرجعية ($bookmarksCount)، تقدم الأذكار، سجل التلاوة، نتائج الاختبارات ($quizCount)، وخطة الختمة تلقائياً عبر Firebase Firestore."
                                            else
                                                "Linked account: ${profile.email.ifBlank { viewModel.currentUserId }}\n" +
                                                    "Profile, bookmarks ($bookmarksCount), Azkar progress, reading logs, quiz results ($quizCount), and Khatmah plan sync automatically via Firebase Firestore."
                                        },
                                        style = MaterialTheme.typography.bodySmall
                                    )
                                    Text(
                                        text = if (strings.isArabic)
                                            "التخزين المحلي دون إنترنت: $cachedSurahs/114 سورة محفوظة • ${hifzItems.size} أوراد حفظ."
                                        else "Offline cache: $cachedSurahs/114 Surahs • ${hifzItems.size} Hifz items.",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                        }

                        item {
                            val summaryPairs = listOf(
                                (if (strings.isArabic) "إجمالي الصفحات المقروءة" else "Total Pages Read") to "${profile.totalPagesRead}",
                                (if (strings.isArabic) "أيام الاستمرارية" else "Reading Streak") to "${profile.streakDays}",
                                (if (strings.isArabic) "الأجزاء المكتملة في الختمة" else "Khatmah Juz Completed") to "${profile.khatmahCompletedJuz.size} / 30",
                                (if (strings.isArabic) "إجمالي التسبيحات" else "Total Tasbih") to "${profile.tasbihTotal}",
                                (if (strings.isArabic) "مراجعات الحفظ" else "Hifz Reviews") to "$totalHifzReviews",
                                (if (strings.isArabic) "اختبارات الحفظ المكتملة" else "Quizzes Completed") to "$quizCount",
                                (if (strings.isArabic) "الأعمال الصالحة المنجزة" else "Good Deeds Completed") to "${deedsState.totalDeedsCompletedAllTime}"
                            )
                            Card(
                                shape = RoundedCornerShape(18.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
                                modifier = Modifier.fillMaxWidth().border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(18.dp))
                            ) {
                                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Text(
                                        if (strings.isArabic) "ملخص الإحصاءات الفعلية" else "Live Activity Summary",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                    summaryPairs.forEach { (label, value) ->
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Text(label, style = MaterialTheme.typography.bodyMedium)
                                            Text(value, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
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
