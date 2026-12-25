package com.example.data

import com.example.model.AnnouncementDoc
import com.example.model.AppConfigDoc
import com.example.model.AzkarProgressDoc
import com.example.model.BookmarkDoc
import com.example.model.CityDoc
import com.example.model.CityValidator
import com.example.model.IslamicSeasonDoc
import com.example.model.IslamicSeasonPresets
import com.example.model.IslamicSeasonResolver
import com.example.model.QuizResultDoc
import com.example.model.ReadingLogDoc
import com.example.model.ReciterDoc
import com.example.model.UserProfile
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.SetOptions
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class FirestoreRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    val adminSuite: AdminSuiteRepository by lazy { AdminSuiteRepository(db, auth) }
    val encyclopediaCloud: EncyclopediaFirestoreRepository by lazy { EncyclopediaFirestoreRepository(db, auth) }
    val weatherCloud: WeatherFirestoreRepository by lazy { WeatherFirestoreRepository(db, auth) }
    val appReleaseCloud: AppReleaseRepository by lazy { AppReleaseRepository(db, auth) }
    val featureFlagsCloud: FeatureFlagsRepository by lazy { FeatureFlagsRepository(db, auth) }

    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")

    suspend fun syncAudioQualityPolicy(): com.example.model.AudioQualityPolicy? =
        if (auth.currentUser == null) null else com.example.model.AudioQualityPolicyStore.syncFromFirestore(db)

    suspend fun saveAudioQualityPolicy(
        policy: com.example.model.AudioQualityPolicy,
        updatedByEmail: String
    ): Result<com.example.model.AudioQualityPolicy> {
        requireUserId()
        return com.example.model.AudioQualityPolicyStore.saveToFirestore(db, policy, updatedByEmail)
    }

    suspend fun syncHomeTicker(): com.example.model.HomeTickerBundle? =
        if (auth.currentUser == null) null else com.example.model.HomeTickerStore.syncFromFirestore(db)

    fun observeHomeTickerRealtime(): Pair<com.google.firebase.firestore.ListenerRegistration, com.google.firebase.firestore.ListenerRegistration>? =
        if (auth.currentUser == null) null else com.example.model.HomeTickerStore.observeRealtime(db)

    suspend fun saveHomeTickerConfig(
        config: com.example.model.HomeTickerConfig,
        updatedByEmail: String
    ): Result<com.example.model.HomeTickerConfig> {
        requireUserId()
        return com.example.model.HomeTickerStore.saveConfigToFirestore(db, config, updatedByEmail)
    }

    suspend fun upsertHomeTickerItem(
        item: com.example.model.HomeTickerItem,
        updatedByEmail: String
    ): Result<com.example.model.HomeTickerItem> {
        requireUserId()
        return com.example.model.HomeTickerStore.upsertItemInFirestore(db, item, updatedByEmail)
    }

    suspend fun deleteHomeTickerItem(itemId: String): Result<Unit> {
        requireUserId()
        return com.example.model.HomeTickerStore.deleteItemInFirestore(db, itemId)
    }

    suspend fun syncBrandLogoConfig(): com.example.model.BrandLogoConfig? =
        if (auth.currentUser == null) null else com.example.model.BrandLogoStore.syncFromFirestore(db)

    suspend fun saveBrandLogoConfig(
        config: com.example.model.BrandLogoConfig,
        updatedByEmail: String
    ): Result<com.example.model.BrandLogoConfig> {
        requireUserId()
        return com.example.model.BrandLogoStore.saveToFirestore(db, config, updatedByEmail)
    }

    fun todayKey(): String = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())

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

    suspend fun ensureUserProfile(userId: String, displayName: String, email: String): Result<Unit> {
        val path = "users/$userId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Authenticated user mismatch." }
            val ref = db.collection("users").document(userId)
            val snap = ref.get().await()
            if (!snap.exists()) {
                val payload = mapOf(
                    "userId" to uid,
                    "displayName" to displayName.take(120),
                    "email" to email.take(200),
                    "role" to "user",
                    "lastSurah" to 1L,
                    "lastAyah" to 1L,
                    "lastPage" to 1L,
                    "dailyGoalPages" to 4L,
                    "pagesReadToday" to 0L,
                    "totalPagesRead" to 0L,
                    "streakDays" to 1L,
                    "khatmahTargetDays" to 30L,
                    "khatmahCompletedJuz" to emptyList<Long>(),
                    "fontSizeSp" to 26L,
                    "themeMode" to "system",
                    "language" to "ar",
                    "selectedReciterId" to "ar.alafasy",
                    "selectedTranslationId" to "en.sahih",
                    "selectedTafsirId" to "ar.muyassar",
                    "reminderEnabled" to false,
                    "reminderHour" to 20L,
                    "reminderMinute" to 0L,
                    "tasbihTotal" to 0L,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                ref.set(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    fun observeUserProfile(userId: String): Flow<UserProfile?> =
        db.collection("users").document(userId)
            .snapshots()
            .map { snap ->
                snap.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            }
            .catch { handleStreamError(it, OperationType.GET, "users/$userId", userId) }

    suspend fun fetchUserProfileOnce(userId: String): UserProfile? = try {
        val uid = requireUserId()
        check(uid == userId) { "Authenticated user mismatch." }
        db.collection("users").document(userId).get().await()
            .toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
    } catch (e: CancellationException) {
        throw e
    } catch (_: Exception) {
        null
    }

    suspend fun updateUserFields(userId: String, fields: Map<String, Any>): Result<Unit> {
        val path = "users/$userId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Authenticated user mismatch." }
            val safePayload = fields.filterValues { it != null }.toMutableMap()
            safePayload["updatedAt"] = FieldValue.serverTimestamp()
            db.collection("users").document(userId).update(safePayload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    // Bookmarks
    fun observeBookmarks(userId: String): Flow<List<BookmarkDoc>> =
        db.collection("users").document(userId).collection("bookmarks")
            .snapshots()
            .map { snap ->
                snap.toObjects(BookmarkDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt?.seconds ?: 0L }
            }
            .catch { handleStreamError(it, OperationType.LIST, "users/$userId/bookmarks", userId) }

    suspend fun addBookmark(
        userId: String,
        surahNumber: Int,
        surahNameAr: String,
        surahNameEn: String,
        ayahNumber: Int,
        ayahText: String,
        page: Int,
        juz: Int,
        note: String = ""
    ): Result<Unit> {
        val docId = "s${surahNumber}_a${ayahNumber}"
        val path = "users/$userId/bookmarks/$docId"
        return try {
            val uid = requireUserId()
            check(uid == userId)
            val payload = mapOf(
                "userId" to uid,
                "surahNumber" to surahNumber.coerceIn(1, 114).toLong(),
                "surahNameAr" to surahNameAr.take(100),
                "surahNameEn" to surahNameEn.take(100),
                "ayahNumber" to ayahNumber.coerceIn(1, 286).toLong(),
                "ayahText" to ayahText.take(4000),
                "page" to page.coerceIn(1, 604).toLong(),
                "juz" to juz.coerceIn(1, 30).toLong(),
                "note" to note.take(500),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.collection("users").document(userId).collection("bookmarks").document(docId)
                .set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun removeBookmark(userId: String, bookmarkId: String): Result<Unit> {
        val path = "users/$userId/bookmarks/$bookmarkId"
        return try {
            val uid = requireUserId()
            check(uid == userId)
            db.collection("users").document(userId).collection("bookmarks").document(bookmarkId)
                .delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // Azkar Progress
    fun observeAzkarProgress(userId: String): Flow<Map<String, AzkarProgressDoc>> =
        db.collection("users").document(userId).collection("azkar_progress")
            .snapshots()
            .map { snap ->
                snap.toObjects(AzkarProgressDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .associateBy { it.id }
            }
            .catch { handleStreamError(it, OperationType.LIST, "users/$userId/azkar_progress", userId) }

    suspend fun saveAzkarProgress(
        userId: String,
        zikrId: String,
        category: String,
        count: Int,
        target: Int
    ): Result<Unit> {
        val path = "users/$userId/azkar_progress/$zikrId"
        return try {
            val uid = requireUserId()
            check(uid == userId)
            val docRef = db.collection("users").document(userId).collection("azkar_progress").document(zikrId)
            val snap = docRef.get().await()
            val today = todayKey()
            if (snap.exists()) {
                docRef.update(
                    mapOf(
                        "count" to count.coerceIn(0, 10000).toLong(),
                        "target" to target.coerceIn(1, 10000).toLong(),
                        "dateKey" to today,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                docRef.set(
                    mapOf(
                        "userId" to uid,
                        "category" to category.take(60),
                        "count" to count.coerceIn(0, 10000).toLong(),
                        "target" to target.coerceIn(1, 10000).toLong(),
                        "dateKey" to today,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    // Reading Logs
    fun observeReadingLogs(userId: String): Flow<List<ReadingLogDoc>> =
        db.collection("users").document(userId).collection("reading_logs")
            .snapshots()
            .map { snap ->
                snap.toObjects(ReadingLogDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedBy { it.dateKey }
            }
            .catch { handleStreamError(it, OperationType.LIST, "users/$userId/reading_logs", userId) }

    suspend fun logReadingProgress(
        userId: String,
        addedPages: Int,
        addedAyahs: Int
    ): Result<Unit> {
        val dateKey = todayKey()
        val path = "users/$userId/reading_logs/$dateKey"
        return try {
            val uid = requireUserId()
            check(uid == userId)
            val docRef = db.collection("users").document(userId).collection("reading_logs").document(dateKey)
            val snap = docRef.get().await()
            if (snap.exists()) {
                val curPages = (snap.getLong("pagesRead") ?: 0L).coerceAtMost(604L)
                val curAyahs = (snap.getLong("ayahsRead") ?: 0L).coerceAtMost(6236L)
                docRef.update(
                    mapOf(
                        "pagesRead" to (curPages + addedPages).coerceIn(0L, 604L),
                        "ayahsRead" to (curAyahs + addedAyahs).coerceIn(0L, 6236L),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                docRef.set(
                    mapOf(
                        "userId" to uid,
                        "dateKey" to dateKey,
                        "pagesRead" to addedPages.coerceIn(0, 604).toLong(),
                        "ayahsRead" to addedAyahs.coerceIn(0, 6236).toLong(),
                        "minutesSpent" to 5L,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            val userRef = db.collection("users").document(userId)
            userRef.update(
                mapOf(
                    "pagesReadToday" to FieldValue.increment(addedPages.toLong()),
                    "totalPagesRead" to FieldValue.increment(addedPages.toLong()),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    /**
     * Upserts a reading log document by dateKey taking max values, without double-incrementing user profile totals.
     */
    suspend fun upsertReadingLogAbsolute(
        userId: String,
        dateKey: String,
        pagesRead: Int,
        ayahsRead: Int,
        minutesSpent: Int
    ): Result<Unit> {
        val path = "users/$userId/reading_logs/$dateKey"
        return try {
            val uid = requireUserId()
            check(uid == userId)
            val docRef = db.collection("users").document(userId).collection("reading_logs").document(dateKey)
            val snap = docRef.get().await()
            val safePages = pagesRead.coerceIn(0, 604).toLong()
            val safeAyahs = ayahsRead.coerceIn(0, 6236).toLong()
            val safeMin = minutesSpent.coerceIn(0, 1440).toLong()
            if (snap.exists()) {
                val mergedPages = maxOf(snap.getLong("pagesRead") ?: 0L, safePages).coerceIn(0L, 604L)
                val mergedAyahs = maxOf(snap.getLong("ayahsRead") ?: 0L, safeAyahs).coerceIn(0L, 6236L)
                val mergedMin = maxOf(snap.getLong("minutesSpent") ?: 0L, safeMin).coerceIn(0L, 1440L)
                docRef.update(
                    mapOf(
                        "pagesRead" to mergedPages,
                        "ayahsRead" to mergedAyahs,
                        "minutesSpent" to mergedMin,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                docRef.set(
                    mapOf(
                        "userId" to uid,
                        "dateKey" to dateKey,
                        "pagesRead" to safePages,
                        "ayahsRead" to safeAyahs,
                        "minutesSpent" to safeMin,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    // Quiz Results
    fun observeQuizResults(userId: String): Flow<List<QuizResultDoc>> =
        db.collection("users").document(userId).collection("quiz_results")
            .snapshots()
            .map { snap ->
                snap.toObjects(QuizResultDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt?.seconds ?: 0L }
            }
            .catch { handleStreamError(it, OperationType.LIST, "users/$userId/quiz_results", userId) }

    suspend fun saveQuizResult(
        userId: String,
        surahNumber: Int,
        surahNameAr: String,
        score: Int,
        totalQuestions: Int,
        docIdOverride: String? = null
    ): Result<Unit> {
        val docRef = if (!docIdOverride.isNullOrBlank()) {
            db.collection("users").document(userId).collection("quiz_results").document(docIdOverride)
        } else {
            db.collection("users").document(userId).collection("quiz_results").document()
        }
        return try {
            val uid = requireUserId()
            check(uid == userId)
            docRef.set(
                mapOf(
                    "userId" to uid,
                    "surahNumber" to surahNumber.coerceIn(0, 114).toLong(),
                    "surahNameAr" to surahNameAr.take(100),
                    "score" to score.coerceIn(0, 100).toLong(),
                    "totalQuestions" to totalQuestions.coerceIn(1, 100).toLong(),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docRef.path)
            Result.failure(e)
        }
    }

    // Shared Catalog & Announcements (readable by signed-in users, writable by Admin)
    fun observeReciters(userId: String): Flow<List<ReciterDoc>> =
        db.collection("reciters")
            .snapshots()
            .map { snap ->
                snap.toObjects(ReciterDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            }
            .catch { handleStreamError(it, OperationType.LIST, "reciters", userId) }

    fun observeAnnouncements(userId: String): Flow<List<AnnouncementDoc>> =
        db.collection("announcements")
            .snapshots()
            .map { snap ->
                snap.toObjects(AnnouncementDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt?.seconds ?: 0L }
            }
            .catch { handleStreamError(it, OperationType.LIST, "announcements", userId) }

    fun observeAppConfig(userId: String): Flow<AppConfigDoc?> =
        db.collection("app_config").document("global")
            .snapshots()
            .map { snap ->
                snap.toObject(AppConfigDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            }
            .catch { handleStreamError(it, OperationType.GET, "app_config/global", userId) }

    // Admin Operations
    suspend fun fetchAllUsersAdmin(): Result<List<UserProfile>> = try {
        requireUserId()
        val snap = db.collection("users").get().await()
        Result.success(snap.toObjects(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE))
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.LIST, "users")
        Result.failure(e)
    }

    suspend fun addReciterAdmin(
        nameAr: String,
        nameEn: String,
        editionId: String,
        style: String,
        riwayah: String = "حفص عن عاصم",
        sourceUrl: String = "",
        photoUrl: String = "",
        licenseInfo: String = "Islamic Network / Tanzil (Licensed)",
        verified: Boolean = true,
        bitrate: Long = 128L,
        lowQualityUrl: String = "",
        mediumQualityUrl: String = "",
        highQualityUrl: String = "",
        lowBitrate: Long = 0L,
        mediumBitrate: Long = 0L,
        highBitrate: Long = 0L,
        audioFormat: String = "mp3"
    ): Result<Unit> {
        val docId = editionId.replace(".", "_").replace(Regex("[^a-zA-Z0-9_-]"), "").ifBlank { "reciter_${System.currentTimeMillis()}" }
        val path = "reciters/$docId"
        return try {
            requireUserId()
            require(nameAr.isNotBlank()) { "أدخل اسم القارئ بالعربية" }
            require(nameEn.isNotBlank()) { "أدخل اسم القارئ بالإنجليزية" }
            require(editionId.isNotBlank()) { "أدخل معرّف الإصدار (Edition ID)" }
            val cleanSource = sourceUrl.trim()
            val cleanPhoto = photoUrl.trim()
            val cleanLow = lowQualityUrl.trim()
            val cleanMed = mediumQualityUrl.trim()
            val cleanHigh = highQualityUrl.trim()
            require(cleanSource.isEmpty() || cleanSource.startsWith("https://", ignoreCase = true)) {
                "رابط مصدر الصوت يجب أن يبدأ بـ https://"
            }
            require(cleanPhoto.isEmpty() || cleanPhoto.startsWith("https://", ignoreCase = true)) {
                "رابط صورة القارئ يجب أن يبدأ بـ https://"
            }
            require(cleanLow.isEmpty() || cleanLow.startsWith("https://", ignoreCase = true)) {
                "رابط الجودة الضعيفة يجب أن يبدأ بـ https://"
            }
            require(cleanMed.isEmpty() || cleanMed.startsWith("https://", ignoreCase = true)) {
                "رابط الجودة المتوسطة يجب أن يبدأ بـ https://"
            }
            require(cleanHigh.isEmpty() || cleanHigh.startsWith("https://", ignoreCase = true)) {
                "رابط الجودة العالية يجب أن يبدأ بـ https://"
            }
            val safeFmt = audioFormat.trim().lowercase().takeIf { it in setOf("mp3", "m4a", "aac", "opus") } ?: "mp3"
            val ref = db.collection("reciters").document(docId)
            val snap = ref.get().await()
            val payload = linkedMapOf<String, Any>(
                "nameAr" to nameAr.trim().take(120),
                "nameEn" to nameEn.trim().take(120),
                "editionId" to editionId.trim().take(80),
                "style" to style.trim().take(80),
                "riwayah" to riwayah.ifBlank { "حفص عن عاصم" }.trim().take(100),
                "sourceUrl" to cleanSource.take(500),
                "photoUrl" to cleanPhoto.take(500),
                "licenseInfo" to licenseInfo.trim().take(200),
                "verified" to verified,
                "bitrate" to bitrate.coerceIn(32L, 320L),
                "lowQualityUrl" to cleanLow.take(500),
                "mediumQualityUrl" to cleanMed.take(500),
                "highQualityUrl" to cleanHigh.take(500),
                "lowBitrate" to lowBitrate.coerceIn(0L, 320L),
                "mediumBitrate" to mediumBitrate.coerceIn(0L, 320L),
                "highBitrate" to highBitrate.coerceIn(0L, 320L),
                "audioFormat" to safeFmt,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (snap.exists()) {
                ref.update(payload).await()
            } else {
                payload["active"] = true
                payload["createdAt"] = FieldValue.serverTimestamp()
                ref.set(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteReciterAdmin(reciterId: String): Result<Unit> {
        val path = "reciters/$reciterId"
        return try {
            requireUserId()
            db.collection("reciters").document(reciterId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun toggleReciterVerifiedAdmin(reciterId: String, verified: Boolean): Result<Unit> {
        val path = "reciters/$reciterId"
        return try {
            requireUserId()
            db.collection("reciters").document(reciterId).update(
                mapOf(
                    "verified" to verified,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun toggleReciterActiveAdmin(reciterId: String, active: Boolean): Result<Unit> {
        val path = "reciters/$reciterId"
        return try {
            requireUserId()
            db.collection("reciters").document(reciterId).update(
                mapOf(
                    "active" to active,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun publishAnnouncementAdmin(titleAr: String, titleEn: String, bodyAr: String, bodyEn: String): Result<Unit> {
        val docRef = db.collection("announcements").document()
        return try {
            requireUserId()
            val cleanTitleAr = titleAr.trim()
            val cleanBodyAr = bodyAr.trim()
            require(cleanTitleAr.isNotBlank() || titleEn.isNotBlank()) { "أدخل عنوان الإشعار أولاً" }
            require(cleanBodyAr.isNotBlank() || bodyEn.isNotBlank()) { "أدخل نص الإشعار أولاً" }
            docRef.set(
                mapOf(
                    "titleAr" to cleanTitleAr.take(150),
                    "titleEn" to titleEn.trim().take(150),
                    "bodyAr" to cleanBodyAr.take(1000),
                    "bodyEn" to bodyEn.trim().take(1000),
                    "category" to "general",
                    "published" to true,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun saveAppConfigAdmin(
        defaultReciterId: String,
        defaultTafsirId: String,
        announcementAr: String,
        announcementEn: String,
        maintenanceMode: Boolean
    ): Result<Unit> {
        val path = "app_config/global"
        return try {
            requireUserId()
            val ref = db.collection("app_config").document("global")
            val snap = ref.get().await()
            if (snap.exists()) {
                ref.update(
                    mapOf(
                        "defaultReciterId" to defaultReciterId.take(80),
                        "defaultTafsirId" to defaultTafsirId.take(80),
                        "announcementAr" to announcementAr.take(500),
                        "announcementEn" to announcementEn.take(500),
                        "maintenanceMode" to maintenanceMode,
                        "enabledLanguages" to listOf("ar", "en"),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                ref.set(
                    mapOf(
                        "defaultReciterId" to defaultReciterId.take(80),
                        "defaultTafsirId" to defaultTafsirId.take(80),
                        "announcementAr" to announcementAr.take(500),
                        "announcementEn" to announcementEn.take(500),
                        "maintenanceMode" to maintenanceMode,
                        "enabledLanguages" to listOf("ar", "en"),
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    ),
                    SetOptions.merge()
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun updateUserRoleAdmin(targetUserId: String, newRole: String): Result<Unit> {
        val path = "users/$targetUserId"
        return try {
            requireUserId()
            db.collection("users").document(targetUserId).update(
                mapOf(
                    "role" to newRole,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            logAdminAction("update_role:$newRole", targetUserId)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    fun observeAdminLogs(userId: String): Flow<List<com.example.model.AdminAuditLogDoc>> =
        db.collection("admin_logs")
            .snapshots()
            .map { snap ->
                snap.toObjects(
                    com.example.model.AdminAuditLogDoc::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                ).sortedByDescending { it.createdAt?.seconds ?: 0L }.take(50)
            }
            .catch { handleStreamError(it, OperationType.LIST, "admin_logs", userId) }

    suspend fun logAdminAction(action: String, target: String): Result<Unit> {
        val docRef = db.collection("admin_logs").document()
        return try {
            val uid = requireUserId()
            val email = auth.currentUser?.email.orEmpty()
            docRef.set(
                mapOf(
                    "actorUid" to uid,
                    "actorEmail" to email.take(200),
                    "action" to action.take(120),
                    "target" to target.take(200),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docRef.path)
            Result.failure(e)
        }
    }

    // Islamic Seasons Manager (Cloud Themes)
    fun observeIslamicSeasons(userId: String): Flow<List<IslamicSeasonDoc>> =
        db.collection("islamic_seasons")
            .snapshots()
            .map { snap ->
                snap.toObjects(IslamicSeasonDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.priority }
            }
            .catch { handleStreamError(it, OperationType.LIST, "islamic_seasons", userId) }

    suspend fun saveIslamicSeasonAdmin(season: IslamicSeasonDoc): Result<Unit> {
        val safeKey = IslamicSeasonResolver.sanitizeSeasonKey(season.seasonKey.ifBlank { season.nameEn })
        val path = "islamic_seasons/$safeKey"
        return try {
            requireUserId()
            val cleanBanner = season.bannerImageUrl.trim()
            val cleanLogo = season.logoUrl.trim()
            require(IslamicSeasonResolver.isValidHttpsUrlOrEmpty(cleanBanner)) {
                "Banner URL must use HTTPS without spaces"
            }
            require(IslamicSeasonResolver.isValidHttpsUrlOrEmpty(cleanLogo)) {
                "Logo URL must use HTTPS without spaces"
            }
            require(IslamicSeasonResolver.isValidIsoDateOrEmpty(season.startDate)) { "Invalid startDate (YYYY-MM-DD)" }
            require(IslamicSeasonResolver.isValidIsoDateOrEmpty(season.endDate)) { "Invalid endDate (YYYY-MM-DD)" }
            require(IslamicSeasonResolver.isValidTimeOrEmpty(season.startTime)) { "Invalid startTime (HH:mm)" }
            require(IslamicSeasonResolver.isValidTimeOrEmpty(season.endTime)) { "Invalid endTime (HH:mm)" }
            fun validHex(v: String, fallback: String) = if (IslamicSeasonResolver.isValidHexColor(v)) v.trim().uppercase() else fallback

            val ref = db.collection("islamic_seasons").document(safeKey)
            val snap = ref.get().await()
            val fields = mutableMapOf<String, Any>(
                "seasonKey" to safeKey,
                "nameAr" to season.nameAr.trim().take(100),
                "nameEn" to season.nameEn.trim().ifBlank { season.nameAr.trim() }.take(100),
                "greetingAr" to season.greetingAr.trim().take(220),
                "greetingEn" to season.greetingEn.trim().take(220),
                "cardTitleAr" to season.cardTitleAr.trim().take(120),
                "cardTitleEn" to season.cardTitleEn.trim().take(120),
                "cardBodyAr" to season.cardBodyAr.trim().take(400),
                "cardBodyEn" to season.cardBodyEn.trim().take(400),
                "enabled" to season.enabled,
                "priority" to season.priority.coerceIn(0L, 1000L),
                "startDate" to season.startDate.trim(),
                "endDate" to season.endDate.trim(),
                "startTime" to season.startTime.trim(),
                "endTime" to season.endTime.trim(),
                "hijriMonth" to season.hijriMonth.coerceIn(0L, 12L),
                "hijriStartDay" to season.hijriStartDay.coerceIn(0L, 30L),
                "hijriEndDay" to season.hijriEndDay.coerceIn(0L, 30L),
                "seasonDateType" to if (season.seasonDateType in IslamicSeasonPresets.VALID_DATE_TYPES) season.seasonDateType else "both",
                "isWeeklyFriday" to season.isWeeklyFriday,
                "primaryHex" to validHex(season.primaryHex, "#0B6E4F"),
                "secondaryHex" to validHex(season.secondaryHex, "#D4AF37"),
                "backgroundLightHex" to validHex(season.backgroundLightHex, "#FAF8F2"),
                "backgroundDarkHex" to validHex(season.backgroundDarkHex, "#071913"),
                "textPrimaryLightHex" to validHex(season.textPrimaryLightHex, "#13221C"),
                "textPrimaryDarkHex" to validHex(season.textPrimaryDarkHex, "#F4EFE2"),
                "heroStartHex" to validHex(season.heroStartHex, "#062B20"),
                "heroEndHex" to validHex(season.heroEndHex, "#0B6E4F"),
                "motifStyle" to if (season.motifStyle in IslamicSeasonPresets.VALID_MOTIFS) season.motifStyle else "none",
                "navStyle" to if (season.navStyle in IslamicSeasonPresets.VALID_NAV_STYLES) season.navStyle else "classic",
                "fontFamilyKey" to if (season.fontFamilyKey in IslamicSeasonPresets.VALID_FONTS) season.fontFamilyKey else "cairo",
                "fontScale" to season.fontScale.coerceIn(0.85, 1.30),
                "iconStyle" to if (season.iconStyle in IslamicSeasonPresets.VALID_ICON_STYLES) season.iconStyle else "rounded",
                "animationStyle" to if (season.animationStyle in IslamicSeasonPresets.VALID_ANIMATION_STYLES) season.animationStyle else "gentle",
                "cardStyle" to if (season.cardStyle in IslamicSeasonPresets.VALID_CARD_STYLES) season.cardStyle else "rounded",
                "preferredDarkMode" to if (season.preferredDarkMode in IslamicSeasonPresets.VALID_PREFERRED_DARK_MODES) season.preferredDarkMode else "follow",
                "bannerImageUrl" to cleanBanner.take(500),
                "logoUrl" to cleanLogo.take(500),
                "cardSurfaceLightHex" to season.cardSurfaceLightHex.trim().takeIf { IslamicSeasonResolver.isValidHexColor(it) }?.uppercase().orEmpty(),
                "cardSurfaceDarkHex" to season.cardSurfaceDarkHex.trim().takeIf { IslamicSeasonResolver.isValidHexColor(it) }?.uppercase().orEmpty(),
                "fontWeightKey" to if (season.fontWeightKey in IslamicSeasonPresets.VALID_FONT_WEIGHTS) season.fontWeightKey else "normal",
                "cornerRadiusDp" to season.cornerRadiusDp.coerceIn(8L, 32L),
                "cardElevationDp" to season.cardElevationDp.coerceIn(0L, 12L),
                "cardOpacity" to season.cardOpacity.coerceIn(0.75, 1.0),
                "mushafBgHex" to season.mushafBgHex.trim().takeIf { IslamicSeasonResolver.isValidHexColor(it) }?.uppercase().orEmpty(),
                "prayerCardAccentHex" to season.prayerCardAccentHex.trim().takeIf { IslamicSeasonResolver.isValidHexColor(it) }?.uppercase().orEmpty(),
                "isCustomTheme" to season.isCustomTheme,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (snap.exists()) {
                ref.update(fields).await()
            } else {
                fields["createdAt"] = FieldValue.serverTimestamp()
                ref.set(fields).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun toggleSeasonEnabledAdmin(season: IslamicSeasonDoc, enabled: Boolean): Result<Unit> =
        saveIslamicSeasonAdmin(season.copy(enabled = enabled))

    suspend fun deleteIslamicSeasonAdmin(seasonId: String): Result<Unit> {
        val path = "islamic_seasons/$seasonId"
        return try {
            requireUserId()
            db.collection("islamic_seasons").document(seasonId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun seedDefaultSeasonsAdmin(): Result<Unit> {
        return try {
            requireUserId()
            IslamicSeasonPresets.builtInSeasons.forEach { preset ->
                saveIslamicSeasonAdmin(preset).getOrThrow()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "islamic_seasons")
            Result.failure(e)
        }
    }

    suspend fun saveSeasonModeAdmin(mode: String, manualSeasonKey: String): Result<Unit> {
        val path = "app_config/global"
        return try {
            requireUserId()
            val safeMode = if (mode in IslamicSeasonPresets.VALID_MODES) mode else "auto"
            val ref = db.collection("app_config").document("global")
            val snap = ref.get().await()
            if (snap.exists()) {
                ref.update(
                    mapOf(
                        "seasonMode" to safeMode,
                        "manualSeasonKey" to manualSeasonKey.take(60),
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
                        "seasonMode" to safeMode,
                        "manualSeasonKey" to manualSeasonKey.take(60),
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun saveRamadanConfigAdmin(
        startDateIso: String,
        endDateIso: String,
        confirmed: Boolean
    ): Result<Unit> {
        val path = "app_config/global"
        return try {
            requireUserId()
            val cleanStart = startDateIso.trim()
            val cleanEnd = endDateIso.trim()
            require(com.example.model.RamadanCountdownCalculator.isValidIsoDateOrEmpty(cleanStart)) {
                "Invalid Ramadan start date (expected YYYY-MM-DD)"
            }
            require(com.example.model.RamadanCountdownCalculator.isValidIsoDateOrEmpty(cleanEnd)) {
                "Invalid Ramadan end date (expected YYYY-MM-DD)"
            }
            val ref = db.collection("app_config").document("global")
            val snap = ref.get().await()
            if (snap.exists()) {
                ref.update(
                    mapOf(
                        "ramadanStartDate" to cleanStart,
                        "ramadanEndDate" to cleanEnd,
                        "ramadanConfirmed" to confirmed,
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
                        "ramadanStartDate" to cleanStart,
                        "ramadanEndDate" to cleanEnd,
                        "ramadanConfirmed" to confirmed,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun saveImsakiyahConfigAdmin(
        approvedMethodId: String,
        imsakOffsetMinutes: Int,
        approved: Boolean,
        noteAr: String,
        noteEn: String
    ): Result<Unit> {
        val path = "app_config/global"
        return try {
            requireUserId()
            val cleanMethod = approvedMethodId.trim()
            require(com.example.model.ImsakiyahCalculator.isValidMethodId(cleanMethod)) {
                "Unsupported calculation method ID"
            }
            val safeOffset = imsakOffsetMinutes.coerceIn(5, 25).toLong()
            val ref = db.collection("app_config").document("global")
            val snap = ref.get().await()
            if (snap.exists()) {
                ref.update(
                    mapOf(
                        "imsakiyahApprovedMethodId" to cleanMethod,
                        "imsakOffsetMinutes" to safeOffset,
                        "imsakiyahMethodApproved" to approved,
                        "imsakiyahMethodNoteAr" to noteAr.trim().take(240),
                        "imsakiyahMethodNoteEn" to noteEn.trim().take(240),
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
                        "imsakiyahApprovedMethodId" to cleanMethod,
                        "imsakOffsetMinutes" to safeOffset,
                        "imsakiyahMethodApproved" to approved,
                        "imsakiyahMethodNoteAr" to noteAr.trim().take(240),
                        "imsakiyahMethodNoteEn" to noteEn.trim().take(240),
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    // Global Cities Database (Cloud-managed without app updates)
    fun observeCities(userId: String): Flow<List<CityDoc>> =
        db.collection("cities")
            .snapshots()
            .map { snap ->
                snap.toObjects(CityDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedBy { it.nameEn }
            }
            .catch { handleStreamError(it, OperationType.LIST, "cities", userId) }

    suspend fun saveCityAdmin(
        cityId: String?,
        nameAr: String,
        nameEn: String,
        countryAr: String,
        countryEn: String,
        countryCode: String,
        regionAr: String,
        regionEn: String,
        latitude: Double,
        longitude: Double,
        timeZoneId: String,
        defaultMethodId: String,
        source: String = "Open-Meteo Geocoding",
        verified: Boolean = true,
        elevationMeters: Double = 0.0,
        zoneAr: String = "",
        zoneEn: String = "",
        districtAr: String = "",
        districtEn: String = "",
        defaultFajrOffset: Int = 0,
        defaultSunriseOffset: Int = 0,
        defaultDhuhrOffset: Int = 0,
        defaultAsrOffset: Int = 0,
        defaultMaghribOffset: Int = 0,
        defaultIshaOffset: Int = 0,
        enabled: Boolean = true
    ): Result<String> {
        val cleanCc = countryCode.trim().uppercase(Locale.US)
        val cleanId = cityId?.takeIf { it.isNotBlank() }
            ?: CityValidator.sanitizeCityId(cleanCc, nameEn.ifBlank { nameAr })
        val path = "cities/$cleanId"
        return try {
            requireUserId()
            val candidate = com.example.model.WorldCity(
                id = cleanId,
                countryCode = cleanCc,
                countryAr = countryAr.trim(),
                countryEn = countryEn.trim(),
                regionAr = regionAr.trim(),
                regionEn = regionEn.trim(),
                nameAr = nameAr.trim(),
                nameEn = nameEn.trim(),
                latitude = latitude,
                longitude = longitude,
                timeZoneId = timeZoneId.trim(),
                defaultMethodId = defaultMethodId.trim(),
                elevationMeters = elevationMeters.coerceIn(0.0, 9000.0),
                zoneAr = zoneAr.trim(),
                zoneEn = zoneEn.trim(),
                districtAr = districtAr.trim(),
                districtEn = districtEn.trim(),
                defaultFajrOffset = defaultFajrOffset.coerceIn(-30, 30),
                defaultSunriseOffset = defaultSunriseOffset.coerceIn(-30, 30),
                defaultDhuhrOffset = defaultDhuhrOffset.coerceIn(-30, 30),
                defaultAsrOffset = defaultAsrOffset.coerceIn(-30, 30),
                defaultMaghribOffset = defaultMaghribOffset.coerceIn(-30, 30),
                defaultIshaOffset = defaultIshaOffset.coerceIn(-30, 30),
                enabled = enabled
            )
            val validationError = CityValidator.validate(candidate)
            require(validationError == null) { validationError ?: "Invalid city data" }

            val ref = db.collection("cities").document(cleanId)
            val snap = ref.get().await()
            val fields = mutableMapOf<String, Any>(
                "nameAr" to candidate.nameAr.take(120),
                "nameEn" to candidate.nameEn.take(120),
                "countryAr" to candidate.countryAr.take(100),
                "countryEn" to candidate.countryEn.take(100),
                "countryCode" to cleanCc,
                "regionAr" to candidate.regionAr.take(120),
                "regionEn" to candidate.regionEn.take(120),
                "latitude" to candidate.latitude,
                "longitude" to candidate.longitude,
                "timeZoneId" to candidate.timeZoneId.take(80),
                "defaultMethodId" to candidate.defaultMethodId,
                "source" to source.trim().ifBlank { "Open-Meteo Geocoding" }.take(120),
                "verified" to verified,
                "elevationMeters" to candidate.elevationMeters,
                "zoneAr" to candidate.zoneAr.take(100),
                "zoneEn" to candidate.zoneEn.take(100),
                "districtAr" to candidate.districtAr.take(120),
                "districtEn" to candidate.districtEn.take(120),
                "defaultFajrOffset" to candidate.defaultFajrOffset.toLong(),
                "defaultSunriseOffset" to candidate.defaultSunriseOffset.toLong(),
                "defaultDhuhrOffset" to candidate.defaultDhuhrOffset.toLong(),
                "defaultAsrOffset" to candidate.defaultAsrOffset.toLong(),
                "defaultMaghribOffset" to candidate.defaultMaghribOffset.toLong(),
                "defaultIshaOffset" to candidate.defaultIshaOffset.toLong(),
                "enabled" to candidate.enabled,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (snap.exists()) {
                ref.update(fields).await()
            } else {
                fields["createdAt"] = FieldValue.serverTimestamp()
                ref.set(fields).await()
            }
            Result.success(cleanId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteCityAdmin(cityId: String): Result<Unit> {
        val path = "cities/$cityId"
        return try {
            requireUserId()
            db.collection("cities").document(cityId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    /**
     * Opt-in cloud sync for full user theme preferences stored under the owner-only
     * users/{uid}/backups/theme_pref_sync document (already permitted by firestore.rules).
     */
    suspend fun saveUserThemePreferenceCloud(
        userId: String,
        appearanceMode: String,
        manualSeasonKey: String,
        polarity: String
    ): Result<Unit> {
        val path = "users/$userId/backups/theme_pref_sync"
        return try {
            val uid = requireUserId()
            if (uid != userId) return Result.failure(IllegalStateException("User mismatch"))
            val ref = db.collection("users").document(uid).collection("backups").document("theme_pref_sync")
            val payload = org.json.JSONObject()
                .put("appearanceMode", com.example.model.UserAppearanceMode.normalize(appearanceMode))
                .put("manualSeasonKey", manualSeasonKey.take(60))
                .put("polarity", com.example.model.UserAppearanceMode.normalizePolarity(polarity))
                .put("savedAtMs", System.currentTimeMillis())
                .toString()
            // backups allow create + delete (update is disallowed by rules)
            runCatching { ref.delete().await() }
            ref.set(
                mapOf(
                    "userId" to uid,
                    "appVersion" to "1.0",
                    "summary" to "theme_pref_sync",
                    "itemsCount" to 1,
                    "payloadJson" to payload,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun fetchUserThemePreferenceCloud(userId: String): Result<Triple<String, String, String>?> {
        val path = "users/$userId/backups/theme_pref_sync"
        return try {
            val uid = requireUserId()
            if (uid != userId) return Result.success(null)
            val snap = db.collection("users").document(uid).collection("backups")
                .document("theme_pref_sync")
                .get()
                .await()
            if (!snap.exists()) return Result.success(null)
            val raw = snap.getString("payloadJson").orEmpty()
            if (raw.isBlank()) return Result.success(null)
            val obj = org.json.JSONObject(raw)
            val mode = com.example.model.UserAppearanceMode.normalize(obj.optString("appearanceMode"))
            val key = obj.optString("manualSeasonKey").take(60)
            val polarity = com.example.model.UserAppearanceMode.normalizePolarity(obj.optString("polarity"))
            Result.success(Triple(mode, key, polarity))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, path)
            Result.failure(e)
        }
    }

    fun observeThemePolicyRealtime(): com.google.firebase.firestore.ListenerRegistration? =
        if (auth.currentUser == null) null else com.example.model.IslamicThemePolicyStore.observeRealtime(db)

    suspend fun syncThemePolicy(): com.example.model.IslamicThemePolicy? {
        return com.example.model.IslamicThemePolicyStore.syncFromFirestore(db)
    }

    suspend fun saveThemePolicy(
        draft: com.example.model.IslamicThemePolicy,
        adminEmail: String
    ): Result<com.example.model.IslamicThemePolicy> {
        return com.example.model.IslamicThemePolicyStore.saveToFirestore(db, draft, adminEmail)
    }

    fun observeGlobalPublishedThemeRealtime(): com.google.firebase.firestore.ListenerRegistration =
        com.example.model.GlobalPublishedThemeStore.observeRealtime(db)

    suspend fun syncGlobalPublishedTheme(): com.example.model.GlobalPublishedTheme? =
        com.example.model.GlobalPublishedThemeStore.syncFromFirestore(db)

    suspend fun publishGlobalTheme(
        season: com.example.model.IslamicSeasonDoc,
        policy: com.example.model.IslamicThemePolicy,
        adminEmail: String
    ): Result<com.example.model.GlobalPublishedTheme> =
        com.example.model.GlobalPublishedThemeStore.publishToFirestore(db, season, policy, adminEmail)

    suspend fun unpublishGlobalTheme(
        policy: com.example.model.IslamicThemePolicy,
        adminEmail: String
    ): Result<com.example.model.GlobalPublishedTheme> =
        com.example.model.GlobalPublishedThemeStore.unpublishInFirestore(db, policy, adminEmail)

    suspend fun restorePreviousGlobalTheme(
        policy: com.example.model.IslamicThemePolicy,
        allSeasons: List<com.example.model.IslamicSeasonDoc>,
        adminEmail: String
    ): Result<com.example.model.GlobalPublishedTheme> =
        com.example.model.GlobalPublishedThemeStore.restorePreviousInFirestore(db, policy, allSeasons, adminEmail)

    suspend fun syncPolicyFlagsToGlobalTheme(
        policy: com.example.model.IslamicThemePolicy,
        adminEmail: String
    ): Result<com.example.model.GlobalPublishedTheme> =
        com.example.model.GlobalPublishedThemeStore.syncPolicyFlagsToFirestore(db, policy, adminEmail)
}
