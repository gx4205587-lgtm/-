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
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.example.model.PersonalRadioStationDoc
import com.example.model.PersonalRadioTrackDoc
import com.example.model.RadioCountry
import com.example.model.RadioDownloadStatus
import com.example.model.RadioEpisodeDoc
import com.example.model.RadioHealthStatus
import com.example.model.RadioStationDoc
import com.example.model.RadioStreamFormat
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "radio_favorites")
data class RadioFavoriteEntity(
    @PrimaryKey val stationId: String,
    val addedAtMs: Long = System.currentTimeMillis()
)

@Entity(tableName = "radio_resume")
data class RadioResumeEntity(
    @PrimaryKey val stationId: String,
    val lastEpisodeId: String,
    val lastPositionMs: Long,
    val updatedAtMs: Long = System.currentTimeMillis()
)

@Entity(tableName = "radio_episode_downloads")
data class RadioEpisodeDownloadEntity(
    @PrimaryKey val episodeId: String,
    val stationId: String,
    val titleAr: String,
    val titleEn: String,
    val reciterNameAr: String,
    val reciterNameEn: String,
    val surahNumber: Int,
    val ayahInfo: String,
    val audioUrl: String,
    val localFilePath: String,
    val downloadedBytes: Long = 0L,
    val totalBytes: Long = 0L,
    val sha256Prefix: String = "",
    val integrityVerified: Boolean = false,
    val status: String = RadioDownloadStatus.QUEUED.name,
    val errorMessage: String = "",
    val sortOrder: Long = 0L,
    val updatedAtMs: Long = System.currentTimeMillis(),
    val qualityKey: String = "medium",
    val audioFormat: String = "mp3",
    val bitrateKbps: Int = 0
) {
    val downloadStatus: RadioDownloadStatus
        get() = runCatching { RadioDownloadStatus.valueOf(status) }.getOrDefault(RadioDownloadStatus.PAUSED)

    val progress: Float
        get() = if (totalBytes > 0L) (downloadedBytes.toFloat() / totalBytes.toFloat()).coerceIn(0f, 1f) else 0f
}

@Entity(tableName = "radio_stations_cache")
data class RadioStationCacheEntity(
    @PrimaryKey val id: String,
    val nameAr: String,
    val nameEn: String,
    val descriptionAr: String,
    val descriptionEn: String,
    val category: String,
    val liveStreamUrl: String,
    val imageUrl: String,
    val logoUrl: String = "",
    val countryCode: String = RadioCountry.INTL.code,
    val countryAr: String = RadioCountry.INTL.nameAr,
    val countryEn: String = RadioCountry.INTL.nameEn,
    val streamFormat: String = RadioStreamFormat.MP3.key,
    val featured: Boolean = false,
    val healthStatus: String = RadioHealthStatus.WORKING.key,
    val lastCheckedAtMs: Long = 0L,
    val reciterHintAr: String = "",
    val reciterHintEn: String = "",
    val sortOrder: Long,
    val enabled: Boolean,
    val allowOfflinePlaylist: Boolean,
    val licenseInfo: String,
    val licenseVerified: Boolean,
    val isBuiltIn: Boolean
) {
    fun toDoc(): RadioStationDoc = RadioStationDoc(
        id = id,
        nameAr = nameAr,
        nameEn = nameEn,
        descriptionAr = descriptionAr,
        descriptionEn = descriptionEn,
        category = category,
        liveStreamUrl = liveStreamUrl,
        imageUrl = imageUrl,
        logoUrl = logoUrl,
        countryCode = countryCode,
        countryAr = countryAr,
        countryEn = countryEn,
        streamFormat = streamFormat,
        featured = featured,
        healthStatus = healthStatus,
        lastCheckedAtMs = lastCheckedAtMs,
        reciterHintAr = reciterHintAr,
        reciterHintEn = reciterHintEn,
        sortOrder = sortOrder,
        enabled = enabled,
        allowOfflinePlaylist = allowOfflinePlaylist,
        licenseInfo = licenseInfo,
        licenseVerified = licenseVerified,
        isBuiltIn = isBuiltIn
    )

    companion object {
        fun fromDoc(doc: RadioStationDoc) = RadioStationCacheEntity(
            id = doc.id,
            nameAr = doc.nameAr,
            nameEn = doc.nameEn,
            descriptionAr = doc.descriptionAr,
            descriptionEn = doc.descriptionEn,
            category = doc.category,
            liveStreamUrl = doc.liveStreamUrl,
            imageUrl = doc.imageUrl,
            logoUrl = doc.logoUrl,
            countryCode = doc.countryCode,
            countryAr = doc.countryAr,
            countryEn = doc.countryEn,
            streamFormat = doc.streamFormat,
            featured = doc.featured,
            healthStatus = doc.healthStatus,
            lastCheckedAtMs = doc.lastCheckedAtMs,
            reciterHintAr = doc.reciterHintAr,
            reciterHintEn = doc.reciterHintEn,
            sortOrder = doc.sortOrder,
            enabled = doc.enabled,
            allowOfflinePlaylist = doc.allowOfflinePlaylist,
            licenseInfo = doc.licenseInfo,
            licenseVerified = doc.licenseVerified,
            isBuiltIn = doc.isBuiltIn
        )
    }
}

