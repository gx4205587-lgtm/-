package com.example.data

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Index
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "cached_surahs")
data class CachedSurahEntity(
    @PrimaryKey val number: Int,
    val nameAr: String,
    val nameEn: String,
    val englishTranslation: String,
    val revelationType: String,
    val numberOfAyahs: Int
)

@Entity(
    tableName = "cached_ayahs",
    primaryKeys = ["surahNumber", "numberInSurah", "tafsirEdition", "translationEdition"]
)
data class CachedAyahEntity(
    val surahNumber: Int,
    val numberInSurah: Int,
    val tafsirEdition: String,
    val translationEdition: String,
    val globalNumber: Int,
    val surahNameAr: String,
    val surahNameEn: String,
    val textUthmani: String,
    val tafsirText: String,
    val translationText: String,
    val juz: Int,
    val hizbQuarter: Int,
    val page: Int
)

@Entity(
    tableName = "master_ayahs",
    indices = [
        Index(value = ["surahNumber", "numberInSurah"], unique = true),
        Index(value = ["page"]),
        Index(value = ["juz"])
    ]
)
data class MasterAyahEntity(
    @PrimaryKey val globalNumber: Int,
    val surahNumber: Int,
    val numberInSurah: Int,
    val surahNameAr: String,
    val surahNameEn: String,
    val textUthmani: String,
    val juz: Int,
    val hizbQuarter: Int,
    val page: Int,
    val hasSajda: Boolean = false
)

@Entity(
    tableName = "edition_ayahs",
    primaryKeys = ["editionId", "globalNumber"],
    indices = [Index(value = ["editionId"])]
)
data class EditionAyahEntity(
    val editionId: String,
    val globalNumber: Int,
    val text: String
)

@Entity(
    tableName = "ayah_notes",
    primaryKeys = ["surahNumber", "numberInSurah"]
)
data class AyahNoteEntity(
    val surahNumber: Int,
    val numberInSurah: Int,
    val surahNameAr: String,
    val surahNameEn: String,
    val ayahText: String,
    val page: Int,
    val juz: Int,
    val noteText: String = "",
    val isFavorite: Boolean = false,
    val needsReview: Boolean = false,
    val updatedAtMs: Long = System.currentTimeMillis()
)

@Entity(tableName = "quran_source_meta")
data class QuranSourceMetaEntity(
    @PrimaryKey val editionId: String,
    val kind: String, // "text" | "tafsir" | "translation"
    val nameAr: String,
    val nameEn: String,
    val sourceUrl: String,
    val version: String,
    val sha256: String,
    val surahCount: Int,
    val ayahCount: Int,
    val verified: Boolean,
    val sizeBytes: Long,
    val downloadedAtMs: Long,
    val approvedBy: String = "System Verifier",
    val reviewNotes: String = ""
)

@Entity(tableName = "quran_audit_log")
data class QuranAuditLogEntity(
    @PrimaryKey val id: String,
    val action: String,
    val editionId: String,
    val details: String,
    val checksum: String,
    val reviewer: String,
    val status: String, // "approved" | "pending" | "rejected" | "verified"
    val createdAtMs: Long = System.currentTimeMillis()
)

@Dao
interface QuranCacheDao {
    @Query("SELECT * FROM cached_surahs ORDER BY number ASC")
    suspend fun getAllSurahs(): List<CachedSurahEntity>

