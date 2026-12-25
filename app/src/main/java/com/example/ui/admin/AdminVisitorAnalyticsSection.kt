package com.example.ui.admin

import android.app.DatePickerDialog
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CleaningServices
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material.icons.filled.Radio
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.TableChart
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.AnalyticsAdminUiState
import com.example.data.TimeDateFormatter
import com.example.data.VisitorAnalyticsController
import com.example.data.VisitorReportExporter
import com.example.model.AnalyticsPeriod
import com.example.model.AnonymizedVisitRow
import com.example.model.LabelCountItem
import com.example.model.TimeSeriesPoint
import com.example.model.VisitorAnalyticsAggregator
import com.example.model.VisitorDashboardSnapshot
import com.example.model.VisitorSectionNames
import com.example.data.LocalUse24Hour
import com.example.ui.MainViewModel
import com.example.ui.UiState
import com.example.ui.appStrings
import java.util.Calendar
import java.util.Locale

@Composable
fun AdminVisitorAnalyticsSection(
    viewModel: MainViewModel,
    analyticsController: VisitorAnalyticsController
) {
    val strings = appStrings()
    val isAr = strings.isArabic
    val use24Hour = LocalUse24Hour.current
    val context = LocalContext.current

    val adminState by analyticsController.adminState.collectAsStateWithLifecycle()
    val selectedPeriod by analyticsController.selectedPeriod.collectAsStateWithLifecycle()
    val customStart by analyticsController.customStartDate.collectAsStateWithLifecycle()
    val customEnd by analyticsController.customEndDate.collectAsStateWithLifecycle()
    val isRefreshing by analyticsController.isRefreshing.collectAsStateWithLifecycle()
    val pendingQueueCount by analyticsController.pendingQueueCount.collectAsStateWithLifecycle()
    val staleCleaned by analyticsController.staleCleanedCount.collectAsStateWithLifecycle()
    val surahsState by viewModel.surahsState.collectAsStateWithLifecycle()
    val loadedSurahs = (surahsState as? UiState.Success)?.data.orEmpty()

    val surahLookup: (Int) -> String = { num ->
        val found = loadedSurahs.firstOrNull { it.number == num }
        if (found != null) {
            if (isAr) found.nameAr else found.nameEn
        } else {
            if (isAr) "سورة $num" else "Surah $num"
        }
    }

    DisposableEffect(analyticsController, isAr) {
        analyticsController.startAdminObservation(isArabic = isAr, surahNameLookup = surahLookup)
        onDispose { analyticsController.stopAdminObservation() }
    }

    LaunchedEffect(staleCleaned) {
        if (staleCleaned != null) {
            val msg = if (isAr) "تم تنظيف $staleCleaned سجل حضور منتهٍ."
            else "Cleaned $staleCleaned stale presence records."
            viewModel.showToast(msg)
            analyticsController.clearStaleNotice()
        }
    }

    fun pickDate(initial: String, onPicked: (String) -> Unit) {
        val cal = Calendar.getInstance()
        val parts = initial.split("-")
        if (parts.size == 3) {
            cal.set(
                parts[0].toIntOrNull() ?: cal.get(Calendar.YEAR),
                (parts[1].toIntOrNull() ?: (cal.get(Calendar.MONTH) + 1)) - 1,
                parts[2].toIntOrNull() ?: cal.get(Calendar.DAY_OF_MONTH)
            )
        }
        DatePickerDialog(
            context,
            { _, y, m, d ->
                onPicked(String.format(Locale.US, "%04d-%02d-%02d", y, m + 1, d))
            },
            cal.get(Calendar.YEAR),
            cal.get(Calendar.MONTH),
            cal.get(Calendar.DAY_OF_MONTH)
        ).show()
    }

    val emeraldDeep = MaterialTheme.colorScheme.primary
    val goldAccent = MaterialTheme.colorScheme.secondary

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.testTag("admin_visitor_analytics_list")
    ) {
        // Honest Architecture / Data-Scope Notice
        item {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f)),
                border = BorderStroke(1.dp, goldAccent.copy(alpha = 0.45f))
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Icon(
                        Icons.Filled.Info,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.size(20.dp).padding(top = 2.dp)
                    )
                    Text(
                        text = if (isAr) {
                            "مصدر البيانات الفعلي: نبضات حضور Cloud Firestore كل 60 ثانية (مهلة خمول 3 دقائق) بدلاً من RTDB onDisconnect غير المهيأ في هذه البيئة. تُحتسب الإحصائيات السحابية للمستخدمين المسجلين والموافقين فقط دون أي أرقام وهمية أو موقع GPS. أحداث الزائر (Guest) تبقى في قائمة محلية ($pendingQueueCount) حتى تسجيل الدخول الاختياري."
                        } else {
                            "Live source: Cloud Firestore presence heartbeat every 60s (3-min idle TTL) instead of RTDB onDisconnect (unprovisioned in this environment). Cloud stats reflect consenting signed-in users with zero fake figures and zero GPS. Guest events stay queued locally ($pendingQueueCount) until optional Sign-In."
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSecondaryContainer
                    )
                }
            }
        }

        when (val state = adminState) {
            AnalyticsAdminUiState.Idle, AnalyticsAdminUiState.Loading -> {
                item {
                    Card(
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(32.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            CircularProgressIndicator(color = emeraldDeep)
                            Text(
                                if (isAr) "جارٍ تحميل إحصائيات الزوار الفعلية..." else "Loading live visitor analytics...",
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }
                    }
                }
            }
            is AnalyticsAdminUiState.Error -> {
                item {
                    Card(
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer),
                        modifier = Modifier.fillMaxWidth().testTag("analytics_error_card")
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(Icons.Filled.ErrorOutline, contentDescription = null, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(36.dp))
                            Text(
                                if (isAr) state.messageAr else state.messageEn,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onErrorContainer
                            )
                            Button(
                                onClick = { analyticsController.refreshAdminDashboard(isAr, surahLookup) },
                                modifier = Modifier.heightIn(min = 48.dp).testTag("analytics_retry_btn")
                            ) {
                                Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(if (isAr) "إعادة المحاولة" else "Retry")
                            }
                        }
                    }
                }
            }
            is AnalyticsAdminUiState.Success -> {
                val snap = state.snapshot

                // Hero Live Online Card (Emerald & Gold)
                item {
                    LiveOnlineHeroCard(
                        snapshot = snap,
                        isArabic = isAr,
                        use24Hour = use24Hour,
                        isRefreshing = isRefreshing,
                        onRefresh = { analyticsController.refreshAdminDashboard(isAr, surahLookup) },
                        onCleanStale = { analyticsController.cleanStalePresence() }
                    )
                }

                // Period Filter & Custom Date Range
                item {
                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                if (isAr) "النطاق الزمني للتقارير والرسوم" else "Report & Chart Period",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                items(AnalyticsPeriod.entries) { period ->
                                    FilterChip(
                                        selected = selectedPeriod == period,
                                        onClick = { analyticsController.selectPeriod(period) },
                                        label = {
                                            Text(if (isAr) period.labelAr else period.labelEn, style = MaterialTheme.typography.labelSmall)
                                        },
                                        modifier = Modifier.heightIn(min = 48.dp).testTag("analytics_period_${period.key}")
                                    )
                                }
                            }
                            if (selectedPeriod == AnalyticsPeriod.CUSTOM) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    OutlinedButton(
                                        onClick = {
                                            pickDate(customStart) { picked ->
                                                analyticsController.setCustomDateRange(picked, customEnd)
                                            }
                                        },
                                        modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("analytics_custom_start_btn")
                                    ) {
                                        Icon(Icons.Filled.DateRange, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text(customStart, style = MaterialTheme.typography.labelSmall)
                                    }
                                    OutlinedButton(
                                        onClick = {
                                            pickDate(customEnd) { picked ->
                                                analyticsController.setCustomDateRange(customStart, picked)
                                            }
                                        },
                                        modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("analytics_custom_end_btn")
                                    ) {
                                        Icon(Icons.Filled.DateRange, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text(customEnd, style = MaterialTheme.typography.labelSmall)
                                    }
                                }
                            }
                        }
                    }
                }

                // Export Actions Row (CSV & PDF)
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = {
                                runCatching {
                                    VisitorReportExporter.shareCsv(context, snap, isAr, use24Hour)
                                }.onFailure {
                                    viewModel.showToast(if (isAr) "تعذّر تصدير CSV" else "Failed to export CSV")
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = emeraldDeep),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("analytics_export_csv_btn")
                        ) {
                            Icon(Icons.Filled.TableChart, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(if (isAr) "تصدير CSV" else "Export CSV", maxLines = 1)
                        }
                        OutlinedButton(
                            onClick = {
                                runCatching {
                                    VisitorReportExporter.sharePdf(context, snap, isAr, use24Hour)
                                }.onFailure {
                                    viewModel.showToast(if (isAr) "تعذّر تصدير PDF" else "Failed to export PDF")
                                }
                            },
                            border = BorderStroke(1.5.dp, goldAccent),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("analytics_export_pdf_btn")
                        ) {
                            Icon(Icons.Filled.PictureAsPdf, contentDescription = null, tint = goldAccent, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(if (isAr) "تصدير PDF" else "Export PDF", color = emeraldDeep, maxLines = 1)
                        }
                    }
                }

                // Explicit Empty State Notice (never display fake stats)
                if (!snap.hasAnyCloudData) {
                    item {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            modifier = Modifier.fillMaxWidth().testTag("analytics_empty_notice")
                        ) {
                            Text(
                                text = if (isAr) {
                                    "لا توجد بيانات زوار سحابية مسجّلة حتى الآن. جميع القيم الحالية أصفار حقيقية بانتظار نشاط المستخدمين المسجّلين والموافقين."
                                } else {
                                    "No cloud visitor data recorded yet. All values are genuine zeros awaiting consenting signed-in user activity."
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(14.dp)
                            )
                        }
                    }
                }

                // 12 KPI Cards Grid (3x4 pairs of rows of 2)
                item {
                    KpiGridSection(snapshot = snap, isArabic = isAr)
                }

                // Trend Chart (Canvas)
                item {
                    VisitorTrendChartCard(
                        points = snap.timeSeries,
                        isArabic = isAr,
                        primaryColor = emeraldDeep,
                        secondaryColor = goldAccent
                    )
                }

                // App Usage Breakdown
                item {
                    UsageMetricsCard(snapshot = snap, isArabic = isAr)
                }

                // Top Lists
                item {
                    TopRankingCard(
                        title = if (isAr) "أكثر الأقسام زيارة" else "Most Visited Sections",
                        items = snap.topSections,
                        isArabic = isAr
                    )
                }
                item {
                    TopRankingCard(
                        title = if (isAr) "أكثر القراء استماعاً" else "Top Reciters",
                        items = snap.topReciters,
                        isArabic = isAr
                    )
                }
                item {
                    TopRankingCard(
                        title = if (isAr) "أكثر السور قراءةً واستماعاً" else "Top Surahs Read & Played",
                        items = snap.topSurahs,
                        isArabic = isAr
                    )
                }

                // New vs Returning & Distributions
                item {
                    NewVsReturningCard(
                        newCount = snap.newVisitors,
                        returningCount = snap.returningVisitors,
                        isArabic = isAr
                    )
                }
                item {
                    TopRankingCard(
                        title = if (isAr) "توزيع الدول (رمز لغة الجهاز بدون GPS)" else "Country Distribution (Locale Code, No GPS)",
                        items = snap.countryDistribution,
                        isArabic = isAr
                    )
                }
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(Modifier.weight(1f)) {
                            TopRankingCard(
                                title = if (isAr) "النظام" else "Platform",
                                items = snap.platformDistribution,
                                isArabic = isAr
                            )
                        }
                        Box(Modifier.weight(1f)) {
                            TopRankingCard(
                                title = if (isAr) "الإصدارات" else "Versions",
                                items = snap.appVersionDistribution,
                                isArabic = isAr
                            )
                        }
                    }
                }

                // Anonymized Visit Log (Zero PII)
                item {
                    AnonymizedVisitLogCard(
                        rows = snap.recentVisitsLog,
                        isArabic = isAr,
                        use24Hour = use24Hour
                    )
                }

                item { Spacer(Modifier.height(24.dp)) }
            }
        }
    }
}

