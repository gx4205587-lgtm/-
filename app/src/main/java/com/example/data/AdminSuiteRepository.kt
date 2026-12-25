package com.example.data

import com.example.model.AdminAuditLogDoc
import com.example.model.AdminMemberDoc
import com.example.model.AdminSection
import com.example.model.AdminSuiteValidator
import com.example.model.AdminUndoHelper
import com.example.model.AnnouncementDoc
import com.example.model.IslamicEventDoc
import com.example.model.IslamicEventPresets
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class AdminSuiteRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")

    private fun actorEmail(): String = auth.currentUser?.email.orEmpty().take(200)

    private fun handleStreamError(error: Throwable, op: OperationType, path: String, uid: String) {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val exceptionToLog = firestoreError ?: (error as? Exception)
        if (exceptionToLog != null && auth.currentUser?.uid == uid) {
            handleFirestoreError(exceptionToLog, op, path)
        }
        throw error
    }

    // ─── Real-time Streams ──────────────────────────────────────────────────────

    fun observeIslamicEvents(userId: String): Flow<List<IslamicEventDoc>> =
        db.collection("islamic_events")
            .snapshots()
            .map { snap ->
                snap.toObjects(IslamicEventDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedWith(compareBy<IslamicEventDoc> { it.hijriMonth }.thenBy { it.hijriDay })
            }
            .catch { handleStreamError(it, OperationType.LIST, "islamic_events", userId) }

    fun observeAdminMembers(userId: String): Flow<List<AdminMemberDoc>> =
        db.collection("admins")
            .snapshots()
            .map { snap ->
                snap.toObjects(AdminMemberDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedBy { it.email.ifBlank { it.id } }
            }
            .catch { handleStreamError(it, OperationType.LIST, "admins", userId) }

    fun observeCurrentAdminMember(userId: String): Flow<AdminMemberDoc?> =
        db.collection("admins").document(userId)
            .snapshots()
            .map { snap ->
                if (snap.exists()) snap.toObject(AdminMemberDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                else null
            }
            .catch { emit(null) }

    // ─── Snapshot & Audit Logging with Undo Support ────────────────────────────

    suspend fun captureDocumentSnapshot(collection: String, docId: String): String {
        if (collection !in AdminUndoHelper.VALID_COLLECTIONS || docId.isBlank()) return ""
        return runCatching {
            val snap = db.collection(collection).document(docId).get().await()
            if (!snap.exists()) AdminUndoHelper.MARKER_CREATED
            else AdminUndoHelper.serializeSnapshot(snap.data.orEmpty())
        }.getOrDefault("")
    }

    suspend fun logActionWithUndo(
        action: String,
        target: String,
        section: String = "",
        targetCollection: String = "",
        targetDocId: String = "",
        previousSnapshotJson: String = "",
        canUndo: Boolean = false
    ): Result<Unit> {
        val docRef = db.collection("admin_logs").document()
        return try {
            val uid = requireUserId()
            val payload = linkedMapOf<String, Any>(
                "actorUid" to uid,
                "actorEmail" to actorEmail(),
                "action" to action.take(120),
                "target" to target.take(200),
                "section" to section.take(60),
                "targetCollection" to targetCollection.take(60),
                "targetDocId" to targetDocId.take(128),
                "previousSnapshotJson" to previousSnapshotJson.take(AdminUndoHelper.MAX_SNAPSHOT_LEN),
                "canUndo" to (canUndo && previousSnapshotJson.isNotBlank() && targetCollection in AdminUndoHelper.VALID_COLLECTIONS && targetDocId.isNotBlank()),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun undoAdminChange(log: AdminAuditLogDoc): Result<String> {
        return try {
            requireUserId()
            val collection = log.targetCollection
            val docId = log.targetDocId
            require(collection in AdminUndoHelper.VALID_COLLECTIONS && docId.isNotBlank()) {
                "Invalid undo target"
            }
            val ref = db.collection(collection).document(docId)
            val description = if (log.previousSnapshotJson == AdminUndoHelper.MARKER_CREATED) {
                ref.delete().await()
                "Deleted newly created $collection/$docId"
            } else {
                val parsed = AdminUndoHelper.parseSnapshot(log.previousSnapshotJson)
                    ?: throw IllegalStateException("Undo snapshot is empty or unreadable")
                val existing = ref.get().await()
                val restorePayload = parsed.toMutableMap().apply {
                    put("updatedAt", FieldValue.serverTimestamp())
                }
                if (existing.exists()) {
                    ref.update(restorePayload).await()
                } else {
                    restorePayload["createdAt"] = FieldValue.serverTimestamp()
                    ref.set(restorePayload).await()
                }
                "Restored $collection/$docId"
            }
            if (collection == "app_config" || collection == "islamic_seasons") {
                bumpGlobalConfigVersion()
            }
            logActionWithUndo(
                action = "undo_change",
                target = "undo:${log.id}",
                section = log.section,
                targetCollection = collection,
                targetDocId = docId,
                previousSnapshotJson = "",
                canUndo = false
            )
            Result.success(description)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "${log.targetCollection}/${log.targetDocId}")
            Result.failure(e)
        }
    }

    suspend fun bumpGlobalConfigVersion(): Result<Long> {
        return try {
            requireUserId()
            val ref = db.collection("app_config").document("global")
            val snap = ref.get().await()
            val nextVer = ((snap.getLong("globalConfigVersion") ?: 1L) + 1L).coerceAtMost(99_999_999L)
            if (snap.exists()) {
                ref.update(
                    mapOf(
                        "globalConfigVersion" to nextVer,
                        "lastPublishedBy" to actorEmail(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                ref.set(
                    mapOf(
                        "defaultReciterId" to "ar.alafasy",
                        "defaultTafsirId" to "ar.muyassar",
                        "announcementAr" to "",
                        "announcementEn" to "",
                        "maintenanceMode" to false,
                        "enabledLanguages" to listOf("ar", "en"),
                        "seasonMode" to "auto",
                        "manualSeasonKey" to "",
                        "globalConfigVersion" to nextVer,
                        "lastPublishedBy" to actorEmail(),
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(nextVer)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "app_config/global")
            Result.failure(e)
        }
    }

    // ─── Section 2: Islamic Calendar Events CRUD ───────────────────────────────

    suspend fun saveIslamicEventAdmin(event: IslamicEventDoc): Result<String> {
        val cleanId = AdminSuiteValidator.sanitizeId(
            event.id.ifBlank { event.titleEn.ifBlank { event.titleAr } },
            fallbackPrefix = "event"
        )
        val path = "islamic_events/$cleanId"
        return try {
            requireUserId()
            val error = AdminSuiteValidator.validateEvent(event)
            require(error == null) { error ?: "Invalid Islamic event" }

            val prevSnap = captureDocumentSnapshot("islamic_events", cleanId)
            val ref = db.collection("islamic_events").document(cleanId)
            val snap = ref.get().await()
            val fields = mutableMapOf<String, Any>(
                "titleAr" to event.titleAr.trim().take(120),
                "titleEn" to event.titleEn.trim().take(120),
                "descriptionAr" to event.descriptionAr.trim().take(600),
                "descriptionEn" to event.descriptionEn.trim().take(600),
                "hijriMonth" to event.hijriMonth.coerceIn(1L, 12L),
                "hijriDay" to event.hijriDay.coerceIn(1L, 30L),
                "startDate" to event.startDate.trim(),
                "endDate" to event.endDate.trim(),
                "category" to event.category,
                "linkedSeasonKey" to event.linkedSeasonKey.trim().take(60),
                "published" to event.published,
                "notifyBeforeDays" to event.notifyBeforeDays.coerceIn(0L, 30L),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            val isNew = !snap.exists()
            if (isNew) {
                fields["createdAt"] = FieldValue.serverTimestamp()
                ref.set(fields).await()
            } else {
                ref.update(fields).await()
            }
            logActionWithUndo(
                action = if (isNew) "create_event" else "update_event",
                target = event.titleAr.take(80),
                section = AdminSection.ISLAMIC_CALENDAR.key,
                targetCollection = "islamic_events",
                targetDocId = cleanId,
                previousSnapshotJson = prevSnap,
                canUndo = true
            )
            Result.success(cleanId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteIslamicEventAdmin(eventId: String, titleLabel: String): Result<Unit> {
        val path = "islamic_events/$eventId"
        return try {
            requireUserId()
            val prevSnap = captureDocumentSnapshot("islamic_events", eventId)
            db.collection("islamic_events").document(eventId).delete().await()
            logActionWithUndo(
                action = "delete_event",
                target = titleLabel.ifBlank { eventId }.take(80),
                section = AdminSection.ISLAMIC_CALENDAR.key,
                targetCollection = "islamic_events",
                targetDocId = eventId,
                previousSnapshotJson = prevSnap,
                canUndo = prevSnap.isNotBlank() && prevSnap != AdminUndoHelper.MARKER_CREATED
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun seedDefaultEventsAdmin(): Result<Unit> = try {
        requireUserId()
        IslamicEventPresets.builtInEvents.forEach { event ->
            val ref = db.collection("islamic_events").document(event.id)
            val snap = ref.get().await()
            if (!snap.exists()) {
                ref.set(
                    mapOf(
                        "titleAr" to event.titleAr,
                        "titleEn" to event.titleEn,
                        "descriptionAr" to event.descriptionAr,
                        "descriptionEn" to event.descriptionEn,
                        "hijriMonth" to event.hijriMonth,
                        "hijriDay" to event.hijriDay,
                        "startDate" to event.startDate,
                        "endDate" to event.endDate,
                        "category" to event.category,
                        "linkedSeasonKey" to event.linkedSeasonKey,
                        "published" to event.published,
                        "notifyBeforeDays" to event.notifyBeforeDays,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
        }
        logActionWithUndo(
            action = "seed_events",
            target = "built_in_islamic_events",
            section = AdminSection.ISLAMIC_CALENDAR.key
        )
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.WRITE, "islamic_events")
        Result.failure(e)
    }

    // ─── Section 4: Global Prayer Settings Defaults ────────────────────────────

    suspend fun savePrayerDefaultsAdmin(
        defaultMethodId: String,
        defaultAsrMadhabId: String,
        defaultHighLatRuleId: String,
        defaultFajrOffset: Int,
        defaultMaghribOffset: Int
    ): Result<Long> {
        val path = "app_config/global"
        return try {
            requireUserId()
            val prevSnap = captureDocumentSnapshot("app_config", "global")
            val ref = db.collection("app_config").document("global")
            val snap = ref.get().await()
            val nextVer = ((snap.getLong("globalConfigVersion") ?: 1L) + 1L).coerceAtMost(99_999_999L)
            val safeMethod = if (defaultMethodId in PrayerCalcMethod.entries.map { it.id }) defaultMethodId else "makkah"
            val safeMadhab = if (defaultAsrMadhabId in setOf("shafi", "hanafi")) defaultAsrMadhabId else "shafi"
            val safeHighLat = if (defaultHighLatRuleId in setOf("auto", "none", "one_seventh", "middle_of_night", "angle_based")) defaultHighLatRuleId else "auto"
            val safeFajr = defaultFajrOffset.coerceIn(-30, 30).toLong()
            val safeMaghrib = defaultMaghribOffset.coerceIn(-30, 30).toLong()

            val fields = mutableMapOf<String, Any>(
                "defaultPrayerMethodId" to safeMethod,
                "defaultAsrMadhabId" to safeMadhab,
                "defaultHighLatRuleId" to safeHighLat,
                "defaultFajrOffset" to safeFajr,
                "defaultMaghribOffset" to safeMaghrib,
                "globalConfigVersion" to nextVer,
                "lastPublishedBy" to actorEmail(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (snap.exists()) {
                ref.update(fields).await()
            } else {
                fields["defaultReciterId"] = "ar.alafasy"
                fields["defaultTafsirId"] = "ar.muyassar"
                fields["announcementAr"] = ""
                fields["announcementEn"] = ""
                fields["maintenanceMode"] = false
                fields["enabledLanguages"] = listOf("ar", "en")
                fields["createdAt"] = FieldValue.serverTimestamp()
                ref.set(fields).await()
            }
            logActionWithUndo(
                action = "save_prayer_defaults",
                target = "$safeMethod / $safeMadhab / v$nextVer",
                section = AdminSection.PRAYER_SETTINGS.key,
                targetCollection = "app_config",
                targetDocId = "global",
                previousSnapshotJson = prevSnap,
                canUndo = true
            )
            Result.success(nextVer)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun saveHijriDayOffsetAdmin(offsetDays: Int): Result<Long> {
        val path = "app_config/global"
        return try {
            requireUserId()
            val safeOffset = offsetDays.coerceIn(-2, 2).toLong()
            val prevSnap = captureDocumentSnapshot("app_config", "global")
            val ref = db.collection("app_config").document("global")
            val snap = ref.get().await()
            val nextVer = ((snap.getLong("globalConfigVersion") ?: 1L) + 1L).coerceAtMost(99_999_999L)
            val fields = mutableMapOf<String, Any>(
                "hijriDayOffset" to safeOffset,
                "globalConfigVersion" to nextVer,
                "lastPublishedBy" to actorEmail(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (snap.exists()) {
                ref.update(fields).await()
            } else {
                fields["defaultReciterId"] = "ar.alafasy"
                fields["defaultTafsirId"] = "ar.muyassar"
                fields["announcementAr"] = ""
                fields["announcementEn"] = ""
                fields["maintenanceMode"] = false
                fields["enabledLanguages"] = listOf("ar", "en")
                fields["createdAt"] = FieldValue.serverTimestamp()
                ref.set(fields).await()
            }
            logActionWithUndo(
                action = "save_hijri_offset",
                target = "hijriOffset=${if (safeOffset > 0) "+$safeOffset" else "$safeOffset"} / v$nextVer",
                section = AdminSection.PRAYER_SETTINGS.key,
                targetCollection = "app_config",
                targetDocId = "global",
                previousSnapshotJson = prevSnap,
                canUndo = true
            )
            Result.success(nextVer)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    // ─── Section 7: Notifications (Announcements) Full CRUD ────────────────────

    suspend fun saveAnnouncementAdmin(doc: AnnouncementDoc): Result<String> {
        val cleanId = if (doc.id.isNotBlank()) AdminSuiteValidator.sanitizeId(doc.id, "ann")
        else db.collection("announcements").document().id
        val path = "announcements/$cleanId"
        return try {
            requireUserId()
            require(doc.titleAr.isNotBlank() && doc.bodyAr.isNotBlank()) { "Arabic title and body are required" }
            require(AdminSuiteValidator.isValidIsoDateOrEmpty(doc.scheduledDate)) { "Invalid scheduled date (YYYY-MM-DD)" }
            require(AdminUndoHelper.isValidTimeOrEmpty(doc.scheduledTime)) { "Invalid scheduled time (HH:MM)" }
            require(AdminUndoHelper.isValidHttpsUrlOrEmpty(doc.imageUrl)) { "Image URL must start with https://" }

            val safeAudience = if (doc.targetAudience in AdminUndoHelper.VALID_AUDIENCES) doc.targetAudience else "all"
            val safePriority = if (doc.priority in AdminUndoHelper.VALID_PRIORITIES) doc.priority else "normal"
            val safeDedupe = AdminUndoHelper.buildAnnouncementDedupeKey(doc)
            val computedStatus = when {
                doc.cancelled -> "cancelled"
                !doc.published -> "draft"
                doc.scheduledDate.isNotBlank() -> "scheduled"
                else -> "sent"
            }

            if (doc.id.isBlank() && !doc.cancelled) {
                val dupSnap = db.collection("announcements")
                    .whereEqualTo("dedupeKey", safeDedupe)
                    .get()
                    .await()
                val hasActiveDup = dupSnap.documents.any { d ->
                    d.id != cleanId && d.getBoolean("cancelled") != true
                }
                if (hasActiveDup) {
                    throw IllegalStateException("Duplicate notification blocked (same title, audience & schedule already active)")
                }
            }

            val prevSnap = captureDocumentSnapshot("announcements", cleanId)
            val ref = db.collection("announcements").document(cleanId)
            val snap = ref.get().await()
            val fields = mutableMapOf<String, Any>(
                "titleAr" to doc.titleAr.trim().take(150),
                "titleEn" to doc.titleEn.ifBlank { doc.titleAr }.trim().take(150),
                "bodyAr" to doc.bodyAr.trim().take(1000),
                "bodyEn" to doc.bodyEn.ifBlank { doc.bodyAr }.trim().take(1000),
                "category" to doc.category.ifBlank { "general" }.trim().take(50),
                "published" to (doc.published && !doc.cancelled),
                "targetAudience" to safeAudience,
                "scheduledDate" to doc.scheduledDate.trim(),
                "priority" to safePriority,
                "imageUrl" to doc.imageUrl.trim().take(500),
                "targetSection" to doc.targetSection.ifBlank { "home" }.trim().take(50),
                "scheduledTime" to doc.scheduledTime.trim().take(5),
                "dedupeKey" to safeDedupe,
                "deliveryStatus" to computedStatus,
                "cancelled" to doc.cancelled,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            val isNew = !snap.exists()
            if (isNew) {
                fields["createdAt"] = FieldValue.serverTimestamp()
                ref.set(fields).await()
            } else {
                ref.update(fields).await()
            }
            logActionWithUndo(
                action = when {
                    doc.cancelled -> "cancel_notification"
                    isNew -> "create_notification"
                    else -> "update_notification"
                },
                target = "${doc.titleAr.take(60)} ($computedStatus)",
                section = AdminSection.NOTIFICATIONS.key,
                targetCollection = "announcements",
                targetDocId = cleanId,
                previousSnapshotJson = prevSnap,
                canUndo = true
            )
            Result.success(cleanId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteAnnouncementAdmin(annId: String, titleLabel: String): Result<Unit> {
        val path = "announcements/$annId"
        return try {
            requireUserId()
            val prevSnap = captureDocumentSnapshot("announcements", annId)
            db.collection("announcements").document(annId).delete().await()
            logActionWithUndo(
                action = "delete_notification",
                target = titleLabel.ifBlank { annId }.take(80),
                section = AdminSection.NOTIFICATIONS.key,
                targetCollection = "announcements",
                targetDocId = annId,
                previousSnapshotJson = prevSnap,
                canUndo = prevSnap.isNotBlank() && prevSnap != AdminUndoHelper.MARKER_CREATED
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // ─── Per-Section Admin Member Permissions ──────────────────────────────────

    suspend fun saveAdminMemberPermissions(
        uid: String,
        email: String,
        displayName: String,
        permissions: List<String>,
        enabled: Boolean
    ): Result<Unit> {
        val cleanUid = uid.trim()
        val path = "admins/$cleanUid"
        return try {
            requireUserId()
            require(cleanUid.isNotEmpty() && cleanUid.matches(Regex("^[a-zA-Z0-9_\\-]+$"))) {
                "Invalid user UID"
            }
            val safePerms = permissions.filter { it == "all" || it in AdminSection.ALL_KEYS }.distinct().take(25)
            val ref = db.collection("admins").document(cleanUid)
            val snap = ref.get().await()
            val fields = mutableMapOf<String, Any>(
                "email" to email.trim().take(200),
                "displayName" to displayName.trim().take(120),
                "permissions" to safePerms,
                "enabled" to enabled,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (snap.exists()) {
                ref.update(fields).await()
            } else {
                fields["createdAt"] = FieldValue.serverTimestamp()
                ref.set(fields).await()
            }
            logActionWithUndo(
                action = "update_permissions",
                target = "${email.ifBlank { cleanUid }} (${safePerms.size})",
                section = AdminSection.USERS.key
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteAdminMember(uid: String, emailLabel: String): Result<Unit> {
        val path = "admins/$uid"
        return try {
            requireUserId()
            db.collection("admins").document(uid).delete().await()
            logActionWithUndo(
                action = "revoke_admin",
                target = emailLabel.ifBlank { uid }.take(120),
                section = AdminSection.USERS.key
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // ─── Adhan & Prayer Notifications Manager ──────────────────────────────────

    fun observeAdhanVoices(userId: String): Flow<List<com.example.model.AdhanVoiceDoc>> =
        db.collection("adhan_voices")
            .snapshots()
            .map { snap ->
                snap.toObjects(com.example.model.AdhanVoiceDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedWith(compareBy<com.example.model.AdhanVoiceDoc> { it.category }.thenBy { it.nameAr })
            }
            .catch { handleStreamError(it, OperationType.LIST, "adhan_voices", userId) }

    fun observeAdhanErrorLogs(userId: String): Flow<List<com.example.model.AdhanErrorLogDoc>> =
        db.collection("adhan_error_logs")
            .snapshots()
            .map { snap ->
                snap.toObjects(com.example.model.AdhanErrorLogDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt?.seconds ?: 0L }
            }
            .catch { emit(emptyList()) }

    suspend fun saveAdhanVoiceAdmin(doc: com.example.model.AdhanVoiceDoc): Result<String> {
        val cleanId = AdminSuiteValidator.sanitizeId(
            doc.id.ifBlank { doc.nameEn.ifBlank { doc.nameAr } },
            fallbackPrefix = "adhan_voice"
        )
        val path = "adhan_voices/$cleanId"
        return try {
            requireUserId()
            val error = com.example.model.AdhanManagerValidator.validateVoice(doc)
            require(error == null) { error ?: "Invalid Adhan voice" }

            val prevSnap = captureDocumentSnapshot("adhan_voices", cleanId)
            val ref = db.collection("adhan_voices").document(cleanId)
            val snap = ref.get().await()
            val isNew = !snap.exists()
            val fields = mutableMapOf<String, Any>(
                "nameAr" to doc.nameAr.trim().take(120),
                "nameEn" to doc.nameEn.ifBlank { doc.nameAr }.trim().take(120),
                "muezzinAr" to doc.muezzinAr.trim().take(120),
                "muezzinEn" to doc.muezzinEn.trim().take(120),
                "category" to doc.category,
                "audioUrl" to doc.audioUrl.trim().take(500),
                "localAssetKey" to doc.localAssetKey.trim().take(60),
                "version" to doc.version.coerceIn(1L, 1000L),
                "durationSec" to doc.durationSec.coerceIn(0L, 600L),
                "fileSizeKb" to doc.fileSizeKb.coerceIn(0L, 50000L),
                "active" to doc.active,
                "isDefaultStandard" to doc.isDefaultStandard,
                "isDefaultFajr" to doc.isDefaultFajr,
                "isDefaultShort" to doc.isDefaultShort,
                "notes" to doc.notes.trim().take(400),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (isNew) {
                fields["createdAt"] = FieldValue.serverTimestamp()
                ref.set(fields).await()
            } else {
                ref.update(fields).await()
            }
            logActionWithUndo(
                action = if (isNew) "create_adhan_voice" else "update_adhan_voice",
                target = "${doc.nameAr.take(60)} (v${doc.version})",
                section = AdminSection.ADHAN_MANAGER.key,
                targetCollection = "adhan_voices",
                targetDocId = cleanId,
                previousSnapshotJson = prevSnap,
                canUndo = true
            )
            Result.success(cleanId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteAdhanVoiceAdmin(voiceId: String, label: String): Result<Unit> {
        val path = "adhan_voices/$voiceId"
        return try {
            requireUserId()
            val prevSnap = captureDocumentSnapshot("adhan_voices", voiceId)
            db.collection("adhan_voices").document(voiceId).delete().await()
            logActionWithUndo(
                action = "delete_adhan_voice",
                target = label.ifBlank { voiceId }.take(80),
                section = AdminSection.ADHAN_MANAGER.key,
                targetCollection = "adhan_voices",
                targetDocId = voiceId,
                previousSnapshotJson = prevSnap,
                canUndo = prevSnap.isNotBlank() && prevSnap != AdminUndoHelper.MARKER_CREATED
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun seedBuiltInAdhanVoicesAdmin(): Result<Unit> = try {
        requireUserId()
        val seeds = listOf(
            com.example.model.AdhanVoiceDoc(id = "builtin_makkah", nameAr = "أذان مكة المكرمة (الشيخ علي ملا)", nameEn = "Makkah Adhan (Sheikh Ali Mullah)", muezzinAr = "الشيخ علي أحمد ملا", muezzinEn = "Sheikh Ali Ahmed Mullah", category = "standard", localAssetKey = "adhan_makkah", version = 3L, durationSec = 26L, fileSizeKb = 154L, active = true, isDefaultStandard = true),
            com.example.model.AdhanVoiceDoc(id = "builtin_madinah", nameAr = "أذان المسجد النبوي (المدينة المنورة)", nameEn = "Madinah Adhan (Masjid an-Nabawi)", muezzinAr = "مؤذن الحرم النبوي", muezzinEn = "Masjid an-Nabawi Muezzin", category = "standard", localAssetKey = "adhan_madinah", version = 3L, durationSec = 26L, fileSizeKb = 154L, active = true),
            com.example.model.AdhanVoiceDoc(id = "builtin_alafasy", nameAr = "أذان الجمعة — الحرم المكي", nameEn = "Friday Adhan — Masjid al-Haram", muezzinAr = "مؤذن الحرم المكي", muezzinEn = "Masjid al-Haram Muezzin", category = "standard", localAssetKey = "adhan_alafasy", version = 3L, durationSec = 26L, fileSizeKb = 154L, active = true),
            com.example.model.AdhanVoiceDoc(id = "builtin_fajr", nameAr = "أذان الفجر — الحرم المكي (مستقل)", nameEn = "Fajr Adhan — Makkah (Independent)", muezzinAr = "مؤذن الفجر بالحرم المكي", muezzinEn = "Makkah Fajr Muezzin", category = "fajr", localAssetKey = "adhan_fajr_special", version = 3L, durationSec = 26L, fileSizeKb = 154L, active = true, isDefaultFajr = true),
            com.example.model.AdhanVoiceDoc(id = "builtin_short", nameAr = "تنبيه صلاة قصير", nameEn = "Short Alert Chime", muezzinAr = "مدمج محلياً", muezzinEn = "Built-in Local", category = "short", localAssetKey = "adhan_short_tone", version = 3L, durationSec = 1L, fileSizeKb = 12L, active = true, isDefaultShort = true)
        )
        seeds.forEach { v ->
            val ref = db.collection("adhan_voices").document(v.id)
            if (!ref.get().await().exists()) {
                ref.set(
                    mapOf(
                        "nameAr" to v.nameAr,
                        "nameEn" to v.nameEn,
                        "muezzinAr" to v.muezzinAr,
                        "muezzinEn" to v.muezzinEn,
                        "category" to v.category,
                        "audioUrl" to "",
                        "localAssetKey" to v.localAssetKey,
                        "version" to v.version,
                        "durationSec" to v.durationSec,
                        "fileSizeKb" to v.fileSizeKb,
                        "active" to v.active,
                        "isDefaultStandard" to v.isDefaultStandard,
                        "isDefaultFajr" to v.isDefaultFajr,
                        "isDefaultShort" to v.isDefaultShort,
                        "notes" to "",
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
        }
        logActionWithUndo("seed_adhan_voices", "built_in_adhan_voices", section = AdminSection.ADHAN_MANAGER.key)
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.WRITE, "adhan_voices")
        Result.failure(e)
    }

    suspend fun saveAdhanDefaultsAdmin(
        defaultModeId: String,
        defaultVoiceId: String,
        defaultFajrVoiceId: String,
        defaultShortToneId: String,
        defaultPreAlertMin: Int,
        enabledPrayers: List<String>
    ): Result<Long> {
        val path = "app_config/global"
        return try {
            requireUserId()
            val safeMode = if (defaultModeId in com.example.model.AdhanManagerValidator.VALID_MODES) defaultModeId else "adhan"
            val safePre = if (defaultPreAlertMin in com.example.model.AdhanManagerValidator.VALID_PRE_ALERTS) defaultPreAlertMin.toLong() else 10L
            val safePrayers = enabledPrayers.filter { it in com.example.model.AdhanManagerValidator.VALID_PRAYERS }.distinct().take(5)

            val prevSnap = captureDocumentSnapshot("app_config", "global")
            val ref = db.collection("app_config").document("global")
            val snap = ref.get().await()
            val nextCatalogVer = ((snap.getLong("adhanAudioCatalogVersion") ?: 1L) + 1L).coerceAtMost(999_999L)
            val nextGlobalVer = ((snap.getLong("globalConfigVersion") ?: 1L) + 1L).coerceAtMost(99_999_999L)

            val fields = mutableMapOf<String, Any>(
                "adhanDefaultModeId" to safeMode,
                "adhanDefaultVoiceId" to defaultVoiceId.ifBlank { "makkah" }.take(80),
                "adhanDefaultFajrVoiceId" to defaultFajrVoiceId.ifBlank { "fajr_special" }.take(80),
                "adhanDefaultShortToneId" to defaultShortToneId.ifBlank { "short_tone" }.take(80),
                "adhanDefaultPreAlertMin" to safePre,
                "adhanDefaultEnabledPrayers" to safePrayers,
                "adhanAudioCatalogVersion" to nextCatalogVer,
                "globalConfigVersion" to nextGlobalVer,
                "lastPublishedBy" to actorEmail(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (snap.exists()) {
                ref.update(fields).await()
            } else {
                fields["defaultReciterId"] = "ar.alafasy"
                fields["defaultTafsirId"] = "ar.muyassar"
                fields["announcementAr"] = ""
                fields["announcementEn"] = ""
                fields["maintenanceMode"] = false
                fields["enabledLanguages"] = listOf("ar", "en")
                fields["createdAt"] = FieldValue.serverTimestamp()
                ref.set(fields).await()
            }
            logActionWithUndo(
                action = "save_adhan_defaults",
                target = "mode=$safeMode, pre=$safePre, catV=$nextCatalogVer",
                section = AdminSection.ADHAN_MANAGER.key,
                targetCollection = "app_config",
                targetDocId = "global",
                previousSnapshotJson = prevSnap,
                canUndo = true
            )
            Result.success(nextCatalogVer)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun reportAdhanError(
        cityId: String,
        prayerKey: String,
        errorCode: String,
        errorMessage: String,
        androidApi: Int,
        canExactAlarm: Boolean,
        hasNotifPermission: Boolean,
        appVersion: String
    ): Result<Unit> {
        val docRef = db.collection("adhan_error_logs").document()
        return try {
            val uid = requireUserId()
            val payload = linkedMapOf<String, Any>(
                "userId" to uid,
                "cityId" to cityId.take(128),
                "prayerKey" to prayerKey.take(30),
                "errorCode" to errorCode.ifBlank { "unknown" }.take(80),
                "errorMessage" to errorMessage.ifBlank { "Diagnostic report" }.take(600),
                "androidApi" to androidApi.coerceIn(1, 100).toLong(),
                "canExactAlarm" to canExactAlarm,
                "hasNotifPermission" to hasNotifPermission,
                "appVersion" to appVersion.take(40),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun deleteAdhanErrorLogAdmin(errorId: String): Result<Unit> = try {
        requireUserId()
        db.collection("adhan_error_logs").document(errorId).delete().await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.DELETE, "adhan_error_logs/$errorId")
        Result.failure(e)
    }
}