    @Query("SELECT COUNT(DISTINCT surahNumber) FROM cached_ayahs")
    suspend fun getCachedSurahCount(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSurahs(list: List<CachedSurahEntity>)

    @Query(
        "SELECT * FROM cached_ayahs WHERE surahNumber = :surah AND tafsirEdition = :tafsir AND translationEdition = :translation ORDER BY numberInSurah ASC"
    )
    suspend fun getSurahAyahs(
        surah: Int,
        tafsir: String,
        translation: String
    ): List<CachedAyahEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAyahs(list: List<CachedAyahEntity>)

    @Query("SELECT * FROM cached_ayahs ORDER BY surahNumber ASC, numberInSurah ASC LIMIT :limit")
    suspend fun getAllCachedAyahsLimited(limit: Int = 500): List<CachedAyahEntity>

    @Query("SELECT * FROM cached_ayahs WHERE page = :page GROUP BY surahNumber, numberInSurah ORDER BY surahNumber ASC, numberInSurah ASC")
    suspend fun getCachedAyahsByPage(page: Int): List<CachedAyahEntity>

    // --- Master Uthmani Quran (114 surahs / 6236 ayahs) ---
    @Query("SELECT COUNT(*) FROM master_ayahs")
    suspend fun getMasterAyahCount(): Int

    @Query("SELECT * FROM master_ayahs ORDER BY surahNumber ASC, numberInSurah ASC")
    suspend fun getAllMasterAyahs(): List<MasterAyahEntity>

    @Query("SELECT * FROM master_ayahs WHERE surahNumber = :surah ORDER BY numberInSurah ASC")
    suspend fun getMasterSurahAyahs(surah: Int): List<MasterAyahEntity>

    @Query("SELECT * FROM master_ayahs WHERE page = :page ORDER BY surahNumber ASC, numberInSurah ASC")
    suspend fun getMasterPageAyahs(page: Int): List<MasterAyahEntity>

    @Query("SELECT * FROM master_ayahs WHERE juz = :juz ORDER BY surahNumber ASC, numberInSurah ASC LIMIT 1")
    suspend fun getMasterJuzStart(juz: Int): MasterAyahEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMasterAyahs(list: List<MasterAyahEntity>)

    @Query("DELETE FROM master_ayahs")
    suspend fun clearMasterAyahs()

    // --- Independent Offline Tafsir / Translation Editions ---
    @Query("SELECT COUNT(*) FROM edition_ayahs WHERE editionId = :editionId")
    suspend fun getEditionAyahCount(editionId: String): Int

    @Query("SELECT * FROM edition_ayahs WHERE editionId = :editionId AND globalNumber IN (:globalNumbers)")
    suspend fun getEditionTexts(editionId: String, globalNumbers: List<Int>): List<EditionAyahEntity>

    @Query("SELECT * FROM edition_ayahs WHERE editionId = :editionId AND globalNumber = :globalNumber LIMIT 1")
    suspend fun getEditionTextForAyah(editionId: String, globalNumber: Int): EditionAyahEntity?

    @Query("SELECT * FROM edition_ayahs WHERE editionId = :editionId")
    suspend fun getAllEditionTexts(editionId: String): List<EditionAyahEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertEditionAyahs(list: List<EditionAyahEntity>)

    @Query("DELETE FROM edition_ayahs WHERE editionId = :editionId")
    suspend fun deleteEditionAyahs(editionId: String)

    // --- Personal Ayah Notes, Favorites & Review Flags ---
    @Query("SELECT * FROM ayah_notes ORDER BY updatedAtMs DESC")
    fun observeAllAyahNotes(): Flow<List<AyahNoteEntity>>

    @Query("SELECT * FROM ayah_notes WHERE surahNumber = :surah AND numberInSurah = :ayah LIMIT 1")
    suspend fun getAyahNote(surah: Int, ayah: Int): AyahNoteEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAyahNote(note: AyahNoteEntity)

    @Query("DELETE FROM ayah_notes WHERE surahNumber = :surah AND numberInSurah = :ayah")
    suspend fun deleteAyahNote(surah: Int, ayah: Int)

    // --- Source Metadata & Integrity Records ---
    @Query("SELECT * FROM quran_source_meta ORDER BY kind ASC, downloadedAtMs DESC")
    fun observeSourceMetas(): Flow<List<QuranSourceMetaEntity>>

    @Query("SELECT * FROM quran_source_meta WHERE editionId = :editionId LIMIT 1")
    suspend fun getSourceMeta(editionId: String): QuranSourceMetaEntity?

    @Query("SELECT * FROM quran_source_meta")
    suspend fun getAllSourceMetas(): List<QuranSourceMetaEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSourceMeta(meta: QuranSourceMetaEntity)

    @Query("DELETE FROM quran_source_meta WHERE editionId = :editionId")
    suspend fun deleteSourceMeta(editionId: String)

    // --- Governance Audit Log ---
    @Query("SELECT * FROM quran_audit_log ORDER BY createdAtMs DESC LIMIT 200")
    fun observeAuditLogs(): Flow<List<QuranAuditLogEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAuditLog(entry: QuranAuditLogEntity)
}

@Database(
    entities = [
        CachedSurahEntity::class,
        CachedAyahEntity::class,
        MasterAyahEntity::class,
        EditionAyahEntity::class,
        AyahNoteEntity::class,
        QuranSourceMetaEntity::class,
        QuranAuditLogEntity::class
    ],
    version = 2,
    exportSchema = false
)
abstract class QuranCacheDb : RoomDatabase() {
    abstract fun quranCacheDao(): QuranCacheDao

