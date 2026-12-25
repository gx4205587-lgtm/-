package com.example.data

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import com.example.model.AzkarProgressDoc
import com.example.model.BookmarkDoc
import com.example.model.QuizResultDoc
import com.example.model.ReadingLogDoc
import com.example.model.UserProfile
import com.google.firebase.Timestamp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

const val GUEST_USER_ID = "local_guest"

@Entity(tableName = "guest_profile")
data class GuestProfileEntity(
    @PrimaryKey val id: Int = 1,
    val lastSurah: Long = 1L,
    val lastAyah: Long = 1L,
    val lastPage: Long = 1L,
    val dailyGoalPages: Long = 4L,
    val pagesReadToday: Long = 0L,
    val lastReadDateKey: String = "",
    val totalPagesRead: Long = 0L,
    val streakDays: Long = 1L,
    val khatmahTargetDays: Long = 30L,
    val khatmahCompletedJuzCsv: String = "",
    val fontSizeSp: Long = 26L,
    val themeMode: String = "system",
    val language: String = "ar",
    val selectedReciterId: String = "ar.alafasy",
    val selectedTranslationId: String = "en.sahih",
    val selectedTafsirId: String = "ar.muyassar",
    val reminderEnabled: Boolean = false,
    val reminderHour: Long = 20L,
    val reminderMinute: Long = 0L,
    val tasbihTotal: Long = 0L,
    val updatedAtMs: Long = System.currentTimeMillis()
)

@Entity(tableName = "guest_bookmarks")
data class GuestBookmarkEntity(
    @PrimaryKey val id: String,
    val surahNumber: Long,
    val surahNameAr: String,
    val surahNameEn: String,
    val ayahNumber: Long,
    val ayahText: String,
    val page: Long,
    val juz: Long,
    val note: String = "",
    val createdAtMs: Long = System.currentTimeMillis(),
    val migratedToUid: String = ""
)

@Entity(tableName = "guest_azkar_progress")
data class GuestAzkarProgressEntity(
    @PrimaryKey val zikrId: String,
    val category: String,
    val count: Long,
    val target: Long,
    val dateKey: String,
    val updatedAtMs: Long = System.currentTimeMillis(),
    val migratedToUid: String = ""
)

@Entity(tableName = "guest_reading_logs")
data class GuestReadingLogEntity(
    @PrimaryKey val dateKey: String,
    val pagesRead: Long,
    val ayahsRead: Long,
    val minutesSpent: Long = 5L,
    val updatedAtMs: Long = System.currentTimeMillis(),
    val migratedToUid: String = ""
)

@Entity(tableName = "guest_quiz_results")
data class GuestQuizResultEntity(
    @PrimaryKey val id: String,
    val surahNumber: Long,
    val surahNameAr: String,
    val score: Long,
    val totalQuestions: Long,
    val createdAtMs: Long = System.currentTimeMillis(),
    val migratedToUid: String = ""
)

@Entity(tableName = "guest_migration_meta")
data class GuestMigrationMetaEntity(
    @PrimaryKey val key: String = "cloud_sync",
    val lastMigratedUid: String = "",
    val hasPendingProfileChanges: Boolean = false,
    val migratedPagesBaseline: Long = 0L,
    val migratedTasbihBaseline: Long = 0L,
    val lastMigratedAtMs: Long = 0L
)

@Dao
interface GuestUserDao {
    // Profile
    @Query("SELECT * FROM guest_profile WHERE id = 1 LIMIT 1")
    fun observeProfile(): Flow<GuestProfileEntity?>

    @Query("SELECT * FROM guest_profile WHERE id = 1 LIMIT 1")
    suspend fun getProfile(): GuestProfileEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertProfile(entity: GuestProfileEntity)

    // Bookmarks
    @Query("SELECT * FROM guest_bookmarks ORDER BY createdAtMs DESC")
    fun observeBookmarks(): Flow<List<GuestBookmarkEntity>>

    @Query("SELECT * FROM guest_bookmarks ORDER BY createdAtMs DESC")
    suspend fun getAllBookmarks(): List<GuestBookmarkEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertBookmark(entity: GuestBookmarkEntity)

    @Query("DELETE FROM guest_bookmarks WHERE id = :id")
    suspend fun deleteBookmark(id: String)

    // Azkar Progress
    @Query("SELECT * FROM guest_azkar_progress")
    fun observeAzkarProgress(): Flow<List<GuestAzkarProgressEntity>>

