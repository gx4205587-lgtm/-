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
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext

@Entity(tableName = "hadith_bookmarks")
data class HadithBookmarkEntity(
    @PrimaryKey val hadithId: String,
    val collectionAr: String,
    val titleAr: String,
    val note: String = "",
    val savedAtMs: Long = System.currentTimeMillis()
)

@Entity(tableName = "azkar_favorites")
data class AzkarFavoriteEntity(
    @PrimaryKey val zikrId: String,
    val categoryId: String,
    val savedAtMs: Long = System.currentTimeMillis()
)

@Entity(tableName = "library_bookmarks")
data class LibraryBookmarkEntity(
    @PrimaryKey val itemId: String,
    val sectionType: String, // "seerah" | "prophet" | "book" | "asma"
    val titleAr: String,
    val titleEn: String,
    val progressLabel: String = "",
    val savedAtMs: Long = System.currentTimeMillis()
)

@Entity(tableName = "offline_content_packs")
data class OfflineContentPackEntity(
    @PrimaryKey val packId: String, // "hadith_core", "library_core", "azkar_full", "book_riyad", etc.
    val kind: String, // "hadith" | "library" | "azkar"
    val titleAr: String,
    val titleEn: String,
    val itemCount: Int,
    val sizeBytes: Long,
    val version: String = "1.0",
    val downloadedAtMs: Long = System.currentTimeMillis()
)

@Entity(tableName = "zakat_records")
data class ZakatRecordEntity(
    @PrimaryKey val id: String,
    val nisabStandard: String, // "gold_85g" | "silver_595g"
    val nisabThreshold: Double,
    val netWealth: Double,
    val zakatDue: Double,
    val currencyCode: String,
    val summaryNote: String,
    val isPaid: Boolean = false,
    val createdAtMs: Long = System.currentTimeMillis()
)

@Entity(tableName = "sadaqah_entries")
data class SadaqahEntryEntity(
    @PrimaryKey val id: String,
    val amount: Double,
    val currencyCode: String,
    val category: String,
    val note: String,
    val createdAtMs: Long = System.currentTimeMillis()
)

@Entity(tableName = "tasmee_sessions")
data class TasmeeSessionEntity(
    @PrimaryKey val id: String,
    val surahNumber: Int,
    val surahNameAr: String,
    val ayahStart: Int,
    val ayahEnd: Int,
    val accuracyPercent: Int,
    val mistakeCount: Int,
    val totalWords: Int,
    val weakWordsCsv: String,
    val createdAtMs: Long = System.currentTimeMillis()
)

@Entity(tableName = "local_report_drafts")
data class LocalReportDraftEntity(
    @PrimaryKey val id: String,
    val type: String, // "content_error" | "bug" | "suggestion" | "audio_issue"
    val targetRef: String,
    val title: String,
    val description: String,
    val status: String = "local_saved", // "local_saved" | "pending" | "in_review" | "resolved"
    val cloudReportId: String = "",
    val createdAtMs: Long = System.currentTimeMillis()
)

@Dao
interface EncyclopediaDao {
    // Hadith bookmarks
    @Query("SELECT * FROM hadith_bookmarks ORDER BY savedAtMs DESC")
    fun observeHadithBookmarks(): Flow<List<HadithBookmarkEntity>>

    @Query("SELECT * FROM hadith_bookmarks ORDER BY savedAtMs DESC")
    suspend fun getAllHadithBookmarks(): List<HadithBookmarkEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertHadithBookmark(entity: HadithBookmarkEntity)

    @Query("DELETE FROM hadith_bookmarks WHERE hadithId = :hadithId")
    suspend fun deleteHadithBookmark(hadithId: String)

    // Azkar favorites
    @Query("SELECT * FROM azkar_favorites ORDER BY savedAtMs DESC")
    fun observeAzkarFavorites(): Flow<List<AzkarFavoriteEntity>>

    @Query("SELECT * FROM azkar_favorites ORDER BY savedAtMs DESC")
    suspend fun getAllAzkarFavorites(): List<AzkarFavoriteEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAzkarFavorite(entity: AzkarFavoriteEntity)

    @Query("DELETE FROM azkar_favorites WHERE zikrId = :zikrId")
    suspend fun deleteAzkarFavorite(zikrId: String)

    // Library bookmarks
    @Query("SELECT * FROM library_bookmarks ORDER BY savedAtMs DESC")
    fun observeLibraryBookmarks(): Flow<List<LibraryBookmarkEntity>>

    @Query("SELECT * FROM library_bookmarks ORDER BY savedAtMs DESC")
    suspend fun getAllLibraryBookmarks(): List<LibraryBookmarkEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertLibraryBookmark(entity: LibraryBookmarkEntity)

    @Query("DELETE FROM library_bookmarks WHERE itemId = :itemId")
    suspend fun deleteLibraryBookmark(itemId: String)

