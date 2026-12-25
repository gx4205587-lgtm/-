package com.example.data

import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import com.example.model.AnalyticsMetaDoc
import com.example.model.AnalyticsPeriod
import com.example.model.VisitorAnalyticsAggregator
import com.example.model.VisitorAnalyticsValidator
import com.example.model.VisitorDashboardSnapshot
import com.example.model.VisitorEventDoc
import com.example.model.VisitorEventType
import com.example.model.VisitorInstallDoc
import com.example.model.VisitorPresenceDoc
import com.example.model.VisitorSessionDoc
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.util.Locale
import java.util.UUID

sealed interface AnalyticsAdminUiState {
    data object Idle : AnalyticsAdminUiState
    data object Loading : AnalyticsAdminUiState
    data class Success(val snapshot: VisitorDashboardSnapshot) : AnalyticsAdminUiState
    data class Error(val messageAr: String, val messageEn: String) : AnalyticsAdminUiState
}

class VisitorAnalyticsController(
    private val context: Context,
    private val dao: VisitorAnalyticsDao,
    private val installStore: VisitorInstallStore,
    private val repository: VisitorAnalyticsRepository?,
    private val scope: CoroutineScope,
    private val currentUserId: String,
    private val isGuest: Boolean
) {
    private val appVersion: String = resolveAppVersion(context)
    private val countryCode: String
        get() = if (installStore.consentEnabled) {
            VisitorAnalyticsValidator.sanitizeCountryCode(Locale.getDefault().country)
        } else ""

    private var heartbeatJob: Job? = null
    private var adminPresenceJob: Job? = null
    private var adminMetaJob: Job? = null

    private var currentSessionId: String = ""
    private var currentSessionStartedAtMs: Long = 0L
    private var currentSection: String = "home"
    private var presenceDocCreated: Boolean = false
    private var installDocCreated: Boolean = false
    private val createdSessionIds = mutableSetOf<String>()

    // Cached admin raw snapshots for instant local period switching / custom date range
    private var rawPresence: List<VisitorPresenceDoc> = emptyList()
    private var rawInstalls: List<VisitorInstallDoc> = emptyList()
    private var rawSessions: List<VisitorSessionDoc> = emptyList()
    private var rawEvents: List<VisitorEventDoc> = emptyList()
    private var rawMeta: AnalyticsMetaDoc? = null
    private var surahLookup: (Int) -> String = { "سورة $it" }
    private var lastIsArabic: Boolean = true

    private val _consentEnabled = MutableStateFlow(installStore.consentEnabled)
    val consentEnabled: StateFlow<Boolean> = _consentEnabled.asStateFlow()

    private val _pendingQueueCount = MutableStateFlow(0)
    val pendingQueueCount: StateFlow<Int> = _pendingQueueCount.asStateFlow()

    private val _selectedPeriod = MutableStateFlow(AnalyticsPeriod.WEEKLY)
    val selectedPeriod: StateFlow<AnalyticsPeriod> = _selectedPeriod.asStateFlow()

    private val _customStartDate = MutableStateFlow(
        VisitorAnalyticsValidator.dateKeyFor(System.currentTimeMillis() - 6L * 86_400_000L)
    )
    val customStartDate: StateFlow<String> = _customStartDate.asStateFlow()

    private val _customEndDate = MutableStateFlow(
        VisitorAnalyticsValidator.dateKeyFor(System.currentTimeMillis())
    )
    val customEndDate: StateFlow<String> = _customEndDate.asStateFlow()

    private val _adminState = MutableStateFlow<AnalyticsAdminUiState>(AnalyticsAdminUiState.Idle)
    val adminState: StateFlow<AnalyticsAdminUiState> = _adminState.asStateFlow()

    private val _isRefreshing = MutableStateFlow(false)
    val isRefreshing: StateFlow<Boolean> = _isRefreshing.asStateFlow()

    private val _staleCleanedCount = MutableStateFlow<Int?>(null)
    val staleCleanedCount: StateFlow<Int?> = _staleCleanedCount.asStateFlow()

    val installIdDisplay: String
        get() = installStore.installId.take(12) + "…"

    init {
        scope.launch {
            refreshPendingCount()
            if (!isGuest && repository != null && installStore.consentEnabled) {
                flushPendingQueue()
            }
        }
    }

    fun setConsent(enabled: Boolean) {
        installStore.consentEnabled = enabled
        _consentEnabled.value = enabled
        if (!enabled) {
            stopHeartbeat()
            scope.launch {
                // Immediately mark offline if signed-in and previously created
                if (!isGuest && repository != null && presenceDocCreated) {
                    repository.upsertPresence(
                        installId = installStore.installId,
                        userId = currentUserId,
                        online = false,
                        sessionStartedAtMs = currentSessionStartedAtMs,
                        lastActiveAtMs = System.currentTimeMillis(),
                        activeSection = currentSection,
                        appVersion = appVersion,
                        countryCode = "",
                        hasCreatedDoc = true
                    )
                }
                dao.clearAllEvents()
                dao.clearAllSessions()
                refreshPendingCount()
            }
        } else {
            onAppForeground()
        }
    }

    fun onAppForeground() {
        if (!installStore.consentEnabled) return
        val now = System.currentTimeMillis()
        val todayKey = VisitorAnalyticsValidator.dateKeyFor(now)

        if (currentSessionId.isBlank()) {
            currentSessionId = "sess_${UUID.randomUUID().toString().replace("-", "").take(24)}"
            currentSessionStartedAtMs = now
            // Record one APP_OPEN per session
            recordEvent(
                type = VisitorEventType.APP_OPEN,
                sectionKey = currentSection
            )
        }

        val isReturning = installStore.isReturningOn(todayKey)
        installStore.lastSeenDateKey = todayKey

        if (!isGuest && repository != null) {
            scope.launch {
                val instRes = repository.upsertInstall(
                    installId = installStore.installId,
                    userId = currentUserId,
                    firstSeenAtMs = installStore.firstSeenAtMs,
                    firstSeenDateKey = installStore.firstSeenDateKey,
                    lastSeenAtMs = now,
                    lastSeenDateKey = todayKey,
                    isReturning = isReturning,
                    appVersion = appVersion,
                    countryCode = countryCode,
                    hasCreatedDoc = installDocCreated
                )
                if (instRes.isSuccess) installDocCreated = true

                sendPresenceHeartbeat(online = true, nowMs = now)
                flushPendingQueue()
            }
        } else {
            // Queue session locally for Guest until optional Google Sign-In
            val sessionEntity = PendingVisitorSessionEntity(
                sessionId = currentSessionId,
                installId = installStore.installId,
                dateKey = todayKey,
                startedAtMs = currentSessionStartedAtMs,
                endedAtMs = now,
                durationSec = 0L,
                entrySection = currentSection,
                platform = "android",
                appVersion = appVersion,
                countryCode = countryCode
            )
            scope.launch {
                dao.upsertSession(sessionEntity)
                refreshPendingCount()
            }
        }

        startHeartbeat()
    }

    fun onAppBackground() {
        stopHeartbeat()
        if (!installStore.consentEnabled) return
        val now = System.currentTimeMillis()
        val sessionId = currentSessionId
        val started = currentSessionStartedAtMs

        if (sessionId.isNotBlank() && started > 0L) {
            val durationSec = ((now - started) / 1000L).coerceIn(0L, VisitorAnalyticsAggregator.MAX_SESSION_DURATION_SEC)
            val entity = PendingVisitorSessionEntity(
                sessionId = sessionId,
                installId = installStore.installId,
                dateKey = VisitorAnalyticsValidator.dateKeyFor(started),
                startedAtMs = started,
                endedAtMs = now,
                durationSec = durationSec,
                entrySection = currentSection,
                platform = "android",
                appVersion = appVersion,
                countryCode = countryCode
            )
            scope.launch {
                if (!isGuest && repository != null) {
                    val res = repository.upsertSession(
                        session = entity,
                        userId = currentUserId,
                        hasCreatedDoc = sessionId in createdSessionIds
                    )
                    if (res.isSuccess) {
                        createdSessionIds.add(sessionId)
                    } else {
                        dao.upsertSession(entity)
                        refreshPendingCount()
                    }
                    sendPresenceHeartbeat(online = false, nowMs = now)
                } else {
                    dao.upsertSession(entity)
                    refreshPendingCount()
                }
            }
        }
        currentSessionId = ""
        currentSessionStartedAtMs = 0L
    }

    fun onSectionVisited(sectionKey: String) {
        val clean = VisitorAnalyticsValidator.sanitizeText(sectionKey, 60)
        if (clean.isBlank() || clean == currentSection) return
        currentSection = clean
        if (!installStore.consentEnabled) return
        recordEvent(VisitorEventType.SECTION_VIEW, sectionKey = clean)
        if (!isGuest && repository != null) {
            scope.launch {
                sendPresenceHeartbeat(online = true, nowMs = System.currentTimeMillis())
            }
        }
    }

    fun recordEvent(
        type: VisitorEventType,
        sectionKey: String = currentSection,
        reciterName: String = "",
        surahNumber: Int = 0
    ) {
        if (!installStore.consentEnabled) return
        val now = System.currentTimeMillis()
        val eventId = "evt_${UUID.randomUUID().toString().replace("-", "").take(24)}"
        val entity = PendingVisitorEventEntity(
            eventId = eventId,
            installId = installStore.installId,
            eventType = type.key,
            dateKey = VisitorAnalyticsValidator.dateKeyFor(now),
            timestampMs = now,
            sectionKey = VisitorAnalyticsValidator.sanitizeText(sectionKey, 60),
            reciterName = VisitorAnalyticsValidator.sanitizeText(reciterName, 120),
            surahNumber = surahNumber.toLong().coerceIn(0L, 114L),
            platform = "android",
            appVersion = appVersion,
            countryCode = countryCode
        )
        scope.launch {
            if (!isGuest && repository != null) {
                val res = repository.recordEvent(entity, currentUserId)
                if (res.isFailure) {
                    dao.insertEvent(entity)
                    refreshPendingCount()
                }
            } else {
                dao.insertEvent(entity)
                refreshPendingCount()
            }
        }
    }

    private suspend fun sendPresenceHeartbeat(online: Boolean, nowMs: Long) {
        val repo = repository ?: return
        if (isGuest || !installStore.consentEnabled) return
        val res = repo.upsertPresence(
            installId = installStore.installId,
            userId = currentUserId,
            online = online,
            sessionStartedAtMs = currentSessionStartedAtMs,
            lastActiveAtMs = nowMs,
            activeSection = currentSection,
            appVersion = appVersion,
            countryCode = countryCode,
            hasCreatedDoc = presenceDocCreated
        )
        if (res.isSuccess) presenceDocCreated = true
    }

    private fun startHeartbeat() {
        heartbeatJob?.cancel()
        if (isGuest || repository == null || !installStore.consentEnabled) return
        heartbeatJob = scope.launch {
            while (isActive && installStore.consentEnabled) {
                delay(VisitorAnalyticsAggregator.HEARTBEAT_INTERVAL_MS)
                sendPresenceHeartbeat(online = true, nowMs = System.currentTimeMillis())
            }
        }
    }

    private fun stopHeartbeat() {
        heartbeatJob?.cancel()
        heartbeatJob = null
    }

    suspend fun flushPendingQueue() {
        val repo = repository ?: return
        if (isGuest || !installStore.consentEnabled) return

        val pendingSessions = dao.getPendingSessions(50)
        if (pendingSessions.isNotEmpty()) {
            val flushedSessionIds = mutableListOf<String>()
            pendingSessions.forEach { sess ->
                val res = repo.upsertSession(
                    session = sess,
                    userId = currentUserId,
                    hasCreatedDoc = sess.sessionId in createdSessionIds
                )
                if (res.isSuccess) {
                    createdSessionIds.add(sess.sessionId)
                    flushedSessionIds.add(sess.sessionId)
                }
            }
            if (flushedSessionIds.isNotEmpty()) {
                dao.deleteSessionsByIds(flushedSessionIds)
            }
        }

        val pendingEvents = dao.getPendingEvents(100)
        if (pendingEvents.isNotEmpty()) {
            val flushedIds = mutableListOf<String>()
            pendingEvents.forEach { evt ->
                if (repo.recordEvent(evt, currentUserId).isSuccess) {
                    flushedIds.add(evt.eventId)
                }
            }
            if (flushedIds.isNotEmpty()) {
                dao.deleteEventsByIds(flushedIds)
            }
        }
        refreshPendingCount()
    }

    private suspend fun refreshPendingCount() {
        _pendingQueueCount.value = dao.pendingEventCount() + dao.pendingSessionCount()
    }

    // ---- Admin Dashboard Real-Time Observation & Aggregation ----

    fun startAdminObservation(isArabic: Boolean, surahNameLookup: (Int) -> String) {
        val repo = repository
        if (isGuest || repo == null) {
            _adminState.value = AnalyticsAdminUiState.Error(
                messageAr = "لوحة الإحصائيات متاحة للمدير المسجّل فقط.",
                messageEn = "Analytics dashboard is available for signed-in admins only."
            )
            return
        }
        this.surahLookup = surahNameLookup
        this.lastIsArabic = isArabic

        adminPresenceJob?.cancel()
        adminPresenceJob = scope.launch {
            repo.observePresence().collect { res ->
                res.onSuccess { docs ->
                    rawPresence = docs
                    recomputeSnapshot()
                    val current = (_adminState.value as? AnalyticsAdminUiState.Success)?.snapshot
                    if (current != null) {
                        repo.updatePeakMetaIfHigher(
                            liveCount = current.liveOnlineCount,
                            totalUnique = current.totalUniqueVisitors,
                            adminUid = currentUserId,
                            existingMeta = rawMeta
                        )
                    }
                }.onFailure { err ->
                    if (_adminState.value !is AnalyticsAdminUiState.Success) {
                        _adminState.value = AnalyticsAdminUiState.Error(
                            messageAr = "تعذّر تحميل حالة المتصلين: ${err.message ?: "خطأ في الاتصال"}",
                            messageEn = "Failed to load live presence: ${err.message ?: "Connection error"}"
                        )
                    }
                }
            }
        }

        adminMetaJob?.cancel()
        adminMetaJob = scope.launch {
            repo.observeMeta().collect { meta ->
                rawMeta = meta
                recomputeSnapshot()
            }
        }

        refreshAdminDashboard(isArabic = isArabic, surahNameLookup = surahNameLookup)
    }

    fun stopAdminObservation() {
        adminPresenceJob?.cancel()
        adminPresenceJob = null
        adminMetaJob?.cancel()
        adminMetaJob = null
    }

    fun refreshAdminDashboard(
        isArabic: Boolean = lastIsArabic,
        surahNameLookup: (Int) -> String = surahLookup
    ) {
        val repo = repository
        if (isGuest || repo == null) return
        this.lastIsArabic = isArabic
        this.surahLookup = surahNameLookup

        scope.launch {
            _isRefreshing.value = true
            if (_adminState.value is AnalyticsAdminUiState.Idle) {
                _adminState.value = AnalyticsAdminUiState.Loading
            }
            val installsRes = repo.fetchInstalls()
            val sessionsRes = repo.fetchSessions()
            val eventsRes = repo.fetchEvents()

            if (installsRes.isFailure && sessionsRes.isFailure && eventsRes.isFailure) {
                val errMsg = installsRes.exceptionOrNull()?.message
                    ?: sessionsRes.exceptionOrNull()?.message
                    ?: "Network unavailable"
                _adminState.value = AnalyticsAdminUiState.Error(
                    messageAr = "تعذّر جلب إحصائيات Firestore ($errMsg). لم تُعرض أي أرقام وهمية.",
                    messageEn = "Failed to fetch Firestore analytics ($errMsg). No placeholder figures shown."
                )
            } else {
                installsRes.onSuccess { rawInstalls = it }
                sessionsRes.onSuccess { rawSessions = it }
                eventsRes.onSuccess { rawEvents = it }
                recomputeSnapshot()

                val snap = (_adminState.value as? AnalyticsAdminUiState.Success)?.snapshot
                if (snap != null) {
                    repo.updatePeakMetaIfHigher(
                        liveCount = snap.liveOnlineCount,
                        totalUnique = snap.totalUniqueVisitors,
                        adminUid = currentUserId,
                        existingMeta = rawMeta
                    )
                }
            }
            _isRefreshing.value = false
        }
    }

    fun selectPeriod(period: AnalyticsPeriod) {
        _selectedPeriod.value = period
        recomputeSnapshot()
    }

    fun setCustomDateRange(startKey: String, endKey: String) {
        if (VisitorAnalyticsValidator.isValidDateKey(startKey) && VisitorAnalyticsValidator.isValidDateKey(endKey)) {
            _customStartDate.value = if (startKey <= endKey) startKey else endKey
            _customEndDate.value = if (startKey <= endKey) endKey else startKey
            _selectedPeriod.value = AnalyticsPeriod.CUSTOM
            recomputeSnapshot()
        }
    }

    fun cleanStalePresence() {
        val repo = repository ?: return
        if (isGuest) return
        scope.launch {
            val staleIds = VisitorAnalyticsAggregator.computeStalePresenceIds(
                presenceDocs = rawPresence,
                nowMs = System.currentTimeMillis()
            )
            if (staleIds.isEmpty()) {
                _staleCleanedCount.value = 0
                return@launch
            }
            repo.deleteStalePresenceDocs(staleIds)
                .onSuccess { _staleCleanedCount.value = it }
                .onFailure { _staleCleanedCount.value = 0 }
        }
    }

    fun clearStaleNotice() {
        _staleCleanedCount.value = null
    }

    private fun recomputeSnapshot() {
        val snapshot = VisitorAnalyticsAggregator.computeDashboard(
            presenceDocs = rawPresence,
            installDocs = rawInstalls,
            sessionDocs = rawSessions,
            eventDocs = rawEvents,
            metaDoc = rawMeta,
            period = _selectedPeriod.value,
            customStartDateKey = _customStartDate.value,
            customEndDateKey = _customEndDate.value,
            nowMs = System.currentTimeMillis(),
            surahNameLookup = surahLookup,
            isArabic = lastIsArabic
        )
        _adminState.value = AnalyticsAdminUiState.Success(snapshot)
    }

    fun cleanup() {
        stopHeartbeat()
        stopAdminObservation()
    }

    private fun resolveAppVersion(ctx: Context): String {
        return runCatching {
            val pm = ctx.packageManager
            val info = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                pm.getPackageInfo(ctx.packageName, PackageManager.PackageInfoFlags.of(0))
            } else {
                @Suppress("DEPRECATION")
                pm.getPackageInfo(ctx.packageName, 0)
            }
            info.versionName ?: "1.0"
        }.getOrDefault("1.0")
    }
}