    @Query("SELECT * FROM guest_azkar_progress")
    suspend fun getAllAzkarProgress(): List<GuestAzkarProgressEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAzkarProgress(entity: GuestAzkarProgressEntity)

    // Reading Logs
    @Query("SELECT * FROM guest_reading_logs ORDER BY dateKey ASC")
    fun observeReadingLogs(): Flow<List<GuestReadingLogEntity>>

    @Query("SELECT * FROM guest_reading_logs ORDER BY dateKey ASC")
    suspend fun getAllReadingLogs(): List<GuestReadingLogEntity>

    @Query("SELECT * FROM guest_reading_logs WHERE dateKey = :dateKey LIMIT 1")
    suspend fun getReadingLog(dateKey: String): GuestReadingLogEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertReadingLog(entity: GuestReadingLogEntity)

    // Quiz Results
    @Query("SELECT * FROM guest_quiz_results ORDER BY createdAtMs DESC")
    fun observeQuizResults(): Flow<List<GuestQuizResultEntity>>

    @Query("SELECT * FROM guest_quiz_results ORDER BY createdAtMs DESC")
    suspend fun getAllQuizResults(): List<GuestQuizResultEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertQuizResult(entity: GuestQuizResultEntity)

    // Migration Meta
    @Query("SELECT * FROM guest_migration_meta WHERE key = 'cloud_sync' LIMIT 1")
    suspend fun getMigrationMeta(): GuestMigrationMetaEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertMigrationMeta(meta: GuestMigrationMetaEntity)
}

@Database(
    entities = [
        GuestProfileEntity::class,
        GuestBookmarkEntity::class,
        GuestAzkarProgressEntity::class,
        GuestReadingLogEntity::class,
        GuestQuizResultEntity::class,
        GuestMigrationMetaEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class GuestUserDb : RoomDatabase() {
    abstract fun guestUserDao(): GuestUserDao

    companion object {
        @Volatile
        private var INSTANCE: GuestUserDb? = null

        /**
         * Durable local SQLite storage for Guest Mode.
         * Deliberately omits destructive migration so guest progress survives updates/restarts.
         */
        fun getInstance(context: Context): GuestUserDb =
            INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    GuestUserDb::class.java,
                    "noor_guest_user.db"
                ).build().also { INSTANCE = it }
            }
    }
}

data class GuestMigrationSummary(
    val migratedBookmarks: Int = 0,
    val migratedAzkar: Int = 0,
    val migratedLogs: Int = 0,
    val migratedQuizzes: Int = 0,
    val profileMerged: Boolean = false
) {
    val hadAnyChanges: Boolean
        get() = profileMerged || migratedBookmarks > 0 || migratedAzkar > 0 || migratedLogs > 0 || migratedQuizzes > 0
}

class GuestUserRepository(private val dao: GuestUserDao) {