    // Offline packs
    @Query("SELECT * FROM offline_content_packs ORDER BY downloadedAtMs DESC")
    fun observeOfflinePacks(): Flow<List<OfflineContentPackEntity>>

    @Query("SELECT * FROM offline_content_packs ORDER BY downloadedAtMs DESC")
    suspend fun getAllOfflinePacks(): List<OfflineContentPackEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertOfflinePack(entity: OfflineContentPackEntity)

    @Query("DELETE FROM offline_content_packs WHERE packId = :packId")
    suspend fun deleteOfflinePack(packId: String)

    // Zakat & Sadaqah
    @Query("SELECT * FROM zakat_records ORDER BY createdAtMs DESC")
    fun observeZakatRecords(): Flow<List<ZakatRecordEntity>>

    @Query("SELECT * FROM zakat_records ORDER BY createdAtMs DESC")
    suspend fun getAllZakatRecords(): List<ZakatRecordEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertZakatRecord(entity: ZakatRecordEntity)

    @Query("DELETE FROM zakat_records WHERE id = :id")
    suspend fun deleteZakatRecord(id: String)

    @Query("SELECT * FROM sadaqah_entries ORDER BY createdAtMs DESC")
    fun observeSadaqahEntries(): Flow<List<SadaqahEntryEntity>>

    @Query("SELECT * FROM sadaqah_entries ORDER BY createdAtMs DESC")
    suspend fun getAllSadaqahEntries(): List<SadaqahEntryEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSadaqahEntry(entity: SadaqahEntryEntity)

    @Query("DELETE FROM sadaqah_entries WHERE id = :id")
    suspend fun deleteSadaqahEntry(id: String)

    // Tasmee sessions
    @Query("SELECT * FROM tasmee_sessions ORDER BY createdAtMs DESC LIMIT 100")
    fun observeTasmeeSessions(): Flow<List<TasmeeSessionEntity>>

    @Query("SELECT * FROM tasmee_sessions ORDER BY createdAtMs DESC LIMIT 100")
    suspend fun getAllTasmeeSessions(): List<TasmeeSessionEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTasmeeSession(entity: TasmeeSessionEntity)

    // Local reports
    @Query("SELECT * FROM local_report_drafts ORDER BY createdAtMs DESC")
    fun observeLocalReports(): Flow<List<LocalReportDraftEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertLocalReport(entity: LocalReportDraftEntity)
}

@Database(
    entities = [
        HadithBookmarkEntity::class,
        AzkarFavoriteEntity::class,
        LibraryBookmarkEntity::class,
        OfflineContentPackEntity::class,
        ZakatRecordEntity::class,
        SadaqahEntryEntity::class,
        TasmeeSessionEntity::class,
        LocalReportDraftEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class EncyclopediaDb : RoomDatabase() {
    abstract fun encyclopediaDao(): EncyclopediaDao

    companion object {
        @Volatile
        private var INSTANCE: EncyclopediaDb? = null

        /**
         * Additive SQLite database isolated from existing user databases (`noor_guest_user.db`,
         * `noor_quran_cache.db`, etc.) so all existing data remains completely intact.
         */
        fun getInstance(context: Context): EncyclopediaDb =
            INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    EncyclopediaDb::class.java,
                    "noor_encyclopedia.db"
                ).fallbackToDestructiveMigration(dropAllTables = false)
                    .build().also { INSTANCE = it }
            }
    }
}

class EncyclopediaRepository(private val dao: EncyclopediaDao) {
    val hadithBookmarksFlow: Flow<List<HadithBookmarkEntity>> = dao.observeHadithBookmarks()
    val azkarFavoritesFlow: Flow<List<AzkarFavoriteEntity>> = dao.observeAzkarFavorites()
    val libraryBookmarksFlow: Flow<List<LibraryBookmarkEntity>> = dao.observeLibraryBookmarks()
    val offlinePacksFlow: Flow<List<OfflineContentPackEntity>> = dao.observeOfflinePacks()
    val zakatRecordsFlow: Flow<List<ZakatRecordEntity>> = dao.observeZakatRecords()
    val sadaqahEntriesFlow: Flow<List<SadaqahEntryEntity>> = dao.observeSadaqahEntries()
    val tasmeeSessionsFlow: Flow<List<TasmeeSessionEntity>> = dao.observeTasmeeSessions()
    val localReportsFlow: Flow<List<LocalReportDraftEntity>> = dao.observeLocalReports()

    suspend fun toggleHadithBookmark(hadithId: String, collectionAr: String, titleAr: String): Boolean =
        withContext(Dispatchers.IO) {
            val exists = dao.getAllHadithBookmarks().any { it.hadithId == hadithId }
            if (exists) {
                dao.deleteHadithBookmark(hadithId)
                false
            } else {
                dao.upsertHadithBookmark(HadithBookmarkEntity(hadithId, collectionAr, titleAr))
                true
            }
        }

