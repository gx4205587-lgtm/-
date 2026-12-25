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
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "notification_inbox")
data class NotificationInboxEntity(
    @PrimaryKey val id: String,
    val title: String,
    val body: String,
    val category: String,
    val targetSection: String,
    val targetArg: String = "",
    val imageUrl: String = "",
    val createdAtMs: Long,
    val isRead: Boolean = false,
    val isImportant: Boolean = false,
    val source: String = "local", // "local" | "prayer" | "admin" | "system"
    val dedupeKey: String = ""
)

@Entity(tableName = "admin_dispatch_logs")
data class AdminDispatchLogEntity(
    @PrimaryKey val id: String,
    val announcementId: String,
    val title: String,
    val audience: String,
    val targetSection: String,
    val scheduledFor: String = "",
    val status: String, // "sent" | "scheduled" | "failed" | "duplicate_blocked" | "cancelled"
    val errorMessage: String = "",
    val dedupeKey: String = "",
    val createdAtMs: Long
)

@Entity(tableName = "notification_diag_logs")
data class NotificationDiagLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val category: String,
    val action: String,
    val channelId: String,
    val success: Boolean,
    val reason: String,
    val androidApi: Int,
    val createdAtMs: Long
)

@Dao
interface NotificationCenterDao {
    @Query("SELECT * FROM notification_inbox ORDER BY createdAtMs DESC LIMIT 300")
    fun observeInbox(): Flow<List<NotificationInboxEntity>>

    @Query("SELECT * FROM notification_inbox ORDER BY createdAtMs DESC LIMIT 300")
    suspend fun getInboxSnapshot(): List<NotificationInboxEntity>

    @Query("SELECT COUNT(*) FROM notification_inbox WHERE isRead = 0")
    fun observeUnreadCount(): Flow<Int>

    @Query("SELECT COUNT(*) FROM notification_inbox WHERE dedupeKey = :dedupeKey")
    suspend fun countByDedupeKey(dedupeKey: String): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertInbox(item: NotificationInboxEntity)

    @Query("UPDATE notification_inbox SET isRead = 1 WHERE id = :id")
    suspend fun markRead(id: String)

    @Query("UPDATE notification_inbox SET isRead = 1")
    suspend fun markAllRead()

    @Query("UPDATE notification_inbox SET isImportant = :important WHERE id = :id")
    suspend fun setImportant(id: String, important: Boolean)

    @Query("DELETE FROM notification_inbox WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("DELETE FROM notification_inbox")
    suspend fun clearInbox()

    @Query("SELECT * FROM admin_dispatch_logs ORDER BY createdAtMs DESC LIMIT 200")
    fun observeAdminDispatchLogs(): Flow<List<AdminDispatchLogEntity>>

    @Query("SELECT * FROM admin_dispatch_logs ORDER BY createdAtMs DESC LIMIT 200")
    suspend fun getAdminDispatchLogsSnapshot(): List<AdminDispatchLogEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAdminDispatchLog(entry: AdminDispatchLogEntity)

    @Query("SELECT * FROM notification_diag_logs ORDER BY createdAtMs DESC LIMIT 120")
    fun observeDiagLogs(): Flow<List<NotificationDiagLogEntity>>

    @Query("SELECT * FROM notification_diag_logs ORDER BY createdAtMs DESC LIMIT 120")
    suspend fun getDiagLogsSnapshot(): List<NotificationDiagLogEntity>

    @Insert
    suspend fun insertDiagLog(entry: NotificationDiagLogEntity)

    @Query("DELETE FROM notification_diag_logs WHERE id NOT IN (SELECT id FROM notification_diag_logs ORDER BY createdAtMs DESC LIMIT 120)")
    suspend fun trimOldDiagLogs()

    @Query("DELETE FROM notification_diag_logs")
    suspend fun clearDiagLogs()
}

@Database(
    entities = [
        NotificationInboxEntity::class,
        AdminDispatchLogEntity::class,
        NotificationDiagLogEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class NotificationCenterDb : RoomDatabase() {
    abstract fun notificationDao(): NotificationCenterDao

    companion object {
        @Volatile
        private var INSTANCE: NotificationCenterDb? = null

        fun getInstance(context: Context): NotificationCenterDb {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    NotificationCenterDb::class.java,
                    "noor_notifications.db"
                ).fallbackToDestructiveMigration(true)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
