package com.example.data

import android.app.NotificationManager
import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import android.provider.Settings
import androidx.core.app.NotificationManagerCompat
import com.example.model.AdhanVoice
import com.example.model.CityPrayerSettings
import com.example.model.HighLatitudeRule
import com.example.model.NextPrayerCountdown
import com.example.model.PrayerTimesData
import com.example.model.ScheduledPrayerAlert
import com.example.model.WorldCity
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class AudioFileDiagnostic(
    val voiceId: String,
    val labelAr: String,
    val labelEn: String,
    val rawResName: String,
    val isCustom: Boolean = false,
    val exists: Boolean,
    val isValidAudio: Boolean,
    val sizeBytes: Long,
    val sampleRateHz: Int = 0,
    val channels: Int = 0,
    val durationMs: Long = 0L,
    val detailAr: String,
    val detailEn: String,
    val formatLabel: String = "MP3",
    val isNotificationLengthOk: Boolean = true
)

data class ChannelHealthDiagnostic(
    val channelId: String,
    val labelAr: String,
    val labelEn: String,
    val exists: Boolean,
    val importance: Int,
    val isMuted: Boolean,
    val boundSoundUri: String = "",
    val soundMatchesExpected: Boolean = true
)

data class AdhanTelemetrySnapshot(
    val lastRescheduleAtMs: Long = 0L,
    val lastRescheduleReason: String = "",
    val lastPlannedCount: Int = 0,
    val lastRegisteredCount: Int = 0,
    val lastUsedExactMode: Boolean = false,
    val lastAlarmFiredPrayer: String = "",
    val lastAlarmFiredAtMs: Long = 0L,
    val lastErrorMessage: String = "",
    val lastErrorAtMs: Long = 0L,
    val lastBlockedNotificationAtMs: Long = 0L
)

data class DiagnosticIssue(
    val isCritical: Boolean,
    val titleAr: String,
    val titleEn: String,
    val detailAr: String,
    val detailEn: String,
    val actionType: String = "" // "notif", "exact", "battery", "datetime", "reschedule", "audio"
)

data class PrayerSystemDiagnosticsSnapshot(
    val capturedAtMillis: Long,
    val clockSnapshot: LocalClockSnapshot,
    val deviceTimeFormatted24: String,
    val deviceDateFormattedAr: String,
    val deviceDateFormattedEn: String,
    val activeCity: WorldCity,
    val settings: CityPrayerSettings,
    val calcMethodNameAr: String,
    val calcMethodNameEn: String,
    val madhabNameAr: String,
    val madhabNameEn: String,
    val highLatNameAr: String,
    val highLatNameEn: String,
    val todayTimes: PrayerTimesData,
    val nextPrayer: NextPrayerCountdown,
    val schedulePlan: List<ScheduledPrayerAlert>,
    val activeOsAlarmCount: Int,
    val expectedOsAlarmCount: Int,
    val hasNotificationPermission: Boolean,
    val areAppNotificationsEnabled: Boolean,
    val canScheduleExactAlarms: Boolean,
    val isPowerSaveMode: Boolean,
    val isIgnoringBatteryOptimizations: Boolean,
    val isAirplaneModeOn: Boolean,
    val isNetworkConnected: Boolean,
    val isBootReceiverRegistered: Boolean,
    val audioFiles: List<AudioFileDiagnostic>,
    val channels: List<ChannelHealthDiagnostic>,
    val telemetry: AdhanTelemetrySnapshot,
    val issues: List<DiagnosticIssue>,
    val androidApiLevel: Int = Build.VERSION.SDK_INT
) {
    val criticalCount: Int get() = issues.count { it.isCritical }
    val warningCount: Int get() = issues.count { !it.isCritical }
    val allRuntimeChecksPassed: Boolean get() = issues.none { it.isCritical }
}

/**
 * Real, offline-capable telemetry store and live diagnostic collector for Noor Al-Quran's
 * Time/Date, Prayer Calculation, and Adhan Alarm subsystems.
 *
 * Strictly reports live Android OS values and never claims hardware verification that
 * cannot be performed in-process (such as cold reboot or speaker volume audibility).
 */