    suspend fun toggleAzkarFavorite(zikrId: String, categoryId: String): Boolean =
        withContext(Dispatchers.IO) {
            val exists = dao.getAllAzkarFavorites().any { it.zikrId == zikrId }
            if (exists) {
                dao.deleteAzkarFavorite(zikrId)
                false
            } else {
                dao.upsertAzkarFavorite(AzkarFavoriteEntity(zikrId, categoryId))
                true
            }
        }

    suspend fun toggleLibraryBookmark(itemId: String, sectionType: String, titleAr: String, titleEn: String, progressLabel: String = ""): Boolean =
        withContext(Dispatchers.IO) {
            val exists = dao.getAllLibraryBookmarks().any { it.itemId == itemId }
            if (exists) {
                dao.deleteLibraryBookmark(itemId)
                false
            } else {
                dao.upsertLibraryBookmark(LibraryBookmarkEntity(itemId, sectionType, titleAr, titleEn, progressLabel))
                true
            }
        }

    suspend fun markPackDownloaded(pack: OfflineContentPackEntity) = withContext(Dispatchers.IO) {
        dao.upsertOfflinePack(pack)
    }

    suspend fun removeOfflinePack(packId: String) = withContext(Dispatchers.IO) {
        dao.deleteOfflinePack(packId)
    }

    suspend fun saveZakatRecord(record: ZakatRecordEntity) = withContext(Dispatchers.IO) {
        dao.upsertZakatRecord(record)
    }

    suspend fun toggleZakatPaid(record: ZakatRecordEntity) = withContext(Dispatchers.IO) {
        dao.upsertZakatRecord(record.copy(isPaid = !record.isPaid))
    }

    suspend fun deleteZakatRecord(id: String) = withContext(Dispatchers.IO) {
        dao.deleteZakatRecord(id)
    }

    suspend fun saveSadaqahEntry(entry: SadaqahEntryEntity) = withContext(Dispatchers.IO) {
        dao.upsertSadaqahEntry(entry)
    }

    suspend fun deleteSadaqahEntry(id: String) = withContext(Dispatchers.IO) {
        dao.deleteSadaqahEntry(id)
    }

    suspend fun saveTasmeeSession(session: TasmeeSessionEntity) = withContext(Dispatchers.IO) {
        dao.insertTasmeeSession(session)
    }

    suspend fun saveLocalReport(report: LocalReportDraftEntity) = withContext(Dispatchers.IO) {
        dao.upsertLocalReport(report)
    }

    suspend fun getAllSnapshotData(): EncyclopediaSnapshot = withContext(Dispatchers.IO) {
        EncyclopediaSnapshot(
            hadithBookmarks = dao.getAllHadithBookmarks(),
            azkarFavorites = dao.getAllAzkarFavorites(),
            libraryBookmarks = dao.getAllLibraryBookmarks(),
            zakatRecords = dao.getAllZakatRecords(),
            sadaqahEntries = dao.getAllSadaqahEntries(),
            tasmeeSessions = dao.getAllTasmeeSessions()
        )
    }

    suspend fun mergeSnapshotNonDestructive(snapshot: EncyclopediaSnapshot) = withContext(Dispatchers.IO) {
        val existingHadith = dao.getAllHadithBookmarks().map { it.hadithId }.toSet()
        snapshot.hadithBookmarks.filter { it.hadithId !in existingHadith }.forEach { dao.upsertHadithBookmark(it) }

        val existingAzkar = dao.getAllAzkarFavorites().map { it.zikrId }.toSet()
        snapshot.azkarFavorites.filter { it.zikrId !in existingAzkar }.forEach { dao.upsertAzkarFavorite(it) }

        val existingLib = dao.getAllLibraryBookmarks().map { it.itemId }.toSet()
        snapshot.libraryBookmarks.filter { it.itemId !in existingLib }.forEach { dao.upsertLibraryBookmark(it) }

        val existingZakat = dao.getAllZakatRecords().map { it.id }.toSet()
        snapshot.zakatRecords.filter { it.id !in existingZakat }.forEach { dao.upsertZakatRecord(it) }

        val existingSadaqah = dao.getAllSadaqahEntries().map { it.id }.toSet()
        snapshot.sadaqahEntries.filter { it.id !in existingSadaqah }.forEach { dao.upsertSadaqahEntry(it) }

        val existingTasmee = dao.getAllTasmeeSessions().map { it.id }.toSet()
        snapshot.tasmeeSessions.filter { it.id !in existingTasmee }.forEach { dao.insertTasmeeSession(it) }
    }
}

data class EncyclopediaSnapshot(
    val hadithBookmarks: List<HadithBookmarkEntity> = emptyList(),
    val azkarFavorites: List<AzkarFavoriteEntity> = emptyList(),
    val libraryBookmarks: List<LibraryBookmarkEntity> = emptyList(),
    val zakatRecords: List<ZakatRecordEntity> = emptyList(),
    val sadaqahEntries: List<SadaqahEntryEntity> = emptyList(),
    val tasmeeSessions: List<TasmeeSessionEntity> = emptyList()
)
