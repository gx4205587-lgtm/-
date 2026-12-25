package com.example.data

import com.example.model.AnalyticsMetaDoc
import com.example.model.VisitorAnalyticsValidator
import com.example.model.VisitorEventDoc
import com.example.model.VisitorInstallDoc
import com.example.model.VisitorPresenceDoc
import com.example.model.VisitorSessionDoc
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.ListenerRegistration
import com.google.firebase.firestore.Query
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await

class VisitorAnalyticsRepository(
    private val db: FirebaseFirestore
) {
    private val presenceCol = db.collection("visitor_presence")
    private val installsCol = db.collection("visitor_installs")
    private val sessionsCol = db.collection("visitor_sessions")
    private val eventsCol = db.collection("visitor_events")
    private val metaDocRef = db.collection("analytics_meta").document("global")

    private fun scopedDocId(installId: String, uid: String): String {
        val cleanInst = VisitorAnalyticsValidator.sanitizeId(installId, "inst").take(64)
        val uidSuffix = VisitorAnalyticsValidator.sanitizeId(uid, "u").take(12)
        return "${cleanInst}_$uidSuffix"
    }

    suspend fun upsertPresence(
        installId: String,
        userId: String,
        online: Boolean,
        sessionStartedAtMs: Long,
        lastActiveAtMs: Long,
        activeSection: String,
        appVersion: String,
        countryCode: String,
        hasCreatedDoc: Boolean
    ): Result<Unit> = runCatching {
        val docId = scopedDocId(installId, userId)
        val ref = presenceCol.document(docId)
        val cleanCountry = VisitorAnalyticsValidator.sanitizeCountryCode(countryCode)
        val cleanSection = VisitorAnalyticsValidator.sanitizeText(activeSection, 60).ifBlank { "home" }
        val cleanVersion = VisitorAnalyticsValidator.sanitizeText(appVersion, 32).ifBlank { "1.0" }

        val updateMap = hashMapOf<String, Any>(
            "online" to online,
            "sessionStartedAtMs" to sessionStartedAtMs.coerceAtLeast(0L),
            "lastActiveAtMs" to lastActiveAtMs.coerceAtLeast(0L),
            "activeSection" to cleanSection,
            "platform" to "android",
            "appVersion" to cleanVersion,
            "countryCode" to cleanCountry,
            "updatedAt" to FieldValue.serverTimestamp()
        )
        val createMap = HashMap(updateMap).apply {
            put("installId", installId)
            put("userId", userId)
            put("createdAt", FieldValue.serverTimestamp())
        }

        if (hasCreatedDoc) {
            try {
                ref.update(updateMap).await()
            } catch (e: FirebaseFirestoreException) {
                if (e.code == FirebaseFirestoreException.Code.NOT_FOUND) {
                    ref.set(createMap).await()
                } else {
                    throw e
                }
            }
        } else {
            try {
                ref.set(createMap).await()
            } catch (e: FirebaseFirestoreException) {
                if (e.code == FirebaseFirestoreException.Code.PERMISSION_DENIED) {
                    // Doc likely exists already; retry update preserving immutable createdAt
                    ref.update(updateMap).await()
                } else {
                    throw e
                }
            }
        }
    }

    suspend fun upsertInstall(
        installId: String,
        userId: String,
        firstSeenAtMs: Long,
        firstSeenDateKey: String,
        lastSeenAtMs: Long,
        lastSeenDateKey: String,
        isReturning: Boolean,
        appVersion: String,
        countryCode: String,
        hasCreatedDoc: Boolean
    ): Result<Unit> = runCatching {
        val docId = scopedDocId(installId, userId)
        val ref = installsCol.document(docId)
        val cleanCountry = VisitorAnalyticsValidator.sanitizeCountryCode(countryCode)
        val cleanVersion = VisitorAnalyticsValidator.sanitizeText(appVersion, 32).ifBlank { "1.0" }

        val updateMap = hashMapOf<String, Any>(
            "lastSeenAtMs" to lastSeenAtMs.coerceAtLeast(0L),
            "lastSeenDateKey" to lastSeenDateKey,
            "isReturning" to isReturning,
            "platform" to "android",
            "appVersion" to cleanVersion,
            "countryCode" to cleanCountry,
            "updatedAt" to FieldValue.serverTimestamp()
        )
        val createMap = HashMap(updateMap).apply {
            put("installId", installId)
            put("userId", userId)
            put("firstSeenAtMs", firstSeenAtMs.coerceAtLeast(0L))
            put("firstSeenDateKey", firstSeenDateKey)
            put("createdAt", FieldValue.serverTimestamp())
        }

        if (hasCreatedDoc) {
            try {
                ref.update(updateMap).await()
            } catch (e: FirebaseFirestoreException) {
                if (e.code == FirebaseFirestoreException.Code.NOT_FOUND) {
                    ref.set(createMap).await()
                } else {
                    throw e
                }
            }
        } else {
            try {
                ref.set(createMap).await()
            } catch (e: FirebaseFirestoreException) {
                if (e.code == FirebaseFirestoreException.Code.PERMISSION_DENIED) {
                    ref.update(updateMap).await()
                } else {
                    throw e
                }
            }
        }
    }

    suspend fun upsertSession(
        session: PendingVisitorSessionEntity,
        userId: String,
        hasCreatedDoc: Boolean
    ): Result<Unit> = runCatching {
        val docId = VisitorAnalyticsValidator.sanitizeId(session.sessionId, "sess")
        val ref = sessionsCol.document(docId)
        val cleanCountry = VisitorAnalyticsValidator.sanitizeCountryCode(session.countryCode)
        val cleanSection = VisitorAnalyticsValidator.sanitizeText(session.entrySection, 60).ifBlank { "home" }
        val cleanVersion = VisitorAnalyticsValidator.sanitizeText(session.appVersion, 32).ifBlank { "1.0" }

        val updateMap = hashMapOf<String, Any>(
            "endedAtMs" to session.endedAtMs.coerceAtLeast(session.startedAtMs),
            "durationSec" to session.durationSec.coerceIn(0L, 43_200L),
            "entrySection" to cleanSection,
            "platform" to "android",
            "appVersion" to cleanVersion,
            "countryCode" to cleanCountry,
            "updatedAt" to FieldValue.serverTimestamp()
        )
        val createMap = HashMap(updateMap).apply {
            put("sessionId", docId)
            put("installId", session.installId)
            put("userId", userId)
            put("dateKey", session.dateKey)
            put("startedAtMs", session.startedAtMs.coerceAtLeast(0L))
            put("createdAt", FieldValue.serverTimestamp())
        }

        if (hasCreatedDoc) {
            try {
                ref.update(updateMap).await()
            } catch (e: FirebaseFirestoreException) {
                if (e.code == FirebaseFirestoreException.Code.NOT_FOUND) {
                    ref.set(createMap).await()
                } else {
                    throw e
                }
            }
        } else {
            try {
                ref.set(createMap).await()
            } catch (e: FirebaseFirestoreException) {
                if (e.code == FirebaseFirestoreException.Code.PERMISSION_DENIED) {
                    ref.update(updateMap).await()
                } else {
                    throw e
                }
            }
        }
    }

    suspend fun recordEvent(
        event: PendingVisitorEventEntity,
        userId: String
    ): Result<Unit> = runCatching {
        val docId = VisitorAnalyticsValidator.sanitizeId(event.eventId, "evt")
        val data = hashMapOf<String, Any>(
            "eventId" to docId,
            "installId" to event.installId,
            "userId" to userId,
            "eventType" to event.eventType,
            "dateKey" to event.dateKey,
            "timestampMs" to event.timestampMs.coerceAtLeast(0L),
            "sectionKey" to VisitorAnalyticsValidator.sanitizeText(event.sectionKey, 60),
            "reciterName" to VisitorAnalyticsValidator.sanitizeText(event.reciterName, 120),
            "surahNumber" to event.surahNumber.coerceIn(0L, 114L),
            "platform" to "android",
            "appVersion" to VisitorAnalyticsValidator.sanitizeText(event.appVersion, 32).ifBlank { "1.0" },
            "countryCode" to VisitorAnalyticsValidator.sanitizeCountryCode(event.countryCode),
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        )
        eventsCol.document(docId).set(data).await()
    }

    suspend fun updatePeakMetaIfHigher(
        liveCount: Int,
        totalUnique: Int,
        adminUid: String,
        existingMeta: AnalyticsMetaDoc?
    ): Result<Unit> = runCatching {
        val prevPeak = existingMeta?.peakConcurrent ?: 0L
        val prevTotal = existingMeta?.totalUniqueSinceLaunch ?: 0L
        if (liveCount <= prevPeak && totalUnique <= prevTotal) return@runCatching

        val newPeak = maxOf(prevPeak, liveCount.toLong())
        val newPeakAt = if (liveCount > prevPeak) System.currentTimeMillis() else (existingMeta?.peakConcurrentAtMs ?: 0L)
        val newTotal = maxOf(prevTotal, totalUnique.toLong())

        val updateMap = hashMapOf<String, Any>(
            "peakConcurrent" to newPeak,
            "peakConcurrentAtMs" to newPeakAt,
            "totalUniqueSinceLaunch" to newTotal,
            "updatedBy" to adminUid,
            "updatedAt" to FieldValue.serverTimestamp()
        )
        if (existingMeta == null) {
            updateMap["createdAt"] = FieldValue.serverTimestamp()
            metaDocRef.set(updateMap).await()
        } else {
            metaDocRef.update(updateMap).await()
        }
    }

    suspend fun deleteStalePresenceDocs(docIds: List<String>): Result<Int> = runCatching {
        var deleted = 0
        docIds.take(40).forEach { id ->
            runCatching {
                presenceCol.document(id).delete().await()
                deleted++
            }
        }
        deleted
    }

    fun observePresence(): Flow<Result<List<VisitorPresenceDoc>>> = callbackFlow {
        val reg: ListenerRegistration = presenceCol
            .limit(500)
            .addSnapshotListener { snap, err ->
                if (err != null) {
                    trySend(Result.failure(err))
                    return@addSnapshotListener
                }
                val docs = snap?.documents?.mapNotNull { it.toObject(VisitorPresenceDoc::class.java) }.orEmpty()
                trySend(Result.success(docs))
            }
        awaitClose { reg.remove() }
    }

    fun observeMeta(): Flow<AnalyticsMetaDoc?> = callbackFlow {
        val reg = metaDocRef.addSnapshotListener { snap, err ->
            if (err != null) {
                handleFirestoreError(err, OperationType.GET, metaDocRef.path)
                trySend(null)
                return@addSnapshotListener
            }
            trySend(snap?.toObject(AnalyticsMetaDoc::class.java))
        }
        awaitClose { reg.remove() }
    }

    suspend fun fetchInstalls(limit: Long = 1000L): Result<List<VisitorInstallDoc>> = runCatching {
        installsCol
            .orderBy("lastSeenAtMs", Query.Direction.DESCENDING)
            .limit(limit)
            .get()
            .await()
            .documents
            .mapNotNull { it.toObject(VisitorInstallDoc::class.java) }
    }

    suspend fun fetchSessions(limit: Long = 1000L): Result<List<VisitorSessionDoc>> = runCatching {
        sessionsCol
            .orderBy("startedAtMs", Query.Direction.DESCENDING)
            .limit(limit)
            .get()
            .await()
            .documents
            .mapNotNull { it.toObject(VisitorSessionDoc::class.java) }
    }

    suspend fun fetchEvents(limit: Long = 2000L): Result<List<VisitorEventDoc>> = runCatching {
        eventsCol
            .orderBy("timestampMs", Query.Direction.DESCENDING)
            .limit(limit)
            .get()
            .await()
            .documents
            .mapNotNull { it.toObject(VisitorEventDoc::class.java) }
    }
}
