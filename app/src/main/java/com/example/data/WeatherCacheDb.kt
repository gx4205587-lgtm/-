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

@Entity(tableName = "cached_city_weather")
data class CachedCityWeatherEntity(
    @PrimaryKey val cityId: String,
    val cityNameAr: String,
    val cityNameEn: String,
    val regionAr: String,
    val regionEn: String,
    val timeZoneId: String,
    val tempC: Double,
    val feelsLikeC: Double,
    val tempMaxC: Double,
    val tempMinC: Double,
    val humidityPct: Int,
    val windSpeedKmh: Double,
    val windDirectionDeg: Int,
    val precipProbPct: Int,
    val cloudCoverPct: Int,
    val weatherCode: Int,
    val isDay: Boolean,
    val sunriseIso: String,
    val sunsetIso: String,
    val updatedAtMs: Long,
    val providerName: String,
    val hourlyJson: String,
    val dailyJson: String
)

@Entity(tableName = "local_weather_error_logs")
data class LocalWeatherErrorEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val cityId: String,
    val provider: String,
    val httpCode: Int,
    val errorCode: String,
    val errorMessage: String,
    val createdAtMs: Long
)

@Entity(tableName = "sent_weather_alerts")
data class SentWeatherAlertEntity(
    @PrimaryKey val dedupeKey: String,
    val cityId: String,
    val alertType: String,
    val sentAtMs: Long
)

@Dao
interface WeatherCacheDao {
    @Query("SELECT * FROM cached_city_weather WHERE cityId = :cityId LIMIT 1")
    suspend fun getWeatherByCity(cityId: String): CachedCityWeatherEntity?

    @Query("SELECT * FROM cached_city_weather WHERE cityId = :cityId LIMIT 1")
    fun observeWeatherByCity(cityId: String): Flow<CachedCityWeatherEntity?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertWeather(entity: CachedCityWeatherEntity)

    @Query("DELETE FROM cached_city_weather WHERE cityId = :cityId")
    suspend fun deleteWeatherForCity(cityId: String)

    @Query("SELECT * FROM local_weather_error_logs ORDER BY createdAtMs DESC LIMIT 50")
    fun observeErrorLogs(): Flow<List<LocalWeatherErrorEntity>>

    @Insert
    suspend fun insertErrorLog(entry: LocalWeatherErrorEntity)

    @Query("DELETE FROM local_weather_error_logs WHERE id NOT IN (SELECT id FROM local_weather_error_logs ORDER BY createdAtMs DESC LIMIT 50)")
    suspend fun trimErrorLogs()

    @Query("SELECT COUNT(*) FROM sent_weather_alerts WHERE dedupeKey = :dedupeKey")
    suspend fun countSentAlert(dedupeKey: String): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun markAlertSent(entity: SentWeatherAlertEntity)

    @Query("DELETE FROM sent_weather_alerts WHERE sentAtMs < :olderThanMs")
    suspend fun pruneSentAlerts(olderThanMs: Long)
}

@Database(
    entities = [
        CachedCityWeatherEntity::class,
        LocalWeatherErrorEntity::class,
        SentWeatherAlertEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class WeatherCacheDb : RoomDatabase() {
    abstract fun weatherDao(): WeatherCacheDao

    companion object {
        @Volatile
        private var INSTANCE: WeatherCacheDb? = null

        fun getInstance(context: Context): WeatherCacheDb {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    WeatherCacheDb::class.java,
                    "noor_weather_cache.db"
                ).fallbackToDestructiveMigration(true)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