@Entity(tableName = "radio_episodes_cache")
data class RadioEpisodeCacheEntity(
    @PrimaryKey val id: String,
    val stationId: String,
    val titleAr: String,
    val titleEn: String,
    val reciterNameAr: String,
    val reciterNameEn: String,
    val reciterEdition: String,
    val surahNumber: Long,
    val ayahInfo: String,
    val category: String,
    val audioUrl: String,
    val durationSec: Long,
    val estimatedSizeBytes: Long,
    val sortOrder: Long,
    val downloadAllowed: Boolean,
    val licenseInfo: String,
    val licenseVerified: Boolean,
    val published: Boolean,
    val lowQualityUrl: String = "",
    val mediumQualityUrl: String = "",
    val highQualityUrl: String = "",
    val lowBitrate: Long = 0L,
    val mediumBitrate: Long = 0L,
    val highBitrate: Long = 0L,
    val lowSizeBytes: Long = 0L,
    val mediumSizeBytes: Long = 0L,
    val highSizeBytes: Long = 0L,
    val audioFormat: String = "mp3"
) {
    fun toDoc(): RadioEpisodeDoc = RadioEpisodeDoc(
        id = id,
        stationId = stationId,
        titleAr = titleAr,
        titleEn = titleEn,
        reciterNameAr = reciterNameAr,
        reciterNameEn = reciterNameEn,
        reciterEdition = reciterEdition,
        surahNumber = surahNumber,
        ayahInfo = ayahInfo,
        category = category,
        audioUrl = audioUrl,
        durationSec = durationSec,
        estimatedSizeBytes = estimatedSizeBytes,
        sortOrder = sortOrder,
        downloadAllowed = downloadAllowed,
        licenseInfo = licenseInfo,
        licenseVerified = licenseVerified,
        published = published,
        lowQualityUrl = lowQualityUrl,
        mediumQualityUrl = mediumQualityUrl,
        highQualityUrl = highQualityUrl,
        lowBitrate = lowBitrate,
        mediumBitrate = mediumBitrate,
        highBitrate = highBitrate,
        lowSizeBytes = lowSizeBytes,
        mediumSizeBytes = mediumSizeBytes,
        highSizeBytes = highSizeBytes,
        audioFormat = audioFormat
    )

    companion object {
        fun fromDoc(doc: RadioEpisodeDoc) = RadioEpisodeCacheEntity(
            id = doc.id,
            stationId = doc.stationId,
            titleAr = doc.titleAr,
            titleEn = doc.titleEn,
            reciterNameAr = doc.reciterNameAr,
            reciterNameEn = doc.reciterNameEn,
            reciterEdition = doc.reciterEdition,
            surahNumber = doc.surahNumber,
            ayahInfo = doc.ayahInfo,
            category = doc.category,
            audioUrl = doc.audioUrl,
            durationSec = doc.durationSec,
            estimatedSizeBytes = doc.estimatedSizeBytes,
            sortOrder = doc.sortOrder,
            downloadAllowed = doc.downloadAllowed,
            licenseInfo = doc.licenseInfo,
            licenseVerified = doc.licenseVerified,
            published = doc.published,
            lowQualityUrl = doc.lowQualityUrl,
            mediumQualityUrl = doc.mediumQualityUrl,
            highQualityUrl = doc.highQualityUrl,
            lowBitrate = doc.lowBitrate,
            mediumBitrate = doc.mediumBitrate,
            highBitrate = doc.highBitrate,
            lowSizeBytes = doc.lowSizeBytes,
            mediumSizeBytes = doc.mediumSizeBytes,
            highSizeBytes = doc.highSizeBytes,
            audioFormat = doc.audioFormat
        )
    }
}

@Entity(tableName = "personal_radio_stations")
data class PersonalRadioStationEntity(
    @PrimaryKey val id: String,
    val nameAr: String,
    val nameEn: String,
    val descriptionAr: String = "",
    val descriptionEn: String = "",
    val createdAtMs: Long = System.currentTimeMillis()
) {
    fun toDoc(): PersonalRadioStationDoc = PersonalRadioStationDoc(
        id = id,
        nameAr = nameAr,
        nameEn = nameEn,
        descriptionAr = descriptionAr,
        descriptionEn = descriptionEn,
        createdAtMs = createdAtMs
    )
}

