package com.example.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone
import kotlin.math.max
import kotlin.math.roundToLong

enum class VisitorEventType(val key: String, val labelAr: String, val labelEn: String) {
    APP_OPEN("app_open", "فتح التطبيق", "App Open"),
    SECTION_VIEW("section_view", "زيارة قسم", "Section View"),
    QURAN_READ("quran_read", "قراءة قرآن", "Quran Read"),
    RECITATION_PLAY("recitation_play", "تشغيل تلاوة", "Recitation Play"),
    RADIO_PLAY("radio_play", "تشغيل إذاعة", "Radio Play"),
    FILE_DOWNLOAD("file_download", "تنزيل ملف", "File Download");

    companion object {
        val ALL_KEYS: Set<String> = entries.map { it.key }.toSet()
        fun fromKey(key: String): VisitorEventType? = entries.firstOrNull { it.key == key }
    }
}

enum class AnalyticsPeriod(val key: String, val labelAr: String, val labelEn: String) {
    DAILY("daily", "يومي", "Daily"),
    WEEKLY("weekly", "أسبوعي", "Weekly"),
    MONTHLY("monthly", "شهري", "Monthly"),
    YEARLY("yearly", "سنوي", "Yearly"),
    CUSTOM("custom", "مخصص", "Custom")
}

object VisitorSectionNames {
    fun label(sectionKey: String, isArabic: Boolean): String = when (sectionKey) {
        "home" -> if (isArabic) "الرئيسية" else "Home"
        "quran" -> if (isArabic) "القرآن الكريم" else "Quran"
        "mushaf_reader" -> if (isArabic) "المصحف" else "Mushaf Reader"
        "prayer" -> if (isArabic) "مواقيت الصلاة" else "Prayer Times"
        "azkar" -> if (isArabic) "الأذكار والتسبيح" else "Azkar & Tasbih"
        "more" -> if (isArabic) "المزيد" else "More"
        "audio_library" -> if (isArabic) "مكتبة القراء" else "Audio Library"
        "radio" -> if (isArabic) "الإذاعة الإسلامية" else "Islamic Radio"
        "imsakiyah" -> if (isArabic) "الإمساكية" else "Imsakiyah"
        "adhan_settings" -> if (isArabic) "إعدادات الأذان" else "Adhan Settings"
        "diagnostics" -> if (isArabic) "التشخيص" else "Diagnostics"
        "hifz" -> if (isArabic) "الحفظ والمراجعة" else "Hifz & Review"
        "tafsir" -> if (isArabic) "مركز التفاسير" else "Tafsir Hub"
        "calendar" -> if (isArabic) "التقويم الهجري" else "Hijri Calendar"
        "deeds" -> if (isArabic) "الأعمال الصالحة" else "Good Deeds"
        "assistant" -> if (isArabic) "المساعد القرآني" else "Quran Assistant"
        else -> sectionKey.ifBlank { if (isArabic) "غير محدد" else "Unknown" }
    }
}

