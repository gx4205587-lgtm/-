package com.example.data

import com.example.model.EncyclopediaBookDoc
import com.example.model.GroupKhatmahDoc
import com.example.model.KhatmahJuzClaimDoc
import com.example.model.UserBackupDoc
import com.example.model.UserReportDoc
import com.example.model.UserReportStatus
import com.example.model.UserReportType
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

class EncyclopediaFirestoreRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    private fun requireUid(): String =
        auth.currentUser?.uid ?: throw IllegalStateException("Google Sign-In required.")

    private fun <T> unwrapOrThrowCancellation(error: Throwable, fallback: T): T {
        val fsErr = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (fsErr == null && error is CancellationException) throw error
        return fallback
    }

    // -------------------------------------------------------------------------
    // 1. Group Khatmahs & Juz Claims
    // -------------------------------------------------------------------------

    fun observeMyGroupKhatmahs(uid: String): Flow<List<GroupKhatmahDoc>> =
        db.collection("group_khatmahs")
            .whereArrayContains("memberUids", uid)
            .snapshots()
            .map { snap ->
                snap.documents.mapNotNull {
                    it.toObject(GroupKhatmahDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }.sortedByDescending { it.updatedAt?.seconds ?: 0L }
            }
            .catch { emit(unwrapOrThrowCancellation(it, emptyList())) }

    fun observeAllGroupKhatmahsForAdmin(): Flow<List<GroupKhatmahDoc>> =
        db.collection("group_khatmahs")
            .snapshots()
            .map { snap ->
                snap.documents.mapNotNull {
                    it.toObject(GroupKhatmahDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }.sortedByDescending { it.updatedAt?.seconds ?: 0L }
            }
            .catch { emit(unwrapOrThrowCancellation(it, emptyList())) }

    fun observeKhatmahJuzClaims(khatmahId: String): Flow<List<KhatmahJuzClaimDoc>> =
        db.collection("group_khatmahs").document(khatmahId)
            .collection("juz_claims")
            .snapshots()
            .map { snap ->
                snap.documents.mapNotNull {
                    it.toObject(KhatmahJuzClaimDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }.sortedBy { it.juzNumber }
            }
            .catch { emit(unwrapOrThrowCancellation(it, emptyList())) }

    suspend fun createGroupKhatmah(
        title: String,
        description: String,
        targetDays: Int,
        ownerName: String
    ): Result<GroupKhatmahDoc> = try {
        val uid = requireUid()
        val cleanTitle = title.trim().take(120)
        require(cleanTitle.length >= 2) { "Title must be at least 2 characters." }
        val inviteCode = generateInviteCode()
        val docId = "gk_${System.currentTimeMillis()}_${inviteCode.take(4).lowercase()}"
        val cleanOwnerName = ownerName.trim().ifBlank { "مشارك" }.take(100)
        val payload = mapOf(
            "title" to cleanTitle,
            "description" to description.trim().take(300),
            "inviteCode" to inviteCode,
            "ownerUid" to uid,
            "ownerName" to cleanOwnerName,
            "targetDays" to targetDays.coerceIn(1, 365).toLong(),
            "memberUids" to listOf(uid),
            "completedJuzCount" to 0L,
            "status" to "active",
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        )
        db.collection("group_khatmahs").document(docId).set(payload).await()
        Result.success(
            GroupKhatmahDoc(
                id = docId,
                title = cleanTitle,
                description = description.trim().take(300),
                inviteCode = inviteCode,
                ownerUid = uid,
                ownerName = cleanOwnerName,
                targetDays = targetDays.coerceIn(1, 365).toLong(),
                memberUids = listOf(uid),
                completedJuzCount = 0L,
                status = "active"
            )
        )
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

    suspend fun joinGroupKhatmahByCode(rawCode: String): Result<GroupKhatmahDoc> = try {
        val uid = requireUid()
        val code = rawCode.trim().uppercase().replace(Regex("[^A-Z0-9]"), "")
        require(code.length in 4..16) { "Invalid invite code." }
        val snap = db.collection("group_khatmahs")
            .whereEqualTo("inviteCode", code)
            .limit(1)
            .get()
            .await()
        val doc = snap.documents.firstOrNull()
            ?: throw IllegalStateException("Khatmah not found for invite code.")
        val model = doc.toObject(GroupKhatmahDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            ?: throw IllegalStateException("Invalid khatmah record.")
        val updatedMembers = (model.memberUids + uid).distinct().take(100)
        db.collection("group_khatmahs").document(doc.id).update(
            mapOf(
                "memberUids" to updatedMembers,
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
        Result.success(model.copy(memberUids = updatedMembers))
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

    suspend fun toggleJuzClaimOrCompletion(
        khatmahId: String,
        juzNumber: Int,
        participantName: String,
        existingClaim: KhatmahJuzClaimDoc?,
        markCompleted: Boolean? = null
    ): Result<Unit> = try {
        val uid = requireUid()
        val safeJuz = juzNumber.coerceIn(1, 30)
        val claimId = "juz_$safeJuz"
        val khatmahRef = db.collection("group_khatmahs").document(khatmahId)
        val claimRef = khatmahRef.collection("juz_claims").document(claimId)
        val cleanName = participantName.trim().ifBlank { "قارئ" }.take(100)

        if (existingClaim == null) {
            claimRef.set(
                mapOf(
                    "juzNumber" to safeJuz.toLong(),
                    "claimedByUid" to uid,
                    "claimedByName" to cleanName,
                    "completed" to (markCompleted ?: false),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        } else {
            val nextCompleted = markCompleted ?: !existingClaim.completed
            claimRef.update(
                mapOf(
                    "claimedByUid" to if (existingClaim.claimedByUid.isBlank()) uid else existingClaim.claimedByUid,
                    "claimedByName" to if (existingClaim.claimedByName.isBlank()) cleanName else existingClaim.claimedByName,
                    "completed" to nextCompleted,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }

        // Recompute completed Juz count cleanly
        val claimsSnap = khatmahRef.collection("juz_claims").get().await()
        val completedCount = claimsSnap.documents.count { (it.getBoolean("completed") == true) }.coerceIn(0, 30)
        val parentSnap = khatmahRef.get().await()
        val currentMembers = (parentSnap.get("memberUids") as? List<*>)
            ?.filterIsInstance<String>()
            .orEmpty()
        val nextMembers = (currentMembers + uid).distinct().take(100)
        khatmahRef.update(
            mapOf(
                "memberUids" to nextMembers,
                "completedJuzCount" to completedCount.toLong(),
                "status" to if (completedCount >= 30) "completed" else "active",
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

    suspend fun deleteGroupKhatmah(khatmahId: String): Result<Unit> = try {
        requireUid()
        db.collection("group_khatmahs").document(khatmahId).delete().await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

    // -------------------------------------------------------------------------
    // 2. User Reports & Suggestions
    // -------------------------------------------------------------------------

    fun observeMyReports(uid: String): Flow<List<UserReportDoc>> =
        db.collection("user_reports")
            .whereEqualTo("userId", uid)
            .snapshots()
            .map { snap ->
                snap.documents.mapNotNull {
                    it.toObject(UserReportDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }.sortedByDescending { it.createdAt?.seconds ?: 0L }
            }
            .catch { emit(unwrapOrThrowCancellation(it, emptyList())) }

    fun observeAllReportsForAdmin(): Flow<List<UserReportDoc>> =
        db.collection("user_reports")
            .snapshots()
            .map { snap ->
                snap.documents.mapNotNull {
                    it.toObject(UserReportDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }.sortedByDescending { it.createdAt?.seconds ?: 0L }
            }
            .catch {
                handleFirestoreError(it, OperationType.LIST, "user_reports")
                emit(unwrapOrThrowCancellation(it, emptyList()))
            }

    suspend fun submitUserReport(
        type: UserReportType,
        targetRef: String,
        title: String,
        description: String,
        reporterName: String
    ): Result<String> = try {
        val uid = requireUid()
        val cleanTitle = title.trim().take(150)
        val cleanDesc = description.trim().take(1500)
        require(cleanTitle.length >= 2) { "Report title too short." }
        require(cleanDesc.length >= 3) { "Description too short." }
        val docId = "rep_${System.currentTimeMillis()}_${uid.take(6)}"
        db.collection("user_reports").document(docId).set(
            mapOf(
                "userId" to uid,
                "reporterName" to reporterName.trim().take(100),
                "type" to type.key,
                "targetRef" to targetRef.trim().take(160),
                "title" to cleanTitle,
                "description" to cleanDesc,
                "status" to UserReportStatus.PENDING.key,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
        Result.success(docId)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

    suspend fun updateReportStatusByAdmin(
        reportId: String,
        status: UserReportStatus,
        adminNote: String
    ): Result<Unit> = try {
        val uid = requireUid()
        db.collection("user_reports").document(reportId).update(
            mapOf(
                "status" to status.key,
                "adminNote" to adminNote.trim().take(600),
                "resolvedByUid" to uid,
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

    // -------------------------------------------------------------------------
    // 3. Cloud Backups
    // -------------------------------------------------------------------------

    fun observeUserBackups(uid: String): Flow<List<UserBackupDoc>> =
        db.collection("users").document(uid).collection("backups")
            .snapshots()
            .map { snap ->
                snap.documents.mapNotNull {
                    it.toObject(UserBackupDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }.sortedByDescending { it.createdAt?.seconds ?: 0L }
            }
            .catch { emit(unwrapOrThrowCancellation(it, emptyList())) }

    suspend fun uploadUserBackup(
        summary: String,
        itemsCount: Int,
        payloadJson: String,
        appVersion: String = "2.0"
    ): Result<String> = try {
        val uid = requireUid()
        require(payloadJson.length in 2..490_000) { "Backup JSON exceeds size bounds." }
        val backupId = "bk_${System.currentTimeMillis()}"
        db.collection("users").document(uid).collection("backups").document(backupId).set(
            mapOf(
                "userId" to uid,
                "appVersion" to appVersion.take(32),
                "summary" to summary.trim().ifBlank { "Noor Al-Hijrain Backup" }.take(240),
                "itemsCount" to itemsCount.coerceIn(0, 50000).toLong(),
                "payloadJson" to payloadJson,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
        Result.success(backupId)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

    suspend fun deleteUserBackup(backupId: String): Result<Unit> = try {
        val uid = requireUid()
        db.collection("users").document(uid).collection("backups").document(backupId).delete().await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

    // -------------------------------------------------------------------------
    // 4. Admin-Managed Encyclopedia Books
    // -------------------------------------------------------------------------

    fun observePublishedBooks(): Flow<List<EncyclopediaBookDoc>> =
        db.collection("encyclopedia_books")
            .whereEqualTo("published", true)
            .snapshots()
            .map { snap ->
                snap.documents.mapNotNull {
                    it.toObject(EncyclopediaBookDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
            }
            .catch { emit(unwrapOrThrowCancellation(it, emptyList())) }

    fun observeAllBooksForAdmin(): Flow<List<EncyclopediaBookDoc>> =
        db.collection("encyclopedia_books")
            .snapshots()
            .map { snap ->
                snap.documents.mapNotNull {
                    it.toObject(EncyclopediaBookDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
            }
            .catch {
                handleFirestoreError(it, OperationType.LIST, "encyclopedia_books")
                emit(unwrapOrThrowCancellation(it, emptyList()))
            }

    suspend fun saveEncyclopediaBook(book: EncyclopediaBookDoc): Result<Unit> = try {
        requireUid()
        val cleanTitleAr = book.titleAr.trim().take(150)
        val cleanTitleEn = book.titleEn.trim().take(150)
        val cleanAuthorAr = book.authorAr.trim().take(120)
        val cleanAuthorEn = book.authorEn.trim().take(120)
        val cleanDescAr = book.descriptionAr.trim().take(1500)
        val cleanLicense = book.licenseInfo.trim().ifBlank { "Public Domain / Open License" }.take(300)
        val cleanSourceUrl = book.sourceUrl.trim().take(500)
        require(cleanTitleAr.isNotBlank() || cleanTitleEn.isNotBlank()) { "أدخل عنوان الكتاب أولاً" }
        require(cleanAuthorAr.isNotBlank() || cleanAuthorEn.isNotBlank()) { "أدخل اسم المؤلف أولاً" }
        require(cleanLicense.length >= 3) { "معلومات الترخيص قصيرة جداً" }
        require(cleanSourceUrl.isBlank() || cleanSourceUrl.startsWith("https://", ignoreCase = true)) {
            "يجب أن يبدأ رابط المصدر بـ https://"
        }
        val id = book.id.ifBlank { "book_${System.currentTimeMillis()}" }
        val payload = mapOf(
            "titleAr" to cleanTitleAr.ifBlank { cleanTitleEn },
            "titleEn" to cleanTitleEn.ifBlank { cleanTitleAr },
            "authorAr" to cleanAuthorAr.ifBlank { cleanAuthorEn },
            "authorEn" to cleanAuthorEn.ifBlank { cleanAuthorAr },
            "categoryAr" to book.categoryAr.trim().ifBlank { "عام" }.take(80),
            "descriptionAr" to cleanDescAr,
            "licenseInfo" to cleanLicense,
            "licenseVerified" to book.licenseVerified,
            "published" to book.published,
            "sourceUrl" to cleanSourceUrl,
            "updatedAt" to FieldValue.serverTimestamp()
        )
        val ref = db.collection("encyclopedia_books").document(id)
        val exists = ref.get().await().exists()
        if (exists) {
            ref.update(payload).await()
        } else {
            ref.set(payload + ("createdAt" to FieldValue.serverTimestamp())).await()
        }
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.WRITE, "encyclopedia_books/${book.id.ifBlank { "new" }}")
        Result.failure(e)
    }

    suspend fun deleteEncyclopediaBook(bookId: String): Result<Unit> = try {
        requireUid()
        db.collection("encyclopedia_books").document(bookId).delete().await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.DELETE, "encyclopedia_books/$bookId")
        Result.failure(e)
    }

    private fun generateInviteCode(): String {
        val chars = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
        return buildString {
            append("NR")
            repeat(6) { append(chars[(Math.random() * chars.length).toInt().coerceIn(0, chars.lastIndex)]) }
        }
    }
}