@Entity(tableName = "personal_radio_tracks")
data class PersonalRadioTrackEntity(
    @PrimaryKey val id: String,
    val stationId: String,
    val reciterEdition: String,
    val reciterNameAr: String,
    val reciterNameEn: String,
    val surahNumber: Int,
    val surahTitleAr: String,
    val surahTitleEn: String,
    val sortOrder: Long = 0L
) {
    fun toDoc(): PersonalRadioTrackDoc = PersonalRadioTrackDoc(
        id = id,
        stationId = stationId,
        reciterEdition = reciterEdition,
        reciterNameAr = reciterNameAr,
        reciterNameEn = reciterNameEn,
        surahNumber = surahNumber,
        surahTitleAr = surahTitleAr,
        surahTitleEn = surahTitleEn,
        sortOrder = sortOrder
    )
}

@Dao
interface OfflineRadioDao {
    // Favorites
    @Query("SELECT stationId FROM radio_favorites")
    fun observeFavoriteIds(): Flow<List<String>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun addFavorite(entity: RadioFavoriteEntity)

    @Query("DELETE FROM radio_favorites WHERE stationId = :stationId")
    suspend fun removeFavorite(stationId: String)

    // Resume positions
    @Query("SELECT * FROM radio_resume")
    fun observeResumeStates(): Flow<List<RadioResumeEntity>>

    @Query("SELECT * FROM radio_resume WHERE stationId = :stationId LIMIT 1")
    suspend fun getResume(stationId: String): RadioResumeEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertResume(entity: RadioResumeEntity)

    // Downloads
    @Query("SELECT * FROM radio_episode_downloads ORDER BY stationId, sortOrder, titleAr")
    fun observeDownloads(): Flow<List<RadioEpisodeDownloadEntity>>

    @Query("SELECT * FROM radio_episode_downloads ORDER BY stationId, sortOrder, titleAr")
    suspend fun getAllDownloads(): List<RadioEpisodeDownloadEntity>

    @Query("SELECT * FROM radio_episode_downloads WHERE episodeId = :episodeId LIMIT 1")
    suspend fun getDownload(episodeId: String): RadioEpisodeDownloadEntity?

    @Query("SELECT * FROM radio_episode_downloads WHERE stationId = :stationId AND status = 'COMPLETED' ORDER BY sortOrder, titleAr")
    suspend fun getCompletedForStation(stationId: String): List<RadioEpisodeDownloadEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertDownload(entity: RadioEpisodeDownloadEntity)

    @Query("DELETE FROM radio_episode_downloads WHERE episodeId = :episodeId")
    suspend fun deleteDownload(episodeId: String)

    @Query("DELETE FROM radio_episode_downloads WHERE stationId = :stationId")
    suspend fun deleteDownloadsForStation(stationId: String)

    // Station & Episode caches (read offline)
    @Query("SELECT * FROM radio_stations_cache ORDER BY sortOrder, nameAr")
    fun observeCachedStations(): Flow<List<RadioStationCacheEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCachedStations(items: List<RadioStationCacheEntity>)

    @Query("UPDATE radio_stations_cache SET healthStatus = :status, lastCheckedAtMs = :checkedAtMs WHERE id = :stationId")
    suspend fun updateStationHealth(stationId: String, status: String, checkedAtMs: Long)

    @Query("SELECT * FROM radio_episodes_cache ORDER BY stationId, sortOrder, titleAr")
    fun observeCachedEpisodes(): Flow<List<RadioEpisodeCacheEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCachedEpisodes(items: List<RadioEpisodeCacheEntity>)

    // Personal Custom Radio Stations (100% local Room DB, works offline & in Guest Mode)
    @Query("SELECT * FROM personal_radio_stations ORDER BY createdAtMs DESC")
    fun observePersonalStations(): Flow<List<PersonalRadioStationEntity>>

    @Query("SELECT * FROM personal_radio_stations ORDER BY createdAtMs DESC")
    suspend fun getAllPersonalStations(): List<PersonalRadioStationEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertPersonalStation(entity: PersonalRadioStationEntity)

    @Query("DELETE FROM personal_radio_stations WHERE id = :stationId")
    suspend fun deletePersonalStation(stationId: String)

    @Query("SELECT * FROM personal_radio_tracks ORDER BY stationId, sortOrder, surahNumber")
    fun observeAllPersonalTracks(): Flow<List<PersonalRadioTrackEntity>>

