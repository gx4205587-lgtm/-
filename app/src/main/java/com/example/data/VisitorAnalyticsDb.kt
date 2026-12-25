package com.example.data

import android.content.Context
import android.content.SharedPreferences
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import com.example.model.VisitorAnalyticsValidator
import java.util.UUID

@Entity(tableName = "pending_visitor_events")
data class PendingVisitorEventEntity(
    @PrimaryKey val eventId: String,
    val installId: String,
    val eventType: String,
    val dateKey: String,
    val timestampMs: Long,
    val sectionKey: String = "",
    val reciterName: String = "",
    val surahNumber: Long = 0L,
    val platform: String = "android",
    val appVersion: String = "1.0",
    val countryCode: String = ""
)

@Entity(tableName = "pending_visitor_sessions")
data class PendingVisitorSessionEntity(
    @PrimaryKey val sessionId: String,
    val installId: String,
    val dateKey: String,
    val startedAtMs: Long,
    val endedAtMs: Long,
    val durationSec: Long,
    val entrySection: String = "home",
    val platform: String = "android",
    val appVersion: String = "1.0",
    val countryCode: String = ""
)

@Dao
interface VisitorAnalyticsDao {
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertEvent(event: PendingVisitorEventEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSession(session: PendingVisitorSessionEntity)

    @Query("SELECT * FROM pending_visitor_events ORDER BY timestampMs ASC LIMIT :limit")
    suspend fun getPendingEvents(limit: Int = 100): List<PendingVisitorEventEntity>

    @Query("DELETE FROM pending_visitor_events WHERE eventId IN (:ids)")
    suspend fun deleteEventsByIds(ids: List<String>)

    @Query("SELECT COUNT(*) FROM pending_visitor_events")
    suspend fun pendingEventCount(): Int

    @Query("SELECT * FROM pending_visitor_sessions ORDER BY startedAtMs ASC LIMIT :limit")
    suspend fun getPendingSessions(limit: Int = 50): List<PendingVisitorSessionEntity>

    @Query("DELETE FROM pending_visitor_sessions WHERE sessionId IN (:ids)")
    suspend fun deleteSessionsByIds(ids: List<String>)

    @Query("SELECT COUNT(*) FROM pending_visitor_sessions")
    suspend fun pendingSessionCount(): Int

    @Query("DELETE FROM pending_visitor_events")
    suspend fun clearAllEvents()

    @Query("DELETE FROM pending_visitor_sessions")
    suspend fun clearAllSessions()
}

@Database(
    entities = [PendingVisitorEventEntity::class, PendingVisitorSessionEntity::class],
    version = 1,
    exportSchema = false
)
abstract class VisitorAnalyticsDb : RoomDatabase() {
    abstract fun visitorAnalyticsDao(): VisitorAnalyticsDao

    companion object {
        const val DB_NAME = "noor_visitor_analytics.db"

        @Volatile
        private var INSTANCE: VisitorAnalyticsDb? = null

        fun getInstance(context: Context): VisitorAnalyticsDb {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    VisitorAnalyticsDb::class.java,
                    DB_NAME
                ).build().also { INSTANCE = it }
            }
        }
    }
}

/**
 * Privacy-preserving install metadata store.
 * Uses a random per-install UUID only — never phone, email, IMEI, or advertising ID.
 * Reinstalling the app creates a new random installId by design.
 */
class VisitorInstallStore(context: Context) {
    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    val installId: String
        get() {
            val existing = prefs.getString(KEY_INSTALL_ID, null)
            if (!existing.isNullOrBlank() && VisitorAnalyticsValidator.isValidId(existing)) {
                return existing
            }
            val generated = "inst_${UUID.randomUUID().toString().replace("-", "").take(24)}"
            prefs.edit().putString(KEY_INSTALL_ID, generated).apply()
            return generated
        }

    var consentEnabled: Boolean
        get() = prefs.getBoolean(KEY_CONSENT_ENABLED, true)
        set(value) {
            prefs.edit().putBoolean(KEY_CONSENT_ENABLED, value).apply()
        }

    var firstSeenAtMs: Long
        get() {
            val v = prefs.getLong(KEY_FIRST_SEEN_MS, 0L)
            if (v > 0L) return v
            val now = System.currentTimeMillis()
            val dk = VisitorAnalyticsValidator.dateKeyFor(now)
            prefs.edit()
                .putLong(KEY_FIRST_SEEN_MS, now)
                .putString(KEY_FIRST_SEEN_DATE, dk)
                .apply()
            return now
        }
        set(value) {
            prefs.edit().putLong(KEY_FIRST_SEEN_MS, value).apply()
        }

    val firstSeenDateKey: String
        get() {
            val existing = prefs.getString(KEY_FIRST_SEEN_DATE, null)
            if (!existing.isNullOrBlank() && VisitorAnalyticsValidator.isValidDateKey(existing)) return existing
            val dk = VisitorAnalyticsValidator.dateKeyFor(firstSeenAtMs)
            prefs.edit().putString(KEY_FIRST_SEEN_DATE, dk).apply()
            return dk
        }

    var lastSeenDateKey: String
        get() = prefs.getString(KEY_LAST_SEEN_DATE, "").orEmpty()
        set(value) {
            if (VisitorAnalyticsValidator.isValidDateKey(value)) {
                prefs.edit().putString(KEY_LAST_SEEN_DATE, value).apply()
            }
        }

    var lastAppOpenDateKey: String
        get() = prefs.getString(KEY_LAST_APP_OPEN_DATE, "").orEmpty()
        set(value) {
            prefs.edit().putString(KEY_LAST_APP_OPEN_DATE, value).apply()
        }

    fun isReturningOn(todayKey: String): Boolean {
        val first = firstSeenDateKey
        return first.isNotBlank() && first != todayKey
    }

    fun resetInstallDataForOptOut() {
        prefs.edit()
            .putBoolean(KEY_CONSENT_ENABLED, false)
            .apply()
    }

    companion object {
        private const val PREFS_NAME = "noor_visitor_analytics_prefs"
        private const val KEY_INSTALL_ID = "random_install_id"
        private const val KEY_CONSENT_ENABLED = "analytics_consent_enabled"
        private const val KEY_FIRST_SEEN_MS = "first_seen_at_ms"
        private const val KEY_FIRST_SEEN_DATE = "first_seen_date_key"
        private const val KEY_LAST_SEEN_DATE = "last_seen_date_key"
        private const val KEY_LAST_APP_OPEN_DATE = "last_app_open_date_key"
    }
}