    fun todayKey(): String = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())

    private fun parseJuzCsv(csv: String): List<Long> =
        csv.split(",")
            .mapNotNull { it.trim().toLongOrNull() }
            .filter { it in 1L..30L }
            .distinct()
            .sorted()

    private fun GuestProfileEntity.toUserProfile(): UserProfile = UserProfile(
        id = GUEST_USER_ID,
        userId = GUEST_USER_ID,
        displayName = "",
        email = "",
        role = "guest", // Strictly non-admin; never grants admin privileges
        lastSurah = lastSurah.coerceIn(1L, 114L),
        lastAyah = lastAyah.coerceIn(1L, 286L),
        lastPage = lastPage.coerceIn(1L, 604L),
        dailyGoalPages = dailyGoalPages.coerceIn(1L, 50L),
        pagesReadToday = if (lastReadDateKey == todayKey()) pagesReadToday.coerceIn(0L, 604L) else 0L,
        totalPagesRead = totalPagesRead.coerceAtLeast(0L),
        streakDays = streakDays.coerceAtLeast(0L),
        khatmahTargetDays = khatmahTargetDays.coerceIn(1L, 365L),
        khatmahCompletedJuz = parseJuzCsv(khatmahCompletedJuzCsv),
        fontSizeSp = fontSizeSp.coerceIn(18L, 40L),
        themeMode = if (themeMode in setOf("system", "light", "dark")) themeMode else "system",
        language = if (language in setOf("ar", "en", "fr", "tr", "ur", "id")) language else "ar",
        selectedReciterId = selectedReciterId.ifBlank { "ar.alafasy" },
        selectedTranslationId = selectedTranslationId.ifBlank { "en.sahih" },
        selectedTafsirId = selectedTafsirId.ifBlank { "ar.muyassar" },
        reminderEnabled = reminderEnabled,
        reminderHour = reminderHour.coerceIn(0L, 23L),
        reminderMinute = reminderMinute.coerceIn(0L, 59L),
        tasbihTotal = tasbihTotal.coerceAtLeast(0L)
    )

    val profileFlow: Flow<UserProfile> = dao.observeProfile().map { entity ->
        (entity ?: GuestProfileEntity()).toUserProfile()
    }

    val bookmarksFlow: Flow<List<BookmarkDoc>> = dao.observeBookmarks().map { list ->
        list.map {
            BookmarkDoc(
                id = it.id,
                userId = GUEST_USER_ID,
                surahNumber = it.surahNumber,
                surahNameAr = it.surahNameAr,
                surahNameEn = it.surahNameEn,
                ayahNumber = it.ayahNumber,
                ayahText = it.ayahText,
                page = it.page,
                juz = it.juz,
                note = it.note,
                createdAt = Timestamp(it.createdAtMs / 1000L, 0),
                updatedAt = Timestamp(it.createdAtMs / 1000L, 0)
            )
        }
    }

    val azkarProgressFlow: Flow<Map<String, AzkarProgressDoc>> = dao.observeAzkarProgress().map { list ->
        list.associate {
            it.zikrId to AzkarProgressDoc(
                id = it.zikrId,
                userId = GUEST_USER_ID,
                category = it.category,
                count = it.count,
                target = it.target,
                dateKey = it.dateKey,
                updatedAt = Timestamp(it.updatedAtMs / 1000L, 0)
            )
        }
    }

    val readingLogsFlow: Flow<List<ReadingLogDoc>> = dao.observeReadingLogs().map { list ->
        list.map {
            ReadingLogDoc(
                id = it.dateKey,
                userId = GUEST_USER_ID,
                dateKey = it.dateKey,
                pagesRead = it.pagesRead,
                ayahsRead = it.ayahsRead,
                minutesSpent = it.minutesSpent,
                updatedAt = Timestamp(it.updatedAtMs / 1000L, 0)
            )
        }
    }

    val quizResultsFlow: Flow<List<QuizResultDoc>> = dao.observeQuizResults().map { list ->
        list.map {
            QuizResultDoc(
                id = it.id,
                userId = GUEST_USER_ID,
                surahNumber = it.surahNumber,
                surahNameAr = it.surahNameAr,
                score = it.score,
                totalQuestions = it.totalQuestions,
                createdAt = Timestamp(it.createdAtMs / 1000L, 0),
                updatedAt = Timestamp(it.createdAtMs / 1000L, 0)
            )
        }
    }

    suspend fun ensureInitialized(defaultLanguage: String = "ar") = withContext(Dispatchers.IO) {
        if (dao.getProfile() == null) {
            val safeLang = if (defaultLanguage in setOf("ar", "en", "fr", "tr", "ur", "id")) defaultLanguage else "ar"
            dao.upsertProfile(
                GuestProfileEntity(
                    language = safeLang,
                    lastReadDateKey = todayKey(),
                    updatedAtMs = System.currentTimeMillis()
                )
            )
        }
    }

    private suspend fun markProfileDirty() {
        val meta = dao.getMigrationMeta() ?: GuestMigrationMetaEntity()
        dao.upsertMigrationMeta(meta.copy(hasPendingProfileChanges = true))
    }

    suspend fun updateProfile(transform: (GuestProfileEntity) -> GuestProfileEntity) = withContext(Dispatchers.IO) {
        val current = dao.getProfile() ?: GuestProfileEntity(lastReadDateKey = todayKey())
        val updated = transform(current).copy(id = 1, updatedAtMs = System.currentTimeMillis())
        dao.upsertProfile(updated)
        markProfileDirty()
    }

    suspend fun logReadingProgress(addedPages: Int, addedAyahs: Int, dateKey: String = todayKey()) = withContext(Dispatchers.IO) {
        val safePages = addedPages.coerceIn(0, 604).toLong()
        val safeAyahs = addedAyahs.coerceIn(0, 6236).toLong()
        val existingLog = dao.getReadingLog(dateKey)
        dao.upsertReadingLog(
            GuestReadingLogEntity(
                dateKey = dateKey,
                pagesRead = ((existingLog?.pagesRead ?: 0L) + safePages).coerceIn(0L, 604L),
                ayahsRead = ((existingLog?.ayahsRead ?: 0L) + safeAyahs).coerceIn(0L, 6236L),
                minutesSpent = ((existingLog?.minutesSpent ?: 0L) + 5L).coerceIn(0L, 1440L),
                updatedAtMs = System.currentTimeMillis(),
                migratedToUid = ""
            )
        )
        val profile = dao.getProfile() ?: GuestProfileEntity(lastReadDateKey = dateKey)
        val nextPagesToday = if (profile.lastReadDateKey == dateKey) {
            (profile.pagesReadToday + safePages).coerceIn(0L, 604L)
        } else safePages.coerceIn(0L, 604L)
        val nextStreak = if (profile.lastReadDateKey.isBlank() || profile.lastReadDateKey == dateKey) {
            profile.streakDays.coerceAtLeast(1L)
        } else {
            (profile.streakDays + 1L).coerceIn(1L, 10000L)
        }
        dao.upsertProfile(
            profile.copy(
                pagesReadToday = nextPagesToday,
                lastReadDateKey = dateKey,
                totalPagesRead = (profile.totalPagesRead + safePages).coerceAtLeast(0L),
                streakDays = nextStreak,
                updatedAtMs = System.currentTimeMillis()
            )
        )
        markProfileDirty()
    }

    suspend fun addBookmark(
        surahNumber: Int,
        surahNameAr: String,
        surahNameEn: String,
        ayahNumber: Int,
        ayahText: String,
        page: Int,
        juz: Int,
        note: String = ""
    ) = withContext(Dispatchers.IO) {
        val id = "s${surahNumber}_a${ayahNumber}"
        dao.upsertBookmark(
            GuestBookmarkEntity(
                id = id,
                surahNumber = surahNumber.coerceIn(1, 114).toLong(),
                surahNameAr = surahNameAr.take(100),
                surahNameEn = surahNameEn.take(100),
                ayahNumber = ayahNumber.coerceIn(1, 286).toLong(),
                ayahText = ayahText.take(4000),
                page = page.coerceIn(1, 604).toLong(),
                juz = juz.coerceIn(1, 30).toLong(),
                note = note.take(500),
                createdAtMs = System.currentTimeMillis(),
                migratedToUid = ""
            )
        )
    }

    suspend fun removeBookmark(bookmarkId: String) = withContext(Dispatchers.IO) {
        dao.deleteBookmark(bookmarkId)
    }

    suspend fun saveAzkarProgress(
        zikrId: String,
        category: String,
        count: Int,
        target: Int,
        dateKey: String = todayKey()
    ) = withContext(Dispatchers.IO) {
        dao.upsertAzkarProgress(
            GuestAzkarProgressEntity(
                zikrId = zikrId,
                category = category.take(60),
                count = count.coerceIn(0, 10000).toLong(),
                target = target.coerceIn(1, 10000).toLong(),
                dateKey = dateKey,
                updatedAtMs = System.currentTimeMillis(),
                migratedToUid = ""
            )
        )
    }

    suspend fun saveQuizResult(
        surahNumber: Int,
        surahNameAr: String,
        score: Int,
        totalQuestions: Int,
        timestampMs: Long = System.currentTimeMillis()
    ) = withContext(Dispatchers.IO) {
        val safeSurah = surahNumber.coerceIn(0, 114)
        val id = "gquiz_${safeSurah}_$timestampMs"
        dao.upsertQuizResult(
            GuestQuizResultEntity(
                id = id,
                surahNumber = safeSurah.toLong(),
                surahNameAr = surahNameAr.take(100),
                score = score.coerceIn(0, 100).toLong(),
                totalQuestions = totalQuestions.coerceIn(1, 100).toLong(),
                createdAtMs = timestampMs,
                migratedToUid = ""
            )
        )
    }

    suspend fun hasPendingDataFor(uid: String): Boolean = withContext(Dispatchers.IO) {
        val meta = dao.getMigrationMeta()
        if (meta?.hasPendingProfileChanges == true) return@withContext true
        if (meta != null && meta.lastMigratedUid != uid) {
            val lp = dao.getProfile()
            if (lp != null && (lp.totalPagesRead > 0L || lp.tasbihTotal > 0L || lp.khatmahCompletedJuzCsv.isNotBlank() || lp.pagesReadToday > 0L)) {
                return@withContext true
            }
        }
        val pendingBookmarks = dao.getAllBookmarks().any { it.migratedToUid != uid }
        val pendingAzkar = dao.getAllAzkarProgress().any { it.migratedToUid != uid }
        val pendingLogs = dao.getAllReadingLogs().any { it.migratedToUid != uid }
        val pendingQuizzes = dao.getAllQuizResults().any { it.migratedToUid != uid }
        pendingBookmarks || pendingAzkar || pendingLogs || pendingQuizzes
    }

    /**
     * Safely migrates all local Guest records into the authenticated user's Cloud Firestore account.
     * - Idempotent: tracks `migratedToUid` per record and baseline deltas for counters so re-running
     *   never duplicates bookmarks/quizzes or double-counts tasbih/reading totals.
     * - Preserves local Guest data intact (never deletes on migration).
     * - Never touches `role` or grants admin privileges.
     */
    suspend fun migrateToCloud(
        targetUid: String,
        displayName: String,
        email: String,
        firestoreRepo: FirestoreRepository
    ): Result<GuestMigrationSummary> = withContext(Dispatchers.IO) {
        runCatching {
            if (!hasPendingDataFor(targetUid)) {
                return@runCatching GuestMigrationSummary()
            }

            firestoreRepo.ensureUserProfile(targetUid, displayName, email).getOrThrow()

            val meta = dao.getMigrationMeta() ?: GuestMigrationMetaEntity()
            val localProfile = dao.getProfile()
            var profileMerged = false

            val shouldMergeProfile = localProfile != null && (
                meta.hasPendingProfileChanges ||
                    (meta.lastMigratedUid != targetUid && (
                        localProfile.totalPagesRead > 0L ||
                            localProfile.tasbihTotal > 0L ||
                            localProfile.khatmahCompletedJuzCsv.isNotBlank() ||
                            localProfile.pagesReadToday > 0L
                        ))
                )

            if (shouldMergeProfile && localProfile != null) {
                val cloudSnap = firestoreRepo.fetchUserProfileOnce(targetUid)
                val cloudJuz = cloudSnap?.khatmahCompletedJuz.orEmpty()
                val localJuz = parseJuzCsv(localProfile.khatmahCompletedJuzCsv)
                val mergedJuz = (cloudJuz + localJuz).filter { it in 1L..30L }.distinct().sorted().take(30)

                val pagesBaseline = if (meta.lastMigratedUid == targetUid) meta.migratedPagesBaseline else 0L
                val tasbihBaseline = if (meta.lastMigratedUid == targetUid) meta.migratedTasbihBaseline else 0L
                val pagesDelta = (localProfile.totalPagesRead - pagesBaseline).coerceAtLeast(0L)
                val tasbihDelta = (localProfile.tasbihTotal - tasbihBaseline).coerceAtLeast(0L)

                val mergedTotalPages = ((cloudSnap?.totalPagesRead ?: 0L) + pagesDelta).coerceIn(0L, 1_000_000L)
                val mergedPagesToday = maxOf(cloudSnap?.pagesReadToday ?: 0L, localProfile.pagesReadToday).coerceIn(0L, 604L)
                val mergedStreak = maxOf(cloudSnap?.streakDays ?: 0L, localProfile.streakDays).coerceIn(0L, 10_000L)
                val mergedTasbih = ((cloudSnap?.tasbihTotal ?: 0L) + tasbihDelta).coerceIn(0L, 100_000_000L)

                val fields = mapOf<String, Any>(
                    "lastSurah" to localProfile.lastSurah.coerceIn(1L, 114L),
                    "lastAyah" to localProfile.lastAyah.coerceIn(1L, 286L),
                    "lastPage" to localProfile.lastPage.coerceIn(1L, 604L),
                    "dailyGoalPages" to localProfile.dailyGoalPages.coerceIn(1L, 50L),
                    "pagesReadToday" to mergedPagesToday,
                    "totalPagesRead" to mergedTotalPages,
                    "streakDays" to mergedStreak,
                    "khatmahTargetDays" to localProfile.khatmahTargetDays.coerceIn(1L, 365L),
                    "khatmahCompletedJuz" to mergedJuz,
                    "fontSizeSp" to localProfile.fontSizeSp.coerceIn(18L, 40L),
                    "themeMode" to if (localProfile.themeMode in setOf("system", "light", "dark")) localProfile.themeMode else "system",
                    "language" to if (localProfile.language in setOf("ar", "en", "fr", "tr", "ur", "id")) localProfile.language else "ar",
                    "selectedReciterId" to localProfile.selectedReciterId.ifBlank { "ar.alafasy" }.take(80),
                    "selectedTranslationId" to localProfile.selectedTranslationId.ifBlank { "en.sahih" }.take(80),
                    "selectedTafsirId" to localProfile.selectedTafsirId.ifBlank { "ar.muyassar" }.take(80),
                    "reminderEnabled" to localProfile.reminderEnabled,
                    "reminderHour" to localProfile.reminderHour.coerceIn(0L, 23L),
                    "reminderMinute" to localProfile.reminderMinute.coerceIn(0L, 59L),
                    "tasbihTotal" to mergedTasbih
                )
                firestoreRepo.updateUserFields(targetUid, fields).getOrThrow()
                dao.upsertMigrationMeta(
                    GuestMigrationMetaEntity(
                        lastMigratedUid = targetUid,
                        hasPendingProfileChanges = false,
                        migratedPagesBaseline = localProfile.totalPagesRead,
                        migratedTasbihBaseline = localProfile.tasbihTotal,
                        lastMigratedAtMs = System.currentTimeMillis()
                    )
                )
                profileMerged = true
            }

            // Migrate Bookmarks (deterministic doc ID `s{surah}_a{ayah}` prevents duplicates)
            var bmCount = 0
            dao.getAllBookmarks().filter { it.migratedToUid != targetUid }.forEach { bm ->
                val res = firestoreRepo.addBookmark(
                    userId = targetUid,
                    surahNumber = bm.surahNumber.toInt(),
                    surahNameAr = bm.surahNameAr,
                    surahNameEn = bm.surahNameEn,
                    ayahNumber = bm.ayahNumber.toInt(),
                    ayahText = bm.ayahText,
                    page = bm.page.toInt(),
                    juz = bm.juz.toInt(),
                    note = bm.note
                )
                if (res.isSuccess) {
                    dao.upsertBookmark(bm.copy(migratedToUid = targetUid))
                    bmCount++
                }
            }

            // Migrate Azkar Progress (deterministic doc ID `zikrId`)
            var azkarCount = 0
            dao.getAllAzkarProgress().filter { it.migratedToUid != targetUid }.forEach { z ->
                val res = firestoreRepo.saveAzkarProgress(
                    userId = targetUid,
                    zikrId = z.zikrId,
                    category = z.category,
                    count = z.count.toInt(),
                    target = z.target.toInt()
                )
                if (res.isSuccess) {
                    dao.upsertAzkarProgress(z.copy(migratedToUid = targetUid))
                    azkarCount++
                }
            }

            // Migrate Reading Logs (deterministic doc ID `dateKey`, max upsert without double-adding profile total)
            var logCount = 0
            dao.getAllReadingLogs().filter { it.migratedToUid != targetUid }.forEach { log ->
                val res = firestoreRepo.upsertReadingLogAbsolute(
                    userId = targetUid,
                    dateKey = log.dateKey,
                    pagesRead = log.pagesRead.toInt(),
                    ayahsRead = log.ayahsRead.toInt(),
                    minutesSpent = log.minutesSpent.toInt()
                )
                if (res.isSuccess) {
                    dao.upsertReadingLog(log.copy(migratedToUid = targetUid))
                    logCount++
                }
            }

            // Migrate Quiz Results (deterministic doc ID `gquiz_{surah}_{ts}` prevents duplicates)
            var quizCount = 0
            dao.getAllQuizResults().filter { it.migratedToUid != targetUid }.forEach { q ->
                val res = firestoreRepo.saveQuizResult(
                    userId = targetUid,
                    surahNumber = q.surahNumber.toInt(),
                    surahNameAr = q.surahNameAr,
                    score = q.score.toInt(),
                    totalQuestions = q.totalQuestions.toInt(),
                    docIdOverride = q.id
                )
                if (res.isSuccess) {
                    dao.upsertQuizResult(q.copy(migratedToUid = targetUid))
                    quizCount++
                }
            }

            GuestMigrationSummary(
                migratedBookmarks = bmCount,
                migratedAzkar = azkarCount,
                migratedLogs = logCount,
                migratedQuizzes = quizCount,
                profileMerged = profileMerged
            )
        }
    }
}