    @Query("SELECT * FROM personal_radio_tracks WHERE stationId = :stationId ORDER BY sortOrder, surahNumber")
    suspend fun getPersonalTracks(stationId: String): List<PersonalRadioTrackEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertPersonalTracks(tracks: List<PersonalRadioTrackEntity>)

    @Query("DELETE FROM personal_radio_tracks WHERE id = :trackId")
    suspend fun deletePersonalTrack(trackId: String)

    @Query("DELETE FROM personal_radio_tracks WHERE stationId = :stationId")
    suspend fun deleteAllPersonalTracksForStation(stationId: String)
}

@Database(
    entities = [
        RadioFavoriteEntity::class,
        RadioResumeEntity::class,
        RadioEpisodeDownloadEntity::class,
        RadioStationCacheEntity::class,
        RadioEpisodeCacheEntity::class,
        PersonalRadioStationEntity::class,
        PersonalRadioTrackEntity::class
    ],
    version = 3,
    exportSchema = false
)
abstract class OfflineRadioDb : RoomDatabase() {
    abstract fun radioDao(): OfflineRadioDao

    companion object {
        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE radio_stations_cache ADD COLUMN logoUrl TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE radio_stations_cache ADD COLUMN countryCode TEXT NOT NULL DEFAULT 'INTL'")
                db.execSQL("ALTER TABLE radio_stations_cache ADD COLUMN countryAr TEXT NOT NULL DEFAULT 'دولي'")
                db.execSQL("ALTER TABLE radio_stations_cache ADD COLUMN countryEn TEXT NOT NULL DEFAULT 'International'")
                db.execSQL("ALTER TABLE radio_stations_cache ADD COLUMN streamFormat TEXT NOT NULL DEFAULT 'mp3'")
                db.execSQL("ALTER TABLE radio_stations_cache ADD COLUMN featured INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE radio_stations_cache ADD COLUMN healthStatus TEXT NOT NULL DEFAULT 'working'")
                db.execSQL("ALTER TABLE radio_stations_cache ADD COLUMN lastCheckedAtMs INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE radio_stations_cache ADD COLUMN reciterHintAr TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE radio_stations_cache ADD COLUMN reciterHintEn TEXT NOT NULL DEFAULT ''")
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS personal_radio_stations (
                        id TEXT NOT NULL PRIMARY KEY,
                        nameAr TEXT NOT NULL,
                        nameEn TEXT NOT NULL,
                        descriptionAr TEXT NOT NULL DEFAULT '',
                        descriptionEn TEXT NOT NULL DEFAULT '',
                        createdAtMs INTEGER NOT NULL DEFAULT 0
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS personal_radio_tracks (
                        id TEXT NOT NULL PRIMARY KEY,
                        stationId TEXT NOT NULL,
                        reciterEdition TEXT NOT NULL,
                        reciterNameAr TEXT NOT NULL,
                        reciterNameEn TEXT NOT NULL,
                        surahNumber INTEGER NOT NULL,
                        surahTitleAr TEXT NOT NULL,
                        surahTitleEn TEXT NOT NULL,
                        sortOrder INTEGER NOT NULL DEFAULT 0
                    )
                    """.trimIndent()
                )
            }
        }

        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE radio_episode_downloads ADD COLUMN qualityKey TEXT NOT NULL DEFAULT 'medium'")
                db.execSQL("ALTER TABLE radio_episode_downloads ADD COLUMN audioFormat TEXT NOT NULL DEFAULT 'mp3'")
                db.execSQL("ALTER TABLE radio_episode_downloads ADD COLUMN bitrateKbps INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE radio_episodes_cache ADD COLUMN lowQualityUrl TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE radio_episodes_cache ADD COLUMN mediumQualityUrl TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE radio_episodes_cache ADD COLUMN highQualityUrl TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE radio_episodes_cache ADD COLUMN lowBitrate INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE radio_episodes_cache ADD COLUMN mediumBitrate INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE radio_episodes_cache ADD COLUMN highBitrate INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE radio_episodes_cache ADD COLUMN lowSizeBytes INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE radio_episodes_cache ADD COLUMN mediumSizeBytes INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE radio_episodes_cache ADD COLUMN highSizeBytes INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE radio_episodes_cache ADD COLUMN audioFormat TEXT NOT NULL DEFAULT 'mp3'")
            }
        }

        @Volatile
        private var instance: OfflineRadioDb? = null

        fun getInstance(context: Context): OfflineRadioDb =
            instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    OfflineRadioDb::class.java,
                    "noor_offline_radio.db"
                )
                    .addMigrations(MIGRATION_1_2, MIGRATION_2_3)
                    .build()
                    .also { instance = it }
            }
    }
}