@Composable
private fun LiveOnlineHeroCard(
    snapshot: VisitorDashboardSnapshot,
    isArabic: Boolean,
    use24Hour: Boolean,
    isRefreshing: Boolean,
    onRefresh: () -> Unit,
    onCleanStale: () -> Unit
) {
    val pulseTransition = rememberInfiniteTransition(label = "live_pulse")
    val dotAlpha by pulseTransition.animateFloat(
        initialValue = 0.35f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(900), RepeatMode.Reverse),
        label = "pulse_alpha"
    )
    val emerald = MaterialTheme.colorScheme.primary
    val gold = MaterialTheme.colorScheme.secondary

    Card(
        shape = RoundedCornerShape(24.dp),
        border = BorderStroke(1.5.dp, gold.copy(alpha = 0.6f)),
        colors = CardDefaults.cardColors(containerColor = Color.Transparent),
        modifier = Modifier.fillMaxWidth().testTag("analytics_live_hero_card")
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.linearGradient(
                        listOf(emerald, emerald.copy(alpha = 0.85f))
                    )
                )
                .padding(18.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(11.dp)
                                .alpha(if (snapshot.liveOnlineCount > 0) dotAlpha else 0.45f)
                                .clip(CircleShape)
                                .background(if (snapshot.liveOnlineCount > 0) Color(0xFF4ADE80) else gold.copy(alpha = 0.7f))
                        )
                        Text(
                            text = if (isArabic) "الزوار المتصلون الآن (Live)" else "Live Online Visitors",
                            style = MaterialTheme.typography.titleSmall,
                            color = Color.White,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    Row {
                        IconButton(
                            onClick = onCleanStale,
                            modifier = Modifier.size(48.dp).testTag("analytics_clean_stale_btn")
                        ) {
                            Icon(
                                Icons.Filled.CleaningServices,
                                contentDescription = if (isArabic) "تنظيف السجلات المنتهية" else "Clean stale presence",
                                tint = gold
                            )
                        }
                        IconButton(
                            onClick = onRefresh,
                            enabled = !isRefreshing,
                            modifier = Modifier.size(48.dp).testTag("analytics_refresh_btn")
                        ) {
                            if (isRefreshing) {
                                CircularProgressIndicator(color = Color.White, strokeWidth = 2.dp, modifier = Modifier.size(20.dp))
                            } else {
                                Icon(
                                    Icons.Filled.Refresh,
                                    contentDescription = if (isArabic) "تحديث الإحصائيات" else "Refresh analytics",
                                    tint = Color.White
                                )
                            }
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.Bottom,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = snapshot.liveOnlineCount.toString(),
                        style = MaterialTheme.typography.displayMedium,
                        color = Color.White,
                        fontWeight = FontWeight.ExtraBold,
                        modifier = Modifier.testTag("analytics_live_count_text")
                    )
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = Color.White.copy(alpha = 0.14f),
                        border = BorderStroke(1.dp, gold.copy(alpha = 0.7f))
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = if (isArabic) "أعلى ذروة متزامنة" else "Peak Concurrent",
                                style = MaterialTheme.typography.labelSmall,
                                color = gold
                            )
                            Text(
                                text = snapshot.peakConcurrent.toString(),
                                style = MaterialTheme.typography.titleMedium,
                                color = Color.White,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }

                val lastUpdatedText = TimeDateFormatter.formatEpochDateTime(
                    epochMs = snapshot.lastUpdatedAtMs,
                    use24Hour = use24Hour,
                    isArabic = isArabic,
                    includeSeconds = true
                )
                Text(
                    text = if (isArabic) "آخر تحديث: $lastUpdatedText" else "Last updated: $lastUpdatedText",
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White.copy(alpha = 0.84f)
                )
            }
        }
    }
}