    companion object {
        @Volatile
        private var INSTANCE: QuranCacheDb? = null

        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `master_ayahs` (
                        `globalNumber` INTEGER NOT NULL,
                        `surahNumber` INTEGER NOT NULL,
                        `numberInSurah` INTEGER NOT NULL,
                        `surahNameAr` TEXT NOT NULL,
                        `surahNameEn` TEXT NOT NULL,
                        `textUthmani` TEXT NOT NULL,
                        `juz` INTEGER NOT NULL,
                        `hizbQuarter` INTEGER NOT NULL,
                        `page` INTEGER NOT NULL,
                        `hasSajda` INTEGER NOT NULL DEFAULT 0,
                        PRIMARY KEY(`globalNumber`)
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_master_ayahs_surahNumber_numberInSurah` ON `master_ayahs` (`surahNumber`, `numberInSurah`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_master_ayahs_page` ON `master_ayahs` (`page`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_master_ayahs_juz` ON `master_ayahs` (`juz`)")

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `edition_ayahs` (
                        `editionId` TEXT NOT NULL,
                        `globalNumber` INTEGER NOT NULL,
                        `text` TEXT NOT NULL,
                        PRIMARY KEY(`editionId`, `globalNumber`)
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_edition_ayahs_editionId` ON `edition_ayahs` (`editionId`)")

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `ayah_notes` (
                        `surahNumber` INTEGER NOT NULL,
                        `numberInSurah` INTEGER NOT NULL,
                        `surahNameAr` TEXT NOT NULL,
                        `surahNameEn` TEXT NOT NULL,
                        `ayahText` TEXT NOT NULL,
                        `page` INTEGER NOT NULL,
                        `juz` INTEGER NOT NULL,
                        `noteText` TEXT NOT NULL DEFAULT '',
                        `isFavorite` INTEGER NOT NULL DEFAULT 0,
                        `needsReview` INTEGER NOT NULL DEFAULT 0,
                        `updatedAtMs` INTEGER NOT NULL,
                        PRIMARY KEY(`surahNumber`, `numberInSurah`)
                    )
                    """.trimIndent()
                )

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `quran_source_meta` (
                        `editionId` TEXT NOT NULL,
                        `kind` TEXT NOT NULL,
                        `nameAr` TEXT NOT NULL,
                        `nameEn` TEXT NOT NULL,
                        `sourceUrl` TEXT NOT NULL,
                        `version` TEXT NOT NULL,
                        `sha256` TEXT NOT NULL,
                        `surahCount` INTEGER NOT NULL,
                        `ayahCount` INTEGER NOT NULL,
                        `verified` INTEGER NOT NULL,
                        `sizeBytes` INTEGER NOT NULL,
                        `downloadedAtMs` INTEGER NOT NULL,
                        `approvedBy` TEXT NOT NULL DEFAULT 'System Verifier',
                        `reviewNotes` TEXT NOT NULL DEFAULT '',
                        PRIMARY KEY(`editionId`)
                    )
                    """.trimIndent()
                )

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `quran_audit_log` (
                        `id` TEXT NOT NULL,
                        `action` TEXT NOT NULL,
                        `editionId` TEXT NOT NULL,
                        `details` TEXT NOT NULL,
                        `checksum` TEXT NOT NULL,
                        `reviewer` TEXT NOT NULL,
                        `status` TEXT NOT NULL,
                        `createdAtMs` INTEGER NOT NULL,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent()
                )
            }
        }

        fun getInstance(context: Context): QuranCacheDb =
            INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    QuranCacheDb::class.java,
                    "noor_quran_cache.db"
                )
                    .addMigrations(MIGRATION_1_2)
                    .fallbackToDestructiveMigration(dropAllTables = false)
                    .build().also { INSTANCE = it }
            }
    }
}