@Keep
@IgnoreExtraProperties
data class VisitorPresenceDoc(
    @DocumentId val id: String = "",
    val installId: String = "",
    val userId: String = "",
    val online: Boolean = false,
    val sessionStartedAtMs: Long = 0L,
    val lastActiveAtMs: Long = 0L,
    val activeSection: String = "home",
    val platform: String = "android",
    val appVersion: String = "1.0",
    val countryCode: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class VisitorInstallDoc(
    @DocumentId val id: String = "",
    val installId: String = "",
    val userId: String = "",
    val firstSeenAtMs: Long = 0L,
    val firstSeenDateKey: String = "",
    val lastSeenAtMs: Long = 0L,
    val lastSeenDateKey: String = "",
    val isReturning: Boolean = false,
    val platform: String = "android",
    val appVersion: String = "1.0",
    val countryCode: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class VisitorSessionDoc(
    @DocumentId val id: String = "",
    val sessionId: String = "",
    val installId: String = "",
    val userId: String = "",
    val dateKey: String = "",
    val startedAtMs: Long = 0L,
    val endedAtMs: Long = 0L,
    val durationSec: Long = 0L,
    val entrySection: String = "home",
    val platform: String = "android",
    val appVersion: String = "1.0",
    val countryCode: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class VisitorEventDoc(
    @DocumentId val id: String = "",
    val eventId: String = "",
    val installId: String = "",
    val userId: String = "",
    val eventType: String = VisitorEventType.APP_OPEN.key,
    val dateKey: String = "",
    val timestampMs: Long = 0L,
    val sectionKey: String = "",
    val reciterName: String = "",
    val surahNumber: Long = 0L,
    val platform: String = "android",
    val appVersion: String = "1.0",
    val countryCode: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AnalyticsMetaDoc(
    @DocumentId val id: String = "global",
    val peakConcurrent: Long = 0L,
    val peakConcurrentAtMs: Long = 0L,
    val totalUniqueSinceLaunch: Long = 0L,
    val updatedBy: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

data class LabelCountItem(
    val key: String,
    val label: String,
    val count: Int,
    val share: Float = 0f
)

data class TimeSeriesPoint(
    val bucketKey: String,
    val label: String,
    val uniqueVisitors: Int,
    val sessions: Int
)

data class AnonymizedVisitRow(
    val id: String,
    val dateKey: String,
    val startedAtMs: Long,
    val durationSec: Long,
    val sectionKey: String,
    val platform: String,
    val appVersion: String,
    val countryCode: String
)

data class VisitorDashboardSnapshot(
    val liveOnlineCount: Int = 0,
    val peakConcurrent: Int = 0,
    val peakConcurrentAtMs: Long = 0L,
    val totalUniqueVisitors: Int = 0,
    val todayUniqueVisitors: Int = 0,
    val yesterdayUniqueVisitors: Int = 0,
    val weekUniqueVisitors: Int = 0,
    val monthUniqueVisitors: Int = 0,
    val yearUniqueVisitors: Int = 0,
    val newVisitors: Int = 0,
    val returningVisitors: Int = 0,
    val totalSessions: Int = 0,
    val avgSessionDurationSec: Long = 0L,
    val appOpensCount: Int = 0,
    val quranReadsCount: Int = 0,
    val recitationPlaysCount: Int = 0,
    val radioPlaysCount: Int = 0,
    val fileDownloadsCount: Int = 0,
    val topSections: List<LabelCountItem> = emptyList(),
    val topReciters: List<LabelCountItem> = emptyList(),
    val topSurahs: List<LabelCountItem> = emptyList(),
    val countryDistribution: List<LabelCountItem> = emptyList(),
    val platformDistribution: List<LabelCountItem> = emptyList(),
    val appVersionDistribution: List<LabelCountItem> = emptyList(),
    val timeSeries: List<TimeSeriesPoint> = emptyList(),
    val recentVisitsLog: List<AnonymizedVisitRow> = emptyList(),
    val period: AnalyticsPeriod = AnalyticsPeriod.WEEKLY,
    val customStartDateKey: String = "",
    val customEndDateKey: String = "",
    val lastUpdatedAtMs: Long = 0L,
    val hasAnyCloudData: Boolean = false
)

object VisitorAnalyticsValidator {
    private val ID_REGEX = Regex("^[a-zA-Z0-9_\\-]+$")
    private val DATE_KEY_REGEX = Regex("^[0-9]{4}-[0-9]{2}-[0-9]{2}$")
    private val COUNTRY_REGEX = Regex("^[A-Z]{2}$")
    val VALID_PLATFORMS = setOf("android", "ios")

    fun isValidId(id: String): Boolean = id.length in 1..128 && ID_REGEX.matches(id)
    fun isValidDateKey(dateKey: String): Boolean = DATE_KEY_REGEX.matches(dateKey)
    fun sanitizeCountryCode(raw: String): String {
        val upper = raw.trim().uppercase(Locale.US)
        return if (COUNTRY_REGEX.matches(upper)) upper else ""
    }

    fun sanitizeText(raw: String, maxLen: Int): String =
        raw.trim().replace("\n", " ").replace("\r", " ").take(maxLen)

    fun sanitizeId(raw: String, fallbackPrefix: String): String {
        val cleaned = raw.trim().lowercase(Locale.US)
            .replace(Regex("[^a-z0-9_\\-]+"), "_")
            .trim('_', '-')
            .take(80)
        return if (isValidId(cleaned)) cleaned else "${fallbackPrefix}_${System.currentTimeMillis()}"
    }

    fun dateKeyFor(epochMs: Long, tz: TimeZone = TimeZone.getDefault()): String {
        val cal = Calendar.getInstance(tz).apply { timeInMillis = epochMs }
        val y = cal.get(Calendar.YEAR)
        val m = cal.get(Calendar.MONTH) + 1
        val d = cal.get(Calendar.DAY_OF_MONTH)
        return String.format(Locale.US, "%04d-%02d-%02d", y, m, d)
    }
}

object VisitorAnalyticsAggregator {
    const val PRESENCE_ACTIVE_TTL_MS = 3L * 60L * 1000L // 3 minutes without heartbeat => offline
    const val HEARTBEAT_INTERVAL_MS = 60L * 1000L // 60 seconds foreground heartbeat
    const val MAX_SESSION_DURATION_SEC = 12L * 3600L // cap runaway sessions at 12h

    fun computeLiveOnlineIds(
        presenceDocs: List<VisitorPresenceDoc>,
        nowMs: Long,
        ttlMs: Long = PRESENCE_ACTIVE_TTL_MS
    ): Set<String> = presenceDocs
        .asSequence()
        .filter { doc ->
            doc.online &&
                doc.installId.isNotBlank() &&
                doc.lastActiveAtMs > 0L &&
                nowMs - doc.lastActiveAtMs <= ttlMs &&
                doc.lastActiveAtMs <= nowMs + 60_000L
        }
        .map { it.installId }
        .toSet()

    fun computeStalePresenceIds(
        presenceDocs: List<VisitorPresenceDoc>,
        nowMs: Long,
        staleThresholdMs: Long = 24L * 3600L * 1000L
    ): List<String> = presenceDocs
        .filter { doc ->
            doc.id.isNotBlank() &&
                (!doc.online || doc.lastActiveAtMs <= 0L || nowMs - doc.lastActiveAtMs > staleThresholdMs)
        }
        .map { it.id }

    fun computeDashboard(
        presenceDocs: List<VisitorPresenceDoc>,
        installDocs: List<VisitorInstallDoc>,
        sessionDocs: List<VisitorSessionDoc>,
        eventDocs: List<VisitorEventDoc>,
        metaDoc: AnalyticsMetaDoc?,
        period: AnalyticsPeriod,
        customStartDateKey: String = "",
        customEndDateKey: String = "",
        nowMs: Long = System.currentTimeMillis(),
        tz: TimeZone = TimeZone.getDefault(),
        surahNameLookup: (Int) -> String = { "سورة $it" },
        isArabic: Boolean = true
    ): VisitorDashboardSnapshot {
        val todayKey = VisitorAnalyticsValidator.dateKeyFor(nowMs, tz)
        val yesterdayKey = VisitorAnalyticsValidator.dateKeyFor(nowMs - 86_400_000L, tz)
        val weekStartKey = VisitorAnalyticsValidator.dateKeyFor(nowMs - 6L * 86_400_000L, tz)
        val monthPrefix = todayKey.take(7) // YYYY-MM
        val yearPrefix = todayKey.take(4) // YYYY

        val liveIds = computeLiveOnlineIds(presenceDocs, nowMs)
        val liveCount = liveIds.size
        val peakFromMeta = (metaDoc?.peakConcurrent ?: 0L).toInt().coerceAtLeast(0)
        val peakConcurrent = max(liveCount, peakFromMeta)
        val peakAtMs = if (liveCount > peakFromMeta && liveCount > 0) nowMs else (metaDoc?.peakConcurrentAtMs ?: 0L)

        // Deduplicate installs by installId keeping earliest firstSeen and latest lastSeen
        val mergedInstalls = installDocs
            .filter { it.installId.isNotBlank() }
            .groupBy { it.installId }
            .mapValues { (_, list) ->
                val earliest = list.minByOrNull { it.firstSeenAtMs.takeIf { ts -> ts > 0L } ?: Long.MAX_VALUE }!!
                val latest = list.maxByOrNull { it.lastSeenAtMs }!!
                latest.copy(
                    firstSeenAtMs = earliest.firstSeenAtMs,
                    firstSeenDateKey = earliest.firstSeenDateKey.ifBlank { latest.firstSeenDateKey },
                    isReturning = list.any { it.isReturning } ||
                        (earliest.firstSeenDateKey.isNotBlank() && latest.lastSeenDateKey.isNotBlank() && earliest.firstSeenDateKey != latest.lastSeenDateKey)
                )
            }

        // Deduplicate sessions by sessionId
        val dedupSessions = sessionDocs
            .filter { it.sessionId.isNotBlank() && VisitorAnalyticsValidator.isValidDateKey(it.dateKey) }
            .associateBy { it.sessionId }
            .values
            .toList()

        // Deduplicate events by eventId
        val dedupEvents = eventDocs
            .filter { it.eventId.isNotBlank() && VisitorAnalyticsValidator.isValidDateKey(it.dateKey) }
            .associateBy { it.eventId }
            .values
            .toList()

        // Collect all active installIds per dateKey from installs, sessions, and events
        val installsByDate = mutableMapOf<String, MutableSet<String>>()
        mergedInstalls.values.forEach { inst ->
            if (VisitorAnalyticsValidator.isValidDateKey(inst.firstSeenDateKey)) {
                installsByDate.getOrPut(inst.firstSeenDateKey) { mutableSetOf() }.add(inst.installId)
            }
            if (VisitorAnalyticsValidator.isValidDateKey(inst.lastSeenDateKey)) {
                installsByDate.getOrPut(inst.lastSeenDateKey) { mutableSetOf() }.add(inst.installId)
            }
        }
        dedupSessions.forEach { s ->
            if (s.installId.isNotBlank()) {
                installsByDate.getOrPut(s.dateKey) { mutableSetOf() }.add(s.installId)
            }
        }
        dedupEvents.forEach { e ->
            if (e.installId.isNotBlank()) {
                installsByDate.getOrPut(e.dateKey) { mutableSetOf() }.add(e.installId)
            }
        }

        val allUniqueInstallIds = buildSet {
            addAll(mergedInstalls.keys)
            dedupSessions.mapNotNull { it.installId.takeIf(String::isNotBlank) }.forEach(::add)
            dedupEvents.mapNotNull { it.installId.takeIf(String::isNotBlank) }.forEach(::add)
        }

        val totalUnique = max(
            allUniqueInstallIds.size,
            (metaDoc?.totalUniqueSinceLaunch ?: 0L).toInt().coerceAtLeast(0)
        )
        val todayUnique = installsByDate[todayKey]?.size ?: 0
        val yesterdayUnique = installsByDate[yesterdayKey]?.size ?: 0
        val weekUnique = installsByDate.filterKeys { it in weekStartKey..todayKey }.values.flatten().toSet().size
        val monthUnique = installsByDate.filterKeys { it.startsWith(monthPrefix) }.values.flatten().toSet().size
        val yearUnique = installsByDate.filterKeys { it.startsWith(yearPrefix) }.values.flatten().toSet().size

        // Period date range filter
        val range = resolveDateRange(period, todayKey, weekStartKey, monthPrefix, yearPrefix, customStartDateKey, customEndDateKey, nowMs, tz)
        val filteredSessions = dedupSessions.filter { it.dateKey in range.first..range.second }
        val filteredEvents = dedupEvents.filter { it.dateKey in range.first..range.second }
        val activePeriodInstallIds = buildSet {
            filteredSessions.mapNotNull { it.installId.takeIf(String::isNotBlank) }.forEach(::add)
            filteredEvents.mapNotNull { it.installId.takeIf(String::isNotBlank) }.forEach(::add)
            installsByDate.filterKeys { it in range.first..range.second }.values.flatten().forEach(::add)
        }

        // New vs Returning
        val returningCount = mergedInstalls.values.count { it.isReturning }
        val newCount = (mergedInstalls.size - returningCount).coerceAtLeast(0)

        // Average session duration (only valid non-zero sessions)
        val validDurations = filteredSessions
            .map { it.durationSec.coerceIn(0L, MAX_SESSION_DURATION_SEC) }
            .filter { it > 0L }
        val avgDurationSec = if (validDurations.isNotEmpty()) {
            validDurations.average().roundToLong()
        } else 0L

        // Usage counters
        val appOpens = filteredEvents.count { it.eventType == VisitorEventType.APP_OPEN.key }
        val quranReads = filteredEvents.count { it.eventType == VisitorEventType.QURAN_READ.key }
        val recitationPlays = filteredEvents.count { it.eventType == VisitorEventType.RECITATION_PLAY.key }
        val radioPlays = filteredEvents.count { it.eventType == VisitorEventType.RADIO_PLAY.key }
        val fileDownloads = filteredEvents.count { it.eventType == VisitorEventType.FILE_DOWNLOAD.key }

        val topSections = buildTopList(
            filteredEvents
                .filter { it.sectionKey.isNotBlank() }
                .groupingBy { it.sectionKey }
                .eachCount(),
            limit = 6
        ) { key -> VisitorSectionNames.label(key, isArabic) }

        val topReciters = buildTopList(
            filteredEvents
                .filter { it.eventType == VisitorEventType.RECITATION_PLAY.key && it.reciterName.isNotBlank() }
                .groupingBy { it.reciterName }
                .eachCount(),
            limit = 6
        ) { it }

        val topSurahs = buildTopList(
            filteredEvents
                .filter {
                    (it.eventType == VisitorEventType.QURAN_READ.key || it.eventType == VisitorEventType.RECITATION_PLAY.key) &&
                        it.surahNumber in 1L..114L
                }
                .groupingBy { it.surahNumber.toInt().toString() }
                .eachCount(),
            limit = 6
        ) { key -> key.toIntOrNull()?.let(surahNameLookup) ?: key }

        // Distributions across known unique installs (fallback to active period installs)
        val distSource = if (mergedInstalls.isNotEmpty()) mergedInstalls.values.toList() else emptyList()
        val countryDistribution = buildTopList(
            distSource
                .groupingBy { it.countryCode.ifBlank { "UN" } }
                .eachCount(),
            limit = 8
        ) { code -> if (code == "UN") (if (isArabic) "غير محدد" else "Unspecified") else countryDisplayName(code, isArabic) }

        val platformDistribution = buildTopList(
            distSource
                .groupingBy { it.platform.lowercase(Locale.US).ifBlank { "android" } }
                .eachCount(),
            limit = 4
        ) { p -> when (p) { "ios" -> "iOS"; else -> "Android" } }

        val appVersionDistribution = buildTopList(
            distSource
                .groupingBy { it.appVersion.ifBlank { "1.0" } }
                .eachCount(),
            limit = 6
        ) { v -> "v$v" }

        val timeSeries = buildTimeSeries(
            period = period,
            startDateKey = range.first,
            endDateKey = range.second,
            installsByDate = installsByDate,
            sessions = dedupSessions,
            nowMs = nowMs,
            tz = tz,
            isArabic = isArabic
        )

        val recentLog = filteredSessions
            .sortedByDescending { it.startedAtMs }
            .take(25)
            .map { s ->
                AnonymizedVisitRow(
                    id = s.sessionId,
                    dateKey = s.dateKey,
                    startedAtMs = s.startedAtMs,
                    durationSec = s.durationSec.coerceIn(0L, MAX_SESSION_DURATION_SEC),
                    sectionKey = s.entrySection,
                    platform = s.platform.ifBlank { "android" },
                    appVersion = s.appVersion.ifBlank { "1.0" },
                    countryCode = s.countryCode
                )
            }

        val hasAny = presenceDocs.isNotEmpty() ||
            mergedInstalls.isNotEmpty() ||
            dedupSessions.isNotEmpty() ||
            dedupEvents.isNotEmpty() ||
            activePeriodInstallIds.isNotEmpty() ||
            (metaDoc?.peakConcurrent ?: 0L) > 0L

        return VisitorDashboardSnapshot(
            liveOnlineCount = liveCount,
            peakConcurrent = peakConcurrent,
            peakConcurrentAtMs = peakAtMs,
            totalUniqueVisitors = totalUnique,
            todayUniqueVisitors = todayUnique,
            yesterdayUniqueVisitors = yesterdayUnique,
            weekUniqueVisitors = weekUnique,
            monthUniqueVisitors = monthUnique,
            yearUniqueVisitors = yearUnique,
            newVisitors = newCount,
            returningVisitors = returningCount,
            totalSessions = filteredSessions.size,
            avgSessionDurationSec = avgDurationSec,
            appOpensCount = appOpens,
            quranReadsCount = quranReads,
            recitationPlaysCount = recitationPlays,
            radioPlaysCount = radioPlays,
            fileDownloadsCount = fileDownloads,
            topSections = topSections,
            topReciters = topReciters,
            topSurahs = topSurahs,
            countryDistribution = countryDistribution,
            platformDistribution = platformDistribution,
            appVersionDistribution = appVersionDistribution,
            timeSeries = timeSeries,
            recentVisitsLog = recentLog,
            period = period,
            customStartDateKey = range.first,
            customEndDateKey = range.second,
            lastUpdatedAtMs = nowMs,
            hasAnyCloudData = hasAny
        )
    }

    private fun resolveDateRange(
        period: AnalyticsPeriod,
        todayKey: String,
        weekStartKey: String,
        monthPrefix: String,
        yearPrefix: String,
        customStart: String,
        customEnd: String,
        nowMs: Long,
        tz: TimeZone
    ): Pair<String, String> = when (period) {
        AnalyticsPeriod.DAILY -> todayKey to todayKey
        AnalyticsPeriod.WEEKLY -> weekStartKey to todayKey
        AnalyticsPeriod.MONTHLY -> {
            val start = VisitorAnalyticsValidator.dateKeyFor(nowMs - 29L * 86_400_000L, tz)
            start to todayKey
        }
        AnalyticsPeriod.YEARLY -> "$yearPrefix-01-01" to todayKey
        AnalyticsPeriod.CUSTOM -> {
            val s = if (VisitorAnalyticsValidator.isValidDateKey(customStart)) customStart else "$monthPrefix-01"
            val e = if (VisitorAnalyticsValidator.isValidDateKey(customEnd)) customEnd else todayKey
            if (s <= e) s to e else e to s
        }
    }

    private fun buildTopList(
        counts: Map<String, Int>,
        limit: Int,
        labelMapper: (String) -> String
    ): List<LabelCountItem> {
        val total = counts.values.sum().coerceAtLeast(1)
        return counts.entries
            .sortedByDescending { it.value }
            .take(limit)
            .map { (k, v) ->
                LabelCountItem(
                    key = k,
                    label = labelMapper(k),
                    count = v,
                    share = (v.toFloat() / total.toFloat()).coerceIn(0f, 1f)
                )
            }
    }

    private fun buildTimeSeries(
        period: AnalyticsPeriod,
        startDateKey: String,
        endDateKey: String,
        installsByDate: Map<String, MutableSet<String>>,
        sessions: List<VisitorSessionDoc>,
        nowMs: Long,
        tz: TimeZone,
        isArabic: Boolean
    ): List<TimeSeriesPoint> {
        val sessionsByDate = sessions.groupingBy { it.dateKey }.eachCount()
        if (period == AnalyticsPeriod.YEARLY) {
            val yearPrefix = endDateKey.take(4)
            val monthsAr = arrayOf("ينا", "فبر", "مار", "أبر", "ماي", "يون", "يول", "أغس", "سبت", "أكت", "نوف", "ديس")
            val monthsEn = arrayOf("Jan", "Feb", "Mar", "Apr", "May", "Jun", "Jul", "Aug", "Sep", "Oct", "Nov", "Dec")
            return (1..12).map { month ->
                val prefix = String.format(Locale.US, "%s-%02d", yearPrefix, month)
                val uniq = installsByDate.filterKeys { it.startsWith(prefix) }.values.flatten().toSet().size
                val sess = sessions.count { it.dateKey.startsWith(prefix) }
                TimeSeriesPoint(
                    bucketKey = prefix,
                    label = if (isArabic) monthsAr[month - 1] else monthsEn[month - 1],
                    uniqueVisitors = uniq,
                    sessions = sess
                )
            }
        }

        val dayKeys = enumerateDateKeys(startDateKey, endDateKey, maxDays = 31)
        if (dayKeys.isEmpty()) {
            val todayKey = VisitorAnalyticsValidator.dateKeyFor(nowMs, tz)
            return listOf(
                TimeSeriesPoint(
                    bucketKey = todayKey,
                    label = todayKey.takeLast(5),
                    uniqueVisitors = installsByDate[todayKey]?.size ?: 0,
                    sessions = sessionsByDate[todayKey] ?: 0
                )
            )
        }
        return dayKeys.map { dk ->
            TimeSeriesPoint(
                bucketKey = dk,
                label = dk.substring(5), // MM-DD
                uniqueVisitors = installsByDate[dk]?.size ?: 0,
                sessions = sessionsByDate[dk] ?: 0
            )
        }
    }

    private fun enumerateDateKeys(startKey: String, endKey: String, maxDays: Int): List<String> {
        if (!VisitorAnalyticsValidator.isValidDateKey(startKey) || !VisitorAnalyticsValidator.isValidDateKey(endKey)) {
            return emptyList()
        }
        val calStart = parseDateKey(startKey) ?: return emptyList()
        val calEnd = parseDateKey(endKey) ?: return emptyList()
        if (calStart.timeInMillis > calEnd.timeInMillis) return emptyList()

        val all = mutableListOf<String>()
        val cursor = calStart.clone() as Calendar
        while (cursor.timeInMillis <= calEnd.timeInMillis && all.size < 400) {
            all.add(
                String.format(
                    Locale.US,
                    "%04d-%02d-%02d",
                    cursor.get(Calendar.YEAR),
                    cursor.get(Calendar.MONTH) + 1,
                    cursor.get(Calendar.DAY_OF_MONTH)
                )
            )
            cursor.add(Calendar.DAY_OF_MONTH, 1)
        }
        return if (all.size <= maxDays) all else all.takeLast(maxDays)
    }

    private fun parseDateKey(key: String): Calendar? {
        val parts = key.split("-")
        if (parts.size != 3) return null
        val y = parts[0].toIntOrNull() ?: return null
        val m = parts[1].toIntOrNull() ?: return null
        val d = parts[2].toIntOrNull() ?: return null
        return Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
            clear()
            set(y, (m - 1).coerceIn(0, 11), d.coerceIn(1, 31))
        }
    }

    fun formatDuration(seconds: Long, isArabic: Boolean): String {
        val safe = seconds.coerceAtLeast(0L)
        val h = safe / 3600L
        val m = (safe % 3600L) / 60L
        val s = safe % 60L
        return when {
            h > 0L -> if (isArabic) "${h}س ${m}د" else "${h}h ${m}m"
            m > 0L -> if (isArabic) "${m}د ${s}ث" else "${m}m ${s}s"
            else -> if (isArabic) "${s}ث" else "${s}s"
        }
    }

    private fun countryDisplayName(code: String, isArabic: Boolean): String {
        val locale = Locale.Builder().setRegion(code).build()
        val display = locale.getDisplayCountry(if (isArabic) Locale.forLanguageTag("ar") else Locale.US)
        return if (display.isNotBlank()) "$display ($code)" else code
    }
}