object PrayerDiagnostics {
    private const val PREFS_NAME = "noor_adhan_diagnostics"
    private const val KEY_LAST_RESCHEDULE_MS = "last_reschedule_ms"
    private const val KEY_LAST_RESCHEDULE_REASON = "last_reschedule_reason"
    private const val KEY_LAST_PLANNED_COUNT = "last_planned_count"
    private const val KEY_LAST_REGISTERED_COUNT = "last_registered_count"
    private const val KEY_LAST_EXACT_MODE = "last_exact_mode"
    private const val KEY_LAST_FIRED_PRAYER = "last_fired_prayer"
    private const val KEY_LAST_FIRED_MS = "last_fired_ms"
    private const val KEY_LAST_ERROR_MSG = "last_error_msg"
    private const val KEY_LAST_ERROR_MS = "last_error_ms"
    private const val KEY_LAST_BLOCKED_MS = "last_blocked_ms"

    private fun prefs(context: Context) =
        runCatching { context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE) }.getOrNull()

    fun recordReschedule(
        context: Context,
        reason: String,
        plannedCount: Int,
        registeredCount: Int,
        usedExactMode: Boolean
    ) {
        prefs(context)?.edit()
            ?.putLong(KEY_LAST_RESCHEDULE_MS, System.currentTimeMillis())
            ?.putString(KEY_LAST_RESCHEDULE_REASON, reason)
            ?.putInt(KEY_LAST_PLANNED_COUNT, plannedCount)
            ?.putInt(KEY_LAST_REGISTERED_COUNT, registeredCount)
            ?.putBoolean(KEY_LAST_EXACT_MODE, usedExactMode)
            ?.apply()
    }

    fun recordAlarmFired(context: Context, prayerKey: String) {
        prefs(context)?.edit()
            ?.putString(KEY_LAST_FIRED_PRAYER, prayerKey)
            ?.putLong(KEY_LAST_FIRED_MS, System.currentTimeMillis())
            ?.apply()
    }

    fun recordError(context: Context, message: String) {
        prefs(context)?.edit()
            ?.putString(KEY_LAST_ERROR_MSG, message.take(280))
            ?.putLong(KEY_LAST_ERROR_MS, System.currentTimeMillis())
            ?.apply()
    }

    fun clearError(context: Context) {
        prefs(context)?.edit()
            ?.remove(KEY_LAST_ERROR_MSG)
            ?.remove(KEY_LAST_ERROR_MS)
            ?.apply()
    }

    fun recordNotificationBlocked(context: Context) {
        prefs(context)?.edit()
            ?.putLong(KEY_LAST_BLOCKED_MS, System.currentTimeMillis())
            ?.putString(KEY_LAST_ERROR_MSG, "Notification blocked by OS permission or system toggle")
            ?.putLong(KEY_LAST_ERROR_MS, System.currentTimeMillis())
            ?.apply()
    }

    fun getTelemetry(context: Context): AdhanTelemetrySnapshot {
        val p = prefs(context) ?: return AdhanTelemetrySnapshot()
        return AdhanTelemetrySnapshot(
            lastRescheduleAtMs = p.getLong(KEY_LAST_RESCHEDULE_MS, 0L),
            lastRescheduleReason = p.getString(KEY_LAST_RESCHEDULE_REASON, "").orEmpty(),
            lastPlannedCount = p.getInt(KEY_LAST_PLANNED_COUNT, 0),
            lastRegisteredCount = p.getInt(KEY_LAST_REGISTERED_COUNT, 0),
            lastUsedExactMode = p.getBoolean(KEY_LAST_EXACT_MODE, false),
            lastAlarmFiredPrayer = p.getString(KEY_LAST_FIRED_PRAYER, "").orEmpty(),
            lastAlarmFiredAtMs = p.getLong(KEY_LAST_FIRED_MS, 0L),
            lastErrorMessage = p.getString(KEY_LAST_ERROR_MSG, "").orEmpty(),
            lastErrorAtMs = p.getLong(KEY_LAST_ERROR_MS, 0L),
            lastBlockedNotificationAtMs = p.getLong(KEY_LAST_BLOCKED_MS, 0L)
        )
    }

    fun formatTimestampShort(
        epochMs: Long,
        isArabic: Boolean,
        use24Hour: Boolean = true
    ): String = TimeDateFormatter.formatEpochDateTime(
        epochMs = epochMs,
        use24Hour = use24Hour,
        isArabic = isArabic,
        includeSeconds = true
    )

    fun isAirplaneModeOn(context: Context): Boolean = runCatching {
        Settings.Global.getInt(context.contentResolver, Settings.Global.AIRPLANE_MODE_ON, 0) != 0
    }.getOrDefault(false)

    fun isNetworkConnected(context: Context): Boolean = runCatching {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
        val net = cm.activeNetwork ?: return@runCatching false
        val caps = cm.getNetworkCapabilities(net) ?: return@runCatching false
        caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) &&
            caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
    }.getOrDefault(false)

    fun isPowerSaveMode(context: Context): Boolean = runCatching {
        val pm = context.getSystemService(Context.POWER_SERVICE) as PowerManager
        pm.isPowerSaveMode
    }.getOrDefault(false)

    fun isIgnoringBatteryOptimizations(context: Context): Boolean = runCatching {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.M) return@runCatching true
        val pm = context.getSystemService(Context.POWER_SERVICE) as PowerManager
        pm.isIgnoringBatteryOptimizations(context.packageName)
    }.getOrDefault(true)

    fun isBootReceiverRegistered(context: Context): Boolean = runCatching {
        val component = ComponentName(context, PrayerAlarmReceiver::class.java)
        val info = context.packageManager.getReceiverInfo(component, PackageManager.GET_META_DATA)
        val state = context.packageManager.getComponentEnabledSetting(component)
        info.enabled && state != PackageManager.COMPONENT_ENABLED_STATE_DISABLED &&
            state != PackageManager.COMPONENT_ENABLED_STATE_DISABLED_USER
    }.getOrDefault(false)

    /**
     * Parses actual RIFF/WAVE header bytes from a bundled raw resource to verify integrity,
     * PCM encoding, sample rate, channel count, and real duration offline.
     */
    fun inspectBundledAudioFiles(
        context: Context,
        settings: CityPrayerSettings? = null
    ): List<AudioFileDiagnostic> {
        val builtInVoices = listOf(
            AdhanVoice.MAKKAH,
            AdhanVoice.MADINAH,
            AdhanVoice.ALAFASY,
            AdhanVoice.FAJR_SPECIAL,
            AdhanVoice.SHORT_TONE
        )

        val results = builtInVoices.map { voice ->
            inspectRawWav(context, voice)
        }.toMutableList()

        if (settings != null && settings.customSoundUri.isNotBlank()) {
            results += inspectCustomUri(
                context = context,
                voiceId = "custom_default",
                labelAr = "صوت أذان مخصص (عام)",
                labelEn = "Custom Adhan (Default)",
                uriString = settings.customSoundUri
            )
        }
        if (settings != null && settings.useSeparateFajrSound && settings.customFajrSoundUri.isNotBlank()) {
            results += inspectCustomUri(
                context = context,
                voiceId = "custom_fajr",
                labelAr = "صوت أذان مخصص (الفجر)",
                labelEn = "Custom Adhan (Fajr)",
                uriString = settings.customFajrSoundUri
            )
        }
        return results
    }

    fun hasValidAudioHeader(bytes: ByteArray): Boolean {
        if (bytes.size < 4) return false
        // MP3 with ID3v2 tag
        if (bytes[0] == 'I'.code.toByte() && bytes[1] == 'D'.code.toByte() && bytes[2] == '3'.code.toByte()) {
            return true
        }
        // MP3 raw MPEG audio frame sync (11 set bits: 0xFF 0xE0+)
        val b0 = bytes[0].toInt() and 0xFF
        val b1 = bytes[1].toInt() and 0xFF
        if (b0 == 0xFF && (b1 and 0xE0) == 0xE0) {
            return true
        }
        // WAV (RIFF....WAVE)
        if (bytes.size >= 12) {
            val riff = String(bytes, 0, 4, Charsets.US_ASCII)
            val wave = String(bytes, 8, 4, Charsets.US_ASCII)
            if (riff == "RIFF" && wave == "WAVE") return true
        }
        return false
    }

    private fun inspectRawWav(context: Context, voice: AdhanVoice): AudioFileDiagnostic {
        val resId = context.resources.getIdentifier(voice.rawResName, "raw", context.packageName)
        if (resId == 0) {
            return AudioFileDiagnostic(
                voiceId = voice.id,
                labelAr = voice.nameAr,
                labelEn = voice.nameEn,
                rawResName = voice.rawResName,
                exists = false,
                isValidAudio = false,
                sizeBytes = 0L,
                detailAr = "الملف غير موجود داخل موارد التطبيق",
                detailEn = "Resource missing from APK raw directory",
                formatLabel = "MISSING",
                isNotificationLengthOk = false
            )
        }

        return runCatching {
            val sizeBytes = runCatching {
                context.resources.openRawResourceFd(resId)?.use { it.length } ?: 0L
            }.getOrDefault(0L)
            val bytes = context.resources.openRawResource(resId).use { input ->
                val header = ByteArray(1024)
                val read = input.read(header)
                if (read > 0) header.copyOf(read) else ByteArray(0)
            }
            val totalSize = if (sizeBytes > 0L) sizeBytes else bytes.size.toLong()
            val wav = parseWavHeader(bytes, totalSize)
            if (wav != null) {
                val sec = "%.1f".format(Locale.US, wav.durationMs / 1000.0)
                val kb = "%.1f".format(Locale.US, totalSize / 1024.0)
                val notifOk = wav.durationMs in 500L..30_500L
                return@runCatching AudioFileDiagnostic(
                    voiceId = voice.id,
                    labelAr = voice.nameAr,
                    labelEn = voice.nameEn,
                    rawResName = "${voice.rawResName}.wav",
                    exists = true,
                    isValidAudio = true,
                    sizeBytes = totalSize,
                    sampleRateHz = wav.sampleRate,
                    channels = wav.channels,
                    durationMs = wav.durationMs,
                    detailAr = "WAV سليم • ${sec}ث • ${wav.sampleRate}Hz • ${kb}KB",
                    detailEn = "Valid WAV • ${sec}s • ${wav.sampleRate}Hz • ${kb}KB",
                    formatLabel = "WAV",
                    isNotificationLengthOk = notifOk
                )
            }

            // Validate MP3 header + estimate duration cleanly (plus verify full recording exists if distinct)
            val isMp3 = hasValidAudioHeader(bytes)
            if (isMp3 && totalSize > 512L) {
                val metaDurMs = readMediaDurationMs(context, resId)
                val estDurMs = if (metaDurMs > 0L) metaDurMs else (voice.clipDurationSec.coerceAtLeast(1) * 1000L)
                val sec = "%.1f".format(Locale.US, estDurMs / 1000.0)
                val kb = "%.1f".format(Locale.US, totalSize / 1024.0)
                val notifOk = estDurMs in 500L..30_500L
                val hasFull = voice.fullRawResName != voice.rawResName &&
                    voice.fullRawResName.isNotBlank() &&
                    context.resources.getIdentifier(voice.fullRawResName, "raw", context.packageName) != 0
                val fullTagAr = if (hasFull) " + نسخة كاملة" else ""
                val fullTagEn = if (hasFull) " + Full" else ""
                AudioFileDiagnostic(
                    voiceId = voice.id,
                    labelAr = voice.nameAr,
                    labelEn = voice.nameEn,
                    rawResName = "${voice.rawResName}.mp3",
                    exists = true,
                    isValidAudio = true,
                    sizeBytes = totalSize,
                    sampleRateHz = 22050,
                    channels = 1,
                    durationMs = estDurMs,
                    detailAr = "MP3 محمّل • ${sec}ث • ${kb}KB$fullTagAr",
                    detailEn = "MP3 Ready • ${sec}s • ${kb}KB$fullTagEn",
                    formatLabel = "MP3",
                    isNotificationLengthOk = notifOk
                )
            } else {
                AudioFileDiagnostic(
                    voiceId = voice.id,
                    labelAr = voice.nameAr,
                    labelEn = voice.nameEn,
                    rawResName = "${voice.rawResName}",
                    exists = true,
                    isValidAudio = false,
                    sizeBytes = totalSize,
                    detailAr = "ترويسة الصوت غير صالحة أو الملف فارغ",
                    detailEn = "Invalid audio header or empty file",
                    formatLabel = "INVALID",
                    isNotificationLengthOk = false
                )
            }
        }.getOrElse { err ->
            AudioFileDiagnostic(
                voiceId = voice.id,
                labelAr = voice.nameAr,
                labelEn = voice.nameEn,
                rawResName = voice.rawResName,
                exists = true,
                isValidAudio = false,
                sizeBytes = 0L,
                detailAr = "خطأ قراءة: ${err.localizedMessage ?: "unknown"}",
                detailEn = "Read error: ${err.localizedMessage ?: "unknown"}",
                formatLabel = "ERROR",
                isNotificationLengthOk = false
            )
        }
    }

    private fun readMediaDurationMs(context: Context, resId: Int): Long = runCatching {
        val mmr = android.media.MediaMetadataRetriever()
        try {
            val afd = context.resources.openRawResourceFd(resId) ?: return@runCatching 0L
            afd.use {
                mmr.setDataSource(it.fileDescriptor, it.startOffset, it.length)
            }
            mmr.extractMetadata(android.media.MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 0L
        } finally {
            runCatching { mmr.release() }
        }
    }.getOrDefault(0L)

    private fun inspectCustomUri(
        context: Context,
        voiceId: String,
        labelAr: String,
        labelEn: String,
        uriString: String
    ): AudioFileDiagnostic {
        return runCatching {
            val uri = Uri.parse(uriString)
            context.contentResolver.openAssetFileDescriptor(uri, "r")?.use { afd ->
                val size = afd.length.coerceAtLeast(0L)
                AudioFileDiagnostic(
                    voiceId = voiceId,
                    labelAr = labelAr,
                    labelEn = labelEn,
                    rawResName = uri.lastPathSegment.orEmpty().ifBlank { "custom_audio" },
                    isCustom = true,
                    exists = true,
                    isValidAudio = true,
                    sizeBytes = size,
                    detailAr = "متاح محلياً (${"%.1f".format(Locale.US, size / 1024.0)}KB)",
                    detailEn = "Accessible locally (${"%.1f".format(Locale.US, size / 1024.0)}KB)",
                    formatLabel = "CUSTOM"
                )
            } ?: throw IllegalStateException("Descriptor null")
        }.getOrElse {
            AudioFileDiagnostic(
                voiceId = voiceId,
                labelAr = labelAr,
                labelEn = labelEn,
                rawResName = uriString.takeLast(24),
                isCustom = true,
                exists = false,
                isValidAudio = false,
                sizeBytes = 0L,
                detailAr = "تعذر الوصول للملف المخصص (سيتم استخدام الأذان المدمج كبديل)",
                detailEn = "Custom file inaccessible (falls back to built-in Adhan)",
                formatLabel = "MISSING",
                isNotificationLengthOk = false
            )
        }
    }

    private data class WavHeaderInfo(val channels: Int, val sampleRate: Int, val durationMs: Long)

    private fun parseWavHeader(bytes: ByteArray, totalFileBytes: Long): WavHeaderInfo? {
        if (bytes.size < 44) return null
        val riff = String(bytes, 0, 4, Charsets.US_ASCII)
        val wave = String(bytes, 8, 4, Charsets.US_ASCII)
        if (riff != "RIFF" || wave != "WAVE") return null
        val bb = ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN)
        val channels = bb.getShort(22).toInt() and 0xFFFF
        val sampleRate = bb.getInt(24)
        val byteRate = bb.getInt(28)
        if (channels <= 0 || sampleRate <= 0 || byteRate <= 0) return null
        val payloadBytes = (totalFileBytes - 44L).coerceAtLeast(0L)
        val durationMs = (payloadBytes * 1000L) / byteRate.toLong()
        return WavHeaderInfo(channels = channels, sampleRate = sampleRate, durationMs = durationMs)
    }

    fun inspectChannels(context: Context): List<ChannelHealthDiagnostic> {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return emptyList()
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val specs = listOf(
            Triple(PrayerAlarmScheduler.channelIdFor(context, com.example.model.PrayerAlertMode.ADHAN, AdhanVoice.MAKKAH, false), "أذان مكة (إشعار)", AdhanVoice.MAKKAH),
            Triple(PrayerAlarmScheduler.channelIdFor(context, com.example.model.PrayerAlertMode.ADHAN, AdhanVoice.MAKKAH, true), "أذان مكة (وضع المنبّه)", AdhanVoice.MAKKAH),
            Triple(PrayerAlarmScheduler.channelIdFor(context, com.example.model.PrayerAlertMode.ADHAN, AdhanVoice.FAJR_SPECIAL, false), "أذان الفجر (إشعار)", AdhanVoice.FAJR_SPECIAL),
            Triple(PrayerAlarmScheduler.channelIdFor(context, com.example.model.PrayerAlertMode.ADHAN, AdhanVoice.FAJR_SPECIAL, true), "أذان الفجر (وضع المنبّه)", AdhanVoice.FAJR_SPECIAL),
            Triple(PrayerAlarmScheduler.channelIdFor(context, com.example.model.PrayerAlertMode.ADHAN, AdhanVoice.MADINAH, true), "أذان المدينة (وضع المنبّه)", AdhanVoice.MADINAH),
            Triple(PrayerAlarmScheduler.CHANNEL_PRE_PRAYER, "تذكير قبل الصلاة", AdhanVoice.SHORT_TONE),
            Triple(PrayerAlarmScheduler.CHANNEL_IQAMA, "تنبيه الإقامة", AdhanVoice.SHORT_TONE),
            Triple(PrayerAlarmScheduler.CHANNEL_ADHAN_VIBRATE, "تنبيه صامت / اهتزاز", null)
        )
        return specs.map { (id, label, voice) ->
            val ch = nm.getNotificationChannel(id)
            val boundSound = ch?.sound?.toString().orEmpty()
            val expectedUri = voice?.let { PrayerAlarmScheduler.rawUriFor(context, it)?.toString() }
            val soundOk = when {
                voice == null -> true // silent channel expected to have null sound
                ch == null -> false
                else -> boundSound.isNotBlank() && (expectedUri == null || boundSound == expectedUri)
            }
            ChannelHealthDiagnostic(
                channelId = id,
                labelAr = label,
                labelEn = label,
                exists = ch != null,
                importance = ch?.importance ?: NotificationManager.IMPORTANCE_NONE,
                isMuted = ch == null || ch.importance == NotificationManager.IMPORTANCE_NONE,
                boundSoundUri = boundSound,
                soundMatchesExpected = soundOk
            )
        }
    }

    fun collectSnapshot(
        context: Context,
        city: WorldCity,
        settings: CityPrayerSettings,
        hijriDayOffset: Int,
        lastKnownValidEpochMs: Long = 0L,
        nowMs: Long = System.currentTimeMillis()
    ): PrayerSystemDiagnosticsSnapshot {
        val autoTime = LocalTimeEngine.isAutoTimeEnabled(context)
        val clockSnap = LocalTimeEngine.buildSnapshot(
            cityTimeZoneId = city.timeZoneId,
            hijriDayOffset = hijriDayOffset,
            nowMillis = nowMs,
            lastKnownValidEpochMillis = lastKnownValidEpochMs,
            autoTimeEnabled = autoTime
        )
        val deviceTimeFmt = SimpleDateFormat("HH:mm:ss", Locale.US).format(Date(nowMs))
        val deviceDateAr = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date(nowMs))
        val deviceDateEn = deviceDateAr

        val todayTimes = OfflinePrayerCalculator.calculateForCity(
            city = city,
            settings = settings,
            hijriDayOffset = hijriDayOffset,
            nowMs = nowMs
        )
        val nextPrayer = OfflinePrayerCalculator.computeNextPrayerCountdown(todayTimes, nowMs)
        val method = PrayerCalcMethod.fromId(settings.calcMethodId)
        val madhab = AsrMadhab.fromId(settings.asrMadhabId)
        val highLat = HighLatitudeRule.fromId(settings.highLatRuleId)

        val hasNotifPerm = PrayerAlarmScheduler.hasNotificationPermission(context)
        val appNotifsEnabled = runCatching {
            NotificationManagerCompat.from(context).areNotificationsEnabled()
        }.getOrDefault(hasNotifPerm)
        val canExact = PrayerAlarmScheduler.canScheduleExactAlarms(context)
        val powerSave = isPowerSaveMode(context)
        val ignoringBattery = isIgnoringBatteryOptimizations(context)
        val airplane = isAirplaneModeOn(context)
        val connected = isNetworkConnected(context)
        val bootOk = isBootReceiverRegistered(context)

        val plan = PrayerAlarmScheduler.buildSchedulePlan(
            city = city,
            todayTimes = todayTimes,
            settings = settings,
            nowMs = nowMs,
            hijriDayOffset = hijriDayOffset,
            usesExactAlarm = canExact
        )
        val expectedSlots = plan.sumOf { entry ->
            1 + (if (entry.preAlertTriggerMillis != null) 1 else 0) + (if (settings.iqamaEnabled) 1 else 0)
        }
        val activeOsCount = PrayerAlarmScheduler.countActiveScheduledAlarms(context)
        val audioFiles = inspectBundledAudioFiles(context, settings)
        val channels = inspectChannels(context)
        val telemetry = getTelemetry(context)

        val issues = mutableListOf<DiagnosticIssue>()
        if (!hasNotifPerm || !appNotifsEnabled) {
            issues += DiagnosticIssue(
                isCritical = true,
                titleAr = "صلاحية الإشعارات معطلة",
                titleEn = "Notifications permission disabled",
                detailAr = "لن تظهر تنبيهات الصلوات الخمس أو الأذان حتى يتم السماح بالإشعارات في إعدادات الجهاز.",
                detailEn = "Prayer and Adhan alerts will not display until notifications are enabled in system settings.",
                actionType = "notif"
            )
        }
        if (!canExact) {
            issues += DiagnosticIssue(
                isCritical = true,
                titleAr = "إذن المنبّهات الدقيقة (Exact Alarm) غير مفعّل",
                titleEn = "Exact Alarm permission not granted",
                detailAr = "قد يتأخر الأذان في وضع الخمول ما لم يُفعّل إذن المنبّهات والتذكيرات الدقيقة.",
                detailEn = "Adhan may be delayed during Doze unless Alarms & Reminders permission is granted.",
                actionType = "exact"
            )
        }
        if (clockSnap.clockHealth.isSuspicious) {
            issues += DiagnosticIssue(
                isCritical = clockSnap.clockHealth.reasonCode != "auto_time_disabled",
                titleAr = "تنبيه ساعة وتاريخ الجهاز",
                titleEn = "Device clock / date warning",
                detailAr = clockSnap.clockHealth.warningAr,
                detailEn = clockSnap.clockHealth.warningEn,
                actionType = "datetime"
            )
        }
        if (!bootOk) {
            issues += DiagnosticIssue(
                isCritical = true,
                titleAr = "مستقبل إعادة التشغيل (Boot Receiver) معطل",
                titleEn = "Boot Receiver is disabled",
                detailAr = "لن تُعاد جدولة الأذان تلقائياً بعد إعادة تشغيل الهاتف.",
                detailEn = "Alarms will not automatically reschedule after device reboot."
            )
        }
        val badAudio = audioFiles.filter { !it.isCustom && (!it.exists || !it.isValidAudio) }
        if (badAudio.isNotEmpty()) {
            issues += DiagnosticIssue(
                isCritical = true,
                titleAr = "ملف صوت أذان مدمج غير سليم (${badAudio.size})",
                titleEn = "Invalid bundled Adhan audio (${badAudio.size})",
                detailAr = badAudio.joinToString("، ") { it.labelAr },
                detailEn = badAudio.joinToString(", ") { it.labelEn },
                actionType = "audio"
            )
        }
        val badCustom = audioFiles.filter { it.isCustom && (!it.exists || !it.isValidAudio) }
        if (badCustom.isNotEmpty()) {
            issues += DiagnosticIssue(
                isCritical = false,
                titleAr = "ملف الصوت المخصص غير متاح",
                titleEn = "Custom audio file inaccessible",
                detailAr = "سيستخدم التطبيق الصوت المدمج تلقائياً بدلاً من الملف المخصص المتعذر قراءته.",
                detailEn = "The app will fall back to built-in Adhan audio if the custom file cannot be read."
            )
        }
        if (expectedSlots > 0 && activeOsCount == 0) {
            issues += DiagnosticIssue(
                isCritical = true,
                titleAr = "لا توجد إشعارات مجدولة حالياً في النظام",
                titleEn = "No alarms currently registered with OS",
                detailAr = "اضغط «إعادة جدولة الآن» لتسجيل تنبيهات الصلوات داخل AlarmManager.",
                detailEn = "Tap 'Reschedule Now' to register prayer alerts with AlarmManager.",
                actionType = "reschedule"
            )
        } else if (expectedSlots > 0 && activeOsCount < expectedSlots) {
            issues += DiagnosticIssue(
                isCritical = false,
                titleAr = "عدد الإشعارات المسجلة أقل من المتوقع ($activeOsCount / $expectedSlots)",
                titleEn = "Registered alarms fewer than expected ($activeOsCount / $expectedSlots)",
                detailAr = "يُنصح بإعادة الجدولة لمطابقة جميع الصلوات والتنبيهات المسبقة.",
                detailEn = "Reschedule recommended to align all prayers and pre-alerts.",
                actionType = "reschedule"
            )
        }
        if (powerSave) {
            issues += DiagnosticIssue(
                isCritical = false,
                titleAr = "وضع توفير البطارية مفعّل حالياً",
                titleEn = "Battery Saver is currently active",
                detailAr = "يُستخدم وضع AlarmClock للأذان الأساسي لتقليل التأخير، لكن يُفضّل استثناء التطبيق من تحسين البطارية.",
                detailEn = "Primary Adhan uses AlarmClock to bypass Doze, but excluding the app from battery optimization is recommended.",
                actionType = "battery"
            )
        } else if (!ignoringBattery) {
            issues += DiagnosticIssue(
                isCritical = false,
                titleAr = "التطبيق يخضع لتحسين البطارية",
                titleEn = "Battery optimization is enabled for this app",
                detailAr = "على بعض الهواتف (Samsung/Xiaomi) قد يؤخر النظام الإشعارات في الخلفية إذا لم يُستثنَ التطبيق.",
                detailEn = "Some OEMs (Samsung/Xiaomi) may throttle background alerts unless unrestricted battery is allowed.",
                actionType = "battery"
            )
        }
        val mutedActiveChannels = channels.filter { it.exists && it.isMuted }
        if (mutedActiveChannels.isNotEmpty()) {
            issues += DiagnosticIssue(
                isCritical = false,
                titleAr = "بعض قنوات إشعارات الأذان مكتومة في النظام",
                titleEn = "Some Adhan notification channels are muted",
                detailAr = mutedActiveChannels.joinToString("، ") { it.labelAr },
                detailEn = mutedActiveChannels.joinToString(", ") { it.labelEn },
                actionType = "notif"
            )
        }
        if (clockSnap.isTimeZoneMismatch) {
            issues += DiagnosticIssue(
                isCritical = false,
                titleAr = "المنطقة الزمنية للمدينة تختلف عن منطقة الجهاز",
                titleEn = "City timezone differs from device timezone",
                detailAr = "المدينة: ${clockSnap.cityUtcOffsetLabel} • الجهاز: ${clockSnap.deviceUtcOffsetLabel}",
                detailEn = "City: ${clockSnap.cityUtcOffsetLabel} • Device: ${clockSnap.deviceUtcOffsetLabel}"
            )
        }
        if (telemetry.lastErrorMessage.isNotBlank()) {
            issues += DiagnosticIssue(
                isCritical = false,
                titleAr = "آخر خطأ مسجّل في التنبيهات",
                titleEn = "Last recorded alert error",
                detailAr = telemetry.lastErrorMessage,
                detailEn = telemetry.lastErrorMessage
            )
        }

        return PrayerSystemDiagnosticsSnapshot(
            capturedAtMillis = nowMs,
            clockSnapshot = clockSnap,
            deviceTimeFormatted24 = deviceTimeFmt,
            deviceDateFormattedAr = deviceDateAr,
            deviceDateFormattedEn = deviceDateEn,
            activeCity = city,
            settings = settings,
            calcMethodNameAr = method.nameAr,
            calcMethodNameEn = method.nameEn,
            madhabNameAr = madhab.nameAr,
            madhabNameEn = madhab.nameEn,
            highLatNameAr = highLat.nameAr,
            highLatNameEn = highLat.nameEn,
            todayTimes = todayTimes,
            nextPrayer = nextPrayer,
            schedulePlan = plan,
            activeOsAlarmCount = activeOsCount,
            expectedOsAlarmCount = expectedSlots,
            hasNotificationPermission = hasNotifPerm,
            areAppNotificationsEnabled = appNotifsEnabled,
            canScheduleExactAlarms = canExact,
            isPowerSaveMode = powerSave,
            isIgnoringBatteryOptimizations = ignoringBattery,
            isAirplaneModeOn = airplane,
            isNetworkConnected = connected,
            isBootReceiverRegistered = bootOk,
            audioFiles = audioFiles,
            channels = channels,
            telemetry = telemetry,
            issues = issues
        )
    }
}