@Composable
private fun KpiGridSection(snapshot: VisitorDashboardSnapshot, isArabic: Boolean) {
    val items = listOf(
        Triple(if (isArabic) "المتصلون الآن" else "Live Now", snapshot.liveOnlineCount.toString(), "kpi_live"),
        Triple(if (isArabic) "إجمالي الفريدين" else "Total Unique", snapshot.totalUniqueVisitors.toString(), "kpi_total_unique"),
        Triple(if (isArabic) "زوار اليوم" else "Today", snapshot.todayUniqueVisitors.toString(), "kpi_today"),
        Triple(if (isArabic) "زوار أمس" else "Yesterday", snapshot.yesterdayUniqueVisitors.toString(), "kpi_yesterday"),
        Triple(if (isArabic) "هذا الأسبوع" else "This Week", snapshot.weekUniqueVisitors.toString(), "kpi_week"),
        Triple(if (isArabic) "هذا الشهر" else "This Month", snapshot.monthUniqueVisitors.toString(), "kpi_month"),
        Triple(if (isArabic) "هذه السنة" else "This Year", snapshot.yearUniqueVisitors.toString(), "kpi_year"),
        Triple(if (isArabic) "زوار جدد" else "New Visitors", snapshot.newVisitors.toString(), "kpi_new"),
        Triple(if (isArabic) "زوار عائدون" else "Returning", snapshot.returningVisitors.toString(), "kpi_returning"),
        Triple(if (isArabic) "عدد الجلسات" else "Sessions", snapshot.totalSessions.toString(), "kpi_sessions"),
        Triple(
            if (isArabic) "متوسط مدة الجلسة" else "Avg Session",
            VisitorAnalyticsAggregator.formatDuration(snapshot.avgSessionDurationSec, isArabic),
            "kpi_avg_duration"
        ),
        Triple(if (isArabic) "أعلى ذروة متزامنة" else "Peak Online", snapshot.peakConcurrent.toString(), "kpi_peak")
    )

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        items.chunked(2).forEach { pair ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                pair.forEach { (label, value, tag) ->
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.weight(1f).testTag(tag)
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = value,
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun VisitorTrendChartCard(
    points: List<TimeSeriesPoint>,
    isArabic: Boolean,
    primaryColor: Color,
    secondaryColor: Color
) {
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth().testTag("analytics_trend_chart_card")
    ) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    if (isArabic) "اتجاه الزوار والجلسات" else "Visitors & Sessions Trend",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                    LegendDot(color = primaryColor, text = if (isArabic) "فريدون" else "Unique")
                    LegendDot(color = secondaryColor, text = if (isArabic) "جلسات" else "Sessions")
                }
            }

            if (points.isEmpty()) {
                Text(
                    if (isArabic) "لا توجد نقاط زمنية في هذا النطاق." else "No data points in this range.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                val maxVal = points.maxOf { maxOf(it.uniqueVisitors, it.sessions) }.coerceAtLeast(1)
                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(170.dp)
                        .padding(top = 8.dp, bottom = 4.dp)
                ) {
                    val w = size.width
                    val h = size.height
                    val count = points.size.coerceAtLeast(1)
                    val slotW = w / count.toFloat()
                    val barW = (slotW * 0.56f).coerceAtMost(28.dp.toPx())

                    // Subtle baseline grid lines
                    val gridColor = Color.Gray.copy(alpha = 0.18f)
                    for (i in 0..3) {
                        val y = h * (i / 3f)
                        drawLine(gridColor, Offset(0f, y), Offset(w, y), strokeWidth = 1f)
                    }

                    // Bars for Unique Visitors + line path for Sessions
                    val linePath = Path()
                    points.forEachIndexed { idx, pt ->
                        val cx = slotW * idx + slotW / 2f
                        val barH = (pt.uniqueVisitors.toFloat() / maxVal.toFloat()) * (h - 6f)
                        drawRoundRect(
                            color = primaryColor.copy(alpha = 0.85f),
                            topLeft = Offset(cx - barW / 2f, h - barH),
                            size = Size(barW, barH.coerceAtLeast(2f)),
                            cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
                        )

                        val lineY = h - (pt.sessions.toFloat() / maxVal.toFloat()) * (h - 6f)
                        if (idx == 0) linePath.moveTo(cx, lineY) else linePath.lineTo(cx, lineY)
                    }
                    drawPath(
                        path = linePath,
                        color = secondaryColor,
                        style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round)
                    )
                    points.forEachIndexed { idx, pt ->
                        val cx = slotW * idx + slotW / 2f
                        val lineY = h - (pt.sessions.toFloat() / maxVal.toFloat()) * (h - 6f)
                        drawCircle(color = secondaryColor, radius = 3.5.dp.toPx(), center = Offset(cx, lineY))
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(points.first().label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    if (points.size > 2) {
                        Text(points[points.size / 2].label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Text(points.last().label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}

@Composable
private fun LegendDot(color: Color, text: String) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        Box(Modifier.size(8.dp).clip(CircleShape).background(color))
        Text(text, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun UsageMetricsCard(snapshot: VisitorDashboardSnapshot, isArabic: Boolean) {
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(
                if (isArabic) "إحصائيات الاستخدام" else "App Usage Statistics",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold
            )
            UsageRow(Icons.Filled.TouchApp, if (isArabic) "مرات فتح التطبيق" else "App Opens", snapshot.appOpensCount)
            UsageRow(Icons.Filled.MenuBook, if (isArabic) "قراءة القرآن الكريم" else "Quran Reads", snapshot.quranReadsCount)
            UsageRow(Icons.Filled.PlayCircle, if (isArabic) "تشغيل التلاوات" else "Recitation Plays", snapshot.recitationPlaysCount)
            UsageRow(Icons.Filled.Radio, if (isArabic) "استخدام الإذاعة الإسلامية" else "Radio Plays", snapshot.radioPlaysCount)
            UsageRow(Icons.Filled.Download, if (isArabic) "تنزيلات الملفات" else "File Downloads", snapshot.fileDownloadsCount)
        }
    }
}

@Composable
private fun UsageRow(icon: ImageVector, label: String, count: Int) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
            Text(label, style = MaterialTheme.typography.bodySmall)
        }
        Text(count.toString(), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
    }
}

@Composable
private fun NewVsReturningCard(newCount: Int, returningCount: Int, isArabic: Boolean) {
    val total = (newCount + returningCount).coerceAtLeast(1)
    val newRatio = newCount.toFloat() / total.toFloat()
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                if (isArabic) "نسبة الزوار الجدد والعائدين" else "New vs Returning Visitors",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold
            )
            LinearProgressIndicator(
                progress = { if (newCount + returningCount == 0) 0f else newRatio },
                modifier = Modifier.fillMaxWidth().height(10.dp).clip(RoundedCornerShape(8.dp)),
                color = MaterialTheme.colorScheme.primary,
                trackColor = MaterialTheme.colorScheme.secondary.copy(alpha = 0.55f)
            )
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(
                    if (isArabic) "جدد: $newCount (${(newRatio * 100).toInt()}%)" else "New: $newCount (${(newRatio * 100).toInt()}%)",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.SemiBold
                )
                val retPct = if (newCount + returningCount == 0) 0 else (100 - (newRatio * 100).toInt())
                Text(
                    if (isArabic) "عائدون: $returningCount ($retPct%)" else "Returning: $returningCount ($retPct%)",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.secondary,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}

@Composable
private fun TopRankingCard(
    title: String,
    items: List<LabelCountItem>,
    isArabic: Boolean
) {
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            if (items.isEmpty()) {
                Text(
                    if (isArabic) "لا توجد بيانات بعد" else "No data yet",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                items.forEach { item ->
                    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(item.label, style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                            Spacer(Modifier.width(6.dp))
                            Text(item.count.toString(), style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                        }
                        LinearProgressIndicator(
                            progress = { item.share },
                            modifier = Modifier.fillMaxWidth().height(5.dp).clip(RoundedCornerShape(4.dp)),
                            color = MaterialTheme.colorScheme.primary,
                            trackColor = MaterialTheme.colorScheme.surfaceContainerHigh
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AnonymizedVisitLogCard(
    rows: List<AnonymizedVisitRow>,
    isArabic: Boolean,
    use24Hour: Boolean
) {
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth().testTag("analytics_recent_log_card")
    ) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                if (isArabic) "سجل الزيارات المجمّع (بدون بيانات شخصية)" else "Aggregated Visits Log (Zero PII)",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold
            )
            if (rows.isEmpty()) {
                Text(
                    if (isArabic) "لا توجد جلسات مسجّلة في هذه الفترة." else "No sessions recorded in this period.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                rows.take(12).forEachIndexed { idx, row ->
                    val timeLabel = TimeDateFormatter.formatEpochDateTime(
                        epochMs = row.startedAtMs,
                        use24Hour = use24Hour,
                        isArabic = isArabic
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(
                                "${VisitorSectionNames.label(row.sectionKey, isArabic)} • ${row.platform.uppercase(Locale.US)} v${row.appVersion}",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                if (row.countryCode.isNotBlank()) "$timeLabel • ${row.countryCode}" else timeLabel,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = MaterialTheme.colorScheme.primaryContainer
                        ) {
                            Text(
                                VisitorAnalyticsAggregator.formatDuration(row.durationSec, isArabic),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }
                    if (idx < rows.take(12).lastIndex) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                }
            }
        }
    }
}
